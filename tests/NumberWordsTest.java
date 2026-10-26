package uz.yangialifbo.keyboard;

import java.util.Random;

/** Summa/son so'z bilan (NumberWords): uz/uzc/ru/en, hujjat shakli, soxta raqamlarni rad etish, tezlik. */
public class NumberWordsTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }
    static void eq(String got, String want, String msg) { expect(want == null ? got == null : want.equals(got), msg + " → «" + got + "», kutilgan «" + want + "»"); }

    static String uz(long n) { return NumberWords.words(n, "uz"); }
    static String uzF(long n) { return NumberWords.words(n, "uz", true); }

    public static void main(String[] a) {
        // 1–4. o'zbekcha
        eq(uz(0), "nol", "0");
        eq(uz(7), "yetti", "7");
        eq(uz(11), "ön bir", "11");
        eq(uz(45), "qirq beş", "45");
        eq(uz(90), "töqson", "90");
        eq(uz(39), "öttiz töqqiz", "39");
        eq(uz(68), "oltmiş sakkiz", "68");
        eq(uz(73), "yetmiş uç", "73");
        eq(uz(84), "sakson tört", "84");
        eq(uz(100), "yuz", "100 so'zlashuv");
        eq(uzF(100), "bir yuz", "100 hujjat");
        eq(uz(1000), "ming", "1000 so'zlashuv");
        eq(uzF(1000), "bir ming", "1000 hujjat");
        eq(uz(150), "yuz ellik", "150");
        eq(uz(1500), "ming beş yuz", "1500");
        eq(uz(1150), "ming yuz ellik", "1150 — so'zlashuvda: ming yuz ellik (linguist)");
        eq(uz(150000), "yuz ellik ming", "150 000");
        eq(uz(200), "ikki yuz", "200");
        eq(uz(1250000), "bir million ikki yuz ellik ming", "1 250 000");
        eq(uz(2026), "ikki ming yigirma olti", "2026");
        eq(uz(1_000_000_000L), "bir milliard", "1 000 000 000");
        eq(uz(1_000_001L), "bir million bir", "1 000 001");
        eq(uz(1_000_000L), "bir million", "1 000 000 — so'zlashuvda ham bir million");
        eq(uzF(1_001_000L), "bir million bir ming", "1 001 000");
        eq(uz(999_999_999_999_999L), "töqqiz yuz töqson töqqiz trillion töqqiz yuz töqson töqqiz milliard töqqiz yuz töqson töqqiz million "
                + "töqqiz yuz töqson töqqiz ming töqqiz yuz töqson töqqiz", "MAX — 5 daraja");
        eq(uz(1_000_000_000_000L), "bir trillion", "1 trillion");
        eq(uz(-1), null, "manfiy — null");
        eq(uz(NumberWords.MAX + 1), null, "MAX+1 — null");
        eq(uz(Long.MAX_VALUE), null, "Long.MAX — null");
        eq(uz(Long.MIN_VALUE), null, "Long.MIN — null");
        eq(NumberWords.words(5, "de", false), null, "noma'lum til — null");
        eq(NumberWords.words(5, null, false), null, "til null");

        // 5. Ўзбекча
        eq(NumberWords.words(1250000, "uzc"), "бир миллион икки юз эллик минг", "uzc 1250000");
        eq(NumberWords.words(7, "uzc"), "етти", "uzc 7");
        eq(NumberWords.words(94, "uzc"), "тўқсон тўрт", "uzc 94");
        eq(NumberWords.words(2026, "uzc"), "икки минг йигирма олти", "uzc 2026");
        eq(NumberWords.words(35, "uzc"), "ўттиз беш", "uzc 35");
        eq(NumberWords.words(60, "uzc"), "олтмиш", "uzc 60");
        eq(NumberWords.words(3_000_000_000L, "uzc"), "уч миллиард", "uzc milliard");
        eq(NumberWords.words(0, "uzc"), "нол", "uzc 0");

        // 6. ruscha
        eq(NumberWords.words(0, "ru"), "ноль", "ru 0");
        eq(NumberWords.words(1, "ru"), "один", "ru 1");
        eq(NumberWords.words(21001, "ru"), "двадцать одна тысяча один", "ru 21001");
        eq(NumberWords.words(1000, "ru"), "одна тысяча", "ru 1000");
        eq(NumberWords.words(2000, "ru"), "две тысячи", "ru 2000");
        eq(NumberWords.words(5000, "ru"), "пять тысяч", "ru 5000");
        eq(NumberWords.words(5000000, "ru"), "пять миллионов", "ru 5 000 000");
        eq(NumberWords.words(11000, "ru"), "одиннадцать тысяч", "ru 11000");
        eq(NumberWords.words(14000, "ru"), "четырнадцать тысяч", "ru 14000");
        eq(NumberWords.words(22000, "ru"), "двадцать две тысячи", "ru 22000");
        eq(NumberWords.words(2_000_002, "ru"), "два миллиона два", "ru 2 000 002");
        eq(NumberWords.words(112, "ru"), "сто двенадцать", "ru 112");
        eq(NumberWords.words(999, "ru"), "девятьсот девяносто девять", "ru 999");
        eq(NumberWords.words(1_000_000_000L, "ru"), "один миллиард", "ru milliard");
        eq(NumberWords.words(3_000_000_000_000L, "ru"), "три триллиона", "ru trillion");
        eq(NumberWords.words(1250000, "ru"), "один миллион двести пятьдесят тысяч", "ru 1250000");

        // 7. ruscha valyuta
        String[][] sum = {{"1", "сум"}, {"2", "сума"}, {"5", "сумов"}, {"11", "сумов"}, {"21", "сум"}, {"112", "сумов"},
                {"22", "сума"}, {"0", "сумов"}};
        for (String[] s : sum) eq(NumberWords.ruForm(Long.parseLong(s[0]), "сум", "сума", "сумов"), s[1], "ru " + s[0] + " сум");
        eq(NumberWords.currency(NumberWords.trailing("21001,01"), "ru"), "(двадцать одна тысяча один) сум 01 тийин", "ru ,01");
        eq(NumberWords.currency(NumberWords.trailing("21001,02"), "ru"), "(двадцать одна тысяча один) сум 02 тийина", "ru ,02");
        eq(NumberWords.currency(NumberWords.trailing("100,11"), "ru"), "(сто) сумов 11 тийинов", "ru ,11");
        eq(NumberWords.currency(NumberWords.trailing("2 000 002"), "ru"), "(два миллиона два) сума", "ru 2 000 002 сума");
        eq(NumberWords.currency(NumberWords.trailing("21001"), "ru"), "(двадцать одна тысяча один) сум", "ru 21001 сум");

        // 8. inglizcha
        eq(NumberWords.words(1250, "en"), "one thousand two hundred fifty", "en 1250");
        eq(NumberWords.words(21, "en"), "twenty-one", "en 21");
        eq(NumberWords.words(1000000, "en"), "one million", "en 1 000 000");
        eq(NumberWords.words(0, "en"), "zero", "en 0");
        eq(NumberWords.words(115, "en"), "one hundred fifteen", "en 115");
        eq(NumberWords.words(1_000_000_000L, "en"), "one billion", "en billion");
        eq(NumberWords.words(90_099L, "en"), "ninety thousand ninety-nine", "en 90099");
        eq(NumberWords.currency(NumberWords.trailing("1250"), "en"), "(one thousand two hundred fifty)", "en valyuta");
        eq(NumberWords.currency(NumberWords.trailing("350000.50"), "en"), "(three hundred fifty thousand and 50/100)", "en kasr");

        // 9. hujjat shakli
        eq(NumberWords.currency(NumberWords.trailing("350000,50"), "uz"), "(uç yuz ellik ming) söm 50 tiyin", "uz kasr");
        eq(NumberWords.currency(NumberWords.trailing("1250000"), "uz"), "(bir million ikki yuz ellik ming) söm", "uz 1250000 söm");
        eq(NumberWords.currency(NumberWords.trailing("1000"), "uz"), "(bir ming) söm", "hujjatda bir ming");
        eq(NumberWords.currency(NumberWords.trailing("100,05"), "uz"), "(bir yuz) söm 05 tiyin", "05 tiyin — ikki xonali (hujjat amaliyoti)");
        eq(NumberWords.currency(NumberWords.trailing("350000,00"), "uz"), "(uç yuz ellik ming) söm", "0 tiyin yozilmaydi");
        eq(NumberWords.currency(NumberWords.trailing("2026"), "uzc"), "(икки минг йигирма олти) сўм", "uzc сўм");
        eq(NumberWords.currency(NumberWords.trailing("150,50"), "uzc"), "(бир юз эллик) сўм 50 тийин", "uzc тийин");
        eq(NumberWords.currency(null, "uz"), null, "currency(null)");
        NumberWords.Amount sp = NumberWords.trailing("1 250 000");
        expect(sp != null && sp.whole == 1250000 && sp.length == 9 && sp.start == 0 && sp.cents == -1, "1 250 000 — whole/length");
        NumberWords.Amount nb = NumberWords.trailing("Jami: 12 500");
        expect(nb != null && nb.whole == 12500 && nb.start == 6 && nb.length == 6, "NBSP guruh");
        NumberWords.Amount fr = NumberWords.trailing("350000,50");
        expect(fr != null && fr.whole == 350000 && fr.cents == 50 && fr.length == 9, "kasr maydonlari");
        expect(NumberWords.trailing("0,50") == null, "0,50 — butun qism 0: summa emas (\"(nol) söm\" chiqmasin)");
        NumberWords.Amount z = NumberWords.trailing("5,50");
        expect(z != null && z.whole == 5 && z.cents == 50, "5,50 — vergulli kasr kichik summada ham");
        expect(NumberWords.trailing("5,50") != null, "5,50 — vergulli kasr");

        // 10. rad etiladi (ko'rsatilmaydi ham)
        String[] bad = {"+998901234567", "8600 1234 5678 9012", "90 123 45 67", "26.10.2026", "10:30", "ali1990", "007", "12",
                "1250000 ", "1234567890123456", "A-123", "№123", "26.10", "10.30", "1,250", "1 25", "1250 000", "12  500",
                "0012", "-500", "500-", "3/100", "100x", "x100", "$100", "", "1 2345", "1234 567", "100,5", "100,505",
                "5.50", "1.1.2026", "1 250 000 000 000 000 000", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaa123"};
        for (String s : bad) expect(NumberWords.trailing(s) == null, "rad etilishi kerak: «" + s + "»");
        expect(NumberWords.trailing(null) == null, "null");
        // oyna to'la va raqam boshida — oldida nima borligi noma'lum (karta davomi bo'lishi mumkin)
        expect(NumberWords.trailing("1234567890123 1234567890123 1234") == null, "oyna to'la, boshidan raqam");
        expect(NumberWords.trailing("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa 1500") != null, "uzun matn, oldida bo'sh joy — topiladi");

        // 11. topadi
        check("Summa 1250000", 1250000, -1, 6, 7);
        check("(1500", 1500, -1, 1, 4);
        check("«2026", 2026, -1, 1, 4);
        check("1250000.50", 1250000, 50, 0, 10);
        check("100", 100, -1, 0, 3);
        check("Jami\n2026", 2026, -1, 5, 4);
        check("\"1 000", 1000, -1, 1, 5);
        check("„999", 999, -1, 1, 3);
        check("“123 456,78", 123456, 78, 1, 10);
        check("999 999 999 999 999", 999_999_999_999_999L, -1, 0, 19);
        check("Ali 5 ta, jami 1500", 1500, -1, 15, 4);

        // Gap boshi uchun bosh harf
        eq(NumberWords.capitalizeFirst("bir ming beş yuz"), "Bir ming beş yuz", "capitalize");
        eq(NumberWords.capitalizeFirst("ming beş yuz"), "Ming beş yuz", "capitalize 1500");
        eq(NumberWords.capitalizeFirst("uç"), "Uç", "capitalize uç");
        eq(NumberWords.capitalizeFirst("öttiz"), "Öttiz", "capitalize ö");
        eq(NumberWords.capitalizeFirst("двадцать"), "Двадцать", "capitalize ru");
        eq(NumberWords.capitalizeFirst(""), "", "capitalize bo'sh");
        eq(NumberWords.capitalizeFirst(null), null, "capitalize null");
        eq(NumberWords.actionLabel("uz"), "(…) söm", "label uz");
        eq(NumberWords.actionLabel("ru"), "(…) сум", "label ru");

        // 13. 1..10 000: bo'sh emas, ikki bo'sh joy yo'q, chetida bo'sh joy yo'q (4 til, ikki uslub)
        String[] langs = {"uz", "uzc", "ru", "en"};
        int badForm = 0;
        for (long n = 0; n <= 10000; n++) for (String l : langs) for (int f = 0; f < 2; f++) {
            String w = NumberWords.words(n, l, f == 1);
            if (w == null || w.isEmpty() || w.contains("  ") || w.startsWith(" ") || w.endsWith(" ")) {
                if (badForm++ < 5) System.out.println("XATO shakl: " + n + " " + l + " «" + w + "»");
            }
        }
        expect(badForm == 0, "1..10000 — shakl xatolari: " + badForm);
        // trailing ↔ words: raqam yozib, qayta o'qish
        int round = 0;
        for (long n = 100; n <= 20000; n += 7) {
            NumberWords.Amount am = NumberWords.trailing("Summa " + n);
            if (am == null || am.whole != n) round++;
        }
        expect(round == 0, "trailing(\"Summa n\").whole == n");

        chekka();

        // 12. tezlik
        Random r = new Random(42);
        long[] nums = new long[10000];
        for (int i = 0; i < nums.length; i++) nums[i] = (long) (r.nextDouble() * NumberWords.MAX);
        for (int i = 0; i < 2000; i++) for (String l : langs) NumberWords.words(nums[i], l, true);   // isitish
        long sum2 = 0, max = 0;
        long[] all = new long[nums.length * langs.length];
        int ai = 0;
        for (int i = 0; i < nums.length; i++) for (String l : langs) {
            long t = System.nanoTime();
            NumberWords.currency(new NumberWords.Amount(nums[i], 50, 0, 1), l);
            long d = System.nanoTime() - t;
            sum2 += d;
            all[ai++] = d;
            if (d > max) max = d;
        }
        // 99-persentil: GC yoki band kompyuterdagi yakka sakrash testni beqaror qilmasin (eng yomoni faqat ko'rsatiladi)
        java.util.Arrays.sort(all);
        long p99 = all[(int) (all.length * 0.99)];
        double avg = sum2 / 1e6 / (nums.length * langs.length);
        System.out.printf("NumberWords: o'rtacha %.4f ms, 99%% %.3f ms, maksimum %.3f ms%n", avg, p99 / 1e6, max / 1e6);
        expect(avg < 0.05, "o'rtacha < 0.05 ms: " + avg);
        expect(p99 < 2_000_000, "99-persentil < 2 ms: " + p99 / 1e6);
        long t0 = System.nanoTime();
        for (int i = 0; i < 10000; i++) NumberWords.trailing("Jami summa: 1 250 000,50");
        double tr = (System.nanoTime() - t0) / 1e6 / 10000;
        expect(tr < 0.05, "trailing < 0.05 ms: " + tr);

        System.out.println("NumberWordsTest: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }

    static void none(String s, String msg) {
        NumberWords.Amount am = NumberWords.trailing(s);
        expect(am == null, "rad etilishi kerak (" + msg + "): «" + s + "» → " + (am == null ? "null" : am.whole + "/" + am.cents));
    }

    /** Chekka holatlar (tester): long chegarasi, nollar, guruhlash, belgilar, kasr, matn o'rtasi, surrogat, 32 belgilik oyna. */
    static void chekka() {
        // long chegarasi: 15 raqam — MAX, 16 raqam — rad; toşib ketish yo'q
        check("999999999999999", NumberWords.MAX, -1, 0, 15);
        check("999999999999999,99", NumberWords.MAX, 99, 0, 18);
        none("1000000000000000", "16 raqam");
        none("9999999999999999999", "19 raqam (long'dan katta emas, lekin > 15)");
        none("99999999999999999999999", "long'dan katta — toşmasin");
        none("1 000 000 000 000 000", "16 raqam guruhlangan");
        check("100000000000000", 100_000_000_000_000L, -1, 0, 15);
        eq(uz(100_000_000_000_000L), "yuz trillion", "10^14 so'zlashuv");
        eq(uzF(100_000_000_000_000L), "bir yuz trillion", "10^14 hujjat");
        expect(NumberWords.words(NumberWords.MAX, "en").endsWith("thousand nine hundred ninety-nine"), "en MAX oxiri");
        expect(NumberWords.words(NumberWords.MAX, "en").startsWith("nine hundred ninety-nine trillion"), "en MAX boshi");
        expect(NumberWords.words(NumberWords.MAX, "ru").startsWith("девятьсот девяносто девять триллионов"), "ru MAX boshi");
        expect(NumberWords.words(NumberWords.MAX, "uzc").startsWith("тўққиз юз тўқсон тўққиз триллион"), "uzc MAX boshi");
        eq(NumberWords.words(-1, "ru"), null, "ru manfiy");
        eq(NumberWords.words(-1, "en"), null, "en manfiy");

        // Ko'p nol
        check("1 000 000 000 000", 1_000_000_000_000L, -1, 0, 17);
        eq(uz(1_000_000_000_000L), "bir trillion", "10^12");
        eq(NumberWords.words(1_000_000_000_000L, "ru"), "один триллион", "ru 10^12");
        eq(NumberWords.words(1_000_000_000_000L, "en"), "one trillion", "en 10^12");
        eq(uz(1_000_000_000_001L), "bir trillion bir", "10^12+1 — oradagi bo'sh guruhlar tushadi");
        eq(NumberWords.words(1_000_000_000_001L, "ru"), "один триллион один", "ru 10^12+1");
        eq(NumberWords.currency(NumberWords.trailing("1000000000000,00"), "uz"), "(bir trillion) söm", "10^12,00 — tiyin yozilmaydi");
        none("0", "bitta nol");
        none("00", "00");
        none("000", "000");
        none("0 000", "0 bilan boshlangan guruh");
        none("000 000", "nollar guruhi");
        none("00,50", "00,50");
        none("0,00", "0,00 — butun qism 0");
        none("0,50", "0,50 — butun qism 0");

        // Guruhlash: bo'sh joy, NBSP, tor NBSP (U+202F), aralash; nuqta/vergul guruhlash — rad
        check("1 000 000", 1_000_000, -1, 0, 9);
        check("1 000 000", 1_000_000, -1, 0, 9);
        check("1 000 000", 1_000_000, -1, 0, 9);
        check("1 000 000", 1_000_000, -1, 0, 9);
        check("Jami: 1 000 000,50", 1_000_000, 50, 6, 12);
        none("1.000.000", "nuqtali guruh");
        none("1,000,000", "vergulli guruh");
        none("1.000.000,50", "nuqtali guruh + kasr");
        none("1,000,000.50", "vergulli guruh + kasr");
        none("1'000'000", "apostrofli guruh");
        none("1_000_000", "pastki chiziq");
        none("1 000 000 ", "oxirida bo'sh joy (bo'sh joy bosilgan)");
        none("1  000", "ikki bo'sh joy");
        none("1 0000", "4 xonali guruh");
        none("1000 000", "birinchi guruh 4 xonali");
        none("1\t000", "tab guruh emas");

        // Manfiy, "+", valyuta belgisi oldida/ortida
        none("-1 250 000", "manfiy");
        none("−1250", "unicode minus");
        none("+1250", "plyus");
        none("$1250", "$ oldida");
        none("€1 250", "€ oldida");
        none("£100", "£ oldida");
        none("1250$", "$ ortida");
        none("1250 $", "$ ortida bo'sh joy bilan");
        none("1250söm", "söm ortida");
        none("1250 söm", "söm ortida bo'sh joy bilan");
        check("UZS 1250", 1250, -1, 4, 4);
        check("söm 1250", 1250, -1, 4, 4);

        // Kasr: aynan 2 xona
        none("1250,500", "3 xonali vergulli kasr");
        none("1250.500", "3 xonali nuqtali kasr");
        none("1 250,5", "1 xonali kasr");
        none("1250,", "vergul bilan tugaydi");
        none(",50", "butun qismsiz");
        none("1250,,50", "ikki vergul");
        none("1250,50,50", "ikki kasr");
        check("100.00", 100, 0, 0, 6);
        none("99.99", "nuqtali kasr < 100 (vaqt/sana bo'lishi mumkin)");
        check("99,99", 99, 99, 0, 5);

        // Matn o'rtasida: kursordan oldin harf/belgi — rad; bo'sh joy — topiladi
        none("narx1250", "harfdan keyin");
        none("Ali_1250", "pastki chiziqdan keyin");
        none("x=1250", "= dan keyin");
        none("[1250", "[ dan keyin");
        none("#1250", "# dan keyin");
        none("@1250", "@ dan keyin");
        none("ish:1250", ": dan keyin");
        check("Narx: 1250", 1250, -1, 6, 4);
        check("salom\n\n1250", 1250, -1, 7, 4);
        check("(1 250 000,00", 1_250_000, 0, 1, 12);
        none("1250 abc", "raqamdan keyin matn");

        // Emoji/surrogat
        none("😀" + "1250", "emoji ortidan yopişgan");
        check("😀 1250", 1250, -1, 3, 4);
        none("1250😀", "raqamdan keyin emoji");
        check("\uDE00 1250", 1250, -1, 2, 4);   // oyna surrogat juftini kesib olgan — xato bermaydi
        none("\uDE001250", "kesilgan surrogatdan keyin");

        // Tor NBSP raqamdan OLDIN ham bo'sh joy sifatida qabul qilinishi kerak (ichida qabul qilinadi — izçillik)
        check("Jami: 1250", 1250, -1, 6, 4);

        // 32 belgilik oyna chegarasi (AlifboIME getTextBeforeCursor(WINDOW) beradi)
        String w32 = "aaaaaaaaa 999 999 999 999 999,99";
        expect(w32.length() == NumberWords.WINDOW, "oyna namunasi 32 belgi: " + w32.length());
        check(w32, NumberWords.MAX, 99, 10, 22);
        String w31 = "aaaaaaaaaaaaaaaaaaaaaaaaaa 1250";
        expect(w31.length() == NumberWords.WINDOW - 1, "31 belgi");
        check(w31, 1250, -1, 27, 4);
        String b32 = "aaaaaaaaaaaaaaaaaaaaaaaaaaa 1250";
        check(b32, 1250, -1, 28, 4);
        none("aaaaaaaaaaaaaaaaaaaaaaaaaaaa1250", "32 belgi, harfdan keyin");
        // eng uzun haqiqiy summa (15 raqam + 4 bo'sh joy + kasr) oynaga sig'adi
        expect("999 999 999 999 999,99".length() < NumberWords.WINDOW, "eng uzun summa < WINDOW");
        // to'liq oyna faqat raqamlardan: karta davomi bo'lishi mumkin — rad
        none("12345678901234567890123456789012", "32 raqam");
        none("1234 5678 9012 3456 7890 1234 567", "oyna to'la, karta/hisob raqami");

        // Ўзбекча: hamma asosiy so'zlar transliteratsiyasi
        String[] cyrOnes = {"", "бир", "икки", "уч", "тўрт", "беш", "олти", "етти", "саккиз", "тўққиз"};
        for (int i = 1; i <= 9; i++) eq(NumberWords.words(i, "uzc"), cyrOnes[i], "uzc " + i);
        String[] cyrTens = {"", "ўн", "йигирма", "ўттиз", "қирқ", "эллик", "олтмиш", "етмиш", "саксон", "тўқсон"};
        for (int i = 1; i <= 9; i++) eq(NumberWords.words(i * 10, "uzc"), cyrTens[i], "uzc " + i * 10);
        eq(NumberWords.words(100, "uzc", true), "бир юз", "uzc 100 hujjat");
        eq(NumberWords.words(1000, "uzc"), "минг", "uzc 1000");
        eq(NumberWords.words(1_000_000_000_000L, "uzc"), "бир триллион", "uzc trillion");
        eq(NumberWords.currency(NumberWords.trailing("1000000,01"), "uzc"), "(бир миллион) сўм 01 тийин", "uzc 01 тийин");

        // Ruscha qo'shimcha shakllar
        eq(NumberWords.words(1001, "ru"), "одна тысяча один", "ru 1001");
        eq(NumberWords.words(12000, "ru"), "двенадцать тысяч", "ru 12000");
        eq(NumberWords.words(111111, "ru"), "сто одиннадцать тысяч сто одиннадцать", "ru 111111");
        eq(NumberWords.words(21_000_000, "ru"), "двадцать один миллион", "ru 21 mln (erkak jinsi)");
        eq(NumberWords.words(2_000_000_000L, "ru"), "два миллиарда", "ru 2 mlrd");
        eq(NumberWords.currency(NumberWords.trailing("1000001,21"), "ru"), "(один миллион один) сум 21 тийин", "ru 21 тийин");
        eq(NumberWords.currency(NumberWords.trailing("112,12"), "ru"), "(сто двенадцать) сумов 12 тийинов", "ru 12 тийинов");
        eq(NumberWords.currency(NumberWords.trailing("103,03"), "ru"), "(сто три) сума 03 тийина", "ru 03 тийина");

        // Inglizcha
        eq(NumberWords.words(100, "en"), "one hundred", "en 100");
        eq(NumberWords.words(1001, "en"), "one thousand one", "en 1001");
        eq(NumberWords.words(40_000_017L, "en"), "forty million seventeen", "en 40000017");
        eq(NumberWords.actionLabel("en"), "( … )", "label en");
        eq(NumberWords.actionLabel("uzc"), "(…) сўм", "label uzc");
        eq(NumberWords.actionLabel(null), "(…) söm", "label null — uz");

        // O'zbekcha: so'zlashuvda faqat boşidagi "bir yuz"/"bir ming" tushadi
        eq(uz(1001), "ming bir", "1001");
        eq(uzF(1001), "bir ming bir", "1001 hujjat");
        eq(uz(101), "yuz bir", "101");
        eq(uz(100_000), "yuz ming", "100 000");
        eq(uz(101_000), "yuz bir ming", "101 000");
        eq(uz(1_100_000), "bir million yuz ming", "1 100 000 — so'zlashuvda har guruhda bir yuz → yuz (linguist)");
        eq(uz(21_000), "yigirma bir ming", "21 000 — yigirma bir ming (bir qoladi)");
        eq(uz(1_001_000), "bir million ming", "1 001 000 — guruh 1 → ming");
        eq(NumberWords.words(1_100_000, "uz", true), "bir million bir yuz ming", "hujjat shakli — bir yuz");
        // currency har doim hujjat uslubida (formal)
        eq(NumberWords.currency(NumberWords.trailing("150"), "uz"), "(bir yuz ellik) söm", "150 söm hujjat uslubi");

        // Tezlik: eng yomon oyna (32 belgi, raqam/bo'sh joy aralash)
        long t0 = System.nanoTime();
        for (int i = 0; i < 20000; i++) { NumberWords.trailing(w32); NumberWords.trailing("1234 5678 9012 3456 7890 1234 567"); }
        double tr = (System.nanoTime() - t0) / 1e6 / 40000;
        expect(tr < 0.05, "trailing eng yomon oyna < 0.05 ms: " + tr);
    }

    static void check(String s, long whole, int cents, int start, int len) {
        NumberWords.Amount am = NumberWords.trailing(s);
        expect(am != null && am.whole == whole && am.cents == cents && am.start == start && am.length == len,
                "topilishi kerak: «" + s + "» → " + (am == null ? "null" : am.whole + "/" + am.cents + "/" + am.start + "/" + am.length));
    }
}
