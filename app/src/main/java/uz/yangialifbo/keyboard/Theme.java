package uz.yangialifbo.keyboard;

/**
 * Klaviatura ranglari (mavzu). Android'siz — test qilinadi.
 * Material You ranglarini AlifboIME tizimdan o'qib, ToneSource orqali beradi.
 */
final class Theme {
    static final String AUTO = "auto", DYNAMIC = "dynamic", LIGHT = "light", DARK = "dark",
                        AMOLED = "amoled", BLUE = "blue", CONTRAST = "contrast";

    /** Sozlash ekrani uchun: id va nomi (yangi alifboda). DYNAMIC — faqat Android 12+ da ko'rsatiladi. */
    static final String[][] ALL = {
        {AUTO, "Tizimga mos"},
        {DYNAMIC, "Material You — telefon fon rangida"},
        {LIGHT, "Oçiq"},
        {DARK, "Qoronği"},
        {AMOLED, "Qora (AMOLED)"},
        {BLUE, "Moviy"},
        {CONTRAST, "Yuqori kontrast"},
    };

    final String id;
    final boolean light;          // ochiq fon — navigatsiya paneli belgilari qora bo'ladi
    final int bg, key, keySpecial, keyPressed, accent, onAccent, text, hint, shadow, divider, popup;
    /**
     * Tugma chegarasi divider rangida chiziladi (yuqori kontrast). Bitta matn rangi ham tugmada, ham fonda (takliflar qatori)
     * ≥ 7:1 bo'lishi kerak — unda tugma to'ldirishi fondan ≥ 3:1 farq qila olmaydi (matematik chegara), shuning uchun tugma/fon
     * farqi (WCAG 1.4.11) — chegara chizig'i bilan.
     */
    final boolean outline;

    Theme(String id, boolean light, int bg, int key, int keySpecial, int keyPressed, int accent, int onAccent,
          int text, int hint, int shadow, int divider, int popup) {
        this.id = id; this.light = light; this.bg = bg; this.key = key; this.keySpecial = keySpecial;
        this.keyPressed = keyPressed; this.accent = accent; this.onAccent = onAccent; this.text = text;
        this.hint = hint; this.shadow = shadow; this.divider = divider; this.popup = popup;
        this.outline = CONTRAST.equals(id);
    }

    /** Tayyor mavzu. AUTO, DYNAMIC (Android 12 dan past) va noma'lum id — tizim rejimiga qarab ochiq/qorong'i. */
    static Theme preset(String id, boolean night) {
        if (LIGHT.equals(id)) return light(LIGHT);
        if (DARK.equals(id)) return dark(DARK);
        if (AMOLED.equals(id))
            return new Theme(AMOLED, false, 0xFF000000, 0xFF232325, 0xFF161618, 0xFF48484A, 0xFF0A84FF, 0xFFFFFFFF,
                    0xFFF2F2F7, 0xFF8E8E93, 0xFF000000, 0xFF2C2C2E, 0xFF3A3A3C);
        if (BLUE.equals(id))
            return new Theme(BLUE, false, 0xFF0E2238, 0xFF1D3A5C, 0xFF15304D, 0xFF2C5480, 0xFF4FC3F7, 0xFF0E2238,
                    0xFFF1F6FB, 0xFF94AECB, 0xFF081626, 0xFF1D3A5C, 0xFF2C5480);
        // Yuqori kontrast (1.9.0 F2, keksalar va quyosh ostida): qora fon, oq harflar, sariq Enter va burchak belgilari,
        // och kulrang tugma chegarasi; soya yo'q (shadow == bg). Nisbatlar ThemeTest da (matn ≥ 7:1, chegara/urg'u ≥ 3:1).
        if (CONTRAST.equals(id))
            return new Theme(CONTRAST, false, 0xFF000000, 0xFF1A1A1A, 0xFF333333, 0xFF4D4D4D, 0xFFFFD600, 0xFF000000,
                    0xFFFFFFFF, 0xFFFFE066, 0xFF000000, 0xFFC8C8C8, 0xFF1A1A1A);
        return night ? dark(AUTO) : light(AUTO);
    }

    private static Theme light(String id) {
        return new Theme(id, true, 0xFFE3E6EA, 0xFFFFFFFF, 0xFFC3C8D0, 0xFFCDD2D9, 0xFF1A73E8, 0xFFFFFFFF,
                0xFF1F2328, 0xFF6E7681, 0xFFA8AEB8, 0xFFC3C8D0, 0xFFFFFFFF);
    }

    private static Theme dark(String id) {
        return new Theme(id, false, 0xFF1F2124, 0xFF3B3E43, 0xFF2C2E32, 0xFF55595F, 0xFF8AB4F8, 0xFF1F2124,
                0xFFE8EAED, 0xFF9AA0A6, 0xFF121315, 0xFF3B3E43, 0xFF4A4E54);
    }

    /** Tizim palitrasidan rang: palette — "neutral1", "neutral2", "accent1"; tone — 0, 10, 50, 100 … 1000. */
    interface ToneSource { int tone(String palette, int tone); }

    /** Material You (Android 12+): Gboard'dagi kabi — fon neytral, maxsus tugmalar urg'u rangining och tusida. */
    static Theme dynamic(boolean night, ToneSource s) {
        if (night)
            return new Theme(DYNAMIC, false, s.tone("neutral1", 900), s.tone("neutral2", 800), s.tone("accent1", 800),
                    s.tone("neutral2", 600), s.tone("accent1", 200), s.tone("accent1", 800),
                    s.tone("neutral1", 50), s.tone("neutral2", 300), s.tone("neutral1", 1000),
                    s.tone("neutral2", 700), s.tone("neutral2", 700));
        return new Theme(DYNAMIC, true, s.tone("neutral2", 100), s.tone("neutral1", 10), s.tone("accent1", 100),
                s.tone("neutral2", 200), s.tone("accent1", 600), s.tone("accent1", 0),
                s.tone("neutral1", 900), s.tone("neutral2", 600), s.tone("neutral2", 300),
                s.tone("neutral2", 300), s.tone("neutral1", 10));
    }

    /** Nisbiy yorqinlik (WCAG) — testlarda kontrastni tekshirish uchun. */
    static double luminance(int c) {
        double r = ch((c >> 16) & 0xFF), g = ch((c >> 8) & 0xFF), b = ch(c & 0xFF);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double ch(int v) {
        double x = v / 255.0;
        return x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
    }

    static double contrast(int a, int b) {
        double la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }
}
