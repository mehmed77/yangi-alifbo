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
