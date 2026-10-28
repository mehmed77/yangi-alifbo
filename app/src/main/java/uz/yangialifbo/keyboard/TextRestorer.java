package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Butun matnni tiklash (1.7.0 F1): "Aa" bosilganda apostrofsiz/belgisiz yozilgan so'zlar gap konteksti bo'yicha tiklanadi —
 * `ozbekiston togri yol tanladi` → `Özbekiston töğri yöl tanladi`, Ўзбекча `кандай ахвол` → `қандай аҳвол`.
 * Nomzodlar — SkeletonIndex.exact (faqat belgi QO'SHADI, D-039); tanlov — gap bo'yicha Viterbi: bigram (stupid backoff,
 * Brants va b. 2007) + yozilgan shakl ustunligi KEEP_BONUS. Ya'ni o'ng kontekst ham hisobga olinadi (yol → yöl, chunki
 * keyingi so'z "tanladi"), Predictor.restorations esa faqat chap kontekstni ko'radi.
 *
 * Ajratgichlar (bo'sh joy, qator, tinish belgilari) bayt-bayt saqlanadi; o'zgaradi faqat tiklangan so'zning harflari.
 * Hech narsa saqlanmaydi va o'rganilmaydi — Model faqat o'qiladi. Sof funksiya, Android'siz — test qilinadi.
 */
final class TextRestorer {
    private TextRestorer() {}

    static final int MAX_CHARS = 10000, MAX_VARIANTS = 3, MIN_LETTERS = 2;
    static final double ALPHA = 0.4;                                    // stupid backoff (Brants 2007)
    static final double KEEP_BONUS = Math.log(Predictor.RESTORE_RATIO);  // yozilgan shakl ustunligi (ln 5) — D-039 bilan bir xil

    /** Til ma'lumoti (AlifboIME: faol til paketi + shaxsiy so'zlar faqat o'qish uchun; testda — kichik lug'at). */
    interface Model {
        int freq(String key);                 // Suggester.freq (yo'q — −1); key = PersonalWords.key
        int count(String prev, String w);     // NgramModel.count(lang.canonical(prev), lang.canonical(w)); prev "<s>" bo'lishi mumkin
        int total(String prev);               // NgramModel.total
        long totalFreq();                     // Suggester.totalFreq
        boolean keep(String key);             // shaxsiy ≥ 2 marta yozilgan yoki yashirilgan → o'zgartirilmaydi
        boolean rude(String key);             // Blocklist → bu variant olinmaydi
        boolean properForm(String key);       // lug'atdagi ko'rinishi bosh harfli (Suggester.form)
        String form(String key);              // ko'rinish (Suggester.form, yo'q — key)
    }

    /**
     * Til paketi bo'yicha Model — faqat o'qiladi ("Aa" va Tekşiriş uchun bitta joy): lug'at, n-gram, qo'pol so'zlar (bl null —
     * filtr o'chiq), shaxsiy so'zlar (pw null — ishlatilmaydi; ≥ 2 marta yozilgan yoki yashirilgan so'z o'zgartirilmaydi).
     */
    static Model model(final Suggester d, final NgramModel g, final Lang lang, final Blocklist bl, final PersonalWords pw) {
        return new Model() {
            // Kalit allaqachon norm ko'rinishda (yangi alifbo / kirill) — canonical faqat apostrofli so'zda kerak; "<s>" o'zgarmaydi
            private String ck(String w) { return w.indexOf('\'') < 0 ? w : lang.canonical(w); }
            @Override public int freq(String key) { return d.freq(key); }
            @Override public int count(String prev, String w) { return g.count(ck(prev), ck(w)); }
            @Override public int total(String prev) { return g.total(ck(prev)); }
            @Override public long totalFreq() { return d.totalFreq(); }
            @Override public boolean keep(String key) {
                return pw != null && (pw.count(key) >= PersonalWords.MIN_COUNT || pw.isHidden(key));
            }
            @Override public boolean rude(String key) { return bl != null && bl.isBlocked(key); }
            @Override public boolean properForm(String key) {
                String f = d.form(key);
                return f != null && Character.isUpperCase(f.charAt(0));
            }
            @Override public String form(String key) {
                String f = d.form(key);
                return f == null ? key : f;
            }
        };
    }

    /** Natija: tiklangan matn, tiklangan so'zlar soni va kirish → chiqish joylari xaritasi (kursor uchun). */
    static final class Result {
        final String text;
        final int changed;
        // o'zgargan so'zlar: kirishdagi [inS, inE) → chiqishdagi [outS, outE) (tartib bo'yicha)
        private final int[] inS, inE, outS, outE;

        Result(String text, int changed, int[] inS, int[] inE, int[] outS, int[] outE) {
            this.text = text; this.changed = changed; this.inS = inS; this.inE = inE; this.outS = outS; this.outE = outE;
        }

        /** Kirish matnidagi joy → chiqishdagi joy (o'zgargan so'z ichida — so'z oxiri). */
        int map(int inputOffset) {
            int delta = 0;
            for (int k = 0; k < changed; k++) {
                if (inputOffset <= inS[k]) break;
                if (inputOffset < inE[k]) return outE[k];
                delta = outE[k] - inE[k];
            }
            return Math.max(0, Math.min(text.length(), inputOffset + delta));
        }

        // 2.0 F1 (Proofreader): o'zgargan so'zlar — kirishdagi oraliq va chiqishdagi ko'rinish (restore o'zgarmaydi)
        int spans() { return changed; }
        int inStart(int k) { return inS[k]; }
        int inEnd(int k) { return inE[k]; }
        String outText(int k) { return text.substring(outS[k], outE[k]); }
    }

    private static final int[] NONE = new int[0];

    private static Result same(String text) { return new Result(text, 0, NONE, NONE, NONE, NONE); }

    /** So'z ichidagi apostrof turlari (tutuq yoki eski lotin belgisi): ' ʼ ‘ ’ ʻ */
    private static boolean apostrophe(char c) { return c == '\'' || c == 'ʼ' || c == '‘' || c == '’' || c == 'ʻ'; }

    private static boolean sentenceEnd(char c) { return c == '.' || c == '!' || c == '?' || c == '…' || c == '\n'; }

    /** Kontekstni uzmaydigan ajratgich: bo'sh joy va qo'shma so'z chizig'i (qora-qora). */
    private static boolean soft(char c) { return c == ' ' || c == '\t' || c == ' ' || c == '\r' || c == '-'; }

    /** So'zga yopishgan "texnik" belgi: raqam, @, #, / va h.k. — URL, email, teg, login (ali1990). */
    private static boolean techChar(char c) { return Character.isDigit(c) || "@#_/\\=&%+~|<>{}[]$^*".indexOf(c) >= 0; }

    /**
     * Matnni tiklaydi. Til uz/uzc emas, indeks yoki model yo'q, matn MAX_CHARS dan uzun — matn o'zgarishsiz.
     * @param text uz — allaqachon yangi alifboga o'girilgan (Transliterator.convert) lotin matn; uzc — kirill matn
     * @param tutuq tiklangan so'zdagi ' — rasmiy tutuq belgisi ʼ (faqat o'zbek lotin, D-030)
     */
    static Result restore(String text, Lang lang, SkeletonIndex skel, Model m, boolean tutuq) {
        if (text == null) return same("");
        if (skel == null || m == null || lang == null || text.length() > MAX_CHARS) return same(text);
        int n = text.length();

        // 1. Tokenlash: so'z = harflar + so'z ichidagi apostrof; har so'z oldidagi ajratgich turi
        List<int[]> toks = new ArrayList<>();       // {boshi, oxiri, kontekst: 0 — davom, 1 — gap boshi, 2 — uzilgan}
        int i = 0, sepFrom = 0;
        while (i < n) {
            if (!Character.isLetter(text.charAt(i)) || apostrophe(text.charAt(i))) { i++; continue; }
            int s = i;
            while (i < n && ((Character.isLetter(text.charAt(i)) && !apostrophe(text.charAt(i)))
                    || (apostrophe(text.charAt(i)) && i + 1 < n && Character.isLetter(text.charAt(i + 1))
                        && !apostrophe(text.charAt(i + 1))))) i++;
            int ctx = toks.isEmpty() ? 1 : 0;
            for (int k = sepFrom; k < s; k++) {
                char c = text.charAt(k);
                if (sentenceEnd(c)) { ctx = 1; break; }
                if (!soft(c)) ctx = 2;
            }
            toks.add(new int[]{s, i, ctx});
            sepFrom = i;
        }
        int T = toks.size();
        if (T == 0) return same(text);

        // 2. Nomzodlar: [yozilgan kalit] + skelet variantlari (≤ MAX_VARIANTS)
        String[][] cands = new String[T][];
        boolean sentStart = true;                   // gap boshidan beri hali so'z yo'q (bosh harf qoidasi)
        for (int t = 0; t < T; t++) {
            int[] tk = toks.get(t);
            if (tk[2] == 1) sentStart = true;
            String tok = text.substring(tk[0], tk[1]);
            String key = PersonalWords.key(tok);
            cands[t] = candidates(text, tk[0], tk[1], tok, key, sentStart, skel, m);
            sentStart = false;
        }

        // 3. Viterbi har zanjir bo'yicha (zanjir — kontekst uzilmagan so'zlar ketma-ketligi)
        int[] pick = new int[T];
        double totalF = Math.max(1L, m.totalFreq());
        int from = 0;
        while (from < T) {
            int to = from + 1;
            while (to < T && toks.get(to)[2] == 0) to++;
            viterbi(cands, from, to, toks.get(from)[2] == 1 ? NgramModel.START : null, m, totalF, pick);
            from = to;
        }

        // 4. Chiqish: ajratgichlar aynan, tiklangan so'z — lug'at ko'rinishi, yozilgan katta-kichiklik bilan
        StringBuilder out = new StringBuilder(n + 16);
        int changed = 0;
        for (int t = 0; t < T; t++) if (pick[t] != 0) changed++;
        int[] inS = new int[changed], inE = new int[changed], outS = new int[changed], outE = new int[changed];
        int prev = 0, c = 0;
        for (int t = 0; t < T; t++) {
            int[] tk = toks.get(t);
            if (pick[t] == 0) continue;
            out.append(text, prev, tk[0]);
            String tok = text.substring(tk[0], tk[1]);
            String w = Suggester.matchCase(m.form(cands[t][pick[t]]), tok);
            if (tutuq && lang.oldLatin) w = w.replace('\'', Transliterator.TUTUQ);
            inS[c] = tk[0]; inE[c] = tk[1]; outS[c] = out.length();
            out.append(w);
            outE[c++] = out.length();
            prev = tk[1];
        }
        if (changed == 0) return same(text);
        out.append(text, prev, n);
        return new Result(out.toString(), changed, inS, inE, outS, outE);
    }

    /** Bitta so'z nomzodlari; birinchisi — yozilgan kalit. Tegilmaydigan so'z — faqat u. */
    private static String[] candidates(String text, int s, int e, String tok, String key, boolean sentStart,
                                       SkeletonIndex skel, Model m) {
        String[] only = {key};
        int letters = 0;
        for (int k = 0; k < tok.length(); k++) if (!apostrophe(tok.charAt(k))) letters++;
        if (letters < MIN_LETTERS) return only;
        // BUTUNLAY KATTA (VAZ, DAK) — qisqartma
        if (tok.equals(tok.toUpperCase(Locale.ROOT)) && !tok.equals(tok.toLowerCase(Locale.ROOT))) return only;
        if (technical(text, s, e) || m.keep(key)) return only;
        List<String> vs = skel.exact(key, MAX_VARIANTS);
        if (vs.isEmpty()) return only;
        // Yozilgan so'z lug'atda bor, lekin korpusda uchramagan (jon: f=0) — variant kamida RESTORE_MIN_KNOWN marta bo'lsin
        boolean zeroKnown = m.freq(key) == 0;
        // Gap o'rtasida bosh harfli so'z — atoqli ot (Roza, Boris): faqat lug'atda bosh harfli variant (Özbekiston)
        boolean proper = Character.isUpperCase(tok.charAt(0)) && !sentStart;
        List<String> ok = new ArrayList<>(vs.size() + 1);
        ok.add(key);
        for (String v : vs) {
            if (m.rude(v)) continue;
            if (zeroKnown && m.freq(v) < Predictor.RESTORE_MIN_KNOWN) continue;
            if (proper && !m.properForm(v)) continue;
            ok.add(v);
        }
        return ok.toArray(new String[0]);
    }

    /** Sayt manzili, email, teg yoki raqamli login qismi: so'zga texnik belgi yoki so'z ichidagi nuqta yopishgan. */
    private static boolean technical(String text, int s, int e) {
        int n = text.length();
        char before = s > 0 ? text.charAt(s - 1) : 0, after = e < n ? text.charAt(e) : 0;
        if (techChar(before) || techChar(after)) return true;
        if (before == '.' && s >= 2 && Character.isLetterOrDigit(text.charAt(s - 2))) return true;
        if (after == '.' && e + 1 < n && Character.isLetterOrDigit(text.charAt(e + 1))) return true;
        // bo'sh joygacha bo'lak: http..., www..., ://, @ (ozod@mail.uz ning har qismi)
        int a = s, b = e;
        while (a > 0 && !Character.isWhitespace(text.charAt(a - 1))) a--;
        while (b < n && !Character.isWhitespace(text.charAt(b))) b++;
        String chunk = text.substring(a, b).toLowerCase(Locale.ROOT);
        return chunk.indexOf('@') >= 0 || chunk.contains("://") || chunk.startsWith("www.") || chunk.startsWith("http");
    }

    /** ln P(w | prev): bigram (count/total), aks holda ALPHA · (f + 1) / Σf. prev null — kontekst yo'q (unigram). */
    private static double logP(String prev, String w, Model m, double totalF) {
        if (prev != null) {
            int c = m.count(prev, w);
            if (c > 0) {
                int t = m.total(prev);
                if (t >= c) return Math.log((double) c / t);
            }
        }
        return Math.log(ALPHA * (Math.max(m.freq(w), 0) + 1) / totalF);
    }

    /** Zanjir [from, to) uchun eng yaxshi yo'l (≤ 4 holat/so'z); teng ballda yozilgan shakl qoladi. */
    private static void viterbi(String[][] cands, int from, int to, String start, Model m, double totalF, int[] pick) {
        boolean any = false;
        for (int t = from; t < to; t++) if (cands[t].length > 1) { any = true; break; }
        if (!any) { for (int t = from; t < to; t++) pick[t] = 0; return; }
        int L = to - from;
        double[][] score = new double[L][];
        int[][] back = new int[L][];
        for (int j = 0; j < L; j++) {
            String[] cur = cands[from + j];
            score[j] = new double[cur.length];
            back[j] = new int[cur.length];
            // Ustunlik faqat korpusda uchragan yozilgan shaklga (f > 0) — Predictor.restorations bilan bir xil: f = 0 yoki
            // lug'atda yo'q so'zning har qanday variantni to'sishi uchun asos yo'q (f = 0 — candidates() dagi RESTORE_MIN_KNOWN)
            double keep = cur.length > 1 && m.freq(cur[0]) > 0 ? KEEP_BONUS : 0;
            for (int b = 0; b < cur.length; b++) {
                double bonus = b == 0 ? keep : 0;
                if (j == 0) { score[0][b] = (cur.length > 1 ? logP(start, cur[b], m, totalF) : 0) + bonus; continue; }
                String[] pr = cands[from + j - 1];
                if (pr.length == 1 && cur.length == 1) { score[j][0] = score[j - 1][0]; continue; }   // yagona yo'l
                double best = Double.NEGATIVE_INFINITY;
                int arg = 0;
                for (int a = 0; a < pr.length; a++) {
                    double v = score[j - 1][a] + logP(pr[a], cur[b], m, totalF);
                    if (v > best) { best = v; arg = a; }
                }
                score[j][b] = best + bonus;
                back[j][b] = arg;
            }
        }
        int b = 0;
        for (int k = 1; k < score[L - 1].length; k++) if (score[L - 1][k] > score[L - 1][b]) b = k;
        for (int j = L - 1; j >= 0; j--) {
            pick[from + j] = b;
            b = back[j][b];
        }
    }

    /** Harflarning ≥ 50% shu yozuvda (latin — lotin, aks holda kirill). Harf yo'q — false. */
    static boolean mostlyScript(CharSequence text, boolean latin) {
        if (text == null) return false;
        int lat = 0, cyr = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!Character.isLetter(c) || apostrophe(c)) continue;
            if (c >= 0x400 && c <= 0x4FF) cyr++;
            else if (c < 0x250) lat++;
        }
        int all = lat + cyr;
        if (all == 0) return false;
        return 2 * (latin ? lat : cyr) >= all;
    }
}
