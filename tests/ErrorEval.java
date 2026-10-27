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
import java.util.Locale;
import java.util.Random;

/**
 * Xato modeli (2.0 F3, ErrorModel) oflayn baholash. run_tests.sh ga kirmaydi — korpus repoda yo'q.
 * Faqat o'qitishda ishlatilmagan gaplar (D-041): uz/uzc — Leipzig %25 == 0 (uz — kirill → yangi lotin), ru/en — Tatoeba %50 == 0.
 * Havza qat'iy urug' bilan aralashtirilib ikkiga bo'linadi: dev (juft o'rinlar) — konstantalarni tanlash, test (toq) — faqat oxirida.
 * Har gapdan lug'atdagi ≥ 4 harfli bitta so'z buziladi, kursor so'z oxirida (RecorrectEval generatorlari kabi):
 *   slip    — bitta harf klaviaturada qo'shni harfga (natija lug'atda yo'q);
 *   mistake — tushunib qilinadigan xato (ErrorModel juftlari: uz q↔k i↔e o↔u, qo'shaloq harf, ng → n; uzc и↔е о↔у, qo'shaloq,
 *             нг → н; ru е↔и а↔о, qo'shaloq undosh, ь; en qo'shaloq, a/e/i) — turi tasodifiy (qo'llanadiganlar ichidan).
 * Har misol ErrorModel.ON = false ("oldin") va true ("keyin") bilan juft o'lchanadi: top-1 (o'rtadagi taklif), top-3, buzilgan
 * (oldin top-1 to'g'ri, keyin emas), vaqt. Toza so'z (buzilmagan): tuzatish chiqqan ulush va natija farqi (tuzilishi bo'yicha 0).
 *
 *   java ... ErrorEval <assets> <til> <gaplar.txt> [gaplar=2000] [urug'lar=1,2,3] [dev|test] [misollar=0]
 *   -Dgrid=0.2,0.35,0.5,0.7 — dev panjarasi: shu tilga tegishli har konstanta alohida (qolganlari joriy qiymatda) va hammasi birga.
 *   -Dset=SUB_PHON=0.3,DOUBLE=0.5 — konstantalarni vaqtincha o'zgartirish.
 */
public class ErrorEval {
    static Lang lang;
    static Predictor p;
    static LanguagePack pack;

    static final class Item {
        final String head, bad, target, type;
        final boolean slip;
        Item(String head, String bad, String target, String type, boolean slip) {
            this.head = head; this.bad = bad; this.target = target; this.type = type; this.slip = slip;
        }
    }

    static String vowels() {
        switch (lang.id) {
            case "uz": return "aeiouö";
            case "uzc": return "аеёиоуэюяў";
            case "ru": return "аеёиоуыэюя";
            default: return "aeiouy";
        }
    }

    static String subPairs() {
        switch (lang.id) {
            case "uz": return "qkieou";
            case "uzc": return "иеоу";
            case "ru": return "еиао";
            default: return "aeeiai";
        }
    }

    static boolean known(String w) { return pack.dict.contains(PersonalWords.key(w)); }

    static char sameCase(char model, char c) { return Character.isUpperCase(model) ? Character.toUpperCase(c) : c; }

    /** Tushunib qilinadigan xato; null — bu so'zga qo'llanmaydi. type — tur nomi. */
    static String[] mistake(String w, Random rnd) {
        String lw = w.toLowerCase(Locale.ROOT);
        List<String[]> opts = new ArrayList<>();        // [tur, natija]
        String pairs = subPairs(), vow = vowels();
        List<String> sub = new ArrayList<>(), dDrop = new ArrayList<>(), dAdd = new ArrayList<>(), ng = new ArrayList<>(), soft = new ArrayList<>();
        for (int i = 0; i < lw.length(); i++) {
            char c = lw.charAt(i);
            for (int k = 0; k + 1 < pairs.length(); k += 2) {
                char x = pairs.charAt(k), y = pairs.charAt(k + 1), to = c == x ? y : c == y ? x : 0;
                if (to != 0) sub.add(w.substring(0, i) + sameCase(w.charAt(i), to) + w.substring(i + 1));
            }
            if (i + 1 < lw.length() && lw.charAt(i + 1) == c && Character.isLetter(c)) dDrop.add(w.substring(0, i) + w.substring(i + 1));
            boolean dbl = (i > 0 && lw.charAt(i - 1) == c) || (i + 1 < lw.length() && lw.charAt(i + 1) == c);
            if (Character.isLetter(c) && vow.indexOf(c) < 0 && !dbl && i > 0) dAdd.add(w.substring(0, i + 1) + w.charAt(i) + w.substring(i + 1));
            if (i > 0 && (("uz".equals(lang.id) && c == 'g' && lw.charAt(i - 1) == 'n') || ("uzc".equals(lang.id) && c == 'г' && lw.charAt(i - 1) == 'н')))
                ng.add(w.substring(0, i) + w.substring(i + 1));
            if ("ru".equals(lang.id) && c == 'ь') soft.add(w.substring(0, i) + w.substring(i + 1));
            if ("ru".equals(lang.id) && c == 'т' && lw.startsWith("ся", i + 1)) soft.add(w.substring(0, i + 1) + "ь" + w.substring(i + 1));
        }
        String[][] groups = {{"sub"}, {"double-"}, {"double+"}, {"ng"}, {"soft"}};
        List<List<String>> lists = Arrays.asList(sub, dDrop, dAdd, ng, soft);
        List<Integer> types = new ArrayList<>();
        for (int t = 0; t < lists.size(); t++) {
            List<String> ok = new ArrayList<>();
            for (String s : lists.get(t)) if (!known(s) && pack.corrector.canCorrect(PersonalWords.key(s))) ok.add(s);
            lists.set(t, ok);
            if (!ok.isEmpty()) types.add(t);
        }
        if (types.isEmpty()) return null;
        int t = types.get(rnd.nextInt(types.size()));
        List<String> l = lists.get(t);
        return new String[]{groups[t][0], l.get(rnd.nextInt(l.size()))};
    }

    /** Qo'shni tugma opechatkasi (RecorrectEval.typo bilan bir xil). */
    static String slip(String w, Random rnd) {
        Corrector cr = pack.corrector;
        for (int tries = 0; tries < 20; tries++) {
            int i = rnd.nextInt(w.length());
            char c = Character.toLowerCase(w.charAt(i));
            List<Character> nb = new ArrayList<>();
            for (int k = 0; k < lang.alphabet.length(); k++) {
                char d = lang.alphabet.charAt(k);
                if (cr.isAdjacent(c, d)) nb.add(d);
            }
            if (nb.isEmpty()) continue;
            char d = nb.get(rnd.nextInt(nb.size()));
            if (Character.isUpperCase(w.charAt(i))) d = Character.toUpperCase(d);
            String out = w.substring(0, i) + d + w.substring(i + 1);
            if (!known(out)) return out;
        }
        return null;
    }

    static int idx(String[] r, String target) {
        String t = lang.canonical(target);
        for (int i = 0; i < r.length; i++) if (r[i] != null && lang.canonical(r[i]).equals(t)) return i;
        return -1;
    }

    static final class Score {
        int n, top1, top3, broken, fixed;
        long[] tOff, tOn;
        int tn;
        final java.util.TreeMap<String, int[]> byType = new java.util.TreeMap<>();     // tur → [n, oldin top-1, keyin top-1]
    }

    /** Barcha misollar joriy konstantalar bilan: [0] slip, [1] mistake; time — vaqt yig'iladi. */
    static Score[] run(List<Item> items, boolean time, List<String> ex, int show) {
        Score[] s = {new Score(), new Score()};
        for (Score x : s) { x.tOff = new long[items.size()]; x.tOn = new long[items.size()]; }
        for (Item it : items) {
            Score x = s[it.slip ? 0 : 1];
            String before = it.head + it.bad;
            ErrorModel.ON = false;
            long t0 = System.nanoTime();
            String[] off = p.predict(Predictor.context(before), 3);
            long t1 = System.nanoTime();
            ErrorModel.ON = true;
            String[] on = p.predict(Predictor.context(before), 3);
            long t2 = System.nanoTime();
            int a = idx(off, it.target), b = idx(on, it.target);
            x.n++;
            if (b == 0) x.top1++;
            if (b >= 0) x.top3++;
            int[] bt = x.byType.get(it.type);
            if (bt == null) x.byType.put(it.type, bt = new int[3]);
            bt[0]++;
            if (a == 0) bt[1]++;
            if (b == 0) bt[2]++;
            if (a == 0 && b != 0) x.broken++;
            if (a != 0 && b == 0) x.fixed++;
            if (time) { x.tOff[x.tn] = t1 - t0; x.tOn[x.tn] = t2 - t1; x.tn++; }
            if (ex != null && ex.size() < show && (MISS ? !it.slip && b != 0 : (a == 0) != (b == 0)))
                ex.add((b == 0 ? "+ " : "- ") + it.type + " " + it.bad + " → " + Arrays.toString(off) + " ⇒ " + Arrays.toString(on) + " (" + it.target + ")");
        }
        return s;
    }

    /** ErrorModel.ON = false bilan top-1/top-3 (oldin). */
    static int[] baseline(List<Item> items, boolean slip) {
        int[] r = new int[3];
        ErrorModel.ON = false;
        for (Item it : items) {
            if (it.slip != slip) continue;
            int a = idx(p.predict(Predictor.context(it.head + it.bad), 3), it.target);
            r[0]++;
            if (a == 0) r[1]++;
            if (a >= 0) r[2]++;
        }
        ErrorModel.ON = true;
        return r;
    }

    /** -Dmiss=1 — misollar: keyin ham top-1 bo'lmagan "mistake" lar (tahlil uchun). */
    static final boolean MISS = Boolean.getBoolean("miss");

    static double pct(int a, int n) { return 100.0 * a / Math.max(1, n); }

    static double p95(long[] t, int n) {
        if (n == 0) return 0;
        long[] c = Arrays.copyOf(t, n);
        Arrays.sort(c);
        return c[Math.min(n - 1, (int) (n * 0.95))] / 1e6;
    }

    static double mean(long[] t, int n) {
        long s = 0;
        for (int i = 0; i < n; i++) s += t[i];
        return n == 0 ? 0 : s / 1e6 / n;
    }

    static void set(String spec) throws Exception {
        if (spec == null || spec.isEmpty()) return;
        for (String kv : spec.split(",")) {
            String[] x = kv.split("=");
            ErrorModel.class.getDeclaredField(x[0]).setDouble(null, Double.parseDouble(x[1]));
        }
    }

    static String[] relevant() {
        switch (lang.id) {
            case "uz": case "uzc": return new String[]{"SUB_PHON", "DOUBLE", "NG"};
            case "ru": return new String[]{"RU_VOWEL", "DOUBLE", "RU_SOFT"};
            default: return new String[]{"EN_VOWEL", "DOUBLE"};
        }
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        lang = Lang.byId(a[1]);
        int want = a.length > 3 ? Integer.parseInt(a[3]) : 2000;
        String seeds = a.length > 4 ? a[4] : "1,2,3";
        boolean test = a.length > 5 && a[5].equals("test");
        int show = a.length > 6 ? Integer.parseInt(a[6]) : 0;
        set(System.getProperty("set"));
        List<String> pool = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[2]), "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) {
                int tab = line.indexOf('\t');
                String s = (tab >= 0 && tab < 10 ? line.substring(tab + 1) : line).trim();
                if (s.length() >= 10) pool.add(s);
            }
        }
        Collections.shuffle(pool, new Random(20261027));
        List<String> part = new ArrayList<>();
        for (int i = test ? 1 : 0; i < pool.size(); i += 2) part.add(pool.get(i));
        pack = LanguagePack.load(lang, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
        p = new Predictor();
        p.use(pack);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        RecorrectEval.lang = lang;

        int[] tot = new int[12];
        for (String seedS : seeds.split(",")) {
            long seed = Long.parseLong(seedS.trim());
            List<String> sample = new ArrayList<>(part);
            Collections.shuffle(sample, new Random(seed));
            sample = sample.subList(0, Math.min(want, sample.size()));
            Random rnd = new Random(seed * 31 + 7);
            List<Item> items = new ArrayList<>();
            int clean = 0, fixOff = 0, fixOn = 0, cleanDiff = 0;
            for (String raw : sample) {
                String s = RecorrectEval.prep(raw);
                List<int[]> ts = RecorrectEval.tokens(s);
                List<Integer> cand = new ArrayList<>();
                for (int i = 0; i < ts.size(); i++) {
                    String w = s.substring(ts.get(i)[0], ts.get(i)[0] + ts.get(i)[1]);
                    if (w.length() >= 4 && RecorrectEval.letters(w) && known(w)) cand.add(i);
                }
                // Toza so'z: tasodifiy ≥ 3 harfli so'z (lug'atda bo'lishi shart emas — ismlar ham)
                if (!ts.isEmpty()) {
                    int[] t = ts.get(rnd.nextInt(ts.size()));
                    String w = s.substring(t[0], t[0] + t[1]);
                    if (w.length() >= 3 && RecorrectEval.letters(w)) {
                        String before = s.substring(0, t[0] + t[1]);
                        ErrorModel.ON = false;
                        String[] off = p.predict(Predictor.context(before), 3);
                        boolean fOff = !p.corrections(w, 3).isEmpty();
                        ErrorModel.ON = true;
                        String[] on = p.predict(Predictor.context(before), 3);
                        boolean fOn = !p.corrections(w, 3).isEmpty();
                        clean++;
                        if (fOff) fixOff++;
                        if (fOn) fixOn++;
                        if (!Arrays.equals(off, on)) cleanDiff++;
                    }
                }
                if (cand.isEmpty()) continue;
                int[] t = ts.get(cand.get(rnd.nextInt(cand.size())));
                String w = s.substring(t[0], t[0] + t[1]);
                String head = s.substring(0, t[0]);
                String sl = slip(w, rnd);
                if (sl != null) items.add(new Item(head, sl, w, "slip", true));
                String[] m = mistake(w, rnd);
                if (m != null) items.add(new Item(head, m[1], w, m[0], false));
            }
            String grid = System.getProperty("grid");
            if (grid != null) {
                int[] bs = baseline(items, true), bm = baseline(items, false);
                System.out.printf("%s urug' %d dev panjarasi | oldin: slip top-1 %.1f%% (%d), mistake top-1 %.1f%% top-3 %.1f%% (%d)%n",
                        lang.id, seed, pct(bs[1], bs[0]), bs[0], pct(bm[1], bm[0]), pct(bm[2], bm[0]), bm[0]);
                String[] names = relevant();
                double[] keep = new double[names.length];
                for (int k = 0; k < names.length; k++) keep[k] = ErrorModel.class.getDeclaredField(names[k]).getDouble(null);
                for (int k = -1; k < names.length; k++) {
                    for (String v : grid.split(",")) {
                        double val = Double.parseDouble(v);
                        for (int q = 0; q < names.length; q++)
                            ErrorModel.class.getDeclaredField(names[q]).setDouble(null, k < 0 || q == k ? val : keep[q]);
                        Score[] sc = run(items, false, null, 0);
                        System.out.printf("  %-8s = %.2f | slip top-1 %.1f%% (buzildi %d) | mistake top-1 %.1f%% top-3 %.1f%% (buzildi %d, tuzaldi %d)%n",
                                k < 0 ? "hammasi" : names[k], val, pct(sc[0].top1, sc[0].n), sc[0].broken,
                                pct(sc[1].top1, sc[1].n), pct(sc[1].top3, sc[1].n), sc[1].broken, sc[1].fixed);
                    }
                }
                for (int q = 0; q < names.length; q++) ErrorModel.class.getDeclaredField(names[q]).setDouble(null, keep[q]);
                continue;
            }
            int[] bs = baseline(items, true), bm = baseline(items, false);
            List<String> ex = new ArrayList<>();
            run(items, true, null, 0);                  // isitish (JIT)
            Score[] sc = run(items, true, ex, show);
            int brokenAll = sc[0].broken + sc[1].broken, okBefore = bs[1] + bm[1];
            System.out.printf("%s %s urug' %d | slip %d: top-1 %.1f → %.1f%%, top-3 %.1f → %.1f%% | mistake %d: top-1 %.1f → %.1f%%, top-3 %.1f → %.1f%% | "
                            + "buzildi %d / %d avval to'g'ri (%.2f%%), tuzaldi %d | toza %d: tuzatish %.2f → %.2f%%, natija farqi %d | "
                            + "predict ms o'rt %.3f → %.3f, p95 %.3f → %.3f%n",
                    lang.id, test ? "test" : "dev", seed, bs[0], pct(bs[1], bs[0]), pct(sc[0].top1, sc[0].n), pct(bs[2], bs[0]), pct(sc[0].top3, sc[0].n),
                    bm[0], pct(bm[1], bm[0]), pct(sc[1].top1, sc[1].n), pct(bm[2], bm[0]), pct(sc[1].top3, sc[1].n),
                    brokenAll, okBefore, pct(brokenAll, okBefore), sc[0].fixed + sc[1].fixed, clean, pct(fixOff, clean), pct(fixOn, clean), cleanDiff,
                    (mean(sc[0].tOff, sc[0].tn) + mean(sc[1].tOff, sc[1].tn)) / 2, (mean(sc[0].tOn, sc[0].tn) + mean(sc[1].tOn, sc[1].tn)) / 2,
                    Math.max(p95(sc[0].tOff, sc[0].tn), p95(sc[1].tOff, sc[1].tn)), Math.max(p95(sc[0].tOn, sc[0].tn), p95(sc[1].tOn, sc[1].tn)));
            int[] add = {bs[0], bs[1], sc[0].top1, bs[2], sc[0].top3, bm[0], bm[1], sc[1].top1, bm[2], sc[1].top3, brokenAll, okBefore};
            for (int i = 0; i < add.length; i++) tot[i] += add[i];
            StringBuilder types = new StringBuilder("  turlar:");
            for (java.util.Map.Entry<String, int[]> e : sc[1].byType.entrySet())
                types.append(String.format(" %s %d: %.1f → %.1f%%;", e.getKey(), e.getValue()[0], pct(e.getValue()[1], e.getValue()[0]), pct(e.getValue()[2], e.getValue()[0])));
            System.out.println(types);
            for (String e : ex) System.out.println("  " + e);
        }
        if (tot[0] > 0)
            System.out.printf("%s %s JAMI | slip %d: top-1 %.1f → %.1f%% (%+.1f pp), top-3 %.1f → %.1f%% | mistake %d: top-1 %.1f → %.1f%% (%+.1f pp), "
                            + "top-3 %.1f → %.1f%% | buzildi %.2f%%%n", lang.id, test ? "test" : "dev",
                    tot[0], pct(tot[1], tot[0]), pct(tot[2], tot[0]), pct(tot[2], tot[0]) - pct(tot[1], tot[0]), pct(tot[3], tot[0]), pct(tot[4], tot[0]),
                    tot[5], pct(tot[6], tot[5]), pct(tot[7], tot[5]), pct(tot[7], tot[5]) - pct(tot[6], tot[5]), pct(tot[8], tot[5]), pct(tot[9], tot[5]),
                    pct(tot[10], tot[11]));
    }
}
