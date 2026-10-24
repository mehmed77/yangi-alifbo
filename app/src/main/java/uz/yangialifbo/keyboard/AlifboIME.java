package uz.yangialifbo.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;

import java.util.Locale;

/**
 * Yangi Alifbo klaviaturasi.
 *
 * MAXFIYLIK KAFOLATLARI (kod darajasida):
 *  - Ilovada INTERNET ruxsati yo'q — yozilgan matn telefondan chiqib keta olmaydi.
 *  - Yozilgan matn hech qayerga saqlanmaydi: na faylga, na xotiraga, na lug'atga.
 *  - Kursordan oldingi faqat 1 ta belgi o'qiladi (almashtirish uchun).
 *  - Parol, email, manzil va raqam maydonlarida hech narsa o'qilmaydi va almashtirilmaydi.
 *  - Bufer (clipboard) o'qilmaydi. Log yozilmaydi.
 */
public final class AlifboIME extends InputMethodService
        implements KeyboardView.Listener, CandidateView.Listener, EmojiView.Listener {

    private KeyboardView view;
    private CandidateView candidates;
    private EmojiView emojiView;
    private LinearLayout container;
    private volatile EmojiData emojis;     // emoji ro'yxati fonda yuklanadi
    private boolean emojiShown;
    private final Handler main = new Handler(Looper.getMainLooper());
    private static final Layouts.Key SPACE_KEY = new Layouts.Key(Layouts.SPACE, null, null, 1f);
    private static final Layouts.Key DEL_KEY = new Layouts.Key(Layouts.DEL, null, null, 1f);
    private volatile Suggester suggester;  // lug'at fonda yuklanadi
    private boolean fieldSuggest;          // bu maydonda takliflar mumkinmi (parol/email emas)
    private boolean suggestOn = true;      // sozlama
    private volatile Blocklist blocklist;  // qo'pol so'zlar filtri (xeshlangan ro'yxat)
    private volatile PersonalWords personal;    // foydalanuvchi ko'p yozadigan so'zlar (fonda yuklanadi)
    private volatile PersonalPhrases phrases;   // foydalanuvchi ko'p yozadigan iboralar (fonda yuklanadi)
    private int ownStart = -1;             // joriy so'zni foydalanuvchi klaviaturadan yoza boshlagan kursor joyi (-1 — yo'q)
    private boolean tainted;               // joriy so'zga raqam/belgi aralashdi — o'rganilmaydi
    private int lastPos = -1;              // bizning tahrirlarimizdan keyin kursor qayerda bo'lgan
    private boolean expectJump;            // taklif tanlandi — kursor bir necha belgiga siljiydi
    private int chainGen;                  // zanjir qaysi "avlod"da tuzilgan (tozalashdan keyin eskisi ishlatilmaydi)
    private volatile NgramModel ngrams;    // umumiy o'zbekcha keyingi-so'z modeli
    private final Predictor predictor = new Predictor();
    private String chain1, chain2;         // oxirgi ikki so'z — faqat klaviaturadan ketma-ket yozilganlari
    private boolean chainOk;
    private boolean autoSpace;             // oxirgi bo'sh joyni taklif tanlanganda klaviatura o'zi qo'ydi
    private long lastSpaceTime;
    private boolean learnField;            // shu maydonda o'rganish mumkinmi (parol/email/manzil/ism/inkognito emas)
    private boolean incognito;
    private long lastKeyTime;
    private boolean blockRude = true;      // sozlama
    /** EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING (API 26) — "inkognito" rejim */
    private static final int FLAG_NO_PERSONALIZED_LEARNING = 0x1000000;
    private static final String[] NONE = new String[0];
    private final TypingLogic logic = new TypingLogic();
    private final Layouts.Layout uz = Layouts.uzbek(), ru = Layouts.russian(), en = Layouts.english(),
                                 sym = Layouts.symbols(), sym2 = Layouts.symbols2();
    private Layouts.Layout letters = uz;

    private SharedPreferences prefs;
    private EditorInfo editorInfo;
    private boolean sensitiveField;       // parol maydoni
    private boolean autoCaps = true;
    private int selStart, selEnd;
    private long lastShiftTap;
    private boolean shiftHeld;
    private boolean fieldConvert;         // maydon turi va sozlama almashtirishga ruxsat beradimi

    /** Inglizcha klaviaturada almashtirish o'chadi (show, check to'g'ri yoziladi). */
    private void applyConvert() { logic.convert = fieldConvert && letters != en; }
    private int lastInputClass = -1;

    private final TypingLogic.Editor editor = new TypingLogic.Editor() {
        @Override public CharSequence textBeforeCursor(int n) {
            InputConnection ic = getCurrentInputConnection();
            return ic == null ? null : ic.getTextBeforeCursor(n, 0);
        }
        @Override public boolean hasSelection() { return selStart != selEnd; }
        @Override public void deleteBefore(int n) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.deleteSurroundingText(n, 0);
        }
        @Override public void commit(CharSequence s) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.commitText(s, 1);
        }
        @Override public void deleteKey() {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            if (selStart != selEnd) ic.commitText("", 1);
            else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = Settings.prefs(this);
        String saved = prefs.getString(Settings.LAYOUT, "uz");
        if ("ru".equals(saved)) letters = ru;
        else if ("en".equals(saved)) letters = en;
        // Shaxsiy so'zlar: ilovaning yopiq "no_backup" papkasida — zaxiraga ham, boshqa telefonga ham ko'chmaydi
        // Kalit Android Keystore'da — fayllar shifrlangan holda saqlanadi. Shifrni ochish asosiy oqimni sekinlashtirmasligi uchun — fonda.
        final java.io.File dir = getNoBackupFilesDir();
        // Lug'at ilova ichidan (assets) o'qiladi — tarmoq yo'q
        new Thread(new Runnable() {
            @Override public void run() {
                SecureFile.Codec codec = KeystoreCodec.get();
                personal = PersonalWords.get(dir, codec);
                phrases = PersonalPhrases.get(dir, codec);
                try (java.io.InputStream in = getAssets().open("blocklist.txt")) {
                    blocklist = Blocklist.load(in);
                } catch (Exception ignored) {}
                try (java.io.InputStream in = getAssets().open("uz_ngrams.txt")) {
                    ngrams = NgramModel.load(in);
                } catch (Exception ignored) {}
                try (java.io.InputStream in = getAssets().open("uz_words.txt")) {
                    suggester = Suggester.load(in);
                } catch (Exception ignored) {
                    // lug'at yuklanmasa — klaviatura takliflarsiz ishlayveradi
                }
                loadEmojis();
            }
        }, "uz-lugat").start();
    }

    /** Emoji ro'yxati. Android 6+ da telefon ko'rsata olmaydigan emojilar (shrift yo'q) yashiriladi. */
    private void loadEmojis() {
        EmojiData.Filter filter = null;
        if (Build.VERSION.SDK_INT >= 23) {
            final Paint p = new Paint();
            filter = new EmojiData.Filter() {
                @Override public boolean show(String e) { return p.hasGlyph(e); }
            };
        }
        try (java.io.InputStream in = getAssets().open("emoji.txt")) {
            emojis = EmojiData.load(in, filter);
        } catch (Exception ignored) {
            return;
        }
        main.post(new Runnable() {
            @Override public void run() { if (emojiShown) emojiView.setData(emojis, recentEmojis()); }   // panel "Yuklanmoqda…" holatida ochiq edi
        });
    }

    @Override
    public View onCreateInputView() {
        view = new KeyboardView(this, this);
        view.setLayout(letters);
        candidates = new CandidateView(this, this);
        container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.addView(candidates);
        container.addView(view);
        emojiView = new EmojiView(this, this);
        emojiView.setVisibility(View.GONE);
        container.addView(emojiView);
        emojiShown = false;
        container.setBackgroundColor(view.backgroundColor());
        // Android 15+: navigatsiya paneli ostida qolmasligi uchun
        container.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                v.setPadding(0, 0, 0, insets.getSystemWindowInsetBottom());
                return insets;
            }
        });
        return container;
    }

    @Override
    public boolean onEvaluateFullscreenMode() { return false; }

    // ---------- maydon turi ----------
    static boolean isPasswordField(EditorInfo ei) {
        int cls = ei.inputType & InputType.TYPE_MASK_CLASS;
        int var = ei.inputType & InputType.TYPE_MASK_VARIATION;
        if (cls == InputType.TYPE_CLASS_TEXT)
            return var == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || var == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || var == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
        return cls == InputType.TYPE_CLASS_NUMBER && var == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
    }

    /** Email, sayt manzili, fayl nomi — "sh" ni almashtirish ularni buzadi. */
    static boolean isTechnicalField(EditorInfo ei) {
        int cls = ei.inputType & InputType.TYPE_MASK_CLASS;
        int var = ei.inputType & InputType.TYPE_MASK_VARIATION;
        if (cls != InputType.TYPE_CLASS_TEXT) return true;
        return var == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            || var == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
            || var == InputType.TYPE_TEXT_VARIATION_URI
            || var == InputType.TYPE_TEXT_VARIATION_FILTER;
    }

    @Override
    public void onStartInputView(EditorInfo ei, boolean restarting) {
        super.onStartInputView(ei, restarting);
        if (view == null) return;
        editorInfo = ei;
        selStart = ei.initialSelStart;
        selEnd = ei.initialSelEnd;
        sensitiveField = isPasswordField(ei);

        logic.reset();
        logic.backspaceUndo = prefs.getBoolean(Settings.BACKSPACE_UNDO, true);
        fieldSuggest = !sensitiveField && !isTechnicalField(ei)
                && (ei.inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) == 0;
        suggestOn = prefs.getBoolean(Settings.SUGGEST, true);
        blockRude = prefs.getBoolean(Settings.BLOCK_RUDE, true);
        incognito = (ei.imeOptions & FLAG_NO_PERSONALIZED_LEARNING) != 0;
        int var = ei.inputType & InputType.TYPE_MASK_VARIATION;
        learnField = fieldSuggest && !incognito
                && var != InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS
                && var != InputType.TYPE_TEXT_VARIATION_PERSON_NAME;
        ownStart = -1;
        tainted = false;
        lastPos = ei.initialSelEnd;
        expectJump = false;
        chainOk = false;
        autoSpace = false;
        fieldConvert = prefs.getBoolean(Settings.AUTO_CONVERT, true) && !sensitiveField && !isTechnicalField(ei);
        applyConvert();
        autoCaps = prefs.getBoolean(Settings.AUTO_CAPS, true);
        view.setHaptics(prefs.getBoolean(Settings.HAPTICS, true));
        view.applyTheme();
        candidates.applyTheme();
        candidates.setHaptics(prefs.getBoolean(Settings.HAPTICS, true));
        container.setBackgroundColor(view.backgroundColor());

        int cls = ei.inputType & InputType.TYPE_MASK_CLASS;
        boolean numeric = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE
                       || cls == InputType.TYPE_CLASS_DATETIME;
        // Ilova maydonni qayta ishga tushirsa (chatda "Yuborish"dan keyin) — joriy sahifa va Caps saqlanadi
        boolean keepState = restarting && cls == lastInputClass;
        lastInputClass = cls;
        if (!keepState) {
            showKeyboard();
            view.setLayout(numeric ? sym : letters);
            view.setShift(KeyboardView.SHIFT_OFF);
        }
        if (emojiShown) emojiView.applyTheme(view);
        shiftHeld = false;
        updateEnterLabel();
        updateSpaceLabel();
        updateAutoShift();
        updateSuggestions();
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        logic.reset();
        if (view != null) view.cancelPress();
        if (candidates != null) candidates.setSuggestions(NONE);
        if (personal != null) personal.save();
        if (phrases != null) phrases.save();
    }

    @Override
    public void onDestroy() {
        if (personal != null) personal.save();
        if (phrases != null) phrases.save();
        super.onDestroy();
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd,
                                  int candStart, int candEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candStart, candEnd);
        selStart = newSelStart;
        selEnd = newSelEnd;
        long now = SystemClock.uptimeMillis();
        logic.onSelectionChanged(now, newSelStart, newSelEnd);
        // Klaviaturadan bosilmagan o'zgarish (kursor ko'chdi, ilova matn qo'ydi) — joriy so'z endi "bizniki" emas
        // Bizning tahririmizmi? Yaqinda tugma bosilgan va kursor kutilgan joy atrofida (±bir necha belgi).
        boolean own = now - lastKeyTime <= 400 && newSelStart == newSelEnd
                && (expectJump || lastPos < 0 || (newSelEnd >= lastPos - 2 && newSelEnd <= lastPos + 4));
        if (own) expectJump = false;
        else { ownStart = -1; tainted = false; chainOk = false; autoSpace = false; }   // kursor ko'chdi / ilova matn qo'ydi
        lastPos = newSelEnd;
        updateSuggestions();
    }

    // ---------- so'z takliflari (faqat o'zbekcha) ----------
    private void updateSuggestions() {
        if (candidates == null) return;
        Suggester s = suggester;
        InputConnection ic = getCurrentInputConnection();
        if (!suggestOn || !fieldSuggest || s == null || ic == null || selStart != selEnd
                || letters != uz || view.getKeyboardLayout() != uz) {
            candidates.setSuggestions(NONE);
            return;
        }
        // Kursordan oldingi joriy so'z va undan oldingi 2 ta so'z kerak — 100 belgidan ortiq o'qilmaydi
        Predictor.Context c = Predictor.context(ic.getTextBeforeCursor(Predictor.WINDOW, 0));
        if (c.prefix.isEmpty() && c.prev1 == null) { candidates.setSuggestions(NONE); return; }
        boolean personalOn = prefs.getBoolean(Settings.LEARN, true) && !incognito;
        predictor.dict = s;
        predictor.base = ngrams;
        predictor.words = personal;
        predictor.phrases = (personalOn && prefs.getBoolean(Settings.LEARN_PHRASES, true)) ? phrases : null;
        predictor.block = blocklist;
        predictor.blockRude = blockRude;
        predictor.usePersonal = personalOn;
        predictor.correct = prefs.getBoolean(Settings.CORRECT, true);
        candidates.setSuggestions(predictor.predict(c, 3, view.getShift() != KeyboardView.SHIFT_OFF));
    }

    private boolean rude(String w) {
        Blocklist b = blocklist;
        return blockRude && b != null && b.isBlocked(w);
    }

    private static boolean sentenceStart(CharSequence before, int wordLen) {
        if (before == null) return true;
        int i = before.length() - wordLen - 1;
        // bo'sh joy va ochuvchi belgilar (« " “ ( — –) o'tkazib yuboriladi
        while (i >= 0 && " \u00A0«\"“„'([—–-".indexOf(before.charAt(i)) >= 0) i--;
        if (i < 0) return true;
        char c = before.charAt(i);
        return c == '.' || c == '!' || c == '?' || c == '\n' || c == '\u2026';
    }

    /** O'rganish hozir mumkinmi: sozlama (har safar qayta o'qiladi), maydon turi, filtr yuklangan. */
    private boolean canLearn() {
        return learnField && letters == uz && personal != null && blocklist != null
                && prefs.getBoolean(Settings.LEARN, true);
    }

    /** Qo'pol so'z — sozlamadan qat'i nazar hech qachon o'rganilmaydi. */
    private boolean neverLearn(String w) {
        Blocklist b = blocklist;
        return b == null || b.isBlocked(w);
    }

    /** So'z tugadi (bo'sh joy, tinish belgisi, Enter) — foydalanuvchi o'zi yozgan bo'lsa, shaxsiy lug'atga qo'shamiz. */
    private void learnCurrentWord() {
        int start = ownStart;
        boolean bad = tainted;
        ownStart = -1;
        tainted = false;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || selStart != selEnd) { chainOk = false; return; }
        CharSequence before = ic.getTextBeforeCursor(64, 0);
        String raw = Suggester.currentWord(before);
        if (raw.isEmpty()) return;                 // so'z yo'q (masalan ketma-ket bo'sh joy) — zanjirga tegmaymiz
        String w = Suggester.trimApostrophes(raw);
        // Faqat to'liq klaviaturadan yozilgan so'z (joylashtirilgan yoki oldindan bor matn emas)
        if (!canLearn() || bad || !typedByUser(start, raw.length()) || w.isEmpty() || neverLearn(w)) { chainOk = false; return; }
        boolean ss = sentenceStart(before, raw.length());
        personal.learn(w, ss);
        personal.saveIfDirty(20);
        learnPhrase(PersonalWords.key(w), ss);
    }

    /** So'zning hammasi klaviaturadan yozilganmi: so'z boshi foydalanuvchi yoza boshlagan joydan oldin emas. */
    private boolean typedByUser(int start, int wordLen) {
        return start >= 0 && selEnd - wordLen >= start;
    }

    /** Ibora: oldingi (ketma-ket yozilgan) so'zlar bilan birga. Gap boshida — "<s>" konteksti. */
    private void learnPhrase(String key, boolean sentenceStart) {
        PersonalPhrases ph = phrases;
        PersonalWords pw = personal;
        if (ph == null || pw == null || !PersonalWords.learnable(key) || pw.isHidden(key)) { chainOk = false; return; }
        if (chainOk && chainGen != ph.generation()) chainOk = false;     // tozalashdan oldingi zanjir
        String p1 = null, p2 = null;
        if (chainOk) { p1 = chain1; p2 = chain2; }
        else if (sentenceStart) p1 = NgramModel.START;
        if (p1 != null && prefs.getBoolean(Settings.LEARN_PHRASES, true)) {
            ph.learn(p2, p1, key);
            ph.saveIfDirty(30);
        }
        chain2 = p1;
        chain1 = key;
        chainOk = true;
        chainGen = ph.generation();
    }

    /** Tinish belgisidan keyin: gap tugasa — keyingi so'z gap boshi; vergul va h.k. — kontekst uziladi. */
    private void endChain(boolean sentence) {
        if (sentence) { chain1 = NgramModel.START; chain2 = null; chainOk = true; }
        else chainOk = false;
    }

    private static boolean endsSentence(String t) {
        return t != null && t.length() == 1 && ".!?…".indexOf(t.charAt(0)) >= 0;
    }

    private boolean textEndsWithSpace() {
        InputConnection ic = getCurrentInputConnection();
        CharSequence b = ic == null ? null : ic.getTextBeforeCursor(1, 0);
        return b != null && b.length() == 1 && b.charAt(0) == ' ';
    }

    /** Tinish belgilari so'zni tugatadi; raqam va boshqa belgilar so'zni "buzadi" (ali1990 o'rganilmaydi). */
    private static boolean isSeparator(String t) {
        return t != null && t.length() == 1 && ".,!?;:…)]}»\"”".indexOf(t.charAt(0)) >= 0;
    }

    private void onWordCharTyped() {
        lastKeyTime = SystemClock.uptimeMillis();
        if (ownStart < 0) {
            // So'z boshi: oldidagi belgi harf bo'lsa — mavjud so'zning davomi (uni o'zimiz yozmaganmiz)
            InputConnection ic = getCurrentInputConnection();
            CharSequence b = ic == null ? null : ic.getTextBeforeCursor(1, 0);
            boolean continuesWord = b != null && b.length() == 1 && Suggester.currentWord(b).length() > 0;
            ownStart = continuesWord ? Integer.MAX_VALUE / 2 : selEnd;
        }
    }

    @Override
    public void onHide(String word) {
        // Taklifni bosib turish: bu so'z boshqa taklif qilinmaydi (inkognito rejimda hech narsa yozilmaydi)
        if (incognito || personal == null) return;
        personal.hide(word);
        personal.save();
        if (phrases != null) { phrases.forget(PersonalWords.key(word)); phrases.save(); }
        updateSuggestions();
    }

    @Override
    public void onPick(String word) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.beginBatchEdit();
        CharSequence before = ic.getTextBeforeCursor(64, 0);
        String cur = Suggester.currentWord(before);
        boolean ss = sentenceStart(before, cur.length());
        // Tanlangan so'z o'rganiladi: bashorat (so'z boshi yo'q) yoki so'z boshini foydalanuvchi o'zi yozgan bo'lsa
        boolean mine = cur.isEmpty() || (!tainted && typedByUser(ownStart, cur.length()));
        if (mine && canLearn() && !neverLearn(word)) {
            personal.learn(word, ss);
            personal.saveIfDirty(20);
            learnPhrase(PersonalWords.key(word), ss);
        } else chainOk = false;
        // Bashorat (so'z boshi yo'q) "Salom." kabi bo'sh joysiz tinish belgisidan keyin tanlansa — bo'sh joy qo'shamiz
        String lead = "";
        if (cur.isEmpty() && before != null && before.length() > 0) {
            char last = before.charAt(before.length() - 1);
            if (!Character.isWhitespace(last) && "\u00A0«\"“„([—–-".indexOf(last) < 0) lead = " ";
        }
        if (!cur.isEmpty()) ic.deleteSurroundingText(cur.length(), 0);
        ic.commitText(lead + word + " ", 1);
        ic.endBatchEdit();
        autoSpace = true;
        ownStart = -1;
        tainted = false;
        expectJump = true;
        lastKeyTime = SystemClock.uptimeMillis();
        logic.reset();
        candidates.setSuggestions(NONE);
        if (view.getShift() == KeyboardView.SHIFT_ONCE) view.setShift(KeyboardView.SHIFT_OFF);
        updateAutoShift();
    }

    // ---------- yorliqlar ----------
    private void updateSpaceLabel() {
        String s;
        if (sensitiveField) s = "🔒 Parol";
        else if (letters == ru) s = "Русский";
        else if (letters == en) s = "English";
        else s = logic.convert ? "Özbekça" : "Özbekça · almaştirişsiz";
        view.setSpaceLabel(s);
    }

    private void updateEnterLabel() {
        EditorInfo ei = editorInfo;
        String l = "↵";
        if (ei != null && (ei.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0) {
            switch (ei.imeOptions & EditorInfo.IME_MASK_ACTION) {
                case EditorInfo.IME_ACTION_GO:     l = "→"; break;
                case EditorInfo.IME_ACTION_SEARCH: l = "🔍"; break;
                case EditorInfo.IME_ACTION_SEND:   l = "➤"; break;
                case EditorInfo.IME_ACTION_NEXT:   l = "⇥"; break;
                case EditorInfo.IME_ACTION_DONE:   l = "✓"; break;
            }
        }
        view.setEnterLabel(l);
    }

    private void updateAutoShift() {
        if (view.getShift() == KeyboardView.SHIFT_LOCK) return;
        int caps = 0;
        InputConnection ic = getCurrentInputConnection();
        if (autoCaps && !sensitiveField && ic != null && editorInfo != null && editorInfo.inputType != 0)
            caps = ic.getCursorCapsMode(editorInfo.inputType);
        view.setShift(caps != 0 ? KeyboardView.SHIFT_ONCE : KeyboardView.SHIFT_OFF);
    }

    // ---------- tugmalar ----------
    private void typeChar(char ch) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.beginBatchEdit();
        logic.type(editor, ch, SystemClock.uptimeMillis(), selEnd);
        ic.endBatchEdit();
    }

    private boolean onLetters() {
        Layouts.Layout l = view.getKeyboardLayout();
        return l == uz || l == ru || l == en;
    }

    private String applyShift(String t) {
        if (onLetters() && view.getShift() != KeyboardView.SHIFT_OFF && t.length() == 1 && Character.isLetter(t.charAt(0)))
            return t.toUpperCase(Locale.ROOT);
        return t;
    }

    private void afterCharTyped() {
        if (shiftHeld) return;            // shift barmoq bilan ushlab turilibdi
        if (view.getShift() == KeyboardView.SHIFT_ONCE) view.setShift(KeyboardView.SHIFT_OFF);
        updateAutoShift();
    }

    @Override
    public void onShiftChord(boolean start) {
        shiftHeld = start;
        if (start) {
            if (view.getShift() != KeyboardView.SHIFT_LOCK) view.setShift(KeyboardView.SHIFT_ONCE);
        } else if (view.getShift() != KeyboardView.SHIFT_LOCK) {
            view.setShift(KeyboardView.SHIFT_OFF);
            updateAutoShift();
        }
    }

    @Override
    public void onKey(Layouts.Key key) {
        InputConnection ic = getCurrentInputConnection();
        switch (key.code) {
            case Layouts.CHAR: {
                if (isWordChar(key.text)) { onWordCharTyped(); autoSpace = false; }
                else if (isSeparator(key.text)) { learnCurrentWord(); endChain(endsSentence(key.text)); }
                else { tainted = true; chainOk = false; autoSpace = false; lastKeyTime = SystemClock.uptimeMillis(); }
                String t = applyShift(key.text);
                // Aqlli tinish belgisi: taklifdan keyin "so'z ," -> "so'z, "
                if (autoSpace && ic != null && t.length() == 1 && ".,!?;:".indexOf(t.charAt(0)) >= 0 && textEndsWithSpace()) {
                    lastKeyTime = SystemClock.uptimeMillis();
                    ic.beginBatchEdit();
                    ic.deleteSurroundingText(1, 0);
                    logic.typeText(editor, t + " ");
                    ic.endBatchEdit();
                    afterCharTyped();
                    break;
                }
                autoSpace = false;
                if (t.length() == 1) typeChar(t.charAt(0)); else logic.typeText(editor, t);
                afterCharTyped();
                break;
            }
            case Layouts.SPACE: {
                long now = SystemClock.uptimeMillis();
                lastKeyTime = now;
                // Taklif tanlangach bo'sh joy o'zi qo'yilgan — foydalanuvchining bo'sh joyi ikkinchisini qo'shmaydi
                if (autoSpace && textEndsWithSpace()) {
                    autoSpace = false;
                    lastSpaceTime = now;
                    break;
                }
                // Ikki marta tez bo'sh joy — nuqta: "so'z  " -> "so'z. "
                if (ic != null && fieldSuggest && prefs.getBoolean(Settings.DOUBLE_SPACE, true) && now - lastSpaceTime < 600) {
                    CharSequence b2 = ic.getTextBeforeCursor(2, 0);
                    if (b2 != null && b2.length() == 2 && b2.charAt(1) == ' ' && Character.isLetterOrDigit(b2.charAt(0))) {
                        ic.beginBatchEdit();
                        ic.deleteSurroundingText(1, 0);
                        logic.typeText(editor, ". ");
                        ic.endBatchEdit();
                        endChain(true);
                        lastSpaceTime = 0;
                        autoSpace = false;            // aks holda keyingi "," -> "., " bo'lib qoladi
                        afterCharTyped();
                        break;
                    }
                }
                learnCurrentWord();
                lastSpaceTime = now;
                autoSpace = false;
                logic.typeText(editor, " ");
                afterCharTyped();
                break;
            }
            case Layouts.DEL:
                lastKeyTime = SystemClock.uptimeMillis();
                autoSpace = false;
                // So'z boshidan ham oldinga (oldingi matnga) o'chirilsa — zanjir uziladi
                if (ownStart < 0 || selEnd <= ownStart) { ownStart = -1; chainOk = false; }
                if (ic != null) { ic.beginBatchEdit(); logic.backspace(editor); ic.endBatchEdit(); }
                updateAutoShift();
                break;
            case Layouts.SHIFT: {
                long now = SystemClock.uptimeMillis();
                int s = view.getShift();
                if (now - lastShiftTap < 300) s = KeyboardView.SHIFT_LOCK;
                else s = (s == KeyboardView.SHIFT_OFF) ? KeyboardView.SHIFT_ONCE : KeyboardView.SHIFT_OFF;
                lastShiftTap = now;
                view.setShift(s);
                break;
            }
            case Layouts.TO_SYM:  view.setLayout(sym);  view.setShift(KeyboardView.SHIFT_OFF); logic.reset(); updateSuggestions(); break;
            case Layouts.TO_SYM2: view.setLayout(sym2); view.setShift(KeyboardView.SHIFT_OFF); logic.reset(); break;
            case Layouts.TO_ABC:  view.setLayout(letters); logic.reset(); updateAutoShift(); updateSuggestions(); break;
            case Layouts.GLOBE:
                letters = (letters == uz) ? ru : (letters == ru) ? en : uz;   // Özbekça → Русский → English
                applyConvert();
                prefs.edit().putString(Settings.LAYOUT, letters.id).apply();
                view.setLayout(letters);
                logic.reset();
                updateSpaceLabel();
                updateSuggestions();
                break;
            case Layouts.ENTER:
                learnCurrentWord();
                endChain(true);
                autoSpace = false;
                logic.reset();
                handleEnter(ic);
                updateAutoShift();
                break;
            case Layouts.EMOJI:
                showEmoji();
                break;
        }
    }

    // ---------- emoji paneli ----------
    /** Panel klaviatura (takliflar qatori bilan) o'rnida, xuddi shu balandlikda ochiladi. */
    private void showEmoji() {
        if (emojiView == null || emojiShown) return;
        int h = candidates.getHeight() + view.getHeight();
        if (h > 0) emojiView.setPanelHeight(h);
        emojiView.applyTheme(view);
        emojiView.setHaptics(prefs.getBoolean(Settings.HAPTICS, true));
        emojiView.setData(emojis, recentEmojis());
        view.cancelPress();
        logic.reset();
        candidates.setVisibility(View.GONE);
        view.setVisibility(View.GONE);
        emojiView.setVisibility(View.VISIBLE);
        emojiShown = true;
    }

    /** Emoji panelidan harflarga qaytish (yoki yangi maydonda — har doim klaviatura). */
    private void showKeyboard() {
        if (emojiView == null || !emojiShown) return;
        emojiShown = false;
        emojiView.setVisibility(View.GONE);
        candidates.setVisibility(View.VISIBLE);
        view.setVisibility(View.VISIBLE);
    }

    private String[] recentEmojis() {
        return EmojiRecents.parse(prefs.getString(Settings.EMOJI_RECENT, null)).toArray();
    }

    /** "Oxirgilar"ga yozish mumkinmi: inkognito, parol, email/sayt, pochta manzili va ism maydonlarida — yo'q (so'zlar kabi). */
    private boolean canRememberEmoji() {
        if (incognito || sensitiveField || editorInfo == null || isTechnicalField(editorInfo)) return false;
        int var = editorInfo.inputType & InputType.TYPE_MASK_VARIATION;
        return var != InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS && var != InputType.TYPE_TEXT_VARIATION_PERSON_NAME;
    }

    @Override
    public void onEmoji(String emoji) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        // Emoji so'zni tugatadi (so'z o'rganiladi, emojining o'zi — yo'q) va ibora zanjirini uzadi
        learnCurrentWord();
        endChain(false);
        ownStart = -1;
        tainted = false;
        autoSpace = false;
        expectJump = true;                 // emoji bir necha belgi (ZWJ ketma-ketligi) — kursor ko'proq siljiydi
        lastKeyTime = SystemClock.uptimeMillis();
        ic.beginBatchEdit();
        logic.typeText(editor, emoji);
        ic.endBatchEdit();
        if (canRememberEmoji()) {
            EmojiRecents r = EmojiRecents.parse(prefs.getString(Settings.EMOJI_RECENT, null));
            r.add(emoji);
            prefs.edit().putString(Settings.EMOJI_RECENT, r.serialize()).apply();
        }
    }

    @Override
    public void onEmojiKey(int code) {
        switch (code) {
            case Layouts.TO_ABC:
                showKeyboard();
                view.setLayout(letters);
                logic.reset();
                updateAutoShift();
                updateSuggestions();
                break;
            case Layouts.SPACE: onKey(SPACE_KEY); break;
            case Layouts.DEL:   onKey(DEL_KEY); break;
        }
    }

    private static boolean isWordChar(String t) {
        if (t == null || t.length() != 1) return false;
        char c = t.charAt(0);
        return Character.isLetter(c) || Suggester.norm(c) == '\'';
    }

    private void handleEnter(InputConnection ic) {
        if (ic == null || editorInfo == null) return;
        int action = editorInfo.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean noAction = (editorInfo.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
                || action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED;
        if (noAction) {
            if ((editorInfo.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0) ic.commitText("\n", 1);
            else sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        } else {
            ic.performEditorAction(action);
        }
    }

    @Override
    public void onLongKey(Layouts.Key key) {
        if (key.code == Layouts.SPACE || key.code == Layouts.GLOBE) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
            return;
        }
        if (key.code == Layouts.CHAR && Layouts.EMOJI_HINT.equals(key.alt)) {   // vergulni bosib turish
            showEmoji();
            return;
        }
        if (key.code == Layouts.CHAR && key.alt != null) {
            autoSpace = false;
            if (isWordChar(key.alt)) onWordCharTyped();
            else if (isSeparator(key.alt)) { learnCurrentWord(); endChain(endsSentence(key.alt)); }
            else { tainted = true; chainOk = false; lastKeyTime = SystemClock.uptimeMillis(); }
            logic.typeText(editor, applyShift(key.alt));
            afterCharTyped();
        }
    }

    @Override
    public void onDeleteRepeat() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        logic.reset();                    // bosib turilganda — oddiy o'chirish
        ownStart = -1;
        chainOk = false;
        autoSpace = false;
        lastKeyTime = SystemClock.uptimeMillis();
        editor.deleteKey();
    }
}
