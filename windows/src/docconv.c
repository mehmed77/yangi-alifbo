/* Hujjat konvertori jarayoni (W-024…W-027): tur, [Content_Types].xml bo'yicha qismlar, nomlash, argumentlar, xabarlar. */
#include <stdlib.h>
#include <string.h>
#include "docconv.h"
#include "zipio.h"
#include "xmlscan.h"
#include "ooxml.h"
#include "textfile.h"

void dc_wipe_free(void *p, size_t bytes)
{
    if (!p) return;
    volatile unsigned char *b = (volatile unsigned char *)p;
    while (bytes--) *b++ = 0;
    free(p);
}

static u16char low16(u16char c) { return c >= 'A' && c <= 'Z' ? (u16char)(c + 32) : c; }

/* s[0..n) (registrga befarq) == ASCII a */
static int eq_ci(const u16char *s, size_t n, const char *a)
{
    size_t m = strlen(a);
    if (n != m) return 0;
    for (size_t i = 0; i < n; i++) if (low16(s[i]) != (u16char)a[i]) return 0;
    return 1;
}

static size_t name_start(const u16char *p, size_t n)
{
    size_t s = 0;
    for (size_t i = 0; i < n; i++) if (p[i] == '\\' || p[i] == '/' || p[i] == ':') s = i + 1;
    return s;
}

/* Fayl nomidagi oxirgi nuqta (nom boshida emas); yo'q → n */
static size_t ext_dot(const u16char *p, size_t n)
{
    size_t s = name_start(p, n);
    for (size_t i = n; i-- > s + 1;) if (p[i] == '.') return i;
    return n;
}

int dc_kind(const u16char *name, size_t n)
{
    if (!name) return 0;
    size_t d = ext_dot(name, n);
    if (d == n) return 0;
    if (eq_ci(name + d + 1, n - d - 1, "txt")) return DC_TXT;
    if (eq_ci(name + d + 1, n - d - 1, "docx")) return DC_DOCX;
    return 0;                                         /* .xlsx — 3b (W-029) */
}

size_t dc_out_name(const u16char *path, size_t n, unsigned k, u16char *dst, size_t cap)
{
    if (!path || k < 1 || k > 99) return 0;
    size_t d = ext_dot(path, n);
    if (d == n || d == name_start(path, n)) return 0;
    char suf[12] = "_yangi";
    size_t sl = 6;
    if (k > 1) {
        suf[sl++] = ' '; suf[sl++] = '(';
        if (k >= 10) suf[sl++] = (char)('0' + k / 10);
        suf[sl++] = (char)('0' + k % 10);
        suf[sl++] = ')';
    }
    size_t len = n + sl;
    if (dst && cap > len) {
        memcpy(dst, path, d * sizeof *dst);
        for (size_t i = 0; i < sl; i++) dst[d + i] = (u16char)suf[i];
        memcpy(dst + d + sl, path + d, (n - d) * sizeof *dst);
        dst[len] = 0;
    }
    return len;
}

static int ends_ci(const u16char *s, size_t n, const char *a)
{
    size_t m = strlen(a);
    return n >= m && eq_ci(s + n - m, m, a);
}

int dc_skip_in_folder(const u16char *name, size_t n)
{
    if (!name) return 0;
    if (n >= 2 && name[0] == '~' && name[1] == '$') return 1;
    if (n >= 11 && eq_ci(name, 7, ".yangi-") && ends_ci(name, n, ".tmp")) return 1;
    size_t d = ext_dot(name, n);
    if (d == n) return 0;
    if (ends_ci(name, d, "_yangi")) return 1;
    /* "_yangi (k)" — 1–2 raqam */
    if (d >= 4 && name[d - 1] == ')') {
        size_t i = d - 1, nd = 0;
        while (i > 0 && name[i - 1] >= '0' && name[i - 1] <= '9' && nd < 3) { i--; nd++; }
        if (nd >= 1 && nd <= 2 && i >= 8 && name[i - 1] == '(' && ends_ci(name, i - 1, "_yangi ")) return 1;
    }
    return 0;
}

int dc_args(int argc, const u16char *const *argv, DcArgs *a)
{
    if (!a) return -1;
    memset(a, 0, sizeof *a);
    int help = 0;
    for (int i = 1; i < argc; i++) {
        const u16char *s = argv[i];
        if (!s) return -1;
        size_t n = 0;
        while (s[n]) n++;
        if (n && s[0] == '-') {
            if (eq_ci(s, n, "--cli")) a->cli = 1;
            else if (eq_ci(s, n, "--recursive")) a->recursive = 1;
            else if (eq_ci(s, n, "--tutuq")) a->tutuq = 1;
            else if (eq_ci(s, n, "--help")) help = 1;
            else return -1;
            continue;
        }
        if (!n) continue;
        if (!a->nfiles) a->first = (size_t)i;
        a->nfiles++;
    }
    return help ? 1 : 0;
}

const char *dc_message(int reason)
{
    switch (reason) {
    case DC_R_NONE: return "Özgariş yöq: matn allaqaçon yangi alifboda.";
    case DC_R_KIND: return "Bu fayl turi qöllanmaydi. .docx, .txt (keyinroq .xlsx) fayllarni öğiradi; .doc ni Word'da .docx qilib saqlang.";
    case DC_R_CFB: return "Eski .doc/.xls yoki parolli fayl. Parolni olib taşlab, .docx/.xlsx qilib saqlang.";
    case DC_R_NOTZIP: case DC_R_CORRUPT: case DC_R_CRC: case DC_R_DUP: case DC_R_METHOD:
        return "Fayl buzilgan yoki tanilmadi — öğirilmadi.";
    case DC_R_ENCRYPTED: return "Parolli arxiv — öğirilmadi.";
    case DC_R_TOOBIG: return "Fayl juda katta (100 MB dan köp yoki içi juda katta).";
    case DC_R_STRUCT: case DC_R_XML: case DC_R_DTD: case DC_R_XMLENC: return "Hujjat tuzilmasi tanilmadi — öğirilmadi.";
    case DC_R_STRICT: return "\"Strict Open XML\" formati qöllanmaydi. Word'da oddiy .docx qilib saqlang.";
    case DC_R_TXTENC: case DC_R_TXTMIXED: case DC_R_UTF32: return "Matn kodirovkasi aniqlanmadi — öğirilmadi. Faylni UTF-8 qilib saqlang.";
    case DC_R_BUSY: return "Fayl boşqa dasturda band.";
    case DC_R_CLOUD: return "Fayl faqat bulutda (OneDrive). Avval kompyuterga yuklab oling.";
    case DC_R_NETWORK: return "Tarmoq papkasidagi fayllar öğirilmaydi. Faylni kompyuterga köçiring.";
    case DC_R_REPARSE: case DC_R_PATH: return "Bu yöl qöllanmaydi (havola yoki juda uzun yöl).";
    case DC_R_NAMES: case DC_R_WRITE: return "Natijani yozib bölmadi (papka faqat öqiş uçun yoki nomlar band).";
    case DC_R_NOMEM: return "Xotira yetmadi — öğirilmadi.";
    case DC_R_CANCEL: return "Toxtatildi.";
    case DC_R_NOTFOUND: return "Fayl topilmadi.";
    default: return "Öğirilmadi.";
    }
}

/* ---------- Hisobot qatori (faqat sonlar) ---------- */

typedef struct { char *d; size_t cap, j; } Sb;

static void sb_s(Sb *b, const char *s) { for (; *s; s++) { if (b->j < b->cap) b->d[b->j] = *s; b->j++; } }

static void sb_num(Sb *b, uint32_t v)                   /* 1 234 567 */
{
    char t[16];
    int k = 0;
    do { t[k++] = (char)('0' + v % 10); v /= 10; } while (v);
    for (int i = k; i-- > 0;) {
        char c[2] = { t[i], 0 };
        sb_s(b, c);
        if (i && i % 3 == 0) sb_s(b, " ");
    }
}

size_t dc_report_line(const DcReport *r, char *utf8, size_t cap)
{
    if (!r || (!utf8 && cap)) return 0;
    Sb b = { utf8, cap, 0 };
    sb_num(&b, r->words_changed);
    sb_s(&b, " söz özgardi");
    if (r->chunks_skipped) { sb_s(&b, " · "); sb_num(&b, r->chunks_skipped); sb_s(&b, " söz öğirilmadi (içida obyekt bor)"); }
    if (r->skip_bits & DC_SKIP_CHART) sb_s(&b, " · diagramma matni öğirilmadi");
    if (r->skip_bits & DC_SKIP_EMBED) sb_s(&b, " · içki obyekt öğirilmadi");
    if (r->skip_bits & DC_SKIP_THREADED) sb_s(&b, " · zanjirli izohlar öğirilmadi");
    if (r->skip_bits & DC_SKIP_FIELD) sb_s(&b, " · yopilmagan maydon matni öğirilmadi");
    if (r->txt_enc == TF_CP1251) sb_s(&b, " · CP1251 deb öqildi (Қ Ғ Ҳ harflari bu kodirovkada yöq)");
    if (utf8 && b.j < cap) utf8[b.j] = 0;
    return b.j;
}

/* ---------- O'girish ---------- */

static int zc_reason(int rc)
{
    switch (rc) {
    case ZC_ENOTZIP: return DC_R_NOTZIP;
    case ZC_ECFB: return DC_R_CFB;
    case ZC_EENCRYPTED: return DC_R_ENCRYPTED;
    case ZC_EMETHOD: return DC_R_METHOD;
    case ZC_EDUP: return DC_R_DUP;
    case ZC_ETOOBIG: return DC_R_TOOBIG;
    case ZC_ECRC: return DC_R_CRC;
    case ZC_ENOMEM: return DC_R_NOMEM;
    default: return DC_R_CORRUPT;
    }
}

static int ox_reason(int rc)
{
    switch (rc) {
    case OX_ESTRICT: return DC_R_STRICT;
    case XS_EDTD: return DC_R_DTD;
    case XS_EENC: return DC_R_XMLENC;
    case XS_ENOMEM: case OX_ENOMEM: return DC_R_NOMEM;
    case OX_EKIND: return DC_R_KIND;
    default: return DC_R_XML;
    }
}

static int starts(const uint8_t *v, size_t n, const char *a)
{
    size_t m = strlen(a);
    return n >= m && memcmp(v, a, m) == 0;
}

static int contains(const uint8_t *v, size_t n, const char *a)
{
    size_t m = strlen(a);
    for (size_t i = 0; i + m <= n; i++) if (memcmp(v + i, a, m) == 0) return 1;
    return 0;
}

#define CT_W "application/vnd.openxmlformats-officedocument.wordprocessingml."
#define CT_D "application/vnd.openxmlformats-officedocument.drawingml."

/* [Content_Types].xml → o'giriladigan qismlar indekslari (story[], ns) va o'tkazilganlar bitlari */
static int docx_parts(ZcArchive *a, const uint8_t *ct, size_t ctn, size_t *story, size_t *ns, DcReport *r)
{
    XmlScan *s;
    int rc = xs_init(&s, ct, ctn), mains = 0;
    if (rc) return ox_reason(rc);
    XmlTok t;
    *ns = 0;
    int reason = 0;
    while (!reason && (rc = xs_next(s, &t)) == XS_OK && t.type != XT_EOF) {
        if ((t.type != XT_START && t.type != XT_EMPTY) || !xs_local_is(s, &t, "Override")) continue;
        size_t po, pl, co, cl;
        if (!xs_attr(s, &t, "PartName", &po, &pl) || !xs_attr(s, &t, "ContentType", &co, &cl)) { reason = DC_R_STRUCT; break; }
        const uint8_t *c = ct + co;
        int conv = 0;
        if (contains(c, cl, "macroEnabled") || contains(c, cl, "template.main+xml") || contains(c, cl, "spreadsheetml.sheet.main"))
            reason = DC_R_KIND;
        else if (starts(c, cl, CT_W)) {
            const uint8_t *sfx = c + strlen(CT_W);
            size_t sn = cl - strlen(CT_W);
            if (sn == 17 && memcmp(sfx, "document.main+xml", 17) == 0) { conv = 1; mains++; }
            else if ((sn == 10 && memcmp(sfx, "header+xml", 10) == 0) || (sn == 10 && memcmp(sfx, "footer+xml", 10) == 0)
                     || (sn == 13 && memcmp(sfx, "footnotes+xml", 13) == 0) || (sn == 12 && memcmp(sfx, "endnotes+xml", 12) == 0)
                     || (sn == 12 && memcmp(sfx, "comments+xml", 12) == 0)) conv = 1;
        } else if (starts(c, cl, CT_D) && (contains(c, cl, "chart+xml") || contains(c, cl, "diagramData+xml")))
            r->skip_bits |= DC_SKIP_CHART;
        if (!conv || reason) continue;
        const uint8_t *pn = ct + po;
        if (pl && pn[0] == '/') { pn++; pl--; }
        int idx = zc_find(a, (const char *)pn, pl);
        if (idx < 0) { reason = DC_R_STRUCT; break; }                 /* % kodlangan yoki yo'q qism — rad */
        int dup = 0;
        for (size_t i = 0; i < *ns; i++) if (story[i] == (size_t)idx) dup = 1;
        if (!dup) {
            if (*ns >= a->n) { reason = DC_R_STRUCT; break; }
            story[(*ns)++] = (size_t)idx;
        }
    }
    xs_free(s);
    if (reason) return reason;
    if (rc) return ox_reason(rc);
    if (mains != 1) return DC_R_STRUCT;
    return 0;
}

static int conv_docx(const uint8_t *in, size_t n, unsigned eflags, uint8_t **out, size_t *outn, DcReport *r)
{
    ZcArchive a;
    int rc = zc_open(in, n, &a);
    if (rc) { r->reason = zc_reason(rc); return DC_E; }
    ZcReplace *rep = calloc(a.n ? a.n : 1, sizeof *rep);
    size_t *story = malloc((a.n ? a.n : 1) * sizeof *story), ns = 0;
    uint8_t *ct = NULL;
    size_t ctn = 0;
    int reason = 0;
    if (!rep || !story) reason = DC_R_NOMEM;
    int ci = reason ? -1 : zc_find(&a, "[Content_Types].xml", 19);
    if (!reason && ci < 0) reason = DC_R_STRUCT;
    if (!reason && (rc = zc_extract(&a, (size_t)ci, &ct, &ctn)) != ZC_OK) reason = zc_reason(rc);
    if (!reason) reason = docx_parts(&a, ct, ctn, story, &ns, r);
    for (size_t i = 0; !reason && i < a.n; i++)
        if (a.e[i].name_len > 16 && memcmp(a.e[i].name, "word/embeddings/", 16) == 0) r->skip_bits |= DC_SKIP_EMBED;
    OxStats st;
    memset(&st, 0, sizeof st);
    for (size_t k = 0; !reason && k < ns; k++) {
        uint8_t *x = NULL, *o = NULL;
        size_t xn = 0, on = 0;
        if ((rc = zc_extract(&a, story[k], &x, &xn)) != ZC_OK) { reason = zc_reason(rc); break; }
        rc = ox_convert_part(OX_DOCX_STORY, x, xn, eflags, &o, &on, NULL, NULL, &st);
        dc_wipe_free(x, xn ? xn : 1);
        if (rc) { reason = ox_reason(rc); break; }
        if (o) { rep[story[k]].data = o; rep[story[k]].len = on; r->parts_converted++; }
    }
    r->words_changed = st.words_changed;
    r->chunks_skipped = st.chunks_skipped;
    if (st.field_skipped) r->skip_bits |= DC_SKIP_FIELD;
    int res = DC_E;
    if (!reason) {
        if (!r->words_changed) res = DC_NOCHANGE;
        else if ((rc = zc_write(&a, rep, out, outn)) != ZC_OK) reason = zc_reason(rc);
        else res = DC_OK;
    }
    if (rep) {
        for (size_t i = 0; i < a.n; i++) if (rep[i].data) dc_wipe_free((void *)rep[i].data, rep[i].len);
        dc_wipe_free(rep, (a.n ? a.n : 1) * sizeof *rep);
    }
    if (story) dc_wipe_free(story, (a.n ? a.n : 1) * sizeof *story);
    if (ct) dc_wipe_free(ct, ctn ? ctn : 1);
    zc_close(&a);
    r->reason = reason;
    return reason ? DC_E : res;
}

int dc_convert(int kind, const uint8_t *in, size_t n, unsigned eflags, uint8_t **out, size_t *outn, DcReport *r)
{
    static const uint8_t CFB[8] = { 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1 };
    DcReport dummy;
    if (!r) r = &dummy;
    memset(r, 0, sizeof *r);
    if (!out || !outn || (!in && n) || (eflags & ~ENGINE_TUTUQ)) { r->reason = DC_R_KIND; return DC_E; }
    *out = NULL; *outn = 0;
    if (n >= 8 && memcmp(in, CFB, 8) == 0) { r->reason = DC_R_CFB; return DC_E; }   /* kengaytmadan OLDIN */
    if (kind == DC_DOCX) return conv_docx(in, n, eflags, out, outn, r);
    if (kind != DC_TXT) { r->reason = DC_R_KIND; return DC_E; }
    uint32_t w = 0;
    int enc = 0, rc = tf_convert(in, n, eflags, out, outn, &enc, &w);
    r->txt_enc = enc > 0 ? enc : 0;
    r->words_changed = w;
    if (rc == 0) {
        if (!w) return DC_NOCHANGE;
        r->parts_converted = 1;
        return DC_OK;
    }
    r->reason = rc == TF_EUTF32 ? DC_R_UTF32 : rc == TF_EMIXED ? DC_R_TXTMIXED : rc == TF_ENOMEM ? DC_R_NOMEM
              : rc == TF_ETOOBIG ? DC_R_TOOBIG : DC_R_TXTENC;
    return DC_E;
}
