# Microsoft Store tayyorligi (audit)
Sana: 2026-10-28 · Muallif: architect · Bog'liq: [[STATE]] · [[research/store-readiness]] · [[ROADMAP-WINDOWS]] · [[DECISIONS]] · [[journal/2026-10-28-store-audit]]

> Kod o'qildi (2026-10-28): `src/main.c`, `installer/setup.nsi`, `res/app.manifest`, `res/app.rc`, `build.sh`, `README.md`.
> Build dalili (dispetcher, Docker ubuntu:24.04, `sh build.sh`): `37/37 test o'tdi`, EXIT=0; `dist/YangiAlifbo.exe` 128000 bayt,
> `dist/YangiAlifbo-Setup-1.0.0.exe` 221943 bayt, ikkalasi **imzosiz**; DLL importlari: ADVAPI32, KERNEL32, msvcrt, ole32,
> SHELL32, USER32 (tarmoq DLL yo'q); DllCharacteristics: exe — HIGH_ENTROPY_VA, DYNAMIC_BASE, NX_COMPAT; setup — DYNAMIC_BASE, NX_COMPAT.
> `[N]` — [[research/store-readiness]] dagi manba raqami.

## Xulosa
- **Hozir topshirib bo'lmaydi.** Texnik asos yaxshi (per-user, `/S`, offline, bundleware yo'q, tarmoq yo'q, asInvoker, ASLR/DEP,
  Add/Remove va toza o'chirish), lekin 4 ta majburiy to'siq bor: **kod imzosi yo'q**, **maxfiylik siyosati URL'i yo'q**,
  **ommaviy HTTPS hosting yo'q** (repo private), **ilova ichida hook haqida ochiq ogohlantirish/rozilik yo'q**.
- Eng katta siyosat xavfi — global klaviatura hook (10.2.3 / Defender "Lack of choice" [2][3]). Store EXE o'rnatish **jim** (`/S`)
  bo'lgani uchun o'rnatuvchining Welcome sahifasi ko'rinmaydi — foydalanuvchi ko'radigan yagona tushuntirish 2 qatorli balloon
  (`main.c:488-493`), unda "klaviaturani kuzatadi / matn saqlanmaydi / internet yo'q" yozilmagan. Bu yetarli emas.
- **Tavsiya (FOYDALANUVCHI QARORI KERAK): MSIX yo'li.** Sabab: Microsoft bepul imzolaydi va CDN'da saqlaydi [1] → pul ham,
  hosting ham, ochiq kod ham (D-057 ziddiyati) kerak bo'lmaydi. Narxi: kodda autostart'ni `StartupTask` ga o'tkazish,
  `runFullTrust` asoslash, Windows SDK (makeappx/WACK) — Docker'da yo'q (W-003 cheklovi), hook'ning MSIX'da ishlashi amalda sinalmagan [17][26].
- EXE yo'li kodga tegmaydi, lekin yillik pullik sertifikat (Certum) yoki ochiq kod (SignPath — **D-057 ga zid**) va ommaviy hosting talab qiladi.
- Ikkala yo'lda ham umumiy ish: privacy policy sahifasi, birinchi ishga tushish oynasi, listing matni + Notes for certification, IARC, developer akkaunt.

## Yo'l tanlovi — EXE/MSI URL vs MSIX
| Mezon | EXE (NSIS, URL) | MSIX (Store paketi) |
|---|---|---|
| Imzo narxi | Pullik yoki shartli: Certum Open Source €25–69 (OSS uchun — public repo/litsenziya talabi ehtimoli, TEKSHIRILMAGAN), Certum Standard €139–209, SignPath bepul — OSI litsenziya + ochiq kod shart → **D-057 ga zid**; Azure Artifact Signing — individual faqat AQSh/Kanada → **yaramaydi** [12–16][25] | **Bepul** — Store imzolaydi [1] (faqat Store orqali tarqatilgan paketga) |
| Imzolanadigan fayllar | `YangiAlifbo.exe` + `Setup.exe` + o'rnatish vaqtida yoziladigan `Uninstall.exe` (`setup.nsi:72`) — NSIS `!uninstfinalize` kerak (TEKSHIRILMAGAN [1][2]) | Paket (Store); ichki exe'ni alohida imzolash shart emas |
| Hosting | O'zimiz: versiyali, o'zgarmas HTTPS URL [1][21]; private repo'da GitHub Releases ommaga ochiq emas → alohida joy kerak | Store CDN [1] |
| Kod o'zgarishi | Yo'q (faqat installer'da imzo qadami) | Bor: `HKCU\Run` (`main.c:84-109`, `setup.nsi:88-90`) → `windows.startupTask` [20]; `AppxManifest.xml`, `makeappx`; NSIS Store uchun ishlatilmaydi |
| Hook xavfi | WH_KEYBOARD_LL oddiy jarayonda — ishlashi isbotlangan | Full-trust'da ishlashi kutiladi, lekin rasmiy tasdiq yo'q — amaliy sinov kerak [17][26] |
| Ruxsat/asoslash | Yo'q | `runFullTrust` — restricted capability, Partner Center'da asoslash, tester ko'radi [17] |
| Autostart | Hozirgi `HKCU\Run` ishlaydi | `StartupTask`; Settings > Startup va Task Manager orqali boshqariladi; ilova kamida 1 marta qo'lda ochilishi kerak [20] |
| Sozlamalar (`%APPDATA%`) | O'zgarmaydi | Virtualizatsiya (shaffof), uninstall'da o'chadi; mediumIL rejimi aniqmas [19] |
| Yangilash | Har versiya — yangi URL, Store qayta sertifikatlaydi; ilova o'zini yangilamaydi [21] | Store avtomatik yangilaydi |
| Test vositasi | Rasmiy WACK talabi topilmadi [4][21] | WACK Desktop Bridge testlari [7] — Windows SDK kerak (Docker'da yo'q, W-003) |
| SmartScreen | Imzo bo'lsa ham reputatsiya yig'iladi [13] | Store'dan o'rnatilganda muammo emas (TEKSHIRILMAGAN) |

**Tavsiya:** MSIX (Store) + NSIS'ni Store'dan tashqari tarqatish uchun imzosiz saqlash. **FOYDALANUVCHI QARORI KERAK** (Savol 1–2).
Android'ga ta'siri (D-011): yo'q — `engine.c` ga tegilmaydi.

## Talablar jadvali
Holat: ✅ bajarilgan · ❌ yo'q · ❓ noma'lum (research TEKSHIRILMAGAN yoki foydalanuvchi qarori kerak).
"Bosqich": [[ROADMAP-WINDOWS]] (0–7) raqami; "Joriy" — rozilik oynasi / MSIX prototipi (bosqichlardan oldin); "—" — ish kerak emas. Bog'landi 2026-10-28.

| # | Talab | Holatimiz | Dalil | Nima qilish kerak | Murakkablik 1–5 | Bosqich ([[ROADMAP-WINDOWS]]) |
|---|---|---|---|---|---|---|
| 1 | Topshirish turi (EXE URL yoki MSIX) tanlangan | ✅ | [1][2]; DECISIONS'da W-raqam yo'q | Foydalanuvchi tanlaydi → W-raqam | 1 | ✅ W-004 (MSIX + NSIS) |
| 2 | `YangiAlifbo.exe` Trusted Root CA bilan imzolangan (EXE yo'li) | ❌ | dispetcher: imzosiz; `build.sh:8-10` imzo qadami yo'q [1][2] | Sertifikat olish, `signtool`/`osslsigncode` qadami (kalit gitga kirmaydi — QAT'IY 3) | 3 | 6 · NSIS imzo (qaror) |
| 3 | `Setup.exe` imzolangan (EXE yo'li) | ❌ | dispetcher: imzosiz; `build.sh:11` | `!finalize` bilan imzolash | 2 | 6 · NSIS imzo (qaror) |
| 4 | O'rnatishda yoziladigan `Uninstall.exe` imzolangan (EXE yo'li) | ❌ | `setup.nsi:72` `WriteUninstaller`, `!uninstfinalize` yo'q; talqin TEKSHIRILMAGAN [1] | NSIS ≥3.08 `!uninstfinalize` + imzo buyrug'i | 2 | 6 · NSIS imzo (qaror) |
| 5 | SHA256 Authenticode + RFC3161 timestamp | ❓ | Store manbasida yozilmagan [1] | Amaliy standartga amal qilish (`/fd sha256 /tr`) | 1 | 6 · NSIS imzo (qaror) |
| 6 | Versiyali, o'zgarmas HTTPS URL va hosting (EXE yo'li) | ❌ | repo private (mehmed77/yangi-alifbo) — Releases ommaga ochiq emas; [1][21] | Ommaviy hosting tanlash (Savol 4); URL shabloni `.../1.0.0/YangiAlifbo-Setup-1.0.0.exe` | 2 | 6 · NSIS hosting (Store yo'lida kerak emas) |
| 7 | Jim o'rnatish `/S` | ✅ | `setup.nsi:3` (NSIS ichki), `setup.nsi:97-100` `IfSilent` | Partner Center "Installer parameters" ga `/S` | 1 | 6 · NSIS |
| 8 | EXE return code'lari e'lon qilingan | ❓ | [21] tavsiya; NSIS standart kodlari (0/1/2) research'da yo'q | Partner Center'da 0 = muvaffaqiyat, 1 = bekor, 2 = xato deb yozish (Windows'da sinab) | 1 | 6 · NSIS |
| 9 | Offline (stub emas) installer | ✅ | `setup.nsi:71` exe ichiga joylanadi; Setup 221943 bayt | — | — | 6 · NSIS |
| 10 | Bundleware yo'q | ✅ | `setup.nsi:67-94` — faqat o'z exe, yorliq, reg [1][2 §10.2.3] | — | — | 6 · NSIS |
| 11 | Per-user o'rnatish, admin so'ramaydi | ✅ | `setup.nsi:20-21` (`$LOCALAPPDATA\Programs`, `RequestExecutionLevel user`) | — | — | 6 · NSIS |
| 12 | Add/Remove Programs yozuvi | ✅ | `setup.nsi:76-85` (HKCU Uninstall, Quiet/UninstallString) [3] | — | — | 6 · NSIS |
| 13 | Toza o'chirish (Run kaliti, settings.ini, yorliqlar, papka) | ✅ | `setup.nsi:102-114`; ilova faqat `%APPDATA%\YangiAlifbo\settings.ini` yozadi (`main.c:55-82`) va Run qiymati (`main.c:96-109`) [2 §10.2.7] | Windows'da qo'lda sinov (o'chirgandan keyin reg/papka qolmasligi) — hali sinalmagan | 1 | 6 · qo'lda sinov |
| 14 | Autostart foydalanuvchi tanlovi bilan | ❓ | `setup.nsi:88-90` bo'lim standart YOQILGAN; `/S` da so'ralmay yoziladi; tray'da o'chirish bor (`main.c:397`) [3 "Lack of control"] | Qaror: jim o'rnatishda autostart'ni yoqilgan qoldirish yoki birinchi ishga tushish oynasida so'rash (#19 bilan) | 2 | 6 · qaror (autostart tanlovi) |
| 15 | Jim o'rnatishdan keyin avtomatik ishga tushirish | ❓ | `setup.nsi:97-100`; Store qoidasiga zidligi topilmadi [21] | Notes for certification'da aytib o'tish | 1 | 6 · Notes for certification |
| 16 | Maxfiylik siyosati URL (Win32 uchun doim majburiy) | ❌ | [2 §10.5.1]; repo'da privacy sahifasi/URL yo'q (README, setup.nsi, app.rc da yo'q; Grep "privacy\|maxfiylik" — faqat research) | Uz+En sahifa: hook nima qiladi, RAMda 64 belgilik tarix (`hist[64]`), diskka faqat settings.ini, tarmoq/telemetriya yo'q; joyi — Savol 4 | 2 | 6 · nashr (loyiha tayyor: site/privacy) |
| 17 | Listing tavsifi: funksiya, cheklovlar va hook oshkorligi (10.1, 10.2.3) | ❌ | listing matni yo'q [2][3] | Birinchi qatorlarda: "klaviaturani global kuzatadi, faqat sh/ch/o'/g' ni almashtiradi, matn saqlanmaydi/yuborilmaydi, parolda o'chadi, internet yo'q" | 2 | 6 · listing |
| 18 | "Notes for certification" (≤2000 belgi) | ❌ | yo'q [5] | Nega WH_KEYBOARD_LL/WH_MOUSE_LL, qanday sinash (Notepad'da `sh`), o'chirish (tray, Ctrl+Alt+U), parol/elevated, UIA faqat `IsPassword`, tarmoq yo'q | 2 | 6 · Notes for certification |
| 19 | Birinchi ishga tushishda aniq tushuntirish (prominent notice) | ❌ | `main.c:462,488-493` — faqat balloon: hook/maxfiylik aytilmaydi, rozilik yo'q, Focus Assist/bildirishnoma o'chiq bo'lsa ko'rinmaydi; `/S` da Welcome sahifasi (`setup.nsi:36-37`) ko'rsatilmaydi [3] | Birinchi ishga tushishda `MessageBox`/dialog: nima kuzatiladi, nima saqlanmaydi, qanday o'chiriladi; "Davom etish / Çiqiş"; `FirstRunDone` faqat rozilikdan keyin | 2 | Joriy · W-008 kodi bor, qo'lda sinov kutilmoqda |
| 20 | Faollik ko'rsatkichi (tray ikonka, holat) | ✅ | `main.c` tray ikonka/tooltip; research §6 [13]: "Only the user can promote an icon" — dasturiy yo'l yo'q; `IsPromoted` registri hujjatsiz — ishlatilmaydi (0-bosqich, 2026-10-28) | Rozilik oynasi/README/listing: "ikonkani ^ dan panelga sudrang"; `NIF_GUID` — ixtiyoriy (cheklovlari TEKSHIRILMAGAN) | 1 | 0 audit ✅ → 6 (matn) |
| 21 | Foydalanuvchi nazorati: yoqish/o'chirish, chiqish | ✅ | `main.c:395,400` menyu; `main.c:485` Ctrl+Alt+U [3] | — | — | — |
| 22 | Defender/boshqa AV PUA ("keylogger") xavfi | ❓ | research §5 [10][11][12]: Defender mezoniga tushmaydi (yig'ish/yuborish yo'q, rozilik bor); imzosiz EXE — har versiyada SmartScreen, Win11 Smart App Control **bloklaydi**; Store MSIX — ogohlantirishsiz; boshqa AV heuristikasi TEKSHIRILMAGAN (0-bosqich, 2026-10-28) | 6-bosqich: VirusTotal + WDSI "Software developer" yuborish (ixtiyoriy profilaktika); NSIS imzosi — STATE ochiq savol 3 | 2 | 0 audit ✅ → 6 |
| 23 | Tarmoq va telemetriya yo'q | ✅ | `tools/check_exe.sh` (import allow/deny, delay-import, satrlar, manba) `build.sh` da; `test_net_gate 8/8` (0-bosqich, 2026-10-28) | — | — | 0 ✅ |
| 24 | Elevation yo'q, UIAccess yo'q | ✅ | `app.manifest:5` asInvoker, uiAccess=false; UIAccess bizga yopiq (imzo + Program Files [4][7], WACK) (0-bosqich, 2026-10-28) | — | — | 0 ✅ |
| 25 | Elevated oynalarga tegmaslik (UIPI) | ✅ (2 bo'shliq) | `main.c:143-163` `TokenElevation`, `308-312` o'tkazish; research §2: UIPI IL'ga asoslangan, SendInput rad etilishi jim [2] (0-bosqich, 2026-10-28) | `/vazifa` "Kiritish ishonchliligi": IL tekshiruvi + SendInput natijasi (pastda) | — | 0 audit ✅ → keyingi /vazifa |
| 26 | UIA ishlatilishi 10.2.8 ga mos ("unsupported ways" emas) | ❓ | `main.c:187-196` faqat `GetFocusedElement`+`get_CurrentIsPassword`, alohida oqim `main.c:198-219`; talqin TEKSHIRILMAGAN [2] | Notes for certification'da maqsadni aniq yozish | 1 | 6 · Notes for certification |
| 27 | ASLR/DEP (WACK BinScope) | ✅ | `build.sh` link flaglari aniq; `check_exe.sh` DllCharacteristics (exe 3/3, setup 2/2); `test_net_gate` G4 (0-bosqich, 2026-10-28) | — | 1 | 0 ✅ |
| 28 | Hook tez qaytadi (1000 ms timeout) | ✅ | UIA alohida oqimda (`main.c:198-219`); hook ichida faqat oyna almashganda `process_blocked` (`main.c:161-171`); qayta o'rnatish har 5 daq. (`main.c:484`) va uyg'onishda (`main.c:423-425`) [26] | — | — | — |
| 29 | IARC yosh reytingi so'rovnomasi | ❌ | to'ldirilmagan [2 §11.11][4] | Partner Center'da to'ldirish (utility) | 1 | 6 · IARC |
| 30 | Accessibility deklaratsiyasi | ❓ | ixtiyoriy [5]; tray menyu/MessageBox Narrator bilan sinalmagan | Belgilamaslik (tavsiya) yoki Narrator/High Contrast sinovi | 1 | 6 · qaror (deklaratsiya) |
| 31 | Developer akkaunt (individual, bepul, O'zbekiston) | ❓ | bepul [8][9]; O'zbekiston bozori bor [11]; 2026 da UZ ID qabul qilinishi TEKSHIRILMAGAN [10] | Foydalanuvchi `storedeveloper.microsoft.com` da ochib ko'radi (MSA + ID + selfie) | 2 | 6 · akkaunt |
| 32 | Publisher nomi (10.14: kompaniyaga o'xshamasin) | ❓ | `setup.nsi:13` "Yangi Alifbo" (izohda "o'zgartiring"), `app.rc:20` CompanyName "Yangi Alifbo" [2 §10.14] | Individual akkaunt bo'lsa — shaxsiy ism; setup.nsi va app.rc da bir xil qilish | 1 | 6 · qaror (W-005: "Yangi Alifbo") |
| 33 | Listing materiallari (skrinshot, logo, tavsif uz/en) | ❓ | research'da o'lchamlar/talab yo'q (TEKSHIRILMAGAN); `res/on.ico` max 256×256 — 300×300 PNG yo'q | Partner Center talablarini tekshirish; tray menyu, Qoidalar oynasi, Notepad'dagi natija skrinshotlari; PNG logo | 2 | 6 · listing |
| 34 | MSIX: `runFullTrust` asoslash | ❓ | [17] restricted; individual akkauntga ruxsat (special-use emas) [7] | Asoslash matni (#18 bilan bir xil mazmun) | 1 | 6 · MSIX |
| 35 | MSIX: autostart `windows.startupTask` | ❌ | `main.c:84-109` faqat `HKCU\Run`; MSIX'da HKCU virtualizatsiya [19][20]. **2026-10-28 M7 ✅:** manifestdagi `windows.startupTask` işlaydi (sign out/in → tray o'zi chiqdi) | Manifest yo'li tanlanadi (WinRT shart emas); qoldi — tray menyu bandini paketda o'zgartirish, jim autostart (M7b) | 2 | Joriy · MSIX prototipi (M7) → 6 |
| 36 | MSIX: `%APPDATA%` virtualizatsiyasi | ❓ | `main.c:58-61`; mediumIL rejimi aniqmas [19] | Amalda sinash; uninstall'da settings o'chishi — qabul qilinadi | 2 | Joriy · MSIX prototipi (M8) → 6 |
| 37 | MSIX: WACK (Desktop Bridge testlari) | ❓ | research §1 [20][22][23]: WACK/MakeAppx/SignTool mustaqil Windows SDK'da, VS shart emas; WACK tavsiya, majburiy emas ("Store may apply all tests"); faqat Windows'da, admin konsol (0-bosqich, 2026-10-28) | 6-bosqich: SDK (Signing Tools, App Certification Kit, MSIX vositalari — nomlar TEKSHIRILMAGAN) o'rnatish, `appcert.exe test …` hisobotini dalil sifatida saqlash | 3 | 0 audit ✅ → 6 |
| 38 | MSIX: `AppxManifest.xml`, `makeappx`, x64 | ❌ | manifest yo'q; x64 ✅ (`build.sh:8` `x86_64-w64-mingw32-gcc`) | Manifest (Identity Partner Center'dan), logolar, `makeappx pack` | 3 | Joriy · prototip manifest → 6 (makeappx, Identity) |
| 39 | Versiya mosligi (setup.nsi / app.rc / manifest) | ✅ | `setup.nsi:12,24`, `app.rc:11-12,22,24`, `app.manifest:3` — hammasi 1.0.0(.0) | Xavf: 7 joyda qo'lda; MSIX bo'lsa 8-joy — bitta manbadan generatsiya (ixtiyoriy) | 1 | 6 · versiya bitta manbadan |
| 40 | README/installer va'dalari kod bilan mos | ❌ | Mos: parol (`main.c:302`), admin (`main.c:136-156`), 5 daq. (`main.c:484`), 37 test, settings (`README:24-31` ↔ `main.c:64-82`). Nomos: `setup.nsi:49` "past öng burçagidagi Ş belgisi" — Win11'da overflow'da bo'lishi mumkin; `README:43` "Android/iOS versiyada" — iOS versiya yo'q; README'da maxfiylik/"internetga ulanmaydi" bayonoti yo'q | Matnlarni tuzatish; README'ga maxfiylik bo'limi | 1 | Joriy · W-008 da tuzatildi, qo'lda sinov kutilmoqda |
| 41 | Ochiq kod litsenziyasi (faqat SignPath varianti uchun) | ❌ | LICENSE yo'q (repo ildizi va `windows/`); repo private; **D-057** (`docs/DECISIONS.md:645-646`): "ochiq kod — hozircha YO'Q" → SignPath (OSI + ochiq repo [16]) **D-057 ga zid** | Faqat foydalanuvchi D-057 ni qayta ko'rsa | 3 | — (SignPath yo'q: D-057) |
| 42 | Imzo kalitlari gitga kirmasligi | ✅ | `windows/.gitignore` (`*.pfx *.p12 *.pvk *.key signing/`) | — | — | — |
| 43 | SmartScreen reputatsiyasi (EXE, Store'dan tashqari) | ❓ | [13] imzo darhol yechmaydi | Kutish/yuklab olishlar; Store yo'lida ahamiyatsiz | 1 | 6 · NSIS imzo |
| 44 | Uchinchi tomon litsenziya eslatmasi (Unicode jadvali) | ❌ | `src/engine_uni.h` — JDK 21 dan olingan UCD ma'lumoti exe'ga kompilyatsiya qilinadi (W-016); matn `third_party/unicode/LICENSE` da (Unicode, Inc. License Agreement — Data Files and Software), lekin installer/"Haqida"/README'da eslatma yo'q (privacy-guard, 1-bosqich) | Installer yoki "Haqida"da eslatma + LICENSE nusxasi; URL satrlari `check_exe --setup` darvozasini yiqitmasligini tekshirish | 1 | 6 |

**Jami: 44 talab — ✅ 15 · ❌ 14 · ❓ 15.**

## Tavsiya etilgan tartib
1. **Foydalanuvchi qarorlari** (pastdagi 1–6): yo'l (MSIX/EXE), imzo manbai, privacy hosting, publisher nomi → architect W-raqam yozadi.
2. **Developer akkaunt** ochish (individual, bepul) — O'zbekiston ID qabul qilinishini erta bilish (#31); ilova nomini band qilish.
3. **Ilova o'zgarishi:** birinchi ishga tushish oynasi (#19), autostart tanlovi (#14), matnlar (#40) — EXE va MSIX uchun umumiy, kichik hajm.
4. **Privacy policy** sahifasi (uz+en) va README maxfiylik bo'limi (#16, #40); privacy-guard tekshiruvi.
5. **Listing paketi:** tavsif (#17), Notes for certification (#18, #26, #15), skrinshotlar/logo (#33), IARC (#29), accessibility — belgilamaslik (#30).
6. Yo'lga qarab:
   - **MSIX:** Windows SDK muhiti (W-003 cheklovi bo'yicha qaror) → hook+SendInput+UIA'ni full-trust paketda amalda sinash (#34–36) → `StartupTask` (#35) → manifest/makeappx (#38) → WACK (#37).
   - **EXE:** sertifikat olish → exe/setup/Uninstall.exe imzosi (#2–5) → ommaviy versiyali URL (#6) → return code'lar (#8).
7. Imzolangan/paketlangan build'ni Defender va VirusTotal bilan tekshirish (#22); Windows'da toza o'rnatish/o'chirish qo'lda sinovi (#13).
8. Topshirish; rad etilsa — sabab bo'yicha journal + qayta topshirish.

## Foydalanuvchi qarorlari kerak
1. **Yo'l:** MSIX (tavsiya: bepul imzo + CDN, lekin kod o'zgarishi va Windows SDK) yoki EXE/NSIS URL (kod o'zgarmaydi, lekin imzo + hosting)?
2. **Imzo (EXE tanlansa):** (a) Certum pullik — Open Source €25–69 (OSS shartlari, ehtimol public repo — TEKSHIRILMAGAN) yoki Standard €139–209/yil;
   (b) ochiq kod + SignPath (bepul) — **D-057 ("ochiq kod — hozircha yo'q", 2026-10-27) ga zid**, D-057 ni qayta ko'rish kerak bo'ladi;
   (c) imzosiz EXE — Store'ga yaramaydi. (MSIX tanlansa — imzo savoli yo'qoladi.)
3. **Windows SDK muhiti (MSIX yoki signtool uchun):** Windows'ga SDK o'rnatishga ruxsatmi yoki CI (GitHub Actions windows runner, private repo daqiqalari)? — W-003 "Cheklov" bandi bo'yicha alohida qaror.
4. **Privacy policy (va EXE bo'lsa installer) qayerda joylashadi:** GitHub Pages private repo'dan (pullik GitHub reja kerak bo'lishi mumkin — TEKSHIRILMAGAN), faqat sahifa uchun alohida **public** repo (kod ochilmaydi, D-057 bilan mos), yoki boshqa hosting/domen?
5. **Publisher nomi:** shaxsiy ism (individual akkaunt, 10.14 xavfisiz) yoki "Yangi Alifbo" (company akkaunt kerak bo'lishi mumkin)?
6. **Autostart standarti:** jim o'rnatishda (Store) autostart avtomatik yoqilsinmi yoki birinchi ishga tushish oynasida so'ralsinmi?
7. **Birinchi ishga tushish oynasi** — rozilik ("Davom etish / Çiqiş") ko'rinishida bo'lsinmi yoki faqat ma'lumot? (Tavsiya: rozilik.)
8. **Accessibility belgisi:** hozircha qo'yilmasinmi (tavsiya) yoki Narrator/High Contrast sinovi rejaga kiritilsinmi?

## Xavflar
- **Sertifikatsiya inson tekshiruviga bog'liq:** global hook rasman taqiqlanmagan, lekin "keylogger" talqini — rad etish xavfi yuqori; #17–#19, #26 yumshatadi [2][3]. PowerToys pretsedenti tasdiqlanmagan [22].
- **MSIX'da hook ishlashi rasman tasdiqlanmagan** [17][26] — MSIX ishga kirishishdan oldin prototip sinovi kerak; ishlamasa EXE yo'liga qaytish (imzo xarajati).
- **`StartupTask` C'dan** — WinRT aktivatsiyasi tashqi kutubxonasiz murakkab (murakkablik 4); oddiyroq: manifestda `Enabled="true"` va menyudagi "Windows bilan birga" bandini Settings > Startup'ga yo'naltirish.
- **D-057 ziddiyati:** SignPath (va ehtimol Certum Open Source) ochiq kodni talab qiladi — foydalanuvchi qarorisiz tanlanmaydi.
- **Hosting maxfiyligi:** private repo — Releases/Pages ommaga ko'rinmaydi; public repo ochilsa CLAUDE.md "ommaviy bo'lsa — to'xta" qoidasi ishga tushadi.
- **O'zbekiston ID** developer tasdiqlashda qabul qilinmasligi — butun rejani to'xtatadi; birinchi navbatda tekshirish.
- **Defender/AV false positive** (hook + SendInput) — imzosiz build'da ehtimol yuqoriroq (TEKSHIRILMAGAN).
- **Versiya 7 joyda qo'lda** (#39) — yangilashda nomuvofiqlik; Store EXE yangilanishi yangi URL talab qiladi.
- **Vault:** `windows/CLAUDE.md:1` `@docs/STATE.md` ni import qiladi, lekin `windows/docs/STATE.md` mavjud emas (2026-10-28) — yakun bosqichida yaratilishi kerak.
- **ROADMAP:** 0–7 bosqich kiritildi (2026-10-28); Store topshirish asosan 6-bosqichda, Joriy ishlar (prototip, rozilik sinovi) undan oldin.
