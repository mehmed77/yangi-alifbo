/* Rozilik qarori: saqlangan versiya + foydalanuvchi javobi -> nima qilish kerak. */
#include "consent.h"

ConsentPlan consent_plan(int stored_version, ConsentAnswer answer)
{
    ConsentPlan p = {0, 0, 0, 0, 0};
    switch (answer) {
    case CONSENT_NOT_ASKED:
        /* Kelajakdagi kattaroq versiya ham "rozi" hisoblanadi (>=) */
        if (stored_version >= CONSENT_VERSION) p.start_hooks = 1;
        else p.ask = 1;
        break;
    case CONSENT_ACCEPTED:
        p.start_hooks = 1;
        p.store_version = CONSENT_VERSION;
        break;
    case CONSENT_DECLINED:
        /* Foydalanuvchi o'zi rad etdi — login'da qayta-qayta so'ramaslik uchun Run ham o'chadi (W-008) */
        p.exit_app = 1;
        p.remove_autostart = 1;
        break;
    default:
        /* CONSENT_CLOSED va noma'lum qiymat: fail-closed — hech narsa yozilmaydi/o'chirilmaydi
           (installer yangilash paytida Run kalitini buzmaslik uchun) */
        p.exit_app = 1;
        break;
    }
    return p;
}
