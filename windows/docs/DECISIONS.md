# Qarorlar (Windows) — W-raqamlar

Bog'liq: [[STATE]] · [[INDEX]] · [[ROADMAP-WINDOWS]] · Android qarorlari: `../../docs/DECISIONS.md` (D-raqamlar)

Format: `## W-NNN · sarlavha` → Sana, Nima, Nega, Rad etilgan. Yangi qaror oxiriga qo'shiladi, eskisi o'chirilmaydi
(bekor bo'lsa — "Bekor qilindi: W-NNN" deb yoziladi). Ikkala platformaga tegishli qaror (qoidalar, alifbo) — Android
`docs/DECISIONS.md` da D-raqam bilan; bu yerda havola.

## Meros (Android DECISIONS'dan)
- **D-011** · `engine.c` = `Engine.java` — almashtirish qoidalari ikkala platformada bir xil (2026-10-23, Windows 1.0.0).

## W-001 · Windows qismi monorepoda: `windows/`
- **Sana:** 2026-10-28
- **Nima:** `E:\Project\yangi-alifbo` (git'siz) `E:\Yangi-Alifbo\windows\` ga nusxalandi; asl papka o'zgarmaydi.
  O'z `CLAUDE.md`, `docs/` vault; agentlar repo ildizidagi `.claude/agents/` da umumiy.
- **Nega:** foydalanuvchi tanlovi; D-011 paritetini bitta repoda tekshirish, agentlarni takrorlamaslik, git tarixi va zaxira (private GitHub).
- **Rad etilgan:** alohida repo (agentlar nusxasi, D-raqam to'qnashuvi). Xavf: Android pipeline bilan bir vaqtda ishlash —
  commit faqat o'z yo'llari bilan.

## W-002 · Xotira tizimi: STATE + journal + W-raqamlar
- **Sana:** 2026-10-28
- **Nima:** `docs/STATE.md` (≤ 1 sahifa, har topshiriq oxirida qayta yoziladi) `windows/CLAUDE.md` boshida `@docs/STATE.md`
  bilan import qilinadi; har topshiriq — `docs/journal/YYYY-MM-DD-<nom>.md`; tadqiqot — `research/`, dizayn — `design/`.
  Qarorlar `W-001` dan (Android `D-` bilan to'qnashmasin).
- **Nega:** har yangi sessiyada loyihani qayta o'qimaslik.

## W-003 · Yig'ish va test — Docker (ubuntu:24.04 + mingw-w64 + NSIS)
- **Sana:** 2026-10-28
- **Nima:** lokal kompyuterda gcc/mingw/NSIS yo'q; `build.sh` o'zgarishsiz Docker konteynerda ishlaydi (buyruq — `windows/CLAUDE.md`).
  Import tekshiruvi — `x86_64-w64-mingw32-objdump -p`.
- **Nega:** foydalanuvchi tanlovi; build.sh Linux uchun yozilgan, natija takrorlanadigan.
- **Cheklov:** WACK, `signtool`, MSIX `makeappx` — faqat Windows SDK bilan (Docker'da yo'q) — W-007.

## W-004 · Tarqatish: Store uchun MSIX + to'g'ridan-to'g'ri NSIS EXE
- **Sana:** 2026-10-28 (foydalanuvchi qarori, [[STORE-READINESS]] asosida)
- **Nima:** Microsoft Store — MSIX (imzo va hosting Store orqali bepul). NSIS EXE qoladi — Telegram va sayt orqali.
  Birinchi qadam — hook (WH_KEYBOARD_LL) va autostart (`windows.startupTask`) MSIX ichida ishlashini prototipda sinash.
  **Hook MSIX ichida ishlamasa — to'xtash va foydalanuvchiga aytish.**
- **Nega:** imzo/hosting pulsiz, D-057 (ochiq kod yo'q) bilan ziddiyat yo'q.
- **Rad etilgan:** Store'ga EXE URL (pullik sertifikat yoki ochiq kod + ommaviy hosting).
- **Ochiq:** to'g'ridan-to'g'ri EXE imzosiz qoladi (SmartScreen ogohlantirishi) — alohida qaror.

## W-005 · Maxfiylik siyosati: alohida PUBLIC repo `yangi-alifbo-site` (GitHub Pages)
- **Sana:** 2026-10-28 (foydalanuvchi qarori)
- **Nima:** faqat sayt sahifasi (siyosat o'zbek + ingliz), kod repo PRIVATE qoladi. Matn loyihasi `windows/site/` da tayyorlanadi,
  privacy-guard tekshiradi; public repo yaratish va nashr — foydalanuvchi matnni ko'rgach (to'xtash nuqtasi).
  Publisher display name: **"Yangi Alifbo"**; individual akkaunt ruxsat bermasa — foydalanuvchining ismi.

## W-006 · Birinchi ishga tushishda rozilik oynasi; "Roziman"siz hook yoqilmaydi
- **Sana:** 2026-10-28 (foydalanuvchi qarori)
- **Nima:** oddiy tilda: tugma bosishlarini faqat harf almashtirish uchun ko'radi, saqlamaydi, internetga yubormaydi.
  "Roziman" bosilmaguncha `SetWindowsHookEx` chaqirilmaydi. README/installer/qoidalar oynasidagi "parolda ishlamaydi" va'dasi
  kod kafolatlay oladigan darajaga moslanadi.
- **Nega:** Store 10.2.3/10.5 (hook oshkorligi), jim `/S` o'rnatishda Welcome sahifasi ko'rinmaydi; privacy-guard PAST topilmasi.

## W-008 · Rozilik oynasi: dizayn tasdiqlandi ([[design/consent-dialog]])
- **Sana:** 2026-10-28 (foydalanuvchi tasdig'i)
- **Nima:** o'z DIALOGEX oynasi (yangi `-l` yo'q), matn — dizayndagidek; `Consent=<versiya>` settings.ini da; "Roziman"siz
  hook/UIA/timer/hotkey/tray yo'q (+ `hooks_install` guard). "Çiqiş"/Esc/X → dastur yopiladi **va HKCU\Run o'chiriladi**.
  Tashkilotlar: `/S /CONSENT=1` (oddiy `/S` da oyna chiqadi). Tray: "Rozilikni qaytarib oliş va çiqiş".
  **Tuzatildi (2026-10-28, privacy-guard PAST topilmasidan keyin foydalanuvchi qarori):** "Roziman" default tugma EMAS;
  matn maydoni `ES_WANTRETURN` — matnda Enter rozilik bermaydi. Rozilik faqat tugmaning o'zi bosilganda (sichqoncha yoki
  Tab bilan fokus → Space/Enter). Esc va X — "Çiqiş".
  Siyosat havolasi — oddiy matn URL (brauzer ochilmaydi). Autostart katakchasi — alohida topshiriq.
- **Aloqa (W-005):** siyosatda `yangialifbouz@gmail.com`.

## W-007 · Windows SDK lokal (Visual Studio 2022 Community), CI yo'q
- **Sana:** 2026-10-28 (foydalanuvchi qarori)
- **Nima:** `makeappx`, `signtool`, WACK — lokal Windows SDK. exe yig'ish — Docker (W-003) yoki VS bilan; CI kerak emas.

## W-009 · `shared/` egasi — Windows sessiyasi; Android faqat o'qiydi
- **Sana:** 2026-10-28 (foydalanuvchi qarori)
- **Nima:** repo ildizidagi `shared/` (birinchi fayl — `shared/vectors/convert.tsv`) ni Windows sessiyasi yaratadi va yuritadi.
  Android sessiyasi uni faqat o'qiydi (Java testi). Qoida/vektor o'zgarishi — faqat qaror yozuvi (W- yoki D-) bilan va
  foydalanuvchiga xabar berib.
- **Nega:** vektorlarning bitta egasi bo'lsa, ikki sessiya bir faylni bir vaqtda tahrirlamaydi (QAT'IY 7).
- **Rad etilgan:** `shared/` ni Android yuritishi; vektorlarni har platformada alohida saqlash (paritet buziladi).

## W-010 · D-011 kirillga kengayadi: kirill → yangi = Android `Transliterator`
- **Sana:** 2026-10-28 (foydalanuvchi qarori)
- **Nima:** Windows'dagi kirill → yangi alifbo qoidalari Android `app/src/main/java/uz/yangialifbo/keyboard/Transliterator.java`
  bilan bir xil. **Manba — Android.** Vektorlar (`convert.tsv`) Transliterator xatti-harakatidan olinadi; Windows'da farq
  topilsa yoki Transliterator'da xato ko'rinsa — o'zimiz tuzatmaymiz, foydalanuvchiga aytamiz.
- **Nega:** bir matn ikki platformada ikki xil o'girilmasin.
- **Keyin:** Android `docs/DECISIONS.md` ga D-yozuv (D-011 kengaytmasi) — Android sessiyasi uchun prompt orqali (QAT'IY 7).

## W-011 · Belgilangan matn tugmasi: to'qnashuv tekshiruvi, sozlanadigan
- **Sana:** 2026-10-28 (foydalanuvchi qarori)
- **Nima:** 2-bosqichda Ctrl+Shift+Y Edge, Chrome, Word, Telegram Desktop, Excel'da band-bandmasligi tekshiriladi (manba +
  qo'lda sinov). To'qnashsa — to'qnashmaydigan variant taklif qilinadi (foydalanuvchi tanlaydi). Tugma sozlamalardan
  o'zgartiriladi (`settings.ini`), `RegisterHotKey` band bo'lsa — xabar, jim ishlamay qolmaydi.
- **Nega:** global tugma boshqa dastur funksiyasini "o'g'irlamasin".

## W-012 · `.oxt` / Hunspell lug'ati GPL-3.0 bilan tarqatiladi
- **Sana:** 2026-10-28 (foydalanuvchi qarori)
- **Nima:** 5-bosqichdagi lug'at GPL-3.0. So'zlar ro'yxati — manba kodning o'zi; uni Android lug'atidan yasaydigan generatsiya
  skripti ham repoga qo'shiladi. Paketda: `LICENSE` (GPL-3.0), CC BY 4.0 korpuslari atributsiyasi, uz-hunspell muallifi.
- **Nega:** GPL "afzal ko'rilgan shakl" talabi — ro'yxat va skript ochiq; atributsiya CC BY sharti.
- **Bosqich boshida:** har manba litsenziyasi Android D-024 bilan solishtiriladi; mos kelmasa — foydalanuvchiga aytiladi.

## W-013 · Vektorlar formati v1 va generator: kutilgan natija Android klasslaridan
- **Sana:** 2026-10-28 (architect, 0-bosqich dizayni — [[design/bosqich-0]]; generator joyi foydalanuvchi tasdig'ini kutadi)
- **Nima:** `shared/vectors/convert.tsv` — UTF-8 BOMsiz, LF, 6 ustun `mode opt cat in want note`; rejimlar: `live` (⌫/reset'siz
  jonli yozish, orakul `Engine.convertText` = `engine.c`), `keys` (⌫ `\b`, reset `\k` — faqat Windows yadrosi semantikasi,
  qo'lda), `text` va `cyr` (orakul `Transliterator.convert(in, opt==tutuq)`); escape `\\ \t \n \r \uXXXX \UXXXXXXXX`,
  apostrof turlari va ko'rinmas belgilar har doim `\u` bilan. Kutilgan natijalarni `windows/tools/vectors/GenVectors.java`
  (paket `uz.yangialifbo.keyboard`) oladi: Android `Engine.java`/`Transliterator.java` faqat o'qiladi, vaqtinchalik papkada
  kompilyatsiya qilinadi; natija doim yangi faylga; Android manbasida commit qilinmagan o'zgarish bo'lsa — rad.
  Qo'lda kutilgan bilan Android natijasi farq qilsa — faylga Android natijasi yoziladi, farq foydalanuvchiga aytiladi (W-010).
  Docker: `windows` rw + `shared` ro mount.
- **Nega:** bitta haqiqat manbai (W-010), Windows sessiyasi vektorlarni mustaqil yangilay oladi (W-009), Android jonli
  yozishi maydondan o'qigani uchun (`TypingLogic`) ⌫/reset qatorlari ajratiladi — soxta farq bo'lmasin.
- **Rad etilgan:** JSON (C'da parser), har rejim alohida fayl (ROADMAP — bitta fayl), faqat qo'lda kutilgan (Transliterator'dan
  uzoqlashadi), Android sessiyasi generatsiya qilishi (har iteratsiya prompt), Python'da qayta yozish (uchinchi manba),
  butun repo'ni Docker'ga rw mount (Android fayllari yoziladigan bo'ladi).

## W-014 · Yig'ish darvozasi: `tools/check_exe.sh` (tarmoq, bufer/log, ASLR/DEP) va o'z-o'zini sinash
- **Sana:** 2026-10-28 (architect, 0-bosqich dizayni — [[design/bosqich-0]])
- **Nima:** `build.sh` har yig'ishda `check_exe.sh` ni chaqiradi: importlar — tarmoq DLL denylist + asosiy exe uchun
  **allowlist** (0-bosqichdan oldingi aniq ro'yxat; yangi DLL — QAT'IY 1, foydalanuvchi roziligi); delay-import katalogi bo'sh;
  `strings` (ASCII + UTF-16LE) tarmoq DLL nomlari va `http(s)://`/`ftp://` (oq ro'yxat — faqat aniq satr: manifest sxemalari);
  manba grep (`LoadLibrary`, `GetProcAddress`, `ShellExecute`, `CreateProcess`, socket/WinHttp/WinINet, `OpenClipboard`,
  `GetClipboardData`, `OutputDebugString`; `CoCreateInstance` — faqat `CUIAutomation`); `DllCharacteristics` — exe
  `HIGH_ENTROPY_VA DYNAMIC_BASE NX_COMPAT`, setup `DYNAMIC_BASE NX_COMPAT`. Link qatoriga
  `-Wl,--dynamicbase,--nxcompat,--high-entropy-va` aniq yoziladi. `tests/test_net_gate.sh` sun'iy exe'lar (`-lws2_32`
  importi, LoadLibrary satri, URL satri, NX'siz) bilan darvoza yopilishini har yig'ishda isbotlaydi; ular faqat `build/net_probe/` da.
- **Nega:** QAT'IY 1 va reja qoidasi 8 ni mexanik kafolat; research [[research/bosqich-0-audit]] §7–8 (objdump delay-load,
  LoadLibrary, COM'ni ko'rmaydi); STORE-READINESS #23, #27 dalili.
- **Rad etilgan:** `EXTRA_LIBS` muhit o'zgaruvchisi (mahsulot link qatori tashqaridan o'zgaruvchan bo'ladi), faqat denylist
  (noma'lum yangi DLL o'tadi), darvoza `build.sh` ichida inline (sinab bo'lmaydi), Docker'da dinamik tarmoq tekshiruvi (Windows yo'q).

## W-015 · Butun matn yadrosi: UTF-16 (`u16char`) `engine_text16`, Win32 uslubi, `engine.c` ichida; UTF-8 — o'z o'ramimiz
- **Sana:** 2026-10-29 (architect, 1-bosqich dizayni — [[design/bosqich-1]]; foydalanuvchi tasdiqladi 2026-10-29)
- **Nima:** `engine_text16(src, n, dst, cap, flags)` = `Transliterator.convert(s, flags & ENGINE_TUTUQ)` bayt-baytga
  (FARQ qatorlari ham). Yadro birligi `uint16_t` (= WCHAR = Java `char`); har doim kerakli uzunlikni qaytaradi, `cap` dan
  ortiq yozmaydi, `ENGINE_TEXT16_MAX(n) = 2n` bilan bitta ajratish yetadi; xato → `ENGINE_TEXT_ERR`. UTF-8: `engine_utf8_to16`,
  `engine_utf16_to8`, `engine_text8` (int kod + `need` + `err_pos`), ikki rejim — `ENGINE_UTF8_STRICT` (birinchi noto'g'ri
  bayt o'rni) va standart U+FFFD ("maximal subpart"). Tutuq: bayroqsiz `'` qoladi (Android standarti), `ENGINE_TUTUQ` → `ʼ`.
  NFC qilinmaydi (foydalanuvchi qarori 2026-10-29). Hammasi `engine.c` da (QAT'IY 8), `combine`/`is_apostrophe` `static`
  qoladi; mavjud funksiyalar va `engine_convert_text` o'zgarmaydi (37/37, live 175). Paritet xaritasi — `engine.c` boshida va ARCHITECTURE.md.
- **Nega:** Java `char` semantikasi (surrogat — alohida birlik) faqat UTF-16 birlikda aynan takrorlanadi; Win32 API bilan bir
  xil uslub — 2-bosqich `main.c` qo'shimcha o'girishsiz chaqiradi; o'z UTF-8 kodeki Linux testida ham ishlaydi.
- **Rad etilgan:** alohida `translit.c` (QAT'IY 8 o'zgaradi, `combine` eksport qilinadi); u32 yadro (surrogat qo'shnilarida
  paritet buziladi); `wchar_t` (Linux'da 32 bit); ichkarida malloc qilib qaytarish (CRT chegarasi); `MultiByteToWideChar`
  (Linux'da yo'q, maximal subpart hujjatlanmagan); faqat-kirill/faqat-lotin rejimlari (Java orakuli yo'q); NFC (Android'dan farq).

## W-016 · Unicode jadvallari JDK 21 dan generator bilan (`src/engine_uni.h`); 65 536 birlik xesh bilan tekshiriladi
- **Sana:** 2026-10-29 (architect, [[design/bosqich-1]]; foydalanuvchi tasdiqladi 2026-10-29)
- **Nima:** `windows/tools/vectors/GenTables.java` (`gen.sh tables <yangi.h>` · `tables-check` · `unidump`) JDK **21** da
  (boshqa versiya — rad) `Character.isLetter/isUpperCase/isLowerCase/isWhitespace` ni butun BMP uchun ikki bosqichli jadvalga,
  `toLowerCase` ni faqat nishon to'plamga (CYR ∪ VOWELS ∪ `ъь'`) tushadigan juftlarga, Android `CYR/LAT/VOWELS` ni reflection
  bilan (3 registr shakli Java ifodalarining o'zi bilan) yozadi. Yozishdan oldin o'zini tekshiradi (jadval = `Character`;
  barcha kod nuqtalar bo'yicha `technical()` qisqartmasi isboti; shakllar ≤ 2 birlik). Header'da `ENGINE_UNI_HASH`
  (FNV-1a 64, `Character` dan bevosita) — C test 65 536 birlikni shu bilan solishtiradi; `ENGINE_UNI_TR_SHA/ENG_SHA` —
  `convert.tsv` `# android:` qatoriga teng bo'lishi shart. Qo'lda tahrirlanmaydi, natija yangi faylga (QAT'IY 4).
  **Unicode versiyasi:** C va vektorlar = JDK 21 (Unicode 15.0). Android qurilmasida ICU (API 21 → 6.3 … 35 → 15.1) va
  `isUpperCase` = faqat Lu — ekzotik qo'shnilarda (`ЁⅠ`) farq bo'lishi mumkin; hujjatlanadi (`shared/vectors/README.md`,
  D-011 kengaytmasi), tuzatilmaydi. **Litsenziya:** jadval Unicode Character Database'dan olingan ma'lumot — Unicode, Inc. License Agreement — Data Files and Software (JDK 21 `legal/java.base/unicode.md` dagi matn; v3 emas)
  matni `windows/third_party/unicode/LICENSE` (JDK `legal/java.base/unicode.md` dan) va header izohida; tarqatishdagi eslatma — 6-bosqich.
- **Nega:** qo'lda jadval JDK'dan ekzotik belgilarda jim farq qiladi; xesh — repoga 0,5 MB kutilgan faylsiz to'liq tekshiruv;
  SHA bog'lanishi jadval va vektorlar turli Android versiyasidan bo'lib qolishini ushlaydi.
- **Rad etilgan:** 3 tekis bitmap (24 KB, kattaroq); faqat lotin+kirill jadvali (paritet ekzotik qo'shnilarda buziladi);
  ICU / `towlower` / `iswalpha` (tashqi kutubxona yoki locale); 65 536 qatorli kutilgan fayl repoda; JDK'ni Docker build'ga qo'shish.

## W-017 · `shared/vectors` kengaytmasi: birikuvchi belgilar va Unicode qo'shnilari (W-009 bo'yicha)
- **Sana:** 2026-10-29 (architect, [[design/bosqich-1]]; foydalanuvchiga xabar — dizayn tasdig'i bilan)
- **Nima:** `convert.tsv` ga faqat `gen.sh write` orqali yangi qatorlar: `text/birikuvchi` (≥ 4), `cyr/birikuvchi` (≥ 4),
  `cyr/unicode` (≥ 6: `İц`, `ЁⅠ`, `Ёª`, supplementary qo'shni), `text/bosliq` kengayadi (U+2007, U+0085, U+180E, U+1680, U+FEFF).
  Eski qatorlar o'zgarmaydi; `test_vectors.c` `MINS[]` yangilanadi; README'ga "Unicode versiyasi" bo'limi. Android'ga — axborot
  prompti `android-prompts/1.md` (VectorsTest sonlari, NFC savoli keyinga).
- **Nega:** NFC qilinmasligi (foydalanuvchi qarori) va JDK semantikasi vektorlarda qotirilmasa, keyingi o'zgarish jim o'tadi.
- **Rad etilgan:** bu holatlarni faqat C unit-testida saqlash (Android tomonida tekshirilmaydi — paritet manbai bitta bo'lsin).
