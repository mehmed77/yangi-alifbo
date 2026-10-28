package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.util.Arrays;
import java.util.List;

/** Kontekstli bashorat, shaxsiy iboralar va shifrlangan saqlash testlari. */
public class PredictorTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    public static void main(String[] a) throws Exception {
        Predictor p = new Predictor();
        p.dict = Suggester.load(new FileInputStream(a[0]));
        p.base = NgramModel.load(new FileInputStream(a[1]));
        p.block = Blocklist.load(new FileInputStream(a[2]));
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        System.out.println("n-gram kontekstlar: " + p.base.size());

        // --- kontekstni ajratish
        Predictor.Context c = Predictor.context("");
        expect(c.sentenceStart() && c.prefix.isEmpty(), "bo'sh maydon — gap boshi");
        c = Predictor.context("Salom. Men ");
        expect("Men".equals(c.prev1) && NgramModel.START.equals(c.prev2) && c.prefix.isEmpty(), "gap ichida: " + c.prev1 + "/" + c.prev2);
        c = Predictor.context("Bugun men kit");
        expect("kit".equals(c.prefix) && "men".equals(c.prev1) && "Bugun".equals(c.prev2), "prefiks va kontekst");
        c = Predictor.context("olma, ");
        expect(c.prev1 == null, "verguldan keyin kontekst yo'q");
        c = Predictor.context("«Assalomu ");
        expect("Assalomu".equals(c.prev1) && NgramModel.START.equals(c.prev2), "qo'shtirnoq o'tkazib yuboriladi");

        // --- umumiy model
        List<String> r = Arrays.asList(p.predict(Predictor.context("Assalomu "), 3));
        expect(r.contains("alaykum"), "assalomu -> alaykum: " + r);
        r = Arrays.asList(p.predict(Predictor.context("Tuğilgan "), 3));
        expect(r.contains("kuningiz"), "tuğilgan -> kuningiz: " + r);
        r = Arrays.asList(p.predict(Predictor.context(""), 3, true));
        expect(!r.isEmpty() && Character.isUpperCase(r.get(0).charAt(0)), "Shift yoqilgan — bosh harf: " + r);
        r = Arrays.asList(p.predict(Predictor.context(""), 3, false));
        expect(!r.isEmpty() && Character.isLowerCase(r.get(0).charAt(0)), "Shift o'chiq (qidiruv maydoni) — kichik harf: " + r);
        StringBuilder longText = new StringBuilder();
        while (longText.length() < Predictor.WINDOW) longText.append("abcdefghij ");
        c = Predictor.context(longText.substring(longText.length() - Predictor.WINDOW));
        expect(c.prev1 != null && !NgramModel.START.equals(c.prev2), "kesilgan matn gap boshi emas: " + c.prev2);
        r = Arrays.asList(p.predict(Predictor.context("Men hozir uy"), 3));
        expect(r.contains("uydaman"), "kontekst + prefiks: " + r);

        // --- shaxsiy iboralar birinchi
        for (int i = 0; i < 3; i++) {
            p.phrases.learn(null, "<s>", "hurmatli");
            p.phrases.learn("<s>", "hurmatli", "talabalar");
            p.phrases.learn("hurmatli", "talabalar", "diqqatiga");
        }
        r = Arrays.asList(p.predict(Predictor.context(""), 3, true));
        expect("Hurmatli".equals(r.get(0)), "shaxsiy gap boshi birinchi: " + r);
        r = Arrays.asList(p.predict(Predictor.context("Hurmatli "), 3));
        expect("talabalar".equals(r.get(0)), "shaxsiy bigram birinchi: " + r);
        r = Arrays.asList(p.predict(Predictor.context("Hurmatli talabalar "), 3));
        expect("diqqatiga".equals(r.get(0)), "shaxsiy trigram birinchi: " + r);
        r = Arrays.asList(p.predict(Predictor.context("Hurmatli talabalar diq"), 3));
        expect("diqqatiga".equals(r.get(0)), "prefiks bilan ham: " + r);
        // bir marta yozilgan ibora taklif qilinmaydi
        p.phrases.learn("<s>", "bugun", "zerikarli");
        r = Arrays.asList(p.predict(Predictor.context("Bugun "), 3));
        expect(!r.contains("zerikarli"), "bir martalik ibora: " + r);
        // shaxsiy o'chirilsa — faqat umumiy model
        p.usePersonal = false;
        r = Arrays.asList(p.predict(Predictor.context("Hurmatli "), 3));
        expect(!r.contains("talabalar"), "usePersonal=false — shaxsiy iboralar ishlatilmaydi: " + r);
        p.usePersonal = true;
        // yashirilgan so'z va qo'pol so'z chiqmaydi
        p.words.hide("diqqatiga");
        p.phrases.forget("diqqatiga");
        r = Arrays.asList(p.predict(Predictor.context("Hurmatli talabalar "), 3));
        expect(!r.contains("diqqatiga"), "yashirilgan so'z: " + r);
        for (int i = 0; i < 3; i++) p.phrases.learn("<s>", "sen", "jalab");
        r = Arrays.asList(p.predict(Predictor.context("Sen "), 5));
        expect(!r.contains("jalab"), "qo'pol so'z bashorat qilinmaydi: " + r);
        // takrorlanmaydi
        r = Arrays.asList(p.predict(Predictor.context("Men "), 3));
        expect(r.size() == new java.util.HashSet<>(r).size(), "takrorlanish yo'q: " + r);

        // --- 2.0 F3: verguldan keyin — verguldan oldingi so'zning bigram davomlari, keyin gap boshi ro'yxati
        c = Predictor.context("Assalomu alaykum, ");
        expect(c.prev1 == null && "alaykum".equals(c.commaPrev), "vergul: commaPrev = alaykum, prev1 = null: " + c.commaPrev);
        expect("Toşkent".equals(Predictor.context("«Toşkent», ").commaPrev), "qo'shtirnoqli so'z: " + Predictor.context("«Toşkent», ").commaPrev);
        expect("alaykum".equals(Predictor.context("Assalomu alaykum,qa").commaPrev), "vergul + prefiks");
        expect(Predictor.context("1, 2, ").commaPrev == null && Predictor.context("5ta, ").commaPrev == null, "raqam (sanoq) — commaPrev yo'q");
        expect(Predictor.context("olma; ").commaPrev == null && Predictor.context("olma. ").commaPrev == null, "faqat vergul");
        expect(Predictor.context("Men bordim, lekin ").commaPrev == null && "lekin".equals(Predictor.context("Men bordim, lekin ").prev1),
                "verguldan keyingi so'zdan keyin — oddiy kontekst");
        StringBuilder cut = new StringBuilder();
        while (cut.length() < Predictor.WINDOW - 2) cut.append('a');
        expect(Predictor.context(cut + ", ").commaPrev == null, "oyna chetida kesilgan so'z — commaPrev yo'q");
        String[] next = p.base.next("alaykum");
        r = Arrays.asList(p.predict(Predictor.context("Assalomu alaykum, "), 3));
        expect(next.length > 0 && r.get(0).equals(next[0]), "Assalomu alaykum, → bigram davomi birinchi: " + r + " / " + Arrays.toString(next));
        p.afterComma = false;
        List<String> old = Arrays.asList(p.predict(Predictor.context("Assalomu alaykum, "), 3));
        List<String> start = Arrays.asList(p.predict(Predictor.context("Men bordim, "), 3));
        List<String> plain = Arrays.asList(p.predict(Predictor.context("Men bugun "), 3));
        List<String> afterHint = Arrays.asList(p.predict(Predictor.context("Men bordim, lekin "), 3));
        List<String> typing = Arrays.asList(p.predict(Predictor.context("Men bordim lekin"), 3));
        List<String> nums = Arrays.asList(p.predict(Predictor.context("1, 2, "), 3));
        p.afterComma = true;
        expect(!old.equals(r), "afterComma = false — gap boshi ro'yxati (avvalgidek): " + old);
        expect(plain.equals(Arrays.asList(p.predict(Predictor.context("Men bugun "), 3))), "vergulsiz gap — o'zgarmaydi");
        expect(afterHint.equals(Arrays.asList(p.predict(Predictor.context("Men bordim, lekin "), 3))), "PunctHints \", lekin\" dan keyin — o'zgarmaydi");
        expect(typing.equals(Arrays.asList(p.predict(Predictor.context("Men bordim lekin"), 3))), "vergul maslahati chiqadigan joy — o'zgarmaydi");
        expect(nums.equals(Arrays.asList(p.predict(Predictor.context("1, 2, "), 3))), "sanoq (1, 2, ) — gap boshi ro'yxati");
        // konteksti yo'q so'zdan keyin — gap boshi ro'yxati (avvalgidek)
        r = Arrays.asList(p.predict(Predictor.context("Qwxzyq, "), 3));
        expect(r.equals(Arrays.asList(p.predict(Predictor.context(", "), 3))), "bigrami yo'q so'z — gap boshi: " + r);
        // prefiks bilan: bigram davomlari prefiksga mos
        r = Arrays.asList(p.predict(Predictor.context("Assalomu alaykum, qa"), 3));
        expect(!r.isEmpty() && r.get(0).toLowerCase().startsWith("qa"), "vergul + prefiks: " + r);
        // shaxsiy bigram (≥ 2 marta) — umumiydan oldin; bir marta — yo'q
        for (int i = 0; i < 2; i++) p.phrases.learn(null, "salom", "döstim");
        r = Arrays.asList(p.predict(Predictor.context("Salom, "), 3));
        expect("döstim".equals(r.get(0)), "shaxsiy bigram verguldan keyin birinchi: " + r);
        p.phrases.learn(null, "rahmat", "zerikarli");
        r = Arrays.asList(p.predict(Predictor.context("Rahmat, "), 3));
        expect(!r.contains("zerikarli"), "bir martalik shaxsiy ibora — yo'q: " + r);
        p.usePersonal = false;
        r = Arrays.asList(p.predict(Predictor.context("Salom, "), 3));
        expect(!r.contains("döstim"), "usePersonal = false — shaxsiy bigram yo'q: " + r);
        p.usePersonal = true;
        if (a.length > 3) commaLangs(new File(a[3]));

        // --- saqlash: shifrlash kodeki bilan (sinov uchun oddiy XOR)
        SecureFile.Codec xor = new SecureFile.Codec() {
            public byte[] encode(byte[] b) { byte[] o = new byte[b.length + 1]; o[0] = 'X'; for (int i = 0; i < b.length; i++) o[i + 1] = (byte) (b[i] ^ 0x5A); return o; }
            public byte[] decode(byte[] b) { if (b.length == 0 || b[0] != 'X') return b; byte[] o = new byte[b.length - 1]; for (int i = 1; i < b.length; i++) o[i - 1] = (byte) (b[i] ^ 0x5A); return o; }
        };
        File f = File.createTempFile("ibora", ".dat");
        PersonalPhrases pp = PersonalPhrases.inMemory();
        pp.setFile(f); pp.setCodec(xor);
        for (int i = 0; i < 2; i++) pp.learn("<s>", "katta", "rahmat");
        pp.save();
        SecureFile.flush();
        String raw = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8");
        expect(!raw.contains("rahmat"), "faylda ochiq matn yo'q");
        pp.reload();
        expect(pp.next("katta").contains("rahmat") && pp.next("<s> katta").contains("rahmat"), "qayta yuklandi");
        pp.setCodec(new SecureFile.Codec() {
            public byte[] encode(byte[] b) { return b; }
            public byte[] decode(byte[] b) throws Exception { throw new Exception("kalit yo'q"); }
        });
        pp.reload();
        expect(pp.size() == 0, "kalit yo'qolsa — bo'sh boshlaydi (ishdan chiqmaydi)");
        // kalit ishlamaganda fayl ustidan yozilmaydi (ma'lumot yo'qolmaydi)
        pp.learn("<s>", "katta", "rahmat"); pp.save(); SecureFile.flush();
        expect(f.length() > 0, "o'qilmagan fayl saqlanib qoldi");
        pp.setCodec(xor); pp.reload();
        expect(pp.next("katta").contains("rahmat"), "kalit qaytgach ma'lumot joyida");
        pp.clear(); pp.reload();
        expect(pp.size() == 0 && !f.exists(), "tozalash faylni o'chiradi");
        int g = pp.generation(); pp.clear();
        expect(pp.generation() == g + 1, "tozalash avlodni oshiradi");
        f.delete();

        // --- hajm chegarasi
        PersonalPhrases big = PersonalPhrases.inMemory();
        for (int i = 0; i < PersonalPhrases.MAX_ENTRIES + 500; i++) big.learn(null, "s" + i, "w" + i);
        expect(big.size() <= PersonalPhrases.MAX_ENTRIES, "hajm chegarasi: " + big.size());

        // --- tezlik
        long t = System.nanoTime();
        for (int i = 0; i < 300; i++) p.predict(Predictor.context("Men bugun b"), 3);
        double ms = (System.nanoTime() - t) / 1e6 / 300;
        System.out.printf("bitta bashorat: %.2f ms%n", ms);
        expect(ms < 10, "bashorat sekin");

        for (String s : new String[]{"", "Assalomu ", "Men ", "Rahmat, ", "Hurmatli ", "Bugun dars "})
            System.out.println("[" + s + "] -> " + Arrays.toString(p.predict(Predictor.context(s), 3, s.isEmpty())));
        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }

    /** 2.0 F3: uzc — vergul orqali bigram; ru/en — o'zgarmaydi (n-gramida har bo'lak boshi "<s>", gap boshi ro'yxati kuchliroq). */
    static void commaLangs(final File assets) throws Exception {
        String[][] cases = {{"uzc", "Ассалому алайкум, ", "алайкум"}, {"ru", "Привет, ", "привет"}, {"en", "Hello, ", "hello"}};
        for (String[] t : cases) {
            Lang l = Lang.byId(t[0]);
            LanguagePack pack = LanguagePack.load(l, new LanguagePack.Opener() {
                @Override public java.io.InputStream open(String name) throws java.io.IOException { return new FileInputStream(new File(assets, name)); }
            });
            Predictor q = new Predictor();
            q.use(pack);
            q.words = PersonalWords.inMemory();
            q.phrases = PersonalPhrases.inMemory();
            List<String> on = Arrays.asList(q.predict(Predictor.context(t[1]), 3));
            q.afterComma = false;
            List<String> off = Arrays.asList(q.predict(Predictor.context(t[1]), 3));
            q.afterComma = true;
            String[] next = pack.ngrams.next(t[2]);
            if (l == Lang.UZ_CYRL) expect(next.length > 0 && on.get(0).equals(next[0]), t[0] + ": bigram davomi birinchi: " + on + " / " + Arrays.toString(next));
            else expect(on.equals(off), t[0] + ": verguldan keyin o'zgarmaydi: " + on + " / " + off);
            System.out.println("[" + t[1] + "] " + t[0] + " -> " + on + " (oldin " + off + ")");
        }
    }
}
