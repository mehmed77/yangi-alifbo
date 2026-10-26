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
 * Yolg'on qizil chiziq o'lchovi: o'qitishda ishlatilmagan to'g'ri matnda noto'g'ri belgilangan so'zlar ulushi (maqsad < 2%).
 * Korpus repoda yo'q — run_tests.sh ga kirmaydi. uz lotin lug'ati Leipzig'dan qurilmagan (D-024), shuning uchun
 * Leipzig o'zbek kirill gaplari → lotin (Transliterator, bir ma'noli) — "ko'rilmagan" matn.
 *   java ... SpellEval <assets> <uzb_community_2017-sentences.txt> [gaplar=2000] [urug'=1] [misollar=40]
 */
public class SpellEval {
    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        int want = a.length > 2 ? Integer.parseInt(a[2]) : 2000;
        long seed = a.length > 3 ? Long.parseLong(a[3]) : 1;
        int show = a.length > 4 ? Integer.parseInt(a[4]) : 40;

        // O'zbekcha kirill gaplar: ў/қ/ғ/ҳ bor, rus harflari щ/ы yo'q, lotin harfi yo'q (aralash yangilik sarlavhalari emas)
        List<String> pool = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[1]), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                String s = tab >= 0 ? line.substring(tab + 1) : line;
                if (s.length() < 30 || s.length() > 300) continue;
                boolean uz = false, bad = false;
                for (int i = 0; i < s.length(); i++) {
                    char c = Character.toLowerCase(s.charAt(i));
                    if ("ўқғҳ".indexOf(c) >= 0) uz = true;
                    if (c == 'щ' || c == 'ы' || (c >= 'a' && c <= 'z')) { bad = true; break; }
                }
                if (uz && !bad) pool.add(s);
            }
        }
        Collections.shuffle(pool, new Random(seed));
        List<String> sample = pool.subList(0, Math.min(want, pool.size()));

        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
        LanguagePack uz = LanguagePack.loadLight(Lang.UZ, op);
        // a[5] = "multi": ruscha/inglizcha telefon holati — lotin so'z o'zbek + ingliz lug'atida (SpellLogic.route/checkAll)
        boolean multi = a.length > 5 && a[5].equals("multi");
        LanguagePack[] packs = multi ? new LanguagePack[]{uz, LanguagePack.loadLight(Lang.EN, op)} : new LanguagePack[]{uz};
        boolean[] flag = multi ? new boolean[]{true, SpellLogic.mayFlag(Lang.RU, Lang.EN)} : null;   // ruscha telefon
        int words = 0, flagged = 0, badSentences = 0;
        List<String> examples = new ArrayList<>();
        long t0 = System.nanoTime();
        for (String cyr : sample) {
            String lat = Transliterator.convert(cyr, true);
            boolean any = false;
            for (int[] t : SpellLogic.tokens(lat)) {
                String w = lat.substring(t[0], t[0] + t[1]);
                words++;
                SpellLogic.Result res = SpellLogic.checkAll(w, packs, null, flag, SpellLogic.hyphenated(lat, t[0], t[1]),
                        SpellLogic.sentenceStart(lat, t[0]));
                if (!res.typo) continue;
                flagged++;
                any = true;
                if (examples.size() < show) examples.add(w + " → " + java.util.Arrays.toString(res.suggestions));
            }
            if (any) badSentences++;
        }
        double ms = (System.nanoTime() - t0) / 1e6;
        System.out.printf("gaplar: %d (havzada %d), so'zlar: %d%n", sample.size(), pool.size(), words);
        System.out.printf("yolg'on belgilangan so'zlar: %d — %.2f%%%n", flagged, 100.0 * flagged / Math.max(1, words));
        System.out.printf("kamida bitta qizil chiziqli gaplar: %d — %.1f%%%n", badSentences, 100.0 * badSentences / Math.max(1, sample.size()));
        System.out.printf("o'rtacha: %.3f ms / so'z; MIN_FREQ=%d%n", ms / Math.max(1, words), SpellLogic.MIN_FREQ);
        for (String e : examples) System.out.println("  " + e);
    }
}
