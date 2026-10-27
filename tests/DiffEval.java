package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 1.9.0 F3 oflayn baholash: özgarişni körsatuvçi takliflar (DiffMarks) haqiqiy Predictor takliflarida. run_tests.sh ga kirmaydi —
 * korpus repoda yo'q. Faqat o'qitishda ishlatilmagan gaplar (D-041): Leipzig o'zbek kirill, gap raqami %25 == 0 → yangi lotin.
 *   java ... DiffEval <assets> <uzb_community_2017-sentences.txt> [gaplar=2000] [urug'lar=1,2,3] [misollar=10]
 * Ssenariylar (RestoreEval/RecorrectEval generatorlari):
 *   (i) apostrofsiz yozuv (ö→o, ğ→g, ʼ o'chadi) — o'rtadagi taklif asl so'z bo'lsa: ≥ 1 belgi bormi, belgilar aynan ö/ğ/ʼ larmi;
 *   (ii) opechatka (bitta harf klaviaturada qo'shni harfga, natija lug'atda yo'q) — o'rtadagi taklif asl so'z bo'lsa: belgi bormi,
 *        aynan buzilgan o'rindami;
 *   (iii) toza prefiks (1–3 harf, so'z ≥ 4 harf) — har taklif: yolg'on belgi = taklif prefiksning sof davomi (yagona ko'rinishda),
 *        lekin belgilangan. Qabul: (iii) yolg'on ≤ 0.1%; (i)–(ii) belgilangan ≥ 95%.
 */
public class DiffEval {
    static LanguagePack pack;
    static Predictor p;
    static int show;

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        int want = a.length > 2 ? Integer.parseInt(a[2]) : 2000;
        String[] seeds = (a.length > 3 ? a[3] : "1,2,3").split(",");
        show = a.length > 4 ? Integer.parseInt(a[4]) : 10;
        List<String> pool = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[1]), "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int num;
                try { num = Integer.parseInt(line.substring(0, tab).trim()); } catch (NumberFormatException e) { continue; }
                if (num % 25 != 0) continue;                   // D-041: faqat ajratilgan gaplar
                String s = line.substring(tab + 1);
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
        pack = LanguagePack.load(Lang.UZ, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
        p = new Predictor();
        p.use(pack);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        System.out.println("havza: " + pool.size() + " gap (D-041 %25)");

        Stats all = new Stats();
        for (String sd : seeds) {
            long seed = Long.parseLong(sd.trim());
            List<String> sample = new ArrayList<>(pool);
            Collections.shuffle(sample, new Random(seed));
            sample = sample.subList(0, Math.min(want, sample.size()));
            Random rnd = new Random(seed * 31 + 7);
            Stats st = new Stats();
            for (String cyr : sample) run(Transliterator.convert(cyr), rnd, st);
            System.out.println("\n=== urug' " + sd + " (" + sample.size() + " gap)");
            st.print(false);
            all.add(st);
        }
        System.out.println("\n=== JAMI (" + seeds.length + " urug')");
        all.print(true);
    }

    static void run(String text, Random rnd, Stats st) {
        int i = 0, n = text.length();
        while (i < n) {
            if (!Character.isLetter(text.charAt(i))) { i++; continue; }
            int s = i;
            while (i < n && (Character.isLetter(text.charAt(i)) || (Suggester.norm(text.charAt(i)) == '\''
                    && i + 1 < n && Character.isLetter(text.charAt(i + 1))))) i++;
            String w = text.substring(s, i), before = text.substring(0, s), key = PersonalWords.key(w);
            if (w.length() < 2 || !pack.dict.contains(key)) continue;
            // (i) apostrofsiz
            String bad = plain(w);
            if (bad != null && bad.length() >= 2) {
                String[] r = p.predict(Predictor.context(before + bad), 3);
                if (r.length > 0 && r[0] != null && PersonalWords.key(r[0]).equals(key)) {
                    st.n[0]++;
                    int[] m = DiffMarks.marks(bad, r[0], Lang.UZ);
                    long t0 = System.nanoTime();
                    DiffMarks.marks(bad, r[0], Lang.UZ);
                    st.ns += System.nanoTime() - t0; st.calls++;
                    if (m.length > 0) st.marked[0]++; else st.ex(st.missEx, "i: " + bad + "→" + r[0]);
                    if (java.util.Arrays.equals(m, expectRestore(r[0]))) st.exact[0]++;
                    else st.ex(st.wrongEx, "i: " + bad + "→" + r[0] + " " + java.util.Arrays.toString(m));
                }
            }
            // (ii) opechatka
            if (w.length() >= 4) {
                int[] at = new int[1];
                String typo = typo(w, rnd, at);
                if (typo != null) {
                    String[] r = p.predict(Predictor.context(before + typo), 3);
                    if (r.length > 0 && r[0] != null && PersonalWords.key(r[0]).equals(key)) {
                        st.n[1]++;
                        int[] m = DiffMarks.marks(typo, r[0], Lang.UZ);
                        if (m.length > 0) st.marked[1]++; else st.ex(st.missEx, "ii: " + typo + "→" + r[0]);
                        if (r[0].length() == w.length() && java.util.Arrays.equals(m, new int[]{at[0]})) st.exact[1]++;
                        else st.ex(st.wrongEx, "ii: " + typo + "→" + r[0] + " " + java.util.Arrays.toString(m));
                    }
                }
            }
            // (iii) toza prefiks — har taklif
            if (w.length() >= 4) {
                for (int k = 1; k <= 3; k++) {
                    String pre = w.substring(0, k);
                    if (Suggester.norm(pre.charAt(k - 1)) == '\'') continue;
                    String[] r = p.predict(Predictor.context(before + pre), 3);
                    String cp = Lang.UZ.canonical(pre);
                    for (String x : r) {
                        if (x == null) continue;
                        st.sugg++;
                        int[] m = DiffMarks.marks(pre, x, Lang.UZ);
                        if (m.length == 0) continue;
                        st.markedSugg++;
                        if (Lang.UZ.canonical(x).startsWith(cp)) { st.falseMark++; st.ex(st.fpEx, pre + "→" + x + " " + java.util.Arrays.toString(m)); }
                        else st.ex(st.infoEx, pre + "→" + x + " " + java.util.Arrays.toString(m));
                    }
                }
            }
        }
    }

    /** (i) da kutilgan belgilar: ko'rinishdagi ö, ğ, ʼ (va apostrof turlari) o'rinlari. */
    static int[] expectRestore(String shown) {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < shown.length(); i++) {
            char c = Character.toLowerCase(shown.charAt(i));
            if (c == 'ö' || c == 'ğ' || Suggester.norm(c) == '\'') l.add(i);
        }
        int[] r = new int[l.size()];
        for (int i = 0; i < r.length; i++) r[i] = l.get(i);
        return r;
    }

    static String plain(String w) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (c == 'ö') b.append('o'); else if (c == 'Ö') b.append('O');
            else if (c == 'ğ') b.append('g'); else if (c == 'Ğ') b.append('G');
            else if (Suggester.norm(c) == '\'') continue;
            else b.append(c);
        }
        String out = b.toString();
        return out.equals(w) ? null : out;
    }

    static String typo(String w, Random rnd, int[] at) {
        Corrector cr = pack.corrector;
        Lang lang = Lang.UZ;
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
            if (!pack.dict.contains(PersonalWords.key(out))) { at[0] = i; return out; }
        }
        return null;
    }

    static final class Stats {
        long[] n = new long[2], marked = new long[2], exact = new long[2];
        long sugg, markedSugg, falseMark, ns, calls;
        List<String> missEx = new ArrayList<>(), wrongEx = new ArrayList<>(), fpEx = new ArrayList<>(), infoEx = new ArrayList<>();

        void ex(List<String> l, String s) { if (l.size() < show) l.add(s); }

        void add(Stats o) {
            for (int k = 0; k < 2; k++) { n[k] += o.n[k]; marked[k] += o.marked[k]; exact[k] += o.exact[k]; }
            sugg += o.sugg; markedSugg += o.markedSugg; falseMark += o.falseMark; ns += o.ns; calls += o.calls;
            for (String s : o.missEx) ex(missEx, s);
            for (String s : o.wrongEx) ex(wrongEx, s);
            for (String s : o.fpEx) ex(fpEx, s);
            for (String s : o.infoEx) ex(infoEx, s);
        }

        static double pc(long a, long b) { return 100.0 * a / Math.max(1, b); }

        void print(boolean examples) {
            String[] name = {"(i) apostrofsiz", "(ii) opechatka"};
            for (int k = 0; k < 2; k++)
                System.out.printf("%-17s o'rtada asl so'z %6d: belgilangan %.2f%%, belgilar aynan kutilgan %.2f%%%n",
                        name[k], n[k], pc(marked[k], n[k]), pc(exact[k], n[k]));
            System.out.printf("(iii) toza prefiks takliflar %d: belgili %.2f%%, yolg'on (sof davom belgilangan) %.3f%% (%d)%n",
                    sugg, pc(markedSugg, sugg), pc(falseMark, sugg), falseMark);
            System.out.printf("tezlik: %.4f ms/chaqiriq%n", ns / 1e6 / Math.max(1, calls));
            if (!examples) return;
            System.out.println("belgisiz qolgan: " + missEx);
            System.out.println("kutilganidan farqli belgilar: " + wrongEx);
            System.out.println("yolg'on (iii): " + fpEx);
            System.out.println("(iii) belgili (tuzatish/tiklash, ma'lumot): " + infoEx);
        }
    }
}
