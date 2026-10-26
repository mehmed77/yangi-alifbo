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

/**
 * 1.5.0 F3: kontekstli to'ldirish va yaqinda ishlatilganlik (ContextRanker), n-gram =N formati.
 *   java ... ContextRankerTest <assets>
 */
public class ContextRankerTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }
    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-12; }

    /** Soxta manba: bigram/trigram jadvali, lug'at chastotasi, rad etilganlar. */
    static class Fake extends ContextRanker.Source {
        final Map<String, String[]> next = new HashMap<>();
        final Map<String, int[]> counts = new HashMap<>();
        final Map<String, Integer> totals = new HashMap<>();
        final Map<String, Long> uni = new HashMap<>();
        final List<String> dictOrder = new ArrayList<>();      // chastota bo'yicha (lug'at qidiruvi kabi)
        final HashSet<String> rejected = new HashSet<>();
        void ctx(String ctx, int t, Object... kv) {
            String[] ws = new String[kv.length / 2]; int[] cs = new int[kv.length / 2];
            for (int i = 0; i < ws.length; i++) { ws[i] = (String) kv[2 * i]; cs[i] = (Integer) kv[2 * i + 1]; }
            next.put(ctx, ws); counts.put(ctx, cs); totals.put(ctx, t);
        }
        void word(String w, long f) { uni.put(w, f); dictOrder.add(w); }
        @Override String baseKey(String w) { return NgramModel.START.equals(w) ? w : PersonalWords.key(w); }
        @Override String personalKey(String w) { return baseKey(w); }
        @Override boolean rejected(String k) { return rejected.contains(k); }
        @Override String[] baseNext(String c) { String[] w = next.get(c); return w == null ? new String[0] : w; }
        @Override int baseCount(String c, String w) {
            String[] ws = next.get(c);
            if (ws != null) for (int i = 0; i < ws.length; i++) if (ws[i].equals(w)) return counts.get(c)[i];
            return 0;
        }
        @Override int baseTotal(String c) { Integer t = totals.get(c); return t == null ? 0 : t; }
        @Override long uniFreq(String k) { Long f = uni.get(k); return f == null ? 0 : f; }
        @Override long uniTotal() { long t = 0; for (long f : uni.values()) t += f; return t; }
        @Override String[] dictPrefix(String prefix, int n) {
            List<String> out = new ArrayList<>();
            for (String w : dictOrder) if (w.startsWith(prefix) && w.length() > prefix.length() && out.size() < n) out.add(w);
            return out.toArray(new String[0]);
        }
    }

    static LanguagePack load(final File assets, String id) {
        return LanguagePack.load(Lang.byId(id), new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
    }

    static Predictor fresh(LanguagePack pk) {
        Predictor p = new Predictor();
        p.contextRank = true;              // ilovada hozircha o'chiq — bu yerda ranker'ning o'zi tekshiriladi
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        return p;
    }

    static List<String> pred(Predictor p, String text) { return Arrays.asList(p.predict(Predictor.context(text), 3)); }

    static boolean anyOf(List<String> got, String... ws) {
        for (String g : got) for (String w : ws) if (g.equalsIgnoreCase(w)) return true;
        return false;
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        double A = ContextRanker.ALPHA;

        // ---- 1. backoff
        expect(near(ContextRanker.backoff(3, 10, 5, 20, 7, 100), 0.3), "tri bor → tri/T3");
        expect(near(ContextRanker.backoff(0, 10, 5, 20, 7, 100), A * 5 / 20), "tri yo'q → α·bi/T2");
        expect(near(ContextRanker.backoff(0, 0, 0, 20, 7, 100), A * A * 7 / 100), "ikkalasi yo'q → α²·uni/U");
        expect(ContextRanker.backoff(0, 0, 0, 0, 0, 100) == 0 && ContextRanker.backoff(0, 0, 0, 0, 5, 0) == 0, "hech narsa yo'q → 0");
        expect(near(A, 0.4), "α = 0.4 (Brants 2007)");

        // ---- 2. soxta manba: top-8 dan tashqaridagi bigram davomi sof chastotali so'zdan oldin
        Fake f = new Fake();
        f.ctx("maktabga", 260, "piyoda", 17, "avtobusda", 11, "velosipedda", 10, "borişni", 9, "bordi", 7, "boriş", 6,
                "keçikasiz", 6, "borişi", 6, "keçikadi", 6, "qanday", 5, "keldi", 5);           // keldi — 11-o'rinda
        f.word("va", 10000000);           // lug'atning qolgan massasi (haqiqiy U katta)
        f.word("kerak", 50000); f.word("keyin", 40000); f.word("kelib", 30000); f.word("keldi", 20000); f.word("keçikasiz", 30);
        ContextRanker r = new ContextRanker();
        List<String> got = r.rank(null, "maktabga", "kel", 3, f, null);
        expect(!got.isEmpty() && got.get(0).equals("keldi"), "bigram davomi (11-o'rin) birinchi: " + got);
        got = r.rank(null, "maktabga", "ke", 3, f, null);
        expect(got.indexOf("keldi") >= 0 && got.indexOf("keldi") < got.indexOf("kerak") || !got.contains("kerak"),
                "ke → keldi kerak'dan oldin: " + got);
        // trigram bor bo'lsa — u ustun
        f.ctx("bolalar maktabga", 10, "ketişdi", 6);
        f.word("ketişdi", 10);
        got = r.rank("bolalar", "maktabga", "ke", 3, f, null);
        expect(!got.isEmpty() && got.get(0).equals("ketişdi"), "trigram davomi birinchi: " + got);
        // exclude va prefiks
        got = r.rank("bolalar", "maktabga", "ke", 5, f, new HashSet<>(Collections.singletonList("ketişdi")));
        expect(!got.contains("ketişdi"), "exclude: " + got);
        for (String w : got) expect(w.startsWith("ke") && w.length() > 2, "prefiks bilan: " + w);

        // ---- 3. NgramModel: =N
        String fileNew = "men\t=100 bu:30 uni:20\nsen\tham:3 nima:2\nbuzuq\t=x a:1\n";
        NgramModel m = NgramModel.load(new ByteArrayInputStream(fileNew.getBytes("UTF-8")));
        expect(m.total("men") == 100 && m.count("men", "bu") == 30 && m.count("men", "uni") == 20, "=N li qator: total = N");
        expect(Arrays.equals(m.next("men"), new String[]{"bu", "uni"}), "=N davom sifatida o'qilmaydi: " + Arrays.toString(m.next("men")));
        expect(m.total("sen") == 5, "=N siz (eski) qator: total = yig'indi " + m.total("sen"));
        expect(m.total("buzuq") == 1 && m.next("buzuq").length == 1, "buzilgan =x — yig'indi");
        expect(m.total("yo'q") == 0 && m.count("yo'q", "a") == 0 && m.count("men", "a") == 0, "yo'q kontekst/so'z — 0");
        m = NgramModel.load(new ByteArrayInputStream("men\t=3 bu:5\n".getBytes("UTF-8")));
        expect(m.total("men") == 5, "N < yig'indi — yig'indi (maxraj davomdan kichik bo'lmaydi)");
        for (Lang l : Lang.ALL) {
            NgramModel nm = NgramModel.load(new FileInputStream(new File(assets, l.ngrams)));
            int checked = 0, bad = 0, withTotal = 0, dense = 0;
            for (String ctx : new String[]{NgramModel.START}) {
                String[] ws = nm.next(ctx);
                long sum = 0;
                for (String w : ws) sum += nm.count(ctx, w);
                checked++;
                if (nm.total(ctx) < sum || ws.length == 0) bad++;
                if (nm.total(ctx) > sum) withTotal++;
                if (ws.length > 8) dense++;
            }
            expect(nm.size() > 10000 && bad == 0, l.id + ": n-gram yuklandi, jami ≥ davomlar: " + nm.size());
            expect(withTotal == checked && dense == checked, l.id + ": <s> — =N va 16 tagacha davom (yangi format)");
        }

        // ---- 0. ilovada o'chiq: standart Predictor — 1.4.0 tartibi (yangi n-gram fayli bilan ham)
        expect(!new Predictor().contextRank, "contextRank standart — false");

        // ---- 4. yaqinlik: bir xil son, yaqinda yozilgani birinchi; inkognito — farq yo'q
        LanguagePack uz = load(assets, "uz");
        Predictor p = fresh(uz);
        for (int i = 0; i < 3; i++) p.words.learn("Zarnigorxon", false);
        for (int i = 0; i < 3; i++) p.words.learn("Zarinaxon", false);
        expect(p.words.count("zarnigorxon") == p.words.count("zarinaxon"), "bir xil son");
        List<String> z = pred(p, "Zar");
        expect(z.indexOf("Zarinaxon") >= 0 && (z.indexOf("Zarnigorxon") < 0 || z.indexOf("Zarinaxon") < z.indexOf("Zarnigorxon")),
                "yaqinda yozilgani (Zarinaxon) oldin: " + z);
        // ROADMAP misoli: Dilshod oy oldin 10 marta, Dilnoza bugun 3 marta → Dil → Dilnoza birinchi
        Predictor q = fresh(uz);
        for (int i = 0; i < 10; i++) q.words.learn("Dilshodbek", false);
        for (int i = 0; i < 20000; i++) q.words.learn("soz" + (char) ('a' + i % 26) + (char) ('a' + (i / 26) % 26), false);
        for (int i = 0; i < 3; i++) q.words.learn("Dilnozaxon", false);
        List<String> d = pred(q, "Dil");
        expect(!d.isEmpty() && d.get(0).equals("Dilnozaxon"), "Dil → Dilnozaxon birinchi (yaqinda): " + d);
        expect(d.contains("Dilshodbek"), "Dilshodbek ham takliflarda: " + d);
        q.usePersonal = false;
        d = pred(q, "Dil");
        expect(!d.contains("Dilnozaxon") && !d.contains("Dilshodbek"), "usePersonal=false — shaxsiy va yaqinlik ballari yo'q: " + d);
        Predictor e1 = fresh(uz); e1.usePersonal = false;
        expect(pred(e1, "Dil").equals(d), "inkognito natija = shaxsiy ma'lumotsiz natija");

        // ---- 5. shaxsiy ibora count ≥ 2 umumiydan ustun; count = 1 — ta'sirsiz
        Predictor s = fresh(uz);
        List<String> before = pred(s, "Rahmat ");
        s.phrases.learn(null, "rahmat", "azizim");
        expect(pred(s, "Rahmat ").equals(before), "1 marta yozilgan ibora — ta'sirsiz: " + pred(s, "Rahmat "));
        s.phrases.learn(null, "rahmat", "azizim");
        expect("azizim".equals(pred(s, "Rahmat ").get(0)), "2 marta — birinchi: " + pred(s, "Rahmat "));
        expect("azizim".equals(pred(s, "Rahmat az").get(0)), "prefiks bilan ham birinchi: " + pred(s, "Rahmat az"));

        // ---- 6. tartib: fixMixed → (en qisqartma) → tuzatish → ContextRanker; takrorsiz
        Predictor u = fresh(uz);
        List<String> mx = pred(u, "Salоm");                                   // о — kirill
        expect(!mx.isEmpty() && mx.get(0).equals("Salom"), "fixMixed birinchi: " + mx);
        List<String> kt = pred(u, "kitbo");
        expect(!kt.isEmpty() && kt.get(0).equals("kitob"), "tuzatish birinchi: " + kt);
        expect(new HashSet<>(kt).size() == kt.size() && new HashSet<>(mx).size() == mx.size(), "takrorlanish yo'q");
        LanguagePack en = load(assets, "en");
        Predictor pe = fresh(en);
        List<String> im = pred(pe, "im");
        expect(!im.isEmpty() && im.get(0).equals("I'm") && new HashSet<>(im).size() == im.size(), "en: im → I'm birinchi: " + im);

        // ---- 7. gap boshi ro'yxati (D-029)
        expect(pred(u, "Rahmat, ").size() == 3, "Rahmat, → 3 ta: " + pred(u, "Rahmat, "));
        expect(pred(u, "Bugun qwzxv ").size() == 3, "noma'lum so'zdan keyin 3 ta: " + pred(u, "Bugun qwzxv "));

        // ---- 8. qo'pol va yashirilgan so'z chiqmaydi
        f.rejected.add("keldi");
        expect(!r.rank(null, "maktabga", "ke", 5, f, null).contains("keldi"), "soxta blocklist: rad etilgan so'z yo'q");
        f.rejected.clear();
        Predictor h = fresh(uz);
        for (int i = 0; i < 3; i++) h.phrases.learn(null, "rahmat", "azizim");
        h.words.hide("azizim");
        expect(!pred(h, "Rahmat ").contains("azizim") && !pred(h, "Rahmat az").contains("azizim"), "yashirilgan so'z chiqmaydi");
        for (int i = 0; i < 3; i++) h.phrases.learn(null, "sen", "jalab");
        for (int i = 0; i < 3; i++) h.words.learn("jalab", false);
        expect(!pred(h, "Sen ").contains("jalab") && !pred(h, "Sen jal").contains("jalab"), "qo'pol so'z chiqmaydi");

        // ---- 9. haqiqiy paketlar: top-8 dan tashqaridagi davom (9–16-o'rin) kontekst bilan chiqadi
        LanguagePack ru = load(assets, "ru");
        Predictor pr = fresh(ru);
        expect(anyOf(pred(pr, "Купи мо"), "молока"), "ru: Купи мо → молока (10-o'rin): " + pred(pr, "Купи мо"));
        expect(anyOf(pred(pe, "Can you sp"), "speak"), "en: Can you sp → speak (16-o'rin): " + pred(pe, "Can you sp"));
        expect(anyOf(pred(u, "Bolalar maktabga kel"), "kelmadi"), "uz: Bolalar maktabga kel → kelmadi: " + pred(u, "Bolalar maktabga kel"));
        // ROADMAP misollari — davom ma'lumotda (top-16) bo'lsagina tekshiriladi, aks holda halol xabar
        String[][] roadmap = {{"ru", "Купи по", "купи", "пожалуйста"}, {"en", "Can you ca", "can you", "call"},
                {"uz", "Bolalar maktabga ke", "maktabga", "keldi"}, {"uz", "Bolalar maktabga ke", "maktabga", "ketdi"}};
        for (String[] t : roadmap) {
            LanguagePack pk = t[0].equals("ru") ? ru : t[0].equals("en") ? en : uz;
            Predictor pp = t[0].equals("ru") ? pr : t[0].equals("en") ? pe : u;
            if (pk.ngrams.count(t[2], t[3]) > 0) expect(anyOf(pred(pp, t[1]), t[3]), t[1] + " → " + t[3] + ": " + pred(pp, t[1]));
            else System.out.println("ma'lumotda yo'q (tekshirilmadi): " + t[1] + " → " + t[3] + "; bor: " + pred(pp, t[1]));
        }

        // ---- 10. ko'rinish va bosh harf
        List<String> cap = Arrays.asList(u.predict(Predictor.context(""), 3, true));
        expect(!cap.isEmpty() && Character.isUpperCase(cap.get(0).charAt(0)), "Shift — bosh harf: " + cap);
        expect(pred(u, "Toşk").contains("Toşkent"), "atoqli ot lug'atdagi ko'rinishda: " + pred(u, "Toşk"));
        expect(anyOf(pred(u, "KIT"), "KITOB") && pred(u, "KIT").get(0).equals(pred(u, "KIT").get(0).toUpperCase()), "KATTA harf saqlanadi: " + pred(u, "KIT"));

        // ---- 11. deterministik; teng ballda — qisqasi, keyin alifbo
        expect(pred(u, "Men hozir u").equals(pred(u, "Men hozir u")), "bir xil kirish — bir xil natija");
        Fake t = new Fake();
        t.word("abd", 1); t.word("abc", 1); t.word("abcd", 1);
        expect(r.rank(null, null, "ab", 3, t, null).equals(Arrays.asList("abc", "abd", "abcd")), "teng ball tartibi: " + r.rank(null, null, "ab", 3, t, null));

        // ---- 12. tezlik: o'rtacha < 0.5 ms, maksimum (har kirishning o'rtachasi) < 3 ms
        LanguagePack uzc = load(assets, "uzc");
        Object[][] sets = {{uz, new String[]{"Men bugun b", "Assalomu ", "Bolalar maktabga ke", "katta rahm", "ş", "Dil", "Rahmat, "}},
                {uzc, new String[]{"Мен бугун б", "Ассалому ", "Болалар мактабга ке", "катта раҳм", "ш", "Раҳмат, "}},
                {ru, new String[]{"Купи по", "Спасибо за ", "Я сегодня не мо", "п", "Привет, "}},
                {en, new String[]{"Can you ca", "Thank ", "I will be the", "t", "Hi, "}}};
        for (Object[] set : sets) {
            LanguagePack pk = (LanguagePack) set[0];
            Predictor sp = fresh(pk);
            String[] samples = (String[]) set[1];
            for (int i = 0; i < 300; i++) for (String x : samples) sp.predict(Predictor.context(x), 3);
            double sum = 0, max = 0;
            for (String x : samples) {
                long t0 = System.nanoTime();
                for (int i = 0; i < 200; i++) sp.predict(Predictor.context(x), 3);
                double ms = (System.nanoTime() - t0) / 1e6 / 200;
                sum += ms; max = Math.max(max, ms);
            }
            double avg = sum / samples.length;
            System.out.printf("%s: bashorat o'rtacha %.3f ms, eng sekin kirish %.3f ms%n", pk.lang.id, avg, max);
            expect(avg < 0.5 && max < 3, pk.lang.id + ": tezlik " + avg + " / " + max);
        }

        for (String x : new String[]{"Bolalar maktabga ke", "Rahmat ", "Men hozir u"}) System.out.println("[" + x + "] → " + pred(u, x));
        System.out.println("[Купи по] → " + pred(pr, "Купи по") + "  [Can you ca] → " + pred(pe, "Can you ca"));
        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }
}
