/*
 * M5: src/xmlscan.c — tokenlar, kodirovka, DTD, CDATA, chuqurlik, teg chegarasi, nomlar fazosi, matn kodek.  ./build/test_xml
 * (XML fuzz ≥ 50 000 — tests/fuzz_doc.c, ASan/UBSan.)
 */
#include "doc_testlib.h"
#include "../src/xmlscan.h"
#include "../src/docconv.h"

#define W "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
#define SS "http://schemas.openxmlformats.org/spreadsheetml/2006/main"

/* Butun hujjatni skanerlaydi: oxirgi kod (XS_OK = EOF gacha yetdi); types — token turlari satri (T S E M C P D X) */
static int scan(const char *x, char *types, size_t tcap)
{
    XmlScan *s;
    int rc = xs_init(&s, (const uint8_t *)x, strlen(x));
    if (rc) return rc;
    XmlTok t;
    size_t k = 0;
    while ((rc = xs_next(s, &t)) == XS_OK && t.type != XT_EOF)
        if (types && k + 1 < tcap) types[k++] = " TSEMCPXD"[t.type];
    if (types) types[k] = 0;
    xs_free(s);
    return rc;
}

/* N-chi START/EMPTY elementning ns qiymati */
static int ns_of(const char *x, const char *local, int nth)
{
    XmlScan *s;
    if (xs_init(&s, (const uint8_t *)x, strlen(x))) return -9;
    XmlTok t;
    int rc, hit = 0, ns = -8;
    while ((rc = xs_next(s, &t)) == XS_OK && t.type != XT_EOF)
        if ((t.type == XT_START || t.type == XT_EMPTY) && xs_local_is(s, &t, local) && hit++ == nth) { ns = t.ns; break; }
    xs_free(s);
    return rc ? rc : ns;
}

static void dec(const char *in, int want_rc, const u16char *want, size_t wn, const char *what)
{
    u16char out[64];
    size_t need = 0;
    int rc = xs_text_decode((const uint8_t *)in, strlen(in), out, 64, &need);
    int ok = rc == want_rc && (rc != XS_OK || (need == wn && memcmp(out, want, wn * 2) == 0));
    if (!ok) printf("  %s: rc %d need %zu\n", what, rc, need);
    check(ok, what);
}

int main(void)
{
    char ty[256];
    check(scan("<?xml version=\"1.0\" encoding=\"UTF-8\"?><a x='1'>t<b/><!--i--><?pi d?></a>", ty, sizeof ty) == XS_OK
          && strcmp(ty, "DSTMCPE") == 0, "tokenlar: DECL START TEXT EMPTY COMMENT PI END");
    check(scan("\xEF\xBB\xBF<a/>", ty, sizeof ty) == XS_OK && strcmp(ty, "M") == 0, "UTF-8 BOM qabul");
    check(scan("<?xml version='1.0' encoding='utf-8'?><a/>", NULL, 0) == XS_OK, "encoding='utf-8' (registr) → OK");
    check(scan("<?xml version=\"1.0\" encoding=\"windows-1251\"?><a/>", NULL, 0) == XS_EENC, "encoding=windows-1251 → XS_EENC");
    check(scan("<?xml version=\"1.0\" encoding=\"UTF-16\"?><a/>", NULL, 0) == XS_EENC, "encoding=UTF-16 → XS_EENC");
    { const uint8_t u16[] = { 0xFF, 0xFE, '<', 0, 'a', 0, '/', 0, '>', 0 }; XmlScan *s; check(xs_init(&s, u16, sizeof u16) == XS_EENC, "UTF-16LE BOM → XS_EENC"); }
    { const uint8_t u16[] = { 0xFE, 0xFF, 0, '<', 0, 'a' }; XmlScan *s; check(xs_init(&s, u16, sizeof u16) == XS_EENC, "UTF-16BE BOM → XS_EENC"); }
    { const uint8_t u16[] = { '<', 0, 'a', 0, '/', 0, '>', 0 }; XmlScan *s; check(xs_init(&s, u16, sizeof u16) == XS_EENC, "BOMsiz UTF-16 → XS_EENC"); }
    check(scan("<!DOCTYPE a [<!ENTITY x 'y'>]><a>&x;</a>", NULL, 0) == XS_EDTD, "<!DOCTYPE prologda → XS_EDTD");
    check(scan("<a><!DOCTYPE b></a>", NULL, 0) == XS_EDTD, "<!DOCTYPE element ichida → XS_EDTD");
    check(scan("<a><![CDATA[x<y]]></a>", ty, sizeof ty) == XS_OK && strcmp(ty, "SXE") == 0, "CDATA element ichida — token");
    check(scan("<![CDATA[x]]><a/>", NULL, 0) == XS_ESYNTAX, "CDATA ildizdan tashqarida → ESYNTAX");
    check(scan("<a><b></a></b>", NULL, 0) == XS_ESYNTAX, "teglar juftligi buzilgan → ESYNTAX");
    check(scan("<a><b>", NULL, 0) == XS_ESYNTAX, "yopilmagan element (EOF) → ESYNTAX");
    check(scan("<a/><b/>", NULL, 0) == XS_ESYNTAX, "ikkita ildiz → ESYNTAX");
    check(scan("x<a/>", NULL, 0) == XS_ESYNTAX, "ildizdan tashqarida matn → ESYNTAX");
    check(scan("", NULL, 0) == XS_ESYNTAX, "bo'sh hujjat → ESYNTAX");
    check(scan("<a x=1/>", NULL, 0) == XS_ESYNTAX, "qo'shtirnoqsiz atribut → ESYNTAX");
    check(scan("<a x='1' y='2' x='3'/>", NULL, 0) == XS_ESYNTAX, "takroriy atribut (Unique Att Spec) → ESYNTAX");
    check(scan("<a xml:space='default' xml:space='preserve'>t</a>", NULL, 0) == XS_ESYNTAX, "takroriy xml:space → ESYNTAX");
    check(scan("<a x='<'/>", NULL, 0) == XS_ESYNTAX, "atributda '<' → ESYNTAX");
    check(scan("<a x='>' y=\"/>\">t</a>", ty, sizeof ty) == XS_OK && strcmp(ty, "STE") == 0, "atribut ichida '>' va '/>' — teg oxiri emas");
    check(scan("<a><?xml version='1.0'?></a>", NULL, 0) == XS_ESYNTAX, "<?xml boshida emas → ESYNTAX");
    check(scan("<a><!-- yopilmagan</a>", NULL, 0) == XS_ESYNTAX, "yopilmagan izoh → ESYNTAX");
    /* chuqurlik */
    {
        static char d[256 * 7 + 16];
        size_t k = 0;
        for (int i = 0; i < 256; i++) { memcpy(d + k, "<a>", 3); k += 3; }
        for (int i = 0; i < 256; i++) { memcpy(d + k, "</a>", 4); k += 4; }
        d[k] = 0;
        check(scan(d, NULL, 0) == XS_OK, "chuqurlik 256 → OK");
        static char e[257 * 7 + 16];
        k = 0;
        for (int i = 0; i < 257; i++) { memcpy(e + k, "<a>", 3); k += 3; }
        for (int i = 0; i < 257; i++) { memcpy(e + k, "</a>", 4); k += 4; }
        e[k] = 0;
        check(scan(e, NULL, 0) == XS_EDEPTH, "chuqurlik 257 → XS_EDEPTH");
    }
    /* teg chegarasi */
    {
        size_t big = XS_TAG_MAX + 16;
        char *b = malloc(big + 32);
        strcpy(b, "<a v='");
        memset(b + 6, 'x', big);
        strcpy(b + 6 + big, "'/>");
        check(scan(b, NULL, 0) == XS_ELIMIT, "teg > 64 KiB → XS_ELIMIT");
        memset(b + 6, 'x', XS_TAG_MAX - 16);
        strcpy(b + 6 + XS_TAG_MAX - 16, "'/>");
        check(scan(b, NULL, 0) == XS_OK, "teg < 64 KiB → OK");
        free(b);
    }
    /* nomlar fazosi */
    check(ns_of("<w:document xmlns:w=\"" W "\"><w:t/></w:document>", "t", 0) == XS_NS_W, "ns: w prefiksi → W");
    check(ns_of("<document xmlns=\"" W "\"><t/></document>", "t", 0) == XS_NS_W, "ns: default ns → W");
    check(ns_of("<x:document xmlns:x=\"" W "\"><x:t/></x:document>", "t", 0) == XS_NS_W, "ns: boshqa prefiks W URI bilan → W");
    check(ns_of("<w:document xmlns:w=\"http://purl.oclc.org/ooxml/wordprocessingml/main\"><w:t/></w:document>", "t", 0) == XS_NS_OTHER,
          "ns: w prefiksi boshqa URI'da (Strict) → OTHER");
    check(ns_of("<w:a xmlns:w=\"" W "\"><w:b xmlns:w=\"urn:x\"><w:t/></w:b><w:t/></w:a>", "t", 0) == XS_NS_OTHER,
          "ns: prefiks ichkarida qayta bog'langan → OTHER");
    check(ns_of("<w:a xmlns:w=\"" W "\"><w:b xmlns:w=\"urn:x\"><w:t/></w:b><w:t/></w:a>", "t", 1) == XS_NS_W,
          "ns: qayta bog'lanish END dan keyin tugaydi → W");
    check(ns_of("<a xmlns:w=\"" W "\"><w:t xmlns:w=\"urn:y\"/><w:t/></a>", "t", 1) == XS_NS_W, "ns: EMPTY elementning o'z bog'lanishi keyin tushadi");
    check(ns_of("<a xmlns=\"" W "\"><b xmlns=\"\"><t/></b></a>", "t", 0) == XS_NS_OTHER, "ns: xmlns=\"\" default'ni bekor qiladi");
    check(ns_of("<s:sst xmlns:s=\"" SS "\"><s:t/></s:sst>", "t", 0) == XS_NS_S, "ns: SpreadsheetML → S");
    check(scan("<w:a><w:t/></w:a>", NULL, 0) == XS_ESYNTAX, "ns: bog'lanmagan prefiks → ESYNTAX");
    check(scan("<a q:x='1'/>", NULL, 0) == XS_ESYNTAX, "ns: atributda bog'lanmagan prefiks → ESYNTAX");
    check(scan("<a xmlns:p=''/>", NULL, 0) == XS_ESYNTAX, "ns: xmlns:p=\"\" → ESYNTAX");
    {
        size_t cap = 600 * 40 + 64, k = 0;
        char *b = malloc(cap);
        k += (size_t)sprintf(b, "<a");
        for (int i = 0; i < 513; i++) k += (size_t)sprintf(b + k, " xmlns:p%d='u'", i);
        strcpy(b + k, "/>");
        check(scan(b, NULL, 0) == XS_ELIMIT, "ns: 513 bog'lanish → XS_ELIMIT");
        k = (size_t)sprintf(b, "<a");
        for (int i = 0; i < 513; i++) k += (size_t)sprintf(b + k, " a%d='u'", i);
        strcpy(b + k, "/>");
        check(scan(b, NULL, 0) == XS_ELIMIT, "atributlar: 513 ta → XS_ELIMIT (takror tekshiruvi chegarasi)");
        free(b);
    }
    /* atributlar */
    {
        const char *x = "<w:a xmlns:w=\"" W "\" xmlns:v=\"" W "\"><w:t xml:space=\"preserve\" v:fldCharType='begin' w:x=\"1\">a</w:t></w:a>";
        XmlScan *s; xs_init(&s, (const uint8_t *)x, strlen(x)); XmlTok t;
        xs_next(s, &t); xs_next(s, &t);
        size_t vo, vl;
        check(xs_attr(s, &t, "xml:space", &vo, &vl) && vl == 8 && memcmp(x + vo, "preserve", 8) == 0, "xs_attr: xml:space=preserve");
        check(!xs_attr(s, &t, "space", &vo, &vl), "xs_attr: aynan qname bo'yicha (local emas)");
        check(xs_attr_ns(s, &t, XS_NS_W, "fldCharType", &vo, &vl) && vl == 5, "xs_attr_ns: boshqa prefiks (v) W URI'da → topildi");
        check(xs_local_is(s, &t, "t") && !xs_local_is(s, &t, "w:t") && !xs_local_is(s, &t, "tt"), "xs_local_is");
        xs_free(s);
    }
    /* matn kodek */
    { u16char w1[] = { '&', '<', '>', '"', '\'' }; dec("&amp;&lt;&gt;&quot;&apos;", XS_OK, w1, 5, "decode: 5 ta entity"); }
    { u16char w1[] = { 'A', 'A', 0xD83D, 0xDE00 }; dec("&#65;&#x41;&#x1F600;", XS_OK, w1, 4, "decode: &#N; &#xH; (surrogat juft)"); }
    dec("&#0;", XS_EENTITY, NULL, 0, "decode: &#0; → EENTITY");
    dec("&#xD800;", XS_EENTITY, NULL, 0, "decode: &#xD800; → EENTITY");
    dec("&#xFFFE;", XS_EENTITY, NULL, 0, "decode: &#xFFFE; → EENTITY");
    dec("&#x110000;", XS_EENTITY, NULL, 0, "decode: &#x110000; → EENTITY");
    dec("&nbsp;", XS_EENTITY, NULL, 0, "decode: noma'lum entity → EENTITY");
    dec("a & b", XS_EENTITY, NULL, 0, "decode: yolg'iz & → EENTITY");
    dec("&#x;", XS_EENTITY, NULL, 0, "decode: bo'sh &#x; → EENTITY");
    dec("\xC3\x28", XS_EENC, NULL, 0, "decode: noto'g'ri UTF-8 → EENC");
    { u16char w1[] = { 'a', '\n', 'b', '\n', 'c' }; dec("a\r\nb\rc", XS_OK, w1, 5, "decode: CRLF va CR → LF"); }
    { u16char w1[] = { 0x15F, 'a', 'h' }; dec("\xC5\x9F" "ah", XS_OK, w1, 3, "decode: UTF-8 ş"); }
    {
        u16char s[] = { 'a', '&', '<', '>', '\r', 0x15F };
        uint8_t o[64];
        size_t m = xs_text_encode(s, 6, o, sizeof o);
        check(m == 21 && memcmp(o, "a&amp;&lt;&gt;&#xD;\xC5\x9F", 21) == 0, "encode: & < > CR escape, UTF-8");
        u16char bad[] = { 'a', 0xD800 };
        check(xs_text_encode(bad, 2, o, sizeof o) == (size_t)-1, "encode: yolg'iz surrogat → -1");
        check(xs_text_encode(s, 6, NULL, 0) == 21, "encode: o'lchash rejimi");
    }
    {   /* aylanma: decode(encode(x)) == x, tasodifiy */
        unsigned long long r = 0x9E3779B97F4A7C15ull;
        static const u16char P[] = { 'a', 's', 'h', '&', '<', '>', '"', '\'', '\r', '\n', '\t', ' ', 0x15F, 0x416, 0x2019, 0xFFFC, 0xD83D };
        int bad = 0;
        for (int it = 0; it < 20000; it++) {
            u16char s[32], back[64];
            uint8_t e[256];
            size_t n = 0;
            int len = (int)(r % 24);
            for (int i = 0; i < len; i++) {
                r ^= r << 13; r ^= r >> 7; r ^= r << 17;
                u16char c = P[r % (sizeof P / sizeof P[0])];
                if (c == 0xD83D) { s[n++] = 0xD83D; s[n++] = 0xDE00; } else s[n++] = c;
            }
            size_t m = xs_text_encode(s, n, e, sizeof e), bn = 0;
            if (m == (size_t)-1 || m > sizeof e || xs_text_decode(e, m, back, 64, &bn) != XS_OK || bn != n || memcmp(back, s, n * 2) != 0) bad++;
            r ^= r << 13; r ^= r >> 7; r ^= r << 17;
        }
        check(bad == 0, "aylanma decode(encode(x)) == x (20 000 tasodifiy, CR ham)");
    }
    printf("test_xml: %d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
