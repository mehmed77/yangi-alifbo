/*
 * .docx qism qayta yozuvchi + paragraf xaritasi (W-025, 3-bosqich). .xlsx turlari — 3b (W-029), hozir OX_EKIND.
 * O'girish faqat engine_text16 orqali (QAT'IY 8); harf qoidasi bu yerda yozilmaydi.
 */
#ifndef YANGI_ALIFBO_OOXML_H
#define YANGI_ALIFBO_OOXML_H

#include <stddef.h>
#include <stdint.h>
#include "engine.h"

enum { OX_DOCX_STORY = 1 /* document/header/footer/footnotes/endnotes/comments */,
       OX_XLSX_SST, OX_XLSX_SHEET /* faqat c[t=inlineStr]/is */, OX_XLSX_COMMENTS };
/* Xatolar: XS_* (xmlscan.h, manfiy) yoki quyidagilar */
enum { OX_OK = 0, OX_ESTRICT = -20 /* ildiz boshqa URI'da (Strict OOXML) */, OX_ENOMEM = -21, OX_ESTRUCT = -22 /* w:t ichida element */,
       OX_EKIND = -23 /* qo'llanmaydigan qism turi */ };

/* field_skipped — yopilmagan maydon (fldChar begin, separate/end yo'q) kodi deb o'tkazilgan w:t tugunlari; paragraf oxirida
 * maydon holati tiklanadi, keyingi paragraflar o'giriladi (2-aylanish, tester PAST-7) */
typedef struct { uint32_t words_changed, chunks_skipped, nodes_changed, paragraphs, field_skipped; } OxStats;
typedef struct { size_t off, len; size_t rep_off, rep_len; } OxEdit;   /* asl [off, off+len) → natija [rep_off, rep_off+rep_len) */

/* Bo'lak (paragraf ichidagi bitta matn tuguni yoki joy egallovchi). node == -1 — joy egallovchi (tab/br/obyekt), u hech qachon yozilmaydi */
typedef struct { const u16char *s; size_t n; int node; } OxPiece;

/* Paragraf xaritasi: *out — bitta bufer (sig'imi 2·Σn + 1 birlik; dc_wipe_free(*out, (2·Σn + 1)·2)), unda bo'laklarning yangi
 * matnlari bo'lak tartibida ketma-ket; out_n[i] — i-bo'lak yangi matni uzunligi (joy egallovchi — 0). Kafolat (M7):
 *   concat(yangi) == engine_text16(concat(eski), eflags), o'tkazilgan bo'laklar (chunks_skipped) bundan mustasno — ular aynan eski.
 * st (NULL bo'lmasa) — words_changed, chunks_skipped qo'shiladi. */
int ox_redistribute(const OxPiece *in, size_t k, unsigned eflags, u16char **out, size_t *out_n, OxStats *st);

/* Bitta XML qism: tahrirlar ro'yxati (o'sish tartibida) + natija; o'zgarish yo'q → *out NULL, *outlen 0, *nedits 0.
 * *out — dc_wipe_free(*out, *outlen); *edits (NULL bo'lmasa) — dc_wipe_free(*edits, *nedits · sizeof(OxEdit)). */
int ox_convert_part(int kind, const uint8_t *xml, size_t n, unsigned eflags,
                    uint8_t **out, size_t *outlen, OxEdit **edits, size_t *nedits, OxStats *st);

#endif
