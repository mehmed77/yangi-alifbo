/*
 * M9: src/textfile.c — aniqlash jadvali, CP1251 jadvali (qotirilgan nusxa + glibc iconv orakuli), boshqaruv birliklari,
 * BOM siyosati, tf_convert == engine_text8 (convert.tsv + tasodifiy), bo'laklab o'girish == butun matn.
 *   ./build/test_textfile ../shared/vectors/convert.tsv
 */
#include <iconv.h>
#include "doc_testlib.h"
#include "../src/textfile.h"
#include "../src/docconv.h"

/* unicode.org CP1251.TXT dan qo'lda ko'chirilgan nusxa (src/textfile.c bilan solishtiriladi) */
static const uint16_t REF[128] = {
    0x0402, 0x0403, 0x201A, 0x0453, 0x201E, 0x2026, 0x2020, 0x2021, 0x20AC, 0x2030, 0x0409, 0x2039, 0x040A, 0x040C, 0x040B, 0x040F,
    0x0452, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2013, 0x2014, 0xFFFF, 0x2122, 0x0459, 0x203A, 0x045A, 0x045C, 0x045B, 0x045F,
    0x00A0, 0x040E, 0x045E, 0x0408, 0x00A4, 0x0490, 0x00A6, 0x00A7, 0x0401, 0x00A9, 0x0404, 0x00AB, 0x00AC, 0x00AD, 0x00AE, 0x0407,
    0x00B0, 0x00B1, 0x0406, 0x0456, 0x0491, 0x00B5, 0x00B6, 0x00B7, 0x0451, 0x2116, 0x0454, 0x00BB, 0x0458, 0x0405, 0x0455, 0x0457,
    0x0410, 0x0411, 0x0412, 0x0413, 0x0414, 0x0415, 0x0416, 0x0417, 0x0418, 0x0419, 0x041A, 0x041B, 0x041C, 0x041D, 0x041E, 0x041F,
    0x0420, 0x0421, 0x0422, 0x0423, 0x0424, 0x0425, 0x0426, 0x0427, 0x0428, 0x0429, 0x042A, 0x042B, 0x042C, 0x042D, 0x042E, 0x042F,
    0x0430, 0x0431, 0x0432, 0x0433, 0x0434, 0x0435, 0x0436, 0x0437, 0x0438, 0x0439, 0x043A, 0x043B, 0x043C, 0x043D, 0x043E, 0x043F,
    0x0440, 0x0441, 0x0442, 0x0443, 0x0444, 0x0445, 0x0446, 0x0447, 0x0448, 0x0449, 0x044A, 0x044B, 0x044C, 0x044D, 0x044E, 0x044F,
};

static int det(const char *p, size_t n) { return tf_detect((const uint8_t *)p, n); }
#define D(s) det(s, sizeof(s) - 1)

/* UTF-8 literal → UTF-16LE/BE baytlar (BOM ixtiyoriy) */
static size_t to16(const char *u8, int be, int bom, uint8_t *out)
{
    u16char u[512];
    size_t m = 0, k = 0;
    engine_utf8_to16(u8, strlen(u8), u, 512, 0, &m, NULL);
    if (bom) { out[k++] = be ? 0xFE : 0xFF; out[k++] = be ? 0xFF : 0xFE; }
    for (size_t i = 0; i < m; i++) {
        out[k++] = (uint8_t)(be ? u[i] >> 8 : u[i]);
        out[k++] = (uint8_t)(be ? u[i] : u[i] >> 8);
    }
    return k;
}

static int conv(const uint8_t *p, size_t n, unsigned fl, uint8_t **o, size_t *on, int *enc, uint32_t *w)
{
    return tf_convert(p, n, fl, o, on, enc, w);
}

/* convert.tsv ning `in` maydonlari (text/cyr) — escape ochiladi */
static int hexv(int h) { return h >= '0' && h <= '9' ? h - '0' : h >= 'A' && h <= 'F' ? h - 'A' + 10 : -1; }
static size_t unesc8(const char *in, char *out)    /* UTF-8 ga; \u → UTF-8 (surrogatsiz) */
{
    size_t k = 0;
    for (const char *p = in; *p; p++) {
        if (*p != '\\') { out[k++] = *p; continue; }
        p++;
        if (*p == 't') out[k++] = '\t'; else if (*p == 'n') out[k++] = '\n'; else if (*p == 'r') out[k++] = '\r';
        else if (*p == '\\') out[k++] = '\\';
        else if (*p == 'u' || *p == 'U') {
            int l = *p == 'u' ? 4 : 8; unsigned long v = 0;
            for (int d = 1; d <= l; d++) v = v * 16 + (unsigned long)hexv(p[d]);
            p += l;
            if (v < 0x80) out[k++] = (char)v;
            else if (v < 0x800) { out[k++] = (char)(0xC0 | v >> 6); out[k++] = (char)(0x80 | (v & 63)); }
            else if (v < 0x10000) { out[k++] = (char)(0xE0 | v >> 12); out[k++] = (char)(0x80 | ((v >> 6) & 63)); out[k++] = (char)(0x80 | (v & 63)); }
            else { out[k++] = (char)(0xF0 | v >> 18); out[k++] = (char)(0x80 | ((v >> 12) & 63)); out[k++] = (char)(0x80 | ((v >> 6) & 63)); out[k++] = (char)(0x80 | (v & 63)); }
        }
    }
    out[k] = 0;
    return k;
}

/* tf_convert(UTF-8) == engine_text8 bayt-bayt (o'zgarish yo'q bo'lsa — chiqish yo'q, engine_text8 = kirish) */
static int same_as_text8(const char *s, size_t n, unsigned fl)
{
    uint8_t *o; size_t on; int enc; uint32_t w;
    if (tf_detect((const uint8_t *)s, n) != TF_UTF8) return 2;   /* boshqaruv baytli satr — .txt uchun UTF-8 deb aniqlanmaydi */
    int rc = conv((const uint8_t *)s, n, fl, &o, &on, &enc, &w);
    if (rc) return 0;
    size_t need;
    char *e = malloc(3 * n + 4);
    engine_text8(s, n, e, 3 * n + 4, fl, &need, NULL);
    int ok = w ? (on == need && memcmp(o, e, need) == 0) : (need == n && memcmp(e, s, n) == 0);
    if (o) dc_wipe_free(o, on);
    free(e);
    return ok;
}

int main(int argc, char **argv)
{
    const char *tsv = argc > 1 ? argv[1] : "../shared/vectors/convert.tsv";
    uint8_t b[2048];
    size_t n;
    /* --- aniqlash jadvali --- */
    check(D("\xEF\xBB\xBFsalom") == TF_UTF8_BOM, "BOM: UTF-8 + BOM");
    check(D("\xEF\xBB\xBF\xD0\xA2\xD0\xBE\xD1\x88") == TF_UTF8_BOM, "BOM: UTF-8 + BOM, kirill");
    check(D("\xEF\xBB\xBF\xD0\xA2\xD0") == TF_EMIXED, "BOM: UTF-8 + BOM, buzuq davom → EMIXED");
    check(D("\xFF\xFE\x00\x00\x41\x00\x00\x00") == TF_EUTF32, "BOM: UTF-32LE (FF FE 00 00, UTF-16 dan oldin) → EUTF32");
    check(D("\x00\x00\xFE\xFF\x00\x00\x00\x41") == TF_EUTF32, "BOM: UTF-32BE → EUTF32");
    n = to16("Тошкент", 0, 1, b); check(det((char *)b, n) == TF_UTF16LE_BOM, "BOM: UTF-16LE kirill");
    n = to16("Тошкент", 1, 1, b); check(det((char *)b, n) == TF_UTF16BE_BOM, "BOM: UTF-16BE kirill");
    { uint8_t x[] = { 0xFF, 0xFE, 0x00, 0xD8, 0x41, 0x00 }; check(det((char *)x, sizeof x) == TF_EUNKNOWN, "BOM: UTF-16LE yolg'iz surrogat → EUNKNOWN"); }
    { uint8_t x[] = { 0xFF, 0xFE, 0x41, 0x00, 0x42 }; check(det((char *)x, sizeof x) == TF_EUNKNOWN, "BOM: UTF-16LE toq uzunlik → EUNKNOWN"); }
    check(D("salom dunyo") == TF_UTF8, "BOMsiz: faqat ASCII → UTF8");
    check(D("\xD0\xA2\xD0\xBE\xD1\x88\xD0\xBA\xD0\xB5\xD0\xBD\xD1\x82") == TF_UTF8, "BOMsiz: UTF-8 kirill");
    check(D("To\xC5\x9Fkent\r\n\tok") == TF_UTF8, "BOMsiz: UTF-8, TAB/CR/LF boshqaruv emas");
    check(D("\xD2\xEE\xF8\xEA\xE5\xED\xF2") == TF_CP1251, "BOMsiz: CP1251 (Тошкент)");
    check(D("\xCE\xE7\xE1\xE5\xEA\xE8\xF1\xF2\xEE\xED \xA2\xE7") == TF_CP1251, "BOMsiz: CP1251 (Озбекистон ўз, ў = A2)");
    check(D("\xD2\xEE\x98") == TF_ECP1251_98, "BOMsiz: CP1251 da 0x98 → ECP1251_98");
    check(D("\xD0\xA2\xD0\xBE \xE0") == TF_EMIXED, "BOMsiz: yarim buzilgan UTF-8 → EMIXED");
    check(D("abc \xC5\x9F \xFF") == TF_EMIXED, "BOMsiz: yaroqli ş + buzuq bayt → EMIXED");
    n = to16("Тошкент шаҳри", 0, 0, b); check(det((char *)b, n) == TF_UTF16LE, "BOMsiz: UTF-16LE kirill (bo'shliq 20 00)");
    n = to16("Тошкент шаҳри", 1, 0, b); check(det((char *)b, n) == TF_UTF16BE, "BOMsiz: UTF-16BE kirill");
    n = to16("salom", 0, 0, b); check(det((char *)b, n) == TF_UTF16LE, "BOMsiz: UTF-16LE ASCII");
    n = to16("salom", 1, 0, b); check(det((char *)b, n) == TF_UTF16BE, "BOMsiz: UTF-16BE ASCII");
    { uint8_t x[] = { 'a', 0, 'b' }; check(det((char *)x, 3) == TF_EUNKNOWN, "boshqaruv bayti, toq uzunlik → EUNKNOWN"); }
    { uint8_t x[] = { 0, 'a', 'b', 0 }; check(det((char *)x, 4) == TF_EUNKNOWN, "nol baytlar juft = toq → EUNKNOWN"); }
    { uint8_t x[] = { 'a', 0, 1, 0 }; check(det((char *)x, 4) == TF_EUNKNOWN, "UTF-16LE da C0 (0x01) → EUNKNOWN"); }
    { uint8_t x[] = { 'a', 0, 0xFE, 0xFF }; check(det((char *)x, 4) == TF_EUNKNOWN, "UTF-16LE da U+FFFE → EUNKNOWN"); }
    { uint8_t x[] = { 'a', 0, 'b', 0, 0x00, 0xDC }; check(det((char *)x, 6) == TF_EUNKNOWN, "UTF-16LE BOMsiz yolg'iz surrogat → EUNKNOWN"); }
    check(det("", 0) == TF_UTF8, "bo'sh fayl → UTF8");
    /* --- CP1251 jadvali --- */
    check(memcmp(tf_cp1251, REF, sizeof REF) == 0, "tf_cp1251 = CP1251.TXT nusxasi (128 qiymat)");
    {
        iconv_t cd = iconv_open("UTF-16LE", "CP1251");
        int bad = 0, und = 0;
        for (int c = 0x80; c < 0x100; c++) {
            char in[1] = { (char)c }, out[8];
            char *ip = in, *op = out;
            size_t il = 1, ol = sizeof out;
            iconv(cd, NULL, NULL, NULL, NULL);
            size_t r = iconv(cd, &ip, &il, &op, &ol);
            if (r == (size_t)-1) { if (tf_cp1251[c - 0x80] != 0xFFFF) bad++; else und++; continue; }
            unsigned u = (unsigned char)out[0] | (unsigned char)out[1] << 8;
            if (u != tf_cp1251[c - 0x80]) { bad++; printf("  cp1251 0x%02X: iconv U+%04X, jadval U+%04X\n", c, u, tf_cp1251[c - 0x80]); }
        }
        iconv_close(cd);
        check(bad == 0 && und == 1, "tf_cp1251 = glibc iconv CP1251 (mustaqil orakul; 0x98 — aniqlanmagan)");
    }
    /* --- boshqaruv birliklari va BOM siyosati --- */
    {
        uint8_t x[64]; size_t k = to16("sh\r\nch\r\x01o'g'il\n", 0, 1, x);
        x[2 + 2 * 7] = 0; x[3 + 2 * 7] = 0;   /* 0x01 (7-birlik) → NUL */
        uint8_t *o; size_t on; int enc; uint32_t w;
        int rc = conv(x, k, 0, &o, &on, &enc, &w);
        check(rc == 0 && enc == TF_UTF16LE_BOM && on == 3 + 15 && memcmp(o, "\xEF\xBB\xBF\xC5\x9F\r\n\xC3\xA7\r\0\xC3\xB6\xC4\x9Fil\n", 18) == 0,
              "UTF-16LE+BOM: CRLF, CR, NUL, LF birliklari aynan; natija UTF-8+BOM");
        if (!rc && o) dc_wipe_free(o, on);
    }
    {
        uint8_t *o; size_t on; int enc; uint32_t w;
        int rc = conv((const uint8_t *)"shahar\r\n", 8, 0, &o, &on, &enc, &w);
        check(rc == 0 && enc == TF_UTF8 && on == 8 && memcmp(o, "\xC5\x9F" "ahar\r\n", 8) == 0 && w == 1, "BOM siyosati: UTF-8 BOMsiz → BOMsiz");
        if (!rc && o) dc_wipe_free(o, on);
        rc = conv((const uint8_t *)"\xEF\xBB\xBF" "shahar", 9, 0, &o, &on, &enc, &w);
        check(rc == 0 && enc == TF_UTF8_BOM && on == 9 && memcmp(o, "\xEF\xBB\xBF\xC5\x9F" "ahar", 9) == 0, "BOM siyosati: UTF-8+BOM → BOM");
        if (!rc && o) dc_wipe_free(o, on);
        size_t k = to16("shahar", 1, 0, b);
        rc = conv(b, k, 0, &o, &on, &enc, &w);
        check(rc == 0 && enc == TF_UTF16BE && on == 9 && memcmp(o, "\xEF\xBB\xBF\xC5\x9F" "ahar", 9) == 0, "BOM siyosati: UTF-16BE → UTF-8+BOM");
        if (!rc && o) dc_wipe_free(o, on);
        rc = conv((const uint8_t *)"\xD8\xE0\xF5\xE0\xF0", 5, 0, &o, &on, &enc, &w);   /* Шахар */
        check(rc == 0 && enc == TF_CP1251 && on == 3 + 6 && memcmp(o, "\xEF\xBB\xBF\xC5\x9E" "axar", 9) == 0, "BOM siyosati: CP1251 → UTF-8+BOM (Шахар → Şaxar)");
        if (!rc && o) dc_wipe_free(o, on);
        rc = conv((const uint8_t *)"To\xC5\x9Fkent", 8, 0, &o, &on, &enc, &w);
        check(rc == 0 && o == NULL && on == 0 && w == 0, "o'zgarish yo'q → chiqish yo'q, words 0");
        rc = conv((const uint8_t *)"o'g'il bola", 11, ENGINE_TUTUQ, &o, &on, &enc, &w);
        check(rc == 0 && w == 1 && on == 11 && memcmp(o, "\xC3\xB6\xC4\x9Fil bola", 11) == 0, "tutuq bayrog'i o'tadi; words_changed = 1");
        if (!rc && o) dc_wipe_free(o, on);
        rc = conv((const uint8_t *)"sh ch sh x", 10, 0, &o, &on, &enc, &w);
        check(rc == 0 && w == 3, "words_changed: o'zgargan bo'laklar soni (3)");
        if (!rc && o) dc_wipe_free(o, on);
        rc = conv((const uint8_t *)"\xEF\xBB\xBF\xC3", 4, 0, &o, &on, &enc, &w);
        check(rc == TF_EMIXED, "tf_convert: xato kodi qaytadi (EMIXED)");
        uint8_t *big = calloc(1, (size_t)TF_FILE_MAX + 1);
        check(conv(big, (size_t)TF_FILE_MAX + 1, 0, &o, &on, &enc, &w) == TF_ETOOBIG, "fayl > 64 MiB → ETOOBIG");
        /* 2-aylanish (W-026 qo'shimchasi): nisbat qoidasi, ishonchsiz UTF-8, UTF-16 ishonchliligi */
        check(D("\xCA\xA1") == TF_CP1251, "yolg'iz CP1251 \"КЎ\" (= U+02A1, IPA) → CP1251, UTF-8 emas");
        check(D("\xCA\xA1\xCF \xC2\xC0\xD0\xC0\xD2\xc8 \xCA\xA1\xD7\xC8\xCA") == TF_CP1251, "KATTA harfli CP1251 (КЎП ВАРАТИ КЎЧИК) → CP1251");
        check(D("\xC5\x9F\xC3\xA7 \xC3\xB6\xC4\x9F") == TF_UTF8, "ishonchli UTF-8 (ş ç ö ğ) → UTF8");
        check(D("\xD0\xA2\xD0\xBE\xD1\x88\xD0\xBA\xD0\xB5\xD0\xBD\xD1\x82 \xFF \xD1\x88\xD0\xB0\xD2\xB3\xD0\xB0\xD1\x80") == TF_EMIXED,
              "UTF-8 kirill + 1 buzuq bayt (yaroqli > yaroqsiz) → EMIXED");
        check(D("\x81\x83\x8A\x8C\x8D\x8E\x8F abc") == TF_CP1251, "CP1251 kirill bosh harflari (Ѓ ѓ Љ Њ Ќ Ћ Џ) → CP1251");
        check(D("\x85\x86\x87\x89\x95\x99\x96 abc") == TF_EUNKNOWN, "yuqori baytlar asosan harf emas (… † ‡ ‰ • ™ –) → EUNKNOWN");
        { static const char s1[] = "shahar choy\0"; check(det(s1, 12) == TF_EUNKNOWN, "UTF-8 + bitta NUL (juft uzunlik) → EUNKNOWN (UTF-16 deb o'qilmaydi)"); }
        free(big);
    }
    /* --- tf_convert == engine_text8: convert.tsv + tasodifiy --- */
    {
        FILE *f = fopen(tsv, "rb");
        check(f != NULL, "convert.tsv ochildi");
        long rows = 0, bad = 0, skipped = 0;
        static char line[8192], s[8192];
        while (f && fgets(line, sizeof line, f)) {
            if (strncmp(line, "text\t", 5) && strncmp(line, "cyr\t", 4)) continue;
            char *fld[6]; int nf = 0;
            line[strcspn(line, "\n")] = 0;
            for (char *q = line; nf < 6;) { fld[nf++] = q; q = strchr(q, '\t'); if (!q) break; *q++ = 0; }
            size_t k = unesc8(fld[3], s);
            unsigned fl = strcmp(fld[1], "tutuq") == 0 ? ENGINE_TUTUQ : 0;
            int r = same_as_text8(s, k, fl);
            rows++;
            if (r == 2) skipped++;
            if (r == 0) { bad++; printf("  farq: [%s]\n", fld[3]); }
        }
        if (f) fclose(f);
        check(rows >= 239 && bad == 0, "tf_convert == engine_text8: convert.tsv text/cyr (≥ 239 qator)");
        printf("  convert.tsv: %ld qator, farq %ld, o'tkazildi (boshqaruv bayti) %ld\n", rows, bad, skipped);
        unsigned long long r = 0x243F6A8885A308D3ull;
        static const char *P[] = { "s", "h", "c", "o", "g", "'", "\xE2\x80\x99", "\xCA\xBB", " ", "\r\n", "\t", "a", "\xD1\x88", "\xD0\xA8", "\xD1\x87",
                                   "\xD1\x91", "\xD1\x86", "\xD1\x8A", "\xD1\x8C", "\xD2\xB3", "\xD0\xB5", "@", "://", "www.", ".", ",", "\xC2\xA0",
                                   "\xE3\x80\x80", "\xF0\x9F\x98\x80", "\xD0\xAE", "\xD0\x9D", "x" };
        long rb = 0;
        for (int it = 0; it < 20000; it++) {
            char t[512]; size_t k = 0;
            r ^= r << 13; r ^= r >> 7; r ^= r << 17;
            int len = (int)(r % 40);
            for (int i = 0; i < len; i++) {
                r ^= r << 13; r ^= r >> 7; r ^= r << 17;
                const char *p = P[r % (sizeof P / sizeof P[0])];
                size_t l = strlen(p); memcpy(t + k, p, l); k += l;
            }
            if (same_as_text8(t, k, (it & 1) ? ENGINE_TUTUQ : 0) == 0) rb++;
        }
        check(rb == 0, "tf_convert == engine_text8: 20 000 tasodifiy satr (tutuq ±)");
    }
    /* --- bo'laklab o'girish == butun matn --- */
    {
        size_t N = 1u << 20;
        char *t = malloc(N + 8);
        for (size_t i = 0; i < N; i++) t[i] = "shcho'g'"[i % 8];
        check(same_as_text8(t, N, 0) == 1, "1 MiB bo'shliqsiz satr: bo'laklab == butun (engine_text8)");
        for (size_t i = 0; i < N; i += 37) t[i] = ' ';
        check(same_as_text8(t, N, 0) == 1, "1 MiB bo'shliqli matn: bo'laklab == butun");
        free(t);
    }
    printf("test_textfile: %d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
