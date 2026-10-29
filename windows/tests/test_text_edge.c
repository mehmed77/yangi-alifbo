/* Butun matn yadrosi (W-015) — chegaraviy holatlar (windows-tester, 2026-10-29).
 * test_text.c ni to'ldiradi: cap = 0 (dst bor), aynan ENGINE_TEXT16_MAX / TEXT8_MAX ga teng chiqish, n > NMAX (kodeklar),
 * faqat surrogatlar, 4 baytli UTF-8 chegaralari, 6 xil apostrof, KATTA/kichik, oxirgi belgi.
 * Yig'ish: gcc -Wall -Wextra -O2 -o build/test_text_edge tests/test_text_edge.c src/engine.c */
#include <stdio.h>
#include <string.h>
#include "../src/engine.h"

static int total, fails;
static void check(int ok, const char *name)
{
    total++;
    if (!ok) { fails++; printf("XATO: %s\n", name); }
}

/* UTF-8 kirish → engine_text8 → kutilgan UTF-8 */
static int conv_is(const char *src, const char *want, unsigned flags)
{
    char out[256];
    size_t need = 0;
    int rc = engine_text8(src, strlen(src), out, sizeof out, flags, &need, NULL);
    return rc == ENGINE_OK && need == strlen(want) && memcmp(out, want, need) == 0;
}

static int same16(const u16char *s, size_t n, unsigned flags)
{
    u16char o[256];
    size_t r = engine_text16(s, n, o, 256, flags);
    return r == n && memcmp(o, s, n * sizeof(u16char)) == 0;
}

int main(void)
{
    /* ---------- 1. cap = 0, dst != NULL — o'lchov, hech narsa yozilmaydi ---------- */
    {
        u16char s[] = {0x401, 's', 'h'}, o[4] = {7, 7, 7, 7};
        size_t r = engine_text16(s, 3, o, 0, 0);
        check(r == 3 && o[0] == 7 && o[1] == 7, "text16: cap = 0, dst bor → need (Yoş = 3), dst tegilmagan");
        char b8[4] = {9, 9, 9, 9};
        size_t need = 0;
        int rc = engine_text8("sh", 2, b8, 0, 0, &need, NULL);
        check(rc == ENGINE_ESPACE && need == 2 && b8[0] == 9, "text8: cap = 0, dst bor → ESPACE, need 2, dst tegilmagan");
        rc = engine_text8("", 0, b8, 0, 0, &need, NULL);
        check(rc == ENGINE_OK && need == 0, "text8: bo'sh kirish, cap = 0 → OK, need 0");
        u16char e[1];
        check(engine_text16(e, 0, o, 4, ENGINE_TUTUQ) == 0 && o[0] == 7, "text16: n = 0 (src bor) → 0");
    }

    /* ---------- 2. Aynan ENGINE_TEXT16_MAX(n): cap = 2n bilan to'liq, qo'riqchi buzilmaydi ---------- */
    {
        static const u16char maxin[][4] = {
            {0x401, 0x401, 0x401, 0x401},   /* ЁЁЁЁ → YOYOYOYO */
            {0x44E, 0x44E, 0x44E, 0x44E},   /* юююю → yuyuyuyu */
            {0x42F, 0x44F, 0x42F, 0x44F},   /* ЯяЯя */
            {0x435, 0x435, 0x435, 0x435},   /* ееее (so'z boshi / unlidan keyin → ye) */
        };
        int ok = 1;
        for (int t = 0; t < 4; t++) {
            u16char o[9];
            for (int i = 0; i < 9; i++) o[i] = 0xABCD;
            size_t r = engine_text16(maxin[t], 4, o, ENGINE_TEXT16_MAX(4), 0);
            if (r != ENGINE_TEXT16_MAX(4) || o[8] != 0xABCD) { ok = 0; printf("  maxin %d: r=%zu\n", t, r); }
            for (int i = 0; i < 9; i++) o[i] = 0xABCD;
            size_t r1 = engine_text16(maxin[t], 4, o, ENGINE_TEXT16_MAX(4) - 1, 0);
            if (r1 != r || o[7] != 0xABCD) ok = 0;
        }
        check(ok, "text16: chiqish = aynan 2n (Ё/ю/Яя/е), cap = 2n yetadi, 2n−1 da need qaytadi, qo'riqchi butun");
    }

    /* ---------- 3. Aynan ENGINE_TEXT8_MAX(n): FF × n → 3n bayt ---------- */
    {
        char in[16], out[64];
        memset(in, '\xFF', 16);
        memset(out, 0x55, sizeof out);
        size_t need = 0, pos = 0;
        int rc = engine_text8(in, 16, out, ENGINE_TEXT8_MAX(16), 0, &need, &pos);
        check(rc == ENGINE_OK && need == 48 && pos == 0 && out[48] == 0x55, "text8: FF × 16 → aynan 48 bayt = TEXT8_MAX, qo'riqchi butun");
        memset(out, 0x55, sizeof out);
        rc = engine_text8(in, 16, out, 47, 0, &need, NULL);
        check(rc == ENGINE_ESPACE && need == 48 && out[47] == 0x55, "text8: cap = 3n − 1 → ESPACE, need 3n, qo'riqchi butun");
        rc = engine_text8(in, 16, out, 64, ENGINE_UTF8_STRICT, &need, &pos);
        check(rc == ENGINE_EUTF && pos == 0, "text8 STRICT: FF × 16 → EUTF, err_pos 0");
    }

    /* ---------- 4. n > ENGINE_TEXT_NMAX — kodeklar ham rad etadi ---------- */
    {
        u16char u = 'a', o[4];
        char b[8];
        size_t need = 0;
        check(engine_utf8_to16("a", ENGINE_TEXT_NMAX + 1, o, 4, 0, &need, NULL) == ENGINE_EARG, "utf8_to16: n > NMAX → EARG");
        check(engine_utf16_to8(&u, ENGINE_TEXT_NMAX + 1, b, 8, 0, &need, NULL) == ENGINE_EARG, "utf16_to8: n > NMAX → EARG");
        check(engine_text16(&u, (size_t)-1, o, 4, 0) == ENGINE_TEXT_ERR, "text16: n = SIZE_MAX → ERR");
        check(engine_text8("a", (size_t)-1, b, 8, 0, &need, NULL) == ENGINE_EARG, "text8: n = SIZE_MAX → EARG");
    }

    /* ---------- 5. Faqat surrogatlar ---------- */
    {
        u16char hi[100], lo[100], rev[] = {0xDC00, 0xD800, 0xDC01, 0xD801}, mix[] = {0xD800, 0xD83D, 0xDE00, 0xDC00};
        for (int i = 0; i < 100; i++) { hi[i] = (u16char)(0xD800 + i); lo[i] = (u16char)(0xDFFF - i); }
        check(same16(hi, 100, 0) && same16(hi, 100, ENGINE_TUTUQ), "100 ta yuqori surrogat o'zgarishsiz");
        check(same16(lo, 100, 0) && same16(lo, 100, ENGINE_TUTUQ), "100 ta past surrogat o'zgarishsiz");
        check(same16(rev, 4, 0), "teskari tartib (DC00 D800 …) o'zgarishsiz");
        check(same16(mix, 4, 0), "D800 + juft + DC00 o'zgarishsiz");
        char b[32];
        size_t need = 0, pos = 0;
        u16char t[] = {0xD800, 0xD800, 0xDC00};
        int rc = engine_utf16_to8(t, 3, b, 32, 0, &need, &pos);
        check(rc == ENGINE_OK && need == 7 && pos == 0 && !memcmp(b, "\xEF\xBF\xBD\xF0\x90\x80\x80", 7),
              "utf16_to8: D800 D800 DC00 → U+FFFD + U+10000, err_pos 0");
        rc = engine_utf16_to8(rev, 4, b, 32, ENGINE_UTF8_STRICT, &need, &pos);
        check(rc == ENGINE_EUTF && pos == 0, "utf16_to8 STRICT: DC00 boshida → EUTF, err_pos 0");
        rc = engine_utf16_to8(rev, 4, b, 32, 0, &need, &pos);
        check(rc == ENGINE_OK && need == 10, "utf16_to8: DC00 [D800 DC01] D801 → U+FFFD + U+10001 + U+FFFD (10 bayt)");
    }

    /* ---------- 6. 4 baytli UTF-8 chegaralari va uzilishlar ---------- */
    {
        u16char o[16];
        size_t need = 0, pos = 0;
        int rc = engine_utf8_to16("\xF0\x8F\xBF\xBF", 4, o, 16, ENGINE_UTF8_STRICT, &need, &pos);
        check(rc == ENGINE_EUTF && pos == 0, "F0 8F BF BF (ortiqcha uzun U+FFFF) STRICT → EUTF 0");
        rc = engine_utf8_to16("\xF0\x8F\xBF\xBF", 4, o, 16, 0, &need, &pos);
        check(rc == ENGINE_OK && need == 4 && o[0] == 0xFFFD && o[3] == 0xFFFD, "F0 8F BF BF → 4 × U+FFFD");
        rc = engine_utf8_to16("\xEF\xBF\xBF\xDF\xBF\xC2\x80\x7F", 8, o, 16, ENGINE_UTF8_STRICT, &need, &pos);
        check(rc == ENGINE_OK && need == 4 && o[0] == 0xFFFF && o[1] == 0x7FF && o[2] == 0x80 && o[3] == 0x7F,
              "chegaralar U+FFFF, U+07FF, U+0080, U+007F — to'g'ri");
        rc = engine_utf8_to16("a\xF0\x9F", 3, o, 16, 0, &need, &pos);
        check(rc == ENGINE_OK && need == 2 && o[1] == 0xFFFD && pos == 1, "a + uzilgan 4 bayt (oxirida) → a U+FFFD, err_pos 1");
        rc = engine_utf8_to16("a\xF0\x9F", 3, o, 16, ENGINE_UTF8_STRICT, &need, &pos);
        check(rc == ENGINE_EUTF && pos == 1, "a + uzilgan 4 bayt STRICT → EUTF 1");
        rc = engine_utf8_to16("\xF4\x8F\xBF\xBF\xF4\x90", 6, o, 16, 0, &need, &pos);
        check(rc == ENGINE_OK && need == 4 && o[0] == 0xDBFF && o[1] == 0xDFFF && o[2] == 0xFFFD && o[3] == 0xFFFD && pos == 4,
              "U+10FFFF + F4 90 → juft + 2 × U+FFFD, err_pos 4");
        rc = engine_utf8_to16("\xF0\x9F\x98\x80", 4, o, 1, 0, &need, NULL);
        check(rc == ENGINE_ESPACE && need == 2, "4 bayt → 2 birlik: cap 1 → ESPACE, need 2");
        check(conv_is("\xF0\x9F\x98\x80sh\xF0\x9F\x98\x80", "\xF0\x9F\x98\x80\xC5\x9F\xF0\x9F\x98\x80", 0), "😀sh😀 → 😀ş😀");
    }

    /* ---------- 7. 6 xil apostrof (Engine.isApostrophe) ---------- */
    {
        static const char *AP[6] = {"'", "`", "\xE2\x80\x98", "\xE2\x80\x99", "\xCA\xBB", "\xCA\xBC"};
        int okc = 1, okt = 1, okk = 1;
        for (int i = 0; i < 6; i++) {
            char a[32], b[32];
            snprintf(a, sizeof a, "o%szbek g%sisht", AP[i], AP[i]);
            if (!conv_is(a, "\xC3\xB6zbek \xC4\x9Fi\xC5\x9Ft", 0)) { okc = 0; printf("  apostrof %d: combine\n", i); }
            snprintf(a, sizeof a, "O%sZBEK G%sISHT", AP[i], AP[i]);
            if (!conv_is(a, "\xC3\x96ZBEK \xC4\x9EI\xC5\x9ET", 0)) { okk = 0; printf("  apostrof %d: KATTA\n", i); }
            snprintf(a, sizeof a, "ma%sno", AP[i]);
            if (!conv_is(a, "ma\xCA\xBCno", ENGINE_TUTUQ)) { okt = 0; printf("  apostrof %d: TUTUQ\n", i); }
            snprintf(b, sizeof b, "ma%sno", AP[i]);
            if (!conv_is(a, b, 0)) { okt = 0; printf("  apostrof %d: bayroqsiz\n", i); }
        }
        check(okc, "6 apostrof: o?zbek g?isht → özbek ğişt");
        check(okk, "6 apostrof: O?ZBEK G?ISHT → ÖZBEK ĞIŞT");
        check(okt, "6 apostrof: TUTUQ bilan ma?no → maʼno, bayroqsiz o'zgarmaydi");
    }

    /* ---------- 8. KATTA/kichik va oxirgi belgi ---------- */
    check(conv_is("SH Sh sH sh", "\xC5\x9E \xC5\x9E \xC5\x9F \xC5\x9F", 0), "SH Sh sH sh → Ş Ş ş ş (birinchi harf bo'yicha)");
    check(conv_is("CH Ch cH", "\xC3\x87 \xC3\x87 \xC3\xA7", 0), "CH Ch cH → Ç Ç ç");
    check(conv_is("s", "s", 0) && conv_is("o", "o", 0) && conv_is("g", "g", 0), "yolg'iz oxirgi s/o/g o'zgarmaydi");
    check(conv_is("bosh", "bo\xC5\x9F", 0) && conv_is("yo'", "y\xC3\xB6", 0), "oxirida sh → ş, o' → ö");
    check(conv_is("ma'", "ma'", ENGINE_TUTUQ) && conv_is("'a", "'a", ENGINE_TUTUQ), "TUTUQ: oxirgi/birinchi apostrof — harflar orasida emas");
    check(conv_is("ssh", "s\xC5\x9F", 0) && conv_is("shh", "\xC5\x9Fh", 0), "ssh → sş, shh → şh (chapdan ochko'z)");
    check(conv_is("s\nh", "s\nh", 0) && conv_is("s h", "s h", 0), "bo'shliq juftni ajratadi");

    printf("test_text_edge: %d/%d o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
