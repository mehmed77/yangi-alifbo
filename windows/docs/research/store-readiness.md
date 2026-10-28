# Tadqiqot: Microsoft Store tayyorligi
Sana: 2026-10-28 · Muallif: researcher · Bog'liq: [[STATE]] · [[STORE-READINESS]] · [[DECISIONS]]

> Barcha manbalar 2026-10-28 da tekshirildi. `[n]` — pastdagi "Manbalar" ro'yxatidagi raqam. Manbada topilmagan yoki xulosa (inference) bo'lgan narsa **TEKSHIRILMAGAN** deb belgilangan.

## Xulosa (10 qator)
1. Win32 ilova Store'ga ikki yo'l bilan kiradi: **MSIX** (tavsiya etiladi; Microsoft bepul imzolaydi va CDN'da saqlaydi) yoki **EXE/MSI installer URL** (o'z hostingimiz, imzo bizning zimmamizda) [1][2].
2. EXE yo'li uchun: barcha PE fayllar Microsoft Trusted Root Program CA'si sertifikati bilan imzolangan, versiyali o'zgarmas HTTPS URL, jim o'rnatish (`/S`), offline (stub emas), bundleware yo'q [1][2].
3. Bizning NSIS `/S`, per-user, offline o'rnatuvchimiz mos keladi; asosiy to'siq — **imzo yo'qligi** (jumladan NSIS o'rnatish vaqtida yaratadigan `Uninstall.exe` ham imzolanishi kerak — **TEKSHIRILMAGAN** talqin).
4. Global hook'ni taqiqlaydigan alohida qoida yo'q; xavf 10.2.3 (malware/PUA mezonlari) va 10.5 (shaxsiy ma'lumot) orqali keladi — "aniq ogohlantirish, faollikni ko'rsatish, nazorat, toza o'chirish" talab qilinadi [2][3].
5. Win32 ilovalar uchun **maxfiylik siyosati URL'i doim majburiy** (10.5.1: "Desktop Bridge and Win32 products") — ma'lumot yig'masak ham [2].
6. IARC yosh reytingi so'rovnomasi majburiy (11.11); accessibility belgisi ixtiyoriy va faqat haqiqatan sinalgan bo'lsa qo'yiladi [2][4][5].
7. WACK MSIX uchun ishlatiladi (Desktop Bridge "required" testlar); EXE/MSI uchun WACK haqida rasmiy talab topilmadi [6][7].
8. Developer akkaunt **bepul** (individual 2025-09-10 dan, hozir company ham), ID+selfie tasdiqlash; O'zbekiston Store bozori ro'yxatida bor; bepul ilova uchun payout/tax shart emas (Marketplace hujjati) [8][9][10][11].
9. Arzon imzo: Azure Artifact Signing individual uchun faqat AQSh/Kanada — **bizga yaramaydi**; SignPath Foundation (bepul, OSI litsenziya shart) yoki Certum Open Source (€25–69) real variantlar; eng arzoni — MSIX + Store bepul imzosi [12][13][14][15][16].
10. MSIX yo'lida: `runFullTrust` (restricted, Partner Center'da asoslash), `HKCU\Run` o'rniga `windows.startupTask`, `%APPDATA%` va HKCU yozuvlari virtualizatsiya qilinadi; UIAccess/elevation Store'da taqiqlangan [17][18][19][20][7].

## 1. Topshirish yo'li: MSIX vs EXE/MSI
| Mezon | MSIX | EXE/MSI (URL) |
|---|---|---|
| Imzo | Microsoft bepul imzolaydi ("Free Microsoft code signing and CDN hosting") [1] | Biz imzolaymiz: binary va **barcha PE fayllari**, CA — Microsoft Trusted Root Program a'zosi [1][2] |
| Hosting | Store CDN [1] | O'z HTTPS CDN'imiz; URL versiyali (`.../1.0.0/setup.exe`), keyin o'zgarmasligi kerak; yangilanishda yangi URL [1][21] |
| Jim o'rnatish | — | Majburiy; EXE uchun switch (`/S`) Partner Center'da "Installer parameters"ga yoziladi; UAC dialogi ruxsat [1][21] |
| Offline | — | Stub/web-installer emas, to'liq offline [1][21] |
| Bundleware | — | Taqiqlangan ("must not ... bundle unrelated software") [1][2 §10.2.3] |
| Return code'lar | — | EXE uchun tavsiya (bekor qilindi, disk to'la va h.k.) [21] |
| Qurilma | — | Faqat PC (Windows 10/11 desktop) [2 §10.2.9][21] |

- SHA256 haqida: Store sahifalarida aniq "SHA256" so'zi yo'q, faqat "Trusted Root Program CA" talab qilinadi [1] — SHA256 (Authenticode + RFC3161 timestamp) amaliy standart, lekin **TEKSHIRILMAGAN** (Store manbasida yozilmagan).
- Store EXE URL'dagi faylni nusxalab saqlaydi; agar URL ortidagi fayl almashtirilsa, uni qayta sertifikatsiyadan o'tkazadi [21].
- **Bizga ta'siri:** NSIS `/S`, `RequestExecutionLevel user`, offline — talablarga mos. Imzo yo'q — EXE yo'li hozir yopiq. NSIS o'rnatish vaqtida yaratadigan `Uninstall.exe` ham PE — imzosiz qolsa rad etilishi mumkin (NSIS `!uninstfinalize` bilan imzolash kerak bo'ladi — **TEKSHIRILMAGAN**). Silent rejimda o'rnatgandan keyin ilovani avtomatik ishga tushirish (`.onInstSuccess`) Store qoidasiga zid ekani topilmadi.

## 2. Global hook va siyosat xavfi
- **10.2.3:** mahsulot Microsoft "Unwanted and Malicious Software" mezonlari bo'yicha malware bo'lmasligi kerak [2]. Defender mezonlarida "Password stealer ... often works along with a key logger, which collects and sends information about the keys you press" — ya'ni keylogger *ma'lumotni yig'ib/yuborgan* holda malware [3].
- **Unwanted software ("Lack of choice")**: dastur o'z xatti-harakati va maqsadi haqida "prominent notice" bermasa, faol ekanini ko'rsatmasa, yashirinsa — unwanted; "Software that stores or transmits your activities or data must give you notice and get consent" [3].
- **Lack of control / Installation and removal**: foydalanuvchi to'xtata/o'chira olishi, "Add or Remove Programs" orqali standart uninstall bo'lishi shart [3]; Store 10.2.7 ham toza o'chirishni talab qiladi [2].
- **PUA** toifalari: advertising, bundling, marketing (faoliyatni uchinchi tomonga yuborish), evasion, poor industry reputation [3]. Bizda hech biri yo'q, lekin boshqa AV'lar hook+SendInput'ni "keylogger" deb belgilasa "poor industry reputation" xavfi bor (**TEKSHIRILMAGAN** — amaliy xavf, manbada misol yo'q).
- **10.2.8:** Windows tajribasini o'zgartirish uchun foydalanuvchi roziligi va qo'llab-quvvatlanadigan usul kerak; "use of accessibility APIs ... in unsupported ways" taqiqlangan [2]. UI Automation'ni faqat `IsPassword` o'qish uchun ishlatish "unsupported way" emasligi — **TEKSHIRILMAGAN** (sharhlovchi talqiniga bog'liq).
- **10.1 / 10.1.1:** tavsif, funksiya va cheklovlar aniq yozilishi kerak [2].
- **10.6:** e'lon qilingan capability funksiyaga mos bo'lishi, OS tekshiruvlarini chetlab o'tmaslik [2].
- **Pretsedent:** Microsoft PowerToys Store'da EXE ID (`XP89DCGQ3K6VLD`) bilan mavjud [22]; uning Keyboard Manager'i tizim bo'ylab tugmalarni qayta belgilaydi — hook ishlatishi va EXE sifatida topshirilgani **TEKSHIRILMAGAN** (xotiradan, manbada yo'q).
- **Qanday oshkor qilish:**
  - *Listing tavsifi* (birinchi qatorlar): "Klaviaturani global kuzatadi, faqat sh/ch/o'/g' ketma-ketligini almashtiradi; matn saqlanmaydi/yuborilmaydi; parol maydonida o'chadi; internetga ulanmaydi."
  - *Privacy policy*: "keystroke'lar faqat RAMda, oxirgi 1–2 belgi buferi, diskka yozilmaydi; telemetriya yo'q; settings.ini tarkibi".
  - *Notes for certification* (2000 belgi, "Recommended", real tester o'qiydi) [5]: nima uchun WH_KEYBOARD_LL/WH_MOUSE_LL kerakligi, qanday sinash (Notepad'da `sh` yozish), qanday o'chirish (tray menyu), parol maydoni, elevated oynalar, tarmoq yo'qligi; manba kodi havolasi.
  - *Ilova ichida*: birinchi ishga tushishda ogohlantirish + tray ikonka doimiy (faollik ko'rinib turishi) [3].
- **Bizga ta'siri:** texnik jihatdan taqiq yo'q, lekin sertifikatsiya inson tekshiruviga bog'liq; birinchi ishga tushishda ochiq rozilik oynasi va tray'da "yoqilgan/o'chirilgan" holati bo'lmasa "Lack of choice" asosida rad etish xavfi yuqori. Joriy kodda birinchi ishga tushish oynasi bor-yo'qligi — **TEKSHIRILMAGAN**.

## 3. Maxfiylik, yosh reytingi, accessibility
- **Privacy policy:** 10.5.1 — Personal Information'ga kirsa majburiy, va "Product types that inherently have access to Personal Information must always have privacy policies. These include ... Desktop Bridge and Win32 products" [2]. Partner Center'da URL "Does this product access..." savoliga "ha" bo'lsa majburiy [4] — lekin Win32 uchun siyosat baribir talab qiladi.
- **10.5.4:** shaxsiy ma'lumot saqlansa/yuborilsa — zamonaviy kriptografiya [2]. Bizda yuborish yo'q.
- **Yosh reytingi:** 11.11 — IARC so'rovnomasi majburiy, aniq to'ldirish ishlab chiquvchi mas'uliyati [2]; EXE/MSI submission'da "Age ratings — All questions Required" [4]. Utility ilova uchun natija odatda eng past toifa — **TEKSHIRILMAGAN**.
- **Accessibility:** "This app has been tested to meet accessibility guidelines" — ixtiyoriy; belgilash uchun: accessible names, to'liq klaviatura navigatsiyasi, 4.5:1 kontrast, Inspect/AccChecker, Narrator/High Contrast/High DPI bilan sinov [5].
- **Generative AI** deklaratsiyasi bor — bizga tegishli emas [5].
- **Bizga ta'siri:** GitHub Pages yoki shunga o'xshash joyda o'zbekcha+inglizcha privacy policy sahifasi kerak (MAJBURIY). Accessibility belgisini hozircha qo'ymaslik (tray menyu/sozlamalar oynasi Narrator bilan sinalmagan).

## 4. WACK
- WACK — Windows SDK tarkibida; `appcert.exe test -appxpackagepath ...` bilan ham ishlaydi; Store "may apply all tests from this workflow" [6].
- **Desktop Bridge (MSIX full-trust) required testlari:** App Capabilities (special use), App manifest resources + Branding, Package compliance (manifest, app count, **Registry checks — service/driver yo'qligi**), Platform appropriate files (arxitektura), Supported API, **UAC test ("An app cannot request admin elevation or UIAccess")**, WinRT metadata, Security features (Banned files, Private code signing — `.pfx`/`.snk` paketda bo'lmasin) [7].
- **Optional:** digitally signed PE files, file association verbs, debug configuration, archive files, blocked executables [7].
- Umumiy WACK testlarida BinScope: DEP (`/NXCOMPAT`), ASLR (`/DYNAMICBASE`), SafeSEH (32-bit), shared sections, WXCheck [8b]. mingw bilan bularning yoqilganligi — **TEKSHIRILMAGAN** (`-Wl,--dynamicbase,--nxcompat,--high-entropy-va` tekshirish kerak).
- **EXE/MSI uchun WACK majburiymi:** rasmiy manbada EXE/MSI submission'da WACK talab qilinishi topilmadi (submission sahifalarida tilga olinmaydi [4][21]) — **TEKSHIRILMAGAN**; Microsoft o'z skanerlashini qanday o'tkazishi ochiqlanmagan.
- **Bizga ta'siri:** MSIX tanlansa — manifestda `uiAccess="false"`, `asInvoker` (bizda shunday) UAC testidan o'tadi; x64 build, release, `.pfx` paketga tushmasligi kerak.

## 5. Jismoniy shaxs ro'yxatdan o'tishi (O'zbekiston)
- **Narx:** 2025-09-10 dan individual developerlar uchun ro'yxatdan o'tish bepul, "nearly 200 markets", kredit karta talab qilinmaydi [9]. Joriy hujjat: "there are **no registration fees** for either account type" (individual va company) — faqat `storedeveloper.microsoft.com` orqali yangi oqimda [8]. (Avval individual — 19 USD, company — 99 USD edi; 2022 arxivi [10].)
- **Shartlar:** shaxsiy Microsoft account (MSA; Entra ID faqat company uchun), davlat ID'si + selfie, mobil orqali suratga olish [8]. Individual — "not in relation to their business, trade, or profession", hobbi/shaxsiy loyiha [8]; 10.14: publisher nomi kompaniyaga o'xshasa company akkaunt kerak [2].
- **O'zbekiston:** Store iste'molchi bozorlari ro'yxatida "Uzbekistan" bor [11]; developer ro'yxatdan o'tish joylari ro'yxatining 2022 arxivida "Uzbekistan | 19 USD | 99 USD" bor [10]. Joriy (2026) ro'yxatdan o'tish mamlakatlari ro'yxati endi alohida sahifada yo'q (eski URL yangi sahifaga yo'naltiriladi) — 2026 da O'zbekiston ID'si qabul qilinishi **TEKSHIRILMAGAN** (amalda `storedeveloper.microsoft.com` da sinash kerak).
- **Payout/tax:** "if you only plan to list free offers, you don't need to fill out any tax forms or set up a payout profile" — bu Microsoft Marketplace (commercial) hujjati [12]; Windows Store FAQ: payout/tax faqat sotuv/IAP to'lovlarini olish uchun [23]. Store (iste'molchi) uchun aynan shu iboraning tasdig'i — **TEKSHIRILMAGAN**, lekin ehtimoli yuqori.
- **Bizga ta'siri:** individual akkaunt bepul ochiladi; publisher nomi shaxsiy ism (yoki "Yangi Alifbo" — kompaniyaga o'xshab ketsa 10.14 xavfi). O'zbekiston pasporti/ID-kartasi ID tasdiqlashda qabul qilinishi — amalda sinash.

## 6. Kod imzosi variantlari
| Variant | Narx | Shart | Bizga mosmi | Manba |
|---|---|---|---|---|
| **MSIX + Store imzosi** | Bepul | Faqat Store orqali tarqatilgan MSIX'ga; Store'dan tashqari (GitHub release) imzo bermaydi | **Ha** (Store uchun eng arzon) — lekin MSIX'ga qayta qadoqlash kerak | [1] |
| **Azure Artifact Signing** (sobiq Trusted Signing) | Basic 9.99 USD/oy (5 000 imzo), Premium 99.99 USD/oy (100 000), ortiqcha 0.005 USD/imzo; narx 2024-06-01 dan amal qiladi (Azure Retail Prices API, 2026-10-28 so'rov) | Pullik Azure obuna; Public Trust: tashkilotlar — AQSh, Kanada, EI, UK, Avstraliya, NZ, Yaponiya, J.Koreya, Singapur, Shveytsariya, Norvegiya, Isroil; **individual faqat AQSh yoki Kanada**; EV bermaydi | **Yo'q** (O'zbekistondan individual mumkin emas) | [13][14][15] |
| **SignPath Foundation** | Bepul (OSS uchun) | OSI litsenziya (tijoriy dual-litsenziyasiz), proprietary komponent yo'q, faol, chiqarilgan, malware/PUP yo'q; avtomatik, tekshiriladigan build (CI); sertifikat **SignPath Foundation** nomiga beriladi; maxfiylik/tizim o'zgarishi ogohlantirishlari, uninstall | **Ehtimol** — repo'da LICENSE fayli topilmadi (OSI litsenziya qo'shish kerak); public repo talabi yozilmagan; keyboard hook haqida qoida yo'q, "privacy" bandi bo'yicha qaror ular ixtiyorida | [16][24] |
| **Certum Open Source Code Signing** | Cloud (SimplySign) €49; set (karta+o'quvchi) €69; faqat kod €25 | OSS dasturchilar uchun; individual uchun ruxsat sahifada aniq yozilmagan; 2026-02-27 dan bir sertifikat max 459 kun | **Ehtimol** (eng arzon pullik; Certum — Trusted Root a'zosi **TEKSHIRILMAGAN**, Certum Microsoft ro'yxatida bo'lishi xotiradan) | [25] |
| **Certum Standard (OV)** | Cloud €209; set €169; kod €139 | Tashkilot/shaxs tasdig'i | Mumkin, qimmatroq | [25] |
| **Certum EV** | Cloud €379; set €359; kod €329 | Odatda faqat tashkilot (**TEKSHIRILMAGAN**) | Yo'q (individual) | [25] |
| **Sectigo / boshqa OV/EV** | — | — | **TEKSHIRILMAGAN** (rasmiy narx olinmadi) | — |

- Imzo SmartScreen ogohlantirishini darhol olib tashlamaydi — reputatsiya yuklab olishlar bilan yig'iladi [13].
- **Bizga ta'siri:** Store uchun eng tez/bepul yo'l — MSIX. EXE yo'lini saqlash kerak bo'lsa: SignPath (OSI litsenziya + CI build talab qiladi) yoki Certum Open Source (€25–49/yil).

## 7. MSIX + runFullTrust + hook
- **runFullTrust:** full-trust (`uap10:TrustLevel="mediumIL"`) ilova o'rnatilishi uchun kerak bo'lgan *restricted* capability; Medium IL ilova AppContainer'da ishlamaydi [17]. Restricted capability Partner Center'da "Submission options" sahifasida asoslanadi, tester ko'rib chiqadi; tasdiqlanmasa sertifikatsiya rad [17]. Special-use capability'lar (EnterpriseAuthentication va h.k.) faqat company akkaunt uchun — runFullTrust bunga kirmaydi [7].
- **WH_KEYBOARD_LL MSIX ichida:** rasmiy hujjatda packaged full-trust ilova uchun hook cheklovi topilmadi; WH_KEYBOARD_LL boshqa jarayonga inject qilinmaydi, o'rnatgan thread kontekstida ishlaydi (message loop kerak) [26] — shuning uchun full-trust ilovada ishlashi kutiladi, lekin **TEKSHIRILMAGAN** (rasmiy tasdiq yo'q, amalda sinash kerak). In-process extension'lar (boshqa jarayonga DLL yuklash) MSIX'da qo'llab-quvvatlanmaydi [18] — LL hook DLL inject qilmagani uchun bunga tushmaydi.
- **Hook timeout:** Windows 10 1709+ da max 1000 ms; oshsa hook jim olib tashlanadi [26] — hook'da UIA chaqiruvi uzoq bo'lmasligi kerak (alohida thread tavsiya).
- **Autostart:** MSIX'da HKCU yozuvlari "copied on write to a private per-user, per-app location" [19] — demak `HKCU\...\Run` ga yozish tizimga ko'rinmaydi (xulosa — **TEKSHIRILMAGAN** amalda). O'rniga `windows.startupTask` (`uap5:Extension`, `EntryPoint="Windows.FullTrustApplication"`, `Enabled="true"` mumkin); foydalanuvchi ilovani kamida bir marta ishga tushirishi kerak; Settings > Startup va Task Manager'da foydalanuvchi boshqaradi [20].
- **%APPDATA% virtualizatsiyasi:** Windows 10 1903+: AppData'da *yangi* yaratilgan fayl/papkalar per-user, per-package joyga yo'naltiriladi, lekin ilovaga real joyda ko'rinadi; mavjud fayllarni o'zgartirish ruxsat; uninstall'da o'chiriladi [19]. Bu "virtualized apps" uchun — `packagedClassicApp` mediumIL ilovada qaysi rejim amal qilishi hujjatda noaniq — **TEKSHIRILMAGAN**.
- **Elevated/UIAccess:** Store'da elevation talab qiladigan ilovalar qabul qilinmaydi [18]; WACK UAC testi admin elevation yoki UIAccess'ni taqiqlaydi [7]. SendInput UIPI'ga bo'ysunadi — faqat teng/past integrity ilovalarga input yuboradi [27]. Bizning "elevated oynalarga tegmaslik" mantiqimiz bunga mos.
- **Bizga ta'siri:** MSIX varianti uchun kodda o'zgarish kerak: `HKCU\Run` → `StartupTask` API (yoki manifestda `Enabled="true"`), NSIS o'rniga MSIX manifest (makeappx), x64 build. Settings yo'li ishlashda davom etadi (virtualizatsiya shaffof), lekin uninstall'da o'chiriladi.

## Ochiq savollar / TEKSHIRILMAGAN
1. O'zbekiston 2026 da developer ro'yxatdan o'tish mamlakati sifatida qabul qilinadimi (joriy ro'yxat sahifasi yo'q; faqat 2022 arxivi + Store bozor ro'yxati).
2. O'zbekiston ID-kartasi/pasporti Store ID+selfie tasdiqlashda qabul qilinadimi.
3. Store (iste'molchi) bepul ilova uchun tax/payout talab qilmasligi — rasmiy Store sahifasidagi aniq ibora topilmadi (Marketplace hujjati bor).
4. WH_KEYBOARD_LL + SendInput'ning MSIX full-trust paketda ishlashi — amaliy sinov kerak.
5. Store sertifikatsiya testerlari global keyboard hook'li ilovaga qanday munosabatda — rasmiy misol yo'q; PowerToys pretsedenti hook ishlatishi tasdiqlanmagan.
6. 10.2.8 "accessibility APIs in unsupported ways" — UIA `IsPassword` o'qish bunga kirmasligi.
7. EXE/MSI topshirishda WACK yoki boshqa avtomatik skaner ishlatilishi.
8. NSIS runtime'da yaratgan `Uninstall.exe` imzosiz bo'lsa "all PE files signed" talabi buziladimi.
9. Store sahifasida SHA256 talabi aniq yozilmagan (faqat Trusted Root CA).
10. Certum Open Source individual (yuridik shaxssiz) uchun ochiqligi va Microsoft Trusted Root ro'yxatidagi holati.
11. Sectigo va boshqa OV/EV narxlari (rasmiy sahifadan olinmadi).
12. mingw build'da ASLR/DEP/high-entropy-VA flaglari yoqilganmi (WACK BinScope).
13. MSIX'da `HKCU\Run` yozuvi haqiqatan ishlamasligi (copy-on-write xulosasi) va mediumIL `packagedClassicApp` uchun AppData virtualizatsiyasi rejimi.
14. Ilovada birinchi ishga tushish rozilik oynasi mavjudligi (kod to'liq o'qilmadi).

## Manbalar (raqamlangan URL ro'yxati, kirilgan sana)
Barchasiga kirilgan sana: 2026-10-28.
1. App package requirements for MSI/EXE app (updated 2026-08-24) — https://learn.microsoft.com/en-us/windows/apps/publish/publish-your-app/msi/app-package-requirements
2. Microsoft Store Policies v7.20 (ms.date 2026-09-14) — https://learn.microsoft.com/en-us/windows/apps/publish/store-policies
3. How Microsoft identifies malware and PUA (ms.date 2026-01-29) — https://learn.microsoft.com/en-us/defender-xdr/criteria
4. Create an app submission for your MSI/EXE app (updated 2026-08-24) — https://learn.microsoft.com/en-us/windows/apps/publish/publish-your-app/msi/create-app-submission
5. Product declarations for MSI/EXE app (updated 2026-04-09) — https://learn.microsoft.com/en-us/windows/apps/publish/publish-your-app/msi/product-declarations
6. Windows App Certification Kit (ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/uwp/debug-test-perf/windows-app-certification-kit
7. Windows Desktop Bridge app tests (ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/uwp/debug-test-perf/windows-desktop-bridge-app-tests
8. Open a Microsoft Store developer account (ms.date 2025-09-17, updated 2026-07-17) — https://learn.microsoft.com/en-us/windows/apps/publish/partner-center/open-a-developer-account
   8b. Windows App Certification Kit tests (ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/uwp/debug-test-perf/windows-app-certification-kit-tests
9. Windows Developer Blog, "Free developer registration for individual developers on Microsoft Store" (2025-09-10) — https://blogs.windows.com/windowsdeveloper/2025/09/10/free-developer-registration-for-individual-developers-on-microsoft-store/
10. Account types, locations, and fees (Wayback arxivi 2022-10-14) — http://web.archive.org/web/20221014110618/https://learn.microsoft.com/en-us/windows/uwp/publish/account-types-locations-and-fees
11. Define markets for MSI/EXE app (updated 2026-04-04) — https://learn.microsoft.com/en-us/windows/apps/publish/publish-your-app/msi/market-selection
12. Set up Microsoft Marketplace payout and tax profiles — https://learn.microsoft.com/en-us/partner-center/account-settings/set-up-your-payout-account
13. Artifact Signing FAQ (ms.date 2026-05-14, updated 2026-10-27) — https://learn.microsoft.com/en-us/azure/artifact-signing/faq
14. Quickstart: Set up Artifact Signing (ms.date 2026-05-21) — https://learn.microsoft.com/en-us/azure/artifact-signing/quickstart
15. Azure Retail Prices API, serviceName 'Trusted Signing' (effectiveStartDate 2024-06-01) — https://prices.azure.com/api/retail/prices?$filter=serviceName%20eq%20'Trusted%20Signing' ; sahifa: https://azure.microsoft.com/en-us/pricing/details/artifact-signing/
16. SignPath Foundation — Terms — https://signpath.org/terms
17. App capability declarations (runFullTrust, restricted capability approval) — https://learn.microsoft.com/en-us/windows/apps/package-and-deploy/app-capability-declarations (UWP qisqa sahifasi ms.date 2026-09-08: https://learn.microsoft.com/en-us/windows/uwp/packaging/app-capability-declarations)
18. Prepare to package a desktop application (MSIX) (updated 2025-06-10) — https://learn.microsoft.com/en-us/windows/msix/desktop/desktop-to-uwp-prepare
19. Understanding how packaged desktop apps run on Windows (ms.date 2026-09-30) — https://learn.microsoft.com/en-us/windows/msix/desktop/desktop-to-uwp-behind-the-scenes
20. StartupTask Class — https://learn.microsoft.com/en-us/uwp/api/windows.applicationmodel.startuptask
21. Upload app packages for MSI/EXE app (updated 2025-08-21) — https://learn.microsoft.com/en-us/windows/apps/publish/publish-your-app/msi/upload-app-packages
22. Microsoft PowerToys — Microsoft Store listing — https://apps.microsoft.com/detail/xp89dcgq3k6vld
23. Manage your account (Windows Store FAQ) — https://learn.microsoft.com/en-my/windows/apps/publish/faq/manage-your-account
24. SignPath Foundation — bosh sahifa — https://signpath.org/
25. Certum shop — Code Signing (narxlar, 459 kun qoidasi 2026-02-27) — https://shop.certum.eu/code-signing.html
26. LowLevelKeyboardProc callback (ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/win32/winmsg/lowlevelkeyboardproc
27. SendInput function (UIPI) — https://learn.microsoft.com/en-us/windows/win32/api/winuser/nf-winuser-sendinput
