package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tekşiriş (2.0 F1, D-057/D-058): butun matnni (yoki belgilangan bo'lakni) oflayn imlo va tinish bo'yicha tekshirish. Yangi til
 * ma'lumoti yo'q — 1.3–1.9 dagi qatlamlar bitta tekshiruvga yig'iladi:
 *   MIXED   — aralash yozuvli so'z (Тoшкент, lotin "o") — Transliterator.fixMixed;
 *   RESTORE — apostrofsiz/belgisiz so'z gap konteksti bilan (togri → töğri, кандай → қандай) — TextRestorer (Viterbi);
 *   TYPO    — lug'at so'zining opechatkasi (iltmos → iltimos) — SpellLogic.checkAll (konservativ, Corrector + ErrorModel);
 *   MORPH   — lug'atda yo'q o'zak + qo'shimcha shaklidagi opechatka (kitobimdq → kitobimda) — MorphFix;
 *   SPLIT   — tushib qolgan bo'sh joy (salomqalaysan → salom qalaysan) — SpaceSplit;
 *   JOIN    — ajralib qolgan qo'shimcha (kitob ni → kitobni, Toşkent da → Toşkentda) — UzMorph.DETACHED + Suffixes (yangi qoida);
 *   PUNCT   — vergul bog'lovchidan oldin, tartib son defisi, savol belgisi — PunctHints (yozish paytidagi o'sha qoidalar).
 * Natija — faqat TAKLIF (D-013): ProofSession ularni birma-bir ko'rsatadi, tuzatish faqat foydalanuvchi bosganda qo'llanadi.
 * Aniqlik birinchi (Wilcox-O'Hearn 2008: asosiy muammo — yolg'on belgi): har tur KIND_ON bilan alohida o'chiriladi (ProofEval).
 *
 * MAXFIYLIK: sof funksiya — matn faqat shu chaqiruv davomida o'qiladi, hech narsa saqlanmaydi va o'rganilmaydi; Source faqat
 * o'qiladi. Natijada faqat topilgan bo'laklar (found), o'rni va takliflar qoladi. Android'siz — test qilinadi.
 */
final class Proofreader {
    private Proofreader() {}

    static final int MAX_CHARS = TextRestorer.MAX_CHARS;    // uzunroq — kursor atrofidagi oyna (window, IME)
    static final int MAX_ISSUES = 200, MAX_FIXES = 3, WINDOW = Predictor.WINDOW;   // WINDOW — PunctHints oynasi
    static final int TYPO = 1, MORPH = 2, RESTORE = 3, SPLIT = 4, JOIN = 5, PUNCT = 6, MIXED = 7;
    /** Tur yoqiqmi — ProofEval natijasi bo'yicha (D-050 tamoyili). MORPH (indeks 2) — o'chiq: aniqlik 52% < 70% mezon, linguist B/C bahosigacha (D-059). */
    static final boolean[] KIND_ON = {false, true, false, true, true, true, true, true};
    /** Ustma-ust tushganda ustunlik (katta — ustun): MIXED > RESTORE > TYPO > MORPH > PUNCT > JOIN > SPLIT. Indeks — tur. */
    private static final int[] RANK = {0, 5, 4, 6, 1, 2, 3, 7};
    /** Bekor qilish shuncha tokenda bir tekshiriladi. */
    static final int CANCEL_EVERY = 50;
    /** MORPH va SPLIT faqat shuncha harfdan (MorphFix.MIN_LEN, SpaceSplit.MIN_LEN bilan bir xil). */
    static final int MIN_LONG = 5;
    /** JOIN: birinchi so'z kamida shuncha harf (u ga, bu da — olmosh, alohida qoida). */
    static final int JOIN_MIN = 3;

    static final class Issue {
        final int start, end, kind;          // matndagi [start, end)
        final String found;                  // matndagi aynan shu bo'lak (qo'llashdan oldin tekshirish uchun)
        final String[] fixes;                // eng yaxshisi birinchi, ≤ MAX_FIXES, hech biri found ga teng emas

        Issue(int start, int end, int kind, String found, String[] fixes) {
            // nusxa: Android 5 da substring asl matn massivini ulashadi — sessiya to'liq matnni ushlab qolmasin (D-058, privacy-guard)
            this.start = start; this.end = end; this.kind = kind; this.found = new String(found);
            this.fixes = new String[fixes.length];
            for (int i = 0; i < fixes.length; i++) this.fixes[i] = new String(fixes[i]);
        }

        @Override public String toString() {
            return start + ".." + end + " " + kind + " «" + found + "» → " + java.util.Arrays.toString(fixes);
        }
    }

    /** Til ma'lumoti — faqat o'qiladi (AlifboIME adapteri; testda — xarita). Hech narsa o'rganilmaydi va saqlanmaydi. */
    interface Source {
        Lang lang();
        /** SpellLogic.checkAll (D-035 yo'nalishi: uz faol — en yengil paket faqat "taniydi"). token — matndagi ko'rinish. */
        SpellLogic.Result spell(String token, boolean sentenceStart, boolean hyphen);
        /** MorphFix.candidates — ko'rinish shaklida (lug'at shakli, tutuq); uz/to'liq paket bo'lmasa — bo'sh. */
        List<String> morph(String key, int n);
        /** SpaceSplit.splits — ko'rinish shaklida ("salom qalaysan"). */
        List<String> split(String key, int n);
        /** TextRestorer.restore; null — tiklash yo'q (paket/indeks yo'q yoki yozuv boshqa). */
        TextRestorer.Result restore(String text);
        /** PunctHints.find(before, lang, dict, 0). */
        PunctHints.Hint punct(CharSequence before);
        /** Lug'atda f > 0 yoki shaxsiy ≥ 2 marta yozilgan / yashirilgan. key — Lang.canonical(PersonalWords.key). */
        boolean known(String key);
        /** Suffixes.wellFormed (uz; boshqa tilda — false). */
        boolean wellFormed(String key);
        /** Qo'pol so'z (Blocklist; filtr o'chiq bo'lsa ham true qaytarishi mumkin — taklif qilinmaydi). */
        boolean rude(String key);
    }

    interface Cancel { boolean cancelled(); }

    /** Bir token natijasi (kesh uchun). */
    private static final class Hit {
        final int kind;
        final String[] fixes;
        Hit(int kind, String[] fixes) { this.kind = kind; this.fixes = fixes; }
    }

    private static final Hit NO_HIT = new Hit(0, new String[0]);

    /**
     * Butun matn: tartiblangan, ustma-ust tushmaydigan masalalar (≤ MAX_ISSUES). cancel — har CANCEL_EVERY tokenda; bekor — bo'sh
     * ro'yxat. MAX_CHARS dan uzun matn ham xatosiz tekshiriladi (RESTORE — o'tkaziladi), IME o'zi oyna beradi (window).
     */
    static List<Issue> check(String text, Source src, Cancel cancel) {
        List<Issue> none = new ArrayList<>();
        if (text == null || text.isEmpty() || src == null || src.lang() == null) return none;
        Lang lang = src.lang();
        boolean uz = lang == Lang.UZ, uzc = lang == Lang.UZ_CYRL;
        List<Issue> all = new ArrayList<>();

        // 1. RESTORE — butun matn bitta Viterbi bilan (o'ng kontekst ham); eski alifboli matnda yo'q ("Aa" o'zi o'giradi)
        if ((uz || uzc) && KIND_ON[RESTORE] && restorable(text, lang)) {
            TextRestorer.Result r = src.restore(text);
            if (r != null) {
                for (int k = 0; k < r.spans(); k++) {
                    int s = r.inStart(k), e = r.inEnd(k);
                    String found = text.substring(s, e), fix = r.outText(k);
                    if (!fix.equals(found) && !src.rude(PersonalWords.key(fix))) all.add(new Issue(s, e, RESTORE, found, new String[]{fix}));
                }
            }
        }
        if (cancelled(cancel)) return none;

        // 2. Har token: MIXED → TYPO → MORPH → SPLIT (birinchi topilgani); bir xil token — kesh (faqat shu chaqiruvda)
        int[][] toks = SpellLogic.tokens(text);
        Map<String, Hit> cache = new HashMap<>();
        for (int i = 0; i < toks.length; i++) {
            if (i % CANCEL_EVERY == 0 && cancelled(cancel)) return none;
            int s = toks[i][0], len = toks[i][1];
            String tok = text.substring(s, s + len);
            boolean ss = SpellLogic.sentenceStart(text, s), hy = SpellLogic.hyphenated(text, s, len);
            String ck = (ss ? "1" : "0") + (hy ? "1" : "0") + tok;
            Hit h = cache.get(ck);
            if (h == null) { h = word(tok, ss, hy, src, lang); cache.put(ck, h); }
            if (h != NO_HIT) all.add(new Issue(s, s + len, h.kind, tok, h.fixes));
        }
        if (cancelled(cancel)) return none;

        // 3. JOIN (uz): "kitob ni" → "kitobni"
        if (uz && KIND_ON[JOIN]) for (int i = 0; i + 1 < toks.length; i++) {
            Issue j = join(text, toks[i], toks[i + 1], src, lang);
            if (j != null) all.add(j);
        }
        // 4. PUNCT: har so'z oxirida (va keyingi "." dan keyin) — yozish paytidagi o'sha PunctHints qoidasi
        if (KIND_ON[PUNCT]) for (int i = 0; i < toks.length; i++) {
            if (i % CANCEL_EVERY == 0 && cancelled(cancel)) return none;
            int e = toks[i][0] + toks[i][1];
            Issue p = punct(text, e, src);
            if (p == null && e < text.length() && text.charAt(e) == '.') p = punct(text, e + 1, src);
            if (p != null) all.add(p);
        }
        return merge(all, text.length());
    }

    private static boolean cancelled(Cancel c) { return c != null && c.cancelled(); }

    /** RESTORE mumkinmi: uz — lotin matn va eski alifbo yozuvi (sh, o', g') lotin so'zlarning ≥ 5% ida emas; uzc — kirill matn. */
    static boolean restorable(String text, Lang lang) {
        if (lang == Lang.UZ_CYRL) return TextRestorer.mostlyScript(text, false);
        if (lang != Lang.UZ || !TextRestorer.mostlyScript(text, true)) return false;
        int latin = 0, old = 0;
        for (int[] t : SpellLogic.tokens(text)) {
            String w = text.substring(t[0], t[0] + t[1]);
            if (script(w) != 1) continue;
            latin++;
            if (!Transliterator.convert(w, Transliterator.TO_NEW, false).equals(w)) old++;
        }
        return old * 20 < Math.max(1, latin);
    }

    /** So'z yozuvi: 1 — lotin, 2 — kirill, 0 — harfsiz yoki aralash. */
    static int script(String w) {
        boolean lat = false, cyr = false;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (!Character.isLetter(c) || Engine.isApostrophe(c)) continue;
            if (c >= 0x400 && c <= 0x4FF) cyr = true; else if (c < 0x250) lat = true;
        }
        return lat == cyr ? 0 : lat ? 1 : 2;
    }

    private static boolean latinLang(Lang l) { return l == Lang.UZ || l == Lang.EN; }

    private static int letters(String w) {
        int n = 0;
        for (int i = 0; i < w.length(); i++) if (Character.isLetter(w.charAt(i)) && !Engine.isApostrophe(w.charAt(i))) n++;
        return n;
    }

    /** Bitta token: birinchi topilgan tur yoki NO_HIT. */
    private static Hit word(String tok, boolean ss, boolean hy, Source src, Lang lang) {
        if (KIND_ON[MIXED]) {
            String m = Transliterator.fixMixed(tok);
            if (m != null && !m.equals(tok) && !rudeAny(m, src)) return new Hit(MIXED, new String[]{m});
        }
        int sc = script(tok);
        if (sc == 0 || (sc == 1) != latinLang(lang)) return NO_HIT;       // boshqa yozuvdagi so'z — bu tilda tekshirilmaydi
        if (SpellLogic.skip(tok, lang)) return NO_HIT;                     // raqam, KATTA, iPhone, < 2 harf
        boolean uz = lang == Lang.UZ, uzc = lang == Lang.UZ_CYRL;
        if (uzc) return NO_HIT;                                            // uzc: TYPO/MORPH/SPLIT o'lchanmagan (D-032)
        SpellLogic.Result r = src.spell(tok, ss, hy);
        if (r == null) r = SpellLogic.UNSURE;
        if (r.typo && KIND_ON[TYPO]) {
            String[] f = clean(tok, r.suggestions, src);
            if (f.length > 0) return new Hit(TYPO, f);
        }
        if (r.known || r.typo) return NO_HIT;
        // Gap o'rtasidagi bosh harfli so'z — atoqli ot bo'lishi mumkin (Dilnoza, Duşanbeda): MORPH va SPLIT yo'q
        if (!ss && Character.isUpperCase(tok.charAt(0))) return NO_HIT;
        if (hy || letters(tok) < MIN_LONG) return NO_HIT;
        String key = lang.canonical(PersonalWords.key(tok));
        if (src.known(key) || (uz && src.wellFormed(key))) return NO_HIT;
        if (uz && KIND_ON[MORPH]) {
            String[] f = clean(tok, src.morph(key, MAX_FIXES), src);
            if (f.length > 0) return new Hit(MORPH, f);
        }
        if (KIND_ON[SPLIT]) {
            String[] f = clean(tok, src.split(key, SpaceSplit.MAX_OUT), src);
            if (f.length > 0) return new Hit(SPLIT, f);
        }
        return NO_HIT;
    }

    /** Takliflar: yozilgan katta-kichiklik, found ga teng emas, takrorsiz, qo'pol so'z (har bo'lagi) yo'q, ≤ MAX_FIXES. */
    private static String[] clean(String tok, Iterable<String> cands, Source src) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (cands == null) return new String[0];
        for (String c : cands) {
            if (out.size() >= MAX_FIXES) break;
            if (c == null || c.isEmpty()) continue;
            String f = Suggester.matchCase(c, tok);
            if (f.equals(tok) || rudeAny(f, src)) continue;
            out.add(f);
        }
        return out.toArray(new String[0]);
    }

    private static String[] clean(String tok, String[] cands, Source src) {
        return clean(tok, cands == null ? null : java.util.Arrays.asList(cands), src);
    }

    private static boolean rudeAny(String f, Source src) {
        for (String p : f.split(" ")) if (!p.isEmpty() && src.rude(PersonalWords.key(p))) return true;
        return false;
    }

    /**
     * JOIN: qo'shni t1 t2 (orasida aynan bitta bo'sh joy), t2 — yolg'iz qo'shimcha (UzMorph.DETACHED), t1 — faqat harf (raqam emas:
     * "400 dan" tegilmaydi), ≥ JOIN_MIN harf, ma'lum so'z; t1 + t2 ma'lum yoki to'g'ri shakl. Defisli bo'lak — yo'q.
     */
    private static Issue join(String text, int[] a, int[] b, Source src, Lang lang) {
        int s1 = a[0], e1 = a[0] + a[1], s2 = b[0], e2 = b[0] + b[1];
        if (s2 != e1 + 1 || (text.charAt(e1) != ' ' && text.charAt(e1) != ' ')) return null;
        String t1 = text.substring(s1, e1), t2 = text.substring(s2, e2);
        String k2 = lang.canonical(PersonalWords.key(t2));
        if (!UzMorph.DETACHED.contains(k2)) return null;
        for (int i = 0; i < t1.length(); i++) {
            char c = t1.charAt(i);
            if (!Character.isLetter(c) && !Engine.isApostrophe(c)) return null;
        }
        if (letters(t1) < JOIN_MIN || script(t1) != 1 || script(t2) != 1) return null;
        if (SpellLogic.hyphenated(text, s1, a[1]) || SpellLogic.hyphenated(text, s2, b[1])) return null;
        // KATTA qisqartma (OAV lar, BMT ning) — odatda shunday yoziladi, tegilmaydi
        if (t1.length() > 1 && t1.equals(t1.toUpperCase(Locale.ROOT))) return null;
        String k1 = lang.canonical(PersonalWords.key(t1));
        if (UzMorph.DETACHED.contains(k1) || !src.known(k1)) return null;
        String k = k1 + k2;
        if (!src.known(k) && !src.wellFormed(k)) return null;
        String fix = t1 + t2;
        if (rudeAny(fix, src)) return null;
        return new Issue(s1, e2, JOIN, text.substring(s1, e2), new String[]{fix});
    }

    /** PUNCT: text[..p) oxiri bo'yicha PunctHints maslahati; matndagi bo'lak va tuzatish. null — yo'q. */
    private static Issue punct(String text, int p, Source src) {
        if (p <= 0 || p > text.length()) return null;
        PunctHints.Hint h = src.punct(text.substring(Math.max(0, p - WINDOW), p));
        if (h == null || h.typed.isEmpty() || p < h.typed.length() || !text.startsWith(h.typed, p - h.typed.length())) return null;
        // keyingi belgi harf/raqam/apostrof emas (IME dagi afterOk); savolda — ko'p nuqta ("bormi...") emas
        if (p < text.length()) {
            char c = text.charAt(p);
            if (Character.isLetterOrDigit(c) || Engine.isApostrophe(c)) return null;
            if (h.kind == PunctHints.QUESTION && c == '.') return null;
        }
        int ts = p - h.typed.length();
        switch (h.kind) {
            case PunctHints.COMMA: {
                // faqat aniq yozilgan bog'lovchi (to'ldirish emas: "lek" → ", lekin" — tayyor matnda bu xato emas)
                if (!h.shown.equals(", " + h.typed.substring(1))) return null;
                return new Issue(ts, p, PUNCT, h.typed, new String[]{trimEnd(h.insert)});
            }
            case PunctHints.HYPHEN: {
                int ds = ts;
                while (ds > 0 && Character.isDigit(text.charAt(ds - 1))) ds--;
                if (ds == ts) return null;
                return new Issue(ds, p, PUNCT, text.substring(ds, p), new String[]{h.shown});
            }
            case PunctHints.QUESTION: {
                // so'z bilan birga ("bormi." → "bormi?") — foydalanuvchi qayerdaligini ko'radi
                String w = Suggester.currentWord(text.substring(0, ts));
                int ws = ts - w.length();
                if (w.isEmpty()) return null;
                return new Issue(ws, p, PUNCT, text.substring(ws, p), new String[]{text.substring(ws, ts) + trimEnd(h.insert)});
            }
        }
        return null;
    }

    private static String trimEnd(String s) {
        int e = s.length();
        while (e > 0 && s.charAt(e - 1) == ' ') e--;
        return s.substring(0, e);
    }

    /** O'chiq turlar tashlanadi; ustma-ust tushsa — RANK; start bo'yicha tartib; ≤ MAX_ISSUES. */
    private static List<Issue> merge(List<Issue> all, int n) {
        List<Issue> on = new ArrayList<>();
        for (Issue i : all) if (KIND_ON[i.kind] && i.fixes.length > 0 && i.start < i.end) on.add(i);
        Collections.sort(on, new Comparator<Issue>() {
            @Override public int compare(Issue a, Issue b) {
                if (RANK[a.kind] != RANK[b.kind]) return RANK[b.kind] - RANK[a.kind];
                return a.start - b.start;
            }
        });
        boolean[] used = new boolean[n];
        List<Issue> out = new ArrayList<>();
        for (Issue i : on) {
            boolean free = true;
            for (int k = i.start; k < i.end && free; k++) if (used[k]) free = false;
            if (!free) continue;
            for (int k = i.start; k < i.end; k++) used[k] = true;
            out.add(i);
        }
        Collections.sort(out, new Comparator<Issue>() {
            @Override public int compare(Issue a, Issue b) { return a.start - b.start; }
        });
        while (out.size() > MAX_ISSUES) out.remove(out.size() - 1);
        return out;
    }

    /**
     * Til paketi bo'yicha Source — AlifboIME va ProofEval uchun bitta adapter (Predictor/AlifboIME dagi o'sha qoidalar). Faqat o'qiladi.
     * Qo'pol so'z (blocklist; lug'atda yo'q yasalgan shaklda — o'zagi ham, Predictor.rudeStem kabi) taklif qilinmaydi, filtr
     * sozlamasidan qat'i nazar.
     */
    static final class PackSource implements Source {
        /**
         * MORPH tayyor matnda: tahrir so'zning oxirgi shuncha harfida (kitobimd[q], olmaysiz[z]larmi emas — bunda oxirgi 2 dan
         * oldin). ProofEval (3 × 1000 gap): cheklovsiz — toza matnda yolg'on 0.42%, aniqlik 41%; 2 — yolg'on 0.06%, aniqlik 52%,
         * topish +1.1 pp (o'zak ichidagi tahrirlar — lug'atda yo'q to'g'ri so'zlar: xonadondan → xonadandan, forumda → borumda).
         */
        static int MORPH_LAST = 2;

        private static int firstDiff(String a, String b) {
            int i = 0, n = Math.min(a.length(), b.length());
            while (i < n && a.charAt(i) == b.charAt(i)) i++;
            return i;
        }

        private final LanguagePack lp;
        private final PersonalWords pw;
        private final boolean tutuq;
        private final LanguagePack[] packs;
        private final SpellLogic.Known[] known;
        private final boolean[] flags;
        private final TextRestorer.Model rm;
        private final MorphFix.Lex lex;
        private final SpaceSplit.Model sm;
        private final PunctHints.Dict pd;

        /**
         * @param recog uz faol bo'lsa en yengil paket (en faol — uz) — faqat "taniydi" (D-035); null — yo'q
         * @param pw shaxsiy so'zlar faqat o'qish uchun; null — ishlatilmaydi ("eslab qolish" o'chiq, inkognito, Keystore — D-032)
         * @param tutuq ko'rinishda ' → ʼ (o'zbek lotin, D-030)
         */
        PackSource(final LanguagePack lp, LanguagePack recog, final PersonalWords pw, boolean tutuq) {
            this.lp = lp; this.pw = pw; this.tutuq = tutuq;
            final Suggester d = lp.dict;
            packs = recog != null && recog.usable() ? new LanguagePack[]{lp, recog} : new LanguagePack[]{lp};
            known = new SpellLogic.Known[packs.length];
            flags = new boolean[packs.length];
            flags[0] = true;
            if (pw != null) known[0] = new SpellLogic.Known() {
                @Override public boolean contains(String key) { return pw.count(key) >= PersonalWords.MIN_COUNT; }
            };
            rm = lp.ngrams == null || lp.skel == null ? null : TextRestorer.model(d, lp.ngrams, lp.lang, lp.block, pw);
            lex = new MorphFix.Lex() {
                @Override public int freq(String key) { return d.freq(key); }
                @Override public Suggester frequent() { return lp.stems; }
            };
            final NgramModel g = lp.ngrams;
            final Lang lang = lp.lang;
            sm = new SpaceSplit.Model() {
                @Override public int freq(String key) {
                    int f = d.freq(key);
                    return f <= 0 ? f : (int) Math.max(1, Math.round(f * 1e6 / Math.max(1, d.totalFreq())));
                }
                @Override public int count(String a, String b) { return g == null ? 0 : g.count(lang.canonical(a), lang.canonical(b)); }
                @Override public boolean wellFormed(String key) { return PackSource.this.wellFormed(key); }
                @Override public boolean continues(String prefix) { return d.hasContinuation(prefix, 0); }
            };
            // IME dagi kabi: "so'z" — faqat chastotali (imlo lug'atidagi f=0 bosh qismlar hisobga olinmaydi)
            pd = new PunctHints.Dict() {
                @Override public boolean contains(String k) { return d.freq(k) > 0; }
            };
        }

        @Override public Lang lang() { return lp.lang; }

        @Override public SpellLogic.Result spell(String token, boolean sentenceStart, boolean hyphen) {
            SpellLogic.Result r = SpellLogic.checkAll(token, packs, known, flags, hyphen, sentenceStart);
            if (!r.typo || !tutuq || !lp.lang.oldLatin) return r;
            String[] s = new String[r.suggestions.length];         // ko'rinish — yozish paytidagi kabi tutuq ʼ (D-030)
            for (int i = 0; i < s.length; i++) s[i] = r.suggestions[i].replace('\'', Transliterator.TUTUQ);
            return new SpellLogic.Result(true, false, s);
        }

        @Override public List<String> morph(String key, int n) {
            List<String> out = new ArrayList<>();
            if (lp.lang != Lang.UZ || lp.suffixes == null) return out;
            for (String c : MorphFix.candidates(key, lp.corrector, lex, lp.suffixes, n + 2)) {
                if (out.size() >= n) break;
                if (rude(c) || (pw != null && pw.isHidden(c))) continue;
                if (firstDiff(key, c) < key.length() - MORPH_LAST) continue;         // tahrir faqat so'z oxirida (qo'shimcha dumida)
                out.add(form(c));
            }
            return out;
        }

        @Override public List<String> split(String key, int n) {
            List<String> out = new ArrayList<>();
            if (lp.dict.hasContinuation(key, 0)) return out;      // so'z boshi (kesilgan) — bo'linmaydi (Predictor.splittable)
            for (String k : SpaceSplit.splits(key, lp.lang, sm, n)) {
                int sp = k.indexOf(' ');
                if (sp > 0) out.add(form(k.substring(0, sp)) + " " + form(k.substring(sp + 1)));
            }
            return out;
        }

        @Override public TextRestorer.Result restore(String text) {
            if (rm == null) return null;
            return TextRestorer.restore(text, lp.lang, lp.skel, rm, tutuq);
        }

        @Override public PunctHints.Hint punct(CharSequence before) { return PunctHints.find(before, lp.lang, pd, 0); }

        @Override public boolean known(String key) {
            return lp.dict.freq(key) > 0 || (pw != null && (pw.count(key) >= PersonalWords.MIN_COUNT || pw.isHidden(key)));
        }

        @Override public boolean wellFormed(String key) {
            return lp.lang == Lang.UZ && lp.suffixes != null && Suffixes.wellFormed(key, lex);
        }

        @Override public boolean rude(String key) {
            Blocklist b = lp.block;
            if (b == null) return false;
            if (b.isBlocked(key)) return true;
            if (lp.lang != Lang.UZ || lp.dict.freq(key) >= 0) return false;
            // yasalgan shakl (MorphFix, JOIN) — o'zagi qo'pol bo'lmasin: o'zi yoki "-moq" shakli, g/ğ → k/q (Predictor.rudeStem)
            for (int i = 2; i < key.length(); i++) {
                String p = key.substring(0, i);
                if (rudeBase(p, b)) return true;
                char last = p.charAt(i - 1);
                if (last == 'g' && rudeBase(p.substring(0, i - 1) + "k", b)) return true;
                if (last == 'ğ' && rudeBase(p.substring(0, i - 1) + "q", b)) return true;
            }
            return false;
        }

        private boolean rudeBase(String p, Blocklist b) {
            if (lp.dict.freq(p) < 0 && lp.dict.freq(p + "moq") < 0) return false;
            return b.isBlocked(p) || b.isBlocked(p + "moq");
        }

        /** Ko'rinish: lug'atdagi shakl (atoqli ot — bosh harf), tutuq yoqiq bo'lsa ' → ʼ. */
        private String form(String key) {
            String f = lp.dict.form(key);
            if (f == null) f = key;
            if (tutuq && lp.lang.oldLatin) f = f.replace('\'', Transliterator.TUTUQ);
            return f;
        }
    }

    /**
     * Uzun matn (> MAX_CHARS): kursor atrofidagi oyna [from, to) — ≤ MAX_CHARS belgi, chetlari bo'sh joyga suriladi (so'z
     * kesilmasin). IME: base += from.
     */
    static int[] window(String text, int cursor) {
        int n = text.length();
        if (n <= MAX_CHARS) return new int[]{0, n};
        int c = Math.max(0, Math.min(n, cursor));
        int from = Math.max(0, Math.min(c - MAX_CHARS / 2, n - MAX_CHARS)), to = from + MAX_CHARS;
        int f = from, t = to;
        while (f > 0 && f < to && !Character.isWhitespace(text.charAt(f - 1))) f++;
        while (t < n && t > f && !Character.isWhitespace(text.charAt(t))) t--;
        if (t <= f) return new int[]{from, to};
        return new int[]{f, t};
    }
}
