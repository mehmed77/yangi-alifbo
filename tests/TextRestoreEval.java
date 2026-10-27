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
 * 1.7.0 F1 oflayn baholash: butun matnni tiklash (TextRestorer, Viterbi) vs "greedy" (har so'zga Predictor.restorations top-1,
 * faqat chap kontekst). Korpus repoda yo'q — run_tests.sh ga kirmaydi (RestoreEval kabi).
 *   java ... TextRestoreEval <assets> <uzb_community_2017-sentences.txt> [gaplar=2000] [urug'lar=1,2,3] [misollar=15]
 * Gaplar — faqat D-041 ajratilgan qismi (Leipzig gap raqami % 25 == 0 — n-gramga kirmagan); kirill → yangi lotin (Transliterator).
 * Ssenariylar: A — ö→o, ğ→g, ' o'chadi (ş ç qoladi — sh/ch dan aniq tiklanadi); B — A + so'zlarning 20% ida x↔h;
 * C — uzc ў→у қ→к ғ→г ҳ→х, ъ o'chadi (faqat ma'lumot — uzc lug'at chastotalari Leipzig'dan).
 * Metrikalar: M1 ta'sirlangan so'zlar to'g'ri tiklangan ulushi; M2 ta'sirlanmagan so'zlarga yolg'on o'zgarish; M3 so'z xatosi
 * oldin/keyin (nisbiy kamayish); M4 Viterbi vs greedy (M1 farqi, pp); M5 tezlik (ms / 1000 so'z).
 * Qabul (ROADMAP 1.7.0 F1): A: M1 ≥ 94%, M2 ≤ 0.4%, M3 ≤ −85%; B: M1 ≥ 90%; M4 ≥ +0.5 pp; M5 ≤ 50 ms.
 */
public class TextRestoreEval {
    static int show;

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        int want = a.length > 2 ? Integer.parseInt(a[2]) : 2000;
        String[] seeds = (a.length > 3 ? a[3] : "1,2,3").split(",");
        show = a.length > 4 ? Integer.parseInt(a[4]) : 15;

        List<String> pool = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[1]), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int num;
                try { num = Integer.parseInt(line.substring(0, tab)); } catch (NumberFormatException e) { continue; }
                if (num % 25 != 0) continue;                       // D-041: faqat n-gramga kirmagan gaplar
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
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
        LanguagePack uz = LanguagePack.load(Lang.UZ, op), uzc = LanguagePack.load(Lang.UZ_CYRL, op);
        System.out.printf("havza (ajratilgan qism): %d gap%n", pool.size());

        Stats[] all = {new Stats("A: ö/ğ/' tushgan"), new Stats("B: A + 20% x↔h"), new Stats("C: uzc ў/қ/ғ/ҳ/ъ (ma'lumot)")};
        for (String sd : seeds) {
            long seed = Long.parseLong(sd.trim());
            List<String> sample = new ArrayList<>(pool);
            Collections.shuffle(sample, new Random(seed));
            sample = sample.subList(0, Math.min(want, sample.size()));
            Random xh = new Random(seed * 7919);
            Stats[] st = {new Stats(all[0].name), new Stats(all[1].name), new Stats(all[2].name)};
            for (String cyr : sample) {
                String lat = Transliterator.convert(cyr);
                run(uz, lat, damageText(lat, 0, null), st[0]);
                run(uz, lat, damageText(lat, 1, xh), st[1]);
                run(uzc, cyr, damageText(cyr, 2, null), st[2]);
            }
            System.out.println("\n=== urug' " + sd + " (" + sample.size() + " gap)");
            for (int k = 0; k < 3; k++) { st[k].print(false); all[k].add(st[k]); }
        }
        System.out.println("\n=== JAMI (" + seeds.length + " urug')");
        for (Stats s : all) s.print(true);
    }

    // ---------- tokenlash (TextRestorer bilan bir xil: harf + so'z ichidagi apostrof) ----------
    static boolean apos(char c) { return c == '\'' || c == 'ʼ' || c == '‘' || c == '’' || c == 'ʻ'; }

    /** So'zlar chegaralari: [boshi, oxiri] juftlari. */
    static List<int[]> words(String t) {
        List<int[]> out = new ArrayList<>();
        int i = 0, n = t.length();
        while (i < n) {
            if (!Character.isLetter(t.charAt(i)) || apos(t.charAt(i))) { i++; continue; }
            int s = i;
            while (i < n && ((Character.isLetter(t.charAt(i)) && !apos(t.charAt(i)))
                    || (apos(t.charAt(i)) && i + 1 < n && Character.isLetter(t.charAt(i + 1)) && !apos(t.charAt(i + 1))))) i++;
            out.add(new int[]{s, i});
        }
        return out;
    }

    /** Ssenariy bo'yicha buzilgan matn (faqat so'zlar ichida; ajratgichlar o'z joyida). */
    static String damageText(String t, int mode, Random xh) {
        StringBuilder sb = new StringBuilder(t.length());
        int prev = 0;
        for (int[] w : words(t)) {
            sb.append(t, prev, w[0]);
            String word = t.substring(w[0], w[1]);
            if (mode == 1) {
                word = damage(word, 0);
                if (xh.nextInt(5) == 0) word = damage(word, 1);
            } else word = damage(word, mode);
            sb.append(word);
            prev = w[1];
        }
        return sb.append(t, prev, t.length()).toString();
    }

    static String damage(String w, int mode) {
        StringBuilder sb = new StringBuilder(w.length());
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (mode == 0) {
                if (c == 'ö') c = 'o'; else if (c == 'Ö') c = 'O'; else if (c == 'ğ') c = 'g'; else if (c == 'Ğ') c = 'G';
                else if (apos(c)) continue;
            } else if (mode == 1) {
                if (c == 'x') c = 'h'; else if (c == 'h') c = 'x'; else if (c == 'X') c = 'H'; else if (c == 'H') c = 'X';
            } else {
                switch (c) {
                    case 'ў': c = 'у'; break; case 'Ў': c = 'У'; break; case 'қ': c = 'к'; break; case 'Қ': c = 'К'; break;
                    case 'ғ': c = 'г'; break; case 'Ғ': c = 'Г'; break; case 'ҳ': c = 'х'; break; case 'Ҳ': c = 'Х'; break;
                    case 'ъ': case 'Ъ': continue;
                    default: break;
                }
            }
            sb.append(c);
        }
        return sb.toString();
    }

    // ---------- model va greedy ----------
    static TextRestorer.Model model(final LanguagePack pk) {
        final Suggester d = pk.dict;
        final NgramModel g = pk.ngrams;
        final Lang lang = pk.lang;
        final Blocklist bl = pk.block;
        return new TextRestorer.Model() {
            String ck(String w) { return w.indexOf('\'') < 0 ? w : lang.canonical(w); }
            @Override public int freq(String key) { return d.freq(key); }
            @Override public int count(String prev, String w) { return g.count(ck(prev), ck(w)); }
            @Override public int total(String prev) { return g.total(ck(prev)); }
            @Override public long totalFreq() { return d.totalFreq(); }
            @Override public boolean keep(String key) { return false; }
            @Override public boolean rude(String key) { return bl != null && bl.isBlocked(key); }
            @Override public boolean properForm(String key) { String f = d.form(key); return f != null && Character.isUpperCase(f.charAt(0)); }
            @Override public String form(String key) { String f = d.form(key); return f == null ? key : f; }
        };
    }

    static final java.util.Map<LanguagePack, Object[]> CACHE = new java.util.HashMap<>();

    /** Greedy: chapdan o'ngga, har so'zga Predictor.restorations top-1 (skeleti teng — to'ldirish emas), chapdagi so'zlar tiklangan. */
    static String greedy(LanguagePack pk, Predictor p, String text) {
        StringBuilder out = new StringBuilder(text.length());
        int prev = 0;
        for (int[] w : words(text)) {
            out.append(text, prev, w[0]);
            String word = text.substring(w[0], w[1]);
            List<String> r = p.restorations(Predictor.context(out.toString() + word), 1);
            String key = PersonalWords.key(word);
            if (!r.isEmpty() && SkeletonIndex.of(r.get(0), pk.lang.id).equals(SkeletonIndex.of(key, pk.lang.id))) {
                String f = pk.dict.form(r.get(0));
                out.append(Suggester.matchCase(f == null ? r.get(0) : f, word));
            } else out.append(word);
            prev = w[1];
        }
        return out.append(text, prev, text.length()).toString();
    }

    static void run(LanguagePack pk, String orig, String bad, Stats st) {
        Object[] c = CACHE.get(pk);
        if (c == null) {
            Predictor p = new Predictor();
            p.use(pk);
            p.words = PersonalWords.inMemory();
            p.phrases = PersonalPhrases.inMemory();
            c = new Object[]{model(pk), p};
            CACHE.put(pk, c);
        }
        long t0 = System.nanoTime();
        TextRestorer.Result r = TextRestorer.restore(bad, pk.lang, pk.skel, (TextRestorer.Model) c[0], false);
        st.ns += System.nanoTime() - t0;
        String gr = greedy(pk, (Predictor) c[1], bad);
        List<int[]> wo = words(orig), wb = words(bad), wr = words(r.text), wg = words(gr);
        if (wo.size() != wb.size() || wo.size() != wr.size() || wo.size() != wg.size()) { st.misaligned++; return; }
        for (int i = 0; i < wo.size(); i++) {
            String o = PersonalWords.key(sub(orig, wo.get(i))), b = PersonalWords.key(sub(bad, wb.get(i)));
            String x = PersonalWords.key(sub(r.text, wr.get(i))), g = PersonalWords.key(sub(gr, wg.get(i)));
            st.words++;
            if (o.equals(b)) {
                st.clean++;
                if (!x.equals(b)) { st.fp++; st.ex(st.fpEx, b + "→" + x); }
                if (!g.equals(b)) st.fpG++;
            } else {
                st.affected++;
                boolean known = pk.dict.contains(o);
                if (known) st.inDict++;
                if (x.equals(o)) st.ok++;
                else if (known) {
                    // sabab: lug'atda f=0 (indeks olmaydi) / gap o'rtasida bosh harf (atoqli ot qoidasi) / yozilgan shakl ham lug'atda / boshqa
                    String surf = sub(bad, wb.get(i));
                    if (pk.dict.freq(o) == 0) st.missF0++;
                    else if (Character.isUpperCase(surf.charAt(0)) && i > 0) st.missCap++;
                    else if (pk.dict.freq(b) >= 0) st.missTyped++;
                    else st.missOther++;
                }
                if (!x.equals(o) && known) st.ex(st.missEx, (i > 0 ? sub(r.text, wr.get(i - 1)) + " " : "") + b + "→" + x + " (" + o + ")"
                        + (i + 1 < wo.size() ? " " + sub(r.text, wr.get(i + 1)) : ""));
                if (g.equals(o)) st.okG++;
                if (known && x.equals(o)) st.okD++;
                if (known && g.equals(o)) st.okDG++;
                if (!known) st.unrec++;
                if (x.equals(o) && !g.equals(o)) st.ex(st.winEx, b + ": " + g + " → " + x);
                if (!x.equals(o) && g.equals(o)) st.ex(st.lossEx, b + ": " + g + " → " + x);
            }
            if (!x.equals(o)) { st.errAfter++; if (!o.equals(b) && !pk.dict.contains(o)) st.unrecAfter++; }
            if (!g.equals(o)) st.errG++;
        }
    }

    static String sub(String t, int[] w) { return t.substring(w[0], w[1]); }

    static final class Stats {
        final String name;
        long words, clean, affected, inDict, ok, okG, okD, okDG, unrec, unrecAfter, missF0, missCap, missTyped, missOther, fp, fpG, errAfter, errG, ns, misaligned;
        List<String> fpEx = new ArrayList<>(), missEx = new ArrayList<>(), winEx = new ArrayList<>(), lossEx = new ArrayList<>();

        Stats(String name) { this.name = name; }

        void ex(List<String> l, String s) { if (l.size() < show) l.add(s); }

        void add(Stats o) {
            words += o.words; clean += o.clean; affected += o.affected; inDict += o.inDict; ok += o.ok; okG += o.okG;
            okD += o.okD; okDG += o.okDG; unrec += o.unrec; unrecAfter += o.unrecAfter;
            missF0 += o.missF0; missCap += o.missCap; missTyped += o.missTyped; missOther += o.missOther;
            fp += o.fp; fpG += o.fpG; errAfter += o.errAfter; errG += o.errG; ns += o.ns; misaligned += o.misaligned;
            if (fpEx.isEmpty()) fpEx.addAll(o.fpEx);
            if (missEx.isEmpty()) missEx.addAll(o.missEx);
            if (winEx.isEmpty()) winEx.addAll(o.winEx);
            if (lossEx.isEmpty()) lossEx.addAll(o.lossEx);
        }

        static double pc(long a, long b) { return 100.0 * a / Math.max(1, b); }

        void print(boolean examples) {
            System.out.printf("[%s] so'z %d, ta'sirlangan %d (to'g'ri shakli lug'atda %d), ta'sirlanmagan %d%s%n", name, words, affected,
                    inDict, clean, misaligned > 0 ? ", tekislanmagan gap " + misaligned : "");
            System.out.printf("  M1 to'g'ri tiklangan: Viterbi %.2f%%, greedy %.2f%% (M4: %+.2f pp)%n", pc(ok, affected), pc(okG, affected),
                    pc(ok, affected) - pc(okG, affected));
            System.out.printf("  M1 (to'g'ri shakli lug'atda — D-039 maxraji): Viterbi %.2f%%, greedy %.2f%% (M4: %+.2f pp)%n",
                    pc(okD, inDict), pc(okDG, inDict), pc(okD, inDict) - pc(okDG, inDict));
            // f = 0 to'g'ri shakl (faqat imlo lug'atidan) — indeks variant sifatida olmaydi (D-015, D-039): maxrajdan chiqariladi
            System.out.printf("  M1 (to'g'ri shakli korpusda f≥1): Viterbi %.2f%%, greedy %.2f%% (M4: %+.2f pp)%n",
                    pc(okD, inDict - missF0), pc(okDG, inDict - missF0), pc(okD, inDict - missF0) - pc(okDG, inDict - missF0));
            System.out.printf("  tiklanmagan (lug'atda bor) sabablari: f=0 %d, gap o'rtasida bosh harf %d, yozilgan shakl ham lug'atda %d, boshqa %d%n",
                    missF0, missCap, missTyped, missOther);
            System.out.printf("  M2 yolg'on o'zgarish: Viterbi %.3f%% (%d), greedy %.3f%% (%d)%n", pc(fp, clean), fp, pc(fpG, clean), fpG);
            double before = pc(affected, words), after = pc(errAfter, words), afterG = pc(errG, words);
            System.out.printf("  M3 so'z xatosi: oldin %.2f%% → Viterbi %.2f%% (%+.1f%%), greedy %.2f%% (%+.1f%%)%n", before, after,
                    100 * (after - before) / Math.max(1e-9, before), afterG, 100 * (afterG - before) / Math.max(1e-9, before));
            // Lug'atda yo'q to'g'ri shakl — tiklab bo'lmaydi (lug'at chegarasi): xato hisobidan chiqarilgan variant
            long w2 = words - unrec;
            double b2 = pc(affected - unrec, w2), a2 = pc(errAfter - unrecAfter, w2);
            System.out.printf("  M3 (lug'atda yo'q %d so'z chiqarilgan): oldin %.2f%% → Viterbi %.2f%% (%+.1f%%)%n", unrec, b2, a2,
                    100 * (a2 - b2) / Math.max(1e-9, b2));
            System.out.printf("  M5 tezlik: %.2f ms / 1000 so'z%n", ns / 1e6 / Math.max(1, words) * 1000);
            if (!examples) return;
            if (!missEx.isEmpty()) System.out.println("  tiklanmagan (misollar): " + missEx);
            if (!fpEx.isEmpty()) System.out.println("  yolg'on (misollar): " + fpEx);
            if (!winEx.isEmpty()) System.out.println("  Viterbi yutgan (greedy → Viterbi): " + winEx);
            if (!lossEx.isEmpty()) System.out.println("  Viterbi yutqazgan (greedy → Viterbi): " + lossEx);
        }
    }
}
