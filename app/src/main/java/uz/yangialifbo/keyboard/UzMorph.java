package uz.yangialifbo.keyboard;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * O'zbek so'z shaklining oddiy morfologik tekshiruvi — imlo tekshiruvida yolg'on qizil chiziqni kamaytirish uchun (D-032).
 * So'z = lug'atdagi o'zak + qo'shimchalar zanjiri (ko'pi bilan 5) bo'lsa — "tuzilishi to'g'ri" deb hisoblanadi:
 *   sudi = sud + i, saylovi = saylov + i, yaratib = yarat(moq) + ib, kitoblarimizdagi = kitob + lar + imiz + dagi.
 * To'liq tahlilchi emas — yopiq qo'shimchalar ro'yxati va unli/undosh mosligi (-i/-im undoshdan, -si/-m unlidan keyin),
 * o'zak oxiridagi k→g, q→ğ, qo'shimchalar tartibi (follows: ravishdosh/-moqda dan keyin faqat shaxs, sifatdoshga -li yo'q;
 * lug'atda ot bo'lib turgan fe'l shakli — verbTail: olib, borayotgan). Qoidalar linguist o'lchovidan (2026-10-26, Leipzig): yolg'on chiziq 1.05% → 0.32% (4 qoida bilan).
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
            + " mi ku ki u yu da dan ni ga i si ning dagi çi lik ligi dek day im imiz");
    /** Faqat undoshdan keyin qo'shiladi. */
    private static final Set<String> AFTER_CONS = set("im ing i imiz ingiz inçi ov ala iş ib a il in ir iz ar");
    /** Faqat unlidan keyin qo'shiladi. */
    private static final Set<String> AFTER_VOWEL = set("m ng miz ngiz si b y l n ş r nçi t k");
    /** Ikki harfli fe'l o'zaklari (ol-moq, de-moq…) — boshqa o'zaklar kamida 3 harf (aks holda "tomnidan" = to-moq + …). */
    static final Set<String> SHORT_VERB = set("ol de ye et ur ot ek iç ut ay oş uç in öl öp öç oç");
    static final String VOWELS = "aeiouö";

    /** Qo'shimchalar tartibi (morfotaktika, linguist 2026-10-26): ravishdoshdan (-ib/-b) keyin faqat shaxs/bog'lama — kelibman,
     *  kelibdi, olibdir, bilibmi; ot kelishigi va nisbat yo'q (olibni, bilibga, kelibir — xato). */
    static final Set<String> AFTER_GERUND = set("man san miz siz di ti dir mi ku");
    /** Ravishdosh (yoki -moqda) + shaxs/bog'lamadan keyin: -mi dan keyin shaxs (kelibmisiz), boshqalaridan keyin -lar/-mi/-ku
     *  (kelibdilar, olibdirmi, kelmoqdalarmi); kelibdim, olibtib, olibdirdi, kelmoqdalarni — yo'q. */
    static final Set<String> AFTER_GERUND_MI = set("man san miz siz");
    static final Set<String> AFTER_GERUND_END = set("lar mi ku ki");
    /** -moqda dan keyin faqat shaxs/bog'lama (kelmoqdalar, kelmoqdami); kelmoqdani, kelmoqdaning — xato. */
    static final Set<String> AFTER_MOQDA = set("man san miz siz dir mi lar ku");
    /** Sifatdosh (-gan, -yotgan, -digan): -li, -lab qo'shilmaydi (borayotganli — xato); -lar, -ni, -lik, -i… qoladi. */
    static final Set<String> PARTICIPLE = set("gan kan qan yotgan digan");
    private static final Set<String> NOT_AFTER_PARTICIPLE = set("li lab");
    /** -a ravishdosh, -di/-ti zamon, -i dan keyin nisbat (-n -t -in -ir -iz), -k, -çi kelmaydi (linguist 2026-10-27): bilan ≠ bil+a+n,
     *  oldin ≠ ol+di+n, oltin ≠ ol+ti+n, kelan, keldin — yangi -moq o'zaklari bilan oddiy so'zlar fe'l deb tahlil qilinmasin. */
    static final Set<String> AFTER_A_DI_I = set("a di ti i");
    private static final Set<String> NOT_AFTER_A_DI_I = set("n t k in ir iz çi inçi nçi ki");
    /** -k faqat shulardan keyin: kettik, bormikin, olmadimikin, olsak; kelmak, yozmak — yo'q. */
    static final Set<String> BEFORE_K = set("di ti sa mi");
    /** -ki dan keyin faqat kelishik/ko'plik, -day/-ku (menikida, senikilar, xudonikiku); bog'lama -ki (keldiki, olibdiki) — oxirgi: kiy, ki+ti+b — yo'q. */
    static final Set<String> AFTER_KI = set("da dan dir lar ga ni ning mi day dek ku");
    /** Kelishik — ot zanjirining oxiri (linguist 2026-10-27, T5): undan keyin ko'plik/egalik/kelishik yo'q (taksigani, dökongalar,
     *  ni+ni, telegramdansiz — xato), faqat yuklama/bog'lama: menga+ça, uyda+man, uydagi, akamniki, uydan+mi. -ta (sanoq ham) kirmaydi.
     *  Faqat ot zanjirlarida (chain(…, NOUN)) — fe'l zanjiridagi ni/ga (ni+b, ni+ş) tegilmaydi. */
    static final Set<String> CASE_END = set("ga ka qa ni ning dan tan da");
    /** Fe'l zanjirida o'zakdan (yoki nisbatdan) keyingi -ing/-ingiz/-ng/-ngiz — buyruq: undan keyin faqat -lar (yuboringlar;
     *  yuboringni, yuboringizda — xato). Otlashgan shakldan keyin esa egalik: borgan+ing+ni, öqiş+ing+ni (NOMINAL). */
    static final Set<String> IMPERATIVE_SUF = set("ing ingiz ng ngiz");
    static final Set<String> NOMINAL = set("gan kan qan yotgan digan iş ş moq");
    static final Set<String> AFTER_IMPERATIVE = set("lar");
    static final Set<String> AFTER_CASE_GA = set("ça mi ku dir gina yu u");
    static final Set<String> AFTER_CASE_NI = set("mi ku yu u gina ki");
    static final Set<String> AFTER_CASE_NING = set("mi ku yu u ki gina");
    static final Set<String> AFTER_CASE_DAN = set("mi ku yu u dir gina man san miz siz");
    static final Set<String> AFTER_CASE_DA = set("gi mi ku yu u dir gina man san miz siz lar ki");
    /** Ravishdosh lug'atda ot bo'lib turmasligi: so'z + shu qo'shimchalar lug'atda bo'lsa — haqiqiy ot (kitob, talab, maktab). */
    private static final Set<String> NOUN_EVIDENCE = set("ni ga lar i si da dan ning im");
    /** Fe'l o'zagi dalili (o'zak + shu qo'shimcha lug'atda, f ≥ 1): -moq lug'atda bo'lmasa ham (bil-di, bor-gan). */
    private static final Set<String> VERB_EVIDENCE = set("di gan sa ma may mas dim adi ydi yap");
    /** -ib bilan tugagan, lug'atda ot shakllari yo'q va kamida shuncha chastotali so'z — fe'l dalilisiz ham ravishdosh (ajoyib). */
    static final int GERUND_FREQ = 100;

    /** O'zgarmas so'zlar (1.8.0): bog'lovchi, yuklama, ko'makchi, ravish-modal — ot o'zagi emas, kelishik/egalik/ko'plik olmaydi
     *  (lekinni, çunkiga, yokida — xato). Korpusda (Leipzig, D-041) so'z+ni/ga/da/lar deyarli 0. Ot bo'lib ham keladiganlar
     *  kirmaydi: hali (hal+i), qadar (taqdir), bois (boisdan), yana (yanada), emas/ekan (emasmi, ekanlar). Suffixes.complete
     *  bularga hech qanday zanjir qo'shmaydi (faqatgina, balkim, hattoki — lug'atdan); imlo (analyzable) — faqat INVARIANT_PARTICLE. */
    static final Set<String> INVARIANT = set("lekin ammo biroq çunki balki yoki hatto ya'ni yaʼni faqat va ham hamda endi agar"
            + " garçi mabodo bilan uçun sari kabi singari tufayli orqali haqida albatta xuddi göyo aslida deyarli");
    /** O'zgarmas so'zdan keyin imloda to'g'ri deb hisoblanadigan yuklamalar: faqatku, bilanmi, uçungina, göyoki. */
    static final Set<String> INVARIANT_PARTICLE = set("mi ku yu u gina ki");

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

    /**
     * analyzable bilan aynan bir xil sikl (o'ngdan chapga — eng uzun o'zak birinchi), lekin topilgan o'zakni qaytaradi: lug'atdagi
     * ko'rinishida (yuragi → yurak), fe'l bo'lsa -moq siz (ketayotgan → ket); topilmasa null. stem(k, d) != null ⇔ analyzable(k, d)
     * (MorphFixTest tekshiradi). MorphFix (1.9.0 F1) shu bilan nomzodning o'zagi chastotasini oladi; analyzable o'zgarmaydi.
     */
    static String stem(String key, Dict d) {
        for (int i = key.length() - 1; i >= 2; i--) {
            String s = stemAt(key, i, d);
            if (s != null) return s;
        }
        return null;
    }

    /** Bitta bo'linish nuqtasi (2 ≤ i < key.length()): key[0..i) o'zak + key[i..] zanjir bo'lsa — o'zak (stem kabi), aks holda null. */
    static String stemAt(String key, int i, Dict d) {
        String p = key.substring(0, i), rest = key.substring(i);
        if (stemOk(p, p, rest, d)) return p;
        char last = p.charAt(i - 1);
        if (last == 'g') { String q = p.substring(0, i - 1) + "k"; if (stemOk(q, p, rest, d)) return q; }
        if (last == 'ğ') { String q = p.substring(0, i - 1) + "q"; if (stemOk(q, p, rest, d)) return q; }
        return null;
    }

    /** q — lug'atda qidiriladigan o'zak, p — so'zdagi ko'rinishi (unli/undosh mosligi shundan). */
    private static boolean stemOk(String q, String p, String rest, Dict d) {
        if (INVARIANT.contains(q)) return d.freq(q) >= 1 && particles(rest, p);     // lekinni — yo'q, faqatku — bor
        if (q.length() >= 3 && d.freq(q) >= 1) {
            String tail = verbTail(q, d);     // lug'atdagi fe'l shakli (olib, borayotgan) — qo'shimchalar shu shakldan keyin
            if (tail == null ? chain(rest, p, 0, NOUN)
                    : (chainAfter(rest, tail, false) || (gerund(tail) && chainAfter(rest, tail, true)))) return true;
        }
        return (q.length() >= 3 || SHORT_VERB.contains(q)) && d.freq(q + "moq") >= 1 && chain(rest, p, 0, VERB);
    }

    /** s — o'zgarmas so'zdan keyingi bitta yoki ikkita yuklama (INVARIANT_PARTICLE, unli/undosh mosligi bilan). */
    private static boolean particles(String s, String prev) {
        if (s.isEmpty()) return false;
        for (int l = 1; l <= Math.min(4, s.length()); l++) {
            String x = s.substring(0, l);
            if (!INVARIANT_PARTICLE.contains(x) || !attaches(prev, x)) continue;
            String r = s.substring(l);
            if (r.isEmpty() || (INVARIANT_PARTICLE.contains(r) && attaches(x, r))) return true;
        }
        return false;
    }

    /**
     * Zanjir s fe'l shakli tail (verbTail) dan keyin to'g'rimi: ot (verb=false) yoki fe'l qo'shimchalari bilan, follows tartibida.
     * Suffixes.complete ham shundan foydalanadi (bitta manba).
     */
    static boolean chainAfter(String s, String tail, boolean verb) {
        return !s.isEmpty() && chain(s, tail, 0, verb ? VERB : NOUN);
    }

    static boolean gerund(String tail) { return "ib".equals(tail) || "b".equals(tail); }

    /** Fe'l shaklini yopuvchi qo'shimcha (ravishdosh, -moqda): undan keyin shaxs/bog'lama, keyin faqat AFTER_GERUND_* . */
    static boolean closing(String s) { return gerund(s) || "moqda".equals(s); }

    /**
     * Qo'shimcha suf qo'shimcha prev dan keyin kela oladimi (tartib; unli/undosh mosligi — attaches). prev "+di" ko'rinishida
     * bo'lsa — yopuvchi qo'shimchadan (closing) keyingisi (chain shunday belgilaydi: "di" ravishdoshdan keyin boshqa, keldi dagidan farqli).
     */
    static boolean follows(String prev, String suf) {
        if (prev.startsWith("+")) return (prev.equals("+mi") ? AFTER_GERUND_MI : AFTER_GERUND_END).contains(suf);
        if (prev.startsWith("!")) return AFTER_IMPERATIVE.contains(suf);
        if (gerund(prev)) return AFTER_GERUND.contains(suf);
        if ("moqda".equals(prev)) return AFTER_MOQDA.contains(suf);
        if (PARTICIPLE.contains(prev)) return !NOT_AFTER_PARTICIPLE.contains(suf);
        if ("ki".equals(prev)) return AFTER_KI.contains(suf);
        if ("k".equals(suf)) return BEFORE_K.contains(prev);
        if ("ki".equals(suf) && ("di".equals(prev) || "ti".equals(prev))) return true;   // keldiki, kettiki
        return !(AFTER_A_DI_I.contains(prev) && NOT_AFTER_A_DI_I.contains(suf));
    }

    /**
     * Lug'atda ot sifatida turgan fe'l shakli (olib, borayotgan, kelmoqda): oxiridagi fe'l qo'shimchasi, aks holda null.
     * Ravishdosh -ib/-b: lug'atda ot shakllari (NOUN_EVIDENCE) yo'q va fe'l dalili bor — o'zak+moq, o'zak+di/gan… (VERB_EVIDENCE;
     * -moq lug'atda bo'lmasa ham) yoki -ib so'zi f ≥ GERUND_FREQ. Sifatdosh: -yotgan/-digan doim; -gan/-kan/-qan — fe'l dalili bilan
     * (organ — yo'q). -moqda — doim.
     */
    static String verbTail(String w, Dict d) {
        int n = w.length();
        if (n < 4) return null;
        char last = w.charAt(n - 1);
        if (last == 'b') {
            boolean ib = w.charAt(n - 2) == 'i' && !vowelAt(w, n - 3);
            if (!ib && !vowelAt(w, n - 2)) return null;
            for (String s : NOUN_EVIDENCE) if (d.freq(w + s) >= 1) return null;
            if ((ib && verbRoot(w.substring(0, n - 2), d)) || verbRoot(w.substring(0, n - 1), d)
                    || (ib && d.freq(w) >= GERUND_FREQ)) return ib ? "ib" : "b";
            return null;
        }
        if (last == 'n') {
            if (w.endsWith("yotgan")) return "yotgan";
            if (w.endsWith("digan")) return "digan";
            if (n >= 6 && (w.endsWith("gan") || w.endsWith("kan") || w.endsWith("qan")) && verbRoot(w.substring(0, n - 3), d))
                return w.substring(n - 3);
            return null;
        }
        if (n >= 7 && w.endsWith("moqda")) return "moqda";
        return null;
    }

    /** r — fe'l o'zagimi: r+moq lug'atda yoki r + VERB_EVIDENCE dan biri (f ≥ 1). */
    private static boolean verbRoot(String r, Dict d) {
        if (r.length() < 2 || (r.length() == 2 && !SHORT_VERB.contains(r))) return false;
        if (d.freq(r + "moq") >= 0) return true;
        boolean v = VOWELS.indexOf(r.charAt(r.length() - 1)) >= 0;
        for (String s : VERB_EVIDENCE) {
            if (v ? s.equals("adi") : s.equals("ydi")) continue;     // -adi undoshdan, -ydi unlidan keyin
            if (d.freq(r + s) >= 1) return true;
        }
        return false;
    }

    private static boolean vowelAt(String w, int i) { return i >= 0 && VOWELS.indexOf(w.charAt(i)) >= 0; }

    /**
     * Zanjirdagi x qo'shimchasining follows uchun belgisi: yopuvchidan (ib, b, moqda) keyingisi "+x", fe'l zanjirida buyruq
     * (IMPERATIVE_SUF, oldingisi NOMINAL emas) "!x", aks holda x. tools/build_suffixes.py va SuffixesTest ham shu qoidada.
     */
    static String label(String prev, String x, boolean verb) {
        if (closing(prev)) return "+" + x;
        return verb && IMPERATIVE_SUF.contains(x) && !NOMINAL.contains(prev) && !prev.startsWith("+") ? "!" + x : x;
    }

    /** Ot zanjirida kelishikdan (CASE_END) keyin suf kela oladimi; prev kelishik bo'lmasa — true. */
    static boolean afterCase(String prev, String suf) {
        if (!CASE_END.contains(prev)) return true;
        switch (prev) {
            case "ga": case "ka": case "qa": return AFTER_CASE_GA.contains(suf);
            case "ni": return AFTER_CASE_NI.contains(suf);
            case "ning": return AFTER_CASE_NING.contains(suf);
            case "dan": case "tan": return AFTER_CASE_DAN.contains(suf);
            default: return AFTER_CASE_DA.contains(suf);
        }
    }

    /**
     * p — buyruq shakli (yuboring, yuboringiz, öqing): p = r + -ingiz/-ngiz/-ing/-ng, r+moq lug'atda, r ham p ham ot shakllariga ega emas
     * (NOUN_EVIDENCE: dengiz+da, kitob+ni bor — ot qoladi; p+lar — buyruq ko'pligi ham: yuboringlar, shuning uchun dalil emas).
     * Suffixes.complete bunday o'zakka ot zanjirlarini qo'shmaydi (yuboringni — xato; kitobingni — to'g'ri).
     */
    static boolean imperative(String p, Dict d) {
        for (String suf : new String[]{"ingiz", "ngiz", "ing", "ng"}) {
            if (!p.endsWith(suf)) continue;
            String r = p.substring(0, p.length() - suf.length());
            if (!attaches(r, suf) || !bareVerb(r, d) || nounForms(p, d, true)) continue;
            return true;
        }
        return false;
    }

    /** r — faqat fe'l o'zagi (yubor, kel): r+moq lug'atda, ot shakllari (NOUN_EVIDENCE, kamida ikkitasi) yo'q.
     *  Suffixes.complete bunday o'zakka buyruq qo'shimchasidan boshlanuvchi ot zanjirini qo'shmaydi: yubor + ing+ni — yo'q. */
    static boolean bareVerb(String r, Dict d) {
        return (r.length() >= 3 || SHORT_VERB.contains(r)) && d.freq(r + "moq") >= 0 && !nounForms(r, d, false);
    }

    /** Kamida ikki xil ot shakli lug'atda (f ≥ 1) — bitta tasodifiy yozuv (öqiga:1) dalil emas. */
    private static boolean nounForms(String w, Dict d, boolean skipLar) {
        int n = 0;
        for (String s : NOUN_EVIDENCE) if (!(skipLar && "lar".equals(s)) && d.freq(w + s) >= 1 && ++n >= 2) return true;
        return false;
    }

    /** Qo'shimchalarning barcha bosh qismlari (o'zi ham): chain shu yerda yo'q boshdan uzunroq bo'lakni sinamaydi (natija bir xil). */
    private static Set<String> heads(Set<String> s) {
        Set<String> h = new HashSet<>();
        for (String x : s) for (int l = 1; l <= x.length(); l++) h.add(x.substring(0, l));
        return h;
    }
    private static final Set<String> NOUN_HEADS = heads(NOUN), VERB_HEADS = heads(VERB);

    private static boolean chain(String s, String prev, int depth, Set<String> suffixes) {
        if (s.isEmpty()) return depth > 0;
        if (depth >= 5) return false;
        Set<String> heads = suffixes == NOUN ? NOUN_HEADS : suffixes == VERB ? VERB_HEADS : null;
        for (int l = 1; l <= Math.min(7, s.length()); l++) {
            String x = s.substring(0, l);
            if (heads != null && !heads.contains(x)) break;      // bironta qo'shimcha x bilan boshlanmaydi — uzunroqlari ham yo'q
            if (suffixes.contains(x) && attaches(prev, x) && follows(prev, x) && (suffixes != NOUN || afterCase(prev, x))
                    && chain(s.substring(l), label(prev, x, suffixes == VERB), depth + 1, suffixes)) return true;
        }
        return false;
    }

    static boolean attaches(String prev, String suf) {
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
