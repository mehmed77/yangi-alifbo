package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * O'zbek kirill lug'ati (uzc_words.txt) sifati: lotin chastotasi (uz_words.txt) to'g'ri so'zga ko'chganmi,
 * xato yozilgan shakllar (кэлди, леькин, йордам) to'g'ri shakldan yuqori turmaydimi, qisqartmalar (АҚШ) katta harfda.
 * tools/lang_uzc.py chastotani to_latin() orqali ko'chiradi — bir xil lotin ko'rinishli har bir kirill shakl
 * lotin chastotasini to'liq oladi; bu test shuni ushlaydi.
 *   java uz.yangialifbo.keyboard.UzcDataTest uzc_words.txt uz_words.txt
 */
public class UzcDataTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static List<String[]> read(String path) throws Exception {
        List<String[]> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), StandardCharsets.UTF_8))) {
            String l;
            while ((l = r.readLine()) != null) {
                int t = l.indexOf('\t');
                if (t > 0) out.add(new String[]{l.substring(0, t), l.substring(t + 1)});
            }
        }
        return out;
    }

    static String key(String w) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < w.length(); i++) sb.append(Suggester.norm(w.charAt(i)));
        return sb.toString();
    }

    public static void main(String[] a) throws Exception {
        List<String[]> rows = read(a[0]);
        Map<String, Integer> freq = new HashMap<>();
        Map<String, String> form = new HashMap<>();
        for (String[] r : rows) { freq.put(key(r[0]), Integer.parseInt(r[1])); form.put(key(r[0]), r[0]); }
        Map<String, Integer> lat = new HashMap<>();
        for (String[] r : read(a[1])) lat.put(r[0].toLowerCase(), Integer.parseInt(r[1]));

        // --- chastota: to'g'ri shakl xato/ruscha talaffuzli shakldan kamida 10 marta ko'p (yoki xato shakl yo'q)
        String[][] pairs = {
            {"мен", "мэн"}, {"келди", "кэлди"}, {"келади", "кэлади"}, {"лекин", "леькин"}, {"ёрдам", "йордам"},
            {"ерда", "йерда"}, {"ёки", "йоки"}, {"хабар", "хабьар"}, {"қолган", "қолгань"}, {"дунё", "дуньё"},
        };
        for (String[] p : pairs) {
            Integer good = freq.get(key(p[0])), bad = freq.get(key(p[1]));
            expect(good != null, "uzc lug'atida: " + p[0]);
            expect(bad == null || good != null && (long) bad * 10 < good,
                    "xato shakl " + p[1] + " (" + bad + ") to'g'ri " + p[0] + " (" + good + ") ga yaqin — lotin chastotasi ikkalasiga ko'chgan");
        }

        // --- umumiy: eng ko'p 5000 so'zda bir xil lotin ko'rinishli juftlar (chastota ikki marta ko'chgan)
        List<String[]> sorted = new ArrayList<>(rows);
        java.util.Collections.sort(sorted, new java.util.Comparator<String[]>() {
            @Override public int compare(String[] x, String[] y) { return Integer.parseInt(y[1]) - Integer.parseInt(x[1]); }
        });
        Map<String, String> seen = new HashMap<>();
        int dup = 0;
        StringBuilder ex = new StringBuilder();
        for (int i = 0; i < Math.min(5000, sorted.size()); i++) {
            String w = sorted.get(i)[0], l = Transliterator.convert(w.toLowerCase());
            String other = seen.get(l);
            // Oxiridagi ь bilan farq (июн/июнь, январ/январь) — ikkalasi ham ishlatiladigan imlo, hisoblanmaydi
            boolean softSign = other != null && (other.toLowerCase().equals(w.toLowerCase() + "ь") || w.toLowerCase().equals(other.toLowerCase() + "ь"));
            if (other != null && lat.containsKey(l) && !softSign) {
                dup++;
                if (ex.length() < 200) ex.append(other).append('/').append(w).append(' ');
            } else seen.put(l, w);
        }
        System.out.println("eng ko'p 5000 so'zda lotin ko'rinishi takrorlangan juftlar: " + dup + (dup > 0 ? " — " + ex : ""));
        expect(dup <= 5, "eng ko'p 5000 so'zda lotin chastotasi ko'chgan dublikatlar ≤ 5: " + dup);

        // --- "э" undoshdan keyin (кэлди, Мэн) eng ko'p 1000 so'zda yo'q — o'zbek kirillda э so'z boshida va unlidan keyin
        int e = 0;
        for (int i = 0; i < Math.min(1000, sorted.size()); i++) {
            String w = sorted.get(i)[0].toLowerCase();
            for (int k = 1; k < w.length(); k++)
                if (w.charAt(k) == 'э' && "аеёиоуўэюя'ъь".indexOf(w.charAt(k - 1)) < 0) { e++; System.out.println("  э undoshdan keyin: " + w); break; }
        }
        expect(e == 0, "eng ko'p 1000 so'zda э undoshdan keyin: " + e);

        // --- qisqartmalar katta harfda (gap o'rtasida doim АҚШ, БМТ deb yoziladi)
        for (String w : new String[]{"АҚШ", "БМТ", "СССР"})
            if (form.containsKey(key(w))) expect(w.equals(form.get(key(w))), "qisqartma ko'rinishi " + w + ", lug'atda " + form.get(key(w)));

        // --- tezkor sanity: raqam, lotin harf, rus harflari (щ ы) yo'q
        int junk = 0;
        for (String[] r : rows)
            for (int i = 0; i < r[0].length(); i++) {
                char c = r[0].charAt(i);
                if (c < 128 && c != '\'' || "щыЩЫ".indexOf(c) >= 0) { junk++; break; }
            }
        expect(junk == 0, "uzc lug'atida raqam/lotin/щ/ы bilan so'zlar: " + junk);

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }
}
