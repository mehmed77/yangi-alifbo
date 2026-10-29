/*
 * Butun matn yadrosi tezligi (W-015, mezon 12): har kirish 1 MiB (1 048 576 bayt) UTF-8; engine_text16 (dekodsiz) va
 * engine_text8 (to'liq) — 5 o'lchov medianasi, chegara 200 ms; biri oshsa exit 1 (build.sh to'xtaydi).
 *   bench_text <convert.tsv>        — Linux: CLOCK_MONOTONIC · Windows (mingw): QueryPerformanceCounter
 * Kirishlar sintetik + vektor fayli in maydonlari; hech narsa diskka yozilmaydi.
 */
#ifndef _WIN32
#define _POSIX_C_SOURCE 199309L
#endif
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#ifdef _WIN32
#include <windows.h>
#else
#include <time.h>
#endif
#include "../src/engine.h"

#define MIB   1048576u
#define RUNS  5
#define LIMIT 200.0

static double now_ms(void)
{
#ifdef _WIN32
    LARGE_INTEGER f, c;
    QueryPerformanceFrequency(&f);
    QueryPerformanceCounter(&c);
    return (double)c.QuadPart * 1000.0 / (double)f.QuadPart;
#else
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return (double)t.tv_sec * 1000.0 + (double)t.tv_nsec / 1e6;
#endif
}

static char *in8, *out8;
static u16char *in16, *out16;
static size_t n8;

/* Namunani butunligicha takrorlab MIB gacha to'ldiradi, qolgan joy — pad bayti */
static void fill(const char *pat, size_t plen, char pad)
{
    n8 = 0;
    while (n8 + plen <= MIB) { memcpy(in8 + n8, pat, plen); n8 += plen; }
    while (n8 < MIB) in8[n8++] = pad;
}

static void put_cp(char *o, size_t *k, unsigned c)
{
    if (c < 0x80) o[(*k)++] = (char)c;
    else if (c < 0x800) { o[(*k)++] = (char)(0xC0 | (c >> 6)); o[(*k)++] = (char)(0x80 | (c & 0x3F)); }
    else if (c < 0x10000) {
        o[(*k)++] = (char)(0xE0 | (c >> 12)); o[(*k)++] = (char)(0x80 | ((c >> 6) & 0x3F)); o[(*k)++] = (char)(0x80 | (c & 0x3F));
    } else {
        o[(*k)++] = (char)(0xF0 | (c >> 18)); o[(*k)++] = (char)(0x80 | ((c >> 12) & 0x3F));
        o[(*k)++] = (char)(0x80 | ((c >> 6) & 0x3F)); o[(*k)++] = (char)(0x80 | (c & 0x3F));
    }
}

/* (a): convert.tsv dagi text/cyr in maydonlari (escape ochilgan), bo'shliq bilan; fayl formati test_vectors'da tekshiriladi */
static size_t tsv_inputs(const char *path, char *o, size_t cap)
{
    FILE *f = fopen(path, "rb");
    if (!f) return 0;
    static char line[8192];
    size_t k = 0;
    while (fgets(line, sizeof line, f)) {
        if (strncmp(line, "text\t", 5) && strncmp(line, "cyr\t", 4)) continue;
        char *p = line;
        for (int t = 0; t < 3 && p; t++) { p = strchr(p, '\t'); if (p) p++; }
        if (!p) continue;
        char *e = strchr(p, '\t');
        if (!e || k + (size_t)(e - p) * 2 + 2 >= cap) continue;
        for (char *q = p; q < e; q++) {
            if (*q != '\\') { o[k++] = *q; continue; }
            q++;
            if (*q == 't') o[k++] = '\t';
            else if (*q == 'n') o[k++] = '\n';
            else if (*q == 'r') o[k++] = '\r';
            else if (*q == 'u' || *q == 'U') {
                int len = *q == 'u' ? 4 : 8;
                char hex[9] = {0};
                memcpy(hex, q + 1, (size_t)len);
                put_cp(o, &k, (unsigned)strtoul(hex, NULL, 16));
                q += len;
            } else o[k++] = *q;
        }
        o[k++] = ' ';
    }
    fclose(f);
    return k;
}

static int cmp(const void *a, const void *b)
{
    double x = *(const double *)a, y = *(const double *)b;
    return x < y ? -1 : x > y;
}

static int ok_n, all_n;

static void measure(const char *name, unsigned flags)
{
    double t16[RUNS], t8[RUNS];
    size_t m = 0, need = 0, r16 = 0;
    engine_utf8_to16(in8, n8, in16, n8, 0, &m, NULL);   /* text16 uchun oldindan (o'lchovga kirmaydi) */
    for (int k = 0; k < RUNS; k++) {
        double a = now_ms();
        r16 = engine_text16(in16, m, out16, ENGINE_TEXT16_MAX(m), flags);
        double b = now_ms();
        int rc = engine_text8(in8, n8, out8, ENGINE_TEXT8_MAX(n8), flags, &need, NULL);
        double c = now_ms();
        t16[k] = b - a;
        t8[k] = c - b;
        if (rc != ENGINE_OK) { printf("bench_text: %s — engine_text8 kodi %d\n", name, rc); t8[k] = 1e9; }
    }
    qsort(t16, RUNS, sizeof t16[0], cmp);
    qsort(t8, RUNS, sizeof t8[0], cmp);
    double a = t16[RUNS / 2], b = t8[RUNS / 2];
    all_n += 2;
    ok_n += (a < LIMIT) + (b < LIMIT);
    printf("  %-34s text16 %7.2f ms (%zu birlik) · text8 %7.2f ms (%zu bayt)%s\n", name, a, r16, b, need,
           a < LIMIT && b < LIMIT ? "" : "  << 200 ms DAN OSHDI");
}

int main(int argc, char **argv)
{
    const char *path = argc > 1 ? argv[1] : "../shared/vectors/convert.tsv";
    in8 = malloc(MIB);
    out8 = malloc(ENGINE_TEXT8_MAX(MIB));
    in16 = malloc(MIB * sizeof *in16);
    out16 = malloc(ENGINE_TEXT16_MAX(MIB) * sizeof *out16);
    static char tsv[1 << 18];
    if (!in8 || !out8 || !in16 || !out16) { puts("bench_text: xotira yetmadi"); return 1; }
    size_t tn = tsv_inputs(path, tsv, sizeof tsv);
    if (tn < 1000) { printf("bench_text: %s dan text/cyr kirishlari o'qilmadi\n", path); return 1; }

    fill(tsv, tn, ' ');                                          measure("(a) vektorlar text+cyr", 0);
    fill("\xD0\xA2\xD0\xBE\xD1\x88\xD0\xBA\xD0\xB5\xD0\xBD\xD1\x82shahar", 20, 'a');   /* Тошкентshahar */
    measure("(b) bitta bo'lak kirill+lotin", 0);
    memcpy(in8 + MIB - 3, "://", 3);                              measure("(b) bitta bo'lak, oxirida ://", 0);
    fill("\xD1\x91", 2, ' ');                                     measure("(c) \xD1\x91 x 524288", 0);
    fill("'", 1, ' ');                                            measure("(d) ' x 1 MiB (TUTUQ)", ENGINE_TUTUQ);
    fill("a'", 2, ' ');                                           measure("(e) a' takror (TUTUQ)", ENGINE_TUTUQ);
    fill(" ", 1, ' ');                                            measure("(f) faqat bo'shliq", 0);
    fill("a ", 2, ' ');                                           measure("(g) 'a ' takror", 0);
    fill("\xD1\x81\xD2\xB3", 4, ' ');                             measure("(h) \xD1\x81\xD2\xB3 takror", 0);
    fill("shahar", 6, 'a'); memcpy(in8, "www.", 4);               measure("(i) www. bilan 1 MiB bo'lak", 0);
    fill("\xFF", 1, '\xFF');                                      measure("(j) FF bayt x 1 MiB (U+FFFD)", 0);

    printf("bench_text: %d/%d < 200 ms\n", ok_n, all_n);
    free(in8); free(out8); free(in16); free(out16);
    return ok_n == all_n ? 0 : 1;
}
