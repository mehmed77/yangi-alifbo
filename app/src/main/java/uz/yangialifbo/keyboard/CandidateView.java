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
 * Kursor raqamdan keyin bo'lsa — ikki qism: [so'z bilan (≈72%)] [(…) söm] (NumberWords).
 * Emoji qidiruvi (1.6.0 F3) — eng ustun holat: [🔍 so'z|] [6 tagacha emoji] [✕]; so'z faqat ko'rsatiladi (AlifboIME xotirasida).
 * Tekşiriş (2.0 F1) — undan keyingi: [‹ 2/5] [tuzatish — qalin, o'zgargan harflar belgili] [›] [✕] (setProof).
 */
final class CandidateView extends View {

    interface Listener {
        void onPick(String word);
        void onHide(String word);   // uzoq bosish — bu so'zni boshqa taklif qilmaslik
        void onTool(int tool);      // asboblar panelidagi tugma
        void onToolLong(int tool);  // asbobni bosib turish ("Aa" — yo'nalish tanlash)
        void onChoice(int index);   // setChoices ro'yxatidan tanlandi
        void onNumber(int action);  // setNumber: 0 — raqam so'z bilan almashadi, 1 — "(…) söm" qo'shiladi
        void onEmojiSearchPick(String emoji);   // qidiruv natijasidagi emoji bosildi
        void onEmojiSearchClose();              // qidiruvdagi ✕ — emoji paneliga qaytish
        void onProof(int action);               // Tekşiriş qatori: PROOF_PREV, PROOF_APPLY, PROOF_NEXT, PROOF_CLOSE, PROOF_ALTS
    }

    static final int PROOF_PREV = 0, PROOF_APPLY = 1, PROOF_NEXT = 2, PROOF_CLOSE = 3, PROOF_ALTS = 4;

    static final int TOOL_EMOJI = 0, TOOL_EDIT = 1, TOOL_CONVERT = 2, TOOL_ONE_HAND = 3, TOOL_SETTINGS = 4, TOOL_HIDE = 5;
    /** 0 — ikonka emas, "Aa" yozuvi (kirill/eski lotin → yangi alifbo) */
    private static final int[] TOOL_ICONS = {Icons.EMOJI, Icons.CURSOR, 0, Icons.ONE_HAND, Icons.SETTINGS, Icons.HIDE};

    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean longFired;
    // Bosib turish (ms): taklifni yashirish va "Aa" yo'nalishlari — uzoq bosish sozlamasidan qisqa emas (Avto — 600 / 450)
    private int holdWordMs = HOLD_WORD_MS, holdToolMs = HOLD_TOOL_MS;
    static final int HOLD_WORD_MS = 600, HOLD_TOOL_MS = 450;
    private final Runnable longPress = new Runnable() {
        @Override public void run() {
            if (pressedSlot < 0) return;
            int slot = pressedSlot;
            boolean tools = toolsShown();
            String w = tools || proofShown() ? null : wordAt(slot);
            longFired = true;
            pressedSlot = -1;
            invalidate();
            if (haptics) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (proofShown()) { if (slot == PROOF_APPLY) listener.onProof(PROOF_ALTS); }
            else if (tools) listener.onToolLong(slot);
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
    private int[][] marks;          // takliflardagi o'zgargan harflar (DiffMarks); null — belgisiz
    private final Paint markPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int pressedSlot = -1;
    private Theme theme;
    private boolean haptics = true;
    private boolean toolbar = true;
    private boolean editOn, oneHandOn, convertOn = true;
    private String hint;            // o'rgatuvchi maslahat — keyingi tugmagacha takliflar o'rnida
    private String[] choices;       // tanlov tugmalari (masalan "Aa" yo'nalishlari)
    private String numWords;        // raqam so'z bilan (chap zona; kasr bo'lsa null — faqat o'ng tugma)
    private String numAction;       // "(…) söm" tugmasi; null — raqam holati yo'q
    private static final float NUM_SPLIT = 0.72f;
    private String numActionName = NumberWords.actionName("uz");   // o'ng tugmaning TalkBack nomi (tilga qarab)
    // Emoji qidiruvi: so'z (null — holat o'chiq) va natijalar. Faqat ko'rsatish uchun — hech qayerga yozilmaydi.
    private String searchQuery;
    private String[] searchEmojis = new String[0];
    private static final int SEARCH_MAX_CELLS = 6;
    static final String MARK_SPOKEN = "özgariş";     // TalkBack: o'zgargan harflar oldidan
    static final String SEARCH_PLACEHOLDER = "Emoji qidiriş", SEARCH_EMPTY = "Topilmadi", SEARCH_CLOSE = "Yopiş";
    // Tekşiriş qatori (2.0 F1): [‹ 2/5 — 20%] [tuzatish — 50%, qalin, DiffMarks] [› — 15%] [✕ — 15%]; counter null — o'chiq.
    // Faqat ko'rsatish uchun (AlifboIME sessiyasidan) — hech qayerga yozilmaydi.
    private String proofCounter, proofFound, proofFix;
    private int[] proofMarks;
    private boolean proofHasPrev, proofHasNext;
    private static final float[] PROOF_EDGES = {0f, 0.20f, 0.70f, 0.85f, 1f};
    static final String PROOF_PREV_NAME = "Oldingi xato", PROOF_NEXT_NAME = "Keyingi xato";

    CandidateView(Context c, Listener l) {
        super(c);
        listener = l;
        dp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, c.getResources().getDisplayMetrics());
        text.setTextAlign(Paint.Align.CENTER);
    }

    void setTheme(Theme t) { theme = t; invalidate(); }
    void setHaptics(boolean h) { haptics = h; }

    /** Uzoq bosish sozlamasi (KeyboardView.longPressMs) — bosib turish undan qisqa bo'lmaydi. */
    void setLongPress(int ms) {
        holdWordMs = TapFilter.holdMs(HOLD_WORD_MS, ms);
        holdToolMs = TapFilter.holdMs(HOLD_TOOL_MS, ms);
    }

    /** Asboblar paneli: sozlamada o'chirilishi mumkin; faol holatlar ajratib ko'rsatiladi. */
    void setToolbar(boolean on, boolean edit, boolean oneHand, boolean convert) {
        toolbar = on; editOn = edit; oneHandOn = oneHand; convertOn = convert;
        a11yChanged();
        invalidate();
    }

    void setSuggestions(String[] w) { setSuggestions(w, null); }

    /** marks[i] — w[i] dagi o'zgargan harflar (DiffMarks, 1.9.0 F3); null yoki NONE — belgisiz. */
    void setSuggestions(String[] w, int[][] m) {
        words = w == null ? new String[0] : w;
        marks = m;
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

    /** Emoji qidiruvi qatori: query null — holat o'chadi (oddiy takliflar/asboblarga qaytadi). */
    void setEmojiSearch(String query, String[] emojis) {
        String[] e = query == null || emojis == null ? new String[0] : emojis;
        if ((query == null ? searchQuery == null : query.equals(searchQuery)) && java.util.Arrays.equals(e, searchEmojis)) return;
        searchQuery = query;
        searchEmojis = e;
        a11yChanged();
        pressedSlot = -1;
        invalidate();
    }

    private boolean searchShown() { return searchQuery != null; }

    /**
     * Tekşiriş qatori: counter ("2/5") null — o'chadi. found — matndagi xato bo'lak (faqat TalkBack uchun), shown — tuzatish
     * (marks — o'zgargan harflar, DiffMarks). Emoji qidiruvidan past, tanlov va maslahatdan yuqori ustuvorlik.
     */
    void setProof(String counter, String found, String shown, int[] marks, boolean hasPrev, boolean hasNext) {
        proofCounter = counter;
        proofFound = counter == null ? null : found;
        proofFix = counter == null ? null : shown;
        proofMarks = counter == null ? null : marks;
        proofHasPrev = hasPrev;
        proofHasNext = hasNext;
        a11yChanged();
        pressedSlot = -1;
        invalidate();
    }

    private boolean proofShown() { return searchQuery == null && proofCounter != null; }

    private int proofSlotAt(float x) {
        float f = x / Math.max(1, getWidth());
        for (int s = 0; s < 4; s++) if (f < PROOF_EDGES[s + 1]) return s;
        return 3;
    }

    /** TalkBack: "Xato 2 dan 5: kitobimdq. Tuzatiş: kitobimda, özgariş: a". */
    private String proofSpeech() {
        String sp = proofMarks == null || proofMarks.length == 0 ? null : DiffMarks.spoken(proofFix, proofMarks);
        return "Xato " + proofCounter.replace("/", " dan ") + ": " + proofFound + ". Tuzatiş: " + proofFix
                + (sp == null ? "" : ", " + MARK_SPOKEN + ": " + sp);
    }

    // Qidiruv qatori geometriyasi: [so'z zonasi 32%] [emoji kataklari: ≥ 38dp, ≤ 6] [✕ 44dp]; 320dp da — 4, 411dp da — 6 katak
    private float searchCloseW() { return 44 * dp; }
    private float searchQueryW() { return getWidth() * 0.32f; }
    private int searchCells() {
        float rem = getWidth() - searchQueryW() - searchCloseW();
        return Math.max(1, Math.min(SEARCH_MAX_CELLS, (int) (rem / (38 * dp))));
    }
    private float searchCellW() { return (getWidth() - searchQueryW() - searchCloseW()) / searchCells(); }

    /** Qidiruv bo'lagi: 0 — so'z, 1..cells — emojilar, cells+1 — ✕. */
    private int searchSlotAt(float x) {
        int cells = searchCells();
        if (x < searchQueryW()) return 0;
        if (x >= getWidth() - searchCloseW()) return cells + 1;
        return Math.min(cells, 1 + (int) ((x - searchQueryW()) / searchCellW()));
    }

    private String searchEmojiAt(int slot) {
        int i = slot - 1;
        return slot >= 1 && slot <= searchCells() && i < searchEmojis.length ? searchEmojis[i] : null;
    }

    /** Raqam holati: words — so'z bilan (null — chap zona yo'q), action — o'ng tugma yozuvi; action null — holat o'chadi. */
    void setNumber(String words, String action, String actionName) {
        if (actionName != null) numActionName = actionName;
        setNumber(words, action);
    }

    void setNumber(String words, String action) {
        if (action == null) words = null;
        if ((words == null ? numWords == null : words.equals(numWords)) && (action == null ? numAction == null : action.equals(numAction))) return;
        numWords = words;
        numAction = action;
        a11yChanged();
        pressedSlot = -1;
        invalidate();
    }

    private boolean numberShown() { return searchQuery == null && proofCounter == null && choices == null && hint == null && numAction != null; }
    private boolean toolsShown() {
        return searchQuery == null && proofCounter == null && choices == null && hint == null && numAction == null && words.length == 0 && toolbar;
    }
    private int slots() {
        if (searchShown()) return searchCells() + 2;
        if (proofShown()) return 4;
        return choices != null ? choices.length : hint != null ? 0 : numberShown() ? 2 : toolsShown() ? TOOL_ICONS.length : SLOTS;
    }

    /** Barmoq ostidagi bo'lak (raqam holatida zonalar teng emas: 72% / 28%, kasrda — butun qator o'ng tugma). */
    private int slotAt(float x) {
        int n = slots();
        if (n == 0) return -1;
        if (searchShown()) return searchSlotAt(x);
        if (proofShown()) return proofSlotAt(x);
        if (numberShown()) return numWords == null || x >= getWidth() * NUM_SPLIT ? 1 : 0;
        int slot = (int) (x / (getWidth() / (float) n));
        return slot >= 0 && slot < n ? slot : -1;
    }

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
        if (searchShown()) { drawSearch(c, h); return; }
        if (proofShown()) { drawProof(c, h); return; }
        if (choices != null) { drawChoices(c, h); return; }
        if (hint != null) { drawHint(c, h); return; }
        if (numberShown()) { drawNumber(c, h); return; }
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
            int[] m = marksAt(s);
            if (m == null) c.drawText(word, s * w + w / 2, cy, text);
            else drawMarked(c, word, m, s * w + w / 2, cy);
        }
        line.setColor(theme.divider);
        line.setStrokeWidth(dp);
        for (int s = 1; s < SLOTS; s++) {
            if (wordAt(s - 1) != null || wordAt(s) != null) c.drawLine(s * w, h * 0.3f, s * w, h * 0.7f, line);
        }
    }

    /** Slotdagi taklifning belgilari (bo'sh — null). */
    private int[] marksAt(int slot) {
        int idx = ORDER[slot];
        int[][] m = marks;
        return m != null && idx < m.length && m[idx] != null && m[idx].length > 0 && idx < words.length && words[idx] != null ? m[idx] : null;
    }

    /**
     * Belgili so'z (1.9.0 F3): markazlangan holda segmentlarga bo'linadi — o'zgargan harflar belgi rangida va ostida 2dp chiziq
     * (faqat rang emas — WCAG 1.4.1). text paint'ning shrift va o'lchami (qisqartirilgan ham) saqlanadi.
     */
    private void drawMarked(Canvas c, String word, int[] m, float cx, float cy) {
        int n = word.length();
        float x = cx - text.measureText(word) / 2;
        int markColor = DiffMarks.color(theme), base = text.getColor();
        markPaint.setColor(markColor);
        markPaint.setStrokeWidth(2 * dp);
        text.setTextAlign(Paint.Align.LEFT);
        float uy = cy + text.descent() * 0.5f + dp;    // chiziq — tayanch chiziqdan biroz pastda, qo'shni qator ichida
        for (int i = 0; i < n; ) {
            boolean on = java.util.Arrays.binarySearch(m, i) >= 0;     // m — o'sib boruvchi
            int j = i + 1;
            while (j < n && (java.util.Arrays.binarySearch(m, j) >= 0) == on) j++;
            float sw = text.measureText(word, i, j);
            text.setColor(on ? markColor : base);
            c.drawText(word, i, j, x, cy, text);
            if (on) c.drawLine(x, uy, x + sw, uy, markPaint);
            x += sw;
            i = j;
        }
        text.setColor(base);
        text.setTextAlign(Paint.Align.CENTER);
    }

    private void drawSearch(Canvas c, float h) {
        float qw = searchQueryW(), cw = searchCellW(), closeW = searchCloseW(), w = getWidth();
        int cells = searchCells();
        // so'z zonasi: 🔍 + yozilgan so'z va kursor (uzun bo'lsa — oxiri ko'rinadi)
        float icon = Math.min(h * 0.42f, 18 * dp);
        iconPaint.setColor(theme.hint);
        Icons.draw(c, Icons.SEARCH, 6 * dp + icon / 2, h / 2, icon, iconPaint);
        float left = 12 * dp + icon, avail = qw - left - 4 * dp;
        text.setTextAlign(Paint.Align.LEFT);
        text.setTypeface(regular);
        text.setTextSize(16 * dp);
        String shown;
        if (searchQuery.isEmpty()) { text.setColor(theme.hint); shown = SEARCH_PLACEHOLDER; }
        else { text.setColor(theme.text); shown = searchQuery + "|"; }
        if (text.measureText(shown) > avail) {
            if (searchQuery.isEmpty()) {
                float size = 16 * dp;
                while (text.measureText(shown) > avail && size > 10 * dp) { size -= dp; text.setTextSize(size); }
            } else {
                while (shown.length() > 2 && text.measureText("…" + shown) > avail) shown = shown.substring(1);
                shown = "…" + shown;
            }
        }
        c.drawText(shown, left, h / 2 - (text.descent() + text.ascent()) / 2, text);
        text.setTextAlign(Paint.Align.CENTER);
        line.setColor(theme.divider);
        line.setStrokeWidth(dp);
        c.drawLine(qw, h * 0.25f, qw, h * 0.75f, line);
        // emoji kataklari
        if (searchEmojis.length == 0 && !searchQuery.isEmpty()) {
            text.setColor(theme.hint);
            text.setTextSize(14 * dp);
            c.drawText(SEARCH_EMPTY, qw + cw * cells / 2, h / 2 - (text.descent() + text.ascent()) / 2, text);
        }
        text.setTextSize(Math.min(22 * dp, cw * 0.6f));
        text.setColor(theme.text);
        for (int i = 0; i < cells && i < searchEmojis.length; i++) {
            float x0 = qw + i * cw;
            if (pressedSlot == i + 1) {
                pressPaint.setColor(theme.keyPressed);
                rect.set(x0 + 2 * dp, 4 * dp, x0 + cw - 2 * dp, h - 4 * dp);
                c.drawRoundRect(rect, 8 * dp, 8 * dp, pressPaint);
            }
            c.drawText(searchEmojis[i], x0 + cw / 2, h / 2 - (text.descent() + text.ascent()) / 2, text);
        }
        // ✕
        float cx = w - closeW / 2, cy = h / 2;
        if (pressedSlot == cells + 1) {
            pressPaint.setColor(theme.keyPressed);
            c.drawCircle(cx, cy, h * 0.4f, pressPaint);
        }
        iconPaint.setColor(theme.hint);
        Icons.draw(c, Icons.CLOSE, cx, cy, Math.min(h * 0.4f, 16 * dp), iconPaint);
    }

    /** Tekşiriş qatori: [‹ 2/5] [tuzatish] [›] [✕]; oldingi/keyingi yo'q bo'lsa strelka xira. */
    private void drawProof(Canvas c, float h) {
        float w = getWidth(), cy = h / 2;
        for (int s = 0; s < 4; s++) {
            if (s != pressedSlot) continue;
            pressPaint.setColor(theme.keyPressed);
            rect.set(w * PROOF_EDGES[s] + 4 * dp, 4 * dp, w * PROOF_EDGES[s + 1] - 4 * dp, h - 4 * dp);
            c.drawRoundRect(rect, 8 * dp, 8 * dp, pressPaint);
        }
        // ‹ 2/5
        float x0 = w * PROOF_EDGES[0], x1 = w * PROOF_EDGES[1];
        text.setTypeface(regular);
        text.setTextSize(15 * dp);
        String left = "‹ " + proofCounter;
        float size = 15 * dp;
        while (text.measureText(left) > x1 - x0 - 8 * dp && size > 10 * dp) { size -= dp; text.setTextSize(size); }
        text.setColor(proofHasPrev ? theme.text : theme.hint);
        c.drawText(left, (x0 + x1) / 2, cy - (text.descent() + text.ascent()) / 2, text);
        // tuzatish — qalin, o'zgargan harflar belgili
        x0 = x1; x1 = w * PROOF_EDGES[2];
        text.setColor(theme.text);
        text.setTypeface(medium);
        size = 17 * dp;
        text.setTextSize(size);
        String fix = proofFix == null ? "" : proofFix;
        while (text.measureText(fix) > x1 - x0 - 12 * dp && size > 10 * dp) { size -= dp; text.setTextSize(size); }
        float ty = cy - (text.descent() + text.ascent()) / 2;
        if (proofMarks == null || proofMarks.length == 0) c.drawText(fix, (x0 + x1) / 2, ty, text);
        else drawMarked(c, fix, proofMarks, (x0 + x1) / 2, ty);
        // ›
        x0 = x1; x1 = w * PROOF_EDGES[3];
        text.setTypeface(regular);
        text.setTextSize(22 * dp);
        text.setColor(proofHasNext ? theme.text : theme.hint);
        c.drawText("›", (x0 + x1) / 2, cy - (text.descent() + text.ascent()) / 2, text);
        // ✕
        x0 = x1; x1 = w;
        iconPaint.setColor(theme.hint);
        Icons.draw(c, Icons.CLOSE, (x0 + x1) / 2, cy, Math.min(h * 0.4f, 16 * dp), iconPaint);
        line.setColor(theme.divider);
        line.setStrokeWidth(dp);
        for (int s = 1; s < 4; s++) c.drawLine(w * PROOF_EDGES[s], h * 0.3f, w * PROOF_EDGES[s], h * 0.7f, line);
    }

    private void drawHint(Canvas c, float h) {
        text.setColor(theme.hint);
        text.setTypeface(regular);
        float size = 15 * dp;
        text.setTextSize(size);
        while (text.measureText(hint) > getWidth() - 24 * dp && size > 10 * dp) { size -= dp; text.setTextSize(size); }
        c.drawText(hint, getWidth() / 2f, h / 2 - (text.descent() + text.ascent()) / 2, text);
    }

    private void drawNumber(Canvas c, float h) {
        float split = numWords == null ? 0 : getWidth() * NUM_SPLIT;
        if (numWords != null) {
            if (pressedSlot == 0) {
                pressPaint.setColor(theme.keyPressed);
                rect.set(4 * dp, 4 * dp, split - 4 * dp, h - 4 * dp);
                c.drawRoundRect(rect, 8 * dp, 8 * dp, pressPaint);
            }
            text.setColor(theme.text);
            text.setTypeface(medium);
            float size = 17 * dp, avail = split - 16 * dp;
            text.setTextSize(size);
            while (text.measureText(numWords) > avail && size > 11 * dp) { size -= dp; text.setTextSize(size); }
            String s = numWords;
            // 11 da ham sig'masa — oxiri "…" (bosilganda baribir to'liq matn yoziladi)
            if (text.measureText(s) > avail) {
                while (s.length() > 1 && text.measureText(s + "…") > avail) s = s.substring(0, s.length() - 1);
                s = s.trim() + "…";
            }
            c.drawText(s, split / 2, h / 2 - (text.descent() + text.ascent()) / 2, text);
        }
        pressPaint.setColor(pressedSlot == 1 ? theme.keyPressed : theme.keySpecial);
        rect.set(split + 4 * dp, 5 * dp, getWidth() - 4 * dp, h - 5 * dp);
        c.drawRoundRect(rect, 8 * dp, 8 * dp, pressPaint);
        text.setColor(theme.text);
        text.setTypeface(medium);
        float size = 15 * dp;
        text.setTextSize(size);
        while (text.measureText(numAction) > rect.width() - 12 * dp && size > 10 * dp) { size -= dp; text.setTextSize(size); }
        c.drawText(numAction, rect.centerX(), h / 2 - (text.descent() + text.ascent()) / 2, text);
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
        if (searchShown()) {
            if (slot == 0) return searchQuery.isEmpty() ? SEARCH_PLACEHOLDER : "Qidiriş: " + searchQuery;
            if (slot == searchCells() + 1) return SEARCH_CLOSE;
            return searchEmojiAt(slot);
        }
        if (proofShown()) {
            switch (slot) {
                case PROOF_PREV: return PROOF_PREV_NAME;
                case PROOF_APPLY: return proofFix;
                case PROOF_NEXT: return PROOF_NEXT_NAME;
                case PROOF_CLOSE: return SEARCH_CLOSE;
                default: return null;
            }
        }
        if (choices != null) return slot < choices.length ? choices[slot] : null;
        if (hint != null) return null;
        if (numberShown()) return slot == 0 ? numWords : slot == 1 ? numActionName : null;
        if (toolsShown()) return slot < Layouts.TOOL_NAMES.length ? Layouts.TOOL_NAMES[slot] : null;
        return slot < SLOTS ? wordAt(slot) : null;
    }

    /** TalkBack matni: taklif so'zi + o'zgargan harflar ("töğri, özgariş: ö, ğ" — 1.9.0 F3); boshqa bo'laklar — nomi. */
    private String slotSpeech(int slot, String name) {
        if (proofShown()) return slot == PROOF_APPLY ? proofSpeech() : name;
        if (searchShown() || choices != null || hint != null || numberShown() || toolsShown() || slot < 0 || slot >= SLOTS) return name;
        int[] m = marksAt(slot);
        String sp = m == null ? null : DiffMarks.spoken(name, m);
        return sp == null ? name : name + ", " + MARK_SPOKEN + ": " + sp;
    }

    private android.graphics.Rect slotRect(int slot) {
        if (searchShown()) {
            int cells = searchCells(), qw = (int) searchQueryW(), right = getWidth() - (int) searchCloseW();
            if (slot == 0) return new android.graphics.Rect(0, 0, qw, getHeight());
            if (slot == cells + 1) return new android.graphics.Rect(right, 0, getWidth(), getHeight());
            float cw = searchCellW();
            return new android.graphics.Rect((int) (qw + (slot - 1) * cw), 0, (int) (qw + slot * cw), getHeight());
        }
        if (proofShown())
            return new android.graphics.Rect((int) (getWidth() * PROOF_EDGES[slot]), 0, (int) (getWidth() * PROOF_EDGES[slot + 1]), getHeight());
        if (numberShown()) {
            int split = numWords == null ? 0 : (int) (getWidth() * NUM_SPLIT);
            return slot == 0 ? new android.graphics.Rect(0, 0, split, getHeight()) : new android.graphics.Rect(split, 0, getWidth(), getHeight());
        }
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
            n.setContentDescription(slotSpeech(id, name));
            android.graphics.Rect r = slotRect(id);
            n.setBoundsInParent(r);
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            r.offset(loc[0], loc[1]);
            n.setBoundsInScreen(r);
            n.setVisibleToUser(true);
            n.setEnabled(!(toolsShown() && id == TOOL_CONVERT && !convertOn));
            boolean click = !(searchShown() && id == 0);     // qidiruv so'zi — faqat aytiladi
            n.setClickable(click);
            if (click) n.addAction(AccessibilityNodeInfo.ACTION_CLICK);
            return n;
        }

        @Override public boolean performAction(int id, int action, android.os.Bundle args) {
            if (id == View.NO_ID) return performAccessibilityAction(action, args);
            if (action != AccessibilityNodeInfo.ACTION_CLICK || id < 0 || id >= slots() || slotName(id) == null) return false;
            if (searchShown()) {
                if (id == searchCells() + 1) listener.onEmojiSearchClose();
                else if (id >= 1) listener.onEmojiSearchPick(searchEmojiAt(id));
                else return false;
                return true;
            }
            if (proofShown()) { listener.onProof(id); return true; }
            if (choices != null) listener.onChoice(id);
            else if (numberShown()) listener.onNumber(id);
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
        int slot = slotAt(e.getX());
        if (slot < 0 || slotName(slot) == null) slot = -1;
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
        ev.setContentDescription(slotSpeech(slot, name));
        ev.setSource(this, slot);
        parent.requestSendAccessibilityEvent(this, ev);
    }

    /** Qidiruv qatoridagi bosish: emoji — maydonga (AlifboIME.onEmoji), ✕ — yopish; so'z zonasi — hech narsa. */
    private boolean searchTouch(MotionEvent e) {
        int slot = searchSlotAt(e.getX()), cells = searchCells();
        boolean active = slot == cells + 1 || searchEmojiAt(slot) != null;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressedSlot = active ? slot : -1;
                if (pressedSlot >= 0 && haptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (pressedSlot >= 0 && slot != pressedSlot) { pressedSlot = -1; invalidate(); }
                return true;
            case MotionEvent.ACTION_UP: {
                int p = pressedSlot;
                pressedSlot = -1;
                invalidate();
                if (p < 0 || slot != p) return true;
                if (p == cells + 1) listener.onEmojiSearchClose();
                else {
                    String em = searchEmojiAt(p);
                    if (em != null) listener.onEmojiSearchPick(em);
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                pressedSlot = -1;
                invalidate();
                return true;
        }
        return true;
    }

    /** Tekşiriş qatoridagi bosish: ‹ › ✕ va tuzatish; tuzatishni bosib turish — muqobillar (PROOF_ALTS). */
    private boolean proofTouch(MotionEvent e) {
        int slot = proofSlotAt(e.getX());
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressedSlot = slot;
                longFired = false;
                handler.removeCallbacks(longPress);
                if (slot == PROOF_APPLY) handler.postDelayed(longPress, holdWordMs);
                if (haptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (pressedSlot >= 0 && slot != pressedSlot) { handler.removeCallbacks(longPress); pressedSlot = -1; invalidate(); }
                return true;
            case MotionEvent.ACTION_UP: {
                handler.removeCallbacks(longPress);
                int p = pressedSlot;
                pressedSlot = -1;
                invalidate();
                if (longFired) { longFired = false; return true; }
                if (p >= 0 && slot == p) listener.onProof(p);
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(longPress);
                pressedSlot = -1;
                invalidate();
                return true;
        }
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (searchShown()) return searchTouch(e);
        if (proofShown()) return proofTouch(e);
        boolean tools = toolsShown(), choose = choices != null, num = numberShown();
        int n = slots();
        if (n == 0) return true;            // maslahat — bosish hech narsa qilmaydi
        int slot = slotAt(e.getX());
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressedSlot = (slot >= 0 && (tools || choose || (num ? slotName(slot) != null : wordAt(slot) != null))) ? slot : -1;
                longFired = false;
                handler.removeCallbacks(longPress);
                if (pressedSlot >= 0 && !choose && !num && (!tools || slot == TOOL_CONVERT)) handler.postDelayed(longPress, tools ? holdToolMs : holdWordMs);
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
                    else if (num) listener.onNumber(slot);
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
