package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 2.0 yakuniy integratsiya (tester): uch funksiya birga — F1 Tekşiriş, F2 surib yoziş, F3 xato modeli.
 *  1. AlifboIME manba-qo'riqchisi (Android'siz ishga tushirib bo'lmaydi): updateSuggestions tartibi (proof → gesture), onKey ⌫ guardlari
 *     (undoProof → undoConvert → undoGesture), onPick boshida surish muqobili, maydon boshlanishi/yopilishida ikkala holat tozalanishi,
 *     surish Tekşiriş sessiyasi ochiq paytida belgilangan xato so'zni almashtirib yubormasligi (onGesture → endProof).
 *  2. F1 + "Aa" CONV_SAME: ROADMAP misoli qisqa bosishda tiklanadi (tanlov chiqmaydi), ikkinchi bosish — CONV_SAME → Tekşiriş.
 *  3. F1 + WordAtCursor (bitta so'zli masalalar), F1 + PunctHints (PUNCT masalasi = PunctHints.find natijasi).
 *  4. F2 + KeySize (S–XL qator balandligi), bir qo'l rejimi (0.84 eni, siljish), raqamlar qatori: ideal iz top-1, isGesture chegarasi
 *     CursorDrag (14dp) dan katta; maxsus tugmalar (böşliq, ⌫, Shift) surish tugmasi emas.
 *  5. F3 + DiffMarks: xato modeli tuzatishlari belgilari to'g'ri indekslarda; verguldan keyingi bashorat + vergul maslahati.
 *   java ... Release200Test <assets> <java-manba-papkasi>
 */
public class Release200Test {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    /** Metod tanasi: imzodan keyingi birinchi "\n    }\n" gacha (4 bo'shliqli chekinish — klass a'zosi). */
    static String body(String src, String sig) {
        int s = src.indexOf(sig);
        if (s < 0) return "";
        int e = src.indexOf("\n    }\n", s);
        return e < 0 ? src.substring(s) : src.substring(s, e);
    }

    static boolean before(String b, String x, String y) {
        int i = b.indexOf(x), j = b.indexOf(y);
        return i >= 0 && j >= 0 && i < j;
    }

    // ---------- geometriya: KeyboardView kabi (eni, chap siljish, qator balandligi, raqamlar qatori) ----------
    static GestureDecoderTest.Geom geom(Layouts.Layout l, float width, float left, float row, float numRow) {
        List<Layouts.Key> keys = new ArrayList<>();
        float y = 4;
        for (int r = 0; r < l.rows.size(); r++) {
            List<Layouts.Key> rowKeys = l.rows.get(r);
            boolean digits = true;
            for (Layouts.Key k : rowKeys) if (k.text == null || k.text.length() != 1 || !Character.isDigit(k.text.charAt(0))) { digits = false; break; }
            float h = digits ? numRow : row;
            float tot = 0;
            for (Layouts.Key k : rowKeys) tot += k.width;
            float unit = (width - 2) / tot, x = left + 1;
            for (Layouts.Key k : rowKeys) {
                k.x = x; k.y = y; k.w = unit * k.width; k.h = h;
                x += k.w;
                if (GestureDecoder.gestureKey(k)) keys.add(k);
            }
            y += h;
        }
        GestureDecoderTest.Geom g = new GestureDecoderTest.Geom();
        int n = keys.size();
        g.cx = new float[n]; g.cy = new float[n]; g.w = new float[n]; g.h = new float[n]; g.ch = new char[n];
        float s = 0;
        for (int i = 0; i < n; i++) {
            Layouts.Key k = keys.get(i);
            g.cx[i] = k.x + k.w / 2; g.cy[i] = k.y + k.h / 2; g.w[i] = k.w; g.h[i] = k.h;
            g.ch[i] = Suggester.norm(k.text.charAt(0));
            s += k.w;
        }
        g.unit = s / n;
        return g;
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        File srcDir = new File(a[1]);
        String ime = new String(Files.readAllBytes(new File(srcDir, "AlifboIME.java").toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n");
        String kv = new String(Files.readAllBytes(new File(srcDir, "KeyboardView.java").toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n");

        // ---------- 1. AlifboIME: F1 + F2 holatlari birga ----------
        String us = body(ime, "private void updateSuggestions()");
        expect(before(us, "if (proof != null)", "if (gestureWord != null)"), "updateSuggestions: Tekşiriş qatori surish muqobillaridan oldin");
        expect(before(us, "if (emojiQuery != null)", "if (proof != null)"), "updateSuggestions: emoji qidiruvi Tekşirişdan oldin");
        String ok = body(ime, "public void onKey(Layouts.Key key)");
        expect(before(ok, "undoProof()", "undoConvert(ic)") && before(ok, "undoConvert(ic)", "undoGesture(ic)"),
                "onKey: ⌫ guardlari tartibi undoProof → undoConvert → undoGesture");
        expect(before(ok, "endProof(true)", "undoConvert(ic)"), "onKey: Tekşiriş ⌫ dan boshqa tugmada belgilash yig'ilib yopiladi (convert/gesture'dan oldin)");
        String op = body(ime, "public void onPick(String word)");
        expect(op.indexOf("gestureWord != null && contains(gestureAlts, word)") > 0
                && before(op, "contains(gestureAlts, word)", "swapShown"), "onPick: surish muqobili birinchi tekshiriladi");
        String si = body(ime, "public void onStartInputView(");
        expect(si.contains("endProof(false)") && si.contains("startGesture()"), "onStartInputView: Tekşiriş yopiladi va surish holati yangilanadi");
        expect(body(ime, "private void startGesture()").contains("gestureWord = null"), "startGesture: surilgan so'z holati tozalanadi");
        String fi = body(ime, "public void onFinishInputView(");
        expect(fi.contains("endProof(false)") && fi.contains("gestureWord = null"), "onFinishInputView: Tekşiriş va surish holati tozalanadi");
        expect(body(ime, "public void onFinishInput()").contains("endProof(false)"), "onFinishInput: Tekşiriş yopiladi");
        // KeyboardView surishda onKey chaqirmaydi — Tekşirişni onGesture o'zi yopishi kerak (onKey dagi endProof(true) kabi)
        String fg = body(kv, "private void finishGesture()");
        expect(fg.contains("listener.onGesture(") && !fg.contains("listener.onKey("), "finishGesture: faqat onGesture (onKey yo'q)");
        String og = body(ime, "public void onGesture(float[] xs, float[] ys, int n)");
        expect(before(og, "endProof(", "commitText("),
                "onGesture: Tekşiriş ochiq paytida surilsa — avval endProof(true) (aks holda belgilangan xato so'z commitText bilan almashib ketadi)");
        // Tekşiriş muqobillari onChoice orqali; surish muqobillari onPick orqali — aralashmaydi
        String oc = body(ime, "public void onChoice(int index)");
        expect(before(oc, "proofAlts", "choiceModes"), "onChoice: Tekşiriş muqobili 'Aa' tanlovidan oldin");

        // ---------- 2. "Aa" qisqa bosish (CONV_SAME) va Tekşiriş ----------
        LanguagePack.Opener opn = new LanguagePack.Opener() {
            @Override public InputStream open(String n) throws IOException { return new FileInputStream(new File(assets, n)); }
        };
        LanguagePack uz = LanguagePack.load(Lang.UZ, opn);
        LanguagePack en = LanguagePack.loadLight(Lang.EN, opn);
        TextRestorer.Model rm = TextRestorer.model(uz.dict, uz.ngrams, Lang.UZ, uz.block, null);
        String road = "Hurmatli ustoz ertaga darsga kelolmayman çunki kitobimdq vazifa qolgan togri tuşunasiz degan umiddaman. "
                + "3 sinf bilan uçraşuv bormi.";
        // AlifboIME.restoreText (uz, TO_NEW) bilan bir xil yo'l
        expect(TextRestorer.mostlyScript(road, true), "ROADMAP: lotin matn");
        String once = TextRestorer.restore(Transliterator.convert(road, Transliterator.TO_NEW, true), Lang.UZ, uz.skel, rm, true).text;
        expect(!once.equals(road) && once.contains("töğri"),
                "ROADMAP: 'Aa' qisqa bosish — togri tiklanadi (CONV_DONE, tanlov CHIQMAYDI): " + once);
        String twice = TextRestorer.restore(Transliterator.convert(once, Transliterator.TO_NEW, true), Lang.UZ, uz.skel, rm, true).text;
        expect(twice.equals(once), "ROADMAP: ikkinchi qisqa bosish — o'zgarmaydi (CONV_SAME → tanlov, Tekşiriş): " + twice);
        Proofreader.Source src = new Proofreader.PackSource(uz, en, null, true);
        List<Proofreader.Issue> r = Proofreader.check(once, src, null);
        boolean restoreLeft = false;
        for (Proofreader.Issue i : r) if (i.kind == Proofreader.RESTORE) restoreLeft = true;
        expect(r.size() == (Proofreader.KIND_ON[Proofreader.MORPH] ? 4 : 3) && !restoreLeft, "tiklangandan keyin Tekşiriş: 4 masala (MORPH o'chiq — 3; togri yo'q): " + r);

        // ---------- 3. F1 + WordAtCursor, F1 + PunctHints ----------
        List<Proofreader.Issue> rr = Proofreader.check(road, src, null);
        for (Proofreader.Issue i : rr) {
            boolean oneWord = true;
            for (int k = 0; k < i.found.length(); k++) if (!WordAtCursor.wordChar(i.found.charAt(k))) { oneWord = false; break; }
            if (oneWord) {
                int mid = (i.start + i.end) / 2;
                WordAtCursor w = WordAtCursor.find(road.substring(0, mid), road.substring(mid));
                expect(w != null && w.word().equals(i.found), "WordAtCursor ↔ Tekşiriş: «" + i.found + "» → " + (w == null ? null : w.word()));
            }
            if (i.kind == Proofreader.PUNCT) {
                expect(road.substring(i.start, i.end).equals(i.found), "PUNCT found matnda aynan: " + i);
            }
        }
        PunctHints.Hint ph = src.punct("Hurmatli ustoz ertaga darsga kelolmayman çunki");
        expect(ph != null && ph.shown.equals(", çunki"), "PunctHints ↔ Tekşiriş: ', çunki' (" + (ph == null ? null : ph.shown) + ")");
        Proofreader.Issue p0 = rr.isEmpty() ? null : rr.get(0);
        expect(p0 != null && p0.kind == Proofreader.PUNCT && ph != null && p0.fixes[0].equals(ph.shown),
                "Tekşiriş PUNCT tuzatishi = PunctHints.shown: " + p0);

        // ---------- 4. F2 + KeySize / bir qo'l / raqamlar qatori ----------
        NgramModel ng;
        try (InputStream in = new FileInputStream(new File(assets, Lang.UZ.ngrams))) { ng = NgramModel.load(in); }
        GestureDecoder.Lexicon lx = GestureDecoder.fromPack(uz.dict, ng, uz.block, GestureDecoder.VOCAB);
        float[][] variants = {   // eni, chap siljish, qator, raqamlar qatori (dp, 1 dp = 1 piksel)
            {360, 0, KeySize.rowDp(KeySize.scale(KeySize.S)), 0},
            {360, 0, KeySize.rowDp(KeySize.scale(KeySize.M)), 0},
            {360, 0, KeySize.rowDp(KeySize.scale(KeySize.L)), 0},
            {360, 0, KeySize.rowDp(KeySize.scale(KeySize.XL)), 0},
            {360 * 0.84f, 0, 52, 0},                       // bir qo'l — chap
            {360 * 0.84f, 360 * 0.16f, 52, 0},             // bir qo'l — o'ng
            {360, 0, 52, KeySize.NUMBER_ROW_DP},           // raqamlar qatori bilan
            {720, 0, 104, 0},                              // 2× zichlik (piksel)
        };
        String[] names = {"S", "M", "L", "XL", "bir qo'l chap", "bir qo'l o'ng", "raqamlar qatori", "2× zichlik"};
        for (int v = 0; v < variants.length; v++) {
            float[] vv = variants[v];
            Layouts.Layout lay = Layouts.uzbek(vv[3] > 0);
            GestureDecoderTest.Geom g = geom(lay, vv[0], vv[1], vv[2], vv[3] > 0 ? vv[3] : vv[2]);
            GestureDecoder d = GestureDecoderTest.decoder(g);
            d.setLexicon(lx, Lang.UZ);
            boolean digitKey = false;
            for (char c : g.ch) if (Character.isDigit(c)) digitKey = true;
            expect(!digitKey, names[v] + ": raqam tugmasi surish tugmasi emas");
            int good = 0, tried = 0;
            for (int i = 0; i < lx.size() && tried < 150; i++) {
                String w = lx.word(i);
                int[] keys = GestureDecoderTest.path(g, w, false);
                if (keys == null || keys.length < 2) continue;
                tried++;
                String t = GestureDecoderTest.top1(d, GestureDecoderTest.ideal(g, keys, g.unit / 6), null);
                if (t != null && (t.equals(w) || GestureDecoderTest.samePath(g, t, w))) good++;
            }
            expect(good >= tried * 0.95, names[v] + ": ideal iz top-1 ≥ 95% (" + good + "/" + tried + ")");
            // Qo'shni tugmaga sirpanish (bosish) — surish emas; CursorDrag chegarasidan (14dp × zichlik) kattaroq masofa kerak
            float dens = vv[0] >= 720 ? 2 : 1;
            expect(GestureDecoder.MIN_SPAN * g.unit > 14 * dens, names[v] + ": surish chegarasi (" + (GestureDecoder.MIN_SPAN * g.unit)
                    + ") > böşliq kursor chegarasi 14dp");
            int ia = g.index('a'), is = g.index('s');
            float[] xs = new float[12], ys = new float[12];
            for (int k = 0; k < 12; k++) { xs[k] = g.cx[ia] + (g.cx[is] - g.cx[ia]) * k / 11f; ys[k] = g.cy[ia]; }
            expect(!d.isGesture(xs, ys, 12), names[v] + ": a → s sirpanish surish emas");
            // tasodifiy kichik titrash — surish emas
            Random rnd = new Random(v);
            int jitter = 0;
            for (int t = 0; t < 200; t++) {
                int k0 = rnd.nextInt(g.ch.length);
                for (int k = 0; k < 12; k++) { xs[k] = g.cx[k0] + (float) rnd.nextGaussian() * g.unit * 0.12f; ys[k] = g.cy[k0] + (float) rnd.nextGaussian() * g.unit * 0.12f; }
                if (d.isGesture(xs, ys, 12)) jitter++;
            }
            expect(jitter == 0, names[v] + ": titrash surish deb olinmasin (" + jitter + "/200)");
        }
        // maxsus tugmalar surish tugmasi emas (böşliq — CursorDrag, ⌫ — so'z o'chirish surishi, Shift — chord)
        for (Layouts.Layout l : new Layouts.Layout[]{Layouts.uzbek(true), Layouts.uzbekCyrillic(false), Layouts.russian(false), Layouts.english(true)})
            for (List<Layouts.Key> row : l.rows)
                for (Layouts.Key k : row)
                    if (k.code == Layouts.SPACE || k.code == Layouts.DEL || k.code == Layouts.SHIFT)
                        expect(!GestureDecoder.gestureKey(k), l.id + ": maxsus tugma surish tugmasi emas (" + k.code + ")");
        // armGesture: faqat harf tugmasi, parol va TalkBack'da yo'q
        String ag = body(kv, "private void armGesture(");
        expect(ag.contains("k.isLetter()") && ag.contains("password") && ag.contains("touchExploration()"),
                "armGesture: harf tugmasi, parol va TalkBack shartlari");

        // ---------- 5. F3 + DiffMarks, verguldan keyin + PunctHints ----------
        boolean savedOn = ErrorModel.ON;
        ErrorModel.ON = true;
        Predictor pr = new Predictor();
        pr.use(uz);
        String[][] pairs = {{"xudi", "xuddi"}, {"tallab", "talab"}, {"noziq", "nozik"}, {"biradi", "beradi"}, {"direktore", "direktori"}};
        for (String[] pp : pairs) {
            String[] got = pr.predict(Predictor.context(pp[0]), 3);
            String mid = got.length > 0 ? got[0] : null;
            expect(pp[1].equals(mid), "F3: " + pp[0] + " → o'rtada " + pp[1] + ": " + java.util.Arrays.toString(got));
            int[] m = DiffMarks.marks(pp[0], pp[1], Lang.UZ);
            // faqat o'chirish (tallab → talab) — dizayn bo'yicha belgisiz (DiffMarksTest 2-qism)
            boolean delOnly = pp[1].length() == pp[0].length() - 1;
            boolean inRange = delOnly ? m.length == 0 : m.length > 0;
            for (int x : m) if (x < 0 || x >= pp[1].length()) inRange = false;
            expect(inRange && m.length <= 2,"F3 + DiffMarks: " + pp[0] + " → " + pp[1] + " belgilar " + java.util.Arrays.toString(m));
        }
        String[] comma = pr.predict(Predictor.context("Assalomu alaykum, "), 3);
        expect(comma.length == 3 && !comma[0].equals("men"), "verguldan keyin: bigram davomi (" + java.util.Arrays.toString(comma) + ")");
        PunctHints.Hint lek = src.punct("Kecha bordim lekin");
        expect(lek != null && lek.shown.equals(", lekin"), "vergul maslahati: bordim lekin → , lekin (" + (lek == null ? null : lek.shown) + ")");
        String[] afterLek = pr.predict(Predictor.context("Kecha bordim, lekin "), 3);
        expect(afterLek.length > 0, "', lekin ' dan keyin bashorat bor: " + java.util.Arrays.toString(afterLek));
        // tezlik: F3 yo'li (tuzatish holatlari) — bashorat < 10 ms
        long max = 0;
        for (int i = 0; i < 2000; i++) {
            long t0 = System.nanoTime();
            pr.predict(Predictor.context(pairs[i % pairs.length][0]), 3);
            long dt = System.nanoTime() - t0;
            if (i >= 200) max = Math.max(max, dt);
        }
        System.out.printf("  F3 tuzatish bashorati: maksimum %.2f ms%n", max / 1e6);
        expect(max / 1e6 < 10, "F3 bashorat < 10 ms (" + max / 1e6 + ")");
        ErrorModel.ON = savedOn;

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }
}
