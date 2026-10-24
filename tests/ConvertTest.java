package uz.yangialifbo.keyboard;

/** "Aa" konvertor (Transliterator) va maydon turlari (Fields) testlari — Android'siz. */
public class ConvertTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static void conv(String in, String want) {
        String got = Transliterator.convert(in);
        expect(want.equals(got), in + " -> " + got + " (kutilgan: " + want + ")");
    }

    public static void main(String[] a) {
        // --- kirill: asosiy harflar
        conv("Тошкент", "Toşkent");
        conv("Ўзбекистон", "Özbekiston");
        conv("ғалаба", "ğalaba");
        conv("Шаҳзод", "Şahzod");
        conv("Чарос", "Çaros");
        conv("қишлоқ", "qişloq");
        conv("хат ва ҳат", "xat va hat");
        conv("жўжа", "jöja");
        conv("щётка", "şyotka");
        conv("ўғил", "öğil");
        conv("Ғулом", "Ğulom");
        // е: so'z boshida, unlidan, ъ/ь dan keyin — ye
        conv("ер", "yer");
        conv("Ер", "Yer");
        conv("поезд", "poyezd");
        conv("кетди", "ketdi");
        conv("объект", "ob'yekt");
        conv("съезд", "s'yezd");
        conv("Европа", "Yevropa");
        conv("мен", "men");
        // ё ю я
        conv("ёмғир", "yomğir");
        conv("Ёқуб", "Yoqub");
        conv("актёр", "aktyor");
        conv("юлдуз", "yulduz");
        conv("Юнус", "Yunus");
        conv("яхши", "yaxşi");
        conv("дунё", "dunyo");
        // ц
        conv("цирк", "sirk");
        conv("Цех", "Sex");
        conv("милиция", "militsiya");
        conv("концерт", "konsert");
        // ъ ь ы э
        conv("маъно", "ma'no");
        conv("мўъжиза", "mö'jiza");
        conv("альбом", "albom");
        conv("тыква", "tikva");
        conv("эртак", "ertak");
        // сҳ — tutuq bilan, ş bo'lib qolmasin
        conv("Исҳоқ", "Is'hoq");
        conv("исҳол", "is'hol");
        // katta harflar
        conv("ЯНГИ", "YANGI");
        conv("ЮНУС", "YUNUS");
        conv("ШАҲАР", "ŞAHAR");
        conv("ЁШЛИК", "YOŞLIK");
        conv("Я", "Ya");
        conv("ЎЗБЕКИСТОН ЧЕМПИОН", "ÖZBEKISTON ÇEMPION");
        // gap, tinish belgilari, raqamlar
        conv("Ассалому алайкум, дўстим! Қалайсиз?", "Assalomu alaykum, döstim! Qalaysiz?");
        conv("2024 йил 1-сентябрь", "2024 yil 1-sentyabr");
        conv("«Ўткан кунлар»", "«Ötkan kunlar»");

        // --- eski lotin
        conv("O'zbekiston", "Özbekiston");
        conv("o‘zbek tili", "özbek tili");
        conv("Toshkent shahri", "Toşkent şahri");
        conv("g'alaba", "ğalaba");
        conv("G'ulom", "Ğulom");
        conv("choy", "çoy");
        conv("CHOY", "ÇOY");
        conv("SHAHAR", "ŞAHAR");
        conv("Is'hoq", "Is'hoq");                 // tutuq — almashmaydi
        conv("ma'no", "ma'no");
        // aralash
        conv("Salom, Тошкент!", "Salom, Toşkent!");
        conv("Тошкент va Samarqand shahri", "Toşkent va Samarqand şahri");
        // yangi alifbo — o'zgarmaydi
        conv("Özbekiston Respublikasi, Toşkent şahri", "Özbekiston Respublikasi, Toşkent şahri");
        conv("", "");
        // sayt manzili va email — tegilmaydi
        conv("https://shop.uz/chat", "https://shop.uz/chat");
        conv("Yozing: shahzod@mail.uz rahmat", "Yozing: shahzod@mail.uz rahmat");
        conv("www.shahar.uz sayti", "www.shahar.uz sayti");
        conv("сайт: https://gov.uz/ru ва шаҳар", "sayt: https://gov.uz/ru va şahar");
        // ko'p qatorli matn
        conv("Салом\nШаҳзод", "Salom\nŞahzod");
        // kursor uchun: prefiks o'girilgani butunning boshi bilan bir xil (uzunlik mos)
        String full = "Тошкент шаҳри, o'zbek tili";
        for (int i = 0; i <= full.length(); i++) {
            String pre = Transliterator.convert(full.substring(0, i)), all = Transliterator.convert(full);
            boolean pairSplit = i > 0 && i < full.length() && Engine.combine(full.charAt(i - 1), full.charAt(i)) != 0;
            if (!pairSplit) expect(all.startsWith(pre), "prefiks " + i + ": " + pre);
        }

        // --- kirill → lotin qoidalari (1.1.0, alohida to'plam — kamida 40 ta)
        int before = total;
        // е: so'z boshida va unlidan keyin → ye; undoshdan keyin → e
        conv("ер", "yer"); conv("ел", "yel"); conv("енгил", "yengil"); conv("етти", "yetti"); conv("Елка", "Yelka");
        conv("поезд", "poyezd"); conv("оилаедим", "oilayedim"); conv("уени", "uyeni");
        conv("мен", "men"); conv("кел", "kel"); conv("бер", "ber"); conv("сен", "sen"); conv("келди", "keldi");
        // ц: unlidan keyin → ts, aks holda → s
        conv("сирк", "sirk"); conv("цирк", "sirk"); conv("милиция", "militsiya"); conv("акция", "aksiya");
        conv("лицей", "litsey"); conv("концерт", "konsert"); conv("станция", "stansiya");
        // ё / ю / я
        conv("ёз", "yoz"); conv("йўл", "yöl"); conv("юрак", "yurak"); conv("ярим", "yarim"); conv("дарё", "daryo");
        conv("аёл", "ayol"); conv("Ёшлар", "Yoşlar"); conv("Юлдуз", "Yulduz"); conv("Яхши", "Yaxşi");
        // ъ → ' (tutuq), ь tushib qoladi
        conv("маъно", "ma'no"); conv("санъат", "san'at"); conv("таъсир", "ta'sir"); conv("мўъжиза", "mö'jiza");
        conv("мебель", "mebel"); conv("секретарь", "sekretar"); conv("июль", "iyul");
        // ў ғ ш ч
        conv("ўғил", "öğil"); conv("тоғ", "toğ"); conv("шаҳар", "şahar"); conv("чой", "çoy"); conv("ўқиш", "öqiş");
        conv("Ғалаба", "Ğalaba"); conv("Ўрик", "Örik"); conv("Чорсу", "Çorsu");
        // сҳ → s'h (Is'hoq — "sh" ş bo'lib o'qilmasin)
        conv("Исҳоқ", "Is'hoq"); conv("асҳоб", "as'hob"); conv("исҳол", "is'hol");
        // katta harflar
        conv("ШАҲАР", "ŞAHAR"); conv("Шаҳар", "Şahar"); conv("ЁЗУВ", "YOZUV"); conv("Ёзув", "Yozuv"); conv("ЮЛДУЗ", "YULDUZ");
        conv("ЧОЙ", "ÇOY"); conv("ИСҲОҚ", "IS'HOQ"); conv("ЕР", "YER");
        expect(total - before >= 40, "kirill qoidalari to'plami ≥ 40 ta: " + (total - before));
        System.out.println("kirill → lotin: " + (total - before) + " ta qoida testi");

        // --- yozish paytida (Ўзбекча klaviaturasi, "lotinda chiqsin" rejimi): oldingi belgi — maydondagi lotin matn
        expect("ye".equals(Transliterator.typed((char) 0, 'е', false)), "typed: matn boshida е → ye");
        expect("ye".equals(Transliterator.typed(' ', 'е', false)), "typed: bo'sh joydan keyin е → ye");
        expect("ye".equals(Transliterator.typed('o', 'е', false)), "typed: unlidan (lotin o) keyin е → ye");
        expect("e".equals(Transliterator.typed('k', 'е', false)), "typed: undoshdan keyin е → e");
        expect("ye".equals(Transliterator.typed('\'', 'е', false)), "typed: tutuqdan keyin е → ye (ob'yekt)");
        expect("ts".equals(Transliterator.typed('i', 'ц', false)) && "s".equals(Transliterator.typed('n', 'ц', false)), "typed: ц");
        expect("'h".equals(Transliterator.typed('s', 'ҳ', false)) && "h".equals(Transliterator.typed('a', 'ҳ', false)), "typed: сҳ → s'h");
        expect("'H".equals(Transliterator.typed('S', 'Ҳ', true)), "typed: СҲ (caps) → S'H");
        expect("Yo".equals(Transliterator.typed((char) 0, 'Ё', false)) && "YO".equals(Transliterator.typed((char) 0, 'Ё', true)), "typed: Ё — Yo / YO (caps lock)");
        expect("Ş".equals(Transliterator.typed((char) 0, 'Ш', false)) && "ö".equals(Transliterator.typed('t', 'ў', false)), "typed: Ш → Ş, ў → ö");
        expect("'".equals(Transliterator.typed('a', 'ъ', false)) && "".equals(Transliterator.typed('l', 'ь', false)), "typed: ъ → ', ь → (yo'q)");
        expect("7".equals(Transliterator.typed('a', '7', false)) && ",".equals(Transliterator.typed('a', ',', false)), "typed: raqam va belgi o'zgarmaydi");
        // ketma-ket yozish butun so'z o'girilganiga teng
        String[] words = {"Тошкент", "поезд", "милиция", "Исҳоқ", "маъно", "ёмғир", "ўғил", "объект"};
        for (String w : words) {
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < w.length(); i++) {
                char prev = out.length() == 0 ? 0 : out.charAt(out.length() - 1);
                out.append(Transliterator.typed(prev, w.charAt(i), false));
            }
            expect(out.toString().equals(Transliterator.convert(w)), "typed ketma-ket = convert: " + w + " → " + out);
        }

        // --- maydon turlari (android.text.InputType qiymatlari)
        int TEXT = 1, NUMBER = 2, PHONE = 3, DATETIME = 4;
        int PERSON = TEXT | 0x60, EMAIL = TEXT | 0x20, WEB_EMAIL = TEXT | 0xD0, URI = TEXT | 0x10, FILTER = TEXT | 0xB0,
            PASS = TEXT | 0x80, VPASS = TEXT | 0x90, WPASS = TEXT | 0xE0, NPASS = NUMBER | 0x10, POSTAL = TEXT | 0x70;
        int CAP_WORDS = 0x2000, MULTI = 0x20000;
        // almashtirish yoqiq
        expect(Fields.convertAllowed(TEXT), "oddiy matn — almashtirish");
        expect(Fields.convertAllowed(TEXT | MULTI | CAP_WORDS), "ko'p qatorli matn");
        expect(Fields.convertAllowed(PERSON), "ism maydoni — almashtirish YOQIQ (Şahzod)");
        expect(Fields.convertAllowed(PERSON | CAP_WORDS), "ism + bosh harf");
        expect(Fields.convertAllowed(0), "turi berilmagan (TYPE_NULL) — yoqiq");
        expect(Fields.convertAllowed(0x202060), "Contacts ism maydoni (sinfsiz, PERSON_NAME) — yoqiq");
        expect(Fields.convertAllowed(POSTAL), "pochta manzili — yoqiq");
        expect(Fields.convertAllowed(FILTER), "filtr — yoqiq");
        // almashtirish o'chiq
        for (int t : new int[]{EMAIL, WEB_EMAIL, URI, PASS, VPASS, WPASS, NPASS, NUMBER, PHONE, DATETIME, NUMBER | 0x1000})
            expect(!Fields.convertAllowed(t), "almashtirish o'chiq: 0x" + Integer.toHexString(t));
        expect(!Fields.convertAllowed(0x20), "sinfsiz email — o'chiq");
        // parol
        for (int t : new int[]{PASS, VPASS, WPASS, NPASS, 0x80, 0x90, 0xE0}) expect(Fields.password(t), "parol: 0x" + Integer.toHexString(t));
        for (int t : new int[]{TEXT, PERSON, EMAIL, NUMBER, 0, 0x10}) expect(!Fields.password(t), "parol emas: 0x" + Integer.toHexString(t));
        // texnik (takliflar va o'rganish yo'q) — avvalgidek
        for (int t : new int[]{EMAIL, WEB_EMAIL, URI, FILTER, 0, 0x202060, NUMBER, PHONE}) expect(Fields.technical(t), "texnik: 0x" + Integer.toHexString(t));
        for (int t : new int[]{TEXT, PERSON, POSTAL, TEXT | MULTI}) expect(!Fields.technical(t), "texnik emas: 0x" + Integer.toHexString(t));

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }
}
