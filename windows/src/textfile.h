/*
 * .txt kodirovkasi va o'girish (W-026, 3-bosqich): aniqlash fail-closed, natija UTF-8 (BOM — manbaga qarab).
 * IsTextUnicode/MultiByteToWideChar ishlatilmaydi — o'z jadvalimiz, Linux'da test qilinadi.
 */
#ifndef YANGI_ALIFBO_TEXTFILE_H
#define YANGI_ALIFBO_TEXTFILE_H

#include <stddef.h>
#include <stdint.h>
#include "engine.h"

enum { TF_UTF8 = 1, TF_UTF8_BOM, TF_UTF16LE_BOM, TF_UTF16BE_BOM, TF_UTF16LE, TF_UTF16BE, TF_CP1251 };
enum { TF_EUNKNOWN = -1 /* aniqlanmadi */, TF_EUTF32 = -2, TF_EMIXED = -3 /* buzuq UTF-8 + yaroqli ketma-ketliklar */, TF_ECP1251_98 = -4,
       TF_ENOMEM = -5, TF_ETOOBIG = -6 };
#define TF_FILE_MAX (64u << 20)
/* Yarim buzilgan UTF-8 chegarasi: yaroqli ko'p baytli ketma-ketliklar × K ≥ yaroqsiz yuqori baytlar → TF_EMIXED (rad).
 * Korpus o'lchovi (measure_cp1251.c, 2026-10-30) — TESTING.md */
#define TF_MIX_K 1u

int tf_detect(const uint8_t *p, size_t n);                                   /* kodirovka yoki TF_E* */
/* *out — dc_wipe_free(*out, (*outn ? *outn : 1) · 2); BOM chiqishga kirmaydi */
int tf_decode(const uint8_t *p, size_t n, int enc, u16char **out, size_t *outn);
/* OK → 0: *out — dc_wipe_free(*out, *outn); words_changed — o'zgargan bo'laklar (bo'shliq bilan ajratilgan) soni */
int tf_convert(const uint8_t *p, size_t n, unsigned eflags, uint8_t **out, size_t *outn, int *enc, uint32_t *words_changed);
extern const uint16_t tf_cp1251[128];                                        /* 0x80..0xFF → Unicode, 0x98 = 0xFFFF */

#endif
