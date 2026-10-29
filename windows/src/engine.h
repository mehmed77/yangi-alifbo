/*
 * Yangi Alifbo — konvertatsiya yadrosi (platformaga bog'liq emas).
 *
 * Foydalanuvchi odatdagidek yozadi:  sh -> ş, ch -> ç, o' -> ö, g' -> ğ
 * Konvertatsiyadan keyin darhol Backspace bosilsa, asl ikki belgi qaytariladi
 * (masalan inglizcha "show" yozish uchun).
 */
#ifndef YANGI_ALIFBO_ENGINE_H
#define YANGI_ALIFBO_ENGINE_H

typedef unsigned int u32char;

typedef struct {
    u32char hist[64];      /* kursordan oldingi, foydalanuvchi yozgan belgilar */
    int     hlen;          /* 0 = kursordan oldingi belgi noma'lum */
    int     can_undo;      /* oxirgi amal konvertatsiya bo'lganmi */
    u32char undo_text[2];  /* bekor qilinganda qaytariladigan asl belgilar */
    int     backspace_undo;/* sozlama: Backspace bilan bekor qilish */
} Engine;

typedef struct {
    int     consume;       /* 1 = bosilgan tugmani yutib yuborish */
    int     backspaces;    /* nechta belgini o'chirish kerak */
    int     outlen;        /* nechta belgi yozish kerak */
    u32char out[2];
} Action;

void   engine_init(Engine *e);
void   engine_reset(Engine *e);                  /* kursor ko'chdi, fokus o'zgardi va h.k. */
Action engine_char(Engine *e, u32char ch);       /* foydalanuvchi bitta belgi yozdi */
Action engine_backspace(Engine *e);              /* foydalanuvchi Backspace bosdi */

/* Butun matnni o'girish (bufer/hujjat konvertori uchun). dst kamida src uzunligicha bo'lsin. */
int    engine_convert_text(const u32char *src, int n, u32char *dst);

/* ---------- Butun matn → yangi alifbo (1-bosqich, W-015): UTF-16 yadro + UTF-8 o'ram ---------- */
#include <stddef.h>
#include <stdint.h>

typedef uint16_t u16char;              /* UTF-16 kod birligi = Win32 WCHAR = Java char (C "keng belgi" turi EMAS — Linux'da 32 bit) */

#define ENGINE_TUTUQ        0x0001u    /* so'z ichidagi apostrof → ʼ (U+02BC) = Transliterator.convert(s, true) */
#define ENGINE_UTF8_STRICT  0x0100u    /* noto'g'ri UTF-8 / yolg'iz surrogat → xato (aks holda U+FFFD) */
#define ENGINE_TEXT_ERR     ((size_t)-1)
#define ENGINE_TEXT_NMAX    (SIZE_MAX / 3u)          /* n chegarasi: kerakli uzunlik size_t ga sig'adi */
#define ENGINE_TEXT16_MAX(n)    ((size_t)(n) * 2u)   /* engine_text16: chiqish ≤ 2n birlik (ё ю я е ц → 2) */
#define ENGINE_U16_FROM8_MAX(n) ((size_t)(n))        /* UTF-8 n bayt → ≤ n birlik */
#define ENGINE_U8_FROM16_MAX(n) ((size_t)(n) * 3u)   /* UTF-16 n birlik → ≤ 3n bayt */
#define ENGINE_TEXT8_MAX(n)     ((size_t)(n) * 3u)   /* engine_text8: ≤ 3n bayt (U+FFFD almashtirish bilan) */

enum { ENGINE_OK = 0, ENGINE_EARG = -1, ENGINE_EUTF = -2, ENGINE_ENOMEM = -3, ENGINE_ESPACE = -4 };

/* Butun matn → yangi alifbo (= Transliterator.convert(s, flags & ENGINE_TUTUQ)): kirill, eski lotin, aralash; URL/email
 * (://, @, www.) tegilmaydi. Win32 uslubi: har doim KERAKLI uzunlikni (birlik) qaytaradi; dst ga ko'pi bilan cap birlik
 * yoziladi; qaytgan qiymat > cap bo'lsa — dst to'liq emas, ishlatilmaydi. dst == NULL faqat cap == 0 bilan.
 * src va dst ustma-ust tushmasin. NUL — oddiy belgi (uzunlik n bilan). Yolg'iz surrogat o'zgarishsiz o'tadi.
 * Xato (src == NULL && n > 0, dst == NULL && cap > 0, n > ENGINE_TEXT_NMAX, ENGINE_TUTUQ dan boshqa bayroq) → ENGINE_TEXT_ERR. */
size_t engine_text16(const u16char *src, size_t n, u16char *dst, size_t cap, unsigned flags);

/* UTF-8 ↔ UTF-16 (o'z kodimiz, platformaga bog'liq emas). *need — kerakli uzunlik (doim, xato bo'lmasa; xatoda 0).
 * Qaytaradi: ENGINE_OK; dst != NULL va cap < *need → ENGINE_ESPACE (dst to'liq emas); ENGINE_EUTF — faqat STRICT da,
 * *err_pos = birinchi noto'g'ri ketma-ketlik boshi (to8: birlik) o'rni. err_pos (NULL bo'lmasa) xatosiz matnda ENGINE_TEXT_ERR,
 * almashtirish rejimida — birinchi almashtirilgan joy. Almashtirish: har "maximal subpart" → bitta U+FFFD. BOM tegilmaydi.
 * need == NULL, noma'lum bayroq (faqat ENGINE_UTF8_STRICT), NULL/cap qoidasi buzilsa, n > ENGINE_TEXT_NMAX → ENGINE_EARG. */
int engine_utf8_to16(const char *src, size_t n, u16char *dst, size_t cap, unsigned flags, size_t *need, size_t *err_pos);
int engine_utf16_to8(const u16char *src, size_t n, char *dst, size_t cap, unsigned flags, size_t *need, size_t *err_pos);

/* UTF-8 o'ram: decode → engine_text16 → encode (ichida 2 ta malloc, oxirida free). Bayroqlar ENGINE_TUTUQ | ENGINE_UTF8_STRICT.
 * Kodlar yuqoridagidek + ENGINE_ENOMEM; err_pos — kirish baytidagi o'rin. */
int engine_text8(const char *src, size_t n, char *dst, size_t cap, unsigned flags, size_t *need, size_t *err_pos);

/* Diagnostika va test uchun (JDK 21 semantikasi): bit0 isLetter · bit1 isUpperCase · bit2 isLowerCase · bit3 isWhitespace */
unsigned engine_uni_props(u16char c);
/* Character.toLowerCase(c), agar natija nishon to'plamda (CYR ∪ VOWELS ∪ "ъь'") bo'lsa; aks holda 0xFFFF */
unsigned engine_uni_lower_t(u16char c);

#endif
