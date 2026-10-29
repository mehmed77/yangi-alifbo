/* Rozilik qarorini (consent_plan) Linuxda sinash. */
#include <stdio.h>
#include "../src/consent.h"

static int fails, total;

static void expect(int cond, const char *what, int stored, int answer)
{
    total++;
    if (!cond) {
        fails++;
        printf("XATO: %s (stored=%d, answer=%d)\n", what, stored, answer);
    }
}

/* Aniq holat: kutilgan rejaning barcha maydonlari */
static void check(int stored, ConsentAnswer ans, int ask, int start, int store, int remove, int exit_)
{
    ConsentPlan p = consent_plan(stored, ans);
    expect(p.ask == ask && p.start_hooks == start && p.store_version == store
           && p.remove_autostart == remove && p.exit_app == exit_, "reja mos emas", stored, (int)ans);
}

int main(void)
{
    /*      stored  javob               ask start store remove exit */
    check(0,  CONSENT_NOT_ASKED, 1, 0, 0, 0, 0);   /* yangi profil — so'raladi */
    check(CONSENT_VERSION,     CONSENT_NOT_ASKED, 0, 1, 0, 0, 0);   /* rozi — jim ishga tushadi */
    check(CONSENT_VERSION + 1, CONSENT_NOT_ASKED, 0, 1, 0, 0, 0);   /* kelajakdagi versiya ham rozi (>=) */
    check(-1, CONSENT_NOT_ASKED, 1, 0, 0, 0, 0);   /* buzilgan qiymat — so'raladi */
    check(0,  CONSENT_ACCEPTED,  0, 1, CONSENT_VERSION, 0, 0);
    check(0,  CONSENT_DECLINED,  0, 0, 0, 1, 1);   /* rad: Run o'chadi, hech narsa yozilmaydi */
    check(0,  CONSENT_CLOSED,    0, 0, 0, 0, 1);   /* installer yopdi: hech narsa o'zgarmaydi */
    check(1,  CONSENT_ACCEPTED,  0, 1, CONSENT_VERSION, 0, 0);
    check(5,  CONSENT_CLOSED,    0, 0, 0, 0, 1);
    check(0,  (ConsentAnswer)99, 0, 0, 0, 0, 1);   /* noma'lum javob — fail-closed */

    /* Invariantlar: stored ∈ [-3..5] × barcha javoblar */
    for (int s = -3; s <= 5; s++) {
        for (int a = CONSENT_NOT_ASKED; a <= CONSENT_CLOSED; a++) {
            ConsentPlan p = consent_plan(s, (ConsentAnswer)a);
            expect(!p.start_hooks || s >= CONSENT_VERSION || a == CONSENT_ACCEPTED,
                   "start_hooks rozilik/saqlangan versiyasiz", s, a);
            expect(!p.store_version || a == CONSENT_ACCEPTED, "store_version faqat ACCEPTED da", s, a);
            expect(!p.remove_autostart || a == CONSENT_DECLINED, "remove_autostart faqat DECLINED da", s, a);
            expect(!p.ask || a == CONSENT_NOT_ASKED, "ask faqat NOT_ASKED da", s, a);
            if (a == CONSENT_NOT_ASKED)
                expect(p.ask != p.start_hooks && !p.exit_app, "NOT_ASKED: ask xor start", s, a);
            else
                expect(p.start_hooks != p.exit_app && !p.ask, "javobdan keyin start xor exit", s, a);
        }
    }

    printf("%d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
