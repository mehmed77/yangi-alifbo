package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

/**
 * 1.5.0 F1: apostrofsiz yozuvni tiklash — SkeletonIndex va Predictor.restorations (togri → töğri, кандай → қандай).
 *   java ... SkeletonIndexTest <assets>
 */
public class SkeletonIndexTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static InputStream text(String s) throws IOException { return new ByteArrayInputStream(s.getBytes("UTF-8")); }

    static LanguagePack load(final File assets, String id) {
        return LanguagePack.load(Lang.byId(id), new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
    }

    static Predictor fresh(LanguagePack pk) {
        Predictor p = new Predictor();
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        return p;
    }

    static List<String> pred(Predictor p, String t) { return Arrays.asList(p.predict(Predictor.context(t), 3)); }
    static List<String> rest(Predictor p, String t) { return p.restorations(Predictor.context(t), 3); }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);

        // 1. uz skeleti
        String[][] uz = {{"töğri", "togri"}, {"maʼno", "mano"}, {"ma'no", "mano"}, {"xayot", "hayot"}, {"şahar", "sahar"},
                {"çoy", "coy"}, {"Özbekiston", "ozbekiston"}, {"ma’no", "mano"}};
        for (String[] t : uz) expect(t[1].equals(SkeletonIndex.of(t[0], "uz")), "uz of: " + t[0] + " → " + SkeletonIndex.of(t[0], "uz"));
        expect("söz".equals(SkeletonIndex.of("söz", "ru")) && "xayot".equals(SkeletonIndex.of("xayot", "en")), "ru/en — o'zgarmaydi");
        // 2. uzc skeleti
        String[][] uzc = {{"ўқиш", "укиш"}, {"ҳам", "хам"}, {"маъно", "мано"}, {"ғалаба", "галаба"}};
        for (String[] t : uzc) expect(t[1].equals(SkeletonIndex.of(t[0], "uzc")), "uzc of: " + t[0] + " → " + SkeletonIndex.of(t[0], "uzc"));

        // 3. Haqiqiy lug'at: indeks tartibi
        LanguagePack uzp = load(assets, "uz");
        SkeletonIndex si = uzp.skel;
        expect(si != null && si.size() > 0, "uz indeks qurildi: " + (si == null ? 0 : si.size()));
        expect(load(assets, "ru").skel == null && load(assets, "en").skel == null, "ru/en — indeks yo'q");
        expect(LanguagePack.loadLight(Lang.UZ, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        }).skel == null, "yengil paket (imlo) — indeks qurilmaydi");
        Suggester d = uzp.dict;
        // tartib va "skeleti o'zidan farqli" — build'ni qayta ishlatmasdan, lug'atdan mustaqil hisoblab tekshiriladi
        java.lang.reflect.Field of = SkeletonIndex.class.getDeclaredField("order");
        of.setAccessible(true);
        int[] order = (int[]) of.get(si);
        int unsorted = 0, same = 0;
        String prev = null;
        for (int w : order) {
            String key = d.keyAt(w), s = SkeletonIndex.of(key, "uz");
            if (s.equals(key)) same++;
            if (prev != null && prev.compareTo(s) > 0) unsorted++;
            prev = s;
        }
        expect(unsorted == 0, "indeks skelet bo'yicha tartiblangan (buzilgan juftlar: " + unsorted + ")");
        expect(same == 0, "har yozuvning skeleti o'zidan farqli (" + same + ")");

        // 4. exact
        expect(first(si.exact("togri", 3)).equals("töğri"), "exact(togri) = " + si.exact("togri", 3));
        expect(first(si.exact("yoq", 3)).equals("yöq"), "exact(yoq) = " + si.exact("yoq", 3));
        expect(first(si.exact("ozbekiston", 3)).equals("özbekiston"), "exact(ozbekiston) = " + si.exact("ozbekiston", 3));
        expect(si.exact("hayot", 3).isEmpty(), "exact(hayot) — bo'sh: " + si.exact("hayot", 3));
        expect(first(si.exact("xayot", 3)).equals("hayot"), "exact(xayot) = " + si.exact("xayot", 3));
        expect(first(si.exact("mano", 3)).equals("ma'no"), "exact(mano) = " + si.exact("mano", 3));
        expect(!si.exact("togri", 5).contains("togri"), "yozilgan kalit o'zi kirmaydi");
        expect(si.prefix("ozbekis", 3).contains("özbekiston"), "prefix(ozbekis) = " + si.prefix("ozbekis", 3));
        expect(!si.prefix("töğ", 5).contains("töğri"), "prefix: yozilgan kalit bilan boshlanadigan (oddiy to'ldirish) kirmaydi");

        // 5. Predictor
        Predictor p = fresh(uzp);
        // linguist (2026-10-26): yozilgan so'z lug'atda f=0 bo'lsa, variant kamida RESTORE_MIN_KNOWN (jon → jön chiqmasin)
        expect(!rest(p, "Men jon").contains("jön"), "jon (lug'atda, f=0) → jön tiklanmaydi: " + rest(p, "Men jon"));
        expect(rest(p, "Bu togri").contains("töğri"), "togri → töğri baribir tiklanadi");
        expect("Töğri".equals(first(pred(p, "Togri"))), "Togri → birinchi Töğri: " + pred(p, "Togri"));
        expect(pred(p, "U yoq").contains("yöq"), "yoq → yöq takliflarda: " + pred(p, "U yoq"));
        expect(pred(p, "ozbekis").contains("Özbekiston"), "ozbekis → Özbekiston: " + pred(p, "ozbekis"));
        expect(pred(p, "tugilgan").contains("tuğilgan"), "tugilgan → tuğilgan: " + pred(p, "tugilgan"));
        expect(pred(p, "xayot").contains("hayot"), "xayot → hayot: " + pred(p, "xayot"));
        p.tutuq = true;
        expect(pred(p, "mano").contains("maʼno"), "mano → maʼno (tutuq): " + pred(p, "mano"));
        p.tutuq = false;
        expect(rest(p, "t").isEmpty(), "1 harf — tiklash yo'q");

        // 6. Yolg'on yo'q: top-1000 so'z (diakritikasiz) va aniq so'zlar
        for (String w : new String[]{"ota", "bor", "kel", "son", "bola", "xat", "oq", "sol"})
            expect(rest(p, w).isEmpty(), "to'g'ri so'z tiklanmaydi: " + w + " → " + rest(p, w));
        int top = 0, got = 0;
        StringBuilder ex = new StringBuilder();
        for (String w : topWords(new File(assets, "uz_words.txt"), 1000)) {
            if (!SkeletonIndex.of(w, "uz").equals(w)) continue;   // faqat diakritikasiz so'zlar
            top++;
            List<String> r = p.restorations(Predictor.context(w + ""), 3);
            if (!r.isEmpty()) { got++; if (ex.length() < 300) ex.append(w).append("→").append(r).append(' '); }
        }
        expect(top > 300 && got * 100 <= top, "top-1000 dan tiklash olganlar ≤ 1%: " + got + "/" + top + " " + ex);
        System.out.println("top-1000 (diakritikasiz " + top + "): tiklash olgan " + got + " " + ex);

        // 6b. Tiklash faqat belgi qo'shadi: yozilgan ş/ö/' olib tashlanmaydi; atoqli ot va qisqartma
        expect(SkeletonIndex.restores("togri", "töğri", true, false) && SkeletonIndex.restores("mano", "ma'no", true, false)
                && SkeletonIndex.restores("hursand", "xursand", true, false) && SkeletonIndex.restores("ozbekis", "özbekiston", true, true),
                "restores: belgi qo'shiladi");
        expect(!SkeletonIndex.restores("şox", "soxta", true, true) && !SkeletonIndex.restores("töğri", "togri", true, false)
                && !SkeletonIndex.restores("ma'no", "mano", true, false), "restores: belgi olib tashlanmaydi");
        expect(SkeletonIndex.restores("кандай", "қандай", false, false) && SkeletonIndex.restores("мано", "маъно", false, false)
                && !SkeletonIndex.restores("қандай", "кандай", false, false), "restores: uzc");
        expect(rest(p, "şox").isEmpty() || !rest(p, "şox").contains("soxta"), "şox ↛ soxta: " + rest(p, "şox"));
        expect(!rest(p, "Biz Mars").contains("marş") && !rest(p, "Men Roza").contains("röza"),
                "gap o'rtasida bosh harfli — atoqli ot: " + rest(p, "Biz Mars") + rest(p, "Men Roza"));
        expect(rest(p, "Biz Ozbekiston").contains("özbekiston"), "atoqli ot varianti bor: " + rest(p, "Biz Ozbekiston"));
        expect(rest(p, "Roza").contains("röza") || rest(p, "Roza").isEmpty(), "gap boshida — oddiy qoida");
        expect(rest(p, "Bu VAZ").isEmpty() && rest(p, "TOGRI").isEmpty(), "butunlay katta harf — tiklanmaydi");

        // 7. Shaxsiy so'z: ≥ 2 marta yozilgan shakl — ataylab
        Predictor q = fresh(uzp);
        q.words.learn("yoq", false);
        expect(rest(q, "yoq").contains("yöq"), "shaxsiy yoq 1 marta — tiklanadi: " + rest(q, "yoq"));
        q.words.learn("yoq", false);
        expect(rest(q, "yoq").isEmpty(), "shaxsiy yoq 2 marta — tiklanmaydi: " + rest(q, "yoq"));
        q.usePersonal = false;
        expect(rest(q, "yoq").contains("yöq"), "usePersonal=false — shaxsiy hisob ishlatilmaydi");

        // 8. correct=false; ru/en
        Predictor r0 = fresh(uzp);
        r0.correct = false;
        expect(rest(r0, "togri").isEmpty() && !pred(r0, "togri").contains("töğri"), "correct=false — tiklash yo'q: " + pred(r0, "togri"));
        expect(rest(fresh(load(assets, "ru")), "кандай").isEmpty(), "ru — tiklash yo'q");
        expect(rest(fresh(load(assets, "en")), "togri").isEmpty(), "en — tiklash yo'q");

        // 9. Bigram: soxta model
        Predictor b = fresh(uzp);
        b.base = NgramModel.load(text("mening\tyoq:5\nsenda\työq:5\n"));
        expect(rest(b, "mening yoq").isEmpty(), "bigramda yozilgan shakl — tiklanmaydi: " + rest(b, "mening yoq"));
        expect("yöq".equals(first(rest(b, "senda yoq"))), "bigramda variant — birinchi: " + rest(b, "senda yoq"));

        // 10. Chastotasi 0 variant — yo'q (soxta lug'at)
        Predictor z = new Predictor();
        z.dict = Suggester.load(text("töğri\t0\n"));
        z.skel = SkeletonIndex.build(z.dict, "uz");
        expect(rest(z, "togri").isEmpty(), "chastotasi 0 variant taklif qilinmaydi: " + rest(z, "togri"));
        z.dict = Suggester.load(text("töğri\t5\n"));
        z.skel = SkeletonIndex.build(z.dict, "uz");
        expect(rest(z, "togri").contains("töğri"), "chastotasi 5 — taklif: " + rest(z, "togri"));
        // 11. Blocklist (soxta xesh)
        z.block = Blocklist.load(text("e " + Blocklist.hash("töğri") + "\n"));
        expect(rest(z, "togri").isEmpty() && !Arrays.asList(z.predict(Predictor.context("togri"), 3)).contains("töğri"),
                "qo'pol variant — yo'q");
        z.blockRude = false;
        expect(rest(z, "togri").contains("töğri"), "filtr o'chiq — bor");
        z.blockRude = true;
        z.block = null;
        z.words = PersonalWords.inMemory();
        z.words.hide("töğri");
        expect(rest(z, "togri").isEmpty(), "yashirilgan variant — yo'q");

        // 12. uzc
        LanguagePack uzcp = load(assets, "uzc");
        Predictor c = fresh(uzcp);
        expect(uzcp.skel != null && uzcp.skel.size() > 0, "uzc indeks: " + (uzcp.skel == null ? 0 : uzcp.skel.size()));
        expect(pred(c, "кандай").contains("қандай"), "кандай → қандай: " + pred(c, "кандай"));
        expect(pred(c, "булади").contains("бўлади"), "булади → бўлади: " + pred(c, "булади"));
        expect(pred(c, "Бу хам").contains("ҳам"), "хам → ҳам: " + pred(c, "Бу хам"));

        // 13. Tartib: fixMixed birinchi; corrections tiklashdan keyin, takrorsiz
        List<String> t = pred(p, "togri");
        expect(t.indexOf("töğri") == 0, "tiklash tuzatishdan oldin: " + t);
        expect(t.size() == new java.util.HashSet<>(t).size(), "takrorsiz: " + t);
        List<String> corr = p.corrections("togri", 3);
        for (String k : corr) if (!k.equals("töğri")) expect(t.indexOf(k) < 0 || t.indexOf(k) > 0, "tuzatish keyin: " + t);
        String fx = Transliterator.fixMixed("Тoшкент");
        List<String> fm = pred(c, "Тoшкент");
        expect(fx != null && fm.size() > 0 && fx.equals(fm.get(0)), "fixMixed birinchi: " + fm);

        // 14. Tezlik va xotira
        String[] probes = {"togri", "yoq", "ozbekis", "tugilgan", "xayot", "mano", "ko", "sa", "bol", "ozbekistonda", "gozal", "kop"};
        for (int i = 0; i < 2000; i++) for (String w : probes) { si.exact(w, 4); si.prefix(w, 3); }
        long[] times = new long[2000 * probes.length];
        int calls = 0;
        long t0all = System.nanoTime();
        for (int i = 0; i < 2000; i++)
            for (String w : probes) {
                long t0 = System.nanoTime();
                si.exact(w, 4);
                si.prefix(w, 3);
                times[calls++] = System.nanoTime() - t0;
            }
        double avg = (System.nanoTime() - t0all) / 1e6 / (2 * calls);
        Arrays.sort(times);
        double p99 = times[calls * 99 / 100] / 2e6, max = times[calls - 1] / 2e6;
        System.out.printf("exact/prefix: o'rtacha %.4f ms, p99 %.3f ms, maksimum %.3f ms; build %d ms; indeks %d so'z, %d KB%n",
                avg, p99, max, si.buildMillis, si.size(), si.memoryBytes() / 1024);
        expect(avg < 0.05, "exact/prefix o'rtacha < 0.05 ms: " + avg);
        expect(p99 < 1, "exact/prefix p99 < 1 ms: " + p99);   // maksimum faqat chop etiladi — JVM GC to'xtashi tasodifiy
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            long t0 = System.nanoTime();
            SkeletonIndex.build(d, "uz");
            best = Math.min(best, (System.nanoTime() - t0) / 1000000);
        }
        System.out.println("build (eng yaxshi 3 dan): " + best + " ms; uzc: " + uzcp.skel.size() + " so'z, " + uzcp.skel.buildMillis + " ms");
        expect(best < 300, "build < 300 ms: " + best);
        expect(si.memoryBytes() < 1_500_000 && uzcp.skel.memoryBytes() < 1_500_000, "xotira < 1.5 MB");
        // predict qo'shimcha vaqti
        Predictor off = fresh(uzp);
        off.skel = null;
        // navbatma-navbat 5 marta, eng kichigi — parallel yuklama (boshqa jarayonlar) o'lchovni buzmasin
        double on = Double.MAX_VALUE, offT = Double.MAX_VALUE;
        for (int r = 0; r < 5; r++) { on = Math.min(on, timePredict(p, probes)); offT = Math.min(offT, timePredict(off, probes)); }
        System.out.printf("predict: tiklash bilan %.4f ms, tiklashsiz %.4f ms (+%.4f)%n", on, offT, on - offT);
        expect(on - offT < 0.2, "predict qo'shimcha vaqti < 0.2 ms: " + (on - offT));

        System.out.println("SkeletonIndexTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }

    static String first(List<String> l) { return l.isEmpty() ? "" : l.get(0); }

    static double timePredict(Predictor p, String[] probes) {
        for (int i = 0; i < 300; i++) for (String w : probes) p.predict(Predictor.context("Men " + w), 3);
        long t0 = System.nanoTime();
        int n = 0;
        for (int i = 0; i < 1000; i++) for (String w : probes) { p.predict(Predictor.context("Men " + w), 3); n++; }
        return (System.nanoTime() - t0) / 1e6 / n;
    }

    /** Lug'atning eng ko'p ishlatiladigan n ta so'zi (norm). */
    static List<String> topWords(File f, int n) throws IOException {
        final java.util.ArrayList<String> w = new java.util.ArrayList<>();
        final java.util.ArrayList<Integer> c = new java.util.ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                w.add(PersonalWords.key(line.substring(0, tab)));
                c.add(Integer.parseInt(line.substring(tab + 1).trim()));
            }
        }
        Integer[] idx = new Integer[w.size()];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        Arrays.sort(idx, new java.util.Comparator<Integer>() {
            @Override public int compare(Integer x, Integer y) { return c.get(y) - c.get(x); }
        });
        List<String> out = new java.util.ArrayList<>();
        for (int i = 0; i < n && i < idx.length; i++) out.add(w.get(idx[i]));
        return out;
    }
}
