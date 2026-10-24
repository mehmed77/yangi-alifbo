package uz.yangialifbo.keyboard;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Shaxsiy ma'lumot fayllarini shifrlab yozish/o'qish (Codec orqali).
 * Yozish atomar: avval .tmp fayl, keyin nomini o'zgartirish — telefon o'chib qolsa ham fayl buzilmaydi.
 */
public final class SecureFile {
    private SecureFile() {}

    /** Shifrlash usuli. Android'da — KeystoreCodec (AES-256-GCM, kalit Android Keystore'da). */
    public interface Codec {
        byte[] encode(byte[] plain) throws Exception;
        /** Shifrlanmagan (eski versiya) faylni ham o'qiy olishi kerak. */
        byte[] decode(byte[] stored) throws Exception;
    }

    /** Shifrlashsiz (testlar va Android 5.x uchun). */
    public static final Codec PLAIN = new Codec() {
        @Override public byte[] encode(byte[] p) { return p; }
        @Override public byte[] decode(byte[] s) { return s; }
    };

    /** Shifrlash va yozish asosiy (UI) oqimni sekinlashtirmasligi uchun — bitta fon oqimi, navbat bilan. */
    private static final java.util.concurrent.ExecutorService IO =
            java.util.concurrent.Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
                @Override public Thread newThread(Runnable r) { Thread t = new Thread(r, "shaxsiy-saqlash"); t.setDaemon(true); return t; }
            });

    public interface Done { void done(boolean ok); }

    public static void writeAsync(final File f, final String text, final Codec codec, final Done done) {
        IO.execute(new Runnable() {
            @Override public void run() { boolean ok = write(f, text, codec); if (done != null) done.done(ok); }
        });
    }

    /** Navbatdagi barcha yozuvlar tugashini kutadi (testlar va tozalash uchun). */
    public static void flush() {
        try { IO.submit(new Runnable() { @Override public void run() {} }).get(); } catch (Exception ignored) {}
    }

    public static boolean write(File f, String text, Codec codec) {
        File tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(codec.encode(text.getBytes("UTF-8")));
            out.getFD().sync();
        } catch (Exception e) {
            tmp.delete();
            return false;
        }
        if (tmp.renameTo(f)) return true;
        // Windows'da (testlar) renameTo mavjud faylni almashtirmaydi; Android'da bu yerga kelinmaydi
        if (f.exists() && f.delete() && tmp.renameTo(f)) return true;
        tmp.delete();
        return false;
    }

    /** Fayl yo'q yoki o'qib bo'lmasa (masalan kalit yo'qolgan) — null. Farqlash uchun f.exists() ni tekshiring. */
    public static String read(File f, Codec codec) {
        if (f == null || !f.exists()) return null;
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) buf.write(b, 0, n);
            return new String(codec.decode(buf.toByteArray()), "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    public static void delete(File f) {
        if (f == null) return;
        f.delete();
        new File(f.getPath() + ".tmp").delete();
    }

    static boolean startsWith(byte[] a, byte[] magic) {
        if (a.length < magic.length) return false;
        for (int i = 0; i < magic.length; i++) if (a[i] != magic[i]) return false;
        return true;
    }

    static void ensureDir(File dir) throws IOException {
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("papka yaratilmadi");
    }
}
