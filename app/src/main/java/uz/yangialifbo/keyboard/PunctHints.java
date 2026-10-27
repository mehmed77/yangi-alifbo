package uz.yangialifbo.keyboard;

import java.util.Locale;

/**
 * Tinish va imlo maslahati (1.8.0 F2; Android'siz, holatsiz): kursordan oldingi matn oxiriga qarab bitta yuqori aniqlikdagi
 * maslahat — faqat TAKLIF (D-013), tanlansa matn tuzatiladi:
 *   A. vergul bog'lovchidan oldin: "bordim lekin" → ", lekin";
 *   B. arab raqamli tartib son defisi: "2026 yil" → "2026-yil", "1 sentabr" → "1-sentabr";
 *   C. savol belgisi: "kelasanmi." → "?" (faqat QUESTION_ON — PunctEval mezoni bajarilgan tilda).
 * Har bir so'z ro'yxati PunctEval o'lchovi bilan tanlangan (aniqlik ≥ 90%, defis ≥ 85%; bajarmagani olib tashlangan).
 * Yangi o'qish yo'q — IME allaqachon o'qigan ≤ Predictor.WINDOW belgi; hech narsa saqlanmaydi va o'rganilmaydi.
 */
final class PunctHints {

    static final int COMMA = 1, HYPHEN = 2, QUESTION = 4;      // muted — bit maskasi
    /** Savol belgisi maslahati — uz va uzc alohida (PunctEval: uz 96.2% / 52, uzc 96.5% / 57 — mezon P ≥ 90%, tayanch ≥ 50 bajarildi). */
    static boolean QUESTION_ON = true;
    static boolean QUESTION_UZC_ON = true;
    /**
     * Tartib son defisi — o'chiq: PunctEval da korpus amaliyoti mezondan (P ≥ 85%, tayanch ≥ 20) ancha past (Leipzig "yil" 1.7%,
     * oylar 3–12%, lotin Tatoeba "yil" 11.4%; hech bir so'z mezonga yetmadi). Rasmiy qoida bo'yicha yoqish — linguist qarori.
     */
    static boolean HYPHEN_ON = false;

    /** Faol til lug'ati: kanonik so'z bormi (to'ldirishda — prefiks o'zi so'z bo'lsa maslahat yo'q). */
    interface Dict { boolean contains(String canonical); }

    static final class Hint {
        final int kind;
        final String shown;        // takliflar qatorida: ", lekin" | "2026-yil" | "?"
        final String typed;        // kursordan oldin aynan shu matn o'chiriladi (tekshiruv uchun): " lekin" | " yil" | "." | ". "
        final String insert;       // o'rniga: ", lekin " | "-yil " | "?" | "? "
        final boolean middle;      // true — o'rtada, false — o'ngda

        Hint(int kind, String shown, String typed, String insert, boolean middle) {
            this.kind = kind; this.shown = shown; this.typed = typed; this.insert = insert; this.middle = middle;
        }

        @Override public String toString() { return kind + "|" + shown + "|" + typed + "|" + insert + "|" + middle; }
    }

    // ---------- A: vergul — bog'lovchilar (PunctEval: P ≥ 90%, tayanch ≥ 30; jadval — docs/TESTING.md) ----------
    // Tashlanganlar: balki (85.6% — "balki" ravish ham), yaʼni (83.9%), holbuki/vaholanki/zero (tayanch 0–2);
    // ru что (89.0%: так что, только что, что-то), где (78.6%), когда (67.3%), однако/зато (tayanch 0–2); en but (83.0%), which (42.5%).
    static String[] COMMA_UZ = {"lekin", "ammo", "biroq", "çunki"};
    static String[] COMMA_UZC = {"лекин", "аммо", "бироқ", "чунки"};
    static String[] COMMA_RU = {"но", "а", "чтобы", "потому", "если", "который", "которая", "которое", "которые", "которого",
            "которой", "котором", "которым", "которых"};
    static String[] COMMA_EN = {};
    /** To'ldirilmaydigan so'zlar (PunctEval: to'ldirishda boshqa so'z ko'p — "biro" → biror/birov/biroz, "пото" → потом). */
    static String[] NO_COMPLETE = {"biroq", "бироқ", "потому"};

    /** Bu so'zdan keyin vergul qo'yilmaydi (bog'lovchilar, kuchaytiruvchilar, predloglar — "va lekin", "даже если", "в котором"). */
    // Uzun ro'yxatlar bitta satrda (bayt-kod ixcham — APK +0 maqsadi), sinf yuklanganda bir marta bo'linadi
    private static final String[] NO_COMMA_UZ = words("va yoki ham hamda");
    private static final String[] NO_COMMA_UZC = words("ва ёки ҳам ҳамда");
    private static final String[] NO_COMMA_RU = words("и или да не ни даже только лишь особенно именно ну того в во на о об обо с со к ко "
            + "по за из от до для при без под над у через про перед между");
    private static final String[] NO_COMMA_EN = words("and or");

    // ---------- B: defis — tartib son (PunctEval: P ≥ 85%, tayanch ≥ 20; hozircha HYPHEN_ON = false) ----------
    /** So'z va son chegarasi: "so'z:min:max". Yil — faqat 4 xonali (5 yil — davomiylik). */
    private static final String[][] HYPHEN_UZ = table("yil:1000:2999 sinf:1:11 kurs:1:6 asr:1:21 yanvar:1:31 fevral:1:31 mart:1:31 "
            + "aprel:1:31 may:1:31 iyun:1:31 iyul:1:31 avgust:1:31 sentabr:1:31 sentyabr:1:31 oktabr:1:31 oktyabr:1:31 noyabr:1:31 "
            + "dekabr:1:31 maktab:1:999 modda:1:999 band:1:999 bob:1:999 qavat:1:999 bosqiç:1:999 daraja:1:999 guruh:1:999 örin:1:999");
    private static final String[][] HYPHEN_UZC = table("йил:1000:2999 синф:1:11 курс:1:6 аср:1:21 январь:1:31 январ:1:31 "
            + "февраль:1:31 феврал:1:31 март:1:31 апрель:1:31 апрел:1:31 май:1:31 июнь:1:31 июн:1:31 июль:1:31 июл:1:31 август:1:31 "
            + "сентябрь:1:31 сентябр:1:31 октябрь:1:31 октябр:1:31 ноябрь:1:31 ноябр:1:31 декабрь:1:31 декабр:1:31 мактаб:1:999 "
            + "модда:1:999 банд:1:999 боб:1:999 қават:1:999 босқич:1:999 даража:1:999 гуруҳ:1:999 ўрин:1:999");
    /** So'zdan keyin to'liq yozilgan qo'shimcha ("-" — qo'shimchasiz). */
    private static final String[] SUFFIX_UZ = words("- da dagi dan ga gacha gi ning ni i si ida idagi idan iga ini ining sida sidagi "
            + "sidan siga sini sining lar larda lardan larga larning larni larida lardagi");
    private static final String[] SUFFIX_UZC = words("- да даги дан га гача ги нинг ни и си ида идаги идан ига ини ининг сида сидаги "
            + "сидан сига сини сининг лар ларда лардан ларга ларнинг ларни ларида лардаги");

    // ---------- C: savol — "-mi" bilan tugaydigan kesim ----------
    static final int QUESTION_MIN = 5;
    /** "so'z − mi" shu shaxs/zamon qo'shimchasi bilan tugashi kerak (ismi, rasmi — tushmaydi). */
    private static final String[] PERSON_UZ = words("san siz man miz di dim ding dingiz dik yapti yapsan yapsiz yapman adi ydi asan "
            + "ysan asiz ysiz aman yman");
    private static final String[] PERSON_UZC = words("сан сиз ман миз ди дим динг дингиз дик япти япсан япсиз япман ади йди асан "
            + "йсан асиз йсиз аман йман");

    private static String[] words(String s) {
        String[] r = s.split(" ");
        for (int i = 0; i < r.length; i++) if (r[i].equals("-")) r[i] = "";
        return r;
    }

    private static String[][] table(String s) {
        String[] w = s.split(" ");
        String[][] r = new String[w.length][];
        for (int i = 0; i < w.length; i++) r[i] = w[i].split(":");
        return r;
    }

    private PunctHints() {}

    /** Yakuniy vergul ro'yxati (tilning ko'rinish shakli). */
    static String[] commaWords(Lang lang) {
        if (lang == Lang.UZ) return COMMA_UZ;
        if (lang == Lang.UZ_CYRL) return COMMA_UZC;
        if (lang == Lang.RU) return COMMA_RU;
        if (lang == Lang.EN) return COMMA_EN;
        return new String[0];
    }

    /** Yakuniy defis ro'yxati (faqat so'zlar; son chegaralari — hyphenTable). */
    static String[] hyphenWords(Lang lang) {
        String[][] t = hyphenTable(lang);
        String[] r = new String[t.length];
        for (int i = 0; i < t.length; i++) r[i] = t[i][0];
        return r;
    }

    static String[][] hyphenTable(Lang lang) {
        if (lang == Lang.UZ) return HYPHEN_UZ;
        if (lang == Lang.UZ_CYRL) return HYPHEN_UZC;
        return new String[0][];
    }

    private static String[] noComma(Lang lang) {
        if (lang == Lang.UZ) return NO_COMMA_UZ;
        if (lang == Lang.UZ_CYRL) return NO_COMMA_UZC;
        if (lang == Lang.RU) return NO_COMMA_RU;
        if (lang == Lang.EN) return NO_COMMA_EN;
        return new String[0];
    }

    private static boolean space(char c) { return c == ' ' || c == '\u00A0'; }
    private static boolean digit(char c) { return c >= '0' && c <= '9'; }
    private static String lower(String s) { return s.toLowerCase(Locale.ROOT); }

    private static int indexOf(String[] list, String key, Lang lang) {
        for (int i = 0; i < list.length; i++) if (lang.canonical(list[i]).equals(key)) return i;
        return -1;
    }

    /**
     * before — kursordan oldingi ≤ Predictor.WINDOW belgi (IME o'qigan o'sha matn). null — maslahat yo'q.
     * Tartib: savol (matn oxiri nuqta), defis, vergul — bir vaqtda faqat bittasi mos kelishi mumkin.
     */
    static Hint find(CharSequence before, Lang lang, Dict dict, int muted) {
        if (before == null || before.length() == 0 || lang == null) return null;
        String b = before.toString();
        char last = b.charAt(b.length() - 1);
        if (last == '.' || last == ' ') {
            if ((muted & QUESTION) == 0) {
                Hint q = question(b, lang, dict);
                if (q != null) return q;
            }
            return null;
        }
        String prefix = Suggester.currentWord(b);
        if (prefix.isEmpty()) return null;
        int sp = b.length() - prefix.length() - 1;                 // prefiks oldidagi bo'sh joy
        if (sp < 1 || !space(b.charAt(sp))) return null;
        if (HYPHEN_ON && (muted & HYPHEN) == 0) {
            Hint h = hyphen(b, prefix, sp, lang);
            if (h != null) return h;
        }
        if ((muted & COMMA) == 0) return comma(b, prefix, sp, lang, dict);
        return null;
    }

    // ---------- A ----------
    private static Hint comma(String b, String prefix, int sp, Lang lang, Dict dict) {
        String[] list = commaWords(lang);
        if (list.length == 0) return null;
        char p = b.charAt(sp - 1);                                  // bo'sh joydan oldingi belgi
        if (!(Character.isLetterOrDigit(p) || "»\"”)’".indexOf(p) >= 0)) return null;
        String key = lang.canonical(lower(prefix));
        String word = null;
        boolean exact = false;
        int i = indexOf(list, key, lang);
        if (i >= 0) { word = list[i]; exact = true; }
        else if (key.length() >= 3 && dict != null && !dict.contains(key)) {
            for (String w : list) {
                String cw = lang.canonical(w);
                if (!cw.startsWith(key)) continue;
                boolean skip = false;
                for (String n : NO_COMPLETE) if (n.equals(cw)) { skip = true; break; }
                if (skip) continue;
                if (word != null) return null;                     // bir nechta bog'lovchi — noaniq
                word = w;
            }
        }
        if (word == null) return null;
        Predictor.Context c = Predictor.context(b);
        if (c.prev1 == null || NgramModel.START.equals(c.prev1)) return null;
        String prev = lang.canonical(lower(c.prev1));
        if (indexOf(noComma(lang), prev, lang) >= 0 || indexOf(list, prev, lang) >= 0) return null;
        // Aniq yozilgan so'z o'zgarmaydi (apostrof turi, katta-kichik harf — foydalanuvchiniki); to'ldirishda — bosh harf moslanadi
        String w = exact ? prefix : Suggester.matchCase(word, prefix);
        return new Hint(COMMA, ", " + w, b.charAt(sp) + prefix, ", " + w + " ", exact && key.length() >= 4);
    }

    // ---------- B ----------
    private static Hint hyphen(String b, String prefix, int sp, Lang lang) {
        String[][] table = hyphenTable(lang);
        if (table.length == 0) return null;
        int end = sp, start = sp;
        while (start > 0 && digit(b.charAt(start - 1))) start--;
        int n = end - start;
        if (n == 0 || n > 4 || b.charAt(start) == '0') return null;
        if (start > 0) {
            char q = b.charAt(start - 1);
            if (space(q)) {
                if (start > 1 && digit(b.charAt(start - 2))) return null;      // 12 345 — raqam guruhi
            } else if ("(«\"“\n".indexOf(q) < 0) return null;
        }
        int num = Integer.parseInt(b.substring(start, end));
        String key = lang.canonical(lower(prefix));
        String[] suffixes = lang == Lang.UZ ? SUFFIX_UZ : SUFFIX_UZC;
        for (String[] row : table) {
            String stem = lang.canonical(row[0]);
            if (!key.startsWith(stem)) continue;
            String rest = key.substring(stem.length());
            boolean ok = false;
            for (String s : suffixes) if (lang.canonical(s).equals(rest)) { ok = true; break; }   // gacha → gaça
            if (!ok) continue;
            if (num < Integer.parseInt(row[1]) || num > Integer.parseInt(row[2])) return null;
            return new Hint(HYPHEN, b.substring(start, end) + "-" + prefix, b.charAt(sp) + prefix, "-" + prefix + " ", true);
        }
        return null;
    }

    // ---------- C ----------
    private static Hint question(String b, Lang lang, Dict dict) {
        boolean uz = lang == Lang.UZ, uzc = lang == Lang.UZ_CYRL;
        if (!((uz && QUESTION_ON) || (uzc && QUESTION_UZC_ON))) return null;
        String tail;
        if (b.endsWith(". ")) tail = ". ";
        else if (b.endsWith(".")) tail = ".";
        else return null;
        String w = Suggester.currentWord(b.substring(0, b.length() - tail.length()));
        if (w.length() < QUESTION_MIN) return null;
        int at = b.length() - tail.length() - w.length();
        if (at > 0 && !space(b.charAt(at - 1)) && "(«\"“\n".indexOf(b.charAt(at - 1)) < 0) return null;
        String k = lang.canonical(lower(w));
        String mi = uz ? "mi" : "ми";
        if (!k.endsWith(mi)) return null;
        String stem = k.substring(0, k.length() - 2);
        // "-mi" dan oldingi qism o'zi so'z bo'lsin (keladi-mi): "xodimi" (xodim + i) — "xodi" lug'atda yo'q
        if (dict != null && !dict.contains(stem)) return null;
        for (String s : uz ? PERSON_UZ : PERSON_UZC) {
            if (stem.length() > s.length() && stem.endsWith(s))
                return new Hint(QUESTION, "?", tail, tail.equals(". ") ? "? " : "?", true);
        }
        return null;
    }
}
