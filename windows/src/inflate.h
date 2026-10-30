/*
 * RFC 1951 inflate (raw deflate) va CRC-32 — hujjat konvertori uchun o'z kodimiz (W-023, 3-bosqich).
 * Ma'lumotnoma — puff.c (ko'chirilmagan). Global holat yo'q, malloc yo'q (stek ≈ 2 KB), qayta kiriluvchan.
 */
#ifndef YANGI_ALIFBO_INFLATE_H
#define YANGI_ALIFBO_INFLATE_H

#include <stddef.h>
#include <stdint.h>

enum { INF_OK = 0, INF_EDATA = -1 /* buzuq oqim */, INF_EOUT = -2 /* chiqish cap dan oshadi */, INF_EIN = -3 /* kirish tugadi */ };

/* Raw deflate (zlib/gzip sarlavhasiz). out ga ko'pi bilan cap bayt; *outlen — yozilgan, *inused — ishlatilgan kirish (bayt).
 * Har qadamda: kirish chegarasi, chiqish chegarasi, masofa ≤ yozilgan, uzunlik/masofa kodlari 286/287/30/31 rad,
 * ortiqcha to'la (over-subscribed) jadval rad, to'liq bo'lmagan — faqat bitta 1-bitli kod (zlib/puff qoidasi),
 * stored blok LEN == ~NLEN. Xatolar tartibi zlib bilan bir xil (differensial test — tests/fuzz_doc.c). */
int inf_raw(const uint8_t *in, size_t inlen, uint8_t *out, size_t cap, size_t *outlen, size_t *inused);

/* IEEE 802.3 CRC-32 (zip): crc = zc_crc32(0, p, n); davom ettirish — oldingi qiymat bilan */
uint32_t zc_crc32(uint32_t crc, const uint8_t *p, size_t n);

#endif
