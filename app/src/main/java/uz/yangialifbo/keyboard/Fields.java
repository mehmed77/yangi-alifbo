package uz.yangialifbo.keyboard;

/**
 * Maydon turi bo'yicha qoidalar (EditorInfo.inputType). Android'siz — test qilinadi.
 * Qiymatlar android.text.InputType dagi bilan bir xil.
 */
final class Fields {
    private Fields() {}

    static final int MASK_CLASS = 0x0F, MASK_VARIATION = 0xFF0;
    static final int CLASS_NULL = 0, CLASS_TEXT = 1, CLASS_NUMBER = 2, CLASS_PHONE = 3, CLASS_DATETIME = 4;
    static final int URI = 0x10, EMAIL = 0x20, PERSON_NAME = 0x60, POSTAL_ADDRESS = 0x70, PASSWORD = 0x80,
                     VISIBLE_PASSWORD = 0x90, FILTER = 0xB0, WEB_EMAIL = 0xD0, WEB_PASSWORD = 0xE0;
    static final int NUMBER_PASSWORD = 0x10;

    /** Parol. Sinfi berilmagan, lekin parol variatsiyasi bor maydon ham parol hisoblanadi (ehtiyot uchun). */
    static boolean password(int t) {
        int cls = t & MASK_CLASS, var = t & MASK_VARIATION;
        if (cls == CLASS_TEXT || cls == CLASS_NULL)
            return var == PASSWORD || var == VISIBLE_PASSWORD || var == WEB_PASSWORD;
        return cls == CLASS_NUMBER && var == NUMBER_PASSWORD;
    }

    /** Email, sayt manzili, filtr, matn bo'lmagan maydon — takliflar va o'rganish yo'q. */
    static boolean technical(int t) {
        int cls = t & MASK_CLASS, var = t & MASK_VARIATION;
        if (cls != CLASS_TEXT) return true;
        return var == EMAIL || var == WEB_EMAIL || var == URI || var == FILTER;
    }

    /**
     * Avtomatik almashtirish (sh → ş …) mumkinmi. Faqat parol, email, URL, raqam, telefon, sana maydonlarida o'chiq.
     * Ism (Şahzod, Çaros) va turi berilmagan maydonlarda — yoqiq.
     */
    static boolean convertAllowed(int t) {
        if (password(t)) return false;
        int cls = t & MASK_CLASS, var = t & MASK_VARIATION;
        if (cls == CLASS_NUMBER || cls == CLASS_PHONE || cls == CLASS_DATETIME) return false;
        return var != EMAIL && var != WEB_EMAIL && var != URI;
    }
}
