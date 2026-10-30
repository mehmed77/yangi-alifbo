/*
 * Hujjat konvertori testlari uchun umumiy yordamchilar (faqat test; header-only, static).
 *   check() · bit yozuvchi (deflate oqimlarini qo'lda yasash: stored, fixed, dynamic) · ZIP yasovchi (zlib'siz)
 */
#ifndef DOC_TESTLIB_H
#define DOC_TESTLIB_H

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>

static int total, fails;

static inline void check(int cond, const char *what)
{
    total++;
    if (!cond) { fails++; printf("XATO: %s\n", what); }
}

/* ---------- Bit yozuvchi (LSB-first, deflate tartibi) ---------- */
typedef struct { uint8_t *b; size_t cap, n; uint32_t acc; int nb; } Bw;

static inline void bw_init(Bw *w) { w->cap = 1 << 12; w->b = malloc(w->cap); w->n = 0; w->acc = 0; w->nb = 0; }
static inline void bw_byte(Bw *w, uint8_t v) { if (w->n == w->cap) { w->cap *= 2; w->b = realloc(w->b, w->cap); } w->b[w->n++] = v; }
static inline void bw_bits(Bw *w, uint32_t v, int n)            /* qiymat LSB-first */
{
    for (int i = 0; i < n; i++) {
        w->acc |= (i < 32 ? (v >> i) & 1u : 0u) << w->nb;
        if (++w->nb == 8) { bw_byte(w, (uint8_t)w->acc); w->acc = 0; w->nb = 0; }
    }
}
static inline void bw_code(Bw *w, uint32_t code, int len)       /* Huffman kodi MSB-first */
{
    for (int i = len - 1; i >= 0; i--) bw_bits(w, (code >> i) & 1u, 1);
}
static inline void bw_flush(Bw *w) { if (w->nb) { bw_byte(w, (uint8_t)w->acc); w->acc = 0; w->nb = 0; } }
static inline void bw_align(Bw *w) { bw_flush(w); }

static const int T_LBASE[29] = { 3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31, 35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258 };
static const int T_LEXT[29] = { 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0 };
static const int T_DBASE[30] = { 1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193, 257, 385, 513, 769, 1025, 1537, 2049, 3073,
                                 4097, 6145, 8193, 12289, 16385, 24577 };
static const int T_DEXT[30] = { 0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13 };

/* Qat'iy (fixed) Huffman: literal/uzunlik belgisi */
static inline void fx_sym(Bw *w, int s)
{
    if (s < 144) bw_code(w, 0x30u + (unsigned)s, 8);
    else if (s < 256) bw_code(w, 0x190u + (unsigned)(s - 144), 9);
    else if (s < 280) bw_code(w, (unsigned)(s - 256), 7);
    else bw_code(w, 0xC0u + (unsigned)(s - 280), 8);
}
static inline int len_sym(int len) { int s = 28; if (len == 258) return 28; while (T_LBASE[s] > len) s--; return s; }
static inline int dist_sym(int d) { int s = 29; while (T_DBASE[s] > d) s--; return s; }
static inline void fx_match(Bw *w, int len, int dist)
{
    int ls = len_sym(len), ds = dist_sym(dist);
    fx_sym(w, 257 + ls);
    bw_bits(w, (uint32_t)(len - T_LBASE[ls]), T_LEXT[ls]);
    bw_code(w, (uint32_t)ds, 5);
    bw_bits(w, (uint32_t)(dist - T_DBASE[ds]), T_DEXT[ds]);
}
static inline void fx_header(Bw *w, int last) { bw_bits(w, (uint32_t)last, 1); bw_bits(w, 1, 2); }

/* Butun ma'lumot — bitta qat'iy blok, faqat literallar */
static inline uint8_t *deflate_fixed(const uint8_t *d, size_t n, size_t *outn)
{
    Bw w;
    bw_init(&w);
    fx_header(&w, 1);
    for (size_t i = 0; i < n; i++) fx_sym(&w, d[i]);
    fx_sym(&w, 256);
    bw_flush(&w);
    *outn = w.n;
    return w.b;
}

/* Kanonik kodlar uzunliklardan (RFC 1951 3.2.2) */
static inline void canon(const int *len, int n, uint32_t *code)
{
    int bl[16] = { 0 };
    uint32_t next[16];
    for (int i = 0; i < n; i++) bl[len[i]]++;
    bl[0] = 0;
    uint32_t c = 0;
    for (int b = 1; b < 16; b++) { c = (c + (uint32_t)bl[b - 1]) << 1; next[b] = c; }
    for (int i = 0; i < n; i++) code[i] = len[i] ? next[len[i]]++ : 0;
}

/* Dinamik blok sarlavhasi: kod-uzunlik kodi clen[19] (belgi tartibida), uzunliklar faqat 0..15 belgilar bilan (takrorsiz).
 * nlen/ndist — sarlavhadagi soni (rad holatlari uchun > 286/30 ham yoziladi). */
static inline void dyn_header(Bw *w, int last, const int *clen, const int *lens, int nlen, int ndist)
{
    static const int ORDER[19] = { 16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15 };
    uint32_t cc[19];
    canon(clen, 19, cc);
    bw_bits(w, (uint32_t)last, 1); bw_bits(w, 2, 2);
    bw_bits(w, (uint32_t)(nlen - 257), 5); bw_bits(w, (uint32_t)(ndist - 1), 5); bw_bits(w, 15, 4);
    for (int i = 0; i < 19; i++) bw_bits(w, (uint32_t)clen[ORDER[i]], 3);
    for (int i = 0; i < nlen + ndist; i++) bw_code(w, cc[lens[i]], clen[lens[i]]);
}

/* ---------- ZIP yasovchi (test) ---------- */
typedef struct {
    const char *name; size_t name_len;   /* name_len 0 → strlen */
    const uint8_t *data; size_t len;     /* yechilgan */
    int method;                          /* 0 stored, 8 — deflate_fixed */
    unsigned flags;                      /* qo'shimcha bayroqlar (bit 3 — data descriptor) */
    int zip64;                           /* markaziy katalogda ZIP64 extra (o'lchamlar 0xFFFFFFFF) */
    const uint8_t *raw; size_t rawlen;   /* siqilgan baytlar qo'lda (method 8 bilan) */
    uint32_t usize_override; int has_override;
    uint32_t crc_xor;                    /* CRC ni buzish */
} Ze;

typedef struct { uint8_t *b; size_t n, cap; } Buf;
static inline void bf_put(Buf *b, const void *p, size_t n)
{
    while (b->n + n > b->cap) { b->cap = b->cap ? b->cap * 2 : 4096; b->b = realloc(b->b, b->cap); }
    memcpy(b->b + b->n, p, n); b->n += n;
}
static inline void bf_16(Buf *b, unsigned v) { uint8_t t[2] = { (uint8_t)v, (uint8_t)(v >> 8) }; bf_put(b, t, 2); }
static inline void bf_32(Buf *b, uint32_t v) { bf_16(b, v & 0xFFFF); bf_16(b, v >> 16); }
static inline void bf_64(Buf *b, uint64_t v) { bf_32(b, (uint32_t)v); bf_32(b, (uint32_t)(v >> 32)); }

static inline uint32_t t_crc(const uint8_t *p, size_t n)
{
    uint32_t c = 0xFFFFFFFFu;
    for (size_t i = 0; i < n; i++) { c ^= p[i]; for (int k = 0; k < 8; k++) c = c & 1 ? 0xEDB88320u ^ (c >> 1) : c >> 1; }
    return ~c;
}

/* Arxiv: comment — EOCD izohi (clen bayt). Qaytaradi malloc bufer */
static inline uint8_t *zip_build(Ze *e, int n, const uint8_t *comment, size_t clen, size_t *outn)
{
    Buf b = { 0, 0, 0 };
    uint32_t *off = calloc((size_t)n + 1, 4), *cs = calloc((size_t)n + 1, 4), *crc = calloc((size_t)n + 1, 4);
    for (int i = 0; i < n; i++) {
        Ze *z = &e[i];
        size_t nl = z->name_len ? z->name_len : strlen(z->name);
        uint8_t *cd = NULL; size_t cn = z->len;
        if (z->raw) { cd = (uint8_t *)z->raw; cn = z->rawlen; }
        else if (z->method == 8) cd = deflate_fixed(z->data, z->len, &cn);
        crc[i] = t_crc(z->data, z->len) ^ z->crc_xor;
        cs[i] = (uint32_t)cn;
        off[i] = (uint32_t)b.n;
        int dd = (z->flags & 8) != 0;
        bf_32(&b, 0x04034b50u); bf_16(&b, 20); bf_16(&b, z->flags); bf_16(&b, (unsigned)z->method); bf_16(&b, 0x6000); bf_16(&b, 0x5B5E);
        bf_32(&b, dd ? 0 : crc[i]); bf_32(&b, dd ? 0 : (uint32_t)cn);
        bf_32(&b, dd ? 0 : (z->has_override ? z->usize_override : (uint32_t)z->len));
        bf_16(&b, (unsigned)nl); bf_16(&b, 0);
        bf_put(&b, z->name, nl);
        bf_put(&b, z->method == 8 || z->raw ? cd : z->data, cn);
        if (dd) { bf_32(&b, 0x08074b50u); bf_32(&b, crc[i]); bf_32(&b, (uint32_t)cn); bf_32(&b, (uint32_t)z->len); }
        if (cd && !z->raw) free(cd);
    }
    size_t cdo = b.n;
    for (int i = 0; i < n; i++) {
        Ze *z = &e[i];
        size_t nl = z->name_len ? z->name_len : strlen(z->name);
        uint32_t us = z->has_override ? z->usize_override : (uint32_t)z->len;
        bf_32(&b, 0x02014b50u); bf_16(&b, 0x031E); bf_16(&b, 20); bf_16(&b, z->flags); bf_16(&b, (unsigned)z->method);
        bf_16(&b, 0x6000); bf_16(&b, 0x5B5E); bf_32(&b, crc[i]);
        bf_32(&b, z->zip64 ? 0xFFFFFFFFu : cs[i]); bf_32(&b, z->zip64 ? 0xFFFFFFFFu : us);
        bf_16(&b, (unsigned)nl); bf_16(&b, z->zip64 ? 20 : 0); bf_16(&b, 0); bf_16(&b, 0); bf_16(&b, 0); bf_32(&b, 0x81A40000u);
        bf_32(&b, off[i]);
        bf_put(&b, z->name, nl);
        if (z->zip64) { bf_16(&b, 1); bf_16(&b, 16); bf_64(&b, us); bf_64(&b, cs[i]); }
    }
    size_t cde = b.n;
    bf_32(&b, 0x06054b50u); bf_16(&b, 0); bf_16(&b, 0); bf_16(&b, (unsigned)n); bf_16(&b, (unsigned)n);
    bf_32(&b, (uint32_t)(cde - cdo)); bf_32(&b, (uint32_t)cdo); bf_16(&b, (unsigned)clen);
    if (clen) bf_put(&b, comment, clen);
    free(off); free(cs); free(crc);
    *outn = b.n;
    return b.b;
}

static inline void put32(uint8_t *p, uint32_t v) { p[0] = (uint8_t)v; p[1] = (uint8_t)(v >> 8); p[2] = (uint8_t)(v >> 16); p[3] = (uint8_t)(v >> 24); }
static inline void put16(uint8_t *p, unsigned v) { p[0] = (uint8_t)v; p[1] = (uint8_t)(v >> 8); }
static inline uint32_t get32(const uint8_t *p) { return p[0] | (uint32_t)p[1] << 8 | (uint32_t)p[2] << 16 | (uint32_t)p[3] << 24; }

/* EOCD ofseti (izohsiz arxivda — oxirgi 22 bayt) */
static inline size_t eocd_of(const uint8_t *z, size_t n) { size_t p = n - 22; while (get32(z + p) != 0x06054b50u) p--; return p; }
static inline size_t cd_of(const uint8_t *z, size_t n) { return get32(z + eocd_of(z, n) + 16); }

#endif
