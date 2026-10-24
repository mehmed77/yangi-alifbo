package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.List;

/** Klaviatura tugmalari va joylashuvlari. */
final class Layouts {
    private Layouts() {}

    static final int CHAR = 0, SHIFT = -1, DEL = -2, TO_SYM = -3, TO_ABC = -4, GLOBE = -5,
                     SPACE = -6, ENTER = -7, TO_SYM2 = -8, GAP = -9, EMOJI = -10;

    /** Vergulni bosib turish — emoji paneli (harflar sahifasida). Belgilar sahifasida alohida EMOJI tugmasi. */
    static final String EMOJI_HINT = "🙂";

    static final class Key {
        final int code;          // CHAR yoki maxsus kod
        final String text;       // chiqadigan matn (CHAR uchun)
        final String alt;        // uzoq bosilganda chiqadigan matn (bo'lmasa null)
        final float width;       // nisbiy kenglik
        // chizish uchun (KeyboardView to'ldiradi)
        float x, y, w, h;

        Key(int code, String text, String alt, float width) {
            this.code = code; this.text = text; this.alt = alt; this.width = width;
        }
        boolean isLetter() { return code == CHAR && text.length() == 1 && Character.isLetter(text.charAt(0)); }
    }

    static final class Layout {
        final String id;
        final List<List<Key>> rows = new ArrayList<>();
        Layout(String id) { this.id = id; }
    }

    // ---------- yordamchilar ----------
    private static List<Key> row(String chars, String alts) {
        List<Key> r = new ArrayList<>();
        for (int i = 0; i < chars.length(); i++) {
            String alt = (alts != null && i < alts.length() && alts.charAt(i) != ' ') ? String.valueOf(alts.charAt(i)) : null;
            r.add(new Key(CHAR, String.valueOf(chars.charAt(i)), alt, 1f));
        }
        return r;
    }

    private static Key k(int code, float w) { return new Key(code, null, null, w); }
    private static Key c(String t, String alt, float w) { return new Key(CHAR, t, alt, w); }

    // ---------- O'zbek (yangi alifbo) ----------
    static Layout uzbek() {
        Layout l = new Layout("uz");
        l.rows.add(row("qwertyuiopö", "1234567890 "));
        List<Key> r2 = row("asdfghjklğ", " ş  ğ     ");
        r2.add(0, k(GAP, 0.5f)); r2.add(k(GAP, 0.5f));
        l.rows.add(r2);
        List<Key> r3 = row("zxcvbnmşç", "  ç      ");
        r3.add(0, k(SHIFT, 1f)); r3.add(k(DEL, 1f));
        l.rows.add(r3);
        l.rows.add(bottom(true, "'", "ʼ"));
        return l;
    }

    // ---------- Русский ----------
    static Layout russian() {
        Layout l = new Layout("ru");
        l.rows.add(row("йцукенгшщзх", "1234ё67890 "));
        l.rows.add(row("фывапролджэ", null));
        List<Key> r3 = row("ячсмитьбю", "      ъ  ");
        r3.add(0, k(SHIFT, 1f)); r3.add(k(DEL, 1f));
        l.rows.add(r3);
        l.rows.add(bottom(true, "ъ", null));
        return l;
    }

    // ---------- English ----------
    static Layout english() {
        Layout l = new Layout("en");
        l.rows.add(row("qwertyuiop", "1234567890"));
        List<Key> r2 = row("asdfghjkl", null);
        r2.add(0, k(GAP, 0.5f)); r2.add(k(GAP, 0.5f));
        l.rows.add(r2);
        List<Key> r3 = row("zxcvbnm", null);
        r3.add(0, k(SHIFT, 1.5f)); r3.add(k(DEL, 1.5f));
        l.rows.add(r3);
        l.rows.add(bottom(true, "'", "\""));
        return l;
    }

    private static List<Key> bottom(boolean letters, String extra, String extraAlt) {
        List<Key> r = new ArrayList<>();
        r.add(k(letters ? TO_SYM : TO_ABC, 1.5f));
        r.add(c(",", letters ? EMOJI_HINT : ";", 1f));
        r.add(k(letters ? GLOBE : EMOJI, 1f));
        r.add(k(SPACE, 4f));
        if (letters) r.add(c(extra, extraAlt, 1f));
        r.add(c(".", "?", 1f));
        r.add(k(ENTER, 1.5f));
        return r;
    }

    // ---------- Belgilar ----------
    static Layout symbols() {
        Layout l = new Layout("sym");
        l.rows.add(row("1234567890", null));
        l.rows.add(row("@#№_&-+()/", null));
        List<Key> r3 = row("*\"':;!?", null);
        r3.add(0, k(TO_SYM2, 1.5f)); r3.add(k(DEL, 1.5f));
        l.rows.add(r3);
        l.rows.add(bottom(false, null, null));
        return l;
    }

    static Layout symbols2() {
        Layout l = new Layout("sym2");
        l.rows.add(row("~`|•√π÷×§∆", null));
        l.rows.add(row("£€$¢^°={}\\", null));
        List<Key> r3 = row("%©®™✓[]", null);
        r3.add(0, k(TO_SYM, 1.5f)); r3.add(k(DEL, 1.5f));
        l.rows.add(r3);
        l.rows.add(bottom(false, null, null));
        return l;
    }
}
