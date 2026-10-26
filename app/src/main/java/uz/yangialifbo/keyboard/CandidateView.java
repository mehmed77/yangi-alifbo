package uz.yangialifbo.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;

/**
 * Klaviatura ustidagi qator: so'z takliflari [2-taklif] [1-taklif] [3-taklif].
 * Taklif yo'q paytda — asboblar paneli (emoji, tahrirlash, "Aa" konvertor, bir qo'l rejimi, sozlamalar, yashirish).
 * Takliflar o'rnida vaqtincha: o'rgatuvchi maslahat ("sh → ş · ⌫ — bekor") yoki "Aa" yo'nalishlarini tanlash.
 */
final class CandidateView extends View {

    interface Listener {
        void onPick(String word);
        void onHide(String word);   // uzoq bosish — bu so'zni boshqa taklif qilmaslik
        void onTool(int tool);      // asboblar panelidagi tugma
        void onToolLong(int tool);  // asbobni bosib turish ("Aa" — yo'nalish tanlash)
        void onChoice(int index);   // setChoices ro'yxatidan tanlandi
    }

    static final int TOOL_EMOJI = 0, TOOL_EDIT = 1, TOOL_CONVERT = 2, TOOL_ONE_HAND = 3, TOOL_SETTINGS = 4, TOOL_HIDE = 5;
    /** 0 — ikonka emas, "Aa" yozuvi (kirill/eski lotin → yangi alifbo) */
    private static final int[] TOOL_ICONS = {Icons.EMOJI, Icons.CURSOR, 0, Icons.ONE_HAND, Icons.SETTINGS, Icons.HIDE};

    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean longFired;
    private final Runnable longPress = new Runnable() {
        @Override public void run() {
            if (pressedSlot < 0) return;
            int slot = pressedSlot;
            boolean tools = toolsShown();
            String w = tools ? null : wordAt(slot);
            longFired = true;
            pressedSlot = -1;
            invalidate();
            if (haptics) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (tools) listener.onToolLong(slot);
            else if (w != null) listener.onHide(w);
        }
    };

    private static final int SLOTS = 3;
    private static final int[] ORDER = {1, 0, 2};   // chap, o'rta (eng yaxshi), o'ng

    private final Listener listener;
    private final float dp;
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint();
    private final Paint pressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private String[] words = new String[0];
    private int pressedSlot = -1;
    private Theme theme;
    private boolean haptics = true;
    private boolean toolbar = true;
    private boolean editOn, oneHandOn, convertOn = true;
    private String hint;            // o'rgatuvchi maslahat — keyingi tugmagacha takliflar o'rnida
    private String[] choices;       // tanlov tugmalari (masalan "Aa" yo'nalishlari)

    CandidateView(Context c, Listener l) {
        super(c);
        listener = l;
        dp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, c.getResources().getDisplayMetrics());
        text.setTextAlign(Paint.Align.CENTER);
    }

    void setTheme(Theme t) { theme = t; invalidate(); }
    void setHaptics(boolean h) { haptics = h; }

    /** Asboblar paneli: sozlamada o'chirilishi mumkin; faol holatlar ajratib ko'rsatiladi. */
    void setToolbar(boolean on, boolean edit, boolean oneHand, boolean convert) {
        toolbar = on; editOn = edit; oneHandOn = oneHand; convertOn = convert;
        a11yChanged();
        invalidate();
    }

    void setSuggestions(String[] w) {
        words = w == null ? new String[0] : w;
        a11yChanged();
        pressedSlot = -1;
        invalidate();
    }

    void setHint(String h) {
        if (h == null ? hint == null : h.equals(hint)) return;
        hint = h;
        a11yChanged();
        invalidate();
    }

    String getHint() { return hint; }

    /** null — tanlov yopiladi. */
    void setChoices(String[] c) {
        choices = c;
        a11yChanged();
        pressedSlot = -1;
        invalidate();
    }

    boolean choosing() { return choices != null; }

    private boolean toolsShown() { return choices == null && hint == null && words.length == 0 && toolbar; }
    private int slots() { return choices != null ? choices.length : hint != null ? 0 : toolsShown() ? TOOL_ICONS.length : SLOTS; }

    private String wordAt(int slot) {
        int idx = ORDER[slot];
        return idx < words.length ? words[idx] : null;
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(MeasureSpec.getSize(wSpec), (int) (44 * dp));
    }

    @Override
    protected void onDraw(Canvas c) {
        if (theme == null) return;
        c.drawColor(theme.bg);
        float h = getHeight();
        if (choices != null) { drawChoices(c, h); return; }
        if (hint != null) { drawHint(c, h); return; }
        if (toolsShown()) { drawTools(c, h); return; }
        float w = getWidth() / (float) SLOTS;
        for (int s = 0; s < SLOTS; s++) {
            String word = wordAt(s);
            if (word == null) continue;
            if (s == pressedSlot) {
                pressPaint.setColor(theme.keyPressed);
                rect.set(s * w + 4 * dp, 4 * dp, (s + 1) * w - 4 * dp, h - 4 * dp);
                c.drawRoundRect(rect, 8 * dp, 8 * dp, pressPaint);
            }
            boolean best = ORDER[s] == 0;
            text.setColor(theme.text);
            text.setTypeface(best ? medium : regular);
            float size = 17 * dp;
            text.setTextSize(size);
            while (text.measureText(word) > w - 12 * dp && size > 10 * dp) { size -= dp; text.setTextSize(size); }
            float cy = h / 2 - (text.descent() + text.ascent()) / 2;
            c.drawText(word, s * w + w / 2, cy, text);
        }
        line.setColor(theme.divider);
        line.setStrokeWidth(dp);
        for (int s = 1; s < SLOTS; s++) {
            if (wordAt(s - 1) != null || wordAt(s) != null) c.drawLine(s * w, h * 0.3f, s * w, h * 0.7f, line);
        }
    }

    private void drawHint(Canvas c, float h) {
        text.setColor(theme.hint);
        text.setTypeface(regular);
        float size = 15 * dp;
        text.setTextSize(size);
        while (text.measureText(hint) > getWidth() - 24 * dp && size > 10 * dp) { size -= dp; text.setTextSize(size); }
        c.drawText(hint, getWidth() / 2f, h / 2 - (text.descent() + text.ascent()) / 2, text);
    }

    private void drawChoices(Canvas c, float h) {
        int n = choices.length;
        float w = getWidth() / (float) n;
        for (int s = 0; s < n; s++) {
            pressPaint.setColor(s == pressedSlot ? theme.keyPressed : theme.keySpecial);
            rect.set(s * w + 4 * dp, 5 * dp, (s + 1) * w - 4 * dp, h - 5 * dp);
            c.drawRoundRect(rect, 8 * dp, 8 * dp, pressPaint);
            text.setColor(theme.text);
            text.setTypeface(medium);
            float size = 15 * dp;
            text.setTextSize(size);
            while (text.measureText(choices[s]) > w - 16 * dp && size > 10 * dp) { size -= dp; text.setTextSize(size); }
            c.drawText(choices[s], s * w + w / 2, h / 2 - (text.descent() + text.ascent()) / 2, text);
        }
    }

    private void drawTools(Canvas c, float h) {
        int n = TOOL_ICONS.length;
        float w = getWidth() / (float) n, size = Math.min(h * 0.5f, 22 * dp);
        for (int i = 0; i < n; i++) {
            float cx = i * w + w / 2, cy = h / 2;
            boolean active = (i == TOOL_EDIT && editOn) || (i == TOOL_ONE_HAND && oneHandOn);
            if (i == pressedSlot || active) {
                pressPaint.setColor(active ? theme.accent : theme.keyPressed);
                float r = h * 0.4f;
                c.drawCircle(cx, cy, r, pressPaint);
            }
            int color = active ? theme.onAccent : theme.hint;
            if (i == TOOL_CONVERT && !convertOn) color = (color & 0x00FFFFFF) | 0x55000000;   // parol/email maydonida — xira
            if (TOOL_ICONS[i] == 0) {
                text.setColor(color);
                text.setTypeface(medium);
                text.setTextSize(size * 0.85f);
                c.drawText("Aa", cx, cy - (text.descent() + text.ascent()) / 2, text);
            } else {
                iconPaint.setColor(color);
                Icons.draw(c, TOOL_ICONS[i], cx, cy, size, iconPaint);
            }
        }
    }

    // ---------- kirish imkoniyatlari (TalkBack): har bo'lak — virtual tugun ----------
    /** Bo'lak nomi: asbob (Layouts.TOOL_NAMES), tanlov yozuvi yoki taklif so'zi; maslahat va bo'sh joy — null. */
    private String slotName(int slot) {
        if (choices != null) return slot < choices.length ? choices[slot] : null;
        if (hint != null) return null;
        if (toolsShown()) return slot < Layouts.TOOL_NAMES.length ? Layouts.TOOL_NAMES[slot] : null;
        return slot < SLOTS ? wordAt(slot) : null;
    }

    private android.graphics.Rect slotRect(int slot) {
        int n = slots(), w = n == 0 ? 0 : getWidth() / n;
        return new android.graphics.Rect(slot * w, 0, (slot + 1) * w, getHeight());
    }

    private final AccessibilityNodeProvider a11y = new AccessibilityNodeProvider() {
        @Override public AccessibilityNodeInfo createAccessibilityNodeInfo(int id) {
            if (id == View.NO_ID) {
                AccessibilityNodeInfo host = AccessibilityNodeInfo.obtain(CandidateView.this);
                onInitializeAccessibilityNodeInfo(host);
                if (hint != null) host.setContentDescription(hint);
                for (int i = 0; i < slots(); i++) if (slotName(i) != null) host.addChild(CandidateView.this, i);
                return host;
            }
            String name = id >= 0 && id < slots() ? slotName(id) : null;
            if (name == null) return null;
            AccessibilityNodeInfo n = AccessibilityNodeInfo.obtain(CandidateView.this, id);
            n.setPackageName(getContext().getPackageName());
            n.setClassName("android.widget.Button");
            n.setParent(CandidateView.this);
            n.setContentDescription(name);
            android.graphics.Rect r = slotRect(id);
            n.setBoundsInParent(r);
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            r.offset(loc[0], loc[1]);
            n.setBoundsInScreen(r);
            n.setVisibleToUser(true);
            n.setEnabled(!(toolsShown() && id == TOOL_CONVERT && !convertOn));
            n.setClickable(true);
            n.addAction(AccessibilityNodeInfo.ACTION_CLICK);
            return n;
        }

        @Override public boolean performAction(int id, int action, android.os.Bundle args) {
            if (id == View.NO_ID) return performAccessibilityAction(action, args);
            if (action != AccessibilityNodeInfo.ACTION_CLICK || id < 0 || id >= slots() || slotName(id) == null) return false;
            if (choices != null) listener.onChoice(id);
            else if (toolsShown()) listener.onTool(id);
            else listener.onPick(wordAt(id));
            return true;
        }
    };

    @Override
    public AccessibilityNodeProvider getAccessibilityNodeProvider() { return a11y; }

    private int hoverSlot = -1;

    /**
     * Bo'laklar o'zgardi (takliflar, rejim): TalkBack eski tugunni ushlab qolmasin — eski so'z aytilib, ikki marta bosilganda
     * boshqasi qo'yilmasin. TalkBack o'chiq bo'lsa sendAccessibilityEvent hech narsa qilmaydi.
     */
    private void a11yChanged() {
        hoverSlot = -1;
        sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
    }

    @Override
    public boolean dispatchHoverEvent(MotionEvent e) {
        AccessibilityManager am = (AccessibilityManager) getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
        int n = slots();
        if (am == null || !am.isTouchExplorationEnabled() || n == 0) return super.dispatchHoverEvent(e);
        int slot = (int) (e.getX() / (getWidth() / (float) n));
        if (slot < 0 || slot >= n || slotName(slot) == null) slot = -1;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_HOVER_EXIT) slot = -1;
        if (slot != hoverSlot) {
            sendA11y(hoverSlot, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT);
            hoverSlot = slot;
            sendA11y(slot, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER);
        }
        return true;
    }

    private void sendA11y(int slot, int type) {
        ViewParent parent = getParent();
        String name = slot >= 0 && slot < slots() ? slotName(slot) : null;
        if (name == null || parent == null) return;
        AccessibilityEvent ev = AccessibilityEvent.obtain(type);
        ev.setPackageName(getContext().getPackageName());
        ev.setClassName("android.widget.Button");
        ev.setContentDescription(name);
        ev.setSource(this, slot);
        parent.requestSendAccessibilityEvent(this, ev);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        boolean tools = toolsShown(), choose = choices != null;
        int n = slots();
        if (n == 0) return true;            // maslahat — bosish hech narsa qilmaydi
        int slot = (int) (e.getX() / (getWidth() / (float) n));
        if (slot < 0 || slot >= n) slot = -1;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressedSlot = (slot >= 0 && (tools || choose || wordAt(slot) != null)) ? slot : -1;
                longFired = false;
                handler.removeCallbacks(longPress);
                if (pressedSlot >= 0 && !choose && (!tools || slot == TOOL_CONVERT)) handler.postDelayed(longPress, tools ? 450 : 600);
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
                    pressedSlot = -1;
                    invalidate();
                    if (choose) listener.onChoice(slot);
                    else if (tools) listener.onTool(slot);
                    else {
                        String w = wordAt(slot);
                        if (w != null) listener.onPick(w);
                    }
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
