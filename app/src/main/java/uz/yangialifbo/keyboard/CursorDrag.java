package uz.yangialifbo.keyboard;

/**
 * Bo'sh joyda barmoq surish → kursor qadamlari. Android'siz — test qilinadi (KeyboardView piksellarni beradi).
 *   - chegaradan (14dp) kam surilsa — oddiy bosish (bo'sh joy yoziladi);
 *   - chegaradan o'tsa — surish rejimi: har qadamda (9dp) kursor bitta belgi; qo'yib yuborilganda bo'sh joy yozilmaydi.
 * Rejim yoqilgan nuqta qadamlar boshlanishi hisoblanadi (o'sha harakatda qadam yo'q); qoldiq keyingi harakatga o'tadi —
 * yo'nalish o'zgarsa ham qadamlar yo'qolmaydi va ortiqcha qo'shilmaydi.
 */
final class CursorDrag {
    private final float threshold, step;
    private float downX, lastX;
    private boolean active;

    CursorDrag(float thresholdPx, float stepPx) { threshold = thresholdPx; step = stepPx; }

    /** Barmoq tegdi (yoki boshqa tugmadan bo'sh joyga sirpandi). */
    void down(float x) { downX = x; active = false; }

    /** @return kursor qadamlari: manfiy — chapga, musbat — o'ngga; surish rejimi bo'lmasa 0 */
    int move(float x) {
        if (!active) {
            if (Math.abs(x - downX) <= threshold) return 0;
            active = true;
            lastX = x;
            return 0;
        }
        int steps = (int) ((x - lastX) / step);
        lastX += steps * step;
        return steps;
    }

    /** Surish rejimi yoqilganmi (qo'yib yuborilganda bo'sh joy yozilmaydi). */
    boolean active() { return active; }

    void reset() { active = false; }
}
