package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 1.6.0 F2 oflayn baholash: noto'g'ri joylashuvda yozilgan so'zni tiklash (LayoutSwap). Korpus repoda yo'q — run_tests.sh ga
 * kirmaydi (RestoreEval kabi). Faqat o'qitishda ishlatilmagan gaplar (D-041 bo'linmasi): uz/uzc — Leipzig gap raqami %25 == 0
 * (uz lotin — kirill → yangi lotin, Transliterator), ru/en — Tatoeba gap raqami %50 == 0 ("raqam<TAB>gap" fayli).
 *
 *   java ... SwapEval <assets> <uzb_community_2017-sentences.txt> <ru_hold.txt> <en_hold.txt> [so'zlar=2000] [urug'lar=1,2,3] [misollar=8]
 *
 * R (tiklash): mo'ljallangan tilning so'zi (≥ 3 harf) faol til joylashuvida "yoziladi" (tugma joyi bo'yicha teskari moslash;
 *   uz joylashuvida Engine almashtirishi ham — sh → ş va h.k.) → decide(faol til lug'ati, swap_<maqsad>.txt) to'g'ri so'zni
 *   qaytardimi. Juftlar: ru@uz, ru@en, uz@ru, en@ru, uzc@uz, uz@uzc. Qamrov (yetmaydigan tugmasiz so'zlar) — alohida.
 * FP (yolg'on ishga tushish): har tilning to'g'ri yozilgan gaplaridagi so'zlar (ismlar, lug'atdan tashqari shakllar bilan);
 *   faol til = shu til, maqsad — boshqa yozuvdagi barcha tillar. "so'z" — tugagan so'z (bo'sh joydan keyin), "prefiks" — yozish
 *   davomida (so'z boshlarida) ishga tushganlar ham.
 */
public class SwapEval {
    static final Lang UZ = Lang.UZ, UZC = Lang.UZ_CYRL, RU = Lang.RU, EN = Lang.EN;
    static int show;
    static final Map<Lang, LayoutSwap.Words> WORDS = new LinkedHashMap<>();
    static final Map<Lang, LayoutSwap.Known> KNOWN = new LinkedHashMap<>();
    /** So'z tugagan (bo'sh joydan keyin): faqat "ma'lummi" — davomi endi ahamiyatsiz (AlifboIME ham shunday). */
    static final Map<Lang, LayoutSwap.Known> DONE = new LinkedHashMap<>();
    static final Map<Lang, List<String>> POOL = new LinkedHashMap<>();
    static long calls, nanos;

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        int want = a.length > 4 ? Integer.parseInt(a[4]) : 2000;
        String[] seeds = (a.length > 5 ? a[5] : "1,2,3").split(",");
        show = a.length > 6 ? Integer.parseInt(a[6]) : 8;

        for (Lang l : Lang.ALL) {
            try (InputStream in = new FileInputStream(new File(assets, "swap_" + l.id + ".txt"))) { WORDS.put(l, LayoutSwap.Words.load(in)); }
            final Suggester d;
            try (InputStream in = new FileInputStream(new File(assets, l.words))) { d = Suggester.load(in); }
            KNOWN.put(l, new LayoutSwap.Known() {
                @Override public boolean known(String k) { return d.contains(k); }
                @Override public boolean hasContinuation(String k) { return d.hasContinuation(k, 0); }
            });
            DONE.put(l, new LayoutSwap.Known() {
                @Override public boolean known(String k) { return d.contains(k); }
                @Override public boolean hasContinuation(String k) { return false; }
            });
        }
        List<String> uzc = leipzig(a[1]), uz = new ArrayList<>();
        for (String s : uzc) uz.add(Transliterator.convert(s));
        POOL.put(UZ, uz);
        POOL.put(UZC, uzc);
        POOL.put(RU, tatoeba(a[2]));
        POOL.put(EN, tatoeba(a[3]));
        for (Map.Entry<Lang, List<String>> e : POOL.entrySet())
            System.out.printf("havza %s: %d gap; swap_%s.txt %d so'z%n", e.getKey(), e.getValue().size(), e.getKey(), WORDS.get(e.getKey()).size());

        Lang[][] pairs = {{RU, UZ}, {RU, EN}, {UZ, RU}, {EN, RU}, {UZC, UZ}, {UZ, UZC}};   // {maqsad, faol}
        System.out.println("\n=== R: tiklash (" + want + " so'z × " + seeds.length + " urug')");
        System.out.println("juft      qamrov   R(qamrovda)  R(yozish oxiri)  noto'g'ri  ro'yxatda  R(ro'yxatdagi)");
        for (Lang[] p : pairs) recall(p[0], p[1], want, seeds);

        System.out.println("\n=== FP: to'g'ri yozilgan gaplar (" + want + " gap × " + seeds.length + " urug')");
        System.out.println("til   so'zlar  FP(so'z)        FP(prefiks)");
        calls = 0; nanos = 0;
        for (Lang l : Lang.ALL) fp(l, want, seeds);
        System.out.printf("%ndecide o'rtacha: %.4f ms (%d chaqiruv)%n", nanos / 1e6 / Math.max(1, calls), calls);
    }

    // ---------- tiklash ----------
    static void recall(Lang target, Lang active, int want, String[] seeds) {
        int total = 0, covered = 0, ok = 0, okTyping = 0, wrong = 0, inList = 0, okInList = 0;
        List<String> miss = new ArrayList<>(), bad = new ArrayList<>();
        for (String sd : seeds) {
            List<String> sample = new ArrayList<>(POOL.get(target));
            Collections.shuffle(sample, new Random(Long.parseLong(sd.trim())));
            int got = 0;
            outer:
            for (String s : sample) {
                for (String w : tokens(s)) {
                    if (letters(w) < 3) continue;
                    if (got++ >= want) break outer;
                    total++;
                    String typed = typeIn(w, target, active);
                    if (typed == null) continue;
                    covered++;
                    String key = target.canonical(w);
                    boolean listed = WORDS.get(target).contains(key);
                    if (listed) inList++;
                    String rt = decide(typed, active, target, false);
                    if (rt != null && target.canonical(rt).equals(key)) okTyping++;
                    String r = decide(typed, active, target, true);
                    if (r != null && target.canonical(r).equals(key)) { ok++; if (listed) okInList++; }
                    else if (r != null) { wrong++; if (bad.size() < show) bad.add(typed + " → " + r + " (" + w + ")"); }
                    else if (listed && miss.size() < show) miss.add(typed + " (" + w + ")");
                }
            }
        }
        System.out.printf("%-4s@%-3s  %5.1f%%   %6.1f%%      %6.1f%%       %5.1f%%    %5.1f%%     %6.1f%%%n", target, active,
                100.0 * covered / total, 100.0 * ok / Math.max(1, covered), 100.0 * okTyping / Math.max(1, covered), 100.0 * wrong / Math.max(1, covered),
                100.0 * inList / Math.max(1, covered), 100.0 * okInList / Math.max(1, inList));
        if (show > 0) {
            if (!bad.isEmpty()) System.out.println("    noto'g'ri: " + bad);
            if (!miss.isEmpty()) System.out.println("    ro'yxatda, lekin topilmadi: " + miss);
        }
    }

    /** Mo'ljallangan so'zni faol til joylashuvida "yozish": tugma joyi bo'yicha, bosh harf saqlanadi; uz — Engine almashtirishi. */
    static String typeIn(String w, Lang target, Lang active) {
        StringBuilder sb = new StringBuilder(w.length());
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            char n = Suggester.norm(c), m = LayoutSwap.map(n, target, active);
            if (m != 0) { sb.append(Character.isUpperCase(c) ? Character.toUpperCase(m) : m); continue; }
            // ş tugmasi boshqa joylashuvda yo'q — o'zbek odatdagidek sh deb yozadi (ç/ö/ğ ning o'z tugmasi bor)
            String e = n == 'ş' ? "sh" : null;
            char m1 = e == null ? 0 : LayoutSwap.map(e.charAt(0), target, active), m2 = e == null ? 0 : LayoutSwap.map(e.charAt(1), target, active);
            if (m1 == 0 || m2 == 0) return null;
            sb.append(Character.isUpperCase(c) ? Character.toUpperCase(m1) : m1).append(m2);
        }
        return active == UZ ? Engine.convertText(sb) : sb.toString();
    }

    // ---------- yolg'on ishga tushish ----------
    static void fp(Lang l, int want, String[] seeds) {
        long words = 0, firedWord = 0, firedPrefix = 0;
        List<String> ex = new ArrayList<>();
        for (String sd : seeds) {
            List<String> sample = new ArrayList<>(POOL.get(l));
            Collections.shuffle(sample, new Random(Long.parseLong(sd.trim())));
            sample = sample.subList(0, Math.min(want, sample.size()));
            for (String s : sample) {
                for (String w : tokens(s)) {
                    words++;
                    boolean fw = false, fpx = false;
                    for (Lang t : Lang.ALL) {
                        if (!LayoutSwap.crossScript(l, t)) continue;
                        String r = decide(w, l, t, true);
                        if (r != null) { fw = true; if (ex.size() < show * 2) ex.add(w + " → " + r); }
                        for (int k = 1; k < w.length() && !fpx; k++) if (decide(w.substring(0, k), l, t, false) != null) fpx = true;
                    }
                    if (fw) firedWord++;
                    if (fw || fpx) firedPrefix++;
                }
            }
        }
        System.out.printf("%-4s  %6d  %5d (%.3f%%)  %5d (%.3f%%)%n", l, words, firedWord, 100.0 * firedWord / words, firedPrefix,
                100.0 * firedPrefix / words);
        if (show > 0 && !ex.isEmpty()) System.out.println("    misollar: " + ex);
    }

    static String decide(String typed, Lang from, Lang to, boolean done) {
        long t0 = System.nanoTime();
        String r = LayoutSwap.decide(typed, from, to, WORDS.get(to), (done ? DONE : KNOWN).get(from));
        nanos += System.nanoTime() - t0;
        calls++;
        return r;
    }

    // ---------- korpus ----------
    static List<String> tokens(String s) {
        List<String> out = new ArrayList<>();
        int i = 0, n = s.length();
        while (i < n) {
            while (i < n && !Character.isLetter(s.charAt(i))) i++;
            int b = i;
            while (i < n && (Character.isLetter(s.charAt(i)) || Suggester.norm(s.charAt(i)) == '\'')) i++;
            if (i > b) {
                String w = Suggester.trimApostrophes(s.substring(b, i));
                if (!w.isEmpty()) out.add(w);
            }
        }
        return out;
    }

    static int letters(String w) {
        int k = 0;
        for (int i = 0; i < w.length(); i++) if (Character.isLetter(w.charAt(i))) k++;
        return k;
    }

    /** Leipzig o'zbek kirill: ajratilgan gaplar (raqam % 25 == 0), lotin/rus harfsiz. */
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

    /** "raqam<TAB>gap" (tools: Tatoeba, raqam % 50 == 0 — n-gramga kirmagan). */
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
