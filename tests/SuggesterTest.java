import uz.yangialifbo.keyboard.Suggester;

import java.io.FileInputStream;
import java.util.Arrays;

/** Takliflar testi: haqiqiy lug'at fayli bilan. */
public class SuggesterTest {
    static int total, fails;

    static void expectContains(Suggester s, String prefix, String word) {
        total++;
        String[] r = s.suggest(prefix, 3);
        if (!Arrays.asList(r).contains(word)) { fails++; System.out.println("XATO: [" + prefix + "] -> " + Arrays.toString(r) + ", kutilgan: " + word); }
    }

    static boolean allStart(String[] r, String p) {
        if (r.length == 0) return false;
        for (String w : r) if (!w.startsWith(p)) return false;
        return true;
    }

    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    public static void main(String[] a) throws Exception {
        long t0 = System.nanoTime();
        Suggester s = Suggester.load(new FileInputStream(a[0]));
        long ms = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("lug'at: " + s.size() + " söz, yuklash " + ms + " ms");

        expectContains(s, "yax", "yaxşi");
        expectContains(s, "uç", "uçun");
        expectContains(s, "kera", "kerak");
        expectContains(s, "Yax", "Yaxşi");          // bosh harf saqlanadi
        expectContains(s, "YAX", "YAXŞI");          // hammasi katta
        expectContains(s, "töğ", "töğri");
        expect(allStart(s.suggest("ma'n", 3), "ma'no"), "ma'n -> ma'no...");
        expect(allStart(s.suggest("ma\u02BCn", 3), "ma'no"), "maʼn (U+02BC) -> ma'no...");
        expect(s.suggest("", 3).length == 0, "bo'sh prefiks");
        expect(s.suggest("qqqzzz", 3).length == 0, "mavjud bo'lmagan prefiks");
        for (String w : s.suggest("bil", 3)) expect(!w.equalsIgnoreCase("bil"), "aynan yozilgan so'z taklif qilinmasligi kerak");

        // Lug'at generatori (tools/build_dict.py): ь+ю/я/е/ё → bitta y; tuslangan fe'llarning -moq shakli (f ≥ 1, UzMorph uchun)
        expectContains(s, "kompyu", "kompyuter");
        expect(s.freq("kompyuter") > 0 && s.freq("intervyu") >= 0, "kompyuter (korpus chastotasi bilan), intervyu");
        for (String w : new String[]{"olmoq", "bilmoq", "sotmoq", "bormoq", "qöymoq", "demoq", "yozmoq", "qaytmoq", "öylamoq",
                "ölmoq", "öpmoq", "öçmoq", "oçmoq", "yuvmoq"})
            expect(s.freq(w) >= 1, "-moq fe'l lug'atda f ≥ 1: " + w + " " + s.freq(w));
        for (String w : new String[]{"olmamoq", "bilmamoq", "istamamoq", "bölarmoq"}) expect(s.freq(w) < 0, "inkor/sifatdosh -moq emas: " + w);
        expect(s.freq("ötmoq") < 0, "öt — ot ham (SHORT_VERB da yo'q), ötmoq qo'shilmaydi");
        int yy = 0;
        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(new FileInputStream(a[0]), "UTF-8"));
        for (String line; (line = br.readLine()) != null; )
            if (line.split("\t")[0].toLowerCase().matches(".*[bcdfghjklmnpqrstvxzşç]yy[aeiouö].*")) { yy++; System.out.println("yy: " + line); }
        br.close();
        expect(yy == 0, "undosh + yy + unli (kompyyuter) lug'atda yo'q: " + yy);

        // 1.8.0 (linguist T1): oddiy so'z faqat bosh harf bilan saqlanmaydi; atoqli otlar — bosh harf bilan
        for (String w : new String[]{"bilmadim", "korxona", "axir", "aytgança", "mabodo", "imtiyoz", "qumursqa", "borayapman",
                "kelibdi", "xöp", "onajon"}) {
            String[] got = s.suggest(w.substring(0, w.length() - 1), 20);
            boolean lower = false, cap = false;
            for (String g : got) { if (g.equals(w)) lower = true; if (g.equals(Character.toUpperCase(w.charAt(0)) + w.substring(1))) cap = true; }
            expect(lower && !cap, "kichik harf bilan: " + w + " " + java.util.Arrays.toString(got));
        }
        for (String w : new String[]{"Toşkent", "Moskva", "Hindiston", "Telegram", "Anna", "Respublikasida", "Özbekiston"}) {
            boolean ok = false;
            for (String g : s.suggest(w.toLowerCase().substring(0, w.length() - 1), 20)) if (g.equals(w)) ok = true;
            expect(ok, "bosh harf bilan qoladi: " + w);
        }
        // T2: uzlib viktorina shabloni ("Qay biri to'g'ri?") va STOP_NAMES — gap o'rtasidagi kichik harfli jon/tom sanaladi
        expect(s.freq("qay") >= 0 && s.freq("qay") < 50, "qay — shablon chastotasi yo'q: " + s.freq("qay"));
        expect(s.freq("biri") < 600 && s.freq("xatoliklar") < 50, "biri/xatoliklar — viktorinadan emas: " + s.freq("biri") + "/" + s.freq("xatoliklar"));
        expect(s.freq("jon") > 0 && s.freq("tom") > 0, "jon/tom (gap o'rtasida kichik harf) f > 0: " + s.freq("jon") + "/" + s.freq("tom"));
        boolean qayTop = false;
        for (String g : s.suggest("qa", 3)) if (g.equals("qay")) qayTop = true;
        expect(!qayTop, "qa → qay emas: " + java.util.Arrays.toString(s.suggest("qa", 3)));
        // T3: chat leksikasi (tools/extra_words_uz.txt), men/bu/siz dan yuqori emas
        for (String w : new String[]{"söm", "qalaysan", "qayerdasan", "yaxşimisan", "inşaalloh", "körişguncha", "kelayapman",
                "jönatdim", "akajon", "okey", "payme"})
            expect(s.freq(w) >= 10, "chat so'zi f ≥ 10: " + w + " " + s.freq(w));
        expect(s.freq("söm") < s.freq("siz") && s.freq("qalaysan") < s.freq("men"), "chat so'zlari men/siz dan past");

        expect(Suggester.currentWord("Salom, yax").equals("yax"), "currentWord 1");
        expect(Suggester.currentWord("ma'n").equals("ma'n"), "currentWord 2");
        expect(Suggester.currentWord("so'z ").equals(""), "currentWord 3");
        expect(Suggester.currentWord("'sa").equals("sa"), "currentWord 4");

        // tezlik: eng og'ir holat — 1 harfli prefiks
        long t1 = System.nanoTime();
        for (int i = 0; i < 200; i++) s.suggest("b", 3);
        double per = (System.nanoTime() - t1) / 1e6 / 200;
        System.out.printf("1 harfli prefiks: %.2f ms%n", per);
        expect(per < 20, "taklif juda sekin");
        for (String p : new String[]{"b", "o", "ş", "kit", "ğa", "Öz"}) System.out.println(p + " -> " + Arrays.toString(s.suggest(p, 3)));

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }
}
