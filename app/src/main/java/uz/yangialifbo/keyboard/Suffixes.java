package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Qo'shimchali shakllar (1.6.0 F1, faqat Özbekça lotin): lug'atda yo'q, lekin o'zak + qo'shimchalar zanjiri bo'lgan so'z.
 *   1) complete — yozilayotgan so'zni to'ldirish: universitetlarimizd → universitetlarimizda · …dagi · …dan
 *      (Predictor faqat bo'sh qolgan taklif o'rinlariga qo'yadi — lug'at davomlari birinchi);
 *   2) wellFormed — tugagan so'z tuzilishi to'g'ri (UzMorph.analyzable): Predictor uni xato deb tuzatmaydi (jamiyati, sudi),
 *      faqat h/x, ş/s… skelet farqi va juda chastotali nomzod qoladi (xayotga → hayotga, bizing → bizning).
 * Jadval (assets/uz_suffixes.txt, tools/build_suffixes.py) — faqat qo'shimcha ketma-ketliklari va ularning lug'atdagi sanog'i,
 * so'z yo'q: "zanjir<TAB>qismlar<TAB>sanoq<TAB>N|V", zanjir bo'yicha tartiblangan. Qoidalar UzMorph bilan bitta manba.
 * Android'siz, yuklangandan keyin o'zgarmaydi (qidiruv holatsiz) — test qilinadi. Hech narsa o'qimaydi va saqlamaydi.
 */
final class Suffixes {
    /** Ot o'zagi lug'atda kamida shuncha marta; o'zak kamida shuncha harf (fe'l — UzMorph.SHORT_VERB ham); ko'pi bilan
     *  shuncha bo'linish nuqtasi (o'ngdan chapga); natija ko'pi bilan shuncha harf; kalit kamida shuncha harf.
     *  MIN_STEM_FREQ rejada 20 edi — SuffixEval (TESTING.md): 20 da to'ldirish top-3 19% (lug'atda f ≥ 20 so'z atigi 3 387 ta,
     *  toşkent 14, mahalla 12), 3 da 44% — yaratilgan shakllarning korpusda uchrashi deyarli o'zgarmadi. */
    static final int MIN_STEM_FREQ = 3, MIN_STEM_LEN = 3, MAX_STEMS = 3, MAX_LEN = 24, MIN_KEY = 4;
    /** Jadval qurishda (tools/build_suffixes.py o'qiydi): har so'zning eng uzun o'zagi shu chastotadan — zanjirlar uzunroq,
     *  tabiiyroq (universitet + larimizda). To'ldirishdagi o'zak chegarasi (MIN_STEM_FREQ) undan alohida sozlanadi. */
    static final int TABLE_STEM_FREQ = 20;

    private final String[] chain;    // zanjir ("larimizda"), tartiblangan
    private final String[] first;    // birinchi qo'shimcha ("lar") — o'zakka qo'shila oladimi (UzMorph.attaches)
    private final String[] parts;    // qismlar ("lar+imiz+da") — test uchun
    private final int[] count;       // lug'atdagi sanog'i (so'z chastotalari yig'indisi) — ball
    private final boolean[] verb;    // V — fe'l zanjiri, N — ot
    private final int maxChain;      // eng uzun zanjir — undan uzun qoldiq tekshirilmaydi
    private int[] sum, sumRow;       // count uchun xesh jadval (buildSums): zanjir sanoqlari yig'indisi, birinchi qator (−1 — bo'sh)

    private Suffixes(String[] chain, String[] parts, int[] count, boolean[] verb) {
        this.chain = chain; this.parts = parts; this.count = count; this.verb = verb;
        first = new String[chain.length];
        int mx = 0;
        for (int i = 0; i < chain.length; i++) {
            int plus = parts[i].indexOf('+');
            first[i] = plus < 0 ? parts[i] : parts[i].substring(0, plus);
            mx = Math.max(mx, chain[i].length());
        }
        maxChain = mx;
        buildSums();
    }

    /** "zanjir<TAB>qismlar<TAB>sanoq<TAB>N|V"; # — izoh. Buzuq qator o'tkaziladi; tartib buzilgan bo'lsa — qayta tartiblanadi. */
    static Suffixes load(InputStream in) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        final List<String[]> rows = new ArrayList<>();
        String line;
        while ((line = r.readLine()) != null) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] f = line.split("\t");
            if (f.length != 4 || f[0].isEmpty() || !f[1].replace("+", "").equals(f[0])) continue;
            if (!f[3].equals("N") && !f[3].equals("V")) continue;
            try { if (Integer.parseInt(f[2]) <= 0) continue; } catch (NumberFormatException e) { continue; }
            rows.add(f);
        }
        Collections.sort(rows, new Comparator<String[]>() {
            @Override public int compare(String[] a, String[] b) {
                int c = a[0].compareTo(b[0]);
                return c != 0 ? c : a[3].compareTo(b[3]);
            }
        });
        int n = rows.size();
        String[] ch = new String[n], pt = new String[n];
        int[] cnt = new int[n];
        boolean[] v = new boolean[n];
        for (int i = 0; i < n; i++) {
            String[] f = rows.get(i);
            ch[i] = f[0]; pt[i] = f[1]; cnt[i] = Integer.parseInt(f[2]); v[i] = f[3].equals("V");
        }
        return new Suffixes(ch, pt, cnt, v);
    }

    int size() { return chain.length; }

    // test uchun (SuffixesTest — jadvalni Java qoidalari bilan qayta tekshirish)
    String chainAt(int i) { return chain[i]; }
    String partsAt(int i) { return parts[i]; }
    int countAt(int i) { return count[i]; }
    boolean verbAt(int i) { return verb[i]; }

    /** Taxminiy xotira (baytda): satrlar + massivlar. */
    long memoryBytes() {
        long b = 0;
        for (int i = 0; i < chain.length; i++) b += 3 * 40 + 2L * (chain[i].length() + parts[i].length() + first[i].length());
        return b + chain.length * (4L * 4 + 4 + 1);
    }

    /** Zanjirning lug'atdagi sanog'i (N va V qatorlari yig'indisi); jadvalda yo'q — 0. MorphFix (1.9.0 F1) uchun "qo'shimcha ehtimoli". */
    int count(String s) { return count(s, 0); }

    /** count(w.substring(from)) — yangi satr yaratmasdan (MorphFix har nomzodda bir necha marta so'raydi). */
    int count(String w, int from) {
        int n = w.length() - from;
        if (n <= 0 || n > maxChain) return 0;
        int h = 0;
        for (int k = from; k < w.length(); k++) h = 31 * h + w.charAt(k);      // = w.substring(from).hashCode()
        int m = sum.length - 1;
        for (int s = mix(h) & m; sumRow[s] >= 0; s = (s + 1) & m)
            if (chain[sumRow[s]].regionMatches(0, w, from, n) && chain[sumRow[s]].length() == n) return sum[s];
        return 0;
    }

    private static int mix(int h) { return (h * 0x9E3779B1) >>> 8; }

    /** Xesh jadval: har bir zanjir (takrorsiz) → birinchi qatori va sanoqlar yig'indisi (count — binar qidiruvsiz). */
    private void buildSums() {
        int cap = 16;
        while (cap < chain.length * 2) cap <<= 1;
        sum = new int[cap];
        sumRow = new int[cap];
        java.util.Arrays.fill(sumRow, -1);
        int m = cap - 1;
        for (int i = 0; i < chain.length; i++) {
            int s = mix(chain[i].hashCode()) & m;
            while (sumRow[s] >= 0 && !chain[sumRow[s]].equals(chain[i])) s = (s + 1) & m;
            if (sumRow[s] < 0) sumRow[s] = i;
            sum[s] += count[i];
        }
    }

    /** Zanjiri s bilan boshlanadigan birinchi qator. */
    private int lowerBound(String s) {
        int lo = 0, hi = chain.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (chain[mid].compareTo(s) < 0) lo = mid + 1; else hi = mid;
        }
        return lo;
    }

    private static boolean vowel(char c) { return UzMorph.VOWELS.indexOf(c) >= 0; }

    /**
     * Oxiri k/q ot o'zagi unlidan oldin g/ğ ga o'tadimi (yurak → yuragi, lekin huquq → huquqi): lug'atda -i shakllari
     * solishtiriladi; ikkalasi ham yo'q bo'lsa — ko'p bo'g'inli o'zak o'tadi (qişloq), bir bo'g'inli o'tmaydi (tok → toki).
     */
    private static boolean alternates(String p, UzMorph.Dict d) {
        char last = p.charAt(p.length() - 1);
        String a = p.substring(0, p.length() - 1) + (last == 'k' ? 'g' : 'ğ');
        int fa = d.freq(a + "i"), fp = d.freq(p + "i");
        if (fa >= 0 || fp >= 0) return fa > fp;
        int syl = 0;
        for (int i = 0; i < p.length(); i++) if (vowel(p.charAt(i))) syl++;
        return syl >= 2;
    }

    /**
     * Kalit (Lang.UZ.canonical) uchun o'zak + zanjir shakllari, ball (zanjir sanog'i) bo'yicha, ko'pi bilan n ta;
     * exclude dagilar (allaqachon ko'rsatilgan) o'tkaziladi; hammasi key bilan boshlanadi va undan uzun.
     * O'zak: ot — lug'atda f ≥ MIN_STEM_FREQ (oxiri g/ğ bo'lsa k/q varianti: qişloğimizd → qişloq), fe'l — o'zak+moq lug'atda
     * (2 harfli — faqat UzMorph.SHORT_VERB). Qoldiq — zanjir boshi; qoldiq bo'sh (kalit o'zi o'zak) — barcha zanjirlar
     * (Predictor buni faqat lug'at davomlari o'rinlarni to'ldirmaganda chaqiradi). Birinchi qo'shimcha o'zakka
     * UzMorph.attaches bo'yicha qo'shila olsin; o'zgarmas so'z (UzMorph.INVARIANT: lekin, çunki, faqat) o'zak emas; k→g almashuvi: qişloğ + lar yo'q, qişloq + imiz yo'q. Uzunroq o'zakdan yasalgan
     * shakl eng qisqa topilgan o'zakka nisbatan ham jadvaldagi zanjir bo'lishi kerak (telefonimgi — yo'q).
     */
    List<String> complete(String key, int n, UzMorph.Dict dict, Set<String> exclude) {
        List<String> out = new ArrayList<>();
        if (key == null || dict == null || n <= 0 || key.length() < MIN_KEY || key.length() >= MAX_LEN || chain.length == 0)
            return out;
        // 1-bosqich: o'zaklar o'ngdan chapga (ko'pi bilan MAX_STEMS) — faqat qoldig'i biror zanjir boshi bo'lgan nuqtalarda
        int[] at = new int[MAX_STEMS], lo = new int[MAX_STEMS], kind = new int[MAX_STEMS];   // kind: 1 ot, 2 ot (k→g), 4 fe'l
        int ns = 0;
        for (int i = key.length(); i >= 2 && ns < MAX_STEMS; i--) {
            String rest = key.substring(i);
            if (rest.length() >= maxChain) break;                     // qoldiq zanjirdan uzun — chaproqda ham shunday
            int l = lowerBound(rest);
            if (l >= chain.length || !chain[l].startsWith(rest)) continue;
            String p = key.substring(0, i);
            char last = p.charAt(i - 1);
            if (UzMorph.INVARIANT.contains(p)) continue;              // o'zgarmas so'z (lekin, çunki) — lekinni, çunkiga yo'q
            int k = 0;
            String alt = i >= MIN_STEM_LEN && (last == 'g' || last == 'ğ') ? p.substring(0, i - 1) + (last == 'g' ? 'k' : 'q') : null;
            if (i >= MIN_STEM_LEN && dict.freq(p) >= MIN_STEM_FREQ && !UzMorph.imperative(p, dict)) k |= 1;   // yuboring + ni — yo'q
            else if (alt != null && !UzMorph.INVARIANT.contains(alt) && dict.freq(alt) >= MIN_STEM_FREQ) k |= 2;   // biroği — yo'q
            if ((i >= MIN_STEM_LEN || UzMorph.SHORT_VERB.contains(p)) && dict.freq(p + "moq") >= 0) k |= 4;
            if (k == 0) continue;
            at[ns] = i; lo[ns] = l; kind[ns] = k; ns++;
        }
        if (ns == 0) return out;
        int s0 = at[ns - 1];      // eng chapdagi (qisqa) o'zak
        // 2-bosqich: nomzodlar — eng yaxshi n tasi (ball kamayishi, keyin qisqasi, keyin alifbo); satr faqat kerak bo'lsa yasaladi
        List<Integer> sc = new ArrayList<>(n + 1);
        for (int t = 0; t < ns; t++) {
            int i = at[t], k = kind[t];
            String p = key.substring(0, i), rest = key.substring(i);
            char last = p.charAt(i - 1);
            int alt = -1;     // -1 — hali hisoblanmagan, 0/1 — alternates(p)
            // Lug'atda ot bo'lib turgan fe'l shakli (olib, borayotgan, kelmoqda): zanjir shu qo'shimchadan keyin UzMorph.follows
            // tartibida (olibni, kelibir, borayotganli — yo'q); ravishdoshga fe'l zanjirlari ham (bilib + man, -moq lug'atda yo'q bo'lsa ham)
            String tail = (k & 1) != 0 ? UzMorph.verbTail(p, dict) : null;
            boolean viaTail = tail != null && (k & 4) == 0 && UzMorph.gerund(tail);
            // Faqat fe'l o'zagi (yubor): ot zanjiri buyruq qo'shimchasidan boshlanmasin — yuboringni, yuboringda yo'q (linguist T5)
            boolean bare = (k & 1) != 0 && (k & 4) != 0 && UzMorph.bareVerb(p, dict);
            for (int j = lo[t]; j < chain.length && chain[j].startsWith(rest); j++) {
                if (chain[j].length() == rest.length()) continue;    // so'zning o'zi
                if (verb[j] ? (k & 4) == 0 && !viaTail : (k & 3) == 0) continue;
                if (bare && !verb[j] && UzMorph.IMPERATIVE_SUF.contains(first[j])) continue;
                if (i + chain[j].length() > MAX_LEN) continue;
                if (out.size() == n && count[j] < sc.get(n - 1)) continue;   // baribir kirmaydi
                if (!UzMorph.attaches(p, first[j])) continue;
                if (tail != null && (!verb[j] || (k & 4) == 0) && !UzMorph.chainAfter(chain[j], tail, verb[j])) continue;
                if (!verb[j]) {
                    boolean v = vowel(chain[j].charAt(0));
                    if ((k & 2) != 0 && !v) continue;                  // qişloğlar — yo'q
                    if ((k & 1) != 0 && v && (last == 'k' || last == 'q')) {
                        if (alt < 0) alt = alternates(p, dict) ? 1 : 0;
                        if (alt == 1) continue;                        // qişloqimiz — yo'q (qişloğimiz)
                    }
                }
                String w = p + chain[j];
                // Uzun o'zak o'zi qo'shimchali (telefonim, uyimiz): shakl qisqa o'zakdan qaraganda ham butun zanjir bo'lsin —
                // telefonim + gi yo'q (imgi jadvalda yo'q), uyimiz + ga bor (uyi + mizga). Ravishdosh/-moqda o'zak (kelib + di) —
                // tartib yuqorida chainAfter bilan tekshirilgan, qisqa o'zakdan (kel + ibdi) jadvalda bo'lishi shart emas
                // Qoldiq turi bilan (linguist T5): N qatori bo'lsa — o'tadi; faqat V qatori — eng chapdagi o'zak fe'l bo'lsagina
                // (taksi+gani = gan+i V, taksi fe'l emas — taksigani yo'q); -dir (nimadir + i/da) — ot zanjiri bo'lsa o'tadi
                if (i != s0 && (tail == null || !UzMorph.closing(tail))) {
                    String rem = w.substring(s0);
                    if (!remainderOk(rem, (kind[ns - 1] & 4) != 0)
                            && !(rem.startsWith("dir") && UzMorph.chainAfter(rem, key.substring(0, s0), false))) continue;
                }
                if (exclude != null && exclude.contains(w)) continue;
                offer(w, count[j], out, sc, n);
            }
        }
        return out;
    }

    /** rem jadvalda N qatori sifatida bormi, yoki (verbOk bo'lsa) V qatori sifatida (jadval zanjir, keyin tur bo'yicha tartiblangan). */
    private boolean remainderOk(String rem, boolean verbOk) {
        for (int e = lowerBound(rem); e < chain.length && chain[e].equals(rem); e++) if (!verb[e] || verbOk) return true;
        return false;
    }

    /** Eng yaxshi n ta ro'yxatiga qo'shish (takror — kattaroq ball qoladi). */
    private static void offer(String w, int score, List<String> top, List<Integer> sc, int n) {
        int old = top.indexOf(w);
        if (old >= 0) {
            if (sc.get(old) >= score) return;
            top.remove(old); sc.remove(old);
        }
        int pos = top.size();
        while (pos > 0 && better(w, score, top.get(pos - 1), sc.get(pos - 1))) pos--;
        if (pos >= n) return;
        top.add(pos, w); sc.add(pos, score);
        if (top.size() > n) { top.remove(n); sc.remove(n); }
    }

    private static boolean better(String a, int sa, String b, int sb) {
        if (sa != sb) return sa > sb;
        if (a.length() != b.length()) return a.length() < b.length();
        return a.compareTo(b) < 0;
    }

    /** Lug'atda yo'q, lekin to'g'ri tuzilgan: lug'atdagi o'zak + qo'shimchalar zanjiri (UzMorph.analyzable). */
    static boolean wellFormed(String key, UzMorph.Dict dict) {
        if (key == null || dict == null || key.length() < MIN_STEM_LEN || dict.freq(key) >= 0) return false;
        return UzMorph.analyzable(key, dict);
    }
}
