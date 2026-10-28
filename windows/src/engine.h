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

#endif
