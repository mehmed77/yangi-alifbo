package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Emoji taklifi (F2) chekka holatlari: assets fayllari formati (BOM, CR, bo'sh joylar, takrorlar, raqamli kalit,
 * stop-so'zlar), bir kalitda bir nechta emoji va oxirgilar tartibi, filtr, tutuq/apostrof turlari, kirill/ru/en,
 * gap boshi va katta harf, kontekst chegaralari (yangi qator, emoji, raqam), onPick yo'naltirishi (EmojiData.isEmoji).
 */
public class EmojiKeywordsEdgeTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static File assets;

    static String readAll(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            byte[] b = new byte[(int) f.length()];
            int off = 0, n;
            while (off < b.length && (n = in.read(b, off, b.length - off)) > 0) off += n;
            return new String(b, 0, off, "UTF-8");
        }
    }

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

    /** Bir nechta emojili birinchi kalit (testlar uchun haqiqiy ma'lumotdan). */
    static int firstMulti(EmojiKeywords kw, int min) {
        for (int i = 0; i < kw.size(); i++) if (kw.emojis(i).length >= min) return i;
        return -1;
    }

    public static void main(String[] a) throws Exception {
        assets = new File(a[0]);
        LanguagePack.Opener disk = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };

        // ---------- 1. Assets fayllari formati (xom matn — load tashlab yuboradigan qatorlarni ham ko'rish uchun)
        String[][] files = {{"emoji_kw_uz.txt", "uz"}, {"emoji_kw_ru.txt", "ru"}, {"emoji_kw_en.txt", "en"}};
        for (String[] f : files) {
            String all = readAll(new File(assets, f[0]));
            expect(!all.isEmpty() && all.charAt(0) != 0xFEFF, f[0] + ": BOM yo'q");
            // Git autocrlf=true bo'lgan Windows nusxasida fayl CRLF bilan chiqadi (indeksda LF) — readLine \r ni olib
            // tashlaydi, shuning uchun CRLF zararsiz; faqat yolg'iz \r (qator ichida) xato
            all = all.replace("\r\n", "\n");
            expect(all.indexOf('\r') < 0, f[0] + ": yolg'iz CR yo'q");
            expect(all.endsWith("\n"), f[0] + ": oxirgi qator \\n bilan tugaydi");
            String[] lines = all.split("\n", -1);
            expect(lines[0].startsWith("#") && lines[0].contains("Unicode License v3") && lines[0].contains("sha256")
                    && lines[0].contains("CLDR"), f[0] + ": sarlavhada manba, litsenziya, sha256 (atributsiya)");
            int badTab = 0, spaces = 0, dupEmoji = 0, digitKey = 0, upperKey = 0, emptyLines = 0, notEmoji = 0, spaceInKey = 0;
            String exBad = null;
            Set<String> keys = new HashSet<>();
            int dupKeys = 0, comments = 0;
            for (int i = 0; i < lines.length; i++) {
                String l = lines[i];
                if (l.isEmpty()) { if (i != lines.length - 1) emptyLines++; continue; }
                if (l.charAt(0) == '#') { comments++; continue; }
                int t = l.indexOf('\t');
                if (t <= 0 || l.indexOf('\t', t + 1) >= 0) { badTab++; if (exBad == null) exBad = l; continue; }
                String k = l.substring(0, t), v = l.substring(t + 1);
                if (!keys.add(k)) dupKeys++;
                if (k.trim().length() != k.length() || v.trim().length() != v.length() || v.contains("  ") || v.isEmpty()) {
                    spaces++; if (exBad == null) exBad = l;
                }
                if (k.indexOf(' ') >= 0) spaceInKey++;
                for (int j = 0; j < k.length(); j++) {
                    char c = k.charAt(j);
                    if (Character.isDigit(c)) { digitKey++; break; }
                }
                if (!k.equals(k.toLowerCase(java.util.Locale.ROOT))) upperKey++;
                String[] es = v.split(" ");
                if (new HashSet<>(Arrays.asList(es)).size() != es.length) { dupEmoji++; if (exBad == null) exBad = l; }
                // Har emoji onPick'da emoji deb taniladi (aks holda so'z sifatida o'rganilib qolardi)
                for (String e : es) if (!EmojiData.isEmoji(e)) { notEmoji++; if (exBad == null) exBad = l; }
            }
            expect(comments == 1, f[0] + ": faqat bitta izoh qatori — sarlavha (" + comments + ")");
            expect(emptyLines == 0, f[0] + ": o'rtada bo'sh qator yo'q (" + emptyLines + ")");
            expect(badTab == 0, f[0] + ": har qatorda aynan bitta TAB (" + badTab + ", masalan " + exBad + ")");
            expect(spaces == 0, f[0] + ": ortiqcha/ikki bo'sh joy yo'q (" + spaces + ")");
            expect(dupKeys == 0, f[0] + ": takror kalit yo'q (" + dupKeys + ")");
            expect(dupEmoji == 0, f[0] + ": bitta qatorda takror emoji yo'q (" + dupEmoji + ")");
            expect(digitKey == 0, f[0] + ": raqamli kalit yo'q (" + digitKey + ")");
            expect(spaceInKey == 0, f[0] + ": kalit bitta so'z (bo'sh joysiz)");
            expect(upperKey == 0, f[0] + ": kalitlar kichik harfda (" + upperKey + ")");
            expect(notEmoji == 0, f[0] + ": har emoji EmojiData.isEmoji → onPick pickEmoji'ga boradi (" + notEmoji + ", " + exBad + ")");
        }

        // ---------- 2. Lug'at so'zlari hech qachon emoji deb tanilmaydi (aks holda oddiy taklif pickEmoji'ga ketadi)
        for (Lang lang : Lang.ALL) {
            int bad = 0;
            String ex = null;
            try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                    new FileInputStream(new File(assets, lang.words)), "UTF-8"))) {
                String line;
                while ((line = r.readLine()) != null) {
                    int t = line.indexOf('\t');
                    String w = t > 0 ? line.substring(0, t) : line;
                    if (!w.isEmpty() && EmojiData.isEmoji(w)) { bad++; if (ex == null) ex = w; }
                }
            }
            expect(bad == 0, lang.id + ": lug'at so'zlari isEmoji emas (" + bad + ", masalan " + ex + ")");
        }
        // Takliflarda uchraydigan tinish/ko'rinishlar: tutuqli so'z, tipografik apostrof, raqam, NumberWords bo'shlig'i
        for (String w : new String[]{"maʼno", "ma’no", "it’s", "1", "12", "1 250", "-", "№5", "ʼ"})
            expect(!EmojiData.isEmoji(w), "isEmoji(\"" + w + "\") = false");
        for (String e : new String[]{"❤️", "🙏", "🇺🇿", "#️⃣", "©️", "👨‍👩‍👧"})
            expect(EmojiData.isEmoji(e), "isEmoji(" + e + ") = true");

        EmojiKeywords uz = load("emoji_kw_uz.txt");

        // ---------- 3. Stop-so'zlar va umumiy kalitlar (spetsifikatsiya: tashlanadi)
        for (String w : new String[]{"va", "bu", "ha", "yöq", "bir", "uçun", "bilan", "ham", "yuz", "qöl", "odam", "belgi"})
            expect(first(uz, w) == null, "uz: stop/umumiy kalit \"" + w + "\" yo'q");

        // ---------- 4. Bir kalitda bir nechta emoji: tartib, n, oxirgilar
        int mi = firstMulti(uz, 3);
        expect(mi >= 0, "uz: 3 emojili kalit bor");
        String mk = uz.key(mi);
        String[] me = uz.emojis(mi);
        expect(Arrays.equals(uz.lookup(mk, 3, null, null), me), mk + ": recents yo'q — fayl tartibi");
        expect(Arrays.equals(uz.lookup(mk, 9, null, null), me), mk + ": n > mavjud — hammasi, ortiqcha yo'q");
        expect(Arrays.equals(uz.lookup(mk, 3, null, Collections.<String>emptyList()), me), mk + ": bo'sh recents — fayl tartibi");
        // recents: oxirgisi (3-chi) birinchi, keyin 2-chi — qolgani fayl tartibida
        String[] r1 = uz.lookup(mk, 3, null, Arrays.asList(me[2], me[1]));
        expect(r1.length == 3 && r1[0].equals(me[2]) && r1[1].equals(me[1]) && r1[2].equals(me[0]),
                mk + ": recents [3, 2] → 3, 2, 1 (" + Arrays.toString(r1) + ")");
        // recents takrorlansa — natijada takror yo'q
        String[] r2 = uz.lookup(mk, 3, null, Arrays.asList(me[1], me[1], "🐱", me[1]));
        expect(r2.length == 3 && new HashSet<>(Arrays.asList(r2)).size() == 3 && r2[0].equals(me[1]), mk + ": takror recents — takrorsiz");
        // recents'dagi emoji filtr bilan yashirin — o'tkazib yuboriladi, keyingi recents ustun
        final String hide = me[2];
        EmojiData.Filter noHide = new EmojiData.Filter() { @Override public boolean show(String e) { return !hide.equals(e); } };
        String[] r3 = uz.lookup(mk, 3, noHide, Arrays.asList(me[2], me[1]));
        expect(r3.length == 2 && r3[0].equals(me[1]) && r3[1].equals(me[0]), mk + ": recents + filtr (" + Arrays.toString(r3) + ")");
        expect(uz.lookup(mk, 1, noHide, Collections.singletonList(me[2]))[0].equals(me[0]), mk + ": n=1, recents yashirin → fayl birinchisi");
        // Boshqa kalitning emojisi recents'da — bu kalitga ta'sir qilmaydi
        expect("🙏".equals(uz.lookup("rahmat", 1, null, Arrays.asList("💙", "🐱"))[0]), "boshqa kalitning recents emojisi rahmat'ga ta'sir qilmaydi");
        // Bo'sh qatorga yaqin: bitta emojili kalit — recents'da boshqa emoji bo'lsa ham o'sha bitta
        int si = -1;
        for (int i = 0; i < uz.size(); i++) if (uz.emojis(i).length == 1) { si = i; break; }
        expect(si >= 0 && uz.lookup(uz.key(si), 3, null, Arrays.asList("💙", "🐱")).length == 1, "bitta emojili kalit — bitta natija");

        // ---------- 5. emojiFor: tutuq va apostrof turlari, katta harf, gap boshi
        LanguagePack uzPack = LanguagePack.load(Lang.UZ, disk);
        Predictor pu = predictor(uzPack);
        // "ma'lumot" linguist bo'yicha kalitlardan olib tashlangan — tutuqli kalit sifatida "a'zo"; yozish paytidagi qoida
        // (kalit ≥ 4 harf va davomlari kam) sababli tekshiruv so'z tugagach — bo'sh joy bilan
        String malumot = first(uz, "a'zo");
        expect(malumot != null, "uz: a'zo kaliti bor (" + malumot + ")");
        for (String w : new String[]{"a'zo ", "aʼzo ", "a’zo ", "a`zo ", "AʼZO ", "Aʼzo "})
            expect(malumot != null && malumot.equals(emojiFor(pu, w)), "tutuq turi: \"" + w + "\" → " + malumot + " (" + emojiFor(pu, w) + ")");
        expect(emojiFor(pu, "ma'lumot ") == null, "ma'lumot — linguist bo'yicha emoji yo'q");
        pu.tutuq = true;     // tutuq sozlamasi faqat ko'rinish — emoji natijasi o'zgarmaydi
        expect(malumot != null && malumot.equals(emojiFor(pu, "aʼzo ")), "tutuq sozlamasi yoqiq — natija o'zgarmaydi");
        pu.tutuq = false;
        // So'z chetidagi apostrof: kalit qirqilgan so'z bo'yicha
        expect("❤️".equals(emojiFor(pu, "yurak'")), "yurak' (oxirida apostrof) → ❤️ (" + emojiFor(pu, "yurak'") + ")");
        // Gap boshi, katta harf, butun bosh harf
        for (String b : new String[]{"Rahmat", "RAHMAT", "Salom. Rahmat", "Salom! Rahmat ", "Salom?\nRahmat", "rAhMaT"})
            expect("🙏".equals(emojiFor(pu, b)), "gap boshi/katta harf: \"" + b.replace("\n", "\\n") + "\" → 🙏 (" + emojiFor(pu, b) + ")");
        // Shift yoqiq bo'lsa ham emoji bir xil (predict katta harf qiladi, emojiFor — yo'q)
        Predictor.Context cs = Predictor.context("Rahmat");
        pu.predict(cs, 3, true);
        expect("🙏".equals(pu.emojiFor(cs)), "shift yoqiq predict'dan keyin ham 🙏");

        // ---------- 6. Kontekst chegaralari: aynan "so'z + bitta bo'sh joy"
        expect(emojiFor(pu, "yurak\n") == null, "\"yurak\\n\" (yangi qator) → null");
        expect(emojiFor(pu, "yurak\t") == null, "\"yurak\\t\" → null");
        expect(emojiFor(pu, "yurak ") == null, "\"yurak\\u00A0\" (bo'linmas bo'sh joy) → null");
        expect(emojiFor(pu, "yurak ❤️") == null, "emoji tanlangandan keyin (\"yurak ❤️\") — qayta taklif yo'q");
        expect(emojiFor(pu, "yurak ❤️ ") == null, "\"yurak ❤️ \" → null (oldingi belgi emoji)");
        expect(emojiFor(pu, "yurak2") == null && emojiFor(pu, "yurak2 ") == null, "raqam bilan tugagan so'z → null");
        expect(emojiFor(pu, "yurak) ") == null && emojiFor(pu, "\"yurak\" ") == null, "qavs/qo'shtirnoqdan keyin → null");
        expect("❤️".equals(emojiFor(pu, "Mening yurak")), "gap ichidagi prefiks → ❤️");
        if (first(uz, "yuraklar") == null) expect(emojiFor(pu, "yuraklar") == null, "yuraklar — kalit emas → null (qo'shimcha bilan moslik yo'q)");
        expect(emojiFor(pu, "yura") == null, "kalitning boshi (yura) → null — faqat aynan moslik");
        // Faqat apostroflardan iborat yoki 1 harfli so'z
        expect(emojiFor(pu, "'") == null && emojiFor(pu, "ʼʼ ") == null && emojiFor(pu, "o' ") == null, "apostrof/1 harf → null");
        // 100 belgilik oyna: uzun matn oxiridagi so'z ham ishlaydi
        StringBuilder longText = new StringBuilder();
        while (longText.length() < 200) longText.append("bugun havo juda yaxşi ");
        expect("🙏".equals(emojiFor(pu, longText + "rahmat")), "uzun matn oxirida rahmat → 🙏");
        String tail = (longText + "rahmat");
        expect("🙏".equals(emojiFor(pu, tail.substring(tail.length() - Predictor.WINDOW))), "WINDOW (100) bilan kesilgan matn → 🙏");

        // ---------- 7. Filtr hammasini yashirsa — null (updateSuggestions 3-o'rinni almashtirmaydi)
        EmojiData.Filter none = new EmojiData.Filter() { @Override public boolean show(String e) { return false; } };
        pu.emojiFilter = none;
        pu.emojiRecents = Collections.singletonList("❤️");
        expect(emojiFor(pu, "yurak") == null && emojiFor(pu, "rahmat ") == null, "filtr hammasini yashirsa (recents bilan ham) → null");
        pu.emojiFilter = null;
        pu.emojiRecents = null;

        // ---------- 8. Kirill (uzc), ru, en chekkalari
        LanguagePack uzcPack = LanguagePack.load(Lang.UZ_CYRL, disk);
        Predictor pc = predictor(uzcPack);
        expect("🙏".equals(emojiFor(pc, "РАҲМАТ")), "uzc: РАҲМАТ (bosh harf) → 🙏");
        expect("🙏".equals(emojiFor(pc, "Салом. Раҳмат ")), "uzc: gap boshi + bo'sh joy → 🙏");
        expect(malumot != null && malumot.equals(emojiFor(pc, "аъзо ")), "uzc: аъзо (ъ → tutuq) → " + malumot + " (" + emojiFor(pc, "аъзо ") + ")");
        expect("❤️".equals(emojiFor(pc, "юрак")), "uzc: юрак → ❤️ (" + emojiFor(pc, "юрак") + ")");
        expect(emojiFor(pc, "ва") == null && emojiFor(pc, "бу ") == null, "uzc: ва/бу → null");
        // Lotin so'z kirill tilida ham: Transliterator lotinni o'zgartirmaydi (aralash yozuv)
        expect("🙏".equals(emojiFor(pc, "rahmat")), "uzc: lotin rahmat → 🙏 (aralash yozuv) (" + emojiFor(pc, "rahmat") + ")");
        // Kirill so'z o'zbek lotin tilida — kalit kirill emas, emoji yo'q (spetsifikatsiya: faqat uzc o'giradi)
        expect(emojiFor(pu, "раҳмат") == null, "uz (lotin) tilida kirill раҳмат → null");

        LanguagePack ruPack = LanguagePack.load(Lang.RU, disk);
        Predictor pr = predictor(ruPack);
        expect("🙏".equals(emojiFor(pr, "СПАСИБО")), "ru: СПАСИБО → 🙏");
        EmojiKeywords ru = load("emoji_kw_ru.txt");
        // ё → е (Suggester.norm): ёлка/ёж kabi kalitlar ё bilan ham topiladi
        String yolka = first(ru, "елка");
        if (yolka != null) expect(yolka.equals(emojiFor(pr, "ёлка")), "ru: ёлка → " + yolka + " (ё = е)");
        String ezh = first(ru, "еж");
        if (ezh != null) expect(ezh.equals(emojiFor(pr, "Ёж ")), "ru: Ёж → " + ezh);
        expect(yolka != null || ezh != null, "ru: ё bilan tekshiriladigan kalit bor");
        expect(emojiFor(pr, "и") == null && emojiFor(pr, "не ") == null && emojiFor(pr, "это") == null, "ru: и/не/это → null");

        LanguagePack enPack = LanguagePack.load(Lang.EN, disk);
        Predictor pe = predictor(enPack);
        EmojiKeywords en = load("emoji_kw_en.txt");
        String oclock = first(en, "o'clock");
        expect(oclock != null && oclock.equals(emojiFor(pe, "o’clock")), "en: o’clock (U+2019) → " + oclock + " (" + emojiFor(pe, "o’clock") + ")");
        expect(oclock != null && oclock.equals(emojiFor(pe, "O'CLOCK ")), "en: O'CLOCK + bo'sh joy → " + oclock);
        expect("🔥".equals(emojiFor(pe, "FIRE")) && "🔥".equals(emojiFor(pe, "Hi. Fire ")), "en: FIRE / gap boshi Fire → 🔥");
        expect(emojiFor(pe, "a") == null && emojiFor(pe, "I ") == null && emojiFor(pe, "is") == null, "en: a/I/is → null");
        // en paketida o'zbekcha so'z — en jadvalida yo'q (tillar aralashmaydi)
        if (first(en, "rahmat") == null) expect(emojiFor(pe, "rahmat") == null, "en: o'zbekcha rahmat en jadvalida yo'q → null");

        // ---------- 9. predict() ro'yxati emoji bilan aralashmaydi: hech bir oddiy taklif isEmoji emas
        int emojiInPredict = 0;
        Predictor[] all = {pu, pc, pr, pe};
        String[][] probes = {{"", "Salom ", "rahmat", "yurak ", "kit", "Men ", "o'"}, {"", "Салом ", "раҳ", "юрак "},
                {"", "Привет ", "спас", "я "}, {"", "Hello ", "fir", "I "}};
        for (int i = 0; i < all.length; i++)
            for (String b : probes[i])
                for (String s : all[i].predict(Predictor.context(b), 3))
                    if (s != null && EmojiData.isEmoji(s)) emojiInPredict++;
        expect(emojiInPredict == 0, "predict() hech qachon emoji qaytarmaydi (" + emojiInPredict + ")");

        // ---------- 10. Tezlik: eng yomon holat (uzun so'z, kirill o'girish) — emojiFor < 0.3 ms
        String[] worst = {"раҳматларингиздан", "маълумотларимизни ", "yuraklarimizdagilar"};
        for (int i = 0; i < 20000; i++) pc.emojiFor(Predictor.context(worst[i % 3]));
        int N = 100000;
        long t0 = System.nanoTime();
        for (int i = 0; i < N; i++) pc.emojiFor(Predictor.context(worst[i % 3]));
        double per = (System.nanoTime() - t0) / 1e6 / N;
        expect(per < 0.3, String.format("uzc eng yomon holat emojiFor < 0.3 ms (%.5f ms)", per));

        System.out.println("EmojiKeywordsEdgeTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
