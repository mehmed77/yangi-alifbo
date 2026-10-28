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
