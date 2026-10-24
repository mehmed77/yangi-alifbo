package uz.yangialifbo.keyboard;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** Klaviatura ustidagi so'z takliflari qatori: [2-taklif] [1-taklif] [3-taklif]. */
final class CandidateView extends View {

    interface Listener {
        void onPick(String word);
        void onHide(String word);   // uzoq bosish — bu so'zni boshqa taklif qilmaslik
    }

    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean longFired;
    private final Runnable longPress = new Runnable() {
        @Override public void run() {
            if (pressedSlot < 0) return;
            String w = wordAt(pressedSlot);
            longFired = true;
            pressedSlot = -1;
            invalidate();
            if (w != null) {
                if (haptics) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                listener.onHide(w);
            }
        }
    };

    private static final int SLOTS = 3;
    private static final int[] ORDER = {1, 0, 2};   // chap, o'rta (eng yaxshi), o'ng

    private final Listener listener;
    private final float dp;
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint();
    private final Paint pressPaint = new Paint();
    private String[] words = new String[0];
    private int pressedSlot = -1;
    private int bg, fg, divider, pressed;
    private boolean haptics = true;

    CandidateView(Context c, Listener l) {
        super(c);
        listener = l;
        dp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, c.getResources().getDisplayMetrics());
        text.setTextAlign(Paint.Align.CENTER);
        applyTheme();
    }

    void applyTheme() {
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        bg = night ? 0xFF1B1D21 : 0xFFD9DCE1;
        fg = night ? 0xFFEDEFF2 : 0xFF1B1D21;
        divider = night ? 0xFF3A3D43 : 0xFFB8BDC6;
        pressed = night ? 0xFF3A3D43 : 0xFFC9CDD4;
        invalidate();
    }

    void setHaptics(boolean h) { haptics = h; }

    void setSuggestions(String[] w) {
        words = w == null ? new String[0] : w;
        pressedSlot = -1;
        invalidate();
    }

    private String wordAt(int slot) {
        int idx = ORDER[slot];
        return idx < words.length ? words[idx] : null;
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(MeasureSpec.getSize(wSpec), (int) (42 * dp));
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(bg);
        float w = getWidth() / (float) SLOTS, h = getHeight();
        for (int s = 0; s < SLOTS; s++) {
            String word = wordAt(s);
            if (word == null) continue;
            if (s == pressedSlot) { pressPaint.setColor(pressed); c.drawRect(s * w, 0, (s + 1) * w, h, pressPaint); }
            text.setColor(fg);
            text.setTypeface(ORDER[s] == 0 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            float size = 17 * dp;
            text.setTextSize(size);
            while (text.measureText(word) > w - 12 * dp && size > 10 * dp) { size -= dp; text.setTextSize(size); }
            float cy = h / 2 - (text.descent() + text.ascent()) / 2;
            c.drawText(word, s * w + w / 2, cy, text);
        }
        line.setColor(divider);
        line.setStrokeWidth(dp);
        for (int s = 1; s < SLOTS; s++) {
            if (wordAt(s - 1) != null || wordAt(s) != null) c.drawLine(s * w, h * 0.25f, s * w, h * 0.75f, line);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int slot = (int) (e.getX() / (getWidth() / (float) SLOTS));
        if (slot < 0 || slot >= SLOTS) slot = -1;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressedSlot = (slot >= 0 && wordAt(slot) != null) ? slot : -1;
                longFired = false;
                handler.removeCallbacks(longPress);
                if (pressedSlot >= 0) handler.postDelayed(longPress, 600);
                if (pressedSlot >= 0 && haptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (pressedSlot >= 0 && slot != pressedSlot) {
                    handler.removeCallbacks(longPress);
                    pressedSlot = -1;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(longPress);
                if (longFired) { longFired = false; return true; }
                if (pressedSlot >= 0 && slot == pressedSlot) {
                    String w = wordAt(slot);
                    pressedSlot = -1;
                    invalidate();
                    if (w != null) listener.onPick(w);
                } else { pressedSlot = -1; invalidate(); }
                return true;
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(longPress);
                pressedSlot = -1;
                invalidate();
                return true;
        }
        return true;
    }
}
