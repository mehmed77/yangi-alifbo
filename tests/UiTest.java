package uz.yangialifbo.keyboard;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Klaviatura joylashuvlari (Layouts) va mavzular (Theme) testlari — Android'siz. */
public class UiTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static Layouts.Key find(Layouts.Layout l, String text) {
        for (List<Layouts.Key> row : l.rows)
            for (Layouts.Key k : row) if (k.code == Layouts.CHAR && text.equals(k.text)) return k;
        return null;
    }

    static boolean has(Layouts.Layout l, int code) {
        for (List<Layouts.Key> row : l.rows)
            for (Layouts.Key k : row) if (k.code == code) return true;
        return false;
    }

    static String rowText(List<Layouts.Key> row) {
        StringBuilder sb = new StringBuilder();
        for (Layouts.Key k : row) if (k.code == Layouts.CHAR) sb.append(k.text);
        return sb.toString();
    }

    public static void main(String[] a) {
        // --- qator yozuvi: harf + variantlar (surrogat juftlar ham)
        List<Layouts.Key> r = Layouts.row("s#şś a x🙂");
        expect(r.size() == 3, "row: 3 ta tugma");
        expect("s".equals(r.get(0).text) && "#".equals(r.get(0).alt) && r.get(0).more.length == 3, "row: s#şś");
        expect("ş".equals(r.get(0).more[1]), "row: 2-variant ş");
        expect(r.get(1).more == null && r.get(1).alt == null, "row: variantsiz tugma");
        expect("🙂".equals(r.get(2).alt), "row: emoji varianti (surrogat juft)");

        // --- O'zbekcha, raqamlar qatori bilan
        Layouts.Layout uz = Layouts.uzbek(true);
        expect(uz.numberRow && uz.rows.size() == 5, "uz: 5 qator");
        expect("1234567890".equals(rowText(uz.rows.get(0))), "uz: raqamlar qatori");
        expect(find(uz, "1").more == null, "raqam tugmalarida variant yo'q");
        expect("qwertyuiopö".equals(rowText(uz.rows.get(1))), "uz: 1-harf qatori: " + rowText(uz.rows.get(1)));
        expect("asdfghjklğ".equals(rowText(uz.rows.get(2))), "uz: 2-qator");
        expect("zxcvbnmç".equals(rowText(uz.rows.get(3))), "uz: 3-qator (ş pastki qatorda, D-042)");
        // D-060: pastki qator ?123 , ' [bo'sh joy] . ş Enter — 🌐 yo'q, tutuq vergul yonida, nuqta bo'sh joyning o'ngida
        List<Layouts.Key> ub = uz.rows.get(uz.rows.size() - 1);
        expect(ub.get(0).code == Layouts.TO_SYM && ",".equals(ub.get(1).text) && "'".equals(ub.get(2).text)
                && ub.get(3).code == Layouts.SPACE && ".".equals(ub.get(4).text) && "ş".equals(ub.get(5).text)
                && ub.get(6).code == Layouts.ENTER && ub.size() == 7, "uz: pastki qator ?123 , ' ␣ . ş ⏎");
        expect(contains(ub.get(4).more, "?"), "uz: nuqtada ? ! variantlari qoldi");
        for (Layouts.Key k : uz.rows.get(3)) if (k.code == Layouts.SHIFT || k.code == Layouts.DEL)
            expect(k.width == 1.5f, "uz: Shift va ⌫ kengaygan (1.5)");
        for (String c : new String[]{"ö", "ğ", "ş", "ç"}) expect(find(uz, c) != null, "uz: alohida tugma " + c);
        expect("%".equals(find(uz, "q").alt), "uz: q burchagida % (raqamlar qatori bor)");
        expect(contains(find(uz, "s").more, "ş"), "uz: s ni bosib turish — ş");
        expect(contains(find(uz, "g").more, "ğ"), "uz: g — ğ");
        expect(contains(find(uz, "c").more, "ç"), "uz: c — ç");
        expect(contains(find(uz, "o").more, "ó"), "uz: o — ó");
        expect(uz.letters(), "uz: harflar sahifasi");
        for (int code : new int[]{Layouts.SHIFT, Layouts.DEL, Layouts.SPACE, Layouts.ENTER, Layouts.TO_SYM})
            expect(has(uz, code), "uz: maxsus tugma " + code);
        expect(!has(uz, Layouts.GLOBE), "uz: 🌐 tugmasi yo'q — bo'sh joyni bosib turish (D-042)");
        expect(Layouts.EMOJI_HINT.equals(find(uz, ",").alt), "vergul — emoji");

        // --- raqamlar qatorisiz: raqamlar yuqori qator burchagida (eski tartib)
        Layouts.Layout uz4 = Layouts.uzbek(false);
        expect(!uz4.numberRow && uz4.rows.size() == 4, "uz: 4 qator");
        expect("1".equals(find(uz4, "q").alt) && "0".equals(find(uz4, "p").alt), "uz4: q→1, p→0");
        expect(contains(find(uz4, "q").more, "%"), "uz4: q variantlarida % ham bor");
        expect(find(uz4, "ö").more == null, "uz4: ö (11-tugma) raqamsiz");

        // --- rus: е burchagida doim ё
        Layouts.Layout ru = Layouts.russian(true), ru4 = Layouts.russian(false);
        expect("ё".equals(find(ru, "е").alt), "ru: е → ё (raqamlar qatori bilan)");
        expect("ё".equals(find(ru4, "е").alt) && contains(find(ru4, "е").more, "5"), "ru4: е → ё, 5 ham bor");
        expect("1".equals(find(ru4, "й").alt), "ru4: й → 1");
        expect("ъ".equals(find(ru, "ь").alt), "ru: ь → ъ");
        expect("йцукенгшщзх".equals(rowText(ru.rows.get(1))), "ru: 1-harf qatori");

        // --- ingliz: yangi alifbo harflari yo'q
        Layouts.Layout en = Layouts.english(true);
        for (String c : new String[]{"ö", "ğ", "ş", "ç"}) expect(find(en, c) == null, "en: " + c + " yo'q");
        expect("qwertyuiop".equals(rowText(en.rows.get(1))), "en: 1-harf qatori");

        // --- harflar takrorlanmaydi
        for (Layouts.Layout l : new Layouts.Layout[]{uz, uz4, ru, ru4, en, Layouts.english(false)}) {
            Set<String> seen = new HashSet<>();
            boolean dup = false;
            for (List<Layouts.Key> row : l.rows)
                for (Layouts.Key k : row) if (k.isLetter() && !seen.add(k.text)) dup = true;
            expect(!dup, l.id + ": harf takrorlanmaydi");
        }

        // --- belgilar va tahrirlash sahifalari
        Layouts.Layout sym = Layouts.symbols();
        expect(!sym.letters() && sym.rows.size() == 4 && has(sym, Layouts.TO_ABC) && has(sym, Layouts.EMOJI), "sym sahifasi");
        expect(contains(find(sym, "-").more, "—"), "sym: - → —");
        Layouts.Layout ed = Layouts.edit();
        for (int code : new int[]{Layouts.LEFT, Layouts.RIGHT, Layouts.UP, Layouts.DOWN, Layouts.HOME, Layouts.END,
                Layouts.SELECT, Layouts.SELECT_ALL, Layouts.COPY, Layouts.CUT, Layouts.PASTE, Layouts.TO_ABC, Layouts.DEL})
            expect(has(ed, code), "edit: tugma " + code);
        expect(!ed.letters(), "edit: harflar sahifasi emas");
        expect(Layouts.repeats(Layouts.LEFT) && Layouts.repeats(Layouts.DEL) && !Layouts.repeats(Layouts.COPY), "takrorlanadigan tugmalar");

        // --- mavzular
        for (String[] t : Theme.ALL) {
            for (boolean night : new boolean[]{false, true}) {
                Theme th = Theme.preset(t[0], night);
                checkTheme(th, t[0] + (night ? "/tun" : "/kun"));
            }
        }
        expect(Theme.preset(Theme.AUTO, false).light && !Theme.preset(Theme.AUTO, true).light, "auto: tizim rejimiga qarab");
        expect(Theme.preset(Theme.LIGHT, true).light, "light: tunda ham ochiq");
        expect(!Theme.preset(Theme.AMOLED, false).light && Theme.preset(Theme.AMOLED, false).bg == 0xFF000000, "amoled: qora fon");
        expect(Theme.preset("yoq-mavzu", false).light, "noma'lum id — auto");
        expect(Theme.ALL[0][0].equals(Theme.AUTO), "birinchi variant — tizimga mos");

        // Material You: soxta palitra (ton qancha katta — shuncha qorong'i)
        Theme.ToneSource fake = new Theme.ToneSource() {
            @Override public int tone(String palette, int tone) {
                int v = 255 - Math.min(255, tone * 255 / 1000);
                int tint = palette.startsWith("accent") ? 0x30 : 0;
                return 0xFF000000 | (Math.max(0, v - tint) << 16) | (v << 8) | Math.min(255, v + tint);
            }
        };
        checkTheme(Theme.dynamic(false, fake), "dynamic/kun");
        checkTheme(Theme.dynamic(true, fake), "dynamic/tun");
        expect(Theme.dynamic(false, fake).light && !Theme.dynamic(true, fake).light, "dynamic: kun/tun");

        moreChecks(uz, uz4, ru, ru4, en, sym, ed);

        // --- 1.3.0: TalkBack nomlari va parol maydonida o'chiq tugmalar
        java.util.Set<String> specialNames = new java.util.HashSet<>();
        int specials = 0;
        for (Layouts.Layout l : new Layouts.Layout[]{uz, uz4, Layouts.uzbekCyrillic(true), ru, ru4, en, sym, Layouts.symbols2(), ed,
                Layouts.numpad(Layouts.PAD_PHONE), Layouts.numpad(Layouts.PAD_NUMBER), Layouts.numpad(Layouts.PAD_DATE)}) {
            for (List<Layouts.Key> row : l.rows)
                for (Layouts.Key k : row) {
                    String d = Layouts.describe(k, false);
                    if (k.code == Layouts.GAP) { expect(d == null, "GAP — nomsiz"); continue; }
                    expect(d != null && !d.trim().isEmpty(), l.id + ": tugma nomi bor (kod " + k.code + ")");
                    String pd = Layouts.describe(k, true);
                    if (k.code == Layouts.CHAR) expect("Belgi".equals(pd), l.id + ": parolda harf aytilmaydi: " + k.text);
                    else expect(d.equals(pd), l.id + ": maxsus tugma nomi parolda ham o'sha");
                    if (k.code != Layouts.CHAR && specialNames.add(k.code + ":" + d)) specials++;
                }
        }
        java.util.Set<String> uniq = new java.util.HashSet<>();
        for (String s : specialNames) uniq.add(s.substring(s.indexOf(':') + 1));
        expect(uniq.size() == specials, "maxsus tugmalar nomlari takrorlanmaydi: " + specialNames);
        expect(Layouts.describe(new Layouts.Key(Layouts.HAND_SWAP, null, null, 1f), false) != null
                && Layouts.describe(new Layouts.Key(Layouts.HAND_FULL, null, null, 1f), false) != null, "bir qo'l tugmalari nomi");
        expect(Layouts.disabled(Layouts.COPY, true) && Layouts.disabled(Layouts.CUT, true), "parolda nusxa/kesish o'chiq");
        expect(!Layouts.disabled(Layouts.PASTE, true) && !Layouts.disabled(Layouts.SELECT_ALL, true) && !Layouts.disabled(Layouts.LEFT, true),
                "parolda qo'yish, hammasi, strelkalar ishlaydi");
        expect(!Layouts.disabled(Layouts.COPY, false) && !Layouts.disabled(Layouts.CUT, false), "oddiy maydonda nusxa/kesish yoqiq");
        // asboblar paneli nomlari — CandidateView: emoji, tahrirlash, Aa, bir qo'l, sozlamalar, yashirish (6 ta)
        expect(Layouts.TOOL_NAMES.length == 6, "asboblar nomlari soni 6");
        java.util.Set<String> tools = new java.util.HashSet<>(java.util.Arrays.asList(Layouts.TOOL_NAMES));
        expect(tools.size() == 6 && !tools.contains("") && !tools.contains(null), "asboblar nomlari bo'sh emas va takrorlanmaydi");

        a11yEdgeChecks();
        bottomRowChecks();

        System.out.println((total - fails) + "/" + total + " test o'tdi");
        if (fails > 0) System.exit(1);
    }

    /** Matn tugma fonida o'qiladigan bo'lsin (WCAG ≥ 4.5), tugma fondan farq qilsin, light bayrog'i fonga mos. */
    static void checkTheme(Theme t, String name) {
        expect(Theme.contrast(t.text, t.key) >= 4.5, name + ": matn/tugma kontrasti " + Theme.contrast(t.text, t.key));
        expect(Theme.contrast(t.text, t.keySpecial) >= 4.5, name + ": matn/maxsus tugma kontrasti");
        expect(Theme.contrast(t.onAccent, t.accent) >= 3.0, name + ": Enter belgisi kontrasti " + Theme.contrast(t.onAccent, t.accent));
        expect(Theme.contrast(t.hint, t.key) >= 2.5, name + ": burchak belgisi kontrasti " + Theme.contrast(t.hint, t.key));
        expect(t.key != t.bg && t.keyPressed != t.key, name + ": tugma fondan va bosilgan holatdan farq qiladi");
        expect(t.light == (Theme.luminance(t.bg) > 0.4), name + ": light bayrog'i fon yorqinligiga mos");
        expect((t.bg >>> 24) == 0xFF && (t.key >>> 24) == 0xFF, name + ": ranglar shaffof emas");
    }

    static int count(Layouts.Layout l, int code) {
        int n = 0;
        for (List<Layouts.Key> row : l.rows)
            for (Layouts.Key k : row) if (k.code == code) n++;
        return n;
    }

    static float rowWidth(List<Layouts.Key> row) {
        float s = 0;
        for (Layouts.Key k : row) s += k.width;
        return s;
    }

    /** Qo'shimcha tekshiruvlar: tugmalar tuzilishi, variantlar, sym2, mavzu id'lari. */
    /** 1.3.0 chekka holatlari: har bir kod uchun describe/disabled, bir qo'l tugmalari, uzc/ru, TOOL_NAMES ↔ CandidateView. */
    static void a11yEdgeChecks() {
        // Barcha maxsus kodlar (Layouts konstantalari): GAP dan boshqa hammasi nomli, nomlar har xil
        int[] codes = {Layouts.SHIFT, Layouts.DEL, Layouts.TO_SYM, Layouts.TO_ABC, Layouts.GLOBE, Layouts.SPACE,
                       Layouts.ENTER, Layouts.TO_SYM2, Layouts.EMOJI, Layouts.LEFT, Layouts.RIGHT, Layouts.UP,
                       Layouts.DOWN, Layouts.HOME, Layouts.END, Layouts.SELECT, Layouts.SELECT_ALL, Layouts.COPY,
                       Layouts.CUT, Layouts.PASTE, Layouts.HAND_SWAP, Layouts.HAND_FULL};
        Set<String> names = new HashSet<>();
        for (int c : codes) {
            String d = Layouts.describe(new Layouts.Key(c, null, null, 1f), false);
            String pd = Layouts.describe(new Layouts.Key(c, null, null, 1f), true);
            expect(d != null && !d.trim().isEmpty(), "describe: kod " + c + " nomli");
            expect(d != null && d.equals(pd), "describe: kod " + c + " parolda ham o'sha nom");
            expect(names.add(d), "describe: kod " + c + " nomi takrorlanmaydi: " + d);
            boolean dis = c == Layouts.COPY || c == Layouts.CUT;
            expect(Layouts.disabled(c, true) == dis, "disabled(parol): kod " + c + " — " + dis);
            expect(!Layouts.disabled(c, false), "disabled(oddiy): kod " + c + " yoqiq");
        }
        // -23..0 oralig'idagi har kod konstantalar ro'yxatida (yangi kod qo'shilsa — describe ham yangilansin)
        for (int c = Layouts.HAND_FULL; c <= Layouts.CHAR; c++) {
            if (c == Layouts.CHAR || c == Layouts.GAP) continue;
            boolean listed = false;
            for (int x : codes) if (x == c) listed = true;
            expect(listed, "kod " + c + " describe ro'yxatida");
        }
        // GAP va noma'lum kodlar — null (tugma emas)
        expect(Layouts.describe(new Layouts.Key(Layouts.GAP, null, null, 1f), false) == null, "GAP — null");
        expect(Layouts.describe(new Layouts.Key(Layouts.GAP, null, null, 1f), true) == null, "GAP parolda — null");
        int[] unknown = {-24, -100, 1, 7, 999, Integer.MIN_VALUE, Integer.MAX_VALUE};
        for (int c : unknown) {
            expect(Layouts.describe(new Layouts.Key(c, null, null, 1f), false) == null, "noma'lum kod " + c + " → null");
            expect(Layouts.describe(new Layouts.Key(c, null, null, 1f), true) == null, "noma'lum kod " + c + " parolda → null");
            expect(!Layouts.disabled(c, true) && !Layouts.disabled(c, false), "noma'lum kod " + c + " o'chiq emas");
        }
        expect(!Layouts.disabled(Layouts.CHAR, true) && !Layouts.disabled(Layouts.GAP, true), "parolda harf/GAP o'chiq emas");

        // Bir qo'l tugmalari (KeyboardView.handKeys bilan bir xil: Key(HAND_*, null, null, 1f))
        Layouts.Key swap = new Layouts.Key(Layouts.HAND_SWAP, null, null, 1f);
        Layouts.Key full = new Layouts.Key(Layouts.HAND_FULL, null, null, 1f);
        String sn = Layouts.describe(swap, true), fn = Layouts.describe(full, true);
        expect(sn != null && fn != null && !sn.equals(fn), "bir qo'l: ikki tugma nomi har xil (parolda ham)");
        expect(!Layouts.disabled(Layouts.HAND_SWAP, true) && !Layouts.disabled(Layouts.HAND_FULL, true), "bir qo'l tugmalari parolda ishlaydi");

        // uzc / ru / en: harf tugmasi nomi = uning matni, parolda "Belgi"; matnsiz CHAR yo'q
        Layouts.Layout[] letterPages = {Layouts.uzbekCyrillic(true), Layouts.uzbekCyrillic(false),
                                        Layouts.russian(true), Layouts.russian(false), Layouts.english(false)};
        String[] samples = {"ў", "ў", "щ", "ъ", "q"};
        for (int i = 0; i < letterPages.length; i++) {
            Layouts.Layout l = letterPages[i];
            Layouts.Key s = find(l, samples[i]);
            expect(s != null && samples[i].equals(Layouts.describe(s, false)), l.id + ": '" + samples[i] + "' nomi = matni");
            expect(s != null && "Belgi".equals(Layouts.describe(s, true)), l.id + ": '" + samples[i] + "' parolda Belgi");
            int chars = 0;
            for (List<Layouts.Key> row : l.rows)
                for (Layouts.Key k : row) if (k.code == Layouts.CHAR) {
                    chars++;
                    expect(k.text != null && !k.text.isEmpty(), l.id + ": CHAR matnsiz emas");
                    expect(!Layouts.disabled(k.code, true), l.id + ": harf parolda o'chiq emas: " + k.text);
                }
            expect(chars >= 26, l.id + ": harflar soni >= 26 (" + chars + ")");
        }
        // Tahrirlash sahifasida parolda aynan 2 tugma o'chiq (nusxa, kesish), qolganlari yoqiq
        int off = 0;
        for (List<Layouts.Key> row : Layouts.edit().rows) for (Layouts.Key k : row) if (Layouts.disabled(k.code, true)) off++;
        expect(off == 2, "tahrirlash sahifasi: parolda 2 tugma o'chiq (" + off + ")");

        // TOOL_NAMES tartibi CandidateView.TOOL_* bilan mos (manba matnidan o'qiladi — Android klassini kompilyatsiyasiz)
        java.io.File cv = new java.io.File("app/src/main/java/uz/yangialifbo/keyboard/CandidateView.java");
        String src = null;
        try { src = new String(java.nio.file.Files.readAllBytes(cv.toPath()), "UTF-8"); } catch (Exception e) { /* pastda xato */ }
        expect(src != null, "CandidateView.java o'qildi (testni repo ildizidan ishga tushiring)");
        if (src != null) {
            String[][] want = {{"TOOL_EMOJI", "Emoji"}, {"TOOL_EDIT", "Tahrir"}, {"TOOL_CONVERT", "Aa"},
                               {"TOOL_ONE_HAND", "qöl"}, {"TOOL_SETTINGS", "Sozlama"}, {"TOOL_HIDE", "yaşir"}};
            for (String[] w : want) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile(w[0] + "\\s*=\\s*(\\d+)").matcher(src);
                expect(m.find(), "CandidateView: " + w[0] + " topildi");
                if (!m.find(0)) continue;
                int idx = Integer.parseInt(m.group(1));
                expect(idx >= 0 && idx < Layouts.TOOL_NAMES.length && Layouts.TOOL_NAMES[idx].contains(w[1]),
                        "TOOL_NAMES[" + w[0] + "=" + idx + "] '" + w[1] + "' ni o'z ichiga oladi");
            }
            java.util.regex.Matcher icons = java.util.regex.Pattern.compile("TOOL_ICONS\\s*=\\s*\\{([^}]*)\\}").matcher(src);
            expect(icons.find() && icons.group(1).split(",").length == Layouts.TOOL_NAMES.length,
                    "TOOL_ICONS soni = TOOL_NAMES soni (slots() tools rejimida)");
        }
    }

    static void moreChecks(Layouts.Layout uz,Layouts.Layout uz4, Layouts.Layout ru, Layouts.Layout ru4,
                           Layouts.Layout en, Layouts.Layout sym, Layouts.Layout ed) {
        Layouts.Layout en4 = Layouts.english(false), sym2 = Layouts.symbols2();
        Layouts.Layout uzc = Layouts.uzbekCyrillic(true), uzc4 = Layouts.uzbekCyrillic(false);
        Layouts.Layout[] all = {uz, uz4, uzc, uzc4, ru, ru4, en, en4, sym, sym2, ed};

        // --- har sahifada: qatorlar bo'sh emas, kengliklar musbat, tugma tuzilishi to'g'ri
        for (Layouts.Layout l : all) {
            String n = l.id + (l.numberRow ? "+raqam" : "");
            expect(!l.rows.isEmpty(), n + ": qatorlar bor");
            for (int ri = 0; ri < l.rows.size(); ri++) {
                List<Layouts.Key> row = l.rows.get(ri);
                expect(!row.isEmpty() && rowWidth(row) > 0, n + ": " + ri + "-qator kengligi musbat");
                for (Layouts.Key k : row) {
                    String kn = n + " [" + (k.text != null ? k.text : String.valueOf(k.code)) + "]";
                    expect(k.width > 0, kn + ": kenglik musbat");
                    if (k.code == Layouts.CHAR) expect(k.text != null && !k.text.isEmpty(), kn + ": CHAR matni bor");
                    else expect(k.text == null && k.more == null, kn + ": maxsus tugmada matn/variant yo'q");
                    // burchakdagi belgi = 1-variant (alt va more birga bor yoki birga yo'q)
                    expect((k.alt == null) == (k.more == null), kn + ": alt va more birga");
                    if (k.more != null) {
                        expect(k.more.length > 0 && k.alt.equals(k.more[0]), kn + ": alt == more[0]");
                        // variantlar oynasi ekranga sig'sin (katak 36–48 dp, ~360 dp kenglik)
                        expect(k.more.length <= 7, kn + ": variantlar 7 tadan ko'p emas");
                        boolean bad = false;
                        for (int i = 0; i < k.more.length; i++) {
                            if (k.more[i] == null || k.more[i].isEmpty()) bad = true;
                            // KeyboardView.indexOf katta/kichik harfni farqlamaydi — bunday juftlar bo'lmasin
                            for (int j = 0; j < i; j++) if (k.more[i].equalsIgnoreCase(k.more[j])) bad = true;
                        }
                        expect(!bad, kn + ": variantlar bo'sh emas va (registrsiz) takrorlanmaydi");
                    }
                }
            }
        }

        // --- harflar sahifalari: maxsus tugmalar bittadan, harf qatorlari bir xil kenglikda (tugmalar teng)
        for (Layouts.Layout l : new Layouts.Layout[]{uz, uz4, uzc, uzc4, ru, ru4, en, en4}) {
            String n = l.id + (l.numberRow ? "+raqam" : "");
            expect(l.letters(), n + ": letters()");
            for (int code : new int[]{Layouts.SHIFT, Layouts.DEL, Layouts.SPACE, Layouts.ENTER, Layouts.TO_SYM})
                expect(count(l, code) == 1, n + ": maxsus tugma bittadan " + code);
            expect(count(l, Layouts.GLOBE) == 0, n + ": 🌐 tugmasi yo'q (D-042)");
            List<Layouts.Key> lb = l.rows.get(l.rows.size() - 1);
            expect(",".equals(lb.get(1).text) && ".".equals(lb.get(4).text) && lb.get(3).code == Layouts.SPACE, n + ": nuqta bo'sh joyning o'ngida (D-060)");
            expect(count(l, Layouts.EMOJI) == 0 && count(l, Layouts.TO_ABC) == 0, n + ": EMOJI/ABC tugmasi yo'q (vergul orqali)");
            int first = l.numberRow ? 1 : 0;
            float w0 = rowWidth(l.rows.get(first));
            for (int ri = first; ri < first + 3; ri++)
                expect(Math.abs(rowWidth(l.rows.get(ri)) - w0) < 1e-4, n + ": " + ri + "-qator kengligi " + rowWidth(l.rows.get(ri)) + " ≠ " + w0);
            expect(l.rows.size() == (l.numberRow ? 5 : 4), n + ": qatorlar soni");
            if (l.numberRow) expect("1234567890".equals(rowText(l.rows.get(0))), n + ": raqamlar qatori");
            // vergul: harflar sahifasida bosib turish — emoji (variantlar oynasi emas)
            expect(Layouts.EMOJI_HINT.equals(find(l, ",").alt) && find(l, ",").more.length == 1, n + ": vergul — faqat emoji");
        }

        // --- raqamlar qatorisiz: yuqori qatorda 1..9,0 tartib bilan burchakda
        Layouts.Layout[] l4 = {uz4, en4, ru4, uzc4};
        for (int t = 0; t < l4.length; t++) {
            List<Layouts.Key> top = l4[t].rows.get(0);
            for (int i = 0; i < 10; i++) {
                Layouts.Key k = top.get(i);
                String d = String.valueOf((char) ('0' + (i + 1) % 10));
                if ("е".equals(k.text)) expect("ё".equals(k.alt) && d.equals(k.more[1]), "ru4: е → ё, keyin " + d);
                else expect(d.equals(k.alt), l4[t].id + "4: " + k.text + " → " + d + " (bor: " + k.alt + ")");
            }
        }
        expect(find(en4, "q").more.length == 2 && "%".equals(find(en4, "q").more[1]), "en4: q → 1, %");
        // raqamlar qatori bo'lsa — harf tugmalarida raqam yo'q
        for (Layouts.Layout l : new Layouts.Layout[]{uz, uzc, ru, en})
            for (int ri = 1; ri < l.rows.size(); ri++)
                for (Layouts.Key k : l.rows.get(ri))
                    if (k.more != null) for (String m : k.more)
                        expect(!(m.length() == 1 && Character.isDigit(m.charAt(0))), l.id + ": " + k.text + " variantida raqam " + m);

        // --- o'zbek kirill (D-025): 12 ustun, ҳ ғ qator oxirida, uzoq bosish е→ё ш→щ ь→ъ
        expect("йцукенгшўзхҳ".equals(rowText(uzc.rows.get(1))), "uzc: 1-harf qatori " + rowText(uzc.rows.get(1)));
        expect("фқвапролджэғ".equals(rowText(uzc.rows.get(2))), "uzc: 2-qator " + rowText(uzc.rows.get(2)));
        expect("ячсмитьбю".equals(rowText(uzc.rows.get(3))), "uzc: 3-qator");
        expect("ё".equals(find(uzc, "е").alt), "uzc: е → ё");
        expect(contains(find(uzc, "ш").more, "щ"), "uzc: ш → щ");
        expect("ъ".equals(find(uzc, "ь").alt), "uzc: ь → ъ");
        expect(find(uzc, "ъ") != null, "uzc: ъ pastki qatorda (tutuq)");
        for (String c : new String[]{"ы", "щ"}) expect(find(uzc, c) == null, "uzc: " + c + " tugmasi yo'q (o'zbek alifbosida yo'q)");
        expect("uzc".equals(uzc.id) && uzc.letters(), "uzc: id va letters()");

        // --- row(): ortiqcha bo'sh joylar, bitta belgi, surrogat juft harf sifatida
        List<Layouts.Key> r = Layouts.row("  a   b#  ");
        expect(r.size() == 2 && "a".equals(r.get(0).text) && "#".equals(r.get(1).alt), "row: chetdagi va ketma-ket bo'sh joylar");
        r = Layouts.row("🙂😀😁");
        expect(r.size() == 1 && "🙂".equals(r.get(0).text) && r.get(0).more.length == 2 && "😁".equals(r.get(0).more[1]),
                "row: surrogat juft — tugma matni va variantlari");
        r = Layouts.row("x");
        expect(r.size() == 1 && r.get(0).more == null && r.get(0).width == 1f && r.get(0).code == Layouts.CHAR, "row: bitta harf");

        // --- sym va sym2
        expect(has(sym, Layouts.TO_SYM2) && !has(sym, Layouts.GLOBE) && !has(sym, Layouts.SHIFT), "sym: =\\< bor, 🌐/shift yo'q");
        expect(!sym2.letters() && sym2.rows.size() == 4, "sym2: 4 qator, harflar sahifasi emas");
        for (int code : new int[]{Layouts.TO_SYM, Layouts.DEL, Layouts.TO_ABC, Layouts.EMOJI, Layouts.SPACE, Layouts.ENTER})
            expect(count(sym2, code) == 1, "sym2: maxsus tugma bittadan " + code);
        expect(!has(sym2, Layouts.TO_SYM2) && !has(sym2, Layouts.GLOBE), "sym2: o'ziga qaytish yo'q");
        expect(contains(find(sym2, "€").more, "₽") && contains(find(sym2, "=").more, "≠"), "sym2: € → ₽, = → ≠");
        expect(";".equals(find(sym2, ",").alt), "sym2: vergul → ;");
        // sym ↔ sym2 belgilari takrorlanmaydi (tugma matni bo'yicha; vergul/nuqta pastki qatorda ikkalasida ham bor)
        Set<String> symTexts = new HashSet<>();
        for (List<Layouts.Key> row : sym.rows) for (Layouts.Key k : row) if (k.code == Layouts.CHAR) symTexts.add(k.text);
        for (int ri = 0; ri < 3; ri++)
            for (Layouts.Key k : sym2.rows.get(ri))
                if (k.code == Layouts.CHAR) expect(!symTexts.contains(k.text), "sym2: '" + k.text + "' sym sahifasida ham bor");

        // --- tahrirlash: belgi tugmalari yo'q, faqat buyruqlar
        expect(count(ed, Layouts.CHAR) == 0, "edit: harf/belgi tugmasi yo'q");
        expect(!Layouts.repeats(Layouts.ENTER) && !Layouts.repeats(Layouts.SPACE) && !Layouts.repeats(Layouts.CHAR)
                && !Layouts.repeats(Layouts.SELECT) && !Layouts.repeats(Layouts.PASTE)
                && Layouts.repeats(Layouts.UP) && Layouts.repeats(Layouts.DOWN) && Layouts.repeats(Layouts.RIGHT),
                "repeats: faqat ⌫ va strelkalar");

        // --- Theme.ALL: id'lar takrorlanmaydi, nomi bor, har biri preset'da tanib olinadi
        Set<String> ids = new HashSet<>();
        for (String[] t : Theme.ALL) {
            expect(t.length == 2 && t[1] != null && !t[1].isEmpty(), t[0] + ": nomi bor");
            expect(ids.add(t[0]), t[0] + ": id takrorlanmaydi");
            for (boolean night : new boolean[]{false, true}) {
                Theme th = Theme.preset(t[0], night);
                // DYNAMIC — Android 12 dan past (yoki preset orqali) — AUTO'ga tushadi
                String want = Theme.DYNAMIC.equals(t[0]) ? Theme.AUTO : t[0];
                expect(want.equals(th.id), t[0] + (night ? "/tun" : "/kun") + ": preset id = " + th.id);
            }
        }
        expect(ids.contains(Theme.DYNAMIC) && ids.contains(Theme.LIGHT) && ids.contains(Theme.DARK)
                && ids.contains(Theme.AMOLED) && ids.contains(Theme.BLUE), "ALL: barcha mavzular ro'yxatda");
        expect(Theme.preset(null, true) != null && !Theme.preset(null, true).light, "preset(null) — auto, xato bermaydi");
        expect(Theme.preset(Theme.DARK, false).id.equals(Theme.DARK) && !Theme.preset(Theme.DARK, false).light, "dark: kunduzi ham qorong'i");
        expect(Math.abs(Theme.contrast(0xFF000000, 0xFFFFFFFF) - 21.0) < 0.01 && Math.abs(Theme.contrast(0xFF777777, 0xFF777777) - 1.0) < 1e-9,
                "contrast: qora/oq = 21, bir xil = 1");
    }

    /** Tugma markazi qator boshidan (qator kengligi ulushida) — qatorlar orasida "ustma-ust"ni solishtirish uchun. */
    static float centerFrac(List<Layouts.Key> row, Layouts.Key key) {
        float x = 0;
        for (Layouts.Key k : row) {
            if (k == key) return (x + k.width / 2) / rowWidth(row);
            x += k.width;
        }
        return -1;
    }

    static boolean same(String[] a, String[] b) {
        if (a == null || b == null) return a == b;
        return java.util.Arrays.equals(a, b);
    }

    /** 1.5.1 (D-042), D-060: pastki qator ?123 , belgi [bo'sh joy] . [ş] ⏎ — 🌐 yo'q, variantlar saqlangan, ş ç ostida. */
    static void bottomRowChecks() {
        Layouts.Layout[] letters = {Layouts.uzbek(true), Layouts.uzbek(false), Layouts.uzbekCyrillic(true),
                Layouts.uzbekCyrillic(false), Layouts.russian(true), Layouts.russian(false), Layouts.english(true), Layouts.english(false)};
        for (Layouts.Layout l : letters) {
            String n = "1.5.1 " + l.id + (l.numberRow ? "+raqam" : "");
            boolean uz = "uz".equals(l.id);
            List<Layouts.Key> b = l.rows.get(l.rows.size() - 1);
            expect(b.size() == (uz ? 7 : 6), n + ": pastki qatorda " + (uz ? 7 : 6) + " tugma (" + b.size() + ")");
            if (b.size() < 6) continue;
            expect(b.get(0).code == Layouts.TO_SYM && b.get(0).width == 1.5f, n + ": ?123 chapda, 1.5");
            expect(",".equals(b.get(1).text) && Layouts.EMOJI_HINT.equals(b.get(1).alt), n + ": vergul (bosib turilsa — emoji)");
            Layouts.Key dot = b.get(4);
            expect(".".equals(dot.text) && same(dot.more, new String[]{"?", "!", "…", ":"}) && "?".equals(dot.alt),
                    n + ": nuqta variantlari ? ! … : (tartib bilan) saqlangan");
            expect(b.get(3).code == Layouts.SPACE && b.get(3).width == (uz ? 4f : 5f), n + ": bo'sh joy kengligi " + (uz ? 4 : 5));
            Layouts.Key extra = b.get(2);
            if (uz || "en".equals(l.id)) expect("'".equals(extra.text), n + ": tutuq ' vergul va bo'sh joy orasida");
            else expect("ъ".equals(extra.text) && extra.more == null, n + ": ъ vergul va bo'sh joy orasida, variantsiz");
            if (uz) expect(same(extra.more, new String[]{"ʼ", "‘", "’"}), n + ": ' variantlari ʼ ‘ ’ saqlangan");
            if ("en".equals(l.id)) expect(same(extra.more, new String[]{"\""}), n + ": en ' variantida \"");
            Layouts.Key last = b.get(b.size() - 1);
            expect(last.code == Layouts.ENTER && last.width == 1.5f, n + ": Enter o'ngda, 1.5");
            expect(rowWidth(b) == 11f, n + ": pastki qator kengligi 11 (avvalgidek): " + rowWidth(b));
            for (Layouts.Key k : b) expect(k.code != Layouts.GLOBE && k.code != Layouts.EMOJI, n + ": pastki qatorda 🌐/emoji tugmasi yo'q");
            if (uz) {
                Layouts.Key sh = b.get(5);
                expect("ş".equals(sh.text) && sh.more == null && sh.alt == null && sh.isLetter(), n + ": ş — harf tugmasi, variantsiz");
                int cnt = 0;
                for (List<Layouts.Key> row : l.rows) for (Layouts.Key k : row) if (k.code == Layouts.CHAR && "ş".equals(k.text)) cnt++;
                expect(cnt == 1, n + ": ş bitta tugma (" + cnt + ")");
                expect(contains(find(l, "s").more, "ş"), n + ": s ni bosib turish — ş (ikkinchi yo'l) qoldi");
                // 3-qator: ⇧ 1.5 + 8 harf + ⌫ 1.5 = 11 — boshqa harf qatorlari bilan teng
                List<Layouts.Key> r3 = l.rows.get(l.rows.size() - 2);
                expect(r3.get(0).code == Layouts.SHIFT && r3.get(r3.size() - 1).code == Layouts.DEL && rowWidth(r3) == 11f,
                        n + ": 3-qator ⇧ … ⌫, kengligi 11");
                // ş aynan ç ostida (markazlar bir xil) — tegish dekoderida ular vertikal qo'shni
                Layouts.Key c = find(l, "ç");
                float fc = centerFrac(r3, c), fs = centerFrac(b, sh);
                expect(fc > 0 && Math.abs(fc - fs) < 1e-4, n + ": ş ç ostida (" + fc + " / " + fs + ")");
            }
        }
        // 🌐 tugmasi endi hech qaysi sahifada yo'q (AlifboIME.onKey GLOBE — faqat eski yo'l)
        Layouts.Layout[] others = {Layouts.symbols(), Layouts.symbols2(), Layouts.edit(),
                Layouts.numpad(Layouts.PAD_NUMBER), Layouts.numpad(Layouts.PAD_PHONE), Layouts.numpad(Layouts.PAD_DATE)};
        for (Layouts.Layout l : others) {
            expect(!l.letters(), "1.5.1 " + l.id + ": letters()=false — bo'sh joyni bosib turish tilni almashtirmaydi (tanlash oynasi)");
            expect(count(l, Layouts.GLOBE) == 0, "1.5.1 " + l.id + ": 🌐 yo'q");
        }
        // Belgilar sahifasi pastki qatori o'zgarmagan: ABC , emoji ␣ . ⏎
        List<Layouts.Key> sb = Layouts.symbols().rows.get(3);
        expect(sb.get(0).code == Layouts.TO_ABC && sb.get(2).code == Layouts.EMOJI && sb.get(3).code == Layouts.SPACE
                && same(sb.get(4).more, new String[]{"?", "!", "…", ":"}), "1.5.1 sym: pastki qator o'zgarmagan");
        // TalkBack nomlari
        String sp = Layouts.describe(new Layouts.Key(Layouts.SPACE, null, null, 4f), false);
        expect(sp.startsWith("Böşliq") && sp.contains("til"), "1.5.1 TalkBack: bo'sh joy nomida bosib turish aytiladi: " + sp);
        expect(sp.equals(Layouts.describe(new Layouts.Key(Layouts.SPACE, null, null, 4f), true)), "1.5.1 TalkBack: parolda ham o'sha nom");
        Layouts.Key sh = find(Layouts.uzbek(false), "ş");
        expect(sh != null && "ş".equals(Layouts.describe(sh, false)) && "Belgi".equals(Layouts.describe(sh, true)),
                "1.5.1 TalkBack: ş — harfning o'zi, parolda \"Belgi\"");
        // Bo'sh joy takrorlanmaydi — uzoq bosish bir marta ishlaydi (longPressTask repeats() bo'lmasa qayta qo'yilmaydi)
        expect(!Layouts.repeats(Layouts.SPACE), "1.5.1 bo'sh joy repeats() emas — til faqat bir marta almashadi");
    }

    static boolean contains(String[] a, String s) {
        if (a == null) return false;
        for (String x : a) if (x.equals(s)) return true;
        return false;
    }
}
