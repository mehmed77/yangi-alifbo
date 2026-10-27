package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 1.7.0 F2 oflayn baholash: tushib qolgan bo'sh joy (SpaceSplit). Korpus repoda yo'q — run_tests.sh ga kirmaydi.
 * Faqat o'qitishda ishlatilmagan gaplar (D-041 bo'linmasi, PredictEval/SwapEval bilan bir xil): uz/uzc — Leipzig gap raqami
 * %25 == 0 (uz — kirill → yangi lotin), ru/en — Tatoeba gap raqami %50 == 0 ("raqam<TAB>gap" fayli).
 *
 *   java ... SpaceEval <assets> <uzb_community_2017-sentences.txt> <ru_hold.txt> <en_hold.txt> [gaplar=2000] [urug'lar=1,2,3]
 *        [MIN_FREQ=0 (til jadvali) | 2,5,10,20] [tillar=uz,uzc,ru,en] [misollar=0]
 *
 * R: har gapda tasodifiy qo'shni juft (ikkalasi ≥ 2 harf, faqat harf, orasida faqat bitta bo'sh joy) — (i) bo'sh joysiz
 *   qo'shiladi, (ii) bo'sh joy o'rniga tasodifiy spaceNeighbors harfi; o'lchov so'z oxirida (oldingi so'zlar to'g'ri).
 *   R1 — bo'linish o'rtada (0-element), R3 — top-3 da. "o'lik" — qo'shilgan shakl lug'atda yo'q va davomi yo'q (qamrov).
 * FP: toza gaplarning har so'zi oxirida bo'linish top-3 da (FP3) va o'rtada (FP1); yozish davomida (prefiks ≥ 5, so'z
 *   tugamagan) top-3 da kamida bir marta (FPp, ≥ 6 harfli so'zlar ichida).
 * Tezlik: predict o'rtacha va p95 (FP o'tishida) — spaceSplit yoqiq va o'chiq.
 */
public class SpaceEval {
    static Lang lang;
    static Predictor p;
    static int show;
    static List<Long> times = new ArrayList<>();

    static String[] predict(String before) {
        long t = System.nanoTime();
        String[] r = p.predict(Predictor.context(before), 3);
        times.add(System.nanoTime() - t);
        return r;
    }

    static int rank(String[] r, String target) {
        String t = lang.canonical(target);
        for (int i = 0; i < r.length; i++) if (lang.canonical(r[i]).equals(t)) return i;
        return -1;
    }

    static boolean anySplit(String[] r, int upto) {
        for (int i = 0; i < r.length && i < upto; i++) if (r[i].indexOf(' ') >= 0) return true;
        return false;
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        int want = a.length > 4 ? Integer.parseInt(a[4]) : 2000;
        String[] seeds = (a.length > 5 ? a[5] : "1,2,3").split(",");
        String[] mfs = (a.length > 6 ? a[6] : "0").split(",");     // 0 — til jadvali (SpaceSplit.minFreq)
        String[] langs = (a.length > 7 ? a[7] : "uz,uzc,ru,en").split(",");
        show = a.length > 8 ? Integer.parseInt(a[8]) : 0;
        List<String> uzc = leipzig(a[1]), uz = new ArrayList<>();
        for (String s : uzc) uz.add(Transliterator.convert(s));

        System.out.println("til  MIN_FREQ urug' | (i) n  o'lik   R1     R3   R3(o'lik) | (ii) n   R1     R3   | FP: so'z  FP3     FP1    FPp(≥6) | ms o'rt/p95 (o'chiq)");
        for (String id : langs) {
            lang = Lang.byId(id);
            List<String> pool = "uz".equals(id) ? uz : "uzc".equals(id) ? uzc : tatoeba("ru".equals(id) ? a[2] : a[3]);
            LanguagePack pack = LanguagePack.load(lang, new LanguagePack.Opener() {
                @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
            });
            p = new Predictor();
            p.use(pack);
            p.words = PersonalWords.inMemory();
            p.phrases = PersonalPhrases.inMemory();
            for (String mf : mfs) {
                SpaceSplit.MIN_FREQ = Integer.parseInt(mf);
                for (String sd : seeds) run(pool, want, Long.parseLong(sd), "" + SpaceSplit.minFreq(lang));
            }
        }
    }

    static void run(List<String> pool, int want, long seed, String mf) {
        List<String> sh = new ArrayList<>(pool);
        Collections.shuffle(sh, new Random(seed));
        List<String> sample = sh.subList(0, Math.min(want, sh.size()));
        Random rnd = new Random(seed * 7919 + 1);
        String nb = SpaceSplit.spaceNeighbors(lang);
        int n1 = 0, dead = 0, r1 = 0, r3 = 0, r3dead = 0, n2 = 0, q1 = 0, q3 = 0;
        List<String> ex = new ArrayList<>();
        // --- R: qo'shilgan juftlar
        for (String s : sample) {
            List<int[]> tk = PredictEval.tokens(s);
            List<Integer> cand = new ArrayList<>();
            for (int i = 0; i + 1 < tk.size(); i++) {
                int[] x = tk.get(i), y = tk.get(i + 1);
                if (x[1] < 2 || y[1] < 2 || y[0] != x[0] + x[1] + 1 || s.charAt(x[0] + x[1]) != ' ') continue;
                if (!letters(s, x) || !letters(s, y)) continue;
                cand.add(i);
            }
            if (cand.isEmpty()) continue;
            int i = cand.get(rnd.nextInt(cand.size()));
            int[] x = tk.get(i), y = tk.get(i + 1);
            String before = s.substring(0, x[0]);
            String w1 = s.substring(x[0], x[0] + x[1]), w2 = s.substring(y[0], y[0] + y[1]);
            String target = w1 + " " + w2;
            String joined = PersonalWords.key(w1 + w2);
            boolean isDead = !p.dict.contains(joined) && !p.dict.hasContinuation(joined, 1);
            // (i) bo'sh joy tushib qolgan
            String[] r = predict(before + w1 + w2);
            int k = rank(r, target);
            n1++;
            if (isDead) dead++;
            if (k == 0) r1++;
            if (k >= 0) { r3++; if (isDead) r3dead++; }
            else if (isDead && ex.size() < show) ex.add("(i) " + w1 + w2 + " → " + Arrays.toString(r) + " ≠ " + target);
            // (ii) bo'sh joy o'rniga qo'shni harf
            char ch = nb.charAt(rnd.nextInt(nb.length()));
            r = predict(before + w1 + ch + w2);
            k = rank(r, target);
            n2++;
            if (k == 0) q1++;
            if (k >= 0) q3++;
        }
        // --- FP: toza gaplar
        int words = 0, fp3 = 0, fp1 = 0, longW = 0, fpp = 0;
        List<String> fx = new ArrayList<>();
        times.clear();
        for (String s : sample) {
            for (int[] t : PredictEval.tokens(s)) {
                String before = s.substring(0, t[0]);
                String w = s.substring(t[0], t[0] + t[1]);
                words++;
                String[] r = predict(before + w);
                if (anySplit(r, 3)) { fp3++; if (fx.size() < show) fx.add("FP " + w + " → " + Arrays.toString(r)); }
                if (anySplit(r, 1)) fp1++;
                if (w.length() >= 6) {
                    longW++;
                    for (int j = 5; j < w.length(); j++)
                        if (anySplit(predict(before + w.substring(0, j)), 3)) {
                            fpp++;
                            if (fx.size() < show) fx.add("FPp " + w.substring(0, j) + " (" + w + ")");
                            break;
                        }
                }
            }
        }
        double[] on = stats(times);
        // o'chiq holat tezligi — xuddi shu so'z oxirlarida
        p.spaceSplit = false;
        times.clear();
        for (String s : sample) for (int[] t : PredictEval.tokens(s)) predict(s.substring(0, t[0] + t[1]));
        double[] off = stats(times);
        p.spaceSplit = true;
        System.out.printf("%-4s %-8s %-5d | %5d %5.1f%% %5.1f%% %5.1f%% %5.1f%% | %5d %5.1f%% %5.1f%% | %6d %5.2f%% %5.2f%% %5.2f%% | %.3f/%.3f (%.3f/%.3f)%n",
                lang.id, mf, seed, n1, pct(dead, n1), pct(r1, n1), pct(r3, n1), pct(r3dead, dead), n2, pct(q1, n2), pct(q3, n2),
                words, pct(fp3, words), pct(fp1, words), pct(fpp, longW), on[0], on[1], off[0], off[1]);
        for (String e : ex) System.out.println("   " + e);
        for (String e : fx) System.out.println("   " + e);
    }

    static double pct(int a, int b) { return 100.0 * a / Math.max(1, b); }

    /** [o'rtacha, p95] ms (birinchi 300 ta — JIT qizishi — tashlanadi). */
    static double[] stats(List<Long> t) {
        List<Long> x = new ArrayList<>(t.subList(Math.min(300, t.size()), t.size()));
        if (x.isEmpty()) return new double[]{0, 0};
        long sum = 0;
        for (long v : x) sum += v;
        Collections.sort(x);
        return new double[]{sum / 1e6 / x.size(), x.get((int) (x.size() * 0.95)) / 1e6};
    }

    static boolean letters(String s, int[] t) {
        for (int i = t[0]; i < t[0] + t[1]; i++) if (!Character.isLetter(s.charAt(i))) return false;
        return true;
    }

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
