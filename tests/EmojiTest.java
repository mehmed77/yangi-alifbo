package uz.yangialifbo.keyboard;

import java.io.FileInputStream;
import java.util.HashSet;
import java.util.Set;

/** Emoji ro'yxati (assets/emoji.txt) va "Oxirgilar" testlari. */
public class EmojiTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    public static void main(String[] a) throws Exception {
        long t0 = System.nanoTime();
        EmojiData d = EmojiData.load(new FileInputStream(a[0]), null);
        System.out.printf("emoji: %d ta, yuklash %.1f ms%n", d.count(), (System.nanoTime() - t0) / 1e6);

        // --- toifalar: tartib va nomlar
        String[] ids = {"smayllar", "odamlar", "tabiat", "ovqat", "sayohat", "faoliyat", "buyumlar", "belgilar", "bayroqlar"};
        expect(d.categories.size() == ids.length, "toifalar soni: " + d.categories.size());
        for (int i = 0; i < ids.length && i < d.categories.size(); i++) {
            EmojiData.Category c = d.categories.get(i);
            expect(c.id.equals(ids[i]), "toifa tartibi: " + i + " " + c.id);
            expect(c.emojis.length >= 50, "toifa bo'sh emas: " + c.id + " " + c.emojis.length);
            expect(c.name != null && c.icon != null, "nomi va belgisi: " + c.id);
        }
        expect(EmojiData.KNOWN[0][0].equals(EmojiData.RECENT) && EmojiData.KNOWN.length == 10, "10 ta tab, birinchisi Oxirgilar");
        expect("Hayvon/tabiat".equals(d.get("tabiat").name), "toifa nomi");
        expect(d.count() > 1500 && d.count() < 2500, "emoji soni: " + d.count());

        // --- tarkib
        Set<String> all = new HashSet<>();
        boolean skin = false, dup = false, notEmoji = false;
        for (EmojiData.Category c : d.categories)
            for (String e : c.emojis) {
                if (!all.add(e)) dup = true;
                for (int i = 0; i < e.length(); ) {
                    int cp = e.codePointAt(i);
                    if (cp >= 0x1F3FB && cp <= 0x1F3FF) skin = true;
                    i += Character.charCount(cp);
                }
                if (!EmojiData.isEmoji(e)) { notEmoji = true; System.out.println("  emoji emas: " + e); }
            }
        expect(!skin, "teri rangi variantlari yo'q");
        expect(!dup, "takrorlanish yo'q");
        expect(!notEmoji, "hammasi emoji deb taniladi");
        expect(contains(d, "smayllar", "😀") && contains(d, "odamlar", "👋") && contains(d, "ovqat", "🍔"), "asosiy emojilar o'z toifasida");
        expect(contains(d, "bayroqlar", "🇺🇿"), "O'zbekiston bayrog'i");
        expect(contains(d, "smayllar", "☺️"), "fully-qualified (FE0F bilan): ☺️");
        expect(!all.contains("☺"), "minimally/unqualified yo'q: ☺");
        expect(contains(d, "smayllar", "🫨"), "Emoji 15.0 bor (🫨)");
        expect(!all.contains("🙂‍↔️") && !all.contains("🐦‍🔥"), "Emoji 15.1 yo'q");
        expect(contains(d, "belgilar", "#️⃣") && contains(d, "belgilar", "1️⃣"), "keycap emojilar");

        // --- filtr (Android 6+ da Paint.hasGlyph): ko'rsatib bo'lmaydiganlari yashiriladi, bo'sh toifa tushib qoladi
        EmojiData f = EmojiData.load(new FileInputStream(a[0]), new EmojiData.Filter() {
            // eski telefon: davlat bayroqlari (regional indicator juftliklari) yo'q
            @Override public boolean show(String e) { return e.codePointAt(0) < 0x1F1E6 || e.codePointAt(0) > 0x1F1FF; }
        });
        expect(f.get("bayroqlar") != null && f.get("bayroqlar").emojis.length < d.get("bayroqlar").emojis.length, "filtr bayroqlarni kamaytirdi");
        EmojiData none = EmojiData.load(new FileInputStream(a[0]), new EmojiData.Filter() {
            @Override public boolean show(String e) { return !e.equals("😀") && !contains(e, 0x1F3F4); }
        });
        expect(!contains(none, "smayllar", "😀"), "filtrlangan emoji yo'q");
        EmojiData empty = EmojiData.load(new FileInputStream(a[0]), new EmojiData.Filter() {
            @Override public boolean show(String e) { return false; }
        });
        expect(empty.categories.isEmpty() && empty.count() == 0, "hammasi yashirilsa — bo'sh toifalar yo'q");

        // --- isEmoji: harf, raqam, tinish belgisi emoji emas
        for (String s : new String[]{"a", "ş", "1", "#", "salom", ",", "", "🙂a", "a🙂"}) expect(!EmojiData.isEmoji(s), "emoji emas: " + s);
        for (String s : new String[]{"🙂", "❤️", "👨‍👩‍👧", "🇺🇿", "©️", "*️⃣"}) expect(EmojiData.isEmoji(s), "emoji: " + s);

        // --- Oxirgilar
        EmojiRecents r = new EmojiRecents();
        r.add("😀"); r.add("👍"); r.add("😀");
        expect(r.size() == 2 && r.toArray()[0].equals("😀") && r.toArray()[1].equals("👍"), "eng yangisi birinchi, takrorlanmaydi");
        r.add("salom");
        r.add("");
        expect(r.size() == 2, "emoji bo'lmagan matn saqlanmaydi");
        String[] many = d.get("ovqat").emojis;
        for (int i = 0; i < 40; i++) r.add(many[i]);
        expect(r.size() == EmojiRecents.MAX && r.toArray()[0].equals(many[39]), "ko'pi bilan 32 ta");
        EmojiRecents back = EmojiRecents.parse(r.serialize());
        expect(back.serialize().equals(r.serialize()), "saqlash va qayta o'qish");
        expect(EmojiRecents.parse(null).size() == 0 && EmojiRecents.parse("").size() == 0, "bo'sh");
        expect(EmojiRecents.parse("😀 matn 👍 😀  ").size() == 2, "buzilgan qatordan faqat emojilar");

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }

    static boolean contains(EmojiData d, String cat, String e) {
        EmojiData.Category c = d.get(cat);
        if (c == null) return false;
        for (String x : c.emojis) if (x.equals(e)) return true;
        return false;
    }

    static boolean contains(String s, int cp) {
        for (int i = 0; i < s.length(); ) { int c = s.codePointAt(i); if (c == cp) return true; i += Character.charCount(c); }
        return false;
    }
}
