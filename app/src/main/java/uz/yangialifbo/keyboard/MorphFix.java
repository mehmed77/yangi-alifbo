package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Morfologik tuzatish (1.9.0 F1, faqat Özbekça lotin): lug'atda yo'q, lekin lug'atdagi o'zak + qo'shimchalar zanjiridan iborat
 * so'zdagi opechatka — kitobimdq → kitobimda, ketayotganmisn → ketayotganmisan, yaxşiliq → yaxşilik. Faqat TAKLIF (D-013):
 * Predictor uni lug'at tuzatishlaridan keyin bo'sh qolgan tuzatish o'rinlariga qo'yadi.
 *
 * Noisy-channel (Sirts 2012 uslubi — agglyutinativ tilda eng sodda model + morfologik tanish): yozilgan kalitdan 1-tahrir
 * uzoqlikdagi nomzodlar (Corrector — D-014: o'sha alifbo, qo'shni tugma bonusi — "xato modeli") ichidan faqat lug'atda yo'q va
 * "f ≥ MIN_STEM_F o'zak + to'g'ri qo'shimchalar zanjiri" (UzMorph.stemAt — imlo va Suffixes bilan yagona qoidalar manbai) bo'lganlari;
 * Suffixes jadvali berilsa (Predictor) — zanjir jadvalda bo'lishi ham shart (lug'atda uchraydigan qo'shimchalar ketma-ketligi).
 * Ball ("til modeli" o'rnida): ln(1 + o'zak f) − PENALTY + CHAIN_W · ln(1 + zanjirning lug'atdagi sanog'i (Suffixes.count)).
 *   1-bosqich (dum): tahrir faqat stemEnd − 1 dan o'ngda (qo'shimcha qismi + o'zakning oxirgi harfi: yurak/yuragi, -lik/-liq);
 *   2-bosqich (o'zak ichida, kitpbimda): 1-bosqich bo'sh va kalit ≤ MAX_LEN2 bo'lsa — qolgan (chapdagi) pozitsiyalar.
 * Tezlik: nomzod tahlili faqat f ≥ MIN_STEM_F o'zak bo'la oladigan bo'linish nuqtalarida; birinchi farqli harfdan chapdagi nuqtalar
 * kalit uchun bir marta hisoblanadi, o'ngdagilari — faqat lug'atda shu bosh bilan f ≥ MIN_STEM_F so'z bo'lsa (Lex; natija Lex'siz
 * hisob bilan aynan bir xil — MorphFixTest solishtiradi). So'rovlar bitta chaqiruv ichida eslab qolinadi.
 * Android'siz, holatsiz — test qilinadi. Hech narsa o'qimaydi va saqlamaydi.
 */
final class MorphFix {
    private MorphFix() {}

    static final int MIN_LEN = 5;            // kalit uzunligi
    /** linguist T6: o'zak chastotasi. MorphFixEval: 10 da tiklash ko'proq, lekin yolg'on tanilmagan tokenlarda 3.5% (mezon ≤ 3%). */
    static final int MIN_STEM_F = 20;
    static final int MAX_OUT = 2;            // bo'sh slotlarni ko'pi bilan shuncha to'ldiradi
    static final int MAX_LEN2 = 14;          // 2-bosqich (o'zak ichidagi xato) — shu uzunlikkacha
    static final double PENALTY = 1.0;       // ln birlikda — teng holatda lug'at nomzodi ustun
    /**
     * Zanjir ehtimoli og'irligi (P(o'zak) · P(zanjir) — noisy-channel "til modeli"): bir o'zakli nomzodlarni ajratadi
     * (davlatlara → davlatlarda, …ka/…qa/…ta emas). MorphFixEval: 0 → 1 R-list top-1 59 → 68%, o'rtadagi tuzatish aniqligi 62 → 75%;
     * 0.5 bilan farq ±1 pp. Jadvalda yo'q zanjir (sfx berilganda) — nomzod emas: yolg'on 0.37 → 0.17%, aniqlik 75 → 85%.
     */
    static final double CHAIN_W = 1.0;
    /**
     * Shu chastotadan ko'p ishlatiladigan o'zakka (bor, kel, qil…) zanjir jadvalda bo'lmasa ham ruxsat: uzun fe'l zanjirlari
     * (qilayapsizlar, borilayotgan) jadvalga kirmagan. MorphFixEval: R-list +0.9 pp, yolg'on +0.02 pp (100 da +2.9 / +0.08 pp).
     */
    static final int CHAIN_FREE_F = 1000;

    /** Lug'at + bosh bo'yicha qidiruv (Predictor: Suggester) — faqat tezlik uchun, natijaga ta'sir qilmaydi. */
    interface Lex extends UzMorph.Dict {
        /** prefix ning o'zi yoki u bilan boshlanadigan, chastotasi ≥ minFreq so'z lug'atda bormi (Suggester.hasPrefixFreq). */
        boolean prefixFreq(String prefix, int minFreq);
        /** prefix dan uzun, chastotasi ≥ minFreq so'zlarning prefix dan keyingi harflari (Suggester.nextLetters). */
        String nextLetters(String prefix, int minFreq);
    }

    /** Shu uzunlikdan boshlab bosh tekshiruvi nextLetters bilan (qisqa bosh oralig'i juda katta — u yerda prefixFreq). */
    private static final int NEXT_FROM = 3;

    /** O'zak chastotasi: so'zning o'zi yoki fe'l (-moq) shakli — kattasi; yo'q bo'lsa −1. */
    static int stemFreq(String s, UzMorph.Dict d) {
        return Math.max(d.freq(s), d.freq(s + "moq"));
    }

    /** O'zak bo'la oladigan uzunlik: ≥ 3 harf yoki 2 harfli fe'l (UzMorph.SHORT_VERB: ol, de…) — UzMorph qoidasi. */
    private static boolean stemLength(String s) { return s.length() >= 3 || UzMorph.SHORT_VERB.contains(s); }

    /** p — f ≥ MIN_STEM_F o'zak bo'la oladimi (k/g, q/ğ almashinuvi bilan: yurag → yurak). */
    static boolean frequentStem(String p, UzMorph.Dict d) {
        if (stemLength(p) && stemFreq(p, d) >= MIN_STEM_F) return true;
        char last = p.charAt(p.length() - 1);
        if (last != 'g' && last != 'ğ') return false;
        String q = p.substring(0, p.length() - 1) + (last == 'g' ? 'k' : 'q');
        return stemLength(q) && stemFreq(q, d) >= MIN_STEM_F;
    }

    /** Tezkor filtr: key ning f ≥ MIN_STEM_F bo'lgan eng qisqa ≥ 3 harfli o'zak oxiri (k/g, q/ğ almashinuvi bilan); −1 — nomzod yo'q. */
    static int stemEnd(String key, UzMorph.Dict d) {
        if (key == null || d == null) return -1;
        for (int i = 2; i < key.length(); i++) if (frequentStem(key.substring(0, i), d)) return i;
        return -1;
    }

    /**
     * So'z = f ≥ MIN_STEM_F o'zak + to'g'ri zanjir bo'lgan tahlillar ichida eng katta o'zak chastotasi; bunday tahlil yo'q — −1.
     * (UzMorph.stem eng uzun o'zakni beradi — kitoblarim+ga, uning f kichik bo'lishi mumkin; bu yerda kitob+larimga ham sanaladi.)
     */
    static int stemScoreFreq(String w, UzMorph.Dict d) {
        int best = -1;
        for (int i = 2; i < w.length(); i++) {
            if (!frequentStem(w.substring(0, i), d)) continue;
            String s = UzMorph.stemAt(w, i, d);
            if (s != null) best = Math.max(best, stemFreq(s, d));
        }
        return best >= MIN_STEM_F ? best : -1;
    }

    /** Nomzodlar (kalit ko'rinishida, eng yaxshisi birinchi, ≤ n): 1-tahrir, d.freq(c) < 0, Suffixes.wellFormed(c), o'zagi f ≥ MIN_STEM_F. */
    static List<String> candidates(String key, Corrector corr, UzMorph.Dict d, int n) { return candidates(key, corr, d, null, n); }

    /** sfx — zanjir sanog'i balli uchun (null — faqat o'zak chastotasi). */
    static List<String> candidates(String key, Corrector corr, UzMorph.Dict d, Suffixes sfx, int n) {
        List<String> out = new ArrayList<>();
        if (key == null || corr == null || d == null || n <= 0 || key.length() < MIN_LEN || !corr.canCorrect(key)) return out;
        Memo m = new Memo(d);
        if (m.freq(key) >= 0 || UzMorph.analyzable(key, m)) return out;      // lug'atda bor yoki o'zi to'g'ri shakl (D-044)
        int e = stemEnd(key, m);
        if (e >= 0) out = phase(key, corr, n, e, Math.max(0, e - 1), Integer.MAX_VALUE, m, sfx);           // 1-bosqich: dum
        if (out.isEmpty() && key.length() <= MAX_LEN2)
            out = phase(key, corr, n, e, 0, e < 0 ? Integer.MAX_VALUE : e - 1, m, sfx);                    // 2-bosqich: o'zak ichi
        return out;
    }

    /** Tahrirlari [lo, hi) pozitsiyalarda bo'lgan nomzodlar (Corrector shu oraliqdagina yasaydi, Window birinchi farqli harf bo'yicha tekshiradi). */
    private static List<String> phase(String key, Corrector corr, int n, int e, int lo, int hi, Memo m, Suffixes sfx) {
        if (lo >= hi) return new ArrayList<>();
        return corr.candidates(key, n, new Window(key, e, lo, hi, m, sfx), lo, hi);
    }

    /**
     * Ball: ln(1 + o'zak f) − PENALTY + (qo'shni tugma almashtirish bo'lsa Corrector.ADJACENT_BONUS, k/q, g/ğ, h/x almashtirish
     * bo'lsa PHONETIC_BONUS); nomzod emas — −1. Zanjir balli yo'q (Suffixes'siz candidates bilan bir xil tartib).
     */
    static double score(String cand, String key, Corrector corr, UzMorph.Dict d) {
        if (cand == null || key == null || d.freq(cand) >= 0) return -1;
        int f = stemScoreFreq(cand, d);
        if (f < 0) return -1;
        double sc = Math.log(1 + f) - PENALTY;
        int diff = substitution(cand, key);
        if (diff >= 0 && corr.isAdjacent(key.charAt(diff), cand.charAt(diff))) sc += Corrector.ADJACENT_BONUS;
        if (phonetic(cand, key)) sc += PHONETIC_BONUS;
        return sc;
    }

    /** O'zbekcha fonetik/imlo chalkashligi (SimRelUz: yaxşiliq, pahta) — xato modelida qo'shni tugma bilan teng ehtimol. */
    static final double PHONETIC_BONUS = Corrector.ADJACENT_BONUS;
    private static final String PHONETIC = "kqqkgğğghxxh";

    /** a va b bir xil uzunlikda va faqat bitta harfda farq qilsa — o'sha o'rin, aks holda −1. */
    private static int substitution(String a, String b) {
        if (a.length() != b.length()) return -1;
        int diff = -1;
        for (int i = 0; i < a.length(); i++) {
            if (a.charAt(i) == b.charAt(i)) continue;
            if (diff >= 0) return -1;
            diff = i;
        }
        return diff;
    }

    /** cand key dan bitta k↔q, g↔ğ yoki h↔x almashtirish bilan farq qiladimi. */
    private static boolean phonetic(String cand, String key) {
        int i = substitution(cand, key);
        if (i < 0) return false;
        String pair = "" + key.charAt(i) + cand.charAt(i);
        for (int k = 0; k < PHONETIC.length(); k += 2) if (PHONETIC.regionMatches(k, pair, 0, 2)) return true;
        return false;
    }

    /** Bitta chaqiruv ichida lug'at so'rovlarini eslab qoladi (o'sha bosh qismlar o'nlab nomzodda takrorlanadi). */
    private static final class Memo implements UzMorph.Dict {
        final UzMorph.Dict d;
        final Lex lex;
        final Map<String, Integer> f = new HashMap<>();
        final Map<String, Boolean> cont = new HashMap<>();
        Memo(UzMorph.Dict d) { this.d = d; lex = d instanceof Lex ? (Lex) d : null; }
        @Override public int freq(String key) {
            Integer v = f.get(key);
            if (v == null) { v = d.freq(key); f.put(key, v); }
            return v;
        }
        final Map<String, String> next = new HashMap<>();
        /**
         * p bilan boshlanadigan (yoki p ning o'zi) f ≥ MIN_STEM_F so'z bor; Lex yo'q — doim true (filtr yo'q). Uzun p uchun —
         * p ning oxirgi harfi p[0..−1) dan keyingi harflar ichida (bitta oraliq barcha "bosh + harf" larga xizmat qiladi).
         */
        boolean frequentFrom(String p) {
            if (lex == null) return true;
            int n = p.length();
            if (n > NEXT_FROM) {
                String h = p.substring(0, n - 1), s = next.get(h);
                if (s == null) { s = lex.nextLetters(h, MIN_STEM_F); next.put(h, s); }
                return s.indexOf(p.charAt(n - 1)) >= 0;
            }
            Boolean v = cont.get(p);
            if (v == null) { v = lex.prefixFreq(p, MIN_STEM_F); cont.put(p, v); }
            return v;
        }
    }

    /**
     * Corrector uchun baholovchi: faqat birinchi farqli harfi j ∈ [lo, hi) bo'lgan nomzodlar (bosqich chegarasi). Corrector qo'shni
     * tugma bonusini o'zi qo'shadi. j dan chapda nomzod kalit bilan bir xil — u yerdagi f ≥ MIN_STEM_F o'zak nuqtalari (frequent[])
     * bir marta hisoblanadi; o'ngdagi o'zak c[0..j] bilan boshlanadi — lug'atda shunday f ≥ MIN_STEM_F so'z bo'lmasa, tekshirilmaydi.
     */
    private static final class Window implements Corrector.Scorer {
        final String key;
        final int lo, hi;
        final Memo m;
        final Suffixes sfx;
        final boolean[] frequent;            // frequent[i] — frequentStem(key[0..i))
        Window(String key, int e, int lo, int hi, Memo m, Suffixes sfx) {
            this.key = key; this.lo = lo; this.hi = hi; this.m = m; this.sfx = sfx;
            frequent = new boolean[key.length() + 1];
            if (e >= 0) for (int i = e; i < key.length(); i++) frequent[i] = frequentStem(key.substring(0, i), m);
        }

        @Override public double score(String c) {
            int j = 0, n = Math.min(c.length(), key.length());
            while (j < n && c.charAt(j) == key.charAt(j)) j++;
            if (j < lo || j >= hi) return -1;
            double v = judge(c, j);                       // takrorlar kam (Corrector qabul qilinganlarini o'zi eslaydi)
            return v < 0 ? v : v + (phonetic(c, key) ? PHONETIC_BONUS : 0);
        }

        private double judge(String c, int j) {
            double best = -1;
            for (int i = 2; i <= j && i < c.length(); i++)            // c[0..i) == key[0..i)
                if (frequent[i]) best = Math.max(best, analysis(c, i));
            // O'zak tahrirni o'z ichiga oladi (i > j): p = c[0..i) yoki uning k/q shakli (c[0..i−1) bilan boshlanadi) f ≥ MIN_STEM_F —
            // ya'ni lug'atda p (yoki undan uzun) f ≥ MIN_STEM_F so'z bor; yo'q bo'lsa keyingi bo'linishlar ham (ular p bilan boshlanadi)
            for (int i = Math.max(2, j + 1); i < c.length(); i++) {
                String p = c.substring(0, i);
                boolean live = m.frequentFrom(p);
                char last = c.charAt(i - 1);
                if ((live || last == 'g' || last == 'ğ') && frequentStem(p, m)) best = Math.max(best, analysis(c, i));
                if (!live) break;
            }
            return best < 0 || m.freq(c) >= 0 ? -1 : best;          // lug'at so'zi — oddiy tuzatishda
        }

        /**
         * c = c[0..i) o'zak + zanjir tahlilining bahosi: ln(1 + o'zak f) − PENALTY + CHAIN_W · ln(1 + zanjir sanog'i); −1 — tahlil
         * yo'q, o'zak kam ishlatiladi yoki (sfx bo'lsa) zanjir Suffixes jadvalida yo'q.
         */
        private double analysis(String c, int i) {
            String s = UzMorph.stemAt(c, i, m);
            int f = s == null ? -1 : stemFreq(s, m);
            if (f < MIN_STEM_F) return -1;
            int ch = sfx == null ? 0 : sfx.count(c.substring(i));
            if (sfx != null && ch == 0 && f < CHAIN_FREE_F) return -1;
            return Math.log(1 + f) - PENALTY + CHAIN_W * Math.log(1 + ch);
        }
    }
}
