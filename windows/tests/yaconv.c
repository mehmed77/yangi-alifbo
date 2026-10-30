/*
 * Linux drayveri (faqat test): dc_convert + POSIX fayl. Mahsulotga kirmaydi.
 *   yaconv [--tutuq] <kirish> <chiqish>     0 — yozildi, 3 — o'zgarish yo'q (fayl yaratilmaydi), 1 — rad (sabab raqami), 2 — argument
 *   yaconv --dump-entries <arxiv.zip>       har yozuv: nom usul crc csize usize vaqt sana bayroq fnv(siqilgan baytlar)
 *   yaconv --txt <kirish.txt> <chiqish.txt> .txt deb (kengaytmadan qat'i nazar)
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../src/docconv.h"
#include "../src/zipio.h"

static uint8_t *slurp(const char *path, size_t *n)
{
    FILE *f = fopen(path, "rb");
    if (!f) return NULL;
    size_t cap = 1 << 16, len = 0;
    uint8_t *b = malloc(cap);
    for (;;) {
        if (len == cap) { cap *= 2; b = realloc(b, cap); }
        size_t r = fread(b + len, 1, cap - len, f);
        if (!r) break;
        len += r;
    }
    fclose(f);
    *n = len;
    return b;
}

static int kind_of(const char *path)
{
    u16char w[4096];
    size_t n = 0;
    for (; path[n] && n < 4095; n++) w[n] = (unsigned char)path[n];
    return dc_kind(w, n);
}

int main(int argc, char **argv)
{
    if (argc == 3 && strcmp(argv[1], "--dump-entries") == 0) {
        size_t n;
        uint8_t *b = slurp(argv[2], &n);
        if (!b) return 2;
        ZcArchive a;
        int rc = zc_open(b, n, &a);
        if (rc) { printf("zc_open %d\n", rc); return 1; }
        for (size_t i = 0; i < a.n; i++) {
            const ZcEntry *e = &a.e[i];
            uint64_t h = 1469598103934665603ull;
            for (uint64_t k = 0; k < e->csize; k++) { h ^= b[e->data_off + k]; h *= 1099511628211ull; }
            printf("%.*s\t%u\t%08x\t%llu\t%llu\t%u\t%u\t%u\t%016llx\n", (int)e->name_len, (const char *)e->name, e->method, e->crc,
                   (unsigned long long)e->csize, (unsigned long long)e->usize, e->mtime, e->mdate, e->flags, (unsigned long long)h);
        }
        zc_close(&a);
        free(b);
        return 0;
    }
    int ai = 1, tutuq = 0, txt = 0;
    while (ai < argc && argv[ai][0] == '-') {
        if (strcmp(argv[ai], "--tutuq") == 0) tutuq = 1;
        else if (strcmp(argv[ai], "--txt") == 0) txt = 1;
        else return 2;
        ai++;
    }
    if (argc - ai != 2) { fprintf(stderr, "foydalanish: yaconv [--tutuq] [--txt] <kirish> <chiqish>\n"); return 2; }
    size_t n;
    uint8_t *b = slurp(argv[ai], &n);
    if (!b) return 2;
    int kind = txt ? DC_TXT : kind_of(argv[ai]);
    uint8_t *o;
    size_t on;
    DcReport r;
    int rc = dc_convert(kind, b, n, tutuq ? ENGINE_TUTUQ : 0, &o, &on, &r);
    free(b);
    char line[512];
    dc_report_line(&r, line, sizeof line);
    if (rc == DC_E) { printf("rad %d: %s\n", r.reason, dc_message(r.reason)); return 1; }
    if (rc == DC_NOCHANGE) { printf("%s\n", dc_message(DC_R_NONE)); return 3; }
    FILE *f = fopen(argv[ai + 1], "wbx");   /* chiqish fayli mavjud bo'lsa — rad (ustidan yozilmaydi) */
    if (!f || fwrite(o, 1, on, f) != on) return 1;
    fclose(f);
    dc_wipe_free(o, on);
    printf("%s · qismlar %u\n", line, r.parts_converted);
    return 0;
}
