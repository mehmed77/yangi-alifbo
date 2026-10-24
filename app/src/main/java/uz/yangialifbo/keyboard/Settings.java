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
    /** Bir qo'l rejimi: KeyboardView.HAND_OFF / HAND_LEFT / HAND_RIGHT */
    static final String ONE_HAND = "one_hand";
    /** Oxirgi 32 ta emoji (faqat emojilar, bo'sh joy bilan) — EmojiRecents */
    static final String EMOJI_RECENT = "emoji_recent";

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("sozlamalar", Context.MODE_PRIVATE);
    }
}
