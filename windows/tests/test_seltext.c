/*
 * Belgilangan matnni o'girish — sof qism (src/seltext.c, W-018) testlari. Linux gcc, Docker.
 *   ./build/test_seltext ../shared/vectors/convert.tsv
 * Guruhlar: qattiq/yumshoq belgi · sel_plan asosiy · xossa (convert.tsv text/cyr + 10 000 tasodifiy, urug' qotirilgan) ·
 * sel_cp_offset · sel_keys · sel_wipe · tugma satri · sel_decide · xabarlar · plan→xabar · bekor qilish (tugma takrori).
 */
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

/* UTF-8 literal → UTF-16 (o'z kodekimiz) */
static size_t U(const char *s, u16char *out, size_t cap)
{
    size_t need = 0;
    if (engine_utf8_to16(s, strlen(s), out, cap, ENGINE_UTF8_STRICT, &need, NULL) != ENGINE_OK) { printf("U: xato\n"); exit(1); }
    return need;
}

/* ---------- Reja invariantlari (mezon 2) ---------- */
static long st_eshape;                 /* kutilmagan ESHAPE (hamma run'lar bo'sh bo'lmagan natijali) */
static long st_eshape_empty;           /* kutilgan: butun run bo'sh natijaga aylandi (yolg'iz "ь") */

/* Butun run (qattiq belgilar orasidagi qism) bo'sh natijaga aylanadimi — ESHAPE ning yagona ruxsat etilgan sababi */
static int has_empty_run(const u16char *s, size_t n)
{
    static u16char out[2 * SEL_READ_MAX];
    size_t i = 0;
    while (i <= n) {
        size_t e = i;
        while (e < n && !sel_is_hard(s[e])) e++;
        if (e > i) {
            size_t m = engine_text16(s + i, e - i, out, sizeof out / sizeof out[0], 0);
            if (m == 0) return 1;
        }
        i = e + 1;
    }
    return 0;
}

/* sel_plan natijasi: kod, tartib, qattiq belgisiz bo'laklar, qisqartirish qoidasi, oxiridan qo'llash = dst. 1 — hammasi to'g'ri */
static int plan_valid(const u16char *src, size_t n, int *rc_out)
{
    static u16char want[2 * SEL_READ_MAX], buf[2 * SEL_READ_MAX + 16];
    static SelKey keys[2 * SEL_WRITE_MAX];
    SelPlan p;
    int rc = sel_plan(src, n, &p);
    if (rc_out) *rc_out = rc;
    size_t m = engine_text16(src, n, want, 2 * SEL_READ_MAX, 0);
    if (rc == SEL_NOCHANGE) return p.dst == NULL && p.nseg == 0 && m == n && memcmp(src, want, n * sizeof(u16char)) == 0;
    if (rc == SEL_ESHAPE) {
        if (has_empty_run(src, n)) { st_eshape_empty++; return p.dst == NULL; }
        st_eshape++;
        return 0;
    }
    if (rc != SEL_OK) return 0;
    int ok = p.dst_len == m && memcmp(p.dst, want, m * sizeof(u16char)) == 0 && p.nseg >= 1 && p.nseg <= SEL_SEG_MAX
             && p.typed <= SEL_WRITE_MAX;
    size_t typed = 0, prev_end = 0, prev_dend = 0;
    for (size_t k = 0; ok && k < p.nseg; k++) {
        SelSeg s = p.seg[k];
        typed += s.dst_len;
        if (s.src_off < prev_end || s.dst_off < prev_dend || s.src_off + s.src_len > n || s.dst_off + s.dst_len > m
            || s.src_len == 0 || s.dst_len == 0) { ok = 0; break; }
        prev_end = s.src_off + s.src_len; prev_dend = s.dst_off + s.dst_len;
        for (size_t i = 0; i < s.src_len; i++) if (sel_is_hard(src[s.src_off + i])) ok = 0;
        for (size_t i = 0; i < s.dst_len; i++) if (sel_is_hard(p.dst[s.dst_off + i])) ok = 0;   /* surrogat ham qattiq */
        if (sel_keys(p.dst + s.dst_off, s.dst_len, keys, 2 * SEL_WRITE_MAX) != 2 * s.dst_len) ok = 0;
        /* chegarada bir xil harf bo'lmagan birlik qolmagan (ikkala tomonda > 1 bo'lsa) */
        if (s.src_len > 1 && s.dst_len > 1) {
            u16char a0 = src[s.src_off], b0 = p.dst[s.dst_off];
            u16char a1 = src[s.src_off + s.src_len - 1], b1 = p.dst[s.dst_off + s.dst_len - 1];
            if (a0 == b0 && !(engine_uni_props(a0) & 1)) ok = 0;
            if (a1 == b1 && !(engine_uni_props(a1) & 1)) ok = 0;
        }
        /* segment o'zgarishsiz emas */
        if (s.src_len == s.dst_len && memcmp(src + s.src_off, p.dst + s.dst_off, s.src_len * sizeof(u16char)) == 0) ok = 0;
    }
    if (ok && typed != p.typed) ok = 0;
    /* Oxiridan boshiga qo'llash: src → dst */
    if (ok) {
        size_t len = n;
        memcpy(buf, src, n * sizeof(u16char));
        for (size_t k = p.nseg; k-- > 0;) {
            SelSeg s = p.seg[k];
            memmove(buf + s.src_off + s.dst_len, buf + s.src_off + s.src_len, (len - s.src_off - s.src_len) * sizeof(u16char));
            memcpy(buf + s.src_off, p.dst + s.dst_off, s.dst_len * sizeof(u16char));
            len = len - s.src_len + s.dst_len;
        }
        ok = len == m && memcmp(buf, want, m * sizeof(u16char)) == 0;
    }
    sel_plan_free(&p);
    if (p.dst || p.seg || p.nseg) ok = 0;
    return ok;
}

/* Bitta segmentli kutilgan natija: src ichida [off, off+len) → want (UTF-8) */
static void check_one(const char *in8, int want_rc, size_t want_nseg, size_t off, size_t len, const char *rep8, const char *what)
{
    static u16char s[512], r[512];
    size_t n = U(in8, s, 512);
    int rc;
    int valid = plan_valid(s, n, &rc);
    SelPlan p;
    sel_plan(s, n, &p);
    int ok = valid && rc == want_rc && p.nseg == want_nseg;
    if (ok && rep8 && p.nseg >= 1) {
        size_t rl = U(rep8, r, 512);
        ok = p.seg[0].src_off == off && p.seg[0].src_len == len && p.seg[0].dst_len == rl
             && memcmp(p.dst + p.seg[0].dst_off, r, rl * sizeof(u16char)) == 0;
    }
    sel_plan_free(&p);
    check(ok, what);
}

/* ---------- convert.tsv (faqat o'qiladi) ---------- */
static int hexv(u16char h)
{
    if (h >= '0' && h <= '9') return h - '0';
    if (h >= 'A' && h <= 'F') return h - 'A' + 10;
    return -1;
}
/* \\ \t \n \r \uXXXX \UXXXXXXXX → UTF-16; xato → (size_t)-1 */
static size_t unescape16(const u16char *in, size_t n, u16char *out, size_t cap)
{
    size_t k = 0;
    for (size_t i = 0; i < n; i++) {
        if (k + 2 > cap) return (size_t)-1;
        if (in[i] != '\\') { out[k++] = in[i]; continue; }
        if (++i >= n) return (size_t)-1;
        u16char e = in[i];
        if (e == '\\') out[k++] = '\\';
        else if (e == 't') out[k++] = '\t';
        else if (e == 'n') out[k++] = '\n';
        else if (e == 'r') out[k++] = '\r';
        else if (e == 'u' || e == 'U') {
            int l = e == 'u' ? 4 : 8;
            unsigned long v = 0;
            if (i + (size_t)l >= n) return (size_t)-1;
            for (int d = 1; d <= l; d++) { int h = hexv(in[i + (size_t)d]); if (h < 0) return (size_t)-1; v = v * 16 + (unsigned long)h; }
            i += (size_t)l;
            if (v >= 0x10000) { v -= 0x10000; out[k++] = (u16char)(0xD800 + (v >> 10)); out[k++] = (u16char)(0xDC00 + (v & 0x3FF)); }
            else out[k++] = (u16char)v;
        } else return (size_t)-1;
    }
    return k;
}

static void tsv_property(const char *path)
{
    FILE *f = fopen(path, "rb");
    check(f != NULL, "convert.tsv ochildi");
    if (!f) return;
    static char line[8192];
    static u16char raw[8192], in[8192];
    long rows = 0, bad = 0, ntext = 0, ncyr = 0, nok = 0;
    while (fgets(line, sizeof line, f)) {
        size_t L = strlen(line);
        if (L && line[L - 1] == '\n') line[--L] = 0;
        int text = strncmp(line, "text\t", 5) == 0, cyr = strncmp(line, "cyr\t", 4) == 0;
        if (!text && !cyr) continue;
        char *fld[6]; int nf = 0;
        for (char *q = line; nf < 6; ) { fld[nf++] = q; q = strchr(q, '\t'); if (!q) break; *q++ = 0; }
        if (nf < 5) { bad++; continue; }
        size_t need = 0;
        if (engine_utf8_to16(fld[3], strlen(fld[3]), raw, 8192, ENGINE_UTF8_STRICT, &need, NULL) != ENGINE_OK) { bad++; continue; }
        size_t n = unescape16(raw, need, in, 8192);
        if (n == (size_t)-1) { bad++; continue; }
        rows++; if (text) ntext++; else ncyr++;
        int rc;
        if (!plan_valid(in, n, &rc)) { bad++; printf("  xossa XATO: qator in=[%s] rc=%d\n", fld[3], rc); }
        else if (rc == SEL_OK) nok++;
    }
    fclose(f);
    printf("  convert.tsv: text %ld · cyr %ld · reja OK %ld · NOCHANGE %ld · xato %ld\n", ntext, ncyr, nok, rows - nok - bad, bad);
    check(ntext >= 94 && ncyr >= 145, "convert.tsv: text ≥ 94 va cyr ≥ 145 qator o'qildi");
    check(bad == 0, "xossa: convert.tsv text/cyr — sel_plan ∈ {OK, NOCHANGE}, oxiridan qo'llash = dst, qattiq belgi yozilmaydi");
}

/* ---------- Tasodifiy satrlar (xorshift, qat'iy urug') ---------- */
static unsigned long long rs = 0x9E3779B97F4A7C15ull;
static unsigned rnd(unsigned n)
{
    rs ^= rs << 13; rs ^= rs >> 7; rs ^= rs << 17;
    return (unsigned)(rs % n);
}
static const u16char POOL[] = {
    'a', 'b', 'd', 'e', 'i', 'k', 'l', 'm', 'n', 'r', 't', 'u', 'y', 'z', 'q', 'x',
    's', 'h', 'c', 'o', 'g', 's', 'h', 'c', 'o', 'g', 'S', 'H', 'C', 'O', 'G', 'w', '.',
    0x27, 0x60, 0x2018, 0x2019, 0x02BB, 0x02BC,
    0x430, 0x435, 0x451, 0x438, 0x43E, 0x443, 0x44E, 0x44F, 0x446, 0x448, 0x447, 0x44C, 0x44A, 0x45E, 0x49B, 0x493, 0x4B3,
    0x410, 0x415, 0x401, 0x426, 0x428, 0x42F, 0x42C,
    '0', '7', ',', '(', ')', '!', '?', '-', ':', '/', '@',
    ' ', ' ', ' ', 0xA0, 0x3000, 0x2007, 0x202F,
    '\n', '\r', '\t', 0x0B, 0x85, 0x2028, 0xFFFC, 0x7F,
};
#define NPOOL (sizeof POOL / sizeof POOL[0])

static size_t gen(u16char *s, size_t max)
{
    size_t n = rnd((unsigned)max + 1), k = 0;
    while (k < n) {
        unsigned r = rnd(100);
        if (r < 3 && k + 2 <= n) { s[k++] = 0xD83D; s[k++] = (u16char)(0xDE00 + rnd(64)); }   /* emoji */
        else if (r < 4) s[k++] = rnd(2) ? 0xD800 : 0xDC00;                                    /* yolg'iz surrogat */
        else s[k++] = POOL[rnd(NPOOL)];
    }
    return k;
}

int main(int argc, char **argv)
{
    const char *tsv = argc > 1 ? argv[1] : "../shared/vectors/convert.tsv";

    /* ---------- 1. Qattiq / yumshoq ---------- */
    {
        const u16char hard[] = {'\r', '\n', '\t', 0x0B, 0x0C, 0x00, 0x1F, 0x7F, 0x85, 0x2028, 0x2029, 0xFFFC, 0xD800, 0xDBFF, 0xDC00, 0xDFFF};
        const u16char soft[] = {' ', 0xA0, 0x2007, 0x202F, 0x3000};
        const u16char none[] = {'a', 'Z', 0x15F, 0xE7, 0xF6, 0x11F, 0x430, 0x2BC, '\'', ',', '7', 0x20AC};
        for (size_t i = 0; i < sizeof hard / sizeof hard[0]; i++) {
            char w[64]; snprintf(w, sizeof w, "qattiq U+%04X", hard[i]);
            check(sel_is_hard(hard[i]) && !sel_is_soft(hard[i]), w);
        }
        for (size_t i = 0; i < sizeof soft / sizeof soft[0]; i++) {
            char w[64]; snprintf(w, sizeof w, "yumshoq U+%04X", soft[i]);
            check(sel_is_soft(soft[i]) && !sel_is_hard(soft[i]), w);
        }
        int ok = 1;
        for (size_t i = 0; i < sizeof none / sizeof none[0]; i++) if (sel_is_hard(none[i]) || sel_is_soft(none[i])) ok = 0;
        check(ok, "harflar va tinish belgilari — qattiq ham, yumshoq ham emas");
        long overlap = 0;
        for (unsigned c = 0; c < 0x10000; c++) if (sel_is_hard((u16char)c) && sel_is_soft((u16char)c)) overlap++;
        check(overlap == 0, "65 536 birlik: qattiq ∩ yumshoq = ∅");
    }

    /* ---------- 2. sel_plan asosiy ---------- */
    check_one("şahar", SEL_NOCHANGE, 0, 0, 0, NULL, "NOCHANGE: şahar");
    check_one("", SEL_NOCHANGE, 0, 0, 0, NULL, "NOCHANGE: bo'sh satr");
    check_one("12345 67", SEL_NOCHANGE, 0, 0, 0, NULL, "NOCHANGE: faqat raqam");
    check_one("shahar", SEL_OK, 1, 0, 6, "şahar", "1 so'z: shahar → şahar");
    check_one("shahar ko'k uy", SEL_OK, 1, 0, 11, "şahar kök", "boshida: [shahar ko'k] (birinchi..oxirgi o'zgargan token)");
    check_one("uy shahar bor", SEL_OK, 1, 3, 6, "şahar", "o'rtada: faqat shahar");
    check_one("katta shahar", SEL_OK, 1, 6, 6, "şahar", "oxirida: faqat shahar");
    check_one("цирк", SEL_OK, 1, 0, 4, "sirk", "ц → s");
    check_one("абзац", SEL_OK, 1, 0, 5, "abzats", "ц → ts: uzunlik o'sadi");
    check_one("Тошкент", SEL_OK, 1, 0, 7, "Toşkent", "kirill: Тошкент → Toşkent");
    check_one("shahar\nşahar\nчой", SEL_OK, 2, 0, 6, "şahar", "3 qator, o'rtasi o'zgarmagan → 2 segment");
    check_one("shahar\r\nchoy", SEL_OK, 2, 0, 6, "şahar", "CRLF: 2 segment, CR/LF yozilmaydi");
    check_one("shahar\tchoy", SEL_OK, 2, 0, 6, "şahar", "TAB ichida: 2 segment");
    check_one("shahar\xEF\xBF\xBC" "choy", SEL_OK, 2, 0, 6, "şahar", "U+FFFC: 2 segment");
    check_one("Салом😀дунё", SEL_OK, 2, 0, 5, "Salom", "emoji yonidagi so'z: 2 segment, surrogat yozilmaydi");
    check_one("(shahar),", SEL_OK, 1, 1, 6, "şahar", "tinish chegarasi: segment faqat shahar");
    check_one("«o'zbek»", SEL_OK, 1, 1, 6, "özbek", "tirnoq ichida: faqat so'z");
    check_one("http://shahar.uz", SEL_NOCHANGE, 0, 0, 0, NULL, "URL tegilmaydi");
    check_one("shahar@mail.uz", SEL_NOCHANGE, 0, 0, 0, NULL, "email tegilmaydi");
    check_one("a ь b", SEL_OK, 1, 0, 0, NULL, "token yo'qoladi (ь) → run butun segment (xavfsiz)");
    {
        static u16char s[8];
        size_t n = U("ь", s, 8);
        SelPlan p; int rc = sel_plan(s, n, &p);
        check(rc == SEL_ESHAPE && p.dst == NULL && p.seg == NULL, "faqat ь: butun run bo'sh → ESHAPE, hech narsa yozilmaydi");
        n = U("shahar\nь", s, 8);
        rc = sel_plan(s, n, &p);
        check(rc == SEL_ESHAPE && p.nseg == 0, "shahar\\nь: ikkinchi run bo'sh → ESHAPE (qisman yozilmaydi)");
    }
    {
        static u16char big[SEL_READ_MAX + 1];
        for (size_t i = 0; i < SEL_READ_MAX + 1; i++) big[i] = 'a';
        big[SEL_READ_MAX - 3] = ' '; big[SEL_READ_MAX - 2] = 's'; big[SEL_READ_MAX - 1] = 'h';   /* oxirgi so'z "sh" */
        SelPlan p;
        int rc = sel_plan(big, SEL_READ_MAX, &p);
        check(rc == SEL_OK && p.nseg == 1, "n = SEL_READ_MAX → OK");
        sel_plan_free(&p);
        rc = sel_plan(big, SEL_READ_MAX + 1, &p);
        check(rc == SEL_ETOOLONG && p.dst == NULL, "n = SEL_READ_MAX + 1 → ETOOLONG");
    }
    {
        static u16char s[4096];
        size_t n = 0;
        for (int i = 0; i < 257; i++) { s[n++] = 's'; s[n++] = 'h'; s[n++] = '\n'; }
        SelPlan p;
        int rc = sel_plan(s, n, &p);
        check(rc == SEL_ETOOMANY && p.seg == NULL, "257 o'zgargan qator → ETOOMANY");
        rc = sel_plan(s, n - 3, &p);
        check(rc == SEL_OK && p.nseg == 256, "256 o'zgargan qator → OK, 256 segment");
        sel_plan_free(&p);
    }
    {
        static u16char s[16384];
        size_t n = 0;
        for (int i = 0; i < 1400; i++) { const char *w = "shahar "; for (int k = 0; w[k]; k++) s[n++] = (u16char)w[k]; }
        SelPlan p;
        int rc = sel_plan(s, n, &p);
        check(rc == SEL_ETOOMANY, "typed > SEL_WRITE_MAX → ETOOMANY");
    }
    {
        SelPlan p;
        check(sel_plan(NULL, 3, &p) == SEL_EARG, "src = NULL, n > 0 → EARG");
        check(sel_plan(NULL, 0, &p) == SEL_NOCHANGE, "src = NULL, n = 0 → NOCHANGE");
        u16char x[1] = {'a'};
        check(sel_plan(x, 1, NULL) == SEL_EARG, "p = NULL → EARG");
        SelPlan z; memset(&z, 0, sizeof z);
        sel_plan_free(&z); sel_plan_free(NULL);
        check(z.dst == NULL, "sel_plan_free: bo'sh reja va NULL — xavfsiz");
    }

    /* ---------- 3. Xossa (mezon 2) ---------- */
    tsv_property(tsv);
    {
        static u16char s[96];
        long bad = 0, ok = 0, noch = 0, segs = 0;
        for (int it = 0; it < 10000; it++) {
            size_t n = gen(s, 80);
            int rc;
            if (!plan_valid(s, n, &rc)) {
                if (rc != SEL_ESHAPE || !has_empty_run(s, n)) {
                    if (bad < 5) { printf("  tasodifiy XATO it=%d rc=%d n=%zu:", it, rc, n); for (size_t i = 0; i < n; i++) printf(" %04X", s[i]); printf("\n"); }
                    bad++;
                }
            } else if (rc == SEL_OK) {
                ok++;
                SelPlan p; sel_plan(s, n, &p); segs += (long)p.nseg; sel_plan_free(&p);
            } else if (rc == SEL_NOCHANGE) noch++;
        }
        printf("  tasodifiy 10 000: OK %ld (segment %ld) · NOCHANGE %ld · bo'sh run (ESHAPE, kutilgan) %ld · kutilmagan ESHAPE %ld · xato %ld\n",
               ok, segs, noch, st_eshape_empty, st_eshape, bad);
        check(bad == 0, "xossa: 10 000 tasodifiy — reja to'g'ri, oxiridan qo'llash = dst, qattiq/surrogat yozilmaydi");
        check(st_eshape == 0, "xossa: kutilmagan ESHAPE soni = 0 (faqat butun run bo'sh natijada)");
        check(ok > 5000, "xossa: tasodifiy satrlarning ko'pchiligi o'zgaradi (generator ishlaydi)");
    }

    /* ---------- 4. sel_cp_offset ---------- */
    {
        static u16char s[32];
        size_t n = U("abc", s, 32);
        check(sel_cp_offset(s, n) == 3 && sel_cp_offset(s, 0) == 0, "cp: surrogatsiz = ofset");
        n = U("😀ab", s, 32);
        check(sel_cp_offset(s, 3) == 2 && sel_cp_offset(s, 2) == 1, "cp: 1 juft oldida");
        n = U("😀😀😀x", s, 32);
        check(sel_cp_offset(s, 6) == 3 && sel_cp_offset(s, 7) == 4, "cp: 3 juft oldida");
        u16char lone[3] = {0xD800, 'a', 0xDC00};
        check(sel_cp_offset(lone, 3) == 3, "cp: yolg'iz surrogat = 1");
        check(sel_cp_offset(s, 1) == 1, "cp: juft o'rtasidan kesilgan — yuqori yarmi 1");
        check(sel_cp_offset(NULL, 5) == 0, "cp: NULL → 0");
    }

    /* ---------- 5. sel_keys ---------- */
    {
        static u16char s[16];
        SelKey k[32];
        size_t n = U("şa", s, 16);
        size_t e = sel_keys(s, n, k, 32);
        check(e == 4 && k[0].unit == 0x15F && !k[0].up && k[1].unit == 0x15F && k[1].up && k[2].unit == 'a' && !k[2].up && k[3].up,
              "keys: 2·len hodisa, down → up tartibi");
        n = U("a\nb", s, 16);
        check(sel_keys(s, n, k, 32) == 0, "keys: LF (qattiq) → 0");
        n = U("a😀", s, 16);
        check(sel_keys(s, n, k, 32) == 0, "keys: surrogat → 0");
        n = U("abc", s, 16);
        check(sel_keys(s, n, k, 5) == 0 && sel_keys(s, n, k, 6) == 6, "keys: cap yetmasa → 0, aynan yetsa — to'liq");
        check(sel_keys(s, 0, k, 32) == 0 && sel_keys(NULL, 2, k, 32) == 0, "keys: len = 0 yoki NULL → 0");
    }

    /* ---------- 6. sel_wipe ---------- */
    {
        unsigned char b1[1] = {0xAA};
        sel_wipe(b1, 0);
        check(b1[0] == 0xAA, "wipe: 0 bayt — tegilmaydi");
        sel_wipe(b1, 1);
        check(b1[0] == 0, "wipe: 1 bayt");
        static unsigned char big[100000];
        memset(big, 0x5A, sizeof big);
        sel_wipe(big, sizeof big);
        int z = 1;
        for (size_t i = 0; i < sizeof big; i++) if (big[i]) z = 0;
        check(z, "wipe: 100 000 bayt nolga to'ladi");
        sel_wipe(NULL, 10);
        check(1, "wipe: NULL — xavfsiz");
    }

    /* ---------- 7. Tugma satri (mezon 10) ---------- */
    {
        static const struct { const char *in; int rc; const char *canon; } HK[] = {
            {"Ctrl+Shift+Y", SEL_HK_OK, "Ctrl+Shift+Y"},
            {" ctrl + shift + y ", SEL_HK_OK, "Ctrl+Shift+Y"},
            {"CONTROL+SHIFT+Y", SEL_HK_OK, "Ctrl+Shift+Y"},
            {"Shift+Ctrl+Y", SEL_HK_OK, "Ctrl+Shift+Y"},
            {"Alt+Shift+F9", SEL_HK_OK, "Alt+Shift+F9"},
            {"Ctrl+Alt+Shift+Y", SEL_HK_OK, "Ctrl+Alt+Shift+Y"},
            {"Ctrl+Shift+7", SEL_HK_OK, "Ctrl+Shift+7"},
            {"Ctrl+Shift+F24", SEL_HK_OK, "Ctrl+Shift+F24"},
            {"Ctrl+Shift+f1", SEL_HK_OK, "Ctrl+Shift+F1"},
            {"\tCtrl+Shift+Y\t", SEL_HK_OK, "Ctrl+Shift+Y"},
            {"0", SEL_HK_OFF, NULL}, {"off", SEL_HK_OFF, NULL}, {"OFF", SEL_HK_OFF, NULL}, {"öçiq", SEL_HK_OFF, NULL},
            {"ÖÇIQ", SEL_HK_OFF, NULL}, {"", SEL_HK_OFF, NULL}, {"   ", SEL_HK_OFF, NULL},
            {"Win+Y", SEL_HK_BAD, NULL}, {"Ctrl+Shift+F12", SEL_HK_BAD, NULL}, {"Ctrl+Y", SEL_HK_BAD, NULL},
            {"Shift+Y", SEL_HK_BAD, NULL}, {"Alt+Y", SEL_HK_BAD, NULL}, {"Ctrl+Alt+Y", SEL_HK_BAD, NULL}, {"Y", SEL_HK_BAD, NULL},
            {"Ctrl+Shift", SEL_HK_BAD, NULL}, {"Ctrl+Ctrl+Y", SEL_HK_BAD, NULL}, {"Ctrl+Shift+YY", SEL_HK_BAD, NULL},
            {"Ctrl+Shift+Ş", SEL_HK_BAD, NULL}, {"Ctrl++Y", SEL_HK_BAD, NULL}, {"Ctrl+Shift+F25", SEL_HK_BAD, NULL},
            {"Ctrl+Shift+F0", SEL_HK_BAD, NULL}, {"Ctrl+Shift+F01", SEL_HK_BAD, NULL}, {"Ctrl+Shift+", SEL_HK_BAD, NULL},
            {"Ctrl+Win+Shift+Y", SEL_HK_BAD, NULL}, {"Ctrl Shift Y", SEL_HK_BAD, NULL},
        };
        for (size_t i = 0; i < sizeof HK / sizeof HK[0]; i++) {
            static u16char s[128];
            size_t n = U(HK[i].in, s, 128);
            SelHotkey hk = {77, 77};
            int rc = sel_hotkey_parse(s, n, &hk);
            int ok = rc == HK[i].rc;
            if (ok && rc == SEL_HK_OK) {
                char f[32];
                size_t l = sel_hotkey_format(hk, f, sizeof f);
                ok = l == strlen(HK[i].canon) && strcmp(f, HK[i].canon) == 0;
                /* format(parse(s)) — qayta parse ham o'sha */
                SelHotkey h2;
                size_t n2 = U(f, s, 128);
                ok = ok && sel_hotkey_parse(s, n2, &h2) == SEL_HK_OK && h2.mods == hk.mods && h2.vk == hk.vk;
            }
            if (ok && rc != SEL_HK_OK) ok = hk.mods == 77 && hk.vk == 77;   /* OK bo'lmasa *out o'zgarmaydi */
            char w[96]; snprintf(w, sizeof w, "tugma [%s] → %d", HK[i].in, HK[i].rc);
            check(ok, w);
        }
        static u16char s64[80];
        for (int i = 0; i < 64; i++) s64[i] = ' ';
        s64[0] = 'C'; s64[1] = 't'; s64[2] = 'r'; s64[3] = 'l'; s64[4] = '+'; s64[5] = 'S'; s64[6] = 'h'; s64[7] = 'i'; s64[8] = 'f';
        s64[9] = 't'; s64[10] = '+'; s64[11] = 'Y';
        SelHotkey hk;
        check(sel_hotkey_parse(s64, 64, &hk) == SEL_HK_BAD && sel_hotkey_parse(s64, 63, &hk) == SEL_HK_OK,
              "tugma: 64 birlikli satr → BAD, 63 → OK");
        check(sel_hotkey_parse(NULL, 0, &hk) == SEL_HK_OFF && sel_hotkey_parse(s64, 12, NULL) == SEL_HK_BAD, "tugma: NULL holatlari");
        static u16char d[32];
        size_t dn = U(SEL_HK_DEFAULT, d, 32);
        check(sel_hotkey_parse(d, dn, &hk) == SEL_HK_OK && hk.mods == (SEL_MOD_CTRL | SEL_MOD_SHIFT) && hk.vk == 'Y',
              "SEL_HK_DEFAULT = Ctrl+Shift+Y (W-020)");
        char f[8];
        SelHotkey bad = {SEL_MOD_CTRL | SEL_MOD_SHIFT, 0x7B};
        check(sel_hotkey_format(bad, f, sizeof f) == 0 && sel_hotkey_format(hk, f, 12) == 0 && f[0] == 0,
              "format: F12 yoki joy yetmasa → 0, bo'sh satr");
    }

    /* ---------- 8. sel_decide ---------- */
    {
        SelFacts z; memset(&z, 0, sizeof z);
        SelFacts f = z; f.sel_count = 1;
        check(sel_decide(&f) == SEL_GO, "decide: hammasi nol + 1 tanlov → GO");
        int *flag[11]; SelFacts g;
        const int want[11] = {SEL_M_BLOCKED, SEL_M_BLOCKED, SEL_M_PASSWORD, SEL_M_PASSWORD, SEL_M_NOUIA, SEL_M_CHANGED,
                              SEL_M_PASSWORD, SEL_M_NOTEXT, SEL_M_PASSWORD, SEL_M_NOTEXT, SEL_GO};
        g = z; g.sel_count = 1;
        flag[0] = &g.fg_none; flag[1] = &g.fg_blocked; flag[2] = &g.win32_password; flag[3] = &g.watcher_password;
        flag[4] = &g.uia_failed; flag[5] = &g.pid_mismatch; flag[6] = &g.focus_password; flag[7] = &g.no_pattern;
        flag[8] = &g.pattern_password; flag[9] = &g.no_text_selection; flag[10] = &g.is_excel;
        for (int i = 0; i < 11; i++) {
            *flag[i] = 1;
            char w[64]; snprintf(w, sizeof w, "decide: bitta bayroq #%d", i);
            check(sel_decide(&g) == want[i], w);
            *flag[i] = 0;
        }
        f = z; f.sel_count = 0;
        check(sel_decide(&f) == SEL_M_NOSEL, "decide: tanlov yo'q → NOSEL");
        f.is_excel = 1;
        check(sel_decide(&f) == SEL_M_EXCEL, "decide: tanlov yo'q + Excel → EXCEL");
        f = z; f.sel_count = 2;
        check(sel_decide(&f) == SEL_M_MULTI, "decide: 2 tanlov → MULTI");
        f = z; f.sel_count = -1;
        check(sel_decide(&f) == SEL_M_NOSEL, "decide: manfiy tanlov → NOSEL (fail-closed)");
        check(sel_decide(NULL) == SEL_M_NOUIA, "decide: NULL → NOUIA");
        f = z; f.fg_blocked = 1; f.win32_password = 1; f.uia_failed = 1; f.sel_count = 1;
        check(sel_decide(&f) == SEL_M_BLOCKED, "decide: tartib blocked > password > nouia");
        f = z; f.focus_password = 1; f.uia_failed = 1; f.pid_mismatch = 1; f.no_pattern = 1;
        check(sel_decide(&f) == SEL_M_PASSWORD, "decide: tartib password > nouia > changed > notext");
        f = z; f.pid_mismatch = 1; f.no_pattern = 1;
        check(sel_decide(&f) == SEL_M_CHANGED, "decide: changed > notext");
        f = z; f.no_text_selection = 1; f.sel_count = 3;
        check(sel_decide(&f) == SEL_M_NOTEXT, "decide: notext > multi");
        /* 2^11 × sel_count {0,1,2}: parol bayrog'i bo'lsa — hech qachon GO emas; GO faqat to'siqsiz va 1 tanlovda */
        long badpw = 0, badgo = 0, badex = 0;
        for (int mask = 0; mask < 2048; mask++) {
            for (int sc = 0; sc <= 2; sc++) {
                g = z; g.sel_count = sc;
                for (int i = 0; i < 11; i++) *flag[i] = (mask >> i) & 1;
                int r = sel_decide(&g);
                int pw = g.win32_password || g.watcher_password || g.focus_password || g.pattern_password;
                if (pw && (r == SEL_GO || (!g.fg_none && !g.fg_blocked && r != SEL_M_PASSWORD))) badpw++;
                int clean = !(mask & 0x3FF);
                if ((r == SEL_GO) != (clean && sc == 1)) badgo++;
                if (g.is_excel && r == SEL_M_NOSEL) badex++;
                if (!g.is_excel && r == SEL_M_EXCEL) badex++;
            }
        }
        check(badpw == 0, "decide 2^11: parol bayrog'i bilan hech qachon GO emas (blocked'dan keyin — PASSWORD)");
        check(badgo == 0, "decide 2^11: GO ⇔ to'siqsiz va aynan 1 tanlov");
        check(badex == 0, "decide 2^11: is_excel faqat NOSEL/EXCEL ni almashtiradi");
    }

    /* ---------- 9. Xabarlar (mezon 9) ---------- */
    {
        const char *LONG_HK = "Ctrl+Alt+Shift+F24";       /* sel_hotkey_format'ning eng uzun natijasi */
        const char *TOKENS[] = {LONG_HK, "ConvertHotkey", "settings.ini", "Excel", "F2", "Ctrl+Z", "65535"};
        long badutf = 0, badlen = 0, badold = 0, empty = 0, ph = 0;
        for (int k = 0; k < SEL_M__COUNT; k++) {
            char out[1024], strip[1024];
            size_t l = sel_message_fill(k, LONG_HK, 65535, 65535, out, sizeof out);
            if (k > 0 && (l == 0 || !sel_message(k)[0])) empty++;
            u16char w16[1024]; size_t need = 0;
            if (engine_utf8_to16(out, l, w16, 1024, ENGINE_UTF8_STRICT, &need, NULL) != ENGINE_OK) badutf++;
            if (need > 255) badlen++;
            if (strstr(out, "{hk}") || strstr(out, "%u")) ph++;
            /* texnik tokenlarni olib tashlash → yangi alifbo: engine_text8(msg) == msg */
            strcpy(strip, out);
            for (size_t t = 0; t < sizeof TOKENS / sizeof TOKENS[0]; t++) {
                char *q;
                while ((q = strstr(strip, TOKENS[t])) != NULL) memmove(q, q + strlen(TOKENS[t]), strlen(q + strlen(TOKENS[t])) + 1);
            }
            char conv[4096]; size_t cn = 0;
            if (engine_text8(strip, strlen(strip), conv, sizeof conv, ENGINE_UTF8_STRICT, &cn, NULL) != ENGINE_OK
                || cn != strlen(strip) || memcmp(conv, strip, cn) != 0) { badold++; printf("  eski alifbo: [%s]\n", strip); }
        }
        check(empty == 0 && sel_message(SEL_GO)[0] == 0, "xabarlar: har kod uchun matn bor, SEL_GO — bo'sh");
        check(badutf == 0, "xabarlar: yaroqli UTF-8");
        check(badlen == 0, "xabarlar: UTF-16 da ≤ 255 birlik (eng uzun {hk} va %u bilan)");
        check(badold == 0, "xabarlar: texnik tokenlarsiz engine_text8(msg) == msg (eski alifbo yo'q)");
        check(ph == 0, "xabarlar: o'rinbosarlar to'liq almashtirildi");
        char out[256];
        sel_message_fill(SEL_M_PARTIAL, NULL, 2, 5, out, sizeof out);
        check(strcmp(out, "Qisman öğirildi (2 / 5 joy). Ctrl+Z bilan qaytariş mumkin.") == 0, "xabar: PARTIAL 2/5");
        sel_message_fill(SEL_M_HK_BUSY, "Ctrl+Shift+Y", 0, 0, out, sizeof out);
        check(strncmp(out, "Ctrl+Shift+Y boşqa dastur", 25) == 0, "xabar: HK_BUSY {hk}");
        check(sel_message_fill(SEL_M_NOSEL, NULL, 0, 0, out, 10) == 0 && out[0] == 0, "xabar: joy yetmasa → 0, bo'sh satr");
        check(sel_message(-1)[0] == 0 && sel_message(SEL_M__COUNT)[0] == 0, "xabar: noma'lum kod → bo'sh");
        check(strstr(sel_message(SEL_M_SHAPE), "böş qator") != NULL && sel_message(SEL_M_SHAPE) != sel_message(SEL_M_TOOMANY),
              "xabar: SHAPE — alohida, 'böş qator' (TOOMANY emas)");
    }

    /* ---------- 10. sel_plan natijasi → xabar (ESHAPE alohida) ---------- */
    {
        check(sel_plan_message(SEL_OK) == SEL_GO, "plan→xabar: OK → GO");
        check(sel_plan_message(SEL_NOCHANGE) == SEL_M_NOCHANGE, "plan→xabar: NOCHANGE");
        check(sel_plan_message(SEL_ETOOMANY) == SEL_M_TOOMANY, "plan→xabar: ETOOMANY → TOOMANY");
        check(sel_plan_message(SEL_ESHAPE) == SEL_M_SHAPE, "plan→xabar: ESHAPE → SHAPE");
        check(sel_plan_message(SEL_ETOOLONG) == SEL_M_TOOLONG && sel_plan_message(SEL_ENOMEM) == SEL_M_TOOLONG
              && sel_plan_message(SEL_EARG) == SEL_M_TOOLONG && sel_plan_message(99) == SEL_M_TOOLONG,
              "plan→xabar: ETOOLONG/ENOMEM/EARG/noma'lum → TOOLONG (fail-closed)");
        u16char s[8]; size_t n = U("ь", s, 8);
        SelPlan p;
        check(sel_plan_message(sel_plan(s, n, &p)) == SEL_M_SHAPE, "plan→xabar: yolg'iz ь → SHAPE xabari");
    }

    /* ---------- 11. Bekor qilish: tugmaning avtomatik takrori (kb_proc) ---------- */
    {
        const unsigned Y = 'Y', A = 'A', SHIFT = 0x10, CTRL = 0x11;
        int held = 1;
        check(!sel_key_cancels(Y, 1, 0, Y, &held) && held == 1, "bekor: tugma takrori (bosilgan holda) — bekor emas");
        check(!sel_key_cancels(Y, 1, 0, Y, &held) && !sel_key_cancels(Y, 1, 0, Y, &held), "bekor: ko'p takror — bekor emas");
        check(!sel_key_cancels(SHIFT, 1, 1, Y, &held) && !sel_key_cancels(CTRL, 1, 1, Y, &held), "bekor: modifikator takrori — bekor emas");
        check(sel_key_cancels(A, 1, 0, Y, &held) == 1 && held == 1, "bekor: boshqa tugma (tugma bosilgan holda ham) — bekor");
        check(!sel_key_cancels(A, 0, 0, Y, &held) && held == 1, "bekor: boshqa tugma KEYUP — bekor emas, held o'zgarmaydi");
        check(!sel_key_cancels(Y, 0, 0, Y, &held) && held == 0, "bekor: tugma KEYUP — bekor emas, held = 0");
        check(sel_key_cancels(Y, 1, 0, Y, &held) == 1, "bekor: qo'yib yuborilgandan keyin tugma yana bosildi — bekor");
        held = 0;
        check(sel_key_cancels(Y, 1, 0, Y, &held) == 1, "bekor: held = 0 bo'lsa tugma ham bekor qiladi");
        held = 1;
        check(sel_key_cancels(Y, 1, 0, 0x78, &held) == 1, "bekor: tugma F9 bo'lsa Y — bekor");
        check(sel_key_cancels(0x78, 1, 0, 0x78, &held) == 0, "bekor: F9 takrori — bekor emas");
        check(sel_key_cancels(A, 1, 0, Y, NULL) == 1 && sel_key_cancels(Y, 1, 0, Y, NULL) == 1 && sel_key_cancels(Y, 0, 0, Y, NULL) == 0,
              "bekor: hk_held = NULL — fail-closed (har KEYDOWN bekor)");
        long bad = 0;   /* to'liq jadval: vk 0..255 × down × modifier × held */
        for (unsigned vk = 0; vk < 256; vk++)
            for (int d = 0; d < 2; d++)
                for (int m = 0; m < 2; m++)
                    for (int h0 = 0; h0 < 2; h0++) {
                        int h = h0, r = sel_key_cancels(vk, d, m, Y, &h);
                        int want = d && !m && !(vk == Y && h0);
                        int wanth = (!d && vk == Y) ? 0 : h0;
                        if (r != want || h != wanth) bad++;
                    }
        check(bad == 0, "bekor: 256×2×2×2 jadval — faqat tugma takrori va modifikator bekor qilmaydi");
    }

    /* ---------- 12. Yakuniy xabar: hech narsa yuborilmagan bo'lsa PARTIAL emas ---------- */
    {
        check(sel_finish(SEL_M_PARTIAL, 0) == SEL_M_NOTWRITTEN, "yakun: PARTIAL + yuborilmagan → NOTWRITTEN");
        check(sel_finish(SEL_M_PARTIAL, 1) == SEL_M_PARTIAL, "yakun: PARTIAL + yuborish boshlangan → PARTIAL (Ctrl+Z kerak)");
        long bad = 0;
        for (int k = 0; k < SEL_M__COUNT; k++)
            if (k != SEL_M_PARTIAL && (sel_finish(k, 0) != k || sel_finish(k, 1) != k)) bad++;
        check(bad == 0, "yakun: boshqa kodlar o'zgarmaydi (GO ham)");
        check(strcmp(sel_message(SEL_M_NOTWRITTEN), "Öğirib bölmadi — matn özgartirilmadi.") == 0
              && strstr(sel_message(SEL_M_NOTWRITTEN), "Ctrl+Z") == NULL, "xabar: NOTWRITTEN — Ctrl+Z so'ralmaydi");
    }

    /* ---------- 13. Tasdiq: qo'shtirnoq almashuvi va Word ro'yxat raqami (sof funksiyalar, 2026-10-29) ---------- */
    {
        check(sel_typed_eq('\'', '\'') && sel_typed_eq(0x2019, '\'') && sel_typed_eq(0x2018, '\''),
              "typed: ' → ' ’ ‘ qabul");
        check(sel_typed_eq(0x201D, '"') && sel_typed_eq(0x201C, '"') && sel_typed_eq('"', '"'), "typed: \" → \" ” “ qabul");
        check(!sel_typed_eq(0x00AB, '"') && !sel_typed_eq(0x00BB, '"') && !sel_typed_eq(0x2019, '"') && !sel_typed_eq(0x201D, '\''),
              "typed: « » rad, ’ ↔ \" va ” ↔ ' aralashmaydi");
        check(!sel_typed_eq(0x02BC, '\'') && !sel_typed_eq('`', '\'') && !sel_typed_eq('T', 't') && sel_typed_eq(0x15F, 0x15F),
              "typed: ʼ ` va registr farqi rad; oddiy harf — aynan teng");
        long bad = 0;
        for (unsigned g = 0; g < 0x10000; g++)
            for (unsigned w = 0; w < 0x80; w++) {
                int want = g == w || (w == '\'' && (g == 0x2019 || g == 0x2018)) || (w == '"' && (g == 0x201D || g == 0x201C));
                if (sel_typed_eq((u16char)g, (u16char)w) != want) bad++;
            }
        check(bad == 0, "typed: 65 536 × 128 jadval — faqat 4 ta almashuv qabul");

        u16char t[40];
        size_t n = U("1. \t" "abcdefghijklmnopq" "Toshkent", t, 40);   /* 3 + TAB + 17 harf + so'z */
        check(n == 29 && sel_label_ok(t, 0, 0) && sel_label_ok(NULL, 5, 0), "label: q = 0 — doim to'g'ri (NULL ham)");
        check(sel_label_ok(t, 3, 3) && sel_label_ok(t, 4, 4), "label: \"1. \" va TAB bilan — qabul");
        check(sel_label_ok(t, 16, 16) && !sel_label_ok(t, 17, 17), "label: 16 — qabul, 17 — rad (SEL_LABEL_MAX)");
        check(!sel_label_ok(t, 2, 3) && !sel_label_ok(NULL, 3, 3), "label: q > off va NULL matn — rad");
        u16char lf[8]; size_t m = U("a\nb. ", lf, 8);
        check(m == 5 && !sel_label_ok(lf, 5, 5) && sel_label_ok(lf, 5, 3), "label: LF (qator ajratuvchi) — rad, undan keyingi qism — qabul");
        u16char cr[4] = {'1', 0x0D, '.', ' '}, ls[3] = {'1', 0x2028, ' '};
        check(!sel_label_ok(cr, 4, 4) && !sel_label_ok(ls, 3, 3), "label: CR va U+2028 — rad");
        check(SEL_LABEL_MAX == 16u, "label: chegara 16");
    }

    printf("test_seltext: %d/%d o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
