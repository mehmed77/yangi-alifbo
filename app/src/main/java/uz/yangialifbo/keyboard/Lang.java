package uz.yangialifbo.keyboard;

import java.util.Locale;

/**
 * Til tavsifi (til paketining o'zgarmas qismi): nomi, ma'lumot fayllari, tuzatish alifbosi, klaviatura qatorlari,
 * so'zni yagona ko'rinishga keltirish qoidasi. Android'siz — test qilinadi.
 * Ma'lumotlarning o'zi (lug'at, n-gram, qo'pol so'zlar) — LanguagePack.
 */
final class Lang {
    final String id;            // "uz", "uzc", "ru", "en" — Layouts.Layout.id bilan bir xil
    final String name;          // bo'sh joy tugmasidagi nomi
    final String words, ngrams, blocklist;   // assets fayllari (yo'q bo'lsa — takliflarsiz ishlaydi)
    final String personalSuffix;             // shaxsiy fayllar: "" — shaxsiy_sozlar.dat (1.0.x bilan bir xil), "ru" — shaxsiy_sozlar_ru.dat
    final String alphabet;      // tuzatish nomzodlari uchun harflar (kichik)
    final String[] rows;        // klaviatura harf qatorlari (qo'shni harflar — tuzatish bonusi)
    final float[] rowShift;     // har qatorning chapdan siljishi (tugma kengligida)
    final boolean oldLatin;     // eski lotin (o'/g'/sh/ch) yangi alifboga keltiriladi — faqat o'zbek lotin
    /**
     * Yozilgan so'z bilan boshlanadigan davom (korpusda uchragan) bo'lsa ham tuzatish taklif qilinadimi:
     * 0 — yo'q (o'zbek: agglyutinativ, davomlar ko'p — D-015); N — tuzatish davomdan kamida N baravar ko'p ishlatilsa
     * (ingliz/rus: "teh" → the, garchi lug'atda "tehran" bo'lsa ham).
     */
    final int contRatio;
    /** Emoji kalit so'zlari (assets). Ўзбекча — o'zbek lotin fayli: kirill so'z avval lotinga o'giriladi (Predictor.emojiFor). */
    final String emojiKw;

    Lang(String id, String name, String words, String ngrams, String blocklist, String personalSuffix,
         String alphabet, String[] rows, float[] rowShift, boolean oldLatin, int contRatio, String emojiKw) {
        this.id = id; this.name = name; this.words = words; this.ngrams = ngrams; this.blocklist = blocklist;
        this.personalSuffix = personalSuffix; this.alphabet = alphabet; this.rows = rows; this.rowShift = rowShift;
        this.oldLatin = oldLatin; this.contRatio = contRatio; this.emojiKw = emojiKw;
    }

    static final Lang UZ = new Lang("uz", "Özbekça", "uz_words.txt", "uz_ngrams.txt", "blocklist.txt", "",
            "abcdefghijklmnopqrstuvwxyzöğşç'", new String[]{"qwertyuiopö", "asdfghjklğ", "zxcvbnmç"},
            new float[]{0f, 0.5f, 1.5f}, true, 0, "emoji_kw_uz.txt");
    static final Lang UZ_CYRL = new Lang("uzc", "Ўзбекча", "uzc_words.txt", "uzc_ngrams.txt", "uzc_blocklist.txt", "uzc",
            "абвгдежзийклмнопрстуфхцчшъьэюяўқғҳ", new String[]{"йцукенгшўзхҳ", "фқвапролджэғ", "ячсмитьбю"},
            new float[]{0f, 0f, 1.5f}, false, 0, "emoji_kw_uz.txt");
    static final Lang RU = new Lang("ru", "Русский", "ru_words.txt", "ru_ngrams.txt", "ru_blocklist.txt", "ru",
            "абвгдежзийклмнопрстуфхцчшщъыьэюя", new String[]{"йцукенгшщзх", "фывапролджэ", "ячсмитьбю"},
            new float[]{0f, 0f, 1f}, false, 50, "emoji_kw_ru.txt");
    static final Lang EN = new Lang("en", "English", "en_words.txt", "en_ngrams.txt", "en_blocklist.txt", "en",
            "abcdefghijklmnopqrstuvwxyz'", new String[]{"qwertyuiop", "asdfghjkl", "zxcvbnm"},
            new float[]{0f, 0.5f, 1.5f}, false, 50, "emoji_kw_en.txt");

    /** 🌐 aylanish tartibi. */
    static final Lang[] ALL = {UZ, UZ_CYRL, RU, EN};

    static Lang byId(String id) {
        for (Lang l : ALL) if (l.id.equals(id)) return l;
        return null;
    }

    /**
     * Yagona ko'rinish (lug'at, n-gram va qo'pol so'zlar shu bo'yicha qidiriladi): kichik harf, apostrof turlari → ',
     * ё → е; o'zbek lotinda eski alifbo yangisiga (o'g'il → öğil). Boshqa tillarda "she" o'zgarmaydi.
     */
    String canonical(String w) {
        String s = oldLatin ? Engine.convertText(w.toLowerCase(Locale.ROOT)) : w;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) sb.append(Suggester.norm(s.charAt(i)));
        return sb.toString();
    }

    /** Harf modeli fayli (ehtimoliy tegish, LetterModel; tools/build_letter_lm.py). */
    String lettersFile() { return id + "_letters.txt"; }

    @Override public String toString() { return id; }
}
