/* ZIP o'qish/yozish (W-023): Z1–Z12 qoidalari — dizayn [[design/bosqich-3]] §2. Har 64-bit qiymat fayl o'lchami bilan
 * cheklanadi (toshish yo'q); xato bo'lsa hech narsa ajratilgan holda qolmaydi. */
#include <stdlib.h>
#include <string.h>
#include "zipio.h"
#include "inflate.h"
#include "docconv.h"

#define SIG_LOCAL   0x04034b50u
#define SIG_CENTRAL 0x02014b50u
#define SIG_EOCD    0x06054b50u
#define SIG_EOCD64  0x06064b50u
#define SIG_LOC64   0x07064b50u
#define EOCD_SCAN   (22u + 65535u)

static unsigned rd16(const uint8_t *p) { return p[0] | (unsigned)p[1] << 8; }
static uint32_t rd32(const uint8_t *p) { return p[0] | (uint32_t)p[1] << 8 | (uint32_t)p[2] << 16 | (uint32_t)p[3] << 24; }
static uint64_t rd64(const uint8_t *p) { return rd32(p) | (uint64_t)rd32(p + 4) << 32; }
static void wr16(uint8_t *p, unsigned v) { p[0] = (uint8_t)v; p[1] = (uint8_t)(v >> 8); }
static void wr32(uint8_t *p, uint32_t v) { wr16(p, v & 0xFFFFu); wr16(p + 2, v >> 16); }

/* [off, off+n) ⊆ [0, lim) — toshishsiz */
static int in_range(uint64_t off, uint64_t n, uint64_t lim) { return off <= lim && n <= lim - off; }

static int lower_ascii(int c) { return c >= 'A' && c <= 'Z' ? c + 32 : c; }

static int name_eq_ci(const uint8_t *a, size_t na, const uint8_t *b, size_t nb)
{
    if (na != nb) return 0;
    for (size_t i = 0; i < na; i++) if (lower_ascii(a[i]) != lower_ascii(b[i])) return 0;
    return 1;
}

static int cmp_name_ci(const void *x, const void *y)
{
    const ZcEntry *a = *(const ZcEntry *const *)x, *b = *(const ZcEntry *const *)y;
    size_t n = a->name_len < b->name_len ? a->name_len : b->name_len;
    for (size_t i = 0; i < n; i++) {
        int d = lower_ascii(a->name[i]) - lower_ascii(b->name[i]);
        if (d) return d;
    }
    return (int)a->name_len - (int)b->name_len;
}

static int cmp_lho(const void *x, const void *y)
{
    const ZcEntry *a = *(const ZcEntry *const *)x, *b = *(const ZcEntry *const *)y;
    return a->lho < b->lho ? -1 : a->lho > b->lho;
}

/* ZIP64 extra (0x0001): faqat sarlavhada 0xFFFFFFFF/0xFFFF bo'lgan maydonlar, tartib bilan */
static int zip64_extra(const uint8_t *x, size_t xn, ZcEntry *e, int need_u, int need_c, int need_l, int need_d)
{
    size_t i = 0;
    while (i + 4 <= xn) {
        unsigned id = rd16(x + i), sz = rd16(x + i + 2);
        if (sz > xn - i - 4) return ZC_ECORRUPT;
        if (id == 0x0001) {
            const uint8_t *p = x + i + 4;
            size_t k = 0;
            if (need_u) { if (k + 8 > sz) return ZC_ECORRUPT; e->usize = rd64(p + k); k += 8; }
            if (need_c) { if (k + 8 > sz) return ZC_ECORRUPT; e->csize = rd64(p + k); k += 8; }
            if (need_l) { if (k + 8 > sz) return ZC_ECORRUPT; e->lho = rd64(p + k); k += 8; }
            if (need_d) { if (k + 4 > sz) return ZC_ECORRUPT; if (rd32(p + k) != 0) return ZC_EMULTIDISK; }
            return ZC_OK;
        }
        i += 4 + sz;
    }
    return need_u || need_c || need_l || need_d ? ZC_ECORRUPT : ZC_OK;
}

static int open_fail(ZcArchive *a, int rc)
{
    if (a->e) dc_wipe_free(a->e, a->n * sizeof *a->e);
    memset(a, 0, sizeof *a);
    return rc;
}

int zc_open(const uint8_t *buf, size_t len, ZcArchive *a)
{
    static const uint8_t CFB[8] = { 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1 };
    if (!a) return ZC_ECORRUPT;
    memset(a, 0, sizeof *a);
    if (!buf && len) return ZC_ECORRUPT;
    if (len >= 8 && memcmp(buf, CFB, 8) == 0) return ZC_ECFB;                     /* Z1 */
    if (len > ZC_FILE_MAX) return ZC_ETOOBIG;                                      /* Z12 */
    if (len < 22) return ZC_ENOTZIP;
    /* Z2: eng oxirgi EOCD imzosi, u fayl oxirigacha aynan yetishi shart */
    size_t lo = len > EOCD_SCAN ? len - EOCD_SCAN : 0, pos = len - 22, eocd = (size_t)-1;
    for (;;) {
        if (rd32(buf + pos) == SIG_EOCD) { eocd = pos; break; }
        if (pos == lo) break;
        pos--;
    }
    if (eocd == (size_t)-1) return ZC_ENOTZIP;
    const uint8_t *q = buf + eocd;
    if (eocd + 22 + rd16(q + 20) != len) return ZC_ECORRUPT;
    unsigned disk = rd16(q + 4), cdisk = rd16(q + 6), nthis = rd16(q + 8), ntot = rd16(q + 10);
    uint64_t cd_size = rd32(q + 12), cd_off = rd32(q + 16), n = ntot, recs = eocd;
    if (nthis == 0xFFFF || ntot == 0xFFFF || cd_size == 0xFFFFFFFFu || cd_off == 0xFFFFFFFFu || disk == 0xFFFF || cdisk == 0xFFFF) {
        /* Z4: ZIP64 locator (EOCD dan oldin 20 bayt) → ZIP64 EOCD */
        if (eocd < 20) return ZC_ECORRUPT;
        const uint8_t *l = buf + eocd - 20;
        if (rd32(l) != SIG_LOC64) return ZC_ECORRUPT;
        if (rd32(l + 4) != 0 || rd32(l + 16) != 1) return ZC_EMULTIDISK;
        uint64_t z = rd64(l + 8);
        if (!in_range(z, 56, eocd - 20)) return ZC_ECORRUPT;
        const uint8_t *r = buf + z;
        if (rd32(r) != SIG_EOCD64) return ZC_ECORRUPT;
        uint64_t rs = rd64(r + 4);                                                 /* yozuv o'lchami (12 baytsiz) */
        if (rs < 44 || rs > (uint64_t)(eocd - 20) - z - 12) return ZC_ECORRUPT;
        if (rd32(r + 16) != 0 || rd32(r + 20) != 0 || rd64(r + 24) != rd64(r + 32)) return ZC_EMULTIDISK;
        n = rd64(r + 32); cd_size = rd64(r + 40); cd_off = rd64(r + 48);
        recs = z;
    } else if (disk != 0 || cdisk != 0 || nthis != ntot) return ZC_EMULTIDISK;    /* Z3 */
    if (n > ZC_ENTRIES_MAX) return ZC_ETOOBIG;                                     /* Z5 */
    if (!in_range(cd_off, cd_size, recs)) return ZC_ECORRUPT;
    if (n * 46 > cd_size) return ZC_ECORRUPT;

    a->buf = buf; a->len = len; a->budget = ZC_TOTAL_MAX;
    if (n) {
        a->e = calloc((size_t)n, sizeof *a->e);
        if (!a->e) return ZC_ENOMEM;
        a->n = (size_t)n;
    }
    size_t p = (size_t)cd_off, cd_end = (size_t)(cd_off + cd_size);
    for (size_t i = 0; i < a->n; i++) {
        ZcEntry *e = &a->e[i];
        if (cd_end - p < 46 || rd32(buf + p) != SIG_CENTRAL) return open_fail(a, ZC_ECORRUPT);
        const uint8_t *c = buf + p;
        size_t nl = rd16(c + 28), xl = rd16(c + 30), cl = rd16(c + 32);
        if (cd_end - p - 46 < nl + xl + cl) return open_fail(a, ZC_ECORRUPT);
        e->made_by = (uint16_t)rd16(c + 4); e->flags = (uint16_t)rd16(c + 8); e->method = (uint16_t)rd16(c + 10);
        e->mtime = (uint16_t)rd16(c + 12); e->mdate = (uint16_t)rd16(c + 14); e->crc = rd32(c + 16);
        e->csize = rd32(c + 20); e->usize = rd32(c + 24); e->int_attr = (uint16_t)rd16(c + 36); e->ext_attr = rd32(c + 38);
        e->lho = rd32(c + 42); e->name = c + 46; e->name_len = (uint16_t)nl;
        unsigned dstart = rd16(c + 34);
        int rc = zip64_extra(c + 46 + nl, xl, e, e->usize == 0xFFFFFFFFu, e->csize == 0xFFFFFFFFu, e->lho == 0xFFFFFFFFu,
                             dstart == 0xFFFF);
        if (rc) return open_fail(a, rc);
        if (dstart != 0 && dstart != 0xFFFF) return open_fail(a, ZC_EMULTIDISK);
        if (e->flags & 0x41u) return open_fail(a, ZC_EENCRYPTED);                         /* Z6 */
        if (e->method != 0 && e->method != 8) return open_fail(a, ZC_EMETHOD);            /* Z7 */
        if (nl == 0 || nl > ZC_NAME_MAX || memchr(e->name, 0, nl)) return open_fail(a, ZC_ECORRUPT);   /* Z8 */
        if (e->method == 0 && e->csize != e->usize) return open_fail(a, ZC_ECORRUPT);
        if (e->csize > len || e->usize > ((uint64_t)1 << 40)) return open_fail(a, ZC_ETOOBIG);
        p += 46 + nl + xl + cl;
    }
    if (p != cd_end) return open_fail(a, ZC_ECORRUPT);
    if (a->n) {
        const ZcEntry **ix = malloc(a->n * sizeof *ix);
        if (!ix) return open_fail(a, ZC_ENOMEM);
        for (size_t i = 0; i < a->n; i++) ix[i] = &a->e[i];
        int rc = ZC_OK;
        qsort(ix, a->n, sizeof *ix, cmp_name_ci);                                       /* Z8: registrga befarq takror */
        for (size_t i = 1; i < a->n && !rc; i++) if (cmp_name_ci(&ix[i - 1], &ix[i]) == 0) rc = ZC_EDUP;
        /* Z9: local header nomi = markaziy; ma'lumot oralig'i katalogdan oldin */
        for (size_t i = 0; i < a->n && !rc; i++) {
            ZcEntry *e = &a->e[i];
            if (!in_range(e->lho, 30, cd_off)) { rc = ZC_ECORRUPT; break; }
            const uint8_t *l = buf + e->lho;
            size_t nl = rd16(l + 26), xl = rd16(l + 28);
            if (rd32(l) != SIG_LOCAL || nl != e->name_len || !in_range(e->lho + 30, nl + xl, cd_off)
                || memcmp(l + 30, e->name, nl) != 0) { rc = ZC_ECORRUPT; break; }
            if (rd16(l + 6) & 0x41u) { rc = ZC_EENCRYPTED; break; }
            if (rd16(l + 8) != e->method) { rc = ZC_ECORRUPT; break; }
            e->data_off = e->lho + 30 + nl + xl;
            if (!in_range(e->data_off, e->csize, cd_off)) { rc = ZC_ECORRUPT; break; }
        }
        if (!rc) {                                                                      /* Z9: ustma-ust emas; Z5: oldida bayt yo'q */
            qsort(ix, a->n, sizeof *ix, cmp_lho);
            if (ix[0]->lho != 0) rc = ZC_ECORRUPT;
            for (size_t i = 1; i < a->n && !rc; i++)
                if (ix[i - 1]->data_off + ix[i - 1]->csize > ix[i]->lho) rc = ZC_ECORRUPT;
        }
        dc_wipe_free(ix, a->n * sizeof *ix);
        if (rc) return open_fail(a, rc);
    }
    return ZC_OK;
}

int zc_find(const ZcArchive *a, const char *name, size_t len)
{
    if (!a || !name) return -1;
    for (size_t i = 0; i < a->n; i++)
        if (name_eq_ci(a->e[i].name, a->e[i].name_len, (const uint8_t *)name, len)) return (int)i;
    return -1;
}

int zc_extract(ZcArchive *a, size_t i, uint8_t **out, size_t *outlen)
{
    if (!a || !out || !outlen || i >= a->n) return ZC_ECORRUPT;
    *out = NULL; *outlen = 0;
    const ZcEntry *e = &a->e[i];
    if (e->usize > ZC_PART_MAX || e->usize > a->budget) return ZC_ETOOBIG;            /* Z11: yechishdan OLDIN */
    a->budget -= (size_t)e->usize;
    size_t un = (size_t)e->usize;
    uint8_t *b = malloc(un ? un : 1);
    if (!b) return ZC_ENOMEM;
    const uint8_t *src = a->buf + e->data_off;
    if (e->method == 0) memcpy(b, src, un);
    else {
        size_t got = 0, used = 0;
        int rc = inf_raw(src, (size_t)e->csize, b, un, &got, &used);
        if (rc != INF_OK || got != un) { dc_wipe_free(b, un ? un : 1); return ZC_ECORRUPT; }
    }
    if (zc_crc32(0, b, un) != e->crc) { dc_wipe_free(b, un ? un : 1); return ZC_ECRC; }
    *out = b; *outlen = un;
    return ZC_OK;
}

int zc_write(const ZcArchive *a, const ZcReplace *rep, uint8_t **out, size_t *outlen)
{
    if (!a || !rep || !out || !outlen) return ZC_ECORRUPT;
    *out = NULL; *outlen = 0;
    if (a->n > 0xFFFE) return ZC_ETOOBIG;
    uint64_t tot = 22;
    for (size_t i = 0; i < a->n; i++) {
        uint64_t d = rep[i].data ? rep[i].len : a->e[i].csize;
        if (d >= 0xFFFFFFFFu || a->e[i].usize >= 0xFFFFFFFFu) return ZC_ETOOBIG;     /* ZIP64 yozilmaydi */
        tot += 30 + 46 + 2 * (uint64_t)a->e[i].name_len + d;
    }
    if (tot >= 0xFFFFFFFFu) return ZC_ETOOBIG;
    uint8_t *o = malloc((size_t)tot);
    if (!o) return ZC_ENOMEM;
    uint32_t *offs = malloc((a->n ? a->n : 1) * sizeof *offs), *crcs = malloc((a->n ? a->n : 1) * sizeof *crcs);
    if (!offs || !crcs) {
        dc_wipe_free(o, (size_t)tot);
        if (offs) dc_wipe_free(offs, (a->n ? a->n : 1) * sizeof *offs);
        if (crcs) dc_wipe_free(crcs, (a->n ? a->n : 1) * sizeof *crcs);
        return ZC_ENOMEM;
    }
    size_t w = 0;
    for (size_t i = 0; i < a->n; i++) {             /* local header + ma'lumot, asl tartibda */
        const ZcEntry *e = &a->e[i];
        int st = rep[i].data != NULL;
        unsigned method = st ? 0 : e->method;
        uint32_t crc = st ? zc_crc32(0, rep[i].data, rep[i].len) : e->crc;
        uint32_t cs = st ? (uint32_t)rep[i].len : (uint32_t)e->csize, us = st ? (uint32_t)rep[i].len : (uint32_t)e->usize;
        offs[i] = (uint32_t)w; crcs[i] = crc;
        uint8_t *h = o + w;
        wr32(h, SIG_LOCAL); wr16(h + 4, method ? 20 : 10); wr16(h + 6, e->flags & 0x0800u); wr16(h + 8, method);
        wr16(h + 10, e->mtime); wr16(h + 12, e->mdate); wr32(h + 14, crc); wr32(h + 18, cs); wr32(h + 22, us);
        wr16(h + 26, e->name_len); wr16(h + 28, 0);
        memcpy(h + 30, e->name, e->name_len);
        w += 30 + e->name_len;
        if (cs) memcpy(o + w, st ? rep[i].data : a->buf + e->data_off, cs);
        w += cs;
    }
    size_t cd = w;
    for (size_t i = 0; i < a->n; i++) {             /* markaziy katalog: extra va izohsiz */
        const ZcEntry *e = &a->e[i];
        int st = rep[i].data != NULL;
        unsigned method = st ? 0 : e->method;
        uint8_t *h = o + w;
        wr32(h, SIG_CENTRAL); wr16(h + 4, e->made_by); wr16(h + 6, method ? 20 : 10); wr16(h + 8, e->flags & 0x0800u);
        wr16(h + 10, method); wr16(h + 12, e->mtime); wr16(h + 14, e->mdate); wr32(h + 16, crcs[i]);
        wr32(h + 20, st ? (uint32_t)rep[i].len : (uint32_t)e->csize); wr32(h + 24, st ? (uint32_t)rep[i].len : (uint32_t)e->usize);
        wr16(h + 28, e->name_len); wr16(h + 30, 0); wr16(h + 32, 0); wr16(h + 34, 0); wr16(h + 36, e->int_attr);
        wr32(h + 38, e->ext_attr); wr32(h + 42, offs[i]);
        memcpy(h + 46, e->name, e->name_len);
        w += 46 + e->name_len;
    }
    uint8_t *h = o + w;
    wr32(h, SIG_EOCD); wr16(h + 4, 0); wr16(h + 6, 0); wr16(h + 8, (unsigned)a->n); wr16(h + 10, (unsigned)a->n);
    wr32(h + 12, (uint32_t)(w - cd)); wr32(h + 16, (uint32_t)cd); wr16(h + 20, 0);
    w += 22;
    dc_wipe_free(offs, (a->n ? a->n : 1) * sizeof *offs);
    /* O'z-o'zini tekshirish: natija zc_open'dan o'tadi, nomlar tartibi aynan, o'zgargan yozuvlar CRC'si to'g'ri */
    ZcArchive b;
    int rc = zc_open(o, w, &b), opened = rc == ZC_OK;
    if (rc == ZC_OK && b.n != a->n) rc = ZC_ECORRUPT;
    for (size_t i = 0; rc == ZC_OK && i < a->n; i++) {
        if (b.e[i].name_len != a->e[i].name_len || memcmp(b.e[i].name, a->e[i].name, a->e[i].name_len) != 0) rc = ZC_ECORRUPT;
        else if (rep[i].data && (b.e[i].method != 0 || b.e[i].crc != crcs[i]
                 || zc_crc32(0, o + b.e[i].data_off, (size_t)b.e[i].csize) != crcs[i])) rc = ZC_ECRC;
    }
    if (opened) zc_close(&b);
    dc_wipe_free(crcs, (a->n ? a->n : 1) * sizeof *crcs);
    if (rc != ZC_OK) { dc_wipe_free(o, (size_t)tot); return rc; }
    *out = o; *outlen = w;
    return ZC_OK;
}

void zc_close(ZcArchive *a)
{
    if (!a) return;
    if (a->e) dc_wipe_free(a->e, a->n * sizeof *a->e);
    memset(a, 0, sizeof *a);
}
