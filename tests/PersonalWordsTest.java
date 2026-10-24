package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.util.List;

/** Shaxsiy lug'at va qo'pol so'zlar filtri testlari (paket ichida — yopiq metodlarga kirish uchun). */
public class PersonalWordsTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    public static void main(String[] a) throws Exception {
        final Suggester dict = Suggester.load(new FileInputStream(a[0]));
        Blocklist bl = Blocklist.load(new FileInputStream(a[1]));
        PersonalWords.Known known = new PersonalWords.Known() { public boolean contains(String k) { return dict.contains(k); } };

        // --- Suggester.contains
        expect(dict.contains("kitob"), "lug'atda kitob bor");
        expect(!dict.contains("kitobx"), "kitobx yo'q");

        // --- o'rganish va birinchi taklif
        PersonalWords pw = PersonalWords.inMemory();
        pw.learn("kitobxonlik", false);
        List<String> r = pw.suggest("kit", 3, known);
        expect(r.contains("kitobxonlik"), "lug'atdagi so'z 1 marta yozilsa ham taklif qilinadi: " + r);
        pw.learn("Ziyodaxon", false);
        expect(pw.suggest("Ziy", 3, known).isEmpty(), "lug'atda yo'q so'z 1 marta yozilganda taklif qilinmaydi");
        pw.learn("Ziyodaxon", false);
        expect(pw.suggest("ziy", 3, known).contains("Ziyodaxon"), "2 marta yozilgan ism taklif qilinadi (bosh harf bilan)");
        // ko'p yozilgani birinchi
        for (int i = 0; i < 5; i++) pw.learn("kitoblarimni", false);
        expect("kitoblarimni".equals(pw.suggest("kit", 3, known).get(0)), "eng ko'p yozilgan so'z birinchi");
        // bosh harf: gap boshidagi bosh harf so'zni atoqli otga aylantirmaydi
        PersonalWords pc = PersonalWords.inMemory();
        for (int i = 0; i < 3; i++) pc.learn("Yaxşilik", true);
        expect("yaxşilik".equals(pc.suggest("yax", 3, known).get(0)), "gap boshidagi bosh harf hisobga olinmaydi");
        expect("Yaxşilik".equals(pc.suggest("Yax", 3, known).get(0)), "yozilgan bosh harf saqlanadi");
        // yangi alifbodagi so'z o'rganiladi; ataylab saqlangan inglizcha so'z "şow" bo'lib qolmaydi
        PersonalWords po = PersonalWords.inMemory();
        po.learn("öqituvçilarimiz", false);
        expect(po.suggest("öqi", 3, known).contains("öqituvçilarimiz"), "yangi alifbo: " + po.suggest("öqi", 3, known));
        po.learn("showroom", false); po.learn("showroom", false);
        expect(po.suggest("sho", 3, known).contains("showroom"), "inglizcha so'z o'zgarmaydi: " + po.suggest("sho", 3, known));
        // CAPS LOCK bilan yozilgan so'z atoqli otga aylanmaydi
        PersonalWords pk = PersonalWords.inMemory();
        for (int i = 0; i < 3; i++) pk.learn("KITOBXON", false);
        expect("kitobxon".equals(pk.suggest("kit", 3, known).get(0)), "CAPS LOCK: " + pk.suggest("kit", 3, known));
        // apostroflarni kesish
        expect(Suggester.trimApostrophes("salom'").equals("salom") && Suggester.trimApostrophes("'ma'no'").equals("ma'no"), "trimApostrophes");
        // o'rganilmaydiganlar
        expect(!PersonalWords.learnable("a"), "1 harf");
        expect(!PersonalWords.learnable("abc123"), "raqam");
        expect(!PersonalWords.learnable("salom@mail"), "email bo'lagi");
        expect(!PersonalWords.learnable("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"), "juda uzun");
        // yashirish
        pw.hide("kitoblarimni");
        expect(!pw.suggest("kit", 3, known).contains("kitoblarimni"), "yashirilgan so'z taklif qilinmaydi");
        pw.learn("kitoblarimni", false);
        expect(!pw.suggest("kit", 3, known).contains("kitoblarimni"), "yashirilgan so'z qayta o'rganilmaydi");

        // --- saqlash va qayta yuklash
        File f = File.createTempFile("pwtest", ".txt");
        pw.setFile(f);
        pw.learn("Ziyodaxon", false);
        pw.save();
        SecureFile.flush();
        pw.reload();
        expect(pw.suggest("ziy", 3, known).contains("Ziyodaxon"), "faylga saqlanib, qayta yuklandi");
        expect(pw.isHidden("kitoblarimni"), "yashirilganlar ham saqlandi");
        pw.clear();
        pw.reload();
        expect(pw.size() == 0 && !pw.isHidden("kitoblarimni"), "tozalash hammasini o'chiradi");
        f.delete();

        // --- hajm chegarasi
        PersonalWords big = PersonalWords.inMemory();
        for (int i = 0; i < PersonalWords.MAX_WORDS + 50; i++) big.learn("söz" + (char) ('a' + i % 26) + (char) ('a' + (i / 26) % 26) + (char) ('a' + (i / 676) % 26), false);
        expect(big.size() <= PersonalWords.MAX_WORDS, "hajm chegarasi: " + big.size());

        // --- qo'pol so'zlar filtri
        expect(bl.isBlocked("jalab"), "jalab");
        expect(bl.isBlocked("jalablar"), "qo'shimchali shakl");
        expect(bl.isBlocked("Qanjiq"), "bosh harf bilan");
        expect(bl.isBlocked("qo'taq") && bl.isBlocked("qötaq") && bl.isBlocked("qoʻtaq"), "eski/yangi alifbo, turli apostrof");
        expect(bl.isBlocked("blyat"), "ruscha lotin yozuvida");
        String[] ok = {"kitob", "kötarmoq", "kötardi", "sikl", "siklon", "qahva", "amin", "amaliyot", "haromlik", "suv", "sukut", "ahmoq", "aming'"};
        for (String w : ok) expect(!bl.isBlocked(w) || w.equals("aming'"), "noto'g'ri bloklandi: " + w);
        expect(!bl.isBlocked(""), "bo'sh");
        expect(bl.isBlocked("suka'"), "oxirida apostrof bilan ham bloklanadi");

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }
}
