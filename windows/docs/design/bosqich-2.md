# Dizayn: 2-bosqich — belgilangan matnni bir tugmada o'girish (UI Automation)
2026-10-29 · Hajm: **katta** (yangi oqim, yangi o'qish nuqtasi, yangi import, rozilik matni) · Bog'liq: [[STATE]] · [[DECISIONS]]
(W-006, W-008, W-011, W-014, W-015, **W-018**, **W-019**, **W-020**, **W-021**) · [[ROADMAP-WINDOWS]] ("## 2") · [[research/bosqich-2]] ·
[[journal/2026-10-29-bosqich-2]] · [[design/consent-dialog]] · [[design/bosqich-1]]

> Kod o'qildi (2026-10-29, faqat o'qish): `src/main.c` (1–637), `src/engine.h` (1–77), `build.sh` (1–35), `tools/check_exe.sh` (1–126),
> `src/consent.h:9`, `installer/setup.nsi:19,101`, `site/privacy/index.md`. Research'dagi **TEKSHIRILMAGAN** da'volarning har biri
> quyida yo avtomatik test, yo ishga tushishdagi (runtime) tekshiruv, yo qo'lda matritsa qatori bilan yopiladi (§ "TEKSHIRILMAGAN → yopilishi").
> **Foydalanuvchi qarori (2026-10-29):** bufer yo'li HOZIR QILINMAYDI, QAT'IY 2 o'zgarmaydi — bu dizaynda bufer kodi yo'q.

## Maqsad
Foydalanuvchi istalgan dasturda matnni belgilab **Ctrl+Shift+Y** (sozlanadi) bossa, belgilangan matn yangi alifboga o'giriladi:
kirill (`Тошкент` → `Toşkent`), eski lotin (`o'zbek` → `özbek`) va aralash — Android "Aa" bilan harfma-harf bir xil (`engine_text16`, W-015).
Faqat o'zgargan bo'laklar qayta yoziladi, yangi qator/tab/emoji hech qachon qayta yozilmaydi, natijani ilovaning o'z **Ctrl+Z** si
qaytaradi. Ishlamaydigan joyda (parol, administrator oynasi, TextPattern yo'q, Excel oddiy katak) — matnga tegilmaydi va tushunarli xabar.

## Joriy holat (kod bo'yicha)
- UIA allaqachon bor: `CUIAutomation` CLSID/IID qo'lda (`main.c:191-192`), alohida MTA oqim `focus_watcher` (`main.c:205-226`),
  faqat `get_CurrentIsPassword` so'raladi (`main.c:199`) — **matn o'qilmaydi** (siyosat `site/privacy/index.md:77-78` shuni va'da qiladi).
- Yozish: `send_action` → `SendInput` `KEYEVENTF_UNICODE` + `dwExtraInfo = INJECT_MAGIC` (`main.c:229-243`); natijasi tekshirilmaydi
  (`main.c:242`, STATE "Ma'lum muammolar"). LL hook o'z kiritishini o'tkazadi (`main.c:290-291`); Ctrl bosilganda engine tiklanadi (`main.c:308-311`).
- Tugma: bitta — `HOTKEY_TOGGLE 1` (`main.c:34`), `RegisterHotKey(… MOD_CONTROL|MOD_ALT|MOD_NOREPEAT, 'U')` qaytgan qiymati
  tekshirilmaydi (`main.c:560`); `WM_HOTKEY` faqat `HOTKEY_TOGGLE` (`main.c:509-511`).
- Sozlamalar `[main]`: Enabled, BackspaceUndo, PasswordGuard, ExcludeApps (`main.c:71-89`); ExcludeApps yo'q bo'lsa yoziladi (`main.c:88`).
- Tekshiruvlar: `process_blocked` (istisno + TokenElevation, `main.c:119-166`), `win32_password_focused` (`main.c:181-186`) — UI oqimida.
- Tray balloon: `tray_update` sarlavha ≤ 63, matn ≤ 255 birlik (`main.c:367-368`). Menyu `show_menu` (`main.c:402-419`), enum tartibi
  qat'iy — `CMD_EXIT = 104` installer uchun (`main.c:37-38`).
- Yadro: `engine_text16(src, n, dst, cap, flags)`, `ENGINE_TEXT16_MAX(n) = 2n` (`engine.h:46,58`) — `main.c` hali chaqirmaydi.
- Yig'ish: `-lole32 -loleaut32 -luuid` (`build.sh:28`); darvoza allowlist `ADVAPI32 KERNEL32 msvcrt ole32 SHELL32 USER32`
  (`check_exe.sh:15`) — **OLEAUT32 yo'q** (hozir hech bir funksiyasi chaqirilmaydi, shuning uchun import jadvalida ham yo'q);
  `CoCreateInstance` faqat `MY_CLSID_CUIAutomation` satri bilan (`check_exe.sh:92`); bufer/log API manba grep'i (`check_exe.sh:21`).
- Rozilik: `CONSENT_VERSION 1` (`consent.h:9`), installer nusxasi `setup.nsi:19`; matn faqat tugma bosishlarini aytadi (`main.c:422-442`).
- exe 148 480 B (STATE).

## Fayllar va interfeyslar

### 1. Yangi: `src/seltext.h` / `src/seltext.c` — sof C (windows.h siz, Linux gcc'da test qilinadi; faqat `engine.h` ga bog'liq)
```c
#include "engine.h"

#define SEL_READ_MAX   65536u   /* o'qish chegarasi (UTF-16 birlik); GetText(SEL_READ_MAX + 1) — oshsa rad */
#define SEL_WRITE_MAX  8192u    /* jami yoziladigan birliklar chegarasi; oshsa — hech narsa yozilmaydi */
#define SEL_SEG_MAX    256u     /* segmentlar chegarasi (≈ o'zgargan qatorlar); oshsa — rad */
#define SEL_CHUNK      256u     /* bitta SendInput chaqiruvidagi birliklar (oraliqda foreground/bekor tekshiruvi) */
/* Raqamlar boshlang'ich; qo'lda o'lchov (Q8) natijasida faqat shu yerda va journal izohi bilan o'zgaradi */

/* Hech qachon yozilmaydigan "qattiq" belgi: < 0x20, 0x7F, U+0085, U+2028, U+2029, U+FFFC, istalgan surrogat (D800–DFFF) */
int sel_is_hard(u16char c);
/* "Yumshoq" ajratuvchi (so'z chegarasi): engine_uni_props(c) & 8 (JDK isWhitespace) yoki U+00A0/U+2007/U+202F — va qattiq emas */
int sel_is_soft(u16char c);

typedef struct { size_t src_off, src_len, dst_off, dst_len; } SelSeg;   /* src/dst ichidagi ofsetlar (UTF-16 birlik) */

typedef struct {
    u16char *dst;  size_t dst_len;    /* engine_text16(src, 0 bayroq) natijasi (malloc, ENGINE_TEXT16_MAX) */
    SelSeg  *seg;  size_t nseg;       /* oxirgidan birinchiga qo'llanadi */
    size_t   typed;                   /* Σ dst_len */
} SelPlan;

enum { SEL_OK = 0, SEL_NOCHANGE = 1, SEL_EARG = -1, SEL_ETOOLONG = -2, SEL_ETOOMANY = -3, SEL_ESHAPE = -4, SEL_ENOMEM = -5 };

int  sel_plan(const u16char *src, size_t n, SelPlan *p);   /* n > SEL_READ_MAX → ETOOLONG; dst == src → NOCHANGE (seg yo'q) */
void sel_plan_free(SelPlan *p);                            /* dst va seg: sel_wipe, keyin free; p nollanadi */
void sel_wipe(void *p, size_t bytes);                      /* volatile sikl — kompilyator olib tashlamaydi (Linux'da ham) */
size_t sel_cp_offset(const u16char *s, size_t u16off);     /* 2-model: kod nuqtalari soni (surrogat juft = 1) */

/* Klaviatura hodisalari — INPUT'siz (Linux testi uchun); main.c INPUT'ga 1:1 o'giradi */
typedef struct { u16char unit; unsigned char up; } SelKey;
/* 2*len hodisa: har birlik uchun down, keyin up. Qattiq belgi yoki surrogat bo'lsa → 0 (hech narsa yozilmaydi) */
size_t sel_keys(const u16char *s, size_t len, SelKey *out, size_t cap);

/* Tugma satri (settings.ini ConvertHotkey) */
#define SEL_MOD_ALT   0x1u     /* = MOD_ALT     (main.c da _Static_assert emas — C99: oddiy #if tekshiruvi) */
#define SEL_MOD_CTRL  0x2u     /* = MOD_CONTROL */
#define SEL_MOD_SHIFT 0x4u     /* = MOD_SHIFT   */
typedef struct { unsigned mods; unsigned vk; } SelHotkey;   /* vk: 'A'..'Z', '0'..'9', 0x70..0x87 (F1..F24, F12=0x7B rad) */
enum { SEL_HK_OK = 0, SEL_HK_OFF = 1, SEL_HK_BAD = -1 };
int    sel_hotkey_parse(const u16char *s, size_t n, SelHotkey *out);
size_t sel_hotkey_format(SelHotkey hk, char *utf8, size_t cap);    /* "Ctrl+Shift+Y" — xabarlar va menyu uchun */

/* Qaror: o'qishdan OLDIN (fail-closed tartib) — UIA'siz soxta faktlar bilan test qilinadi */
typedef struct {
    int fg_none, fg_blocked;          /* foreground yo'q; process_blocked (elevated yoki ExcludeApps) */
    int win32_password, watcher_password;   /* ES_PASSWORD; g_inPassword */
    int uia_failed, pid_mismatch;     /* UIA yaratilmadi/timeout; fokus elementi boshqa jarayonda */
    int focus_password, no_pattern, pattern_password, no_text_selection;   /* IsPassword ×2; TextPattern yo'q; SupportedTextSelection=None */
    int sel_count;                    /* GetSelection uzunligi (NULL → 0); bo'sh oraliq → 0 */
    int is_excel;                     /* jarayon nomi excel.exe (faqat xabar matni uchun) */
} SelFacts;
enum { SEL_GO = 0, SEL_M_BLOCKED, SEL_M_PASSWORD, SEL_M_NOUIA, SEL_M_CHANGED, SEL_M_NOTEXT, SEL_M_NOSEL, SEL_M_EXCEL,
       SEL_M_MULTI, SEL_M_TOOLONG, SEL_M_TOOMANY, SEL_M_MODS, SEL_M_TIMEOUT, SEL_M_NOCHANGE, SEL_M_PARTIAL,
       SEL_M_HK_BUSY, SEL_M_HK_BAD, SEL_M__COUNT };
int sel_decide(const SelFacts *f);               /* birinchi to'siq kodi yoki SEL_GO; tartib — §5 */
const char *sel_message(int code);               /* UTF-8, yangi alifbo; foydalanuvchi matni HECH QACHON qo'shilmaydi */
```
**`sel_plan` algoritmi (W-018):**
1. `engine_text16(src, n, dst, 2n, 0)` (bayroqsiz — journal taxmini). `dst_len == n && memcmp == 0` → `SEL_NOCHANGE`.
2. Ikkala matn **qattiq** belgilar bo'yicha "yugurish"larga (run) bo'linadi; qattiq belgilar ketma-ketligi ikkalasida aynan bir xil bo'lishi
   shart (engine boshqaruv belgilarini o'zgartirmaydi — W-015), aks holda `SEL_ESHAPE` (hech narsa yozilmaydi).
3. Har run ichida yumshoq ajratuvchilar bo'yicha tokenlar; tokenlar soni va ajratuvchilar bir xil bo'lishi shart, aks holda
   o'sha run butunligicha bitta segment (qattiq belgisiz bo'lgani uchun xavfsiz).
4. Run'da birinchi va oxirgi o'zgargan token topiladi → segment = [birinchi o'zgargan token boshi, oxirgi o'zgargan token oxiri];
   chegaralar ichkariga **faqat bir xil va harf bo'lmagan** (`!(engine_uni_props & 1)`) birliklar bo'yicha qisqaradi (vergul, qavs —
   Word AutoCorrect'ni tinish belgisi yozilishi qo'zg'atmasin). Harf o'rtasidan kesilmaydi, surrogat bo'linmaydi (surrogat — qattiq).
5. Segmentlar `src_off` bo'yicha o'sish tartibida saqlanadi; `nseg > SEL_SEG_MAX` → `ETOOMANY`; `typed > SEL_WRITE_MAX` → `ETOOMANY`.
   Natija: **har o'zgargan qatorga ko'pi bilan bitta segment** → Ctrl+Z qadamlari ≈ o'zgargan qatorlar soni.

### 2. `src/main.c` — Win32/UIA qism
| Joy | O'zgarish |
|---|---|
| boshi | `#include "seltext.h"`; `#define HOTKEY_CONVERT 2`; `#define WM_CONV_DONE (WM_APP + 2)`; `#if MOD_ALT != SEL_MOD_ALT …#error` (3 ta) |
| CLSID/IID (`main.c:191-192` yonida) | `MY_CLSID_CUIAutomation8` {e22ad333-b25f-460c-83d0-0581107395c9}, `MY_IID_IUIAutomation2`, `MY_IID_IUIAutomationTextPattern` — qo'lda (uuid kutubxonasidan emas, mavjud uslub). Nomida `MY_CLSID_CUIAutomation` qoladi — darvoza (`check_exe.sh:92`) o'zgarmaydi |
| holat | `static SelHotkey g_convHk; static int g_convState;` (0 öçiq · 1 ishlaydi · 2 band · 3 noto'g'ri satr) · `static HANDLE g_convThread, g_convJob;` · `static volatile LONG g_convBusy, g_convCancel;` · ish: `static struct { HWND fg; DWORD pid; int excel; } g_job;` (UI oqimi yozadi, `SetEvent` dan keyin faqat worker o'qiydi) |
| `settings_load` | `GetPrivateProfileStringW(L"main", L"ConvertHotkey", L"\x01", …)` — `\x01` = kalit yo'q → standart; `sel_hotkey_parse`: OK/OFF/BAD |
| `settings_save` | `ConvertHotkey` yo'q bo'lsa standart satr yoziladi (ExcludeApps uslubi, `main.c:86-88`); bor bo'lsa tegilmaydi |
| yangi `static void conv_register(void)` | `g_convState` OFF → ro'yxatga olinmaydi; aks holda `RegisterHotKey(g_wnd, HOTKEY_CONVERT, mods \| MOD_NOREPEAT, vk)`; **qaytgan qiymat tekshiriladi**: 0 va `GetLastError() == 1409` → `g_convState = 2` + balloon `SEL_M_HK_BUSY`; boshqa xato → ham 2. `SEL_HK_BAD` → standart Ctrl+Shift+Y bilan ro'yxat + balloon `SEL_M_HK_BAD` |
| `app_start` (`main.c:552-572`) | `g_convJob = CreateEventW(NULL, FALSE, FALSE, NULL)`; `g_convThread = CreateThread(…, conv_worker, …)`; `conv_register()` (rozilikdan keyin — W-008 tartibi saqlanadi) |
| `wnd_proc` `WM_HOTKEY` | `wp == HOTKEY_CONVERT && g_consented` → `conv_start()`. `g_enabled` (Ctrl+Alt+U) ga **bog'liq emas** — alohida aniq buyruq (W-018) |
| yangi `static void conv_start(void)` (UI oqimi, tez) | `InterlockedCompareExchange(&g_convBusy, 1, 0)` band → jim qaytadi; `engine_reset(&g_engine)`; `g_convCancel = 0`; fg = `GetForegroundWindow()`, pid, `process_blocked(pid)`, `win32_password_focused()`, `g_inPassword`, jarayon nomi `excel.exe`mi → to'siq bo'lsa darhol xabar, `g_convBusy = 0`; aks holda `g_job` → `SetEvent(g_convJob)` |
| yangi `static DWORD WINAPI conv_worker(LPVOID)` | MTA; IUIAutomation **o'zining** nusxasi (focus_watcher'nikidan alohida, marshal yo'q — research [13]); birinchi ishda yaratiladi: `CUIAutomation8` → `IUIAutomation2::put_ConnectionTimeout(SEL_UIA_CONN_MS=1000)`, `put_TransactionTimeout(SEL_UIA_TX_MS=3000)`; muvaffaqiyatsiz bo'lsa `CUIAutomation` (timeout'siz). Navbat: `{g_quitEvent, g_convJob}`. Qadamlar — §5. Oxirida `PostMessageW(g_wnd, WM_CONV_DONE, code, MAKELPARAM(done, total))`, `g_convBusy = 0` |
| yangi `static void bstr_wipe_free(BSTR b)` | `if (b) { SecureZeroMemory(b, SysStringLen(b) * sizeof(WCHAR)); SysFreeString(b); }` — **`SysFreeString` faqat shu yerda** (OLEAUT32 — W-019) |
| yangi `static int conv_send(const u16char *s, size_t len, HWND fg)` | `sel_keys` → `INPUT[2*SEL_CHUNK]` (`wVk=0`, `wScan=unit`, `KEYEVENTF_UNICODE` [+`KEYUP`], `dwExtraInfo = INJECT_MAGIC`); har bo'lakdan oldin `GetForegroundWindow() == fg && !g_convCancel`; `SendInput` qaytgani `!= n` → xato; INPUT massivi har bo'lakdan keyin `SecureZeroMemory` |
| `WM_CONV_DONE` (yangi case) | `engine_reset(&g_engine)` (g_engine faqat UI oqimida — worker unga tegmaydi); kod ≠ `SEL_GO` (muvaffaqiyat) bo'lsa balloon `sel_message(code)` (UTF-8 → `engine_utf8_to16` → wchar); muvaffaqiyatda balloon **yo'q** |
| `kb_proc` (`main.c:286`) | yagona qo'shimcha: in'yeksiya bo'lmagan, modifikator bo'lmagan KEYDOWN va `g_convBusy` → `InterlockedExchange(&g_convCancel, 1)` (`main.c:298` dan oldin, `is_modifier` dan keyin). Boshqa mantiq o'zgarmaydi |
| `ms_proc` (`main.c:331`) | tugma bosilganda `g_convBusy` → `g_convCancel = 1` |
| `show_menu` | `CMD_RULES` dan oldin kulrang (MF_GRAYED, id 0) qator: `Belgilangan matnni öğiriş: Ctrl+Shift+Y` / `…: tugma band` / `…: öçiq`. **enum o'zgarmaydi** (`CMD_EXIT = 104`) |
| `show_rules` (`main.c:385-399`) | yangi xatboshi (§ Matnlar) |
| `k_consentText` (`main.c:422-442`) | W-021 bo'yicha yangi band |
| cleanup (`main.c:629-633`) | `SetEvent(g_quitEvent)` → `WaitForSingleObject(g_convThread, 1000)`; `UnregisterHotKey(g_wnd, HOTKEY_CONVERT)` |

### 3. `build.sh`
- **`-l` ro'yxati o'zgarmaydi** (`-lole32 -loleaut32 -luuid`, `build.sh:28`) — `-loleaut32` allaqachon bor.
- mingw qatoriga `src/seltext.c`; yangi test qatori (test_text'dan keyin):
  `gcc -Wall -Wextra -O2 -o build/test_seltext tests/test_seltext.c src/seltext.c src/engine.c && ./build/test_seltext ../shared/vectors/convert.tsv`

### 4. `tools/check_exe.sh` (W-019 tasdiqlansa)
- `ALLOW_DLLS` ga **faqat** `OLEAUT32.dll` qo'shiladi (`check_exe.sh:15`), izohda sabab: "BSTR tozalash (SysStringLen/SysFreeString), W-019".
  Boshqa hech narsa yumshatilmaydi. `SRC_RE` ga qo'shimcha: `SetValue|IAccessibleEditableText` (rad etilgan yo'llar kodga kirmasin);
  `EM_REPLACESEL` ≤ 1, faqat `src/main.c` (W-022 — Win11 Notepad; aylanib o'tish shakllari va `SendMessageTimeout` ≤ 1 ham darvozada).

### 5. Ish tartibi (worker, fail-closed — har qadam muvaffaqiyatsiz bo'lsa: to'xtash, o'qilgan narsa `sel_wipe`, xabar)
```
UI oqimi (conv_start, < 5 ms):  fg/pid → process_blocked (elevated, ExcludeApps) → ES_PASSWORD → g_inPassword → job
Worker:
 1. GetFocusedElement → CurrentProcessId == job.pid (aks holda M_CHANGED)
 2. fokus CurrentIsPassword → M_PASSWORD
 3. TextPattern: fokus elementida; yo'q bo'lsa ControlViewWalker bilan ota-elementlar ≤ 3 daraja, faqat shu pid ichida → yo'q: M_NOTEXT
 4. TextPattern elementi CurrentIsPassword → M_PASSWORD;  SupportedTextSelection == None → M_NOTEXT
 5. GetSelection: NULL yoki 0 ta yoki bitta BO'SH oraliq → 150 ms kutib 1 marta qayta (Chromium lazy AX) → hali ham → M_NOSEL / M_EXCEL
    > 1 ta → M_MULTI
    ── sel_decide(&facts) == SEL_GO bo'lgandagina keyingi qator; bungacha HECH QANDAY GetText yo'q ──
 6. range.GetText(SEL_READ_MAX + 1) → nusxa o'z buferimizga → bstr_wipe_free; uzunlik > SEL_READ_MAX → M_TOOLONG
 7. sel_plan → NOCHANGE → M_NOCHANGE (hech narsa yuborilmaydi, Ctrl+Z tarixi buzilmaydi); ETOOMANY/ESHAPE → xabar
 8. Modifikatorlar: Ctrl/Shift/Alt/LWin/RWin va tugma vk qo'yib yuborilguncha GetAsyncKeyState, 15 ms qadam, ≤ 2000 ms → M_MODS
    (soxta KEYUP yuborilmaydi)
 9. Qayta tekshiruv: GetForegroundWindow == job.fg, fokus elementi CompareElements bilan o'sha, tanlov qayta o'qilib aynan teng → aks holda M_CHANGED
10. Har segment uchun oraliq (YOZISHDAN OLDIN hammasi): tanlov kloni → boshga yig'ish → MoveEndpointByUnit(Character, off)
    → uzunlikka kengaytirish → GetText == src bo'lagi? Model A: UTF-16 ofset; mos kelmasa Model B: sel_cp_offset; ikkalasi ham
    mos kelmasa → segment "o'tkazildi" (skipped++)
11. Segmentlar OXIRIDAN boshiga: g_convCancel? → to'xta | range.Select() → GetSelection matni == kutilgan eski bo'lak (aks holda
    to'xta) → conv_send(dst bo'lagi) → TASDIQ: tanlov kursorga aylanib, kursordan oldingi dst_len birlik == yangi bo'lak bo'lguncha
    10 ms qadam bilan ≤ 1000 ms kutish (ilova WM_CHAR'ni hali ishlamagan bo'lsa keyingi Select noto'g'ri joyga tushmasin);
    kutish tugasa — to'xta (M_PARTIAL)
12. Hammasi: barcha buferlar sel_wipe, BSTR'lar bstr_wipe_free, COM Release; natija kodi → WM_CONV_DONE
```
To'xtash 11-qadamda bo'lsa — kod `SEL_M_PARTIAL` (done/total bilan): "Qisman … Ctrl+Z bilan qaytariş mumkin". Bekor qilish
(`g_convCancel`) — jismoniy tugma yoki sichqoncha: segmentlar orasida va har SEL_CHUNK bo'lakdan oldin tekshiriladi.

### 6. Matnlar (yangi alifbo; `sel_message`, UTF-8; `{hk}` — `sel_hotkey_format` natijasi, foydalanuvchi matni hech qachon emas)
| Kod | Matn |
|---|---|
| M_BLOCKED | `Bu oynada işlamaydi: administrator huquqidagi yoki istisno qilingan dastur.` |
| M_PASSWORD | `Parol maydonida işlamaydi.` |
| M_NOUIA | `Windows UI Automation javob bermadi — heç narsa özgartirilmadi.` |
| M_CHANGED | `Oyna yoki belgilangan matn özgardi — heç narsa özgartirilmadi.` |
| M_NOTEXT | `Bu dasturda belgilangan matnni öqib bölmadi — işlamaydi.` |
| M_NOSEL | `Matn belgilanmagan. Avval öğiriladigan matnni belgilang.` |
| M_EXCEL | `Excel: katakni F2 bilan tahrirlaş rejimiga ötkazing va matnni belgilang.` |
| M_MULTI | `Bir neçta joy belgilangan — bittasini belgilang.` |
| M_TOOLONG | `Juda uzun (65 536 belgidan köp). Kiçikroq qismni belgilang.` |
| M_TOOMANY | `Özgarişlar juda köp. Kiçikroq qismni belgilang.` |
| M_MODS | `Tugmalarni qöyib yuboring va qayta bosing.` |
| M_TIMEOUT | `Dastur javob bermadi — heç narsa özgartirilmadi.` |
| M_NOCHANGE | `Özgariş yöq: matn allaqaçon yangi alifboda.` |
| M_PARTIAL | `Qisman öğirildi (%u / %u joy). Ctrl+Z bilan qaytariş mumkin.` |
| M_HK_BUSY | `{hk} boşqa dastur tomonidan band. settings.ini dagi ConvertHotkey ni özgartiring.` |
| M_HK_BAD | `ConvertHotkey nötöğri — {hk} işlatilmoqda.` |
Balloon sarlavhasi: `Yangi alifbo`. Windows bildirishnoma tarixi balloon matnini saqlashi mumkin — shuning uchun matnda faqat
umumiy so'z va sonlar (QAT'IY 2).

`show_rules` ga qo'shimcha xatboshi: `{hk} — belgilangan matnni yangi alifboga öğiriş (kirill va eski lotin ham). Ctrl+Z — qaytariş. Parol maydonida va administrator oynasida işlamaydi.`

### 7. Tugma (W-020): `settings.ini` `[main] ConvertHotkey=Ctrl+Shift+Y`
**Parse qoidasi (`sel_hotkey_parse`):** `+` bilan ajratilgan tokenlar, bo'shliqlar kesiladi, registrga befarq; modifikatorlar `Ctrl`/`Control`,
`Shift`, `Alt`; oxirgi token — tugma: `A`–`Z`, `0`–`9`, `F1`–`F24`. Ruxsat etilgan modifikator to'plamlari: **Ctrl+Shift**, **Alt+Shift**,
**Ctrl+Alt+Shift**. Rad: `Win` (OS uchun [8]), `F12` (debugger [8]), faqat Ctrl / faqat Alt / faqat Shift (ilova tugmalari, oddiy yozish),
**Ctrl+Alt** (= AltGr, `main.c:303` ham shunday hisoblaydi; Ctrl+Alt+U bizniki), takroriy modifikator, noma'lum token, tugmasiz satr,
uzunlik > 63. `0`, `off`, `öçiq`, bo'sh satr → `SEL_HK_OFF` (funksiya o'chiq, RegisterHotKey yo'q). Kalit yo'q → standart.
`MOD_NOREPEAT` doim qo'shiladi.

**To'qnashuv (W-011) — foydalanuvchi tanlaydi (tavsiya birinchi):**
| # | Tugma | Asos | Xavf |
|---|---|---|---|
| **1 (tavsiya)** | **Ctrl+Shift+Y** | ROADMAP standarti; Chrome, Word, Excel, Telegram rasmiy ro'yxatlarida yo'q [38][39][40][28][29]; to'qnashuv faqat Edge kitob o'qish rejimidagi "reading bar" [36] (eski jadvallarda Collections [43], joriy sozlanadigan ro'yxatda yo'q [37]) | Dastur ishlab turganda Edge'ning shu tor funksiyasi Ctrl+Shift+Y bilan ochilmaydi (global tugma ustun — Q12 da tekshiriladi). Firefox'da yuklamalar oynasi bo'lishi mumkin — **TEKSHIRILMAGAN** (Q12) |
| 2 | **Ctrl+Alt+Shift+Y** | Brauzer/Office/Telegram jadvallarida uch modifikatorli kombinatsiyalar kam (manba bilan **TEKSHIRILMAGAN** — Q12) | 4 tugma — noqulay; AltGr+Shift+Y ba'zi joylashuvlarda belgi berishi mumkin (**TEKSHIRILMAGAN**) |
| 3 | **Alt+Shift+Y** | Qulay, Ctrl'siz | Alt+Shift — Windows'ning standart til almashtirish tugmasi; harf bilan birga ta'siri **TEKSHIRILMAGAN**; Word'da Alt+Shift+harf buyruqlari bor [39] (Y — tekshirilsin) |

Tanlangan standart `seltext.h` dagi `#define SEL_HK_DEFAULT "Ctrl+Shift+Y"` va `settings_save` yozadigan satrda — bitta joy. Band bo'lsa (1409) — balloon + menyuda
"tugma band" (jim ishlamay qolmaydi — W-011).

## Muqobillar va tanlov sababi
| Muqobil | Nega rad / qachon qayta ko'riladi |
|---|---|
| **Bufer** (Ctrl+C → o'girish → Ctrl+V) | Foydalanuvchi qarori 2026-10-29: hozir qilinmaydi, QAT'IY 2 o'zgarmaydi. Natija jadvali (Q-matritsa) "ishlamaydi" ustunini to'ldirgach, shu dalil bilan alohida W-qaror |
| **`ValuePattern.SetValue`** | Butun qiymatni almashtiradi, substring yo'q [4]; format va undo yo'qolishi; tanlov uchun yaroqsiz. Excel oddiy katak uchun "Variant B" (research §2) — keyinroq, alohida dizayn |
| **`EM_REPLACESEL(TRUE)`** — faqat Notepad | Afzallik: bitta undo amali [10], modifikator kutish shart emas, tez. Rad (MVP): (1) ikkinchi yozish yo'li — test matritsasi ikki baravar; (2) Win11 Notepad `RichEditD2DPT` jarayonlararo EM_ xabarini qabul qilishi, "o'zgartirilgan" belgisi va Markdown rejimi — **TEKSHIRILMAGAN** (research savol 5); (3) Notepad'da SendInput yo'li ham ishlaydi deb kutiladi. **2026-10-29 — qabul qilindi (W-022):** SendInput Notepad'da so'z chegarasida buziladi; `EM_REPLACESEL` ≤ 1, faqat `src/main.c`, faqat Win11 Notepad (RichEditD2DPT/RICHEDIT50W); jarayonlararo almashtirish haqiqiy sinovda aynan teng, har segment 1 undo |
| `EM_STOPGROUPTYPING` | Har `Select()` baribir typing guruhini uzadi [11] — foyda yo'q, jarayonlararo xabar qo'shimcha xavf |
| IAccessible2 `IAccessibleEditableText` | Tashqi IDL/proxy (reja qoidasi 8), faqat Chromium — rad |
| Shift+←/→ bilan tanlash | Word maydon kodlari, Telegram emoji, CRLF — ilovaga bog'liq; UIA `Select` + `GetText` tasdig'i ishonchliroq |
| Segment: butun tanlovni bitta yozish | Ichida CR/LF/TAB bo'lsa xavfli (Telegram'da Enter = yuborish, Excel'da Alt+Enter) — faqat qattiq belgisiz tanlovda shunday bo'ladi (bu algoritmning xususiy holi) |
| Segment: har so'z alohida | Ctrl+Z qadamlari = so'zlar soni, ko'p `Select` (sekin). Tanlandi: **qator-run** (1 qator = ≤ 1 segment), tinish chegaralari kesiladi |
| Tanlovsiz — joriy so'zni o'girish | Kutilmagan o'zgarish, Ctrl+Z chalkashligi — rad (xabar beriladi) |
| `focus_watcher` oqimiga qo'shish | Parol kuzatuvchisining 40/300 ms kutishlari bilan aralashadi; alohida worker — mustaqil, sodda |
| `GetAttributeValue` bilan aralash format tekshiruvi | VARIANT/`VariantClear` (yana OLEAUT32), MVP'da foydasi kichik — Word format natijasi Q-matritsada kuzatiladi |

## Xavflar
- **Maxfiylik (yangi o'qish nuqtasi):** tanlangan matn faqat tugma bosilganda, faqat parol/elevated/istisno tekshiruvlaridan keyin
  o'qiladi; o'z buferlarimiz va BSTR'lar `sel_wipe`/`SecureZeroMemory` bilan tozalanadi. **Nazoratdan tashqarida:** OLE BSTR keshi,
  UIACore va provayder ichidagi nusxalar, ilovaning o'zi (research savol 10) — siyosat matnida "dastur o'z xotirasini tozalaydi"
  deyiladi, "hech qayerda qolmaydi" deyilmaydi. Disk, log, bufer — yo'q (darvoza grep'i). Balloon'da foydalanuvchi matni yo'q.
  Rozilik va siyosat matni yangilanishi shart (W-021).
- **Noto'g'ri joyga yozish:** SendInput asinxron — keyingi `Select` WM_CHAR'lar ishlanishidan oldin bo'lsa matn buziladi →
  11-qadamdagi tasdiq-kutish; fokus o'zgarsa — bo'lak oralig'ida to'xtash; segment o'rtasida to'xtasa matn yarim almashgan bo'lishi
  mumkin (`M_PARTIAL` + Ctrl+Z). Jismoniy tugma/sichqoncha → bekor.
- **Barqarorlik:** UI oqimi (u LL hook'ni ham ishlatadi) faqat tez tekshiruvlar qiladi (< 5 ms); barcha UIA chaqiruvlari worker'da,
  timeout 1 s / 3 s (qiymatlar **TEKSHIRILMAGAN** → Q8). Osilgan ilova LL hook'ni (1000 ms chegara) to'smaydi. Bir vaqtda bitta ish (`g_convBusy`).
- **Ilova avto-almashtirishi:** Word AutoCorrect/smart quotes [41][42], Telegram instant replace [30] — yozilgan bo'lakda ishlaydi;
  natijada `'` bo'lsa (kirill `ъ`) Word uni `’` ga aylantirishi mumkin. Tinish chegaralari segmentdan chiqariladi (kamaytiradi,
  yo'q qilmaydi). Q-matritsada kuzatiladi; tuzatilmaydi (foydalanuvchi Ctrl+Z bilan).
- **UIA birligi:** `TextUnit_Character` UTF-16 yoki kod nuqta/grafema — ikki model + `GetText` tasdig'i; mos kelmasa o'sha segment
  o'tkaziladi (matn buzilmaydi, `M_PARTIAL`).
- **Ctrl+Z:** qadamlar ≈ o'zgargan qatorlar; ilovaga bog'liq (**TEKSHIRILMAGAN** → Q-matritsa ustuni).
- **Tugma:** global tugma ilova ichki tugmasini to'sadi (Edge reading bar); Ctrl+Shift — ba'zi tizimlarda til almashtirish (Q12).
- **IME / VK_PACKET:** IME yoqiq holatda **TEKSHIRILMAGAN** — Q-matritsa qo'shimcha qatori (ixtiyoriy).
- **D-011 paritet:** `engine.c/.h` o'zgarmaydi; o'girish = `engine_text16` = Android `Transliterator` (W-010/W-015). **Android qismiga
  ta'sir yo'q**, Android prompti kerak emas.
- **Store siyosati:** UIA'ni yordamchi texnologiya bo'lmagan maqsadda ishlatish va boshqa ilova matnini o'qish — ilova ichida (rozilik)
  va siyosatda oshkor qilinadi; Store sertifikatsiyasi talqini ❓ (STORE-READINESS'ga 6-bosqichda qator; "Notes for certification"
  da tushuntiriladi). MSIX ichida UIA o'qish/SendInput — Q-matritsa MSIX qatori (kamida Notepad).
- **Yangi import:** OLEAUT32.dll — tizim DLL'i, tarmoq emas, `-l` o'zgarmaydi, lekin allowlist o'zgaradi → QAT'IY 1 bo'yicha
  foydalanuvchi roziligi (W-019). Rad etilsa: BSTR'ni to'g'ri bo'shatib bo'lmaydi → 2-bosqich amalga oshmaydi (muqobili yo'q:
  `LoadLibrary` darvozada taqiqlangan; bo'shatmaslik — matn xotirada qoladi).

## QABUL MEZONLARI
**Avtomatik (Docker, `build.sh`, EXIT=0):**
1. `test_seltext: N/N o'tdi`, **N ≥ 80**; to'plam tarkibi — Test rejasidagi barcha guruhlar (har guruhda ≥ 1 test).
2. **Xossa testi:** `../shared/vectors/convert.tsv` dagi barcha `text` va `cyr` qatorlari (text 94 + cyr 145) va `test_text` fuzz korpusiga
   o'xshash 10 000 tasodifiy satr (urug' qotirilgan) uchun `sel_plan` ∈ {OK, NOCHANGE}; segmentlarni oxiridan qo'llash `src` ni aynan
   `dst` ga aylantiradi; hech bir yoziladigan bo'lakda qattiq belgi va surrogat yo'q; **kutilmagan `ESHAPE` = 0**; bo'sh-run `ESHAPE`
   (engine qatorni bo'sh natijaga aylantirsa, masalan yolg'iz `ь`) fail-closed — hech narsa yozilmaydi, alohida sanaladi va
   alohida xabar `SEL_M_SHAPE` (2-aylanish, dispetcher qabul qildi 2026-10-29).
3. Mavjud natijalar o'zgarmagan: test_engine 37/37 · consent `N/N` va consent_edge `N/N` (W-021 A bo'lsa ham son o'zgarmaydi — makro) ·
   vektorlar live 175 · test_vectors_bad 9/9 · test_text 101/101 · test_text_edge 37/37 · bench_text 22/22 < 200 ms · net_gate 8/8 · darvoza ×2.
4. `git diff --stat -- src/engine.c src/engine.h src/engine_uni.h` — bo'sh (D-011).
5. `build.sh` dagi `-l` aynan `-lole32 -loleaut32 -luuid`.
6. `objdump -p dist/YangiAlifbo.exe | grep "DLL Name"` = 1-bosqich ro'yxati **+ faqat OLEAUT32.dll** (W-019 tasdiqlansa; aks holda
   o'zgarishsiz va bosqich to'xtaydi); tarmoq DLL — 0; delay-import — 0.
7. `dist/YangiAlifbo.exe` ≤ **170 000 B** (hozir 148 480 B).
8. Grep (`src/`): `SysFreeString` — aynan 1 (`bstr_wipe_free` ichida); `SendInput` — aynan 2 (`send_action`, `conv_send`);
   `OpenClipboard|GetClipboardData|(^|[^A-Za-z])SetValue|OutputDebugString|ValuePattern` — 0 (`SetValue` qoidasi
   `RegSetValueExW` ni sanamaydi); `EM_REPLACESEL` — **aynan 1** (W-022, 2026-10-29: faqat `main.c` `conv_replace` — Win11 Notepad
   yo'li; darvoza 2-chaqiruv yoki boshqa faylni yopadi, `test_net_gate` G13/G14); `GetText` chaqiruvlari faqat
   `conv_worker` ichida va har biri `sel_decide` dan keyin (privacy-guard kod sharhi); `RegisterHotKey` qaytgan qiymati `HOTKEY_CONVERT` uchun tekshiriladi.
9. Xabarlar testi: har `sel_message(k)`, k < SEL_M__COUNT — yaroqli UTF-8, UTF-16 da ≤ 255 birlik (`{hk}`/`%u` eng uzun qiymat bilan),
   texnik tokenlar (`Ctrl+Shift+Y`, `ConvertHotkey`, `settings.ini`, `Excel`, `F2`, `Ctrl+Z`) olib tashlangach `engine_text8(msg) == msg`
   (eski alifbo qolmagan).
10. Tugma parse jadvali: ≥ 25 holat (OK: `Ctrl+Shift+Y`, ` ctrl + shift + y `, `CONTROL+SHIFT+Y`, `Alt+Shift+F9`, `Ctrl+Alt+Shift+Y`,
    `Ctrl+Shift+7`; OFF: `0`, `off`, `öçiq`, ``; BAD: `Win+Y`, `Ctrl+Shift+F12`, `Ctrl+Y`, `Shift+Y`, `Alt+Y`, `Ctrl+Alt+Y`, `Y`,
    `Ctrl+Shift`, `Ctrl+Ctrl+Y`, `Ctrl+Shift+YY`, `Ctrl+Shift+Ş`, `Ctrl++Y`, 64 belgili satr, `Ctrl+Shift+F25`); `format(parse(s))` kanonik.

**Qo'lda (Windows, natija jadvali — §Test rejasi shakli):**
11. **Q1** Notepad, Word, Edge, Chrome (textarea va contenteditable): C1–C3, C6, C7 — natija matni kutilganga **aynan teng**
    (kutilgan = `engine_text16` / Android "Aa"; har holat uchun matn Test rejasida); ishlamasa — "ishlamaydi + sabab" va matn o'zgarmagan.
12. **Q2** Telegram Desktop xabar maydoni va Excel tahrir rejimi: natija **✅ yoki "ishlamaydi + xabar"**; ikkala holatda ham xabar
    yuborilmagan (Telegram), katak qiymati buzilmagan (Excel) — jadvalda qayd.
13. **Q3** Excel oddiy katak → `M_EXCEL` xabari ≤ 1 s, katak o'zgarmagan.
14. **Q4** Parol maydoni (Edge login sahifasi `input type=password`, Win32 `ES_PASSWORD` dialog) → `M_PASSWORD`, maydon o'zgarmagan.
15. **Q5** Administrator Notepad → `M_BLOCKED`, matn o'zgarmagan.
16. **Q6** Tanlovsiz (har 6 ilovada) → `M_NOSEL`, ≤ 500 ms, hech qanday belgi yozilmagan.
17. **Q7** Tugma band (PowerShell `Add-Type` bilan RegisterHotKey qilgan skript ishlab turganda dastur ishga tushadi) → `M_HK_BUSY`
    balloon, menyuda "tugma band", Ctrl+Alt+U ishlaydi. `ConvertHotkey=Win+Y` → `M_HK_BAD`, standart ishlaydi. `ConvertHotkey=0` → menyuda "öçiq".
18. **Q8** Vaqt (sekundomer, tugmani qo'yib yuborishdan oxirgi belgigacha): 1 qator ≤ 100 belgi — ≤ 1 s; Notepad 10 KB / 100 qator —
    natija yoziladi va vaqt jadvalga (maqsad ≤ 10 s); 70 000 belgi → `M_TOOLONG` ≤ 2 s.
19. **Q9** Uzun konvertatsiya paytida boshqa oynani bosish → boshqa oynaga **0** belgi tushgan, `M_PARTIAL` yoki tugallangan.
20. **Q10** Konvertatsiyadan keyin jonli yozish ishlaydi (`shahar` → `şahar`), o'girilgan matn qayta o'girilmagan; Ctrl+Alt+U o'chiq
    holda ham tugma ishlaydi.
21. **Q11** Ctrl+Z: har ilovada C2 (1 qator) va C3 (3 qator, 2 tasi o'zgargan) dan keyin asl matnga qaytish uchun kerakli qadamlar
    soni jadvalga yoziladi; Notepad va Chrome'da C2 = 1 qadam kutiladi (bajarilmasa — EM_REPLACESEL qayta ko'riladi, W-018).
22. **Q12** Tanlangan tugma (W-020) Edge (kitob o'qish), Chrome, Word, Excel, Telegram, Notepad, Firefox (bo'lsa)'da dastur
    **o'chiq** holda bosiladi — ilovaning o'z amali bor/yo'q jadvalga; dastur yoqiq holda — faqat bizning amal.
23. **Q13** Rozilik (W-021 A tasdiqlansa): `Consent=1` bilan yangi exe → rozilik oynasi chiqadi, yangi band ko'rinadi; "Roziman" →
    `Consent=2`; rad → hook va tugma yo'q.

## Test rejasi
**Avtomatik — `tests/test_seltext.c` (`src/seltext.c` + `src/engine.c`, Docker):**
| Guruh | Holatlar |
|---|---|
| `sel_is_hard/soft` | CR LF TAB VT FF 0x00 0x1F 0x7F U+0085 U+2028 U+2029 U+FFFC D800 DBFF DC00 DFFF — qattiq; bo'shliq, U+00A0, U+2007, U+202F, U+3000 — yumshoq; harflar — hech biri |
| `sel_plan` asosiy | NOCHANGE (`şahar`, bo'sh satr, faqat raqam); 1 so'z (`shahar`); boshida/o'rtada/oxirida; `ё`/`ц` uzunlik o'sishi; 3 qator, o'rtasi o'zgarmagan → 2 segment; CRLF; TAB ichida; U+FFFC; emoji yonidagi so'z (`Салом😀дунё`); tinish chegarasi (`(shahar),` → segment faqat `shahar`); URL/email tegilmaydi; n = SEL_READ_MAX (OK) va +1 (ETOOLONG); 257 o'zgargan qator (ETOOMANY); typed > SEL_WRITE_MAX (ETOOMANY); src=NULL/n>0 (EARG) |
| Xossa | Mezon 2: convert.tsv `text`/`cyr` + 10 000 tasodifiy (lotin/kirill/apostrof turlari/bo'shliqlar/CR/LF/TAB/surrogat aralash) |
| `sel_cp_offset` | surrogatsiz = ofset; 1 va 3 juft oldida; yolg'iz surrogat = 1 |
| `sel_keys` | 2·len hodisa, down→up tartibi; qattiq/surrogat → 0; cap yetmasa → 0; len = 0 → 0 |
| `sel_wipe` | bufer nolga to'ladi (0 va 1 bayt, katta bufer) |
| `sel_hotkey_parse/format` | Mezon 10 jadvali |
| `sel_decide` | har fakt alohida yoqilganda kutilgan kod; bir nechtasi birga — tartib (blocked > password > nouia > changed > notext > nosel/excel > multi); hammasi nol + sel_count = 1 → SEL_GO; `is_excel` faqat nosel'da xabarni o'zgartiradi; har bayroqning 2^11 kombinatsiyasi: password bayroqlaridan biri 1 bo'lsa natija hech qachon SEL_GO emas |
| `sel_message` | Mezon 9 |
`build.sh` ga qator (§3); windows-tester natijani "N/N" bilan beradi; privacy-guard — Mezon 8 grep'lari va `conv_worker` tartibi sharhi.

**Qo'lda — Windows (avval Inspect.exe bilan har ilovada: fokus elementi, TextPattern, IsPassword, GetSelection — jadvalga):**
Holatlar: **C1** `shahar choy` · **C2** `Toshkent, o'zbek tili. Ўзбекистон` (1 qator) · **C3** 3 qator: `shahar` / `şahar` / `чой` ·
**C4** tanlovsiz · **C5** `şahar` (o'zgarishsiz) · **C6** `Салом 😀 дунё` · **C7** `oʻzbek g‘alla o`rik` · **C8** 10 KB (100 qator) va 70 000 belgi ·
**C9** parol maydoni · **C10** Ctrl+Z qadamlari (C2, C3) · **C11** Ctrl+Shift ni 3 s ushlab turish → `M_MODS` · **C12** jarayonda sichqoncha → bekor.
Ilovalar: Notepad (Win11), Word (M365), Edge (textarea, contenteditable — masalan pochta yozish oynasi, `input`), Chrome (xuddi shu),
Telegram Desktop (xabar maydoni), Excel (tahrir rejimi F2; oddiy katak), **MSIX** o'rnatilgan nusxa — Notepad C1/C3.
Qo'shimcha: admin Notepad (Q5), tugma band (Q7), Q12 to'qnashuv, Word AutoCorrect (gap boshida kichik harf + `ъ` li kirill so'z), Telegram `--` va `:)` li matn, IME yoqiq (ixtiyoriy).

**Natija jadvali shakli** (journal'ga, har ilova × holat bitta qator):
| Ilova (versiya) | Holat | Natija: TextPattern ✅ / qisman / ishlamaydi | Sabab yoki xabar kodi | Matn kutilganga teng (ha/yo'q) | Ctrl+Z qadamlari | Vaqt (s) | Izoh (AutoCorrect, format) |
|---|---|---|---|---|---|---|---|

### TEKSHIRILMAGAN → yopilishi
| Research savoli | Qanday yopiladi |
|---|---|
| 1. TextPattern Notepad/Word/Telegram/Excel'da | Inspect + Q1/Q2 qatorlari; runtime: `M_NOTEXT` |
| 2. Chromium lazy AX, bo'sh birinchi tanlov | runtime: 150 ms dan keyin 1 qayta urinish; Q6 va Q1 (Edge/Chrome birinchi bosish) |
| 3. Character birligi, `Select` Qt/Excel'da | runtime: ikki model + `GetText` tasdig'i, mos kelmasa segment o'tkaziladi; C6 (emoji oldidagi so'z) |
| 4. Ctrl+Z qadamlari | Q11 ustuni |
| 5. EM_REPLACESEL Notepad'da | W-022: ≤ 1, faqat `src/main.c` — Win11 Notepad yo'li (`conv_replace`); jarayonlararo sinov 2026-10-29 aynan teng; to'liq oqim — TESTING Q18 |
| 6. Surrogat VK_PACKET, IME | surrogat hech qachon yozilmaydi (sel_keys testi); IME — ixtiyoriy qator |
| 7. Global tugma ilova tugmasini to'sishi | Q12 |
| 8. WM_CHAR tezligi, 64K/8K | Q8; konstantalar faqat o'lchovdan keyin o'zgaradi |
| 9. Timeout 1 s/3 s | Q8 + osilgan ilova sinovi (ixtiyoriy: Word modal dialog ochiq holda) → `M_NOUIA`/`M_TIMEOUT` ≤ 4 s |
| 10. BSTR keshi, UIACore nusxalari | nazoratdan tashqarida — siyosat matnida halol aytiladi (W-021) |
| 11. Excel `cellFormula`, ValuePattern | MVP'da kerak emas (oddiy katak → xabar) |
| 12. Rozilik matni qamraydimi | Yo'q — W-021 |

## Rozilik va siyosat (W-021 — FOYDALANUVCHI QARORI KERAK)
**Hozirgi matn yangi o'qish nuqtasini qamramaydi:** rozilik faqat "tugmalarni köradi … faqat harf almaştiriş uçun" (`main.c:426-428`);
siyosat esa aniq "Maydon içidagi matn öqilmaydi" deydi (`site/privacy/index.md:77-78`) — 2-bosqichdan keyin bu **yolg'on** bo'ladi.
`consent.h:9` qoidasi: "matn MA'NOSI kengaysa (yangi ma'lumot …) +1".

**Rozilik oynasiga yangi band** (`k_consentText`, "Diskka faqat…" bandidan keyin):
```
•  Belgilangan matnni öğiriş (Ctrl+Shift+Y): faqat şu tugmani bosganingizda dastur siz belgilagan matnni öqiydi, yangi alifboga öğirib, öşa joyga qayta yozadi. Matn faqat xotirada turadi va işdan keyin öçiriladi; saqlanmaydi va heç qayerga yuborilmaydi. Parol maydonlarida va administrator oynalarida işlamaydi.
```
"Boşqariş" qatori: `Boşqariş: Ctrl+Alt+U — yoqiş / öçiriş, Ctrl+Shift+Y — belgilangan matnni öğiriş. …`
(Tugma o'zgartirilgan bo'lsa ham matn standartni aytadi — rozilik oynasi sozlamadan oldin chiqadi.)

**Variantlar:**
- **A (tavsiya):** `CONSENT_VERSION` 1 → **2** (`consent.h:9` va `setup.nsi:19` birga). Mavjud foydalanuvchilar yangilanishdan keyin oynani
  bir marta qayta ko'radi. Halol: yangi turdagi ma'lumot (maydon matni) o'qiladi.
- B: versiya 1 qoladi, matn faqat yangi foydalanuvchilarga; eskilarga birinchi ishga tushishda bitta balloon. Kamroq bezovta qiladi,
  lekin mavjud rozilik yangi o'qishni qamramaydi.

**Siyosat (`site/privacy/index.md` va `en.md`, versiya 1.1, sana):**
- 5-bo'lim, "faqat şuni söraydi. Maydon içidagi matn öqilmaydi." → `… faqat şuni söraydi. Bu tekşiruvda maydon içidagi matn öqilmaydi.`
- Yangi **2a-bo'lim "Belgilangan matnni öğiriş"**:
  ```
  Siz matnni belgilab Ctrl+Shift+Y (yoki sozlamada tanlagan tugmani) bosganingizda — faqat şunda — dastur Windows UI Automation orqali
  faqat belgilangan matnni öqiydi, uni kompyuterning özida yangi alifboga öğiradi va özgargan sözlarni klaviatura orqali qayta yozadi.
  - Öqiş va yoziş faqat şu bosiş uçun; matn diskka yozilmaydi, log qilinmaydi, almaşuv buferi (clipboard) işlatilmaydi, heç qayerga yuborilmaydi.
  - Dastur öz xotirasidagi nusxalarni iş tugaşi bilan öçiradi. Windows va siz işlatayotgan dastur özlarining içki xotirasida matnni qisqa vaqt
    saqlaşi mumkin — bu bizning nazoratimizda emas.
  - Öqişdan oldin tekşiriladi: parol maydoni, administrator huquqidagi oyna yoki istisno qilingan dastur bölsa — matn öqilmaydi.
  - Bildirişnomalarda siz yozgan matn körsatilmaydi.
  ```
- 3-bo'lim jadvaliga: `ConvertHotkey` — "Belgilangan matnni öğiriş tugmasi (masalan `Ctrl+Shift+Y`; `0` — öçiq)"; rozilik qatori — "versiya raqami".
- `README.md` va `show_rules` — §6. Nashr (public repo) — mavjud to'xtash nuqtasi (W-005), bu bosqichda emas.

## Developer uchun chegaralar
- `src/engine.c`, `src/engine.h`, `src/engine_uni.h`, `shared/` — **tegilmaydi** (D-011, W-009). Android qismi — tegilmaydi.
- `kb_proc`/`ms_proc` — faqat §2 dagi bitta-ikki qatorli `g_convCancel` qo'shimchasi; `focus_watcher`, `uia_check`, `process_blocked`,
  `win32_password_focused`, `send_action` ichki mantiqi o'zgarmaydi (ular "Kiritish ishonchliligi" topshirig'iga tegishli).
- `CMD_*` enum tartibi buzilmaydi (`CMD_EXIT = 104`); menyu qatori id 0, MF_GRAYED.
- `-l` qo'shilmaydi. `check_exe.sh` da faqat W-019 dagi `OLEAUT32.dll` va `SRC_RE` kengaytmasi — **W-019 tasdig'isiz allowlistga tegilmaydi**
  (tasdiq bo'lmasa — to'xta va ayt). `LoadLibrary`/`GetProcAddress`, bufer API, `ShellExecute`, `ValuePattern`/`SetValue` — yo'q;
  `EM_REPLACESEL` — faqat W-022 (Win11 Notepad, bitta chaqiruv `main.c` da).
- Foydalanuvchi matni hech qachon: balloon/menyu/xabar, fayl, `settings.ini`, `OutputDebugString`ga tushmaydi; har chiqish yo'lida `sel_wipe`.
- `GetText` faqat `sel_decide(...) == SEL_GO` dan keyin. Worker `g_engine` ga tegmaydi (faqat UI oqimi, `WM_CONV_DONE`).
- `CONSENT_VERSION` va rozilik/siyosat matnlari — faqat W-021 tasdig'idan keyin va tanlangan variant bo'yicha (A: `consent.h` + `setup.nsi` birga).
- Konstantalar (`SEL_*_MAX`, timeout'lar) — faqat Q8 o'lchovi asosida, journal izohi bilan.
- 2-bosqich oxirida **TO'XTA** — 3-bosqich bilan birlashtirilmaydi; bufer yo'li qo'shilmaydi.
