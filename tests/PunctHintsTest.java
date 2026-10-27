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
        no("bordim balki", Lang.UZ);                              // balki — shartsiz 85.6%: faqat nafaqat/emas bilan
        no("U balki", Lang.UZ);
        yes("Nafaqat men uçun balki", Lang.UZ, PunctHints.COMMA, ", balki", " balki", ", balki ", true);
        shown("Bu kitob emas balki", Lang.UZ, ", balki");
        shown("Nafaqat siz balki", Lang.UZ, ", balki");          // olmosh balki ni to'smaydi
        shown("нафақат ёшлар балки", Lang.UZ_CYRL, ", балки");
        no("Bu emas. U balki", Lang.UZ);                          // emas — boshqa gapda
        no("emas bir ikki uç balki", Lang.UZ);                    // emas — 3 so'zdan uzoqda
        // linguist P1: olmoshdan keyingi lekin/ammo — yuklama ("Sen lekin zörsan")
        no("Sen lekin", Lang.UZ);
        no("Bu lekin", Lang.UZ);
        no("Siz lekin", Lang.UZ);
        no("Bu ammo", Lang.UZ);
        no("Ular lekin", Lang.UZ);
        no("Сен лекин", Lang.UZ_CYRL);
        no("Бу аммо", Lang.UZ_CYRL);
        yes("Uy kiçik lekin", Lang.UZ, PunctHints.COMMA, ", lekin", " lekin", ", lekin ", true);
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

        // 5–6. B — defis (linguist P3: yoqiq, faqat sanoq son bo'la olmaydigan so'zlar)
        yes("2026 yil", Lang.UZ, PunctHints.HYPHEN, "2026-yil", " yil", "-yil ", true);
        PunctHints.HYPHEN_ON = false;
        no("2026 yil", Lang.UZ);                                  // HYPHEN_ON = false — o'chiq
        PunctHints.HYPHEN_ON = true;
        yes("Men 2026 yilda", Lang.UZ, PunctHints.HYPHEN, "2026-yilda", " yilda", "-yilda ", true);
        yes("1 sentabr", Lang.UZ, PunctHints.HYPHEN, "1-sentabr", " sentabr", "-sentabr ", true);
        yes("u 5 sinf", Lang.UZ, PunctHints.HYPHEN, "5-sinf", " sinf", "-sinf ", false);   // sinf/kurs/asr/modda/band — o'ngda
        yes("15 dekabr", Lang.UZ, PunctHints.HYPHEN, "15-dekabr", " dekabr", "-dekabr ", true);
        shown("2 kurs", Lang.UZ, "2-kurs");
        shown("XX asrda 21 asr", Lang.UZ, "21-asr");
        shown("12 modda", Lang.UZ, "12-modda");
        shown("3 band", Lang.UZ, "3-band");
        shown("1 январь", Lang.UZ_CYRL, "1-январь");
        // Sanoq son bilan ham keladigan so'zlar — olib tashlangan (defis XATO bo'lardi)
        no("40 daraja", Lang.UZ);
        no("100 örin", Lang.UZ);
        no("3 guruhga", Lang.UZ);
        no("5 bob", Lang.UZ);
        no("16 qavat", Lang.UZ);
        no("45 maktab", Lang.UZ);
        no("2 bosqiç", Lang.UZ);
        no("40 даража", Lang.UZ_CYRL);
        no("3 гуруҳ", Lang.UZ_CYRL);
        no("2200 yil", Lang.UZ);                                  // yil: 1000–2100
        no("7 kurs", Lang.UZ);
        no("22 asr", Lang.UZ);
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
        // linguist P2: (a) yopiq ro'yxat, (b) -ganmi, (c) -misiz/-misan
        shown("Uyda non bormi.", Lang.UZ, "?");
        shown("Bu sening kitobing emasmi.", Lang.UZ, "?");
        shown("Yana kerakmi.", Lang.UZ, "?");
        shown("Kirsam mumkinmi.", Lang.UZ, "?");
        shown("Maylimi.", Lang.UZ, "?");
        shown("Töğrimi.", Lang.UZ, "?");
        shown("Rostmi. ", Lang.UZ, "?");
        shown("Şundaymi.", Lang.UZ, "?");
        shown("Hammasi yaxşimi.", Lang.UZ, "?");
        shown("Uyda нон борми.", Lang.UZ_CYRL, "?");
        shown("Сизга мумкинми.", Lang.UZ_CYRL, "?");
        shown("Вақтинг йўқми.", Lang.UZ_CYRL, "?");
        shown("Vaqting yöqmi.", Lang.UZ, "?");
        no("Keladimi yoki yöqmi.", Lang.UZ);                     // bog'langan savol
        no("U keladimi yöqmi.", Lang.UZ);                        // oldingi so'z -mi bilan
        no("Bu rost ekanmi.", Lang.UZ);                          // ekanmi (83%) — kiritilmagan
        no("Bu şartmi.", Lang.UZ);
        shown("U kelganmi.", Lang.UZ, "?");
        shown("Siz körganmisiz.", Lang.UZ, "?");
        shown("Yaxşimisiz.", Lang.UZ, "?");
        shown("Tayyormisan.", Lang.UZ, "?");
        shown("Яхшимисиз.", Lang.UZ_CYRL, "?");
        no("Qwertymisiz.", Lang.UZ);                             // o'zak lug'atda yo'q
        PunctHints.QUESTION_ON = false;
        no("Ertaga kelasanmi.", Lang.UZ);
        shown("Эртага келасанми.", Lang.UZ_CYRL, "?");          // tillar alohida
        PunctHints.QUESTION_UZC_ON = false;
        no("Эртага келасанми.", Lang.UZ_CYRL);
        PunctHints.QUESTION_ON = qWas;
        PunctHints.QUESTION_UZC_ON = qcWas;
        expect(PunctHints.QUESTION_ON && PunctHints.QUESTION_UZC_ON && PunctHints.HYPHEN_ON,
                "yakuniy bayroqlar: QUESTION_ON, QUESTION_UZC_ON, HYPHEN_ON yoqiq (PunctEval, linguist P3)");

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

        // 11–12. Integratsiya (tester, 1.8.0): F2 + 1.7.0 F3 (WordAtCursor), takliflar qatoridagi o'rni (SpaceSplit/Suffixes bilan)
        integration(assets);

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

    /**
     * AlifboIME.updateSuggestions/punctSuggestion shartlari: kursordan keyin matn bo'lsa rec (WordAtCursor) — maslahat yo'q;
     * kursordan keyin harf/raqam bo'lsa ham (≥ 32 harfli yopishgan so'z — WordAtCursor null beradi; afterOk).
     */
    static PunctHints.Hint ime(String before, String after, Lang l) {
        WordAtCursor rec = after == null || after.isEmpty() ? null : WordAtCursor.find(before, after);
        boolean afterOk = after != null && (after.isEmpty() || (!Character.isLetterOrDigit(after.charAt(0))
                && !Engine.isApostrophe(after.charAt(0))));
        if (rec != null) return null;
        PunctHints.Hint h = PunctHints.find(before, l, of(l), 0);
        // savol faqat kursordan oldingi "." ni almashtiradi — keyingi matnga yopishmaydi; vergul/defis so'z va bo'sh joy qo'yadi
        return h != null && !afterOk && h.kind != PunctHints.QUESTION ? null : h;
    }

    /** AlifboIME.pickPunct simulyatsiyasi: natija matni, kursor joyida "|". */
    static String pick(String before, String after, PunctHints.Hint h) {
        if (h == null || !before.endsWith(h.typed)) return null;
        return before.substring(0, before.length() - h.typed.length()) + h.insert + "|" + after;
    }

    /** AlifboIME.punctSuggestion dagi joylash nusxasi (o'rtada — oddiy taklif tashlanadi; o'ngda; emoji 3-o'rinda qoladi). */
    static String[] slots(String[] s, PunctHints.Hint h, boolean emoji) {
        String[] out = new String[3];
        if (h.middle) {
            String plain = h.shown.startsWith(", ") ? h.shown.substring(2) : h.shown;
            out[0] = h.shown;
            int k = 1;
            for (int j = 0; j < s.length && k < (emoji ? 2 : 3); j++) {
                if (s[j] == null || (emoji && j == 2) || s[j].trim().equalsIgnoreCase(plain)) continue;
                out[k++] = s[j];
            }
            if (emoji && s.length > 2) out[2] = s[2];
        } else {
            for (int j = 0; j < s.length && j < 3; j++) out[j] = s[j];
            out[emoji ? 1 : 2] = h.shown;
        }
        return out;
    }

    static void integration(final File assets) throws IOException {
        // 11. F2 + WordAtCursor: kursordan keyin matn — maslahat yo'q (qo'yiladigan ", lekin " keyingi matnga yopishmasin)
        expect(ime("bordim lekin", "", Lang.UZ) != null, "matn oxiri — maslahat bor");
        String[] afters = {" dunyo", ", dunyo", "\ndunyo", " dunyo", ".", "»", "in dunyo", "dir"};
        for (String af : afters)
            expect(ime("bordim lekin", af, Lang.UZ) == null, "«bordim lekin|" + af.replace("\n", "\\n") + "» — maslahat yo'q (rec)");
        expect(ime("bordim lek", "in", Lang.UZ) == null, "lek|in — kursor so'z ichida: to'ldirish maslahati yo'q");
        // tester: kursordan keyin ≥ 32 harfli yopishgan so'z — WordAtCursor null, lekin maslahat so'z o'rtasiga tushmasin
        String glued = "abcdefghijklmnopqrstuvwxyzabcdefghij";
        expect(WordAtCursor.find("bordim lekin", glued) == null && ime("bordim lekin", glued, Lang.UZ) == null,
                "«bordim lekin|" + glued + "» — rec null, maslahat ham yo'q (afterOk)");
        // 1.8.0 yakuniy: apostrof ham so'z davomi — «lekin|'xxxx…» (≥ 32) va «lekin|ʼ…» da ham maslahat yo'q
        for (String ap : new String[]{"'", "ʼ", "ʻ", "’", "‘", "`"})
            expect(ime("bordim lekin", ap + glued, Lang.UZ) == null, "«bordim lekin|" + ap + "xxxx…» — maslahat yo'q (apostrof — harf)");
        expect(ime("Men 2026 yil", glued, Lang.UZ) == null, "2026 yil|<harf> — defis maslahati yo'q");
        expect(ime("Kelasanmi.", glued, Lang.UZ) != null, "Kelasanmi.|<harf> — savol bor (faqat «.» almashadi)");
        // savol: kursor nuqtadan keyin, keyin matn bor — rec yo'q (chap so'z bo'sh), lekin almashtirish matnni yopishtirmaydi
        PunctHints.Hint h = ime("Kelasanmi.", " Men", Lang.UZ);
        expect("Kelasanmi?| Men".equals(pick("Kelasanmi.", " Men", h)), "Kelasanmi.| Men → " + pick("Kelasanmi.", " Men", h));
        h = ime("Kelasanmi. ", "Men", Lang.UZ);
        expect("Kelasanmi? |Men".equals(pick("Kelasanmi. ", "Men", h)), "Kelasanmi. |Men → " + pick("Kelasanmi. ", "Men", h));
        h = ime("Kelasanmi.", "Men", Lang.UZ);
        expect("Kelasanmi?|Men".equals(pick("Kelasanmi.", "Men", h)), "Kelasanmi.|Men (bo'sh joysiz) → " + pick("Kelasanmi.", "Men", h));
        // pickPunct tekshiruvi: matn o'zgargan bo'lsa (typed oxirida emas) — almashtirilmaydi
        h = f("bordim lekin", Lang.UZ);
        expect(h != null && pick("bordim lekinx", "", h) == null, "matn o'zgardi — pickPunct false");

        // 12. Takliflar qatori: haqiqiy paketlar + Predictor (SpaceSplit, Suffixes, tuzatish) — joylash invariantlari
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
        java.util.Map<Lang, Predictor> ps = new java.util.HashMap<>();
        Lang[] pl = {Lang.UZ, Lang.UZ_CYRL, Lang.RU};
        for (Lang l : pl) {
            Predictor p = new Predictor();
            p.use(LanguagePack.load(l, op));
            p.words = PersonalWords.inMemory();
            p.phrases = PersonalPhrases.inMemory();
            ps.put(l, p);
        }
        Object[][] cases = {
            {"Men bugun bordim lekin", Lang.UZ}, {"U keldi ammo", Lang.UZ}, {"Biz kutdik çunki", Lang.UZ}, {"Men bordim biroq", Lang.UZ},
            {"Men bordim lek", Lang.UZ}, {"Men bordim çun", Lang.UZ}, {"Kitob öqidim Lekin", Lang.UZ}, {"olibkeldim lekin", Lang.UZ},
            {"Kelasanmi.", Lang.UZ}, {"Bugun kelasizmi. ", Lang.UZ}, {"Мен бордим лекин", Lang.UZ_CYRL}, {"Келасанми.", Lang.UZ_CYRL},
            {"Я пришёл домой но", Lang.RU}, {"Я знаю который", Lang.RU}, {"хочу чтобы", Lang.RU},
        };
        String emo = new String(Character.toChars(0x1F600));
        int shownN = 0;
        for (Object[] c : cases) {
            String before = (String) c[0];
            Lang l = (Lang) c[1];
            PunctHints.Hint hh = f(before, l);
            if (hh == null) { System.out.println("  maslahat yo'q: " + l + " «" + before + "»"); continue; }
            shownN++;
            String[] s = ps.get(l).predict(Predictor.context(before), 3, false);
            for (int em = 0; em < 2; em++) {
                boolean emoji = em == 1;
                String[] in = s;
                if (emoji) { in = java.util.Arrays.copyOf(s, 3); in[2] = emo; }
                String[] out = slots(in, hh, emoji);
                String tag = l + " «" + before + "»" + (emoji ? " +emoji" : "") + " " + java.util.Arrays.toString(in) + " → "
                        + java.util.Arrays.toString(out);
                int at = hh.middle ? 0 : emoji ? 1 : 2;
                expect(out.length == 3 && hh.shown.equals(out[at]), "maslahat o'z joyida (" + at + "): " + tag);
                if (emoji) expect(emo.equals(out[2]), "emoji 3-o'rinda qoldi: " + tag);
                // takror yo'q; o'rtada bo'lsa — xuddi shu so'zning oddiy shakli yonida turmaydi
                java.util.Set<String> seen = new java.util.HashSet<>();
                boolean dup = false;
                String plain = hh.shown.startsWith(", ") ? hh.shown.substring(2) : hh.shown;
                for (int j = 0; j < 3; j++) {
                    String o = out[j];
                    if (o == null) continue;
                    if (!seen.add(o.trim().toLowerCase(java.util.Locale.ROOT))) dup = true;
                    if (hh.middle && j > 0 && o.trim().equalsIgnoreCase(plain)) dup = true;
                }
                expect(!dup, "takror yo'q: " + tag);
                // asl takliflardan faqat kutilganlari tushib qoladi: oddiy shakl (o'rtada), maslahatga berilgan o'rin, siqib chiqarilgan oxirgisi
                int lost = 0;
                for (int j = 0; j < in.length; j++) {
                    String x = in[j];
                    if (x == null || java.util.Arrays.asList(out).contains(x)) continue;
                    if (hh.middle && x.trim().equalsIgnoreCase(plain)) continue;
                    if (!hh.middle && j == at) continue;
                    if (hh.middle && j >= (emoji ? 1 : 2)) continue;
                    lost++;
                }
                expect(lost == 0, "o'rtadagi/chapdagi taklif yo'qolmadi: " + tag);
            }
        }
        expect(shownN >= 12, "integratsiya holatlarida maslahat chiqdi: " + shownN + "/" + cases.length);
    }
}
