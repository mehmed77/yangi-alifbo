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
 * 1.5.0 F1 oflayn baholash: apostrofsiz yozuvni tiklash (SkeletonIndex + Predictor.restorations), oldin/keyin.
 * Korpus repoda yo'q — run_tests.sh ga kirmaydi (SpellEval kabi). Leipzig o'zbek kirill gaplari → yangi lotin (Transliterator) —
 * uz lotin lug'ati Leipzig'dan qurilmagan (D-024), ya'ni "ko'rilmagan" matn.
 *   java ... RestoreEval <assets> <uzb_community_2017-sentences.txt> [gaplar=2000] [urug'lar=1,2,3] [misollar=15]
 * Ssenariylar: (a) ö→o, ğ→g, ' o'chadi; (b) x↔h almashadi; (c) uzc (faqat ma'lumot — Leipzig uzc o'qitishda ishlatilgan):
 * ў→у қ→к ғ→г ҳ→х, ъ o'chadi. Har so'z alohida buziladi, oldingi so'zlar to'g'ri qoladi (kontekst).
 * Metrikalar: ta'sirlangan so'z (to'g'ri shakli lug'atda) — so'z oxirida (bo'sh joydan oldin) to'g'ri shakl top-1/top-3;
 * ta'sirlanmagan so'zlarga yolg'on tiklash ulushi; prefiks rejimida KSR (Trnka & McCoy 2008); predict vaqti.
 * Oldin = tiklashsiz (skel = null, ya'ni 1.4.0 predict), keyin = F1.
 */
public class RestoreEval {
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
                String s = tab >= 0 ? line.substring(tab + 1) : line;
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
        System.out.printf("havza: %d gap; uz indeks %d so'z (%d KB, %d ms), uzc %d so'z (%d KB, %d ms)%n", pool.size(),
                uz.skel.size(), uz.skel.memoryBytes() / 1024, uz.skel.buildMillis, uzc.skel.size(), uzc.skel.memoryBytes() / 1024,
                uzc.skel.buildMillis);

        Stats[] all = {new Stats("a: ö/ğ/' tushgan"), new Stats("b: x↔h"), new Stats("c: uzc ў/қ/ғ/ҳ/ъ (ma'lumot)")};
        for (String sd : seeds) {
            List<String> sample = new ArrayList<>(pool);
            Collections.shuffle(sample, new Random(Long.parseLong(sd.trim())));
            sample = sample.subList(0, Math.min(want, sample.size()));
            Stats[] st = {new Stats(all[0].name), new Stats(all[1].name), new Stats(all[2].name)};
            for (String cyr : sample) {
                String lat = Transliterator.convert(cyr);
                run(uz, lat, 0, st[0]);
                run(uz, lat, 1, st[1]);
                run(uzc, cyr, 2, st[2]);
            }
            System.out.println("\n=== urug' " + sd + " (" + sample.size() + " gap)");
            for (int k = 0; k < 3; k++) { st[k].print(false); all[k].add(st[k]); }
        }
        System.out.println("\n=== JAMI (" + seeds.length + " urug')");
        for (Stats s : all) s.print(true);
    }

    /** Ssenariy bo'yicha buzilgan shakl; o'zgarmasa — so'zning o'zi. */
    static String damage(String w, int mode) {
        StringBuilder sb = new StringBuilder(w.length());
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (mode == 0) {
                if (c == 'ö') c = 'o'; else if (c == 'Ö') c = 'O'; else if (c == 'ğ') c = 'g'; else if (c == 'Ğ') c = 'G';
                else if (Suggester.norm(c) == '\'') continue;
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

    static Predictor predictor(LanguagePack pk, boolean restore) {
        Predictor p = new Predictor();
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        if (!restore) p.skel = null;
        return p;
    }

    static final java.util.Map<LanguagePack, Predictor[]> PRED = new java.util.HashMap<>();

    static void run(LanguagePack pk, String text, int mode, Stats st) {
        Predictor[] pp = PRED.get(pk);
        if (pp == null) { pp = new Predictor[]{predictor(pk, false), predictor(pk, true)}; PRED.put(pk, pp); }
        Suggester d = pk.dict;
        int i = 0, n = text.length();
        while (i < n) {
            if (!Character.isLetter(text.charAt(i))) { i++; continue; }
            int s = i;
            while (i < n && (Character.isLetter(text.charAt(i)) || (Suggester.norm(text.charAt(i)) == '\''
                    && i + 1 < n && Character.isLetter(text.charAt(i + 1))))) i++;
            String w = text.substring(s, i);
            if (w.length() < 2) continue;
            String before = text.substring(0, s);
            String key = PersonalWords.key(w), bad = damage(w, mode);
            if (bad.equals(w)) {
                if (mode == 1) continue;                       // x/h siz so'zlar — (a) da hisoblanadi
                st.clean++;
                List<String> r = pp[1].restorations(Predictor.context(before + w), 3);
                if (!r.isEmpty()) { st.falsePos++; st.ex(st.fpEx, w + "→" + r); }
                continue;
            }
            if (bad.length() < 2) continue;
            st.affected++;
            boolean inDict = d.contains(key), corpus = d.freq(key) >= 1;
            if (!inDict) continue;
            st.inDict++;
            if (corpus) st.inCorpus++;
            String[] r0, r1;
            long t0 = System.nanoTime();
            r0 = pp[0].predict(Predictor.context(before + bad), 3);
            long t1 = System.nanoTime();
            r1 = pp[1].predict(Predictor.context(before + bad), 3);
            long t2 = System.nanoTime();
            st.ns0 += t1 - t0; st.ns1 += t2 - t1; st.calls++;
            int h0 = rank(r0, key), h1 = rank(r1, key);
            if (h0 == 0) st.top1[0]++;
            if (h0 >= 0) st.top3[0]++;
            if (h1 == 0) { st.top1[1]++; if (corpus) st.top1c++; }
            if (h1 >= 0) { st.top3[1]++; if (corpus) st.top3c++; }
            if (h1 != 0) st.ex(st.missEx, bad + "→" + java.util.Arrays.toString(r1) + " (" + w + (corpus ? "" : ", f=0") + ")");
            // Prefiks rejimi: buzilgan shakl harfma-harf yoziladi; to'g'ri shakl top-3 da chiqsa — tanlanadi (1 bosish)
            if (mode != 2) {
                for (int v = 0; v < 2; v++) {
                    int cost = w.length();
                    for (int k = 1; k <= bad.length(); k++) {
                        if (k + 1 >= cost) break;
                        if (rank(pp[v].predict(Predictor.context(before + bad.substring(0, k)), 3), key) >= 0) { cost = k + 1; break; }
                    }
                    st.ksCost[v] += cost;
                }
                st.ksLen += w.length();
            }
        }
    }

    static int rank(String[] r, String key) {
        for (int i = 0; i < r.length; i++) if (PersonalWords.key(r[i]).equals(key)) return i;
        return -1;
    }

    static final class Stats {
        final String name;
        long clean, falsePos, affected, inDict, inCorpus, top1c, top3c, calls, ns0, ns1, ksLen;
        long[] top1 = new long[2], top3 = new long[2], ksCost = new long[2];
        List<String> fpEx = new ArrayList<>(), missEx = new ArrayList<>();

        Stats(String name) { this.name = name; }

        void ex(List<String> l, String s) { if (l.size() < show) l.add(s); }

        void add(Stats o) {
            clean += o.clean; falsePos += o.falsePos; affected += o.affected; inDict += o.inDict; inCorpus += o.inCorpus;
            top1c += o.top1c; top3c += o.top3c; calls += o.calls; ns0 += o.ns0; ns1 += o.ns1; ksLen += o.ksLen;
            for (int v = 0; v < 2; v++) { top1[v] += o.top1[v]; top3[v] += o.top3[v]; ksCost[v] += o.ksCost[v]; }
            if (fpEx.isEmpty()) fpEx.addAll(o.fpEx);
            if (missEx.isEmpty()) missEx.addAll(o.missEx);
        }

        static double pc(long a, long b) { return 100.0 * a / Math.max(1, b); }

        void print(boolean examples) {
            System.out.printf("[%s] ta'sirlangan %d, to'g'ri shakli lug'atda %d (korpusda f≥1: %d)%n", name, affected, inDict, inCorpus);
            System.out.printf("  top-1: oldin %.1f%% → keyin %.1f%% (f≥1: %.1f%%)%n", pc(top1[0], inDict), pc(top1[1], inDict), pc(top1c, inCorpus));
            System.out.printf("  top-3: oldin %.1f%% → keyin %.1f%% (f≥1: %.1f%%)%n", pc(top3[0], inDict), pc(top3[1], inDict), pc(top3c, inCorpus));
            if (clean > 0) System.out.printf("  yolg'on tiklash: %d / %d ta'sirlanmagan so'z — %.2f%%%n", falsePos, clean, pc(falsePos, clean));
            if (ksLen > 0) System.out.printf("  KSR (prefiks rejimi): oldin %.1f%% → keyin %.1f%%%n",
                    100 - pc(ksCost[0], ksLen), 100 - pc(ksCost[1], ksLen));
            System.out.printf("  predict: oldin %.3f ms → keyin %.3f ms (+%.3f)%n", ns0 / 1e6 / Math.max(1, calls),
                    ns1 / 1e6 / Math.max(1, calls), (ns1 - ns0) / 1e6 / Math.max(1, calls));
            if (!examples) return;
            if (!missEx.isEmpty()) System.out.println("  top-1 emas (misollar): " + missEx);
            if (!fpEx.isEmpty()) System.out.println("  yolg'on (misollar): " + fpEx);
        }
    }
}
