package uz.yangialifbo.keyboard;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Söz ustida tuzatiş (1.7.0 F3, WordAtCursor): so'z chegaralari, kontekst, matn butunligi. Android'siz. */
public class WordAtCursorTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    public static void main(String[] a) throws Exception {
        // 1. kursor so'z ichida
        WordAtCursor r = WordAtCursor.find("Bugun mak", "tbga bordim");
        expect(r != null && r.left.equals("mak") && r.right.equals("tbga") && r.next == ' ', "mak|tbga — bo'laklar");
        expect(r != null && r.word().equals("maktbga") && r.inside(), "mak|tbga — butun so'z, ichida");
        expect(r != null && r.skipAfter() == 1, "mak|tbga bordim — keyin bo'sh joy");

        // 2. so'z oxirida, keyin matn bor
        r = WordAtCursor.find("salom", " dunyo");
        expect(r != null && !r.inside() && r.skipAfter() == 1 && r.word().equals("salom"), "salom| dunyo — skipAfter 1");
        r = WordAtCursor.find("salom", ", dunyo");
        expect(r != null && !r.inside() && r.skipAfter() == 0 && r.next == ',', "salom|, dunyo — skipAfter 0");
        expect(WordAtCursor.find("salom", "") == null, "matn oxiri — null (oddiy yo'l)");
        r = WordAtCursor.find("salom", " dunyo");
        expect(r != null && r.skipAfter() == 1, "NBSP ham bo'sh joy");
        r = WordAtCursor.find("salom", "\ndunyo");
        expect(r != null && !r.inside() && r.skipAfter() == 0, "yangi qatordan oldin — kursor so'z oxirida");
        r = WordAtCursor.find("dunyo", "»");
        expect(r != null && r.skipAfter() == 0, "yopuvchi qo'shtirnoq");
        r = WordAtCursor.find("mak", "tab");
        expect(r != null && r.inside() && r.next == 0 && r.word().equals("maktab"), "so'z matn oxirigacha — next 0");

        // 3. so'z boshi, bo'sh matn, null
        expect(WordAtCursor.find("Bugun ", "maktab") == null, "kursor so'z boshida — null");
        expect(WordAtCursor.find("", "") == null, "bo'sh — null");
        expect(WordAtCursor.find("", "abc") == null, "matn boshi — null");
        expect(WordAtCursor.find("salom", null) == null, "after == null — null");
        expect(WordAtCursor.find(null, "abc") == null, "before == null — null");

        // 4. apostrof va tutuq
        r = WordAtCursor.find("o'", "zbek tili");
        expect(r != null && r.word().equals("o'zbek"), "o'|zbek");
        r = WordAtCursor.find("maʼ", "no");
        expect(r != null && r.word().equals("maʼno"), "maʼ|no");
        r = WordAtCursor.find("'sal", "om' dedi");
        expect(r != null && r.left.equals("sal") && r.right.equals("om") && r.next == '\'', "'sal|om' — chetidagi apostroflar kesiladi");
        expect(WordAtCursor.find("salom", "' dedi") == null, "salom|' — keyin apostrof (so'z emas, tinish emas) — null");
        r = WordAtCursor.find("to", "gri ekan");
        expect(r != null && r.word().equals("togri"), "to|gri");

        // 5. raqam/belgi so'zni to'xtatadi
        expect(WordAtCursor.find("abc", "12") == null, "abc|12 — so'z ichida emas (raqam) — null");
        r = WordAtCursor.find("ab", "c12");
        expect(r != null && r.right.equals("c") && r.next == '1', "ab|c12 — o'ng bo'lak raqamgacha");
        r = WordAtCursor.find("yam-ya", "şil");
        expect(r != null && r.left.equals("ya") && r.word().equals("yaşil"), "defis — chap bo'lak defisdan keyin");
        expect(WordAtCursor.find("salom", "@mail") == null, "@ dan oldin — null");

        // 6. uzunlik va yozuvlar
        String l20 = "aaaaaaaaaaaaaaaaaaaa", r13 = "bbbbbbbbbbbbb";
        expect(WordAtCursor.find(l20, r13) == null, "33 harf > MAX_WORD — null");
        r = WordAtCursor.find(l20, "bbbbbbbbbbbb");
        expect(r != null && r.word().length() == 32, "aynan 32 harf — ishlaydi");
        StringBuilder w32 = new StringBuilder();
        for (int i = 0; i < WordAtCursor.AFTER_WINDOW; i++) w32.append('x');
        expect(WordAtCursor.find("a", w32) == null, "o'ng bo'lak oyna oxirigacha — davomi noma'lum — null");
        r = WordAtCursor.find("Бугун мак", "тбга бордим");
        expect(r != null && r.word().equals("мактбга") && r.inside(), "kirill — lotin bilan bir xil");
        r = WordAtCursor.find("пр", "ивет, как");
        expect(r != null && r.word().equals("привет") && r.skipAfter() == 0, "rus — vergulgacha");

        // 7. kontekst
        r = WordAtCursor.find("Bugun mak", "tbga bordim");
        expect(r != null && r.contextText("Bugun mak").equals("Bugun maktbga"), "contextText");
        Predictor.Context c = Predictor.context(r.contextText("Bugun mak"));
        expect(c.prefix.equals("maktbga") && "Bugun".equals(c.prev1), "Predictor.context: prefix maktbga, prev1 Bugun");

        // 8. matn butunligi: 2000 tasodifiy (matn, kursor) — almashtirishdan keyingi matn va kursor kutilganiga teng
        integrity();

        // 9. Suggester.currentWord bilan moslik
        String[] samples = {"salom", "Bugun mak", "o'", "'", "abc'", "ab12cd", "yam-ya", "x ʼab", "Ўзбек", "a.b", "  ", "'o'zbek"};
        for (String b : samples) {
            String cw = Suggester.currentWord(b);
            WordAtCursor q = WordAtCursor.find(b, " ");
            if (cw.isEmpty()) expect(q == null, "currentWord bo'sh — null: " + b);
            else expect(q != null && q.left.equals(cw), "left == currentWord: " + b);
        }
        Random rnd = new Random(9);
        String abc = "abo'ʼ şç-1 .,";
        for (int t = 0; t < 2000; t++) {
            StringBuilder b = new StringBuilder();
            int n = rnd.nextInt(12);
            for (int i = 0; i < n; i++) b.append(abc.charAt(rnd.nextInt(abc.length())));
            String cw = Suggester.currentWord(b);
            WordAtCursor q = WordAtCursor.find(b, " ");
            expect(cw.isEmpty() ? q == null : q != null && q.left.equals(cw), "tasodifiy currentWord moslik: [" + b + "]");
        }

        // 10. tezlik
        String before = "Ertaga soat beşda uçraşamizmi deb so'ragan edim, javob yozmading. Bugun mak";
        String after = "tbga bordim va kitob oldim";
        for (int i = 0; i < 20000; i++) WordAtCursor.find(before, after);
        long t0 = System.nanoTime();
        int k = 100000;
        for (int i = 0; i < k; i++) WordAtCursor.find(before, after);
        double ms = (System.nanoTime() - t0) / 1e6 / k;
        expect(ms < 0.01, "find < 0.01 ms (" + ms + ")");

        // 11. Integratsiya F2 + F3 (assets berilsa): kursor yopishgan so'z ichida — bo'linish taklifi butun so'z bo'yicha
        if (a.length > 0) integration(new File(a[0]));

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }

    // ---------- 11. F2 (SpaceSplit) + F3 (WordAtCursor) integratsiyasi ----------

    static InputStream text(String s) throws IOException { return new ByteArrayInputStream(s.getBytes("UTF-8")); }

    /** Kichik lug'at "so'z:chastota ..." (Suggester tartibi — PersonalWords.key bo'yicha). */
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

    /** AlifboIME.updateSuggestions kabi: rec topilsa va kursor so'z ichida bo'lsa — kontekst butun so'z bo'yicha. */
    static List<String> suggest(Predictor p, String before, String after) {
        WordAtCursor r = WordAtCursor.find(before, after);
        Predictor.Context c = r != null && r.inside() ? Predictor.context(r.contextText(before)) : Predictor.context(before);
        return Arrays.asList(p.predict(c, 3));
    }

    /** AlifboIME.pickRecorrect simulyatsiyasi: natija matn, kursor joyida "|". rec yo'q — null. */
    static String pick(String before, String after, String word) {
        WordAtCursor r = WordAtCursor.find(before, after);
        if (r == null) return null;
        String out = before.substring(0, before.length() - r.left.length()) + word + after.substring(r.right.length());
        int caret = before.length() - r.left.length() + word.length() + r.skipAfter();
        return out.substring(0, caret) + "|" + out.substring(caret);
    }

    static boolean hasSplit(List<String> r) {
        for (String s : r) if (s.indexOf(' ') >= 0) return true;
        return false;
    }

    static void integration(final File assets) throws IOException {
        // (a) Kichik lug'at (SpaceSplitTest 9 kabi): salomqalaysan — kursor qayerda bo'lmasin, taklif butun so'z bo'yicha
        Predictor ps = new Predictor();
        ps.dict = dict("salom:500 qalaysan:80 bugun:300 dunyo:200 men:900");
        ps.base = NgramModel.load(text("salom\t=40 qalaysan:30\n"));
        ps.words = PersonalWords.inMemory();
        ps.phrases = PersonalPhrases.inMemory();
        List<String> r = suggest(ps, "Men salomqa", "laysan bugun");
        expect(r.contains("salom qalaysan"), "F2+F3: salomqa|laysan → salom qalaysan: " + r);
        String got = pick("Men salomqa", "laysan bugun", "salom qalaysan");
        expect("Men salom qalaysan |bugun".equals(got), "F2+F3: butun so'z almashadi, kursor bo'sh joydan keyin: " + got);
        r = suggest(ps, "Men s", "alomqalaysan bugun");
        expect(r.contains("salom qalaysan"), "F2+F3: s|alomqalaysan (chapda 1 harf) → bo'linish: " + r);
        // chap bo'lak o'zi lug'at so'zi (salom|qalaysan) — baribir butun so'z bo'linadi
        r = suggest(ps, "Men salom", "qalaysan bugun");
        expect(r.contains("salom qalaysan"), "F2+F3: salom|qalaysan → bo'linish (chap bo'lak lug'atda): " + r);
        got = pick("Men salom", "qalaysan bugun", "salom qalaysan");
        expect("Men salom qalaysan |bugun".equals(got), "F2+F3: salom|qalaysan almashtirish: " + got);
        // so'z oxirida, keyin matn bor (inside=false): bo'linish oddiy kontekstdan, almashtirish skipAfter bilan
        r = suggest(ps, "Men salomqalaysan", " dunyo");
        expect(r.contains("salom qalaysan"), "F2+F3: salomqalaysan| dunyo → bo'linish: " + r);
        got = pick("Men salomqalaysan", " dunyo", "salom qalaysan");
        expect("Men salom qalaysan |dunyo".equals(got), "F2+F3: | dunyo — ikki bo'sh joy yo'q: " + got);
        got = pick("Men salomqalaysan", ", dunyo", "salom qalaysan");
        expect("Men salom qalaysan|, dunyo".equals(got), "F2+F3: |, dunyo — vergul saqlanadi: " + got);
        got = pick("Men salomqalaysan", "\ndunyo", "salom qalaysan");
        expect("Men salom qalaysan|\ndunyo".equals(got), "F2+F3: yangi qatordan oldin — saqlanadi: " + got);
        // kursor so'z boshida — rec yo'q, bo'linish ham yo'q (prefiks bo'sh)
        expect(WordAtCursor.find("Men ", "salomqalaysan") == null && !hasSplit(suggest(ps, "Men ", "salomqalaysan")),
                "F2+F3: |salomqalaysan — oddiy yo'l, bo'linish yo'q");
        // bosh harf: gap boshida bo'linadi, gap o'rtasida — ism bo'lishi mumkin, bo'linmaydi (butun so'z bo'yicha)
        r = suggest(ps, "Salomqa", "laysan bugun");
        expect(r.contains("Salom qalaysan"), "F2+F3: gap boshi Salomqa|laysan → Salom qalaysan: " + r);
        r = suggest(ps, "Men Salomqa", "laysan bugun");
        expect(!hasSplit(r), "F2+F3: gap o'rtasida Salomqa|laysan — bo'linmaydi: " + r);
        r = suggest(ps, "Men SALOMQA", "LAYSAN bugun");
        expect(!hasSplit(r), "F2+F3: SALOMQA|LAYSAN (butunlay katta) — bo'linmaydi: " + r);
        // butun so'z shaxsiy (≥ 2) — bo'linmaydi; eslab qolish o'chiq (usePersonal=false) — shaxsiy so'z hisobga olinmaydi
        ps.words.learn("salomqalaysan", false);
        ps.words.learn("salomqalaysan", false);
        r = suggest(ps, "Men salomqa", "laysan bugun");
        expect(!hasSplit(r), "F2+F3: shaxsiy salomqalaysan ≥ 2 — bo'linmaydi: " + r);
        ps.usePersonal = false;
        r = suggest(ps, "Men salomqa", "laysan bugun");
        expect(r.contains("salom qalaysan"), "F2+F3: usePersonal=false — shaxsiy so'z o'qilmaydi, bo'linish bor: " + r);
        ps.usePersonal = true;
        ps.words = PersonalWords.inMemory();

        // (b) Haqiqiy uz paketi: olibkeldim (SpaceSplitTest misoli), kursor so'zning har bir joyida
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
        LanguagePack uz = LanguagePack.load(Lang.UZ, op);
        Predictor p = new Predictor();
        p.use(uz);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        String full = "olibkeldim";
        for (int i = 1; i < full.length(); i++) {
            r = suggest(p, "Men bugun " + full.substring(0, i), full.substring(i) + " uyga");
            expect(!r.isEmpty() && r.get(0).equals("olib keldim"),
                    "uz: " + full.substring(0, i) + "|" + full.substring(i) + " → o'rtada olib keldim: " + r);
        }
        got = pick("Men bugun olib", "keldim uyga", "olib keldim");
        expect("Men bugun olib keldim |uyga".equals(got), "uz: almashtirish natijasi: " + got);
        // so'z ichida tuzatish (F3 o'zi) va bo'linish bir-biriga xalal bermaydi
        r = suggest(p, "Bugun mak", "tbga bordim");
        expect(r.contains("maktabga") && !hasSplit(r), "uz: mak|tbga → maktabga, bo'linish yo'q: " + r);
        // to'g'ri qo'shimchali/yasama so'z ichida kursor — bo'linmaydi (Suffixes va GLUE butun so'z bo'yicha)
        for (String[] w : new String[][]{{"universitet", "larimizda"}, {"kel", "ayotganlarimizdan"}, {"yoz", "moqdaman"}, {"kitob", "xon"}}) {
            r = suggest(p, "Biz " + w[0], w[1] + " ekan");
            expect(!hasSplit(r), "uz: " + w[0] + "|" + w[1] + " — bo'linmaydi: " + r);
        }
    }

    /**
     * AlifboIME.pickRecorrect simulyatsiyasi: deleteSurroundingText(left, right) + commitText(word, 1 + skipAfter).
     * Natija = before − left + word + after − right; kursor so'z oxirida (+1 — keyingi bo'sh joydan keyin).
     */
    static void integrity() {
        Random rnd = new Random(42);
        String[] words = {"salom", "dunyo", "o'zbek", "maʼno", "kitob", "Toşkent", "çiroyli", "töğri", "мактаб", "привет",
                "hello", "it's", "12", "a", "x"};
        String[] seps = {" ", ", ", ". ", "\n", " — ", "! ", "?", " (", ") ", " ", "»", ""};
        int checked = 0, ok = 0;
        for (int t = 0; t < 2000; t++) {
            StringBuilder sb = new StringBuilder();
            int n = 1 + rnd.nextInt(8);
            for (int i = 0; i < n; i++) sb.append(words[rnd.nextInt(words.length)]).append(seps[rnd.nextInt(seps.length)]);
            String text = sb.toString();
            int cur = rnd.nextInt(text.length() + 1);
            String full = text.substring(0, cur), rest = text.substring(cur);
            String before = full.length() > Predictor.WINDOW ? full.substring(full.length() - Predictor.WINDOW) : full;
            String after = rest.length() > WordAtCursor.AFTER_WINDOW ? rest.substring(0, WordAtCursor.AFTER_WINDOW) : rest;
            WordAtCursor r = WordAtCursor.find(before, after);
            if (r == null) continue;
            checked++;
            String word = "YANGI";
            // IME simulyatsiyasi
            String out = full.substring(0, cur - r.left.length()) + word + rest.substring(r.right.length());
            int caret = cur - r.left.length() + word.length() + r.skipAfter();
            // kutilgan: butun so'z chegaralari mustaqil hisoblanadi
            int a = cur, b = cur;
            while (a > 0 && WordAtCursor.wordChar(text.charAt(a - 1))) a--;
            while (a < cur && Suggester.norm(text.charAt(a)) == '\'') a++;
            while (b < text.length() && WordAtCursor.wordChar(text.charAt(b))) b++;
            while (b > cur && Suggester.norm(text.charAt(b - 1)) == '\'') b--;
            String expected = text.substring(0, a) + word + text.substring(b);
            int expCaret = a + word.length() + (b < text.length() && (text.charAt(b) == ' ' || text.charAt(b) == ' ') ? 1 : 0);
            boolean good = out.equals(expected) && caret == expCaret && caret <= out.length()
                    && out.length() == text.length() - (b - a) + word.length()
                    && (text.contains("  ") || !out.contains("  "));   // ikki bo'sh joy paydo bo'lmaydi
            if (good) ok++;
            else System.out.println("  [" + text.replace("\n", "\\n") + "] @" + cur + " → [" + out + "] " + caret);
        }
        expect(checked > 500 && ok == checked, "matn butunligi 100% (" + ok + "/" + checked + ")");
    }
}
