package uz.yangialifbo.keyboard;

/**
 * Konvertatsiya qoidalari (Windows versiyasidagi engine.c bilan bir xil).
 *   sh -> ş   ch -> ç   o' -> ö   g' -> ğ   (bosh harflar ham)
 * Hech qanday holat, tarmoq yoki xotira ishlatmaydi — sof funksiya.
 */
public final class Engine {
    private Engine() {}

    public static boolean isApostrophe(char c) {
        return c == '\'' || c == '`' || c == '‘' || c == '’' || c == 'ʻ' || c == 'ʼ';
    }

    /** Ikki belgidan yangi harf hosil bo'lsa — uni qaytaradi, aks holda 0. */
    public static char combine(char first, char second) {
        boolean up = first >= 'A' && first <= 'Z';
        char f = up ? (char) (first + 32) : first;
        if (second == 'h' || second == 'H') {
            if (f == 's') return up ? 'Ş' : 'ş';   // Ş ş
            if (f == 'c') return up ? 'Ç' : 'ç';   // Ç ç
            return 0;
        }
        if (isApostrophe(second)) {
            if (f == 'o') return up ? 'Ö' : 'ö';   // Ö ö
            if (f == 'g') return up ? 'Ğ' : 'ğ';   // Ğ ğ
        }
        return 0;
    }

    /** Butun matnni yangi alifboga o'giradi. */
    public static String convertText(CharSequence s) {
        StringBuilder out = new StringBuilder(s.length());
        int i = 0, n = s.length();
        while (i < n) {
            char r = (i + 1 < n) ? combine(s.charAt(i), s.charAt(i + 1)) : 0;
            if (r != 0) { out.append(r); i += 2; }
            else out.append(s.charAt(i++));
        }
        return out.toString();
    }
}
