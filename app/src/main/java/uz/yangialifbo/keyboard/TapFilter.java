package uz.yangialifbo.keyboard;

/**
 * "Oson yoziş" (1.9.0 F2): sakrovchi tegish filtri va uzoq bosish vaqtlari. Android'siz — test qilinadi.
 *
 * Qo'li titraydigan foydalanuvchida barmoq tugmadan ko'tarilib, 20–120 ms ichida yana tegib ketadi — bitta harf ikki marta
 * yoziladi. Filtr: oldingi harf qo'yib yuborilgandan keyin WINDOW_MS ichida **o'sha joy** yana bosilsa va harf modeli bo'yicha
 * oldingi harfning takrorlanishi kam ehtimolli bo'lsa (P < P_MIN) — bosish tashlanadi. `katta`, `ikki`, `Alloh` — modelda
 * qo'shaloq ehtimoli yuqori, o'tadi (TapEval bilan o'lchangan). Harf modeli yo'q bo'lsa — lug'atdan olingan DOUBLE_OK ro'yxati.
 *
 * "O'sha joy" — TouchDecoder'dan OLDIN, xom geometriya bo'yicha: eng yaqin tugma oldingi bosishning eng yaqin tugmasi yoki yozilgan
 * harfi, yoki bosish nuqtasi oldingi nuqtadan NEAR × tugma eni ichida. Dekoder tanlagan harf bo'yicha tekshirilsa, sakrashda harf
 * modeli takrorni kam ehtimolli deydi va dekoder tugma chetidagi bosishni qo'shni harfga o'tkazadi — filtr uni tanimaydi va
 * qo'shni harf yoziladi (1.9.0 tester: uz 12%, ru 22.5%). Shuning uchun qaror dekoder natijasiga bog'liq emas.
 *
 * Maxfiylik: faqat oxirgi qo'yib yuborilgan harf va vaqti xotirada (maydon almashganda tozalanadi), diskka hech narsa yozilmaydi.
 */
final class TapFilter {
    /** Oyna: oldingi qo'yib yuborishdan keyingi bosishgacha (ms). Keksalarda ataylab qo'shaloq tegish ~2.5 s, sakrash 20–120 ms. */
    static final int WINDOW_MS = 150;
    /**
     * Takror harf ehtimoli shundan kam bo'lsa — sakrash. TapEval (uz/uzc, 3 urug' × 3000 gap): 0.05 — sakrashlarning 95.6% / 94.5% i
     * tashlanadi, keksa profilda qo'shaloq harf yo'qolmaydi (0%); 0.02 — 89.2% / 90.4%. Tez yozuvchida ≤ 1% hech bir qiymatda
     * bajarilmadi (0.001 da ham 3.8–4.1%: qonun|ni, qamoq|qa — harf modeli qo'shimcha chegarasidagi qo'shaloqni bilmaydi), shuning
     * uchun filtr faqat "Keksalar uçun" orqali yoqiladi (alohida almashtirgich — faqat öçiriş uçun).
     */
    static final float P_MIN = 0.05f;
    /**
     * "O'sha nuqta" radiusi (tugma eni ulushida): sakrash tugma chegarasidan o'tib qo'shni tugmaga tushsa ham taniladi.
     * TapEval (dekoder bilan): sakrash nuqtasi oldingi nuqtadan σ = 0.12 tugma eni; 0.5 — deyarli hammasi ichida.
     */
    static final float NEAR = 0.5f;
    /** Uzoq bosish sozlamasi: 0 — "Avto" (tizim "Touch & hold delay" ga bo'ysunadi). */
    static final int LONG_AUTO = 0;
    /** Sozlashdagi tanlovlar (ms); 0 — Avto. */
    static final int[] LONG_CHOICES = {LONG_AUTO, 350, 600, 900};

    /**
     * Qo'shaloq bo'lishi mumkin harflar (prior yo'q bo'lganda): har til lug'atidagi so'zlarning ≥ 0.1% ida shu harf qo'shaloq
     * (TapFilterTest haqiqiy <til>_words.txt dan qayta hisoblab tekshiradi). ş, ğ va unlilarning ko'pi — kam.
     */
    static final String DOUBLE_UZ = "abdfklmnopqrstvyç";
    static final String DOUBLE_UZC = "абвгдклмнпрстқ";
    static final String DOUBLE_RU = "деиклмнопрстфя";
    static final String DOUBLE_EN = "abcdefglmnoprstz";

    // Sozlanadigan (faqat TapEval jadvali uchun) — ilovada doim standart qiymatlar
    int window = WINDOW_MS;
    float pMin = P_MIN;
    float near = NEAR;

    private Lang lang;            // prior yo'q bo'lganda DOUBLE_OK ro'yxati shu tilniki
    private char last;            // oxirgi yozilgan harf (kichik, dekoderdan keyin); 0 — harf emas yoki hali yo'q
    private char lastRaw;         // o'sha bosishdagi geometrik eng yaqin tugma harfi
    private float lastX = Float.NaN, lastY = Float.NaN;   // o'sha bosish nuqtasi (NaN — noma'lum, masalan sirpanishdan keyin)
    private long lastUp;

    /** Faol til (harflar sahifasi); null — prior yo'q bo'lsa hech narsa tashlanmaydi. */
    void setLang(Lang l) { lang = l; }

    /**
     * Bosish tashlanadimi (dekoderdan oldin). raw — geometrik eng yaqin harf tugmasi, (x, y) — bosish nuqtasi, keyW — tugma eni
     * (shu birlikda). prior — LetterModel keyingi harf ehtimollari (KeyboardView'dagi TouchDecoder priori, alphabet tartibida,
     * oldingi harf yozilgandan keyin hisoblangan); null — faqat DOUBLE_OK ro'yxati. Takror ehtimoli **oldingi yozilgan harf**
     * bo'yicha: sakrash o'sha harfni qaytaradi (yoki dekoder uni qo'shniga buradi) — ikkalasida ham tashlanadi.
     */
    boolean drop(char raw, float x, float y, float keyW, long downTime, float[] prior, String alphabet) {
        if (last == 0) return false;
        long dt = downTime - lastUp;
        if (dt < 0 || dt >= window) return false;
        char r = Character.toLowerCase(raw);
        boolean same = r != 0 && (r == last || r == lastRaw);
        if (!same && keyW > 0) {             // tugma chetidan qo'shni tugmaga o'tgan sakrash (NaN — taqqoslash false)
            float dx = x - lastX, dy = y - lastY, lim = near * keyW;
            same = dx * dx + dy * dy <= lim * lim;
        }
        if (!same) return false;
        int i = prior == null || alphabet == null ? -1 : alphabet.indexOf(last);
        if (i >= 0 && i < prior.length) return prior[i] < pMin;
        return lang != null && !doubleOk(last, lang);
    }

    /** Joysiz (testlar, prior jadvallari): faqat harf bo'yicha — raw == oldingi harf. */
    boolean drop(char letter, long downTime, float[] prior, String alphabet) {
        return drop(letter, Float.NaN, Float.NaN, 0, downTime, prior, alphabet);
    }

    /**
     * Tugma qo'yib yuborildi. written — yozilgan harf (0 — boshqa tugma, variant, surish), raw va (x, y) — o'sha bosishning geometrik
     * tugmasi va nuqtasi. dropped — bosish sakrash deb tashlangan: oxirgi harf va nuqta o'zgarmaydi, faqat vaqt (ketma-ket sakrashlar).
     */
    void up(char written, char raw, float x, float y, boolean dropped, long upTime) {
        lastUp = upTime;
        if (written != 0 && dropped && last != 0) return;
        last = Character.toLowerCase(written);
        lastRaw = written == 0 ? 0 : Character.toLowerCase(raw);
        lastX = written == 0 ? Float.NaN : x;
        lastY = written == 0 ? Float.NaN : y;
    }

    /** Joysiz: harf (tashlangan bo'lsa ham — ketma-ket sakrashlar uchun) yoki 0 — boshqa tugma. */
    void up(char letter, long upTime) {
        up(letter, letter, Float.NaN, Float.NaN, false, upTime);
    }

    /** Yangi maydon: oldingi harf unutiladi. So'z chegarasida chaqirilmaydi (böşliq — up(0, …)). */
    void reset() {
        last = 0;
        lastRaw = 0;
        lastX = lastY = Float.NaN;
        lastUp = 0;
    }

    /** Til lug'atida qo'shaloq uchraydigan harf (prior yo'q bo'lganda o'tkaziladi). Noma'lum til — hammasi o'tadi. */
    static boolean doubleOk(char c, Lang lang) {
        String s = doubles(lang);
        return s == null || s.indexOf(Character.toLowerCase(c)) >= 0;
    }

    static String doubles(Lang lang) {
        if (lang == Lang.UZ) return DOUBLE_UZ;
        if (lang == Lang.UZ_CYRL) return DOUBLE_UZC;
        if (lang == Lang.RU) return DOUBLE_RU;
        if (lang == Lang.EN) return DOUBLE_EN;
        return null;
    }

    /** Uzoq bosish (ms). Avto: tizim ≤ 500 ms bo'lsa — 350 (oldingi xatti-harakat), aks holda tizim qiymati (≤ 1500). */
    static int longPressMs(int choice, int systemTimeout) {
        if (choice <= LONG_AUTO) return systemTimeout <= 500 ? 350 : Math.min(systemTimeout, 1500);
        return Math.max(150, Math.min(choice, 1500));
    }

    /** ⌫ takrorining boshlanishi: uzoq bosishdan keyin (hozirgi 380 ms dan kam emas). */
    static int repeatStartMs(int longPress) { return Math.max(380, longPress + 30); }

    /** ⌫ takrori tezligi: uzoq bosish ≥ 600 bo'lsa sekinroq (100 ms) — bir zumda ko'p belgi o'chmasin. */
    static int repeatMs(int longPress) { return longPress >= 600 ? 100 : 50; }

    /**
     * Boshqa panellardagi bosib turish (takliflar qatori: yashirish 600, asbob 450 ms): o'z qiymatidan, lekin uzoq bosish
     * sozlamasidan qisqa emas. Avto (350) da — o'zgarishsiz.
     */
    static int holdMs(int base, int longPress) { return Math.max(base, longPress); }

    /** Sozlashdagi nom (yangi alifboda). */
    static String longName(int choice) {
        switch (choice) {
            case 350: return "Qisqa (0,35 s)";
            case 600: return "Örta (0,6 s)";
            case 900: return "Uzun (0,9 s)";
            default:  return "Avto (telefon sozlamasi)";
        }
    }
}
