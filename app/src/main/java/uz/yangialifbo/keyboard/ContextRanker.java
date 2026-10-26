package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Set;

/**
 * Kontekstli to'ldirish va keyingi so'z (1.5.0, ROADMAP F3): barcha manbalar nomzodlari — shaxsiy tri/bigram, umumiy
 * tri/bigram, lug'at, shaxsiy so'zlar — bitta havzada BALL bilan saralanadi (avval: kontekstdan faqat saqlangan top-8,
 * keyin sof chastota).
 *
 *   ball = S_umumiy + PERSONAL · S_shaxsiy + PUNI · son/jami · (1 + RECENCY · exp(−(soat − oxirgi) / TAU))
 *
 * S — "stupid backoff" (Brants va b. 2007): trigram bor → c3/T3; yo'q → α·c2/T2; u ham yo'q → α²·uni/U (normallashtirishsiz).
 * Shaxsiy model ham shunday (faqat kamida 2 marta yozilgan iboralar — D-005). Yaqinda ishlatilganlik — kesh modeli
 * (Kuhn & De Mori 1990): yangi saqlashsiz, shaxsiy fayllardagi mavjud "last" tartib raqamidan.
 * ROADMAP'dan chetlanish (o'lchovdan keyin, docs/TESTING.md): yaqinlik qo'shiluvchi emas, shaxsiy so'z balliga ko'paytiruvchi —
 * qo'shiluvchi variantda (RECENCY 0.002…0.2) yaqinda yozilgan har qanday so'z ko'p ishlatiladigan lug'at so'zlaridan oshib
 * ketib, to'ldirish 2 harfda 1.5–9 pp tushdi; ko'paytiruvchi variant shaxsiy so'zlar orasidagi tartibni o'zgartiradi.
 * usePersonal=false (inkognito) — shaxsiy va yaqinlik ballari 0.
 * Android'siz — ma'lumotni Source beradi (Predictor; testda soxta manba).
 */
final class ContextRanker {
    /** Backoff jarimasi (Brants 2007: 0.4; 0.1–0.4 oralig'ida natija farq qilmadi). */
    static final double ALPHA = 0.4;
    /** Shaxsiy ibora (tri/bigram) og'irligi. */
    static final double PERSONAL = 2.0;
    /** Yaqinda yozilgan shaxsiy so'z balli shuncha marta oshadi (bugun 3 marta > oy oldin 10 marta). */
    static final double RECENCY = 3;
    /** Yaqinlik so'nishi — shaxsiy so'zlar soati birligida (≈ shuncha so'z yozilgach e marta kamayadi). */
    static final double TAU = 100;
    /** Shaxsiy so'z (unigram) og'irligi: PUNI · son / jami (1 — o'lchovda eng yaxshi: 0.32 / 1 / 3 / 10 / 30 / 1000). */
    static final double PUNI = 1;
    /** Lug'atdan prefiks bo'yicha olinadigan nomzodlar soni. */
    static final int DICT_POOL = 24;

    /** Ma'lumot manbai: n-gram, lug'at, shaxsiy model. Kalitlar — tegishli modelning ko'rinishida. */
    abstract static class Source {
        /** Umumiy model kaliti (lang.canonical; "<s>" o'zgarmaydi). */
        abstract String baseKey(String w);
        /** Shaxsiy model kaliti (PersonalWords.key; "<s>" o'zgarmaydi). */
        abstract String personalKey(String w);
        /** Taklif qilinmaydigan so'z (qo'pol, yashirilgan). */
        boolean rejected(String key) { return false; }

        String[] baseNext(String ctx) { return new String[0]; }
        int baseCount(String ctx, String w) { return 0; }
        int baseTotal(String ctx) { return 0; }
        /** Lug'at chastotasi (yo'q bo'lsa ≤ 0). */
        long uniFreq(String key) { return 0; }
        long uniTotal() { return 0; }
        /** Lug'atda prefiks bilan boshlanadigan eng ko'p ishlatiladigan so'zlar. */
        String[] dictPrefix(String prefix, int n) { return new String[0]; }
        /** Lug'atda bormi (bir marta yozilgan shaxsiy so'z faqat shunda hisobga olinadi). */
        boolean known(String key) { return false; }

        boolean usePersonal() { return false; }
        /** Kontekstdan keyin kamida 2 marta yozilgan so'zlar. */
        List<String> personalNext(String ctx) { return Collections.emptyList(); }
        int personalCount(String ctx, String w) { return 0; }
        int personalTotal(String ctx) { return 0; }
        /** Prefiks bilan boshlanadigan shaxsiy so'zlar (kalitlar). */
        List<String> personalWords(String prefix, int n) { return Collections.emptyList(); }
        int wordCount(String key) { return 0; }
        long wordTotal() { return 0; }
        long wordLast(String key) { return 0; }
        long wordClock() { return 0; }
    }

    /** Stupid backoff: S = tri/T3 | α·bi/T2 | α²·uni/U; hech biri yo'q — 0. */
    static double backoff(int triC, int triTotal, int biC, int biTotal, long uniF, long uniTotal) {
        if (triC > 0 && triTotal > 0) return (double) triC / triTotal;
        if (biC > 0 && biTotal > 0) return ALPHA * biC / biTotal;
        if (uniF > 0 && uniTotal > 0) return ALPHA * ALPHA * uniF / uniTotal;
        return 0;
    }

    /**
     * Eng yaxshi n ta nomzod (kalitlar, balli kamayish tartibida; teng ballda — qisqasi, keyin alifbo).
     * @param prev2  ikki oldingi so'z yoki "<s>" (null — yo'q)
     * @param prev1  oldingi so'z yoki "<s>" (null — kontekst yo'q)
     * @param prefix yozilayotgan so'z boshi ("" — keyingi so'z)
     * @param exclude allaqachon taklif qilingan kalitlar (tuzatish va h.k.)
     */
    List<String> rank(String prev2, String prev1, String prefix, int n, Source s, Set<String> exclude) {
        List<String> out = new ArrayList<>();
        if (n <= 0 || s == null) return out;
        if (prev1 == null) prev2 = null;
        boolean personal = s.usePersonal();
        String ppref = prefix.isEmpty() ? "" : s.personalKey(prefix);
        String bpref = prefix.isEmpty() ? "" : s.baseKey(prefix);
        String b1 = prev1 == null ? null : s.baseKey(prev1);
        String b2 = prev2 == null ? null : s.baseKey(prev2);
        String p1 = prev1 == null ? null : s.personalKey(prev1);
        String p2 = prev2 == null ? null : s.personalKey(prev2);
        String btri = b2 == null ? null : b2 + " " + b1;
        String ptri = p2 == null ? null : p2 + " " + p1;

        // ---- nomzodlar havzasi (tartib — teng balldagi barqarorlik uchun emas, faqat yig'ish)
        HashMap<String, Boolean> pool = new HashMap<>();
        if (btri != null) add(pool, s.baseNext(btri), bpref, exclude);
        if (b1 != null) add(pool, s.baseNext(b1), bpref, exclude);
        if (personal) {
            if (ptri != null) add(pool, s.personalNext(ptri), ppref, exclude);
            if (p1 != null) add(pool, s.personalNext(p1), ppref, exclude);
        }
        if (!prefix.isEmpty()) {
            for (String w : s.dictPrefix(prefix, DICT_POOL)) add1(pool, PersonalWords.key(w), bpref, exclude);
            if (personal) add(pool, s.personalWords(prefix, DICT_POOL), ppref, exclude);
        }
        if (pool.isEmpty()) return out;

        // ---- ballar
        int t3 = btri == null ? 0 : s.baseTotal(btri), t2 = b1 == null ? 0 : s.baseTotal(b1);
        long u = s.uniTotal();
        int pt3 = personal && ptri != null ? s.personalTotal(ptri) : 0, pt2 = personal && p1 != null ? s.personalTotal(p1) : 0;
        long wt = personal ? s.wordTotal() : 0, clock = personal ? s.wordClock() : 0;
        final HashMap<String, Double> score = new HashMap<>();
        for (String k : pool.keySet()) {
            if (s.rejected(k)) continue;
            String bk = s.baseKey(k);
            double sc = backoff(btri == null ? 0 : s.baseCount(btri, bk), t3,
                                b1 == null ? 0 : s.baseCount(b1, bk), t2, s.uniFreq(bk), u);
            if (personal) {
                String pk = s.personalKey(k);
                int c3 = ptri == null ? 0 : s.personalCount(ptri, pk);
                int c2 = p1 == null ? 0 : s.personalCount(p1, pk);
                int wc = s.wordCount(pk);
                boolean word = wc >= PersonalWords.MIN_COUNT || (wc > 0 && s.known(pk));
                double ps;
                if (c3 >= PersonalPhrases.MIN_COUNT && pt3 > 0) ps = (double) c3 / pt3;
                else if (c2 >= PersonalPhrases.MIN_COUNT && pt2 > 0) ps = ALPHA * c2 / pt2;
                else ps = 0;
                sc += PERSONAL * ps;
                // shaxsiy so'z: PUNI·son/jami, yaqinda yozilgan bo'lsa (1 + RECENCY·e^(−Δ/TAU)) baravar
                if (word && wt > 0) sc += PUNI * wc / wt * (1 + RECENCY * Math.exp(-(clock - s.wordLast(pk)) / TAU));
            }
            score.put(k, sc);
        }
        List<String> keys = new ArrayList<>(score.keySet());
        Collections.sort(keys, new Comparator<String>() {
            @Override public int compare(String a, String b) {
                int c = Double.compare(score.get(b), score.get(a));
                if (c != 0) return c;
                if (a.length() != b.length()) return a.length() - b.length();
                return a.compareTo(b);
            }
        });
        for (int i = 0; i < keys.size() && out.size() < n; i++) out.add(keys.get(i));
        return out;
    }

    private static void add(HashMap<String, Boolean> pool, String[] ws, String pref, Set<String> exclude) {
        for (String w : ws) add1(pool, w, pref, exclude);
    }

    private static void add(HashMap<String, Boolean> pool, List<String> ws, String pref, Set<String> exclude) {
        for (String w : ws) add1(pool, w, pref, exclude);
    }

    private static void add1(HashMap<String, Boolean> pool, String k, String pref, Set<String> exclude) {
        if (k == null || k.isEmpty() || NgramModel.START.equals(k)) return;
        if (!pref.isEmpty() && (k.length() <= pref.length() || !k.startsWith(pref))) return;
        if (exclude != null && exclude.contains(k)) return;
        pool.put(k, Boolean.TRUE);
    }
}
