package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 1.5.0 integratsiya: F1 (apostrofsiz yozuvni tiklash), F2 (harf modeli — tegish priori), F3 (n-gram =N, 16 davom) birgalikda.
 * Haqiqiy assets bilan: takliflar qatori AlifboIME.updateSuggestions kabi yig'iladi (predict + emoji 3-o'ringa),
 * takrorlanmaslik, tartib (fixMixed → tiklash → tuzatish), yengil paket (imlo), PackStore, yuklash vaqti va xotira.
 *   java ... Integration150Test <assets>
 */
public class Integration150Test {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static LanguagePack.Opener disk(final File assets) {
        return new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
    }

    /** Toza foydalanuvchi: shaxsiy ma'lumot xotirada, hammasi standart sozlamada (AlifboIME kabi). */
    static Predictor fresh(LanguagePack pk) {
        Predictor p = new Predictor();
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        p.emojiKw = pk.emojiKw;
        return p;
    }

    /** AlifboIME.updateSuggestions dagi yig'ish: predict(3, shift) + emoji 3-o'ringa (s[2]). */
    static String[] row(Predictor p, String before, boolean shift) {
        Predictor.Context c = Predictor.context(before);
        String[] s = p.predict(c, 3, shift);
        String e = p.emojiFor(c);
        if (e != null) {
            if (s.length < 3) s = Arrays.copyOf(s, 3);
            s[2] = e;
        }
        return s;
    }

    static List<String> pred(Predictor p, String t) { return Arrays.asList(p.predict(Predictor.context(t), 3)); }
    static String first(List<String> l) { return l.isEmpty() ? "" : l.get(0); }

    /** Qatorda bir xil so'z ikki marta (katta-kichik harf farqisiz, apostrof turlari bir xil) yoki bo'sh satr bormi. */
    static String dup(String[] s) {
        Set<String> seen = new HashSet<>();
        for (String x : s) {
            if (x == null) continue;
            if (x.isEmpty()) return "(bo'sh satr)";
            String k = PersonalWords.key(x).toLowerCase(Locale.ROOT);
            if (!seen.add(k)) return x;
        }
        return null;
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        LanguagePack.Opener op = disk(assets);

        // ---------- 1. Yuklash: to'liq paket (skel qurilishi bilan) — vaqt va xotira
        System.gc(); Thread.sleep(100);
        Runtime rt = Runtime.getRuntime();
        long m0 = rt.totalMemory() - rt.freeMemory();
        long t0 = System.nanoTime();
        LanguagePack uz = LanguagePack.load(Lang.UZ, op);
        long wall = (System.nanoTime() - t0) / 1000000;
        System.gc(); Thread.sleep(100);
        long mb = (rt.totalMemory() - rt.freeMemory() - m0) / (1024 * 1024);
        expect(uz.usable() && uz.ngrams != null && uz.block != null && uz.skel != null && uz.letters != null && uz.emojiKw != null,
                "uz to'liq paket: lug'at, n-gram, filtr, skel, harf modeli, emoji");
        // loadMillis skel qurilishini o'z ichiga olmaydi — haqiqiy fon oqimi vaqti = devor soati
        expect(wall >= uz.loadMillis && wall <= uz.loadMillis + uz.skel.buildMillis + 200,
                "devor vaqti = loadMillis + skel.buildMillis (+harf modeli): " + wall + " vs " + uz.loadMillis + "+" + uz.skel.buildMillis);
        expect(wall < 3000, "uz to'liq yuklash (skel bilan, JVM sovuq) < 3000 ms: " + wall);
        expect(uz.skel.buildMillis * 2 < Math.max(uz.loadMillis, 1) + 400,
                "skel qurilishi yuklashning yarmidan oshmaydi: skel " + uz.skel.buildMillis + " ms, yuklash " + uz.loadMillis + " ms");
        expect(mb <= 25, "uz to'liq paket xotirasi ≤ 25 MB (skel bilan): " + mb);
        LanguagePack uzc = LanguagePack.load(Lang.UZ_CYRL, op);
        LanguagePack ru = LanguagePack.load(Lang.RU, op);
        LanguagePack en = LanguagePack.load(Lang.EN, op);
        expect(uzc.skel != null && ru.skel == null && en.skel == null, "skel faqat uz/uzc");
        System.out.printf("yuklash: uz %d ms (+skel %d ms, devor %d ms, ~%d MB); uzc %d ms (+skel %d ms)%n",
                uz.loadMillis, uz.skel.buildMillis, wall, mb, uzc.loadMillis, uzc.skel.buildMillis);

        // ---------- 2. Yengil paket (imlo tekshiruvi): n-gram, emoji, harf modeli, skel — null; Predictor ular bilan yiqilmaydi
        LanguagePack lt = LanguagePack.loadLight(Lang.UZ, op);
        expect(lt.light && lt.ngrams == null && lt.emojiKw == null && lt.letters == null && lt.skel == null && lt.usable(),
                "yengil paket: faqat lug'at + filtr");
        Predictor pl = fresh(lt);
        boolean crash = false;
        try {
            for (String t : new String[]{"Men togri", "U yoq", "", "Salom ", "kitob", "tоgri", "Togri"}) row(pl, t, false);
        } catch (RuntimeException e) { crash = true; System.out.println(e); }
        expect(!crash, "yengil paket bilan predict/emojiFor yiqilmaydi");
        expect(pl.restorations(Predictor.context("Men togri"), 3).isEmpty(), "yengil paket — tiklash yo'q (skel null)");

        // ---------- 3. PackStore: full ↔ forSpell, yangi n-gram formatida SpellLogic
        PackStore st = new PackStore();
        LanguagePack sp = st.forSpell(Lang.UZ, op, 0);
        expect(sp.light && sp.skel == null, "klaviatura yuklanmagan — imlo uchun yengil paket");
        LanguagePack fu = st.full(Lang.UZ, op);
        expect(!fu.light && fu.skel != null && st.lightCount() == 0, "to'liq paket yuklangach — shu tilning yengil paketi tashlanadi");
        expect(st.forSpell(Lang.UZ, op, 1) == fu, "imlo tekshiruvi to'liq paketni (skel, =N n-gram bilan) qayta ishlatadi");
        SpellLogic.Result r1 = SpellLogic.check("togri", fu, null);
        SpellLogic.Result r2 = SpellLogic.check("togri", sp, null);
        expect(r1.typo == r2.typo && r1.known == r2.known && Arrays.equals(r1.suggestions, r2.suggestions),
                "imlo natijasi to'liq va yengil paketda bir xil (togri): " + Arrays.toString(r1.suggestions) + " / " + Arrays.toString(r2.suggestions));
        expect(SpellLogic.check("kitob", fu, null).known, "imlo: kitob — to'g'ri");

        // ---------- 4. F3 n-gram formati: =N so'z sifatida olinmaydi; total ≥ saqlangan yig'indi; ≤ 16 davom
        for (LanguagePack p : new LanguagePack[]{uz, uzc, ru, en}) {
            int badTok = 0, badTotal = 0, over = 0, ctxN = 0, mism = 0;
            String ex = null;
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(new File(assets, p.lang.ngrams)), "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                String ctx = line.substring(0, tab);
                String[] ws = p.ngrams.next(ctx);
                ctxN++;
                long sum = 0;
                for (String w : ws) {
                    if (w.isEmpty() || w.charAt(0) == '=' || w.indexOf(':') >= 0 || w.indexOf(' ') >= 0) { badTok++; if (ex == null) ex = ctx + " → " + w; }
                    sum += p.ngrams.count(ctx, w);
                }
                if (p.ngrams.total(ctx) < sum) badTotal++;
                if (ws.length > 16) over++;
                // fayldagi davomlar soni (=N dan tashqari) modeldagidan kam emas (takror so'z bo'lmasa teng)
                int fileN = 0;
                for (String it : line.substring(tab + 1).split(" ")) if (!it.startsWith("=") && it.lastIndexOf(':') > 0) fileN++;
                if (fileN != ws.length) mism++;
            }
            br.close();
            expect(ctxN == p.ngrams.size(), p.lang.id + ": har qator — bitta kontekst (" + ctxN + " / " + p.ngrams.size() + ")");
            expect(badTok == 0, p.lang.id + ": davomlarda =N/':'/bo'sh token yo'q (" + badTok + ", masalan " + ex + ")");
            expect(badTotal == 0, p.lang.id + ": total ≥ saqlangan davomlar yig'indisi (" + badTotal + ")");
            expect(over == 0, p.lang.id + ": ≤ 16 davom (" + over + ")");
            expect(mism == 0, p.lang.id + ": fayldagi davomlar soni = model (" + mism + ")");
        }

        // ---------- 5. F1 + F3: bigramda yozilgan shakl bor-yo'qligi va tiklash
        Predictor pu = fresh(uz);
        // "men"/"u" kontekstida yozilgan apostrofsiz shakl (togri, yoq) davomlar ichida bo'lsa — tiklash to'xtaydi (ataylab yozilgan)
        expect(!Arrays.asList(uz.ngrams.next("men")).contains("togri"), "bigram men → togri (apostrofsiz) yo'q");
        expect(!Arrays.asList(uz.ngrams.next("u")).contains("yoq"), "bigram u → yoq (apostrofsiz) yo'q");
        String[][] fix = {{"Men togri", "töğri"}, {"U yoq", "yöq"}, {"Bu juda kop", "köp"}, {"Men ozbekiston", "Özbekiston"},
                {"Togri", "Töğri"}, {"Bu gap togri", "töğri"}};
        for (String[] t : fix) {
            List<String> got = pred(pu, t[0]);
            expect(t[1].equals(first(got)), "tiklash 1-o'rinda: \"" + t[0] + "\" → " + t[1] + " " + got);
        }
        // Butun n-gram faylida: eng ko'p ishlatiladigan tiklashlar (togri, yoq, kop) qancha kontekstda yozilgan shaklda davom sifatida bor
        String[] raw = {"togri", "yoq", "kop", "ozi", "boladi", "ozbek", "soz", "songra", "keyin"};
        StringBuilder rep = new StringBuilder();
        int blockedCtx = 0;
        BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(new File(assets, uz.lang.ngrams)), "UTF-8"));
        String line;
        Set<String> rawSet = new HashSet<>(Arrays.asList(raw));
        while ((line = br.readLine()) != null) {
            int tab = line.indexOf('\t');
            if (tab <= 0 || line.substring(0, tab).indexOf(' ') >= 0) continue;     // faqat bigram (tiklash prev1 ga qaraydi)
            for (String w : uz.ngrams.next(line.substring(0, tab)))
                if (rawSet.contains(w) && !uz.skel.exact(w, 1).isEmpty()) { blockedCtx++; if (rep.length() < 200) rep.append(line, 0, tab).append("→").append(w).append(' '); }
        }
        br.close();
        System.out.println("bigramda apostrofsiz shakl (tiklash to'xtaydi): " + blockedCtx + " kontekst; " + rep);
        expect(blockedCtx <= 20, "apostrofsiz shakl davom sifatida ≤ 20 bigram kontekstida: " + blockedCtx);
        // "Gap yoq": gap→yoq 5, gap→yöq 149 — variant shu kontekstda ≥ RESTORE_RATIO marta ko'p, baribir tiklanadi
        expect(pred(pu, "Gap yoq").contains("yöq"), "Gap yoq → yöq (bigramdagi xato yozuvdan kuchliroq): " + pred(pu, "Gap yoq"));
        // "bir oz" — ataylab yozilgan shakl bigramda ko'p: öz o'rtaga chiqmasin
        expect(!"öz".equals(first(pred(pu, "Bir oz"))), "bir oz — öz birinchi emas: " + pred(pu, "Bir oz"));

        // ---------- 6. Qator (predict + emoji): takrorlanmaslik, null/bo'sh yo'q, tiklash emoji ostida qolmaydi
        String[] inputs = {"Men togri", "U yoq", "Rahmat", "Rahmat ", "rahmat", "Men seni sevaman ", "Bugun havo yaxşi ",
                "togri", "Togri", "TOGRI", "yoq", "Yoq", "kop", "ozbekis", "Ozbekis", "Men Ozbekiston", "kitbo", "kitob", "tоgri",
                "Тoшкент", "salom", "Salom ", "yurak", "Men seni yaxşi koraman", "gul", "gul ", "ota", "çoy", "coy", "şahar", "sahar",
                "Men", "", " ", "o'zbek", "to'g'ri", "toʻgʻri", "ma'no", "mano", "xayot", "hayot", "Bu juda yaxşi ", "Assalomu alaykum "};
        int rows = 0;
        for (Predictor p : new Predictor[]{pu}) for (String t : inputs) for (int sh = 0; sh < 2; sh++) {
            String[] s = row(p, t, sh == 1);
            rows++;
            String d = dup(s);
            expect(d == null, "qatorda takror: \"" + t + "\" shift=" + sh + " → " + d + " " + Arrays.toString(s));
            expect(s.length <= 3, "ko'pi bilan 3 o'rin: " + t);
            List<String> rs = p.restorations(Predictor.context(t), 3);
            if (!rs.isEmpty() && t.length() > 0) {
                // tiklashning birinchisi 1-o'rinda (fixMixed bo'lmasa) va emoji uni almashtirmaydi
                String f = PersonalWords.key(s[0] == null ? "" : s[0]);
                expect(f.equals(rs.get(0)) || Transliterator.fixMixed(Predictor.context(t).prefix) != null,
                        "tiklash 1-o'rinda saqlanadi: \"" + t + "\" " + Arrays.toString(s) + " rest=" + rs);
            }
        }
        // kirill aralash (fixMixed) birinchi, keyin tiklash takrorlanmaydi
        String[] mixed = row(pu, "tоgri", false);   // ikkinchi harf — kirill "о"
        expect(dup(mixed) == null, "aralash yozuv: takror yo'q " + Arrays.toString(mixed));

        // ---------- 7. Tartib: tiklash → tuzatish; ikkalasi bir so'zni ikki marta bermaydi
        List<String> rc = pu.restorations(Predictor.context("togri"), 3);
        List<String> cc = pu.corrections("togri", 3);
        List<String> pp = pred(pu, "togri");
        expect(!rc.isEmpty() && PersonalWords.key(pp.get(0)).equals(rc.get(0)), "togri: tiklash tuzatishdan oldin " + pp + " rest=" + rc + " corr=" + cc);
        // tuzatish ham o'sha so'zni bersa — bir marta
        expect(dup(pp.toArray(new String[0])) == null, "togri: tiklash va tuzatish takrorlanmaydi " + pp);

        // ---------- 8. Maxfiylik va sozlamalar: tuzatish o'chiq — tiklash ham yo'q; inkognito (usePersonal=false) — shaxsiy hisob o'qilmaydi
        Predictor off = fresh(uz);
        off.correct = false;
        expect(off.restorations(Predictor.context("Men togri"), 3).isEmpty() && !pred(off, "Men togri").contains("töğri"),
                "tuzatish o'chiq — tiklash ham yo'q: " + pred(off, "Men togri"));
        Predictor inc = fresh(uz);
        for (int i = 0; i < 5; i++) inc.words.learn("togri", false);
        expect(inc.restorations(Predictor.context("Men togri"), 3).isEmpty(), "foydalanuvchi 'togri' ni ko'p yozgan — tiklanmaydi");
        inc.usePersonal = false;     // inkognito: shaxsiy so'zlar hisobga olinmaydi — standart xatti-harakat
        expect("töğri".equals(first(inc.restorations(Predictor.context("Men togri"), 3))), "inkognito — shaxsiy hisob ishlatilmaydi, tiklash standart");
        // qo'pol so'z tiklanmaydi: blocklist dagi har bir lug'at so'zi uchun skeleti bo'yicha tekshiruv qimmat — namunaviy
        Predictor hid = fresh(uz);
        hid.words.hide("töğri");
        expect(!hid.restorations(Predictor.context("Men togri"), 3).contains("töğri"), "yashirilgan so'z tiklanmaydi");

        // ---------- 9. ContextRanker o'chiq (F3: faqat ma'lumot qabul qilingan)
        expect(!new Predictor().contextRank, "Predictor.contextRank standart — false");

        // ---------- 10. F2 priori — Predictor.context prefiksi bilan (AlifboIME.touchFor kabi)
        String[] tp = {"Men togri", "U yoq", "", "Salom ", "kitob", "tоgri", "o'zbe", "toʻgʻ", "123", "e-mai", "Тoшкент", "ŞAHAR"};
        int bad = 0;
        float[] buf = null;
        for (LanguagePack p : new LanguagePack[]{uz, uzc, ru, en}) for (String t : tp) {
            String pref = Predictor.context(t).prefix;
            if (pref.length() > LetterModel.ORDER) pref = pref.substring(pref.length() - LetterModel.ORDER);
            buf = p.letters.next(pref, p.lang.alphabet, buf);
            float sum = 0; boolean nan = false;
            for (float v : buf) { sum += v; if (Float.isNaN(v) || v <= 0) nan = true; }
            if (buf.length != p.lang.alphabet.length() || nan || Math.abs(sum - 1) > 1e-3) { bad++; System.out.println("prior: " + p.lang.id + " \"" + t + "\" sum=" + sum); }
        }
        expect(bad == 0, "harf priori: har til/kirish uchun uzunlik = alifbo, NaN/0 yo'q, yig'indi 1 (" + bad + ")");
        // Yengil paketda harf modeli yo'q — AlifboIME touch shartida lp.letters != null tekshiriladi
        expect(lt.letters == null, "yengil paket — prior yo'q");

        // ---------- 11. Tezlik: qator yig'ish (predict + tiklash + emoji) < 10 ms
        for (int i = 0; i < 300; i++) for (String t : inputs) row(pu, t, false);
        long worst = 0, sumNs = 0; int cnt = 0;
        for (int i = 0; i < 20; i++) for (String t : inputs) {
            long s0 = System.nanoTime();
            row(pu, t, false);
            long dt = System.nanoTime() - s0;
            sumNs += dt; cnt++;
            if (dt > worst) worst = dt;
        }
        double avg = sumNs / 1e6 / cnt, mx = worst / 1e6;
        System.out.printf("qator (predict+tiklash+emoji): o'rtacha %.3f ms, maksimum %.3f ms, %d qator tekshirildi%n", avg, mx, rows);
        expect(avg < 2, "qator o'rtacha < 2 ms: " + avg);
        expect(mx < 10, "qator maksimum < 10 ms: " + mx);

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }

    static int countNonNull(String[] s) { int n = 0; for (String x : s) if (x != null) n++; return n; }
}
