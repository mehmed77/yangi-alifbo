package uz.yangialifbo.keyboard;

/**
 * Matnni yangi alifboga o'girish: o'zbek kirill (Тошкент → Toşkent) va eski lotin (o'/g'/sh/ch → ö/ğ/ş/ç).
 * Sof funksiya — holatsiz, Android'siz. Faqat foydalanuvchi asboblar panelidagi "Aa" ni bosganda chaqiriladi.
 *
 * Kirill qoidalari (1995 yilgi lotin imlosi, ş ç ö ğ bilan):
 *   е — so'z boshida, unli, ъ yoki ь dan keyin "ye", aks holda "e"  (ер → yer, поезд → poyezd, кетди → ketdi)
 *   ц — so'z boshida va undoshdan keyin "s", unlidan keyin "ts"     (цирк → sirk, милиция → militsiya)
 *   ё → yo, ю → yu, я → ya, ў → ö, ғ → ğ, ш/щ → ş, ч → ç, қ → q, ҳ → h, х → x, ъ → ', ь → (tushadi), ы → i, э → e
 *   сҳ → s'h (Исҳоқ → Is'hoq — aks holda "sh" ş bo'lib o'qiladi)
 *   Bosh harf: Шаҳар → Şahar, ЮНУС → YUNUS (butun so'z katta bo'lsa, ikki harfli moslik ham katta).
 * Sayt manzili va email (://, @, www.) o'zgarmaydi.
 */
final class Transliterator {
    private Transliterator() {}

    private static final String CYR = "абвгғдеёжзийкқлмноўпрстуфхҳцчшщъыьэюя";
    private static final String[] LAT = {
        "a", "b", "v", "g", "ğ", "d", null, "yo", "j", "z", "i", "y", "k", "q", "l", "m", "n", "o", "ö", "p", "r",
        "s", "t", "u", "f", "x", "h", null, "ç", "ş", "ş", "'", "i", "", "e", "yu", "ya"
    };
    private static final String VOWELS = "аеёиоуўэюяыaeiouö";

    static boolean isCyrillic(char c) { return CYR.indexOf(Character.toLowerCase(c)) >= 0; }

    /** Butun matnni o'giradi. O'zgaradigan narsa bo'lmasa — xuddi o'sha matn qaytadi. */
    static String convert(CharSequence s) {
        int n = s.length();
        StringBuilder out = new StringBuilder(n + 16);
        int i = 0;
        while (i < n) {
            if (i == 0 || Character.isWhitespace(s.charAt(i - 1))) {
                int e = i;
                while (e < n && !Character.isWhitespace(s.charAt(e))) e++;
                if (technical(s, i, e)) { out.append(s, i, e); i = e; continue; }
            }
            char c = s.charAt(i);
            if (isCyrillic(c)) { i += cyrillic(s, i, out); continue; }
            char r = i + 1 < n ? Engine.combine(c, s.charAt(i + 1)) : 0;
            if (r != 0) { out.append(r); i += 2; }
            else { out.append(c); i++; }
        }
        return out.toString();
    }

    /** Sayt manzili yoki email — tegilmaydi. */
    private static boolean technical(CharSequence s, int from, int to) {
        String t = s.subSequence(from, to).toString().toLowerCase(java.util.Locale.ROOT);
        return t.indexOf('@') >= 0 || t.contains("://") || t.startsWith("www.");
    }

    /** Bitta kirill harfini (yoki "сҳ" juftini) yozadi; nechta belgi ishlatilganini qaytaradi. */
    private static int cyrillic(CharSequence s, int i, StringBuilder out) {
        char c = s.charAt(i), lc = Character.toLowerCase(c);
        char prev = i > 0 ? s.charAt(i - 1) : 0, next = i + 1 < s.length() ? s.charAt(i + 1) : 0;
        boolean up = Character.isUpperCase(c);
        if (lc == 'с' && Character.toLowerCase(next) == 'ҳ') {
            out.append(up ? 'S' : 's').append('\'').append(Character.isUpperCase(next) ? 'H' : 'h');
            return 2;
        }
        // Katta harf: butun so'z katta (ЮНУС) — hammasi katta; aks holda faqat birinchisi (Юнус → Yunus)
        boolean allCaps = Character.isUpperCase(next) || (Character.isUpperCase(prev) && !Character.isLowerCase(next));
        out.append(letter(c, prev, allCaps));
        return 1;
    }

    /**
     * Bitta kirill harfi → lotin, oldingi belgiga qarab (prev — kirill yoki allaqachon o'girilgan lotin belgi, 0 — matn boshi).
     * @param allCaps katta harf bo'lsa: ikki harfli moslik ham katta (Ё → YO), aks holda faqat birinchisi (Ё → Yo)
     */
    static String letter(char c, char prev, boolean allCaps) {
        char lc = Character.toLowerCase(c);
        boolean up = Character.isUpperCase(c);
        String lat;
        if (lc == 'е') lat = wordStart(prev) || isVowel(prev) || "ъь'".indexOf(Character.toLowerCase(prev)) >= 0 ? "ye" : "e";
        else if (lc == 'ц') lat = isVowel(prev) ? "ts" : "s";
        else if (CYR.indexOf(lc) >= 0) lat = LAT[CYR.indexOf(lc)];
        else return String.valueOf(c);
        if (!up || lat.isEmpty() || lat.equals("'")) return lat;
        if (allCaps || lat.length() == 1) return lat.toUpperCase(java.util.Locale.ROOT);
        return Character.toUpperCase(lat.charAt(0)) + lat.substring(1);
    }

    /**
     * "Kirillda yozing — yangi lotinda chiqsin" rejimi: tugmada bosilgan kirill harf → maydonga tushadigan lotin matn.
     * prev — maydonda kursordan oldingi belgi (allaqachon lotinda). с dan keyingi ҳ — "'h" (Is'hoq: "sh" ş bo'lib o'qilmasin).
     * Unlilar ro'yxatida lotin harflari ham bor — е/ц qoidasi lotin matn ustida ham to'g'ri ishlaydi.
     */
    static String typed(char prev, char c, boolean capsLock) {
        if (Character.toLowerCase(c) == 'ҳ' && (prev == 's' || prev == 'S'))
            return Character.isUpperCase(c) ? "'H" : "'h";
        return letter(c, prev, capsLock);
    }

    private static boolean wordStart(char prev) { return prev == 0 || !Character.isLetter(prev); }

    private static boolean isVowel(char c) { return c != 0 && VOWELS.indexOf(Character.toLowerCase(c)) >= 0; }
}
