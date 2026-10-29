# TESTING — Windows qismi
2026-10-28 (0-bosqich) · Bog'liq: [[STATE]] · [[ARCHITECTURE]] · [[design/bosqich-0]] · [[design/consent-dialog]] ·
[[design/msix-prototype]] · [[STORE-READINESS]]

## 1. Muhit va vositalar
- **Docker** `ubuntu:24.04` + `gcc mingw-w64 nsis` (W-003). `mingw-w64` bilan `binutils-mingw-w64-x86-64` keladi:
  `x86_64-w64-mingw32-objdump`, `x86_64-w64-mingw32-strings` (2026-10-28 `command -v` va `dpkg -S` bilan tasdiqlangan;
  binutils 2.41 asosida). Lokal gcc/mingw/NSIS yo'q.
- **Docker buyrug'i** (repo ildizidan, Git Bash) — `windows` yoziladigan, `shared` **faqat o'qish**; Android fayllari
  konteynerga kirmaydi:
  ```sh
  MSYS_NO_PATHCONV=1 docker run --rm -v "E:/Yangi-Alifbo/windows:/r/windows" -v "E:/Yangi-Alifbo/shared:/r/shared:ro" \
    -w /r/windows ubuntu:24.04 bash -c '
    apt-get update -qq && DEBIAN_FRONTEND=noninteractive apt-get install -y -qq gcc mingw-w64 nsis >/dev/null &&
    sh build.sh && x86_64-w64-mingw32-objdump -p dist/YangiAlifbo.exe | grep "DLL Name"'
  ```
  Eski buyruq (faqat `windows` mount) bilan `test_vectors` aniq xabar bilan yiqiladi:
  `test_vectors: ../shared/vectors/convert.tsv topilmadi — Docker'da shared/ mount qilinganmi? (TESTING.md)`.
  Docker Desktop ishlamayotgan bo'lsa (`dockerDesktopLinuxEngine` topilmadi) — avval Docker Desktop'ni ishga tushiring.
- **JDK 21** (lokal, faqat vektor generatori): `~/.jdks/temurin-21.0.12.1` — Git Bash'da PATH'da yo'q, `gen.sh` o'zi topadi
  (yoki `JAVA_HOME`).
- **Windows SDK** (6-bosqich): MakeAppx, SignTool, WACK mustaqil Windows SDK installer'ida, Visual Studio shart emas
  (research [20][22]); aniq feature nomlari **TEKSHIRILMAGAN**; NuGet `Microsoft.Windows.SDK.BuildTools` da WACK yo'qligi
  **TEKSHIRILMAGAN**. WACK faqat Windows'da, administrator konsolida.

## 2. Avtomatik to'plamlar (`sh build.sh`, Docker)
| To'plam | Buyruq (build.sh ichida) | Kutilgan yakuniy qator |
|---|---|---|
| test_engine | `./build/test_engine` | `37/37 test o'tdi` |
| test_consent | `./build/test_consent` | `190/190 test o'tdi` |
| test_consent_edge | `./build/test_consent_edge` | `656/656 test o'tdi` |
| test_vectors | `./build/test_vectors ../shared/vectors/convert.tsv` | `vektorlar: 444 qator · live 175/175 (convert_text 175/175) · keys 30/30 · text 94/94 · cyr 145/145 (utf8 239/239) · qamrov OK` va `bo'lish xossasi: … · OK` |
| test_vectors_bad | `sh tests/test_vectors_bad.sh` | `test_vectors_bad: 9/9` |
| test_text | `./build/test_text` | `test_text: 101/101 o'tdi` |
| test_text_edge | `./build/test_text_edge` | `test_text_edge: 37/37 o'tdi` |
| test_seltext | `./build/test_seltext ../shared/vectors/convert.tsv` | `test_seltext: 182/182 o'tdi` (oldidan `convert.tsv: …` va `tasodifiy 10 000: …` qatorlari) |
| test_seltext_edge | `./build/test_seltext_edge` | `test_seltext_edge: 66/66 o'tdi` |
| bench_text | `./build/bench_text ../shared/vectors/convert.tsv` | `bench_text: 22/22 < 200 ms` (har qatorda ms) |
| darvoza (exe) | `sh tools/check_exe.sh --src src dist/YangiAlifbo.exe` | `darvoza OK: dist/YangiAlifbo.exe (DLL 7/7 ruxsatli · delay 0 · satr 0 · manba 0 · ASLR/DEP 3/3)` |
| darvoza (setup) | `sh tools/check_exe.sh --setup --nsi installer/setup.nsi "$SETUP"` (aniq versiya, `setup.nsi` APP_VERSION) | `darvoza OK: dist/YangiAlifbo-Setup-1.0.0.exe (DLL 7 · tarmoq 0 · delay 0 · satr o'tkazildi (--setup) · nsi 0 · ASLR/DEP 2/2)` |
| test_net_gate | `sh tests/test_net_gate.sh` | `test_net_gate: 18/18 o'tdi` |
| (lokal) vektorlar ↔ Android | `sh windows/tools/vectors/gen.sh check` | `android: live 175/175 · text 94/94 · cyr 145/145 · FARQ 0 · to'ldirilmagan(?) 0 · keys o'tkazildi 30` (exit 0) |
| (lokal) jadval ↔ JDK 21 | `sh windows/tools/vectors/gen.sh tables-check` | `tables-check: mos (…/src/engine_uni.h)` (exit 0; 2 — farq) |

`set -e`: istalgan to'plam yoki darvoza nol bo'lmagan chiqish bersa yig'ish to'xtaydi.

**test_vectors** tekshiradi: format (BOM, CR, UTF-8, sarlavha, 6 maydon, mode/opt, toifa `MINS[]` da, escape, `want = ?`,
takror kalit, `# format: 1`), `live` — har belgi `engine_char` **va** `engine_convert_text`, `keys` — ⌫/reset bilan,
qamrov — jami ≥ 300, toifa minimallari, live/apostrof 6 × {o O g G}, cyr 35 harf × 2 registr, majburiy kirishlar.
`text`/`cyr` (1-bosqich, W-015): `engine_text16` (UTF-16) va `engine_text8` (UTF-8), har birida o'lchov rejimi (`dst = NULL`)
= yozish uzunligi; bo'lish xossasi — barcha text/cyr kirishlari bo'shliq bilan qo'shilib, har bo'sh joydan keyin bo'linadi;
`# android:` = `engine_uni.h` `ENGINE_UNI_ENG_SHA/TR_SHA` (farq — `FORMAT`, yo'q — `QAMROV`).
Xato: `FORMAT <qator>: <sabab>`, `XATO qator <n> [live|convert_text|keys|text|cyr|… utf8]: in=[…] want=[…] chiqdi=[…]`, `QAMROV: …`.

**test_text** (W-015/W-016): 65 536 BMP birlik bo'yicha `engine_uni_props` + `engine_uni_lower_t` FNV-1a xeshi = `ENGINE_UNI_HASH`
(farq bo'lsa: `gen.sh unidump windows/build/<yangi>.txt` → `./build/test_text --dump <fayl>` farqli birinchi 20 birlikni chiqaradi),
bo'shliq/registr spot'lari, API shartnomasi (ERR/EARG, ESPACE, `cap = need − 1`/`0` qo'riqchi), yolg'iz surrogatlar,
34 UTF-8 holati (qat'iy o'rin + maximal subpart), 1 112 064 skalyar aylanishi, 1 000 000 fuzz satr (≤ 2n / ≤ 3n,
text8 = encode(text16(decode))), 10 000 satr bo'lish xossasi. Qat'iy urug' — natija takrorlanadi.

**test_text_edge** (windows-tester, 37 tekshiruv): `test_text.c` ni to'ldiradi — `cap = 0` (dst bor), aynan `ENGINE_TEXT16_MAX`/`TEXT8_MAX`
ga teng chiqish, `n > NMAX` (kodeklar), faqat surrogatlar, 4 baytli UTF-8 chegaralari, 6 xil apostrof, KATTA/kichik, oxirgi belgi.
build.sh: `gcc -Wall -Wextra -O2 -o build/test_text_edge tests/test_text_edge.c src/engine.c && ./build/test_text_edge`.

**test_seltext** (2-bosqich, W-018; `src/seltext.c` + `src/engine.c`): qattiq/yumshoq belgilar (65 536 birlikda kesishma yo'q),
`sel_plan` asosiy holatlari (NOCHANGE, 1 so'z, boshi/o'rtasi/oxiri, `ц`/`ё` uzunlik o'sishi, 3 qator → 2 segment, CRLF, TAB,
U+FFFC, emoji, tinish chegarasi, URL/email, `SEL_READ_MAX` ±1, 256/257 qator, `SEL_WRITE_MAX`, EARG), **xossa**: convert.tsv
`text`+`cyr` (94 + 145) va 10 000 tasodifiy satr (xorshift, qat'iy urug'; lotin/kirill/6 apostrof/bo'shliqlar/CR/LF/TAB/emoji/yolg'iz
surrogat) — reja ∈ {OK, NOCHANGE}, segmentlar tartibli va kesishmaydi, yoziladigan bo'lakda qattiq belgi/surrogat yo'q, chegarada
bir xil harf bo'lmagan birlik qolmagan, oxiridan qo'llash `src → dst`; ESHAPE faqat butun run bo'sh natijaga aylanganda (yolg'iz `ь`,
"kutilgan" deb sanaladi), kutilmagan ESHAPE = 0. `sel_cp_offset`, `sel_keys` (down→up, qattiq/surrogat/cap → 0), `sel_wipe`,
tugma satri (35 holat + 64 belgi + standart; `format(parse(s))` kanonik), `sel_decide` (har bayroq, tartib, 2^11 × 3),
xabarlar (UTF-8, ≤ 255 UTF-16 birlik eng uzun `{hk}`/`%u` bilan, texnik tokenlarsiz `engine_text8(msg) == msg`; `M_SHAPE` alohida),
`sel_plan_message` (ESHAPE → `M_SHAPE`, qolgan xatolar fail-closed), `sel_key_cancels` (tugma takrori va modifikator bekor qilmaydi,
KEYUP dan keyingi bosish va boshqa har tugma — bekor; 256 × 2 × 2 × 2 to'liq jadval); **yakuniy xabar** (`sel_finish`: PARTIAL + yuborilmagan → `M_NOTWRITTEN`, boshqa kodlar o'zgarmaydi, matnda Ctrl+Z yo'q); **tasdiq yordamchilari** (`sel_typed_eq`: ' → ’ ‘ va " → ” “ qabul, « » ʼ ` va registr rad, 65 536 × 128 jadval; `sel_label_ok`: 0/16 qabul, 17 rad, q > off/NULL rad, LF/CR/U+2028 rad, TAB qabul).

**test_seltext_edge** (windows-tester, 66 tekshiruv): 64K chegarasi, bo'sh run (ESHAPE), uzun qator, noto'g'ri `ConvertHotkey`
satrlari, xabar buferi chegarasi. build.sh: `gcc -Wall -Wextra -O2 -o build/test_seltext_edge tests/test_seltext_edge.c src/seltext.c src/engine.c && ./build/test_seltext_edge`.

**bench_text** (mezon 12): 11 kirish × (text16, text8), har biri 1 MiB, 5 o'lchov medianasi, chegara 200 ms — oshsa build to'xtaydi.
`build/bench_text.exe` (mingw, `QueryPerformanceCounter`) — Windows xostida qo'lda (4-bo'lim).

**test_vectors_bad** — `tests/vectors_bad/` dagi 9 buzuq fayl (BOM, CRLF, 5 maydon, `\q`, `live` da `\b`, `want = ?`,
takror kalit, minimal yetmaydi, `09-sha.tsv` — `# android:` SHA `engine_uni.h` dan farq qiladi), har biri exit 1 va aniq sabab satri bilan. Bu fayllar bayt-bayt saqlanadi
(`tests/vectors_bad/.gitattributes`: `-text`).

**Darvoza** (`tools/check_exe.sh`, W-014) — `objdump -p` formati (binutils 2.41, 2026-10-28 baseline):
```
DllCharacteristics	00000160
					HIGH_ENTROPY_VA
					DYNAMIC_BASE
					NX_COMPAT
Entry d 0000000000000000 00000000 Delay Import Directory
	DLL Name: ADVAPI32.dll
```
32-bit setup'da: `Entry d 00000000 00000000 Delay Import Directory`. Grep shu formatga tayanadi; qator topilmasa —
darvoza yopiladi (fail-closed). Allowlist: `ADVAPI32 KERNEL32 msvcrt ole32 OLEAUT32 SHELL32 USER32` (0-bosqichdan oldingi
build + `OLEAUT32` — BSTR tozalash, W-019). Manba grep'ida W-019 dan: `(^|[^A-Za-z])SetValue`, `IAccessibleEditableText`; W-022 dan: `WM_SETTEXT`, `EM_SETTEXTEX`, `WM_PASTE`, `EM_##`, xabar chaqiruvida raqamli `0xC2`/`194`; `EM_REPLACESEL` va `SendMessageTimeout` — har biri ≤ 1, faqat aynan `src/main.c` da (W-022). Tekshiruv leksik: so'z izoh yoki satr ichida bo'lsa ham sanaladi (izohlarda yozmang); chaqiruvdan tashqaridagi raqam (`#define` orqali) ushlanmaydi — privacy-guard kod sharhida. Satrlar oq ro'yxati (aniq satr): manifestdagi `http://schemas.microsoft.com/SMI/2005/WindowsSettings` va
`…/SMI/2016/WindowsSettings`. Setup'da satr tekshiruvi o'tkaziladi: NSIS stub'ida `http://nsis.sf.net/NSIS_Error` bor.

**test_net_gate** — sinov exe'lari faqat `build/net_probe/` ga yig'iladi (installer faqat `dist/YangiAlifbo.exe` ni oladi,
`setup.nsi:82`):
| # | Exe | Kutilgan |
|---|---|---|
| G1 | `probe_import.exe` (`-lws2_32`, `WSAStartup`) | exit 1, `tarmoq DLL WS2_32.dll` |
| G2 | `probe_loadlib.exe` (`LoadLibraryW(L"winhttp.dll")`), `--src tests/net_probe` | exit 1, `satr winhttp.dll` va `manba …LoadLibraryW` |
| G3 | `probe_url.exe` (`"https://example.com"`) | exit 1, `satr https://example.com` |
| G4 | `probe_clean.exe` (`--disable-nxcompat,--disable-dynamicbase,--disable-high-entropy-va`) | exit 1, `NX_COMPAT yo'q` |
| G5 | `dist/YangiAlifbo.exe`, `--src src` | exit 0, `darvoza OK` |
| G6 | `--src tests/net_probe/src_only` (faqat manba, yig'ilmaydi: `CoGetObject`, `AddClipboardFormatListener`) + haqiqiy exe | exit 1, ikkala nom `manba` da |
| G7 | `--setup --nsi tests/net_probe/src_only/probe.nsi` (`ExecShell` + URL) | exit 1, `DARVOZA: nsi` |
| G8 | ikki PE argument | exit 1, `ortiqcha argument` |
| G9 | `--src tests/net_probe/src_only` (`probe_write.c`: `IUIAutomationValuePattern_SetValue`, `EM_REPLACESEL`, `IAccessibleEditableText`) | exit 1, uchala nom `manba` da |
| G10 | `probe_oleaut.exe` (`-loleaut32`, `SysFreeString`) | exit 0, `DLL 3/3 ruxsatli` (W-019) |
| G11 | `probe_newdll.exe` (`-lversion`) | exit 1, `yangi DLL VERSION.dll` — allowlist faqat OLEAUT32 bilan kengaygan |
| G12 | `--src tests/net_probe/src_ok` (`RegSetValueExW`) + haqiqiy exe | exit 0, `manba 0` — SetValue qoidasi registrni tutmaydi |
| G13 | `--src tests/net_probe/src_em2` (`main.c` da 2 ta `EM_REPLACESEL`) | exit 1, `EM_REPLACESEL (W-022` — faqat bitta chaqiruv ruxsat (boshqa fayl — G9). **Diqqat:** izoh yoki satrdagi so'z ham sanaladi — `conv_replace` yoniga bu nomni izohda yozmang |
| G14 | `--src tests/net_probe/src_em1` (`main.c` da 1 ta) + haqiqiy exe | exit 0, `manba 0` — Notepad yo'li (W-022) |
| G15 | `--src tests/net_probe/src_bypass` | exit 1: `WM_SETTEXT`, `EM_SETTEXTEX`, `WM_PASTE`, `EM_##`, `SendMessageW(h, 0xC2…)`, `PostMessageW(h, 194…)` — har biri |
| G16 | `--src tests/net_probe/src_smt2` (`main.c` da 2 ta `SendMessageTimeout`) | exit 1, `SendMessageTimeout (W-022` |
| G17 | `--src tests/net_probe/src_smt_other` (`notepad.c` da 1 ta) | exit 1 — faqat `main.c` da ruxsat |
| G18 | `--src tests/net_probe/src_em_sub` (`sub/main.c` da 1 ta `EM_REPLACESEL`) | exit 1 — ruxsat faqat aynan `<src>/main.c` |

`build.sh`: exe darvozasi `makensis` dan **oldin**; istalgan darvoza yoki net_gate yiqilsa `drop()` `dist/YangiAlifbo.exe` va `dist/YangiAlifbo-Setup-<ver>.exe` ni o'chiradi (tekshirilmagan artefakt qolmaydi). `strings` xato bersa yoki ASCII chiqishi bo'sh bo'lsa — darvoza yopiladi (fail-closed).

## 3. Vektorlar oqimi (W-013) va FARQ
1. Format — `shared/vectors/README.md`. Qo'lda tahrirlanmaydi.
2. Yangi qatorlar → qoralama (`windows/build/vectors/draft.tsv` yoki `convert.tsv` nusxasi): `want` — `?` (generator
   to'ldiradi) yoki qo'lda lingvistik kutilgan; `keys` — doim qo'lda.
3. `sh windows/tools/vectors/gen.sh write windows/build/vectors/<yangi>.tsv windows/build/vectors/draft.tsv` —
   natija **doim yangi faylga** (mavjud fayl yoki kirish fayli — rad, exit 1); Android `Engine.java`/`Transliterator.java`
   da commit qilinmagan o'zgarish bo'lsa — rad (`--allow-dirty` faqat qo'lda, journal'da sabab bilan).
   Chiqish: `write: … — N qator · to'ldirildi M · FARQ K`, exit 0 yoki 2 (FARQ).
4. FARQ — qo'lda yozilgan kutilgan ≠ Android natijasi: faylga **Android natijasi** yoziladi, `note` ga
   `FARQ(qo'lda: …)` qo'shiladi, ro'yxat `windows/build/vectors/farq.txt` da. **Tuzatilmaydi** — journal'ga ko'chiriladi va
   foydalanuvchiga aytiladi (W-010). "Android to'g'ri" → `note` dagi belgi olib tashlanadi; "Android xato" → Android
   sessiyasiga prompt (Transliterator), keyin qayta generatsiya.
5. Diff ko'riladi → `shared/vectors/convert.tsv` ga nusxa.
6. Docker `sh build.sh` → test_vectors, darvoza, net_gate.
7. linguist — `text`/`cyr` `want` ustuni va `live` qamrovi (W-010 xulosasi journal'da).
8. `gen.sh check` (exit 0; `note'da FARQ belgisi: K qator` qatori ochiq foydalanuvchi qarorlarini eslatadi) → windows-tester
   → privacy-guard.
Idempotentlik: `gen.sh write windows/build/vectors/re.tsv shared/vectors/convert.tsv` → `cmp` bilan teng.
`.class` fayllar `mktemp -d` da, chiqishda o'chiriladi — repo ichiga tushmaydi. Android fayllari faqat o'qiladi.

## 4. Qo'lda sinovlar (Windows, foydalanuvchi)
- Rozilik oynasi M1–M17 — [[design/consent-dialog]]; MSIX M0–M9 — [[design/msix-prototype]] (2026-10-28: M0–M9 ✅).
- **Audit A1–A8** (0-bosqich qabuliga shart emas; research ochiq savollarini yopish uchun):

| # | Qadam | Kutilgan |
|---|---|---|
| A1 | Administrator `cmd` da `shahar` yozish | `shahar` o'zgarishsiz, harf yo'qolmaydi (ochiq savol 1) |
| A2 | Ekran klaviaturasi (`osk.exe`) / Lupa ochiq holda Notepad'da `sh` | `ş`; osk orqali yozilganda harf yo'qolmaydi (ochiq savol 2) |
| A3 | UWP Kalkulyator / Sozlamalar qidiruvida `sh`; keyin `ExcludeApps` ga `calculatorapp.exe` | `ş`; istisnodan keyin ham almashadi (ApplicationFrameHost) — hujjatlanadi |
| A4 | Windows Terminal (oddiy va administrator tab) — `sh`, `sh⌫` | oddiy: `ş` / `sh`; administrator: o'zgarishsiz (ochiq savol 4) |
| A5 | To'liq ekran o'yin (yoki D3D to'liq ekran ilova) — WASD + `sh`; Ctrl+Alt+U | o'yin boshqaruvi buziladimi — qayd; Ctrl+Alt+U bilan öçadi |
| A6 | Qulf ekranida parol | hech narsa almashmaydi (ochiq savol 3) |
| A7 | UAC so'rovi (secure desktop öçiq bo'lsa) | tegilmaydi |
| A8 | Yangi o'rnatishdan keyin tray ikonka | overflow (^) dami; sudrab panelga chiqarish işlaydimi (#20) |

- **Belgilangan matn Q1–Q13** (2-bosqich, [[design/bosqich-2]] "QABUL MEZONLARI" 11–23). Exe: Docker `sh build.sh` dan keyin
  `windows\dist\YangiAlifbo.exe` (yoki `YangiAlifbo-Setup-1.0.0.exe`). Avval **Inspect.exe** (Windows SDK) bilan har ilovada
  fokus elementi, TextPattern, IsPassword, GetSelection qayd qilinadi. Kutilgan natija = `engine_text16` / Android "Aa".
  Holatlar: **C1** `shahar choy` → `şahar çoy` · **C2** `Toshkent, o'zbek tili. Ўзбекистон` → `Toşkent, özbek tili. Özbekiston` ·
  **C3** 3 qator `shahar` / `şahar` / `чой` → `şahar` / `şahar` / `çoy` · **C4** tanlovsiz · **C5** `şahar` · **C6** `Салом 😀 дунё` →
  `Salom 😀 dunyo` · **C7** `oʻzbek g‘alla o`rik` → `özbek ğalla örik` · **C8** 10 KB (100 qator) va 70 000 belgi · **C9** parol maydoni ·
  **C10** Ctrl+Z qadamlari (C2, C3) · **C11** Ctrl+Shift ni 3 s ushlab turish · **C12** jarayonda sichqoncha.
  (Kutilgan matnlar `gen.sh`/Android bilan bir xil bo'lishi shart; farq bo'lsa — jadvalga "FARQ" va W-010 bo'yicha xabar.)

| # | Qadam | Kutilgan |
|---|---|---|
| Q1 | Notepad (Win11), Word (M365), Edge va Chrome (textarea, contenteditable — pochta yozish oynasi, `input`): C1–C3, C6, C7 — matn belgilab Ctrl+Shift+Y | natija **aynan** kutilganga teng; ishlamasa — balloon xabari + sabab, matn o'zgarmagan |
| Q2 | Telegram Desktop xabar maydoni; Excel tahrir rejimi (F2) | ✅ yoki "ishlamaydi + xabar"; Telegram'da xabar **yuborilmagan**, Excel katagi buzilmagan |
| Q3 | Excel oddiy katak (tahrir rejimisiz) | `Excel: katakni F2 bilan…` (M_EXCEL) ≤ 1 s, katak o'zgarmagan (Excel katagi TextPattern bermasa — `…öqib bölmadi` (M_NOTEXT): jadvalga qayd) |
| Q4 | Edge login sahifasi `input type=password`; Win32 `ES_PASSWORD` dialog | `Parol maydonida işlamaydi.` — maydon o'zgarmagan |
| Q5 | Administrator Notepad | `Bu oynada işlamaydi: administrator…` — matn o'zgarmagan |
| Q6 | Tanlovsiz (har 6 ilovada) | `Matn belgilanmagan…` ≤ 500 ms, hech qanday belgi yozilmagan |
| Q7 | (a) PowerShell `Add-Type` + `RegisterHotKey(Ctrl+Shift+Y)` skripti ishlab turganda dastur ishga tushadi; (b) `ConvertHotkey=Win+Y`; (c) `ConvertHotkey=0` | (a) `Ctrl+Shift+Y boşqa dastur tomonidan band…` balloon, menyuda "tugma band", Ctrl+Alt+U ishlaydi; (b) `ConvertHotkey nötöğri — Ctrl+Shift+Y işlatilmoqda.`, standart ishlaydi; (c) menyuda "öçiq", tugma hech narsa qilmaydi |
| Q8 | Sekundomer (tugmani qo'yib yuborishdan oxirgi belgigacha): 1 qator ≤ 100 belgi; Notepad 10 KB / 100 qator; 70 000 belgi | ≤ 1 s; 10 KB — natija yozilgan, vaqt jadvalga (maqsad ≤ 10 s); 70 000 — `Juda uzun…` ≤ 2 s |
| Q9 | Uzun konvertatsiya (10 KB) paytida boshqa oynani bosish | boshqa oynaga **0** belgi; `Qisman öğirildi (k / n joy)…` yoki tugallangan; hali heç narsa yozilmagan bo'lsa — `Öğirib bölmadi — matn özgartirilmadi.` (M_NOTWRITTEN) |
| Q10 | Konvertatsiyadan keyin `shahar` yozish; Ctrl+Alt+U bilan öçirib, yana Ctrl+Shift+Y | `şahar`; o'girilgan matn qayta o'girilmagan; öçiq holda ham tugma ishlaydi |
| Q11 | Ctrl+Z: har ilovada C2 va C3 dan keyin asl matngacha qadamlar | jadvalga son; Notepad va Chrome'da C2 = 1 qadam kutiladi (bajarilmasa — EM_ yo'li qayta ko'riladi, W-018) |
| Q12 | Ctrl+Shift+Y — dastur **öçiq** (Çiqiş) holda Edge (kitob o'qish), Chrome, Word, Excel, Telegram, Notepad, Firefox'da | ilovaning o'z amali bor/yo'q — jadvalga; dastur yoqiq holda — faqat bizning amal |
| Q13 | `settings.ini` da `Consent=1` (1.0.0 rozilik) bilan yangi exe | rozilik oynasi chiqadi, yangi "Belgilangan matnni öğiriş (standart Ctrl+Shift+Y, sozlamada özgartiriş mumkin)" bandi va "Boşqariş" qatorida `Ctrl+Shift+Y (standart)`; "Roziman" → `Consent=2`; "Çiqiş" → hook va tugma yo'q |
| Q14 | Uzun konvertatsiya paytida Ctrl+Shift+Y ni **ushlab turish** (avtomatik takror); keyin boshqa tugma (masalan `A`) | ushlab turish bekor **qilmaydi** (natija tugallangan); boshqa tugma yoki sichqoncha — bekor (`Qisman öğirildi…`) |
| Q15 | Yolg'iz `ь` (yoki `ь` + yangi qator + `shahar`) belgilab Ctrl+Shift+Y | `Bu matnni klaviatura bilan özgartirib bölmaydi — böş qator hosil böladi…` (M_SHAPE), matn o'zgarmagan |
| Q17 | **Word avtomatik ro'yxat** (2026-10-29 FAIL "0 / 5 joy" sababi): sarlavha + 5 bandli raqamlangan ro'yxat (`1.`…`5.` Word o'zi qo'ygan; band matnida `o'qish`, `chiqqan`, `HEMIS'da`, «…», —; ~700 özgargan belgi) — hammasini belgilab Ctrl+Shift+Y | raqamlar joyida (`1.–5.`), band matnlari o'girilgan, tez (≤ 3 s); farq faqat Word AutoCorrect'i (`HEMIS'da` → `HEMIS’da`); "0 / N joy" chiqmaydi |
| Q18 | **Win11 Notepad** (W-022, `EM_REPLACESEL` yo'li): C1, C2 (1 qator), C3 (3 qator), C6/C7, kirill + `ğ ş ö ç` | natija **aynan** kutilganga teng — `Toşkent,nnnn…`/`Toşkent iiii.` kabi buzilish **yo'q** (tez SendInput'da Notepad so'z chegarasida Unicode tugmalarni buzadi — o'lchov 2026-10-29); 1 qator — Ctrl+Z 1 qadam; ko'p qator — har özgargan qator 1 qadam; sarlavhada `*` (özgartirilgan). Faqat Win11 Notepad (sinf `RichEditD2DPT`/`RICHEDIT50W`); klassik Notepad (`Edit`) — tez SendInput yo'li. Notepad osilgan bo'lsa (1 s timeout) — `Qisman öğirildi…`, qolgan joylar yozilmaydi; ilova xabarni keyinroq bajarishi mumkin — natijani Ctrl+Z bilan tekshiring |
| Q19 | Hali heç narsa yozilmasdan to'xtash: belgilab Ctrl+Shift+Y, darhol (tugmani qo'yib yuborgach) sichqoncha bilan boshqa oynani bosish | `Öğirib bölmadi — matn özgartirilmadi.` (M_NOTWRITTEN, "Qisman… Ctrl+Z" emas); matn o'zgarmagan |
| Q16 | (ixtiyoriy) Fokusni ilovaning **o'zi** ko'chiradi: mahalliy HTML sahifa, ikki `textarea` (`#a`, `#b`), `#a` da 10 KB matn; konsolda `setTimeout(function(){document.getElementById('b').focus()}, 1500)` → `#a` ni belgilab Ctrl+Shift+Y | `#b` ga **0** belgi; `Qisman öğirildi…` yoki tugallangan (fokus ko'chishidan oldin) |

**Q7(a) skripti** (PowerShell, dastur **ishga tushishidan oldin** ochiq qoldiriladi; `True` — tugma endi band):
```powershell
$sig = '[DllImport("user32.dll")] public static extern bool RegisterHotKey(IntPtr h, int id, uint mods, uint vk);
[DllImport("user32.dll")] public static extern bool UnregisterHotKey(IntPtr h, int id);'
$u = Add-Type -MemberDefinition $sig -Name HotkeyProbe -Namespace YA -PassThru
$ok = $u::RegisterHotKey([IntPtr]::Zero, 1, 0x4006, 0x59)   # MOD_CONTROL|MOD_SHIFT|MOD_NOREPEAT, 'Y'
"RegisterHotKey(Ctrl+Shift+Y): $ok  (False bo'lsa — tugmani allaqachon boshqa dastur, masalan Yangi alifbo, olgan)"
if ($ok) { Read-Host "Endi YangiAlifbo.exe ni ishga tushiring; sinov tugagach Enter"; [void]$u::UnregisterHotKey([IntPtr]::Zero, 1); "Tugma bo'shatildi" }
```

  Qo'shimcha (ixtiyoriy): C11 → `Tugmalarni qöyib yuboring…`; MSIX nusxada Notepad C1/C3; Word AutoCorrect (gap boshi kichik harf
  + `ъ` li kirill so'z); Telegram `--` va `:)` li matn; IME yoqiq; Word modal dialog ochiq holda → `M_NOUIA`/`M_TIMEOUT` ≤ 4 s.
  Natija jadvali shakli — [[design/bosqich-2]] "Test rejasi" (ilova × holat, xabar kodi, matn teng, Ctrl+Z, vaqt, izoh) — journal'ga.

- **Diagnostika** (Q1/Q17 ishlamasa): Docker'da `sh tools/diag/build.sh` → `build/seldiag.exe` (dist/ va installer'ga kirmaydi).
  Ilovada matnni belgilab, fokus o'sha oynada qolgan holda `build\seldiag.exe --wait 3000 --select` — 1–10-qadamlar va 11-qadamning
  Select/tekshiruvi (yozuvsiz): HRESULT, moved, uzunliklar, CompareElements, segment nomzodlari A/B/C. Foydalanuvchi matni
  chiqmaydi (`--show` — faqat o'z sinov matnimiz uchun, kod nuqtalari).

- **B1 — tezlik Windows xostida** (1-bosqich, mezon 13): Docker build'dan keyin `windows\` da
  `build\bench_text.exe ..\shared\vectors\convert.tsv` → `bench_text: 22/22 < 200 ms`; ms qiymatlari journal'ga.

## 5. Natijani yozish
Journal (`docs/journal/<sana>-<mavzu>.md`) — har to'plam uchun **buyruq + chiqish** (qisqartirmasdan yakuniy qatorlar),
keyin jadval:

| Tekshiruv | Natija | Dalil |
|---|---|---|
| `sh build.sh` (Docker) | PASS / FAIL | yakuniy qatorlar, EXIT |
| `objdump -p … \| grep "DLL Name"` | baseline bilan bir xil / farq | ikkala ro'yxat |
| `gen.sh check` | exit 0 / 2 | `android: …` qatori, FARQ ro'yxati |
| Qo'lda A1–A8 | ✅ / ❌ / sinalmagan | foydalanuvchi izohi, sana |
