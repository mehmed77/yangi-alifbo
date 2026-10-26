package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;

/**
 * Umumiy o'zbekcha keyingi-so'z modeli (assets/uz_ngrams.txt, tools/build_ngrams.py yaratadi).
 * Kontekst: "<s>" (gap boshi), "so'z" (bigram) yoki "so'z1 so'z2" (trigram).
 * Qator: "kontekst<TAB>=N so'z:soni so'z:soni ...". =N — kontekstning jami soni (saqlanmagan davomlar ham; 1.5.0 dan,
 * stupid backoff maxraji — ContextRanker). Eski faylda =N yo'q — jami = saqlangan sonlar yig'indisi.
 */
public final class NgramModel {
    public static final String START = "<s>";

    private final HashMap<String, String[]> words = new HashMap<>();
    // counts[ctx] — davomlar soni, oxirgi element — kontekst jami soni (=N); uzunligi words[ctx].length + 1
    private final HashMap<String, int[]> counts = new HashMap<>();

    public static NgramModel load(InputStream in) throws IOException {
        NgramModel m = new NgramModel();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"), 1 << 16);
        // Bir xil davom so'zlari (va, bu, men…) — bitta String nusxasi: 16 davomli kontekstlarda xotira tejaladi
        HashMap<String, String> same = new HashMap<>();
        String line;
        while ((line = r.readLine()) != null) {
            int tab = line.indexOf('\t');
            if (tab <= 0) continue;
            String ctx = line.substring(0, tab);
            String[] items = line.substring(tab + 1).split(" ");
            String[] ws = new String[items.length];
            int[] cs = new int[items.length + 1];
            int n = 0;
            long total = -1, sum = 0;
            for (String it : items) {
                if (it.length() > 1 && it.charAt(0) == '=') {          // =N — kontekst jami soni
                    try { total = Long.parseLong(it.substring(1)); } catch (NumberFormatException e) { /* e'tiborsiz */ }
                    continue;
                }
                int c = it.lastIndexOf(':');
                if (c <= 0) continue;
                try { cs[n] = Integer.parseInt(it.substring(c + 1)); } catch (NumberFormatException e) { continue; }
                sum += cs[n];
                String w = it.substring(0, c);
                String o = same.get(w);
                if (o == null) same.put(w, o = w);
                ws[n++] = o;
            }
            if (n == 0) continue;
            if (total < sum) total = sum;                                  // =N yo'q (eski fayl) yoki buzilgan
            if (n < ws.length) {
                String[] w2 = new String[n]; int[] c2 = new int[n + 1];
                System.arraycopy(ws, 0, w2, 0, n); System.arraycopy(cs, 0, c2, 0, n);
                ws = w2; cs = c2;
            }
            cs[n] = (int) Math.min(Integer.MAX_VALUE, total);
            m.words.put(ctx, ws);
            m.counts.put(ctx, cs);
        }
        return m;
    }

    /** Kontekstdan keyin keladigan so'zlar (ko'pdan kamga). Bo'lmasa — bo'sh massiv. */
    public String[] next(String ctx) {
        String[] w = words.get(ctx);
        return w == null ? new String[0] : w;
    }

    /** Kontekst jami soni (=N; eski faylda — saqlangan sonlar yig'indisi). Kontekst yo'q — 0. */
    public int total(String ctx) {
        int[] c = counts.get(ctx);
        return c == null ? 0 : c[c.length - 1];
    }

    /** "kontekst so'z" soni (saqlangan davomlar ichida; yo'q bo'lsa 0). */
    public int count(String ctx, String w) {
        String[] ws = words.get(ctx);
        if (ws == null) return 0;
        for (int i = 0; i < ws.length; i++) if (ws[i].equals(w)) return counts.get(ctx)[i];
        return 0;
    }

    public int size() { return words.size(); }
}
