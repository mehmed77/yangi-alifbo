# ARCHITECTURE — Windows qismi
2026-10-29 (2-bosqich) · Bog'liq: [[STATE]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[TESTING]] · [[design/bosqich-0]] · [[design/bosqich-2]]

> Har da'vo `fayl:qator` bilan (2026-10-29 holati, 2-bosqich kodi). Kod o'zgarsa — shu fayl ham.

## 1. Ishga tushish sxemasi
```
wWinMain (main.c:1094)
 ├─ mutex "Local\YangiAlifbo.SingleInstance" (1099) — ikkinchi nusxa birinchisiga CMD_RULES yuboradi va chiqadi (1100-1104)
 ├─ engine_init, settings_path → settings_load (1106-1108) — %APPDATA%\YangiAlifbo\settings.ini (+ ConvertHotkey parse, 104-115)
 ├─ ikonkalar, yashirin oyna YangiAlifboWnd (1113-1126) — installer CMD_EXIT shu oynaga keladi
 ├─ rozilik: consent_plan(stored, …) (1128-1129, consent.c:4) → kerak bo'lsa consent_ask → IDD_CONSENT (987-997)
 │    rad/yopildi → hech narsa ishga tushmaydi, kerak bo'lsa Run o'chadi (1130-1137); CONSENT_VERSION 2 (W-021) —
 │    1.0.0 dagi Consent=1 bilan oyna bir marta qayta chiqadi
 └─ "Roziman" (g_consented = 1, 1138) → app_start (1069-1092):
      UIA oqimi focus_watcher (1073) · conv_worker oqimi + g_convJob (1074-1075) · hooks_install — WH_KEYBOARD_LL +
      WH_MOUSE_LL (1077, 383) · qayta hook taymeri 5 daq. (1078) · Ctrl+Alt+U (1079) · tray (1081) ·
      conv_register — ConvertHotkey (1091, 475; natija tekshiriladi)
```
`hooks_install` rozilik yagona himoya nuqtasi: `if (!g_consented) return;` (`main.c:385`); timer va uyg'onish
(`WM_POWERBROADCAST`) ham shu orqali o'tadi (`main.c:1029-1035`). Belgilangan matn tugmasi faqat `app_start` da (rozilikdan keyin)
ro'yxatga olinadi va `WM_HOTKEY` da yana `g_consented` tekshiriladi (`1023`).

## 2. Tugma yo'li (`kb_proc`, `main.c:326-370`)
1. O'zimiz yuborgan (`INJECT_MAGIC`) va boshqa injected tugmalar — o'tkaziladi (`330-331`).
2. Keyup: yutilgan tugmaning keyup'i ham yutiladi (`g_swallowUpVk`, `334-337`).
3. Belgilangan matn o'girilayotgan bo'lsa (`g_convBusy`) modifikator bo'lmagan jismoniy tugma — bekor (`g_convCancel`, `338`).
4. O'chiq yoki modifikator — o'tkaziladi (`339`). `check_foreground` (`341`, `208-218`): oyna almashsa `engine_reset`,
   `process_blocked` (`159-206`) — istisno ro'yxati (`ExcludeApps`) va elevated oyna (`TokenElevation`).
5. Bloklangan oyna, Win/Alt/Ctrl (AltGr'dan tashqari), navigatsiya tugmasi yoki **parol maydoni**
   (`g_inPassword` — UIA, yoki `ES_PASSWORD`, `349-350`) → `engine_reset` + o'tkazish (`351-352`).
6. ⌫ → `engine_backspace` (`357`); boshqa tugma → `key_to_char` (`ToUnicodeEx`, joriy klaviatura tili, `286-301`) →
   `engine_char` (`359-361`).
7. `a.consume` → `send_action` (⌫ + `KEYEVENTF_UNICODE`, `INJECT_MAGIC`, `269-283`), asl tugma yutiladi
   (`364-367`). **Ma'lum xavf:** `send_action` dagi in'yeksiya natijasi tekshirilmaydi (`282`) — STATE "Ma'lum muammolar".
8. Sichqoncha bosilishi → `engine_reset`, oynani qayta tekshirish va (o'girish ketayotgan bo'lsa) bekor (`ms_proc`, `372-381`).

## 3. UIA oqimi (parol maydoni)
`focus_watcher` (`main.c:245-266`) — alohida MTA oqim, o'z `CoCreateInstance(CUIAutomation)` (`250`). Fokus signali
(`g_focusEvent`: oyna almashishi, Tab/Enter, sichqoncha) → 40 ms (`255`) → `uia_check` → yana 300 ms kutib qayta tekshirish
(`258-261`). Natija — faqat `IsPassword` (`239`), `InterlockedExchange(&g_inPassword)` (`242`). Hook UIA'ni kutmaydi
(LL hook vaqt chegarasi) — shuning uchun parol kechikib aniqlanishi mumkin (STATE, O'RTA).

## 3a. Belgilangan matnni o'girish (2-bosqich, W-018 – W-021)
```
Ctrl+Shift+Y (RegisterHotKey HOTKEY_CONVERT, MOD_NOREPEAT) → WM_HOTKEY (1023) → conv_start (UI oqimi, 502-525, < 5 ms):
   g_convBusy (bitta ish) · engine_reset · fg/pid → process_blocked · ES_PASSWORD · g_inPassword → sel_decide
   to'siq bo'lsa — darhol balloon; aks holda g_job → SetEvent(g_convJob)
conv_worker (MTA oqim, 858-875; o'z IUIAutomation: CUIAutomation8 + timeout 1 s / 3 s, bo'lmasa CUIAutomation, 846-856)
 └─ conv_run (772-843):
     1–4 conv_find (590-628): fokus elementi pid == job.pid · IsPassword · TextPattern (fokus yoki ≤ 3 ota, shu pid) ·
         TextPattern elementi IsPassword · SupportedTextSelection ≠ None
     5   conv_selection (651-658): 1 ta bo'sh bo'lmagan tanlov; bo'sh — 150 ms keyin 1 marta qayta
         ── sel_decide == SEL_GO bo'lmaguncha o'qish yo'q ──
     6   conv_read (550-564): yagona o'qish nuqtasi, ichida yana sel_decide; ≤ 65 536 + 1; BSTR → o'z bufer → bstr_wipe_free
     7   sel_plan (seltext.c): engine_text16 → qattiq belgilar bo'yicha run → token farqi → qator-run segment
     8   conv_wait_keys (661-670): Ctrl/Shift/Alt/Win va tugma qo'yib yuborilguncha (≤ 2 s)
     9   conv_recheck (673-687): oyna, CompareElements, tanlov matni aynan teng
    10   conv_seg_range (709-720): har segment uchun oraliq — Model A (UTF-16) / B (kod nuqta) + matn tasdig'i, YOZISHDAN OLDIN
    11   oxiridan boshiga: Select → tanlov == eski bo'lak → conv_send (723-745; ≤ 256 birlik bo'laklar, fg/bekor, natija soni) →
         conv_confirm (748-769; kursordan oldingi bo'lak == yangi, ≤ 1 s)
    12   tozalash: oraliqlar, sel_plan_free (sel_wipe), o'qilgan matn (sel_wipe), COM Release
   → PostMessage WM_CONV_DONE (1025-1027): engine_reset; xato bo'lsa balloon (sel_message, foydalanuvchi matnisiz)
```
- **Sof qism** `src/seltext.c/.h` (windows.h'siz, `tests/test_seltext.c`): `sel_is_hard/soft`, `sel_plan` (segmentlar),
  `sel_keys` (INPUT'siz hodisalar), `sel_cp_offset`, `sel_hotkey_parse/format`, `sel_decide` (to'siqlar tartibi),
  `sel_message`/`sel_message_fill` (UTF-8, `{hk}`, `%u`), `sel_wipe` (volatile).
- **Qattiq belgi** (CR, LF, TAB, < 0x20, 0x7F, U+0085/2028/2029/FFFC, surrogat) hech qachon yozilmaydi; segment = run ichida
  birinchi..oxirgi o'zgargan token (tinish chegaralari kesiladi). Butun run bo'sh natijaga aylansa (yolg'iz `ь`) — `SEL_ESHAPE`,
  hech narsa yozilmaydi (`M_TOOMANY` xabari).
- **Bekor:** jismoniy tugma (`kb_proc:338`) yoki sichqoncha (`ms_proc:378`) → `g_convCancel`; segmentlar orasida va har
  256 birlikdan oldin tekshiriladi → `M_PARTIAL` (done/total).
- **BSTR:** `SysFreeString` faqat `bstr_wipe_free` da (`447-450`, avval `SecureZeroMemory`) — OLEAUT32 importi shu (W-019).
- **Menyu:** kulrang qator "Belgilangan matnni öğiriş: <tugma> / tugma band / öçiq" (`show_menu`, id 0, `CMD_*` o'zgarmagan).

## 4. Yadro `engine.c` va paritet zanjiri
- `Engine` (`engine.h:13-19`): `hist[64]` — faqat xotirada, kursordan oldingi foydalanuvchi yozgan belgilar; 64 ga
  yetsa oxirgi 32 qoladi (`engine.c:37-40`). Diskka hech qachon yozilmaydi.
- Juftlik qoidasi `combine` (`engine.c:16-31`): 1-belgi `s c o g` (registr 1-belgidan), 2-belgi `h H` yoki 6 apostrof
  (`is_apostrophe`, `3-11`). Natija harfi qayta juftlashmaydi (`engine.c:80-81`).
- ⌫ bilan bekor (`engine_backspace`, `90-109`, `backspace_undo` sozlamasi); `engine_reset` — kursor/fokus o'zgardi (`54-58`).
- Butun matn: `engine_convert_text` (`111-124`) — reset/⌫'siz ketma-ketlikda `engine_char` bilan bir xil natija.

```
Android (manba, faqat o'qiladi)                 Windows
Engine.java ──────── D-011 (qo'lda bir xil) ─── src/engine.c
Engine.java + Transliterator.java
      │  windows/tools/vectors/gen.sh write (W-013; vaqtinchalik papkada javac)
      │  windows/tools/vectors/gen.sh tables (W-016; JDK 21 Character + CYR/LAT/VOWELS reflection) ──► src/engine_uni.h
      ▼                                                        (ENGINE_UNI_*_SHA = "# android:" qatori)
shared/vectors/convert.tsv  (egasi Windows, W-009; "# android:" SHA qatori)
      ├──► windows/tests/test_vectors.c   live/keys + text/cyr (engine_text16 va engine_text8), SHA bog'lanishi
      └──► tests/VectorsTest.java (Android sessiyasi, prompt docs/android-prompts/0.md, 1.md) live/text/cyr
```
Kirill → yangi va eski lotin → yangi qoidalarining manbasi — Android `Transliterator.java` (W-010): farq topilsa
Windows tuzatmaydi, foydalanuvchiga aytadi (`note` dagi `FARQ(qo'lda: …)`).

**Butun matn yadrosi (1-bosqich, W-015):** `engine_text16` (UTF-16 birlik = WCHAR = Java `char`) = `Transliterator.convert(s,
flags & ENGINE_TUTUQ)`; Win32 uslubi (doim kerakli uzunlik, `cap` dan ortiq yozilmaydi, `ENGINE_TEXT16_MAX(n) = 2n`).
UTF-8: `engine_utf8_to16` / `engine_utf16_to8` (qat'iy yoki U+FFFD "maximal subpart"), o'ram `engine_text8` (ichida 2 malloc,
oxirida free). NFC yo'q. Hammasi `engine.c` 125-qatordan keyin (1–124 o'zgarmagan); jadval ma'lumoti — generatsiya qilingan
`engine_uni.h` (ikki bosqichli props jadvali B=32, 217 blok, 8 992 B; `lt` 44 juft). `main.c` 2-bosqichdan `seltext.c` → `sel_plan` orqali chaqiradi (3a).

| C (`engine.c`, static) | Java (faqat o'qiladi) | Eslatma |
|---|---|---|
| `is_apostrophe`, `combine` | `Engine.isApostrophe`, `Engine.combine` | D-011; **manba** juftiga (`сh` → `sh`) |
| `engine_text16` | `Transliterator.convert(CharSequence, boolean)` (43–66) | bitta o'tish, O(n) |
| `tr_technical` | `technical` (69–72) | `@` · `://` · boshida `[wW][wW][wW].` (`toLowerCase(ROOT)`siz — generator isboti) |
| `tr_cyrillic` | `cyrillic` (75–87) | `prev`/`next` — manba belgilari; `сҳ` → `s'h` |
| `tr_letter` | `letter` (93–104) | 3 shakl (kichik · Bosh · KATTA) — `engine_uni.h` |
| `tr_between_letters` | `betweenLetters` (121–124) | chiqishning oxirgi birligi (`Out.last/have`) |
| `tr_word_start`, `tr_is_vowel` | `wordStart` (246), `isVowel` (248) | `prev == 0` — matn boshi |
| `uni_props`, `uni_lower_t` | `Character.isLetter/isUpperCase/isLowerCase/isWhitespace/toLowerCase(char)` | JDK 21, 65 536 birlik xeshi |
| — | `toCyrillic`, `toOldLatin`, `fixMixed`, `typed` | ko'chirilmagan (1-bosqich doirasidan tashqari) |

## 5. `settings.ini` va saqlanmaydigan narsalar
`%APPDATA%\YangiAlifbo\settings.ini` (`settings_path`, `main.c:86-93`), bo'lim `[main]`:

| Kalit | Kim yozadi | Ma'nosi |
|---|---|---|
| `Enabled` | `settings_save` (`119`) | yoqiq/öçiq |
| `BackspaceUndo` | `settings_save` (`120`) | ⌫ bilan bekor qilish |
| `PasswordGuard` | `settings_save` (`121`) | parol maydonida öçiş |
| `ExcludeApps` | faqat bo'sh bo'lsa (`122-124`); standart `mstsc.exe;vmconnect.exe` (`100`) | istisno jarayonlar |
| `ConvertHotkey` | faqat kalit yo'q bo'lsa standart `Ctrl+Shift+Y` (`126-128`, `SEL_HK_DEFAULT`); o'qish `settings_load` (`104-115`) | belgilangan matn tugmasi (W-020); `0`/`off`/`öçiq`/bo'sh — öçiq |
| `FirstRunDone` | `app_start` (`1083`) | birinchi ishga tushish maslahati |
| `Consent` | `consent_store` (`1004`), `consent_revoke` o'chiradi (`1009`), installer `/CONSENT=1` (`setup.nsi:101`) | rozilik versiyasi (`CONSENT_VERSION` 2, W-021) |

**Saqlanmaydi:** yozilgan matn, `hist[]`, belgilangan matn (3a — faqat xotirada, ish oxirida tozalanadi), oyna/ilova nomlari,
vaqt; log, `OutputDebugString`, bufer yo'q (QAT'IY 2).
Registr: faqat `HKCU\…\Run\YangiAlifbo` (`autostart_set`, `main.c:143-156`; installer `setup.nsi:106`).

## 6. Tarqatish
- **NSIS** (`installer/setup.nsi`): per-user `$LOCALAPPDATA\Programs\YangiAlifbo` (`25`), faqat `dist/YangiAlifbo.exe`
  (`82`), `/S` jim, `/S /CONSENT=1` (`67`, `98-101`), HKCU\Run `/autostart` (`106`).
- **MSIX** (prototip, `packaging/msix/`): loose-file registratsiya (`msix-dev.ps1`), `windows.startupTask`; M0–M9 ✅
  ([[design/msix-prototype]]). `settings.ini` paketda ham real `%APPDATA%` ga yoziladi (M8) — uninstall'dan keyin qoladi.

## 7. Maxfiylik chegaralari va ularni kafolatlovchi tekshiruvlar
| Chegara | Kafolat |
|---|---|
| Tarmoq DLL import qilinmaydi; yangi DLL faqat rozilik bilan | `tools/check_exe.sh` — denylist + allowlist (7 DLL: + `OLEAUT32` W-019), har `build.sh` da (W-014) |
| Delay-load / `LoadLibrary` / URL satri yo'q | `check_exe.sh` — Delay Import Directory = 0, `strings` (ASCII + UTF-16LE), manba grep |
| Bufer, log, jarayon ishga tushirish yo'q | `check_exe.sh --src src` — `OpenClipboard`, `OutputDebugString`, `ShellExecute`, `CreateProcess`… = 0 |
| Rad etilgan yozish yo'llari (W-019, W-022) | manba grep: `(^\|[^A-Za-z])SetValue`, `IAccessibleEditableText`, `WM_SETTEXT`, `EM_SETTEXTEX`, `WM_PASTE`, `EM_##`, xabar chaqiruvida `0xC2`/`194` = 0 (`RegSetValueExW` tushmaydi — G12); `EM_REPLACESEL` ≤ 1 va `SendMessageTimeout` ≤ 1, faqat `src/main.c` (W-022, Win11 Notepad yo'li — G13–G18) |
| COM faqat UIA | manba grep: `CoCreateInstance` faqat `MY_CLSID_CUIAutomation` / `…8` qatorlarida (`main.c:250`, `849`, `855`) |
| Belgilangan matn faqat tekshiruvdan keyin | yagona o'qish `conv_read` (`main.c:550`) ichida `sel_decide(f) != SEL_GO` → rad; `test_seltext` 2^11 bayroq; privacy-guard sharhi |
| ASLR/DEP | link `-Wl,--dynamicbase,--nxcompat,--high-entropy-va`; `DllCharacteristics` tekshiruvi |
| Darvozaning o'zi ishlaydi | `tests/test_net_gate.sh` G1–G12 (sun'iy exe'lar faqat `build/net_probe/`) |
| Rozilik, parol himoyasi, elevated | `test_consent*`, qo'lda sinovlar ([[TESTING]]); privacy-guard agenti |

## 8. Kelajak bo'g'inlari ([[ROADMAP-WINDOWS]])
- **1 — matn yadrosi:** `Transliterator` qoidalari C'da; `text`/`cyr` vektorlari test_vectors'da tekshiriladigan bo'ladi.
- **2 — TextPattern** ✅ (kod, 2026-10-29; qo'lda Q1–Q13 kutilmoqda): belgilangan matn — 3a. Jonli rejimda maydon matni
  o'qilmaydi (URL/email himoyasi — keyingi bosqich).
- **3 — hujjat konvertori:** alohida exe, `engine_convert_text`/1-bosqich yadrosi, CRLF matnlar (`\r` vektorlari).
- **7 — TSF:** matn xizmati (InputScope bilan maydon turi), hook o'rniga.
