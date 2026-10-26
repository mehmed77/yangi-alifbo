package uz.yangialifbo.keyboard;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Klaviatura o'lchami (KeySize) testlari — Android'siz. Örta = hozirgi o'lcham aynan (regressiya yo'q). */
public class KeySizeTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }
    static boolean eq(float a, float b) { return Math.abs(a - b) < 1e-5f; }

    static final int[] LEVELS = {KeySize.S, KeySize.M, KeySize.L, KeySize.XL};

    public static void main(String[] a) {
        // 1. scale: 0.85 / 1.0 / 1.15 / 1.30; noma'lum daraja → Örta
        expect(eq(KeySize.scale(KeySize.S), 0.85f), "scale S");
        expect(KeySize.scale(KeySize.M) == 1.0f, "scale M aynan 1.0");
        expect(eq(KeySize.scale(KeySize.L), 1.15f), "scale L");
        expect(eq(KeySize.scale(KeySize.XL), 1.30f), "scale XL");
        for (int bad : new int[]{-1, 4, 9, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            expect(KeySize.scale(bad) == 1.0f, "scale(" + bad + ") → 1.0");
            expect(KeySize.labelScale(bad) == 1.0f, "labelScale(" + bad + ") → 1.0");
            expect("Örta".equals(KeySize.name(bad)), "name(" + bad + ") → Örta");
            expect(!KeySize.bold(bad) && KeySize.cornerHints(bad), "noma'lum daraja — Örta kabi (qalin emas, belgilar bor)");
            expect(KeySize.clamp(bad) == KeySize.M, "clamp(" + bad + ") → M");
        }
        expect(KeySize.DEFAULT == KeySize.M, "standart — Örta");

        // 2. Örta = hozirgi o'lcham aynan: 52dp qator, 42dp raqamlar qatori, 258 / 216dp
        expect(KeySize.rowDp(1f) == 52f && KeySize.numberRowDp(1f) == 42f, "M: 52dp / 42dp aynan");
        expect(KeySize.keyboardHeightDp(1f, true) == 258, "M + raqamlar qatori = 258dp: " + KeySize.keyboardHeightDp(1f, true));
        expect(KeySize.keyboardHeightDp(1f, false) == 216, "M raqamlar qatorisiz = 216dp: " + KeySize.keyboardHeightDp(1f, false));
        expect(KeySize.labelScale(KeySize.M) == 1.0f, "M harf koeffitsienti aynan 1.0");
        // KeyboardView.onMeasure bilan bir xil formula (piksel aniq): (int) ((4·52 + 42 + 8) · dp)
        for (float dp : new float[]{1f, 1.5f, 2f, 2.625f, 2.75f, 3f, 3.5f, 4f}) {
            int before = (int) ((4 * 52f + 42f + 8) * dp);
            int now = (int) ((4 * KeySize.rowDp(1f) + KeySize.numberRowDp(1f) + 8) * dp);
            expect(before == now, "M piksel aniq, density " + dp);
        }

        // 3–4. Odatiy telefon (800dp): M o'zgarmaydi, XL to'liq
        expect(KeySize.effectiveScale(KeySize.M, 800, false, true) == 1.0f, "M 800dp → 1.0");
        expect(eq(KeySize.effectiveScale(KeySize.XL, 800, false, true), 1.30f), "XL 800dp → 1.30 (44 + 333 ≤ 400)");
        expect(KeySize.keyboardHeightDp(1.30f, true) == 333, "XL balandligi 333dp: " + KeySize.keyboardHeightDp(1.30f, true));
        expect(eq(KeySize.rowDp(1.30f), 67.6f), "XL harf qatori ≈ 68dp");

        // 5. Kichik ekran (640dp): XL avtomatik cheklanadi, ≤ 50%
        float s640 = KeySize.effectiveScale(KeySize.XL, 640, false, true);
        expect(s640 < 1.30f && s640 >= 1.0f, "XL 640dp < 1.30: " + s640);
        expect(44 + KeySize.keyboardHeightDp(s640, true) <= 320, "XL 640dp ≤ 320dp: " + (44 + KeySize.keyboardHeightDp(s640, true)));
        // toq va kasr ekran balandliklari — yaxlitlash chegaradan oshirmaydi
        for (float h = 560; h <= 900; h += 0.5f)
            for (boolean nr : new boolean[]{true, false}) {
                float s = KeySize.effectiveScale(KeySize.XL, h, false, nr);
                if (s > 1.0f) expect(44 + KeySize.keyboardHeightDp(s, nr) <= h / 2, "XL ≤ 50%: h=" + h + " nr=" + nr);
            }

        // 6. Landshaft: har qanday daraja ≤ Örta; Kiçik — o'zgarmaydi
        for (int lv : LEVELS)
            for (float h : new float[]{320, 360, 411, 600})
                expect(KeySize.effectiveScale(lv, h, true, true) <= 1.0f, "landshaft ≤ 1.0: lv=" + lv + " h=" + h);
        expect(eq(KeySize.effectiveScale(KeySize.S, 360, true, true), 0.85f), "landshaft S → 0.85");
        expect(KeySize.effectiveScale(KeySize.M, 360, true, true) == 1.0f, "landshaft M → 1.0 (hozirgidek)");
        expect(KeySize.effectiveScale(KeySize.XL, 360, true, false) == 1.0f, "landshaft XL raqamlar qatorisiz → 1.0");

        // 7. Juda kichik ekran (480dp, 320dp): pastki chegara 0.75; M/S hech qachon kichraytirilmaydi
        for (float h : new float[]{320, 480}) {
            for (int lv : LEVELS) {
                float s = KeySize.effectiveScale(lv, h, false, true);
                expect(s >= KeySize.MIN_SCALE, "kichik ekran ≥ 0.75: h=" + h + " lv=" + lv);
                expect(s >= Math.min(KeySize.scale(lv), 1f), "kichik ekranda Örta'dan kichraymaydi: h=" + h + " lv=" + lv);
            }
            expect(KeySize.effectiveScale(KeySize.M, h, false, true) == 1.0f, "kichik ekran M → 1.0: " + h);
            expect(KeySize.effectiveScale(KeySize.XL, h, false, true) == 1.0f, "kichik ekran XL → Örta'gacha: " + h);
        }
        // Planshet (1280dp): hamma daraja to'liq
        for (int lv : LEVELS)
            expect(KeySize.effectiveScale(lv, 1280, false, true) == KeySize.scale(lv), "planshet to'liq: lv=" + lv);
        expect(KeySize.effectiveScale(KeySize.XL, 1280, true, true) == 1.0f, "planshet landshaft XL → 1.0");

        // Raqamlar qatori bilan/usiz: qatorsiz klaviatura pastroq — cheklov kechroq boshlanadi
        expect(KeySize.effectiveScale(KeySize.XL, 700, false, false) >= KeySize.effectiveScale(KeySize.XL, 700, false, true),
                "raqamlar qatorisiz XL ≥ qator bilan");
        float s640n = KeySize.effectiveScale(KeySize.XL, 640, false, false);
        expect(s640n > s640 && s640n < 1.30f, "XL 640dp raqamlar qatorisiz: qator bilangidan katta, 1.30 dan kichik (44+278 > 320): " + s640n);
        expect(44 + KeySize.keyboardHeightDp(s640n, false) <= 320, "XL 640dp raqamlar qatorisiz ≤ 320dp");
        expect(eq(KeySize.effectiveScale(KeySize.XL, 646, false, false), 1.30f), "XL 646dp raqamlar qatorisiz → 1.30 (44+278 ≤ 323)");
        expect(KeySize.keyboardHeightDp(1.30f, false) == 278, "XL raqamlar qatorisiz 278dp");

        // 8. bold / cornerHints
        expect(!KeySize.bold(KeySize.S) && !KeySize.bold(KeySize.M), "S, M — qalin emas");
        expect(KeySize.bold(KeySize.L) && KeySize.bold(KeySize.XL), "L, XL — qalin");
        expect(KeySize.cornerHints(KeySize.S) && KeySize.cornerHints(KeySize.M) && KeySize.cornerHints(KeySize.L), "S, M, L — burchak belgilari bor");
        expect(!KeySize.cornerHints(KeySize.XL), "XL — burchak belgilari yashirin");

        // 9. Nomlar: 4 ta, takrorlanmaydi, yangi alifboda
        Set<String> names = new HashSet<>();
        for (int lv : LEVELS) names.add(KeySize.name(lv));
        expect(names.size() == 4, "4 xil nom");
        expect("Kiçik".equals(KeySize.name(KeySize.S)) && "Örta".equals(KeySize.name(KeySize.M))
                && "Katta".equals(KeySize.name(KeySize.L)) && "Juda katta".equals(KeySize.name(KeySize.XL)), "nomlar");
        for (String n : names) expect(!n.contains("'") && !n.contains("sh") && !n.contains("ch"), "eski imlo yo'q: " + n);

        // 11. Monotonlik: har ekran balandligi 480–1000dp (portret va landshaft, qator bilan/usiz) uchun S ≤ M ≤ L ≤ XL
        for (float h = 320; h <= 1400; h += 1)
            for (boolean land : new boolean[]{false, true})
                for (boolean nr : new boolean[]{true, false})
                    for (int lv = KeySize.S; lv < KeySize.XL; lv++)
                        expect(KeySize.effectiveScale(lv, h, land, nr) <= KeySize.effectiveScale(lv + 1, h, land, nr),
                                "monotonlik h=" + h + " land=" + land + " nr=" + nr + " lv=" + lv);
        for (int lv = KeySize.S; lv < KeySize.XL; lv++) {
            expect(KeySize.scale(lv) < KeySize.scale(lv + 1), "scale qat'iy o'sadi: " + lv);
            expect(KeySize.labelScale(lv) < KeySize.labelScale(lv + 1), "labelScale qat'iy o'sadi: " + lv);
            expect(KeySize.keyboardHeightDp(KeySize.scale(lv), true) < KeySize.keyboardHeightDp(KeySize.scale(lv + 1), true),
                    "balandlik qat'iy o'sadi: " + lv);
        }

        // 10. Yorliqlar sig'adi: 320dp kenglik, uzc (12 ustun), belgilar sahifalari, raqamlar paneli, tahrirlash —
        //     S va XL da. KeyboardView: harf o'lchami 14.5dp·labelScale, sig'masa 1dp dan 9dp gacha kichrayadi.
        labelFit();

        // Bir qo'l rejimi bilan birga: kenglik 84% (o'lchamdan qat'i nazar), ⇄ ⤢ doiralari ≤ 56dp va qatorga sig'adi
        for (int lv : LEVELS) {
            float s = KeySize.effectiveScale(lv, 800, false, true);
            float avail = KeySize.keyboardHeightDp(s, true) - 8;
            float kh = Math.min(56, avail / 3);
            expect(kh > 0 && 2 * kh + 4 <= avail, "bir qo'l: ⇄ ⤢ sig'adi, lv=" + lv);
            expect(Math.min(320 * (1 - 0.84f), kh) >= 40, "bir qo'l: doira ≥ 40dp (barmoq), lv=" + lv);
        }

        System.out.println("KeySizeTest: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }

    /** Matn eni bahosi: o'rtacha 0.62 em (sans-serif-medium raqam/bosh harflar uchun yuqori chegara). */
    static float textW(String s, float sizeDp) { return s.length() * 0.62f * sizeDp; }

    static String label(int code) {
        switch (code) {
            case Layouts.TO_SYM: return "?123";
            case Layouts.TO_SYM2: return "=\\<";
            case Layouts.TO_ABC: return "ABC";
        }
        return null;
    }

    static void labelFit() {
        Layouts.Layout[] all = {Layouts.uzbekCyrillic(true), Layouts.uzbekCyrillic(false), Layouts.uzbek(true),
                Layouts.russian(true), Layouts.english(true), Layouts.symbols(), Layouts.symbols2(),
                Layouts.numpad(Layouts.PAD_NUMBER), Layouts.edit()};
        expect(Layouts.uzbekCyrillic(true).rows.get(1).size() == 12, "uzc: 12 ustun");
        float width = 320, padX = 3, margin = 6;
        for (int lv : new int[]{KeySize.S, KeySize.XL}) {
            float size = 14.5f * KeySize.labelScale(lv);
            for (Layouts.Layout l : all) {
                for (List<Layouts.Key> row : l.rows) {
                    float totalW = 0;
                    for (Layouts.Key k : row) totalW += k.width;
                    for (Layouts.Key k : row) {
                        String t = label(k.code);
                        if (t == null) continue;
                        float room = (width - 2) / totalW * k.width - 2 * padX - margin;
                        float fit = size;
                        while (textW(t, fit) > room && fit > 9) fit -= 1;   // KeyboardView.drawLabel sikli
                        expect(textW(t, fit) <= room, l.id + ": \"" + t + "\" sig'adi, lv=" + lv + " (" + fit + "dp, " + room + "dp)");
                        expect(fit >= 9, l.id + ": \"" + t + "\" ≥ 9dp, lv=" + lv);
                    }
                }
            }
        }
        // XL da yorliq S dagidan sezilarli kichik emas (1dp qadamli kichraytirish farqi < 1dp)
        float room = (width - 2) / 11f * 1.5f - 2 * padX - margin;
        float s = 14.5f * KeySize.labelScale(KeySize.S), x = 14.5f * KeySize.labelScale(KeySize.XL);
        while (textW("?123", s) > room && s > 9) s -= 1;
        while (textW("?123", x) > room && x > 9) x -= 1;
        expect(x > s - 1, "?123: XL ≈ S yoki katta: " + x + " / " + s);
    }
}
