import uz.yangialifbo.keyboard.Engine;
import uz.yangialifbo.keyboard.TypingLogic;

/** Oddiy Java bilan ishga tushadigan testlar (Android qurilmasiz). */
public class TypingLogicTest {

    /** Soddalashtirilgan matn maydoni: matn + kursor (oxirida). */
    static final class FakeEditor implements TypingLogic.Editor {
        final StringBuilder sb = new StringBuilder();
        public CharSequence textBeforeCursor(int n) { return sb.length() == 0 ? "" : sb.subSequence(Math.max(0, sb.length() - n), sb.length()); }
        public boolean hasSelection() { return false; }
        public void deleteBefore(int n) { sb.setLength(Math.max(0, sb.length() - n)); }
        public void commit(CharSequence s) { sb.append(s); }
        public void deleteKey() { if (sb.length() > 0) sb.setLength(sb.length() - 1); }
    }

    static int total, fails;

    /** '\b' = Backspace, '|' = foydalanuvchi kursorni ko'chirdi (vaqt o'tdi, selection update) */
    static String run(String keys, boolean convert) { return run(keys, convert, 5); }

    /** updateDelay — ilova kursor xabarini qancha kechikib yuborishi (sekin WebView'lar uchun katta) */
    static String run(String keys, boolean convert, long updateDelay) {
        FakeEditor ed = new FakeEditor();
        TypingLogic t = new TypingLogic();
        t.convert = convert;
        long now = 1000;
        for (char c : keys.toCharArray()) {
            now += 120;
            if (c == '|') { now += 2000; t.onSelectionChanged(now, 0, 0); continue; }   // kursor matn boshiga ko'chdi
            int cursor = ed.sb.length();
            if (c == '\b') t.backspace(ed); else t.type(ed, c, now, cursor);
            t.onSelectionChanged(now + updateDelay, ed.sb.length(), ed.sb.length());   // tahrirdan keyingi o'z xabarimiz
        }
        return ed.sb.toString();
    }

    static void check(String keys, String expected) { check(keys, expected, true); }

    static void check(String keys, String expected, boolean convert) {
        total++;
        String got = run(keys, convert);
        if (!got.equals(expected)) { fails++; System.out.println("XATO: [" + keys.replace("\b", "<BS>") + "] kutilgan [" + expected + "] chiqdi [" + got + "]"); }
    }

    public static void main(String[] a) {
        check("shahar", "şahar");
        check("choy", "çoy");
        check("o'zbek", "özbek");
        check("tog'", "toğ");
        check("o`qituvchi", "öqituvçi");
        check("o‘zbek", "özbek");
        check("gʻalaba", "ğalaba");
        check("O'zbekiston", "Özbekiston");
        check("Shahrisabz", "Şahrisabz");
        check("SHAHAR", "ŞAHAR");
        check("CHOY", "ÇOY");
        check("G'ALABA", "ĞALABA");
        check("Cho'lpon", "Çölpon");
        check("bog'cha", "boğça");
        check("mashhur", "maşhur");
        check("o'g'il", "öğil");
        check("Toshkent shahri", "Toşkent şahri");
        check("Is'hoq", "Is'hoq");
        check("kassa", "kassa");
        check("issiq", "issiq");
        check("ma'no", "ma'no");
        check("shh", "şh");
        check("ssh", "sş");
        // Backspace bilan bekor qilish
        check("sh\bow", "show");
        check("ch\beck", "check");
        check("o'\b", "o'");
        check("sh\b\b", "s");
        check("sa\bh", "ş");
        // Kursor ko'chgandan keyin Backspace — bekor qilish emas, oddiy o'chirish
        check("sh|\b", "");
        // Sekin ilova (kursor xabari 1 soniya kechikadi) — bekor qilish baribir ishlaydi
        total++;
        String slow = run("sh\bow", true, 1000);
        if (!slow.equals("show")) { fails++; System.out.println("XATO sekin ilova: " + slow); }
        // Parol / email maydonlari: almashtirish o'chiq
        check("shahar@mail.com", "shahar@mail.com", false);
        check("Parol'sh", "Parol'sh", false);
        // Butun matn konvertori
        total++;
        String c = Engine.convertText("O'zbekiston Respublikasi Toshkent shahri, Is'hoq bog'chaga bordi");
        if (!c.equals("Özbekiston Respublikasi Toşkent şahri, Is'hoq boğçaga bordi")) { fails++; System.out.println("XATO convertText: " + c); }

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }
}
