package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 1.9.0 F1: morfologik tuzatish — MorphFix (lug'atda yo'q, lekin o'zak + qo'shimchalar zanjiri bo'lgan so'zdagi opechatka),
 * UzMorph.stem/stemAt ↔ analyzable, Suffixes.count, Suggester.find/hasPrefixFreq (lug'at tartibi), Predictor ulanishi
 * (bo'sh tuzatish o'rinlari, guard, atoqli ot, KATTA, morphFix=false, boshqa tillar), Lex tezlatmasi natijani o'zgartirmasligi,
 * top-n kesish (n = 1/2/4 ↔ n = 100), Suggester.narrow/exact, Suffixes.count(w, from), tezlik.
 *   java ... MorphFixTest <assets>
 */
public class MorphFixTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    /** Kichik lug'at — xarita ("so'z:chastota ..."). */
    static UzMorph.Dict map(String spec) {
        final Map<String, Integer> m = new HashMap<>();
        for (String t : spec.trim().split("\\s+")) { int c = t.lastIndexOf(':'); m.put(t.substring(0, c), Integer.parseInt(t.substring(c + 1))); }
        return new UzMorph.Dict() {
            @Override public int freq(String k) { Integer v = m.get(k); return v == null ? -1 : v; }
        };
    }

    static List<String> mf(String key, UzMorph.Dict d) { return MorphFix.candidates(key, Corrector.UZ, d, 4); }

    static LanguagePack load(final File assets, Lang lang) {
        return LanguagePack.load(lang, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
    }

    static Predictor predictor(LanguagePack pk) {
        Predictor p = new Predictor();
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        return p;
    }

    /** Lug'atdagi so'zga tasodifiy 1-tahrir (o'chirish, almashtirish, qo'shish, o'rin almashuvi); natija lug'atda bo'lmasa. */
    static String corrupt(String w, Random rnd, Suggester d) {
        String alpha = Lang.UZ.alphabet;
        for (int t = 0; t < 10; t++) {
            int i = rnd.nextInt(w.length());
            String out;
            switch (rnd.nextInt(4)) {
                case 0: out = w.substring(0, i) + w.substring(i + 1); break;
                case 1: out = w.substring(0, i) + alpha.charAt(rnd.nextInt(alpha.length() - 1)) + w.substring(i + 1); break;
                case 2: out = w.substring(0, i) + alpha.charAt(rnd.nextInt(alpha.length() - 1)) + w.substring(i); break;
                default: out = i + 1 < w.length() ? w.substring(0, i) + w.charAt(i + 1) + w.charAt(i) + w.substring(i + 2) : w;
            }
            if (!out.equals(w) && !d.contains(out)) return out;
        }
        return null;
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);

        // 1. Kichik lug'at: spetsifikatsiya misollari (zanjir jadvalisiz — faqat o'zak chastotasi va xato modeli)
        UzMorph.Dict d = map("kitob:500 işxona:40 oila:300 ket:150 ketmoq:200 yaxşi:900 masjid:3 bor:400 bormoq:50");
        expect(mf("kitobimdq", d).contains("kitobimda") && mf("kitobimdq", d).get(0).equals("kitobimda"), "kitobimdq → kitobimda: " + mf("kitobimdq", d));
        expect(!mf("kitoblarimgs", d).isEmpty() && mf("kitoblarimgs", d).get(0).equals("kitoblarimga"), "kitoblarimgs → kitoblarimga: " + mf("kitoblarimgs", d));
        expect(mf("işxonamizfa", d).contains("işxonamizga"), "işxonamizfa ⊃ işxonamizga (işxonamizda ham qo'shni): " + mf("işxonamizfa", d));
        expect(mf("ketayotganmisn", d).contains("ketayotganmisan"), "ketayotganmisn ⊃ ketayotganmisan: " + mf("ketayotganmisn", d));
        expect(!mf("yaxşiliq", d).isEmpty() && mf("yaxşiliq", d).get(0).equals("yaxşilik"), "yaxşiliq → yaxşilik (k/q xato modeli): " + mf("yaxşiliq", d));
        expect(mf("oilamizdagilsrga", d).contains("oilamizdagilarga"), "oilamizdagilsrga ⊃ oilamizdagilarga: " + mf("oilamizdagilsrga", d));

        // 2. Tegilmaydi
        expect(mf("kitob", d).isEmpty(), "lug'atdagi so'z");
        expect(mf("kitoblarimizda", d).isEmpty(), "o'zi to'g'ri shakl (wellFormed): " + mf("kitoblarimizda", d));
        expect(mf("masjidimdq", d).isEmpty(), "o'zak f < 20: " + mf("masjidimdq", d));
        expect(mf("kitq", d).isEmpty() && mf("borq", d).isEmpty(), "< 5 harf");
        expect(MorphFix.stemEnd("qwerty", d) == -1 && mf("qwerty", d).isEmpty(), "stemEnd −1, nomzod yo'q");
        expect(mf("kitob1mda", d).isEmpty(), "raqamli so'z (alifbodan tashqari)");
        expect(MorphFix.stemEnd("kitobimdq", d) == 5 && MorphFix.stemEnd("yurakimdq", map("yurak:30")) == 5
                && MorphFix.stemEnd("yuragimq", map("yurak:30")) == 5, "stemEnd: o'zak oxiri, k/g almashinuvi bilan");

        // 7. 2-bosqich (o'zak ichidagi xato) va uning uzunlik chegarasi
        expect(mf("kitpbimda", d).contains("kitobimda"), "kitpbimda → kitobimda: " + mf("kitpbimda", d));
        expect(mf("kitpblarimizdagi", d).isEmpty(), "15+ harfda 2-bosqich yo'q: " + mf("kitpblarimizdagi", d));
        expect(mf("kitpblarimizda", d).contains("kitoblarimizda"), "14 harfda 2-bosqich bor: " + mf("kitpblarimizda", d));

        // 5. Tartib: o'zagi chastotaliroq birinchi; teng holatda qo'shni tugma bonusi
        UzMorph.Dict d2 = map("tomir:30 temir:400");
        List<String> t = mf("tumirda", d2);
        expect(t.size() >= 2 && t.get(0).equals("temirda"), "chastotali o'zak birinchi (temirda > tomirda): " + t);
        expect(MorphFix.score("temirda", "tumirda", Corrector.UZ, d2) > MorphFix.score("tomirda", "tumirda", Corrector.UZ, d2), "score: o'zak f");
        expect(MorphFix.score("kitoblarimgi", "kitoblarimgs", Corrector.UZ, d) > 0
                && MorphFix.score("kitoblarimga", "kitoblarimgs", Corrector.UZ, d) > MorphFix.score("kitoblarimgi", "kitoblarimgs", Corrector.UZ, d),
                "score: qo'shni tugma (s→a) bonusi hal qiladi");
        expect(MorphFix.score("yaxşilik", "yaxşiliq", Corrector.UZ, d) > MorphFix.score("yaxşili", "yaxşiliq", Corrector.UZ, d), "score: k/q bonusi");
        expect(MorphFix.score("kitob", "kitobb", Corrector.UZ, d) < 0, "score: lug'at so'zi nomzod emas");

        // UzMorph.stem / stemAt
        expect("kitob".equals(UzMorph.stem("kitobimda", d)) && "ket".equals(UzMorph.stem("ketayotganmisan", d))
                && "yurak".equals(UzMorph.stem("yuragimda", map("yurak:30"))) && UzMorph.stem("qwerty", d) == null,
                "UzMorph.stem: ot, fe'l (-moq siz), k/g, yo'q");

        // ---- Haqiqiy uz paketi ----
        LanguagePack pk = load(assets, Lang.UZ);
        final Suggester dict = pk.dict;
        expect(dict.sorted(), "uz_words.txt norm tartibida (Suggester.find birinchi o'rinni tekshiradi)");
        for (Lang l : new Lang[]{Lang.UZ_CYRL, Lang.RU, Lang.EN}) {
            Suggester s = Suggester.load(new FileInputStream(new File(assets, l.words)));
            expect(s.sorted(), l.words + " norm tartibida");
        }
        expect(dict.hasPrefixFreq("kitob", 20) && dict.hasPrefixFreq("kito", 20) && !dict.hasPrefixFreq("kitobqz", 0)
                && dict.hasPrefixFreq("kitob", 0) == (dict.contains("kitob") || dict.hasContinuation("kitob", 0)), "Suggester.hasPrefixFreq");
        int nlBad = 0;
        Random r0 = new Random(7);
        for (int i = 0; i < 300; i++) {
            String[] sg = dict.suggest(String.valueOf(Lang.UZ.alphabet.charAt(r0.nextInt(26))), 50);
            if (sg.length == 0) continue;
            String w = PersonalWords.key(sg[r0.nextInt(sg.length)]);
            if (w.length() < 4) continue;
            String h = w.substring(0, 3 + r0.nextInt(Math.max(1, w.length() - 3)));
            String nl = dict.nextLetters(h, MorphFix.MIN_STEM_F);
            for (int k = 0; k < Lang.UZ.alphabet.length(); k++) {
                char x = Lang.UZ.alphabet.charAt(k);
                if ((nl.indexOf(x) >= 0) != dict.hasPrefixFreq(h + x, MorphFix.MIN_STEM_F)) nlBad++;
            }
        }
        expect(nlBad == 0, "Suggester.nextLetters ⇔ hasPrefixFreq(bosh + harf) (" + nlBad + ")");
        expect(pk.suffixes != null && pk.suffixes.count("larimga") > 0 && pk.suffixes.count("qwz") == 0, "Suffixes.count");
        UzMorph.Dict plain = new UzMorph.Dict() { @Override public int freq(String k) { return dict.freq(k); } };
        final Suggester sub20 = dict.subset(MorphFix.MIN_STEM_F);
        final MorphFix.Lex lexFull = new MorphFix.Lex() {
            @Override public int freq(String k) { return dict.freq(k); }
            @Override public Suggester frequent() { return sub20; }
        };
        // Predictor dagidek: f ≥ MIN_STEM_F so'rovlari paketdagi kichik nusxadan (LanguagePack.stems)
        final Suggester stems = pk.stems;
        expect(stems != null && stems.size() > 1000 && stems.size() < 20000 && stems.sorted(), "LanguagePack.stems: f ≥ 20 nusxa ("
                + (stems == null ? 0 : stems.size()) + " so'z)");
        MorphFix.Lex lex = new MorphFix.Lex() {
            @Override public int freq(String k) { return dict.freq(k); }
            @Override public Suggester frequent() { return stems; }
        };

        // So'zlar namunasi (lug'atdan, ≥ 5 harf) va ularning buzilgan shakllari
        List<String> words = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(new File(assets, "uz_words.txt")), "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) {
                int tab = line.indexOf('\t');
                if (tab >= 5) words.add(PersonalWords.key(line.substring(0, tab)));
            }
        }
        Random rnd = new Random(42);
        // 4. UzMorph.stem ↔ analyzable (2000 lug'at so'zi + 2000 buzilgan shakl)
        int mismatch = 0, analyzed = 0;
        for (int i = 0; i < 4000; i++) {
            String w = words.get(rnd.nextInt(words.size()));
            if (i % 2 == 1) { w = corrupt(w, rnd, dict); if (w == null) continue; }
            boolean an = UzMorph.analyzable(w, plain);
            if ((UzMorph.stem(w, plain) != null) != an) { mismatch++; if (mismatch < 4) System.out.println("  stem≠analyzable: " + w); }
            if (an) analyzed++;
        }
        expect(mismatch == 0 && analyzed > 500, "UzMorph.stem != null ⇔ analyzable (" + mismatch + " farq, tahlil qilingan " + analyzed + ")");

        // 3 va Lex: nomzodlar lug'atda yo'q, wellFormed, f ≥ 20 o'zakli, takrorsiz, ≤ n; Lex bilan va Lex'siz — aynan bir xil
        List<String> keys = new ArrayList<>();
        while (keys.size() < 1500) {
            String w = words.get(rnd.nextInt(words.size()));
            String bad = corrupt(w, rnd, dict);
            if (bad != null && bad.length() >= MorphFix.MIN_LEN) keys.add(bad);
        }
        int bad3 = 0, diffLex = 0, nonEmpty = 0;
        for (String k : keys) {
            List<String> x = MorphFix.candidates(k, pk.corrector, lex, pk.suffixes, 4);
            List<String> y = MorphFix.candidates(k, pk.corrector, plain, pk.suffixes, 4);
            List<String> x0 = MorphFix.candidates(k, pk.corrector, lex, 4), y0 = MorphFix.candidates(k, pk.corrector, plain, 4);
            List<String> xf = MorphFix.candidates(k, pk.corrector, lexFull, pk.suffixes, 4);
            if (!x.equals(y) || !x0.equals(y0) || !xf.equals(y)) { diffLex++; if (diffLex < 4) System.out.println("  Lex farqi: " + k + " " + x + " / " + y + " ; " + x0 + " / " + y0); }
            if (!x.isEmpty()) nonEmpty++;
            Set<String> seen = new HashSet<>();
            for (List<String> l : Arrays.asList(x, x0)) {
                seen.clear();
                if (l.size() > 4) bad3++;
                for (String c : l)
                    if (dict.contains(c) || !Suffixes.wellFormed(c, plain) || MorphFix.stemScoreFreq(c, plain) < MorphFix.MIN_STEM_F || !seen.add(c)) {
                        bad3++;
                        if (bad3 < 4) System.out.println("  noto'g'ri nomzod: " + k + " → " + c);
                    }
            }
        }
        expect(bad3 == 0, "nomzodlar: lug'atda yo'q, wellFormed, o'zak f ≥ 20, takrorsiz, ≤ n (" + bad3 + ")");
        expect(diffLex == 0, "Lex tezlatmasi natijani o'zgartirmaydi (" + diffLex + " farq / " + keys.size() + ")");
        expect(nonEmpty > 50, "haqiqiy lug'atda nomzodlar bor (" + nonEmpty + " / " + keys.size() + ")");
        // 1.9.0 F1 tezlatma: top-n kesish (n ≤ 64) natijani o'zgartirmaydi — n = 100 (kesishsiz) ro'yxatining boshi bilan bir xil
        int topBad = 0;
        for (int i = 0; i < 600; i++) {
            String k = keys.get(i);
            List<String> all = MorphFix.candidates(k, pk.corrector, lex, pk.suffixes, 100);
            for (int n : new int[]{1, 2, 4}) {
                List<String> got = MorphFix.candidates(k, pk.corrector, lex, pk.suffixes, n);
                if (!got.equals(all.subList(0, Math.min(n, all.size())))) { topBad++; if (topBad < 4) System.out.println("  top-n farqi: " + k + " n=" + n + " " + got + " / " + all); }
            }
        }
        expect(topBad == 0, "top-n kesish: n = 1/2/4 natijasi n = 100 boshi bilan bir xil (" + topBad + ")");
        // Suggester.narrow/exact — bosh oralig'i hasPrefixFreq/freq bilan bir xil; Suffixes.count(w, from) = count(w.substring(from))
        int narrowBad = 0, countBad = 0;
        Random rn = new Random(7);
        for (int it = 0; it < 3000; it++) {
            String w = it % 3 == 0 ? keys.get(rn.nextInt(keys.size())) : words.get(rn.nextInt(words.size()));
            long rg = stems.range();
            for (int dd = 0; dd < w.length(); dd++) {
                rg = stems.narrow(rg, dd, w.charAt(dd));
                String h = w.substring(0, dd + 1);
                boolean live = (int) (rg >>> 32) < (int) rg;
                if (live != stems.hasPrefixFreq(h, 0) || stems.exact(rg, dd + 1) != stems.freq(h)) narrowBad++;
            }
            for (int from = 0; from <= w.length(); from++) {
                String s = w.substring(from);
                int want = 0;                                          // mustaqil hisob: jadval qatorlari bo'yicha
                for (int i = 0; i < pk.suffixes.size(); i++) if (pk.suffixes.chainAt(i).equals(s)) want += pk.suffixes.countAt(i);
                if (pk.suffixes.count(w, from) != want || pk.suffixes.count(s) != want) countBad++;
            }
        }
        for (int i = 0; i < pk.suffixes.size(); i++) {             // har bir jadval zanjiri (N va V qatorlari yig'indisi)
            String s = pk.suffixes.chainAt(i);
            int want = 0;
            for (int q = 0; q < pk.suffixes.size(); q++) if (pk.suffixes.chainAt(q).equals(s)) want += pk.suffixes.countAt(q);
            if (pk.suffixes.count("kitob" + s, 5) != want || pk.suffixes.count(s) != want) countBad++;
        }
        expect(narrowBad == 0, "Suggester.narrow/exact ⇔ hasPrefixFreq/freq (" + narrowBad + ")");
        expect(countBad == 0 && pk.suffixes.count("xlarimga", 1) == pk.suffixes.count("larimga"), "Suffixes.count(w, from) (" + countBad + ")");
        // haqiqiy lug'at: spetsifikatsiya misoli
        List<String> real = MorphFix.candidates("kitobimdq", pk.corrector, lex, pk.suffixes, 3);
        expect(!real.isEmpty() && real.get(0).equals("kitobimda"), "haqiqiy lug'at: kitobimdq → kitobimda: " + real);

        // 6. Predictor ulanishi
        Predictor p = predictor(pk);
        String[] r = p.predict(Predictor.context("men kitobimdq"), 3);
        expect(r.length > 0 && r[0].equals("kitobimda"), "Predictor: o'rtada kitobimda: " + Arrays.toString(r));
        r = p.predict(Predictor.context("Kitobimdq"), 3);
        expect(r.length > 0 && r[0].equals("Kitobimda"), "Predictor: gap boshida bosh harf saqlanadi: " + Arrays.toString(r));
        expect(p.predict(Predictor.context("bu Kitobimdq"), 3).length == 0 || !Arrays.asList(p.predict(Predictor.context("bu Kitobimdq"), 3)).contains("Kitobimda"),
                "Predictor: gap o'rtasida bosh harfli (atoqli ot bo'lishi mumkin) — MorphFix yo'q");
        expect(!Arrays.asList(p.predict(Predictor.context("men KITOBIMDQ"), 3)).contains("KITOBIMDA"), "Predictor: BUTUNLAY KATTA — yo'q");
        // lug'at tuzatishi bor bo'lsa — u birinchi, MorphFix keyin (bo'sh o'rinlarda)
        int checked = 0, order = 0, guardBad = 0;
        for (String k : keys) {
            List<String> corr = p.corrections(k, 3);
            p.morphFix = false;
            List<String> old = p.corrections(k, 3);
            p.morphFix = true;
            if (!corr.subList(0, Math.min(corr.size(), old.size())).equals(old)) { order++; if (order < 4) System.out.println("  tartib: " + k + " " + old + " → " + corr); }
            if (corr.size() > old.size()) checked++;
            if (Suffixes.wellFormed(k, plain) && corr.size() > old.size()) guardBad++;
        }
        expect(order == 0, "lug'at tuzatishlari birinchi va o'zgarmaydi, MorphFix faqat qo'shadi (" + order + ")");
        expect(checked > 20, "MorphFix bo'sh o'rinlarni to'ldiradi (" + checked + ")");
        expect(guardBad == 0, "guard: to'g'ri tuzilgan so'zga MorphFix yo'q (" + guardBad + ")");
        expect(p.corrections("kitobimd", 3).isEmpty() || !p.corrections("kitobimd", 3).contains("kitobimi"),
                "yozilayotgan (tugallanadigan) so'z — guard (D-015/D-044): " + p.corrections("kitobimd", 3));
        // yashirilgan so'z taklif qilinmaydi
        Predictor ph = predictor(pk);
        ph.words.hide("kitobimda");
        expect(!ph.corrections("kitobimdq", 3).contains("kitobimda"), "yashirilgan so'z — MorphFix ham bermaydi: " + ph.corrections("kitobimdq", 3));
        // morphFix=false — natija MorphFix nomzodisiz (predict ham)
        p.morphFix = false;
        expect(p.predict(Predictor.context("men kitobimdq"), 3).length == 0, "morphFix=false: eski natija (bo'sh): "
                + Arrays.toString(p.predict(Predictor.context("men kitobimdq"), 3)));
        p.morphFix = true;
        // uzc/ru/en — o'zgarishsiz (UzMorph faqat uz)
        for (Lang l : new Lang[]{Lang.UZ_CYRL, Lang.RU, Lang.EN}) {
            Predictor q = predictor(load(assets, l));
            Predictor q0 = predictor(load(assets, l));
            q0.morphFix = false;
            int diff = 0;
            String[] probes = l == Lang.RU ? new String[]{"приветы", "дмоашний", "работаюшь"} : l == Lang.EN
                    ? new String[]{"helllo", "wroking", "beautifull"} : new String[]{"китобимдқ", "бораяпмн", "яхшиликд"};
            for (String s : probes) if (!Arrays.equals(q.predict(Predictor.context(s), 3), q0.predict(Predictor.context(s), 3))) diff++;
            expect(diff == 0, l.id + ": morphFix ta'sir qilmaydi");
        }

        // 8. Tezlik (haqiqiy uz paketi, Predictor bilan bir xil Lex): 1000 buzilgan so'z
        for (int w = 0; w < 2; w++) for (String k : keys) MorphFix.candidates(k, pk.corrector, lex, pk.suffixes, 4);    // JIT qizishi
        // 3 o'lchov, har ko'rsatkichning eng yaxshisi (JVM: GC pauzasi bitta chaqiruvga tushib qolishi mumkin)
        double avg = 1e9, p95 = 1e9, max = 1e9;
        for (int pass = 0; pass < 3; pass++) {
            long[] ts = new long[1000];
            for (int i = 0; i < ts.length; i++) {
                String k = keys.get(i);
                long t0 = System.nanoTime();
                MorphFix.candidates(k, pk.corrector, lex, pk.suffixes, 4);
                ts[i] = System.nanoTime() - t0;
            }
            long sum = 0;
            for (long x : ts) sum += x;
            Arrays.sort(ts);
            avg = Math.min(avg, sum / 1e6 / ts.length);
            p95 = Math.min(p95, ts[(int) (ts.length * 0.95)] / 1e6);
            max = Math.min(max, ts[ts.length - 1] / 1e6);
        }
        System.out.printf("  MorphFix.candidates: o'rtacha %.3f ms, p95 %.3f ms, maks %.2f ms%n", avg, p95, max);
        expect(avg < 0.5 && p95 < 1.5 && max < 10, String.format("tezlik: o'rtacha %.3f < 0.5, p95 %.3f < 1.5, maks %.2f < 10 ms", avg, p95, max));

        System.out.println("MorphFixTest: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }
}
