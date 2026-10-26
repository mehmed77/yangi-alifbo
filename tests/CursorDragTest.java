package uz.yangialifbo.keyboard;

/** Bo'sh joyda surish → kursor qadamlari (CursorDrag). Android'siz; 1dp = 1px deb olinadi. */
public class CursorDragTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    public static void main(String[] a) {
        CursorDrag d = new CursorDrag(14, 9);

        // bosish: chegaradan oshmasa — rejim yo'q, qadam yo'q (bo'sh joy yoziladi)
        d.down(100);
        expect(d.move(105) == 0 && !d.active(), "5dp — bosish");
        expect(d.move(114) == 0 && !d.active(), "aynan 14dp — hali bosish");
        expect(d.move(90) == 0 && !d.active(), "chapga 10dp — bosish");

        // chegaradan o'tdi: rejim yoqiladi, shu harakatda qadam yo'q
        expect(d.move(115) == 0 && d.active(), "15dp — surish rejimi");
        expect(d.move(123) == 0, "8dp — qadam yo'q");
        expect(d.move(124) == 1, "9dp — 1 qadam o'ngga");
        expect(d.move(142) == 2, "yana 18dp — 2 qadam");

        // yo'nalish o'zgarishi: qoldiq yo'qolmaydi, ortiqcha qadam qo'shilmaydi
        expect(d.move(134) == 0, "8dp ortga — hali qadam yo'q");
        expect(d.move(133) == -1, "9dp ortga — 1 qadam chapga");
        expect(d.move(106) == -3, "27dp chapga — 3 qadam");
        expect(d.move(106) == 0, "joyida — 0");
        expect(d.active(), "qaytib kelsa ham rejim saqlanadi (qo'yib yuborilganda bo'sh joy yozilmaydi)");

        // katta sakrash (sekin telefonda bitta MOVE hodisasi)
        expect(d.move(106 + 9 * 20) == 20, "180dp — 20 qadam");

        // chapga boshlangan surish
        d.down(200);
        expect(d.move(180) == 0 && d.active(), "chapga 20dp — rejim");
        expect(d.move(171) == -1, "chapga 9dp — 1 qadam");

        // reset va yangi bosish
        d.reset();
        expect(!d.active(), "reset — rejim o'chdi");
        d.down(50);
        expect(d.move(60) == 0 && !d.active(), "yangi bosish — avvalgi holat ta'sir qilmaydi");

        // boshqa tugmadan bo'sh joyga sirpanish: down() qayta chaqiriladi — darhol surish bo'lib qolmaydi
        d.down(10);
        d.down(80);
        expect(d.move(85) == 0 && !d.active(), "sirpanishdan keyin chegara yangi nuqtadan");

        chekkaHolatlar();

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }

    /** Avvalgi KeyboardView mantig'i (1.2.0) bilan bir xillik va chekka holatlar. */
    static void chekkaHolatlar() {
        // chapga chegara ham qat'iy ">": aynan 14dp — bosish
        CursorDrag d = new CursorDrag(14, 9);
        d.down(100);
        expect(d.move(86) == 0 && !d.active(), "chapga aynan 14dp — hali bosish");
        expect(d.move(85.9f) == 0 && d.active(), "chapga 14.1dp — rejim");

        // manfiy koordinata (barmoq View chetidan chiqib ketdi)
        d.down(5);
        expect(d.move(-10) == 0 && d.active(), "manfiy x: 15dp chapga — rejim");
        expect(d.move(-19) == -1, "manfiy x: 9dp chapga — 1 qadam");
        expect(d.move(-45.9f) == -2, "manfiy x: yana 26.9dp — 2 qadam (qoldiq 8.9)");
        expect(d.move(-46) == -1, "qoldiq 9 ga yetdi — 1 qadam");
        expect(d.move(-10) == 4, "o'ngga 36dp — 4 qadam");
        d.down(-50);
        expect(d.move(-30) == 0 && d.active(), "manfiy boshlanish nuqtasi: 20dp o'ngga — rejim");
        expect(d.move(-21) == 1, "manfiy boshlanish: 9dp — 1 qadam");

        // 0 qadamli harakatlar: rejim yoqilgan harakatda katta sakrash ham qadam bermaydi (avvalgidek)
        d.down(0);
        expect(d.move(100) == 0 && d.active(), "faollashgan harakat 100dp — qadam yo'q");
        expect(d.move(108.99f) == 0, "8.99dp — 0 qadam");
        expect(d.move(100) == 0, "ortga 8.99 — 0 qadam");
        expect(d.move(91.01f) == 0, "chapga 8.99 — 0 qadam");
        expect(d.move(91) == -1, "chapga aynan 9 — 1 qadam");

        // qadam yo'q holatda rejim yoqilmaydi, qadamlar ham chiqmaydi
        d.down(0);
        int s = 0;
        for (int i = 0; i < 1000; i++) s += Math.abs(d.move((i % 2 == 0) ? 14 : -14));
        expect(s == 0 && !d.active(), "14dp ichida 1000 marta titrash — rejim yo'q");

        // juda ko'p mayda harakat: qoldiq yig'iladi, yo'qolmaydi (real dp=2.75)
        float dp = 2.75f;
        CursorDrag r = new CursorDrag(14 * dp, 9 * dp);
        r.down(500);
        r.move(500 + 15 * dp);                           // rejim yoqildi
        float start = 500 + 15 * dp, x = start;
        int sum = 0;
        for (int i = 0; i < 2000; i++) { x += 0.3f; sum += r.move(x); }   // 600px ≈ 24.2 qadam
        int kutilgan = (int) ((x - start) / (9 * dp));
        expect(sum == kutilgan, "2000 ta 0.3px harakat: " + sum + " qadam, kutilgan " + kutilgan);
        for (int i = 0; i < 2000; i++) { x -= 0.3f; sum += r.move(x); }
        expect(Math.abs(sum) <= 1, "xuddi shuncha ortga — qadamlar yig'indisi ~0 (" + sum + ")");

        // tasodifiy yurish: har doim |x - boshlanish - qadamlar*9| < 9 (qadam yo'qolmaydi, ortiqcha qo'shilmaydi)
        java.util.Random rnd = new java.util.Random(42);
        CursorDrag w = new CursorDrag(14 * dp, 9 * dp);
        w.down(300);
        float wx = 300 + 20 * dp;
        w.move(wx);
        float w0 = wx;
        int ws = 0;
        boolean inv = true;
        for (int i = 0; i < 20000; i++) {
            wx += (rnd.nextFloat() - 0.5f) * 30 * dp;
            if (wx < -200) wx = -200;
            if (wx > 1300) wx = 1300;
            ws += w.move(wx);
            if (Math.abs((wx - w0) - ws * 9 * dp) >= 9 * dp + 0.01f) { inv = false; break; }
        }
        expect(inv, "20000 tasodifiy harakat: qoldiq har doim bir qadamdan kam");
        expect(w.active(), "uzoq surishda rejim o'chmaydi");

        // reset() dan keyin down() siz move: eski downX ga nisbatan (KeyboardView har doim down() chaqiradi)
        d.down(0);
        d.move(20);
        d.reset();
        d.down(20);
        expect(d.move(30) == 0 && !d.active(), "reset + down — eski rejim qolmaydi");

        // tezlik: 1 mln harakat
        long t0 = System.nanoTime();
        CursorDrag f = new CursorDrag(14 * dp, 9 * dp);
        f.down(0);
        long acc = 0;
        for (int i = 0; i < 1000000; i++) acc += f.move((i % 400) * 1.5f);
        double ms = (System.nanoTime() - t0) / 1e6;
        expect(ms < 500, "1 mln harakat " + ms + " ms");
        if (acc == Long.MIN_VALUE) System.out.println();   // JIT olib tashlamasin
    }
}
