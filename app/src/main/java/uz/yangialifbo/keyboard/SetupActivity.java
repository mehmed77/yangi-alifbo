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
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Sozlash ekrani: klaviaturani yoqish, xavfsizlik holati, sozlamalar. */
public final class SetupActivity extends Activity {

    private float dp;
    private boolean night;
    private int textColor, mutedColor, cardColor, okColor, warnColor;
    private TextView step1Status, step2Status, securityList;
    private Button step1Btn, step2Btn, clearBtn, clearEmojiBtn;
    private TextView learnedInfo;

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

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(night ? 0xFF16181B : 0xFFF1F3F6);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (16 * dp);
        root.setPadding(p, (int) (24 * dp), p, (int) (32 * dp));
        scroll.addView(root);

        TextView title = text("Yangi alifbo klaviaturasi", 24, true, textColor);
        root.addView(title);
        root.addView(text("Odatdagidek yozing: sh → ş, ch → ç, o' → ö, g' → ğ", 15, false, mutedColor));

        // 1-qadam
        LinearLayout c1 = card(root);
        c1.addView(text("1. Klaviaturani yoqing", 17, true, textColor));
        step1Status = text("", 14, false, mutedColor);
        c1.addView(step1Status);
        c1.addView(text("Android barça klaviaturalar uçun standart ogohlantiriş körsatadi (\"yozilgan matnni yiğişi mumkin\"). "
                + "Bu klaviaturada Internet ruxsati umuman yöq, şuning uçun matn telefondan çiqa olmaydi.", 13, false, mutedColor));
        step1Btn = button("Sozlamalarni oçiş", new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS));
                } catch (android.content.ActivityNotFoundException ex) {
                    // Ayrim qurilmalarda bu ekran yo'q — umumiy sozlamalarni ochamiz
                    try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); } catch (Exception ignored) {}
                }
            }
        });
        c1.addView(step1Btn);

        // 2-qadam
        LinearLayout c2 = card(root);
        c2.addView(text("2. Asosiy klaviatura qiling", 17, true, textColor));
        step2Status = text("", 14, false, mutedColor);
        c2.addView(step2Status);
        step2Btn = button("Klaviaturani tanlaş", new View.OnClickListener() {
            @Override public void onClick(View v) {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.showInputMethodPicker();
            }
        });
        c2.addView(step2Btn);

        // 3-qadam: sinov
        LinearLayout c3 = card(root);
        c3.addView(text("3. Sinab köring", 17, true, textColor));
        EditText test = new EditText(this);
        test.setHint("Masalan: Toshkent shahri, o'zbek tili, choy");
        test.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        test.setMinLines(2);
        c3.addView(test);

        // Xavfsizlik
        LinearLayout c4 = card(root);
        c4.addView(text("Xavfsizlik", 17, true, textColor));
        securityList = text("", 14, false, textColor);
        securityList.setLineSpacing(4 * dp, 1f);
        c4.addView(securityList);

        final SharedPreferences prefs = Settings.prefs(this);

        // Tillar
        LinearLayout cl = card(root);
        cl.addView(text("Tillar", 17, true, textColor));
        cl.addView(text("🌐 tugmasi faqat belgilangan tillar orasida almaşadi", 13, false, mutedColor));
        addLanguageChecks(cl, prefs);
        cl.addView(toggle(prefs, Settings.CYR_TO_LAT, false,
                "Kirillda yozing — yangi lotinda çiqsin (Ўзбекча klaviaturasida: Тошкент → Toşkent)"));

        // Ko'rinish
        LinearLayout cv = card(root);
        cv.addView(text("Körinişi", 17, true, textColor));
        cv.addView(text("Mavzu", 14, true, mutedColor));
        cv.addView(themeChooser(prefs));
        cv.addView(toggle(prefs, Settings.NUMBER_ROW, true, "Raqamlar qatori (1 2 3 … 0 alohida qatorda)"));
        cv.addView(toggle(prefs, Settings.TOOLBAR, true, "Asboblar paneli (taklif yöq paytda: emoji, tahrirlaş, bir qöl rejimi)"));
        cv.addView(toggle(prefs, Settings.KEY_PREVIEW, true, "Bosilgan harfni kattalaştirib körsatiş"));

        // Sozlamalar
        LinearLayout c5 = card(root);
        c5.addView(text("Sozlamalar", 17, true, textColor));
        c5.addView(toggle(prefs, Settings.AUTO_CONVERT, true, "Avtomatik almaştiriş (sh → ş …)"));
        c5.addView(toggle(prefs, Settings.SUGGEST, true, "Özbekça söz takliflari"));
        c5.addView(toggle(prefs, Settings.CORRECT, true, "Xato yozilgan sözni tuzatiş taklifi (avtomatik almaştirmaydi)"));
        c5.addView(toggle(prefs, Settings.LEARN, true, "Köp yozadigan sözlarimni eslab qoliş va birinçi taklif qiliş"));
        c5.addView(toggle(prefs, Settings.LEARN_PHRASES, true, "Köp yozadigan iboralarimni eslab qoliş (keyingi sözni başorat qiliş)"));
        c5.addView(toggle(prefs, Settings.DOUBLE_SPACE, true, "Ikki marta böşliq — nuqta"));
        c5.addView(toggle(prefs, Settings.BLOCK_RUDE, true, "Qöpol va behayo sözlarni taklif qilmaslik"));
        learnedInfo = text("", 13, false, mutedColor);
        c5.addView(learnedInfo);
        clearBtn = button("Eslab qolingan sözlar va iboralarni öçiriş", new View.OnClickListener() {
            @Override public void onClick(View v) {
                // Har til alohida: qaysi tilniki öçirilsin (oxirgisi — hammasi)
                final String[] items = new String[Lang.ALL.length + 1];
                for (int i = 0; i < Lang.ALL.length; i++) items[i] = Lang.ALL[i].name;
                items[Lang.ALL.length] = "Barça tillar";
                new android.app.AlertDialog.Builder(SetupActivity.this)
                        .setTitle("Qaysi tilda eslab qolinganlarni öçiriş?")
                        .setItems(items, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                confirmClear(which < Lang.ALL.length ? Lang.ALL[which] : null, items[which]);
                            }
                        })
                        .setNegativeButton("Bekor qiliş", null)
                        .show();
            }
        });
        c5.addView(clearBtn);
        clearEmojiBtn = button("Oxirgi emojilarni tozalaş", new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().remove(Settings.EMOJI_RECENT).apply();
                refresh();
            }
        });
        c5.addView(clearEmojiBtn);
        c5.addView(toggle(prefs, Settings.BACKSPACE_UNDO, true, "Backspace bilan bekor qiliş (show, check uçun)"));
        c5.addView(toggle(prefs, Settings.AUTO_CAPS, true, "Gap boşida bosh harf"));
        c5.addView(toggle(prefs, Settings.HAPTICS, true, "Bosganda tebraniş"));

        // Qoidalar
        LinearLayout c6 = card(root);
        c6.addView(text("Qoidalar", 17, true, textColor));
        c6.addView(text(
                "• sh → ş,  ch → ç,  o' → ö,  g' → ğ  (bosh harflar ham)\n"
              + "• ö ğ ş ç tugmalari klaviaturada alohida ham bor\n"
              + "• Inglizça söz (show): harf almaşgandan keyin darhol ⌫ bosing yoki 🌐 bilan English'ga öting\n"
              + "• Tutuq bilan yozilgan söz özgarmaydi: Is'hoq\n"
              + "• 🌐 — Özbekça → Ўзбекча → Русский → English (sozlamada keraksizini öçiriş mumkin);  böşliqni bosib turiş — boşqa klaviatura\n"
              + "• Tugmani bosib turiş — qöşimça belgilar oynasi (s → # ş ś, e → ~ é è …): barmoqni surib tanlang\n"
              + "• Böşliqni çapga-öngga suriş — kursor siljiydi\n"
              + "• Taklif yöq paytda yuqorida asboblar paneli: emoji, tahrirlaş (strelkalar, belgilaş, nusxa, qöyiş), "
              + "bir qöl rejimi, sozlamalar\n"
              + "• Özbekça yozganda yuqorida söz takliflari çiqadi — bosing, söz va böşliq qöşiladi\n"
              + "• Siz köp yozadigan sözlar takliflarda birinçi turadi\n"
              + "• Böşliqdan keyin keyingi söz başorat qilinadi — tanlab, butun gapni yozib ketaverişingiz mumkin\n"
              + "• Taklifdan keyin vergul yoki nuqta bossangiz, ortiqça böşliq özi olib taşlanadi\n"
              + "• Taklifni bosib turiş — u söz boşqa taklif qilinmaydi\n"
              + "• Söz xato yozilsa, takliflar örtasida tuzatilgan söz çiqadi — bosilsa almaşadi (özi almaştirmaydi)\n"
              + "• Vergulni bosib turiş yoki belgilar sahifasidagi 🙂 — emoji paneli",
                14, false, textColor));

        // Manbalar va litsenziyalar
        LinearLayout c7 = card(root);
        c7.addView(text("Manbalar va mualliflar", 17, true, textColor));
        c7.addView(text(
                "Özbekça:\n"
              + "• Uzbek Corpus Sample — E. Kuriyozov (CC BY 4.0)\n"
              + "• Uzbek sentiment dataset — E. Kuriyozov va boşq.\n"
              + "• UzLiB — Tahrirchi (MIT)\n"
              + "• uz-hunspell imlo luğati (lotin va kirill) — u2b3k (GPL-3.0)\n"
              + "Ўзбекча:\n"
              + "• Leipzig Corpora Collection, uzb_community_2017 — D. Goldhahn, T. Eckart, U. Quasthoff (LREC 2012), CC BY\n"
              + "Русский va English:\n"
              + "• wordfreq — Robyn Speer (CC BY-SA 4.0); içida SUBTLEX mualliflari, OpenSubtitles va Google Books ma'lumotlari\n"
              + "• OPUS OpenSubtitles v2024 — P. Lison, J. Tiedemann (LREC 2016); matnlar: opensubtitles.org\n"
              + "• Tatoeba — tatoeba.org (CC BY 2.0 FR)\n"
              + "• Qöpol sözlar: LDNOOBW (CC BY 4.0); ruscha özaklar — python-obscene-words-filter (MIT) yondaşuvi asosida\n"
              + "Ilova içiga faqat söz röyxatlari va söz juftlari sanoği kiritilgan, gaplarning özi emas. "
              + "Özbekça sözlar yangi alifboga ötkazilgan. Hosila luğat va iboralar fayllari — CC BY-SA 4.0.", 13, false, mutedColor));

        String ver = "";
        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
        TextView footer = text("Versiya " + ver + " · bepul · ataylab internetsiz", 12, false, mutedColor);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, (int) (16 * dp), 0, 0);
        root.addView(footer);

        setContentView(scroll);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) refresh();          // klaviatura tanlash oynasi yopilganda
    }

    private void refresh() {
        boolean enabled = isEnabled(), current = isCurrent();
        step1Status.setText(enabled ? "✓ Yoqilgan" : "Hali yoqilmagan");
        step1Status.setTextColor(enabled ? okColor : warnColor);
        step1Btn.setVisibility(enabled ? View.GONE : View.VISIBLE);
        step2Status.setText(current ? "✓ Asosiy klaviatura" : "Hali tanlanmagan");
        step2Status.setTextColor(current ? okColor : warnColor);
        step2Btn.setEnabled(enabled);
        step2Btn.setVisibility(current ? View.GONE : View.VISIBLE);
        securityList.setText(securityReport());
        // Har til uchun alohida fayl (shaxsiy_sozlar.dat, shaxsiy_sozlar_ru.dat …)
        StringBuilder info = new StringBuilder();
        int all = 0;
        for (Lang l : Lang.ALL) {
            PersonalWords pw = PersonalWords.get(getNoBackupFilesDir(), KeystoreCodec.get(), l.personalSuffix);
            int n = pw.size(), h = pw.hiddenCount();
            int ph = PersonalPhrases.get(getNoBackupFilesDir(), KeystoreCodec.get(), l.personalSuffix).size();
            all += n + h + ph;
            if (n + h + ph == 0 && l != Lang.UZ) continue;
            if (info.length() > 0) info.append('\n');
            info.append(l.name).append(": ").append(n).append(" ta söz, ").append(ph).append(" ta ibora");
            if (h > 0) info.append(", yaşirilgan: ").append(h);
        }
        info.append(KeystoreCodec.status() == 0 ? "\nŞifrlangan, faqat şu telefonda" : "\nFaqat şu telefonda");
        learnedInfo.setText("Eslab qolingan:\n" + info);
        clearBtn.setEnabled(all > 0);
        clearEmojiBtn.setEnabled(EmojiRecents.parse(Settings.prefs(this).getString(Settings.EMOJI_RECENT, null)).size() > 0);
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
        sb.append("✓ Parol, email, manzil maydonlarida va inkognito rejimida sözlar eslab qolinmaydi\n");
        sb.append("✓ Emoji panelida faqat oxirgi 32 ta emojining özi eslab qolinadi (inkognito, parol, email maydonlarida — yöq)\n");
        sb.append("✓ Söz takliflari telefonning özida: 124 000 sözli luğat ilova içida\n");
        sb.append("✓ Parol, email va manzil maydonlarida matn öqilmaydi\n");
        sb.append("✓ Bufer (clipboard) öqilmaydi — nusxa va qöyişni ilovaning özi bajaradi\n");
        sb.append("• «Aa» tugmasi bosilgandagina maydondagi matnni yangi alifboga ögiradi; matn saqlanmaydi\n");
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

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (16 * dp);
        c.setPadding(p, (int) (12 * dp), p, (int) (12 * dp));
        GradientDrawable g = new GradientDrawable();
        g.setColor(cardColor);
        g.setCornerRadius(14 * dp);
        c.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (14 * dp);
        parent.addView(c, lp);
        return c;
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
        for (int i = 0; i < Lang.ALL.length; i++) {
            CheckBox b = new CheckBox(this);
            b.setText(Lang.ALL[i].name);
            b.setTextColor(textColor);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            b.setChecked(on.contains(Lang.ALL[i].id));
            boxes[i] = b;
            parent.addView(b);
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

    /** Mavzu tanlash: tanlangani darhol saqlanadi, klaviatura keyingi oçilişda yangi ranglarda. */
    private RadioGroup themeChooser(final SharedPreferences prefs) {
        RadioGroup g = new RadioGroup(this);
        String cur = prefs.getString(Settings.THEME, Theme.AUTO);
        for (int i = 0; i < Theme.ALL.length; i++) {
            final String id = Theme.ALL[i][0];
            if (Theme.DYNAMIC.equals(id) && Build.VERSION.SDK_INT < 31) continue;   // Material You — Android 12+
            RadioButton b = new RadioButton(this);
            b.setId(View.generateViewId());
            b.setText(Theme.ALL[i][1]);
            b.setTextColor(textColor);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            b.setPadding(b.getPaddingLeft(), (int) (6 * dp), 0, (int) (6 * dp));
            g.addView(b);
            if (id.equals(cur)) g.check(b.getId());
            b.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton v, boolean on) {
                    if (on) prefs.edit().putString(Settings.THEME, id).apply();
                }
            });
        }
        return g;
    }

    private Switch toggle(final SharedPreferences prefs, final String key, boolean def, String label) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextColor(textColor);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        s.setPadding(0, (int) (10 * dp), 0, (int) (10 * dp));
        s.setChecked(prefs.getBoolean(key, def));
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) { prefs.edit().putBoolean(key, on).apply(); }
        });
        return s;
    }
}
