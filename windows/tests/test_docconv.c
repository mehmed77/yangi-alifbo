/*
 * M10: src/docconv.c — dc_out_name, dc_skip_in_folder, dc_args (≥ 15), dc_kind, dc_message (UTF-8, ≤ 255 birlik,
 * engine_text8(msg) == msg), dc_report_line, dc_convert (txt/docx yo'llari, rad sabablari).  ./build/test_docconv
 */
#include "doc_testlib.h"
#include "../src/docconv.h"
#include "../src/zipio.h"

static size_t W(const char *s, u16char *o)          /* ASCII/UTF-8 → UTF-16 */
{
    size_t m = 0;
    engine_utf8_to16(s, strlen(s), o, 1024, 0, &m, NULL);
    o[m] = 0;
    return m;
}

static int name_is(const char *path, unsigned k, const char *want)
{
    u16char p[1024], d[1100], w[1100];
    size_t n = W(path, p), wn = want ? W(want, w) : 0;
    size_t r = dc_out_name(p, n, k, d, 1100);
    if (!want) return r == 0;
    return r == wn && memcmp(d, w, wn * 2) == 0 && d[wn] == 0;
}

static int skip(const char *s) { u16char p[256]; size_t n = W(s, p); return dc_skip_in_folder(p, n); }
static int kind(const char *s) { u16char p[256]; size_t n = W(s, p); return dc_kind(p, n); }

static int args(const char *line, DcArgs *a)          /* bo'shliq bilan ajratilgan */
{
    static u16char buf[16][64];
    const u16char *av[16];
    int ac = 0;
    char tmp[512];
    strcpy(tmp, line);
    for (char *t = strtok(tmp, " "); t && ac < 16; t = strtok(NULL, " ")) { W(t, buf[ac]); av[ac] = buf[ac]; ac++; }
    return dc_args(ac, av, a);
}

/* Kichik docx: [Content_Types].xml + word/document.xml (stored) */
static uint8_t *mini_docx(const char *ct, const char *doc, size_t *n)
{
    Ze e[3] = { { "[Content_Types].xml", 0, (const uint8_t *)ct, strlen(ct), 0, 0, 0, 0, 0, 0, 0, 0 },
                { "word/document.xml", 0, (const uint8_t *)doc, strlen(doc), 8, 0, 0, 0, 0, 0, 0, 0 },
                { "docProps/core.xml", 0, (const uint8_t *)"<cp/>", 5, 8, 0, 0, 0, 0, 0, 0, 0 } };
    return zip_build(e, 3, NULL, 0, n);
}

#define CTT "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
#define OVR(ct) "<Override PartName=\"/word/document.xml\" ContentType=\"" ct "\"/></Types>"
#define MAIN "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"
#define DOC(body) "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>" body "</w:body></w:document>"

static int docx_rc(const char *ct, const char *doc, DcReport *r)
{
    size_t n;
    uint8_t *z = mini_docx(ct, doc, &n), *o;
    size_t on;
    int rc = dc_convert(DC_DOCX, z, n, 0, &o, &on, r);
    if (rc == DC_OK) dc_wipe_free(o, on);
    free(z);
    return rc;
}

int main(void)
{
    /* dc_out_name */
    check(name_is("C:\\x\\hujjat.docx", 1, "C:\\x\\hujjat_yangi.docx"), "dc_out_name: k = 1");
    check(name_is("C:\\x\\hujjat.docx", 2, "C:\\x\\hujjat_yangi (2).docx"), "dc_out_name: k = 2");
    check(name_is("C:\\x\\hujjat.docx", 99, "C:\\x\\hujjat_yangi (99).docx"), "dc_out_name: k = 99");
    check(name_is("C:\\x\\hujjat.docx", 100, NULL) && name_is("C:\\x\\hujjat.docx", 0, NULL), "dc_out_name: k = 100 va 0 → rad");
    check(name_is("C:\\x\\a.b.docx", 1, "C:\\x\\a.b_yangi.docx"), "dc_out_name: ikki nuqtali nom a.b.docx");
    check(name_is("C:\\x\\README", 1, NULL), "dc_out_name: kengaytmasiz → rad");
    check(name_is("C:\\x.y\\README", 1, NULL), "dc_out_name: nuqta papka nomida, faylda emas → rad");
    check(name_is("C:\\x\\.docx", 1, NULL), "dc_out_name: faqat kengaytma (.docx) → rad");
    check(name_is("D:/a/Тошкент.txt", 1, "D:/a/Тошкент_yangi.txt"), "dc_out_name: '/' ajratuvchi, kirill nom");
    {
        u16char p[300], d[8];
        for (int i = 0; i < 255; i++) p[i] = 'a';
        p[255] = '.'; p[256] = 't'; p[257] = 'x'; p[258] = 't';
        check(dc_out_name(p, 259, 1, NULL, 0) == 265 && dc_out_name(p, 259, 5, d, 8) == 269, "dc_out_name: uzun yo'l — kerakli uzunlik (> 259 → R_PATH chaqiruvchida)");
    }
    /* dc_skip_in_folder */
    check(skip("x_yangi.docx") && skip("X_YANGI.TXT"), "skip: x_yangi.docx (registrga befarq)");
    check(skip("x_yangi (7).txt") && skip("x_yangi (42).docx"), "skip: x_yangi (k).ext");
    check(skip("~$hujjat.docx"), "skip: ~$ (Word vaqtinchalik)");
    check(skip(".yangi-1a-2.tmp"), "skip: .yangi-*.tmp");
    check(!skip("yangi.docx") && !skip("hujjat.docx") && !skip("x_yangi (100).txt") && !skip("x_yangi ().txt") && !skip("x_yangiroq.docx"),
          "skip: yangi.docx, oddiy nom, (100), (), _yangiroq — o'tkazilmaydi");
    /* dc_kind */
    check(kind("a.txt") == DC_TXT && kind("A.TXT") == DC_TXT && kind("C:\\p\\b.Docx") == DC_DOCX, "dc_kind: .txt .docx (registrga befarq)");
    check(!kind("a.doc") && !kind("a.xlsx") && !kind("a.docm") && !kind("a.dotx") && !kind("a.rtf") && !kind("txt") && !kind("C:\\x.docx\\a"),
          "dc_kind: .doc .xlsx(3b) .docm .dotx .rtf, kengaytmasiz — 0");
    /* dc_args */
    DcArgs a;
    check(args("p", &a) == 0 && a.nfiles == 0 && !a.cli, "args: argumentsiz");
    check(args("p a.docx", &a) == 0 && a.nfiles == 1 && a.first == 1 && !a.cli, "args: bitta fayl (SendTo)");
    check(args("p a.docx b.txt c", &a) == 0 && a.nfiles == 3 && a.first == 1, "args: uchta fayl");
    check(args("p --cli a.docx", &a) == 0 && a.cli && a.nfiles == 1 && a.first == 2, "args: --cli fayl");
    check(args("p a.docx --cli", &a) == 0 && a.cli && a.first == 1, "args: fayldan keyin --cli");
    check(args("p --recursive dir", &a) == 0 && a.recursive && !a.tutuq, "args: --recursive");
    check(args("p --tutuq x.txt", &a) == 0 && a.tutuq, "args: --tutuq");
    check(args("p --CLI --Recursive --TUTUQ f", &a) == 0 && a.cli && a.recursive && a.tutuq, "args: registrga befarq");
    check(args("p --help", &a) == 1, "args: --help → 1");
    check(args("p --cli --help a", &a) == 1 && a.cli, "args: --help boshqa bilan → 1");
    check(args("p --verbose a", &a) == -1, "args: noma'lum --verbose → -1");
    check(args("p -r a", &a) == -1, "args: qisqa -r → -1");
    check(args("p /cli a", &a) == 0 && a.nfiles == 2 && !a.cli, "args: /cli — fayl nomi deb (Windows yo'li bo'lishi mumkin)");
    check(args("p --cli --cli a", &a) == 0 && a.cli && a.nfiles == 1, "args: takror --cli");
    check(args("p - a", &a) == -1, "args: yolg'iz '-' → -1");
    check(dc_args(1, NULL, NULL) == -1, "args: a == NULL → -1");
    /* dc_message */
    {
        int bad = 0;
        for (int k = 0; k < DC_R__COUNT; k++) {
            const char *m = dc_message(k);
            size_t n = strlen(m), u = 0, need = 0;
            if (engine_utf8_to16(m, n, NULL, 0, ENGINE_UTF8_STRICT, &u, NULL) != ENGINE_OK || u == 0 || u > 255) { bad++; printf("  xabar %d: UTF-8/uzunlik\n", k); continue; }
            char *e = malloc(3 * n + 4);
            if (engine_text8(m, n, e, 3 * n + 4, 0, &need, NULL) != ENGINE_OK || need != n || memcmp(e, m, n) != 0) { bad++; printf("  xabar %d: eski alifbo qoldig'i\n", k); }
            if (strstr(m, "http") || strchr(m, '%') || strchr(m, '\\')) { bad++; printf("  xabar %d: texnik token\n", k); }
            free(e);
        }
        check(bad == 0, "dc_message: har kod — yaroqli UTF-8, ≤ 255 birlik, engine_text8(msg) == msg, texnik tokensiz");
        check(strcmp(dc_message(DC_R_BUSY), "Fayl boşqa dasturda band.") == 0 && strstr(dc_message(DC_R_NONE), "Özgariş yöq") != NULL, "dc_message: matnlar dizayn §10 bo'yicha");
    }
    /* dc_report_line */
    {
        char b[256];
        DcReport r; memset(&r, 0, sizeof r);
        r.words_changed = 1234;
        check(dc_report_line(&r, b, sizeof b) == strlen("1 234 söz özgardi") && strcmp(b, "1 234 söz özgardi") == 0, "report: 1 234 söz özgardi");
        r.words_changed = 1234567; r.chunks_skipped = 2; r.skip_bits = DC_SKIP_CHART;
        dc_report_line(&r, b, sizeof b);
        check(strcmp(b, "1 234 567 söz özgardi · 2 söz öğirilmadi (içida obyekt bor) · diagramma matni öğirilmadi") == 0, "report: o'tkazilganlar va diagramma");
        r.words_changed = 0; r.chunks_skipped = 0; r.skip_bits = 0;
        check(dc_report_line(&r, b, 4) == strlen("0 söz özgardi") && dc_report_line(&r, NULL, 0) == strlen("0 söz özgardi"), "report: o'lchash rejimi, kichik cap");
        r.words_changed = 3; r.skip_bits = DC_SKIP_FIELD;
        dc_report_line(&r, b, sizeof b);
        check(strcmp(b, "3 söz özgardi · yopilmagan maydon matni öğirilmadi") == 0, "report: yopilmagan maydon (DC_SKIP_FIELD)");
        check(strcmp(dc_message(DC_R_NOTFOUND), "Fayl topilmadi.") == 0, "dc_message: R_NOTFOUND");
    }
    /* dc_convert */
    {
        uint8_t *o; size_t on; DcReport r;
        int rc = dc_convert(DC_TXT, (const uint8_t *)"Toshkent shahri", 15, 0, &o, &on, &r);
        check(rc == DC_OK && r.words_changed == 2 && on == 15 && memcmp(o, "To\xC5\x9Fkent \xC5\x9F" "ahri", 15) == 0, "dc_convert txt: Toshkent shahri → Toşkent şahri");
        if (rc == DC_OK) dc_wipe_free(o, on);
        rc = dc_convert(DC_TXT, (const uint8_t *)"Hello world", 11, 0, &o, &on, &r);
        check(rc == DC_NOCHANGE && o == NULL && on == 0 && r.reason == 0, "dc_convert txt: o'zgarish yo'q → DC_NOCHANGE, natija yo'q");
        uint8_t ole[64] = { 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1 };
        check(dc_convert(DC_TXT, ole, sizeof ole, 0, &o, &on, &r) == DC_E && r.reason == DC_R_CFB, "dc_convert: OLE .txt deb ham → R_CFB (kengaytmadan oldin)");
        check(dc_convert(DC_DOCX, ole, sizeof ole, 0, &o, &on, &r) == DC_E && r.reason == DC_R_CFB, "dc_convert: OLE .docx → R_CFB");
        check(dc_convert(0, (const uint8_t *)"x", 1, 0, &o, &on, &r) == DC_E && r.reason == DC_R_KIND, "dc_convert: noma'lum tur → R_KIND");
        check(dc_convert(DC_XLSX, (const uint8_t *)"x", 1, 0, &o, &on, &r) == DC_E && r.reason == DC_R_KIND, "dc_convert: .xlsx (3b) → R_KIND");
        check(dc_convert(DC_DOCX, (const uint8_t *)"not a zip at all, just text....", 31, 0, &o, &on, &r) == DC_E && r.reason == DC_R_NOTZIP, "dc_convert: zip emas → R_NOTZIP");
        check(dc_convert(DC_TXT, (const uint8_t *)"\xFF\xFE\x00\x00", 4, 0, &o, &on, &r) == DC_E && r.reason == DC_R_UTF32, "dc_convert: UTF-32 → R_UTF32");
        check(dc_convert(DC_TXT, (const uint8_t *)"\xD0\xA2 \xE0", 4, 0, &o, &on, &r) == DC_E && r.reason == DC_R_TXTMIXED, "dc_convert: aralash → R_TXTMIXED");
        rc = dc_convert(DC_TXT, (const uint8_t *)"\xD8\xE0\xF5\xE0\xF0", 5, 0, &o, &on, &r);
        check(rc == DC_OK && r.txt_enc == 7, "dc_convert: CP1251 → txt_enc = TF_CP1251 (hisobotda eslatma)");
        if (rc == DC_OK) dc_wipe_free(o, on);
    }
    {
        DcReport r;
        check(docx_rc(CTT OVR(MAIN), DOC("<w:p><w:r><w:t>Toshkent</w:t></w:r></w:p>"), &r) == DC_OK && r.words_changed == 1 && r.parts_converted == 1,
              "docx: oddiy hujjat → DC_OK, 1 söz, 1 qism");
        check(docx_rc(CTT OVR(MAIN), DOC("<w:p><w:r><w:t>Toşkent</w:t></w:r></w:p>"), &r) == DC_NOCHANGE, "docx: allaqachon yangi alifboda → DC_NOCHANGE");
        check(docx_rc(CTT OVR(MAIN), "<w:document xmlns:w=\"http://purl.oclc.org/ooxml/wordprocessingml/main\"><w:body/></w:document>", &r) == DC_E
              && r.reason == DC_R_STRICT, "docx: Strict URI → R_STRICT");
        check(docx_rc(CTT OVR(MAIN), "<!DOCTYPE w:document><w:document/>", &r) == DC_E && r.reason == DC_R_DTD, "docx: DOCTYPE → R_DTD");
        check(docx_rc(CTT OVR("application/vnd.ms-word.document.macroEnabled.main+xml"), DOC(""), &r) == DC_E && r.reason == DC_R_KIND,
              "docx: macroEnabled (.docm) → R_KIND");
        check(docx_rc(CTT OVR("application/vnd.openxmlformats-officedocument.wordprocessingml.template.main+xml"), DOC(""), &r) == DC_E
              && r.reason == DC_R_KIND, "docx: template (.dotx) → R_KIND");
        check(docx_rc(CTT "</Types>", DOC(""), &r) == DC_E && r.reason == DC_R_STRUCT, "docx: document.main yo'q → R_STRUCT");
        check(docx_rc(CTT "<Override PartName=\"/word/yoq.xml\" ContentType=\"" MAIN "\"/></Types>", DOC(""), &r) == DC_E && r.reason == DC_R_STRUCT,
              "docx: PartName arxivda yo'q → R_STRUCT");
        check(docx_rc(CTT OVR(MAIN), DOC("<w:p><w:r><w:t>a<b/></w:t></w:r></w:p>"), &r) == DC_E && r.reason == DC_R_XML, "docx: w:t ichida element → R_XML");
        check(docx_rc(CTT OVR(MAIN), DOC("<w:p><w:r><w:t><![CDATA[sh]]></w:t></w:r></w:p>"), &r) == DC_E && r.reason == DC_R_XML,
              "docx: w:t ichida CDATA → rad");
        check(docx_rc(CTT OVR(MAIN), "<?xml version=\"1.0\" encoding=\"UTF-16\"?><a/>", &r) == DC_E && r.reason == DC_R_XMLENC, "docx: UTF-16 qism → R_XMLENC");
        size_t n; uint8_t *o; size_t on;
        Ze e[1] = { { "word/document.xml", 0, (const uint8_t *)"x", 1, 0, 0, 0, 0, 0, 0, 0, 0 } };
        uint8_t *z = zip_build(e, 1, NULL, 0, &n);
        check(dc_convert(DC_DOCX, z, n, 0, &o, &on, &r) == DC_E && r.reason == DC_R_STRUCT, "docx: [Content_Types].xml yo'q → R_STRUCT");
        free(z);
    }
    printf("test_docconv: %d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
