package uz.yangialifbo.keyboard;

import java.util.Locale;

/**
 * Summa/son so'z bilan (Android'siz, holatsiz): kursordan oldingi raqam → "bir million ikki yuz ellik ming",
 * hujjat shakli "1250000 (bir million ikki yuz ellik ming) söm". Tillar: uz (yangi alifbo), uzc (uz → kirill),
 * ru (jins va ko'plik bilan), en. Qoidalar kodda, assets yo'q. Hech narsa saqlanmaydi.
 *
 * Soxta ishga tushmasligi uchun `trailing` karta, telefon, sana, vaqt, ali1990, A-123 kabilarni rad etadi.
 */
final class NumberWords {

    /** Kursordan oldin shuncha belgi o'qiladi (eng uzun son: 15 raqam + 4 bo'sh joy + kasr = 22). */
    static final int WINDOW = 32;
    /** Eng katta son — 999 trillion (15 raqam). */
    static final long MAX = 999_999_999_999_999L;

    /** Kursordan oldingi matn oxiridagi raqam. */
    static final class Amount {
        final long whole;
        final int cents;    // -1 — kasr yo'q
        final int start;    // before ichidagi boshi
        final int length;   // bo'sh joy va kasr bilan birga

        Amount(long whole, int cents, int start, int length) {
            this.whole = whole; this.cents = cents; this.start = start; this.length = length;
        }
    }

    private NumberWords() {}

    private static boolean digit(char c) { return c >= '0' && c <= '9'; }
    private static boolean space(char c) { return c == ' ' || c == ' ' || c == ' '; }

    /**
     * Matn oxiridagi summa; topilmasa null. Qoidalar: raqamlar (bo'sh joy bilan bo'lsa — faqat 1 250 000 kabi uçtalik
     * guruhlar), ixtiyoriy kasr ",50" / ".50" (aynan 2 raqam); butun qism ≥ 100 yoki vergulli kasr bor (nuqtali kasrda
     * ham ≥ 100 — 26.10 sana, 10.30 vaqt emas); 007 kabi 0 bilan boshlangan va 15 raqamdan uzun son rad etiladi.
     * Raqamdan oldin faqat matn boshi, bo'sh joy, yangi qator yoki ( « " „ “ turishi mumkin.
     */
    static Amount trailing(CharSequence before) {
        if (before == null) return null;
        int n = before.length();
        if (n == 0 || !digit(before.charAt(n - 1))) return null;
        int end = n, cents = -1;
        char sep = 0;
        if (n >= 4 && digit(before.charAt(n - 2)) && (before.charAt(n - 3) == ',' || before.charAt(n - 3) == '.')
                && digit(before.charAt(n - 4))) {
            sep = before.charAt(n - 3);
            cents = (before.charAt(n - 2) - '0') * 10 + (before.charAt(n - 1) - '0');
            end = n - 3;
        }
        // Butun qism: raqamlar va ikki raqam orasidagi bitta bo'sh joy
        int i = end;
        while (i > 0) {
            char c = before.charAt(i - 1);
            if (digit(c)) i--;
            else if (space(c) && i - 2 >= 0 && digit(before.charAt(i - 2)) && digit(before.charAt(i))) i--;
            else break;
        }
        int start = i;
        // Raqamdan oldingi belgi
        if (start > 0) {
            char p = before.charAt(start - 1);
            if (!(space(p) || p == '\n' || "(«\"„“".indexOf(p) >= 0)) return null;
            int j = start - 1;
            while (j >= 0 && space(before.charAt(j))) j--;
            if (j >= 0 && j < start - 1 && digit(before.charAt(j))) return null;   // "12  500" — noto'g'ri guruh
        } else if (n >= WINDOW) return null;   // oyna to'la — undan oldin nima borligini bilmaymiz (karta davomi bo'lishi mumkin)
        // Guruhlar: bo'sh joy bo'lsa \d{1,3}( \d{3})+
        int digits = 0, group = 0, groups = 0, first = -1;
        long whole = 0;
        for (int k = start; k < end; k++) {
            char c = before.charAt(k);
            if (space(c)) {
                if (groups == 0 ? group > 3 : group != 3) return null;
                groups++;
                group = 0;
                continue;
            }
            if (first < 0) first = c - '0';
            digits++;
            group++;
            if (digits > 15) return null;
            whole = whole * 10 + (c - '0');
        }
        if (groups > 0 && group != 3) return null;
        if (digits > 1 && first == 0) return null;                 // 007, 0012
        if (whole < 100 && (cents < 0 || sep == '.')) return null; // 12, 26.10
        if (whole == 0) return null;                               // 0,50 — "(nol) söm" emas
        return new Amount(whole, cents, start, n - start);
    }

    /** formal=false (so'zlashuv): "yuz", "ming"; formal=true (hujjat/bank): "bir yuz", "bir ming". */
    static String words(long n, String langId) { return words(n, langId, false); }

    /** Son so'z bilan; n < 0 yoki n > MAX, noma'lum til — null. formal faqat o'zbekchada farq qiladi. */
    static String words(long n, String langId, boolean formal) {
        if (n < 0 || n > MAX || langId == null) return null;
        if ("uz".equals(langId)) return uz(n, formal);
        if ("uzc".equals(langId)) return Transliterator.toCyrillic(uz(n, formal));
        if ("ru".equals(langId)) return ru(n);
        if ("en".equals(langId)) return en(n);
        return null;
    }

    /** Tugma yozuvi (o'ng zona): "(…) söm", "(…) сўм", "(…) сум", "( … )". */
    static String actionLabel(String langId) {
        if ("uzc".equals(langId)) return "(…) сўм";
        if ("ru".equals(langId)) return "(…) сум";
        if ("en".equals(langId)) return "( … )";
        return "(…) söm";
    }

    /** O'ng tugmaning TalkBack nomi (tugma yozuvi qavs bo'lgani uchun alohida). */
    static String actionName(String langId) {
        if ("uzc".equals(langId)) return "Сўм билан қўшиш";
        if ("ru".equals(langId)) return "Добавить прописью";
        if ("en".equals(langId)) return "Add in words";
        return "Söm bilan qöşiş";
    }

    /**
     * Raqamdan keyin qo'shiladigan matn (hujjat uslubi, kichik harf): "(uç yuz ellik ming) söm 50 tiyin";
     * ru — "(…) сумов 50 тийинов"; en — "(… and 50/100)". 0 tiyin yozilmaydi, 1–9 — ikki xonali (02 tiyin).
     */
    static String currency(Amount a, String langId) {
        if (a == null) return null;
        String w = words(a.whole, langId, true);
        if (w == null) return null;
        boolean c = a.cents > 0;
        String cc = (a.cents < 10 ? "0" : "") + a.cents;   // hujjatda ikki xonali: 02 tiyin
        if ("ru".equals(langId))
            return "(" + w + ") " + ruForm(a.whole, "сум", "сума", "сумов")
                    + (c ? " " + cc + " " + ruForm(a.cents, "тийин", "тийина", "тийинов") : "");
        if ("en".equals(langId)) return "(" + w + (c ? " and " + cc + "/100" : "") + ")";
        if ("uzc".equals(langId)) return "(" + w + ") сўм" + (c ? " " + cc + " тийин" : "");
        return "(" + w + ") söm" + (c ? " " + cc + " tiyin" : "");
    }

    /** Birinchi harf katta (gap boshi): "bir ming" → "Bir ming". */
    static String capitalizeFirst(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }

    // ---------- o'zbekcha (yangi alifbo) ----------
    private static final String[] UZ_ONES = {"", "bir", "ikki", "uç", "tört", "beş", "olti", "yetti", "sakkiz", "töqqiz"};
    private static final String[] UZ_TENS = {"", "ön", "yigirma", "öttiz", "qirq", "ellik", "oltmiş", "yetmiş", "sakson", "töqson"};
    private static final String[] UZ_SCALE = {"", "ming", "million", "milliard", "trillion"};

    private static String uz(long n, boolean formal) {
        if (n == 0) return "nol";
        StringBuilder b = new StringBuilder();
        long div = 1_000_000_000_000L;
        for (int s = 4; s >= 0; s--, div /= 1000) {
            int g = (int) (n / div % 1000);
            if (g == 0) continue;
            int h = g / 100, t = g / 10 % 10, o = g % 10;
            // So'zlashuvda "bir" tushadi: yuz ellik, ming yuz, ikki ming yuz (lekin "yigirma bir ming", "bir million")
            if (h > 0) { if (h > 1 || formal) add(b, UZ_ONES[h]); add(b, "yuz"); }
            if (t > 0) add(b, UZ_TENS[t]);
            if (o > 0 && !(o == 1 && g == 1 && s == 1 && !formal)) add(b, UZ_ONES[o]);
            if (s > 0) add(b, UZ_SCALE[s]);
        }
        return b.toString();
    }

    private static StringBuilder add(StringBuilder b, String w) {
        if (b.length() > 0) b.append(' ');
        return b.append(w);
    }

    // ---------- ruscha ----------
    private static final String[] RU_ONES_M = {"", "один", "два", "три", "четыре", "пять", "шесть", "семь", "восемь", "девять"};
    private static final String[] RU_ONES_F = {"", "одна", "две", "три", "четыре", "пять", "шесть", "семь", "восемь", "девять"};
    private static final String[] RU_TEENS = {"десять", "одиннадцать", "двенадцать", "тринадцать", "четырнадцать", "пятнадцать",
            "шестнадцать", "семнадцать", "восемнадцать", "девятнадцать"};
    private static final String[] RU_TENS = {"", "", "двадцать", "тридцать", "сорок", "пятьдесят", "шестьдесят", "семьдесят",
            "восемьдесят", "девяносто"};
    private static final String[] RU_HUNDREDS = {"", "сто", "двести", "триста", "четыреста", "пятьсот", "шестьсот", "семьсот",
            "восемьсот", "девятьсот"};
    // ming — ayol jinsi, qolganlari erkak
    private static final String[][] RU_SCALE = {
            {"тысяча", "тысячи", "тысяч"}, {"миллион", "миллиона", "миллионов"},
            {"миллиард", "миллиарда", "миллиардов"}, {"триллион", "триллиона", "триллионов"}};

    /** Ruscha ko'plik: 1, 21 → one; 2–4, 22 → few; 0, 5–20, 11–14 → many. */
    static String ruForm(long n, String one, String few, String many) {
        long m100 = n % 100, m10 = n % 10;
        if (m100 >= 11 && m100 <= 14) return many;
        if (m10 == 1) return one;
        if (m10 >= 2 && m10 <= 4) return few;
        return many;
    }

    private static String ru(long n) {
        if (n == 0) return "ноль";
        StringBuilder b = new StringBuilder();
        long div = 1_000_000_000_000L;
        for (int s = 4; s >= 0; s--, div /= 1000) {
            int g = (int) (n / div % 1000);
            if (g == 0) continue;
            int h = g / 100, t = g / 10 % 10, o = g % 10;
            if (h > 0) add(b, RU_HUNDREDS[h]);
            if (t == 1) add(b, RU_TEENS[o]);
            else {
                if (t > 1) add(b, RU_TENS[t]);
                if (o > 0) add(b, s == 1 ? RU_ONES_F[o] : RU_ONES_M[o]);
            }
            if (s > 0) add(b, ruForm(g, RU_SCALE[s - 1][0], RU_SCALE[s - 1][1], RU_SCALE[s - 1][2]));
        }
        return b.toString();
    }

    // ---------- inglizcha ----------
    private static final String[] EN_ONES = {"", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
            "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"};
    private static final String[] EN_TENS = {"", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};
    private static final String[] EN_SCALE = {"", "thousand", "million", "billion", "trillion"};

    private static String en(long n) {
        if (n == 0) return "zero";
        StringBuilder b = new StringBuilder();
        long div = 1_000_000_000_000L;
        for (int s = 4; s >= 0; s--, div /= 1000) {
            int g = (int) (n / div % 1000);
            if (g == 0) continue;
            int h = g / 100, r = g % 100;
            if (h > 0) add(b, EN_ONES[h]).append(" hundred");
            if (r >= 20) {
                add(b, EN_TENS[r / 10]);
                if (r % 10 > 0) b.append('-').append(EN_ONES[r % 10]);
            } else if (r > 0) add(b, EN_ONES[r]);
            if (s > 0) add(b, EN_SCALE[s]);
        }
        return b.toString();
    }
}
