package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 2.0 F1: Tekşiriş — Proofreader (butun matn: MIXED, RESTORE, TYPO, MORPH, SPLIT, JOIN, PUNCT). 1-qism — kichik xarita Source
 * (tuzilma: ustunlik, KIND_ON, bekor qilish, MAX_ISSUES, takliflar tozaligi, qo'pol so'z); 2-qism — haqiqiy uz paketi (ROADMAP
 * misollari, belgilanmaydiganlar, JOIN, ustma-ust tushmaslik, uzc/ru/en, tezlik). Android'siz.
 *   java ... ProofreaderTest <assets>
 */
public class ProofreaderTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    /** Kichik xarita Source: typo — tuzatishlar, known — ma'lum kalitlar; restore — "X" → "Y" almashtirishlari (TextRestorer o'rnida emas). */
    static final class MapSource implements Proofreader.Source {
        final Lang lang;
        final Map<String, String[]> typo = new HashMap<>();
        final Set<String> known = new HashSet<>(), rude = new HashSet<>(), wf = new HashSet<>();
        final Map<String, List<String>> morph = new HashMap<>(), split = new HashMap<>();
        TextRestorer.Result restored;
        MapSource(Lang l) { lang = l; }
        @Override public Lang lang() { return lang; }
        @Override public SpellLogic.Result spell(String token, boolean ss, boolean hy) {
            String k = lang.canonical(PersonalWords.key(token));
            if (known.contains(k)) return SpellLogic.OK;
            String[] t = typo.get(k);
            return t == null ? SpellLogic.UNSURE : new SpellLogic.Result(true, false, t);
        }
        @Override public List<String> morph(String key, int n) { List<String> l = morph.get(key); return l == null ? new ArrayList<String>() : l; }
        @Override public List<String> split(String key, int n) { List<String> l = split.get(key); return l == null ? new ArrayList<String>() : l; }
        @Override public TextRestorer.Result restore(String text) { return restored; }
        @Override public PunctHints.Hint punct(CharSequence before) { return null; }
        @Override public boolean known(String key) { return known.contains(key); }
        @Override public boolean wellFormed(String key) { return wf.contains(key); }
        @Override public boolean rude(String key) { return rude.contains(key); }
    }

    static List<Proofreader.Issue> chk(String t, Proofreader.Source s) { return Proofreader.check(t, s, null); }

    static String dump(List<Proofreader.Issue> l) { return l.toString(); }

    /** Masalalar ustma-ust emas, tartibli, found matndagi bo'lak, takliflar toza. */
    static void invariants(String text, List<Proofreader.Issue> l, String what) {
        int prevEnd = 0;
        for (Proofreader.Issue i : l) {
            expect(i.start >= prevEnd && i.start < i.end && i.end <= text.length(), what + ": tartib/ustma-ust " + i);
            expect(text.substring(i.start, i.end).equals(i.found), what + ": found matnda emas " + i);
            Set<String> seen = new HashSet<>();
            expect(i.fixes.length >= 1 && i.fixes.length <= Proofreader.MAX_FIXES, what + ": takliflar soni " + i);
            for (String f : i.fixes) {
                expect(!f.equals(i.found), what + ": taklif found ga teng " + i);
                expect(seen.add(f), what + ": takror taklif " + i);
            }
            prevEnd = i.end;
        }
    }

    public static void main(String[] a) throws Exception {
        boolean[] saved = Proofreader.KIND_ON.clone();
        // D-059: ilovada MORPH o'chiq (linguist B/C); bu test mexanizmni MORPH yoqiq holatda ham tekshiradi
        expect(!Proofreader.KIND_ON[Proofreader.MORPH], "standart: KIND_ON[MORPH] = false (D-059)");
        saved[Proofreader.MORPH] = true;
        System.arraycopy(saved, 0, Proofreader.KIND_ON, 0, saved.length);
        // ---------- 1. Xarita Source: tuzilma ----------
        MapSource ms = new MapSource(Lang.UZ);
        ms.typo.put("iltmos", new String[]{"iltimos", "iltimos", "iltmos", "sik"});
        ms.rude.add("sik");
        List<Proofreader.Issue> r = chk("iltmos", ms);
        expect(r.size() == 1 && r.get(0).kind == Proofreader.TYPO && Arrays.equals(r.get(0).fixes, new String[]{"iltimos"}),
                "takliflar: takrorsiz, found yo'q, qo'pol yo'q: " + dump(r));
        r = chk("Iltmos", ms);
        expect(r.size() == 1 && r.get(0).fixes[0].equals("Iltimos"), "bosh harf moslanadi: " + dump(r));
        // RESTORE va TYPO bir oraliqda — RESTORE ustun
        ms.typo.put("togri", new String[]{"töğri", "tori"});
        ms.restored = restoreResult("togri gap", 0, 5, "töğri");
        r = chk("togri gap", ms);
        expect(r.size() == 1 && r.get(0).kind == Proofreader.RESTORE, "RESTORE > TYPO: " + dump(r));
        ms.restored = null;
        // MIXED — har qanday tilda, birinchi
        r = chk("Тoшкент", ms);
        expect(r.size() == 1 && r.get(0).kind == Proofreader.MIXED && r.get(0).fixes[0].equals("Тошкент"), "MIXED: " + dump(r));
        // MORPH / SPLIT faqat UNSURE, ≥ 5 harf, ma'lum emas, to'g'ri shakl emas, gap o'rtasida bosh harf emas
        ms.morph.put("kitobimdq", Arrays.asList("kitobimda"));
        ms.split.put("salomqalaysan", Arrays.asList("salom qalaysan"));
        r = chk("kitobimdq salomqalaysan", ms);
        expect(r.size() == 2 && r.get(0).kind == Proofreader.MORPH && r.get(1).kind == Proofreader.SPLIT, "MORPH, SPLIT: " + dump(r));
        r = chk("Men Kitobimdq", ms);
        expect(r.isEmpty(), "gap o'rtasida bosh harf — MORPH yo'q: " + dump(r));
        ms.wf.add("kitobimdq");
        expect(chk("kitobimdq", ms).isEmpty(), "to'g'ri shakl (wellFormed) — MORPH yo'q");
        ms.wf.clear();
        ms.known.add("kitobimdq");
        expect(chk("kitobimdq", ms).isEmpty(), "ma'lum (shaxsiy) so'z — belgilanmaydi");
        ms.known.clear();
        // KIND_ON
        Proofreader.KIND_ON[Proofreader.MORPH] = false;
        r = chk("kitobimdq salomqalaysan", ms);
        expect(r.size() == 1 && r.get(0).kind == Proofreader.SPLIT, "KIND_ON[MORPH]=false: " + dump(r));
        System.arraycopy(saved, 0, Proofreader.KIND_ON, 0, saved.length);
        // bekor qilish — bo'sh ro'yxat
        r = Proofreader.check("iltmos iltmos", ms, new Proofreader.Cancel() { @Override public boolean cancelled() { return true; } });
        expect(r.isEmpty(), "Cancel → bo'sh");
        // MAX_ISSUES
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 300; i++) many.append("iltmos ");
        r = chk(many.toString(), ms);
        expect(r.size() == Proofreader.MAX_ISSUES, "MAX_ISSUES: " + r.size());
        invariants(many.toString(), r, "300 xato");
        // bo'sh, faqat tinish, null
        expect(chk("", ms).isEmpty() && chk("  ...!? ,", ms).isEmpty() && Proofreader.check(null, ms, null).isEmpty(), "bo'sh matn");
        // uzc: TYPO/MORPH/SPLIT yo'q
        MapSource mc = new MapSource(Lang.UZ_CYRL);
        mc.typo.put("китоб", new String[]{"китобб"});
        expect(chk("китоб", mc).isEmpty(), "uzc: TYPO o'chiq");
        // window(): uzun matn
        StringBuilder big = new StringBuilder();
        while (big.length() < 25000) big.append("salom dunyo ");
        int[] w = Proofreader.window(big.toString(), 12000);
        expect(w[1] - w[0] <= Proofreader.MAX_CHARS && w[0] <= 12000 && w[1] >= 12000, "window: kursor ichida, ≤ MAX_CHARS " + Arrays.toString(w));
        expect(w[0] == 0 || big.charAt(w[0] - 1) == ' ', "window: so'z kesilmaydi (bosh)");
        expect(w[1] == big.length() || big.charAt(w[1]) == ' ', "window: so'z kesilmaydi (oxir)");
        expect(Arrays.equals(Proofreader.window("abc", 1), new int[]{0, 3}), "window: qisqa matn — butunligicha");
        int[] w2 = Proofreader.window(big.toString(), 0), w3 = Proofreader.window(big.toString(), big.length());
        expect(w2[0] == 0 && w3[1] == big.length(), "window: chetlar");

        // ---------- 2. Haqiqiy uz paketi ----------
        final File assets = new File(a[0]);
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String n) throws IOException { return new FileInputStream(new File(assets, n)); }
        };
        LanguagePack uz = LanguagePack.load(Lang.UZ, op);
        LanguagePack en = LanguagePack.loadLight(Lang.EN, op);
        Proofreader.Source src = new Proofreader.PackSource(uz, en, null, true);

        // 2.1 ROADMAP misoli — aynan 5 masala
        String t = "Hurmatli ustoz ertaga darsga kelolmayman çunki kitobimdq vazifa qolgan togri tuşunasiz degan umiddaman. "
                + "3 sinf bilan uçraşuv bormi.";
        r = chk(t, src);
        String[][] want = {{" çunki", ", çunki", "6"}, {"kitobimdq", "kitobimda", "2"}, {"togri", "töğri", "3"},
                {"3 sinf", "3-sinf", "6"}, {"bormi.", "bormi?", "6"}};
        expect(r.size() == 5, "misol: 5 masala, chiqdi " + dump(r));
        for (int i = 0; i < Math.min(5, r.size()); i++)
            expect(r.get(i).found.equals(want[i][0]) && r.get(i).fixes[0].equals(want[i][1]) && r.get(i).kind == Integer.parseInt(want[i][2]),
                    "misol #" + (i + 1) + ": " + r.get(i));
        invariants(t, r, "misol");
        Proofreader.KIND_ON[Proofreader.PUNCT] = false;
        r = chk(t, src);
        expect(r.size() == 2, "KIND_ON[PUNCT]=false → 2: " + dump(r));
        System.arraycopy(saved, 0, Proofreader.KIND_ON, 0, saved.length);

        // 2.2 boshqa turlar
        r = chk("iltmos salomqalaysan kitob ni oldim. Toşkent da yaşayman.", src);
        expect(has(r, "iltmos", "iltimos", Proofreader.TYPO), "TYPO iltmos: " + dump(r));
        expect(has(r, "salomqalaysan", "salom qalaysan", Proofreader.SPLIT), "SPLIT: " + dump(r));
        expect(has(r, "kitob ni", "kitobni", Proofreader.JOIN), "JOIN kitob ni: " + dump(r));
        expect(has(r, "Toşkent da", "Toşkentda", Proofreader.JOIN), "JOIN Toşkent da: " + dump(r));

        // 2.3 belgilanmaydi
        String[] clean = {
            "Kecha Dilnoza bilan gaplaşdik.", "Telegramdagilarga salom aytdim.", "Hammasi ok, meeting ertaga.",
            "U o'g'il bolani ko'rdi.", "Manzil: https://kun.uz/news yoki www.gazeta.uz", "@nik_99 va #teg ni kördim",
            "400 dan ortiq odam keldi.", "BMT va YuNESKO hisoboti.", "", "...!?", "Davay, kettik.", "Biz 2026-yilda kelamiz.",
            "Ular bilan uçraşdik va gaplaşdik."
        };
        for (String c : clean) {
            r = chk(c, src);
            expect(r.isEmpty(), "toza matn belgilanmasin: «" + c + "» → " + dump(r));
        }
        // JOIN chegaralari
        expect(!hasKind(chk("400 dan ortiq", src), Proofreader.JOIN), "JOIN: raqam yo'q");
        expect(!hasKind(chk("kitob  ni oldim", src), Proofreader.JOIN), "JOIN: ikki bo'sh joy — yo'q");
        expect(!hasKind(chk("qwrtzx ni oldim", src), Proofreader.JOIN), "JOIN: t1 noma'lum — yo'q");
        expect(!hasKind(chk("BMT ning qarori", src), Proofreader.JOIN), "JOIN: KATTA qisqartma — yo'q");
        // shaxsiy so'z (≥ 2 marta) — belgilanmaydi
        File dir = Files.createTempDirectory("proof").toFile();
        PersonalWords pw = PersonalWords.get(dir, SecureFile.PLAIN, "");
        pw.learn("iltmos", false); pw.learn("iltmos", false);
        Proofreader.Source srcP = new Proofreader.PackSource(uz, en, pw, true);
        expect(!has(chk("iltmos dedim", srcP), "iltmos", "iltimos", Proofreader.TYPO), "shaxsiy ≥ 2 marta yozilgan so'z belgilanmaydi");
        // qo'pol so'z hech qachon taklifda yo'q (blocklist bilan har taklif tekshiriladi)
        // 2.4 tasodifiy matnlar: invariantlar + qo'pol so'z yo'q
        File root = new File(a[0]).getAbsoluteFile().getParentFile().getParentFile().getParentFile().getParentFile();
        List<String> sents = Files.readAllLines(new File(root, "tests/data/chat_uz.txt").toPath(), java.nio.charset.StandardCharsets.UTF_8);
        Random rnd = new Random(7);
        int issues = 0;
        for (int k = 0; k < 300; k++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < 4; j++) sb.append(damage(sents.get(rnd.nextInt(sents.size())), rnd)).append(rnd.nextBoolean() ? ". " : " ");
            String s = sb.toString();
            r = chk(s, src);
            issues += r.size();
            invariants(s, r, "tasodifiy #" + k);
            for (Proofreader.Issue i : r) for (String f : i.fixes) for (String p : f.split(" "))
                expect(!uz.block.isBlocked(PersonalWords.key(p)), "qo'pol taklif: " + f);
        }
        expect(issues > 100, "tasodifiy shikastlangan matnlarda masalalar topildi: " + issues);
        // 10 000+ belgi — xatosiz
        StringBuilder huge = new StringBuilder();
        while (huge.length() < 15000) huge.append(sents.get(rnd.nextInt(sents.size()))).append(". ");
        r = chk(huge.toString(), src);
        invariants(huge.toString(), r, "15000 belgi");
        expect(r.size() <= Proofreader.MAX_ISSUES, "15000 belgi: ≤ MAX_ISSUES");

        // 2.5 uzc, ru, en
        LanguagePack uzc = LanguagePack.load(Lang.UZ_CYRL, op);
        Proofreader.Source sc = new Proofreader.PackSource(uzc, null, null, true);
        r = chk("Мен ишлаяпман лекин вақт йўқ. Бу Тoшкент.", sc);
        expect(has(r, " лекин", ", лекин", Proofreader.PUNCT), "uzc PUNCT: " + dump(r));
        expect(has(r, "Тoшкент", "Тошкент", Proofreader.MIXED), "uzc MIXED: " + dump(r));
        expect(!hasKind(r, Proofreader.TYPO), "uzc TYPO yo'q: " + dump(r));
        r = chk("кандай ахвол", sc);
        expect(hasKind(r, Proofreader.RESTORE), "uzc RESTORE (кандай → қандай): " + dump(r));
        LanguagePack ru = LanguagePack.load(Lang.RU, op);
        r = chk("Я пришол домой но никого небыло. Hello мир.", new Proofreader.PackSource(ru, null, null, true));
        expect(hasKind(r, Proofreader.PUNCT), "ru PUNCT (но): " + dump(r));
        expect(!hasKind(r, Proofreader.RESTORE) && !hasKind(r, Proofreader.JOIN), "ru: RESTORE/JOIN yo'q: " + dump(r));
        for (Proofreader.Issue i : r) expect(!i.found.equals("Hello"), "ru: lotin so'z tekshirilmaydi");
        LanguagePack enf = LanguagePack.load(Lang.EN, op);
        r = chk("I recieved the mesage yesterday.", new Proofreader.PackSource(enf, null, null, true));
        expect(has(r, "recieved", "received", Proofreader.TYPO), "en TYPO: " + dump(r));

        // 2.6 tezlik: 1000 so'zli matn (chat gaplari, ~5% shikast)
        List<Long> ms1000 = new ArrayList<>();
        for (int k = 0; k < 20; k++) {
            StringBuilder sb = new StringBuilder();
            int words = 0;
            while (words < 1000) {
                String s = damage(sents.get(rnd.nextInt(sents.size())), rnd);
                words += s.split(" ").length;
                sb.append(s).append(". ");
            }
            long t0 = System.nanoTime();
            chk(sb.toString(), src);
            ms1000.add((System.nanoTime() - t0) / 1000000);
        }
        List<Long> warm = new ArrayList<>(ms1000.subList(5, ms1000.size()));      // JIT qizishi tashlanadi
        java.util.Collections.sort(warm);
        long sum = 0;
        for (long v : warm) sum += v;
        long avg = sum / warm.size(), p95 = warm.get((int) Math.ceil(warm.size() * 0.95) - 1);
        System.out.println("tezlik (1000 so'z, JDK): o'rtacha " + avg + " ms, p95 " + p95 + " ms, hammasi " + ms1000);
        expect(avg <= 150 && p95 <= 300, "tezlik: o'rtacha ≤ 150, p95 ≤ 300 ms (" + avg + "/" + p95 + ")");

        System.out.println("ProofreaderTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }

    static boolean has(List<Proofreader.Issue> l, String found, String fix, int kind) {
        for (Proofreader.Issue i : l) if (i.found.equals(found) && i.fixes[0].equals(fix) && i.kind == kind) return true;
        return false;
    }

    static boolean hasKind(List<Proofreader.Issue> l, int kind) {
        for (Proofreader.Issue i : l) if (i.kind == kind) return true;
        return false;
    }

    /** TextRestorer.Result — bitta almashtirish (xarita Source uchun; TextRestorer.restore o'rniga). */
    static TextRestorer.Result restoreResult(String text, int s, int e, String repl) {
        String out = text.substring(0, s) + repl + text.substring(e);
        return new TextRestorer.Result(out, 1, new int[]{s}, new int[]{e}, new int[]{s}, new int[]{s + repl.length()});
    }

    /** Taxminan har 20-so'zga bitta opechatka (harf tushishi yoki qo'shni harf). */
    static String damage(String s, Random r) {
        String[] w = s.split(" ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < w.length; i++) {
            String x = w[i];
            if (x.length() >= 5 && r.nextInt(20) == 0) {
                int p = 1 + r.nextInt(x.length() - 2);
                x = r.nextBoolean() ? x.substring(0, p) + x.substring(p + 1) : x.substring(0, p) + x.charAt(p + 1) + x.charAt(p) + x.substring(p + 2);
            }
            if (i > 0) sb.append(' ');
            sb.append(x);
        }
        return sb.toString();
    }
}
