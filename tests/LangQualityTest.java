package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Rus va ingliz til paketlari — sifat mezonlari (1.1.0, 4-bosqich). Har til alohida to'plam:
 *   java ... LangQualityTest <assets> ru|en
 */
public class LangQualityTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static Predictor p;

    static List<String> pred(String text) { return Arrays.asList(p.predict(Predictor.context(text), 3)); }

    static void next(String text, String... anyOf) {
        List<String> got = pred(text);
        boolean ok = false;
        for (String w : anyOf) for (String g : got) if (g.equalsIgnoreCase(w)) ok = true;
        expect(ok, "'" + text + "' → " + Arrays.toString(anyOf) + " kutilgan, bor: " + got);
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        final Lang lang = Lang.byId(a[1]);
        LanguagePack.Opener disk = new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        };
        System.gc(); Thread.sleep(100);
        Runtime rt = Runtime.getRuntime();
        long before = rt.totalMemory() - rt.freeMemory();
        LanguagePack pack = LanguagePack.load(lang, disk);
        System.gc(); Thread.sleep(100);
        long mb = (rt.totalMemory() - rt.freeMemory() - before) / (1024 * 1024);
        System.out.printf("%s paketi: %d so'z, %d kontekst, yuklash %d ms, xotira ~%d MB%n",
                lang.id, pack.dict.size(), pack.ngrams.size(), pack.loadMillis, mb);
        expect(pack.usable() && pack.dict.size() >= 60000 && pack.ngrams.size() > 10000 && pack.block != null, lang.id + " paketi to'liq");
        expect(mb <= 25, lang.id + " xotira ≤ 25 MB: " + mb);
        expect(pack.loadMillis <= 1000, lang.id + " yuklash (JVM, sovuq) ≤ 1000 ms: " + pack.loadMillis);

        p = new Predictor();
        p.use(pack);
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();

        // eng ko'p ishlatiladigan 2000 so'z (chastota bo'yicha)
        final List<String[]> rows = new ArrayList<>();
        BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(new File(assets, lang.words)), "UTF-8"));
        for (String line; (line = br.readLine()) != null; ) rows.add(line.split("\t"));
        br.close();
        Collections.sort(rows, new Comparator<String[]>() {
            @Override public int compare(String[] x, String[] y) { return Long.compare(Long.parseLong(y[1]), Long.parseLong(x[1])); }
        });

        if ("ru".equals(lang.id)) {
            next("Спасибо за ", "помощь", "внимание");
            next("Как ", "дела");
            next("превет", "привет");
            next("спасибо больш", "большое");
            next("Доброе ", "утро");
            next("Спокойной ", "ночи");
            next("с днём ", "рождения");
            next("ещ", "ещё");
            expect("ещё".equals(pack.dict.form(PersonalWords.key("еще"))), "ru: еще → ещё (lug'atda ё shakli)");
            expect("все".equals(pack.dict.form("все")), "ru: все (всё emas — ma'nosi boshqa)");
            expect(pack.block.isBlocked("Сука") && pack.block.isBlocked("заебал") && pack.block.isBlocked("пиздец"), "ru: so'kinishlar bloklanadi");
            for (String w : new String[]{"трахея", "мандарин", "хулиган", "херес", "сукно", "хрен", "спасибо", "употреблять", "оскорблять"})
                expect(!pack.block.isBlocked(w), "ru: oddiy so'z bloklanmaydi — " + w);
            expect("sh".equals(Lang.RU.canonical("sh")), "ru: sh → ş almashtirish yo'q");
            // 1.1.1: verguldan keyin panel bo'sh emas; ё qoidasi; atoqli otlar
            expect(pred("Привет, ").size() == 3, "ru: verguldan keyin takliflar bor: " + pred("Привет, "));
            expect("всем".equals(pack.dict.form("всем")) && "чем".equals(pack.dict.form("чем")), "ru: всем/чем (всём/чём emas)");
            expect("Москва".equals(pack.dict.form("москва")), "ru: Москва bosh harf bilan");
            next("Привет ", "как", "всем", "тебе");
        } else {
            next("Thank ", "you");
            next("How are ", "you");
            next("teh", "the");
            next("dont", "don't");
            next("Good ", "morning", "night", "luck");
            next("See you ", "later", "soon", "tomorrow");
            next("i'", "I'm", "I'll", "I've");
            expect("I".equals(pack.dict.form("i")) && "I'm".equals(pack.dict.form("i'm")), "en: I va I'm doim katta");
            expect(pred("i").contains("I'm") || pred("i").contains("I"), "en: 'i' takliflarida I/I'm katta: " + pred("i"));
            expect(pack.block.isBlocked("Fuck") && pack.block.isBlocked("bitches"), "en: so'kinishlar bloklanadi");
            for (String w : new String[]{"she", "spicy", "butter", "assist", "class", "escort", "scunthorpe", "hello"})
                expect(!pack.block.isBlocked(w), "en: oddiy so'z bloklanmaydi — " + w);
            expect("she".equals(Lang.EN.canonical("she")) && "show".equals(Lang.EN.canonical("Show")), "en: sh → ş almashtirish yo'q");
            // 1.1.1: verguldan keyin panel bo'sh emas; internet xatolari tuzatiladi; atoqli otlar
            expect(pred("Hi, ").size() == 3, "en: verguldan keyin takliflar bor: " + pred("Hi, "));
            next("wierd", "weird");
            next("recieve", "receive");
            next("im", "I'm");
            expect("London".equals(pack.dict.form("london")) && "Monday".equals(pack.dict.form("monday")), "en: London, Monday bosh harf bilan");
        }

        // yolg'on tuzatish yo'q: eng ko'p ishlatiladigan 2000 so'zdan birortasi ham "xato" deb tuzatilmaydi
        int bad = 0;
        StringBuilder ex = new StringBuilder();
        for (int i = 0; i < 2000 && i < rows.size(); i++) {
            String w = rows.get(i)[0];
            if (!p.corrections(w, 3).isEmpty()) { bad++; if (ex.length() < 200) ex.append(w).append(' '); }
        }
        expect(bad == 0, lang.id + ": eng ko'p 2000 so'zda yolg'on tuzatish: " + bad + " — " + ex);

        // tezlik: bitta bashorat ≤ 2 ms (o'rtacha; tuzatish ham)
        String[] samples = "ru".equals(lang.id)
                ? new String[]{"Спасибо за ", "Как ", "превет", "Я сегодня не мо", "ты где сей"}
                : new String[]{"Thank ", "How are ", "teh", "I will be the", "where are yo"};
        for (String s : samples) pred(s);
        long t0 = System.nanoTime();
        int n = 0;
        for (int r = 0; r < 100; r++) for (String s : samples) { pred(s); n++; }
        double ms = (System.nanoTime() - t0) / (double) n / 1e6;
        System.out.printf("%s bitta bashorat: %.2f ms%n", lang.id, ms);
        expect(ms <= 2, lang.id + " bashorat ≤ 2 ms: " + ms);

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }
}
