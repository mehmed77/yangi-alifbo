package uz.yangialifbo.keyboard;

import java.util.Arrays;

/** 1.9.0 F3: özgarişni körsatuvçi takliflar — DiffMarks belgilari, TalkBack matni, belgi rangi kontrasti, tezlik (Android'siz). */
public class DiffMarksTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static void m(String typed, String shown, Lang l, int... want) {
        int[] got = DiffMarks.marks(typed, shown, l);
        expect(Arrays.equals(got, want), typed + " → " + shown + " (" + l + "): kutilgan " + Arrays.toString(want) + ", chiqdi " + Arrays.toString(got));
    }

    public static void main(String[] a) {
        Lang uz = Lang.UZ, uzc = Lang.UZ_CYRL, en = Lang.EN, ru = Lang.RU;
        // --- 1. tiklash: o'zgargan harf belgilanadi; "harf + apostrof → bitta harf" — bitta almashtirish
        m("togri", "töğri", uz, 1, 2);
        m("to'g'ri", "töğri", uz, 1, 2);
        m("toʻgʻri", "töğri", uz, 1, 2);
        m("xayot", "hayot", uz, 0);
        m("ozbekiston", "Özbekiston", uz, 0);
        m("yaxshimisiz", "yaxşimisiz", en, 3);    // CrossLang: en rejimida yozilgan o'zbekcha so'z
        m("yaxshimisiz", "yaxşimisiz", uz, 3);
        m("Togri", "Töğri", uz, 1, 2);

        // --- 2. tuzatish: almashtirilgan va qo'shilgan harf; faqat o'chirish — belgisiz
        m("kitobimdq", "kitobimda", uz, 8);
        m("rahmt", "rahmat", uz, 4);
        m("kitobb", "kitob", uz);
        m("maktabga", "maktabga", uz);
        m("teh", "the", en, 1, 2);                // o'rin almashuvi — ikkala harf
        m("slom", "salom", uz, 1);

        // --- 3. davom: sof davom va katta-kichik harf — belgisiz; yozilgan qism ichidagi o'zgarish — belgilanadi
        m("kit", "kitob", uz);
        m("tog", "töğri", uz, 1, 2);
        m("Kit", "kitob", uz);
        m("toşkent", "Toşkent", uz);
        m("o'z", "öz", uz, 0);

        // --- 4. yozuv va masofa
        m("ghbdtn", "привет", en);
        m("кандай", "қандай", uzc, 0);
        m("abc", "xyzuvw", uz);
        m("ёлка", "елка", ru);                     // ё → е — yagona ko'rinishda bir xil
        m("тoshkent", "Toşkent", uz);              // aralash yozuv (kirill т) — belgisiz
        m("", "kitob", uz);
        m("kitob", "", uz);
        m(null, "kitob", uz);
        m("abcdefghij", "zyxwvutsrq", uz);
        // masofa chegarasi: max(2, n/3)
        m("abcdef", "abxyzf", uz);                 // 3 > 2 — belgisiz
        m("abcdefghi", "abxyzfghi", uz, 2, 3, 4);  // 3 ≤ 3
        String long33 = "abcdefghijabcdefghijabcdefghijabc";
        m(long33, long33.replace('a', 'b'), uz);   // > 32 belgi — solishtirilmaydi
        m("kitob oldim", "kitob oldim", uz);
        m("kitoboldim", "kitob oldim", uz);        // qo'shilgan bo'sh joy — chizilmaydi

        // --- 5. spoken
        expect("ö, ğ".equals(DiffMarks.spoken("töğri", new int[]{1, 2})), "spoken: ö, ğ — " + DiffMarks.spoken("töğri", new int[]{1, 2}));
        expect("ö".equals(DiffMarks.spoken("öröm", new int[]{0, 2})), "spoken: takroriy harf bir marta");
        expect("ö".equals(DiffMarks.spoken("Özbekiston", new int[]{0})), "spoken: kichik harf");
        expect(DiffMarks.spoken("töğri", DiffMarks.NONE) == null, "spoken: NONE → null");
        expect(DiffMarks.spoken("töğri", null) == null, "spoken: null → null");
        expect(DiffMarks.spoken("ab", new int[]{5}) == null, "spoken: chegaradan tashqari indeks");

        // --- 6. tutuq: maʼno ↔ ma'no — belgisiz
        m("ma'no", "maʼno", uz);
        m("maʼno", "ma'no", uz);
        m("ma'no", "maʼnosi", uz);

        // natija o'sib boruvchi va shown chegarasida
        int[] r = DiffMarks.marks("tgori", "töğri", uz);
        boolean asc = true;
        for (int i = 0; i < r.length; i++) asc &= r[i] >= 0 && r[i] < 5 && (i == 0 || r[i] > r[i - 1]);
        expect(asc, "o'sib boruvchi indekslar: " + Arrays.toString(r));

        // --- belgi rangi: barcha mavzularda takliflar foni ustida ≥ 4.5:1 (matn kontrasti, WCAG 1.4.3)
        for (String[] t : Theme.ALL) {
            for (boolean night : new boolean[]{false, true}) checkColor(Theme.preset(t[0], night), t[0] + (night ? "/tun" : "/kun"));
        }
        Theme.ToneSource fake = new Theme.ToneSource() {
            @Override public int tone(String palette, int tone) {
                int v = 255 - Math.min(255, tone * 255 / 1000);
                int tint = palette.startsWith("accent") ? 0x30 : 0;
                return 0xFF000000 | (Math.max(0, v - tint) << 16) | (v << 8) | Math.min(255, v + tint);
            }
        };
        checkColor(Theme.dynamic(false, fake), "dynamic/kun");
        checkColor(Theme.dynamic(true, fake), "dynamic/tun");
        // urg'u rangi yetarli bo'lsa — o'zgarmaydi
        Theme dark = Theme.preset(Theme.DARK, true);
        if (Theme.contrast(dark.accent, dark.bg) >= 4.5) expect(DiffMarks.color(dark) == dark.accent, "dark: urg'u rangi o'zi");

        // --- 7. tezlik: 100 000 juft — o'rtacha < 0.05 ms
        String[][] pairs = {{"togri", "töğri"}, {"kitobimdq", "kitobimda"}, {"ozbekiston", "Özbekiston"}, {"kit", "kitob"},
                {"rahmt", "rahmat"}, {"yaxshimisiz", "yaxşimisiz"}, {"tog", "töğri"}, {"maktablarimizda", "maktablarimizdagi"}};
        int sink = 0;
        for (int i = 0; i < 20000; i++) sink += DiffMarks.marks(pairs[i % pairs.length][0], pairs[i % pairs.length][1], uz).length;
        long t0 = System.nanoTime();
        int N = 100000;
        for (int i = 0; i < N; i++) sink += DiffMarks.marks(pairs[i % pairs.length][0], pairs[i % pairs.length][1], uz).length;
        double ms = (System.nanoTime() - t0) / 1e6 / N;
        expect(ms < 0.05, "tezlik: " + ms + " ms/juft");
        System.out.printf("DiffMarks: %.4f ms/juft (%d)%n", ms, sink);

        System.out.println("DiffMarksTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }

    static void checkColor(Theme t, String name) {
        int c = DiffMarks.color(t);
        double k = Theme.contrast(c, t.bg);
        expect(k >= 4.5, name + ": belgi/fon kontrasti " + k);
        System.out.printf("  %-14s belgi #%06X  fon %.2f:1  urg'u %.2f:1%n", name, c & 0xFFFFFF, k, Theme.contrast(t.accent, t.bg));
    }
}
