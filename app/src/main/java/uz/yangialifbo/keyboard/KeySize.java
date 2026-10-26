package uz.yangialifbo.keyboard;

/**
 * Klaviatura o'lchami: Kiçik · Örta · Katta · Juda katta (keksalar va ko'rishi pastlar uchun).
 * Sof mantiq (Android'siz) — test qilinadi. Örta = 1.0 = hozirgi o'lcham aynan (52dp qator, 258dp klaviatura).
 * Portretda takliflar qatori + klaviatura ekranning yarmidan oshmaydi (Örta va kichigi kichraytirilmaydi);
 * landshaftda Örta'dan kattalashmaydi. Faqat bitta son sozlama — matn bilan ishi yo'q.
 */
final class KeySize {
    private KeySize() {}

    static final int S = 0, M = 1, L = 2, XL = 3, DEFAULT = M;

    static final float ROW_DP = 52, NUMBER_ROW_DP = 42, PAD_DP = 8;   // Örta'dagi qator, raqamlar qatori, yuqori+past chekka
    static final float CANDIDATES_DP = 44;                           // takliflar qatori (o'zgarmaydi)
    static final float MAX_SHARE = 0.5f;                             // portretda ekranning ko'pi bilan yarmi
    static final float MIN_SCALE = 0.75f;                            // pastki chegara (tugma barmoqqa sig'sin)

    private static final float[] SCALE = {0.85f, 1.0f, 1.15f, 1.30f};
    private static final float[] LABEL = {0.92f, 1.0f, 1.15f, 1.30f};
    private static final String[] NAME = {"Kiçik", "Örta", "Katta", "Juda katta"};

    static boolean valid(int level) { return level >= S && level <= XL; }

    /** Noma'lum daraja (buzilgan sozlama) — Örta. */
    static int clamp(int level) { return valid(level) ? level : DEFAULT; }

    /** Qator balandligi koeffitsienti: 0.85 / 1.0 / 1.15 / 1.30. */
    static float scale(int level) { return SCALE[clamp(level)]; }

    /** Harf o'lchami koeffitsienti: 0.92 / 1.0 / 1.15 / 1.30 (Kiçik'da harf qatordan kamroq kichrayadi). */
    static float labelScale(int level) { return LABEL[clamp(level)]; }

    /** Katta va Juda katta'da harflar qalin. */
    static boolean bold(int level) { return clamp(level) >= L; }

    /** Burchakdagi kichik belgilar (%, ^, @ …) — Juda katta'da yashirin (o'qish oson). */
    static boolean cornerHints(int level) { return clamp(level) < XL; }

    static String name(int level) { return NAME[clamp(level)]; }

    static float rowDp(float s) { return ROW_DP * s; }

    static float numberRowDp(float s) { return NUMBER_ROW_DP * s; }

    /** Klaviatura balandligi (takliflar qatorisiz), dp. Örta + raqamlar qatori = 258. */
    static int keyboardHeightDp(float s, boolean numberRow) {
        return Math.round(4 * rowDp(s) + (numberRow ? numberRowDp(s) : 0) + PAD_DP);
    }

    /**
     * Ekranga qarab haqiqiy koeffitsient.
     * Landshaft: ≤ 1.0 (aks holda ilova ko'rinmay qoladi). Portret: (44 + klaviatura) ≤ ekranning yarmi, lekin Örta va
     * Kiçik hech qachon kichraytirilmaydi — kichik ekranda ham hozirgi ko'rinish o'zgarmaydi (regressiya yo'q).
     */
    static float effectiveScale(int level, float screenHeightDp, boolean landscape, boolean numberRow) {
        float s = scale(level);
        if (landscape) return Math.max(Math.min(s, 1f), MIN_SCALE);
        float units = 4 * ROW_DP + (numberRow ? NUMBER_ROW_DP : 0);
        // butun dp'gacha pastga yaxlitlab — keyboardHeightDp yaxlitlashi chegaradan oshirmasin
        float room = (float) Math.floor(screenHeightDp * MAX_SHARE - CANDIDATES_DP) - PAD_DP;
        float cap = room / units - 1e-4f;
        float floor = Math.min(s, 1f);
        s = Math.min(s, Math.max(cap, floor));
        return Math.max(s, MIN_SCALE);
    }
}
