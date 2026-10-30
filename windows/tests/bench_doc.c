/*
 * M12: tezlik (Docker, faqat test, -lz — sintetik docx'ni deflate qilish uchun).  ./build/bench_doc
 *   20 MiB document.xml (deflate) ≤ 3 s · ~7 000 so'zli (≈ 13 sahifa) ≤ 300 ms · 64 MiB .txt ≤ 5 s
 */
#include <time.h>
#include <zlib.h>
#include "doc_testlib.h"
#include "../src/docconv.h"

static double now(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return t.tv_sec + t.tv_nsec / 1e9; }

static const char *CT = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>";

static uint8_t *make_doc(size_t target, size_t *outn, size_t *words)
{
    static const char *W[] = { "Toshkent", "shahri", "o'g'il", "choy", "kitob", "maktab", "Ўзбекистон", "шаҳар", "va", "bilan", "uchun", "o'quvchi" };
    size_t cap = target + 4096, n = 0;
    char *x = malloc(cap);
    n += (size_t)sprintf(x, "<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>");
    unsigned r = 12345;
    *words = 0;
    while (n + 400 < target) {
        n += (size_t)sprintf(x + n, "<w:p><w:pPr><w:spacing w:after=\"120\"/></w:pPr>");
        for (int k = 0; k < 4; k++) {
            n += (size_t)sprintf(x + n, "<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\"/><w:sz w:val=\"28\"/></w:rPr><w:t xml:space=\"preserve\">");
            for (int q = 0; q < 3; q++) { r = r * 1103515245u + 12345u; n += (size_t)sprintf(x + n, "%s ", W[(r >> 16) % 12]); (*words)++; }
            n += (size_t)sprintf(x + n, "</w:t></w:r>");
        }
        n += (size_t)sprintf(x + n, "</w:p>");
    }
    n += (size_t)sprintf(x + n, "<w:sectPr/></w:body></w:document>");
    z_stream s; memset(&s, 0, sizeof s);
    deflateInit2(&s, 6, Z_DEFLATED, -15, 8, Z_DEFAULT_STRATEGY);
    size_t dc = deflateBound(&s, n);
    uint8_t *d = malloc(dc);
    s.next_in = (Bytef *)x; s.avail_in = (uInt)n; s.next_out = d; s.avail_out = (uInt)dc;
    deflate(&s, Z_FINISH);
    size_t dn = s.total_out;
    deflateEnd(&s);
    Ze e[2] = { { "[Content_Types].xml", 0, (const uint8_t *)CT, strlen(CT), 0, 0, 0, 0, 0, 0, 0, 0 },
                { "word/document.xml", 0, (const uint8_t *)x, n, 8, 0, 0, d, dn, 0, 0, 0 } };
    uint8_t *z = zip_build(e, 2, NULL, 0, outn);
    free(x); free(d);
    return z;
}

static double conv_ms(int kind, const uint8_t *z, size_t n, uint32_t *words)
{
    uint8_t *o; size_t on; DcReport r;
    double t0 = now();
    int rc = dc_convert(kind, z, n, 0, &o, &on, &r);
    double t = (now() - t0) * 1000;
    if (rc == DC_OK) dc_wipe_free(o, on);
    *words = rc == DC_OK ? r.words_changed : 0;
    return t;
}

int main(void)
{
    size_t n, w;
    uint32_t ch;
    uint8_t *z = make_doc(20u << 20, &n, &w);
    double t = conv_ms(DC_DOCX, z, n, &ch);
    printf("  20 MiB document.xml (%zu bayt docx, %zu söz, %u özgardi): %.0f ms\n", n, w, ch, t);
    check(ch > 0 && t <= 3000, "M12: 20 MiB document.xml ≤ 3 s");
    free(z);
    z = make_doc(7000 * 52, &n, &w);
    t = conv_ms(DC_DOCX, z, n, &ch);
    printf("  ~13 sahifa (%zu söz): %.1f ms\n", w, t);
    check(w >= 6500 && ch > 0 && t <= 300, "M12: ~7 000 so'zli hujjat ≤ 300 ms");
    free(z);
    size_t tn = 64u << 20;
    uint8_t *tx = malloc(tn);
    static const char *S = "Toshkent shahri o'g'il choy kitob maktab \xD0\xA8\xD0\xB0\xD2\xB3\xD0\xB0\xD1\x80 bilan uchun\r\n";
    size_t sl = strlen(S);
    for (size_t i = 0; i < tn; i++) tx[i] = (uint8_t)S[i % sl];
    while (tx[tn - 1] & 0x80) tn--;                     /* UTF-8 ketma-ketligi kesilmasin */
    t = conv_ms(DC_TXT, tx, tn, &ch);
    printf("  64 MiB .txt (%u söz özgardi): %.0f ms\n", ch, t);
    check(ch > 0 && t <= 5000, "M12: 64 MiB .txt ≤ 5 s");
    free(tx);
    /* 2-aylanish (tester PAST-9): SPLIT_COST_MAX chegarasidagi bo'laklar bilan to'ldirilgan ~20 MiB document.xml — har bo'lak
     * 60 run × 1100 belgi (bo'lish tekshiruvi eng qimmat); umumiy byudjet (SPLIT_BUDGET) bilan ≤ 3 s */
    {
        size_t cap = (21u << 20), j = 0;
        char *d = malloc(cap);
        j += (size_t)sprintf(d, "<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body><w:p>");
        while (j + 80000 < (20u << 20)) {
            for (int s = 0; s < 60; s++) {
                j += (size_t)sprintf(d + j, "<w:r><w:t>");
                for (int k = 0; k < 1100; k++) d[j++] = "sha"[k % 3];
                j += (size_t)sprintf(d + j, "</w:t></w:r>");
            }
            j += (size_t)sprintf(d + j, "<w:r><w:t xml:space=\"preserve\"> </w:t></w:r>");
        }
        j += (size_t)sprintf(d + j, "</w:p><w:sectPr/></w:body></w:document>");
        Ze e[2] = { { "[Content_Types].xml", 0, (const uint8_t *)CT, strlen(CT), 0, 0, 0, 0, 0, 0, 0, 0 },
                    { "word/document.xml", 0, (const uint8_t *)d, j, 0, 0, 0, 0, 0, 0, 0, 0 } };
        size_t zn;
        uint8_t *z2 = zip_build(e, 2, NULL, 0, &zn);
        t = conv_ms(DC_DOCX, z2, zn, &ch);
        printf("  bo'lish narxi chegarasidagi %zu B document.xml: %.0f ms (%u söz özgardi)\n", j, t, ch);
        check(ch > 0 && t <= 3000, "M12: 20 MiB SPLIT_COST_MAX holati ≤ 3 s (umumiy byudjet)");
        free(z2); free(d);
    }
    printf("bench_doc: %d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
