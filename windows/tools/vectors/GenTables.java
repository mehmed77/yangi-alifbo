package uz.yangialifbo.keyboard;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * windows/src/engine_uni.h generatori (W-016). JDK 21 ning java.lang.Character semantikasi (Unicode 15.0) va Android
 * Transliterator jadvallari (CYR/LAT/VOWELS — reflection bilan, qo'lda ko'chirilmaydi) → C header (faqat ma'lumot).
 * Android fayllari faqat o'qiladi; natija doim yangi faylga yoziladi (QAT'IY 4).
 *
 *   tables <yangi.h> <Engine.java> <Transliterator.java>     — yozish
 *   check <engine_uni.h> <Engine.java> <Transliterator.java> — bayt-bayt solishtirish: 0 mos · 2 farq · 1 xato
 *   unidump <yangi.txt>                                       — har BMP birlik: "XXXX props lt" (diagnostika)
 * Yozishdan oldin o'z-o'zini tekshiradi (biri yiqilsa — rad, exit 1). Lambda'siz, JDK'dan tashqari hech narsa; tarmoq yo'q.
 */
public final class GenTables {
    private GenTables() {}

    static PrintStream out;

    static final class Bad extends Exception {
        Bad(String m) { super(m); }
    }

    // ---------- Character semantikasi (manba — faqat java.lang.Character) ----------
    static int props(char c) {
        return (Character.isLetter(c) ? 1 : 0) | (Character.isUpperCase(c) ? 2 : 0)
            | (Character.isLowerCase(c) ? 4 : 0) | (Character.isWhitespace(c) ? 8 : 0);
    }

    /** Nishon to'plam T = CYR ∪ VOWELS ∪ "ъь'" */
    static String targets(String cyr, String vowels) { return cyr + vowels + "ъь'"; }

    /** Character.toLowerCase(c), agar natija T da bo'lsa; aks holda 0xFFFF */
    static int lowerT(char c, String t) {
        char l = Character.toLowerCase(c);
        return t.indexOf(l) >= 0 ? l : 0xFFFF;
    }

    static long fnv(long h, int b) { h ^= b & 0xFF; return h * 0x100000001b3L; }

    /** ENGINE_UNI_HASH: c = 0…65535 bo'yicha [props, lo(lt), hi(lt)] — Character'dan bevosita */
    static long hash(String t) {
        long h = 0xcbf29ce484222325L;
        for (int c = 0; c < 65536; c++) {
            int lt = lowerT((char) c, t);
            h = fnv(h, props((char) c));
            h = fnv(h, lt & 0xFF);
            h = fnv(h, lt >> 8);
        }
        return h;
    }

    // ---------- Android jadvallari ----------
    static Object field(String name) throws Exception {
        Field f = Transliterator.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(null);
    }

    // ---------- generatsiya ----------
    static final int[] BLOCKS = {32, 64, 128, 256};

    static String hex4(int v) { return String.format("0x%04X", v); }
    static String hex2(int v) { return String.format("0x%02X", v); }

    static void array(StringBuilder b, String decl, int[] v, boolean wide) {
        b.append(decl).append(" = {\n");
        for (int i = 0; i < v.length; i++) {
            if (i % 16 == 0) b.append("   ");
            b.append(' ').append(wide ? hex4(v[i]) : hex2(v[i])).append(',');
            if (i % 16 == 15 || i == v.length - 1) b.append('\n');
        }
        b.append("};\n");
    }

    static String cstr(String s) {   // izoh uchun: kod birliklari
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) { if (i > 0) b.append(' '); b.append(String.format("U+%04X", (int) s.charAt(i))); }
        return b.length() == 0 ? "(bo'sh)" : b.toString();
    }

    static String report;

    static String generate(File eng, File tr) throws Exception {
        Runtime.Version v = Runtime.version();
        if (v.feature() != 21) throw new Bad("JDK " + v + " — faqat JDK 21 (Unicode 15.0, W-016)");

        String cyr = (String) field("CYR");
        String[] lat = (String[]) field("LAT");
        String vowels = (String) field("VOWELS");
        if (cyr.length() != lat.length) throw new Bad("CYR va LAT uzunligi farq qiladi");
        String t = targets(cyr, vowels);
        for (int i = 0; i < t.length(); i++)
            if (Character.toLowerCase(t.charAt(i)) != t.charAt(i)) throw new Bad("T da kichik bo'lmagan harf: " + cstr(t.substring(i, i + 1)));

        // 1-tekshiruv: jadval (har B uchun) qayta o'qilganda = Character
        int[] p = new int[65536];
        for (int c = 0; c < 65536; c++) p[c] = props((char) c);
        int bestB = 0, bestK = 0, bestSize = Integer.MAX_VALUE;
        int[] bestIdx = null, bestBlk = null;
        for (int bsz : BLOCKS) {
            int nb = 65536 / bsz;
            List<int[]> uniq = new ArrayList<int[]>();
            int[] idx = new int[nb];
            for (int k = 0; k < nb; k++) {
                int[] blk = Arrays.copyOfRange(p, k * bsz, (k + 1) * bsz);
                int found = -1;
                for (int u = 0; u < uniq.size(); u++) if (Arrays.equals(uniq.get(u), blk)) { found = u; break; }
                if (found < 0) { found = uniq.size(); uniq.add(blk); }
                idx[k] = found;
            }
            int idxBytes = uniq.size() <= 256 ? 1 : 2;
            int size = nb * idxBytes + uniq.size() * bsz;
            int[] flat = new int[uniq.size() * bsz];
            for (int u = 0; u < uniq.size(); u++) System.arraycopy(uniq.get(u), 0, flat, u * bsz, bsz);
            for (int c = 0; c < 65536; c++) {
                int got = flat[idx[c / bsz] * bsz + c % bsz];
                if (got != props((char) c)) throw new Bad("jadval xatosi B=" + bsz + " " + cstr(String.valueOf((char) c)));
            }
            if (size < bestSize) { bestSize = size; bestB = bsz; bestK = uniq.size(); bestIdx = idx; bestBlk = flat; }
        }

        // 2-tekshiruv: technical() qisqartmasi — String.toLowerCase(ROOT) da @ : / . w faqat shu belgining o'zidan (w — W dan ham)
        String marks = "@:/.w";
        for (int cp = 0; cp <= 0x10FFFF; cp++) {
            String l = String.valueOf(Character.toChars(cp)).toLowerCase(Locale.ROOT);
            if (l.isEmpty()) throw new Bad(String.format("U+%04X toLowerCase(ROOT) bo'sh", cp));
            for (int k = 0; k < marks.length(); k++) {
                char m = marks.charAt(k);
                boolean self = cp == m || (m == 'w' && cp == 'W');
                if (l.indexOf(m) >= 0 && !self) throw new Bad(String.format("U+%04X → '%c' (technical qisqartmasi noto'g'ri)", cp, m));
                if (self && !l.equals(String.valueOf(m))) throw new Bad(String.format("U+%04X → %s (bitta '%c' emas)", cp, l, m));
            }
        }

        // 3-tekshiruv: lt juftlari va LAT shakllari
        List<int[]> lt = new ArrayList<int[]>();
        for (int c = 0; c < 65536; c++) {
            int l = lowerT((char) c, t);
            if (l != 0xFFFF && l != c) lt.add(new int[] {c, l});
        }
        StringBuilder ltList = new StringBuilder();
        for (int[] e : lt) if (!(e[0] >= 0x400 && e[0] <= 0x4FF) && !(e[0] < 0x80)) ltList.append(' ').append(new String(Character.toChars(e[0])));
        String[] extra = {"ye", "e", "ts", "s"};
        int nl = lat.length + extra.length;
        String[][] shapes = new String[nl][];
        for (int i = 0; i < nl; i++) {
            String s = i < lat.length ? lat[i] : extra[i - lat.length];
            if (s == null) continue;   // е, ц — letter() da maxsus
            String title = s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
            shapes[i] = new String[] {s, title, s.toUpperCase(Locale.ROOT)};
            for (String sh : shapes[i])
                if (sh.length() > 2 || sh.getBytes(StandardCharsets.UTF_8).length > 6)
                    throw new Bad("LAT shakli '" + sh + "' > 2 birlik / 6 bayt — ENGINE_TEXT16_MAX / TEXT8_MAX qayta ko'rilsin");
        }

        long h = hash(t);
        String trSha = GenVectors.sha12(tr), engSha = GenVectors.sha12(eng);

        StringBuilder b = new StringBuilder();
        b.append("/*\n")
         .append(" * engine_uni.h — GENERATSIYA QILINGAN, qo'lda tahrirlamang (W-016).\n")
         .append(" * Generator: windows/tools/vectors/GenTables.java (sh windows/tools/vectors/gen.sh tables <yangi.h>),\n")
         .append(" * JDK 21 (Runtime.version().feature() == 21) — java.lang.Character, Unicode 15.0 (Java SE 21).\n")
         .append(" * Tekshirish: gen.sh tables-check (bayt-bayt), test_text (65 536 birlik, ENGINE_UNI_HASH).\n")
         .append(" * Unicode xususiyatlari Unicode Character Database'dan olingan: Unicode License — windows/third_party/unicode/LICENSE.\n")
         .append(" * Android jadvallari (CYR, LAT, VOWELS) — Transliterator.java dan reflection bilan; mantiq yo'q, faqat ma'lumot.\n")
         .append(" */\n")
         .append("#ifndef YANGI_ALIFBO_ENGINE_UNI_H\n#define YANGI_ALIFBO_ENGINE_UNI_H\n\n#include <stdint.h>\n\n")
         .append("/* Android manbasi (SHA-256[0:12]) — shared/vectors/convert.tsv \"# android:\" qatori bilan teng bo'lishi shart */\n")
         .append("#define ENGINE_UNI_ENG_SHA \"").append(engSha).append("\"\n")
         .append("#define ENGINE_UNI_TR_SHA  \"").append(trSha).append("\"\n")
         .append("/* FNV-1a 64: c = 0…65535 bo'yicha [props(c), lo(lt), hi(lt)], Character'dan bevosita */\n")
         .append(String.format("#define ENGINE_UNI_HASH    0x%016XULL\n", h))
         .append("\n#ifndef ENGINE_UNI_MACROS_ONLY\n\n");

        b.append("/* Ikki bosqichli jadval: props(c) = uni_blk[uni_idx[c / B] * B + c % B]; bit0 isLetter · bit1 isUpperCase ·\n")
         .append(" * bit2 isLowerCase · bit3 isWhitespace. B=").append(bestB).append(", bloklar ").append(bestK)
         .append(", jami ").append(bestSize).append(" B */\n")
         .append("#define UNI_B ").append(bestB).append("\n");
        array(b, "static const " + (bestK <= 256 ? "uint8_t" : "uint16_t") + " uni_idx[" + (65536 / bestB) + "]", bestIdx, bestK > 256);
        array(b, "static const uint8_t uni_blk[" + bestBlk.length + "]", bestBlk, false);

        b.append("\n/* T = CYR ∪ VOWELS ∪ \"ъь'\" (tartiblangan): toLowerCase(c) == c */\n");
        TreeSet<Integer> ts = new TreeSet<Integer>();
        for (int i = 0; i < t.length(); i++) ts.add((int) t.charAt(i));
        int[] tv = new int[ts.size()];
        int q = 0;
        for (Integer x : ts) tv[q++] = x;
        b.append("#define UNI_T_N ").append(tv.length).append("\n");
        array(b, "static const uint16_t uni_t[UNI_T_N]", tv, true);

        b.append("\n/* (c, Character.toLowerCase(c)): c != lower va lower ∈ T (c bo'yicha tartiblangan) */\n");
        int[] ltv = new int[lt.size() * 2];
        for (int i = 0; i < lt.size(); i++) { ltv[2 * i] = lt.get(i)[0]; ltv[2 * i + 1] = lt.get(i)[1]; }
        b.append("#define UNI_LT_N ").append(lt.size()).append("\n");
        array(b, "static const uint16_t uni_lt[UNI_LT_N * 2]", ltv, true);

        b.append("\n/* Transliterator.CYR (").append(cyr.length()).append(") va VOWELS (").append(vowels.length()).append(") */\n");
        int[] cv = new int[cyr.length()];
        for (int i = 0; i < cv.length; i++) cv[i] = cyr.charAt(i);
        int[] vv = new int[vowels.length()];
        for (int i = 0; i < vv.length; i++) vv[i] = vowels.charAt(i);
        b.append("#define TR_CYR_N ").append(cv.length).append("\n#define TR_VOWELS_N ").append(vv.length).append("\n");
        array(b, "static const uint16_t tr_cyr[TR_CYR_N]", cv, true);
        array(b, "static const uint16_t tr_vowels[TR_VOWELS_N]", vv, true);

        b.append("\n/* LAT shakllari: [i][0] kichik (lat) · [1] Bosh (toUpperCase(lat[0]) + qolgani) · [2] KATTA (toUpperCase(ROOT)).\n")
         .append(" * i < TR_CYR_N — LAT[i]; TR_LAT_YE ye · TR_LAT_E e · TR_LAT_TS ts · TR_LAT_S s. n = 0xFF — LAT da null (е, ц). */\n")
         .append("#define TR_LAT_YE ").append(lat.length).append("\n#define TR_LAT_E ").append(lat.length + 1)
         .append("\n#define TR_LAT_TS ").append(lat.length + 2).append("\n#define TR_LAT_S ").append(lat.length + 3)
         .append("\n#define TR_LAT_N ").append(nl).append("\n");
        b.append("static const uint8_t tr_lat_n[TR_LAT_N][3] = {\n");
        for (int i = 0; i < nl; i++) {
            if (shapes[i] == null) { b.append("    {0xFF, 0xFF, 0xFF},\n"); continue; }
            b.append("    {").append(shapes[i][0].length()).append(", ").append(shapes[i][1].length()).append(", ")
             .append(shapes[i][2].length()).append("},\n");
        }
        b.append("};\nstatic const uint16_t tr_lat_s[TR_LAT_N][3][2] = {\n");
        for (int i = 0; i < nl; i++) {
            b.append("    {");
            for (int k = 0; k < 3; k++) {
                String s = shapes[i] == null ? "" : shapes[i][k];
                b.append(k > 0 ? ", " : "").append('{')
                 .append(hex4(s.length() > 0 ? s.charAt(0) : 0)).append(", ").append(hex4(s.length() > 1 ? s.charAt(1) : 0)).append('}');
            }
            b.append("},");
            b.append(i < lat.length ? String.format(" /* %s */", cstr(cyr.substring(i, i + 1))) : "").append('\n');
        }
        b.append("};\n\n#endif /* ENGINE_UNI_MACROS_ONLY */\n#endif\n");

        report = "jadval: B=" + bestB + ", bloklar " + bestK + ", jami " + bestSize + " B · lt " + lt.size() + " juft ·"
            + String.format(" hash 0x%016X", h) + " · JDK " + v + "\nlt (kirill/ASCII'dan tashqari):" + ltList;
        return b.toString();
    }

    static void createNew(File dst, byte[] data) throws Exception {
        if (dst.exists()) throw new Bad("natija fayli mavjud — ustidan yozilmaydi: " + dst);
        File parent = dst.getAbsoluteFile().getParentFile();
        if (parent != null) parent.mkdirs();
        OutputStream fo;
        try { fo = Files.newOutputStream(dst.toPath(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE); }
        catch (FileAlreadyExistsException e) { throw new Bad("natija fayli mavjud — ustidan yozilmaydi: " + dst); }
        try { fo.write(data); } finally { fo.close(); }
    }

    static int unidump(File dst) throws Exception {
        String t = targets((String) field("CYR"), (String) field("VOWELS"));
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        PrintStream p = new PrintStream(bo, true, "UTF-8");
        for (int c = 0; c < 65536; c++) p.printf("%04X %d %04X%n", c, props((char) c), lowerT((char) c, t));
        p.flush();
        createNew(dst, bo.toByteArray());
        out.println("unidump: " + dst.getPath() + " — 65536 qator");
        return 0;
    }

    public static void main(String[] a) throws Exception {
        out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8");
        try {
            if (a.length == 4 && "tables".equals(a[0])) {
                String h = generate(new File(a[2]), new File(a[3]));
                createNew(new File(a[1]), h.getBytes(StandardCharsets.UTF_8));
                out.println(report);
                out.println("tables: " + a[1]);
                System.exit(0);
            }
            if (a.length == 4 && "check".equals(a[0])) {
                String h = generate(new File(a[2]), new File(a[3]));
                out.println(report);
                File cur = new File(a[1]);
                if (!cur.isFile()) throw new Bad(cur + " topilmadi");
                boolean same = Arrays.equals(Files.readAllBytes(cur.toPath()), h.getBytes(StandardCharsets.UTF_8));
                out.println("tables-check: " + (same ? "mos" : "FARQ — gen.sh tables <yangi.h> bilan qayta yarating") + " (" + cur.getPath() + ")");
                System.exit(same ? 0 : 2);
            }
            if (a.length == 2 && "unidump".equals(a[0])) System.exit(unidump(new File(a[1])));
            out.println("foydalanish: tables <yangi.h> <Engine.java> <Transliterator.java> | "
                + "check <engine_uni.h> <Engine.java> <Transliterator.java> | unidump <yangi.txt>");
            System.exit(1);
        } catch (Bad e) {
            out.println("XATO: " + e.getMessage());
            System.exit(1);
        }
    }
}
