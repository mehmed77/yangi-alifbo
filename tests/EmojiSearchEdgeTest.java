package uz.yangialifbo.keyboard;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/**
 * EmojiSearch chekka holatlari (1.6.0 F3): n = 0 / manfiy / MAX_RESULTS dan katta, bo'sh jadval, apostrof va bo'sh joyli
 * so'rovlar, juda uzun so'rov, uzc aralash yozuv, takror so'zlar, oxirgilar ro'yxatidagi axlat, holatsizlik, eng yomon tezlik.
 */
public class EmojiSearchEdgeTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static File assets;
    static EmojiKeywords load(String name) throws IOException {
        try (InputStream in = new FileInputStream(new File(assets, name))) { return EmojiKeywords.load(in); }
    }
    static EmojiKeywords text(String s) throws IOException {
        return EmojiKeywords.load(new ByteArrayInputStream(s.getBytes("UTF-8")));
    }
    static String[] q(EmojiKeywords kw, String query, Lang lang) {
        return EmojiSearch.search(kw, EmojiSearch.normalize(query, lang), 6, null, null);
    }
    static boolean has(String[] r, String e) { return Arrays.asList(r).contains(e); }
    static boolean hasAny(String[] r, String... es) { for (String e : es) if (has(r, e)) return true; return false; }
    static String show(String[] r) { return Arrays.toString(r); }
    static String n(String s, Lang l) { return EmojiSearch.normalize(s, l); }

    /** Istisno chiqmasligi: so'rov xavfsiz bajariladi (natija har qanday bo'lishi mumkin). */
    static boolean safe(EmojiKeywords kw, String norm, int k) {
        try { EmojiSearch.search(kw, norm, k, null, null); return true; }
        catch (RuntimeException e) { System.out.println("  istisno: [" + norm + "] " + e); return false; }
    }

    public static void main(String[] a) throws Exception {
        assets = new File(a[0]);
        EmojiKeywords uz = load("emoji_kw_uz.txt"), ru = load("emoji_kw_ru.txt"), en = load("emoji_kw_en.txt");
        List<String> rec = Arrays.asList("😀", "🙏", "🔥");

        // --- n chegaralari
        expect(EmojiSearch.search(uz, "yurak", 0, null, null).length == 0, "n=0 → bo'sh");
        expect(EmojiSearch.search(uz, "yurak", -5, null, null).length == 0, "n<0 → bo'sh");
        expect(EmojiSearch.search(uz, "", 0, null, rec).length == 0, "n=0, bo'sh so'rov → oxirgilar ham yo'q");
        expect(EmojiSearch.search(null, "", 0, null, rec).length == 0, "n=0, kw null");
        expect(EmojiSearch.search(uz, "", 2, null, rec).length == 2, "bo'sh so'rov, n=2 → 2 ta oxirgi");
        String[] big = EmojiSearch.search(uz, "ko", 1000, null, null);
        expect(big.length == EmojiSearch.MAX_RESULTS, "n=1000, ko'p natijali 'ko' → aynan MAX_RESULTS: " + big.length);
        String[] six = EmojiSearch.search(uz, "ko", 6, null, null);
        expect(Arrays.equals(six, Arrays.copyOf(big, 6)), "kichik n — katta n natijasining boshi (barqaror tartib)");
        String[] one = EmojiSearch.search(uz, "yurak", 1, null, null);
        expect(one.length == 1 && one[0].startsWith("❤"), "n=1 → faqat eng yaxshisi: " + show(one));

        // --- bo'sh jadval
        EmojiKeywords empty = text("");
        expect(empty.size() == 0, "bo'sh jadval o'lchami 0");
        expect(EmojiSearch.search(empty, "yurak", 6, null, null).length == 0, "bo'sh jadval → bo'sh");
        expect(EmojiSearch.search(empty, "yu", 6, null, null).length == 0, "bo'sh jadval, prefiks → bo'sh");
        expect(EmojiSearch.search(empty, "yurak qizil", 6, null, null).length == 0, "bo'sh jadval, ikki so'z → bo'sh");
        expect(EmojiSearch.search(empty, "", 6, null, rec).length == 3, "bo'sh jadval, bo'sh so'rov → oxirgilar");
        EmojiKeywords onlyComments = text("# izoh\n\n# yana\n");
        expect(onlyComments.size() == 0 && EmojiSearch.search(onlyComments, "izoh", 6, null, null).length == 0,
                "faqat izohli jadval → bo'sh");

        // --- apostrof va bo'sh joydan iborat so'rovlar: istisno yo'q, bo'sh yoki kichik natija
        String[] odd = {"'", "''", "' '", "ʼ", "‘’", "`", " ' yurak", "yurak '", "' ' '", "o'", "g'", "''''''''''''''''''''''''''''",
                        "-", "!!!", "\t\n", "😀", "😀 yurak", "123", "a1b2"};
        for (String s : odd)
            for (Lang l : Lang.ALL) {
                EmojiKeywords k = l == Lang.RU ? ru : l == Lang.EN ? en : uz;
                String norm;
                try { norm = n(s, l); } catch (RuntimeException e) { norm = null; System.out.println("  normalize istisno: " + s + " " + e); }
                expect(norm != null && safe(k, norm, 6), "g'alati so'rov xavfsiz: [" + s + "] " + l.id);
                if (norm != null) expect(norm.equals(norm.trim()) && !norm.contains("  "),
                        "normalize: chetda/ikki bo'sh joy yo'q: [" + s + "] → [" + norm + "] " + l.id);
            }
        expect(EmojiSearch.normalize("😀", Lang.UZ).isEmpty(), "faqat emoji so'rovi → bo'sh (harf emas)");
        expect(Arrays.equals(q(uz, " ' yurak", Lang.UZ), q(uz, "yurak", Lang.UZ)), "' yurak = yurak (yolg'iz apostrof so'z bermaydi)");
        expect(Arrays.equals(q(uz, "yurak '", Lang.UZ), q(uz, "yurak", Lang.UZ)), "yurak ' = yurak");
        expect(Arrays.equals(q(uz, "\tyurak\n", Lang.UZ), q(uz, "yurak", Lang.UZ)), "tab/yangi qator — bo'sh joy");
        expect(Arrays.equals(q(uz, "yurak,qizil", Lang.UZ), q(uz, "yurak qizil", Lang.UZ)), "vergul — so'z ajratuvchi");
        // normallanmagan matn to'g'ridan-to'g'ri search ga (ikki bo'sh joy, chetda bo'sh joy) — istisno yo'q, natija bir xil
        expect(safe(uz, "yurak  qizil", 6) && safe(uz, " yurak", 6), "search: ikki bo'sh joy / chetda bo'sh joy xavfsiz");
        expect(Arrays.equals(EmojiSearch.search(uz, "  yurak  ", 6, null, null), q(uz, "yurak", Lang.UZ)), "search o'zi trim qiladi");

        // --- tutuq/apostrof turlari jadvaldagi ' bilan mos (a'zo → 🫀)
        for (String s : new String[]{"a'zo", "aʼzo", "a’zo", "a`zo", "aʻzo", "azo"})
            expect(has(q(uz, s, Lang.UZ), "🫀"), s + " → 🫀: " + show(q(uz, s, Lang.UZ)));
        expect(has(q(uz, "maş'al", Lang.UZ), "🔦") && has(q(uz, "mash'al", Lang.UZ), "🔦") && has(q(uz, "mashal", Lang.UZ), "🔦"),
                "maş'al / mash'al / mashal → 🔦: " + show(q(uz, "mashal", Lang.UZ)));

        // --- juda uzun so'rov va kalit
        String longest = "";
        for (int i = 0; i < uz.size(); i++) if (uz.key(i).length() > longest.length()) longest = uz.key(i);
        String[] lr = EmojiSearch.search(uz, longest, 6, null, null);
        if (longest.length() <= EmojiSearch.MAX_QUERY)
            expect(lr.length > 0, "eng uzun kalit (" + longest + ") topiladi");
        String[] lq = q(uz, "yurakyurakyurakyurakyurakyurakyurakyurak", Lang.UZ);
        expect(lq.length == 0 || lq.length <= 6, "40 harfli so'rov xavfsiz: " + show(lq));
        for (Lang l : new Lang[]{Lang.UZ, Lang.RU, Lang.EN}) {
            String s = n("abcdefghij abcdefghij abcdefghij abcdefghij", l);
            expect(s.length() <= EmojiSearch.MAX_QUERY, "normalize ≤ MAX_QUERY (" + l.id + "): " + s.length());
        }
        expect(n("sh" + "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", Lang.UZ).startsWith("şa"), "uzun so'rov boshidagi sh → ş");
        // uzc: kirill → lotin ko'chishi qisqa so'rovni uzaytirishi mumkin (ц → ts, щ → şç) — faqat qayd etiladi
        String cyr = n("цццццццццццццццццццццццццццццц", Lang.UZ_CYRL);
        System.out.println("  uzc 30 × ц → normalize uzunligi " + cyr.length() + " (MAX_QUERY=" + EmojiSearch.MAX_QUERY + ")");
        expect(safe(uz, cyr, 6), "uzc uzaygan so'rov xavfsiz");
        // ko'p so'zli eng yomon holat: 8 ta ikki harfli so'z (har biri 120 tagacha emoji, kesishma)
        String manyWords = "ko ta yu ol qo ba sa ma";
        long t0 = System.nanoTime();
        String[] mw = EmojiSearch.search(uz, manyWords, 6, null, null);
        double mwMs = (System.nanoTime() - t0) / 1e6;
        expect(mw.length <= 6, "8 so'z → ≤ 6");
        expect(mwMs < 50, "8 so'z birinchi (sovuq) chaqiruv < 50 ms: " + mwMs);

        // --- uzc aralash yozuv
        expect(n("юрак yurak", Lang.UZ_CYRL).equals("yurak yurak"), "uzc kirill+lotin: " + n("юрак yurak", Lang.UZ_CYRL));
        expect(n("o'pich", Lang.UZ_CYRL).equals("öpiç"), "uzc rejimida eski lotin: " + n("o'pich", Lang.UZ_CYRL));
        expect(n("Ўзбек", Lang.UZ_CYRL).equals("özbek"), "uzc Ўзбек → özbek: " + n("Ўзбек", Lang.UZ_CYRL));
        expect(n("ЮРАК", Lang.UZ_CYRL).equals("yurak"), "uzc katta harf: " + n("ЮРАК", Lang.UZ_CYRL));
        expect(Arrays.equals(q(uz, "юрак", Lang.UZ_CYRL), q(uz, "yurak", Lang.UZ)), "uzc юрак = uz yurak (bir xil natija)");
        expect(has(q(uz, "Ўзбек", Lang.UZ_CYRL), "🇺🇿"), "uzc Ўзбек → 🇺🇿: " + show(q(uz, "Ўзбек", Lang.UZ_CYRL)));
        expect(Arrays.equals(q(uz, "юрак yurak", Lang.UZ_CYRL), q(uz, "yurak", Lang.UZ)), "uzc 'юрак yurak' = yurak");

        // --- ru ё, lang null
        expect(Arrays.equals(q(ru, "ёлка", Lang.RU), q(ru, "елка", Lang.RU)), "ru ёлка = елка");
        expect(n("YuRaK", null).equals("yurak"), "lang null → faqat kichik harf: " + n("YuRaK", null));
        expect(EmojiSearch.fold("").isEmpty() && EmojiSearch.fold("сердце").equals("сердце") && EmojiSearch.fold("'''").isEmpty(),
                "fold: bo'sh, kirill o'zgarmaydi, faqat apostrof → bo'sh");

        // --- takror so'z va ko'p so'z
        expect(Arrays.equals(q(uz, "yurak yurak", Lang.UZ), q(uz, "yurak", Lang.UZ)), "yurak yurak = yurak");
        // jadval tartiblangan bo'lishi shart (lookup ikkilik qidiruv; build_emoji_kw.py tartiblab yozadi)
        EmojiKeywords col = text("katta\t❤️ 🐘\nqizil\t🔴 🍎 ❤️ 🟥\nyurak\t❤️ 💙 🫀\n");
        String[] three = EmojiSearch.search(col, "katta qizil yurak", 6, null, null);
        expect(three.length == 1 && three[0].equals("❤️"), "uch so'z kesishmasi: " + show(three));
        String[] oneLetter = EmojiSearch.search(col, "q yurak", 6, null, null);
        expect(Arrays.equals(oneLetter, EmojiSearch.search(col, "yurak", 6, null, null)),
                "1 harfli so'z prefiks bermaydi → kesishma bo'sh → yurak: " + show(oneLetter));

        // --- filter hammasini rad etsa
        EmojiData.Filter none = new EmojiData.Filter() { @Override public boolean show(String e) { return false; } };
        expect(EmojiSearch.search(uz, "yurak", 6, none, rec).length == 0, "filter hammasini rad etsa → bo'sh");
        expect(EmojiSearch.search(uz, "", 6, none, rec).length == 0, "filter hammasini rad etsa, bo'sh so'rov → bo'sh");
        expect(EmojiSearch.search(uz, "yurak qizil", 6, none, null).length == 0, "filter rad etsa, ikki so'z → bo'sh");

        // --- oxirgilar ro'yxatidagi axlat: null, bo'sh, takror; ro'yxatda yo'q emoji natijaga qo'shilmaydi
        List<String> junk = new ArrayList<>(Arrays.asList(null, "", "😀", "😀", null, "🙏"));
        String[] ej = EmojiSearch.search(uz, "", 6, null, junk);
        expect(Arrays.equals(ej, new String[]{"😀", "🙏"}), "oxirgilar: null/bo'sh/takror tashlanadi: " + show(ej));
        expect(safe(uz, "yurak", 6) && EmojiSearch.search(uz, "yurak", 6, null, junk).length > 0, "so'rov + axlatli oxirgilar xavfsiz");
        String[] withAlien = EmojiSearch.search(uz, "yurak", 6, null, Collections.singletonList("🚀"));
        expect(!has(withAlien, "🚀"), "oxirgilardagi mos kelmagan emoji natijaga kirmaydi: " + show(withAlien));
        // aniq kalit darajasi (yurak: ❤️ 💙 💖) — shu darajadagi oxirgi emoji eng boshga chiqadi
        String[] exact = uz.lookup("yurak", 99, null, null);
        String last = exact[exact.length - 1];
        String[] promoted = EmojiSearch.search(uz, "yurak", 6, null, Collections.singletonList(last));
        expect(promoted.length > 0 && promoted[0].equals(last), "aniq kalit darajasida oxirgi emoji birinchi: " + show(promoted));
        // prefiks darajasidagi oxirgi emoji — faqat o'z darajasi boshiga (aniq kalitlardan oldinga o'tmaydi)
        String[] base = q(uz, "yurak", Lang.UZ);
        String tail = base[base.length - 1];
        if (!Arrays.asList(exact).contains(tail)) {
            String[] pr = EmojiSearch.search(uz, "yurak", 6, null, Collections.singletonList(tail));
            expect(pr.length > exact.length && pr[exact.length].equals(tail) && pr[0].equals(base[0]),
                    "prefiks darajasidagi oxirgi — o'z darajasi boshida: " + show(pr));
        }

        // --- holatsizlik (maxfiylik): o'zgarmas ro'yxat bilan ishlaydi, natija oldingi so'rovlarga bog'liq emas
        List<String> ro = Collections.unmodifiableList(Arrays.asList("❤️", "😂"));
        String[] before = EmojiSearch.search(uz, "kul", 6, null, ro);
        for (String s : new String[]{"yurak", "olov", "o", "qwzx", "tabrik"}) EmojiSearch.search(uz, s, 6, null, ro);
        String[] after = EmojiSearch.search(uz, "kul", 6, null, ro);
        expect(Arrays.equals(before, after), "holatsiz: oldingi so'rovlar natijaga ta'sir qilmaydi");
        expect(ro.size() == 2, "oxirgilar ro'yxati o'zgarmaydi");
        String[] r1 = EmojiSearch.search(uz, "ko", 6, null, null);
        r1[0] = "X";
        expect(!EmojiSearch.search(uz, "ko", 6, null, null)[0].equals("X"), "qaytgan massiv ichki holat emas");

        // --- takrorsizlik va ≤ MAX_RESULTS — ko'p so'zli tasodifiy so'rovlar (haqiqiy fayl)
        java.util.Random rnd = new java.util.Random(11);
        boolean okDup = true, okN = true, okSafe = true;
        long worst = 0;
        for (int i = 0; i < 400; i++) {
            StringBuilder sb = new StringBuilder();
            int words = 1 + rnd.nextInt(4);
            for (int w = 0; w < words; w++) {
                String k = uz.key(rnd.nextInt(uz.size()));
                if (sb.length() > 0) sb.append(' ');
                sb.append(k.substring(0, 1 + rnd.nextInt(k.length())));
            }
            String norm = n(sb.toString(), Lang.UZ);
            int k = rnd.nextInt(30);
            long s0 = System.nanoTime();
            String[] r;
            try { r = EmojiSearch.search(uz, norm, k, null, null); }
            catch (RuntimeException e) { okSafe = false; System.out.println("  istisno: " + norm + " " + e); continue; }
            worst = Math.max(worst, System.nanoTime() - s0);
            if (r.length > Math.min(Math.max(k, 0), EmojiSearch.MAX_RESULTS)) okN = false;
            if (new HashSet<>(Arrays.asList(r)).size() != r.length) okDup = false;
        }
        expect(okSafe, "ko'p so'zli tasodifiy so'rovlar — istisno yo'q");
        expect(okN && okDup, "ko'p so'zli: ≤ n, takrorsiz");
        System.out.printf("  ko'p so'zli tasodifiy: eng sekin %.3f ms%n", worst / 1e6);

        System.out.println("EmojiSearchEdgeTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
