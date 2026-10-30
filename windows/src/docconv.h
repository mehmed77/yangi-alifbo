/*
 * Hujjat konvertori — jarayon, nomlash, argumentlar, hisobot, xabarlar (sof, W-024…W-027, 3-bosqich).
 * Fayl tizimi va oyna — src/convert.c. Hisobot va xabarlarda faqat sonlar: foydalanuvchi matni hech qachon.
 */
#ifndef YANGI_ALIFBO_DOCCONV_H
#define YANGI_ALIFBO_DOCCONV_H

#include <stddef.h>
#include <stdint.h>
#include "engine.h"

enum { DC_TXT = 1, DC_DOCX, DC_XLSX };
enum { DC_OK = 0, DC_NOCHANGE = 1, DC_E = -1 /* sabab — DcReport.reason */ };
enum { DC_R_NONE = 0, DC_R_KIND /* .doc .xls .rtf .odt .docm .dotx … */, DC_R_CFB /* .doc/.xls yoki parolli */, DC_R_NOTZIP, DC_R_CORRUPT,
       DC_R_ENCRYPTED, DC_R_METHOD, DC_R_DUP, DC_R_TOOBIG, DC_R_CRC, DC_R_STRUCT, DC_R_STRICT, DC_R_DTD, DC_R_XMLENC, DC_R_XML,
       DC_R_TXTENC, DC_R_TXTMIXED, DC_R_UTF32, DC_R_BUSY, DC_R_CLOUD, DC_R_NETWORK, DC_R_REPARSE, DC_R_PATH, DC_R_NAMES,
       DC_R_WRITE, DC_R_NOMEM, DC_R_CANCEL, DC_R_NOTFOUND, DC_R__COUNT };

#define DC_SKIP_THREADED 0x1u   /* o'tkazilgan qismlar bitlari (fayl baribir yoziladi) */
#define DC_SKIP_CHART    0x2u
#define DC_SKIP_EMBED    0x4u
#define DC_SKIP_FIELD    0x8u   /* yopilmagan maydon kodi deb o'tkazilgan matn (ox field_skipped) */

typedef struct { int reason; int txt_enc; uint32_t words_changed, chunks_skipped, parts_converted, skip_bits; } DcReport;

int  dc_kind(const u16char *name, size_t n);                  /* kengaytma (registrga befarq): .txt .docx (.xlsx — 3b); boshqasi 0 */
/* in — butun fayl. DC_OK: *out — natija (dc_wipe_free(*out, *outn)); DC_NOCHANGE — natija yo'q; DC_E — r->reason */
int  dc_convert(int kind, const uint8_t *in, size_t n, unsigned eflags, uint8_t **out, size_t *outn, DcReport *r);
/* "<nom>_yangi.<ext>" (k = 1) yoki "<nom>_yangi (k).<ext>" (2 ≤ k ≤ 99); kerakli uzunlik (NULsiz), cap > uzunlik bo'lsa
 * NUL bilan yoziladi; kengaytmasiz nom, bo'sh nom yoki k ∉ 1…99 → 0 */
size_t dc_out_name(const u16char *path, size_t n, unsigned k, u16char *dst, size_t cap);
int  dc_skip_in_folder(const u16char *name, size_t n);        /* "_yangi." / "_yangi (k)." bilan tugaydigan, "~$…", ".yangi-*.tmp" */

typedef struct { int cli, recursive, tutuq; size_t nfiles; size_t first; } DcArgs;
/* argv[0] — dastur nomi. "--cli --recursive --tutuq --help" (registrga befarq); '-' bilan boshlanadigan boshqa argument → -1;
 * --help → 1; aks holda 0. Fayllar — '-' bilan boshlanmaydigan argumentlar, first — birinchisining indeksi */
int  dc_args(int argc, const u16char *const *argv, DcArgs *a);
const char *dc_message(int reason);                            /* UTF-8, yangi alifbo, foydalanuvchi matnisiz; DC_R_NONE — "Özgariş yöq" */
/* "1 234 söz özgardi · 2 söz öğirilmadi (içida obyekt bor)" — faqat sonlar; kerakli uzunlik (NULsiz), cap > uzunlik — NUL bilan */
size_t dc_report_line(const DcReport *r, char *utf8, size_t cap);
void dc_wipe_free(void *p, size_t bytes);                     /* volatile nollash + bo'shatish — yangi fayllardagi YAGONA bo'shatish */

#endif
