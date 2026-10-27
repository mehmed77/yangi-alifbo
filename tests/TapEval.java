package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * 1.9.0 F2 oflayn baholash: sakrovchi tegish filtri (TapFilter). Korpus repoda yo'q — run_tests.sh ga KIRMAYDI.
 * Faqat o'qitishda ishlatilmagan gaplar (D-041 bo'linmasi, SpaceEval bilan bir xil): uz/uzc — Leipzig gap raqami %25 == 0
 * (uz — kirill → yangi lotin), ru/en — Tatoeba gap raqami %50 == 0 ("raqam<TAB>gap" fayli; berilmasa — o'tkaziladi).
 *
 *   java ... TapEval <assets> <uzb_community_2017-sentences.txt> [ru_hold.txt|-] [en_hold.txt|-] [gaplar=3000] [urug'lar=1,2,3]
 *
 * Sintetik vaqt modeli (urug' bilan): har gap so'zlari harflar oqimi (so'zlar orasida böşliq — filtr uni ko'rmaydi, up(0)).
 * Bosishlar orasi (bosishdan bosishgacha): keksa — U(250, 1500) ms; tez — U(90, 400), ataylab qo'shaloq harf — U(90, 220).
 * Bosib turish U(40, 90) ms (qo'yib yuborishdan keyingi bosishgacha bo'lgan oraliq = oraliq − bosib turish, ≥ 10 ms).
 * Sakrash: har harf bosilgandan keyin 3% ehtimol bilan o'sha harf qo'yib yuborilgandan U(20, 120) ms keyin takror (Nicolau 2012).
 * Prior — haqiqiy LetterModel: oldingi harf yozilgandan keyingi so'z boshi bo'yicha (KeyboardView'dagi kabi, tashlangan bosish
 * matnni o'zgartirmaydi). O'lchov: tashlangan sakrashlar ulushi; yo'qolgan haqiqiy qo'shaloq harflar (qo'shaloq harflar soniga nisbatan).
 * Jadval: P_MIN {0.005, 0.01, 0.02, 0.05} × WINDOW_MS {100, 150, 200}; qo'shimcha — prior yo'q (faqat DOUBLE_OK).
 */
public class TapEval {
    static int SHOW;               // yo'qolgan qo'shaloq harf misollari (7-argument)

    static final class Res {
        long bounces, dropped, doubles, lost, fastDoubles;
        double drop() { return (double) dropped / Math.max(1, bounces); }
        double loss() { return (double) lost / Math.max(1, doubles); }
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        int want = a.length > 4 ? Integer.parseInt(a[4]) : 3000;
        String[] seeds = (a.length > 5 ? a[5] : "1,2,3").split(",");
        SHOW = a.length > 6 ? Integer.parseInt(a[6]) : 0;
        List<String> uzc = leipzig(a[1]), uz = new ArrayList<>();
        for (String s : uzc) uz.add(Transliterator.convert(s));
        String[] ids = {"uz", "uzc", "ru", "en"};
        float[] pmins = {0.001f, 0.005f, 0.01f, 0.02f, 0.05f, 0.1f};
        int[] windows = {100, 150, 200};
        System.out.println("til | profil | WINDOW | P_MIN | sakrash tashlandi | qo'shaloq yo'qoldi (n; oynaga tushgani)");
        for (String id : ids) {
            List<String> pool;
            if ("uz".equals(id)) pool = uz;
            else if ("uzc".equals(id)) pool = uzc;
            else {
                String f = "ru".equals(id) ? (a.length > 2 ? a[2] : "-") : (a.length > 3 ? a[3] : "-");
                if ("-".equals(f) || !new File(f).exists()) { System.out.println(id + " | (Tatoeba fayli berilmadi — o'tkazildi)"); continue; }
                pool = tatoeba(f);
            }
            Lang lang = Lang.byId(id);
            LetterModel lm;
            try (FileInputStream in = new FileInputStream(new File(assets, id + "_letters.txt"))) { lm = LetterModel.load(in); }
            for (int prof = 0; prof < 2; prof++) {
                for (int w : windows) for (float pm : pmins) {
                    Res sum = new Res();
                    for (String sd : seeds) add(sum, run(pool, want, Long.parseLong(sd), lang, lm, prof == 1, w, pm, true));
                    print(id, prof, w, String.valueOf(pm), sum);
                }
                Res sum = new Res();
                for (String sd : seeds) add(sum, run(pool, want, Long.parseLong(sd), lang, lm, prof == 1, TapFilter.WINDOW_MS, TapFilter.P_MIN, false));
                print(id, prof, TapFilter.WINDOW_MS, "prior yo'q", sum);
            }
        }
        // Tezlik: drop() — bitta taqqoslash va massiv o'qish
        TapFilter f = new TapFilter();
        f.setLang(Lang.UZ);
        float[] pr = new float[Lang.UZ.alphabet.length()];
        long t = System.nanoTime();
        int n = 0;
        for (int i = 0; i < 1000000; i++) { f.up('a', i * 10L); if (f.drop('a', i * 10L + 5, pr, Lang.UZ.alphabet)) n++; }
        System.out.printf(Locale.ROOT, "drop(): %.1f ns/bosish (%d)%n", (System.nanoTime() - t) / 1e6, n);
    }

    static void print(String id, int prof, int w, String pm, Res r) {
        System.out.printf(Locale.ROOT, "%s | %s | %d | %s | %.2f%% (%d/%d) | %.3f%% (%d/%d; %d)%n", id, prof == 1 ? "tez" : "keksa", w, pm,
                100 * r.drop(), r.dropped, r.bounces, 100 * r.loss(), r.lost, r.doubles, r.fastDoubles);
    }

    static void add(Res s, Res r) {
        s.bounces += r.bounces; s.dropped += r.dropped; s.doubles += r.doubles; s.lost += r.lost; s.fastDoubles += r.fastDoubles;
    }

    static Res run(List<String> pool, int want, long seed, Lang lang, LetterModel lm, boolean fast, int window, float pMin, boolean usePrior) {
        Random rnd = new Random(seed);
        Res r = new Res();
        TapFilter f = new TapFilter();
        f.window = window;
        f.pMin = pMin;
        f.setLang(lang);
        float[] buf = null;
        long now = 0;
        String alpha = lang.alphabet;
        for (int si = 0; si < want && !pool.isEmpty(); si++) {
            String s = pool.get(rnd.nextInt(pool.size())).toLowerCase(Locale.ROOT);
            f.reset();
            StringBuilder word = new StringBuilder();
            char prev = 0;
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == 'ё') c = 'е';
                if (alpha.indexOf(c) < 0) {
                    // böşliq, tinish belgisi, raqam — so'z chegarasi (filtr ko'rmaydi, faqat "boshqa tugma")
                    now += interval(rnd, fast, false);
                    f.up((char) 0, now + hold(rnd));
                    now += 60;
                    word.setLength(0);
                    prev = 0;
                    continue;
                }
                boolean dbl = c == prev;
                long gap = interval(rnd, fast, dbl);
                long down = now + gap;
                float[] prior = null;
                if (usePrior) { buf = lm.next(word, alpha, buf); prior = buf; }
                if (dbl) {
                    r.doubles++;
                    if (down - now < window) r.fastDoubles++;
                }
                boolean dropped = f.drop(c, down, prior, alpha);
                if (dropped && dbl) {
                    r.lost++;
                    if (SHOW > 0 && fast && window == TapFilter.WINDOW_MS && pMin == TapFilter.P_MIN && usePrior) {
                        SHOW--;
                        int ci = alpha.indexOf(c);
                        System.out.printf(Locale.ROOT, "  yo'qoldi: %s|%c  P=%.4f  (%s)%n", word, c, prior == null || ci < 0 ? -1f : prior[ci],
                                s.substring(Math.max(0, i - 15), Math.min(s.length(), i + 10)));
                    }
                }
                long up = down + hold(rnd);
                f.up(c, up);
                now = up;
                if (!dropped) word.append(c);
                prev = c;
                // Sakrash: o'sha harf yana tegib ketadi
                if (rnd.nextDouble() < 0.03) {
                    long bd = now + 20 + rnd.nextInt(101);
                    float[] bp = null;
                    if (usePrior) { buf = lm.next(word, alpha, buf); bp = buf; }
                    r.bounces++;
                    boolean bdrop = f.drop(c, bd, bp, alpha);
                    if (bdrop) r.dropped++;
                    else word.append(c);       // o'tib ketgan sakrash matnga tushadi (keyingi prior shu bilan)
                    long bu = bd + 30 + rnd.nextInt(31);
                    f.up(c, bu);
                    now = bu;
                }
            }
        }
        return r;
    }

    /** Qo'yib yuborishdan keyingi bosishgacha: bosishlar orasi − bosib turish (≥ 10 ms). */
    static long interval(Random rnd, boolean fast, boolean dbl) {
        int between = fast ? (dbl ? 90 + rnd.nextInt(131) : 90 + rnd.nextInt(311)) : 250 + rnd.nextInt(1251);
        return Math.max(10, between - (40 + rnd.nextInt(51)));
    }

    static long hold(Random rnd) { return 40 + rnd.nextInt(51); }

    /** Leipzig "raqam<TAB>gap": faqat raqam % 25 == 0 (D-041), o'zbek kirill gaplari (SpaceEval bilan bir xil filtr). */
    static List<String> leipzig(String path) throws IOException {
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int num;
                try { num = Integer.parseInt(line.substring(0, tab)); } catch (NumberFormatException e) { continue; }
                if (num % 25 != 0) continue;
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

    /** Tatoeba ajratilgan qismi ("raqam<TAB>gap", raqam % 50 == 0 — tools tayyorlagan fayl). */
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
