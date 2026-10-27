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
 * kalit uchun bir marta hisoblanadi, o'ngdagilari — faqat lug'atda shu bosh bilan f ≥ MIN_STEM_F so'z bo'lsa (Lex.frequent: bosh
 * oralig'i kalit boshidan harfma-harf toraytiriladi — Suggester.narrow; natija Lex'siz hisob bilan aynan bir xil — MorphFixTest
 * solishtiradi). Zanjir jadvalda yo'q va o'zak CHAIN_FREE_F dan kam bo'lsa — UzMorph.stemAt chaqirilmaydi (erta rad).
 * So'rovlar bitta chaqiruv ichida eslab qolinadi.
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

    /** Lug'at + f ≥ MIN_STEM_F so'zlar nusxasi (Predictor: LanguagePack.stems) — faqat tezlik uchun, natijaga ta'sir qilmaydi. */
    interface Lex extends UzMorph.Dict {
        /** Lug'atning aynan f ≥ MIN_STEM_F so'zlari (o'sha chastota bilan, Suggester.subset); null — filtrsiz (sekinroq, natija bir xil). */
        Suggester frequent();
    }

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
        return corr.candidates(key, n, new Window(key, e, lo, hi, m, sfx, n, corr), lo, hi);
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
        final Suggester fs;                  // f ≥ MIN_STEM_F so'zlar (Lex.frequent) yoki null — filtrsiz
        final Map<String, Integer> f = new HashMap<>();
        Memo(UzMorph.Dict d) { this.d = d; fs = d instanceof Lex ? ((Lex) d).frequent() : null; }
        @Override public int freq(String key) {
            Integer v = f.get(key);
            if (v == null) { v = d.freq(key); f.put(key, v); }
            return v;
        }
        final Map<String, Integer> sf = new HashMap<>();
        /** MorphFix.stemFreq eslab qolinadi (ikki lug'at so'rovi va "+moq" satri o'rniga bitta xesh). */
        int stemFreq(String key) {
            Integer v = sf.get(key);
            if (v == null) { v = MorphFix.stemFreq(key, this); sf.put(key, v); }
            return v;
        }
    }

    /**
     * Corrector uchun baholovchi: faqat birinchi farqli harfi j ∈ [lo, hi) bo'lgan nomzodlar (bosqich chegarasi). Corrector qo'shni
     * tugma bonusini o'zi qo'shadi. j dan chapda nomzod kalit bilan bir xil — u yerdagi f ≥ MIN_STEM_F o'zak nuqtalari (frequent[])
     * bir marta hisoblanadi; o'ngdagi o'zak c[0..j] bilan boshlanadi — lug'atda shunday f ≥ MIN_STEM_F so'z bo'lmasa, tekshirilmaydi.
     */
    private static final class Window implements Corrector.Scorer {
        static final int TOP_MAX = 64;
        final String key;
        final int lo, hi;
        final Memo m;
        final Suffixes sfx;
        final boolean[] frequent;            // frequent[i] — frequentStem(key[0..i))
        final int[] bound;                   // bound[i] — key[0..i) o'zak ko'rinishlari chastotasining yuqori chegarasi (stemBound)
        final Suggester fs;                  // f ≥ MIN_STEM_F so'zlar yoki null (filtrsiz)
        final long[] kr;                     // kr[t] — key[0..t) boshli fs so'zlari oralig'i (Suggester.narrow)
        // Nomzodning bo'linishlari (splits): o'zak oxiri, zanjir sanog'i, ball chegarasi — massivlar qayta ishlatiladi
        final int[] spI, spC;
        final double[] spU;
        int ns;
        // Shu bosqichda baholangan eng yaxshi n ta nomzod va yakuniy bali (Corrector natijasidagi kabi); n > TOP_MAX — kesish yo'q
        final String[] topS;
        final double[] topV;
        int topN;
        final Corrector corr;
        Window(String key, int e, int lo, int hi, Memo m, Suffixes sfx, int top, Corrector corr) {
            this.key = key; this.lo = lo; this.hi = hi; this.m = m; this.sfx = sfx; this.corr = corr;
            int n = key.length();
            spI = new int[n + 2]; spC = new int[n + 2]; spU = new double[n + 2];
            int cap = top <= TOP_MAX ? top : 0;
            topS = new String[cap]; topV = new double[cap];
            frequent = new boolean[n + 1];
            bound = new int[n + 1];
            if (e >= 0) for (int i = e; i < n; i++) {
                frequent[i] = frequentStem(key.substring(0, i), m);
                if (frequent[i]) bound[i] = stemBound(key, i);
            }
            fs = m.fs;
            kr = new long[n + 1];
            if (fs != null) {
                kr[0] = fs.range();
                for (int t = 1; t <= n; t++) kr[t] = fs.narrow(kr[t - 1], t - 1, key.charAt(t - 1));
            }
        }

        @Override public double score(String c) {
            int j = 0, n = Math.min(c.length(), key.length());
            while (j < n && c.charAt(j) == key.charAt(j)) j++;
            if (j < lo || j >= hi) return -1;
            if (!splits(c, j)) return -1;                 // ko'p nomzod shu yerda to'xtaydi
            // c kalitdan faqat j-harfda farq qiladimi (oldingi harflar teng — j birinchi farq): fonetik bonus va Corrector qo'shadigan
            // bonus aniq ma'lum — bitta qo'shni tugma almashtirishi bo'lsa almashtirish yo'li ADJACENT_BONUS bilan baholaydi, eng kattasi qoladi
            boolean sub = c.length() == key.length() && c.regionMatches(j + 1, key, j + 1, c.length() - j - 1);
            double ph = sub && phonetic(c, key) ? PHONETIC_BONUS : 0;
            double adj = sub && corr.isAdjacent(key.charAt(j), c.charAt(j)) ? Corrector.ADJACENT_BONUS : 0;
            double v = judge(c, ph, adj);                 // takrorlar kam (Corrector qabul qilinganlarini o'zi eslaydi)
            if (v < 0) return v;
            v += ph;
            keep(c, v + adj);
            return v;
        }

        /** c ni yakuniy bali (Corrector natijasidagi bilan bir xil) bilan topS/topV ga qo'shish: tartib — ball kamayishi, keyin alifbo. */
        private void keep(String c, double f) {
            if (topS.length == 0) return;
            for (int k = 0; k < topN; k++) if (topS[k].equals(c)) return;     // o'sha satr — o'sha ball
            int pos = topN;
            while (pos > 0 && (f > topV[pos - 1] || (f == topV[pos - 1] && c.compareTo(topS[pos - 1]) < 0))) pos--;
            if (pos >= topS.length) return;
            int last = Math.min(topN, topS.length - 1);
            for (int k = last; k > pos; k--) { topS[k] = topS[k - 1]; topV[k] = topV[k - 1]; }
            topS[pos] = c; topV[pos] = f;
            if (topN < topS.length) topN++;
        }

        /**
         * Yakuniy bali ko'pi bilan ub bo'lgan c Corrector'ning eng yaxshi n tasiga kira olmaydimi: allaqachon n ta nomzod bor va
         * n-chisidan (ball, keyin alifbo tartibi — Corrector saralashi) qat'iy keyin turadi.
         */
        private boolean outranked(String c, double ub) {
            if (topS.length == 0 || topN < topS.length) return false;
            double t = topV[topN - 1];
            return ub < t || (ub == t && c.compareTo(topS[topN - 1]) > 0);
        }

        /**
         * Nomzodning bo'linishlarini arzon chegaralar bilan yig'adi (split/add → spI/spC/spU, ns); birortasi ham yo'q — false.
         * judge keyin: eng katta ball chegarasi + bonuslar n-o'rindagi baldan past bo'lsa — nomzod top-n ga kira olmaydi, tahlilsiz
         * rad (natija o'zgarmaydi); qolganlari chegara kamayishi tartibida, topilgan baldan oshmaydiganlari tahlil qilinmaydi
         * (maksimum o'zgarmaydi). UzMorph.stemAt — eng qimmat qism (bor, kel kabi f ≥ CHAIN_FREE_F o'zaklarda zanjir jadvali filtri
         * ishlamaydi).
         */
        private boolean splits(String c, int j) {
            ns = 0;
            for (int i = 2; i <= j && i < c.length(); i++)            // c[0..i) == key[0..i)
                if (frequent[i]) add(c, i, bound[i]);
            // O'zak tahrirni o'z ichiga oladi (i > j): p = c[0..i) yoki uning k/q shakli (c[0..i−1) bilan boshlanadi) f ≥ MIN_STEM_F —
            // ya'ni lug'atda p (yoki undan uzun) f ≥ MIN_STEM_F so'z bor; yo'q bo'lsa keyingi bo'linishlar ham (ular p bilan boshlanadi).
            // fs bilan: p oralig'i kalit boshi oralig'idan (kr[j]) harfma-harf toraytiriladi — satr va butun lug'at qidiruvisiz
            int i0 = Math.max(2, j + 1);
            if (fs == null) {
                for (int i = i0; i < c.length(); i++) split(c, i, m.stemFreq(c.substring(0, i)), -1);
            } else {
                long r = kr[j];
                for (int t = j; t < i0 - 1; t++) r = fs.narrow(r, t, c.charAt(t));            // c[0..i0−1)
                for (int i = i0; i < c.length(); i++) {
                    char last = c.charAt(i - 1);
                    long pr = fs.narrow(r, i - 1, last);                                     // p = c[0..i)
                    boolean live = (int) (pr >>> 32) < (int) pr;
                    int fq = -1;
                    if (last == 'g' || last == 'ğ') fq = frequentFreq(fs.narrow(r, i - 1, last == 'g' ? 'k' : 'q'), i);
                    if (live || fq >= 0) split(c, i, live ? frequentFreq(pr, i) : -1, fq);
                    if (!live) break;
                    r = pr;
                }
            }
            return ns > 0;
        }

        /** Eng yaxshi bo'linish bahosi (splits yig'gan bo'linishlardan; −1 — nomzod emas). ph, adj — fonetik va qo'shni tugma bonusi. */
        private double judge(String c, double ph, double adj) {
            double top = spU[0];
            for (int k = 1; k < ns; k++) top = Math.max(top, spU[k]);
            if (outranked(c, top + ph + adj)) return -1;                // score() va Corrector bilan bir xil qo'shish tartibi
            double best = -1;
            for (int left = ns; left > 0; left--) {                     // chegara kamayishi tartibida
                int b = 0;
                for (int k = 1; k < ns; k++) if (spU[k] > spU[b]) b = k;
                double u = spU[b];
                spU[b] = Double.NEGATIVE_INFINITY;
                if (u <= best) break;                                    // qolganlari ham ≤ best
                best = Math.max(best, analysis(c, spI[b], spC[b]));
            }
            return best < 0 || m.d.freq(c) >= 0 ? -1 : best;        // lug'at so'zi — oddiy tuzatishda (nomzod takrorlanmaydi — eslanmaydi)
        }

        /**
         * i > j bo'linish: fp — p = c[0..i) ning stemFreq i (fs bilan — faqat f ≥ MIN_STEM_F bo'lsa, aks holda −1: qaror bir xil),
         * fq — oxiri g/ğ bo'lsa k/q shaklining shunday chastotasi (yo'q — −1). frequentStem(p) bilan aynan bir xil shart.
         */
        private void split(String c, int i, int fp, int fq) {
            char last = c.charAt(i - 1);
            if (fq < 0 && (last == 'g' || last == 'ğ') && fs == null) fq = m.stemFreq(c.substring(0, i - 1) + (last == 'g' ? 'k' : 'q'));
            boolean shortOk = i >= 3;                         // stemLength: ≥ 3 harf yoki 2 harfli fe'l
            boolean ok = fp >= MIN_STEM_F && (shortOk || UzMorph.SHORT_VERB.contains(c.substring(0, 2)));
            if (!ok && fq >= MIN_STEM_F)
                ok = shortOk || UzMorph.SHORT_VERB.contains(c.substring(0, 1) + (last == 'g' ? 'k' : 'q'));
            if (ok) add(c, i, Math.max(fp, fq));
        }

        /**
         * Bo'linish c[0..i) + c[i..] ni ro'yxatga qo'shish (fmax — stemBound(c, i)); tahlilsiz rad etiladi (natija o'zgarmaydi):
         * o'zak MIN_STEM_F dan kam yoki zanjir jadvalda yo'q va o'zak CHAIN_FREE_F dan kam (analysis baribir −1 berardi).
         * Ball chegarasi — analysis formulasi f = fmax bilan (f ≤ fmax, ln o'suvchi).
         */
        private void add(String c, int i, int fmax) {
            if (fmax < MIN_STEM_F) return;
            int ch = 0;
            if (sfx != null) {
                ch = sfx.count(c, i);
                if (ch == 0 && fmax < CHAIN_FREE_F) return;
            }
            spI[ns] = i; spC[ns] = ch;
            spU[ns++] = Math.log(1 + fmax) - PENALTY + CHAIN_W * Math.log(1 + ch);
        }

        /**
         * fs oralig'i r (bosh uzunligi len): max(f(bosh), f(bosh + "moq")) — faqat f ≥ MIN_STEM_F so'zlardan; yo'q — −1. Natija faqat
         * MIN_STEM_F va CHAIN_FREE_F chegaralari bilan solishtiriladi — bosh o'zi ≥ CHAIN_FREE_F bo'lsa "-moq" qidirilmaydi.
         */
        private int frequentFreq(long r, int len) {
            if ((int) (r >>> 32) >= (int) r) return -1;
            int f = fs.exact(r, len);
            if (f >= CHAIN_FREE_F) return f;
            long v = fs.narrow(fs.narrow(fs.narrow(r, len, 'm'), len + 1, 'o'), len + 2, 'q');
            return Math.max(f, fs.exact(v, len + 3));
        }

        /**
         * c = c[0..i) o'zak + zanjir tahlilining bahosi: ln(1 + o'zak f) − PENALTY + CHAIN_W · ln(1 + zanjir sanog'i); −1 — tahlil
         * yo'q, o'zak kam ishlatiladi yoki (sfx bo'lsa) zanjir Suffixes jadvalida yo'q. ch — sfx.count(c[i..]) (add hisoblagan).
         */
        private double analysis(String c, int i, int ch) {
            String s = UzMorph.stemAt(c, i, m);
            int f = s == null ? -1 : m.stemFreq(s);
            if (f < MIN_STEM_F) return -1;
            if (sfx != null && ch == 0 && f < CHAIN_FREE_F) return -1;
            return Math.log(1 + f) - PENALTY + CHAIN_W * Math.log(1 + ch);
        }

        /** stemAt qaytara oladigan o'zaklar (c[0..i) yoki oxiri g/ğ bo'lsa k/q shakli) chastotasining yuqori chegarasi. */
        private int stemBound(String c, int i) {
            String p = c.substring(0, i);
            int f = m.stemFreq(p);
            char last = c.charAt(i - 1);
            if (last == 'g' || last == 'ğ') f = Math.max(f, m.stemFreq(p.substring(0, i - 1) + (last == 'g' ? 'k' : 'q')));
            return f;
        }
    }
}
