package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Noto'g'ri joylashuvda yozilgan so'z (1.6.0 F2): o'tish unutilib, rus so'zi o'zbek lotin klaviaturasida yozildi —
 * `ghbdtn` → привет, yoki aksincha `ыфдщь` → salom. Faqat TAKLIF (D-013): so'z o'zi almashmaydi.
 * Faqat boshqa yozuvdagi til (lotin uz/en ↔ kirill ru/uzc) — bir yozuvdagi juftda harflar o'zi ko'rinib turadi.
 *
 * Moslash tugma joyi bo'yicha (qator, indeks) — Layouts dagi haqiqiy joylashuvlardan, qo'lda jadval yo'q: uz `zxcvbnmç` ↔
 * ru `ячсмитьбю`, pastki qatordagi tutuq ' ↔ ъ. Boshqa joylashuvda yetmaydigan harf (uz'dan э, ю, ҳ) bo'lsa — so'z o'tkaziladi.
 * O'zbek lotinda klaviatura sh/ch/o'/g' ni almashtiradi (Engine), shuning uchun ş → {ş, sh}, ç → {ç, ch}, ö → {ö, o'},
 * ğ → {ğ, g'} ikkala yo'l ham sinab ko'riladi.
 *
 * Boshqa tilning to'liq lug'ati yuklanmaydi (D-026): Words — eng ko'p ishlatiladigan 15 000 so'zning 64-bit xeshlari
 * (assets/swap_<til>.txt, tools/build_swap_words.py). Hech narsa saqlanmaydi va o'rganilmaydi. Android'siz — test qilinadi.
 */
final class LayoutSwap {
    private LayoutSwap() {}

    static final int MIN_LETTERS = 3, MAX_CANDIDATES = 8;
    /** 3 harfli tiklash uchun eng katta chastota darajasi (0 — eng ko'p ishlatiladigan). */
    static final int SHORT_MAX_TIER = 2;
    /** O'zak + qo'shimcha bilan tanish (faqat o'zbek lotin) — kamida shuncha harfli so'zda. */
    static final int MIN_MORPH = 5;

    /** Faol til lug'ati: yozilgan so'z shu tilda ma'lummi (lug'at yoki foydalanuvchi ≥ 2 marta yozgan), davomi bormi. */
    interface Known {
        boolean known(String canonical);
        boolean hasContinuation(String canonical);
    }

    // ---------- joylashuvlar (Layouts dan) ----------
    /** Har til uchun harf tugmalari: [qator][indeks] (raqamlar qatorisiz). Pastki qatorda — tutuq/ъ va ş. */
    private static final char[][][] GRID = new char[Lang.ALL.length][][];

    static {
        for (int i = 0; i < Lang.ALL.length; i++) GRID[i] = grid(layout(Lang.ALL[i].id));
    }

    private static Layouts.Layout layout(String id) {
        if ("uzc".equals(id)) return Layouts.uzbekCyrillic(false);
        if ("ru".equals(id)) return Layouts.russian(false);
        if ("en".equals(id)) return Layouts.english(false);
        return Layouts.uzbek(false);
    }

    /** Tugmalardan faqat bitta harf yoki apostrof chiqaradiganlari (Shift, ⌫, vergul, nuqta, bo'sh joy — yo'q). */
    static char[][] grid(Layouts.Layout l) {
        char[][] g = new char[l.rows.size()][];
        for (int r = 0; r < g.length; r++) {
            StringBuilder sb = new StringBuilder();
            for (Layouts.Key k : l.rows.get(r)) {
                if (k.code != Layouts.CHAR || k.text == null || k.text.length() != 1) continue;
                char c = k.text.charAt(0);
                if (Character.isLetter(c) || Engine.isApostrophe(c)) sb.append(Suggester.norm(c));
            }
            g[r] = sb.toString().toCharArray();
        }
        return g;
    }

    private static int index(Lang l) {
        for (int i = 0; i < Lang.ALL.length; i++) if (Lang.ALL[i] == l) return i;
        return -1;
    }

    /** Joylashuv harf qatorlari (test uchun: Lang.rows bilan bir xil bo'lishi kerak). */
    static String row(Lang l, int r) {
        char[][] g = GRID[index(l)];
        return r < g.length ? new String(g[r]) : "";
    }

    /** from joylashuvidagi c tugmasi o'rnida to joylashuvida nima turadi; yo'q bo'lsa 0. */
    static char map(char c, Lang from, Lang to) {
        char[][] a = GRID[index(from)], b = GRID[index(to)];
        for (int r = 0; r < a.length; r++)
            for (int i = 0; i < a[r].length; i++)
                if (a[r][i] == c) return r < b.length && i < b[r].length ? b[r][i] : 0;
        return 0;
    }

    private static boolean cyrillic(Lang l) {
        return Character.UnicodeBlock.of(l.rows[0].charAt(0)) == Character.UnicodeBlock.CYRILLIC;
    }

    /** Ikki til turli yozuvdami (uz–ru, en–uzc: ha; uz–en, ru–uzc: yo'q). */
    static boolean crossScript(Lang a, Lang b) {
        return a != null && b != null && cyrillic(a) != cyrillic(b);
    }

    /** O'zbek lotin klaviaturasi ikki tugmadan yasagan harf: ş → "sh" va h.k.; boshqalar — null. */
    private static String expansion(char c) {
        switch (c) {
            case 'ş': return "sh";
            case 'ç': return "ch";
            case 'ö': return "o'";
            case 'ğ': return "g'";
        }
        return null;
    }

    // ---------- nomzodlar ----------
    /**
     * Yozilgan so'zning to joylashuvidagi ko'rinishlari (to.canonical; takrorsiz, ko'pi bilan max ta, har biri ≥ MIN_LETTERS harf).
     * Avval tugmaning o'zi, keyin ikki tugmali yo'l (ç → б, keyin ç → ср). Moslanmaydigan belgi bo'lsa — bo'sh.
     */
    static List<String> candidates(String typed, Lang from, Lang to, int max) {
        List<String> out = new ArrayList<>();
        if (typed == null || typed.isEmpty() || from == null || to == null || from == to || max <= 0) return out;
        StringBuilder t = new StringBuilder(typed.length());
        for (int i = 0; i < typed.length(); i++) t.append(Suggester.norm(typed.charAt(i)));
        walk(t, 0, new StringBuilder(), from, to, out, max);
        return out;
    }

    private static void walk(CharSequence t, int i, StringBuilder sb, Lang from, Lang to, List<String> out, int max) {
        if (out.size() >= max) return;
        if (i == t.length()) {
            String s = to.canonical(sb.toString());
            int letters = 0;
            for (int k = 0; k < s.length(); k++) if (Character.isLetter(s.charAt(k))) letters++;
            if (letters >= MIN_LETTERS && !out.contains(s)) out.add(s);
            return;
        }
        char c = t.charAt(i);
        int len = sb.length();
        char m = map(c, from, to);
        if (m != 0) {
            sb.append(m);
            walk(t, i + 1, sb, from, to, out, max);
            sb.setLength(len);
        }
        String e = expansion(c);
        if (e != null) {
            char m1 = map(e.charAt(0), from, to), m2 = map(e.charAt(1), from, to);
            if (m1 != 0 && m2 != 0) {
                sb.append(m1).append(m2);
                walk(t, i + 1, sb, from, to, out, max);
                sb.setLength(len);
            }
        }
    }

    // ---------- qaror ----------
    /**
     * null — taklif yo'q; aks holda ko'rsatiladigan shakl. Ishga tushmaydi: < 3 harf, raqamli so'z, KATTA HARFLI qisqartma (PDF),
     * faol tilda ma'lum so'z yoki uning boshi (fromDict), bir yozuvdagi juft. Bir nechta nomzod topilsa — eng ko'p ishlatiladigani.
     * Bosh harf: yozilganiga (Ghbdtn → Привет) yoki ro'yxatdagi shaklga (ещырлуте → Toşkent) qarab.
     */
    static String decide(String typed, Lang from, Lang to, Words toWords, Known fromDict) {
        if (typed == null || toWords == null || !crossScript(from, to)) return null;
        String w = Suggester.trimApostrophes(typed);
        if (w.isEmpty()) return null;
        int letters = 0;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (Character.isDigit(c)) return null;
            if (Character.isLetter(c)) letters++;
        }
        if (letters >= 2 && w.equals(w.toUpperCase(Locale.ROOT)) && !w.equals(w.toLowerCase(Locale.ROOT))) return null;
        String key = from.canonical(w);
        if (fromDict != null && (fromDict.known(key) || fromDict.hasContinuation(key))) return null;
        String best = null;
        int bestTier = Integer.MAX_VALUE;
        for (String c : candidates(w, from, to, MAX_CANDIDATES)) {
            int tier = toWords.tier(c);
            // O'zbek lotin — agglyutinativ: ro'yxatda yo'q shakl o'zak (ro'yxatda) + qo'shimchalar bo'lsa ham (UzMorph), keyin turadi
            if (tier < 0 && to == Lang.UZ && c.length() >= MIN_MORPH && UzMorph.analyzable(c, toWords.asDict())) tier = 10;
            if (tier >= 0 && tier < bestTier) { best = c; bestTier = tier; }
        }
        if (best == null) return null;
        // 3 harfli natija faqat juda ko'p ishlatiladigan so'z bo'lsa (что, как, где) — opechatkadan yolg'on almashtirish
        // bo'lmasin (nez → туя, çvn → Бмт; linguist: daraja ≤ 2)
        if (best.length() <= 3 && bestTier > SHORT_MAX_TIER) return null;
        boolean cap = Character.isUpperCase(w.charAt(0)) || toWords.capitalized(best);
        return cap ? best.substring(0, 1).toUpperCase(Locale.ROOT) + best.substring(1) : best;
    }

    // ---------- boshqa tilning so'zlari ----------
    /**
     * Tartiblangan long[]: yuqori 59 bit — FNV-1a 64 (canonical, UTF-16 kod birliklari), keyingi 4 bit — chastota darajasi
     * (0 — eng ko'p ishlatiladigan), eng kichik bit — "bosh harfli shakl". 15 000 so'z ≈ 120 KB.
     */
    static final class Words {
        private static final long LOW = 31L;
        private final long[] keys;

        private Words(long[] keys) { this.keys = keys; }

        /** assets/swap_<til>.txt (front coding: "<umumiy prefiks><qolgan qism><daraja 0-9 | A-J — bosh harfli>"). */
        static Words load(InputStream in) throws IOException {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"), 1 << 14);
            long[] k = new long[16384];
            int n = 0;
            StringBuilder prev = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                if (line.length() < 2 || line.charAt(0) == '#') continue;
                int i = 0, pfx = 0;
                while (i < line.length() && line.charAt(i) >= '0' && line.charAt(i) <= '9') pfx = pfx * 10 + (line.charAt(i++) - '0');
                char flag = line.charAt(line.length() - 1);
                boolean cap = flag >= 'A' && flag <= 'J';
                int tier = cap ? flag - 'A' : flag - '0';
                if (tier < 0 || tier > 9 || pfx > prev.length() || i > line.length() - 1) continue;
                prev.setLength(pfx);
                prev.append(line, i, line.length() - 1);
                if (n == k.length) k = Arrays.copyOf(k, n * 2);
                k[n++] = base(prev) | ((long) tier << 1) | (cap ? 1 : 0);
            }
            k = Arrays.copyOf(k, n);
            Arrays.sort(k);
            return new Words(k);
        }

        /** FNV-1a 64, kichik 5 bit tozalangan. */
        static long base(CharSequence s) {
            long h = 0xcbf29ce484222325L;
            for (int i = 0; i < s.length(); i++) { h ^= s.charAt(i); h *= 0x100000001b3L; }
            return h & ~LOW;
        }

        private int find(String canonical) {
            if (canonical == null || canonical.isEmpty()) return -1;
            long b = base(canonical);
            int lo = 0, hi = keys.length;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (keys[mid] < b) lo = mid + 1; else hi = mid;
            }
            return lo < keys.length && (keys[lo] & ~LOW) == b ? lo : -1;
        }

        boolean contains(String canonical) { return find(canonical) >= 0; }

        boolean capitalized(String canonical) {
            int i = find(canonical);
            return i >= 0 && (keys[i] & 1) != 0;
        }

        /** Chastota darajasi 0..9 (0 — eng ko'p ishlatiladigan 10%); yo'q bo'lsa -1. */
        int tier(String canonical) {
            int i = find(canonical);
            return i < 0 ? -1 : (int) ((keys[i] >>> 1) & 15);
        }

        int size() { return keys.length; }

        private UzMorph.Dict dict;

        /** UzMorph uchun: ro'yxatdagi so'z — chastota 1, yo'q — −1. */
        UzMorph.Dict asDict() {
            if (dict == null) dict = new UzMorph.Dict() {
                @Override public int freq(String key) { return contains(key) ? 1 : -1; }
            };
            return dict;
        }

        /** Turli xeshlar soni (test: to'qnashuv yo'qligi — size() bilan teng). */
        int distinct() {
            int d = 0;
            for (int i = 0; i < keys.length; i++) if (i == 0 || (keys[i] & ~LOW) != (keys[i - 1] & ~LOW)) d++;
            return d;
        }

        long memoryBytes() { return 16 + 8L * keys.length; }
    }
}
