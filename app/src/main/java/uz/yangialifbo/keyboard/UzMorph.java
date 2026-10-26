package uz.yangialifbo.keyboard;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * O'zbek so'z shaklining oddiy morfologik tekshiruvi — imlo tekshiruvida yolg'on qizil chiziqni kamaytirish uchun (D-032).
 * So'z = lug'atdagi o'zak + qo'shimchalar zanjiri (ko'pi bilan 5) bo'lsa — "tuzilishi to'g'ri" deb hisoblanadi:
 *   sudi = sud + i, saylovi = saylov + i, yaratib = yarat(moq) + ib, kitoblarimizdagi = kitob + lar + imiz + dagi.
 * To'liq tahlilchi emas — yopiq qo'shimchalar ro'yxati va unli/undosh mosligi (-i/-im undoshdan, -si/-m unlidan keyin),
 * o'zak oxiridagi k→g, q→ğ. Qoidalar linguist o'lchovidan (2026-10-26, Leipzig): yolg'on chiziq 1.05% → 0.32% (4 qoida bilan).
 * Android'siz, holatsiz — test qilinadi.
 */
final class UzMorph {
    private UzMorph() {}

    private static Set<String> set(String s) { return new HashSet<>(Arrays.asList(s.split(" "))); }

    /** Ot (va sifat) qo'shimchalari: ko'plik, egalik, kelishik, -dagi, -lik, -çi… */
    static final Set<String> NOUN = set("lar ning ni ga ka qa da ta dan tan dagi tagi gi ki day dek ça li siz lik lig çi dir mi"
            + " u yu ku gina kina qina im ing i imiz ingiz m ng si miz ngiz lab çalik roq inçi nçi tadan ov ala");
    /** Fe'l qo'shimchalari (o'zak + moq lug'atda bo'lsa): -di, -gan, -ib, -yap, -moqda, -sa, -ma, nisbat, sifatdosh… */
    static final Set<String> VERB = set("moq iş ş di dim ding dik gan kan qan ib b a y man san miz siz yap ti moqda moqçi sa k m"
            + " ng ngiz ma mas may gin ing ingiz il l in n dir tir t ir iz gaz ar r digan yotgan guncha gunça gaç kaç qaç sin lar"
            + " mi ku u yu da dan ni ga i si ning dagi çi lik ligi dek day im imiz");
    /** Faqat undoshdan keyin qo'shiladi. */
    private static final Set<String> AFTER_CONS = set("im ing i imiz ingiz inçi ov ala iş ib a il in ir iz ar");
    /** Faqat unlidan keyin qo'shiladi. */
    private static final Set<String> AFTER_VOWEL = set("m ng miz ngiz si b y l n ş r nçi t k");
    /** Ikki harfli fe'l o'zaklari (ol-moq, de-moq…) — boshqa o'zaklar kamida 3 harf (aks holda "tomnidan" = to-moq + …). */
    private static final Set<String> SHORT_VERB = set("ol de ye et ur ot ek iç ut ay oş uç in");
    private static final String VOWELS = "aeiouö";

    /** Yolg'iz yozilgan qo'shimcha ("Maşʼal" ning, 400 dan, OAV larda) — xato emas. */
    static final Set<String> DETACHED = set("ning ni ga da dan ta tasi tasida tasini tadan nçi inçi dagi gi lar larda larni"
            + " larga larning lari larini si sida ku mi çi yu");

    /** Lug'at: kalit (kichik harf, yangi alifbo) → chastota, yo'q bo'lsa −1. */
    interface Dict { int freq(String key); }

    /** Kalit = lug'atdagi o'zak (chastotasi ≥ 1) + qo'shimchalar zanjirimi. */
    static boolean analyzable(String key, Dict d) {
        for (int i = key.length() - 1; i >= 2; i--) {
            String p = key.substring(0, i), rest = key.substring(i);
            if (stemOk(p, p, rest, d)) return true;
            char last = p.charAt(p.length() - 1);
            if (last == 'g' && stemOk(p.substring(0, i - 1) + "k", p, rest, d)) return true;   // yurak → yuragi
            if (last == 'ğ' && stemOk(p.substring(0, i - 1) + "q", p, rest, d)) return true;   // qişloq → qişloği
        }
        return false;
    }

    /** q — lug'atda qidiriladigan o'zak, p — so'zdagi ko'rinishi (unli/undosh mosligi shundan). */
    private static boolean stemOk(String q, String p, String rest, Dict d) {
        if (q.length() >= 3 && d.freq(q) >= 1 && chain(rest, p, 0, NOUN)) return true;
        return (q.length() >= 3 || SHORT_VERB.contains(q)) && d.freq(q + "moq") >= 1 && chain(rest, p, 0, VERB);
    }

    private static boolean chain(String s, String prev, int depth, Set<String> suffixes) {
        if (s.isEmpty()) return depth > 0;
        if (depth >= 5) return false;
        for (int l = 1; l <= Math.min(7, s.length()); l++) {
            String x = s.substring(0, l);
            if (suffixes.contains(x) && attaches(prev, x) && chain(s.substring(l), x, depth + 1, suffixes)) return true;
        }
        return false;
    }

    private static boolean attaches(String prev, String suf) {
        if (prev.isEmpty()) return true;
        boolean vowel = VOWELS.indexOf(prev.charAt(prev.length() - 1)) >= 0;
        if (vowel && AFTER_CONS.contains(suf)) return false;
        return vowel || !AFTER_VOWEL.contains(suf);
    }

    /** Ikki so'z faqat bitta "skelet" juftligi bilan farq qiladimi: h/x, ş/s, ç/c, ö/o, ğ/g (xayot ↔ hayot). */
    static boolean skeletonPair(String a, String b) {
        if (a.length() != b.length()) return false;
        int diff = -1;
        for (int i = 0; i < a.length(); i++) {
            if (a.charAt(i) == b.charAt(i)) continue;
            if (diff >= 0) return false;
            diff = i;
        }
        if (diff < 0) return false;
        String pair = "" + a.charAt(diff) + b.charAt(diff);
        for (int i = 0; i < SKELETON.length(); i += 2) if (SKELETON.regionMatches(i, pair, 0, 2)) return true;
        return false;
    }

    /** Juftlar ikki harfdan: hx xh şs sş çc cç öo oö ğg gğ */
    private static final String SKELETON = "hxxhşssşçccçöooöğggğ";
}
