package uz.yangialifbo.keyboard;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.5.1 (D-042) joylashuv geometriyasi: Layouts ↔ Lang.rows/rowShift ↔ Corrector qo'shniligi ↔ TouchDecoder (KeyboardView
 * updateDecoderKeys formulasi bilan). Oxirida — manba tekshiruvi: bo'sh joyni bosib turish (til) va surish (kursor) to'qnashmasligi.
 *   java LayoutGeometryTest <app/src/main/java/uz/yangialifbo/keyboard>
 */
public class LayoutGeometryTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static Layouts.Layout layoutFor(Lang l, boolean nr) {
        return l == Lang.UZ_CYRL ? Layouts.uzbekCyrillic(nr) : l == Lang.RU ? Layouts.russian(nr)
                : l == Lang.EN ? Layouts.english(nr) : Layouts.uzbek(nr);
    }

    static float rowWidth(List<Layouts.Key> row) {
        float w = 0;
        for (Layouts.Key k : row) w += k.width;
        return w;
    }

    /** Harf qatorlari (KeyboardView.updateDecoderKeys kabi: kamida bitta harf tugmasi bor qatorlar). */
    static List<List<Layouts.Key>> letterRows(Layouts.Layout l) {
        List<List<Layouts.Key>> out = new ArrayList<>();
        for (List<Layouts.Key> row : l.rows) {
            boolean any = false;
            for (Layouts.Key k : row) if (k.isLetter()) any = true;
            if (any) out.add(row);
        }
        return out;
    }

    static String rowLetters(List<Layouts.Key> row) {
        StringBuilder sb = new StringBuilder();
        for (Layouts.Key k : row) if (k.isLetter()) sb.append(k.text);
        return sb.toString();
    }

    /** Qatordagi birinchi harf tugmasigacha kenglik (tugma birligida) — Lang.rowShift shu bo'lishi kerak. */
    static float firstLetterOffset(List<Layouts.Key> row) {
        float x = 0;
        for (Layouts.Key k : row) {
            if (k.isLetter()) return x;
            x += k.width;
        }
        return -1;
    }

    static String read(File f) {
        try { return new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8"); } catch (Exception e) { return ""; }
    }

    /** Metod tanasi (birinchi "{" dan mos "}" gacha). */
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
        // --- 1. Lang.rows / rowShift — haqiqiy joylashuv bilan (Corrector qo'shniligi va TouchDecoder.grid shundan)
        for (Lang lang : Lang.ALL) {
            for (boolean nr : new boolean[]{false, true}) {
                Layouts.Layout l = layoutFor(lang, nr);
                String n = lang.id + (nr ? "+raqam" : "");
                List<List<Layouts.Key>> rows = letterRows(l);
                float w0 = rowWidth(rows.get(0));
                for (int r = 0; r < lang.rows.length; r++) {
                    List<Layouts.Key> row = rows.get(r);
                    expect(lang.rows[r].equals(rowLetters(row)), n + ": Lang.rows[" + r + "] = joylashuv (" + lang.rows[r]
                            + " / " + rowLetters(row) + ")");
                    expect(rowWidth(row) == w0, n + ": " + r + "-harf qatori kengligi " + w0);
                    float off = firstLetterOffset(row);
                    expect(Math.abs(off - lang.rowShift[r]) < 1e-4, n + ": Lang.rowShift[" + r + "] = " + lang.rowShift[r]
                            + ", joylashuvda birinchi harf " + off + " da");
                }
                // alifboning har harfi tugma yoki variant sifatida bor (ş — pastki qatorda)
                for (int i = 0; i < lang.alphabet.length(); i++) {
                    String c = String.valueOf(lang.alphabet.charAt(i));
                    boolean found = false;
                    for (List<Layouts.Key> row : l.rows)
                        for (Layouts.Key k : row) {
                            if (k.code != Layouts.CHAR) continue;
                            if (c.equals(k.text)) found = true;
                            if (k.more != null) for (String m : k.more) if (c.equals(m)) found = true;
                        }
                    expect(found, n + ": alifbo harfi '" + c + "' klaviaturada bor");
                }
                // dekoder qatorlari ≤ TouchDecoder.ROWS (siljish massivlari 4 ta)
                expect(rows.size() <= TouchDecoder.ROWS, n + ": harf qatorlari " + rows.size() + " ≤ " + TouchDecoder.ROWS);
            }
        }
        // ş — Lang.UZ.rows da yo'q (pastki qatorda): Corrector uni hech kim bilan qo'shni demaydi (hujjatlashtirilgan holat)
        expect(Lang.UZ.rows[2].indexOf('ş') < 0, "uz: ş Lang.rows da yo'q (pastki qatorda)");
        expect(!Corrector.adjacent('ş', 'ç') && !Corrector.adjacent('ş', 's'), "uz: Corrector — ş qo'shnisiz");
        // 3-qator: ⇧ 1.5 — z s ostida (a va s orasida emas), ç l ostida (k va l orasida emas). EN bilan bir xil geometriya
        Corrector en = new Corrector(Lang.EN);
        expect(en.isAdjacent('z', 's') && !en.isAdjacent('z', 'a'), "en: z s ostida (⇧ 1.5), a bilan qo'shni emas");
        expect(Corrector.adjacent('z', 's') && !Corrector.adjacent('z', 'a'), "uz: z s ostida (⇧ 1.5) — a bilan qo'shni emas");
        expect(Corrector.adjacent('ç', 'l') && !Corrector.adjacent('ç', 'k'), "uz: ç l ostida (⇧ 1.5) — k bilan qo'shni emas");

        // --- 2. Haqiqiy geometriya bilan dekoder (KeyboardView.updateDecoderKeys): ş pastki qatorda, 4-qator
        for (boolean nr : new boolean[]{false, true}) {
            Layouts.Layout l = Layouts.uzbek(nr);
            String n = "uz" + (nr ? "+raqam" : "") + " dekoder";
            float W = 1100, H = 100;
            List<float[]> geo = new ArrayList<>();
            List<Character> chars = new ArrayList<>();
            List<Integer> rowIx = new ArrayList<>();
            int letterRow = 0;
            float y = 0;
            for (List<Layouts.Key> row : l.rows) {
                float unit = W / rowWidth(row), x = 0;
                boolean any = false;
                for (Layouts.Key k : row) {
                    if (k.isLetter()) {
                        geo.add(new float[]{x + unit * k.width / 2, y + H / 2, unit * k.width, H});
                        chars.add(Character.toLowerCase(k.text.charAt(0)));
                        rowIx.add(letterRow);
                        any = true;
                    }
                    x += unit * k.width;
                }
                if (any) letterRow++;
                y += H;
            }
            int m = geo.size();
            float[] cx = new float[m], cy = new float[m], w = new float[m], h = new float[m];
            char[] ch = new char[m];
            int[] ri = new int[m];
            int iS = -1, iC = -1;
            for (int i = 0; i < m; i++) {
                cx[i] = geo.get(i)[0]; cy[i] = geo.get(i)[1]; w[i] = geo.get(i)[2]; h[i] = geo.get(i)[3];
                ch[i] = chars.get(i); ri[i] = rowIx.get(i);
                if (ch[i] == 'ş') iS = i;
                if (ch[i] == 'ç') iC = i;
            }
            expect(m == Lang.UZ.alphabet.length() - 1, n + ": harf tugmalari = alifbo − ' (" + m + ")");
            expect(iS >= 0 && ri[iS] == 3, n + ": ş 4-harf qatorida (indeks 3)");
            TouchDecoder d = new TouchDecoder();
            d.setKeys(cx, cy, w, h, ch, ri);
            expect(iS >= 0 && d.nearest(cx[iS], cy[iS]) == iS, n + ": ş markazi — ş");
            expect(iS >= 0 && iC >= 0 && Math.abs(cx[iS] - cx[iC]) < 1e-3, n + ": ş aynan ç ostida");
            // prior ş ni kuchli afzal ko'rsa: ç ning pastki cheti (langardan tashqari) → ş; langar ichida — doim ç
            float[] p = new float[m];
            for (int i = 0; i < m; i++) p[i] = i == iS ? 0.9f : 0.1f / m;
            d.setPrior(p);
            expect(d.resolve(cx[iC], cy[iC] + 0.45f * H, iC) == iS, n + ": ç pastki cheti + kuchli prior → ş (vertikal qo'shni)");
            expect(d.resolve(cx[iC], cy[iC], iC) == iC, n + ": ç langarida — doim ç");
            // ş ning chap/o'ng qo'shnilari harf emas (' va Enter): ş chetidan faqat ş yoki yuqoridagi harflar chiqadi
            for (int i = 0; i < m; i++) p[i] = 1f / m;
            d.setPrior(p);
            int r = d.resolve(cx[iS] + 0.49f * w[iS], cy[iS], iS);
            expect(r == iS, n + ": ş o'ng cheti (Enter tomoni), tekis prior → ş");
        }

        // --- 3. Manba tekshiruvi: bosib turish (til) va surish (kursor) to'qnashmasin
        File k = new File(a.length > 0 ? a[0] : "app/src/main/java/uz/yangialifbo/keyboard");
        String kv = read(new File(k, "KeyboardView.java")), ime = read(new File(k, "AlifboIME.java"));
        expect(!kv.isEmpty() && !ime.isEmpty(), "manba fayllari o'qildi (" + k + ")");
        String olk = body(ime, "public void onLongKey(");
        int iSw = olk.indexOf("switchLanguage()"), iPick = olk.indexOf("showInputMethodPicker()");
        expect(iSw >= 0 && iPick > iSw, "onLongKey: til almashtirish tanlash oynasidan oldin");
        String cond = iSw >= 0 ? olk.substring(0, iSw) : "";
        expect(cond.contains("Layouts.SPACE") && cond.contains("onLetters()") && cond.contains("enabledLangs(prefs).size() > 1"),
                "onLongKey: faqat bo'sh joy + harflar sahifasi + >1 til");
        expect(iSw >= 0 && olk.substring(iSw, Math.min(olk.length(), iSw + 60)).contains("return"),
                "onLongKey: switchLanguage dan keyin return (tanlash oynasi ochilmaydi)");
        String ok = body(ime, "public void onKey(");
        expect(ok.contains("case Layouts.GLOBE: switchLanguage()"), "onKey GLOBE → switchLanguage (bitta yo'l)");
        String sw = body(ime, "private void switchLanguage(");
        expect(sw.contains("nextLetters(false)") && sw.contains("loadLanguage(") && sw.contains("view.setLayout(")
                && sw.contains("Settings.LAYOUT") && sw.contains("updateSpaceLabel()"), "switchLanguage: til, paket, sahifa, yorliq");
        String start = body(ime, "public void onStartInputView(");
        expect(start.contains("view.setSpaceGlobe(Settings.enabledLangs(prefs).size() > 1)"), "onStartInputView: 🌐 belgisi faqat >1 til");
        // KeyboardView: surish boshlansa uzoq bosish bekor; uzoq bosish ishlasa surish boshlanmaydi
        String hl = body(kv, "private boolean hasLongPress(");
        expect(hl.contains("Layouts.SPACE"), "hasLongPress: bo'sh joy bor");
        int iDrag = kv.indexOf("pressed.code == Layouts.SPACE && spaceCursor && (drag.active() || !longFired)");
        expect(iDrag >= 0, "MOVE: surish faqat uzoq bosish ishlamagan bo'lsa boshlanadi (!longFired)");
        String dragPart = iDrag >= 0 ? kv.substring(iDrag, Math.min(kv.length(), iDrag + 700)) : "";
        int iAct = dragPart.indexOf("drag.active() && !was");
        expect(iAct >= 0 && dragPart.indexOf("handler.removeCallbacks(longPressTask)", iAct) > iAct
                && dragPart.indexOf("longFired = true", iAct) > iAct, "MOVE: surish boshlanganda longPressTask bekor, longFired");
        String lpt = kv.substring(Math.max(0, kv.indexOf("longPressTask = new Runnable")));
        int iOl = lpt.indexOf("listener.onLongKey(pressed)");
        expect(iOl >= 0 && lpt.indexOf("pressed = null", iOl) > iOl && lpt.indexOf("pressed = null", iOl) < iOl + 80,
                "longPressTask: onLongKey dan keyin pressed = null (qayta ishlamaydi, MOVE e'tiborsiz)");
        expect(kv.contains("if (pressed == null || pressedPointer < 0) return true;"), "MOVE: pressed == null — hech narsa");
        expect(kv.contains("spaceGlobe && layout.letters()"), "🌐 belgisi faqat harflar sahifasida chiziladi");

        System.out.println("LayoutGeometryTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
