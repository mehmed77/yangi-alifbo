# O'zgarishlar tarixi (Windows)

Bog'liq: [[STATE]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]]

Format: eng yangisi tepada. Har topshiriq oxirida "Chiqarilmagan" ga yoziladi; versiya chiqqanda nom beriladi
(`installer/setup.nsi` `APP_VERSION`, `res/app.rc`, `res/app.manifest` — uchalasi bir xil).

## Chiqarilmagan
### Qo'shildi
- **3a-bosqich (hujjat konvertori .txt + .docx):** alohida `yangialifbo-convert.exe` (W-024) — oynaga sudrab tashlash, Explorer
  "Yuboriş" (SendTo) yoki `--cli`; natija fayl yonida `<nom>_yangi.<kengaytma>` (band bo'lsa `(2)`…), asl fayl hech qachon
  özgartirilmaydi, özgariş bo'lmasa fayl yaratilmaydi. .docx: matn, sarlavha/kolontitul, izohlar, matn oynalari; formatlash va
  run'larga bo'lingan sözlar saqlanadi (W-025, `engine.c` özgarmagan); maydon kodlari, o'chirilgan tahrirlar, havola manzillari,
  URL/email tegilmaydi. .txt: UTF-8 (±BOM), UTF-16 LE/BE, CP1251 (o'zbek kirill) → UTF-8 (W-026). O'z ZIP/inflate kodimiz, tashqi
  kutubxonasiz (W-023); parolli va eski .doc — tushunarli xabar; tarmoq/bulut-faqat fayllar o'qilmaydi; internetdan kelgan fayl
  belgisi (ZoneId) natijaga köçiriladi. Installer: Start menyu va SendTo yorliqlari. QAT'IY 2 istisnosi va siyosat 1.1 2b-bo'limi
  (W-027). 13 sahifa ~10 ms. Yangi testlar ~530 + fuzz (zlib bilan differensial), LibreOffice tekshiruvi (W-028). exe 118 784 B.
- **2-bosqich (belgilangan matnni bir tugmada öğiriş):** Ctrl+Shift+Y (standart; `ConvertHotkey`, W-020) — fokusdagi ilovada
  belgilangan matn UI Automation (TextPattern) orqali faqat tugma bosilganda öqiladi, `engine_text16` bilan öğiriladi va faqat
  özgargan bölaklar `SendInput` bilan qayta yoziladi (ilovaning öz Ctrl+Z si; CR/LF/TAB yuborilmaydi). Bufer işlatilmaydi.
  Öqişdan OLDIN: elevated, ES_PASSWORD, parol kuzatuvçisi, UIA IsPassword; har yozişdan oldin fokus elementi qayta tekşiriladi;
  matn faqat xotirada va tozalanadi (W-018). Darvoza: OLEAUT32 ruxsat etildi (W-019, foydalanuvçi roziligi). Rozilik oynasi
  yangi band bilan, `CONSENT_VERSION` 2 — eski foydalanuvçilar oynani qayta köradi; siyosat 1.1 (W-021). Testlar: test_seltext 166,
  test_seltext_edge 66, net_gate 12. exe 165 376 B. Qo'lda ilovalar matritsasi (Q1–Q16) — kutilmoqda.
  Tuzatişlar (foydalanuvçi sinovidan): Word avtomatik ro'yxatida hech narsa yozilmas edi (ro'yxat raqami `GetText` da bor, belgi
  yurişida yo'q) — tuzatildi; Win11 Notepad tez yuborilgan Unicode belgilarni buzadi — Notepad'da ilovaning öz `EM_REPLACESEL`
  buyrug'i bilan yoziladi, boşqa joyda tez `SendInput` (W-022). Bekor qilinsa yoki hech narsa yozilmasa — "Öğirib bölmadi — matn
  özgartirilmadi." Darvoza: `EM_REPLACESEL`/`SendMessageTimeout` faqat bir marta `src/main.c` da, aylanib o'tiş şakllari taqiqlangan.
  test_seltext 182, net_gate 18, exe 168 448 B. Diagnostika `tools/diag/seldiag.c` (faqat `build/`, dist'ga kirmaydi).
- **1-bosqich (matn konvertatsiya yadrosi, C):** `engine_text16` — kirill, eski lotin va aralash matn → yangi alifbo, Android
  `Transliterator.convert` bilan bayt-baytga paritet (W-010; FARQ qatorlari ham); UTF-8 o'rami `engine_text8` va o'z kodekimiz
  (`engine_utf8_to16`/`engine_utf16_to8`, qat'iy va U+FFFD rejimlari); tutuq `ENGINE_TUTUQ` bilan (W-015). Unicode jadvallari JDK 21
  dan generator bilan (`src/engine_uni.h`, 8 992 B, 65 536 birlik xesh bilan tekshiriladi, W-016). Vektorlar 444 qator (W-017:
  birikuvchi belgilar, Unicode qo'shnilari) — text 94/94, cyr 145/145 endi C'da tekshiriladi. Yangi testlar `test_text` 101,
  `test_text_edge` 37, `bench_text` (1 MiB < 200 ms — yig'ish darvozasi; eng sekini ~26 ms). `engine_text8` vaqtinchalik
  buferlarni bo'shatishdan oldin nolga to'ldiradi. Jonli yozish o'zgarmagan (37/37); exe 148 480 B, DLL ro'yxati o'zgarmagan.
  Yangi API hali exe'dan chaqirilmaydi (2-bosqich).
- **0-bosqich (tayyorgarlik):** umumiy test vektorlari `shared/vectors/convert.tsv` (422 qator, format v1 — W-013) va generator
  `tools/vectors/` (kirill — Android `Transliterator` dan, W-010); `tests/test_vectors.c` (jonli yozish, ⌫/reset, qamrov);
  tarmoq/maxfiylik darvozasi `tools/check_exe.sh` (W-014) — tarmoq DLL, delay-import, URL/LoadLibrary satrlari, bufer/log,
  ASLR/DEP; yiqilsa yig'ish to'xtaydi va `dist/` tozalanadi; `test_net_gate` 8/8. `docs/ARCHITECTURE.md`, `docs/TESTING.md`,
  Android prompti `docs/android-prompts/0.md`; Store auditi #20 #22 #23 #24 #25 #27 #37 yangilandi.
- J1 rozilik oynasi va J2 MSIX prototipi (M0–M9) foydalanuvchi sinovidan o'tdi.
- Monorepo: Windows qismi `windows/` da (W-001); docs vault, agentlar jamoasi va `/vazifa` oqimi (W-002); Docker'da yig'ish (W-003).
- Reja savollariga javoblar: W-009…W-012 (`shared/` egasi, kirill paritet, tugma to'qnashuvi, `.oxt` litsenziyasi).
- Microsoft Store tayyorlik auditi — `docs/STORE-READINESS.md` (kod o'zgarmagan).
- **Rozilik oynasi (W-008):** birinçi işga tuşişda nima qiliniši tuşuntiriladi; «Roziman» bosilmaguncha klaviatura kuzatilmaydi
  (hook, UIA, hotkey, tray yo'q); rozilik faqat tugmaning özi bosilganda; «Çiqiş» — dastur yopiladi va avtomatik işga tuşiş öçadi;
  tray: "Rozilikni qaytarib oliş va çiqiş"; tashkilotlar uçun `/S /CONSENT=1`. Testlar: `test_consent` 190, `test_consent_edge` 656.
- MSIX prototipi (`packaging/msix/`, W-004) va maxfiylik siyosati loyihasi (`site/privacy/`, W-005) — naşr qilinmagan.
### O'zgardi
- Parol haqidagi va'da halol: "parol maydoni deb belgilangan joylarda öçadi, baʼzan aniqlanmaydi — Ctrl+Alt+U" (README, installer, Qoidalar).
- Öçiriş `settings.ini` ni dastur papkasidan ham öçiradi.

## 1.0.0 — 2026-10-23
- Birinchi versiya: jonli almashtirish, ⌫ bilan bekor qilish, Ctrl+Alt+U, parol maydoni himoyasi (Win32 + UIA),
  elevated oynalar va istisno dasturlar, uxlashdan keyin/5 daqiqada hook yangilash, NSIS per-user o'rnatuvchi (`/S`).
