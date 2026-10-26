package uz.yangialifbo.keyboard;

import java.io.File;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Klaviatura o'lchami (F3) — har joylashuvda tugma balandligi: KeySize.effectiveScale + KeyboardView.onMeasure/positionKeys
 * formulasi (piksel bilan, turli zichliklarda), emoji paneli (D-019) va landshaft. Oxirida — manba tekshiruvi: surish
 * chegaralari dp'da o'zgarmaydi, setKeySize requestLayout/popup/TalkBack hodisasini chaqiradi.
 *   java KeySizeLayoutTest <app/src/main/java/uz/yangialifbo/keyboard>
 */
public class KeySizeLayoutTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static final int[] LEVELS = {KeySize.S, KeySize.M, KeySize.L, KeySize.XL};
    static final float[] DENSITIES = {1.5f, 2f, 2.625f, 2.75f, 3f, 3.5f};

    // Minimal tugma balandligi (dp): oddiy qator — Kiçik'dagi 0.85·52 = 44.2 (yaxlitlash uchun 44), raqamlar qatori — 0.85·42 ≈ 35.7
    static final float MIN_ROW_DP = 44f, MIN_NUMBER_ROW_DP = 35f;
    // EmojiView: tablar 42dp + pastki qator 54dp; to'r kamida 2 qator × 44dp bo'lsin
    static final float EMOJI_TABS_DP = 42, EMOJI_BAR_DP = 54, EMOJI_CELL_DP = 44;

    /** KeyboardView.onMeasure: (int) ((4·rowDp + (numberRow ? numberRowDp : 0) + 8) · dp) piksel. */
    static int measuredPx(float s, boolean numberRowPref, float dp) {
        return (int) ((4 * KeySize.rowDp(s) + (numberRowPref ? KeySize.numberRowDp(s) : 0) + 8) * dp);
    }

    /** KeyboardView.positionKeys: har qator balandligi (piksel) — qatorlar umumiy balandlikka cho'ziladi. */
    static float[] rowHeightsPx(Layouts.Layout l, float s, int heightPx, float dp) {
        float avail = heightPx - 8 * dp;
        int n = l.rows.size();
        float sum = 0;
        float[] w = new float[n];
        for (int ri = 0; ri < n; ri++) {
            w[ri] = ri == 0 && l.numberRow ? KeySize.numberRowDp(s) / KeySize.rowDp(s) : 1f;
            sum += w[ri];
        }
        float[] h = new float[n];
        for (int ri = 0; ri < n; ri++) h[ri] = w[ri] * avail / sum;
        return h;
    }

    static Layouts.Layout[] layouts(boolean numberRow) {
        return new Layouts.Layout[]{Layouts.uzbek(numberRow), Layouts.uzbekCyrillic(numberRow), Layouts.russian(numberRow),
                Layouts.english(numberRow), Layouts.symbols(), Layouts.symbols2(), Layouts.numpad(Layouts.PAD_NUMBER),
                Layouts.numpad(Layouts.PAD_PHONE), Layouts.numpad(Layouts.PAD_DATE), Layouts.edit()};
    }

    static String read(File f) {
        try { return new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8"); } catch (Exception e) { return ""; }
    }

    /** Metod tanasi (birinchi "{" dan mos "}" gacha) — manba tekshiruvi uchun. */
    static String body(String src, String signature) {
        int i = src.indexOf(signature);
        if (i < 0) return "";
        int open = src.indexOf('{', i), depth = 0;
        for (int j = open; j < src.length(); j++) {
            char c = src.charAt(j);
            if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return src.substring(open, j + 1);
        }
        return "";
    }

    public static void main(String[] a) {
        // --- 1. Har joylashuv × daraja × ekran × zichlik: tugma balandligi ≥ minimal, hamma sahifa bir xil balandlikda
        float[] portrait = {480, 560, 592, 640, 683, 732, 760, 800, 851, 915, 1024, 1280};
        float[] landscape = {320, 360, 384, 411, 480, 600, 800};
        int checked = 0;
        float minRow = Float.MAX_VALUE, minNum = Float.MAX_VALUE;
        String minAt = "";
        for (boolean nrPref : new boolean[]{true, false}) {
            for (Layouts.Layout l : layouts(nrPref)) {
                if (l.numberRow) expect(nrPref, l.id + ": raqamlar qatorili joylashuv faqat sozlama yoqiq bo'lsa");
                for (int lv : LEVELS) {
                    for (int o = 0; o < 2; o++) {
                        boolean land = o == 1;
                        for (float hDp : land ? landscape : portrait) {
                            float s = KeySize.effectiveScale(lv, hDp, land, nrPref);
                            for (float dp : DENSITIES) {
                                int px = measuredPx(s, nrPref, dp);
                                float[] rh = rowHeightsPx(l, s, px, dp);
                                float sumRows = 0;
                                for (int ri = 0; ri < rh.length; ri++) {
                                    sumRows += rh[ri];
                                    float rowDp = rh[ri] / dp;
                                    boolean num = ri == 0 && l.numberRow;
                                    if (num) { if (rowDp < minNum) minNum = rowDp; }
                                    else if (rowDp < minRow) { minRow = rowDp; minAt = l.id + " lv=" + lv + " h=" + hDp + " land=" + land; }
                                    if (rowDp < (num ? MIN_NUMBER_ROW_DP : MIN_ROW_DP))
                                        expect(false, l.id + ": qator " + ri + " = " + rowDp + "dp < minimal (lv=" + lv + " h=" + hDp
                                                + " land=" + land + " dp=" + dp + ")");
                                }
                                // Qatorlar butun balandlikni to'ldiradi (yuqori 4dp + pastki 4dp chekka)
                                if (Math.abs(sumRows + 8 * dp - px) > 0.5f)
                                    expect(false, l.id + ": qatorlar yig'indisi balandlikka teng emas (lv=" + lv + ")");
                                checked++;
                            }
                        }
                    }
                }
            }
        }
        expect(checked > 5000, "tekshirilgan holatlar soni: " + checked);
        expect(minRow >= MIN_ROW_DP, "eng past oddiy qator ≥ " + MIN_ROW_DP + "dp: " + minRow + " (" + minAt + ")");
        expect(minNum >= MIN_NUMBER_ROW_DP, "eng past raqamlar qatori ≥ " + MIN_NUMBER_ROW_DP + "dp: " + minNum);
        System.out.printf("  %d holat; eng past qator %.1fdp (%s), raqamlar qatori %.1fdp%n", checked, minRow, minAt, minNum);

        // --- 2. Raqamlar paneli va tahrirlash sahifasi: 4 qator, harflar sahifasi bilan bir xil umumiy balandlik (D-019)
        for (boolean nrPref : new boolean[]{true, false})
            for (int lv : LEVELS) {
                float s = KeySize.effectiveScale(lv, 800, false, nrPref);
                int px = measuredPx(s, nrPref, 2.75f);
                for (Layouts.Layout l : new Layouts.Layout[]{Layouts.numpad(Layouts.PAD_NUMBER), Layouts.edit(), Layouts.symbols()}) {
                    expect(l.rows.size() == 4 && !l.numberRow, l.id + ": 4 qator, raqamlar qatorisiz");
                    float[] rh = rowHeightsPx(l, s, px, 2.75f);
                    // 4 teng qator: harflar qatoridan baland yoki teng (raqamlar qatori balandligi ham ularga bo'linadi)
                    expect(rh[0] / 2.75f >= KeySize.rowDp(s) - 0.5f && rh[0] == rh[3], l.id + ": qatorlar teng va ≥ harf qatori (lv=" + lv + ")");
                }
            }

        // --- 3. Emoji paneli (D-019): balandligi = takliflar (44) + klaviatura; to'rda kamida 2 qator, landshaft Kiçik'da ham
        float minGrid = Float.MAX_VALUE;
        for (boolean nrPref : new boolean[]{true, false})
            for (int lv : LEVELS)
                for (int o = 0; o < 2; o++) {
                    boolean land = o == 1;
                    for (float hDp : land ? landscape : portrait) {
                        float s = KeySize.effectiveScale(lv, hDp, land, nrPref);
                        float panel = KeySize.CANDIDATES_DP + KeySize.keyboardHeightDp(s, nrPref);
                        float grid = panel - EMOJI_TABS_DP - EMOJI_BAR_DP;
                        minGrid = Math.min(minGrid, grid);
                        if (grid < 2 * EMOJI_CELL_DP) expect(false, "emoji to'ri < 2 qator: lv=" + lv + " h=" + hDp + " land=" + land);
                        // Örta'dan kattalashtirilgan bo'lsa (s > 1) — ≤ 50%; kichik ekranda Örta'gacha qaytadi (Örta o'zi > 50% bo'lishi mumkin)
                        if (!land && s > 1f && panel > hDp / 2)
                            expect(false, "portret: emoji paneli (= klaviatura) ≤ 50% ekran: lv=" + lv + " h=" + hDp);
                    }
                }
        expect(minGrid >= 2 * EMOJI_CELL_DP, "emoji to'rining eng kichigi ≥ 88dp: " + minGrid);
        // Örta'da emoji paneli eski hisob bilan aynan (44 + 258 = 302dp; raqamlar qatorisiz 260dp)
        expect(KeySize.CANDIDATES_DP + KeySize.keyboardHeightDp(1f, true) == 302, "Örta emoji paneli 302dp");
        expect(KeySize.CANDIDATES_DP + KeySize.keyboardHeightDp(1f, false) == 260, "Örta raqamlar qatorisiz emoji paneli 260dp");

        // --- 4. Landshaft: klaviatura hech qachon Örta'dan baland emas; telefon landshaftida takliflar bilan ekranning ≤ 85%
        for (int lv : LEVELS)
            for (boolean nr : new boolean[]{true, false})
                for (float h : landscape) {
                    float s = KeySize.effectiveScale(lv, h, true, nr);
                    expect(KeySize.keyboardHeightDp(s, nr) <= KeySize.keyboardHeightDp(1f, nr), "landshaft ≤ Örta: lv=" + lv + " h=" + h + " nr=" + nr);
                }
        expect(KeySize.CANDIDATES_DP + KeySize.keyboardHeightDp(KeySize.effectiveScale(KeySize.XL, 360, true, true), true) <= 0.85f * 360,
                "landshaft 360dp, XL: takliflar + klaviatura ≤ 85% (ilova uchun joy qoladi)");

        // --- 5. Piksel aniq: setKeySize(scale) dagi rowDp/numberRowDp KeySize bilan bir xil; Örta — eski konstantalar
        for (float dp : DENSITIES) {
            expect(measuredPx(1f, true, dp) == (int) ((4 * 52f + 42f + 8) * dp), "Örta onMeasure eski formula bilan aynan, dp=" + dp);
            expect(measuredPx(1f, false, dp) == (int) ((4 * 52f + 8) * dp), "Örta raqamlar qatorisiz aynan, dp=" + dp);
        }
        // Daraja oshsa, har joylashuvdagi har qator balandligi kamaymaydi (800dp portret)
        for (Layouts.Layout l : layouts(true))
            for (int lv = KeySize.S; lv < KeySize.XL; lv++) {
                float s0 = KeySize.effectiveScale(lv, 800, false, true), s1 = KeySize.effectiveScale(lv + 1, 800, false, true);
                float[] h0 = rowHeightsPx(l, s0, measuredPx(s0, true, 3f), 3f), h1 = rowHeightsPx(l, s1, measuredPx(s1, true, 3f), 3f);
                boolean ok = true;
                for (int ri = 0; ri < h0.length; ri++) if (h1[ri] < h0[ri]) ok = false;
                expect(ok, l.id + ": qator balandligi daraja bilan o'sadi (lv " + lv + " → " + (lv + 1) + ")");
            }

        // --- 5b. 1.5.1 (D-042): pastki qator (🌐 yo'q, uz'da ş) — bir qo'l rejimida (0.84 eni) ham tugmalar yetarli keng.
        // positionKeys: unit = (areaW − 2dp) / qator kengligi; tor ekran 320dp
        for (boolean nr : new boolean[]{true, false}) {
            for (Layouts.Layout l : new Layouts.Layout[]{Layouts.uzbek(nr), Layouts.uzbekCyrillic(nr), Layouts.russian(nr), Layouts.english(nr)}) {
                String n = "1.5.1 " + l.id + (nr ? "+raqam" : "");
                List<Layouts.Key> b = l.rows.get(l.rows.size() - 1);
                float bw = 0, lw = 0;
                for (Layouts.Key k : b) bw += k.width;
                for (Layouts.Key k : l.rows.get(l.numberRow ? 1 : 0)) lw += k.width;
                for (float screen : new float[]{320, 360, 411}) {
                    for (boolean oneHand : new boolean[]{false, true}) {
                        float area = screen * (oneHand ? 0.84f : 1f) - 2;
                        float unitB = area / bw, unitL = area / lw;
                        String at = n + " " + (int) screen + "dp" + (oneHand ? " bir qo'l" : "");
                        for (Layouts.Key k : b) {
                            if (k.code == Layouts.CHAR)
                                expect(unitB * k.width >= 20f, at + ": pastki '" + k.text + "' eni ≥ 20dp (" + unitB * k.width + ")");
                            if (k.code == Layouts.SPACE)
                                expect(unitB * k.width >= 3 * unitL, at + ": bo'sh joy ≥ 3 harf eni (surish va bosib turish uchun)");
                        }
                        // pastki qator harf tugmasi yuqori harf tugmasidan sezilarli tor emas (en: 11 va 10 ustun — 0.9)
                        expect(unitB >= 0.9f * unitL, at + ": pastki tugma ≥ 0.9 harf tugmasi");
                    }
                }
            }
        }

        // --- 6. Manba tekshiruvi (Android klasslari — kompilyatsiya qilinmaydi, matn sifatida o'qiladi)
        File k = new File(a.length > 0 ? a[0] : "app/src/main/java/uz/yangialifbo/keyboard");
        String kv = read(new File(k, "KeyboardView.java"));
        String ime = read(new File(k, "AlifboIME.java"));
        String pop = read(new File(k, "KeyPopupView.java"));
        expect(!kv.isEmpty() && !ime.isEmpty() && !pop.isEmpty(), "manba fayllari o'qildi (" + k + ")");
        // Surish chegaralari va bir qo'l kengligi — dp'da, o'lchamga bog'liq emas (D-034)
        expect(Pattern.compile("CURSOR_STEP_DP\\s*=\\s*9\\b").matcher(kv).find(), "CURSOR_STEP_DP = 9 (o'zgarmagan)");
        expect(Pattern.compile("DEL_STEP_DP\\s*=\\s*24\\b").matcher(kv).find(), "DEL_STEP_DP = 24 (o'zgarmagan)");
        expect(Pattern.compile("ONE_HAND_WIDTH\\s*=\\s*0\\.84f").matcher(kv).find(), "ONE_HAND_WIDTH = 0.84f (o'zgarmagan)");
        expect(Pattern.compile("new CursorDrag\\(\\s*14\\s*\\*\\s*dp\\s*,\\s*CURSOR_STEP_DP\\s*\\*\\s*dp\\s*\\)").matcher(kv).find(),
                "CursorDrag(14·dp, 9·dp) — o'lcham koeffitsientisiz");
        Matcher del = Pattern.compile("[^\\n]*DEL_STEP_DP[^\\n]*").matcher(kv);
        boolean scaled = false;
        while (del.find()) if (del.group().contains("rowDp") || del.group().contains("labelScale") || del.group().contains("scale")) scaled = true;
        expect(!scaled, "⌫ surish chegarasi rowDp/labelScale bilan ko'paytirilmaydi");
        // setKeySize: requestLayout (yangi balandlik), popup harf masshtabi, TalkBack hodisasi, bosilgan tugma bekor
        String sks = body(kv, "void setKeySize(");
        expect(sks.contains("requestLayout()"), "setKeySize → requestLayout()");
        expect(sks.contains("popup.setLabelScale("), "setKeySize → popup.setLabelScale");
        expect(sks.contains("sendAccessibilityEvent("), "setKeySize → TalkBack hodisasi (chegaralar o'zgardi)");
        expect(sks.contains("cancelPress()"), "setKeySize → bosilgan tugma bekor qilinadi");
        String om = body(kv, "protected void onMeasure(");
        expect(om.contains("rowDp") && om.contains("numberRowDp") && !om.contains("ROW_DP"), "onMeasure maydonlardan (rowDp, numberRowDp)");
        String rw = body(kv, "private float rowWeight(");
        expect(rw.contains("numberRowDp / rowDp"), "rowWeight maydonlardan");
        // AlifboIME: setNumberRow dan keyin setKeySize (bir xil numberRow bilan), effectiveScale yo'nalish bilan
        String start = body(ime, "public void onStartInputView(");
        int iNr = start.indexOf("view.setNumberRow("), iKs = start.indexOf("view.setKeySize(");
        expect(iNr >= 0 && iKs > iNr, "onStartInputView: setNumberRow → setKeySize tartibi");
        expect(start.contains("KeySize.effectiveScale(") && start.contains("ORIENTATION_LANDSCAPE") && start.contains("Settings.KEY_SIZE"),
                "onStartInputView: sozlama + ekran balandligi + yo'nalish");
        // KeyPopupView: bosilgan harf va variantlar shrifti masshtablanadi
        expect(pop.contains("30 * dp * labelScale") && pop.contains("24 * dp * labelScale"), "KeyPopupView: harf chegarasi × labelScale");
        // Emoji paneli joriy View balandligidan (D-019)
        expect(body(ime, "private void showEmoji(").contains("candidates.getHeight() + view.getHeight()"),
                "showEmoji: panel balandligi = takliflar + klaviatura (o'lchamga moslashadi)");

        System.out.println("KeySizeLayoutTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
