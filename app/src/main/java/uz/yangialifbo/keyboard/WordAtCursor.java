package uz.yangialifbo.keyboard;

/**
 * Söz ustida tuzatiş (1.7.0 F3): kursor so'z ichida (`mak|tbga`) yoki so'z oxirida, undan keyin matn bor (`salom| dunyo`) —
 * takliflar butun so'z uchun hisoblanadi va tanlansa butun so'z almashadi. Android'siz — test qilinadi.
 * So'z belgisi — Suggester.currentWord bilan bir xil qoida (harf yoki apostrof); chap bo'lak = Suggester.currentWord(before).
 * Kursordan keyin ko'pi bilan AFTER_WINDOW (32) belgi o'qiladi (D-049) — faqat xotirada, keyingi yangilanishgacha.
 */
final class WordAtCursor {
    static final int AFTER_WINDOW = 32, MAX_WORD = 32;
    /** So'z oxiridan keyin kelishi mumkin bo'lgan belgilar (bo'sh joydan tashqari) — `salom|, dunyo` */
    private static final String CLOSERS = ".,!?;:)»\"”…";

    final String left, right;          // kursordan oldingi va keyingi so'z bo'laklari (left bo'sh emas)
    final char next;                   // so'zdan keyingi belgi (0 — matn oxiri)

    private WordAtCursor(String left, String right, char next) {
        this.left = left;
        this.right = right;
        this.next = next;
    }

    static boolean wordChar(char c) { return Character.isLetter(c) || Suggester.norm(c) == '\''; }

    /**
     * null — kursor so'zda emas, left bo'sh, so'z > MAX_WORD, after == null yoki bo'sh (matn oxiri — oddiy yo'l),
     * so'z o'qilgan oyna chegarasida kesilgan bo'lishi mumkin, yoki so'zdan keyin raqam/boshqa belgi.
     */
    static WordAtCursor find(CharSequence before, CharSequence after) {
        if (before == null || after == null || after.length() == 0) return null;
        String left = Suggester.currentWord(before);
        if (left.isEmpty()) return null;
        int n = after.length(), i = 0;
        while (i < n && wordChar(after.charAt(i))) i++;
        // So'z oynaning oxirigacha davom etdi — davomi ko'rinmaydi, butun so'z noma'lum
        if (i == n && n >= AFTER_WINDOW) return null;
        // oxiridagi apostroflar so'zga kirmaydi ('salom' → salom); next — kesilgan apostrof bo'ladi
        int j = i;
        while (j > 0 && Suggester.norm(after.charAt(j - 1)) == '\'') j--;
        String right = after.subSequence(0, j).toString();
        if (left.length() + right.length() > MAX_WORD) return null;
        char next = j < n ? after.charAt(j) : 0;
        // NBSP — Character.isWhitespace da yo'q, alohida
        if (right.isEmpty() && !Character.isWhitespace(next) && next != ' ' && CLOSERS.indexOf(next) < 0) return null;
        return new WordAtCursor(left, right, next);
    }

    String word() { return left + right; }

    /** Kursor so'z ichida (o'ng bo'lak bor). false — so'z oxirida, keyin bo'sh joy yoki tinish belgisi. */
    boolean inside() { return !right.isEmpty(); }

    /** Predictor.context uchun: before + right (so'z kursor oxirida turgandek). */
    String contextText(CharSequence before) { return before.toString() + right; }

    /** Tanlangan so'zdan keyin kursor qancha suriladi: next bo'sh joy bo'lsa +1 (ikkinchi bo'sh joy qo'shilmaydi), aks holda 0. */
    int skipAfter() { return next == ' ' || next == ' ' ? 1 : 0; }

    /** pickRecorrect qayta tekshiruvi: matn ko'rsatilgandan keyin o'zgarmaganmi. */
    boolean same(WordAtCursor o) {
        return o != null && o.left.equals(left) && o.right.equals(right) && o.next == next;
    }
}
