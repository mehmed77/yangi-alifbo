# Dizayn: MSIX prototipi (hook + autostart full-trust paket ichida)
2026-10-28 · Hajm: o'rta · Bog'liq: [[STATE]] · [[DECISIONS]] (W-003, W-004, W-007) · [[research/store-readiness]] (7-bo'lim) ·
[[STORE-READINESS]] (#34–#38) · [[journal/2026-10-28-store-audit]]

> Manbalar 2026-10-28 da tekshirildi; `[Mn]` — pastdagi "Manbalar" ro'yxati. Manbada topilmagan narsa — **TEKSHIRILMAGAN**.
> Bu — mahsulot paketi emas. Maqsad bitta: W-004 "hook MSIX ichida ishlaydimi?" savoliga **dalil**.

## Maqsad
Hozirgi `YangiAlifbo.exe` ni (kodiga tegmasdan) full-trust MSIX ko'rinishida — imzosiz, loose-file registratsiya bilan —
ro'yxatdan o'tkazib, foydalanuvchi o'z kompyuterida tekshiradi: global klaviatura/sichqoncha hook, `SendInput`, UIA parol
himoyasi, Ctrl+Alt+U va `windows.startupTask` autostart paket identifikatori bilan ishlaydimi. Natija — M1–M9 jadvali
(PASS/FAIL + buyruq chiqishi), W-004 bo'yicha "davom etish / to'xtash" qarori uchun.

## Joriy holat (kodga asoslangan va mashinada o'qilgan faktlar)
- Hook: `SetWindowsHookExW(WH_KEYBOARD_LL / WH_MOUSE_LL, …, g_inst, 0)` — `main.c:334-341`; har 5 daqiqada qayta o'rnatish
  `main.c:484`, `419-421`. Injected input o'tkazib yuboriladi: `main.c:283` (`INJECT_MAGIC` yoki `LLKHF_INJECTED`) —
  **shuning uchun hook'ni avtomatik (SendInput bilan) test qilib bo'lmaydi; M3–M6 faqat qo'lda.**
- UIA: alohida oqim, `CoCreateInstance(CUIAutomation, CLSCTX_INPROC_SERVER)` — `main.c:198-219`.
- Bitta nusxa: `CreateMutexW("Local\\YangiAlifbo.SingleInstance")` — `main.c:452-457`. Ikkinchi nusxa darhol chiqadi.
- Sozlama: `%APPDATA%\YangiAlifbo\settings.ini` — `main.c:55-62`; birinchi ishga tushish `FirstRunDone` — `main.c:462`, `488-493`.
- Autostart: faqat `HKCU\...\Run` (`main.c:84-109`); `/autostart` faqat "Işlayapti" balloon'ini o'chiradi — `main.c:463`, `494-496`.
- **Mashinada hozir (2026-10-28, faqat o'qildi):** E: — NTFS; Developer Mode o'chiq (`AppModelUnlock\AllowDevelopmentWithoutDevLicense`
  yo'q); NSIS versiyasi o'rnatilgan va **ishlab turibdi** (`C:\Users\Admin\AppData\Local\Programs\YangiAlifbo\YangiAlifbo.exe`),
  `HKCU\Run\YangiAlifbo` bor, real `%APPDATA%\YangiAlifbo\settings.ini` bor. Bu uchalasi testni soxta PASS/FAIL ga olib keladi →
  "Tayyorgarlik" qadamida NSIS versiyasi o'chiriladi (pastda).

## Fayllar va interfeyslar
Ilova kodi (`src/`, `res/`, `build.sh`, `installer/`) **o'zgarmaydi**. Hammasi yangi, `windows/packaging/msix/` ostida:

| Fayl | Nima | Qayerda ishlaydi |
|---|---|---|
| `packaging/msix/AppxManifest.xml` | Prototip manifesti (quyida to'liq) | — |
| `packaging/msix/make-assets.sh` | `res/on.ico` (256×256 kadr, indeks 7) dan 3 ta PNG: `StoreLogo.png` 50×50, `Square44x44Logo.png` 44×44, `Square150x150Logo.png` 150×150 → `packaging/msix/Assets/` | Docker (W-003), `apt-get install imagemagick` — faqat dev asbob, ilovaga kirmaydi |
| `packaging/msix/Assets/*.png` | Generatsiya natijasi (3 fayl, ~10 KB, gitga kiradi — staging Docker'siz ishlashi uchun) | — |
| `packaging/msix/msix-dev.ps1` | `-Action Stage | Register | Status | Unregister` (quyida) | Windows PowerShell 5.1, admin **shart emas** |
| `packaging/msix/test-fields.html` | Lokal sinov sahifasi: `<input type=text>`, `<textarea>`, `<input type=password>`; skript/tarmoq yo'q | Edge, `file:///` |

Staging papka: `windows/build/msix/` (`build/` gitignore'da — `windows/.gitignore:1`). Tarkibi:
`AppxManifest.xml`, `YangiAlifbo.exe` (`dist/` dan nusxa), `Assets\*.png`. **Manifest papka ildizida bo'lishi shart** [M7].

### `make-assets.sh` (Docker'da, repo ildizidan)
```sh
MSYS_NO_PATHCONV=1 docker run --rm -v "E:/Yangi-Alifbo/windows:/w" -w /w ubuntu:24.04 bash -c '
  apt-get update -qq && DEBIAN_FRONTEND=noninteractive apt-get install -y -qq imagemagick >/dev/null &&
  sh packaging/msix/make-assets.sh'
```
Ichida (IM6, `convert`): `convert 'res/on.ico[7]' -resize WxH PNG32:packaging/msix/Assets/<nom>.png` × 3, keyin `identify` bilan
o'lchamlarni chiqaradi (dalil). Indeks 7 = 256×256 kadr (ICO sarlavhasidan o'qildi: 8 kadr 16,20,24,32,40,48,64,256).
Muqobil — PowerShell `System.Drawing`; rad: W-003 bilan bir xil muhit afzal, Docker allaqachon bor.

### `msix-dev.ps1` interfeysi
```
msix-dev.ps1 -Action Stage       # build\msix ni tozalab qayta yig'adi: manifest + dist\YangiAlifbo.exe + Assets; ro'yxatdan o'tgan bo'lsa — rad etadi ("avval Unregister")
msix-dev.ps1 -Action Register    # Developer Mode tekshiruvi (AppModelUnlock\AllowDevelopmentWithoutDevLicense = 1, aks holda aniq xabar va chiqish);
                                 # NSIS jarayoni ishlayaptimi tekshiruvi (Get-Process YangiAlifbo, Path ...\Local\Programs\... → xabar va chiqish);
                                 # Add-AppxPackage -Register "<abs>\build\msix\AppxManifest.xml"; keyin Status
msix-dev.ps1 -Action Status      # Get-AppxPackage YangiAlifbo.Prototype | Name,Version,PackageFamilyName,InstallLocation,SignatureKind,IsDevelopmentMode
                                 # Get-StartApps "Yangi*"; Get-Process YangiAlifbo | Id,Path; tasklist /apps /fi "imagename eq YangiAlifbo.exe";
                                 # settings.ini qidiruvi: Test-Path $env:APPDATA\YangiAlifbo\settings.ini; Get-ChildItem $env:LOCALAPPDATA\Packages\<PFN> -Recurse -Filter settings.ini;
                                 # real Run qiymati: Get-ItemProperty HKCU:\Software\Microsoft\Windows\CurrentVersion\Run -Name YangiAlifbo
msix-dev.ps1 -Action Unregister  # ilova ishlayotgan bo'lsa — FindWindow o'rniga Stop-Process (faqat paket yo'lidagi jarayon); Remove-AppxPackage <PackageFullName>; keyin Status (bo'sh bo'lishi kerak)
```
Skript faqat o'qiydi/ro'yxatdan o'tkazadi; Developer Mode'ni o'zi **yoqmaydi** (admin, foydalanuvchi qadami), sertifikat yaratmaydi.
Ilovani ishga tushirish (ixtiyoriy, avtomatik): `Start-Process "shell:AppsFolder\$pfn!App"` — paket identifikatori bilan
ishga tushadi (Start menyu bilan teng). **Staging papkadagi exe'ni to'g'ridan-to'g'ri ikki marta bosish taqiqlanadi** — u
paketsiz ishga tushadi va yo'li bir xil bo'lgani uchun `Get-Process` Path farqlay olmaydi (soxta PASS).

### `AppxManifest.xml` (prototip)
```xml
<?xml version="1.0" encoding="utf-8"?>
<Package
  xmlns="http://schemas.microsoft.com/appx/manifest/foundation/windows10"
  xmlns:uap="http://schemas.microsoft.com/appx/manifest/uap/windows10"
  xmlns:uap5="http://schemas.microsoft.com/appx/manifest/uap/windows10/5"
  xmlns:uap10="http://schemas.microsoft.com/appx/manifest/uap/windows10/10"
  xmlns:rescap="http://schemas.microsoft.com/appx/manifest/foundation/windows10/restrictedcapabilities"
  IgnorableNamespaces="uap uap5 uap10 rescap">
  <Identity Name="YangiAlifbo.Prototype" Publisher="CN=YangiAlifboDev" Version="1.0.0.0" ProcessorArchitecture="x64" />
  <Properties>
    <DisplayName>Yangi Alifbo (prototip)</DisplayName>
    <PublisherDisplayName>Yangi Alifbo</PublisherDisplayName>
    <Logo>Assets\StoreLogo.png</Logo>
  </Properties>
  <Resources>
    <Resource Language="en-us" />
  </Resources>
  <Dependencies>
    <TargetDeviceFamily Name="Windows.Desktop" MinVersion="10.0.19041.0" MaxVersionTested="10.0.26100.0" />
  </Dependencies>
  <Capabilities>
    <rescap:Capability Name="runFullTrust" />
  </Capabilities>
  <Applications>
    <Application Id="App" Executable="YangiAlifbo.exe" EntryPoint="Windows.FullTrustApplication">
      <uap:VisualElements DisplayName="Yangi Alifbo (prototip)" Description="Jonli yozish: sh→ş, ch→ç, o'→ö, g'→ğ"
        BackgroundColor="transparent" Square150x150Logo="Assets\Square150x150Logo.png" Square44x44Logo="Assets\Square44x44Logo.png" />
      <Extensions>
        <uap5:Extension Category="windows.startupTask" Executable="YangiAlifbo.exe" EntryPoint="Windows.FullTrustApplication">
          <uap5:StartupTask TaskId="YangiAlifboStartup" Enabled="true" DisplayName="Yangi Alifbo" />
        </uap5:Extension>
      </Extensions>
    </Application>
  </Applications>
</Package>
```

| Element | Qiymat va sabab | Manba |
|---|---|---|
| Shablon (Package/Identity/Properties/Resources/Dependencies/Capabilities/Applications) | Microsoft'ning qo'lda paketlash shabloni | [M1] |
| `Identity Name/Publisher/Version/ProcessorArchitecture` | `YangiAlifbo.Prototype` (NSIS bilan adashmaslik, `Get-AppxPackage *YangiAlifbo*` topadi), `CN=YangiAlifboDev` (sideload uchun o'zimiz tanlaymiz; Store'da Partner Center beradi), `1.0.0.0` (`app.rc:9-12` bilan mos), `x64` (`build.sh:8`) | [M1] |
| `Properties` (DisplayName, PublisherDisplayName, Logo — 3 majburiy) | "(prototip)" — Start menyuda NSIS yorlig'idan ajralsin | [M1] |
| `Resource Language="en-us"` | Prototip uchun xavfsiz qiymat; `uz-Latn` — mahsulot paketida (TEKSHIRILMAGAN: Store qabul qiladigan teg) | [M1] |
| `TargetDeviceFamily Windows.Desktop MinVersion="10.0.19041.0"` | Desktop ilova uchun doim `Windows.Desktop`; 19041 — `uap10` (keyingi M7b uchun `uap10:Parameters`) shu versiyadan | [M1][M3] |
| `rescap:Capability runFullTrust` | Full-trust ilova bor paket uchun majburiy (restricted) | [M1], research [17] |
| `Application Executable EntryPoint="Windows.FullTrustApplication"` | = `uap10:RuntimeBehavior="packagedClassicApp"` + `uap10:TrustLevel="mediumIL"` (3-kombinatsiya); ikkalasini birga yozish ortiqcha | [M3] |
| `uap:VisualElements` (DisplayName, Description, BackgroundColor, Square150x150Logo, Square44x44Logo) | Majburiy atributlar; PRI/targetsize unplated aktivlar — ixtiyoriy, prototipda yo'q | [M1] |
| `uap5:Extension Category="windows.startupTask" Executable EntryPoint` | Packaged desktop ilova varianti; `EntryPoint` majburiy `Windows.FullTrustApplication` | [M4][M5] |
| `uap5:StartupTask TaskId Enabled="true" DisplayName` | Desktop ilovada `Enabled="true"` — `RequestEnableAsync` kerak emas (kod o'zgarmaydi); DisplayName — Task Manager'da | [M4][M5] |

**Imzo:** loose-file registratsiya imzo talab qilmaydi; buning o'rniga Developer Mode kerak [M6]. `.msix` fayl yaratilmaydi.

## `/autostart` argumenti va birinchi ishga tushish balloon'i
- startupTask hech qanday argument uzatmaydi — sxemada argument maydoni faqat `uap10:Parameters` / `uap11:Parameters`
  atributlari orqali (`uap5:Extension` da bor; `uap10:Parameters` "Only supported for desktop apps that have package identity") [M5][M3].
  Bizning prototip manifestida ular **yo'q** → `wcsstr(cmd, L"/autostart")` (`main.c:463`) = NULL → `silent = 0`.
- Oqibat: har tizimga kirishda (FirstRunDone=1 bo'lgach) "Yangi Alifbo — Işlayapti. Ctrl+Alt+U — öçiriş." balloon'i chiqadi
  (`main.c:494-496`). Birinchi ishga tushishda esa (settings.ini yangi) — "Yangi alifbo işlayapti…" (`main.c:488-493`).
  Prototip uchun zararsiz; M7 da kuzatiladigan belgi sifatida foydali.
- **M7b (ixtiyoriy, kodsiz):** `uap5:Extension` ga `uap10:Parameters="/autostart"` qo'shib, `Version="1.0.0.1"` bilan qayta
  registratsiya → kirishda balloon chiqmasa, startupTask argumentni uzatadi. Sxema atributni ruxsat beradi, lekin startupTask
  aktivatsiyasida haqiqatan uzatilishi — **TEKSHIRILMAGAN** (manbada misol yo'q). Mahsulot paketi uchun muhim (jim autostart).

## `%APPDATA%` va HKCU virtualizatsiyasi
- `EntryPoint="Windows.FullTrustApplication"` = `packagedClassicApp` (Desktop Bridge) [M3]. "Behind the scenes" hujjati AppData/
  registr bo'limlarini "applies only to virtualized apps" deb belgilaydi va AppContainer'ni "virtualized" ga misol qiladi;
  `packagedClassicApp + mediumIL` virtualizatsiyalanadimi — hujjatda aniq yozilmagan → **TEKSHIRILMAGAN, M8 shuni o'lchaydi** [M2].
- Agar virtualizatsiya bo'lsa (Win10 1903+): `Roaming` ostida **yangi** yaratilgan fayl/papka per-user, per-package joyga yoziladi,
  ilovaga real joyda ko'rinadi; fayl ochilganda avval per-package joy, u yo'q bo'lsa **real AppData** ochiladi va bu fayl
  virtualizatsiya qilinmaydi; uninstall'da per-package nusxa o'chiriladi [M2]. Kutilgan jismoniy joy
  `%LOCALAPPDATA%\Packages\<PFN>\LocalCache\Roaming\YangiAlifbo\settings.ini` — **TEKSHIRILMAGAN** (manbada yo'l yozilmagan).
- **Muhim:** mashinada real `%APPDATA%\YangiAlifbo\settings.ini` hozir **bor** → u qolsa paketli ilova uni ochadi va real faylni
  o'zgartiradi (virtualizatsiya ko'rinmaydi, uninstall'dan keyin ham qoladi). Shuning uchun M8 dan oldin NSIS versiyasi
  o'chiriladi (uning Uninstall bo'limi `settings.ini` ni o'chiradi — `setup.nsi:102-114`).
- HKCU: "All writes under HKCU are copied on write to a private per-user, per-app location" [M2] → tray menyudagi
  "Windows bilan birga işga tuşiş" (`main.c:397`, `430`) paketda real `HKCU\Run` ga yozmaydi (kutilgan). Bu prototipda
  qo'shimcha kuzatuv (M7c), mahsulotda menyu bandini o'zgartirish kerak bo'ladi (alohida dizayn; STORE-READINESS #35).
- Flexible virtualization (`desktop6:FileSystemWriteVirtualization` / `RegistryWriteVirtualization`) — `unvirtualizedResources`
  restricted capability talab qiladi va "faqat ba'zi o'yinlar uchun" [M8] — **ishlatilmaydi**.

## Muqobillar va tanlov sababi
1. **Loose-file `Add-AppxPackage -Register` (tanlandi).** Windows SDK kerak emas (W-007 hali o'rnatilmagan), imzo/sertifikat
   yo'q (3-qoida, to'xtash nuqtasi chetlab o'tiladi), qayta yig'ish tez. Kamchilik: "final validation" emas — Microsoft
   oxirgi tekshiruvni imzolangan paketda tavsiya qiladi [M6]; Developer Mode yoqilishi kerak (admin).
2. **`makeappx pack` + vaqtinchalik self-signed sertifikat + `signtool` + `Add-AppxPackage x.msix`.** Haqiqiy o'rnatish
   (`C:\Program Files\WindowsApps`, read-only fayllar) — Store'ga yaqinroq. Rad (hozircha): SDK yo'q; sertifikat yaratish va uni
   `TrustedPeople` ga import qilish — admin + 3-qoida → **foydalanuvchi ruxsati bilan alohida qadam (2-bosqich)**, faqat 1-bosqich PASS bo'lsa.
3. **`Add-AppxPackage -AllowUnsigned` (imzosiz `.msix`).** Baribir `makeappx` (SDK) kerak; rad — 1-variantdan ustunligi yo'q.
4. **Sparse package / "packaged with external location" (`win32App`).** Identifikator beradi, lekin Store yo'li emas va imzo talab
   qiladi; rad — W-004 Store MSIX ni tanlagan.

## Xavflar
- **Soxta natija:** NSIS nusxasi ishlab tursa paketli nusxa mutex tufayli darhol chiqadi (`main.c:452-457`) yoki aksincha —
  test noto'g'ri jarayonni o'lchaydi; `HKCU\Run` qolsa M7 soxta PASS. → "Tayyorgarlik" qadami majburiy; `msix-dev.ps1 Register` tekshiradi.
- **Paketsiz ishga tushirish** (staging exe'ni bosish) → soxta PASS. → faqat Start menyu / `shell:AppsFolder`; M2 da
  identifikator dalili (`tasklist /apps`, Task Manager "Package name" ustuni yoki M8 izi).
- **Developer Mode** tizim himoyasini pasaytiradi (sideload, SSH faqat Device Discovery bilan) [M9] → prototip tugagach: avval
  `Unregister`, keyin Developer Mode o'chiriladi (tartibi muhim; teskarisida loose-paket holati — TEKSHIRILMAGAN).
- **Maxfiylik:** yangi kod yo'q, tarmoq yo'q, log yo'q. Test sahifasi lokal, skriptsiz. Diagnostika faqat tizim buyruqlari
  (`Get-AppxPackage`, `Get-Process`, `tasklist`) — foydalanuvchi matni hech qayerga yozilmaydi. `runFullTrust` ilovasi
  sandbox'da emas — capability ro'yxatida `internetClient` yo'qligi tarmoqni bloklamaydi; kafolat avvalgidek DLL importlari (1-qoida).
- **Barqarorlik:** hook vaqti cheklovi (1000 ms, research [26]) paketda o'zgarmaydi deb kutiladi; UIA `CLSCTX_INPROC_SERVER`
  full-trust'da ishlashi kerak — M4 (parol qismi) buni tekshiradi.
- **Store siyosati:** `runFullTrust` restricted — prototipda ahamiyatsiz, Partner Center'da asoslash keyin (STORE-READINESS #34).
- **D-011:** `engine.c` va Android'ga ta'sir yo'q.
- **Staging papka registratsiya paytida o'zgarsa** (Docker qayta yig'adi) — ilova buziladi. → `Stage` registratsiyada rad etadi.

## QABUL MEZONLARI
"Kim" ustuni: **A** — avtomatik (skript/buyruq chiqishi dalil); **F** — foydalanuvchi qo'lda (hook'ni avtomatik test qilib
bo'lmaydi: o'zimiz yuborgan input `LLKHF_INJECTED` bilan o'tkazib yuboriladi, `main.c:283`).

| # | Mezon (o'lchanadigan) | Kim | Dalil |
|---|---|---|---|
| M0 | Tayyorgarlik: `Get-Process YangiAlifbo` bo'sh; real `HKCU\Run\YangiAlifbo` yo'q; `Test-Path $env:APPDATA\YangiAlifbo\settings.ini` = False; `AllowDevelopmentWithoutDevLicense` = 1 | A | `msix-dev.ps1 -Action Status` + reg o'qish chiqishi |
| M1 | `Add-AppxPackage -Register` xatosiz; `Get-AppxPackage *YangiAlifbo*` → `Name=YangiAlifbo.Prototype`, `Version=1.0.0.0`, `InstallLocation` = `…\windows\build\msix`, `IsDevelopmentMode=True` | A | buyruq chiqishi |
| M2 | Start → "Yangi Alifbo (prototip)" bosilganda ≤ 5 s ichida tray ikonka paydo bo'ladi va "Yangi alifbo işlayapti" balloon'i chiqadi; `Get-Process YangiAlifbo` Path = staging yo'li; `tasklist /apps` (yoki Task Manager → Tafsilotlar → "Package name") paket nomini ko'rsatadi | F (tray) + A (Process/tasklist) | skrinshot/izoh + chiqish |
| M3 | Notepad'da yozish: `shahar` → `şahar`, `o'zbek` → `özbek`, `Choy` → `Çoy`, `tog'` → `toğ` (4/4) | F | foydalanuvchi natijasi (matn ekranda, faylga saqlanmaydi) |
| M4a | Edge, `test-fields.html` oddiy maydon va textarea: `shahar` → `şahar` (2/2) | F | — |
| M4b | Edge, parol maydoniga sichqoncha bilan bosib, 1 s kutib `sh` yozish → `sh` (o'zgarmaydi); Tab bilan kirib ham (2/2) | F | — |
| M5 | Notepad: `s` `h` → `ş` → **darhol** ⌫ → `sh` qaytadi → `ow` → `show` (bekor qiliş faqat almaştirişdan keyingi birinchi tugma; `şow` + ⌫ → `şo` — oddiy öçiriş, to'g'ri) | F | — |
| M6 | Ctrl+Alt+U: "Öçirildi…" balloon, `sh` → `sh`; yana Ctrl+Alt+U → "Yoqildi…", `sh` → `ş` | F | — |
| M7 | Settings → Apps → Startup (va Task Manager → Startup apps) da "Yangi Alifbo" yoqiq holda bor; sign out → sign in dan keyin ≤ 60 s ichida tray ikonka o'zi chiqadi va M3 ning 1-holati qayta PASS | F (ko'rinish, kirish) + A (kirishdan keyin `Get-Process` Path = staging) | — |
| M7b | (ixtiyoriy) `uap10:Parameters="/autostart"` bilan v1.0.0.1: kirishda "Işlayapti" balloon'i chiqmaydi | F | TEKSHIRILMAGAN xatti-harakatni o'lchaydi |
| M7c | (kuzatuv, PASS/FAIL emas) tray menyu "Windows bilan birga…" bosilgandan keyin tashqi PowerShell'da real `HKCU\Run\YangiAlifbo` yo'qligi | A | chiqish |
| M8 | Ctrl+Alt+U ikki marta (sozlama yoziladi) → `settings.ini` qayerda: (a) `%LOCALAPPDATA%\Packages\<PFN>\…\settings.ini` yoki (b) real `%APPDATA%\YangiAlifbo\settings.ini`. **PASS** = fayl aynan bitta joyda topildi, yo'li yozib olindi, va `Enabled=0` holati ilovadan chiqib qayta ishga tushirgandan keyin saqlanadi | A (qidiruv) + F (qayta ishga tushirish) | `Get-ChildItem` chiqishi |
| M9 | `msix-dev.ps1 -Action Unregister` → `Get-AppxPackage *YangiAlifbo*` bo'sh; `Get-StartApps "Yangi*"` bo'sh; `%LOCALAPPDATA%\Packages\<PFN>` yo'q; real `HKCU\Run\YangiAlifbo` yo'q; M8(a) bo'lsa — fayl yo'q; Settings → Startup'da yozuv yo'q (F) | A + F | chiqish |

### W-004 "to'xtash" sharti
- **Hook MSIX ichida ishlamaydi = TO'XTASH** (foydalanuvchiga aytiladi, MSIX yo'li to'xtatiladi): M0, M1, M2 PASS bo'lgan
  holda **M3 yoki M5 yoki M4a** FAIL (klaviatura hook'i / `SendInput` paket jarayonidan ishlamayapti).
- **To'xtash emas, lekin blokator (FOYDALANUVCHI QARORI KERAK):**
  - M4b FAIL — UIA parol himoyasi paketda ishlamayapti (2-qoida; Store'dan oldin tuzatish shart).
  - M6 FAIL — `RegisterHotKey` muammosi (hook emas).
  - M7 FAIL — `startupTask` manifest orqali ishlamayapti → muqobil: kodda `StartupTask` WinRT API (STORE-READINESS #35, murakkablik 4) — kod o'zgarishi.
  - M8/M9 FAIL — tozalik/virtualizatsiya talqini (Store 10.2.7) — dizayn qayta ko'riladi.
- M1/M2 FAIL — hook haqida xulosa **chiqarilmaydi** (paketlash xatosi): xato kodi bilan architect'ga qaytadi.

## Test rejasi
**Avtomatik (developer + windows-tester):**
1. Docker: `sh build.sh` (37/37, DLL importlarida tarmoq yo'q — o'zgarmagan) + `make-assets.sh` → `identify` chiqishi: 50×50, 44×44, 150×150.
2. Manifest XML to'g'riligi: PowerShell `[xml](Get-Content AppxManifest.xml)` xatosiz (sxema validatsiyasi — `Add-AppxPackage` o'zi qiladi).
3. `msix-dev.ps1 -Action Stage` → `build\msix` tarkibi ro'yxati (3 PNG + manifest + exe, exe hajmi = `dist` dagi).
4. Developer Mode yoqilgach: `-Action Register` → M1 chiqishi; `-Action Status` → M2 (A qismi), M8, M9.
**Qo'lda (foydalanuvchi, Windows):** pastdagi qadamlar; har mezonga PASS/FAIL va (FAIL bo'lsa) nima ko'rindi.

## Foydalanuvchi qiladigan qadamlar
1. **NSIS versiyasini o'chirish** (vaqtincha): Sozlamalar → Ilovalar → O'rnatilgan ilovalar → "Yangi Alifbo" → O'chirish
   (bu jarayonni yopadi, `HKCU\Run` va `settings.ini` ni o'chiradi — `setup.nsi:102-114`). Prototipdan keyin
   `dist\YangiAlifbo-Setup-1.0.0.exe` bilan qayta o'rnatiladi.
2. **Developer Mode yoqish** (admin kerak) [M9]: Sozlamalar → Tizim → **Kengaytirilgan (Advanced)** → "For developers" bo'limi →
   **Developer Mode** → "Yes". (Windows 11 25H2 dan oldin bu "Tizim → Dasturchilar uchun" sahifasida edi; 26300 buildida —
   Advanced bo'lishi kutiladi.) Device Portal / Device discovery yoqilmaydi.
3. PowerShell (oddiy, admin emas): `powershell -ExecutionPolicy Bypass -File E:\Yangi-Alifbo\windows\packaging\msix\msix-dev.ps1 -Action Register`
   — chiqishni yuborish (M0, M1).
4. Start → "Yangi Alifbo (prototip)" → tray ikonka (M2). **Staging papkadagi exe'ni bosmang.**
5. Notepad: M3, M5, M6. Edge: `file:///E:/Yangi-Alifbo/windows/packaging/msix/test-fields.html` → M4a, M4b.
6. Sozlamalar → Ilovalar → Startup → "Yangi Alifbo" yoqiqligini ko'rish; Chiqish (sign out) → kirish → tray (M7).
   Keyin `-Action Status` chiqishini yuborish (M7 A qismi, M8).
7. Ilovadan "Çiqiş", qayta Start'dan ochib Ctrl+Alt+U holati saqlanganini ko'rish (M8).
8. `-Action Unregister` → chiqishni yuborish; Startup sahifasida yozuv yo'qligini ko'rish (M9).
9. Developer Mode'ni o'chirish (ixtiyoriy, tavsiya); NSIS'ni qayta o'rnatish.
10. (Faqat 1–8 PASS bo'lsa, alohida ruxsat bilan) 2-bosqich: Windows SDK (W-007) → `makeappx pack` + vaqtinchalik self-signed
    sertifikat (fayllar `signing/` da, gitga kirmaydi — 3-qoida) → xuddi shu M1–M9 imzolangan `.msix` da.

## Developer uchun chegaralar
- `src/`, `res/`, `build.sh`, `installer/`, `tests/` — **tegilmaydi**. Kod o'zgarishi kerak bo'lib qolsa — to'xtab architect/
  foydalanuvchiga: **FOYDALANUVCHI QARORI KERAK** (hozircha bunday ehtiyoj yo'q — barcha o'lchovlar tizim buyruqlari bilan).
- `build.sh` dagi `-l` ro'yxati o'zgarmaydi; ImageMagick faqat Docker konteynerda (`make-assets.sh`), ilovaga kirmaydi.
- Skript Developer Mode'ni o'zi yoqmaydi, registrga yozmaydi, sertifikat yaratmaydi, `Add-AppxPackage` dan boshqa tizim
  o'zgarishi qilmaydi. `.msix`/`.pfx` yaratilmaydi (gitignore'da baribir).
- Android qismi (`app/`, `tools/`, `tests/`, ildiz `docs/`) — tegilmaydi; commit faqat `windows/packaging/msix/` va hujjatlar yo'li bilan.
- Natijalar journal'ga va STATE'ga; qaror (davom/to'xtash) — W-raqam bilan, foydalanuvchi natijani ko'rgach.

## TEKSHIRILMAGAN
1. `packagedClassicApp + mediumIL` (`Windows.FullTrustApplication`) uchun AppData/HKCU virtualizatsiyasi amal qiladimi va
   jismoniy yo'l (`…\Packages\<PFN>\LocalCache\Roaming\…`) — M8 o'lchaydi.
2. WH_KEYBOARD_LL + SendInput + UIA paketda ishlashi — rasmiy tasdiq yo'q (research 7-bo'lim) — M3–M5 o'lchaydi.
3. startupTask `uap10:Parameters` ni uzatishi — M7b.
4. Loose-file registratsiyada startupTask'ning Settings → Startup'da ko'rinishi va kirishda ishga tushishi (hujjat imzolangan
   paketni nazarda tutadi) — M7. Settings sahifasida task `DisplayName` yoki paket nomi ko'rinishi.
5. Developer Mode o'chiqligida `-Register` xato kodi (odatda 0x80073CFF deb tanilgan — manbada yo'q); Developer Mode `-Register` uchun
   kerakligi manbada umumiy ("You will need to enable developer mode") [M6], `Add-AppxPackage` sahifasida aniq yozilmagan [M10].
6. `tasklist /apps` full-trust paket jarayonini ko'rsatishi (zaxira — Task Manager "Package name" ustuni).
7. Loose-registratsiyani o'chirmasdan Developer Mode o'chirilsa nima bo'lishi.
8. Developer Mode sahifasi 10.0.26300 da qayerda (25H2+ — Advanced; 26300 — undan keyingi build, deb taxmin).
9. PRI faylsiz (`makepri` ishlatilmagan) logolar Start/Settings'da to'g'ri ko'rinishi (faqat kosmetika, mezon emas).

## Manbalar (2026-10-28)
- [M1] Generating MSIX package components (manual) — https://learn.microsoft.com/en-us/windows/msix/desktop/desktop-to-uwp-manual-conversion
- [M2] Understanding how packaged desktop apps run on Windows (ms.date 2026-09-30) — https://learn.microsoft.com/en-us/windows/msix/desktop/desktop-to-uwp-behind-the-scenes
- [M3] Application element (uap10 RuntimeBehavior/TrustLevel/Parameters, kombinatsiyalar) — https://learn.microsoft.com/en-us/uwp/schemas/appxpackage/uapmanifestschema/element-application
- [M4] StartupTask class (packaged desktop extension, Enabled, bir marta ishga tushirish, Settings/Task Manager) — https://learn.microsoft.com/en-us/uwp/api/windows.applicationmodel.startuptask
- [M5] uap5:Extension (Category windows.startupTask, uap10/uap11:Parameters) — https://learn.microsoft.com/en-us/uwp/schemas/appxpackage/uapmanifestschema/element-uap5-extension ;
  uap5:StartupTask — https://learn.microsoft.com/en-us/uwp/schemas/appxpackage/uapmanifestschema/element-uap5-startuptask
- [M6] Deploy an app through loose file registration (developer mode, "final validation" ogohlantirishi) — https://learn.microsoft.com/en-us/windows/uwp/debug-test-perf/loose-file-registration
- [M7] Add-AppxPackage forum xatosi 0x80073CF9 (manifest ildizda emas) — https://techcommunity.microsoft.com/t5/msix/add-appxpackage-register-0x80073cf9-the-manifest-is-not-located/m-p/3724633 (ikkilamchi)
- [M8] Flexible virtualization / desktop6:RegistryWriteVirtualization — https://learn.microsoft.com/en-us/windows/msix/desktop/flexible-virtualization
- [M9] Settings for developers (Developer Mode, System > Advanced, admin) — https://learn.microsoft.com/en-us/windows/advanced-settings/developer-mode
- [M10] Add-AppxPackage (-Register "registers an application in development mode") — https://learn.microsoft.com/en-us/powershell/module/appx/add-appxpackage
