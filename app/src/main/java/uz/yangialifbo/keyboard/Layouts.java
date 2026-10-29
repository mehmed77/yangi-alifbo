package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.List;

/** Klaviatura tugmalari va joylashuvlari. Android'siz — test qilinadi. */
final class Layouts {
    private Layouts() {}

    static final int CHAR = 0, SHIFT = -1, DEL = -2, TO_SYM = -3, TO_ABC = -4, GLOBE = -5,
                     SPACE = -6, ENTER = -7, TO_SYM2 = -8, GAP = -9, EMOJI = -10;
    /** Tahrirlash paneli (kursor, belgilash, nusxa/qo'yish) */
    static final int LEFT = -11, RIGHT = -12, UP = -13, DOWN = -14, HOME = -15, END = -16,
                     SELECT = -17, SELECT_ALL = -18, COPY = -19, CUT = -20, PASTE = -21;
    /** Bir qo'l rejimi chetidagi tugmalar: boshqa tomonga o'tkazish / to'liq klaviatura */
    static final int HAND_SWAP = -22, HAND_FULL = -23;

    /** Vergulni bosib turish — emoji paneli (harflar sahifasida). Belgilar sahifasida alohida EMOJI tugmasi. */
    static final String EMOJI_HINT = "🙂";

    static final class Key {
        final int code;          // CHAR yoki maxsus kod
        final String text;       // chiqadigan matn (CHAR uchun)
        final String alt;        // tugma burchagidagi belgi = more[0] (bo'lmasa null)
        final String[] more;     // uzoq bosilganda chiqadigan variantlar (bo'lmasa null)
        final float width;       // nisbiy kenglik
        // chizish uchun (KeyboardView to'ldiradi)
        float x, y, w, h;

        Key(int code, String text, String[] more, float width) {
            this.code = code; this.text = text; this.more = more; this.width = width;
            this.alt = more == null ? null : more[0];
        }
        boolean isLetter() { return code == CHAR && text.length() == 1 && Character.isLetter(text.charAt(0)); }
    }

    static final class Layout {
        final String id;
        final boolean numberRow;     // birinchi qator — raqamlar (pastroq chiziladi)
        final List<List<Key>> rows = new ArrayList<>();
        Layout(String id, boolean numberRow) { this.id = id; this.numberRow = numberRow; }
        boolean letters() { return "uz".equals(id) || "uzc".equals(id) || "ru".equals(id) || "en".equals(id); }
    }

    // ---------- yordamchilar ----------
    /**
     * Qator: bo'sh joy bilan ajratilgan tugmalar; har birining 1-belgisi — harf, qolgani — uzoq bosish variantlari.
     * Masalan "s#şś" — s, burchakda #, bosib turilsa: # ş ś.
     */
    static List<Key> row(String spec) {
        List<Key> r = new ArrayList<>();
        for (String k : spec.trim().split(" +")) {
            int first = k.offsetByCodePoints(0, 1);
            String[] more = null;
            if (first < k.length()) {
                List<String> m = new ArrayList<>();
                for (int i = first; i < k.length(); ) {
                    int n = k.offsetByCodePoints(i, 1);
                    m.add(k.substring(i, n));
                    i = n;
                }
                more = m.toArray(new String[0]);
            }
            r.add(new Key(CHAR, k.substring(0, first), more, 1f));
        }
        return r;
    }

    private static Key k(int code, float w) { return new Key(code, null, null, w); }
    private static Key c(String t, String more, float w) {
        return new Key(CHAR, t, more == null ? null : row("x" + more).get(0).more, w);
    }

    private static final String DIGITS = "1 2 3 4 5 6 7 8 9 0";

    /** Raqamlar qatori bo'lmasa — yuqori qator tugmalarida raqamlar (burchakda), belgilar keyin. */
    private static String topRow(String withSymbols, boolean numberRow) {
        if (numberRow) return withSymbols;
        String[] keys = withSymbols.split(" ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < keys.length; i++) {
            if (i > 0) sb.append(' ');
            int first = keys[i].offsetByCodePoints(0, 1);
            sb.append(keys[i], 0, first);
            if (i < 10) sb.append((char) ('0' + (i + 1) % 10));
            sb.append(keys[i].substring(first));
        }
        return sb.toString();
    }

    private static void addNumbers(Layout l) {
        if (l.numberRow) l.rows.add(row(DIGITS));
    }

    // ---------- O'zbek (yangi alifbo) ----------
    static Layout uzbek(boolean numberRow) {
        Layout l = new Layout("uz", numberRow);
        addNumbers(l);
        l.rows.add(row(topRow("q% w^ e~éèê r| t[ y] u<üú i>ıí o{óô p} ö", numberRow)));
        List<Key> r2 = row("a@áà s#şś d& f* g-ğ h+ j= k( l) ğ");
        r2.add(0, k(GAP, 0.5f)); r2.add(k(GAP, 0.5f));
        l.rows.add(r2);
        // ş pastki qatorda (nuqta yonida, D-060) — 3-qatorda harflar kamaydi, Shift va ⌫ kengroq (foydalanuvchilar talabi, D-042)
        List<Key> r3 = row("z_ x$ c\"çć v' b: n;ñ m/ ç");
        r3.add(0, k(SHIFT, 1.5f)); r3.add(k(DEL, 1.5f));
        l.rows.add(r3);
        l.rows.add(lettersBottom("'", "ʼ‘’", "ş"));
        return l;
    }

    // ---------- Ўзбекча (кирилл) ----------
    /**
     * Windows KBDUZB asosida (ў — щ o'rnida, қ — ы o'rnida), telefon uchun 12 ustun: ҳ va ғ qator oxirida (D-025).
     * Uzoq bosish: е → ё, ш → щ, ь → ъ.
     */
    static Layout uzbekCyrillic(boolean numberRow) {
        Layout l = new Layout("uzc", numberRow);
        addNumbers(l);
        String top = topRow("й% ц^ у~ к| е[ н] г< ш>щ ў{ з} х ҳ", numberRow);
        l.rows.add(row(top.replaceFirst("е(\\d?)\\[", "её$1[")));
        l.rows.add(row("ф@ қ# в& а* п- р+ о= л( д) ж э ғ"));
        List<Key> r3 = row("я_ ч$ с\" м' и: т; ьъ б/ ю");
        r3.add(0, k(SHIFT, 1.5f)); r3.add(k(DEL, 1.5f));
        l.rows.add(r3);
        l.rows.add(lettersBottom("ъ", null, null));
        return l;
    }

    // ---------- Русский ----------
    static Layout russian(boolean numberRow) {
        Layout l = new Layout("ru", numberRow);
        addNumbers(l);
        // е: burchakda doim ё (raqam yo'q bo'lsa ham) — rus tilida eng ko'p kerak bo'ladigan variant
        String top = topRow("й% ц^ у~ к| е[ н] г< ш> щ{ з} х", numberRow);
        l.rows.add(row(top.replaceFirst("е(\\d?)\\[", "её$1[")));
        l.rows.add(row("ф@ ы# в& а* п- р+ о= л( д) ж э"));
        List<Key> r3 = row("я_ ч$ с\" м' и: т; ьъ б/ ю");
        r3.add(0, k(SHIFT, 1f)); r3.add(k(DEL, 1f));
        l.rows.add(r3);
        l.rows.add(lettersBottom("ъ", null, null));
        return l;
    }

    // ---------- English ----------
    static Layout english(boolean numberRow) {
        Layout l = new Layout("en", numberRow);
        addNumbers(l);
        l.rows.add(row(topRow("q% w^ e~ r| t[ y] u< i> o{ p}", numberRow)));
        List<Key> r2 = row("a@ s# d& f* g- h+ j= k( l)");
        r2.add(0, k(GAP, 0.5f)); r2.add(k(GAP, 0.5f));
        l.rows.add(r2);
        List<Key> r3 = row("z_ x$ c\" v' b: n; m/");
        r3.add(0, k(SHIFT, 1.5f)); r3.add(k(DEL, 1.5f));
        l.rows.add(r3);
        l.rows.add(lettersBottom("'", "\"", null));
        return l;
    }

    /**
     * Harflar sahifasining pastki qatori: ?123 , belgi [bo'sh joy] . (harf) Enter. 🌐 tugmasi yo'q — til bo'sh joyni bosib turib
     * almashtiriladi, belgisi bo'sh joy burchagida (D-042). Nuqta bo'sh joyning o'ngida — odatiy klaviaturalardagidek (D-060).
     * letter — o'zbek lotinda ş (nuqta yonida), boshqalarda null.
     */
    private static List<Key> lettersBottom(String extra, String extraMore, String letter) {
        List<Key> r = new ArrayList<>();
        r.add(k(TO_SYM, 1.5f));
        r.add(c(",", EMOJI_HINT, 1f));
        r.add(c(extra, extraMore, 1f));
        r.add(k(SPACE, letter == null ? 5f : 4f));
        r.add(c(".", "?!…:", 1f));
        if (letter != null) r.add(c(letter, null, 1f));
        r.add(k(ENTER, 1.5f));
        return r;
    }

    /** Belgilar sahifalarining pastki qatori: ABC ; emoji [bo'sh joy] . Enter. */
    private static List<Key> symBottom() {
        List<Key> r = new ArrayList<>();
        r.add(k(TO_ABC, 1.5f));
        r.add(c(",", ";", 1f));
        r.add(k(EMOJI, 1f));
        r.add(k(SPACE, 4f));
        r.add(c(".", "?!…:", 1f));
        r.add(k(ENTER, 1.5f));
        return r;
    }

    // ---------- Belgilar ----------
    static Layout symbols() {
        Layout l = new Layout("sym", false);
        l.rows.add(row("1¹½⅓¼ 2²⅔ 3³¾ 4⁴ 5 6 7 8 9 0ⁿ∅"));
        l.rows.add(row("@ # № _ &§ -–—· +± (<[{ )>]} /\\"));
        List<Key> r3 = row("*★† \"«»„“” '‘’ : ; !¡ ?¿");
        r3.add(0, k(TO_SYM2, 1.5f)); r3.add(k(DEL, 1.5f));
        l.rows.add(r3);
        l.rows.add(symBottom());
        return l;
    }

    static Layout symbols2() {
        Layout l = new Layout("sym2", false);
        l.rows.add(row("~ ` | • √ π ÷ × § ∆"));
        l.rows.add(row("£ €₽ $ ¢ ^ °′″ =≠≈ { } \\"));
        List<Key> r3 = row("%‰ © ® ™ ✓ [ ]");
        r3.add(0, k(TO_SYM, 1.5f)); r3.add(k(DEL, 1.5f));
        l.rows.add(r3);
        l.rows.add(symBottom());
        return l;
    }

    // ---------- Raqamlar paneli (telefon, raqam, sana maydonlari) ----------
    static final int PAD_NUMBER = 0, PAD_PHONE = 1, PAD_DATE = 2;

    /**
     * Katta 3×4 raqamlar; o'ng ustunda ?123 (to'liq belgilar), belgi yoki bo'sh joy, ⌫, Enter.
     * Telefon: * 0 # (USSD: *100#), 0 bosib turilsa — "+"; raqam: , 0 . ; sana/vaqt: / 0 . va ":".
     */
    static Layout numpad(int kind) {
        Layout l = new Layout("pad", false);
        l.rows.add(padRow("1 2 3", k(TO_SYM, 1f)));
        l.rows.add(padRow("4 5 6", kind == PAD_PHONE ? k(SPACE, 1f) : kind == PAD_DATE ? c(":", null, 1f) : c("-", "+", 1f)));
        l.rows.add(padRow("7 8 9", k(DEL, 1f)));
        l.rows.add(padRow(kind == PAD_PHONE ? "*() 0+ #-" : kind == PAD_DATE ? "/- 0 .:" : ", 0 .", k(ENTER, 1f)));
        return l;
    }

    private static List<Key> padRow(String spec, Key side) {
        List<Key> r = new ArrayList<>();
        for (Key d : row(spec)) r.add(new Key(CHAR, d.text, d.more, 1.4f));
        r.add(side);
        return r;
    }

    // ---------- Tahrirlash paneli ----------
    /** Kursor strelkalari, belgilash, nusxa/kesish/qo'yish. Bufer o'qilmaydi — buyruqlar ilovaning o'ziga yuboriladi. */
    static Layout edit() {
        Layout l = new Layout("edit", false);
        l.rows.add(keys(HOME, UP, END, SELECT_ALL));
        l.rows.add(keys(LEFT, SELECT, RIGHT, COPY));
        l.rows.add(keys(DEL, DOWN, ENTER, CUT));
        List<Key> r = new ArrayList<>();
        r.add(k(TO_ABC, 1f)); r.add(k(SPACE, 2f)); r.add(k(PASTE, 1.4f));
        l.rows.add(r);
        return l;
    }

    private static List<Key> keys(int a, int b, int c, int side) {
        List<Key> r = new ArrayList<>();
        r.add(k(a, 1f)); r.add(k(b, 1f)); r.add(k(c, 1f)); r.add(k(side, 1.4f));
        return r;
    }

    /**
     * TalkBack uchun tugma nomi (contentDescription). Parol maydonida harf va belgilar aytilmaydi — "Belgi"
     * (yonidagi odam yoki ekran yozuvi parolni eşitmasin). GAP — null (tugma emas).
     */
    static String describe(Key k, boolean password) {
        switch (k.code) {
            case CHAR:       return password ? "Belgi" : k.text;
            case SHIFT:      return "Bosh harf";
            case DEL:        return "Öçiriş";
            case TO_SYM:     return "Raqam va belgilar";
            case TO_SYM2:    return "Qöşimça belgilar";
            case TO_ABC:     return "Harflarga qaytiş";
            case GLOBE:      return "Tilni almaştiriş";
            case SPACE:      return "Böşliq, bosib turilsa — til";
            case ENTER:      return "Enter";
            case EMOJI:      return "Emoji";
            case LEFT:       return "Çapga";
            case RIGHT:      return "Önga";
            case UP:         return "Yuqoriga";
            case DOWN:       return "Pastga";
            case HOME:       return "Boşiga";
            case END:        return "Oxiriga";
            case SELECT:     return "Belgilaş";
            case SELECT_ALL: return "Hammasini tanlaş";
            case COPY:       return "Nusxalaş";
            case CUT:        return "Kesiş";
            case PASTE:      return "Qöyiş";
            case HAND_SWAP:  return "Boşqa tomonga ötkaziş";
            case HAND_FULL:  return "Töliq klaviatura";
        }
        return null;
    }

    /** Asboblar paneli tugmalari nomi (TalkBack) — CandidateView.TOOL_* tartibida. */
    static final String[] TOOL_NAMES = {"Emoji", "Tahrirlaş paneli", "Aa — alifboga ögiriş", "Bir qöl rejimi",
                                        "Sozlamalar", "Klaviaturani yaşiriş"};

    /** Parol maydonida o'chiq tugmalar: nusxa va kesish — parol buferga tushmasin. */
    static boolean disabled(int code, boolean password) {
        return password && (code == COPY || code == CUT);
    }

    /** Kursor/strelka tugmalari — bosib turilganda takrorlanadi (⌫ kabi). */
    static boolean repeats(int code) {
        return code == DEL || code == LEFT || code == RIGHT || code == UP || code == DOWN;
    }
}
