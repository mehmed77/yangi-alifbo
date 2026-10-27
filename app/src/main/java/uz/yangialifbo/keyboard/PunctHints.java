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
     * Tartib son defisi — yoqiq (linguist P3, 2026-10-27): amaldagi imlo qoidasida arab raqamli tartib son defis bilan yoziladi
     * (2026-yil, 5-sinf, 1-sentabr); korpusdagi past ulush (Leipzig "yil" 1.7%) — kirill davri gazeta odati, qoida emas. Jadvalda
     * faqat sanoq son bo'la olmaydigan so'zlar ("40 daraja", "100 örin", "3 guruhga" — sanoq, defis XATO — olib tashlangan).
     */
    static boolean HYPHEN_ON = true;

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
    // balki — faqat "nafaqat … balki" / "… emas balki" (balkiOk; shartsiz 85.6% — "balki" ravish ham: "U balki keladi").
    // Tashlanganlar: yaʼni (83.9%), holbuki/vaholanki/zero (tayanch 0–2);
    // ru что (89.0%: так что, только что, что-то), где (78.6%), когда (67.3%), однако/зато (tayanch 0–2); en but (83.0%), which (42.5%).
    static String[] COMMA_UZ = {"lekin", "ammo", "biroq", "çunki", "balki"};
    static String[] COMMA_UZC = {"лекин", "аммо", "бироқ", "чунки", "балки"};
    static String[] COMMA_RU = {"но", "а", "чтобы", "потому", "если", "который", "которая", "которое", "которые", "которого",
            "которой", "котором", "которым", "которых"};
    static String[] COMMA_EN = {};
    /** To'ldirilmaydigan so'zlar (PunctEval: to'ldirishda boshqa so'z ko'p — "biro" → biror/birov/biroz, "пото" → потом). */
    static String[] NO_COMPLETE = {"biroq", "бироқ", "потому"};

    /** Bu so'zdan keyin vergul qo'yilmaydi (bog'lovchilar, kuchaytiruvchilar, predloglar — "va lekin", "даже если", "в котором"). */
    // Uzun ro'yxatlar bitta satrda (bayt-kod ixcham — APK +0 maqsadi), sinf yuklanganda bir marta bo'linadi.
    private static final String[] NO_COMMA_UZ = words("va yoki ham hamda");
    private static final String[] NO_COMMA_UZC = words("ва ёки ҳам ҳамда");
    /**
     * Olmoshlar (linguist P1): "Sen lekin zörsan", "Bu lekin qizlarga emas" — olmoshdan keyingi "lekin/ammo" so'zlashuvda
     * yuklama. "balki" ga tegishli emas: "nafaqat siz, balki" — o'z sharti bor (balkiOk).
     */
    private static final String[] PRONOUN_UZ = words("men sen siz u biz ular bu şu öşa sizlar");
    private static final String[] PRONOUN_UZC = words("мен сен сиз у биз улар бу шу ўша сизлар");
    /** "balki" oldidan vergul faqat: oynada "nafaqat" yoki oldingi 3 so'zda "emas" (linguist P1; PunctEval). */
    private static final String[] BALKI = {"balki", "балки"};
    private static final String[] NAFAQAT = {"nafaqat", "нафақат"};
    private static final String[] EMAS = {"emas", "эмас"};
    private static final String[] NO_COMMA_RU = words("и или да не ни даже только лишь особенно именно ну того в во на о об обо с со к ко "
            + "по за из от до для при без под над у через про перед между");
    private static final String[] NO_COMMA_EN = words("and or");

    // ---------- B: defis — tartib son (linguist P3: faqat sanoq son bo'la olmaydigan so'zlar) ----------
    /**
     * So'z va son chegarasi: "so'z:min:max[:o]" — ":o" — o'ngda ko'rsatiladi (yil va oylar — o'rtada). Yil — faqat 4 xonali
     * (5 yil — davomiylik); oy — keyingi so'z "kuni", hech qachon sanoq emas. Olib tashlangan (sanoq son bilan ham keladi):
     * daraja, örin, guruh, bosqiç, bob, qavat, maktab ("40 daraja sovuq", "3 guruhga bölinadi", "45 maktab quriladi").
     */
    private static final String[][] HYPHEN_UZ = table("yil:1000:2100 yanvar:1:31 fevral:1:31 mart:1:31 aprel:1:31 may:1:31 "
            + "iyun:1:31 iyul:1:31 avgust:1:31 sentabr:1:31 sentyabr:1:31 oktabr:1:31 oktyabr:1:31 noyabr:1:31 dekabr:1:31 "
            + "sinf:1:11:o kurs:1:6:o asr:1:21:o modda:1:999:o band:1:999:o");
    private static final String[][] HYPHEN_UZC = table("йил:1000:2100 январь:1:31 январ:1:31 февраль:1:31 феврал:1:31 март:1:31 "
            + "апрель:1:31 апрел:1:31 май:1:31 июнь:1:31 июн:1:31 июль:1:31 июл:1:31 август:1:31 сентябрь:1:31 сентябр:1:31 "
            + "октябрь:1:31 октябр:1:31 ноябрь:1:31 ноябр:1:31 декабрь:1:31 декабр:1:31 "
            + "синф:1:11:o курс:1:6:o аср:1:21:o модда:1:999:o банд:1:999:o");
    /** So'zdan keyin to'liq yozilgan qo'shimcha ("-" — qo'shimchasiz). */
    private static final String[] SUFFIX_UZ = words("- da dagi dan ga gacha gi ning ni i si ida idagi idan iga ini ining sida sidagi "
            + "sidan siga sini sining lar larda lardan larga larning larni larida lardagi");
    private static final String[] SUFFIX_UZC = words("- да даги дан га гача ги нинг ни и си ида идаги идан ига ини ининг сида сидаги "
            + "сидан сига сини сининг лар ларда лардан ларга ларнинг ларни ларида лардаги");

    // ---------- C: savol — "-mi" bilan tugaydigan kesim ----------
    static final int QUESTION_MIN = 5;
    /** "so'z − mi" shu shaxs/zamon qo'shimchasi bilan tugashi kerak (ismi, rasmi — tushmaydi); gan — "kelganmi" (linguist P2b). */
    private static final String[] PERSON_UZ = words("san siz man miz di dim ding dingiz dik yapti yapsan yapsiz yapman adi ydi asan "
            + "ysan asiz ysiz aman yman gan");
    private static final String[] PERSON_UZC = words("сан сиз ман миз ди дим динг дингиз дик япти япсан япсиз япман ади йди асан "
            + "йсан асиз йсиз аман йман ган");
    /**
     * Yopiq ro'yxat (linguist P2a; korpusda "?" ulushi 93–100%): shaxs qo'shimchasisiz so'roq shakllari. ekanmi (83%), şartmi
     * (84%) — kiritilmagan. yöqmi — alohida: oynada "yoki" bo'lsa yoki oldingi so'z "-mi" li bo'lsa — yo'q ("keladimi yoki yöqmi.").
     */
    private static final String[] CLOSED_UZ = words("bormi emasmi kerakmi mumkinmi maylimi töğrimi rostmi şundaymi şunaqami yaxşimi köpmi");
    private static final String[] CLOSED_UZC = words("борми эмасми керакми мумкинми майлими тўғрими ростми шундайми шунақами яхшими кўпми");
    private static final String[] YOQMI = {"yöqmi", "йўқми"};
    private static final String[] YOKI = {"yoki", "ёки"};
    /** "-misiz/-misan/-misizlar" (Yaxşimisiz. Tayyormisan. Körganmisiz.) — "mi" dan oldingi o'zak lug'atda bo'lsa (P2c). */
    private static final String[] MI_PERSON_UZ = words("misizlar misiz misan");
    private static final String[] MI_PERSON_UZC = words("мисизлар мисиз мисан");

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
        if (indexOf(BALKI, lang.canonical(word), lang) >= 0) {
            if (!balkiOk(b.substring(0, sp), lang)) return null;
        } else if (indexOf(lang == Lang.UZ ? PRONOUN_UZ : lang == Lang.UZ_CYRL ? PRONOUN_UZC : new String[0], prev, lang) >= 0) return null;
        // Aniq yozilgan so'z o'zgarmaydi (apostrof turi, katta-kichik harf — foydalanuvchiniki); to'ldirishda — bosh harf moslanadi
        String w = exact ? prefix : Suggester.matchCase(word, prefix);
        return new Hint(COMMA, ", " + w, b.charAt(sp) + prefix, ", " + w + " ", exact && key.length() >= 4);
    }

    /**
     * "balki" — zidlov bog'lovchisi faqat "nafaqat … balki" yoki "… emas balki" juftida (aks holda ravish: "U balki keladi").
     * Faqat joriy gap ichida: "nafaqat" — butun oynada, "emas" — oldingi 3 so'zda.
     */
    private static boolean balkiOk(String head, Lang lang) {
        int from = 0;
        for (int i = head.length() - 1; i >= 0; i--) {
            char c = head.charAt(i);
            if (c == '.' || c == '!' || c == '?' || c == '\n' || c == '…') { from = i + 1; break; }
        }
        java.util.List<String> ws = new java.util.ArrayList<>();
        int i = from, n = head.length();
        while (i < n) {
            while (i < n && !wordChar(head.charAt(i))) i++;
            int a = i;
            while (i < n && wordChar(head.charAt(i))) i++;
            if (i > a) ws.add(lang.canonical(lower(head.substring(a, i))));
        }
        for (int k = 0; k < ws.size(); k++) {
            if (indexOf(NAFAQAT, ws.get(k), lang) >= 0) return true;
            if (k >= ws.size() - 3 && indexOf(EMAS, ws.get(k), lang) >= 0) return true;
        }
        return false;
    }

    private static boolean wordChar(char c) { return Character.isLetter(c) || Suggester.norm(c) == '\''; }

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
            boolean middle = row.length < 4;                 // yil, oylar — o'rtada; sinf, kurs, asr, modda, band — o'ngda
            return new Hint(HYPHEN, b.substring(start, end) + "-" + prefix, b.charAt(sp) + prefix, "-" + prefix + " ", middle);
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
        Hint yes = new Hint(QUESTION, "?", tail, tail.equals(". ") ? "? " : "?", true);
        // Yopiq ro'yxat (bormi, emasmi, mumkinmi …) — o'zak tekshiruvisiz
        if (indexOf(uz ? CLOSED_UZ : CLOSED_UZC, k, lang) >= 0) return yes;
        if (indexOf(YOQMI, k, lang) >= 0) return yoqmiOk(b.substring(0, at), lang) ? yes : null;
        // -misiz/-misan/-misizlar: "mi" dan oldingi o'zak lug'atda (yaxşi-misiz, tayyor-misan, körgan-misiz)
        for (String s : uz ? MI_PERSON_UZ : MI_PERSON_UZC) {
            String cs = lang.canonical(s);
            if (k.length() > cs.length() + 1 && k.endsWith(cs)) {
                String root = k.substring(0, k.length() - cs.length());
                return dict != null && dict.contains(root) ? yes : null;
            }
        }
        String mi = uz ? "mi" : "ми";
        if (!k.endsWith(mi)) return null;
        String stem = k.substring(0, k.length() - 2);
        // "-mi" dan oldingi qism o'zi so'z bo'lsin (keladi-mi): "xodimi" (xodim + i) — "xodi" lug'atda yo'q
        if (dict != null && !dict.contains(stem)) return null;
        for (String s : uz ? PERSON_UZ : PERSON_UZC) {
            if (stem.length() > s.length() && stem.endsWith(s)) return yes;
        }
        return null;
    }

    /** "yöqmi": joriy gapda "yoki" yo'q va oldingi so'z "-mi" bilan tugamaydi ("keladimi yoki yöqmi" — bog'langan savol). */
    private static boolean yoqmiOk(String head, Lang lang) {
        int from = 0;
        for (int i = head.length() - 1; i >= 0; i--) {
            char c = head.charAt(i);
            if (c == '.' || c == '!' || c == '?' || c == '\n' || c == '…') { from = i + 1; break; }
        }
        String mi = lang == Lang.UZ ? "mi" : "ми";
        String last = null;
        int i = from, n = head.length();
        while (i < n) {
            while (i < n && !wordChar(head.charAt(i))) i++;
            int a = i;
            while (i < n && wordChar(head.charAt(i))) i++;
            if (i <= a) continue;
            last = lang.canonical(lower(head.substring(a, i)));
            if (indexOf(YOKI, last, lang) >= 0) return false;
        }
        return last == null || !last.endsWith(mi);
    }
}
