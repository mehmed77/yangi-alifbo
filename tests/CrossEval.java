package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 1.8.0 F1 oflayn baholash: boshqa til rejimida yozilgan o'zbekcha so'z (CrossLang). Korpus repoda yo'q — run_tests.sh ga
 * kirmaydi (SwapEval kabi). Faqat o'qitishda ishlatilmagan gaplar (D-041 bo'linmasi): uz/uzc — Leipzig gap raqami %25 == 0
 * (uz lotin — kirill → yangi lotin), ru/en — Tatoeba gap raqami %50 == 0 ("raqam<TAB>gap" fayli).
 *
 *   java ... CrossEval <assets> <uzb_community_2017-sentences.txt> <ru_hold.txt> <en_hold.txt> [so'zlar=2000] [urug'lar=1,2,3] [misollar=8]
 *
 * R1 (so'z tugagach — bo'sh joydan keyin): o'zbekcha so'z ingliz/rus klaviaturasida "yozildi" → decide asl so'zni qaytardimi
 *   (katta-kichik harfsiz). Hisobga olinadi: ≥ 3 harf, faol til lug'ati bu yozuvni bilmaydi.
 *   E1 en→uz apostrofli (ö→o' ğ→g' ş→sh ç→ch ʼ→'), E2 en→uz apostrofsiz (ö→o ğ→g ş→sh ç→ch, ʼ o'chadi),
 *   E3 ru→uzc (ў→у қ→к ғ→г ҳ→х), E4 ru→uz (o'sha kirish, nishon — yangi lotin). R1-list — asl so'z swap ro'yxatida yoki UzMorph bilan tanilgan.
 *   Aniqlik — chiqqan takliflarning to'g'ri ulushi.
 * FP: ru va en gaplarining har so'zi o'z rejimida — FPc (toza so'z), FPt (1 harf klaviaturada qo'shni harfga, natija lug'atda yo'q).
 */
public class CrossEval {
    static final Lang UZ = Lang.UZ, UZC = Lang.UZ_CYRL, RU = Lang.RU, EN = Lang.EN;
    static LayoutSwap.Words wUz, wUzc;
    static Suggester dEn, dRu;
    static LayoutSwap.Known kEn, kRu;
    static int show;
    static long[] times = new long[1 << 20];
    static int nt;

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        int want = a.length > 4 ? Integer.parseInt(a[4]) : 2000;
        String[] seeds = (a.length > 5 ? a[5] : "1,2,3").split(",");
        show = a.length > 6 ? Integer.parseInt(a[6]) : 8;
        if ("0".equals(System.getenv("TUTUQ"))) CrossLang.TUTUQ = false;    // C2 ablyatsiyasi: TUTUQ=0 java …
        try (InputStream in = new FileInputStream(new File(assets, "swap_uz.txt"))) { wUz = LayoutSwap.Words.load(in); }
        try (InputStream in = new FileInputStream(new File(assets, "swap_uzc.txt"))) { wUzc = LayoutSwap.Words.load(in); }
        try (InputStream in = new FileInputStream(new File(assets, EN.words))) { dEn = Suggester.load(in); }
        try (InputStream in = new FileInputStream(new File(assets, RU.words))) { dRu = Suggester.load(in); }
        kEn = done(dEn);
        kRu = done(dRu);

        List<String> uzc = SwapEval.leipzig(a[1]), uz = new ArrayList<>();
        for (String s : uzc) uz.add(Transliterator.convert(s));
        List<String> ru = SwapEval.tatoeba(a[2]), en = SwapEval.tatoeba(a[3]);
        System.out.printf("havza: uz/uzc %d gap, ru %d, en %d; swap_uz %d, swap_uzc %d so'z%n", uz.size(), ru.size(), en.size(),
                wUz.size(), wUzc.size());

        System.out.println("\n=== R1: tiklash (" + want + " so'z × " + seeds.length + " urug')");
        System.out.println("tajriba            so'zlar  R1       aniqlik  noto'g'ri  ro'yxatda  R1-list   R1 (atoqli otsiz)");
        recall("E1 en→uz (o')", uz, 1, want, seeds);
        recall("E2 en→uz (o)", uz, 2, want, seeds);
        recall("E3 ru→uzc", uzc, 3, want, seeds);
        recall("E4 ru→uz", uzc, 4, want, seeds);

        System.out.println("\n=== FP: to'g'ri yozilgan gaplar (" + want + " gap × " + seeds.length + " urug')");
        System.out.println("til  so'zlar  FPc              opechatka  FPt");
        fp(EN, en, want, seeds);
        fp(RU, ru, want, seeds);

        long[] t = Arrays.copyOf(times, nt);
        Arrays.sort(t);
        long sum = 0;
        for (long x : t) sum += x;
        System.out.printf("%ndecide: o'rtacha %.4f ms, p95 %.4f ms, p99 %.4f ms, maks %.3f ms (%d chaqiruv)%n", sum / 1e6 / Math.max(1, nt),
                t[(int) (nt * 0.95)] / 1e6, t[(int) (nt * 0.99)] / 1e6, t[nt - 1] / 1e6, nt);
    }

    static LayoutSwap.Known done(final Suggester d) {
        return new LayoutSwap.Known() {   // so'z tugagan: faqat "ma'lummi" (AlifboIME ham shunday)
            @Override public boolean known(String k) { return d.contains(k); }
            @Override public boolean hasContinuation(String k) { return false; }
        };
    }

    static String decide(String typed, Lang from, Lang to, boolean sentenceStart) {
        long t0 = System.nanoTime();
        String r = CrossLang.decide(typed, from, to, to == UZ ? wUz : wUzc, from == EN ? kEn : kRu, sentenceStart);
        long dt = System.nanoTime() - t0;
        if (nt < times.length) times[nt++] = dt;
        return r;
    }

    // ---------- tiklash ----------
    static void recall(String name, List<String> pool, int mode, int want, String[] seeds) {
        Lang from = mode <= 2 ? EN : RU, to = mode == 3 ? UZC : UZ;
        Suggester fromDict = from == EN ? dEn : dRu;
        int total = 0, fired = 0, ok = 0, inList = 0, okList = 0, common = 0, okCommon = 0;
        List<String> bad = new ArrayList<>(), miss = new ArrayList<>();
        for (String sd : seeds) {
            List<String> sample = new ArrayList<>(pool);
            Collections.shuffle(sample, new Random(Long.parseLong(sd.trim())));
            int got = 0;
            outer:
            for (String s : sample) {
                int idx = -1;
                for (String w : SwapEval.tokens(s)) {
                    idx++;
                    if (SwapEval.letters(w) < 3) continue;
                    String typed = mode == 1 ? old(w, true) : mode == 2 ? old(w, false) : plainCyr(w);
                    if (fromDict.contains(from.canonical(typed))) continue;     // faol til lug'ati biladi — hisobga olinmaydi
                    if (got++ >= want) break outer;
                    total++;
                    String expect = mode == 4 ? UZ.canonical(Transliterator.convert(w, Transliterator.TO_NEW, false)) : to.canonical(w);
                    boolean listed = (to == UZ ? wUz : wUzc).contains(expect)
                            || (to == UZ && UzMorph.analyzable(expect, wUz.asDict()));
                    if (listed) inList++;
                    // Atoqli ot emas (linguist C1: gap o'rtasidagi bosh harfli so'z va ro'yxatda bosh harfli so'z — taklif yo'q)
                    boolean proper = (idx > 0 && Character.isUpperCase(w.charAt(0))) || (to == UZ ? wUz : wUzc).capitalized(expect);
                    if (!proper) common++;
                    String r = decide(typed, from, to, idx == 0);
                    if (r == null) { if (listed && !proper && miss.size() < show) miss.add(typed + " (" + w + ")"); continue; }
                    fired++;
                    if (to.canonical(r).equals(expect)) { ok++; if (listed) okList++; if (!proper) okCommon++; }
                    else if (bad.size() < show) bad.add(typed + " → " + r + " (" + w + ")");
                }
            }
        }
        System.out.printf("%-17s %6d  %5.1f%%   %5.1f%%   %5.2f%%     %5.1f%%     %5.1f%%    %5.1f%% (%d)%n", name, total,
                100.0 * ok / Math.max(1, total), 100.0 * ok / Math.max(1, fired), 100.0 * (fired - ok) / Math.max(1, total),
                100.0 * inList / Math.max(1, total), 100.0 * okList / Math.max(1, inList), 100.0 * okCommon / Math.max(1, common), common);
        if (show > 0) {
            if (!bad.isEmpty()) System.out.println("    noto'g'ri: " + bad);
            if (!miss.isEmpty()) System.out.println("    ro'yxatda, lekin topilmadi: " + miss);
        }
    }

    /** Yangi lotin → ingliz klaviaturasida yozilgani: apostrofli (o' g') yoki apostrofsiz (o g, tutuq tushadi). */
    static String old(String w, boolean apos) {
        StringBuilder b = new StringBuilder(w.length() + 4);
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i), l = Character.toLowerCase(c);
            boolean up = Character.isUpperCase(c);
            String o;
            if (l == 'ö') o = apos ? "o'" : "o";
            else if (l == 'ğ') o = apos ? "g'" : "g";
            else if (l == 'ş') o = "sh";
            else if (l == 'ç') o = "ch";
            else if (Suggester.norm(c) == '\'') o = apos ? "'" : "";
            else { b.append(c); continue; }
            if (up && !o.isEmpty()) o = Character.toUpperCase(o.charAt(0)) + o.substring(1);
            b.append(o);
        }
        return b.toString();
    }

    /** O'zbek kirill → rus klaviaturasida yozilgani: ў→у қ→к ғ→г ҳ→х (bosh harf saqlanadi). */
    static String plainCyr(String w) {
        String from = "ўқғҳЎҚҒҲ", to = "укгхУКГХ";
        StringBuilder b = new StringBuilder(w.length());
        for (int i = 0; i < w.length(); i++) {
            int k = from.indexOf(w.charAt(i));
            b.append(k >= 0 ? to.charAt(k) : w.charAt(i));
        }
        return b.toString();
    }

    // ---------- yolg'on ishga tushish ----------
    static void fp(Lang l, List<String> pool, int want, String[] seeds) {
        Lang[] targets = l == EN ? new Lang[]{UZ} : new Lang[]{UZC, UZ};
        Suggester d = l == EN ? dEn : dRu;
        Corrector cr = new Corrector(l);
        long words = 0, firedC = 0, typos = 0, firedT = 0;
        List<String> exC = new ArrayList<>(), exT = new ArrayList<>();
        for (String sd : seeds) {
            Random rnd = new Random(Long.parseLong(sd.trim()) * 31 + 7);
            List<String> sample = new ArrayList<>(pool);
            Collections.shuffle(sample, new Random(Long.parseLong(sd.trim())));
            sample = sample.subList(0, Math.min(want, sample.size()));
            for (String s : sample) {
                int idx = -1;
                for (String w : SwapEval.tokens(s)) {
                    idx++;
                    words++;
                    String r = null;
                    for (Lang t : targets) if (r == null) r = decide(w, l, t, idx == 0);
                    if (r != null) { firedC++; if (exC.size() < show * 2) exC.add(w + " → " + r); }
                    String bad = typo(w, l, d, cr, rnd);
                    if (bad == null) continue;
                    typos++;
                    r = null;
                    for (Lang t : targets) if (r == null) r = decide(bad, l, t, idx == 0);
                    if (r != null) { firedT++; if (exT.size() < show * 2) exT.add(bad + " (" + w + ") → " + r); }
                }
            }
        }
        System.out.printf("%-3s  %6d  %4d (%.3f%%)   %6d    %4d (%.3f%%)%n", l, words, firedC, 100.0 * firedC / words, typos, firedT,
                100.0 * firedT / Math.max(1, typos));
        if (show > 0) {
            if (!exC.isEmpty()) System.out.println("    FPc: " + exC);
            if (!exT.isEmpty()) System.out.println("    FPt: " + exT);
        }
    }

    /** RecorrectEval (a): bitta harf → klaviaturada qo'shni harf; natija lug'atda bo'lmasa. null — buzib bo'lmadi. */
    static String typo(String w, Lang lang, Suggester dict, Corrector cr, Random rnd) {
        if (w.length() < 2) return null;
        for (int tries = 0; tries < 20; tries++) {
            int i = rnd.nextInt(w.length());
            char c = Character.toLowerCase(w.charAt(i));
            List<Character> nb = new ArrayList<>();
            for (int k = 0; k < lang.alphabet.length(); k++) {
                char x = lang.alphabet.charAt(k);
                if (cr.isAdjacent(c, x)) nb.add(x);
            }
            if (nb.isEmpty()) continue;
            char x = nb.get(rnd.nextInt(nb.size()));
            if (Character.isUpperCase(w.charAt(i))) x = Character.toUpperCase(x);
            String out = w.substring(0, i) + x + w.substring(i + 1);
            if (!dict.contains(lang.canonical(out))) return out;
        }
        return null;
    }
}
