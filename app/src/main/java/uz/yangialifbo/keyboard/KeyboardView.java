package uz.yangialifbo.keyboard;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Klaviaturani chizuvchi va bosishlarni qabul qiluvchi oddiy View (tashqi kutubxonasiz). */
final class KeyboardView extends View {

    interface Listener {
        void onKey(Layouts.Key key);                  // oddiy bosish
        void onLongKey(Layouts.Key key);              // uzoq bosish: bo'sh joy, 🌐, vergul (emoji)
        void onMoreKey(Layouts.Key key, String text); // variantlar oynasidan tanlandi (s → ş …)
        void onDeleteRepeat();                        // Backspace bosib turilganda
        void onShiftChord(boolean start);             // shift ushlab turilgan holda boshqa tugma bosildi / shift qo'yib yuborildi
        void onCursor(int steps);                     // bo'sh joyda barmoq surildi: kursor chapga (−) / o'ngga (+)
        void onCursorDrag(boolean active);            // bo'sh joyda surish rejimi yoqildi / tugadi ("◀ ▶" ko'rinishi)
        void onDeleteSwipe(int words, boolean done);  // ⌫ dan chapga surish: nechta so'z belgilangan; done — qo'yib yuborildi (0 — bekor)
        void onGesture(float[] xs, float[] ys, int n); // surib yoziş (2.0 F2): iz tugadi — nuqtalar nusxasi (piksel, shu View'da)
    }

    static final int SHIFT_OFF = 0, SHIFT_ONCE = 1, SHIFT_LOCK = 2;
    static final int HAND_OFF = 0, HAND_LEFT = 1, HAND_RIGHT = 2;

    // Uzoq bosish va ⌫ takrori (1.9.0 F2: sozlama "Avto" — tizim "Touch & hold delay"; qiymatlar TapFilter'da hisoblanadi)
    private int longPressMs = 350, repeatStartMs = 380, repeatMs = 50;
    // Surish chegaralari va bir qo'l kengligi klaviatura o'lchamiga bog'liq emas (D-034 — sinalgan qiymatlar)
    private static final float CURSOR_STEP_DP = 9, DEL_STEP_DP = 24, ONE_HAND_WIDTH = 0.84f;

    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Paint keyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final RectF rect = new RectF();
    private final float dp, padX, padY, radius;

    private Layouts.Layout layout;
    private Theme theme;
    private KeyPopupView popup;
    private int shift = SHIFT_OFF;
    private String spaceLabel = "";
    private boolean spaceGlobe;
    private int enterIcon = Icons.ENTER;
    private boolean haptics = true;
    private boolean preview = true;       // bosilgan harf tugma ustida kattalashib ko'rinadi
    private boolean numberRow;            // balandlik raqamlar qatori bilan hisoblanadi (sahifa almashganda sakramasin)
    // Klaviatura o'lchami (KeySize): qator balandligi, harf koeffitsienti, qalin harf, burchak belgilari
    private float rowDp = KeySize.ROW_DP, numberRowDp = KeySize.NUMBER_ROW_DP, labelScale = 1f;
    private boolean bold, cornerHints = true;
    private int oneHand = HAND_OFF;
    private boolean selectMode;           // tahrirlash panelida "Belgilash" yoqilgan
    private final List<Layouts.Key> handKeys = new ArrayList<>();

    private Layouts.Key pressed;
    private int pressedPointer = -1;
    private boolean longFired;
    private int shiftPointer = -1;            // ushlab turilgan shift barmog'i
    private Layouts.Key moreKey;              // variantlar oynasi ochiq (shu tugmaniki)
    private CursorDrag drag;                  // bo'sh joyda surish (14dp chegara, 9dp qadam) — sof mantiq
    private boolean spaceCursor = true;       // sozlama: bo'sh joyda surish kursorni siljitadi
    private boolean password;                 // parol maydoni: nusxa/kesish o'chiq, TalkBack harflarni aytmaydi
    private int hoverKey = -1;                // TalkBack: barmoq ostidagi tugma (virtual tugun raqami)
    private boolean delSwipe;                 // ⌫ dan chapga surilmoqda
    private int delWords;                     // shu paytgacha belgilangan so'zlar soni
    private float downX;
    // Ehtimoliy tegish (1.5.0 F2): ko'rinmas chegara — mantiq TouchDecoder'da (sof, test qilinadi)
    private final TouchDecoder decoder = new TouchDecoder();
    private Layouts.Key[] decKeys = new Layouts.Key[0];   // decoder tugmalari tartibi (faqat harflar sahifasidagi harflar)
    private String decGeom = "";              // oxirgi harflar geometriyasi — o'zgarsa siljish yangidan o'rganiladi
    private Layouts.Layout decLayout;         // decKeys qaysi joylashuvniki
    private boolean touchOn;                  // sozlama + maydon (parol/texnik/inkognito — o'chiq)
    private Layouts.Key rawDown, decodedDown; // bosilganda: oddiy eng yaqin tugma va dekoder tanlagani
    private float pressX, pressY;             // bosish nuqtasi (siljishni o'rganish uchun — so'z tugaguncha, harfsiz)
    // Oson yoziş (1.9.0 F2): sakrovchi tegish filtri — faqat oxirgi harf va vaqt, xotirada (null — o'chiq)
    private TapFilter tapFilter;
    private float[] filterPrior;              // AlifboIME bergan keyingi harf ehtimollari (setTouchPrior) — filtr uchun
    private String filterAlphabet;
    private int priorSeq, typedSeq;           // prior oxirgi harf yozilgandan keyin yangilanganmi (eskisi — DOUBLE_OK ro'yxati)
    private boolean bounce;                   // shu bosish sakrash deb topildi: tebranish/ovoz/ko'rinish yo'q, harf yozilmaydi
    private boolean sound;                    // tugma ovozi (ruxsatsiz AudioManager.playSoundEffect)
    private AudioManager audio;
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    // Surib yoziş (2.0 F2, beta): iz nuqtalari FAQAT xotirada — qo'yib yuborilgach nusxasi dekoderga, o'zi iz so'nishi bilan (200 ms)
    // tozalanadi. Sozlama o'chiq (standart) — hech narsa yig'ilmaydi, xulq avvalgidek. Mantiq — GestureDecoder (sof, test qilinadi).
    private final GestureDecoder gesture = new GestureDecoder();
    private boolean gestureOn;                // sozlama + maydon (AlifboIME: parol/texnik/TalkBack — o'chiq)
    private final float[] gx = new float[GestureDecoder.MAX_POINTS], gy = new float[GestureDecoder.MAX_POINTS];
    private int gn;                           // yig'ilgan nuqtalar soni
    private boolean gestureArmed;             // harf tugmasidan boshlandi — nuqtalar yig'ilmoqda (hali oddiy bosish)
    private boolean gestureActive;            // surish rejimi: uzoq bosish, ko'rinish, sirpanish, TouchDecoder, TapFilter — chetda
    private long trailUp;                     // iz qo'yib yuborilgan vaqt (so'nish uchun; 0 — yo'q)
    private static final int TRAIL_POINTS = 48, TRAIL_FADE_MS = 200, TRAIL_CLEAR_MS = TRAIL_FADE_MS + 20;
    private final Paint trailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Runnable clearTrail = new Runnable() {
        @Override public void run() { dropGesture(); invalidate(); }
    };

    KeyboardView(Context ctx, Listener l) {
        super(ctx);
        listener = l;
        dp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, ctx.getResources().getDisplayMetrics());
        padX = 3 * dp;
        padY = 4.5f * dp;
        radius = 7 * dp;
        drag = new CursorDrag(14 * dp, CURSOR_STEP_DP * dp);
        textPaint.setTextAlign(Paint.Align.CENTER);
        hintPaint.setTextAlign(Paint.Align.RIGHT);
        hintPaint.setTypeface(regular);
        outlinePaint.setStyle(Paint.Style.STROKE);
        outlinePaint.setStrokeWidth(1.5f * dp);
        trailPaint.setStyle(Paint.Style.STROKE);
        trailPaint.setStrokeWidth(3 * dp);
        trailPaint.setStrokeCap(Paint.Cap.ROUND);
        handKeys.add(new Layouts.Key(Layouts.HAND_SWAP, null, null, 1f));
        handKeys.add(new Layouts.Key(Layouts.HAND_FULL, null, null, 1f));
        boolean night = (ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        theme = Theme.preset(Theme.AUTO, night);
    }

    void setTheme(Theme t) { theme = t; invalidate(); }
    Theme getTheme() { return theme; }
    void setPopup(KeyPopupView p) { popup = p; }

    int backgroundColor() { return theme.bg; }
    // emoji paneli shu ranglarni ishlatadi
    int keyColor() { return theme.key; }
    int specialKeyColor() { return theme.keySpecial; }
    int pressedKeyColor() { return theme.keyPressed; }
    int accentColor() { return theme.accent; }
    int textColor() { return theme.text; }
    int hintColor() { return theme.hint; }

    void setLayout(Layouts.Layout l) {
        layout = l;
        if (tapFilter != null) tapFilter.setLang(l == null ? null : Lang.byId(l.id));
        hoverKey = -1;
        cancelPress();
        sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);   // TalkBack tugmalar ro'yxatini yangilasin
        if (getWidth() > 0) positionKeys();
        requestLayout();
        invalidate();
    }
    Layouts.Layout getKeyboardLayout() { return layout; }
    void setShift(int s) { shift = s; invalidate(); }
    int getShift() { return shift; }
    void setSpaceLabel(String s) { spaceLabel = s; invalidate(); }
    /** Bo'sh joy burchagida 🌐 — bir nechta til yoqilgan bo'lsa (bosib turilsa — til almashadi, D-042). */
    void setSpaceGlobe(boolean on) { spaceGlobe = on; invalidate(); }
    void setEnterIcon(int icon) { enterIcon = icon; invalidate(); }
    void setHaptics(boolean h) { haptics = h; }
    void setPreview(boolean on) { preview = on; }
    void setSelectMode(boolean on) { selectMode = on; invalidate(); }
    void setSpaceCursor(boolean on) { spaceCursor = on; }
    void setPassword(boolean on) {
        if (on) tapFilter = null;             // parol harflari tasodifiy — filtr va oxirgi harf yo'q
        if (on == password) return;
        password = on;
        hoverKey = -1;
        sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);   // nomlar ("Belgi") va holat o'zgardi
        invalidate();
    }

    /** Sakrovchi tegish filtri (yangi maydon — oldingi harf unutiladi). Parol maydonida AlifboIME false beradi; setPassword(true) ham o'chiradi. */
    void setTapFilter(boolean on) {
        if (!on) { tapFilter = null; return; }
        if (tapFilter == null) tapFilter = new TapFilter();
        tapFilter.reset();
        tapFilter.setLang(layout == null ? null : Lang.byId(layout.id));
    }

    /** Surib yoziş (beta): AlifboIME sozlama va maydon bo'yicha beradi. Lug'at tayyor bo'lmasa (readyFor) — baribir oddiy bosish. */
    void setGesture(boolean on) {
        if (!on) dropGesture();
        gestureOn = on;
    }

    /** Dekoder: AlifboIME fonda lug'atni beradi (setLexicon) va iz tugaganda decode qiladi; geometriya — shu View'dan. */
    GestureDecoder gestureDecoder() { return gesture; }

    /** Uzoq bosish (ms, TapFilter.longPressMs bilan hisoblangan) — ⌫ takrori shunga moslashadi. */
    void setLongPress(int ms) {
        longPressMs = ms;
        repeatStartMs = TapFilter.repeatStartMs(ms);
        repeatMs = TapFilter.repeatMs(ms);
    }

    /** Joriy uzoq bosish (ms) — emoji paneli va takliflar qatori ham shunga bo'ysunadi. */
    int longPressMs() { return longPressMs; }

    /** Tugma ovozi: AudioManager.playSoundEffect — ruxsat talab qilmaydi; ovozsiz/tebranish rejimida jim. */
    void setSound(boolean on) {
        sound = on;
        if (on && audio == null) audio = (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
    }

    private void click(int code) {
        if (audio == null || audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
        // Parol maydonida hamma tugma bir xil ovozda — yondagi odam/mikrofon ⌫ va böşliqni ajrata olmasin (privacy-guard)
        int fx = password ? AudioManager.FX_KEYPRESS_STANDARD
               : code == Layouts.DEL ? AudioManager.FX_KEYPRESS_DELETE
               : code == Layouts.ENTER ? AudioManager.FX_KEYPRESS_RETURN
               : code == Layouts.SPACE ? AudioManager.FX_KEYPRESS_SPACEBAR : AudioManager.FX_KEYPRESS_STANDARD;
        audio.playSoundEffect(fx, -1);
    }

    /** Klaviatura o'lchami (KeySize.effectiveScale va boshqalar); o'zgarmagan bo'lsa — hech narsa qilinmaydi. */
    void setKeySize(float scale, float labelScale, boolean bold, boolean hints) {
        float r = KeySize.rowDp(scale), nr = KeySize.numberRowDp(scale);
        if (r == rowDp && nr == numberRowDp && labelScale == this.labelScale && bold == this.bold && hints == cornerHints) return;
        rowDp = r;
        numberRowDp = nr;
        this.labelScale = labelScale;
        this.bold = bold;
        cornerHints = hints;
        cancelPress();
        if (popup != null) popup.setLabelScale(labelScale);
        hoverKey = -1;
        sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);   // tugmalar chegaralari o'zgardi
        requestLayout();       // onLayout → positionKeys: tugma joylari (va TalkBack chegaralari) yangi balandlikda
        invalidate();
    }

    void setNumberRow(boolean on) {
        if (on != numberRow) { numberRow = on; requestLayout(); }
    }

    void setOneHand(int mode) {
        if (mode == oneHand) return;
        oneHand = mode;
        cancelPress();
        if (getWidth() > 0) positionKeys();
        hoverKey = -1;
        sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);   // tugmalar joyi va soni (⇄ ⤢) o'zgardi
        invalidate();
    }
    int getOneHand() { return oneHand; }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = (int) ((4 * rowDp + (numberRow ? numberRowDp : 0) + 8) * dp);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        positionKeys();
    }

    /** Qatorlar balandligi umumiy balandlikka cho'ziladi: belgilar sahifasi (4 qator) ham harflar bilan bir xil balandlikda. */
    private void positionKeys() {
        if (layout == null) return;
        float w = getWidth(), top = 4 * dp, avail = getHeight() - 8 * dp;
        float areaW = oneHand == HAND_OFF ? w : w * ONE_HAND_WIDTH;
        float areaL = oneHand == HAND_RIGHT ? w - areaW : 0;
        int n = layout.rows.size();
        float sum = 0;
        for (int ri = 0; ri < n; ri++) sum += rowWeight(ri);
        float unitH = avail / sum, y = top;
        for (int ri = 0; ri < n; ri++) {
            List<Layouts.Key> row = layout.rows.get(ri);
            float rh = rowWeight(ri) * unitH;
            float total = 0;
            for (Layouts.Key k : row) total += k.width;
            float unit = (areaW - 2 * dp) / total, x = areaL + dp;
            for (Layouts.Key k : row) {
                k.x = x; k.y = y; k.w = unit * k.width; k.h = rh;
                x += k.w;
            }
            y += rh;
        }
        // Bir qo'l rejimi: bo'sh chetda ikki tugma — boshqa tomonga o'tkazish va to'liq klaviatura
        if (oneHand != HAND_OFF) {
            float sx = oneHand == HAND_LEFT ? areaW : 0, sw = w - areaW, kh = Math.min(56 * dp, avail / 3);
            float mid = top + avail / 2;
            Layouts.Key swap = handKeys.get(0), full = handKeys.get(1);
            swap.x = sx; swap.w = sw; swap.y = mid - kh - 2 * dp; swap.h = kh;
            full.x = sx; full.w = sw; full.y = mid + 2 * dp; full.h = kh;
        }
        updateDecoderKeys();
    }

    /** Harf tugmalari geometriyasi → TouchDecoder (bir qo'l rejimi va KeySize bilan ham — joylar shu yerda hisoblangan). */
    private void updateDecoderKeys() {
        updateGestureKeys();
        if (!layout.letters()) {
            decLayout = layout;
            decKeys = new Layouts.Key[0];
            decoder.setKeys(new float[0], new float[0], new float[0], new float[0], new char[0], new int[0]);
            return;
        }
        List<Layouts.Key> keys = new ArrayList<>();
        List<Integer> rows = new ArrayList<>();
        int letterRow = 0;
        for (List<Layouts.Key> row : layout.rows) {
            boolean any = false;
            for (Layouts.Key k : row) if (k.isLetter()) { keys.add(k); rows.add(letterRow); any = true; }
            if (any) letterRow++;
        }
        int n = keys.size();
        float[] cx = new float[n], cy = new float[n], w = new float[n], h = new float[n];
        char[] ch = new char[n];
        int[] row = new int[n];
        StringBuilder geom = new StringBuilder(layout.id).append(oneHand);
        for (int i = 0; i < n; i++) {
            Layouts.Key k = keys.get(i);
            cx[i] = k.x + k.w / 2; cy[i] = k.y + k.h / 2; w[i] = k.w; h[i] = k.h;
            ch[i] = Character.toLowerCase(k.text.charAt(0));
            row[i] = rows.get(i);
            geom.append(',').append(Math.round(k.x)).append(':').append(Math.round(k.y)).append(':').append(Math.round(k.w));
        }
        String g = geom.toString();
        if (layout == decLayout && g.equals(decGeom)) return;   // oddiy qayta joylash — prior va kutilayotganlar saqlanadi
        decLayout = layout;
        decKeys = keys.toArray(new Layouts.Key[0]);
        decoder.setKeys(cx, cy, w, h, ch, row);
        if (!g.equals(decGeom)) {            // o'lcham/joylashuv/til o'zgardi — eski siljish yaroqsiz
            decoder.resetOffsets();
            decGeom = g;
        }
    }

    /** Surish tugmalari (harflar va tutuq/apostrof) geometriyasi → GestureDecoder; harflar sahifasi emas — bo'sh. */
    private void updateGestureKeys() {
        List<Layouts.Key> keys = new ArrayList<>();
        if (layout.letters())
            for (List<Layouts.Key> row : layout.rows) for (Layouts.Key k : row) if (GestureDecoder.gestureKey(k)) keys.add(k);
        int n = keys.size();
        float[] cx = new float[n], cy = new float[n], w = new float[n], h = new float[n];
        char[] ch = new char[n];
        for (int i = 0; i < n; i++) {
            Layouts.Key k = keys.get(i);
            cx[i] = k.x + k.w / 2; cy[i] = k.y + k.h / 2; w[i] = k.w; h[i] = k.h;
            ch[i] = Suggester.norm(k.text.charAt(0));
        }
        gesture.setKeys(cx, cy, w, h, ch);
    }

    /** Aqlli tegish yoqiqmi (sozlama va maydon) va siljish o'rganiladimi (parol/inkognito/o'rganilmaydigan maydonda — yo'q). */
    void setTouch(boolean on, boolean learn) {
        touchOn = on;
        decoder.setLearn(on && learn);
        if (!on) decoder.setPrior(null);
    }

    /** Keyingi harf ehtimollari (LetterModel.next, `alphabet` tartibida); null — oddiy eng yaqin tugma. */
    void setTouchPrior(float[] p, String alphabet) {
        filterPrior = !password && layout != null && layout.letters() ? p : null;   // sakrash filtri ham shu ehtimollar bilan
        filterAlphabet = alphabet;
        priorSeq++;
        decoder.setPrior(touchOn && !password && layout != null && layout.letters() ? p : null, alphabet);
    }

    /** So'z boshi (AlifboIME: bo'sh prefiks): ⌫ holati va kutilayotgan bosishlar o'rganmasdan tashlanadi. */
    void touchWordStart() { decoder.dropPending(); }

    /** O'rganilgan siljish va kutilayotgan bosishlarni tozalash (yangi maydon, parol maydoni). Diskda hech narsa yo'q. */
    void resetTouch() {
        decoder.resetOffsets();
        decoder.dropPending();
    }

    /** Bosilgan joydagi tugma: harflar sahifasidagi harf bo'lsa — TouchDecoder hal qiladi (langar ichida — o'zi). */
    private Layouts.Key keyAtDown(float x, float y) {
        Layouts.Key k = keyAt(x, y);
        rawDown = k;
        decodedDown = k;
        pressX = x;
        pressY = y;
        if (k == null || !touchOn || password || !k.isLetter() || layout == null || !layout.letters()) return k;
        int ni = -1;
        for (int i = 0; i < decKeys.length; i++) if (decKeys[i] == k) { ni = i; break; }
        int r = decoder.resolve(x, y, ni);
        if (r >= 0 && r < decKeys.length) decodedDown = decKeys[r];
        return decodedDown;
    }

    /** Tugma yozildi: harf — siljish uchun kutadi (so'z ⌫ siz tugasa); bo'sh joy, Enter, tinish belgisi — so'z chegarasi. */
    private void touchTyped(Layouts.Key k, boolean fromDown) {
        if (k.code == Layouts.CHAR) {
            if (k.isLetter()) {
                if (fromDown)
                    for (int i = 0; i < decKeys.length; i++) if (decKeys[i] == k) { decoder.record(i, pressX, pressY); break; }
            } else if (Suggester.norm(k.text.charAt(0)) != '\'') decoder.wordBoundary();
        } else if (k.code == Layouts.SPACE || k.code == Layouts.ENTER) decoder.wordBoundary();
    }

    private float rowWeight(int ri) {
        return ri == 0 && layout.numberRow ? numberRowDp / rowDp : 1f;
    }

    // ---------- chizish ----------
    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(theme.bg);
        if (layout == null) return;
        if (layout.rows.get(0).get(0).w == 0) positionKeys();
        for (List<Layouts.Key> row : layout.rows)
            for (Layouts.Key k : row) drawKey(c, k);
        if (oneHand != HAND_OFF)
            for (Layouts.Key k : handKeys) drawKey(c, k);
        drawTrail(c);
    }

    /** Surish izi: oxirgi 48 nuqta, 3dp, theme.accent; qo'yib yuborilgach 200 ms da so'nadi. */
    private void drawTrail(Canvas c) {
        if (gn < 2 || (!gestureActive && trailUp == 0)) return;
        float alpha = 1f;
        if (!gestureActive) {
            long dt = SystemClock.uptimeMillis() - trailUp;
            if (dt >= TRAIL_FADE_MS) { dropGesture(); return; }
            alpha = 1f - dt / (float) TRAIL_FADE_MS;
            postInvalidateOnAnimation();
        }
        trailPaint.setColor(theme.accent);
        trailPaint.setAlpha((int) (255 * alpha));
        for (int i = Math.max(1, gn - TRAIL_POINTS); i < gn; i++) c.drawLine(gx[i - 1], gy[i - 1], gx[i], gy[i], trailPaint);
    }

    private static boolean plainKey(int code) {
        return code == Layouts.CHAR || code == Layouts.SPACE || (code <= Layouts.LEFT && code >= Layouts.PASTE);
    }

    private void drawKey(Canvas c, Layouts.Key k) {
        if (k.code == Layouts.GAP) return;
        boolean hand = k.code == Layouts.HAND_SWAP || k.code == Layouts.HAND_FULL;
        rect.set(k.x + padX, k.y + padY, k.x + k.w - padX, k.y + k.h - padY);
        if (hand) {
            float s = Math.min(rect.width(), rect.height());
            rect.set(rect.centerX() - s / 2, rect.centerY() - s / 2, rect.centerX() + s / 2, rect.centerY() + s / 2);
        }
        int fill;
        if (k == pressed && moreKey == null && !gestureActive) fill = theme.keyPressed;
        else if (k.code == Layouts.ENTER || (k.code == Layouts.SHIFT && shift == SHIFT_LOCK)
                || (k.code == Layouts.SELECT && selectMode)) fill = theme.accent;
        else if (plainKey(k.code)) fill = theme.key;
        else fill = theme.keySpecial;
        float rad = hand ? rect.width() / 2 : radius;
        if (theme.shadow != theme.bg) {
            rect.offset(0, 1.2f * dp);
            keyPaint.setColor(theme.shadow);
            c.drawRoundRect(rect, rad, rad, keyPaint);
            rect.offset(0, -1.2f * dp);
        }
        keyPaint.setColor(fill);
        c.drawRoundRect(rect, rad, rad, keyPaint);
        if (theme.outline) {                 // yuqori kontrast: tugma chegarasi fondan ≥ 3:1 (WCAG 1.4.11)
            outlinePaint.setColor(theme.divider);
            c.drawRoundRect(rect, rad, rad, outlinePaint);
        }
        drawLabel(c, k, fill == theme.accent);
    }

    private int iconFor(Layouts.Key k) {
        switch (k.code) {
            case Layouts.SHIFT: return shift == SHIFT_OFF ? Icons.SHIFT : shift == SHIFT_ONCE ? Icons.SHIFT_ON : Icons.SHIFT_LOCK;
            case Layouts.DEL: return Icons.BACKSPACE;
            case Layouts.GLOBE: return Icons.GLOBE;
            case Layouts.EMOJI: return Icons.EMOJI;
            case Layouts.ENTER: return enterIcon;
            case Layouts.LEFT: return Icons.LEFT;
            case Layouts.RIGHT: return Icons.RIGHT;
            case Layouts.UP: return Icons.UP;
            case Layouts.DOWN: return Icons.DOWN;
            case Layouts.HOME: return Icons.HOME;
            case Layouts.END: return Icons.END;
            case Layouts.HAND_SWAP: return Icons.SWAP;
            case Layouts.HAND_FULL: return Icons.EXPAND;
        }
        return 0;
    }

    private static String textFor(int code) {
        switch (code) {
            case Layouts.TO_SYM: return "?123";
            case Layouts.TO_SYM2: return "=\\<";
            case Layouts.TO_ABC: return "ABC";
            case Layouts.SELECT: return "Belgilaş";
            case Layouts.SELECT_ALL: return "Hammasi";
            case Layouts.COPY: return "Nusxa";
            case Layouts.CUT: return "Kesiş";
            case Layouts.PASTE: return "Qöyiş";
        }
        return null;
    }

    private String shown(String t) {
        if (layout != null && layout.letters() && shift != SHIFT_OFF && t.length() == 1 && Character.isLetter(t.charAt(0)))
            return t.toUpperCase(Locale.ROOT);
        return t;
    }

    private void drawLabel(Canvas c, Layouts.Key k, boolean onAccent) {
        int color = onAccent ? theme.onAccent : theme.text;
        if (Layouts.disabled(k.code, password)) color = (theme.hint & 0x00FFFFFF) | 0x66000000;   // o'chiq tugma — xira
        float cx = rect.centerX(), cy = rect.centerY();
        int icon = iconFor(k);
        if (icon != 0) {
            iconPaint.setColor(color);
            Icons.draw(c, icon, cx, cy, Math.min(rect.height(), rect.width()) * 0.46f, iconPaint);
            return;
        }
        String label = textFor(k.code);
        float size;
        Typeface tf = medium;
        if (label != null) size = 14.5f * dp * labelScale;
        else if (k.code == Layouts.SPACE && "pad".equals(layout.id)) { label = "␣"; size = 20 * dp * labelScale; tf = regular; }   // raqamlar paneli: tor tugma
        else if (k.code == Layouts.SPACE) {
            label = k == pressed && drag.active() ? "◀   ▶" : spaceLabel;   // surish paytida — kursor rejimi ko'rinadi
            size = 13 * dp * labelScale; color = theme.hint; tf = regular;
            if (spaceGlobe && layout.letters()) {
                // Til almashtirish belgisi o'ng yuqori burchakda (🌐 tugmasi o'rniga — bo'sh joyni bosib turish)
                iconPaint.setColor(theme.hint);
                float gs = Math.min(rect.height() * 0.30f, 13 * dp * labelScale);
                Icons.draw(c, Icons.GLOBE, rect.right - gs * 0.5f - 6 * dp, rect.top + gs * 0.5f + 5 * dp, gs, iconPaint);
            }
        }
        else {
            label = shown(k.text);
            boolean number = layout.numberRow && layout.rows.get(0).contains(k);
            size = Math.min((number ? 19 * dp : 23 * dp) * labelScale, rect.height() * 0.55f);
            tf = regular;
        }
        if (bold) tf = Typeface.DEFAULT_BOLD;       // Katta / Juda katta: qalin harflar (o'qish oson)
        textPaint.setTypeface(tf);
        textPaint.setTextSize(size);
        while (textPaint.measureText(label) > rect.width() - 6 * dp && size > 9 * dp) { size -= dp; textPaint.setTextSize(size); }
        textPaint.setColor(color);
        boolean hint = k.alt != null && k.code == Layouts.CHAR && cornerHints;
        float ty = cy - (textPaint.descent() + textPaint.ascent()) / 2 + (hint ? 1.5f * dp : 0);
        c.drawText(label, cx, ty, textPaint);

        if (hint) {
            hintPaint.setTextSize(10.5f * dp);
            hintPaint.setColor(onAccent ? theme.onAccent : theme.hint);
            c.drawText(k.alt, rect.right - 4 * dp, rect.top + 12 * dp, hintPaint);
        }
    }

    // ---------- bosishlar ----------
    private Layouts.Key keyAt(float x, float y) {
        if (layout == null) return null;
        if (oneHand != HAND_OFF)
            for (Layouts.Key k : handKeys)
                if (y >= k.y && y < k.y + k.h && x >= k.x && x < k.x + k.w) return k;
        Layouts.Key best = null;
        for (List<Layouts.Key> row : layout.rows) {
            for (Layouts.Key k : row) {
                if (k.code == Layouts.GAP) continue;
                if (y >= k.y && y < k.y + k.h && x >= k.x && x < k.x + k.w) return k;
            }
        }
        // Chekkalardagi bo'shliqlar: eng yaqin tugma (bir qo'l rejimining bo'sh cheti bundan mustasno)
        if (oneHand == HAND_LEFT && x > getWidth() * ONE_HAND_WIDTH) return null;
        if (oneHand == HAND_RIGHT && x < getWidth() * (1 - ONE_HAND_WIDTH)) return null;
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

    private boolean hasLongPress(Layouts.Key k) {
        if (k.code == Layouts.CHAR) return k.more != null;
        return Layouts.repeats(k.code) || k.code == Layouts.SPACE || k.code == Layouts.GLOBE;
    }

    private final Runnable longPressTask = new Runnable() {
        @Override public void run() {
            if (pressed == null) return;
            if (Layouts.repeats(pressed.code)) {
                longFired = true;
                if (pressed.code == Layouts.DEL) listener.onDeleteRepeat(); else listener.onKey(pressed);
                handler.postDelayed(this, repeatMs);
                return;
            }
            longFired = true;
            if (haptics) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (pressed.code == Layouts.CHAR && pressed.more != null && !Layouts.EMOJI_HINT.equals(pressed.alt) && popup != null) {
                openMore(pressed);
                return;
            }
            listener.onLongKey(pressed);
            pressed = null;
            if (popup != null) popup.hidePreview();
            invalidate();
        }
    };

    /**
     * Popup qatlami koordinatalari: KeyboardView uning ichida (takliflar qatori ostida) turadi. Qatlamning o'z joyi
     * ayiriladi — navigatsiya paneli uchun chetdan joy qoldirilganda (yon panel) ikkalasi ham bir xil suriladi.
     */
    private float offX() {
        View p = (View) getParent();
        return getLeft() + (p == null ? 0 : p.getLeft()) - (popup == null ? 0 : popup.getLeft());
    }
    private float offY() {
        View p = (View) getParent();
        return getTop() + (p == null ? 0 : p.getTop()) - (popup == null ? 0 : popup.getTop());
    }

    private void openMore(Layouts.Key k) {
        moreKey = k;
        String[] items = new String[k.more.length];
        for (int i = 0; i < items.length; i++) items[i] = shown(k.more[i]);
        float cell = Math.max(Math.min(k.w - 2 * padX + 4 * dp, 48 * dp), 36 * dp);
        float h = k.h - 2 * padY + 4 * dp;
        float keyTop = offY() + k.y + padY;
        popup.showMore(items, offX() + k.x + k.w / 2 - cell / 2, keyTop - h - 2 * dp, cell, h, 0);
        popup.selectAt(offX() + k.x + k.w / 2);    // oyna ekran chetida surilsa ham — barmoq ostidagi variant
        invalidate();
    }

    private void showPreview(Layouts.Key k) {
        if (popup == null) return;
        if (k == null || k.code != Layouts.CHAR || !preview) { popup.hidePreview(); return; }
        float w = Math.max(k.w - 2 * padX + 10 * dp, 42 * dp), h = (k.h - 2 * padY) * 1.15f;
        float cx = offX() + k.x + k.w / 2, keyTop = offY() + k.y + padY;
        popup.showPreview(shown(k.text), cx - w / 2, keyTop - h - 2 * dp, cx + w / 2, keyTop - 2 * dp);
    }

    private void startPress(Layouts.Key k, int pointerId, float x) {
        if (k != null && k.code == Layouts.DEL) decoder.undoInWord();   // ⌫ — shu so'z oxirigacha oddiy eng yaqin tugma
        pressed = k;
        pressedPointer = pointerId;
        longFired = false;
        endCursorDrag();
        drag.down(x);
        delSwipe = false;
        delWords = 0;
        downX = x;
        // Sakrovchi tegish: o'sha joy (xom geometrik tugma/nuqta — dekoder natijasi emas, u sakrashni qo'shni harfga burishi
        // mumkin) hozirgina qo'yib yuborilgan va oldingi harf takrori kam ehtimolli — tebranish, ovoz, harf yo'q.
        // Prior oxirgi yozilgan harfdan keyin yangilanmagan bo'lsa (ilova kursorni hali xabar qilmagan) — DOUBLE_OK ro'yxati.
        bounce = k != null && tapFilter != null && rawDown != null && rawDown.code == Layouts.CHAR && rawDown.isLetter()
                && tapFilter.drop(rawDown.text.charAt(0), pressX, pressY, rawDown.w, SystemClock.uptimeMillis(),
                        priorSeq != typedSeq ? filterPrior : null, filterAlphabet);
        if (haptics && !bounce) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        if (sound && !bounce && k != null) click(k.code);
        handler.removeCallbacks(longPressTask);
        if (k != null && hasLongPress(k))
            handler.postDelayed(longPressTask, Layouts.repeats(k.code) ? repeatStartMs : longPressMs);
        showPreview(bounce ? null : k);
        invalidate();
    }

    /** Bosilgan tugmani "qo'yib yuborish": variant tanlangan bo'lsa — u, uzoq bosish ishlamagan bo'lsa — oddiy bosish. */
    private void releasePress() {
        handler.removeCallbacks(longPressTask);
        Layouts.Key k = pressed;
        boolean wasBounce = bounce;
        bounce = false;
        pressed = null;
        pressedPointer = -1;
        // Filtr uchun oxirgi qo'yib yuborilgan tugma: oddiy bosilgan harf, uning geometrik tugmasi va nuqtasi (sirpangan bo'lsa —
        // sirpangan tugma, nuqta noma'lum); tashlangani — faqat vaqt (ketma-ket sakrashlar); boshqasi — 0
        if (tapFilter != null) {
            char w = k != null && k.code == Layouts.CHAR && k.isLetter() && !longFired && moreKey == null && !delSwipe ? k.text.charAt(0) : 0;
            boolean at = w != 0 && rawDown != null;
            tapFilter.up(w, at ? rawDown.text.charAt(0) : w, at ? pressX : Float.NaN, at ? pressY : Float.NaN, wasBounce, SystemClock.uptimeMillis());
        }
        endCursorDrag();
        if (popup != null) popup.hidePreview();
        if (delSwipe) {
            int w = delWords;
            delSwipe = false;
            delWords = 0;
            listener.onDeleteSwipe(w, true);
            invalidate();
            return;
        }
        if (moreKey != null) {
            Layouts.Key mk = moreKey;
            String t = popup.selectedText();
            moreKey = null;
            popup.hideMore();
            if (t != null) {
                String v = mk.more[indexOf(mk.more, t)];
                // variant (ş, é …) — so'z davom etadi, bosish nuqtasi o'rganilmaydi; tinish belgisi — so'z chegarasi
                if (!Character.isLetter(v.charAt(0)) && Suggester.norm(v.charAt(0)) != '\'') decoder.wordBoundary();
                listener.onMoreKey(mk, v);
            }
        } else if (k != null && !longFired && !Layouts.disabled(k.code, password)) {
            if (wasBounce && k.code == Layouts.CHAR) { invalidate(); return; }   // sakrash: yozilmaydi va o'rganilmaydi (touchTyped yo'q)
            touchTyped(k, k == decodedDown && rawDown != null);
            if (k.code == Layouts.CHAR) typedSeq = priorSeq;    // shundan keyingi setTouchPrior — shu harfdan keyingi ehtimollar
            listener.onKey(k);
        }
        invalidate();
    }

    /** Ko'rsatilgan (katta harfga o'tgan bo'lishi mumkin) variantdan asl variantni topish. */
    private static int indexOf(String[] items, String shownText) {
        for (int i = 0; i < items.length; i++) if (items[i].equalsIgnoreCase(shownText)) return i;
        return 0;
    }

    void cancelPress() {
        handler.removeCallbacks(longPressTask);
        dropGesture();
        bounce = false;
        pressed = null;
        pressedPointer = -1;
        moreKey = null;
        endCursorDrag();
        if (delSwipe) {                     // surish to'xtatildi — belgilangan matn o'chmaydi
            delSwipe = false;
            delWords = 0;
            listener.onDeleteSwipe(0, true);
        }
        if (popup != null) { popup.hidePreview(); popup.hideMore(); }
        endShiftChord();
        invalidate();
    }

    /** Surish rejimi tugadi — "◀ ▶" yo'qoladi. */
    private void endCursorDrag() {
        if (!drag.active()) return;
        drag.reset();
        listener.onCursorDrag(false);
    }

    private void endShiftChord() {
        if (shiftPointer >= 0) {
            shiftPointer = -1;
            listener.onShiftChord(false);
        }
    }

    // ---------- surib yoziş (2.0 F2) ----------
    /** Iz va holat tozalanadi (nuqtalar nolga — xotirada ham qolmasin). */
    private void dropGesture() {
        handler.removeCallbacks(clearTrail);
        if (gn > 0) { java.util.Arrays.fill(gx, 0, gn, 0f); java.util.Arrays.fill(gy, 0, gn, 0f); }
        gn = 0;
        gestureArmed = false;
        gestureActive = false;
        trailUp = 0;
    }

    /** Bosish harf tugmasidan boshlandimi: sozlama, harflar sahifasi, parol emas, TalkBack o'chiq, shu til lug'ati tayyor. */
    private void armGesture(Layouts.Key k, float x, float y) {
        dropGesture();
        if (!gestureOn || k == null || !k.isLetter() || password || layout == null || !layout.letters()
                || !gesture.readyFor(layout.id) || touchExploration()) return;
        gestureArmed = true;
        gx[0] = x; gy[0] = y; gn = 1;
    }

    private boolean touchExploration() {
        AccessibilityManager am = (AccessibilityManager) getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
        return am != null && am.isTouchExplorationEnabled();
    }

    private void addGesturePoint(float x, float y) {
        if (gn == gx.length) {                // juda uzun iz — har ikkinchi nuqta qoladi (shakl saqlanadi)
            int h = 0;
            for (int i = 0; i < gn; i += 2) { gx[h] = gx[i]; gy[h] = gy[i]; h++; }
            java.util.Arrays.fill(gx, h, gn, 0f);
            java.util.Arrays.fill(gy, h, gn, 0f);
            gn = h;
        }
        gx[gn] = x; gy[gn] = y; gn++;
    }

    /**
     * ACTION_MOVE (harf tugmasi bosilgan): nuqtalar yig'iladi; barmoq ≥ 0.8 tugma eni uzoqlashgach — isGesture. Surish rejimi
     * yoqilgach true (⌫, böşliq va sirpanish tarmoqlari ishlamaydi); variantlar oynasi ochilgan yoki uzoq bosish ishlagan — iz tashlanadi.
     */
    private boolean moveGesture(MotionEvent e, int pi) {
        if (!gestureArmed) return false;
        if (longFired || moreKey != null) { dropGesture(); return false; }
        for (int h = 0; h < e.getHistorySize(); h++) addGesturePoint(e.getHistoricalX(pi, h), e.getHistoricalY(pi, h));
        addGesturePoint(e.getX(pi), e.getY(pi));
        if (!gestureActive) {
            float unit = pressed != null && pressed.w > 0 ? pressed.w : 1;
            if (Math.hypot(gx[gn - 1] - gx[0], gy[gn - 1] - gy[0]) < GestureDecoder.MIN_SPAN * unit
                    || !gesture.isGesture(gx, gy, gn)) return false;
            gestureActive = true;
            handler.removeCallbacks(longPressTask);
            bounce = false;
            if (popup != null) popup.hidePreview();
        }
        invalidate();
        return true;
    }

    /** Surish tugadi: nusxa dekoderga (AlifboIME), iz 200 ms da so'nadi, so'ng nuqtalar tozalanadi. TouchDecoder/TapFilter chetda. */
    private void finishGesture() {
        handler.removeCallbacks(longPressTask);
        int n = gn;
        float[] xs = java.util.Arrays.copyOf(gx, n), ys = java.util.Arrays.copyOf(gy, n);
        gestureActive = false;
        gestureArmed = false;
        pressed = null;
        pressedPointer = -1;
        bounce = false;
        rawDown = null;
        if (tapFilter != null) tapFilter.up((char) 0, SystemClock.uptimeMillis());   // keyingi tegish sakrash emas
        decoder.dropPending();                // so'z chegarasi: surilgan so'z siljish o'rganishiga kirmaydi
        endCursorDrag();
        if (popup != null) popup.hidePreview();
        trailUp = SystemClock.uptimeMillis();
        handler.postDelayed(clearTrail, TRAIL_CLEAR_MS);
        invalidate();
        listener.onGesture(xs, ys, n);
        java.util.Arrays.fill(xs, 0f);
        java.util.Arrays.fill(ys, 0f);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        int id = e.getPointerId(idx);
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                endShiftChord();
                startPress(keyAtDown(e.getX(idx), e.getY(idx)), id, e.getX(idx));
                armGesture(pressed, e.getX(idx), e.getY(idx));
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (gestureActive) {
                    // Surish paytida ikkinchi barmoq — surish bekor, hech narsa yozilmaydi
                    handler.removeCallbacks(longPressTask);
                    dropGesture();
                    pressed = null;
                    pressedPointer = -1;
                    invalidate();
                    return true;
                }
                dropGesture();
                if (pressed != null && pressed.code == Layouts.SHIFT && !longFired && shiftPointer < 0) {
                    // Shift ushlab turilibdi, boshqa barmoq harf bosdi — shift modifikator sifatida ishlaydi
                    handler.removeCallbacks(longPressTask);
                    if (tapFilter != null) tapFilter.up((char) 0, SystemClock.uptimeMillis());   // Shift — boshqa tugma: keyingi harf sakrash emas
                    shiftPointer = pressedPointer;
                    pressed = null;
                    pressedPointer = -1;
                    listener.onShiftChord(true);
                } else if (pressed != null) {
                    // Ikki barmoq bilan tez yozish: oldingi tugmani darhol yozamiz (variant oynasi ochiq bo'lsa — tanlangani)
                    releasePress();
                }
                startPress(keyAtDown(e.getX(idx), e.getY(idx)), id, e.getX(idx));
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (pressed == null || pressedPointer < 0) return true;
                int pi = e.findPointerIndex(pressedPointer);
                if (pi < 0) return true;
                float x = e.getX(pi);
                if (moreKey != null) { popup.selectAt(x + offX()); return true; }
                // Surib yoziş: faqat harf tugmasidan boshlangan va surish deb tanilgan iz (sozlama o'chiq — hech qachon); tanilmaguncha
                // pastdagi tarmoqlar (⌫ dan surish, böşliqda kursor, sirpanish) avvalgidek — ular longFired qo'ysa iz tashlanadi
                if (moveGesture(e, pi)) return true;
                if (pressed.code == Layouts.DEL && (delSwipe || !longFired)) {
                    // ⌫ dan chapga surish — so'zma-so'z belgilanadi, qo'yib yuborilganda o'chadi; o'ngga qaytsa — bekor
                    float dx = downX - x;
                    if (!delSwipe && dx > DEL_STEP_DP * dp) {
                        delSwipe = true;
                        longFired = true;
                        handler.removeCallbacks(longPressTask);
                    }
                    if (delSwipe) {
                        int words = Math.max(0, (int) (dx / (DEL_STEP_DP * dp)));
                        if (words != delWords) {
                            delWords = words;
                            if (haptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                            listener.onDeleteSwipe(words, false);
                        }
                    }
                    return true;
                }
                if (pressed.code == Layouts.SPACE && spaceCursor && (drag.active() || !longFired)) {
                    // Bo'sh joyda surish — kursor siljiydi, bo'sh joy yozilmaydi (mantiq — CursorDrag)
                    boolean was = drag.active();
                    int steps = drag.move(x);
                    if (drag.active() && !was) {
                        longFired = true;            // qo'yib yuborilganda bo'sh joy yozilmasin
                        handler.removeCallbacks(longPressTask);
                        listener.onCursorDrag(true);
                        decoder.dropPending();       // kursor ko'chdi — joriy so'z endi boshqa
                        invalidate();
                    }
                    if (steps != 0) {
                        if (haptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        listener.onCursor(steps);
                    }
                    return true;
                }
                Layouts.Key k = keyAt(x, e.getY(pi));
                if (k == rawDown && rawDown != null) k = decodedDown;   // dekoder tanlagan tugma: o'sha joyda qimirlash — sirpanish emas
                if (k != pressed && !longFired && !Layouts.repeats(pressed.code)) {
                    // barmoq boshqa tugmaga sirpandi (foydalanuvchi o'zi to'g'rilaydi — oddiy eng yaqin tugma, o'rganilmaydi)
                    rawDown = null;
                    bounce = false;          // boshqa tugmaga sirpandi — endi sakrash emas
                    handler.removeCallbacks(longPressTask);
                    pressed = k;
                    downX = x;               // aks holda , dan bo'sh joyga sirpanish darhol kursor surish bo'lib qoladi
                    drag.down(x);
                    if (k != null && hasLongPress(k) && !Layouts.repeats(k.code)) handler.postDelayed(longPressTask, longPressMs);
                    showPreview(k);
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP:
                if (id == shiftPointer) {
                    // Tez yozishda Shift ko'pincha harfdan oldin qo'yib yuboriladi — harf bosh harf bo'lib yozilsin
                    if (pressed != null) releasePress();
                    endShiftChord();
                } else if (id == pressedPointer) {
                    if (gestureActive) finishGesture(); else releasePress();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (id == shiftPointer) {
                    if (pressed != null) releasePress();
                    endShiftChord();
                } else if (gestureActive && id == pressedPointer) {
                    finishGesture();
                    endShiftChord();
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

    // ---------- kirish imkoniyatlari (TalkBack): har tugma — virtual tugun, nomi Layouts.describe ----------
    /** Ko'rinadigan tugmalar (GAP siz) — virtual tugun raqami shu ro'yxatdagi indeks. */
    private List<Layouts.Key> a11yKeys() {
        List<Layouts.Key> out = new ArrayList<>();
        if (layout == null) return out;
        for (List<Layouts.Key> row : layout.rows) for (Layouts.Key k : row) if (k.code != Layouts.GAP) out.add(k);
        if (oneHand != HAND_OFF) out.addAll(handKeys);
        return out;
    }

    /** TalkBack nomi: harf — ekrandagidek (Shift bo'lsa katta), parolda "Belgi"; boshqalari — Layouts.describe. */
    private String a11yName(Layouts.Key k) {
        // Bo'sh joy: "bosib turilsa — til" faqat haqiqatan til almashadigan holatda (bir nechta til, harflar sahifasi)
        if (k.code == Layouts.SPACE && !(spaceGlobe && layout != null && layout.letters())) return "Böşliq";
        return k.code == Layouts.CHAR && !password ? shown(k.text) : Layouts.describe(k, password);
    }

    private Rect keyRect(Layouts.Key k) {
        return new Rect((int) k.x, (int) k.y, (int) (k.x + k.w), (int) (k.y + k.h));
    }

    private final AccessibilityNodeProvider a11y = new AccessibilityNodeProvider() {
        @Override public AccessibilityNodeInfo createAccessibilityNodeInfo(int id) {
            List<Layouts.Key> keys = a11yKeys();
            if (id == View.NO_ID) {
                AccessibilityNodeInfo host = AccessibilityNodeInfo.obtain(KeyboardView.this);
                onInitializeAccessibilityNodeInfo(host);
                for (int i = 0; i < keys.size(); i++) host.addChild(KeyboardView.this, i);
                return host;
            }
            if (id < 0 || id >= keys.size()) return null;
            Layouts.Key k = keys.get(id);
            AccessibilityNodeInfo n = AccessibilityNodeInfo.obtain(KeyboardView.this, id);
            n.setPackageName(getContext().getPackageName());
            n.setClassName("android.widget.Button");
            n.setParent(KeyboardView.this);
            n.setContentDescription(a11yName(k));
            Rect r = keyRect(k);
            n.setBoundsInParent(r);
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            r.offset(loc[0], loc[1]);
            n.setBoundsInScreen(r);
            n.setVisibleToUser(true);
            n.setEnabled(!Layouts.disabled(k.code, password));
            n.setClickable(true);
            n.addAction(AccessibilityNodeInfo.ACTION_CLICK);
            // Bo'sh joy: TalkBack'da "ikki marta bosib ushlab turish" — til almashtirish (🌐 tugmasi yo'q, D-042)
            if (k.code == Layouts.SPACE) { n.setLongClickable(true); n.addAction(AccessibilityNodeInfo.ACTION_LONG_CLICK); }
            return n;
        }

        @Override public boolean performAction(int id, int action, Bundle args) {
            if (id == View.NO_ID) return performAccessibilityAction(action, args);
            List<Layouts.Key> keys = a11yKeys();
            if (id < 0 || id >= keys.size()) return false;
            Layouts.Key k = keys.get(id);
            if (action == AccessibilityNodeInfo.ACTION_LONG_CLICK && k.code == Layouts.SPACE) {
                listener.onLongKey(k);
                return true;
            }
            if (action != AccessibilityNodeInfo.ACTION_CLICK) return false;
            if (Layouts.disabled(k.code, password)) return false;
            listener.onKey(k);
            sendA11y(id, AccessibilityEvent.TYPE_VIEW_CLICKED);
            return true;
        }
    };

    @Override
    public AccessibilityNodeProvider getAccessibilityNodeProvider() { return a11y; }

    /** TalkBack "teginib o'rganish" rejimida barmoq ostidagi tugma nomi aytiladi. */
    @Override
    public boolean dispatchHoverEvent(MotionEvent e) {
        AccessibilityManager am = (AccessibilityManager) getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am == null || !am.isTouchExplorationEnabled()) return super.dispatchHoverEvent(e);
        Layouts.Key k = keyAt(e.getX(), e.getY());
        int id = k == null ? -1 : a11yKeys().indexOf(k);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_HOVER_ENTER:
            case MotionEvent.ACTION_HOVER_MOVE:
                if (id != hoverKey) {
                    sendA11y(hoverKey, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT);
                    hoverKey = id;
                    sendA11y(id, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER);
                }
                return true;
            case MotionEvent.ACTION_HOVER_EXIT:
                sendA11y(hoverKey, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT);
                hoverKey = -1;
                return true;
        }
        return super.dispatchHoverEvent(e);
    }

    private void sendA11y(int id, int type) {
        List<Layouts.Key> keys = a11yKeys();
        ViewParent parent = getParent();
        if (id < 0 || id >= keys.size() || parent == null) return;
        Layouts.Key k = keys.get(id);
        AccessibilityEvent ev = AccessibilityEvent.obtain(type);
        ev.setPackageName(getContext().getPackageName());
        ev.setClassName("android.widget.Button");
        ev.setContentDescription(a11yName(k));
        ev.setEnabled(!Layouts.disabled(k.code, password));
        ev.setSource(this, id);
        parent.requestSendAccessibilityEvent(this, ev);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        handler.removeCallbacksAndMessages(null);
    }
}
