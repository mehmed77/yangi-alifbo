package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Takliflar qatorini to'ldiradi — professional klaviaturalardagi kabi kontekstga qarab.
 *
 * Ustuvorlik tartibi (yuqoridagisi birinchi):
 *   0. Aralash yozuv tuzatishi (fixMixed), ingliz apostrofsiz qisqartma, xato so'z tuzatishi (Corrector; faqat taklif)
 *   0½. "O'lik" so'zni ikki so'zga bo'lish — tushib qolgan bo'sh joy (SpaceSplit, 1.7.0 F2; faqat taklif)
 *   0¾. (faqat uz) lug'atda yo'q, lekin o'zak + qo'shimchalar zanjiri bo'lgan tuzatish — MorphFix (1.9.0 F1; faqat taklif)
 *   1. Shaxsiy trigram, shaxsiy bigram, umumiy trigram, umumiy bigram (prefiksga mos)
 *   1½. Verguldan keyin (2.0 F3): verguldan oldingi so'zning shaxsiy (≥ 2 marta), keyin umumiy bigram davomlari
 *   2. Kontekst bo'yicha hech narsa yo'q (verguldan keyin) — gap boshi ro'yxati
 *   3. (so'z yozilayotgan bo'lsa) foydalanuvchi ko'p yozgan so'zlar, keyin umumiy lug'at
 *   4. (faqat uz, bo'sh qolgan o'rinlar) lug'atda yo'q qo'shimchali shakl — Suffixes (1.6.0 F1)
 *   contextRank = true (1.5.0 F3, hozircha o'chiq) — 1 va 3 o'rniga ContextRanker: barcha nomzodlar bitta havzada ball bilan.
 *
 * So'z boshi yozilmagan bo'lsa (bo'sh joydan keyin) — keyingi so'z bashorat qilinadi,
 * tanlangach yana keyingisi chiqadi: foydalanuvchi butun gapni takliflardan tanlab yozishi mumkin.
 */
public final class Predictor {

    public Suggester dict;
    public NgramModel base;
    public PersonalWords words;
    public PersonalPhrases phrases;
    public Blocklist block;
    public Lang lang = Lang.UZ;                 // yagona ko'rinish qoidasi (n-gram kalitlari)
    public Corrector corrector = Corrector.UZ;  // tuzatish alifbosi va klaviatura qatorlari
    public boolean blockRude = true;
    public boolean usePersonal = true;
    public boolean correct = true;      // xato yozilgan so'zga tuzatish taklifi (sozlama)
    public boolean tutuq;               // o'zbek lotin: so'z ichidagi ' — rasmiy tutuq belgisi ʼ bilan ko'rsatiladi (sozlama)
    /**
     * 1.5.0 F3: ContextRanker (stupid backoff + shaxsiy model + yaqinlik) bilan saralash. O'CHIQ: oflayn o'lchovda (PredictEval,
     * docs/TESTING.md) qabul mezoni bajarilmadi — ROADMAP bo'yicha faqat ma'lumot qismi (=N, 16 davom) qabul qilindi.
     * false — 1.4.0 tartibi: shaxsiy tri/bigram → umumiy tri/bigram → shaxsiy so'z → lug'at.
     */
    public boolean contextRank;
    // Emoji taklifi (3-o'rin): til paketidagi kalit so'zlar, telefon ko'rsata oladigan emojilar filtri, oxirgi emojilar
    // (faqat o'qiladi — saralash uchun). emojiKw null — emoji taklifi yo'q. predict() ularni ishlatmaydi.
    public EmojiKeywords emojiKw;
    public EmojiData.Filter emojiFilter;
    public List<String> emojiRecents;
    // Apostrofsiz yozuvni tiklash (F1): til paketidagi skelet indeksi (faqat uz/uzc; boshqa tilda null — tiklash yo'q)
    public SkeletonIndex skel;
    // Qo'shimchali shakllar (1.6.0 F1): faqat uz to'liq paketda (boshqa tilda null — o'zgarishsiz). Ikki bayroq alohida
    // o'lchanadi (SuffixEval, docs/TESTING.md): suffixComplete — bo'sh o'rinlarga yaratilgan shakl (universitetlarimizd →
    // universitetlarimizda); suffixGuard — lug'atda yo'q, lekin to'g'ri tuzilgan so'z (jamiyati) tuzatilmaydi (skelet farqidan tashqari).
    public Suffixes sfx;
    public boolean suffixComplete = true;
    public boolean suffixGuard = true;
    /**
     * Tushib qolgan bo'sh joy (1.7.0 F2): "o'lik" so'z ikki ma'lum so'zga bo'linsa — taklif "chap o'ng" (salomqalaysan →
     * salom qalaysan; faqat taklif, D-013). Tuzatishlardan keyin. Ikki so'zli taklif o'rganilmaydi (AlifboIME.onPick).
     */
    public boolean spaceSplit = true;
    /**
     * Morfologik tuzatish (1.9.0 F1, faqat uz to'liq paketda): lug'atda yo'q, lekin o'zak + qo'shimchalar zanjiridan iborat
     * so'zdagi opechatka (kitobimdq → kitobimda) — lug'at tuzatishlaridan keyin bo'sh qolgan o'rinlarga (MorphFix; faqat taklif).
     */
    public boolean morphFix = true;
    /**
     * Verguldan keyingi bashorat (2.0 F3): "Assalomu alaykum, " — avval "alaykum" ning bigram davomlari (uz n-gram generatori vergul
     * orqali bigramni sanaydi — D-051 T4), keyin gap boshi ro'yxati. Trigram vergul orqali ishlatilmaydi. Faqat uz/uzc (commaBigrams).
     * false — 2.0 gacha bo'lgandek.
     */
    public boolean afterComma = true;
    /**
     * Vergul orqali bigram ishlatiladigan til: uz (generator sanaydi), uzc (PredictEval: Leipzig verguldan keyin 2.8 → 3.2%, 1 harf
     * 19.0 → 19.7%). ru/en n-gramida har bo'lak boshi "<s>" (что, который, and) — gap boshi ro'yxati kuchliroq: verguldan keyingi
     * so'z ru 26.3 → 6.9%, en 11.2 → 4.8% tushardi (docs/TESTING.md).
     */
    private boolean commaBigrams() { return lang == Lang.UZ || lang == Lang.UZ_CYRL; }
    /** Kalitning lug'atdagi (f ≥ 1) eng uzun bosh qismi (≥ 3 harf) atoqli ot (bosh harf bilan) — Özbekistonninv → Özbekiston. */
    private boolean capStem(String key) {
        Suggester d = dict;
        for (int i = key.length() - 1; i >= 3; i--) {
            String p = key.substring(0, i);
            if (d.freq(p) < 1) continue;
            String f = d.form(p);
            return f != null && Character.isUpperCase(f.charAt(0));
        }
        return false;
    }
    /** dict ning f ≥ MorphFix.MIN_STEM_F qismi (LanguagePack.stems) — faqat MorphFix tezligi uchun; null — butun lug'atdan qidiriladi. */
    Suggester stems;
    /** UzMorph/Suffixes/MorphFix uchun lug'at chastotasi (yo'q bo'lsa −1) va f ≥ 20 so'zlar nusxasi (MorphFix tezligi uchun). */
    private final MorphFix.Lex md = new MorphFix.Lex() {
        @Override public int freq(String key) { Suggester d = dict; return d == null ? -1 : d.freq(key); }
        // paketdagi kichik nusxa (stems); yo'q bo'lsa MorphFix filtrsiz ishlaydi (natija bir xil)
        @Override public Suggester frequent() { return stems; }
    };
    /**
     * SpaceSplit uchun ma'lumot: lug'at chastotasi million so'zga (tillar lug'ati turli hajmdagi korpusdan — chegara bitta
     * o'lchovda), umumiy bigram, qo'shimchali shakl (faqat uz to'liq paketda), lug'atdagi so'z boshi (imlo lug'ati ham).
     */
    private final SpaceSplit.Model sm = new SpaceSplit.Model() {
        @Override public int freq(String key) {
            Suggester d = dict;
            if (d == null) return -1;
            int f = d.freq(key);
            return f <= 0 ? f : (int) Math.max(1, Math.round(f * 1e6 / Math.max(1, d.totalFreq())));
        }
        @Override public int count(String a, String b) { NgramModel g = base; return g == null ? 0 : g.count(bkey(a), bkey(b)); }
        @Override public boolean wellFormed(String key) { return sfx != null && Suffixes.wellFormed(key, md); }
        @Override public boolean continues(String prefix) { Suggester d = dict; return d != null && d.hasContinuation(prefix, 0); }
    };

    /** Kursordan oldingi matndan olingan kontekst. */
    public static final class Context {
        public String prefix = "";     // yozilayotgan so'z boshi (bo'sh bo'lishi mumkin)
        public String prev1;           // oldingi so'z yoki "<s>" (gap boshi); null — kontekst yo'q (vergul va h.k.)
        public String prev2;           // undan oldingi so'z yoki "<s>"; null — yo'q
        /**
         * prev1 == null bo'lib, kontekst aynan vergulda uzilgan bo'lsa — verguldan oldingi so'z ("alaykum, " → alaykum); aks holda null.
         * Alohida maydon: prev1 == null ga tayanadigan qoidalar (tiklash, gap boshi, emoji) o'zgarmaydi.
         */
        public String commaPrev;
        public boolean oneSpaceAfterPrev;   // matn oxiri aynan "so'z + bitta bo'sh joy" (emoji taklifi uchun)
        public boolean sentenceStart() { return NgramModel.START.equals(prev1); }
    }

    private static boolean sentenceEnd(char c) { return c == '.' || c == '!' || c == '?' || c == '\n' || c == '…'; }
    private static boolean clauseBreak(char c) { return c == ',' || c == ';' || c == ':' || c == '(' || c == ')'; }
    private static boolean skippable(char c) { return c == ' ' || c == ' ' || "«»\"“”„'—–-".indexOf(c) >= 0; }
    private static boolean wordChar(char c) { return Character.isLetter(c) || Suggester.norm(c) == '\''; }

    /** IME kursordan oldin shuncha belgi o'qiydi. Matn shu uzunlikda bo'lsa, boshi kesilgan — gap boshi deb hisoblanmaydi. */
    public static final int WINDOW = 100;

    /** Matn oxiridan: yozilayotgan so'z, undan oldingi ikki so'z (bir gap/bo'lak ichida). */
    public static Context context(CharSequence before) {
        Context c = new Context();
        if (before == null) before = "";
        c.prefix = Suggester.currentWord(before);
        int len = before.length();
        c.oneSpaceAfterPrev = c.prefix.isEmpty() && len >= 2 && before.charAt(len - 1) == ' ' && wordChar(before.charAt(len - 2));
        int i = before.length() - c.prefix.length() - 1;
        String[] got = new String[2];
        for (int k = 0; k < 2; k++) {
            while (i >= 0 && skippable(before.charAt(i))) i--;
            if (i < 0) { if (before.length() < WINDOW) got[k] = NgramModel.START; break; }
            if (sentenceEnd(before.charAt(i))) { got[k] = NgramModel.START; break; }
            if (clauseBreak(before.charAt(i)) || !wordChar(before.charAt(i))) {
                if (k == 0 && before.charAt(i) == ',') c.commaPrev = wordBefore(before, i - 1);
                break;
            }
            int end = i + 1;
            while (i >= 0 && wordChar(before.charAt(i))) i--;
            got[k] = Suggester.trimApostrophes(before.subSequence(i + 1, end).toString());
            if (got[k].isEmpty()) { got[k] = null; break; }
        }
        c.prev1 = got[0];
        c.prev2 = got[1];
        return c;
    }

    /**
     * end dan (shu belgi ham) chapga: bo'sh joy/qo'shtirnoqdan keyingi butun so'z ("alaykum," → alaykum, «Toşkent», → Toşkent).
     * So'z emas (raqam: "1, 2"; raqamga yopishgan: "5ta,"), oyna chetida kesilgan yoki bo'sh — null.
     */
    private static String wordBefore(CharSequence before, int end) {
        int i = end;
        while (i >= 0 && skippable(before.charAt(i))) i--;
        if (i < 0 || !wordChar(before.charAt(i))) return null;
        int e = i + 1;
        while (i >= 0 && wordChar(before.charAt(i))) i--;
        if (i < 0 ? before.length() >= WINDOW : Character.isLetterOrDigit(before.charAt(i))) return null;
        String w = Suggester.trimApostrophes(before.subSequence(i + 1, e).toString());
        return w.isEmpty() ? null : w;
    }

    /** Til paketidagi ma'lumotlar (shaxsiy so'z va iboralar alohida — words, phrases). */
    public void use(LanguagePack p) {
        dict = p.dict;
        base = p.ngrams;
        block = p.block;
        lang = p.lang;
        corrector = p.corrector;
        skel = p.skel;
        sfx = p.suffixes;
        stems = p.stems;
    }

    /** So'z yozilayotganda emoji uchun kalit kamida shuncha harf (qisqa kalitlar — it, oh, er — faqat so'z tugagach). */
    static final int EMOJI_TYPING_MIN = 4;
    /** ...va lug'atda shu so'z bilan boshlanadigan davomlar undan kamida shuncha baravar kam ishlatilsin (maktab → maktabga). */
    static final int EMOJI_TYPING_RATIO = 2;

    /**
     * Emoji taklifi: bitta bo'sh joydan oldingi so'z yoki yozilayotgan so'z emoji kalitiga aynan mos kelsa, eng mos emoji;
     * aks holda null. Yozilayotgan so'z uchun qo'shimcha shart: kalit ≥ 4 harf va lug'atdagi davomlari (bölişi,
     * maktabga) so'zning o'zidan kamida 2 baravar kam — aks holda emoji so'z yozilayotganda chiqib-yo'qolardi.
     * Kalit — Lang.canonical (eski alifbo ham: o'pdim → öpdim); Ўзбекча — avval lotinga o'giriladi (o'zbek lotin jadvali).
     * Qo'pol yoki yashirilgan so'z — emoji ham yo'q.
     */
    public String emojiFor(Context c) {
        EmojiKeywords kw = emojiKw;
        if (kw == null || c == null) return null;
        String w;
        boolean typing = !c.prefix.isEmpty();
        if (typing) w = c.prefix;
        else if (c.oneSpaceAfterPrev && c.prev1 != null && !NgramModel.START.equals(c.prev1)) w = c.prev1;
        else return null;
        w = Suggester.trimApostrophes(w);
        if (letters(w) < (typing ? EMOJI_TYPING_MIN : 2)) return null;
        String key = "uzc".equals(lang.id) ? Lang.UZ.canonical(Transliterator.convert(w)) : lang.canonical(w);
        String[] e = kw.lookup(key, 1, emojiFilter, emojiRecents);
        if (e.length == 0) return null;
        if (typing) {              // davomlar tekshiruvi — faqat kalit topilganda (lug'at qidiruvi har harfda emas)
            Suggester d = dict;
            if (d == null) return null;
            String own = lang.canonical(w);
            if ((long) d.maxContinuationFreq(own) * EMOJI_TYPING_RATIO > Math.max(d.freq(own), 0)) return null;
        }
        if (rejected(PersonalWords.key(w))) return null;      // isBlocked o'zi canonical qiladi
        return e[0];
    }

    private static int letters(String w) {
        int n = 0;
        for (int i = 0; i < w.length(); i++) if (Character.isLetter(w.charAt(i))) n++;
        return n;
    }

    private static String pkey(String w) { return NgramModel.START.equals(w) ? w : PersonalWords.key(w); }
    private String bkey(String w) { return NgramModel.START.equals(w) ? w : lang.canonical(w); }

    private final ContextRanker ranker = new ContextRanker();

    /** ContextRanker uchun ma'lumot: maydonlar har chaqiruvda o'qiladi (use() yoki qo'lda o'rnatilgan bo'lishi mumkin). */
    private final ContextRanker.Source source = new ContextRanker.Source() {
        @Override String baseKey(String w) { return bkey(w); }
        @Override String personalKey(String w) { return pkey(w); }
        @Override boolean rejected(String key) { return Predictor.this.rejected(key); }
        @Override String[] baseNext(String ctx) { NgramModel b = base; return b == null ? new String[0] : b.next(ctx); }
        @Override int baseCount(String ctx, String w) { NgramModel b = base; return b == null ? 0 : b.count(ctx, w); }
        @Override int baseTotal(String ctx) { NgramModel b = base; return b == null ? 0 : b.total(ctx); }
        @Override long uniFreq(String key) { Suggester d = dict; return d == null ? 0 : d.freq(key); }
        @Override long uniTotal() { Suggester d = dict; return d == null ? 0 : d.totalFreq(); }
        @Override String[] dictPrefix(String prefix, int n) { Suggester d = dict; return d == null ? new String[0] : d.suggest(prefix, n); }
        @Override boolean known(String key) { Suggester d = dict; return d != null && d.contains(key); }
        @Override boolean usePersonal() { return usePersonal; }
        @Override List<String> personalNext(String ctx) {
            PersonalPhrases ph = phrases;
            return ph == null ? new ArrayList<String>() : ph.next(ctx);
        }
        @Override int personalCount(String ctx, String w) { PersonalPhrases ph = phrases; return ph == null ? 0 : ph.count(ctx, w); }
        @Override int personalTotal(String ctx) { PersonalPhrases ph = phrases; return ph == null ? 0 : ph.total(ctx); }
        @Override List<String> personalWords(String prefix, int n) {
            PersonalWords pw = words;
            List<String> out = new ArrayList<>();
            if (pw == null) return out;
            final Suggester d = dict;
            for (String w : pw.suggest(prefix, n, d == null ? null : new PersonalWords.Known() {
                @Override public boolean contains(String key) { return d.contains(key); }
            })) out.add(PersonalWords.key(w));
            return out;
        }
        @Override int wordCount(String key) { PersonalWords pw = words; return pw == null ? 0 : pw.count(key); }
        @Override long wordTotal() { PersonalWords pw = words; return pw == null ? 0 : pw.total(); }
        @Override long wordLast(String key) { PersonalWords pw = words; return pw == null ? 0 : pw.last(key); }
        @Override long wordClock() { PersonalWords pw = words; return pw == null ? 0 : pw.clock(); }
    };

    private boolean rejected(String key) {
        if (blockRude && block != null && block.isBlocked(key)) return true;
        return words != null && words.isHidden(key);
    }

    /** @param capitalize klaviaturada Shift yoqilgan (gap boshida avtomatik) — taklif bosh harf bilan */
    public String[] predict(Context c, int n, boolean capitalize) {
        String[] r = predict(c, n);
        if (capitalize && c.prefix.isEmpty())
            for (int i = 0; i < r.length; i++) if (!r[i].isEmpty()) r[i] = r[i].substring(0, 1).toUpperCase(Locale.ROOT) + r[i].substring(1);
        return r;
    }

    public String[] predict(Context c, int n) {
        final List<String> keys = new ArrayList<>();
        final Set<String> seen = new HashSet<>();
        String pref = c.prefix.isEmpty() ? "" : PersonalWords.key(c.prefix);

        // Kirill va lotin harflari aralash so'z (Тoшкент — "о" lotin): bir yozuvdagi shakli — birinchi taklif
        // Faqat faol til yozuviga (uz/en — lotin, uzc/ru — kirill): boshqa yozuvdagi so'z bu tilning qo'pol so'zlar filtridan o'tmaydi
        String fix = Transliterator.fixMixed(c.prefix);
        if (fix != null && lang.alphabet.indexOf(Character.toLowerCase(fix.charAt(0))) < 0) fix = null;
        // Lug'atda (yoki uning boshi sifatida) bor so'z bo'lsagina: "PCда" → "РСда" kabi taklif haqiqiy takliflarni siqmasin
        if (fix != null && (dict == null || !(dict.contains(lang.canonical(fix)) || dict.hasContinuation(lang.canonical(fix), 0)))) fix = null;
        if (fix != null && !rejected(PersonalWords.key(fix))) { seen.add(PersonalWords.key(fix)); keys.add(PersonalWords.key(fix)); }
        else fix = null;

        // Apostrofsiz/diakritikasiz yozilgan so'z (togri → töğri, кандай → қандай) — tuzatishlardan oldin (faqat taklif, D-013)
        for (String k : restorations(c, n)) {
            if (keys.size() >= n || seen.contains(k)) continue;
            seen.add(k);
            keys.add(k);
        }

        // Ingliz: apostrofi tushib qolgan qisqartma (im → I'm, youre → you're) — birinchi taklif (faqat taklif)
        if ("en".equals(lang.id) && dict != null && !c.prefix.isEmpty() && pref.indexOf('\'') < 0)
            for (int i = 1; i < pref.length() && keys.size() < n; i++) {
                String k = pref.substring(0, i) + "'" + pref.substring(i);
                // "were", "well", "its" — o'zi to'g'ri so'z: qisqartma faqat undan ko'p ishlatilsa (im → I'm, lekin were ≠ we're)
                if (dict.contains(k) && dict.freq(k) > dict.freq(pref) && !seen.contains(k) && !rejected(k)) { seen.add(k); keys.add(k); }
            }

        // Xato yozilgan so'z: eng yaxshi tuzatish birinchi (o'rtada, qalin), qolgan joylarga — keyingi nomzodlar yoki davomlar
        boolean proper = !c.prefix.isEmpty() && Character.isUpperCase(c.prefix.charAt(0)) && !c.sentenceStart();
        List<String> morph = new ArrayList<>();
        for (String k : corrections(c.prefix, n, proper, morph)) {
            if (keys.size() >= n || seen.contains(k)) continue;
            seen.add(k);
            keys.add(k);
        }

        // Tushib qolgan bo'sh joy (1.7.0 F2): tuzatish/tiklashdan keyingi bo'sh o'rin (boshqa nomzod yo'q bo'lsa — o'rtada)
        if (spaceSplit && !c.prefix.isEmpty() && keys.size() < n && splittable(c, pref))
            for (String k : SpaceSplit.splits(pref, lang, sm, SpaceSplit.MAX_OUT)) {
                if (keys.size() >= n || seen.contains(k)) continue;
                int sp = k.indexOf(' ');
                if (rejected(k.substring(0, sp)) || rejected(k.substring(sp + 1))) continue;   // qo'pol yoki yashirilgan bo'lak
                seen.add(k);
                keys.add(k);
            }
        // Morfologik tuzatish (1.9.0 F1) — bo'linishdan keyin (SpaceEval: oldin qo'yilsa bo'linish top-3 dan chiqib qolardi)
        for (String k : morph) {
            if (keys.size() >= n || seen.contains(k)) continue;
            seen.add(k);
            keys.add(k);
        }

        String bpref = c.prefix.isEmpty() ? "" : lang.canonical(c.prefix);
        if (contextRank) {
            // 1.5.0 F3: barcha manbalar bitta havzada ball bilan (ContextRanker) — hozircha o'chiq (docs/TESTING.md o'lchovi)
            if (keys.size() < n && (c.prev1 != null || !c.prefix.isEmpty()))
                for (String k : ranker.rank(c.prev2, c.prev1, c.prefix, n - keys.size(), source, seen)) take1(k, "", keys, seen, n);
        } else if (c.prev1 != null) {
            if (usePersonal && phrases != null) {
                if (c.prev2 != null) take(phrases.next(pkey(c.prev2) + " " + pkey(c.prev1)), pref, keys, seen, n);
                take(phrases.next(pkey(c.prev1)), pref, keys, seen, n);
            }
            if (base != null) {
                if (c.prev2 != null) take(asList(base.next(bkey(c.prev2) + " " + bkey(c.prev1))), bpref, keys, seen, n);
                take(asList(base.next(bkey(c.prev1))), bpref, keys, seen, n);
            }
        } else if (afterComma && c.commaPrev != null && commaBigrams()) {
            // Verguldan keyin (2.0 F3): verguldan oldingi so'z davomlari — shaxsiy (≥ 2 marta), keyin umumiy bigram; trigramsiz
            if (usePersonal && phrases != null) take(phrases.next(pkey(c.commaPrev)), pref, keys, seen, n);
            if (base != null) take(asList(base.next(bkey(c.commaPrev))), bpref, keys, seen, n);
        }
        // Kontekst yo'q (verguldan keyin) yoki u bo'yicha hech narsa topilmadi — gap boshi ro'yxati: panel bo'sh qolmasin
        if (c.prefix.isEmpty() && keys.size() < n && !NgramModel.START.equals(c.prev1)) {
            if (usePersonal && phrases != null) take(phrases.next(NgramModel.START), "", keys, seen, n);
            if (base != null) take(asList(base.next(NgramModel.START)), "", keys, seen, n);
        }
        if (!contextRank && !c.prefix.isEmpty()) {
            if (usePersonal && words != null) {
                final Suggester d = dict;
                for (String w : words.suggest(c.prefix, n, d == null ? null : new PersonalWords.Known() {
                    @Override public boolean contains(String key) { return d.contains(key); }
                })) take1(PersonalWords.key(w), pref, keys, seen, n);
            }
            if (dict != null) for (String w : dict.suggest(c.prefix, n + 6)) take1(PersonalWords.key(w), pref, keys, seen, n);
        }
        // Qo'shimchali shakl (1.6.0 F1): lug'atda davomi yetmagan so'z — faqat bo'sh qolgan o'rinlarga (lug'at birinchi)
        if (!contextRank && suffixComplete && sfx != null && !c.prefix.isEmpty() && keys.size() < n && dict != null)
            for (String k : sfx.complete(lang.canonical(c.prefix), n - keys.size(), md, seen))
                if (!rudeStem(k)) take1(k, "", keys, seen, n);

        String[] out = new String[keys.size()];
        for (int i = 0; i < out.length; i++) out[i] = i == 0 && fix != null ? fix : display(keys.get(i), c);
        return out;
    }

    /**
     * Tiklash varianti yozilgan shakldan kamida shuncha baravar ko'p ishlatilsin (oq/öq, son/şon — ikkalasi ham to'g'ri so'z).
     * Rejada 20 edi; RestoreEval (Leipzig, 3 × 2000 gap): 20 da top-3 91.2%, 5 da 95.4%, yolg'on 0.42% → 0.45% (TESTING.md).
     * Lug'at chastotalari kichik (yölga 27 / yolga 3) — 20 baravar ko'p haqiqiy tiklashni to'sardi.
     */
    static final int RESTORE_RATIO = 5;
    static final int RESTORE_MIN_KNOWN = 3;   // lug'atda f=0 bo'lgan yozilgan so'z uchun variantning eng kam chastotasi
    /** To'ldirishda yozilgan shakl lug'atda bo'lsa — skelet davomi undan shuncha baravar ko'p bo'lsin (qon ↛ qönğiroq). */
    static final int RESTORE_PREFIX_RATIO = 20;
    /** Variant oldingi so'zdan keyin umumiy bigramda uchrasa — chastotasi shuncha baravar og'irroq. */
    static final int RESTORE_BIGRAM = 5;
    /** Ko'pi bilan shuncha aniq (skeleti teng) variant. */
    static final int RESTORE_EXACT = 2;

    /**
     * Apostrofsiz yozuvni tiklash (1.5.0 F1): yozilgan so'z skeleti (o/ö, g/ğ, s/ş, c/ç, x/h farqisiz, ' siz; Ўзбекча —
     * у/ў, к/қ, г/ғ, х/ҳ, ъ siz) lug'atdagi so'z skeletiga teng bo'lsa — to'g'ri shakl. Faqat tuzatish yoqiq, til uz/uzc,
     * so'z kamida 2 harf. Yozilgan shakl foydalanuvchida ≥ 2 marta yozilgan yoki oldingi so'zdan keyin bigramda bo'lsa —
     * tiklanmaydi (ataylab yozilgan). Aniq variant: korpusda uchragan va yozilgan shakl lug'atda yo'q yoki undan
     * RESTORE_RATIO baravar ko'p. To'ldirish (ozbekis → Özbekiston): skelet davomi yozilgan so'z davomlaridan RESTORE_RATIO,
     * yozilgan so'zning o'zidan RESTORE_PREFIX_RATIO baravar ko'p. Gap o'rtasida bosh harfli so'z — faqat atoqli ot varianti;
     * qo'pol/yashirilgan so'zlar — yo'q. Kalitlar (norm ko'rinish) qaytadi.
     */
    List<String> restorations(Context c, int n) {
        List<String> out = new ArrayList<>();
        final SkeletonIndex s = skel;
        final Suggester d = dict;
        if (!correct || s == null || d == null || c.prefix.length() < 2 || n <= 0) return out;
        String key = PersonalWords.key(c.prefix);
        if (usePersonal && words != null && words.count(key) >= PersonalWords.MIN_COUNT) return out;
        // Bosh harfli so'z gap o'rtasida — atoqli ot (Mars, Boris, Roza): faqat lug'atda bosh harfli variant (Özbekiston);
        // butunlay katta harf (VAZ, DAK) — qisqartma, tiklanmaydi
        boolean proper = Character.isUpperCase(c.prefix.charAt(0)) && !c.sentenceStart();
        if (c.prefix.equals(c.prefix.toUpperCase(Locale.ROOT))) return out;
        long f0 = Math.max(d.freq(key), 0);
        // Yozilgan so'z lug'atda bor, lekin korpusda uchramagan (jon: f=0) — variant kamida RESTORE_MIN_KNOWN marta bo'lsin
        // (linguist: jon → jön yo'qoladi, top-1 −0.1 pp)
        long minVar = f0 == 0 && d.contains(key) ? RESTORE_MIN_KNOWN : 1;
        String[] next = base != null && c.prev1 != null ? base.next(bkey(c.prev1)) : new String[0];
        String bk = lang.canonical(c.prefix);
        // Yozilgan shakl bigramda bor — odatda ataylab yozilgan ("bir oz", "tong otadi"). Lekin korpusda xato yozuv ham uchraydi
        // (gap→yoq 5, gap→yöq 149): skelet varianti shu kontekstda RESTORE_RATIO marta ko'p bo'lsa — baribir tiklanadi
        boolean typedInBigram = false;
        for (String w : next) if (w.equals(bk)) { typedInBigram = true; break; }
        if (typedInBigram) {
            String ctx = bkey(c.prev1);
            int tc = Math.max(1, base.count(ctx, bk));
            boolean stronger = false;
            for (String v : s.exact(key, RESTORE_EXACT + 2)) if ((long) base.count(ctx, v) >= (long) RESTORE_RATIO * tc) { stronger = true; break; }
            if (!stronger) return out;
        }
        // Aniq variantlar: bigram og'irligi bilan saralanadi
        List<String> ex = s.exact(key, RESTORE_EXACT + 2);
        long[] score = new long[ex.size()];
        for (int i = 0; i < ex.size(); i++) {
            long fv = Math.max(d.freq(ex.get(i)), 0);
            for (String w : next) if (w.equals(ex.get(i))) { fv *= RESTORE_BIGRAM; break; }
            score[i] = fv >= minVar && (f0 == 0 || fv >= RESTORE_RATIO * f0) ? fv : 0;
        }
        for (int taken = 0; taken < RESTORE_EXACT && out.size() < n; taken++) {
            int best = -1;
            for (int i = 0; i < score.length; i++) if (score[i] > 0 && (best < 0 || score[i] > score[best])) best = i;
            if (best < 0) break;
            score[best] = 0;
            if (!rejected(ex.get(best)) && !(proper && lowerForm(ex.get(best)))) out.add(ex.get(best));
        }
        // To'ldirish: so'z hali yozilmoqda
        if (out.size() < n) {
            // Yozilgan so'zning o'zi lug'atda bo'lsa (qon, oh, hatto) — u ham "davom", chegarasi qat'iyroq: so'z tugagan bo'lishi mumkin.
            // Davomlar: fk ≥ RATIO·max(davom) ⇔ fk/RATIO dan ko'p ishlatiladigan davom yo'q (hasContinuation birinchisida to'xtaydi —
            // 2 harfli prefiksda maxContinuationFreq butun oraliqni aylanardi). Nomzodlar chastota bo'yicha: biri o'tmasa — keyingisi ham.
            for (String k : s.prefix(key, n)) {
                if (out.size() >= n) break;
                long fk = Math.max(d.freq(k), 0);
                if (fk < RESTORE_PREFIX_RATIO * f0 || out.contains(k) || rejected(k) || (proper && lowerForm(k))) continue;
                if (d.hasContinuation(key, (int) Math.min(Integer.MAX_VALUE, fk / RESTORE_RATIO + 1))) break;
                out.add(k);
            }
        }
        return out;
    }

    /**
     * Yaratilgan shaklning o'zagi qo'pol so'zmi: blocklist'da faqat aniq shakl ("e") bo'lsa ham o'zak + qo'shimcha o'tmasin.
     * Lug'atdagi har bir bosh qism (≥ 2 harf) tekshiriladi — xesh faqat lug'at so'zlari uchun hisoblanadi. Fe'l blocklist'da
     * faqat "-moq" shakli bilan bo'lishi mumkin; o'zak oxiridagi g/ğ — k/q almashinuvi (kerag-i ← kerak) ham tekshiriladi (tester).
     */
    private boolean rudeStem(String k) {
        if (!blockRude || block == null) return false;
        for (int i = 2; i < k.length(); i++) {
            String p = k.substring(0, i);
            if (rudeBase(p)) return true;
            char last = p.charAt(i - 1);
            if (last == 'g' && rudeBase(p.substring(0, i - 1) + "k")) return true;
            if (last == '\u011f' && rudeBase(p.substring(0, i - 1) + "q")) return true;
        }
        return false;
    }

    /** Lug'atdagi o'zak (yoki o'zak + moq) qo'pol so'zmi — o'zi yoki "-moq" shakli blocklist'da. */
    private boolean rudeBase(String p) {
        boolean known = dict.freq(p) >= 0, verb = dict.freq(p + "moq") >= 0;
        if (!known && !verb) return false;
        return block.isBlocked(p) || block.isBlocked(p + "moq");
    }

    /**
     * Yozilayotgan so'zni bo'lish mumkinmi (SpaceSplit): kamida MIN_LEN belgi, faqat harf/apostrof, lug'atda yo'q, lug'atda
     * davomi yo'q (imlo lug'atidagi ham), shaxsiy so'z emas (≥ MIN_COUNT), uz'da qo'shimchali shakl emas (tugagan yoki yozilayotgan),
     * BUTUNLAY KATTA emas, gap o'rtasida bosh harf bilan emas (Abdulaziz — ism bo'lishi mumkin).
     */
    private boolean splittable(Context c, String pref) {
        final Suggester d = dict;
        String w = c.prefix;
        if (d == null || pref.length() < SpaceSplit.MIN_LEN) return false;
        for (int i = 0; i < w.length(); i++) if (!wordChar(w.charAt(i))) return false;
        if (w.equals(w.toUpperCase(Locale.ROOT))) return false;
        if (Character.isUpperCase(w.charAt(0)) && !c.sentenceStart()) return false;
        // Davomi bor (imlo lug'atidagi f=0 so'z ham: teriqanotli → teriqanotlilar) — o'sha so'z yozilayotgan bo'lishi mumkin
        if (d.contains(pref) || d.hasContinuation(pref, 0)) return false;
        if (usePersonal && words != null && words.count(pref) >= PersonalWords.MIN_COUNT) return false;
        if (sfx == null) return true;
        // Qo'shimchali shakl — tugagan (universitetlarimizda) yoki hali yozilayotgan (kuraşnin → kuraşning; corrections kabi)
        return !Suffixes.wellFormed(pref, md) && !(pref.length() >= 6 && !sfx.complete(pref, 1, md, null).isEmpty());
    }

    /** Lug'atdagi ko'rinishi kichik harf bilan boshlanadi (atoqli ot emas). */
    private boolean lowerForm(String key) {
        String f = dict.form(key);
        return f == null || !Character.isUpperCase(f.charAt(0));
    }

    /** Shaxsiy so'zlar katta og'irlik bilan, keyin lug'at chastotasi. Qo'pol va yashirilgan so'zlar — yo'q. */
    private final Corrector.Scorer scorer = new Corrector.Scorer() {
        @Override public double score(String key) {
            int own = (usePersonal && words != null) ? words.count(key) : 0;
            int f = dict == null ? -1 : dict.freq(key);
            if (f < 0 && own < PersonalWords.MIN_COUNT) return -1;   // bir marta yozilgan (balki xato) so'z — yo'q
            if (rejected(key)) return -1;
            double s = f >= 0 ? Math.log(1 + f) : 0;
            if (own > 0) s += 100 + Math.log(1 + own);
            return s;
        }
    };

    /**
     * suffixGuard: to'g'ri tuzilgan so'zga ham nomzod shu chastotadan ko'p bo'lsa tuzatish qoladi (lug'atda ~625 so'z, f ≥ 100).
     * SuffixEval (TESTING.md): korpusdagi to'g'ri shakllarga tuzatish 35% → ~1%, sintetik opechatka top-3 98.2% saqlanadi;
     * bu qoidasiz top-3 94.5% (−3.7 pp — mezon ≤ −1 pp bajarilmasdi).
     */
    static final int SUFFIX_KEEP_FREQ = 100;

    /**
     * Tuzatish faqat so'z kamida 3 harf bo'lsa va na lug'atda, na shaxsiy so'zlarda bo'lsa, na shu so'z bilan
     * boshlanadigan davom bo'lsa (ya'ni foydalanuvchi uzunroq so'zni yozayotgan bo'lishi mumkin emas).
     * Davom deb faqat korpusda uchragan (chastotasi > 0) so'z hisoblanadi: lug'atning ~78 ming so'zi faqat imlo
     * lug'atidan olingan (chastota 0) — "kitbo" -> "kitboş" kabi kam uchraydigan davom tuzatishni to'smasin.
     * Bunday davom baribir yon joyda taklif qilinadi.
     */
    List<String> corrections(String prefix, int n) { return corrections(prefix, n, false, null); }

    /**
     * proper — gap o'rtasida bosh harf bilan yozilgan so'z (atoqli ot bo'lishi mumkin): MorphFix ishlamaydi (lug'at tuzatishi qoladi).
     * morph — MorphFix nomzodlari shu ro'yxatga (predict ularni bo'linish takliflaridan keyin qo'yadi); null — natija oxiriga.
     */
    List<String> corrections(String prefix, int n, boolean proper, List<String> morph) {
        List<String> none = new ArrayList<>();
        final Suggester d = dict;
        if (!correct || d == null || prefix.isEmpty()) return none;
        String key = PersonalWords.key(prefix);
        if (!corrector.canCorrect(key) || d.contains(key)) return none;
        // Korpusda uchragan davomi bor: o'zbekchada — tuzatilmaydi (D-015); ru/en — faqat juda ko'p ishlatiladigan tuzatish
        int cont = lang.contRatio == 0 ? (d.hasContinuation(key, 1) ? 1 : 0) : d.maxContinuationFreq(key);
        if (cont > 0 && lang.contRatio == 0) return none;
        if (usePersonal && words != null) {
            if (words.count(key) >= PersonalWords.MIN_COUNT) return none;
            if (!words.suggest(prefix, 1, new PersonalWords.Known() {
                @Override public boolean contains(String k) { return d.contains(k); }
            }).isEmpty()) return none;
        }
        // Lug'atda yo'q, lekin o'zak + qo'shimchalar (jamiyati, sudi) — xato emas: faqat h/x, ş/s… skelet farqi qoladi
        // (xayotga → hayotga, SpellLogic qoidasi); nomzodlar kengroq olinadi — skelet nomzodi top-n dan tashqarida bo'lmasin
        // Yozish davomida (oilamizd, xalqimizg): qo'shimcha bilan TUGALLANADIGAN so'z ham himoyalanadi — aks holda o'rtadagi
        // taklif so'zni qisqartirardi (oilamizd → oilamiz). linguist: 19.9% → 6.8%, opechatka −0.3…−0.7 pp
        boolean guard = suffixGuard && sfx != null && (Suffixes.wellFormed(key, md)
                || (key.length() >= 6 && !sfx.complete(key, 1, md, null).isEmpty()));
        List<String> out = corrector.candidates(key, guard ? Math.max(n, 12) : n, scorer);
        if (guard) {
            // Juda ko'p ishlatiladigan so'zning opechatkasi (bizing → bizning, qolan → qolgan) tuzilishi to'g'ri ko'rinsa ham qoladi
            List<String> sk = new ArrayList<>();
            for (String c : out)
                if (sk.size() < n && (UzMorph.skeletonPair(key, c) || d.freq(c) >= SUFFIX_KEEP_FREQ)) sk.add(c);
            out = sk;
        }
        // Morfologik tuzatish (1.9.0 F1): bo'sh qolgan tuzatish o'rinlariga lug'atda yo'q, lekin to'g'ri tuzilgan shakl
        // (kitobimdq → kitobimda). guard — yozilgan so'z o'zi to'g'ri shakl yoki tugallanadigan (D-044, D-015): yo'q;
        // BUTUNLAY KATTA (qisqartma) va gap o'rtasida bosh harfli (ism: Duşanbeda ↛ Duşanbada; MorphFixEval: yolg'on 0.48 → 0.40%)
        // — yo'q, agar o'zagi lug'atda atoqli ot bo'lmasa (Özbekistonninv → Özbekistonning qoladi: R-list +1.3 pp, yolg'on o'zgarmadi). Lug'atda davomi bor (imlo lug'atidagi f = 0 ham: hammaq → hammaqsad) — so'z hali yozilayotgan bo'lishi mumkin
        // (D-015; oddiy tuzatish bunda ishlaydi, taxminiy shakl esa davomni siqib chiqarardi). uz da cont > 0 — yuqorida return
        if (morphFix && lang == Lang.UZ && sfx != null && !guard && out.size() < n && !(proper && !capStem(key))
                && !prefix.equals(prefix.toUpperCase(Locale.ROOT)) && !d.hasContinuation(key, 0)) {
            int room = Math.min(n - out.size(), MorphFix.MAX_OUT);
            List<String> to = morph != null ? morph : out;
            for (String c : MorphFix.candidates(key, corrector, md, sfx, MorphFix.MAX_OUT + 2)) {
                if (room == 0) break;
                if (out.contains(c) || rejected(c) || rudeStem(c)) continue;     // qo'pol/yashirilgan so'z yoki o'zak
                to.add(c);
                room--;
            }
        }
        if (cont > 0) {
            List<String> strong = new ArrayList<>();
            for (String c : out) if ((long) d.freq(c) >= (long) lang.contRatio * cont) strong.add(c);
            return strong;
        }
        return out;
    }

    private static List<String> asList(String[] a) {
        List<String> l = new ArrayList<>(a.length);
        for (String s : a) l.add(s);
        return l;
    }

    private void take(List<String> cands, String pref, List<String> keys, Set<String> seen, int n) {
        for (String k : cands) { if (keys.size() >= n) return; take1(k, pref, keys, seen, n); }
    }

    private void take1(String k, String pref, List<String> keys, Set<String> seen, int n) {
        if (keys.size() >= n || k == null || k.isEmpty() || NgramModel.START.equals(k)) return;
        if (!pref.isEmpty() && (!k.startsWith(pref) || k.length() <= pref.length())) return;
        if (seen.contains(k) || rejected(k)) return;
        seen.add(k);
        keys.add(k);
    }

    /** Ko'rinish: atoqli otlar bosh harf bilan; yozilgan harflar katta-kichikligi; gap boshida — bosh harf. */
    private String display(String key, Context c) {
        // Bo'linish taklifi (SpaceSplit): har bo'lak o'z ko'rinishida; birinchisi yozilganga mos, ikkinchisi lug'atdagidek
        int sp = key.indexOf(' ');
        if (sp > 0) {
            String l = form(key.substring(0, sp)), r = form(key.substring(sp + 1));
            return (c.prefix.isEmpty() ? l : Suggester.matchCase(l, c.prefix)) + " " + r;
        }
        String form = form(key);
        if (!c.prefix.isEmpty()) return Suggester.matchCase(form, c.prefix);
        return form;   // gap boshidagi bosh harf — klaviatura Shift holatiga qarab (predict(c, n, capitalize))
    }

    /** Kalitning ko'rinishi: shaxsiy (yozilgandek), lug'atdagi yoki kalitning o'zi; tutuq yoqiq bo'lsa ' → ʼ. */
    private String form(String key) {
        String form = null;
        if (words != null) form = words.form(key);
        if (form == null && dict != null) form = dict.form(key);
        if (form == null) form = key;
        if (tutuq && lang.oldLatin) form = form.replace('\'', 'ʼ');
        return form;
    }
}
