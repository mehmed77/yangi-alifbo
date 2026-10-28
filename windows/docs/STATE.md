# STATE — Windows qismi (2026-10-28, kech)
Bog'liq: [[INDEX]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[STORE-READINESS]] · [[ARCHITECTURE]] · [[TESTING]] · oxirgi: [[journal/2026-10-28-bosqich-0]]

## Versiyalar
- Windows **1.0.0** (chiqqan, imzosiz). Chiqarilmagan: rozilik oynasi, MSIX prototipi, 0-bosqich (vektorlar, darvoza). Android 2.0 parallel sessiyada.
- Monorepo `E:\Yangi-Alifbo\windows\` (W-001) + ildizda `shared/` (W-009, Windows egasi). Store yo'li — **MSIX**, NSIS ham qoladi (W-004).

## Tayyor
- Jonli almashtirish, ⌫ bekor, Ctrl+Alt+U, tray; parol himoyasi (ES_PASSWORD + UIA); NSIS per-user, `/S`.
- **J1 Rozilik oynasi (W-008)** ✅ — foydalanuvchi qarori: MSIX sinovidagi oyna yetarli (installer yopişi, `/S /CONSENT=1`, Narrator/DPI — sinalmagan).
- **J2 MSIX prototipi** ✅ M0–M9: hook + SendInput paketda işlaydi; `windows.startupTask` manifest orqali işlaydi (kirişda oxirgi
  Enabled holati tiklanadi); `settings.ini` real `%APPDATA%` ga yoziladi → uninstall'dan keyin qoladi (Store 10.2.7 — 6-bosqich).
- **0-bosqich** ✅ (foydalanuvchi "davom" kutilmoqda): `shared/vectors/convert.tsv` 422 qator (W-013) + generator
  `tools/vectors/` (Android `Engine`/`Transliterator` faqat o'qiladi); `test_vectors` (live 175, keys 30; text 84, cyr 133 — 1-bosqichda);
  darvoza `tools/check_exe.sh` (W-014: importlar, delay, satrlar, manba, setup.nsi, ASLR/DEP; yiqilsa dist/ öçadi);
  `ARCHITECTURE.md`, `TESTING.md` (A1–A8 qo'lda audit), Android prompti `android-prompts/0.md`; audit → STORE-READINESS #20…#37.
- Testlar (Docker): test_engine 37/37 · consent 190/190 · consent_edge 656/656 · vectors qamrov OK · vectors_bad 8/8 ·
  darvoza ×2 OK · test_net_gate 8/8; exe 133 120 B; DLL: ADVAPI32 KERNEL32 msvcrt ole32 SHELL32 USER32.

## Foydalanuvchi qadamlari kutilmoqda
1. **Android prompti** `windows/docs/android-prompts/0.md` ni Android sessiyasiga yuborish (VectorsTest.java + D-011 kengaytmasi;
   G — lingvist topilmalari: ъ+е, ў+ъ, щ→şç, ь+о, qavs/NBSP ichidagi URL, tirnoq ichidagi `'kino'` → `'kinö` (Engine ham — D-011)).
2. 6 ta FARQ qatori (233, 280, 281, 333, 334, 361) — Android natijasi yozilgan; qaror Android tuzatişidan keyin (W-010).
3. Qo'lda audit A1–A8 ([[TESTING]]) — ixtiyoriy, "Kiritish ishonchliligi" dan oldin foydali.

## Ochiq savollar
1. 1-bosqich: ROADMAP "natija doim NFC" ↔ `Transliterator` normallashtirmaydi — qaysi ustun (1-bosqich boshida).
2. Siyosat matni → public `yangi-alifbo-site` repo va Pages (to'xtash nuqtasi).
3. To'g'ridan-to'g'ri NSIS EXE imzosiz qoladimi (SmartScreen; Win11 Smart App Control bloklaydi).

## Ma'lum muammolar
- [O'RTA] `SendInput` natijasi tekshirilmaydi (`main.c:242`, `323-326`) — kam holatda `h` yutiladi, ekranda `s` qoladi.
- [O'RTA] To'liq ekran o'yinlarda `s`+`h`/`o`+`'` boshqaruvni buzadi — QUNS tekshiruvi taklif (README: o'yinda Ctrl+Alt+U).
- [O'RTA] Parol maydoni kechikib aniqlanadi (UIA 40/300 ms) va UIA işlamasa jim öçadi (`main.c` focus_watcher).
- [PAST] Elevation `TokenElevation` bo'yicha, UIPI esa IL bo'yicha (`main.c:150,157`) — UIAccess oynalarida harf yo'qoliši mumkin.
- [PAST] UWP ilovasini ExcludeApps bilan istisno qilib bo'lmaydi (ApplicationFrameHost). Jonli rejim URL/email'ni ham o'giradi.
- [PAST] `build.sh`: test qadami yiqilsa avvalgi build'ning dist/ artefaktlari qoladi (`drop` faqat darvozada) — boşida tozalaş.
- [PAST] Rozilikdan oldin bo'sh `%APPDATA%\YangiAlifbo` papkasi yaratiladi (`settings_path`).

## Keyingi 3 qadam
1. Foydalanuvchi "davom" → **1-bosqich** (konvertatsiya yadrosi C, `/vazifa`); avval NFC savoli.
2. `/vazifa` "Kiritish ishonchliligi" (faqat `main.c`): SendInput natijasi, IL tekshiruvi, to'liq ekran; + `build.sh` dist tozalaş.
3. `/vazifa` parol himoyasini mustahkamlash (UIA `AddFocusChangedEventHandler` yoki "noma'lum" holatda almashtirmaslik).

## Muhim fayllar
`src/main.c` · `src/engine.c` (D-011) · `src/consent.c` · `build.sh` · `tools/check_exe.sh` · `tools/vectors/` · `../shared/vectors/` ·
`tests/` · `installer/setup.nsi` · `packaging/msix/` · `site/privacy/` · `docs/design/` · `docs/android-prompts/` · `CLAUDE.md`
