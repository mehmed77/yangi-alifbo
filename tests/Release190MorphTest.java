package uz.yangialifbo.keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * 1.9.0 yakuniy (tester): F1 MorphFix integratsiyasi.
 *  1. Suggester.find o'zgarishi (faqat lowerBound o'rni) — ESKI algoritm nusxasi bilan butun lug'at bo'yicha, 4 til:
 *     contains/freq/form har so'z va uning variantlari (bosh harf, KATTA, apostrof turlari, ё, ±1 harf);
 *     hasPrefixFreq/nextLetters — mustaqil (String[] + binarySearch) hisob bilan; subset(20).
 *  2. Predictor oqimida MorphFix o'rni: tiklash → lug'at tuzatishi → bo'linish → MorphFix (takrorsiz, bo'sh o'rinlarda).
 *  3. WordAtCursor (söz ustida tuzatiş) va DiffMarks belgilari MorphFix taklifida.
 *  4. Shaxsiy so'z (o'rgatilgan so'z tuzatilmaydi), yashirilgan, blocklist (o'zak qo'pol: aniq shakl, k/g almashinuvi, -moq fe'l).
 *  5. Inkognito (usePersonal=false) — hech narsa o'rganilmaydi; AlifboIME manbasida parol maydonida predict chaqirilmaydi.
 *  6. Boshqa tillar paketida MorphFix ro'yxati bo'sh. 7. predict tezligi (MorphFix yo'li).
 *   java ... Release190MorphTest <assets> <java manba papkasi>
 */
public class Release190MorphTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }
    static void note(String msg) { System.out.println("  kuzatuv: " + msg); }

    static LanguagePack load(final File assets, Lang lang) {
        return LanguagePack.load(lang, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
    }

    static Predictor predictor(LanguagePack pk) {
        Predictor p = new Predictor();
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        return p;
    }

    // ---------- 1. Suggester: eski find nusxasi (1.8.0 gacha) ----------
    static char[] D; static int[] S, F; static int N;

    static void grab(Suggester s) throws Exception {
        D = (char[]) get(s, "data"); S = (int[]) get(s, "start"); F = (int[]) get(s, "freq"); N = (Integer) get(s, "count");
    }
    static Object get(Object o, String name) throws Exception { Field f = Suggester.class.getDeclaredField(name); f.setAccessible(true); return f.get(o); }

    /** Eski comparePrefix — har belgi norm() orqali (tezkor yo'lsiz). */
    static int oldCmp(int i, String p) {
        int a = S[i], len = S[i + 1] - a;
        for (int k = 0; k < p.length(); k++) {
            if (k >= len) return -1;
            char x = Suggester.norm(D[a + k]), y = p.charAt(k);
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }
    static int oldLower(String key) {
        int lo = 0, hi = N;
        while (lo < hi) { int mid = (lo + hi) >>> 1; if (oldCmp(mid, key) < 0) lo = mid + 1; else hi = mid; }
        return lo;
    }
    /** Eski find: lowerBound dan boshlab bosh mos kelguncha aylanadi, uzunligi teng birinchisi. */
    static int oldFind(String key) {
        if (key == null || key.isEmpty() || N == 0) return -1;
        for (int i = oldLower(key); i < N && oldCmp(i, key) == 0; i++) if (S[i + 1] - S[i] == key.length()) return i;
        return -1;
    }
    static String word(int i) { return new String(D, S[i], S[i + 1] - S[i]); }
    static String normKey(int i) { StringBuilder b = new StringBuilder(); for (int k = S[i]; k < S[i + 1]; k++) b.append(Suggester.norm(D[k])); return b.toString(); }

    static int findBad, findChecked;
    static void cmpFind(Suggester s, String key, String lang) {
        findChecked++;
        int o = oldFind(key);
        boolean c = s.contains(key);
        int f = s.freq(key);
        String form = s.form(key);
        boolean ok = c == (o >= 0) && f == (o < 0 ? -1 : F[o]) && (o < 0 ? form == null : word(o).equals(form));
        if (!ok) { findBad++; if (findBad <= 5) System.out.println("  find farqi " + lang + ": «" + key + "» eski=" + (o < 0 ? "-" : word(o) + "/" + F[o]) + " yangi=" + form + "/" + f); }
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        File src = new File(a.length > 1 ? a[1] : "app/src/main/java/uz/yangialifbo/keyboard");
        Random rnd = new Random(190);

        // ===== 1. Suggester.find / hasPrefixFreq / nextLetters / subset — 4 til, butun lug'at =====
        String[] apos = {"ʻ", "ʼ", "’", "‘", "`"};
        for (Lang l : Lang.ALL) {
            Suggester s;
            try (InputStream in = new FileInputStream(new File(assets, l.words))) { s = Suggester.load(in); }
            grab(s);
            findBad = 0; findChecked = 0;
            for (int i = 0; i < N; i++) {
                String w = word(i), k = normKey(i);
                cmpFind(s, k, l.id);
                if (!w.equals(k)) cmpFind(s, w, l.id);                                   // xom ko'rinish (Toşkent, ещё)
                cmpFind(s, Character.toUpperCase(k.charAt(0)) + k.substring(1), l.id);   // bosh harf
                cmpFind(s, k.toUpperCase(Locale.ROOT), l.id);                            // KATTA
                if (k.length() > 1) cmpFind(s, k.substring(0, k.length() - 1), l.id);    // bitta kam (davom/so'z boshi)
                cmpFind(s, k + k.charAt(k.length() - 1), l.id);                          // bitta ortiq
                cmpFind(s, k + "a", l.id);
                if (k.indexOf('\'') >= 0) for (String ap : apos) cmpFind(s, k.replace("'", ap), l.id);
                if (k.indexOf('е') >= 0) cmpFind(s, k.replace('е', 'ё'), l.id);
            }
            cmpFind(s, "", l.id); cmpFind(s, "'", l.id); cmpFind(s, "zzzzzzzz", l.id); cmpFind(s, "яяяяяя", l.id);
            expect(findBad == 0, l.id + ": Suggester.find (contains/freq/form) eski algoritm bilan bir xil — " + findChecked + " so'rov, " + findBad + " farq");

            // mustaqil hisob: norm kalitlar massivi + String.compareTo bilan binarySearch (Suggester kodisiz)
            String[] keys = new String[N];
            for (int i = 0; i < N; i++) keys[i] = normKey(i);
            int pfBad = 0, nlBad = 0, probes = 0;
            for (int t = 0; t < 20000; t++) {
                String k = keys[rnd.nextInt(N)];
                int len = 1 + rnd.nextInt(Math.min(k.length(), 8));
                String p = k.substring(0, Math.min(len, k.length()));
                if (t % 5 == 0) p = p + l.alphabet.charAt(rnd.nextInt(l.alphabet.length()));   // ko'pincha yo'q bosh
                int mf = t % 3 == 0 ? 0 : t % 3 == 1 ? 1 : 20;
                int lo = Arrays.binarySearch(keys, p);
                if (lo < 0) lo = -lo - 1;
                boolean has = false;
                StringBuilder nl = new StringBuilder();
                for (int i = lo; i < N && keys[i].startsWith(p); i++) {
                    if (F[i] < mf) continue;
                    has = true;
                    if (keys[i].length() > p.length() && nl.indexOf(String.valueOf(keys[i].charAt(p.length()))) < 0) nl.append(keys[i].charAt(p.length()));
                }
                probes++;
                if (s.hasPrefixFreq(p, mf) != has) { pfBad++; if (pfBad <= 3) System.out.println("  hasPrefixFreq farqi " + l.id + ": " + p + " " + mf); }
                if (!s.nextLetters(p, mf).equals(nl.toString())) { nlBad++; if (nlBad <= 3) System.out.println("  nextLetters farqi " + l.id + ": " + p + " " + mf + " «" + s.nextLetters(p, mf) + "» ≠ «" + nl + "»"); }
            }
            expect(pfBad == 0 && nlBad == 0, l.id + ": hasPrefixFreq/nextLetters mustaqil hisob bilan bir xil (" + probes + " bosh; " + pfBad + "/" + nlBad + " farq)");
            // subset(20): har f ≥ 20 so'z — o'sha chastota va ko'rinish, ortiqchasi yo'q
            Suggester sub = s.subset(MorphFix.MIN_STEM_F);
            int want = 0, subBad = 0;
            for (int i = 0; i < N; i++) {
                if (F[i] < MorphFix.MIN_STEM_F) { if (sub.contains(keys[i]) && s.freq(keys[i]) == F[i]) subBad++; continue; }
                want++;
                if (sub.freq(keys[i]) != F[i] || !word(i).equals(sub.form(keys[i]))) subBad++;
            }
            expect(sub.size() == want && subBad == 0 && sub.sorted(), l.id + ": subset(20) — " + sub.size() + "/" + want + " so'z, " + subBad + " farq");
        }

        // ===== 2. Predictor oqimi (haqiqiy uz paketi) =====
        LanguagePack pk = load(assets, Lang.UZ);
        Suggester dict = pk.dict;
        Predictor p = predictor(pk);
        // kalitlar: qo'shimchali (lug'atda, f ≥ 1) shakllarga 1-tahrir + ikki so'z yopishgan, ikkinchisida xato
        List<String> top = new ArrayList<>();
        grab(dict);
        for (int i = 0; i < N; i++) if (F[i] >= 50 && S[i + 1] - S[i] >= 3) top.add(normKey(i));
        List<String> inflected = new ArrayList<>();
        for (int i = 0; i < N; i++) {
            String k = normKey(i);
            if (F[i] >= 1 && k.length() >= 7 && k.equals(word(i)) && UzMorph.stem(k, new UzMorph.Dict() {
                @Override public int freq(String x) { return dict.freq(x); }
            }) != null) inflected.add(k);
        }
        List<String> probes = new ArrayList<>();
        for (int t = 0; t < 3000 && !inflected.isEmpty(); t++) {
            String c = MorphFixTest.corrupt(inflected.get(rnd.nextInt(inflected.size())), rnd, dict);
            if (c != null) probes.add(c);
        }
        for (int t = 0; t < 800; t++) {
            String w2 = MorphFixTest.corrupt(top.get(rnd.nextInt(top.size())) + "da", rnd, dict);
            if (w2 != null) probes.add(top.get(rnd.nextInt(top.size())) + w2);
        }
        int orderBad = 0, lostBad = 0, dupBad = 0, morphShown = 0, splitAndMorph = 0, restAndMorph = 0;
        int marksNone = 0, marksDelOnly = 0, marksOk = 0;
        List<String> morphKeys = new ArrayList<>();
        for (String k : probes) {
            Predictor.Context c = Predictor.context("men " + k);
            List<String> morph = new ArrayList<>();
            List<String> corr = p.corrections(c.prefix, 3, false, morph);
            List<String> rest = p.restorations(c, 3);
            String[] r = p.predict(c, 3);
            List<String> rk = new ArrayList<>();
            for (String x : r) rk.add(PersonalWords.key(x));
            if (new HashSet<String>(rk).size() != rk.size()) dupBad++;
            int firstMorph = -1;
            for (int i = 0; i < rk.size(); i++) if (morph.contains(rk.get(i)) && !corr.contains(rk.get(i)) && !rest.contains(rk.get(i))) { firstMorph = i; break; }
            if (!morph.isEmpty()) morphKeys.add(k);
            if (firstMorph >= 0) {
                morphShown++;
                boolean split = false;
                for (int i = firstMorph + 1; i < rk.size(); i++) {
                    String x = rk.get(i);
                    if (corr.contains(x) || rest.contains(x) || x.indexOf(' ') > 0) { orderBad++; if (orderBad <= 3) System.out.println("  tartib: " + k + " → " + rk + " morph=" + morph); break; }
                }
                for (String x : rk) if (x.indexOf(' ') > 0) split = true;
                if (split) splitAndMorph++;
                for (String x : rk) if (rest.contains(x)) { restAndMorph++; break; }
                // DiffMarks: MorphFix taklifida o'zgargan harflar belgilanadi (faqat o'chirish — NONE, dizayn bo'yicha)
                for (int i = firstMorph; i < r.length; i++) {
                    if (!morph.contains(rk.get(i))) continue;
                    int[] m = DiffMarks.marks(c.prefix, r[i], Lang.UZ);
                    boolean delOnly = r[i].length() == c.prefix.length() - 1;
                    if (m.length > 0 && m.length <= 2) marksOk++;
                    else if (delOnly) marksDelOnly++;
                    else { marksNone++; if (marksNone <= 3) System.out.println("  belgisiz: " + c.prefix + " → " + r[i] + " " + Arrays.toString(m)); }
                }
            }
            // MorphFix nomzodi to'liq bo'lmagan panelda yo'qolmasin
            for (String x : morph) if (!rk.contains(x) && rk.size() < 3) { lostBad++; if (lostBad <= 3) System.out.println("  yo'qoldi: " + k + " " + x + " → " + rk); }
        }
        expect(morphShown > 100, "MorphFix takliflari haqiqiy kalitlarda ko'rinadi (" + morphShown + " / " + probes.size() + ")");
        expect(orderBad == 0, "tartib: tiklash → lug'at tuzatishi → bo'linish → MorphFix (" + orderBad + " buzilish)");
        expect(dupBad == 0, "takliflarda takror yo'q (" + dupBad + ")");
        expect(lostBad == 0, "bo'sh o'rin bo'lsa MorphFix nomzodi tushib qolmaydi (" + lostBad + ")");
        expect(marksNone == 0, "DiffMarks: MorphFix taklifida 1–2 ta belgi (almashtirish/qo'shish/o'rin almashuvi) — "
                + marksOk + " bor, " + marksDelOnly + " faqat o'chirish (NONE, dizayn), " + marksNone + " belgisiz");
        System.out.println("  MorphFix ko'rindi " + morphShown + ", shu bilan birga bo'linish " + splitAndMorph + ", tiklash " + restAndMorph);
        // aniq misol: bo'linish va MorphFix birga — bo'linish oldin
        expect(DiffMarks.marks("kitobimdq", "kitobimda", Lang.UZ).length == 1 && DiffMarks.marks("kitobimdq", "kitobimda", Lang.UZ)[0] == 8,
                "DiffMarks kitobimdq → kitobimda: [8]");
        expect(DiffMarks.marks("Kitobimdq", "Kitobimda", Lang.UZ).length == 1, "DiffMarks gap boshida (Kitobimda): bitta belgi");
        expect(DiffMarks.marks("ketayotganmisn", "ketayotganmisan", Lang.UZ).length == 1, "DiffMarks qo'shilgan harf (ketayotganmisan): bitta belgi "
                + Arrays.toString(DiffMarks.marks("ketayotganmisn", "ketayotganmisan", Lang.UZ)));

        // ===== 3. WordAtCursor: kursor so'z ichida — MorphFix nomzodi butun so'z uchun =====
        String[][] wac = {{"men kitobim", "dq bor"}, {"men kitobimd", "q bor"}, {"men k", "itobimdq."}, {"Kitobimd", "q bor"}};
        for (String[] t : wac) {
            WordAtCursor rec = WordAtCursor.find(t[0], t[1]);
            expect(rec != null && rec.inside(), "WordAtCursor ichida: " + t[0] + "|" + t[1]);
            if (rec == null) continue;
            Predictor.Context c = Predictor.context(rec.contextText(t[0]));
            String[] r = p.predict(c, 3);
            String want = t[0].startsWith("K") ? "Kitobimda" : "kitobimda";
            expect(rec.word().equalsIgnoreCase("kitobimdq") && r.length > 0 && r[0].equals(want),
                    "söz ustida tuzatiş: " + t[0] + "|" + t[1] + " → o'rtada " + want + ": " + Arrays.toString(r));
            int[] m = r.length > 0 ? DiffMarks.marks(rec.word(), r[0], Lang.UZ) : new int[0];
            expect(m.length == 1 && m[0] == 8, "söz ustida: belgi rec.word() bo'yicha [8]: " + Arrays.toString(m));
        }
        // kursor oxirida, so'z hali yozilayotgan (tugallanadigan) — guard: MorphFix yo'q
        List<String> mm = new ArrayList<>();
        p.corrections("kitobimd", 3, false, mm);
        expect(mm.isEmpty(), "yozilayotgan kitobimd — MorphFix yo'q: " + mm);

        // ===== 4. Shaxsiy so'z, yashirilgan, blocklist =====
        Predictor pw = predictor(pk);
        pw.words.learn("kitobimdq", false);
        String[] r1 = pw.predict(Predictor.context("men kitobimdq"), 3);
        pw.words.learn("kitobimdq", false);
        String[] r2 = pw.predict(Predictor.context("men kitobimdq"), 3);
        expect(!Arrays.asList(r2).contains("kitobimda"), "o'rgatilgan (≥ MIN_COUNT) so'z MorphFix bilan tuzatilmaydi: " + Arrays.toString(r2));
        if (Arrays.asList(r1).contains("kitobimda")) note("bir marta yozilgan so'z (< MIN_COUNT) hali tuzatiladi — Corrector bilan bir xil qoida");
        // o'rgatilgan uzunroq so'z boshi yozilmoqda (kitobimdqx o'rgatilgan, kitobimdq yozildi) — tuzatish yo'q
        Predictor pw2 = predictor(pk);
        pw2.words.learn("kitobimdqxon", false); pw2.words.learn("kitobimdqxon", false);
        List<String> m2 = new ArrayList<>();
        List<String> c2 = pw2.corrections("kitobimdq", 3, false, m2);
        expect(m2.isEmpty() && c2.isEmpty(), "shaxsiy so'z davomi bor — MorphFix yo'q: " + c2 + " " + m2);
        // inkognito: usePersonal=false — shaxsiy ro'yxat ishlatilmaydi (o'rgatilgan so'z ham taklif oladi), hech narsa o'rganilmaydi
        int before = pw.words.size();
        pw.usePersonal = false;
        String[] r3 = pw.predict(Predictor.context("men kitobimdq"), 3);
        expect(pw.words.size() == before && pw.words.count("kitobimda") == 0, "predict (MorphFix) hech narsa o'rganmaydi");
        if (Arrays.asList(r3).contains("kitobimda"))
            note("inkognito (usePersonal=false): o'rgatilgan «kitobimdq» ham MorphFix taklifini oladi — shaxsiy ro'yxat o'qilmaydi (Corrector bilan bir xil)");
        pw.usePersonal = true;

        // Blocklist: lug'atdagi qo'pol so'zlar (f ≥ 20 — MorphFix o'zagi bo'la oladi) — aniq shakl, k→g/q→ğ, -moq fe'l o'zagi
        Blocklist bl = pk.block;
        List<String> rude = new ArrayList<>();
        for (int i = 0; i < N; i++) if (F[i] >= MorphFix.MIN_STEM_F && bl.isBlocked(normKey(i))) rude.add(normKey(i));
        List<String> rudeStems = new ArrayList<>();
        for (String w : rude) rudeStems.add(w.endsWith("moq") && w.length() > 5 ? w.substring(0, w.length() - 3) : w);
        String[] chains = {"imda", "ida", "lari", "larda", "ini", "imga", "ingiz", "imiz", "dagi", "lik", "di", "yapti", "gan", "ib"};
        int rawHits = 0, leaks = 0, gen = 0;
        Predictor pr = predictor(pk);
        Predictor praw = predictor(pk);
        praw.blockRude = false;
        for (String st : rudeStems) for (String ch : chains) {
            String[] forms = {st + ch, null};
            char last = st.charAt(st.length() - 1);
            if ("aeiouö".indexOf(ch.charAt(0)) >= 0 && (last == 'k' || last == 'q'))
                forms[1] = st.substring(0, st.length() - 1) + (last == 'k' ? 'g' : 'ğ') + ch;
            for (String f : forms) {
                if (f == null) continue;
                // oxirgi harfni qo'shni tugmaga almashtirish va oxiriga harf qo'shish — opechatka
                String[] typos = {f.substring(0, f.length() - 1) + (f.charAt(f.length() - 1) == 'a' ? 'q' : 'a'), f + "q"};
                for (String k : typos) {
                    if (dict.contains(k)) continue;
                    gen++;
                    List<String> mr = new ArrayList<>();
                    praw.corrections(k, 3, false, mr);
                    boolean rawStem = false;
                    for (String x : mr) if (x.startsWith(st.substring(0, st.length() - 1))) rawStem = true;
                    if (rawStem) rawHits++;
                    List<String> mb = new ArrayList<>();
                    pr.corrections(k, 3, false, mb);
                    for (String x : mb) if (rudeAny(x, bl, dict)) { leaks++; break; }
                    for (String x : pr.predict(Predictor.context("men " + k), 3)) if (rudeAny(PersonalWords.key(x), bl, dict) && !rudeAny(k, bl, dict)) { leaks++; break; }
                }
            }
        }
        System.out.println("  blocklist: " + rude.size() + " qo'pol so'z (f ≥ 20), " + gen + " opechatka, filtrsiz MorphFix shu o'zakni bergan " + rawHits);
        expect(leaks == 0, "MorphFix qo'pol o'zakli shaklni taklif qilmaydi (aniq, k/g, q/ğ, -moq) — " + leaks + " sizish");
        if (rawHits == 0) note("blocklist testi: haqiqiy lug'atda f ≥ 20 qo'pol so'z yo'q (lug'at tozalangan) — sun'iy blocklist bilan quyida");
        // Sun'iy blocklist (faqat test): oddiy so'zlarni "qo'pol" deb belgilab, MorphFix/rudeStem yo'llarini tekshirish.
        //   e kitob — aniq shakl, o'zak prefiksi to'g'ri; e yurak — k→g almashinuvi (yuragimda: bosh qism "yurag" lug'atda yo'q);
        //   e kelmoq — fe'l faqat -moq shaklida (kelyapsizmi: bosh qism "kel" — isBlocked("kel") yo'q)
        // k→g holati: lug'atdan avtomatik topiladi (f ≥ 20 o'zak …k, shakli …g+unli zanjir, MorphFix filtrsiz shu shaklni beradi)
        String[] kg = null;
        Predictor pf = predictor(pk);
        pf.blockRude = false;
        String[] vch = {"imda", "imizda", "ingizda", "imizdagi", "ingni", "ida", "ini", "imni"};
        search:
        for (int i = 0; i < N; i++) {
            String st = normKey(i);
            if (F[i] < 200 || st.length() < 4 || !st.endsWith("k") || !st.equals(word(i))) continue;
            for (String ch : vch) {
                String f = st.substring(0, st.length() - 1) + "g" + ch;
                if (dict.contains(f)) continue;
                String k = f.substring(0, f.length() - 1) + "q";
                if (dict.contains(k)) continue;
                List<String> m = new ArrayList<>();
                pf.corrections(k, 3, false, m);
                if (m.contains(f) && dict.freq(st.substring(0, st.length() - 1) + "g") < 0) { kg = new String[]{st, k, st.substring(0, st.length() - 1) + "g"}; break search; }
            }
        }
        expect(kg != null, "k→g sinov holati topildi");
        String[][] syn = kg == null ? new String[][]{{"kitob", "kitobimdq", "kitob"}, {"kelmoq", "kelyapsizmq", "kel"}}
                : new String[][]{{"kitob", "kitobimdq", "kitob"}, kg, {"kelmoq", "kelyapsizmq", "kel"}};
        for (String[] t : syn) {
            Blocklist sb = Blocklist.load(new java.io.ByteArrayInputStream(("e " + Blocklist.hash(t[0]) + "\n").getBytes("UTF-8")), Lang.UZ);
            Predictor ps = predictor(pk);
            ps.block = sb;
            Predictor p0 = predictor(pk);
            p0.block = sb;
            p0.blockRude = false;
            List<String> m0 = new ArrayList<>(), m1 = new ArrayList<>();
            p0.corrections(t[1], 3, false, m0);
            ps.corrections(t[1], 3, false, m1);
            boolean had = false, leak = false;
            for (String x : m0) if (x.startsWith(t[2])) had = true;
            for (String x : m1) if (x.startsWith(t[2])) leak = true;
            for (String x : ps.predict(Predictor.context("men " + t[1]), 3)) if (m0.contains(PersonalWords.key(x))) leak = true;
            expect(had, "sun'iy blocklist «" + t[0] + "»: filtrsiz MorphFix " + t[1] + " → " + m0 + " (sinov ma'noli)");
            expect(!leak, "sun'iy blocklist «" + t[0] + "»: MorphFix " + t[1] + " → qo'pol o'zakli shakl yo'q: " + m1);
        }

        // ===== 5. Parol/inkognito: AlifboIME manbasida predict faqat takliflar yoqiq maydonda =====
        String ime = new String(java.nio.file.Files.readAllBytes(new File(src, "AlifboIME.java").toPath()), "UTF-8");
        int gate = ime.indexOf("if (!suggestOn || !fieldSuggest || lp == null");
        int call = ime.indexOf("String[] s = predictor.predict(c, 3,");
        expect(gate > 0 && call > gate && ime.substring(gate, call).contains("candidates.setSuggestions(NONE);"),
                "AlifboIME: !fieldSuggest (parol) — predict (MorphFix) chaqirilmaydi");
        expect(ime.contains("boolean personalOn = prefs.getBoolean(Settings.LEARN, true) && !incognito;")
                && ime.contains("predictor.usePersonal = personalOn;"), "AlifboIME: inkognito — usePersonal=false");
        String mfSrc = new String(java.nio.file.Files.readAllBytes(new File(src, "MorphFix.java").toPath()), "UTF-8");
        expect(!mfSrc.contains("learn(") && !mfSrc.contains("PersonalWords") && !mfSrc.contains("java.io") && !mfSrc.contains("java.net"),
                "MorphFix: o'rganish/fayl/tarmoq chaqiruvi yo'q");

        // ===== 6. Boshqa tillar: MorphFix ro'yxati bo'sh =====
        for (Lang l : new Lang[]{Lang.UZ_CYRL, Lang.RU, Lang.EN}) {
            Predictor q = predictor(load(assets, l));
            int got = 0;
            for (int i = 0; i < 400 && i < morphKeys.size(); i++) {
                String k = l == Lang.EN ? morphKeys.get(i) : Transliterator.toCyrillic(morphKeys.get(i));
                List<String> m = new ArrayList<>();
                q.corrections(k, 3, false, m);
                if (!m.isEmpty()) got++;
            }
            expect(got == 0, l.id + ": MorphFix ro'yxati bo'sh (" + got + ")");
        }

        // ===== 7. Tezlik: predict, MorphFix ishlaydigan kalitlarda =====
        for (int w = 0; w < 3; w++) for (String k : morphKeys) p.predict(Predictor.context("men " + k), 3);
        double p95 = 1e9, avg = 1e9, max = 1e9;
        for (int pass = 0; pass < 3; pass++) {
            long[] ts = new long[morphKeys.size()];
            long sum = 0;
            for (int i = 0; i < ts.length; i++) {
                Predictor.Context c = Predictor.context("men " + morphKeys.get(i));
                long t0 = System.nanoTime();
                p.predict(c, 3);
                ts[i] = System.nanoTime() - t0;
                sum += ts[i];
            }
            Arrays.sort(ts);
            if (ts.length == 0) break;
            avg = Math.min(avg, sum / 1e6 / ts.length);
            p95 = Math.min(p95, ts[(int) (ts.length * 0.95)] / 1e6);
            max = Math.min(max, ts[ts.length - 1] / 1e6);
        }
        System.out.printf("  predict (MorphFix yo'li, %d kalit): o'rtacha %.3f ms, p95 %.3f ms, maks %.2f ms; eski telefon (×15) p95 ≈ %.1f ms%n",
                morphKeys.size(), avg, p95, max, p95 * 15);
        // solishtirish: o'sha kalitlar morphFix=false bilan (MorphFix ulushi)
        p.morphFix = false;
        double p95off = 1e9;
        for (int pass = 0; pass < 3 && !morphKeys.isEmpty(); pass++) {
            long[] ts = new long[morphKeys.size()];
            for (int i = 0; i < ts.length; i++) {
                Predictor.Context c = Predictor.context("men " + morphKeys.get(i));
                long t0 = System.nanoTime();
                p.predict(c, 3);
                ts[i] = System.nanoTime() - t0;
            }
            Arrays.sort(ts);
            p95off = Math.min(p95off, ts[(int) (ts.length * 0.95)] / 1e6);
        }
        p.morphFix = true;
        System.out.printf("  predict o'sha kalitlar, morphFix=false: p95 %.3f ms (MorphFix qo'shgani ≈ %.3f ms)%n", p95off, p95 - p95off);
        // 1.9.0 F1 tezlatma (2026-10-27): 1.1–2.1 → ~0.8 ms (JDK); TESTING.md — -Xint / C1 o'lchovlari (eski telefon taxmini)
        expect(p95 <= 1.0, String.format("predict p95 %.3f ≤ 1.0 ms (JDK)", p95));
        if (p95 * 15 > 10) note(String.format("eski telefonda (×15) predict p95 ≈ %.1f ms > 10 ms chegarasi", p95 * 15));

        System.out.println("Release190MorphTest: " + (total - fails) + "/" + total);
        if (fails > 0) System.exit(1);
    }

    /** Kalitning o'zagi qo'pol: lug'atdagi bosh qismi (≥ 2 harf) yoki uning k/q, -moq shakli blocklist'da. */
    static boolean rudeAny(String k, Blocklist bl, Suggester d) {
        if (bl.isBlocked(k)) return true;
        for (int i = 2; i < k.length(); i++) {
            String pf = k.substring(0, i);
            char last = pf.charAt(i - 1);
            String alt = last == 'g' ? pf.substring(0, i - 1) + "k" : last == 'ğ' ? pf.substring(0, i - 1) + "q" : null;
            for (String s : new String[]{pf, alt}) {
                if (s == null || (d.freq(s) < 0 && d.freq(s + "moq") < 0)) continue;
                if (bl.isBlocked(s) || bl.isBlocked(s + "moq")) return true;
            }
        }
        return false;
    }
}
