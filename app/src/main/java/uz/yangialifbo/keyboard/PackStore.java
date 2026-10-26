package uz.yangialifbo.keyboard;

/**
 * Til paketlari ombori — klaviatura (AlifboIME) va imlo tekshiruvi (UzSpellCheckerService) bitta jarayonda umumiy ishlatadi.
 *   - full:  klaviaturaning faol tili (lug'at + n-gram + filtr), xotirada bittasi (D-026);
 *   - light: imlo tekshiruvi uchun boshqa til yoki klaviatura umuman yuklanmagan holat (foydalanuvchi Gboard bilan yozadi) —
 *            lug'at + filtr, n-gramsiz; ko'pi bilan bittasi, LIGHT_TTL_MS ishlatilmasa tashlanadi (release).
 * Thread-safe: klaviatura fon oqimi va binder oqimlari parallel chaqiradi — yuklash qulf ostida, paket ikki marta yuklanmaydi.
 * Android'siz — test qilinadi (Opener: telefonda assets, testda disk). D-033.
 */
final class PackStore {
    static final long LIGHT_TTL_MS = 2 * 60 * 1000;

    /** Jarayondagi yagona ombor. Testlar o'z nusxasini yaratadi. */
    static final PackStore INSTANCE = new PackStore();

    private LanguagePack full, light;
    private long lightUsed;

    /** Klaviatura uchun to'liq paket. Boshqa til so'ralsa eskisi tashlanadi; shu tilning yengil paketi ham kerak emas. */
    synchronized LanguagePack full(Lang lang, LanguagePack.Opener opener) {
        if (full != null && full.lang == lang) return full;
        full = null;                                   // eski paket yangisi yuklanayotganda xotirada turmasin
        if (light != null && light.lang == lang) light = null;
        full = LanguagePack.load(lang, opener);
        return full;
    }

    /** Klaviatura yopildi (boshqa klaviatura tanlandi) — to'liq paket xotiradan tushadi. */
    synchronized void dropFull() { full = null; }

    /** Imlo tekshiruvi uchun: klaviaturaning shu tildagi to'liq paketi bo'lsa — u, aks holda yengil paket (kerak bo'lsa yuklanadi). */
    synchronized LanguagePack forSpell(Lang lang, LanguagePack.Opener opener, long now) {
        if (full != null && full.lang == lang) return full;
        if (light == null || light.lang != lang) light = LanguagePack.loadLight(lang, opener);
        lightUsed = now;
        return light;
    }

    /** Uzoq ishlatilmagan yengil paketni tashlaydi. @return tashlandi */
    synchronized boolean release(long now) {
        if (light == null || now - lightUsed < LIGHT_TTL_MS) return false;
        light = null;
        return true;
    }

    synchronized boolean hasLight() { return light != null; }
}
