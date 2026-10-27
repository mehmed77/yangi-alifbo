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
 * ehtimoli kattaroq — bunday almashtirishga kichik bonus. 2.0 F3: odamlar tushunib adashadigan juftlar (q↔k, qo'shaloq harf, ng↔n,
 * ru е↔и…) — ErrorModel bonusi; har nomzodga max(qo'shni tugma, ErrorModel) qo'shiladi (faqat tartib o'zgaradi).
 * Har til uchun alohida nusxa (alifbo va klaviatura qatorlari — Lang). Statik metodlar — o'zbek lotin.
 * Android'ga bog'liq emas — alohida test qilinadi.
 */
public final class Corrector {
    static final int MIN_LEN = 3, MAX_LEN = 24;
    static final double ADJACENT_BONUS = 0.7;

    /** Nomzod qanchalik yaxshi. Manfiy — taklif qilinmaydi (lug'atda yo'q, qo'pol yoki yashirilgan). */
    public interface Scorer { double score(String key); }

    private final Lang lang;          // ErrorModel juftlari shu til bo'yicha
    private final String alphabet;
    private final String[] rows;      // klaviatura harf qatorlari
    private final float[] shift;      // ularning chapdan siljishi (tugma kengligida, Layouts bilan bir xil)

    private final boolean[] adj;      // adj[a·L + b] — isAdjacent(alphabet[a], alphabet[b]) (candidates har almashtirishda so'raydi)

    Corrector(Lang lang) {
        this.lang = lang;
        alphabet = lang.alphabet; rows = lang.rows; shift = lang.rowShift;
        int n = alphabet.length();
        adj = new boolean[n * n];
        for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) adj[a * n + b] = isAdjacent(alphabet.charAt(a), alphabet.charAt(b));
    }

    /** O'zbek lotin (1.0.x dagi statik API). */
    static final Corrector UZ = new Corrector(Lang.UZ);
    static final String ALPHABET = Lang.UZ.alphabet;

    static boolean adjacent(char a, char b) { return UZ.isAdjacent(a, b); }
    static boolean correctable(String key) { return UZ.canCorrect(key); }
    public static List<String> correct(String key, int n, Scorer scorer) { return UZ.candidates(key, n, scorer); }

    /** Ikki harf klaviaturada yonma-yonmi (bir qatorda qo'shni yoki qo'shni qatorda ustma-ust). */
    boolean isAdjacent(char a, char b) {
        int ra = -1, rb = -1;
        float xa = 0, xb = 0;
        for (int r = 0; r < rows.length; r++) {
            int i = rows[r].indexOf(a), j = rows[r].indexOf(b);
            if (i >= 0) { ra = r; xa = shift[r] + i; }
            if (j >= 0) { rb = r; xb = shift[r] + j; }
        }
        if (ra < 0 || rb < 0 || a == b) return false;
        float dx = Math.abs(xa - xb);
        if (ra == rb) return dx == 1f;
        return Math.abs(ra - rb) == 1 && dx <= 0.75f;
    }

    /** Tuzatish mumkin bo'lgan so'zmi: uzunligi va faqat shu til alifbosi harflari. */
    boolean canCorrect(String key) {
        if (key == null || key.length() < MIN_LEN || key.length() > MAX_LEN) return false;
        for (int i = 0; i < key.length(); i++) if (alphabet.indexOf(key.charAt(i)) < 0) return false;
        return true;
    }

    /**
     * @param key yozilgan so'z (PersonalWords.key ko'rinishida — kichik harf, ' apostrof)
     * @return eng yaxshi n ta tuzatish (kalit ko'rinishida), eng yaxshisi birinchi
     */
    public List<String> candidates(String key, int n, Scorer scorer) { return candidates(key, n, scorer, 0, Integer.MAX_VALUE, ErrorModel.ON); }

    /**
     * Faqat [from, to) pozitsiyalardagi tahrirlar (o'chirish, o'rin almashuvi va almashtirish — i-harf, qo'shish — i-harfdan oldin).
     * MorphFix (1.9.0 F1) — qo'shimcha qismidagi xato uchun so'z boshini qayta yasamaydi. Birinchi farqli harfi [from, to) da bo'lgan
     * har bir nomzod shu oraliqdagi tahrir bilan ham hosil bo'ladi (qo'shaloq harfdagi o'chirish/qo'shish — oxirgisi bilan teng).
     * ErrorModel bonuslarisiz: MorphFix.Window yakuniy ballni (qo'shni tugma bonusi bilan) o'zi takrorlaydi va shunga tayanib
     * kesadi — MorphFix o'z bonuslari bilan qoladi (2.0 F3).
     */
    public List<String> candidates(String key, int n, Scorer scorer, int from, int to) { return candidates(key, n, scorer, from, to, false); }

    /** model — ErrorModel bonuslari (false — faqat qo'shni tugma bonusi, 2.0 gacha bo'lgandek: natija bayt-bayt bir xil). */
    private List<String> candidates(String key, int n, Scorer scorer, int from, int to, boolean model) {
        final Map<String, Double> best = new HashMap<>();
        if (!canCorrect(key) || n <= 0) return new ArrayList<>();
        int len = key.length(), lo = Math.max(0, from), hi = Math.min(len, to);
        char[] w = key.toCharArray();
        StringBuilder sb = new StringBuilder(len + 1);
        // o'chirish
        for (int i = lo; i < hi; i++) {
            sb.setLength(0); sb.append(w, 0, i).append(w, i + 1, len - i - 1);
            consider(sb.toString(), model ? ErrorModel.ins(lang, key, i) : 0, key, scorer, best);
        }
        // qo'shni harflar o'rni almashuvi
        for (int i = lo; i + 1 < len && i < hi; i++) {
            if (w[i] == w[i + 1]) continue;
            sb.setLength(0); sb.append(w);
            sb.setCharAt(i, w[i + 1]); sb.setCharAt(i + 1, w[i]);
            consider(sb.toString(), 0, key, scorer, best);
        }
        // almashtirish
        int na = alphabet.length();
        for (int i = lo; i < hi; i++) {
            int row = alphabet.indexOf(w[i]) * na;     // canCorrect: har harf alifboda
            for (int a = 0; a < na; a++) {
                char ch = alphabet.charAt(a);
                if (ch == w[i]) continue;
                sb.setLength(0); sb.append(w);
                sb.setCharAt(i, ch);
                double bonus = adj[row + a] ? ADJACENT_BONUS : 0;
                if (model) bonus = Math.max(bonus, ErrorModel.sub(lang, ch, w[i]));
                consider(sb.toString(), bonus, key, scorer, best);
            }
        }
        // qo'shish
        for (int i = lo, last = to > len ? len : hi - 1; i <= last; i++) {
            for (int a = 0; a < alphabet.length(); a++) {
                sb.setLength(0); sb.append(w, 0, i).append(alphabet.charAt(a)).append(w, i, len - i);
                String cand = sb.toString();
                consider(cand, model ? ErrorModel.del(lang, cand, i) : 0, key, scorer, best);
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
