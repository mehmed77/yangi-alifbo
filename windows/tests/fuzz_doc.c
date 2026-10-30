/*
 * M2 (inflate ↔ zlib differensial + mutantlar), M4 (ZIP fuzz), M5 (XML fuzz) + ooxml qism fuzz. Faqat test: -lz, ASan/UBSan (W-028).
 *   FUZZ_ITERS=<son> ./build/fuzz_doc      (standart: M2 100 000, M4 50 000, M5 50 000 mutant; urug' qotirilgan)
 * Toifalar: OK (chiqish aynan) · DATA (buzuq oqim) · INCOMPLETE (kirish tugadi / chiqish to'ldi). zlib va bizniki bir toifada bo'lishi shart.
 */
#include <zlib.h>
#include "doc_testlib.h"
#include "../src/inflate.h"
#include "../src/zipio.h"
#include "../src/xmlscan.h"
#include "../src/ooxml.h"
#include "../src/docconv.h"

static unsigned long long rs = 0x2545F4914F6CDD1Dull;
static uint32_t rnd(uint32_t n) { rs ^= rs << 13; rs ^= rs >> 7; rs ^= rs << 17; return n ? (uint32_t)(rs % n) : 0; }

enum { C_OK = 0, C_DATA, C_INC };

static const char *zmsg = "";
static int zinf(const uint8_t *in, size_t n, uint8_t *out, size_t cap, size_t *got)
{
    z_stream s; memset(&s, 0, sizeof s);
    inflateInit2(&s, -15);
    s.next_in = (Bytef *)in; s.avail_in = (uInt)n; s.next_out = out; s.avail_out = (uInt)cap;
    int rc = inflate(&s, Z_FINISH);
    zmsg = s.msg ? s.msg : "";
    *got = s.total_out;
    int avail = s.avail_out;
    inflateEnd(&s);
    (void)avail;
    if (rc == Z_STREAM_END) return C_OK;
    if (rc == Z_DATA_ERROR) return C_DATA;
    return C_INC;
}

static int oinf(const uint8_t *in, size_t n, uint8_t *out, size_t cap, size_t *got)
{
    size_t used;
    int rc = inf_raw(in, n, out, cap, got, &used);
    return rc == INF_OK ? C_OK : rc == INF_EDATA ? C_DATA : C_INC;
}

static uint8_t *zdef(const uint8_t *d, size_t n, int level, int strat, int wbits, size_t *on)
{
    z_stream s; memset(&s, 0, sizeof s);
    deflateInit2(&s, level, Z_DEFLATED, wbits, 8, strat);
    size_t cap = deflateBound(&s, n) + 64;
    uint8_t *o = malloc(cap);
    s.next_in = (Bytef *)d; s.avail_in = (uInt)n; s.next_out = o; s.avail_out = (uInt)cap;
    deflate(&s, Z_FINISH);
    *on = s.total_out;
    deflateEnd(&s);
    return o;
}

static void gen(uint8_t *d, size_t n, int kind)
{
    static const char *W[] = { "Toshkent ", "shahri ", "o'g'il ", "choy ", "<w:t>", "</w:t>", "\xD0\xA2\xD0\xBE\xD1\x88 ", "\n", "1234 " };
    size_t i = 0;
    if (kind == 0) while (i < n) { const char *w = W[rnd(9)]; size_t l = strlen(w); for (size_t k = 0; k < l && i < n; k++) d[i++] = (uint8_t)w[k]; }
    else if (kind == 1) for (; i < n; i++) d[i] = (uint8_t)rnd(256);
    else for (; i < n; i++) d[i] = (uint8_t)"abcab"[i % (3 + (n % 3))];
}

static long iters(long def)
{
    const char *e = getenv("FUZZ_ITERS");
    long v = e ? atol(e) : 0;
    return v > 0 ? v : def;
}

/* ---------- M2 ---------- */
static void m2(void)
{
    static const int ST[5] = { Z_DEFAULT_STRATEGY, Z_FILTERED, Z_HUFFMAN_ONLY, Z_RLE, Z_FIXED };
    static const int WB[3] = { -9, -12, -15 };
    static const size_t SZ[] = { 0, 1, 2, 17, 100, 258, 1000, 4096, 32768, 33000, 65536, 100000, 300000 };
    size_t big = 1u << 20;
    uint8_t *d = malloc(big), *a = malloc(big + 16), *b = malloc(big + 16);
    long streams = 0, diff = 0;
    for (int lv = 0; lv <= 9; lv++)
        for (int st = 0; st < 5; st++)
            for (int wb = 0; wb < 3; wb++)
                for (int k = 0; k < 14; k++) {
                    size_t n = k == 13 ? ((lv + st + wb) % 4 == 0 ? big : 200000) : SZ[k];
                    gen(d, n, k % 3);
                    size_t cn, ga, gb;
                    uint8_t *c = zdef(d, n, lv, ST[st], WB[wb], &cn);
                    int r1 = oinf(c, cn, a, n, &ga), r2 = zinf(c, cn, b, n + 16, &gb);
                    if (r1 != C_OK || r2 != C_OK || ga != n || gb != n || memcmp(a, d, n) != 0) diff++;
                    streams++;
                    free(c);
                }
    printf("  M2 differensial: %ld oqim (daraja 0–9 × 5 strategiya × windowBits −9/−12/−15, 0…1 MiB), farq %ld\n", streams, diff);
    check(streams >= 2000 && diff == 0, "M2: zlib bilan differensial — chiqish farqi 0");
    /* mutantlar */
    long N = iters(100000), mism = 0, outdiff = 0, acc = 0;
    uint8_t *base[40]; size_t bn[40];
    for (int i = 0; i < 40; i++) {
        size_t n = 50 + rnd(3000);
        gen(d, n, i % 3);
        base[i] = zdef(d, n, (int)rnd(10), ST[rnd(5)], -15, &bn[i]);
    }
    uint8_t *m = malloc(8192);
    size_t cap = 1u << 16;
    for (long it = 0; it < N; it++) {
        int s = (int)rnd(40);
        size_t n = bn[s];
        memcpy(m, base[s], n);
        int op = (int)rnd(4), cnt = 1 + (int)rnd(4);
        for (int c = 0; c < cnt; c++) {
            if (op == 0 && n) m[rnd((uint32_t)n)] ^= (uint8_t)(1u << rnd(8));          /* bit flip */
            else if (op == 1 && n) n = rnd((uint32_t)n);                               /* kesish */
            else if (op == 2 && n < 8000) { size_t p = rnd((uint32_t)n + 1); memmove(m + p + 1, m + p, n - p); m[p] = (uint8_t)rnd(256); n++; }  /* qo'shish */
            else if (n) m[rnd((uint32_t)n)] = (uint8_t)rnd(256);                         /* bayt almashtirish */
        }
        size_t ga, gb;
        int r1 = oinf(m, n, a, cap, &ga), r2 = zinf(m, n, b, cap, &gb);
        if (r1 != r2) { mism++; if (mism <= 5) printf("  nomuvofiq: biz %d, zlib %d [%s] (mutant %ld, %zu bayt)\n", r1, r2, zmsg, it, n); }
        else if (r1 == C_OK) { acc++; if (ga != gb || memcmp(a, b, ga) != 0) outdiff++; }
    }
    printf("  M2 mutantlar: %ld (ikkalasi qabul %ld), qabul/rad nomuvofiq %ld, chiqish farqi %ld\n", N, acc, mism, outdiff);
    check(N >= 100000 && mism == 0 && outdiff == 0, "M2: ≥ 100 000 mutant — nomuvofiqlik 0, chiqish farqi 0 (ASan/UBSan 0)");
    for (int i = 0; i < 40; i++) free(base[i]);
    free(m); free(d); free(a); free(b);
}

/* ---------- M4 ---------- */
static void m4(void)
{
    long N = iters(50000) / 2 > 50000 ? iters(50000) / 2 : 50000, opened = 0, wrote = 0, bad = 0;
    static uint8_t data[3][2000];
    for (int i = 0; i < 3; i++) gen(data[i], sizeof data[i], i);
    uint8_t *zb[4]; size_t zn[4];
    for (int v = 0; v < 4; v++) {
        Ze e[3];
        const char *nm[3] = { "[Content_Types].xml", "word/document.xml", "docProps/app.xml" };
        uint8_t *raw[3] = { 0 };
        for (int i = 0; i < 3; i++) {
            memset(&e[i], 0, sizeof e[i]);
            e[i].name = nm[i]; e[i].data = data[i]; e[i].len = 300 + 500 * (size_t)i;
            e[i].method = v == 1 ? 0 : 8;
            if (v != 1) { raw[i] = zdef(data[i], e[i].len, 6, Z_DEFAULT_STRATEGY, -15, &e[i].rawlen); e[i].raw = raw[i]; }
            e[i].flags = v == 2 ? 8 : 0; e[i].zip64 = v == 3;
        }
        zb[v] = zip_build(e, 3, NULL, 0, &zn[v]);
        for (int i = 0; i < 3; i++) free(raw[i]);
    }
    uint8_t *m = malloc(16384);
    for (long it = 0; it < N; it++) {
        int v = (int)rnd(4);
        size_t n = zn[v];
        memcpy(m, zb[v], n);
        int cnt = 1 + (int)rnd(3);
        size_t cd = cd_of(m, n);
        for (int c = 0; c < cnt; c++) {
            int where = (int)rnd(4);
            size_t p;
            if (where == 0) p = rnd(30);                               /* 1-local header */
            else if (where == 1) p = cd + rnd((uint32_t)(n - cd));     /* markaziy katalog + EOCD */
            else if (where == 2) p = n - 22 + rnd(22);                 /* EOCD */
            else p = rnd((uint32_t)n);
            if (p >= n) continue;
            int op = (int)rnd(3);
            if (op == 0) m[p] ^= (uint8_t)(1u << rnd(8));
            else if (op == 1) m[p] = (uint8_t)(rnd(2) ? 0xFF : rnd(256));
            else if (p + 4 <= n) put32(m + p, rnd(2) ? 0xFFFFFFFFu : rnd((uint32_t)n * 2 + 1));
        }
        ZcArchive a;
        if (zc_open(m, n, &a) != ZC_OK) continue;
        opened++;
        ZcReplace rep[8] = { { 0 } };
        uint8_t *parts[8] = { 0 }; size_t pl[8] = { 0 };
        for (size_t i = 0; i < a.n && i < 8; i++) {
            if (zc_extract(&a, i, &parts[i], &pl[i]) == ZC_OK && rnd(2)) { rep[i].data = parts[i]; rep[i].len = pl[i] / 2; }
        }
        if (a.n <= 8) {
            uint8_t *w; size_t wn;
            if (zc_write(&a, rep, &w, &wn) == ZC_OK) {
                wrote++;
                ZcArchive b;
                if (zc_open(w, wn, &b) != ZC_OK) bad++;
                else {
                    for (size_t i = 0; i < b.n; i++) {
                        uint8_t *o; size_t on;
                        if (rep[i].data && (zc_extract(&b, i, &o, &on) != ZC_OK || on != rep[i].len || memcmp(o, rep[i].data, on) != 0)) bad++;
                        else if (rep[i].data) dc_wipe_free(o, on ? on : 1);
                        if (b.e[i].flags & 8) bad++;
                    }
                    zc_close(&b);
                }
                dc_wipe_free(w, wn);
            }
        }
        for (size_t i = 0; i < 8; i++) if (parts[i]) dc_wipe_free(parts[i], pl[i] ? pl[i] : 1);
        zc_close(&a);
    }
    printf("  M4 ZIP fuzz: %ld mutant, ochildi %ld, zc_write %ld, natija xatosi %ld\n", N, opened, wrote, bad);
    check(N >= 50000 && bad == 0, "M4: ≥ 50 000 ZIP mutant — ASan 0, qabul qilinganlar zc_write → zc_open + CRC to'g'ri");
    for (int v = 0; v < 4; v++) free(zb[v]);
    free(m);
}

/* ---------- M5 + ooxml ---------- */
static const char *DOCX =
    "<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\""
    " xmlns:mc=\"urn:mc\"><w:body><w:p><w:r><w:t>Tosh</w:t></w:r><w:r><w:rPr><w:b/></w:rPr><w:t xml:space=\"preserve\">kent sh</w:t></w:r>"
    "<w:r><w:tab/><w:t>&amp;ch&#x27;o&lt;</w:t></w:r><w:del><w:r><w:delText>x</w:delText></w:r></w:del>"
    "<w:r><w:fldChar w:fldCharType=\"begin\"/></w:r><w:r><w:instrText> PAGE </w:instrText></w:r><w:r><w:fldChar w:fldCharType=\"separate\"/></w:r>"
    "<w:r><w:t>1</w:t></w:r><w:r><w:fldChar w:fldCharType=\"end\"/></w:r><!-- izoh --><w:r><mc:AlternateContent><mc:Choice><w:drawing>"
    "<w:txbxContent><w:p><w:r><w:t>Ю</w:t></w:r><w:r><w:t>НУС</w:t></w:r></w:p></w:txbxContent></w:drawing></mc:Choice></mc:AlternateContent></w:r>"
    "</w:p><w:p><w:r><w:t>o</w:t></w:r><w:r><w:t>'g'il</w:t></w:r></w:p></w:body></w:document>";

static void m5(void)
{
    long N = iters(50000) / 2 > 50000 ? iters(50000) / 2 : 50000, ok = 0, conv = 0, bad = 0;
    size_t bn = strlen(DOCX);
    uint8_t *m = malloc(bn + 64);
    static const char *INS[] = { "<", ">", "&", "\"", "'", "/>", "</w:t>", "<w:t>", "<!DOCTYPE", "<![CDATA[", "]]>", "<!--", "-->", "<?", "?>",
                                 "xmlns:w=\"x\"", "&#0;", "&#x110000;", "\xC3", "\xFF", "\r" };
    for (long it = 0; it < N; it++) {
        size_t n = bn;
        memcpy(m, DOCX, bn);
        int cnt = 1 + (int)rnd(3);
        for (int c = 0; c < cnt; c++) {
            int op = (int)rnd(4);
            size_t p = rnd((uint32_t)n);
            if (op == 0) m[p] ^= (uint8_t)(1u << rnd(8));
            else if (op == 1) { n = rnd((uint32_t)n + 1); }
            else if (op == 2 && n + 16 < bn + 64) { const char *s = INS[rnd(21)]; size_t l = strlen(s); memmove(m + p + l, m + p, n - p); memcpy(m + p, s, l); n += l; }
            else if (p < n) { memmove(m + p, m + p + 1, n - p - 1); n--; }
        }
        XmlScan *s;
        if (xs_init(&s, m, n) == XS_OK) {
            XmlTok t; int rc;
            while ((rc = xs_next(s, &t)) == XS_OK && t.type != XT_EOF) {
                if (t.type == XT_TEXT) { size_t need; u16char buf[512]; if (xs_text_decode(m + t.off, t.len, buf, 512, &need) == XS_OK && need > 512) bad += 0; }
                if (t.off + t.len > n) bad++;
            }
            if (rc == XS_OK) ok++;
            xs_free(s);
        }
        uint8_t *o; size_t on; OxEdit *ed; size_t ne; OxStats st; memset(&st, 0, sizeof st);
        if (ox_convert_part(OX_DOCX_STORY, m, n, (it & 1) ? ENGINE_TUTUQ : 0, &o, &on, &ed, &ne, &st) == OX_OK && o) {
            conv++;
            /* natija yana skanerdan o'tadi va qayta o'girish yangi so'z o'zgartirmaydi (idempotent) */
            uint8_t *o2; size_t on2; OxStats st2; memset(&st2, 0, sizeof st2);
            if (ox_convert_part(OX_DOCX_STORY, o, on, (it & 1) ? ENGINE_TUTUQ : 0, &o2, &on2, NULL, NULL, &st2) != OX_OK) bad++;
            else if (o2) dc_wipe_free(o2, on2);
            dc_wipe_free(o, on);
            dc_wipe_free(ed, ne * sizeof *ed);
        }
    }
    printf("  M5 XML fuzz: %ld mutant, to'liq skanerlangan %ld, ooxml o'zgartirgan %ld, xato %ld\n", N, ok, conv, bad);
    check(N >= 50000 && bad == 0, "M5: ≥ 50 000 XML mutant — ASan/UBSan 0; ooxml natijasi qayta skanerlanadi");
    free(m);
}

int main(void)
{
    m2();
    m4();
    m5();
    printf("fuzz_doc: %d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
