package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Emoji paneli ro'yxati (assets/emoji.txt, tools/build_emoji.py yaratadi).
 * Fayl formati: "@toifa" qatori, keyingi qatorda emojilar bo'sh joy bilan ajratilgan.
 * Android'ga bog'liq emas — alohida test qilinadi.
 */
public final class EmojiData {

    /** Telefon ko'rsata olmaydigan emojilarni yashirish uchun (Android 6+ da Paint.hasGlyph). */
    public interface Filter { boolean show(String emoji); }

    public static final class Category {
        public final String id, name, icon;
        public final String[] emojis;
        Category(String id, String name, String icon, String[] emojis) {
            this.id = id; this.name = name; this.icon = icon; this.emojis = emojis;
        }
    }

    /** Toifalar tartibi, nomi va tabdagi belgisi (eski telefonlarda ham bor emojilar). "oxirgilar" — faylda yo'q. */
    static final String RECENT = "oxirgilar";
    static final String[][] KNOWN = {
        {RECENT, "Oxirgilar", "🕘"},
        {"smayllar", "Smayllar", "😀"},
        {"odamlar", "Odamlar", "👋"},
        {"tabiat", "Hayvon/tabiat", "🐻"},
        {"ovqat", "Ovqat", "🍔"},
        {"sayohat", "Sayohat", "🚗"},
        {"faoliyat", "Faoliyat", "⚽"},
        {"buyumlar", "Buyumlar", "💡"},
        {"belgilar", "Belgilar", "❤"},
        {"bayroqlar", "Bayroqlar", "🚩"},
    };

    public final List<Category> categories = new ArrayList<>();   // "oxirgilar"siz, fayl tartibida

    public static EmojiData load(InputStream in, Filter filter) throws IOException {
        EmojiData d = new EmojiData();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        String line, id = null;
        while ((line = r.readLine()) != null) {
            if (line.startsWith("#") || line.isEmpty()) continue;
            if (line.startsWith("@")) { id = line.substring(1).trim(); continue; }
            String[] meta = meta(id);
            if (meta == null) { id = null; continue; }    // noma'lum toifa — o'tkazib yuboramiz
            List<String> list = new ArrayList<>();
            for (String e : line.split(" ")) {
                if (e.isEmpty()) continue;
                if (filter == null || filter.show(e)) list.add(e);
            }
            if (!list.isEmpty()) d.categories.add(new Category(id, meta[1], meta[2], list.toArray(new String[0])));
            id = null;
        }
        return d;
    }

    static String[] meta(String id) {
        if (id == null || RECENT.equals(id)) return null;
        for (String[] k : KNOWN) if (k[0].equals(id)) return k;
        return null;
    }

    public Category get(String id) {
        for (Category c : categories) if (c.id.equals(id)) return c;
        return null;
    }

    public int count() {
        int n = 0;
        for (Category c : categories) n += c.emojis.length;
        return n;
    }

    /**
     * Matnning hammasi emojimi — oddiy matn belgilari (U+2000 dan oldingi: lotin, kirill, raqam, tinish belgisi) yo'q.
     * U+2000–U+206F (umumiy tinish belgilari: … — “) emoji emas, ‼ ⁉ dan tashqari.
     * Istisno: © ® va keycap (1️⃣, #️⃣ — belgidan keyin FE0F/20E3 keladi).
     */
    static boolean isEmoji(CharSequence s) {
        if (s == null || s.length() == 0) return false;
        for (int i = 0; i < s.length(); ) {
            int cp = Character.codePointAt(s, i);
            i += Character.charCount(cp);
            // Umumiy tinish belgilari (… — – “ ”) emoji emas — … kabi taklif so'z sifatida o'rganilsin; ‼ ⁉ — emoji
            if (cp >= 0x2000 && cp <= 0x206F && cp != 0x200D && cp != 0x203C && cp != 0x2049) return false;   // 200D — ZWJ (👨‍👩‍👧)
            if (cp >= 0x2000 || cp == 0xA9 || cp == 0xAE) continue;
            boolean keycap = (cp == '#' || cp == '*' || (cp >= '0' && cp <= '9'))
                    && i < s.length() && (s.charAt(i) == '️' || s.charAt(i) == '⃣');
            if (!keycap) return false;
        }
        return true;
    }
}
