/* Belgilangan matn (W-018) — chegaraviy holatlar (windows-tester, 2026-10-29): faqat CR/LF, surrogat chegarasidagi segment,
 * 64K chegarasi, bo'sh run (ESHAPE), uzun qator, noto'g'ri ConvertHotkey satrlari, xabar buferi chegarasi.
 * Yig'ish: gcc -Wall -Wextra -O2 -o build/test_seltext_edge tests/test_seltext_edge.c src/seltext.c src/engine.c */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../src/seltext.h"

static int total, fails;

static void check(int cond, const char *what)
{
    total++;
    if (!cond) { fails++; printf("XATO: %s\n", what); }
}

static size_t U(const char *s, u16char *out, size_t cap)
{
    size_t need = 0;
    if (engine_utf8_to16(s, strlen(s), out, cap, ENGINE_UTF8_STRICT, &need, NULL) != ENGINE_OK) return (size_t)-1;
    return need;
}

/* Oxiridan qo'llash src → dst (plan_valid'ning soddalashgan nusxasi) */
static int applies(const u16char *src, size_t n, const SelPlan *p)
{
    static u16char buf[2 * SEL_READ_MAX + 16];
    size_t len = n;
    memcpy(buf, src, n * sizeof(u16char));
    for (size_t k = p->nseg; k-- > 0;) {
        SelSeg s = p->seg[k];
        for (size_t i = 0; i < s.dst_len; i++) if (sel_is_hard(p->dst[s.dst_off + i])) return 0;
        memmove(buf + s.src_off + s.dst_len, buf + s.src_off + s.src_len, (len - s.src_off - s.src_len) * sizeof(u16char));
        memcpy(buf + s.src_off, p->dst + s.dst_off, s.dst_len * sizeof(u16char));
        len = len - s.src_len + s.dst_len;
    }
    return len == p->dst_len && memcmp(buf, p->dst, len * sizeof(u16char)) == 0;
}

/* Kutilgan: rc, nseg; nseg ≥ 1 bo'lsa birinchi segment [off, off+len) → rep */
static void plan_is(const u16char *s, size_t n, int rc_want, size_t nseg, size_t off, size_t len, const char *rep8, const char *what)
{
    SelPlan p;
    int rc = sel_plan(s, n, &p);
    int ok = rc == rc_want && p.nseg == nseg;
    if (ok && rc == SEL_OK) ok = applies(s, n, &p);
    if (ok && rc != SEL_OK) ok = p.dst == NULL && p.seg == NULL;
    if (ok && rep8 && nseg) {
        static u16char r[512];
        size_t rl = U(rep8, r, 512);
        ok = p.seg[0].src_off == off && p.seg[0].src_len == len && p.seg[0].dst_len == rl
             && memcmp(p.dst + p.seg[0].dst_off, r, rl * sizeof(u16char)) == 0;
    }
    if (!ok) printf("  rc=%d nseg=%zu\n", rc, p.nseg);
    sel_plan_free(&p);
    check(ok, what);
}

static void plan8(const char *in8, int rc_want, size_t nseg, size_t off, size_t len, const char *rep8, const char *what)
{
    static u16char s[512];
    size_t n = U(in8, s, 512);
    plan_is(s, n, rc_want, nseg, off, len, rep8, what);
}

static void hk(const char *in, size_t n, int rc_want, const char *canon)
{
    static u16char s[128];
    size_t k = 0;
    /* n — UTF-8 baytlar (ichki NUL uchun); har bayt ASCII deb olinadi, aks holda UTF-8 dekod */
    int ascii = 1;
    for (size_t i = 0; i < n; i++) if ((unsigned char)in[i] >= 0x80) ascii = 0;
    if (ascii) { for (size_t i = 0; i < n; i++) s[k++] = (u16char)(unsigned char)in[i]; }
    else k = U(in, s, 128);
    SelHotkey h = {77, 77};
    int rc = sel_hotkey_parse(s, k, &h);
    int ok = rc == rc_want;
    if (ok && rc == SEL_HK_OK && canon) {
        char f[32];
        ok = sel_hotkey_format(h, f, sizeof f) == strlen(canon) && strcmp(f, canon) == 0;
    }
    if (ok && rc != SEL_HK_OK) ok = h.mods == 77 && h.vk == 77;
    char w[128]; snprintf(w, sizeof w, "tugma [%.*s] (n=%zu) → %d", (int)n, in, n, rc_want);
    if (!ok) printf("  rc=%d\n", rc);
    check(ok, w);
}

int main(void)
{
    /* ---------- 1. Faqat qattiq belgilar (CR/LF/TAB) ---------- */
    plan8("\r\n", SEL_NOCHANGE, 0, 0, 0, NULL, "faqat CRLF → NOCHANGE");
    plan8("\n\n\t\r", SEL_NOCHANGE, 0, 0, 0, NULL, "faqat LF/TAB/CR → NOCHANGE");
    plan8(" \n ", SEL_NOCHANGE, 0, 0, 0, NULL, "bo'shliq + LF → NOCHANGE");
    plan8("\r\nshahar\r\n", SEL_OK, 1, 2, 6, "şahar", "CRLF ichidagi so'z: segment [2,8), CR/LF yozilmaydi");
    plan8("\n\nchoy", SEL_OK, 1, 2, 4, "çoy", "boshida bo'sh qatorlar");

    /* ---------- 2. Surrogat chegarasida segment ---------- */
    plan8("😀shahar😀", SEL_OK, 1, 2, 6, "şahar", "emoji orasida: segment [2,8), surrogat kesilmaydi");
    plan8("shahar😀", SEL_OK, 1, 0, 6, "şahar", "oxirida emoji");
    plan8("😀😀sh", SEL_OK, 1, 4, 2, "ş", "2 juftdan keyin sh");
    {
        static u16char s[8] = {0xD83D, 's', 'h'};            /* yolg'iz yuqori surrogat + sh */
        plan_is(s, 3, SEL_OK, 1, 1, 2, "ş", "yolg'iz D83D dan keyin sh: segment [1,3)");
        static u16char t[8] = {'s', 'h', 0xDC00};            /* sh + yolg'iz past surrogat */
        plan_is(t, 3, SEL_OK, 1, 0, 2, "ş", "sh dan keyin yolg'iz DC00");
        static u16char e[8] = {0xD83D, 'o', '\'', 0xDE00};   /* juft "ichiga" o' tushgan — ikkalasi ham yolg'iz */
        plan_is(e, 4, SEL_OK, 1, 1, 2, "ö", "yolg'iz surrogatlar orasida o' → ö");
        static u16char c[8] = {0xD83D, 0xDE00, 's', 'h'};
        check(sel_cp_offset(c, 2) == 1, "cp: segment boshi juftdan keyin → Model B ofset 1");
    }

    /* ---------- 3. 64K chegarasi ---------- */
    {
        static u16char big[SEL_READ_MAX + 2];
        size_t N = SEL_READ_MAX;
        for (size_t i = 0; i < N; i++) big[i] = 'a';
        big[N - 2] = 's'; big[N - 1] = 'h';
        plan_is(big, N, SEL_ETOOMANY, 0, 0, 0, NULL, "64K bitta token, oxirida sh → ETOOMANY (fail-closed, 8192 dan uzun)");
        for (size_t i = 0; i < N; i++) big[i] = (i % 64 == 63) ? '\n' : 'a';
        big[N - 3] = '\n'; big[N - 2] = 's'; big[N - 1] = 'h';
        plan_is(big, N, SEL_OK, 1, N - 2, 2, "ş", "64K, qatorlarga bo'lingan, oxirgi qator sh → 1 segment");
        plan_is(big, N + 1, SEL_ETOOLONG, 0, 0, 0, NULL, "64K + 1 → ETOOLONG");
        for (size_t i = 0; i < N; i++) big[i] = 0x446;      /* ц × 65536 → ts × 65536: dst = 2n (ENGINE_TEXT16_MAX) */
        plan_is(big, N, SEL_ETOOMANY, 0, 0, 0, NULL, "ц × 64K → dst 2n, ETOOMANY (xotira chegarasi buzilmaydi)");
        for (size_t i = 0; i < N; i++) big[i] = (i % 2) ? '\n' : 0x446;   /* 32768 qator "ц" → 256 dan ko'p segment */
        plan_is(big, N, SEL_ETOOMANY, 0, 0, 0, NULL, "32 768 o'zgargan qator → ETOOMANY");
    }

    /* ---------- 4. Uzun qator (abzas) — birinchi..oxirgi o'zgargan token bitta segment ---------- */
    {
        static u16char s[12000];
        size_t n = 0;
        const char *a = "shahar ", *b = "choy";
        for (int k = 0; a[k]; k++) s[n++] = (u16char)a[k];
        for (int i = 0; i < 9000; i++) s[n++] = (i % 6 == 5) ? ' ' : 'x';
        s[n++] = ' ';
        for (int k = 0; b[k]; k++) s[n++] = (u16char)b[k];
        plan_is(s, n, SEL_ETOOMANY, 0, 0, 0, NULL,
                "bitta qatorda 2 so'z 9000 birlik oralig'ida → ETOOMANY (qator-run dizayni: abzas > 8192 rad)");
        n = 0;
        for (int k = 0; a[k]; k++) s[n++] = (u16char)a[k];
        for (int i = 0; i < 8000; i++) s[n++] = (i % 6 == 5) ? ' ' : 'x';
        s[n++] = ' ';
        for (int k = 0; b[k]; k++) s[n++] = (u16char)b[k];
        plan_is(s, n, SEL_OK, 1, 0, n, NULL, "8000 birlik oraliq → OK, bitta segment (o'rtasi ham qayta yoziladi)");
    }

    /* ---------- 5. Bo'sh run (ESHAPE) va token yo'qolishi ---------- */
    plan8("ь\nshahar", SEL_ESHAPE, 0, 0, 0, NULL, "birinchi qator faqat ь → ESHAPE, ikkinchi qator ham yozilmaydi");
    plan8("Ь", SEL_ESHAPE, 0, 0, 0, NULL, "faqat Ь (katta) → ESHAPE");
    plan8("ьь\tчой", SEL_ESHAPE, 0, 0, 0, NULL, "TAB dan oldin bo'sh run → ESHAPE");
    plan8("сь", SEL_OK, 1, 0, 2, "s", "сь → s (run bo'sh emas)");
    plan8("ъ", SEL_OK, 1, 0, 1, "'", "faqat ъ → ' (bo'sh emas)");
    plan8("shahar ь", SEL_OK, 1, 0, 8, "şahar ", "oxirgi token yo'qoladi → run butun segment, bo'shliq qoladi");

    /* ---------- 6. Tinish chegaralari ---------- */
    plan8("\"shahar\"", SEL_OK, 1, 1, 6, "şahar", "qo'shtirnoq kesiladi");
    plan8("...shahar!!!", SEL_OK, 1, 3, 6, "şahar", "nuqta/undov kesiladi");
    plan8("ko'k", SEL_OK, 1, 0, 4, "kök", "ichidagi apostrof — kesilmaydi");
    plan8("'shahar'", SEL_OK, 1, 1, 6, "şahar", "chetdagi apostrof (o'zgarmagan) kesiladi");

    /* ---------- 7. ConvertHotkey noto'g'ri satrlari ---------- */
    hk("Ctrl+Shift+Y+", 13, SEL_HK_BAD, NULL);
    hk("+Y", 2, SEL_HK_BAD, NULL);
    hk("+", 1, SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+Alt+Alt+Y", 20, SEL_HK_BAD, NULL);
    hk("Alt+Ctrl+Shift+Y", 16, SEL_HK_OK, "Ctrl+Alt+Shift+Y");
    hk("Shift+Alt+F1", 12, SEL_HK_OK, "Alt+Shift+F1");
    hk("Ctrl+Shift+ Y", 13, SEL_HK_OK, "Ctrl+Shift+Y");
    hk("Ctrl-Shift-Y", 12, SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+F", 12, SEL_HK_OK, "Ctrl+Shift+F");
    hk("Ctrl+Shift+F10", 14, SEL_HK_OK, "Ctrl+Shift+F10");
    hk("Ctrl+Shift+F99", 14, SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+F1 0", 15, SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+F123", 15, SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+Ｙ", strlen("Ctrl+Shift+Ｙ"), SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+ÿ", strlen("Ctrl+Shift+ÿ"), SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+Y\0", 13, SEL_HK_BAD, NULL);                 /* ichki NUL */
    hk("Ctrl\0+Shift+Y", 13, SEL_HK_BAD, NULL);
    hk("00", 2, SEL_HK_BAD, NULL);
    hk(" off ", 5, SEL_HK_OFF, NULL);
    hk("Off", 3, SEL_HK_OFF, NULL);
    hk("öçiqq", strlen("öçiqq"), SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+öçiq", strlen("Ctrl+Shift+öçiq"), SEL_HK_BAD, NULL);
    hk("Win+Shift+Y", 11, SEL_HK_BAD, NULL);
    hk("LCtrl+Shift+Y", 13, SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+Shift+Y", 18, SEL_HK_BAD, NULL);
    hk("Ctrl+Alt+Shift+F12", 18, SEL_HK_BAD, NULL);
    hk("Ctrl+Shift+\tY", 13, SEL_HK_OK, "Ctrl+Shift+Y");
    hk("Ctrl+Shift+Y\r", 13, SEL_HK_BAD, NULL);                 /* CR kesilmaydi (faqat ' ' va TAB) */
    {
        /* 63 birlik: boshida 51 bo'shliq + "Ctrl+Shift+Y" → OK; 64 → BAD */
        static char b[80];
        memset(b, ' ', 51); memcpy(b + 51, "Ctrl+Shift+Y", 12);
        hk(b, 63, SEL_HK_OK, "Ctrl+Shift+Y");
        memset(b, ' ', 52); memcpy(b + 52, "Ctrl+Shift+Y", 12);
        hk(b, 64, SEL_HK_BAD, NULL);
    }

    /* ---------- 8. Xabar buferi chegarasi ---------- */
    {
        char out[128];
        const char *m = "Parol maydonida işlamaydi.";
        size_t L = strlen(m);
        check(sel_message_fill(SEL_M_PASSWORD, NULL, 0, 0, out, L + 1) == L && strcmp(out, m) == 0, "xabar: cap = L+1 → to'liq");
        check(sel_message_fill(SEL_M_PASSWORD, NULL, 0, 0, out, L) == 0 && out[0] == 0, "xabar: cap = L → 0");
        check(sel_message_fill(SEL_GO, NULL, 0, 0, out, 1) == 0 && out[0] == 0, "xabar: SEL_GO → bo'sh");
        check(sel_message_fill(SEL_M_PARTIAL, "x", 4294967295u, 0, out, sizeof out) > 0 && strstr(out, "(4294967295 / 0 joy)"),
              "xabar: %u maksimal son");
    }

    /* ---------- 9. sel_keys — SEL_CHUNK chegarasi ---------- */
    {
        static u16char s[SEL_CHUNK + 1];
        static SelKey k[2 * SEL_CHUNK + 2];
        for (size_t i = 0; i <= SEL_CHUNK; i++) s[i] = 0x15F;
        check(sel_keys(s, SEL_CHUNK, k, 2 * SEL_CHUNK) == 2 * SEL_CHUNK, "keys: aynan SEL_CHUNK → 2·SEL_CHUNK");
        check(sel_keys(s, SEL_CHUNK + 1, k, 2 * SEL_CHUNK) == 0, "keys: SEL_CHUNK + 1, cap 2·SEL_CHUNK → 0");
        s[SEL_CHUNK - 1] = 0x2028;
        check(sel_keys(s, SEL_CHUNK, k, 2 * SEL_CHUNK) == 0, "keys: oxirgi birlik U+2028 → 0");
    }

    printf("test_seltext_edge: %d/%d o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
