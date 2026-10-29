# ARCHITECTURE — Windows qismi
2026-10-28 (0-bosqich) · Bog'liq: [[STATE]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[TESTING]] · [[design/bosqich-0]]

> Har da'vo `fayl:qator` bilan (2026-10-28 holati). Kod o'zgarsa — shu fayl ham.

## 1. Ishga tushish sxemasi
```
wWinMain (main.c:574)
 ├─ mutex "Local\YangiAlifbo.SingleInstance" (579) — ikkinchi nusxa birinchisiga CMD_RULES yuboradi va chiqadi (580-584)
 ├─ engine_init, settings_path → settings_load (586-588) — %APPDATA%\YangiAlifbo\settings.ini
 ├─ ikonkalar, yashirin oyna YangiAlifboWnd (593-606) — installer CMD_EXIT shu oynaga keladi
 ├─ rozilik: consent_plan(stored, …) (608-609, consent.c:4) → kerak bo'lsa consent_ask → IDD_CONSENT (476-486)
 │    rad/yopildi → hech narsa ishga tushmaydi, kerak bo'lsa Run o'chadi (610-617)
 └─ "Roziman" (g_consented = 1, 618) → app_start (552-572):
      UIA oqimi focus_watcher (556) · hooks_install — WH_KEYBOARD_LL + WH_MOUSE_LL (558, 341) ·
      qayta hook taymeri 5 daq. (559) · Ctrl+Alt+U (560) · tray (562)
```
`hooks_install` rozilik yagona himoya nuqtasi: `if (!g_consented) return;` (`main.c:343`); timer va uyg'onish
(`WM_POWERBROADCAST`) ham shu orqali o'tadi (`main.c:512-518`).

## 2. Tugma yo'li (`kb_proc`, `main.c:286-329`)
1. O'zimiz yuborgan (`INJECT_MAGIC`) va boshqa injected tugmalar — o'tkaziladi (`290-291`).
2. Keyup: yutilgan tugmaning keyup'i ham yutiladi (`g_swallowUpVk`, `294-297`).
3. O'chiq yoki modifikator — o'tkaziladi (`298`). `check_foreground` (`300`, `168-178`): oyna almashsa `engine_reset`,
   `process_blocked` (`119-166`) — istisno ro'yxati (`ExcludeApps`) va elevated oyna (`TokenElevation`).
4. Bloklangan oyna, Win/Alt/Ctrl (AltGr'dan tashqari), navigatsiya tugmasi yoki **parol maydoni**
   (`g_inPassword` — UIA, yoki `ES_PASSWORD`, `308-309`) → `engine_reset` + o'tkazish (`310-311`).
5. ⌫ → `engine_backspace` (`316`); boshqa tugma → `key_to_char` (`ToUnicodeEx`, joriy klaviatura tili, `246-261`) →
   `engine_char` (`318-320`).
6. `a.consume` → `send_action` (`SendInput`, ⌫ + `KEYEVENTF_UNICODE`, `INJECT_MAGIC`, `229-243`), asl tugma yutiladi
   (`323-326`). **Ma'lum xavf:** `SendInput` qaytgan qiymati tekshirilmaydi (`242`) — STATE "Ma'lum muammolar".
7. Sichqoncha bosilishi → `engine_reset` va oynani qayta tekshirish (`ms_proc`, `331-339`).

## 3. UIA oqimi (parol maydoni)
`focus_watcher` (`main.c:205-226`) — alohida MTA oqim, yagona `CoCreateInstance(CUIAutomation)` (`210`). Fokus signali
(`g_focusEvent`: oyna almashishi, Tab/Enter, sichqoncha) → 40 ms (`215`) → `uia_check` → yana 300 ms kutib qayta tekshirish
(`218-221`). Natija — faqat `IsPassword` (`199`), `InterlockedExchange(&g_inPassword)` (`202`). Hook UIA'ni kutmaydi
(LL hook vaqt chegarasi) — shuning uchun parol kechikib aniqlanishi mumkin (STATE, O'RTA).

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
`engine_uni.h` (ikki bosqichli props jadvali B=32, 217 blok, 8 992 B; `lt` 44 juft). `main.c` hali chaqirmaydi (2-bosqich).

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
`%APPDATA%\YangiAlifbo\settings.ini` (`settings_path`, `main.c:62-69`), bo'lim `[main]`:

| Kalit | Kim yozadi | Ma'nosi |
|---|---|---|
| `Enabled` | `settings_save` (`83`) | yoqiq/öçiq |
| `BackspaceUndo` | `settings_save` (`84`) | ⌫ bilan bekor qilish |
| `PasswordGuard` | `settings_save` (`85`) | parol maydonida öçiş |
| `ExcludeApps` | faqat bo'sh bo'lsa (`86-88`); standart `mstsc.exe;vmconnect.exe` (`75`) | istisno jarayonlar |
| `FirstRunDone` | `app_start` (`564`) | birinchi ishga tushish maslahati |
| `Consent` | `consent_store` (`493`), `consent_revoke` o'chiradi (`498`), installer `/CONSENT=1` (`setup.nsi:101`) | rozilik versiyasi |

**Saqlanmaydi:** yozilgan matn, `hist[]`, oyna/ilova nomlari, vaqt; log, `OutputDebugString`, bufer yo'q (QAT'IY 2).
Registr: faqat `HKCU\…\Run\YangiAlifbo` (`autostart_set`, `main.c:103-116`; installer `setup.nsi:106`).

## 6. Tarqatish
- **NSIS** (`installer/setup.nsi`): per-user `$LOCALAPPDATA\Programs\YangiAlifbo` (`25`), faqat `dist/YangiAlifbo.exe`
  (`82`), `/S` jim, `/S /CONSENT=1` (`67`, `98-101`), HKCU\Run `/autostart` (`106`).
- **MSIX** (prototip, `packaging/msix/`): loose-file registratsiya (`msix-dev.ps1`), `windows.startupTask`; M0–M9 ✅
  ([[design/msix-prototype]]). `settings.ini` paketda ham real `%APPDATA%` ga yoziladi (M8) — uninstall'dan keyin qoladi.

## 7. Maxfiylik chegaralari va ularni kafolatlovchi tekshiruvlar
| Chegara | Kafolat |
|---|---|
| Tarmoq DLL import qilinmaydi; yangi DLL faqat rozilik bilan | `tools/check_exe.sh` — denylist + allowlist (6 DLL), har `build.sh` da (W-014) |
| Delay-load / `LoadLibrary` / URL satri yo'q | `check_exe.sh` — Delay Import Directory = 0, `strings` (ASCII + UTF-16LE), manba grep |
| Bufer, log, jarayon ishga tushirish yo'q | `check_exe.sh --src src` — `OpenClipboard`, `OutputDebugString`, `ShellExecute`, `CreateProcess`… = 0 |
| COM faqat UIA | manba grep: `CoCreateInstance` faqat `MY_CLSID_CUIAutomation` qatorida (`main.c:210`) |
| ASLR/DEP | link `-Wl,--dynamicbase,--nxcompat,--high-entropy-va`; `DllCharacteristics` tekshiruvi |
| Darvozaning o'zi ishlaydi | `tests/test_net_gate.sh` G1–G5 (sun'iy exe'lar faqat `build/net_probe/`) |
| Rozilik, parol himoyasi, elevated | `test_consent*`, qo'lda sinovlar ([[TESTING]]); privacy-guard agenti |

## 8. Kelajak bo'g'inlari ([[ROADMAP-WINDOWS]])
- **1 — matn yadrosi:** `Transliterator` qoidalari C'da; `text`/`cyr` vektorlari test_vectors'da tekshiriladigan bo'ladi.
- **2 — TextPattern:** maydon matnini UIA orqali o'qish (URL/email himoyasi, `live/texnik` muammosi).
- **3 — hujjat konvertori:** alohida exe, `engine_convert_text`/1-bosqich yadrosi, CRLF matnlar (`\r` vektorlari).
- **7 — TSF:** matn xizmati (InputScope bilan maydon turi), hook o'rniga.
