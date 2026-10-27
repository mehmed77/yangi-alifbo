package uz.yangialifbo.keyboard;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 1.7.0 F2: tushib qolgan bo'sh joy — SpaceSplit (qoidalar, böşliq qo'shnilari ↔ Layouts) va Predictor ulanishi
 * (splittable, tartib, qo'pol/yashirilgan bo'lak, display, spaceSplit bayrog'i, tezlik).
 *   java ... SpaceSplitTest <assets>
 */
public class SpaceSplitTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    /** Sintetik model: "so'z:chastota ...", bigramlar "a b:son ...", qo'shimchali shakllar. */
    static SpaceSplit.Model model(String words, String bigrams, String wellFormed) {
        final Map<String, Integer> f = new HashMap<>();
        final Map<String, Integer> bg = new HashMap<>();
        final Set<String> wf = new HashSet<>();
        for (String t : words.trim().split("\\s+")) if (!t.isEmpty()) { int c = t.lastIndexOf(':'); f.put(t.substring(0, c), Integer.parseInt(t.substring(c + 1))); }
        if (!bigrams.trim().isEmpty())
            for (String t : bigrams.split(",")) { int c = t.lastIndexOf(':'); bg.put(t.substring(0, c).trim(), Integer.parseInt(t.substring(c + 1))); }
        if (!wellFormed.trim().isEmpty()) wf.addAll(Arrays.asList(wellFormed.trim().split("\\s+")));
        return new SpaceSplit.Model() {
            @Override public int freq(String k) { Integer v = f.get(k); return v == null ? -1 : v; }
            @Override public int count(String a, String b) { Integer v = bg.get(a + " " + b); return v == null ? 0 : v; }
            @Override public boolean wellFormed(String k) { return wf.contains(k); }
            @Override public boolean continues(String p) {
                for (Map.Entry<String, Integer> e : f.entrySet())
                    if (e.getKey().length() > p.length() && e.getKey().startsWith(p) && e.getValue() >= 0) return true;
                return false;
            }
        };
    }

    static List<String> sp(SpaceSplit.Model m, String key) { return SpaceSplit.splits(key, Lang.UZ, m, 3); }

    static InputStream text(String s) throws IOException { return new ByteArrayInputStream(s.getBytes("UTF-8")); }

    /** Kichik lug'at Predictor uchun (Suggester tartibi — norm bo'yicha alifbo). */
    static Suggester dict(String spec) throws IOException {
        List<String> rows = new ArrayList<>();
        for (String t : spec.trim().split("\\s+")) { int c = t.lastIndexOf(':'); rows.add(t.substring(0, c) + "\t" + t.substring(c + 1)); }
        Collections.sort(rows, new java.util.Comparator<String>() {
            @Override public int compare(String x, String y) { return PersonalWords.key(x).compareTo(PersonalWords.key(y)); }
        });
        StringBuilder sb = new StringBuilder();
        for (String r : rows) sb.append(r).append('\n');
        return Suggester.load(text(sb.toString()));
    }

    static Predictor fresh(LanguagePack pk) {
        Predictor p = new Predictor();
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        return p;
    }

    static List<String> pr(Predictor p, String before) { return Arrays.asList(p.predict(Predictor.context(before), 3)); }

    static boolean hasSplit(List<String> r) {
        for (String s : r) if (s.indexOf(' ') >= 0) return true;
        return false;
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        int savedMin = SpaceSplit.MIN_FREQ;

        // --- 1. tushib qolgan bo'sh joy
        SpaceSplit.Model m = model("salom:500 qalaysan:80 sa:40 lom:30", "salom qalaysan:30", "");
        expect(sp(m, "salomqalaysan").equals(Arrays.asList("salom qalaysan")), "salomqalaysan: " + sp(m, "salomqalaysan"));

        // --- 2. böşliq o'rniga qo'shni harf (b, n — böşliq ustida; a — yo'q)
        expect(sp(m, "salombqalaysan").equals(Arrays.asList("salom qalaysan")), "salombqalaysan: " + sp(m, "salombqalaysan"));
        expect(sp(m, "salomnqalaysan").equals(Arrays.asList("salom qalaysan")), "salomnqalaysan: " + sp(m, "salomnqalaysan"));
        expect(sp(m, "salomaqalaysan").isEmpty(), "salomaqalaysan (a — qo'shni emas): " + sp(m, "salomaqalaysan"));
        // tushib qolgan bo'sh joy qo'shni harfli bo'linishdan yuqori (jarima)
        SpaceSplit.Model mv = model("ish:100 lar:100 va:300 islar:50 vlar:1", "", "");
        List<String> iv = SpaceSplit.splits("islarvlar", Lang.UZ, mv, 3);
        expect(iv.isEmpty() || !iv.get(0).equals("isl arvlar"), "qo'shni harf jarimasi: " + iv);

        // --- 3. bigram ustunligi
        SpaceSplit.Model mb = model("bugun:300 keldi:200 bu:900 gunkeldi:30", "bugun keldi:5", "");
        List<String> bk = sp(mb, "bugunkeldi");
        expect(!bk.isEmpty() && bk.get(0).equals("bugun keldi"), "bugunkeldi: bigramli birinchi: " + bk);
        SpaceSplit.Model m2 = model("uyda:100 man:100 uy:100 daman:100", "uy daman:3", "");
        List<String> ud = sp(m2, "uydaman");
        expect(ud.size() == 2 && ud.get(0).equals("uy daman") && ud.get(1).equals("uyda man"), "ikki bo'linish — bigramlisi birinchi: " + ud);

        // --- 3b. yasama so'z chegarasi (GLUE): nima+ga… lug'atdagi so'z boshi — bigramsiz bo'linmaydi, bigram bilan bo'linadi
        // (linguist 2026-10-27: nimagap → nima gap, немогу → не могу)
        expect(sp(model("nima:500 gap:300 nimaga:400 nimagaki:20", "", ""), "nimagap").isEmpty(), "GLUE: bigramsiz nimagap — yo'q");
        List<String> ng = sp(model("nima:500 gap:300 nimaga:400 nimagaki:20", "nima gap:33", ""), "nimagap");
        expect(ng.equals(Arrays.asList("nima gap")), "GLUE: bigram bor — nimagap → " + ng);

        // --- 4. MIN_FREQ: bigramsiz past chastota — yo'q; bigram bilan f ≥ 1 yetarli
        SpaceSplit.MIN_FREQ = 20;
        SpaceSplit.Model mf = model("olma:100 nonlar:3", "", "");
        expect(sp(mf, "olmanonlar").isEmpty(), "bigramsiz, f < MIN_FREQ: " + sp(mf, "olmanonlar"));
        mf = model("olma:100 nonlar:3", "olma nonlar:1", "");
        expect(sp(mf, "olmanonlar").equals(Arrays.asList("olma nonlar")), "bigram bilan f=3: " + sp(mf, "olmanonlar"));
        mf = model("olma:100 nonlar:0", "", "");
        expect(sp(mf, "olmanonlar").isEmpty(), "f=0 (faqat imlo lug'ati) bo'lak — yo'q: " + sp(mf, "olmanonlar"));
        mf = model("olma:100 nonlar:25", "", "");
        expect(sp(mf, "olmanonlar").equals(Arrays.asList("olma nonlar")), "ikkalasi ≥ MIN_FREQ: " + sp(mf, "olmanonlar"));
        SpaceSplit.MIN_FREQ = savedMin;

        // --- 5. MIN_PART va MIN_LEN
        SpaceSplit.Model mp = model("a:1000 salom:500 men:300 da:300", "a salom:50", "");
        expect(sp(mp, "asalom").isEmpty(), "asalom → 'a salom' emas: " + sp(mp, "asalom"));
        expect(SpaceSplit.splits("menda", Lang.UZ, model("men:300 da:300", "men da:9", ""), 3).equals(Arrays.asList("men da")), "5 harf — bo'linadi");
        expect(SpaceSplit.splits("meda", Lang.UZ, model("me:300 da:300", "me da:9", ""), 3).isEmpty(), "< 5 harf — yo'q");
        // chetida apostrof — bo'lak emas
        SpaceSplit.Model ma = model("ma':50 noyöq:50 ma'no:80 yöq:500", "", "");
        expect(sp(ma, "ma'noyöq").equals(Arrays.asList("ma'no yöq")), "ma'noyöq: " + sp(ma, "ma'noyöq"));

        // --- 6. qo'shimchali shakl o'ng bo'lakda
        SpaceSplit.Model mw = model("kitob:400", "", "kitoblarimizda");
        expect(sp(mw, "kitobkitoblarimizda").equals(Arrays.asList("kitob kitoblarimizda")), "wellFormed(r): " + sp(mw, "kitobkitoblarimizda"));

        // --- 7. böşliq qo'shnilari: 3-harf qatorida (Lang.rows[2]) va Layouts dagi böşliq oralig'ida (± 0.5 tugma)
        Lang[] ls = {Lang.UZ, Lang.UZ_CYRL, Lang.RU, Lang.EN};
        Layouts.Layout[] lay = {Layouts.uzbek(false), Layouts.uzbekCyrillic(false), Layouts.russian(false), Layouts.english(false)};
        for (int li = 0; li < ls.length; li++) {
            String nb = SpaceSplit.spaceNeighbors(ls[li]);
            expect(nb.length() >= 4, ls[li] + ": qo'shnilar bor");
            List<List<Layouts.Key>> rows = lay[li].rows;
            List<Layouts.Key> bottom = rows.get(rows.size() - 1), r3 = rows.get(rows.size() - 2);
            float bt = 0, sx = -1, ex = -1, keyW = 0;
            for (Layouts.Key k : bottom) {
                if (k.code == Layouts.SPACE) { sx = bt; ex = bt + k.width; }
                if (k.code == Layouts.CHAR && keyW == 0) keyW = k.width;
                bt += k.width;
            }
            float lo = (sx - 0.5f * keyW) / bt, hi = (ex + 0.5f * keyW) / bt;   // ekran kengligiga nisbatan
            float rt = 0;
            for (Layouts.Key k : r3) rt += k.width;
            for (int i = 0; i < nb.length(); i++) {
                char ch = nb.charAt(i);
                expect(ls[li].rows[2].indexOf(ch) >= 0, ls[li] + ": " + ch + " — 3-harf qatorida");
                float x = 0, cx = -1;
                for (Layouts.Key k : r3) {
                    if (k.code == Layouts.CHAR && k.text.equals(String.valueOf(ch))) cx = (x + k.width / 2) / rt;
                    x += k.width;
                }
                expect(cx >= lo - 1e-4 && cx <= hi + 1e-4, ls[li] + ": " + ch + " böşliq oralig'ida (" + cx + " ∉ [" + lo + ", " + hi + "])");
            }
        }

        // --- Haqiqiy uz paketi
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
        LanguagePack uz = LanguagePack.load(Lang.UZ, op);
        Predictor p = fresh(uz);
        List<String> r = pr(p, "Men bugun olibkeldim");
        expect(!r.isEmpty() && r.get(0).equals("olib keldim"), "olibkeldim → o'rtada: " + r);
        r = pr(p, "Katta rahmatkatta");
        expect(r.contains("rahmat katta"), "rahmatkatta: " + r);
        r = pr(p, "Xöş nimagap");
        expect(r.contains("nima gap"), "nimagap (bigram bor — GLUE tekshirilmaydi): " + r);
        r = pr(p, "Katta rahmatkatta");
        expect(r.contains("rahmat katta"), "rahmatkatta: " + r);
        r = pr(p, "Men bugun olibnkeldim");
        expect(r.contains("olib keldim"), "olibnkeldim (qo'shni harf): " + r);

        // --- 8. bo'linmaydi
        for (String before : new String[]{"Bu kitobxon", "Men salomla", "Bizning universitetlarimizda", "Men Abdulaziz",
                "Men PDF", "Men ali1990", "Men ALIVALI", "Bu bugun"}) {
            r = pr(p, before);
            expect(!hasSplit(r), "bo'linmasin: " + before + " → " + r);
        }
        // --- 8b. SpaceSplit + yangi qo'shimchalar tartibi (UzMorph.follows, 1.7.0): to'g'ri fe'l shakllari bo'linmaydi.
        // -ib + -di + -ki ("köribdiki", "bilibdiki" — hikoyada keng) va -ib + -di + -mi; xato bo'linish "olib diki" chiqmasin
        for (String w : new String[]{"olibdiki", "aytibdiki", "köribdiki", "bilibdiki", "yozibdiki", "qaytibdiki", "oçibdimi",
                "kelibdilar", "olibdirmi", "kelmoqdalar", "borayotganimizda", "kitoblarimizni"}) {
            r = pr(p, "Bugun " + w);
            expect(!hasSplit(r), "qo'shimchali fe'l shakli bo'linmasin: " + w + " → " + r);
        }
        // gap boshida bosh harf — bo'linishi mumkin (ism qoidasi faqat gap o'rtasida)
        r = pr(p, "Olibkeldim");
        expect(r.contains("Olib keldim"), "gap boshi: Olibkeldim → " + r);

        // --- 9. tartib: tuzatish birinchi, bo'linish keyin; boshqa nomzod yo'q — bo'linish o'rtada
        Predictor ps = new Predictor();
        ps.dict = dict("salom:500 qalaysan:80 palomqalaysan:30");
        ps.base = NgramModel.load(text("salom\t=40 qalaysan:30\n"));
        ps.words = PersonalWords.inMemory();
        ps.phrases = PersonalPhrases.inMemory();
        r = pr(ps, "salomqalaysan");
        expect(r.size() >= 2 && r.get(0).equals("palomqalaysan") && r.get(1).equals("salom qalaysan"), "tuzatish → bo'linish: " + r);
        ps.dict = dict("salom:500 qalaysan:80");
        r = pr(ps, "salomqalaysan");
        expect(!r.isEmpty() && r.get(0).equals("salom qalaysan"), "faqat bo'linish — o'rtada: " + r);

        // --- 10. qo'pol bo'lak, shaxsiy ≥ 2, yashirilgan bo'lak
        ps.block = Blocklist.load(text("e " + Blocklist.hash("qalaysan") + "\n"));
        expect(!hasSplit(pr(ps, "salomqalaysan")), "qo'pol bo'lak — yo'q");
        ps.block = null;
        ps.words.learn("salomqalaysan", false);
        expect(hasSplit(pr(ps, "salomqalaysan")), "shaxsiy 1 marta — hali bo'linadi");
        ps.words.learn("salomqalaysan", false);
        expect(!hasSplit(pr(ps, "salomqalaysan")), "shaxsiy ≥ 2 — yo'q: " + pr(ps, "salomqalaysan"));
        ps.words = PersonalWords.inMemory();
        ps.words.hide("qalaysan");
        expect(!hasSplit(pr(ps, "salomqalaysan")), "yashirilgan bo'lak — yo'q");
        ps.words = PersonalWords.inMemory();

        // --- 11. display: bosh harf, tutuq, tiklash qilmaydi
        r = pr(ps, "Salomqalaysan");
        expect(!r.isEmpty() && r.get(0).equals("Salom qalaysan"), "Salomqalaysan → " + r);
        Predictor pt = new Predictor();
        pt.dict = dict("ma'no:80 yöq:500");
        pt.base = NgramModel.load(text("ma'no\t=9 yöq:5\n"));
        pt.words = PersonalWords.inMemory();
        pt.phrases = PersonalPhrases.inMemory();
        pt.tutuq = true;
        r = pr(pt, "ma'noyöq");
        expect(!r.isEmpty() && r.get(0).equals("maʼno yöq"), "ma'noyöq → maʼno yöq: " + r);
        r = pr(pt, "manoyoq");
        expect(!hasSplit(r), "bo'linish tiklash qilmaydi (manoyoq): " + r);
        pt.dict = dict("Toşkent:300 bordim:200");
        pt.base = NgramModel.load(text("toşkent\t=9 bordim:5\n"));
        r = pr(pt, "toşkentbordim");
        expect(!r.isEmpty() && r.get(0).equals("Toşkent bordim"), "lug'at ko'rinishi (atoqli ot): " + r);

        // --- 12. spaceSplit = false — eski xatti-harakat (bo'linish yo'q); mavjud testlar ikkala holatda o'tadi (run_tests.sh)
        ps.spaceSplit = false;
        expect(!hasSplit(pr(ps, "salomqalaysan")), "spaceSplit=false — bo'linish yo'q");
        ps.spaceSplit = true;

        // --- 13. tezlik: splits (haqiqiy uz paketi, 24 harf) o'rtacha < 0.1 ms, maksimum < 1 ms
        final Suggester d = uz.dict;
        SpaceSplit.Model real = new SpaceSplit.Model() {
            @Override public int freq(String k) { return d.freq(k); }
            @Override public int count(String x, String y) { return uz.ngrams == null ? 0 : uz.ngrams.count(x, y); }
            @Override public boolean wellFormed(String k) { return Suffixes.wellFormed(k, new UzMorph.Dict() { @Override public int freq(String q) { return d.freq(q); } }); }
            @Override public boolean continues(String x) { return d.hasContinuation(x, 0); }
        };
        String[] keys = {"universitetlarimizdabugu", "salomqalaysanbugunkeldi", "olibkeldimmenbugunuydaa", "rahmattkattayordamberdin"};
        for (int i = 0; i < 2000; i++) SpaceSplit.splits(keys[i % keys.length], Lang.UZ, real, 2);
        long sum = 0;
        int calls = 4000;
        long[] ts = new long[calls];
        for (int i = 0; i < calls; i++) {
            long t = System.nanoTime();
            SpaceSplit.splits(keys[i % keys.length], Lang.UZ, real, 2);
            ts[i] = System.nanoTime() - t;
            sum += ts[i];
        }
        Arrays.sort(ts);
        double avg = sum / 1e6 / calls, p999 = ts[calls - 1 - calls / 1000] / 1e6, max = ts[calls - 1] / 1e6;
        System.out.printf("splits: o'rtacha %.4f ms, p99.9 %.3f ms, maksimum %.3f ms%n", avg, p999, max);
        expect(avg < 0.1, "splits o'rtacha < 0.1 ms: " + avg);
        // maksimum < 1 ms: bitta-ikkita GC/JIT sakrashi (JVM, kompyuter yuklangan) hisobga olinmaydi — 99.9-protsentil
        expect(p999 < 1, "splits p99.9 < 1 ms: " + p999);

        System.out.println("SpaceSplitTest: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }
}
