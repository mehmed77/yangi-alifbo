/*
 * Yangi Alifbo — belgilangan matnni o'girish (2-bosqich, W-018): sof mantiq (windows.h siz).
 * Linux gcc'da testlanadi (tests/test_seltext.c). UIA, klaviatura in'yeksiyasi va oqimlar — main.c da.
 *
 * Reja: engine_text16 natijasi bilan asl matn solishtiriladi va faqat o'zgargan "qator-bo'laklar" (segmentlar) yoziladi.
 * Qattiq belgi (CR, LF, TAB, boshqaruv belgilari, surrogat…) hech qachon yozilmaydi.
 */
#ifndef YANGI_ALIFBO_SELTEXT_H
#define YANGI_ALIFBO_SELTEXT_H

#include "engine.h"

#define SEL_READ_MAX   65536u   /* o'qish chegarasi (UTF-16 birlik); main.c SEL_READ_MAX + 1 so'raydi — oshsa rad */
#define SEL_WRITE_MAX  8192u    /* jami yoziladigan birliklar chegarasi; oshsa — hech narsa yozilmaydi */
#define SEL_SEG_MAX    256u     /* segmentlar chegarasi (≈ o'zgargan qatorlar); oshsa — rad */
#define SEL_CHUNK      256u     /* bitta yuborishdagi birliklar (oraliqda foreground/bekor tekshiruvi) */
/* Raqamlar boshlang'ich; qo'lda o'lchov (Q8) natijasida faqat shu yerda va journal izohi bilan o'zgaradi */

/* Hech qachon yozilmaydigan "qattiq" belgi: < 0x20, 0x7F, U+0085, U+2028, U+2029, U+FFFC, istalgan surrogat (D800–DFFF) */
int sel_is_hard(u16char c);
/* "Yumshoq" ajratuvchi (so'z chegarasi): engine_uni_props(c) & 8 (JDK isWhitespace) yoki U+00A0/U+2007/U+202F — va qattiq emas */
int sel_is_soft(u16char c);

typedef struct { size_t src_off, src_len, dst_off, dst_len; } SelSeg;   /* src/dst ichidagi ofsetlar (UTF-16 birlik) */

typedef struct {
    u16char *dst;  size_t dst_len;    /* engine_text16(src, 0 bayroq) natijasi (malloc, ENGINE_TEXT16_MAX) */
    SelSeg  *seg;  size_t nseg;       /* src_off bo'yicha o'sish tartibida; oxirgidan birinchiga qo'llanadi */
    size_t   typed;                   /* Σ dst_len */
} SelPlan;

enum { SEL_OK = 0, SEL_NOCHANGE = 1, SEL_EARG = -1, SEL_ETOOLONG = -2, SEL_ETOOMANY = -3, SEL_ESHAPE = -4, SEL_ENOMEM = -5 };

/* n > SEL_READ_MAX → ETOOLONG; dst == src → NOCHANGE (seg yo'q). OK dan boshqa har natijada p nollangan (bo'shatish shart emas).
 * ESHAPE: qattiq belgilar ketma-ketligi o'zgardi yoki butun run bo'sh natijaga aylandi (masalan yolg'iz "ь") — hech narsa yozilmaydi. */
int  sel_plan(const u16char *src, size_t n, SelPlan *p);
void sel_plan_free(SelPlan *p);                            /* dst va seg: sel_wipe, keyin free; p nollanadi */
void sel_wipe(void *p, size_t bytes);                      /* volatile sikl — kompilyator olib tashlamaydi (Linux'da ham) */
size_t sel_cp_offset(const u16char *s, size_t u16off);     /* 2-model: kod nuqtalari soni (surrogat juft = 1) */

/* Klaviatura hodisalari — INPUT'siz (Linux testi uchun); main.c INPUT'ga 1:1 o'giradi */
typedef struct { u16char unit; unsigned char up; } SelKey;
/* 2*len hodisa: har birlik uchun down, keyin up. Qattiq belgi yoki surrogat bo'lsa → 0 (hech narsa yozilmaydi) */
size_t sel_keys(const u16char *s, size_t len, SelKey *out, size_t cap);

/* Tugma satri (settings.ini ConvertHotkey) */
#define SEL_HK_DEFAULT "Ctrl+Shift+Y"   /* standart (W-020) — yagona joy; main.c L"" SEL_HK_DEFAULT bilan oladi */
#define SEL_MOD_ALT   0x1u     /* = MOD_ALT     (main.c da #if tekshiruvi) */
#define SEL_MOD_CTRL  0x2u     /* = MOD_CONTROL */
#define SEL_MOD_SHIFT 0x4u     /* = MOD_SHIFT   */
typedef struct { unsigned mods; unsigned vk; } SelHotkey;   /* vk: 'A'..'Z', '0'..'9', 0x70..0x87 (F1..F24, F12=0x7B rad) */
enum { SEL_HK_OK = 0, SEL_HK_OFF = 1, SEL_HK_BAD = -1 };
/* OK bo'lmasa *out o'zgarmaydi */
int    sel_hotkey_parse(const u16char *s, size_t n, SelHotkey *out);
/* "Ctrl+Alt+Shift+Y" tartibida; qaytaradi: yozilgan bayt (NUL'siz), joy yetmasa yoki tugma noto'g'ri — 0 */
size_t sel_hotkey_format(SelHotkey hk, char *utf8, size_t cap);

/* Qaror: o'qishdan OLDIN (fail-closed tartib) — UIA'siz soxta faktlar bilan test qilinadi */
typedef struct {
    int fg_none, fg_blocked;          /* foreground yo'q; process_blocked (elevated yoki ExcludeApps) */
    int win32_password, watcher_password;   /* ES_PASSWORD; g_inPassword */
    int uia_failed, pid_mismatch;     /* UIA yaratilmadi/timeout; fokus elementi boshqa jarayonda */
    int focus_password, no_pattern, pattern_password, no_text_selection;   /* IsPassword ×2; TextPattern yo'q; SupportedTextSelection=None */
    int sel_count;                    /* GetSelection uzunligi (NULL → 0); bo'sh oraliq → 0 */
    int is_excel;                     /* jarayon nomi excel.exe (faqat xabar matni uchun) */
} SelFacts;
enum { SEL_GO = 0, SEL_M_BLOCKED, SEL_M_PASSWORD, SEL_M_NOUIA, SEL_M_CHANGED, SEL_M_NOTEXT, SEL_M_NOSEL, SEL_M_EXCEL,
       SEL_M_MULTI, SEL_M_TOOLONG, SEL_M_TOOMANY, SEL_M_MODS, SEL_M_TIMEOUT, SEL_M_NOCHANGE, SEL_M_PARTIAL,
       SEL_M_HK_BUSY, SEL_M_HK_BAD, SEL_M_SHAPE, SEL_M_NOTWRITTEN, SEL_M__COUNT };
int sel_decide(const SelFacts *f);               /* birinchi to'siq kodi yoki SEL_GO; tartib: blocked > password > nouia >
                                                    changed > notext > nosel/excel > multi */
/* sel_plan natijasi → xabar kodi: OK → SEL_GO, NOCHANGE → M_NOCHANGE, ETOOMANY → M_TOOMANY, ESHAPE → M_SHAPE
   (böş qator hosil böladi), qolganlari (ETOOLONG, ENOMEM, EARG) → M_TOOLONG */
int sel_plan_message(int rc);
/* 11-qadam tasdig'i: yozilgan birlik ilova tomonidan qabul qilinganmi — aynan teng yoki ilovaning o'z "aqlli qo'shtirnog'i"
   (Word AutoCorrect: ' → ’ ‘, " → ” “). O'qish/tanlov tekshiruvlarida ishlatilmaydi (u yerda — aynan teng). */
int sel_typed_eq(u16char got, u16char want);
/* 10-qadam: Word avtomatik ro'yxat raqami — segment oralig'i matni oldidagi text[off - q, off): q ≤ SEL_LABEL_MAX, q ≤ off,
   qator ajratuvchisiz (qattiq belgi yo'q, TAB ruxsat). q = 0 — doim to'g'ri. text == NULL (q > 0) → 0. */
#define SEL_LABEL_MAX  16u
int sel_label_ok(const u16char *text, size_t off, size_t q);
/* Yakuniy xabar kodi: SEL_M_PARTIAL va hech bir belgi yuborilmagan (wrote == 0) → SEL_M_NOTWRITTEN ("matn özgartirilmadi");
   boshqa kodlar o'zgarmaydi. Yuborish boshlangan bo'lsa (hatto tasdiqlanmagan bo'lsa ham) — PARTIAL qoladi (Ctrl+Z kerak). */
int sel_finish(int code, int wrote);

/* Ish paytidagi jismoniy tugma (kb_proc): 1 — o'girish bekor qilinsin. Modifikator bekor qilmaydi; *hk_held — tugma (hk_vk)
   hali qöyib yuborilmagan: uning avtomatik takror KEYDOWN'i bekor qilmaydi; KEYUP *hk_held ni 0 qiladi, keyingi KEYDOWN —
   yangi bosiş (bekor). Boşqa har qanday tugma bekor qiladi. */
int sel_key_cancels(unsigned vk, int down, int modifier, unsigned hk_vk, int *hk_held);
const char *sel_message(int code);               /* UTF-8, yangi alifbo; {hk} va %u — o'rinbosarlar; SEL_GO va noma'lum → "" */
/* Xabarni to'ldiradi: {hk} → hk (NULL → ""), birinchi %u → done, ikkinchisi → total. Foydalanuvchi matni HECH QACHON
 * qo'shilmaydi (faqat tugma nomi va sonlar). Qaytaradi: yozilgan bayt (NUL'siz); joy yetmasa — 0 (out[0] = 0). */
size_t sel_message_fill(int code, const char *hk, unsigned done, unsigned total, char *out, size_t cap);

#endif
