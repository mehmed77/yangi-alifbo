package uz.yangialifbo.keyboard;

/**
 * Özgarişni körsatuvçi takliflar (1.9.0 F3): taklif yozilgan so'zdan harf bilan farq qilsa — o'zgargan yoki qo'shilgan
 * harflarning indekslari (togri → töğri: ö, ğ). O'chirilgan harf ko'rsatilmaydi. CandidateView ularni urg'u rangida va
 * ostida chiziq bilan chizadi, TalkBack "özgariş: ö, ğ" deydi. Android'siz — test qilinadi.
 *
 * Belgilanmaydi: sof davom (kit → kitob), faqat katta-kichik harf yoki apostrof turi farqi, boshqa yozuv (ghbdtn → привет),
 * tahrir masofasi > max(2, uzunlik/3), bo'sh yozuv. Hech narsa saqlanmaydi va o'qilmaydi — faqat ikki satr solishtiriladi.
 */
final class DiffMarks {
    static final int[] NONE = new int[0];
    /** Bundan uzun so'z solishtirilmaydi (O(n·m) jadval kichik qolsin). */
    static final int MAX_LEN = 32;

    // Orqaga yurish uchun amallar
    private static final byte MATCH = 1, SUB = 2, DEL = 3, INS = 4, SWAP = 5, MERGE = 6;

    private DiffMarks() {}

    /**
     * shown — takliflar qatoridagi ko'rinish; typed — yozilgan (xom) so'z. Natija — shown dagi belgilanadigan indekslar
     * (o'sib boruvchi), yo'q — NONE. lang — faol til (yagona ko'rinish qoidasi; eski lotin o'girilmaydi: o' → ö ham belgilansin).
     */
    static int[] marks(String typed, String shown, Lang lang) {
        if (typed == null || shown == null || typed.isEmpty() || shown.isEmpty()) return NONE;
        if (typed.length() > MAX_LEN || shown.length() > MAX_LEN) return NONE;
        String a = norm(typed), b = norm(shown);       // har belgi 1:1 — indekslar shown bilan bir xil
        if (b.startsWith(a)) return NONE;               // sof davom yoki faqat katta-kichik/apostrof turi
        if (script(a) != script(b)) return NONE;        // lotin ↔ kirill (yoki aralash) — boshqa yozuv
        int n = a.length(), m = b.length();
        int[][] d = new int[n + 1][m + 1];
        byte[][] op = new byte[n + 1][m + 1];
        for (int i = 1; i <= n; i++) { d[i][0] = i; op[i][0] = DEL; }
        for (int j = 1; j <= m; j++) { d[0][j] = j; op[0][j] = INS; }
        for (int i = 1; i <= n; i++) {
            char x = a.charAt(i - 1);
            for (int j = 1; j <= m; j++) {
                char y = b.charAt(j - 1);
                // tartib — teng narxda afzallik: moslik > birlashish > almashtirish > o'rin almashuvi > o'chirish > qo'shish
                int best; byte o;
                if (x == y) { best = d[i - 1][j - 1]; o = MATCH; }
                else { best = d[i - 1][j - 1] + 1; o = SUB; }
                // "harf + apostrof/h → bitta harf" (o' → ö, g' → ğ, sh → ş, ch → ç) — bitta almashtirish
                if (i >= 2 && Engine.combine(a.charAt(i - 2), x) == y && d[i - 2][j - 1] + 1 < best) {
                    best = d[i - 2][j - 1] + 1; o = MERGE;
                }
                if (i >= 2 && j >= 2 && x == b.charAt(j - 2) && a.charAt(i - 2) == y && x != y && d[i - 2][j - 2] + 1 < best) {
                    best = d[i - 2][j - 2] + 1; o = SWAP;
                }
                if (d[i - 1][j] + 1 < best) { best = d[i - 1][j] + 1; o = DEL; }
                if (d[i][j - 1] + 1 < best) { best = d[i][j - 1] + 1; o = INS; }
                d[i][j] = best; op[i][j] = o;
            }
        }
        // Yarim-global: shown oxiridagi qo'shimcha harflar bepul (davom); teng bo'lsa — uzunrog'i (tog → töğ|ri: "t" + 2 ta
        // o'chirish emas, 2 ta almashtirish; kitobimdq → kitobimda: q o'chirilgan emas, a ga almashgan)
        int end = 0;
        for (int j = 1; j <= m; j++) if (d[n][j] <= d[n][end]) end = j;
        if (d[n][end] > Math.max(2, n / 3)) return NONE;
        boolean[] mark = new boolean[m];
        int count = 0, i = n, j = end;
        while (i > 0 || j > 0) {
            byte o = op[i][j];
            if (o == MATCH) { i--; j--; }
            else if (o == SUB || o == MERGE) { mark[j - 1] = true; i -= o == MERGE ? 2 : 1; j--; }
            else if (o == SWAP) { mark[j - 1] = true; mark[j - 2] = true; i -= 2; j -= 2; }
            else if (o == DEL) i--;
            else { mark[j - 1] = true; j--; }
        }
        for (int k = 0; k < m; k++) {
            if (mark[k] && Character.isWhitespace(shown.charAt(k))) mark[k] = false;   // qo'shilgan bo'sh joy — chiziq ostida ko'rinmaydi
            if (mark[k]) count++;
        }
        if (count == 0) return NONE;                    // faqat o'chirish (kitobb → kitob)
        int[] r = new int[count];
        for (int k = 0, p = 0; k < m; k++) if (mark[k]) r[p++] = k;
        return r;
    }

    /** TalkBack uchun: "ö, ğ" (kichik harf, takrorsiz, tartib bilan); belgi yo'q — null. */
    static String spoken(String shown, int[] marks) {
        if (shown == null || marks == null || marks.length == 0) return null;
        StringBuilder sb = new StringBuilder();
        String seen = "";
        for (int k : marks) {
            if (k < 0 || k >= shown.length()) continue;
            char c = Character.toLowerCase(shown.charAt(k));
            if (seen.indexOf(c) >= 0) continue;
            seen += c;
            if (sb.length() > 0) sb.append(", ");
            sb.append(c);
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    /**
     * Belgi rangi: mavzuning urg'u rangi, takliflar foni ustida kontrasti < 4.5:1 bo'lsa — matn rangi tomon aralashtiriladi
     * (rang ko'r foydalanuvchiga chiziq ham bor — WCAG 1.4.1; harfning o'zi esa o'qiladigan qolsin — 1.4.3).
     */
    static int color(Theme t) {
        int c = t.accent;
        for (int k = 1; k <= 10 && Theme.contrast(c, t.bg) < 4.5; k++) c = mix(t.accent, t.text, k / 10f);
        return c;
    }

    private static int mix(int a, int b, float f) {
        int r = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) {
            int x = (a >> s) & 0xFF, y = (b >> s) & 0xFF;
            r |= Math.round(x + (y - x) * f) << s;
        }
        return r;
    }

    /** Yagona ko'rinish (Suggester.norm): kichik harf, apostrof turlari → ', ё → е; uzunlik o'zgarmaydi. */
    private static String norm(String w) {
        char[] c = new char[w.length()];
        for (int i = 0; i < c.length; i++) c[i] = Suggester.norm(w.charAt(i));
        return new String(c);
    }

    /** 1 — lotin, 2 — kirill (bitlar); boshqa belgilar hisobga olinmaydi. */
    private static int script(String s) {
        int r = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!Character.isLetter(c)) continue;
            r |= c >= 0x0400 && c <= 0x052F ? 2 : 1;
        }
        return r;
    }
}
