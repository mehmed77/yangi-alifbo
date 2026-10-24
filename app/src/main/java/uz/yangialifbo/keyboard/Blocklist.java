package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Set;

/**
 * Qo'pol va behayo so'zlar filtri — har til uchun alohida. Ro'yxat xeshlangan holda saqlanadi
 * (assets/blocklist.txt — o'zbek lotin, <til>_blocklist.txt — boshqalar), so'zlarning o'zi ilovada ochiq turmaydi.
 * Manba: tools/blocklist_src.txt (va tools/build_lang.py).
 *   "p <xesh>" — so'z boshi (barcha qo'shimchali shakllar),  "e <xesh>" — aynan shu so'z.
 */
public final class Blocklist {
    private static final String SALT = "ya1:";
    private final Set<String> prefixes = new HashSet<>();
    private final Set<String> exact = new HashSet<>();
    private int minPrefix = Integer.MAX_VALUE;
    private Lang lang = Lang.UZ;

    /** O'zbek lotin ro'yxati (1.0.x API). */
    public static Blocklist load(InputStream in) throws IOException { return load(in, Lang.UZ); }

    public static Blocklist load(InputStream in, Lang lang) throws IOException {
        Blocklist b = new Blocklist();
        b.lang = lang;
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        String line;
        while ((line = r.readLine()) != null) {
            line = line.trim();
            if (line.length() < 3) continue;
            String hash = line.substring(2).trim();
            if (line.charAt(0) == 'p') b.prefixes.add(hash);
            else if (line.charAt(0) == 'e') b.exact.add(hash);
        }
        b.minPrefix = 3;
        return b;
    }

    /** O'zbek lotin: eski yoki yangi alifbodagi so'zni yagona ko'rinishga keltiradi (kichik harf, yangi alifbo, ' apostrof). */
    static String canonical(String w) { return Lang.UZ.canonical(w); }

    public boolean isBlocked(String word) {
        if (word == null) return false;
        String w = lang.canonical(Suggester.trimApostrophes(word));
        if (w.isEmpty()) return false;
        if (exact.contains(hash(w))) return true;
        if (prefixes.isEmpty()) return false;
        for (int len = minPrefix; len <= w.length(); len++)
            if (prefixes.contains(hash(w.substring(0, len)))) return true;
        return false;
    }

    static String hash(String w) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] d = md.digest((SALT + w).getBytes("UTF-8"));
            char[] hex = new char[16];
            final String H = "0123456789abcdef";
            for (int i = 0; i < 8; i++) { hex[2 * i] = H.charAt((d[i] >> 4) & 15); hex[2 * i + 1] = H.charAt(d[i] & 15); }
            return new String(hex);
        } catch (Exception e) {
            return "";
        }
    }
}
