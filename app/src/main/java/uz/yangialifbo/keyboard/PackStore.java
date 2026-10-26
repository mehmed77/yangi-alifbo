package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Til paketlari ombori — klaviatura (AlifboIME) va imlo tekshiruvi (UzSpellCheckerService) bitta jarayonda umumiy ishlatadi.
 *   - full:  klaviaturaning faol tili (lug'at + n-gram + filtr), xotirada bittasi (D-026);
 *   - light: imlo tekshiruvi uchun (lug'at + filtr, n-gramsiz) — klaviatura boshqa tilda yoki umuman yuklanmagan (foydalanuvchi
 *            Gboard bilan yozadi). So'z yozuvi bo'yicha bir nechta til kerak bo'lishi mumkin (ruscha telefonda: kirill — ru,
 *            lotin — uz + en), shuning uchun ko'pi bilan LIGHT_MAX ta; LIGHT_TTL_MS ishlatilmagani tashlanadi (release).
 * Thread-safe: klaviatura fon oqimi va binder oqimlari parallel chaqiradi — yuklash qulf ostida, paket ikki marta yuklanmaydi.
 * Android'siz — test qilinadi (Opener: telefonda assets, testda disk). D-033.
 */
final class PackStore {
    static final long LIGHT_TTL_MS = 2 * 60 * 1000;
    static final int LIGHT_MAX = 3;

    /** Jarayondagi yagona ombor. Testlar o'z nusxasini yaratadi. */
    static final PackStore INSTANCE = new PackStore();

    private LanguagePack full;
    private final List<LanguagePack> light = new ArrayList<>();   // oxirgi ishlatilgani — oxirida
    private final List<Long> used = new ArrayList<>();            // light bilan bir xil tartibda

    /** Klaviatura uchun to'liq paket. Boshqa til so'ralsa eskisi tashlanadi; shu tilning yengil paketi ham kerak emas. */
    synchronized LanguagePack full(Lang lang, LanguagePack.Opener opener) {
        if (full != null && full.lang == lang) return full;
        full = null;                                   // eski paket yangisi yuklanayotganda xotirada turmasin
        int i = indexOf(lang);
        if (i >= 0) { light.remove(i); used.remove(i); }
        full = LanguagePack.load(lang, opener);
        return full;
    }

    /** Klaviatura yopildi (boshqa klaviatura tanlandi) — to'liq paket xotiradan tushadi. */
    synchronized void dropFull() { full = null; }

    /** Imlo tekshiruvi uchun: klaviaturaning shu tildagi to'liq paketi bo'lsa — u, aks holda yengil paket (kerak bo'lsa yuklanadi). */
    synchronized LanguagePack forSpell(Lang lang, LanguagePack.Opener opener, long now) {
        if (full != null && full.lang == lang) return full;
        int i = indexOf(lang);
        LanguagePack p;
        if (i >= 0) { p = light.remove(i); used.remove(i); }
        else {
            if (light.size() >= LIGHT_MAX) { light.remove(0); used.remove(0); }   // eng uzoq ishlatilmagani
            p = LanguagePack.loadLight(lang, opener);
        }
        light.add(p);
        used.add(now);
        return p;
    }

    /** Uzoq ishlatilmagan yengil paketlarni tashlaydi. @return birortasi tashlandi */
    synchronized boolean release(long now) {
        boolean any = false;
        for (int i = light.size() - 1; i >= 0; i--)
            if (now - used.get(i) >= LIGHT_TTL_MS) { light.remove(i); used.remove(i); any = true; }
        return any;
    }

    synchronized boolean hasLight() { return !light.isEmpty(); }

    synchronized int lightCount() { return light.size(); }

    private int indexOf(Lang lang) {
        for (int i = 0; i < light.size(); i++) if (light.get(i).lang == lang) return i;
        return -1;
    }
}
