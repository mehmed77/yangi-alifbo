/* .txt (W-026): aniqlash tartibi — [[design/bosqich-3]] §6. O'girish bo'laklar (bo'shliqsiz) bo'yicha — Lemma L1 tufayli
 * natija butun matn bilan bir xil (test M9: tf_convert == engine_text8). */
#include <stdlib.h>
#include <string.h>
#include "textfile.h"
#include "docconv.h"

/* unicode.org MAPPINGS/VENDORS/MICSFT/WINDOWS/CP1251.TXT; 0x98 — aniqlanmagan */
const uint16_t tf_cp1251[128] = {
    0x0402, 0x0403, 0x201A, 0x0453, 0x201E, 0x2026, 0x2020, 0x2021, 0x20AC, 0x2030, 0x0409, 0x2039, 0x040A, 0x040C, 0x040B, 0x040F,
    0x0452, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2013, 0x2014, 0xFFFF, 0x2122, 0x0459, 0x203A, 0x045A, 0x045C, 0x045B, 0x045F,
    0x00A0, 0x040E, 0x045E, 0x0408, 0x00A4, 0x0490, 0x00A6, 0x00A7, 0x0401, 0x00A9, 0x0404, 0x00AB, 0x00AC, 0x00AD, 0x00AE, 0x0407,
    0x00B0, 0x00B1, 0x0406, 0x0456, 0x0491, 0x00B5, 0x00B6, 0x00B7, 0x0451, 0x2116, 0x0454, 0x00BB, 0x0458, 0x0405, 0x0455, 0x0457,
    0x0410, 0x0411, 0x0412, 0x0413, 0x0414, 0x0415, 0x0416, 0x0417, 0x0418, 0x0419, 0x041A, 0x041B, 0x041C, 0x041D, 0x041E, 0x041F,
    0x0420, 0x0421, 0x0422, 0x0423, 0x0424, 0x0425, 0x0426, 0x0427, 0x0428, 0x0429, 0x042A, 0x042B, 0x042C, 0x042D, 0x042E, 0x042F,
    0x0430, 0x0431, 0x0432, 0x0433, 0x0434, 0x0435, 0x0436, 0x0437, 0x0438, 0x0439, 0x043A, 0x043B, 0x043C, 0x043D, 0x043E, 0x043F,
    0x0440, 0x0441, 0x0442, 0x0443, 0x0444, 0x0445, 0x0446, 0x0447, 0x0448, 0x0449, 0x044A, 0x044B, 0x044C, 0x044D, 0x044E, 0x044F,
};

static int is_ctl(uint8_t b) { return b <= 0x08 || b == 0x0B || (b >= 0x0E && b <= 0x1F); }

/* p[i] dan boshlangan yaroqli ko'p baytli UTF-8 ketma-ketlik uzunligi (Unicode jadval 3-7) yoki 0 */
static size_t u8_seq(const uint8_t *p, size_t n, size_t i)
{
    unsigned b = p[i], lo = 0x80, hi = 0xBF;
    size_t len;
    if (b >= 0xC2 && b <= 0xDF) len = 2;
    else if (b == 0xE0) { len = 3; lo = 0xA0; }
    else if ((b >= 0xE1 && b <= 0xEC) || b == 0xEE || b == 0xEF) len = 3;
    else if (b == 0xED) { len = 3; hi = 0x9F; }
    else if (b == 0xF0) { len = 4; lo = 0x90; }
    else if (b >= 0xF1 && b <= 0xF3) len = 4;
    else if (b == 0xF4) { len = 4; hi = 0x8F; }
    else return 0;
    for (size_t k = 1; k < len; k++) {
        if (i + k >= n || p[i + k] < lo || p[i + k] > hi) return 0;
        lo = 0x80; hi = 0xBF;
    }
    return len;
}

static unsigned u16at(const uint8_t *p, size_t i, int be) { return be ? (unsigned)p[i] << 8 | p[i + 1] : p[i] | (unsigned)p[i + 1] << 8; }

/* UTF-16 tanasi: juft uzunlik, yolg'iz surrogat yo'q; strict — U+FFFE/FFFF va TAB/LF/CR/FF dan boshqa C0 ham yo'q */
static int u16_valid(const uint8_t *p, size_t n, int be, int strict)
{
    if (n % 2) return 0;
    for (size_t i = 0; i < n; i += 2) {
        unsigned c = u16at(p, i, be);
        if (c >= 0xD800 && c <= 0xDBFF) {
            if (i + 2 >= n) return 0;
            unsigned d = u16at(p, i + 2, be);
            if (d < 0xDC00 || d > 0xDFFF) return 0;
            i += 2;
            continue;
        }
        if (c >= 0xDC00 && c <= 0xDFFF) return 0;
        if (strict && (c == 0xFFFE || c == 0xFFFF || (c < 0x20 && c != 0x09 && c != 0x0A && c != 0x0D && c != 0x0C))) return 0;
    }
    return 1;
}

/* Yaroqli UTF-8 dagi ishonchsiz belgilar: C1 boshqaruv (U+0080–009F) va IPA (U+0250–02AF) — CP1251 KATTA harf + Ў/Ё/«»
 * juftlari aynan shu oraliqlarga tushadi. Bunday belgi yo'q → ishonchli (0 — ishonchsiz) */
static int u8_plausible(const uint8_t *p, size_t n)
{
    for (size_t i = 0; i < n; i++) {
        if (p[i] < 0x80) continue;
        if (i + 1 < n && (p[i] == 0xC2 && p[i + 1] <= 0x9F)) return 0;                      /* U+0080–009F */
        if (i + 1 < n && ((p[i] == 0xC9 && p[i + 1] >= 0x90) || (p[i] == 0xCA && p[i + 1] <= 0xAF))) return 0;   /* U+0250–02AF */
        size_t l = u8_seq(p, n, i);
        if (l) i += l - 1;
    }
    return 1;
}

/* CP1251 deb o'qilganda yuqori baytlarning (0x80–0xFF) yarmidan ko'pi harf (kirill) — tasodifiy ikkilik/boshqa kodirovka emas */
static int cp1251_letters(const uint8_t *p, size_t n)
{
    size_t hi = 0, let = 0;
    for (size_t i = 0; i < n; i++) {
        if (p[i] < 0x80) continue;
        hi++;
        unsigned c = tf_cp1251[p[i] - 0x80];
        if (c != 0xFFFF && (engine_uni_props((u16char)c) & 1u)) let++;
    }
    return hi && 2 * let > hi;
}

/* BOMsiz UTF-16 birliklari matnga o'xshashi: ≥ 90% — ASCII, lotin (U+00A0–02FF), kirill (U+0400–052F), umumiy tinish
 * (U+2000–206F) yoki surrogat juft (emoji). UTF-8 + NUL baytlar (CJK ga o'xshab qoladi) shu yerda rad etiladi */
static int u16_plausible(const uint8_t *p, size_t n, int be)
{
    size_t ok = 0, tot = n / 2;
    for (size_t i = 0; i + 1 < n; i += 2) {
        unsigned c = u16at(p, i, be);
        if ((c >= 0x20 && c < 0x7F) || c == 0x09 || c == 0x0A || c == 0x0D || c == 0x0C || (c >= 0xA0 && c <= 0x2FF)
            || (c >= 0x400 && c <= 0x52F) || (c >= 0x2000 && c <= 0x206F) || (c >= 0xD800 && c <= 0xDFFF)) ok++;
    }
    return tot && ok * 10 >= tot * 9;
}

int tf_detect(const uint8_t *p, size_t n)
{
    if (!p && n) return TF_EUNKNOWN;
    if (n >= 4 && ((p[0] == 0xFF && p[1] == 0xFE && p[2] == 0 && p[3] == 0) || (p[0] == 0 && p[1] == 0 && p[2] == 0xFE && p[3] == 0xFF)))
        return TF_EUTF32;
    if (n >= 3 && p[0] == 0xEF && p[1] == 0xBB && p[2] == 0xBF) {
        size_t need = 0;
        return engine_utf8_to16((const char *)p + 3, n - 3, NULL, 0, ENGINE_UTF8_STRICT, &need, NULL) == ENGINE_OK ? TF_UTF8_BOM : TF_EMIXED;
    }
    if (n >= 2 && p[0] == 0xFF && p[1] == 0xFE) return u16_valid(p + 2, n - 2, 0, 0) ? TF_UTF16LE_BOM : TF_EUNKNOWN;
    if (n >= 2 && p[0] == 0xFE && p[1] == 0xFF) return u16_valid(p + 2, n - 2, 1, 0) ? TF_UTF16BE_BOM : TF_EUNKNOWN;
    int ctl = 0;
    for (size_t i = 0; i < n && !ctl; i++) ctl = is_ctl(p[i]);
    if (!ctl) {
        size_t need = 0, v = 0, bad = 0, has98 = 0;
        if (engine_utf8_to16((const char *)p, n, NULL, 0, ENGINE_UTF8_STRICT, &need, NULL) == ENGINE_OK) {
            /* To'liq yaroqli UTF-8. Faqat ishonchsiz belgilar (C1, IPA) bo'lsa va CP1251 sifatida harflar — CP1251
             * (yolg'iz "КЎ" = CA A1 = U+02A1 holati, W-026 qo'shimchasi 2026-10-30) */
            if (u8_plausible(p, n) || !cp1251_letters(p, n)) return TF_UTF8;
            return memchr(p, 0x98, n) ? TF_ECP1251_98 : TF_CP1251;
        }
        for (size_t i = 0; i < n;) {
            if (p[i] < 0x80) { i++; continue; }
            size_t l = u8_seq(p, n, i);
            if (l) { v++; i += l; } else { if (p[i] == 0x98) has98 = 1; bad++; i++; }
        }
        /* Yarim buzilgan UTF-8: yaroqli ko'p baytli ketma-ketliklar yaroqsiz baytlardan ko'p → rad ("krakozyabra" chiqarmaymiz).
         * CP1251 o'zbek kirill matnida yaroqsiz baytlar ustun (korpus o'lchovi — TESTING.md, measure_cp1251.c) */
        if (v * TF_MIX_K >= bad) return TF_EMIXED;
        if (has98) return TF_ECP1251_98;
        return cp1251_letters(p, n) ? TF_CP1251 : TF_EUNKNOWN;
    }
    if (n % 2) return TF_EUNKNOWN;
    size_t ze = 0, zo = 0;
    for (size_t i = 0; i < n; i++) if (p[i] == 0) { if (i % 2) zo++; else ze++; }
    if (zo == ze) return TF_EUNKNOWN;
    int be = ze > zo;
    if (!u16_valid(p, n, be, 1) || !u16_plausible(p, n, be)) return TF_EUNKNOWN;
    return be ? TF_UTF16BE : TF_UTF16LE;
}

int tf_decode(const uint8_t *p, size_t n, int enc, u16char **out, size_t *outn)
{
    if (!out || !outn || (!p && n)) return TF_EUNKNOWN;
    *out = NULL; *outn = 0;
    size_t skip = enc == TF_UTF8_BOM ? 3 : (enc == TF_UTF16LE_BOM || enc == TF_UTF16BE_BOM) ? 2 : 0;
    if (skip > n) return TF_EUNKNOWN;
    p += skip; n -= skip;
    size_t cap = n ? n : 1;
    u16char *u = malloc(cap * sizeof *u);
    if (!u) return TF_ENOMEM;
    size_t m = 0;
    if (enc == TF_UTF8 || enc == TF_UTF8_BOM) {
        if (engine_utf8_to16((const char *)p, n, u, cap, ENGINE_UTF8_STRICT, &m, NULL) != ENGINE_OK) {
            dc_wipe_free(u, cap * sizeof *u);
            return TF_EMIXED;
        }
    } else if (enc == TF_CP1251) {
        for (size_t i = 0; i < n; i++) {
            unsigned c = p[i] < 0x80 ? p[i] : tf_cp1251[p[i] - 0x80];
            if (c == 0xFFFF) { dc_wipe_free(u, cap * sizeof *u); return TF_ECP1251_98; }
            u[m++] = (u16char)c;
        }
    } else if (enc == TF_UTF16LE || enc == TF_UTF16LE_BOM || enc == TF_UTF16BE || enc == TF_UTF16BE_BOM) {
        int be = enc == TF_UTF16BE || enc == TF_UTF16BE_BOM;
        if (!u16_valid(p, n, be, 0)) { dc_wipe_free(u, cap * sizeof *u); return TF_EUNKNOWN; }
        for (size_t i = 0; i + 1 < n; i += 2) u[m++] = (u16char)u16at(p, i, be);
    } else { dc_wipe_free(u, cap * sizeof *u); return TF_EUNKNOWN; }
    *out = u; *outn = m;
    return 0;
}

int tf_convert(const uint8_t *p, size_t n, unsigned eflags, uint8_t **out, size_t *outn, int *enc, uint32_t *words_changed)
{
    if (!out || !outn || (!p && n) || (eflags & ~ENGINE_TUTUQ)) return TF_EUNKNOWN;
    *out = NULL; *outn = 0;
    if (words_changed) *words_changed = 0;
    if (n > TF_FILE_MAX) return TF_ETOOBIG;
    int e = tf_detect(p, n);
    if (enc) *enc = e;
    if (e < 0) return e;
    u16char *u;
    size_t m;
    int rc = tf_decode(p, n, e, &u, &m);
    if (rc) return rc;
    size_t vcap = ENGINE_TEXT16_MAX(m) + 1;
    u16char *v = malloc(vcap * sizeof *v);
    if (!v) { dc_wipe_free(u, (m ? m : 1) * sizeof *u); return TF_ENOMEM; }
    size_t j = 0;
    uint32_t words = 0;
    for (size_t i = 0; i < m;) {                 /* bo'shliq — aynan; bo'lak — engine_text16 (Lemma L1) */
        if (engine_uni_props(u[i]) & 8u) { v[j++] = u[i++]; continue; }
        size_t k = i;
        while (k < m && !(engine_uni_props(u[k]) & 8u)) k++;
        size_t l = engine_text16(u + i, k - i, v + j, vcap - j, eflags);
        if (l != k - i || memcmp(v + j, u + i, l * sizeof *v) != 0) words++;
        j += l;
        i = k;
    }
    dc_wipe_free(u, (m ? m : 1) * sizeof *u);
    if (words_changed) *words_changed = words;
    if (!words) { dc_wipe_free(v, vcap * sizeof *v); return 0; }
    size_t bom = e == TF_UTF8 ? 0 : 3, need = 0;
    if (engine_utf16_to8(v, j, NULL, 0, ENGINE_UTF8_STRICT, &need, NULL) != ENGINE_OK) { dc_wipe_free(v, vcap * sizeof *v); return TF_EUNKNOWN; }
    uint8_t *o = malloc(bom + need + 1);
    if (!o) { dc_wipe_free(v, vcap * sizeof *v); return TF_ENOMEM; }
    if (bom) { o[0] = 0xEF; o[1] = 0xBB; o[2] = 0xBF; }
    engine_utf16_to8(v, j, (char *)o + bom, need, ENGINE_UTF8_STRICT, &need, NULL);
    dc_wipe_free(v, vcap * sizeof *v);
    *out = o; *outn = bom + need;
    return 0;
}
