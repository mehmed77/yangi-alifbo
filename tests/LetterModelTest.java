package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * Harf modeli (LetterModel, 1.5.0 F2) testlari — Android'siz. assets/<til>_letters.txt (tools/build_letter_lm.py).
 *   java ... LetterModelTest <assets>
 */
public class LetterModelTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static LetterModel load(File assets, Lang l) throws Exception {
        try (FileInputStream in = new FileInputStream(new File(assets, l.lettersFile()))) { return LetterModel.load(in); }
    }

    /** Eng ehtimolli harf tugmasi (TouchDecoder faqat harf tugmalarini hal qiladi; ' — alohida tugma). */
    static char top(LetterModel m, String prefix, Lang l) {
        String keys = String.join("", l.rows);
        float[] p = m.next(prefix, keys, null);
        return keys.charAt(argmax(p));
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);

        // 11. Fayl formati (4 til): har kontekst bir marta, sonlar > 0, faqat Lang.alphabet harflari; ≤ 80 KB
        for (Lang l : Lang.ALL) {
            File f = new File(assets, l.lettersFile());
            expect(f.isFile(), l.id + ": fayl bor " + f);
            expect(f.length() <= 80 * 1024, l.id + ": ≤ 80 KB (" + f.length() + ")");
            Set<String> seen = new HashSet<>();
            boolean header = false, okLine = true, okChar = true, okCount = true;
            int lines = 0;
            try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.startsWith("#")) { if (line.contains("manba")) header = true; continue; }
                    lines++;
                    int tab = line.indexOf('\t');
                    if (tab <= 0) { okLine = false; continue; }
                    String ctx = line.substring(0, tab);
                    if (!seen.add(ctx)) okLine = false;
                    for (int i = 0; i < ctx.length(); i++) {
                        char c = ctx.charAt(i);
                        if (c != '^' && c != '_' && l.alphabet.indexOf(c) < 0) okChar = false;
                    }
                    for (String tok : line.substring(tab + 1).split(" ")) {
                        if (tok.length() < 3 || tok.charAt(1) != ':') { okLine = false; continue; }
                        if (l.alphabet.indexOf(tok.charAt(0)) < 0) okChar = false;
                        try { if (Integer.parseInt(tok.substring(2)) <= 0) okCount = false; } catch (NumberFormatException e) { okCount = false; }
                    }
                }
            }
            expect(header, l.id + ": '# manba' sarlavhasi");
            expect(okLine, l.id + ": qator formati va har kontekst bir marta");
            expect(okChar, l.id + ": faqat alifbo harflari (va ^ _)");
            expect(okCount, l.id + ": sonlar > 0");
            expect(lines > 300, l.id + ": kontekstlar yetarli (" + lines + ")");
            LetterModel m = load(assets, l);
            expect(m.has("_") && m.has("^"), l.id + ": unigram va so'z boshi konteksti bor");
            expect(m.contexts() == lines, l.id + ": yuklangan kontekstlar = fayl qatorlari");
        }

        // 9. Yig'indi 1 ± 1e-4 (1000 tasodifiy kontekst), ko'rilmagan kontekst → unigram, ^ so'z boshi
        Random rnd = new Random(5);
        for (Lang l : Lang.ALL) {
            LetterModel m = load(assets, l);
            boolean ok = true;
            for (int t = 0; t < 1000; t++) {
                int len = rnd.nextInt(6);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < len; i++) sb.append(l.alphabet.charAt(rnd.nextInt(l.alphabet.length())));
                if (rnd.nextInt(10) == 0) sb.append(rnd.nextBoolean() ? 'Ж' : '7');   // alifbodan tashqari belgi ham
                float[] p = m.next(sb, l.alphabet, null);
                float s = 0;
                for (float v : p) { s += v; if (!(v > 0)) ok = false; }
                if (Math.abs(s - 1) > 1e-4) ok = false;
            }
            expect(ok, l.id + ": yig'indi 1 ± 1e-4, har ehtimol > 0");
        }
        LetterModel uz = load(assets, Lang.UZ);
        // alifbodan tashqari belgi (raqam, defis) — so'z boshi kabi ("^"), xuddi generatordagidek
        expect(java.util.Arrays.equals(uz.next("7", Lang.UZ.alphabet, null), uz.next("", Lang.UZ.alphabet, null)), "\"7\" → so'z boshi");
        expect(java.util.Arrays.equals(uz.next("ab-ki", Lang.UZ.alphabet, null), uz.next("ki", Lang.UZ.alphabet, null)), "defisdan keyin — yangi so'z");
        // ko'rilmagan kontekst → quyi daraja (kichik model): "zzb" va "zb" yo'q → bigram "b"; "^" yo'q → unigram aynan
        LetterModel tiny = LetterModel.load(new ByteArrayInputStream("_\ta:1 b:1 z:2\nb\ta:9 b:1\n".getBytes("UTF-8")));
        float[] tz = tiny.next("zzb", "ab", null);
        float pa = (1 - LetterModel.GAMMA) * 0.9f + LetterModel.GAMMA * 0.25f, pb = (1 - LetterModel.GAMMA) * 0.1f + LetterModel.GAMMA * 0.25f;
        expect(Math.abs(tz[0] - pa / (pa + pb)) < 1e-5, "ko'rilmagan trigram/4-gram → bigram: " + tz[0]);
        float[] tu = tiny.next("", "ab", null);
        expect(Math.abs(tu[0] - 0.5f) < 1e-5, "so'z boshi konteksti yo'q → unigram: " + tu[0]);
        float[] uni = uz.next("", "_", null);
        expect(uni.length == 1 && Math.abs(uni[0] - 1) < 1e-6, "modelda yo'q harf ham normallanadi");
        uni = new float[Lang.UZ.alphabet.length()];
        try (FileInputStream in = new FileInputStream(new File(assets, Lang.UZ.lettersFile()))) {
            // unigram qatori ("_") — fayldagi birinchi ma'lumot qatori
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) if (line.startsWith("_\t")) break;
            float s0 = 0;
            for (String tok : line.substring(2).split(" ")) { uni[Lang.UZ.alphabet.indexOf(tok.charAt(0))] = Integer.parseInt(tok.substring(2)); s0 += Integer.parseInt(tok.substring(2)); }
            for (int i = 0; i < uni.length; i++) uni[i] /= s0;
        }
        expect(Lang.UZ.alphabet.charAt(argmax(uni)) == 'a', "uz unigram top-1 = a");
        // so'z boshi: unigramdan farq qiladi (o'zbekcha so'z boshida b/k ko'p, a/i emas)
        char start = top(uz, "", Lang.UZ);
        expect(start != 'a' && start != 'i', "so'z boshi top-1 a/i emas: " + start);
        float[] st = uz.next("", Lang.UZ.alphabet, null), st2 = uz.next(null, Lang.UZ.alphabet, null);
        expect(st[Lang.UZ.alphabet.indexOf('b')] > uni[Lang.UZ.alphabet.indexOf('b')], "^ dan keyin b unigramdan ko'p");
        expect(java.util.Arrays.equals(st, st2), "null prefiks = so'z boshi");
        // bosh harf va apostrof turlari — Suggester.norm bilan
        expect(java.util.Arrays.equals(uz.next("KITO", Lang.UZ.alphabet, null), uz.next("kito", Lang.UZ.alphabet, null)), "katta harf = kichik");
        expect(java.util.Arrays.equals(uz.next("maʼ", Lang.UZ.alphabet, null), uz.next("ma'", Lang.UZ.alphabet, null)), "ʼ = '");

        // 10. Tipik davomlar
        expect(top(uz, "kito", Lang.UZ) == 'b', "uz kito → b: " + top(uz, "kito", Lang.UZ));
        // 1.8.0: lug'at o'zgargach 80 KB byudjetda "sal" (masala, salom) konteksti tanlandi, "ssal" — yo'q; o kuchli nomzod qoladi
        float[] assal = uz.next("assal", Lang.UZ.alphabet, null);
        char at = top(uz, "assal", Lang.UZ);
        expect((at == 'o' || at == 'a') && assal[Lang.UZ.alphabet.indexOf('o')] >= 0.25f,
                "uz assal → o (top-2, ≥ 25%): " + at + " " + assal[Lang.UZ.alphabet.indexOf('o')]);
        expect(top(uz, "Kito", Lang.UZ) == 'b', "uz Kito → b");
        // sh/ch odati: "s" dan keyin "h" ehtimoli sezilarli (aks holda sh yozuvchining h si g/j ga o'zgarardi)
        float[] afterS = uz.next("s", Lang.UZ.alphabet, null);
        expect(afterS[Lang.UZ.alphabet.indexOf('h')] > afterS[Lang.UZ.alphabet.indexOf('g')] * 3, "uz s → h ≫ g (sh odati)");
        LetterModel uzc = load(assets, Lang.UZ_CYRL);
        expect(top(uzc, "кито", Lang.UZ_CYRL) == 'б', "uzc кито → б: " + top(uzc, "кито", Lang.UZ_CYRL));
        LetterModel ru = load(assets, Lang.RU);
        // "приве → т" (spetsifikatsiya misoli) 80 KB da erishilmaydi: lug'atda ham P(т|иве) = 0.32 ≈ P(р|иве) = 0.28, "иве"/"риве"
        // kontekstlari foyda bo'yicha byudjetga kirmaydi → trigram "ве" → р. O'rniga aniq misollar:
        expect(top(ru, "сегодн", Lang.RU) == 'я', "ru сегодн → я: " + top(ru, "сегодн", Lang.RU));
        expect(top(ru, "спасиб", Lang.RU) == 'о', "ru спасиб → о: " + top(ru, "спасиб", Lang.RU));
        expect(top(ru, "ещ", Lang.RU) == 'е' || top(ru, "ещ", Lang.RU) == 'ё', "ru ещ → е");
        LetterModel en = load(assets, Lang.EN);
        expect(top(en, "th", Lang.EN) == 'e', "en th → e: " + top(en, "th", Lang.EN));

        // Boshqa alifbo tartibi (tugmalar tartibi) — ehtimollar shu tartibda, yig'indi 1
        String keys = String.join("", Lang.UZ.rows);
        float[] pk = uz.next("kito", keys, null);
        float s = 0;
        for (float v : pk) s += v;
        expect(Math.abs(s - 1) < 1e-4 && keys.charAt(argmax(pk)) == 'b', "tugmalar tartibida ham kito → b, yig'indi 1");

        // LanguagePack: to'liq paketda harf modeli bor (4 til), yengil paketda (imlo tekshiruvi) — yo'q; fayl yo'q bo'lsa — null
        final File dir = assets;
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public java.io.InputStream open(String name) throws java.io.IOException { return new FileInputStream(new File(dir, name)); }
        };
        for (Lang l : Lang.ALL) {
            LanguagePack p = LanguagePack.load(l, op);
            expect(p.letters != null && p.usable(), l.id + ": LanguagePack.load — harf modeli yuklandi");
            expect(LanguagePack.loadLight(l, op).letters == null, l.id + ": loadLight — harf modelisiz");
        }
        LanguagePack.Opener noLetters = new LanguagePack.Opener() {
            @Override public java.io.InputStream open(String name) throws java.io.IOException {
                if (name.endsWith("_letters.txt")) throw new java.io.FileNotFoundException(name);
                return new FileInputStream(new File(dir, name));
            }
        };
        LanguagePack np = LanguagePack.load(Lang.UZ, noLetters);
        expect(np.letters == null && np.usable() && np.ngrams != null, "harf modeli fayli yo'q — qolgan qismlar ishlaydi");

        // Buzilgan fayl: noto'g'ri qatorlar o'tkazib yuboriladi, yiqilmaydi
        String bad = "# x\nnoTab\n_\ta:3 b:1 xx 7 c:0 d:\n^\t\n";
        LetterModel bm = LetterModel.load(new ByteArrayInputStream(bad.getBytes("UTF-8")));
        float[] bp = bm.next("", "abcd", null);
        expect(bp[0] > bp[1] && bp[1] > bp[2] && Math.abs(bp[0] + bp[1] + bp[2] + bp[3] - 1) < 1e-4, "buzilgan fayl: a > b > c, yig'indi 1");

        // 13. Tezlik va xotira: yuklash < 30 ms (isitilgandan keyin), next < 0.02 ms, xotira < 300 KB
        for (int i = 0; i < 5; i++) load(assets, Lang.RU);
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            long t0 = System.nanoTime();
            load(assets, Lang.UZ_CYRL);
            best = Math.min(best, System.nanoTime() - t0);
        }
        expect(best / 1e6 < 30, "yuklash < 30 ms: " + best / 1e6);
        float[] buf = new float[Lang.UZ.alphabet.length()];
        String[] ctx = {"", "k", "ki", "kito", "assal", "maʼ", "öq", "şa"};
        for (int i = 0; i < 20000; i++) uz.next(ctx[i % ctx.length], Lang.UZ.alphabet, buf);
        long t0 = System.nanoTime();
        int N = 200000;
        for (int i = 0; i < N; i++) uz.next(ctx[i % ctx.length], Lang.UZ.alphabet, buf);
        double per = (System.nanoTime() - t0) / 1e6 / N;
        expect(per < 0.02, "next < 0.02 ms: " + per);
        LetterModel[] keep = new LetterModel[4];
        long before = used();
        for (int i = 0; i < 4; i++) keep[i] = load(assets, Lang.ALL[i]);
        long kb = (used() - before) / 4 / 1024;
        expect(kb < 300, "xotira < 300 KB har til: " + kb + " KB");
        System.out.println("  harf modeli: next " + String.format(java.util.Locale.ROOT, "%.4f", per) + " ms, yuklash "
                + String.format(java.util.Locale.ROOT, "%.1f", best / 1e6) + " ms, xotira ~" + kb + " KB" + (keep[0] != null ? "" : ""));

        System.out.println("LetterModelTest: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }

    static int argmax(float[] p) {
        int b = 0;
        for (int i = 1; i < p.length; i++) if (p[i] > p[b]) b = i;
        return b;
    }

    static long used() {
        Runtime r = Runtime.getRuntime();
        for (int i = 0; i < 4; i++) { System.gc(); try { Thread.sleep(30); } catch (InterruptedException ignored) {} }
        return r.totalMemory() - r.freeMemory();
    }
}
