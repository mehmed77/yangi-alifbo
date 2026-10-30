@docs/STATE.md

# Yangi Alifbo — Windows qismi (`windows/`)

Fonda ishlaydigan Win32 dastur (C, tashqi kutubxonasiz): foydalanuvchi odatdagidek yozadi, `sh→ş ch→ç o'→ö g'→ğ` ni o'zi
almashtiradi (global klaviatura hook). Android qismi — repo ildizida (`app/`), uning qoidalari ildizdagi `CLAUDE.md` da.
Bu fayl va `windows/docs/` — faqat Windows uchun. Joriy holat — yuqoridagi `STATE.md` (har sessiyada yuklanadi):
**loyihani qayta o'qishdan oldin STATE'ga qara.**

## QAT'IY QOIDALAR (buzilmasin)
1. **Dastur internetga ulanmaydi, telemetriya yo'q.** Tarmoq API va DLL (`ws2_32`, `wininet`, `winhttp`, `urlmon`, `iphlpapi`)
   import qilinmaydi; `build.sh` dagi `-l` ro'yxatiga yangi kutubxona faqat foydalanuvchi roziligi bilan.
2. **Foydalanuvchi matni saqlanmaydi va log qilinmaydi.** Engine tarixi (`hist[64]`) faqat xotirada; diskka faqat
   `settings.ini` (sozlamalar) va hujjat konvertori natijasi — foydalanuvchi tanlagan fayl yonida yangi fayl (QAT'IY 4;
   oraliq yashirin `.yangi-*.tmp` va natijaning ZoneId ADS'i bilan); konvertor hisobot/log yozmaydi (W-027). `OutputDebugString`, log fayl, bufer (`OpenClipboard`/`GetClipboardData`) — yo'q.
   Parol maydonida (`ES_PASSWORD`, UIA `IsPassword`) almashtirish o'chadi; elevated oynalarga tegilmaydi.
3. **Imzo kalitlari gitga kirmaydi** (`*.pfx`, `*.p12`, `*.pvk`, `*.key`, `signing/`). Imzolash — faqat foydalanuvchi bilan.
4. **Original fayllar ustidan yozilmaydi.** Foydalanuvchi fayllari, `E:\Project\yangi-alifbo` (asl nusxa) — tegilmaydi;
   generator/konvertor natijasi yangi faylga yoziladi.
5. **Testsiz "tayyor" deyilmaydi.** Har o'zgarish — `windows-tester` dalili (buyruq chiqishi) bilan.
6. **D-011 paritet:** `src/engine.c` (`combine`, `is_apostrophe`) = `app/src/main/java/uz/yangialifbo/keyboard/Engine.java`.
   Biri o'zgarsa ikkinchisi ham, ikkala test to'plami bilan (Android qismiga tegish — to'xtash nuqtasi).
   **Kirill → yangi ham (W-010):** manba — Android `Transliterator.java`; farq topilsa — tuzatma, foydalanuvchiga ayt.
7. **Parallel Android sessiyasi** (shu repoda bir vaqtda ishlaydi — foydalanuvchi qoidasi 2026-10-28):
   - Android qismiga tegilmaydi: ildizdagi `app/`, `tools/`, `tests/`, `docs/`, `build-apk.sh`, `*.gradle.kts`, Android agentlari.
     (Istisno — faqat foydalanuvchi aytganda.)
   - `git add -A` / `git add .` / `git commit -a` **ishlatilmaydi** — faqat o'z fayllaring nomi bilan: `git add <yo'llar>` va
     `git commit -m … -- <yo'llar>`.
   - Push'dan oldin **`git pull --rebase`**, keyin `git push origin master:main`. Ishchi daraxtda boshqa sessiya o'zgarishlari
     bo'lsa (rebase rad etadi) — `--autostash` ISHLATILMAYDI: `git fetch` → `git rev-list --count HEAD..origin/main` = 0 bo'lsa
     push; 0 bo'lmasa — to'xta va foydalanuvchiga ayt.
   - **Engine qoidasi o'zgarsa (D-011)** — `engine.c`/`Engine.java` ga tegishdan oldin foydalanuvchiga ayt.
8. **Reja qoidalari ([[ROADMAP-WINDOWS]], 2026-10-28):** tarmoq-DLL darvozasi (`ws2_32 wininet winhttp urlmon dnsapi` → yig'ish
   to'xtaydi); shaxsiy ma'lumot — DPAPI; tashqi kutubxona — W-qaror + `windows/third_party/` + LICENSE; konvertatsiya faqat
   `engine.c`, vektorlar `shared/vectors/convert.tsv` (`shared/` egasi — Windows sessiyasi, Android faqat o'qiydi;
   o'zgarish — W-/D-qaror + foydalanuvchiga xabar, W-009); Java ishi — Android sessiyasi uchun alohida prompt. **Har bosqich — alohida
   `/vazifa`, oxirida TO'XTA va "davom" ni kut;** bosqichlar birlashtirilmaydi. Noaniqlik — so'ra.
9. Kod uslubi: C99, izohlar o'zbekcha, UI matnlari yangi alifboda (`işlaydi`, `öçiriş`), mavjud zichlik va nomlashga mos.

## Fayllar xaritasi
| Fayl | Nima |
|---|---|
| `src/engine.c/.h` | Platformaga bog'liq bo'lmagan konvertatsiya yadrosi (tarix, ⌫ bilan bekor qilish, butun matn) |
| `src/main.c` | WH_KEYBOARD_LL/WH_MOUSE_LL hook, SendInput, UIA parol kuzatuvchisi (alohida oqim), tray, sozlamalar, HKCU\Run |
| `res/` | Ikonkalar, `app.rc` (versiya), `app.manifest` (asInvoker, PerMonitorV2) |
| `installer/setup.nsi` | NSIS, per-user (`$LOCALAPPDATA\Programs`), `/S` jim o'rnatish |
| `tests/test_engine.c` | Yadro testlari (37 ta) |
| `src/seltext.c/.h` | 2-bosqich sof C (W-018): özgargan bölaklar rejasi, INPUT ketma-ketligi, `ConvertHotkey` parse, qaror tartibi, xabarlar, tozalaş |
| `src/engine_uni.h` | Generatsiya (W-016, `gen.sh tables`): JDK 21 Unicode jadvallari — qo'lda tahrirlanmaydi; `tables-check` bayt-bayt |
| `tests/test_text.c`, `test_text_edge.c`, `bench_text.c` | Butun matn yadrosi (W-015): API, UTF-8, fuzz, 65 536 xesh; 1 MiB < 200 ms darvozasi |
| `tests/test_vectors.c` | `../shared/vectors/convert.tsv` (W-013) bo'yicha yadro testi: format, `live`/`keys`, qamrov; `test_vectors_bad.sh` — buzuq fayllar |
| `tools/vectors/` | Vektor generatori `gen.sh` + `GenVectors.java` (Android `Engine`/`Transliterator` faqat o'qiladi, natija — yangi faylga) |
| `tools/check_exe.sh` | Tarmoq/maxfiylik darvozasi (W-014): importlar, delay-import, satrlar, manba, ASLR/DEP; `--profile convert` (W-024: 4 DLL, 2 nomlar fazosi URI, zlib satri); `tests/test_net_gate.sh` — o'z-o'zini sinash (G1–G26) |
| `src/convert.c`, `src/convert_res.h`, `res/convert.rc/.manifest` | 3-bosqich hujjat konvertori `yangialifbo-convert.exe` (W-024): oyna (sudrab taşlaş), SendTo, `--cli`; fayl filtri (tarmoq/bulut/havola), tmp + `MoveFileExW` (ustidan yozmaydi), Zone.Identifier (faqat ZoneId) |
| `src/inflate.c`, `zipio.c`, `xmlscan.c`, `ooxml.c`, `textfile.c`, `docconv.c` | Konvertor sof qismi (W-023, W-025, W-026): inflate + CRC, ZIP Z1–Z12 + stored yozish, XML skaner, `.docx` paragraf xaritasi, `.txt` kodirovkasi, jarayon/nomlash/xabarlar; `dc_wipe_free` — yagona bo'shatish |
| `tests/test_{inflate,zip,xml,ooxml,textfile,docconv}.c`, `fuzz_doc.c`, `bench_doc.c`, `yaconv.c`, `doc_testlib.h` | Konvertor testlari M1–M12 (zlib, ASan — faqat test, W-028); `tests/docs/` — namunalar `src/` (o'zimiz yozgan), `mk_samples.c`, `check_samples.sh` (M11), `lo_check.sh` (M20/M21, LibreOffice imaji) |
| `docs/` | Obsidian vault: [[STATE]], [[INDEX]], [[DECISIONS]] (W-raqamlar), [[ROADMAP-WINDOWS]], [[ARCHITECTURE]], [[TESTING]], journal/research/design, `android-prompts/` |

## Buyruqlar
Lokal gcc/mingw/NSIS yo'q — Docker orqali (W-003). Repo ildizidan (Git Bash); `shared/` faqat o'qish uchun mount:
```sh
MSYS_NO_PATHCONV=1 docker run --rm -v "E:/Yangi-Alifbo/windows:/r/windows" -v "E:/Yangi-Alifbo/shared:/r/shared:ro" \
  -w /r/windows ubuntu:24.04 bash -c '
  apt-get update -qq && DEBIAN_FRONTEND=noninteractive apt-get install -y -qq gcc mingw-w64 nsis zlib1g-dev unzip >/dev/null &&
  sh build.sh && x86_64-w64-mingw32-objdump -p dist/YangiAlifbo.exe | grep "DLL Name"'
```
`zlib1g-dev unzip` — faqat konvertor testlari uchun (W-028); kesh imaji `ya-build-test:24.04` (= `ya-build:24.04` + shu ikki paket).
`dist/YangiAlifbo.exe` ishlab turgan bo'lsa — repo `:ro` + konteyner ichida `tar` nusxa ([[TESTING]] 1-bo'lim). LibreOffice
(M20/M21) — alohida imaj `ya-lo:24.04`, `sh tests/docs/lo_check.sh` (build.sh'ga kirmaydi).
Natija: test_engine/consent/consent_edge ("N/M test o'tdi"), `vektorlar: … qamrov OK`, `test_vectors_bad: 9/9`,
konvertor `test_inflate … test_docconv`, `fuzz_doc: 4/4`, `check_samples: 21/21`, `bench_doc: 3/3`,
`darvoza OK: …` ×3 (asosiy, `--profile convert`, setup), `test_net_gate: 26/26 o'tdi`, `dist/YangiAlifbo.exe`,
`dist/yangialifbo-convert.exe`, `dist/YangiAlifbo-Setup-<ver>.exe`. Darvoza yoki istalgan test yiqilsa — yig'ish to'xtaydi. Vektorlar (lokal, JDK 21): `sh windows/tools/vectors/gen.sh check` · `write <yangi.tsv>`
— [[TESTING]] 3-bo'lim.

## Ish oqimi
Topshiriq — `/vazifa <matn>` (`.claude/skills/vazifa/SKILL.md`): qabul → `researcher` → `architect` → `developer` →
`windows-tester` → `privacy-guard` → yakun (STATE, journal, CHANGELOG, INDEX, commit). Agentlar: repo ildizidagi `.claude/agents/`.
Commit faqat `windows/` va o'zgargan `.claude/` yo'llari bilan (7-qoida) — Android pipeline'ning staged fayllari aralashmasin.
Push: `git pull --rebase` → `git push origin master:main` (kod repo PRIVATE qoladi; ommaviy bo'lsa — to'xta).
Ommaviy sayt (maxfiylik siyosati) — alohida PUBLIC repo `yangi-alifbo-site` (W-005); unga kod va ichki hujjat kirmaydi.
