package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * 2.0 F1 yakuniy (tester): Tekşiriş chekka holatlari — Proofreader keshi (bir xil token turli gap boshi/defis holatida), apostrof
 * turlari (' ʻ ʼ ‘ ’), NBSP, yangi qator, PUNCT chegaralari (12 345 yil, bormi..., 0 bilan boshlangan son), JOIN olmoshlar
 * (u ga, bu da, men ga), uzc/ru/en, juda uzun so'z (tezlik), bekor qilish qisman natija bermaydi, KIND_ON hammasi o'chiq,
 * window() chegaralari (tasodifiy), ProofSession — prev/next/apply/undo tasodifiy ketma-ketliklari (matn yaxlitligi). Android'siz.
 *   java ... Release200ProofTest <assets>
 */
public class Release200ProofTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static List<Proofreader.Issue> chk(String t, Proofreader.Source s) { return Proofreader.check(t, s, null); }

    /** Gap boshiga bog'liq Source: "aaaaa" — faqat gap boshida (yoki faqat defis yonida) xato; chaqiruvlar sanaladi. */
    static final class CtxSource implements Proofreader.Source {
        int calls;
        boolean onlyStart = true;
        @Override public Lang lang() { return Lang.UZ; }
        @Override public SpellLogic.Result spell(String token, boolean ss, boolean hy) {
            calls++;
            if (!token.equalsIgnoreCase("aaaaa")) return SpellLogic.OK;
            boolean bad = onlyStart ? ss : hy;
            return bad ? new SpellLogic.Result(true, false, new String[]{"bbbbb"}) : SpellLogic.OK;
        }
        @Override public List<String> morph(String key, int n) { return new ArrayList<String>(); }
        @Override public List<String> split(String key, int n) { return new ArrayList<String>(); }
        @Override public TextRestorer.Result restore(String text) { return null; }
        @Override public PunctHints.Hint punct(CharSequence before) { return null; }
        @Override public boolean known(String key) { return true; }
        @Override public boolean wellFormed(String key) { return false; }
        @Override public boolean rude(String key) { return false; }
    }

    static String starts(List<Proofreader.Issue> l) {
        StringBuilder sb = new StringBuilder();
        for (Proofreader.Issue i : l) sb.append(i.start).append(' ');
        return sb.toString().trim();
    }

    public static void main(String[] a) throws Exception {
        boolean[] saved = Proofreader.KIND_ON.clone();

        // ---------- 1. Kesh kaliti: bir xil token, turli kontekst ----------
        CtxSource cs = new CtxSource();
        List<Proofreader.Issue> r = chk("aaaaa ok. men aaaaa dedim. aaaaa", cs);
        expect(starts(r).equals("0 27"), "kesh: gap boshidagi 2 ta belgilanadi, o'rtadagi yo'q: " + r);
        r = chk("men aaaaa dedim. aaaaa ok aaaaa", cs);
        expect(starts(r).equals("17"), "kesh: tartib teskari — faqat gap boshi: " + r);
        cs.calls = 0;
        chk("aaaaa. aaaaa. aaaaa. men aaaaa aaaaa", cs);
        expect(cs.calls == 2 + 1, "kesh: 5 ta aaaaa uchun 2 ta spell (ss=1/0) + 'men' = 3, chiqdi " + cs.calls);
        cs.onlyStart = false;
        r = chk("men aaaaa-ku dedim aaaaa", cs);
        expect(starts(r).equals("4"), "kesh: defis yonidagi va oddiy — alohida kalit: " + r);
        r = chk("men aaaaa dedim aaaaa-ku", cs);
        expect(starts(r).equals("16"), "kesh: defisli keyin kelsa ham: " + r);

        // ---------- 2. KIND_ON hammasi o'chiq / bekor qilish ----------
        ProofreaderTest.MapSource ms = new ProofreaderTest.MapSource(Lang.UZ);
        ms.typo.put("iltmos", new String[]{"iltimos"});
        Arrays.fill(Proofreader.KIND_ON, false);
        expect(chk("iltmos Тoшкент iltmos", ms).isEmpty(), "KIND_ON hammasi false — bo'sh");
        System.arraycopy(saved, 0, Proofreader.KIND_ON, 0, saved.length);
        Proofreader.KIND_ON[Proofreader.MIXED] = false;
        expect(chk("Тoшкент", ms).isEmpty(), "KIND_ON[MIXED]=false — aralash so'z boshqa tur sifatida ham chiqmaydi");
        System.arraycopy(saved, 0, Proofreader.KIND_ON, 0, saved.length);
        // bekor qilish N-chaqiruvdan keyin — qisman ro'yxat emas, bo'sh
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 400; i++) many.append("iltmos ");
        for (int after = 1; after <= 12; after++) {
            final int lim = after;
            final int[] n = {0};
            r = Proofreader.check(many.toString(), ms, new Proofreader.Cancel() {
                @Override public boolean cancelled() { return ++n[0] > lim; }
            });
            expect(r.isEmpty(), "bekor qilish " + lim + "-tekshiruvdan keyin — bo'sh (qisman emas): " + r.size());
        }

        // ---------- 3. window() chegaralari (tasodifiy) ----------
        Random rnd = new Random(5);
        int M = Proofreader.MAX_CHARS;
        StringBuilder exact = new StringBuilder();
        while (exact.length() < M) exact.append('a');
        expect(Arrays.equals(Proofreader.window(exact.toString(), 5), new int[]{0, M}), "window: aynan MAX_CHARS — butunligicha");
        exact.append('b');
        int[] w0 = Proofreader.window(exact.toString(), M);
        expect(w0[1] - w0[0] == M && w0[0] >= 0 && w0[1] <= M + 1, "window: bo'sh joysiz matn — MAX_CHARS bo'lak " + Arrays.toString(w0));
        int[] wn = Proofreader.window(exact.toString(), -50), wx = Proofreader.window(exact.toString(), 1 << 30);
        expect(wn[0] == 0 && wx[1] == M + 1, "window: kursor chegaradan tashqari — siqiladi");
        for (int k = 0; k < 300; k++) {
            StringBuilder sb = new StringBuilder();
            int len = M + 1 + rnd.nextInt(3 * M);
            while (sb.length() < len) {
                int wl = rnd.nextInt(10) == 0 ? 1 + rnd.nextInt(400) : 1 + rnd.nextInt(12);
                for (int i = 0; i < wl; i++) sb.append((char) ('a' + rnd.nextInt(26)));
                sb.append(rnd.nextInt(8) == 0 ? '\n' : rnd.nextInt(12) == 0 ? ' ' : ' ');
            }
            String s = sb.toString();
            int cur = rnd.nextInt(s.length() + 1);
            int[] w = Proofreader.window(s, cur);
            boolean ok = w[0] >= 0 && w[0] < w[1] && w[1] <= s.length() && w[1] - w[0] <= M;
            boolean edges = (w[0] == 0 || Character.isWhitespace(s.charAt(w[0] - 1))) && (w[1] == s.length() || Character.isWhitespace(s.charAt(w[1])));
            expect(ok, "window #" + k + ": oraliq " + Arrays.toString(w) + " n=" + s.length());
            expect(edges, "window #" + k + ": so'z kesilmaydi " + Arrays.toString(w));
            expect(w[0] <= cur + 400 && w[1] >= cur - 400, "window #" + k + ": kursor atrofida " + Arrays.toString(w) + " cur=" + cur);
        }

        // ---------- 4. Haqiqiy paketlar ----------
        final File assets = new File(a[0]);
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String n) throws IOException { return new FileInputStream(new File(assets, n)); }
        };
        LanguagePack uz = LanguagePack.load(Lang.UZ, op);
        LanguagePack en = LanguagePack.loadLight(Lang.EN, op);
        Proofreader.Source src = new Proofreader.PackSource(uz, en, null, true);

        // 4.1 apostrof turlari — to'g'ri yozilgan so'z belgilanmaydi (RESTORE ham, TYPO ham)
        String[] aps = {"'", "ʻ", "ʼ", "‘", "’", "`"};
        for (String ap : aps) {
            String t = "U o" + ap + "g" + ap + "il bolani ko" + ap + "rdi va to" + ap + "g" + ap + "ri gapirdi.";
            r = chk(t, src);
            expect(r.isEmpty(), "apostrof «" + ap + "» (U+" + Integer.toHexString(ap.charAt(0)) + "): belgilanmasin → " + r);
            ProofreaderTest.invariants(t, r, "apostrof " + ap);
        }
        // yangi alifbo + tutuq ʼ
        r = chk("Maʼlumot töğri va şaʼir keldi.", src);
        expect(r.isEmpty(), "tutuq ʼ li so'zlar belgilanmasin: " + r);

        // 4.2 NBSP va yangi qator
        r = chk("Men keldim lekin u ketdi.", src);
        expect(ProofreaderTest.has(r, " lekin", ", lekin", Proofreader.PUNCT), "NBSP: vergul — \\u00A0lekin → , lekin: " + r);
        r = chk("Biz 3 sinf bilan keldik.", src);
        expect(ProofreaderTest.has(r, "3 sinf", "3-sinf", Proofreader.PUNCT), "NBSP: 3\\u00A0sinf → 3-sinf: " + r);
        r = chk("Uçraşuv bormi.\nHa, bor.", src);
        expect(ProofreaderTest.has(r, "bormi.", "bormi?", Proofreader.PUNCT), "yangi qatordan oldin: bormi. → bormi?: " + r);
        r = chk("kitob\nni oldim", src);
        expect(!ProofreaderTest.hasKind(r, Proofreader.JOIN), "JOIN: yangi qator orqali yo'q: " + r);
        r = chk("kitob ni oldim", src);
        ProofreaderTest.invariants("kitob ni oldim", r, "NBSP JOIN");
        System.out.println("  ma'lumot: NBSP bilan JOIN (kitob\\u00A0ni) — " + (ProofreaderTest.hasKind(r, Proofreader.JOIN) ? "bor" : "yo'q (faqat ' ')"));
        r = chk("salom\n\niltmos\r\nkitob ni oldim", src);
        ProofreaderTest.invariants("salom\n\niltmos\r\nkitob ni oldim", r, "CRLF");
        expect(ProofreaderTest.has(r, "iltmos", "iltimos", Proofreader.TYPO) && ProofreaderTest.has(r, "kitob ni", "kitobni", Proofreader.JOIN),
                "CRLF/bo'sh qator: TYPO va JOIN topiladi: " + r);

        // 4.3 PUNCT chegaralari
        String[] noHyphen = {"12 345 yil", "Jami 12 345 yil", "Bu 02026 yil", "Bu 20261 yil", "Bu 999 yil", "Bu 2026 yilnoma", "Bu 2026-yil"};
        for (String t : noHyphen) {
            r = chk(t, src);
            expect(!ProofreaderTest.hasKind(r, Proofreader.PUNCT), "PUNCT defis yo'q: «" + t + "» → " + r);
        }
        r = chk("Bu 2026 yil.", src);
        expect(ProofreaderTest.has(r, "2026 yil", "2026-yil", Proofreader.PUNCT), "2026 yil. → 2026-yil: " + r);
        r = chk("(2026 yilda) keldi", src);
        expect(ProofreaderTest.has(r, "2026 yilda", "2026-yilda", Proofreader.PUNCT), "(2026 yilda → 2026-yilda: " + r);
        String[] noQuestion = {"Uçraşuv bormi...", "Uçraşuv bormi..", "Uçraşuv bormi?", "Uçraşuv bormi", "Uçraşuv bormi.Ha", "Uçraşuv bormi…"};
        for (String t : noQuestion) {
            r = chk(t, src);
            expect(!ProofreaderTest.hasKind(r, Proofreader.PUNCT), "PUNCT savol yo'q: «" + t + "» → " + r);
        }
        r = chk("Uçraşuv bormi. Ha.", src);
        expect(ProofreaderTest.has(r, "bormi.", "bormi?", Proofreader.PUNCT), "bormi. Ha. → bormi?: " + r);
        String[] noComma = {"lekin u keldi", "Keldim, lekin ketdi", "Keldim va lekin", "Keldim  lekin ketdi", "Men lekinçi emasman"};
        for (String t : noComma) {
            r = chk(t, src);
            expect(!ProofreaderTest.hasKind(r, Proofreader.PUNCT), "PUNCT vergul yo'q: «" + t + "» → " + r);
        }
        r = chk("Keldim LEKIN ketdi", src);
        ProofreaderTest.invariants("Keldim LEKIN ketdi", r, "KATTA lekin");

        // 4.4 JOIN olmoshlar va chegaralar
        expect(!ProofreaderTest.hasKind(chk("u ga aytdim", src), Proofreader.JOIN), "JOIN: u ga — yo'q (uga emas, unga)");
        expect(!ProofreaderTest.hasKind(chk("bu da gap köp", src), Proofreader.JOIN), "JOIN: bu da — yo'q (buda emas, bunda)");
        expect(!ProofreaderTest.hasKind(chk("şu ni ol", src), Proofreader.JOIN), "JOIN: şu ni — yo'q (2 harf)");
        r = chk("men ga ayt", src);
        System.out.println("  ma'lumot: «men ga» → " + r);
        for (Proofreader.Issue i : r) if (i.kind == Proofreader.JOIN) expect(i.fixes[0].equals("menga"), "JOIN men ga → menga: " + i);
        expect(!ProofreaderTest.hasKind(chk("kitob-ni oldim", src), Proofreader.JOIN), "JOIN: defisli — yo'q");
        expect(!ProofreaderTest.hasKind(chk("kitob ni-da oldim", src), Proofreader.JOIN), "JOIN: t2 defisli — yo'q");
        expect(!ProofreaderTest.hasKind(chk("KITOB NI oldim", src), Proofreader.JOIN), "JOIN: KATTA — yo'q");
        expect(!ProofreaderTest.hasKind(chk("ni ga borasan", src), Proofreader.JOIN), "JOIN: t1 ham qo'shimcha — yo'q");
        r = chk("Kitob ni oldim.", src);
        expect(ProofreaderTest.has(r, "Kitob ni", "Kitobni", Proofreader.JOIN), "JOIN gap boshida bosh harf bilan: " + r);
        r = chk("kitob ni ni oldim", src);
        ProofreaderTest.invariants("kitob ni ni oldim", r, "JOIN zanjir");
        expect(count(r, Proofreader.JOIN) <= 1, "JOIN: ketma-ket qo'shimchalar — bitta (ustma-ust yo'q): " + r);

        // 4.5 juda uzun so'z — xatosiz va tez
        StringBuilder lw = new StringBuilder();
        for (int i = 0; i < 300; i++) lw.append("salom".charAt(i % 5));
        String[] longs = {lw.toString(), "kitob " + lw + " oldim", repeat("salomqalaysan", 40), repeat("ş", 500), repeat("o'", 200)};
        for (String t : longs) {
            long t0 = System.nanoTime();
            r = chk(t, src);
            long ms1 = (System.nanoTime() - t0) / 1000000;
            ProofreaderTest.invariants(t, r, "uzun so'z");
            expect(ms1 < 1000, "uzun so'z (" + t.length() + " belgi): < 1 s, chiqdi " + ms1 + " ms");
        }
        StringBuilder longText = new StringBuilder();
        while (longText.length() < 9000) longText.append(repeat("kitobimdq", 1 + rnd.nextInt(6))).append(' ');
        long t1 = System.nanoTime();
        r = chk(longText.toString(), src);
        long msL = (System.nanoTime() - t1) / 1000000;
        System.out.println("  uzun yopishgan so'zlar 9000 belgi: " + msL + " ms, " + r.size() + " masala");
        ProofreaderTest.invariants(longText.toString(), r, "uzun so'zlar matni");
        expect(msL < 3000, "uzun yopishgan so'zlar matni: < 3 s (" + msL + " ms)");

        // 4.6 uzc, ru, en
        LanguagePack uzc = LanguagePack.load(Lang.UZ_CYRL, op);
        Proofreader.Source sc = new Proofreader.PackSource(uzc, null, null, true);
        r = chk("Учрашув борми. Ҳа.", sc);
        expect(ProofreaderTest.has(r, "борми.", "борми?", Proofreader.PUNCT), "uzc savol: борми. → борми?: " + r);
        r = chk("Биз 2026 йил келдик.", sc);
        expect(ProofreaderTest.has(r, "2026 йил", "2026-йил", Proofreader.PUNCT), "uzc defis: 2026 йил → 2026-йил: " + r);
        r = chk("китоб ни олдим, Toshkent da yashayman", sc);
        expect(!ProofreaderTest.hasKind(r, Proofreader.JOIN) && !ProofreaderTest.hasKind(r, Proofreader.MORPH)
                && !ProofreaderTest.hasKind(r, Proofreader.SPLIT), "uzc: JOIN/MORPH/SPLIT yo'q: " + r);
        LanguagePack ru = LanguagePack.load(Lang.RU, op);
        Proofreader.Source sr = new Proofreader.PackSource(ru, null, null, true);
        r = chk("Мы пошли домой но было поздно. Мы бормочем kitob ni oldim.", sr);
        expect(!ProofreaderTest.hasKind(r, Proofreader.JOIN) && !ProofreaderTest.hasKind(r, Proofreader.MORPH)
                && !ProofreaderTest.hasKind(r, Proofreader.RESTORE), "ru: JOIN/MORPH/RESTORE yo'q: " + r);
        for (Proofreader.Issue i : r) expect(Proofreader.script(i.found) != 1 || i.kind == Proofreader.MIXED, "ru: lotin so'z belgilanmaydi: " + i);
        r = chk("Мы бормочем борми.", sr);
        expect(!ProofreaderTest.hasKind(r, Proofreader.PUNCT), "ru: savol qoidasi (o'zbekcha -mi) yo'q: " + r);
        LanguagePack enf = LanguagePack.load(Lang.EN, op);
        Proofreader.Source se = new Proofreader.PackSource(enf, null, null, true);
        r = chk("I went home but it was late. Salom dunyo kitob ni.", se);
        expect(!ProofreaderTest.hasKind(r, Proofreader.JOIN) && !ProofreaderTest.hasKind(r, Proofreader.MORPH)
                && !ProofreaderTest.hasKind(r, Proofreader.RESTORE) && !ProofreaderTest.hasKind(r, Proofreader.PUNCT), "en: faqat TYPO/SPLIT/MIXED: " + r);
        r = chk("I recieved it. I RECIEVED it. Recieved.", se);
        int typos = count(r, Proofreader.TYPO);
        expect(typos >= 2, "en: kichik va bosh harfli opechatka (keshdan) — ikkalasi: " + r);
        for (Proofreader.Issue i : r) if (i.found.equals("Recieved")) expect(i.fixes[0].equals("Received"), "en: bosh harf moslanadi: " + i);

        // 4.7 bir xil so'z ko'p marta (kesh) — har biri o'z o'rnida
        r = chk("iltmos. iltmos iltmos. Iltmos iltmos", src);
        expect(count(r, Proofreader.TYPO) == 5, "kesh: 5 ta iltmos — 5 ta masala: " + r);
        for (Proofreader.Issue i : r) expect(Character.isUpperCase(i.found.charAt(0)) == Character.isUpperCase(i.fixes[0].charAt(0)),
                "kesh: katta-kichik harf o'z tokeniga mos: " + i);

        // ---------- 5. ProofSession: tasodifiy ketma-ketliklar ----------
        int ops = 0, okCur = 0, okLast = 0, curChecks = 0, lastChecks = 0, restored = 0, runs = 2000;
        for (int k = 0; k < runs; k++) {
            // sun'iy matn: so'zlar, ba'zilari masala (bo'sh tuzatish, qo'shni masalalar ham)
            StringBuilder sb = new StringBuilder();
            List<Proofreader.Issue> issues = new ArrayList<>();
            int nw = 1 + rnd.nextInt(12);
            for (int i = 0; i < nw; i++) {
                String wd = word(rnd);
                int s = sb.length();
                sb.append(wd);
                if (rnd.nextInt(2) == 0) {
                    int nf = 1 + rnd.nextInt(3);
                    String[] fx = new String[nf];
                    for (int f = 0; f < nf; f++) fx[f] = rnd.nextInt(10) == 0 ? "" : word(rnd) + (rnd.nextBoolean() ? " " + word(rnd) : "");
                    issues.add(new Proofreader.Issue(s, s + wd.length(), Proofreader.TYPO, wd, fx));
                }
                if (rnd.nextInt(5) != 0) sb.append(' ');           // ba'zan bo'sh joysiz — qo'shni masalalar
            }
            String orig = sb.toString();
            ProofSession ps = new ProofSession(issues);
            StringBuilder cur = new StringBuilder(orig);
            for (int step = 0; step < 40; step++) {
                ops++;
                int op1 = rnd.nextInt(5);
                if (op1 == 0) ps.prev();
                else if (op1 == 1) ps.next();
                else if (op1 == 2 || op1 == 3) {
                    Proofreader.Issue it = ps.current();
                    if (it != null && !ps.currentApplied()) {
                        int pick = rnd.nextInt(it.fixes.length + 1) - (rnd.nextInt(8) == 0 ? 1 : 0);   // ba'zan noto'g'ri indeks
                        int[] res = ps.apply(pick);
                        if (pick >= 0 && pick < it.fixes.length) {
                            expect(res != null && res[0] == it.start && res[1] == it.start + it.fixes[pick].length(), "apply natijasi " + Arrays.toString(res));
                            cur.replace(it.start, it.end, it.fixes[pick]);
                        } else expect(res == null, "noto'g'ri indeks — null: " + pick);
                    } else if (it != null) expect(ps.apply(0) == null, "qo'llangani qayta qo'llanmaydi");
                    else expect(ps.apply(0) == null, "oxirida apply — null");
                } else {
                    Proofreader.Issue u = ps.lastApplied();
                    if (u != null) {
                        lastChecks++;
                        if (cur.substring(u.start, u.end).equals(u.found)) okLast++;
                        int[] res = ps.undo();
                        expect(res != null && res[0] == u.start && res[1] == u.start + u.fixes[0].length(), "undo natijasi");
                        cur.replace(u.start, u.end, u.fixes[0]);
                        expect(ps.position() < ps.size() && !ps.currentApplied(), "undo dan keyin joriy — qaytarilgan masala");
                    } else expect(ps.undo() == null && !ps.canUndo(), "bo'sh undo — null");
                }
                Proofreader.Issue c = ps.current();
                if (c != null) {
                    curChecks++;
                    if (c.end <= cur.length() && cur.substring(c.start, c.end).equals(c.found)) okCur++;
                }
                expect(ps.applied() + ps.skipped() <= ps.size() && ps.position() >= 0 && ps.position() <= ps.size(), "sanoqlar chegarada");
            }
            while (ps.canUndo()) {
                Proofreader.Issue u = ps.lastApplied();
                cur.replace(u.start, u.end, u.fixes[0]);
                ps.undo();
            }
            if (cur.toString().equals(orig) && ps.applied() == 0) restored++;
        }
        System.out.printf("  ProofSession: %d amal, joriy mos %d/%d, oxirgi mos %d/%d, asl matn %d/%d%n",
                ops, okCur, curChecks, okLast, lastChecks, restored, runs);
        expect(okCur == curChecks, "har amaldan keyin current().found matnda aynan: " + okCur + "/" + curChecks);
        expect(okLast == lastChecks, "lastApplied().found matnda aynan: " + okLast + "/" + lastChecks);
        expect(restored == runs, "barcha undo — asl matn: " + restored + "/" + runs);

        // 5.1 aniq ketma-ketlik: o'tkazilgan → qo'llangan → undo → yana SKIPPED holatiga qaytadi
        List<Proofreader.Issue> l = new ArrayList<>();
        l.add(new Proofreader.Issue(0, 3, Proofreader.TYPO, "abc", new String[]{"x"}));
        l.add(new Proofreader.Issue(4, 7, Proofreader.TYPO, "def", new String[]{"yyyy"}));
        l.add(new Proofreader.Issue(7, 9, Proofreader.TYPO, "gh", new String[]{""}));       // qo'shni, bo'sh tuzatish
        ProofSession ps = new ProofSession(l);
        ps.next();                                   // abc — o'tkazildi
        expect(ps.prev() && ps.apply(0) != null && ps.skipped() == 0 && ps.applied() == 1, "o'tkazilganni qo'llash");
        ps.undo();
        expect(ps.skipped() == 1 && ps.applied() == 0 && ps.position() == 0, "undo — avvalgi holat (SKIPPED) qaytadi");
        ps.next();
        int[] q = ps.apply(0);                       // def → yyyy (+1)
        expect(q != null && q[0] == 4 && q[1] == 8, "def → yyyy: " + Arrays.toString(q));
        ps.next();
        Proofreader.Issue gh = ps.current();
        expect(gh != null && gh.start == 8 && gh.end == 10, "qo'shni masala +1 siljidi: " + gh);
        q = ps.apply(0);
        expect(q != null && q[0] == 8 && q[1] == 8, "bo'sh tuzatish — [8, 8]: " + Arrays.toString(q));
        Proofreader.Issue la = ps.lastApplied();
        expect(la != null && la.found.isEmpty() && la.fixes[0].equals("gh"), "lastApplied bo'sh tuzatishda: " + la);
        expect(ps.next() && ps.current() == null && !ps.next(), "oxiri");
        expect(ps.prev() && ps.currentApplied() && ps.current().fixes.length == 0, "prev — qo'llangan, takliflar bo'sh");

        System.out.println("Release200ProofTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }

    static int count(List<Proofreader.Issue> l, int kind) {
        int n = 0;
        for (Proofreader.Issue i : l) if (i.kind == kind) n++;
        return n;
    }

    static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }

    static String word(Random r) {
        int n = 1 + r.nextInt(7);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append((char) ('a' + r.nextInt(26)));
        return sb.toString();
    }
}
