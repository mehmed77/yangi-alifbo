package uz.yangialifbo.keyboard;

import java.io.IOException;
import java.io.InputStream;

/**
 * Til paketi: bitta til uchun lug'at, keyingi so'z modeli, qo'pol so'zlar filtri va tuzatgich.
 * Xotirada faqat faol til paketi turadi; til almashganda yangisi fonda yuklanadi (AlifboIME), eskisi tashlanadi.
 * Fayl yo'q bo'lsa (masalan hali qurilmagan til) — o'sha qism null, klaviatura takliflarsiz ishlayveradi.
 * Android'siz — test qilinadi (fayllarni Opener beradi: telefonda assets, testda disk).
 */
final class LanguagePack {
    /** Ma'lumot faylini ochish (telefonda — getAssets().open). Fayl yo'q bo'lsa IOException. */
    interface Opener { InputStream open(String name) throws IOException; }

    final Lang lang;
    final Suggester dict;
    final NgramModel ngrams;
    final Blocklist block;
    final Corrector corrector;
    final EmojiKeywords emojiKw;   // emoji takliflari ("rahmat" → 🙏); yengil paketda va fayl yo'q bo'lsa — null
    final boolean light;        // yengil paket (imlo tekshiruvi): n-gram yuklanmagan
    final long loadMillis;      // o'lchov uchun (testlar va TESTING.md)
    /** Harf modeli — ehtimoliy tegish (1.5.0 F2, TouchDecoder); yengil paketda va fayl yo'q bo'lsa — null. */
    LetterModel letters;
    // Apostrofsiz yozuvni tiklash indeksi (F1) — lug'atdan quriladi (fon oqimida), faqat uz/uzc; yengil paketda null.
    // Qurish vaqti loadMillis ga kirmaydi — skel.buildMillis.
    final SkeletonIndex skel;
    /** Qo'shimchali shakllar jadvali (1.6.0 F1) — faqat "uz" to'liq paketda; yengil paketda va fayl yo'q bo'lsa — null. */
    Suffixes suffixes;
    static final String SUFFIXES_UZ = "uz_suffixes.txt";
    /** Lug'atning f ≥ MorphFix.MIN_STEM_F qismi (1.9.0 F1, faqat suffixes bor paketda) — MorphFix.Lex tezlatmasi uchun; boshqasida null. */
    Suggester stems;

    private LanguagePack(Lang lang, Suggester dict, NgramModel ngrams, Blocklist block, EmojiKeywords emojiKw,
                         boolean light, long loadMillis) {
        this.lang = lang; this.dict = dict; this.ngrams = ngrams; this.block = block; this.emojiKw = emojiKw;
        this.corrector = new Corrector(lang);
        this.light = light;
        this.loadMillis = loadMillis;
        this.skel = light ? null : SkeletonIndex.build(dict, lang.id);
    }

    /** Uchala faylni o'qiydi; har birining xatosi alohida — biri bo'lmasa qolganlari ishlaydi. Fon oqimida chaqiriladi. */
    static LanguagePack load(Lang lang, Opener opener) {
        long t0 = System.nanoTime();
        Blocklist block = null;
        NgramModel ngrams = null;
        Suggester dict = null;
        // Filtr birinchi: u yuklanmaguncha so'z o'rganilmaydi (qo'pol so'z hech qachon o'rganilmasin)
        try (InputStream in = opener.open(lang.blocklist)) { block = Blocklist.load(in, lang); } catch (Exception ignored) {}
        try (InputStream in = opener.open(lang.ngrams)) { ngrams = NgramModel.load(in); } catch (Exception ignored) {}
        try (InputStream in = opener.open(lang.words)) { dict = Suggester.load(in); } catch (Exception ignored) {}
        // Emoji kalit so'zlari — ixtiyoriy: xatosi qolgan qismlarga ta'sir qilmaydi
        EmojiKeywords emojiKw = null;
        try (InputStream in = opener.open(lang.emojiKw)) { emojiKw = EmojiKeywords.load(in); } catch (Exception ignored) {}
        // Harf modeli (ehtimoliy tegish) — ixtiyoriy: yo'q bo'lsa tegish oddiy eng yaqin tugma bo'yicha
        LetterModel letters = null;
        try (InputStream in = opener.open(lang.lettersFile())) { letters = LetterModel.load(in); } catch (Exception ignored) {}
        // Qo'shimchalar zanjiri (faqat o'zbek lotin) — ixtiyoriy: xatosi qolgan qismlarga ta'sir qilmaydi
        Suffixes suffixes = null;
        if ("uz".equals(lang.id))
            try (InputStream in = opener.open(SUFFIXES_UZ)) { suffixes = Suffixes.load(in); } catch (Exception ignored) {}
        LanguagePack p = new LanguagePack(lang, dict, ngrams, block, emojiKw, false, (System.nanoTime() - t0) / 1000000);
        p.letters = letters;
        p.suffixes = suffixes;
        // Morfologik tuzatish (1.9.0 F1): f ≥ MIN_STEM_F so'zlar nusxasi (~3.5 ming so'z, ~80 KB) — o'zak boshlarini tez qidirish
        if (suffixes != null && dict != null) p.stems = dict.subset(MorphFix.MIN_STEM_F);
        return p;
    }

    /** Yengil paket — imlo tekshiruvi uchun: lug'at va qo'pol so'zlar filtri, n-gram va emojisiz (xotira kamroq). */
    static LanguagePack loadLight(Lang lang, Opener opener) {
        long t0 = System.nanoTime();
        Blocklist block = null;
        Suggester dict = null;
        try (InputStream in = opener.open(lang.blocklist)) { block = Blocklist.load(in, lang); } catch (Exception ignored) {}
        try (InputStream in = opener.open(lang.words)) { dict = Suggester.load(in); } catch (Exception ignored) {}
        return new LanguagePack(lang, dict, null, block, null, true, (System.nanoTime() - t0) / 1000000);
    }

    /** Takliflar uchun kamida lug'at bor. */
    boolean usable() { return dict != null && dict.size() > 0; }
}
