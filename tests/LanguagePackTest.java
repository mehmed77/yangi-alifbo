package uz.yangialifbo.keyboard;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/** Til paketi (LanguagePack, Lang) testlari: o'zbekcha xatti-harakat o'zgarmagan, tillar ajratilgan, yuklash tezligi va xotira. */
public class LanguagePackTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static InputStream text(String s) throws IOException { return new ByteArrayInputStream(s.getBytes("UTF-8")); }

    /** Suggester.comparePrefix bilan bir xil: harfma-harf norm(), qisqasi (prefiks) oldin. */
    static int cmpNorm(String a, String b) {
        int n = Math.min(a.length(), b.length());
        for (int i = 0; i < n; i++) {
            char x = Suggester.norm(a.charAt(i)), y = Suggester.norm(b.charAt(i));
            if (x != y) return x < y ? -1 : 1;
        }
        return a.length() - b.length();
    }

    /** 1.0.x dagi tartib: Character.toLowerCase. */
    static int cmpLower(String a, String b) {
        int n = Math.min(a.length(), b.length());
        for (int i = 0; i < n; i++) {
            char x = Character.toLowerCase(a.charAt(i)), y = Character.toLowerCase(b.charAt(i));
            if (x != y) return x < y ? -1 : 1;
        }
        return a.length() - b.length();
    }

    /** Tuzatgich faqat o'z alifbosidagi kalitlarni sinaydi va kutilgan so'zni topadi. */
    static void checkAlphabet(Corrector c, Lang lang, String typo, final String want) {
        final java.util.List<String> seen = new java.util.ArrayList<>();
        java.util.List<String> got = c.candidates(typo, 3, new Corrector.Scorer() {
            @Override public double score(String k) { seen.add(k); return k.equals(want) ? 1 : -1; }
        });
        int bad = 0;
        String example = null;
        for (String k : seen)
            for (int i = 0; i < k.length(); i++)
                if (lang.alphabet.indexOf(k.charAt(i)) < 0) { bad++; if (example == null) example = k; break; }
        expect(!seen.isEmpty() && bad == 0, lang + ": nomzodlar faqat o'z alifbosidan (" + seen.size() + " ta, begona: " + bad
                + (example == null ? "" : ", masalan " + example) + ")");
        expect(got.size() == 1 && want.equals(got.get(0)), lang + ": " + typo + " → " + want + ", natija " + got);
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        LanguagePack.Opener disk = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };

        // --- yagona ko'rinish: o'zbek lotinda eski alifbo → yangi; boshqa tillarda o'zgarmaydi
        expect("öğil".equals(Lang.UZ.canonical("O'g'il")), "uz: O'g'il → öğil");
        expect("şahar".equals(Lang.UZ.canonical("SHAHAR")), "uz: SHAHAR → şahar");
        expect("she".equals(Lang.EN.canonical("She")), "en: She → she (ş emas)");
        expect("don't".equals(Lang.EN.canonical("Don’t")), "en: apostrof turi → '");
        expect("еще".equals(Lang.RU.canonical("ЕЩЁ")), "ru: ЕЩЁ → еще");
        expect("ёмғир".replace('ё', 'е').equals(Lang.UZ_CYRL.canonical("Ёмғир")), "uzc: ё → е (qidiruvda)");
        expect(Lang.byId("ru") == Lang.RU && Lang.byId("xx") == null, "byId");
        expect(Lang.ALL.length == 4 && Lang.ALL[0] == Lang.UZ && Lang.ALL[1] == Lang.UZ_CYRL, "🌐 tartibi: uz, uzc, ru, en");
        java.util.Set<String> files = new java.util.HashSet<>(), sfx = new java.util.HashSet<>();
        for (Lang l : Lang.ALL) { files.add(l.words); files.add(l.ngrams); files.add(l.blocklist); sfx.add(l.personalSuffix); }
        expect(files.size() == 12 && sfx.size() == 4, "har til fayllari va shaxsiy fayl nomi alohida");
        expect("".equals(Lang.UZ.personalSuffix), "uz shaxsiy fayli 1.0.x dagidek (shaxsiy_sozlar.dat)");

        // --- tuzatgich har til uchun
        Corrector ru = new Corrector(Lang.RU), en = new Corrector(Lang.EN), uzc = new Corrector(Lang.UZ_CYRL);
        expect(ru.canCorrect("превет") && !Corrector.UZ.canCorrect("превет"), "ru alifbosi");
        expect(en.canCorrect("teh") && !en.canCorrect("şahar") && Corrector.UZ.canCorrect("şahar"), "en alifbosi");
        expect(uzc.canCorrect("тошкент") && uzc.canCorrect("ўғил") && !uzc.canCorrect("tosh"), "uzc alifbosi");
        expect(ru.isAdjacent('й', 'ц') && ru.isAdjacent('ф', 'й') && !ru.isAdjacent('й', 'х'), "ru qo'shni harflar");
        expect(en.isAdjacent('q', 'w') && en.isAdjacent('a', 'q') && !en.isAdjacent('q', 'p'), "en qo'shni harflar");
        expect(uzc.isAdjacent('х', 'ҳ') && uzc.isAdjacent('э', 'ғ'), "uzc: ҳ ғ qator oxirida");
        expect(Corrector.adjacent('a', 's') && Corrector.correctable("kitbo"), "statik API (o'zbek lotin) o'zgarmagan");

        // --- qo'pol so'zlar: har til o'z qoidasi bilan
        Blocklist ben = Blocklist.load(text("e " + Blocklist.hash("damn") + "\np " + Blocklist.hash("shi") + "\n"), Lang.EN);
        expect(ben.isBlocked("Damn") && ben.isBlocked("shit"), "en: aynan va o'zak bo'yicha");
        expect(!ben.isBlocked("she") && !ben.isBlocked("damp"), "en: 'she' ş ga aylanmaydi, boshqa so'z bloklanmaydi");
        Blocklist buz = Blocklist.load(text("p " + Blocklist.hash("şit") + "\n"));
        expect(buz.isBlocked("shit") && buz.isBlocked("şit"), "uz: eski lotin ham (1.0.x dagidek)");

        // --- ё/е: lug'atda "ещё", yozganda "еще" ham topiladi, ko'rinishda ё qoladi
        Suggester rd = Suggester.load(text("ежик\t5\nещё\t100\nещё раз\t1\nзима\t3\n"));
        expect(rd.contains("еще") && "ещё".equals(rd.form("еще")), "ru: еще → ещё");
        expect(Arrays.asList(rd.suggest("ещ", 3)).contains("ещё"), "ru: 'ещ' → ещё");
        expect(Arrays.asList(rd.suggest("Ещ", 3)).contains("Ещё"), "ru: bosh harf saqlanadi");
        expect("еще".equals(PersonalWords.key("ЕЩЁ")), "shaxsiy kalit ham ё → е");

        // --- o'zbek paketi: yuklash vaqti, xotira, natijalar 1.0.x usulidagi bilan bir xil
        System.gc(); Thread.sleep(100);
        Runtime rt = Runtime.getRuntime();
        long before = rt.totalMemory() - rt.freeMemory();
        LanguagePack uz = LanguagePack.load(Lang.UZ, disk);
        System.gc(); Thread.sleep(100);
        long mb = (rt.totalMemory() - rt.freeMemory() - before) / (1024 * 1024);
        System.out.printf("uz paketi: %d so'z, %d kontekst, yuklash %d ms, xotira ~%d MB%n",
                uz.dict.size(), uz.ngrams.size(), uz.loadMillis, mb);
        expect(uz.usable() && uz.dict.size() > 100000 && uz.ngrams.size() > 10000 && uz.block != null, "uz paketi to'liq");
        expect(uz.lang == Lang.UZ, "uz paketi tili");
        expect(mb <= 25, "uz paketi xotirasi ≤ 25 MB: " + mb);
        expect(uz.loadMillis < 3000, "uz paketi yuklash vaqti (JVM, sovuq): " + uz.loadMillis + " ms");

        Predictor old = new Predictor();      // 1.0.x usuli: maydonlar qo'lda
        old.dict = uz.dict; old.base = uz.ngrams; old.block = uz.block;
        old.words = PersonalWords.inMemory(); old.phrases = PersonalPhrases.inMemory();
        Predictor np = new Predictor();
        np.use(uz);
        np.words = PersonalWords.inMemory(); np.phrases = PersonalPhrases.inMemory();
        String[] samples = {"", "Men ", "Assalomu ", "kitob", "Toşk", "katta rahm", "o'zbek ti", "kitbo", "ş", "Bugun hav"};
        for (String t : samples) {
            Predictor.Context c = Predictor.context(t);
            expect(Arrays.equals(old.predict(c, 3), np.predict(c, 3)), "uz natija o'zgarmagan: '" + t + "' → "
                    + Arrays.toString(np.predict(c, 3)));
        }

        // --- o'zbek kirill paketi (1.1.0, 3-bosqich)
        System.gc(); Thread.sleep(100);
        long b2 = rt.totalMemory() - rt.freeMemory();
        LanguagePack cyr = LanguagePack.load(Lang.UZ_CYRL, disk);
        System.gc(); Thread.sleep(100);
        long mb2 = (rt.totalMemory() - rt.freeMemory() - b2) / (1024 * 1024);
        System.out.printf("uzc paketi: %d so'z, %d kontekst, yuklash %d ms, xotira ~%d MB%n",
                cyr.dict.size(), cyr.ngrams.size(), cyr.loadMillis, mb2);
        expect(cyr.usable() && cyr.dict.size() > 100000 && cyr.ngrams.size() > 10000 && cyr.block != null, "uzc paketi to'liq");
        expect(mb2 <= 25, "uzc paketi xotirasi ≤ 25 MB: " + mb2);
        expect("Тошкент".equals(cyr.dict.form("тошкент")), "uzc: Тошкент bosh harf bilan");
        expect("ёмғир".equals(cyr.dict.form(PersonalWords.key("емғир"))), "uzc: еmғир → ёмғир (ё ko'rinishda saqlanadi)");
        for (String w : new String[]{"китоб", "ўзбекистон", "қишлоқ", "ҳаво", "яхши", "раҳмат", "салом"})
            expect(cyr.dict.contains(w), "uzc lug'atida: " + w);
        int cbad = 0, crows = 0;
        java.io.BufferedReader cbr = new java.io.BufferedReader(new java.io.InputStreamReader(
                new FileInputStream(new File(assets, Lang.UZ_CYRL.words)), "UTF-8"));
        String cline, cprev = "";
        while ((cline = cbr.readLine()) != null) {
            String key = PersonalWords.key(cline.substring(0, cline.indexOf('\t')));
            if (key.compareTo(cprev) < 0 || !cyr.dict.contains(key)) cbad++;
            cprev = key;
            crows++;
        }
        cbr.close();
        expect(cbad == 0 && crows == cyr.dict.size(), "uzc lug'ati norm tartibida, har so'z topiladi (buzilgan: " + cbad + ")");
        for (String w : new String[]{"щётка", "что", "ты"}) expect(!cyr.dict.contains(w), "uzc: rus so'zi yo'q — " + w);
        // 1.1.1: х/ҳ adashtirilgan shakllar yo'q, chat so'zlari yangilik so'zlaridan yuqori, verguldan keyin takliflar
        expect(!cyr.dict.contains("хам") && cyr.dict.contains("ҳам") && !cyr.dict.contains("кандай"), "uzc: хам/кандай yo'q (ҳам, қандай)");
        expect(cyr.dict.freq("салом") > cyr.dict.freq("салбий"), "uzc: салом > салбий");
        expect(cyr.block.isBlocked("Қанжиқ") && !cyr.block.isBlocked("китоб") && !cyr.block.isBlocked("салом"), "uzc qo'pol so'zlar filtri");

        Predictor pc = new Predictor();
        pc.use(cyr);
        pc.words = PersonalWords.inMemory(); pc.phrases = PersonalPhrases.inMemory();
        expect(Arrays.asList(pc.predict(Predictor.context("Тош"), 3)).contains("Тошкент"), "uzc: Тош → Тошкент: "
                + Arrays.toString(pc.predict(Predictor.context("Тош"), 3)));
        expect(Arrays.asList(pc.predict(Predictor.context("Ассалому "), 3)).contains("алайкум"), "uzc: Ассалому → алайкум: "
                + Arrays.toString(pc.predict(Predictor.context("Ассалому "), 3)));
        expect(pc.predict(Predictor.context(""), 3).length == 3, "uzc: gap boshida bashorat bor");
        expect(pc.predict(Predictor.context("Ассалому алайкум, "), 3).length == 3, "uzc: verguldan keyin bashorat bor");
        expect(Arrays.asList(pc.predict(Predictor.context("тошкнт"), 3)).contains("Тошкент"), "uzc: тошкнт → Тошкент (tuzatish): "
                + Arrays.toString(pc.predict(Predictor.context("тошкнт"), 3)));
        long t1 = System.nanoTime();
        for (int i = 0; i < 200; i++) pc.predict(Predictor.context("Бугун ҳаво жуда я"), 3);
        double cms = (System.nanoTime() - t1) / 200 / 1e6;
        System.out.printf("uzc bashorat: %.2f ms%n", cms);
        expect(cms <= 2, "uzc bitta bashorat ≤ 2 cms: " + cms);
        cyr = null;

        // 1.1.1: o'zbek lotin — verguldan keyin ham panel bo'sh emas
        expect(np.predict(Predictor.context("Assalomu alaykum, "), 3).length == 3, "uz: verguldan keyin bashorat bor: "
                + Arrays.toString(np.predict(Predictor.context("Assalomu alaykum, "), 3)));

        // --- hali ma'lumoti yo'q til: xatosiz, takliflarsiz
        File empty = new File(System.getProperty("java.io.tmpdir"), "lp-bosh-" + System.nanoTime());
        empty.mkdirs();
        final File emptyDir = empty;
        LanguagePack none = LanguagePack.load(Lang.EN, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(emptyDir, name)); }
        });
        expect(!none.usable() && none.dict == null && none.ngrams == null && none.block == null, "fayl yo'q — bo'sh paket");
        Predictor pe = new Predictor();
        pe.use(none);
        expect(pe.predict(Predictor.context("hello wor"), 3).length == 0, "bo'sh paket — takliflar yo'q, xato ham yo'q");

        // --- shaxsiy fayllar har til uchun alohida
        File dir = new File(System.getProperty("java.io.tmpdir"), "lp-shaxsiy-" + System.nanoTime());
        dir.mkdirs();
        PersonalWords pru = PersonalWords.get(dir, SecureFile.PLAIN, "ru");
        PersonalWords puz = PersonalWords.get(dir, SecureFile.PLAIN, "");
        expect(pru != puz && PersonalWords.get(dir, SecureFile.PLAIN, "ru") == pru, "har til — o'z nusxasi");
        pru.learn("привет", false); pru.learn("привет", false);
        pru.save();
        PersonalPhrases phru = PersonalPhrases.get(dir, SecureFile.PLAIN, "ru");
        phru.learn(null, "как", "дела"); phru.learn(null, "как", "дела");
        phru.save();
        Thread.sleep(300);                                  // saqlash fon oqimida
        expect(new File(dir, "shaxsiy_sozlar_ru.dat").exists(), "shaxsiy_sozlar_ru.dat yozildi");
        expect(new File(dir, "shaxsiy_iboralar_ru.dat").exists(), "shaxsiy_iboralar_ru.dat yozildi");
        expect(!new File(dir, "shaxsiy_sozlar.dat").exists(), "o'zbekcha faylga tegilmadi");
        expect(puz.count("привет") == 0 && pru.count("привет") == 2, "o'rganish faqat o'z tilida");
        pru.clear();
        Thread.sleep(300);
        expect(!new File(dir, "shaxsiy_sozlar_ru.dat").exists() && phru.size() == 1, "tozalash — faqat shu til va faqat so'zlar");

        // --- bitta suffix — bitta nusxa; o'zbek fayl nomlari 1.0.x dagidek
        expect(PersonalWords.get(dir, SecureFile.PLAIN) == puz && PersonalWords.get(dir, SecureFile.PLAIN, "") == puz,
                "uz: get(dir, codec) == get(dir, codec, \"\") — bitta nusxa");
        PersonalPhrases phuz = PersonalPhrases.get(dir, SecureFile.PLAIN, "");
        expect(PersonalPhrases.get(dir, SecureFile.PLAIN) == phuz && PersonalPhrases.get(dir, SecureFile.PLAIN, "ru") == phru
                && phuz != phru, "iboralar: har suffix uchun bitta nusxa");
        puz.learn("kitob", false); puz.save();
        phuz.learn(null, "katta", "rahmat"); phuz.save();
        Thread.sleep(300);
        expect(new File(dir, "shaxsiy_sozlar.dat").exists(), "uz shaxsiy fayli nomi: shaxsiy_sozlar.dat");
        expect(new File(dir, "shaxsiy_iboralar.dat").exists(), "uz iboralar fayli nomi: shaxsiy_iboralar.dat");
        expect(!new File(dir, "shaxsiy_sozlar_.dat").exists() && !new File(dir, "shaxsiy_sozlar_uz.dat").exists(),
                "uz uchun suffiksli fayl yaratilmaydi");
        expect(pru.count("kitob") == 0 && puz.count("kitob") == 1, "uz o'rganishi ru fayliga tushmadi");

        // --- tuzatish nomzodlari faqat o'z alifbosidan (scorer ko'rgan barcha kalitlar tekshiriladi)
        checkAlphabet(ru, Lang.RU, "превет", "привет");
        checkAlphabet(uzc, Lang.UZ_CYRL, "тошкнт", "тошкент");
        checkAlphabet(Corrector.UZ, Lang.UZ, "kitbo", "kitob");
        checkAlphabet(en, Lang.EN, "helo", "hello");
        expect(Lang.RU.alphabet.indexOf('ё') < 0 && Lang.UZ_CYRL.alphabet.indexOf('ё') < 0,
                "ё alifboda yo'q (qidiruvda е ga keltiriladi)");
        expect(!ru.canCorrect("ўғил") && !uzc.canCorrect("щука") && !ru.canCorrect("ещё"),
                "boshqa alifbo harfi bo'lsa — tuzatilmaydi (ё ham)");
        // tezlik: ruscha alifbo (32 harf) bilan ham < 2 ms
        final java.util.Set<String> ruDict = new java.util.HashSet<>(Arrays.asList("привет", "привез", "превью"));
        Corrector.Scorer rs = new Corrector.Scorer() {
            @Override public double score(String k) { return ruDict.contains(k) ? 1 : -1; }
        };
        for (int i = 0; i < 200; i++) ru.candidates("превет", 3, rs);
        long t0 = System.nanoTime();
        for (int i = 0; i < 1000; i++) ru.candidates("превет", 3, rs);
        double ms = (System.nanoTime() - t0) / 1e6 / 1000;
        expect(ms < 2, "ru tuzatish < 2 ms: " + ms);

        // --- Predictor.use: til almashganda lang/corrector/dict/base/block hammasi almashadi
        Predictor sw = new Predictor();
        expect(sw.lang == Lang.UZ && sw.corrector == Corrector.UZ, "Predictor standart — o'zbek lotin");
        sw.use(uz);
        expect(sw.lang == Lang.UZ && sw.corrector == uz.corrector && sw.dict == uz.dict && sw.base == uz.ngrams
                && sw.block == uz.block, "use(uz)");
        sw.use(none);
        expect(sw.lang == Lang.EN && sw.corrector == none.corrector && sw.dict == null && sw.base == null && sw.block == null,
                "use(en, bo'sh) — eski uz ma'lumotlari qolmadi");
        expect(sw.corrector.canCorrect("hello") && !sw.corrector.canCorrect("şahar"), "use(en) — tuzatgich inglizcha");
        sw.use(uz);
        sw.words = PersonalWords.inMemory(); sw.phrases = PersonalPhrases.inMemory();
        expect(sw.lang == Lang.UZ && sw.corrector.canCorrect("şahar"), "qayta use(uz)");
        for (String t : samples) {
            Predictor.Context c = Predictor.context(t);
            expect(Arrays.equals(old.predict(c, 3), sw.predict(c, 3)), "uz → en → uz dan keyin natija o'zgarmagan: '" + t + "'");
        }

        // --- butun lug'at: fayl norm() tartibida saralangan (binar qidiruv shartiga) va har so'z key() bilan topiladi
        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(
                new FileInputStream(new File(assets, Lang.UZ.words)), "UTF-8"));
        String line, prev = null, firstUnsorted = null, firstMissing = null;
        int lines = 0, unsorted = 0, missing = 0, oldUnsorted = 0, variants = 0;
        long tl = System.nanoTime();
        while ((line = br.readLine()) != null) {
            int tab = line.indexOf('\t');
            if (tab <= 0) continue;
            String w = line.substring(0, tab);
            lines++;
            for (int i = 0; i < w.length(); i++) {
                char ch = w.charAt(i);
                if ("`‘’ʻʼёЁ".indexOf(ch) >= 0) variants++;
            }
            if (prev != null) {
                if (cmpNorm(prev, w) > 0) { unsorted++; if (firstUnsorted == null) firstUnsorted = prev + " > " + w; }
                if (cmpLower(prev, w) > 0) oldUnsorted++;
            }
            if (!uz.dict.contains(PersonalWords.key(w))) { missing++; if (firstMissing == null) firstMissing = w; }
            prev = w;
        }
        br.close();
        double lms = (System.nanoTime() - tl) / 1e6;
        System.out.printf("lug'at tekshiruvi: %d so'z, %.0f ms%n", lines, lms);
        expect(lines == uz.dict.size(), "lug'at qatorlari soni = dict.size(): " + lines + " / " + uz.dict.size());
        expect(unsorted == 0, "lug'at norm() tartibida: " + unsorted + " ta buzilish, birinchisi: " + firstUnsorted);
        expect(oldUnsorted == 0, "lug'at eski (toLowerCase) tartibida ham — 1.0.x bilan bir xil: " + oldUnsorted);
        expect(variants == 0, "uz lug'atda boshqa apostrof turlari va ё yo'q (norm o'zgarishi ta'sir qilmaydi): " + variants);
        expect(missing == 0, "har so'z contains(key(w)) bilan topiladi: " + missing + " ta topilmadi, masalan: " + firstMissing);

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }
}
