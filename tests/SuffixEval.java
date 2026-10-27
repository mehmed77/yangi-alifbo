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
 * 1.6.0 F1 oflayn baholash: qo'shimchali shakllar (Suffixes) — to'ldirish va yolg'on tuzatishni to'xtatish, oldin/keyin.
 * Korpus repoda yo'q — run_tests.sh ga KIRMAYDI (RestoreEval/SpellEval kabi). Leipzig uzb_community_2017 kirill → yangi lotin
 * (Transliterator; uz lotin lug'ati Leipzig'dan qurilmagan — D-024), faqat D-041 da ajratilgan gaplar (raqami % 25 == 0).
 *   java ... SuffixEval <assets> <uzb_community_2017-sentences.txt> [gaplar=2000] [urug'lar=1,2,3] [misollar=12]
 * Variantlar: 0 — baza (1.5.2: sfx = null), 1 — faqat suffixComplete, 2 — faqat suffixGuard, 3 — ikkalasi.
 * M1 lug'atda yo'q va wellFormed so'zlar ulushi; M2 shu so'zlarda o'zak + 1 / 2 qo'shimcha harfidan keyin to'g'ri shakl top-3 da;
 * M3 KSR (Trnka & McCoy 2008, PredictEval usuli) va 2 harfdan to'ldirish top-3 — barcha so'zlarda; M4 shu so'zlarda (to'liq
 * yozilgan) tuzatish taklifi chiqishi (o'rtadagi yolg'on tuzatish); M5 sintetik 1-tahrir xatolari (600 eng chastotali so'z)
 * to'g'ri so'z top-3 da; M6 predict vaqti (o'rtacha, p95); M7 wellFormed so'z oxirigacha 1–3 harf qolganda 1-o'rindagi taklif
 * prefiks bilan boshlanmaydigan (qisqartiruvchi tuzatish) prefikslar ulushi.
 */
public class SuffixEval {
    static final int V = 4;
    static final String[] NAMES = {"baza (1.5.2)", "suffixComplete", "suffixGuard", "ikkalasi"};
    static int show;
    static Predictor[] p = new Predictor[V];
    static long[][] times = new long[V][];
    static int[] nt = new int[V];
    /** Sozlash jadvali: korpusdagi to'g'ri shaklga baza tuzatishining eng chastotali nomzodi; M5 da wellFormed xatoning asli. */
    static final List<Integer> FC_FREQ = new ArrayList<>(), M5_FREQ = new ArrayList<>();
    static final int[] KEEP = {100, 200, 300, 500, 1000, 2000, 5000};

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        int want = a.length > 2 ? Integer.parseInt(a[2]) : 2000;
        String[] seeds = (a.length > 3 ? a[3] : "1,2,3").split(",");
        show = a.length > 4 ? Integer.parseInt(a[4]) : 12;

        List<String> pool = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[1]), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int num;
                try { num = Integer.parseInt(line.substring(0, tab).trim()); } catch (NumberFormatException e) { continue; }
                String s = line.substring(tab + 1);
                // Yaratilgan shakllar sifati: korpusning BARCHA gaplaridagi so'z shakllari (faqat tekshiruv uchun to'plam)
                if (num % 5 == 1) addForms(Transliterator.convert(s));
                if (num % 25 != 0) continue;                       // D-041: faqat ajratilgan qism
                if (s.length() < 30 || s.length() > 300) continue;
                boolean uz = false, bad = false;
                for (int i = 0; i < s.length(); i++) {
                    char c = Character.toLowerCase(s.charAt(i));
                    if ("ўқғҳ".indexOf(c) >= 0) uz = true;
                    if (c == 'щ' || c == 'ы' || (c >= 'a' && c <= 'z')) { bad = true; break; }
                }
                if (uz && !bad) pool.add(s);
            }
        }
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
        long t0 = System.nanoTime();
        LanguagePack pk = LanguagePack.load(Lang.UZ, op);
        System.out.printf("havza (ajratilgan): %d gap; paket %d ms; suffixes %s qator%n", pool.size(), (System.nanoTime() - t0) / 1000000,
                pk.suffixes == null ? "YO'Q" : String.valueOf(pk.suffixes.size()));
        for (int v = 0; v < V; v++) {
            p[v] = new Predictor();
            p[v].use(pk);
            p[v].words = PersonalWords.inMemory();
            p[v].phrases = PersonalPhrases.inMemory();
            if (v == 0) p[v].sfx = null;
            p[v].suffixComplete = v == 1 || v == 3;
            p[v].suffixGuard = v == 2 || v == 3;
            times[v] = new long[1 << 16];
        }
        final Suggester d = pk.dict;
        dict = d;
        UzMorph.Dict md = new UzMorph.Dict() { @Override public int freq(String k) { return d.freq(k); } };

        Stats all = new Stats();
        for (String sd : seeds) {
            List<String> sample = new ArrayList<>(pool);
            Collections.shuffle(sample, new Random(Long.parseLong(sd.trim())));
            sample = sample.subList(0, Math.min(want, sample.size()));
            Stats st = new Stats();
            for (String cyr : sample) run(Transliterator.convert(cyr), d, md, st);
            System.out.println("\n=== urug' " + sd + " (" + sample.size() + " gap)");
            st.print(false);
            all.add(st);
        }
        System.out.println("\n=== JAMI (" + seeds.length + " urug')");
        all.print(true);
        for (int v = 0; v < V; v++)
            System.out.printf("yaratilgan (lug'atda yo'q) takliflar [%s]: %d, korpusda uchraydi (Leipzig 1/5, %d shakl): %.1f%%%n",
                    NAMES[v], gen[v], FORMS.size(), 100.0 * genReal[v] / Math.max(1, gen[v]));
        synthetic(d, 0, 600, "M5 sintetik 1-tahrir, 600 eng chastotali so'z");
        synthetic(d, 600, 1500, "M5b (ma'lumot) 601-1500-o'rindagi so'zlar - SUFFIX_KEEP_FREQ sozlashidan tashqari");
        for (int v = 0; v < V; v++) {
            long[] t = Arrays.copyOf(times[v], nt[v]);
            Arrays.sort(t);
            long sum = 0;
            for (long x : t) sum += x;
            System.out.printf("M6 predict [%s]: o'rtacha %.3f ms, p95 %.3f ms, p99 %.3f ms (%d chaqiruv namunasi)%n", NAMES[v],
                    sum / 1e6 / Math.max(1, t.length), t.length == 0 ? 0 : t[t.length * 95 / 100] / 1e6,
                    t.length == 0 ? 0 : t[t.length * 99 / 100] / 1e6, t.length);
        }
    }

    /** Korpusdagi so'z shakllari (gaplarning 1/5 qismi; Lang.UZ.canonical). */
    static final java.util.Set<String> FORMS = new java.util.HashSet<>();
    static Suggester dict;
    static long[] gen = new long[V], genReal = new long[V];

    static void addForms(String s) {
        int i = 0, n = s.length();
        while (i < n) {
            if (!wordChar(s.charAt(i))) { i++; continue; }
            int b = i;
            while (i < n && wordChar(s.charAt(i))) i++;
            FORMS.add(Lang.UZ.canonical(Suggester.trimApostrophes(s.substring(b, i))));
        }
    }

    static String[] predict(int v, String before) {
        long t = System.nanoTime();
        String[] r = p[v].predict(Predictor.context(before), 3);
        long dt = System.nanoTime() - t;
        for (String x : r) {               // lug'atda yo'q taklif — faqat yaratilgan shakl bo'lishi mumkin
            String k = Lang.UZ.canonical(x);
            if (dict.contains(k)) continue;
            gen[v]++;
            if (FORMS.contains(k)) genReal[v]++;
        }
        if (nt[v] < times[v].length) times[v][nt[v]++] = dt;
        else times[v][(int) ((dt ^ (dt >>> 7)) & (times[v].length - 1))] = dt;   // to'lgach — tasodifiy almashtirish
        return r;
    }

    static boolean hit(String[] r, String key) {
        for (String s : r) if (Lang.UZ.canonical(s).equals(key)) return true;
        return false;
    }

    static boolean wordChar(char c) { return Character.isLetter(c) || Suggester.norm(c) == '\''; }

    /** UzMorph tahlilidagi eng uzun o'zak uzunligi (o'zak f ≥ 1 yoki o'zak+moq; analyzable bilan bir xil qoidalar), yo'q — −1. */
    static int stemLen(final String key, final UzMorph.Dict d) {
        for (int i = key.length() - 1; i >= 2; i--) {
            final String q = key.substring(0, i);
            char last = q.charAt(i - 1);
            final String alt = last == 'g' ? q.substring(0, i - 1) + "k" : last == 'ğ' ? q.substring(0, i - 1) + "q" : null;
            // faqat shu bo'linish o'zaklari ko'rinadigan lug'at: analyzable faqat i nuqtada muvaffaq bo'la oladi
            UzMorph.Dict only = new UzMorph.Dict() {
                @Override public int freq(String k) {
                    if (k.equals(q) || k.equals(alt) || k.equals(q + "moq") || (alt != null && k.equals(alt + "moq"))) return d.freq(k);
                    return -1;
                }
            };
            if (UzMorph.analyzable(key, only)) return i;
        }
        return -1;
    }

    static void run(String s, Suggester d, UzMorph.Dict md, Stats st) {
        int i = 0, n = s.length();
        while (i < n) {
            if (!wordChar(s.charAt(i))) { i++; continue; }
            int b = i;
            while (i < n && wordChar(s.charAt(i))) i++;
            int e = i;
            while (b < e && Suggester.norm(s.charAt(b)) == '\'') b++;
            while (e > b && Suggester.norm(s.charAt(e - 1)) == '\'') e--;
            if (e <= b) continue;
            String w = s.substring(b, e), before = s.substring(0, b);
            String key = Lang.UZ.canonical(w);
            st.words++;
            // M3: KSR va 2 harfdan to'ldirish (barcha so'zlar)
            int len = w.length();
            st.ksBase += len + 1;
            for (int v = 0; v < V; v++) {
                int cost = len + 1;
                boolean two = false;
                for (int j = 0; j < len; j++) {
                    boolean h = hit(predict(v, before + w.substring(0, j)), key);
                    if (j == 2) two = h;
                    if (h) {
                        cost = j + 1;
                        if (j < 2 && len > 2) two = hit(predict(v, before + w.substring(0, 2)), key);
                        break;
                    }
                }
                st.ks[v] += cost;
                if (len > 2) { if (two) st.two[v]++; }
            }
            if (len > 2) st.twoN++;
            // M1: lug'atda yo'q, to'g'ri tuzilgan
            if (key.length() != w.length() || !Corrector.UZ.canCorrect(key) || d.contains(key)) continue;
            st.oov++;
            if (!Suffixes.wellFormed(key, md)) continue;
            st.wf++;
            // M4: to'liq yozilgan so'zga tuzatish taklifi
            for (int v = 0; v < V; v++) {
                List<String> c = p[v].corrections(w, 3);
                if (!c.isEmpty()) { st.fc[v]++; if (v == 0) st.ex(st.fcEx, w + "→" + c); if (v == 3) st.ex(st.fcLeft, w + "→" + c); }
                if (v == 0 && !c.isEmpty()) {          // sozlash: eng chastotali nomzod (skelet juftligi emas)
                    int mx = 0;
                    for (String x : c) if (!UzMorph.skeletonPair(Lang.UZ.canonical(w), x)) mx = Math.max(mx, d.freq(x));
                    FC_FREQ.add(mx);
                }
            }
            // M7: yozish davomida (oxirigacha 1–3 harf, prefiks ≥ 4) 1-o'rindagi taklif prefiks bilan boshlanmaydi — qisqartiruvchi
            // tuzatish (oilamizd → oilamiz; linguist o'lchovi, D-044)
            for (int t = 1; t <= 3; t++) {
                if (len - t < 4) continue;
                String pre = w.substring(0, len - t);
                st.shortN++;
                for (int v = 0; v < V; v++) {
                    String[] r = p[v].predict(Predictor.context(before + pre), 3);
                    if (r.length > 0 && !Lang.UZ.canonical(r[0]).startsWith(Lang.UZ.canonical(pre))) st.shortC[v]++;
                }
            }
            // M2: o'zak + 1 / 2 harf
            int sl = stemLen(key, md);
            if (sl < 0) continue;
            for (int k = 1; k <= 2; k++) {
                if (sl + k >= len) continue;
                st.m2n[k]++;
                for (int v = 0; v < V; v++) {
                    String[] r = predict(v, before + w.substring(0, sl + k));
                    if (hit(r, key)) st.m2[v][k]++;
                    else if (v == 3 && k == 1) st.ex(st.m2Miss, w.substring(0, sl + k) + "→" + Arrays.toString(r) + " (" + w + ")");
                }
            }
        }
    }

    /** M5: 600 eng chastotali so'zda bitta tahrir (o'chirish, qo'shni almashtirish, o'rin almashish, qo'shish) — top-3. */
    static void synthetic(final Suggester d, int from, int to, String label) {
        UzMorph.Dict md = new UzMorph.Dict() { @Override public int freq(String k) { return d.freq(k); } };
        List<String> top = new ArrayList<>();
        List<Integer> f = new ArrayList<>();
        for (int i = 0; i < d.size(); i++) {
            String k = d.keyAt(i);
            if (k.length() < 4 || !Corrector.UZ.canCorrect(k) || d.freqAt(i) < 1) continue;
            top.add(k); f.add(d.freqAt(i));
        }
        final List<Integer> ff = f;
        Integer[] idx = new Integer[top.size()];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        Arrays.sort(idx, new java.util.Comparator<Integer>() {
            @Override public int compare(Integer x, Integer y) { return Integer.compare(ff.get(y), ff.get(x)); }
        });
        Random rnd = new Random(42);
        String alpha = Lang.UZ.alphabet.replace("'", "");
        int n = 0, wf = 0;
        int[] hit = new int[V];
        List<String> lost = new ArrayList<>();
        for (int t = from; t < idx.length && t < to; t++) {
            String w = top.get(idx[t]);
            String typo = null;
            for (int tries = 0; tries < 20 && typo == null; tries++) {
                int pos = rnd.nextInt(w.length());
                StringBuilder sb = new StringBuilder(w);
                switch (rnd.nextInt(4)) {
                    case 0: sb.deleteCharAt(pos); break;
                    case 1: {
                        List<Character> adj = new ArrayList<>();
                        for (int c = 0; c < alpha.length(); c++) if (Corrector.adjacent(w.charAt(pos), alpha.charAt(c))) adj.add(alpha.charAt(c));
                        if (adj.isEmpty()) continue;
                        sb.setCharAt(pos, adj.get(rnd.nextInt(adj.size())));
                        break;
                    }
                    case 2: if (pos + 1 >= w.length() || w.charAt(pos) == w.charAt(pos + 1)) continue;
                        sb.setCharAt(pos, w.charAt(pos + 1)); sb.setCharAt(pos + 1, w.charAt(pos)); break;
                    default: sb.insert(pos, alpha.charAt(rnd.nextInt(alpha.length()))); break;
                }
                String c = sb.toString();
                if (!d.contains(c) && c.length() >= 3) typo = c;
            }
            if (typo == null) continue;
            n++;
            if (Suffixes.wellFormed(typo, md)) { wf++; if (from == 0) M5_FREQ.add(d.freq(w)); }
            for (int v = 0; v < V; v++) {
                boolean h = hit(p[v].predict(Predictor.context(typo), 3), w);
                if (h) hit[v]++;
                else if (v == 3 && hit(p[0].predict(Predictor.context(typo), 3), w)) lost.add(typo + "→" + w);
            }
        }
        System.out.printf("%s (%d xato; xato shakl wellFormed: %d)%n", label, n, wf);
        for (int v = 0; v < V; v++) System.out.printf("  [%s] top-3: %.1f%%%n", NAMES[v], 100.0 * hit[v] / Math.max(1, n));
        if (!lost.isEmpty()) System.out.println("  yo'qolgan (ikkalasi): " + lost);
        // Sozlash: wellFormed so'zda ham nomzod chastotasi ≥ T bo'lsa tuzatish qolsa — korpusdagi yolg'on tuzatish va M5 qaytishi
        if (from == 0) for (int T : KEEP) {
            int a = 0, b = 0;
            for (int x : FC_FREQ) if (x >= T) a++;
            for (int x : M5_FREQ) if (x >= T) b++;
            System.out.printf("  sozlash T=%d: korpus yolg'on tuzatish qoladi %d / %d, M5 wellFormed xato asli ≥ T: %d / %d%n",
                    T, a, FC_FREQ.size(), b, M5_FREQ.size());
        }
    }

    static final class Stats {
        long words, oov, wf, twoN, ksBase, shortN;
        long[] ks = new long[V], two = new long[V], fc = new long[V], shortC = new long[V];
        long[] m2n = new long[3];
        long[][] m2 = new long[V][3];
        List<String> fcEx = new ArrayList<>(), fcLeft = new ArrayList<>(), m2Miss = new ArrayList<>();

        void ex(List<String> l, String s) { if (l.size() < show) l.add(s); }

        void add(Stats o) {
            words += o.words; oov += o.oov; wf += o.wf; twoN += o.twoN; ksBase += o.ksBase; shortN += o.shortN;
            for (int v = 0; v < V; v++) {
                ks[v] += o.ks[v]; two[v] += o.two[v]; fc[v] += o.fc[v]; shortC[v] += o.shortC[v];
                for (int k = 0; k < 3; k++) m2[v][k] += o.m2[v][k];
            }
            for (int k = 0; k < 3; k++) m2n[k] += o.m2n[k];
            if (fcEx.isEmpty()) fcEx.addAll(o.fcEx);
            if (fcLeft.isEmpty()) fcLeft.addAll(o.fcLeft);
            if (m2Miss.isEmpty()) m2Miss.addAll(o.m2Miss);
        }

        static double pc(long a, long b) { return 100.0 * a / Math.max(1, b); }

        void print(boolean examples) {
            System.out.printf("so'zlar %d; lug'atda yo'q %d (%.2f%%); M1 wellFormed %d (%.2f%% so'z, %.1f%% lug'atda yo'qlarning)%n",
                    words, oov, pc(oov, words), wf, pc(wf, words), pc(wf, oov));
            for (int v = 0; v < V; v++)
                System.out.printf("  [%-14s] M2 top-3: +1 harf %.1f%%, +2 harf %.1f%% (birga %.1f%%; n=%d/%d) | M3 KSR %.2f%%, 2 harf %.2f%% | M4 tuzatish %d (%.1f%%)%n",
                        NAMES[v], pc(m2[v][1], m2n[1]), pc(m2[v][2], m2n[2]), pc(m2[v][1] + m2[v][2], m2n[1] + m2n[2]), m2n[1], m2n[2],
                        100 - pc(ks[v], ksBase), pc(two[v], twoN), fc[v], pc(fc[v], wf));
            for (int v = 0; v < V; v++)
                System.out.printf("  [%-14s] M7 yozish davomida 1-o'rinda qisqartiruvchi tuzatish: %d / %d (%.1f%%)%n",
                        NAMES[v], shortC[v], shortN, pc(shortC[v], shortN));
            if (!examples) return;
            System.out.println("  M4 baza misollari: " + fcEx);
            System.out.println("  M4 qolgan (ikkalasi): " + fcLeft);
            System.out.println("  M2 top-3 emas (+1 harf, ikkalasi): " + m2Miss);
        }
    }
}
