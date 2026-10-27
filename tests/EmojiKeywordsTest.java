package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Emoji kalit so'zlari (EmojiKeywords, Predictor.emojiFor, LanguagePack): fayl tartibi, qidiruv, filtrlar, tezlik. */
public class EmojiKeywordsTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static InputStream text(String s) throws IOException { return new ByteArrayInputStream(s.getBytes("UTF-8")); }

    static File assets;
    static EmojiKeywords load(String name) throws IOException {
        try (InputStream in = new FileInputStream(new File(assets, name))) { return EmojiKeywords.load(in); }
    }

    static String first(EmojiKeywords kw, String key) {
        String[] e = kw.lookup(key, 3, null, null);
        return e.length == 0 ? null : e[0];
    }

    static Predictor predictor(LanguagePack p) {
        Predictor pr = new Predictor();
        pr.use(p);
        pr.emojiKw = p.emojiKw;
        return pr;
    }

    static String emojiFor(Predictor pr, String before) { return pr.emojiFor(Predictor.context(before)); }

    public static void main(String[] a) throws Exception {
        assets = new File(a[0]);
        LanguagePack.Opener disk = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };

        // emoji.txt dagi barcha emojilar (panel ro'yxati — Unicode 15, D-017)
        Set<String> known = new HashSet<>();
        try (InputStream in = new FileInputStream(new File(assets, "emoji.txt"))) {
            for (EmojiData.Category c : EmojiData.load(in, null).categories) known.addAll(Arrays.asList(c.emojis));
        }

        // --- 1–3. Fayl tartibi, kalit = canonical (generator va runtime bir xil), emojilar emoji.txt da, 1–3 ta
        String[][] files = {{"emoji_kw_uz.txt", "uz"}, {"emoji_kw_ru.txt", "ru"}, {"emoji_kw_en.txt", "en"}};
        for (String[] f : files) {
            File file = new File(assets, f[0]);
            expect(file.length() > 0 && file.length() <= 150 * 1024, f[0] + ": hajm ≤ 150 KB (" + file.length() + ")");
            Lang lang = Lang.byId(f[1]);
            // Xom fayl: har qo'shni juft qat'iy o'sib boradi (load tartibsiz qatorni tashlab yuborardi — shuning uchun xom o'qiymiz)
            List<String> raw = new ArrayList<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"))) {
                String line;
                while ((line = r.readLine()) != null) if (!line.isEmpty() && line.charAt(0) != '#') raw.add(line.substring(0, line.indexOf('\t')));
            }
            int unsorted = 0;
            for (int i = 1; i < raw.size(); i++) if (raw.get(i - 1).compareTo(raw.get(i)) >= 0) unsorted++;
            expect(unsorted == 0, f[0] + ": kalitlar tartiblangan (buzilgan: " + unsorted + ")");
            EmojiKeywords kw = load(f[0]);
            expect(kw.size() == raw.size() && kw.size() > 1000, f[0] + ": hamma qator yuklandi (" + kw.size() + "/" + raw.size() + ")");
            int notCanon = 0, unknown = 0, badCount = 0, shortKey = 0;
            String exCanon = null, exUnknown = null;
            for (int i = 0; i < kw.size(); i++) {
                String k = kw.key(i);
                if (!k.equals(lang.canonical(k))) { notCanon++; if (exCanon == null) exCanon = k; }
                if (k.length() < 2) shortKey++;
                String[] es = kw.emojis(i);
                if (es.length < 1 || es.length > 3) badCount++;
                for (String e : es) if (!known.contains(e)) { unknown++; if (exUnknown == null) exUnknown = k + " " + e; }
            }
            expect(notCanon == 0, f[0] + ": har kalit canonical ko'rinishda (" + notCanon + ", masalan " + exCanon + ")");
            expect(unknown == 0, f[0] + ": har emoji emoji.txt da (" + unknown + ", masalan " + exUnknown + ")");
            expect(badCount == 0 && shortKey == 0, f[0] + ": har kalitda 1–3 emoji, kalit ≥ 2 belgi");
            int rude = 0;
            for (int i = 0; i < kw.size(); i++) for (String e : kw.emojis(i)) if ("🖕".equals(e)) rude++;
            expect(rude == 0, f[0] + ": nomaqbul ishora (🖕) taklif qilinmaydi");
        }

        // --- 4. Asosiy kalitlar
        EmojiKeywords uz = load("emoji_kw_uz.txt");
        expect("❤️".equals(first(uz, "yurak")), "yurak → ❤️ (" + first(uz, "yurak") + ")");
        expect("🙏".equals(first(uz, "rahmat")), "rahmat → 🙏 (" + first(uz, "rahmat") + ")");
        expect("😂".equals(first(uz, "haha")), "haha → 😂 (" + first(uz, "haha") + ")");
        expect("🎉".equals(first(uz, "tabriklayman")), "tabriklayman → 🎉");
        expect("🎂".equals(first(uz, "tuğilgan")), "tuğilgan → 🎂");
        expect("🍵".equals(first(uz, "çoy")), "çoy → 🍵");
        expect("🇺🇿".equals(first(uz, "özbekiston")), "özbekiston → 🇺🇿");
        expect(uz.lookup("yurak", 3, null, null).length == 3, "yurak — 3 ta emoji");
        expect(uz.lookup("yurak", 1, null, null).length == 1, "n = 1 — bitta");
        expect(uz.lookup("yurak", 0, null, null).length == 0, "n = 0 — bo'sh");
        // Kalit yo'q
        expect(uz.lookup("qwrtzx", 3, null, null).length == 0, "kalit yo'q — bo'sh massiv");
        expect(uz.lookup("", 3, null, null).length == 0 && uz.lookup(null, 3, null, null).length == 0, "bo'sh/null kalit — bo'sh");

        // --- 5. Eski alifbo va katta harf: canonical bir xil kalitga olib keladi
        expect(Lang.UZ.canonical("o'pdim").equals("öpdim") && first(uz, Lang.UZ.canonical("o'pdim")) != null, "o'pdim → öpdim kaliti topiladi");
        expect(first(uz, Lang.UZ.canonical("O'PDIM")) != null, "O'PDIM (katta harf) ham topiladi");
        expect("🎂".equals(first(uz, Lang.UZ.canonical("tug'ilgan"))), "tug'ilgan (eski alifbo) → 🎂");
        expect("🎂".equals(first(uz, Lang.UZ.canonical("Tugʻilgan"))), "Tugʻilgan (ʻ U+02BB) → 🎂");
        expect("🍵".equals(first(uz, Lang.UZ.canonical("CHOY"))), "CHOY → 🍵");

        // --- 8. Oxirgi emojilar ustun, filtr yashirgani o'tkazib yuboriladi
        expect("💙".equals(uz.lookup("yurak", 3, null, Collections.singletonList("💙"))[0]), "recents [💙] → yurak: 💙 birinchi");
        expect("💖".equals(uz.lookup("yurak", 3, null, Arrays.asList("💖", "💙"))[0]), "recents tartibi: eng yangisi birinchi");
        expect("❤️".equals(uz.lookup("yurak", 3, null, Collections.singletonList("🐱"))[0]), "recents da kalitga tegishli emoji yo'q — o'zgarmaydi");
        EmojiData.Filter noRed = new EmojiData.Filter() {
            @Override public boolean show(String e) { return !"❤️".equals(e); }
        };
        expect(!"❤️".equals(uz.lookup("yurak", 3, noRed, null)[0]) && uz.lookup("yurak", 3, noRed, null).length == 2,
                "filtr ❤️ ni rad etsa — keyingisi");
        EmojiData.Filter none = new EmojiData.Filter() {
            @Override public boolean show(String e) { return false; }
        };
        expect(uz.lookup("yurak", 3, none, null).length == 0, "filtr hammasini yashirsa — bo'sh");
        expect(uz.lookup("yurak", 3, noRed, Collections.singletonList("❤️"))[0] != null
                && !"❤️".equals(uz.lookup("yurak", 3, noRed, Collections.singletonList("❤️"))[0]), "recents da bo'lsa ham filtr ustun");

        // --- Tartibsiz/buzilgan fayl: qidiruv buzilmaydi
        EmojiKeywords bad = EmojiKeywords.load(text("# sarlavha\nb\t😀\na\t😃\nc\t😄\n\nbuzuq\nd\t\n"));
        expect(bad.size() == 2 && first(bad, "b") != null && first(bad, "c") != null && first(bad, "a") == null,
                "tartibsiz/buzuq qatorlar tashlanadi (" + bad.size() + ")");

        // --- 12. LanguagePack: load — emoji jadvali bor; loadLight — yo'q; fayl yo'q — null, qolganlari ishlaydi
        LanguagePack uzPack = LanguagePack.load(Lang.UZ, disk);
        expect(uzPack.emojiKw != null && uzPack.emojiKw.size() == uz.size(), "load: uz emoji jadvali yuklandi");
        expect(LanguagePack.loadLight(Lang.UZ, disk).emojiKw == null, "loadLight: emoji jadvali yuklanmaydi");
        LanguagePack.Opener noEmoji = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException {
                if (name.startsWith("emoji_kw")) throw new IOException("yo'q");
                return new FileInputStream(new File(assets, name));
            }
        };
        LanguagePack withoutKw = LanguagePack.load(Lang.UZ, noEmoji);
        expect(withoutKw.emojiKw == null && withoutKw.usable() && withoutKw.block != null && withoutKw.ngrams != null,
                "emoji fayli yo'q — null, lug'at/n-gram/filtr ishlaydi");
        expect(Lang.UZ_CYRL.emojiKw.equals(Lang.UZ.emojiKw), "uzc uz faylini ishlatadi");
        Predictor noKw = predictor(withoutKw);
        expect(emojiFor(noKw, "rahmat") == null, "emojiKw null — emoji taklifi yo'q");

        // --- 9. emojiFor: so'z yozilayotganda, bitta bo'sh joydan keyin; 2 bo'sh joy, vergul — yo'q
        Predictor pu = predictor(uzPack);
        expect("🙏".equals(emojiFor(pu, "Katta Rahmat ")), "Rahmat (bosh harf) + bo'sh joy → 🙏");
        expect("🎉".equals(emojiFor(pu, "tabriklayman")), "yozilayotgan tabriklayman (davomi yo'q) → 🎉 (" + emojiFor(pu, "tabriklayman") + ")");
        expect(emojiFor(pu, "yu") == null, "prefiks yu (kalit emas) → null");
        expect(emojiFor(pu, "y") == null, "1 harf → null");
        expect("❤️".equals(emojiFor(pu, "yurak ")), "\"yurak \" (bitta bo'sh joy) → ❤️");
        expect(emojiFor(pu, "yurak  ") == null, "\"yurak  \" (2 bo'sh joy) → null");
        expect(emojiFor(pu, "yurak, ") == null, "\"yurak, \" → null");
        expect(emojiFor(pu, "yurak. ") == null, "\"yurak. \" → null");
        expect(emojiFor(pu, "") == null && emojiFor(pu, " ") == null, "bo'sh matn → null");
        expect("😘".equals(emojiFor(pu, "o'pdim ")), "o'pdim (eski alifbo) → 😘");
        expect("🎂".equals(emojiFor(pu, "tug'ilgan ")), "tug'ilgan + bo'sh joy → 🎂");
        expect("🎂".equals(emojiFor(pu, "TUGʻILGAN ")), "TUGʻILGAN → 🎂");
        pu.emojiRecents = Collections.singletonList("💙");
        expect("💙".equals(emojiFor(pu, "yurak ")), "emojiFor recents [💙] → 💙");
        pu.emojiRecents = null;
        pu.emojiFilter = none;
        expect(emojiFor(pu, "yurak ") == null, "emojiFor: filtr hammasini yashirsa → null");
        pu.emojiFilter = null;

        // --- 10. Qo'pol so'z (blocklist xeshi bor) → emoji yo'q; yashirilgan so'z ham
        Predictor rudePr = predictor(uzPack);
        rudePr.block = Blocklist.load(text("e " + Blocklist.hash("rahmat") + "\n"), Lang.UZ);
        expect(emojiFor(rudePr, "rahmat") == null && emojiFor(rudePr, "Rahmat ") == null, "blocklistdagi so'z → null");
        rudePr.blockRude = false;
        expect("🙏".equals(emojiFor(rudePr, "rahmat")), "filtr o'chiq (sozlama) — emoji bor");
        expect(Blocklist.load(text(""), Lang.UZ) != null, "bo'sh blocklist yuklanadi");

        // --- 6. Ўзбекча, Русский, English
        LanguagePack uzcPack = LanguagePack.load(Lang.UZ_CYRL, disk);
        Predictor pc = predictor(uzcPack);
        expect(uzcPack.emojiKw != null, "uzc: emoji jadvali (uz fayli) yuklandi");
        expect("🙏".equals(emojiFor(pc, "раҳмат ")), "uzc: раҳмат → 🙏 (" + emojiFor(pc, "раҳмат ") + ")");
        expect("🎂".equals(emojiFor(pc, "туғилган ")), "uzc: туғилган → 🎂");
        expect("🍵".equals(emojiFor(pc, "Чой ")), "uzc: Чой → 🍵");
        LanguagePack ruPack = LanguagePack.load(Lang.RU, disk);
        Predictor pr = predictor(ruPack);
        expect("🙏".equals(emojiFor(pr, "спасибо ")), "ru: спасибо → 🙏 (" + emojiFor(pr, "спасибо ") + ")");
        expect("🙏".equals(emojiFor(pr, "Спасибо ")), "ru: Спасибо + bo'sh joy → 🙏");
        expect("❤️".equals(emojiFor(pr, "люблю ")), "ru: люблю → ❤️");
        LanguagePack enPack = LanguagePack.load(Lang.EN, disk);
        Predictor pe = predictor(enPack);
        expect("🔥".equals(emojiFor(pe, "fire ")), "en: fire → 🔥 (" + emojiFor(pe, "fire ") + ")");
        expect("🙏".equals(emojiFor(pe, "Thanks ")), "en: Thanks → 🙏");
        expect(emojiFor(pe, "the ") == null && emojiFor(pe, "and") == null, "en: the/and → null");

        // --- 7. Umumiy so'zlar: uz lug'atining eng chastotali 200 so'zidan ≤ 5% emoji oladi
        for (String[] f : files) {
            Lang lang = Lang.byId(f[1]);
            LanguagePack p = f[1].equals("uz") ? uzPack : f[1].equals("ru") ? ruPack : enPack;
            Predictor pp = predictor(p);
            List<long[]> rows = new ArrayList<>();
            final List<String> ws = new ArrayList<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(new File(assets, lang.words)), "UTF-8"))) {
                String line;
                while ((line = r.readLine()) != null) {
                    int t = line.indexOf('\t');
                    if (t <= 0) continue;
                    rows.add(new long[]{Long.parseLong(line.substring(t + 1).trim()), ws.size()});
                    ws.add(line.substring(0, t));
                }
            }
            Collections.sort(rows, new java.util.Comparator<long[]>() {
                @Override public int compare(long[] x, long[] y) { return Long.compare(y[0], x[0]); }
            });
            int hits = 0;
            StringBuilder ex = new StringBuilder();
            for (int i = 0; i < 200 && i < rows.size(); i++) {
                String w = ws.get((int) rows.get(i)[1]);
                if (emojiFor(pp, w + " ") != null) { hits++; ex.append(w).append(' '); }
            }
            // 1.8.0 (D-051): chat leksikasi qo'lda emoji berilgan so'zlarni (salom, tuğilgan) top-200 ga ko'tardi — 5% → 6%
            expect(hits <= 12, f[1] + ": top-200 so'zdan ≤ 6% emoji oladi (" + hits + ": " + ex + ")");
            if (f[1].equals("uz")) {
                for (String w : new String[]{"va", "bu", "men", "yuz", "bir", "bilan", "uçun", "ham"})
                    expect(emojiFor(pp, w) == null && emojiFor(pp, w + " ") == null, "uz: umumiy so'z \"" + w + "\" → null");
                System.out.println("  uz top-200 da emoji: " + hits + " (" + ex.toString().trim() + ")");
            }
        }

        // --- Qabul mezoni: qo'lda tanlangan 40 ta uz so'z (qo'shimcha ro'yxatda yo'q — faqat CLDR) — top-1 ≥ 85%
        String[][] accept = {
            {"olov", "🔥"}, {"it", "🐶 🐕"}, {"muşuk", "🐈 🐱"}, {"baliq", "🐟"}, {"oy", "🌙"}, {"yulduz", "⭐ 🌟"},
            {"xat", "✉️ 💌 📩"}, {"avtobus", "🚌"}, {"poyezd", "🚆 🚂"}, {"samolyot", "✈️"}, {"televizor", "📺"},
            {"kalit", "🔑"}, {"qalam", "✏️"}, {"tun", "🌃 🌙"}, {"şifokor", "🧑‍⚕️ 👨‍⚕️ 👩‍⚕️"}, {"dori", "💊"},
            {"dunyo", "🌍 🌎 🌏 🗺️"}, {"pivo", "🍺"}, {"sut", "🥛"}, {"ot", "🐎 🐴"}, {"sigir", "🐄 🐮"}, {"tovuq", "🐔"},
            {"limon", "🍋"}, {"banan", "🍌"}, {"pomidor", "🍅"}, {"bulut", "☁️"}, {"kamalak", "🌈"}, {"dengiz", "🌊"},
            {"toğ", "⛰️ 🏔️"}, {"daraxt", "🌳"}, {"gitara", "🎸"}, {"kamera", "📷"}, {"velosiped", "🚲"},
            {"tabassum", "😊 😄 🙂"}, {"ibodat", "🙏"}, {"ilon", "🐍"}, {"asal", "🍯"}, {"tulki", "🦊"},
            {"kapalak", "🦋"}, {"bayroq", "🚩 🏳️"},
        };
        int good = 0;
        StringBuilder miss = new StringBuilder();
        for (String[] t : accept) {
            String e = emojiFor(pu, t[0] + " ");
            if (e != null && Arrays.asList(t[1].split(" ")).contains(e)) good++;
            else miss.append(t[0]).append('→').append(e).append(' ');
        }
        expect(accept.length == 40 && good * 100 >= 85 * accept.length, "40 ta uz so'z: top-1 ≥ 85% (" + good + "/40; xato: " + miss + ")");
        System.out.println("  qabul: " + good + "/40 mos; mos emas: " + miss.toString().trim());

        // --- Yozish paytida: qisqa kalit (it, oh) va davomi ko'p ishlatiladigan so'z — faqat so'z tugagach (linguist, 2026-10-26)
        expect(emojiFor(pu, "it") == null && "🐶".equals(emojiFor(pu, "it ")), "it: yozilayotganda null, bo'sh joydan keyin 🐶");
        expect(emojiFor(pu, "oh") == null, "oh: yozilayotganda null (< 4 harf)");
        expect(emojiFor(pu, "kör") == null && emojiFor(pu, "kör ") == null, "kör (kördim boshi) — o'chirilgan kalit");
        Predictor noDict = predictor(uzPack);
        noDict.dict = null;
        expect(emojiFor(noDict, "tabriklayman") == null && "🎉".equals(emojiFor(noDict, "tabriklayman ")),
                "lug'at yo'q — yozish paytida emoji yo'q, bo'sh joydan keyin bor");

        // --- Qabul mezoni (linguist): uz top-3000 so'zdan emoji ≤ 6%; top-1000 da yozish paytida chiqib-yo'qolish ≤ 20
        {
            List<long[]> rows = new ArrayList<>();
            List<String> ws = new ArrayList<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(new File(assets, "uz_words.txt")), "UTF-8"))) {
                String line;
                while ((line = r.readLine()) != null) {
                    int t = line.indexOf('\t');
                    if (t <= 0) continue;
                    rows.add(new long[]{Long.parseLong(line.substring(t + 1).trim()), ws.size()});
                    ws.add(line.substring(0, t));
                }
            }
            Collections.sort(rows, new java.util.Comparator<long[]>() {
                @Override public int compare(long[] x, long[] y) { return Long.compare(y[0], x[0]); }
            });
            int hits3000 = 0, flicker = 0;
            StringBuilder fex = new StringBuilder();
            for (int i = 0; i < 3000 && i < rows.size(); i++) {
                String w = ws.get((int) rows.get(i)[1]);
                if (emojiFor(pu, w + " ") != null) hits3000++;
                if (i >= 1000) continue;
                for (int n = 2; n < w.length(); n++)
                    if (emojiFor(pu, w.substring(0, n)) != null) {
                        flicker++;
                        if (fex.length() < 200) fex.append(w).append(':').append(w, 0, n).append(' ');
                    }
            }
            // 1.8.0 (D-051): yangi 14 tasi — qo'lda ro'yxatdagi chat so'zlari (qalaysan, xöp, okey, inşaalloh, jonim…) — 6% → 7%
            expect(hits3000 * 100 <= 7 * 3000, "uz top-3000: emoji ≤ 7% ("+ hits3000 + " = " + String.format("%.1f%%", hits3000 / 30.0) + ")");
            expect(flicker <= 20, "uz top-1000: yozish paytida chiqib-yo'qolish ≤ 20 (" + flicker + ": " + fex + ")");
            System.out.printf("  uz top-3000 da emoji: %d (%.1f%%), top-1000 chiqib-yo'qolish: %d (%s)%n", hits3000, hits3000 / 30.0, flicker, fex.toString().trim());
        }

        // --- Linguist ro'yxati: o'chirilgan kalitlar, almashtirilgan birinchi emoji, olib tashlangan emojilar
        String[] removed = {"kör", "top", "er", "kir", "man", "lotin", "tan", "uşlab", "köriş", "oçiq", "oç", "böliş", "hayot",
                "ma'lumot", "maxsus", "turiş", "tik", "töq", "oyi", "böş", "guruh", "tabiiy", "içki", "mariya", "ölim", "ölgan",
                "dafn", "q'işt", "q'iştin", "intellegent", "ingalatsiya", "noutbook", "ninza", "jaxl", "hafa", "kxanda", "til", "olma"};
        for (String k : removed) expect(uz.lookup(k, 3, null, null).length == 0, "o'chirilgan kalit: " + k);
        expect(emojiFor(pu, "Mariya ") == null && emojiFor(pu, "q'işt ") == null, "Mariya, q'işt (bo'sh joydan keyin) → null");
        String[][] firstIs = {
            {"it", "🐶"}, {"xat", "✉️"}, {"dori", "💊"}, {"dengiz", "🌊"}, {"bayroq", "🚩"}, {"boy", "💰"}, {"yoğ", "🧈"},
            {"din", "🕌"}, {"noqulay", "😬"}, {"xavotirda", "😟"}, {"töliq", "💯"}, {"xotin", "👩"}, {"baxtsiz", "😔"},
            {"zerikarli", "🥱"}, {"gol", "⚽"}, {"hmm", "🤔"}, {"çiroq", "💡"}, {"pivo", "🍺"}, {"hazil", "😄"},
            {"doktor", "🧑‍⚕️"}, {"yonğin", "🔥"}, {"bahor", "🌸"}, {"qiş", "❄️"}, {"yoz", "☀️"}, {"osmon", "☁️"},
            {"boğ", "🌳"}, {"baxt", "😊"}, {"oh", "😮"}, {"roziman", "👍"}, {"mamnun", "😊"}, {"jiddiy", "😐"},
            {"tinç", "😌"}, {"askar", "🪖"}, {"erkaklar", "👨"}, {"ayollar", "👩"}, {"xonim", "👩"}, {"qörqinçli", "😱"},
            {"xayrli", "🙏"},
            // qo'shilganlar
            {"ota", "👨"}, {"otajon", "👨"}, {"qizim", "👧"}, {"öğlim", "👦"}, {"kasal", "🤒"}, {"kasalman", "🤒"},
            {"tuzaling", "🙏"}, {"juma", "🕌"}, {"namoz", "🤲"}, {"röza", "🌙"}, {"iftor", "🌙"}, {"hayitingiz", "🌙"},
            {"tabriklar", "🎉"}, {"ofarin", "👏"}, {"balli", "👏"}, {"yaşa", "💪"}, {"qiziq", "🤔"}, {"uyaldim", "🙈"},
            {"kuldirma", "😂"}, {"kuldirding", "😂"}, {"inşaalloh", "🤲"}, {"inşalloh", "🤲"}, {"uxlang", "😴"}, {"sport", "⚽"},
        };
        for (String[] t : firstIs) expect(t[1].equals(first(uz, t[0])), "uz: " + t[0] + " → " + t[1] + " (" + first(uz, t[0]) + ")");
        String[][] dropped = {{"yoğ", "🐖"}, {"töliq", "🫃"}, {"töliq", "🫄"}, {"pivo", "🫚"}, {"hazil", "💩"}, {"xonim", "🥟"},
                {"kostyum", "🧛"}, {"olti", "🔯"}, {"xayrli", "🌞"}};
        for (String[] t : dropped)
            expect(!Arrays.asList(uz.lookup(t[0], 3, null, null)).contains(t[1]), "uz: " + t[0] + " dan " + t[1] + " olib tashlangan");
        EmojiKeywords ruKw = load("emoji_kw_ru.txt"), enKw = load("emoji_kw_en.txt");
        String[][] ruFirst = {{"спокойной", "🌙"}, {"лол", "😂"}, {"ахах", "😂"}, {"жаль", "😔"}, {"пж", "🙏"}, {"елка", "🎄"}};
        for (String[] t : ruFirst) expect(t[1].equals(first(ruKw, t[0])), "ru: " + t[0] + " → " + t[1] + " (" + first(ruKw, t[0]) + ")");
        expect("🎄".equals(emojiFor(pr, "ёлка ")), "ru: ёлка (ё) → 🎄");
        String[][] enFirst = {{"omg", "😱"}, {"wow", "😮"}, {"pls", "🙏"}, {"ty", "🙏"}, {"night", "🌙"}};
        for (String[] t : enFirst) expect(t[1].equals(first(enKw, t[0])), "en: " + t[0] + " → " + t[1] + " (" + first(enKw, t[0]) + ")");

        // --- 13. predict() emojiKw dan qat'i nazar o'zgarmaydi
        String[] probes = {"", "Salom ", "rahmat", "yurak ", "tuğilgan kuning ", "kit", "Men "};
        Predictor plain = new Predictor();
        plain.use(uzPack);
        boolean same = true;
        for (String b : probes) {
            Predictor.Context c = Predictor.context(b);
            if (!Arrays.equals(plain.predict(c, 3), pu.predict(c, 3))) { same = false; System.out.println("  farq: " + b); }
        }
        expect(same, "predict() natijasi emojiKw qo'yilganda ham o'zgarmaydi");

        // --- 11. Tezlik va xotira
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            long t0 = System.nanoTime();
            load("emoji_kw_ru.txt");      // eng katta fayl
            best = Math.min(best, System.nanoTime() - t0);
        }
        expect(best < 40_000_000L, "yuklash < 40 ms (eng katta — ru: " + best / 1000000 + " ms)");
        String[] keys = new String[uz.size()];
        for (int i = 0; i < keys.length; i++) keys[i] = uz.key(i);
        for (int i = 0; i < 20000; i++) uz.lookup(keys[i % keys.length], 1, null, null);   // JIT isinishi
        int N = 200000;
        long t0 = System.nanoTime();
        int found = 0;
        for (int i = 0; i < N; i++) {
            String k = (i & 1) == 0 ? keys[(i * 7919) % keys.length] : "yoq" + (i % 100);
            found += uz.lookup(k, 1, null, Collections.<String>emptyList()).length;
        }
        double perLookup = (System.nanoTime() - t0) / 1e6 / N;
        expect(perLookup < 0.02 && found == N / 2, String.format("lookup o'rtacha < 0.02 ms (%.5f ms)", perLookup));
        long t1 = System.nanoTime();
        for (int i = 0; i < N; i++) pu.emojiFor(Predictor.context(i % 2 == 0 ? "Bugun juda katta rahmat" : "Bugun juda katta kitob "));
        double perEmojiFor = (System.nanoTime() - t1) / 1e6 / N;
        expect(perEmojiFor < 0.3, String.format("emojiFor + context o'rtacha < 0.3 ms (%.5f ms)", perEmojiFor));
        Runtime rt = Runtime.getRuntime();
        for (int i = 0; i < 3; i++) { System.gc(); Thread.sleep(50); }
        long m0 = rt.totalMemory() - rt.freeMemory();
        EmojiKeywords keep = load("emoji_kw_ru.txt");
        for (int i = 0; i < 3; i++) { System.gc(); Thread.sleep(50); }
        long mem = rt.totalMemory() - rt.freeMemory() - m0;
        expect(keep.size() > 0 && mem < 1_500_000L, "xotira < 1.5 MB bitta til (ru: " + mem / 1024 + " KB)");
        System.out.printf("  yuklash %d ms (ru), lookup %.5f ms, emojiFor %.5f ms, xotira %d KB; kalitlar uz/ru/en: %d/%d/%d%n",
                best / 1000000, perLookup, perEmojiFor, mem / 1024, uz.size(), keep.size(), load("emoji_kw_en.txt").size());

        System.out.println("EmojiKeywordsTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
