/*
 * Butun matn yadrosi (engine_text16 / engine_text8, W-015) va Unicode jadvali (engine_uni.h, W-016) testlari:
 * 65 536 birlik xeshi (= JDK 21), API shartnomasi (kerakli uzunlik, cap, qo'riqchi baytlar), uzunlik chegaralari fuzz'i,
 * bo'lish xossasi, yolg'iz surrogatlar, UTF-8 qat'iy/almashtirish (maximal subpart), barcha skalyarlar aylanishi.
 *   test_text                — hammasi, oxirida "test_text: N/N o'tdi"
 *   test_text --dump <fayl>  — gen.sh unidump fayli bilan birlikma-birlik solishtirish (farqli birinchi 20 tasi)
 * Faqat sintetik matn; hech narsa diskka yozilmaydi.
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../src/engine.h"
#define ENGINE_UNI_MACROS_ONLY
#include "../src/engine_uni.h"

static int total, fails;

static void check(int ok, const char *name)
{
    total++;
    if (!ok) { fails++; printf("XATO: %s\n", name); }
}

/* ---------- yordamchilar ---------- */
static size_t ulen(const u16char *s) { size_t n = 0; while (s[n]) n++; return n; }

/* text16(src) == want (NUL bilan tugaydigan satrlar); o'lchov va yozish rejimi */
static int conv16_is(const u16char *src, const u16char *want, unsigned flags)
{
    u16char out[256];
    size_t n = ulen(src), w = ulen(want);
    size_t need = engine_text16(src, n, NULL, 0, flags);
    size_t len = engine_text16(src, n, out, 256, flags);
    return need == len && len == w && memcmp(out, want, w * sizeof(u16char)) == 0;
}

/* UTF-8 satr → UTF-16 (NUL bilan tugaydi) */
static size_t from8(const char *s, u16char *out, size_t cap)
{
    size_t n = 0;
    engine_utf8_to16(s, strlen(s), out, cap - 1, ENGINE_UTF8_STRICT, &n, NULL);
    out[n < cap ? n : cap - 1] = 0;
    return n;
}

/* Xuddi conv16_is, lekin manba matni UTF-8 da (C99: u"" literal'siz) */
static int conv_is(const char *src, const char *want, unsigned flags)
{
    u16char s[128], w[128];
    from8(src, s, 128);
    from8(want, w, 128);
    return conv16_is(s, w, flags);
}

/* cap = need − 1 va cap = 0: qaytish = need, dst[cap…] dagi qo'riqchi buzilmagan, dst[0…cap) = to'liq natija boshi */
static int canary16(const u16char *src, size_t n, unsigned flags)
{
    static u16char full[4096], out[4096 + 8];
    size_t need = engine_text16(src, n, full, 4096, flags);
    if (need == ENGINE_TEXT_ERR || need > 4096) return 0;
    size_t caps[2] = {need ? need - 1 : 0, 0};
    for (int k = 0; k < 2; k++) {
        for (size_t i = 0; i < need + 8; i++) out[i] = 0xA5A5;
        size_t r = engine_text16(src, n, out, caps[k], flags);
        if (r != need) return 0;
        if (memcmp(out, full, caps[k] * sizeof(u16char)) != 0) return 0;
        for (size_t i = caps[k]; i < need + 8; i++) if (out[i] != 0xA5A5) return 0;
    }
    return 1;
}

static int canary8(const char *src, size_t n, unsigned flags)
{
    static char full[8192], out[8192 + 8];
    size_t need = 0, r = 0;
    if (engine_text8(src, n, full, 8192, flags, &need, NULL) != ENGINE_OK) return 0;
    size_t caps[2] = {need ? need - 1 : 0, 0};
    for (int k = 0; k < 2; k++) {
        memset(out, 0x5A, need + 8);
        int rc = engine_text8(src, n, caps[k] ? out : NULL, caps[k], flags, &r, NULL);
        if (r != need || (need > caps[k] && caps[k] && rc != ENGINE_ESPACE)) return 0;
        if (caps[k] && memcmp(out, full, caps[k]) != 0) return 0;
        for (size_t i = caps[k]; i < need + 8; i++) if (out[i] != 0x5A) return 0;
    }
    return 1;
}

static unsigned long long rng = 0x59414C4946424F31ULL;   /* qat'iy urug' */
static unsigned rnd(unsigned n)
{
    rng ^= rng << 13; rng ^= rng >> 7; rng ^= rng << 17;
    return (unsigned)(rng % n);
}

/* Fuzz alifbosi: ASCII, kirill (kichik + bosh), 6 apostrof, bo'shliqlar, @ : / . w, birikuvchi, surrogatlar, ekzotik qo'shnilar */
static u16char ALPHA[200];
static int nalpha;
static void alpha_init(void)
{
    const char *ascii = "ashcogeiouyAEIOSHCGWw .:/@-1,!?";
    for (const char *p = ascii; *p; p++) ALPHA[nalpha++] = (u16char)*p;
    static const u16char cyr[] = {0x430, 0x431, 0x432, 0x433, 0x493, 0x434, 0x435, 0x451, 0x436, 0x437, 0x438, 0x439,
        0x43A, 0x49B, 0x43B, 0x43C, 0x43D, 0x43E, 0x45E, 0x43F, 0x440, 0x441, 0x442, 0x443, 0x444, 0x445, 0x4B3, 0x446,
        0x447, 0x448, 0x449, 0x44A, 0x44B, 0x44C, 0x44D, 0x44E, 0x44F};
    for (size_t i = 0; i < sizeof cyr / sizeof cyr[0]; i++) {
        ALPHA[nalpha++] = cyr[i];
        u16char up = cyr[i] >= 0x450 && cyr[i] < 0x460 ? (u16char)(cyr[i] - 0x50)
                   : cyr[i] >= 0x490 ? (u16char)(cyr[i] - 1) : (u16char)(cyr[i] - 0x20);
        ALPHA[nalpha++] = up;
    }
    static const u16char other[] = {'\'', '`', 0x2018, 0x2019, 0x2BB, 0x2BC, '\t', '\n', 0x3000, 0xA0, 0x2028, 0x1680,
        0x301, 0x308, 0x345, 0xD83D, 0xDE00, 0xD800, 0xDC00, 0x130, 0x2160, 0xAA, 0xD6, 0xF6, 0};
    for (size_t i = 0; i < sizeof other / sizeof other[0]; i++) ALPHA[nalpha++] = other[i];
}

static size_t gen(u16char *s, size_t maxn)
{
    size_t n = rnd((unsigned)maxn + 1);
    for (size_t i = 0; i < n; i++) {
        u16char c = ALPHA[rnd((unsigned)nalpha)];
        if (c == 0xD83D && i + 1 < n) { s[i++] = 0xD83D; s[i] = 0xDE00; continue; }   /* ko'pincha juft */
        s[i] = c;
    }
    return n;
}

/* ---------- --dump: gen.sh unidump bilan birlikma-birlik ---------- */
static int dump_compare(const char *path)
{
    FILE *f = fopen(path, "r");
    if (!f) { printf("test_text: %s ochilmadi\n", path); return 1; }
    unsigned c, p, lt;
    int lines = 0, diff = 0;
    while (fscanf(f, "%x %u %x", &c, &p, &lt) == 3) {
        lines++;
        if (c > 0xFFFF) break;
        unsigned gp = engine_uni_props((u16char)c), gl = engine_uni_lower_t((u16char)c);
        if (gp != p || gl != lt) {
            if (diff < 20) printf("FARQ %04X: jdk props %u lt %04X · C props %u lt %04X\n", c, p, lt, gp, gl);
            diff++;
        }
    }
    fclose(f);
    printf("dump: %d qator, farq %d\n", lines, diff);
    return lines == 65536 && diff == 0 ? 0 : 1;
}

/* ---------- UTF-8 dekoder holatlari ---------- */
typedef struct { const char *b; int n; int strict_pos; int nu; u16char u[6]; } U8Case;   /* strict_pos -1 = to'g'ri */
static const U8Case U8[] = {
    {"A", 1, -1, 1, {0x41}},
    {"", 0, -1, 0, {0}},
    {"a\0b", 3, -1, 3, {0x61, 0, 0x62}},
    {"\xC3\xA9", 2, -1, 1, {0xE9}},
    {"\xE2\x82\xAC", 3, -1, 1, {0x20AC}},
    {"\xED\x9F\xBF", 3, -1, 1, {0xD7FF}},
    {"\xEE\x80\x80", 3, -1, 1, {0xE000}},
    {"\xEF\xBB\xBF", 3, -1, 1, {0xFEFF}},                  /* BOM saqlanadi */
    {"\xF0\x90\x80\x80", 4, -1, 2, {0xD800, 0xDC00}},
    {"\xF0\x9F\x98\x80", 4, -1, 2, {0xD83D, 0xDE00}},
    {"\xF4\x8F\xBF\xBF", 4, -1, 2, {0xDBFF, 0xDFFF}},
    {"\xC0\x80", 2, 0, 2, {0xFFFD, 0xFFFD}},               /* ortiqcha uzun */
    {"\xC1\xBF", 2, 0, 2, {0xFFFD, 0xFFFD}},
    {"\xE0\x80\x80", 3, 0, 3, {0xFFFD, 0xFFFD, 0xFFFD}},
    {"\xE0\x9F\xBF", 3, 0, 3, {0xFFFD, 0xFFFD, 0xFFFD}},
    {"\xF0\x80\x80\x80", 4, 0, 4, {0xFFFD, 0xFFFD, 0xFFFD, 0xFFFD}},
    {"\xED\xA0\x80", 3, 0, 3, {0xFFFD, 0xFFFD, 0xFFFD}},   /* surrogat */
    {"\xED\xBF\xBF", 3, 0, 3, {0xFFFD, 0xFFFD, 0xFFFD}},
    {"\xF4\x90\x80\x80", 4, 0, 4, {0xFFFD, 0xFFFD, 0xFFFD, 0xFFFD}},   /* > 10FFFF */
    {"\xF5\x80", 2, 0, 2, {0xFFFD, 0xFFFD}},
    {"\xFE", 1, 0, 1, {0xFFFD}},
    {"\xFF", 1, 0, 1, {0xFFFD}},
    {"\xE2\x82", 2, 0, 1, {0xFFFD}},                       /* uzilgan, oxirida */
    {"\xE2\x82\x41", 3, 0, 2, {0xFFFD, 0x41}},
    {"\x80", 1, 0, 1, {0xFFFD}},                           /* yolg'iz davom bayti */
    {"\x80\x80\x80", 3, 0, 3, {0xFFFD, 0xFFFD, 0xFFFD}},
    {"\x41\x80\x42", 3, 1, 3, {0x41, 0xFFFD, 0x42}},
    {"\xF0\x9F\x98", 3, 0, 1, {0xFFFD}},
    {"\xF0\x9F\x98\x41", 4, 0, 2, {0xFFFD, 0x41}},
    {"\xC2", 1, 0, 1, {0xFFFD}},
    {"\xC2\x41", 2, 0, 2, {0xFFFD, 0x41}},
    {"\xE1\x80\xC0", 3, 0, 2, {0xFFFD, 0xFFFD}},           /* [E1 80] · [C0] — maximal subpart'lar */
    {"\xF1\x80\x80", 3, 0, 1, {0xFFFD}},
    {"ab\xE2\x82\xAC\xFF", 6, 5, 4, {0x61, 0x62, 0x20AC, 0xFFFD}},
};

static int u8_case(const U8Case *t)
{
    u16char out[16];
    size_t need = 99, pos = 99;
    int rc = engine_utf8_to16(t->b, (size_t)t->n, out, 16, ENGINE_UTF8_STRICT, &need, &pos);
    if (t->strict_pos < 0) { if (rc != ENGINE_OK || pos != ENGINE_TEXT_ERR) return 0; }
    else if (rc != ENGINE_EUTF || pos != (size_t)t->strict_pos) return 0;
    rc = engine_utf8_to16(t->b, (size_t)t->n, out, 16, 0, &need, &pos);
    if (rc != ENGINE_OK || need != (size_t)t->nu || memcmp(out, t->u, need * sizeof(u16char)) != 0) return 0;
    if (pos != (t->strict_pos < 0 ? ENGINE_TEXT_ERR : (size_t)t->strict_pos)) return 0;
    size_t need0 = 0;   /* o'lchov rejimi */
    return engine_utf8_to16(t->b, (size_t)t->n, NULL, 0, 0, &need0, NULL) == ENGINE_OK && need0 == need;
}

int main(int argc, char **argv)
{
    if (argc == 3 && !strcmp(argv[1], "--dump")) return dump_compare(argv[2]);

    /* ---------- 1. Unicode jadvali (mezon 5) ---------- */
    unsigned long long h = 0xcbf29ce484222325ULL;
    for (unsigned c = 0; c < 65536; c++) {
        unsigned p = engine_uni_props((u16char)c), lt = engine_uni_lower_t((u16char)c);
        unsigned char b[3] = {(unsigned char)p, (unsigned char)(lt & 0xFF), (unsigned char)(lt >> 8)};
        for (int k = 0; k < 3; k++) { h ^= b[k]; h *= 0x100000001b3ULL; }
    }
    check(h == ENGINE_UNI_HASH, "65 536 birlik xeshi = ENGINE_UNI_HASH (JDK 21)");
    if (h != ENGINE_UNI_HASH) printf("  C xesh 0x%016llX, kutilgan 0x%016llX — test_text --dump <gen.sh unidump fayli>\n",
                                     h, (unsigned long long)ENGINE_UNI_HASH);
    check(engine_uni_lower_t(0x130) == 'i', "İ → i (lower_t)");
    check(engine_uni_lower_t(0x401) == 0x451, "Ё → ё");
    check(engine_uni_lower_t('A') == 'a' && engine_uni_lower_t('B') == 0xFFFF, "A → a, B → yo'q (T da emas)");
    check(engine_uni_lower_t('\'') == '\'' && engine_uni_lower_t(0x44A) == 0x44A, "' va ъ — o'zi");
    static const u16char not_ws[] = {0xA0, 0x2007, 0x202F, 0x85, 0x180E, 0xFEFF};
    for (int i = 0; i < 6; i++) {
        char m[64]; snprintf(m, sizeof m, "U+%04X — whitespace emas", not_ws[i]);
        check(!(engine_uni_props(not_ws[i]) & 8), m);
    }
    static const u16char ws[] = {0x3000, 0x1680, 0x2028, ' ', '\t', 0x1F};
    for (int i = 0; i < 6; i++) {
        char m[64]; snprintf(m, sizeof m, "U+%04X — whitespace", ws[i]);
        check((engine_uni_props(ws[i]) & 8) != 0, m);
    }
    check((engine_uni_props(0x2160) & 2) != 0 && !(engine_uni_props(0x2160) & 1), "Ⅰ — upper, harf emas");
    check((engine_uni_props(0xAA) & 4) != 0 && (engine_uni_props(0x345) & 4) != 0, "ª va U+0345 — lower");
    check(engine_uni_props(0x2BC) == 1 && engine_uni_props(0x301) == 0, "ʼ — harf (Lm), U+0301 — hech narsa");
    int sur = 1;
    for (unsigned c = 0xD800; c <= 0xDFFF; c++) if (engine_uni_props((u16char)c) || engine_uni_lower_t((u16char)c) != 0xFFFF) sur = 0;
    check(sur, "D800–DFFF — props 0, lt yo'q");

    /* ---------- 2. Konvertatsiya namunalari ---------- */
    check(conv_is("Тошкент shahri", "Toşkent şahri", 0), "Тошкент shahri");
    check(conv_is("ma'no", "ma'no", 0) && conv_is("ma'no", "maʼno", ENGINE_TUTUQ), "ma'no: bayroqsiz ' · TUTUQ ʼ");
    check(conv_is("тобеъ", "tobeʼ", ENGINE_TUTUQ), "kirill ъ → ʼ shartsiz (TUTUQ)");
    check(conv_is("Исҳоқ", "Is'hoq", 0) && conv_is("ИСҲОҚ", "IS'HOQ", 0), "сҳ → s'h");
    check(conv_is("сh", "sh", 0), "сh (kirill с + lotin h) → sh, ş emas");
    check(conv_is("www.shop.uz shahar", "www.shop.uz şahar", 0), "www. bo'lagi tegilmaydi");
    check(conv_is("WwW.shop.uz", "WwW.shop.uz", 0) && conv_is("xwww.shop", "xwww.şop", 0), "[wW]{3}. faqat boshida");
    check(conv_is("shahar@example.com", "shahar@example.com", 0), "email tegilmaydi");
    check(conv_is("a://shahar", "a://shahar", 0) && conv_is("a:/shahar", "a:/şahar", 0), ":// bor/yo'q");
    check(conv_is("ЮНУС Юнус", "YUNUS Yunus", 0), "allCaps");
    check(conv_is("ер поезд цирк милиция", "yer poyezd sirk militsiya", 0), "е/ц qoidalari");
    check(conv_is("", "", 0), "bo'sh matn");
    {
        u16char s[] = {'a', 0, 's', 'h'}, out[8];
        size_t r = engine_text16(s, 4, out, 8, 0);
        check(r == 3 && out[0] == 'a' && out[1] == 0 && out[2] == 0x15F, "NUL — oddiy belgi (a\\0sh → a\\0ş)");
    }

    /* ---------- 3. API shartnomasi (mezon 8) ---------- */
    u16char one = 'a', buf[8];
    size_t need = 0, pos = 0;
    char b8[16];
    check(engine_text16(NULL, 0, NULL, 0, 0) == 0, "text16(NULL, 0, NULL, 0) = 0");
    check(engine_text16(NULL, 1, buf, 8, 0) == ENGINE_TEXT_ERR, "text16: src NULL, n > 0 → ERR");
    check(engine_text16(&one, 1, NULL, 1, 0) == ENGINE_TEXT_ERR, "text16: dst NULL, cap > 0 → ERR");
    check(engine_text16(&one, 1, buf, 8, 0x2) == ENGINE_TEXT_ERR && engine_text16(&one, 1, buf, 8, ENGINE_UTF8_STRICT) == ENGINE_TEXT_ERR,
          "text16: noma'lum bayroq → ERR");
    check(engine_text16(&one, ENGINE_TEXT_NMAX + 1, buf, 8, 0) == ENGINE_TEXT_ERR, "text16: n > NMAX → ERR");
    check(engine_utf8_to16("a", 1, buf, 8, 0, NULL, NULL) == ENGINE_EARG, "utf8_to16: need NULL → EARG");
    check(engine_utf8_to16("a", 1, buf, 8, ENGINE_TUTUQ, &need, NULL) == ENGINE_EARG, "utf8_to16: noma'lum bayroq → EARG");
    check(engine_utf8_to16(NULL, 1, buf, 8, 0, &need, NULL) == ENGINE_EARG && engine_utf8_to16("a", 1, NULL, 8, 0, &need, NULL) == ENGINE_EARG,
          "utf8_to16: NULL qoidalari → EARG");
    check(engine_utf16_to8(&one, 1, b8, 16, 0x1, &need, NULL) == ENGINE_EARG && engine_utf16_to8(&one, 1, NULL, 3, 0, &need, NULL) == ENGINE_EARG,
          "utf16_to8: EARG");
    check(engine_text8("a", 1, b8, 16, 0x4, &need, NULL) == ENGINE_EARG && engine_text8("a", 1, b8, 16, 0, NULL, NULL) == ENGINE_EARG
          && engine_text8(NULL, 2, b8, 16, 0, &need, NULL) == ENGINE_EARG, "text8: EARG");
    check(engine_text8("a", ENGINE_TEXT_NMAX + 1, b8, 16, 0, &need, NULL) == ENGINE_EARG, "text8: n > NMAX → EARG");
    check(engine_text8(NULL, 0, NULL, 0, 0, &need, NULL) == ENGINE_OK && need == 0, "text8: bo'sh matn");
    {
        u16char o2[4] = {7, 7, 7, 7};
        int rc = engine_utf8_to16("\xD1\x91\xD1\x91", 4, o2, 1, 0, &need, NULL);
        check(rc == ENGINE_ESPACE && need == 2 && o2[0] == 0x451 && o2[1] == 7, "utf8_to16: cap < need → ESPACE, need = 2");
        rc = engine_text8("\xD1\x91", 2, b8, 1, 0, &need, NULL);   /* ё → yo */
        check(rc == ENGINE_ESPACE && need == 2, "text8: cap < need → ESPACE, need = 2");
        rc = engine_text8("\xFF", 1, b8, 16, ENGINE_UTF8_STRICT, &need, &pos);
        check(rc == ENGINE_EUTF && pos == 0, "text8 STRICT: noto'g'ri bayt → EUTF, err_pos");
        rc = engine_text8("sh\xFF", 3, b8, 16, 0, &need, &pos);
        check(rc == ENGINE_OK && need == 5 && pos == 2 && !memcmp(b8, "\xC5\x9F\xEF\xBF\xBD", 5), "text8: sh FF → ş U+FFFD, err_pos 2");
        rc = engine_text8("ma'no", 5, b8, 16, ENGINE_TUTUQ, &need, &pos);
        check(rc == ENGINE_OK && need == 6 && pos == ENGINE_TEXT_ERR && !memcmp(b8, "ma\xCA\xBCno", 6), "text8: ma'no → maʼno (1 → 2 bayt)");
    }
    static const char *CAN[] = {"Тошкент shahri", "ёёёё", "Исҳоқ ma'no", "www.shop.uz сh", "ЁⅠ 😀ц", "s"};
    int can = 1;
    for (int i = 0; i < 6; i++) {
        u16char s16[64];
        size_t n = from8(CAN[i], s16, 64);
        if (!canary16(s16, n, 0) || !canary16(s16, n, ENGINE_TUTUQ)) can = 0;
        if (!canary8(CAN[i], strlen(CAN[i]), 0) || !canary8(CAN[i], strlen(CAN[i]), ENGINE_TUTUQ)) can = 0;
    }
    check(can, "cap = need − 1 va cap = 0: qaytish = need, qo'riqchi buzilmagan (text16, text8)");

    /* ёёё… = aynan 2n */
    {
        static u16char s[4096], o[8192];
        for (int i = 0; i < 4096; i++) s[i] = (i & 1) ? 0x451 : 0x401;
        check(engine_text16(s, 4096, o, 8192, 0) == 8192, "Ёё… (4096 birlik) → aynan 2n");
    }

    /* ---------- 4. Yolg'iz surrogat (mezon 10) ---------- */
    {
        u16char a[] = {0xD800, 0}, b[] = {0xDC00, 0}, c[] = {'a', 0xD800, 'h', 0}, d[] = {'s', 0xD800, 'h', 0};
        u16char e[] = {0x401, 0xD800, 0}, ew[] = {'Y', 'o', 0xD800, 0};
        check(conv16_is(a, a, 0) && conv16_is(b, b, ENGINE_TUTUQ), "yolg'iz D800 / DC00 o'zgarishsiz");
        check(conv16_is(c, c, 0), "aD800h → aD800h");
        check(conv16_is(d, d, 0), "sD800h → juftlashmaydi");
        check(conv16_is(e, ew, 0), "Ё + yolg'iz surrogat → Yo (katta emas)");
        u16char l[] = {'a', 'b', 0xDC00};
        int rc = engine_utf16_to8(l, 3, b8, 16, ENGINE_UTF8_STRICT, &need, &pos);
        check(rc == ENGINE_EUTF && pos == 2, "utf16_to8 STRICT: yolg'iz DC00 → EUTF, err_pos = 2");
        rc = engine_utf16_to8(l, 3, b8, 16, 0, &need, &pos);
        check(rc == ENGINE_OK && need == 5 && pos == 2 && !memcmp(b8, "ab\xEF\xBF\xBD", 5), "utf16_to8: yolg'iz → EF BF BD");
        u16char p2[] = {0xD83D, 0xDE00};
        rc = engine_utf16_to8(p2, 2, b8, 16, ENGINE_UTF8_STRICT, &need, &pos);
        check(rc == ENGINE_OK && need == 4 && pos == ENGINE_TEXT_ERR && !memcmp(b8, "\xF0\x9F\x98\x80", 4), "juft → 4 bayt");
        rc = engine_utf16_to8(p2, 1, b8, 16, 0, &need, NULL);
        check(rc == ENGINE_OK && need == 3, "uzilgan juft (oxirida D83D) → U+FFFD");
    }

    /* ---------- 5. UTF-8 dekoder (mezon 11) ---------- */
    for (size_t i = 0; i < sizeof U8 / sizeof U8[0]; i++) {
        char m[64]; snprintf(m, sizeof m, "utf8 holat %zu", i + 1);
        check(u8_case(&U8[i]), m);
    }
    {
        long scal = 0, bad = 0;
        u16char u[2], back[4];
        char e[8];
        for (unsigned cp = 0; cp <= 0x10FFFF; cp++) {
            if (cp >= 0xD800 && cp <= 0xDFFF) continue;
            size_t n = 1, m = 0, k = 0;
            if (cp >= 0x10000) { u[0] = (u16char)(0xD800 + ((cp - 0x10000) >> 10)); u[1] = (u16char)(0xDC00 + ((cp - 0x10000) & 0x3FF)); n = 2; }
            else u[0] = (u16char)cp;
            scal++;
            if (engine_utf16_to8(u, n, e, 8, ENGINE_UTF8_STRICT, &m, NULL) != ENGINE_OK
                || m != (size_t)(cp < 0x80 ? 1 : cp < 0x800 ? 2 : cp < 0x10000 ? 3 : 4)
                || engine_utf8_to16(e, m, back, 4, ENGINE_UTF8_STRICT, &k, NULL) != ENGINE_OK
                || k != n || memcmp(back, u, n * sizeof(u16char)) != 0) bad++;
        }
        check(scal == 1112064 && bad == 0, "1 112 064 skalyar: encode → decode = o'zi");
    }

    /* ---------- 6. Fuzz: uzunlik chegaralari (mezon 7) ---------- */
    alpha_init();
    {
        static u16char s[64], o[160], s2[64], o2[160];
        static char e8[256], o8[512], r8[512];
        long bad16 = 0, bad8 = 0, badeq = 0, badcan = 0;
        for (long it = 0; it < 1000000; it++) {
            size_t n = gen(s, 40);
            unsigned fl = rnd(2) ? ENGINE_TUTUQ : 0;
            size_t need16 = engine_text16(s, n, NULL, 0, fl);
            size_t len16 = engine_text16(s, n, o, 160, fl);
            if (need16 > ENGINE_TEXT16_MAX(n) || len16 != need16) bad16++;
            size_t m = 0, w = 0, k2 = 0, w2 = 0;
            engine_utf16_to8(s, n, e8, 256, 0, &m, NULL);
            if (engine_text8(e8, m, o8, 512, fl, &w, NULL) != ENGINE_OK || w > ENGINE_TEXT8_MAX(m)) bad8++;
            if (it % 8 == 0) {   /* text8 = encode(text16(decode)) */
                engine_utf8_to16(e8, m, s2, 64, 0, &k2, NULL);
                size_t l2 = engine_text16(s2, k2, o2, 160, fl);
                engine_utf16_to8(o2, l2, r8, 512, 0, &w2, NULL);
                if (w2 != w || memcmp(r8, o8, w) != 0) badeq++;
            }
            if (it % 100 == 0 && (!canary16(s, n, fl) || !canary8(e8, m, fl))) badcan++;
        }
        if (bad16 || bad8 || badeq || badcan) printf("  fuzz: text16 %ld · text8 %ld · teng %ld · qo'riqchi %ld\n", bad16, bad8, badeq, badcan);
        check(bad16 == 0, "fuzz 1 000 000: engine_text16 ≤ ENGINE_TEXT16_MAX(n), o'lchov = yozish");
        check(bad8 == 0, "fuzz 1 000 000: engine_text8 ≤ ENGINE_TEXT8_MAX(n)");
        check(badeq == 0, "fuzz: text8 = encode(text16(decode))");
        check(badcan == 0, "fuzz: cap = need − 1 / 0 qo'riqchi");
    }

    /* ---------- 7. Bo'lish xossasi (mezon 9): 10 000 fuzz satr ---------- */
    {
        static u16char s[96], whole[200], part[200];
        long bad = 0, splits = 0;
        for (int it = 0; it < 10000; it++) {
            size_t n = gen(s, 80);
            for (size_t i = 0; i < n; i++) if (rnd(6) == 0) s[i] = rnd(2) ? ' ' : 0x3000;   /* ko'proq bo'shliq */
            unsigned fl = rnd(2) ? ENGINE_TUTUQ : 0;
            size_t wl = engine_text16(s, n, whole, 200, fl);
            for (size_t i = 1; i < n; i++) {
                if (!(engine_uni_props(s[i - 1]) & 8)) continue;
                size_t a = engine_text16(s, i, part, 200, fl);
                size_t b = engine_text16(s + i, n - i, part + a, 200 - a, fl);
                splits++;
                if (a + b != wl || memcmp(part, whole, wl * sizeof(u16char)) != 0) bad++;
            }
        }
        printf("  bo'lish: %ld nuqta\n", splits);
        check(bad == 0 && splits > 10000, "bo'lish xossasi: bo'sh joydan keyin bo'lib o'girish = butun matn");
    }

    printf("test_text: %d/%d o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
