# Dizayn: Birinchi ishga tushishda rozilik oynasi (W-006) + va'da matnlarini kodga moslash
2026-10-28 · Hajm: **katta** (hook ishga tushish tartibi, maxfiylik matni) · Bog'liq: [[STATE]] · [[DECISIONS]] (W-004, W-005, W-006) ·
[[STORE-READINESS]] (#14, #16, #19, #20, #40) · [[research/store-readiness]]

## Maqsad
Foydalanuvchi dastur klaviaturani nima uchun "ko'rishini" oddiy tilda bilib, **o'zi rozi bo'lgandan keyingina** hook yoqiladi.
"Roziman" bosilmaguncha `SetWindowsHookExW` bir marta ham chaqirilmaydi (ishga tushishda ham, 5 daqiqalik timer'da ham,
uyqudan uyg'onishda ham). README, installer va "Qoidalar" oynasidagi parol haqidagi mutlaq va'da kod haqiqatan kafolatlay
oladigan darajaga tushiriladi (privacy-guard PAST topilmasi, STATE "Ma'lum muammolar").

## Hozirgi holat (kod bo'yicha)
- `main.c:483` — `hooks_install()` `wWinMain` da shartsiz chaqiriladi; `main.c:484` — `SetTimer(TIMER_REHOOK, 5 daq.)`;
  `main.c:421` (WM_TIMER) va `main.c:424` (WM_POWERBROADCAST) — `hooks_install()` shartsiz.
- `main.c:481` — UIA kuzatuvchi oqim (`focus_watcher`) ham shartsiz boshlanadi; `main.c:485` — `RegisterHotKey`.
- `main.c:462,488-493` — "birinchi ishga tushish" faqat balloon (`FirstRunDone`), rozilik yo'q (STORE-READINESS #19 ❌).
- `main.c:452-457` — ikkinchi nusxa `FindWindowW("YangiAlifboWnd")` ga `CMD_RULES` yuboradi.
- `setup.nsi:60-65` — installer `WM_COMMAND 104` (`CMD_EXIT`, `main.c:35` dagi enum'da 5-chi) bilan ishlab turgan nusxani yopadi.
- `setup.nsi:97-100` — `/S` da exe `/autostart` bilan darhol ishga tushadi.
- Matnlar: `main.c:388`, `setup.nsi:36`, `README.md:17` — "parol maydonlarida ishlamaydi" (mutlaq). Parol aniqlash aslida:
  `ES_PASSWORD` (`main.c:174-179`) + UIA `IsPassword` faqat fokus signalidan keyin 40 ms va 300 ms da (`main.c:205-214`),
  UIA yaratilmasa jim o'chadi (`main.c:203`, `uia_check` `pw=FALSE` qoldiradi), `PasswordGuard=0` bilan o'chiriladi (`main.c:68`).
- Engine tarixi `hist[64]` (`engine.h:14`) — faqat xotira; `engine_reset` oyna almashganda (`main.c:166`), sichqonchada
  (`main.c:327`), nav-tugmalar/Ctrl/Alt'da (`main.c:301-303`).
- `build.sh:10` — `-lole32 -loleaut32 -luuid` (user32/shell32/advapi32/kernel32 — mingw standart). `comctl32` **yo'q**.

## Fayllar va interfeyslar

### 1. Yangi: `src/consent.h` / `src/consent.c` (sof mantiq, `windows.h` siz — Linux gcc'da testlanadi)
```c
#define CONSENT_VERSION 1          /* matn MA'NOSI kengaysa (yangi ma'lumot, yangi maqsad) +1; imlo/uslub — yo'q */

typedef enum {
    CONSENT_NOT_ASKED = 0,         /* oyna hali ko'rsatilmagan */
    CONSENT_ACCEPTED,              /* "Roziman" */
    CONSENT_DECLINED,              /* "Çiqiş", Esc, X — foydalanuvchi o'zi rad etdi */
    CONSENT_CLOSED                 /* oyna tashqaridan yopildi (installer CMD_EXIT, WM_QUIT, DialogBox xatosi = -1) */
} ConsentAnswer;

typedef struct {
    int ask;                       /* oynani ko'rsatish kerak */
    int start_hooks;               /* app_start() chaqirilsin */
    int store_version;             /* 0 = yozilmaydi; aks holda settings.ini [main] Consent=<qiymat> */
    int remove_autostart;          /* HKCU\Run qiymatini o'chirish (faqat DECLINED) */
    int exit_app;                  /* jarayon tugasin */
} ConsentPlan;

ConsentPlan consent_plan(int stored_version, ConsentAnswer answer);
```
Qoidalar: `NOT_ASKED` → `stored >= CONSENT_VERSION` bo'lsa `start_hooks`, aks holda `ask`. `ACCEPTED` → `start_hooks`,
`store_version = CONSENT_VERSION`. `DECLINED` → `exit_app`, `remove_autostart` (Savol 2 ga bog'liq). `CLOSED` → faqat `exit_app`
(hech narsa yozilmaydi/o'chirilmaydi — installer yangilash paytida Run kalitini buzmaslik uchun; quyidagi Xavflar).
Invariant: `start_hooks` ⇒ (`stored >= V` yoki `ACCEPTED`); `store_version != 0` ⇒ `ACCEPTED`; `start_hooks` xor `exit_app` (ask'dan keyin).

### 2. `settings.ini` — bitta kalit
`[main] Consent=1` — qiymat **rozilik berilgan matn versiyasi** (alohida `ConsentVersion` kalitisiz: bitta kalit, MDM uchun
oddiy, `Consent=0`/yo'q/`abc` → `GetPrivateProfileIntW` 0 qaytaradi → so'raladi). Kelajakdagi `Consent=2` eski exe'da ham
"rozi" hisoblanadi (`>=`). `Consent` kalitini **faqat** `consent_store()` yozadi — `settings_save()` (`main.c:74-82`) unga tegmaydi.
Rad etilganda `settings.ini` umuman yaratilmaydi (`settings_path` papkani yaratadi — bo'sh papka qolishi mumkin, matn yo'q).
Uninstall `settings.ini` ni o'chiradi (`setup.nsi:112`) → qayta o'rnatishda yana so'raladi.

### 3. `src/main.c`
| Joy | O'zgarish |
|---|---|
| `main.c:35` enum | `CMD_EXIT` **104 bo'lib qoladi** (installer bog'liq); yangi `CMD_REVOKE` faqat **oxiriga** (105) |
| holat | `static int g_consented;` `static HWND g_consentDlg;` `static HANDLE g_watcher;` (hammasi UI oqimida — atomik shart emas) |
| `hooks_install` (`main.c:334`) | birinchi qator: `if (!g_consented) return;` — yagona himoya nuqtasi (timer/power ham shu orqali o'tadi) |
| WM_TIMER / WM_POWERBROADCAST | o'zgarmaydi (himoya `hooks_install` ichida); `SetTimer` faqat `app_start` da |
| yangi `static INT_PTR CALLBACK consent_proc(HWND, UINT, WPARAM, LPARAM)` | WM_INITDIALOG: `g_consentDlg=h`, matnni `SetDlgItemTextW(IDC_CONSENT_TEXT, k_consentText)`, ikonka, `SetForegroundWindow`, foreground taqiqlansa `FlashWindowEx`; fokus — matn maydoniga, `return FALSE`. `IDC_CONSENT_YES` (BN_CLICKED) → `EndDialog(h, IDC_CONSENT_YES)`; `IDOK` (Enter) — e'tiborsiz; IDCANCEL (Çiqiş/Esc/X) → `EndDialog(h, IDCANCEL)` |
| yangi `static ConsentAnswer consent_ask(void)` | `DialogBoxParamW(g_inst, MAKEINTRESOURCEW(IDD_CONSENT), NULL, consent_proc, 0)`: `IDC_CONSENT_YES`→ACCEPTED, `IDCANCEL`→DECLINED (agar `g_closing` bo'lmasa), boshqasi/-1/`g_closing`→CLOSED. Owner = NULL (taskbar tugmasi bo'lsin, `WS_EX_APPWINDOW`) |
| yangi `static void consent_store(int ver)` | `WritePrivateProfileStringW(L"main", L"Consent", L"<ver>", g_iniPath)` |
| yangi `static void consent_revoke(void)` (Savol 3) | `WritePrivateProfileStringW(L"main", L"Consent", NULL, …)` (kalitni o'chiradi) + `autostart_set(0)` + `DestroyWindow(g_wnd)` |
| yangi `static void app_start(int silent, int firstRun)` | hozirgi `main.c:479-496` shu yerga ko'chadi: eventlar, `focus_watcher` oqimi, `hooks_install`, `SetTimer`, `RegisterHotKey`, tray `NIM_ADD`, balloon'lar |
| `CMD_RULES` | `if (g_consentDlg) { SetForegroundWindow(g_consentDlg); break; }` — rozilik paytida ikkinchi nusxa "Qoidalar"ni ochmaydi |
| `CMD_EXIT` | `if (g_consentDlg) { g_closing = 1; EndDialog(g_consentDlg, IDCANCEL); }` keyin `DestroyWindow(h)` |
| `show_rules` (`main.c:388`) | yangi matn (quyida) |
| `show_menu` | (Savol 3 = ha) `CMD_RULES` dan keyin `L"Rozilikni qaytarib oliş va çiqiş"` |
| fayl izohi `main.c:9-10`, `main.c:183` | "parol maydonlarida" → "Windows/brauzer parol deb belgilagan maydonlarda (ES_PASSWORD, UIA IsPassword)"; "rozilik (W-006)siz hook o'rnatilmaydi" |
| `wWinMain` cleanup | `WaitForSingleObject(g_watcher…)` faqat `g_watcher` bo'lsa; `UnregisterHotKey` — o'zgarishsiz (ro'yxatda bo'lmasa zararsiz) |

**Yangi ishga tushish tartibi (`wWinMain`):**
```
1. mutex (o'zgarishsiz; ikkinchi nusxa → CMD_RULES → rozilik oynasini oldinga chiqaradi)
2. engine_init, settings_path, settings_load; stored = GetPrivateProfileIntW("main","Consent",0)
3. ikonkalar, RegisterClassW, CreateWindowExW(g_wnd)   ← oyna kerak: installer CMD_EXIT shu orqali yopadi
   (tray NIM_ADD HALI YO'Q — rozilikkacha "yoqilgan" ikonka ko'rinmasin)
4. plan = consent_plan(stored, NOT_ASKED)
   if plan.ask: plan = consent_plan(stored, consent_ask())
5. if plan.exit_app: if plan.remove_autostart → autostart_set(0); DestroyWindow(g_wnd); mutex; return 0
   (SetWindowsHookExW, SetTimer, RegisterHotKey, CreateThread(focus_watcher) — HECH BIRI chaqirilmagan)
6. g_consented = 1; if plan.store_version → consent_store(plan.store_version)
7. app_start(silent, firstRun)  →  xabar sikli  →  cleanup (o'zgarishsiz)
```
`/autostart` (HKCU\Run, `setup.nsi:99`) va MSIX `startupTask` — xuddi shu yo'l: rozilik yo'q bo'lsa **oyna chiqadi**
(jim o'tkazib yuborilmaydi, jim hook ham yo'q). Rozilik bor bo'lsa — hozirgidek jim (`main.c:494`).

### 4. `src/resource.h`, `res/app.rc`
```c
#define IDD_CONSENT      200
#define IDC_CONSENT_TEXT 201
```
```rc
IDD_CONSENT DIALOGEX 0, 0, 300, 236
STYLE DS_MODALFRAME | DS_CENTER | DS_SETFONT | WS_POPUP | WS_CAPTION | WS_SYSMENU
EXSTYLE WS_EX_APPWINDOW
CAPTION "Yangi alifbo — işga tuşirişdan oldin"
FONT 9, "Segoe UI", 400, 0, 1
BEGIN
  ICON          IDI_APP, -1, 8, 8, 20, 20
  EDITTEXT      IDC_CONSENT_TEXT, 34, 8, 258, 196, ES_MULTILINE | ES_READONLY | ES_WANTRETURN | WS_VSCROLL | WS_TABSTOP
  PUSHBUTTON    "Roziman", IDC_CONSENT_YES, 174, 212, 56, 16   /* W-008 tuzatish: default emas, IDOK emas, mnemonikasiz */
  PUSHBUTTON    "Çi&qiş",   IDCANCEL, 236, 212, 56, 16
END
```
(O'lchamlar — boshlang'ich; developer 100/150/200 % da kesilmasligini tekshiradi. `app.rc:3` `code_page(65001)` va
`build.sh:7` `-c 65001` bor — Ç, ş to'g'ri kompilyatsiya qilinadi.) Matn o'zi `main.c` da `static const wchar_t k_consentText[]`
(`\r\n` bilan) — grep bilan tekshirish uchun bitta joyda (M14).

### 5. `build.sh`
- `-l` ro'yxati **o'zgarmaydi** (`-lole32 -loleaut32 -luuid`). `DialogBoxParamW`, `SetDlgItemTextW`, `FlashWindowEx` — user32.
- Manba ro'yxatiga `src/consent.c` qo'shiladi (mingw qatorida) va yangi test qatori:
  `gcc -Wall -Wextra -O2 -o build/test_consent tests/test_consent.c src/consent.c && ./build/test_consent`

### 6. `installer/setup.nsi`
- Welcome (`:36`) va Finish (`:49`) matni — quyida.
- (Savol 4 = ha) `/CONSENT=1`: `!include "FileFunc.nsh"` (NSIS standart sarlavhasi, plagin emas), `!define CONSENT_VERSION 1`
  (izoh: "consent.h bilan bir xil"), `.onInit` da `${GetParameters}` + `${GetOptions} … "/CONSENT="` → `$PreConsent`;
  `SecMain` oxirida `StrCmp $PreConsent "1"` → `CreateDirectory "$APPDATA\${APP_KEY}"` +
  `WriteINIStr "$APPDATA\${APP_KEY}\settings.ini" "main" "Consent" "${CONSENT_VERSION}"`. `:3` izohiga `/S /CONSENT=1` qo'shiladi.
- `.onInstSuccess` (`:97-100`) o'zgarmaydi: `/S` → exe ishga tushadi → rozilik bo'lmasa **foydalanuvchi oynani ko'radi** (to'g'ri xatti-harakat).

## Oyna turi: muqobillar va tanlov
| | `MessageBoxW` | `TaskDialogIndirect` | **O'z `DIALOGEX` resursi (TANLANDI)** |
|---|---|---|---|
| Tugma matni | ❌ "Ha/Yo'q" emas — Windows tilida ("Да/Нет", "Yes/No"); matnda tugma nomini aytib bo'lmaydi | ✅ "Roziman"/"Çiqiş" | ✅ "Roziman"/"Çiqiş", Alt+Q (rad) |
| Yangi kutubxona | yo'q | `-lcomctl32` (**QAT'IY QOIDA 1 — to'xtash nuqtasi**; tizim DLL'i, tarmoq emas) yoki `LoadLibrary`+`GetProcAddress` (yashirin import — sharhlovchiga shubhali, ortiqcha kod) | yo'q (user32) |
| Esc / X | MB_YESNO'da Esc va X **ishlamaydi** | ✅ | ✅ (IDCANCEL) |
| Narrator | ✅ eng yaxshi (alert roli, matnni o'zi o'qiydi) | ✅ yaxshi | ✅ matn fokuslanadigan read-only EDIT'da — Narrator ochilganda o'qiydi, strelka bilan qatorma-qator; Tab: matn → Roziman → Çiqiş |
| DPI (PerMonitorV2, `app.manifest:10`) | ✅ | ✅ | ✅ Win10 1703+ dialoglarni o'zi masshtablaydi; uzun matn — EDIT'da scroll, kesilmaydi |
| Havola / "batafsil" | yo'q | bor (lekin bosish = `ShellExecute`) | kerak bo'lsa URL oddiy matn sifatida (nusxa olsa bo'ladi) |
| Kod hajmi | ~3 qator | ~40 qator + struct | ~35 qator + 10 qator .rc |

**Tavsiya — DIALOGEX:** tugmalar o'zbekcha va aniq ("Roziman" — rozilik so'zi, "Ha" emas), yangi `-l` yo'q (qoidaga tegmaydi),
Esc/X = rad etish, accessibility standart kontrollar orqali. `MessageBoxW` faqat **zaxira** sifatida ham ishlatilmaydi:
`DialogBoxParamW` -1 qaytarsa → `CONSENT_CLOSED` (fail-closed: hook yo'q, jarayon tugaydi).
TaskDialog'ni foydalanuvchi `-lcomctl32` ga ruxsat bersa tanlash mumkin — farq kosmetik (Savol 5).

**Standart tugma yo'q (W-008 tuzatish, foydalanuvchi qarori):** rozilik faqat "Roziman" tugmasining o'zi bosilganda (sichqoncha yoki
Tab → Space/Enter). Matn maydoni `ES_WANTRETURN`; "Roziman" ID'si `IDOK` emas (dialog menejeri Enter'da IDOK yuboradi) — IDOK e'tiborsiz.
Mnemonika yo'q (Alt+R). Boshlang'ich fokus matnda — Narrator avval matnni o'qiydi.

## Maxfiylik siyosati havolasi
- Variant A (**tavsiya**): oynada havola yo'q. W-005 sayti nashr qilingach, matn oxiriga oddiy qator
  `Maxfiylik siyosati: https://…` qo'shiladi (read-only EDIT — belgilab nusxa olsa bo'ladi; dastur hech narsa ochmaydi).
  Bu qator `CONSENT_VERSION` ni oshirmaydi (ma'no o'zgarmaydi).
- Variant B: bosiladigan havola → `ShellExecuteW(L"open", L"https://…")`. shell32 allaqachon bog'langan (yangi DLL yo'q),
  dasturning o'zi tarmoqqa ulanmaydi (brauzer ochadi) — lekin binarda URL + ShellExecute paydo bo'ladi: privacy-guard grep'i
  ("http", tarmoqqa olib boruvchi yo'l) qizil chiqaradi, QAT'IY QOIDA 1 ruhiga zid deb talqin qilinishi mumkin. **Xavf.** Faqat
  foydalanuvchi va privacy-guard aniq istisno bersa.
- Hozir: placeholder matn oynaga **qo'yilmaydi** (bo'sh "<URL>" ishonchsiz ko'rinadi).

## To'liq oyna matni (yangi alifbo, mavjud UI uslubida)
**Sarlavha:** `Yangi alifbo — işga tuşirişdan oldin`

**Matn** (`k_consentText`, `\r\n` qatorlar):
```
Yangi alifbo siz yozgan harflarni özi almaştiradi:
    sh → ş     ch → ç     o' → ö     g' → ğ

Buning uçun dastur işlab turganda barça dasturlarda klaviaturada bosilgan tugmalarni köradi.

•  Tugmalardan faqat harf almaştiriş uçun foydalanadi.
•  Yozganingiz saqlanmaydi va heç qayerga yozilmaydi. Xotirada faqat oxirgi 64 tagaça belgi turadi — oyna almaşganda, siçqonça bosilganda yoki dastur yopilganda öçadi.
•  Heç narsa internetga yuborilmaydi: dasturda internet aloqasi yöq.
•  Diskka faqat dastur sozlamalari yoziladi.

Parollar: Windows va brauzerlar «parol maydoni» deb belgilagan joylarda almaştiriş öçadi. Ba'zi sayt va dasturlarda parol maydoni aniqlanmasligi mumkin — parol yozişdan oldin Ctrl+Alt+U bilan öçiring. Administrator huquqi bilan işlayotgan oynalarga dastur tegmaydi.

Boşqariş: Ctrl+Alt+U — yoqiş / öçiriş. Ekranning past öng burçagidagi Ş belgisi orqali sozlaş va çiqiş mumkin (u ^ tugmasi ostida yaşirin bölişi mumkin).

«Roziman» bosilmaguncha dastur klaviaturani kuzatmaydi.
«Çiqiş» — dastur yopiladi va Windows bilan birga işga tuşmaydi.
```
(Oxirgi qator Savol 2 = A uchun. B tanlansa: `«Çiqiş» — dastur yopiladi; keyingi safar yana söraladi.`)

**Tugmalar:** `Roziman` (IDC_CONSENT_YES, mnemonikasiz) · `Çi&qiş` (IDCANCEL; Esc va X ham shu)

Matn halolligi tekshiruvi: "64 tagaça belgi" = `engine.h:14`; tozalanish = `main.c:166,327,301-303`; "diskka faqat sozlamalar" =
`main.c:74-82` + QAT'IY QOIDA 2; "internet aloqasi yöq" = DLL importlari (M10); "parol maydoni deb belgilagan" = `ES_PASSWORD` +
UIA `IsPassword`; "aniqlanmasligi mumkin" — 40/300 ms kechikish va UIA jim o'chishi (STATE). "Barça dasturlarda … köradi" —
ataylab keng (oshkorlik uchun kam emas, ko'p aytilgani xavfsiz). Ctrl+Alt+U o'chirganda ham hook o'rnatilgan qoladi
(`main.c:291` — tugmani ko'rib, tegmay o'tkazadi), shuning uchun matnda "öçirilganda kuzatmaydi" deyilmaydi.

## O'zgaradigan va'da matnlari (eski → yangi)
| Joy | Eski | Yangi |
|---|---|---|
| `main.c:388` `show_rules` (oxirgi qator) | `Xavfsizlik: parol maydonlarida dastur işlamaydi.` | `Parollar: Windows va brauzerlar parol maydoni deb belgilagan joylarda almaştiriş öçadi. Ba'zi saytlarda aniqlanmasligi mumkin — parol yozişdan oldin Ctrl+Alt+U bilan öçiring.\n\nYozganingiz saqlanmaydi va internetga yuborilmaydi.` |
| `setup.nsi:36` Welcome (oxiri) | `Ctrl+Alt+U — yoqiş / öçiriş.  Parol maydonlarida dastur işlamaydi.` | `Ctrl+Alt+U — yoqiş / öçiriş.$\r$\n$\r$\nYozganingiz saqlanmaydi va internetga yuborilmaydi. Parol maydoni ba'zan aniqlanmaydi — parol yozişdan oldin Ctrl+Alt+U bilan öçiring. Birinçi işga tuşganda dastur ruxsat söraydi.` (sig'masa: `Heç qanday yangi qoida yodlaş şart emas. ` jumlasi olib tashlanadi) |
| `setup.nsi:49` Finish | `${APP_NAME} örnatildi. Ekranning past öng burçagidagi Ş belgisi dastur işlayotganini bildiradi.` | `${APP_NAME} örnatildi. Birinçi işga tuşganda dastur nima qilişini tuşuntiradi va ruxsat söraydi. Işlayotganini Ş belgisi bildiradi: ekranning past öng burçagida (^ ostida yaşirin bölişi mumkin).` (STORE #40 Win11 overflow ham tuzaladi) |
| `setup.nsi:3` izoh | `Ommaviy (jim) o'rnatish:  YangiAlifbo-Setup.exe /S` | `… /S` + `; Tashkilot nomidan oldindan rozilik: /S /CONSENT=1` (Savol 4) |
| `README.md:17` | `- Parol maydonlarida ishlamaydi (oddiy dasturlar va brauzerlar — UI Automation orqali).` | `- **Parol maydonlari:** Windows (\`ES_PASSWORD\`) yoki brauzer/dastur UI Automation orqali "parol" deb belgilagan maydonda almashtirish o'chadi. Bu kafolat emas: brauzerda tekshiruv fokus o'zgargandan 40–300 ms keyin bo'ladi, ba'zi saytlar maydonni belgilamaydi, UI Automation ishga tushmasa brauzer himoyasi ishlamaydi, \`PasswordGuard=0\` uni o'chiradi. Parol yozishdan oldin **Ctrl+Alt+U** bilan o'chiring.` |
| `README.md:21` | `- Uxlash rejimidan keyin va har 5 daqiqada hook yangilanadi.` | `- Uxlash rejimidan keyin va har 5 daqiqada hook yangilanadi (faqat rozilikdan keyin).` |
| `README.md` yangi bo'lim (16-qatordan oldin) | — | `## Maxfiylik` · `- Birinchi ishga tushishda rozilik oynasi: «Roziman» bosilmaguncha klaviatura hook'i o'rnatilmaydi; «Çiqiş» — dastur yopiladi.` · `- Internetga ulanmaydi, telemetriya yo'q (tarmoq kutubxonalari import qilinmaydi).` · `- Yozilgan matn diskka yozilmaydi va log qilinmaydi: xotirada oxirgi 64 belgigacha, oyna/sichqoncha/dastur yopilishida tozalanadi.` · `- Diskka faqat \`settings.ini\` (sozlamalar va rozilik versiyasi).` · `- Rozilikni qaytarib olish: tray → «Rozilikni qaytarib oliş va çiqiş» yoki dasturni o'chirish.` |
| `README.md:25-31` settings | — | `Consent=1` qatori + izoh "rozilik berilgan matn versiyasi; yo'q bo'lsa oyna chiqadi" |
| `README.md:35` | `Tashkilotlar uchun jim o'rnatish: … /S` | `… /S` — foydalanuvchi birinchi ishga tushishda rozilik oynasini ko'radi. `… /S /CONSENT=1` — tashkilot foydalanuvchilarni oldindan xabardor qilgan bo'lsa, oyna chiqmaydi. |
| `README.md:43` | `(Android/iOS versiyada ham shu mantiq ishlatiladi)` | `(Android versiyada ham shu mantiq — D-011)` (iOS yo'q; STORE #40) |
| `main.c:9-10,183` izohlar | "parol maydonlarida … qilmaydi", "parol maydonlarini ham taniydi" | "parol deb belgilangan maydonlarda (ES_PASSWORD, UIA IsPassword)", "belgilangan bo'lsa taniydi"; "Rozilik (W-006)siz hook o'rnatilmaydi" |
| tray tooltip `main.c:354`, balloon'lar `main.c:371-372,491-495` | va'da yo'q | **o'zgarmaydi** (maxfiylik da'vosi yo'q) |
| `app.rc:21` FileDescription | va'da yo'q | o'zgarmaydi |

STORE-READINESS #19, #40 holati va [[DECISIONS]] (taklif: W-008 "Rozilik `Consent=<versiya>`, DIALOGEX, rad = Run o'chadi,
`/CONSENT=1`") — foydalanuvchi qaroridan keyin yakun bosqichida yangilanadi (bu topshiriqda yozilmadi).

## Tray: "Rozilikni qaytarib oliş va çiqiş" (tavsiya: qo'shish)
Store "Lack of control" va "rozilik qanchalik oson berilsa, shunchalik oson qaytarib olinsin" tamoyili. Amal: `Consent` kaliti
o'chadi, HKCU\Run o'chadi, dastur yopiladi; keyingi ishga tushishda oyna yana chiqadi. Tasdiqlash so'ralmaydi (qaytariladigan
amal; `MessageBoxW` YES/NO tugmalari Windows tilida bo'lgani uchun ham). MSIX `startupTask` ni `autostart_set` o'chira
olmaydi — MSIX bosqichida alohida. Yangi CMD — enum **oxiriga** (105).

## Installer va ommaviy o'rnatish
- `/S` → `.onInstSuccess` exe'ni `/autostart` bilan ishga tushiradi → rozilik oynasi foydalanuvchi sessiyasida chiqadi. Bu
  **to'g'ri** (rozilikni haqiqiy foydalanuvchi beradi). MDM'da (Intune "user" konteksti) oyna foydalanuvchi oldida paydo bo'ladi —
  kutilmagan, lekin zararsiz; "SYSTEM" kontekstida per-user o'rnatish baribir noto'g'ri profilga tushadi (mavjud cheklov).
- Muqobillar: (a) **`/CONSENT=1`** — installer `settings.ini` ga yozadi (tavsiya, ~10 qator NSIS, plagin yo'q);
  (b) admin `settings.ini` ni GPO/skript bilan tarqatadi (kodsiz, lekin hujjat kerak); (c) HKLM policy kaliti (`ReadRegDWORD`) —
  qo'shimcha kod va siyosat semantikasi, rad. (a) + (b) README'da.
- Etik izoh: oldindan rozilikda foydalanuvchi oynani ko'rmaydi — birinchi balloon (`main.c:491`) qoladi; tashkilot xodimlarini
  xabardor qilish mas'uliyati README'da aytiladi. Store (MSIX) `setup.nsi` ni ishlatmaydi — u yerda doim oyna.
- Interaktiv o'rnatishda rozilik installerda **so'ralmaydi** (yagona manba — exe; ikki joyda so'rash va sinxronlash kerak emas).

## Xavflar
- **Maxfiylik:** rozilik ma'lumot oqimini o'zgartirmaydi; yangi disk yozuvi — faqat `Consent=<int>`. Rozilikkacha UIA oqimi ham
  boshlanmaydi (fokusdagi elementni so'ramaydi). Yangi DLL/tarmoq yo'q (M10). Havola B varianti — yuqorida.
- **Installer yangilash poygasi:** rozilik oynasi ochiq turganda installer `CMD_EXIT` yuboradi (`setup.nsi:63`). Agar bu "rad"
  deb hisoblansa, `autostart_set(0)` installerning `SecAuto` (`setup.nsi:88-90`) yozuvi bilan poygaga kiradi → shuning uchun
  alohida `CONSENT_CLOSED` (hech narsa o'chirilmaydi). `g_closing` bayrog'i `CMD_EXIT` da qo'yiladi.
- **WM_QUIT modal sikl ichida:** `DestroyWindow(g_wnd)` → `PostQuitMessage` → `DialogBoxParamW` sikli tugaydi; natija
  `IDCANCEL` yoki boshqa — ikkalasi ham `g_closing` bilan CLOSED. Hook o'rnatilmagan — `exit_app`.
- **Autostart'da fokus:** Windows login paytida `SetForegroundWindow` ni rad etishi mumkin → oyna orqada qoladi. Yumshatish:
  `WS_EX_APPWINDOW` (taskbar tugmasi) + `FlashWindowEx`. Balloon'dan farqli, Focus Assist uni yashirmaydi (STORE #19 kamchiligi).
- **Barqarorlik (hook vaqti):** oyna hook o'rnatilishidan **oldin** — LL hook 1000 ms timeout muammosi yo'q. `hooks_install`
  ichidagi qo'riqchi timer/power yo'llarini ham yopadi.
- **Parol himoyasini kuchaytirish topshirig'i bilan to'qnashuv:** u `focus_watcher`/`kb_proc` ni o'zgartiradi; bu dizayn faqat
  watcher **ishga tushirish joyini** `app_start` ga ko'chiradi — ichiga tegmaydi. Matn konservativ: himoya kuchaysa ham to'g'ri
  qoladi, `CONSENT_VERSION` oshmaydi. Tartib: ikkalasi bir vaqtda bo'lsa — rozilik avval (kichikroq diff `wWinMain` da).
- **Welcome sahifasi sig'imi:** MUI2 Welcome matni chegaralangan; uzun matn kesiladi (M16).
- **D-011:** `engine.c/.h` ga tegilmaydi; Android qismiga ta'sir yo'q.
- **Store:** 10.2.3/10.5 — ilova ichida oshkorlik ✅ bo'ladi (#19); listing (#17), siyosat URL (#16), "Notes for certification"
  (#18) alohida. Autostart tanlovi (#14) bu dizaynda hal qilinmaydi (Savol 7).

## QABUL MEZONLARI
1. **M1 yangi profil:** `%APPDATA%\YangiAlifbo` yo'q → exe ishga tushiriladi → ≤ 2 s ichida "Yangi alifbo — işga tuşirişdan oldin"
   oynasi; oyna ochiq turganda Notepad'da `shahar choy o'rik` yozilsa **aynan shunday** qoladi; tray'da Ş ikonka yo'q;
   Ctrl+Alt+U hech narsa qilmaydi.
2. **M2 rad:** "Çiqiş", Esc va X — har biri alohida: ≤ 1 s da `tasklist /fi "imagename eq YangiAlifbo.exe"` bo'sh;
   `settings.ini` yo'q yoki unda `Consent` yo'q; (Savol 2 = A) `reg query HKCU\…\Run /v YangiAlifbo` → topilmadi.
3. **M3 rozilik:** "Roziman" → Notepad'da `shahar` → `şahar`; `settings.ini` da `Consent=1`; qayta ishga tushirish → oyna yo'q, almashtirish darhol ishlaydi.
4. **M4 /autostart:** rozilik yo'q + `YangiAlifbo.exe /autostart` → oyna chiqadi (jim emas), hook yo'q (M1 testi). Rozilik bor + `/autostart` → oyna va balloon yo'q, almashtirish ishlaydi.
5. **M5 versiya:** `Consent=0`, `Consent=abc`, `Consent=` → oyna; `Consent=2` → oyna yo'q.
6. **M6 bitta nusxa:** oyna ochiq turganda exe yana ishga tushirilsa → bitta jarayon, "Qoidalar" oynasi chiqmaydi, rozilik oynasi oldinga chiqadi.
7. **M7 installer yopishi:** oyna ochiq turganda Setup qayta ishga tushirilib o'rnatilsa → eski jarayon tugaydi, `Consent` yozilmaydi, o'rnatish oxirida Run kaliti **bor** (SecAuto tanlangan bo'lsa).
8. **M8 ommaviy:** toza profilda `Setup.exe /S /CONSENT=1` → `Consent=1`, exe oynasiz ishlaydi, `shahar`→`şahar`. `Setup.exe /S` → rozilik oynasi chiqadi. `/CONSENT=0` yoki yo'q → `Consent` yozilmaydi.
9. **M9 timer/uyqu:** kod: `SetWindowsHookExW` faqat `hooks_install` ichida (grep: 2 ta), `hooks_install` ning 1-qatori `if (!g_consented) return;`, `SetTimer` faqat `app_start` ichida. Qo'lda: oyna ochiq holda uyqu → uyg'onish → M1 testi o'zgarmaydi.
10. **M10 kutubxona/DLL:** `build.sh` `-l` ro'yxati aynan `-lole32 -loleaut32 -luuid`; `objdump -p dist/YangiAlifbo.exe | grep "DLL Name"` ro'yxati 1.0.0 bilan bir xil (COMCTL32 yo'q); `ws2_32|wininet|winhttp|urlmon|iphlpapi` — 0 ta; binarda `http` satri yo'q (A variant).
11. **M11 testlar:** `37/37 test o'tdi` (test_engine) va `test_consent` — `N/N`, N ≥ 10.
12. **M12 D-011:** `src/engine.c`, `src/engine.h` o'zgarmagan (diff bo'sh).
13. **M13 installer mosligi:** `CMD_EXIT == 104` (`main.c` enum'da tartib saqlangan), `setup.nsi:16` o'zgarmagan.
14. **M14 matnlar (grep):** `grep -rn "maydonlarida dastur işlamaydi\|Parol maydonlarida ishlamaydi" windows/src windows/installer windows/README.md` → 0 ta.
    `grep -c "Ctrl+Alt+U bilan öçiring"` → `main.c` ≥ 2 (oyna + qoidalar), `setup.nsi` ≥ 1; `grep "Ctrl+Alt+U" README.md` parol qatorida; `grep "iOS" README.md` → 0; `grep "Consent=1" README.md` → ≥ 1.
15. **M15 accessibility:** Narrator (Win+Ctrl+Enter) oyna ochilganda sarlavha va matnni o'qiydi; Tab: matn → Roziman → Çiqiş → matn; matnda Enter va Alt+R — hech narsa; Tab → Roziman → Space/Enter = rozilik; Alt+Q, Esc, X = rad; sichqonchasiz to'liq boshqariladi.
16. **M16 DPI/sig'im:** 100 %, 150 %, 200 % va monitorlar orasida ko'chirishda tugmalar to'liq ko'rinadi, matn kesilmaydi (scroll bilan oxirigacha o'qiladi); Setup Welcome/Finish matni 100 % va 150 % da kesilmaydi.
17. **M17 qaytarib olish** (Savol 3 = ha): tray → "Rozilikni qaytarib oliş va çiqiş" → jarayon tugaydi, `Consent` yo'q, Run yo'q; keyingi ishga tushish → oyna.
18. **M18 hajm:** `dist/YangiAlifbo.exe` ≤ 140 000 B (hozir 128 000 B).

## Test rejasi
**Avtomatik (Docker, `build.sh`):**
- `tests/test_consent.c` (`src/consent.c`): (0,NOT_ASKED)→ask; (1,NOT_ASKED)→start; (2,NOT_ASKED)→start; (-1,NOT_ASKED)→ask;
  (0,ACCEPTED)→start+store=1; (0,DECLINED)→exit+remove_autostart, store=0, start=0; (0,CLOSED)→exit, remove=0, store=0;
  (1,ACCEPTED)→store=1; invariant tsikli: stored ∈ [-3..5] × barcha javoblar — `start_hooks ⇒ stored>=V || ACCEPTED`,
  `store_version ⇒ ACCEPTED`, `remove_autostart ⇒ DECLINED`, `ask` faqat NOT_ASKED da; javob berilganda `start_hooks != exit_app`.
- `test_engine` 37/37; objdump DLL ro'yxati (M10); grep tekshiruvlari (M9, M13, M14) — windows-tester skript qilib ishlatadi.

**Qo'lda (Windows):** M1–M8, M15–M17 — toza profil uchun `%APPDATA%\YangiAlifbo` ni o'chirish; M7 uchun eski exe oynasi
ochiq holda Setup'ni interaktiv o'tkazish; M8 — PowerShell'da `Start-Process Setup.exe -ArgumentList '/S','/CONSENT=1' -Wait`;
Narrator va DPI (Sozlamalar → Displey → Masshtab).

## Developer uchun chegaralar
- `src/engine.c/.h` — tegilmaydi (D-011). `kb_proc`, `ms_proc`, `focus_watcher`, `uia_check`, `win32_password_focused` ichki
  mantiqi — tegilmaydi (parol himoyasi alohida topshiriq); faqat watcher'ni yaratish joyi `app_start` ga ko'chadi.
- `build.sh` — `-l` qo'shilmaydi; faqat `src/consent.c` va test qatori.
- `CMD_*` enum tartibi buzilmaydi (`CMD_EXIT = 104`).
- `settings_save()` `Consent` ni yozmaydi; `Consent` faqat `consent_store`/`consent_revoke`/installer `/CONSENT=1`.
- `ShellExecuteW`, URL, `TaskDialog`, `comctl32` — foydalanuvchi qarorisiz yo'q. Matn saqlash/log — yo'q (QAT'IY QOIDA 2).
- Android qismi (`app/`, `tools/`, `tests/` ildizda, `docs/`) — tegilmaydi.

## FOYDALANUVCHI QARORI KERAK
1. **Oyna matni** — yuqoridagi to'liq matn ma'qulmi (ayniqsa "oxirgi 64 tagaça belgi" darajasidagi tafsilot, "barça dasturlarda")?
2. **"Çiqiş" bosilsa autostart:** A) HKCU\Run o'chiriladi — login'da qayta-qayta so'ramaydi (**tavsiya**); B) Run qoladi — har login'da oyna chiqadi.
3. **Tray'da "Rozilikni qaytarib oliş va çiqiş"** — qo'shilsinmi? (Tavsiya: ha.)
4. **`/S /CONSENT=1`** tashkilotlar uchun — qo'shilsinmi? (Tavsiya: ha, README'da tashkilot mas'uliyati bilan.)
5. **Oyna turi:** DIALOGEX (tavsiya, yangi `-l` yo'q) yoki TaskDialog (`-lcomctl32` — tizim DLL'i, lekin QAT'IY QOIDA 1 bo'yicha ruxsatingiz kerak).
6. **Standart tugma:** ✅ hal qilindi — standart tugmasiz, rozilik faqat tugmaning o'zi bilan (W-008 tuzatish).
7. **Autostart tanlovi (STORE #14)** shu oynaga katakcha sifatida qo'shilsinmi yoki alohida topshiriq? (Tavsiya: alohida — bu topshiriq hajmini oshirmaslik uchun.)
8. **Maxfiylik havolasi:** A) sayt tayyor bo'lgach oddiy matn URL (tavsiya) yoki B) bosiladigan havola (`ShellExecute`, privacy-guard istisnosi kerak).
