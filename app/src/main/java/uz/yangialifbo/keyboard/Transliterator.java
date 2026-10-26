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
 *
 * Teskari yo'nalishlar ("Aa" bosib turilganda): yangi lotin → Ўзбекча (toCyrillic) va → eski lotin oʻ gʻ sh ch (toOldLatin).
 * Aralash yozuvli so'z (Тoшкент — "о" lotin): fixMixed — bir yozuvga keltirilgan shakl (faqat taklif).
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

    /** "Aa" yo'nalishlari: yangi lotin (asosiy), Ўзбекча, eski lotin. */
    static final int TO_NEW = 0, TO_CYRILLIC = 1, TO_OLD = 2;

    /** @param tutuq so'z ichidagi apostrof (ъ, ma'no, Is'hoq) — rasmiy tutuq belgisi ʼ (U+02BC) */
    static String convert(CharSequence s, int mode, boolean tutuq) {
        if (mode == TO_CYRILLIC) return toCyrillic(s);
        if (mode == TO_OLD) return toOldLatin(s);
        return convert(s, tutuq);
    }

    /** Butun matnni o'giradi. O'zgaradigan narsa bo'lmasa — xuddi o'sha matn qaytadi. */
    static String convert(CharSequence s) { return convert(s, false); }

    static String convert(CharSequence s, boolean tutuq) {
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
            if (isCyrillic(c)) {
                int from = out.length();
                i += cyrillic(s, i, out);
                if (tutuq) for (int k = from; k < out.length(); k++) if (out.charAt(k) == '\'') out.setCharAt(k, TUTUQ);
                continue;
            }
            char r = i + 1 < n ? Engine.combine(c, s.charAt(i + 1)) : 0;
            if (r != 0) { out.append(r); i += 2; }
            else if (tutuq && Engine.isApostrophe(c) && c != TUTUQ && betweenLetters(out, s, i)) { out.append(TUTUQ); i++; }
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

    /** Rasmiy tutuq belgisi (2026 yilgi alifbo qonuni: 28 harf + 1 tutuq belgisi). */
    static final char TUTUQ = 'ʼ';

    /** Apostrof ikki harf orasidami (ma'no) — tirnoq emas ('salom'). out — allaqachon yozilgan qism. */
    private static boolean betweenLetters(CharSequence out, CharSequence s, int i) {
        return out.length() > 0 && Character.isLetter(out.charAt(out.length() - 1))
                && i + 1 < s.length() && Character.isLetter(s.charAt(i + 1));
    }

    // ---------- teskari yo'nalishlar ----------
    /** Bitta so'z (bo'sh joysiz bo'lak) uchun o'girish. */
    private interface WordMap { String map(String w); }

    /** Matnni bo'sh joylar bo'yicha bo'laklarga ajratib o'giradi; sayt manzili va email tegilmaydi. */
    private static String perWord(CharSequence s, WordMap m) {
        int n = s.length();
        StringBuilder out = new StringBuilder(n + 16);
        int i = 0;
        while (i < n) {
            if (Character.isWhitespace(s.charAt(i))) { out.append(s.charAt(i++)); continue; }
            int e = i;
            while (e < n && !Character.isWhitespace(s.charAt(e))) e++;
            String w = s.subSequence(i, e).toString();
            out.append(technical(s, i, e) ? w : m.map(w));
            i = e;
        }
        return out.toString();
    }

    private static final String LAT_SRC = "abcdfghijklmnopqrstuvwxyzşçöğ";
    private static final String CYR_DST = "абсдфгҳижклмнопқрстуввхйзшчўғ";

    /**
     * Yangi (yoki eski) lotin → Ўзбекча: yo/yu/ya → ё/ю/я, ye → е (so'z boshi, unlidan keyin), e → э (so'z boshi,
     * unlidan keyin), h → ҳ, x → х, ʼ → ъ (ikki harf orasida), s'h → сҳ, -tsiya → -ция. Kirill harflar o'zgarmaydi.
     * Lug'atsiz qoida: "sirk" (цирк) kabi so'zlar tiklanmaydi (D-030).
     */
    static String toCyrillic(CharSequence s) {
        return perWord(s, new WordMap() {
            @Override public String map(String w) { return cyrWord(Engine.convertText(w)); }
        });
    }

    private static String cyrWord(String w) {
        int n = w.length();
        StringBuilder out = new StringBuilder(n);
        int i = 0;
        while (i < n) {
            char c = w.charAt(i), lc = Character.toLowerCase(c);
            char prev = i > 0 ? w.charAt(i - 1) : 0, next = i + 1 < n ? w.charAt(i + 1) : 0, ln = Character.toLowerCase(next);
            boolean allCaps = Character.isUpperCase(next) || (Character.isUpperCase(prev) && !Character.isLowerCase(next));
            String cy = null;
            int used = 1;
            if (lc == 'y' && (ln == 'o' || ln == 'u' || ln == 'a')) { cy = ln == 'o' ? "ё" : ln == 'u' ? "ю" : "я"; used = 2; }
            else if (lc == 'y' && ln == 'e' && (wordStart(prev) || isVowel(prev))) { cy = "е"; used = 2; }
            else if (lc == 't' && w.regionMatches(true, i, "tsiya", 0, 5)) { cy = "ц"; used = 2; }
            else if (lc == 's' && Engine.isApostrophe(next) && i + 2 < n && Character.toLowerCase(w.charAt(i + 2)) == 'h') {
                cy = "сҳ"; used = 3;
                allCaps = Character.isUpperCase(w.charAt(i + 2));
            }
            else if (lc == 'e') cy = wordStart(prev) || isVowel(prev) ? "э" : "е";
            else if (Engine.isApostrophe(c)) {
                // ъ: ikki harf orasida; tutuq ʼ — so'z oxirida ham (тобеъ → tobeʼ → тобеъ). Oddiy ' so'z oxirida — tirnoq
                boolean hard = Character.isLetter(prev) && (Character.isLetter(next) || c == TUTUQ);
                cy = !hard ? String.valueOf(c) : Character.isUpperCase(prev) && !Character.isLowerCase(next) ? "Ъ" : "ъ";
            }
            else if (LAT_SRC.indexOf(lc) >= 0) cy = String.valueOf(CYR_DST.charAt(LAT_SRC.indexOf(lc)));
            if (cy == null) { out.append(c); i++; continue; }
            if (Character.isUpperCase(c))
                cy = allCaps || cy.length() == 1 ? cy.toUpperCase(java.util.Locale.ROOT) : Character.toUpperCase(cy.charAt(0)) + cy.substring(1);
            out.append(cy);
            i += used;
        }
        return out.toString();
    }

    /**
     * Yangi lotin (yoki kirill) → eski lotin (1995–2026): ş → sh, ç → ch, ö → oʻ, ğ → gʻ (ʻ — U+02BB, rasmiy belgi).
     * Kirill matn avval yangi lotinga o'giriladi. Tutuq belgisi ʼ o'zgarmaydi (eski imloda ham shu belgi).
     */
    static String toOldLatin(CharSequence s) {
        return perWord(convert(s, true), new WordMap() {
            @Override public String map(String w) {
                StringBuilder out = new StringBuilder(w.length() + 4);
                for (int i = 0; i < w.length(); i++) {
                    char c = w.charAt(i), lc = Character.toLowerCase(c);
                    String o = lc == 'ş' ? "sh" : lc == 'ç' ? "ch" : lc == 'ö' ? "oʻ" : lc == 'ğ' ? "gʻ" : null;
                    if (o == null) { out.append(c); continue; }
                    char prev = i > 0 ? w.charAt(i - 1) : 0, next = i + 1 < w.length() ? w.charAt(i + 1) : 0;
                    boolean allCaps = Character.isUpperCase(next) || (Character.isUpperCase(prev) && !Character.isLowerCase(next));
                    if (Character.isUpperCase(c))
                        o = allCaps ? o.toUpperCase(java.util.Locale.ROOT) : Character.toUpperCase(o.charAt(0)) + o.substring(1);
                    out.append(o);
                }
                return out.toString();
            }
        });
    }

    // ---------- aralash yozuv (gomogliflar) ----------
    // Ko'rinishi bir xil lotin va kirill harflar: "Тoшкент" (o — lotin) ko'zga to'g'ri, lekin qidiruvda topilmaydi
    private static final String HOMO_LAT = "aceopxyABCEHKMOPTX", HOMO_CYR = "асеорхуАВСЕНКМОРТХ";

    /**
     * So'zda lotin va kirill harflar aralash bo'lsa — bir yozuvga keltirilgan shakli, aks holda null.
     * Yozuv o'ziga xos harflar (boshqa yozuvdagiga o'xshamaydigan) bo'yicha tanlanadi. Ikkala yozuvda ham o'ziga xos
     * harf bo'lsa (tuzatib bo'lmaydi) yoki faqat o'xshash harflar, teng sonda bo'lsa — null.
     */
    static String fixMixed(String w) {
        int latOwn = 0, cyrOwn = 0, lat = 0, cyr = 0;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (!Character.isLetter(c)) continue;
            if (c >= 0x400 && c <= 0x4FF) { cyr++; if (HOMO_CYR.indexOf(c) < 0) cyrOwn++; }
            else if (c < 0x250) { lat++; if (HOMO_LAT.indexOf(c) < 0) latOwn++; }
        }
        if (lat == 0 || cyr == 0 || (latOwn > 0 && cyrOwn > 0)) return null;
        if (latOwn == 0 && cyrOwn == 0 && cyr == lat) return null;
        boolean toCyr = cyrOwn > 0 || (latOwn == 0 && cyr > lat);
        String from = toCyr ? HOMO_LAT : HOMO_CYR, to = toCyr ? HOMO_CYR : HOMO_LAT;
        StringBuilder sb = new StringBuilder(w.length());
        for (int i = 0; i < w.length(); i++) {
            int k = from.indexOf(w.charAt(i));
            sb.append(k >= 0 ? to.charAt(k) : w.charAt(i));
        }
        return sb.toString();
    }

    /** ʼ va ʻ Unicode'da "harf" (Lm) — lekin tutuqdan keyin ham so'z boshidagidek: obʼyekt → объект, beʼetibor → беъэтибор. */
    private static boolean wordStart(char prev) { return prev == 0 || !Character.isLetter(prev) || Engine.isApostrophe(prev); }

    private static boolean isVowel(char c) { return c != 0 && VOWELS.indexOf(Character.toLowerCase(c)) >= 0; }
}
