package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1.9.0 integratsiya (F2 "Oson yoziş" + F3 DiffMarks), Android'siz:
 *  1) KeyboardView bosish oqimining nusxasi (Kv) + manba qo'riqchilari — sakrash filtri ⌫/takror, bo'sh joyda surish, variantlar,
 *     shift, parol, belgilar/raqamlar sahifasi, til almashishi bilan;
 *  2) TapFilter + TouchDecoder (haqiqiy <til>_letters.txt): resolve holatsiz, o'sha joydagi sakrash qo'shni harfga aylanmasligi;
 *  3) uzoq bosish vaqtlari (variantlar, ⌫ takrori, bo'sh joyni bosib turish — D-042), sozlama turlari bir xilligi;
 *  4) Theme.CONTRAST — KeyboardView/KeyPopupView/EmojiView/CandidateView/DiffMarks ranglari;
 *  5) DiffMarks + AlifboIME yig'ishi (nusxa): SpaceSplit, CrossLang/LayoutSwap sloti, PunctHints, WordAtCursor, katta harf, uzc;
 *  6) CandidateView belgilari hayoti (eski setSuggestions(w) belgilarni tozalaydi), TalkBack matni.
 *   java ... Release190Test <assets>
 */
public class Release190Test {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }
    static void note(String msg) { System.out.println("  kuzatuv: " + msg); }

    static String read(File f) throws IOException { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }
    static String squash(String s) { return s.replaceAll("\\s+", " "); }

    /** Metod tanasi: sarlavhadan keyingi birinchi "{" dan mos "}" gacha. */
    static String body(String src, String header) {
        int at = src.indexOf(header);
        if (at < 0) return "";
        int open = src.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < src.length(); i++) {
            char c = src.charAt(i);
            if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return src.substring(open, i + 1);
        }
        return "";
    }

    // ===================================================================================================================
    // KeyboardView nusxasi: startPress / releasePress / sirpanish / longPressTask / shift-chord / setTouchPrior (faqat filtrga
    // tegishli qismi). Har bir ko'chirilgan satr manbada borligi pastda tekshiriladi — manba o'zgarsa test yiqiladi.
    // ===================================================================================================================
    static final class Kv {
        TapFilter tapFilter;
        float[] filterPrior;
        String filterAlphabet;
        int priorSeq, typedSeq;
        boolean bounce, longFired, delSwipe, password;
        Layouts.Key pressed, moreKey;
        Layouts.Key rawDown;                          // keyAtDown: xom geometrik tugma (Kv'da dekoder yo'q — bosilgan tugmaning o'zi)
        float pressX, pressY;                         // Kv tugmalari joylashtirilmagan (w = 0) — "yaqin nuqta" mezoni o'chiq
        Layouts.Layout layout;
        long now;
        int haptics, sounds, previews, records;       // tebranish / ovoz / ko'rinish / decoder.record chaqiruvlari
        final List<String> out = new ArrayList<>();   // listener.onKey / onMoreKey / onLongKey natijasi
        // AlifboIME taqlidi: harf yozilgandan keyin keyingi harf ehtimollari (touchFor) — sync=false: ilova hali xabar qilmagan
        LetterModel lm;
        boolean sync = true;
        String word = "";

        void setTapFilter(boolean on) {
            if (!on) { tapFilter = null; return; }
            if (tapFilter == null) tapFilter = new TapFilter();
            tapFilter.reset();
            tapFilter.setLang(layout == null ? null : Lang.byId(layout.id));
        }
        void setPassword(boolean on) { if (on) tapFilter = null; password = on; }
        void setLayout(Layouts.Layout l) {
            layout = l;
            if (tapFilter != null) tapFilter.setLang(l == null ? null : Lang.byId(l.id));
            cancelPress();
        }
        void setTouchPrior(float[] p, String alphabet) {
            filterPrior = !password && layout != null && layout.letters() ? p : null;
            filterAlphabet = alphabet;
            priorSeq++;
        }
        void startPress(Layouts.Key k) {
            rawDown = k;
            pressed = k;
            longFired = false;
            delSwipe = false;
            bounce = k != null && tapFilter != null && rawDown != null && rawDown.code == Layouts.CHAR && rawDown.isLetter()
                    && tapFilter.drop(rawDown.text.charAt(0), pressX, pressY, rawDown.w, now,
                            priorSeq != typedSeq ? filterPrior : null, filterAlphabet);
            if (!bounce) haptics++;
            if (!bounce && k != null) sounds++;
            if (!bounce && k != null && k.code == Layouts.CHAR) previews++;
        }
        void releasePress() {
            Layouts.Key k = pressed;
            boolean wasBounce = bounce;
            bounce = false;
            pressed = null;
            if (tapFilter != null) {
                char w = k != null && k.code == Layouts.CHAR && k.isLetter() && !longFired && moreKey == null && !delSwipe ? k.text.charAt(0) : 0;
                boolean at = w != 0 && rawDown != null;
                tapFilter.up(w, at ? rawDown.text.charAt(0) : w, at ? pressX : Float.NaN, at ? pressY : Float.NaN, wasBounce, now);
            }
            if (delSwipe) { delSwipe = false; out.add("⌫söz"); word = ""; return; }
            if (moreKey != null) {
                Layouts.Key mk = moreKey;
                moreKey = null;
                out.add(mk.more[0]);
                return;
            }
            if (k != null && !longFired && !Layouts.disabled(k.code, password)) {
                if (wasBounce && k.code == Layouts.CHAR) return;
                if (k.code == Layouts.CHAR && k.isLetter()) records++;
                if (k.code == Layouts.CHAR) typedSeq = priorSeq;
                onKey(k);
            }
        }
        /** ACTION_MOVE: barmoq boshqa tugmaga sirpandi. */
        void slideTo(Layouts.Key k) {
            if (k != pressed && !longFired && !Layouts.repeats(pressed.code)) { rawDown = null; bounce = false; pressed = k; }
        }
        /** longPressTask (uzoq bosish vaqti o'tdi). */
        void longPress() {
            if (pressed == null) return;
            if (Layouts.repeats(pressed.code)) { longFired = true; out.add("⌫takror"); return; }
            longFired = true;
            if (pressed.code == Layouts.CHAR && pressed.more != null) { moreKey = pressed; return; }
            out.add("uzoq:" + name(pressed));
            pressed = null;
        }
        void delSwipe() { delSwipe = true; longFired = true; }
        void cursorDrag() { longFired = true; }
        /** ACTION_POINTER_DOWN: Shift ushlab turilibdi — Shift releasePress'siz modifikatorga aylanadi. */
        void shiftChord() { if (tapFilter != null) tapFilter.up((char) 0, now); pressed = null; }
        /** ACTION_POINTER_DOWN: ikki barmoq bilan tez yozish — oldingi tugma darhol yoziladi. */
        void rollover(Layouts.Key k) { if (pressed != null) releasePress(); startPress(k); }
        void cancelPress() { bounce = false; pressed = null; moreKey = null; }

        void onKey(Layouts.Key k) {
            if (k.code == Layouts.CHAR) {
                out.add(k.text);
                if (k.isLetter()) word += k.text; else word = "";
            } else { out.add(name(k)); word = ""; }
            if (sync && lm != null && layout != null && layout.letters()) {
                Lang l = Lang.byId(layout.id);
                setTouchPrior(lm.next(word, l.alphabet, null), l.alphabet);
            } else if (sync) setTouchPrior(null, null);
        }
        String typed() {
            StringBuilder sb = new StringBuilder();
            for (String s : out) if (s.length() == 1 && Character.isLetter(s.charAt(0))) sb.append(s);   // faqat harflar (⌫ ␣ ⇧ emas)
            return sb.toString();
        }
        /** Bitta oddiy bosish: t ms da bosildi, d ms ushlab turildi. */
        void tap(Layouts.Key k, long t, long d) { now = t; startPress(k); now = t + d; releasePress(); }
    }

    static String name(Layouts.Key k) {
        if (k == null) return "null";
        switch (k.code) {
            case Layouts.SPACE: return "␣";
            case Layouts.DEL: return "⌫";
            case Layouts.SHIFT: return "⇧";
            case Layouts.ENTER: return "⏎";
            default: return k.text == null ? String.valueOf(k.code) : k.text;
        }
    }

    static Layouts.Key key(Layouts.Layout l, String text) {
        for (List<Layouts.Key> r : l.rows) for (Layouts.Key k : r) if (k.code == Layouts.CHAR && text.equals(k.text)) return k;
        throw new IllegalArgumentException("tugma yo'q: " + text + " (" + l.id + ")");
    }

    static Layouts.Key code(Layouts.Layout l, int code) {
        for (List<Layouts.Key> r : l.rows) for (Layouts.Key k : r) if (k.code == code) return k;
        throw new IllegalArgumentException("tugma yo'q: " + code + " (" + l.id + ")");
    }

    static LetterModel letters(File assets, Lang l) throws IOException {
        File f = new File(assets, l.lettersFile());
        try (InputStream in = new FileInputStream(f)) { return LetterModel.load(in); }
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a.length > 0 ? a[0] : "app/src/main/assets");
        File src = new File(assets, "../java/uz/yangialifbo/keyboard");
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
        String kv = read(new File(src, "KeyboardView.java")), kvS = squash(kv);
        String ime = read(new File(src, "AlifboIME.java")), imeS = squash(ime);
        String cand = read(new File(src, "CandidateView.java")), candS = squash(cand);
        String setup = read(new File(src, "SetupActivity.java")), setupS = squash(setup);
        String emojiV = read(new File(src, "EmojiView.java"));
        String popupV = read(new File(src, "KeyPopupView.java"));

        // ================= 0. Manba qo'riqchilari: Kv nusxasi KeyboardView bilan bir xil =================
        String[] kvLines = {
            "bounce = k != null && tapFilter != null && rawDown != null && rawDown.code == Layouts.CHAR && rawDown.isLetter() && tapFilter.drop(rawDown.text.charAt(0), pressX, pressY, rawDown.w, SystemClock.uptimeMillis(), priorSeq != typedSeq ? filterPrior : null, filterAlphabet);",
            "if (haptics && !bounce) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);",
            "if (sound && !bounce && k != null) click(k.code);",
            "showPreview(bounce ? null : k);",
            "char w = k != null && k.code == Layouts.CHAR && k.isLetter() && !longFired && moreKey == null && !delSwipe ? k.text.charAt(0) : 0;",
            "boolean at = w != 0 && rawDown != null;",
            "tapFilter.up(w, at ? rawDown.text.charAt(0) : w, at ? pressX : Float.NaN, at ? pressY : Float.NaN, wasBounce, SystemClock.uptimeMillis());",
            "if (tapFilter != null) tapFilter.up((char) 0, SystemClock.uptimeMillis()); // Shift — boshqa tugma: keyingi harf sakrash emas shiftPointer = pressedPointer;",
            "rawDown = k; decodedDown = k; pressX = x; pressY = y;",
            "if (wasBounce && k.code == Layouts.CHAR) { invalidate(); return; }",
            "if (k.code == Layouts.CHAR) typedSeq = priorSeq;",
            "filterPrior = !password && layout != null && layout.letters() ? p : null;",
            "if (on) tapFilter = null;",
            "if (tapFilter != null) tapFilter.setLang(l == null ? null : Lang.byId(l.id));",
            "if (!on) { tapFilter = null; return; } if (tapFilter == null) tapFilter = new TapFilter(); tapFilter.reset(); tapFilter.setLang(layout == null ? null : Lang.byId(layout.id));",
            "rawDown = null; bounce = false;",
            "startPress(keyAtDown(e.getX(idx), e.getY(idx)), id, e.getX(idx));",
        };
        for (String l : kvLines) expect(kvS.contains(l), "KeyboardView manbasida nusxa satri yo'q (Kv eskirgan): " + l);
        String rel = squash(body(kv, "private void releasePress()"));
        int upAt = rel.indexOf("tapFilter.up("), mkNull = rel.indexOf("moreKey = null;"), dsAt = rel.indexOf("if (delSwipe)");
        expect(upAt > 0 && upAt < mkNull && upAt < dsAt, "releasePress: tapFilter.up moreKey/delSwipe tozalanishidan OLDIN (variant/surish harf deb yozilmasin)");
        int bAt = rel.indexOf("if (wasBounce"), tt = rel.indexOf("touchTyped("), ok = rel.indexOf("listener.onKey(k)");
        expect(bAt > 0 && bAt < tt && tt < ok, "releasePress: sakrash touchTyped va onKey dan oldin qaytadi");
        String cancel = squash(body(kv, "void cancelPress()"));
        expect(cancel.contains("bounce = false;"), "cancelPress: bounce tozalanadi");
        String sp = squash(body(kv, "private void startPress("));
        expect(sp.indexOf("bounce =") > 0 && sp.indexOf("bounce =") < sp.indexOf("performHapticFeedback"), "startPress: bounce tebranishdan oldin hisoblanadi");
        // AlifboIME: tartib — filtr, keyin parol (setPassword(true) filtrni yana o'chiradi)
        int tf = ime.indexOf("view.setTapFilter("), pw = ime.indexOf("view.setPassword(sensitiveField)");
        expect(tf > 0 && pw > tf, "AlifboIME: setTapFilter → setPassword tartibi");
        expect(imeS.contains("view.setTapFilter(prefs.getBoolean(Settings.TAP_FILTER, false) && !sensitiveField && !isTechnicalField(ei));"),
                "AlifboIME: filtr parol va texnik maydonda o'chiq");

        // ================= 1. Kv: TapFilter + bosish oqimi (haqiqiy uz harf modeli) =================
        Layouts.Layout uzL = Layouts.uzbek(true), ruL = Layouts.russian(true), sym = Layouts.symbols(), sym2 = Layouts.symbols2();
        LetterModel lmUz = letters(assets, Lang.UZ), lmRu = letters(assets, Lang.RU);
        Layouts.Key kS = key(uzL, "s"), kA = key(uzL, "a"), kL = key(uzL, "l"), kO = key(uzL, "o"), kM = key(uzL, "m"),
                kN = key(uzL, "n"), kK = key(uzL, "k"), kT = key(uzL, "t"), kSh = key(uzL, "ş"), kY = key(uzL, "y"), kX = key(uzL, "x");
        Layouts.Key space = code(uzL, Layouts.SPACE), del = code(uzL, Layouts.DEL), shift = code(uzL, Layouts.SHIFT);

        Kv k = fresh(uzL, lmUz);
        long t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO, kM}, 1000);
        int h0 = k.haptics, s0 = k.sounds, p0 = k.previews, r0 = k.records;
        k.tap(kM, t + 60, 40);                                       // salom|m — 60 ms dan keyin sakrash
        expect("salom".equals(k.typed()), "salom + 60 ms m — tashlanadi: " + k.typed());
        expect(k.haptics == h0 && k.sounds == s0 && k.previews == p0, "sakrash: tebranish, ovoz, kattalashgan harf yo'q");
        expect(k.records == r0, "sakrash: decoder.record (siljish o'rganish) chaqirilmaydi");
        k.tap(kN, t + 200, 60);
        expect("salomn".equals(k.typed()) && k.records == r0 + 1, "keyingi boshqa harf yoziladi va o'rganiladi");

        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kK, kA, kT}, 1000);
        k.tap(kT, t + 60, 40);
        expect("katt".equals(k.typed()), "kat + t (60 ms): qo'shaloq ehtimoli yuqori — yoziladi: " + k.typed());

        // ilova kursorni hali xabar qilmagan (prior eski) — DOUBLE_OK ro'yxati: o — o'tadi, ş — tashlanadi
        k = fresh(uzL, lmUz);
        k.sync = false;
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO}, 1000);
        k.tap(kO, t + 50, 40);
        expect("saloo".equals(k.typed()), "prior eski: o (DOUBLE_UZ da) — o'tadi: " + k.typed());
        k = fresh(uzL, lmUz);
        k.sync = false;
        t = typeWord(k, new Layouts.Key[]{kY, kA, kX, kSh}, 1000);
        k.tap(kSh, t + 50, 40);
        expect("yaxş".equals(k.typed()), "prior eski: ş (ro'yxatda yo'q) — tashlanadi: " + k.typed());

        // ⌫ orada: salom ⌫ m (⌫ dan 40 ms keyin) — sakrash emas
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO, kM}, 1000);
        k.tap(del, t + 20, 30);
        k.tap(kM, t + 90, 40);
        expect(k.out.contains("⌫") && k.typed().endsWith("m") && k.typed().length() == 6, "⌫ dan keyin o'sha harf — yoziladi: " + k.out);
        // ⌫ takrori (bosib turish) va ⌫ dan surish — keyingi harf sakrash hisoblanmaydi
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO, kM}, 1000);
        k.now = t + 10; k.startPress(del); k.longPress(); k.longPress(); k.now = t + 20; k.releasePress();
        k.tap(kM, t + 60, 40);
        expect(k.out.contains("⌫takror") && k.typed().endsWith("m") && k.typed().length() == 6, "⌫ takroridan keyin m — yoziladi: " + k.out);
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO, kM}, 1000);
        k.now = t + 10; k.startPress(del); k.delSwipe(); k.now = t + 20; k.releasePress();
        k.tap(kM, t + 60, 40);
        expect(k.out.contains("⌫söz") && k.typed().endsWith("m"), "⌫ dan surishdan keyin m — yoziladi: " + k.out);

        // bo'sh joy: oddiy bosish va kursor surish (CursorDrag) — keyingi harf sakrash emas, bo'sh joy hech qachon tashlanmaydi
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA}, 1000);
        k.tap(space, t + 10, 30);
        k.tap(space, t + 50, 30);
        expect(Collections.frequency(k.out, "␣") == 2, "bo'sh joy ikki marta tez — ikkalasi yoziladi");
        k.tap(kA, t + 90, 30);
        expect(k.typed().endsWith("a") && k.typed().length() == 3, "bo'sh joydan keyin a — yoziladi");
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA}, 1000);
        k.now = t + 5; k.startPress(space); k.cursorDrag(); k.now = t + 15; k.releasePress();
        k.tap(kA, t + 40, 30);
        expect("saa".equals(k.typed()) && !k.out.contains("␣"), "kursor surishdan keyin a — yoziladi, bo'sh joy yozilmaydi: " + k.out);

        // sakrab tushgan barmoq boshqa tugmaga sirpandi — o'sha tugma yoziladi
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO, kM}, 1000);
        k.now = t + 50; k.startPress(kM); k.slideTo(kN); k.now = t + 120; k.releasePress();
        expect("salomn".equals(k.typed()), "sakrash → sirpanish n ga — n yoziladi: " + k.typed());
        // sakrash ustida bosib turish — variantlar oynasi (ataylab), variant yoziladi; keyingi o'sha harf sakrash emas
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO, kM}, 1000);
        k.now = t + 50; k.startPress(kM); k.longPress(); k.now = t + 700; k.releasePress();
        expect(k.out.get(k.out.size() - 1).equals(kM.more[0]), "sakrash + bosib turish — variant (" + kM.more[0] + ") yoziladi: " + k.out);
        k.tap(kM, t + 740, 40);
        expect(k.out.get(k.out.size() - 1).equals("m"), "variantdan keyin m (40 ms) — yoziladi (up(0))");

        // Shift (oddiy bosish) orada — sakrash emas
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO, kM}, 1000);
        k.tap(shift, t + 10, 30);
        k.tap(kM, t + 60, 30);
        expect(k.typed().length() == 6, "Shift bosilgandan keyin m — yoziladi: " + k.out);
        // Shift-chord (Shift ushlab turilib harf): Shift releasePress'dan o'tmaydi — up(0) chaqirilmaydi
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO, kM}, 1000);
        k.now = t + 20; k.startPress(shift); k.shiftChord();
        k.now = t + 70; k.startPress(kM); k.now = t + 110; k.releasePress();
        expect(k.typed().length() == 6, "shift-chord: «salom» + (Shift ushlab, 70 ms) M — yoziladi (Shift → up(0)): " + k.out);
        // Shift-chord ichidagi ikkinchi harf: M (Shift bilan) yozildi, 60 ms dan keyin o'sha joyda sakrash — tashlanadi
        k.now = t + 170; k.startPress(kM); k.now = t + 200; k.releasePress();
        expect(k.typed().length() == 6, "shift-chord dan keyingi M sakrashi — tashlanadi: " + k.out);
        // Ikki barmoq (rollover): oldingi tugma POINTER_DOWN da yoziladi — o'sha harf 0 ms dt bilan keladi
        k = fresh(uzL, lmUz);
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO}, 1000);
        k.now = t + 30; k.startPress(kM); k.now = t + 60; k.rollover(kM); k.now = t + 100; k.releasePress();
        if (k.typed().length() == 5) note("ikki barmoq bilan bir xil tugma (m, m) — ikkinchisi tashlandi (dt≈0). Bitta tugmani ikki barmoq bilan bosish kam.");

        // parol: setTapFilter(true) dan keyin setPassword(true) — filtr yo'q, hamma bosish yoziladi
        k = fresh(uzL, lmUz);
        k.setPassword(true);
        t = typeWord(k, new Layouts.Key[]{kS, kA, kL, kO, kM}, 1000);
        k.tap(kM, t + 50, 30);
        expect(k.tapFilter == null && "salomm".equals(k.typed()), "parol: filtr o'chiq, takror harf yoziladi");
        k.setPassword(false);
        k.setTouchPrior(lmUz.next("salo", Lang.UZ.alphabet, null), Lang.UZ.alphabet);
        expect(k.tapFilter == null, "parol maydonidan keyin filtr faqat setTapFilter (onStartInputView) bilan qaytadi");
        k.setTapFilter(true);
        expect(k.tapFilter != null, "setTapFilter(true) — qayta yoqiladi");
        // parolda prior ham filtrga berilmaydi
        Kv kp = fresh(uzL, lmUz);
        kp.password = true;
        kp.setTouchPrior(lmUz.next("salo", Lang.UZ.alphabet, null), Lang.UZ.alphabet);
        expect(kp.filterPrior == null, "parol: filterPrior null");

        // belgilar va raqamlar sahifasi: til yo'q, prior yo'q — hech narsa tashlanmaydi; harf sahifasiga qaytganda til tiklanadi
        for (Layouts.Layout l : new Layouts.Layout[]{sym, sym2, Layouts.numpad(0), Layouts.numpad(1), Layouts.numpad(2), Layouts.edit()}) {
            expect(Lang.byId(l.id) == null && !l.letters(), l.id + ": til yo'q (TapFilter.setLang(null))");
            Kv ks = fresh(uzL, lmUz);
            ks.setLayout(l);
            ks.setTouchPrior(null, null);
            int n = 0, typed = 0;
            long tt0 = 1000;
            for (List<Layouts.Key> r : l.rows) for (Layouts.Key kk : r) {
                if (kk.code != Layouts.CHAR) continue;
                ks.tap(kk, tt0, 20); ks.tap(kk, tt0 + 50, 20); tt0 += 1000;
                n += 2;
            }
            for (String s : ks.out) if (s != null) typed++;
            expect(typed == n, l.id + ": har bir tez takroriy bosish yoziladi (" + typed + "/" + n + ")");
        }
        for (Layouts.Layout l : new Layouts.Layout[]{uzL, Layouts.uzbekCyrillic(true), ruL, Layouts.english(true)})
            expect(Lang.byId(l.id) != null && l.letters(), l.id + ": harf sahifasi — TapFilter tili bor");
        // til almashishi: uz → ru, ru harf modeli bilan
        k = fresh(uzL, lmUz);
        k.lm = lmRu;
        k.setLayout(ruL);
        Layouts.Key rT = key(ruL, "т"), rA = key(ruL, "а"), rK = key(ruL, "к"), rS = key(ruL, "с");
        t = typeWord(k, new Layouts.Key[]{rT, rA, rK}, 1000);
        k.tap(rK, t + 60, 30);
        expect("так".equals(k.typed()), "ru: так + к (60 ms) — tashlanadi: " + k.typed());
        k = fresh(ruL, lmRu);
        t = typeWord(k, new Layouts.Key[]{rK, key(ruL, "л"), rA, rS}, 1000);
        k.tap(rS, t + 60, 30);
        expect("класс".equals(k.typed()), "ru: клас + с — qo'shaloq (класс) yoziladi: " + k.typed());

        // ================= 2. TapFilter + TouchDecoder (haqiqiy harf modellari) =================
        final float W = 30f, H = 42f;
        TouchDecoder dz = TouchDecoder.grid(Lang.UZ, W, H);
        dz.setPrior(lmUz.next("sal", Lang.UZ.alphabet, null), Lang.UZ.alphabet);
        double ox = dz.offX(1), oy = dz.offY(1);
        int cnt = dz.count(1), pend = dz.pendingCount();
        java.util.Random rnd = new java.util.Random(7);
        for (int i = 0; i < 20000; i++) dz.resolve(rnd.nextFloat() * 12 * W, rnd.nextFloat() * 4 * H, rnd.nextInt(dz.size()));
        expect(dz.offX(1) == ox && dz.offY(1) == oy && dz.count(1) == cnt && dz.pendingCount() == pend,
                "TouchDecoder.resolve holatsiz — tashlangan bosish keyAtDown'da siljish statistikasiga tushmaydi");

        // O'sha joyga qayta tushgan sakrash (aqlli tegish yoqiq): birinchi bosish dekoder bilan c, sakrashda P(c|…c) < P_MIN.
        // 1.9.0 tester: filtr dekoder tanlagan harfni tekshirgan — dekoder sakrashni qo'shni harfga bursa, qo'shni harf YOZILGAN
        // (uz 12%, ru 22.5%). Endi KeyboardView kabi: qaror dekoderdan OLDIN, xom geometrik tugma va nuqta bo'yicha; o'tgan
        // bosishgina dekoderga boradi. Sakrash nuqtasi — aynan o'sha joy va undan ≤ 0.34 tugma eni siljigan (qo'shni tugmaga ham).
        java.util.Random jit = new java.util.Random(11);
        for (Lang l : Lang.ALL) {
            LetterModel lm = letters(assets, l);
            TouchDecoder d = TouchDecoder.grid(l, W, H);
            List<String> words = topWords(new File(assets, l.words), 3000);
            long eligible = 0, leak = 0, kept = 0, oldLeak = 0, edge = 0;
            Map<String, Integer> pairs = new HashMap<>();
            TapFilter f = new TapFilter(), old = new TapFilter();
            f.setLang(l);
            old.setLang(l);
            for (String w : words) {
                for (int i = 0; i < w.length(); i++) {
                    char c = w.charAt(i);
                    int kc = -1;
                    for (int q = 0; q < d.size(); q++) if (d.charAt(q) == c) { kc = q; break; }
                    if (kc < 0) continue;
                    float[] p1 = lm.next(w.substring(0, i), l.alphabet, null);
                    float[] p2 = lm.next(w.substring(0, i + 1), l.alphabet, null);
                    int ci = l.alphabet.indexOf(c);
                    if (ci < 0 || p2[ci] >= TapFilter.P_MIN) continue;      // qo'shaloq ehtimoli yuqori — sakrash ham o'tadi (to'g'ri)
                    float cx = 0, cy = 0;
                    for (int r = 0; r < l.rows.length; r++) {
                        int j = l.rows[r].indexOf(c);
                        if (j >= 0) { cx = (l.rowShift[r] + j + 0.5f) * W; cy = (r + 0.5f) * H; break; }
                    }
                    for (int gx = -4; gx <= 4; gx++) for (int gy = -4; gy <= 4; gy++) {
                        float x = cx + gx * 0.11f * W, y = cy + gy * 0.11f * H;
                        if (d.nearest(x, y) != kc) continue;
                        d.setPrior(p1, l.alphabet);
                        if (d.resolve(x, y, kc) != kc) continue;           // birinchi bosish boshqa harf bo'lgan
                        for (int b = 0; b < 2; b++) {
                            float bx = x, by = y;
                            if (b == 1) { bx += (jit.nextFloat() * 2 - 1) * 0.24f * W; by += (jit.nextFloat() * 2 - 1) * 0.24f * H; }
                            int raw = d.nearest(bx, by);
                            if (raw < 0) continue;
                            if (raw != kc) edge++;
                            f.up(c, c, x, y, false, 1000);
                            boolean drop = f.drop(d.charAt(raw), bx, by, W, 1060, p2, l.alphabet);
                            d.setPrior(p2, l.alphabet);
                            int r2 = d.resolve(bx, by, raw);
                            old.up(c, 1000);                                // eski: dekoder tanlagan harf bo'yicha
                            if (!old.drop(d.charAt(r2), 1060, p2, l.alphabet) && r2 != kc) oldLeak++;
                            eligible++;
                            if (drop) continue;
                            if (r2 == kc) { kept++; continue; }
                            leak++;
                            String key = c + "→" + d.charAt(r2);
                            Integer o = pairs.get(key);
                            pairs.put(key, o == null ? 1 : o + 1);
                        }
                    }
                }
            }
            double rate = eligible == 0 ? 0 : 100.0 * leak / eligible, keptR = eligible == 0 ? 0 : 100.0 * kept / eligible;
            System.out.printf(Locale.ROOT, "  %s: o'sha joydagi sakrash — qo'shni harf %.2f%% (oldin %.1f%%), takror harf %.2f%% (%d bosish, %d tasi "
                    + "qo'shni tugmaga tushgan)%s%n", l.id, rate, 100.0 * oldLeak / Math.max(1, eligible), keptR, eligible, edge,
                    pairs.isEmpty() ? "" : "; " + top(pairs, 5));
            expect(eligible > 100000, l.id + ": sakrash namunasi yetarli: " + eligible);
            expect(oldLeak > 0, l.id + ": eski usul (dekoder harfi) qo'shni harfga o'tishni ko'rsatadi — test haqiqiy holatni qamraydi");
            expect(rate <= 1.0, String.format(Locale.ROOT, "%s: o'sha joydagi sakrashning %.2f%% i QO'SHNI harf bo'lib yoziladi", l.id, rate));
            expect(keptR <= 1.0, String.format(Locale.ROOT, "%s: o'sha joydagi sakrashning %.2f%% i takror harf bo'lib yoziladi", l.id, keptR));
        }
        // Qo'sh harf saqlash: qo'shaloq ehtimoli yuqori (kat|t, al|l) — o'sha joyda ikkinchi bosish yoziladi (dekoder c ni qoldiradi)
        {
            TouchDecoder d = TouchDecoder.grid(Lang.UZ, W, H);
            TapFilter f = new TapFilter();
            f.setLang(Lang.UZ);
            String[][] dbl = {{"kat", "t"}, {"al", "l"}, {"muham", "m"}, {"yil", "l"}};
            for (String[] p : dbl) {
                char c = p[1].charAt(0);
                int kc = -1;
                for (int q = 0; q < d.size(); q++) if (d.charAt(q) == c) { kc = q; break; }
                float cx = 0, cy = 0;
                for (int r = 0; r < Lang.UZ.rows.length; r++) {
                    int j = Lang.UZ.rows[r].indexOf(c);
                    if (j >= 0) { cx = (Lang.UZ.rowShift[r] + j + 0.5f) * W; cy = (r + 0.5f) * H; break; }
                }
                float[] p2 = lmUz.next(p[0], Lang.UZ.alphabet, null);       // birinchi c yozilgan ("kat"), ikkinchisi uchun ehtimol
                f.up(c, c, cx, cy, false, 1000);
                d.setPrior(p2, Lang.UZ.alphabet);
                expect(!f.drop(c, cx, cy, W, 1060, p2, Lang.UZ.alphabet) && d.resolve(cx, cy, kc) == kc,
                        "qo'shaloq " + p[0] + "|" + c + " — o'sha joyda ikkinchi bosish yoziladi");
            }
        }

        // ================= 3. Uzoq bosish vaqtlari =================
        int[] systems = {100, 400, 500, 501, 1000, 1500, 3000};
        for (int ch : TapFilter.LONG_CHOICES) for (int sys : systems) {
            int lp = TapFilter.longPressMs(ch, sys), rs = TapFilter.repeatStartMs(lp), rm = TapFilter.repeatMs(lp);
            String w = "tanlov " + ch + ", tizim " + sys + ": ";
            expect(lp >= 350 && lp <= 1500, w + "uzoq bosish 350…1500 (sakrash ≤ 120 ms variantlar oynasini ochmaydi): " + lp);
            expect(rs >= 380 && rs >= lp + 30, w + "⌫ takrori uzoq bosishdan keyin boshlanadi: " + rs);
            expect(rm == 50 || rm == 100, w + "takror qadami 50/100: " + rm);
        }
        expect(TapFilter.longPressMs(TapFilter.LONG_AUTO, 400) == 350 && TapFilter.repeatStartMs(350) == 380 && TapFilter.repeatMs(350) == 50,
                "Avto (tizim standart) — 1.8.0 bilan aynan bir xil: 350 / 380 / 50");
        // KeyboardView: bitta longPressTask — harf variantlari, ⌫ takrori va bo'sh joyni bosib turish (D-042: til almashtirish) hammasi sozlamaga bo'ysunadi
        expect(kvS.contains("handler.postDelayed(longPressTask, Layouts.repeats(k.code) ? repeatStartMs : longPressMs);"), "startPress: takror — repeatStartMs, qolgani — longPressMs");
        expect(kvS.contains("if (k != null && hasLongPress(k) && !Layouts.repeats(k.code)) handler.postDelayed(longPressTask, longPressMs);"), "sirpanish: longPressMs");
        expect(kvS.contains("handler.postDelayed(this, repeatMs);"), "⌫ takrori: repeatMs");
        expect(squash(body(kv, "private boolean hasLongPress(")).contains("k.code == Layouts.SPACE"), "bo'sh joy bosib turiladi (D-042) — o'sha longPressTask");
        Matcher lit = Pattern.compile("postDelayed\\([^;]*\\b\\d{2,}\\b").matcher(kv);
        expect(!lit.find(), "KeyboardView'da raqamli kechikish qolmagan (hammasi sozlamadan)");
        // EmojiView ⌫ takrori va CandidateView bosib turish — o'sha sozlamadan (yagona manba TapFilter), Avto — eski qiymatlar
        String emS = squash(emojiV);
        expect(!emojiV.contains("REPEAT_START_MS") && emS.contains("handler.postDelayed(repeat, repeatStartMs);")
                && emS.contains("handler.postDelayed(this, repeatMs);")
                && emS.contains("repeatStartMs = TapFilter.repeatStartMs(ms); repeatMs = TapFilter.repeatMs(ms);"), "EmojiView ⌫ takrori — TapFilter.repeatStartMs/repeatMs");
        expect(emS.contains("private int repeatStartMs = TapFilter.repeatStartMs(TapFilter.longPressMs(TapFilter.LONG_AUTO, 0)), repeatMs = TapFilter.repeatMs(TapFilter.longPressMs(TapFilter.LONG_AUTO, 0));")
                && TapFilter.repeatStartMs(TapFilter.longPressMs(TapFilter.LONG_AUTO, 0)) == 380 && TapFilter.repeatMs(TapFilter.longPressMs(TapFilter.LONG_AUTO, 0)) == 50,
                "EmojiView standart (Avto) — 380 / 50, 1.8.0 bilan bir xil");
        expect(!cand.contains("tools ? 450 : 600") && candS.contains("handler.postDelayed(longPress, tools ? holdToolMs : holdWordMs);")
                && candS.contains("holdWordMs = TapFilter.holdMs(HOLD_WORD_MS, ms); holdToolMs = TapFilter.holdMs(HOLD_TOOL_MS, ms);")
                && candS.contains("static final int HOLD_WORD_MS = 600, HOLD_TOOL_MS = 450;"), "CandidateView bosib turish — TapFilter.holdMs");
        expect(imeS.contains("candidates.setLongPress(view.longPressMs());") && imeS.contains("emojiView.setLongPress(view.longPressMs());"),
                "AlifboIME: takliflar qatori va emoji paneliga uzoq bosish uzatiladi");
        for (int ch : TapFilter.LONG_CHOICES) {
            int lp = TapFilter.longPressMs(ch, 400);
            expect(TapFilter.holdMs(600, lp) >= lp && TapFilter.holdMs(450, lp) >= lp, "tanlov " + ch + ": takliflar bosib turish uzoq bosishdan qisqa emas");
        }
        expect(TapFilter.holdMs(600, TapFilter.longPressMs(TapFilter.LONG_AUTO, 500)) == 600
                && TapFilter.holdMs(450, TapFilter.longPressMs(TapFilter.LONG_AUTO, 500)) == 450, "Avto (tizim standart) — takliflar 600 / 450 o'zgarmaydi");
        expect(TapFilter.holdMs(600, 900) == 900 && TapFilter.holdMs(450, 900) == 900, "Uzun (0,9 s) — takliflar ham 900");
        // AlifboIME har maydon ochilganda o'qiydi (SetupActivity'dagi o'zgarish keyingi maydonda qo'llanadi)
        String start = squash(body(ime, "public void onStartInputView("));
        expect(start.contains("view.setLongPress(TapFilter.longPressMs(prefs.getInt(Settings.LONG_PRESS, TapFilter.LONG_AUTO), android.view.ViewConfiguration.getLongPressTimeout()));")
                && start.contains("view.setSound(prefs.getBoolean(Settings.KEY_SOUND, false));") && start.contains("applyTheme();")
                && start.contains("prefs.getInt(Settings.KEY_SIZE, KeySize.DEFAULT)"), "onStartInputView: uzoq bosish, ovoz, mavzu, o'lcham har maydonda qayta o'qiladi");

        // Sozlama turlari bir xil (getInt ↔ putInt …) — aks holda ClassCastException
        Map<String, Set<String>> types = new HashMap<>();
        File[] javas = src.listFiles();
        Pattern pt = Pattern.compile("(?:put|get)(Int|String|Boolean|Float|Long|StringSet)\\(\\s*Settings\\.([A-Z_]+)");
        Pattern tg = Pattern.compile("toggle\\(\\s*prefs\\s*,\\s*Settings\\.([A-Z_]+)");
        for (File f : javas) {
            if (!f.getName().endsWith(".java")) continue;
            String s = read(f);
            Matcher m = pt.matcher(s);
            while (m.find()) add(types, m.group(2), m.group(1));
            m = tg.matcher(s);
            while (m.find()) add(types, m.group(1), "Boolean");
        }
        for (String key : new String[]{"LONG_PRESS", "TAP_FILTER", "KEY_SOUND", "KEY_SIZE", "THEME", "HAPTICS"}) {
            Set<String> ty = types.get(key);
            expect(ty != null && ty.size() == 1, "Settings." + key + " — bitta tur: " + ty);
        }
        for (Map.Entry<String, Set<String>> e : types.entrySet())
            expect(e.getValue().size() == 1, "Settings." + e.getKey() + " turlari aralash: " + e.getValue());
        // "Keksalar uçun": qiymatlar haqiqiy tanlovlar ichida
        String elder = setupS.substring(Math.max(0, setupS.indexOf("Button elder")), Math.max(0, setupS.indexOf("recreate();")) + 11);
        expect(elder.contains("putInt(Settings.KEY_SIZE, KeySize.XL)") && elder.contains("putString(Settings.THEME, Theme.CONTRAST)")
                && elder.contains("putInt(Settings.LONG_PRESS, 600)") && elder.contains("putBoolean(Settings.TAP_FILTER, true)")
                && elder.contains("recreate();"), "Keksalar uçun: XL, CONTRAST, 600, filtr, recreate()");
        boolean in600 = false;
        for (int c : TapFilter.LONG_CHOICES) in600 |= c == 600;
        expect(in600, "600 — LONG_CHOICES ichida (tanlash oynasida belgilangan ko'rinadi)");
        expect(Theme.preset(Theme.CONTRAST, false).id.equals(Theme.CONTRAST), "Theme.preset(CONTRAST) — o'zi");

        // ================= 4. Theme.CONTRAST — barcha View'lar =================
        Theme hc = Theme.preset(Theme.CONTRAST, true);
        Theme hcDay = Theme.preset(Theme.CONTRAST, false);
        expect(hc.bg == hcDay.bg && hc.text == hcDay.text && hc.accent == hcDay.accent, "CONTRAST kunduz/tun bir xil");
        // KeyboardView
        cr(hc.text, hc.key, 7, "KeyboardView: harf / tugma");
        cr(hc.text, hc.keySpecial, 7, "KeyboardView: yozuv / maxsus tugma");
        cr(hc.text, hc.keyPressed, 7, "KeyboardView: harf / bosilgan tugma");
        cr(hc.hint, hc.key, 4.5, "KeyboardView: burchak belgisi / tugma");
        cr(hc.onAccent, hc.accent, 7, "KeyboardView: Enter yozuvi / urg'u");
        cr(hc.divider, hc.bg, 3, "KeyboardView: chegara / fon");
        cr(hc.divider, hc.key, 3, "KeyboardView: chegara / tugma");
        cr(hc.divider, hc.keySpecial, 3, "KeyboardView: chegara / maxsus tugma");
        cr(hc.divider, hc.keyPressed, 3, "KeyboardView: chegara / bosilgan tugma");
        expect(kvS.contains("if (theme.outline) {") && kvS.contains("outlinePaint.setColor(theme.divider);"), "KeyboardView chegarani chizadi");
        // KeyPopupView (bosilgan harf, variantlar oynasi) — doim divider chizig'i bilan
        cr(hc.text, hc.popup, 7, "KeyPopupView: harf / oyna");
        cr(hc.onAccent, hc.accent, 7, "KeyPopupView: tanlangan variant");
        cr(hc.divider, hc.popup, 3, "KeyPopupView: chegara / oyna");
        cr(hc.divider, hc.key, 3, "KeyPopupView: chegara / ostidagi tugma (oyna = tugma rangi)");
        expect(popupV.contains("fill.setColor(theme.divider);"), "KeyPopupView chegara chizig'i bor");
        // CandidateView
        cr(hc.text, hc.bg, 7, "CandidateView: taklif / fon");
        cr(hc.hint, hc.bg, 7, "CandidateView: maslahat, asboblar / fon");
        cr(hc.text, hc.keyPressed, 7, "CandidateView: bosilgan taklif");
        cr(hc.text, hc.keySpecial, 7, "CandidateView: tanlov tugmasi");
        cr(hc.hint, hc.keySpecial, 4.5, "CandidateView: hint / tanlov tugmasi");
        cr(hc.onAccent, hc.accent, 7, "CandidateView: tanlangan yo'nalish");
        cr(DiffMarks.color(hc), hc.bg, 7, "DiffMarks belgisi / fon (AAA)");
        cr(DiffMarks.color(hc), hc.keyPressed, 4.5, "DiffMarks belgisi / bosilgan taklif");
        // EmojiView (ranglar KeyboardView accessor'lari orqali)
        cr(hc.text, hc.key, 7, "EmojiView: böşliq yozuvi / tugma");
        cr(hc.text, hc.keySpecial, 7, "EmojiView: ABC, ⌫ / tugma");
        cr(hc.text, hc.keyPressed, 7, "EmojiView: bosilgan");
        cr(hc.hint, hc.bg, 4.5, "EmojiView: «Hali emoji yöq» / fon");
        cr(hc.accent, hc.bg, 3, "EmojiView: tanlangan tab chizig'i / fon");
        // EmojiView yuqori kontrastda: tugma to'ldirishi fondan < 3:1 (Theme izohi — matematik chegara), shuning uchun chegara chizig'i
        String emSq = squash(emojiV);
        expect(emSq.contains("outline = t != null && t.outline;") && emSq.contains("outlinePaint.setColor(divider);"), "EmojiView.applyTheme: outline bayrog'i va divider rangi");
        expect(emSq.contains("if (outline) c.drawRoundRect(rect, 6 * dp, 6 * dp, outlinePaint);"), "EmojiView: pastki tugmalar chegarasi chiziladi");
        expect(emSq.contains("if (outline) c.drawRoundRect(rect, 8 * dp, 8 * dp, outlinePaint);"), "EmojiView: bosilgan emoji katagi chegarasi");
        expect(emSq.contains("fill.setColor(outline ? divider : keyBgSpecial);"), "EmojiView: tablar ajratuvchisi yuqori kontrastda divider rangida");
        cr(hc.divider, hc.bg, 3, "EmojiView: tugma chegarasi va ajratuvchi / fon");
        cr(hc.divider, hc.key, 3, "EmojiView: chegara / böşliq tugmasi");
        cr(hc.divider, hc.keySpecial, 3, "EmojiView: chegara / ABC, ⌫");
        cr(hc.divider, hc.keyPressed, 3, "EmojiView: chegara / bosilgan");
        // barcha mavzularda: belgi rangi matn rangidan farq qiladi (aks holda faqat chiziq qoladi)
        for (String[] th : Theme.ALL) for (boolean night : new boolean[]{false, true}) {
            Theme x = Theme.preset(th[0], night);
            int mc = DiffMarks.color(x);
            expect(mc != x.text, th[0] + (night ? "/tun" : "/kun") + ": belgi rangi matn rangiga teng emas");
            double pk = Theme.contrast(mc, x.keyPressed);
            if (pk < 3) note(String.format(Locale.ROOT, "%s%s: bosilgan taklifda belgi / keyPressed %.2f:1 (< 3)", th[0], night ? "/tun" : "/kun", pk));
        }

        // ================= 5. DiffMarks + AlifboIME yig'ishi (haqiqiy ma'lumot) =================
        String[] imeMarks = {
            "String typed = inside ? rec.word() : c.prefix;",
            "int[][] marks = new int[s.length][];",
            "if (s[i] == null || (e != null && s[i].equals(e)) || (punctShown != null && s[i].equals(punctShown.shown))) continue;",
            "if (swapShown != null && s[i].equals(swapShown)) marks[i] = DiffMarks.marks(swapTyped, s[i], lp.lang);",
            "else if (!typed.isEmpty()) marks[i] = DiffMarks.marks(typed, s[i], lp.lang);",
            "candidates.setSuggestions(s, marks);",
        };
        for (String l : imeMarks) expect(imeS.contains(l), "AlifboIME manbasida nusxa satri yo'q (marksFor eskirgan): " + l);
        Matcher two = Pattern.compile("candidates\\.setSuggestions\\(([^;]*)\\);").matcher(ime);
        int twoArg = 0, oneArg = 0;
        // 2.0 F2: surilgan so'z muqobillari — setSuggestions(gestureAlts, null): null ham belgilarni tozalaydi
        while (two.find()) { if (two.group(1).trim().endsWith(", null")) continue; if (two.group(1).contains(",")) twoArg++; else { oneArg++; expect("NONE".equals(two.group(1).trim()), "bir argumentli setSuggestions faqat NONE bilan: " + two.group(1)); } }
        expect(twoArg == 1 && oneArg >= 1, "setSuggestions(s, marks) bitta joyda, qolgani setSuggestions(NONE) (belgilar tozalanadi)");

        LanguagePack uz = LanguagePack.load(Lang.UZ, op), uzc = LanguagePack.load(Lang.UZ_CYRL, op);
        LanguagePack en = LanguagePack.load(Lang.EN, op), ru = LanguagePack.load(Lang.RU, op);
        Predictor pu = predictor(uz), pc = predictor(uzc);

        // 5.1 tiklash taklifi (togri → töğri) — oxirgi so'z, katta harf
        String[] row = pu.predict(Predictor.context("Men togri"), 3, false);
        int[][] mk = marksFor(row, null, null, null, null, "togri", Lang.UZ);
        int at = indexOf(row, "töğri");
        expect(at >= 0 && Arrays.equals(mk[at], new int[]{1, 2}), "togri → töğri [1, 2]: " + Arrays.toString(row));
        row = pu.predict(Predictor.context("Togri"), 3, false);
        at = indexOf(row, "Töğri");
        mk = marksFor(row, null, null, null, null, "Togri", Lang.UZ);
        expect(at >= 0 && Arrays.equals(mk[at], new int[]{1, 2}), "gap boshi Togri → Töğri [1, 2]: " + Arrays.toString(row));
        int[] up = DiffMarks.marks("TOGRI", "TÖĞRI", Lang.UZ);
        expect(Arrays.equals(up, new int[]{1, 2}) && "ö, ğ".equals(DiffMarks.spoken("TÖĞRI", up)), "CAPS: TOGRI → TÖĞRI [1, 2], TalkBack kichik harf");
        expect(DiffMarks.marks("TOŞKENT", "Toşkent", Lang.UZ).length == 0, "faqat katta-kichik farqi — belgisiz");

        // 5.2 uzc kirill: кандай → қандай
        row = pc.predict(Predictor.context("кандай"), 3, false);
        at = indexOf(row, "қандай");
        mk = marksFor(row, null, null, null, null, "кандай", Lang.UZ_CYRL);
        expect(at >= 0 && Arrays.equals(mk[at], new int[]{0}), "uzc: кандай → қандай [0]: " + Arrays.toString(row));
        expect(Arrays.equals(DiffMarks.marks("узбекистон", "ўзбекистон", Lang.UZ_CYRL), new int[]{0}), "uzc: узбекистон → ўзбекистон [0]");
        expect(Arrays.equals(DiffMarks.marks("Хамма", "Ҳамма", Lang.UZ_CYRL), new int[]{0}), "uzc: Хамма → Ҳамма [0]");

        // 5.3 SpaceSplit (ikki so'zli taklif): qo'shilgan bo'sh joy belgilanmaydi, xato harf — belgilanadi
        expect(DiffMarks.marks("kitoboldim", "kitob oldim", Lang.UZ).length == 0, "kitoboldim → kitob oldim — belgisiz");
        expect(Arrays.equals(DiffMarks.marks("kitobildim", "kitob oldim", Lang.UZ), new int[]{6}), "kitobildim → kitob oldim — [6] (o)");
        for (String glued : new String[]{"Salomqalaysan", "salomqalaysan", "menhamkelaman", "rahmatkatta", "bugunkeldim"}) {
            String[] r = pu.predict(Predictor.context(glued), 3, false);
            int[][] m = marksFor(r, null, null, null, null, glued, Lang.UZ);
            for (int i = 0; i < r.length; i++) {
                if (r[i] == null || r[i].indexOf(' ') < 0) continue;
                boolean noSpace = true;
                if (m[i] != null) for (int x : m[i]) noSpace &= r[i].charAt(x) != ' ';
                expect(noSpace, glued + " → «" + r[i] + "»: bo'sh joy belgilanmaydi " + Arrays.toString(m[i]));
                if (r[i].replace(" ", "").equalsIgnoreCase(glued))
                    expect(m[i] == null || m[i].length == 0, glued + " → «" + r[i] + "»: faqat bo'sh joy qo'shilgan — belgisiz " + Arrays.toString(m[i]));
            }
        }

        // 5.4 CrossLang / LayoutSwap sloti (swapTyped bilan, prefiks bo'sh bo'lsa ham — so'zdan keyin bo'sh joy)
        LayoutSwap.Words wUz = LayoutSwap.Words.load(new FileInputStream(new File(assets, "swap_uz.txt")));
        LayoutSwap.Words wRu = LayoutSwap.Words.load(new FileInputStream(new File(assets, "swap_ru.txt")));
        LayoutSwap.Known kEn = known(en.dict), kRu = known(ru.dict);
        String cl = CrossLang.decide("yaxshimisiz", Lang.EN, Lang.UZ, wUz, kEn, false);
        expect("yaxşimisiz".equals(cl), "CrossLang en: yaxshimisiz → " + cl);
        String[] sw = {"yaxshimisiz", cl, "yes"};
        mk = marksFor(sw, null, null, cl, "yaxshimisiz", "yaxshimisiz", Lang.EN);
        expect(Arrays.equals(mk[1], new int[]{3}) && (mk[0] == null || mk[0].length == 0), "CrossLang sloti: [3] (ş), yozilgan so'z o'zi — belgisiz");
        mk = marksFor(new String[]{null, cl, null}, null, null, cl, "yaxshimisiz", "", Lang.EN);
        expect(Arrays.equals(mk[1], new int[]{3}), "bo'sh joydan keyin (prefiks bo'sh) — swap sloti swapTyped bilan belgilanadi");
        String ls = LayoutSwap.decide("ghbdtn", Lang.EN, Lang.RU, wRu, kEn);
        mk = marksFor(new String[]{"ghbdtn", ls, null}, null, null, ls, "ghbdtn", "ghbdtn", Lang.EN);
        expect("привет".equals(ls) && (mk[1] == null || mk[1].length == 0), "LayoutSwap ghbdtn → привет — boshqa yozuv, belgisiz");
        String ls2 = LayoutSwap.decide("ыфдщь", Lang.RU, Lang.UZ, wUz, kRu);
        mk = marksFor(new String[]{null, ls2, null}, null, null, ls2, "ыфдщь", "ыфдщь", Lang.RU);
        expect("salom".equals(ls2) && (mk[1] == null || mk[1].length == 0), "LayoutSwap ыфдщь → salom — belgisiz");
        String cap = CrossLang.decide("Yaxshimisiz", Lang.EN, Lang.UZ, wUz, kEn, true);
        if (cap != null) expect(Arrays.equals(DiffMarks.marks("Yaxshimisiz", cap, Lang.EN), new int[]{3}), "CrossLang katta harf: " + cap);

        // 5.5 PunctHints sloti va emoji — belgisiz (DiffMarks o'zi ", lekin" ni belgilagan bo'lardi)
        final Suggester ud = uz.dict;
        PunctHints.Dict dUz = new PunctHints.Dict() { @Override public boolean contains(String q) { return ud.freq(q) > 0; } };
        PunctHints.Hint ph = PunctHints.find("Men bordim lekin", Lang.UZ, dUz, 0);
        expect(ph != null && ", lekin".equals(ph.shown), "PunctHints: «, lekin» — " + (ph == null ? null : ph.shown));
        if (ph != null) {
            expect(DiffMarks.marks("lekin", ph.shown, Lang.UZ).length > 0, "(nazorat) DiffMarks «lekin → , lekin» ni belgilaydi — shuning uchun o'tkazib yuboriladi");
            mk = marksFor(new String[]{"lekin", ph.shown, "😊"}, "😊", ph.shown, null, null, "lekin", Lang.UZ);
            expect((mk[1] == null) && (mk[2] == null), "tinish maslahati va emoji — belgisiz");
        }

        // 5.6 WordAtCursor: kursor so'z ichida — rec.word() bilan (chap qism emas)
        WordAtCursor rec = WordAtCursor.find("Men tog", "ri aytdim");
        expect(rec != null && rec.inside() && "togri".equals(rec.word()), "WordAtCursor: tog|ri → togri");
        if (rec != null) {
            String[] rr = pu.predict(Predictor.context(rec.contextText("Men tog")), 3, false);
            mk = marksFor(rr, null, null, null, null, rec.word(), Lang.UZ);
            at = indexOf(rr, "töğri");
            expect(at >= 0 && Arrays.equals(mk[at], new int[]{1, 2}), "söz ustida: togri → töğri [1, 2]: " + Arrays.toString(rr));
            expect(DiffMarks.marks("tog", "töğri", Lang.UZ).length == 2, "(nazorat) chap qism bilan ham [1, 2]");
        }

        // 5.7 Haqiqiy takliflar bo'yicha invariantlar (uz/uzc): o'sib boruvchi, chegarada, bo'sh joy yo'q, sof davomda yo'q, TalkBack mos
        String[] inputs = {"togri", "ozbekiston", "kitobimdq", "rahmt", "Salomqalaysan", "yaxshi", "maktabga", "Toshkent", "gozal", "qalesan",
                "korishguncha", "bilmadm", "xop", "yoq", "ishlayapman", "o'g'il", "Ozbekiston", "MEN", "2026", "kit", "тoshkent", "salom,"};
        int checked = 0, marked = 0;
        for (String in : inputs) for (Predictor p : new Predictor[]{pu}) for (int sh = 0; sh < 2; sh++) {
            Predictor.Context c = Predictor.context(in);
            String[] r = p.predict(c, 3, sh == 1);
            int[][] m = marksFor(r, null, null, null, null, c.prefix, Lang.UZ);
            for (int i = 0; i < r.length; i++) {
                if (r[i] == null) continue;
                checked++;
                int[] x = m[i] == null ? DiffMarks.NONE : m[i];
                boolean okR = true;
                for (int j = 0; j < x.length; j++) okR &= x[j] >= 0 && x[j] < r[i].length() && (j == 0 || x[j] > x[j - 1]) && !Character.isWhitespace(r[i].charAt(x[j]));
                expect(okR, in + " → " + r[i] + ": noto'g'ri indekslar " + Arrays.toString(x));
                if (x.length > 0) marked++;
                expect((x.length > 0) == (DiffMarks.spoken(r[i], x) != null), in + " → " + r[i] + ": TalkBack matni belgilarga mos");
                if (r[i].toLowerCase(Locale.ROOT).startsWith(c.prefix.toLowerCase(Locale.ROOT)))
                    expect(x.length == 0, in + " → " + r[i] + ": sof davom — belgisiz " + Arrays.toString(x));
            }
        }
        for (String in : new String[]{"кандай", "узбекистон", "рахмат", "хамма", "яхши"}) {
            String[] r = pc.predict(Predictor.context(in), 3, false);
            int[][] m = marksFor(r, null, null, null, null, in, Lang.UZ_CYRL);
            for (int i = 0; i < r.length; i++) if (r[i] != null && m[i] != null && m[i].length > 0) {
                marked++;
                boolean cyr = true;
                for (int x : m[i]) cyr &= r[i].charAt(x) >= 0x0400 && r[i].charAt(x) <= 0x04FF;
                expect(cyr, "uzc " + in + " → " + r[i] + ": belgilar kirill harflarida");
            }
        }
        expect(checked > 30 && marked > 5, "haqiqiy takliflar tekshirildi: " + checked + ", belgilangan: " + marked);

        // ================= 6. CandidateView: belgilar hayoti (nusxa) =================
        String[] cvLines = {
            "void setSuggestions(String[] w) { setSuggestions(w, null); }",
            "words = w == null ? new String[0] : w; marks = m;",
            "return m != null && idx < m.length && m[idx] != null && m[idx].length > 0 && idx < words.length && words[idx] != null ? m[idx] : null;",
            "if (searchShown() || choices != null || hint != null || numberShown() || toolsShown() || slot < 0 || slot >= SLOTS) return name;",
            "return sp == null ? name : name + \", \" + MARK_SPOKEN + \": \" + sp;",
            "n.setContentDescription(slotSpeech(id, name));",
            "ev.setContentDescription(slotSpeech(slot, name));",
        };
        for (String l : cvLines) expect(candS.contains(l), "CandidateView manbasida nusxa satri yo'q (Cv eskirgan): " + l);
        Matcher wa = Pattern.compile("(?<![\\w.])words\\s*=(?!=)").matcher(body(cand, "final class CandidateView"));
        int wAssign = 0;
        while (wa.find()) wAssign++;
        // maydon e'loni + setSuggestions + setNumber(String words…) ichidagi parametr — 3
        expect(wAssign == 3, "CandidateView: words faqat setSuggestions'da almashtiriladi (marks bilan birga): " + wAssign);
        Cv cv = new Cv();
        cv.set(new String[]{"töğri", "togri", "tog'"}, new int[][]{{1, 2}, null, DiffMarks.NONE});
        expect(Arrays.equals(cv.marksAt(1), new int[]{1, 2}) && cv.marksAt(0) == null && cv.marksAt(2) == null, "o'rta slot — words[0], belgilar");
        expect("töğri, özgariş: ö, ğ".equals(cv.speech(1)), "TalkBack: " + cv.speech(1));
        expect("togri".equals(cv.speech(0)), "belgisiz — faqat so'z");
        cv.hint = "sh → ş";
        expect("töğri".equals(cv.speech(1)), "maslahat ko'rinsa — belgi aytilmaydi");
        cv.hint = null;
        cv.set(new String[]{"kitob", "kitoblar"});
        expect(cv.marksAt(0) == null && cv.marksAt(1) == null && cv.marksAt(2) == null && cv.marks == null, "eski setSuggestions(w) — belgilar tozalanadi");
        cv.set(new String[]{"töğri", "togri", "tog'"}, new int[][]{{1, 2}, {0}, {0}});
        cv.set(new String[0]);
        expect(cv.marksAt(0) == null && cv.marksAt(1) == null && cv.marksAt(2) == null, "setSuggestions(NONE) — eskirgan belgilar yo'q");
        cv.set(new String[]{"ab"}, new int[][]{{0}, {0}, {0}});
        expect(Arrays.equals(cv.marksAt(1), new int[]{0}) && cv.marksAt(0) == null && cv.marksAt(2) == null, "marks uzunroq — chegaradan chiqmaydi");
        cv.set(new String[]{null, "x", null}, new int[][]{{0}});
        expect(cv.marksAt(1) == null && cv.marksAt(0) == null, "marks qisqaroq / so'z null — belgisiz");
        cv.set(null, new int[][]{{0}});
        expect(cv.marksAt(1) == null, "words null — belgisiz");

        System.out.println("Release190Test: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }

    /** CandidateView nusxasi (words/marks/marksAt/slotSpeech). */
    static final class Cv {
        static final int SLOTS = 3;
        static final int[] ORDER = {1, 0, 2};
        String[] words = new String[0];
        int[][] marks;
        String hint;
        void set(String[] w) { set(w, null); }
        void set(String[] w, int[][] m) { words = w == null ? new String[0] : w; marks = m; }
        int[] marksAt(int slot) {
            int idx = ORDER[slot];
            int[][] m = marks;
            return m != null && idx < m.length && m[idx] != null && m[idx].length > 0 && idx < words.length && words[idx] != null ? m[idx] : null;
        }
        String speech(int slot) {
            String name = ORDER[slot] < words.length ? words[ORDER[slot]] : null;
            if (hint != null || slot < 0 || slot >= SLOTS) return name;
            int[] m = marksAt(slot);
            String sp = m == null ? null : DiffMarks.spoken(name, m);
            return sp == null ? name : name + ", " + CandidateView_MARK + ": " + sp;
        }
    }
    static final String CandidateView_MARK = "özgariş";

    /** AlifboIME.updateSuggestions oxiridagi belgilar yig'ishi (nusxa; manbadagi satrlar yuqorida tekshiriladi). */
    static int[][] marksFor(String[] s, String e, String punctShown, String swapShown, String swapTyped, String typed, Lang lang) {
        int[][] marks = new int[s.length][];
        for (int i = 0; i < s.length; i++) {
            if (s[i] == null || (e != null && s[i].equals(e)) || (punctShown != null && s[i].equals(punctShown))) continue;
            if (swapShown != null && s[i].equals(swapShown)) marks[i] = DiffMarks.marks(swapTyped, s[i], lang);
            else if (!typed.isEmpty()) marks[i] = DiffMarks.marks(typed, s[i], lang);
        }
        return marks;
    }

    static Kv fresh(Layouts.Layout l, LetterModel lm) {
        Kv k = new Kv();
        k.lm = lm;
        k.layout = l;
        k.setTapFilter(true);
        k.setPassword(false);
        return k;
    }

    /** So'z harflari 250 ms oralig'ida (sakrash oynasidan tashqarida); oxirgi qo'yib yuborish vaqtini qaytaradi. */
    static long typeWord(Kv k, Layouts.Key[] keys, long t) {
        long last = t;
        for (Layouts.Key x : keys) { k.tap(x, t, 60); last = t + 60; t += 250; }
        return last;
    }

    static void cr(int fg, int bg, double min, String what) {
        double r = Theme.contrast(fg, bg);
        expect(r >= min, String.format(Locale.ROOT, "CONTRAST %s: %.2f:1 < %.1f:1", what, r, min));
    }

    static void add(Map<String, Set<String>> m, String k, String v) {
        Set<String> s = m.get(k);
        if (s == null) { s = new HashSet<>(); m.put(k, s); }
        s.add(v);
    }

    static int indexOf(String[] r, String w) {
        for (int i = 0; i < r.length; i++) if (w.equals(r[i])) return i;
        return -1;
    }

    static Predictor predictor(LanguagePack pk) {
        Predictor p = new Predictor();
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        return p;
    }

    static LayoutSwap.Known known(final Suggester d) {
        return new LayoutSwap.Known() {
            @Override public boolean known(String k) { return d.contains(k); }
            @Override public boolean hasContinuation(String k) { return d.hasContinuation(k, 0); }
        };
    }

    /** Lug'atdagi eng ko'p uchraydigan n ta so'z (faqat harflar). */
    static List<String> topWords(File f, int n) throws IOException {
        final List<String> w = new ArrayList<>();
        final List<Integer> fr = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("#")) continue;
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                String s = line.substring(0, tab).toLowerCase(Locale.ROOT);
                boolean letters = true;
                for (int i = 0; i < s.length(); i++) letters &= Character.isLetter(s.charAt(i));
                if (!letters) continue;
                int q;
                try { q = Integer.parseInt(line.substring(tab + 1).trim()); } catch (NumberFormatException e) { continue; }
                w.add(s);
                fr.add(q);
            }
        }
        Integer[] idx = new Integer[w.size()];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        Arrays.sort(idx, new Comparator<Integer>() {
            @Override public int compare(Integer x, Integer y) { return fr.get(y) - fr.get(x); }
        });
        List<String> out = new ArrayList<>();
        for (int i = 0; i < idx.length && out.size() < n; i++) out.add(w.get(idx[i]));
        return out;
    }

    static String top(Map<String, Integer> m, int n) {
        List<Map.Entry<String, Integer>> l = new ArrayList<>(m.entrySet());
        Collections.sort(l, new Comparator<Map.Entry<String, Integer>>() {
            @Override public int compare(Map.Entry<String, Integer> x, Map.Entry<String, Integer> y) { return y.getValue() - x.getValue(); }
        });
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size() && i < n; i++) sb.append(l.get(i).getKey()).append(' ').append(l.get(i).getValue()).append("  ");
        return sb.toString().trim();
    }
}
