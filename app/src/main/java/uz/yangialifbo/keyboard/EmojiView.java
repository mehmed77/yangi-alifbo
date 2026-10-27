package uz.yangialifbo.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;
import android.widget.OverScroller;

/**
 * Emoji paneli (tashqi kutubxonasiz): tepada toifa tablari, o'rtada aylantiriladigan to'r, pastda ABC, 🔍, bo'sh joy, ⌫.
 * Tez chizilishi uchun faqat ko'rinib turgan qatorlar chiziladi, onDraw ichida obyekt yaratilmaydi.
 */
final class EmojiView extends View {

    interface Listener {
        void onEmoji(String emoji);
        void onEmojiKey(int code);         // Layouts.TO_ABC, Layouts.SPACE, Layouts.DEL, EmojiView.SEARCH
        void onDeleteRepeat();             // ⌫ bosib turilganda
    }

    // ⌫ takrori: klaviaturadagi kabi uzoq bosish sozlamasidan (TapFilter); Avto — 380 / 50
    private int repeatStartMs = TapFilter.repeatStartMs(TapFilter.longPressMs(TapFilter.LONG_AUTO, 0)),
            repeatMs = TapFilter.repeatMs(TapFilter.longPressMs(TapFilter.LONG_AUTO, 0));
    /** 🔍 — emoji qidiruvi (1.6.0 F3); Layouts kodlari bilan to'qnashmaydi. */
    static final int SEARCH = -100;
    private static final int BTN_ABC = 0, BTN_SEARCH = 1, BTN_SPACE = 2, BTN_DEL = 3, BTNS = 4;
    private static final float[] BTN_WIDTH = {1.5f, 1.3f, 3.7f, 1.5f};
    private static final String[] BTN_LABEL = {"ABC", "", "", "⌫"};
    /** TalkBack nomlari (UI-SPEC). */
    static final String[] BTN_NAMES = {"Harflarga qaytiş", "Emoji qidiriş", "Böşliq", "Öçiriş"};
    private static final int[] BTN_CODES = {Layouts.TO_ABC, SEARCH, Layouts.SPACE, Layouts.DEL};

    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final float dp;
    private final Paint emojiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final OverScroller scroller;
    private final int touchSlop, minFling, maxFling;
    private VelocityTracker velocity;

    private EmojiData data;
    private String[] recents = new String[0];
    private int tab;                       // 0 — "Oxirgilar", keyin data.categories
    private String[] shown = new String[0];
    private int panelHeight;
    private boolean haptics = true;

    // o'lchamlar (onSizeChanged)
    private float tabH, barH, gridTop, gridBottom, cellW, rowH;
    private int cols = 8;
    private int offset;                    // to'r qancha aylantirilgan (px)

    // bosish holati
    private static final int AREA_NONE = 0, AREA_TABS = 1, AREA_GRID = 2, AREA_BAR = 3;
    private int area = AREA_NONE, pressedCell = -1, pressedTab = -1, pressedBtn = -1;
    private float downY, lastY;
    private boolean dragging, repeatFired;

    private int bg, keyBg, keyBgSpecial, keyBgPressed, accent, textColor, hintColor, divider;
    private boolean outline;               // yuqori kontrast: tugma chegarasi va ajratuvchi divider rangida (WCAG 1.4.11 ≥ 3:1)
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    EmojiView(Context ctx, Listener l) {
        super(ctx);
        listener = l;
        dp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, ctx.getResources().getDisplayMetrics());
        scroller = new OverScroller(ctx);
        ViewConfiguration vc = ViewConfiguration.get(ctx);
        touchSlop = vc.getScaledTouchSlop();
        minFling = vc.getScaledMinimumFlingVelocity();
        maxFling = vc.getScaledMaximumFlingVelocity();
        emojiPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextAlign(Paint.Align.CENTER);
        outlinePaint.setStyle(Paint.Style.STROKE);
        outlinePaint.setStrokeWidth(1.5f * dp);
    }

    /** Ranglar (va yuqori kontrastda chegara) klaviaturadan olinadi — tungi/kunduzgi rejim bir xil. */
    void applyTheme(KeyboardView kv) {
        bg = kv.backgroundColor(); keyBg = kv.keyColor(); keyBgSpecial = kv.specialKeyColor();
        keyBgPressed = kv.pressedKeyColor(); accent = kv.accentColor();
        textColor = kv.textColor(); hintColor = kv.hintColor();
        Theme t = kv.getTheme();
        outline = t != null && t.outline;
        divider = t != null ? t.divider : keyBgSpecial;
        outlinePaint.setColor(divider);
        invalidate();
    }

    /** Uzoq bosish (ms, KeyboardView.longPressMs) — ⌫ takrori klaviaturadagi bilan bir xil. */
    void setLongPress(int ms) {
        repeatStartMs = TapFilter.repeatStartMs(ms);
        repeatMs = TapFilter.repeatMs(ms);
    }

    void setHaptics(boolean h) { haptics = h; }

    /** Klaviatura (takliflar qatori bilan) balandligi — panel almashganda oyna sakramasin. */
    void setPanelHeight(int h) {
        if (h != panelHeight) { panelHeight = h; requestLayout(); }
    }

    /** @param d null — hali yuklanmoqda */
    void setData(EmojiData d, String[] recent) {
        data = d;
        recents = recent == null ? new String[0] : recent;
        // Oxirgilar bo'sh bo'lsa — Smayllardan boshlaymiz
        selectTab(recents.length == 0 && d != null && !d.categories.isEmpty() ? 1 : 0);
    }

    private int tabCount() { return 1 + (data == null ? 0 : data.categories.size()); }

    private String tabIcon(int t) { return t == 0 ? EmojiData.KNOWN[0][2] : data.categories.get(t - 1).icon; }

    private void selectTab(int t) {
        tab = t;
        if (t == 0 || data == null) shown = t == 0 ? recents : new String[0];
        else shown = data.categories.get(t - 1).emojis;
        scroller.forceFinished(true);
        offset = 0;
        pressedCell = -1;
        invalidate();
    }

    // ---------- o'lchamlar ----------
    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int h = panelHeight > 0 ? panelHeight : (int) (4 * 54 * dp + 8 * dp + 42 * dp);
        setMeasuredDimension(MeasureSpec.getSize(wSpec), h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        tabH = 42 * dp;
        barH = 54 * dp;
        gridTop = tabH;
        gridBottom = h - barH;
        cols = Math.max(6, (int) (w / (44 * dp)));
        cellW = w / (float) cols;
        rowH = Math.min(cellW, 48 * dp);
        emojiPaint.setTextSize(Math.min(cellW, rowH) * 0.62f);
        offset = Math.min(offset, maxOffset());
    }

    private int rows() { return (shown.length + cols - 1) / cols; }

    private int maxOffset() {
        return Math.max(0, (int) (rows() * rowH - (gridBottom - gridTop)));
    }

    // ---------- chizish ----------
    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(bg);
        float w = getWidth();
        if (w == 0) return;
        drawGrid(c, w);
        drawTabs(c, w);
        drawBar(c, w);
    }

    private void drawGrid(Canvas c, float w) {
        if (data == null || shown.length == 0) {
            textPaint.setTypeface(Typeface.DEFAULT);
            textPaint.setTextSize(15 * dp);
            textPaint.setColor(hintColor);
            String msg = data == null ? "Yuklanmoqda…" : tab == 0 ? "Hali emoji yöq" : "";
            c.drawText(msg, w / 2, (gridTop + gridBottom) / 2, textPaint);
            return;
        }
        c.save();
        c.clipRect(0, gridTop, w, gridBottom);
        int first = (int) (offset / rowH), last = (int) ((offset + gridBottom - gridTop) / rowH);
        float base = -(emojiPaint.descent() + emojiPaint.ascent()) / 2;
        for (int r = first; r <= last; r++) {
            float top = gridTop + r * rowH - offset;
            for (int col = 0; col < cols; col++) {
                int i = r * cols + col;
                if (i >= shown.length) break;
                if (i == pressedCell) {
                    fill.setColor(keyBgPressed);
                    rect.set(col * cellW + 2 * dp, top + 2 * dp, (col + 1) * cellW - 2 * dp, top + rowH - 2 * dp);
                    c.drawRoundRect(rect, 8 * dp, 8 * dp, fill);
                    if (outline) c.drawRoundRect(rect, 8 * dp, 8 * dp, outlinePaint);
                }
                c.drawText(shown[i], col * cellW + cellW / 2, top + rowH / 2 + base, emojiPaint);
            }
        }
        c.restore();
    }

    private void drawTabs(Canvas c, float w) {
        int n = tabCount();
        float tw = w / n;
        fill.setColor(bg);
        c.drawRect(0, 0, w, tabH, fill);
        float size = Math.min(20 * dp, tw * 0.6f);
        emojiPaint.setTextSize(size);
        float base = -(emojiPaint.descent() + emojiPaint.ascent()) / 2;
        for (int t = 0; t < n; t++) {
            if (t == pressedTab) {
                fill.setColor(keyBgPressed);
                c.drawRect(t * tw, 0, (t + 1) * tw, tabH, fill);
            }
            emojiPaint.setAlpha(t == tab ? 255 : 120);
            c.drawText(tabIcon(t), t * tw + tw / 2, tabH / 2 + base, emojiPaint);
        }
        emojiPaint.setAlpha(255);
        emojiPaint.setTextSize(Math.min(cellW, rowH) * 0.62f);
        fill.setColor(outline ? divider : keyBgSpecial);
        c.drawRect(0, tabH - dp, w, tabH, fill);   // ajratuvchi chiziq (yuqori kontrastda — chegara rangida)
        fill.setColor(accent);
        if (tab < n) c.drawRect(tab * tw + tw * 0.2f, tabH - 3 * dp, (tab + 1) * tw - tw * 0.2f, tabH, fill);
    }

    private float btnUnit(float w) {
        float sum = 0;
        for (float bw : BTN_WIDTH) sum += bw;
        return (w - 6 * dp) / sum;
    }

    private float btnLeft(int b, float w) {
        float unit = btnUnit(w), x = 3 * dp;
        for (int i = 0; i < b; i++) x += BTN_WIDTH[i] * unit;
        return x;
    }

    private void drawBar(Canvas c, float w) {
        float unit = btnUnit(w);
        float top = getHeight() - barH, pad = 3 * dp;
        for (int b = 0; b < BTNS; b++) {
            float x = btnLeft(b, w);
            rect.set(x + pad, top + pad + 2 * dp, x + BTN_WIDTH[b] * unit - pad, top + barH - pad);
            fill.setColor(b == pressedBtn ? keyBgPressed : b == BTN_SPACE ? keyBg : keyBgSpecial);
            c.drawRoundRect(rect, 6 * dp, 6 * dp, fill);
            if (outline) c.drawRoundRect(rect, 6 * dp, 6 * dp, outlinePaint);   // yuqori kontrast: tugma chegarasi (KeyboardView kabi)
            if (b == BTN_SEARCH) {
                iconPaint.setColor(textColor);
                Icons.draw(c, Icons.SEARCH, rect.centerX(), rect.centerY(), Math.min(rect.height() * 0.5f, 22 * dp), iconPaint);
                continue;
            }
            String label = BTN_LABEL[b];
            if (label.isEmpty()) continue;
            textPaint.setTypeface(b == BTN_ABC ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            textPaint.setTextSize(b == BTN_ABC ? 15 * dp : 22 * dp);
            textPaint.setColor(textColor);
            float cy = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2;
            c.drawText(label, rect.centerX(), cy, textPaint);
        }
    }

    // ---------- bosishlar ----------
    private int cellAt(float x, float y) {
        if (y < gridTop || y >= gridBottom || x < 0 || cellW <= 0) return -1;
        int col = Math.min(cols - 1, (int) (x / cellW));
        int row = (int) ((y - gridTop + offset) / rowH);
        int i = row * cols + col;
        return i < shown.length ? i : -1;
    }

    private int tabAt(float x) {
        int n = tabCount();
        return Math.max(0, Math.min(n - 1, (int) (x / (getWidth() / (float) n))));
    }

    private int btnAt(float x) {
        float w = getWidth();
        for (int b = 1; b < BTNS; b++) if (x < btnLeft(b, w)) return b - 1;
        return BTNS - 1;
    }

    private final Runnable repeat = new Runnable() {
        @Override public void run() {
            if (pressedBtn != BTN_DEL) return;
            repeatFired = true;
            listener.onDeleteRepeat();
            handler.postDelayed(this, repeatMs);
        }
    };

    private void tap() { if (haptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP) return true;  // faqat birinchi barmoq
        float x = e.getX(), y = e.getY();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                scroller.forceFinished(true);
                dragging = false;
                repeatFired = false;
                downY = lastY = y;
                pressedCell = pressedTab = pressedBtn = -1;
                if (y < tabH) { area = AREA_TABS; pressedTab = tabAt(x); tap(); }
                else if (y >= getHeight() - barH) {
                    area = AREA_BAR;
                    pressedBtn = btnAt(x);
                    tap();
                    if (pressedBtn == BTN_DEL) handler.postDelayed(repeat, repeatStartMs);
                } else {
                    area = AREA_GRID;
                    if (velocity == null) velocity = VelocityTracker.obtain(); else velocity.clear();
                    velocity.addMovement(e);
                    pressedCell = cellAt(x, y);
                    if (pressedCell >= 0) tap();
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (area == AREA_GRID) {
                    if (velocity != null) velocity.addMovement(e);
                    if (!dragging && Math.abs(y - downY) > touchSlop) { dragging = true; pressedCell = -1; lastY = y; }
                    if (dragging) {
                        offset = Math.max(0, Math.min(maxOffset(), offset + (int) (lastY - y)));
                        lastY = y;
                    }
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(repeat);
                if (area == AREA_GRID) {
                    if (dragging && velocity != null) {
                        velocity.addMovement(e);
                        velocity.computeCurrentVelocity(1000, maxFling);
                        int vy = (int) velocity.getYVelocity();
                        if (Math.abs(vy) > minFling) {
                            scroller.fling(0, offset, 0, -vy, 0, 0, 0, maxOffset());
                            postInvalidateOnAnimation();
                        }
                    } else if (pressedCell >= 0 && cellAt(x, y) == pressedCell) {
                        listener.onEmoji(shown[pressedCell]);
                    }
                } else if (area == AREA_TABS) {
                    if (pressedTab >= 0 && y < tabH && tabAt(x) == pressedTab) selectTab(pressedTab);
                } else if (area == AREA_BAR && pressedBtn >= 0 && !repeatFired) {
                    int b = pressedBtn;
                    pressedBtn = -1;
                    listener.onEmojiKey(BTN_CODES[b]);
                }
                resetPress();
                return true;
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(repeat);
                resetPress();
                return true;
        }
        return true;
    }

    private void resetPress() {
        area = AREA_NONE;
        pressedCell = pressedTab = pressedBtn = -1;
        dragging = false;
        invalidate();
    }

    @Override
    public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            offset = Math.max(0, Math.min(maxOffset(), scroller.getCurrY()));
            postInvalidateOnAnimation();
        }
    }

    // ---------- kirish imkoniyatlari (TalkBack): pastki qator tugmalari — virtual tugunlar ----------
    private android.graphics.Rect btnRect(int b) {
        float w = getWidth();
        int left = (int) btnLeft(b, w), right = b + 1 < BTNS ? (int) btnLeft(b + 1, w) : getWidth();
        return new android.graphics.Rect(left, (int) (getHeight() - barH), right, getHeight());
    }

    private final AccessibilityNodeProvider a11y = new AccessibilityNodeProvider() {
        @Override public AccessibilityNodeInfo createAccessibilityNodeInfo(int id) {
            if (id == View.NO_ID) {
                AccessibilityNodeInfo host = AccessibilityNodeInfo.obtain(EmojiView.this);
                onInitializeAccessibilityNodeInfo(host);
                for (int b = 0; b < BTNS; b++) host.addChild(EmojiView.this, b);
                return host;
            }
            if (id < 0 || id >= BTNS) return null;
            AccessibilityNodeInfo n = AccessibilityNodeInfo.obtain(EmojiView.this, id);
            n.setPackageName(getContext().getPackageName());
            n.setClassName("android.widget.Button");
            n.setParent(EmojiView.this);
            n.setContentDescription(BTN_NAMES[id]);
            android.graphics.Rect r = btnRect(id);
            n.setBoundsInParent(r);
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            r.offset(loc[0], loc[1]);
            n.setBoundsInScreen(r);
            n.setVisibleToUser(true);
            n.setEnabled(true);
            n.setClickable(true);
            n.addAction(AccessibilityNodeInfo.ACTION_CLICK);
            return n;
        }

        @Override public boolean performAction(int id, int action, android.os.Bundle args) {
            if (id == View.NO_ID) return performAccessibilityAction(action, args);
            if (action != AccessibilityNodeInfo.ACTION_CLICK || id < 0 || id >= BTNS) return false;
            listener.onEmojiKey(BTN_CODES[id]);
            return true;
        }
    };

    @Override
    public AccessibilityNodeProvider getAccessibilityNodeProvider() { return a11y; }

    private int hoverBtn = -1;

    @Override
    public boolean dispatchHoverEvent(MotionEvent e) {
        AccessibilityManager am = (AccessibilityManager) getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am == null || !am.isTouchExplorationEnabled()) return super.dispatchHoverEvent(e);
        int b = e.getY() >= getHeight() - barH ? btnAt(e.getX()) : -1;
        if (e.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) b = -1;
        if (b != hoverBtn) {
            sendA11y(hoverBtn, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT);
            hoverBtn = b;
            sendA11y(b, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER);
        }
        return b >= 0 || super.dispatchHoverEvent(e);
    }

    private void sendA11y(int b, int type) {
        ViewParent parent = getParent();
        if (b < 0 || b >= BTNS || parent == null) return;
        AccessibilityEvent ev = AccessibilityEvent.obtain(type);
        ev.setPackageName(getContext().getPackageName());
        ev.setClassName("android.widget.Button");
        ev.setContentDescription(BTN_NAMES[b]);
        ev.setSource(this, b);
        parent.requestSendAccessibilityEvent(this, ev);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        handler.removeCallbacksAndMessages(null);
        if (velocity != null) { velocity.recycle(); velocity = null; }
    }
}
