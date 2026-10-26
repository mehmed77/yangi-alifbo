package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Tizim imlo tekshiruvining qaror qoidalari (UzSpellCheckerService). Android'siz — test qilinadi.
 *
 * KONSERVATIV: so'z faqat ikki shart birga bajarilsa xato deb belgilanadi —
 *   (a) lug'atda ham, shaxsiy so'zlarda ham yo'q;
 *   (b) Corrector 1-masofada yetarli chastotali (MIN_FREQ) nomzod topdi.
 * Nomzodsiz noma'lum so'z (agglyutinativ shakl, atoqli ot, chet so'z) belgilanmaydi — yolg'on qizil chiziq eng katta xavf.
 * Nomzod bo'lsa ham belgilanmaydi (linguist o'lchovi, 2026-10-26: yolg'on chiziq 1.05% → 0.32%, aniqlik 18% → 45%):
 *   - defisli so'z bo'lagi (yam-yaşil, xatti-harakat) — o'zbekcha;
 *   - yolg'iz qo'shimcha ("Maşʼal" ning, 400 dan) — UzMorph.DETACHED;
 *   - gap o'rtasidagi bosh harfli so'z (atoqli ot: Roza, Marat) — nomzodlardan biri o'zi bosh harfli bo'lmasa;
 *   - o'zak + qo'shimchalar zanjiri (sudi, saylovi, yaratib — UzMorph) — nomzod faqat h/x, ş/s… farqli bo'lmasa (xayot → hayot).
 * Eski alifbo xato emas: Lang.canonical (shahar → şahar, o'g'il → öğil, barcha apostroflar → ').
 *
 * MAXFIYLIK: matn boshqa ilovalardan keladi — bu klass hech narsa saqlamaydi, o'rganmaydi, holatsiz (D-032).
 */
final class SpellLogic {
    private SpellLogic() {}

    /** Nomzod lug'atda kamida shuncha marta uchragan bo'lishi kerak (linguist o'lchovi bilan tanlangan — TESTING.md). */
    static final int MIN_FREQ = 10;
    static final int MAX_SUGGESTIONS = 5;

    /** Shaxsiy so'zlar — faqat o'qish (PersonalWords.count). null — yo'q (Keystore ishlamaydi yoki o'chiq). */
    interface Known { boolean contains(String key); }

    static final class Result {
        final boolean typo;
        final boolean known;          // so'z tanildi (lug'atda, shaxsiy, to'g'ri shakl, tekshirilmaydigan turdagi) — boshqa til paketi
                                      // uni xato deb belgilay olmaydi; false + typo=false — "bilmayman" (nomzod yo'q, alifbosi boshqa)
        final String[] suggestions;
        Result(boolean typo, boolean known, String[] suggestions) { this.typo = typo; this.known = known; this.suggestions = suggestions; }
    }

    static final Result OK = new Result(false, true, new String[0]);
    static final Result UNSURE = new Result(false, false, new String[0]);

    /**
     * So'z qaysi til paketlarida tekshiriladi — tizim tili (sessiya) emas, so'zning YOZUVI bo'yicha. Telefon ruscha bo'lsa ham
     * o'zbekcha lotin so'z o'zbek lug'atida tekshiriladi. Lotin so'z — o'zbek va ingliz (birinchisi asosiy: takliflar avval
     * undan): ingliz so'zi (and, for) o'zbek lug'atida yolg'on xato bo'lmasin (o'lchov: en top-1000 dan 15.7%). Kirill so'z —
     * rus — faqat ruscha telefonda (o'zbek va inglizcha sessiyada tekshirilmaydi).
     */
    static Lang[] route(Lang session, String word) {
        boolean cyr = false, lat = false;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (!Character.isLetter(c) || Engine.isApostrophe(c)) continue;
            if (c >= 0x400 && c <= 0x4FF) cyr = true; else if (c < 0x250) lat = true;
        }
        if (cyr == lat) return new Lang[0];                 // harfsiz yoki aralash — tekshirilmaydi
        // Kirill — faqat ruscha telefonda (u yerda rus belgilay oladi); inglizcha telefonda ru belgilay olmasdi (mayFlag),
        // ~22 MB paket bekorga yuklanardi; o'zbek telefonda — o'zbek kirill imlo uchun hali o'lchanmagan
        if (cyr) return session == Lang.RU ? new Lang[]{Lang.RU} : new Lang[0];
        return session == Lang.EN ? new Lang[]{Lang.EN, Lang.UZ} : new Lang[]{Lang.UZ, Lang.EN};
    }

    /**
     * Shu til paketi xato belgilay oladimi yoki faqat "taniyman" deya oladi. O'zbek va sessiya tili — belgilaydi; boshqasi
     * (ruscha telefonda ingliz) faqat tanish uchun: o'lchov — ingliz lug'ati o'zbekcha matnda yolg'on chiziqni 0.63% → 0.87% ga
     * oshirardi (raisning → raising, Klinton → Clinton).
     */
    static boolean mayFlag(Lang session, Lang l) { return l == Lang.UZ || l == session; }

    /**
     * Bir nechta paket bo'yicha: birortasi so'zni tanisa — to'g'ri; hech biri tanimasa va belgilay oladigan (mayFlag) paketda
     * nomzod bo'lsa — xato (takliflar paketlar tartibida, takrorsiz, ko'pi bilan MAX_SUGGESTIONS); aks holda — belgilanmaydi.
     * @param personal, mayFlag null yoki packs bilan bir xil uzunlikda; mayFlag null — hammasi belgilay oladi
     */
    static Result checkAll(String raw, LanguagePack[] packs, Known[] personal, boolean[] mayFlag, boolean hyphen,
                           boolean sentenceStart) {
        java.util.LinkedHashSet<String> sugg = new java.util.LinkedHashSet<>();
        boolean typo = false;
        for (int i = 0; i < packs.length; i++) {
            Result r = check(raw, packs[i], personal == null ? null : personal[i], hyphen, sentenceStart);
            if (r.known) return OK;
            if (r.typo && (mayFlag == null || mayFlag[i])) { typo = true; for (String s : r.suggestions) sugg.add(s); }
        }
        if (!typo) return UNSURE;
        String[] out = new String[Math.min(MAX_SUGGESTIONS, sugg.size())];
        int k = 0;
        for (String s : sugg) { if (k == out.length) break; out[k++] = s; }
        return new Result(true, false, out);
    }

    /** Bitta so'z, kontekstsiz (tizim faqat so'z yuborgan): gap boshi deb olinadi, defis yo'q. */
    static Result check(String raw, LanguagePack p, Known personal) { return check(raw, p, personal, false, true); }

    /**
     * Bitta so'zni tekshiradi. Paket yoki lug'at yo'q — xato deb hisoblanmaydi.
     * @param hyphen so'z defis bilan qo'shilgan bo'lak (hyphenated)
     * @param sentenceStart so'z gap boshida (sentenceStart) — bosh harf atoqli ot belgisi emas
     */
    static Result check(String raw, LanguagePack p, Known personal, boolean hyphen, boolean sentenceStart) {
        if (p == null || p.dict == null || raw == null) return UNSURE;
        if (raw.indexOf('@') >= 0 || raw.indexOf('#') >= 0) return OK;   // @nik, #teg — trim'dan oldin
        final String w = trim(raw);
        if (skip(w, p.lang)) return OK;
        final String key = p.lang.canonical(w);
        final Suggester d = p.dict;
        if (d.contains(key) || (personal != null && personal.contains(key))) return OK;
        if (!p.corrector.canCorrect(key)) return UNSURE;          // boshqa alifbo yoki juda qisqa/uzun — bilmayman
        boolean uz = p.lang == Lang.UZ;
        if (uz && (hyphen || UzMorph.DETACHED.contains(key))) return OK;
        final Blocklist block = p.block;
        List<String> cands = p.corrector.candidates(key, MAX_SUGGESTIONS, new Corrector.Scorer() {
            @Override public double score(String k) {
                int f = d.freq(k);
                if (f < MIN_FREQ) return -1;
                if (block != null && block.isBlocked(k)) return -1;   // qo'pol so'z hech qachon taklif qilinmaydi
                return Math.log(1 + f);
            }
        });
        if (cands.isEmpty()) return UNSURE;                        // noma'lum, lekin nomzod yo'q — belgilanmaydi
        if (!sentenceStart && Character.isUpperCase(w.charAt(0))) {
            // Gap o'rtasida bosh harf — odatda atoqli ot; nomzod ham atoqli ot bo'lsa (Yepropa → Yevropa) — baribir xato
            boolean properCand = false;
            for (String c : cands) { String f = d.form(c); if (f != null && Character.isUpperCase(f.charAt(0))) properCand = true; }
            if (!properCand) return OK;
        }
        if (uz && UzMorph.analyzable(key, new UzMorph.Dict() {
                @Override public int freq(String k) { return d.freq(k); }
            })) {
            boolean skeleton = false;      // xayotga → hayotga: tuzilishi to'g'ri ko'rinsa ham h/x adashishi — xato
            for (String c : cands) if (UzMorph.skeletonPair(key, c)) skeleton = true;
            if (!skeleton) return OK;
        }
        String[] out = new String[cands.size()];
        for (int i = 0; i < out.length; i++) {
            String form = d.form(cands.get(i));
            out[i] = Suggester.matchCase(form == null ? cands.get(i) : form, w);
        }
        return new Result(true, false, out);
    }

    /** So'z boshi va oxiridagi harf bo'lmagan belgilar (tinish, tirnoq, apostrof — ʻ ʼ ham) olib tashlanadi. */
    static String trim(String s) {
        int a = 0, b = s.length();
        while (a < b && (!Character.isLetterOrDigit(s.charAt(a)) || Engine.isApostrophe(s.charAt(a)))) a++;
        while (b > a && (!Character.isLetterOrDigit(s.charAt(b - 1)) || Engine.isApostrophe(s.charAt(b - 1)))) b--;
        return s.substring(a, b);
    }

    /**
     * Tekshirilmaydi: 2 harfdan qisqa, raqamli, URL/email/@nik/#teg/domen, HAMMASI KATTA qisqartma (BMT),
     * so'z ichida bosh harf (iPhone), o'zbek lotin sessiyasida kirill harf.
     */
    static boolean skip(String w, Lang lang) {
        if (w.length() < 2) return true;
        int letters = 0, upper = 0;
        boolean innerUpper = false;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (Character.isDigit(c) || "@#/:.\\_=&%+".indexOf(c) >= 0) return true;
            if (!Character.isLetter(c)) continue;
            letters++;
            if (Character.isUpperCase(c)) { upper++; if (i > 0) innerUpper = true; }
            if (lang.oldLatin && c >= 0x400 && c <= 0x4FF) return true;
        }
        if (letters < 2 || upper == letters) return true;      // qisqa yoki qisqartma (BMT, SSSR)
        return innerUpper;                                     // iPhone, WhatsApp — brend nomlari
    }

    /**
     * Matnni tekshiriladigan so'zlarga ajratadi: [boshlanish, uzunlik] juftlari. Avval bo'sh joy bo'yicha — URL va email
     * butunligicha qoladi (o'tkazib yuboriladi); bo'lak ichida so'z — harf/raqam/apostrof ketma-ketligi (chiziqcha ajratadi).
     */
    static int[][] tokens(CharSequence text) {
        List<int[]> out = new ArrayList<>();
        int n = text.length(), i = 0;
        while (i < n) {
            if (Character.isWhitespace(text.charAt(i))) { i++; continue; }
            int e = i;
            while (e < n && !Character.isWhitespace(text.charAt(e))) e++;
            if (!technical(text, i, e)) {
                int j = i;
                while (j < e) {
                    if (!wordChar(text.charAt(j))) { j++; continue; }
                    int s = j;
                    while (j < e && wordChar(text.charAt(j))) j++;
                    int t = j;
                    // Chetdagi apostrof — tirnoq (ʻyaxshi kitobʼ); ʻ ʼ Unicode'da "harf" bo'lsa ham olib tashlanadi
                    while (t > s && Engine.isApostrophe(text.charAt(t - 1))) t--;
                    while (s < t && Engine.isApostrophe(text.charAt(s))) s++;
                    if (t > s) out.add(new int[]{s, t - s});
                }
            }
            i = e;
        }
        return out.toArray(new int[0][]);
    }

    private static boolean wordChar(char c) { return Character.isLetterOrDigit(c) || Engine.isApostrophe(c); }

    /** tokens() bo'lagi defis bilan qo'shilganmi (yam-yaşil, xatti-harakat): oldida yoki ortida - yoki –. */
    static boolean hyphenated(CharSequence text, int start, int len) {
        int end = start + len;
        return (start > 0 && isHyphen(text.charAt(start - 1))) || (end < text.length() && isHyphen(text.charAt(end)));
    }

    private static boolean isHyphen(char c) { return c == '-' || c == '–'; }

    /** So'z gap boshidami: oldida (bo'sh joy, tirnoq, qavs o'tkazilib) matn boshi yoki . ! ? … yangi qator. */
    static boolean sentenceStart(CharSequence text, int start) {
        int i = start - 1;
        while (i >= 0 && (Character.isWhitespace(text.charAt(i)) || "«\"“„'‘([—–-".indexOf(text.charAt(i)) >= 0)) {
            if (text.charAt(i) == '\n') return true;
            i--;
        }
        return i < 0 || ".!?…".indexOf(text.charAt(i)) >= 0;
    }

    private static boolean technical(CharSequence s, int from, int to) {
        String t = s.subSequence(from, to).toString().toLowerCase(java.util.Locale.ROOT);
        return t.indexOf('@') >= 0 || t.contains("://") || t.startsWith("www.") || t.startsWith("#");
    }
}
