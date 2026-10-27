package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 1.6.0 F2: noto'g'ri joylashuvda yozilgan so'z — LayoutSwap (ghbdtn → привет, ыфдщь → salom), faqat taklif.
 *   java ... LayoutSwapTest <assets>
 */
public class LayoutSwapTest {
    static int total, fails;
    static void expect(boolean ok, String msg) { total++; if (!ok) { fails++; System.out.println("XATO: " + msg); } }

    static File assets;

    static InputStream open(String name) throws IOException { return new FileInputStream(new File(assets, name)); }

    static LayoutSwap.Words words(Lang l) throws IOException {
        try (InputStream in = open("swap_" + l.id + ".txt")) { return LayoutSwap.Words.load(in); }
    }

    /** swap_<til>.txt dan so'zlar va darajasi (front coding ochiladi) — testlar uchun. */
    static List<String[]> list(Lang l) throws IOException {
        List<String[]> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(open("swap_" + l.id + ".txt"), "UTF-8"))) {
            StringBuilder prev = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("#")) continue;
                int i = 0, p = 0;
                while (Character.isDigit(line.charAt(i))) p = p * 10 + (line.charAt(i++) - '0');
                prev.setLength(p);
                prev.append(line, i, line.length() - 1);
                char f = line.charAt(line.length() - 1);
                out.add(new String[]{prev.toString(), String.valueOf(f >= 'A' ? f - 'A' : f - '0')});
            }
        }
        return out;
    }

    static LayoutSwap.Known known(final Suggester d) {
        return new LayoutSwap.Known() {
            @Override public boolean known(String k) { return d.contains(k); }
            @Override public boolean hasContinuation(String k) { return d.hasContinuation(k, 0); }
        };
    }

    static Suggester dict(Lang l) throws IOException {
        try (InputStream in = open(l.words)) { return Suggester.load(in); }
    }

    static List<String> cand(String t, Lang a, Lang b) { return LayoutSwap.candidates(t, a, b, LayoutSwap.MAX_CANDIDATES); }

    public static void main(String[] a) throws Exception {
        assets = new File(a[0]);
        Lang UZ = Lang.UZ, UZC = Lang.UZ_CYRL, RU = Lang.RU, EN = Lang.EN;

        // 0. Joylashuv Layouts dan olinadi va Lang.rows bilan bir xil (Corrector/TouchDecoder ham shundan)
        for (Lang l : Lang.ALL)
            for (int r = 0; r < l.rows.length; r++)
                expect(l.rows[r].equals(LayoutSwap.row(l, r)), l + ": qator " + r + " = " + LayoutSwap.row(l, r));
        expect("'ş".equals(LayoutSwap.row(UZ, 3)) && "ъ".equals(LayoutSwap.row(RU, 3)) && "ъ".equals(LayoutSwap.row(UZC, 3))
                && "'".equals(LayoutSwap.row(EN, 3)), "pastki qator: uz ' ş, ru/uzc ъ, en '");
        expect(LayoutSwap.map('ö', UZ, RU) == 'х' && LayoutSwap.map('ğ', UZ, RU) == 'ж' && LayoutSwap.map('ç', UZ, RU) == 'б'
                && LayoutSwap.map('\'', UZ, RU) == 'ъ', "QWERTY↔ЙЦУКЕН: ö↔х, ğ↔ж, ç↔б, '↔ъ");
        expect(LayoutSwap.map('ş', UZ, RU) == 0 && LayoutSwap.map('э', RU, UZ) == 0 && LayoutSwap.map('ю', RU, UZ) == 0
                && LayoutSwap.map('ҳ', UZC, UZ) == 0 && LayoutSwap.map('х', RU, EN) == 0, "yetmaydigan tugmalar → 0");

        // 1–2. Asosiy holatlar
        expect(Arrays.asList("привет").equals(cand("ghbdtn", EN, RU)), "ghbdtn EN→RU: " + cand("ghbdtn", EN, RU));
        expect(Arrays.asList("привет").equals(cand("ghbdtn", UZ, RU)), "ghbdtn UZ→RU: " + cand("ghbdtn", UZ, RU));
        expect(Arrays.asList("salom").equals(cand("ыфдщь", RU, UZ)), "ыфдщь RU→UZ: " + cand("ыфдщь", RU, UZ));
        expect(Arrays.asList("salom").equals(cand("ыфдщь", RU, EN)), "ыфдщь RU→EN: " + cand("ыфдщь", RU, EN));
        expect(cand("ещырлуте", RU, UZ).contains("toşkent"), "ещырлуте → toşkent (sh → ş): " + cand("ещырлуте", RU, UZ));

        // Haqiqiy fayllar
        LayoutSwap.Words wUz = words(UZ), wUzc = words(UZC), wRu = words(RU), wEn = words(EN);
        Suggester dUz = dict(UZ), dRu = dict(RU), dEn = dict(EN), dUzc = dict(UZC);
        LayoutSwap.Known kUz = known(dUz), kRu = known(dRu), kEn = known(dEn), kUzc = known(dUzc);

        // 3. Bosh harf
        expect("Привет".equals(LayoutSwap.decide("Ghbdtn", UZ, RU, wRu, kUz)), "Ghbdtn → " + LayoutSwap.decide("Ghbdtn", UZ, RU, wRu, kUz));
        expect("привет".equals(LayoutSwap.decide("ghbdtn", EN, RU, wRu, kEn)), "ghbdtn EN → " + LayoutSwap.decide("ghbdtn", EN, RU, wRu, kEn));
        expect("Toşkent".equals(LayoutSwap.decide("ещырлуте", RU, UZ, wUz, kRu)), "ещырлуте → " + LayoutSwap.decide("ещырлуте", RU, UZ, wUz, kRu));
        expect("salom".equals(LayoutSwap.decide("ыфдщь", RU, UZ, wUz, kRu)), "ыфдщь → " + LayoutSwap.decide("ыфдщь", RU, UZ, wUz, kRu));
        // 1.8.0 (linguist T3): chat so'zlari swap_uz da (lug'atda f ≥ 80)
        expect("qalaysan".equals(LayoutSwap.decide("йфдфныфт", RU, UZ, wUz, kRu)), "йфдфныфт → " + LayoutSwap.decide("йфдфныфт", RU, UZ, wUz, kRu));
        expect("qayerdasan".equals(LayoutSwap.decide("йфнуквфыфт", RU, UZ, wUz, kRu)), "йфнуквфыфт → " + LayoutSwap.decide("йфнуквфыфт", RU, UZ, wUz, kRu));

        // 4. Kengaytma (klaviatura almashtirgan harflar)
        expect(cand("çjr", UZ, RU).contains("срок"), "çjr ∋ срок: " + cand("çjr", UZ, RU));
        expect(cand("cş", UZ, RU).contains("сыр"), "cş ∋ сыр: " + cand("cş", UZ, RU));
        expect("срок".equals(LayoutSwap.decide("çjr", UZ, RU, wRu, kUz)), "çjr → срок (eng ko'p ishlatiladigan): "
                + LayoutSwap.decide("çjr", UZ, RU, wRu, kUz));
        expect(cand("Ç", UZ, RU).isEmpty() && cand("gh", UZ, RU).isEmpty(), "MIN_LETTERS — moslangan harflar bo'yicha");

        // 5. ö → х, ğ → ж
        expect("хорошо".equals(LayoutSwap.decide("öjhjij", UZ, RU, wRu, kUz)), "öjhjij → " + LayoutSwap.decide("öjhjij", UZ, RU, wRu, kUz));
        expect("желать".equals(LayoutSwap.decide("ğtkfnm", UZ, RU, wRu, kUz)), "ğtkfnm → " + LayoutSwap.decide("ğtkfnm", UZ, RU, wRu, kUz));

        // 6. Ўзбекча
        expect(Arrays.asList("қандай").equals(cand("sfylfq", UZ, UZC)), "sfylfq → " + cand("sfylfq", UZ, UZC));
        expect("қандай".equals(LayoutSwap.decide("sfylfq", UZ, UZC, wUzc, kUz)), "sfylfq decide");

        // 6b. O'zbek lotin: ro'yxatda yo'q shakl — o'zak (ro'yxatda) + qo'shimchalar (UzMorph); 5 harfdan qisqasida — yo'q
        expect(!wUz.contains("kitoblarimizdagi") && "kitoblarimizdagi".equals(LayoutSwap.decide("лшещидфкшьшявфпш", RU, UZ, wUz, kRu)),
                "kitoblarimizdagi (o'zak + qo'shimcha) → " + LayoutSwap.decide("лшещидфкшьшявфпш", RU, UZ, wUz, kRu));
        expect(LayoutSwap.decide("лшещидфкшьшявфпш", RU, EN, wEn, kRu) == null, "qo'shimcha qoidasi faqat o'zbek lotin uchun");

        // 7. Moslanmaydigan belgi va cheklov
        expect(cand("ghb1", UZ, RU).isEmpty() && cand("gh-dtn", UZ, RU).isEmpty(), "raqam/belgi → bo'sh");
        expect(cand("эхо", RU, UZ).isEmpty(), "э kerak bo'lgan so'z → bo'sh");
        expect(cand("çöğçaa", UZ, RU).size() <= LayoutSwap.MAX_CANDIDATES && cand("çöğçaa", UZ, RU).size() > 1,
                "≤ MAX_CANDIDATES: " + cand("çöğçaa", UZ, RU).size());

        // 8. crossScript
        expect(!LayoutSwap.crossScript(UZ, EN) && !LayoutSwap.crossScript(RU, UZC) && LayoutSwap.crossScript(UZ, RU)
                && LayoutSwap.crossScript(EN, UZC) && !LayoutSwap.crossScript(UZ, UZ), "crossScript");
        expect(LayoutSwap.decide("ghbdtn", UZ, EN, wEn, kUz) == null, "bir yozuvdagi juft → null");

        // 9. Ishga tushmaydi
        expect(LayoutSwap.decide("salom", UZ, RU, wRu, kUz) == null, "salom (uz so'zi) → null");
        expect(LayoutSwap.decide("salo", UZ, RU, wRu, kUz) == null, "salo (davomi bor) → null");
        expect(LayoutSwap.decide("gh", UZ, RU, wRu, kUz) == null, "< 3 harf → null");
        expect(LayoutSwap.decide("GHBDTN", UZ, RU, wRu, kUz) == null && LayoutSwap.decide("PDF", UZ, RU, wRu, kUz) == null,
                "KATTA HARFLI → null");
        expect(LayoutSwap.decide("ghbdtn1", UZ, RU, wRu, kUz) == null, "raqamli → null");
        expect(LayoutSwap.decide("привет", RU, UZ, wUz, kRu) == null, "ru so'zi ru'da → null");
        LayoutSwap.Known personal = new LayoutSwap.Known() {   // foydalanuvchi ≥ 2 marta yozgan
            @Override public boolean known(String k) { return "ghbdtn".equals(k); }
            @Override public boolean hasContinuation(String k) { return false; }
        };
        expect(LayoutSwap.decide("ghbdtn", UZ, RU, wRu, personal) == null, "shaxsiy so'z → null");

        // 10. Words: to'qnashuv yo'q, bosh harf belgisi
        for (Lang l : Lang.ALL) {
            LayoutSwap.Words w = words(l);
            int lines = list(l).size();
            expect(w.size() == lines && w.distinct() == lines, l + ": xesh to'qnashuvi yo'q (" + w.distinct() + "/" + lines + ")");
            expect(lines >= 10000 && lines <= (l == UZ ? 22000 : 15000), l + ": so'zlar soni " + lines);
            expect(new File(assets, "swap_" + l.id + ".txt").length() <= 150 * 1024, l + ": fayl ≤ 150 KB");
        }
        expect(wUz.capitalized("toşkent") && !wUz.capitalized("salom") && wRu.contains("привет") && wRu.tier("привет") <= 1,
                "capitalized/tier");
        expect(wRu.contains("еще") || wRu.contains("все"), "ё → е kalitda");

        // 11. Qo'pol so'z yo'q (har til o'z filtri bilan)
        for (Lang l : Lang.ALL) {
            Blocklist b;
            try (InputStream in = open(l.blocklist)) { b = Blocklist.load(in, l); }
            int bad = 0;
            String ex = null;
            for (String[] e : list(l)) if (b.isBlocked(e[0])) { bad++; ex = e[0]; }
            expect(bad == 0, l + ": qo'pol so'z ro'yxatda " + bad + " (" + ex + ")");
        }

        // 12. Qaytma: candidates(candidates(x, A, B), B, A) ∋ x
        Lang[][] pairs = {{UZ, RU}, {RU, UZ}, {UZ, UZC}, {UZC, UZ}, {EN, RU}, {RU, EN}, {EN, UZC}, {UZC, EN}};
        for (Lang[] p : pairs) {
            int tried = 0, ok = 0;
            String bad = null;
            for (String[] e : list(p[0])) {
                if (Integer.parseInt(e[1]) > 1) continue;
                List<String> there = cand(e[0], p[0], p[1]);
                if (there.isEmpty()) continue;
                tried++;
                boolean back = false;
                for (String y : there) if (cand(y, p[1], p[0]).contains(e[0])) { back = true; break; }
                if (back) ok++; else if (bad == null) bad = e[0] + " → " + there;
            }
            expect(tried > 500 && ok == tried, p[0] + "→" + p[1] + "→" + p[0] + ": " + ok + "/" + tried + (bad == null ? "" : " masalan " + bad));
        }

        // 13. O'z tilida yozilgan eng ko'p ishlatiladigan 2000 so'z hech qachon "almashtirilmaydi"
        Object[][] own = {{UZ, kUz, new Lang[]{RU, UZC}}, {UZC, kUzc, new Lang[]{UZ, EN}}, {RU, kRu, new Lang[]{UZ, EN}},
                {EN, kEn, new Lang[]{RU, UZC}}};
        for (Object[] o : own) {
            Lang l = (Lang) o[0];
            int fired = 0;
            String ex = null;
            for (String[] e : list(l)) {
                if (Integer.parseInt(e[1]) > 1) continue;
                for (Lang t : (Lang[]) o[2]) {
                    String d = LayoutSwap.decide(e[0], l, t, words(t) == null ? null : (t == RU ? wRu : t == UZ ? wUz : t == EN ? wEn : wUzc),
                            (LayoutSwap.Known) o[1]);
                    if (d != null) { fired++; ex = e[0] + " → " + d; }
                }
            }
            expect(fired == 0, l + ": o'z tilidagi top so'z almashtirildi " + fired + " (" + ex + ")");
        }

        // 14. Tezlik va xotira
        long t0 = System.nanoTime();
        LayoutSwap.Words wl = words(RU);
        long loadMs = (System.nanoTime() - t0) / 1000000;
        expect(loadMs < 50 || words(RU).size() > 0 && (System.nanoTime() - t0) / 1000000 < 100, "Words.load " + loadMs + " ms (< 50)");
        long best = Long.MAX_VALUE;
        for (int rep = 0; rep < 3; rep++) {
            t0 = System.nanoTime();
            LayoutSwap.Words.load(new ByteArrayInputStream(java.nio.file.Files.readAllBytes(new File(assets, "swap_ru.txt").toPath())));
            best = Math.min(best, (System.nanoTime() - t0) / 1000000);
        }
        expect(best < 50, "Words.load (isitilgan) " + best + " ms < 50");
        for (Lang l : Lang.ALL) expect(words(l).memoryBytes() < 200 * 1024, l + ": xotira " + words(l).memoryBytes() / 1024 + " KB < 200");
        String[] probe = {"ghbdtn", "rfr", "ltkf", "cgfcb,j", "öjhjij", "salomlar", "kitob", "toşkentda", "ыфдщь", "абв"};
        for (int i = 0; i < 2000; i++) LayoutSwap.decide(probe[i % probe.length], UZ, RU, wRu, kUz);
        t0 = System.nanoTime();
        int n = 20000;
        for (int i = 0; i < n; i++) LayoutSwap.decide(probe[i % probe.length], UZ, RU, wRu, kUz);
        double avg = (System.nanoTime() - t0) / 1e6 / n;
        expect(avg < 0.05, String.format("decide o'rtacha %.4f ms < 0.05", avg));
        System.out.printf("LayoutSwap: load %d ms, decide %.4f ms, xotira %d KB/til%n", best, avg, wl.memoryBytes() / 1024);

        System.out.println("LayoutSwapTest: " + (total - fails) + "/" + total + " o'tdi");
        if (fails > 0) System.exit(1);
    }
}
