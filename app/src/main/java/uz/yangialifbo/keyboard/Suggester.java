package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * So'z takliflari — har til uchun bitta lug'at (assets/<til>_words.txt, LanguagePack yuklaydi),
 * internet ishlatilmaydi. Foydalanuvchi yozgan so'zlar lug'atga qo'shilmaydi va saqlanmaydi.
 *
 * Xotirani tejash uchun barcha so'zlar bitta char[] massivda saqlanadi.
 * Fayl formati: "so'z<TAB>chastota", norm() ko'rinishi (kichik harf, ё → е) bo'yicha alifbo tartibida.
 */
public final class Suggester {
    private char[] data = new char[0];
    private int[] start = new int[0];   // i-so'z data[start[i] .. start[i+1])
    private int[] freq = new int[0];
    private int count;

    public static Suggester load(InputStream in) throws IOException {
        Suggester s = new Suggester();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"), 1 << 16);
        char[] d = new char[1 << 20];
        int[] st = new int[1 << 17], fr = new int[1 << 17];
        int n = 0, pos = 0;
        String line;
        while ((line = r.readLine()) != null) {
            int tab = line.indexOf('\t');
            if (tab <= 0) continue;
            if (n + 2 > st.length) { st = grow(st); fr = grow(fr); }
            while (pos + tab > d.length) { char[] nd = new char[d.length * 2]; System.arraycopy(d, 0, nd, 0, pos); d = nd; }
            line.getChars(0, tab, d, pos);
            st[n] = pos;
            int f = 0;
            for (int i = tab + 1; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c >= '0' && c <= '9') f = f * 10 + (c - '0');
            }
            fr[n] = f;
            pos += tab;
            n++;
        }
        st[n] = pos;
        s.data = d; s.start = st; s.freq = fr; s.count = n;
        s.index();
        return s;
    }

    // Ikki harfli bosh indeksi (1.9.0 F1 tezligi): (norm c0, norm c1) → so'zlar oralig'i [lo, hi) — find binar qidiruvni shu
    // oraliqda boshlaydi (butun lug'atdagi dastlabki ~8 qadam va ularning keşdan tashqari xotira o'qishlari yo'q). Ochiq adreslash.
    private int[] pairKey, pairLo, pairHi;      // null — indeks yo'q (tartib buzilgan lug'at): find butun lug'atdan qidiradi

    private void index() {
        int pairs = 0, prev = -1;
        for (int i = 0; i < count; i++) {
            int p = pairAt(i);
            if (p >= 0 && p != prev) pairs++;
            prev = p;
        }
        int cap = 16;
        while (cap < pairs * 2) cap <<= 1;
        int[] k = new int[cap], lo = new int[cap], hi = new int[cap];
        java.util.Arrays.fill(k, -1);
        prev = -1;
        int slot = -1;
        for (int i = 0; i < count; i++) {
            int p = pairAt(i);
            if (p < 0) { prev = -1; continue; }
            if (p != prev) {
                slot = slot(k, p);
                if (k[slot] == p) { pairKey = null; return; }      // shu bosh ikkinchi marta — lug'at tartibida emas
                k[slot] = p; lo[slot] = i;
            }
            hi[slot] = i + 1;
            prev = p;
        }
        pairKey = k; pairLo = lo; pairHi = hi;
    }

    /** i-so'zning birinchi ikki harfi (norm) bitta int'da; so'z 1 harfli bo'lsa −1. */
    private int pairAt(int i) {
        int a = start[i];
        if (start[i + 1] - a < 2) return -1;
        return (norm(data[a]) << 16) | norm(data[a + 1]);
    }

    private static int slot(int[] k, int p) {
        int m = k.length - 1, h = (p * 0x9E3779B1) >>> 7 & m;
        while (k[h] != -1 && k[h] != p) h = (h + 1) & m;
        return h;
    }

    /** Faqat chastotasi ≥ minFreq so'zlar (tartib saqlanadi) — kichik nusxa: MorphFix o'zak boshlarini shundan tez qidiradi. */
    Suggester subset(int minFreq) {
        int n = 0, len = 0;
        for (int i = 0; i < count; i++) if (freq[i] >= minFreq) { n++; len += start[i + 1] - start[i]; }
        Suggester s = new Suggester();
        s.data = new char[len];
        s.start = new int[n + 1];
        s.freq = new int[n];
        int k = 0, pos = 0;
        for (int i = 0; i < count; i++) {
            if (freq[i] < minFreq) continue;
            int l = start[i + 1] - start[i];
            System.arraycopy(data, start[i], s.data, pos, l);
            s.start[k] = pos;
            s.freq[k++] = freq[i];
            pos += l;
        }
        s.start[n] = pos;
        s.count = n;
        s.index();
        return s;
    }

    private static int[] grow(int[] a) { int[] b = new int[a.length * 2]; System.arraycopy(a, 0, b, 0, a.length); return b; }

    public int size() { return count; }

    /**
     * Qidiruv ko'rinishi: apostrofning barcha turlari → ', kichik harf, ё → е (ruscha "еще" lug'atdagi "ещё" ni topsin;
     * ko'rinishda ё saqlanadi — form()).
     */
    static char norm(char c) {
        if (c == '`' || c == '‘' || c == '’' || c == 'ʻ' || c == 'ʼ') return '\'';
        if (c == 'ё' || c == 'Ё') return 'е';
        return Character.toLowerCase(c);
    }

    /** i-so'z va prefiksni solishtirish: <0 so'z kichik, 0 so'z prefiks bilan boshlanadi, >0 katta. */
    private int comparePrefix(int i, String p) {
        int a = start[i], b = start[i + 1], len = b - a;
        for (int k = 0; k < p.length(); k++) {
            if (k >= len) return -1;
            char x = data[a + k], y = p.charAt(k);
            if (x < 'a' || x > 'z') x = norm(x);          // kichik lotin harfi norm() da o'zgarmaydi — tezroq yo'l
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }

    /**
     * Prefiks bilan boshlanadigan eng ko'p ishlatiladigan so'zlar.
     * @param typed foydalanuvchi yozgan so'z boshi (kamida 1 harf)
     * @return n tagacha so'z (yozilgan harflarning katta-kichikligi saqlanadi)
     */
    public String[] suggest(String typed, int n) {
        if (typed == null || typed.isEmpty() || count == 0) return new String[0];
        StringBuilder pb = new StringBuilder(typed.length());
        for (int i = 0; i < typed.length(); i++) pb.append(norm(typed.charAt(i)));
        String p = pb.toString();

        // birinchi mos keladigan so'z (lower bound)
        int lo = 0, hi = count;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (comparePrefix(mid, p) < 0) lo = mid + 1; else hi = mid;
        }
        int[] best = new int[n];
        int found = 0;
        int limit = Math.min(count, lo + 40000);
        for (int i = lo; i < limit && comparePrefix(i, p) == 0; i++) {
            int len = start[i + 1] - start[i];
            if (len == p.length()) continue;             // aynan yozilgan so'zni taklif qilmaymiz
            // tartib: chastota bo'yicha kamayish, teng bo'lsa — qisqasi oldin
            int j;
            if (found < n) j = found++;
            else if (better(i, best[n - 1])) j = n - 1;
            else continue;
            best[j] = i;
            while (j > 0 && better(best[j], best[j - 1])) { int t = best[j]; best[j] = best[j - 1]; best[j - 1] = t; j--; }
        }
        String[] out = new String[found];
        for (int k = 0; k < found; k++) out[k] = matchCase(word(best[k]), typed);
        return out;
    }

    /** Lug'atdagi ko'rinishi (masalan "toşkent" -> "Toşkent"). Bo'lmasa — null. */
    public String form(String key) {
        int i = find(key);
        return i < 0 ? null : word(i);
    }

    /** Lug'atda aynan shu so'z bormi (kichik harf, yangi alifbo, ' apostrof). */
    public boolean contains(String key) { return find(key) >= 0; }

    /** So'zning chastotasi (lug'atda yo'q bo'lsa -1). */
    public int freq(String key) {
        int i = find(key);
        return i < 0 ? -1 : freq[i];
    }

    /** Shu so'z boshi bilan boshlanadigan uzunroq so'zlarning eng katta chastotasi (yo'q bo'lsa 0). */
    public int maxContinuationFreq(String key) {
        if (key == null || key.isEmpty() || count == 0) return 0;
        int lo = lowerBound(key), limit = Math.min(count, lo + 40000), best = 0;
        for (int i = lo; i < limit && comparePrefix(i, key) == 0; i++)
            if (start[i + 1] - start[i] > key.length() && freq[i] > best) best = freq[i];
        return best;
    }

    /** Lug'atda shu so'z boshi bilan boshlanadigan, kamida minFreq chastotali uzunroq so'z bormi. */
    public boolean hasContinuation(String key, int minFreq) {
        if (key == null || key.isEmpty() || count == 0) return false;
        int lo = lowerBound(key), limit = Math.min(count, lo + 40000);
        for (int i = lo; i < limit && comparePrefix(i, key) == 0; i++)
            if (start[i + 1] - start[i] > key.length() && freq[i] >= minFreq) return true;
        return false;
    }

    /** Lug'atda shu so'z boshining o'zi yoki u bilan boshlanadigan, kamida minFreq chastotali so'z bormi (bitta qidiruv; MorphFix). */
    public boolean hasPrefixFreq(String key, int minFreq) {
        if (key == null || key.isEmpty() || count == 0) return false;
        int lo = lowerBound(key), limit = Math.min(count, lo + 40000);
        for (int i = lo; i < limit && comparePrefix(i, key) == 0; i++) if (freq[i] >= minFreq) return true;
        return false;
    }

    /**
     * key bilan boshlanadigan, undan uzunroq va kamida minFreq chastotali so'zlarning key dan keyingi harflari (takrorsiz; norm
     * ko'rinishda). Bitta qidiruv + oraliqni aylanish — MorphFix bir bosh uchun 30 ta "key + harf" so'rovi o'rniga.
     */
    public String nextLetters(String key, int minFreq) {
        StringBuilder sb = new StringBuilder();
        if (key == null || count == 0) return "";
        int n = key.length(), lo = key.isEmpty() ? 0 : lowerBound(key), limit = Math.min(count, lo + 40000);
        for (int i = lo; i < limit && comparePrefix(i, key) == 0; i++) {
            if (freq[i] < minFreq || start[i + 1] - start[i] <= n) continue;
            char c = norm(data[start[i] + n]);
            if (sb.indexOf(String.valueOf(c)) < 0) sb.append(c);
        }
        return sb.toString();
    }

    /** Butun lug'at oralig'i (narrow uchun boshlang'ich: bo'sh bosh). */
    long range() { return count; }

    /**
     * Bosh oralig'ini bitta harfga uzaytirish (1.9.0 F1, MorphFix tezligi): r — d harfli bir xil bosh bilan boshlanadigan so'zlar
     * oralig'i [lo, hi) ((lo << 32) | hi); natija — ulardan d-harfi (norm) ch bo'lganlari. Lug'at norm() tartibida bo'lgani uchun
     * ikki binar qidiruv (oraliq ichida) — har bosh uchun butun lug'atdan lowerBound qilinmaydi. Bo'sh oraliq — lo ≥ hi.
     */
    long narrow(long r, int d, char ch) {
        int lo = (int) (r >>> 32), hi = (int) r, a = lo, b = hi;
        while (a < b) { int mid = (a + b) >>> 1; if (charAt(mid, d) < ch) a = mid + 1; else b = mid; }
        int e = a;
        b = hi;
        while (e < b) { int mid = (e + b) >>> 1; if (charAt(mid, d) <= ch) e = mid + 1; else b = mid; }
        return ((long) a << 32) | e;
    }

    /** narrow natijasi: bosh (uzunligi len) lug'atda so'zning o'zi bo'lsa — uning chastotasi, aks holda −1 (find bilan bir xil). */
    int exact(long r, int len) {
        int lo = (int) (r >>> 32), hi = (int) r;
        return lo < hi && start[lo + 1] - start[lo] == len ? freq[lo] : -1;
    }

    /** i-so'zning d-harfi (norm), so'z qisqa bo'lsa −1 (bosh bir xil bo'lgan oraliqda qisqasi birinchi turadi). */
    private int charAt(int i, int d) {
        int a = start[i];
        if (start[i + 1] - a <= d) return -1;
        char x = data[a + d];
        if (x < 'a' || x > 'z') x = norm(x);
        return x;
    }

    private int lowerBound(String key) {
        int lo = 0, hi = count;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (comparePrefix(mid, key) < 0) lo = mid + 1; else hi = mid;
        }
        return lo;
    }

    /**
     * Lug'at norm() tartibida (sorted() — MorphFixTest har til faylini tekshiradi): so'zning o'zi shu bosh bilan boshlanadigan
     * so'zlarning birinchisi — faqat lowerBound o'rni tekshiriladi (1.9.0 F1: ilgari yo'q so'z uchun butun "kit…" oralig'i
     * aylanardi — MorphFix yuzlab shunday so'rov beradi).
     */
    private int find(String key) {
        if (key == null || key.isEmpty() || count == 0) return -1;
        int lo = 0, hi = count, from = 0, p = key.length() >= 2 ? (key.charAt(0) << 16) | key.charAt(1) : -1;
        if (p >= 0 && pairKey != null) {               // so'z faqat o'z ikki harfli boshi oralig'ida bo'lishi mumkin
            int s = slot(pairKey, p);
            if (pairKey[s] != p) return -1;
            lo = pairLo[s]; hi = pairHi[s];
            from = 2;                                   // oraliqdagi barcha so'zlar shu ikki harf bilan boshlanadi
        }
        int end = hi;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (comparePrefix(mid, key, from) < 0) lo = mid + 1; else hi = mid;
        }
        int i = lo;                                     // oraliq tashqarisidagi so'z (boshqa ikki harf) — topilmadi
        return i < end && start[i + 1] - start[i] == key.length() && comparePrefix(i, key, from) == 0 ? i : -1;
    }

    /** comparePrefix, birinchi from harfi teng ekani ma'lum bo'lganda (so'z kamida from harfli). */
    private int comparePrefix(int i, String p, int from) {
        int a = start[i], len = start[i + 1] - a;
        for (int k = from; k < p.length(); k++) {
            if (k >= len) return -1;
            char x = data[a + k], y = p.charAt(k);
            if (x < 'a' || x > 'z') x = norm(x);
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }

    /** Lug'at norm() ko'rinishi bo'yicha qat'iy o'sish tartibidami (find shunga tayanadi). */
    boolean sorted() {
        for (int i = 0; i + 1 < count; i++) {
            int a = start[i], la = start[i + 1] - a, b = start[i + 1], lb = start[i + 2] - b, c = 0;
            for (int k = 0; k < Math.min(la, lb) && c == 0; k++) c = Character.compare(norm(data[a + k]), norm(data[b + k]));
            if (c > 0 || (c == 0 && la >= lb)) return false;
        }
        return true;
    }

    private boolean better(int a, int b) {
        if (freq[a] != freq[b]) return freq[a] > freq[b];
        return (start[a + 1] - start[a]) < (start[b + 1] - start[b]);
    }

    private String word(int i) { return new String(data, start[i], start[i + 1] - start[i]); }

    /** "Şa" -> "Şahar", "ŞA" -> "ŞAHAR", "şa" -> "şahar" (atoqli otlar lug'atdagidek bosh harf bilan qoladi). */
    static String matchCase(String w, String typed) {
        if (typed.length() > 1 && typed.equals(typed.toUpperCase(java.util.Locale.ROOT))
                && !typed.equals(typed.toLowerCase(java.util.Locale.ROOT)))
            return w.toUpperCase(java.util.Locale.ROOT);
        if (Character.isUpperCase(typed.charAt(0)))
            return Character.toUpperCase(w.charAt(0)) + w.substring(1);
        return w;
    }

    /** So'z boshi va oxiridagi apostroflarni olib tashlaydi ("salom'" -> "salom"). */
    public static String trimApostrophes(String w) {
        int a = 0, b = w.length();
        while (a < b && norm(w.charAt(a)) == '\'') a++;
        while (b > a && norm(w.charAt(b - 1)) == '\'') b--;
        return w.substring(a, b);
    }

    /** Matn oxiridagi (kursordan oldingi) so'z boshini ajratib oladi. Bo'sh bo'lsa — "". */
    public static String currentWord(CharSequence before) {
        if (before == null) return "";
        int i = before.length();
        while (i > 0) {
            char c = before.charAt(i - 1);
            if (Character.isLetter(c) || norm(c) == '\'') i--; else break;
        }
        // so'z apostrof bilan boshlanmaydi
        while (i < before.length() && norm(before.charAt(i)) == '\'') i++;
        return before.subSequence(i, before.length()).toString();
    }

    // ---------- skelet indeksi uchun (SkeletonIndex, F1) — indeks bo'yicha o'qish ----------
    /** i-so'zning qidiruv ko'rinishi (norm: kichik harf, ' apostrof, ё → е). */
    String keyAt(int i) {
        StringBuilder sb = new StringBuilder(start[i + 1] - start[i]);
        for (int k = start[i]; k < start[i + 1]; k++) sb.append(norm(data[k]));
        return sb.toString();
    }

    /** i-so'zning chastotasi (0 — faqat imlo lug'atidan). */
    int freqAt(int i) { return freq[i]; }

    /** i-so'zning uzunligi va k-harfi (norm) — String yaratmasdan solishtirish uchun. */
    int lengthAt(int i) { return start[i + 1] - start[i]; }

    char normAt(int i, int k) { return norm(data[start[i] + k]); }

    /** i-so'zning ko'rinish shakli (lug'atdagidek: atoqli ot bosh harf bilan). */
    String wordAt(int i) { return word(i); }

    /**
     * 2.0 F2 (surib yoziş): chastotasi eng katta ≤ n so'z indeksi, chastota kamayishi tartibida (teng — qisqasi oldin, keyin
     * lug'at tartibi). Chastotasi 0 (faqat imlo lug'atidan) so'zlar kirmaydi.
     */
    int[] topByFreq(int n) {
        int pos = 0;
        for (int i = 0; i < count; i++) if (freq[i] > 0) pos++;
        long[] keys = new long[pos];
        pos = 0;
        for (int i = 0; i < count; i++) {
            if (freq[i] <= 0) continue;
            int len = Math.min(start[i + 1] - start[i], 255);
            // kamayish: −freq, keyin uzunlik, keyin indeks — bitta long'da (freq < 2^31, indeks < 2^24)
            keys[pos++] = ((long) (Integer.MAX_VALUE - freq[i]) << 32) | ((long) len << 24) | i;
        }
        java.util.Arrays.sort(keys);
        int m = Math.min(n, pos);
        int[] out = new int[m];
        for (int k = 0; k < m; k++) out[k] = (int) (keys[k] & 0xFFFFFF);
        return out;
    }

    private volatile long totalFreq = -1;

    /** Barcha so'zlar chastotasi yig'indisi (unigram maxraji — ContextRanker). Birinchi chaqiruvda hisoblanadi. */
    public long totalFreq() {
        long t = totalFreq;
        if (t < 0) {
            t = 0;
            for (int i = 0; i < count; i++) t += freq[i];
            totalFreq = t;
        }
        return t;
    }
}
