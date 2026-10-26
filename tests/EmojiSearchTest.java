package uz.yangialifbo.keyboard;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Emoji panelidagi qidiruv (1.6.0 F3, EmojiSearch): normallash, fold, tartib, kesishma, filtr, oxirgilar, tezlik. */
public class EmojiSearchTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static File assets;
    static EmojiKeywords load(String name) throws IOException {
        try (InputStream in = new FileInputStream(new File(assets, name))) { return EmojiKeywords.load(in); }
    }
    static EmojiKeywords text(String s) throws IOException {
        return EmojiKeywords.load(new ByteArrayInputStream(s.getBytes("UTF-8")));
    }

    static String[] q(EmojiKeywords kw, String query, Lang lang) {
        return EmojiSearch.search(kw, EmojiSearch.normalize(query, lang), 6, null, null);
    }
    static boolean has(String[] r, String e) { return Arrays.asList(r).contains(e); }
    static boolean hasAny(String[] r, String... es) { for (String e : es) if (has(r, e)) return true; return false; }
    static String show(String[] r) { return Arrays.toString(r); }

    public static void main(String[] a) throws Exception {
        assets = new File(a[0]);
        EmojiKeywords uz = load("emoji_kw_uz.txt"), ru = load("emoji_kw_ru.txt"), en = load("emoji_kw_en.txt");
        Set<String> known = new HashSet<>();
        try (InputStream in = new FileInputStream(new File(assets, "emoji.txt"))) {
            for (EmojiData.Category c : EmojiData.load(in, null).categories) known.addAll(Arrays.asList(c.emojis));
        }

        // --- 1. normalize
        expect(EmojiSearch.normalize("  O'PICH ", Lang.UZ).equals("öpiç"), "normalize O'PICH: " + EmojiSearch.normalize("  O'PICH ", Lang.UZ));
        expect(EmojiSearch.normalize("Yurak  qizil", Lang.UZ).equals("yurak qizil"), "normalize bo'sh joylar");
        expect(EmojiSearch.normalize("oʻpich", Lang.UZ).equals("öpiç"), "normalize oʻ (U+02BB)");
        expect(EmojiSearch.normalize("юрак", Lang.UZ_CYRL).equals("yurak"), "normalize uzc юрак: " + EmojiSearch.normalize("юрак", Lang.UZ_CYRL));
        expect(EmojiSearch.normalize("Ўпич", Lang.UZ_CYRL).equals("öpiç"), "normalize uzc Ўпич: " + EmojiSearch.normalize("Ўпич", Lang.UZ_CYRL));
        expect(EmojiSearch.normalize("Сердце", Lang.RU).equals("сердце"), "normalize ru");
        expect(EmojiSearch.normalize("Ёлка", Lang.RU).equals("елка"), "normalize ru ё");
        expect(EmojiSearch.normalize("HEART", Lang.EN).equals("heart"), "normalize en");
        expect(EmojiSearch.normalize("yurak!?,", Lang.UZ).equals("yurak"), "normalize tinish belgilari");
        expect(EmojiSearch.normalize("", Lang.UZ).isEmpty() && EmojiSearch.normalize(null, Lang.UZ).isEmpty()
                && EmojiSearch.normalize("   ", Lang.UZ).isEmpty(), "normalize bo'sh");
        // > 24 belgi kesiladi
        String longQ = "abcdefghijklmnopqrstuvwxyzabcdef";
        expect(EmojiSearch.normalize(longQ, Lang.EN).length() <= EmojiSearch.MAX_QUERY, "normalize MAX_QUERY");

        // --- 2. fold
        expect(EmojiSearch.fold("öpiç").equals("opic"), "fold öpiç");
        expect(EmojiSearch.fold("maʼno").equals("mano") && EmojiSearch.fold("ma'no").equals("mano"), "fold tutuq/apostrof");
        expect(EmojiSearch.fold("ğişt şaxmat").equals("gist saxmat"), "fold ğ ş");

        // --- 3. aniq kalit birinchi
        String heart = uz.lookup("yurak", 1, null, null)[0];
        expect(q(uz, "yurak", Lang.UZ)[0].equals(heart), "yurak[0] = lookup: " + show(q(uz, "yurak", Lang.UZ)));
        expect(heart.startsWith("❤"), "yurak → ❤️: " + heart);

        // --- 4. prefiks
        expect(hasAny(q(uz, "yur", Lang.UZ), "❤️", "❤"), "yur → ❤️: " + show(q(uz, "yur", Lang.UZ)));
        expect(has(q(uz, "tabrik", Lang.UZ), "🎉"), "tabrik → 🎉: " + show(q(uz, "tabrik", Lang.UZ)));
        expect(has(q(uz, "tab", Lang.UZ), "🎉"), "tab → 🎉: " + show(q(uz, "tab", Lang.UZ)));
        expect(has(q(uz, "kulgi", Lang.UZ), "😂"), "kulgi → 😂: " + show(q(uz, "kulgi", Lang.UZ)));

        // --- 5. eski alifbo va diakritikasiz (fold)
        expect(has(q(uz, "ozbek", Lang.UZ), "🇺🇿"), "ozbek → 🇺🇿: " + show(q(uz, "ozbek", Lang.UZ)));
        // öpiş (öpiç jadvalda 😗 👄 🫦 — CLDR; 😘 öpiş/bösa da) — diakritikasiz va eski alifboda ham topiladi
        expect(has(q(uz, "opis", Lang.UZ), "😘"), "opis → 😘: " + show(q(uz, "opis", Lang.UZ)));
        expect(has(q(uz, "o'pish", Lang.UZ), "😘"), "o'pish → 😘: " + show(q(uz, "o'pish", Lang.UZ)));
        expect(Arrays.equals(q(uz, "opich", Lang.UZ), q(uz, "öpiç", Lang.UZ)) && q(uz, "opich", Lang.UZ).length > 0, "opich = öpiç (fold)");
        expect(has(q(uz, "toshkent", Lang.UZ), "🇺🇿") || q(uz, "toşkent", Lang.UZ).length == 0, "toshkent = toşkent");
        expect(Arrays.equals(q(uz, "qo'l", Lang.UZ), q(uz, "qöl", Lang.UZ)), "qo'l = qöl");
        expect(q(uz, "qo'l", Lang.UZ).length > 0, "qo'l natija bor");
        // o'zak darajasi: jadvalda boshqa qo'shimcha bilan (uxlang, uxlayman) — faqat ≥ 4 harf qolsa
        expect(has(q(uz, "uxlaş", Lang.UZ), "😴"), "uxlaş → 😴 (o'zak): " + show(q(uz, "uxlaş", Lang.UZ)));
        expect(has(q(uz, "uxlash", Lang.UZ), "😴"), "uxlash → 😴");
        EmojiKeywords st = text("kul\t😂\nkulgi\t🤣\n");
        expect(EmojiSearch.search(st, "kulş", 6, null, null).length == 0, "o'zak < 4 harf — yo'q");
        // uzc → lotin, o'zbek jadvali
        expect(hasAny(q(uz, "юрак", Lang.UZ_CYRL), "❤️", "❤"), "юрак → ❤️: " + show(q(uz, "юрак", Lang.UZ_CYRL)));

        // --- 6. ikki so'z — kesishma, tartibdan qat'i nazar bir xil to'plam
        // (uz jadvalida "qizil" kaliti yo'q — CLDR; shuning uchun kichik jadval)
        EmojiKeywords col = text("qizil\t🔴 🍎 ❤️ 🟥\nyurak\t❤️ 💙 🫀\nyuraksiz\t💔\n");
        String[] qy = EmojiSearch.search(col, "qizil yurak", 6, null, null), yq = EmojiSearch.search(col, "yurak qizil", 6, null, null);
        expect(qy.length == 1 && qy[0].equals("❤️"), "qizil yurak → ❤️: " + show(qy));
        String[] s1 = qy.clone(), s2 = yq.clone();
        Arrays.sort(s1); Arrays.sort(s2);
        expect(Arrays.equals(s1, s2), "yurak qizil — bir xil to'plam: " + show(qy) + " / " + show(yq));
        String[] qr = q(uz, "qizil yurak", Lang.UZ);
        expect(qr.length > 0 && qr[0].startsWith("❤"), "uz qizil yurak (qizil kaliti yo'q) → yurak natijasi: " + show(qr));
        String[] yh = q(uz, "yurak hayajon", Lang.UZ);
        expect(yh.length > 0, "ikki so'z, haqiqiy fayl: " + show(yh));
        // kesishma bo'sh — eng uzun so'z natijasi
        expect(Arrays.equals(q(uz, "qwzx yurak", Lang.UZ), q(uz, "yurak", Lang.UZ)), "kesishma bo'sh → eng uzun so'z");

        // --- 7. topilmaydi, bo'sh so'rov → oxirgilar
        expect(q(uz, "qwzx", Lang.UZ).length == 0, "qwzx → bo'sh");
        List<String> rec = Arrays.asList("😀", "🙏", "🔥", "👍", "🎉", "😂", "❤️", "🌹");
        String[] empty = EmojiSearch.search(uz, "", 6, null, rec);
        expect(empty.length == 6 && empty[0].equals("😀") && empty[5].equals("😂"), "bo'sh → oxirgilar ≤ 6: " + show(empty));
        expect(EmojiSearch.search(null, "", 6, null, rec).length == 6, "kw null, bo'sh so'rov → oxirgilar");
        expect(EmojiSearch.search(null, "yurak", 6, null, rec).length == 0, "kw null, so'rov → bo'sh");
        expect(EmojiSearch.search(uz, "", 6, null, null).length == 0, "oxirgilar yo'q → bo'sh");

        // --- 8. 1 harf — faqat aniq kalit (prefiks portlashi yo'q)
        EmojiKeywords small = text("a\t🅰️\nab\t🆎\nabc\t🔤\nb\t🅱️\n");
        String[] one = EmojiSearch.search(small, "a", 6, null, null);
        expect(one.length == 1 && one[0].equals("🅰️"), "1 harf → faqat aniq: " + show(one));
        expect(EmojiSearch.search(small, "c", 6, null, null).length == 0, "1 harf, kalit yo'q → bo'sh");
        String[] two = EmojiSearch.search(small, "ab", 6, null, null);
        expect(two.length == 2 && two[0].equals("🆎") && two[1].equals("🔤"), "2 harf → aniq, keyin prefiks: " + show(two));
        String[] uzOne = q(uz, "k", Lang.UZ);
        expect(uzOne.length <= 3, "uz 1 harf — ko'pi bilan bitta kalit: " + show(uzOne));

        // --- 9. filter va oxirgilar bir darajada birinchi
        EmojiData.Filter noFire = new EmojiData.Filter() { @Override public boolean show(String e) { return !e.equals("🔥"); } };
        for (String w : new String[]{"olov", "yon", "issiq", "fire"}) {
            EmojiKeywords k = w.equals("fire") ? en : uz;
            expect(!has(EmojiSearch.search(k, w, 6, noFire, null), "🔥"), "filter: " + w);
        }
        EmojiKeywords lvl = text("kul\t😂 😄\nkulgi\t🤣 😆\nkulgili\t😹\n");
        String[] noRec = EmojiSearch.search(lvl, "kul", 6, null, null);
        expect(Arrays.equals(noRec, new String[]{"😂", "😄", "🤣", "😹", "😆"}), "tartib: aniq → prefiks navbat bilan (qisqa kalit oldin): " + show(noRec));
        String[] withRec = EmojiSearch.search(lvl, "kul", 6, null, Arrays.asList("😹", "😄"));
        expect(Arrays.equals(withRec, new String[]{"😄", "😂", "😹", "🤣", "😆"}),
                "oxirgilar o'z darajasida birinchi (daraja oshmaydi): " + show(withRec));

        // --- 10. takrorsiz, ≤ n, faqat emoji.txt dagilar (haqiqiy fayllar, ko'p so'rov)
        Random rnd = new Random(7);
        EmojiKeywords[] kws = {uz, ru, en};
        Lang[] langs = {Lang.UZ, Lang.RU, Lang.EN};
        boolean okDup = true, okKnown = true, okN = true;
        for (int t = 0; t < 3; t++)
            for (int i = 0; i < kws[t].size(); i += 3) {
                String key = kws[t].key(i);
                for (int len = 1; len <= key.length(); len += 2) {
                    int n = 1 + rnd.nextInt(EmojiSearch.MAX_RESULTS + 4);
                    String[] r = EmojiSearch.search(kws[t], EmojiSearch.normalize(key.substring(0, len), langs[t]), n, null, null);
                    if (r.length > Math.min(n, EmojiSearch.MAX_RESULTS)) okN = false;
                    if (new HashSet<>(Arrays.asList(r)).size() != r.length) okDup = false;
                    for (String e : r) if (!known.contains(e)) { okKnown = false; System.out.println("  emoji.txt da yo'q: " + e + " (" + key + ")"); }
                }
            }
        expect(okN, "natija ≤ n va ≤ MAX_RESULTS");
        expect(okDup, "takrorsiz");
        expect(okKnown, "faqat emoji.txt dagi emojilar");

        // --- 11. ru / en
        expect(hasAny(q(ru, "серд", Lang.RU), "❤️", "❤"), "ru серд → ❤️: " + show(q(ru, "серд", Lang.RU)));
        expect(hasAny(q(ru, "сердце", Lang.RU), "❤️", "❤"), "ru сердце → ❤️: " + show(q(ru, "сердце", Lang.RU)));
        expect(hasAny(q(en, "hea", Lang.EN), "❤️", "❤"), "en hea → ❤️: " + show(q(en, "hea", Lang.EN)));
        expect(has(q(en, "fire", Lang.EN), "🔥"), "en fire → 🔥: " + show(q(en, "fire", Lang.EN)));
        expect(has(q(en, "Fire", Lang.EN), "🔥"), "en Fire (bosh harf) → 🔥");

        // --- 12. D-037 da olib tashlangan mosliklar qidiruvda ham chiqmaydi (aniq kalit bo'yicha)
        String[][] removed = {{"kör", "🧑‍🦯"}, {"ölim", "💀", "⚰️", "🪦"}, {"xotin", "👩‍⚖️"}, {"man", "🔞"}, {"yoğ", "🐖"},
                              {"kir", "🧺"}, {"top", "🔝"}, {"er", "🤵"}, {"lotin", "✝️"}, {"dafn", "⚰️", "💀"},
                              {"töliq", "🫃", "🫄"}, {"xayrli", "🌞"}};
        for (String[] r : removed) {
            String[] res = q(uz, r[0], Lang.UZ);
            for (int i = 1; i < r.length; i++)
                expect(!has(res, r[i]), "olib tashlangan: " + r[0] + " → " + r[i] + " " + show(res));
        }

        // --- 13. EmojiKeywords.lowerBound — chegaralar
        expect(small.lowerBound("") == 0, "lowerBound bo'sh → 0");
        expect(small.lowerBound("a") == 0, "lowerBound birinchi");
        expect(small.lowerBound("ab") == 1 && small.lowerBound("abc") == 2 && small.lowerBound("abd") == 3, "lowerBound o'rta");
        expect(small.lowerBound("b") == 3, "lowerBound oxirgi");
        expect(small.lowerBound("c") == 4 && small.lowerBound("zzz") == small.size(), "lowerBound yo'q prefiks → size");
        expect(text("").lowerBound("a") == 0, "lowerBound bo'sh jadval");
        boolean lbOk = true;
        for (int i = 0; i < uz.size(); i += 7) if (uz.lowerBound(uz.key(i)) != i) lbOk = false;
        expect(lbOk, "lowerBound(key(i)) = i (haqiqiy fayl)");

        // --- 15. qidiruv jadvali (emoji_search_*, tools/build_emoji_search.py): format, filtrlar, spetsifikatsiya misollari
        String[][] sfiles = {{"emoji_search_uz.txt", "uz", "blocklist.txt"}, {"emoji_search_ru.txt", "ru", "ru_blocklist.txt"},
                             {"emoji_search_en.txt", "en", "en_blocklist.txt"}};
        EmojiKeywords[] stables = new EmojiKeywords[3];
        for (int t = 0; t < 3; t++) {
            File file = new File(assets, sfiles[t][0]);
            expect(file.length() > 0 && file.length() <= 150 * 1024, sfiles[t][0] + ": hajm ≤ 150 KB (" + file.length() + ")");
            EmojiKeywords sk = load(sfiles[t][0]);
            stables[t] = sk;
            Lang lang = Lang.byId(sfiles[t][1]);
            Blocklist bl;
            try (InputStream in = new FileInputStream(new File(assets, sfiles[t][2]))) { bl = Blocklist.load(in, lang); }
            int lines = 0;
            try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(new FileInputStream(file), "UTF-8"))) {
                String l;
                while ((l = br.readLine()) != null) if (!l.isEmpty() && !l.startsWith("#")) lines++;
            }
            expect(lines == sk.size(), sfiles[t][0] + ": tartiblangan, takrorsiz (" + lines + " / " + sk.size() + ")");
            boolean okE = true, okC = true, okB = true, okCnt = true;
            for (int i = 0; i < sk.size(); i++) {
                String k = sk.key(i);
                if (!lang.canonical(k).equals(k)) okC = false;
                if (bl.isBlocked(k)) { okB = false; System.out.println("  blocklist: " + k); }
                String[] es = sk.emojis(i);
                if (es.length < 1 || es.length > 6) okCnt = false;
                for (String e : es) if (!known.contains(e) || e.equals("🖕")) { okE = false; System.out.println("  " + k + ": " + e); }
            }
            expect(okC, sfiles[t][0] + ": kalit = canonical");
            expect(okB, sfiles[t][0] + ": blocklist kalitlari yo'q");
            expect(okCnt, sfiles[t][0] + ": 1–6 emoji");
            expect(okE, sfiles[t][0] + ": emojilar emoji.txt da, 🖕 yo'q");
            expect(sk.size() >= kws[t].size(), sfiles[t][0] + ": takliflar jadvalidan kam emas");
        }
        EmojiKeywords suz = stables[0];
        expect(has(q(suz, "opich", Lang.UZ), "😘") && has(q(suz, "o'pich", Lang.UZ), "😘"), "qidiruv jadvali: o'pich → 😘");
        String[] sqy = q(suz, "qizil yurak", Lang.UZ);
        expect(sqy.length > 0 && sqy[0].startsWith("❤"), "qidiruv jadvali: qizil yurak → ❤️ birinchi: " + show(sqy));
        expect(has(q(suz, "ozbek", Lang.UZ), "🇺🇿") && has(q(suz, "yur", Lang.UZ), "❤️") && has(q(suz, "tab", Lang.UZ), "🎉"),
                "qidiruv jadvali: ozbek, yur, tab");
        for (String[] r : removed) {        // linguist o'chirgan noo'rin mosliklar qidiruv jadvalida ham yo'q
            String[] res = q(suz, r[0], Lang.UZ);
            for (int i = 1; i < r.length; i++) expect(!has(res, r[i]), "qidiruv jadvali, olib tashlangan: " + r[0] + " → " + r[i]);
        }
        expect(has(q(stables[1], "серд", Lang.RU), "❤️") && has(q(stables[2], "hea", Lang.EN), "❤️")
                && has(q(stables[2], "fire", Lang.EN), "🔥"), "qidiruv jadvali: ru/en");

        // --- 14. tezlik va xotira: 1000 tasodifiy prefiks (haqiqiy uz fayl)
        List<String> prefixes = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            String k = uz.key(rnd.nextInt(uz.size()));
            prefixes.add(k.substring(0, 1 + rnd.nextInt(Math.min(k.length(), 6))));
        }
        prefixes.add("qwzx"); prefixes.add("zz"); prefixes.add("o");     // eng yomoni — fold skani to'liq
        Collections.shuffle(prefixes, rnd);
        for (String p : prefixes) EmojiSearch.search(uz, EmojiSearch.normalize(p, Lang.UZ), 6, null, null);   // isitish
        Runtime rt = Runtime.getRuntime();
        System.gc();
        long mem0 = rt.totalMemory() - rt.freeMemory();
        long maxNs = 0, sumNs = 0;
        for (String p : prefixes) {
            long t0 = System.nanoTime();
            EmojiSearch.search(uz, EmojiSearch.normalize(p, Lang.UZ), 6, null, Arrays.asList("❤️", "😂"));
            long d = System.nanoTime() - t0;
            sumNs += d;
            maxNs = Math.max(maxNs, d);
        }
        System.gc();
        long mem1 = rt.totalMemory() - rt.freeMemory();
        double avg = sumNs / 1e6 / prefixes.size(), max = maxNs / 1e6;
        System.out.printf("  search: o'rtacha %.3f ms, maksimum %.3f ms (%d so'rov); xotira farqi %d KB%n",
                avg, max, prefixes.size(), (mem1 - mem0) / 1024);
        expect(avg < 1.0, "search o'rtacha < 1 ms: " + avg);
        expect(max < 5.0, "search maksimum < 5 ms: " + max);
        expect(mem1 - mem0 < 512 * 1024, "qo'shimcha xotira < 0.5 MB: " + (mem1 - mem0));

        System.out.println("EmojiSearchTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
