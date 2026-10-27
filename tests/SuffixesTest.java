package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 1.6.0 F1: qo'shimchali shakllar — Suffixes (jadval, complete, wellFormed) va Predictor ulanishi (bo'sh o'rinlar, suffixGuard).
 *   java ... SuffixesTest <assets>
 */
public class SuffixesTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static InputStream text(String s) throws IOException { return new ByteArrayInputStream(s.getBytes("UTF-8")); }

    /** Kichik lug'at: "so'z:chastota ..." (Suggester tartibi — norm bo'yicha alifbo). */
    static Suggester dict(String spec) throws IOException {
        List<String> rows = new ArrayList<>();
        for (String t : spec.trim().split("\\s+")) { int c = t.lastIndexOf(':'); rows.add(t.substring(0, c) + "\t" + t.substring(c + 1)); }
        Collections.sort(rows);
        StringBuilder sb = new StringBuilder();
        for (String r : rows) sb.append(r).append('\n');
        return Suggester.load(text(sb.toString()));
    }

    static UzMorph.Dict md(final Suggester d) {
        return new UzMorph.Dict() { @Override public int freq(String k) { return d.freq(k); } };
    }

    static List<String> comp(Suffixes s, String spec, String key, int n) throws IOException {
        return s.complete(key, n, md(dict(spec)), null);
    }

    static LanguagePack load(final File assets, String id) {
        return LanguagePack.load(Lang.byId(id), opener(assets));
    }

    static LanguagePack.Opener opener(final File assets) {
        return new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
    }

    static Predictor fresh(LanguagePack pk) {
        Predictor p = new Predictor();
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        return p;
    }

    static List<String> pred(Predictor p, String t) { return Arrays.asList(p.predict(Predictor.context(t), 3)); }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        File table = new File(assets, LanguagePack.SUFFIXES_UZ);

        // 1. uz_suffixes.txt: sarlavha (manba sha256 = hozirgi uz_words.txt), 4 maydon, N|V, sanoq > 0, tartib, ≤ 3000, ≤ 40 KB
        List<String> lines = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(table), "UTF-8"))) {
            for (String l; (l = r.readLine()) != null; ) lines.add(l);
        }
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        byte[] words = java.nio.file.Files.readAllBytes(new File(assets, "uz_words.txt").toPath());
        StringBuilder hex = new StringBuilder();
        for (byte b : sha.digest(words)) hex.append(String.format("%02x", b));
        expect(!lines.isEmpty() && lines.get(0).startsWith("# manba: uz_words.txt sha256=" + hex),
                "sarlavha: manba sha256 hozirgi uz_words.txt bilan bir xil (tools/build_suffixes.py qayta ishga tushirilsin)");
        expect(lines.get(0).contains("TABLE_STEM_FREQ=" + Suffixes.TABLE_STEM_FREQ), "sarlavhadagi TABLE_STEM_FREQ = Suffixes.java");
        int rows = 0, bad = 0, unsorted = 0;
        String prev = null;
        for (String l : lines) {
            if (l.startsWith("#")) continue;
            rows++;
            String[] f = l.split("\t", -1);
            if (f.length != 4 || !(f[3].equals("N") || f[3].equals("V")) || Integer.parseInt(f[2]) <= 0
                    || !f[1].replace("+", "").equals(f[0])) { bad++; continue; }
            String k = f[0] + "\t" + f[3];
            if (prev != null) {
                String[] pp = prev.split("\t");
                int c = pp[0].compareTo(f[0]);
                if (c > 0 || (c == 0 && pp[1].compareTo(f[3]) >= 0)) unsorted++;
            }
            prev = k;
        }
        expect(bad == 0, "4 maydon, N|V, sanoq > 0, qismlar = zanjir: buzuq " + bad);
        expect(unsorted == 0, "zanjir, keyin tur bo'yicha qat'iy tartib (takrorsiz): " + unsorted);
        expect(rows > 300 && rows <= 3000, "qatorlar 300…3000: " + rows);
        expect(table.length() <= 40 * 1024, "hajm ≤ 40 KB: " + table.length());
        Suffixes sx;
        long best = Long.MAX_VALUE;
        Suffixes tmp = null;
        for (int k = 0; k < 5; k++) {
            long t0 = System.nanoTime();
            try (InputStream in = new FileInputStream(table)) { tmp = Suffixes.load(in); }
            best = Math.min(best, System.nanoTime() - t0);
        }
        sx = tmp;
        expect(sx.size() == rows, "load: hamma qator o'qildi " + sx.size() + "/" + rows);

        // 2. Har zanjir UzMorph qoidalaridan o'tadi (Python ↔ Java): qism mos to'plamda, ≤ 7 harf, ≤ 5 ta, ketma-ket attaches
        int badChain = 0;
        String badEx = "";
        for (int i = 0; i < sx.size(); i++) {
            String[] parts = sx.partsAt(i).split("\\+");
            Set<String> set = sx.verbAt(i) ? UzMorph.VERB : UzMorph.NOUN;
            boolean ok = parts.length <= 5;
            String label = "";      // UzMorph.chain belgisi: yopuvchi qo'shimchadan (ib, b, moqda) keyingisi "+x"
            for (int k = 0; k < parts.length && ok; k++) {
                ok = set.contains(parts[k]) && parts[k].length() <= 7
                        && (k == 0 || (UzMorph.attaches(parts[k - 1], parts[k]) && UzMorph.follows(label, parts[k])
                            && (sx.verbAt(i) || UzMorph.afterCase(parts[k - 1], parts[k]))));
                label = UzMorph.label(label, parts[k], sx.verbAt(i));
            }
            if (!ok) { badChain++; if (badEx.length() < 200) badEx += " " + sx.partsAt(i); }
        }
        expect(badChain == 0, "zanjirlar UzMorph qoidalarida: buzuq " + badChain + badEx);
        // Buzuq qatorlar o'tkaziladi, tartibsiz kirish qayta tartiblanadi
        Suffixes small = Suffixes.load(text("# izoh\nlar\tlar\t5\tN\nbuzuq\nda\td+b\t3\tN\nga\tga\t0\tN\nni\tni\tx\tN\nda\tda\t9\tN\nlar\tlar\t2\tQ\n"));
        expect(small.size() == 2 && small.chainAt(0).equals("da") && small.chainAt(1).equals("lar"),
                "buzuq qatorlar o'tkaziladi, tartiblanadi: " + small.size());

        // 3. universitet:50 → universitetlarimizd → universitetlarimizda
        List<String> r = comp(sx, "universitet:50", "universitetlarimizd", 3);
        expect(r.contains("universitetlarimizda"), "universitetlarimizd → " + r);
        // 4. olma:30 → olmas ∋ olmasi; olmai hech qachon; kitob:40 → kitobi bor, kitobsi yo'q
        r = comp(sx, "olma:30", "olmas", 5);
        expect(r.contains("olmasi"), "olmas → olmasi: " + r);
        r = comp(sx, "olma:30", "olma", 3000);
        expect(!r.contains("olmai") && !r.contains("olmaim"), "olma + i (undoshdan keyingi) yo'q");
        r = comp(sx, "kitob:40", "kitob", 3000);
        expect(r.contains("kitobi") && !r.contains("kitobsi") && !r.contains("kitobm"), "kitobi bor, kitobsi/kitobm yo'q");
        // 5. k→g, q→ğ: qişloq:40 → qişloğimizd → qişloğimizda; yurak:50 → yurag → yuragi; qişloq + imiz / qişloğ + lar yo'q
        r = comp(sx, "qişloq:40", "qişloğimizd", 3);
        expect(r.contains("qişloğimizda"), "qişloğimizd → " + r);
        r = comp(sx, "yurak:50", "yurag", 10);
        expect(r.contains("yuragi"), "yurag → yuragi: " + r);
        r = comp(sx, "qişloq:40", "qişloq", 3000);
        expect(r.contains("qişloqda") && !r.contains("qişloqimiz") && !r.contains("qişloqi"), "qişloq + unli — ğ bilan (qişloqi yo'q)");
        r = comp(sx, "qişloq:40", "qişloğ", 3000);
        expect(r.contains("qişloği") && !r.contains("qişloğlar") && !r.contains("qişloğda"), "qişloğ + undosh yo'q");
        // bir bo'g'inli yoki lug'atda -i bilan (huquqi) — almashmaydi
        r = comp(sx, "huquq:40 huquqi:5", "huquq", 3000);
        expect(r.contains("huquqimiz") || r.contains("huquqida"), "huquq + i (lug'atda huquqi) qoladi: " + r.size());
        // 6. Fe'l: yaratmoq:25 → yaratayotg → yaratayotgan
        r = comp(sx, "yaratmoq:25", "yaratayotg", 3);
        expect(r.contains("yaratayotgan"), "yaratayotg → " + r);
        // 7. 2 harfli o'zak: to (SHORT_VERB emas) — bo'sh; ol + moq lug'atda → olib ishlaydi
        r = comp(sx, "to:100 tomoq:50", "tomnid", 3);
        expect(r.isEmpty(), "to + mnid… — bo'sh: " + r);
        r = comp(sx, "olmoq:10", "olib", 3);
        expect(!r.isEmpty() && r.get(0).startsWith("olib"), "ol(moq) + ib… : " + r);
        expect(comp(sx, "ab:100", "abla", 3).isEmpty(), "2 harfli ot o'zagi yo'q");
        // 8. chegaralar
        expect(comp(sx, "kitob:" + (Suffixes.MIN_STEM_FREQ - 1), "kitobl", 3).isEmpty(), "o'zak f < MIN_STEM_FREQ → bo'sh");
        expect(comp(sx, "kitob:" + Suffixes.MIN_STEM_FREQ, "kitobl", 3).contains("kitoblar"), "o'zak f = MIN_STEM_FREQ → bor");
        expect(comp(sx, "ota:50", "ota", 3).isEmpty(), "kalit < 4 harf → bo'sh");
        String longStem = "aaaaaaaaaaaaaaaaaaaa";
        r = comp(sx, longStem + ":50", longStem + "l", 50);
        boolean shortOk = true;
        for (String w : r) if (w.length() > Suffixes.MAX_LEN) shortOk = false;
        expect(shortOk, "natija ≤ " + Suffixes.MAX_LEN + " harf");
        expect(comp(sx, "kitob:40", "kitob", 2).size() == 2, "n hurmat qilinadi");
        Set<String> ex = new HashSet<>(comp(sx, "kitob:40", "kitob", 2));
        r = sx.complete("kitob", 5, md(dict("kitob:40")), ex);
        boolean exOk = true;
        for (String w : r) if (ex.contains(w)) exOk = false;
        expect(exOk && r.size() == 5, "exclude hurmat qilinadi: " + r);
        r = comp(sx, "kitob:40 kitobi:30 kitoblar:30", "kitobl", 100);
        expect(new HashSet<>(r).size() == r.size(), "takror yo'q");
        boolean prefOk = true;
        for (String w : comp(sx, "universitet:50 universitetlar:30", "universitetla", 100))
            if (!w.startsWith("universitetla") || w.equals("universitetla")) prefOk = false;
        expect(prefOk, "hammasi kalit bilan boshlanadi va undan uzun");
        expect(sx.complete(null, 3, md(dict("a:1")), null).isEmpty() && sx.complete("kitob", 3, null, null).isEmpty()
                && sx.complete("kitob", 0, md(dict("kitob:40")), null).isEmpty(), "null / n=0 — bo'sh, istisno yo'q");
        // qo'shimchali uzun o'zak: telefonim + gi yo'q (qisqa o'zakdan "imgi" zanjir emas), telefonim + ga bor
        r = comp(sx, "telefon:30 telefonim:5", "telefonimg", 10);
        expect(r.contains("telefonimga") && !r.contains("telefonimgi"), "telefonimg → " + r);

        // 9. wellFormed (haqiqiy lug'at)
        LanguagePack uz = load(assets, "uz");
        UzMorph.Dict real = md(uz.dict);
        for (String w : new String[]{"jamiyati", "sudi", "saylovi"}) expect(Suffixes.wellFormed(w, real), "wellFormed: " + w);
        for (String w : new String[]{"builan", "ularniing", "majvud", "kitob", "bilan"}) expect(!Suffixes.wellFormed(w, real), "wellFormed emas: " + w);
        expect(!Suffixes.wellFormed(null, real) && !Suffixes.wellFormed("sudi", null), "null — false");
        // Yangi -moq o'zaklari bilan noto'g'ri zanjirlar (linguist 2026-10-27): a/di/ti/i + nisbat/-k yo'q, -k faqat di/ti/sa/mi dan keyin
        for (String w : new String[]{"kelan", "yozan", "boran", "keldin", "kelmak", "yozmak", "keltin"})
            expect(!Suffixes.wellFormed(w, real), "noto'g'ri zanjir — wellFormed emas: " + w);
        for (String w : new String[]{"kettik", "bormikin", "olmadimikin", "aytayaptiki", "qolay", "qilayapti", "çiqayapti",
                "birlaşaylik", "olibdiki", "bilibdiki", "oçibdimi", "öpib", "yuvyapman", "menikida", "yozmasak"})
            expect(Suffixes.wellFormed(w, real), "to'g'ri shakl — wellFormed: " + w);
        expect(!UzMorph.follows("a", "n") && !UzMorph.follows("di", "n") && !UzMorph.follows("ti", "n") && !UzMorph.follows("ma", "k")
                && UzMorph.follows("ti", "k") && UzMorph.follows("mi", "k") && UzMorph.follows("di", "ki") && !UzMorph.follows("a", "ki")
                && !UzMorph.follows("ki", "y") && UzMorph.follows("ki", "da") && UzMorph.follows("a", "y"), "follows: a/di/ti/i, -k, -ki");

        // 10. Predictor.corrections: to'g'ri tuzilgan so'z tuzatilmaydi; skelet va chastotali so'z opechatkasi qoladi
        expect(uz.suffixes != null && uz.suffixes.size() == rows, "LanguagePack uz: suffixes yuklandi");
        Predictor p = fresh(uz);
        expect(p.sfx == uz.suffixes, "Predictor.use → sfx");
        for (String w : new String[]{"jamiyati", "sudi", "saylovi"}) expect(p.corrections(w, 3).isEmpty(), "tuzatilmaydi: " + w + " " + p.corrections(w, 3));
        expect(p.corrections("xayotga", 3).contains("hayotga"), "xayotga → hayotga (skelet)");
        expect(p.corrections("builan", 3).contains("bilan"), "builan → bilan");
        expect(p.corrections("bizing", 3).contains("bizning"), "bizing → bizning (f ≥ SUFFIX_KEEP_FREQ)");
        Predictor pg = fresh(uz);
        pg.suffixGuard = false;
        expect(!pg.corrections("sudi", 3).isEmpty(), "suffixGuard=false — 1.5.2 kabi tuzatiladi: " + pg.corrections("sudi", 3));

        // 11. predict(): lug'at davomlari birinchi, yaratilgan shakllar faqat bo'sh o'rinlarda; contextRank — o'zgarmaydi
        expect(pred(p, "universitetlarimizd").contains("universitetlarimizda"), "predict universitetlarimizd: " + pred(p, "universitetlarimizd"));
        expect(pred(p, "Universitetlarimizd").contains("Universitetlarimizda"), "bosh harf: " + pred(p, "Universitetlarimizd"));
        // Fe'l zanjirlari: lug'atda o'zak+moq bor (tools/build_dict.py add_moq_verbs), ь+ю → bitta y (kompyuter)
        expect(pred(p, "bilmayapm").contains("bilmayapman"), "predict bilmayapm: " + pred(p, "bilmayapm"));
        expect(pred(p, "yozibd").contains("yozibdi"), "predict yozibd: " + pred(p, "yozibd"));
        expect(pred(p, "qaytayapm").contains("qaytayapman"), "predict qaytayapm: " + pred(p, "qaytayapm"));
        expect(pred(p, "kompyuterimd").contains("kompyuterimda"), "predict kompyuterimd: " + pred(p, "kompyuterimd"));
        // 2 harfli o'zaklar öl/öp/öç/oç (SHORT_VERB) va yuvmoq (extra_words_uz.txt); adaşd → adaşdin yo'q (di+n)
        expect(pred(p, "öpib").contains("öpibdi") && !pred(p, "öpib").contains("ötib"), "predict öpib: " + pred(p, "öpib"));
        expect(pred(p, "yuvyapm").contains("yuvyapman"), "predict yuvyapm: " + pred(p, "yuvyapm"));
        expect(!pred(p, "adaşd").contains("adaşdin"), "predict adaşd: " + pred(p, "adaşd"));
        // Faqat suffixComplete (suffixGuard ataylab tuzatishlarni olib tashlaydi — pastda alohida)
        Predictor p0 = fresh(uz), pa = fresh(uz);
        p0.sfx = null;
        pa.suffixGuard = false;
        Random rnd = new Random(7);
        List<String> prefixes = new ArrayList<>();
        int nonPrefix = 0, gained = 0;
        String npEx = "";
        for (int k = 0; k < 2000; k++) {
            String w = uz.dict.keyAt(rnd.nextInt(uz.dict.size()));
            if (w.length() < 5) continue;
            String pre = w.substring(0, 4 + rnd.nextInt(w.length() - 4));
            prefixes.add(pre);
            List<String> b = pred(p0, pre), n = pred(pa, pre);
            if (n.size() < b.size() || !n.subList(0, b.size()).equals(b)) { nonPrefix++; if (npEx.length() < 200) npEx += " " + pre + b + n; }
            if (n.size() > b.size()) gained++;
        }
        expect(nonPrefix == 0, "1.5.2 natijasi o'zgarmaydi, faqat bo'sh o'rinlar to'ldiriladi: " + nonPrefix + npEx);
        expect(gained > 0, "bo'sh o'rinlar to'ldirildi: " + gained);
        Predictor pr = fresh(uz), pr0 = fresh(uz);
        pr.contextRank = true; pr0.contextRank = true; pr0.sfx = null; pr.suffixGuard = false;
        int diff = 0;
        for (int k = 0; k < 300; k++) if (!pred(pr, prefixes.get(k)).equals(pred(pr0, prefixes.get(k)))) diff++;
        expect(diff == 0, "contextRank = true — natija o'zgarmaydi: " + diff);
        // suffixGuard yozilayotgan so'zda ham: to'g'ri tuzilgan prefiks (qizilli = qizil + li) tuzatilmaydi, lug'at davomi chiqadi
        int guardDiff = 0;
        for (int k = 0; k < 300; k++) if (!pred(p, prefixes.get(k)).equals(pred(pa, prefixes.get(k)))) guardDiff++;
        expect(guardDiff < 30, "suffixGuard faqat kam holatda o'zgartiradi (300 dan): " + guardDiff);
        expect(!pred(p, "qizilli").contains("qizilmi") && pred(pa, "qizilli").contains("qizilmi"),
                "qizilli: tuzatish (qizilmi) faqat suffixGuard=false da — " + pred(p, "qizilli") + " / " + pred(pa, "qizilli"));
        Predictor pc = fresh(uz);
        pc.suffixComplete = false;
        expect(!pred(pc, "universitetlarimizd").contains("universitetlarimizda"), "suffixComplete=false — yaratilmaydi");

        // 12. uzc/ru/en va yengil paket: suffixes yo'q (mavjud testlar o'zgarishsiz)
        for (String id : new String[]{"uzc", "ru", "en"}) {
            LanguagePack lp = load(assets, id);
            expect(lp.suffixes == null && fresh(lp).sfx == null, id + ": suffixes yo'q");
        }
        expect(LanguagePack.loadLight(Lang.UZ, opener(assets)).suffixes == null, "yengil paket (imlo) — suffixes yuklanmaydi");
        LanguagePack noFile = LanguagePack.load(Lang.UZ, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException {
                if (name.equals(LanguagePack.SUFFIXES_UZ)) throw new IOException("yo'q");
                return new FileInputStream(new File(assets, name));
            }
        });
        expect(noFile.suffixes == null && noFile.usable() && fresh(noFile).predict(Predictor.context("kito"), 3).length > 0,
                "uz_suffixes.txt yo'q — qolgani ishlaydi");

        // 13. Blocklist: qo'pol o'zak (faqat aniq shakl "e") bilan yaratilgan shakl ko'rsatilmaydi
        Predictor pb = new Predictor();
        pb.dict = dict("xyzab:50 kitob:40");
        pb.sfx = sx;
        pb.words = PersonalWords.inMemory();
        pb.phrases = PersonalPhrases.inMemory();
        expect(pred(pb, "xyzabl").contains("xyzablar"), "filtrsiz — yaratiladi: " + pred(pb, "xyzabl"));
        pb.block = Blocklist.load(text("e " + Blocklist.hash("xyzab") + "\n"));
        expect(!pred(pb, "xyzabl").contains("xyzablar") && pred(pb, "xyzabl").isEmpty(), "qo'pol o'zak — yo'q: " + pred(pb, "xyzabl"));
        expect(pred(pb, "kitobl").contains("kitoblar"), "boshqa o'zak — bor");
        pb.blockRude = false;
        expect(pred(pb, "xyzabl").contains("xyzablar"), "blockRude=false — bor");

        // 15. Qo'shimchalar tartibi (linguist, ROADMAP): ravishdoshga ot qo'shimchalari, sifatdoshga -li, -moqda ga kelishik yo'q
        expect(!UzMorph.follows("ib", "ni") && !UzMorph.follows("b", "ga") && !UzMorph.follows("ib", "ir")
                && UzMorph.follows("ib", "man") && UzMorph.follows("ib", "di") && UzMorph.follows("b", "mi"), "follows: ravishdosh");
        expect(!UzMorph.follows("+di", "m") && UzMorph.follows("+di", "lar") && UzMorph.follows("+mi", "siz")
                && !UzMorph.follows("+dir", "di"), "follows: ravishdosh + shaxs");
        expect(!UzMorph.follows("gan", "li") && !UzMorph.follows("yotgan", "li") && UzMorph.follows("yotgan", "lar")
                && UzMorph.follows("gan", "ni") && UzMorph.follows("gan", "lik"), "follows: sifatdosh");
        expect(!UzMorph.follows("moqda", "ni") && UzMorph.follows("moqda", "lar") && UzMorph.follows("kitob", "ni"), "follows: -moqda");
        // -moq lug'atda yo'q (fe'l dalili -di/-gan dan) va bor — natija bir xil
        for (String spec : new String[]{"olib:50 oldi:5 olgan:5", "olib:50 olmoq:10", "olib:50 olmoq:10 oldi:5"}) {
            r = comp(sx, spec, "olib", 3000);
            expect(!r.contains("olibni") && !r.contains("olibga") && !r.contains("olibi") && !r.contains("oliblar")
                    && !r.contains("olibir"), "olib + ot qo'shimchasi yo'q [" + spec + "]: " + r);
            expect(comp(sx, spec, "olibd", 10).contains("olibdi"), "olibd → olibdi [" + spec + "]: " + comp(sx, spec, "olibd", 10));
            expect(!comp(sx, spec, "olibn", 10).contains("olibni"), "olibn ↛ olibni [" + spec + "]");
            expect(comp(sx, spec, "olibm", 10).contains("olibman"), "olibm → olibman [" + spec + "]: " + comp(sx, spec, "olibm", 10));
        }
        // Fe'l dalilisiz: -ib f ≥ GERUND_FREQ va ot shakllari yo'q — ravishdosh; haqiqiy ot (lug'atda ot shakllari) — o'zgarmaydi
        expect(!comp(sx, "ajoyib:" + UzMorph.GERUND_FREQ, "ajoyib", 3000).contains("ajoyibni"), "ajoyib (f ≥ GERUND_FREQ) + ni yo'q");
        expect(comp(sx, "ajoyib:" + (UzMorph.GERUND_FREQ - 1), "ajoyib", 3000).contains("ajoyibni"), "dalilsiz, f < GERUND_FREQ — o'zgarmaydi");
        expect(comp(sx, "talab:200 taladi:5 talabni:9", "talab", 3000).contains("talabni"), "talab (talabni lug'atda) — ot qoladi");
        expect(comp(sx, "kitob:40", "kitob", 3000).contains("kitobni"), "kitob — ot qoladi");
        expect(comp(sx, "qarab:50 qaradi:5", "qarab", 3000).contains("qarabdi") && !comp(sx, "qarab:50 qaradi:5", "qarab", 3000).contains("qarabni"),
                "-b ravishdosh (unlidan keyin): qarabdi bor, qarabni yo'q");
        // Sifatdosh + li yo'q, to'g'ri davomlar qoladi; -gan fe'l dalilisiz (organ) — o'zgarmaydi
        r = comp(sx, "borayotgan:9 bordi:5", "borayotganl", 3000);
        expect(!r.contains("borayotganli") && r.contains("borayotganlar"), "borayotganl → " + r);
        r = comp(sx, "borayotgan:9 bordi:5", "borayotgan", 3000);
        expect(r.contains("borayotganini") && r.contains("borayotganni") && r.contains("borayotganga") && r.contains("borayotganda")
                && r.contains("borayotgandan") && r.contains("borayotganim") && !r.contains("borayotganlab"), "borayotgan + to'g'ri davomlar");
        expect(!comp(sx, "kelgan:20 keldi:20", "kelganl", 100).contains("kelganli"), "kelgan + li yo'q");
        expect(comp(sx, "organ:20", "organl", 100).contains("organli"), "organ — fe'l dalili yo'q, -li qoladi");
        r = comp(sx, "kelmoqda:9 kelmoq:1", "kelmoqda", 3000);
        expect(!r.contains("kelmoqdani") && !r.contains("kelmoqdaning") && r.contains("kelmoqdalar") && !r.contains("kelmoqdalarni"),
                "kelmoqda + kelishik yo'q: " + r);
        // analyzable (imlo tekshiruvi, suffixGuard) — o'sha qoidalar
        UzMorph.Dict tiny = md(dict("olib:50 oldi:5 borayotgan:9 bordi:5 kitob:40"));
        expect(!UzMorph.analyzable("olibni", tiny) && UzMorph.analyzable("olibdi", tiny) && UzMorph.analyzable("olibman", tiny)
                && !UzMorph.analyzable("olibir", tiny), "analyzable: olibni ✘, olibdi/olibman ✔");
        expect(!UzMorph.analyzable("borayotganli", tiny) && UzMorph.analyzable("borayotganlar", tiny)
                && UzMorph.analyzable("borayotganini", tiny) && UzMorph.analyzable("kitobni", tiny), "analyzable: sifatdosh");
        // Haqiqiy lug'at: linguist misollari (ROADMAP 2026-10-26)
        String[][] badForms = {{"olibn", "olibni"}, {"olib", "olibni"}, {"bilib", "bilibni"}, {"bilib", "bilibga"}, {"bilib", "bilibi"},
                {"kelib", "kelibir"}, {"körib", "köribir"}, {"borayotganl", "borayotganli"}, {"yaşayotganl", "yaşayotganli"}};
        for (String[] b : badForms) {
            expect(!sx.complete(b[0], 3000, real, null).contains(b[1]), b[0] + " ↛ " + b[1] + " (complete)");
            expect(!pred(p, b[0]).contains(b[1]), b[0] + " ↛ " + b[1] + " (predict): " + pred(p, b[0]));
        }
        String[][] good = {{"bilibm", "bilibman"}, {"kelibd", "kelibdi"}, {"olibd", "olibdi"}, {"köribd", "köribdi"},
                {"borayotganl", "borayotganlar"}, {"borayotgani", "borayotganini"}};
        for (String[] g : good) {      // lug'atda bosh harfli yozuv bo'lishi mumkin (Kelibdi) — kichik harfda solishtiriladi
            boolean has = false;
            for (String x : pred(p, g[0])) if (x.toLowerCase().equals(g[1])) has = true;
            expect(has, g[0] + " → " + g[1] + ": " + pred(p, g[0]));
        }

        // 1.8.0 (linguist T5): kelishikdan keyin ko'plik/kelishik/egalik yo'q (ot zanjirida), buyruq + ot qo'shimchasi yo'q
        int caseRows = 0;
        for (int i = 0; i < sx.size(); i++) {
            if (sx.verbAt(i)) continue;
            String[] parts = sx.partsAt(i).split("\\+");
            for (int k = 1; k < parts.length; k++) if (!UzMorph.afterCase(parts[k - 1], parts[k])) caseRows++;
        }
        expect(caseRows == 0, "jadvalda kelishik + qo'shimcha N zanjiri yo'q (ga+lar, ga+ni, ni+ni): " + caseRows);
        for (String c : new String[]{"galar", "gani", "ganing", "nini", "nilik", "nidek"})
            for (int i = 0; i < sx.size(); i++) expect(!(sx.chainAt(i).equals(c) && !sx.verbAt(i)), "N zanjiri yo'q: " + c);
        String[][] caseBad = {{"taksiga", "taksigani"}, {"taksiga", "taksigalar"}, {"taksiga", "taksiganing"},
                {"dökonga", "dökongani"}, {"dökonga", "dökongalar"}, {"mayliga", "mayligani"}, {"mayliga", "mayliganini"},
                {"nimaga", "nimagani"}, {"yuboring", "yuboringni"}, {"yuboring", "yuboringda"}, {"yuboring", "yuboringga"}};
        for (String[] b : caseBad) {
            expect(!sx.complete(b[0], 3000, real, null).contains(b[1]), b[0] + " ↛ " + b[1] + " (complete)");
            expect(!pred(p, b[0]).contains(b[1]), b[0] + " ↛ " + b[1] + " (predict): " + pred(p, b[0]));
        }
        expect(sx.complete("taksiga", 3000, real, null).contains("taksigaça"), "taksiga → taksigaça qoladi");
        r = sx.complete("kitobing", 3000, real, null);
        expect(r.contains("kitobingni") || r.contains("kitobingiz"), "kitobing — ot (egalik), zanjirlar qoladi: " + r);
        r = sx.complete("dengiz", 3000, real, null);
        expect(r.contains("dengizda") || r.contains("dengizga") || pred(p, "dengiz").contains("dengizda"),
                "dengiz (de+ngiz emas) — ot qoladi: " + r);
        expect(sx.complete("nimadir", 3000, real, null).size() > 0, "nimadir + dir istisnosi — takliflar bor");
        UzMorph.Dict imp = md(dict("yubormoq:4 yuboring:276 yuboringlar:1 kitob:40 kitobni:9 kitobga:5 kitobing:3 demoq:5 dengiz:30 dengizda:9 dengizga:4"));
        expect(UzMorph.imperative("yuboring", imp) && UzMorph.imperative("yuboringiz", imp), "imperative: yuboring, yuboringiz");
        expect(!UzMorph.imperative("kitobing", imp) && !UzMorph.imperative("dengiz", imp), "imperative: kitobing, dengiz — ot");
        expect(!UzMorph.analyzable("taksigani", md(dict("taksi:20"))) && UzMorph.analyzable("taksigaça", md(dict("taksi:20")))
                && UzMorph.analyzable("maktabdagilar", md(dict("maktab:50"))) && UzMorph.analyzable("akamniki", md(dict("aka:50"))),
                "analyzable: taksigani ✘, taksigaça/maktabdagilar/akamniki ✔");

        // 1.8.0 yakuniy: o'zgarmas so'zlar (UzMorph.INVARIANT) ot o'zagi emas — lekinni, biroqqa, faqatni yo'q; oddiy otlar qoladi
        for (String w : new String[]{"bilan", "uçun", "haqida", "orqali", "ammo", "hamda"}) expect(UzMorph.INVARIANT.contains(w), "INVARIANT: " + w);
        for (String w : new String[]{"hali", "qadar", "bois", "yana", "emas", "ekan", "kitob"}) expect(!UzMorph.INVARIANT.contains(w), "INVARIANT emas: " + w);
        // (bilan, uçun, haqida — qisqaroq o'zakdan tahlil bor: bil+a+n…, uç+u+n…, haqi+dan — o'zgarmas so'z o'zi o'zak emas)
        for (String w : new String[]{"lekin", "biroq", "faqat", "çunki", "yoki", "balki", "hatto", "ya'ni"}) {
            expect(UzMorph.INVARIANT.contains(w), "INVARIANT: " + w);
            expect(sx.complete(w, 3000, real, null).isEmpty(), w + " → qo'shimchali shakl yo'q: " + sx.complete(w, 3000, real, null));
            for (String s : new String[]{"ni", "ga", "da", "lar", "ning"})
                expect(!Suffixes.wellFormed(w + s, real), "wellFormed emas: " + w + s);
            for (String r2 : pred(p, "Men bordim " + w))
                expect(!r2.startsWith(w) || r2.equals(w) || uz.dict.freq(r2) >= 0, "bordim " + w + " → lug'atda yo'q " + r2);
        }
        UzMorph.Dict inv = md(dict("lekin:500 biroq:40 faqat:300 kitob:40 maktab:50 talab:30"));
        expect(comp(sx, "lekin:500 biroq:40 faqat:300", "lekin", 50).isEmpty() && comp(sx, "lekin:500 biroq:40 faqat:300", "faqat", 50).isEmpty()
                && comp(sx, "lekin:500 biroq:40 faqat:300", "biroğ", 50).isEmpty(), "kichik lug'at: lekin/faqat/biroğ — bo'sh (biroği yo'q)");
        for (String w : new String[]{"kitob", "maktab", "talab"}) {
            List<String> rr = sx.complete(w, 3000, inv, null);
            expect(rr.contains(w + "ni") && rr.contains(w + "ga") && rr.contains(w + "da"), w + " — ot, zanjirlar qoladi: " + rr);
            expect(UzMorph.analyzable(w + "lardan", inv), "analyzable: " + w + "lardan");
        }
        expect(!UzMorph.analyzable("lekinni", inv) && !UzMorph.analyzable("faqatga", inv) && !UzMorph.analyzable("biroqda", inv)
                && UzMorph.analyzable("faqatku", inv) && UzMorph.analyzable("lekinmi", inv) && !UzMorph.analyzable("lekinmini", inv),
                "analyzable: lekinni/faqatga/biroqda ✘, faqatku/lekinmi ✔ (faqat yuklamalar)");
        expect(uz.dict.freq("faqatgina") >= 0 && pred(p, "Men bordim faqat").contains("faqatgina"), "faqatgina — lug'atdan qoladi: " + pred(p, "Men bordim faqat"));

        // 14. Tezlik va xotira (haqiqiy fayllar)
        System.out.printf("load: %.1f ms (5 dan eng tezi), xotira ~%d KB, %d zanjir%n", best / 1e6, sx.memoryBytes() / 1024, sx.size());
        expect(best < 30_000_000L, "load < 30 ms: " + best / 1e6);
        expect(sx.memoryBytes() < 300 * 1024, "xotira < 300 KB: " + sx.memoryBytes() / 1024);
        List<String> keys = new ArrayList<>();
        for (int k = 0; k < 12000; k++) {
            String w = uz.dict.keyAt(rnd.nextInt(uz.dict.size()));
            if (w.length() < 4) { k--; continue; }
            keys.add(w.substring(0, 4 + rnd.nextInt(w.length() - 3)));
        }
        for (int k = 0; k < 2000; k++) sx.complete(keys.get(k), 3, real, null);     // isinish
        long sum = 0, max = 0;
        for (int k = 2000; k < 12000; k++) {
            long t0 = System.nanoTime();
            sx.complete(keys.get(k), 3, real, null);
            long dt = System.nanoTime() - t0;
            sum += dt; max = Math.max(max, dt);
        }
        System.out.printf("complete: o'rtacha %.4f ms, maksimum %.3f ms (10 000 prefiks)%n", sum / 1e6 / 10000, max / 1e6);
        expect(sum / 10000 < 200_000L, "complete o'rtacha < 0.2 ms: " + sum / 1e6 / 10000);
        expect(max < 3_000_000L, "complete maksimum < 3 ms: " + max / 1e6);

        System.out.println("SuffixesTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
