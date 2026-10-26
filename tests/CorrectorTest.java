package uz.yangialifbo.keyboard;

import java.io.FileInputStream;
import java.util.Arrays;
import java.util.List;

/** Xato yozilgan so'zni tuzatish taklifi testlari (haqiqiy lug'at bilan). */
public class CorrectorTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static Predictor p;

    static List<String> sug(String typed) { return Arrays.asList(p.predict(Predictor.context(typed), 3)); }

    /** Takliflar qatorining o'rtasida (0-o'rin) aynan shu so'z */
    static void expectFirst(String typed, String... ok) {
        List<String> r = sug(typed);
        expect(!r.isEmpty() && Arrays.asList(ok).contains(r.get(0)), typed + " -> " + r + ", kutilgan: " + Arrays.toString(ok));
    }

    static void expectNoFix(String typed) {
        List<String> fix = p.corrections(Suggester.currentWord(typed), 3);
        expect(fix.isEmpty(), "yolg'on tuzatish: " + typed + " -> " + fix);
    }

    public static void main(String[] a) throws Exception {
        p = new Predictor();
        p.dict = Suggester.load(new FileInputStream(a[0]));
        p.block = Blocklist.load(new FileInputStream(a[1]));
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();

        // --- klaviatura qo'shniligi
        expect(Corrector.adjacent('a', 's') && Corrector.adjacent('s', 'a'), "a-s qo'shni");
        expect(Corrector.adjacent('q', 'a') && Corrector.adjacent('w', 'a'), "q/w - a qo'shni (qatorlar orasida)");
        expect(Corrector.adjacent('p', 'ö') && Corrector.adjacent('l', 'ğ') && Corrector.adjacent('m', 'ç'), "ö ğ ç qo'shni");
        // 1.5.1 (D-042): ş pastki qatorda (tutuq ' yonida) — 3-qatordagi ç bilan endi qo'shni emas
        expect(!Corrector.adjacent('ş', 'ç'), "ş pastki qatorda — ç bilan qo'shni emas");
        expect(!Corrector.adjacent('a', 'd') && !Corrector.adjacent('q', 'p') && !Corrector.adjacent('a', 'a'), "uzoq harflar qo'shni emas");

        // --- vazifadagi misollar
        expectFirst("kitbo", "kitob");
        expect(sug("kitbo").contains("kitboş"), "kam uchraydigan davom yon joyda qoladi: " + sug("kitbo"));
        expectFirst("maktb", "maktab");
        expectFirst("salomt", "salom", "salomat");
        expectNoFix("yaxşi");
        expectNoFix("Yaxşi");
        // --- yana misollar
        expectFirst("Kitbo", "Kitob");          // katta-kichik harf saqlanadi
        expectFirst("KITBO", "KITOB");
        expectFirst("Men kitbo", "kitob");      // kontekst bilan ham
        expectFirst("rahmta", "rahmat");
        expectFirst("yaxşu", "yaxşi");          // klaviaturada qo'shni harf (u-i)

        // --- yolg'on tuzatish yo'q
        for (String w : new String[]{"kitob", "maktab", "salom", "rahmat", "uçun", "bilan", "Toşkent", "ma'no", "öqituvçi", "ğalaba"})
            expectNoFix(w);
        expectNoFix("ki");                      // 3 harfdan qisqa
        expectNoFix("kit");                     // davomlari bor (kitob ...)
        expectNoFix("maktabla");                // davomi bor (maktablar)
        expectNoFix("привет");                  // o'zbekcha alifbo emas
        expectNoFix("abc1");
        expect(p.corrections("", 3).isEmpty(), "bo'sh so'z");
        // lug'atdagi 2000 ta eng ko'p ishlatiladigan so'z tuzatilmaydi
        int checked = 0;
        for (String pre : new String[]{"a", "b", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m", "n", "o", "p", "q", "r", "s", "t", "u", "v", "x", "y", "z", "ö", "ğ", "ş", "ç"})
            for (String w : p.dict.suggest(pre, 80)) {
                if (w.length() < 3) continue;
                checked++;
                if (!p.corrections(w, 3).isEmpty()) expectNoFix(w);
            }
        expect(checked > 1500, "tekshirilgan so'zlar: " + checked);

        // --- shaxsiy so'zlar
        p.words.learn("Ziyodaxon", false);
        p.words.learn("Ziyodaxon", false);
        expectNoFix("Ziyodaxon");               // shaxsiy lug'atda bor
        expectNoFix("Ziyoda");                  // shaxsiy davomi bor
        expectFirst("Ziyodaxn", "Ziyodaxon");   // shaxsiy so'z katta og'irlik bilan
        p.usePersonal = false;
        expect(!sug("Ziyodaxn").contains("Ziyodaxon"), "usePersonal=false — shaxsiy so'z taklif qilinmaydi");
        p.usePersonal = true;
        p.words.learn("Gulnozaxon", false);     // bir marta yozilgan, lug'atda yo'q — tuzatish sifatida chiqmaydi
        expect(!sug("Gulnozaxn").contains("Gulnozaxon"), "bir martalik shaxsiy so'z: " + sug("Gulnozaxn"));

        // --- yashirilgan va qo'pol so'zlar taklif qilinmaydi
        p.words.hide("kitob");
        expect(!sug("kitbo").contains("kitob"), "yashirilgan so'z: " + sug("kitbo"));
        p.words = PersonalWords.inMemory();
        expect(!sug("jalabx").contains("jalab") && !sug("jalabx").contains("jalablar"), "qo'pol so'z: " + sug("jalabx"));

        // --- sozlama o'chirilsa — tuzatish yo'q
        p.correct = false;
        expect(p.corrections("kitbo", 3).isEmpty(), "correct=false");
        p.correct = true;

        // --- emoji so'zni tugatadi va o'rganilmaydi
        expect(Suggester.currentWord("salom🙂").isEmpty(), "emojidan keyin so'z yo'q");
        expect(Predictor.context("salom 🙂 ").prev1 == null, "emoji kontekstni uzadi");
        expect(!PersonalWords.learnable("🙂"), "emoji o'rganilmaydi");

        // --- tezlik: bitta tekshiruv 2 ms dan oshmasin
        String[] typos = {"kitbo", "maktb", "salomt", "öqituvçilarimizn", "rahmta", "Toşkentd", "ğalabq", "qqqqqq"};
        for (int i = 0; i < 200; i++) for (String t : typos) p.corrections(t, 3);   // JIT qizishi
        long t0 = System.nanoTime();
        int runs = 0;
        for (int i = 0; i < 200; i++) for (String t : typos) { p.corrections(t, 3); runs++; }
        double ms = (System.nanoTime() - t0) / 1e6 / runs;
        System.out.printf("bitta tuzatish tekshiruvi: %.3f ms%n", ms);
        expect(ms < 2, "tuzatish sekin: " + ms + " ms");

        for (String s : new String[]{"kitbo", "maktb", "salomt", "rahmta", "yaxşu", "kelyapmz", "Assalomu alaykm"})
            System.out.println(s + " -> " + sug(s));
        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }
}
