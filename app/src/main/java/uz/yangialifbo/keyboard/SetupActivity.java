package uz.yangialifbo.keyboard;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Sozlash ekrani — ixcham: yoqish (kerak bo'lsagina), tillar, yozish, ko'rinish, eslab qolish.
 * Maxfiylik holati (haqiqiy tekshiruv) va manbalar — pastki qatordagi havolalarda.
 */
public final class SetupActivity extends Activity {

    private float dp;
    private boolean night;
    private int textColor, mutedColor, cardColor, okColor, warnColor, accentColor;
    private LinearLayout setupCard;
    private TextView setupStatus, learnedInfo, privacyLink, spellStatus;
    private Button setupBtn, viewBtn, clearBtn, clearEmojiBtn;

    // "Klaviatura nimani biladi" (1.8.0 F3): ma'lumot faqat oyna ochiqligida xotirada, fonga o'tganda tashlanadi
    private boolean visible;
    private int learnedSeq;                                 // yopilgandan keyin kelgan fon natijasi tashlanadi
    private android.app.AlertDialog learnedDialog, learnedConfirm, chooseDialog;   // chooseDialog — til tanlash (chooseView)
    private Lang learnedLang;
    private java.util.List<PersonalWords.Item> learnedWords;
    private java.util.List<PersonalPhrases.Item> learnedPhrases;
    private java.util.List<String> learnedHidden;
    private boolean learnedWordsFailed, learnedPhrasesFailed;
    private final java.util.List<LearnedList.Row> learnedRows = new java.util.ArrayList<>();   // null — bo'lim sarlavhasi
    private final java.util.List<String> learnedLabels = new java.util.ArrayList<>();
    private android.widget.ArrayAdapter<String> learnedAdapter;
    private android.widget.EditText learnedSearch;
    private TextView learnedStatus, learnedEmpty;
    private final android.os.Handler learnedHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable learnedFilter = new Runnable() {
        @Override public void run() { fillLearned(); }
    };

    @Override
    protected void onCreate(Bundle b) {
        night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        setTheme(night ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(b);
        dp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, getResources().getDisplayMetrics());
        textColor = night ? 0xFFEDEFF2 : 0xFF1B1D21;
        mutedColor = night ? 0xFF9AA0A8 : 0xFF5F6670;
        cardColor = night ? 0xFF24272C : 0xFFFFFFFF;
        okColor = night ? 0xFF6FCF7F : 0xFF1E7B34;
        warnColor = night ? 0xFFFFB454 : 0xFFB45309;
        accentColor = night ? 0xFF8AB4F8 : 0xFF1A73E8;
        final SharedPreferences prefs = Settings.prefs(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        int bg = night ? 0xFF16181B : 0xFFF1F3F6;
        scroll.setBackgroundColor(bg);
        getWindow().setStatusBarColor(bg);
        // Ochiq fonda holat paneli belgilari qora (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR, API 23)
        if (!night && Build.VERSION.SDK_INT >= 23) getWindow().getDecorView().setSystemUiVisibility(0x2000);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (16 * dp);
        root.setPadding(p, (int) (20 * dp), p, (int) (24 * dp));
        scroll.addView(root);

        root.addView(text("Yangi alifbo", 22, true, textColor));

        // Yoqish — faqat klaviatura hali yoqilmagan yoki tanlanmagan bo'lsa
        setupCard = card(root, null);
        setupStatus = text("", 15, true, warnColor);
        setupCard.addView(setupStatus);
        setupBtn = button("", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!isEnabled()) {
                    try {
                        startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS));
                    } catch (android.content.ActivityNotFoundException ex) {
                        // Ayrim qurilmalarda bu ekran yo'q — umumiy sozlamalarni ochamiz
                        try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); } catch (Exception ignored) {}
                    }
                } else {
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) imm.showInputMethodPicker();
                }
            }
        });
        setupCard.addView(setupBtn);

        LinearLayout langs = card(root, "Tillar");
        addLanguageChecks(langs, prefs);
        langs.addView(toggle(prefs, Settings.CYR_TO_LAT, false, "Ўзбекча kirillda yozib, lotinda çiqariş"));

        LinearLayout typing = card(root, "Yozish");
        typing.addView(toggle(prefs, Settings.AUTO_CONVERT, true, "sh → ş, ch → ç avtomatik"));
        typing.addView(toggle(prefs, Settings.TUTUQ, true, "Tutuq belgisi: ma'no → maʼno"));
        typing.addView(hintsToggle(prefs));
        typing.addView(toggle(prefs, Settings.SUGGEST, true, "Söz takliflari"));
        typing.addView(toggle(prefs, Settings.CORRECT, true, "Xato sözni tuzatiş taklifi"));
        typing.addView(toggle(prefs, Settings.AUTO_CAPS, true, "Gap boşida bosh harf"));
        typing.addView(toggle(prefs, Settings.DOUBLE_SPACE, true, "Ikki böşliq — nuqta"));
        typing.addView(toggle(prefs, Settings.SPACE_CURSOR, true, "Böşliqni surib kursorni siljitiş"));
        typing.addView(toggle(prefs, Settings.TOUCH_MODEL, true, "Aqlli tegiş"));
        typing.addView(toggle(prefs, Settings.GESTURE, false, "Surib yoziş (beta)"));
        typing.addView(text("Barmoqni harflar ustidan suring. Barmoq izi saqlanmaydi; surilgan söz oddiy yozilgan söz kabi eslab qolinadi (eslab qoliş yoqiq bölsa).", 13, false, mutedColor));
        typing.addView(toggle(prefs, Settings.BACKSPACE_UNDO, true, "⌫ bilan almaştirişni bekor qiliş"));
        typing.addView(toggle(prefs, Settings.BLOCK_RUDE, true, "Qöpol sözlarni taklif qilmaslik"));

        // Tizim imlo tekshiruvi (D-032): boshqa ilovalarda ham, boshqa klaviatura bilan yozilganda ham
        typing.addView(text("Imlo tekşiruvi (boşqa ilovalarda ham)", 15, false, textColor));
        spellStatus = text("", 13, false, mutedColor);
        typing.addView(spellStatus);
        typing.addView(linkButton("Imlo tekşiruvini yoqiş", new View.OnClickListener() {
            @Override public void onClick(View v) { openSpellSettings(); }
        }));

        LinearLayout look = card(root, "Körinişi");
        look.addView(themeRow(prefs));
        look.addView(sizeRow(prefs));
        look.addView(toggle(prefs, Settings.NUMBER_ROW, true, "Raqamlar qatori"));
        look.addView(toggle(prefs, Settings.TOOLBAR, true, "Asboblar paneli"));
        look.addView(toggle(prefs, Settings.KEY_PREVIEW, true, "Bosilgan harfni kattalaştiriş"));
        look.addView(toggle(prefs, Settings.HAPTICS, true, "Tebraniş"));
        addEasyTyping(look, prefs);

        LinearLayout learn = card(root, "Eslab qoliş");
        learn.addView(toggle(prefs, Settings.LEARN, true, "Köp yozadigan sözlarim"));
        learn.addView(toggle(prefs, Settings.LEARN_PHRASES, true, "Köp yozadigan iboralarim"));
        learnedInfo = text("", 13, false, mutedColor);
        learn.addView(learnedInfo);
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        viewBtn = linkButton("Köriş", new View.OnClickListener() {
            @Override public void onClick(View v) { chooseView(); }
        });
        viewBtn.setContentDescription("Klaviatura eslab qolgan sözlarni köriş");
        clearBtn = linkButton("Sözlarni öçiriş", new View.OnClickListener() {
            @Override public void onClick(View v) { chooseClear(); }
        });
        clearEmojiBtn = linkButton("Emojilarni tozalaş", new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().remove(Settings.EMOJI_RECENT).apply();
                refresh();
            }
        });
        actions.addView(viewBtn);
        actions.addView(clearBtn);
        actions.addView(clearEmojiBtn);
        learn.addView(actions);

        // Pastki qator: versiya · maxfiylik holati (haqiqiy tekshiruv) · manbalar (litsenziyalar atributsiyani talab qiladi)
        String ver = "";
        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, (int) (14 * dp), 0, 0);
        footer.addView(text(ver + "  ·  ", 12, false, mutedColor));
        privacyLink = text("", 12, false, okColor);
        privacyLink.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { info("Maxfiylik", securityReport()); }
        });
        footer.addView(privacyLink);
        footer.addView(text("  ·  ", 12, false, mutedColor));
        TextView sources = text("Manbalar", 12, false, accentColor);
        sources.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { info("Manbalar va mualliflar", SOURCES); }
        });
        footer.addView(sources);
        root.addView(footer);

        setContentView(scroll);
    }

    /** Lug'atlar va iboralar manbalari — CC BY / CC BY-SA / GPL atributsiya talabi (D-024). */
    private static final String SOURCES =
            "Özbekça:\n"
          + "• Uzbek Corpus Sample — E. Kuriyozov (CC BY 4.0)\n"
          + "• Uzbek sentiment dataset — E. Kuriyozov va boşq.\n"
          + "• UzLiB — Tahrirchi (MIT)\n"
          + "• uz-hunspell (lotin va kirill) — u2b3k (GPL-3.0)\n\n"
          + "Ўзбекча:\n"
          + "• Leipzig Corpora Collection, uzb_community_2017 — D. Goldhahn, T. Eckart, U. Quasthoff (LREC 2012), CC BY\n\n"
          + "Русский, English:\n"
          + "• wordfreq — Robyn Speer (CC BY-SA 4.0); SUBTLEX, OpenSubtitles, Google Books ma'lumotlari\n"
          + "• OPUS OpenSubtitles v2024 — P. Lison, J. Tiedemann (LREC 2016); opensubtitles.org\n"
          + "• Tatoeba — tatoeba.org (CC BY 2.0 FR)\n"
          + "• LDNOOBW (CC BY 4.0)\n\n"
          + "Emoji takliflari:\n"
          + "• Unicode CLDR emoji izohlari — Unicode, Inc. (Unicode License v3)\n\n"
          + "Ilovada faqat söz röyxatlari va söz juftlari sanoği bor, gaplarning özi emas. "
          + "Hosila luğat va iboralar fayllari — CC BY-SA 4.0.";

    @Override protected void onResume() { super.onResume(); refresh(); }

    @Override protected void onStart() { super.onStart(); visible = true; }

    // Eslab qolinganlar oynasi ilova fonga o'tganda (yoki boshqa oyna ustiga chiqqanda) yopiladi — yelkadan qarash, "oxirgi ilovalar"
    @Override protected void onPause() { closeLearned(); super.onPause(); }

    @Override protected void onStop() { visible = false; closeLearned(); super.onStop(); }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) refresh();          // klaviatura tanlash oynasi yopilganda
    }

    private void refresh() {
        boolean enabled = isEnabled(), current = isCurrent();
        setupCard.setVisibility(enabled && current ? View.GONE : View.VISIBLE);
        setupStatus.setText(!enabled ? "Klaviatura hali yoqilmagan" : "Asosiy klaviatura qilib tanlang");
        setupBtn.setText(!enabled ? "Yoqiş" : "Tanlaş");
        boolean internet = getPackageManager().checkPermission(Manifest.permission.INTERNET, getPackageName())
                == PackageManager.PERMISSION_GRANTED;
        privacyLink.setText(internet ? "⚠ Internet ruxsati bor" : "✓ Internetsiz, ruxsatsiz");
        privacyLink.setTextColor(internet ? warnColor : okColor);
        boolean spellOn = spellCheckerSelected();
        spellStatus.setText(spellOn
                ? "✓ Yoqilgan. Xato söz tagiga qizil çiziq tortiladi, bosilsa — tögri variantlar. Matn saqlanmaydi."
                : "Sozlamalar → Tizim → Til va kiritiş → Imlo tekşiruvi → «Yangi Alifbo». "
                  + "Samsung va ayrim telefonlarda bu band yaşirin bölişi mumkin — unda telefon özining tekşiruvi işlaydi.");
        spellStatus.setTextColor(spellOn ? okColor : mutedColor);
        clearEmojiBtn.setEnabled(EmojiRecents.parse(Settings.prefs(this).getString(Settings.EMOJI_RECENT, null)).size() > 0);
        // Shaxsiy fayllar (4 til × 2, Keystore orqali shifr ochiladi) — fon oqimida: sekin telefonda ekran qotmasin (ANR)
        final java.io.File dir = getNoBackupFilesDir();
        new Thread(new Runnable() {
            @Override public void run() {
                int words = 0, phrases = 0, hidden = 0;
                boolean failed = false;
                SecureFile.Codec codec = KeystoreCodec.get();
                for (Lang l : Lang.ALL) {
                    PersonalWords pw = PersonalWords.get(dir, codec, l.personalSuffix);
                    words += pw.size();
                    hidden += pw.hiddenCount();
                    PersonalPhrases pp = PersonalPhrases.get(dir, codec, l.personalSuffix);
                    phrases += pp.size();
                    failed |= pw.loadFailed() || pp.loadFailed();
                }
                final int w = words, ph = phrases, h = hidden;
                final boolean fail = failed;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        learnedInfo.setText(w + " ta söz, " + ph + " ta ibora"
                                + (KeystoreCodec.status() == 0 ? " · şifrlangan, faqat şu telefonda" : " · faqat şu telefonda"));
                        clearBtn.setEnabled(w + ph + h > 0);
                        viewBtn.setEnabled(w + ph + h > 0 || fail);   // o'qilmagan fayl — oynada sababi ko'rsatiladi
                    }
                });
            }
        }, "sozlash-sanoq").start();
    }

    /**
     * Tizimning imlo tekshiruvi sozlamasi. Ommaviy intent yo'q — avval AOSP ekrani, bo'lmasa til va kiritish, oxiri — umumiy
     * sozlamalar (Samsung kabi qurilmalarda band yashirin bo'lishi mumkin — ekranda tushuntirilgan).
     */
    private void openSpellSettings() {
        Intent[] tries = {
            new Intent(Intent.ACTION_MAIN).setClassName("com.android.settings", "com.android.settings.Settings$SpellCheckersSettingsActivity"),
            new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS),
            new Intent(android.provider.Settings.ACTION_SETTINGS),
        };
        for (Intent i : tries) {
            try { startActivity(i); return; } catch (Exception ignored) {}
        }
    }

    /** Tanlangan imlo tekshiruvi bizniki-mi. O'qib bo'lmasa (ayrim qurilmalarda yopiq) — false: yo'riqnoma ko'rsatiladi. */
    private boolean spellCheckerSelected() {
        try {
            String id = android.provider.Settings.Secure.getString(getContentResolver(), "selected_spell_checker");
            String on = android.provider.Settings.Secure.getString(getContentResolver(), "spell_checker_enabled");
            return id != null && id.startsWith(getPackageName() + "/") && !"0".equals(on);
        } catch (Exception e) {
            return false;
        }
    }

    private void chooseClear() {
        // Har til alohida: qaysi tilniki öçirilsin (oxirgisi — hammasi)
        final String[] items = new String[Lang.ALL.length + 1];
        for (int i = 0; i < Lang.ALL.length; i++) items[i] = Lang.ALL[i].name;
        items[Lang.ALL.length] = "Barça tillar";
        new android.app.AlertDialog.Builder(this)
                .setTitle("Qaysi tilda öçirilsin?")
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        confirmClear(which < Lang.ALL.length ? Lang.ALL[which] : null, items[which]);
                    }
                })
                .setNegativeButton("Bekor qiliş", null)
                .show();
    }

    // ---------- "Klaviatura nimani biladi" (1.8.0 F3): ko'rish, qidirish, bittalab o'chirish/qaytarish ----------
    // MAXFIYLIK: yangi o'qish/saqlash yo'q — klaviatura bilan umumiy PersonalWords/PersonalPhrases nusxasi (bir jarayon, get()
    // bir xil nusxani beradi — o'chirish klaviaturada darhol ko'rinadi, IME eski nusxani qayta yozib yubormaydi). Oyna FLAG_SECURE
    // (skrinshot, "oxirgi ilovalar" rasmi — qora), fonga o'tganda yopiladi va ro'yxatlar tashlanadi; log, nusxa, ulashish yo'q.

    /** Til tanlash: "Özbekça · 412 söz · 30 ibora" (sonlar fon oqimida — fayllar Keystore orqali ochiladi). */
    private void chooseView() {
        final java.io.File dir = getNoBackupFilesDir();
        final int seq = learnedSeq;     // onPause (bildirishnoma pardasi — onStop yo'q) closeLearned bilan oshiradi — natija tashlanadi
        new Thread(new Runnable() {
            @Override public void run() {
                SecureFile.Codec codec = KeystoreCodec.get();
                final String[] items = new String[Lang.ALL.length];
                for (int i = 0; i < Lang.ALL.length; i++) {
                    Lang l = Lang.ALL[i];
                    PersonalWords pw = PersonalWords.get(dir, codec, l.personalSuffix);
                    PersonalPhrases pp = PersonalPhrases.get(dir, codec, l.personalSuffix);
                    int ph = pp.size(), h = pw.hiddenCount();
                    items[i] = l.name + " · " + pw.size() + " söz" + (ph > 0 ? " · " + ph + " ibora" : "")
                            + (h > 0 ? " · " + h + " yaşirilgan" : "") + (pw.loadFailed() || pp.loadFailed() ? " · ⚠" : "");
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (seq != learnedSeq || !visible || isFinishing()) return;
                        if (chooseDialog != null && chooseDialog.isShowing()) chooseDialog.dismiss();
                        // Saqlanadi — fonga o'tganda closeLearned yopadi (WindowLeaked bo'lmasin)
                        final android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(SetupActivity.this)
                                .setTitle("Klaviatura nimani biladi")
                                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                                    @Override public void onClick(android.content.DialogInterface d, int which) { showLearned(Lang.ALL[which]); }
                                })
                                .setNegativeButton("Bekor qiliş", null)
                                .create();
                        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                            @Override public void onDismiss(android.content.DialogInterface d) { if (chooseDialog == dlg) chooseDialog = null; }
                        });
                        chooseDialog = dlg;
                        dlg.show();
                    }
                });
            }
        }, "sozlash-köriş").start();
    }

    /** Tanlangan til ro'yxatini fon oqimida oladi va oynani ochadi (ochiq bo'lsa — yangilaydi). */
    private void showLearned(final Lang lang) {
        final int seq = ++learnedSeq;
        final java.io.File dir = getNoBackupFilesDir();
        new Thread(new Runnable() {
            @Override public void run() {
                SecureFile.Codec codec = KeystoreCodec.get();
                PersonalWords pw = PersonalWords.get(dir, codec, lang.personalSuffix);
                PersonalPhrases pp = PersonalPhrases.get(dir, codec, lang.personalSuffix);
                final java.util.List<PersonalWords.Item> words = pw.items();
                final java.util.List<String> hidden = pw.hiddenList();
                final java.util.List<PersonalPhrases.Item> phrases = pp.items(PersonalPhrases.MAX_ENTRIES);
                final boolean wf = pw.loadFailed(), pf = pp.loadFailed();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (seq != learnedSeq || !visible || isFinishing()) return;   // oyna yopilgan — natija tashlanadi
                        learnedLang = lang;
                        learnedWords = words;
                        learnedHidden = hidden;
                        learnedPhrases = phrases;
                        learnedWordsFailed = wf;
                        learnedPhrasesFailed = pf;
                        if (learnedDialog == null) openLearnedDialog();
                        fillLearned();
                    }
                });
            }
        }, "sozlash-köriş").start();
    }

    private void openLearnedDialog() {
        int p = (int) (20 * dp);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(p, (int) (8 * dp), p, 0);
        learnedStatus = text("Fayl öqilmadi — öçiriş mumkin emas", 13, false, warnColor);
        learnedStatus.setVisibility(View.GONE);
        box.addView(learnedStatus);
        learnedSearch = new android.widget.EditText(this);
        learnedSearch.setHint("Qidiriş");
        learnedSearch.setSingleLine(true);
        // Qidiruv matni o'rganilmaydi va taklif qilinmaydi (filtr maydoni + IME_FLAG_NO_PERSONALIZED_LEARNING, API 26 — konstanta)
        learnedSearch.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_FILTER
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        learnedSearch.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI | 0x1000000);
        noAutofill(learnedSearch, 0x2);                 // IMPORTANT_FOR_AUTOFILL_NO
        learnedSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int n) {}
            @Override public void onTextChanged(CharSequence c, int a, int b, int n) {}
            @Override public void afterTextChanged(android.text.Editable e) {
                // katta ro'yxatda eski telefon qotmasin: yozish to'xtagach 150 ms dan keyin
                learnedHandler.removeCallbacks(learnedFilter);
                learnedHandler.postDelayed(learnedFilter, 150);
            }
        });
        box.addView(learnedSearch, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        learnedAdapter = new android.widget.ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, learnedLabels) {
            @Override public boolean areAllItemsEnabled() { return false; }
            @Override public boolean isEnabled(int i) { return i < learnedRows.size() && learnedRows.get(i) != null; }
            @Override public View getView(int i, View convert, android.view.ViewGroup parent) {
                TextView t = (TextView) super.getView(i, convert, parent);
                boolean header = !isEnabled(i);
                t.setTypeface(header ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                t.setTextColor(header ? accentColor : textColor);
                t.setTextIsSelectable(false);                  // matn tanlanmaydi, nusxa yo'q
                return t;
            }
        };
        android.widget.ListView list = new android.widget.ListView(this);
        list.setAdapter(learnedAdapter);
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override public void onItemClick(android.widget.AdapterView<?> parent, View v, int i, long id) {
                if (i < learnedRows.size() && learnedRows.get(i) != null) confirmLearned(learnedRows.get(i));
            }
        });
        box.addView(list, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (getResources().getDisplayMetrics().heightPixels * 0.5f)));
        learnedEmpty = text("", 15, false, mutedColor);
        learnedEmpty.setGravity(Gravity.CENTER);
        learnedEmpty.setPadding(0, (int) (24 * dp), 0, (int) (24 * dp));
        box.addView(learnedEmpty);
        list.setEmptyView(learnedEmpty);
        learnedDialog = new android.app.AlertDialog.Builder(this)
                .setTitle("Klaviatura nimani biladi — " + learnedLang.name)
                .setView(box)
                .setNegativeButton("Yopiş", null)
                .create();
        learnedDialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override public void onDismiss(android.content.DialogInterface d) { closeLearned(); }
        });
        // Skrinshot va "oxirgi ilovalar" rasmidan himoya — show() dan OLDIN
        learnedDialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        // FLAG_SECURE autofill tuzilmasini to'smaydi — butun oyna (ro'yxat ham) autofill xizmatiga berilmaydi (privacy-guard)
        noAutofill(learnedDialog.getWindow().getDecorView(), 0x8);   // IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        learnedDialog.show();
    }

    /** View.setImportantForAutofill (API 26) — android-23 jar bilan yig'iladi, shuning uchun reflection; eski Android'da autofill yo'q. */
    private static void noAutofill(View v, int mode) {
        if (Build.VERSION.SDK_INT < 26 || v == null) return;
        try {
            View.class.getMethod("setImportantForAutofill", int.class).invoke(v, mode);
        } catch (Throwable ignored) {
            // usul topilmasa — o'zgarish yo'q (ro'yxat baribir FLAG_SECURE ostida)
        }
    }

    /** Ro'yxatni qayta quradi (LearnedList — asosiy oqimda, 23 000 yozuv JDK'da ≤ 300 ms). */
    private void fillLearned() {
        if (learnedDialog == null || learnedLang == null) return;
        String filter = learnedSearch.getText().toString();
        java.util.List<LearnedList.Row> rows = LearnedList.build(learnedWords, learnedPhrases, learnedHidden, filter, learnedLang);
        int[] n = new int[3];
        for (LearnedList.Row r : rows) n[r.kind]++;
        String[] titles = {"Sözlar", "Iboralar", "Yaşirilgan"};
        learnedRows.clear();
        learnedLabels.clear();
        int last = -1;
        for (LearnedList.Row r : rows) {
            if (r.kind != last) {
                last = r.kind;
                learnedRows.add(null);
                learnedLabels.add(titles[r.kind] + " · " + n[r.kind]);
            }
            learnedRows.add(r);
            learnedLabels.add(LearnedList.label(r));
        }
        learnedAdapter.notifyDataSetChanged();
        boolean failed = learnedWordsFailed || learnedPhrasesFailed;
        learnedStatus.setVisibility(failed ? View.VISIBLE : View.GONE);
        learnedEmpty.setText(failed && rows.isEmpty() ? "Fayl öqilmadi — öçiriş mumkin emas"
                : filter.trim().length() > 0 ? "Topilmadi" : "Hali heç narsa eslab qolinmagan");
    }

    /** Element bosilganda: söz/ibora — "Öçiriş", yaşirilgan — "Qaytariş". */
    private void confirmLearned(final LearnedList.Row row) {
        boolean failed = row.kind == LearnedList.PHRASE ? learnedPhrasesFailed : learnedWordsFailed;
        if (failed) {
            android.widget.Toast.makeText(this, "Fayl öqilmadi — öçiriş mumkin emas", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        final boolean unhide = row.kind == LearnedList.HIDDEN;
        String msg = unhide ? "Bu söz yana taklif qilinadi."
                : row.kind == LearnedList.WORD ? "Söz va u qatnaşgan iboralar öçiriladi. Yana yozsangiz, qayta örganiladi."
                : "Bu ibora öçiriladi.";
        learnedConfirm = new android.app.AlertDialog.Builder(this)
                .setTitle(LearnedList.label(row))
                .setMessage(msg)
                .setPositiveButton(unhide ? "Qaytariş" : "Öçiriş", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) { applyLearned(row); }
                })
                .setNegativeButton("Bekor qiliş", null)
                .create();
        learnedConfirm.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        noAutofill(learnedConfirm.getWindow().getDecorView(), 0x8);
        learnedConfirm.show();
    }

    /** O'chirish/qaytarish — mavjud shifrlangan saqlash yo'li (save(): fon oqimi, atomar, Keystore ishlamasa yozilmaydi). */
    private void applyLearned(LearnedList.Row row) {
        learnedConfirm = null;
        if (learnedLang == null) return;               // oyna allaqachon yopilgan
        java.io.File dir = getNoBackupFilesDir();
        SecureFile.Codec codec = KeystoreCodec.get();
        PersonalWords pw = PersonalWords.get(dir, codec, learnedLang.personalSuffix);
        PersonalPhrases pp = PersonalPhrases.get(dir, codec, learnedLang.personalSuffix);
        boolean ok, phrasesLeft = false;
        if (row.kind == LearnedList.WORD) {
            ok = pw.remove(row.word);
            if (ok) {
                pw.save();
                // söz iboralardan ham ketadi (onHide dagi kabi); o'qilmagan ibora fayliga tegilmaydi
                if (!pp.loadFailed()) { pp.forget(row.word); pp.save(); } else phrasesLeft = true;
            }
        } else if (row.kind == LearnedList.PHRASE) {
            ok = pp.remove(row.ctx, row.word);
            if (ok) pp.save();
        } else {
            ok = pw.unhide(row.word);
            if (ok) pw.save();
        }
        // Halol xabar: Keystore ishlamasa save() diskka yozmaydi — o'zgarish faqat xotirada, ilova qayta ochilganda qaytadi
        String msg = !ok ? "Öçirib bölmadi" : row.kind == LearnedList.HIDDEN ? "Qaytarildi" : "Öçirildi";
        if (ok && KeystoreCodec.status() == 2) msg += " (faqat hozirgi seansda — şifrlaş kaliti işlamayapti)";
        if (ok && phrasesLeft) msg += " (iboralar fayli öqilmadi — undagi birikmalar qoldi)";
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show();
        showLearned(learnedLang);
        refresh();
    }

    /** Oynani yopadi va xotiradagi nusxani tashlaydi (fonga o'tganda ham). */
    private void closeLearned() {
        learnedSeq++;
        learnedHandler.removeCallbacks(learnedFilter);
        android.app.AlertDialog d = learnedDialog, c = learnedConfirm, ch = chooseDialog;
        learnedDialog = null;
        learnedConfirm = null;
        chooseDialog = null;
        learnedWords = null;
        learnedPhrases = null;
        learnedHidden = null;
        learnedLang = null;
        learnedRows.clear();
        learnedLabels.clear();
        if (learnedAdapter != null) learnedAdapter.notifyDataSetChanged();
        learnedAdapter = null;
        learnedSearch = null;
        learnedStatus = null;
        learnedEmpty = null;
        if (ch != null && ch.isShowing()) ch.dismiss();
        if (c != null && c.isShowing()) c.dismiss();
        if (d != null && d.isShowing()) d.dismiss();      // onDismiss → closeLearned qayta: hammasi allaqachon null
    }

    private void info(String title, CharSequence body) {
        new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(body).setPositiveButton("OK", null).show();
    }

    /** @param lang null — barça tillar */
    private void confirmClear(final Lang lang, String name) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Sözlarni öçiriş — " + name)
                .setMessage("Klaviatura eslab qolgan sözlar, iboralar va yaşirilgan takliflar öçiriladi. Davom etasizmi?")
                .setPositiveButton("Öçiriş", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        for (Lang l : Lang.ALL) {
                            if (lang != null && l != lang) continue;
                            PersonalWords.get(getNoBackupFilesDir(), KeystoreCodec.get(), l.personalSuffix).clear();
                            PersonalPhrases.get(getNoBackupFilesDir(), KeystoreCodec.get(), l.personalSuffix).clear();
                        }
                        refresh();
                    }
                })
                .setNegativeButton("Bekor qiliş", null)
                .show();
    }

    /** Xavfsizlik holatini ilovaning o'zidan tekshirib ko'rsatadi (va'da emas — haqiqiy tekshiruv). */
    private CharSequence securityReport() {
        PackageManager pm = getPackageManager();
        boolean internet = pm.checkPermission(Manifest.permission.INTERNET, getPackageName()) == PackageManager.PERMISSION_GRANTED;
        int requested = 0;
        try {
            PackageInfo pi = pm.getPackageInfo(getPackageName(), PackageManager.GET_PERMISSIONS);
            if (pi.requestedPermissions != null) requested = pi.requestedPermissions.length;
        } catch (Exception ignored) {}
        StringBuilder sb = new StringBuilder();
        sb.append(internet ? "⚠ Internet ruxsati bor!\n" : "✓ Internet ruxsati yöq — matn telefondan çiqa olmaydi\n");
        sb.append(requested == 0 ? "✓ Ilova heç qanday ruxsat sörmaydi\n" : "• Söralgan ruxsatlar: " + requested + "\n");
        sb.append("✓ Yozişmalar saqlanmaydi. Faqat köp yozgan sözlaringiz va qisqa söz birikmalari (2–3 söz) soni bilan saqlanadi\n");
        int ks = KeystoreCodec.status();
        sb.append(ks == 0 ? "✓ Ular AES-256 bilan şifrlangan, kalit telefonning Keystore'ida — faylni nusxalab ham öqib bölmaydi\n"
                : ks == 1 ? "• Bu qurilmada (Android 5) şifrlaş imkoni yöq — fayl faqat ilovaning yopiq papkasida\n"
                : "• Şifrlaş kaliti hozir işlamayapti — sözlar diskka yozilmaydi, faqat xotirada turadi\n");
        sb.append("✓ Bu sözlar zaxiraga ham, boşqa telefonga ham köçmaydi; istalgan payt öçiriş mumkin\n");
        sb.append("✓ Eslab qolinganlarni faqat şu ekranda körasiz (bittalab öçiriş mumkin); u skrinşotga tuşmaydi\n");
        sb.append("✓ Parol, email, manzil maydonlarida va inkognito rejimida sözlar eslab qolinmaydi\n");
        sb.append("✓ Emoji panelida faqat oxirgi 32 ta emojining özi eslab qolinadi (inkognito, parol, email maydonlarida — yöq)\n");
        sb.append("✓ Söz takliflari telefonning özida: 124 000 sözli luğat ilova içida\n");
        sb.append("✓ Imlo tekşiruvi (yoqilgan bölsa) boşqa ilovalar matnini faqat tekşiradi: saqlamaydi, örganmaydi, heç qayerga yubormaydi\n");
        sb.append("✓ Parol, email va manzil maydonlarida matn öqilmaydi\n");
        sb.append("✓ Bufer (clipboard) öqilmaydi — nusxa va qöyişni ilovaning özi bajaradi\n");
        sb.append("• «Aa» tugmasi bosilgandagina maydondagi matnni yangi alifboga (yoki Ўзбекча / eski lotinga) ögiradi; matn saqlanmaydi\n");
        sb.append("• «Aa» → Tekşiriş: faqat bosilganda matnni telefonning özida tekşiradi; topilgan xatolar faqat Tekşiriş yopilguncha xotirada, heç narsa saqlanmaydi va örganilmaydi (parol, email, manzil, raqam maydonlarida — yöq)\n");
        sb.append("✓ Surib yoziş (beta, standart öçiq): barmoq izi faqat xotirada va darhol öçiriladi; parol, email, manzil maydonlarida işlamaydi\n");
        sb.append("✓ Reklama va analitika yöq\n");
        sb.append("✓ Bulutli zaxiraga (backup) heç narsa çiqmaydi");
        return sb;
    }

    private boolean isEnabled() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm == null) return false;
        for (InputMethodInfo i : imm.getEnabledInputMethodList())
            if (getPackageName().equals(i.getPackageName())) return true;
        return false;
    }

    private boolean isCurrent() {
        String id = android.provider.Settings.Secure.getString(getContentResolver(),
                android.provider.Settings.Secure.DEFAULT_INPUT_METHOD);
        return id != null && id.startsWith(getPackageName() + "/");
    }

    // ---------- UI yordamchilari ----------
    private TextView text(String s, int sp, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, (int) (4 * dp), 0, (int) (4 * dp));
        return t;
    }

    /** Bo'lim: ustida kichik sarlavha (null — sarlavhasiz), ichida oq karta. */
    private LinearLayout card(LinearLayout parent, String title) {
        if (title != null) {
            TextView t = text(title, 13, true, accentColor);
            t.setPadding((int) (4 * dp), (int) (16 * dp), 0, (int) (4 * dp));
            parent.addView(t);
        }
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (16 * dp);
        c.setPadding(p, (int) (4 * dp), p, (int) (4 * dp));
        GradientDrawable g = new GradientDrawable();
        g.setColor(cardColor);
        g.setCornerRadius(14 * dp);
        c.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = title == null ? (int) (12 * dp) : 0;
        parent.addView(c, lp);
        return c;
    }

    /** Matnli tugma (fonsiz) — karta ichidagi ikkinchi darajali amallar. */
    private Button linkButton(String label, View.OnClickListener l) {
        Button btn = new Button(this, null, android.R.attr.borderlessButtonStyle);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextColor(accentColor);
        btn.setOnClickListener(l);
        return btn;
    }

    private Button button(String label, View.OnClickListener l) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setOnClickListener(l);
        return btn;
    }

    /** Har til uchun belgilash; kamida bittasi qoladi (oxirgisini olib bo'lmaydi). */
    private void addLanguageChecks(LinearLayout parent, final SharedPreferences prefs) {
        final CheckBox[] boxes = new CheckBox[Lang.ALL.length];
        java.util.Set<String> on = Settings.enabledLangs(prefs);
        LinearLayout row = null;
        for (int i = 0; i < Lang.ALL.length; i++) {
            if (i % 2 == 0) {                    // ikki ustun: Özbekça Ўзбекча / Русский English
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                parent.addView(row);
            }
            CheckBox b = new CheckBox(this);
            b.setText(Lang.ALL[i].name);
            b.setTextColor(textColor);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            b.setChecked(on.contains(Lang.ALL[i].id));
            boxes[i] = b;
            row.addView(b, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        for (final CheckBox b : boxes) {
            b.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton v, boolean checked) {
                    StringBuilder ids = new StringBuilder();
                    for (int i = 0; i < boxes.length; i++) {
                        if (!boxes[i].isChecked()) continue;
                        if (ids.length() > 0) ids.append(',');
                        ids.append(Lang.ALL[i].id);
                    }
                    if (ids.length() == 0) { b.setChecked(true); return; }   // klaviatura tilsiz qolmasin
                    prefs.edit().putString(Settings.LANGS, ids.toString()).apply();
                }
            });
        }
    }

    /** Mavzu: bitta qator ("Mavzu — Oçiq"), bosilsa tanlash oynasi. Klaviatura keyingi oçilişda yangi ranglarda. */
    private TextView themeRow(final SharedPreferences prefs) {
        final java.util.List<String[]> list = new java.util.ArrayList<>();
        for (String[] t : Theme.ALL)
            if (!(Theme.DYNAMIC.equals(t[0]) && Build.VERSION.SDK_INT < 31)) list.add(t);   // Material You — Android 12+
        final TextView row = text("", 15, false, textColor);
        row.setPadding(0, (int) (12 * dp), 0, (int) (12 * dp));
        final Runnable show = new Runnable() {
            @Override public void run() {
                String cur = prefs.getString(Settings.THEME, Theme.AUTO), name = list.get(0)[1];
                for (String[] t : list) if (t[0].equals(cur)) name = t[1];
                row.setText("Mavzu — " + name);
            }
        };
        show.run();
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String cur = prefs.getString(Settings.THEME, Theme.AUTO);
                String[] names = new String[list.size()];
                int sel = 0;
                for (int i = 0; i < names.length; i++) {
                    names[i] = list.get(i)[1];
                    if (list.get(i)[0].equals(cur)) sel = i;
                }
                new android.app.AlertDialog.Builder(SetupActivity.this)
                        .setTitle("Mavzu")
                        .setSingleChoiceItems(names, sel, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                prefs.edit().putString(Settings.THEME, list.get(which)[0]).apply();
                                show.run();
                                d.dismiss();
                            }
                        })
                        .show();
            }
        });
        return row;
    }

    /** Klaviatura ölçami: bitta qator ("Klaviatura ölçami — Örta"), bosilsa 4 variantli tanlash oynasi (KeySize). */
    private TextView sizeRow(final SharedPreferences prefs) {
        final TextView row = text("", 15, false, textColor);
        row.setPadding(0, (int) (12 * dp), 0, (int) (12 * dp));
        final Runnable show = new Runnable() {
            @Override public void run() {
                row.setText("Klaviatura ölçami — " + KeySize.name(prefs.getInt(Settings.KEY_SIZE, KeySize.DEFAULT)));
            }
        };
        show.run();
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String[] names = new String[KeySize.XL + 1];
                for (int i = 0; i < names.length; i++) names[i] = KeySize.name(i);
                int sel = KeySize.clamp(prefs.getInt(Settings.KEY_SIZE, KeySize.DEFAULT));
                new android.app.AlertDialog.Builder(SetupActivity.this)
                        .setTitle("Klaviatura ölçami")
                        .setSingleChoiceItems(names, sel, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                prefs.edit().putInt(Settings.KEY_SIZE, which).apply();
                                show.run();
                                d.dismiss();
                                android.widget.Toast.makeText(SetupActivity.this, "Klaviaturani oçib köring",
                                        android.widget.Toast.LENGTH_SHORT).show();
                            }
                        })
                        .show();
            }
        });
        return row;
    }

    /**
     * Oson yoziş (1.9.0 F2): uzoq bosish, tugma ovozi, sakrash filtri va bitta "Keksalar uçun" tugmasi. Sakrash filtri tez yozuvchining
     * qo'shaloq harfini yo'qotishi mumkin (TapEval), shuning uchun u faqat "Keksalar uçun" bilan yoqiladi — almashtirgichi faqat
     * yoqiq bo'lganda (öçiriş uçun) ko'rinadi. Katta şrift (fontScale ≥ 1.3) bo'lsa — bir qatorlik tavsiya (saqlanmaydi).
     */
    private void addEasyTyping(LinearLayout look, final SharedPreferences prefs) {
        look.addView(longPressRow(prefs));
        look.addView(toggle(prefs, Settings.KEY_SOUND, false, "Tugma ovozi"));
        if (prefs.getBoolean(Settings.TAP_FILTER, false))
            look.addView(toggle(prefs, Settings.TAP_FILTER, false, "Takroriy tegişni e'tiborsiz qoldiriş"));
        else if (getResources().getConfiguration().fontScale >= 1.3f)
            look.addView(text("Telefoningizda katta şrift — «Keksalar uçun» ni sinab köring", 13, false, mutedColor));
        Button elder = linkButton("Keksalar uçun", new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().putInt(Settings.KEY_SIZE, KeySize.XL).putString(Settings.THEME, Theme.CONTRAST)
                        .putInt(Settings.LONG_PRESS, 600).putBoolean(Settings.TAP_FILTER, true)
                        .putBoolean(Settings.KEY_SOUND, true).putBoolean(Settings.HAPTICS, true).apply();
                android.widget.Toast.makeText(SetupActivity.this, "Keksalar uçun sozlandi · har birini alohida özgartiriş mumkin",
                        android.widget.Toast.LENGTH_LONG).show();
                recreate();                  // qatorlar yangi qiymatlarni körsatsin
            }
        });
        elder.setContentDescription("Keksalar uçun: katta tugmalar, yuqori kontrast, uzoqroq bosiş, ovoz, takroriy tegiş filtri");
        look.addView(elder);
    }

    /** Uzoq bosiş: bitta qator ("Uzoq bosiş — Avto"), bosilsa 4 variantli tanlash oynasi (KeySize tanlovi uslubida). */
    private TextView longPressRow(final SharedPreferences prefs) {
        final TextView row = text("", 15, false, textColor);
        row.setPadding(0, (int) (12 * dp), 0, (int) (12 * dp));
        final Runnable show = new Runnable() {
            @Override public void run() {
                row.setText("Uzoq bosiş — " + TapFilter.longName(prefs.getInt(Settings.LONG_PRESS, TapFilter.LONG_AUTO)));
            }
        };
        show.run();
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final int[] choices = TapFilter.LONG_CHOICES;
                String[] names = new String[choices.length];
                int cur = prefs.getInt(Settings.LONG_PRESS, TapFilter.LONG_AUTO), sel = 0;
                for (int i = 0; i < choices.length; i++) {
                    names[i] = TapFilter.longName(choices[i]);
                    if (choices[i] == cur) sel = i;
                }
                new android.app.AlertDialog.Builder(SetupActivity.this)
                        .setTitle("Uzoq bosiş")
                        .setSingleChoiceItems(names, sel, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                prefs.edit().putInt(Settings.LONG_PRESS, choices[which]).apply();
                                show.run();
                                d.dismiss();
                            }
                        })
                        .show();
            }
        });
        return row;
    }

    /** O'rgatuvchi maslahatlar: qolgan soni > 0 bo'lsa yoqiq; yoqilsa — yana HINTS_DEFAULT marta. */
    private Switch hintsToggle(final SharedPreferences prefs) {
        // toggle() emas: HINTS_LEFT — son (getBoolean xato beradi)
        Switch s = new Switch(this);
        s.setText("Yangi alifbo maslahatlari (sh → ş · ⌫)");
        s.setTextColor(textColor);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        s.setPadding(0, (int) (8 * dp), 0, (int) (8 * dp));
        s.setChecked(prefs.getInt(Settings.HINTS_LEFT, Settings.HINTS_DEFAULT) > 0);
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                prefs.edit().putInt(Settings.HINTS_LEFT, on ? Settings.HINTS_DEFAULT : 0).apply();
            }
        });
        return s;
    }

    private Switch toggle(final SharedPreferences prefs, final String key, boolean def, String label) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextColor(textColor);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        s.setPadding(0, (int) (8 * dp), 0, (int) (8 * dp));
        s.setChecked(prefs.getBoolean(key, def));
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) { prefs.edit().putBoolean(key, on).apply(); }
        });
        return s;
    }
}
