package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * 1.9.0 F2 "Oson yoziş": sakrovchi tegish filtri (TapFilter), uzoq bosish vaqtlari, DOUBLE_OK ro'yxatlari (haqiqiy lug'atdan qayta
 * hisoblanadi), haqiqiy harf modelida qo'shaloq harflar o'tishi, KeyboardView ulanishi (manba: ruxsatsiz ovoz, tebranish ruxsati yo'q).
 *   java ... TapFilterTest <assets> <java manba papkasi>
 */
public class TapFilterTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static float[] prior(String alphabet, char c, float p) {
        float[] out = new float[alphabet.length()];
        float rest = (1 - p) / (out.length - 1);
        for (int i = 0; i < out.length; i++) out[i] = rest;
        out[alphabet.indexOf(c)] = p;
        return out;
    }

    public static void main(String[] a) throws Exception {
        String al = Lang.UZ.alphabet;
        TapFilter f = new TapFilter();
        f.setLang(Lang.UZ);

        // 1. Oyna va harf modeli
        f.up('a', 1000);
        expect(f.drop('a', 1060, prior(al, 'a', 0.001f), al), "60 ms, P = 0.001 — sakrash, tashlanadi");
        f.up('t', 1000);
        expect(!f.drop('t', 1060, prior(al, 't', 0.3f), al), "kat|t: P = 0.3 — qo'shaloq harf, o'tadi");
        f.up('a', 1000);
        expect(!f.drop('a', 1200, prior(al, 'a', 0.001f), al), "200 ms — oynadan tashqari, o'tadi");
        expect(!f.drop('a', 1000 + TapFilter.WINDOW_MS, prior(al, 'a', 0.001f), al), "aynan WINDOW_MS — o'tadi");
        expect(f.drop('a', 1000 + TapFilter.WINDOW_MS - 1, prior(al, 'a', 0.001f), al), "WINDOW_MS − 1 — tashlanadi");
        expect(!f.drop('b', 1060, prior(al, 'b', 0.001f), al), "boshqa harf — o'tadi");
        expect(f.drop('A', 1060, prior(al, 'a', 0.001f), al), "katta harf (Shift) — o'sha tugma");
        expect(!f.drop('a', 990, prior(al, 'a', 0.001f), al), "vaqt orqaga (soat) — o'tadi");
        expect(!f.drop('a', 1060, prior(al, 'a', TapFilter.P_MIN), al), "P = P_MIN — o'tadi (qat'iy kichik)");
        f.up((char) 0, 1000);
        expect(!f.drop('a', 1060, prior(al, 'a', 0.001f), al), "oldingi tugma böşliq/⌫ (0) — o'tadi");

        // 2. Prior yo'q — DOUBLE_OK ro'yxati (uz)
        for (char c : "lktsnmry".toCharArray()) {
            f.up(c, 1000);
            expect(!f.drop(c, 1060, null, al), "prior yo'q: '" + c + "' qo'shaloq bo'ladi — o'tadi");
            expect(TapFilter.doubleOk(c, Lang.UZ), "doubleOk('" + c + "', UZ)");
        }
        for (char c : "şğ".toCharArray()) {
            f.up(c, 1000);
            expect(f.drop(c, 1060, null, al), "prior yo'q: '" + c + "' — 60 ms da tashlanadi");
        }
        // ç: lug'atda 0.11% so'zda qo'shaloq (aççiq, iççak) — ro'yxatda (spetsifikatsiyadagi misoldan farq, ma'lumot ustun)
        expect(TapFilter.doubleOk('ç', Lang.UZ), "ç — lug'at bo'yicha qo'shaloq bo'ladi (aççiq)");
        f.up('l', 1000);
        expect(!f.drop('l', 1060, null, null), "alphabet null — prior ishlatilmaydi, ro'yxat");
        TapFilter noLang = new TapFilter();
        noLang.up('ş', 1000);
        expect(!noLang.drop('ş', 1060, null, al), "til noma'lum va prior yo'q — hech narsa tashlanmaydi");
        noLang.up('ş', 1000);
        expect(noLang.drop('ş', 1060, prior(al, 'ş', 0.001f), al), "til noma'lum, prior bor — prior bo'yicha");
        expect(TapFilter.doubleOk('x', null), "doubleOk(til null) — o'tadi");
        expect(TapFilter.doubleOk('н', Lang.RU) && TapFilter.doubleOk('л', Lang.UZ_CYRL) && TapFilter.doubleOk('l', Lang.EN),
                "ru н, uzc л, en l — qo'shaloq");
        expect(!TapFilter.doubleOk('ш', Lang.RU) && !TapFilter.doubleOk('ҳ', Lang.UZ_CYRL) && !TapFilter.doubleOk('w', Lang.EN),
                "ru ш, uzc ҳ, en w — tashlanadi");

        // 3. reset va ketma-ket sakrashlar
        f.up('a', 1000);
        f.reset();
        expect(!f.drop('a', 1010, prior(al, 'a', 0.001f), al), "reset dan keyin hech narsa tashlanmaydi");
        f.up('a', 2000);                                            // haqiqiy bosish
        expect(f.drop('a', 2050, prior(al, 'a', 0.001f), al), "1-sakrash tashlanadi");
        f.up('a', 2080);                                            // tashlangan bosish ham qo'yib yuboriladi
        expect(f.drop('a', 2120, prior(al, 'a', 0.001f), al), "2-sakrash ham tashlanadi");
        f.up('a', 2150);
        expect(!f.drop('a', 2400, prior(al, 'a', 0.001f), al), "keyingi haqiqiy bosish (250 ms) — o'tadi");

        // 3b. Joy bo'yicha (dekoderdan oldin): xom tugma yoki NEAR × tugma eni ichidagi nuqta — oldingi YOZILGAN harf takrori tekshiriladi
        float W = 30f;
        TapFilter g = new TapFilter();
        g.setLang(Lang.UZ);
        g.up('a', 'a', 15, 21, false, 1000);
        expect(g.drop('a', 15, 21, W, 1060, prior(al, 'a', 0.001f), al), "o'sha nuqta, o'sha tugma — tashlanadi");
        g.up('a', 'a', 15, 21, false, 1000);
        expect(g.drop('s', 15 + 0.45f * W, 21, W, 1060, prior(al, 'a', 0.001f), al), "chetdan qo'shni s ga o'tgan sakrash (0.45 eni) — tashlanadi");
        g.up('a', 'a', 15, 21, false, 1000);
        expect(!g.drop('s', 15 + 0.9f * W, 21, W, 1060, prior(al, 'a', 0.001f), al), "uzoq nuqta (0.9 eni), boshqa tugma — o'tadi");
        g.up('a', 'a', 15, 21, false, 1000);
        expect(!g.drop('s', 15 + 0.45f * W, 21, W, 1060, prior(al, 'a', 0.3f), al), "yaqin, lekin a takrori ehtimoli yuqori — o'tadi");
        g.up('a', 'a', 15, 21, false, 1000);
        expect(!g.drop('s', 15 + 0.45f * W, 21, W, 1200, prior(al, 'a', 0.001f), al), "yaqin, lekin 200 ms — o'tadi");
        // dekoder birinchi bosishni burgan: xom a, yozilgan s — sakrash a da (xom) ham, s da (yozilgan) ham taniladi; P — s bo'yicha
        g.up('s', 'a', 15, 21, false, 1000);
        expect(g.drop('a', Float.NaN, Float.NaN, 0, 1060, prior(al, 's', 0.001f), al), "xom tugma bir xil (a) — s takrori kam ehtimolli, tashlanadi");
        g.up('s', 'a', 15, 21, false, 1000);
        expect(g.drop('s', Float.NaN, Float.NaN, 0, 1060, prior(al, 's', 0.001f), al), "yozilgan harf (s) — tashlanadi");
        g.up('s', 'a', 15, 21, false, 1000);
        expect(!g.drop('a', 15, 21, W, 1060, prior(al, 's', 0.4f), al), "s qo'shaloq ehtimoli yuqori — o'tadi");
        // tashlangan bosish oxirgi harf va nuqtani o'zgartirmaydi (dekoder uni qo'shniga burgan bo'lsa ham): ketma-ket sakrashlar
        g.up('a', 'a', 15, 21, false, 2000);
        expect(g.drop('s', 15 + 0.4f * W, 21, W, 2050, prior(al, 'a', 0.001f), al), "1-sakrash (s tomonda) — tashlanadi");
        g.up('s', 's', 15 + 0.4f * W, 21, true, 2080);
        expect(g.drop('a', 15, 21, W, 2120, prior(al, 'a', 0.001f), al), "2-sakrash — oxirgi harf hali a, tashlanadi");
        g.up('a', 'a', 15, 21, true, 2150);
        expect(!g.drop('a', 15, 21, W, 2400, prior(al, 'a', 0.001f), al), "250 ms — o'tadi");
        // boshqa tugma (0) — nuqta unutiladi; sirpanishdan keyin nuqta noma'lum (NaN) — faqat harf bo'yicha
        g.up('a', 'a', 15, 21, false, 3000);
        g.up((char) 0, (char) 0, 15, 21, false, 3010);
        expect(!g.drop('a', 15, 21, W, 3050, prior(al, 'a', 0.001f), al), "Shift/böşliq orada — o'tadi");
        g.up('n', 'n', Float.NaN, Float.NaN, false, 4000);
        expect(!g.drop('m', 1, 1, W, 4050, prior(al, 'n', 0.001f), al) && g.drop('n', 1, 1, W, 4050, prior(al, 'n', 0.001f), al),
                "sirpanishdan keyin: nuqta yo'q — faqat o'sha harf");
        g.up('a', 'a', 15, 21, false, 5000);
        g.reset();
        expect(!g.drop('a', 15, 21, W, 5050, prior(al, 'a', 0.001f), al), "reset — nuqta ham unutiladi");
        expect(TapFilter.NEAR > 0.3f && TapFilter.NEAR < 1f, "NEAR qo'shni tugma markazidan kichik (yarim tugma atrofi)");
        // holdMs: Avto — o'zgarishsiz, aks holda uzoq bosishdan qisqa emas
        expect(TapFilter.holdMs(600, 350) == 600 && TapFilter.holdMs(450, 350) == 450, "holdMs Avto (350) — 600 / 450");
        expect(TapFilter.holdMs(450, 600) == 600 && TapFilter.holdMs(600, 1500) == 1500, "holdMs — uzoq bosishdan qisqa emas");

        // 4. Uzoq bosish va ⌫ takrori
        expect(TapFilter.longPressMs(0, 400) == 350, "Avto, tizim 400 → 350");
        expect(TapFilter.longPressMs(0, 500) == 350, "Avto, tizim 500 (standart) → 350 (xatti-harakat o'zgarmaydi)");
        expect(TapFilter.longPressMs(0, 1000) == 1000, "Avto, tizim 1000 (Long) → 1000");
        expect(TapFilter.longPressMs(0, 3000) == 1500, "Avto, tizim 3000 → 1500 (chegara)");
        expect(TapFilter.longPressMs(600, 400) == 600, "600 tanlangan → 600 (tizimga qaramaydi)");
        expect(TapFilter.longPressMs(350, 1000) == 350 && TapFilter.longPressMs(900, 0) == 900, "350, 900");
        expect(TapFilter.longPressMs(-5, 400) == 350, "manfiy (buzilgan sozlama) — Avto");
        expect(TapFilter.longPressMs(99999, 400) == 1500, "juda katta — 1500");
        expect(TapFilter.repeatStartMs(350) == 380 && TapFilter.repeatStartMs(600) == 630 && TapFilter.repeatStartMs(1500) == 1530,
                "⌫ takrori boshlanishi max(380, uzoq bosish + 30)");
        expect(TapFilter.repeatMs(350) == 50 && TapFilter.repeatMs(599) == 50 && TapFilter.repeatMs(600) == 100 && TapFilter.repeatMs(900) == 100,
                "⌫ takrori tezligi: < 600 → 50, ≥ 600 → 100");
        expect(TapFilter.LONG_CHOICES[0] == TapFilter.LONG_AUTO && TapFilter.LONG_CHOICES.length == 4, "4 tanlov, birinchisi Avto");
        for (int ch : TapFilter.LONG_CHOICES) {
            String n = TapFilter.longName(ch);
            expect(n != null && !n.isEmpty() && n.indexOf("sh") < 0 && n.indexOf("o'") < 0, "nomi yangi alifboda: " + n);
        }

        // 6. DOUBLE_OK ro'yxati haqiqiy lug'atdan qayta hisoblanganda bir xil (so'zlarning ≥ 0.1% ida qo'shaloq)
        File assets = new File(a.length > 0 ? a[0] : "app/src/main/assets");
        for (Lang l : Lang.ALL) {
            File w = new File(assets, l.words);
            if (!w.exists()) { System.out.println("(o'tkazildi: " + w + ")"); continue; }
            String got = doubles(w, l.alphabet);
            expect(got.equals(TapFilter.doubles(l)), l.id + ": DOUBLE_OK = " + TapFilter.doubles(l) + ", lug'atdan: " + got);
        }

        // Haqiqiy harf modeli: keng tarqalgan qo'shaloq harflar P ≥ P_MIN (o'tadi), qo'shaloqsiz joylar < P_MIN (sakrash tashlanadi)
        File lf = new File(assets, "uz_letters.txt");
        if (lf.exists()) {
            LetterModel lm;
            try (FileInputStream in = new FileInputStream(lf)) { lm = LetterModel.load(in); }
            String[][] pass = {{"kat", "t"}, {"al", "l"}, {"muham", "m"}, {"ik", "k"}, {"yil", "l"}};
            for (String[] p : pass) {
                float[] pr = lm.next(p[0], al, null);
                f.up(p[1].charAt(0), 1000);
                expect(!f.drop(p[1].charAt(0), 1060, pr, al), "uz harf modeli: " + p[0] + "|" + p[1] + " P=" + pr[al.indexOf(p[1])] + " — o'tadi");
            }
            String[][] drop = {{"salo", "o"}, {"qalay", "y"}, {"kitob", "b"}, {"salom", "m"}, {"yaxş", "ş"}, {"bu", "u"}};
            for (String[] p : drop) {
                float[] pr = lm.next(p[0], al, null);
                f.up(p[1].charAt(0), 1000);
                expect(f.drop(p[1].charAt(0), 1060, pr, al), "uz harf modeli: " + p[0] + "|" + p[1] + " P=" + pr[al.indexOf(p[1])] + " — sakrash tashlanadi");
            }
        }

        // KeyboardView ulanishi (manba): ovoz ruxsatsiz, tebranish ruxsati talab qiladigan API yo'q, tashlangan bosish o'rganilmaydi
        File src = new File(a.length > 1 ? a[1] : "app/src/main/java/uz/yangialifbo/keyboard");
        File kv = new File(src, "KeyboardView.java");
        if (kv.exists()) {
            String s = new String(Files.readAllBytes(kv.toPath()), StandardCharsets.UTF_8);
            expect(s.contains("playSoundEffect") && s.contains("RINGER_MODE_NORMAL"), "ovoz — playSoundEffect, faqat oddiy qo'ng'iroq rejimida");
            expect(!s.contains("Vibrator") && !s.contains("VIBRATE"), "Vibrator/VIBRATE yo'q (ruxsat talab qiladi)");
            expect(!s.contains("LONG_PRESS_MS") && s.contains("longPressMs"), "uzoq bosish — maydon (sozlama), konstanta emas");
            int b = s.indexOf("if (wasBounce && k.code == Layouts.CHAR)"), t = s.indexOf("touchTyped(k, k == decodedDown");
            expect(b > 0 && t > b, "sakrash touchTyped dan oldin qaytadi (o'rganilmaydi)");
            expect(s.contains("if (on) tapFilter = null;"), "setPassword(true) — filtr o'chadi");
            File ime = new File(src, "AlifboIME.java");
            String is = new String(Files.readAllBytes(ime.toPath()), StandardCharsets.UTF_8);
            expect(is.contains("view.setTapFilter(prefs.getBoolean(Settings.TAP_FILTER, false) && !sensitiveField"), "AlifboIME: parol maydonida filtr yo'q");
            expect(is.contains("ViewConfiguration.getLongPressTimeout()"), "AlifboIME: Avto — tizim uzoq bosish vaqti");
        }

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }

    /** Lug'atdagi so'zlarning ≥ 0.1% ida qo'shaloq uchraydigan harflar (alifbo tartibida). */
    static String doubles(File words, String alphabet) throws Exception {
        int n = 0;
        int[] cnt = new int[alphabet.length()];
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(words), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("#")) continue;
                int tab = line.indexOf('\t');
                String w = (tab >= 0 ? line.substring(0, tab) : line).toLowerCase(java.util.Locale.ROOT).replace('ё', 'е');
                n++;
                boolean[] seen = new boolean[alphabet.length()];
                for (int i = 0; i + 1 < w.length(); i++) {
                    if (w.charAt(i) != w.charAt(i + 1)) continue;
                    int k = alphabet.indexOf(w.charAt(i));
                    if (k >= 0) seen[k] = true;
                }
                for (int k = 0; k < seen.length; k++) if (seen[k]) cnt[k]++;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < cnt.length; k++) if (cnt[k] >= 0.001 * n) sb.append(alphabet.charAt(k));
        return sb.toString();
    }
}
