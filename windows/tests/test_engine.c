/* Yadroni Linuxda sinash: klaviatura kiritishini simulyatsiya qilib, ekrandagi matnni tekshiradi. */
#include <stdio.h>
#include <string.h>
#include <stdlib.h>
#include <wchar.h>
#include <locale.h>
#include "../src/engine.h"

#define BS 0x08

static wchar_t screen[256];
static int slen;

static void apply(Action a, u32char typed)
{
    if (!a.consume) {
        if (typed == BS) { if (slen) slen--; }
        else screen[slen++] = (wchar_t)typed;
        return;
    }
    for (int i = 0; i < a.backspaces && slen; i++) slen--;
    for (int i = 0; i < a.outlen; i++) screen[slen++] = (wchar_t)a.out[i];
}

/* "\b" -> Backspace, "|" -> fokus/kursor o'zgarishi (reset) */
static void type(Engine *e, const wchar_t *keys)
{
    for (; *keys; keys++) {
        if (*keys == L'|') { engine_reset(e); continue; }
        if (*keys == BS) apply(engine_backspace(e), BS);
        else apply(engine_char(e, *keys), *keys);
    }
}

static int fails, total;

static void check(const wchar_t *keys, const wchar_t *expected)
{
    Engine e; engine_init(&e);
    slen = 0;
    type(&e, keys);
    screen[slen] = 0;
    total++;
    if (wcscmp(screen, expected) != 0) {
        fails++;
        printf("XATO: kiritish=[%ls] kutilgan=[%ls] chiqdi=[%ls]\n", keys, expected, screen);
    }
}

static void check_text(const wchar_t *src, const wchar_t *expected)
{
    u32char in[256], out[256]; int n = (int)wcslen(src);
    for (int i = 0; i < n; i++) in[i] = (u32char)src[i];
    int m = engine_convert_text(in, n, out);
    wchar_t got[256]; for (int i = 0; i < m; i++) got[i] = (wchar_t)out[i]; got[m] = 0;
    total++;
    if (wcscmp(got, expected) != 0) { fails++; printf("XATO matn: [%ls] -> [%ls], kutilgan [%ls]\n", src, got, expected); }
}

int main(void)
{
    setlocale(LC_ALL, "C.UTF-8");

    /* Asosiy qoidalar */
    check(L"shahar", L"şahar");
    check(L"choy", L"çoy");
    check(L"o'zbek", L"özbek");
    check(L"tog'", L"toğ");
    check(L"o`qituvchi", L"öqituvçi");
    check(L"o\x2018zbek", L"özbek");          /* to'g'ri o‘ belgisi */
    check(L"g\x02BB" L"alaba", L"ğalaba");
    check(L"O'zbekiston", L"Özbekiston");
    check(L"Shahrisabz", L"Şahrisabz");
    check(L"SHAHAR", L"ŞAHAR");
    check(L"CHOY", L"ÇOY");
    check(L"G'ALABA", L"ĞALABA");
    check(L"Cho'lpon", L"Çölpon");
    check(L"bog'cha", L"boğça");
    check(L"mashhur", L"maşhur");
    check(L"o'g'il", L"öğil");
    check(L"Toshkent shahri", L"Toşkent şahri");
    check(L"Takomillashtirilgan", L"Takomillaştirilgan");

    /* Tutuq belgisi bilan ajratilgan s'h konvertatsiya qilinmaydi */
    check(L"Is'hoq", L"Is'hoq");
    check(L"as'hob", L"as'hob");

    /* Oddiy so'zlar buzilmaydi (raqobatchidagi "ss" muammosi yo'q) */
    check(L"kassa", L"kassa");
    check(L"issiq", L"issiq");
    check(L"massa", L"massa");
    check(L"ma'no", L"ma'no");
    check(L"ta'lim", L"ta'lim");

    /* Backspace bilan bekor qilish: inglizcha so'zlar */
    check(L"sh\bow", L"show");
    check(L"ch\beck", L"check");
    check(L"o'\b", L"o'");
    /* Bekor qilingandan keyin yana bir Backspace oddiy o'chiradi */
    check(L"sh\b\b", L"s");
    /* Oddiy xato tuzatish: Backspace keyin qayta yozish */
    check(L"sa\bh", L"ş");
    check(L"s\bsh", L"ş");

    /* Tarix noma'lum bo'lsa (bo'sh joydan keyin Backspace) juftlik yo'q */
    check(L"s|\bh", L"h");
    /* Kursor ko'chsa (sichqoncha, strelka) juftlik hosil bo'lmaydi */
    check(L"s|h", L"sh");

    /* Yangi harfdan keyin yana h — juftlik emas */
    check(L"shh", L"şh");
    check(L"ssh", L"sş");

    /* Butun matn konvertori */
    check_text(L"O'zbekiston Respublikasi Toshkent shahri", L"Özbekiston Respublikasi Toşkent şahri");
    check_text(L"Is'hoq bog'chaga bordi", L"Is'hoq boğçaga bordi");

    printf("%d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
