package uz.yangialifbo.keyboard;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 2.0 F3: xato modeli (ErrorModel) — juftlar jadvali, chegara (≤ qo'shni tugma bonusi), Corrector tartibi, ON = false da 2.0 gacha
 * bo'lgan algoritm bilan bayt-bayt bir xil natija (nusxasi shu yerda), nomzodlar to'plami o'zgarmasligi, lug'atdagi so'zga
 * tuzatish yo'qligi, MorphFix (oraliqli candidates) bonussiz qolishi, tezlik.
 *   java ... ErrorModelTest <assets>
 */
public class ErrorModelTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);

        // --- 1. jadval
        expect(ErrorModel.sub(Lang.UZ, 'q', 'k') > 0 && ErrorModel.sub(Lang.UZ, 'k', 'q') > 0, "uz q↔k");
        expect(ErrorModel.sub(Lang.UZ, 'i', 'e') > 0 && ErrorModel.sub(Lang.UZ, 'o', 'u') > 0, "uz i↔e, o↔u");
        expect(ErrorModel.sub(Lang.UZ, 'a', 'b') == 0 && ErrorModel.sub(Lang.UZ, 'o', 'ö') == 0 && ErrorModel.sub(Lang.UZ, 'h', 'x') == 0,
                "uz: oddiy va skelet juftlari (ö/o, x/h — SkeletonIndex'da) bonussiz");
        expect(ErrorModel.del(Lang.UZ, "katta", 2) > 0 && ErrorModel.del(Lang.UZ, "katta", 3) > 0 && ErrorModel.del(Lang.UZ, "katta", 1) == 0,
                "qo'shaloq harf tushishi: kata → katta");
        expect(ErrorModel.del(Lang.UZ, "tayyor", 2) > 0, "tayor → tayyor");
        expect(ErrorModel.ins(Lang.UZ, "kattta", 3) > 0 && ErrorModel.ins(Lang.UZ, "katta", 0) == 0, "qo'shaloqlash (ortiqcha harf)");
        expect(ErrorModel.del(Lang.UZ, "keling", 5) > 0 && ErrorModel.ins(Lang.UZ, "kelingdi", 5) > 0, "uz ng ↔ n");
        expect(ErrorModel.del(Lang.UZ, "ma'no", 2) == 0, "apostrof qo'shaloq harf emas");
        expect(ErrorModel.sub(Lang.UZ_CYRL, 'и', 'е') > 0 && ErrorModel.sub(Lang.UZ_CYRL, 'о', 'у') > 0, "uzc и↔е, о↔у");
        expect(ErrorModel.sub(Lang.UZ_CYRL, 'к', 'қ') == 0, "uzc к/қ — skelet jufti, takrorlanmaydi");
        expect(ErrorModel.del(Lang.UZ_CYRL, "келинг", 5) > 0, "uzc нг ↔ н");
        expect(ErrorModel.sub(Lang.RU, 'е', 'и') > 0 && ErrorModel.sub(Lang.RU, 'а', 'о') > 0, "ru е↔и, а↔о");
        expect(ErrorModel.del(Lang.RU, "классный", 3) > 0 && ErrorModel.del(Lang.RU, "учиться", 4) > 0 && ErrorModel.ins(Lang.RU, "учиться", 4) > 0,
                "ru qo'shaloq undosh va ь");
        expect(ErrorModel.sub(Lang.EN, 'a', 'e') > 0 && ErrorModel.sub(Lang.EN, 'i', 'e') > 0 && ErrorModel.sub(Lang.EN, 'o', 'u') == 0, "en a/e/i");
        expect(ErrorModel.del(Lang.EN, "occurred", 5) > 0, "en occured → occurred");
        expect(ErrorModel.del(Lang.UZ, "katta", -1) == 0 && ErrorModel.del(Lang.UZ, "katta", 5) == 0 && ErrorModel.ins(Lang.UZ, null, 0) == 0,
                "chegaradan tashqari o'rin — 0");
        double max = 0;
        for (Lang l : Lang.ALL) {
            String al = l.alphabet;
            for (int i = 0; i < al.length(); i++) {
                for (int j = 0; j < al.length(); j++) max = Math.max(max, ErrorModel.sub(l, al.charAt(i), al.charAt(j)));
                String w = "a" + al.charAt(i) + al.charAt(i) + "b";
                max = Math.max(max, Math.max(ErrorModel.del(l, w, 1), ErrorModel.ins(l, w, 2)));
            }
        }
        expect(max > 0 && max <= Corrector.ADJACENT_BONUS, "hech bir bonus qo'shni tugma bonusidan (0.7) oshmaydi: " + max);

        // --- 2. Corrector kichik lug'at: teng chastotada kata → katta birinchi; ON = false — alifbo tartibi (2.0 gacha)
        Suggester small = Suggester.load(new ByteArrayInputStream("kama\t10\nkatta\t10\n".getBytes("UTF-8")));
        Corrector.Scorer ss = scorer(small);
        ErrorModel.ON = true;
        List<String> on = Corrector.UZ.candidates("kata", 3, ss);
        ErrorModel.ON = false;
        List<String> off = Corrector.UZ.candidates("kata", 3, ss);
        ErrorModel.ON = true;
        expect(on.equals(Arrays.asList("katta", "kama")), "kata → katta birinchi: " + on);
        expect(off.equals(Arrays.asList("kama", "katta")), "ON = false: teng ball — alifbo tartibi: " + off);
        // qo'shni tugma opechatkasi ustunligi: teng chastotada qo'shni harf (t→r) va q↔k — qo'shni harf yutqazmaydi
        small = Suggester.load(new ByteArrayInputStream("qara\t10\nrara\t10\n".getBytes("UTF-8")));
        on = Corrector.UZ.candidates("kara", 3, scorer(small));
        expect(on.size() == 2 && on.contains("qara") && on.contains("rara"), "ikkala nomzod: " + on);

        // --- 3. haqiqiy lug'at: ON = false — 2.0 gacha algoritm bilan bayt-bayt; ON = true — to'plam o'zgarmaydi; lug'at so'zi — tuzatilmaydi
        for (Lang l : Lang.ALL) {
            LanguagePack pack = LanguagePack.load(l, new LanguagePack.Opener() {
                @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
            });
            Corrector cr = pack.corrector;
            Corrector.Scorer sc = scorer(pack.dict);
            Random rnd = new Random(7);
            List<String> words = sample(pack.dict, l, rnd, 400);
            int same = 0, setSame = 0, keys = 0, reordered = 0;
            long tOn = 0, tOff = 0;
            for (String w : words) {
                String key = mutate(w, l, rnd);
                if (key == null || !cr.canCorrect(key) || pack.dict.contains(key)) continue;
                keys++;
                ErrorModel.ON = false;
                long t0 = System.nanoTime();
                List<String> o = cr.candidates(key, 3, sc);
                long t1 = System.nanoTime();
                List<String> ref = reference(cr, l, key, 3, sc);
                List<String> oAll = cr.candidates(key, 1000, sc);
                ErrorModel.ON = true;
                long t2 = System.nanoTime();
                List<String> n = cr.candidates(key, 3, sc);
                long t3 = System.nanoTime();
                List<String> nAll = cr.candidates(key, 1000, sc);
                tOff += t1 - t0; tOn += t3 - t2;
                if (o.equals(ref)) same++;
                if (new HashSet<>(oAll).equals(new HashSet<>(nAll))) setSame++;
                if (!o.equals(n)) reordered++;
            }
            expect(keys > 200, l + ": tekshirilgan kalitlar " + keys);
            expect(same == keys, l + ": ON = false — 2.0 gacha algoritm bilan bir xil " + same + "/" + keys);
            expect(setSame == keys, l + ": nomzodlar to'plami o'zgarmaydi (faqat tartib) " + setSame + "/" + keys);
            System.out.printf("%s: %d kalit, tartibi o'zgargan %d; candidates o'rtacha %.3f → %.3f ms%n", l, keys, reordered, tOff / 1e6 / keys, tOn / 1e6 / keys);
            expect(tOn <= tOff * 2 + keys * 100_000L, l + ": ErrorModel sekin");

            // lug'atdagi so'z — tuzatish yo'q (ON true/false bir xil)
            Predictor p = new Predictor();
            p.use(pack);
            p.words = PersonalWords.inMemory();
            p.phrases = PersonalPhrases.inMemory();
            int fixed = 0;
            for (String w : words.subList(0, 150)) {
                ErrorModel.ON = false;
                if (!p.corrections(w, 3).isEmpty()) fixed++;
                ErrorModel.ON = true;
                if (!p.corrections(w, 3).isEmpty()) fixed++;
            }
            expect(fixed == 0, l + ": lug'atdagi so'zga tuzatish " + fixed);
            // MorphFix (oraliqli candidates) — bonussiz: ON qiymatiga bog'liq emas
            if (l == Lang.UZ) {
                int diff = 0;
                for (String w : words.subList(0, 150)) {
                    String key = mutate(w, l, rnd);
                    if (key == null || !cr.canCorrect(key)) continue;
                    ErrorModel.ON = false;
                    List<String> mo = cr.candidates(key, 5, sc, 1, key.length());
                    ErrorModel.ON = true;
                    if (!mo.equals(cr.candidates(key, 5, sc, 1, key.length()))) diff++;
                }
                expect(diff == 0, "MorphFix uchun oraliqli candidates ErrorModel'siz: " + diff);
            }
        }

        // --- 4. haqiqiy misollar (uz to'liq paket)
        LanguagePack uz = LanguagePack.load(Lang.UZ, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
        Predictor p = new Predictor();
        p.use(uz);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        // ErrorEval dev misollari: xato modelisiz to'g'ri so'z o'rtada emas edi
        for (String[] t : new String[][]{{"xudi", "xuddi"}, {"tallab", "talab"}, {"noziq", "nozik"}, {"biradi", "beradi"}, {"direktore", "direktori"}}) {
            ErrorModel.ON = false;
            List<String> r0 = Arrays.asList(p.predict(Predictor.context(t[0]), 3));
            ErrorModel.ON = true;
            List<String> r = Arrays.asList(p.predict(Predictor.context(t[0]), 3));
            expect(!r.isEmpty() && r.get(0).equals(t[1]) && !r0.get(0).equals(t[1]) && r0.contains(t[1]),
                    t[0] + " → " + t[1] + " birinchi: " + r + " (oldin " + r0 + ")");
        }
        ErrorModel.ON = true;

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }

    /** Predictor.scorer kabi (shaxsiysiz): ln(1 + f), lug'atda yo'q — rad. */
    static Corrector.Scorer scorer(final Suggester d) {
        return new Corrector.Scorer() {
            @Override public double score(String key) {
                int f = d.freq(key);
                return f < 0 ? -1 : Math.log(1 + f);
            }
        };
    }

    /** Lug'atdan ≥ 4 harfli, f ≥ 1, tuzatish alifbosidagi so'zlar. */
    static List<String> sample(Suggester d, Lang l, Random rnd, int n) {
        List<String> all = new ArrayList<>();
        for (char c : l.alphabet.toCharArray()) {
            if (c == '\'') continue;
            for (String w : d.suggest(String.valueOf(c), 60)) {
                String k = l.canonical(w);
                if (k.length() >= 4 && d.freq(k) >= 1) all.add(k);
            }
        }
        Collections.shuffle(all, rnd);
        return all.subList(0, Math.min(n, all.size()));
    }

    /** Tasodifiy 1-tahrir: xato modeli juftlari yoki istalgan harf (o'chirish/qo'shish/almashtirish). */
    static String mutate(String w, Lang l, Random rnd) {
        int i = rnd.nextInt(w.length());
        char c = l.alphabet.charAt(rnd.nextInt(l.alphabet.length()));
        switch (rnd.nextInt(4)) {
            case 0: return w.substring(0, i) + w.substring(i + 1);
            case 1: return w.substring(0, i) + c + w.substring(i);
            case 2: return w.substring(0, i) + w.charAt(i) + w.substring(i);         // qo'shaloqlash
            default: return w.substring(0, i) + c + w.substring(i + 1);
        }
    }

    /** 2.0 gacha bo'lgan Corrector.candidates (faqat qo'shni tugma bonusi) — nusxa, ON = false bilan solishtirish uchun. */
    static List<String> reference(Corrector cr, Lang l, String key, int n, Corrector.Scorer scorer) {
        final Map<String, Double> best = new HashMap<>();
        String alphabet = l.alphabet;
        int len = key.length();
        char[] w = key.toCharArray();
        StringBuilder sb = new StringBuilder(len + 1);
        for (int i = 0; i < len; i++) {
            sb.setLength(0); sb.append(w, 0, i).append(w, i + 1, len - i - 1);
            consider(sb.toString(), 0, key, scorer, best);
        }
        for (int i = 0; i + 1 < len; i++) {
            if (w[i] == w[i + 1]) continue;
            sb.setLength(0); sb.append(w);
            sb.setCharAt(i, w[i + 1]); sb.setCharAt(i + 1, w[i]);
            consider(sb.toString(), 0, key, scorer, best);
        }
        for (int i = 0; i < len; i++)
            for (int k = 0; k < alphabet.length(); k++) {
                char ch = alphabet.charAt(k);
                if (ch == w[i]) continue;
                sb.setLength(0); sb.append(w);
                sb.setCharAt(i, ch);
                consider(sb.toString(), cr.isAdjacent(w[i], ch) ? Corrector.ADJACENT_BONUS : 0, key, scorer, best);
            }
        for (int i = 0; i <= len; i++)
            for (int k = 0; k < alphabet.length(); k++) {
                sb.setLength(0); sb.append(w, 0, i).append(alphabet.charAt(k)).append(w, i, len - i);
                consider(sb.toString(), 0, key, scorer, best);
            }
        List<String> out = new ArrayList<>(best.keySet());
        Collections.sort(out, new Comparator<String>() {
            @Override public int compare(String x, String y) {
                int c = Double.compare(best.get(y), best.get(x));
                return c != 0 ? c : x.compareTo(y);
            }
        });
        return out.size() > n ? new ArrayList<>(out.subList(0, n)) : out;
    }

    private static void consider(String cand, double bonus, String key, Corrector.Scorer scorer, Map<String, Double> best) {
        if (cand.length() < 2 || cand.equals(key)) return;
        if (cand.charAt(0) == '\'' || cand.charAt(cand.length() - 1) == '\'') return;
        Double old = best.get(cand);
        if (old != null && old >= 0 && bonus == 0) return;
        double s = scorer.score(cand);
        if (s < 0) return;
        s += bonus;
        if (old == null || s > old) best.put(cand, s);
    }
}
