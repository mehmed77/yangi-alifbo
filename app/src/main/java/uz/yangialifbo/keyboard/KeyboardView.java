package uz.yangialifbo.keyboard;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;
import java.util.Locale;

/** Klaviaturani chizuvchi va bosishlarni qabul qiluvchi oddiy View (tashqi kutubxonasiz). */
final class KeyboardView extends View {

    interface Listener {
        void onKey(Layouts.Key key);          // oddiy bosish
        void onLongKey(Layouts.Key key);      // uzoq bosish
        void onDeleteRepeat();                // Backspace bosib turilganda
        void onShiftChord(boolean start);     // shift ushlab turilgan holda boshqa tugma bosildi / shift qo'yib yuborildi
    }

    static final int SHIFT_OFF = 0, SHIFT_ONCE = 1, SHIFT_LOCK = 2;

    private static final int LONG_PRESS_MS = 380;
    private static final int REPEAT_START_MS = 380, REPEAT_MS = 50;

    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Paint keyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float dp;

    private Layouts.Layout layout;
    private int shift = SHIFT_OFF;
    private String spaceLabel = "";
    private String enterLabel = "↵";
    private boolean haptics = true;

    private Layouts.Key pressed;
    private int pressedPointer = -1;
    private boolean longFired;
    private int shiftPointer = -1;            // ushlab turilgan shift barmog'i

    private int bg, keyBg, keyBgSpecial, keyBgPressed, keyBgAccent, textColor, hintColor;

    KeyboardView(Context ctx, Listener l) {
        super(ctx);
        listener = l;
        dp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, ctx.getResources().getDisplayMetrics());
        textPaint.setTextAlign(Paint.Align.CENTER);
        hintPaint.setTextAlign(Paint.Align.RIGHT);
        applyTheme();
    }

    void applyTheme() {
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        if (night) {
            bg = 0xFF1B1D21; keyBg = 0xFF3A3D43; keyBgSpecial = 0xFF2A2C31; keyBgPressed = 0xFF5A5E66;
            keyBgAccent = 0xFF2F6FD0; textColor = 0xFFEDEFF2; hintColor = 0xFF9AA0A8;
        } else {
            bg = 0xFFD9DCE1; keyBg = 0xFFFFFFFF; keyBgSpecial = 0xFFB8BDC6; keyBgPressed = 0xFFC9CDD4;
            keyBgAccent = 0xFF1565C0; textColor = 0xFF1B1D21; hintColor = 0xFF7A8088;
        }
        invalidate();
    }

    int backgroundColor() { return bg; }
    // emoji paneli shu ranglarni ishlatadi (tungi/kunduzgi rejim bir xil)
    int keyColor() { return keyBg; }
    int specialKeyColor() { return keyBgSpecial; }
    int pressedKeyColor() { return keyBgPressed; }
    int accentColor() { return keyBgAccent; }
    int textColor() { return textColor; }
    int hintColor() { return hintColor; }

    void setLayout(Layouts.Layout l) { layout = l; cancelPress(); requestLayout(); invalidate(); }
    Layouts.Layout getKeyboardLayout() { return layout; }
    void setShift(int s) { shift = s; invalidate(); }
    int getShift() { return shift; }
    void setSpaceLabel(String s) { spaceLabel = s; invalidate(); }
    void setEnterLabel(String s) { enterLabel = s; invalidate(); }
    void setHaptics(boolean h) { haptics = h; }

    private float rowHeight() { return 54 * dp; }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int rows = layout == null ? 4 : layout.rows.size();
        int h = (int) (rows * rowHeight() + 8 * dp);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        positionKeys();
    }

    private void positionKeys() {
        if (layout == null) return;
        float w = getWidth(), rh = rowHeight(), top = 4 * dp;
        float side = 3 * dp;
        for (int ri = 0; ri < layout.rows.size(); ri++) {
            List<Layouts.Key> row = layout.rows.get(ri);
            float total = 0;
            for (Layouts.Key k : row) total += k.width;
            float unit = (w - 2 * side) / total, x = side;
            for (Layouts.Key k : row) {
                k.x = x; k.y = top + ri * rh; k.w = unit * k.width; k.h = rh;
                x += k.w;
            }
        }
    }

    // ---------- chizish ----------
    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(bg);
        if (layout == null) return;
        if (layout.rows.get(0).get(0).w == 0) positionKeys();
        float pad = 3 * dp, radius = 6 * dp;
        for (List<Layouts.Key> row : layout.rows) {
            for (Layouts.Key k : row) {
                if (k.code == Layouts.GAP) continue;
                rect.set(k.x + pad, k.y + pad + 2 * dp, k.x + k.w - pad, k.y + k.h - pad);
                int fill;
                if (k == pressed) fill = keyBgPressed;
                else if (k.code == Layouts.ENTER || (k.code == Layouts.SHIFT && shift == SHIFT_LOCK)) fill = keyBgAccent;
                else if (k.code == Layouts.CHAR || k.code == Layouts.SPACE) fill = keyBg;
                else fill = keyBgSpecial;
                keyPaint.setColor(fill);
                c.drawRoundRect(rect, radius, radius, keyPaint);
                drawLabel(c, k, fill == keyBgAccent);
            }
        }
    }

    private void drawLabel(Canvas c, Layouts.Key k, boolean onAccent) {
        String label;
        float size = 22 * dp;
        Typeface tf = Typeface.DEFAULT;
        switch (k.code) {
            case Layouts.SHIFT: label = shift == SHIFT_OFF ? "⇧" : "⬆"; break;
            case Layouts.DEL: label = "⌫"; break;
            case Layouts.TO_SYM: label = "?123"; size = 15 * dp; tf = Typeface.DEFAULT_BOLD; break;
            case Layouts.TO_SYM2: label = "=\\<"; size = 15 * dp; tf = Typeface.DEFAULT_BOLD; break;
            case Layouts.TO_ABC: label = "ABC"; size = 15 * dp; tf = Typeface.DEFAULT_BOLD; break;
            case Layouts.GLOBE: label = "🌐"; size = 19 * dp; break;
            case Layouts.EMOJI: label = Layouts.EMOJI_HINT; size = 19 * dp; break;
            case Layouts.SPACE: label = spaceLabel; size = 13 * dp; break;
            case Layouts.ENTER:
                label = enterLabel;
                size = enterLabel.length() > 2 ? 13 * dp : 22 * dp;
                break;
            default:
                label = k.text;
                if (k.isLetter() && shift != SHIFT_OFF && ("uz".equals(layout.id) || "ru".equals(layout.id) || "en".equals(layout.id))) label = label.toUpperCase(Locale.ROOT);
        }
        textPaint.setTypeface(tf);
        textPaint.setTextSize(size);
        textPaint.setColor(onAccent ? 0xFFFFFFFF : (k.code == Layouts.SPACE ? hintColor : textColor));
        float cy = k.y + k.h / 2 + 1 * dp - (textPaint.descent() + textPaint.ascent()) / 2;
        c.drawText(label, k.x + k.w / 2, cy, textPaint);

        if (k.alt != null && k.code == Layouts.CHAR) {
            hintPaint.setTextSize(10 * dp);
            hintPaint.setColor(hintColor);
            c.drawText(k.alt, k.x + k.w - 7 * dp, k.y + 17 * dp, hintPaint);
        }
    }

    // ---------- bosishlar ----------
    private Layouts.Key keyAt(float x, float y) {
        if (layout == null) return null;
        Layouts.Key best = null;
        for (List<Layouts.Key> row : layout.rows) {
            for (Layouts.Key k : row) {
                if (k.code == Layouts.GAP) continue;
                if (y >= k.y && y < k.y + k.h && x >= k.x && x < k.x + k.w) return k;
            }
        }
        // Chekkalardagi bo'shliqlar: eng yaqin tugma
        float bestD = Float.MAX_VALUE;
        for (List<Layouts.Key> row : layout.rows) {
            for (Layouts.Key k : row) {
                if (k.code == Layouts.GAP) continue;
                float dx = Math.max(Math.max(k.x - x, 0), x - (k.x + k.w));
                float dy = Math.max(Math.max(k.y - y, 0), y - (k.y + k.h));
                float d = dx * dx + dy * dy;
                if (d < bestD) { bestD = d; best = k; }
            }
        }
        return best;
    }

    private final Runnable longPressTask = new Runnable() {
        @Override public void run() {
            if (pressed == null) return;
            if (pressed.code == Layouts.DEL) {
                longFired = true;
                listener.onDeleteRepeat();
                handler.postDelayed(this, REPEAT_MS);
                return;
            }
            longFired = true;
            listener.onLongKey(pressed);
            if (haptics) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            pressed = null;
            invalidate();
        }
    };

    private void startPress(Layouts.Key k, int pointerId) {
        pressed = k;
        pressedPointer = pointerId;
        longFired = false;
        if (haptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        handler.removeCallbacks(longPressTask);
        if (k != null && (k.alt != null || k.code == Layouts.DEL || k.code == Layouts.SPACE || k.code == Layouts.GLOBE))
            handler.postDelayed(longPressTask, k.code == Layouts.DEL ? REPEAT_START_MS : LONG_PRESS_MS);
        invalidate();
    }

    /** Bosilgan tugmani "qo'yib yuborish" — agar uzoq bosish ishlamagan bo'lsa, oddiy bosish. */
    private void releasePress() {
        handler.removeCallbacks(longPressTask);
        Layouts.Key k = pressed;
        pressed = null;
        pressedPointer = -1;
        if (k != null && !longFired) listener.onKey(k);
        invalidate();
    }

    void cancelPress() {
        handler.removeCallbacks(longPressTask);
        pressed = null;
        pressedPointer = -1;
        endShiftChord();
        invalidate();
    }

    private void endShiftChord() {
        if (shiftPointer >= 0) {
            shiftPointer = -1;
            listener.onShiftChord(false);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        int id = e.getPointerId(idx);
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                shiftPointer = -1;
                startPress(keyAt(e.getX(idx), e.getY(idx)), id);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (pressed != null && pressed.code == Layouts.SHIFT && !longFired && shiftPointer < 0) {
                    // Shift ushlab turilibdi, boshqa barmoq harf bosdi — shift modifikator sifatida ishlaydi
                    handler.removeCallbacks(longPressTask);
                    shiftPointer = pressedPointer;
                    pressed = null;
                    pressedPointer = -1;
                    listener.onShiftChord(true);
                } else if (pressed != null) {
                    // Ikki barmoq bilan tez yozish: oldingi tugmani darhol yozamiz
                    releasePress();
                }
                startPress(keyAt(e.getX(idx), e.getY(idx)), id);
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (pressed == null || pressedPointer < 0) return true;
                int pi = e.findPointerIndex(pressedPointer);
                if (pi < 0) return true;
                Layouts.Key k = keyAt(e.getX(pi), e.getY(pi));
                if (k != pressed && !longFired && pressed.code != Layouts.DEL) {
                    // barmoq boshqa tugmaga sirpandi
                    handler.removeCallbacks(longPressTask);
                    pressed = k;
                    if (k != null && k.alt != null) handler.postDelayed(longPressTask, LONG_PRESS_MS);
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP:
                if (id == shiftPointer) endShiftChord();
                else if (id == pressedPointer) releasePress();
                return true;
            case MotionEvent.ACTION_UP:
                if (id == shiftPointer) {
                    endShiftChord();
                    if (pressed != null) releasePress();
                } else if (pressedPointer < 0 || id == pressedPointer) {
                    releasePress();
                    endShiftChord();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                cancelPress();
                return true;
        }
        return super.onTouchEvent(e);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        handler.removeCallbacksAndMessages(null);
    }
}
