package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Oxirgi ishlatilgan emojilar (eng yangisi birinchi, ko'pi bilan MAX ta).
 * Faqat emojining o'zi saqlanadi — qayerda, qachon, qaysi matnda yozilgani saqlanmaydi.
 * Inkognito rejimda va parol/email/manzil maydonlarida yozilmaydi (buni AlifboIME tekshiradi).
 */
public final class EmojiRecents {
    static final int MAX = 32;

    private final List<String> list = new ArrayList<>();

    /** SharedPreferences'dagi qatordan ("😀 👍 ..."). Emoji bo'lmagan narsa o'tkazib yuboriladi. */
    public static EmojiRecents parse(String s) {
        EmojiRecents r = new EmojiRecents();
        if (s == null) return r;
        for (String e : s.split(" ")) {
            if (r.list.size() >= MAX) break;
            if (EmojiData.isEmoji(e) && !r.list.contains(e)) r.list.add(e);
        }
        return r;
    }

    public void add(String e) {
        if (!EmojiData.isEmoji(e)) return;
        list.remove(e);
        list.add(0, e);
        while (list.size() > MAX) list.remove(list.size() - 1);
    }

    public String[] toArray() { return list.toArray(new String[0]); }

    public int size() { return list.size(); }

    public String serialize() {
        StringBuilder sb = new StringBuilder();
        for (String e : list) { if (sb.length() > 0) sb.append(' '); sb.append(e); }
        return sb.toString();
    }
}
