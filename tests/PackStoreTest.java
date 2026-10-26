package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * PackStore — klaviatura va imlo tekshiruvi uchun umumiy paketlar ombori (D-033).
 *   java ... PackStoreTest <assets>
 */
public class PackStoreTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    /** Diskdan o'qiydi va nechta fayl ochilganini sanaydi (bir paket ikki marta yuklanmasligini tekshirish uchun). */
    static final class Counting implements LanguagePack.Opener {
        final File dir;
        final AtomicInteger opens = new AtomicInteger(), words = new AtomicInteger(), ngrams = new AtomicInteger();
        Counting(File dir) { this.dir = dir; }
        @Override public InputStream open(String name) throws IOException {
            opens.incrementAndGet();
            if (name.endsWith("_words.txt")) words.incrementAndGet();
            if (name.endsWith("_ngrams.txt")) ngrams.incrementAndGet();
            return new FileInputStream(new File(dir, name));
        }
    }

    /** Chekka holatlar (tester): release → boshqa til, dropFull → qayta full, ochib bo'lmaydigan fayllar. */
    static void edgeCases(File assets) {
        // --- release dan keyin boshqa til: yangi yengil paket, eski til qaytmaydi
        PackStore s = new PackStore();
        Counting o = new Counting(assets);
        LanguagePack uz = s.forSpell(Lang.UZ, o, 0);
        expect(!s.release(-5), "release: vaqt orqaga ketsa (now < lightUsed) — tashlanmaydi");
        expect(s.release(PackStore.LIGHT_TTL_MS), "release: uz yengil paketi tashlandi");
        expect(!s.release(10 * PackStore.LIGHT_TTL_MS), "release: paket yo'q — false");
        LanguagePack ru = s.forSpell(Lang.RU, o, PackStore.LIGHT_TTL_MS + 1);
        expect(ru != null && ru.light && ru.lang == Lang.RU && ru.usable() && s.hasLight(), "release → forSpell(ru): ru yengil paketi");
        expect(SpellLogic.check("превет", ru, null).typo, "release → ru: tekshiruv ishlaydi");
        LanguagePack uz2 = s.forSpell(Lang.UZ, o, PackStore.LIGHT_TTL_MS + 2);
        expect(uz2 != uz && uz2.lang == Lang.UZ && o.words.get() == 3, "uz qaytadan yuklandi (ru o'rniga): " + o.words.get());
        // forSpell ishlatilgani TTL ni yangilaydi
        expect(!s.release(PackStore.LIGHT_TTL_MS + 2 + PackStore.LIGHT_TTL_MS - 1), "release: oxirgi ishlatishdan TTL o'tmagan");
        // onDestroy dagi chaqiruv (Long.MAX_VALUE / 2) — darhol bo'shatadi, toshib ketmaydi
        expect(s.release(Long.MAX_VALUE / 2) && !s.hasLight(), "release(MAX/2): yengil paket darhol bo'shadi");

        // --- release to'liq paketga tegmaydi
        LanguagePack full = s.full(Lang.UZ, o);
        expect(!s.release(Long.MAX_VALUE / 2) && s.forSpell(Lang.UZ, o, 0) == full, "release: klaviatura paketi qoladi");

        // --- dropFull dan keyin klaviatura qaytadan full: yangi to'liq paket, shu tilning yengili tashlanadi
        s.dropFull();
        LanguagePack lightUz = s.forSpell(Lang.UZ, o, 100);
        expect(lightUz.light && lightUz != full, "dropFull → imlo tekshiruvi yengil paketga o'tdi");
        int before = o.words.get();
        LanguagePack full2 = s.full(Lang.UZ, o);
        expect(full2 != full && !full2.light && full2.ngrams != null && full2.usable(), "dropFull → full: yangi to'liq paket");
        expect(o.words.get() == before + 1 && !s.hasLight(), "dropFull → full: bir marta yuklandi, yengil paket tashlandi");
        expect(s.forSpell(Lang.UZ, o, 200) == full2, "dropFull → full: imlo tekshiruvi yana to'liq paketni oladi");
        s.dropFull();
        s.dropFull();
        expect(s.forSpell(Lang.EN, o, 300).light, "dropFull ikki marta — istisno yo'q");

        // --- Opener xato beradi (fayl yo'q / null / RuntimeException): paket bo'sh, check OK, istisno yo'q
        LanguagePack.Opener[] broken = {
            new LanguagePack.Opener() { @Override public InputStream open(String n) throws IOException { throw new java.io.FileNotFoundException(n); } },
            new LanguagePack.Opener() { @Override public InputStream open(String n) { return null; } },
            new LanguagePack.Opener() { @Override public InputStream open(String n) { throw new IllegalStateException("assets yopiq"); } },
        };
        for (int i = 0; i < broken.length; i++) {
            PackStore b = new PackStore();
            try {
                LanguagePack lp = b.forSpell(Lang.UZ, broken[i], 0);
                expect(lp != null && lp.light && !lp.usable() && lp.dict == null, "opener " + i + ": yengil paket bo'sh");
                SpellLogic.Result r = SpellLogic.check("kitbo", lp, null);
                SpellLogic.Result r2 = SpellLogic.check("Kitbo", lp, null, true, false);
                expect(!r.typo && r.suggestions.length == 0 && !r2.typo, "opener " + i + ": check — OK");
                LanguagePack fp = b.full(Lang.RU, broken[i]);
                expect(fp != null && !fp.usable() && !SpellLogic.check("превет", fp, null).typo, "opener " + i + ": to'liq paket bo'sh, check OK");
            } catch (Throwable t) {
                expect(false, "opener " + i + ": istisno otildi: " + t);
            }
        }
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);

        // --- klaviatura umuman yuklanmagan (foydalanuvchi Gboard bilan yozadi): imlo tekshiruvi o'zi yengil paket yuklaydi
        PackStore s = new PackStore();
        Counting o = new Counting(assets);
        LanguagePack p = s.forSpell(Lang.UZ, o, 0);
        expect(p != null && p.light && p.ngrams == null, "IME'siz: yengil paket, n-gramsiz");
        expect(p.usable() && p.block != null, "IME'siz: lug'at va qo'pol so'zlar filtri bor");
        expect(o.ngrams.get() == 0 && o.words.get() == 1, "IME'siz: n-gram fayli ochilmadi, lug'at — bir marta");
        expect(SpellLogic.check("kitbo", p, null).typo, "IME'siz: imlo tekshiruvi ishlaydi (kitbo — xato)");
        expect(s.forSpell(Lang.UZ, o, 1000) == p && o.words.get() == 1, "yengil paket qayta yuklanmaydi");

        // --- release: 2 daqiqa ishlatilmasa tashlanadi
        expect(!s.release(1000 + PackStore.LIGHT_TTL_MS - 1), "2 daqiqadan oldin tashlanmaydi");
        expect(s.hasLight(), "hali bor");
        expect(s.release(1000 + PackStore.LIGHT_TTL_MS), "2 daqiqadan keyin tashlandi");
        expect(!s.hasLight(), "yengil paket yo'q");
        s.forSpell(Lang.UZ, o, 5000);
        expect(o.words.get() == 2, "tashlangandan keyin qayta yuklanadi");

        // --- klaviatura shu tilni to'liq yukladi: yengili tashlanadi, imlo tekshiruvi aynan o'sha paketni oladi
        LanguagePack full = s.full(Lang.UZ, o);
        expect(!full.light && full.ngrams != null, "to'liq paket n-gram bilan");
        expect(!s.hasLight(), "to'liq paket kelganda shu tilning yengili tashlandi");
        expect(s.forSpell(Lang.UZ, o, 6000) == full, "imlo tekshiruvi klaviatura paketini ishlatadi (ikkinchi nusxa yo'q)");
        expect(s.full(Lang.UZ, o) == full, "to'liq paket qayta yuklanmaydi");

        // --- boshqa tilga imlo tekshiruvi: yengil paket, ko'pi bilan bittasi
        LanguagePack ru = s.forSpell(Lang.RU, o, 7000);
        expect(ru.light && ru.lang == Lang.RU, "ru — yengil paket");
        LanguagePack en = s.forSpell(Lang.EN, o, 8000);
        expect(en.light && en.lang == Lang.EN && s.forSpell(Lang.UZ, o, 8000) == full, "en yengil paketi ru o'rnida; uz — to'liq");

        // --- klaviatura boshqa tilga o'tdi: eski to'liq paket tashlanadi; klaviatura yopilsa — dropFull
        LanguagePack fullEn = s.full(Lang.EN, o);
        expect(fullEn.lang == Lang.EN && !s.hasLight(), "klaviatura en: en yengili tashlandi");
        expect(s.forSpell(Lang.UZ, o, 9000).light, "uz endi yengil paketdan");
        s.dropFull();
        expect(s.forSpell(Lang.EN, o, 9500).light, "klaviatura yopildi — en yengil paketdan");

        // --- parallel: 8 ta binder oqimi bir vaqtda — paket bir marta yuklanadi
        final PackStore ps = new PackStore();
        final Counting oc = new Counting(assets);
        final CountDownLatch go = new CountDownLatch(1), done = new CountDownLatch(8);
        final LanguagePack[] got = new LanguagePack[8];
        for (int i = 0; i < 8; i++) {
            final int k = i;
            new Thread(new Runnable() {
                @Override public void run() {
                    try { go.await(); got[k] = ps.forSpell(Lang.UZ, oc, 0); } catch (InterruptedException ignored) {}
                    done.countDown();
                }
            }).start();
        }
        go.countDown();
        done.await();
        boolean same = true;
        for (LanguagePack g : got) if (g != got[0] || g == null) same = false;
        expect(same, "8 oqim — bitta nusxa");
        expect(oc.words.get() == 1, "8 oqim — lug'at bir marta ochildi (" + oc.words.get() + ")");

        // --- klaviatura va imlo tekshiruvi parallel (klaviatura fon oqimi + binder)
        final PackStore pm = new PackStore();
        final Counting om = new Counting(assets);
        final CountDownLatch g2 = new CountDownLatch(1), d2 = new CountDownLatch(2);
        final LanguagePack[] r2 = new LanguagePack[2];
        new Thread(new Runnable() { @Override public void run() {
            try { g2.await(); r2[0] = pm.full(Lang.UZ, om); } catch (InterruptedException ignored) {} d2.countDown(); } }).start();
        new Thread(new Runnable() { @Override public void run() {
            try { g2.await(); r2[1] = pm.forSpell(Lang.UZ, om, 0); } catch (InterruptedException ignored) {} d2.countDown(); } }).start();
        g2.countDown();
        d2.await();
        expect(r2[0] != null && r2[1] != null && r2[1].usable(), "parallel: ikkalasi ham paket oldi");
        expect(om.words.get() <= 2, "parallel: ko'pi bilan 2 yuklash (yengil + to'liq): " + om.words.get());
        expect(pm.forSpell(Lang.UZ, om, 1) == r2[0] && !pm.hasLight(), "parallel: oxirida faqat to'liq paket qoladi");

        edgeCases(assets);

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }
}
