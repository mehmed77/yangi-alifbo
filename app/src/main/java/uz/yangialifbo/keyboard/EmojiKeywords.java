package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Emoji kalit so'zlari: so'z (Lang.canonical ko'rinishida) → 1–3 emoji ("rahmat" → 🙏, "yurak" → ❤️).
 * Fayl: assets/emoji_kw_<til>.txt (tools/build_emoji_kw.py; manba — Unicode CLDR annotations, Unicode License v3,
 * va qo'lda tuzilgan ro'yxat). Formati: "kalit<TAB>e1 e2 e3", kalit bo'yicha tartiblangan (String.compareTo).
 * Xotira uchun HashMap emas — ikkita tartiblangan massiv va ikkilik qidiruv. Android'siz — test qilinadi.
 */
final class EmojiKeywords {
    private static final String[] NONE = new String[0];

    private final String[] keys;
    private final String[] vals;     // "e1 e2 e3" — bo'linishi qidiruvda (kam uchraydi)

    private EmojiKeywords(String[] keys, String[] vals) { this.keys = keys; this.vals = vals; }

    /** Fon oqimida chaqiriladi. Tartib buzilgan qator (qo'lda tahrirlangan fayl) — tashlanadi, qidiruv buzilmasin. */
    static EmojiKeywords load(InputStream in) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        List<String> k = new ArrayList<>(4096), v = new ArrayList<>(4096);
        String line, last = null;
        while ((line = r.readLine()) != null) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            int tab = line.indexOf('\t');
            if (tab <= 0 || tab == line.length() - 1) continue;
            String key = line.substring(0, tab);
            if (last != null && last.compareTo(key) >= 0) continue;
            last = key;
            k.add(key);
            v.add(line.substring(tab + 1));
        }
        return new EmojiKeywords(k.toArray(new String[0]), v.toArray(new String[0]));
    }

    int size() { return keys.length; }

    /** Testlar uchun: i-kalit va uning emojilari. */
    String key(int i) { return keys[i]; }
    String[] emojis(int i) { return vals[i].split(" "); }

    /**
     * Kalitning emojilari, ko'pi bilan n ta: avval foydalanuvchi yaqinda ishlatganlari (oxirgilar tartibida), keyin fayl
     * tartibi. Telefon ko'rsata olmaydigan emoji (filter) — yo'q. Topilmasa yoki hammasi yashirin — bo'sh massiv.
     */
    String[] lookup(String canonicalKey, int n, EmojiData.Filter filter, List<String> recents) {
        if (canonicalKey == null || n <= 0) return NONE;
        int i = Arrays.binarySearch(keys, canonicalKey);
        if (i < 0) return NONE;
        String[] all = vals[i].split(" ");
        List<String> out = new ArrayList<>(all.length);
        if (recents != null)
            for (String r : recents)
                for (String e : all)
                    if (e.equals(r) && !out.contains(e) && (filter == null || filter.show(e))) out.add(e);
        for (String e : all)
            if (!e.isEmpty() && !out.contains(e) && (filter == null || filter.show(e))) out.add(e);
        if (out.size() > n) out = out.subList(0, n);
        return out.toArray(new String[0]);
    }

    /** Birinchi kalit ≥ prefix (ikkilik qidiruv): shu joydan prefix bilan boshlanadigan kalitlar ketma-ket (EmojiSearch). */
    int lowerBound(String prefix) {
        int lo = 0, hi = keys.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (keys[mid].compareTo(prefix) < 0) lo = mid + 1; else hi = mid;
        }
        return lo;
    }
}
