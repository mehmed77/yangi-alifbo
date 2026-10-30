/*
 * 3a-bosqich: mustaqil adversarial testlar (windows-tester, 2026-10-30). Faqat test; -lz yo'q.
 *   ZIP: ustma-ust yozuvlar (bomba), ZIP64 soxta/yo'q locator, takror nom (registr), ../ va NUL nomlar, CRC, shifr bitlari,
 *        katta e'lon qilingan qism, qisqa oqim, katalogga ishora qiluvchi lho, izoh uzunligi.
 *   XML: chuqurlik 300, DOCTYPE/ENTITY, noma'lum entity, surrogatlar (&#x...; va xom UTF-8), overlong, CDATA (w:t va instrText),
 *        encoding, UTF-16 qism, w:t ichida izoh/element, xml:space="default" + bo'shliq qo'shilishi.
 *   Run chegaralari: s|h, o|', O'|zbek, Ю|НУС, https:|//, g|ʻ, KATTA S|H, 6 apostrof, joy egallovchi bilan.
 *   TXT: BOMsiz UTF-16LE/BE, bo'shliqsiz kirill UTF-16, UTF-8+NUL, CP1251 KATTA "КЎ", to'liq UTF-8 ga o'xshash CP1251.
 *   Tezlik: SPLIT_COST_MAX chegarasidagi bo'laklar (60 × 1100 birlik).
 * gcc -O1 -g -fsanitize=address,undefined -o build/test_doc_adversarial tests/test_doc_adversarial.c $DOC
 */
#include <time.h>
#include "doc_testlib.h"
#include "../src/zipio.h"
#include "../src/xmlscan.h"
#include "../src/ooxml.h"
#include "../src/textfile.h"
#include "../src/docconv.h"
#include "../src/inflate.h"

static const char CT[] =
    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
    "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
    "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
    "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
    "</Types>";
#define DOC_HEAD "<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>"
#define DOC_TAIL "</w:body></w:document>"

static uint8_t *mk_docx(const char *doc, size_t dn, size_t *n)
{
    Ze e[2];
    memset(e, 0, sizeof e);
    e[0].name = "[Content_Types].xml"; e[0].data = (const uint8_t *)CT; e[0].len = strlen(CT); e[0].method = 8;
    e[1].name = "word/document.xml"; e[1].data = (const uint8_t *)doc; e[1].len = dn; e[1].method = 8;
    return zip_build(e, 2, NULL, 0, n);
}

/* dc_convert(.docx) → rc; DC_OK bo'lsa *xml — natijadagi document.xml (malloc) */
static int conv_doc_n(const char *doc, size_t dn, char **xml, size_t *xn, DcReport *r, unsigned fl)
{
    size_t n, on = 0;
    uint8_t *z = mk_docx(doc, dn, &n), *o = NULL;
    int rc = dc_convert(DC_DOCX, z, n, fl, &o, &on, r);
    free(z);
    if (xml) *xml = NULL;
    if (rc == DC_OK && xml) {
        ZcArchive a;
        if (zc_open(o, on, &a) == ZC_OK) {
            int i = zc_find(&a, "word/document.xml", 17);
            uint8_t *x; size_t m;
            if (i >= 0 && zc_extract(&a, (size_t)i, &x, &m) == ZC_OK) {
                *xml = malloc(m + 1); memcpy(*xml, x, m); (*xml)[m] = 0; *xn = m;
                dc_wipe_free(x, m ? m : 1);
            }
            zc_close(&a);
        }
    }
    if (o) dc_wipe_free(o, on);
    return rc;
}
static int conv_doc(const char *body, char **xml, DcReport *r)
{
    size_t bl = strlen(body), xn;
    char *d = malloc(sizeof DOC_HEAD + bl + sizeof DOC_TAIL);
    strcpy(d, DOC_HEAD); strcat(d, body); strcat(d, DOC_TAIL);
    int rc = conv_doc_n(d, strlen(d), xml, &xn, r, 0);
    free(d);
    return rc;
}

/* Natija XML qayta skanerlanadi (yaxshi shakllangan) */
static int rescan_ok(const char *x)
{
    XmlScan *s;
    if (xs_init(&s, (const uint8_t *)x, strlen(x))) return 0;
    XmlTok t;
    int rc;
    while ((rc = xs_next(s, &t)) == XS_OK && t.type != XT_EOF) {}
    xs_free(s);
    return rc == XS_OK;
}

/* Bir teg ichida atribut takrori yo'qmi (bizning skaner tekshirmaydi — XML 1.0 3.1 WFC: Unique Att Spec) */
static int no_dup_xmlspace(const char *x)
{
    for (const char *p = x; (p = strchr(p, '<')); p++) {
        const char *e = strchr(p, '>');
        if (!e) break;
        int c = 0;
        for (const char *q = p; q + 9 <= e; q++) if (!memcmp(q, "xml:space", 9)) c++;
        if (c > 1) return 0;
    }
    return 1;
}

/* Barcha w:t matnlarini (entity'siz holatda) birlashtirish — paragraf ko'rinishi */
static void texts(const char *x, char *out, size_t cap)
{
    size_t j = 0;
    const char *p = x;
    while ((p = strstr(p, "<w:t")) && j + 1 < cap) {
        if (p[4] != '>' && p[4] != ' ') { p += 4; continue; }
        const char *b = strchr(p, '>');
        if (!b) break;
        if (b[-1] == '/') { p = b; continue; }
        b++;
        const char *e = strstr(b, "</w:t>");
        if (!e) break;
        while (b < e && j + 1 < cap) out[j++] = *b++;
        p = e;
    }
    out[j] = 0;
}

static void t_zip(void)
{
    static const uint8_t A[] = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
    static const uint8_t B[] = "BBBB";
    size_t n;
    ZcArchive a;
    /* 1. Fifield uslubi: A ning ma'lumoti B ning local header'ini qamraydi (ustma-ust) */
    {
        Ze e[2]; memset(e, 0, sizeof e);
        e[0].name = "a.xml"; e[0].data = A; e[0].len = 4; e[0].method = 0;
        e[1].name = "b.xml"; e[1].data = B; e[1].len = 4; e[1].method = 0;
        uint8_t *z = zip_build(e, 2, NULL, 0, &n);
        size_t cd = cd_of(z, n);
        uint32_t span = (uint32_t)(2 * (30 + 5 + 4) - 35);                 /* A ma'lumoti B header+ma'lumotini qamraydi (cd gacha) */
        put32(z + 18, span); put32(z + 22, span);                            /* local cs/us */
        put32(z + cd + 20, span); put32(z + cd + 24, span);                  /* markaziy cs/us */
        check(zc_open(z, n, &a) == ZC_ECORRUPT, "zip: ustma-ust (A ma'lumoti B header'ini qamraydi) → ECORRUPT");
        free(z);
    }
    /* 2. Ikki markaziy yozuv bitta local header'ga (nomlar farqli) */
    {
        Ze e[2]; memset(e, 0, sizeof e);
        e[0].name = "a.xml"; e[0].data = B; e[0].len = 4;
        e[1].name = "a.xml"; e[1].data = B; e[1].len = 4;
        uint8_t *z = zip_build(e, 2, NULL, 0, &n);
        size_t cd = cd_of(z, n), c2 = cd + 46 + 5;
        put32(z + c2 + 42, 0);                                               /* 2-yozuv lho = 0 */
        int rc = zc_open(z, n, &a);
        check(rc == ZC_EDUP || rc == ZC_ECORRUPT, "zip: bitta local header'ga ikki yozuv → rad");
        if (rc == ZC_OK) zc_close(&a);
        free(z);
    }
    /* 3. EOCD 0xFFFF (ZIP64 belgisi), locator yo'q */
    {
        Ze e[1]; memset(e, 0, sizeof e);
        e[0].name = "a.xml"; e[0].data = B; e[0].len = 4;
        uint8_t *z = zip_build(e, 1, NULL, 0, &n);
        size_t eo = eocd_of(z, n);
        put16(z + eo + 8, 0xFFFF); put16(z + eo + 10, 0xFFFF);
        check(zc_open(z, n, &a) == ZC_ECORRUPT, "zip64: 0xFFFF, locator yo'q → ECORRUPT");
        free(z);
    }
    /* 4. ZIP64 extra: usize 2^40 + 1 → ETOOBIG (open); 70 MiB → extract ETOOBIG (yechishsiz) */
    {
        Ze e[1]; memset(e, 0, sizeof e);
        e[0].name = "a.xml"; e[0].data = B; e[0].len = 4; e[0].method = 8; e[0].zip64 = 1;
        uint8_t *z = zip_build(e, 1, NULL, 0, &n);
        size_t cd = cd_of(z, n), ex = cd + 46 + 5;
        uint64_t big = ((uint64_t)1 << 40) + 1;
        for (int k = 0; k < 8; k++) z[ex + 4 + k] = (uint8_t)(big >> (8 * k));
        check(zc_open(z, n, &a) == ZC_ETOOBIG, "zip64 extra usize 2^40+1 → ETOOBIG");
        uint64_t mid = 70ull << 20;
        for (int k = 0; k < 8; k++) z[ex + 4 + k] = (uint8_t)(mid >> (8 * k));
        int rc = zc_open(z, n, &a);
        check(rc == ZC_OK, "zip64 extra usize 70 MiB → open OK");
        if (rc == ZC_OK) {
            uint8_t *o = NULL; size_t on = 0;
            check(zc_extract(&a, 0, &o, &on) == ZC_ETOOBIG && !o, "zip64 extra usize 70 MiB → extract ETOOBIG, bufer yo'q");
            zc_close(&a);
        }
        /* csize > fayl o'lchami */
        for (int k = 0; k < 8; k++) z[ex + 4 + k] = (uint8_t)((uint64_t)4 >> (8 * k));
        uint64_t cbig = 1ull << 33;
        for (int k = 0; k < 8; k++) z[ex + 12 + k] = (uint8_t)(cbig >> (8 * k));
        rc = zc_open(z, n, &a);
        check(rc == ZC_ETOOBIG || rc == ZC_ECORRUPT, "zip64 extra csize 8 GiB → rad");
        free(z);
    }
    /* 5. Registr bo'yicha takror, ../ nom, NUL nom, mutlaq nom */
    {
        Ze e[2]; memset(e, 0, sizeof e);
        e[0].name = "word/document.xml"; e[0].data = B; e[0].len = 4;
        e[1].name = "WORD/Document.XML"; e[1].data = B; e[1].len = 4;
        uint8_t *z = zip_build(e, 2, NULL, 0, &n);
        check(zc_open(z, n, &a) == ZC_EDUP, "zip: registrga befarq takror → EDUP");
        free(z);
        e[1].name = "../../evil.xml";
        z = zip_build(e, 2, NULL, 0, &n);
        int rc = zc_open(z, n, &a);
        check(rc == ZC_OK, "zip: ../ nom — ochiladi (diskka yechilmaydi, aynan ko'chiriladi)");
        if (rc == ZC_OK) zc_close(&a);
        free(z);
        e[1].name = "a\0b.xml"; e[1].name_len = 7;
        z = zip_build(e, 2, NULL, 0, &n);
        check(zc_open(z, n, &a) == ZC_ECORRUPT, "zip: nomda NUL → ECORRUPT");
        free(z);
    }
    /* 6. Shifr bitlari: faqat local'da bit 0; markaziyda bit 6 */
    {
        Ze e[1]; memset(e, 0, sizeof e);
        e[0].name = "a.xml"; e[0].data = B; e[0].len = 4;
        uint8_t *z = zip_build(e, 1, NULL, 0, &n);
        put16(z + 6, 1);
        check(zc_open(z, n, &a) == ZC_EENCRYPTED, "zip: faqat local header'da bit 0 → EENCRYPTED");
        put16(z + 6, 0);
        size_t cd = cd_of(z, n);
        put16(z + cd + 8, 0x40);
        check(zc_open(z, n, &a) == ZC_EENCRYPTED, "zip: markaziyda bit 6 → EENCRYPTED");
        free(z);
    }
    /* 7. lho markaziy katalogga ishora qiladi; izoh uzunligi fayldan oshadi; kesilgan EOCD */
    {
        Ze e[1]; memset(e, 0, sizeof e);
        e[0].name = "a.xml"; e[0].data = B; e[0].len = 4;
        uint8_t *z = zip_build(e, 1, NULL, 0, &n);
        size_t cd = cd_of(z, n), eo = eocd_of(z, n);
        put32(z + cd + 42, (uint32_t)cd);
        check(zc_open(z, n, &a) == ZC_ECORRUPT, "zip: lho → markaziy katalog → ECORRUPT");
        put32(z + cd + 42, 0);
        put16(z + eo + 20, 10);
        check(zc_open(z, n, &a) == ZC_ECORRUPT, "zip: izoh uzunligi fayldan oshadi → ECORRUPT");
        put16(z + eo + 20, 0);
        check(zc_open(z, n - 1, &a) == ZC_ENOTZIP || zc_open(z, n - 1, &a) == ZC_ECORRUPT, "zip: oxirgi bayt kesilgan → rad");
        free(z);
    }
    /* 8. Deflate oqimi e'londan qisqa (usize 100, oqim 4) va uzun (usize 2, oqim 4) */
    {
        Ze e[1]; memset(e, 0, sizeof e);
        e[0].name = "a.xml"; e[0].data = B; e[0].len = 4; e[0].method = 8; e[0].has_override = 1; e[0].usize_override = 100;
        uint8_t *z = zip_build(e, 1, NULL, 0, &n);
        int rc = zc_open(z, n, &a);
        if (rc == ZC_OK) {
            uint8_t *o = NULL; size_t on;
            check(zc_extract(&a, 0, &o, &on) == ZC_ECORRUPT && !o, "zip: oqim e'londan qisqa → ECORRUPT");
            zc_close(&a);
        } else check(0, "zip: qisqa oqim arxivi ochilishi kerak edi");
        free(z);
        e[0].usize_override = 2;
        z = zip_build(e, 1, NULL, 0, &n);
        rc = zc_open(z, n, &a);
        if (rc == ZC_OK) {
            uint8_t *o = NULL; size_t on;
            check(zc_extract(&a, 0, &o, &on) == ZC_ECORRUPT && !o, "zip: oqim e'londan uzun (bomba) → ECORRUPT");
            zc_close(&a);
        } else check(0, "zip: uzun oqim arxivi ochilishi kerak edi");
        free(z);
    }
    /* 9. dc_convert: document.xml CRC xato → R_CRC; Content_Types'da /../ qism nomi */
    {
        static const char D[] = DOC_HEAD "<w:p><w:r><w:t>shahar</w:t></w:r></w:p>" DOC_TAIL;
        Ze e[2]; memset(e, 0, sizeof e);
        e[0].name = "[Content_Types].xml"; e[0].data = (const uint8_t *)CT; e[0].len = strlen(CT); e[0].method = 8;
        e[1].name = "word/document.xml"; e[1].data = (const uint8_t *)D; e[1].len = strlen(D); e[1].method = 8; e[1].crc_xor = 1;
        uint8_t *z = zip_build(e, 2, NULL, 0, &n), *o = NULL;
        size_t on = 0;
        DcReport r;
        check(dc_convert(DC_DOCX, z, n, 0, &o, &on, &r) == DC_E && r.reason == DC_R_CRC && !o, "docx: document.xml CRC xato → R_CRC");
        free(z);
        static const char CT2[] =
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
            "<Override PartName=\"/../word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>";
        e[0].data = (const uint8_t *)CT2; e[0].len = strlen(CT2); e[1].crc_xor = 0;
        z = zip_build(e, 2, NULL, 0, &n);
        int rc = dc_convert(DC_DOCX, z, n, 0, &o, &on, &r);
        check(rc == DC_E && r.reason == DC_R_STRUCT, "docx: PartName /../word/document.xml (zip'da yo'q) → R_STRUCT");
        if (o) dc_wipe_free(o, on);
        free(z);
        /* document.main ikki marta (ikki xil qism) → R_STRUCT */
        static const char CT3[] =
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
            "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
            "<Override PartName=\"/[Content_Types].xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>";
        e[0].data = (const uint8_t *)CT3; e[0].len = strlen(CT3);
        z = zip_build(e, 2, NULL, 0, &n);
        o = NULL;
        rc = dc_convert(DC_DOCX, z, n, 0, &o, &on, &r);
        check(rc == DC_E, "docx: ikkita document.main (biri Content_Types'ning o'zi) → rad");
        if (o) dc_wipe_free(o, on);
        free(z);
    }
}

static void t_xml(void)
{
    char *x = NULL;
    DcReport r;
    int rc;
    /* chuqurlik 300 */
    {
        char *b = malloc(300 * 8 + 300 * 9 + 64);
        size_t j = 0;
        for (int i = 0; i < 300; i++) j += (size_t)sprintf(b + j, "<w:sdt>");
        for (int i = 0; i < 300; i++) j += (size_t)sprintf(b + j, "</w:sdt>");
        b[j] = 0;
        rc = conv_doc(b, &x, &r);
        check(rc == DC_E && r.reason == DC_R_XML, "xml: chuqurlik 300 → R_XML");
        free(b);
    }
    rc = conv_doc("<!DOCTYPE x [<!ENTITY a \"aaaa\"><!ENTITY b \"&a;&a;&a;\">]><w:p/>", &x, &r);
    check(rc == DC_E && r.reason == DC_R_DTD, "xml: body ichida DOCTYPE (billion laughs) → R_DTD");
    {
        static const char D[] = "<?xml version=\"1.0\"?><!DOCTYPE w:document SYSTEM \"http://x/y.dtd\">"
            "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body/></w:document>";
        size_t xn;
        rc = conv_doc_n(D, strlen(D), &x, &xn, &r, 0);
        check(rc == DC_E && r.reason == DC_R_DTD, "xml: prolog'da tashqi DTD (XXE) → R_DTD");
    }
    rc = conv_doc("<!ENTITY a \"b\"><w:p/>", &x, &r);
    check(rc == DC_E, "xml: DOCTYPE'siz <!ENTITY → rad");
    rc = conv_doc("<w:p><w:r><w:t>shahar &xxe;</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_E && r.reason == DC_R_XML, "xml: w:t da noma'lum entity → R_XML");
    rc = conv_doc("<w:p><w:r><w:t>shahar &#xD800;</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_E, "xml: &#xD800; → rad");
    rc = conv_doc("<w:p><w:r><w:t>&#55357;&#56832;shahar</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_E, "xml: surrogat juft o'nlik &#55357;&#56832; → rad (XML Char emas)");
    rc = conv_doc("<w:p><w:r><w:t>&#x1F600;shahar &#128512; choy</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_OK && x && strstr(x, "\xF0\x9F\x98\x80" "şahar") && strstr(x, "\xF0\x9F\x98\x80 çoy"),
          "xml: &#x1F600;shahar → 😀şahar (entity dekodlanib UTF-8 ga)");
    free(x); x = NULL;
    rc = conv_doc("<w:p><w:r><w:t>sh\xED\xA0\x80" "ahar</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_E && r.reason == DC_R_XMLENC, "xml: xom UTF-8 surrogat ED A0 80 → R_XMLENC");
    rc = conv_doc("<w:p><w:r><w:t>sh\xC0\xAF" "ahar</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_E && r.reason == DC_R_XMLENC, "xml: overlong C0 AF → R_XMLENC");
    rc = conv_doc("<w:p><w:r><w:t><![CDATA[shahar]]></w:t></w:r></w:p>", &x, &r);
    check(rc == DC_E, "xml: w:t ichida CDATA → rad");
    rc = conv_doc("<w:p><w:r><w:instrText><![CDATA[ HYPERLINK \"x\" ]]></w:instrText></w:r><w:r><w:t>shahar</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_OK && x && strstr(x, "<![CDATA[ HYPERLINK \"x\" ]]>") && strstr(x, "şahar"), "xml: instrText'da CDATA — aynan, matn o'giriladi");
    free(x); x = NULL;
    {
        static const char D[] = "<?xml version='1.0' encoding='UTF-16'?>"
            "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body/></w:document>";
        size_t xn;
        rc = conv_doc_n(D, strlen(D), &x, &xn, &r, 0);
        check(rc == DC_E && r.reason == DC_R_XMLENC, "xml: encoding='UTF-16' (bayt UTF-8) → R_XMLENC");
        static const char E2[] = "<?xml version='1.0' encoding='utf-8'?>"
            "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body><w:p><w:r><w:t>choy</w:t></w:r></w:p></w:body></w:document>";
        rc = conv_doc_n(E2, strlen(E2), &x, &xn, &r, 0);
        check(rc == DC_OK && x && strstr(x, "çoy"), "xml: encoding='utf-8' (kichik, bir tirnoq) → OK");
        free(x); x = NULL;
        uint8_t u16[] = { 0xFF, 0xFE, '<', 0, 'a', 0, '/', 0, '>', 0 };
        rc = conv_doc_n((const char *)u16, sizeof u16, &x, &xn, &r, 0);
        check(rc == DC_E && r.reason == DC_R_XMLENC, "xml: UTF-16LE BOM qism → R_XMLENC");
    }
    rc = conv_doc("<w:p><w:r><w:t>sh<!-- c -->ahar</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_E, "xml: w:t ichida izoh → rad (fail-closed)");
    rc = conv_doc("<w:p><w:r><w:t>sh<w:b/>ahar</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_E, "xml: w:t ichida element → rad");
    /* xml:space="default" bor tugunga bo'shliq bilan boshlanuvchi matn tushadi → atribut takrorlanmasligi kerak */
    rc = conv_doc("<w:p><w:r><w:t>Tos</w:t></w:r><w:r><w:t xml:space=\"default\">h kent</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_OK && x && rescan_ok(x), "xml:space=default: natija skanerdan o'tadi");
    check(rc == DC_OK && x && no_dup_xmlspace(x), "xml:space=default: start-tegda xml:space takrorlanmaydi (WFC Unique Att Spec)");
    if (x && !no_dup_xmlspace(x)) { const char *p = strstr(x, "<w:body>"); printf("  natija: %.160s\n", p ? p : x); }
    free(x); x = NULL;
    /* xml:space='preserve' bitta tirnoq, bo'shliqlar bilan → qo'shimcha atribut yo'q */
    rc = conv_doc("<w:p><w:r><w:t>Tos</w:t></w:r><w:r><w:t xml:space = 'preserve'>h kent</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_OK && x && no_dup_xmlspace(x) && rescan_ok(x), "xml:space = 'preserve' (bo'shliq, bitta tirnoq) — takror yo'q");
    free(x); x = NULL;
    /* &#xD; matnda — saqlanadi (&#xD; qaytadi) */
    rc = conv_doc("<w:p><w:r><w:t>shahar&#xD;choy</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_OK && x && strstr(x, "şahar&#xD;çoy"), "xml: &#xD; saqlanadi, ikki tomoni o'giriladi");
    free(x); x = NULL;
    /* atribut ichida noma'lum entity — atributlar dekodlanmaydi, aynan */
    rc = conv_doc("<w:p><w:r><w:t w:x=\"&zz;\">shahar</w:t></w:r></w:p>", &x, &r);
    check(rc == DC_OK && x && strstr(x, "w:x=\"&zz;\""), "xml: atributdagi noma'lum entity aynan (dekodlanmaydi)");
    free(x); x = NULL;
    /* w:t ga ]]> va > xom: o'zgargan tugunda &gt; bo'ladi, skaner o'tadi */
    rc = conv_doc("<w:p><w:r><w:t>]]> shahar ></w:t></w:r></w:p>", &x, &r);
    check(rc == DC_OK && x && rescan_ok(x) && strstr(x, "]]&gt; şahar &gt;"), "xml: xom ]]> va > → &gt;");
    free(x); x = NULL;
}

typedef struct { const char *body; const char *want; const char *what; } RunCase;

static void t_runs(void)
{
    static const RunCase C[] = {
        { "<w:r><w:t>s</w:t></w:r><w:r><w:t>hahar</w:t></w:r>", "şahar", "run: s|hahar" },
        { "<w:r><w:t>S</w:t></w:r><w:r><w:t>H</w:t></w:r><w:r><w:t>AHAR</w:t></w:r>", "ŞAHAR", "run: S|H|AHAR (KATTA)" },
        { "<w:r><w:t>o</w:t></w:r><w:r><w:t>'zbek</w:t></w:r>", "özbek", "run: o|'zbek" },
        { "<w:r><w:t>O'</w:t></w:r><w:r><w:t>zbek</w:t></w:r>", "Özbek", "run: O'|zbek" },
        { "<w:r><w:t>g</w:t></w:r><w:r><w:t>\xCA\xBB" "oz</w:t></w:r>", "ğoz", "run: g|ʻoz (U+02BB)" },
        { "<w:r><w:t>o</w:t></w:r><w:r><w:t>\xE2\x80\x99" "q</w:t></w:r>", "öq", "run: o|’q (U+2019)" },
        { "<w:r><w:t>o</w:t></w:r><w:r><w:t>`q</w:t></w:r>", "öq", "run: o|`q" },
        { "<w:r><w:t>o</w:t></w:r><w:r><w:t>\xCA\xBC" "q</w:t></w:r>", "öq", "run: o|ʼq (U+02BC)" },
        { "<w:r><w:t>o</w:t></w:r><w:r><w:t>\xE2\x80\x98" "q</w:t></w:r>", "öq", "run: o|‘q (U+2018)" },
        { "<w:r><w:t>\xD0\xAE</w:t></w:r><w:r><w:t>\xD0\x9D\xD0\xA3\xD0\xA1</w:t></w:r>", "YUNUS", "run: Ю|НУС" },
        { "<w:r><w:t>https:</w:t></w:r><w:r><w:t>//shahar.uz</w:t></w:r>", "https://shahar.uz", "run: https:|//shahar.uz o'zgarmaydi" },
        { "<w:r><w:t>info@sha</w:t></w:r><w:r><w:t>har.uz</w:t></w:r>", "info@shahar.uz", "run: email ikki run'da o'zgarmaydi" },
        { "<w:r><w:t>Tosh</w:t></w:r><w:r><w:t>kent</w:t></w:r>", "Toşkent", "run: Tosh|kent" },
        { "<w:r><w:t>s</w:t></w:r><w:r><w:tab/></w:r><w:r><w:t>h</w:t></w:r>", "sh", "run: s|tab|h — bo'shliq, birikmaydi" },
        { "<w:r><w:t>s</w:t></w:r><w:r><w:softHyphen/></w:r><w:r><w:t>h</w:t></w:r>", "sh", "run: s|softHyphen|h — birikmaydi (Android'dagi U+00AD kabi)" },
    };
    for (size_t i = 0; i < sizeof C / sizeof C[0]; i++) {
        char body[512], got[512];
        char *x = NULL;
        DcReport r;
        snprintf(body, sizeof body, "<w:p>%s</w:p>", C[i].body);
        int rc = conv_doc(body, &x, &r);
        if (rc == DC_NOCHANGE) { strcpy(got, "(o'zgarishsiz)"); }
        else if (x) texts(x, got, sizeof got); else got[0] = 0;
        int ok = (rc == DC_OK && !strcmp(got, C[i].want)) || (rc == DC_NOCHANGE && !strcmp(C[i].want, "sh"))
                 || (rc == DC_NOCHANGE && (strstr(C[i].want, "https") || strstr(C[i].want, "@")));
        check(ok, C[i].what);
        if (!ok) printf("  rc=%d got=[%s] want=[%s]\n", rc, got, C[i].want);
        if (x && !rescan_ok(x)) check(0, "run: natija skanerdan o'tmadi");
        free(x);
    }
    /* Track changes: del ichidagi delText tegilmaydi; "Tos|del X|h" — qabul qilingan ko'rinish bo'yicha */
    {
        char *x = NULL; DcReport r;
        int rc = conv_doc("<w:p><w:r><w:t>Tos</w:t></w:r><w:del w:id=\"1\" w:author=\"a\"><w:r><w:delText>X</w:delText></w:r></w:del>"
                          "<w:r><w:t>h</w:t></w:r></w:p>", &x, &r);
        check(rc == DC_OK && x && strstr(x, "<w:delText>X</w:delText>") && strstr(x, "<w:t>Toş</w:t>"),
              "track: Tos|del(X)|h → Toş (qabul ko'rinishi), delText aynan");
        free(x);
    }
    /* Maydon natijasi ichida ichma-ich maydon kodi */
    {
        char *x = NULL; DcReport r;
        int rc = conv_doc("<w:p><w:r><w:fldChar w:fldCharType=\"begin\"/></w:r><w:r><w:instrText>REF shahar</w:instrText></w:r>"
                          "<w:r><w:fldChar w:fldCharType=\"separate\"/></w:r><w:r><w:t>shahar</w:t></w:r>"
                          "<w:r><w:fldChar w:fldCharType=\"end\"/></w:r><w:r><w:t xml:space=\"preserve\"> choy</w:t></w:r></w:p>", &x, &r);
        check(rc == DC_OK && x && strstr(x, "REF shahar") && strstr(x, "<w:t>şahar</w:t>") && strstr(x, "> çoy</w:t>"),
              "field: kod aynan, natija va keyingi matn o'giriladi");
        free(x);
    }
    /* Muvozanatsiz fldChar: begin, end yo'q (paragraflararo) — keyingi matn o'girilmaydi (kod deb) — xulq qayd */
    {
        char *x = NULL; DcReport r;
        int rc = conv_doc("<w:p><w:r><w:fldChar w:fldCharType=\"begin\"/></w:r><w:r><w:t>shahar</w:t></w:r></w:p>"
                          "<w:p><w:r><w:t>choy</w:t></w:r></w:p>", &x, &r);
        printf("  qayd: begin'siz end — rc=%d (%s)\n", rc, rc == DC_NOCHANGE ? "keyingi matn kod deb tegilmadi" : "o'girildi");
        check(rc == DC_NOCHANGE || rc == DC_OK, "field: muvozanatsiz begin — yiqilmaydi");
        free(x);
    }
}

/* Tezlik: SPLIT_COST_MAX chegarasidagi bo'laklar */
static void t_perf(void)
{
    const int SEG = 60, LEN = 1100, CH = 16;          /* 16 bo'lak × 60 run × 1100 belgi ≈ 1 MiB document.xml */
    size_t cap = (size_t)CH * SEG * (LEN + 32) + 4096, j = 0;
    char *d = malloc(cap);
    j += (size_t)sprintf(d + j, "%s<w:p>", DOC_HEAD);
    for (int c = 0; c < CH; c++) {
        for (int s = 0; s < SEG; s++) {
            j += (size_t)sprintf(d + j, "<w:r><w:t>");
            for (int k = 0; k < LEN; k++) d[j++] = (k % 3 == 0) ? 's' : (k % 3 == 1) ? 'h' : 'a';
            j += (size_t)sprintf(d + j, "</w:t></w:r>");
        }
        j += (size_t)sprintf(d + j, "<w:r><w:t xml:space=\"preserve\"> </w:t></w:r>");
    }
    j += (size_t)sprintf(d + j, "</w:p>%s", DOC_TAIL);
    struct timespec a, b;
    clock_gettime(CLOCK_MONOTONIC, &a);
    char *x = NULL; size_t xn; DcReport r;
    int rc = conv_doc_n(d, j, &x, &xn, &r, 0);
    clock_gettime(CLOCK_MONOTONIC, &b);
    double ms = (b.tv_sec - a.tv_sec) * 1e3 + (b.tv_nsec - a.tv_nsec) / 1e6;
    printf("  tezlik: %zu B document.xml, %d bo'lak × %d run × %d — %.1f ms (rc=%d)\n", j, CH, SEG, LEN, ms, rc);
    check(rc == DC_OK, "perf: chegaradagi bo'laklar o'giriladi");
    free(x); free(d);
}

static int det(const char *s, size_t n) { return tf_detect((const uint8_t *)s, n); }

static void t_txt(void)
{
    uint8_t *o; size_t on; int enc; uint32_t w;
    /* BOMsiz UTF-16LE lotin */
    {
        const char *s = "shahar choy";
        uint8_t b[64]; size_t n = 0;
        for (const char *p = s; *p; p++) { b[n++] = (uint8_t)*p; b[n++] = 0; }
        int rc = tf_convert(b, n, 0, &o, &on, &enc, &w);
        check(rc == 0 && enc == TF_UTF16LE && on == sizeof "\xEF\xBB\xBF" "şahar çoy" - 1 &&!memcmp(o, "\xEF\xBB\xBF" "şahar çoy", on),
              "txt: BOMsiz UTF-16LE lotin → UTF-8+BOM şahar çoy");
        if (!rc && o) dc_wipe_free(o, on);
    }
    /* BOMsiz UTF-16BE kirill bo'shliq bilan: "Тошкент шаҳри" */
    {
        static const uint16_t u[] = { 0x0422, 0x043E, 0x0448, 0x043A, 0x0435, 0x043D, 0x0442, 0x20, 0x0448, 0x0430, 0x04B3, 0x0440, 0x0438 };
        uint8_t b[64]; size_t n = 0;
        for (size_t i = 0; i < sizeof u / 2; i++) { b[n++] = (uint8_t)(u[i] >> 8); b[n++] = (uint8_t)u[i]; }
        int rc = tf_convert(b, n, 0, &o, &on, &enc, &w);
        check(rc == 0 && enc == TF_UTF16BE && strstr((char *)o, "Toşkent şahri"), "txt: BOMsiz UTF-16BE kirill → Toşkent şahri");
        if (!rc && o) dc_wipe_free(o, on);
        /* bo'shliqsiz — nol bayt yo'q → aniqlanmaydi */
        n = 0;
        for (size_t i = 0; i < 7; i++) { b[n++] = (uint8_t)u[i]; b[n++] = (uint8_t)(u[i] >> 8); }
        check(tf_detect(b, n) == TF_EUNKNOWN, "txt: bo'shliqsiz kirill UTF-16LE (nol bayt yo'q) → EUNKNOWN (fail-closed)");
    }
    /* UTF-8 + NUL */
    {
        static const char s1[] = "shahar choy\0";         /* 12 bayt, juft, 1 NUL toq o'rinda */
        int e1 = det(s1, 12);
        int rc = tf_convert((const uint8_t *)s1, 12, 0, &o, &on, &enc, &w);
        printf("  qayd: UTF-8+NUL (12 bayt) aniqlandi=%d tf_convert rc=%d words=%u\n", e1, rc, w);
        check(e1 < 0, "txt: UTF-8 + bitta NUL (juft uzunlik) → rad (UTF-16 deb o'qilmaydi)");
        if (!rc && o && w) dc_wipe_free(o, on);
        static const char s2[] = "shahar\0choy";          /* 11 bayt — toq */
        check(det(s2, 11) == TF_EUNKNOWN, "txt: UTF-8 + NUL toq uzunlik → EUNKNOWN");
        static const char s3[] = "\xD1\x88\xD0\xB0\xD2\xB3\xD0\xB0\xD1\x80\0\0";   /* шаҳар + 2 NUL */
        int e3 = det(s3, 12);
        printf("  qayd: kirill UTF-8 + 2 NUL aniqlandi=%d\n", e3);
        check(e3 < 0, "txt: kirill UTF-8 + 2 NUL → rad");
    }
    /* CP1251 KATTA: "КЎ" = CA A1 — yaroqli UTF-8 juftligi (U+02A1) */
    {
        static const char k1[] = "\xCA\xA1";                  /* КЎ */
        int e = det(k1, 2);
        printf("  qayd: CP1251 \"КЎ\" yolg'iz → %d (%s)\n", e, e == TF_UTF8 ? "UTF-8 deb noto'g'ri o'qiladi — jim buzilish" : "rad/CP1251");
        check(e != TF_UTF8, "txt: CP1251 \"КЎ\" yolg'iz UTF-8 deb o'qilmasligi kerak (jim buzilish)");
        static const char k2[] = "\xCA\xA1\xD7\xC8\xCA \xF2\xEE\xF8";     /* КЎЧИК тош */
        e = det(k2, sizeof k2 - 1);
        check(e == TF_EMIXED || e == TF_CP1251, "txt: CP1251 \"КЎЧИК тош\" → rad yoki CP1251 (UTF-8 emas)");
        printf("  qayd: CP1251 \"КЎЧИК тош\" → %d (%s)\n", e, e == TF_CP1251 ? "CP1251" : e == TF_EMIXED ? "TF_EMIXED rad" : "?");
        static const char k3[] = "\xD2\xEE\xF8\xEA\xE5\xED\xF2 \xF8\xE0\xF5\xF0\xE8";   /* Тошкент шахри (CP1251, Ҳ yo'q) */
        e = det(k3, sizeof k3 - 1);
        check(e == TF_CP1251, "txt: CP1251 kichik harfli \"Тошкент шахри\" → CP1251");
        int rc = tf_convert((const uint8_t *)k3, sizeof k3 - 1, 0, &o, &on, &enc, &w);
        check(rc == 0 && strstr((char *)o, "Toşkent şaxri"), "txt: CP1251 → Toşkent şaxri (UTF-8+BOM)");
        if (!rc && o) dc_wipe_free(o, on);
    }
    /* UTF-32LE BOM → rad; UTF-8 BOM + buzuq → EMIXED */
    check(det("\xFF\xFE\0\0s\0\0\0", 8) == TF_EUTF32, "txt: UTF-32LE BOM → EUTF32");
    check(det("\xEF\xBB\xBFsh\xFF", 6) == TF_EMIXED, "txt: UTF-8 BOM + FF → EMIXED");
    /* UTF-16LE BOM + yolg'iz surrogat → rad */
    check(det("\xFF\xFE\x00\xD8s\x00", 6) == TF_EUNKNOWN, "txt: UTF-16LE BOM + yolg'iz surrogat → EUNKNOWN");
    /* Oxirgi belgi: "sh" fayl oxirida, "o'" oxirida */
    {
        int rc = tf_convert((const uint8_t *)"tosh", 4, 0, &o, &on, &enc, &w);
        check(rc == 0 && on == 4 && !memcmp(o, "toş", 4), "txt: oxirgi belgi 'sh' → ş (BOMsiz UTF-8 kirish → BOMsiz)");
        if (!rc && o) dc_wipe_free(o, on);
        rc = tf_convert((const uint8_t *)"bo'", 3, 0, &o, &on, &enc, &w);
        printf("  qayd: \"bo'\" oxirida → rc=%d words=%u\n", rc, w);
        if (!rc && w && o) dc_wipe_free(o, on);
        check(rc == 0, "txt: \"bo'\" fayl oxirida — yiqilmaydi");
    }
    /* CRLF va NUL siz boshqaruv belgilari: \f (FF) — ruxsat (is_ctl'da yo'q?), \x1B — boshqaruv → UTF-16 yo'li */
    {
        static const char s[] = "shahar\x1B" "choy";     /* 11 bayt, toq */
        check(det(s, sizeof s - 1) == TF_EUNKNOWN, "txt: UTF-8 + ESC (toq) → EUNKNOWN");
    }
}

int main(void)
{
    t_zip();
    t_xml();
    t_runs();
    t_txt();
    t_perf();
    printf("test_doc_adversarial: %d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
