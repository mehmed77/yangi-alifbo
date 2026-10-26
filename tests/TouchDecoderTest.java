package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Random;

/**
 * Ehtimoliy tegish (TouchDecoder, 1.5.0 F2) testlari — Android'siz: langar, prior, qo'shnilar, ⌫ qoidasi, siljish, maxfiylik.
 *   java ... TouchDecoderTest <assets> <java manbalar papkasi>
 */
public class TouchDecoderTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static final float W = 30f, H = 42f;      // piksel: tugma eni / bo'yi

    static int idx(TouchDecoder d, char c) {
        for (int k = 0; k < d.size(); k++) if (d.charAt(k) == c) return k;
        throw new IllegalArgumentException("tugma yo'q: " + c);
    }

    static float cx(Lang l, char c) {
        for (int r = 0; r < l.rows.length; r++) {
            int i = l.rows[r].indexOf(c);
            if (i >= 0) return (l.rowShift[r] + i + 0.5f) * W;
        }
        throw new IllegalArgumentException();
    }

    static float cy(Lang l, char c) {
        for (int r = 0; r < l.rows.length; r++) if (l.rows[r].indexOf(c) >= 0) return (r + 0.5f) * H;
        throw new IllegalArgumentException();
    }

    /** Bitta harfga p, qolganlariga (1−p)/(n−1) — ch[] tartibida. */
    static float[] peak(TouchDecoder d, int k, float p) {
        float[] q = new float[d.size()];
        Arrays.fill(q, (1 - p) / (d.size() - 1));
        q[k] = p;
        return q;
    }

    static float[] randomPrior(TouchDecoder d, Random rnd) {
        float[] q = new float[d.size()];
        float s = 0;
        for (int i = 0; i < q.length; i++) { q[i] = (float) Math.pow(rnd.nextFloat(), 4); s += q[i]; }
        for (int i = 0; i < q.length; i++) q[i] /= s;
        if (rnd.nextInt(4) == 0) { Arrays.fill(q, 0); q[rnd.nextInt(q.length)] = 1; }   // keskin: bitta harf 1, qolgani 0
        return q;
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        File src = new File(a[1]);
        Random rnd = new Random(11);

        // 1. Har tugma markazi → o'sha tugma (4 til), har qanday prior bilan
        for (Lang l : Lang.ALL) {
            TouchDecoder d = TouchDecoder.grid(l, W, H);
            boolean ok = true;
            for (int t = 0; t < 200; t++) {
                d.setPrior(randomPrior(d, rnd));
                for (int k = 0; k < d.size(); k++) {
                    char c = d.charAt(k);
                    float x = cx(l, c), y = cy(l, c);
                    if (d.nearest(x, y) != k || d.resolve(x, y, k) != k) ok = false;
                }
            }
            expect(ok, l.id + ": markaz → o'sha tugma (200 prior)");
        }

        // 2. Langar (70%) ichida: prior o'sha harfga 0, qo'shniga 1 — baribir o'sha tugma
        TouchDecoder uz = TouchDecoder.grid(Lang.UZ, W, H);
        int kb = idx(uz, 'b'), kn = idx(uz, 'n');
        float[] onlyN = new float[uz.size()];
        onlyN[kn] = 1;
        uz.setPrior(onlyN);
        float bx = cx(Lang.UZ, 'b'), by = cy(Lang.UZ, 'b');
        float edge = TouchDecoder.ANCHOR * W / 2 - 0.01f;
        expect(uz.resolve(bx + edge, by, kb) == kb, "langar chetida (o'ngda) b qoladi, prior n=1");
        expect(uz.resolve(bx + edge, by + TouchDecoder.ANCHOR * H / 2 - 0.01f, kb) == kb, "langar burchagida b qoladi");
        boolean anchorOk = true;
        for (int t = 0; t < 20000; t++) {
            int k = rnd.nextInt(uz.size());
            char c = uz.charAt(k);
            float x = cx(Lang.UZ, c) + (rnd.nextFloat() * 2 - 1) * TouchDecoder.ANCHOR * W / 2;
            float y = cy(Lang.UZ, c) + (rnd.nextFloat() * 2 - 1) * TouchDecoder.ANCHOR * H / 2;
            float[] p = new float[uz.size()];
            p[(k + 1) % uz.size()] = 1;
            uz.setPrior(p);
            if (uz.resolve(x, y, k) != k) anchorOk = false;
        }
        expect(anchorOk, "langar ichidagi 20 000 tasodifiy bosish — o'zgarmaydi (prior boshqa harfga 1)");
        // langardan tashqarida, b|n chegarasiga yaqin: n ehtimoli kuchli → n
        expect(uz.size() > 0, "");
        uz.setPrior(onlyN);
        expect(uz.resolve(bx + 0.45f * W, by, kb) == kn, "b|n chegarasi (b tomonida), prior n=1 → n");

        // 3. q|w chegarasi: prior w ga kuchli → w; tekis → eng yaqin
        int kq = idx(uz, 'q'), kw = idx(uz, 'w');
        float border = W, qy = cy(Lang.UZ, 'q');
        uz.setPrior(peak(uz, kw, 0.6f));
        expect(uz.resolve(border - 0.08f * W, qy, kq) == kw, "q|w: prior w kuchli → w");
        float[] flat = new float[uz.size()];
        Arrays.fill(flat, 1f / uz.size());
        uz.setPrior(flat);
        boolean flatOk = true;
        for (int t = 0; t < 5000; t++) {
            // tekis prior va siljishsiz: tugma ichida (qator o'rtasida) Gauss markazi eng yaqini — o'zgarmaydi
            int k = rnd.nextInt(uz.size());
            char c = uz.charAt(k);
            float x = cx(Lang.UZ, c) + (rnd.nextFloat() - 0.5f) * 0.98f * W, y = cy(Lang.UZ, c) + (rnd.nextFloat() - 0.5f) * 0.6f * H;
            if (uz.nearest(x, y) != k || uz.resolve(x, y, k) != k) flatOk = false;
        }
        expect(flatOk, "tekis prior: qator o'rtasida eng yaqin tugma");
        // alifbo tartibidagi prior (LetterModel.next) tugmalar tartibiga to'g'ri o'tadi
        float[] alpha = new float[Lang.UZ.alphabet.length()];
        alpha[Lang.UZ.alphabet.indexOf('w')] = 1;
        uz.setPrior(alpha, Lang.UZ.alphabet);
        expect(uz.resolve(border - 0.08f * W, qy, kq) == kw, "setPrior(alifbo tartibi): w → w tugmasi");

        // 4. prior = null → 10 000 tasodifiy bosishda resolve == nearest
        uz.setPrior(null);
        boolean nullOk = true;
        for (int t = 0; t < 10000; t++) {
            float x = rnd.nextFloat() * 12 * W - W / 2, y = rnd.nextFloat() * 4 * H - H / 2;
            int near = uz.nearest(x, y);
            if (uz.resolve(x, y, near) != near) nullOk = false;
        }
        expect(nullOk, "prior null — 100% eng yaqin tugma");
        expect(!uz.active(), "prior null — o'chiq");
        uz.setPrior(new float[3]);
        expect(!uz.active(), "noto'g'ri uzunlikdagi prior — o'chiq");

        // 5. Uzoq tugma (> 1.5 en) prior 1.0 bo'lsa ham tanlanmaydi; klaviaturadan tashqari (harf emas) — o'zgarishsiz
        int kp = idx(uz, 'p');
        uz.setPrior(peak(uz, kp, 1f));
        boolean farOk = true;
        for (int t = 0; t < 5000; t++) {
            float x = rnd.nextFloat() * 11 * W, y = rnd.nextFloat() * 3 * H;
            int near = uz.nearest(x, y);
            float nx = (x - cx(Lang.UZ, 'p')) / W, ny = (y - cy(Lang.UZ, 'p')) / H;
            if (nx * nx + ny * ny > TouchDecoder.REACH * TouchDecoder.REACH && uz.resolve(x, y, near) == kp && near != kp) farOk = false;
        }
        expect(farOk, "1.5 tugmadan uzoq harf hech qachon tanlanmaydi");
        expect(uz.resolve(5 * W, 3.7f * H, -1) == -1, "harf bo'lmagan tugma (−1) — o'zgarmaydi");
        expect(uz.resolve(5 * W, 3.7f * H, 999) == 999, "noto'g'ri indeks — o'zgarmaydi");

        // 6. undoInWord() dan keyin wordBoundary() gacha resolve == nearest
        uz.setPrior(onlyN);
        expect(uz.resolve(bx + 0.45f * W, by, kb) == kn, "⌫ dan oldin: n");
        uz.undoInWord();
        expect(!uz.active(), "⌫ — so'z oxirigacha o'chiq");
        uz.setPrior(onlyN);           // keyingi harf uchun yangi prior — baribir o'chiq
        expect(uz.resolve(bx + 0.45f * W, by, kb) == kb, "⌫ dan keyin: eng yaqin (b)");
        uz.wordBoundary();
        expect(uz.resolve(bx + 0.45f * W, by, kb) == kn, "so'z chegarasidan keyin yana yoqiq");

        // 7. observe: +0.2·h tizimli siljish, 300 bosish → o'rganilgan siljish ±10%; resetOffsets; n ≤ 800
        TouchDecoder o = TouchDecoder.grid(Lang.UZ, W, H);
        o.setLearn(true);
        for (int t = 0; t < 300; t++) {
            int k = idx(o, "asdfghjkl".charAt(t % 9));
            char c = o.charAt(k);
            o.observe(k, cx(Lang.UZ, c) + (float) rnd.nextGaussian() * 0.05f * W, cy(Lang.UZ, c) + 0.2f * H);
        }
        expect(Math.abs(o.offY(1) - 0.2) <= 0.02, "o'rganilgan dy ≈ 0.2·h ±10%: " + o.offY(1));
        expect(Math.abs(o.offX(1)) < 0.03, "dx ≈ 0: " + o.offX(1));
        expect(o.offY(0) == 0 && o.offY(2) == 0, "boshqa qatorlar o'zgarmadi");
        for (int t = 0; t < 2000; t++) o.observe(idx(o, 'a'), cx(Lang.UZ, 'a'), cy(Lang.UZ, 'a') + 0.2f * H);
        expect(o.count(1) <= TouchDecoder.MAX_N + TouchDecoder.SHRINK && o.count(1) >= TouchDecoder.MAX_N - 1, "n ≤ 800 (+50): " + o.count(1));
        o.observe(idx(o, 'a'), cx(Lang.UZ, 'a') + 3 * W, cy(Lang.UZ, 'a'));   // juda uzoq — hisobga olinmaydi
        o.resetOffsets();
        expect(o.count(1) == 0 && o.offY(1) == 0 && o.offX(1) == 0, "resetOffsets tozalaydi");
        // siljish dekoderda ishlaydi: pastga siljigan barmoq — tekis priorda yuqori qator harfi
        for (int t = 0; t < 400; t++) {
            int k = idx(o, "qwertyuiop".charAt(t % 10));
            o.observe(k, cx(Lang.UZ, o.charAt(k)), cy(Lang.UZ, o.charAt(k)) + 0.4f * H);
        }
        o.setPrior(flat);
        float ex = cx(Lang.UZ, 'd') - 0.2f * W, ey = H + 0.1f * H;   // e ostida, d tugmasining yuqori qismi (langardan tashqari)
        expect(o.nearest(ex, ey) == idx(o, 'd') && o.resolve(ex, ey, idx(o, 'd')) == idx(o, 'e'), "siljish: e ning pastga siljigan bosishi → e");

        // record / wordBoundary / undo / learn: so'z ⌫ siz tugasa o'rganiladi, aks holda yo'q; harf saqlanmaydi
        TouchDecoder r = TouchDecoder.grid(Lang.UZ, W, H);
        r.setLearn(true);
        int ka = idx(r, 'a');
        r.record(ka, cx(Lang.UZ, 'a'), cy(Lang.UZ, 'a') + 0.3f * H);
        r.record(ka, cx(Lang.UZ, 'a'), cy(Lang.UZ, 'a') + 0.3f * H);
        expect(r.pendingCount() == 2 && r.count(1) == 0, "so'z tugaguncha kutadi");
        r.wordBoundary();
        expect(r.count(1) == 2 && r.pendingCount() == 0, "so'z ⌫ siz tugadi — o'rganildi");
        r.record(ka, cx(Lang.UZ, 'a'), cy(Lang.UZ, 'a'));
        r.undoInWord();
        r.record(ka, cx(Lang.UZ, 'a'), cy(Lang.UZ, 'a'));
        r.wordBoundary();
        expect(r.count(1) == 2, "⌫ bosilgan so'z o'rganilmaydi");
        r.setLearn(false);
        r.record(ka, cx(Lang.UZ, 'a'), cy(Lang.UZ, 'a'));
        r.wordBoundary();
        expect(r.count(1) == 2 && r.pendingCount() == 0, "o'rganish o'chiq (parol/inkognito) — hech narsa");
        r.setLearn(true);
        for (int t = 0; t < TouchDecoder.MAX_PENDING + 5; t++) r.record(ka, cx(Lang.UZ, 'a'), cy(Lang.UZ, 'a'));
        r.wordBoundary();
        expect(r.count(1) == 2, "juda uzun ketma-ketlik (> 24) — o'rganilmaydi");
        r.record(ka, cx(Lang.UZ, 'a'), cy(Lang.UZ, 'a'));
        r.dropPending();
        r.wordBoundary();
        expect(r.count(1) == 2, "dropPending — o'rganmasdan tashlaydi");
        r.record(ka, cx(Lang.UZ, 'a'), cy(Lang.UZ, 'a'));
        r.setKeys(new float[0], new float[0], new float[0], new float[0], new char[0], new int[0]);
        expect(r.pendingCount() == 0 && !r.active(), "setKeys — kutilayotganlar va prior tozalanadi");

        // 8. Manba tekshiruvi: diskka yozish/saqlash yo'q
        for (String f : new String[]{"TouchDecoder.java", "LetterModel.java"}) {
            String s = new String(Files.readAllBytes(new File(src, f).toPath()), StandardCharsets.UTF_8);
            for (String bad : new String[]{"java.io.File", "SharedPreferences", "FileOutputStream", "java.net", "openFileOutput", "Log."})
                expect(!s.contains(bad), f + ": " + bad + " yo'q");
        }

        // 10/12. Haqiqiy harf modeli bilan: kito| — b|n chegarasi → b; uzc 12 ustun (ҳ, ғ qator oxirida)
        LetterModel lm;
        try (FileInputStream in = new FileInputStream(new File(assets, Lang.UZ.lettersFile()))) { lm = LetterModel.load(in); }
        TouchDecoder u2 = TouchDecoder.grid(Lang.UZ, W, H);
        u2.setPrior(lm.next("kito", Lang.UZ.alphabet, null), Lang.UZ.alphabet);
        float mid = (cx(Lang.UZ, 'b') + cx(Lang.UZ, 'n')) / 2;
        expect(u2.resolve(mid + 0.05f * W, by, u2.nearest(mid + 0.05f * W, by)) == idx(u2, 'b'), "kito + b|n chegarasi (n tomonida) → b");
        expect(u2.resolve(cx(Lang.UZ, 'n'), by, idx(u2, 'n')) == idx(u2, 'n'), "kito + n markazi → n (langar)");

        TouchDecoder uzc = TouchDecoder.grid(Lang.UZ_CYRL, W, H);
        expect(uzc.size() == 33, "uzc: 33 harf tugmasi: " + uzc.size());
        int kh = idx(uzc, 'ҳ'), kx = idx(uzc, 'х'), kg = idx(uzc, 'ғ'), ke = idx(uzc, 'э');
        expect(Math.abs(cx(Lang.UZ_CYRL, 'ҳ') - 11.5f * W) < 1e-3 && Math.abs(cx(Lang.UZ_CYRL, 'ғ') - 11.5f * W) < 1e-3, "uzc: ҳ va ғ 12-ustunda");
        float hx = cx(Lang.UZ_CYRL, 'ҳ'), hy = cy(Lang.UZ_CYRL, 'ҳ');
        uzc.setPrior(peak(uzc, kg, 0.9f));
        expect(uzc.resolve(hx, hy + 0.45f * H, kh) == kg, "uzc: ҳ|ғ chegarasi, prior ғ → ғ");
        uzc.setPrior(peak(uzc, kx, 0.9f));
        expect(uzc.resolve(hx - 0.45f * W, hy, kh) == kx, "uzc: х|ҳ chegarasi, prior х → х");
        uzc.setPrior(peak(uzc, ke, 0.9f));
        expect(uzc.resolve(hx - 0.45f * W, hy + 0.45f * H, kh) == ke, "uzc: ҳ burchagi, prior э (diagonal qo'shni) → э");
        int kj = idx(uzc, 'й');
        uzc.setPrior(peak(uzc, kj, 1f));
        expect(uzc.resolve(hx - 0.45f * W, hy, kh) != kj, "uzc: й (11 tugma uzoqda) tanlanmaydi");

        // 13. Tezlik: resolve < 0.02 ms
        TouchDecoder sp = TouchDecoder.grid(Lang.UZ, W, H);
        sp.setPrior(lm.next("ki", Lang.UZ.alphabet, null), Lang.UZ.alphabet);
        float[] xs = new float[4096], ys = new float[4096];
        int[] ns = new int[4096];
        for (int i = 0; i < xs.length; i++) { xs[i] = rnd.nextFloat() * 11 * W; ys[i] = rnd.nextFloat() * 3 * H; ns[i] = sp.nearest(xs[i], ys[i]); }
        int sink = 0;
        for (int i = 0; i < 100000; i++) sink += sp.resolve(xs[i & 4095], ys[i & 4095], ns[i & 4095]);
        long t0 = System.nanoTime();
        int N = 400000;
        for (int i = 0; i < N; i++) sink += sp.resolve(xs[i & 4095], ys[i & 4095], ns[i & 4095]);
        double per = (System.nanoTime() - t0) / 1e6 / N;
        expect(per < 0.02, "resolve < 0.02 ms: " + per);
        System.out.println("  resolve: " + String.format(java.util.Locale.ROOT, "%.5f", per) + " ms" + (sink == 42 ? " " : ""));

        System.out.println("TouchDecoderTest: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }
}
