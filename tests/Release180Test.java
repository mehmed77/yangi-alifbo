package uz.yangialifbo.keyboard;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/**
 * 1.8.0 yakuniy qayta test (tester, 2026-10-27): F1/F2 tuzatishlari va yangi lug'at (T1–T5) bilan butun zanjir.
 *   1. Manba qo'riqchilari — AlifboIME/SetupActivity dagi tuzatishlar joyida (Android'ga bog'liq — testdagi nusxa eskirmasin):
 *      afterOk (≥ 32 harfli yopishgan so'z), punctMuted restarting, pickPunct o'rganishi, chooseDialog yopilishi.
 *   2. pickPunct o'rganish qoidalari — AlifboIME nusxasi (typedByUser, tainted, canLearn, blocklist, zanjir) + LearnedList.
 *   3. Haqiqiy assets: Suffixes o'zgarmas so'zlarga qo'shimcha qo'shmaydi (lekinni — yo'q), SpaceSplit, CrossLang yangi swap
 *      ro'yxati, LayoutSwap, TextRestorer, imlo tekshiruvi (yangi bosh harf qoidasi: korxona, Toşkent, hayit).
 *   java ... Release180Test <assets>
 */
public class Release180Test {
    static int total, fails;

    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static String read(File f) throws IOException { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }

    /** Bo'sh joylarni bittaga qisqartiradi (qator bo'linishi o'zgarsa ham manba tekshiruvi ishlasin). */
    static String squash(String s) { return s.replaceAll("\\s+", " "); }

    /** Metod tanasi: sarlavhadan keyingi birinchi "{" dan mos "}" gacha (izohlardagi qavslar hisobga olinmaydi — bizning metodlarda yo'q). */
    static String body(String src, String header) {
        int at = src.indexOf(header);
        if (at < 0) return "";
        int open = src.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < src.length(); i++) {
            char c = src.charAt(i);
            if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return src.substring(open, i + 1);
        }
        return "";
    }

    // ---------------- 2. AlifboIME nusxasi: o'rganish holati ----------------
    /** AlifboIME dagi canLearn/neverLearn/typedByUser/learnPhrase/endChain/learnCurrentWord/pickPunct ning Android'siz nusxasi. */
    static final class Ime {
        final PersonalWords personal = PersonalWords.inMemory();
        final PersonalPhrases phrases = PersonalPhrases.inMemory();
        final Blocklist block;
        final Lang lang;
        final PunctHints.Dict dict;
        boolean learnField = true, learnSetting = true, tainted, chainOk;
        int ownStart = -1, chainGen;
        String chain1, chain2, text = "";
        PunctHints.Hint punctShown;

        Ime(Blocklist block, Lang lang, PunctHints.Dict dict) { this.block = block; this.lang = lang; this.dict = dict; }

        int selEnd() { return text.length(); }
        boolean canLearn() { return learnField && block != null && personal != null && learnSetting; }
        boolean neverLearn(String w) { return block == null || block.isBlocked(w); }
        boolean typedByUser(int start, int wordLen) { return start >= 0 && selEnd() - wordLen >= start; }

        void learnPhrase(String key, boolean sentenceStart) {
            if (!PersonalWords.learnable(key) || personal.isHidden(key)) { chainOk = false; return; }
            if (chainOk && chainGen != phrases.generation()) chainOk = false;
            String p1 = null, p2 = null;
            if (chainOk) { p1 = chain1; p2 = chain2; }
            else if (sentenceStart) p1 = NgramModel.START;
            if (p1 != null) phrases.learn(p2, p1, key);
            chain2 = p1;
            chain1 = key;
            chainOk = true;
            chainGen = phrases.generation();
        }

        void endChain(boolean sentence) {
            if (sentence) { chain1 = NgramModel.START; chain2 = null; chainOk = true; }
            else chainOk = false;
        }

        /** Foydalanuvchi harflarni o'zi yozadi (ownStart — yozishni boshlagan joy). */
        void type(String s) {
            if (ownStart < 0) ownStart = text.length();
            for (int i = 0; i < s.length(); i++) if (!Character.isLetter(s.charAt(i)) && Suggester.norm(s.charAt(i)) != '\'') tainted = true;
            text += s;
        }

        /** Ilova/qo'yish orqali kelgan matn — foydalanuvchi yozmagan (ownStart o'zgarmaydi). */
        void paste(String s) { text += s; ownStart = -1; }

        /** Bo'sh joy: learnCurrentWord, keyin " ". */
        void space() {
            int start = ownStart;
            boolean bad = tainted;
            ownStart = -1;
            tainted = false;
            if (!canLearn()) { chainOk = false; text += " "; return; }
            String raw = Suggester.currentWord(text);
            if (!raw.isEmpty()) {
                String w = Suggester.trimApostrophes(raw);
                if (bad || !typedByUser(start, raw.length()) || w.isEmpty() || neverLearn(w)) chainOk = false;
                else {
                    boolean ss = text.length() == raw.length();
                    personal.learn(w, ss);
                    learnPhrase(PersonalWords.key(w), ss);
                }
            }
            text += " ";
        }

        /** punctSuggestion (faqat PunctHints.find qismi, kursordan keyin matn yo'q). */
        PunctHints.Hint show() { punctShown = PunctHints.find(text, lang, dict, 0); return punctShown; }

        /** AlifboIME.pickPunct nusxasi. */
        boolean pickPunct() {
            PunctHints.Hint h = punctShown;
            punctShown = null;
            if (h == null) return false;
            boolean mine = h.kind == PunctHints.COMMA && !tainted && typedByUser(ownStart, h.typed.length() - 1);
            if (!text.endsWith(h.typed)) return false;
            text = text.substring(0, text.length() - h.typed.length()) + h.insert;
            endChain(h.kind == PunctHints.QUESTION);
            if (mine) {
                String word = Suggester.trimApostrophes(h.shown.substring(2));
                if (canLearn() && !word.isEmpty() && !neverLearn(word)) {
                    personal.learn(word, false);
                    learnPhrase(PersonalWords.key(word), false);
                }
            }
            ownStart = -1;
            tainted = false;
            return true;
        }
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        File src = new File(assets, "../java/uz/yangialifbo/keyboard");
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };

        // ================= 1. Manba qo'riqchilari =================
        String ime = read(new File(src, "AlifboIME.java")), imeS = squash(ime);
        String setup = read(new File(src, "SetupActivity.java"));
        // afterOk: kursordan keyin harf/raqam bo'lsa vergul/defis maslahati yo'q (savol — bor). PunctHintsTest.ime() shu formulaning nusxasi
        expect(imeS.contains("afterOk = afterEmpty || (after != null && after.length() > 0 && !Character.isLetterOrDigit(after.charAt(0))")
                && imeS.contains("&& !Engine.isApostrophe(after.charAt(0)));"),
                "AlifboIME: afterOk formulasi (PunctHintsTest.ime nusxasi bilan bir xil)");
        expect(imeS.contains("boolean afterOk = afterEmpty;"), "AlifboIME: afterOk boshlang'ich qiymati — afterEmpty");
        expect(imeS.contains("if (h == null || (!afterOk && h.kind != PunctHints.QUESTION)) return s;"),
                "AlifboIME.punctSuggestion: afterOk sharti (savoldan tashqari)");
        expect(imeS.contains("s = punctSuggestion(lp, before, s, e != null, afterOk);"), "updateSuggestions afterOk ni uzatadi");
        // punctMuted: faqat yangi maydonda nolga tushadi (restarting — Telegram yuborgandan keyin — saqlanadi)
        int mutedZero = 0;
        for (int i = ime.indexOf("punctMuted = 0"); i >= 0; i = ime.indexOf("punctMuted = 0", i + 1)) mutedZero++;
        expect(mutedZero == 1 && imeS.contains("if (!restarting) punctMuted = 0;"),
                "punctMuted faqat !restarting da nolga tushadi (" + mutedZero + " ta 'punctMuted = 0')");
        String onStartView = body(ime, "public void onStartInputView(EditorInfo ei, boolean restarting)");
        expect(onStartView.contains("if (!restarting) punctMuted = 0;"), "punctMuted tozalash onStartInputView ichida");
        // pickPunct: o'rganish faqat vergul + typedByUser + !tainted + canLearn + blocklist; tahrirdan OLDIN hisoblanadi
        String pick = body(ime, "private boolean pickPunct()");
        String pickS = squash(pick);
        int mineAt = pickS.indexOf("boolean mine = h.kind == PunctHints.COMMA && !tainted && typedByUser(ownStart, h.typed.length() - 1);");
        int delAt = pickS.indexOf("ic.deleteSurroundingText(");
        expect(mineAt > 0 && delAt > mineAt, "pickPunct: mine tahrirdan oldin hisoblanadi (selEnd hali eski)");
        expect(pickS.contains("if (canLearn() && !word.isEmpty() && !neverLearn(word))") && pickS.contains("personal.learn(word, false);")
                && pickS.contains("learnPhrase(PersonalWords.key(word), false);"), "pickPunct: canLearn + blocklist + gap boshi emas");
        expect(pickS.indexOf("endChain(") >= 0 && pickS.indexOf("endChain(") < pickS.indexOf("if (mine)"),
                "pickPunct: vergul zanjirni uzadi, keyin bog'lovchi yangi zanjir boshlaydi");
        // onPick: tinish maslahati oddiy taklif yo'liga tushmaydi (o'rganish faqat pickPunct ichida)
        String onPick = body(ime, "public void onPick(String word)");
        expect(onPick.indexOf("pickPunct()") > 0 && onPick.indexOf("pickPunct()") < onPick.indexOf("personal.learn("),
                "onPick: pickPunct oddiy o'rganishdan oldin qaytadi");
        // SetupActivity: til tanlash dialogi saqlanadi va closeLearned (onPause/onStop) uni yopadi — WindowLeaked yo'q
        String choose = squash(setup.substring(Math.max(0, setup.indexOf("\"Klaviatura nimani biladi\")") - 900),
                Math.min(setup.length(), setup.indexOf("\"Klaviatura nimani biladi\")") + 1200)));
        expect(choose.contains(".setNegativeButton(\"Bekor qiliş\", null) .create();") && choose.contains("chooseDialog = dlg;")
                && choose.contains("dlg.show();"), "chooseView: dialog create() + chooseDialog ga saqlanadi");
        expect(choose.contains("if (chooseDialog == dlg) chooseDialog = null;"), "chooseView: onDismiss faqat o'zini tozalaydi");
        expect(choose.contains("if (seq != learnedSeq || !visible || isFinishing()) return;") && squash(setup).contains("private void chooseView() { final java.io.File dir = getNoBackupFilesDir(); final int seq = learnedSeq;"),
                "chooseView: fon natijasi yopilgan oynaga (onPause — closeLearned seq ni oshiradi) ko'rsatilmaydi");
        String close = body(setup, "private void closeLearned()");
        expect(close.contains("chooseDialog = null;") && close.contains("if (ch != null && ch.isShowing()) ch.dismiss();"),
                "closeLearned: chooseDialog yopiladi");
        expect(squash(setup).contains("protected void onPause() { closeLearned();") && squash(setup).contains("visible = false; closeLearned();"),
                "onPause/onStop → closeLearned");

        // ================= 2. pickPunct o'rganishi (nusxa) =================
        LanguagePack uz = LanguagePack.load(Lang.UZ, op);
        LanguagePack uzc = LanguagePack.load(Lang.UZ_CYRL, op);
        final Suggester ud = uz.dict, ucd = uzc.dict;
        PunctHints.Dict dUz = new PunctHints.Dict() { @Override public boolean contains(String k) { return ud.freq(k) > 0; } };
        PunctHints.Dict dUzc = new PunctHints.Dict() { @Override public boolean contains(String k) { return ucd.freq(k) > 0; } };

        // 2.1 o'zi yozgan "lekin" → o'rganiladi; "bordim lekin" iborasi YO'Q (vergul uzadi), "lekin qaytdim" — bor
        Ime s = new Ime(uz.block, Lang.UZ, dUz);
        s.type("Men"); s.space(); s.type("bordim"); s.space(); s.type("lekin");
        PunctHints.Hint h = s.show();
        expect(h != null && h.kind == PunctHints.COMMA && ", lekin".equals(h.shown), "maslahat: «, lekin» — " + h);
        expect(s.pickPunct() && "Men bordim, lekin ".equals(s.text), "matn: «" + s.text + "»");
        expect(s.personal.count("lekin") == 1, "o'zi yozgan bog'lovchi o'rganildi: " + s.personal.count("lekin"));
        expect(s.phrases.count("bordim", "lekin") == 0, "vergul — «bordim lekin» iborasi o'rganilmadi");
        s.type("qaytdim"); s.space();
        expect(s.phrases.count("lekin", "qaytdim") == 1, "zanjir bog'lovchidan davom etdi: lekin → qaytdim");
        expect(s.phrases.count("bordim lekin", "qaytdim") == 0, "trigramda ham vergul oldidagi so'z yo'q");
        // LearnedList ko'rinishi: so'z va ibora ro'yxatda (o'chirish mumkin)
        List<LearnedList.Row> rows = LearnedList.build(s.personal.items(), s.phrases.items(LearnedList.MAX_PHRASES), s.personal.hiddenList(), null, Lang.UZ);
        boolean wRow = false, pRow = false;
        for (LearnedList.Row r : rows) {
            if (r.kind == LearnedList.WORD && r.word.equals("lekin")) wRow = true;
            if (r.kind == LearnedList.PHRASE && r.word.equals("qaytdim") && "lekin".equals(r.ctx)) pRow = true;
        }
        expect(wRow && pRow, "LearnedList: «lekin» va «lekin → qaytdim» ko'rinadi");

        // 2.2 to'ldirish (lek → lekin) — onPick kabi o'rganiladi; bosh harf foydalanuvchiniki, kalit kichik
        s = new Ime(uz.block, Lang.UZ, dUz);
        s.type("Men"); s.space(); s.type("bordim"); s.space(); s.type("Lek");
        h = s.show();
        expect(h != null && ", Lekin".equals(h.shown) && s.pickPunct() && s.personal.count("lekin") == 1,
                "Lek → , Lekin: o'rganildi (" + h + ")");

        // 2.3 qo'yilgan (paste) so'z — o'rganilmaydi
        s = new Ime(uz.block, Lang.UZ, dUz);
        s.type("Men"); s.space(); s.type("bordim"); s.space(); s.paste("lekin");
        h = s.show();
        expect(h != null && s.pickPunct() && s.personal.count("lekin") == 0, "joylashtirilgan bog'lovchi o'rganilmaydi");
        // so'z o'rtasidan yoza boshlangan (le + ilova qo'ygan kin) — typedByUser false
        s = new Ime(uz.block, Lang.UZ, dUz);
        s.type("Men"); s.space(); s.type("bordim"); s.space(); s.paste("le"); s.type("kin");
        h = s.show();
        expect(h != null && s.pickPunct() && s.personal.count("lekin") == 0, "yarmi qo'yilgan bog'lovchi o'rganilmaydi");

        // 2.4 inkognito / o'rganilmaydigan maydon / sozlama o'chiq — hech narsa
        for (int mode = 0; mode < 2; mode++) {
            s = new Ime(uz.block, Lang.UZ, dUz);
            if (mode == 0) s.learnField = false; else s.learnSetting = false;
            s.type("bordim"); s.space(); s.type("lekin");
            h = s.show();
            expect(h != null && s.pickPunct() && s.personal.count("lekin") == 0 && s.personal.items().isEmpty() && s.phrases.items(10).isEmpty(),
                    (mode == 0 ? "inkognito/ism/manzil" : "o'rganish sozlamasi o'chiq") + " — hech narsa o'rganilmaydi");
        }
        // blocklist yo'q (paket yuklanmagan) — o'rganilmaydi
        s = new Ime(null, Lang.UZ, dUz);
        s.type("bordim"); s.space(); s.type("lekin"); s.show();
        expect(s.pickPunct() && s.personal.items().isEmpty(), "blocklist yo'q — o'rganilmaydi");

        // 2.5 savol va defis — o'rganilmaydi
        s = new Ime(uz.block, Lang.UZ, dUz);
        s.type("Kelasanmi.");
        h = s.show();
        int before = s.personal.items().size();
        expect(h != null && h.kind == PunctHints.QUESTION && s.pickPunct() && "Kelasanmi?".equals(s.text) && s.personal.items().size() == before,
                "savol maslahati o'rganmaydi: «" + s.text + "»");
        s = new Ime(uz.block, Lang.UZ, dUz);
        s.paste("Bugun 2026 "); s.type("yil");
        h = s.show();
        expect(h != null && h.kind == PunctHints.HYPHEN && s.pickPunct() && s.personal.items().isEmpty(), "defis maslahati o'rganmaydi");

        // 2.6 kirill: лекин → o'rganiladi
        s = new Ime(uzc.block, Lang.UZ_CYRL, dUzc);
        s.type("Мен"); s.space(); s.type("бордим"); s.space(); s.type("лекин");
        h = s.show();
        expect(h != null && s.pickPunct() && s.personal.count(PersonalWords.key("лекин")) == 1, "uzc: лекин o'rganildi (" + h + ")");

        // 2.7 h.typed/h.shown invarianti barcha vergul so'zlari uchun (pickPunct: typed = ajratgich + prefiks, shown = ", " + so'z)
        Lang[] cl = {Lang.UZ, Lang.UZ_CYRL};
        PunctHints.Dict[] cd = {dUz, dUzc};
        String[] heads = {"Men bordim ", "Мен бордим "};
        String[] heads2 = {"nafaqat siz emas ", "нафақат сиз эмас "};
        for (int li = 0; li < cl.length; li++) {
            for (String w : PunctHints.commaWords(cl[li])) {
                for (int n = Math.min(3, w.length()); n <= w.length(); n++) {
                    String pre = w.substring(0, n);
                    String txt = (w.equals("balki") || w.equals("балки") ? heads2[li] : heads[li]) + pre;
                    PunctHints.Hint hh = PunctHints.find(txt, cl[li], cd[li], 0);
                    if (hh == null || hh.kind != PunctHints.COMMA) continue;
                    String word = hh.shown.substring(2);
                    expect(hh.shown.startsWith(", ") && hh.typed.length() - 1 == pre.length() && hh.typed.substring(1).equals(pre)
                            && hh.insert.equals(hh.shown + " ") && PersonalWords.learnable(Suggester.trimApostrophes(word))
                            && cl[li].canonical(word.toLowerCase(Locale.ROOT)).equals(cl[li].canonical(w)),
                            cl[li] + " «" + txt + "» → " + hh);
                }
            }
        }

        // ================= 3. Haqiqiy lug'at bilan zanjir =================
        Predictor p = new Predictor();
        p.use(uz);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();

        // 3.1 Suffixes: o'zgarmas so'z (bog'lovchi, yuklama) kelishik/egalik/ko'plik olmaydi — lekinni, çunkiga, yokida YO'Q.
        // Ruxsat: lug'atdagi haqiqiy so'zlar (balkim, hattoki, faqatgina, ammofos)
        String[] fixed = {"lekin", "ammo", "biroq", "çunki", "balki", "yoki", "hatto", "ya'ni", "faqat"};
        for (String w : fixed) {
            String[] r = p.predict(Predictor.context("Men bordim " + w), 3, false);
            StringBuilder bad = new StringBuilder();
            for (String x : r) if (x != null && !ud.contains(Lang.UZ.canonical(x.toLowerCase(Locale.ROOT)))) bad.append(x).append(' ');
            expect(bad.length() == 0, "«bordim " + w + "» → " + Arrays.toString(r) + ": lug'atda yo'q qo'shimchali shakl (Suffixes): " + bad.toString().trim());
        }
        // ot o'zagi hali ham to'ldiriladi (tuzatish ortiqcha kesib tashlamasin)
        String[] uni = p.predict(Predictor.context("universitetlarimizd"), 3, false);
        expect(Arrays.asList(uni).contains("universitetlarimizda"), "Suffixes ishlaydi: universitetlarimizd → " + Arrays.toString(uni));

        // 3.2 SpaceSplit — yangi chat lug'ati bilan haqiqiy ma'lumotda
        String[] ss = p.predict(Predictor.context("salomqalaysan"), 3, false);
        expect(ss.length > 0 && "salom qalaysan".equals(ss[0]), "salomqalaysan → " + Arrays.toString(ss));
        ss = p.predict(Predictor.context("Salomqalaysan"), 3, false);
        expect(ss.length > 0 && "Salom qalaysan".equals(ss[0]), "Salomqalaysan → " + Arrays.toString(ss));

        // 3.3 Bosh harf qoidasi: korxona/hayit — kichik, Toşkent — bosh harfli (CaseRule); gap o'rtasida to'ldirish ham shunday
        expect("korxona".equals(ud.form("korxona")) && "hayit".equals(ud.form("hayit")) && "Toşkent".equals(ud.form(Lang.UZ.canonical("toşkent"))),
                "lug'at shakllari: " + ud.form("korxona") + " " + ud.form("hayit") + " " + ud.form(Lang.UZ.canonical("toşkent")));
        String[] kx = p.predict(Predictor.context("Bizning korx"), 3, false);
        expect(Arrays.asList(kx).contains("korxona") && !Arrays.asList(kx).contains("Korxona"), "korx → " + Arrays.toString(kx));
        String[] tk = p.predict(Predictor.context("Men Toşk"), 3, false);
        expect(tk.length > 0 && tk[0] != null && tk[0].startsWith("Toşkent"), "Toşk → " + Arrays.toString(tk));

        // 3.4 Imlo tekshiruvi: yangi shakllar tanish, atoqli ot xatosi belgilanadi
        String[] okW = {"Toşkent", "korxona", "Korxona", "hayit", "qalaysan", "inşaalloh", "Toşkentga", "körişgunça", "bilmadim"};
        for (String w : okW) {
            SpellLogic.Result r = SpellLogic.check(w, uz, null, false, false);
            expect(!r.typo && r.known, "imlo: «" + w + "» tanish");
        }
        // Bosh harfi tuzatilgan chat so'zi (Bilmadim → bilmadim): nomzod kichik harf bilan, gap boshida — bosh harf yozilganiga qarab.
        // (korxona: f=2 < SpellLogic.MIN_FREQ — "korxonq" nomzodsiz qoladi, lug'at korpusi ma'lumoti; tekshirilmaydi)
        SpellLogic.Result tr = SpellLogic.check("bilmadm", uz, null, false, false);
        expect(tr.typo && Arrays.asList(tr.suggestions).contains("bilmadim"), "imlo: bilmadm → " + Arrays.toString(tr.suggestions));
        tr = SpellLogic.check("Bilmadm", uz, null, false, true);
        expect(tr.typo && Arrays.asList(tr.suggestions).contains("Bilmadim"), "imlo: gap boshida Bilmadm → " + Arrays.toString(tr.suggestions));
        tr = SpellLogic.check("Toşkenr", uz, null, false, false);
        expect(tr.typo && Arrays.asList(tr.suggestions).contains("Toşkent"), "imlo: Toşkenr → " + Arrays.toString(tr.suggestions));

        // 3.5 CrossLang — yangi swap ro'yxati (chat so'zlari); o'zgarishsiz natija — chetga (unchanged)
        LayoutSwap.Words wUz = LayoutSwap.Words.load(new FileInputStream(new File(assets, "swap_uz.txt")));
        LayoutSwap.Words wUzc = LayoutSwap.Words.load(new FileInputStream(new File(assets, "swap_uzc.txt")));
        LanguagePack en = LanguagePack.load(Lang.EN, op), ru = LanguagePack.load(Lang.RU, op);
        LayoutSwap.Known kEn = known(en.dict), kRu = known(ru.dict);
        String[][] enCases = {{"yaxshimisiz", "yaxşimisiz"}, {"yoq", "yöq"}, {"togri", "töğri"}, {"korishguncha", "körişgunça"},
                {"inshaalloh", "inşaalloh"}, {"xop", "xöp"}, {"qalaysan", "qalaysan"}, {"bilmadim", "bilmadim"}, {"rahmat", "rahmat"},
                {"hello", null}, {"Toshkent", null}};
        for (String[] c : enCases) {
            String got = CrossLang.decide(c[0], Lang.EN, Lang.UZ, wUz, kEn, false);
            expect(c[1] == null ? got == null : c[1].equals(got), "CrossLang en «" + c[0] + "» → " + got + " (kutilgan " + c[1] + ")");
        }
        expect(CrossLang.unchanged("qalaysan", "qalaysan") && !CrossLang.unchanged("korishguncha", "körişgunça"), "unchanged: qalaysan — chetga");
        String[][] ruCases = {{"кандай", "қандай", "qanday"}, {"йук", "йўқ", "yöq"}, {"рахмат", "раҳмат", "rahmat"}, {"хоким", null, null},
                {"привет", null, null}};
        for (String[] c : ruCases) {
            String gc = CrossLang.decide(c[0], Lang.RU, Lang.UZ_CYRL, wUzc, kRu, false), gl = CrossLang.decide(c[0], Lang.RU, Lang.UZ, wUz, kRu, false);
            expect((c[1] == null ? gc == null : c[1].equals(gc)) && (c[2] == null ? gl == null : c[2].equals(gl)),
                    "CrossLang ru «" + c[0] + "» → " + gc + " / " + gl);
        }

        // 3.6 LayoutSwap — yangi swap ro'yxati bilan
        LayoutSwap.Words wRu = LayoutSwap.Words.load(new FileInputStream(new File(assets, "swap_ru.txt")));
        expect("привет".equals(LayoutSwap.decide("ghbdtn", Lang.EN, Lang.RU, wRu, kEn)), "ghbdtn → привет");
        expect("salom".equals(LayoutSwap.decide("ыфдщь", Lang.RU, Lang.UZ, wUz, kRu)), "ыфдщь → salom");

        // 3.7 TextRestorer — chat gaplari (faqat belgi qo'shiladi; sh/ch — Engine/konvertor ishi, bu yerda o'zgarmaydi)
        TextRestorer.Model m = model(uz);
        String[][] trCases = {{"Salom qalaysan togri aytasan", "Salom qalaysan töğri aytasan"}, {"yoq men bilmadim", "yöq men bilmadim"},
                {"Ozbekiston gozal", "Özbekiston gözal"}, {"korxonaga bordim", "korxonaga bordim"}};
        for (String[] c : trCases) {
            String got = TextRestorer.restore(c[0], Lang.UZ, uz.skel, m, true).text;
            expect(c[1].equals(got), "TextRestorer «" + c[0] + "» → «" + got + "»");
        }

        System.out.println("Release180Test: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }

    static LayoutSwap.Known known(final Suggester d) {
        return new LayoutSwap.Known() {
            @Override public boolean known(String k) { return d.contains(k); }
            @Override public boolean hasContinuation(String k) { return d.hasContinuation(k, 0); }
        };
    }

    /** AlifboIME.restoreModel adapteri (TextRestorerTest.model bilan bir xil; shaxsiy/qo'pol to'plamlar bo'sh). */
    static TextRestorer.Model model(final LanguagePack p) {
        final Suggester d = p.dict;
        final NgramModel g = p.ngrams;
        final Lang lang = p.lang;
        return new TextRestorer.Model() {
            String ck(String w) { return w.indexOf('\'') < 0 ? w : lang.canonical(w); }
            @Override public int freq(String key) { return d.freq(key); }
            @Override public int count(String prev, String w) { return g == null ? 0 : g.count(ck(prev), ck(w)); }
            @Override public int total(String prev) { return g == null ? 0 : g.total(ck(prev)); }
            @Override public long totalFreq() { return d.totalFreq(); }
            @Override public boolean keep(String key) { return false; }
            @Override public boolean rude(String key) { return false; }
            @Override public boolean properForm(String key) { String f = d.form(key); return f != null && Character.isUpperCase(f.charAt(0)); }
            @Override public String form(String key) { String f = d.form(key); return f == null ? key : f; }
        };
    }
}
