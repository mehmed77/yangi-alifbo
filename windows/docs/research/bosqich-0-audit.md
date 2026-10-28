# Tadqiqot: 0-bosqich auditi (yig'ish vositalari, UIPI, UWP, o'yinlar, AV/SmartScreen, tray, ASLR/DEP, tarmoq darvozasi)
Sana: 2026-10-28 · Muallif: researcher · Bog'liq: [[STATE]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[STORE-READINESS]] · [[research/store-readiness]] · [[design/msix-prototype]]

> `[n]` — pastdagi "Manbalar" ro'yxati (hammasi 2026-10-28 da tekshirildi). `[SR-n]` — [[research/store-readiness]] dagi manba n (qayta izlanmadi).
> Manbada yo'q xulosa — **TEKSHIRILMAGAN**. Forum/blog — "ikkilamchi".
> Kod qatorlari joriy holatdan: dispetcher aytgan `main.c:116`, `136-156` hozir siljigan — elevation tekshiruvi `main.c:143-163` (`process_blocked`), qo'llanishi `main.c:308` (`kb_proc`), `SendInput` — `main.c:242`.

## Xulosa (10 qator)
1. **Vositalar:** VS shart emas — mustaqil Windows SDK (oxirgisi 10.0.28000.2957 / 10.0.26100.9457, 2026-09) ichida MakeAppx, SignTool va WACK bor [21][22][20]. WACK — faqat Windows'da, faol foydalanuvchi sessiyasida, admin konsolda [20].
2. **WACK va Store:** Microsoft MSIX'ni topshirishdan oldin WACK'ni tavsiya qiladi ("Make sure to test…") va "Store may apply all tests from this workflow" deydi [23][20] — majburiy lokal qadam emas, lekin Store xuddi shu testlarni qo'llashi mumkin; MSIX'ni Store qayta imzolaydi, bizning sertifikat shart emas [23].
3. **Elevated oynalar:** SendInput UIPI bo'yicha faqat teng/past integrity'ga yozadi, bloklansa return/GetLastError buni ko'rsatmaydi (jim) [2]. LL hook'ning yuqori IL oynalar kiritishini "o'qishi" UIAccess huquqi sifatida sanaladi [4] — demak oddiy (medium) jarayon uni ko'rmasligi kutiladi (**TEKSHIRILMAGAN** to'g'ridan-to'g'ri hujjat yo'q).
4. **Mavjud himoya to'g'ri yo'nalishda** (fail-closed, hodisa o'tkaziladi), lekin 2 ta bo'shliq: `TokenElevation` o'rniga **integrity level** solishtirish kerak (UIPI IL'ga asoslangan [2][5]) va `SendInput` qaytgan qiymati tekshirilmaydi (`main.c:242`).
5. **UWP/AppContainer:** LL hook Store ilovalari uchun ham chaqiriladi (o'rnatgan oqimda) [3]; AppContainer — past IL, SendInput ruxsat [2][5]. Foreground oyna PID'i `ApplicationFrameHost.exe` bo'ladi — ExcludeApps UWP nomini ko'rmaydi (ikkilamchi [25]).
6. **Secure desktop** (UAC so'rovi, Ctrl+Alt+Del, qulflangan ekran): hook faqat o'z desktop'ida [3]; secure desktop'da faqat SYSTEM jarayonlar [6] — bizga hech narsa kelmaydi (xavfsiz).
7. **O'yinlar:** anti-cheat (EAC/BattlEye/Vanguard) LL hook/SendInput haqida rasmiy qoida topilmadi — **TEKSHIRILMAGAN**; asosiy amaliy xavf — o'yinda `s`+`h` bosilsa Backspace + `ş` yuboriladi. Tavsiya: `SHQueryUserNotificationState` = `QUNS_RUNNING_D3D_FULL_SCREEN` da almashtirmaslik [8][9] + ExcludeApps.
8. **AV/SmartScreen:** imzosiz exe — "Windows protected your PC"; EV endi reputatsiya bermaydi; Store ilovasida SmartScreen yo'q [10]. Win11 Smart App Control imzosiz faylni bloklaydi [10][11]. False positive — WDSI portali, "Software developer" toifasi [12].
9. **Tray (#20):** yangi ikonka standart bo'yicha overflow'ga tushadi va "Only the user can promote an icon" [13] — rasmiy dasturiy yo'l yo'q; `IsPromoted` registr kaliti hujjatsiz (ikkilamchi [28][29]) — ishlatilmaydi.
10. **ASLR/DEP (#27):** GNU ld MinGW uchun `--dynamicbase`, `--nxcompat` va 64-bit'da `--high-entropy-va` standart yoqiq [14] (2.36 dan [15][16]); Ubuntu 24.04 — binutils 2.41 [17]. **Tarmoq darvozasi (#23):** objdump import'lari delay-load, `LoadLibrary`/`CoCreateInstance` orqali yuklashni ushlamaydi — manba-kod grep + delay-import katalogi + `strings -el` qo'shilsin [18][19].

## 1. Yig'ish vositalari (#37) — W-003, W-007, 6-bosqich
| Vosita | Qayerdan | Izoh |
|---|---|---|
| MakeAppx | Windows SDK yoki VS; `C:\Program Files (x86)\Windows Kits\10\bin\<build>\<arch>\makeappx.exe` (yoki `App Certification Kit\`) [22] | Blokmap standart SHA256 [22]; Store talabi ham SHA2-256 [23] |
| SignTool | Windows SDK (SAC sahifasi "included with Visual Studio" deydi [11]; MakeAppx sahifasi SDK yo'lini ko'rsatadi [22]) | Store uchun MSIX imzosi shart emas — Store qayta imzolaydi [23]; lokal sideload uchun publisher = sertifikat subject [22] |
| WACK (`appcert.exe`) | "included in the Windows SDK" [20]; standart yo'l `C:\Program Files (x86)\Windows Kits\10\App Certification Kit\` [20] | Windows 10+, Developer Mode, admin konsol, faol sessiya (Session0 da emas) [20]; `appcert.exe test -appxpackagepath … -reportoutputpath …` [20] |
| SDK versiyasi | Windows SDK 10.0.28000.2957 (2026-09) yoki 10.0.26100.9457 (2026-09); Installer va ISO alohida [21] | NuGet feed ham bor [21] |

- **VS'siz yetarlimi:** MakeAppx va WACK SDK tarkibida [22][20] — VS shart emas. SDK installer'da aynan qaysi "feature" belgilanishi (masalan "Windows App Certification Kit", "Signing Tools") nomlari — **TEKSHIRILMAGAN** (installer UI'da ko'rish kerak).
- **Minimal ro'yxat (tavsiya):** Windows SDK (mustaqil installer) → faqat: Signing Tools, Windows App Certification Kit, MSIX/AppX vositalari (MakeAppx). C/C++ kompilyator kerak emas — exe Docker'da (W-003) yig'iladi. Nomlar **TEKSHIRILMAGAN**.
- **Muqobil:** `Microsoft.Windows.SDK.BuildTools` NuGet paketida makeappx/signtool bor (ikkilamchi [32]) — WACK unda yo'q (**TEKSHIRILMAGAN**). Linux/Docker'da MSIX yig'ish (msix-packaging `makemsix pack`) — **TEKSHIRILMAGAN**.
- **Desktop Bridge testlari hali amaldami:** WACK sahifasi (2025-07-14) "Tests for Windows Desktop Bridge Apps are now supported" deydi [20]; testlar ro'yxati [SR-7]. MSIX talablar sahifasi WACK'ni topshirishdan oldin ishga tushirishni ikki joyda tavsiya qiladi [23]. Partner Center o'zi qaysi avtomatik testlarni bajarishi ochiqlanmagan; "Microsoft Store may apply all tests from this workflow" [20] — **demak lokal WACK — majburiy emas, lekin rad etilish xavfini kamaytiradi**.
- **Bizga ta'siri:** 6-bosqich uchun foydalanuvchi qadami — faqat Windows SDK (VS'siz) o'rnatish; WACK natijasini dalil sifatida saqlash. Tarmoq/tashqi kutubxona qo'shilmaydi (SDK — faqat yig'ish vositasi, dasturga kirmaydi).

## 2. Admin (elevated) oynalar — UIPI (#24, #25)
**Faktlar:**
- SendInput "is subject to UIPI. Applications are permitted to inject input only into applications that are at an equal or lesser integrity level"; bloklansa "neither GetLastError nor the return value will indicate the failure was caused by UIPI blocking" [2]. Ya'ni: **jim xato**.
- Integrity: standart foydalanuvchi — medium, elevated — high, xizmatlar — system [5].
- UIAccess bilan ishga tushgan jarayon "Has read input for all integrity levels using low-level hooks, raw input, GetKeyState, GetAsyncKeyState" va "Can drive any application window using SendInput" [4]. Bu imtiyoz UIAccess'ga xos deb sanalgani — oddiy medium jarayonning LL hook'i yuqori IL oyna fokusdaligida tugmalarni olmasligini bildiradi. **TEKSHIRILMAGAN** (to'g'ridan-to'g'ri rasmiy jumla topilmadi; ikkilamchi: kanata "doesn't work in elevated apps" [24], AutoHotkey + UIAccess [30]).
- UIAccess bizga yopiq: imzo + Program Files talab qiladi [4][7], Store/WACK UAC testi taqiqlaydi [SR-7]. `app.manifest:5` — `asInvoker`, `uiAccess="false"` ✅.

**Joriy kod (`main.c:143-163`, `308`):**
| Holat | Kod nima qiladi | Baho |
|---|---|---|
| Biz medium, fokus — elevated jarayon | `TokenIsElevated` → `blocked=1` → `CallNextHookEx`, yutilmaydi | ✅ To'g'ri: hook hodisani olsa ham, olmasa ham tugma yo'qolmaydi |
| `OpenProcess` / `OpenProcessToken` muvaffaqiyatsiz (SYSTEM, himoyalangan jarayon) | `blocked=1` | ✅ fail-closed |
| Fokus yo'q (`fg == NULL`, desktop almashgan) | `g_fgBlocked=1` (`main.c:176`) | ✅ |
| Biz elevated ishga tushgan | tekshiruv o'tkazib yuboriladi | ✅ (high → medium/high ga yozish mumkin [2]); SYSTEM jarayon — `OpenProcess` xatosi bilan bloklanadi |
| **Fokus — IL yuqori, lekin `TokenIsElevated=0`** (masalan UIAccess jarayonlar: ekran klaviaturasi, Lupa) | bloklanmaydi → tugma yutiladi, SendInput jim rad etilishi mumkin → **harf yo'qoladi** | ⚠️ Bo'shliq — UIPI IL'ga asoslangan [2][5]; bunday jarayonlar IL'i — **TEKSHIRILMAGAN** |
| **SendInput qaytgan qiymat** (`main.c:242`) | tekshirilmaydi; original tugma baribir yutiladi (`return 1`) | ⚠️ 0 qaytsa ("blocked by another thread" [2]) foydalanuvchi harfi yo'qoladi |

**Tavsiyalar (architect uchun, kod yozilmadi):**
1. `TokenElevation` o'rniga (yoki qo'shimcha) `GetTokenInformation(TokenIntegrityLevel)` — fokus jarayon IL'i > o'zimizniki bo'lsa bloklash (UIPI qoidasi bilan bir xil mezon [2][5]).
2. `send_action` qaytgan sonni tekshirish: 0 bo'lsa `engine_reset` va original tugmani `CallNextHookEx` bilan o'tkazish (SendInput hodisalarni ketma-ket, aralashtirmasdan qo'shadi [2] — 0 = hech narsa qo'shilmagan). UIPI holatini bu ushlamaydi [2] — shuning uchun 1-band asosiy himoya.
- **Bizga ta'siri:** QAT'IY 2 ("elevated oynalarga tegilmaydi") bajarilmoqda; IL tekshiruvi uni "UIPI bloklaydigan har qanday oyna"ga kengaytiradi. Tarmoq/kutubxona kerak emas (advapi32 — allaqachon ishlatiladi).

## 3. UWP / Store ilovalari, Windows Terminal, brauzerlar, maxsus ekranlar
- **UWP (AppContainer):** `WH_KEYBOARD_LL` uchun Store ilovalari jarayonlariga DLL yuklanmaydi, "notification is delivered on the installer's thread" [3] — LL hook ishlaydi. AppContainer past IL'da [5] → SendInput (medium → past) ruxsat [2]. Amalda: MSIX prototipida Notepad (Win11'da paketli ilova) va Edge'da almashtirish ishladi ([[STATE]] M0–M8).
- **Foreground PID:** UWP oynasining yuqori darajadagi oynasi `ApplicationFrameHost.exe` ga tegishli, ilova jarayoni — ichki `Windows.UI.Core.CoreWindow` (ikkilamchi [25]). Natija: `process_blocked` IL tekshiruvi frame-host bo'yicha (medium) o'tadi — xavfsiz; lekin **ExcludeApps UWP ilova nomi bilan ishlamaydi** (frame-host nomi bilan hammasi bloklanadi).
- **Windows Terminal:** o'ziga xos cheklov hujjati topilmadi — **TEKSHIRILMAGAN**; administrator tab/oyna — elevated jarayon → 2-bo'lim himoyasi. `KEYEVENTF_UNICODE` terminalda to'g'ri chiqishi — qo'lda sinov (1-bosqich vektorlari).
- **Brauzerlar:** oyna egasi — asosiy (medium) jarayon; renderer sandbox'i input yo'liga ta'siri — **TEKSHIRILMAGAN**; Edge'da M-sinov o'tdi ([[STATE]]).
- **UAC so'rovi / Ctrl+Alt+Del / LogonUI:** hook "all threads in the same desktop as the calling thread" bilan cheklangan [3]; secure desktop'da "only trusted processes running as SYSTEM" [6]. Secure desktop o'chirilgan bo'lsa UAC oynasi foydalanuvchi desktop'ida, lekin SYSTEM (`consent.exe`) — `OpenProcess` xatosi → bloklanadi (`main.c:123`; consent.exe IL — **TEKSHIRILMAGAN**).
- **Qulflangan ekran:** `QUNS_NOT_PRESENT` — "machine is locked" [9]; qulf vaqtida input desktop'i qaysi ekanligi va hook chaqirilishi — **TEKSHIRILMAGAN**. Parol kiritish oynasi baribir Winlogon/SYSTEM tomonida — bizga yetib bormasligi kutiladi (**TEKSHIRILMAGAN**).
- **Bizga ta'siri:** UWP'da ishlaydi; ExcludeApps hujjatida "UWP ilovalarini nomi bilan istisno qilib bo'lmaydi" deb yozish yoki CoreWindow PID'ini topish (architect qarori).

## 4. O'yinlar (to'liq ekran, raw input, anti-cheat)
- **LL hook mexanikasi:** boshqa jarayonga inject qilinmaydi, kontekst o'rnatgan jarayonga qaytadi [1] — o'yin jarayoniga DLL kirmaydi. Har tugma bizning oqimga yuboriladi — kechikish hook ishlov vaqtiga bog'liq; Microsoft LL hook o'rniga monitoring uchun raw input'ni tavsiya qiladi [1] (bizga mos emas — raw input tugmani yuta olmaydi; **TEKSHIRILMAGAN** talqin).
- **Timeout:** hook `LowLevelHooksTimeout` dan uzoq ishlasa — Windows 7+ da **jim olib tashlanadi**, ilova bilmaydi; Win10 1709+ da max 1000 ms [1]. Bizda: hook ichida faqat `OpenProcess`/token so'rovi (oyna almashganda), UIA alohida oqimda; `TIMER_REHOOK` har 5 daqiqada qayta o'rnatadi (`main.c:514`, `559`) — mos yondashuv. O'yin CPU'ni to'liq band qilganda timeout xavfi — **TEKSHIRILMAGAN**.
- **Raw input / DirectInput o'yinlar:** LL hook `return 1` bilan yutilgan tugma raw input (`WM_INPUT`) oqimidan ham olib tashlanadimi — rasmiy jumla topilmadi, **TEKSHIRILMAGAN**.
- **Asosiy amaliy xavf (kod mantiqidan):** o'yinda `s` keyin `h` (yoki `c`+`h`, `o`+`'`) bosilsa `engine_char` Backspace + `ş` yuboradi va `h` ni yutadi — boshqaruv buziladi. Bu manbaga emas, `main.c:314-327` ga asoslangan.
- **Anti-cheat:** EAC, BattlEye, Vanguard'ning LL hook yoki SendInput haqida rasmiy qoidasi topilmadi — **TEKSHIRILMAGAN**. Ikkilamchi: Riot xodimi deb belgilangan javob — klaviatura dasturlari kiritishi "sometimes blocked", "not something we ban for" [26]; Vanguard "Interception" drayverli remapper bilan ishga tushmagan holat [27] (bizda drayver yo'q). BattlEye o'yin jarayoniga inject qiluvchi ilovalarni bloklaydi (Wikipedia, ikkilamchi) — biz inject qilmaymiz [1].
- **ExcludeApps yetarlimi:** yo'q — foydalanuvchi har o'yin nomini bilishi kerak. Qo'shimcha: `SHQueryUserNotificationState` (shell32, Vista+) [8]: `QUNS_RUNNING_D3D_FULL_SCREEN` — "full-screen (exclusive mode) Direct3D application is running"; `QUNS_BUSY` — to'liq ekran ilova **yoki** Presentation Settings [9]. Tavsiya: `D3D_FULL_SCREEN` da almashtirmaslik (oyna almashganda tekshirish, hook ichida emas). `QUNS_BUSY` ga tayanmaslik — to'liq ekran brauzer/hujjatda ham yoziladi. Borderless "fullscreen" o'yinlar bu API bilan aniqlanishi — **TEKSHIRILMAGAN**; ular uchun ExcludeApps + Ctrl+Alt+U qoladi. To'liq ekran ishga tushishi/to'xtashi haqida xabar kelmaydi [8] — so'rov bilan tekshirish kerak.
- **Bizga ta'siri:** internetsiz, kutubxonasiz yechim (shell32 allaqachon bog'langan). Listing/README'da "o'yinlarda — Ctrl+Alt+U bilan öçiriş" ogohlantirishi.

## 5. Antivirus / SmartScreen (#22)
- **Defender mezonlari:** keylogger ma'lumotni yig'ib/yuborsa malware; xatti-harakat haqida ogohlantirish va rozilik bo'lmasa unwanted [SR-3]. Bizda rozilik oynasi (W-008), tray, saqlash/yuborish yo'q — mezonga tushmaydi. Boshqa AV'lar (heuristik "keylogger" belgisi) haqida rasmiy ma'lumot yo'q — **TEKSHIRILMAGAN** (VirusTotal bilan amaliy tekshiruv, 6-bosqich).
- **SmartScreen (2026-05-04 sahifa) [10]:**
  - Imzosiz: "Windows protected your PC", "Run anyway" kerak; korporativ siyosat butunlay to'sishi mumkin. Self-signed = imzosiz.
  - Imzosiz faylda reputatsiya **har versiyada noldan**; imzolangan — sertifikat reputatsiyasi to'planadi.
  - **EV endi SmartScreen'ni chetlab o'tmaydi** ("this behavior no longer exists"); OV/EV — reputatsiya to'planguncha ogohlantirish, faqat publisher nomi ko'rinadi.
  - **Store:** "Store-distributed apps are signed by a Microsoft certificate and are never subject to SmartScreen download warnings."
  - Iste'molchi SmartScreen uchun qo'lda ko'rib chiqishga yuborish mexanizmi yo'q — reputatsiya yuklab olishlar bilan; WDSI portali — korporativ IT uchun.
  - "Do not sign potentially unwanted applications" — aks holda sertifikat salbiy reputatsiya oladi.
- **Smart App Control (Win11):** imzosiz faylni ijobiy reputatsiyasiz bloklaydi, faqat Internetdan yuklanganlarga emas [10]; faqat ishonchli provayder sertifikatlari hisobga olinadi, Artifact Signing — afzal yo'l [11] (bizga yopiq — [SR-13][SR-14]). Imzolangan, lekin yangi faylning SAC'da bloklanishi haqida xabarlar bor (ikkilamchi [31]).
- **False positive yuborish:** `https://www.microsoft.com/en-us/wdsi/filesubmission` — "Software developer: Software providers wanting to validate detection of their products"; max 50 MB; Microsoft account bilan natijani kuzatish; installer/ko'p faylli arxivlar ustuvorligi past [12].
- **Bizga ta'siri:** STATE ochiq savol 3 (NSIS EXE imzosiz qoladimi) — imzosiz qolsa SmartScreen ogohlantirishi har versiyada qaytadi va SAC yoqilgan Win11'da ishga tushmaydi; **Store MSIX — yagona bepul ogohlantirishsiz yo'l** [10][23]. Imzosiz/imzoli exe'ni WDSI'ga "Software developer" sifatida oldindan yuborish — ixtiyoriy profilaktika.

## 6. Win11 tray overflow (#20)
- "When an icon is added to the notification area on Windows 7, it is added to the overflow section … by default. **Only the user can promote an icon** from the overflow … although … the system can temporarily promote an icon … as a short preview (under one minute)" [13]. Hujjat Win11 uchun alohida yangilanmagan (ms.date 2018, updated 2025-04-15) — Win11'da ham shunday ekanini foydalanuvchi kuzatuvi va forumlar tasdiqlaydi (ikkilamchi [28]).
- Sozlash yo'li (ikkilamchi): Sozlamalar → Shaxsiylashtirish → Vazifalar paneli → "Other system tray icons" / ikonkani sudrab chiqarish [28]. Registr `HKCU\Control Panel\NotifyIconSettings\…\IsPromoted` — hujjatsiz, ishonchsiz [29]; QAT'IY 4 ruhiga ham zid (foydalanuvchi sozlamasini o'zgartirish) — **ishlatilmaydi**.
- Microsoft tavsiyasi: doimiy ikonka qo'yishdan oldin foydalanuvchidan ruxsat va menyuda olib tashlash imkoni [13]; GUID bilan identifikatsiya (`NIF_GUID`) Windows 7+ uchun afzal [13] (bizda `hWnd`+`uID`).
- **Bizga ta'siri:** dastur o'zi ko'rsata olmaydi — rozilik oynasi (#19) va README'da "ikonkani ^ dan panelga sudrang" ko'rsatmasi; "faollik ko'rinadi" talabi [SR-3] uchun Ctrl+Alt+U balloon xabari ham qoladi. `NIF_GUID` ga o'tish — ixtiyoriy (exe yo'li o'zgarishi bilan bog'liq cheklovlar — **TEKSHIRILMAGAN**).

## 7. ASLR/DEP (#27)
- GNU ld qo'llanmasi: `--dynamicbase` — "enabled by default for MinGW targets"; `--nxcompat` — "enabled by default for MinGW targets"; `--high-entropy-va` — "enabled by default for 64-bit PE images in MinGW targets", `--dynamicbase` va `--enable-reloc-section` ni ham yoqadi [14].
- O'zgarish binutils **2.36** da kirgan (PR 19011) [15][16]. Ubuntu 24.04 (noble) `binutils-mingw-w64` — 2.41 asosida [17] → bizning Docker build'da standart yoqiq (dispetcher objdump natijasi bilan mos: DYNAMIC_BASE, NX_COMPAT, HIGH_ENTROPY_VA).
- **Tavsiya:** `build.sh:10` ga `-Wl,--dynamicbase,--nxcompat,--high-entropy-va` aniq yozish — kelajakda boshqa toolchain/distro (masalan Cygwin uchun standart qaytarilgan [15]) yoki eski binutils'da jim yo'qolmasligi uchun. Qo'shimcha darvoza: `objdump -p dist/YangiAlifbo.exe` chiqishida `DllCharacteristics` da uchala bayroq borligini `grep` bilan tekshirib, yo'q bo'lsa yig'ishni to'xtatish. NSIS setup (32-bit) uchun `HIGH_ENTROPY_VA` qo'llanilmaydi [14] (faqat 64-bit).
- **Bizga ta'siri:** xavf past (allaqachon yoqiq); aniq flag — arzon sug'urta, WACK BinScope testlari [SR-8b] uchun dalil.

## 8. Tarmoq-DLL darvozasi (#23)
**Statik `objdump -p … | grep "DLL Name"` nimani ushlamaydi:**
1. **Delay-load importlar** — alohida "Delay Import Directory" (PE optional header data directory) [19]; mingw'da `dlltool -y` bilan hosil qilinadi [19]. `objdump -p` uni oddiy import ro'yxatida ko'rsatishi — **TEKSHIRILMAGAN**; binutils eski versiyalarida katalog manzili header'ga yozilmagan xato tuzatilgan [19].
2. **`LoadLibrary*`/`GetProcAddress`** — DLL nomi satr sifatida (bizda `UNICODE` → UTF-16) [kod mantiqi].
3. **COM (`CoCreateInstance`)** — CLSID ikkilik GUID, DLL nomi exe'da umuman yo'q; tarmoq-qobiliyatli COM obyektlari (masalan XMLHTTP, BITS) shu yo'l bilan yuklanishi mumkin — **TEKSHIRILMAGAN** misollar. Bizda yagona `CoCreateInstance` — `CUIAutomation` (`main.c:210`).
4. Bog'liq DLL'larning o'zi tarmoqni ishlatishi (masalan ole32 ichida) — statik tekshiruv bilan aniqlanmaydi.

**Taklif etilgan darvoza (`build.sh`, yig'ish to'xtaydi):**
- `objdump -p`: `DLL Name` qatorlarida `ws2_32|wsock32|wininet|winhttp|urlmon|dnsapi|iphlpapi|mswsock|netapi32|websocket|webio|bits|winsta` yo'q; data directory'da "Delay Import Directory" hajmi 0 (**TEKSHIRILMAGAN** chiqish formati — birinchi marta qo'lda ko'rib, keyin grep).
- `strings -a -el` (UTF-16LE, bizning `L"..."` satrlar) **va** `strings -a` (ASCII) [18]: `-i` bilan `ws2_32|wsock32|wininet|winhttp|urlmon|dnsapi|iphlpapi|mswsock|http://|https://|ftp://` — topilsa to'xtash. Istisno: manifestdagi `http://schemas.microsoft.com/SMI/…` (`app.manifest:9-10`) — oq ro'yxat (aniq satr bilan).
- **Manba-kod grep** (eng ishonchli): `src/` da `LoadLibrary|GetProcAddress|CoCreateInstance|CoGetClassObject|URLDownload|InternetOpen|WinHttp|socket\(|getaddrinfo|ShellExecute` — `CoCreateInstance` uchun faqat `CUIAutomation` oq ro'yxatda.
- **Bizga ta'siri:** QAT'IY 1 va reja qoidasi 8 ni mustahkamlaydi; tashqi vosita kerak emas (binutils `strings` mingw paketida bor). Ishga tushirishda dinamik tekshiruv (masalan Windows Firewall'da chiquvchi bloklash/ProcMon) — 6-bosqichda qo'lda, ixtiyoriy.

## Ochiq savollar / TEKSHIRILMAGAN
1. Medium jarayonning `WH_KEYBOARD_LL` i elevated oyna fokusda bo'lganda hodisa oladimi — to'g'ridan-to'g'ri rasmiy jumla yo'q (faqat UIAccess ro'yxatidan xulosa [4]); qo'lda sinov: Task Manager/admin cmd da yozish.
2. UIAccess jarayonlar (osk.exe, Magnify) IL'i va `TokenIsElevated` qiymati — IL tekshiruvi kerakligini tasdiqlash uchun.
3. `consent.exe` (secure desktop o'chiq holatda) va qulf ekranida hook chaqirilishi.
4. Windows Terminal va brauzer sandbox'ida `KEYEVENTF_UNICODE` + Backspace ketma-ketligi to'g'riligi.
5. Yutilgan LL hook hodisasi raw input/DirectInput o'yinlarga yetadimi; borderless o'yinlarni `SHQueryUserNotificationState` aniqlay oladimi.
6. EAC/BattlEye/Vanguard'ning LL hook + SendInput'ga rasmiy munosabati (vendor hujjati topilmadi).
7. Boshqa AV'lar (Kaspersky, ESET, Avast va h.k.) heuristikasi — VirusTotal bilan amaliy.
8. Windows SDK installer'idagi aniq feature nomlari; `Microsoft.Windows.SDK.BuildTools` NuGet tarkibi; Linux'da MSIX yig'ish.
9. `objdump -p` delay-import katalogini qanday ko'rsatishi (darvoza grep'i uchun format).
10. `NIF_GUID` ga o'tishning exe yo'li/imzo bilan bog'liq cheklovlari.

## Manbalar
Hammasiga kirilgan sana: 2026-10-28. Ikkilamchi — belgilangan.
1. LowLevelKeyboardProc callback (ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/win32/winmsg/lowlevelkeyboardproc
2. SendInput function (updated 2025-07-01) — https://learn.microsoft.com/en-us/windows/win32/api/winuser/nf-winuser-sendinput
3. SetWindowsHookExW function (updated 2025-07-01) — https://learn.microsoft.com/en-us/windows/win32/api/winuser/nf-winuser-setwindowshookexw
4. Microsoft WinSDK blog (arxiv, 2009-07-16), "SetWindowHookEx API with WH_JOURNALRECORD…" — UIAccess imkoniyatlari ro'yxati — https://learn.microsoft.com/en-us/archive/blogs/winsdk/setwindowhookex-api-with-wh_journalrecord-this-api-fails-with-access-denied-error-5
5. Mandatory Integrity Control (ms.date 2025-07-08) — https://learn.microsoft.com/en-us/windows/win32/secauthz/mandatory-integrity-control
6. User Account Control: Switch to the secure desktop when prompting for elevation — https://docs.microsoft.com/en-us/windows/security/threat-protection/security-policy-settings/user-account-control-switch-to-the-secure-desktop-when-prompting-for-elevation
7. User Account Control: Only elevate UIAccess applications that are installed in secure locations — https://learn.microsoft.com/en-us/previous-versions/windows/it-pro/windows-server-2008-R2-and-2008/dd834830(v=ws.11)
8. SHQueryUserNotificationState (updated 2025-10-31) — https://learn.microsoft.com/en-us/windows/win32/api/shellapi/nf-shellapi-shqueryusernotificationstate
9. QUERY_USER_NOTIFICATION_STATE (updated 2024-02-22) — https://learn.microsoft.com/en-us/windows/win32/api/shellapi/ne-shellapi-query_user_notification_state
10. SmartScreen reputation for Windows app developers (ms.date 2026-05-04, updated 2026-08-17) — https://learn.microsoft.com/en-us/windows/apps/package-and-deploy/smartscreen-reputation
11. Sign your app for Smart App Control compliance (ms.date 2026-09-25) — https://learn.microsoft.com/en-us/windows/apps/develop/smart-app-control/code-signing-for-smart-app-control
12. Microsoft Security Intelligence — Submit a file for malware analysis — https://www.microsoft.com/en-us/wdsi/filesubmission
13. Notifications and the Notification Area (updated 2025-04-15) — https://learn.microsoft.com/en-us/windows/win32/shell/notification-area
14. GNU ld manual — Options (PE: `--dynamicbase`, `--nxcompat`, `--high-entropy-va`) — https://sourceware.org/binutils/docs/ld/Options.html
15. binutils mailing list, "[ld] 2.36 PE flags changes (PR19011, commit 514b4e19)" (2021-02) — https://sourceware.org/pipermail/binutils/2021-February/115565.html
16. Sourceware Bugzilla 19011 — https://sourceware.org/bugzilla/show_bug.cgi?id=19011
17. Launchpad — binutils-mingw-w64 in Ubuntu noble (2.41) — https://launchpad.net/ubuntu/noble/+package/binutils-mingw-w64
18. GNU binutils — strings (`-e l` UTF-16LE) — https://sourceware.org/binutils/docs/binutils/strings.html
19. binutils commit "bfd: populate delay import directory in PE header" — https://gnu.googlesource.com/binutils-gdb/+/213062b466e5f6c4e7d4ef8bd4afad553ec72bab ; "Emit delay-load import data into its own section" — https://gnu.googlesource.com/binutils-gdb/+/3cad19db4e6b72195b22be1f93c81a2b229e4c07
20. Windows App Certification Kit (ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/uwp/debug-test-perf/windows-app-certification-kit
21. Windows SDK downloads (ms.date 2026-09-30) — https://learn.microsoft.com/en-us/windows/apps/windows-sdk/downloads
22. App packager (MakeAppx.exe) (updated 2025-04-15) — https://learn.microsoft.com/en-us/windows/win32/appxpkg/make-appx-package--makeappx-exe-
23. App package requirements for MSIX app (updated 2026-08-24) — https://learn.microsoft.com/en-us/windows/apps/publish/publish-your-app/msix/app-package-requirements
24. (ikkilamchi) kanata issue #831 "Allow UIA on Windows to make kanata work in elevated apps" — https://github.com/jtroo/kanata/issues/831
25. (ikkilamchi) Stack Overflow, "name of process for active window in windows 8/10" (ApplicationFrameHost) — https://kaweah.freedombox.rocks/kiwix/content/stackoverflow.com_en_all_2023-11/questions/32360149/name-of-process-for-active-window-in-windows-8-10
26. (ikkilamchi) r/LeaguePBE, Vanguard release on PBE (Riot xodimi deb belgilangan javob) — https://lr.in.psf.lt/r/LeaguePBE/comments/1bq8py4/vanguard_release_on_pbe/kxmxb0a
27. (ikkilamchi) r/VALORANT closed beta bug megathread (Interception) — https://lr.in.psf.lt/r/VALORANT/comments/g1y9r6/valorant_closed_beta_bug_megathread_2/fpqwt99/?context=3
28. (ikkilamchi) Eleven Forum — Hide or Show System Tray Icons in Taskbar Corner Overflow (Win11) — https://www.elevenforum.com/t/hide-or-show-icons-in-taskbar-corner-overflow-menu-in-windows-11.415/
29. (ikkilamchi) Microsoft Tech Community — "Show all icons in system tray" option in Windows 11 (IsPromoted) — https://techcommunity.microsoft.com/t5/windows-11/quot-show-all-icons-in-system-tray-quot-option-in-windows11/td-p/3359877
30. (ikkilamchi) "Prevent Admin apps from blocking AutoHotkey by always using UI Access" — https://deadlydog.github.io/Prevent-Admin-apps-from-blocking-AutoHotkey-by-using-UI-Access/
31. (ikkilamchi) Microsoft Q&A, "Application signed and blocked by Smart App Control" (2026-02) — https://learn.microsoft.com/en-us/answers/questions/5791210/application-signed-and-blocked-by-smart-app-contro
32. (ikkilamchi) DeepWiki — winapp CLI, Microsoft.Windows.SDK.BuildTools tarkibi — https://deepwiki.com/microsoft/winappCli/3.9-winapp-tool
