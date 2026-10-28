package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 2.0 F2: surib yoziş — shablon dekoder (GestureDecoder). Geometriya Layouts qatorlaridan (KeyboardView.positionKeys kabi:
 * 360 dp eni, 52 dp qator, raqamlar qatorisiz). Haqiqiy til paketlari bilan (assets).
 *
 *   java ... GestureDecoderTest <assets>
 */
public class GestureDecoderTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    // ---------- geometriya (GestureEval ham ishlatadi) ----------
    static final float WIDTH = 360, ROW = 52;

    /** Harflar sahifasi tugmalari (KeyboardView kabi joylashtirilgan): harflar va tutuq/apostrof — GestureDecoder.setKeys ga. */
    static final class Geom {
        float[] cx, cy, w, h;
        char[] ch;
        float unit;
        int index(char c) {
            c = Suggester.norm(c);
            for (int i = 0; i < ch.length; i++) if (ch[i] == c) return i;
            return -1;
        }
    }

    static Layouts.Layout layout(String id) {
        if ("uzc".equals(id)) return Layouts.uzbekCyrillic(false);
        if ("ru".equals(id)) return Layouts.russian(false);
        if ("en".equals(id)) return Layouts.english(false);
        return Layouts.uzbek(false);
    }

    static Geom geom(String id) {
        Layouts.Layout l = layout(id);
        List<Layouts.Key> keys = new ArrayList<>();
        float y = 4;
        for (List<Layouts.Key> row : l.rows) {
            float tot = 0;
            for (Layouts.Key k : row) tot += k.width;
            float unit = (WIDTH - 2) / tot, x = 1;
            for (Layouts.Key k : row) {
                k.x = x; k.y = y; k.w = unit * k.width; k.h = ROW;
                x += k.w;
                if (GestureDecoder.gestureKey(k)) keys.add(k);
            }
            y += ROW;
        }
        Geom g = new Geom();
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

    static GestureDecoder decoder(Geom g) {
        GestureDecoder d = new GestureDecoder();
        d.setKeys(g.cx, g.cy, g.w, g.h, g.ch);
        return d;
    }

    static final class Pack {
        Suggester dict; NgramModel ng; Blocklist block; GestureDecoder.Lexicon lx;
    }

    static Pack pack(File assets, Lang lang) throws Exception {
        Pack p = new Pack();
        try (InputStream in = new FileInputStream(new File(assets, lang.words))) { p.dict = Suggester.load(in); }
        try (InputStream in = new FileInputStream(new File(assets, lang.ngrams))) { p.ng = NgramModel.load(in); }
        try (InputStream in = new FileInputStream(new File(assets, lang.blocklist))) { p.block = Blocklist.load(in, lang); }
        p.lx = GestureDecoder.fromPack(p.dict, p.ng, p.block, GestureDecoder.VOCAB);
        return p;
    }

    /** So'z yo'li tugmalari (o'zbek: ş → s+h va h.k., alt == true bo'lsa); tugmasi yo'q harf — null. */
    static int[] path(Geom g, String word, boolean alt) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            char c = Suggester.norm(word.charAt(i));
            if (alt && (c == 'ş' || c == 'ç' || c == 'ö' || c == 'ğ')) {
                sb.append(c == 'ş' ? 's' : c == 'ç' ? 'c' : c == 'ö' ? 'o' : 'g').append(c == 'ş' || c == 'ç' ? 'h' : '\'');
            } else sb.append(c);
        }
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < sb.length(); i++) {
            int k = g.index(sb.charAt(i));
            if (k < 0 && sb.charAt(i) == 'ъ') k = g.index('ь');
            if (k < 0) return null;
            if (out.isEmpty() || out.get(out.size() - 1) != k) out.add(k);
        }
        int[] a = new int[out.size()];
        for (int i = 0; i < a.length; i++) a[i] = out.get(i);
        return a;
    }

    /** Ideal iz: tugma markazlari orasida har ~step pikselda nuqta. */
    static float[][] ideal(Geom g, int[] keys, float step) {
        List<float[]> pts = new ArrayList<>();
        pts.add(new float[]{g.cx[keys[0]], g.cy[keys[0]]});
        for (int i = 1; i < keys.length; i++) {
            float x0 = g.cx[keys[i - 1]], y0 = g.cy[keys[i - 1]], x1 = g.cx[keys[i]], y1 = g.cy[keys[i]];
            int m = Math.max(1, (int) (Math.hypot(x1 - x0, y1 - y0) / step));
            for (int j = 1; j <= m; j++) pts.add(new float[]{x0 + (x1 - x0) * j / m, y0 + (y1 - y0) * j / m});
        }
        float[][] r = new float[2][pts.size()];
        for (int i = 0; i < pts.size(); i++) { r[0][i] = pts.get(i)[0]; r[1][i] = pts.get(i)[1]; }
        return r;
    }

    static String top1(GestureDecoder d, float[][] t, String prev) {
        List<String> r = d.decode(t[0], t[1], t[0].length, prev, 4);
        return r.isEmpty() ? null : r.get(0);
    }

    static boolean samePath(Geom g, String a, String b) {
        int[] pa = path(g, a, false), pb = path(g, b, false);
        return pa != null && pb != null && java.util.Arrays.equals(pa, pb);
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        for (Lang lang : Lang.ALL) {
            Geom g = geom(lang.id);
            GestureDecoder d = decoder(g);
            Pack p = pack(assets, lang);
            long t0 = System.nanoTime();
            d.setLexicon(p.lx, lang);
            long build = (System.nanoTime() - t0) / 1000000;
            expect(d.readyFor(lang.id) && !d.readyFor("xx"), lang + ": readyFor");
            // 1. Ideal iz — 200 ta eng ko'p ishlatiladigan so'z (bir xil yo'lli so'z — LM tanlaydi, shuning uchun o'shalar ham qabul)
            int ok = 0, tried = 0;
            for (int i = 0; i < p.lx.size() && tried < 200; i++) {
                String w = p.lx.word(i);
                int[] keys = path(g, w, false);
                if (keys == null || keys.length < 2) continue;
                tried++;
                String r = top1(d, ideal(g, keys, g.unit / 6), null);
                if (r != null && (r.equals(w) || samePath(g, r, w))) ok++;
                else if (fails < 30) System.out.println("  " + lang + ": " + w + " → " + r);
            }
            System.out.println(lang + ": ideal iz top-1 " + ok + "/" + tried + " (lug'at " + p.lx.size() + ", qurish " + build + " ms)");
            expect(ok >= tried * 0.97, lang + ": ideal iz top-1 ≥ 97% (" + ok + "/" + tried + ")");
            // 4. blocklist so'zi lug'atda yo'q, natija deterministik
            boolean rude = false;
            for (int i = 0; i < p.lx.size(); i++) if (p.block.isBlocked(p.lx.word(i))) { rude = true; break; }
            expect(!rude, lang + ": blocklist so'zi lug'atda yo'q");
            // 5. Tezlik: 1000 tasodifiy iz (lug'at so'zlari yo'li + shovqin)
            Random rnd = new Random(7);
            long sum = 0, max = 0;
            int runs = 0;
            for (int i = 0; runs < 1000; i++) {
                String w = p.lx.word(rnd.nextInt(Math.min(5000, p.lx.size())));
                int[] keys = path(g, w, false);
                if (keys == null || keys.length < 2) continue;
                float[][] t = ideal(g, keys, g.unit / 5);
                for (int j = 0; j < t[0].length; j++) { t[0][j] += (float) rnd.nextGaussian() * g.unit * 0.15f; t[1][j] += (float) rnd.nextGaussian() * g.unit * 0.15f; }
                long s = System.nanoTime();
                d.decode(t[0], t[1], t[0].length, "<s>", 4);
                long dt = System.nanoTime() - s;
                if (runs >= 50) { sum += dt; max = Math.max(max, dt); }   // birinchi 50 — JIT isishi
                runs++;
            }
            double avg = sum / 950.0 / 1e6;
            System.out.printf("%s: decode o'rtacha %.2f ms, maksimum %.2f ms%n", lang, avg, max / 1e6);
            expect(avg < 10, lang + ": o'rtacha < 10 ms");
            expect(max / 1e6 < 50, lang + ": maksimum < 50 ms");

            if ("uz".equals(lang.id)) uzChecks(g, d);
            if ("en".equals(lang.id)) {
                expect("hello".equals(top1(d, ideal(g, path(g, "hello", false), g.unit / 6), null)), "en: hello → " + d.decode(ideal(g, path(g, "hello", false), g.unit / 6)[0], ideal(g, path(g, "hello", false), g.unit / 6)[1], ideal(g, path(g, "hello", false), g.unit / 6)[0].length, null, 4));
                commonChecks(g, d);
            }
            if ("ru".equals(lang.id)) expect("привет".equals(top1(d, ideal(g, path(g, "привет", false), g.unit / 6), null)), "ru: привет → " + top1(d, ideal(g, path(g, "привет", false), g.unit / 6), null));
            if ("uzc".equals(lang.id)) expect("раҳмат".equals(top1(d, ideal(g, path(g, "раҳмат", false), g.unit / 6), null)), "uzc: раҳмат → " + top1(d, ideal(g, path(g, "раҳмат", false), g.unit / 6), null));
        }
        System.out.println(fails == 0 ? "GestureDecoderTest: " + total + " ta tekshiruv o'tdi" : "GestureDecoderTest: " + fails + "/" + total + " XATO");
        if (fails > 0) System.exit(1);
    }

    static void uzChecks(Geom g, GestureDecoder d) {
        for (String w : new String[]{"salom", "rahmat", "qalaysiz"}) {
            String r = top1(d, ideal(g, path(g, w, false), g.unit / 6), null);
            expect(w.equals(r), "uz: " + w + " → " + r);
        }
        // 2. ş tugmasi va s → h yo'li — ikkalasi yaxşi; ö/ğ tugmalari va o → ', g → ' — töğri
        for (String w : new String[]{"yaxşi", "töğri"}) {
            String viaKey = top1(d, ideal(g, path(g, w, false), g.unit / 6), null);
            String viaOld = top1(d, ideal(g, path(g, w, true), g.unit / 6), null);
            expect(w.equals(viaKey), "uz: " + w + " (yangi tugma) → " + viaKey);
            expect(w.equals(viaOld), "uz: " + w + " (eski yo'l) → " + viaOld);
        }
        // katta / kata — bir xil iz (k-a-t-a): LM tanlaydi, ikkalasi nomzodlar ichida bo'lsa ikkinchisi muqobil
        float[][] t = ideal(g, path(g, "katta", false), g.unit / 6);
        List<String> r = d.decode(t[0], t[1], t[0].length, null, 4);
        expect(!r.isEmpty() && "katta".equals(r.get(0)), "uz: katta/kata — LM: katta → " + r);
        commonChecks(g, d);
    }

    static void commonChecks(Geom g, GestureDecoder d) {
        float u = g.unit;
        float x0 = g.cx[0], y0 = g.cy[0];
        // 3. isGesture: titrash (≤ 0.4 eni) — yo'q; qo'shni tugmaga sirpanish — yo'q; 3 tugmali iz — ha
        float[] xs = new float[20], ys = new float[20];
        Random rnd = new Random(3);
        for (int i = 0; i < 20; i++) { xs[i] = x0 + (float) (rnd.nextDouble() - 0.5) * 0.4f * u; ys[i] = y0 + (float) (rnd.nextDouble() - 0.5) * 0.4f * u; }
        expect(!d.isGesture(xs, ys, 20), "isGesture: titrash — yo'q");
        int q = g.index(g.ch[0]), w2 = 1, e3 = 2;           // birinchi qator: q w e (uz/en) yoki й ц у
        float[][] slide = ideal(g, new int[]{q, w2}, u / 10);
        expect(!d.isGesture(slide[0], slide[1], slide[0].length), "isGesture: qo'shni tugmaga sirpanish — yo'q");
        float[][] three = ideal(g, new int[]{q, w2, e3, w2 + 2}, u / 10);
        expect(d.isGesture(three[0], three[1], three[0].length), "isGesture: 4 tugmali iz — ha");
        float[][] two = ideal(g, new int[]{q, e3}, u / 10);   // q dan e ga: w ustidan o'tadi — 2 boshqa tugma (w, e)
        expect(d.isGesture(two[0], two[1], two[0].length), "isGesture: q → e (w ustidan) — ha");
        float[] few = {x0, x0 + u, x0 + 2 * u, x0 + 3 * u}, fy = {y0, y0, y0, y0};
        expect(!d.isGesture(few, fy, 4), "isGesture: < MIN_POINTS nuqta — yo'q");
        // 4. klaviaturadan tashqari iz — bo'sh; bitta nuqta — bo'sh
        float[] ox = new float[20], oy = new float[20];
        for (int i = 0; i < 20; i++) { ox[i] = -10 * u + i * u * 0.3f; oy[i] = -8 * u; }
        expect(d.decode(ox, oy, 20, null, 4).isEmpty(), "klaviaturadan tashqari iz — bo'sh");
        expect(d.decode(new float[]{x0}, new float[]{y0}, 1, null, 4).isEmpty(), "bitta nuqta — bo'sh");
        // deterministik
        float[][] t = ideal(g, new int[]{q, e3, w2 + 5}, u / 7);
        expect(d.decode(t[0], t[1], t[0].length, null, 4).equals(d.decode(t[0], t[1], t[0].length, null, 4)), "deterministik");
        // lug'atsiz — bo'sh
        GestureDecoder empty = decoder(g);
        expect(empty.decode(t[0], t[1], t[0].length, null, 4).isEmpty() && !empty.readyFor("uz"), "lug'atsiz — bo'sh");
    }
}
