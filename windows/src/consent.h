/*
 * Yangi Alifbo — birinchi ishga tushishdagi rozilik qarori (W-006, W-008).
 * Sof mantiq (windows.h siz) — Linux gcc'da testlanadi (tests/test_consent.c).
 * "Roziman" bosilmaguncha (yoki settings.ini da Consent >= CONSENT_VERSION bo'lmaguncha) hook o'rnatilmaydi.
 */
#ifndef YANGI_ALIFBO_CONSENT_H
#define YANGI_ALIFBO_CONSENT_H

#define CONSENT_VERSION 2          /* matn MA'NOSI kengaysa (yangi ma'lumot, yangi maqsad) +1; imlo/uslub — yo'q.
                                      2 — W-021: belgilangan matnni o'girish bandi (Ctrl+Shift+Y) */

typedef enum {
    CONSENT_NOT_ASKED = 0,         /* oyna hali ko'rsatilmagan */
    CONSENT_ACCEPTED,              /* "Roziman" */
    CONSENT_DECLINED,              /* "Çiqiş", Esc, X — foydalanuvchi o'zi rad etdi */
    CONSENT_CLOSED                 /* oyna tashqaridan yopildi (installer CMD_EXIT, WM_QUIT, DialogBox xatosi = -1) */
} ConsentAnswer;

typedef struct {
    int ask;                       /* oynani ko'rsatish kerak */
    int start_hooks;               /* app_start() chaqirilsin */
    int store_version;             /* 0 = yozilmaydi; aks holda settings.ini [main] Consent=<qiymat> */
    int remove_autostart;          /* HKCU\Run qiymatini o'chirish (faqat DECLINED) */
    int exit_app;                  /* jarayon tugasin */
} ConsentPlan;

ConsentPlan consent_plan(int stored_version, ConsentAnswer answer);

#endif
