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
| test_vectors | `./build/test_vectors ../shared/vectors/convert.tsv` | `vektorlar: 422 qator · live 175/175 (convert_text 175/175) · keys 30/30 · o'tkazildi: text 84, cyr 133 (1-bosqich) · qamrov OK` |
| test_vectors_bad | `sh tests/test_vectors_bad.sh` | `test_vectors_bad: 8/8` |
| darvoza (exe) | `sh tools/check_exe.sh --src src dist/YangiAlifbo.exe` | `darvoza OK: dist/YangiAlifbo.exe (DLL 6/6 ruxsatli · delay 0 · satr 0 · manba 0 · ASLR/DEP 3/3)` |
| darvoza (setup) | `sh tools/check_exe.sh --setup --nsi installer/setup.nsi "$SETUP"` (aniq versiya, `setup.nsi` APP_VERSION) | `darvoza OK: dist/YangiAlifbo-Setup-1.0.0.exe (DLL 7 · tarmoq 0 · delay 0 · satr o'tkazildi (--setup) · nsi 0 · ASLR/DEP 2/2)` |
| test_net_gate | `sh tests/test_net_gate.sh` | `test_net_gate: 8/8 o'tdi` |
| (lokal) vektorlar ↔ Android | `sh windows/tools/vectors/gen.sh check` | `android: live 175/175 · text 84/84 · cyr 133/133 · FARQ 0 · to'ldirilmagan(?) 0 · keys o'tkazildi 30` (exit 0) |

`set -e`: istalgan to'plam yoki darvoza nol bo'lmagan chiqish bersa yig'ish to'xtaydi.

**test_vectors** tekshiradi: format (BOM, CR, UTF-8, sarlavha, 6 maydon, mode/opt, toifa `MINS[]` da, escape, `want = ?`,
takror kalit, `# format: 1`), `live` — har belgi `engine_char` **va** `engine_convert_text`, `keys` — ⌫/reset bilan,
qamrov — jami ≥ 300, toifa minimallari, live/apostrof 6 × {o O g G}, cyr 35 harf × 2 registr, majburiy kirishlar.
Xato: `FORMAT <qator>: <sabab>`, `XATO qator <n> [live|convert_text|keys]: in=[…] want=[…] chiqdi=[…]`, `QAMROV: …`.

**test_vectors_bad** — `tests/vectors_bad/` dagi 8 buzuq fayl (BOM, CRLF, 5 maydon, `\q`, `live` da `\b`, `want = ?`,
takror kalit, minimal yetmaydi), har biri exit 1 va aniq sabab satri bilan. Bu fayllar bayt-bayt saqlanadi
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
darvoza yopiladi (fail-closed). Allowlist: `ADVAPI32 KERNEL32 msvcrt ole32 SHELL32 USER32` (0-bosqichdan oldingi
build). Satrlar oq ro'yxati (aniq satr): manifestdagi `http://schemas.microsoft.com/SMI/2005/WindowsSettings` va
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

## 5. Natijani yozish
Journal (`docs/journal/<sana>-<mavzu>.md`) — har to'plam uchun **buyruq + chiqish** (qisqartirmasdan yakuniy qatorlar),
keyin jadval:

| Tekshiruv | Natija | Dalil |
|---|---|---|
| `sh build.sh` (Docker) | PASS / FAIL | yakuniy qatorlar, EXIT |
| `objdump -p … \| grep "DLL Name"` | baseline bilan bir xil / farq | ikkala ro'yxat |
| `gen.sh check` | exit 0 / 2 | `android: …` qatori, FARQ ro'yxati |
| Qo'lda A1–A8 | ✅ / ❌ / sinalmagan | foydalanuvchi izohi, sana |
