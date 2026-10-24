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
        expect("zxcvbnmşç".equals(rowText(uz.rows.get(3))), "uz: 3-qator");
        for (String c : new String[]{"ö", "ğ", "ş", "ç"}) expect(find(uz, c) != null, "uz: alohida tugma " + c);
        expect("%".equals(find(uz, "q").alt), "uz: q burchagida % (raqamlar qatori bor)");
        expect(contains(find(uz, "s").more, "ş"), "uz: s ni bosib turish — ş");
        expect(contains(find(uz, "g").more, "ğ"), "uz: g — ğ");
        expect(contains(find(uz, "c").more, "ç"), "uz: c — ç");
        expect(contains(find(uz, "o").more, "ó"), "uz: o — ó");
        expect(uz.letters(), "uz: harflar sahifasi");
        for (int code : new int[]{Layouts.SHIFT, Layouts.DEL, Layouts.SPACE, Layouts.ENTER, Layouts.GLOBE, Layouts.TO_SYM})
            expect(has(uz, code), "uz: maxsus tugma " + code);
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
    static void moreChecks(Layouts.Layout uz, Layouts.Layout uz4, Layouts.Layout ru, Layouts.Layout ru4,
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
            for (int code : new int[]{Layouts.SHIFT, Layouts.DEL, Layouts.SPACE, Layouts.ENTER, Layouts.GLOBE, Layouts.TO_SYM})
                expect(count(l, code) == 1, n + ": maxsus tugma bittadan " + code);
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

    static boolean contains(String[] a, String s) {
        if (a == null) return false;
        for (String x : a) if (x.equals(s)) return true;
        return false;
    }
}
