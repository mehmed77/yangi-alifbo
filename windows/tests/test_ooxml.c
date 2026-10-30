/*
 * M6 (Lemma L1), M7 (ox_redistribute xossasi), M8 (namunalar: tahrirlar, tokenlar, himoyalangan baytlar, paragraf tengligi,
 * kutilgan natijalar).  ./build/test_ooxml ../shared/vectors/convert.tsv tests/docs/src
 */
#include <dirent.h>
#include "doc_testlib.h"
#include "../src/ooxml.h"
#include "../src/xmlscan.h"
#include "../src/docconv.h"

static unsigned long long rs = 0x9E3779B97F4A7C15ull;
static unsigned rnd(unsigned n) { rs ^= rs << 13; rs ^= rs >> 7; rs ^= rs << 17; return (unsigned)(rs % n); }

static int sp(u16char c) { return (engine_uni_props(c) & 8) != 0; }

static size_t eng(const u16char *s, size_t n, u16char *d) { return engine_text16(s, n, d, 2 * n + 1, 0); }

/* Bo'shliq bo'yicha bo'lib o'girish (Lemma L1 ning o'ng tomoni) */
static size_t chunked(const u16char *s, size_t n, u16char *d)
{
    size_t j = 0;
    for (size_t i = 0; i < n;) {
        if (sp(s[i])) { d[j++] = s[i++]; continue; }
        size_t e = i;
        while (e < n && !sp(s[e])) e++;
        j += eng(s + i, e - i, d + j);
        i = e;
    }
    return j;
}

/* ---------- korpus: convert.tsv + tasodifiy ---------- */
static int hexv(u16char h) { return h >= '0' && h <= '9' ? h - '0' : h >= 'A' && h <= 'F' ? h - 'A' + 10 : -1; }
static size_t unescape16(const u16char *in, size_t n, u16char *out)
{
    size_t k = 0;
    for (size_t i = 0; i < n; i++) {
        if (in[i] != '\\') { out[k++] = in[i]; continue; }
        u16char e = in[++i];
        if (e == '\\') out[k++] = '\\'; else if (e == 't') out[k++] = '\t'; else if (e == 'n') out[k++] = '\n'; else if (e == 'r') out[k++] = '\r';
        else if (e == 'u' || e == 'U') {
            int l = e == 'u' ? 4 : 8; unsigned long v = 0;
            for (int d = 1; d <= l; d++) v = v * 16 + (unsigned long)hexv(in[i + (size_t)d]);
            i += (size_t)l;
            if (v >= 0x10000) { v -= 0x10000; out[k++] = (u16char)(0xD800 + (v >> 10)); out[k++] = (u16char)(0xDC00 + (v & 0x3FF)); }
            else out[k++] = (u16char)v;
        }
    }
    return k;
}

#define MAXC 4096
static u16char *corp[2000];
static size_t corn[2000];
static int ncorp;

static void load_tsv(const char *path)
{
    FILE *f = fopen(path, "rb");
    check(f != NULL, "convert.tsv ochildi");
    if (!f) return;
    static char line[8192];
    static u16char raw[8192];
    while (fgets(line, sizeof line, f) && ncorp < 2000) {
        if (strncmp(line, "text\t", 5) && strncmp(line, "cyr\t", 4)) continue;
        line[strcspn(line, "\n")] = 0;
        char *fld[6]; int nf = 0;
        for (char *q = line; nf < 6;) { fld[nf++] = q; q = strchr(q, '\t'); if (!q) break; *q++ = 0; }
        size_t need = 0;
        engine_utf8_to16(fld[3], strlen(fld[3]), raw, 8192, 0, &need, NULL);
        corp[ncorp] = malloc(MAXC * 2);
        corn[ncorp] = unescape16(raw, need, corp[ncorp]);
        ncorp++;
    }
    fclose(f);
}

static const u16char POOL[] = {
    'a', 'b', 'd', 'e', 'i', 'k', 'l', 'm', 'n', 'r', 't', 'u', 'y', 'z', 'q', 'x', 's', 'h', 'c', 'o', 'g', 's', 'h', 'c', 'o', 'g',
    'S', 'H', 'C', 'O', 'G', 'w', 'W', '.', '@', ':', '/', '1', '9', ',', '-', '"',
    0x27, 0x60, 0x2018, 0x2019, 0x02BB, 0x02BC,
    0x430, 0x435, 0x451, 0x438, 0x43E, 0x443, 0x44E, 0x44F, 0x446, 0x448, 0x447, 0x44C, 0x44A, 0x45E, 0x49B, 0x493, 0x4B3, 0x441,
    0x410, 0x415, 0x401, 0x426, 0x428, 0x42F, 0x42C, 0x42E, 0x41D, 0x423, 0x421, 0x4B2,
    ' ', ' ', ' ', 0x00A0, 0x2007, 0x202F, 0x3000, '\t', '\r', '\n', 0x0085, 0x2028, 0xFFFC, 0x00AD, 0x2011, 0xD83D /* + DE00 */,
};

static size_t rand_str(u16char *s)
{
    size_t n = 0, len = rnd(60);
    if (rnd(5) == 0) {      /* texnik bo'laklar */
        static const char *T[] = { "www.", "://", "@", "https://shahar.uz", "info@shahar.uz" };
        const char *t = T[rnd(5)];
        for (; *t; t++) s[n++] = (u16char)*t;
    }
    for (size_t i = 0; i < len; i++) {
        u16char c = POOL[rnd(sizeof POOL / sizeof POOL[0])];
        if (c == 0xD83D) { s[n++] = 0xD83D; s[n++] = 0xDE00; } else s[n++] = c;
    }
    return n;
}

/* ---------- M7 ---------- */
static const u16char PHS[] = { 0xFFFC, 0x00AD, 0x2011, '\t', '\n' };
static long m7_cases, m7_ph, m7_skipped;

static int m7_one(const u16char *s, size_t n, int with_ph)
{
    OxPiece pc[32];
    u16char phv[32];
    size_t k = 0, i = 0;
    int parts = 1 + (int)rnd(8);
    while (i < n || k == 0) {
        size_t rem = n - i, l = parts > 1 && rem ? 1 + rnd((unsigned)rem) : rem;
        if (--parts <= 0) l = rem;
        pc[k].s = s + i; pc[k].n = l; pc[k].node = (int)k; k++;
        i += l;
        if (with_ph && i < n && rnd(2) && k < 30) { phv[k] = PHS[rnd(5)]; pc[k].s = &phv[k]; pc[k].n = 1; pc[k].node = -1; k++; }
        if (k >= 30) { pc[k - 1].n += n - i; i = n; }
    }
    /* P = birikma (joy egallovchilar bilan) */
    static u16char P[2 * MAXC], E[4 * MAXC], R[4 * MAXC];
    size_t L = 0;
    for (size_t q = 0; q < k; q++) { memcpy(P + L, pc[q].s, pc[q].n * 2); L += pc[q].n; }
    u16char *out = NULL;
    size_t on[32];
    OxStats st; memset(&st, 0, sizeof st);
    if (ox_redistribute(pc, k, 0, &out, on, &st) != OX_OK) return 0;
    size_t r = 0, off = 0;
    int ok = 1;
    for (size_t q = 0; q < k; q++) {
        if (pc[q].node < 0) { if (on[q]) ok = 0; R[r++] = pc[q].s[0]; continue; }
        memcpy(R + r, out + off, on[q] * 2); r += on[q]; off += on[q];
    }
    dc_wipe_free(out, (2 * L + 1) * 2);
    if (!ok) return 0;
    int ph = 0;
    for (size_t q = 0; q < k; q++) if (pc[q].node < 0) ph = 1;
    m7_cases++; if (ph) m7_ph++;
    m7_skipped += st.chunks_skipped;
    if (!ph) {
        size_t m = eng(P, L, E);
        return st.chunks_skipped == 0 && m == r && memcmp(E, R, m * 2) == 0;
    }
    /* joy egallovchili: har bo'lak — engine(bo'lak) yoki aynan eski */
    size_t a = 0, j = 0, bad_eq = 0;
    while (a < L) {
        if (sp(P[a])) { if (j >= r || R[j] != P[a]) return 0; a++; j++; continue; }
        size_t b = a;
        while (b < L && !sp(P[b])) b++;
        size_t m = eng(P + a, b - a, E);
        size_t c = j;
        while (c < r && !sp(R[c])) c++;
        int multi = 0;
        (void)multi;
        if (!(c - j == m && memcmp(R + j, E, m * 2) == 0)) {
            if (!(c - j == b - a && memcmp(R + j, P + a, (b - a) * 2) == 0)) return 0;
            bad_eq++;
        }
        a = b; j = c;
    }
    return j == r && bad_eq <= st.chunks_skipped;
}

/* ---------- M8 ---------- */
typedef struct { size_t cs, ce, st_end; } TRange;     /* w:t mazmuni [cs, ce), start-teg oxiri ('>' o'rni) */

static size_t t_ranges(const uint8_t *x, size_t n, TRange *tr, size_t cap)
{
    XmlScan *s;
    if (xs_init(&s, x, n)) return 0;
    XmlTok t;
    size_t k = 0, open = (size_t)-1;
    while (xs_next(s, &t) == XS_OK && t.type != XT_EOF) {
        if (t.type == XT_START && t.ns == XS_NS_W && xs_local_is(s, &t, "t") && k < cap) { tr[k].cs = t.off + t.len; tr[k].st_end = t.off + t.len - 1; open = k++; }
        else if (t.type == XT_END && open != (size_t)-1 && xs_local_is(s, &t, "t") && t.ns == XS_NS_W) { tr[open].ce = t.off; open = (size_t)-1; }
    }
    xs_free(s);
    return k;
}

static const char PRES[] = " xml:space=\"preserve\"";

/* (c): tokenlar ketma-ketligi — w:t mazmunidan tashqari aynan; start-tegga faqat PRES qo'shilishi mumkin */
static int same_tokens(const uint8_t *a, size_t an, const uint8_t *b, size_t bn)
{
    XmlScan *s1, *s2;
    if (xs_init(&s1, a, an) || xs_init(&s2, b, bn)) return 0;
    XmlTok x, y;
    int ok = 1, in_t = 0;
    for (;;) {
        int r1 = xs_next(s1, &x), r2 = xs_next(s2, &y);
        if (r1 || r2) { ok = 0; break; }
        if (x.type == XT_EOF || y.type == XT_EOF) { ok = x.type == y.type; break; }
        if (in_t && x.type == XT_TEXT && y.type != XT_TEXT) {   /* mazmun bo'shab qoldi */
            if (y.type != XT_END) { ok = 0; break; }
            if (xs_next(s1, &x) || x.type != XT_END) { ok = 0; break; }
            in_t = 0; continue;
        }
        if (in_t && y.type == XT_TEXT && x.type != XT_TEXT) {   /* bo'sh tugun to'ldi */
            if (xs_next(s2, &y) || y.type != XT_END || x.type != XT_END) { ok = 0; break; }
            in_t = 0; continue;
        }
        if (x.type != y.type || x.name_len != y.name_len || memcmp(a + x.name_off, b + y.name_off, x.name_len)) { ok = 0; break; }
        if (x.type == XT_TEXT && in_t) continue;
        if (x.len == y.len && memcmp(a + x.off, b + y.off, x.len) == 0) {}
        else if (x.type == XT_START && y.len == x.len + sizeof PRES - 1 && memcmp(a + x.off, b + y.off, x.len - 1) == 0
                 && memcmp(b + y.off + x.len - 1, PRES, sizeof PRES - 1) == 0) {}
        else { ok = 0; break; }
        if (x.type == XT_START && x.ns == XS_NS_W && xs_local_is(s1, &x, "t")) in_t = 1;
        if (x.type == XT_END) in_t = 0;
    }
    xs_free(s1); xs_free(s2);
    return ok;
}

/* (e) paragraf matnlari (o'giriladigan w:t + joy egallovchilar) — test tomonidagi mustaqil yig'uvchi */
typedef struct { u16char *s; size_t n; } Par;
static size_t paras(const uint8_t *x, size_t n, Par *out, size_t cap)
{
    XmlScan *s;
    if (xs_init(&s, x, n)) return 0;
    XmlTok t;
    size_t np = 0, st[64], nst = 0, runs[64];
    int del = 0, fc = 0, fst[64], nf = 0, kind[300] = { 0 }, tin = -1;
    static const char *PHN[] = { "tab", "ptab", "br", "cr", "noBreakHyphen", "softHyphen", "sym", "drawing", "pict", "object",
                                 "footnoteReference", "endnoteReference", "commentReference", "footnoteRef", "endnoteRef", "separator",
                                 "continuationSeparator" };
    static const u16char PHU[] = { '\t', '\t', '\n', '\n', 0x2011, 0xAD, 0xFFFC, 0xFFFC, 0xFFFC, 0xFFFC, 0xFFFC, 0xFFFC, 0xFFFC, 0xFFFC, 0xFFFC, 0xFFFC, 0xFFFC };
    while (xs_next(s, &t) == XS_OK && t.type != XT_EOF) {
        int d = xs_depth(s);
        if (t.type == XT_TEXT && tin >= 0) {
            size_t need = 0;
            xs_text_decode(x + t.off, t.len, NULL, 0, &need);
            Par *p = &out[tin];
            xs_text_decode(x + t.off, t.len, p->s + p->n, need, &need);
            p->n += need;
            continue;
        }
        if (t.type != XT_START && t.type != XT_EMPTY && t.type != XT_END) continue;
        int w = t.ns == XS_NS_W;
        if (t.type == XT_END) {
            int k = kind[d + 1];
            if (k == 1) nst--; else if (k == 2) runs[nst - 1]--; else if (k == 3) del--; else if (k == 4) tin = -1;
            continue;
        }
        if (w && xs_local_is(s, &t, "fldChar")) {
            size_t vo, vl;
            if (xs_attr_ns(s, &t, XS_NS_W, "fldCharType", &vo, &vl)) {
                if (vl == 5) { fst[nf++] = 0; fc++; }
                else if (vl == 8 && nf && fst[nf - 1] == 0) { fst[nf - 1] = 1; fc--; }
                else if (vl == 3 && nf) { if (fst[nf - 1] == 0) fc--; nf--; }
            }
        }
        if (w && nst && runs[nst - 1] > 0)
            for (int i = 0; i < 17; i++) if (xs_local_is(s, &t, PHN[i])) { Par *p = &out[st[nst - 1]]; p->s[p->n++] = PHU[i]; }
        if (t.type == XT_EMPTY) continue;
        int k = 0;
        if (w && xs_local_is(s, &t, "p") && np < cap) { out[np].s = malloc(65536 * 2); out[np].n = 0; st[nst] = np++; runs[nst++] = 0; k = 1; }
        else if (w && xs_local_is(s, &t, "r")) { if (nst) runs[nst - 1]++; k = 2; }
        else if (w && (xs_local_is(s, &t, "del") || xs_local_is(s, &t, "moveFrom"))) { del++; k = 3; }
        else if (w && xs_local_is(s, &t, "t") && !del && !fc && nst) { tin = (int)st[nst - 1]; k = 4; }
        kind[d] = k;
    }
    xs_free(s);
    return np;
}

static int para_ok(const Par *a, const Par *b)
{
    static u16char E[200000];
    size_t i = 0, j = 0;
    while (i < a->n) {
        if (sp(a->s[i])) { if (j >= b->n || b->s[j] != a->s[i]) return 0; i++; j++; continue; }
        size_t e = i;
        while (e < a->n && !sp(a->s[e])) e++;
        size_t m = eng(a->s + i, e - i, E), c = j;
        while (c < b->n && !sp(b->s[c])) c++;
        if (!(c - j == m && memcmp(b->s + j, E, m * 2) == 0) && !(c - j == e - i && memcmp(b->s + j, a->s + i, (e - i) * 2) == 0)) return 0;
        i = e; j = c;
    }
    return j == b->n;
}

static uint8_t *slurp(const char *p, size_t *n)
{
    FILE *f = fopen(p, "rb");
    if (!f) return NULL;
    fseek(f, 0, SEEK_END); long l = ftell(f); fseek(f, 0, SEEK_SET);
    uint8_t *b = malloc((size_t)l + 1);
    *n = fread(b, 1, (size_t)l, f);
    fclose(f);
    return b;
}

static int hasb(const uint8_t *o, size_t on, const char *n)
{
    size_t m = strlen(n);
    for (size_t i = 0; o && i + m <= on; i++) if (memcmp(o + i, n, m) == 0) return 1;
    return 0;
}

static int nexpect;
static void expect_has(const uint8_t *o, size_t on, const char *needle, const char *what)
{
    size_t m = strlen(needle);
    int ok = 0;
    for (size_t i = 0; o && i + m <= on && !ok; i++) ok = memcmp(o + i, needle, m) == 0;
    if (!ok) printf("  kutilgan topilmadi: %s\n", needle);
    check(ok, what);
    nexpect++;
}

static uint8_t *last_out;
static size_t last_n;

/* Bitta qism: (a)–(e); natija last_out ga (keyingi expect_has uchun) */
static int part(const char *path, const char *label)
{
    size_t n;
    uint8_t *x = slurp(path, &n);
    if (!x) { check(0, path); return 0; }
    uint8_t *o = NULL; size_t on = 0; OxEdit *ed = NULL; size_t ne = 0; OxStats st; memset(&st, 0, sizeof st);
    int rc = ox_convert_part(OX_DOCX_STORY, x, n, 0, &o, &on, &ed, &ne, &st);
    char what[300];
    snprintf(what, sizeof what, "M8 %s: ox_convert_part OK", label);
    check(rc == OX_OK, what);
    if (last_out) free(last_out);
    last_out = NULL; last_n = 0;
    if (rc) { free(x); return 0; }
    if (!o) { last_out = x; last_n = n; return 1; }   /* o'zgarishsiz: natija = asl */
    /* (a) har tahrir — w:t mazmuni yoki start-tegga PRES; (b) qo'llash = natija */
    static TRange tr[20000];
    size_t nt = t_ranges(x, n, tr, 20000);
    int a_ok = 1, b_ok = 1;
    uint8_t *rec = malloc(on + 1);
    size_t r = 0, w = 0;
    for (size_t i = 0; i < ne; i++) {
        int hit = 0;
        for (size_t q = 0; q < nt && !hit; q++) {
            if (ed[i].len == 0 && ed[i].off == tr[q].st_end && ed[i].rep_len == sizeof PRES - 1 && memcmp(o + ed[i].rep_off, PRES, ed[i].rep_len) == 0) hit = 1;
            if (ed[i].off == tr[q].cs && ed[i].off + ed[i].len == tr[q].ce) hit = 1;
        }
        if (!hit) a_ok = 0;
        if (ed[i].off < r || ed[i].rep_off != w + (ed[i].off - r)) b_ok = 0;
        memcpy(rec + w, x + r, ed[i].off - r); w += ed[i].off - r;
        memcpy(rec + w, o + ed[i].rep_off, ed[i].rep_len); w += ed[i].rep_len;
        r = ed[i].off + ed[i].len;
    }
    memcpy(rec + w, x + r, n - r); w += n - r;
    b_ok = b_ok && w == on && memcmp(rec, o, on) == 0;
    free(rec);
    snprintf(what, sizeof what, "M8(a) %s: tahrirlar faqat w:t mazmuni yoki xml:space qo'shish", label); check(a_ok, what);
    snprintf(what, sizeof what, "M8(b) %s: tahrirlarni qo'llash natijani aynan beradi", label); check(b_ok, what);
    snprintf(what, sizeof what, "M8(c,d) %s: tokenlar, nomlar, atributlar, w:t dan tashqari baytlar aynan", label); check(same_tokens(x, n, o, on), what);
    static Par pa[4096], pb[4096];
    size_t na = paras(x, n, pa, 4096), nb = paras(o, on, pb, 4096);
    int e_ok = na == nb;
    for (size_t i = 0; i < na && e_ok; i++) e_ok = para_ok(&pa[i], &pb[i]);
    for (size_t i = 0; i < na; i++) free(pa[i].s);
    for (size_t i = 0; i < nb; i++) free(pb[i].s);
    snprintf(what, sizeof what, "M8(e) %s: har paragraf — engine(bo'lak) yoki aynan eski (%zu paragraf)", label, na); check(e_ok, what);
    dc_wipe_free(ed, ne * sizeof *ed);
    free(x);
    last_out = malloc(on); memcpy(last_out, o, on); last_n = on;
    dc_wipe_free(o, on);
    return 1;
}

#define HAS(s, w) expect_has(last_out, last_n, s, w)

static void samples(const char *dir)
{
    char p[1024];
#define PART(sample, file) (snprintf(p, sizeof p, "%s/%s/word/%s", dir, sample, file), part(p, sample "/" file))
    PART("split_runs", "document.xml");
    HAS("<w:t>Toş</w:t></w:r><w:r><w:rPr><w:b/></w:rPr><w:t>kent</w:t>", "f1 Tosh|kent → Toş|kent (chegara saqlanadi)");
    HAS("<w:t xml:space=\"preserve\"> şahri</w:t>", "f2 ' shahri' → ' şahri'");
    HAS("<w:t>ş</w:t></w:r><w:r><w:rPr><w:i/></w:rPr><w:t></w:t></w:r><w:r><w:t>ahar</w:t>", "f3 s|h|ahar → ş||ahar (birinchi run)");
    HAS("<w:t>YUNUS</w:t></w:r><w:r><w:t></w:t>", "f4 Ю|НУС → YUNUS| (birlashtirish)");
    HAS("<w:t>öğil</w:t></w:r><w:r><w:t></w:t></w:r><w:r><w:t xml:space=\"preserve\"> bola</w:t>", "f5 o|'g'il → öğil|");
    HAS("<w:t>çoy</w:t></w:r><w:r><w:t xml:space=\"preserve\"> içdik.</w:t>", "f6 choy, ichdik");
    HAS("<w:t>ş</w:t></w:r><w:r><w:t xml:space=\"preserve\"> kent</w:t>", "f7 s|h kent → ş| kent + xml:space qo'shildi");
    PART("hyperlink", "document.xml");
    HAS("<w:t>https://</w:t></w:r><w:r><w:t>shahar.uz</w:t>", "f8 https://|shahar.uz o'zgarmaydi (run'larga bo'lingan URL)");
    HAS("w:anchor=\"shbosh\"><w:r><w:t>Boş sahifa</w:t>", "f9 w:anchor aynan, ko'rinadigan matn o'giriladi");
    HAS("<w:t>Poçta: info@shahar.uz yoki www.</w:t></w:r><w:r><w:t>choy.uz</w:t>", "f10 email va www.|choy.uz o'zgarmaydi");
    PART("fields", "document.xml");
    HAS("w:instr=\" DOCPROPERTY Shahar \\* MERGEFORMAT \"><w:r><w:t>Toşkent</w:t>", "f11 fldSimple: instr aynan, natija o'giriladi");
    HAS("HYPERLINK \"https://shahar.uz\" </w:instrText>", "f12 instrText aynan");
    HAS("<w:t>Çoyxona</w:t>", "f13 murakkab maydon natijasi o'giriladi");
    HAS("<w:t>shu kod</w:t>", "f14 ichma-ich maydon kodi ichidagi w:t tegilmaydi");
    HAS("<w:t>şu natija</w:t>", "f15 ichma-ich maydon natijasi o'giriladi");
    HAS("<w:t>Mundarija: şahar</w:t>", "f16 TOC natijasi (paragraflararo maydon)");
    HAS("<w:t>Ikkinçi qator: çoy</w:t>", "f17 TOC 2-paragraf");
    HAS("<w:t>Maydondan keyin: şahar</w:t>", "f18 maydondan keyingi matn");
    PART("track_changes", "document.xml");
    HAS("<w:t>şoşilinç</w:t>", "f19 w:ins o'giriladi");
    HAS("<w:delText>chiqish</w:delText>", "f20 w:delText tegilmaydi");
    HAS("<w:moveFrom w:id=\"3\" w:author=\"Test\" w:date=\"2026-10-30T12:00:00Z\"><w:r><w:t>ko'cha</w:t>", "f21 w:moveFrom tegilmaydi");
    HAS("<w:t>köça</w:t>", "f22 w:moveTo o'giriladi");
    HAS("<w:t>Toş</w:t></w:r><w:del", "f23 Tos|del|h → o'chirilgan matn ko'rinmaydi, so'z birlashadi");
    PART("textbox_ac", "document.xml");
    {
        int c = 0;
        for (size_t i = 0; last_out && i + 25 <= last_n; i++) if (memcmp(last_out + i, "Matn oynasi: şahar", 19) == 0) c++;
        check(c == 2, "f24 mc:Choice VA mc:Fallback ichidagi matn oynasi o'giriladi (2 marta)"); nexpect++;
    }
    HAS("<w:t>Gas</w:t>", "f25 Gas|obyekt|h — obyekt orqali s+h birikmaydi");
    HAS("<w:t>Oynadan keyin: çoy</w:t>", "f26 keyingi paragraf");
    PART("comments", "document.xml");
    HAS("<w:t>Şahar</w:t>", "f27 izoh belgisi oldidagi so'z");
    HAS("<w:t>çi</w:t>", "f28 izoh belgisidan keyingi bo'lak");
    PART("comments", "comments.xml");
    HAS("<w:t>Izoh: şu joyni tekşiring</w:t>", "f29 izoh qismi (comments.xml)");
    PART("header_footer", "header1.xml");
    HAS("<w:t>Sarlavha: Toşkent şahri</w:t>", "f30 sarlavha (header)");
    PART("header_footer", "footer1.xml");
    HAS("<w:t xml:space=\"preserve\">Çop etildi, sahifa </w:t>", "f31 pastki kolontitul (footer)");
    PART("header_footer", "document.xml");
    PART("footnotes_endnotes", "footnotes.xml");
    HAS("<w:t xml:space=\"preserve\"> Manba: şahar kutubxonasi.</w:t>", "f32 pastki izoh");
    PART("footnotes_endnotes", "endnotes.xml");
    HAS("<w:t xml:space=\"preserve\"> Oxirgi izoh: çoy.</w:t>", "f33 oxirgi izoh");
    PART("footnotes_endnotes", "document.xml");
    HAS("<w:endnoteReference w:id=\"1\"/></w:r><w:r><w:t>ş</w:t>", "f34 izoh havolasidan keyingi so'z");
    PART("symbols", "document.xml");
    HAS("<w:t>s</w:t><w:tab/><w:t>h</w:t>", "f35 s|tab|h — birikmaydi");
    HAS("<w:t>s</w:t></w:r><w:r><w:sym w:font=\"Wingdings\" w:char=\"F04A\"/></w:r><w:r><w:t>h</w:t>", "f36 s|sym|h — birikmaydi, w:sym aynan");
    HAS("<w:t>Toş</w:t><w:softHyphen/><w:t>kent</w:t>", "f37 yumshoq defis");
    HAS("<w:t>öğil</w:t><w:noBreakHyphen/><w:t>qiz</w:t>", "f38 ajralmas defis");
    HAS("<w:t>ş</w:t><w:br/><w:t>ç</w:t>", "f39 qator uzilishi");
    HAS("<w:tab w:val=\"left\" w:pos=\"720\"/></w:tabs></w:pPr><w:r><w:t>Çoy</w:t><w:tab/><w:t>şakar</w:t>", "f40 tabulyatsiya (pPr tabs — joy egallovchi emas)");
    HAS("<w:t>Ga</w:t></w:r><w:r><w:t>s</w:t></w:r><w:r><w:sym w:font=\"Symbol\" w:char=\"F0B7\"/><w:t>hi</w:t>", "f41 s|sym|hi — o'zgarmaydi");
    PART("entities", "document.xml");
    HAS("<w:t>Toş &amp; Çoy &lt;1&gt; it's</w:t>", "f42 entity'li matn: &amp; saqlanadi");
    HAS("<w:t>A &amp; B &#x3C;tegilmaydi&#62;</w:t>", "f43 o'zgarmagan tugunda entity shakllari aynan");
    HAS("<w:t>şahar \xF0\x9F\x98\x80 şahar</w:t>", "f44 surrogatli emoji yonida so'z");
    PART("preserve", "document.xml");
    HAS("<w:t xml:space=\"preserve\"> ş</w:t>", "f45 <w:t xml:space=\"preserve\"> sh</w:t>");
    HAS("<w:t>ş</w:t></w:r><w:r><w:t xml:space=\"preserve\"> kent</w:t>", "f46 xml:space qo'shiladi");
    PART("cyr_mixed", "document.xml");
    HAS("<w:t>Toşkent şahri — Özbekiston Respublikasi poytaxti.</w:t>", "f47 kirill gap");
    HAS("<w:t xml:space=\"preserve\">Şahar va Taşkent, </w:t></w:r><w:r><w:t>Söz va harf.</w:t>", "f48 aralash lotin/kirill");
    HAS("<w:t>Manzil: www.shahar.uz, poçta: info@example.com, https://shop.uz/choy</w:t>", "f49 URL/email kirill bilan bir qatorda");
    HAS("YUNUS, Yunus.", "f50 ЮНУС → YUNUS, Юнус → Yunus");
    PART("table", "document.xml");
    HAS("<w:t>Jadval: maktab öquvçilari</w:t>", "f51 jadvaldan oldingi paragraf");
    HAS("<w:t>Şahar</w:t></w:r></w:p></w:tc><w:tc><w:tcPr><w:tcW w:w=\"4000\" w:type=\"dxa\"/></w:tcPr><w:p><w:r><w:t>Toşkent</w:t>", "f52 jadval kataklari");
    HAS("<w:t>çöl</w:t>", "f53 ichma-ich jadval");
    HAS("<w:t>Özbekiston</w:t>", "f54 kirill katak");
    PART("glossary", "document.xml");
    HAS("<w:t>Asosiy: şahar</w:t>", "f55 glossary namunasining asosiy hujjati");
    PART("nochange", "document.xml");
    {
        snprintf(p, sizeof p, "%s/nochange/word/document.xml", dir);
        size_t n; uint8_t *x = slurp(p, &n), *o = (uint8_t *)1; size_t on = 1; OxStats st; memset(&st, 0, sizeof st);
        int rc = ox_convert_part(OX_DOCX_STORY, x, n, 0, &o, &on, NULL, NULL, &st);
        check(rc == OX_OK && o == NULL && on == 0 && st.words_changed == 0, "f56 yangi alifbodagi hujjat — o'zgarish yo'q, natija yo'q"); nexpect++;
        free(x);
    }
    {
        snprintf(p, sizeof p, "%s/strict/word/document.xml", dir);
        size_t n; uint8_t *x = slurp(p, &n), *o; size_t on;
        check(ox_convert_part(OX_DOCX_STORY, x, n, 0, &o, &on, NULL, NULL, NULL) == OX_ESTRICT, "f57 Strict URI → OX_ESTRICT"); nexpect++;
        free(x);
        snprintf(p, sizeof p, "%s/dtd/word/document.xml", dir);
        x = slurp(p, &n);
        check(ox_convert_part(OX_DOCX_STORY, x, n, 0, &o, &on, NULL, NULL, NULL) == XS_EDTD, "f58 DOCTYPE → XS_EDTD"); nexpect++;
        free(x);
    }
    printf("  M8: kutilgan natijalar %d holat\n", nexpect);
    check(nexpect >= 15, "M8(f): kutilgan natijalar ≥ 15 holat");
}

int main(int argc, char **argv)
{
    const char *tsv = argc > 1 ? argv[1] : "../shared/vectors/convert.tsv";
    const char *dir = argc > 2 ? argv[2] : "tests/docs/src";
    load_tsv(tsv);
    /* M6 */
    {
        static u16char s[MAXC], a[2 * MAXC + 2], b[2 * MAXC + 2];
        long diff = 0, tot = 0;
        for (int i = 0; i < ncorp; i++) {
            size_t m1 = eng(corp[i], corn[i], a), m2 = chunked(corp[i], corn[i], b);
            if (m1 != m2 || memcmp(a, b, m1 * 2)) diff++;
            tot++;
        }
        for (int it = 0; it < 100000; it++) {
            size_t n = rand_str(s);
            size_t m1 = eng(s, n, a), m2 = chunked(s, n, b);
            if (m1 != m2 || memcmp(a, b, m1 * 2)) diff++;
            tot++;
        }
        printf("  M6: %ld satr (convert.tsv %d + 100 000 tasodifiy), farq %ld\n", tot, ncorp, diff);
        check(ncorp >= 239 && diff == 0, "M6 Lemma L1: engine_text16(s) == bo'shliq bo'yicha bo'lib o'girish — farq 0");
    }
    /* M7 */
    {
        static u16char s[MAXC];
        long bad0 = 0, bad1 = 0;
        for (int i = 0; i < ncorp; i++) {
            if (!m7_one(corp[i], corn[i], 0)) bad0++;
            if (!m7_one(corp[i], corn[i], 1)) bad1++;
        }
        for (int it = 0; it < 50000; it++) {
            size_t n = rand_str(s);
            if (!m7_one(s, n, 0)) bad0++;
            if (!m7_one(s, n, 1)) bad1++;
        }
        printf("  M7: %ld holat (joy egallovchili %ld), o'tkazilgan bo'laklar %ld\n", m7_cases, m7_ph, m7_skipped);
        check(bad0 == 0, "M7: joy egallovchisiz — chunks_skipped 0 va concat(yangi) == engine(concat(eski))");
        check(bad1 == 0, "M7: joy egallovchili — har bo'lak engine(bo'lak) yoki aynan eski, joy egallovchiga yozilmaydi");
    }
    /* M7 qo'shimcha: aniq holatlar */
    {
        u16char t1[] = { 'T', 'o', 's', 'h' }, t2[] = { 'k', 'e', 'n', 't' }, ph = 0xFFFC, h[] = { 'h' }, s1[] = { 's' };
        OxPiece pc[3] = { { t1, 4, 0 }, { t2, 4, 1 } };
        u16char *o; size_t on[3]; OxStats st; memset(&st, 0, sizeof st);
        check(ox_redistribute(pc, 2, 0, &o, on, &st) == OX_OK && on[0] == 3 && on[1] == 4 && memcmp(o, u"Toşkent", 14) == 0 && st.words_changed == 1,
              "M7: Tosh|kent → Toş|kent");
        dc_wipe_free(o, 17 * 2);
        OxPiece pq[3] = { { s1, 1, 0 }, { &ph, 1, -1 }, { h, 1, 1 } };
        memset(&st, 0, sizeof st);
        check(ox_redistribute(pq, 3, 0, &o, on, &st) == OX_OK && on[0] == 1 && on[1] == 0 && on[2] == 1 && o[0] == 's' && o[1] == 'h' && st.chunks_skipped == 0,
              "M7: s|obyekt|h — o'zgarmaydi, obyektga yozilmaydi");
        dc_wipe_free(o, 7 * 2);
        u16char ah[] = { 'h', 'a' };
        OxPiece pr[3] = { { s1, 1, 0 }, { ah, 2, 1 }, { &ph, 1, -1 } };
        memset(&st, 0, sizeof st);
        check(ox_redistribute(pr, 3, 0, &o, on, &st) == OX_OK && on[0] == 2 && on[1] == 0 && on[2] == 0 && o[0] == 0x15F && o[1] == 'a',
              "M7: s|ha|obyekt → şa|| (obyekt alohida guruh)");
        dc_wipe_free(o, 9 * 2);
    }
    /* 2-aylanish: xml:space="default" — qiymat almashtiriladi (ikkinchi atribut yo'q); yopilmagan maydon tiklanadi */
    {
#define WDOC(b) "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>" b "</w:body></w:document>"
        const char *x1 = WDOC("<w:p><w:r><w:t>Tos</w:t></w:r><w:r><w:t xml:space=\"default\">h kent</w:t></w:r></w:p>");
        uint8_t *o; size_t on; OxEdit *ed; size_t ne; OxStats st; memset(&st, 0, sizeof st);
        int rc = ox_convert_part(OX_DOCX_STORY, (const uint8_t *)x1, strlen(x1), 0, &o, &on, &ed, &ne, &st);
        int ok = rc == OX_OK && o && hasb(o, on, "<w:t xml:space=\"preserve\"> kent</w:t>") && !hasb(o, on, "default")
                 && ne == 3 && ed[1].len == 7 && ed[1].rep_len == 8;
        check(ok, "xml:space=\"default\" → qiymat \"preserve\" ga almashtiriladi, takror atribut yo'q");
        if (rc == OX_OK && o) { dc_wipe_free(o, on); dc_wipe_free(ed, ne * sizeof *ed); }
        const char *x2 = WDOC("<w:p><w:r><w:fldChar w:fldCharType=\"begin\"/></w:r><w:r><w:t>shahar</w:t></w:r></w:p>"
                              "<w:p><w:r><w:t>choy</w:t></w:r></w:p>");
        memset(&st, 0, sizeof st);
        rc = ox_convert_part(OX_DOCX_STORY, (const uint8_t *)x2, strlen(x2), 0, &o, &on, NULL, NULL, &st);
        check(rc == OX_OK && o && hasb(o, on, "<w:t>shahar</w:t>") && hasb(o, on, "<w:t>çoy</w:t>") && st.field_skipped == 1,
              "yopilmagan fldChar begin: paragraf oxirida tiklanadi — keyingi paragraf o'giriladi, field_skipped = 1");
        if (rc == OX_OK && o) dc_wipe_free(o, on);
        const char *x3 = WDOC("<w:p><w:r><w:fldChar w:fldCharType=\"begin\"/></w:r><w:r><w:instrText>TOC</w:instrText></w:r>"
                              "<w:r><w:fldChar w:fldCharType=\"separate\"/></w:r><w:r><w:t>shahar</w:t></w:r></w:p>"
                              "<w:p><w:r><w:t>choy</w:t></w:r><w:r><w:fldChar w:fldCharType=\"end\"/></w:r></w:p>");
        memset(&st, 0, sizeof st);
        rc = ox_convert_part(OX_DOCX_STORY, (const uint8_t *)x3, strlen(x3), 0, &o, &on, NULL, NULL, &st);
        check(rc == OX_OK && o && hasb(o, on, "şahar") && hasb(o, on, "çoy") && st.field_skipped == 0,
              "paragraflararo maydon natijasi (TOC) — tiklash ta'sir qilmaydi");
        if (rc == OX_OK && o) dc_wipe_free(o, on);
    }
    samples(dir);
    if (last_out) free(last_out);
    printf("test_ooxml: %d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
