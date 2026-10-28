package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 2.0 F1 oflayn baholash: Tekşiriş (Proofreader) — run_tests.sh ga KIRMAYDI (korpus repoda yo'q, D-041).
 *
 *   A (sun'iy):  java ... ProofEval A <assets> <uzb_community_2017-sentences.txt> [gaplar=1000] [urug'lar=1,2,3] [misollar=0]
 *                Leipzig — faqat D-041 ajratilgan qismi (gap raqami % 25 == 0), kirill → yangi lotin (tutuq ʼ); + tests/data/chat_uz.txt.
 *                Har gapga 0–3 xato (~5% token), 13 tur (ulushlar — ROADMAP 2.0 F1; taxminiy, shuning uchun har tur alohida).
 *                Oltin — asl gap. Xato so'zlar: bosh harfli (ism, qisqartma) va raqamli so'zlar tanlanmaydi.
 *   B (linguist): java ... ProofEval B <assets> tests/data/proof_uz.tsv [dev|test]   — "xato<TAB>töğri" (teng — "qiyin to'g'ri")
 *                Qator xeshi bo'yicha dev 50% / test 50%; test — parametrlar muzlatilgandan keyin bir marta.
 *   C (haqiqiy):  java ... ProofEval C <assets> <matn.txt> <chiqish.tsv> [gaplar=1000] [belgilar=200]
 *                Oltinsiz: tasodifiy gaplar tekshiriladi, tasodifiy belgilar linguist ko'rishi uchun TSV ga yoziladi
 *                (gap, found, taklif, tur, baho — "+" to'g'ri / "-" yolg'on / "?" noaniq);
 *                java ... ProofEval Cscore <baholangan.tsv> — haqiqiy aniqlik har tur bo'yicha.
 *
 * O'lchovlar: toza matnda yolg'on belgi (har tur, % token); topish (masala xato oralig'ini kesadi), top-1 (fixes[0] qo'llansa
 * aynan oltin), top-3; shikastlangan matnda har tur aniqligi (masala biror xatoni kesadi); tezlik.
 */
public class ProofEval {
    static final String[] KIND = {"-", "TYPO", "MORPH", "RESTORE", "SPLIT", "JOIN", "PUNCT", "MIXED"};
    // Xato turlari (A) va ulushlari, %
    static final String[] ERR = {"qo'shni tugma", "harf tushishi", "qo'shaloq/ortiqcha", "o'rin almashuvi", "apostrofsiz/diakritikasiz",
            "fonetik x↔h q↔k", "qo'shimcha moslashuvi", "yopishgan so'z", "ajralgan qo'shimcha", "vergul", "defis N-yil", "savol -mi.",
            "gomoglif"};
    static final int[] SHARE = {20, 15, 8, 5, 15, 8, 5, 5, 4, 6, 3, 3, 3};
    static final int ADJ = 0, DEL = 1, DBL = 2, SWAP = 3, DIA = 4, PHON = 5, HARM = 6, GLUE = 7, DETACH = 8, COMMA = 9, HYPH = 10,
            QUEST = 11, HOMO = 12;
    static final String[] DETACH_SFX = {"ning", "ni", "ga", "da", "dan", "lar", "dagi", "larni", "larga", "larda"};

    static LanguagePack uz;
    static int show;
    static final String SHOW_KIND = System.getProperty("showkind", "");

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[1]);
        LanguagePack.Opener op = new LanguagePack.Opener() {
            @Override public InputStream open(String n) throws IOException { return new FileInputStream(new File(assets, n)); }
        };
        if (a[0].equals("Cscore")) { cscore(a[1]); return; }
        uz = LanguagePack.load(Lang.UZ, op);
        Proofreader.Source src = new Proofreader.PackSource(uz, LanguagePack.loadLight(Lang.EN, op), null, true);
        if (a[0].equals("A")) evalA(a, src);
        else if (a[0].equals("B")) evalB(a[2], a.length > 3 ? a[3] : "dev", src);
        else if (a[0].equals("C")) evalC(a[2], a[3], a.length > 4 ? Integer.parseInt(a[4]) : 1000, a.length > 5 ? Integer.parseInt(a[5]) : 200, src);
    }

    // ---------- statistika ----------
    static final class Stats {
        final String name;
        long tokens, cleanTokens;
        final long[] fp = new long[8];                       // toza matnda belgilar, tur bo'yicha
        final long[] n = new long[ERR.length], found = new long[ERR.length], top1 = new long[ERR.length], top3 = new long[ERR.length];
        final long[] issues = new long[8], hit = new long[8];  // shikastlangan matn: masalalar va xatoni kesganlari
        long dictN, dictFound, dictTop1, offN, offFound, offTop1;   // so'z opechatkalari: asl so'z lug'atda (f>0) / yo'q
        final List<Long> ms = new ArrayList<>();
        long words;
        String[] labels = ERR;
        Stats(String name) { this.name = name; }

        void add(Stats o) {
            tokens += o.tokens; cleanTokens += o.cleanTokens; words += o.words; ms.addAll(o.ms);
            for (int i = 0; i < 8; i++) { fp[i] += o.fp[i]; issues[i] += o.issues[i]; hit[i] += o.hit[i]; }
            for (int i = 0; i < ERR.length; i++) { n[i] += o.n[i]; found[i] += o.found[i]; top1[i] += o.top1[i]; top3[i] += o.top3[i]; }
            dictN += o.dictN; dictFound += o.dictFound; dictTop1 += o.dictTop1; offN += o.offN; offFound += o.offFound; offTop1 += o.offTop1;
        }

        void print() {
            System.out.println("\n### " + name);
            long fpAll = 0;
            for (int k = 1; k < 8; k++) fpAll += fp[k];
            System.out.printf("toza matn: %d token, yolg'on belgi jami %d = %.2f%%%n", cleanTokens, fpAll, pct(fpAll, cleanTokens));
            StringBuilder sb = new StringBuilder("  tur bo'yicha:");
            for (int k = 1; k < 8; k++) sb.append(String.format(Locale.ROOT, " %s %.2f%%", KIND[k], pct(fp[k], cleanTokens)));
            System.out.println(sb);
            long N = 0, F = 0, T1 = 0, T3 = 0;
            System.out.println("| Xato turi | n | topildi | top-1 (topilganlardan) | top-3 |");
            System.out.println("|---|---|---|---|---|");
            for (int i = 0; i < ERR.length; i++) {
                if (n[i] == 0) continue;
                N += n[i]; F += found[i]; T1 += top1[i]; T3 += top3[i];
                System.out.printf(Locale.ROOT, "| %s | %d | %.1f%% | %.1f%% | %.1f%% |%n", labels[i], n[i], pct(found[i], n[i]), pct(top1[i], found[i]), pct(top3[i], found[i]));
            }
            System.out.printf(Locale.ROOT, "| **jami** | %d | **%.1f%%** | **%.1f%%** | %.1f%% |%n", N, pct(F, N), pct(T1, F), pct(T3, F));
            System.out.printf(Locale.ROOT, "so'z opechatkasi (qo'shni/tushish/qo'shaloq/o'rin): asl so'z lug'atda %d — topildi %.1f%%, top-1 %.1f%%; lug'atda yo'q %d — topildi %.1f%%, top-1 %.1f%%%n",
                    dictN, pct(dictFound, dictN), pct(dictTop1, dictFound), offN, pct(offFound, offN), pct(offTop1, offFound));
            sb = new StringBuilder("aniqlik (shikastlangan matn, masala xatoni kesadi):");
            for (int k = 1; k < 8; k++) if (issues[k] > 0) sb.append(String.format(Locale.ROOT, " %s %.1f%% (%d)", KIND[k], pct(hit[k], issues[k]), issues[k]));
            System.out.println(sb);
            if (!ms.isEmpty()) {
                List<Long> s = new ArrayList<>(ms);
                Collections.sort(s);
                long sum = 0;
                for (long v : s) sum += v;
                System.out.printf(Locale.ROOT, "tezlik: %d so'z / %d bo'lak — 1000 so'zga o'rtacha %.1f ms (bo'lak p95 %d ms)%n",
                        words, s.size(), sum * 1000.0 / Math.max(1, words), s.get((int) Math.ceil(s.size() * 0.95) - 1));
            }
        }
    }

    static double pct(long a, long b) { return b == 0 ? 0 : 100.0 * a / b; }

    // ---------- A: sun'iy xatolar ----------
    static void evalA(String[] a, Proofreader.Source src) throws IOException {
        int want = a.length > 3 ? Integer.parseInt(a[3]) : 1000;
        String[] seeds = (a.length > 4 ? a[4] : "1,2,3").split(",");
        show = a.length > 5 ? Integer.parseInt(a[5]) : 0;
        // tajriba tugmalari: -Dmorph.last=N, -Doff=MORPH,SPLIT, -Dshowkind=TYPO (shikastlangan matndagi shu tur masalalari)
        Proofreader.PackSource.MORPH_LAST = Integer.getInteger("morph.last", Proofreader.PackSource.MORPH_LAST);
        if (System.getProperty("off") != null) for (String k : System.getProperty("off").split(","))
            Proofreader.KIND_ON[java.util.Arrays.asList(KIND).indexOf(k)] = false;
        List<String> pool = leipzig(a[2]);
        File root = new File(a[1]).getAbsoluteFile().getParentFile().getParentFile().getParentFile().getParentFile();
        List<String> chat = java.nio.file.Files.readAllLines(new File(root, "tests/data/chat_uz.txt").toPath(), java.nio.charset.StandardCharsets.UTF_8);
        System.out.printf("havza (Leipzig ajratilgan qismi): %d gap; chat: %d gap%n", pool.size(), chat.size());
        Stats all = new Stats("Leipzig JAMI (" + seeds.length + " urug' × " + want + " gap)");
        for (String sd : seeds) {
            long seed = Long.parseLong(sd.trim());
            List<String> sample = new ArrayList<>(pool);
            Collections.shuffle(sample, new Random(seed));
            sample = new ArrayList<>(sample.subList(0, Math.min(want, sample.size())));
            for (int i = 0; i < sample.size(); i++) sample.set(i, official(sample.get(i), src));
            System.out.println("oltin: tartib son defisi rasmiy imloga keltirildi — jami " + hyphenFixed + " joy");
            Stats st = new Stats("Leipzig, urug' " + sd);
            run(sample, new Random(seed * 7919), src, st);
            st.print();
            all.add(st);
        }
        all.print();
        Stats ch = new Stats("chat_uz.txt (200 gap, urug' 1)");
        run(chat, new Random(1), src, ch);
        ch.print();
    }

    /** D-041: gap raqami % 25 == 0, 30–300 belgi, o'zbek kirill (ўқғҳ bor, щ/ы/lotin yo'q) → yangi lotin (tutuq ʼ). */
    static List<String> leipzig(String path) throws IOException {
        List<String> pool = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int num;
                try { num = Integer.parseInt(line.substring(0, tab)); } catch (NumberFormatException e) { continue; }
                if (num % 25 != 0) continue;
                String s = line.substring(tab + 1);
                if (s.length() < 30 || s.length() > 300) continue;
                boolean uzc = false, bad = false;
                for (int i = 0; i < s.length(); i++) {
                    char c = Character.toLowerCase(s.charAt(i));
                    if ("ўқғҳ".indexOf(c) >= 0) uzc = true;
                    if (c == 'щ' || c == 'ы' || (c >= 'a' && c <= 'z')) { bad = true; break; }
                }
                if (uzc && !bad) pool.add(Transliterator.convert(s, true));
            }
        }
        return pool;
    }

    static int hyphenFixed;

    /**
     * Oltin rasmiy imloga keltiriladi: arab raqamli tartib son defisi ("2009 yil" → "2009-yil", D-052 / linguist P3 — korpusdagi
     * defissiz yozuv gazeta odati, qoida emas). Qoida — PunctHints jadvali (deterministik), boshqa hech narsa o'zgarmaydi.
     */
    static String official(String g, Proofreader.Source src) {
        boolean[] saved = Proofreader.KIND_ON.clone();
        java.util.Arrays.fill(Proofreader.KIND_ON, false);
        Proofreader.KIND_ON[Proofreader.PUNCT] = true;
        List<Proofreader.Issue> l = Proofreader.check(g, src, null);
        System.arraycopy(saved, 0, Proofreader.KIND_ON, 0, saved.length);
        StringBuilder sb = new StringBuilder(g);
        for (int i = l.size() - 1; i >= 0; i--) {
            Proofreader.Issue it = l.get(i);
            if (it.found.indexOf(' ') > 0 && it.fixes[0].indexOf('-') > 0 && Character.isDigit(it.found.charAt(0))) {
                sb.replace(it.start, it.end, it.fixes[0]);
                hyphenFixed++;
            }
        }
        return sb.toString();
    }

    /** Bitta xato: asl matndagi [s, e) → repl (shikastlangan); oltin — asl bo'lak. */
    static final class Site {
        final int type, s, e;
        final String repl;
        boolean dictWord;
        int ds, de;                  // shikastlangan matndagi o'rni
        Site(int type, int s, int e, String repl) { this.type = type; this.s = s; this.e = e; this.repl = repl; }
    }

    static void run(List<String> sents, Random rnd, Proofreader.Source src, Stats st) {
        int shown = 0;
        // tezlik: ~1000 so'zli bo'laklar (shikastlangan gaplar ketma-ket)
        StringBuilder chunk = new StringBuilder();
        int chunkWords = 0;
        for (String gold : sents) {
            // toza nusxa — yolg'on belgilar
            List<Proofreader.Issue> clean = Proofreader.check(gold, src, null);
            int toks = SpellLogic.tokens(gold).length;
            st.cleanTokens += toks;
            for (Proofreader.Issue i : clean) st.fp[i.kind]++;
            if (show > 0 && shown < show && !clean.isEmpty()) { System.out.println("  [toza] " + gold + "\n     → " + clean); shown++; }
            // shikastlash
            List<Site> sites = damage(gold, rnd, toks);
            StringBuilder d = new StringBuilder();
            int prev = 0;
            for (Site x : sites) {
                d.append(gold, prev, x.s);
                x.ds = d.length();
                d.append(x.repl);
                x.de = d.length();
                prev = x.e;
            }
            d.append(gold, prev, gold.length());
            String dt = d.toString();
            st.tokens += SpellLogic.tokens(dt).length;
            chunk.append(dt).append(' ');
            chunkWords += toks;
            if (chunkWords >= 1000) { timeChunk(chunk.toString(), chunkWords, src, st); chunk.setLength(0); chunkWords = 0; }
            List<Proofreader.Issue> got = Proofreader.check(dt, src, null);
            for (Proofreader.Issue i : got) {
                st.issues[i.kind]++;
                boolean hit = false;
                for (Site x : sites) if (i.start < Math.max(x.de, x.ds + 1) && x.ds < i.end) { st.hit[i.kind]++; hit = true; break; }
                if (KIND[i.kind].equals(SHOW_KIND)) System.out.println("  [" + KIND[i.kind] + (hit ? " +" : " -") + "] " + i);
            }
            for (Site x : sites) {
                st.n[x.type]++;
                boolean typo = x.type <= SWAP;
                if (typo) { if (x.dictWord) st.dictN++; else st.offN++; }
                String fixed = dt.substring(0, x.ds) + gold.substring(x.s, x.e) + dt.substring(x.de);
                for (Proofreader.Issue i : got) {
                    if (!(i.start < Math.max(x.de, x.ds + 1) && x.ds < i.end)) continue;
                    st.found[x.type]++;
                    if (typo) { if (x.dictWord) st.dictFound++; else st.offFound++; }
                    for (int k = 0; k < i.fixes.length; k++) {
                        String ap = dt.substring(0, i.start) + i.fixes[k] + dt.substring(i.end);
                        if (!ap.equals(fixed)) continue;
                        if (k == 0) { st.top1[x.type]++; if (typo) { if (x.dictWord) st.dictTop1++; else st.offTop1++; } }
                        st.top3[x.type]++;
                        break;
                    }
                    break;
                }
            }
        }
        if (chunkWords >= 300) timeChunk(chunk.toString(), chunkWords, src, st);
    }

    static void timeChunk(String text, int words, Proofreader.Source src, Stats st) {
        long t0 = System.nanoTime();
        Proofreader.check(text, src, null);
        st.ms.add((System.nanoTime() - t0) / 1000000);
        st.words += words;
    }

    /** Gapga 0–3 xato (~5% token, ehtimoliy yaxlitlash); tur — ulush bo'yicha mavjud o'rinlar ichidan; xatolar ustma-ust/yonma-yon emas. */
    static List<Site> damage(String g, Random rnd, int toks) {
        List<Site> out = new ArrayList<>();
        double want = toks * 0.05;
        int k = (int) want + (rnd.nextDouble() < want - (int) want ? 1 : 0);
        k = Math.min(3, k);
        List<List<Site>> cand = new ArrayList<>();
        for (int t = 0; t < ERR.length; t++) cand.add(sites(g, t, rnd));
        for (int tries = 0; out.size() < k && tries < 20; tries++) {
            int tot = 0;
            for (int t = 0; t < ERR.length; t++) if (!cand.get(t).isEmpty()) tot += SHARE[t];
            if (tot == 0) break;
            int r = rnd.nextInt(tot), t = 0;
            for (; t < ERR.length; t++) { if (cand.get(t).isEmpty()) continue; r -= SHARE[t]; if (r < 0) break; }
            List<Site> c = cand.get(t);
            Site x = c.remove(rnd.nextInt(c.size()));
            boolean free = true;
            for (Site o : out) if (x.s <= o.e && o.s <= x.e) free = false;     // yonma-yon ham emas (kamida 1 belgi)
            if (free) out.add(x);
        }
        Collections.sort(out, new java.util.Comparator<Site>() {
            @Override public int compare(Site p, Site q) { return p.s - q.s; }
        });
        return out;
    }

    static boolean apos(char c) { return Engine.isApostrophe(c); }

    /** So'zlar: [boshi, oxiri] — harf va so'z ichidagi apostrof. */
    static List<int[]> words(String t) {
        List<int[]> out = new ArrayList<>();
        int i = 0, n = t.length();
        while (i < n) {
            if (!Character.isLetter(t.charAt(i)) || apos(t.charAt(i))) { i++; continue; }
            int s = i;
            while (i < n && ((Character.isLetter(t.charAt(i)) && !apos(t.charAt(i)))
                    || (apos(t.charAt(i)) && i + 1 < n && Character.isLetter(t.charAt(i + 1))))) i++;
            out.add(new int[]{s, i});
        }
        return out;
    }

    /** Xato qilinadigan oddiy so'z: ≥ 3 harf, kichik harfli, oldi-orqasida raqam/defis yo'q. */
    static boolean plain(String g, int s, int e) {
        if (e - s < 3) return false;
        for (int i = s; i < e; i++) if (Character.isUpperCase(g.charAt(i))) return false;
        char b = s > 0 ? g.charAt(s - 1) : ' ', f = e < g.length() ? g.charAt(e) : ' ';
        return !(Character.isDigit(b) || Character.isDigit(f) || b == '-' || f == '-');
    }

    static final Corrector CORR = new Corrector(Lang.UZ);
    static final String ALPHA = "abcdefghijklmnopqrstuvxyzöğşç";

    static List<Site> sites(String g, int type, Random rnd) {
        List<Site> out = new ArrayList<>();
        List<int[]> ws = words(g);
        switch (type) {
            case COMMA: {
                Matcher m = Pattern.compile(", (lekin|ammo|biroq|çunki|balki)\\b").matcher(g);
                while (m.find()) out.add(new Site(type, m.start(), m.end(), " " + m.group(1)));
                return out;
            }
            case HYPH: {
                Matcher m = Pattern.compile("(?<=^|\\s)(?<!\\d\\s)(\\d{1,4})-(yil|sinf|kurs|asr|modda|band|yanvar|fevral|mart|aprel|may|iyun|iyul|avgust|sentabr|sentyabr|oktabr|oktyabr|noyabr|dekabr)").matcher(g);
                while (m.find()) out.add(new Site(type, m.start(), m.end(), m.group(1) + " " + m.group(2)));
                return out;
            }
            case QUEST: {
                Matcher m = Pattern.compile("[a-zöğşç'ʼ]{3,}mi\\?").matcher(g);
                while (m.find()) out.add(new Site(type, m.start(), m.end(), g.substring(m.start(), m.end() - 1) + "."));
                return out;
            }
            case GLUE: {
                for (int i = 0; i + 1 < ws.size(); i++) {
                    int[] p = ws.get(i), q = ws.get(i + 1);
                    if (q[0] != p[1] + 1 || g.charAt(p[1]) != ' ' || !plain(g, p[0], p[1]) || !plain(g, q[0], q[1])) continue;
                    out.add(new Site(type, p[0], q[1], g.substring(p[0], p[1]) + g.substring(q[0], q[1])));
                }
                return out;
            }
        }
        for (int[] w : ws) {
            if (!plain(g, w[0], w[1])) continue;
            String x = g.substring(w[0], w[1]);
            String r = mutate(x, type, rnd);
            if (r == null || r.equals(x)) continue;
            Site s = new Site(type, w[0], w[1], r);
            s.dictWord = uz.dict.freq(Lang.UZ.canonical(PersonalWords.key(x))) > 0;
            out.add(s);
        }
        return out;
    }

    static String mutate(String x, int type, Random rnd) {
        int n = x.length();
        switch (type) {
            case ADJ: {
                for (int t = 0; t < 5; t++) {
                    int p = rnd.nextInt(n);
                    char c = x.charAt(p);
                    List<Character> nb = new ArrayList<>();
                    for (int i = 0; i < ALPHA.length(); i++) if (CORR.isAdjacent(c, ALPHA.charAt(i))) nb.add(ALPHA.charAt(i));
                    if (!nb.isEmpty()) return x.substring(0, p) + nb.get(rnd.nextInt(nb.size())) + x.substring(p + 1);
                }
                return null;
            }
            case DEL: { if (n < 4) return null; int p = rnd.nextInt(n); return apos(x.charAt(p)) ? null : x.substring(0, p) + x.substring(p + 1); }
            case DBL: {
                int p = rnd.nextInt(n);
                if (apos(x.charAt(p))) return null;
                return x.substring(0, p + 1) + x.charAt(p) + x.substring(p + 1);
            }
            case SWAP: {
                if (n < 4) return null;
                int p = rnd.nextInt(n - 1);
                if (x.charAt(p) == x.charAt(p + 1) || apos(x.charAt(p)) || apos(x.charAt(p + 1))) return null;
                return x.substring(0, p) + x.charAt(p + 1) + x.charAt(p) + x.substring(p + 2);
            }
            case DIA: {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < n; i++) {
                    char c = x.charAt(i);
                    if (c == 'ö') sb.append('o'); else if (c == 'ğ') sb.append('g'); else if (c == 'ş') sb.append('s'); else if (c == 'ç') sb.append('c');
                    else if (apos(c)) continue; else sb.append(c);
                }
                return sb.toString();
            }
            case PHON: {
                List<Integer> ps = new ArrayList<>();
                for (int i = 0; i < n; i++) if ("xhqk".indexOf(x.charAt(i)) >= 0) ps.add(i);
                if (ps.isEmpty()) return null;
                int p = ps.get(rnd.nextInt(ps.size()));
                char c = x.charAt(p), r = c == 'x' ? 'h' : c == 'h' ? 'x' : c == 'q' ? 'k' : 'q';
                return x.substring(0, p) + r + x.substring(p + 1);
            }
            case HARM: {
                if (n < 5) return null;
                if (x.endsWith("lik")) return x.substring(0, n - 1) + "q";
                if (x.endsWith("liq")) return x.substring(0, n - 1) + "k";
                if (x.endsWith("ga") && "aeiouöğ'ʼ".indexOf(x.charAt(n - 3)) < 0) return x.substring(0, n - 2) + (rnd.nextBoolean() ? "ka" : "qa");
                return null;
            }
            case DETACH: {
                for (String sfx : DETACH_SFX) {
                    if (!x.endsWith(sfx) || n - sfx.length() < 3) continue;
                    String stem = x.substring(0, n - sfx.length());
                    if (uz.dict.freq(Lang.UZ.canonical(PersonalWords.key(stem))) > 0) return stem + " " + sfx;
                }
                return null;
            }
            case HOMO: {
                List<Integer> ps = new ArrayList<>();
                for (int i = 0; i < n; i++) if ("aeo".indexOf(x.charAt(i)) >= 0) ps.add(i);
                if (ps.isEmpty()) return null;
                int p = ps.get(rnd.nextInt(ps.size()));
                char c = x.charAt(p);
                return x.substring(0, p) + (c == 'a' ? 'а' : c == 'e' ? 'е' : 'о') + x.substring(p + 1);
            }
        }
        return null;
    }

    // ---------- B: linguist qo'lda tuzgan ro'yxat ----------
    static void evalB(String path, String part, Proofreader.Source src) throws IOException {
        Stats st = new Stats("B: " + path + " (" + part + ")");
        st.labels = new String[ERR.length];
        java.util.Arrays.fill(st.labels, "barcha xatolar");
        long hardTok = 0, hardFlags = 0;
        int lines = 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(path), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                int tab = line.indexOf('\t');
                if (tab < 0) continue;
                boolean test = (line.hashCode() & 1) == 1;
                if (test != part.equals("test")) continue;
                String bad = line.substring(0, tab), gold = line.substring(tab + 1);
                lines++;
                List<Proofreader.Issue> got = Proofreader.check(bad, src, null);
                if (bad.equals(gold)) {                          // "qiyin to'g'ri" gap
                    hardTok += SpellLogic.tokens(bad).length;
                    hardFlags += got.size();
                    for (Proofreader.Issue i : got) System.out.println("  [qiyin to'g'ri] " + bad + " → " + i);
                    continue;
                }
                // xato oraliqlari: bo'sh joy bo'yicha bo'laklar LCS (bir gapda bir nechta xato)
                List<int[]> diffs = diff(bad, gold);
                st.tokens += SpellLogic.tokens(bad).length;
                for (Proofreader.Issue i : got) {
                    st.issues[i.kind]++;
                    for (int[] d : diffs) if (i.start < Math.max(d[1], d[0] + 1) && d[0] < i.end) { st.hit[i.kind]++; break; }
                }
                for (int[] d : diffs) {
                    st.n[0]++;
                    String fixed = bad.substring(0, d[0]) + gold.substring(d[2], d[3]) + bad.substring(d[1]);
                    for (Proofreader.Issue i : got) {
                        if (!(i.start < Math.max(d[1], d[0] + 1) && d[0] < i.end)) continue;
                        st.found[0]++;
                        for (int k = 0; k < i.fixes.length; k++)
                            if ((bad.substring(0, i.start) + i.fixes[k] + bad.substring(i.end)).equals(fixed)) {
                                if (k == 0) st.top1[0]++;
                                st.top3[0]++;
                                break;
                            }
                        break;
                    }
                }
            }
        }
        System.out.println(lines + " qator");
        st.print();
        System.out.printf(Locale.ROOT, "qiyin to'g'ri gaplar: %d token, belgi %d = %.2f%% (mezon ≤ 2%%)%n", hardTok, hardFlags, pct(hardFlags, hardTok));
    }

    /** bad va gold farqlari: {badS, badE, goldS, goldE} (bo'sh joy bilan ajratilgan bo'laklar LCS bo'yicha). */
    static List<int[]> diff(String bad, String gold) {
        List<int[]> a = chunks(bad), b = chunks(gold);
        int n = a.size(), m = b.size();
        int[][] L = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) for (int j = m - 1; j >= 0; j--)
            L[i][j] = eq(bad, a.get(i), gold, b.get(j)) ? L[i + 1][j + 1] + 1 : Math.max(L[i + 1][j], L[i][j + 1]);
        List<int[]> out = new ArrayList<>();
        int i = 0, j = 0;
        while (i < n || j < m) {
            if (i < n && j < m && eq(bad, a.get(i), gold, b.get(j))) { i++; j++; continue; }
            int i0 = i, j0 = j;
            while (i < n || j < m) {
                if (i < n && j < m && eq(bad, a.get(i), gold, b.get(j))) break;
                if (j >= m || (i < n && L[i + 1][j] >= L[i][j + 1])) i++; else j++;
            }
            int bs = i0 < n ? a.get(i0)[0] : bad.length(), be = i > i0 ? a.get(i - 1)[1] : bs;
            int gs = j0 < m ? b.get(j0)[0] : gold.length(), ge = j > j0 ? b.get(j - 1)[1] : gs;
            out.add(new int[]{bs, be, gs, ge});
        }
        return out;
    }

    static boolean eq(String x, int[] p, String y, int[] q) { return x.substring(p[0], p[1]).equals(y.substring(q[0], q[1])); }

    static List<int[]> chunks(String s) {
        List<int[]> out = new ArrayList<>();
        int i = 0, n = s.length();
        while (i < n) {
            if (Character.isWhitespace(s.charAt(i))) { i++; continue; }
            int st = i;
            while (i < n && !Character.isWhitespace(s.charAt(i))) i++;
            out.add(new int[]{st, i});
        }
        return out;
    }

    // ---------- C: haqiqiy shovqinli matn (oltinsiz) ----------
    static void evalC(String in, String outPath, int want, int marks, Proofreader.Source src) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String l : java.nio.file.Files.readAllLines(new File(in).toPath(), java.nio.charset.StandardCharsets.UTF_8))
            if (l.trim().length() >= 10) lines.add(l.trim());
        Collections.shuffle(lines, new Random(2026));
        lines = lines.subList(0, Math.min(want, lines.size()));
        List<String[]> flags = new ArrayList<>();
        long toks = 0;
        long[] perKind = new long[8];
        for (String l : lines) {
            toks += SpellLogic.tokens(l).length;
            for (Proofreader.Issue i : Proofreader.check(l, src, null)) {
                perKind[i.kind]++;
                flags.add(new String[]{l.replace('\t', ' '), i.found, i.fixes[0], KIND[i.kind], ""});
            }
        }
        System.out.printf(Locale.ROOT, "C: %d gap, %d token, %d belgi = %.2f / 100 token%n", lines.size(), toks, flags.size(), 100.0 * flags.size() / Math.max(1, toks));
        StringBuilder sb = new StringBuilder("  tur bo'yicha:");
        for (int k = 1; k < 8; k++) sb.append(' ').append(KIND[k]).append(' ').append(perKind[k]);
        System.out.println(sb);
        Collections.shuffle(flags, new Random(7));
        try (PrintWriter w = new PrintWriter(outPath, "UTF-8")) {
            w.println("# ProofEval C: linguist baholaydi — oxirgi ustun: + (to'g'ri belgi va taklif), - (yolg'on), ? (noaniq)");
            w.println("# gap\tfound\ttaklif\ttur\tbaho");
            for (int i = 0; i < Math.min(marks, flags.size()); i++) w.println(String.join("\t", flags.get(i)));
        }
        System.out.println("baholash uchun: " + outPath + " (" + Math.min(marks, flags.size()) + " belgi)");
    }

    static void cscore(String path) throws IOException {
        long[] plus = new long[8], minus = new long[8];
        for (String l : java.nio.file.Files.readAllLines(new File(path).toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
            if (l.startsWith("#")) continue;
            String[] f = l.split("\t", -1);
            if (f.length < 5) continue;
            int k = java.util.Arrays.asList(KIND).indexOf(f[3]);
            if (k < 1) continue;
            if (f[4].trim().equals("+")) plus[k]++; else if (f[4].trim().equals("-")) minus[k]++;
        }
        long P = 0, M = 0;
        for (int k = 1; k < 8; k++) {
            if (plus[k] + minus[k] == 0) continue;
            P += plus[k]; M += minus[k];
            System.out.printf(Locale.ROOT, "%s: aniqlik %.1f%% (%d/%d)%n", KIND[k], pct(plus[k], plus[k] + minus[k]), plus[k], plus[k] + minus[k]);
        }
        System.out.printf(Locale.ROOT, "JAMI haqiqiy aniqlik: %.1f%% (%d/%d) — mezon ≥ 70%%%n", pct(P, P + M), P, P + M);
    }
}
