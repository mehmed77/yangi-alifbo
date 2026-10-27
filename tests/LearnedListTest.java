package uz.yangialifbo.keyboard;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** 1.8.0 F3: "Klaviatura nimani biladi" — LearnedList ro'yxati, PersonalWords/PersonalPhrases yangi metodlari (Android'siz). */
public class LearnedListTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    /** Fayl "o'qilmaydi" (Keystore kaliti yo'qolgan holat). */
    static final SecureFile.Codec BROKEN = new SecureFile.Codec() {
        @Override public byte[] encode(byte[] p) throws Exception { throw new Exception("kalit yo'q"); }
        @Override public byte[] decode(byte[] s) throws Exception { throw new Exception("kalit yo'q"); }
    };

    static void learnN(PersonalWords pw, String w, int n) { for (int i = 0; i < n; i++) pw.learn(w, false); }

    public static void main(String[] a) throws Exception {
        // --- 1. items(): soni ↓, teng sonda alifbo; nusxa
        PersonalWords pw = PersonalWords.inMemory();
        learnN(pw, "salom", 37);
        learnN(pw, "qalaysan", 12);
        learnN(pw, "bor", 3);
        learnN(pw, "ana", 3);
        learnN(pw, "Ziyoda", 4);
        List<PersonalWords.Item> it = pw.items();
        expect(it.size() == 5, "items soni: " + it.size());
        expect(it.get(0).key.equals("salom") && it.get(0).count == 37, "birinchi — salom 37");
        expect(it.get(1).key.equals("qalaysan"), "ikkinchi — qalaysan");
        expect(it.get(2).key.equals("ziyoda") && it.get(2).form.equals("Ziyoda"), "atoqli ot ko'rinishi: " + it.get(2).form);
        expect(it.get(3).key.equals("ana") && it.get(4).key.equals("bor"), "teng sonda alifbo: " + it.get(3).key + "," + it.get(4).key);
        it.clear();
        expect(pw.size() == 5 && pw.items().size() == 5, "nusxa: tashqi ro'yxat ichki holatga ta'sir qilmaydi");

        // --- 2. remove
        expect(pw.suggest("sa", 3, null).contains("salom"), "o'chirishdan oldin taklif qilinadi");
        expect(pw.remove("salom"), "remove(salom) → true");
        expect(pw.count("salom") == 0, "count(salom) == 0");
        expect(!pw.suggest("sa", 3, null).contains("salom"), "o'chirilgan so'z takliflarda yo'q");
        expect(!pw.remove("salom"), "yo'q so'z → false");
        expect(!pw.remove(null), "null → false");
        expect(pw.remove("Ziyoda") && pw.count("ziyoda") == 0, "katta harf bilan berilsa ham kalit bo'yicha o'chadi");
        expect(!pw.isHidden("salom"), "remove yashirmaydi");
        pw.learn("salom", false); pw.learn("salom", false);
        expect(pw.count("salom") == 2, "o'chirilgan so'z yana yozilsa qayta o'rganiladi");

        // --- 3. unhide, hiddenList
        pw.hide("zzz"); pw.hide("xyz"); pw.hide("abc");
        List<String> hl = pw.hiddenList();
        expect(hl.size() == 3 && hl.get(0).equals("abc") && hl.get(1).equals("xyz") && hl.get(2).equals("zzz"), "hiddenList alifbo: " + hl);
        hl.clear();
        expect(pw.hiddenCount() == 3, "hiddenList — nusxa");
        expect(pw.unhide("xyz") && !pw.isHidden("xyz"), "unhide → isHidden false");
        expect(!pw.unhide("xyz"), "ikkinchi marta → false");
        pw.learn("xyz", false);
        expect(pw.count("xyz") == 1, "qaytarilgan so'z yana o'rganiladi");

        // --- 2/3. loadFailed: hech narsa o'zgarmaydi
        File f = File.createTempFile("lltest", ".dat");
        PersonalWords pf = PersonalWords.inMemory();
        pf.setFile(f);
        learnN(pf, "maktab", 3);
        pf.hide("yomon");
        pf.save();
        SecureFile.flush();
        long sizeBefore = f.length();
        pf.setCodec(BROKEN);
        pf.reload();
        expect(pf.loadFailed(), "o'qib bo'lmagan fayl → loadFailed");
        expect(!pf.remove("maktab"), "loadFailed: remove → false");
        expect(!pf.unhide("yomon"), "loadFailed: unhide → false");
        pf.save();
        SecureFile.flush();
        expect(f.length() == sizeBefore, "loadFailed: fayl ustidan yozilmadi");
        expect(pf.snapshotForTest() == null, "loadFailed: saqlanadigan matn yo'q");
        pf.setCodec(SecureFile.PLAIN);
        pf.reload();
        expect(!pf.loadFailed() && pf.count("maktab") == 3 && pf.isHidden("yomon"), "fayl buzilmagan");

        // --- 7. saqlash ko'rinishi: remove/unhide dan keyin faylda yo'q
        expect(pf.remove("maktab") && pf.unhide("yomon"), "o'chirish va qaytarish");
        String snap = pf.snapshotForTest();
        expect(snap != null && !snap.contains("maktab") && !snap.contains("yomon"), "snapshot o'chirilganlarsiz: " + snap);
        pf.save();
        SecureFile.flush();
        pf.reload();
        expect(pf.count("maktab") == 0 && !pf.isHidden("yomon"), "faylga saqlanib, qayta yuklanganda ham yo'q");
        f.delete();

        // --- 4. PersonalPhrases.remove, items(max)
        PersonalPhrases ph = PersonalPhrases.inMemory();
        for (int i = 0; i < 9; i++) ph.learn(null, "katta", "rahmat");
        for (int i = 0; i < 5; i++) ph.learn("<s>", "assalomu", "alaykum");   // <s>→assalomu bigram emas: prev1 "assalomu"
        ph.learn(null, "yaxshi", "kun");
        int size0 = ph.size(), ctx0 = ph.contexts();
        expect(ph.count("katta", "rahmat") == 9, "katta → rahmat 9");
        expect(ph.remove("katta", "rahmat"), "remove → true");
        expect(ph.count("katta", "rahmat") == 0, "count == 0");
        expect(ph.size() == size0 - 1, "size 1 ga kamaydi: " + ph.size());
        expect(ph.contexts() == ctx0 - 1, "bo'sh kontekst yo'qoladi");
        expect(!ph.remove("katta", "rahmat"), "ikkinchi marta → false");
        expect(!ph.remove("yoq", "narsa"), "yo'q kontekst → false");
        List<PersonalPhrases.Item> pi = ph.items(10);
        expect(pi.size() == ph.size(), "items hammasi: " + pi.size());
        expect(pi.get(0).count == 5, "items soni ↓");
        expect(ph.items(1).size() == 1, "items(max) chegarasi");
        expect(ph.items(0).isEmpty(), "items(0) bo'sh");
        // loadFailed
        File g = File.createTempFile("lltestp", ".dat");
        PersonalPhrases pg = PersonalPhrases.inMemory();
        pg.setFile(g);
        pg.learn(null, "katta", "rahmat"); pg.learn(null, "katta", "rahmat");
        pg.save();
        SecureFile.flush();
        pg.setCodec(BROKEN);
        pg.reload();
        expect(pg.loadFailed() && !pg.remove("katta", "rahmat"), "PersonalPhrases loadFailed → false");
        pg.setCodec(SecureFile.PLAIN);
        pg.reload();
        expect(pg.count("katta", "rahmat") == 2, "ibora fayli buzilmagan");
        expect(pg.remove("katta", "rahmat"), "o'chirish");
        pg.save();
        SecureFile.flush();
        pg.reload();
        expect(pg.count("katta", "rahmat") == 0 && pg.size() == 0, "ibora faylidan ham o'chdi");
        g.delete();
        // so'z o'chirilganda iboralardan ham (mavjud forget)
        PersonalPhrases pz = PersonalPhrases.inMemory();
        pz.learn("men", "salom", "dedim"); pz.learn(null, "salom", "do'stim"); pz.learn(null, "katta", "salom");
        pz.forget("salom");
        expect(pz.size() == 0, "forget: so'z ishtirok etgan barcha iboralar: " + pz.size());

        // --- 5. build: bo'limlar tartibi, MAX_PHRASES, qidiruv
        List<PersonalWords.Item> ws = new ArrayList<>();
        ws.add(new PersonalWords.Item("qalaysan", "qalaysan", 12));
        ws.add(new PersonalWords.Item("salom", "salom", 37));
        ws.add(new PersonalWords.Item("özbekiston", "Özbekiston", 5));
        List<PersonalPhrases.Item> ps = new ArrayList<>();
        ps.add(new PersonalPhrases.Item("katta", "rahmat", 9));
        ps.add(new PersonalPhrases.Item("<s> assalomu", "alaykum", 5));
        ps.add(new PersonalPhrases.Item("biz", "özbek", 2));
        List<String> hs = new ArrayList<>();
        hs.add("xyz"); hs.add("abc");
        List<LearnedList.Row> rows = LearnedList.build(ws, ps, hs, "", Lang.UZ);
        expect(rows.size() == 8, "hammasi: " + rows.size());
        int[] kinds = {0, 0, 0, 1, 1, 1, 2, 2};
        boolean order = true;
        for (int i = 0; i < kinds.length; i++) order &= rows.get(i).kind == kinds[i];
        expect(order, "bo'limlar: so'zlar, iboralar, yashirilgan");
        expect(rows.get(0).word.equals("salom") && rows.get(1).word.equals("qalaysan"), "so'zlar soni ↓");
        expect(rows.get(3).ctx.equals("katta") && rows.get(3).word.equals("rahmat"), "ibora ctx/word");
        expect(rows.get(6).word.equals("abc") && rows.get(7).word.equals("xyz"), "yashirilganlar alifbo");
        expect(LearnedList.build(ws, ps, hs, null, Lang.UZ).size() == 8, "null filtr");
        // qidiruv: eski alifbo → yangi (o'zbek → özbek): so'z, ibora so'zi
        List<LearnedList.Row> q = LearnedList.build(ws, ps, hs, "o'zbek", Lang.UZ);
        expect(q.size() == 2 && q.get(0).kind == LearnedList.WORD && q.get(1).kind == LearnedList.PHRASE, "o'zbek → özbek: " + q.size());
        q = LearnedList.build(ws, ps, hs, "  O‘ZBEK ", Lang.UZ);
        expect(q.size() == 2, "katta harf, boshqa apostrof, bo'sh joy: " + q.size());
        q = LearnedList.build(ws, ps, hs, "katta", Lang.UZ);
        expect(q.size() == 1 && q.get(0).kind == LearnedList.PHRASE, "ibora konteksti bo'yicha");
        q = LearnedList.build(ws, ps, hs, "lom", Lang.UZ);
        expect(q.size() == 2 && q.get(0).word.equals("salom") && q.get(1).ctx.equals("<s> assalomu"), "ichida (contains): so'z va ibora konteksti");
        q = LearnedList.build(ws, ps, hs, "<s>", Lang.UZ);
        expect(q.isEmpty(), "<s> belgisi qidirilmaydi: " + q.size());
        q = LearnedList.build(ws, ps, hs, "xy", Lang.UZ);
        expect(q.size() == 1 && q.get(0).kind == LearnedList.HIDDEN, "yashirilgan qidiruvi");
        expect(LearnedList.build(ws, ps, hs, "qqqq", Lang.UZ).isEmpty(), "bo'sh natija");
        expect(LearnedList.build(null, null, null, "", Lang.UZ).isEmpty(), "null ro'yxatlar");
        // kirill
        List<PersonalWords.Item> cw = new ArrayList<>();
        cw.add(new PersonalWords.Item("ўзбекча", "ўзбекча", 3));
        cw.add(new PersonalWords.Item("салом", "салом", 2));
        q = LearnedList.build(cw, null, null, "ЎЗБЕК", Lang.UZ_CYRL);
        expect(q.size() == 1 && q.get(0).word.equals("ўзбекча"), "kirill qidiruv");
        List<PersonalWords.Item> rw = new ArrayList<>();
        rw.add(new PersonalWords.Item("ещё", "ещё", 3));
        rw.add(new PersonalWords.Item("еще", "еще", 3));
        expect(LearnedList.build(rw, null, null, "Ещё", Lang.RU).size() == 1, "ru: ё → е (kalit ё siz saqlanadi)");
        // MAX_PHRASES
        List<PersonalPhrases.Item> many = new ArrayList<>();
        for (int i = 0; i < LearnedList.MAX_PHRASES + 500; i++) many.add(new PersonalPhrases.Item("k" + i, "w" + i, 1 + i % 7));
        rows = LearnedList.build(null, many, null, "", Lang.EN);
        expect(rows.size() == LearnedList.MAX_PHRASES, "MAX_PHRASES: " + rows.size());
        expect(rows.get(0).count == 7 && rows.get(rows.size() - 1).count <= rows.get(0).count, "iboralar soni ↓");

        // --- 6. label
        expect(LearnedList.label(new LearnedList.Row(LearnedList.WORD, "salom", null, 37, "salom")).equals("salom · 37"), "label so'z");
        expect(LearnedList.label(LearnedList.build(ws, null, null, "özbek", Lang.UZ).get(0)).equals("Özbekiston · 5"), "label atoqli ot");
        List<LearnedList.Row> pr = LearnedList.build(null, ps, null, "", Lang.UZ);
        expect(LearnedList.label(pr.get(0)).equals("katta → rahmat · 9"), "label ibora: " + LearnedList.label(pr.get(0)));
        expect(LearnedList.label(pr.get(1)).equals("▸ Assalomu → alaykum · 5"), "label gap boshi: " + LearnedList.label(pr.get(1)));
        List<PersonalPhrases.Item> s1 = new ArrayList<>();
        s1.add(new PersonalPhrases.Item("<s>", "salom", 4));
        s1.add(new PersonalPhrases.Item("men bugun", "keldim", 2));
        pr = LearnedList.build(null, s1, null, "", Lang.UZ);
        expect(LearnedList.label(pr.get(0)).equals("▸ Salom · 4"), "label <s> → '▸ ': " + LearnedList.label(pr.get(0)));
        expect(LearnedList.label(pr.get(1)).equals("men bugun → keldim · 2"), "label trigram: " + LearnedList.label(pr.get(1)));
        expect(LearnedList.label(LearnedList.build(null, null, hs, "", Lang.UZ).get(0)).equals("abc"), "label yashirilgan");

        // --- 9–12. Integratsiya (tester, 1.8.0): IME bilan umumiy nusxa, qatordan o'chirish, ibora konteksti, loadFailed, oqimlar
        integration();

        // --- 8. tezlik: 3000 so'z + 20 000 ibora + 200 yashirilgan ≤ 300 ms (JDK)
        PersonalWords bw = PersonalWords.inMemory();
        java.util.Random rnd = new java.util.Random(7);
        String abc = "abdefgijklmnopqrstuvxyzöğşç";
        List<String> vocab = new ArrayList<>();
        while (bw.size() < PersonalWords.MAX_WORDS) {
            StringBuilder sb = new StringBuilder();
            int len = 3 + rnd.nextInt(8);
            for (int i = 0; i < len; i++) sb.append(abc.charAt(rnd.nextInt(abc.length())));
            String w = sb.toString();
            bw.learn(w, false);
            vocab.add(w);
        }
        for (int i = 0; i < 200; i++) bw.hide("yaşir" + (char) ('a' + i % 26) + (char) ('a' + i / 26));
        PersonalPhrases bp = PersonalPhrases.inMemory();
        while (bp.size() < PersonalPhrases.MAX_ENTRIES - 2)
            bp.learn(null, vocab.get(rnd.nextInt(vocab.size())), vocab.get(rnd.nextInt(vocab.size())));
        // isitish (JIT) — keyin o'lchov: yuklash nusxasi + filtrsiz + filtr bilan
        for (int k = 0; k < 3; k++) LearnedList.build(bw.items(), bp.items(20000), bw.hiddenList(), "", Lang.UZ);
        long t0 = System.nanoTime();
        List<PersonalWords.Item> bi = bw.items();
        List<PersonalPhrases.Item> bpi = bp.items(20000);
        List<String> bh = bw.hiddenList();
        long t1 = System.nanoTime();
        List<LearnedList.Row> all = LearnedList.build(bi, bpi, bh, "", Lang.UZ);
        long t2 = System.nanoTime();
        List<LearnedList.Row> some = LearnedList.build(bi, bpi, bh, "a", Lang.UZ);
        long t3 = System.nanoTime();
        long load = (t1 - t0) / 1000000, nof = (t2 - t1) / 1000000, fil = (t3 - t2) / 1000000;
        System.out.println("LearnedList: " + bi.size() + " söz + " + bpi.size() + " ibora + " + bh.size() + " yaşirilgan — nusxa "
                + load + " ms, filtrsiz " + nof + " ms (" + all.size() + " qator), filtr bilan " + fil + " ms (" + some.size() + ")");
        expect(bpi.size() >= 19000, "20 000 ibora: " + bpi.size());
        expect(all.size() == bi.size() + LearnedList.MAX_PHRASES + bh.size(), "filtrsiz qatorlar: " + all.size());
        expect(nof <= 300 && fil <= 300, "build ≤ 300 ms: " + nof + " / " + fil);
        expect(load + nof <= 300, "nusxa + build ≤ 300 ms: " + (load + nof));

        System.out.println("LearnedListTest: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }

    static File tempDir() throws Exception {
        File d = File.createTempFile("lldir", "");
        d.delete();
        d.mkdirs();
        return d;
    }

    static void rm(File d) {
        File[] fs = d.listFiles();
        if (fs != null) for (File f : fs) f.delete();
        d.delete();
    }

    /** SetupActivity.applyLearned simulyatsiyasi (shifrlash — PLAIN, Keystore o'rniga). */
    static boolean apply(PersonalWords pw, PersonalPhrases pp, LearnedList.Row row) {
        boolean ok;
        if (row.kind == LearnedList.WORD) {
            ok = pw.remove(row.word);
            if (ok) { pw.save(); if (!pp.loadFailed()) { pp.forget(row.word); pp.save(); } }
        } else if (row.kind == LearnedList.PHRASE) {
            ok = pp.remove(row.ctx, row.word);
            if (ok) pp.save();
        } else {
            ok = pw.unhide(row.word);
            if (ok) pw.save();
        }
        return ok;
    }

    /** Raqamsiz sinov so'zi: soz + ikki harf. */
    static String w(int i) { return "soz" + (char) ('a' + i % 26) + (char) ('a' + i / 26 % 26); }

    static void integration() throws Exception {
        // 9. IME va sozlash ekrani bitta nusxani ko'radi (PersonalWords.get — kalit: suffix): o'chirish klaviaturada darhol,
        //    IME keyin saqlasa ham o'chirilgan so'z faylga qaytmaydi
        File dir = tempDir();
        PersonalWords ime = PersonalWords.get(dir, SecureFile.PLAIN, "lltest");
        PersonalPhrases imePh = PersonalPhrases.get(dir, SecureFile.PLAIN, "lltest");
        expect(!ime.loadFailed() && ime.size() == 0, "yangi papka: fayl yo'q — loadFailed emas");
        learnN(ime, "kitobxon", 3);
        learnN(ime, "Özbekiston", 2);
        learnN(ime, "maʼno", 2);
        for (int i = 0; i < 3; i++) imePh.learn("men", "kitobxon", PersonalWords.key("maʼno"));   // IME kalit shaklida o'rgatadi
        for (int i = 0; i < 2; i++) imePh.learn(null, "katta", "kitobxon");
        ime.save(); imePh.save();
        SecureFile.flush();
        PersonalWords setup = PersonalWords.get(dir, SecureFile.PLAIN, "lltest");
        PersonalPhrases setupPh = PersonalPhrases.get(dir, SecureFile.PLAIN, "lltest");
        expect(setup == ime && setupPh == imePh, "get() — IME bilan bir xil nusxa (suffix bo'yicha)");
        expect(ime.suggest("kitob", 3, null).contains("kitobxon"), "o'chirishdan oldin IME taklif qiladi");
        // ro'yxat qatoridan o'chirish (kalit — Row.word)
        List<LearnedList.Row> rows = LearnedList.build(setup.items(), setupPh.items(PersonalPhrases.MAX_ENTRIES), setup.hiddenList(), "kitobx", Lang.UZ);
        LearnedList.Row wrow = null;
        for (LearnedList.Row r : rows) if (r.kind == LearnedList.WORD) wrow = r;
        expect(wrow != null && apply(setup, setupPh, wrow), "kitobxon qatori o'chdi");
        expect(!ime.suggest("kitob", 3, null).contains("kitobxon"), "IME nusxasida ham darhol yo'q");
        expect(imePh.next("katta").isEmpty() && imePh.next("kitobxon").isEmpty() && imePh.next("men kitobxon").isEmpty(),
                "so'z qatnashgan iboralar (kontekstda ham, keyingi so'z sifatida ham) IME'da yo'q");
        // IME boshqa so'zni o'rganib saqlaydi — o'chirilgan qaytmaydi
        learnN(ime, "dunyo", 2);
        ime.save();
        SecureFile.flush();
        ime.reload();
        expect(ime.count("kitobxon") == 0 && ime.count("dunyo") == 2 && ime.count(PersonalWords.key("Özbekiston")) == 2,
                "IME saqlagandan keyin fayldan qayta o'qilganda ham kitobxon yo'q");
        imePh.reload();
        expect(imePh.size() == 0, "iboralar fayli ham o'chirilganlarsiz: " + imePh.size());

        // 10. Har bir qator o'z kaliti bilan o'chadi (apostrof turlari, atoqli ot, kirill) — "Öçirib bölmadi" chiqmasin
        PersonalWords rw = PersonalWords.inMemory();
        String[] forms = {"maʼno", "o‘zbek", "Toşkent", "ЎЗБЕКЧА", "ещё", "it's", "Ziyoda"};
        for (String w : forms) learnN(rw, w, 2);
        rw.hide("yomon"); rw.hide("Qo'pol");
        PersonalPhrases rp = PersonalPhrases.inMemory();
        for (int i = 0; i < 2; i++) {
            rp.learn(null, "<s>", "salom");                       // gap boshi
            rp.learn("<s>", "assalomu", "alaykum");               // trigram konteksti "<s> assalomu"
            rp.learn("men", "bugun", "keldim");
            rp.learn(null, PersonalWords.key("o‘zbek"), PersonalWords.key("maʼno"));
        }
        List<LearnedList.Row> all = LearnedList.build(rw.items(), rp.items(PersonalPhrases.MAX_ENTRIES), rw.hiddenList(), "", Lang.UZ);
        int bad = 0, n = 0, expectRows = rw.size() + rw.hiddenCount() + rp.size(), wordsBefore = rw.size();
        PersonalPhrases rp2 = PersonalPhrases.inMemory();           // so'zlar o'chirilganda iboralarga tegmasin (alohida tekshiriladi)
        for (LearnedList.Row r : all) {
            n++;
            boolean ok = r.kind == LearnedList.PHRASE ? apply(rw, rp, r) : apply(rw, rp2, r);
            if (!ok) { bad++; System.out.println("  o'chmadi: " + r.kind + " «" + LearnedList.label(r) + "»"); }
        }
        expect(n == expectRows && wordsBefore >= forms.length - 1 && bad == 0, "barcha qatorlar o'chdi (" + (n - bad) + "/" + n + ")");
        expect(rw.size() == 0 && rw.hiddenCount() == 0 && rp.size() == 0 && rp.contexts() == 0, "hammasi bo'sh: "
                + rw.size() + "/" + rw.hiddenCount() + "/" + rp.size() + "/" + rp.contexts());

        // 11. Ibora o'chirilganda kontekst: trigram o'chsa bigram qoladi (alohida yozuv) va aksincha; bo'sh kontekst yo'qoladi
        PersonalPhrases cp = PersonalPhrases.inMemory();
        for (int i = 0; i < 3; i++) cp.learn("men", "bugun", "keldim");
        for (int i = 0; i < 2; i++) cp.learn("men", "bugun", "ketdim");
        expect(cp.contexts() == 2 && cp.size() == 4, "ikki kontekst (bugun, men bugun), 4 yozuv: " + cp.contexts() + "/" + cp.size());
        expect(cp.remove("men bugun", "keldim"), "trigram o'chdi");
        expect(cp.count("bugun", "keldim") == 3 && cp.next("bugun").contains("keldim"), "bigram bugun → keldim qoldi");
        expect(cp.next("men bugun").size() == 1 && cp.next("men bugun").get(0).equals("ketdim"), "men bugun → ketdim qoldi");
        expect(cp.remove("men bugun", "ketdim") && cp.contexts() == 1, "oxirgi so'z o'chdi — 'men bugun' konteksti yo'qoldi");
        expect(cp.total("men bugun") == 0 && cp.last("men bugun", "ketdim") == 0, "o'chgan kontekst: total/last 0");
        expect(!cp.remove("bugun", "kel") && !cp.remove("bugu", "keldim") && !cp.remove(null, "keldim") && !cp.remove("bugun", null),
                "noto'g'ri/qisman/null kalit — false");
        expect(cp.size() == 2, "boshqa yozuvlarga tegilmadi: " + cp.size());

        // 12. So'zlar o'qildi, iboralar fayli o'qilmadi (applyLearned → "iboralar fayli öqilmadi"): ibora fayli ustidan yozilmaydi,
        //     hatto forget + save chaqirilsa ham (IME onHide yo'li forget'ni loadFailed tekshiruvisiz chaqiradi)
        File pf = new File(dir, "ph_broken.dat");
        PersonalPhrases bp = PersonalPhrases.inMemory();
        bp.setFile(pf);
        for (int i = 0; i < 2; i++) bp.learn(null, "katta", "rahmat");
        bp.save();
        SecureFile.flush();
        long len = pf.length();
        bp.setCodec(BROKEN);
        bp.reload();
        LearnedList.Row prow = new LearnedList.Row(LearnedList.PHRASE, "rahmat", "katta", 2, "rahmat");
        expect(bp.loadFailed() && !apply(PersonalWords.inMemory(), bp, prow), "loadFailed: ibora qatori o'chmaydi");
        bp.forget("rahmat");
        bp.save();
        SecureFile.flush();
        expect(pf.length() == len, "loadFailed: forget + save ham faylga yozmaydi");
        bp.setCodec(SecureFile.PLAIN);
        bp.reload();
        expect(bp.count("katta", "rahmat") == 2, "ibora fayli butun");

        // 13. Oqimlar: IME o'rganayotgan paytda sozlash ekrani items()/remove() — istisno yo'q, hisob izchil
        final PersonalWords cw = PersonalWords.inMemory();
        final PersonalPhrases cph = PersonalPhrases.inMemory();
        final Throwable[] err = new Throwable[1];
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    for (int i = 0; i < 20000; i++) {
                        cw.learn(w(i % 500), false);                // raqamli so'z o'rganilmaydi — faqat harflar
                        cph.learn("men", w(i % 300), w(i % 7));
                    }
                } catch (Throwable e) { err[0] = e; }
            }
        });
        t.start();
        int removed = 0;
        try {
            while (cw.size() == 0 && t.isAlive()) Thread.yield();
            for (int i = 0; i < 400; i++) {
                List<PersonalWords.Item> its = cw.items();
                List<PersonalPhrases.Item> pis = cph.items(PersonalPhrases.MAX_ENTRIES);
                LearnedList.build(its, pis, cw.hiddenList(), "sozb", Lang.UZ);
                if (!its.isEmpty() && cw.remove(its.get(its.size() - 1).key)) removed++;
                if (!pis.isEmpty()) cph.remove(pis.get(0).ctx, pis.get(0).word);
            }
        } catch (Throwable e) { err[0] = e; }
        t.join();
        expect(err[0] == null, "parallel o'rganish va ro'yxat — istisno yo'q: " + err[0]);
        int sum = 0;
        for (PersonalPhrases.Item it : cph.items(PersonalPhrases.MAX_ENTRIES)) sum++;
        expect(sum == cph.size(), "iboralar soni izchil (entries == items): " + sum + " / " + cph.size());
        expect(removed > 0 && cw.size() <= 500, "o'chirish ishladi: " + removed + ", qoldi " + cw.size());
        rm(dir);
    }
}
