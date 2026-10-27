package uz.yangialifbo.keyboard;

import java.util.Random;

/** Söz ustida tuzatiş (1.7.0 F3, WordAtCursor): so'z chegaralari, kontekst, matn butunligi. Android'siz. */
public class WordAtCursorTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    public static void main(String[] a) {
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

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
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
