package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Söz ustida tuzatiş (1.7.0 F3, WordAtCursor) oflayn baholash. run_tests.sh ga kirmaydi — korpus repoda yo'q.
 * Faqat o'qitishda ishlatilmagan gaplar (D-041): uz/uzc — Leipzig gap raqami %25 == 0 (uz — kirill → yangi lotin), ru/en —
 * Tatoeba %50 == 0. Har gapda ≥ 4 harfli bitta so'z buziladi, kursor so'z ichida tasodifiy joyda (boshida/oxirida emas):
 *   (a) opechatka — bitta harf klaviaturada qo'shni harfga (Corrector.isAdjacent), natija lug'atda bo'lmasa;
 *   (b) uz — apostrofsiz yozuv (ö→o, ğ→g, ʼ o'chadi);
 *   (c) keyingi so'z bilan qo'shilgan (F2 SpaceSplit kerak — bu tarmoqda faqat ma'lumot).
 * "Baza" — hozirgi xatti-harakat: chap bo'lak bo'yicha predict + eski onPick (chap bo'lak o'chadi, "so'z " yoziladi, o'ng bo'lak
 * qoladi) — matn to'g'ri bo'lib qolgan ulush. "Yangi" — WordAtCursor.contextText bilan predict, to'g'ri so'z top-1/top-3.
 * Toza so'zlarda (buzilmagan, kursor ichida): o'rtadagi taklif so'zni o'zgartiradigan tuzatish (davom emas) bo'lgan ulush.
 *
 *   java ... RecorrectEval <assets> <til> <gaplar.txt> [gaplar=1000] [urug'lar=1,2,3] [misollar=0]
 */
public class RecorrectEval {
    static Lang lang;
    static Predictor p;
    static LanguagePack pack;

    static boolean wordChar(char c) { return WordAtCursor.wordChar(c); }

    static List<int[]> tokens(String s) {
        List<int[]> out = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            if (!wordChar(s.charAt(i))) { i++; continue; }
            int a = i;
            while (i < s.length() && wordChar(s.charAt(i))) i++;
            int b = i;
            while (a < b && Suggester.norm(s.charAt(a)) == '\'') a++;
            while (b > a && Suggester.norm(s.charAt(b - 1)) == '\'') b--;
            if (b > a) out.add(new int[]{a, b - a});
        }
        return out;
    }

    static String prep(String s) {
        if ("uz".equals(lang.id)) {
            for (int i = 0; i < s.length(); i++) if (Transliterator.isCyrillic(s.charAt(i))) return Transliterator.convert(s);
        }
        return s;
    }

    static boolean letters(String w) {
        for (int i = 0; i < w.length(); i++) if (!Character.isLetter(w.charAt(i)) && Suggester.norm(w.charAt(i)) != '\'') return false;
        return true;
    }

    static int idx(String[] r, String target) {
        String t = lang.canonical(target);
        for (int i = 0; i < r.length; i++) if (r[i] != null && lang.canonical(r[i]).equals(t)) return i;
        return -1;
    }

    /** (a) bitta harf → klaviaturada qo'shni harf; natija lug'atda bo'lmasa. null — buzib bo'lmadi. */
    static String typo(String w, Random rnd) {
        Corrector cr = pack.corrector;
        for (int tries = 0; tries < 20; tries++) {
            int i = rnd.nextInt(w.length());
            char c = Character.toLowerCase(w.charAt(i));
            List<Character> nb = new ArrayList<>();
            for (int k = 0; k < lang.alphabet.length(); k++) {
                char d = lang.alphabet.charAt(k);
                if (cr.isAdjacent(c, d)) nb.add(d);
            }
            if (nb.isEmpty()) continue;
            char d = nb.get(rnd.nextInt(nb.size()));
            if (Character.isUpperCase(w.charAt(i))) d = Character.toUpperCase(d);
            String out = w.substring(0, i) + d + w.substring(i + 1);
            if (!pack.dict.contains(PersonalWords.key(out))) return out;
        }
        return null;
    }

    /** (b) apostrofsiz: ö→o, ğ→g, ʼ (va ') o'chadi. null — so'zda bunday harf yo'q. */
    static String plain(String w) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (c == 'ö') b.append('o'); else if (c == 'Ö') b.append('O');
            else if (c == 'ğ') b.append('g'); else if (c == 'Ğ') b.append('G');
            else if (Suggester.norm(c) == '\'') continue;
            else b.append(c);
        }
        String out = b.toString();
        return out.equals(w) ? null : out;
    }

    static String[] predict(String before) { return p.predict(Predictor.context(before), 3); }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        lang = Lang.byId(a[1]);
        int want = a.length > 3 ? Integer.parseInt(a[3]) : 1000;
        String seeds = a.length > 4 ? a[4] : "1,2,3";
        int show = a.length > 5 ? Integer.parseInt(a[5]) : 0;
        List<String> pool = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[2]), "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) {
                int tab = line.indexOf('\t');
                String s = (tab >= 0 && tab < 10 ? line.substring(tab + 1) : line).trim();
                if (s.length() >= 10) pool.add(s);
            }
        }
        pack = LanguagePack.load(lang, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
        p = new Predictor();
        p.use(pack);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();

        for (String seedS : seeds.split(",")) {
            long seed = Long.parseLong(seedS.trim());
            List<String> sample = new ArrayList<>(pool);
            Collections.shuffle(sample, new Random(seed));
            sample = sample.subList(0, Math.min(want, sample.size()));
            Random rnd = new Random(seed * 31 + 7);
            int[] n = new int[3], top1 = new int[3], top3 = new int[3], base = new int[3], noRec = new int[3];
            int clean = 0, cleanFp = 0, cleanEndFp = 0;
            int[] inVoc = new int[3], inVoc3 = new int[3];
            List<String> ex = new ArrayList<>();
            for (String raw : sample) {
                String s = prep(raw);
                List<int[]> ts = tokens(s);
                List<Integer> cand = new ArrayList<>();
                for (int i = 0; i < ts.size(); i++) {
                    String w = s.substring(ts.get(i)[0], ts.get(i)[0] + ts.get(i)[1]);
                    if (w.length() >= 4 && letters(w)) cand.add(i);
                }
                if (cand.isEmpty()) continue;
                int ti = cand.get(rnd.nextInt(cand.size()));
                int[] t = ts.get(ti);
                String w = s.substring(t[0], t[0] + t[1]);
                String head = s.substring(0, t[0]), tail = s.substring(t[0] + t[1]);
                for (int kind = 0; kind < 3; kind++) {
                    String bad, target = w, rest = tail;
                    if (kind == 0) bad = typo(w, rnd);
                    else if (kind == 1) bad = "uz".equals(lang.id) ? plain(w) : null;
                    else {
                        // (c) keyingi so'z bilan qo'shilgan: "maktabga bordim" → "maktabgabordim"
                        if (ti + 1 >= ts.size() || ts.get(ti + 1)[0] != t[0] + t[1] + 1 || s.charAt(t[0] + t[1]) != ' ') bad = null;
                        else {
                            int[] u = ts.get(ti + 1);
                            bad = w + s.substring(u[0], u[0] + u[1]);
                            rest = s.substring(u[0] + u[1]);
                            target = w + " " + s.substring(u[0], u[0] + u[1]);
                        }
                    }
                    if (bad == null || bad.length() > WordAtCursor.MAX_WORD) continue;
                    int k = 1 + rnd.nextInt(bad.length() - 1);           // kursor so'z ichida
                    String before = head + bad.substring(0, k), afterAll = bad.substring(k) + rest;
                    if (before.length() > Predictor.WINDOW) before = before.substring(before.length() - Predictor.WINDOW);
                    String after = afterAll.length() > WordAtCursor.AFTER_WINDOW ? afterAll.substring(0, WordAtCursor.AFTER_WINDOW) : afterAll;
                    n[kind]++;
                    // baza: chap bo'lak bo'yicha, eski onPick — "taklif " + o'ng bo'lak
                    String[] r0 = predict(before);
                    String right = bad.substring(k);
                    for (String x : r0) if (x != null && (x + " " + right).equals(target)) { base[kind]++; break; }
                    WordAtCursor rc = WordAtCursor.find(before, after);
                    if (rc == null || !rc.inside()) { noRec[kind]++; continue; }
                    String[] r1 = p.predict(Predictor.context(rc.contextText(before)), 3);
                    int pos = idx(r1, target);
                    if (pos == 0) top1[kind]++;
                    if (pos >= 0) top3[kind]++;
                    if (kind < 2 && pack.dict.contains(PersonalWords.key(target))) { inVoc[kind]++; if (pos >= 0) inVoc3[kind]++; }
                    else if (ex.size() < show) ex.add("(" + "abc".charAt(kind) + ") " + bad + " [" + k + "] → " + java.util.Arrays.toString(r1) + " ≠ " + target);
                }
                // toza so'z: kursor ichida, o'rtadagi taklif so'zni o'zgartiradigan tuzatishmi
                int k = 1 + rnd.nextInt(w.length() - 1);
                String before = head + w.substring(0, k), afterAll = w.substring(k) + tail;
                if (before.length() > Predictor.WINDOW) before = before.substring(before.length() - Predictor.WINDOW);
                String after = afterAll.length() > WordAtCursor.AFTER_WINDOW ? afterAll.substring(0, WordAtCursor.AFTER_WINDOW) : afterAll;
                WordAtCursor rc = WordAtCursor.find(before, after);
                if (rc != null && rc.inside()) {
                    clean++;
                    String[] r1 = p.predict(Predictor.context(rc.contextText(before)), 3);
                    String mid = r1.length > 0 ? r1[0] : null;
                    if (mid != null && !lang.canonical(mid).startsWith(lang.canonical(w))) {
                        cleanFp++;
                        if (ex.size() < show) ex.add("(toza) " + w + " → " + java.util.Arrays.toString(r1));
                    }
                    // solishtirish: hozir ham so'z oxirida (oddiy yozishda) o'sha so'zga xuddi shunday taklif chiqadimi
                    String[] r2 = predict(head + w);
                    if (r2.length > 0 && r2[0] != null && !lang.canonical(r2[0]).startsWith(lang.canonical(w))) cleanEndFp++;
                }
            }
            String[] names = {"(a) opechatka", "(b) apostrofsiz", "(c) qo'shilgan"};
            StringBuilder out = new StringBuilder(lang.id + " urug' " + seed + " | gaplar " + sample.size());
            for (int kind = 0; kind < 3; kind++) {
                if (n[kind] == 0) continue;
                out.append(String.format(" | %s %d: baza %.1f%%, top-1 %.1f%%, top-3 %.1f%% (WordAtCursor yo'q %d)", names[kind], n[kind],
                        100.0 * base[kind] / n[kind], 100.0 * top1[kind] / n[kind], 100.0 * top3[kind] / n[kind], noRec[kind]));
                if (kind < 2) out.append(String.format(" [lug'atdagi so'z %d: top-3 %.1f%%]", inVoc[kind], 100.0 * inVoc3[kind] / Math.max(1, inVoc[kind])));
            }
            out.append(String.format(" | toza %d: o'rtada yolg'on tuzatish %.2f%% (so'z oxirida — hozirgi yozish — %.2f%%)", clean,
                    100.0 * cleanFp / Math.max(1, clean), 100.0 * cleanEndFp / Math.max(1, clean)));
            System.out.println(out);
            for (String e : ex) System.out.println("  " + e);
        }
    }
}
