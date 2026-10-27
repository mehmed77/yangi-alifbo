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
 * 1.9.0 F1 oflayn baholash: morfologik tuzatish (MorphFix) — oldin (morphFix = false) / keyin. Korpus repoda yo'q —
 * run_tests.sh ga KIRMAYDI. Leipzig uzb_community_2017, faqat D-041 da ajratilgan gaplar (raqami % 25 == 0, kirill → yangi lotin,
 * SuffixEval bilan bir xil havza); haqiqiy LanguagePack, shaxsiysiz. Kursor so'z oxirida (bo'sh joydan oldin).
 *   java ... MorphFixEval <assets> <uzb_community_2017-sentences.txt> <chat_uz.txt> [gaplar=2000] [urug'lar=1,2,3] [misollar=10]
 * Buzish (≥ 5 harfli so'z, natija lug'atda bo'lmasa): (a) qo'shni tugma almashtirish, (b) tushib qolish, (c) qo'shni o'rin
 * almashuvi, (d) qo'shaloq qo'shish, (e) qo'shimcha qismida k↔q, g↔ğ (SimRelUz). Hisobot — asl so'z lug'atda bor / yo'q va
 * R-list (asl so'z wellFormed, o'zagi f ≥ MIN_STEM_F — MorphFix.rootFreq).
 * FPc — toza tokenlarda o'rtadagi taklif MorphFix tufayli o'zgargan ulush (MorphFix faqat qo'shadi: o'rtadagi taklif farq qilsa —
 * u MorphFix nomzodi). Lug'atdagi yoki < 5 harfli tokenda ikkala variant ta'rifi bo'yicha bir xil — predict chaqirilmaydi.
 */
public class MorphFixEval {
    static final String[] KINDS = {"(a) qo'shni", "(b) tushib qolish", "(c) o'rin almashuvi", "(d) qo'shaloq", "(e) k/q g/ğ"};
    static final String[] CATS = {"lug'atda bor", "lug'atda yo'q", "R-list"};
    static Predictor on, off;
    static LanguagePack pack;
    static UzMorph.Dict md;
    static int show;
    // [tur][toifa]
    static int[][] n = new int[5][3], offTop3 = new int[5][3], onTop1 = new int[5][3], onTop3 = new int[5][3];
    static int mfMid, mfMidOk, mfAny, mfAnyOk;
    static long fpTok, fpEligible, fpc, fpUnknown, fpcUnknown;
    static long[] tOn = new long[1 << 20], tOff = new long[1 << 20], tMf = new long[1 << 20];
    static int ntOn, ntOff, ntMf;
    static List<String> ex = new ArrayList<>(), exR = new ArrayList<>(), exFp = new ArrayList<>();

    static boolean wordChar(char c) { return Character.isLetter(c) || Suggester.norm(c) == '\''; }

    static List<int[]> tokens(String s) {
        List<int[]> out = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            if (!wordChar(s.charAt(i))) { i++; continue; }
            int a = i;
            while (i < s.length() && wordChar(s.charAt(i))) i++;
            int b = i;
            while (a < b && Suggester.norm(s.charAt(a)) == '\'') a++;
            while (b > a && Suggester.norm(s.charAt(b - 1)) == '\'') b--;
            if (b > a) out.add(new int[]{a, b});
        }
        return out;
    }

    static boolean letters(String w) {
        for (int i = 0; i < w.length(); i++) if (!Character.isLetter(w.charAt(i))) return false;
        return true;
    }

    static String key(String w) { return Lang.UZ.canonical(w); }

    static String[] predict(Predictor p, String before, boolean timeOn) {
        if (before.length() > Predictor.WINDOW) before = before.substring(before.length() - Predictor.WINDOW);
        long t0 = System.nanoTime();
        String[] r = p.predict(Predictor.context(before), 3);
        long t = System.nanoTime() - t0;
        if (timeOn) { if (ntOn < tOn.length) tOn[ntOn++] = t; } else if (ntOff < tOff.length) tOff[ntOff++] = t;
        return r;
    }

    static int idx(String[] r, String target) {
        String t = key(target);
        for (int i = 0; i < r.length; i++) if (r[i] != null && key(r[i]).equals(t)) return i;
        return -1;
    }

    static char cased(char d, char orig) { return Character.isUpperCase(orig) ? Character.toUpperCase(d) : d; }

    /** Buzish; null — bu so'zni shu tur bilan buzib bo'lmadi (yoki natija lug'atda). */
    static String corrupt(int kind, String w, Random rnd) {
        Corrector cr = pack.corrector;
        String alpha = Lang.UZ.alphabet;
        for (int tries = 0; tries < 20; tries++) {
            String out = null;
            int i = rnd.nextInt(w.length());
            char c = Character.toLowerCase(w.charAt(i));
            switch (kind) {
                case 0: {
                    List<Character> nb = new ArrayList<>();
                    for (int k = 0; k < alpha.length(); k++) if (cr.isAdjacent(c, alpha.charAt(k))) nb.add(alpha.charAt(k));
                    if (nb.isEmpty()) continue;
                    out = w.substring(0, i) + cased(nb.get(rnd.nextInt(nb.size())), w.charAt(i)) + w.substring(i + 1);
                    break;
                }
                case 1:
                    if (i == 0) continue;
                    out = w.substring(0, i) + w.substring(i + 1);
                    break;
                case 2:
                    if (i + 1 >= w.length() || w.charAt(i) == w.charAt(i + 1)) continue;
                    out = w.substring(0, i) + w.charAt(i + 1) + w.charAt(i) + w.substring(i + 2);
                    break;
                case 3:
                    out = w.substring(0, i + 1) + w.charAt(i) + w.substring(i + 1);
                    break;
                default: {
                    // qo'shimcha qismi: UzMorph.stem dan keyingi harflar (lug'atdagi so'z uchun ham — yaxşilik = yaxşi + lik)
                    String s = UzMorph.stem(key(w), md);
                    if (s == null) return null;
                    List<Integer> pos = new ArrayList<>();
                    for (int k = s.length(); k < w.length(); k++) if ("kqgğ".indexOf(Character.toLowerCase(w.charAt(k))) >= 0) pos.add(k);
                    if (pos.isEmpty()) return null;
                    int k = pos.get(rnd.nextInt(pos.size()));
                    char x = Character.toLowerCase(w.charAt(k));
                    char y = x == 'k' ? 'q' : x == 'q' ? 'k' : x == 'g' ? 'ğ' : 'g';
                    out = w.substring(0, k) + cased(y, w.charAt(k)) + w.substring(k + 1);
                }
            }
            if (out != null && !pack.dict.contains(key(out))) return out;
            if (kind == 4) return null;
        }
        return null;
    }

    /** Toza matn: har token oxirida o'rtadagi taklif MorphFix tufayli o'zgardimi. */
    static void clean(String s, boolean chat) {
        for (int[] t : tokens(s)) {
            String w = s.substring(t[0], t[1]);
            if (!letters(w)) continue;
            fpTok++;
            String k = key(w);
            boolean known = pack.dict.contains(k);
            boolean unknown = !known && !Suffixes.wellFormed(k, md);
            if (unknown) fpUnknown++;
            if (known || k.length() < MorphFix.MIN_LEN) continue;
            fpEligible++;
            String before = s.substring(0, t[1]);
            String[] a = predict(on, before, true), b = predict(off, before, false);
            String ma = a.length > 0 ? a[0] : null, mb = b.length > 0 ? b[0] : null;
            if (ma != null && !ma.equals(mb)) {
                fpc++;
                if (unknown) fpcUnknown++;
                if (exFp.size() < show * 3) exFp.add((chat ? "chat " : "") + w + " → " + Arrays.toString(a));
            }
        }
    }

    static void corruptions(String s, Random rnd) {
        List<int[]> ts = tokens(s);
        List<int[]> cand = new ArrayList<>();
        for (int[] t : ts) { String w = s.substring(t[0], t[1]); if (w.length() >= 5 && letters(w)) cand.add(t); }
        if (cand.isEmpty()) return;
        int[] t = cand.get(rnd.nextInt(cand.size()));
        String w = s.substring(t[0], t[1]), head = s.substring(0, t[0]);
        String k = key(w);
        boolean inDict = pack.dict.contains(k);
        boolean rlist = !inDict && MorphFix.stemScoreFreq(k, md) >= MorphFix.MIN_STEM_F;
        for (int kind = 0; kind < 5; kind++) {
            String bad = corrupt(kind, w, rnd);
            if (bad == null) continue;
            String[] a = predict(on, head + bad, true), b = predict(off, head + bad, false);
            long t0 = System.nanoTime();
            List<String> mf = MorphFix.candidates(key(bad), pack.corrector, md, MorphFix.MAX_OUT + 2);
            if (ntMf < tMf.length) tMf[ntMf++] = System.nanoTime() - t0;
            int pa = idx(a, w), pb = idx(b, w);
            int[] cats = inDict ? new int[]{0} : rlist ? new int[]{1, 2} : new int[]{1};
            for (int c : cats) {
                n[kind][c]++;
                if (pb >= 0) offTop3[kind][c]++;
                if (pa == 0) onTop1[kind][c]++;
                if (pa >= 0) onTop3[kind][c]++;
            }
            String ma = a.length > 0 ? a[0] : null, mb = b.length > 0 ? b[0] : null;
            if (ma != null && !ma.equals(mb)) { mfMid++; if (pa == 0) mfMidOk++; }
            for (String x : a) {
                boolean fromMf = false;
                for (String y : mf) if (key(x).equals(y)) fromMf = true;
                if (!fromMf || Arrays.asList(b).contains(x)) continue;
                mfAny++;
                if (key(x).equals(k)) mfAnyOk++;
            }
            // misollar: R-list (tiklanishi kerak edi) alohida, keyin qolganlari
            if (!inDict && pa < 0 && (rlist ? exR.size() < show * 3 : ex.size() < show * 2))
                (rlist ? exR : ex).add(KINDS[kind] + " " + bad + " → " + Arrays.toString(a) + " ≠ " + w + " mf=" + mf);
        }
    }

    static String pct(long a, long b) { return String.format("%.1f%%", 100.0 * a / Math.max(1, b)); }

    static String timing(long[] t, int nt) {
        long[] x = Arrays.copyOf(t, nt);
        Arrays.sort(x);
        long sum = 0;
        for (long v : x) sum += v;
        if (nt == 0) return "—";
        return String.format("o'rtacha %.3f ms, p95 %.3f ms, p99 %.3f ms, maks %.2f ms (%d)", sum / 1e6 / nt, x[(int) (nt * 0.95)] / 1e6,
                x[(int) (nt * 0.99)] / 1e6, x[nt - 1] / 1e6, nt);
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        int want = a.length > 3 ? Integer.parseInt(a[3]) : 2000;
        String[] seeds = (a.length > 4 ? a[4] : "1,2,3").split(",");
        show = a.length > 5 ? Integer.parseInt(a[5]) : 10;
        List<String> pool = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[1]), "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int num;
                try { num = Integer.parseInt(line.substring(0, tab).trim()); } catch (NumberFormatException e) { continue; }
                if (num % 25 != 0) continue;                       // D-041: faqat ajratilgan qism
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
        final Suggester d = pack.dict;
        final Suggester stems = pack.stems;      // Predictor dagidek: f ≥ MIN_STEM_F so'rovlari kichik nusxadan
        md = new MorphFix.Lex() {
            @Override public int freq(String k) { return d.freq(k); }
            @Override public boolean prefixFreq(String k, int f) { return f == MorphFix.MIN_STEM_F ? stems.hasPrefixFreq(k, 0) : d.hasPrefixFreq(k, f); }
            @Override public String nextLetters(String k, int f) { return f == MorphFix.MIN_STEM_F ? stems.nextLetters(k, 0) : d.nextLetters(k, f); }
        };
        on = new Predictor();
        off = new Predictor();
        for (Predictor p : new Predictor[]{on, off}) {
            p.use(pack);
            p.words = PersonalWords.inMemory();
            p.phrases = PersonalPhrases.inMemory();
        }
        off.morphFix = false;
        System.out.println("havza (D-041, kirill → lotin): " + pool.size() + " gap");
        for (String sd : seeds) {
            List<String> sample = new ArrayList<>(pool);
            Collections.shuffle(sample, new Random(Long.parseLong(sd.trim())));
            sample = sample.subList(0, Math.min(want, sample.size()));
            Random rnd = new Random(Long.parseLong(sd.trim()) * 31 + 7);
            for (String cyr : sample) {
                String s = Transliterator.convert(cyr);
                clean(s, false);
                corruptions(s, rnd);
            }
        }
        long leipTok = fpTok, leipElig = fpEligible, leipFp = fpc, leipUnk = fpUnknown, leipFpU = fpcUnknown;
        System.out.println("\n=== Tiklash (" + seeds.length + " urug' × " + want + " gap) — top-3 oldin → keyin (top-1 keyin)");
        int[][] tot = new int[4][3];
        for (int k = 0; k < 5; k++) {
            StringBuilder b = new StringBuilder(String.format("%-22s", KINDS[k]));
            for (int c = 0; c < 3; c++) {
                b.append(String.format(" | %s %5d: %s → %s (%s)", CATS[c], n[k][c], pct(offTop3[k][c], n[k][c]), pct(onTop3[k][c], n[k][c]),
                        pct(onTop1[k][c], n[k][c])));
                tot[0][c] += n[k][c]; tot[1][c] += offTop3[k][c]; tot[2][c] += onTop3[k][c]; tot[3][c] += onTop1[k][c];
            }
            System.out.println(b);
        }
        StringBuilder b = new StringBuilder(String.format("%-22s", "JAMI"));
        for (int c = 0; c < 3; c++)
            b.append(String.format(" | %s %5d: %s → %s (%s)", CATS[c], tot[0][c], pct(tot[1][c], tot[0][c]), pct(tot[2][c], tot[0][c]),
                    pct(tot[3][c], tot[0][c])));
        System.out.println(b);
        System.out.println("MorphFix o'rtada (buzilgan so'zlarda): " + mfMid + ", top-1 aniqligi " + pct(mfMidOk, mfMid)
                + "; har qanday o'rinda yangi MorphFix taklifi: " + mfAny + ", to'g'risi " + pct(mfAnyOk, mfAny));
        System.out.println("\n=== Yolg'on (toza matn, so'z oxirida)");
        System.out.println("Leipzig: tokenlar " + leipTok + " (MorphFix ishlashi mumkin — lug'atda yo'q, ≥ 5 harf: " + leipElig + ")"
                + " | FPc " + leipFp + " = " + String.format("%.3f%%", 100.0 * leipFp / Math.max(1, leipTok))
                + " | tanilmagan (lug'atda yo'q, wellFormed emas) " + leipUnk + ": " + leipFpU + " = " + pct(leipFpU, leipUnk));
        fpTok = 0; fpEligible = 0; fpc = 0; fpUnknown = 0; fpcUnknown = 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[2]), "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) if (!line.trim().isEmpty()) clean(line.trim(), true);
        }
        System.out.println("chat: tokenlar " + fpTok + " (ishlashi mumkin: " + fpEligible + ") | FPc " + fpc + " = "
                + String.format("%.2f%%", 100.0 * fpc / Math.max(1, fpTok)) + " | tanilmagan " + fpUnknown + ": " + fpcUnknown);
        System.out.println("\n=== Tezlik (JVM)");
        System.out.println("predict keyin: " + timing(tOn, ntOn));
        System.out.println("predict oldin: " + timing(tOff, ntOff));
        System.out.println("MorphFix.candidates (buzilgan kalitlar): " + timing(tMf, ntMf));
        System.out.println("\nTopilmaganlar (lug'atda yo'q asl so'z):");
        for (String x : ex) System.out.println("  " + x);
        System.out.println("Topilmaganlar (R-list):");
        for (String x : exR) System.out.println("  " + x);
        System.out.println("Yolg'on misollar:");
        for (String x : exFp) System.out.println("  " + x);
    }
}
