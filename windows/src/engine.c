#include "engine.h"

static int is_apostrophe(u32char c)
{
    return c == 0x27   /* '  */
        || c == 0x60   /* `  */
        || c == 0x2018 /* ‘  */
        || c == 0x2019 /* ’  */
        || c == 0x02BB /* ʻ  */
        || c == 0x02BC;/* ʼ  */
}

static int is_upper_ascii(u32char c) { return c >= 'A' && c <= 'Z'; }

/* Ikki belgi juftligi yangi harfga aylanadimi? Aylansa — natijani qaytaradi, aks holda 0. */
static u32char combine(u32char first, u32char second)
{
    int up = is_upper_ascii(first);
    u32char f = up ? first + 32 : first;

    if (second == 'h' || second == 'H') {
        if (f == 's') return up ? 0x015E /* Ş */ : 0x015F /* ş */;
        if (f == 'c') return up ? 0x00C7 /* Ç */ : 0x00E7 /* ç */;
        return 0;
    }
    if (is_apostrophe(second)) {
        if (f == 'o') return up ? 0x00D6 /* Ö */ : 0x00F6 /* ö */;
        if (f == 'g') return up ? 0x011E /* Ğ */ : 0x011F /* ğ */;
    }
    return 0;
}

static u32char prev_char(const Engine *e) { return e->hlen ? e->hist[e->hlen - 1] : 0; }

static void push(Engine *e, u32char c)
{
    if (e->hlen == 64) {               /* faqat oxirgi qismini saqlaymiz */
        for (int i = 0; i < 32; i++) e->hist[i] = e->hist[i + 32];
        e->hlen = 32;
    }
    e->hist[e->hlen++] = c;
}

static void pop(Engine *e) { if (e->hlen) e->hlen--; }

void engine_init(Engine *e)
{
    e->hlen = 0;
    e->can_undo = 0;
    e->undo_text[0] = e->undo_text[1] = 0;
    e->backspace_undo = 1;
}

void engine_reset(Engine *e)
{
    e->hlen = 0;
    e->can_undo = 0;
}

static Action pass(void)
{
    Action a = {0, 0, 0, {0, 0}};
    return a;
}

Action engine_char(Engine *e, u32char ch)
{
    Action a = pass();
    u32char prev = prev_char(e);
    u32char res = prev ? combine(prev, ch) : 0;

    if (res) {
        a.consume = 1;
        a.backspaces = 1;      /* oldingi harfni (s/c/o/g) o'chiramiz */
        a.out[0] = res;
        a.outlen = 1;
        e->can_undo = 1;
        e->undo_text[0] = prev;
        e->undo_text[1] = ch;
        pop(e);
        push(e, res);          /* yangi harf bilan keyingi juftlik hosil bo'lmaydi */
        return a;
    }

    e->can_undo = 0;
    push(e, ch);
    return a;
}

Action engine_backspace(Engine *e)
{
    Action a = pass();
    if (e->can_undo && e->backspace_undo) {
        a.consume = 1;
        a.backspaces = 1;      /* yangi harfni o'chiramiz */
        a.out[0] = e->undo_text[0];
        a.out[1] = e->undo_text[1];
        a.outlen = 2;
        e->can_undo = 0;
        pop(e);
        push(e, e->undo_text[0]);
        push(e, e->undo_text[1]);
        return a;
    }
    /* Oddiy o'chirish: tarixdan bitta belgini olib tashlaymiz */
    e->can_undo = 0;
    pop(e);
    return a;
}

int engine_convert_text(const u32char *src, int n, u32char *dst)
{
    int i = 0, j = 0;
    while (i < n) {
        u32char res = (i + 1 < n) ? combine(src[i], src[i + 1]) : 0;
        if (res) {
            dst[j++] = res;
            i += 2;
        } else {
            dst[j++] = src[i++];
        }
    }
    return j;
}

/*
 * ---------- Butun matn → yangi alifbo (1-bosqich, W-015) ----------
 * D-011 / W-010 paritet xaritasi (Java faqat o'qiladi; C natijasi Android'nikiga birlikma-birlik teng):
 *   is_apostrophe, combine (yuqorida)    = Engine.isApostrophe, Engine.combine — MANBA juftiga (сh → sh, ş emas)
 *   engine_text16                        = Transliterator.convert(CharSequence, boolean) (43–66)
 *   tr_technical                         = technical (69–72): @ · :// · boshida [wW][wW][wW]. (toLowerCase(ROOT)siz —
 *                                          GenTables barcha kod nuqtalar bo'yicha isbotlaydi)
 *   tr_cyrillic                          = cyrillic (75–87): prev/next — manba belgilari
 *   tr_letter                            = letter (93–104): е → ye/e, ц → ts/s, qolgani LAT; 3 shakl — engine_uni.h
 *   tr_between_letters                   = betweenLetters (121–124): CHIQISHning oxirgi birligi (Out.last/have)
 *   tr_word_start, tr_is_vowel           = wordStart (246), isVowel (248); prev == 0 — matn boshi
 *   uni_props, uni_lower_t               = Character.isLetter/isUpperCase/isLowerCase/isWhitespace/toLowerCase(char)
 *                                          (engine_uni.h, JDK 21 dan generatsiya qilingan)
 *   ko'chirilmaydi: toCyrillic, toOldLatin, fixMixed, typed (1-bosqich doirasidan tashqari)
 * Yadro sof va qayta kiriluvchan: global holat yo'q; engine_text8 dan tashqari xotira ajratilmaydi.
 */
#include <stdlib.h>
#include "engine_uni.h"

enum { P_LETTER = 1, P_UPPER = 2, P_LOWER = 4, P_SPACE = 8 };

#define TUTUQ_CH 0x02BCu               /* ʼ — rasmiy tutuq belgisi (Transliterator.TUTUQ) */
#define NO_LOWER 0xFFFFu

static unsigned uni_props(u16char c) { return uni_blk[(size_t)uni_idx[c / UNI_B] * UNI_B + c % UNI_B]; }

/* Tartiblangan massivda ikkilik qidiruv (step — element qadami: 1 yoki juftlar uchun 2); topilmasa -1 */
static int find_sorted(const uint16_t *a, int n, int step, unsigned c)
{
    int lo = 0, hi = n - 1;
    while (lo <= hi) {
        int mid = (lo + hi) / 2;
        unsigned v = a[mid * step];
        if (v == c) return mid;
        if (v < c) lo = mid + 1; else hi = mid - 1;
    }
    return -1;
}

/* Character.toLowerCase(c), agar natija T = CYR ∪ VOWELS ∪ "ъь'" da bo'lsa; aks holda NO_LOWER */
static unsigned uni_lower_t(u16char c)
{
    if (c > uni_t[UNI_T_N - 1] && c > uni_lt[(UNI_LT_N - 1) * 2]) return NO_LOWER;   /* tez yo'l: oraliqdan tashqari */
    if (find_sorted(uni_t, UNI_T_N, 1, c) >= 0) return c;
    int k = find_sorted(uni_lt, UNI_LT_N, 2, c);
    return k >= 0 ? uni_lt[k * 2 + 1] : NO_LOWER;
}

unsigned engine_uni_props(u16char c) { return uni_props(c); }
unsigned engine_uni_lower_t(u16char c) { return uni_lower_t(c); }

static int index_of(const uint16_t *a, int n, unsigned c)
{
    for (int i = 0; i < n; i++) if (a[i] == c) return i;
    return -1;
}

static int tr_is_vowel(u16char c) { return c != 0 && index_of(tr_vowels, TR_VOWELS_N, uni_lower_t(c)) >= 0; }

static int tr_word_start(u16char prev) { return prev == 0 || !(uni_props(prev) & P_LETTER) || is_apostrophe(prev); }

/* Chiqish: cap gacha yoziladi, j — doim kerakli uzunlik; last/have — betweenLetters uchun (o'lchov rejimida ham) */
typedef struct { u16char *dst; size_t cap, j; u16char last; int have; } Out;

static void out_put(Out *o, u16char c)
{
    if (o->j < o->cap) o->dst[o->j] = c;
    o->j++;
    o->last = c;
    o->have = 1;
}

/* letter(c, prev, allCaps): buf ga ≤ 2 birlik, uzunlikni qaytaradi */
static int tr_letter(u16char c, u16char prev, int allcaps, u16char *buf)
{
    unsigned lc = uni_lower_t(c), lp = uni_lower_t(prev);
    int up = (uni_props(c) & P_UPPER) != 0, k;
    if (lc == 0x0435 /* е */)
        k = tr_word_start(prev) || tr_is_vowel(prev) || lp == 0x044A /* ъ */ || lp == 0x044C /* ь */ || lp == 0x27
            ? TR_LAT_YE : TR_LAT_E;
    else if (lc == 0x0446 /* ц */) k = tr_is_vowel(prev) ? TR_LAT_TS : TR_LAT_S;
    else if ((k = index_of(tr_cyr, TR_CYR_N, lc)) < 0) { buf[0] = c; return 1; }
    int n0 = tr_lat_n[k][0], shape;
    if (!up || n0 == 0 || (n0 == 1 && tr_lat_s[k][0][0] == 0x27)) shape = 0;   /* lat.isEmpty() || lat.equals("'") */
    else if (allcaps || n0 == 1) shape = 2;                                      /* toUpperCase(ROOT) */
    else shape = 1;                                                              /* Bosh harf + qolgani */
    int len = tr_lat_n[k][shape];
    for (int i = 0; i < len; i++) buf[i] = tr_lat_s[k][shape][i];
    return len;
}

/* cyrillic(s, i, out): buf ga ≤ 3 birlik (*len), ishlatilgan manba birliklari sonini qaytaradi */
static size_t tr_cyrillic(const u16char *s, size_t n, size_t i, u16char *buf, int *len)
{
    u16char c = s[i], prev = i > 0 ? s[i - 1] : 0, next = i + 1 < n ? s[i + 1] : 0;
    unsigned pc = uni_props(c), pp = uni_props(prev), pn = uni_props(next);
    if (uni_lower_t(c) == 0x0441 /* с */ && uni_lower_t(next) == 0x04B3 /* ҳ */) {
        buf[0] = (pc & P_UPPER) ? 'S' : 's';
        buf[1] = '\'';
        buf[2] = (pn & P_UPPER) ? 'H' : 'h';
        *len = 3;
        return 2;
    }
    /* Katta harf: butun so'z katta (ЮНУС) — hammasi katta; aks holda faqat birinchisi (Юнус → Yunus) */
    int allcaps = (pn & P_UPPER) || ((pp & P_UPPER) && !(pn & P_LOWER));
    *len = tr_letter(c, prev, allcaps, buf);
    return 1;
}

/* Sayt manzili yoki email (bo'sh joysiz bo'lak [from, to)) — tegilmaydi */
static int tr_technical(const u16char *s, size_t from, size_t to)
{
    if (to - from >= 4 && (s[from] | 0x20) == 'w' && (s[from + 1] | 0x20) == 'w' && (s[from + 2] | 0x20) == 'w'
        && s[from + 3] == '.')
        return 1;
    for (size_t i = from; i < to; i++) {
        if (s[i] == '@') return 1;
        if (s[i] == ':' && i + 2 < to && s[i + 1] == '/' && s[i + 2] == '/') return 1;
    }
    return 0;
}

/* Apostrof ikki harf orasidami (ma'no) — tirnoq emas ('salom') */
static int tr_between_letters(const Out *o, const u16char *s, size_t n, size_t i)
{
    return o->have && (uni_props(o->last) & P_LETTER) && i + 1 < n && (uni_props(s[i + 1]) & P_LETTER);
}

size_t engine_text16(const u16char *src, size_t n, u16char *dst, size_t cap, unsigned flags)
{
    if ((flags & ~ENGINE_TUTUQ) || (!src && n) || (!dst && cap) || n > ENGINE_TEXT_NMAX) return ENGINE_TEXT_ERR;
    int tutuq = (flags & ENGINE_TUTUQ) != 0;
    Out o = {dst, cap, 0, 0, 0};
    size_t i = 0;
    while (i < n) {
        if (i == 0 || (uni_props(src[i - 1]) & P_SPACE)) {   /* bo'lak boshi — texnik tekshiruv faqat shu yerda (O(n)) */
            size_t e = i;
            while (e < n && !(uni_props(src[e]) & P_SPACE)) e++;
            if (tr_technical(src, i, e)) {
                while (i < e) out_put(&o, src[i++]);
                continue;
            }
        }
        u16char c = src[i];
        unsigned lc = uni_lower_t(c);
        if (lc != NO_LOWER && index_of(tr_cyr, TR_CYR_N, lc) >= 0) {
            u16char buf[3];
            int len;
            i += tr_cyrillic(src, n, i, buf, &len);
            /* tutuq: kirill natijasidagi ' (ъ, сҳ) shartsiz ʼ ga (Java 57-qator) */
            for (int k = 0; k < len; k++) out_put(&o, tutuq && buf[k] == '\'' ? (u16char)TUTUQ_CH : buf[k]);
            continue;
        }
        u32char r = i + 1 < n ? combine(c, src[i + 1]) : 0;
        if (r) { out_put(&o, (u16char)r); i += 2; }
        else if (tutuq && is_apostrophe(c) && c != TUTUQ_CH && tr_between_letters(&o, src, n, i)) { out_put(&o, TUTUQ_CH); i++; }
        else { out_put(&o, c); i++; }
    }
    return o.j;
}

/* ---------- UTF-8 o'ram (o'z kodek: qat'iy yoki U+FFFD "maximal subpart", Unicode jadval 3-7) ---------- */

static void put16(u16char *dst, size_t cap, size_t *j, u16char c)
{
    if (*j < cap) dst[*j] = c;
    (*j)++;
}

int engine_utf8_to16(const char *src, size_t n, u16char *dst, size_t cap, unsigned flags, size_t *need, size_t *err_pos)
{
    if ((flags & ~ENGINE_UTF8_STRICT) || !need || (!src && n) || (!dst && cap) || n > ENGINE_TEXT_NMAX) return ENGINE_EARG;
    const unsigned char *s = (const unsigned char *)src;
    size_t i = 0, j = 0, first_bad = ENGINE_TEXT_ERR;
    while (i < n) {
        unsigned b = s[i];
        if (b < 0x80) { put16(dst, cap, &j, (u16char)b); i++; continue; }
        size_t len = 0, k = 1;
        unsigned cp = 0, lo = 0x80, hi = 0xBF;
        if (b >= 0xC2 && b <= 0xDF) { len = 2; cp = b & 0x1F; }
        else if (b == 0xE0) { len = 3; cp = b & 0x0F; lo = 0xA0; }                 /* ortiqcha uzun shakl yo'q */
        else if ((b >= 0xE1 && b <= 0xEC) || b == 0xEE || b == 0xEF) { len = 3; cp = b & 0x0F; }
        else if (b == 0xED) { len = 3; cp = b & 0x0F; hi = 0x9F; }                 /* surrogatlar (D800–DFFF) yo'q */
        else if (b == 0xF0) { len = 4; cp = b & 0x07; lo = 0x90; }
        else if (b >= 0xF1 && b <= 0xF3) { len = 4; cp = b & 0x07; }
        else if (b == 0xF4) { len = 4; cp = b & 0x07; hi = 0x8F; }                 /* > 10FFFF yo'q */
        /* len == 0: 80–C1 (davom bayti, ortiqcha uzun 2 baytli), F5–FF — bitta noto'g'ri bayt */
        while (k < len && i + k < n && s[i + k] >= lo && s[i + k] <= hi) {
            cp = (cp << 6) | (s[i + k] & 0x3Fu);
            lo = 0x80; hi = 0xBF;
            k++;
        }
        if (len && k == len) {
            if (cp >= 0x10000) {
                put16(dst, cap, &j, (u16char)(0xD800 + ((cp - 0x10000) >> 10)));
                put16(dst, cap, &j, (u16char)(0xDC00 + ((cp - 0x10000) & 0x3FF)));
            } else put16(dst, cap, &j, (u16char)cp);
            i += len;
            continue;
        }
        if (flags & ENGINE_UTF8_STRICT) {
            *need = 0;
            if (err_pos) *err_pos = i;
            return ENGINE_EUTF;
        }
        if (first_bad == ENGINE_TEXT_ERR) first_bad = i;
        put16(dst, cap, &j, 0xFFFD);   /* maximal subpart: bosh bayt + mos kelgan davom baytlari → bitta U+FFFD */
        i += k;
    }
    *need = j;
    if (err_pos) *err_pos = first_bad;
    return dst && cap < j ? ENGINE_ESPACE : ENGINE_OK;
}

static void put8(char *dst, size_t cap, size_t *j, unsigned b)
{
    if (*j < cap) dst[*j] = (char)b;
    (*j)++;
}

int engine_utf16_to8(const u16char *src, size_t n, char *dst, size_t cap, unsigned flags, size_t *need, size_t *err_pos)
{
    if ((flags & ~ENGINE_UTF8_STRICT) || !need || (!src && n) || (!dst && cap) || n > ENGINE_TEXT_NMAX) return ENGINE_EARG;
    size_t i = 0, j = 0, first_bad = ENGINE_TEXT_ERR;
    while (i < n) {
        unsigned c = src[i];
        if (c >= 0xD800 && c <= 0xDBFF && i + 1 < n && src[i + 1] >= 0xDC00 && src[i + 1] <= 0xDFFF) {
            unsigned cp = 0x10000 + ((c - 0xD800) << 10) + (src[i + 1] - 0xDC00u);
            put8(dst, cap, &j, 0xF0 | (cp >> 18));
            put8(dst, cap, &j, 0x80 | ((cp >> 12) & 0x3F));
            put8(dst, cap, &j, 0x80 | ((cp >> 6) & 0x3F));
            put8(dst, cap, &j, 0x80 | (cp & 0x3F));
            i += 2;
            continue;
        }
        if (c >= 0xD800 && c <= 0xDFFF) {   /* yolg'iz surrogat */
            if (flags & ENGINE_UTF8_STRICT) {
                *need = 0;
                if (err_pos) *err_pos = i;
                return ENGINE_EUTF;
            }
            if (first_bad == ENGINE_TEXT_ERR) first_bad = i;
            c = 0xFFFD;
        }
        if (c < 0x80) put8(dst, cap, &j, c);
        else if (c < 0x800) { put8(dst, cap, &j, 0xC0 | (c >> 6)); put8(dst, cap, &j, 0x80 | (c & 0x3F)); }
        else {
            put8(dst, cap, &j, 0xE0 | (c >> 12));
            put8(dst, cap, &j, 0x80 | ((c >> 6) & 0x3F));
            put8(dst, cap, &j, 0x80 | (c & 0x3F));
        }
        i++;
    }
    *need = j;
    if (err_pos) *err_pos = first_bad;
    return dst && cap < j ? ENGINE_ESPACE : ENGINE_OK;
}

/* Foydalanuvchi matni bo'lgan buferni free'dan oldin nolga to'ldirish: volatile — optimizator olib tashlamaydi */
static void wipe16(volatile u16char *p, size_t n)
{
    while (n--) *p++ = 0;
}

int engine_text8(const char *src, size_t n, char *dst, size_t cap, unsigned flags, size_t *need, size_t *err_pos)
{
    if ((flags & ~(ENGINE_TUTUQ | ENGINE_UTF8_STRICT)) || !need || (!src && n) || (!dst && cap) || n > ENGINE_TEXT_NMAX)
        return ENGINE_EARG;
    size_t m, k, w, na = n ? ENGINE_U16_FROM8_MAX(n) : 1, nb;
    u16char *a = malloc(na * sizeof *a);
    if (!a) { *need = 0; return ENGINE_ENOMEM; }
    int rc = engine_utf8_to16(src, n, a, ENGINE_U16_FROM8_MAX(n), flags & ENGINE_UTF8_STRICT, &m, err_pos);
    if (rc != ENGINE_OK) { wipe16(a, na); free(a); *need = 0; return rc; }   /* ESPACE bo'lmaydi: m ≤ n */
    if (m > SIZE_MAX / 4) { wipe16(a, na); free(a); *need = 0; return ENGINE_ENOMEM; }
    nb = m ? ENGINE_TEXT16_MAX(m) : 1;
    u16char *b = malloc(nb * sizeof *b);
    if (!b) { wipe16(a, na); free(a); *need = 0; return ENGINE_ENOMEM; }
    k = engine_text16(a, m, b, ENGINE_TEXT16_MAX(m), flags & ENGINE_TUTUQ);
    wipe16(a, na);
    free(a);
    /* text16 chiqishida yolg'iz surrogat yo'q (kirish to'g'ri UTF-8 dan) — encode xatosiz */
    rc = engine_utf16_to8(b, k, dst, cap, 0, &w, NULL);
    wipe16(b, nb);
    free(b);
    *need = w;
    return rc;
}
