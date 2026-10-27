package uz.yangialifbo.keyboard;

/**
 * 1.9.0 F2: yuqori kontrast mavzusi (Theme.CONTRAST) — WCAG nisbatlari formuladan hisoblanadi (nisbiy yorqinlik, (L1+0.05)/(L2+0.05)).
 * Matn/tugma va matn/fon ≥ 7:1 (AAA), tugma chegarasi/fon ≥ 3:1 va urg'u/fon ≥ 3:1 (1.4.11). Boshqa mavzular — UiTest.
 */
public class ThemeTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    /** WCAG formulasi mustaqil (Theme.contrast dan alohida) — Theme dagi hisob ham tekshiriladi. */
    static double lin(int v) {
        double x = v / 255.0;
        return x <= 0.04045 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
    }

    static double ratio(int a, int b) {
        double la = 0.2126 * lin((a >> 16) & 255) + 0.7152 * lin((a >> 8) & 255) + 0.0722 * lin(a & 255);
        double lb = 0.2126 * lin((b >> 16) & 255) + 0.7152 * lin((b >> 8) & 255) + 0.0722 * lin(b & 255);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    static void atLeast(int a, int b, double min, String what) {
        double r = ratio(a, b);
        expect(r >= min, String.format(java.util.Locale.ROOT, "%s: %.2f:1 < %.1f:1", what, r, min));
        expect(Math.abs(r - Theme.contrast(a, b)) < 0.05, what + ": Theme.contrast formulaga mos");
        System.out.printf(java.util.Locale.ROOT, "  %-34s %5.2f:1 (≥ %.1f)%n", what, r, min);
    }

    public static void main(String[] a) {
        // Formula tekshiruvi: qora/oq = 21, bir xil rang = 1
        expect(Math.abs(ratio(0xFF000000, 0xFFFFFFFF) - 21.0) < 1e-9, "qora/oq = 21:1");
        expect(Math.abs(ratio(0xFF777777, 0xFF777777) - 1.0) < 1e-12, "bir xil rang = 1:1");

        boolean found = false;
        for (String[] t : Theme.ALL) if (Theme.CONTRAST.equals(t[0])) { found = true; expect("Yuqori kontrast".equals(t[1]), "nomi: " + t[1]); }
        expect(found, "Theme.ALL da CONTRAST bor");

        for (int n = 0; n < 2; n++) {
            Theme t = Theme.preset(Theme.CONTRAST, n == 1);
            System.out.println("Yuqori kontrast (" + (n == 1 ? "tun" : "kun") + "):");
            expect(Theme.CONTRAST.equals(t.id) && !t.light, "id va qorong'i fon (tizim rejimiga bog'liq emas)");
            atLeast(t.text, t.key, 7.0, "matn / tugma");
            atLeast(t.text, t.keySpecial, 7.0, "matn / maxsus tugma");
            atLeast(t.text, t.keyPressed, 7.0, "matn / bosilgan tugma");
            atLeast(t.text, t.bg, 7.0, "matn / fon (takliflar qatori)");
            atLeast(t.text, t.popup, 7.0, "matn / variantlar oynasi");
            atLeast(t.onAccent, t.accent, 7.0, "Enter belgisi / urg'u");
            atLeast(t.hint, t.key, 7.0, "burchak belgisi, böşliq / tugma");
            atLeast(t.hint, t.keySpecial, 7.0, "burchak belgisi / maxsus tugma");
            atLeast(t.hint, t.bg, 7.0, "asboblar ikonkasi / fon");
            atLeast(t.accent, t.bg, 3.0, "urg'u / fon");
            atLeast(t.divider, t.bg, 3.0, "tugma chegarasi / fon");
            atLeast(t.divider, t.key, 3.0, "tugma chegarasi / tugma");
            expect(t.outline, "tugma chegarasi chiziladi (outline)");
            expect(t.shadow == t.bg, "soya yo'q (shadow == bg)");
            expect(ratio(t.key, t.keyPressed) >= 1.5, "bosilgan tugma ko'rinadi");
        }
        // Boshqa mavzularda chegara chizilmaydi (ko'rinish o'zgarmaydi)
        for (String[] t : Theme.ALL)
            if (!Theme.CONTRAST.equals(t[0])) expect(!Theme.preset(t[0], false).outline && !Theme.preset(t[0], true).outline, t[0] + ": outline yo'q");

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }
}
