package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Emoji qidiruvining oflayn baholashi (1.6.0 F3): tests/data/emoji_queries.txt (linguist tuzgan, kalit fayllariga
 * qaralmagan) bo'yicha success@6 — kutilgan emojilardan birortasi birinchi 6 natijada. run_tests.sh ga KIRMAYDI.
 *   java uz.yangialifbo.keyboard.EmojiSearchEval app/src/main/assets tests/data/emoji_queries.txt [-v]
 * Qabul (ROADMAP F3): uz to'liq so'z ≥ 90%, uz 3 harf ≥ 70%, eski alifbo ≥ 85%, ru/en ≥ 90%; nozik — noo'rin 0.
 */
public class EmojiSearchEval {
    static final int TOP = 6;

    static EmojiKeywords load(File dir, String name) throws IOException {
        try (InputStream in = new FileInputStream(new File(dir, name))) { return EmojiKeywords.load(in); }
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        boolean verbose = a.length > 2 && a[2].equals("-v");
        Map<String, EmojiKeywords> kw = new LinkedHashMap<>();
        String t = System.getProperty("table", "emoji_search");   // -Dtable=emoji_kw — takliflar jadvali (1-o'lchov)
        System.out.println("jadval: " + t + "_*.txt");
        kw.put("uz", load(assets, t + "_uz.txt"));
        kw.put("uzc", kw.get("uz"));
        kw.put("ru", load(assets, t + "_ru.txt"));
        kw.put("en", load(assets, t + "_en.txt"));

        // guruh → [o'tdi, jami]
        Map<String, int[]> groups = new LinkedHashMap<>();
        for (String g : new String[]{"uz to'liq so'z (full+oldfull)", "uz 3 harf (pre3+oldpre3)", "uz eski alifbo (oldfull+oldpre3)",
                                     "ru", "en", "uzc", "nozik (noo'rinsiz)"})
            groups.put(g, new int[2]);
        List<String> failures = new ArrayList<>();
        BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[1]), "UTF-8"));
        String line;
        while ((line = r.readLine()) != null) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            if (f.length < 4) continue;
            String type = f[0], lang = f[1], query = f[2];
            List<String> want = Arrays.asList(f[3].trim().split(" +"));
            Lang l = Lang.byId(lang);
            String[] res = EmojiSearch.search(kw.get(lang), EmojiSearch.normalize(query, l), TOP, null, null);
            boolean ok;
            if (type.equals("nozik")) {
                ok = true;
                for (String e : res) if (want.contains(e)) ok = false;
            } else {
                ok = false;
                for (String e : res) if (want.contains(e) || want.contains(e.replace("️", ""))) ok = true;
            }
            List<String> gs = new ArrayList<>();
            if (type.equals("nozik")) gs.add("nozik (noo'rinsiz)");
            else if (lang.equals("uz")) {
                gs.add(type.endsWith("full") ? "uz to'liq so'z (full+oldfull)" : "uz 3 harf (pre3+oldpre3)");
                if (type.startsWith("old")) gs.add("uz eski alifbo (oldfull+oldpre3)");
            } else gs.add(lang);
            for (String g : gs) { int[] c = groups.get(g); c[1]++; if (ok) c[0]++; }
            String row = type + "\t" + lang + "\t" + query + "\t→ " + Arrays.toString(res) + "  (kutilgan: " + want + ")";
            if (!ok) failures.add(row);
            else if (verbose) System.out.println("  ok  " + row);
        }
        System.out.println("success@" + TOP + ":");
        for (Map.Entry<String, int[]> e : groups.entrySet()) {
            int[] c = e.getValue();
            if (c[1] == 0) continue;
            System.out.printf("  %-36s %3d/%-3d = %5.1f%%%n", e.getKey(), c[0], c[1], 100.0 * c[0] / c[1]);
        }
        System.out.println("O'tmaganlar (" + failures.size() + "):");
        for (String s : failures) System.out.println("  " + s);
    }
}
