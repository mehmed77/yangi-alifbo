# Dizayn: 0-bosqich — tayyorgarlik, test vektorlari, tarmoq darvozasi, audit
2026-10-28 · Hajm: **katta** · Bog'liq: [[STATE]] · [[DECISIONS]] (W-003, W-007, W-009, W-010, **W-013**, **W-014**) ·
[[ROADMAP-WINDOWS]] ("## 0") · [[research/bosqich-0-audit]] · [[STORE-READINESS]] (#20 #22 #23 #24 #25 #27 #37) ·
[[journal/2026-10-28-bosqich-0]]

> Kod o'qildi (2026-10-28): `src/engine.c/.h`, `src/main.c` (119–329), `tests/test_engine.c`, `build.sh`, `res/app.manifest`,
> `installer/setup.nsi:82`; Android (faqat o'qish): `Engine.java`, `Transliterator.java`, `TypingLogic.java:35-62`,
> `tests/ConvertTest.java`, `tools/run_tests.sh`. Research'dagi **TEKSHIRILMAGAN** belgilari saqlangan.
> Bu dizayn ilova kodini (`main.c`, `engine.c`, `consent.c`, `res/`, `installer/`) **o'zgartirmaydi**.

## Maqsad
Keyingi bosqichlar (1 — matn yadrosi, 3 — hujjat konvertori, 7 — TSF) uchun **bitta haqiqat manbai**: repo ildizida
`shared/vectors/convert.tsv` (≥ 300 qator), C va Java testlari shu fayl bo'yicha ishlaydi; kirill/eski lotin kutilgan
natijalari Android `Transliterator` dan avtomatik olinadi (W-010). Foydalanuvchi uchun natija: Windows va Android bitta
matnni bir xil o'giradi, va dastur internetga ulanadigan kutubxonasiz yig'ilishi endi **avtomatik kafolatlanadi**
(darvoza yig'ishni to'xtatadi). Audit (admin oynalar, UWP, o'yinlar, AV) natijalari ro'yxatga olinadi, kod tuzatilmaydi.

## Joriy holat (kodga asoslangan)
- **Jonli yadro** `engine.c`: `is_apostrophe` 6 belgi (`' \` ‘ ’ ʻ ʼ`, `engine.c:3-11`), `combine` (`16-31`), tarixli
  `engine_char` (`66-88`), ⌫ bekor (`90-109`), butun matn `engine_convert_text` — sof juftlik almashtirish (`111-124`).
  Java: `Engine.java:11-13`, `16-29`, `convertText` `32-41` — bir xil (D-011).
- **Muhim kuzatuv (vektor semantikasi uchun):** juftlikning 1-belgisi faqat `s c o g` (katta/kichik), 2-belgisi faqat
  `h H` yoki apostrof — to'plamlar kesishmaydi, natija harflari (ş ç ö ğ) qayta juftlashmaydi. Demak ⌫/reset bo'lmagan
  ketma-ketlik uchun **`engine_char` ketma-ket = `engine_convert_text` = `Engine.convertText`**. Bu `live` rejimini ikkala
  platformada bitta orakul bilan tekshirish imkonini beradi.
- **Android jonli yozishi farq qiladi:** `TypingLogic.type` (`TypingLogic.java:35-62`) maydondan 1 belgini o'qiydi (tarix
  emas), ⌫ bekor vaqt oynasi bilan, ixtiyoriy tutuq (`51-58`). Shuning uchun reset (`s|h` → `sh`, `test_engine.c:108`) va
  ⌫ ketma-ketliklari — **faqat Windows** semantikasi (`keys` rejimi).
- **`Transliterator`** package-private (`Transliterator.java:18`, `convert` `34-66`) → generator `uz.yangialifbo.keyboard`
  paketida bo'lishi shart. Texnik so'z (URL/email/`www.`) faqat bo'sh joydan keyin boshlanganda aniqlanadi (`48-51`,
  `69-72`); `Character.isWhitespace` NBSP (U+00A0) ni bo'sh joy deb **hisoblamaydi** — C 1-bosqichda aynan shu
  semantikani takrorlashi kerak (vektorlar qamrab oladi).
- **Jonli rejim URL/email'ni ham o'giradi** (maydon turi Windows'da noma'lum; faqat parol himoyasi `main.c:308-312`).
  Vektorlarda `live/texnik` toifasi buni hujjatlaydi (yangi muammo emas, Ma'lum muammolarga yoziladi).
- **Yig'ish:** `build.sh:6-14` — 3 test, `-lole32 -loleaut32 -luuid`, ASLR/DEP bayroqlari aniq yozilmagan (mingw ld
  standartiga tayanadi, research §7). Tarmoq tekshiruvi — faqat qo'lda `objdump | grep "DLL Name"` (`windows/CLAUDE.md`).
- **Docker** faqat `windows/` ni mount qiladi → `../shared/` konteynerda **ko'rinmaydi** (buyruq o'zgarishi kerak).
- Manba-kodda tarmoq/bufer/log chaqiruvi yo'q: grep `LoadLibrary|GetProcAddress|ShellExecute|CreateProcess|OpenClipboard|
  OutputDebugString|socket` — 0; yagona `CoCreateInstance` — `CUIAutomation` (`main.c:210`). URL satrlari faqat
  `app.manifest:9-10` (`http://schemas.microsoft.com/SMI/…`).

## Fayllar va interfeyslar

### Yangi / o'zgaradigan fayllar
| Fayl | Holat | Nima |
|---|---|---|
| `shared/vectors/convert.tsv` | yangi (repo ildizi) | vektorlar, format v1 (pastda) |
| `shared/vectors/README.md` | yangi | format spetsifikatsiyasi (Android sessiyasi shuni o'qiydi), egasi — W-009/W-013 |
| `windows/tests/test_vectors.c` | yangi | C testi: format + qamrov + `live`/`keys` tekshiruvi |
| `windows/tools/vectors/GenVectors.java` | yangi | generator (paket `uz.yangialifbo.keyboard`, faqat Windows'da yashaydi) |
| `windows/tools/vectors/gen.sh` | yangi | generatorni vaqtinchalik papkada kompilyatsiya qilib ishga tushiradi |
| `windows/tools/check_exe.sh` | yangi | tarmoq/maxfiylik darvozasi + ASLR/DEP tekshiruvi |
| `windows/tests/test_net_gate.sh` | yangi | darvozaning o'zini sinash (sun'iy "yomon" exe'lar) |
| `windows/tests/vectors_bad/*.tsv`, `windows/tests/test_vectors_bad.sh` | yangi | format xatolari uchun 8 ta salbiy fayl va ularni sinovchi skript |
| `windows/tests/net_probe/probe_import.c`, `probe_loadlib.c`, `probe_url.c`, `probe_clean.c` | yangi | sinov uchun kichik dasturlar — faqat `build/` ga yig'iladi |
| `windows/build.sh` | o'zgaradi | test_vectors, ASLR/DEP flaglari, darvoza chaqiruvi |
| `windows/CLAUDE.md` | o'zgaradi | Docker buyrug'i (mount), fayllar xaritasi, Buyruqlar |
| `windows/docs/ARCHITECTURE.md`, `windows/docs/TESTING.md` | yangi | mazmun rejasi pastda |
| `windows/docs/android-prompts/0.md` | yangi | Android sessiyasi prompti — matn loyihasi **Ilova A** da |
| `windows/docs/STORE-READINESS.md`, `STATE.md`, `CHANGELOG.md`, `INDEX.md`, journal | o'zgaradi | yakun bosqichida (matnlar pastda) |

**O'zgarmaydi:** `src/*` (hammasi), `tests/test_engine.c`, `tests/test_consent*.c`, `res/*`, `installer/*`, `packaging/*`,
Android fayllari (`app/`, `tests/`, `tools/`, `docs/`, `build-apk.sh`).

### 1. `convert.tsv` formati v1
- **Kodlash:** UTF-8, **BOMsiz**, qator oxiri faqat **LF**, fayl LF bilan tugaydi; qator ≤ 4096 bayt.
- **Izoh:** `#` bilan boshlanadigan qator (0-ustundan); bo'sh qator — e'tiborsiz. Majburiy izoh qatorlari:
  `# format: 1` va `# android: Engine.java <sha256[0:12]> Transliterator.java <sha256[0:12]>` (generator yozadi).
- **Sarlavha:** birinchi izoh bo'lmagan qator aynan: `mode⇥opt⇥cat⇥in⇥want⇥note`.
- **Qator:** aynan 6 maydon (5 ta tab). `note` bo'sh bo'lishi mumkin, tab baribir yoziladi.

| Ustun | Qiymatlar | Ma'nosi |
|---|---|---|
| `mode` | `live` · `keys` · `text` · `cyr` | pastdagi rejimlar jadvali |
| `opt` | `-` · `tutuq` (faqat text/cyr) · `noundo` (faqat keys) | `tutuq` → `Transliterator.convert(in, true)`; `noundo` → `backspace_undo = 0` |
| `cat` | `[a-z_]+` | toifa (minimallar jadvali) |
| `in` | escape'li matn | kirish |
| `want` | escape'li matn; `?` = "generator to'ldirsin" | kutilgan natija |
| `note` | erkin matn (tab/LF yo'q) | izoh, lingvist belgisi, FARQ havolasi |

| Rejim | Orakul (kutilgan manbasi) | C (0-bosqich) | Java (Android prompti) |
|---|---|---|---|
| `live` | `Engine.convertText(in)` (= engine.c, D-011) | **tekshiriladi**: har belgi `engine_char` + qo'shimcha `engine_convert_text(in) == want` | `Engine.convertText` (+ tavsiya: `TypingLogic` ketma-ket) |
| `keys` | qo'lda yoziladi; Windows yadrosi semantikasi | **tekshiriladi** (`\b` → `engine_backspace`, `\k` → `engine_reset`) | o'tkaziladi (sanaladi) — Android ⌫/reset semantikasi boshqa |
| `text` | `Transliterator.convert(in, opt==tutuq)` | sanaladi: "o'tkazildi" (1-bosqich) | tekshiriladi |
| `cyr` | xuddi shu chaqiruv; `in` da kirill harf bor | sanaladi (1-bosqich) | tekshiriladi |

**Escape qoidalari** (`in`, `want`):
- `\\` → `\` · `\t` → TAB · `\n` → LF · `\r` → CR (3-bosqich CRLF matnlari uchun) · `\uXXXX` (4 ta katta hex, BMP,
  D800–DFFF man) · `\UXXXXXXXX` (8 hex, ≤ 10FFFF — emoji).
- Faqat `keys` da: `\b` = ⌫, `\k` = kursor/fokus o'zgardi (`engine_reset`). Boshqa rejimda — format xatosi.
- Boshqa `\x` — format xatosi. `want` maydoni aynan `?` — to'ldirish belgisi; haqiqiy `?` natija → `\u003F`.
- **Kanonik shakl (generator shunday yozadi, qo'lda ham shunday yozing):** quyidagilar **har doim** `\uXXXX` bilan:
  C0/C1 boshqaruv (tab/LF/CR — qisqa escape bilan), U+00A0, U+00AD, U+00B4 ´, U+02B9–U+02BD (ʹ ʺ **ʻ ʼ** ʽ), U+0300–U+036F
  (birikuvchi belgilar — `o\u0308` ko'rinsin), U+2000–U+200F, **U+2018 ‘, U+2019 ’**, U+201B ‛, U+2028–U+202F, U+2032 ′,
  U+2060–U+2064, U+3000, U+FEFF; maydon boshidagi/oxiridagi bo'sh joy → `\u0020`. ASCII `'` va `` ` `` — oddiy (ko'rinadi).
  Qolgan barcha belgilar (ş ö, kirill, «») — oddiy UTF-8. Sabab: lingvist va diff'da apostrof turlari aralashmasin.
- Takror: (`mode`,`opt`,`in`) juftligi takrorlanmaydi.
- **Shaxsiy ma'lumot yo'q:** email/URL faqat `example.com`/`example.org` (RFC 2606) yoki davlat saytlari (`gov.uz`);
  ism — umumiy ismlar (Shahzod, Is'hoq).

### 2. Toifalar va minimal sonlar (jami minimal 354; ROADMAP talabi ≥ 300)
| mode/cat | min | Qamrov (misollar) |
|---|---|---|
| live/asosiy | 25 | shahar, choy, o'zbek, tog', bog'cha, mashhur, Takomillashtirilgan |
| live/katta | 20 | SHAHAR, Shahar, sHahar (→ şahar), CHOY, Choy, O'ZBEK, G'ALABA, Cho'lpon |
| live/apostrof | 24 | **6 apostrof × {o, O, g, G}** — `'` `` ` `` `\u2018` `\u2019` `\u02BB` `\u02BC` (qamrov testda hisoblanadi) |
| live/apostrof_yoq | 6 | ´ ʹ ′ ‛ ʽ `"` — **almashmaydi** (hozirgi xatti-harakat; kengaytirish — D-011 qarori, ROADMAP "Kutayotgan g'oyalar") |
| live/tutuq | 12 | ma'no, san'at, ta'lim, e'lon, mas'ul, qal'a, she'r (→ şe'r), jur'at, a'zo, mo''tadil |
| live/ajratuvchi | 10 | Is'hoq, as'hob, is'hol, mus'haf, Is‘hoq, Isʼhoq, ISʼHOQ — **ş EMAS** |
| live/oddiy | 12 | kassa, issiq, massa, "s h", Afg'on…, ghost (g+h almashmaydi), sx, cx |
| live/zanjir | 12 | shh → şh, ssh → sş, o'' → ö', o'g'il, g'o'za, sho'rva, choshgoh |
| live/texnik | 10 | `https://shop.example.com` → `https://şop.example.com` (jonli rejim **himoya qilmaydi** — hujjatlash), email, `C:\Users\shahzod` |
| live/qisqartma | 8 | MChJ → MÇJ, AQSh → AQŞ, O'zMU → ÖzMU, ToshDU → ToşDU, BMT |
| live/aralash | 8 | `Тошкент shahri` → `Тошкент şahri` (kirill tegilmaydi), raqam+harf, emoji `\U0001F600` |
| live/matn | 8 | gaplar, tinish belgilari, «» |
| keys/bekor | 12 | `sh\bow` → show, `ch\beck`, `o'\b` → o', `sh\b\b` → s |
| keys/reset | 6 | `s\kh` → sh, `s\k\bh` → h, `o\k'` → o' |
| keys/oddiy_bs | 4 | `sa\bh` → ş, `s\bsh` → ş |
| keys/tarix | 2 | 64+ belgi, keyin `sh` (tarix siqilishi `engine.c:37-40`) |
| keys/noundo | 2 | opt=`noundo`: `sh\bow` → `ow`… (⌫ oddiy o'chiradi) |
| text/asosiy | 15 | live/asosiy so'zlarining bir qismi — live == text ekanini ko'rsatadi |
| text/texnik | 12 | `https://…`, `http://`, `www.shahar.uz`, `shahzod@example.com`, `(www.shop.uz)` (**qavs — texnik emas**, Android xatti-harakati hujjatlanadi), `shop.uz` (www'siz domen) |
| text/tutuq | 12 | opt=`tutuq` ≥ 8: ma'no → maʼno, `'salom'` (tirnoq tegilmaydi), o' → ö (tutuq emas) |
| text/ajratuvchi | 5 | Is'hoq, as'hob |
| text/raqam | 6 | 2026-yil, 1-sinf, `5 000 so'm`, telefon, sana |
| text/qisqartma | 6 | MChJ, AQSh, O'zR |
| text/bosliq | 6 | TAB, LF, CRLF, **NBSP oldidagi URL** (`x\u00A0https://…` — Java bo'sh joy demaydi), U+202F, U+3000 |
| text/aralash | 8 | `Salom, Тошкент!`, homoglif `Тoшкент` (lotin o), lotin+kirill gap |
| cyr/harflar | 20 | **35 harfning har biri** kichik va katta ko'rinishda kamida 1 marta (qamrov testda hisoblanadi) |
| cyr/ye | 12 | ер, Ер, поезд, объект, съезд, мебель, кетди, ЕИ |
| cyr/ts | 10 | цирк, Цех, милиция, концерт, лицей, абзац, кварц, Цицерон |
| cyr/yoyuya | 12 | ёмғир, актёр, дунё, юлдуз, ЁШЛИК, Ёшлик, Я, `Я КЕЛДИМ` |
| cyr/belgi | 10 | маъно, мўъжиза, альбом, тыква, эртак; opt=`tutuq` ≥ 4 |
| cyr/sh_ajratuvchi | 5 | Исҳоқ, асҳоб, ИСҲОҚ, мусҳаф |
| cyr/katta | 12 | ЎЗБЕКИСТОН ЧЕМПИОН, АҚШ, МЧЖ, ЎзМУ, ЮНЕСКО |
| cyr/rus | 12 | цирк, концерт, **район**, компьютер, вертолёт, революция, июнь, станция, борщ |
| cyr/texnik | 4 | `сайт: https://gov.uz/ru ва шаҳар` |
| cyr/gap | 6 | gaplar, «», raqamlar, ko'p qator |

**Majburiy kirishlar** (ROADMAP so'zlari, grep bilan tekshiriladi): live — `ma'no`, `san'at`, `Is'hoq`, `as'hob`, `SH…`,
`Sh…`; cyr — `цирк`, `концерт`, `район`.
**Ataylab qo'yiladigan "savol" qatorlari:** qo'lda `want` yoziladi (lingvistik kutilgan), generator Android natijasi bilan
solishtiradi va FARQ bo'lsa foydalanuvchiga ko'rsatadi (W-010 — tuzatilmaydi). Nomzodlar: `Я КЕЛДИМ` (Android ehtimol
`Ya KELDIM`), `(www.shop.uz)`, NBSP+URL. Natija qanday bo'lsa — faylga **Android natijasi** yoziladi.

### 3. Generator (`windows/tools/vectors/`) — W-013
```
sh windows/tools/vectors/gen.sh check [tsv]          # standart tsv = shared/vectors/convert.tsv; chiqish 0 / 2 (FARQ) / 1 (xato)
sh windows/tools/vectors/gen.sh write <yangi.tsv> [tsv]   # yangi fayl; mavjud bo'lsa yoki == kirish — rad (QAT'IY 4)
```
- `gen.sh`: repo ildizini aniqlaydi; JDK — `$JAVA_HOME` yoki `~/.jdks/temurin-21.0.12.1` (Android CLAUDE.md); `mktemp -d` ga
  `javac -encoding UTF-8 -d $TMP app/src/main/java/uz/yangialifbo/keyboard/Engine.java …/Transliterator.java
  windows/tools/vectors/GenVectors.java` → `java -Dstdout.encoding=UTF-8 -cp $TMP uz.yangialifbo.keyboard.GenVectors …` →
  `rm -rf $TMP`. Android fayllari **faqat o'qiladi**; `.class` lar repo ichiga tushmaydi.
- **Toza manba sharti:** `git diff --quiet HEAD -- <Engine.java> <Transliterator.java>` muvaffaqiyatsiz bo'lsa (parallel
  Android sessiyasining commit qilinmagan o'zgarishi) — `write` rad etadi (`--allow-dirty` faqat qo'lda, journal'da sabab bilan).
- `GenVectors` (lambda'siz, JDK'dan tashqari hech narsa):
  - `static String unescape(String f, boolean keys)`, `static String escape(String s)` — kanonik shakl;
  - `static String oracle(String mode, String opt, String in)` — `live` → `Engine.convertText(in)`; `text`/`cyr` →
    `Transliterator.convert(in, "tutuq".equals(opt))`; `keys` → `null` (orakul yo'q);
  - `check`: har qator uchun `want` (`?` bo'lmasa) == orakul; natija `android: live N/N · text N/N · cyr N/N · FARQ K ·
    to'ldirilmagan(?) M · keys o'tkazildi P`; FARQ ro'yxati: `qator, in, want(qo'lda), android` (escape'li);
  - `write`: izoh/bo'sh qatorlar joyida saqlanadi, `# android:` qatori yangilanadi (SHA-256 — `MessageDigest`), har qator
    kanonik escape bilan, `want` = orakul natijasi (`keys` — o'zgarishsiz), FARQ qatorlar `note` ga `FARQ(qo'lda: …)` qo'shiladi
    va hisobot `windows/build/vectors/farq.txt` ga ham yoziladi; chiqish kodi FARQ bo'lsa 2.
  - Idempotentlik: `write` natijasini qayta `write` qilish bayt-bayt bir xil fayl beradi.
- **FARQ = foydalanuvchiga xabar** (W-010): developer tuzatmaydi; `farq.txt` journal'ga ko'chiriladi va yakuniy hisobotda
  ko'rsatiladi. Foydalanuvchi "Android to'g'ri" desa — `note` dagi `FARQ` belgisi olib tashlanadi; "Android xato" desa —
  Android sessiyasiga prompt (Transliterator tuzatish), keyin qayta generatsiya.

### 4. C testi `windows/tests/test_vectors.c`
```c
int main(int argc, char **argv);   /* argv[1] — tsv yo'li; standart "../shared/vectors/convert.tsv" */
static int  utf8_decode(const unsigned char *s, int n, u32char *out, int max);   /* noto'g'ri UTF-8 → -1 */
static int  unescape(const char *f, int n, u32char *out, int max, int keys);     /* \b → 0x08, \k → 0xFFFFFFFF */
static int  run_live(const u32char *in, int n, u32char *out, int max);           /* fresh Engine, engine_char */
static int  run_keys(const u32char *in, int n, int undo, u32char *out, int max); /* test_engine.c:14-33 modeli */
static void print_escaped(const u32char *s, int n);                              /* XATO chiqishida ko'rinmas belgilar \uXXXX */
```
- Format tekshiruvi (har biri — `FORMAT <qator>: <sabab>`, exit 1): BOM, CR, noto'g'ri UTF-8, sarlavha, maydon soni,
  noma'lum `mode`/`opt`, ruxsatsiz escape, `want == "?"`, takror kalit, `# format: 1` yo'q.
- `live`: ekran = `run_live`; **va** `engine_convert_text(in) == want` (ikkala hisob alohida).
- `keys`: `run_keys` (`opt=noundo` → `e.backspace_undo = 0`).
- `text`/`cyr`: faqat format va escape tekshiriladi, sanaladi.
- **Qamrov:** jami ≥ 300; 2-bo'lim jadvalidagi har (`mode`,`cat`) minimal (`static const struct {const char *mode, *cat;
  int min;} MINS[]`); live/apostrof — 24 juftlik (6 apostrof × o O g G) har biri kamida bir marta; cyr — 35 harf × 2 registr;
  `text/tutuq` va `cyr/belgi` da `opt=tutuq` minimallari.
- Chiqish (yagona yakuniy qator, `test_engine` uslubida):
  `vektorlar: 362 qator · live 160/160 (convert_text 160/160) · keys 26/26 · o'tkazildi: text 72, cyr 104 (1-bosqich) · qamrov OK`
- `build.sh` ga (`test_consent_edge` dan keyin):
  `gcc -Wall -Wextra -O2 -o build/test_vectors tests/test_vectors.c src/engine.c && ./build/test_vectors ../shared/vectors/convert.tsv`
  Fayl topilmasa: `test_vectors: ../shared/vectors/convert.tsv topilmadi — Docker'da shared/ mount qilinganmi? (TESTING.md)`, exit 1.
- **Docker buyrug'i** (`windows/CLAUDE.md`, `TESTING.md`): `-v "E:/Yangi-Alifbo/windows:/r/windows" -v
  "E:/Yangi-Alifbo/shared:/r/shared:ro" -w /r/windows` — `shared/` faqat o'qish uchun, Android fayllari konteynerga
  umuman kirmaydi.

### 5. Tarmoq/maxfiylik darvozasi — W-014
```
sh tools/check_exe.sh [--src <papka>] [--setup] <pe-fayl>     # 0 = toza, 1 = darvoza yopildi
```
Vositalar: `OBJDUMP` (standart `x86_64-w64-mingw32-objdump`), `STRINGS` (standart `x86_64-w64-mingw32-strings`, bo'lmasa
binutils `strings`) — Docker'dagi `mingw-w64` bilan keladi (aniq paket tarkibi **TEKSHIRILMAGAN** — developer birinchi
yig'ishda `command -v` bilan tasdiqlaydi). Tekshiruvlar tartibi:
1. **Importlar** (`objdump -p` → `DLL Name:`): (a) **denylist** (registrsiz) `ws2_32 wsock32 wininet winhttp urlmon dnsapi
   iphlpapi mswsock netapi32 websocket webio` → `DARVOZA: tarmoq DLL <nom>`; (b) faqat asosiy exe uchun **allowlist** —
   o'zgaruvchi `ALLOW_DLLS` = 0-bosqichdan **oldingi** build'ning aniq ro'yxati (kutilgan: ADVAPI32 KERNEL32 msvcrt ole32
   SHELL32 USER32 — STORE-READINESS 2026-10-28; rozilik oynasidan keyin COMCTL32/GDI32 qo'shilgan bo'lishi mumkin — developer
   Docker'da o'lchab yozadi). Ro'yxatda yo'q DLL → `DARVOZA: yangi DLL <nom> — QAT'IY 1, foydalanuvchi roziligi`.
2. **Delay-import:** `objdump -p` data directory jadvalidagi "Delay Import Directory" qatorida manzil va hajm 0 bo'lishi
   shart. Chiqish formati **TEKSHIRILMAGAN** (research §8.1, ochiq savol 9) — developer avval `objdump -p dist/YangiAlifbo.exe`
   ni ko'rib, grep'ni shu formatga moslaydi va TESTING.md ga misol qatorini yozadi.
3. **Satrlar** (faqat asosiy exe; `--setup` da o'tkaziladi — NSIS stub o'z URL satrlarini saqlashi mumkin, **TEKSHIRILMAGAN**):
   `strings -a` va `strings -a -el` chiqishidan avval **oq ro'yxat** satrlari olib tashlanadi (aniq:
   `http://schemas.microsoft.com/SMI/2005/WindowsSettings`, `http://schemas.microsoft.com/SMI/2016/WindowsSettings`),
   keyin `grep -iE` `(ws2_32|wsock32|wininet|winhttp|urlmon|dnsapi|iphlpapi|mswsock|netapi32|websocket|webio)(\.dll)?|
   https?://|ftp://` → topilsa `DARVOZA: satr <…>`. Birinchi yig'ishda CRT/libgcc satrlaridan soxta topilma chiqsa — oq
   ro'yxatga **aniq satr** bilan qo'shiladi va journal'da asoslanadi (pattern bilan emas). Kelajakda siyosat URL'i (W-008 —
   oddiy matn) kodga kirsa — o'sha aniq URL oq ro'yxatga, privacy-guard ko'rib.
4. **Manba** (`--src src`): `grep -nE 'LoadLibrary|GetProcAddress|CoGetClassObject|CoCreateInstanceEx|URLDownload|
   InternetOpen|WinHttp|WSAStartup|getaddrinfo|gethostbyname|\bsocket[[:space:]]*\(|ShellExecute|CreateProcess|WinExec|
   OpenClipboard|GetClipboardData|OutputDebugString'` → 0 bo'lishi kerak; `CoCreateInstance` — faqat `MY_CLSID_CUIAutomation`
   bor qatorda (hozir `main.c:210`), boshqasi → `DARVOZA`. (Bufer/log — QAT'IY 2 ham shu darvozada.)
5. **ASLR/DEP** (#27): `objdump -p` `DllCharacteristics` ostida: 64-bit exe — `HIGH_ENTROPY_VA`, `DYNAMIC_BASE`, `NX_COMPAT`
   uchalasi; `--setup` (32-bit NSIS) — `DYNAMIC_BASE`, `NX_COMPAT`. Yo'q bo'lsa `DARVOZA: <bayroq> yo'q`.
- Muvaffaqiyat qatori: `darvoza OK: dist/YangiAlifbo.exe (DLL 6/6 ruxsatli · delay 0 · satr 0 · manba 0 · ASLR/DEP 3/3)`.
- **`build.sh` o'zgarishi:** link qatoriga `-Wl,--dynamicbase,--nxcompat,--high-entropy-va` (research §7); `makensis`
  dan keyin `sh tools/check_exe.sh --src src dist/YangiAlifbo.exe`, `sh tools/check_exe.sh --setup dist/YangiAlifbo-Setup-*.exe`,
  oxirida `sh tests/test_net_gate.sh`. `set -e` tufayli istalgan nol bo'lmagan chiqish yig'ishni to'xtatadi. `-l` ro'yxati
  **o'zgarmaydi**.
- **Darvozani sinash (build.sh ni o'zgartirmasdan):** `tests/test_net_gate.sh` sinov exe'larini **faqat `build/net_probe/`**
  ga yig'adi va `check_exe.sh` natijasini tekshiradi:

| # | Sinov exe | Qanday yig'iladi | Kutilgan |
|---|---|---|---|
| G1 | `probe_import.exe` | `WSAStartup` chaqiradi, `-lws2_32` (sun'iy tarmoq importi) | exit 1, `tarmoq DLL WS2_32` |
| G2 | `probe_loadlib.exe` | `LoadLibraryW(L"winhttp.dll")` (UTF-16 satr), `--src tests/net_probe` | exit 1 (satr **va** manba) |
| G3 | `probe_url.exe` | `"https://example.com"` satri | exit 1, `satr` |
| G4 | `probe_clean.exe` | `-Wl,--disable-nxcompat,--disable-dynamicbase` | exit 1, `NX_COMPAT yo'q` |
| G5 | `dist/YangiAlifbo.exe` | haqiqiy build | exit 0 |

  Chiqish: `test_net_gate: 5/5 o'tdi`. Sinov exe'lari `dist/` ga tushmaydi; installer faqat `dist/${APP_EXE}` ni oladi
  (`setup.nsi:82`). Nega `EXTRA_LIBS` emas — "Muqobillar"ga qarang.

### 6. Hujjatlar — mazmun rejasi
**`windows/docs/ARCHITECTURE.md`** (developer yozadi, har da'vo `fayl:qator` bilan):
1. Sxema: `wWinMain` → mutex → `settings.ini` → rozilik (`consent.c`, `IDD_CONSENT`) → "Roziman" bo'lsa: hook'lar, UIA oqimi,
   taymer (qayta hook, 5 daq.), Ctrl+Alt+U, tray.
2. Tugma yo'li: `kb_proc` (`main.c:286-329`) → injected filtr (`290`) → `check_foreground`/`process_blocked` (`168-178`,
   `119-166`) → parol himoyasi (`308-309`) → `key_to_char` (`ToUnicodeEx`, `246-261`) → `engine_char`/`engine_backspace` →
   `send_action` (`SendInput`, `INJECT_MAGIC`, `229-243`) → keyup yutish (`295`, `325`). Sichqoncha → `engine_reset` (`331-334`).
3. UIA oqimi: `focus_watcher` (`205-226`), 40/300 ms, `g_inPassword` (Interlocked), faqat `IsPassword`.
4. `engine.c` modeli: `hist[64]` faqat xotirada, juftlik qoidasi, ⌫ bekor; D-011 va W-010 paritet zanjiri
   (`Engine.java`/`Transliterator.java` → generator → `convert.tsv` → C va Java testlari) — diagramma.
5. `settings.ini` kalitlari (`main.c:55-88` dan aniq ro'yxat) va saqlanmaydigan narsalar.
6. Tarqatish: NSIS (per-user, `/S`, `/S /CONSENT=1`, HKCU\Run) va MSIX (loose-file prototip, `windows.startupTask`,
   `%APPDATA%` real — M8).
7. Maxfiylik chegaralari va ularni kafolatlovchi tekshiruvlar (darvoza, privacy-guard).
8. Kelajak bo'g'inlari (1-bosqich matn yadrosi, 2 — TextPattern, 3 — konvertor exe, 7 — TSF) — bir qatordan.

**`windows/docs/TESTING.md`**:
1. **Muhit va vositalar** (research §1): Docker `ubuntu:24.04` + `gcc mingw-w64 nsis` (binutils objdump/strings shu bilan);
   yangi Docker buyrug'i (shared ro mount); JDK 21 (lokal, faqat generator); Windows SDK mustaqil installer (MakeAppx,
   SignTool, WACK — VS shart emas [research 20][22]; feature nomlari **TEKSHIRILMAGAN**) — 6-bosqichda; NuGet BuildTools'da
   WACK yo'qligi **TEKSHIRILMAGAN**.
2. **Avtomatik to'plamlar** jadvali: test_engine 37 · test_consent 190 · test_consent_edge 656 · test_vectors · check_exe ×2 ·
   test_net_gate 5 · (lokal) `gen.sh check`; har biri uchun buyruq va kutilgan yakuniy qator.
3. **Vektorlar oqimi** (pastdagi "Ish oqimi" 1–8) va FARQ bilan ishlash (W-010).
4. **Qo'lda sinovlar:** rozilik M1–M17 ([[design/consent-dialog]]), MSIX M0–M9 ([[design/msix-prototype]]), yangi audit
   ro'yxati **A1–A8** (pastda "Test rejasi").
5. Natijani yozish: journal shabloni (buyruq + chiqish), PASS/FAIL jadvali.

### 7. Audit natijalari (research §2–6) — kod tuzatilmaydi
**STORE-READINESS qatorlari — yangi matn** (yakun bosqichida qo'yiladi):

| # | Holat | Dalil (yangi) | Nima qilish kerak | Bosqich |
|---|---|---|---|---|
| 20 | ✅ | `main.c` tray ikonka/tooltip; research §6 [13]: "Only the user can promote an icon" — dasturiy yo'l yo'q; `IsPromoted` registri hujjatsiz — ishlatilmaydi | Rozilik oynasi/README/listing: "ikonkani ^ dan panelga sudrang"; `NIF_GUID` — ixtiyoriy (cheklovlari TEKSHIRILMAGAN) | 0 audit ✅ → 6 (matn) |
| 22 | ❓ | research §5 [10][11][12]: Defender mezoniga tushmaydi (yig'ish/yuborish yo'q, rozilik bor); imzosiz EXE — har versiyada SmartScreen, Win11 Smart App Control **bloklaydi**; Store MSIX — ogohlantirishsiz; boshqa AV heuristikasi TEKSHIRILMAGAN | 6-bosqich: VirusTotal + WDSI "Software developer" yuborish (ixtiyoriy profilaktika); NSIS imzosi — STATE ochiq savol 3 | 0 audit ✅ → 6 |
| 23 | ✅ | `tools/check_exe.sh` (import allow/deny, delay-import, satrlar, manba) `build.sh` da; `test_net_gate 5/5` | — | 0 ✅ |
| 24 | ✅ | `app.manifest:5` asInvoker, uiAccess=false; UIAccess bizga yopiq (imzo + Program Files [4][7], WACK) | — | 0 ✅ |
| 25 | ✅ (2 bo'shliq) | `main.c:143-163` `TokenElevation`, `308-312` o'tkazish; research §2: UIPI IL'ga asoslangan, SendInput rad etilishi jim [2] | `/vazifa` "Kiritish ishonchliligi": IL tekshiruvi + SendInput natijasi (pastda) | 0 audit ✅ → keyingi /vazifa |
| 27 | ✅ | `build.sh` link flaglari aniq; `check_exe.sh` DllCharacteristics (exe 3/3, setup 2/2); `test_net_gate` G4 | — | 0 ✅ |
| 37 | ❓ | research §1 [20][22][23]: WACK/MakeAppx/SignTool mustaqil Windows SDK'da, VS shart emas; WACK tavsiya, majburiy emas ("Store may apply all tests"); faqat Windows'da, admin konsol | 6-bosqich: SDK (Signing Tools, App Certification Kit, MSIX vositalari — nomlar TEKSHIRILMAGAN) o'rnatish, `appcert.exe test …` hisobotini dalil sifatida saqlash | 0 audit ✅ → 6 |

**Topilgan kod xavflari → STATE "Ma'lum muammolar" + keyingi `/vazifa` taklifi:**

| Xavf | Dalil | Harf yo'qoladimi | Daraja | Taklif |
|---|---|---|---|---|
| `SendInput` qaytgan qiymati tekshirilmaydi | `main.c:242`; asl tugma baribir yutiladi `main.c:323-326` | **Ha**: `s`+`h` → `h` yutiladi, ⌫/`ş` yetib bormaydi → ekranda `s` qoladi; engine holati ham noto'g'ri | **O'RTA** (kam uchraydi: `BlockInput`/boshqa oqim bloklashi [2]) | `send_action` → yuborilgan son; `< n` bo'lsa `engine_reset` + `CallNextHookEx` (tugma o'tadi). UIPI holatini ushlamaydi [2] |
| `TokenElevation` o'rniga IL emas | `main.c:150`, `157` | **Ha** (UIPI jim rad etadi) — yuqori IL, lekin elevated bo'lmagan oynalarda (UIAccess: osk, Lupa — IL **TEKSHIRILMAGAN**) | **PAST** (bunday oynaga yozish kam) | `TokenIntegrityLevel` taqqoslash (fokus IL > o'zimizniki → blok); advapi32 allaqachon bor |
| To'liq ekran o'yinlar | `main.c:314-327` (mantiq), research §4 [8][9] | Yo'q (matn emas), lekin `s`+`h`/`o`+`'` o'yin boshqaruvini buzadi | **O'RTA** (o'yinchilar uchun ko'rinadigan nosozlik) | oyna almashganda `SHQueryUserNotificationState` = `QUNS_RUNNING_D3D_FULL_SCREEN` → blok (hook ichida emas); borderless — TEKSHIRILMAGAN; README: "o'yinda Ctrl+Alt+U" |
| UWP ilovani ExcludeApps bilan istisno qilib bo'lmaydi | `main.c:128-141` (jarayon nomi), research §3 [25] (ikkilamchi) | Yo'q | **PAST** | hujjatlash ("UWP nomi bilan ishlamaydi") yoki CoreWindow PID — keyinroq |
| Jonli rejim URL/email/yo'llarni ham o'giradi | `engine.c:66-88` (maydon turi yo'q); vektorlar `live/texnik` | Yo'q (⌫ bilan bekor) | **PAST** (mavjud xatti-harakat) | 2-bosqich (TextPattern) / 7 (TSF InputScope) da qayta ko'rish |

**Taklif:** J'dan keyingi alohida `/vazifa` "Kiritish ishonchliligi" — birinchi uch qator (faqat `main.c`, D-011 ga
ta'sir yo'q, yangi `-l` yo'q; shell32 allaqachon bog'langan). STATE'dagi parol himoyasi `/vazifa` si bilan birlashtirmaslik
(har biri alohida dalil bilan).

## Ish oqimi (developer → lingvist → tester)
1. `shared/vectors/README.md` (format), `test_vectors.c`, `GenVectors.java` + `gen.sh`, `check_exe.sh`, probe'lar, `build.sh`.
2. Baseline: **o'zgarishdan oldin** Docker'da `objdump -p dist/YangiAlifbo.exe` (DLL ro'yxati, DllCharacteristics, delay
   qatori formati) — journal'ga; `ALLOW_DLLS` shundan.
3. Qatorlar: developer `windows/build/vectors/draft.tsv` ga yozadi (`want` — `?` yoki qo'lda kutilgan; `keys` — qo'lda).
4. `gen.sh write windows/build/vectors/convert.tsv windows/build/vectors/draft.tsv` → hisobot (to'ldirildi M, FARQ K).
5. Developer diff'ni ko'radi → `shared/vectors/convert.tsv` ga **nusxa** (yangi fayl birinchi marta; keyingi o'zgarishlar —
   doim `write` → yangi fayl → ko'rib → ko'chirish).
6. Docker `sh build.sh` → test_vectors, darvoza, net_gate.
7. **linguist** (developer generatsiyadan keyin, tester'dan oldin): butun `text`/`cyr` `want` ustunini va `live` qamrovini
   ko'radi; xulosa — (a) qamrov yetarlimi (ROADMAP ro'yxati), (b) Android natijasi lingvistik xato bo'lgan qatorlar ro'yxati
   (W-010: tuzatilmaydi, `note` ga `lingvist: …`, foydalanuvchiga), (c) qo'shish kerak bo'lgan so'zlar → 3-qadamga qaytish.
8. `gen.sh check` (exit 0 yoki faqat foydalanuvchiga aytilgan FARQ'lar) → windows-tester → privacy-guard → yakun.

## Muqobillar va tanlov sababi
| Masala | Tanlov | Rad etilgan va sababi |
|---|---|---|
| Vektor formati | Bitta TSV, 6 ustun, `\u` escape | **JSON** — C'da parser kerak (kutubxonasiz katta kod), lingvist uchun o'qish qiyin; **har rejim alohida fayl** — ROADMAP "bitta fayl" (QAT'IY 5), minimallar va takror tekshiruvi tarqaladi; **escape'siz TSV** — ʻ ʼ ‘ ’ ko'zda farqlanmaydi, tab/LF buzadi |
| Kutilgan natija manbasi | Android klasslarini vaqtinchalik papkada ishga tushiruvchi Java generator (Windows'da) | **Faqat qo'lda** — Transliterator'dan sekin uzoqlashadi (W-010 buziladi); **Android sessiyasi generatsiya qilsin** — har iteratsiya ikki sessiya orasida prompt, Windows o'z vektorini mustaqil yangilay olmaydi (W-009 egalik); **Python'da qayta yozish** — uchinchi implementatsiya = uchinchi haqiqat manbai |
| Android'ning jonli semantikasi | `live` (umumiy, ⌫/reset'siz) + `keys` (faqat Windows) | **Bitta `live` rejimi ⌫ bilan** — Android `TypingLogic` maydondan o'qiydi va vaqt oynasi bor (`TypingLogic.java:35-62`), reset tushunchasi yo'q → soxta FARQ'lar |
| C testi | Alohida `test_vectors.c` | **`test_engine.c` ni kengaytirish** — 37/37 hisobi o'zgarmasligi qabul sharti; format/qamrov tekshiruvi yadro testidan ajralgani yaxshi |
| Darvoza joyi | Alohida `tools/check_exe.sh` + `tests/test_net_gate.sh` probe'lari | **build.sh ichida inline** — darvozani "yomon" exe bilan sinab bo'lmaydi; **`EXTRA_LIBS` muhit o'zgaruvchisi** — mahsulot link qatori tashqaridan o'zgaruvchan bo'ladi (tasodifan `ws2_32` li exe `dist/` ga tushishi mumkin), QAT'IY 1 ruhiga zid; **faqat denylist** — yangi noma'lum DLL o'tib ketadi, allowlist "`-l` faqat rozilik bilan" qoidasini mexanik kafolatlaydi |
| Dinamik tekshiruv | Yo'q (6-bosqichda ixtiyoriy, qo'lda: Firewall/ProcMon) | Docker'da Windows yo'q; statik + manba darvozasi yetarli |
| Docker mount | `windows` rw + `shared` **ro** | **Butun repo rw** — Android fayllari konteynerda yoziladigan bo'ladi (QAT'IY 7 xavfi); **`shared` ni `windows/` ga nusxalash** — ikki nusxa, drift |
| ASLR/DEP | Flaglar aniq + objdump tekshiruvi | **Standartga tayanish** — boshqa toolchain/eski binutils'da jim yo'qoladi [15] |

## Xavflar
- **Maxfiylik:** vektorlarda shaxsiy ma'lumot yo'q (faqat lug'at so'zlari, `example.com`); generator hech narsani tarmoqqa
  yubormaydi, `.class` lar vaqtinchalik papkada o'chiriladi. Probe exe'lar `ws2_32`/URL satrini ataylab o'z ichiga oladi —
  faqat `build/net_probe/`, `dist/` va installer'ga tushmaydi (`setup.nsi:82` faqat `dist/${APP_EXE}`); privacy-guard buni
  alohida tekshiradi. `-l` ro'yxati o'zgarmaydi.
- **Barqarorlik (hook/fokus):** ilova kodi o'zgarmaydi — hook vaqti, fokus, SendInput xatti-harakati aynan avvalgidek;
  audit topilmalari faqat ro'yxatga olinadi. ASLR flaglari Docker build'da allaqachon yoqiq (research §7) — binar xatti-harakati
  o'zgarmaydi.
- **D-011 / W-010 paritet:** `engine.c` va `Engine.java` **o'zgarmaydi**. Android'ga ta'sir: faqat prompt orqali (yangi Java
  test + D-yozuv); Windows sessiyasi Android fayllariga tegmaydi. Parallel sessiyaning commit qilinmagan `Transliterator`
  o'zgarishi vektorlarga kirib qolmasligi — `gen.sh` toza-manba sharti va `# android:` SHA qatori.
- **Java ↔ C semantikasi (1-bosqich uchun ogohlantirish):** `Character.isLetter` (ʻ ʼ — harf, Lm), `isWhitespace` (NBSP,
  U+2007, U+202F — **emas**; U+3000, U+2028 — ha), `isUpperCase`/`toLowerCase` kirillda — C'da qo'lda jadval kerak bo'ladi;
  `text/bosliq`, `cyr/harflar`, `live/apostrof` toifalari shuni ushlaydi.
- **NFC ziddiyati (1-bosqich):** ROADMAP "natija doim NFC", lekin `Transliterator` normallashtirmaydi (`o\u0308` o'zgarishsiz)
  → 0-bosqichda birikuvchi belgili vektor **yozilmaydi**; 1-bosqich dizaynida foydalanuvchi qarori (paritet vs NFC).
- **Darvoza soxta topilmalari:** statik CRT/libgcc satrlari, NSIS stub'i — birinchi yig'ishda baseline; oq ro'yxat faqat
  aniq satr bilan. Delay-import chiqish formati TEKSHIRILMAGAN. COM orqali tarmoq (CLSID ikkilik) satrlar bilan
  ushlanmaydi — manba grep'i (`CoCreateInstance` oq ro'yxati) yagona himoya (research §8.3).
- **Docker buyrug'i o'zgaradi:** eski buyruq bilan `test_vectors` aniq xabar bilan yiqiladi (jim o'tib ketmaydi).
- **Store siyosati:** yangi ruxsat/capability yo'q; #23/#27 uchun dalil kuchayadi; #22/#37 — 6-bosqichga.
- **Parallel sessiya:** `shared/` — yangi ildiz papka; commit faqat `git add shared/vectors windows/…` nomlari bilan;
  Android sessiyasi `shared/` ni yozmaydi (prompt'da aniq).

## QABUL MEZONLARI
1. `shared/vectors/convert.tsv` mavjud: `head -c 3 | od -An -tx1` ≠ `ef bb bf`; `grep -c $'\r'` = **0**; `grep -c '^# format: 1$'` = 1.
2. Docker'da `sh build.sh` chiqishi (EXIT=0) quyidagilarni o'z ichiga oladi:
   `37/37 test o'tdi` · `190/190` · `656/656` (o'zgarmagan) · `vektorlar: N qator · live L/L (convert_text L/L) · keys K/K ·
   o'tkazildi: text T, cyr C (1-bosqich) · qamrov OK`, bunda **N ≥ 354, L ≥ 155, K ≥ 26, T ≥ 70, C ≥ 103** va 2-bo'lim
   jadvalidagi har toifa minimali bajarilgan (test o'zi tekshiradi, aks holda exit 1).
3. Qamrov: live — 24/24 (apostrof × o O g G); cyr — 35 harf × 2 registr; majburiy kirishlar (`ma'no`, `san'at`, `Is'hoq`,
   `as'hob`, `цирк`, `концерт`, `район`) — `grep -c` har biri ≥ 1.
4. Lokal (Git Bash, JDK 21): `sh windows/tools/vectors/gen.sh check` → `android: live L/L · text T/T · cyr C/C · FARQ 0`
   exit 0, **yoki** FARQ > 0 bo'lsa — har biri journal'da ro'yxat bilan va yakuniy hisobotda foydalanuvchiga aytilgan.
5. Idempotentlik: `gen.sh write build/vectors/re.tsv shared/vectors/convert.tsv` → `cmp` bilan `convert.tsv` ga **bayt-bayt teng**.
6. Darvoza: build chiqishida `darvoza OK: dist/YangiAlifbo.exe (…)`, `darvoza OK: dist/YangiAlifbo-Setup-…exe (…)` va
   `test_net_gate: 5/5 o'tdi` (G1 `-lws2_32` importi, G2 LoadLibrary satri+manba, G3 URL satri, G4 NX/ASLR'siz — har biri
   exit 1; G5 haqiqiy exe — exit 0).
7. DLL ro'yxati: `objdump -p dist/YangiAlifbo.exe | grep "DLL Name"` — 0-bosqichdan oldingi baseline bilan **aynan bir xil**
   (journal'da ikkalasi); `build.sh` dagi `-l` qismi o'zgarmagan (`git diff build.sh` da `-l` qatori yo'q).
8. ASLR/DEP: exe `DllCharacteristics` da `HIGH_ENTROPY_VA DYNAMIC_BASE NX_COMPAT`; setup'da `DYNAMIC_BASE NX_COMPAT`.
9. O'zgarmaganlik: `git diff --stat -- windows/src windows/tests/test_engine.c windows/tests/test_consent.c
   windows/tests/test_consent_edge.c windows/res windows/installer app tests tools docs build-apk.sh` — bu sessiyadan **bo'sh**.
10. Hujjatlar: `windows/docs/ARCHITECTURE.md` (6-bo'limdagi 8 band), `TESTING.md` (5 band, A1–A8, yangi Docker buyrug'i),
    `windows/docs/android-prompts/0.md` (Ilova A ning A–F bo'limlari), `shared/vectors/README.md` mavjud.
11. Lingvist xulosasi journal'da: ko'rilgan qatorlar soni, (b) ro'yxati (yoki "0"), qamrov bo'yicha "yetarli" yoki qo'shilganlar.
12. STORE-READINESS #20 #22 #23 #24 #25 #27 #37 — 7-bo'limdagi matn bilan yangilangan; STATE "Ma'lum muammolar" ga 7-bo'limdagi
    5 qator (daraja bilan) qo'shilgan.
13. privacy-guard: yangi tarmoq/bufer/log kodi yo'q, probe'lar `dist/` da yo'q (`ls dist` — faqat `YangiAlifbo.exe`,
    `YangiAlifbo-Setup-<ver>.exe`), vektorlarda shaxsiy ma'lumot yo'q.

## Test rejasi
**Avtomatik (Docker, `sh build.sh`):**
- `test_engine` 37/37, `test_consent` 190/190, `test_consent_edge` 656/656 — o'zgarmagan.
- `test_vectors`: format xatolari uchun developer qo'shimcha **salbiy** sinov fayllarini `tests/vectors_bad/*.tsv` da saqlaydi
  (BOM, CRLF, 5 maydon, `\q` escape, `live` da `\b`, `want = ?`, takror kalit, minimal yetmaydi) va `tests/test_vectors_bad.sh`
  `test_vectors` har biriga exit 1 berishini tekshiradi (`test_vectors_bad: 8/8`; `build.sh` da test_vectors'dan keyin).
- `check_exe.sh` × 2, `test_net_gate.sh` 5/5.
**Lokal (Git Bash, JDK 21):** `gen.sh check` (mezon 4), `gen.sh write` idempotentligi (mezon 5), `write` mavjud faylga
yoki kirish fayliga yozishni rad etishi (2 holat, exit 1). Toza-manba sharti Android faylini o'zgartirib **sinalmaydi**
(QAT'IY 7) — faqat kod ko'rib chiqiladi; parallel sessiya o'zgarishi tasodifan bo'lsa, rad xabari journal'ga yoziladi.
**Qo'lda (Windows, foydalanuvchi; 0-bosqich qabuliga shart EMAS — audit ochiq savollarini yopish uchun, TESTING.md A1–A8):**
- A1 Administrator `cmd` da `shahar` yozish → `shahar` o'zgarishsiz, harf yo'qolmaydi (ochiq savol 1).
- A2 Ekran klaviaturasi (`osk.exe`) / Lupa ochiq holda Notepad'da `sh` (ochiq savol 2).
- A3 UWP Kalkulyator/Sozlamalar qidiruvida `sh` → `ş`; `ExcludeApps` ga `calculatorapp.exe` qo'shib → hali ham almashadi (frame-host).
- A4 Windows Terminal (oddiy va administrator tab) — `sh`, `sh⌫` (ochiq savol 4).
- A5 To'liq ekran o'yin (yoki `QUNS` ni ko'rsatuvchi D3D ilova) — WASD+`sh`; Ctrl+Alt+U bilan o'chirish.
- A6 Qulf ekranida parol — hech narsa almashmaydi (ochiq savol 3).
- A7 UAC so'rovi (secure desktop o'chiq bo'lsa) — tegilmaydi.
- A8 Tray: yangi o'rnatishdan keyin ikonka overflow'dami; sudrab chiqarish ishlaydimi (#20).

## Developer uchun chegaralar
- **Tegilmaydi:** `src/` (hammasi — audit topilmalari keyingi `/vazifa`da), `tests/test_engine.c`, `tests/test_consent*.c`,
  `res/`, `installer/`, `packaging/`, `site/`. Android: `app/`, `tests/`, `tools/`, `docs/`, `build-apk.sh`, `*.gradle.kts` —
  **faqat o'qish** (generator ularni vaqtinchalik papkada kompilyatsiya qiladi, hech narsa yozmaydi).
- `build.sh`: faqat (a) `test_vectors` + `test_vectors_bad.sh` qatorlari, (b) `-Wl,--dynamicbase,--nxcompat,--high-entropy-va`, (c) `check_exe.sh`/
  `test_net_gate.sh` chaqiruvlari. `-l` ro'yxati, `-municode -mwindows -static -s`, `makensis` qatori — o'zgarmaydi.
- Darvozada yumshatish yo'q: oq ro'yxatga faqat **aniq satr/DLL nomi**, journal'da sabab bilan; pattern bilan ochish taqiqlangan.
- `convert.tsv` ga qo'lda `want` ni Android natijasiga "moslab" yozish taqiqlangan — faqat generator `write` orqali;
  FARQ — foydalanuvchiga.
- Generator natijasi doim **yangi faylga** (`gen.sh write` mavjud faylni rad etadi); `shared/vectors/convert.tsv` ga ko'chirish —
  ko'rib chiqilgandan keyin alohida qadam.
- Commit: `git add shared/vectors windows/<aniq yo'llar>`; `git add -A` yo'q; Android prompti **yuborilmaydi** — foydalanuvchi o'zi yuboradi.
- Engine qoidasi (`is_apostrophe` kengaytirish va h.k.) — bu bosqichda o'zgarmaydi; `live/apostrof_yoq` faqat hozirgi
  holatni qayd etadi.

---

## Ilova A — `windows/docs/android-prompts/0.md` matn loyihasi
> Developer shu matnni faylga ko'chiradi, `<…>` joylarini haqiqiy sonlar bilan to'ldiradi. Foydalanuvchi Android sessiyasiga
> o'zi yuboradi.

**A. Kontekst.** Windows sessiyasi repo ildizida `shared/vectors/convert.tsv` yaratdi (`<N>` qator; format —
`shared/vectors/README.md`). Egasi — Windows sessiyasi (W-009, W-013); Android **faqat o'qiydi**. Kutilgan natijalar:
`live` — `Engine.convertText`, `text`/`cyr` — `Transliterator.convert(in, opt == "tutuq")` dan generator bilan olingan
(manba SHA: `<Engine sha12>`, `<Transliterator sha12>` — fayl boshidagi `# android:` qatori). Windows'da C testi `live`/`keys`
ni tekshiradi; `text`/`cyr` — Windows 1-bosqichida.

**B. Vazifa 1 — test.** `tests/VectorsTest.java` (paket `uz.yangialifbo.keyboard`, lambda'siz, Android'siz):
- `shared/vectors/convert.tsv` ni README bo'yicha o'qiydi (BOM/CR yo'qligi, sarlavha, 6 maydon, escape: `\\ \t \n \r \uXXXX
  \UXXXXXXXX`; `\b \k` faqat `keys` da).
- `live` → `Engine.convertText(in).equals(want)`; tavsiya: qo'shimcha ravishda `TypingLogic` ni soxta `Editor` (StringBuilder,
  `convert=true`, `tutuq=false`) bilan belgilab-belgilab yozib, natija `want` ga tengligi.
- `text`, `cyr` → `Transliterator.convert(in, "tutuq".equals(opt)).equals(want)`.
- `keys` → o'tkaziladi, sanaladi (Windows yadrosi semantikasi: tarix, reset).
- Chiqish: `vektorlar: live L/L · text T/T · cyr C/C · o'tkazildi keys K`; xato bo'lsa `XATO qator <n>: …` va exit 1.
- `tools/run_tests.sh` ga: `javac … $K/Engine.java $K/TypingLogic.java $K/Transliterator.java tests/VectorsTest.java` va
  `java … uz.yangialifbo.keyboard.VectorsTest shared/vectors/convert.tsv` (skript repo ildizida ishlaydi). To'plamlar soni
  ildiz `CLAUDE.md` da yangilanadi.

**C. Vazifa 2 — qaror.** `docs/DECISIONS.md` ga keyingi bo'sh D-raqam: "D-011 kengaytmasi (W-010): kirill → yangi va eski lotin →
yangi (butun matn) qoidalari Windows'da ham `Transliterator.java` bilan bir xil; manba — Android. Umumiy vektorlar
`shared/vectors/convert.tsv` (egasi Windows sessiyasi, W-009/W-013), Android faqat o'qiydi. `Engine.java`/`Transliterator.java`
o'zgarsa — foydalanuvchiga aytiladi, Windows sessiyasi vektorlarni qayta generatsiya qiladi. Rad etilgan: har platformada
alohida test ro'yxati (paritet buziladi)." `docs/ARCHITECTURE.md`/`docs/TESTING.md` da VectorsTest bir qator bilan.

**D. Cheklovlar.** `shared/` va `windows/` ga **tegilmaydi**. VectorsTest yiqilsa — `convert.tsv` ni tahrirlamang va
`Engine`/`Transliterator` ni "moslab" o'zgartirmang: farqni (qator, kirish, kutilgan, chiqdi) foydalanuvchiga ayting
(W-010, D-011). Bu vazifada `Engine.java`, `Transliterator.java`, `TypingLogic.java` o'zgarmaydi. Commit faqat o'z yo'llari
bilan (`tests/VectorsTest.java tools/run_tests.sh docs/… CLAUDE.md`).

**E. Qabul.** `sh tools/run_tests.sh` → `OK: barcha testlar o'tdi`, VectorsTest qatori `live <L>/<L> · text <T>/<T> · cyr <C>/<C>
· o'tkazildi keys <K>` (sonlar Windows `gen.sh check` chiqishi bilan bir xil); tester va privacy-guard (yangi ruxsat/tarmoq yo'q).

**F. Javob.** Foydalanuvchiga: VectorsTest natija qatori, D-raqam, (agar bo'lsa) farqlar ro'yxati.
