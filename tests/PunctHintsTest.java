package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * 1.8.0 F2: tinish va imlo maslahati — PunctHints (vergul bog'lovchidan oldin, tartib son defisi, savol belgisi): tetik va rad
 * shartlari, to'ldirish, bosh harf, NBSP, apostrof turlari, muted bitlari, yakuniy ro'yxatlar butunligi, tezlik.
 * Lug'at — haqiqiy assets (yengil paket, to'ldirish va savol qoidasi uchun).
 *   java ... PunctHintsTest <assets>
 */
public class PunctHintsTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static PunctHints.Dict uz, uzc, ru, en;

    static PunctHints.Dict dict(final File assets, Lang l) {
        LanguagePack p = LanguagePack.loadLight(l, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
        final Suggester s = p.dict;
        return new PunctHints.Dict() { @Override public boolean contains(String k) { return s.freq(k) > 0; } };
    }

    static PunctHints.Dict of(Lang l) { return l == Lang.UZ ? uz : l == Lang.UZ_CYRL ? uzc : l == Lang.RU ? ru : en; }

    static PunctHints.Hint f(String before, Lang l) { return PunctHints.find(before, l, of(l), 0); }

    /** Maslahat kutiladi: tur, ko'rinish, o'chiriladigan va qo'yiladigan matn, o'rni. */
    static void yes(String before, Lang l, int kind, String shown, String typed, String insert, boolean middle) {
        PunctHints.Hint h = f(before, l);
        String got = h == null ? "null" : h.toString();
        String want = kind + "|" + shown + "|" + typed + "|" + insert + "|" + middle;
        expect(want.equals(got), l + " «" + before + "» → " + got + " (kutilgan " + want + ")");
        if (h != null) expect(before.endsWith(h.typed), "typed matn oxirida emas: «" + before + "» / «" + h.typed + "»");
    }

    static void shown(String before, Lang l, String shown) {
        PunctHints.Hint h = f(before, l);
        expect(h != null && shown.equals(h.shown), l + " «" + before + "» → " + (h == null ? "null" : h.shown) + " (kutilgan " + shown + ")");
    }

    static void no(String before, Lang l) {
        PunctHints.Hint h = f(before, l);
        expect(h == null, l + " «" + before + "» → maslahat bo'lmasligi kerak, chiqdi: " + h);
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        uz = dict(assets, Lang.UZ);
        uzc = dict(assets, Lang.UZ_CYRL);
        ru = dict(assets, Lang.RU);
        en = dict(assets, Lang.EN);
        boolean hyphenWas = PunctHints.HYPHEN_ON, qWas = PunctHints.QUESTION_ON, qcWas = PunctHints.QUESTION_UZC_ON;

        // 1. A — aniq bog'lovchi (≥ 4 harf → o'rtada)
        yes("Men bordim lekin", Lang.UZ, PunctHints.COMMA, ", lekin", " lekin", ", lekin ", true);
        yes("Kecha keldi ammo", Lang.UZ, PunctHints.COMMA, ", ammo", " ammo", ", ammo ", true);
        yes("Yaxşi edi biroq", Lang.UZ, PunctHints.COMMA, ", biroq", " biroq", ", biroq ", true);
        yes("kelmadim çunki", Lang.UZ, PunctHints.COMMA, ", çunki", " çunki", ", çunki ", true);
        shown("kelmadim chunki", Lang.UZ, ", chunki");          // eski alifbo: kanonik bir xil, yozilgani o'zgarmaydi

        // 2. A — rad etiladi
        no("Men bordim, lekin", Lang.UZ);
        no("Men bordim,lekin", Lang.UZ);
        no("Lekin", Lang.UZ);
        no("Bordim. Lekin", Lang.UZ);
        no("Bordim? lekin", Lang.UZ);
        no("bordim\nlekin", Lang.UZ);
        no("bordim  lekin", Lang.UZ);
        no("bordim — lekin", Lang.UZ);
        no("bordim - lekin", Lang.UZ);
        no("bordim; lekin", Lang.UZ);
        no("bordim va lekin", Lang.UZ);
        no("bordim ham lekin", Lang.UZ);
        no("bordim lekin ammo", Lang.UZ);                         // oldingi so'z — bog'lovchining o'zi
        no("bordim balki", Lang.UZ);                              // PunctEval: 85.6% — ro'yxatdan chiqdi
        no("bordim yaʼni", Lang.UZ);                              // 83.9%
        no("I came but", Lang.EN);                                // en: but 83.0%, which 42.5% — ro'yxat bo'sh
        no("bordim lekin ", Lang.UZ);                             // so'z tugagan (bo'sh joydan keyin — maslahat yo'q)

        // 3. To'ldirish (o'ngda)
        yes("bordim lek", Lang.UZ, PunctHints.COMMA, ", lekin", " lek", ", lekin ", false);
        yes("bordim çun", Lang.UZ, PunctHints.COMMA, ", çunki", " çun", ", çunki ", false);
        no("bordim bir", Lang.UZ);                                // "bir" lug'atda
        no("bordim biro", Lang.UZ);                               // biroq to'ldirilmaydi (biror, birov, biroz)
        no("bordim le", Lang.UZ);                                 // < 3 harf
        no("пришёл пото", Lang.RU);                               // потому to'ldirilmaydi (потом)
        yes("пришёл есл", Lang.RU, PunctHints.COMMA, ", если", " есл", ", если ", false);

        // 4. Bosh harf, kirill, rus
        yes("bordim Lekin", Lang.UZ, PunctHints.COMMA, ", Lekin", " Lekin", ", Lekin ", true);
        shown("bordim Lek", Lang.UZ, ", Lekin");
        shown("bordim LEK", Lang.UZ, ", LEKIN");
        yes("бордим лекин", Lang.UZ_CYRL, PunctHints.COMMA, ", лекин", " лекин", ", лекин ", true);
        shown("бордим чунки", Lang.UZ_CYRL, ", чунки");
        shown("бордим леки", Lang.UZ_CYRL, ", лекин");
        no("бордим лек", Lang.UZ_CYRL);                          // "лек" lug'atda chastotali (f = 3)
        no("бордим бироқ", Lang.UZ);                              // til mos emas
        yes("Я пришёл но", Lang.RU, PunctHints.COMMA, ", но", " но", ", но ", false);
        yes("Я пришёл а", Lang.RU, PunctHints.COMMA, ", а", " а", ", а ", false);
        yes("хочу чтобы", Lang.RU, PunctHints.COMMA, ", чтобы", " чтобы", ", чтобы ", true);
        yes("Это дом который", Lang.RU, PunctHints.COMMA, ", который", " который", ", который ", true);
        shown("Приду завтра если", Lang.RU, ", если");
        no("дом в котором", Lang.RU);                             // predlogdan oldin vergul — qoida yo'q
        no("в котором", Lang.RU);
        no("приду даже если", Lang.RU);
        no("сделал только потому", Lang.RU);
        no("Я знаю что", Lang.RU);                                // что — 86.9%, ro'yxatda yo'q
        no("Но", Lang.RU);
        no("пришёл и но", Lang.RU);

        // 5–6. B — defis (o'lchovda o'chiq; mantiq yoqilgan holda tekshiriladi)
        no("2026 yil", Lang.UZ);                                  // HYPHEN_ON = false
        PunctHints.HYPHEN_ON = true;
        yes("2026 yil", Lang.UZ, PunctHints.HYPHEN, "2026-yil", " yil", "-yil ", true);
        yes("Men 2026 yilda", Lang.UZ, PunctHints.HYPHEN, "2026-yilda", " yilda", "-yilda ", true);
        yes("1 sentabr", Lang.UZ, PunctHints.HYPHEN, "1-sentabr", " sentabr", "-sentabr ", true);
        yes("u 5 sinf", Lang.UZ, PunctHints.HYPHEN, "5-sinf", " sinf", "-sinf ", true);
        shown("(1991 yilgacha", Lang.UZ, "1991-yilgacha");
        no("XXI asr", Lang.UZ);                                   // rim raqami — qoida yo'q
        yes("2026 йил", Lang.UZ_CYRL, PunctHints.HYPHEN, "2026-йил", " йил", "-йил ", true);
        shown("1 сентябрда", Lang.UZ_CYRL, "1-сентябрда");
        no("5 yil", Lang.UZ);                                     // davomiylik — yil faqat 4 xonali
        no("12 345 yil", Lang.UZ);
        no("+998 yil", Lang.UZ);
        no("20,5 yil", Lang.UZ);
        no("2026-yil", Lang.UZ);
        no("2026 yild", Lang.UZ);
        no("32 sentabr", Lang.UZ);
        no("12 sinf", Lang.UZ);
        no("0 sinf", Lang.UZ);
        no("05 sinf", Lang.UZ);
        no("2026  yil", Lang.UZ);
        no("2026 год", Lang.RU);
        no("a2026 yil", Lang.UZ);
        PunctHints.HYPHEN_ON = hyphenWas;

        // 7. C — savol belgisi
        PunctHints.QUESTION_ON = true;
        PunctHints.QUESTION_UZC_ON = true;
        yes("Ertaga kelasanmi.", Lang.UZ, PunctHints.QUESTION, "?", ".", "?", true);
        yes("Kelasanmi. ", Lang.UZ, PunctHints.QUESTION, "?", ". ", "? ", true);
        shown("Uyga bordingmi.", Lang.UZ, "?");
        shown("Siz keldingizmi.", Lang.UZ, "?");
        shown("Ertaga keladimi.", Lang.UZ, "?");
        shown("Эртага келасанми.", Lang.UZ_CYRL, "?");
        no("Uning ismi.", Lang.UZ);
        no("rasmi.", Lang.UZ);
        no("Bu kompaniya xodimi.", Lang.UZ);                      // xodim + i — "xodi" so'z emas
        no("Kelasanmi", Lang.UZ);
        no("Kelasanmi?", Lang.UZ);
        no("Kelasanmi..", Lang.UZ);
        no("Kelasanmi.  ", Lang.UZ);
        no("Ты придёшьми.", Lang.RU);
        PunctHints.QUESTION_ON = false;
        no("Ertaga kelasanmi.", Lang.UZ);
        shown("Эртага келасанми.", Lang.UZ_CYRL, "?");          // tillar alohida
        PunctHints.QUESTION_UZC_ON = false;
        no("Эртага келасанми.", Lang.UZ_CYRL);
        PunctHints.QUESTION_ON = qWas;
        PunctHints.QUESTION_UZC_ON = qcWas;
        expect(PunctHints.QUESTION_ON && PunctHints.QUESTION_UZC_ON && !PunctHints.HYPHEN_ON,
                "yakuniy bayroqlar: QUESTION_ON, QUESTION_UZC_ON yoqiq, HYPHEN_ON o'chiq (PunctEval)");

        // 8. muted bitlari har turni alohida o'chiradi
        expect(PunctHints.find("bordim lekin", Lang.UZ, uz, PunctHints.COMMA) == null, "muted COMMA");
        expect(PunctHints.find("bordim lekin", Lang.UZ, uz, PunctHints.QUESTION | PunctHints.HYPHEN) != null, "COMMA boshqa bitlar bilan");
        expect(PunctHints.find("Kelasanmi.", Lang.UZ, uz, PunctHints.QUESTION) == null, "muted QUESTION");
        expect(PunctHints.find("Kelasanmi.", Lang.UZ, uz, PunctHints.COMMA) != null, "QUESTION COMMA bilan");
        PunctHints.HYPHEN_ON = true;
        expect(PunctHints.find("2026 yil", Lang.UZ, uz, PunctHints.HYPHEN) == null, "muted HYPHEN");
        expect(PunctHints.find("2026 yil", Lang.UZ, uz, PunctHints.COMMA | PunctHints.QUESTION) != null, "HYPHEN boshqa bitlar bilan");
        PunctHints.HYPHEN_ON = hyphenWas;

        // 9. NBSP bo'sh joy sifatida; apostrof turlari bir xil (yaʼni — ro'yxatda yo'q, mexanizm vaqtincha ro'yxat bilan)
        yes("bordim lekin", Lang.UZ, PunctHints.COMMA, ", lekin", " lekin", ", lekin ", true);
        String[] keep = PunctHints.COMMA_UZ;
        PunctHints.COMMA_UZ = new String[]{"lekin", "yaʼni"};
        shown("bordim yaʼni", Lang.UZ, ", yaʼni");
        shown("bordim ya'ni", Lang.UZ, ", ya'ni");
        shown("bordim ya‘ni", Lang.UZ, ", ya‘ni");
        shown("bordim yaʻni", Lang.UZ, ", yaʻni");
        shown("bordim ya'n", Lang.UZ, ", yaʼni");
        PunctHints.COMMA_UZ = keep;

        // Ro'yxatlar butunligi: takrorsiz, NO_COMPLETE — ro'yxatdagi so'z, hyphenWords — jadval bilan bir xil
        for (Lang l : Lang.ALL) {
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (String w : PunctHints.commaWords(l)) expect(seen.add(l.canonical(w)), l + " takror: " + w);
            expect(PunctHints.hyphenWords(l).length == PunctHints.hyphenTable(l).length, l + " hyphenWords");
        }
        expect(PunctHints.commaWords(Lang.EN).length == 0, "en vergul ro'yxati bo'sh (PunctEval)");
        expect(PunctHints.hyphenWords(Lang.RU).length == 0 && PunctHints.hyphenWords(Lang.EN).length == 0, "ru/en defis yo'q");
        no(null, Lang.UZ);
        no("", Lang.UZ);
        expect(PunctHints.find("bordim lekin", null, uz, 0) == null, "til null");
        expect(PunctHints.find("bordim lek", Lang.UZ, null, 0) == null, "lug'at null — to'ldirish yo'q");

        // 10. Tezlik: find o'rtacha < 0.05 ms, maksimum < 1 ms (isitishdan keyin; eng yaxshi uch o'tish)
        String[] in = {"Men bugun ertalab işga bordim lekin", "bordim lek", "Kelasanmi.", "Bu juda yaxşi kitob ekan",
            "Men 2026 yilda", "bordim, lekin", "Я пришёл домой но", "хочу чтобы", ""};
        Lang[] ls = {Lang.UZ, Lang.UZ, Lang.UZ, Lang.UZ, Lang.UZ, Lang.UZ, Lang.RU, Lang.RU, Lang.UZ};
        for (int i = 0; i < 20000; i++) f(in[i % in.length], ls[i % ls.length]);
        double bestAvg = 1e9, bestMax = 1e9;
        for (int round = 0; round < 3; round++) {
            long sum = 0, max = 0;
            int n = 20000;
            for (int i = 0; i < n; i++) {
                long t = System.nanoTime();
                f(in[i % in.length], ls[i % ls.length]);
                long d = System.nanoTime() - t;
                sum += d;
                if (d > max) max = d;
            }
            bestAvg = Math.min(bestAvg, sum / 1e6 / n);
            bestMax = Math.min(bestMax, max / 1e6);
        }
        expect(bestAvg < 0.05, String.format("find o'rtacha %.4f ms (< 0.05)", bestAvg));
        expect(bestMax < 1.0, String.format("find maksimum %.3f ms (< 1)", bestMax));
        System.out.printf("PunctHints: find o'rtacha %.4f ms, maks %.3f ms%n", bestAvg, bestMax);

        System.out.println("PunctHintsTest: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }
}
