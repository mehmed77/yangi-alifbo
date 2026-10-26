package uz.yangialifbo.keyboard;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * Tizim imlo tekshiruvi qoidalari (SpellLogic) — konservativ belgilash, eski alifbo, qisqartma, URL, Blocklist, tezlik.
 *   java ... SpellLogicTest <assets>
 */
public class SpellLogicTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static LanguagePack light(final File assets, Lang lang) {
        return LanguagePack.loadLight(lang, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
    }

    static void ok(LanguagePack p, String w) {
        SpellLogic.Result r = SpellLogic.check(w, p, null);
        expect(!r.typo, p.lang.id + ": '" + w + "' — to'g'ri (belgilanmaydi), lekin: " + Arrays.toString(r.suggestions));
    }

    static void typo(LanguagePack p, String w, String want) {
        SpellLogic.Result r = SpellLogic.check(w, p, null);
        expect(r.typo && r.suggestions.length > 0 && r.suggestions.length <= SpellLogic.MAX_SUGGESTIONS,
                p.lang.id + ": '" + w + "' — xato deb belgilanadi: " + Arrays.toString(r.suggestions));
        if (want != null) expect(Arrays.asList(r.suggestions).contains(want), p.lang.id + ": '" + w + "' → " + want + " taklifda: " + Arrays.toString(r.suggestions));
    }

    /** Blocklist formati: e <SHA-1("ya1:"+so'z) ning birinchi 16 hex belgisi> */
    static String hashLine(String w) throws Exception {
        byte[] h = MessageDigest.getInstance("SHA-1").digest(("ya1:" + w).getBytes("UTF-8"));
        StringBuilder sb = new StringBuilder("e ");
        for (int i = 0; i < 8; i++) sb.append(String.format("%02x", h[i]));
        return sb.toString();
    }

    /** tokens natijasi: [so'z][so'z]… ko'rinishida (offset/uzunlik matnga mosligini ham tekshiradi). */
    static String toks(String s) {
        StringBuilder b = new StringBuilder();
        int prev = -1;
        for (int[] x : SpellLogic.tokens(s)) {
            if (x[0] <= prev || x[1] <= 0 || x[0] + x[1] > s.length()) return "CHEGARA XATO " + x[0] + "+" + x[1];
            prev = x[0];
            b.append('[').append(s, x[0], x[0] + x[1]).append(']');
        }
        return b.toString();
    }

    /** Gapni xizmat kabi tekshiradi (tokens + hyphenated + sentenceStart): belgilangan so'zlar ro'yxati. */
    static String flagged(String s, LanguagePack p) {
        StringBuilder b = new StringBuilder();
        for (int[] x : SpellLogic.tokens(s)) {
            String w = s.substring(x[0], x[0] + x[1]);
            if (SpellLogic.check(w, p, null, SpellLogic.hyphenated(s, x[0], x[1]), SpellLogic.sentenceStart(s, x[0])).typo)
                b.append('[').append(w).append(']');
        }
        return b.toString();
    }

    /** Chekka holatlar (1.3.0 imlo tekshiruvi, tester). */
    static void edgeCases(LanguagePack uz, LanguagePack ru, LanguagePack en) {
        // --- tokens: tab, yangi qator, \r\n
        String g = toks("salom\tdunyo\nkitob\r\nyana");
        expect(g.equals("[salom][dunyo][kitob][yana]"), "tokens: tab/yangi qator: " + g);
        // emoji (surrogat juftlar) so'zni ajratadi, o'zi so'z emas
        g = toks("salom😀dunyo 😀kitbo😀 👍🏽");
        expect(g.equals("[salom][dunyo][kitbo]"), "tokens: emoji: " + g);
        // yolg'iz surrogat va BMP'dan tashqari harflar — istisno yo'q, so'z bo'linadi
        g = toks("ab\uD800cd \uDC00 𝐀𝐁𝐂");
        expect(g.equals("[ab][cd]"), "tokens: yolg'iz surrogat: " + g);
        // apostrof so'z ichida — barcha turlari so'zning bir qismi
        g = toks("maʼno oʻzbek o’g’il o‘g‘il o`g`il o'g'il");
        expect(g.equals("[maʼno][oʻzbek][o’g’il][o‘g‘il][o`g`il][o'g'il]"), "tokens: apostrof so'z ichida: " + g);
        // tinish apostroflari so'z chetida olib tashlanadi
        g = toks("’olma’ ‘nok‘ `uy` 'gul'");
        expect(g.equals("[olma][nok][uy][gul]"), "tokens: chetdagi ’ ‘ ` ': " + g);
        expect(SpellLogic.tokens("' ’ ‘ `").length == 0, "tokens: faqat tinish apostroflari — so'z yo'q");
        expect(!toks("ʻ ʼ ʻʼ").startsWith("CHEGARA"), "tokens: faqat ʻ ʼ — istisno yo'q, chegaralar to'g'ri");
        // ʻ ʼ (U+02BB/U+02BC, Character.isLetter = true) tirnoq sifatida so'z chetida: so'z yolg'on belgilanmasligi kerak.
        // Lug'atda ' bilan boshlanadigan so'z 0 ta, tugaydigan 1 ta (saj') — chetdagi tutuq so'zning qismi emas.
        String q = "U ʻyaxshi kitobʼ dedi. ʼsalomʼ va salomʼ";
        String f = flagged(q, uz);
        expect(f.isEmpty(), "ʻ ʼ tirnoq so'z chetida — yolg'on qizil chiziq: " + f);
        ok(uz, "salomʼ"); ok(uz, "ʼsalom"); ok(uz, "kitobʻ");
        // juda uzun matn: 400 ming belgi — chiziqli, chegaralar to'g'ri
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 20000; i++) big.append("kitbo salom, maʼno! ");
        String bs = big.toString();
        long t0 = System.nanoTime();
        int[][] bt = SpellLogic.tokens(bs);
        double ms = (System.nanoTime() - t0) / 1e6;
        boolean in = bt.length == 60000;
        for (int[] x : bt) if (x[0] < 0 || x[0] + x[1] > bs.length()) in = false;
        expect(in, "tokens: uzun matn — 60000 so'z, chegaralar ichida: " + bt.length);
        expect(ms < 500, "tokens: 400k belgi < 500 ms: " + ms);

        // --- sentenceStart / hyphenated matn chegarasida (istisno otmasin)
        expect(SpellLogic.sentenceStart("", 0) && SpellLogic.sentenceStart("Kitbo", 0), "gap boshi: matn boshi");
        expect(!SpellLogic.sentenceStart("a", 1), "gap boshi: matn oxiri, oldida harf");
        expect(SpellLogic.sentenceStart("x.", 2) && SpellLogic.sentenceStart("Ha…Kitbo", 3), "gap boshi: . va … dan keyin");
        expect(SpellLogic.sentenceStart("\n", 1) && SpellLogic.sentenceStart("«", 1) && SpellLogic.sentenceStart("   ", 3),
                "gap boshi: faqat yangi qator / tirnoq / bo'sh joy");
        expect(SpellLogic.sentenceStart("Nima? «Kitbo", 7) && !SpellLogic.sentenceStart("bu «Kitbo", 4), "gap boshi: tirnoq orqali");
        expect(!SpellLogic.hyphenated("ab", 0, 2) && !SpellLogic.hyphenated("kitob", 0, 5), "defis: butun matn — yo'q");
        expect(SpellLogic.hyphenated("-ab", 1, 2) && SpellLogic.hyphenated("ab-", 0, 2) && SpellLogic.hyphenated("ab–", 0, 2),
                "defis: matn boshida/oxirida - va –");
        expect(!SpellLogic.hyphenated("ab—", 0, 2), "uzun tire (—) defis emas");

        // --- check: null/bo'sh/faqat belgi
        for (String w : new String[]{null, "", " ", "\t\n", "!!!", "...", "''", "ʻʻ", "ʼʼʼ", "😀", "«»", "12ab"}) {
            SpellLogic.Result r = SpellLogic.check(w, uz, null);
            expect(!r.typo && r.suggestions != null, "check: '" + w + "' — belgilanmaydi");
        }
        expect(!SpellLogic.check(null, uz, null, false, false).typo, "check: null, gap o'rtasi");
        // 24+ harf — tez va belgilanmaydi (nomzod yo'q / Corrector chegarasi)
        String[] longW = {"kitbokitbokitbokitbokitbo", "o'zbekistonliklarimizdagilardanmisizlar", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"};
        for (String w : longW) {
            for (int i = 0; i < 200; i++) SpellLogic.check(w, uz, null);
            long t1 = System.nanoTime();
            SpellLogic.Result r = SpellLogic.check(w, uz, null);
            double lm = (System.nanoTime() - t1) / 1e6;
            expect(!r.typo, "check: uzun so'z belgilanmaydi: " + w);
            expect(lm < 2, "check: uzun so'z < 2 ms: " + w + " " + lm);
        }
        // eski alifbo + KATTA harf: qisqartma sifatida o'tkaziladi (barcha apostrof turlari)
        for (String w : new String[]{"O'ZBEKISTON", "OʻZBEKISTON", "OʼZBEKISTON", "O‘ZBEKISTON", "O’ZBEKISTON", "SHAHAR",
                "Shahar", "O'zbekistonda", "MAʼLUMOTLR"}) ok(uz, w);
        typo(uz, "ozbekiston", "Özbekiston");             // apostrofsiz eski yozuv — nomzod atoqli ot, katta harf bilan
        typo(uz, "Kitbo'", "Kitob");                       // chetdagi ASCII apostrof olib tashlanadi, katta harf saqlanadi
        // uz sessiyasida aralash yozuv (lotin + kirill harf) — belgilanmaydi
        for (String w : new String[]{"kitоb", "prеvet", "Салом"}) ok(uz, w);

        // --- ru/en sessiyalari: boshqa yozuv va aralash so'z belgilanmaydi
        for (String w : new String[]{"привeт", "becuase", "hellо", "ПРЕВЕТ", "ёлка", "Ёлка", "елка"}) ok(ru, w);
        for (String w : new String[]{"bеcuase", "превет", "Превет", "BECUASE", "hellо"}) ok(en, w);
        typo(ru, "Превет", "Привет");                      // gap boshi — katta harf saqlanadi
        expect(!SpellLogic.check("Превет", ru, null, false, false).typo, "ru: gap o'rtasida bosh harf (atoqli ot) — belgilanmaydi");
        // ru/en uchun o'zbek qoidalari (DETACHED, defis) ishlamaydi: defis — faqat uz da o'tkaziladi
        expect(SpellLogic.check("превет", ru, null, true, true).typo, "ru: defisli bo'lak ham tekshiriladi (uz qoidasi emas)");

        // --- UzMorph: uzun so'z — eksponensial portlash yo'q
        final Suggester d = uz.dict;
        UzMorph.Dict real = new UzMorph.Dict() { @Override public int freq(String k) { return d.freq(k); } };
        String[] chains = {"kitoblarlarlarlarlarlarlarlarlarlarlarlar", "kitoblarimizdagilardanmisizlarimizdagilar",
                "laringlaringlaringlaringlaringlaringlarin", "yaratdingizmilarmiyaratdingizmilarmimimi",
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"};
        for (String c : chains) {
            for (int i = 0; i < 50; i++) UzMorph.analyzable(c, real);
            long t2 = System.nanoTime();
            UzMorph.analyzable(c, real);
            double cm = (System.nanoTime() - t2) / 1e6;
            expect(cm < 5, "morf: " + c.length() + " harf < 5 ms: " + cm);
        }
        // eng yomon holat: har qanday o'zak lug'atda bor, qo'shimchalar bir harfli (l, i, li…) — chaqiruvlar soni chegaralangan
        final int[] calls = {0};
        UzMorph.Dict any = new UzMorph.Dict() { @Override public int freq(String k) { calls[0]++; return 5; } };
        UzMorph.Dict none = new UzMorph.Dict() { @Override public int freq(String k) { calls[0]++; return -1; } };
        String worst = "abc" + "lilililililililililililililililililil";
        long t3 = System.nanoTime();
        boolean wr = UzMorph.analyzable(worst, none);
        double wm = (System.nanoTime() - t3) / 1e6;
        expect(!wr && calls[0] < 1000 && wm < 5, "morf: o'zaksiz 40 harf — " + calls[0] + " chaqiruv, " + wm + " ms");
        calls[0] = 0;
        long t4 = System.nanoTime();
        UzMorph.analyzable("kitob" + "lilililililililililililililililizz", any);   // oxiri zanjirga tushmaydi — barcha yo'llar sinaladi
        double am = (System.nanoTime() - t4) / 1e6;
        expect(am < 5, "morf: hammasi lug'atda — < 5 ms: " + am);
        expect(calls[0] < 100000, "morf: hammasi lug'atda — chaqiruvlar chegaralangan: " + calls[0]);
        // bo'sh / qisqa kalit
        expect(!UzMorph.analyzable("", real) && !UzMorph.analyzable("ab", real) && !UzMorph.analyzable("abc", any),
                "morf: bo'sh/qisqa kalit — false, istisno yo'q");
        // qo'shimchalar zanjiri 5 tadan oshmaydi
        UzMorph.Dict kit = new UzMorph.Dict() { @Override public int freq(String k) { return k.equals("kitob") ? 5 : -1; } };
        expect(UzMorph.analyzable("kitoblarlarlarlarlar", kit) && !UzMorph.analyzable("kitoblarlarlarlarlarlar", kit),
                "morf: 5 qo'shimcha — ha, 6 — yo'q");
        expect(!UzMorph.skeletonPair("", "") && !UzMorph.skeletonPair("ab", "abc") && !UzMorph.skeletonPair("xayot", "hayoş"),
                "skelet: bo'sh / uzunlik farqi / ikki farq — yo'q");
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        LanguagePack uz = light(assets, Lang.UZ);

        // --- to'g'ri so'zlar
        for (String w : new String[]{"kitob", "salom", "Toşkent", "özbek", "rahmat", "maktabga", "kitoblarimiz"}) ok(uz, w);
        // --- eski alifbo (o'tish davri) — xato emas; apostrof turlari bir xil
        for (String w : new String[]{"shahar", "o'g'il", "gʻalaba", "O'zbekiston", "Oʻzbekiston", "O‘zbekiston", "choy", "bog'cha"}) ok(uz, w);
        // --- qo'shimchali to'g'ri shakl (lug'atda yo'q bo'lsa ham — nomzodsiz, belgilanmaydi)
        for (String w : new String[]{"Toşkentdagilarga", "kitoblarimizdagilardan", "öqituvçilarimizning"}) ok(uz, w);
        // --- haqiqiy opechatka
        typo(uz, "kitbo", "kitob");
        typo(uz, "maktb", "maktab");
        typo(uz, "salomt", "salom");
        // Ma'lum cheklov: "rahmta" = rahm + ta (morfologik "to'g'ri" ko'rinadi) — belgilanmaydi (linguist: recall 81%)
        ok(uz, "rahmta");
        typo(uz, "Kitbo", "Kitob");                         // katta harf saqlanadi
        // --- tekshirilmaydi: raqam, URL, email, @nik, #teg, domen
        for (String w : new String[]{"2026", "kitbo2", "user@mail.uz", "@kitbo", "#kitbo", "site.uz", "https://kitbo.uz", "a_b"}) ok(uz, w);
        // --- qisqartmalar va brendlar
        for (String w : new String[]{"BMT", "SSSR", "KITBO", "iPhone", "WhatsApp"}) ok(uz, w);
        // --- qisqa so'z, kirill uz sessiyasida, faqat belgi
        for (String w : new String[]{"a", "kx", "салом", "Кітоб", "'", "--", ""}) ok(uz, w);
        // --- nomzodsiz noma'lum so'z belgilanmaydi
        for (String w : new String[]{"qwzxv", "Zulfiyaxonim", "blablabla"}) ok(uz, w);
        // --- tinish bilan yopishgan so'z (ramka olib tashlanadi)
        typo(uz, "kitbo,", "kitob");
        typo(uz, "«kitbo»", "kitob");
        ok(uz, "kitob.");

        // --- shaxsiy so'z — to'g'ri (faqat o'qiladi)
        SpellLogic.Known mine = new SpellLogic.Known() {
            @Override public boolean contains(String key) { return "kitbo".equals(key); }
        };
        expect(!SpellLogic.check("kitbo", uz, mine).typo, "shaxsiy so'z — belgilanmaydi");

        // --- qo'pol so'z hech qachon taklif qilinmaydi: "kitob" ni bloklagan soxta filtr bilan
        final String blockText = hashLine("kitob") + "\n";
        LanguagePack blocked = LanguagePack.loadLight(Lang.UZ, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException {
                if (name.equals(Lang.UZ.blocklist)) return new ByteArrayInputStream(blockText.getBytes("UTF-8"));
                return new FileInputStream(new File(assets, name));
            }
        });
        expect(blocked.block != null && blocked.block.isBlocked("kitob"), "soxta filtr ishlaydi");
        SpellLogic.Result rb = SpellLogic.check("kitbo", blocked, null);
        expect(!Arrays.asList(rb.suggestions).contains("kitob") && !Arrays.asList(rb.suggestions).contains("Kitob"),
                "bloklangan so'z taklifda yo'q: " + Arrays.toString(rb.suggestions));

        // --- paket yoki lug'at yo'q — hech narsa belgilanmaydi
        expect(!SpellLogic.check("kitbo", null, null).typo, "paket yo'q — belgilanmaydi");

        // --- ru / en
        LanguagePack ru = light(assets, Lang.RU), en = light(assets, Lang.EN);
        ok(ru, "привет"); ok(ru, "спасибо"); ok(ru, "СССР"); ok(ru, "hello");
        typo(ru, "превет", "привет");
        ok(en, "hello"); ok(en, "don't"); ok(en, "NASA"); ok(en, "привет");
        typo(en, "becuase", "because");

        // --- so'zlarga ajratish
        String text = "Salom, dunyo! user@mail.uz https://x.uz #teg o'zbek-tili «kitbo» 'salom'";
        int[][] t = SpellLogic.tokens(text);
        StringBuilder got = new StringBuilder();
        for (int[] x : t) got.append('[').append(text, x[0], x[0] + x[1]).append(']');
        expect(got.toString().equals("[Salom][dunyo][o'zbek][tili][kitbo][salom]"), "tokens: " + got);
        expect(SpellLogic.tokens("").length == 0 && SpellLogic.tokens("   ").length == 0, "tokens: bo'sh matn");
        int[][] t2 = SpellLogic.tokens("maʼno 2026");
        expect(t2.length == 2 && t2[0][0] == 0 && t2[0][1] == 5 && t2[1][0] == 6, "tokens: tutuq so'z ichida, raqam alohida");

        // --- linguist qoidalari (2026-10-26): defis, yolg'iz qo'shimcha, gap o'rtasidagi bosh harf, morfologiya
        expect(!SpellLogic.check("kitbo", uz, null, true, true).typo, "defisli bo'lak belgilanmaydi");
        expect(SpellLogic.check("kitbo", uz, null, false, true).typo, "defissiz — belgilanadi");
        for (String w : new String[]{"ning", "dan", "larda", "tasida"}) ok(uz, w);
        expect(!SpellLogic.check("Kitbo", uz, null, false, false).typo, "gap o'rtasida bosh harf (atoqli ot) — belgilanmaydi");
        expect(SpellLogic.check("Kitbo", uz, null, false, true).typo, "gap boshida bosh harf — belgilanadi");
        expect(SpellLogic.check("Toşkenr", uz, null, false, false).typo, "gap o'rtasida, lekin nomzod atoqli ot (Toşkent) — belgilanadi");
        for (String w : new String[]{"sudi", "saylovi", "yaratib", "jamiyati", "kitoblarimizdagi"}) ok(uz, w);
        typo(uz, "xayotga", "hayotga");                    // morfologik to'g'ri ko'rinadi, lekin h/x adashishi — xato
        // UzMorph birlik testlari
        UzMorph.Dict md = new UzMorph.Dict() {
            @Override public int freq(String k) {
                return k.equals("kitob") || k.equals("yurak") || k.equals("yaratmoq") || k.equals("olmoq") || k.equals("tomoq") ? 5 : -1;
            }
        };
        expect(UzMorph.analyzable("kitoblarimizdagi", md), "morf: kitob+lar+imiz+dagi");
        expect(UzMorph.analyzable("yuragi", md), "morf: yurak → yuragi (k→g)");
        expect(UzMorph.analyzable("yaratib", md) && UzMorph.analyzable("oldi", md), "morf: fe'l o'zagi (yarat-, ol-)");
        expect(!UzMorph.analyzable("kitobsi", md), "morf: -si undoshdan keyin emas");
        expect(!UzMorph.analyzable("tomnidan", md), "morf: 2 harfli 'to' fe'l o'zagi emas");
        expect(!UzMorph.analyzable("kitob", md), "morf: qo'shimchasiz o'zak — zanjir emas");
        expect(UzMorph.skeletonPair("xayot", "hayot") && UzMorph.skeletonPair("şahar", "sahar"), "skelet juftlari");
        expect(!UzMorph.skeletonPair("kitob", "kitab") && !UzMorph.skeletonPair("hayot", "hayot"), "skelet emas");
        // kontekst yordamchilari
        String s = "Bugun Roza keldi. Ertaga yam-yaşil (Toşkent) ham";
        expect(SpellLogic.sentenceStart(s, 0) && !SpellLogic.sentenceStart(s, 6), "gap boshi: matn boshi / o'rtasi");
        expect(SpellLogic.sentenceStart(s, s.indexOf("Ertaga")), "nuqtadan keyin — gap boshi");
        expect(!SpellLogic.sentenceStart(s, s.indexOf("Toşkent")), "qavs ichida, gap o'rtasi");
        expect(SpellLogic.sentenceStart("Salom\nKitbo", 6), "yangi qatordan keyin — gap boshi");
        expect(SpellLogic.hyphenated(s, s.indexOf("yam"), 3) && SpellLogic.hyphenated(s, s.indexOf("yaşil"), 5), "defis: ikkala bo'lak");
        expect(!SpellLogic.hyphenated(s, s.indexOf("Roza"), 4), "defis yo'q");

        edgeCases(uz, ru, en);

        // --- tezlik: 1 so'z < 0.5 ms (eski telefonda ~10× sekin → < 5 ms)
        String[] words = {"kitbo", "salom", "maktb", "Toşkentdagilarga", "shahar", "qwzxv", "rahmta", "kitoblarimiz"};
        for (int i = 0; i < 2000; i++) SpellLogic.check(words[i % words.length], uz, null);   // JIT isinsin
        long t0 = System.nanoTime();
        int n = 20000;
        for (int i = 0; i < n; i++) SpellLogic.check(words[i % words.length], uz, null);
        double ms = (System.nanoTime() - t0) / 1e6 / n;
        System.out.printf("imlo tekshiruvi: 1 so'z %.3f ms%n", ms);
        expect(ms < 0.5, "1 so'z < 0.5 ms: " + ms);

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }
}
