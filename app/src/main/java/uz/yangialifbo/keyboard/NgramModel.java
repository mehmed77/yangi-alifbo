package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;

/**
 * Umumiy o'zbekcha keyingi-so'z modeli (assets/uz_ngrams.txt, tools/build_ngrams.py yaratadi).
 * Kontekst: "<s>" (gap boshi), "so'z" (bigram) yoki "so'z1 so'z2" (trigram).
 */
public final class NgramModel {
    public static final String START = "<s>";

    private final HashMap<String, String[]> words = new HashMap<>();
    private final HashMap<String, int[]> counts = new HashMap<>();

    public static NgramModel load(InputStream in) throws IOException {
        NgramModel m = new NgramModel();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"), 1 << 16);
        String line;
        while ((line = r.readLine()) != null) {
            int tab = line.indexOf('\t');
            if (tab <= 0) continue;
            String ctx = line.substring(0, tab);
            String[] items = line.substring(tab + 1).split(" ");
            String[] ws = new String[items.length];
            int[] cs = new int[items.length];
            int n = 0;
            for (String it : items) {
                int c = it.lastIndexOf(':');
                if (c <= 0) continue;
                try { cs[n] = Integer.parseInt(it.substring(c + 1)); } catch (NumberFormatException e) { continue; }
                ws[n++] = it.substring(0, c);
            }
            if (n == 0) continue;
            if (n < ws.length) {
                String[] w2 = new String[n]; int[] c2 = new int[n];
                System.arraycopy(ws, 0, w2, 0, n); System.arraycopy(cs, 0, c2, 0, n);
                ws = w2; cs = c2;
            }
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

    public int size() { return words.size(); }
}
