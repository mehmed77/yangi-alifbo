package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

/**
 * 1.1.1: kontekst yo'q bo'lganda gap boshi ro'yxati (verguldan keyin) va ingliz apostrofsiz qisqartmalar (im → I'm).
 *   java ... PredictorFallbackTest <assets>
 */
public class PredictorFallbackTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static LanguagePack load(final File assets, String id) {
        return LanguagePack.load(Lang.byId(id), new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
    }

    static Predictor fresh(LanguagePack pk) {
        Predictor p = new Predictor();
        p.use(pk);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();
        return p;
    }

    static List<String> pred(Predictor p, String text) { return Arrays.asList(p.predict(Predictor.context(text), 3)); }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);

        // --- o'zbek lotin: gap boshi ro'yxati
        LanguagePack uz = load(assets, "uz");
        Predictor p = fresh(uz);
        List<String> start = pred(p, "");
        List<String> comma = pred(p, "Assalomu alaykum, ");
        expect(start.size() == 3, "uz: gap boshida 3 ta taklif: " + start);
        expect(comma.size() == 3, "uz: verguldan keyin 3 ta taklif: " + comma);
        // 2.0 F3: verguldan oldingi so'zning bigram davomlari birinchi (alaykum → yaxşimisiz…); bigrami yo'q so'zdan keyin — gap boshi
        expect(!comma.equals(start) && comma.get(0).equals(uz.ngrams.next("alaykum")[0]), "uz: verguldan keyin — alaykum bigrami: " + comma);
        List<String> none = pred(p, "Xyzqw, ");
        expect(none.equals(start), "uz: bigrami yo'q so'z verguldan keyin — gap boshi ro'yxati: " + none + " / " + start);
        // Shift o'chiq — verguldan keyin bosh harf qo'yilmaydi
        String[] low = p.predict(Predictor.context("Rahmat, "), 3, false);
        boolean allLow = low.length == 3;
        for (String w : low) if (!w.isEmpty() && Character.isUpperCase(w.charAt(0))) allLow = false;
        expect(allLow, "uz: verguldan keyin kichik harf: " + Arrays.toString(low));
        // nuqtadan keyin (gap boshi) — oldingidek, ikki marta qo'shilmaydi
        List<String> dot = pred(p, "Rahmat. ");
        expect(dot.equals(start), "uz: nuqtadan keyin gap boshi ro'yxati: " + dot);
        // so'z yozilayotganda (prefiks bor) gap boshi ro'yxati aralashmaydi: hammasi prefiks bilan boshlanadi
        for (String t : new String[]{"Assalomu alaykum, k", "Rahmat, b", "xyzqw, q", "Bugun, s"}) {
            String pre = t.substring(t.length() - 1);
            List<String> g = pred(p, t);
            boolean ok = true;
            for (String w : g) if (!w.toLowerCase().startsWith(pre)) ok = false;
            expect(ok, "uz: '" + t + "' — faqat '" + pre + "' bilan boshlanadi: " + g);
        }
        // kontekst bor, lekin noma'lum so'z — panel bo'sh qolmaydi
        expect(pred(p, "Bugun qwzxv ").size() == 3, "uz: noma'lum oldingi so'zdan keyin ham 3 ta: " + pred(p, "Bugun qwzxv "));
        // bitta raqam/belgi oldidan ham ishlaydi (istisno yo'q)
        expect(pred(p, "123, ").size() == 3, "uz: '123, ' dan keyin 3 ta");

        // --- maxfiylik: shaxsiy gap boshi iboralari faqat usePersonal bo'lsa
        Predictor q = fresh(uz);
        for (int i = 0; i < 20; i++) q.phrases.learn(null, NgramModel.START, "zilzila");
        expect(pred(q, "Xyzqw, ").contains("zilzila"), "uz: shaxsiy gap boshi so'zi verguldan keyin chiqadi: " + pred(q, "Xyzqw, "));
        q.usePersonal = false;
        expect(!pred(q, "Xyzqw, ").contains("zilzila"), "uz: inkognito — shaxsiy gap boshi so'zi chiqmaydi: " + pred(q, "Xyzqw, "));
        q.usePersonal = true;
        q.words.hide("zilzila");
        expect(!pred(q, "Xyzqw, ").contains("zilzila"), "uz: yashirilgan so'z verguldan keyin chiqmaydi");

        // tezlik: verguldan keyingi bashorat
        long t0 = System.nanoTime();
        for (int i = 0; i < 1000; i++) p.predict(Predictor.context("Assalomu alaykum, "), 3);
        double ms = (System.nanoTime() - t0) / 1e6 / 1000;
        System.out.printf("uz verguldan keyin bashorat: %.3f ms%n", ms);
        expect(ms < 10, "uz: bashorat < 10 ms: " + ms);
        uz = null; p = null; q = null;

        // --- uzc va ru: verguldan keyin
        LanguagePack uzc = load(assets, "uzc");
        expect(pred(fresh(uzc), "Раҳмат, ").size() == 3, "uzc: verguldan keyin 3 ta: " + pred(fresh(uzc), "Раҳмат, "));
        uzc = null;
        LanguagePack ru = load(assets, "ru");
        expect(pred(fresh(ru), "Спасибо, ").size() == 3, "ru: verguldan keyin 3 ta: " + pred(fresh(ru), "Спасибо, "));
        ru = null;

        // --- ingliz: apostrofsiz qisqartma
        LanguagePack en = load(assets, "en");
        Predictor e = fresh(en);
        String[][] cases = {{"im", "I'm"}, {"youre", "you're"}, {"dont", "don't"}, {"cant", "can't"}, {"didnt", "didn't"}, {"ive", "I've"}};
        for (String[] c : cases) {
            List<String> g = pred(e, c[0]);
            expect(!g.isEmpty() && g.get(0).equals(c[1]), "en: '" + c[0] + "' → birinchi " + c[1] + ": " + g);
        }
        // apostrof allaqachon bor — qayta qo'shilmaydi
        List<String> ap = pred(e, "I'm");
        for (String w : ap) expect(w.indexOf("''") < 0, "en: ikki apostrof yo'q: " + ap);
        // bitta harf — qisqartma yo'q (i < pref.length)
        expect(pred(e, "i").size() <= 3, "en: bitta harf xatosiz");
        // Bosh harf bilan yozilsa ham ishlaydi
        List<String> cap = pred(e, "Im");
        expect(!cap.isEmpty() && cap.get(0).equalsIgnoreCase("I'm"), "en: 'Im' → I'm: " + cap);
        // yashirilgan qisqartma taklif qilinmaydi
        Predictor h = fresh(en);
        h.words.hide("don't");
        expect(!pred(h, "dont").contains("don't"), "en: yashirilgan don't chiqmaydi: " + pred(h, "dont"));
        // qo'pol so'z (blocklist) apostrof qo'yilgan shaklda ham taklif qilinmaydi — lug'atdan topib tekshiriladi
        int checked = 0;
        BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(new File(assets, "en_words.txt")), "UTF-8"));
        for (String line; (line = br.readLine()) != null; ) {
            String w = line.split("\t")[0];
            int ix = w.indexOf('\'');
            if (ix <= 0 || ix != w.lastIndexOf('\'') || ix == w.length() - 1) continue;
            String key = PersonalWords.key(w);
            if (!en.block.isBlocked(key)) continue;
            String typed = key.replace("'", "");
            List<String> g = pred(e, typed);
            for (String s : g) expect(!PersonalWords.key(s).equals(key), "en: bloklangan '" + w + "' taklif qilinmadi: " + g);
            checked++;
        }
        br.close();
        System.out.println("en: lug'atdagi bloklangan apostrofli so'zlar: " + checked);
        // blocklist o'chiq bo'lsa ham boshqa yo'l bilan chiqmasin degan talab yo'q — faqat blockRude=true holati tekshiriladi
        // apostrofsiz qisqartma faqat ingliz tilida
        LanguagePack uz2 = load(assets, "uz");
        Predictor u = fresh(uz2);
        List<String> ml = pred(u, "malumot");
        boolean first = !ml.isEmpty() && ml.get(0).equals("ma'lumot");
        // uz'da ma'lumot faqat Corrector orqali kelishi mumkin; qoida en uchun — bu yerda faqat xatosiz ishlashi tekshiriladi
        expect(ml.size() <= 3, "uz: qisqartma qoidasi uz'da xatosiz: " + ml + (first ? " (tuzatish)" : ""));

        long t1 = System.nanoTime();
        for (int i = 0; i < 1000; i++) e.predict(Predictor.context("youre"), 3);
        double ems = (System.nanoTime() - t1) / 1e6 / 1000;
        System.out.printf("en qisqartma bashorati: %.3f ms%n", ems);
        expect(ems < 10, "en: bashorat < 10 ms: " + ems);

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        System.exit(fails == 0 ? 0 : 1);
    }
}
