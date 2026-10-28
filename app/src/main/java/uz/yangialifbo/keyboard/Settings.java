package uz.yangialifbo.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Sozlamalar (ha/yo'q va til). Yozilgan matn bu yerda saqlanmaydi.
 * Shaxsiy so'zlar alohida — PersonalWords (no_backup papkasida, faqat alohida so'zlar va soni).
 */
final class Settings {
    private Settings() {}

    static final String AUTO_CONVERT = "auto_convert";
    static final String BACKSPACE_UNDO = "backspace_undo";
    static final String AUTO_CAPS = "auto_caps";
    static final String HAPTICS = "haptics";
    static final String LAYOUT = "layout";
    static final String SUGGEST = "suggest";
    static final String LEARN = "learn";
    static final String BLOCK_RUDE = "block_rude";
    static final String LEARN_PHRASES = "learn_phrases";
    static final String DOUBLE_SPACE = "double_space";
    static final String CORRECT = "correct";
    /** Ko'rinish: mavzu (Theme.ALL dagi id), raqamlar qatori, asboblar paneli, bosilgan harf ko'rinishi */
    static final String THEME = "theme";
    static final String NUMBER_ROW = "number_row";
    static final String TOOLBAR = "toolbar";
    static final String KEY_PREVIEW = "key_preview";
    /** Klaviatura o'lchami: KeySize.S / M / L / XL (int, standart M — hozirgi o'lcham) */
    static final String KEY_SIZE = "key_size";
    /** Bir qo'l rejimi: KeyboardView.HAND_OFF / HAND_LEFT / HAND_RIGHT */
    static final String ONE_HAND = "one_hand";
    /** Yoqilgan tillar (🌐 aylanishi): vergul bilan id'lar — Lang.ALL tartibida. Standart: hammasi. */
    static final String LANGS = "langs";
    /** "Kirillda yozing — yangi lotinda chiqsin" (Ўзбекча klaviaturasida), standart o'chiq */
    static final String CYR_TO_LAT = "cyr_to_lat";
    /** Tutuq belgisi: so'z ichidagi ' → ʼ (ma'no → maʼno), standart yoqiq (2026 yilgi alifbo qonuni) */
    static final String TUTUQ = "tutuq";
    /** Bo'sh joyda barmoq surish — kursor siljiydi (standart yoqiq) */
    static final String SPACE_CURSOR = "space_cursor";
    /**
     * Aqlli tegish (1.5.0 F2): tugma chegarasidagi bosish keyingi harf ehtimoli bilan hal qilinadi (standart yoqiq).
     * Faqat ha/yo'q — siljish va harflar diskka yozilmaydi (TouchDecoder, faqat xotirada).
     */
    static final String TOUCH_MODEL = "touch_model";
    /** Oson yoziş (1.9.0 F2): uzoq bosish, ms (int; 0 — "Avto", tizim "Touch & hold delay"). Faqat sozlama, matn emas. */
    static final String LONG_PRESS = "long_press";
    /** Takroriy tegişni e'tiborsiz qoldiriş (TapFilter), standart o'chiq. Faqat ha/yo'q — harflar va vaqtlar saqlanmaydi. */
    static final String TAP_FILTER = "tap_filter";
    /** Surib yoziş (2.0 F2, beta), standart o'chiq (D-058). Faqat ha/yo'q — iz nuqtalari hech qayerga yozilmaydi. */
    static final String GESTURE = "gesture";
    /** Tugma ovozi (AudioManager.playSoundEffect — ruxsatsiz), standart o'chiq. Faqat ha/yo'q. */
    static final String KEY_SOUND = "key_sound";
    /** O'rgatuvchi maslahatlar ("sh → ş · ⌫ — bekor") yana nechta ko'rsatiladi — faqat son, matn emas */
    static final String HINTS_LEFT = "hints_left";
    static final int HINTS_DEFAULT = 20;

    /** Yoqilgan tillar to'plami; bo'sh yoki buzilgan bo'lsa — hammasi (klaviatura tilsiz qolmasin). */
    static java.util.Set<String> enabledLangs(SharedPreferences p) {
        java.util.Set<String> out = new java.util.HashSet<>();
        String v = p.getString(LANGS, null);
        if (v != null) for (String id : v.split(",")) if (Lang.byId(id.trim()) != null) out.add(id.trim());
        if (out.isEmpty()) for (Lang l : Lang.ALL) out.add(l.id);
        return out;
    }

    /** Oxirgi 32 ta emoji (faqat emojilar, bo'sh joy bilan) — EmojiRecents */
    static final String EMOJI_RECENT = "emoji_recent";

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("sozlamalar", Context.MODE_PRIVATE);
    }
}
