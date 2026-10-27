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
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1.8.0 F2 oflayn baholash: tinish va imlo maslahati (PunctHints). Korpus repoda yo'q — run_tests.sh ga kirmaydi.
 * Faqat o'qitishda ishlatilmagan gaplar (D-041 bo'linmasi, SpaceEval bilan bir xil): uz/uzc — Leipzig gap raqami %25 == 0
 * (uz — kirill → yangi lotin), ru/en — Tatoeba gap raqami %50 == 0 ("raqam<TAB>gap" fayli). Barcha ajratilgan gaplar.
 *
 *   java [-Dall=1] ... PunctEval <assets> <uzb_community_2017-sentences.txt> <ru_hold.txt> <en_hold.txt> [tillar=uz,uzc,ru,en]
 *        [misollar=0] [filtr]
 *   tillar: uz, uzc (ajratilgan qism), uz+, uzc+ (qolgan qismning har 5-gapi), uz@fayl (lotin matn), ru, en; -Dall=1 — ROADMAP dagi
 *   boshlang'ich nomzodlar to'liq. Lug'at adapteri AlifboIME bilan bir xil (freq > 0); B va C o'lchov uchun yoqiladi.
 *
 * A (vergul): har nomzod so'z w gapda; oltin — w oldida vergul bor. Vergul olib tashlanib "…prev w" → maslahat chiqdimi.
 *   So'z bo'yicha P = TP/(TP+FP), R = TP/oltin, tayanch = TP+FP. To'ldirish: w ning 3…len−1 harfli boshlari — FPp (boshqa
 *   so'z bo'lib chiqdi) barcha shunday boshlarga nisbatan; "yozish shovqini" — aniq bog'lovchi uzunroq so'zning boshi bo'lib chiqdi.
 * B (defis): "<son> w" va "<son>-w" (son chegaralari bilan) — so'z bo'yicha P = defisli ulush, tayanch.
 * C (savol): "-mi" li kesim + "." / "?" / "!" — P = "?" ulushi (uz, uzc alohida).
 * Jami yolg'on: toza matnning har so'zi oxirida (va har nuqtadan keyin) maslahat chiqqan ulush. find vaqti — o'rtacha va p95.
 */
public class PunctEval {
    static Lang lang;
    static PunctHints.Dict dict;
    static List<Long> times = new ArrayList<>();
    static int show;
    static String filter = "";
    static List<String> examples = new ArrayList<>();

    static PunctHints.Hint find(String before) {
        long t = System.nanoTime();
        PunctHints.Hint h = PunctHints.find(before, lang, dict, 0);
        times.add(System.nanoTime() - t);
        return h;
    }

    static boolean wordChar(char c) { return Character.isLetter(c) || Suggester.norm(c) == '\''; }

    static List<int[]> tokens(String s) {
        List<int[]> out = new ArrayList<>();
        int i = 0, n = s.length();
        while (i < n) {
            while (i < n && !wordChar(s.charAt(i))) i++;
            int a = i;
            while (i < n && wordChar(s.charAt(i))) i++;
            int b = i;
            while (a < b && Suggester.norm(s.charAt(a)) == '\'') a++;
            while (b > a && Suggester.norm(s.charAt(b - 1)) == '\'') b--;
            if (b > a) out.add(new int[]{a, b - a});
        }
        return out;
    }

    static final class Stat { int gold, tp, fp, fn, cTp, cFp, noise; }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        String[] langs = (a.length > 4 ? a[4] : "uz,uzc,ru,en").split(",");
        show = a.length > 5 ? Integer.parseInt(a[5]) : 0;
        filter = a.length > 6 ? a[6] : "";
        PunctHints.QUESTION_ON = true;
        PunctHints.QUESTION_UZC_ON = true;
        PunctHints.HYPHEN_ON = true;
        // -Dall=1 — ROADMAP dagi boshlang'ich nomzodlar to'liq (tashlanganlari ham o'lchanadi)
        if ("1".equals(System.getProperty("all"))) {
            PunctHints.COMMA_UZ = new String[]{"lekin", "ammo", "biroq", "çunki", "balki", "yaʼni", "holbuki", "vaholanki", "zero"};
            PunctHints.COMMA_UZC = new String[]{"лекин", "аммо", "бироқ", "чунки", "балки", "яъни", "ҳолбуки", "ваҳоланки", "зеро"};
            PunctHints.COMMA_RU = new String[]{"но", "а", "чтобы", "что", "потому", "однако", "зато", "который", "которая", "которое",
                "которые", "которого", "которой", "котором", "которым", "которых", "если", "когда", "где"};
            PunctHints.COMMA_EN = new String[]{"but", "which"};
        }
        for (String spec : langs) {
            // uz, uzc — Leipzig ajratilgan qismi; uz+, uzc+ — qolgan qismi (har 5-gap; qoida korpusdan o'rganmaydi — tayanchni
            // kengaytirish uchun ikkinchi tekshiruv); uz@fayl — lotin matn (bir qatorda bir gap); ru, en — Tatoeba ajratilgan qismi
            String id = spec.replaceAll("[+@].*$", "");
            lang = Lang.byId(id);
            List<String> pool;
            if (spec.contains("@")) pool = plain(spec.substring(spec.indexOf('@') + 1));
            else if (id.equals("uz") || id.equals("uzc")) {
                pool = leipzig(a[1], spec.endsWith("+"));
                if (id.equals("uz")) for (int i = 0; i < pool.size(); i++) pool.set(i, Transliterator.convert(pool.get(i)));
            } else pool = tatoeba("ru".equals(id) ? a[2] : a[3]);
            System.out.println("## " + spec);
            LanguagePack pack = LanguagePack.loadLight(lang, new LanguagePack.Opener() {
                @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
            });
            final Suggester sg = pack.dict;
            dict = new PunctHints.Dict() { @Override public boolean contains(String k) { return sg.freq(k) > 0; } };
            times.clear();
            examples.clear();
            run(pool);
        }
    }

    static void run(List<String> pool) {
        String[] list = PunctHints.commaWords(lang);
        Map<String, Stat> st = new TreeMap<>();
        for (String w : list) st.put(lang.canonical(w), new Stat());
        long prefixes = 0, fpp = 0, words = 0, cleanFires = 0;
        int[] fireKinds = new int[8];
        Map<String, int[]> hy = new TreeMap<>();          // o'zak → {defisli, bo'sh joyli}
        int[] q = new int[3];                             // C: ?, ., ! bilan tugagan mos so'zlar
        Pattern num = Pattern.compile("(\\d+)([ \\u00A0-])(\\p{L}+)");
        for (String s : pool) {
            List<int[]> tk = tokens(s);
            for (int[] t : tk) {
                String w = s.substring(t[0], t[0] + t[1]);
                String key = lang.canonical(w.toLowerCase());
                String head = s.substring(0, t[0]);
                String trimmed = head.replaceAll("[ \\u00A0]+$", "");
                boolean gold = trimmed.endsWith(",");
                String nc = gold ? trimmed.substring(0, trimmed.length() - 1) + " " : head;
                words++;
                // jami yolg'on — toza matn, so'z oxiri
                PunctHints.Hint hc = find(s.substring(0, t[0] + t[1]));
                if (hc != null && hc.kind != PunctHints.QUESTION) {
                    cleanFires++; fireKinds[hc.kind]++;
                    if (hc.kind == PunctHints.COMMA) ex("FP toza: …" + tail(s.substring(0, t[0] + t[1])) + " → " + hc.shown);
                }
                Stat x = st.get(key);
                if (x != null) {
                    if (gold) x.gold++;
                    PunctHints.Hint h = find(nc + w);
                    boolean fired = h != null && h.kind == PunctHints.COMMA;
                    if (fired && gold) x.tp++;
                    else if (fired) { x.fp++; ex("FP " + key + ": …" + tail(nc + w)); }
                    else if (gold) { x.fn++; ex("FN " + key + ": …" + tail(nc + w)); }
                }
                // yozish davomida: to'ldirish (≥ 3 harf) va aniq bog'lovchi uzunroq so'z boshi bo'lib chiqishi
                for (int k = 1; k < w.length(); k++) {
                    String pre = w.substring(0, k);
                    PunctHints.Hint h = find(nc + pre);
                    if (k >= 3) prefixes++;
                    if (h == null || h.kind != PunctHints.COMMA) continue;
                    String got = lang.canonical(h.shown.substring(2).toLowerCase());
                    boolean exact = got.equals(lang.canonical(pre.toLowerCase()));
                    Stat y = st.get(got);
                    if (exact) { if (y != null) y.noise++; continue; }
                    if (got.equals(key) && gold) { if (y != null) y.cTp++; }
                    else {
                        if (y != null) y.cFp++;
                        ex("FPc " + got + ": …" + tail(nc + pre) + " (" + w + ")");
                        if (!got.equals(key)) fpp++;
                    }
                }
            }
            // B
            Matcher m = num.matcher(s);
            while (m.find()) {
                String w = m.group(3);
                int end = m.end();
                if (end < s.length() && wordChar(s.charAt(end))) continue;
                boolean hyph = m.group(2).equals("-");
                String sim = s.substring(0, m.start(2)) + " " + w;
                PunctHints.Hint h = find(sim);
                // bo'sh joyli shaklda qoida ishga tushadimi (so'z ro'yxatda, son chegarada, son oldi to'g'ri) — faqat shular sanaladi
                if (h == null || h.kind != PunctHints.HYPHEN) continue;
                String stem = stemOf(lang.canonical(w.toLowerCase()));
                int[] c = hy.get(stem);
                if (c == null) hy.put(stem, c = new int[2]);
                if (hyph) c[0]++; else c[1]++;
            }
            // C
            for (int[] t : tk) {
                int e = t[0] + t[1];
                if (e >= s.length()) continue;
                char p = s.charAt(e);
                if (p != '.' && p != '?' && p != '!') continue;
                PunctHints.Hint h = find(s.substring(0, e) + ".");
                if (h == null || h.kind != PunctHints.QUESTION) continue;
                q[p == '?' ? 0 : p == '.' ? 1 : 2]++;
                String cat = qCategory(lang.canonical(s.substring(t[0], e).toLowerCase()));
                int[] qc = qCat.get(cat);
                if (qc == null) qCat.put(cat, qc = new int[3]);
                qc[p == '?' ? 0 : p == '.' ? 1 : 2]++;
                if (p == '.') ex("C '.' [" + cat + "]: …" + tail(s.substring(0, e + 1)));
            }
        }
        System.out.println("== " + lang.id + " | gaplar " + pool.size() + " | so'zlar " + words);
        System.out.println("A  so'z          oltin   TP   FP   FN      P      R   | to'ldirish TP FP | yozish shovqini");
        int gTot = 0, tpTot = 0;
        for (Map.Entry<String, Stat> e : st.entrySet()) {
            Stat x = e.getValue();
            gTot += x.gold; tpTot += x.tp;
            System.out.printf("   %-12s %6d %5d %4d %4d  %5.1f%% %5.1f%%  | %5d %4d | %5d%n", e.getKey(), x.gold, x.tp, x.fp, x.fn,
                    100.0 * x.tp / Math.max(1, x.tp + x.fp), 100.0 * x.tp / Math.max(1, x.gold), x.cTp, x.cFp, x.noise);
        }
        System.out.printf("   jami R %.1f%% | FPp %d / %d = %.3f%%%n", 100.0 * tpTot / Math.max(1, gTot), fpp, prefixes, 100.0 * fpp / Math.max(1, prefixes));
        System.out.println("B  so'z          defisli  bo'sh joyli    P");
        for (Map.Entry<String, int[]> e : hy.entrySet()) {
            int[] c = e.getValue();
            System.out.printf("   %-12s %6d %8d   %5.1f%%%n", e.getKey(), c[0], c[1], 100.0 * c[0] / Math.max(1, c[0] + c[1]));
        }
        System.out.printf("C  ? %d | . %d | ! %d | P %.1f%%%n", q[0], q[1], q[2], 100.0 * q[0] / Math.max(1, q[0] + q[1] + q[2]));
        for (Map.Entry<String, int[]> e : qCat.entrySet()) {
            int[] c = e.getValue();
            System.out.printf("   %-10s ? %d | . %d | ! %d | P %.1f%%%n", e.getKey(), c[0], c[1], c[2], 100.0 * c[0] / Math.max(1, c[0] + c[1] + c[2]));
        }
        qCat.clear();
        System.out.printf("Jami yolg'on (toza so'z oxiri): %d / %d = %.3f%% (vergul %d, defis %d)%n", cleanFires, words,
                100.0 * cleanFires / Math.max(1, words), fireKinds[PunctHints.COMMA], fireKinds[PunctHints.HYPHEN]);
        List<Long> ts = new ArrayList<>(times);
        Collections.sort(ts);
        long sum = 0;
        for (long v : ts) sum += v;
        System.out.printf("find: %d chaqiruv, o'rtacha %.4f ms, p95 %.4f ms, maks %.3f ms%n", ts.size(), sum / 1e6 / Math.max(1, ts.size()),
                ts.isEmpty() ? 0 : ts.get((int) (ts.size() * 0.95)) / 1e6, ts.isEmpty() ? 0 : ts.get(ts.size() - 1) / 1e6);
        for (String e : examples) System.out.println("  " + e);
    }

    /** C qoidasi turi (linguist P2 qismlarini alohida o'lchash uchun): ro'yxat, yöqmi, misiz, gan, asosiy. */
    static final Map<String, int[]> qCat = new TreeMap<>();

    static String qCategory(String k) {
        boolean uz = lang == Lang.UZ;
        String closed = uz ? " bormi emasmi kerakmi mumkinmi maylimi töğrimi rostmi şundaymi şunaqami yaxşimi köpmi "
                : " борми эмасми керакми мумкинми майлими тўғрими ростми шундайми шунақами яхшими кўпми ";
        if (closed.contains(" " + k + " ")) return "ro'yxat";
        if (k.equals(uz ? "yöqmi" : "йўқми")) return "yöqmi";
        if (k.endsWith(uz ? "misiz" : "мисиз") || k.endsWith(uz ? "misan" : "мисан") || k.endsWith(uz ? "misizlar" : "мисизлар")) return "misiz";
        if (k.endsWith(uz ? "ganmi" : "ганми")) return "gan";
        return "asosiy";
    }

    static String stemOf(String key) {
        String best = key;
        int bl = -1;
        for (String[] row : PunctHints.hyphenTable(lang)) {
            String st = lang.canonical(row[0]);
            if (key.startsWith(st) && st.length() > bl) { best = st; bl = st.length(); }
        }
        return best;
    }

    static void ex(String s) { if (examples.size() < show && s.contains(filter)) examples.add(s); }

    static String tail(String s) { return s.length() > 50 ? s.substring(s.length() - 50) : s; }

    static List<String> plain(String path) throws IOException {
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) if (line.trim().length() >= 10) out.add(line.trim());
        }
        return out;
    }

    static List<String> leipzig(String path, boolean rest) throws IOException {
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int num;
                try { num = Integer.parseInt(line.substring(0, tab)); } catch (NumberFormatException e) { continue; }
                if (rest ? (num % 25 == 0 || num % 5 != 1) : num % 25 != 0) continue;
                String s = line.substring(tab + 1);
                if (s.length() < 20 || s.length() > 300) continue;
                boolean uzb = false, bad = false;
                for (int i = 0; i < s.length(); i++) {
                    char c = Character.toLowerCase(s.charAt(i));
                    if ("ўқғҳ".indexOf(c) >= 0) uzb = true;
                    if (c == 'щ' || c == 'ы' || (c >= 'a' && c <= 'z')) { bad = true; break; }
                }
                if (uzb && !bad) out.add(s);
            }
        }
        return out;
    }

    static List<String> tatoeba(String path) throws IOException {
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                String s = tab >= 0 ? line.substring(tab + 1) : line;
                if (s.length() >= 10) out.add(s);
            }
        }
        return out;
    }
}
