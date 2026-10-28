package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Surib yoziş — 1-bosqich (2.0 F2, beta): kutubxonasiz shablon dekoder (SHARK2 soddalashtirilgan — Kristensson & Zhai 2004).
 * Android'siz — test qilinadi (GestureDecoderTest, GestureEval).
 *
 * Iz (barmoq yo'li) va har so'zning "shabloni" (so'z harflari tugma markazlari siniq chizig'i) N ta teng oraliqli nuqtaga keltiriladi:
 * shakl masofasi (ikkalasi markazga ko'chirilib, max(en, bo'y) ga masshtablangan) + joylashuv masofasi (masshtabsiz, tugma eni
 * birligida) + boshi/oxiri kanali (birinchi va oxirgi nuqta — oxirgi tugma qo'shni bo'lsa ham: help/hello) + til modeli
 * (ln P(so'z | oldingi so'z)). Nomzodlar — iz boshi va oxiri yaqinidagi tugmalar harflari juftligi chelagidan
 * (so'zning birinchi va oxirgi harfi); shablon nuqtalari oldindan saqlanmaydi — ish vaqtida hisoblanadi (20k × 32 nuqta ≈ 5 MB emas).
 *
 * O'zbek lotin: ş ç ö ğ li so'zga ikkinchi yo'l — odatdagi s+h, c+h, o+', g+' (yangi alifboga o'tayotganlar uchun); ikkalasi
 * o'sha so'zni beradi. Chelaklar harf bo'yicha — klaviatura geometriyasiga bog'liq emas (o'lcham, bir qo'l rejimi o'zgarsa qayta
 * qurilmaydi). Maxfiylik: iz nuqtalari faqat chaqiruv davomida; hech narsa saqlanmaydi.
 */
final class GestureDecoder {
    static final int N = 32;                       // qayta namunalash nuqtalari
    static final int VOCAB = 20000;                // eng ko'p ishlatiladigan so'zlar (blocklist va < 2 harfli — yo'q)
    static final float MIN_PATH = 1.5f;            // tugma eni birligida: bundan qisqa — surish emas
    static final float START_R = 1.0f, END_R = 1.2f, LEN_TOL = 0.45f;
    /** Barmoq boshlang'ich nuqtadan kamida shuncha uzoqlashsin (tugma eni; KeyboardView shu masofadan keyin tekshira boshlaydi). */
    static final float MIN_SPAN = 0.8f;
    /** Iz kamida shuncha nuqtali bo'lsin (eski telefonda kam nuqta — surish emas). */
    static final int MIN_POINTS = 8;
    /** KeyboardView yig'adigan nuqtalar chegarasi. */
    static final int MAX_POINTS = 512;
    /** Uzunlik chegarasiga qo'shimcha (tugma eni): qisqa so'zda nisbiy chegara juda tor. */
    static final float LEN_SLACK = 1.0f;
    /** Joylashuv masofasi shundan katta (tugma eni) — nomzod emas (klaviaturadan tashqari iz — bo'sh natija). */
    static double MAX_LOC = 1.6;
    // GestureEval dev qismida tanlangan (setka 4×4×4, keyin boshi/oxiri kanali bilan; sintetik σ 0.25/0.40 + FUTO dev — TESTING.md)
    static double SIGMA_SHAPE = 0.20, SIGMA_LOC = 0.35, LM_W = 0.35;
    /** Boshi/oxiri kanali: −(d₀² + d₁²)/2σ² — iz va shablonning birinchi/oxirgi nuqtasi masofasi (tugma eni). */
    static double SIGMA_END = 0.60;

    interface Lexicon {
        int size();  String word(int i);                         // ko'rinish shakli
        double logPrior(int i, String prev);                     // ln P(w | prev): bigram, yo'q — 0.4·unigram (stupid backoff)
    }

    /**
     * Til paketidan lug'at: eng ko'p ishlatiladigan `vocab` so'z (Suggester.topByFreq), qo'pol so'zlar (blocklist — sozlamadan
     * qat'i nazar) va < 2 harfli — yo'q. logPrior: n-gram bor bo'lsa ln(count/total), yo'q — ln(0.4 · freq/jami) (stupid backoff).
     * Fonda chaqiriladi (~20–40 ms).
     */
    static Lexicon fromPack(Suggester dict, final NgramModel ng, Blocklist block, int vocab) {
        int[] top = dict.topByFreq(vocab * 2);
        final List<String> ws = new ArrayList<>(), ks = new ArrayList<>();
        List<Integer> fr = new ArrayList<>();
        for (int i = 0; i < top.length && ws.size() < vocab; i++) {
            String w = dict.wordAt(top[i]);
            if (w.length() < 2 || (block != null && block.isBlocked(w))) continue;
            ws.add(w);
            ks.add(PersonalWords.key(w));
            fr.add(dict.freqAt(top[i]));
        }
        long total = 0;
        for (int f : fr) total += f;
        final double[] uni = new double[fr.size()];
        for (int i = 0; i < uni.length; i++) uni[i] = Math.log(Math.max(1, fr.get(i)) / (double) Math.max(1, total));
        final double backoff = Math.log(0.4);
        return new Lexicon() {
            @Override public int size() { return ws.size(); }
            @Override public String word(int i) { return ws.get(i); }
            @Override public double logPrior(int i, String prev) {
                if (prev == null || ng == null) return uni[i];
                int t = ng.total(prev);
                if (t > 0) {
                    int c = ng.count(prev, ks.get(i));
                    if (c > 0) return Math.log(c / (double) t);
                }
                return backoff + uni[i];
            }
        };
    }

    /** Tugmalar geometriyasi (piksel) — o'zgarmas nusxa: asosiy oqim almashtiradi, decode o'qiydi. */
    private static final class Keys {
        final float[] cx, cy, w, h;
        final char[] ch;
        final float unit;                          // o'rtacha tugma eni
        final short[] map;                         // harf → tugma indeksi + 1 (0 — yo'q), MAP_SIZE gacha
        Keys(float[] cx, float[] cy, float[] w, float[] h, char[] ch) {
            this.cx = cx; this.cy = cy; this.w = w; this.h = h; this.ch = ch;
            float s = 0;
            for (float v : w) s += v;
            unit = ch.length == 0 ? 1 : Math.max(1e-3f, s / ch.length);
            map = new short[MAP_SIZE];
            for (int i = 0; i < ch.length; i++) {
                char c = Suggester.norm(ch[i]);
                if (c < MAP_SIZE && map[c] == 0) map[c] = (short) (i + 1);
            }
        }
        int index(char c) {
            int k = c < MAP_SIZE ? map[c] - 1 : -1;
            if (k < 0 && c == 'ъ' && 'ь' < MAP_SIZE) k = map['ь'] - 1;   // ъ — ь tugmasida (uzoq bosish)
            return k;
        }
    }
    private static final int MAP_SIZE = 0x500;     // lotin (kengaytirilgan) va kirill — hammasi shu oraliqda

    /** Lug'at shablonlari (harf ketma-ketligi) va (birinchi, oxirgi harf) chelaklari — fonda quriladi. */
    private static final class Model {
        final Lexicon lx;
        final Lang lang;
        final char[] seq;                          // barcha yozuvlar harflari ketma-ket (qo'shni bir xil harf — bitta)
        final int[] seqStart;                      // e-yozuv: seq[seqStart[e] .. seqStart[e+1])
        final int[] word;                          // e-yozuv qaysi so'zniki
        final HashMap<Integer, int[]> buckets;     // (birinchi << 16 | oxirgi) → yozuvlar
        Model(Lexicon lx, Lang lang, char[] seq, int[] seqStart, int[] word, HashMap<Integer, int[]> buckets) {
            this.lx = lx; this.lang = lang; this.seq = seq; this.seqStart = seqStart; this.word = word; this.buckets = buckets;
        }
    }

    private volatile Keys keys;
    private volatile Model model;

    /** TouchDecoder.setKeys bilan bir xil geometriya (piksel) — harf tugmalari (va tutuq/apostrof) markazi, o'lchami, belgisi. */
    void setKeys(float[] cx, float[] cy, float[] w, float[] h, char[] ch) {
        keys = new Keys(cx.clone(), cy.clone(), w.clone(), h.clone(), ch.clone());
    }

    /** Fonda: so'z → harf yo'li; (birinchi, oxirgi harf) chelaklari int[]; uz — ş/ç/ö/ğ li so'zga ikkinchi yo'l (s+h, c+h, o+', g+'). */
    void setLexicon(Lexicon lx, Lang lang) {
        if (lx == null) { model = null; return; }
        boolean uz = lang != null && "uz".equals(lang.id);
        int n = lx.size();
        StringBuilder all = new StringBuilder(n * 8);
        int[] st = new int[n * 2 + 1], wd = new int[n * 2];
        int e = 0;
        HashMap<Integer, List<Integer>> tmp = new HashMap<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            String w = lx.word(i);
            if (w == null || w.length() < 2) continue;
            for (int variant = 0; variant < (uz ? 2 : 1); variant++) {
                sb.setLength(0);
                boolean changed = false;
                for (int k = 0; k < w.length(); k++) {
                    char c = Suggester.norm(w.charAt(k));
                    if (variant == 1) {
                        char second = c == 'ş' || c == 'ç' ? 'h' : c == 'ö' || c == 'ğ' ? '\'' : 0;
                        if (second != 0) {
                            append(sb, c == 'ş' ? 's' : c == 'ç' ? 'c' : c == 'ö' ? 'o' : 'g');
                            append(sb, second);
                            changed = true;
                            continue;
                        }
                    }
                    append(sb, c);
                }
                if (variant == 1 && !changed) break;          // ikkinchi yo'l faqat ş ç ö ğ li so'zga
                if (sb.length() < 2) break;                    // bitta tugma (aa) — surib yozilmaydi
                st[e] = all.length();
                wd[e] = i;
                all.append(sb);
                Integer key = (sb.charAt(0) << 16) | sb.charAt(sb.length() - 1);
                List<Integer> b = tmp.get(key);
                if (b == null) tmp.put(key, b = new ArrayList<>());
                b.add(e);
                e++;
            }
        }
        st[e] = all.length();
        HashMap<Integer, int[]> buckets = new HashMap<>(tmp.size() * 2);
        for (java.util.Map.Entry<Integer, List<Integer>> en : tmp.entrySet()) {
            List<Integer> l = en.getValue();
            int[] a = new int[l.size()];
            for (int k = 0; k < a.length; k++) a[k] = l.get(k);
            buckets.put(en.getKey(), a);
        }
        char[] seq = new char[all.length()];
        all.getChars(0, seq.length, seq, 0);
        int[] st2 = new int[e + 1], wd2 = new int[e];
        System.arraycopy(st, 0, st2, 0, e + 1);
        System.arraycopy(wd, 0, wd2, 0, e);
        model = new Model(lx, lang, seq, st2, wd2, buckets);
    }

    /** Ketma-ket bir xil harf — bitta tugma (katta → k-a-t-a). */
    private static void append(StringBuilder sb, char c) {
        if (sb.length() == 0 || sb.charAt(sb.length() - 1) != c) sb.append(c);
    }

    /** Surish tugmasi: harf yoki tutuq/apostrof (o'zbek: o' g' yo'li, maʼno; ingliz: don't) — KeyboardView shu tugmalarni beradi. */
    static boolean gestureKey(Layouts.Key k) {
        return k.isLetter() || (k.code == Layouts.CHAR && k.text != null && k.text.length() == 1 && Suggester.norm(k.text.charAt(0)) == '\'');
    }

    /** Shu til uchun lug'at va tugmalar tayyormi (KeyboardView surishni faqat shunda boshlaydi). */
    boolean readyFor(String langId) {
        Model m = model;
        Keys k = keys;
        return m != null && k != null && k.ch.length > 0 && m.lang != null && m.lang.id.equals(langId);
    }

    /** Lug'at qaysi tilniki (null — yo'q). */
    Lang lexiconLang() { Model m = model; return m == null ? null : m.lang; }

    /** Lug'atni tashlash (sozlama o'chirildi, til almashdi). */
    void clearLexicon() { model = null; }

    /** Iz yo'lining uzunligi (piksel). */
    static float pathLength(float[] xs, float[] ys, int n) {
        float s = 0;
        for (int i = 1; i < n; i++) s += (float) Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
        return s;
    }

    /**
     * Iz surishmi: kamida MIN_POINTS nuqta, yo'l uzunligi ≥ MIN_PATH eni va boshlang'ich tugmadan keyin ≥ 2 boshqa tugma ustidan
     * o'tgan (qo'shni tugmaga sirpanish — oddiy bosish, avvalgidek). Geometriya kerak — shuning uchun obyekt metodi.
     */
    boolean isGesture(float[] xs, float[] ys, int n) {
        Keys k = keys;
        if (k == null || k.ch.length == 0 || n < MIN_POINTS) return false;
        if (pathLength(xs, ys, n) < MIN_PATH * k.unit) return false;
        // Titrash yo'l uzunligini oshiradi (har nuqtada ozgina) — barmoq boshlang'ich nuqtadan haqiqatan uzoqlashgan bo'lsin
        float span = 0;
        for (int i = 1; i < n; i++) span = Math.max(span, (float) Math.hypot(xs[i] - xs[0], ys[i] - ys[0]));
        if (span < MIN_SPAN * k.unit) return false;
        int first = keyAt(k, xs[0], ys[0]), last = first, a = -1, others = 0;
        for (int i = 1; i < n; i++) {
            int t = keyAt(k, xs[i], ys[i]);
            if (t < 0 || t == last) continue;
            last = t;
            if (t != first && t != a) {
                if (a >= 0) { others = 2; break; }
                a = t;
                others = 1;
            }
        }
        return others >= 2;
    }

    /** Nuqta ichida yotgan tugma (to'rtburchak), bo'lmasa -1. */
    private static int keyAt(Keys k, float x, float y) {
        for (int i = 0; i < k.ch.length; i++)
            if (Math.abs(x - k.cx[i]) <= k.w[i] / 2 && Math.abs(y - k.cy[i]) <= k.h[i] / 2) return i;
        return -1;
    }

    /** ≤ k so'z, eng yaxshisi birinchi; tanilmasa — bo'sh. */
    List<String> decode(float[] xs, float[] ys, int n, String prev, int k) {
        List<String> out = new ArrayList<>();
        Model m = model;
        Keys g = keys;
        if (m == null || g == null || g.ch.length == 0 || n < 2 || k <= 0) return out;
        float u = g.unit;
        // (1) iz — tugma eni birligida, N nuqtaga
        float[] px = new float[n], py = new float[n];
        for (int i = 0; i < n; i++) { px[i] = xs[i] / u; py[i] = ys[i] / u; }
        float lg = 0;
        for (int i = 1; i < n; i++) lg += (float) Math.hypot(px[i] - px[i - 1], py[i] - py[i - 1]);
        float[] gx = new float[N], gy = new float[N];
        resample(px, py, n, gx, gy);
        float[] sx = new float[N], sy = new float[N];
        normalize(gx, gy, sx, sy);
        // (2) iz boshi va oxiri yaqinidagi tugmalar
        int[] starts = near(g, px[0], py[0], START_R, xs[0], ys[0]);
        int[] ends = near(g, px[n - 1], py[n - 1], END_R, xs[n - 1], ys[n - 1]);
        if (starts.length == 0 || ends.length == 0) return out;
        double ss = 2 * SIGMA_SHAPE * SIGMA_SHAPE, sl = 2 * SIGMA_LOC * SIGMA_LOC;
        double se = 2 * SIGMA_END * SIGMA_END;
        double maxLoc = MAX_LOC;
        // eng yaxshi k ta (so'z bo'yicha takrorsiz: ş tugmasi va s+h yo'li — bitta so'z)
        int[] bestW = new int[k];
        double[] bestS = new double[k];
        int got = 0;
        int cap = 40;
        float[] tx = new float[cap], ty = new float[cap];
        float[] rx = new float[N], ry = new float[N], nx = new float[N], ny = new float[N];
        for (int a : starts) {
            for (int b : ends) {
                int[] bucket = m.buckets.get((Suggester.norm(g.ch[a]) << 16) | Suggester.norm(g.ch[b]));
                if (bucket == null) continue;
                for (int e : bucket) {
                    int s0 = m.seqStart[e], len = m.seqStart[e + 1] - s0;
                    if (len > cap) { cap = len * 2; tx = new float[cap]; ty = new float[cap]; }
                    // (3) shablon: harflar tugma markazlari (tugmasi yo'q harf — nomzod emas)
                    float lt = 0;
                    boolean ok = true;
                    for (int j = 0; j < len; j++) {
                        int ki = g.index(m.seq[s0 + j]);
                        if (ki < 0) { ok = false; break; }
                        tx[j] = g.cx[ki] / u; ty[j] = g.cy[ki] / u;
                        if (j > 0) lt += (float) Math.hypot(tx[j] - tx[j - 1], ty[j] - ty[j - 1]);
                    }
                    if (!ok || Math.abs(lt - lg) > LEN_TOL * Math.max(lg, lt) + LEN_SLACK) continue;
                    resample(tx, ty, len, rx, ry);
                    // (4) joylashuv masofasi — erta rad
                    double dl = 0;
                    for (int j = 0; j < N; j++) dl += Math.hypot(gx[j] - rx[j], gy[j] - ry[j]);
                    dl /= N;
                    if (dl > maxLoc) continue;
                    normalize(rx, ry, nx, ny);
                    double ds = 0;
                    for (int j = 0; j < N; j++) ds += Math.hypot(sx[j] - nx[j], sy[j] - ny[j]);
                    ds /= N;
                    int w = m.word[e];
                    // (5) ball; LM — faqat geometriya ballidan keyin (ko'p nomzod shu yergacha yetmaydi)
                    // boshi/oxiri kanali (SHARK2 da uchlar og'irroq): oxirgi tugma qo'shni bo'lsa ham ajraladi — help/hello
                    double d0 = Math.hypot(gx[0] - rx[0], gy[0] - ry[0]), d1 = Math.hypot(gx[N - 1] - rx[N - 1], gy[N - 1] - ry[N - 1]);
                    double geo = -ds * ds / ss - dl * dl / sl - (d0 * d0 + d1 * d1) / se;
                    if (got == k && geo <= bestS[k - 1]) continue;   // logPrior ≤ 0: LM bilan ham ro'yxatga kirmaydi
                    double score = geo + LM_W * m.lx.logPrior(w, prev);
                    got = insert(bestW, bestS, got, w, score);
                }
            }
        }
        for (int i = 0; i < got; i++) out.add(m.lx.word(bestW[i]));
        return out;
    }

    /** Eng yaxshilar ro'yxatiga qo'shish (kamayish tartibida, so'z takrorlanmaydi); yangi uzunlik. */
    private static int insert(int[] bw, double[] bs, int got, int w, double s) {
        for (int i = 0; i < got; i++) {
            if (bw[i] != w) continue;
            if (s <= bs[i]) return got;
            System.arraycopy(bw, i + 1, bw, i, got - i - 1);       // eskisini olib tashlab, yangi joyiga
            System.arraycopy(bs, i + 1, bs, i, got - i - 1);
            got--;
            break;
        }
        int k = bw.length;
        if (got == k && s <= bs[k - 1]) return got;
        int pos = Math.min(got, k - 1);
        while (pos > 0 && bs[pos - 1] < s) pos--;
        int moved = Math.min(got, k - 1) - pos;
        if (moved > 0) {
            System.arraycopy(bw, pos, bw, pos + 1, moved);
            System.arraycopy(bs, pos, bs, pos + 1, moved);
        }
        bw[pos] = w;
        bs[pos] = s;
        return Math.min(got + 1, k);
    }

    /**
     * Nuqta yaqinidagi tugmalar (≤ 4, yaqinidan): markazi r (tugma eni) ichida; nuqta ichida yotgan tugma doim kiradi.
     * Klaviaturadan uzoq nuqta — bo'sh.
     */
    private static int[] near(Keys g, float ux, float uy, float r, float x, float y) {
        int[] idx = new int[4];
        float[] d = new float[4];
        int c = 0;
        int inside = keyAt(g, x, y);
        for (int i = 0; i < g.ch.length; i++) {
            float di = (float) Math.hypot(g.cx[i] / g.unit - ux, g.cy[i] / g.unit - uy);
            if (di > r && i != inside) continue;
            if (i == inside) di = -1;                 // ichidagi tugma — birinchi
            int pos = c < 4 ? c : 4;
            while (pos > 0 && d[pos - 1] > di) pos--;
            if (pos >= 4) continue;
            int moved = Math.min(c, 3) - pos;
            if (moved > 0) {
                System.arraycopy(idx, pos, idx, pos + 1, moved);
                System.arraycopy(d, pos, d, pos + 1, moved);
            }
            idx[pos] = i;
            d[pos] = di;
            if (c < 4) c++;
        }
        int[] o = new int[c];
        System.arraycopy(idx, 0, o, 0, c);
        return o;
    }

    /** Siniq chiziqni N ta teng oraliqli nuqtaga (yo'l uzunligi bo'yicha). n == 1 — hammasi o'sha nuqta. */
    static void resample(float[] x, float[] y, int n, float[] ox, float[] oy) {
        float total = 0;
        for (int i = 1; i < n; i++) total += (float) Math.hypot(x[i] - x[i - 1], y[i] - y[i - 1]);
        if (n < 2 || total <= 1e-6f) {
            for (int j = 0; j < N; j++) { ox[j] = x[0]; oy[j] = y[0]; }
            return;
        }
        float step = total / (N - 1);
        ox[0] = x[0]; oy[0] = y[0];
        int seg = 1;
        float segStart = 0;                           // seg-kesma boshigacha yo'l
        float segLen = (float) Math.hypot(x[1] - x[0], y[1] - y[0]);
        for (int j = 1; j < N - 1; j++) {
            float target = step * j;
            while (seg < n - 1 && segStart + segLen < target) {
                segStart += segLen;
                seg++;
                segLen = (float) Math.hypot(x[seg] - x[seg - 1], y[seg] - y[seg - 1]);
            }
            float t = segLen <= 1e-9f ? 0 : Math.min(1f, Math.max(0f, (target - segStart) / segLen));
            ox[j] = x[seg - 1] + (x[seg] - x[seg - 1]) * t;
            oy[j] = y[seg - 1] + (y[seg] - y[seg - 1]) * t;
        }
        ox[N - 1] = x[n - 1]; oy[N - 1] = y[n - 1];
    }

    /** Shakl: markazga ko'chirish va max(en, bo'y) = 1 ga masshtablash (to'g'ri chiziq ham — bitta o'lcham bo'yicha). */
    static void normalize(float[] x, float[] y, float[] ox, float[] oy) {
        float mx = 0, my = 0, minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int j = 0; j < N; j++) {
            mx += x[j]; my += y[j];
            if (x[j] < minX) minX = x[j];
            if (x[j] > maxX) maxX = x[j];
            if (y[j] < minY) minY = y[j];
            if (y[j] > maxY) maxY = y[j];
        }
        mx /= N; my /= N;
        float s = Math.max(Math.max(maxX - minX, maxY - minY), 1e-3f);
        for (int j = 0; j < N; j++) { ox[j] = (x[j] - mx) / s; oy[j] = (y[j] - my) / s; }
    }
}
