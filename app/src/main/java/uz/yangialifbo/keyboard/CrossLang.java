package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Boshqa til rejimida yozilgan o'zbekcha so'z (1.8.0 F1): English rejimida `yaxshimisiz` → yaxşimisiz, Русский rejimida
 * `кандай` → қандай (yoki Ўзбекча yoqilmagan bo'lsa → qanday). Faqat TAKLIF (D-013): tanlansa so'z almashadi va klaviatura
 * o'zbek tiliga o'tadi (LayoutSwap bilan bir xil yo'l — AlifboIME.pickSwap). Hech narsa saqlanmaydi va o'rganilmaydi.
 *
 * LayoutSwap dan farqi: bu yerda tugma joyi emas, harfning o'zi bir xil — faqat ingliz/rus klaviaturasida yo'q harflar
 * "noaniq": lotinda o → ö, g → ğ, h ↔ x (sh/ch/o'/g' — Transliterator bilan); kirillda у → ў, к → қ, г → ғ, х → ҳ.
 * Variantlar noaniq joylar to'plamlari (0, 1, 2, … MAX_FLIPS o'zgarish), ro'yxatda (swap_<til>.txt) eng ko'p
 * ishlatiladigani tanlanadi. Yo'nalishlar faqat o'zbek tiliga qarab: en → uz, ru → uzc, ru → uz (kod almashinuvi gap ichida —
 * bitta ruscha so'z uchun o'zbek klaviaturasini almashtirish noqulay). Android'siz — test qilinadi.
 */
final class CrossLang {
    private CrossLang() {}

    static final int MIN_LETTERS = 3, MAX_VARIANTS = 32, MAX_FLIPS = 3;
    /** Morfologik tanish (UzMorph) faqat shuncha o'zgarishgacha bo'lgan variantga (axlat variant qo'shimcha bilan "tanilmasin"). */
    static final int MORPH_MAX_FLIPS = 1;
    /** Yo'nalishlar (CrossEval natijasiga qarab: yolg'on ishga tushish mezoni bajarilmasa — false). */
    static boolean EN_UZ = true, RU_UZC = true, RU_UZ = true;

    /** Yo'nalish ruxsat etilganmi: en→uz, ru→uzc, ru→uz (boshqasi false). */
    static boolean pair(Lang from, Lang to) {
        if (from == Lang.EN) return to == Lang.UZ && EN_UZ;
        if (from == Lang.RU) return (to == Lang.UZ_CYRL && RU_UZC) || (to == Lang.UZ && RU_UZ);
        return false;
    }

    // ---------- variantlar ----------
    /** Nomzodlar (to.canonical, takrorsiz, ≤ max): o'zgarishlar soni bo'yicha o'sib boradi, birinchisi — 0 o'zgarish. */
    static List<String> variants(String typed, Lang from, Lang to, int max) {
        List<String> out = new ArrayList<>();
        generate(typed, from, to, max, out, null);
        return out;
    }

    /** O'zgarishlar soni (test va tartib uchun) — variants() bilan bir xil tartibda; variant yo'q bo'lsa −1. */
    static int flips(String typed, String variant, Lang from, Lang to) {
        List<String> out = new ArrayList<>();
        List<Integer> fl = new ArrayList<>();
        generate(typed, from, to, MAX_VARIANTS, out, fl);
        int i = out.indexOf(variant);
        return i < 0 ? -1 : fl.get(i);
    }

    private static void generate(String typed, Lang from, Lang to, int max, List<String> out, List<Integer> fl) {
        if (typed == null || typed.isEmpty() || max <= 0 || !pair(from, to)) return;
        String w = typed.toLowerCase(Locale.ROOT);
        if (from == Lang.EN) {
            // sh → ş, o' → ö va h.k. (o'zbek lotin klaviaturasi yozganda qilgan almashtirish)
            String base = Lang.UZ.canonical(Transliterator.convert(w, Transliterator.TO_NEW, false));
            enumerate(base, LAT_FROM, LAT_TO, max, out, fl, null);
            return;
        }
        if (w.indexOf('ы') >= 0 || w.indexOf('щ') >= 0) return;    // o'zbek kirillida faqat o'zlashmalarda
        if (to == Lang.UZ_CYRL) { enumerate(w, CYR_FROM, CYR_TO, max, out, fl, Lang.UZ_CYRL); return; }
        // ru → uz: kirill variantlari (ё saqlangan holda — ёшлар → yoşlar), har biri yangi lotinga; takrorlar tashlanadi
        List<String> cyr = new ArrayList<>();
        List<Integer> cfl = new ArrayList<>();
        enumerate(w, CYR_FROM, CYR_TO, max, cyr, cfl, null);
        for (int i = 0; i < cyr.size() && out.size() < max; i++) {
            String v = Lang.UZ.canonical(Transliterator.convert(cyr.get(i), Transliterator.TO_NEW, false));
            if (out.contains(v)) continue;
            out.add(v);
            if (fl != null) fl.add(cfl.get(i));
        }
    }

    // Noaniq harflar: shu harf o'rnida o'zbekcha boshqa harf bo'lishi mumkin (ingliz/rus klaviaturasida yo'q)
    private static final String LAT_FROM = "oghx", LAT_TO = "öğxh";
    private static final String CYR_FROM = "укгх", CYR_TO = "ўқғҳ";

    /**
     * base dagi noaniq joylarning 0, 1, … MAX_FLIPS tasini almashtirgan variantlar (chapdan o'ngga). canon — null bo'lmasa,
     * natija shu tilning yagona ko'rinishiga keltiriladi.
     */
    private static void enumerate(String base, String from, String to, int max, List<String> out, List<Integer> fl, Lang canon) {
        int[] pos = new int[base.length()];
        int n = 0;
        for (int i = 0; i < base.length(); i++) {
            char c = base.charAt(i);
            if (from.indexOf(c) < 0) continue;
            // g' allaqachon ğ bo'lgan; g dan keyin apostrof qolgan bo'lsa (tutuq) — tegilmaydi
            if (c == 'g' && i + 1 < base.length() && base.charAt(i + 1) == '\'') continue;
            pos[n++] = i;
        }
        char[] buf = base.toCharArray();
        for (int k = 0; k <= Math.min(MAX_FLIPS, n) && out.size() < max; k++)
            combos(buf, pos, n, 0, k, k, from, to, max, out, fl, canon);
    }

    /** k ta joyni tanlash (leksikografik — chapdan o'ngga); left — hali almashtirilishi kerak bo'lganlar. */
    private static void combos(char[] buf, int[] pos, int n, int start, int left, int k, String from, String to, int max,
                               List<String> out, List<Integer> fl, Lang canon) {
        if (out.size() >= max) return;
        if (left == 0) {
            String s = new String(buf);
            if (canon != null) s = canon.canonical(s);
            if (!out.contains(s)) { out.add(s); if (fl != null) fl.add(k); }
            return;
        }
        for (int i = start; i <= n - left && out.size() < max; i++) {
            int p = pos[i];
            char c = buf[p];
            buf[p] = to.charAt(from.indexOf(c));
            combos(buf, pos, n, i + 1, left - 1, k, from, to, max, out, fl, canon);
            buf[p] = c;
        }
    }

    // ---------- qaror ----------
    /**
     * null — taklif yo'q; aks holda ko'rsatiladigan shakl. LayoutSwap.decide bilan bir xil shartlar: < 3 harf, raqamli yoki
     * harfdan boshqa belgili so'z, KATTA HARFLI qisqartma, faol tilda ma'lum so'z yoki uning boshi (fromDict) — yo'q. Eng kichik
     * chastota darajasi (teng bo'lsa — kam o'zgarishli); 3 harfli natija faqat daraja ≤ SHORT_MAX_TIER. Bosh harf — yozilganiga
     * yoki ro'yxatdagi shaklga qarab (ozbekiston → Özbekiston).
     */
    static String decide(String typed, Lang from, Lang to, LayoutSwap.Words toWords, LayoutSwap.Known fromDict) {
        if (typed == null || toWords == null || !pair(from, to)) return null;
        String w = Suggester.trimApostrophes(typed);
        if (w.isEmpty()) return null;
        int letters = 0;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (Character.isLetter(c)) {
                // So'z faol til yozuvida (ru rejimida lotin "Facebook" — yo'q)
                char l = Character.toLowerCase(c);
                if (from == Lang.EN ? (l < 'a' || l > 'z') : !Transliterator.isCyrillic(l)) return null;
                letters++;
            }
            else if (Suggester.norm(c) != '\'') return null;   // raqam, defis va h.k.
        }
        if (letters < MIN_LETTERS) return null;
        if (letters >= 2 && w.equals(w.toUpperCase(Locale.ROOT)) && !w.equals(w.toLowerCase(Locale.ROOT))) return null;
        String key = from.canonical(w);
        if (fromDict != null && (fromDict.known(key) || fromDict.hasContinuation(key))) return null;
        List<String> vs = new ArrayList<>();
        List<Integer> fl = new ArrayList<>();
        generate(w, from, to, MAX_VARIANTS, vs, fl);
        String best = null;
        int bestTier = Integer.MAX_VALUE;
        for (int i = 0; i < vs.size(); i++) {
            String v = vs.get(i);
            int tier = toWords.tier(v);
            // O'zbek lotin — agglyutinativ: o'zak (ro'yxatda) + qo'shimchalar; faqat kam o'zgarishli variantga
            if (tier < 0 && to == Lang.UZ && v.length() >= LayoutSwap.MIN_MORPH && fl.get(i) <= MORPH_MAX_FLIPS
                    && UzMorph.analyzable(v, toWords.asDict())) tier = 10;
            if (tier >= 0 && tier < bestTier) { best = v; bestTier = tier; }   // teng — oldingisi (kam o'zgarish) qoladi
        }
        if (best == null) return null;
        if (best.length() <= 3 && bestTier > LayoutSwap.SHORT_MAX_TIER) return null;
        boolean cap = Character.isUpperCase(w.charAt(0)) || toWords.capitalized(best);
        // Yagona ko'rinishda ё → е; ko'rsatishda yozilgan ё qaytadi (ёшлар, ешлар emas) — ru → uzc harfma-harf mos
        if (to == Lang.UZ_CYRL && best.length() == w.length() && best.indexOf('е') >= 0) {
            char[] b = best.toCharArray();
            for (int i = 0; i < b.length; i++) if (b[i] == 'е' && Character.toLowerCase(w.charAt(i)) == 'ё') b[i] = 'ё';
            best = new String(b);
        }
        return cap ? best.substring(0, 1).toUpperCase(Locale.ROOT) + best.substring(1) : best;
    }
}
