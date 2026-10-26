package uz.yangialifbo.keyboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Tugma ikonkalari — Canvas'da chiziladi (shrift belgilari ⇧ ⌫ 🌐 har telefonda har xil ko'rinadi).
 * Har ikonka (cx, cy) markazli, s o'lchamli kvadratga chiziladi; rang — paint'dan.
 */
final class Icons {
    private Icons() {}

    static final int SHIFT = 1, SHIFT_ON = 2, SHIFT_LOCK = 3, BACKSPACE = 4, GLOBE = 5, EMOJI = 6,
                     ENTER = 7, SEARCH = 8, SEND = 9, NEXT = 10, DONE = 11, GO = 12,
                     LEFT = 13, RIGHT = 14, UP = 15, DOWN = 16, HOME = 17, END = 18,
                     SETTINGS = 19, CURSOR = 20, ONE_HAND = 21, HIDE = 22, SWAP = 23, EXPAND = 24,
                     CLOSE = 25;   // ✕ — emoji qidiruvini yopish (SEARCH — lupa, qidiruv qatorida ham)

    private static final Path path = new Path();
    private static final RectF r = new RectF();

    static void draw(Canvas c, int icon, float cx, float cy, float s, Paint p) {
        Paint.Style oldStyle = p.getStyle();
        float oldWidth = p.getStrokeWidth();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, s * 0.085f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        float h = s / 2;
        path.reset();
        switch (icon) {
            case SHIFT: case SHIFT_ON: case SHIFT_LOCK: {
                float top = cy - h * 0.85f, mid = cy + h * 0.05f, bot = cy + h * (icon == SHIFT_LOCK ? 0.45f : 0.7f);
                path.moveTo(cx, top);
                path.lineTo(cx + h * 0.8f, mid);
                path.lineTo(cx + h * 0.38f, mid);
                path.lineTo(cx + h * 0.38f, bot);
                path.lineTo(cx - h * 0.38f, bot);
                path.lineTo(cx - h * 0.38f, mid);
                path.lineTo(cx - h * 0.8f, mid);
                path.close();
                if (icon != SHIFT) p.setStyle(Paint.Style.FILL_AND_STROKE);
                c.drawPath(path, p);
                if (icon == SHIFT_LOCK) {
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(cx - h * 0.38f, cy + h * 0.78f, cx + h * 0.38f, cy + h * 0.78f, p);
                }
                break;
            }
            case BACKSPACE: {
                float l = cx - h * 0.95f, rr = cx + h * 0.95f, t = cy - h * 0.62f, b = cy + h * 0.62f, tip = cx - h * 0.45f;
                path.moveTo(l, cy);
                path.lineTo(tip, t);
                path.lineTo(rr, t);
                path.lineTo(rr, b);
                path.lineTo(tip, b);
                path.close();
                c.drawPath(path, p);
                float xc = cx + h * 0.22f, d = h * 0.26f;
                c.drawLine(xc - d, cy - d, xc + d, cy + d, p);
                c.drawLine(xc - d, cy + d, xc + d, cy - d, p);
                break;
            }
            case GLOBE: {
                float rad = h * 0.85f;
                c.drawCircle(cx, cy, rad, p);
                r.set(cx - rad * 0.42f, cy - rad, cx + rad * 0.42f, cy + rad);
                c.drawOval(r, p);
                c.drawLine(cx - rad, cy, cx + rad, cy, p);
                float y1 = rad * 0.5f, w1 = (float) Math.sqrt(rad * rad - y1 * y1);
                c.drawLine(cx - w1, cy - y1, cx + w1, cy - y1, p);
                c.drawLine(cx - w1, cy + y1, cx + w1, cy + y1, p);
                break;
            }
            case EMOJI: {
                float rad = h * 0.85f;
                c.drawCircle(cx, cy, rad, p);
                r.set(cx - rad * 0.55f, cy - rad * 0.45f, cx + rad * 0.55f, cy + rad * 0.6f);
                c.drawArc(r, 25, 130, false, p);
                Paint.Style st = p.getStyle();
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(cx - rad * 0.33f, cy - rad * 0.22f, rad * 0.11f, p);
                c.drawCircle(cx + rad * 0.33f, cy - rad * 0.22f, rad * 0.11f, p);
                p.setStyle(st);
                break;
            }
            case ENTER: {
                float rr = cx + h * 0.7f, l = cx - h * 0.7f, t = cy - h * 0.6f, y = cy + h * 0.25f, a = h * 0.38f;
                path.moveTo(rr, t);
                path.lineTo(rr, y);
                path.lineTo(l, y);
                c.drawPath(path, p);
                c.drawLine(l, y, l + a, y - a, p);
                c.drawLine(l, y, l + a, y + a, p);
                break;
            }
            case SEARCH: {
                float rad = h * 0.5f, ox = cx - h * 0.15f, oy = cy - h * 0.15f;
                c.drawCircle(ox, oy, rad, p);
                c.drawLine(ox + rad * 0.72f, oy + rad * 0.72f, cx + h * 0.75f, cy + h * 0.75f, p);
                break;
            }
            case SEND: {
                path.moveTo(cx - h * 0.8f, cy - h * 0.7f);
                path.lineTo(cx + h * 0.85f, cy);
                path.lineTo(cx - h * 0.8f, cy + h * 0.7f);
                path.lineTo(cx - h * 0.45f, cy);
                path.close();
                p.setStyle(Paint.Style.FILL_AND_STROKE);
                c.drawPath(path, p);
                break;
            }
            case NEXT: case GO: {
                float l = cx - h * 0.75f, rr = cx + (icon == NEXT ? h * 0.45f : h * 0.75f), a = h * 0.42f;
                c.drawLine(l, cy, rr, cy, p);
                c.drawLine(rr, cy, rr - a, cy - a, p);
                c.drawLine(rr, cy, rr - a, cy + a, p);
                if (icon == NEXT) c.drawLine(cx + h * 0.78f, cy - h * 0.55f, cx + h * 0.78f, cy + h * 0.55f, p);
                break;
            }
            case DONE: {
                path.moveTo(cx - h * 0.7f, cy + h * 0.02f);
                path.lineTo(cx - h * 0.2f, cy + h * 0.5f);
                path.lineTo(cx + h * 0.75f, cy - h * 0.5f);
                c.drawPath(path, p);
                break;
            }
            case LEFT: chevron(c, cx, cy, h, -1, 0, p); break;
            case RIGHT: chevron(c, cx, cy, h, 1, 0, p); break;
            case UP: chevron(c, cx, cy, h, 0, -1, p); break;
            case DOWN: case HIDE: chevron(c, cx, cy, h, 0, 1, p); break;
            case HOME: case END: {
                int d = icon == HOME ? -1 : 1;
                chevron(c, cx + d * h * 0.05f, cy, h, d, 0, p);
                c.drawLine(cx + d * h * 0.6f, cy - h * 0.6f, cx + d * h * 0.6f, cy + h * 0.6f, p);
                break;
            }
            case SETTINGS: {
                float ro = h * 0.82f, ri = h * 0.58f;
                for (int i = 0; i < 16; i++) {
                    double a1 = Math.PI * 2 * i / 16 - Math.PI / 16;
                    float rad = (i % 2 == 0) ? ro : ri;
                    float x1 = cx + (float) Math.cos(a1) * rad, y1 = cy + (float) Math.sin(a1) * rad;
                    double a2 = a1 + Math.PI * 2 / 16;
                    float x2 = cx + (float) Math.cos(a2) * rad, y2 = cy + (float) Math.sin(a2) * rad;
                    if (i == 0) path.moveTo(x1, y1); else path.lineTo(x1, y1);
                    path.lineTo(x2, y2);
                }
                path.close();
                c.drawPath(path, p);
                c.drawCircle(cx, cy, h * 0.25f, p);
                break;
            }
            case CURSOR: {
                // I shaklidagi matn kursori va ikki yon strelka
                c.drawLine(cx, cy - h * 0.75f, cx, cy + h * 0.75f, p);
                c.drawLine(cx - h * 0.2f, cy - h * 0.75f, cx + h * 0.2f, cy - h * 0.75f, p);
                c.drawLine(cx - h * 0.2f, cy + h * 0.75f, cx + h * 0.2f, cy + h * 0.75f, p);
                float a = h * 0.22f;
                c.drawLine(cx - h * 0.85f, cy, cx - h * 0.85f + a, cy - a, p);
                c.drawLine(cx - h * 0.85f, cy, cx - h * 0.85f + a, cy + a, p);
                c.drawLine(cx + h * 0.85f, cy, cx + h * 0.85f - a, cy - a, p);
                c.drawLine(cx + h * 0.85f, cy, cx + h * 0.85f - a, cy + a, p);
                break;
            }
            case ONE_HAND: {
                r.set(cx - h * 0.55f, cy - h * 0.85f, cx + h * 0.55f, cy + h * 0.85f);
                c.drawRoundRect(r, h * 0.15f, h * 0.15f, p);
                Paint.Style st = p.getStyle();
                p.setStyle(Paint.Style.FILL);
                r.set(cx - h * 0.05f, cy + h * 0.05f, cx + h * 0.4f, cy + h * 0.7f);
                c.drawRect(r, p);
                p.setStyle(st);
                break;
            }
            case SWAP: {
                float a = h * 0.3f;
                c.drawLine(cx - h * 0.75f, cy - h * 0.3f, cx + h * 0.75f, cy - h * 0.3f, p);
                c.drawLine(cx + h * 0.75f, cy - h * 0.3f, cx + h * 0.75f - a, cy - h * 0.3f - a, p);
                c.drawLine(cx - h * 0.75f, cy + h * 0.3f, cx + h * 0.75f, cy + h * 0.3f, p);
                c.drawLine(cx - h * 0.75f, cy + h * 0.3f, cx - h * 0.75f + a, cy + h * 0.3f + a, p);
                break;
            }
            case EXPAND: {
                float o = h * 0.75f, a = h * 0.4f;
                c.drawLine(cx - o, cy - o, cx - o + a, cy - o, p);
                c.drawLine(cx - o, cy - o, cx - o, cy - o + a, p);
                c.drawLine(cx + o, cy + o, cx + o - a, cy + o, p);
                c.drawLine(cx + o, cy + o, cx + o, cy + o - a, p);
                c.drawLine(cx - o, cy - o, cx - h * 0.15f, cy - h * 0.15f, p);
                c.drawLine(cx + o, cy + o, cx + h * 0.15f, cy + h * 0.15f, p);
                break;
            }
            case CLOSE: {
                float d = h * 0.5f;
                c.drawLine(cx - d, cy - d, cx + d, cy + d, p);
                c.drawLine(cx - d, cy + d, cx + d, cy - d, p);
                break;
            }
        }
        p.setStyle(oldStyle);
        p.setStrokeWidth(oldWidth);
    }

    /** Burchak strelka: (dx, dy) — yo'nalish. */
    private static void chevron(Canvas c, float cx, float cy, float h, int dx, int dy, Paint p) {
        float a = h * 0.45f;
        if (dx != 0) {
            float tip = cx + dx * a * 0.6f;
            c.drawLine(tip, cy, tip - dx * a, cy - a, p);
            c.drawLine(tip, cy, tip - dx * a, cy + a, p);
        } else {
            float tip = cy + dy * a * 0.6f;
            c.drawLine(cx, tip, cx - a, tip - dy * a, p);
            c.drawLine(cx, tip, cx + a, tip - dy * a, p);
        }
    }
}
