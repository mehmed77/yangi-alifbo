package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * 2.0 F1: Tekşiriş sessiyasi — ProofSession (siljish, ustma-ust tushgani bekor, undo, prev/next chegaralari, sanoqlar) va matn
 * yaxlitligi: tasodifiy 1000 matn × barcha masalalarni qo'llash simulyatsiyasi (StringBuilder) — har qo'llashdan keyin keyingi
 * found yangi matndagi [start, end) ga aynan teng (100%), keyin barcha undo — asl matn bayt-bayt. Android'siz.
 *   java ... ProofSessionTest <assets>
 */
public class ProofSessionTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static Proofreader.Issue is(String text, String found, int from, String... fixes) {
        int s = text.indexOf(found, from);
        return new Proofreader.Issue(s, s + found.length(), Proofreader.TYPO, found, fixes);
    }

    /** IME dagi qo'llash: matndagi bo'lak found ga tengligini tekshirib almashtiradi. */
    static boolean applyTo(StringBuilder sb, ProofSession ps, int i) {
        Proofreader.Issue it = ps.current();
        if (it == null || !sb.substring(it.start, it.end).equals(it.found)) return false;
        int[] r = ps.apply(i);
        sb.replace(it.start, it.end, it.fixes[i]);
        return r != null && r[0] == it.start && r[1] == it.start + it.fixes[i].length();
    }

    static boolean undoIn(StringBuilder sb, ProofSession ps) {
        Proofreader.Issue u = ps.lastApplied();
        if (u == null || !sb.substring(u.start, u.end).equals(u.found)) return false;
        int[] r = ps.undo();
        sb.replace(u.start, u.end, u.fixes[0]);
        return r != null && r[0] == u.start && r[1] == u.start + u.fixes[0].length();
    }

    public static void main(String[] a) throws Exception {
        // ---------- 1. Siljish, undo, chegaralar ----------
        String t = "aa iltmos bb kitobimdq cc togri dd";
        List<Proofreader.Issue> l = new ArrayList<>();
        l.add(is(t, "iltmos", 0, "iltimos", "iltmoslar"));
        l.add(is(t, "kitobimdq", 0, "kitobimda"));
        l.add(is(t, "togri", 0, "töğri"));
        ProofSession ps = new ProofSession(l);
        StringBuilder sb = new StringBuilder(t);
        expect(ps.size() == 3 && ps.position() == 0 && !ps.prev(), "boshlang'ich holat");
        expect(applyTo(sb, ps, 0), "1-qo'llash (uzunroq)");
        expect(sb.toString().equals("aa iltimos bb kitobimdq cc togri dd"), "matn: " + sb);
        expect(ps.currentApplied() && ps.current().found.equals("iltimos") && ps.current().fixes.length == 0, "qo'llangan joriy");
        expect(ps.apply(0) == null, "qo'llangani qayta qo'llanmaydi");
        expect(ps.next() && ps.current().start == sb.indexOf("kitobimdq"), "keyingisi +1 ga siljigan");
        expect(applyTo(sb, ps, 0) && ps.next(), "2-qo'llash");
        expect(applyTo(sb, ps, 0), "3-qo'llash (o'sha uzunlik)");
        expect(sb.toString().equals("aa iltimos bb kitobimda cc töğri dd"), "matn: " + sb);
        expect(ps.applied() == 3 && ps.skipped() == 0, "sanoq: 3 qo'llandi");
        expect(undoIn(sb, ps) && undoIn(sb, ps) && undoIn(sb, ps), "3 undo");
        expect(sb.toString().equals(t), "3 apply + 3 undo — asl matn bayt-bayt: " + sb);
        expect(ps.undo() == null && !ps.canUndo() && ps.position() == 0 && ps.applied() == 0, "undo stek bo'sh, joriy — birinchi");
        for (int i = 0; i < 3; i++) {
            Proofreader.Issue c = ps.current();
            expect(c.start == l.get(i).start && c.end == l.get(i).end, "undo dan keyin asl o'rinlar #" + i);
            ps.next();
        }
        expect(ps.current() == null && ps.position() == 3 && !ps.next(), "oxiri: current null, next false");
        expect(ps.skipped() == 3 && ps.applied() == 0, "o'tkazilganlar: 3");
        expect(ps.prev() && ps.position() == 2 && ps.prev() && ps.prev() && !ps.prev() && ps.position() == 0, "prev chegarasi");
        // o'tkazilganga qaytib qo'llash — skipped dan applied ga
        sb = new StringBuilder(t);
        expect(applyTo(sb, ps, 1) && ps.skipped() == 2 && ps.applied() == 1, "o'tkazilgan qayta qo'llandi (2-taklif)");
        expect(sb.toString().startsWith("aa iltmoslar bb"), "2-taklif: " + sb);
        // qisqaroq tuzatish: delta manfiy
        String t2 = "salomqalaysan ok kitob ni ok";
        List<Proofreader.Issue> l2 = new ArrayList<>();
        l2.add(is(t2, "salomqalaysan", 0, "salom qalaysan"));
        l2.add(is(t2, "kitob ni", 0, "kitobni"));
        ProofSession p2 = new ProofSession(l2);
        StringBuilder s2 = new StringBuilder(t2);
        expect(applyTo(s2, p2, 0) && p2.next() && applyTo(s2, p2, 0), "uzun + qisqa tuzatish");
        expect(s2.toString().equals("salom qalaysan ok kitobni ok"), "matn: " + s2);
        // ustma-ust tushgani bekor (ro'yxat tashqaridan kelsa ham) va undo bilan qaytadi
        String t3 = "kitob ni oldim";
        List<Proofreader.Issue> l3 = new ArrayList<>();
        l3.add(new Proofreader.Issue(0, 8, Proofreader.JOIN, "kitob ni", new String[]{"kitobni"}));
        l3.add(new Proofreader.Issue(6, 8, Proofreader.TYPO, "ni", new String[]{"nu"}));
        l3.add(new Proofreader.Issue(9, 14, Proofreader.TYPO, "oldim", new String[]{"oldi"}));
        ProofSession p3 = new ProofSession(l3);
        StringBuilder s3 = new StringBuilder(t3);
        expect(applyTo(s3, p3, 0) && p3.next() && p3.position() == 2, "ustma-ust tushgani o'tkazib yuboriladi");
        expect(p3.current().found.equals("oldim") && s3.substring(p3.current().start, p3.current().end).equals("oldim"), "keyingisi to'g'ri joyda");
        expect(undoIn(s3, p3) && s3.toString().equals(t3) && p3.position() == 0, "undo: asl matn");
        p3.next();
        expect(p3.position() == 1 && p3.current().found.equals("ni"), "undo dan keyin bekor qilingani qaytdi");
        expect(new ProofSession(null).size() == 0 && new ProofSession(new ArrayList<Proofreader.Issue>()).current() == null, "bo'sh sessiya");

        // ---------- 2. Matn yaxlitligi: 1000 tasodifiy matn (haqiqiy Proofreader) ----------
        final File assets = new File(a[0]);
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String n) throws IOException { return new FileInputStream(new File(assets, n)); }
        };
        LanguagePack uz = LanguagePack.load(Lang.UZ, op);
        Proofreader.Source src = new Proofreader.PackSource(uz, LanguagePack.loadLight(Lang.EN, op), null, true);
        File root = assets.getAbsoluteFile().getParentFile().getParentFile().getParentFile().getParentFile();
        List<String> sents = Files.readAllLines(new File(root, "tests/data/chat_uz.txt").toPath(), java.nio.charset.StandardCharsets.UTF_8);
        String[] extra = {"kitob ni", "Toşkent da", "togri", "çunki", "lekin", "3 sinf", "bormi.", "salomqalaysan", "iltmos", "kitobimdq"};
        Random rnd = new Random(11);
        int texts = 0, applied = 0, okFound = 0, checks = 0, restored = 0;
        for (int k = 0; k < 1000; k++) {
            StringBuilder in = new StringBuilder();
            int n = 1 + rnd.nextInt(3);
            for (int j = 0; j < n; j++) {
                in.append(ProofreaderTest.damage(sents.get(rnd.nextInt(sents.size())), rnd));
                if (rnd.nextInt(3) == 0) in.append(' ').append(extra[rnd.nextInt(extra.length)]);
                in.append(rnd.nextBoolean() ? ". " : " ");
            }
            String orig = in.toString();
            List<Proofreader.Issue> issues = Proofreader.check(orig, src, null);
            ProofSession s = new ProofSession(issues);
            StringBuilder cur = new StringBuilder(orig);
            texts++;
            while (s.current() != null) {
                Proofreader.Issue it = s.current();
                checks++;
                if (cur.substring(it.start, it.end).equals(it.found)) okFound++;
                if (!s.currentApplied() && it.fixes.length > 0) {
                    int pick = rnd.nextInt(4) == 0 ? -1 : rnd.nextInt(it.fixes.length);   // ~25% o'tkaziladi
                    if (pick >= 0 && applyTo(cur, s, pick)) applied++;
                }
                s.next();
            }
            while (s.canUndo()) undoIn(cur, s);
            if (cur.toString().equals(orig)) restored++;
        }
        System.out.printf("yaxlitlik: %d matn, %d tekshiruv, %d qo'llash, found mos %d/%d, undo → asl %d/%d%n",
                texts, checks, applied, okFound, checks, restored, texts);
        expect(checks > 500 && applied > 300, "simulyatsiyada yetarli masala: " + checks + "/" + applied);
        expect(okFound == checks, "har qo'llashdan keyin found matnda aynan (100%): " + okFound + "/" + checks);
        expect(restored == texts, "barcha undo — asl matn (100%): " + restored + "/" + texts);

        System.out.println("ProofSessionTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
