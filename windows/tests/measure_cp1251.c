/*
 * O'lchov (windows-tester, 2026-10-30; test emas, build.sh'ga kirmaydi): CP1251 o'zbek kirill matnlarining qancha qismini
 * tf_detect to'g'ri CP1251 deb taniydi, qanchasi TF_EMIXED (rad) va qanchasi UTF-8 deb noto'g'ri (jim buzilish) o'qiladi.
 * Kirish — Leipzig uzb_community_2017 sentences (UTF-8, "N\tgap"). Қ Ғ Ҳ (CP1251'da yo'q) → К Г Х (eski amaliyot).
 *   measure_cp1251 <sentences.txt> [gaplar soni]
 * Natija: gap darajasi (oddiy va KATTA harfli sarlavha), "hujjat" darajasi (20 va 200 gap, CRLF bilan).
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../src/engine.h"
#include "../src/textfile.h"

static int enc1251(uint16_t c)
{
    if (c < 0x80) return c;
    switch (c) { case 0x049A: c = 0x041A; break; case 0x049B: c = 0x043A; break; case 0x0492: c = 0x0413; break;
                 case 0x0493: c = 0x0433; break; case 0x04B2: c = 0x0425; break; case 0x04B3: c = 0x0445; break; }
    for (int i = 0; i < 128; i++) if (tf_cp1251[i] == c) return 0x80 + i;
    return -1;
}

static uint16_t up(uint16_t c)
{
    if (c >= 0x0430 && c <= 0x044F) return (uint16_t)(c - 0x20);
    if (c >= 0x0450 && c <= 0x045F) return (uint16_t)(c - 0x50);
    if (c >= 'a' && c <= 'z') return (uint16_t)(c - 32);
    if (c == 0x049B || c == 0x0493 || c == 0x04B3) return (uint16_t)(c - 1);
    return c;
}

typedef struct { long n, cp, mixed, utf8, other; } Cnt;
static void add(Cnt *k, int e) { k->n++; if (e == TF_CP1251) k->cp++; else if (e == TF_EMIXED) k->mixed++; else if (e == TF_UTF8) k->utf8++; else k->other++; }
static void show(const char *what, const Cnt *k)
{
    printf("%-34s %8ld | CP1251 %6.2f%% | rad (EMIXED) %6.2f%% | UTF-8 deb (jim buzilish) %5.2f%% | boshqa %4.2f%%\n", what, k->n,
           100.0 * k->cp / k->n, 100.0 * k->mixed / k->n, 100.0 * k->utf8 / k->n, 100.0 * k->other / k->n);
}

static unsigned long long rs = 0x9E3779B97F4A7C15ull;
static unsigned long long rnd(void) { rs ^= rs << 13; rs ^= rs >> 7; rs ^= rs << 17; return rs; }

/* Yumshoq skaner: yaroqli ko'p baytli UTF-8 ketma-ketliklar (v) va yaroqsiz yuqori baytlar (bad) — textfile.c bilan bir xil */
static void vi(const uint8_t *p, size_t n, size_t *v, size_t *bad)
{
    *v = *bad = 0;
    for (size_t i = 0; i < n;) {
        unsigned b0 = p[i], lo = 0x80, hi = 0xBF;
        size_t len = 0;
        if (b0 < 0x80) { i++; continue; }
        if (b0 >= 0xC2 && b0 <= 0xDF) len = 2;
        else if (b0 == 0xE0) { len = 3; lo = 0xA0; }
        else if ((b0 >= 0xE1 && b0 <= 0xEC) || b0 == 0xEE || b0 == 0xEF) len = 3;
        else if (b0 == 0xED) { len = 3; hi = 0x9F; }
        else if (b0 == 0xF0) { len = 4; lo = 0x90; }
        else if (b0 >= 0xF1 && b0 <= 0xF3) len = 4;
        else if (b0 == 0xF4) { len = 4; hi = 0x8F; }
        size_t k = 1;
        while (len && k < len && i + k < n && p[i + k] >= lo && p[i + k] <= hi) { lo = 0x80; hi = 0xBF; k++; }
        if (len && k == len) { (*v)++; i += len; } else { (*bad)++; i++; }
    }
}

int main(int argc, char **argv)
{
    if (argc < 2) return 2;
    long lim = argc > 2 ? atol(argv[2]) : 200000;
    FILE *f = fopen(argv[1], "rb");
    if (!f) return 2;
    static char line[1 << 16];
    static uint16_t u[1 << 16];
    static uint8_t b[1 << 16], bu[1 << 16];
    size_t dcap = 1 << 24, d20n = 0, d200n = 0;
    uint8_t *d20 = malloc(dcap), *d200 = malloc(dcap), *dU = malloc(dcap), *dB = malloc(dcap);
    size_t dUn = 0;
    Cnt u200 = { 0 };
    long brok_n = 0, brok_rej = 0, brok_cp = 0, brok_other = 0, brok_valid = 0;
    double cp_min_ratio = 1e18, br_max_ratio = 0;
    Cnt s = { 0 }, su = { 0 }, c20 = { 0 }, c200 = { 0 }, cyrsk = { 0 };
    long used = 0, skipped = 0, k20 = 0, k200 = 0, ex_utf8 = 0;
    while (used < lim && fgets(line, sizeof line, f)) {
        char *t = strchr(line, '\t');
        t = t ? t + 1 : line;
        size_t L = strcspn(t, "\r\n"), m = 0;
        if (engine_utf8_to16(t, L, u, sizeof u / 2, 0, &m, NULL) != ENGINE_OK) { skipped++; continue; }
        size_t cyr = 0, lat = 0, j = 0, ju = 0;
        int bad = 0;
        for (size_t i = 0; i < m; i++) {
            if (u[i] >= 0x0400 && u[i] <= 0x04FF) cyr++;
            else if ((u[i] | 32) >= 'a' && (u[i] | 32) <= 'z') lat++;
            int c = enc1251(u[i]), cu = enc1251(up(u[i]));
            if (c < 0 || cu < 0) { bad = 1; break; }
            b[j++] = (uint8_t)c; bu[ju++] = (uint8_t)cu;
        }
        if (bad || cyr < 10 || cyr < 4 * lat) { skipped++; continue; }
        used++;
        int e = tf_detect(b, j);
        add(&s, e);
        if (e == TF_UTF8 && ex_utf8++ < 3) { printf("  misol (UTF-8 deb): %.*s\n", (int)L, t); }
        add(&su, tf_detect(bu, ju));
        if (d20n + j + 2 < dcap) { memcpy(d20 + d20n, b, j); d20n += j; d20[d20n++] = '\r'; d20[d20n++] = '\n'; }
        if (d200n + j + 2 < dcap) { memcpy(d200 + d200n, b, j); d200n += j; d200[d200n++] = '\r'; d200[d200n++] = '\n'; }
        if (++k20 == 20) { add(&c20, tf_detect(d20, d20n)); d20n = 0; k20 = 0; }
        if (dUn + L + 2 < dcap) { memcpy(dU + dUn, t, L); dUn += L; dU[dUn++] = '\r'; dU[dUn++] = '\n'; }
        if (++k200 == 200) {
            add(&c200, tf_detect(d200, d200n));
            size_t v, bad;
            vi(d200, d200n, &v, &bad);
            double r = v ? (double)bad / v : 1e9;
            if (r < cp_min_ratio) cp_min_ratio = r;
            /* 2026-10-30 qo'shimcha: haqiqiy UTF-8 hujjat va uning 1–3 bayti buzilgan nusxalari (W-026 qo'shimchasi) */
            add(&u200, tf_detect(dU, dUn));
            for (int rep = 0; rep < 5; rep++) {
                memcpy(dB, dU, dUn);
                int nb = 1 + (int)(rnd() % 3);
                for (int q = 0; q < nb; q++) dB[rnd() % dUn] = (uint8_t)(rnd() % 256);
                size_t need;
                if (engine_utf8_to16((const char *)dB, dUn, NULL, 0, ENGINE_UTF8_STRICT, &need, NULL) == ENGINE_OK) { brok_valid++; continue; }
                int e = tf_detect(dB, dUn);
                brok_n++;
                if (e < 0) brok_rej++; else if (e == TF_CP1251) brok_cp++; else brok_other++;
                vi(dB, dUn, &v, &bad);
                r = v ? (double)bad / v : 1e9;
                if (r > br_max_ratio) br_max_ratio = r;
            }
            d200n = 0; dUn = 0; k200 = 0;
        }
    }
    (void)cyrsk;
    fclose(f);
    printf("gaplar: %ld ishlatildi, %ld o'tkazildi (kirill < 10, lotin aralash yoki CP1251'ga sig'maydi)\n", used, skipped);
    show("gap (oddiy)", &s);
    show("gap (BUTUNLAY KATTA — sarlavha)", &su);
    show("hujjat 20 gap (~1 sahifa)", &c20);
    show("hujjat 200 gap (~10 sahifa)", &c200);
    show("UTF-8 hujjat 200 gap (asl)", &u200);
    printf("yarim buzilgan UTF-8 (200 gap, 1–3 bayt): %ld | rad %.2f%% | CP1251 deb %.2f%% | boshqa %.2f%% | buzilish yaroqli qoldi %ld\n",
           brok_n, brok_n ? 100.0 * brok_rej / brok_n : 0, brok_n ? 100.0 * brok_cp / brok_n : 0,
           brok_n ? 100.0 * brok_other / brok_n : 0, brok_valid);
    printf("yaroqsiz/yaroqli nisbati: CP1251 hujjatlarda eng kichigi %.2f · buzilgan UTF-8 da eng kattasi %.4f (TF_MIX_K = %u)\n",
           cp_min_ratio, br_max_ratio, TF_MIX_K);
    free(d20); free(d200); free(dU); free(dB);
    return 0;
}
