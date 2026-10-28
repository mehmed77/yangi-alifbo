package uz.yangialifbo.keyboard;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * shared/vectors/convert.tsv generatori (W-013). Faqat Windows'da yashaydi (windows/tools/vectors/), lekin Android
 * Engine.java va Transliterator.java bilan bitta paketda kompilyatsiya qilinadi (Transliterator package-private).
 * Android fayllari faqat o'qiladi; natija doim yangi faylga yoziladi (gen.sh ham tekshiradi).
 *
 *   check <tsv> <Engine.java> <Transliterator.java>
 *   write <yangi.tsv> <kirish.tsv> <Engine.java> <Transliterator.java> <farq.txt>
 * Chiqish kodi: 0 — hammasi mos, 2 — FARQ yoki to'ldirilmagan "?" bor, 1 — format/fayl xatosi.
 * Lambda'siz, JDK'dan tashqari hech narsa; tarmoq yo'q.
 */
public final class GenVectors {
    private GenVectors() {}

    static final String HEADER = "mode\topt\tcat\tin\twant\tnote";
    static final char RESET = '￿';   // keys: \k (kursor/fokus o'zgardi); \b — U+0008

    static PrintStream out;

    /** Format xatosi — qator raqami bilan. */
    static final class Bad extends Exception {
        Bad(String m) { super(m); }
    }

    // ---------- escape ----------
    /** Har doim \\uXXXX bilan yoziladigan belgilar (kanonik shakl, README). */
    static boolean forceEscape(int c) {
        return c < 0x20 || (c >= 0x7F && c <= 0x9F) || c == 0xA0 || c == 0xAD || c == 0xB4
            || (c >= 0x2B9 && c <= 0x2BD) || (c >= 0x300 && c <= 0x36F)
            || (c >= 0x2000 && c <= 0x200F) || c == 0x2018 || c == 0x2019 || c == 0x201B
            || (c >= 0x2028 && c <= 0x202F) || c == 0x2032 || (c >= 0x2060 && c <= 0x2064)
            || c == 0x3000 || c == 0xFEFF;
    }

    /** Kanonik escape. keys = true: U+0008 → \b, RESET → \k. */
    static String escape(String s, boolean keys) {
        StringBuilder b = new StringBuilder(s.length() + 8);
        int n = s.length();
        for (int i = 0; i < n; ) {
            int c = s.codePointAt(i);
            int len = Character.charCount(c);
            boolean edge = i == 0 || i + len == n;
            if (keys && c == 0x08) b.append("\\b");
            else if (keys && c == RESET) b.append("\\k");
            else if (c == '\\') b.append("\\\\");
            else if (c == '\t') b.append("\\t");
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (forceEscape(c) || (c == ' ' && edge)) b.append(String.format("\\u%04X", c));
            else b.appendCodePoint(c);
            i += len;
        }
        return b.toString();
    }

    static int hex(String f, int from, int len) throws Bad {
        if (from + len > f.length()) throw new Bad("qisqa escape");
        int v = 0;
        for (int k = from; k < from + len; k++) {
            char h = f.charAt(k);
            int d = h >= '0' && h <= '9' ? h - '0' : h >= 'A' && h <= 'F' ? h - 'A' + 10 : -1;
            if (d < 0) throw new Bad("escape'da katta hex emas: " + h);
            v = v * 16 + d;
        }
        return v;
    }

    /** Escape'ni ochadi; ruxsatsiz escape — Bad. keys = true: \b → U+0008, \k → RESET. */
    static String unescape(String f, boolean keys) throws Bad {
        StringBuilder b = new StringBuilder(f.length());
        for (int i = 0; i < f.length(); i++) {
            char c = f.charAt(i);
            if (c != '\\') { b.append(c); continue; }
            if (++i >= f.length()) throw new Bad("oxirida yolg'iz \\");
            char e = f.charAt(i);
            if (e == '\\') b.append('\\');
            else if (e == 't') b.append('\t');
            else if (e == 'n') b.append('\n');
            else if (e == 'r') b.append('\r');
            else if (e == 'b' && keys) b.append('\b');
            else if (e == 'k' && keys) b.append(RESET);
            else if (e == 'u') {
                int v = hex(f, i + 1, 4);
                if (v >= 0xD800 && v <= 0xDFFF) throw new Bad("\\u surrogat");
                b.append((char) v); i += 4;
            } else if (e == 'U') {
                int v = hex(f, i + 1, 8);
                if (v > 0x10FFFF || (v >= 0xD800 && v <= 0xDFFF)) throw new Bad("\\U chegaradan tashqari");
                b.appendCodePoint(v); i += 8;
            } else throw new Bad("ruxsatsiz escape \\" + e);
        }
        return b.toString();
    }

    // ---------- orakul ----------
    /** live → Engine.convertText; text/cyr → Transliterator.convert(in, tutuq); keys → null (orakul yo'q). */
    static String oracle(String mode, String opt, String in) {
        if ("live".equals(mode)) return Engine.convertText(in);
        if ("text".equals(mode) || "cyr".equals(mode)) return Transliterator.convert(in, "tutuq".equals(opt));
        return null;
    }

    // ---------- fayl ----------
    static final class Row {
        int line;
        String raw;                       // izoh/bo'sh qator — o'zgarishsiz
        String mode, opt, cat, in, want, note;   // in/want — ochilgan (unescape)
        boolean fill;                     // want == "?"
    }

    static String sha12(File f) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(f.toPath()));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 6; i++) b.append(String.format("%02x", d[i] & 0xFF));
        return b.toString();
    }

    static List<Row> read(File f) throws Exception {
        byte[] bytes = Files.readAllBytes(f.toPath());
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF)
            throw new Bad("qator 1: BOM bor");
        String s;
        try {
            s = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) { throw new Bad("noto'g'ri UTF-8"); }
        if (s.indexOf('\r') >= 0) throw new Bad("CR bor (faqat LF)");
        if (!s.isEmpty() && !s.endsWith("\n")) throw new Bad("fayl LF bilan tugamaydi");
        List<Row> rows = new ArrayList<Row>();
        String[] lines = s.split("\n", -1);
        boolean header = false;
        Set<String> keys = new HashSet<String>();
        for (int i = 0; i < lines.length - 1; i++) {
            String l = lines[i];
            Row r = new Row();
            r.line = i + 1;
            r.raw = l;
            rows.add(r);
            if (l.isEmpty() || l.startsWith("#")) continue;
            if (!header) {
                if (!l.equals(HEADER)) throw new Bad("qator " + r.line + ": sarlavha noto'g'ri");
                header = true;
                continue;
            }
            String[] p = l.split("\t", -1);
            if (p.length != 6) throw new Bad("qator " + r.line + ": maydonlar " + p.length + " ta (6 kerak)");
            r.mode = p[0]; r.opt = p[1]; r.cat = p[2]; r.note = p[5];
            boolean keysMode = "keys".equals(r.mode);
            if (!keysMode && !"live".equals(r.mode) && !"text".equals(r.mode) && !"cyr".equals(r.mode))
                throw new Bad("qator " + r.line + ": noma'lum mode " + r.mode);
            boolean optOk = "-".equals(r.opt) || ("tutuq".equals(r.opt) && ("text".equals(r.mode) || "cyr".equals(r.mode)))
                || ("noundo".equals(r.opt) && keysMode);
            if (!optOk) throw new Bad("qator " + r.line + ": opt " + r.opt + " bu rejimda mumkin emas");
            if (!r.cat.matches("[a-z_]+")) throw new Bad("qator " + r.line + ": toifa nomi " + r.cat);
            try {
                r.in = unescape(p[3], keysMode);
                r.fill = "?".equals(p[4]);
                r.want = r.fill ? null : unescape(p[4], false);
            } catch (Bad e) { throw new Bad("qator " + r.line + ": " + e.getMessage()); }
            if (!keys.add(r.mode + "\t" + r.opt + "\t" + r.in)) throw new Bad("qator " + r.line + ": takror kalit");
            if (keysMode && r.fill) throw new Bad("qator " + r.line + ": keys qatorida want qo'lda yoziladi");
        }
        if (!header) throw new Bad("sarlavha yo'q");
        return rows;
    }

    static boolean hasAndroid(List<Row> rows) {
        for (Row r : rows) if (r.mode == null && r.raw.startsWith("# android:")) return true;
        return false;
    }

    // ---------- buyruqlar ----------
    static int check(File tsv, File eng, File tr) throws Exception {
        List<Row> rows = read(tsv);
        int[] ok = new int[3], all = new int[3];   // live, text, cyr
        int farq = 0, unfilled = 0, keys = 0, marked = 0;
        boolean format = false;
        String shaLine = "# android: Engine.java " + sha12(eng) + " Transliterator.java " + sha12(tr);
        boolean shaSeen = false;
        List<String> list = new ArrayList<String>();
        for (Row r : rows) {
            if (r.mode == null) {
                if ("# format: 1".equals(r.raw)) format = true;
                if (r.raw.startsWith("# android:")) shaSeen = r.raw.equals(shaLine) || shaSeen;
                continue;
            }
            if ("keys".equals(r.mode)) { keys++; continue; }
            if (r.note.contains("FARQ(")) {   // avvalgi write belgilagan, foydalanuvchi qarori kutilmoqda (W-010)
                marked++;
                list.add("  belgili qator " + r.line + ": in=[" + escape(r.in, false) + "] " + r.note);
            }
            int k = "live".equals(r.mode) ? 0 : "text".equals(r.mode) ? 1 : 2;
            all[k]++;
            if (r.fill) { unfilled++; continue; }
            String got = oracle(r.mode, r.opt, r.in);
            if (got.equals(r.want)) ok[k]++;
            else {
                farq++;
                list.add("  qator " + r.line + ": in=[" + escape(r.in, false) + "] want(qo'lda)=[" + escape(r.want, false)
                    + "] android=[" + escape(got, false) + "]");
            }
        }
        if (!format) throw new Bad("'# format: 1' qatori yo'q");
        for (String l : list) out.println(l);
        if (marked > 0) out.println("note'da FARQ belgisi: " + marked + " qator (W-010 — foydalanuvchi qarori kutilmoqda)");
        if (!shaSeen) out.println("ogohlantirish: '# android:' qatori joriy Android manbasiga mos emas (" + shaLine.substring(11) + ")");
        out.println("android: live " + ok[0] + "/" + all[0] + " · text " + ok[1] + "/" + all[1] + " · cyr " + ok[2] + "/" + all[2]
            + " · FARQ " + farq + " · to'ldirilmagan(?) " + unfilled + " · keys o'tkazildi " + keys);
        return farq > 0 || unfilled > 0 ? 2 : 0;
    }

    static int write(File dst, File src, File eng, File tr, File farqFile) throws Exception {
        if (dst.exists()) throw new Bad("natija fayli mavjud — ustidan yozilmaydi: " + dst);
        if (dst.getCanonicalFile().equals(src.getCanonicalFile())) throw new Bad("natija == kirish");
        List<Row> rows = read(src);
        String shaLine = "# android: Engine.java " + sha12(eng) + " Transliterator.java " + sha12(tr);
        StringBuilder b = new StringBuilder();
        List<String> farq = new ArrayList<String>();
        int filled = 0, total = 0;
        boolean format = false, sha = false;
        for (Row r : rows) {
            if (r.mode == null) {
                if (r.raw.startsWith("# android:")) {   // yangilanadi; ikkinchisi (bo'lsa) tashlanadi
                    if (!sha) b.append(shaLine).append('\n');
                    sha = true;
                    continue;
                }
                b.append(r.raw).append('\n');
                if ("# format: 1".equals(r.raw)) {
                    format = true;
                    if (!sha && !hasAndroid(rows)) {   // "# android:" yo'q bo'lsa — format qatoridan keyin
                        b.append(shaLine).append('\n');
                        sha = true;
                    }
                }
                continue;
            }
            total++;
            boolean keys = "keys".equals(r.mode);
            String want = r.want, note = r.note;
            String got = oracle(r.mode, r.opt, r.in);
            if (got != null) {
                if (r.fill) filled++;
                else if (!got.equals(r.want)) {
                    farq.add("qator " + r.line + "\t" + r.mode + "\t" + escape(r.in, false) + "\t" + escape(r.want, false)
                        + "\t" + escape(got, false));
                    String mark = "FARQ(qo'lda: " + escape(r.want, false) + ")";
                    note = note.isEmpty() ? mark : note + " · " + mark;
                }
                want = got;
            }
            String w = escape(want, false);
            if ("?".equals(w)) w = "\\u003F";
            b.append(r.mode).append('\t').append(r.opt).append('\t').append(r.cat).append('\t')
             .append(escape(r.in, keys)).append('\t').append(w).append('\t').append(note).append('\n');
        }
        if (!format) throw new Bad("'# format: 1' qatori yo'q");
        String text = b.toString();
        File parent = dst.getAbsoluteFile().getParentFile();
        if (parent != null) parent.mkdirs();
        // CREATE_NEW: tekshiruv va yozish orasida fayl paydo bo'lsa ham ustidan yozilmaydi (QAT'IY 4)
        OutputStream fo;
        try { fo = Files.newOutputStream(dst.toPath(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE); }
        catch (FileAlreadyExistsException e) { throw new Bad("natija fayli mavjud — ustidan yozilmaydi: " + dst); }
        try { fo.write(text.getBytes(StandardCharsets.UTF_8)); } finally { fo.close(); }

        ByteArrayOutputStream rep = new ByteArrayOutputStream();
        PrintStream p = new PrintStream(rep, true, "UTF-8");
        p.println("# FARQ: qo'lda yozilgan kutilgan != Android natijasi (W-010 — tuzatilmaydi, foydalanuvchiga)");
        p.println("# qator\tmode\tin\twant(qo'lda)\tandroid");
        for (String l : farq) p.println(l);
        p.flush();
        farqFile.getAbsoluteFile().getParentFile().mkdirs();
        FileOutputStream ff = new FileOutputStream(farqFile);
        try { ff.write(rep.toByteArray()); } finally { ff.close(); }

        for (String l : farq) out.println("FARQ " + l.replace('\t', ' '));
        out.println("write: " + dst.getPath() + " — " + total + " qator · to'ldirildi " + filled + " · FARQ " + farq.size()
            + " (hisobot: " + farqFile.getPath() + ")");
        return farq.isEmpty() ? 0 : 2;
    }

    public static void main(String[] a) throws Exception {
        out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8");
        try {
            if (a.length == 4 && "check".equals(a[0]))
                System.exit(check(new File(a[1]), new File(a[2]), new File(a[3])));
            if (a.length == 6 && "write".equals(a[0]))
                System.exit(write(new File(a[1]), new File(a[2]), new File(a[3]), new File(a[4]), new File(a[5])));
            out.println("foydalanish: check <tsv> <Engine.java> <Transliterator.java> | "
                + "write <yangi.tsv> <kirish.tsv> <Engine.java> <Transliterator.java> <farq.txt>");
            System.exit(1);
        } catch (Bad e) {
            out.println("XATO: " + e.getMessage());
            System.exit(1);
        }
    }
}
