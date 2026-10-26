package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/**
 * 1.2.0: tutuq belgisi ʼ, teskari konvertor (Ўзбекча, eski lotin), aralash yozuvli so'z, ⌫ dan surib so'z o'chirish,
 * o'rgatuvchi maslahat, raqamlar paneli. Android'siz.
 *   java ... AlphabetToolsTest <assets>
 */
public class AlphabetToolsTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static void eq(String got, String want, String what) { expect(want.equals(got), what + ": " + got + " (kutilgan: " + want + ")"); }

    /** Matn + kursor oxirida. */
    static final class Ed implements TypingLogic.Editor {
        final StringBuilder sb = new StringBuilder();
        public CharSequence textBeforeCursor(int n) { return sb.subSequence(Math.max(0, sb.length() - n), sb.length()); }
        public boolean hasSelection() { return false; }
        public void deleteBefore(int n) { sb.setLength(Math.max(0, sb.length() - n)); }
        public void commit(CharSequence s) { sb.append(s); }
        public void deleteKey() { if (sb.length() > 0) sb.setLength(sb.length() - 1); }
    }

    /** '\b' — ⌫. Har tahrirdan keyin "o'z" kursor xabari. */
    static String type(String keys, boolean tutuq) {
        Ed ed = new Ed();
        TypingLogic t = new TypingLogic();
        t.tutuq = tutuq;
        long now = 1000;
        for (char c : keys.toCharArray()) {
            now += 120;
            int cur = ed.sb.length();
            if (c == '\b') t.backspace(ed); else t.type(ed, c, now, cur);
            t.onSelectionChanged(now + 5, ed.sb.length(), ed.sb.length());
        }
        return ed.sb.toString();
    }

    public static void main(String[] a) throws Exception {
        // --- tutuq belgisi yozishda
        eq(type("ma'no", true), "maʼno", "tutuq: ma'no");
        eq(type("san'at", true), "sanʼat", "tutuq: san'at");
        eq(type("o'zbek", true), "özbek", "tutuq: o' — baribir ö");
        eq(type("tog'", true), "toğ", "tutuq: g' — ğ");
        eq(type("'salom'", true), "'salomʼ", "tutuq: so'z boshidagi ' — tirnoq, tegilmaydi");
        eq(type("ma' ", true).substring(0, 3), "maʼ", "tutuq: so'z oxirida ham");
        eq(type("ma'\b", true), "ma'", "tutuq: ⌫ — oddiy ' qaytadi");
        eq(type("ma'no", false), "ma'no", "tutuq o'chiq — oddiy '");
        eq(type("1'", true), "1'", "tutuq: raqamdan keyin — yo'q");

        // --- o'rgatuvchi maslahat
        TypingLogic t = new TypingLogic();
        Ed ed = new Ed();
        t.type(ed, 's', 1000, 0);
        expect(t.hint() == null, "maslahat: almashtirishsiz — null");
        t.type(ed, 'h', 1100, 1);
        eq(t.hint(), "sh → ş", "maslahat sh");
        t.type(ed, 'a', 1200, 1);
        expect(t.hint() == null, "maslahat: keyingi harfdan keyin — null");
        ed.sb.setLength(0);
        t.type(ed, 'O', 1300, 0);
        t.type(ed, '\'', 1400, 1);
        eq(t.hint(), "o' → ö", "maslahat O' (kichik harf bilan)");
        t.tutuq = true;
        ed.sb.setLength(0);
        ed.sb.append("ma");
        t.type(ed, '\'', 1500, 2);
        eq(t.hint(), "' → ʼ", "maslahat tutuq");

        // --- ⌫ dan surish: so'zlar uzunligi
        expect(TypingLogic.wordDeleteLength("Salom dunyo", 1) == 5, "surish: 1 so'z");
        expect(TypingLogic.wordDeleteLength("Salom dunyo  ", 1) == 7, "surish: oxiridagi bo'sh joylar bilan");
        expect(TypingLogic.wordDeleteLength("Salom dunyo", 2) == 11, "surish: 2 so'z");
        expect(TypingLogic.wordDeleteLength("Salom dunyo", 9) == 11, "surish: so'zdan ko'p — hammasi");
        expect(TypingLogic.wordDeleteLength("Salom, dunyo!", 1) == 1, "surish: tinish belgisi — alohida");
        expect(TypingLogic.wordDeleteLength("Salom, dunyo!", 2) == 6, "surish: '!' va 'dunyo'");
        expect(TypingLogic.wordDeleteLength("Salom, dunyo!", 3) == 8, "surish: ', dunyo!' — vergul alohida bo'lak, 'Salom' qoladi");
        expect(TypingLogic.wordDeleteLength("maʼno ", 1) == 6, "surish: tutuqli so'z bitta so'z");
        expect(TypingLogic.wordDeleteLength("ok 😀😀", 1) == 4, "surish: emojilar bitta bo'lak");
        expect(TypingLogic.wordDeleteLength("2026 yil", 2) == 8, "surish: raqam ham so'z");
        expect(TypingLogic.wordDeleteLength("", 3) == 0 && TypingLogic.wordDeleteLength(null, 1) == 0, "surish: bo'sh matn");
        expect(TypingLogic.wordDeleteLength("abc", 0) == 0, "surish: 0 so'z");

        // --- "Aa": tutuq bilan
        eq(Transliterator.convert("маъно", true), "maʼno", "Aa tutuq: маъно");
        eq(Transliterator.convert("Исҳоқ", true), "Isʼhoq", "Aa tutuq: Исҳоқ");
        eq(Transliterator.convert("ma'no va san'at", true), "maʼno va sanʼat", "Aa tutuq: eski lotin apostrofi");
        eq(Transliterator.convert("'salom' dedi", true), "'salom' dedi", "Aa tutuq: tirnoqlar tegilmaydi");
        eq(Transliterator.convert("o'zbek", true), "özbek", "Aa tutuq: o' — ö");
        eq(Transliterator.convert("маъно"), "ma'no", "Aa tutuqsiz — eskicha");

        // --- yangi lotin → Ўзбекча
        String[][] cyr = {
            {"Toşkent", "Тошкент"}, {"Özbekiston", "Ўзбекистон"}, {"ğalaba", "ғалаба"}, {"Şahzod", "Шаҳзод"},
            {"Çaros", "Чарос"}, {"qişloq", "қишлоқ"}, {"xat va hat", "хат ва ҳат"}, {"yer", "ер"}, {"poyezd", "поезд"},
            {"ketdi", "кетди"}, {"ekran", "экран"}, {"shoir", "шоир"}, {"yomğir", "ёмғир"}, {"yulduz", "юлдуз"},
            {"yaxşi", "яхши"}, {"dunyo", "дунё"}, {"militsiya", "милиция"}, {"maʼno", "маъно"}, {"ma'no", "маъно"},
            {"Is'hoq", "Исҳоқ"}, {"Isʼhoq", "Исҳоқ"}, {"YANGI", "ЯНГИ"}, {"YUNUS", "ЮНУС"}, {"ŞAHAR", "ШАҲАР"},
            {"Yoqub", "Ёқуб"}, {"O'zbekiston shahri", "Ўзбекистон шаҳри"}, {"Toshkent", "Тошкент"},
            {"Salom, dunyo!", "Салом, дунё!"}, {"info@mail.uz sayt", "info@mail.uz сайт"}, {"Тошкент", "Тошкент"},
            {"2026 yil", "2026 йил"}, {"poema", "поэма"},
        };
        for (String[] c : cyr) eq(Transliterator.convert(c[0], Transliterator.TO_CYRILLIC, true), c[1], "→ kirill " + c[0]);

        // --- yangi lotin (yoki kirill) → eski lotin
        String[][] old = {
            {"Toşkent", "Toshkent"}, {"Özbekiston", "Oʻzbekiston"}, {"ğalaba", "gʻalaba"}, {"çoy", "choy"},
            {"ŞAHAR", "SHAHAR"}, {"Şahar", "Shahar"}, {"maʼno", "maʼno"}, {"Тошкент", "Toshkent"}, {"ўғил", "oʻgʻil"},
            {"www.site.uz", "www.site.uz"},
        };
        for (String[] c : old) eq(Transliterator.convert(c[0], Transliterator.TO_OLD, true), c[1], "→ eski lotin " + c[0]);
        eq(Transliterator.convert("Toşkent", Transliterator.TO_NEW, true), "Toşkent", "→ yangi: o'zgarmaydi");

        // --- aralash yozuv
        eq(Transliterator.fixMixed("Тoшкент"), "Тошкент", "aralash: lotin o kirill so'zda");
        eq(Transliterator.fixMixed("Salоm"), "Salom", "aralash: kirill о lotin so'zda");
        eq(Transliterator.fixMixed("Ташкeнт"), "Ташкент", "aralash: lotin e");
        expect(Transliterator.fixMixed("Toşkent") == null, "aralash emas: lotin");
        expect(Transliterator.fixMixed("Тошкент") == null, "aralash emas: kirill");
        expect(Transliterator.fixMixed("Tошkент") == null || Transliterator.fixMixed("Tошkент").equals("Тошкент"),
                "aralash: T ko'rinishi bir xil, k lotin — " + Transliterator.fixMixed("Tошkент"));
        expect(Transliterator.fixMixed("Шş") == null, "aralash: ikkala yozuvda o'ziga xos harf — tuzatilmaydi");
        expect(Transliterator.fixMixed("") == null, "aralash: bo'sh");

        // --- raqamlar paneli
        Layouts.Layout phone = Layouts.numpad(Layouts.PAD_PHONE), num = Layouts.numpad(Layouts.PAD_NUMBER), date = Layouts.numpad(Layouts.PAD_DATE);
        for (Layouts.Layout l : new Layouts.Layout[]{phone, num, date}) {
            expect(l.rows.size() == 4 && !l.letters() && !l.numberRow, "pad: 4 qator, harflar emas");
            StringBuilder digits = new StringBuilder();
            boolean del = false, enter = false;
            for (java.util.List<Layouts.Key> r : l.rows) {
                expect(r.size() == 4, "pad: har qatorda 4 tugma");
                for (Layouts.Key k : r) {
                    if (k.code == Layouts.CHAR && Character.isDigit(k.text.charAt(0))) digits.append(k.text);
                    del |= k.code == Layouts.DEL;
                    enter |= k.code == Layouts.ENTER;
                }
            }
            eq(digits.toString(), "1234567890", "pad: raqamlar tartibi");
            expect(del && enter, "pad: ⌫ va Enter bor");
        }
        String phoneKeys = keys(phone);
        expect(phoneKeys.contains("*") && phoneKeys.contains("#"), "telefon: * va # (USSD): " + phoneKeys);
        expect(plus(phone), "telefon: 0 bosib turilsa +");
        expect(keys(num).contains(",") && keys(num).contains("."), "raqam: , va .");
        expect(keys(date).contains(":") && keys(date).contains("/"), "sana: : va /");

        // --- Predictor: aralash so'z tuzatmasi birinchi, tutuq ko'rinishi
        final File assets = new File(a[0]);
        LanguagePack uzc = LanguagePack.load(Lang.UZ_CYRL, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
        Predictor p = new Predictor();
        p.use(uzc);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        String[] r = p.predict(Predictor.context("Мен Тoшкент"), 3);
        expect(r.length > 0 && "Тошкент".equals(r[0]), "predictor: aralash so'z — tuzatilgan birinchi: " + Arrays.toString(r));

        LanguagePack uz = LanguagePack.load(Lang.UZ, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
        Predictor q = new Predictor();
        q.use(uz);
        q.words = PersonalWords.inMemory();
        q.phrases = PersonalPhrases.inMemory();
        q.tutuq = true;
        String[] m = q.predict(Predictor.context("Bu sözning maʼn"), 3);
        boolean ok = m.length > 0;
        for (String w : m) if (w.indexOf('\'') >= 0) ok = false;
        boolean any = false;
        for (String w : m) if (w.startsWith("maʼn")) any = true;
        expect(ok && any, "predictor: tutuq — takliflar ʼ bilan: " + Arrays.toString(m));
        q.tutuq = false;
        m = q.predict(Predictor.context("Bu sözning ma'n"), 3);
        any = false;
        for (String w : m) if (w.startsWith("ma'n")) any = true;
        expect(any, "predictor: tutuq o'chiq — oddiy ': " + Arrays.toString(m));

        // --- chekka holatlar (tester)
        edgeTyping();
        edgeDelete();
        edgeCyrillic(assets);
        edgeOldLatin(assets);
        edgeMixed(assets);
        edgePads(phone, num, date);
        edgePredictor(assets, uz, uzc);

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }

    /** Yozish: tutuq sozlamalar bilan birga (convert, backspaceUndo, tanlov). */
    static String type(String keys, boolean tutuq, boolean convert, boolean undo) {
        Ed ed = new Ed();
        TypingLogic t = new TypingLogic();
        t.tutuq = tutuq;
        t.convert = convert;
        t.backspaceUndo = undo;
        long now = 1000;
        for (char c : keys.toCharArray()) {
            now += 120;
            int cur = ed.sb.length();
            if (c == '\b') t.backspace(ed); else t.type(ed, c, now, cur);
            t.onSelectionChanged(now + 5, ed.sb.length(), ed.sb.length());
        }
        return ed.sb.toString();
    }

    static void edgeTyping() {
        eq(type("ma'\b", true, true, false), "ma", "tutuq: backspaceUndo o'chiq — ⌫ ʼ ni o'chiradi");
        eq(type("ma'no", true, false, true), "ma'no", "tutuq: convert o'chiq (parol/raqam maydoni) — oddiy '");
        eq(type("o'", true, false, true), "o'", "convert o'chiq — o' ham almashmaydi");
        eq(type("ma'\b\b", true), "ma", "tutuq: ⌫ ⌫ — avval ' qaytadi, keyin u o'chadi");
        eq(type("MA'NO", true), "MAʼNO", "tutuq: katta harfdan keyin");
        eq(type("Is'hoq", true), "Isʼhoq", "tutuq: s'h — ş bo'lmaydi");
        eq(type("a '", true), "a '", "tutuq: bo'sh joydan keyin — tirnoq");
        eq(type("'", true), "'", "tutuq: bo'sh maydonda — tirnoq");
        eq(type("o'z'", true), "özʼ", "tutuq: ö dan keyin ham harf");
        eq(type("so'z", true), "söz", "tutuq yoqiq: o' — baribir ö (ʼ emas)");

        // tanlov bor bo'lsa — almashtirish ham, tutuq ham yo'q
        TypingLogic t = new TypingLogic();
        t.tutuq = true;
        final StringBuilder sb = new StringBuilder("ma");
        TypingLogic.Editor sel = new TypingLogic.Editor() {
            public CharSequence textBeforeCursor(int n) { return sb.subSequence(Math.max(0, sb.length() - n), sb.length()); }
            public boolean hasSelection() { return true; }
            public void deleteBefore(int n) { sb.setLength(Math.max(0, sb.length() - n)); }
            public void commit(CharSequence s) { sb.append(s); }
            public void deleteKey() { if (sb.length() > 0) sb.setLength(sb.length() - 1); }
        };
        t.type(sel, '\'', 1000, 2);
        eq(sb.toString(), "ma'", "tutuq: tanlov bor — oddiy '");

        // kursor ko'chirilsa — tutuqni bekor qilib bo'lmaydi, maslahat yo'qoladi
        Ed ed = new Ed();
        t = new TypingLogic();
        t.tutuq = true;
        ed.sb.append("ma");
        t.type(ed, '\'', 1000, 2);
        expect(t.canUndo(), "tutuq: bekor qilish mumkin");
        t.onSelectionChanged(1005, 3, 3);
        expect(t.canUndo(), "tutuq: o'z kursor xabari (3) — bekor qilish saqlanadi");
        t.onSelectionChanged(2000, 0, 0);
        expect(!t.canUndo() && t.hint() == null, "tutuq: kursor ko'chdi — bekor qilish va maslahat yo'q");
        t.backspace(ed);
        eq(ed.sb.toString(), "ma", "tutuq: kursor ko'chgandan keyin ⌫ — oddiy o'chirish");

        // kursor noma'lum (-1): birinchi tez xabar asos bo'ladi
        ed = new Ed();
        t = new TypingLogic();
        t.tutuq = true;
        ed.sb.append("ma");
        t.type(ed, '\'', 1000, -1);
        t.onSelectionChanged(1100, 3, 3);
        t.backspace(ed);
        eq(ed.sb.toString(), "ma'", "tutuq: kursor noma'lum — ⌫ baribir ' qaytaradi");

        // maslahat: tutuq o'chiq bo'lsa ' almashtirilmaydi — maslahat yo'q
        t = new TypingLogic();
        ed = new Ed();
        ed.sb.append("ma");
        t.type(ed, '\'', 1000, 2);
        expect(t.hint() == null, "maslahat: tutuq o'chiq — null");
        ed.sb.setLength(0);
        t.type(ed, 'C', 1100, 0);
        t.type(ed, 'H', 1200, 1);
        eq(t.hint(), "ch → ç", "maslahat: CH (katta) — kichik harf bilan");
        t.reset();
        expect(t.hint() == null, "maslahat: reset() dan keyin null");
    }

    /** Natija surrogat juftni yarmidan kesmaydi: kesish joyida past surrogat turmasin. */
    static boolean pairSafe(String s, int words) {
        int len = TypingLogic.wordDeleteLength(s, words);
        int cut = s.length() - len;
        return len >= 0 && len <= s.length() && (cut == 0 || cut == s.length() || !Character.isLowSurrogate(s.charAt(cut)));
    }

    static void edgeDelete() {
        expect(TypingLogic.wordDeleteLength("salom\n\n", 1) == 7, "surish: yangi qatorlar ham bo'sh joy");
        expect(TypingLogic.wordDeleteLength("bir\tikki", 1) == 4, "surish: tab — ajratuvchi");
        expect(TypingLogic.wordDeleteLength("bir\nikki\n", 2) == 9, "surish: 2 so'z, yangi qatorlar bilan");
        expect(TypingLogic.wordDeleteLength("   ", 1) == 3, "surish: faqat bo'sh joy — hammasi");
        expect(TypingLogic.wordDeleteLength("\n", 5) == 1, "surish: faqat yangi qator");
        expect(TypingLogic.wordDeleteLength("abc", -1) == 0, "surish: manfiy son — 0");
        expect(TypingLogic.wordDeleteLength(new StringBuilder("ab cd"), 1) == 2, "surish: CharSequence (String emas)");
        expect(TypingLogic.wordDeleteLength("ok😀", 1) == 2, "surish: harfga yopishgan emoji — alohida bo'lak, juft butun");
        expect(TypingLogic.wordDeleteLength("ok 👨‍👩‍👧", 1) == "👨‍👩‍👧".length(), "surish: ZWJ oila emojisi — bitta bo'lak");
        expect(TypingLogic.wordDeleteLength("salom 👍🏽", 1) == "👍🏽".length(), "surish: teri rangi bilan emoji — butun");
        expect(TypingLogic.wordDeleteLength("ok 🇺🇿", 1) == 4, "surish: bayroq (2 juft) — butun");
        expect(TypingLogic.wordDeleteLength("Toşkent, ", 1) == 2, "surish: vergul va bo'sh joy");
        expect(TypingLogic.wordDeleteLength("oʻzbek", 1) == 6 && TypingLogic.wordDeleteLength("o’zbek", 1) == 6
                && TypingLogic.wordDeleteLength("o`zbek", 1) == 6, "surish: ʻ ’ ` apostroflar so'z ichida");
        expect(TypingLogic.wordDeleteLength("Toşkent-Samarqand", 1) == 9, "surish: chiziqcha — so'z chegarasi");
        // NFD (macOS'dan qo'yilgan matn): birikuvchi urg'u so'zning bir qismi
        expect(TypingLogic.wordDeleteLength("café", 1) == 5, "surish: birikuvchi belgi (e + ◌́) so'zdan ajralmasin: "
                + TypingLogic.wordDeleteLength("café", 1));
        // juda uzun so'z va 100 belgilik oyna (AlifboIME Predictor.WINDOW bilan o'qiydi)
        StringBuilder lw = new StringBuilder();
        for (int i = 0; i < 150; i++) lw.append((char) ('a' + i % 26));
        expect(TypingLogic.wordDeleteLength(lw, 1) == 150, "surish: 150 harfli so'z — butun");
        String win = lw.substring(lw.length() - Predictor.WINDOW);
        expect(TypingLogic.wordDeleteLength(win, 1) == Predictor.WINDOW, "surish: oynadan uzun so'z — oyna hajmicha");
        // surrogat juftlar — har qanday so'z sonida yarmidan kesilmaydi
        String[] ss = {"😀😀 salom😀 ", "a😀b😀c", "😀", "ok 😀 😀", "𝐀𝐁 so'z", "x😀\n😀y", "salom 👨‍👩‍👧 dunyo 🇺🇿!"};
        boolean safe = true;
        for (String s : ss) for (int w = 0; w <= 6; w++) if (!pairSafe(s, w)) safe = false;
        expect(safe, "surish: surrogat juft yarmidan kesilmaydi");
    }

    static void edgeCyrillic(File assets) throws IOException {
        String[][] cyr = {
            {"", ""}, {"   ", "   "}, {"\t\n", "\t\n"}, {"YOQUB", "ЁҚУБ"}, {"Yoqub", "Ёқуб"}, {"YULDUZ", "ЮЛДУЗ"},
            {"YER", "ЕР"}, {"Yer", "Ер"}, {"Yevropa", "Европа"}, {"YEVROPA", "ЕВРОПА"}, {"Yo'l", "Йўл"}, {"YO'L", "ЙЎЛ"},
            {"oʻzbek", "ўзбек"}, {"o’zbek", "ўзбек"}, {"o`zbek", "ўзбек"}, {"toʻgʻri", "тўғри"},
            {"maʻno", "маъно"}, {"ma’no", "маъно"}, {"ma`no", "маъно"}, {"qatʼiy", "қатъий"},
            {"(Toşkent)", "(Тошкент)"}, {"2-sinf", "2-синф"}, {"5-yil", "5-йил"}, {"yer,", "ер,"}, {"«ekran»", "«экран»"},
            {"Toşkent-ga", "Тошкент-га"}, {"Toşkent2026", "Тошкент2026"}, {"aeroport", "аэропорт"}, {"poeziya", "поэзия"},
            {"teatr", "театр"}, {"oila", "оила"}, {"E", "Э"}, {"EKRAN", "ЭКРАН"}, {"YE", "Е"}, {"stantsiya", "станция"},
            {"TSIYA", "ЦИЯ"}, {"IS'HOQ", "ИСҲОҚ"}, {"ŞAHAR", "ШАҲАР"}, {"Ö", "Ў"}, {"ÖĞIL", "ЎҒИЛ"}, {"ÇOY", "ЧОЙ"},
            {"ma'", "ма'"}, {"'", "'"}, {"ʼ", "ʼ"}, {"https://t.me/yer", "https://t.me/yer"}, {"a@b.uz", "a@b.uz"},
            {"maʼʼno", "маъъно"},
            // tutuq ʼ dan keyin: ye → е, e → э (ъ dan keyin so'z boshi kabi); oxirgi ʼ → ъ
            {"obʼyekt", "объект"}, {"subʼyekt", "субъект"}, {"sʼyezd", "съезд"}, {"Obʼyekt", "Объект"},
            {"beʼetibor", "беъэтибор"}, {"tobeʼ", "тобеъ"}, {"jomeʼ", "жомеъ"}, {"mavzuʼ", "мавзуъ"},
            {"OBʼYEKT", "ОБЪЕКТ"}, {"MAʼNO", "МАЪНО"},
        };
        for (String[] c : cyr) eq(Transliterator.convert(c[0], Transliterator.TO_CYRILLIC, true), c[1], "→ kirill (chekka) [" + c[0] + "]");

        // Ўзбекча → lotin (tutuq bilan) → Ўзбекча: ъ li so'zlar lug'atdan qaytadi
        String[] back = {"объект", "объектив", "субъект", "съезд", "съездида", "беъэтибор", "тобеъ", "жомеъ", "мавзуъ", "маъно", "Исҳоқ", "қатъий"};
        for (String w : back) {
            String lat = Transliterator.convert(w, true);
            eq(Transliterator.toCyrillic(lat), w, "kirill → lotin → kirill: " + w + " (" + lat + ")");
        }
        // butun uzc lug'ati: ъ bo'lgan, ц/ь/щ/ы/э siz (D-030 cheklovi), "оъ/гъ" siz kichik harfli so'zlar qaytishi kerak
        int n = 0, bad = 0;
        StringBuilder ex = new StringBuilder();
        for (String w : words(new File(assets, "uzc_words.txt"))) {
            if (w.indexOf('ъ') < 0 || !w.equals(w.toLowerCase(java.util.Locale.ROOT))) continue;
            if (w.matches(".*[цьщыэ].*") || w.contains("оъ") || w.contains("гъ")) continue;
            n++;
            String r = Transliterator.toCyrillic(Transliterator.convert(w, true));
            if (!r.equals(w)) { bad++; if (bad <= 5) ex.append(w).append("→").append(r).append(' '); }
        }
        expect(n > 300 && bad == 0, "uzc lug'ati ъ li so'zlar qaytishi: " + bad + "/" + n + " xato, masalan " + ex);
    }

    static void edgeOldLatin(File assets) throws IOException {
        String[][] old = {
            {"", ""}, {"  ", "  "}, {"Ş", "Sh"}, {"Ş.", "Sh."}, {"ÖZBEKISTON", "OʻZBEKISTON"}, {"Öz", "Oʻz"}, {"Ö", "Oʻ"},
            {"ÇOY", "CHOY"}, {"AŞ", "ASH"}, {"ÖĞIL", "OʻGʻIL"}, {"ŞÖ", "SHOʻ"}, {"ÇÇ", "CHCH"}, {"Isʼhoq", "Isʼhoq"},
            {"IS'HOQ", "ISʼHOQ"}, {"ma'no", "maʼno"}, {"(Şahar)", "(Shahar)"}, {"o'zbek", "oʻzbek"}, {"Исҳоқ маъно", "Isʼhoq maʼno"},
            {"https://şahar.uz", "https://şahar.uz"},
        };
        for (String[] c : old) eq(Transliterator.convert(c[0], Transliterator.TO_OLD, true), c[1], "→ eski lotin (chekka) [" + c[0] + "]");
        // butun uz lug'ati: yangi → eski → yangi (kichik, Bosh, KATTA) — o'zgarishsiz qaytadi
        int bad = 0;
        StringBuilder ex = new StringBuilder();
        for (String w : words(new File(assets, "uz_words.txt"))) {
            if (w.isEmpty()) continue;
            String[] vs = {w, w.toUpperCase(java.util.Locale.ROOT), Character.toUpperCase(w.charAt(0)) + w.substring(1)};
            for (String v : vs) {
                String want = Transliterator.convert(v, true), got = Transliterator.convert(Transliterator.toOldLatin(v), true);
                if (!want.equals(got)) { bad++; if (bad <= 5) ex.append(v).append("→").append(got).append(' '); }
            }
        }
        expect(bad == 0, "uz lug'ati: yangi → eski → yangi qaytadi: " + bad + " xato " + ex);
        // eski lotin natijasida yangi harflar qolmaydi
        String o = Transliterator.toOldLatin("ŞÇÖĞ şçöğ Şahar Çoy Öz Ğoz");
        expect(o.matches("[^şçöğŞÇÖĞ]*"), "eski lotin: ş ç ö ğ qolmaydi: " + o);
    }

    static void edgeMixed(File assets) throws IOException {
        // yolg'on ijobiy yo'q: 4 til lug'atining barcha so'zlari (kichik, Bosh, KATTA) — tuzatilmaydi
        String[] files = {"uz_words.txt", "uzc_words.txt", "ru_words.txt", "en_words.txt"};
        for (String f : files) {
            int n = 0, bad = 0;
            StringBuilder ex = new StringBuilder();
            for (String w : words(new File(assets, f))) {
                if (w.isEmpty()) continue;
                n++;
                String[] vs = {w, w.toUpperCase(java.util.Locale.ROOT), Character.toUpperCase(w.charAt(0)) + w.substring(1)};
                for (String v : vs)
                    if (Transliterator.fixMixed(v) != null) { bad++; if (bad <= 5) ex.append(v).append(' '); }
            }
            expect(n > 50000 && bad == 0, "aralash: " + f + " — " + bad + " ta haqiqiy so'z 'tuzatildi': " + ex);
        }
        String[][] fx = {
            {"кoфe", "кофе"}, {"Ваc", "Вас"}, {"СOM", "COM"}, {"oʻzbеk", "oʻzbek"}, {"Тoшкент,", "Тошкент,"},
        };
        for (String[] c : fx) eq(Transliterator.fixMixed(c[0]), c[1], "aralash: " + c[0]);
        expect(Transliterator.fixMixed("оo") == null, "aralash: faqat o'xshash harflar, teng — null");
        expect(Transliterator.fixMixed("Windowsда") == null, "aralash: lotin so'z + kirill qo'shimcha — null");
        expect(Transliterator.fixMixed("123") == null && Transliterator.fixMixed("'") == null, "aralash: harfsiz — null");
        expect(Transliterator.fixMixed("maʼno") == null, "aralash: tutuq ʼ (U+02BC) — lotin/kirill emas");
    }

    static void edgePads(Layouts.Layout phone, Layouts.Layout num, Layouts.Layout date) {
        Layouts.Layout[] pads = {phone, num, date};
        String[] names = {"telefon", "raqam", "sana"};
        for (int p = 0; p < pads.length; p++) {
            Layouts.Layout l = pads[p];
            String n = names[p];
            expect("pad".equals(l.id), n + ": id pad");
            float w0 = -1;
            for (java.util.List<Layouts.Key> row : l.rows) {
                float w = 0;
                for (Layouts.Key k : row) {
                    String kn = n + " [" + (k.text != null ? k.text : String.valueOf(k.code)) + "]";
                    w += k.width;
                    expect(k.width > 0, kn + ": kenglik musbat");
                    if (k.code == Layouts.CHAR) expect(k.text != null && !k.text.isEmpty(), kn + ": CHAR matni bor");
                    else expect(k.text == null && k.more == null, kn + ": maxsus tugmada matn/variant yo'q");
                    expect((k.alt == null) == (k.more == null), kn + ": alt va more birga");
                    if (k.more != null) {
                        expect(k.more.length > 0 && k.alt.equals(k.more[0]), kn + ": alt == more[0]");
                        expect(k.more.length <= 7, kn + ": variantlar 7 tadan ko'p emas");
                        boolean bad = false;
                        for (int i = 0; i < k.more.length; i++) {
                            if (k.more[i] == null || k.more[i].isEmpty() || k.more[i].equals(k.text)) bad = true;
                            for (int j = 0; j < i; j++) if (k.more[i].equalsIgnoreCase(k.more[j])) bad = true;
                        }
                        expect(!bad, kn + ": variantlar bo'sh emas, takrorlanmaydi, tugmaning o'zi emas");
                    }
                }
                if (w0 < 0) w0 = w;
                expect(Math.abs(w - w0) < 1e-4, n + ": qatorlar kengligi teng " + w + " ≠ " + w0);
            }
            expect(count(l, Layouts.DEL) == 1 && count(l, Layouts.ENTER) == 1 && count(l, Layouts.TO_SYM) == 1,
                    n + ": ⌫, Enter, ?123 bittadan");
            expect(count(l, Layouts.SHIFT) == 0 && count(l, Layouts.GLOBE) == 0 && count(l, Layouts.EMOJI) == 0,
                    n + ": shift/🌐/emoji yo'q");
            expect(!Layouts.repeats(Layouts.CHAR), n + ": raqam tugmasi takrorlanmaydi");
        }
        expect(count(phone, Layouts.SPACE) == 1, "telefon: bo'sh joy tugmasi bor");
        String pk = keys(phone), nk = keys(num), dk = keys(date);
        for (String s : new String[]{"+", "(", ")", "-"}) expect(pk.contains(s), "telefon: " + s + " bor");
        for (String s : new String[]{"-", "+"}) expect(nk.contains(s), "raqam: " + s + " bor (manfiy son)");
        for (String s : new String[]{"-", ".", "/", ":"}) expect(dk.contains(s), "sana: " + s + " bor");
        expect(Layouts.numpad(99).rows.size() == 4, "numpad: noma'lum tur — raqam paneli kabi");
        expect(Layouts.numpad(Layouts.PAD_PHONE) != Layouts.numpad(Layouts.PAD_PHONE), "numpad: har chaqiruvda yangi nusxa");
    }

    static int count(Layouts.Layout l, int code) {
        int n = 0;
        for (java.util.List<Layouts.Key> row : l.rows)
            for (Layouts.Key k : row) if (k.code == code) n++;
        return n;
    }

    static void edgePredictor(File assets, LanguagePack uz, LanguagePack uzc) throws IOException {
        final File dir = assets;
        LanguagePack en = LanguagePack.load(Lang.EN, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(dir, name)); }
        });
        // tutuq faqat o'zbek lotinda: ingliz takliflarida ' qoladi
        Predictor p = new Predictor();
        p.use(en);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        p.tutuq = true;
        String[] r = p.predict(Predictor.context("I don"), 3);
        boolean apos = false, tut = false;
        for (String w : r) { if (w.indexOf('\'') >= 0) apos = true; if (w.indexOf('ʼ') >= 0) tut = true; }
        expect(apos && !tut, "predictor en: tutuq yoqiq bo'lsa ham don't (ʼ emas): " + Arrays.toString(r));

        // o'zbek lotin: ' bilan yozilgan prefiks — takliflar ʼ bilan, ' qolmaydi
        p = new Predictor();
        p.use(uz);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        p.tutuq = true;
        r = p.predict(Predictor.context("Bu ma'n"), 3);
        boolean ok = r.length > 0;
        for (String w : r) if (w.indexOf('\'') >= 0 || !w.startsWith("maʼn")) ok = false;
        expect(ok, "predictor uz: ' bilan prefiks — takliflar maʼn... : " + Arrays.toString(r));
        // aralash so'z (lotin so'zda kirill о) — birinchi, takrorlanmaydi
        r = p.predict(Predictor.context("Salоm"), 3);
        expect(r.length > 0 && "Salom".equals(r[0]), "predictor uz: Salоm (kirill о) → Salom birinchi: " + Arrays.toString(r));
        expect(distinct(r), "predictor uz: takliflar takrorlanmaydi: " + Arrays.toString(r));
        // bo'sh joydan keyin (prefiks yo'q) — aralash tuzatish yo'q, keyingi so'z bashorati
        r = p.predict(Predictor.context("Salоm "), 3);
        boolean noFix = true;
        for (String w : r) if (w.equalsIgnoreCase("salom")) noFix = false;
        expect(noFix, "predictor uz: so'z tugagan — aralash tuzatish taklif qilinmaydi: " + Arrays.toString(r));

        // kirill paketlar: tutuq ta'sir qilmaydi, aralash tuzatish takrorlanmaydi
        Predictor c = new Predictor();
        c.use(uzc);
        c.words = PersonalWords.inMemory();
        c.phrases = PersonalPhrases.inMemory();
        c.tutuq = true;
        r = c.predict(Predictor.context("Мен бoр"), 3);
        expect(r.length > 0 && "бор".equals(r[0]) && distinct(r), "predictor uzc: бoр → бор birinchi: " + Arrays.toString(r));
        r = c.predict(Predictor.context("Тошкент"), 3);
        expect(r.length == 0 || !"Тошкент".equals(r[0]) || distinct(r), "predictor uzc: oddiy so'z — takrorsiz: " + Arrays.toString(r));

        // tezlik: aralash tuzatish bilan bashorat < 10 ms
        long t0 = System.nanoTime();
        for (int i = 0; i < 200; i++) c.predict(Predictor.context("Мен Тoшкент"), 3);
        double ms = (System.nanoTime() - t0) / 200 / 1e6;
        expect(ms < 10, "predictor: aralash so'z bashorati " + ms + " ms (< 10)");
    }

    static boolean distinct(String[] r) {
        java.util.Set<String> s = new java.util.HashSet<>();
        for (String w : r) if (!s.add(w.toLowerCase(java.util.Locale.ROOT))) return false;
        return true;
    }

    /** Lug'at faylining so'zlari (tab dan oldingi qism). */
    static java.util.List<String> words(File f) throws IOException {
        java.util.List<String> out = new java.util.ArrayList<>();
        java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new FileInputStream(f), "UTF-8"));
        try {
            String l;
            while ((l = r.readLine()) != null) {
                int t = l.indexOf('\t');
                out.add(t < 0 ? l.trim() : l.substring(0, t));
            }
        } finally {
            r.close();
        }
        return out;
    }

    static String keys(Layouts.Layout l) {
        StringBuilder sb = new StringBuilder();
        for (java.util.List<Layouts.Key> r : l.rows)
            for (Layouts.Key k : r) {
                if (k.text != null) sb.append(k.text);
                if (k.more != null) for (String m : k.more) sb.append(m);
            }
        return sb.toString();
    }

    static boolean plus(Layouts.Layout l) {
        for (java.util.List<Layouts.Key> r : l.rows)
            for (Layouts.Key k : r)
                if ("0".equals(k.text) && k.more != null && Arrays.asList(k.more).contains("+")) return true;
        return false;
    }
}
