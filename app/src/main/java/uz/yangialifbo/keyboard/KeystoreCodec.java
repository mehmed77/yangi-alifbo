package uz.yangialifbo.keyboard;

import android.annotation.TargetApi;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Shaxsiy so'zlar va iboralarni AES-256-GCM bilan shifrlaydi.
 * Kalit Android Keystore'da (iloji bo'lsa — telefonning xavfsiz chipida) yaratiladi va uni ilovadan
 * tashqariga chiqarib bo'lmaydi: fayl nusxalab olinsa ham, boshqa qurilmada o'qib bo'lmaydi.
 *
 * Fayl formati: "YAE1" + IV(12 bayt) + shifrlangan matn. Bu belgisiz fayl — eski (shifrlanmagan) versiya.
 * Android 6 dan past qurilmalarda Keystore AES'ni qo'llamaydi — u yerda fayl shifrlanmaydi
 * (lekin baribir ilovaning yopiq papkasida turadi).
 */
final class KeystoreCodec implements SecureFile.Codec {
    private static final String ALIAS = "yangi_alifbo_shaxsiy_v1";
    private static final byte[] MAGIC = {'Y', 'A', 'E', '1'};
    private static final int IV_LEN = 12, TAG_BITS = 128;

    private static SecureFile.Codec instance;

    /**
     * Android 6+ — har doim shifrlash. Keystore vaqtincha ishlamasa, encode/decode xato beradi:
     * shunda hech narsa diskka yozilmaydi (ma'lumot faqat xotirada qoladi) — ochiq matnga hech qachon qaytilmaydi.
     * Android 5.x — Keystore AES'ni qo'llamaydi, shifrlashsiz (ilovaning yopiq papkasida).
     */
    static synchronized SecureFile.Codec get() {
        if (instance == null) instance = Build.VERSION.SDK_INT >= 23 ? new KeystoreCodec() : SecureFile.PLAIN;
        return instance;
    }

    /** 0 — shifrlangan, 1 — eski Android (shifrlash yo'q), 2 — Keystore hozir ishlamayapti (diskka yozilmaydi). */
    static int status() {
        if (Build.VERSION.SDK_INT < 23) return 1;
        try { ((KeystoreCodec) get()).key(); return 0; } catch (Throwable t) { return 2; }
    }

    @TargetApi(23)
    private SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        KeyStore.Entry e = ks.getEntry(ALIAS, null);
        if (e instanceof KeyStore.SecretKeyEntry) return ((KeyStore.SecretKeyEntry) e).getSecretKey();
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return g.generateKey();
    }

    @Override
    public byte[] encode(byte[] plain) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key());
        byte[] iv = c.getIV();
        byte[] ct = c.doFinal(plain);
        byte[] out = new byte[MAGIC.length + iv.length + ct.length];
        System.arraycopy(MAGIC, 0, out, 0, MAGIC.length);
        System.arraycopy(iv, 0, out, MAGIC.length, iv.length);
        System.arraycopy(ct, 0, out, MAGIC.length + iv.length, ct.length);
        return out;
    }

    @Override
    public byte[] decode(byte[] stored) throws Exception {
        if (!SecureFile.startsWith(stored, MAGIC)) return stored;     // eski, shifrlanmagan fayl
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, stored, MAGIC.length, IV_LEN));
        return c.doFinal(stored, MAGIC.length + IV_LEN, stored.length - MAGIC.length - IV_LEN);
    }
}
