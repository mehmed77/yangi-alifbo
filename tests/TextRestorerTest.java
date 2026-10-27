package uz.yangialifbo.keyboard;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 1.7.0 F1: butun matnni tiklash (TextRestorer) — Viterbi (bigram + o'ng kontekst), KEEP_BONUS, faqat belgi qo'shiladi,
 * atoqli ot, texnik tokenlar, shaxsiy/qo'pol so'zlar, ajratgichlar bayt-bayt, uzc, kursor xaritasi, tezlik.
 *   java ... TextRestorerTest <assets>
 */
public class TextRestorerTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static InputStream text(String s) throws IOException { return new ByteArrayInputStream(s.getBytes("UTF-8")); }

    /** Kichik lug'at: "so'z:chastota" juftlari, norm ko'rinish bo'yicha tartiblanadi (Suggester formati). */
    static Suggester dict(String... wf) throws IOException {
        List<String[]> l = new ArrayList<>();
        for (String s : wf) { int c = s.lastIndexOf(':'); l.add(new String[]{s.substring(0, c), s.substring(c + 1)}); }
        Collections.sort(l, new Comparator<String[]>() {
            @Override public int compare(String[] a, String[] b) { return PersonalWords.key(a[0]).compareTo(PersonalWords.key(b[0])); }
        });
        StringBuilder sb = new StringBuilder();
        for (String[] e : l) sb.append(e[0]).append('\t').append(e[1]).append('\n');
        return Suggester.load(text(sb.toString()));
    }

    static NgramModel ngrams(String... lines) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (String s : lines) sb.append(s).append('\n');
        return NgramModel.load(text(sb.toString()));
    }

    /** AlifboIME.restoreModel bilan bir xil adapter (shaxsiy — keep to'plami, qo'pol — rude to'plami). */
    static TextRestorer.Model model(final Suggester d, final NgramModel g, final Lang lang, final Set<String> keep, final Set<String> rude) {
        return new TextRestorer.Model() {
            String ck(String w) { return w.indexOf('\'') < 0 ? w : lang.canonical(w); }   // kalit allaqachon norm; <s> ham o'zgarmaydi
            @Override public int freq(String key) { return d.freq(key); }
            @Override public int count(String prev, String w) { return g == null ? 0 : g.count(ck(prev), ck(w)); }
            @Override public int total(String prev) { return g == null ? 0 : g.total(ck(prev)); }
            @Override public long totalFreq() { return d.totalFreq(); }
            @Override public boolean keep(String key) { return keep != null && keep.contains(key); }
            @Override public boolean rude(String key) { return rude != null && rude.contains(key); }
            @Override public boolean properForm(String key) { String f = d.form(key); return f != null && Character.isUpperCase(f.charAt(0)); }
            @Override public String form(String key) { String f = d.form(key); return f == null ? key : f; }
        };
    }

    static final Set<String> NO = new HashSet<>();

    static TextRestorer.Result run(Suggester d, NgramModel g, String t, boolean tutuq) {
        return TextRestorer.restore(t, Lang.UZ, SkeletonIndex.build(d, "uz"), model(d, g, Lang.UZ, NO, NO), tutuq);
    }

    static String r(Suggester d, NgramModel g, String t) { return run(d, g, t, false).text; }

    static void eq(String want, String got, String msg) { expect(want.equals(got), msg + ": «" + got + "» (kutilgan «" + want + "»)"); }

    static Set<String> set(String... s) { Set<String> h = new HashSet<>(); Collections.addAll(h, s); return h; }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        NgramModel none = ngrams();

        // 1. Oddiy tiklash, bosh harf saqlanadi, changed soni
        Suggester d1 = dict("özbekiston:100", "töğri:200", "yöl:80", "tanladi:10");
        TextRestorer.Result r1 = run(d1, none, "ozbekiston togri", false);
        eq("özbekiston töğri", r1.text, "1. ozbekiston togri");
        expect(r1.changed == 2, "1. changed == 2: " + r1.changed);
        eq("Özbekiston töğri", r(d1, none, "Ozbekiston togri"), "1. bosh harf");

        // 2. Bigram: gap→yöq ≫ gap→yoq (D-039); bir→oz bigrami bor — o'zgarmaydi
        Suggester d2 = dict("gap:50", "yöq:300", "yoq:40", "bir:500", "oz:60", "öz:400", "kuting:20");
        NgramModel g2 = ngrams("gap\t=200 yöq:149 yoq:5", "bir\t=300 oz:50 öz:3");
        eq("Gap yöq", r(d2, g2, "Gap yoq"), "2. Gap yoq");
        eq("bir oz kuting", r(d2, g2, "bir oz kuting"), "2. bir oz");

        // 3. O'ng kontekst: faqat yöl→tanladi bigrami bor; yolg'iz "yol" (chap kontekst — <s>) o'zgarmaydi
        Suggester d3 = dict("yol:30", "yöl:40", "tanladi:10", "uy:500");
        NgramModel g3 = ngrams("yöl\t=20 tanladi:10");
        eq("yöl tanladi", r(d3, g3, "yol tanladi"), "3. o'ng kontekst");
        eq("yol", r(d3, g3, "yol"), "3. o'ng kontekstsiz — yozilgan shakl");

        // 4. KEEP_BONUS: yozilgan f=10, variant f=40 — qoladi; f=60 — o'zgaradi
        eq("sav", r(dict("sav:10", "şav:40", "uy:500"), none, "sav"), "4. f=40 — qoladi");
        eq("şav", r(dict("sav:10", "şav:60", "uy:500"), none, "sav"), "4. f=60 — o'zgaradi");

        // 5. Belgi olib tashlanmaydi; tutuq
        Suggester d5 = dict("şox:5", "sox:1000", "soxta:500", "ma'no:100");
        eq("şox", r(d5, none, "şox"), "5. şox ↛ sox");
        eq("maʼno", r(d5, none, "maʼno"), "5. maʼno o'zgarmaydi");
        eq("maʼno", run(d5, none, "mano", true).text, "5. mano → maʼno (tutuq)");
        eq("ma'no", run(d5, none, "mano", false).text, "5. mano → ma'no");

        // 6. Atoqli ot: gap o'rtasida faqat lug'atda bosh harfli variant
        Suggester d6 = dict("röza:100", "Özbekiston:100", "keldi:50", "bugun:50");
        eq("Bugun Roza keldi", r(d6, none, "Bugun Roza keldi"), "6. Roza gap o'rtasida");
        eq("Bugun Özbekiston keldi", r(d6, none, "Bugun Ozbekiston keldi"), "6. Ozbekiston gap o'rtasida");
        eq("Röza keldi", r(d6, none, "Roza keldi"), "6. gap boshida — oddiy so'z");
        eq("Bugun, Roza keldi", r(d6, none, "Bugun, Roza keldi"), "6. verguldan keyin ham gap o'rtasi");
        eq("Bugun. Röza keldi", r(d6, none, "Bugun. Roza keldi"), "6. nuqtadan keyin — gap boshi");

        // 7. Tegilmaydi: KATTA, raqamli, @, #, URL, email
        Suggester d7 = dict("vöz:100", "öli:100", "özod:100", "töğri:100", "mail:100");
        String[] tech = {"VOZ", "oli1990", "@ozod", "#togri", "www.togri.uz", "ozod@mail.uz", "https://togri.uz/ozod", "togri_ozod"};
        for (String t : tech) eq(t, r(d7, none, t), "7. tegilmaydi");
        eq("söz: töğri", r(dict("töğri:100", "söz:100"), none, "söz: togri"), "7. oddiy so'z tiklanadi (nazorat)");
        eq("2-töğri", r(d7, none, "2-togri"), "7. chiziqcha bilan raqam — so'z tiklanadi");

        // 8. keep / rude
        Suggester d8 = dict("töğri:200", "yöq:300");
        eq("togri yöq", TextRestorer.restore("togri yoq", Lang.UZ, SkeletonIndex.build(d8, "uz"),
                model(d8, none, Lang.UZ, set("togri"), NO), false).text, "8. shaxsiy ≥ 2 — o'zgarmaydi");
        eq("togri yöq", TextRestorer.restore("togri yoq", Lang.UZ, SkeletonIndex.build(d8, "uz"),
                model(d8, none, Lang.UZ, NO, set("töğri")), false).text, "8. qo'pol variant — olinmaydi");

        // 9. Ajratgichlar bayt-bayt; vergul kontekstni uzadi
        Suggester d9 = dict("töğri:200", "yöq:300", "yoq:40", "özbek:100");
        eq("töğri,  yöq!\n\nözbek", r(d9, none, "togri,  yoq!\n\nozbek"), "9. ajratgichlar");
        eq("  «töğri» — yöq…\t", r(d9, none, "  «togri» — yoq…\t"), "9. tinish belgilari");
        Suggester d9b = dict("töğri:200", "yöq:30", "yoq:40");
        NgramModel g9 = ngrams("töğri\t=100 yöq:90");
        eq("töğri yöq", r(d9b, g9, "togri yoq"), "9. bigram ishlaydi");
        eq("töğri, yoq", r(d9b, g9, "togri, yoq"), "9. vergul kontekstni uzadi");
        eq("töğri - yöq", r(d9b, g9, "togri - yoq"), "9. chiziqcha kontekstni uzmaydi");

        // 10. uzc
        Suggester d10 = dict("қандай:200", "аҳвол:100", "маълумот:50", "ахвол:1");
        SkeletonIndex s10 = SkeletonIndex.build(d10, "uzc");
        TextRestorer.Model m10 = model(d10, none, Lang.UZ_CYRL, NO, NO);
        eq("қандай аҳвол", TextRestorer.restore("кандай ахвол", Lang.UZ_CYRL, s10, m10, true).text, "10. uzc");
        eq("Маълумот", TextRestorer.restore("Малумот", Lang.UZ_CYRL, s10, m10, true).text, "10. uzc ъ");

        // 11. map
        TextRestorer.Result same = run(d1, none, "salom dunyo", false);
        boolean id = true;
        for (int i = 0; i <= 11; i++) if (same.map(i) != i) id = false;
        expect(id && same.changed == 0, "11. o'zgarishsiz matn — map(i) == i");
        Suggester d11 = dict("ma'no:100", "tört:100");
        TextRestorer.Result r11 = run(d11, none, "mano tort", true);
        eq("maʼno tört", r11.text, "11. mano tort");
        expect(r11.map(5) == 6, "11. map(5) == 6: " + r11.map(5));
        expect(r11.map(2) == 5, "11. so'z ichida — so'z oxiri: " + r11.map(2));
        expect(r11.map(0) == 0, "11. map(0) == 0");
        expect(r11.map(9) == r11.text.length(), "11. matn oxiri: " + r11.map(9));

        // 12. mostlyScript
        expect(TextRestorer.mostlyScript("salom дўст", true), "12. lotin ≥ 50%");
        expect(!TextRestorer.mostlyScript("salom дўст", false), "12. kirill < 50%");
        expect(TextRestorer.mostlyScript("Кандай ahvol", false), "12. teng — kirill ham true");
        expect(!TextRestorer.mostlyScript("", true) && !TextRestorer.mostlyScript("", false), "12. bo'sh — false");
        expect(!TextRestorer.mostlyScript("12345 67", true), "12. faqat raqam — false");

        // 13. MAX_CHARS
        StringBuilder big = new StringBuilder();
        while (big.length() <= TextRestorer.MAX_CHARS) big.append("togri ");
        TextRestorer.Result r13 = run(d1, none, big.toString(), false);
        expect(r13.text.equals(big.toString()) && r13.changed == 0, "13. MAX_CHARS dan uzun — o'zgarishsiz");
        expect(TextRestorer.restore("togri", Lang.UZ, null, model(d1, none, Lang.UZ, NO, NO), false).text.equals("togri"),
                "13. indeks yo'q — o'zgarishsiz");

        // 14. Haqiqiy uz/uzc paketlari: ROADMAP misollari, tezlik, xotira
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
        LanguagePack uz = LanguagePack.load(Lang.UZ, op), uzc = LanguagePack.load(Lang.UZ_CYRL, op);
        TextRestorer.Model mu = model(uz.dict, uz.ngrams, Lang.UZ, NO, uz.block == null ? NO : null);
        String[][] real = {
                {"ozbekiston togri yol tanladi", "Özbekiston töğri yöl tanladi"},
                {"xayotimda birinchi marta", "hayotimda birinchi marta"},
                {"Gap yoq", "Gap yöq"},
                {"bir oz kuting", "bir oz kuting"},
                {"Men özbekman, ogli ham", "Men özbekman, öğli ham"},
        };
        for (String[] t : real) eq(t[1], TextRestorer.restore(t[0], Lang.UZ, uz.skel, mu, true).text, "14. uz: " + t[0]);
        TextRestorer.Model mc = model(uzc.dict, uzc.ngrams, Lang.UZ_CYRL, NO, NO);
        // ROADMAP misoli "ахволдасиз" lug'atda yo'q (na аҳволдасиз, na lotin ahvoldasiz) — lug'at so'zi bilan tekshiriladi
        eq("Қандай аҳвол", TextRestorer.restore("Кандай ахвол", Lang.UZ_CYRL, uzc.skel, mc, true).text, "14. uzc");
        eq("Qanday ahvol", Transliterator.convert(TextRestorer.restore("Кандай ахвол", Lang.UZ_CYRL, uzc.skel, mc, true).text),
                "14. uzc → yangi lotin");
        eq("oʻzbek", Transliterator.toOldLatin(TextRestorer.restore("ozbek", Lang.UZ, uz.skel, mu, true).text), "14. eski lotin tanlovi");

        // 14b. Yangi lug'at (1.7.0: 196 ta -moq fe'l, yy → y) bilan: -moq shakllari tiklanadi, lug'atdagi juftlar tegilmaydi
        // (yasamoq "yasash" va yaşamoq "yaşaş" — ikkalasi lug'atda; skelet bir xil, yozilgani saqlanadi — KEEP_BONUS)
        String[][] dict17 = {
                {"uy yasamoq oson emas", "uy yasamoq oson emas"},
                {"yaxşi yaşamoq kerak", "yaxşi yaşamoq kerak"},
                {"ozbek tilini organmoq", "özbek tilini örganmoq"},
                {"u kitobni oqimoqçi", "u kitobni öqimoqçi"},
                {"yangi kompyuter oldim", "yangi kompyuter oldim"},
                {"bu işni boşlamoq kerak", "bu işni boşlamoq kerak"},
        };
        for (String[] t : dict17) eq(t[1], TextRestorer.restore(t[0], Lang.UZ, uz.skel, mu, true).text, "14b. yangi lug'at: " + t[0]);
        expect(uz.dict.contains("kompyuter") && !uz.dict.contains("kompyyuter"), "14b. lug'atda kompyuter bor, kompyyuter yo'q (yy xatosi)");
        // AlifboIME.restoreText yo'li (Özbekça, "Aa" → yangi alifbo): avval Transliterator.convert(TO_NEW), keyin tiklash
        String oldIn = "Ozbek tilini o'rganmoq va boshlamoq kerak";
        eq("Özbek tilini örganmoq va boşlamoq kerak",
                TextRestorer.restore(Transliterator.convert(oldIn, Transliterator.TO_NEW, true), Lang.UZ, uz.skel, mu, true).text,
                "14b. restoreText: eski lotin → yangi + tiklash");

        String para = "ozbekiston togri yol tanladi va xalq bunga ishonadi gap yoq bir oz kuting men ogli bilan keldim "
                + "bugun havo juda yaxshi bolib turibdi maktabga borgan bolalar soz oyinlarini oynashdi ";
        StringBuilder sb = new StringBuilder();
        int words = 0;
        while (words < 1000) {
            for (String w : para.trim().split(" ")) { if (words++ >= 1000) break; sb.append(w).append(words % 12 == 0 ? ". " : " "); }
        }
        String thousand = sb.toString();
        for (int k = 0; k < 5; k++) TextRestorer.restore(thousand, Lang.UZ, uz.skel, mu, true);   // isitish
        long best = Long.MAX_VALUE;
        for (int k = 0; k < 5; k++) {
            long t0 = System.nanoTime();
            TextRestorer.restore(thousand, Lang.UZ, uz.skel, mu, true);
            best = Math.min(best, System.nanoTime() - t0);
        }
        System.out.printf("TextRestorer: 1000 so'z (%d belgi) — %.1f ms%n", thousand.length(), best / 1e6);
        expect(best < 50_000_000L, "14. 1000 so'z < 50 ms: " + best / 1e6 + " ms");
        java.lang.management.ThreadMXBean tm = java.lang.management.ManagementFactory.getThreadMXBean();
        if (tm instanceof com.sun.management.ThreadMXBean) {
            com.sun.management.ThreadMXBean st = (com.sun.management.ThreadMXBean) tm;
            long id0 = Thread.currentThread().getId(), b0 = st.getThreadAllocatedBytes(id0);
            TextRestorer.Result rr = TextRestorer.restore(thousand, Lang.UZ, uz.skel, mu, true);
            long alloc = st.getThreadAllocatedBytes(id0) - b0;
            System.out.printf("TextRestorer: vaqtinchalik xotira %d KB (tiklangan %d so'z)%n", alloc / 1024, rr.changed);
            expect(alloc < 1024 * 1024, "14. vaqtinchalik ajratish (jami, natija bilan) < 1 MB: " + alloc / 1024 + " KB");
        }

        System.out.println("TextRestorerTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
