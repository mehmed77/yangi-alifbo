package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Xato yozilgan so'zni tuzatish TAKLIFI (so'z avtomatik almashtirilmaydi — foydalanuvchi tanlasa almashadi).
 *
 * Nomzodlar: Damerau-Levenshtein masofasi 1 — bitta harfni o'chirish, qo'shish, almashtirish
 * yoki qo'shni ikki harf o'rnini almashtirish. Klaviaturada yonma-yon turgan harfga adashish
 * ehtimoli kattaroq — bunday almashtirishga kichik bonus.
 * Android'ga bog'liq emas — alohida test qilinadi.
 */
public final class Corrector {
    private Corrector() {}

    static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzöğşç'";
    static final int MIN_LEN = 3, MAX_LEN = 24;
    static final double ADJACENT_BONUS = 0.7;

    /** Nomzod qanchalik yaxshi. Manfiy — taklif qilinmaydi (lug'atda yo'q, qo'pol yoki yashirilgan). */
    public interface Scorer { double score(String key); }

    /** O'zbekcha klaviatura qatorlari va ularning chapdan siljishi (tugma kengligida, Layouts.uzbek() bilan bir xil). */
    private static final String[] ROWS = {"qwertyuiopö", "asdfghjklğ", "zxcvbnmşç"};
    private static final float[] SHIFT = {0f, 0.5f, 1f};

    /** Ikki harf klaviaturada yonma-yonmi (bir qatorda qo'shni yoki qo'shni qatorda ustma-ust). */
    static boolean adjacent(char a, char b) {
        int ra = -1, rb = -1;
        float xa = 0, xb = 0;
        for (int r = 0; r < ROWS.length; r++) {
            int i = ROWS[r].indexOf(a), j = ROWS[r].indexOf(b);
            if (i >= 0) { ra = r; xa = SHIFT[r] + i; }
            if (j >= 0) { rb = r; xb = SHIFT[r] + j; }
        }
        if (ra < 0 || rb < 0 || a == b) return false;
        float dx = Math.abs(xa - xb);
        if (ra == rb) return dx == 1f;
        return Math.abs(ra - rb) == 1 && dx <= 0.75f;
    }

    /** Tuzatish mumkin bo'lgan so'zmi: uzunligi va faqat o'zbekcha alifbo harflari. */
    static boolean correctable(String key) {
        if (key == null || key.length() < MIN_LEN || key.length() > MAX_LEN) return false;
        for (int i = 0; i < key.length(); i++) if (ALPHABET.indexOf(key.charAt(i)) < 0) return false;
        return true;
    }

    /**
     * @param key yozilgan so'z (PersonalWords.key ko'rinishida — kichik harf, ' apostrof)
     * @return eng yaxshi n ta tuzatish (kalit ko'rinishida), eng yaxshisi birinchi
     */
    public static List<String> correct(String key, int n, Scorer scorer) {
        final Map<String, Double> best = new HashMap<>();
        if (!correctable(key) || n <= 0) return new ArrayList<>();
        int len = key.length();
        char[] w = key.toCharArray();
        StringBuilder sb = new StringBuilder(len + 1);
        // o'chirish
        for (int i = 0; i < len; i++) {
            sb.setLength(0); sb.append(w, 0, i).append(w, i + 1, len - i - 1);
            consider(sb.toString(), 0, key, scorer, best);
        }
        // qo'shni harflar o'rni almashuvi
        for (int i = 0; i + 1 < len; i++) {
            if (w[i] == w[i + 1]) continue;
            sb.setLength(0); sb.append(w);
            sb.setCharAt(i, w[i + 1]); sb.setCharAt(i + 1, w[i]);
            consider(sb.toString(), 0, key, scorer, best);
        }
        // almashtirish
        for (int i = 0; i < len; i++) {
            for (int a = 0; a < ALPHABET.length(); a++) {
                char ch = ALPHABET.charAt(a);
                if (ch == w[i]) continue;
                sb.setLength(0); sb.append(w);
                sb.setCharAt(i, ch);
                consider(sb.toString(), adjacent(w[i], ch) ? ADJACENT_BONUS : 0, key, scorer, best);
            }
        }
        // qo'shish
        for (int i = 0; i <= len; i++) {
            for (int a = 0; a < ALPHABET.length(); a++) {
                sb.setLength(0); sb.append(w, 0, i).append(ALPHABET.charAt(a)).append(w, i, len - i);
                consider(sb.toString(), 0, key, scorer, best);
            }
        }
        List<String> out = new ArrayList<>(best.keySet());
        Collections.sort(out, new Comparator<String>() {
            @Override public int compare(String a, String b) {
                int c = Double.compare(best.get(b), best.get(a));
                return c != 0 ? c : a.compareTo(b);
            }
        });
        return out.size() > n ? new ArrayList<>(out.subList(0, n)) : out;
    }

    private static void consider(String cand, double bonus, String key, Scorer scorer, Map<String, Double> best) {
        if (cand.length() < 2 || cand.equals(key)) return;
        // so'z apostrof bilan boshlanmaydi va tugamaydi
        if (cand.charAt(0) == '\'' || cand.charAt(cand.length() - 1) == '\'') return;
        Double old = best.get(cand);
        if (old != null && old >= 0 && bonus == 0) return;    // bu so'z allaqachon baholangan
        double s = scorer.score(cand);
        if (s < 0) return;
        s += bonus;
        if (old == null || s > old) best.put(cand, s);
    }
}
