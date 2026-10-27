package uz.yangialifbo.keyboard;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;

/**
 * 1.8.0 F1: boshqa til rejimida yozilgan o'zbekcha so'z — CrossLang (en: yaxshimisiz → yaxşimisiz, ru: кандай → қандай / qanday),
 * faqat taklif.
 *   java ... CrossLangTest <assets>
 */
public class CrossLangTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static File assets;
    static final Lang UZ = Lang.UZ, UZC = Lang.UZ_CYRL, RU = Lang.RU, EN = Lang.EN;

    /** Kichik ro'yxat (front coding formati, prefiks 0): "köl1" — so'z + daraja (A-J — bosh harfli). */
    static LayoutSwap.Words small(String... entries) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (String e : entries) sb.append('0').append(e).append('\n');
        return LayoutSwap.Words.load(new ByteArrayInputStream(sb.toString().getBytes("UTF-8")));
    }

    static LayoutSwap.Words words(Lang l) throws IOException {
        try (InputStream in = new FileInputStream(new File(assets, "swap_" + l.id + ".txt"))) { return LayoutSwap.Words.load(in); }
    }

    static Suggester dict(Lang l) throws IOException {
        try (InputStream in = new FileInputStream(new File(assets, l.words))) { return Suggester.load(in); }
    }

    static LayoutSwap.Known known(final Suggester d, final boolean typing) {
        return new LayoutSwap.Known() {
            @Override public boolean known(String k) { return d.contains(k); }
            @Override public boolean hasContinuation(String k) { return typing && d.hasContinuation(k, 0); }
        };
    }

    static final LayoutSwap.Known NONE = new LayoutSwap.Known() {
        @Override public boolean known(String k) { return false; }
        @Override public boolean hasContinuation(String k) { return false; }
    };

    static List<String> v(String t, Lang a, Lang b) { return CrossLang.variants(t, a, b, CrossLang.MAX_VARIANTS); }

    public static void main(String[] a) throws Exception {
        assets = new File(a[0]);

        // 1. Yo'nalishlar
        expect(CrossLang.pair(EN, UZ) && CrossLang.pair(RU, UZC) && CrossLang.pair(RU, UZ), "pair: en→uz, ru→uzc, ru→uz");
        expect(!CrossLang.pair(UZ, EN) && !CrossLang.pair(UZC, RU) && !CrossLang.pair(EN, UZC) && !CrossLang.pair(UZ, UZ)
                && !CrossLang.pair(RU, EN) && !CrossLang.pair(null, UZ) && !CrossLang.pair(EN, null), "pair: qolganlari false");

        // 2. en → uz variantlari
        expect("yaxşi".equals(v("yaxshi", EN, UZ).get(0)), "yaxshi → birinchisi yaxşi: " + v("yaxshi", EN, UZ));
        expect(v("ozbek", EN, UZ).contains("özbek"), "ozbek ∋ özbek: " + v("ozbek", EN, UZ));
        expect(v("togri", EN, UZ).contains("töğri") && CrossLang.flips("togri", "töğri", EN, UZ) == 2, "togri ∋ töğri (2 o'zgarish)");
        expect(v("xayot", EN, UZ).contains("hayot"), "xayot ∋ hayot: " + v("xayot", EN, UZ));
        expect("özbekiston".equals(v("o'zbekiston", EN, UZ).get(0)), "o'zbekiston → 0 o'zgarish özbekiston");
        List<String> many = v("ogohlantirgichxonaga", EN, UZ);
        expect(many.size() <= CrossLang.MAX_VARIANTS && many.size() > 10, "≤ MAX_VARIANTS: " + many.size());
        int prev = -1;
        boolean mono = true;
        for (String s : many) { int f = CrossLang.flips("ogohlantirgichxonaga", s, EN, UZ); if (f < prev || f > CrossLang.MAX_FLIPS) mono = false; prev = f; }
        expect(mono && CrossLang.flips("ogohlantirgichxonaga", many.get(0), EN, UZ) == 0, "flips o'sib boradi, birinchisi 0");
        expect(new HashSet<>(many).size() == many.size(), "takrorsiz");
        expect(CrossLang.flips("xayot", "abc", EN, UZ) == -1, "variant emas → −1");

        // 3. ru → uzc variantlari
        expect(v("рахмат", RU, UZC).contains("раҳмат"), "рахмат ∋ раҳмат: " + v("рахмат", RU, UZC));
        expect(v("кандай", RU, UZC).contains("қандай"), "кандай ∋ қандай");
        expect(v("куп", RU, UZC).contains("кўп"), "куп ∋ кўп: " + v("куп", RU, UZC));
        expect(v("мышь", RU, UZC).isEmpty() && v("щука", RU, UZ).isEmpty(), "ы/щ → bo'sh");

        // 4. ru → uz variantlari
        expect(v("кандай", RU, UZ).contains("qanday"), "кандай ∋ qanday: " + v("кандай", RU, UZ));
        expect(v("ёшлар", RU, UZ).contains("yoşlar"), "ёшлар ∋ yoşlar: " + v("ёшлар", RU, UZ));
        expect(v("рахмат", RU, UZ).contains("rahmat"), "рахмат ∋ rahmat");
        List<String> ru = v("хукукий", RU, UZ);
        expect(new HashSet<>(ru).size() == ru.size() && ru.contains("huquqiy"), "takrorsiz, хукукий ∋ huquqiy: " + ru);

        // Haqiqiy fayllar
        LayoutSwap.Words wUz = words(UZ), wUzc = words(UZC), wRu = words(RU);
        Suggester dEn = dict(EN), dRu = dict(RU);
        LayoutSwap.Known kEn = known(dEn, true), kRu = known(dRu, true), kEnDone = known(dEn, false);

        // 5. decide en → uz
        expect("rahmat".equals(CrossLang.decide("rahmat", EN, UZ, wUz, kEn)), "rahmat → rahmat (til almashishi uchun): "
                + CrossLang.decide("rahmat", EN, UZ, wUz, kEn));
        expect("yaxşimisiz".equals(CrossLang.decide("yaxshimisiz", EN, UZ, wUz, kEn)), "yaxshimisiz → "
                + CrossLang.decide("yaxshimisiz", EN, UZ, wUz, kEn));
        expect("Özbekiston".equals(CrossLang.decide("Ozbekiston", EN, UZ, wUz, kEn)), "Ozbekiston → " + CrossLang.decide("Ozbekiston", EN, UZ, wUz, kEn));
        expect("Özbekiston".equals(CrossLang.decide("ozbekiston", EN, UZ, wUz, kEn))
                && "Özbekiston".equals(CrossLang.decide("o'zbekiston", EN, UZ, wUz, kEn)), "ozbekiston / o'zbekiston → Özbekiston (ro'yxatda bosh harfli)");
        expect("töğri".equals(CrossLang.decide("togri", EN, UZ, wUz, kEn)), "togri → " + CrossLang.decide("togri", EN, UZ, wUz, kEn));
        expect("hayot".equals(CrossLang.decide("xayot", EN, UZ, wUz, kEn)), "xayot → " + CrossLang.decide("xayot", EN, UZ, wUz, kEn));
        expect(CrossLang.decide("house", EN, UZ, wUz, kEn) == null && CrossLang.decide("men", EN, UZ, wUz, kEnDone) == null,
                "en lug'atidagi so'z → null");
        LayoutSwap.Known cont = new LayoutSwap.Known() {
            @Override public boolean known(String k) { return false; }
            @Override public boolean hasContinuation(String k) { return "rahm".equals(k); }
        };
        expect(CrossLang.decide("rahm", EN, UZ, small("rahm0"), cont) == null, "davomi bor → null");
        expect(CrossLang.decide("PDF", EN, UZ, small("pdf0"), NONE) == null && CrossLang.decide("RAHMAT", EN, UZ, wUz, NONE) == null,
                "KATTA HARFLI → null");
        expect(CrossLang.decide("abc1", EN, UZ, small("abc0"), NONE) == null && CrossLang.decide("ab-cd", EN, UZ, small("abcd0"), NONE) == null,
                "raqam/belgi → null");
        expect(CrossLang.decide("ol", EN, UZ, small("ol0"), NONE) == null, "2 harf → null");
        expect(CrossLang.decide("tol", EN, UZ, small("tol5"), NONE) == null && "tol".equals(CrossLang.decide("tol", EN, UZ, small("tol2"), NONE)),
                "3 harfli: daraja 5 → null, daraja 2 → bor");
        expect(CrossLang.decide("рахмат", EN, UZ, wUz, NONE) == null && CrossLang.decide("Facebook", RU, UZ, small("facebook0"), NONE) == null,
                "boshqa yozuvdagi so'z → null (en rejimida kirill, ru rejimida lotin)");
        expect(CrossLang.decide("rahmat", UZ, EN, wUz, NONE) == null && CrossLang.decide("rahmat", EN, UZC, wUzc, NONE) == null,
                "ruxsat etilmagan yo'nalish → null");
        expect(CrossLang.decide("rahmat", EN, UZ, null, NONE) == null && CrossLang.decide(null, EN, UZ, wUz, NONE) == null, "null");

        // 6. Daraja tanlovi
        expect("köl".equals(CrossLang.decide("kol", EN, UZ, small("köl1", "kol6"), NONE)), "kol: köl (1) < kol (6) → köl");
        expect("kol".equals(CrossLang.decide("kol", EN, UZ, small("köl1", "kol1"), NONE)), "teng daraja → kam o'zgarishli (kol)");
        expect("Köl".equals(CrossLang.decide("Kol", EN, UZ, small("köl1"), NONE)) && "Köl".equals(CrossLang.decide("kol", EN, UZ, small("kölB"), NONE)),
                "bosh harf: yozilgani yoki ro'yxatdagi");

        // 7. decide ru → uzc
        expect("қандай".equals(CrossLang.decide("кандай", RU, UZC, wUzc, kRu)), "кандай → " + CrossLang.decide("кандай", RU, UZC, wUzc, kRu));
        expect(CrossLang.decide("как", RU, UZC, wUzc, kRu) == null && CrossLang.decide("как", RU, UZ, wUz, kRu) == null, "как (ru lug'atida) → null");
        expect("Қандай".equals(CrossLang.decide("Кандай", RU, UZC, wUzc, kRu)), "Кандай → Қандай");
        expect("раҳмат".equals(CrossLang.decide("рахмат", RU, UZC, wUzc, kRu)), "рахмат → раҳмат");
        expect("ёшлар".equals(CrossLang.decide("ёшлар", RU, UZC, small("ешлар0"), NONE)), "ё ko'rsatishda saqlanadi: "
                + CrossLang.decide("ёшлар", RU, UZC, small("ешлар0"), NONE));
        expect("qanday".equals(CrossLang.decide("кандай", RU, UZ, wUz, kRu)) && "rahmat".equals(CrossLang.decide("рахмат", RU, UZ, wUz, kRu)),
                "ru → uz: кандай → qanday, рахмат → rahmat");
        expect("yoşlar".equals(CrossLang.decide("ёшлар", RU, UZ, wUz, kRu)), "ёшлар → " + CrossLang.decide("ёшлар", RU, UZ, wUz, kRu));

        // 8. Morfologiya: o'zak ro'yxatda, shakl yo'q
        LayoutSwap.Words kit = small("kitob0");
        expect(!kit.contains("kitoblarimizda") && "kitoblarimizda".equals(CrossLang.decide("kitoblarimizda", EN, UZ, kit, NONE)),
                "kitoblarimizda (o'zak + qo'shimcha) → " + CrossLang.decide("kitoblarimizda", EN, UZ, kit, NONE));
        LayoutSwap.Words og = small("öğil0");
        expect("öğillarda".equals(CrossLang.decide("o'gillarda", EN, UZ, og, NONE)), "1 o'zgarish — morfologiya qabul qiladi");
        expect(CrossLang.decide("ogillarda", EN, UZ, og, NONE) == null, "2 o'zgarishli variant morfologiya bilan qabul qilinmaydi");
        expect("öğil".equals(CrossLang.decide("ogil", EN, UZ, og, NONE)), "ro'yxatdagi so'z — o'zgarishlar soni cheklanmaydi");
        expect(CrossLang.decide("китобларимизда", RU, UZC, small("китоб0"), NONE) == null, "morfologiya faqat o'zbek lotin uchun");

        // 9. LayoutSwap ustunligi (AlifboIME tartibi: avval LayoutSwap, keyin CrossLang)
        LayoutSwap.Words fake = small("ghbdtn0");
        expect("ghbdtn".equals(CrossLang.decide("ghbdtn", EN, UZ, fake, NONE)), "CrossLang ham javob beradi");
        expect("привет".equals(adapter("ghbdtn", EN, wRu, fake)), "ikkalasi javob bersa — LayoutSwap natijasi: " + adapter("ghbdtn", EN, wRu, fake));
        expect("yaxşimisiz".equals(adapter("yaxshimisiz", EN, wRu, wUz)), "LayoutSwap javob bermasa — CrossLang");

        // 10. Tezlik (haqiqiy swap_uz.txt, swap_uzc.txt)
        String[] en = {"yaxshimisiz", "ozbekiston", "togri", "rahmat", "xayot", "kitoblarimizda", "ogohlantirgichxonaga", "house", "qwzx", "assalomu"};
        String[] rc = {"кандай", "рахмат", "куп", "булади", "хукукий", "привет", "укитувчиларнинг", "мышь", "хохлагиз", "гугурт"};
        for (int i = 0; i < 3000; i++) {
            CrossLang.decide(en[i % en.length], EN, UZ, wUz, kEn);
            CrossLang.decide(rc[i % rc.length], RU, UZC, wUzc, kRu);
            CrossLang.decide(rc[i % rc.length], RU, UZ, wUz, kRu);
        }
        // Maksimum — 3 o'lchovning eng yaxshisi (bitta GC to'xtashi so'zga bog'liq emas)
        int n = 0;
        long sum = 0, max = Long.MAX_VALUE;
        String slow = null;
        for (int rep = 0; rep < 3; rep++) {
            long m = 0;
            String sw = null;
            for (int i = 0; i < 6000; i++) {
                long t0 = System.nanoTime();
                String w = i % 3 == 0 ? en[i % en.length] : rc[i % rc.length];
                if (i % 3 == 0) CrossLang.decide(w, EN, UZ, wUz, kEn);
                else if (i % 3 == 1) CrossLang.decide(w, RU, UZC, wUzc, kRu);
                else CrossLang.decide(w, RU, UZ, wUz, kRu);
                long dt = System.nanoTime() - t0;
                sum += dt;
                if (dt > m) { m = dt; sw = w; }
                n++;
            }
            if (m < max) { max = m; slow = sw; }
        }
        double avg = sum / 1e6 / n;
        expect(avg < 0.2, String.format("decide o'rtacha %.4f ms < 0.2", avg));
        expect(max < 2_000_000, String.format("decide maksimum %.3f ms < 2", max / 1e6));
        System.out.printf("CrossLang: decide o'rtacha %.4f ms, maks %.3f ms (%s)%n", avg, max / 1e6, slow);

        System.out.println("CrossLangTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }

    /** AlifboIME.swapSuggestion tartibi (en faol): boshqa yozuvdagi til (LayoutSwap) birinchi, keyin CrossLang. */
    static String adapter(String typed, Lang active, LayoutSwap.Words other, LayoutSwap.Words uz) {
        String r = LayoutSwap.decide(typed, active, RU, other, NONE);
        if (r != null) return r;
        return CrossLang.decide(typed, active, UZ, uz, NONE);
    }
}
