/*
 * Umumiy vektorlar (shared/vectors/convert.tsv, W-013) bo'yicha yadro testi.
 * Format v1 — shared/vectors/README.md. live: har belgi engine_char + engine_convert_text; keys: ⌫ (\b) va
 * reset (\k) bilan Windows semantikasi; text/cyr: engine_text16 (UTF-16) va engine_text8 (UTF-8), har birida o'lchov
 * rejimi (dst = NULL) ham; bo'lish xossasi (bo'sh joydan keyin bo'lib o'girish = butun matn, W-015).
 * "# android:" qatori = engine_uni.h dagi ENGINE_UNI_ENG_SHA/TR_SHA (W-016: jadval va vektorlar bitta Android manbasidan).
 * Format xatosi: "FORMAT <qator>: <sabab>", exit 1. Fayl faqat o'qiladi.
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../src/engine.h"
#define ENGINE_UNI_MACROS_ONLY
#include "../src/engine_uni.h"

#define MAXLINE 4096
#define MAXCP   (MAXLINE + 8)
#define BS      0x08u
#define RESET_K 0xFFFFFFFFu        /* \k — kursor/fokus o'zgardi */
#define MAXROWS 20000

enum { M_LIVE, M_KEYS, M_TEXT, M_CYR, M_N };
static const char *MODES[M_N] = {"live", "keys", "text", "cyr"};
enum { O_NONE, O_TUTUQ, O_NOUNDO };

static const char *HEADER = "mode\topt\tcat\tin\twant\tnote";

/* Toifa minimallari (dizayn 2-bo'lim). Jadvalda yo'q (mode, cat) — format xatosi. */
static const struct { const char *mode, *cat; int min; } MINS[] = {
    {"live", "asosiy", 25}, {"live", "katta", 20}, {"live", "apostrof", 24}, {"live", "apostrof_yoq", 6},
    {"live", "tutuq", 12}, {"live", "ajratuvchi", 10}, {"live", "oddiy", 12}, {"live", "zanjir", 12},
    {"live", "texnik", 10}, {"live", "qisqartma", 8}, {"live", "aralash", 8}, {"live", "matn", 8},
    {"live", "tirnoq", 1}, {"text", "tirnoq", 1},     /* tirnoq ichidagi so'z oxiri o' (lingvist q1, q2) */
    {"keys", "bekor", 12}, {"keys", "reset", 6}, {"keys", "oddiy_bs", 4}, {"keys", "tarix", 2}, {"keys", "noundo", 2},
    {"text", "asosiy", 15}, {"text", "texnik", 12}, {"text", "tutuq", 12}, {"text", "ajratuvchi", 5},
    {"text", "raqam", 6}, {"text", "qisqartma", 6}, {"text", "bosliq", 10}, {"text", "aralash", 8},
    {"text", "birikuvchi", 4}, {"cyr", "birikuvchi", 4}, {"cyr", "unicode", 6},     /* W-017 */
    {"cyr", "harflar", 20}, {"cyr", "ye", 12}, {"cyr", "ts", 10}, {"cyr", "yoyuya", 12}, {"cyr", "belgi", 10},
    {"cyr", "sh_ajratuvchi", 5}, {"cyr", "katta", 12}, {"cyr", "rus", 12}, {"cyr", "texnik", 4}, {"cyr", "gap", 6},
};
#define NMINS ((int)(sizeof MINS / sizeof MINS[0]))
#define MIN_TOTAL 300
#define MIN_TUTUQ_TEXT 8           /* text/tutuq da opt=tutuq */
#define MIN_TUTUQ_CYR  4           /* cyr/belgi da opt=tutuq */

/* Jonli yadro tan oladigan 6 apostrof (engine.c is_apostrophe) — qamrov uchun */
static const u32char APOS[6] = {0x27, 0x60, 0x2018, 0x2019, 0x02BB, 0x02BC};
static const u32char OG[4] = {'o', 'O', 'g', 'G'};

/* O'zbek kirill alifbosi: 35 harf (щ, ы — kirmaydi), kichik va katta */
static const u32char CYR_LO[35] = {
    0x430, 0x431, 0x432, 0x433, 0x434, 0x435, 0x451, 0x436, 0x437, 0x438, 0x439, 0x43A, 0x43B, 0x43C, 0x43D, 0x43E,
    0x43F, 0x440, 0x441, 0x442, 0x443, 0x444, 0x445, 0x446, 0x447, 0x448, 0x44A, 0x44C, 0x44D, 0x44E, 0x44F,
    0x45E, 0x49B, 0x493, 0x4B3};
static const u32char CYR_UP[35] = {
    0x410, 0x411, 0x412, 0x413, 0x414, 0x415, 0x401, 0x416, 0x417, 0x418, 0x419, 0x41A, 0x41B, 0x41C, 0x41D, 0x41E,
    0x41F, 0x420, 0x421, 0x422, 0x423, 0x424, 0x425, 0x426, 0x427, 0x428, 0x42A, 0x42C, 0x42D, 0x42E, 0x42F,
    0x40E, 0x49A, 0x492, 0x4B2};

/* Majburiy kirishlar (ROADMAP): live va cyr qatorlarining in maydonida */
static const char *MUST_LIVE[] = {"ma'no", "san'at", "Is'hoq", "as'hob"};
static const char *MUST_CYR[] = {"\xD1\x86\xD0\xB8\xD1\x80\xD0\xBA",                          /* цирк */
                                 "\xD0\xBA\xD0\xBE\xD0\xBD\xD1\x86\xD0\xB5\xD1\x80\xD1\x82",  /* концерт */
                                 "\xD1\x80\xD0\xB0\xD0\xB9\xD0\xBE\xD0\xBD"};                 /* район */

static const char *err;            /* unescape/utf8 xato sababi */

static void format_fail(int line, const char *why)
{
    printf("FORMAT %d: %s\n", line, why);
    exit(1);
}

/* Qat'iy UTF-8: ortiqcha uzun shakl, surrogat, > 10FFFF, uzilgan ketma-ketlik → -1 */
static int utf8_decode(const unsigned char *s, int n, u32char *out, int max)
{
    int i = 0, k = 0;
    while (i < n) {
        unsigned c = s[i], cp, need, min;
        if (c < 0x80) { cp = c; need = 0; min = 0; }
        else if ((c & 0xE0) == 0xC0) { cp = c & 0x1F; need = 1; min = 0x80; }
        else if ((c & 0xF0) == 0xE0) { cp = c & 0x0F; need = 2; min = 0x800; }
        else if ((c & 0xF8) == 0xF0) { cp = c & 0x07; need = 3; min = 0x10000; }
        else return -1;
        if (need && i + (int)need >= n) return -1;     /* uzilgan ketma-ketlik */
        for (unsigned j = 1; j <= need; j++) {
            if ((s[i + j] & 0xC0) != 0x80) return -1;
            cp = (cp << 6) | (s[i + j] & 0x3F);
        }
        if (cp < min || cp > 0x10FFFF || (cp >= 0xD800 && cp <= 0xDFFF)) return -1;
        if (k >= max) return -1;
        out[k++] = cp;
        i += 1 + need;
    }
    return k;
}

static int hexval(u32char h)
{
    if (h >= '0' && h <= '9') return (int)(h - '0');
    if (h >= 'A' && h <= 'F') return (int)(h - 'A' + 10);
    return -1;                     /* faqat katta hex */
}

/* Maydonni ochadi: \\ \t \n \r \uXXXX \UXXXXXXXX; keys = 1 bo'lsa \b → 0x08, \k → RESET_K. Xato → -1, err. */
static int unescape(const char *f, int n, u32char *out, int max, int keys)
{
    static u32char cp[MAXCP];
    int m = utf8_decode((const unsigned char *)f, n, cp, MAXCP);
    if (m < 0) { err = "noto'g'ri UTF-8"; return -1; }
    int k = 0;
    for (int i = 0; i < m; i++) {
        if (k >= max) { err = "maydon juda uzun"; return -1; }
        if (cp[i] != '\\') { out[k++] = cp[i]; continue; }
        if (++i >= m) { err = "oxirida yolg'iz \\"; return -1; }
        u32char e = cp[i];
        if (e == '\\') out[k++] = '\\';
        else if (e == 't') out[k++] = '\t';
        else if (e == 'n') out[k++] = '\n';
        else if (e == 'r') out[k++] = '\r';
        else if (e == 'b' && keys) out[k++] = BS;
        else if (e == 'k' && keys) out[k++] = RESET_K;
        else if (e == 'u' || e == 'U') {
            int len = e == 'u' ? 4 : 8;
            u32char v = 0;
            if (i + len >= m) { err = "qisqa \\u escape"; return -1; }
            for (int j = 1; j <= len; j++) {
                int d = hexval(cp[i + j]);
                if (d < 0) { err = "\\u da katta hex emas"; return -1; }
                v = v * 16 + (u32char)d;
            }
            if ((v >= 0xD800 && v <= 0xDFFF) || v > 0x10FFFF) { err = "\\u surrogat yoki chegaradan tashqari"; return -1; }
            out[k++] = v;
            i += len;
        } else {
            static char msg[40];
            if (e >= 0x21 && e < 0x7F) snprintf(msg, sizeof msg, "ruxsatsiz escape \\%c", (char)e);
            else snprintf(msg, sizeof msg, "ruxsatsiz escape");
            err = msg;
            return -1;
        }
    }
    return k;
}

/* Yangi Engine, har belgi engine_char — ekrandagi natija */
static int run_live(const u32char *in, int n, u32char *out, int max)
{
    Engine e; engine_init(&e);
    int len = 0;
    for (int i = 0; i < n; i++) {
        Action a = engine_char(&e, in[i]);
        if (!a.consume) { if (len < max) out[len++] = in[i]; continue; }
        for (int j = 0; j < a.backspaces && len; j++) len--;
        for (int j = 0; j < a.outlen && len < max; j++) out[len++] = a.out[j];
    }
    return len;
}

/* test_engine.c modeli: \b → engine_backspace (yutilmasa ekrandan 1 belgi o'chadi), \k → engine_reset */
static int run_keys(const u32char *in, int n, int undo, u32char *out, int max)
{
    Engine e; engine_init(&e);
    e.backspace_undo = undo;
    int len = 0;
    for (int i = 0; i < n; i++) {
        if (in[i] == RESET_K) { engine_reset(&e); continue; }
        Action a = in[i] == BS ? engine_backspace(&e) : engine_char(&e, in[i]);
        if (!a.consume) {
            if (in[i] == BS) { if (len) len--; }
            else if (len < max) out[len++] = in[i];
            continue;
        }
        for (int j = 0; j < a.backspaces && len; j++) len--;
        for (int j = 0; j < a.outlen && len < max; j++) out[len++] = a.out[j];
    }
    return len;
}

/* README kanonik shakli: ko'rinmas va apostrof turlari \uXXXX bilan */
static int force_escape(u32char c)
{
    return c < 0x20 || (c >= 0x7F && c <= 0x9F) || c == 0xA0 || c == 0xAD || c == 0xB4
        || (c >= 0x2B9 && c <= 0x2BD) || (c >= 0x300 && c <= 0x36F)
        || (c >= 0x2000 && c <= 0x200F) || c == 0x2018 || c == 0x2019 || c == 0x201B
        || (c >= 0x2028 && c <= 0x202F) || c == 0x2032 || (c >= 0x2060 && c <= 0x2064)
        || c == 0x3000 || c == 0xFEFF;
}

static void put_utf8(u32char c)
{
    if (c < 0x80) putchar((int)c);
    else if (c < 0x800) { putchar((int)(0xC0 | (c >> 6))); putchar((int)(0x80 | (c & 0x3F))); }
    else if (c < 0x10000) {
        putchar((int)(0xE0 | (c >> 12))); putchar((int)(0x80 | ((c >> 6) & 0x3F))); putchar((int)(0x80 | (c & 0x3F)));
    } else {
        putchar((int)(0xF0 | (c >> 18))); putchar((int)(0x80 | ((c >> 12) & 0x3F)));
        putchar((int)(0x80 | ((c >> 6) & 0x3F))); putchar((int)(0x80 | (c & 0x3F)));
    }
}

/* XATO chiqishida ko'rinmas belgilar \uXXXX, ⌫ \b, reset \k */
static void print_escaped(const u32char *s, int n)
{
    for (int i = 0; i < n; i++) {
        u32char c = s[i];
        if (c == RESET_K) fputs("\\k", stdout);
        else if (c == BS) fputs("\\b", stdout);
        else if (c == '\\') fputs("\\\\", stdout);
        else if (c == '\t') fputs("\\t", stdout);
        else if (c == '\n') fputs("\\n", stdout);
        else if (c == '\r') fputs("\\r", stdout);
        else if (force_escape(c)) printf("\\u%04X", c);
        else put_utf8(c);
    }
}

static void report(int line, const char *what, const u32char *in, int n, const u32char *want, int wn,
                   const u32char *got, int gn)
{
    printf("XATO qator %d [%s]: in=[", line, what);
    print_escaped(in, n);
    fputs("] want=[", stdout);
    print_escaped(want, wn);
    fputs("] chiqdi=[", stdout);
    print_escaped(got, gn);
    fputs("]\n", stdout);
}

static int same(const u32char *a, int an, const u32char *b, int bn)
{
    return an == bn && memcmp(a, b, (size_t)an * sizeof *a) == 0;
}

/* Takror kalit tekshiruvi uchun: (mode, opt, ochilgan in) */
typedef struct { int mode, opt, n; u32char *in; } Key;
static Key keys_seen[MAXROWS];
static int nkeys;

/* ---------- text/cyr (W-015) ---------- */
#define MAXU16 (2 * MAXCP + 8)
#define SPLIT_MAX (1 << 16)

/* Kod nuqtalar → UTF-16 (supplementary → juft) */
static int to16(const u32char *s, int n, u16char *out)
{
    int k = 0;
    for (int i = 0; i < n; i++) {
        if (s[i] >= 0x10000) {
            out[k++] = (u16char)(0xD800 + ((s[i] - 0x10000) >> 10));
            out[k++] = (u16char)(0xDC00 + ((s[i] - 0x10000) & 0x3FF));
        } else out[k++] = (u16char)s[i];
    }
    return k;
}

/* UTF-16 → kod nuqtalar (XATO chiqishi uchun; yolg'iz surrogat o'zicha) */
static int from16(const u16char *s, int n, u32char *out)
{
    int k = 0;
    for (int i = 0; i < n; i++) {
        if (s[i] >= 0xD800 && s[i] <= 0xDBFF && i + 1 < n && s[i + 1] >= 0xDC00 && s[i + 1] <= 0xDFFF) {
            out[k++] = 0x10000 + (((u32char)s[i] - 0xD800) << 10) + ((u32char)s[i + 1] - 0xDC00);
            i++;
        } else out[k++] = s[i];
    }
    return k;
}

/* Kod nuqtalar → UTF-8 baytlar */
static int to8(const u32char *s, int n, char *out)
{
    int k = 0;
    for (int i = 0; i < n; i++) {
        u32char c = s[i];
        if (c < 0x80) out[k++] = (char)c;
        else if (c < 0x800) { out[k++] = (char)(0xC0 | (c >> 6)); out[k++] = (char)(0x80 | (c & 0x3F)); }
        else if (c < 0x10000) {
            out[k++] = (char)(0xE0 | (c >> 12)); out[k++] = (char)(0x80 | ((c >> 6) & 0x3F)); out[k++] = (char)(0x80 | (c & 0x3F));
        } else {
            out[k++] = (char)(0xF0 | (c >> 18)); out[k++] = (char)(0x80 | ((c >> 12) & 0x3F));
            out[k++] = (char)(0x80 | ((c >> 6) & 0x3F)); out[k++] = (char)(0x80 | (c & 0x3F));
        }
    }
    return k;
}

/* text/cyr qatori: UTF-16 va UTF-8 yo'li, o'lchov va yozish rejimi. 1 = UTF-16 mos; *ok8 — UTF-8 yo'li */
static int check_text(int line, const char *what, const u32char *in, int n, const u32char *want, int wn, unsigned flags,
                      int *ok8)
{
    static u16char in16[MAXU16], want16[MAXU16], got16[2 * MAXU16];
    static char in8[4 * MAXCP], want8[4 * MAXCP], got8[6 * MAXU16];
    static u32char got[2 * MAXU16];
    int n16 = to16(in, n, in16), w16 = to16(want, wn, want16);
    size_t need = engine_text16(in16, (size_t)n16, NULL, 0, flags);
    size_t len = engine_text16(in16, (size_t)n16, got16, sizeof got16 / sizeof got16[0], flags);
    int ok = need == len && len == (size_t)w16 && memcmp(got16, want16, (size_t)w16 * sizeof(u16char)) == 0;
    if (!ok) {
        if (need != len) printf("XATO qator %d [%s]: o'lchov rejimi %zu != yozish %zu\n", line, what, need, len);
        report(line, what, in, n, want, wn, got, len <= (size_t)MAXU16 ? from16(got16, (int)len, got) : 0);
    }
    int n8 = to8(in, n, in8), w8 = to8(want, wn, want8);
    size_t need8 = 0, len8 = 0;
    int rc1 = engine_text8(in8, (size_t)n8, NULL, 0, flags, &need8, NULL);
    int rc2 = engine_text8(in8, (size_t)n8, got8, sizeof got8, flags, &len8, NULL);
    *ok8 = rc1 == ENGINE_OK && rc2 == ENGINE_OK && need8 == len8 && len8 == (size_t)w8 && memcmp(got8, want8, (size_t)w8) == 0;
    if (!*ok8)
        printf("XATO qator %d [%s utf8]: rc %d/%d, need %zu, len %zu, kutilgan %d bayt\n", line, what, rc1, rc2, need8, len8, w8);
    return ok;
}

/* Bo'lish xossasi: matnni har bo'sh joy birligidan keyin bo'lib, bo'laklarni alohida o'girib qo'shish = butun matn */
static int split_check(const u16char *s, size_t n, unsigned flags, int *splits)
{
    static u16char whole[2 * SPLIT_MAX], part[2 * SPLIT_MAX];
    size_t wl = engine_text16(s, n, whole, 2 * SPLIT_MAX, flags), bad = 0;
    for (size_t i = 1; i < n; i++) {
        if (!(engine_uni_props(s[i - 1]) & 8)) continue;   /* bit3 — isWhitespace */
        size_t a = engine_text16(s, i, part, 2 * SPLIT_MAX, flags);
        size_t b = engine_text16(s + i, n - i, part + a, 2 * SPLIT_MAX - a, flags);
        (*splits)++;
        if (a + b != wl || memcmp(part, whole, wl * sizeof(u16char)) != 0) {
            if (!bad) printf("XATO bo'lish: %zu-birlikdan keyin bo'lingan matn butunidan farq qiladi\n", i);
            bad++;
        }
    }
    return bad == 0;
}

static int is_cat(const char *s, int n)
{
    if (n == 0) return 0;
    for (int i = 0; i < n; i++) if (!((s[i] >= 'a' && s[i] <= 'z') || s[i] == '_')) return 0;
    return 1;
}

static int field_is(const char *f, int n, const char *lit) { return (int)strlen(lit) == n && memcmp(f, lit, (size_t)n) == 0; }

static int contains(const char *f, int n, const char *lit)
{
    int ln = (int)strlen(lit);
    for (int i = 0; i + ln <= n; i++) if (memcmp(f + i, lit, (size_t)ln) == 0) return 1;
    return 0;
}

int main(int argc, char **argv)
{
    const char *path = argc > 1 ? argv[1] : "../shared/vectors/convert.tsv";
    FILE *fp = fopen(path, "rb");
    if (!fp) {
        printf("test_vectors: %s topilmadi — Docker'da shared/ mount qilinganmi? (TESTING.md)\n", path);
        return 1;
    }
    static char buf[4 << 20];
    size_t size = fread(buf, 1, sizeof buf - 1, fp);
    int big = !feof(fp);
    fclose(fp);
    if (big) format_fail(0, "fayl juda katta");
    buf[size] = 0;

    if (size >= 3 && (unsigned char)buf[0] == 0xEF && (unsigned char)buf[1] == 0xBB && (unsigned char)buf[2] == 0xBF)
        format_fail(1, "BOM bor (UTF-8 BOMsiz bo'lishi kerak)");
    if (size == 0 || buf[size - 1] != '\n') format_fail(0, "fayl LF bilan tugamaydi");

    int counts[NMINS] = {0}, tutuq_text = 0, tutuq_cyr = 0;
    int apos_seen[6][4] = {{0}}, cyr_lo[35] = {0}, cyr_up[35] = {0};
    int must_live[4] = {0}, must_cyr[3] = {0}, live_SH = 0, live_Sh = 0;
    int have_format = 0, have_header = 0, have_android = 0, rows = 0;
    int live_ok = 0, live_all = 0, conv_ok = 0, keys_ok = 0, keys_all = 0;
    int text_ok = 0, text_n = 0, cyr_ok = 0, cyr_n = 0, u8_ok = 0;
    static u16char joined[2][SPLIT_MAX];   /* bo'lish xossasi: text/cyr kirishlari bo'sh joy bilan (opt bo'yicha) */
    size_t jn[2] = {0, 0};
    char android[96];
    snprintf(android, sizeof android, "# android: Engine.java %s Transliterator.java %s", ENGINE_UNI_ENG_SHA, ENGINE_UNI_TR_SHA);

    static u32char in[MAXCP], want[MAXCP], got[MAXCP];
    int line = 0;
    for (char *p = buf; p < buf + size; ) {
        char *eol = memchr(p, '\n', (size_t)(buf + size - p));
        int len = (int)(eol - p);
        line++;
        if (len > MAXLINE) format_fail(line, "qator 4096 baytdan uzun");
        if (memchr(p, '\r', (size_t)len)) format_fail(line, "CR bor (qator oxiri faqat LF)");
        if (utf8_decode((const unsigned char *)p, len, in, MAXCP) < 0) format_fail(line, "noto'g'ri UTF-8");
        char *l = p;
        p = eol + 1;
        if (len == 0) continue;
        if (l[0] == '#') {
            if (field_is(l, len, "# format: 1")) have_format = 1;
            if (len >= 10 && !memcmp(l, "# android:", 10)) {
                if (!field_is(l, len, android))
                    format_fail(line, "'# android:' SHA engine_uni.h dagidan farq qiladi (gen.sh write + gen.sh tables, W-016)");
                have_android = 1;
            }
            continue;
        }
        if (!have_header) {
            if (!field_is(l, len, HEADER)) format_fail(line, "sarlavha 'mode\\topt\\tcat\\tin\\twant\\tnote' emas");
            have_header = 1;
            continue;
        }

        /* 6 maydon */
        const char *f[6]; int fl[6], nf = 0;
        const char *s = l;
        for (int i = 0; i <= len; i++) {
            if (i == len || l[i] == '\t') {
                if (nf < 6) { f[nf] = s; fl[nf] = (int)(l + i - s); }
                nf++;
                s = l + i + 1;
            }
        }
        if (nf != 6) { char m[64]; snprintf(m, sizeof m, "maydonlar %d ta (6 kerak)", nf); format_fail(line, m); }

        int mode = -1, opt = -1;
        for (int i = 0; i < M_N; i++) if (field_is(f[0], fl[0], MODES[i])) mode = i;
        if (mode < 0) format_fail(line, "noma'lum mode");
        if (field_is(f[1], fl[1], "-")) opt = O_NONE;
        else if (field_is(f[1], fl[1], "tutuq") && (mode == M_TEXT || mode == M_CYR)) opt = O_TUTUQ;
        else if (field_is(f[1], fl[1], "noundo") && mode == M_KEYS) opt = O_NOUNDO;
        else format_fail(line, "noma'lum yoki bu rejimga mos kelmaydigan opt");
        if (!is_cat(f[2], fl[2])) format_fail(line, "toifa nomi [a-z_]+ emas");
        int ci = -1;
        for (int i = 0; i < NMINS; i++)
            if (!strcmp(MINS[i].mode, MODES[mode]) && field_is(f[2], fl[2], MINS[i].cat)) ci = i;
        if (ci < 0) format_fail(line, "noma'lum toifa (MINS jadvalida yo'q)");
        if (field_is(f[4], fl[4], "?")) format_fail(line, "want = '?' (generator to'ldirmagan)");

        int n = unescape(f[3], fl[3], in, MAXCP, mode == M_KEYS);
        if (n < 0) { char m[96]; snprintf(m, sizeof m, "in: %s", err); format_fail(line, m); }
        int wn = unescape(f[4], fl[4], want, MAXCP, 0);
        if (wn < 0) { char m[96]; snprintf(m, sizeof m, "want: %s", err); format_fail(line, m); }

        for (int i = 0; i < nkeys; i++)
            if (keys_seen[i].mode == mode && keys_seen[i].opt == opt && same(keys_seen[i].in, keys_seen[i].n, in, n))
                format_fail(line, "takror kalit (mode, opt, in)");
        if (nkeys >= MAXROWS) format_fail(line, "qatorlar juda ko'p");
        keys_seen[nkeys].mode = mode; keys_seen[nkeys].opt = opt; keys_seen[nkeys].n = n;
        keys_seen[nkeys].in = malloc((size_t)(n ? n : 1) * sizeof(u32char));
        if (!keys_seen[nkeys].in) { puts("xotira yetmadi"); return 1; }
        memcpy(keys_seen[nkeys].in, in, (size_t)n * sizeof(u32char));
        nkeys++;

        if (mode == M_CYR) {
            int cyr = 0;
            for (int i = 0; i < n; i++) if (in[i] >= 0x400 && in[i] <= 0x4FF) cyr = 1;
            if (!cyr) format_fail(line, "cyr qatorida kirill harf yo'q");
        }

        rows++;
        counts[ci]++;
        if (opt == O_TUTUQ && mode == M_TEXT && !strcmp(MINS[ci].cat, "tutuq")) tutuq_text++;
        if (opt == O_TUTUQ && mode == M_CYR && !strcmp(MINS[ci].cat, "belgi")) tutuq_cyr++;

        if (mode == M_LIVE) {
            if (!strcmp(MINS[ci].cat, "apostrof"))
                for (int i = 0; i + 1 < n; i++)
                    for (int a = 0; a < 6; a++) for (int b = 0; b < 4; b++)
                        if (in[i] == OG[b] && in[i + 1] == APOS[a]) apos_seen[a][b] = 1;
            for (int i = 0; i < 4; i++) if (contains(f[3], fl[3], MUST_LIVE[i])) must_live[i] = 1;
            if (fl[3] >= 2 && f[3][0] == 'S' && f[3][1] == 'H') live_SH = 1;
            if (fl[3] >= 2 && f[3][0] == 'S' && f[3][1] == 'h') live_Sh = 1;

            live_all++;
            int gn = run_live(in, n, got, MAXCP);
            if (same(got, gn, want, wn)) live_ok++;
            else report(line, "live", in, n, want, wn, got, gn);
            gn = engine_convert_text(in, n, got);
            if (same(got, gn, want, wn)) conv_ok++;
            else report(line, "convert_text", in, n, want, wn, got, gn);
        } else if (mode == M_KEYS) {
            keys_all++;
            int gn = run_keys(in, n, opt != O_NOUNDO, got, MAXCP);
            if (same(got, gn, want, wn)) keys_ok++;
            else report(line, "keys", in, n, want, wn, got, gn);
        } else {
            int ok8, ok = check_text(line, MODES[mode], in, n, want, wn, opt == O_TUTUQ ? ENGINE_TUTUQ : 0, &ok8);
            if (mode == M_TEXT) { text_n++; text_ok += ok; } else { cyr_n++; cyr_ok += ok; }
            u8_ok += ok8;
            static u16char tmp[MAXU16];
            int t16 = to16(in, n, tmp), g = opt == O_TUTUQ;
            if (jn[g] + (size_t)t16 + 1 <= SPLIT_MAX) {
                memcpy(joined[g] + jn[g], tmp, (size_t)t16 * sizeof(u16char));
                jn[g] += (size_t)t16;
                joined[g][jn[g]++] = ' ';
            }
        }
        if (mode == M_CYR) {
            for (int i = 0; i < n; i++)
                for (int k = 0; k < 35; k++) {
                    if (in[i] == CYR_LO[k]) cyr_lo[k] = 1;
                    if (in[i] == CYR_UP[k]) cyr_up[k] = 1;
                }
            for (int i = 0; i < 3; i++) if (contains(f[3], fl[3], MUST_CYR[i])) must_cyr[i] = 1;
        }
    }
    if (!have_format) format_fail(0, "'# format: 1' qatori yo'q");
    if (!have_header) format_fail(0, "sarlavha yo'q");
    int splits = 0;
    int split_ok = split_check(joined[0], jn[0], 0, &splits) & split_check(joined[1], jn[1], ENGINE_TUTUQ, &splits);

    /* Qamrov */
    int cov = 1;
    if (rows < MIN_TOTAL) { printf("QAMROV: jami %d < %d\n", rows, MIN_TOTAL); cov = 0; }
    for (int i = 0; i < NMINS; i++)
        if (counts[i] < MINS[i].min) { printf("QAMROV: %s/%s %d < %d\n", MINS[i].mode, MINS[i].cat, counts[i], MINS[i].min); cov = 0; }
    if (tutuq_text < MIN_TUTUQ_TEXT) { printf("QAMROV: text/tutuq opt=tutuq %d < %d\n", tutuq_text, MIN_TUTUQ_TEXT); cov = 0; }
    if (tutuq_cyr < MIN_TUTUQ_CYR) { printf("QAMROV: cyr/belgi opt=tutuq %d < %d\n", tutuq_cyr, MIN_TUTUQ_CYR); cov = 0; }
    for (int a = 0; a < 6; a++) for (int b = 0; b < 4; b++)
        if (!apos_seen[a][b]) { printf("QAMROV: live/apostrof da %c + U+%04X yo'q\n", (int)OG[b], APOS[a]); cov = 0; }
    for (int k = 0; k < 35; k++) {
        if (!cyr_lo[k]) { fputs("QAMROV: cyr da kichik harf yo'q: ", stdout); put_utf8(CYR_LO[k]); putchar('\n'); cov = 0; }
        if (!cyr_up[k]) { fputs("QAMROV: cyr da katta harf yo'q: ", stdout); put_utf8(CYR_UP[k]); putchar('\n'); cov = 0; }
    }
    for (int i = 0; i < 4; i++) if (!must_live[i]) { printf("QAMROV: live majburiy kirish yo'q: %s\n", MUST_LIVE[i]); cov = 0; }
    for (int i = 0; i < 3; i++) if (!must_cyr[i]) { printf("QAMROV: cyr majburiy kirish yo'q: %s\n", MUST_CYR[i]); cov = 0; }
    if (!live_SH || !live_Sh) { puts("QAMROV: live da SH… va Sh… bilan boshlanadigan kirish kerak"); cov = 0; }
    if (!have_android) { puts("QAMROV: '# android:' qatori yo'q (W-016 SHA bog'lanishi)"); cov = 0; }

    printf("vektorlar: %d qator · live %d/%d (convert_text %d/%d) · keys %d/%d · text %d/%d · cyr %d/%d (utf8 %d/%d) · qamrov %s\n",
           rows, live_ok, live_all, conv_ok, live_all, keys_ok, keys_all, text_ok, text_n, cyr_ok, cyr_n,
           u8_ok, text_n + cyr_n, cov ? "OK" : "XATO");
    printf("bo'lish xossasi: %d bo'lish (text+cyr kirishlari, %zu + %zu birlik) · %s\n", splits, jn[0], jn[1], split_ok ? "OK" : "XATO");
    for (int i = 0; i < nkeys; i++) free(keys_seen[i].in);
    return (cov && live_ok == live_all && conv_ok == live_all && keys_ok == keys_all && text_ok == text_n && cyr_ok == cyr_n
            && u8_ok == text_n + cyr_n && split_ok) ? 0 : 1;
}
