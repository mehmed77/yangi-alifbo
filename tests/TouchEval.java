package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Ehtimoliy tegishning oflayn baholashi (1.5.0 F2; Fowler 2015 simulyator uslubi). run_tests.sh ga KIRMAYDI (korpus repoda yo'q).
 * Har harf uchun bosish = tugma markazi + Gauss shovqini (σ · tugma eni/bo'yi) + tizimli siljish dy = +0.1·bo'yi (Henze 2012).
 * Oldin = oddiy eng yaqin tugma, keyin = TouchDecoder (+ LetterModel). Tugma to'ri — Lang.rows/rowShift (Layouts bilan bir xil);
 * raqamlar qatori (yuqorida), Shift/⌫ (3-qator chetlari) va pastki qatorga tushgan bosish — harf emas (ikkalasida ham xato).
 * Matn: Leipzig o'zbek kirill gaplari → yangi lotin (Transliterator) — uz harf modeli o'qitishda ishlatilmagan.
 *   java ... TouchEval <assets> <uzb_community_2017-sentences.txt> [gaplar=2000] [urug'=1] [rejim=report|grid] [λ,…] [langar,…] [σ,…]
 */
public class TouchEval {
    static final float W = 1f, H = 1.4f;      // tugma eni va bo'yi (nisbat telefondagidek ~1:1.4)
    static final float DY = 0.1f;             // tizimli siljish (bo'y ulushida, pastga)

    static final class Res {
        long taps, errBase, errDec, words, wErrBase, wErrDec, anchorTaps, anchorChanged, changed;
        double cer(boolean dec) { return (double) (dec ? errDec : errBase) / Math.max(1, taps); }
        double wer(boolean dec) { return (double) (dec ? wErrDec : wErrBase) / Math.max(1, words); }
        double rel() { return 1 - cer(true) / Math.max(1e-12, cer(false)); }
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        int want = a.length > 2 ? Integer.parseInt(a[2]) : 2000;
        long seed = a.length > 3 ? Long.parseLong(a[3]) : 1;
        String mode = a.length > 4 ? a[4] : "report";
        List<String> sents = sentences(a[1], want, seed);
        LetterModel lm;
        try (FileInputStream in = new FileInputStream(new File(assets, "uz_letters.txt"))) { lm = LetterModel.load(in); }
        int chars = 0;
        for (String s : sents) chars += s.length();
        System.out.println("Gaplar: " + sents.size() + " (urug' " + seed + "), belgilar: " + chars);

        if (mode.equals("grid")) {
            // ixtiyoriy: [λ ro'yxati] [langar ro'yxati] [dekoder σ ro'yxati], vergul bilan
            float[] lambdas = list(a, 5, "0.3,0.5,0.7,1.0"), anchors = list(a, 6, "0.6,0.7,0.8"), sigmas = list(a, 7, "0.35,0.45,0.55");
            System.out.println("dekoder σ | λ | langar | CER oldin→keyin (nisbiy) σ_shovqin=0.45 | tasodifiy satr nisbiy");
            for (float ds : sigmas) for (float l : lambdas) for (float an : anchors) {
                Res r = run(sents, lm, 0.45f, ds, l, an, true, false, seed);
                Res z = random(lm, 0.45f, ds, l, an, seed, 3000);
                System.out.printf(Locale.ROOT, "%.2f | %.2f | %.2f | %.2f%% → %.2f%% (%+.1f%%) | %+.1f%%%n", ds, l, an,
                        100 * r.cer(false), 100 * r.cer(true), -100 * r.rel(), -100 * z.rel());
            }
            return;
        }
        float ds = TouchDecoder.SIGMA, l = TouchDecoder.LAMBDA, an = TouchDecoder.ANCHOR;
        System.out.printf(Locale.ROOT, "Dekoder: σ=%.2f λ=%.2f langar=%.2f%n", ds, l, an);
        System.out.println("σ_shovqin | yozuv | CER oldin | CER keyin | nisbiy | so'z xatosi oldin→keyin | langarda o'zgargan");
        for (float noise : new float[]{0.35f, 0.45f, 0.55f}) {
            for (int style = 0; style < 2; style++) {
                Res r = run(sents, lm, noise, ds, l, an, true, style == 1, seed);
                System.out.printf(Locale.ROOT, "%.2f | %s | %.2f%% | %.2f%% | %+.1f%% | %.1f%% → %.1f%% | %d / %d%n", noise,
                        style == 0 ? "ş/ç/ö/ğ tugmasi" : "sh/ch/o'/g' odati", 100 * r.cer(false), 100 * r.cer(true),
                        -100 * r.rel(), 100 * r.wer(false), 100 * r.wer(true), r.anchorChanged, r.anchorTaps);
            }
        }
        System.out.println("Hissalar (σ_shovqin=0.45, ş tugmasi):");
        Res full = run(sents, lm, 0.45f, ds, l, an, true, false, seed);
        Res noOff = run(sents, lm, 0.45f, ds, l, an, false, false, seed);
        Res offOnly = run(sents, lm, 0.45f, ds, 0f, an, true, false, seed);
        System.out.printf(Locale.ROOT, "  harf modeli + siljish: %+.1f%%; faqat harf modeli: %+.1f%%; faqat siljish (λ=0): %+.1f%%%n",
                -100 * full.rel(), -100 * noOff.rel(), -100 * offOnly.rel());
        System.out.println("Tasodifiy satrlar (parolga o'xshash, 8–12 harf, lug'atsiz):");
        for (float noise : new float[]{0.35f, 0.45f, 0.55f}) {
            Res z = random(lm, noise, ds, l, an, seed, 5000);
            System.out.printf(Locale.ROOT, "  σ=%.2f: CER %.2f%% → %.2f%% (%+.1f%%)%n", noise, 100 * z.cer(false), 100 * z.cer(true), -100 * z.rel());
        }
        // Tezlik
        TouchDecoder d = TouchDecoder.grid(Lang.UZ, W, H);
        float[] buf = new float[Lang.UZ.alphabet.length()];
        Random rnd = new Random(7);
        long t0 = System.nanoTime();
        int N = 200000, sink = 0;
        for (int i = 0; i < N; i++) {
            d.setPrior(lm.next(i % 2 == 0 ? "kito" : "ma", Lang.UZ.alphabet, buf), Lang.UZ.alphabet);
            float x = rnd.nextFloat() * 11 * W, y = rnd.nextFloat() * 3 * H;
            sink += d.resolve(x, y, d.nearest(x, y));
        }
        System.out.printf(Locale.ROOT, "Tezlik: next + setPrior + resolve = %.4f ms (%d)%n", (System.nanoTime() - t0) / 1e6 / N, sink % 2);
    }

    static float[] list(String[] a, int i, String def) {
        String[] p = (a.length > i ? a[i] : def).split(",");
        float[] out = new float[p.length];
        for (int k = 0; k < p.length; k++) out[k] = Float.parseFloat(p[k]);
        return out;
    }

    static List<String> sentences(String path, int want, long seed) throws Exception {
        List<String> pool = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                String s = tab >= 0 ? line.substring(tab + 1) : line;
                if (s.length() < 30 || s.length() > 300) continue;
                boolean uz = false, bad = false;
                for (int i = 0; i < s.length(); i++) {
                    char c = Character.toLowerCase(s.charAt(i));
                    if ("ўқғҳ".indexOf(c) >= 0) uz = true;
                    if (c == 'щ' || c == 'ы' || (c >= 'a' && c <= 'z')) { bad = true; break; }
                }
                if (uz && !bad) pool.add(s);
            }
        }
        Collections.shuffle(pool, new Random(seed));
        List<String> out = new ArrayList<>();
        for (String s : pool.subList(0, Math.min(want, pool.size())))
            out.add(Transliterator.convert(s, true).toLowerCase(Locale.ROOT));
        return out;
    }

    /** Sim: bitta "klaviatura" bosishi. Qaytaradi: harf tugmasi indeksi yoki −1 (raqam/Shift/⌫/pastki qator). */
    static int keyAt(TouchDecoder d, Lang lang, float x, float y) {
        float total = lang.rows[0].length() * W;
        x = Math.max(0, Math.min(total - 1e-4f, x));
        if (y < 0) return -1;                                 // raqamlar qatori
        if (y >= lang.rows.length * H) return -1;             // pastki qator (bo'sh joy va h.k.)
        if (y >= (lang.rows.length - 1) * H) {                // 3-qator: chapda Shift, o'ngda ⌫
            int r = lang.rows.length - 1;
            float l = lang.rowShift[r] * W, rr = l + lang.rows[r].length() * W;
            if (x < l || x >= rr) return -1;
        }
        return d.nearest(x, y);
    }

    static Res run(List<String> sents, LetterModel lm, float noise, float ds, float lambda, float anchor,
                   boolean learn, boolean oldHabit, long seed) {
        Lang lang = Lang.UZ;
        TouchDecoder d = TouchDecoder.grid(lang, W, H);
        d.sigma = ds; d.lambda = lambda; d.anchor = anchor;
        d.setLearn(learn);
        Random rnd = new Random(seed * 1000003L + Float.floatToIntBits(noise));
        float[] buf = new float[lang.alphabet.length()];
        Res res = new Res();
        for (String s : sents) {
            int i = 0;
            while (i < s.length()) {
                // so'z: harflar va apostrof
                int j = i;
                while (j < s.length() && (Character.isLetter(s.charAt(j)) || Suggester.norm(s.charAt(j)) == '\'')) j++;
                if (j > i) typeWord(s.substring(i, j), d, lang, lm, noise, rnd, buf, res, oldHabit);
                i = Math.max(j, i + 1);
            }
        }
        return res;
    }

    static void typeWord(String word, TouchDecoder d, Lang lang, LetterModel lm, float noise, Random rnd, float[] buf, Res res,
                         boolean oldHabit) {
        String keys = oldHabit ? word.replace("ş", "sh").replace("ç", "ch").replace("ö", "o'").replace("ğ", "g'") : word;
        StringBuilder outB = new StringBuilder(), outD = new StringBuilder();
        boolean wrongB = false, wrongD = false, any = false;
        int[] pk = new int[keys.length()];
        float[] px = new float[keys.length()], py = new float[keys.length()];
        int np = 0;
        for (int i = 0; i < keys.length(); i++) {
            char c = keys.charAt(i);
            int target = -1;
            for (int k = 0; k < d.size(); k++) if (d.charAt(k) == c) { target = k; break; }
            if (target < 0) { outB.append(c); outD.append(c); continue; }   // apostrof — o'z tugmasi (aniq), harf modeli kontekstida
            any = true;
            float tx = cx(d, lang, target), ty = cy(d, target);
            float x = tx + (float) rnd.nextGaussian() * noise * W;
            float y = ty + (float) rnd.nextGaussian() * noise * H + DY * H;
            int near = keyAt(d, lang, x, y);
            String ctx = oldHabit ? Engine.convertText(outD.toString()) : outD.toString();
            d.setPrior(lm.next(ctx, lang.alphabet, buf), lang.alphabet);
            int dec = d.resolve(x, y, near);
            boolean inAnchor = near >= 0 && Math.abs(x - tx) <= d.anchor * W / 2 && Math.abs(y - ty) <= d.anchor * H / 2 && near == target;
            res.taps++;
            if (near != target) { res.errBase++; wrongB = true; }
            if (dec != target) { res.errDec++; wrongD = true; }
            if (dec != near) res.changed++;
            if (inAnchor) { res.anchorTaps++; if (dec != near) res.anchorChanged++; }
            outB.append(near >= 0 ? d.charAt(near) : '#');
            outD.append(dec >= 0 ? d.charAt(dec) : '#');
            if (dec >= 0) { pk[np] = dec; px[np] = x; py[np] = y; np++; }
        }
        if (!any) return;
        res.words++;
        if (wrongB) res.wErrBase++;
        if (wrongD) res.wErrDec++;
        // ⌫ siz tugagan so'z (foydalanuvchi xatoni ko'rsa ⌫ bosardi) — siljish o'rganiladi
        if (!wrongD) for (int i = 0; i < np; i++) d.record(pk[i], px[i], py[i]);
        else d.undoInWord();
        d.wordBoundary();
    }

    static float cx(TouchDecoder d, Lang lang, int k) {
        int r = 0, i = k;
        while (i >= lang.rows[r].length()) { i -= lang.rows[r].length(); r++; }
        return (lang.rowShift[r] + i + 0.5f) * W;
    }

    static float cy(TouchDecoder d, int k) {
        Lang lang = Lang.UZ;
        int r = 0, i = k;
        while (i >= lang.rows[r].length()) { i -= lang.rows[r].length(); r++; }
        return (r + 0.5f) * H;
    }

    /** Parolga o'xshash tasodifiy satrlar (tugmadagi harflardan, tekis): harf modeli bu yerda yordam bermaydi. */
    static Res random(LetterModel lm, float noise, float ds, float lambda, float anchor, long seed, int count) {
        Lang lang = Lang.UZ;
        TouchDecoder d = TouchDecoder.grid(lang, W, H);
        d.sigma = ds; d.lambda = lambda; d.anchor = anchor;
        d.setLearn(false);
        Random rnd = new Random(seed + 99);
        String letters = String.join("", lang.rows);
        float[] buf = new float[lang.alphabet.length()];
        Res res = new Res();
        for (int n = 0; n < count; n++) {
            int len = 8 + rnd.nextInt(5);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < len; i++) sb.append(letters.charAt(rnd.nextInt(letters.length())));
            typeWord(sb.toString(), d, lang, lm, noise, rnd, buf, res, false);
        }
        return res;
    }
}
