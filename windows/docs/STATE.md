# STATE — Windows qismi (2026-10-29)
Bog'liq: [[INDEX]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[STORE-READINESS]] · [[ARCHITECTURE]] · [[TESTING]] · oxirgi: [[journal/2026-10-29-bosqich-1]]

## Versiyalar
- Windows **1.0.0** (chiqqan, imzosiz). Chiqarilmagan: rozilik oynasi, MSIX prototipi, 0-bosqich, **1-bosqich**. Android 2.0 parallel sessiyada.
- Monorepo `E:\Yangi-Alifbo\windows\` (W-001) + ildizda `shared/` (W-009, Windows egasi). Store yo'li — **MSIX**, NSIS ham qoladi (W-004).

## Tayyor
- Jonli almashtirish, ⌫ bekor, Ctrl+Alt+U, tray; parol himoyasi (ES_PASSWORD + UIA); NSIS per-user, `/S`.
- J1 rozilik oynasi (W-008) ✅ · J2 MSIX prototipi M0–M9 ✅ · 0-bosqich ✅ (vektorlar W-013, darvoza W-014).
- **1-bosqich** ✅ (foydalanuvchi "davom" kutilmoqda): `engine_text16` (UTF-16, Win32 uslubi, `ENGINE_TEXT16_MAX = 2n`) + `engine_text8`
  va o'z UTF-8 kodekimiz (W-015) — kirill/eski lotin/aralash → yangi, Android `Transliterator` bilan bayt-baytga paritet (FARQ ham);
  NFC qilinmaydi (foydalanuvchi qarori 2026-10-29: paritet; NFC keyinroq ikkala tomonda). Unicode jadvallari JDK 21 dan
  `src/engine_uni.h` (8 992 B, W-016; `gen.sh tables-check`). Vektorlar 444 (W-017). Yangi API hali `main.c` ga ulanmagan (2-bosqich).
- Testlar (Docker, EXIT=0): test_engine 37/37 · consent 190/190 · consent_edge 656/656 · vektorlar live 175 · keys 30 · text 94 ·
  cyr 145 (utf8 239) · vectors_bad 9/9 · test_text 101/101 · test_text_edge 37/37 · bench_text 22/22 < 200 ms (≈26 ms; xost 23 ms) ·
  darvoza ×2 · net_gate 8/8; exe 148 480 B; DLL: ADVAPI32 KERNEL32 msvcrt ole32 SHELL32 USER32. Orakul (Android jonli) 600k/600k.

## Foydalanuvchi qadamlari kutilmoqda
1. Android promptlari `docs/android-prompts/0.md` va `1.md` ni Android sessiyasiga yuborish (VectorsTest: text 94, cyr 145; D-011 kengaytmasi).
2. 6 FARQ qatori (endi **233, 280, 281, 343, 344, 371**) — qaror Android tuzatişidan keyin (W-010).
3. Qo'lda audit A1–A8 ([[TESTING]]) — ixtiyoriy.

## Ochiq savollar
1. 2-bosqich: zaxira bufer yo'li — W-qaror kerak (QAT'IY 2 istisnosi); standart O'CHIQ.
2. Siyosat matni → public `yangi-alifbo-site` repo va Pages (to'xtash nuqtasi).
3. To'g'ridan-to'g'ri NSIS EXE imzosiz qoladimi (SmartScreen; Win11 Smart App Control).

## Ma'lum muammolar
- [O'RTA] `SendInput` natijasi tekshirilmaydi (`main.c:242`, `323-326`) — kam holatda `h` yutiladi.
- [O'RTA] To'liq ekran o'yinlarda `s`+`h`/`o`+`'` boshqaruvni buzadi — QUNS taklif.
- [O'RTA] Parol maydoni kechikib aniqlanadi (UIA 40/300 ms), UIA işlamasa jim öçadi.
- [PAST] Elevation `TokenElevation`, UIPI esa IL bo'yicha (`main.c:150,157`).
- [PAST] UWP'ni ExcludeApps bilan istisno qilib bo'lmaydi. Jonli rejim URL/email'ni ham o'giradi.
- [PAST] `build.sh` boshida dist/ tozalanmaydi (test yiqilsa eski artefakt qoladi).
- [PAST] Rozilikdan oldin bo'sh `%APPDATA%\YangiAlifbo` papkasi yaratiladi.
- [PAST] Unicode litsenziya eslatmasi tarqatishda yo'q — STORE-READINESS #44 (6-bosqich).

## Keyingi 3 qadam
1. Foydalanuvchi "davom" → **2-bosqich** (belgilangan matn: UIA TextPattern, Ctrl+Shift+Y, W-011; `engine_text16` ulanadi).
2. `/vazifa` "Kiritish ishonchliligi" (`main.c`): SendInput natijasi, IL, to'liq ekran; + `build.sh` dist tozalaş.
3. Orakul (Android `Transliterator` jonli, scratchpad) ni `tools/vectors/` ga doimiy differensial tekshiruv sifatida o'tkazish.

## Muhim fayllar
`src/main.c` · `src/engine.c` (1–124 jonli, D-011; 125+ butun matn, W-010/W-015) · `src/engine_uni.h` (generatsiya) · `src/consent.c` ·
`build.sh` · `tools/check_exe.sh` · `tools/vectors/` (gen.sh, GenVectors, GenTables) · `../shared/vectors/` · `tests/` · `third_party/` ·
`installer/setup.nsi` · `packaging/msix/` · `site/privacy/` · `docs/design/` · `docs/android-prompts/` · `CLAUDE.md`
