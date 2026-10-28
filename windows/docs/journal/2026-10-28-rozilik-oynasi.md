# 2026-10-28 · Rozilik oynasi (W-006 → W-008) va va'da matnlari
Bog'liq: [[STATE]] · [[DECISIONS]] · [[design/consent-dialog]] · [[STORE-READINESS]] · [[journal/2026-10-28-msix-prototip-siyosat]]

- **So'rov:** birinchi ishga tushishda rozilik oynasi; "Roziman"siz hook yoqilmaydi; "parolda ishlamaydi" va'dasini kod kafolatlay
  oladigan darajaga keltirish.
- **Hajm:** katta — dizayn foydalanuvchiga ko'rsatildi, tasdiqlandi (W-008): matn, "Çiqiş" → Run o'chadi, `/S /CONSENT=1`, aloqa email.
- **Kod (developer):** `src/consent.c/.h` (sof `consent_plan`), `main.c` (`app_start` — hook/UIA/timer/hotkey/tray faqat rozilikdan
  keyin; `hooks_install` guard; tray "Rozilikni qaytarib oliş va çiqiş"), `res/app.rc` DIALOGEX, `resource.h`, `setup.nsi`
  (`/CONSENT=1`, Welcome/Finish matni, uninstall `$INSTDIR\settings.ini`), `README.md` (Maxfiylik bo'limi, halol parol matni), `build.sh`.
- **Aylanishlar:**
  1. tester PASS (37/37, 190/190; mustaqil `test_consent_edge` 656/656), privacy-guard o'tadi (3 PAST).
  2. Foydalanuvchi: matnda Enter rozilik bermasin, default tugma yo'q. Dispetcher qo'shimcha topdi: IDOK default-ID va Alt+R
     mnemonikasi. Tuzatish: `IDC_CONSENT_YES` (IDOK emas), mnemonikasiz, `ES_WANTRETURN`; tester kuzatuvlari — rozilikkacha
     WM_COMMAND faqat EXIT/RULES (REVOKE ham bloklandi), `g_closing` poygasi yopildi. tester PASS, privacy-guard o'tadi (1 O'RTA:
     mnemonikasiz tugmada Alt+R ehtimoli).
  3. Dispetcher: `consent_proc` da `GetFocus() == Roziman` sharti (sichqoncha tugmaga fokus beradi, mnemonika bermaydi).
     Docker: 37/37 · 190/190 · 656/656, exe 133 120 B, DLL o'zgarmagan.
- **Testlar:** avtomatik — yuqorida. **Qo'lda — tekshirilmagan:** M1–M8, M15 (Enter/Alt+R matnda → hech narsa; Tab → Roziman →
  Space/Enter → rozilik; sichqoncha → rozilik; Esc/X/Alt+Q → rad), M16 (DPI), M17 (qaytarib olish) — [[design/consent-dialog]].
- **Ochiq (PAST):** `settings_path()` rozilikdan oldin bo'sh `%APPDATA%\YangiAlifbo` papkasini yaratadi; APPDATA bo'lmasa
  `/CONSENT=1` ishlamaydi (fail-closed). Siyosat loyihasidagi rozilik qatori endi `Consent` kaliti bilan tasdiqlanishi mumkin.
