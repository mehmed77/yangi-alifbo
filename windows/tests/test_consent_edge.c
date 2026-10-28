/* consent_plan chegaraviy holatlari (windows-tester, mustaqil to'plam).
   test_consent.c qamramagan: INT_MAX/INT_MIN, katta/manfiy versiya × har bir javob,
   noma'lum enum qiymatlari (manfiy, 4, INT_MAX), CLOSED va DECLINED farqi, CONSENT_VERSION chegarasi. */
#include <stdio.h>
#include <limits.h>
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

static int plan_eq(ConsentPlan p, int ask, int start, int store, int remove, int exit_)
{
    return p.ask == ask && p.start_hooks == start && p.store_version == store
        && p.remove_autostart == remove && p.exit_app == exit_;
}

static void check(int stored, int ans, int ask, int start, int store, int remove, int exit_, const char *what)
{
    expect(plan_eq(consent_plan(stored, (ConsentAnswer)ans), ask, start, store, remove, exit_), what, stored, ans);
}

int main(void)
{
    const int stores[] = { INT_MIN, INT_MIN + 1, -1000000, -2, -1, 0, CONSENT_VERSION - 1, CONSENT_VERSION,
                           CONSENT_VERSION + 1, 1000000, INT_MAX - 1, INT_MAX };
    const int nstores = (int)(sizeof stores / sizeof stores[0]);

    /* 1. NOT_ASKED: aynan CONSENT_VERSION chegarasi */
    check(CONSENT_VERSION - 1, CONSENT_NOT_ASKED, 1, 0, 0, 0, 0, "V-1 -> so'raladi");
    check(CONSENT_VERSION,     CONSENT_NOT_ASKED, 0, 1, 0, 0, 0, "V -> jim start");
    check(CONSENT_VERSION + 1, CONSENT_NOT_ASKED, 0, 1, 0, 0, 0, "V+1 -> jim start");
    check(INT_MAX,             CONSENT_NOT_ASKED, 0, 1, 0, 0, 0, "INT_MAX -> start (>=, toshib ketmaydi)");
    check(INT_MIN,             CONSENT_NOT_ASKED, 1, 0, 0, 0, 0, "INT_MIN -> so'raladi");
    check(-1000000,            CONSENT_NOT_ASKED, 1, 0, 0, 0, 0, "katta manfiy -> so'raladi");

    /* 2. Javob saqlangan qiymatdan qat'i nazar bir xil (stored javobni bekor qilmaydi) */
    for (int i = 0; i < nstores; i++) {
        int s = stores[i];
        check(s, CONSENT_ACCEPTED, 0, 1, CONSENT_VERSION, 0, 0, "ACCEPTED: start + store=V");
        check(s, CONSENT_DECLINED, 0, 0, 0, 1, 1, "DECLINED: exit + Run o'chadi, hech narsa yozilmaydi");
        check(s, CONSENT_CLOSED,   0, 0, 0, 0, 1, "CLOSED: faqat exit, Run tegilmaydi");
    }

    /* 3. CLOSED va DECLINED farqi — yagona farq remove_autostart */
    {
        ConsentPlan d = consent_plan(0, CONSENT_DECLINED), c = consent_plan(0, CONSENT_CLOSED);
        expect(d.remove_autostart == 1 && c.remove_autostart == 0, "remove_autostart: DECLINED=1, CLOSED=0", 0, -1);
        expect(d.exit_app == c.exit_app && d.start_hooks == c.start_hooks && d.store_version == c.store_version
               && d.ask == c.ask, "DECLINED/CLOSED boshqa maydonlarda teng", 0, -1);
    }

    /* 4. Noma'lum enum qiymatlari — fail-closed (CLOSED kabi), Run o'chirilmaydi, hook yo'q */
    {
        const int bad[] = { -1, -2, INT_MIN, CONSENT_CLOSED + 1, 4, 5, 255, 1000, INT_MAX };
        const int nbad = (int)(sizeof bad / sizeof bad[0]);
        for (int i = 0; i < nbad; i++)
            for (int j = 0; j < nstores; j++)
                check(stores[j], bad[i], 0, 0, 0, 0, 1, "noma'lum javob -> fail-closed");
    }

    /* 5. Natija deterministik (ikki chaqiruv bir xil) va store_version faqat 0 yoki V */
    for (int i = 0; i < nstores; i++)
        for (int a = -1; a <= CONSENT_CLOSED + 1; a++) {
            ConsentPlan p = consent_plan(stores[i], (ConsentAnswer)a), q = consent_plan(stores[i], (ConsentAnswer)a);
            expect(plan_eq(p, q.ask, q.start_hooks, q.store_version, q.remove_autostart, q.exit_app),
                   "deterministik", stores[i], a);
            expect(p.store_version == 0 || p.store_version == CONSENT_VERSION, "store_version in {0,V}", stores[i], a);
            expect((p.ask | p.start_hooks | p.store_version | p.remove_autostart | p.exit_app) != 0,
                   "bo'sh reja yo'q", stores[i], a);
            expect(!(p.start_hooks && p.exit_app), "start va exit birga emas", stores[i], a);
            expect(!(p.ask && (p.start_hooks || p.exit_app || p.store_version || p.remove_autostart)),
                   "ask bo'lsa boshqa amal yo'q", stores[i], a);
            expect(p.ask == 0 || p.ask == 1, "bayroqlar 0/1", stores[i], a);
        }

    /* 6. main.c oqimi simulyatsiyasi: plan(NOT_ASKED) -> ask bo'lsa plan(javob); ikkinchi ask hech qachon yo'q */
    for (int i = 0; i < nstores; i++)
        for (int a = CONSENT_ACCEPTED; a <= CONSENT_CLOSED; a++) {
            ConsentPlan p = consent_plan(stores[i], CONSENT_NOT_ASKED);
            if (p.ask) p = consent_plan(stores[i], (ConsentAnswer)a);
            expect(!p.ask, "main.c oqimi: ikkinchi marta so'ralmaydi", stores[i], a);
            expect(p.start_hooks ^ p.exit_app, "main.c oqimi: start xor exit", stores[i], a);
        }

    printf("%d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
