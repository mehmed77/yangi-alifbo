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

    /** route/checkAll chekka holatlari (tester): ʻ ʼ, bosh harf, QISQARTMA, yolg'iz qo'shimcha, null paket/lug'atsiz, personal. */
    static void routeEdge(LanguagePack uz, LanguagePack ru, LanguagePack en) {
        Lang[] UZEN = {Lang.UZ, Lang.EN}, ENUZ = {Lang.EN, Lang.UZ}, RUO = {Lang.RU};
        // --- route: tutuq/apostrof chetda va ichida, faqat apostrof, bosh harf, kirill bosh harf, ё, urg'u belgisi
        expect(Arrays.equals(SpellLogic.route(Lang.RU, "ʻyaxshiʼ"), UZEN), "route: ʻyaxshiʼ → uz, en");
        expect(Arrays.equals(SpellLogic.route(Lang.RU, "Oʻzbekiston"), UZEN), "route: Oʻzbekiston → uz, en");
        expect(Arrays.equals(SpellLogic.route(Lang.RU, "o'g'il"), UZEN), "route: o'g'il (ASCII ') → uz, en");
        expect(SpellLogic.route(Lang.RU, "ʻʼ").length == 0 && SpellLogic.route(Lang.RU, "'").length == 0
                && SpellLogic.route(Lang.RU, "").length == 0, "route: faqat apostrof / bo'sh — yo'q");
        expect(Arrays.equals(SpellLogic.route(Lang.RU, "KITOB"), UZEN) && Arrays.equals(SpellLogic.route(Lang.EN, "Kitob"), ENUZ),
                "route: bosh harf yozuvni o'zgartirmaydi");
        expect(Arrays.equals(SpellLogic.route(Lang.RU, "ПРЕВЕТ"), RUO) && Arrays.equals(SpellLogic.route(Lang.RU, "ёлка"), RUO)
                && Arrays.equals(SpellLogic.route(Lang.RU, "приве́т"), RUO), "route: kirill bosh harf, ё, urg'u belgisi → ru");
        expect(Arrays.equals(SpellLogic.route(Lang.RU, "Ўзбек"), RUO) && SpellLogic.route(Lang.UZ, "Ўзбек").length == 0,
                "route: o'zbek kirill harflari — ru telefonda ru, uz telefonda yo'q");
        expect(Arrays.equals(SpellLogic.route(Lang.UZ, "kitob"), UZEN), "route: uz telefon lotin → uz, en");
        expect(Arrays.equals(SpellLogic.route(Lang.RU, "şaharçada"), UZEN), "route: ş ç (Latin Extended-A) — lotin");
        expect(SpellLogic.route(Lang.RU, "αβγ").length == 0, "route: yunon — yo'q");
        expect(SpellLogic.route(Lang.RU, "kitob2026").length == 2, "route: raqam hisoblanmaydi");
        expect(SpellLogic.route(Lang.RU, "Tошкент").length == 0, "route: aralash (lotin T + kirill) — yo'q");

        boolean[] fRu = {true, SpellLogic.mayFlag(Lang.RU, Lang.EN)};
        LanguagePack[] latRu = {uz, en}, latEn = {en, uz};
        boolean[] fEn = {true, true};
        // --- checkAll: ʻ ʼ chetda (tirnoq) va ichida — yolg'on xato emas
        for (String w : new String[]{"ʻsalomʼ", "salomʼ", "ʻkitob", "maʼno", "oʻgʻil", "Oʻzbekiston", "o'zbek"}) {
            expect(!SpellLogic.checkAll(w, latRu, null, fRu, false, false).typo, "ru telefon: '" + w + "' — belgilanmaydi");
            expect(!SpellLogic.checkAll(w, latEn, null, fEn, false, false).typo, "en telefon: '" + w + "' — belgilanmaydi");
        }
        expect(SpellLogic.checkAll("ʻkitboʼ", latRu, null, fRu, false, true).typo, "ru telefon: ʻkitboʼ — xato");
        // --- bosh harf: gap boshida xato, takliflar ham bosh harf bilan; gap o'rtasida — atoqli ot deb olinadi
        SpellLogic.Result rc = SpellLogic.checkAll("Kitbo", latRu, null, fRu, false, true);
        expect(rc.typo && Arrays.asList(rc.suggestions).contains("Kitob"), "ru telefon: Kitbo (gap boshi) → Kitob: " + Arrays.toString(rc.suggestions));
        expect(!SpellLogic.checkAll("Kitbo", latRu, null, fRu, false, false).typo, "ru telefon: Kitbo (gap o'rtasi) — atoqli ot");
        // --- QISQARTMA: hammasi katta — hech qaysi sessiyada belgilanmaydi
        for (String w : new String[]{"KITBO", "BMT", "SSSR", "NATO"}) {
            expect(!SpellLogic.checkAll(w, latRu, null, fRu, false, true).typo, "ru telefon: " + w + " — qisqartma");
            expect(!SpellLogic.checkAll(w, latEn, null, fEn, false, true).typo, "en telefon: " + w + " — qisqartma");
        }
        expect(!SpellLogic.checkAll("ПРЕВЕТ", new LanguagePack[]{ru}, null, new boolean[]{true}, false, true).typo, "ru: ПРЕВЕТ — qisqartma");
        // --- yolg'iz qo'shimcha (Toşkent -dagi): uz paketi taniydi — en telefonda en birinchi bo'lsa ham
        for (String w : new String[]{"dagi", "lar", "larning", "ning", "dan", "nçi"}) {
            expect(!SpellLogic.checkAll(w, latRu, null, fRu, false, false).typo, "ru telefon: qo'shimcha '" + w + "' — belgilanmaydi");
            expect(!SpellLogic.checkAll(w, latEn, null, fEn, false, false).typo, "en telefon: qo'shimcha '" + w + "' — belgilanmaydi");
        }
        expect(!SpellLogic.checkAll("harakt", latRu, null, fRu, true, false).typo, "ru telefon: defisli bo'lak — belgilanmaydi");
        // --- @nik, #teg, raqamli, domen — tekshirilmaydi
        for (String w : new String[]{"@kitbo", "#kitbo", "kitbo2", "kitbo.uz"})
            expect(!SpellLogic.checkAll(w, latRu, null, fRu, false, true).typo, "ru telefon: '" + w + "' — tekshirilmaydi");

        // --- packs[i] == null va lug'atsiz paket: NPE yo'q, qolgan paket ishlaydi
        LanguagePack noDict = LanguagePack.loadLight(Lang.UZ, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { throw new IOException("yo'q"); }
        });
        expect(noDict.dict == null, "lug'atsiz paket yaratildi");
        SpellLogic.Result r0 = SpellLogic.check("kitbo", noDict, null, false, true);
        expect(r0 == SpellLogic.UNSURE && !r0.known && !r0.typo, "check: lug'atsiz — UNSURE");
        expect(SpellLogic.check("kitbo", null, null, false, true) == SpellLogic.UNSURE, "check: null paket — UNSURE");
        expect(SpellLogic.check(null, uz, null, false, true) == SpellLogic.UNSURE, "check: null so'z — UNSURE");
        expect(SpellLogic.OK.known && !SpellLogic.OK.typo && !SpellLogic.UNSURE.known, "OK.known=true, UNSURE.known=false");
        try {
            expect(!SpellLogic.checkAll("kitbo", new LanguagePack[]{null, en}, null, fRu, false, true).typo,
                    "ru telefon: uz=null, en faqat taniydi — belgilanmaydi");
            expect(SpellLogic.checkAll("kitbo", new LanguagePack[]{null, uz}, null, new boolean[]{false, true}, false, true).typo,
                    "null paketdan keyin uz — belgilaydi");
            expect(!SpellLogic.checkAll("becuase", new LanguagePack[]{noDict, en}, null, fRu, false, true).typo,
                    "ru telefon: uz lug'atsiz, en becuase — en belgilay olmaydi");
            expect(SpellLogic.checkAll("becuase", new LanguagePack[]{noDict, en}, null, null, false, true).typo,
                    "mayFlag=null — hammasi belgilaydi");
            expect(!SpellLogic.checkAll("salom", new LanguagePack[]{noDict, uz}, null, fEn, false, true).typo, "lug'atsiz + uz: salom — to'g'ri");
            expect(SpellLogic.checkAll("kitbo", new LanguagePack[]{null, null}, null, fEn, false, true) == SpellLogic.UNSURE,
                    "ikkalasi null — UNSURE");
        } catch (RuntimeException e) { expect(false, "checkAll null paket bilan istisno: " + e); }

        // --- personal: massiv null, element null, ikkinchi tilning shaxsiy so'zi ham taniydi
        SpellLogic.Known hasKitbo = new SpellLogic.Known() {
            @Override public boolean contains(String key) { return key.equals("kitbo"); }
        };
        expect(SpellLogic.checkAll("kitbo", latRu, new SpellLogic.Known[]{null, null}, fRu, false, true).typo, "personal {null,null} — xato");
        expect(!SpellLogic.checkAll("kitbo", latRu, new SpellLogic.Known[]{hasKitbo, null}, fRu, false, true).typo, "uz shaxsiy so'zi — OK");
        expect(!SpellLogic.checkAll("kitbo", latRu, new SpellLogic.Known[]{null, hasKitbo}, fRu, false, true).typo, "en shaxsiy so'zi ham taniydi");
        expect(!SpellLogic.checkAll("Kitbo", latRu, new SpellLogic.Known[]{hasKitbo, null}, fRu, false, true).typo, "shaxsiy so'z bosh harf bilan — OK");

        // --- takliflar: takrorsiz, ≤ MAX_SUGGESTIONS, typo → known=false; birinchi paketdagisi oldin
        String[] probe = {"kitbo", "maktb", "becuase", "tezt", "rahmta", "hellp", "worlld", "salmo", "Kitbo", "teh"};
        for (String w : probe) {
            for (int v = 0; v < 2; v++) {
                SpellLogic.Result r = SpellLogic.checkAll(w, v == 0 ? latEn : latRu, null, null, false, true);
                if (!r.typo) continue;
                java.util.HashSet<String> seen = new java.util.HashSet<>(Arrays.asList(r.suggestions));
                expect(r.suggestions.length > 0 && r.suggestions.length <= SpellLogic.MAX_SUGGESTIONS && seen.size() == r.suggestions.length,
                        "takliflar takrorsiz va ≤5: " + w + " " + Arrays.toString(r.suggestions));
                expect(!r.known, "typo=true bo'lsa known=false: " + w);
            }
        }
        SpellLogic.Result first = SpellLogic.checkAll("kitbo", latRu, null, null, false, true);
        SpellLogic.Result uzOnly = SpellLogic.check("kitbo", uz, null, false, true);
        expect(first.suggestions.length > 0 && first.suggestions[0].equals(uzOnly.suggestions[0]),
                "ru telefon: birinchi taklif uz paketidan: " + Arrays.toString(first.suggestions));

        // --- ma'lumot uchun (assert emas): en telefonda kirill so'z
        Lang[] cyrEn = SpellLogic.route(Lang.EN, "превет");
        System.out.println("en telefon kirill: route=" + cyrEn.length + " paket, mayFlag(EN,RU)=" + SpellLogic.mayFlag(Lang.EN, Lang.RU)
                + ", lotin+yunon 'kitobα' route=" + SpellLogic.route(Lang.RU, "kitobα").length);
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

        // --- so'z yozuvi bo'yicha til tanlash (telefon tili ruscha bo'lsa ham o'zbekcha lotin so'z tekshiriladi)
        expect(java.util.Arrays.equals(SpellLogic.route(Lang.RU, "kitbo"), new Lang[]{Lang.UZ, Lang.EN}), "ru telefon: lotin → uz, en");
        expect(java.util.Arrays.equals(SpellLogic.route(Lang.RU, "превет"), new Lang[]{Lang.RU}), "ru telefon: kirill → ru");
        expect(java.util.Arrays.equals(SpellLogic.route(Lang.EN, "kitbo"), new Lang[]{Lang.EN, Lang.UZ}), "en telefon: lotin → en, uz");
        expect(SpellLogic.route(Lang.UZ, "салом").length == 0, "uz telefon: kirill — tekshirilmaydi");
        expect(SpellLogic.route(Lang.RU, "Тoшкент").length == 0 && SpellLogic.route(Lang.RU, "2026").length == 0, "aralash/harfsiz — yo'q");
        expect(SpellLogic.route(Lang.RU, "maʼno")[0] == Lang.UZ, "tutuq harf hisoblanmaydi — lotin");
        expect(SpellLogic.mayFlag(Lang.RU, Lang.UZ) && SpellLogic.mayFlag(Lang.RU, Lang.RU) && !SpellLogic.mayFlag(Lang.RU, Lang.EN)
                && SpellLogic.mayFlag(Lang.EN, Lang.EN), "mayFlag: uz va sessiya tili belgilaydi, boshqasi — faqat taniydi");
        LanguagePack[] latRu = {uz, en};
        boolean[] fRu = {true, SpellLogic.mayFlag(Lang.RU, Lang.EN)};
        SpellLogic.Result rk = SpellLogic.checkAll("kitbo", latRu, null, fRu, false, true);
        expect(rk.typo && Arrays.asList(rk.suggestions).contains("kitob"), "ru telefon: kitbo → kitob: " + Arrays.toString(rk.suggestions));
        expect(SpellLogic.checkAll("maktb", latRu, null, fRu, false, true).typo, "ru telefon: maktb — xato");
        for (String w : new String[]{"and", "for", "you", "meeting", "have", "shahar", "Toşkentdagilarga", "sudi"})
            expect(!SpellLogic.checkAll(w, latRu, null, fRu, false, true).typo, "ru telefon: '" + w + "' — belgilanmaydi");
        expect(!SpellLogic.checkAll("raisning", latRu, null, fRu, false, true).typo
                || !Arrays.asList(SpellLogic.checkAll("raisning", latRu, null, fRu, false, true).suggestions).contains("raising"),
                "ru telefon: ingliz lug'ati o'zbekcha so'zga ingliz taklifini bermaydi");
        expect(SpellLogic.checkAll("превет", new LanguagePack[]{ru}, null, new boolean[]{true}, false, true).typo, "ru telefon: превет — xato");
        LanguagePack[] latEn = {en, uz};
        expect(SpellLogic.checkAll("becuase", latEn, null, new boolean[]{true, true}, false, true).typo, "en telefon: becuase — xato");
        expect(!SpellLogic.checkAll("salom", latEn, null, new boolean[]{true, true}, false, true).typo, "en telefon: o'zbekcha salom — to'g'ri");
        expect(SpellLogic.checkAll("kitbo", latEn, null, new boolean[]{true, true}, false, true).typo, "en telefon: kitbo — xato (uz belgilaydi)");
        expect(!SpellLogic.checkAll("kitbo", new LanguagePack[0], null, null, false, true).typo, "paketsiz — belgilanmaydi");

        routeEdge(uz, ru, en);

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
