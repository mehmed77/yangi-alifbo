package uz.yangialifbo.keyboard;

/**
 * Xato modeli (2.0 F3): odamlar TUSHUNIB adashadigan harf juftlari — Corrector 1-tahrir nomzodlari tartibi uchun bonus.
 * Noisy channel kanal modelining (Kernighan, Church, Gale 1990; Brill & Moore 2000) sodda, qo'lda tuzilgan shakli: o'zbekcha xato
 * korpusi yo'q, juftlar — Alloyorov 2023 / SimRelUz va linguist ro'yxati bo'yicha:
 *   uz  — q↔k, i↔e (o'zlashmalar), o↔u, qo'shaloq harf tushishi/qo'shilishi (kata → katta, tayor → tayyor), ng↔n;
 *   uzc — и↔е, о↔у, qo'shaloq harf, нг↔н (к↔қ — skelet jufti, SkeletonIndex'da);
 *   ru  — urg'usiz е↔и, а↔о, qo'shaloq undosh (класный → классный), ь tushishi/qo'shilishi (тся/ться);
 *   en  — qo'shaloq harf (occured → occurred), unlilar a/e/i.
 * Skelet juftlari (x/h, ö/o, ğ/g, ş/s, ç/c; у/ў, к/қ, г/ғ, х/ҳ) — SkeletonIndex/Predictor.restorations da, bu yerda takrorlanmaydi.
 *
 * Bonus ln birlikda (Corrector bali ln(1 + f) ga qo'shiladi; 0 — oddiy tahrir). Corrector qo'shni tugma bonusi bilan max oladi;
 * hech bir bonus ADJACENT_BONUS (0.7) dan oshmaydi — opechatka ustunligi saqlanadi. Faqat TARTIB o'zgaradi: tuzatish qachon
 * chiqishi (lug'atda yo'q, davomi yo'q — D-015) Predictor'da, bu yerga bog'liq emas. Konstantalar — ErrorEval dev qismida tanlangan
 * (docs/TESTING.md). Holatsiz, Android'siz — test qilinadi (ErrorModelTest).
 */
final class ErrorModel {
    /** false — Corrector bonuslari 2.0 gacha bo'lgandek (natija bayt-bayt bir xil; ErrorEval "oldin" o'lchovi). */
    static boolean ON = true;

    // Bonuslar (ln birlik; ErrorEval dev qismida tanlangan — final emas: eval panjarasi o'zgartiradi)
    static double SUB_PHON = 0.7;     // uz/uzc unli va q/k almashinuvi
    static double DOUBLE = 0.7;       // qo'shaloq harf tushishi/qo'shilishi (barcha tillar)
    static double NG = 0.7;           // uz/uzc: ng ↔ n
    static double RU_VOWEL = 0.7;     // ru: urg'usiz е↔и, а↔о
    static double RU_SOFT = 0.7;      // ru: ь tushishi/qo'shilishi
    static double EN_VOWEL = 0.7;     // en: a/e/i

    // Almashtirish juftlari: har ikki harf — bitta simmetrik juft
    private static final String UZ_SUB = "qkieou";
    private static final String UZC_SUB = "иеоу";
    private static final String RU_SUB = "еиао";
    private static final String EN_SUB = "aeeiai";

    private ErrorModel() {}

    /** Almashtirish: nomzoddagi a o'rniga b yozilgan. */
    static double sub(Lang lang, char a, char b) {
        if (lang == Lang.UZ) return pair(UZ_SUB, a, b) ? SUB_PHON : 0;
        if (lang == Lang.UZ_CYRL) return pair(UZC_SUB, a, b) ? SUB_PHON : 0;
        if (lang == Lang.RU) return pair(RU_SUB, a, b) ? RU_VOWEL : 0;
        if (lang == Lang.EN) return pair(EN_SUB, a, b) ? EN_VOWEL : 0;
        return 0;
    }

    /** Yozilgan so'zda nomzodning pos dagi harfi tushib qolgan (qo'shaloq harf: cand[pos] == cand[pos ± 1]; ng → n; ru ь). */
    static double del(Lang lang, String cand, int pos) {
        if (cand == null || pos < 0 || pos >= cand.length()) return 0;
        return extra(lang, cand, pos);
    }

    /** Yozilgan so'zda pos dagi harf ortiqcha (qo'shaloqlash: key[pos] == key[pos ± 1]; n → ng; ru ortiqcha ь). */
    static double ins(Lang lang, String key, int pos) {
        if (key == null || pos < 0 || pos >= key.length()) return 0;
        return extra(lang, key, pos);
    }

    /**
     * w[pos] — bir shaklda bor, ikkinchisida yo'q harf (del: nomzodda, ins: yozilganda). Qoidalar simmetrik: qo'shaloq harfning
     * bittasi, n dan keyingi g (ng ↔ n), ru ь.
     */
    private static double extra(Lang lang, String w, int pos) {
        char c = w.charAt(pos);
        double b = 0;
        if (c != '\'' && ((pos > 0 && w.charAt(pos - 1) == c) || (pos + 1 < w.length() && w.charAt(pos + 1) == c))) b = DOUBLE;
        if (pos > 0 && ((lang == Lang.UZ && c == 'g' && w.charAt(pos - 1) == 'n')
                || (lang == Lang.UZ_CYRL && c == 'г' && w.charAt(pos - 1) == 'н'))) b = Math.max(b, NG);
        if (lang == Lang.RU && c == 'ь') b = Math.max(b, RU_SOFT);
        return b;
    }

    private static boolean pair(String pairs, char a, char b) {
        for (int i = 0; i + 1 < pairs.length(); i += 2) {
            char x = pairs.charAt(i), y = pairs.charAt(i + 1);
            if ((a == x && b == y) || (a == y && b == x)) return true;
        }
        return false;
    }
}
