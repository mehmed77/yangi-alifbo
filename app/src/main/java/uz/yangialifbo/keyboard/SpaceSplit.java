package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Tushib qolgan bo'sh joy (1.7.0 F2): "o'lik" so'zni ikki ma'lum so'zga bo'lish — `salomqalaysan` → `salom qalaysan`,
 * böşliq o'rniga qo'shni harf bosilgan bo'lsa ham (`salombqalaysan`). Faqat taklif (D-013): Predictor qaysi so'zni bo'lish
 * mumkinligini o'zi hal qiladi (splittable), bu klass faqat nomzodlarni ball bilan beradi. Android'siz — test qilinadi.
 *
 * Asos: Bast va b. 2021/2023 — bo'sh joy xatolari alohida, keng tarqalgan xato turi; VelociTap (CHI 2015) — dekoder bo'sh
 * joyni tiklay oladi. Bizda neyron model o'rniga lug'at chastotasi + umumiy bigram (D-002: tashqi kutubxona yo'q).
 * Chegaralar SpaceEval bilan tanlangan (docs/TESTING.md): avval yolg'on bo'linish chegarasi, keyin eng yuqori tiklash.
 */
final class SpaceSplit {
    private SpaceSplit() {}

    /** So'z kamida shuncha belgi; har bo'lak kamida MIN_PART; ko'pi bilan MAX_OUT ta taklif (Predictor). */
    static final int MIN_LEN = 5, MIN_PART = 2, MAX_OUT = 2;
    /**
     * Bigramsiz bo'linish uchun ikkala bo'lak chastotasi (million so'zga) kamida shuncha. 0 — til jadvali (minFreq);
     * > 0 — barcha tillar uchun shu qiymat (SpaceEval, testlar).
     */
    static int MIN_FREQ = 0;
    /**
     * Shundan qisqa bo'lak (2 harfli) bigramsiz faqat juda ko'p ishlatiladigan bo'lsa (≥ SHORT_FREQ million so'zga: va, bu, is,
     * to, на, не): lug'atdagi kam uchraydigan 2 harfli bo'laklar (ка, ст, il) yolg'on beradi. SpaceEval: 300 — uz FPp 0.37%,
     * 1000 — tiklash +2…+7 pp, yolg'on o'zgarmaydi; 3000 — biroz kam.
     */
    static final int SHORT_PART = 3, SHORT_FREQ = 1000;
    /**
     * Chap bo'lak + o'ng bo'lakning shuncha harfi lug'atdagi so'z boshi bo'lsa — bo'linmaydi: yasama/qo'shma so'z
     * (sovrin|dorlar → sovrindor…, boş|qarmasi → boşqarma, пере|прыгнул → перепрыгнуть). O'ng bo'lak shundan uzun bo'lsa;
     * bo'laklar umumiy bigramda uchrasa — tekshirilmaydi (nima gap, не могу).
     */
    static final int GLUE = 2;
    /** Bo'laklar umumiy bigramda uchrasa — bonus; böşliq o'rniga qo'shni harf (2-tur) — jarima. */
    static final double BIGRAM_BONUS = Math.log(20), NEIGHBOR_PENALTY = Math.log(4);

    /** Til ma'lumoti (Predictor adapteri). */
    interface Model {
        /** Lug'at chastotasi, million so'zga (uchragan so'z ≥ 1; faqat imlo lug'atida — 0; yo'q — −1). */
        int freq(String key);
        /** Umumiy bigram "a b" soni (yo'q — 0). */
        int count(String a, String b);
        /** Lug'atda yo'q, lekin o'zak + qo'shimchalar (faqat uz to'liq paketda). */
        boolean wellFormed(String key);
        /** Lug'atda shu bosh qism bilan boshlanadigan uzunroq so'z bormi (imlo lug'atidagilar ham). */
        boolean continues(String prefix);
    }

    /**
     * Bigramsiz bo'linish chegarasi (million so'zga). SpaceEval (3 urug' × 2000 gap): FP3 ≤ 0.3%, FP1 ≤ 0.1%, FPp ≤ 0.3%
     * bajariladigan eng past qiymat — uz 5, uzc 2, ru 10, en 2 (lug'atlar taqsimoti turlicha: uzc 130 ming so'z kichik
     * korpusdan, ru 80 ming so'z katta korpusdan).
     */
    static int minFreq(Lang lang) {
        if (MIN_FREQ > 0) return MIN_FREQ;
        if (lang == null) return 5;
        if ("uzc".equals(lang.id) || "en".equals(lang.id)) return 2;
        if ("ru".equals(lang.id)) return 10;
        return 5;
    }

    /**
     * Bo'linish nomzodlari: (a) bo'sh joy tushib qolgan — `l = key[0,i)`, `r = key[i,len)`; (b) bo'sh joy o'rniga böşliq
     * ustidagi harf — `key[i]` tashlanadi. Bo'lak ma'lum: f ≥ 1 yoki qo'shimchali shakl (→ f = minFreq; kamida bittasi f ≥ 1). Qabul: bigram bor
     * yoki ikkala bo'lak f ≥ minFreq (2 harfli bo'lak — f ≥ SHORT_FREQ); bigramsiz — yasama so'z chegarasi (GLUE) emas.
     * Ball = ln(1+fl) + ln(1+fr) + (bigram ? BIGRAM_BONUS + ln(1+count) : 0) − (b ? NEIGHBOR_PENALTY : 0).
     * @param key PersonalWords.key (kichik harf, ' apostrof)
     * @return "chap o'ng" kalitlar, ball bo'yicha kamayib, takrorsiz, ≤ n
     */
    static List<String> splits(String key, Lang lang, Model m, int n) {
        List<String> out = new ArrayList<>();
        if (key == null || m == null || n <= 0) return out;
        int len = key.length();
        if (len < MIN_LEN) return out;
        List<Double> sc = new ArrayList<>();
        int min = minFreq(lang);
        // (a) tushib qolgan bo'sh joy
        for (int i = MIN_PART; i <= len - MIN_PART; i++) consider(key.substring(0, i), key.substring(i), 0, min, m, out, sc);
        // (b) bo'sh joy o'rniga qo'shni harf
        String nb = spaceNeighbors(lang);
        for (int i = MIN_PART; i < len - MIN_PART; i++)
            if (nb.indexOf(key.charAt(i)) >= 0) consider(key.substring(0, i), key.substring(i + 1), NEIGHBOR_PENALTY, min, m, out, sc);
        while (out.size() > n) { out.remove(out.size() - 1); sc.remove(sc.size() - 1); }
        return out;
    }

    private static void consider(String l, String r, double penalty, int min, Model m, List<String> out, List<Double> sc) {
        if (!part(l) || !part(r)) return;
        // Arzon tekshiruvlar birinchi: lug'at chastotasi (ikkalasi ham lug'atdan tashqarida — yo'q), yasama so'z chegarasi;
        // qo'shimchali shakl tahlili (wellFormed, qimmat) — faqat ikkinchi bo'lak uchragan so'z bo'lsa
        int fl = m.freq(l), fr = m.freq(r);
        if (fl < 1 && fr < 1) return;
        // Bigram bor bo'lsa (nima gap, не могу) — yasama so'z chegarasi tekshirilmaydi (linguist 2026-10-27: nima+ga…, не+мо…
        // lug'atdagi so'z boshi bo'lsa ham bo'linish qoladi; SpaceEval R3: uz +0.7, uzc +0.9, ru +1.4, en +2.9 pp, FP oshmadi)
        int cnt = m.count(l, r);
        if (cnt <= 0 && r.length() > GLUE && m.continues(l + r.substring(0, GLUE))) return;
        if (fl < 1) fl = known(l, fl, min, m);
        if (fl < 1) return;
        if (fr < 1) fr = known(r, fr, min, m);
        if (fr < 1) return;
        if (cnt <= 0 && (fl < min || fr < min
                || (l.length() < SHORT_PART && fl < SHORT_FREQ) || (r.length() < SHORT_PART && fr < SHORT_FREQ))) return;
        double s = Math.log(1 + fl) + Math.log(1 + fr) - penalty;
        if (cnt > 0) s += BIGRAM_BONUS + Math.log(1 + cnt);
        String k = l + " " + r;
        int old = out.indexOf(k);
        if (old >= 0) {                       // takror (ikki tur bir xil bo'linish bersa) — yaxshi balli qoladi
            if (sc.get(old) >= s) return;
            out.remove(old); sc.remove(old);
        }
        int pos = out.size();
        while (pos > 0 && sc.get(pos - 1) < s) pos--;
        out.add(pos, k);
        sc.add(pos, s);
    }

    /** Uchramagan bo'lak (f = freq(w) < 1): lug'atda yo'q, lekin qo'shimchali shakl — min; aks holda 0 (imlo lug'atidagi f=0 ham). */
    private static int known(String w, int f, int min, Model m) {
        return f < 0 && m.wellFormed(w) ? min : 0;
    }

    /** Bo'lak: kamida MIN_PART belgi, faqat harf va ichidagi apostrof (chetida apostrof — `ma' noyöq` emas). */
    private static boolean part(String w) {
        if (w.length() < MIN_PART || w.charAt(0) == '\'' || w.charAt(w.length() - 1) == '\'') return false;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (c != '\'' && !Character.isLetter(c)) return false;
        }
        return true;
    }

    /**
     * Böşliq ustidagi harflar (Layouts: 3-harf qatorida böşliq oralig'iga ± 0.5 tugma tushadiganlar — SpaceSplitTest).
     * uz/en "cvbnm", ru "смитьб", uzc "смить" (1.7.0 rejasi; б ham oraliqda, lekin qo'shilmagan).
     */
    static String spaceNeighbors(Lang lang) {
        if (lang == null) return "";
        if ("ru".equals(lang.id)) return "смитьб";
        if ("uzc".equals(lang.id)) return "смить";
        return "cvbnm";
    }
}
