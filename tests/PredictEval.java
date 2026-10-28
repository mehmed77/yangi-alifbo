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
import java.util.List;
import java.util.Random;

/**
 * Bashorat sifatining oflayn o'lchovi (1.5.0 F3, ROADMAP): keyingi so'z top-3, so'zning 1/2/3 harfidan to'ldirish top-3,
 * KSR (Trnka & McCoy 2008: so'z top-3 da paydo bo'lishi bilan bosiladi; bosish = 1 tugma, bo'sh joy shu bilan birga;
 * paydo bo'lmasa — harflar + bo'sh joy), bitta bashorat vaqti. Matn o'qitishda ishlatilmagan bo'lishi kerak:
 * uz/uzc — Leipzig gap raqami %25 == 0 (tools/lang_uzc.py HOLDOUT; uz lotin Leipzig'dan umuman qurilmaydi — kirill → lotin),
 * ru/en — Tatoeba gap raqami %50 == 0 (tools/lang_ruen.py HOLDOUT). Korpus repoda yo'q — run_tests.sh ga kirmaydi.
 *
 *   java ... PredictEval <assets> <til> <gaplar.txt | -> [gaplar=2000] [urug'=1] [shaxsiy=0] [misollar=0]
 *     "-" — linguist to'plami (har tilda 20 ta kundalik chat gapi, ROADMAP "Til sifati").
 *     shaxsiy=1 — avval 1000 gap bilan shaxsiy model "o'rgatiladi" (Fowler 2015 tajribasi kabi), keyin boshqa gaplarda
 *     o'lchanadi; o'lchash paytida ham har so'z yozilgach o'rganiladi (klaviaturadagidek — yaqinda ishlatilganlik shu yerda seziladi).
 *
 * "Oldin" = joriy Predictor (contextRank=false — 1.4.0 tartibi; yoki 1.4.0 Predictor.java bilan kompilyatsiya), "keyin" —
 * java -Df3=1 ... (ContextRanker); eski/yangi n-gram fayli — boshqa assets papkasi bilan (YA_NGRAM_OLD=1 bilan qurilgan).
 * 2.0 F3: ikkinchi qator — faqat verguldan keyingi so'zlar (keyingi so'z va 1 harf top-3); -Dcomma=0 — Predictor.afterComma o'chiq
 * ("oldin"), -Dem=0 — ErrorModel.ON = false (eski Predictor bilan kompilyatsiyada bu maydonlar yo'q — e'tiborsiz).
 */
public class PredictEval {
    static final String[][] LINGUIST = {
        {"uz", "Assalomu alaykum qalaysiz", "Yaxşimisiz hammasi joyidami", "Men hozir uydaman", "Ertaga soat beşda uçraşamizmi",
            "Bugun işda juda çarçadim", "Rahmat katta yordam berdingiz", "Keçirasiz men keç qoldim",
            "Tuğilgan kuningiz bilan tabriklayman", "Onam sizga salom aytdi", "Dökondan non va sut olib kel",
            "Qayerdasan men seni kutyapman", "Telefon qilsangiz yaxşi bölardi", "Iltimos menga xabar yozing",
            "Bolalar maktabga ketişdi", "Keçqurun uyga boramiz", "Sizni juda soğindim", "Xayrli tun şirin tuşlar",
            "Bu hafta dam oliş kuni nima qilasan", "Işlar qalay hammasi yaxşimi", "Heç qisi yöq"},
        {"uzc", "Ассалому алайкум қалайсиз", "Яхшимисиз ҳаммаси жойидами", "Мен ҳозир уйдаман", "Эртага соат бешда учрашамизми",
            "Бугун ишда жуда чарчадим", "Раҳмат катта ёрдам бердингиз", "Кечирасиз мен кеч қолдим",
            "Туғилган кунингиз билан табриклайман", "Онам сизга салом айтди", "Дўкондан нон ва сут олиб кел",
            "Қаердасан мен сени кутяпман", "Телефон қилсангиз яхши бўларди", "Илтимос менга хабар ёзинг",
            "Болалар мактабга кетишди", "Кечқурун уйга борамиз", "Сизни жуда соғиндим", "Хайрли тун ширин тушлар",
            "Бу ҳафта дам олиш куни нима қиласан", "Ишлар қалай ҳаммаси яхшими", "Ҳеч қиси йўқ"},
        {"ru", "Привет как дела", "Спасибо большое за помощь", "С днём рождения желаю счастья", "Купи пожалуйста хлеб и молоко",
            "Спокойной ночи сладких снов", "Доброе утро как спала", "Я сегодня не смогу прийти", "Ты где сейчас находишься",
            "Позвони мне когда будешь свободен", "Извини я опоздаю на десять минут", "Мама передаёт тебе привет",
            "Я уже еду домой", "Что ты делаешь в выходные", "У меня всё хорошо а у тебя", "Давай встретимся завтра вечером",
            "Напиши мне когда приедешь", "Я очень по тебе скучаю", "Хорошего тебе дня", "Не забудь купить молоко",
            "Сколько это стоит"},
        {"en", "Hey how are you doing", "I'm on my way home", "Sorry I'm running late", "Can you pick up some milk on the way",
            "Thank you so much for your help", "Good morning have a nice day", "See you tomorrow at school",
            "What are you doing this weekend", "Can you call me when you are free", "I will be there in ten minutes",
            "Happy birthday to you my friend", "Let me know when you get home", "I miss you so much", "Where are you right now",
            "Do you want to have dinner tonight", "I don't know what to do", "Good night sleep well",
            "Please send me the address", "I love you too", "That sounds like a great idea"},
    };

    static Lang lang;
    static Predictor p;
    static long calls, nanos, maxNanos;
    static int warm;

    static String[] predict(String before) {
        long t = System.nanoTime();
        String[] r = p.predict(Predictor.context(before), 3);
        long d = System.nanoTime() - t;
        if (warm > 0) warm--;
        else { calls++; nanos += d; if (d > maxNanos) maxNanos = d; }
        return r;
    }

    static boolean hit(String[] r, String target) {
        String t = lang.canonical(target);
        for (String s : r) if (lang.canonical(s).equals(t)) return true;
        return false;
    }

    static boolean wordChar(char c) { return Character.isLetter(c) || Suggester.norm(c) == '\''; }

    /** So'zlar: [boshi, uzunligi] (chetidagi apostroflarsiz). */
    static List<int[]> tokens(String s) {
        List<int[]> out = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            if (!wordChar(s.charAt(i))) { i++; continue; }
            int a = i;
            while (i < s.length() && wordChar(s.charAt(i))) i++;
            int b = i;
            while (a < b && Suggester.norm(s.charAt(a)) == '\'') a++;
            while (b > a && Suggester.norm(s.charAt(b - 1)) == '\'') b--;
            if (b > a) out.add(new int[]{a, b - a});
        }
        return out;
    }

    static String prep(String s) {
        // uz lotin: Leipzig kirill gapi → yangi lotin (Transliterator, bir ma'noli)
        if ("uz".equals(lang.id)) {
            for (int i = 0; i < s.length(); i++) if (Transliterator.isCyrillic(s.charAt(i))) return Transliterator.convert(s);
        }
        return s;
    }

    static void learn(List<String> sents) {
        for (String raw : sents) {
            String s = prep(raw);
            for (int[] t : tokens(s)) learnToken(s, t);
        }
    }

    /** Klaviatura kabi: so'z tugagach shaxsiy so'z va iboraga qo'shiladi (AlifboIME.learnCurrentWord/learnPhrase). */
    static void learnToken(String s, int[] t) {
        String w = s.substring(t[0], t[0] + t[1]);
        if (!PersonalWords.learnable(w) || (p.block != null && p.block.isBlocked(w))) return;
        Predictor.Context c = Predictor.context(s.substring(0, t[0]));
        p.words.learn(w, c.sentenceStart());
        if (c.prev1 != null) {
            String p1 = NgramModel.START.equals(c.prev1) ? c.prev1 : PersonalWords.key(c.prev1);
            String p2 = c.prev2 == null ? null : NgramModel.START.equals(c.prev2) ? c.prev2 : PersonalWords.key(c.prev2);
            p.phrases.learn(p2, p1, PersonalWords.key(w));
        }
    }

    public static void main(String[] a) throws Exception {
        final File assets = new File(a[0]);
        lang = Lang.byId(a[1]);
        int want = a.length > 3 ? Integer.parseInt(a[3]) : 2000;
        long seed = a.length > 4 ? Long.parseLong(a[4]) : 1;
        boolean personal = a.length > 5 && a[5].equals("1");
        int show = a.length > 6 ? Integer.parseInt(a[6]) : 0;

        List<String> pool = new ArrayList<>();
        if (a[2].equals("-")) {
            for (String[] row : LINGUIST) if (row[0].equals(lang.id)) pool.addAll(Arrays.asList(row).subList(1, row.length));
        } else {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(a[2]), "UTF-8"))) {
                for (String line; (line = r.readLine()) != null; ) if (!line.trim().isEmpty()) pool.add(line.trim());
            }
        }
        LanguagePack pack = LanguagePack.load(lang, new LanguagePack.Opener() {
            @Override public InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }
        });
        p = new Predictor();
        // -Df3=1 — ContextRanker yoqiladi (1.4.0 Predictor bilan kompilyatsiyada bu maydon yo'q — refleksiya)
        if (Boolean.getBoolean("f3")) Predictor.class.getField("contextRank").setBoolean(p, true);
        p.use(pack);
        // -Dsplit=0 — tushib qolgan bo'sh joy taklifi o'chiq (1.7.0 F2 regressiya o'lchovi; 1.6.0 Predictor'da maydon yo'q)
        if ("0".equals(System.getProperty("split"))) Predictor.class.getField("spaceSplit").setBoolean(p, false);
        if ("0".equals(System.getProperty("comma"))) {
            try { Predictor.class.getField("afterComma").setBoolean(p, false); } catch (NoSuchFieldException e) { /* 2.0 gacha */ }
        }
        if ("0".equals(System.getProperty("em"))) {
            try { Class.forName("uz.yangialifbo.keyboard.ErrorModel").getDeclaredField("ON").setBoolean(null, false); } catch (Exception e) { /* yo'q */ }
        }
        p.words = PersonalWords.inMemory();
        p.phrases = PersonalPhrases.inMemory();

        List<String> sample = pool;
        if (!a[2].equals("-")) {
            Collections.shuffle(pool, new Random(seed));
            if (personal) {
                int k = Math.min(1000, pool.size() / 2);
                learn(pool.subList(0, k));
                List<String> rest = new ArrayList<>(pool.subList(k, pool.size()));
                Collections.shuffle(rest, new Random(seed + 1));
                pool = rest;
            }
            sample = pool.subList(0, Math.min(want, pool.size()));
        }

        warm = 300;
        int words = 0, next = 0, nextHit = 0;
        int[] cN = new int[4], cHit = new int[4];
        int commaN = 0, commaHit = 0, comma1N = 0, comma1Hit = 0;      // verguldan keyingi so'zlar (2.0 F3)
        long keys = 0, base = 0;
        List<String> examples = new ArrayList<>();
        for (String raw : sample) {
            String s = prep(raw);
            for (int[] t : tokens(s)) {
                String before = s.substring(0, t[0]);
                String w = s.substring(t[0], t[0] + t[1]);
                int len = w.length();
                words++;
                base += len + 1;
                int cost = -1;
                boolean comma = afterComma(before);
                if (comma) {
                    commaN++;
                    if (hit(predict(before), w)) commaHit++;
                    if (len > 1) { comma1N++; if (hit(predict(before + w.substring(0, 1)), w)) comma1Hit++; }
                }
                for (int j = 0; j <= len; j++) {
                    if (j == len) { cost = len + 1; break; }                     // to'liq yozildi + bo'sh joy
                    String[] r = predict(before + w.substring(0, j));
                    boolean h = hit(r, w);
                    if (j == 0) { next++; if (h) nextHit++; else if (examples.size() < show) examples.add("[" + before + "] → " + Arrays.toString(r) + " ≠ " + w); }
                    if (j >= 1 && j <= 3 && len > j) { cN[j]++; if (h) cHit[j]++; }
                    if (h) {
                        cost = j + 1;
                        // qolgan to'ldirish o'lchovlari (KSR to'xtagan bo'lsa ham) — 1/2/3 harf
                        for (int k = Math.max(j + 1, 1); k <= 3 && k < len; k++) { cN[k]++; if (hit(predict(before + w.substring(0, k)), w)) cHit[k]++; }
                        break;
                    }
                }
                keys += cost;
                if (personal) learnToken(s, t);      // shaxsiy rejimda — yozish davomida ham o'rganadi
            }
        }
        System.out.printf("%s | %s | gaplar %d | so'zlar %d | keyingi top-3 %.1f%% | 1 harf %.1f%% | 2 harf %.1f%% | 3 harf %.1f%% | KSR %.1f%% | %.3f ms (maks %.1f ms)%n",
                lang.id, a.length > 7 ? a[7] : "", sample.size(), words, 100.0 * nextHit / Math.max(1, next),
                100.0 * cHit[1] / Math.max(1, cN[1]), 100.0 * cHit[2] / Math.max(1, cN[2]), 100.0 * cHit[3] / Math.max(1, cN[3]),
                100.0 * (1 - (double) keys / Math.max(1, base)), nanos / 1e6 / Math.max(1, calls), maxNanos / 1e6);
        System.out.printf("%s | verguldan keyin | so'zlar %d | keyingi top-3 %.1f%% | 1 harf %.1f%% (%d)%n", lang.id, commaN,
                100.0 * commaHit / Math.max(1, commaN), 100.0 * comma1Hit / Math.max(1, comma1N), comma1N);
        for (String e : examples) System.out.println("  " + e);
    }

    /** Matn oxiri (bo'sh joylarsiz) vergulmi — so'z verguldan keyin yoziladi. */
    static boolean afterComma(String before) {
        int i = before.length() - 1;
        while (i >= 0 && before.charAt(i) == ' ') i--;
        return i >= 0 && before.charAt(i) == ',';
    }
}
