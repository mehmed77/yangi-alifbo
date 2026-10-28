package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 2.0 F2 oflayn baholash: surib yoziş (GestureDecoder). Korpuslar repoda yo'q — run_tests.sh ga KIRMAYDI.
 *
 *   java ... GestureEval <assets> -Dleipzig=<uzb_community_2017-sentences.txt> -Dru=<ru_hold.txt> -Den=<en_hold.txt>
 *                        -Dfuto=<test.jsonl> -Dlayout=<qwerty.json> [-Dgrid=1] [-Dpart=dev|test] [-Dwords=1500]
 *
 * Sintetik: o'qitishda ishlatilmagan gaplar (D-041: uz/uzc — Leipzig gap raqami %25 == 0, uz — kirill → yangi lotin; ru/en —
 * Tatoeba %50 == 0, "raqam<TAB>gap"). Gaplar urug' bilan aralashtiriladi; dev — juft o'rindagi gaplar (urug' 1), test — toq (urug' 2).
 * Faqat VOCAB ichidagi so'zlar (tashqarisi ulushi alohida). Iz: so'z yo'li tugma markazlari + har tugmaga Gauss siljish σ (tugma eni),
 * boshi/oxiri qo'shimcha ±0.2 eni, tezlik U(5, 10) eni/s, 60–120 Hz, burchak silliqlash (5 nuqtali siljuvchi o'rtacha).
 * uz: yangi tugma yo'li (ş, ö …) va eski yo'l (s+h, o+' …) alohida.
 *
 * Haqiqiy (en): FUTO Swipe (MIT, arXiv 2606.25247) test.jsonl — sessiya xeshi bo'yicha dev (juft) / test (toq) yarmi; koordinatalar
 * [0,1]² → canvas piksel, tugmalar qwerty.json (FUTO joylashuvi = bizning en harf qatorlari: 10 / 9 (+0.5) / 7 (+1.5)).
 * Tegish regressiyasi: TouchEval/TapEval tegish generatori (σ 0.40, sirpanish ≤ 0.5 eni) — isGesture true bo'lgan bosishlar.
 */
public class GestureEval {
    static final class Res {
        int n, top1, top3, oov, empty, notGesture;
        long nanos; final List<Long> times = new ArrayList<>();
        String pct(int v) { return String.format(Locale.ROOT, "%.1f", 100.0 * v / Math.max(1, n)); }
        double p95() {
            if (times.isEmpty()) return 0;
            List<Long> t = new ArrayList<>(times); Collections.sort(t);
            return t.get((int) (t.size() * 0.95)) / 1e6;
        }
    }

    static final class Sample { String prev, word; }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        String part = System.getProperty("part", "dev");
        int want = Integer.getInteger("words", 1500);
        boolean grid = System.getProperty("grid") != null;
        if (System.getProperty("ss") != null) GestureDecoder.SIGMA_SHAPE = Double.parseDouble(System.getProperty("ss"));
        if (System.getProperty("sl") != null) GestureDecoder.SIGMA_LOC = Double.parseDouble(System.getProperty("sl"));
        if (System.getProperty("lm") != null) GestureDecoder.LM_W = Double.parseDouble(System.getProperty("lm"));
        if (System.getProperty("se") != null) GestureDecoder.SIGMA_END = Double.parseDouble(System.getProperty("se"));
        System.out.printf(Locale.ROOT, "qism=%s σs=%.2f σl=%.2f LM_W=%.2f σe=%.2f%n", part, GestureDecoder.SIGMA_SHAPE, GestureDecoder.SIGMA_LOC, GestureDecoder.LM_W, GestureDecoder.SIGMA_END);
        String only = System.getProperty("lang");
        if (System.getProperty("tap") != null) tapRegression();
        for (Lang lang : Lang.ALL) {
            if (only != null && !only.equals(lang.id)) continue;
            List<String> sents = sentences(lang);
            if (sents == null) { System.out.println(lang + ": gaplar berilmadi — o'tkazildi"); continue; }
            GestureDecoderTest.Geom g = GestureDecoderTest.geom(lang.id);
            GestureDecoder d = GestureDecoderTest.decoder(g);
            GestureDecoderTest.Pack p = GestureDecoderTest.pack(assets, lang);
            d.setLexicon(p.lx, lang);
            Set<String> vocab = new HashSet<>();
            for (int i = 0; i < p.lx.size(); i++) vocab.add(PersonalWords.key(p.lx.word(i)));
            long seed = "dev".equals(part) ? 1 : 2;
            List<Sample> samples = samples(sents, seed, "dev".equals(part) ? 0 : 1, want);
            if (grid) { grid(lang, g, d, samples, vocab); continue; }
            for (float sigma : new float[]{0.25f, 0.40f}) {
                for (int alt = 0; alt < ("uz".equals(lang.id) ? 2 : 1); alt++) {
                    double lm = GestureDecoder.LM_W;
                    Res r = synth(g, d, samples, vocab, sigma, alt == 1, seed);
                    GestureDecoder.LM_W = 0;
                    Res r0 = synth(g, d, samples, vocab, sigma, alt == 1, seed);
                    GestureDecoder.LM_W = lm;
                    System.out.printf(Locale.ROOT, "%s σ=%.2f%s | n=%d (VOCAB tashqarisi %.1f%%) | top-1 %s | top-3 %s | LM'siz top-1 %s top-3 %s | bo'sh %s | p95 %.2f ms%n",
                            lang, sigma, alt == 1 ? " eski yo'l (s+h, o+')" : "", r.n, 100.0 * r.oov / Math.max(1, r.n + r.oov),
                            r.pct(r.top1), r.pct(r.top3), r0.pct(r0.top1), r0.pct(r0.top3), r.pct(r.empty), r.p95());
                }
            }
            // so'z uzunligi bo'yicha (σ 0.25, LM bilan)
            lengths(g, d, samples, vocab, seed);
        }
        String futo = System.getProperty("futo");
        if (futo != null && (only == null || "en".equals(only))) futo(assets, futo, System.getProperty("layout"), part, grid);
    }

    // ---------- gaplar ----------
    static List<String> sentences(Lang lang) throws Exception {
        if ("uz".equals(lang.id) || "uzc".equals(lang.id)) {
            String f = System.getProperty("leipzig");
            if (f == null) return null;
            List<String> uzc = leipzig(f);
            if ("uzc".equals(lang.id)) return uzc;
            List<String> uz = new ArrayList<>();
            for (String s : uzc) uz.add(Transliterator.convert(s));
            return uz;
        }
        String f = System.getProperty(lang.id);
        return f == null ? null : tatoeba(f);
    }

    /** Gaplar urug' bilan aralashtiriladi; parity — juft (0) yoki toq (1) o'rindagilari. So'z va oldingi so'z (gap boshi — <s>). */
    static List<Sample> samples(List<String> sents, long seed, int parity, int want) {
        List<String> s = new ArrayList<>(sents);
        Collections.shuffle(s, new Random(42));
        List<Sample> out = new ArrayList<>();
        for (int i = parity; i < s.size() && out.size() < want; i += 2) {
            String prev = NgramModel.START;
            String text = s.get(i);
            int j = 0;
            while (j < text.length() && out.size() < want) {
                char c = text.charAt(j);
                if (Character.isLetter(c)) {
                    int e = j;
                    while (e < text.length() && (Character.isLetter(text.charAt(e)) || Engine.isApostrophe(text.charAt(e)))) e++;
                    String w = Suggester.trimApostrophes(text.substring(j, e));
                    if (w.length() >= 2) {
                        Sample sm = new Sample();
                        sm.prev = prev;
                        sm.word = w;
                        out.add(sm);
                    }
                    prev = PersonalWords.key(w);
                    j = e;
                } else {
                    if (c == ',' || c == ';' || c == ':' || c == '(' || c == ')' || Character.isDigit(c)) prev = null;
                    if (c == '.' || c == '!' || c == '?') prev = NgramModel.START;
                    j++;
                }
            }
        }
        return out;
    }

    // ---------- sintetik iz ----------
    static float[][] synthTrace(GestureDecoderTest.Geom g, int[] keys, float sigma, Random rnd) {
        float u = g.unit;
        int m = keys.length;
        float[] kx = new float[m], ky = new float[m];
        for (int i = 0; i < m; i++) {
            kx[i] = g.cx[keys[i]] + (float) rnd.nextGaussian() * sigma * u;
            ky[i] = g.cy[keys[i]] + (float) rnd.nextGaussian() * sigma * u;
        }
        kx[0] += (rnd.nextFloat() * 2 - 1) * 0.2f * u; ky[0] += (rnd.nextFloat() * 2 - 1) * 0.2f * u;
        kx[m - 1] += (rnd.nextFloat() * 2 - 1) * 0.2f * u; ky[m - 1] += (rnd.nextFloat() * 2 - 1) * 0.2f * u;
        float speed = 5 + rnd.nextFloat() * 5, hz = 60 + rnd.nextFloat() * 60;
        float step = speed / hz * u;
        List<float[]> pts = new ArrayList<>();
        pts.add(new float[]{kx[0], ky[0]});
        float carry = 0;
        for (int i = 1; i < m; i++) {
            float dx = kx[i] - kx[i - 1], dy = ky[i] - ky[i - 1], len = (float) Math.hypot(dx, dy);
            float t = step - carry;
            while (t <= len) { pts.add(new float[]{kx[i - 1] + dx * t / len, ky[i - 1] + dy * t / len}); t += step; }
            carry = len - (t - step);
        }
        pts.add(new float[]{kx[m - 1], ky[m - 1]});
        int n = pts.size();
        float[][] r = new float[2][n];
        for (int i = 0; i < n; i++) {                 // burchak silliqlash: 5 nuqtali siljuvchi o'rtacha (uchlari — o'zi)
            float sx = 0, sy = 0; int c = 0;
            for (int k = Math.max(0, i - 2); k <= Math.min(n - 1, i + 2); k++) { sx += pts.get(k)[0]; sy += pts.get(k)[1]; c++; }
            r[0][i] = (i == 0 || i == n - 1) ? pts.get(i)[0] : sx / c;
            r[1][i] = (i == 0 || i == n - 1) ? pts.get(i)[1] : sy / c;
        }
        return r;
    }

    static Res synth(GestureDecoderTest.Geom g, GestureDecoder d, List<Sample> samples, Set<String> vocab, float sigma, boolean alt, long seed) {
        Res r = new Res();
        Random rnd = new Random(seed * 1000 + (int) (sigma * 100) + (alt ? 7 : 0));
        for (Sample s : samples) {
            String key = PersonalWords.key(s.word);
            if (alt && !hasNew(key)) continue;
            if (!vocab.contains(key)) { r.oov++; continue; }
            int[] keys = GestureDecoderTest.path(g, s.word, alt);
            if (keys == null || keys.length < 2) continue;
            float[][] t = synthTrace(g, keys, sigma, rnd);
            score(r, d, t[0], t[1], t[0].length, s.prev, key);
        }
        return r;
    }

    static boolean hasNew(String k) {
        for (int i = 0; i < k.length(); i++) if ("şçöğ".indexOf(k.charAt(i)) >= 0) return true;
        return false;
    }

    static void score(Res r, GestureDecoder d, float[] xs, float[] ys, int n, String prev, String key) {
        long t0 = System.nanoTime();
        List<String> out = d.decode(xs, ys, n, prev, 3);
        long dt = System.nanoTime() - t0;
        r.times.add(dt);
        r.n++;
        if (out.isEmpty()) { r.empty++; return; }
        for (int i = 0; i < out.size(); i++) {
            if (PersonalWords.key(out.get(i)).equals(key)) {
                if (i == 0) r.top1++;
                r.top3++;
                break;
            }
        }
    }

    static void lengths(GestureDecoderTest.Geom g, GestureDecoder d, List<Sample> samples, Set<String> vocab, long seed) {
        int[][] buckets = {{2, 3}, {4, 5}, {6, 7}, {8, 99}};
        StringBuilder sb = new StringBuilder("  uzunlik bo'yicha (σ 0.25):");
        for (int[] b : buckets) {
            List<Sample> sub = new ArrayList<>();
            for (Sample s : samples) if (s.word.length() >= b[0] && s.word.length() <= b[1]) sub.add(s);
            Res r = synth(g, d, sub, vocab, 0.25f, false, seed);
            sb.append(String.format(Locale.ROOT, " %d–%s: %s%% (n=%d, OOV %.0f%%)", b[0], b[1] > 50 ? "…" : String.valueOf(b[1]), r.pct(r.top1), r.n, 100.0 * r.oov / Math.max(1, r.n + r.oov)));
        }
        System.out.println(sb);
    }

    static void grid(Lang lang, GestureDecoderTest.Geom g, GestureDecoder d, List<Sample> samples, Set<String> vocab) {
        double[] ss = list("gss", "0.10,0.15,0.20,0.30"), sl = list("gsl", "0.15,0.25,0.35,0.55"), lm = list("glm", "0.1,0.2,0.35,0.6"),
                se = list("gse", String.valueOf(GestureDecoder.SIGMA_END));
        for (double a : ss) for (double b : sl) for (double c : lm) for (double f : se) {
            GestureDecoder.SIGMA_SHAPE = a; GestureDecoder.SIGMA_LOC = b; GestureDecoder.LM_W = c; GestureDecoder.SIGMA_END = f;
            Res r1 = synth(g, d, samples, vocab, 0.25f, false, 1), r2 = synth(g, d, samples, vocab, 0.40f, false, 1);
            System.out.printf(Locale.ROOT, "%s grid σs=%.2f σl=%.2f lm=%.2f se=%.2f | σ.25 top-1 %s top-3 %s | σ.40 top-1 %s top-3 %s%n",
                    lang, a, b, c, f, r1.pct(r1.top1), r1.pct(r1.top3), r2.pct(r2.top1), r2.pct(r2.top3));
        }
    }

    static double[] list(String prop, String def) {
        String[] p = System.getProperty(prop, def).split(",");
        double[] r = new double[p.length];
        for (int i = 0; i < p.length; i++) r[i] = Double.parseDouble(p[i]);
        return r;
    }

    // ---------- tegish regressiyasi ----------
    static void tapRegression() {
        int taps = 0, gestures = 0;
        for (Lang lang : Lang.ALL) {
            GestureDecoderTest.Geom g = GestureDecoderTest.geom(lang.id);
            GestureDecoder d = GestureDecoderTest.decoder(g);
            Random rnd = new Random(11);
            float u = g.unit;
            for (int i = 0; i < 50000; i++) {
                int k = rnd.nextInt(g.ch.length);
                float x = g.cx[k] + (float) rnd.nextGaussian() * 0.40f * u, y = g.cy[k] + (float) rnd.nextGaussian() * 0.40f * u;
                // sirpanish ≤ 0.5 eni (tasodifiy yo'nalish), 2–30 nuqta, ozgina titrash
                float ang = rnd.nextFloat() * 6.2832f, len = rnd.nextFloat() * 0.5f * u;
                int n = 2 + rnd.nextInt(29);
                float[] xs = new float[n], ys = new float[n];
                for (int j = 0; j < n; j++) {
                    float t = (float) j / (n - 1);
                    xs[j] = x + (float) Math.cos(ang) * len * t + (float) rnd.nextGaussian() * 0.03f * u;
                    ys[j] = y + (float) Math.sin(ang) * len * t + (float) rnd.nextGaussian() * 0.03f * u;
                }
                taps++;
                if (d.isGesture(xs, ys, n)) gestures++;
            }
        }
        System.out.printf(Locale.ROOT, "tegish regressiyasi: %d / %d bosish surish deb topildi (%.3f%%)%n", gestures, taps, 100.0 * gestures / taps);
    }

    // ---------- FUTO Swipe (haqiqiy, en) ----------
    static final Pattern WORD = Pattern.compile("\"word\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    static final Pattern SENT = Pattern.compile("\"sentence\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    static final Pattern SESSION = Pattern.compile("\"session\"\\s*:\\s*\"([^\"]*)\"");
    static final Pattern NUM = Pattern.compile("\"(canvas_width|canvas_height|word_idx)\"\\s*:\\s*([-0-9.eE]+)");
    static final Pattern PT = Pattern.compile("\\{[^{}]*?\"x\"\\s*:\\s*([-0-9.eE]+)[^{}]*?\"y\"\\s*:\\s*([-0-9.eE]+)[^{}]*\\}");
    static final Pattern KEY = Pattern.compile("\"letter\"\\s*:\\s*\"(.)\"\\s*,\\s*\"cx\"\\s*:\\s*([-0-9.eE]+)\\s*,\\s*\"cy\"\\s*:\\s*([-0-9.eE]+)\\s*,\\s*\"rx\"\\s*:\\s*([-0-9.eE]+)\\s*,\\s*\"ry\"\\s*:\\s*([-0-9.eE]+)");

    static void futo(File assets, String path, String layout, String part, boolean grid) throws Exception {
        // FUTO tugmalari (normallashgan)
        String lj = new String(java.nio.file.Files.readAllBytes(new File(layout).toPath()), "UTF-8");
        Matcher km = KEY.matcher(lj);
        List<float[]> kl = new ArrayList<>();
        List<Character> kc = new ArrayList<>();
        while (km.find()) {
            kc.add(km.group(1).charAt(0));
            kl.add(new float[]{Float.parseFloat(km.group(2)), Float.parseFloat(km.group(3)), Float.parseFloat(km.group(4)), Float.parseFloat(km.group(5))});
        }
        GestureDecoderTest.Pack p = GestureDecoderTest.pack(assets, Lang.EN);
        Set<String> vocab = new HashSet<>();
        for (int i = 0; i < p.lx.size(); i++) vocab.add(PersonalWords.key(p.lx.word(i)));
        // namunalar: kerakli yarmi, urug' bilan 10 000 (dev — 2 000)
        int want = "dev".equals(part) ? 2000 : 10000;
        List<String> lines = new ArrayList<>();
        int parity = "dev".equals(part) ? 0 : 1;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"), 1 << 20)) {
            String line;
            while ((line = r.readLine()) != null) {
                Matcher sm = SESSION.matcher(line);
                if (!sm.find() || ((sm.group(1).hashCode() & 1) != parity)) continue;
                lines.add(line);
            }
        }
        Collections.shuffle(lines, new Random(2606));
        List<Object[]> data = new ArrayList<>();   // {xs, ys, prev, key, w, h}
        int lowPts = 0, total = 0;
        for (String line : lines) {
            if (data.size() >= want) break;
            Matcher wm = WORD.matcher(line);
            if (!wm.find()) continue;
            String word = wm.group(1);
            float cw = 0, ch = 0; int idx = 0;
            Matcher nm = NUM.matcher(line);
            while (nm.find()) {
                if ("canvas_width".equals(nm.group(1))) cw = Float.parseFloat(nm.group(2));
                else if ("canvas_height".equals(nm.group(1))) ch = Float.parseFloat(nm.group(2));
                else idx = (int) Float.parseFloat(nm.group(2));
            }
            int ds = line.indexOf("\"data\"");
            if (ds < 0 || cw <= 0 || ch <= 0) continue;
            int de = line.indexOf(']', ds);
            Matcher pm = PT.matcher(line.substring(ds, de < 0 ? line.length() : de));
            List<float[]> pts = new ArrayList<>();
            while (pm.find()) pts.add(new float[]{Float.parseFloat(pm.group(1)) * cw, Float.parseFloat(pm.group(2)) * ch});
            if (pts.size() < 2) continue;
            String prev = NgramModel.START;
            Matcher sn = SENT.matcher(line);
            if (sn.find() && idx > 0) {
                String[] ws = sn.group(1).split(" ");
                if (idx - 1 < ws.length) {
                    String pw = ws[idx - 1];
                    char last = pw.isEmpty() ? ' ' : pw.charAt(pw.length() - 1);
                    if (last == '.' || last == '!' || last == '?') prev = NgramModel.START;
                    else if (!Character.isLetter(last) && last != '\'') prev = null;
                    else prev = PersonalWords.key(Suggester.trimApostrophes(pw.replaceAll("[^\\p{L}']", "")));
                }
            }
            float[] xs = new float[pts.size()], ys = new float[pts.size()];
            for (int i = 0; i < xs.length; i++) { xs[i] = pts.get(i)[0]; ys[i] = pts.get(i)[1]; }
            total++;
            if (xs.length < GestureDecoder.MIN_POINTS) lowPts++;
            data.add(new Object[]{xs, ys, prev, PersonalWords.key(word), cw, ch});
        }
        System.out.printf(Locale.ROOT, "FUTO %s: %d iz (fayldagi shu yarmi %d qator), < MIN_POINTS nuqtali %.1f%%%n", part, data.size(), lines.size(), 100.0 * lowPts / Math.max(1, total));
        if (grid) {
            double[] ss = list("gss", "0.10,0.15,0.20,0.30"), sl = list("gsl", "0.15,0.25,0.35,0.55"), lm = list("glm", "0.1,0.2,0.35,0.6"),
                    se = list("gse", String.valueOf(GestureDecoder.SIGMA_END));
            for (double a : ss) for (double b : sl) for (double c : lm) for (double f : se) {
                GestureDecoder.SIGMA_SHAPE = a; GestureDecoder.SIGMA_LOC = b; GestureDecoder.LM_W = c; GestureDecoder.SIGMA_END = f;
                Res r = futoRun(data, kl, kc, p, vocab, false);
                System.out.printf(Locale.ROOT, "FUTO grid σs=%.2f σl=%.2f lm=%.2f se=%.2f | top-1 %s top-3 %s%n", a, b, c, f, r.pct(r.top1), r.pct(r.top3));
            }
            return;
        }
        Res r = futoRun(data, kl, kc, p, vocab, false);
        double lmw = GestureDecoder.LM_W;
        GestureDecoder.LM_W = 0;
        Res r0 = futoRun(data, kl, kc, p, vocab, false);
        GestureDecoder.LM_W = lmw;
        System.out.printf(Locale.ROOT, "FUTO %s (VOCAB ichida): n=%d (VOCAB tashqarisi %.1f%%) | top-1 %s | top-3 %s | LM'siz top-1 %s top-3 %s | bo'sh %s | p95 %.2f ms%n",
                part, r.n, 100.0 * r.oov / Math.max(1, r.n + r.oov), r.pct(r.top1), r.pct(r.top3), r0.pct(r0.top1), r0.pct(r0.top3), r.pct(r.empty), r.p95());
        System.out.printf(Locale.ROOT, "FUTO %s (barcha izlar, OOV — xato): top-1 %.1f%%; isGesture false (surish deb tanilmaydi) %s%%%n",
                part, 100.0 * r.top1 / Math.max(1, r.n + r.oov), r.pct(r.notGesture));
    }

    static Res futoRun(List<Object[]> data, List<float[]> kl, List<Character> kc, GestureDecoderTest.Pack p, Set<String> vocab, boolean all) {
        Res r = new Res();
        GestureDecoder d = new GestureDecoder();
        d.setLexicon(p.lx, Lang.EN);
        float lastW = -1, lastH = -1;
        int n = kc.size();
        for (Object[] o : data) {
            String key = (String) o[3];
            if (!vocab.contains(key)) { r.oov++; continue; }
            float cw = (Float) o[4], ch = (Float) o[5];
            if (cw != lastW || ch != lastH) {
                float[] cx = new float[n], cy = new float[n], w = new float[n], h = new float[n];
                char[] c = new char[n];
                for (int i = 0; i < n; i++) {
                    float[] k = kl.get(i);
                    cx[i] = k[0] * cw; cy[i] = k[1] * ch; w[i] = 2 * k[2] * cw; h[i] = 2 * k[3] * ch; c[i] = kc.get(i);
                }
                d.setKeys(cx, cy, w, h, c);
                lastW = cw; lastH = ch;
            }
            float[] xs = (float[]) o[0], ys = (float[]) o[1];
            if (!d.isGesture(xs, ys, xs.length)) r.notGesture++;   // ilovada bunday iz oddiy bosish/sirpanish bo'lib qoladi
            score(r, d, xs, ys, xs.length, (String) o[2], key);
        }
        return r;
    }

    // ---------- korpus o'qish (TapEval bilan bir xil bo'linma) ----------
    static List<String> leipzig(String path) throws IOException {
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int num;
                try { num = Integer.parseInt(line.substring(0, tab)); } catch (NumberFormatException e) { continue; }
                if (num % 25 != 0) continue;
                String s = line.substring(tab + 1);
                if (s.length() < 20 || s.length() > 300) continue;
                boolean uzb = false, bad = false;
                for (int i = 0; i < s.length(); i++) {
                    char c = Character.toLowerCase(s.charAt(i));
                    if ("ўқғҳ".indexOf(c) >= 0) uzb = true;
                    if (c == 'щ' || c == 'ы' || (c >= 'a' && c <= 'z')) { bad = true; break; }
                }
                if (uzb && !bad) out.add(s);
            }
        }
        return out;
    }

    /** Tatoeba ajratilgan qismi ("raqam<TAB>gap", raqam % 50 == 0 — tools tayyorlagan fayl). */
    static List<String> tatoeba(String path) throws IOException {
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                String s = tab >= 0 ? line.substring(tab + 1) : line;
                if (s.length() >= 10) out.add(s);
            }
        }
        return out;
    }
}
