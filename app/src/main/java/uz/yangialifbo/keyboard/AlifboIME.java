package uz.yangialifbo.keyboard;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Paint;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.util.Locale;

/**
 * Yangi Alifbo klaviaturasi.
 *
 * MAXFIYLIK KAFOLATLARI (kod darajasida):
 *  - Ilovada INTERNET ruxsati yo'q — yozilgan matn telefondan chiqib keta olmaydi.
 *  - Yozilgan matn hech qayerga saqlanmaydi: na faylga, na xotiraga, na lug'atga.
 *  - Kursordan oldin ko'pi bilan 100 belgi o'qiladi (takliflar — Predictor.WINDOW; o'rganish — 64; almashtirish — 1).
 *  - Parol, email, sayt manzili va raqam maydonlarida almashtirish, takliflar va o'rganish o'chadi.
 *  - Bufer (clipboard) o'qilmaydi. Log yozilmaydi.
 *  - Istisno: "Aa" konvertor va Tekşiriş — faqat bosilganda belgilangan yoki butun maydon matni (D-023, D-058); Tekşiriş'da
 *    to'liq matn tahlildan keyin tashlanadi, sessiyada faqat topilgan xato bo'laklar va o'rni.
 */
public final class AlifboIME extends InputMethodService
        implements KeyboardView.Listener, CandidateView.Listener, EmojiView.Listener {

    private KeyboardView view;
    private CandidateView candidates;
    private EmojiView emojiView;
    private LinearLayout container;        // takliflar + klaviatura + emoji paneli
    private FrameLayout root;              // container + ustidagi popup qatlami
    private KeyPopupView popup;
    private volatile EmojiData emojis;     // emoji ro'yxati fonda yuklanadi
    private volatile EmojiData.Filter emojiFilter;   // telefon ko'rsata oladigan emojilar (Android 6+); emoji taklifi ham shunga qaraydi
    private boolean emojiShown;
    // Emoji qidiruvi (1.6.0 F3): yozilayotgan qidiruv so'zi; null — qidiruv yopiq. FAQAT xotirada: ilovaga yuborilmaydi,
    // o'rganilmaydi, saqlanmaydi; maydon yangilanganda/yopilganda tashlanadi. Ochiq paytda tugmalar InputConnection'ga bormaydi.
    private StringBuilder emojiQuery;
    // Qidiruv jadvali (assets/emoji_search_<til>.txt — chastota filtrisiz, takliflar jadvalidan keng); faqat qidiruv ochiq
    // paytda xotirada, fonda yuklanadi. Yuklanguncha — til paketidagi takliflar jadvali (emoji_kw).
    private volatile EmojiKeywords searchKw;
    private String searchKwFile;
    private final Handler main = new Handler(Looper.getMainLooper());
    private static final Layouts.Key SPACE_KEY = new Layouts.Key(Layouts.SPACE, null, null, 1f);
    private static final Layouts.Key DEL_KEY = new Layouts.Key(Layouts.DEL, null, null, 1f);
    // Faol til paketi (lug'at, n-gram, qo'pol so'zlar, tuzatgich) va shu tilning shaxsiy so'z/iboralari — fonda yuklanadi.
    // Xotirada faqat bitta til turadi; til almashganda yangisi yuklanib, eskisi tashlanadi.
    private volatile LanguagePack pack;
    private volatile Lang wantedLang;      // oxirgi so'ralgan til (kech tugagan eski yuklash uni bosib ketmasin)
    private boolean fieldSuggest;          // bu maydonda takliflar mumkinmi (parol/email emas)
    private boolean suggestOn = true;      // sozlama
    private volatile PersonalWords personal;    // foydalanuvchi ko'p yozadigan so'zlar (fonda yuklanadi)
    private volatile PersonalPhrases phrases;   // foydalanuvchi ko'p yozadigan iboralar (fonda yuklanadi)
    private int ownStart = -1;             // joriy so'zni foydalanuvchi klaviaturadan yoza boshlagan kursor joyi (-1 — yo'q)
    private boolean tainted;               // joriy so'zga raqam/belgi aralashdi — o'rganilmaydi
    private int lastPos = -1;              // bizning tahrirlarimizdan keyin kursor qayerda bo'lgan
    private boolean expectJump;            // taklif tanlandi — kursor bir necha belgiga siljiydi
    private int chainGen;                  // zanjir qaysi "avlod"da tuzilgan (tozalashdan keyin eskisi ishlatilmaydi)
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
    private Layouts.Layout uz, uzc, ru, en, letters;     // raqamlar qatori sozlamasiga qarab qayta quriladi
    private boolean cyrToLat;              // "Kirillda yozing — yangi lotinda chiqsin" (Ўзбекча klaviaturasi, sozlama)
    private final Layouts.Layout sym = Layouts.symbols(), sym2 = Layouts.symbols2(), edit = Layouts.edit();
    // Telefon, raqam, sana/vaqt maydonlari — katta raqamlar paneli
    private final Layouts.Layout phonePad = Layouts.numpad(Layouts.PAD_PHONE), numberPad = Layouts.numpad(Layouts.PAD_NUMBER),
                                 datePad = Layouts.numpad(Layouts.PAD_DATE);
    private boolean tutuq = true;         // ' → ʼ (sozlama)
    // ⌫ dan surish: boshlanishdagi kursor (-1 — surish yo'q) va kursordan oldingi matn (faqat xotirada, surish tugaguncha)
    private int swipeEnd = -1;
    private CharSequence swipeText;
    private boolean numberRow;
    private boolean selectMode;           // tahrirlash panelida strelkalar matnni belgilaydi

    private SharedPreferences prefs;
    private EditorInfo editorInfo;
    private boolean sensitiveField;       // parol maydoni
    // Aqlli tegish (1.5.0 F2): sozlama + maydon (parol/texnik/inkognito — o'chiq); harf ehtimollari buferi
    private boolean touchOn;
    private float[] touchBuf;
    // Prior hisoblangan paket va so'z oxiri (≤ 4 harf, faqat xotirada) — onKey'da darhol yangilash uchun (tez ikki barmoqli
    // yozishda onUpdateSelection kechikadi). null — dekoder o'chiq.
    private LanguagePack touchPack;
    private String touchPrefix;
    private boolean autoCaps = true;
    private int selStart, selEnd;
    private long lastShiftTap;
    private boolean shiftHeld;
    private boolean fieldConvert;         // maydon turi va sozlama almashtirishga ruxsat beradimi
    private boolean convertTool;          // "Aa" konvertor shu maydonda ishlaydimi (parol/email/URL/raqam emas)
    // "Aa" dan keyingi ⌫ — asl matn qaytadi. Faqat xotirada, keyingi tugmagacha (hech qayerga yozilmaydi).
    private String convOrig;
    private int convStart, convEnd, convCursor, convOrigCursor;
    // Tekşiriş (2.0 F1, D-057/D-058): sessiyada faqat topilgan xato bo'laklar, o'rni va takliflar (≤ 200) — xotirada, sessiya
    // tugaguncha (✕, boshqa tugma, maydon almashishi, klaviatura yopilishi). To'liq matn faqat fon tahlili davomida, keyin tashlanadi.
    private ProofSession proof;
    private int proofBase;                 // tekshirilgan bo'lakning maydondagi boshi
    private volatile int proofGen;         // fon tahlili avlodi: bekor qilinsa / maydon almashsa — kech kelgan natija tashlanadi
    private boolean proofRunning, proofCut, proofUndo, proofAlts;
    private int proofSelS = -1, proofSelE = -1;   // biz belgilagan oraliq (onUpdateSelection solishtiradi)
    private long proofEditTime;            // oxirgi o'z tahririmiz vaqti (oraliq onUpdateSelection'lar sessiyani yopmasin)
    private int[] choiceModes;             // ochiq "Aa" tanlovining yo'nalishlari (CONVERT_MODES yoki CONVERT_MODES_ALL)
    // Söz ustida tuzatiş (1.7.0 F3, WordAtCursor): kursor so'z ichida — takliflar butun so'z uchun. Kursordan keyin ≤ 32 belgi,
    // faqat xotirada, keyingi yangilanishgacha (D-049). afterEmpty — matn oxirida yozilmoqda, kursordan keyingi matn qayta o'qilmaydi.
    private WordAtCursor rec;
    private boolean afterEmpty;
    // Noto'g'ri joylashuvda yozilgan so'z (1.6.0 F2, LayoutSwap): boshqa yozuvdagi yoqilgan tillarning kichik so'z to'plami
    // (Lang.ALL indeksi; faqat joriy tildan boshqa yozuvdagilari — to'liq paket emas, D-026). Ko'rsatilgan taklif va
    // "bu sessiyada ko'rsatma" ro'yxati — faqat xotirada, hech qayerga yozilmaydi.
    private volatile LayoutSwap.Words[] swapWords = new LayoutSwap.Words[Lang.ALL.length];
    private String swapNeed = "";         // qaysi tillar yuklangan/yuklanmoqda ("uzc,ru,")
    private Lang swapFor;                 // shu faol til uchun
    private String swapShown, swapTyped;  // ko'rsatilgan taklif va almashtiriladigan so'z
    private Lang swapTarget;
    private boolean swapAfterSpace;
    private final java.util.Set<String> swapMuted = new java.util.HashSet<>();
    // Tinish va imlo maslahati (1.8.0 F2, PunctHints): ko'rsatilgan maslahat va sessiyada o'chirilgan turlar — faqat xotirada
    private PunctHints.Hint punctShown;
    private int punctMuted;
    // Surib yoziş (2.0 F2, beta): oxirgi surilgan so'z (ko'rinishi, oldidagi avto bo'sh joy, oxiri) va muqobillar — faqat xotirada,
    // kursor so'z oxiridan ketguncha (⌫ — butun so'z o'chadi, taklif — almashadi). Iz nuqtalari bu yerga kelmaydi (decode — darhol).
    private boolean gestureOn;
    private String gestureWord, gestureLead, gestureTop;
    private int gestureEnd = -1;
    private String[] gestureAlts;
    private volatile LanguagePack gesturePack;   // lug'at shu paketdan qurilgan / qurilmoqda

    /** Inglizcha klaviaturada almashtirish o'chadi (show, check to'g'ri yoziladi). */
    /** sh → ş almashtirish faqat o'zbek lotin klaviaturasida (rus, ingliz, kirillda — yo'q). */
    private void applyConvert() { logic.convert = fieldConvert && letters == uz; }

    /** Kirill → lotin rejimi shu maydonda ishlaydimi (parol/email/URL/raqam maydonlarida — yo'q, matn kirillda qoladi). */
    private boolean cyrLatinActive() { return cyrToLat && letters == uzc && fieldConvert; }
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
        numberRow = prefs.getBoolean(Settings.NUMBER_ROW, true);
        cyrToLat = prefs.getBoolean(Settings.CYR_TO_LAT, false);
        buildLetters();
        letters = nextLetters(true);       // sozlamada o'chirilgan til bekorga yuklanmasin
        // Shaxsiy so'zlar: ilovaning yopiq "no_backup" papkasida — zaxiraga ham, boshqa telefonga ham ko'chmaydi
        // Kalit Android Keystore'da — fayllar shifrlangan holda saqlanadi. Shifrni ochish asosiy oqimni sekinlashtirmasligi uchun — fonda.
        loadLanguage(currentLang());
        new Thread(new Runnable() {
            @Override public void run() { loadEmojis(); }
        }, "emoji").start();
    }

    /**
     * Joriy harflar sahifasining tili (uz, uzc, ru, en). Kirill → lotin rejimida maydonga lotin matn tushadi —
     * takliflar va o'rganish o'zbek lotin paketidan.
     */
    private Lang currentLang() {
        // Rejim shu maydonda haqiqatan ishlasagina (almashtirish yoqiq): aks holda maydonga kirill tushadi —
        // kirill so'z lotin fayliga o'rganilmasin va kirill qo'pol so'zlar filtridan o'tib ketmasin
        if (cyrLatinActive()) return Lang.UZ;
        Lang l = Lang.byId(letters.id);
        return l == null ? Lang.UZ : l;
    }

    /** Lug'at ilova ichidan (assets) o'qiladi — tarmoq yo'q. */
    private final LanguagePack.Opener assetOpener = new LanguagePack.Opener() {
        @Override public java.io.InputStream open(String name) throws java.io.IOException { return getAssets().open(name); }
    };

    /**
     * Til paketini va shu tilning shaxsiy so'zlarini fonda yuklaydi (UI qotmaydi). Yuklanguncha takliflar yo'q,
     * o'rganish ham yo'q (filtr yuklanmagan). Eski tilning shaxsiy fayllari saqlanadi, paketi xotiradan tashlanadi.
     */
    private void loadLanguage(final Lang lang) {
        if (lang == wantedLang) return;          // allaqachon yuklangan yoki yuklanmoqda
        wantedLang = lang;
        LanguagePack cur = pack;
        if (cur != null && cur.lang == lang) return;   // uz → ru → (ru yuklanmasdan) uz: paket joyida, qayta yuklanmaydi
        if (personal != null) personal.save();
        if (phrases != null) phrases.save();
        pack = null;                             // eski paket darhol bo'shaydi — xotirada bir vaqtda ikkita paket turmasin
        // Shaxsiy so'zlar: ilovaning yopiq "no_backup" papkasida — zaxiraga ham, boshqa telefonga ham ko'chmaydi
        // Kalit Android Keystore'da — fayllar shifrlangan holda saqlanadi. Shifrni ochish asosiy oqimni sekinlashtirmasligi uchun — fonda.
        final java.io.File dir = getNoBackupFilesDir();
        new Thread(new Runnable() {
            @Override public void run() {
                SecureFile.Codec codec = KeystoreCodec.get();
                final PersonalWords pw = PersonalWords.get(dir, codec, lang.personalSuffix);
                final PersonalPhrases ph = PersonalPhrases.get(dir, codec, lang.personalSuffix);
                // Imlo tekshiruvi xizmati bilan umumiy ombor: shu tilning yengil paketi bo'lsa — tashlanadi (D-033)
                final LanguagePack p = PackStore.INSTANCE.full(lang, assetOpener);
                // Tekshiruv va uchala almashtirish — asosiy oqimda, loadLanguage bilan bir oqimda (bir-biriga aralashmaydi)
                main.post(new Runnable() {
                    @Override public void run() {
                        if (wantedLang != lang) return;  // foydalanuvchi bu orada boshqa tilga o'tdi
                        personal = pw;
                        phrases = ph;
                        pack = p;
                        if (view != null) { gestureLexicon(); updateSuggestions(); }
                    }
                });
            }
        }, "til-" + lang.id).start();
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
        emojiFilter = filter;              // emojis dan oldin: emojis != null bo'lsa filtr ham tayyor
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
        popup = new KeyPopupView(this);
        view.setPopup(popup);
        view.setNumberRow(numberRow);
        view.setOneHand(prefs.getInt(Settings.ONE_HAND, KeyboardView.HAND_OFF));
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
        // Popup qatlami hamma narsaning ustida: bosilgan harf takliflar qatori ustiga ham chiqa oladi
        root = new FrameLayout(this);
        root.addView(container, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        root.addView(popup, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        applyTheme();
        // Android 15+: navigatsiya paneli ostida qolmasligi uchun (pastda, gorizontal holatda — yonda ham)
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int[] pad = barInsets(insets);
                v.setPadding(pad[0], 0, pad[1], pad[2]);
                return insets;
            }
        });
        return root;
    }

    /**
     * Klaviatura chetidan qoldiriladigan joy {chap, o'ng, past}: navigatsiya paneli va ekran kesigi.
     * Panel hozir yashirin bo'lsa ham uning joyi qoldiriladi (API 30+, tizim IME oynasi uchun xuddi shunday —
     * setFitInsetsIgnoringVisibility): to'liq ekranli ilovada (video, o'yin, brauzer) panel yashirin, lekin klaviatura
     * ochilganda chiqib keladi va pastki qatorni (böşliq, vergul, nuqta) yopib qo'yardi. Android 15 dan oldin oyna
     * panel ustida tugaydi — bu qiymatlar 0. API 30 metodlari reflection bilan: build-apk.sh android-23 jar bilan.
     */
    @SuppressWarnings("deprecation")
    private static int[] barInsets(WindowInsets insets) {
        int[] pad = {insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom()};
        if (Build.VERSION.SDK_INT < 30) return pad;
        try {
            Class<?> type = Class.forName("android.view.WindowInsets$Type");
            int nav = (Integer) type.getMethod("navigationBars").invoke(null);
            int cutout = (Integer) type.getMethod("displayCutout").invoke(null);
            Object bars = WindowInsets.class.getMethod("getInsetsIgnoringVisibility", int.class).invoke(insets, nav | cutout);
            Class<?> c = bars.getClass();
            pad[0] = Math.max(pad[0], c.getField("left").getInt(bars));
            pad[1] = Math.max(pad[1], c.getField("right").getInt(bars));
            pad[2] = Math.max(pad[2], c.getField("bottom").getInt(bars));
        } catch (Exception ignored) {
            // eski hisob qoladi (faqat ko'rinib turgan panel)
        }
        return pad;
    }

    /** View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR (API 26) — android-23 jar'da yo'q */
    private static final int LIGHT_NAV_FLAG = 0x10;
    /** WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS (API 30) */
    private static final int APPEARANCE_LIGHT_NAV = 0x10;

    /** Uch til klaviaturasi (raqamlar qatori bilan yoki usiz); tanlangan til saqlanadi. */
    private void buildLetters() {
        String cur = letters != null ? letters.id : prefs.getString(Settings.LAYOUT, "uz");
        uz = Layouts.uzbek(numberRow);
        uzc = Layouts.uzbekCyrillic(numberRow);
        ru = Layouts.russian(numberRow);
        en = Layouts.english(numberRow);
        letters = layoutFor(cur);
    }

    private Layouts.Layout layoutFor(String id) {
        return "uzc".equals(id) ? uzc : "ru".equals(id) ? ru : "en".equals(id) ? en : uz;
    }

    /** 🌐 aylanishi: Özbekça → Ўзбекча → Русский → English, faqat sozlamada yoqilgan tillar. */
    private Layouts.Layout nextLetters(boolean stay) {
        java.util.Set<String> on = Settings.enabledLangs(prefs);
        int cur = 0;
        for (int i = 0; i < Lang.ALL.length; i++) if (Lang.ALL[i].id.equals(letters.id)) cur = i;
        for (int k = stay ? 0 : 1; k <= Lang.ALL.length; k++) {
            Lang l = Lang.ALL[(cur + k) % Lang.ALL.length];
            if (on.contains(l.id)) return layoutFor(l.id);
        }
        return letters;
    }

    /** Material You ranglari tizimdan (Android 12+): system_accent1_600 va h.k. */
    private final Theme.ToneSource tones = new Theme.ToneSource() {
        @Override public int tone(String palette, int tone) {
            android.content.res.Resources r = getResources();
            int id = r.getIdentifier("system_" + palette + "_" + tone, "color", "android");
            return id == 0 ? 0xFF808080 : r.getColor(id);
        }
    };

    /** Mavzu sozlamasi va tizim rejimi (kunduzgi/tungi) bo'yicha ranglar — har maydon ochilganda qayta o'qiladi. */
    private void applyTheme() {
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        String id = prefs.getString(Settings.THEME, Theme.AUTO);
        Theme t = Theme.DYNAMIC.equals(id) && Build.VERSION.SDK_INT >= 31 ? Theme.dynamic(night, tones) : Theme.preset(id, night);
        view.setTheme(t);
        candidates.setTheme(t);
        popup.setTheme(t);
        root.setBackgroundColor(t.bg);
        if (emojiShown) emojiView.applyTheme(view);
        styleNavigationBar(t);
    }

    /**
     * Telefonning pastki navigatsiya paneli (◁ ○ □) klaviatura fonida, belgilari ko'rinadigan bo'lsin.
     * Android 15+ da klaviatura panel ostiga cho'ziladi (padding — barInsets); tizimning kulrang
     * "kontrast pardasi" o'chiriladi. Android 8 dan oldin belgilar doim oq — ochiq fonda panel qora qoladi.
     * API 29/30 metodlari reflection bilan: build-apk.sh android-23 jar bilan kompilyatsiya qiladi.
     */
    private void styleNavigationBar(Theme theme) {
        android.app.Dialog dialog = getWindow();
        Window w = dialog == null ? null : dialog.getWindow();
        if (w == null) return;
        int sdk = Build.VERSION.SDK_INT;
        boolean light = theme.light;
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setNavigationBarColor(light && sdk < 26 ? 0xFF000000 : theme.bg);
        if (sdk >= 26 && sdk < 30) {
            View decor = w.getDecorView();
            int f = decor.getSystemUiVisibility();
            decor.setSystemUiVisibility(light ? f | LIGHT_NAV_FLAG : f & ~LIGHT_NAV_FLAG);
        }
        try {
            if (sdk >= 29)
                Window.class.getMethod("setNavigationBarContrastEnforced", boolean.class).invoke(w, false);
            if (sdk >= 30) {
                Object controller = Window.class.getMethod("getInsetsController").invoke(w);
                if (controller != null)
                    Class.forName("android.view.WindowInsetsController")
                         .getMethod("setSystemBarsAppearance", int.class, int.class)
                         .invoke(controller, light ? APPEARANCE_LIGHT_NAV : 0, APPEARANCE_LIGHT_NAV);
            }
        } catch (Exception ignored) {
            // ko'rinish masalasi — ishlamasa klaviatura baribir ishlayveradi
        }
    }

    @Override
    public boolean onEvaluateFullscreenMode() { return false; }

    /**
     * Klaviatura doim ko'rinsin (D-063). Tizimning odatiy qoidasi: qurilmada jismoniy klaviatura bor deb hisoblansa
     * (Bluetooth/USB klaviatura, ba'zi telefon/planshetlar, emulyator — "AT Translated Set 2") va "Jismoniy klaviatura
     * bilan ko'rsatish" sozlamasi o'chiq bo'lsa, ekran klaviaturasi umuman chiqmaydi — foydalanuvchi maydonni bosadi,
     * hech narsa bo'lmaydi. Gboard ham shunday holatda chiqadi. Kerak bo'lmasa — "orqaga" bilan yopiladi.
     */
    @Override
    public boolean onEvaluateInputViewShown() {
        super.onEvaluateInputViewShown();   // tizim sozlamasi kuzatuvchisini ishga tushiradi
        return true;
    }

    // ---------- maydon turi (qoidalar — Fields, test qilinadi) ----------
    static boolean isPasswordField(EditorInfo ei) { return Fields.password(ei.inputType); }

    /** Email, sayt manzili, filtr, matn bo'lmagan maydon — takliflar va o'rganish yo'q. */
    static boolean isTechnicalField(EditorInfo ei) { return Fields.technical(ei.inputType); }

    @Override
    public void onStartInputView(EditorInfo ei, boolean restarting) {
        super.onStartInputView(ei, restarting);
        if (view == null) return;
        root.requestApplyInsets();   // boshqa ilovada panel holati boshqa bo'lishi mumkin — chetlar qayta hisoblansin
        editorInfo = ei;
        selStart = ei.initialSelStart;
        selEnd = ei.initialSelEnd;
        sensitiveField = isPasswordField(ei);
        // Bosib turib o'chirilgan tinish maslahati — maydon qayta ulanganda (Telegram yuborgandan keyin, restarting) saqlanadi
        if (!restarting) punctMuted = 0;
        punctShown = null;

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
        rec = null; afterEmpty = false;
        // Ism va turi berilmagan maydonlarda ham almashtirish yoqiq (Şahzod) — o'rganish esa u yerda o'chiq (learnField)
        convertTool = Fields.convertAllowed(ei.inputType);
        fieldConvert = prefs.getBoolean(Settings.AUTO_CONVERT, true) && convertTool;
        convOrig = null;
        endProof(false);                   // yangi maydon — Tekşiriş masalalari tashlanadi
        tutuq = prefs.getBoolean(Settings.TUTUQ, true);
        logic.tutuq = tutuq;
        swipeEnd = -1;
        swipeText = null;
        candidates.setHint(null);
        candidates.setChoices(null);
        emojiQuery = null;                 // yangi maydon — qidiruv so'zi tashlanadi
        dropSearchKw();
        candidates.setEmojiSearch(null, null);
        applyConvert();
        autoCaps = prefs.getBoolean(Settings.AUTO_CAPS, true);
        view.setHaptics(prefs.getBoolean(Settings.HAPTICS, true));
        // Oson yoziş (1.9.0 F2): uzoq bosish ("Avto" — tizim "Touch & hold delay"), sakrash filtri (parol/texnik maydonda yo'q), ovoz
        view.setLongPress(TapFilter.longPressMs(prefs.getInt(Settings.LONG_PRESS, TapFilter.LONG_AUTO), android.view.ViewConfiguration.getLongPressTimeout()));
        candidates.setLongPress(view.longPressMs());
        view.setTapFilter(prefs.getBoolean(Settings.TAP_FILTER, false) && !sensitiveField && !isTechnicalField(ei));
        view.setSound(prefs.getBoolean(Settings.KEY_SOUND, false));
        view.setSpaceCursor(prefs.getBoolean(Settings.SPACE_CURSOR, true));
        view.setSpaceGlobe(Settings.enabledLangs(prefs).size() > 1);
        view.setPassword(sensitiveField);
        // Parol harflari kattalashib ko'rinmasin (yonidagi odam yoki ekran yozuvi)
        view.setPreview(prefs.getBoolean(Settings.KEY_PREVIEW, true) && !sensitiveField);
        candidates.setHaptics(prefs.getBoolean(Settings.HAPTICS, true));
        boolean nr = prefs.getBoolean(Settings.NUMBER_ROW, true), rebuilt = nr != numberRow;
        if (rebuilt) { numberRow = nr; buildLetters(); applyConvert(); }
        // Sozlamada til o'chirilgan bo'lsa — keyingi yoqilganiga; rejim o'zgargan bo'lsa — kerakli paket
        Layouts.Layout allowed = nextLetters(true);
        if (allowed != letters) {
            letters = allowed;
            rebuilt = true;
            applyConvert();
            prefs.edit().putString(Settings.LAYOUT, letters.id).apply();
        }
        cyrToLat = prefs.getBoolean(Settings.CYR_TO_LAT, false);
        loadLanguage(currentLang());
        loadSwapWords();
        startGesture();
        view.setNumberRow(numberRow);
        int ks = prefs.getInt(Settings.KEY_SIZE, KeySize.DEFAULT);   // klaviatura o'lchami — ekranga qarab cheklanadi
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        view.setKeySize(KeySize.effectiveScale(ks, dm.heightPixels / dm.density, getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE, numberRow), KeySize.labelScale(ks), KeySize.bold(ks), KeySize.cornerHints(ks));
        view.setOneHand(prefs.getInt(Settings.ONE_HAND, KeyboardView.HAND_OFF));
        // Aqlli tegish: parol, email/URL/raqam, "takliflarsiz" va inkognito maydonlarida — oddiy eng yaqin tugma.
        // Siljish faqat o'rganiladigan maydonda (learnField) va faqat xotirada; yangi maydon yoki parolda — tozalanadi.
        touchOn = prefs.getBoolean(Settings.TOUCH_MODEL, true) && fieldSuggest && !incognito;
        view.setTouch(touchOn, learnField && prefs.getBoolean(Settings.LEARN, true));
        if (!restarting || sensitiveField) view.resetTouch();
        selectMode = false;
        view.setSelectMode(false);
        applyTheme();

        int cls = ei.inputType & InputType.TYPE_MASK_CLASS;
        boolean numeric = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE
                       || cls == InputType.TYPE_CLASS_DATETIME;
        // Ilova maydonni qayta ishga tushirsa (chatda "Yuborish"dan keyin) — joriy sahifa va Caps saqlanadi
        boolean keepState = restarting && cls == lastInputClass && !rebuilt;
        lastInputClass = cls;
        if (!keepState) {
            showKeyboard();
            view.setLayout(!numeric ? letters : cls == InputType.TYPE_CLASS_PHONE ? phonePad
                    : cls == InputType.TYPE_CLASS_DATETIME ? datePad : numberPad);
            view.setShift(KeyboardView.SHIFT_OFF);
        }
        shiftHeld = false;
        updateToolbar();
        updateEnterLabel();
        updateSpaceLabel();
        updateAutoShift();
        updateSuggestions();
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        convOrig = null;
        endProof(false);                   // klaviatura yopildi — Tekşiriş masalalari xotiradan tashlanadi (D-058)
        emojiQuery = null;                 // qidiruv so'zi — faqat xotirada, klaviatura yopilganda tozalanadi
        dropSearchKw();
        if (candidates != null) candidates.setEmojiSearch(null, null);
        logic.reset();
        if (view != null) view.cancelPress();
        swipeEnd = -1;
        swipeText = null;
        numAmount = null;
        numLang = null;
        rec = null; afterEmpty = false;
        swapMuted.clear(); swapShown = null;
        punctShown = null;                 // tinish maslahati (yozilgan bo'lak) xotirada qolmasin
        gestureWord = null; gestureAlts = null;
        // Ehtimoliy tegish: kutilayotgan bosishlar va so'z boshi tashlanadi (qator yig'indisi — faqat sonlar, keyingi maydonda tozalanadi)
        touchPrefix = null;
        if (view != null) view.touchWordStart();
        if (candidates != null) {
            candidates.setSuggestions(NONE); candidates.setHint(null); candidates.setChoices(null); candidates.setNumber(null, null);
        }
        if (personal != null) personal.save();
        if (phrases != null) phrases.save();
    }

    @Override
    public void onFinishInput() {
        super.onFinishInput();
        endProof(false);                   // maydon almashdi — Tekşiriş tashlanadi
    }

    @Override
    public void onWindowHidden() {
        super.onWindowHidden();
        endProof(false);
    }

    @Override
    public void onDestroy() {
        if (personal != null) personal.save();
        if (phrases != null) phrases.save();
        pack = null;
        PackStore.INSTANCE.dropFull();     // boshqa klaviatura tanlandi — imlo tekshiruvi kerak bo'lsa yengil paket oladi
        super.onDestroy();
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd,
                                  int candStart, int candEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candStart, candEnd);
        selStart = newSelStart;
        selEnd = newSelEnd;
        long now = SystemClock.uptimeMillis();
        // Tekşiriş: foydalanuvchi boshqa joyga bosdi (bizning belgilashimiz emas) — sessiya tugaydi; tahlil paytida — bekor
        if ((proof != null && (newSelStart != proofSelS || newSelEnd != proofSelE) && now - proofEditTime > PROOF_EDIT_MS)
                || (proofRunning && (newSelStart != oldSelStart || newSelEnd != oldSelEnd))) endProof(false);
        logic.onSelectionChanged(now, newSelStart, newSelEnd);
        // Klaviaturadan bosilmagan o'zgarish (kursor ko'chdi, ilova matn qo'ydi) — joriy so'z endi "bizniki" emas
        // Bizning tahririmizmi? Yaqinda tugma bosilgan va kursor kutilgan joy atrofida (±bir necha belgi).
        boolean own = now - lastKeyTime <= 400 && newSelStart == newSelEnd
                && (expectJump || lastPos < 0 || (newSelEnd >= lastPos - 2 && newSelEnd <= lastPos + 4));
        if (own) expectJump = false;
        else { ownStart = -1; tainted = false; chainOk = false; autoSpace = false; afterEmpty = false; }   // kursor ko'chdi / ilova matn qo'ydi
        lastPos = newSelEnd;
        updateSuggestions();
    }

    /**
     * Faol til paketi joriy tilniki va yuklangan bo'lsa — u, aks holda null (til almashib, hali yuklanmoqda).
     * Shaxsiy so'z/iboralar ham shu tilniki bo'lishi shart: fon oqimi ularni paketdan oldin yozadi — oraliqda
     * bir tilning so'zi boshqa tilning fayliga tushmasin.
     */
    private LanguagePack activePack() {
        LanguagePack p = pack;
        PersonalWords pw = personal;
        PersonalPhrases ph = phrases;
        if (p == null || p.lang != currentLang() || wantedLang != p.lang) return null;
        if (pw == null || ph == null || !pw.suffix.equals(p.lang.personalSuffix) || !ph.suffix.equals(p.lang.personalSuffix)) return null;
        return p;
    }

    // ---------- so'z takliflari (faol til paketi bo'yicha) ----------
    private void updateSuggestions() {
        if (candidates == null) return;
        swapShown = null;                  // eski "noto'g'ri joylashuv" taklifi erta qaytishda ham qolib ketmasin
        punctShown = null;                 // tinish maslahati ham
        rec = null;                        // söz ustida tuzatiş holati ham (F3)
        if (emojiQuery != null) { refreshEmojiSearch(); return; }   // qidiruvda maydon matni o'qilmaydi, takliflar yo'q
        if (proof != null) { candidates.setSuggestions(NONE); return; }   // Tekşiriş qatori ochiq — takliflar yozilmaydi
        if (gestureWord != null) {         // surilgan so'z oxirida — uning muqobillari; kursor ketdi — holat tashlanadi
            if (selStart == selEnd && selEnd == gestureEnd) {
                view.setTouchPrior(null, null);
                touchPack = null;
                candidates.setSuggestions(gestureAlts, null);    // muqobillar — yozilganning tuzatishi emas, belgisiz
                return;
            }
            gestureWord = null; gestureAlts = null;
        }
        view.setTouchPrior(null, null);
        touchPack = null;
        if (showNumberWords()) return;
        LanguagePack lp = activePack();
        InputConnection ic = getCurrentInputConnection();
        // Aqlli tegish: keyingi harf ehtimoli — statik harf modelidan, joriy so'zning oxirgi ≤ 4 harfi bo'yicha (o'rganilmaydi)
        boolean touch = touchOn && lp != null && lp.letters != null && ic != null && selStart == selEnd
                && view.getKeyboardLayout() == letters && lp.lang.id.equals(letters.id);
        // Qo'pol so'zlar filtri yuklanmagan tilda takliflar ham yo'q (filtrsiz taklif ko'rsatilmaydi)
        if (!suggestOn || !fieldSuggest || lp == null || !lp.usable() || lp.block == null || ic == null || selStart != selEnd
                || view.getKeyboardLayout() != letters) {
            if (touch)          // takliflar o'chiq — faqat 5 belgi o'qiladi
                touchFor(lp, Predictor.context(ic.getTextBeforeCursor(LetterModel.ORDER + 1, 0)).prefix);
            candidates.setSuggestions(NONE);
            return;
        }
        // Kursordan oldingi joriy so'z va undan oldingi 2 ta so'z kerak — 100 belgidan ortiq o'qilmaydi
        CharSequence before = ic.getTextBeforeCursor(Predictor.WINDOW, 0);
        Predictor.Context c = Predictor.context(before);
        if (touch) touchFor(lp, c.prefix);          // aqlli tegish — hamon chap bo'lak bo'yicha
        // Söz ustida tuzatiş: kursordan keyin ≤ 32 belgi — faqat o'rganiladigan maydonda (parol/ism/manzil/inkognito emas,
        // o'qishdan oldin tekshiriladi) va matn oxirida yozilmayotganda (afterEmpty)
        boolean afterOk = afterEmpty;      // tinish maslahati uchun: kursordan keyin matn yo'q yoki harf/raqam emas
        if (!afterEmpty && learnField && !sensitiveField) {
            CharSequence after = ic.getTextAfterCursor(WordAtCursor.AFTER_WINDOW, 0);
            if (after != null && after.length() == 0) afterEmpty = true;
            else rec = WordAtCursor.find(before, after);
            // ≥ 32 harfli yopishgan so'z — WordAtCursor null beradi; o'sha o'qishdan (yangi o'qish yo'q) keyingi belgi tekshiriladi;
            // apostrof ham so'z davomi (lekin|'xxxx — o'zbekcha tutuq/ö ğ, harf kabi)
            afterOk = afterEmpty || (after != null && after.length() > 0 && !Character.isLetterOrDigit(after.charAt(0))
                    && !Engine.isApostrophe(after.charAt(0)));
        }
        boolean inside = rec != null && rec.inside();
        if (inside) c = Predictor.context(rec.contextText(before));
        // Verguldan keyin (kontekst yo'q) ham — Predictor gap boshi ro'yxatini beradi
        boolean personalOn = prefs.getBoolean(Settings.LEARN, true) && !incognito;
        predictor.use(lp);
        predictor.words = personal;
        predictor.phrases = (personalOn && prefs.getBoolean(Settings.LEARN_PHRASES, true)) ? phrases : null;
        predictor.blockRude = blockRude;
        predictor.usePersonal = personalOn;
        predictor.correct = prefs.getBoolean(Settings.CORRECT, true);
        predictor.tutuq = tutuq;
        String[] s = predictor.predict(c, 3, view.getShift() != KeyboardView.SHIFT_OFF);
        // Emoji taklifi — 3-o'rin (o'ng): so'z kalitga aynan mos kelsa. Emoji ro'yxati yuklanmagan bo'lsa — yo'q (filtr noma'lum)
        predictor.emojiKw = emojis != null ? lp.emojiKw : null;
        predictor.emojiFilter = emojiFilter;
        predictor.emojiRecents = predictor.emojiKw == null ? null : java.util.Arrays.asList(recentEmojis());
        String e = inside ? null : predictor.emojiFor(c);   // emoji va swap so'z kursor oxirida deb hisoblaydi
        if (e != null) {
            if (s.length < 3) s = java.util.Arrays.copyOf(s, 3);   // bo'sh o'rinlar null — CandidateView chizmaydi
            s[2] = e;
        }
        if (!inside) s = swapSuggestion(lp, c, s, e != null);
        if (!inside && swapShown == null) s = punctSuggestion(lp, before, s, e != null, afterOk);
        // 1.9.0 F3: taklifdagi o'zgargan harflar (togri → töğri: ö, ğ) — yangi o'qish yo'q, faqat chizish uchun. Prefiks bo'sh
        // (keyingi so'z) — faqat swap/CrossLang sloti (swapTyped bilan); emoji va tinish maslahati — belgisiz
        String typed = inside ? rec.word() : c.prefix;
        int[][] marks = new int[s.length][];
        for (int i = 0; i < s.length; i++) {
            if (s[i] == null || (e != null && s[i].equals(e)) || (punctShown != null && s[i].equals(punctShown.shown))) continue;
            if (swapShown != null && s[i].equals(swapShown)) marks[i] = DiffMarks.marks(swapTyped, s[i], lp.lang);
            else if (!typed.isEmpty()) marks[i] = DiffMarks.marks(typed, s[i], lp.lang);
        }
        candidates.setSuggestions(s, marks);
    }

    // ---------- noto'g'ri joylashuvda yozilgan so'z (LayoutSwap, 1.6.0 F2) ----------
    /**
     * Joriy tildan boshqa yozuvdagi yoqilgan tillarning so'z to'plami (uz faol: ru, uzc; ru faol: uz, en) — fonda, faqat kerakli
     * tillar; keraksizi darhol bo'shatiladi. Kamida ikki xil yozuvdagi til yoqilmagan bo'lsa — hech narsa yuklanmaydi.
     * 1.8.0 F1 (CrossLang): en faol — uz to'plami ham (en rejimida yozilgan o'zbekcha so'z), ru faol — uzc ham.
     */
    private void loadSwapWords() {
        final Lang cur = currentLang();
        swapFor = cur;
        java.util.Set<String> on = Settings.enabledLangs(prefs);
        final boolean[] need = new boolean[Lang.ALL.length];
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < Lang.ALL.length; i++) {
            Lang l = Lang.ALL[i];
            if (on.contains(l.id) && (LayoutSwap.crossScript(cur, l) || CrossLang.pair(cur, l))) { need[i] = true; key.append(l.id).append(','); }
        }
        final String want = key.toString();
        if (want.equals(swapNeed)) return;
        swapNeed = want;
        final LayoutSwap.Words[] have = swapWords.clone();
        for (int i = 0; i < have.length; i++) if (!need[i]) have[i] = null;
        swapWords = have;
        if (want.isEmpty()) return;
        new Thread(new Runnable() {
            @Override public void run() {
                final LayoutSwap.Words[] got = have.clone();
                for (int i = 0; i < got.length; i++) {
                    if (!need[i] || got[i] != null) continue;
                    try (java.io.InputStream in = getAssets().open("swap_" + Lang.ALL[i].id + ".txt")) {
                        got[i] = LayoutSwap.Words.load(in);
                    } catch (Exception ignored) {
                        // fayl yo'q — shu til uchun taklif bo'lmaydi
                    }
                }
                main.post(new Runnable() {
                    @Override public void run() {
                        if (!want.equals(swapNeed)) return;    // bu orada til yoki sozlama o'zgardi
                        swapWords = got;
                        if (view != null) updateSuggestions();
                    }
                });
            }
        }, "almaş").start();
    }

    /**
     * Joriy so'z (yoki bitta bo'sh joydan oldingi so'z) faol tilda "o'lik", lekin xuddi shu tugmalar boshqa yozuvdagi yoqilgan
     * tilda tez-tez so'z bo'lsa (ghbdtn → привет) — o'rtadagi taklif o'sha so'z, qolganlari suriladi (emoji 3-o'rinda qoladi).
     * Faqat taklif (D-013). Yangi o'qish yo'q — o'sha 100 belgilik kontekst; parol/texnik/inkognito maydonda va "Kirillda
     * yozing — lotinda chiqsin" rejimida (D-027) ishlamaydi; hech narsa saqlanmaydi va o'rganilmaydi.
     */
    private String[] swapSuggestion(LanguagePack lp, Predictor.Context c, String[] s, boolean emoji) {
        swapShown = null;
        if (lp == null || !suggestOn || !fieldSuggest || sensitiveField || incognito || cyrLatinActive() || !lp.usable()
                || view.getKeyboardLayout() != letters) return s;
        if (lp.lang != swapFor) loadSwapWords();         // til almashdi (böşliqni bosib turish) — kerakli to'plamlar
        final boolean after = c.prefix.isEmpty();
        String typed = after ? (c.oneSpaceAfterPrev ? c.prev1 : null) : c.prefix;
        if (typed == null || typed.isEmpty() || NgramModel.START.equals(typed) || swapMuted.contains(PersonalWords.key(typed)))
            return s;
        final Suggester dict = lp.dict;
        final PersonalWords pw = personal;
        // Faol tilda ma'lum: lug'atda yoki foydalanuvchi ≥ 2 marta yozgan; so'z tugagach davomi endi ahamiyatsiz
        LayoutSwap.Known known = new LayoutSwap.Known() {
            @Override public boolean known(String k) { return dict.contains(k) || (pw != null && pw.count(k) >= 2); }
            @Override public boolean hasContinuation(String k) { return !after && dict.hasContinuation(k, 0); }
        };
        LayoutSwap.Words[] ws = swapWords;
        for (int i = 0; i < Lang.ALL.length; i++) {
            Lang t = Lang.ALL[i];
            if (ws[i] == null || !LayoutSwap.crossScript(lp.lang, t)) continue;
            if (t == Lang.UZ_CYRL && cyrToLat && fieldConvert) continue;   // Ўзбекча klaviaturasi bu yerda lotin yozadi
            String r = LayoutSwap.decide(typed, lp.lang, t, ws[i], known);
            if (r != null) return swapOut(r, t, typed, after, s, emoji);
        }
        // 1.8.0 F1: boshqa til rejimida yozilgan o'zbekcha so'z (CrossLang) — en → uz; ru → uzc (yoqiq va kirill yoziladi), aks holda ru → uz
        Lang t = null;
        if (lp.lang == Lang.RU) {
            java.util.Set<String> on = Settings.enabledLangs(prefs);
            t = on.contains(Lang.UZ_CYRL.id) && !(cyrToLat && fieldConvert) && CrossLang.pair(Lang.RU, Lang.UZ_CYRL)
                    ? Lang.UZ_CYRL : Lang.UZ;
        } else if (lp.lang == Lang.EN) t = Lang.UZ;
        int ti = t == null ? -1 : java.util.Arrays.asList(Lang.ALL).indexOf(t);
        if (ti >= 0 && ws[ti] != null) {
            // Gap boshi: yozilayotgan so'z uchun prev1, bo'sh joydan keyingi so'z uchun prev2 — "<s>" (atoqli ot qoidasi, linguist C1)
            // (null — vergul va h.k. dan keyin yoki oyna boshi kesilgan: gap boshi emas)
            boolean ss = NgramModel.START.equals(after ? c.prev2 : c.prev1);
            String r = CrossLang.decide(typed, lp.lang, t, ws[ti], known, ss);
            // O'zgarishsiz natija (rahmat → rahmat) faqat tilni almashtiradi — o'rtaga emas, chetga (to'ldirishni siqib chiqarmasin)
            if (r != null) return swapOut(r, t, typed, after, s, emoji, !CrossLang.unchanged(typed, r));
        }
        return s;
    }

    private String[] swapOut(String r, Lang t, String typed, boolean after, String[] s, boolean emoji) {
        return swapOut(r, t, typed, after, s, emoji, true);
    }

    /**
     * Almashtirish taklifi o'rtada (middle), qolganlari suriladi (takror tashlanadi), emoji 3-o'rinda qoladi; middle=false —
     * o'ngda (emoji bo'lsa — chapda), boshqa takliflar o'z o'rnida. pickSwap uchun holat.
     */
    private String[] swapOut(String r, Lang t, String typed, boolean after, String[] s, boolean emoji, boolean middle) {
        String[] out = new String[3];
        if (middle) {
            out[0] = r;
            int k = 1;
            for (int j = 0; j < s.length && k < (emoji ? 2 : 3); j++) {
                if (s[j] == null || (emoji && j == 2) || s[j].equalsIgnoreCase(r)) continue;
                out[k++] = s[j];
            }
            if (emoji && s.length > 2) out[2] = s[2];
        } else {
            int side = emoji ? 1 : 2, k = 0;
            for (int j = 0; j < s.length && k < 3; j++) {
                if (s[j] == null || (emoji && j == 2) || s[j].equalsIgnoreCase(r)) continue;
                if (k == side) k++;
                if (k < 3) out[k++] = s[j];
            }
            if (emoji && s.length > 2) out[2] = s[2];
            out[side] = r;
        }
        swapShown = r;
        swapTyped = typed;
        swapTarget = t;
        swapAfterSpace = after;
        return out;
    }

    /**
     * Almashtirish taklifi tanlandi: so'z (yoki "so'z + bo'sh joy") hali ham o'sha bo'lsa — almashadi va klaviatura o'sha tilga
     * o'tadi. O'rganilmaydi. Matn o'zgargan bo'lsa — false (oddiy taklif sifatida davom etadi).
     */
    private boolean pickSwap() {
        String shown = swapShown, typed = swapTyped;
        Lang target = swapTarget;
        boolean after = swapAfterSpace;
        swapShown = null;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || shown == null || typed == null || target == null || selStart != selEnd) return false;
        ic.beginBatchEdit();
        // onPick bilan bir xil: kursordan oldin 64 belgi
        CharSequence before = ic.getTextBeforeCursor(64, 0);
        String b = before == null ? "" : before.toString();
        if (after) b = b.endsWith(" ") ? b.substring(0, b.length() - 1) : "";
        String raw = Suggester.currentWord(b);
        boolean ok = !raw.isEmpty() && (after ? Suggester.trimApostrophes(raw) : raw).equals(typed);
        if (ok) {
            ic.deleteSurroundingText(raw.length() + (after ? 1 : 0), 0);
            ic.commitText(shown + " ", 1);
        }
        ic.endBatchEdit();
        if (!ok) return false;
        // O'rganilmaydi (personal.learn chaqirilmaydi)
        convOrig = null;
        candidates.setHint(null);
        endChain(false);
        logic.reset();
        autoSpace = true;
        ownStart = -1;
        tainted = false;
        expectJump = true;
        lastKeyTime = SystemClock.uptimeMillis();
        if (view.getShift() == KeyboardView.SHIFT_ONCE) view.setShift(KeyboardView.SHIFT_OFF);
        switchTo(target);
        updateAutoShift();
        return true;
    }

    // ---------- tinish va imlo maslahati (PunctHints, 1.8.0 F2) ----------
    /**
     * Vergul bog'lovchidan oldin (", lekin"), savol belgisi ("?"), tartib son defisi (o'chiq) — faqat taklif (D-013). Yangi o'qish
     * yo'q — o'sha ≤ 100 belgilik `before`; parol/texnik maydonda, takliflar o'chiq bo'lsa va D-027 rejimida ishlamaydi; faqat
     * learnField (inkognito/ism/manzil — yo'q: u yerda kursordan keyingi matn tekshirilmaydi) va kursordan keyin matn yo'q (rec;
     * afterOk — keyingi belgi harf/raqam emas: ≥ 32 harfli yopishgan so'zda rec null bo'ladi) — qo'yiladigan so'z va bo'sh joy
     * keyingi matnga yopishmasin (savol faqat "." ni almashtiradi — unga afterOk shart emas). O'rganilmaydi, hech narsa saqlanmaydi.
     */
    private String[] punctSuggestion(LanguagePack lp, CharSequence before, String[] s, boolean emoji, boolean afterOk) {
        punctShown = null;
        if (lp == null || before == null || !suggestOn || !fieldSuggest || sensitiveField || cyrLatinActive() || !lp.usable()
                || !learnField || rec != null || view.getKeyboardLayout() != letters) return s;
        final Suggester d = lp.dict;
        // To'ldirishda prefiks "so'z"mi — faqat chastotali so'zlar (imlo lug'atidagi f=0 "lek", "çun" hisobga olinmaydi; PunctEval)
        PunctHints.Hint h = PunctHints.find(before, lp.lang, new PunctHints.Dict() {
            @Override public boolean contains(String k) { return d.freq(k) > 0; }
        }, punctMuted);
        if (h == null || (!afterOk && h.kind != PunctHints.QUESTION)) return s;
        String[] out = new String[3];
        if (h.middle) {
            // o'rtada; shu so'zning oddiy taklifi tashlanadi, qolganlari suriladi, emoji 3-o'rinda qoladi
            String plain = h.shown.startsWith(", ") ? h.shown.substring(2) : h.shown;
            out[0] = h.shown;
            int k = 1;
            for (int j = 0; j < s.length && k < (emoji ? 2 : 3); j++) {
                if (s[j] == null || (emoji && j == 2) || s[j].trim().equalsIgnoreCase(plain)) continue;
                out[k++] = s[j];
            }
            if (emoji && s.length > 2) out[2] = s[2];
        } else {
            for (int j = 0; j < s.length && j < 3; j++) out[j] = s[j];
            out[emoji ? 1 : 2] = h.shown;                 // o'ngda (emoji bo'lsa — chapda)
        }
        punctShown = h;
        return out;
    }

    /**
     * Tinish maslahati tanlandi: kursordan oldingi matn hali ham `typed` bilan tugasa — almashadi. Faqat vergul maslahatidagi
     * bog'lovchi — foydalanuvchi o'zi yozgan bo'lsa — o'rganiladi (onPick qoidalari); qolgani o'rganilmaydi.
     * Matn o'zgargan bo'lsa — false (takliflar yangilanadi).
     */
    private boolean pickPunct() {
        PunctHints.Hint h = punctShown;
        punctShown = null;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || h == null || selStart != selEnd) return false;
        // Vergul maslahatidagi bog'lovchini (yoki uning boshini) foydalanuvchi o'zi yozgan bo'lsa — onPick dagi kabi o'rganiladi
        // (typed = bo'sh joy + so'z); tahrirdan oldin hisoblanadi (selEnd hali eski)
        boolean mine = h.kind == PunctHints.COMMA && !tainted && typedByUser(ownStart, h.typed.length() - 1);
        boolean ok = false;
        ic.beginBatchEdit();
        try {
            CharSequence before = ic.getTextBeforeCursor(64, 0);     // onPick bilan bir xil: 64 belgi
            ok = before != null && before.toString().endsWith(h.typed);
            if (ok) {
                ic.deleteSurroundingText(h.typed.length(), 0);
                ic.commitText(h.insert, 1);
            }
        } finally {
            ic.endBatchEdit();
        }
        if (!ok) return false;
        convOrig = null;
        candidates.setHint(null);
        endChain(h.kind == PunctHints.QUESTION);          // "?" — gap tugadi; vergul — oldingi kontekst uziladi (yozgandagi kabi)
        if (mine) {
            // Verguldan keyingi so'z: gap boshi emas; zanjir shu so'zdan davom etadi. Maxfiylik: canLearn (parol/ism/inkognito — yo'q),
            // qo'pol so'z — hech qachon
            String word = Suggester.trimApostrophes(h.shown.substring(2));
            if (canLearn() && !word.isEmpty() && !neverLearn(word)) {
                personal.learn(word, false);
                personal.saveIfDirty(20);
                learnPhrase(PersonalWords.key(word), false);
            }
        }
        logic.reset();
        autoSpace = h.insert.endsWith(" ");
        ownStart = -1;
        tainted = false;
        expectJump = true;
        lastKeyTime = SystemClock.uptimeMillis();
        candidates.setSuggestions(NONE);
        if (view.getShift() == KeyboardView.SHIFT_ONCE) view.setShift(KeyboardView.SHIFT_OFF);
        updateAutoShift();                                // "?" dan keyin — gap boshi bosh harfi
        return true;
    }

    /** Aniq tilga o'tish (switchLanguage dagi qadamlar) — faqat sozlamada yoqilgan til. */
    private void switchTo(Lang l) {
        if (!Settings.enabledLangs(prefs).contains(l.id) || l.id.equals(letters.id)) { updateSuggestions(); return; }
        letters = layoutFor(l.id);
        applyConvert();
        prefs.edit().putString(Settings.LAYOUT, letters.id).apply();
        chainOk = false;
        ownStart = -1;
        loadLanguage(currentLang());
        view.setLayout(letters);
        logic.reset();
        updateSpaceLabel();
        updateSuggestions();
    }

    /**
     * Aqlli tegish: so'z oxiri bo'yicha keyingi harf ehtimollari → KeyboardView. So'z boshida (bo'sh prefiks — bo'sh joy, taklif
     * tanlangan, kursor ko'chgan) avvalgi so'zning ⌫ holati va kutilayotgan bosishlari tashlanadi.
     */
    private void touchFor(LanguagePack lp, String prefix) {
        if (prefix == null) prefix = "";
        if (prefix.length() > LetterModel.ORDER) prefix = prefix.substring(prefix.length() - LetterModel.ORDER);
        if (prefix.isEmpty()) view.touchWordStart();
        touchPack = lp;
        touchPrefix = prefix;
        touchBuf = lp.letters.next(prefix, lp.lang.alphabet, touchBuf);
        view.setTouchPrior(touchBuf, lp.lang.alphabet);
    }

    // ---------- summa/son so'z bilan (NumberWords) ----------
    // Kursordan oldingi raqam va tili — faqat xotirada, keyingi yangilanishgacha (saqlanmaydi, o'rganilmaydi)
    private NumberWords.Amount numAmount;
    private String numLang;

    /**
     * Kursor raqamdan keyin turibdimi (1250000|) — takliflar o'rnida [so'z bilan | (…) söm]. Takliflar shartlari bilan bir xil
     * (parol/texnik maydonda yo'q); harflar va ?123 sahifalarida. Kursordan oldin ko'pi bilan NumberWords.WINDOW (32) belgi.
     */
    private boolean showNumberWords() {
        numAmount = null;
        InputConnection ic = getCurrentInputConnection();
        Layouts.Layout l = view == null ? null : view.getKeyboardLayout();
        NumberWords.Amount a = null;
        CharSequence before = null;
        if (suggestOn && fieldSuggest && !sensitiveField && ic != null && selStart == selEnd
                && l != null && (l == letters || l == sym || l == sym2)) {
            before = ic.getTextBeforeCursor(NumberWords.WINDOW, 0);
            a = NumberWords.trailing(before);
            if (a != null) {
                // Kursor raqam o'rtasida (1250|000) yoki so'zga yopishgan (1250|abc) — summa emas
                CharSequence after = ic.getTextAfterCursor(1, 0);
                if (after != null && after.length() == 1 && (Character.isLetterOrDigit(after.charAt(0)) || ",.".indexOf(after.charAt(0)) >= 0))
                    a = null;
            }
        }
        if (a == null) { candidates.setNumber(null, null); return false; }
        String lang = currentLang().id;
        String w = null;
        if (a.cents < 0) {
            // Gap boshida hujjat uslubi va bosh harf: "Bir ming beş yuz kişi keldi"
            boolean ss = sentenceStart(before, a.length);
            w = NumberWords.words(a.whole, lang, ss);
            if (ss) w = NumberWords.capitalizeFirst(w);
        }
        numAmount = a;
        numLang = lang;
        candidates.setNumber(w, NumberWords.actionLabel(lang), NumberWords.actionName(lang));
        return true;
    }

    @Override
    public void onNumber(int action) {
        convOrig = null;
        NumberWords.Amount a = numAmount;
        String lang = numLang;
        numAmount = null;
        candidates.setNumber(null, null);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || a == null || lang == null || selStart != selEnd || !suggestOn || !fieldSuggest || sensitiveField) {
            updateSuggestions();
            return;
        }
        ic.beginBatchEdit();
        // Ko'rsatilgandan keyin matn o'zgargan bo'lsa (ilova o'zi yozdi) — hech narsa qilinmaydi
        CharSequence before = ic.getTextBeforeCursor(NumberWords.WINDOW, 0);
        NumberWords.Amount now = NumberWords.trailing(before);
        boolean same = now != null && now.whole == a.whole && now.cents == a.cents && now.length == a.length;
        if (same && action == 0 && a.cents < 0) {
            boolean ss = sentenceStart(before, a.length);
            String w = NumberWords.words(a.whole, lang, ss);
            if (ss) w = NumberWords.capitalizeFirst(w);
            ic.deleteSurroundingText(a.length, 0);
            ic.commitText(w + " ", 1);
        } else if (same && action == 1) {
            ic.commitText(" " + NumberWords.currency(a, lang) + " ", 1);
        } else same = false;
        ic.endBatchEdit();
        if (!same) { updateSuggestions(); return; }
        // O'rganilmaydi (personal.learn chaqirilmaydi)
        endChain(false);
        logic.reset();
        autoSpace = true;
        ownStart = -1;
        tainted = false;
        expectJump = true;
        lastKeyTime = SystemClock.uptimeMillis();
        if (view.getShift() == KeyboardView.SHIFT_ONCE) view.setShift(KeyboardView.SHIFT_OFF);
        updateAutoShift();
    }

    private boolean rude(String w) {
        LanguagePack lp = activePack();
        return blockRude && lp != null && lp.block != null && lp.block.isBlocked(w);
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

    /**
     * O'rganish hozir mumkinmi: sozlama (har safar qayta o'qiladi), maydon turi, joriy tilning paketi va qo'pol so'zlar
     * filtri yuklangan (filtri yo'q tilda hech narsa o'rganilmaydi).
     */
    private boolean canLearn() {
        LanguagePack lp = activePack();
        return learnField && lp != null && lp.block != null && personal != null
                && prefs.getBoolean(Settings.LEARN, true);
    }

    /** Qo'pol so'z — sozlamadan qat'i nazar hech qachon o'rganilmaydi. */
    private boolean neverLearn(String w) {
        LanguagePack lp = activePack();
        return lp == null || lp.block == null || lp.block.isBlocked(w);
    }

    /** So'z tugadi (bo'sh joy, tinish belgisi, Enter) — foydalanuvchi o'zi yozgan bo'lsa, shaxsiy lug'atga qo'shamiz. */
    private void learnCurrentWord() {
        int start = ownStart;
        boolean bad = tainted;
        ownStart = -1;
        tainted = false;
        // O'rganish mumkin bo'lmagan maydonda (parol, email, ism, inkognito…) matn umuman o'qilmaydi
        if (!canLearn()) { chainOk = false; return; }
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
        if (!learnField) return;           // o'rganilmaydigan maydon (parol va h.k.) — oldingi belgi ham o'qilmaydi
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
        // Tinish maslahati — shu tur sessiya oxirigacha ko'rsatilmaydi (faqat xotirada, diskka yozilmaydi)
        if (punctShown != null && word.equals(punctShown.shown)) { punctMuted |= punctShown.kind; punctShown = null; updateSuggestions(); return; }
        // Almashtirish taklifi — faqat shu sessiyada ko'rsatilmaydi (diskka yozilmaydi)
        if (word.equals(swapShown)) { swapMuted.add(PersonalWords.key(swapTyped)); swapShown = null; updateSuggestions(); return; }
        if (EmojiData.isEmoji(word)) return;   // emoji shaxsiy lug'atda yashirilmaydi
        // Ikki so'zli taklif (SpaceSplit) — shaxsiy faylga hech qachon yozilmaydi (yozilgan matnning bo'lingan shakli, privacy-guard)
        if (word.indexOf(' ') >= 0) return;
        convOrig = null;
        // Taklifni bosib turish: bu so'z boshqa taklif qilinmaydi. O'rganilmaydigan maydonda (inkognito, ism, manzil)
        // va eslab qolish o'chiq bo'lsa diskka hech narsa yozilmaydi (privacy-guard, 2026-12-17); til hali yuklanmoqda —
        // eski tilga yozilmasin (canLearn activePack ni ham tekshiradi)
        if (!canLearn()) return;
        personal.hide(word);
        personal.save();
        if (phrases != null) { phrases.forget(PersonalWords.key(word)); phrases.save(); }
        updateSuggestions();
    }

    @Override
    public void onPick(String word) {
        if (gestureWord != null && contains(gestureAlts, word)) { if (!pickGesture(word)) { gestureWord = null; updateSuggestions(); } return; }
        // Boshqa joylashuvdagi so'z taklifi: oddiy taklif yo'liga HECH QACHON tushmaydi (o'rganilmasin — privacy-guard)
        if (swapShown != null && word.equals(swapShown)) { if (!pickSwap()) updateSuggestions(); return; }
        // Tinish maslahati — oddiy taklif yo'liga tushmaydi (o'zi yozgan bog'lovchi — pickPunct ichida o'rganiladi)
        if (punctShown != null && word.equals(punctShown.shown)) { if (!pickPunct()) updateSuggestions(); return; }
        if (EmojiData.isEmoji(word)) { pickEmoji(word); return; }
        // Söz ustida tuzatiş — butun so'z almashadi; matn o'zgargan bo'lsa (boshqa kontekst uchun taklif) — o'rganmasdan yangilash
        if (rec != null) { if (!pickRecorrect(word, rec)) updateSuggestions(); return; }
        convOrig = null;
        candidates.setHint(null);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.beginBatchEdit();
        CharSequence before = ic.getTextBeforeCursor(64, 0);
        String cur = Suggester.currentWord(before);
        boolean ss = sentenceStart(before, cur.length());
        // Tanlangan so'z o'rganiladi: bashorat (so'z boshi yo'q) yoki so'z boshini foydalanuvchi o'zi yozgan bo'lsa.
        // Ikki so'zli taklif (SpaceSplit: "salom qalaysan") o'rganilmaydi — shaxsiy lug'atga bo'sh joyli "so'z" tushmasin
        boolean mine = (cur.isEmpty() || (!tainted && typedByUser(ownStart, cur.length()))) && word.indexOf(' ') < 0;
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

    /**
     * Söz ustida tuzatiş (1.7.0 F3): kursor so'z ichida yoki so'z oxirida (keyin matn bor) — butun so'z (chap + o'ng bo'lak)
     * tanlangan so'zga almashadi, kursor yangi so'z oxirida; keyin bo'sh joy bo'lsa — undan keyin (ikkinchi bo'sh joy
     * qo'shilmaydi). O'rganilmaydi. Ko'rsatilgandan keyin matn o'zgargan bo'lsa — false (oddiy yo'l).
     */
    private boolean pickRecorrect(String word, WordAtCursor r) {
        rec = null;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || selStart != selEnd || !learnField || sensitiveField) return false;
        boolean ok = false, ss = false;
        ic.beginBatchEdit();
        try {
            CharSequence before = ic.getTextBeforeCursor(64, 0);
            WordAtCursor now = WordAtCursor.find(before, ic.getTextAfterCursor(WordAtCursor.AFTER_WINDOW, 0));
            ok = r.same(now);
            if (ok) {
                ss = sentenceStart(before, r.left.length());
                ic.deleteSurroundingText(r.left.length(), r.right.length());
                // newCursorPosition 2 — kursor so'zdan keyingi bo'sh joydan keyin (selStart kechikishiga bog'liq emas)
                ic.commitText(word, 1 + r.skipAfter());
            }
        } finally {
            ic.endBatchEdit();
        }
        if (!ok) return false;
        // Matn o'rtasida foydalanuvchi o'zi yozayotgan so'z (kursor so'z oxirida, keyin matn bor) — onPick dagi kabi o'rganiladi;
        // kursor so'z ichida (eski so'zni tuzatish) yoki ikki so'zli taklif — o'rganilmaydi
        boolean mine = !r.inside() && !tainted && typedByUser(ownStart, r.left.length()) && word.indexOf(' ') < 0;
        if (mine && canLearn() && !neverLearn(word)) {
            personal.learn(word, ss);
            personal.saveIfDirty(20);
            learnPhrase(PersonalWords.key(word), ss);
        } else endChain(false);
        convOrig = null;
        candidates.setHint(null);
        logic.reset();
        ownStart = -1;
        tainted = false;
        autoSpace = false;
        expectJump = true;
        lastKeyTime = SystemClock.uptimeMillis();
        candidates.setSuggestions(NONE);
        if (view.getShift() == KeyboardView.SHIFT_ONCE) view.setShift(KeyboardView.SHIFT_OFF);
        updateAutoShift();
        return true;
    }

    // ---------- yorliqlar ----------
    private void updateSpaceLabel() {
        String s;
        if (sensitiveField) s = "🔒 Parol";
        else if (letters == ru) s = "Русский";
        else if (letters == en) s = "English";
        else if (letters == uzc) s = cyrLatinActive() ? "Ўзбекча → lotin" : "Ўзбекча";
        else s = logic.convert ? "Özbekça" : "Özbekça · almaştirişsiz";
        view.setSpaceLabel(s);
    }

    private void updateEnterLabel() {
        EditorInfo ei = editorInfo;
        int icon = Icons.ENTER;
        if (ei != null && (ei.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0) {
            switch (ei.imeOptions & EditorInfo.IME_MASK_ACTION) {
                case EditorInfo.IME_ACTION_GO:     icon = Icons.GO; break;
                case EditorInfo.IME_ACTION_SEARCH: icon = Icons.SEARCH; break;
                case EditorInfo.IME_ACTION_SEND:   icon = Icons.SEND; break;
                case EditorInfo.IME_ACTION_NEXT:   icon = Icons.NEXT; break;
                case EditorInfo.IME_ACTION_DONE:   icon = Icons.DONE; break;
            }
        }
        view.setEnterIcon(icon);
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
        if (logic.canUndo()) showAlphabetHint();
    }

    /**
     * Yangi alifboni o'rgatuvchi maslahat: almashtirishdan keyin takliflar o'rnida "sh → ş · ⌫ — bekor", keyingi
     * tugmagacha. Faqat dastlabki HINTS_DEFAULT marta (sozlash ekranida qayta yoqiladi). Saqlanadi faqat qolgan son.
     */
    private void showAlphabetHint() {
        int left = prefs.getInt(Settings.HINTS_LEFT, Settings.HINTS_DEFAULT);
        String h = logic.hint();
        if (left <= 0 || h == null) return;
        prefs.edit().putInt(Settings.HINTS_LEFT, left - 1).apply();
        candidates.setHint(h + (logic.backspaceUndo ? "  ·  ⌫ — bekor" : ""));
    }

    private boolean onLetters() {
        return view.getKeyboardLayout().letters();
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

    // ---------- surib yoziş (2.0 F2, beta) ----------
    /**
     * Sozlama + maydon: parol/email/URL/"takliflarsiz" (fieldSuggest) va TalkBack'da — yo'q. Kirill → lotin rejimida lug'at lotin, joylashuv
     * kirill — KeyboardView readyFor(til) bilan o'zi o'chadi. O'chiq bo'lsa lug'at xotiradan tashlanadi.
     */
    private void startGesture() {
        gestureWord = null; gestureAlts = null;
        android.view.accessibility.AccessibilityManager am =
                (android.view.accessibility.AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
        gestureOn = prefs.getBoolean(Settings.GESTURE, false) && fieldSuggest && !(am != null && am.isTouchExplorationEnabled());
        view.setGesture(gestureOn);
        if (!prefs.getBoolean(Settings.GESTURE, false)) { gesturePack = null; view.gestureDecoder().clearLexicon(); }
        gestureLexicon();
    }

    /** Faol paketdan surish lug'ati — fonda (~20–40 ms); qo'pol so'zlar filtri yuklanmagan paketda — yo'q. */
    private void gestureLexicon() {
        final LanguagePack p = pack;
        if (!gestureOn || view == null || p == null || p.dict == null || p.block == null || p == gesturePack) return;
        gesturePack = p;
        final GestureDecoder d = view.gestureDecoder();
        new Thread(new Runnable() {
            @Override public void run() {
                GestureDecoder.Lexicon lx = GestureDecoder.fromPack(p.dict, p.ngrams, p.block, GestureDecoder.VOCAB);
                if (gesturePack == p) d.setLexicon(lx, p.lang);      // bu orada til almashgan bo'lsa — yangisi o'zi quriladi
            }
        }, "surish-" + p.lang.id).start();
    }

    private static boolean contains(String[] a, String w) {
        if (a != null) for (String s : a) if (w.equals(s)) return true;
        return false;
    }

    @Override
    public void onGesture(float[] xs, float[] ys, int n) {
        InputConnection ic = getCurrentInputConnection();
        candidates.setHint(null);
        candidates.setChoices(null);
        LanguagePack lp = activePack();
        if (ic == null || !gestureOn || lp == null || emojiQuery != null || view.getKeyboardLayout() != letters) return;
        // Tekşiriş ochiq bo'lsa — belgilangan xato so'z surilgan so'z bilan almashib ketmasin (onKey dagi kabi avval yig'iladi)
        if (proof != null) endProof(true);
        convOrig = null;
        // Kontekst — o'sha ≤ 100 belgi (Predictor.WINDOW); so'z o'rtasida surilsa — yozilgan bo'lak oldingi so'z hisoblanadi
        CharSequence before = ic.getTextBeforeCursor(Predictor.WINDOW, 0);
        Predictor.Context c = Predictor.context(before);
        String prev = c.prefix.isEmpty() ? c.prev1 : PersonalWords.key(Suggester.trimApostrophes(c.prefix));
        java.util.List<String> r = view.gestureDecoder().decode(xs, ys, n, prev, 4);
        if (r.isEmpty()) { candidates.setHint("Tanilmadi — tegib yozing"); return; }
        learnCurrentWord();                // oldingi so'z (tegib yozilgan) — so'z chegarasi, odatdagi qoida bilan
        int sel = Math.min(selStart, selEnd);
        char last = before != null && before.length() > 0 ? before.charAt(before.length() - 1) : ' ';
        String lead = selStart == selEnd && (Character.isLetterOrDigit(last) || Engine.isApostrophe(last)) ? " " : "";
        int shift = view.getShift();
        String w = r.get(0);
        String shown = shift == KeyboardView.SHIFT_LOCK ? w.toUpperCase(Locale.ROOT)
                : shift == KeyboardView.SHIFT_ONCE ? Character.toUpperCase(w.charAt(0)) + w.substring(1) : w;
        ic.beginBatchEdit();
        ic.commitText(lead + shown, 1);
        ic.endBatchEdit();
        gestureTop = w;
        gestureWord = shown;
        gestureLead = lead;
        gestureEnd = sel + lead.length() + shown.length();
        gestureAlts = r.subList(1, r.size()).toArray(new String[0]);
        // O'rganish: so'z chegarasida (bo'sh joy, tinish, Enter) learnCurrentWord — onPick kabi "o'zi tanlagan" so'z; ⌫ — yo'q
        ownStart = sel + lead.length();
        tainted = false;
        autoSpace = false;
        logic.reset();
        expectJump = true;
        lastKeyTime = SystemClock.uptimeMillis();
        afterCharTyped();
        candidates.setSuggestions(gestureAlts, null);   // muqobillar — yozilganning tuzatishi emas, belgisiz
    }

    /** Muqobil tanlandi: surilgan so'z (hali o'sha joyda bo'lsa) almashadi; eski so'z muqobillar ro'yxatiga o'tadi. */
    private boolean pickGesture(String word) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || selStart != selEnd || selEnd != gestureEnd) return false;
        CharSequence b = ic.getTextBeforeCursor(gestureWord.length(), 0);
        if (b == null || !b.toString().equals(gestureWord)) return false;
        String shown = Suggester.matchCase(word, gestureWord);
        ic.beginBatchEdit();
        ic.deleteSurroundingText(gestureWord.length(), 0);
        ic.commitText(shown, 1);
        ic.endBatchEdit();
        for (int i = 0; i < gestureAlts.length; i++) if (word.equals(gestureAlts[i])) gestureAlts[i] = gestureTop;
        gestureTop = word;
        gestureEnd += shown.length() - gestureWord.length();
        gestureWord = shown;
        expectJump = true;
        lastKeyTime = SystemClock.uptimeMillis();
        candidates.setSuggestions(gestureAlts, null);   // muqobillar — yozilganning tuzatishi emas, belgisiz
        return true;
    }

    /** Surishdan keyin darhol ⌫ — butun so'z va oldidagi avto bo'sh joy o'chadi; o'rganilmaydi. */
    private boolean undoGesture(InputConnection ic) {
        String all = gestureWord == null ? null : gestureLead + gestureWord;
        boolean at = all != null && ic != null && selStart == selEnd && selEnd == gestureEnd;
        gestureWord = null;
        gestureAlts = null;
        if (!at) return false;
        CharSequence b = ic.getTextBeforeCursor(all.length(), 0);
        if (b == null || !b.toString().equals(all)) return false;
        ic.deleteSurroundingText(all.length(), 0);
        ownStart = -1;
        tainted = false;
        lastKeyTime = SystemClock.uptimeMillis();
        candidates.setSuggestions(NONE);
        updateAutoShift();
        return true;
    }

    @Override
    public void onKey(Layouts.Key key) {
        InputConnection ic = getCurrentInputConnection();
        candidates.setHint(null);
        candidates.setChoices(null);
        // Parol maydonida nusxa/kesish o'chiq — parol buferga tushmasin (KeyboardView ham bosishni o'tkazmaydi)
        if (Layouts.disabled(key.code, sensitiveField)) return;
        if (emojiQuery != null) { emojiSearchKey(key); return; }    // emoji qidiruvi: tugma so'zga, ilovaga hech narsa
        // Tekşiriş: tuzatishdan keyin darhol ⌫ — o'sha tuzatish qaytadi; boshqa tugma — belgilash yig'iladi, sessiya tugaydi
        if (proof != null || proofRunning) {
            if (key.code == Layouts.DEL && undoProof()) return;
            endProof(true);
        }
        if (key.code == Layouts.DEL && undoConvert(ic)) return;
        if (key.code == Layouts.DEL && undoGesture(ic)) return;
        convOrig = null;
        switch (key.code) {
            case Layouts.CHAR: {
                // Aqlli tegish: keyingi bosish uchun prior darhol (onUpdateSelection kutilmaydi); aniq qiymat — updateSuggestions
                if (touchPack != null) touchFor(touchPack, isWordChar(key.text) ? (touchPrefix == null ? "" : touchPrefix) + key.text : "");
                if (isWordChar(key.text)) { onWordCharTyped(); autoSpace = false; }
                else if (isSeparator(key.text)) { learnCurrentWord(); endChain(endsSentence(key.text)); }
                else { tainted = true; chainOk = false; autoSpace = false; lastKeyTime = SystemClock.uptimeMillis(); }
                String t = cyrToLatin(applyShift(key.text));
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
            case Layouts.TO_ABC:  backToLetters(); break;
            case Layouts.GLOBE: switchLanguage(); break;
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
            case Layouts.LEFT:  moveCursor(KeyEvent.KEYCODE_DPAD_LEFT); break;
            case Layouts.RIGHT: moveCursor(KeyEvent.KEYCODE_DPAD_RIGHT); break;
            case Layouts.UP:    moveCursor(KeyEvent.KEYCODE_DPAD_UP); break;
            case Layouts.DOWN:  moveCursor(KeyEvent.KEYCODE_DPAD_DOWN); break;
            case Layouts.HOME:  moveCursor(KeyEvent.KEYCODE_MOVE_HOME); break;
            case Layouts.END:   moveCursor(KeyEvent.KEYCODE_MOVE_END); break;
            case Layouts.SELECT:
                selectMode = !selectMode;
                view.setSelectMode(selectMode);
                break;
            // Bufer o'qilmaydi: nusxa/kesish/qo'yishni ilovaning o'zi bajaradi (kontekst menyusidagi kabi)
            case Layouts.SELECT_ALL: contextAction(android.R.id.selectAll); break;
            case Layouts.COPY:  contextAction(android.R.id.copy); stopSelect(); break;
            case Layouts.CUT:   contextAction(android.R.id.cut); stopSelect(); break;
            case Layouts.PASTE: contextAction(android.R.id.paste); stopSelect(); break;
            case Layouts.HAND_SWAP:
                setOneHand(view.getOneHand() == KeyboardView.HAND_LEFT ? KeyboardView.HAND_RIGHT : KeyboardView.HAND_LEFT);
                break;
            case Layouts.HAND_FULL: setOneHand(KeyboardView.HAND_OFF); break;
        }
    }

    /** Harflar sahifasiga qaytish (belgilar, tahrirlash panelidan). */
    private void backToLetters() {
        stopSelect();
        view.setLayout(letters);
        logic.reset();
        updateAutoShift();
        updateSuggestions();
        updateToolbar();
    }

    private void stopSelect() {
        selectMode = false;
        view.setSelectMode(false);
    }

    /** Kursorni siljitish (strelka tugmasi yuboriladi); belgilash yoqilgan bo'lsa — Shift bilan. */
    private void moveCursor(int keyCode) {
        convOrig = null;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        logic.reset();
        ownStart = -1;
        chainOk = false;
        autoSpace = false;
        lastKeyTime = 0;                   // kursor ko'chishi — so'z zanjiri uziladi (onUpdateSelection)
        long t = SystemClock.uptimeMillis();
        int meta = selectMode ? KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON : 0;
        ic.sendKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, keyCode, 0, meta));
        ic.sendKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, keyCode, 0, meta));
    }

    private void contextAction(int id) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        // Joylashtirilgan/kesilgan matn "o'zimiz yozgan" deb o'rganilmasin — zanjir uziladi (moveCursor kabi)
        logic.reset();
        ownStart = -1;
        chainOk = false;
        autoSpace = false;
        lastKeyTime = 0;
        ic.performContextMenuAction(id);
    }

    private void setOneHand(int mode) {
        view.setOneHand(mode);
        prefs.edit().putInt(Settings.ONE_HAND, mode).apply();
        updateToolbar();
    }

    private void updateToolbar() {
        candidates.setToolbar(prefs.getBoolean(Settings.TOOLBAR, true), view.getKeyboardLayout() == edit,
                view.getOneHand() != KeyboardView.HAND_OFF, convertTool);
    }

    // ---------- "Aa" konvertor: kirill / eski lotin → yangi alifbo ----------
    /**
     * Belgilangan matnni, belgilanmagan bo'lsa — butun maydon matnini (getExtractedText) yangi alifboga o'giradi.
     * Faqat tugma bosilganda; parol, email, URL, raqam maydonlarida ishlamaydi (matn o'qilmaydi). Hech narsa saqlanmaydi.
     */
    private static final int CONV_NONE = 0, CONV_DONE = 1, CONV_SAME = 2;
    /** Tanlovdagi "Tekşiriş" (2.0 F1) — o'girish yo'nalishi emas. */
    private static final int CONV_PROOF = -1;
    /** O'giradigan narsa bo'lmasa (matn allaqachon yangi alifboda) — tanlov; tartibi CONVERT_MODES bilan bir xil. */
    private static final String[] CONVERT_CHOICES = {"Tekşiriş", "Ўзбекча", "Eski: oʻ sh"};
    private static final int[] CONVERT_MODES = {CONV_PROOF, Transliterator.TO_CYRILLIC, Transliterator.TO_OLD};
    /** "Aa" bosib turilganda — barcha yo'nalishlar. */
    private static final String[] CONVERT_CHOICES_ALL = {"Tekşiriş", "Ўзбекча", "Yangi lotin", "Eski: oʻ sh"};
    private static final int[] CONVERT_MODES_ALL = {CONV_PROOF, Transliterator.TO_CYRILLIC, Transliterator.TO_NEW, Transliterator.TO_OLD};

    private void showConvertChoices(boolean all) {
        choiceModes = all ? CONVERT_MODES_ALL : CONVERT_MODES;
        candidates.setChoices(all ? CONVERT_CHOICES_ALL : CONVERT_CHOICES);
    }

    /** @return CONV_DONE — o'girildi, CONV_SAME — matn bor, lekin o'zgarmadi, CONV_NONE — matn yo'q / o'qib bo'lmadi */
    private int convertField(int mode) {
        InputConnection ic = getCurrentInputConnection();
        convOrig = null;
        if (ic == null || !convertTool) return CONV_NONE;
        int restored;
        ic.beginBatchEdit();
        try {
            if (selStart != selEnd) {
                CharSequence sel = ic.getSelectedText(0);
                if (sel == null || sel.length() == 0) return CONV_NONE;
                String orig = sel.toString();
                Restored r = restoreText(orig, mode, -1);
                String conv = r.text;
                restored = r.changed;
                if (conv.equals(orig)) return CONV_SAME;
                int s = Math.min(selStart, selEnd);
                ic.commitText(conv, 1);
                rememberConvert(orig, s, s + conv.length(), s + conv.length(), s + orig.length());
            } else {
                ExtractedText et = ic.getExtractedText(new ExtractedTextRequest(), 0);
                if (et == null || et.text == null || et.text.length() == 0) return CONV_NONE;
                String orig = et.text.toString();
                int base = et.startOffset;
                int cur = Math.max(0, Math.min(orig.length(), selEnd - base));
                Restored r = restoreText(orig, mode, cur);
                String conv = r.text;
                restored = r.changed;
                if (conv.equals(orig)) return CONV_SAME;
                int newCur = r.cursor;
                ic.setSelection(base, base + orig.length());
                ic.commitText(conv, 1);
                ic.setSelection(base + newCur, base + newCur);
                rememberConvert(orig, base, base + conv.length(), base + newCur, base + cur);
            }
        } finally {
            ic.endBatchEdit();
        }
        candidates.setHint(restored > 0 ? restored + " söz tiklandi · ⌫ — qaytariş" : "⌫ — asl holiga qaytariş");
        return CONV_DONE;
    }

    /** "Aa" natijasi: matn, tiklangan so'zlar soni, butun maydonda — yangi kursor joyi. */
    private static final class Restored {
        String text;
        int changed, cursor;
    }

    /**
     * O'girish + butun matnni tiklash (1.7.0 F1, TextRestorer): Özbekça faol, lotin matn → avval yangi alifboga o'giriladi,
     * keyin apostrofsiz so'zlar gap konteksti bo'yicha tiklanadi (eski lotin tanlovi — natija yana o'giriladi); Ўзбекча
     * faol, kirill matn → avval kirillda tiklanadi, keyin o'giriladi. Boshqa holat (ru/en, paket yuklanmagan, boshqa
     * yozuv) — faqat Transliterator.convert (avvalgidek). Yangi o'qish yo'q (D-023), hech narsa saqlanmaydi va o'rganilmaydi.
     * @param cur kursor joyi asl matnda (−1 — belgilangan matn, kursor hisoblanmaydi)
     */
    private Restored restoreText(String orig, int mode, int cur) {
        Restored r = new Restored();
        TextRestorer.Result tr = null;
        LanguagePack lp = activePack();
        if (lp != null && lp.skel != null && lp.ngrams != null && lp.dict != null) {
            if (lp.lang == Lang.UZ && (mode == Transliterator.TO_NEW || mode == Transliterator.TO_OLD)
                    && TextRestorer.mostlyScript(orig, true)) {
                tr = TextRestorer.restore(Transliterator.convert(orig, Transliterator.TO_NEW, tutuq), Lang.UZ, lp.skel,
                        restoreModel(lp), tutuq);
                boolean old = mode == Transliterator.TO_OLD;
                r.text = old ? Transliterator.convert(tr.text, mode, tutuq) : tr.text;
                if (cur >= 0) {
                    int p = tr.map(Transliterator.convert(orig.substring(0, cur), Transliterator.TO_NEW, tutuq).length());
                    r.cursor = old ? Transliterator.convert(tr.text.substring(0, p), mode, tutuq).length() : p;
                }
            } else if (lp.lang == Lang.UZ_CYRL && (mode == Transliterator.TO_NEW || mode == Transliterator.TO_CYRILLIC)
                    && TextRestorer.mostlyScript(orig, false)) {
                tr = TextRestorer.restore(orig, Lang.UZ_CYRL, lp.skel, restoreModel(lp), tutuq);
                r.text = Transliterator.convert(tr.text, mode, tutuq);
                if (cur >= 0) r.cursor = Transliterator.convert(tr.text.substring(0, tr.map(cur)), mode, tutuq).length();
            }
        }
        if (tr == null) {
            r.text = Transliterator.convert(orig, mode, tutuq);
            if (cur >= 0) r.cursor = Transliterator.convert(orig.substring(0, cur), mode, tutuq).length();
        } else {
            r.changed = tr.changed;
        }
        r.cursor = Math.max(0, Math.min(r.text.length(), r.cursor));
        return r;
    }

    /**
     * TextRestorer uchun til ma'lumoti — faqat o'qiladi: lug'at, n-gram, qo'pol so'zlar (filtr yoqiq bo'lsa), shaxsiy so'zlar
     * ("eslab qolish" yoqiq va inkognito emas bo'lsa — ≥ 2 marta yozilgan yoki yashirilgan so'z o'zgartirilmaydi).
     */
    private TextRestorer.Model restoreModel(LanguagePack lp) {
        return TextRestorer.model(lp.dict, lp.ngrams, lp.lang, blockRude ? lp.block : null,
                prefs.getBoolean(Settings.LEARN, true) && !incognito ? personal : null);
    }

    private void rememberConvert(String orig, int start, int end, int cursor, int origCursor) {
        convOrig = orig; convStart = start; convEnd = end; convCursor = cursor; convOrigCursor = origCursor;
        // O'girilgan matn "o'zimiz yozgan" so'z emas — o'rganish zanjiri uziladi
        logic.reset();
        ownStart = -1;
        chainOk = false;
        autoSpace = false;
        lastKeyTime = 0;
    }

    /** Konvertatsiyadan keyin darhol ⌫ — asl matn qaytadi (kursor o'sha joyda turgan bo'lsa). */
    private boolean undoConvert(InputConnection ic) {
        String orig = convOrig;
        convOrig = null;
        if (orig == null || ic == null || selStart != convCursor || selEnd != convCursor) return false;
        ic.beginBatchEdit();
        ic.setSelection(convStart, convEnd);
        ic.commitText(orig, 1);
        ic.setSelection(convOrigCursor, convOrigCursor);
        ic.endBatchEdit();
        lastKeyTime = 0;
        return true;
    }

    private static final String CURSOR_HINT = "◀   ▶";

    @Override
    public void onCursorDrag(boolean active) {
        if (emojiQuery != null) return;
        // Takliflar qatori ham kursor rejimini ko'rsatadi; tugaganda faqat o'z yozuvi o'chadi ("Aa" maslahati qoladi)
        if (active) candidates.setHint(CURSOR_HINT);
        else if (CURSOR_HINT.equals(candidates.getHint())) candidates.setHint(null);
    }

    @Override
    public void onCursor(int steps) {
        if (emojiQuery != null) return;    // qidiruvda böşliqda surish kursorni siljitmaydi
        int code = steps < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
        for (int i = 0; i < Math.abs(steps); i++) moveCursor(code);
    }

    @Override
    public void onTool(int tool) {
        convOrig = null;                   // "Aa" ning asl matni faqat keyingi bosishgacha turadi
        endProof(false);
        candidates.setHint(null);
        switch (tool) {
            case CandidateView.TOOL_EMOJI: showEmoji(); break;
            case CandidateView.TOOL_CONVERT:
                // Matn allaqachon yangi alifboda — Tekşiriş va boshqa yo'nalishlar (Ўзбекча, eski lotin)
                if (convertField(Transliterator.TO_NEW) == CONV_SAME) showConvertChoices(false);
                break;
            case CandidateView.TOOL_EDIT:
                if (view.getKeyboardLayout() == edit) backToLetters();
                else {
                    view.setLayout(edit);
                    logic.reset();
                    candidates.setSuggestions(NONE);
                    updateToolbar();
                }
                break;
            case CandidateView.TOOL_ONE_HAND:
                setOneHand(view.getOneHand() == KeyboardView.HAND_OFF ? KeyboardView.HAND_RIGHT : KeyboardView.HAND_OFF);
                break;
            case CandidateView.TOOL_SETTINGS:
                try {
                    startActivity(new Intent(this, SetupActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    requestHideSelf(0);
                } catch (Exception ignored) {}
                break;
            case CandidateView.TOOL_HIDE: requestHideSelf(0); break;
        }
    }

    @Override
    public void onToolLong(int tool) {
        if (tool == CandidateView.TOOL_CONVERT && convertTool) { convOrig = null; showConvertChoices(true); }
    }

    @Override
    public void onChoice(int index) {
        candidates.setChoices(null);
        if (proofAlts) { proofAlts = false; if (proof != null) applyProof(index); return; }   // Tekşiriş muqobili
        int[] modes = choiceModes;
        choiceModes = null;
        if (modes == null || index < 0 || index >= modes.length) return;
        if (modes[index] == CONV_PROOF) startProof(); else convertField(modes[index]);
    }

    // ---------- Tekşiriş (2.0 F1): butun matnni oflayn imlo va tinish bo'yicha tekshirish ----------
    private static final long PROOF_EDIT_MS = 700;
    private static final String PROOF_NO_TEXT = "Bu ilova matnni bermadi — kerakli qismni belgilab, qayta bosing";

    /** ≥ 300 ms davom etsa — maslahat. */
    private final Runnable proofWait = new Runnable() {
        @Override public void run() { if (proofRunning && candidates != null) candidates.setHint("Tekşirilmoqda…"); }
    };
    /** Tekşiriş uchun olingan en yengil paket (faqat "taniydi") — uzoq ishlatilmasa bo'shatiladi. */
    private final Runnable proofRelease = new Runnable() {
        @Override public void run() { PackStore.INSTANCE.release(SystemClock.uptimeMillis()); }
    };

    /**
     * "Aa" → Tekşiriş. O'qish — convertField bilan bir xil (D-023/D-057): faqat bosilganda, parol/email/URL/raqam maydonida yo'q,
     * belgilangan matn yoki butun maydon (getExtractedText); MAX_CHARS dan uzun — kursor atrofidagi oyna. Tahlil fon oqimida;
     * tugashi bilan matn havolasi tashlanadi — sessiyada faqat masalalar qoladi. Hech narsa saqlanmaydi va o'rganilmaydi.
     */
    private void startProof() {
        endProof(false);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || !convertTool) return;
        final LanguagePack lp = activePack();
        // qo'pol so'zlar filtri yuklanmagan — takliflar kabi Tekşiriş ham yo'q (filtrsiz taklif ko'rsatilmaydi)
        if (lp == null || !lp.usable() || lp.block == null) { candidates.setHint("Lug'at yuklanmoqda — birozdan keyin qayta bosing"); return; }
        String text;
        int base;
        if (selStart != selEnd) {
            CharSequence sel = ic.getSelectedText(0);
            text = sel == null ? null : sel.toString();
            base = Math.min(selStart, selEnd);
        } else {
            ExtractedText et = ic.getExtractedText(new ExtractedTextRequest(), 0);
            text = et == null || et.text == null ? null : et.text.toString();
            base = et == null ? 0 : et.startOffset;
        }
        if (text == null || text.trim().isEmpty()) { candidates.setHint(PROOF_NO_TEXT); return; }
        boolean cut = text.length() > Proofreader.MAX_CHARS;
        if (cut) {
            int[] w = Proofreader.window(text, selStart != selEnd ? 0 : selEnd - base);
            text = text.substring(w[0], w[1]);
            base += w[0];
        }
        final int gen = ++proofGen, b0 = base;
        final boolean cut0 = cut;
        final String[] hold = {text};      // fon oqimi olgach — havola tashlanadi
        final PersonalWords pw = prefs.getBoolean(Settings.LEARN, true) && !incognito ? personal : null;
        final boolean tq = tutuq;
        proofRunning = true;
        main.postDelayed(proofWait, 300);
        new Thread(new Runnable() {
            @Override public void run() {
                String t = hold[0];
                hold[0] = null;
                // D-032 shartlari: shaxsiy so'zlar faqat Keystore ishlasa; uz faol — en yengil paket faqat "taniydi" (D-035)
                java.util.List<Proofreader.Issue> got;
                try {
                    PersonalWords known = pw != null && KeystoreCodec.status() == 0 ? pw : null;
                    LanguagePack recog = lp.lang == Lang.UZ ? PackStore.INSTANCE.forSpell(Lang.EN, assetOpener, SystemClock.uptimeMillis()) : null;
                    got = Proofreader.check(t, new Proofreader.PackSource(lp, recog, known, tq), new Proofreader.Cancel() {
                        @Override public boolean cancelled() { return gen != proofGen; }
                    });
                } catch (RuntimeException e) {
                    got = new java.util.ArrayList<>();     // kutilmagan xato klaviaturani to'xtatmasin, "Tekşirilmoqda…" osilib qolmasin
                }
                t = null;
                final java.util.List<Proofreader.Issue> issues = got;
                main.post(new Runnable() {
                    @Override public void run() {
                        main.removeCallbacks(proofRelease);
                        main.postDelayed(proofRelease, PackStore.LIGHT_TTL_MS + 1000);
                        if (gen != proofGen) return;       // bekor qilindi yoki maydon almashdi
                        proofRunning = false;
                        main.removeCallbacks(proofWait);
                        candidates.setHint(null);
                        if (issues.isEmpty()) {
                            candidates.setHint(cut0 ? "Xato topilmadi · faqat kursor atrofi tekşirildi" : "Xato topilmadi");
                            return;
                        }
                        proof = new ProofSession(issues);
                        proofBase = b0;
                        proofCut = cut0;
                        showProof();
                    }
                });
            }
        }, "tekşiriş").start();
    }

    /** Joriy masala: ilovada belgilanadi (setSelection), takliflar qatorida — [‹ 2/5] [tuzatish] [›] [✕]; tugagan — yakun. */
    private void showProof() {
        ProofSession ps = proof;
        if (ps == null) return;
        Proofreader.Issue it = ps.current();
        InputConnection ic = getCurrentInputConnection();
        proofEditTime = SystemClock.uptimeMillis();
        if (it == null) {
            // Yakun: belgilash yig'iladi; ⌫ — oxirgi tuzatish hali qaytadi (sessiya keyingi tugmagacha)
            if (ic != null && proofSelE >= 0) ic.setSelection(proofSelE, proofSelE);
            proofSelS = proofSelE;
            candidates.setProof(null, null, null, null, false, false);
            String msg = "Tayyor: " + ps.applied() + " tuzatildi, " + ps.skipped() + " ötkazildi"
                    + (proofCut ? " · faqat kursor atrofi" : "") + (proofUndo ? " · ⌫ — qaytariş" : "");
            if (!proofUndo) endProof(false);
            candidates.setHint(msg);
            return;
        }
        proofSelS = proofBase + it.start;
        proofSelE = proofBase + it.end;
        if (ic != null) ic.setSelection(proofSelS, proofSelE);
        boolean applied = ps.currentApplied();
        String shown = applied ? "✓ " + it.found : it.fixes[0];
        candidates.setProof((ps.position() + 1) + "/" + ps.size(), it.found, shown,
                applied ? null : DiffMarks.marks(it.found, shown, currentLang()), ps.position() > 0, ps.position() < ps.size() - 1);
    }

    @Override
    public void onProof(int action) {
        ProofSession ps = proof;
        if (ps == null) { candidates.setProof(null, null, null, null, false, false); return; }
        switch (action) {
            case CandidateView.PROOF_PREV: if (ps.prev()) { proofUndo = false; showProof(); } break;
            case CandidateView.PROOF_NEXT: ps.next(); proofUndo = false; showProof(); break;
            case CandidateView.PROOF_APPLY:
                if (ps.currentApplied()) { ps.next(); proofUndo = false; showProof(); }
                else applyProof(0);
                break;
            case CandidateView.PROOF_ALTS: {
                Proofreader.Issue it = ps.current();
                if (it == null || ps.currentApplied() || it.fixes.length < 2) break;
                proofAlts = true;
                candidates.setProof(null, null, null, null, false, false);
                candidates.setChoices(it.fixes);
                break;
            }
            case CandidateView.PROOF_CLOSE: endProof(true); break;
        }
    }

    /**
     * Joriy masalaga fixes[i]: avval o'zimiz belgilagan oraliq (D-023 doirasida) found bilan solishtiriladi — ilova matnni o'zgartirgan
     * bo'lsa qo'llanmaydi. O'rganilmaydi (learn chaqirilmaydi), so'z zanjiri uziladi.
     */
    private void applyProof(int i) {
        ProofSession ps = proof;
        Proofreader.Issue it = ps == null ? null : ps.current();
        InputConnection ic = getCurrentInputConnection();
        if (it == null || i < 0 || i >= it.fixes.length) { showProof(); return; }
        if (ic == null) { endProof(false); return; }
        int s = proofBase + it.start, e = proofBase + it.end;
        proofEditTime = SystemClock.uptimeMillis();
        ic.beginBatchEdit();
        ic.setSelection(s, e);
        CharSequence sel = ic.getSelectedText(0);
        boolean ok = sel != null && sel.toString().equals(it.found);
        if (ok) { ic.commitText(it.fixes[i], 1); ps.apply(i); }
        ic.endBatchEdit();
        if (!ok) { endProof(false); candidates.setHint("Matn özgargan — qayta tekşiriş"); return; }
        proofUndo = true;
        proofSelS = proofSelE = s + it.fixes[i].length();
        breakChain();
        ps.next();
        showProof();
    }

    /** Tuzatishdan keyin darhol ⌫: oxirgi tuzatish qaytadi (asl so'z — sessiya xotirasidan), o'sha masala yana joriy. */
    private boolean undoProof() {
        ProofSession ps = proof;
        proofAlts = false;                 // muqobillar ochiq bo'lgan bo'lsa — onKey ularni yopdi
        Proofreader.Issue u = ps == null || !proofUndo ? null : ps.lastApplied();
        InputConnection ic = getCurrentInputConnection();
        if (u == null || ic == null) return false;
        int s = proofBase + u.start, e = proofBase + u.end;
        proofEditTime = SystemClock.uptimeMillis();
        ic.beginBatchEdit();
        ic.setSelection(s, e);
        CharSequence sel = ic.getSelectedText(0);
        boolean ok = sel != null && sel.toString().equals(u.found);
        if (ok) { ic.commitText(u.fixes[0], 1); ps.undo(); }
        ic.endBatchEdit();
        if (!ok) { endProof(false); return false; }
        proofUndo = ps.canUndo();
        breakChain();
        showProof();
        return true;
    }

    /** Tuzatilgan matn "o'zimiz yozgan" so'z emas — o'rganish zanjiri uziladi (rememberConvert kabi). */
    private void breakChain() {
        convOrig = null;
        logic.reset();
        ownStart = -1;
        chainOk = false;
        autoSpace = false;
        lastKeyTime = 0;
    }

    /**
     * Sessiya tugaydi: fon tahlili bekor, masalalar ro'yxati tashlanadi (D-058). collapse — biz belgilagan so'z oxiriga yig'iladi
     * (keyingi tugma belgilangan so'zni o'chirib yubormasin).
     */
    private void endProof(boolean collapse) {
        proofGen++;
        main.removeCallbacks(proofWait);
        boolean had = proof != null || proofRunning || proofAlts;
        if (collapse && proof != null && proofSelE >= 0 && proofSelS != proofSelE) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) { ic.setSelection(proofSelE, proofSelE); selStart = selEnd = proofSelE; }
        }
        boolean alts = proofAlts;
        proof = null;
        proofRunning = false;
        proofUndo = false;
        proofAlts = false;
        proofSelS = proofSelE = -1;
        if (had && candidates != null) {
            candidates.setProof(null, null, null, null, false, false);
            if (alts) candidates.setChoices(null);
            if ("Tekşirilmoqda…".equals(candidates.getHint())) candidates.setHint(null);
        }
    }

    /**
     * ⌫ dan chapga surish: so'zlar belgilanib boradi (setSelection), qo'yib yuborilganda o'chadi. So'z chegarasi uchun
     * kursordan oldingi ko'pi bilan 100 belgi bir marta o'qiladi va surish tugashi bilan tashlanadi. Parol maydonida —
     * matn o'qilmaydi, surish ishlamaydi.
     */
    @Override
    public void onDeleteSwipe(int words, boolean done) {
        if (emojiQuery != null) return;    // qidiruvda maydon matni o'chirilmaydi
        InputConnection ic = getCurrentInputConnection();
        if (swipeEnd < 0) {
            endProof(true);
            // Parol, email, sayt manzili, raqam/telefon maydonlarida matn o'qilmaydi (SetupActivity va'dasi) — surish yo'q
            if (done || ic == null || sensitiveField || editorInfo == null || isTechnicalField(editorInfo)
                    || selStart != selEnd || selEnd < 0) return;
            swipeEnd = selEnd;
            swipeText = ic.getTextBeforeCursor(Predictor.WINDOW, 0);
            // O'chirilgan joyda so'z zanjiri uziladi (moveCursor kabi)
            convOrig = null;
            logic.reset();
            ownStart = -1;
            chainOk = false;
            autoSpace = false;
            lastKeyTime = 0;
        }
        if (ic == null) { swipeEnd = -1; swipeText = null; return; }
        int end = swipeEnd, len = Math.min(end, TypingLogic.wordDeleteLength(swipeText, words));
        if (!done) { ic.setSelection(end - len, end); return; }
        swipeEnd = -1;
        swipeText = null;
        ic.beginBatchEdit();
        if (len > 0) { ic.setSelection(end - len, end); ic.commitText("", 1); }
        else ic.setSelection(end, end);
        ic.endBatchEdit();
        updateAutoShift();
    }

    // ---------- emoji paneli ----------
    /** Panel klaviatura (takliflar qatori bilan) o'rnida, xuddi shu balandlikda ochiladi. */
    private void showEmoji() {
        if (emojiView == null || emojiShown) return;
        int h = candidates.getHeight() + view.getHeight();
        if (h > 0) emojiView.setPanelHeight(h);
        emojiView.applyTheme(view);
        emojiView.setLongPress(view.longPressMs());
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
        if (!prefs.getBoolean(Settings.LEARN, true)) return false;      // "eslab qolish" o'chiq — emoji ham eslab qolinmaydi
        int var = editorInfo.inputType & InputType.TYPE_MASK_VARIATION;
        return var != InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS && var != InputType.TYPE_TEXT_VARIATION_PERSON_NAME;
    }

    @Override
    public void onEmoji(String emoji) {
        convOrig = null;
        candidates.setHint(null);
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

    /**
     * Takliflar qatoridagi emoji: so'z yozilayotgan bo'lsa — so'z odatdagidek tugaydi (o'rganiladi) va "so'z 🙏",
     * bo'sh joydan keyin — faqat emoji. Emojining o'zi o'rganilmaydi; "oxirgilar"ga — onEmoji qoidasi bilan.
     */
    private void pickEmoji(String e) {
        convOrig = null;
        candidates.setHint(null);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.beginBatchEdit();
        boolean word = Suggester.currentWord(ic.getTextBeforeCursor(64, 0)).length() > 0;
        if (word) learnCurrentWord();
        endChain(false);
        ownStart = -1;
        tainted = false;
        autoSpace = false;
        expectJump = true;                 // emoji bir necha belgi (ZWJ ketma-ketligi) — kursor ko'proq siljiydi
        lastKeyTime = SystemClock.uptimeMillis();
        logic.reset();
        ic.commitText(word ? " " + e : e, 1);
        ic.endBatchEdit();
        if (canRememberEmoji()) {
            EmojiRecents r = EmojiRecents.parse(prefs.getString(Settings.EMOJI_RECENT, null));
            r.add(e);
            prefs.edit().putString(Settings.EMOJI_RECENT, r.serialize()).apply();
        }
        if (view.getShift() == KeyboardView.SHIFT_ONCE) view.setShift(KeyboardView.SHIFT_OFF);
        updateSuggestions();
    }

    @Override
    public void onEmojiKey(int code) {
        switch (code) {
            case Layouts.TO_ABC:
                showKeyboard();
                backToLetters();
                break;
            case Layouts.SPACE: onKey(SPACE_KEY); break;
            case Layouts.DEL:   onKey(DEL_KEY); break;
            case EmojiView.SEARCH: startEmojiSearch(); break;
        }
    }

    // ---------- emoji qidiruvi (1.6.0 F3) ----------
    /**
     * Emoji panelidagi 🔍: panel o'rnida harflar, takliflar qatori — qidiruv qatori. Tugmalar qidiruv so'ziga yoziladi
     * (emojiSearchKey), ilovaga emas. Tegish siljishi qidiruvda o'rganilmaydi; yozish paytida maydon matni o'qilmaydi
     * (emoji tanlanganda — onEmoji: oldingi so'z odatdagidek tugaydi, canLearn qoidasi bilan).
     */
    private void startEmojiSearch() {
        if (emojiView == null || view == null) return;
        emojiQuery = new StringBuilder();
        showKeyboard();
        backToLetters();                   // updateSuggestions → refreshEmojiSearch (emojiQuery allaqachon bor)
        view.setShift(KeyboardView.SHIFT_OFF);
        view.setTouchPrior(null, null);
        view.setTouch(touchOn, false);
        view.touchWordStart();
        refreshEmojiSearch();
    }

    /** Qidiruv natijasi: faol til kalitlari (Ўзбекча — o'zbek lotin jadvali), telefon ko'rsata oladigan emojilar, oxirgilar birinchi. */
    private void refreshEmojiSearch() {
        if (emojiQuery == null || candidates == null) return;
        LanguagePack lp = activePack();
        EmojiData.Filter filter = emojis != null ? emojiFilter : null;
        String file = searchFile(currentLang());
        if (!file.equals(searchKwFile)) loadSearchKw(file);      // til almashdi — o'sha tilning qidiruv jadvali
        EmojiKeywords skw = searchKw;
        EmojiKeywords kw = emojis == null ? null : skw != null ? skw : lp != null ? lp.emojiKw : null;   // ro'yxat yuklanmagan — filtr noma'lum
        String q = emojiQuery.toString();
        String[] r = EmojiSearch.search(kw, EmojiSearch.normalize(q, currentLang()), 6, filter, java.util.Arrays.asList(recentEmojis()));
        candidates.setEmojiSearch(q, r);
    }

    /** Qidiruv jadvali fayli: Ўзбекча — o'zbek lotin jadvali (Lang.emojiKw kabi). */
    private static String searchFile(Lang lang) { return lang.emojiKw.replace("emoji_kw_", "emoji_search_"); }

    /** Qidiruv jadvalini fonda yuklash; tugagach (shu fayl hali kerak bo'lsa) natija yangilanadi. Xato — takliflar jadvali qoladi. */
    private void loadSearchKw(final String file) {
        searchKwFile = file;
        searchKw = null;
        new Thread(new Runnable() {
            @Override public void run() {
                EmojiKeywords k = null;
                try (java.io.InputStream in = getAssets().open(file)) { k = EmojiKeywords.load(in); } catch (Exception ignored) {}
                final EmojiKeywords loaded = k;
                main.post(new Runnable() {
                    @Override public void run() {
                        if (loaded == null || !file.equals(searchKwFile)) return;
                        searchKw = loaded;
                        refreshEmojiSearch();
                    }
                });
            }
        }, "emoji-qidiruv").start();
    }

    /** Qidiruv yopildi — jadval xotiradan bo'shatiladi (keyingi 🔍 da qayta yuklanadi). */
    private void dropSearchKw() {
        searchKw = null;
        searchKwFile = null;
    }

    /** Qidiruv paytidagi tugma: harf/apostrof/böşliq — so'zga; ⌫ — oxirgi belgi (bo'sh — emoji paneli); Enter — harflar. */
    private void emojiSearchKey(Layouts.Key key) {
        int len = emojiQuery.length();
        switch (key.code) {
            case Layouts.CHAR: {
                String t = key.text;
                if (t == null || t.length() != 1 || len >= EmojiSearch.MAX_QUERY) return;
                char ch = t.charAt(0);
                if (!Character.isLetter(ch) && !Engine.isApostrophe(ch)) return;   // raqam, tinish belgisi — e'tiborsiz
                emojiQuery.append(Character.toLowerCase(ch));
                break;
            }
            case Layouts.SPACE:
                if (len == 0 || len >= EmojiSearch.MAX_QUERY || emojiQuery.charAt(len - 1) == ' ') return;
                emojiQuery.append(' ');
                break;
            case Layouts.DEL:
                if (len == 0) { endEmojiSearch(true); return; }
                emojiQuery.setLength(len - 1);
                break;
            case Layouts.ENTER: endEmojiSearch(false); return;
            case Layouts.EMOJI: endEmojiSearch(true); return;
            case Layouts.GLOBE: switchLanguage(); return;    // so'z yangi til bo'yicha qayta normallashadi
            default: return;                   // Shift, ?123, tahrirlash tugmalari — qidiruvda e'tiborsiz
        }
        refreshEmojiSearch();
    }

    /** Qidiruvni yopish: so'z tashlanadi; toPanel — emoji paneliga, aks holda harflarga (odatiy takliflar). */
    private void endEmojiSearch(boolean toPanel) {
        if (emojiQuery == null) return;
        emojiQuery = null;
        dropSearchKw();
        candidates.setEmojiSearch(null, null);
        view.setTouch(touchOn, learnField && prefs.getBoolean(Settings.LEARN, true));
        if (toPanel) showEmoji();
        else { updateAutoShift(); updateSuggestions(); }
    }

    /** Qidiruv natijasidagi emoji — panel emojisi kabi (onEmoji: D-018 "oxirgilar" qoidasi); qidiruv ochiq qoladi. */
    @Override
    public void onEmojiSearchPick(String emoji) {
        if (emojiQuery == null || !EmojiData.isEmoji(emoji)) return;
        onEmoji(emoji);
        refreshEmojiSearch();
    }

    @Override
    public void onEmojiSearchClose() { endEmojiSearch(true); }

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

    /** Keyingi yoqilgan til: Özbekça → Ўзбекча → Русский → English. */
    private void switchLanguage() {
        letters = nextLetters(false);
        applyConvert();
        prefs.edit().putString(Settings.LAYOUT, letters.id).apply();
        chainOk = false;
        ownStart = -1;
        loadLanguage(currentLang());
        view.setLayout(letters);
        logic.reset();
        updateSpaceLabel();
        updateSuggestions();
    }

    @Override
    public void onLongKey(Layouts.Key key) {
        if (emojiQuery != null && key.code == Layouts.CHAR) {   // qidiruvda vergulni bosib turish — emoji paneliga
            if (Layouts.EMOJI_HINT.equals(key.alt)) endEmojiSearch(true);
            return;
        }
        endProof(true);
        // Bo'sh joyni bosib turish (harflar sahifasida, bir nechta til yoqilgan bo'lsa) — til almashadi (D-042);
        // bitta til yoki belgilar sahifasi — klaviatura tanlash oynasi (boshqa klaviaturaga o'tish yo'li doim bor)
        if (key.code == Layouts.SPACE && onLetters() && Settings.enabledLangs(prefs).size() > 1) {
            switchLanguage();
            return;
        }
        if (key.code == Layouts.SPACE || key.code == Layouts.GLOBE) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
            return;
        }
        if (key.code == Layouts.CHAR && Layouts.EMOJI_HINT.equals(key.alt)) {   // vergulni bosib turish
            showEmoji();
            return;
        }
    }

    /** Uzoq bosish oynasidan tanlangan variant (s → ş, e → é …). */
    @Override
    public void onMoreKey(Layouts.Key key, String t) {
        if (emojiQuery != null) { emojiSearchKey(new Layouts.Key(Layouts.CHAR, t, null, 1f)); return; }   // ş, é … — so'zga
        endProof(true);
        convOrig = null;
        candidates.setHint(null);
        candidates.setChoices(null);
        autoSpace = false;
        if (isWordChar(t)) onWordCharTyped();
        else if (isSeparator(t)) { learnCurrentWord(); endChain(endsSentence(t)); }
        else { tainted = true; chainOk = false; lastKeyTime = SystemClock.uptimeMillis(); }
        logic.typeText(editor, cyrToLatin(applyShift(t)));
        afterCharTyped();
    }

    /**
     * Kirill → lotin rejimi: bosilgan kirill harf o'rniga lotin matn (Тошкент → Toşkent). Qoidalar — Transliterator
     * ("Aa" konvertor bilan bir joyda). Kursordan oldingi 1 belgi o'qiladi (е → ye/e, ц → ts/s, сҳ → s'h).
     */
    private String cyrToLatin(String t) {
        if (!cyrLatinActive() || t.length() != 1 || !Transliterator.isCyrillic(t.charAt(0))) return t;
        InputConnection ic = getCurrentInputConnection();
        CharSequence b = ic == null || selStart != selEnd ? null : ic.getTextBeforeCursor(1, 0);
        char prev = b == null || b.length() == 0 ? 0 : b.charAt(0);
        String lat = Transliterator.typed(prev, t.charAt(0), view.getShift() == KeyboardView.SHIFT_LOCK);
        return tutuq ? lat.replace('\'', Transliterator.TUTUQ) : lat;   // ъ, s'h — rasmiy tutuq belgisi
    }

    @Override
    public void onDeleteRepeat() {
        if (emojiQuery != null) {          // qidiruvda ⌫ bosib turilsa — so'z o'chadi (bo'sh bo'lsa — hech narsa)
            if (emojiQuery.length() > 0) { emojiQuery.setLength(emojiQuery.length() - 1); refreshEmojiSearch(); }
            return;
        }
        endProof(true);
        convOrig = null;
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
