# Windows yo'l xaritasi (0–7 bosqich)

Bog'liq: [[STATE]] · [[DECISIONS]] · [[STORE-READINESS]] · [[INDEX]] · [[CHANGELOG]]
Manba: foydalanuvchi rejasi, 2026-10-28 (matn mazmuni o'zgartirilmagan, tuzilmaga solingan).

## Ish tartibi
- Har bosqich — **alohida `/vazifa`** (researcher → architect → developer → windows-tester → privacy-guard → yakun).
- **Har bosqich oxirida TO'XTA:** qisqa hisobot (pastdagi shablon) va foydalanuvchidan **"davom"** so'zini kut. Bosqichlar birlashtirilmaydi.
- **Joriy ishlar tugamaguncha bosqichlar boshlanmaydi:** (J1) rozilik oynasi qo'lda sinovi, (J2) MSIX prototip sinovi.

| # | Bosqich | Holat | Kutmoqda |
|---|---|---|---|
| J | Joriy: rozilik oynasi (W-008) qo'lda sinovi; MSIX prototipi (W-004) sinovi | 🔄 | foydalanuvchi sinovi; prototipda hook ishlamasa — to'xta |
| 0 | Tayyorgarlik va test vektorlari | ⬜ | J tugashi + "davom" |
| 1 | Matn konvertatsiya yadrosi (C) | ⬜ | 0 + "davom" |
| 2 | Belgilangan matnni bir tugmada o'girish | ⬜ | 1 + "davom"; bufer zaxira yo'li uchun W-qaror |
| 3 | Hujjat konvertori (.txt/.docx/.xlsx) | ⬜ | 1 + "davom"; miniz uchun W-qaror |
| 4 | Excel funksiyasi `=YANGIALIFBO(A1)` — faqat tadqiqot | ⬜ | 1 + "davom"; oxirida foydalanuvchi tanlovi |
| 5 | Imlo lug'atlari va Windows klaviatura tartibi | ⬜ | "davom" |
| 6 | Ishonch va tarqatish (Store, NSIS imzo, release) | ⬜ | J2 PASS + "davom"; avval qarorlar ro'yxati |
| 7 | TSF ga o'tish (7a dizayn → 7b prototip → 7c takliflar) | ⬜ | 1 + "davom"; 7a dan keyin tasdiq |

## QAT'IY QOIDALAR (barcha bosqichlarda; `windows/CLAUDE.md` ga ham yozilgan)
1. Internetga ulanmaydi: telemetriya ham, avtomatik yangilanish ham yo'q. **Yig'ish darvozasi:** importlarda `ws2_32`, `wininet`,
   `winhttp`, `urlmon`, `dnsapi` bo'lsa — yig'ish TO'XTAYDI (0-bosqichda `build.sh` ga qo'shiladi).
2. Foydalanuvchi matni saqlanmaydi va log qilinmaydi. Bufer o'qilmaydi (yagona istisno — 2-bosqichdagi opt-in). Shaxsiy
   ma'lumot paydo bo'lsa — DPAPI (`CryptProtectData`) bilan shifrlanadi.
3. Original fayllar HECH QACHON ustidan yozilmaydi.
4. Har yangi tashqi kutubxona — W-qaror (litsenziya, versiya, SHA-256, sabab); kod `windows/third_party/<nom>/` ga LICENSE bilan.
5. Konvertatsiya mantig'i bitta joyda — `engine.c`. Test vektorlari — `shared/vectors/convert.tsv` (repo ildizi); C va Java shu
   bitta fayl bo'yicha tekshiriladi.
6. Parallel Android sessiyasi: Android fayllariga tegilmaydi (repoda `android/` papkasi yo'q — Android ildizda: `app/`, `tools/`,
   `tests/`, `docs/` …); `git add -A` yo'q; push'dan oldin `git pull --rebase`. Java tomoniga kerakli ish — Android sessiyasi
   uchun **alohida prompt** (`windows/docs/android-prompts/<bosqich>.md`), foydalanuvchi o'zi yuboradi.
7. Har bosqich oxirida: testlar o'tadi; windows-tester va privacy-guard tekshiradi; STATE, journal, CHANGELOG, ARCHITECTURE,
   TESTING yangilanadi; alohida commit. Imzo kalitlari gitga kirmaydi.
8. Noaniqlik bo'lsa — taxmin qilinmaydi, so'raladi.

---

## J · Joriy ishlar (bosqichlardan oldin)
- **J1 Rozilik oynasi** (W-008): kod, avtomatik testlar ✅ (37/37 · 190/190 · 656/656); qo'lda — ✅ foydalanuvchi qarori 2026-10-28 (MSIX sinovidagi oyna yetarli) ([[design/consent-dialog]]).
- **J2 MSIX prototipi** (W-004): fayllar ✅; foydalanuvchi sinovi M0–M9 ✅ (2026-10-28) ([[design/msix-prototype]]). **Hook MSIX ichida
  ishlamasa (M3/M4a/M5 FAIL) — to'xta**, 6-bosqich Store yo'li qayta ko'riladi.
- Store: #19, #35, #36, #38, #40.

## 0 · Tayyorgarlik va test vektorlari — ✅ 2026-10-28 ([[journal/2026-10-28-bosqich-0]])
- Yig'ish vositalari: Windows SDK, MSVC/mingw, NSIS — nima yetishmasa ro'yxat (hozir: SDK va VS yo'q, Docker'da mingw + NSIS bor — W-003, W-007).
- Hozirgi holat auditi: admin oynalar, UWP, o'yinlar, antivirus/SmartScreen xavflari.
- `shared/vectors/convert.tsv` — **≥ 300 qator** (kirish → kutilgan natija). Qamrov: sh ch o' g' va katta variantlar (SH, Sh);
  tutuq (ma'no, san'at); ajratuvchi apostrof (Is'hoq, as'hob — ş EMAS); apostrof variantlari ʻ ʼ ' ‘ ’; kirill: ц (so'z boshi va
  o'rtasi), е (so'z boshida ye), ё ю я ъ ь, ruscha o'zlashmalar (цирк, концерт, район); URL, email, raqam, QISQARTMALAR; aralash matn.
  **linguist** agenti tekshiradi.
- `shared/` ni Windows sessiyasi yaratadi (W-009). Kirill vektorlari Android `Transliterator` dan olinadi (W-010).
- C testi vektorlarni o'qiydi; Java testi uchun Android'ga prompt (+ D-011 kengaytmasi D-yozuvi).
- Qo'shimcha (QAT'IY 1, 7): `build.sh` da tarmoq-DLL darvozasi; `windows/docs/ARCHITECTURE.md`, `TESTING.md` yaratiladi.
- Store: #20, #22, #23, #24, #25, #27, #37.
- **Qabul:** vektorlar ≥ 300 va linguist xulosasi; C testi vektorlar bilan ishlaydi (hozirgi yadro qamrovida — kirill/eski lotin 1-bosqichda);
  darvoza sun'iy `-lws2_32` bilan yig'ishni to'xtatadi (dalil); Android prompti tayyor.
- → **TO'XTA.**

## 1 · Matn konvertatsiya yadrosi (C)
- `engine.c` ga sof funksiyalar: eski lotin → yangi, kirill → yangi (= Android `Transliterator`, W-010), avtomatik aniqlash (aralash matnda ham). UTF-8 va UTF-16.
- Natija doim Unicode **NFC** (ö = U+00F6). Tutuq belgisi sozlanadi: `'` yoki `ʼ` (U+02BC); standart — hozirgi xatti-harakat.
- **Qabul:** vektorlar bo'yicha paritet 100%; 1 MB matn < 200 ms; jonli yozish (`engine_char`) natijasi o'zgarmagan (37/37).
- D-011: qoida o'zgarsa — foydalanuvchiga aytiladi, Java tomoni — Android prompti.
- → **TO'XTA.**

## 2 · Belgilangan matnni bir tugmada o'girish
- Global qisqa tugma: standart **Ctrl+Shift+Y**, sozlanadi; avval to'qnashuv tekshiruvi (W-011).
- Asosiy yo'l: UI Automation **TextPattern**; bufer ishlatilmaydi.
- Zaxira yo'l — bufer orqali: standart **O'CHIQ**, sozlamada ogohlantirish bilan yoqiladi; bufer mazmuni saqlanadi va darhol
  tiklanadi, diskka hech narsa yozilmaydi; **W-qaror kerak** (QAT'IY 2 istisnosi).
- Parol maydonlarida ishlamaydi. Ctrl+Z ilovaning o'zida ishlashi tekshiriladi.
- **Qabul:** Notepad, Word, Edge, Chrome, Telegram Desktop, Excel katakchasi — natija jadvali (TextPattern / zaxira / ishlamaydi).
- → **TO'XTA.**

## 3 · Hujjat konvertori (eng muhim ommaviy funksiya)
- **Interfeys:** oyna (fayl/papkani sudrab tashlash, ro'yxat, "O'girish"); CLI `yangialifbo-convert.exe <fayl|papka> [--recursive]`;
  natija fayl yonida `<nom>_yangi.<kengaytma>` (QAT'IY 3); oxirida hisobot: nechta so'z o'zgardi, nimalar o'tkazib yuborildi.
- **.txt:** kodirovka — UTF-8 (BOM bilan/BOMsiz), UTF-16 LE/BE, CP1251; natija UTF-8.
- **.docx:** `document.xml`, `header*`, `footer*`, `footnotes`, `endnotes`, `comments`. Eng katta xavf — so'z bir nechta
  `<w:r><w:t>` bo'laklariga bo'lingan: paragraf matnini yig'ish → o'girish → har bo'lak formatini saqlab qayta taqsimlash,
  uzunlik o'zgarishi (sh → ş) to'g'ri hisoblanadi. O'zgartirilmaydi: `w:instrText`, giperhavola manzillari, URL, email.
- **.xlsx:** `sharedStrings.xml` va `inlineStr`. O'zgartirilmaydi: formulalar, raqamlar, sanalar, varaq nomlari.
- **Zip:** miniz (MIT) taklif — W-qaror bilan (QAT'IY 4); muqobil bo'lsa solishtiriladi.
- Qo'llanmaydigan formatlar (.doc, .xls, parolli fayllar) — tushunarli xabar, dastur yiqilmaydi.
- **Test:** `tests/docs/` namunalar — bo'lingan so'zlar, jadval, sarlavha, izoh, giperhavola, formula. Natija Word va LibreOffice'da
  xatosiz ochiladi; formatlash XML taqqoslash bilan tekshiriladi.
- → **TO'XTA.**

## 4 · Excel funksiyasi `=YANGIALIFBO(A1)` — KOD YOZILMAYDI, faqat tadqiqot
- (a) **XLL** — C'da, `engine.c` bilan bir xil yadro; Excel SDK litsenziyasi va Microsoft'ning internetdan kelgan XLL'larni bloklash siyosati.
- (b) **.xlam (VBA)** — qoidalar vektorlardan avtomatik generatsiya, paritet testi bilan.
- (c) boshqa variant bo'lsa — u ham.
- Har biri: xavfsizlik ogohlantirishlari, o'rnatish qulayligi, paritet.
- → **TO'XTA, foydalanuvchi tanlovini kut.**

## 5 · Imlo lug'atlari va Windows klaviatura tartibi
- Hunspell lug'ati (uz-UZ, yangi alifbo) Android lug'atidan skript bilan; LibreOffice kengaytmasi `.oxt`, litsenziya GPL-3.0;
  ro'yxat + generatsiya skripti repoda, LICENSE va atributsiya (W-012).
- MS Word bo'yicha HAQQONIY xulosa: o'zbek proofing vositasi bo'lmaganda nima ishlaydi, nima ishlamaydi. Windows Spell Checking
  API provayderi — faqat hisobot.
- Windows klaviatura tartibi "Özbek (yangi alifbo)": LANGID 0x0443; AltGr+S/C/O/G → ş/ç/ö/ğ, katta harflar Shift bilan; `.klc`
  manbasi repoda, 32 va 64 bitli DLL. Dasturdan mustaqil zaxira yo'l.
- → **TO'XTA.**

## 6 · Ishonch va tarqatish
- **Avval foydalanuvchidan QAROR so'raladigan masalalar ro'yxati.** Hech narsa PUBLIC qilinmaydi.
- Microsoft Store — MSIX (imzoni Store qo'yadi): Partner Center qadamlari; maxfiylik siyosati URL'i; yosh reytingi; hook va
  rozilik haqida ekspertiza uchun izoh matni (Notes for certification).
- NSIS EXE (Telegram va sayt) qoladi; imzo varianti (Certum va boshqalar, narxi bilan) — foydalanuvchi qarori. **SignPath YO'Q**
  (repo private, D-057).
- Tashkilotlar: `/S /CONSENT=1` bor. MSI/WiX — ixtiyoriy, past ustuvorlik.
- Reproducible build: bir xil manbadan bir xil SHA-256 — qanday tekshirilishi yoziladi.
- Qo'llanma: `windows/docs/RELEASE-WINDOWS.md`.
- Store: #2–#18, #26, #29–#34, #39, #43 (asosiy qism).
- → **TO'XTA.**

## 7 · TSF (Text Services Framework) ga o'tish
- **7a** tadqiqot va dizayn (`windows/docs/design/tsf.md`): TSF TIP (COM DLL ro'yxatdan o'tkazish) MSIX bilan mosmi, mos kelmasa —
  muqobillar; 32/64 bitli DLL, `GUID_TFCAT_TIP_KEYBOARD`, LANGID 0x0443; UWP va Store ilovalar (`TF_IPP_CAPS_IMMERSIVESUPPORT`,
  AppContainer ACL); parol maydoni (InputScope), admin oynalar; hozirgi hook rejimi bilan birga yashash va o'tish rejasi.
  → **TO'XTA, tasdiqni kut.**
- **7b** prototip: faqat konvertatsiya, vektorlar bo'yicha paritet. Sinov: Notepad, Word, Chrome, admin cmd, bitta UWP ilova. → **TO'XTA.**
- **7c** takliflar oynasi (Android lug'ati va n-gram), shaxsiy so'zlar DPAPI bilan; hook rejimi zaxira sifatida sozlamada qoladi. → **TO'XTA.**

---

## Har bosqich hisoboti (qisqa)
1) Nima qilindi (fayllar). 2) Test natijalari: raqamlar, paritet foizi. 3) privacy-guard xulosasi.
4) Foydalanuvchi qo'lda tekshiradigan 3–7 qadam. 5) Ochiq savollar va xavflar.

## Reja bo'yicha savollar — javob berildi (2026-10-28)
- **0:** `shared/` egasi — Windows sessiyasi; Android faqat o'qiydi; o'zgarish — qaror yozuvi + xabar → **W-009**.
- **0/1:** kirill qoidalari = Android `Transliterator` (D-011 kengayadi, manba Android, farq — foydalanuvchiga) → **W-010**.
- **2:** Ctrl+Shift+Y — Edge, Chrome, Word, Telegram, Excel'da tekshiriladi; to'qnashsa — muqobil taklif; sozlanadi → **W-011**.
- **5:** `.oxt` GPL-3.0; so'zlar ro'yxati + generatsiya skripti repoda; LICENSE, CC BY 4.0 atributsiyasi, uz-hunspell muallifi → **W-012**.

## Ochiq
- **7:** TSF qo'shilsa hook rejimining Store'dagi o'rni (zaxira) — 7a dizaynida.

## Kutayotgan g'oyalar (bosqichga biriktirilmagan)
- Parol himoyasini mustahkamlash (UIA fokus hodisasi; privacy-guard O'RTA) — J dan keyin alohida `/vazifa` taklif qilinadi.
- Apostrof variantlarini kengaytirish (`´ ʹ ′ ‛ ʽ`) — 0-bosqich vektorlari bilan ko'rib chiqiladi (D-011).
- Rasmiy imlo standarti (~2026-12) chiqqach `engine.c` ni moslash.
- Word/Excel qo'shimchasi (TezYechim namunasi) — 3/4-bosqich bilan qisman qoplanadi.
