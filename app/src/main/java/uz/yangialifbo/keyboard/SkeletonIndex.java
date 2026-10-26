package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Apostrofsiz yozuvni tiklash uchun "skelet" indeksi (1.5.0 F1, D-039): togri → töğri, mano → maʼno, xayot → hayot,
 * Ўзбекча кандай → қандай. So'z skeleti — diakritika va apostrof farqisiz ko'rinishi (uz: ö→o ğ→g ş→s ç→c x→h, ' o'chadi;
 * uzc: ў→у қ→к ғ→г ҳ→х, ъ o'chadi). Yozilgan so'z skeleti lug'atdagi so'z skeletiga teng bo'lsa — o'sha so'z nomzod.
 * Faqat nomzod beradi; taklif qilish-qilmaslik qoidasi — Predictor.restorations (faqat taklif, D-013).
 *
 * Xotira: faqat int[] (lug'at indekslari skelet bo'yicha tartiblangan) — skelet String'lari saqlanmaydi, solishtirishda
 * lug'atning o'z harflaridan hisoblanadi. Indeksda faqat skeleti o'zidan farqli so'zlar (diakritikali, apostrofli, x li).
 * Android'siz — test qilinadi.
 */
final class SkeletonIndex {
    private final Suggester d;
    private final boolean uz;       // true — o'zbek lotin, false — Ўзбекча
    private final int[] order;      // lug'at indekslari, skelet bo'yicha (teng skeletlar — ixtiyoriy tartibda)
    final long buildMillis;         // o'lchov uchun (testlar va TESTING.md)

    private SkeletonIndex(Suggester d, boolean uz, int[] order, long buildMillis) {
        this.d = d; this.uz = uz; this.order = order; this.buildMillis = buildMillis;
    }

    /** Bitta harf skeleti; 0 — harf tushib qoladi (apostrof, ъ). */
    private static char skel(char c, boolean uz) {
        c = Suggester.norm(c);
        if (c == '\'') return 0;
        if (uz) {
            switch (c) {
                case 'ö': return 'o';
                case 'ğ': return 'g';
                case 'ş': return 's';
                case 'ç': return 'c';
                case 'x': return 'h';
                default: return c;
            }
        }
        switch (c) {
            case 'ў': return 'у';
            case 'қ': return 'к';
            case 'ғ': return 'г';
            case 'ҳ': return 'х';
            case 'ъ': return 0;
            default: return c;
        }
    }

    /** So'z skeleti (kichik harf). uz/uzc dan boshqa tilda — so'zning o'zi. */
    static String of(String key, String langId) {
        boolean u = "uz".equals(langId);
        if (!u && !"uzc".equals(langId)) return key;
        StringBuilder sb = new StringBuilder(key.length());
        for (int i = 0; i < key.length(); i++) {
            char s = skel(key.charAt(i), u);
            if (s != 0) sb.append(s);
        }
        return sb.toString();
    }

    /** Lug'atdan indeks quradi (fon oqimida, LanguagePack). uz/uzc dan boshqa til yoki bo'sh lug'at — null. */
    static SkeletonIndex build(Suggester d, String langId) {
        boolean u = "uz".equals(langId);
        if (d == null || d.size() == 0 || (!u && !"uzc".equals(langId))) return null;
        long t0 = System.nanoTime();
        int n = d.size();
        // Vaqtinchalik: skeleti o'zidan farqli so'zlar va ularning skeleti (qurilgach tashlanadi)
        final String[] sk = new String[n];
        Integer[] ids = new Integer[n];
        int m = 0;
        for (int i = 0; i < n; i++) {
            String key = d.keyAt(i), s = of(key, langId);
            if (s.equals(key) || s.isEmpty()) continue;
            sk[i] = s;
            ids[m++] = i;
        }
        Arrays.sort(ids, 0, m, new Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) { return sk[a].compareTo(sk[b]); }
        });
        int[] order = new int[m];
        for (int i = 0; i < m; i++) order[i] = ids[i];
        return new SkeletonIndex(d, u, order, (System.nanoTime() - t0) / 1000000);
    }

    /** Indeksdagi so'zlar soni. */
    int size() { return order.length; }

    /** Indeks xotirasi (bayt, taxminan): int[] + obyekt. */
    long memoryBytes() { return 16L + 4L * order.length; }

    /**
     * Indeksdagi j-so'z skeletini p bilan solishtirish: <0 kichik, 0 — skelet p bilan boshlanadi, >0 katta.
     * Skelet lug'at harflaridan shu yerda hisoblanadi (String yaratilmaydi).
     */
    private int cmp(int j, String p) {
        int w = order[j], len = d.lengthAt(w), k = 0;
        for (int i = 0; i < len && k < p.length(); i++) {
            char s = skel(d.normAt(w, i), uz);
            if (s == 0) continue;
            char y = p.charAt(k++);
            if (s != y) return s < y ? -1 : 1;
        }
        return k < p.length() ? -1 : 0;
    }

    /** j-so'z skeletining uzunligi. */
    private int skelLength(int j) {
        int w = order[j], len = d.lengthAt(w), k = 0;
        for (int i = 0; i < len; i++) if (skel(d.normAt(w, i), uz) != 0) k++;
        return k;
    }

    private int lowerBound(String p) {
        int lo = 0, hi = order.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (cmp(mid, p) < 0) lo = mid + 1; else hi = mid;
        }
        return lo;
    }

    /** Lug'atdagi so'z yozilgan kalit bilan boshlanadimi (oddiy to'ldirish — tiklash emas). */
    private boolean startsWith(int w, String key) {
        if (d.lengthAt(w) < key.length()) return false;
        for (int k = 0; k < key.length(); k++) if (d.normAt(w, k) != key.charAt(k)) return false;
        return true;
    }

    /** Tutuq belgisi (nomzodda bor, yozilganda tushib qolishi mumkin): ' (uz), ъ (uzc). */
    private static boolean tutuq(char c, boolean uz) { return c == '\'' || (!uz && c == 'ъ'); }

    /**
     * Yozilgan kalit nomzodning "buzilgan" shaklimi: har harf teng yoki nomzodda belgili, yozilganda belgisiz (ö/o, ğ/g,
     * ş/s, ç/c; uzc: ў/у, қ/к, ғ/г, ҳ/х), x/h ikki tomonga, nomzoddagi tutuq tushib qolishi mumkin. Ya'ni tiklash faqat
     * belgi QO'SHADI — yozilgan ş, ö yoki ' olib tashlanmaydi (şox ↛ soxta, şoli ↛ soliştirganda).
     * @param prefix true — nomzod uzunroq bo'lishi mumkin (to'ldirish)
     */
    static boolean restores(String typed, String cand, boolean uz, boolean prefix) {
        int i = 0, j = 0;
        while (i < typed.length()) {
            if (j >= cand.length()) return false;
            char t = typed.charAt(i), c = cand.charAt(j);
            if (t == c) { i++; j++; continue; }
            if (tutuq(c, uz)) { j++; continue; }
            boolean ok = uz
                    ? (c == 'ö' && t == 'o') || (c == 'ğ' && t == 'g') || (c == 'ş' && t == 's') || (c == 'ç' && t == 'c')
                      || (c == 'x' && t == 'h') || (c == 'h' && t == 'x')
                    : (c == 'ў' && t == 'у') || (c == 'қ' && t == 'к') || (c == 'ғ' && t == 'г') || (c == 'ҳ' && t == 'х');
            if (!ok) return false;
            i++;
            j++;
        }
        if (prefix) return true;
        while (j < cand.length() && tutuq(cand.charAt(j), uz)) j++;
        return j == cand.length();
    }

    /**
     * Skeleti yozilgan kalit skeletiga aynan teng so'zlar — chastota bo'yicha (faqat korpusda uchragan, f > 0);
     * kalitning o'zi kirmaydi.
     * @param typedKey norm ko'rinishdagi yozilgan so'z (PersonalWords.key)
     */
    List<String> exact(String typedKey, int n) {
        String p = of(typedKey, uz ? "uz" : "uzc");
        Top top = new Top(n);
        if (!p.isEmpty()) {
            for (int j = lowerBound(p); j < order.length && cmp(j, p) == 0; j++) {
                int w = order[j];
                if (!top.accepts(d.freqAt(w)) || skelLength(j) != p.length()) continue;
                String k = d.keyAt(w);
                if (restores(typedKey, k, uz, false)) top.add(k, d.freqAt(w), typedKey);
            }
            // x → h (xayot → hayot): to'g'ri shakl h li bo'lsa, uning skeleti o'zi — indeksda yo'q, lug'atdan olinadi
            if (uz && typedKey.indexOf('x') >= 0 && restores(typedKey, p, true, false)) top.add(p, d.freq(p), typedKey);
        }
        return top.list();
    }

    /**
     * To'ldirish: skeleti yozilgan kalit skeleti bilan boshlanadigan (undan uzunroq) so'zlar — chastota bo'yicha (f > 0).
     * Yozilgan kalitning o'zi bilan boshlanadigan so'zlar kirmaydi — ularni oddiy to'ldirish beradi.
     */
    List<String> prefix(String typedKey, int n) {
        String p = of(typedKey, uz ? "uz" : "uzc");
        Top top = new Top(n);
        if (!p.isEmpty()) {
            for (int j = lowerBound(p); j < order.length && cmp(j, p) == 0; j++) {
                int w = order[j];
                if (!top.accepts(d.freqAt(w)) || startsWith(w, typedKey) || skelLength(j) <= p.length()) continue;
                String k = d.keyAt(w);
                if (restores(typedKey, k, uz, true)) top.add(k, d.freqAt(w), typedKey);
            }
            if (uz && typedKey.indexOf('x') >= 0 && restores(typedKey, p, true, true))
                for (String s : d.suggest(p, n)) {
                    String k = PersonalWords.key(s);
                    if (restores(typedKey, k, true, true)) top.add(k, d.freq(k), typedKey);
                }
        }
        return top.list();
    }

    /** Eng ko'p ishlatiladigan n ta kalit (takrorsiz). */
    private static final class Top {
        final String[] keys;
        final int[] fs;
        int size;

        Top(int n) { keys = new String[Math.max(n, 0)]; fs = new int[Math.max(n, 0)]; }

        /** Shu chastotali so'z ro'yxatga kira oladimi (kirmasa — String yaratilmaydi). */
        boolean accepts(int f) { return f > 0 && keys.length > 0 && (size < keys.length || f > fs[size - 1]); }

        void add(String key, int f, String exclude) {
            if (f <= 0 || keys.length == 0 || key.equals(exclude)) return;
            for (int i = 0; i < size; i++) if (keys[i].equals(key)) return;
            int j;
            if (size < keys.length) j = size++;
            else if (f > fs[size - 1]) j = size - 1;
            else return;
            keys[j] = key;
            fs[j] = f;
            while (j > 0 && fs[j] > fs[j - 1]) {
                String tk = keys[j]; keys[j] = keys[j - 1]; keys[j - 1] = tk;
                int tf = fs[j]; fs[j] = fs[j - 1]; fs[j - 1] = tf;
                j--;
            }
        }

        List<String> list() {
            List<String> out = new ArrayList<>(size);
            for (int i = 0; i < size; i++) out.add(keys[i]);
            return out;
        }
    }
}
