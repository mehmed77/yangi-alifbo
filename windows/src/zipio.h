/*
 * ZIP o'qish (Z1–Z12, fail-closed) va "nusxa + stored" yozish — hujjat konvertori (W-023, 3-bosqich).
 * Faqat xotiradagi bufer bilan ishlaydi (fayl tizimi — src/convert.c). Har xato — kod, fayl o'tkaziladi.
 */
#ifndef YANGI_ALIFBO_ZIPIO_H
#define YANGI_ALIFBO_ZIPIO_H

#include <stddef.h>
#include <stdint.h>

#define ZC_FILE_MAX     (100u << 20)   /* kirish .docx/.xlsx ≤ 100 MiB */
#define ZC_ENTRIES_MAX  10000u         /* markaziy katalog yozuvlari */
#define ZC_PART_MAX     (64u << 20)    /* yechiladigan bitta qism */
#define ZC_TOTAL_MAX    (256u << 20)   /* bitta faylda yechilgan jami (byudjet) */
#define ZC_NAME_MAX     1024u

enum { ZC_OK = 0, ZC_ENOTZIP = -1, ZC_ECFB = -2 /* OLE: .doc/.xls yoki parolli Office */, ZC_ECORRUPT = -3,
       ZC_EENCRYPTED = -4, ZC_EMETHOD = -5, ZC_EDUP = -6, ZC_ETOOBIG = -7, ZC_EMULTIDISK = -8, ZC_ECRC = -9, ZC_ENOMEM = -10 };

typedef struct {
    const uint8_t *name; uint16_t name_len;
    uint16_t flags, method, mtime, mdate, made_by, int_attr;
    uint32_t crc, ext_attr;
    uint64_t csize, usize, lho, data_off;      /* data_off — local header + nom + extra dan keyin */
} ZcEntry;

typedef struct { const uint8_t *buf; size_t len; ZcEntry *e; size_t n; size_t budget; } ZcArchive;

int  zc_open(const uint8_t *buf, size_t len, ZcArchive *a);                 /* faqat tekshiradi va katalogni o'qiydi */
int  zc_find(const ZcArchive *a, const char *name, size_t len);             /* ASCII registrga befarq (OPC); yo'q → -1 */
/* usize == e'lon qilingan, CRC tekshiriladi, byudjet yechishdan OLDIN kamayadi. *out — dc_wipe_free(*out, *outlen ? *outlen : 1) */
int  zc_extract(ZcArchive *a, size_t i, uint8_t **out, size_t *outlen);

typedef struct { const uint8_t *data; size_t len; } ZcReplace;              /* data == NULL — yozuv o'zgarmagan */
/* rep[a->n]: asl tartib va nomlar; o'zgarmagan — siqilgan baytlar aynan, o'zgargan — stored. Natija o'z zc_open'idan
 * va o'zgargan yozuvlar CRC tekshiruvidan o'tadi. *out — dc_wipe_free(*out, *outlen) */
int  zc_write(const ZcArchive *a, const ZcReplace *rep, uint8_t **out, size_t *outlen);
void zc_close(ZcArchive *a);

#endif
