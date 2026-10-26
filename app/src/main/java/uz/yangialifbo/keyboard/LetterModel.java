package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Harf modeli (1.5.0 F2): P(harf | so'zdagi oldingi 1–4 harf), "^" — so'z boshi. Faqat APK ichidagi statik jadval
 * (assets/<til>_letters.txt, tools/build_letter_lm.py — lug'atdan); foydalanuvchi matni bilan o'qitilmaydi va hech narsa saqlamaydi.
 * TouchDecoder ikki tugma chegarasidagi bosishni shu ehtimol bilan hal qiladi. Android'siz — test qilinadi.
 *
 * Silliqlash: uzun kontekst → qisqasi → … → unigram aralashmasi (sodda interpolyatsiya): p = (1−γ)·q_kontekst + γ·p_quyi.
 * Kontekst jadvalda yo'q bo'lsa — o'tkazib yuboriladi (qisqaroq kontekst ishlaydi).
 *
 * Xotira ixcham (≈ 100 KB): kontekst — bitta long kod (har belgi 6 bit), tartiblangan long[] da ikkilik qidiruv;
 * ulushlar — bitta float[] va harf indekslari byte[] da (siyrak: faqat faylda bor harflar).
 */
final class LetterModel {
    /** Quyi darajaga beriladigan ulush: kontekstda ko'rilmagan harf ham butunlay nol bo'lmasin. */
    static final float GAMMA = 0.08f;
    /** Natijadagi eng kichik ehtimol (log 0 bo'lmasin), keyin qayta normallanadi. */
    static final float FLOOR = 1e-5f;
    /** Eng uzun kontekst — oldingi 4 belgi (faylda faqat foydali uzun kontekstlar, qolgani qisqasiga tushadi). */
    static final int ORDER = 4;

    private static final int START = 1, UNI = 2, FIRST = 3, MAX_CHARS = 60;   // kod: ^ = 1, _ = 2, harflar 3…

    private String chars = "";              // fayldagi barcha harflar (model alifbosi)
    private long[] keys = new long[0];      // tartiblangan kontekst kodlari
    private int[] start = new int[1];       // i-kontekst yozuvlari: [start[i], start[i+1])
    private byte[] ech = new byte[0];       // yozuv harfi (chars indeksi)
    private float[] ep = new float[0];      // yozuv ulushi (kontekst ichida yig'indisi 1)

    // next() uchun qayta ishlatiladigan bufer va oxirgi alifbo → model indekslari (asosiy oqimda chaqiriladi)
    private float[] dense = new float[0];
    private final long[] sym = new long[ORDER];
    private String lastAlphabet;
    private int[] lastIndex;

    private LetterModel() {}

    static LetterModel load(InputStream in) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"), 1 << 14);
        List<String> ctxs = new ArrayList<>(), bodies = new ArrayList<>();
        StringBuilder chars = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            int tab = line.indexOf('\t');
            if (tab <= 0 || tab > ORDER) continue;
            String body = line.substring(tab + 1);
            ctxs.add(line.substring(0, tab));
            bodies.add(body);
            for (String tok : body.split(" "))
                if (tok.length() > 2 && tok.charAt(1) == ':' && chars.indexOf(tok.substring(0, 1)) < 0 && chars.length() < MAX_CHARS)
                    chars.append(tok.charAt(0));
        }
        LetterModel m = new LetterModel();
        m.chars = chars.toString();
        int n = ctxs.size();
        final long[] code = new long[n];
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) { code[i] = m.code(ctxs.get(i)); order[i] = i; }
        Arrays.sort(order, new java.util.Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) { return Long.compare(code[a], code[b]); }
        });
        long[] keys = new long[n];
        int[] st = new int[n + 1];
        byte[] ech = new byte[Math.max(16, n * 8)];
        float[] ep = new float[ech.length];
        int kept = 0, pos = 0;
        for (int oi = 0; oi < n; oi++) {
            int i = order[oi];
            if (code[i] < 0 || (kept > 0 && keys[kept - 1] == code[i])) continue;   // noto'g'ri yoki takror kontekst
            int from = pos;
            long sum = 0;
            for (String tok : bodies.get(i).split(" ")) {
                if (tok.length() <= 2 || tok.charAt(1) != ':') continue;   // "c:soni" — c bitta belgi
                int c = m.chars.indexOf(tok.charAt(0));
                int v = 0;
                for (int j = 2; j < tok.length(); j++) {
                    char d = tok.charAt(j);
                    if (d >= '0' && d <= '9') v = v * 10 + (d - '0');
                }
                if (c < 0 || v <= 0) continue;
                if (pos == ech.length) { ech = Arrays.copyOf(ech, pos * 2); ep = Arrays.copyOf(ep, pos * 2); }
                ech[pos] = (byte) c;
                ep[pos] = v;
                sum += v;
                pos++;
            }
            if (sum == 0) { pos = from; continue; }
            for (int j = from; j < pos; j++) ep[j] /= sum;
            keys[kept] = code[i];
            st[kept] = from;
            kept++;
        }
        st[kept] = pos;
        m.keys = Arrays.copyOf(keys, kept);
        m.start = Arrays.copyOf(st, kept + 1);
        m.ech = Arrays.copyOf(ech, pos);
        m.ep = Arrays.copyOf(ep, pos);
        m.dense = new float[m.chars.length()];
        return m;
    }

    /** Kontekst kodi: har belgi 6 bit (^ = 1, _ = 2, harflar 3…), oxirgi belgi — eng kichik bitlarda; noma'lum belgi — −1. */
    private long code(CharSequence ctx) {
        long c = 0;
        for (int i = 0; i < ctx.length(); i++) {
            char ch = ctx.charAt(i);
            int v = ch == '^' ? START : ch == '_' ? UNI : chars.indexOf(ch) + FIRST;
            if (v < START) return -1;
            c = (c << 6) | v;
        }
        return c;
    }

    int contexts() { return keys.length; }

    /** Jadvalda shu kontekst bormi (testlar uchun). */
    boolean has(String ctx) { long c = code(ctx); return c >= 0 && Arrays.binarySearch(keys, c) >= 0; }

    /**
     * Keyingi harf ehtimollari `alphabet` tartibida (yig'indisi 1). wordPrefix — joriy so'zning boshi (bo'sh — so'z boshi);
     * faqat oxirgi ORDER harfi ishlatiladi. Kichik harf, apostrof turlari va ё — Suggester.norm bilan.
     */
    float[] next(CharSequence wordPrefix, String alphabet, float[] out) {
        int n = alphabet.length();
        if (out == null || out.length != n) out = new float[n];
        // Kontekst: oxirgi ≤ ORDER harf (sym[0] — eng yaqini); so'z boshi yoki modelda yo'q belgi (raqam, defis) — "^"
        int got = 0;
        int len = wordPrefix == null ? 0 : wordPrefix.length();
        boolean atStart = true;
        for (int i = len - 1; i >= 0; i--) {
            if (got == ORDER) { atStart = false; break; }
            int v = chars.indexOf(Suggester.norm(wordPrefix.charAt(i)));
            if (v < 0) break;
            sym[got++] = v + FIRST;
        }
        if (atStart && got < ORDER) sym[got++] = START;
        // p — model alifbosida: unigram, keyin qisqa kontekstdan uzuniga
        int m = chars.length();
        float[] p = dense;
        int u = find(UNI);
        if (u < 0) Arrays.fill(p, m == 0 ? 0 : 1f / m);
        else { Arrays.fill(p, 0); for (int j = start[u]; j < start[u + 1]; j++) p[ech[j]] = ep[j]; }
        long c = 0;
        for (int k = 0; k < got; k++) {
            c |= sym[k] << (6 * k);
            int i = find(c);
            if (i < 0) continue;
            for (int j = 0; j < m; j++) p[j] *= GAMMA;
            for (int j = start[i]; j < start[i + 1]; j++) p[ech[j]] += (1 - GAMMA) * ep[j];
        }
        int[] idx = index(alphabet);
        float sum = 0;
        for (int i = 0; i < n; i++) {
            float v = idx[i] < 0 ? 0 : p[idx[i]];
            v = Math.max(v, FLOOR);
            out[i] = v;
            sum += v;
        }
        for (int i = 0; i < n; i++) out[i] /= sum;
        return out;
    }

    private int find(long c) {
        int i = Arrays.binarySearch(keys, c);
        return i < 0 ? -1 : i;
    }

    private int[] index(String alphabet) {
        if (!alphabet.equals(lastAlphabet)) {
            int[] idx = new int[alphabet.length()];
            for (int i = 0; i < idx.length; i++) idx[i] = chars.indexOf(alphabet.charAt(i));   // −1 — modelda yo'q harf
            lastIndex = idx;
            lastAlphabet = alphabet;
        }
        return lastIndex;
    }
}
