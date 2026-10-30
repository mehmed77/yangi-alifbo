/*
 * M1: src/inflate.c — qo'lda yasalgan bit oqimlari (zlib'siz). Linux gcc, Docker.  ./build/test_inflate
 * Guruhlar: stored · fixed · dynamic (to'liq/ortiqcha/to'liq emas/bitta kod) · rad kodlari · chegaralar · kesish · CRC-32.
 */
#include "doc_testlib.h"
#include "../src/inflate.h"

static uint8_t outb[70000];

static int run(const uint8_t *in, size_t n, size_t cap, size_t *got)
{
    size_t used = 0, g = 0;
    int rc = inf_raw(in, n, outb, cap, &g, &used);
    if (got) *got = g;
    return rc;
}

static void expect(Bw *w, size_t cap, int want_rc, const char *want, const char *what)
{
    bw_flush(w);
    size_t got = 0;
    int rc = run(w->b, w->n, cap, &got);
    int ok = rc == want_rc;
    if (ok && want_rc == INF_OK && want) ok = got == strlen(want) && memcmp(outb, want, got) == 0;
    if (!ok) printf("  %s: rc %d (kutilgan %d), %zu bayt\n", what, rc, want_rc, got);
    check(ok, what);
    free(w->b);
}

static void stored_block(Bw *w, int last, const char *s, int bad_nlen)
{
    size_t n = strlen(s);
    bw_bits(w, (uint32_t)last, 1); bw_bits(w, 0, 2);
    bw_align(w);
    bw_byte(w, (uint8_t)n); bw_byte(w, (uint8_t)(n >> 8));
    unsigned nl = (~(unsigned)n & 0xFFFFu) ^ (bad_nlen ? 1u : 0u);
    bw_byte(w, (uint8_t)nl); bw_byte(w, (uint8_t)(nl >> 8));
    for (size_t i = 0; i < n; i++) bw_byte(w, (uint8_t)s[i]);
}

/* Dinamik blok uchun standart kod-uzunlik kodi: 0..15 — 4 bit, 16..18 — yo'q (to'liq) */
static int CL[19] = { 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 0, 0, 0 };

/* lit: belgilar 'a'..'d' va 256, 257 (uzunlik 3); dist: berilgan */
typedef struct { int lens[320]; int nlen, ndist; uint32_t lc[288], dc[32]; } Dyn;

static void dyn_init(Dyn *d, int nlen, int ndist)
{
    memset(d, 0, sizeof *d);
    d->nlen = nlen; d->ndist = ndist;
}
static void dyn_codes(Dyn *d) { canon(d->lens, d->nlen, d->lc); canon(d->lens + d->nlen, d->ndist, d->dc); }
static void dyn_lit(Bw *w, Dyn *d, int s) { bw_code(w, d->lc[s], d->lens[s]); }
static void dyn_dist(Bw *w, Dyn *d, int s) { bw_code(w, d->dc[s], d->lens[d->nlen + s]); }

int main(void)
{
    Bw w;
    /* --- stored --- */
    bw_init(&w); stored_block(&w, 1, "", 0); expect(&w, 100, INF_OK, "", "stored: bo'sh oxirgi blok → 0 bayt");
    bw_init(&w); stored_block(&w, 1, "abc", 0); expect(&w, 100, INF_OK, "abc", "stored: abc");
    bw_init(&w); stored_block(&w, 1, "abc", 1); expect(&w, 100, INF_EDATA, NULL, "stored: LEN != ~NLEN → EDATA");
    bw_init(&w); bw_bits(&w, 1, 3); bw_align(&w); bw_byte(&w, 3); bw_byte(&w, 0); expect(&w, 100, INF_EIN, NULL, "stored: sarlavha kesilgan → EIN");
    bw_init(&w); stored_block(&w, 1, "abcdef", 0); w.n -= 2; expect(&w, 100, INF_EIN, NULL, "stored: ma'lumot kesilgan → EIN");
    bw_init(&w); stored_block(&w, 1, "abcdef", 0); expect(&w, 5, INF_EOUT, NULL, "stored: cap oshadi → EOUT");
    bw_init(&w); stored_block(&w, 0, "ab", 0); stored_block(&w, 1, "cd", 0); expect(&w, 100, INF_OK, "abcd", "stored: ikki blok");
    /* --- fixed --- */
    bw_init(&w); fx_header(&w, 1); for (const char *p = "hello"; *p; p++) fx_sym(&w, *p); fx_sym(&w, 256);
    expect(&w, 100, INF_OK, "hello", "fixed: literallar");
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'a'); fx_match(&w, 10, 1); fx_sym(&w, 256);
    expect(&w, 100, INF_OK, "aaaaaaaaaaa", "fixed: ustma-ust nusxa (dist 1, len 10)");
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'x'); fx_sym(&w, 'y'); fx_match(&w, 258, 2); fx_sym(&w, 256);
    { bw_flush(&w); size_t g; int rc = run(w.b, w.n, 1000, &g); check(rc == INF_OK && g == 260 && outb[259] == 'y', "fixed: len 258 (kod 285)"); free(w.b); }
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'x'); fx_sym(&w, 284); bw_bits(&w, 31, 5); bw_code(&w, 0, 5); fx_sym(&w, 256);
    { bw_flush(&w); size_t g; int rc = run(w.b, w.n, 1000, &g); check(rc == INF_OK && g == 259, "fixed: kod 284 + 31 = 258"); free(w.b); }
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'a'); fx_sym(&w, 286); expect(&w, 100, INF_EDATA, NULL, "fixed: uzunlik kodi 286 → EDATA");
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'a'); fx_sym(&w, 287); expect(&w, 100, INF_EDATA, NULL, "fixed: uzunlik kodi 287 → EDATA");
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'a'); fx_sym(&w, 257); bw_code(&w, 30, 5); expect(&w, 100, INF_EDATA, NULL, "fixed: masofa kodi 30 → EDATA");
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'a'); fx_sym(&w, 257); bw_code(&w, 31, 5); expect(&w, 100, INF_EDATA, NULL, "fixed: masofa kodi 31 → EDATA");
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'a'); fx_match(&w, 3, 2); fx_sym(&w, 256); expect(&w, 100, INF_EDATA, NULL, "fixed: masofa > yozilgan → EDATA");
    bw_init(&w); fx_header(&w, 1); fx_match(&w, 3, 1); fx_sym(&w, 256); expect(&w, 100, INF_EDATA, NULL, "fixed: birinchi belgi nusxa → EDATA");
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'a'); fx_sym(&w, 'b'); expect(&w, 100, INF_EIN, NULL, "fixed: EOB yo'q (oqim tugadi) → EIN");
    bw_init(&w); bw_bits(&w, 1, 1); bw_bits(&w, 3, 2); expect(&w, 100, INF_EDATA, NULL, "blok turi 3 → EDATA");
    bw_init(&w); fx_header(&w, 1); for (int i = 0; i < 6; i++) fx_sym(&w, 'z'); fx_sym(&w, 256);
    expect(&w, 5, INF_EOUT, NULL, "cap: literal oshadi → EOUT");
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'z'); fx_match(&w, 10, 1); fx_sym(&w, 256); expect(&w, 5, INF_EOUT, NULL, "cap: nusxa oshadi → EOUT");
    bw_init(&w); fx_header(&w, 1); for (int i = 0; i < 5; i++) fx_sym(&w, 'z'); fx_sym(&w, 256); expect(&w, 5, INF_OK, "zzzzz", "cap: aynan teng → OK");
    bw_init(&w); fx_header(&w, 1); fx_sym(&w, 256); expect(&w, 0, INF_OK, "", "0 baytli chiqish (faqat EOB), cap 0");
    { size_t g = 9, u = 9; check(inf_raw(NULL, 0, outb, 10, &g, &u) == INF_EIN && g == 0 && u == 0, "bo'sh kirish → EIN"); }
    /* masofa 32768: 32768 bayt stored, keyin nusxa */
    {
        Bw v; bw_init(&v);
        for (int b = 0; b < 2; b++) {
            bw_bits(&v, 0, 1); bw_bits(&v, 0, 2); bw_align(&v);
            bw_byte(&v, 0x00); bw_byte(&v, 0x40); bw_byte(&v, 0xFF); bw_byte(&v, 0xBF);
            for (int i = 0; i < 16384; i++) bw_byte(&v, (uint8_t)(i * 7 + b));
        }
        fx_header(&v, 1); fx_match(&v, 4, 32768); fx_sym(&v, 256); bw_flush(&v);
        size_t g; int rc = run(v.b, v.n, sizeof outb, &g);
        check(rc == INF_OK && g == 32772 && memcmp(outb + 32768, outb, 4) == 0, "masofa 32768 (eng uzoq) → OK");
        free(v.b);
    }
    /* inused: oxirgi blokdan keyingi baytlar iste'mol qilinmaydi */
    {
        Bw v; bw_init(&v); stored_block(&v, 1, "xy", 0); size_t len = v.n; bw_byte(&v, 0xAA); bw_byte(&v, 0xBB);
        size_t g, u; int rc = inf_raw(v.b, v.n, outb, 10, &g, &u);
        check(rc == INF_OK && u == len, "inused: oqimdan keyingi baytlar sanalmaydi");
        free(v.b);
    }
    /* har bayt o'rnida kesish: to'liq oqimdan boshqa har prefiks — EIN (yiqilish yo'q) */
    {
        Bw v; bw_init(&v); stored_block(&v, 0, "salom", 0); fx_header(&v, 0); for (int i = 0; i < 40; i++) fx_sym(&v, 'a' + i % 7);
        fx_match(&v, 20, 7); fx_sym(&v, 256); stored_block(&v, 1, "oxiri", 0); bw_flush(&v);
        int bad = 0;
        for (size_t k = 0; k < v.n; k++) { size_t g; if (run(v.b, k, sizeof outb, &g) != INF_EIN) bad++; }
        size_t g; int full = run(v.b, v.n, sizeof outb, &g);
        check(bad == 0 && full == INF_OK && g == 70, "kesish: har prefiks EIN, to'liq oqim OK");
        free(v.b);
    }
    /* --- dynamic --- */
    Dyn d;
    /* to'liq: 'a' 'b' 'c' 256 257 — uzunlik 3,3,3,3,2? (2^-2 + 4·2^-3 = 0.75 → +1 belgi 3 bit: 'd') */
    dyn_init(&d, 258, 1);
    d.lens['a'] = 3; d.lens['b'] = 3; d.lens['c'] = 3; d.lens['d'] = 3; d.lens[256] = 3; d.lens[257] = 3; d.lens['e'] = 2;
    d.lens[258] = 1;
    dyn_codes(&d);
    bw_init(&w); dyn_header(&w, 1, CL, d.lens, d.nlen, d.ndist);
    dyn_lit(&w, &d, 'a'); dyn_lit(&w, &d, 'b'); dyn_lit(&w, &d, 257); dyn_dist(&w, &d, 0); bw_bits(&w, 0, 0); dyn_lit(&w, &d, 'e'); dyn_lit(&w, &d, 256);
    expect(&w, 100, INF_OK, "abbbbe", "dynamic: to'liq kodlar, bitta 1-bitli masofa kodi");
    /* bitta kodli masofa jadvali — ishlatilmagan naqsh (bit 1) → EDATA */
    bw_init(&w); dyn_header(&w, 1, CL, d.lens, d.nlen, d.ndist);
    dyn_lit(&w, &d, 'a'); dyn_lit(&w, &d, 257); bw_bits(&w, 1, 1); expect(&w, 100, INF_EDATA, NULL, "dynamic: bitta masofa kodi, bo'sh naqsh → EDATA");
    /* ortiqcha to'la literal jadvali */
    { Dyn e = d; e.lens['f'] = 2; dyn_codes(&e); bw_init(&w); dyn_header(&w, 1, CL, e.lens, e.nlen, e.ndist); bw_bits(&w, 0, 16);
      expect(&w, 100, INF_EDATA, NULL, "dynamic: literal jadvali ortiqcha to'la → EDATA"); }
    /* to'liq bo'lmagan literal jadvali (bitta koddan ko'p) */
    { Dyn e = d; e.lens['e'] = 0; dyn_codes(&e); bw_init(&w); dyn_header(&w, 1, CL, e.lens, e.nlen, e.ndist); bw_bits(&w, 0, 16);
      expect(&w, 100, INF_EDATA, NULL, "dynamic: literal jadvali to'liq emas → EDATA"); }
    /* faqat EOB (1 bit, to'liq emas — ruxsat) */
    { Dyn e; dyn_init(&e, 257, 1); e.lens[256] = 1; e.lens[257] = 1; dyn_codes(&e); bw_init(&w); dyn_header(&w, 1, CL, e.lens, e.nlen, e.ndist);
      dyn_lit(&w, &e, 256); expect(&w, 100, INF_OK, "", "dynamic: yagona EOB kodi (1 bit) → OK"); }
    /* masofa jadvali to'liq emas: ikkita 2-bitli kod */
    { Dyn e = d; e.ndist = 2; e.lens[258] = 2; e.lens[259] = 2; dyn_codes(&e); bw_init(&w); dyn_header(&w, 1, CL, e.lens, e.nlen, e.ndist);
      bw_bits(&w, 0, 16); expect(&w, 100, INF_EDATA, NULL, "dynamic: masofa jadvali to'liq emas (2 kod) → EDATA"); }
    /* yagona masofa kodi, lekin 2 bitli — zlib "invalid distances set" (fuzz topgan nomuvofiqlik, 2026-10-30) */
    { Dyn e = d; e.lens[258] = 2; dyn_codes(&e); bw_init(&w); dyn_header(&w, 1, CL, e.lens, e.nlen, e.ndist);
      dyn_lit(&w, &e, 'a'); dyn_lit(&w, &e, 256); expect(&w, 100, INF_EDATA, NULL, "dynamic: yagona masofa kodi 2 bitli → EDATA"); }
    { Dyn e; dyn_init(&e, 257, 1); e.lens[256] = 2; e.lens[257] = 1; dyn_codes(&e); bw_init(&w); dyn_header(&w, 1, CL, e.lens, e.nlen, e.ndist);
      dyn_lit(&w, &e, 256); expect(&w, 100, INF_EDATA, NULL, "dynamic: yagona literal kodi 2 bitli → EDATA"); }
    /* masofa jadvali bo'sh — faqat literallar → OK; nusxa → EDATA */
    { Dyn e = d; e.lens[258] = 0; dyn_codes(&e);
      bw_init(&w); dyn_header(&w, 1, CL, e.lens, e.nlen, e.ndist); dyn_lit(&w, &e, 'c'); dyn_lit(&w, &e, 256);
      expect(&w, 100, INF_OK, "c", "dynamic: masofa kodlari yo'q, faqat literal → OK");
      bw_init(&w); dyn_header(&w, 1, CL, e.lens, e.nlen, e.ndist); dyn_lit(&w, &e, 'c'); dyn_lit(&w, &e, 257); bw_bits(&w, 0, 8);
      expect(&w, 100, INF_EDATA, NULL, "dynamic: masofa kodlari yo'q, nusxa → EDATA"); }
    /* kod-uzunlik kodi ortiqcha to'la / to'liq emas / bo'sh */
    { int cl[19]; memcpy(cl, CL, sizeof cl); cl[16] = 4; bw_init(&w); dyn_header(&w, 1, cl, d.lens, d.nlen, d.ndist);
      expect(&w, 100, INF_EDATA, NULL, "dynamic: kod-uzunlik kodi ortiqcha to'la → EDATA"); }
    { int cl[19]; memcpy(cl, CL, sizeof cl); cl[15] = 0; bw_init(&w); dyn_header(&w, 1, cl, d.lens, d.nlen, d.ndist);
      expect(&w, 100, INF_EDATA, NULL, "dynamic: kod-uzunlik kodi to'liq emas → EDATA"); }
    { int cl[19] = { 0 }; bw_init(&w); dyn_header(&w, 1, cl, d.lens, d.nlen, d.ndist); bw_bits(&w, 0, 400);
      expect(&w, 100, INF_EDATA, NULL, "dynamic: kod-uzunlik kodi bo'sh → EDATA"); }
    /* HLIT 287 / HDIST 31 */
    { int lens[320] = { 0 }; bw_init(&w); dyn_header(&w, 1, CL, lens, 287, 1); expect(&w, 100, INF_EDATA, NULL, "dynamic: nlen 287 > 286 → EDATA"); }
    { int lens[320] = { 0 }; bw_init(&w); dyn_header(&w, 1, CL, lens, 257, 31); expect(&w, 100, INF_EDATA, NULL, "dynamic: ndist 31 > 30 → EDATA"); }
    /* takror 16 birinchi; takror toshishi; EOB uzunligi 0 */
    {
        int cl[19] = { 0 }; uint32_t cc[19];
        for (int i = 0; i < 19; i++) cl[i] = i < 16 ? 4 : 0;
        cl[16] = 4; cl[15] = 0;   /* 16 ga 15 ning o'rni (to'liq qoladi) */
        canon(cl, 19, cc);
        static const int ORDER[19] = { 16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15 };
        bw_init(&w); bw_bits(&w, 1, 1); bw_bits(&w, 2, 2); bw_bits(&w, 0, 5); bw_bits(&w, 0, 5); bw_bits(&w, 15, 4);
        for (int i = 0; i < 19; i++) bw_bits(&w, (uint32_t)cl[ORDER[i]], 3);
        bw_code(&w, cc[16], 4); bw_bits(&w, 0, 2);
        expect(&w, 100, INF_EDATA, NULL, "dynamic: takror (16) birinchi uzunlik → EDATA");
        bw_init(&w); bw_bits(&w, 1, 1); bw_bits(&w, 2, 2); bw_bits(&w, 0, 5); bw_bits(&w, 0, 5); bw_bits(&w, 15, 4);
        for (int i = 0; i < 19; i++) bw_bits(&w, (uint32_t)cl[ORDER[i]], 3);
        for (int i = 0; i < 257; i++) bw_code(&w, cc[3], 4);
        bw_code(&w, cc[16], 4); bw_bits(&w, 3, 2);
        expect(&w, 100, INF_EDATA, NULL, "dynamic: takror nlen+ndist dan oshadi → EDATA");
    }
    { Dyn e = d; e.lens[256] = 0; e.lens['f'] = 3; dyn_codes(&e); bw_init(&w); dyn_header(&w, 1, CL, e.lens, e.nlen, e.ndist);
      bw_bits(&w, 0, 16); expect(&w, 100, INF_EDATA, NULL, "dynamic: EOB uzunligi 0 → EDATA"); }
    /* dynamic + fixed + stored ketma-ket */
    bw_init(&w); dyn_header(&w, 0, CL, d.lens, d.nlen, d.ndist); dyn_lit(&w, &d, 'c'); dyn_lit(&w, &d, 256);
    fx_header(&w, 0); fx_sym(&w, 'Z'); fx_sym(&w, 256); stored_block(&w, 1, "!", 0);
    expect(&w, 100, INF_OK, "cZ!", "dynamic + fixed + stored bloklar ketma-ket");
    /* xato bo'lsa ham outlen yozilgancha */
    { bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'a'); fx_sym(&w, 'b'); fx_sym(&w, 287); bw_flush(&w);
      size_t g = 0, u = 0; int rc = inf_raw(w.b, w.n, outb, 100, &g, &u);
      check(rc == INF_EDATA && g == 2 && memcmp(outb, "ab", 2) == 0, "xatoda outlen — yozilgan qism"); free(w.b); }
    /* --- CRC-32 --- */
    check(zc_crc32(0, (const uint8_t *)"123456789", 9) == 0xCBF43926u, "crc32(\"123456789\") = CBF43926");
    check(zc_crc32(0, NULL, 0) == 0, "crc32(bo'sh) = 0");
    check(zc_crc32(zc_crc32(0, (const uint8_t *)"1234", 4), (const uint8_t *)"56789", 5) == 0xCBF43926u, "crc32 davom ettirish");
    check(zc_crc32(0, (const uint8_t *)"The quick brown fox jumps over the lazy dog", 43) == 0x414FA339u, "crc32(quick brown fox) = 414FA339");
    printf("test_inflate: %d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
