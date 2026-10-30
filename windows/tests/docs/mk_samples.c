/*
 * Namuna .docx yasovchi (faqat test, -lz, W-028): tests/docs/src/<namuna>/ (+ _common ustiga) → build/docs/<namuna>.docx.
 * Variantlar (split_runs): -stored, -bit3 (data descriptor), -zip64 (markaziy katalogda ZIP64 extra), -order (boshqa tartib).
 *   ./build/mk_samples tests/docs/src build/docs
 */
#include <dirent.h>
#include <sys/stat.h>
#include <zlib.h>
#include "../doc_testlib.h"

typedef struct { char name[512]; uint8_t *data; size_t len; } F;
static F files[256];
static int nf;

static uint8_t *slurp(const char *p, size_t *n)
{
    FILE *f = fopen(p, "rb");
    if (!f) return NULL;
    fseek(f, 0, SEEK_END); long l = ftell(f); fseek(f, 0, SEEK_SET);
    uint8_t *b = malloc((size_t)l + 1);
    *n = fread(b, 1, (size_t)l, f);
    fclose(f);
    return b;
}

static void add_dir(const char *base, const char *rel)
{
    char p[1024];
    snprintf(p, sizeof p, "%s/%s", base, rel);
    DIR *d = opendir(p);
    if (!d) return;
    struct dirent *e;
    while ((e = readdir(d))) {
        if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
        char r[600], full[1200];
        snprintf(r, sizeof r, "%s%s%s", rel, *rel ? "/" : "", e->d_name);
        snprintf(full, sizeof full, "%s/%s", base, r);
        struct stat st;
        stat(full, &st);
        if (S_ISDIR(st.st_mode)) { add_dir(base, r); continue; }
        int k;
        for (k = 0; k < nf && strcmp(files[k].name, r); k++) {}
        if (k == nf) nf++;
        else free(files[k].data);
        strcpy(files[k].name, r);
        files[k].data = slurp(full, &files[k].len);
    }
    closedir(d);
}

static int cmpf(const void *a, const void *b)
{
    const F *x = a, *y = b;
    int cx = !strcmp(x->name, "[Content_Types].xml"), cy = !strcmp(y->name, "[Content_Types].xml");
    if (cx != cy) return cy - cx;
    return strcmp(x->name, y->name);
}

static uint8_t *zdeflate(const uint8_t *d, size_t n, size_t *on)
{
    z_stream s; memset(&s, 0, sizeof s);
    deflateInit2(&s, 6, Z_DEFLATED, -15, 8, Z_DEFAULT_STRATEGY);
    size_t cap = deflateBound(&s, n) + 16;
    uint8_t *o = malloc(cap);
    s.next_in = (Bytef *)d; s.avail_in = (uInt)n; s.next_out = o; s.avail_out = (uInt)cap;
    deflate(&s, Z_FINISH);
    *on = s.total_out;
    deflateEnd(&s);
    return o;
}

static void write_zip(const char *out, int method, unsigned flags, int zip64, int reorder)
{
    Ze e[256];
    uint8_t *raw[256];
    for (int i = 0; i < nf; i++) {
        int k = reorder ? nf - 1 - i : i;
        memset(&e[i], 0, sizeof e[i]);
        e[i].name = files[k].name; e[i].data = files[k].data; e[i].len = files[k].len;
        e[i].method = method; e[i].flags = flags; e[i].zip64 = zip64;
        raw[i] = NULL;
        if (method == 8) { raw[i] = zdeflate(files[k].data, files[k].len, &e[i].rawlen); e[i].raw = raw[i]; }
    }
    size_t n;
    uint8_t *z = zip_build(e, nf, NULL, 0, &n);
    FILE *f = fopen(out, "wb");
    fwrite(z, 1, n, f);
    fclose(f);
    free(z);
    for (int i = 0; i < nf; i++) free(raw[i]);
}

int main(int argc, char **argv)
{
    const char *src = argc > 1 ? argv[1] : "tests/docs/src", *dst = argc > 2 ? argv[2] : "build/docs";
    mkdir(dst, 0755);
    DIR *d = opendir(src);
    if (!d) { printf("mk_samples: %s yo'q\n", src); return 1; }
    struct dirent *e;
    int made = 0;
    while ((e = readdir(d))) {
        if (e->d_name[0] == '.' || e->d_name[0] == '_') continue;
        for (int i = 0; i < nf; i++) free(files[i].data);
        nf = 0;
        add_dir(src, "_common");
        for (int i = 0; i < nf; i++) memmove(files[i].name, files[i].name + 8, strlen(files[i].name + 8) + 1);   /* "_common/" */
        char sd[600];
        snprintf(sd, sizeof sd, "%s/%s", src, e->d_name);
        int base = nf;
        (void)base;
        /* namuna fayllari ustidan yoziladi */
        F save[256]; int ns = nf; memcpy(save, files, sizeof(F) * (size_t)nf);
        nf = 0;
        add_dir(sd, "");
        for (int i = 0; i < ns; i++) {
            int k;
            for (k = 0; k < nf && strcmp(files[k].name, save[i].name); k++) {}
            if (k == nf) files[nf++] = save[i]; else free(save[i].data);
        }
        qsort(files, (size_t)nf, sizeof files[0], cmpf);
        char out[1200];
        snprintf(out, sizeof out, "%s/%s.docx", dst, e->d_name);
        write_zip(out, 8, 0, 0, 0); made++;
        if (!strcmp(e->d_name, "split_runs")) {
            snprintf(out, sizeof out, "%s/%s-stored.docx", dst, e->d_name); write_zip(out, 0, 0, 0, 0);
            snprintf(out, sizeof out, "%s/%s-bit3.docx", dst, e->d_name); write_zip(out, 8, 8, 0, 0);
            snprintf(out, sizeof out, "%s/%s-zip64.docx", dst, e->d_name); write_zip(out, 8, 0, 1, 0);
            snprintf(out, sizeof out, "%s/%s-order.docx", dst, e->d_name); write_zip(out, 8, 0, 0, 1);
            made += 4;
        }
    }
    closedir(d);
    printf("mk_samples: %d ta .docx → %s\n", made, dst);
    return 0;
}
