# Dizayn: 1-bosqich — matn konvertatsiya yadrosi (C, UTF-16 + UTF-8)
2026-10-29 · Hajm: **katta** · Bog'liq: [[STATE]] · [[DECISIONS]] (W-009, W-010, W-013, W-014, **W-015**, **W-016**, **W-017**) ·
[[ROADMAP-WINDOWS]] ("## 1") · [[research/bosqich-1]] · [[journal/2026-10-29-bosqich-1]] · [[design/bosqich-0]]

> Kod o'qildi (2026-10-29, faqat o'qish): `src/engine.c` (1–124), `src/engine.h` (1–36), `src/main.c` (engine chaqiruvlari),
> `tests/test_vectors.c`, `tests/test_engine.c`, `build.sh`, `tools/check_exe.sh`, `tools/vectors/gen.sh`, `GenVectors.java`,
> `shared/vectors/README.md`, `convert.tsv` (sarlavha, FARQ qatorlari); Android: `Transliterator.java` (1–249), `Engine.java` (1–42).
> Research'dagi **TEKSHIRILMAGAN** da'volar bu dizaynda generator yoki test bilan tasdiqlanadigan qilib qo'yilgan (§ "TEKSHIRILMAGAN → tekshiruv").

## Maqsad
Windows dasturida butun matnni (belgilangan matn — 2-bosqich, hujjat — 3-bosqich) yangi alifboga o'giradigan **bitta** C yadro:
kirill (`Тошкент` → `Toşkent`), eski lotin (`o'zbek`, `oʻzbek` → `özbek`) va ularning aralashmasi, **Android'dagi "Aa"
konvertor bilan harfma-harf bir xil natija** (W-010, foydalanuvchi qarori 2026-10-29: NFC qilinmaydi). Foydalanuvchi uchun
natija: telefonda va kompyuterda bir matn bir xil o'giriladi; 1 MB matn ko'z ochib-yumguncha (< 200 ms) tayyor; jonli yozish
(`sh → ş`) hech o'zgarmaydi. Bu bosqichda UI yo'q — faqat yadro, testlar, o'lchov.

## Joriy holat (kodga asoslangan)
- Yadro faqat u32 (`typedef unsigned int u32char`, `engine.h:11`); butun matn — faqat juftlik almashtirish
  (`engine_convert_text`, `engine.c:111-124`), kirill/texnik/tutuq yo'q. `combine`/`is_apostrophe` — `static` (`engine.c:3-31`).
- `main.c` butun-matn funksiyasini **chaqirmaydi** (faqat `engine_init/reset/char/backspace`: `main.c:173,310-334,586`) →
  yangi API 2-bosqichgacha exe'da ishlatilmaydi, lekin `engine.c` link qilingani uchun kod va jadvallar exe'ga kiradi.
- `test_vectors` `text`/`cyr` ni faqat sanaydi (`test_vectors.c:371-381`, chiqish "o'tkazildi … (1-bosqich)", `403`).
- Java manba: `Transliterator.convert(CharSequence, boolean)` (`Transliterator.java:43-66`) — `char` (UTF-16 birlik) ustida;
  `technical` (`69-72`), `cyrillic` (`75-87`), `letter` (`93-104`), `betweenLetters` (`121-124`), `wordStart`/`isVowel` (`246-248`);
  jadvallar `CYR`/`LAT`/`VOWELS` — `private static final` (`21-26`), `TUTUQ = 'ʼ'` (`118`).
- `build.sh:10-15` — testlar `gcc -Wall -Wextra -O2`; exe link `-lole32 -loleaut32 -luuid` (`17-20`); darvoza `check_exe.sh`
  allowlist `ADVAPI32 KERNEL32 msvcrt ole32 SHELL32 USER32` (`check_exe.sh:15`). exe hozir **133 120 B** (STATE).
- Generator `tools/vectors/` — JDK 21, Android fayllari vaqtinchalik papkada kompilyatsiya qilinadi, natija doim yangi faylga
  (`gen.sh:31-43`, `GenVectors.java:232-285`); `# android:` qatori — Engine/Transliterator SHA-256[0:12] (`GenVectors.java:131-136`).
- Vektorlarda birikuvchi belgi (U+0300–036F), U+2007/U+0085/U+180E/U+FEFF, `İ`, `Ⅰ`, supplementary belgi **yo'q**
  (grep: faqat U+3000 va U+2028 — `convert.tsv:283-284`).

## Fayllar va interfeyslar

### O'zgaradigan / yangi fayllar
| Fayl | Holat | Nima |
|---|---|---|
| `windows/src/engine.h` | o'zgaradi (faqat qo'shiladi) | `u16char`, bayroqlar, makrolar, 6 ta yangi funksiya (pastda); mavjud e'lonlar tegilmaydi |
| `windows/src/engine.c` | o'zgaradi (faqat qo'shiladi) | 1–124 qatorlar tanasi **o'zgarmaydi**; oxiriga "Butun matn (= Transliterator.convert)" va "UTF-8 o'ram" bo'limlari, paritet xaritasi izohi — 125-qatordan keyin (yangi bo'lim boshida) |
| `windows/src/engine_uni.h` | yangi, **generatsiya qilingan** | Unicode xususiyat jadvali (JDK 21), `lower_t` juftlari, CYR/LAT/VOWELS shakllari, SHA va xesh konstantalari. Qo'lda tahrirlanmaydi |
| `windows/tools/vectors/GenTables.java` | yangi | `engine_uni.h` generatori (paket `uz.yangialifbo.keyboard`, lambda'siz, JDK'dan tashqari hech narsa) |
| `windows/tools/vectors/gen.sh` | o'zgaradi | yangi buyruqlar: `tables <yangi.h>` · `tables-check` · `unidump <yangi.txt>` |
| `windows/tests/test_text.c` | yangi | API shartnomasi, chegaralar fuzz'i, UTF-8 qat'iy/almashtirish, surrogatlar, bo'lish xossasi, 65 536 birlik xeshi |
| `windows/tests/bench_text.c` | yangi | 1 MiB o'lchovi (oddiy + patologik), chegara 200 ms — yiqilsa build to'xtaydi |
| `windows/tests/test_vectors.c` | o'zgaradi | `text`/`cyr` endi **tekshiriladi** (UTF-16 va UTF-8 yo'li), yangi toifalar `MINS[]` da, SHA bog'lanishi |
| `windows/tests/vectors_bad/09-sha.tsv` + `test_vectors_bad.sh` | yangi/o'zgaradi | `# android:` Transliterator SHA'si `engine_uni.h` dagidan farq qiladi → test yiqiladi (9/9) |
| `shared/vectors/convert.tsv`, `README.md` | o'zgaradi (W-017) | yangi qatorlar faqat `gen.sh write` orqali; README'ga "Unicode versiyasi" bo'limi |
| `windows/third_party/unicode/LICENSE` | yangi (W-016) | Unicode, Inc. License Agreement (Data Files and Software) matni — JDK'dagi `legal/java.base/unicode.md` dan (tarmoqsiz; fayl borligi TEKSHIRILMAGAN — developer tekshiradi, yo'q bo'lsa to'xtab aytadi) |
| `windows/build.sh` | o'zgaradi | `test_text`, `bench_text` qatorlari; exe hajmini chiqarish |
| `windows/docs/ARCHITECTURE.md`, `TESTING.md` | yakunda | paritet xaritasi (pastdagi jadval), `gen.sh tables-check`, bench qo'lda qadami |
| `windows/docs/android-prompts/1.md` | yakunda | Ilova A dagi reja bo'yicha, haqiqiy sonlar bilan |

### `engine.h` — yangi e'lonlar (aniq imzolar, W-015)
```c
#include <stddef.h>
#include <stdint.h>

typedef uint16_t u16char;              /* UTF-16 kod birligi = Win32 WCHAR = Java char (wchar_t EMAS — Linux'da 32 bit) */

#define ENGINE_TUTUQ        0x0001u    /* so'z ichidagi apostrof → ʼ (U+02BC) = Transliterator.convert(s, true) */
#define ENGINE_UTF8_STRICT  0x0100u    /* noto'g'ri UTF-8 / yolg'iz surrogat → xato (aks holda U+FFFD) */
#define ENGINE_TEXT_ERR     ((size_t)-1)
#define ENGINE_TEXT_NMAX    (SIZE_MAX / 3u)          /* n chegarasi: kerakli uzunlik size_t ga sig'adi */
#define ENGINE_TEXT16_MAX(n)    ((size_t)(n) * 2u)   /* engine_text16: chiqish ≤ 2n birlik (ё ю я е ц → 2) */
#define ENGINE_U16_FROM8_MAX(n) ((size_t)(n))        /* UTF-8 n bayt → ≤ n birlik */
#define ENGINE_U8_FROM16_MAX(n) ((size_t)(n) * 3u)   /* UTF-16 n birlik → ≤ 3n bayt */
#define ENGINE_TEXT8_MAX(n)     ((size_t)(n) * 3u)   /* engine_text8: ≤ 3n bayt (U+FFFD almashtirish bilan) */

enum { ENGINE_OK = 0, ENGINE_EARG = -1, ENGINE_EUTF = -2, ENGINE_ENOMEM = -3, ENGINE_ESPACE = -4 };

/* Butun matn → yangi alifbo (= Transliterator.convert(s, flags & ENGINE_TUTUQ)): kirill, eski lotin, aralash; URL/email
 * (://, @, www.) tegilmaydi. Win32 uslubi: har doim KERAKLI uzunlikni (birlik) qaytaradi; dst ga ko'pi bilan cap birlik
 * yoziladi; qaytgan qiymat > cap bo'lsa — dst to'liq emas, ishlatilmaydi. dst == NULL faqat cap == 0 bilan.
 * src va dst ustma-ust tushmasin. NUL — oddiy belgi (uzunlik n bilan). Yolg'iz surrogat o'zgarishsiz o'tadi.
 * Xato (src == NULL && n > 0, dst == NULL && cap > 0, n > ENGINE_TEXT_NMAX, noma'lum bayroq) → ENGINE_TEXT_ERR. */
size_t engine_text16(const u16char *src, size_t n, u16char *dst, size_t cap, unsigned flags);

/* UTF-8 ↔ UTF-16 (o'z kodimiz, platformaga bog'liq emas). *need — kerakli uzunlik (doim, xato bo'lmasa).
 * Qaytaradi: ENGINE_OK; dst != NULL va cap < *need → ENGINE_ESPACE (dst to'liq emas); ENGINE_EUTF — faqat STRICT da,
 * *err_pos = birinchi noto'g'ri bayt (to8: birlik) o'rni. err_pos (NULL bo'lmasa) xatosiz matnda ENGINE_TEXT_ERR,
 * almashtirish rejimida — birinchi almashtirilgan joy. Almashtirish: har "maximal subpart" → bitta U+FFFD. BOM tegilmaydi. */
int engine_utf8_to16(const char *src, size_t n, u16char *dst, size_t cap, unsigned flags, size_t *need, size_t *err_pos);
int engine_utf16_to8(const u16char *src, size_t n, char *dst, size_t cap, unsigned flags, size_t *need, size_t *err_pos);

/* UTF-8 o'ram: decode → engine_text16 → encode (ichida 2 ta malloc, oxirida free). Kodlar yuqoridagidek + ENGINE_ENOMEM. */
int engine_text8(const char *src, size_t n, char *dst, size_t cap, unsigned flags, size_t *need, size_t *err_pos);

/* Diagnostika va test uchun (JDK 21 semantikasi): bit0 isLetter · bit1 isUpperCase · bit2 isLowerCase · bit3 isWhitespace */
unsigned engine_uni_props(u16char c);
/* Character.toLowerCase(c), agar natija nishon to'plamda (CYR ∪ VOWELS ∪ "ъь'") bo'lsa; aks holda 0xFFFF */
unsigned engine_uni_lower_t(u16char c);
```
Mavjud `u32char`, `Engine`, `Action`, `engine_init/reset/char/backspace`, `engine_convert_text` — **o'zgarmaydi** (37/37, live 175).

### `engine.c` ichki tuzilishi va D-011 paritet xaritasi
Hammasi `engine.c` da (QAT'IY 8: "konvertatsiya faqat `engine.c`"); `combine`/`is_apostrophe` `static` qoladi va qayta
ishlatiladi. Jadval **ma'lumoti** `engine_uni.h` da (mantiq yo'q). `engine.c` da 125-qatordan keyin (yangi bo'lim boshida) quyidagi xarita izoh sifatida, ARCHITECTURE.md da jadval:

| C (`engine.c`, static) | Java (faqat o'qiladi) | Eslatma |
|---|---|---|
| `is_apostrophe`, `combine` (mavjud) | `Engine.isApostrophe`, `Engine.combine` (11–29) | D-011, o'zgarmaydi; **manba** juftiga qo'llanadi (`сh` → `sh`, `ş` emas) |
| `engine_text16` | `Transliterator.convert(CharSequence, boolean)` (43–66) | bitta o'tish; yozish `j < cap` gacha, sanash oxirigacha |
| `tr_technical(s, from, to)` | `technical` (69–72) | `@` bormi · `://` bormi · boshidagi 4 birlik `[wW][wW][wW].` (to'liq `toLowerCase(ROOT)` shart emas — generator isbotlaydi, pastda) |
| `tr_cyrillic(...)` | `cyrillic` (75–87) | `prev`/`next` — **manba** belgilari; `сҳ` → `s'h`; `allCaps` aynan 84-qator formulasi |
| `tr_letter(c, prev, allcaps, out)` | `letter` (93–104) | `е` → ye/e, `ц` → ts/s, qolgani `LAT`; 3 shakl (kichik · Bosh · KATTA) generatordan |
| `tr_between_letters` | `betweenLetters` (121–124) | **chiqishning** oxirgi birligi: `last_out` + `have_out` (o'lchov rejimida ham to'g'ri; `ь` → "" uni o'zgartirmaydi) |
| `tr_word_start`, `tr_is_vowel` | `wordStart` (246), `isVowel` (248) | `prev == 0` — matn boshi |
| `uni_props`, `uni_lower_t` | `Character.isLetter/isUpperCase/isLowerCase/isWhitespace/toLowerCase(char)` | `engine_uni.h` jadvali, JDK 21 |
| — (ko'chirilmaydi) | `toCyrillic`, `toOldLatin`, `fixMixed`, `typed` | 1-bosqich doirasidan tashqari (ROADMAP faqat → yangi) |

Kirill bo'lagida `ENGINE_TUTUQ` bo'lsa `'` → `ʼ` **shartsiz** (Java 57-qator: natija ≤ 3 birlikli lokal buferda hosil qilinadi,
almashtiriladi, keyin chiqariladi). Lotin apostrof — faqat `betweenLetters` va `c != ʼ` (62-qator).

### `engine_uni.h` (generatsiya qilingan, W-016) — mazmuni
- Sarlavha izohi: generator, `Runtime.version()` (feature **21** talab qilinadi, aks holda generator rad etadi), "Unicode 15.0
  (Java SE 21)", Unicode litsenziyasi eslatmasi (`windows/third_party/unicode/LICENSE`), "qo'lda tahrirlamang".
- `#define ENGINE_UNI_TR_SHA "<Transliterator.java sha12>"`, `ENGINE_UNI_ENG_SHA "<Engine.java sha12>"` — `convert.tsv`
  `# android:` qatori bilan solishtiriladi (jadval va vektorlar bitta Android manbasidan).
- `#define ENGINE_UNI_HASH 0x…ULL` — FNV-1a 64: `c = 0…65535` bo'yicha bayt ketma-ketligi `[props(c), lo(lt), hi(lt)]`,
  `props` va `lt` **to'g'ridan-to'g'ri `java.lang.Character`** dan (jadvaldan emas).
- Ikki bosqichli jadval: `uni_idx[65536 / B]` + noyob bloklar `uni_blk[][B]` (har birlikka 1 bayt, 4 bit ishlatiladi);
  blok hajmi `B ∈ {32, 64, 128, 256}` — generator eng kichik jami hajmni tanlaydi va sarlavhaga yozadi.
- `uni_lt[]` — tartiblangan juftlar `(c, lower)`, `c ≠ lower` va `lower ∈ T` (T = `CYR ∪ VOWELS ∪ "ъь'"`); C ikkilik qidiruv
  (+ ASCII tez yo'li).
- `tr_cyr[37]`, `tr_vowels[]`, `tr_lat[]` — Android `CYR`/`LAT`/`VOWELS` **reflection** bilan o'qiladi (qo'lda ko'chirilmaydi);
  har `LAT` qiymati (+ `ye/e/ts/s`) uchun 3 shakl: kichik, `Character.toUpperCase(lat[0]) + rest`, `lat.toUpperCase(ROOT)`
  — Java'ning aynan o'sha ifodalari bilan hisoblangan.

### Generator `GenTables.java` + `gen.sh` (W-016)
- `gen.sh tables <yangi.h>` — yozish (mavjud faylga yozmaydi, QAT'IY 4; Android manbasi "dirty" bo'lsa rad, `write` kabi).
- `gen.sh tables-check` — `src/engine_uni.h` ni yangidan generatsiya qilingan matn bilan bayt-bayt solishtiradi: 0 mos · 2 farq · 1 xato.
- `gen.sh unidump <yangi.txt>` — har BMP birlik uchun `XXXX props lt` (diagnostika; `test_text --dump <fayl>` farqli birinchi
  20 birlikni chiqaradi). Repoga kirmaydi (`windows/build/`).
- Generator yozishdan **oldin** o'zini tekshiradi (biri yiqilsa — rad, exit 1):
  1. Jadvalni Java'da qayta o'qib 65 536 birlik × 4 predikat = `Character` (kodlash xatosi yo'q).
  2. Barcha kod nuqtalar `0…10FFFF` uchun `String.valueOf(Character.toChars(cp)).toLowerCase(ROOT)`: bo'sh emas; tarkibida
     `@ : / . w` faqat `cp` shu belgining o'zi (yoki `W`) bo'lsa — `tr_technical` qisqartmasining isboti (research 1-jadval, TEKSHIRILMAGAN edi).
  3. `uni_lt` ro'yxati chiqariladi (kutilgan: kirill bosh harflari, `A E I O U Ö`, `İ`→`i`); har `LAT` shakli ≤ 2 birlik va UTF-8 da
     ≤ 6 bayt (aks holda "ENGINE_TEXT16_MAX / TEXT8_MAX qayta ko'rilsin").
  4. `Runtime.version().feature() == 21`.
- Hisobot qatori: `jadval: B=<B>, bloklar <k>, jami <bayt> B · lt <m> juft · hash <…> · JDK <ver>`.

## Muqobillar va tanlov sababi
| Masala | Tanlov | Rad etilgan (sabab) |
|---|---|---|
| Fayl tuzilishi | `engine.c` ichida + generatsiya qilingan `engine_uni.h` (faqat ma'lumot) | **alohida `translit.c`**: QAT'IY 8 / ROADMAP 5 ("konvertatsiya faqat `engine.c`") qoidasini o'zgartirishni talab qiladi, `combine`/`is_apostrophe` ni `static` dan chiqarish kerak (D-011 yuzasi kengayadi); exe hajmi foydasi faqat 2-bosqichgacha. **Qo'lda yozilgan jadvallar**: JDK bilan farq faqat ekzotik belgilarda — topib bo'lmaydi |
| Kod birligi | `uint16_t` (UTF-16 birlik) yadro | **u32 (kod nuqta) yadro**: Java `char` surrogatni alohida ko'radi (`isLetter(D83D)` = false) — u32'da `Ё😀` kabi qo'shnilar boshqacha bo'lishi mumkin, paritet yo'qoladi; **`wchar_t`**: Linux testida 32 bit |
| API uslubi | Win32: kerakli uzunlik qaytadi, `ENGINE_TEXT16_MAX` bilan bitta ajratish | **ichkarida malloc qaytarish** (chaqiruvchi `free` — DLL/CRT chegarasi, 2-bosqich main.c); **`dst` ≥ n deb faraz** (mavjud `engine_convert_text` uslubi — kirill 2× kengayadi, toshib ketadi) |
| Unicode jadvali | ikki bosqichli, JDK 21 dan, butun BMP | **3 tekis bitmap 24 KB**: oddiyroq, lekin 1,5–2× katta (aniq son generatorda); **faqat lotin+kirill**: `ЁⅠ`, `Ёª` kabi qo'shnilarda JDK'dan farq; **ICU/`towlower`/`iswalpha`**: tashqi kutubxona yoki locale'ga bog'liq, Linux/Windows va JDK bilan farq |
| Jadval tekshiruvi | build'da 64-bit xesh (Java'dan, `Character` dan bevosita) + generatorda o'z-o'zini tekshirish + talab bo'yicha `unidump` | **65 536 qatorli kutilgan fayl repoda** (~0,5 MB, diff shovqini); **faqat Java tomonda tekshirish** (C qidiruv kodi tekshirilmay qoladi) |
| NFC | qilinmaydi (foydalanuvchi qarori); birikuvchi belgili vektorlar bilan qotiriladi | **NFC C'da**: Android'dan farq (W-010 buziladi), katta jadval |
| UTF-8 | o'z kodek: qat'iy + U+FFFD (maximal subpart) | **`MultiByteToWideChar`**: Linux testida yo'q, "maximal subpart" hujjatlanmagan (research #6); **faqat qat'iy**: 3-bosqichda buzuq faylni umuman o'gira olmaydi |
| Avtomatik aniqlash | `Transliterator.convert` ning o'zi (har belgi bo'yicha) | **alohida rejimlar (faqat kirill / faqat lotin)**: Java'da orakul yo'q — paritetni tekshirib bo'lmaydi (kerak bo'lsa keyingi bosqichda W-qaror) |
| Tutuq standarti | bayroqsiz = `convert(s)` (= `false`, `'` qoladi); `ENGINE_TUTUQ` — `ʼ` | **standart `ʼ`**: Android "Aa" standartidan farq qiladi (journal taxmini) |

## Xavflar
| Xavf | Daraja | Chora |
|---|---|---|
| **Paritet:** Android `Transliterator` o'zgaradi (lingvist tuzatishlari: щ → şç, ь+о, URL tinishi) → C eskiradi | O'rta | `engine_uni.h` va `convert.tsv` SHA bog'lanishi (test yiqiladi) + `gen.sh check/tables-check`; mantiq farqini vektorlar ushlaydi. C o'zi "tuzatmaydi" (W-010) |
| **Unicode versiyasi:** vektorlar va C = JDK 21 (15.0); Android qurilma ICU (API 21 → 6.3 … 35 → 15.1) va `isUpperCase` = faqat Lu (Other_Uppercase'siz) | Past | Faqat ekzotik qo'shnilarda (`ЁⅠ` JDK → `YOⅠ`, telefon → `YoⅠ`). Hujjatlanadi (README, W-016), tuzatilmaydi. JDK 22+ bilan generator rad etadi |
| 6 FARQ va lingvist qatorlari (233, 280, 281, 343, 344, 371 …) Android "xatosi"ni takrorlaydi | — | Ataylab: C Android'ning hozirgi natijasini beradi; developer ularni "tuzatsa" test yiqiladi (to'g'ri) |
| **Tezlik O(n²)** (har belgida bo'lakni qayta skanerlash, belgi-belgi `realloc`, `strlen` siklda) | O'rta | Texnik tekshiruv faqat bo'lak boshida; `bench_text` patologik kirishlar bilan build'da 200 ms darvozasi |
| Docker/WSL2 vaqti shovqinli | Past | Kutilgan bir necha ms (TEKSHIRILMAGAN) vs 200 ms — 5 o'lchov medianasi; Windows xostida QPC bilan qo'lda tasdiq |
| Hook oqimi (`LowLevelHooksTimeout`) | Yo'q (1-bosqich) | Yangi API hook'dan chaqirilmaydi; 2-bosqichda alohida oqimda — o'sha dizaynda |
| **Maxfiylik:** `engine_text8` foydalanuvchi matnini malloc buferda ushlaydi | Past | Faqat xotirada; `free` dan oldin barcha yo'llarda (muvaffaqiyat, xato, ENOMEM) `wipe16` (volatile) bilan nolga to'ldiriladi; log/fayl/bufer yo'q; testlarda faqat vektor matni. Darvoza: `check_exe --src` (OutputDebugString va h.k.) |
| Darvoza satr tekshiruvi (`STR_RE`) `://` / `www.` literali | Past | `STR_RE` faqat `https?://`, `ftp://` ni ushlaydi — `"://"` o'tadi; developer izoh/satrda `http://` yozmasin |
| Exe hajmi o'sadi, lekin API 2-bosqichgacha ishlatilmaydi | Past | Chegara +32 KiB; `--gc-sections` bu bosqichda qo'shilmaydi (link bayroqlari o'zgarmasin) |
| Unicode litsenziyasi eslatmasi | Past | `third_party/unicode/LICENSE` + `engine_uni.h` izohi; installer/"Haqida"/Store'da eslatma — 6-bosqich (STORE-READINESS'ga qo'shish yakunda) |
| D-011 | — | `Engine` qoidalari o'zgarmaydi; Android kodiga tegilmaydi; Android tomoniga faqat axborot prompti (Ilova A) |
| Store siyosati | — | Ta'sir yo'q (yangi ruxsat, tarmoq, DLL yo'q) |

## QABUL MEZONLARI
1. `test_vectors` (Docker, `build.sh`): **live 175/175** (convert_text 175/175), **keys 30/30**, **text T/T**, **cyr C/C** —
   `text`/`cyr` endi tekshiriladi (o'tkazilmaydi) ham `engine_text16`, ham `engine_text8` orqali; T ≥ 84 + 8, C ≥ 133 + 10
   (W-017 qatorlaridan keyin; eski 84/133 qatorning `in`/`want` i o'zgarmagan — `git diff` faqat qo'shilgan qatorlar). Qamrov OK.
2. 6 FARQ qatori (233, 280, 281, 343, 344, 371) **Android natijasi** bilan o'tadi; `convert.tsv` qo'lda tahrirlanmagan
   (`gen.sh check` → `FARQ 0 · to'ldirilmagan(?) 0`, exit 0).
3. `test_vectors` SHA bog'lanishi: `engine_uni.h` dagi `ENGINE_UNI_TR_SHA`/`ENG_SHA` = `convert.tsv` `# android:`; buzilgan
   fayl bilan yiqiladi — `test_vectors_bad: 9/9`.
4. `test_engine` **37/37**; `engine.c` 1–124 qatorlardagi funksiyalar tanasi (`is_apostrophe`, `combine`, `engine_char`,
   `engine_backspace`, `engine_convert_text`) va `engine.h` dagi mavjud e'lonlar `git diff` da o'zgarmagan (faqat qo'shimchalar).
5. Unicode: `test_text` xesh tekshiruvi — 65 536 BMP birlikning hammasi bo'yicha `engine_uni_props` + `engine_uni_lower_t`
   = JDK 21 (`ENGINE_UNI_HASH` mos); spot: `İ`→`i` (lt), U+00A0/U+2007/U+202F/U+0085/U+180E/U+FEFF — whitespace emas,
   U+3000/U+1680/U+2028 — whitespace, `Ⅰ` upper, `ª`/U+0345 lower, D800–DFFF — props 0.
6. Generator (lokal, JDK 21): `gen.sh tables-check` → exit 0; o'z-o'zini tekshirish 1–4 o'tadi; jadval jami ≤ **24 576 B**
   (hisobot qatori journal'ga).
7. Uzunlik chegaralari: `test_text` fuzz (≥ 1 000 000 tasodifiy satr, qat'iy urug', alfavit: ASCII, kirill + bosh harflar, 6 apostrof,
   bo'shliqlar, `@ : / . w`, birikuvchi belgilar, surrogatlar (juft va yolg'iz)) — `engine_text16` ≤ `ENGINE_TEXT16_MAX(n)`,
   `engine_text8` ≤ `ENGINE_TEXT8_MAX(n)`; `ёёё…` (n birlik) = aynan 2n.
8. API shartnomasi (`test_text`): `cap = need − 1` va `cap = 0` da qaytish = `need`, `dst[cap…]` dagi qo'riqchi baytlar
   (canary) buzilmagan; `dst == NULL, cap = 0` — o'lchov; noto'g'ri argumentlar va noma'lum bayroq → `ENGINE_TEXT_ERR` /
   `ENGINE_EARG`; o'lchov rejimi va yozish rejimi bir xil `need` beradi (vektorlarning hammasida).
9. Bo'lish xossasi: matnni istalgan **bo'sh joy belgisidan keyin** bo'lib, bo'laklarni alohida o'girib qo'shish = butun matnni
   o'girish (vektorlarning `text`/`cyr` qatorlari jamlanmasi + 10 000 fuzz satr) — 3-bosqich oqimli o'girish uchun.
10. Yolg'iz surrogat: `engine_text16` uni o'zgarishsiz o'tkazadi (D800, DC00, `aD800h` → `aD800h`, `sD800h` → juftlashmaydi);
    `engine_utf16_to8`: STRICT → `ENGINE_EUTF` + `err_pos` = birlik o'rni; almashtirish → `EF BF BD`.
11. UTF-8 dekoder (`test_text`, ≥ 30 holat): qat'iy — birinchi noto'g'ri bayt o'rni bilan `ENGINE_EUTF` (overlong `C0 80`,
    `E0 80 80`, surrogat `ED A0 80`, `F4 90 80 80`, `F5…FF`, uzilgan `E2 82`, yolg'iz davom bayti `80`); almashtirish — Unicode
    "maximal subpart": `C0 80` → 2×U+FFFD, `E0 80 80` → 3, `ED A0 80` → 3, `F4 90 80 80` → 4, `E2 82` (oxirida) → 1,
    `E2 82 41` → U+FFFD `A`; BOM `EF BB BF` → U+FEFF saqlanadi; barcha 1 112 064 skalyar qiymat encode → decode = o'zi.
12. Tezlik (`bench_text`, Docker ubuntu:24.04, `gcc -O2`, `CLOCK_MONOTONIC`, 5 o'lchov medianasi, 1 MiB = 1 048 576 bayt UTF-8
    kirish): har kirish uchun `engine_text16` (dekodsiz) va `engine_text8` (to'liq) **< 200 ms**, yiqilsa build to'xtaydi;
    haqiqiy ms chiqishga yoziladi. Kirishlar: (a) `convert.tsv` `text`+`cyr` `in` maydonlari bo'shliq bilan takrorlangan;
    (b) bo'shliqsiz bitta bo'lak (kirill+lotin) — oxirida `://` va usiz; (c) `ё` × 524 288; (d) `'` × 1 MiB (`ENGINE_TUTUQ`);
    (e) `a'` takror (`ENGINE_TUTUQ`); (f) faqat bo'shliq; (g) `a ` takror; (h) `сҳ` takror; (i) `www.` bilan boshlangan 1 MiB bo'lak;
    (j) `FF` bayt × 1 MiB (almashtirish, chiqish 3 MiB). Chiqish: `bench_text: 22/22 < 200 ms` (11 kirish × 2).
13. Windows xostida qo'lda (TESTING.md): `build/bench_text.exe` (mingw, `QueryPerformanceCounter`) — xuddi shu 22 o'lchov
    < 200 ms, natija journal'ga.
14. Darvoza: `check_exe.sh` ikkala chaqiruvda **OK**; exe DLL ro'yxati aynan `ADVAPI32 KERNEL32 msvcrt ole32 SHELL32 USER32`;
    `build.sh` `-l` ro'yxati o'zgarmagan; `test_net_gate 8/8`.
15. Manba: `engine.c`/`engine.h`/`engine_uni.h` da `#include` faqat `<stddef.h> <stdint.h> <stdlib.h> <string.h>` va
    `"engine.h"`/`"engine_uni.h"`; `wchar_t`, `<wctype.h>`, `<locale.h>`, `towlower`, `iswalpha`, `setlocale`, tarmoq/bufer/log
    chaqiruvi yo'q (grep = 0). `gcc -Wall -Wextra` — `engine.c`, `test_text.c`, `bench_text.c` da 0 ogohlantirish.
16. exe hajmi: `dist/YangiAlifbo.exe` ≤ **165 888 B** (133 120 + 32 768); haqiqiy qiymat journal'ga.
17. `test_text` chiqishi `test_text: N/N o'tdi` (N ≥ 60), build'da yiqilsa to'xtaydi.

## Test rejasi
**Avtomatik (Docker, `build.sh` — hammasi yig'ishni to'xtatadi):**
- `tests/test_engine.c` — o'zgarishsiz, 37/37.
- `tests/test_vectors.c` — `text`/`cyr`: `in` (u32) → UTF-16 (supplementary → juft) → `engine_text16(…, opt == tutuq ? ENGINE_TUTUQ : 0)`
  → `want` UTF-16 bilan; parallel `in` UTF-8 → `engine_text8` → `want` UTF-8 bilan; har ikkisida o'lchov rejimi (`dst = NULL`)
  `need` = haqiqiy uzunlik. `MINS[]` ga: `text/birikuvchi 4`, `cyr/birikuvchi 4`, `cyr/unicode 6`, `text/bosliq` (mavjud, 6 → 10).
  SHA bog'lanishi. Chiqish: `vektorlar: R qator · live 175/175 (convert_text 175/175) · keys 30/30 · text T/T · cyr C/C (utf8 T+C/T+C) · qamrov OK`.
- `tests/test_vectors_bad.sh` — 9-holat (SHA farqi).
- `tests/test_text.c` — mezonlar 5, 7–11; `--dump <fayl>` (ixtiyoriy) — `unidump` bilan birlikma-birlik farq.
- `tests/bench_text.c` — mezon 12; `convert.tsv` yo'li argument.
- `check_exe.sh` ×2, `test_net_gate.sh`.

**Lokal (JDK 21, Git Bash):** `sh windows/tools/vectors/gen.sh check` (exit 0) · `gen.sh tables-check` (exit 0) ·
W-017 qatorlari: `windows/build/vectors/draft.tsv` (joriy fayl + yangi qatorlar `want = ?`) → `gen.sh write windows/build/vectors/new.tsv windows/build/vectors/draft.tsv`
→ diff faqat qo'shimchalar → `shared/vectors/convert.tsv` ga nusxa.

**W-017 yangi qatorlar (kirishlar; `want` — faqat generator):**
- `text/birikuvchi`: `özbek` (ajratilgan ö — o'zgarmaydi), `só'z` (o + urg'u + `'` — `combine` yo'q),
  `má'no` (tutuq bilan — oldingi belgi harf emas → `'` qoladi), `sh́ahar`.
- `cyr/birikuvchi`: `ёл` (ajratilgan ё), `кўп` (ajratilgan ў), `қо́л`, `о́ер`, `ЁЛ`.
- `cyr/unicode`: `İц`, `ЁⅠ`, `Ёª`, `ⅠЁ а`, `Ё\U0001F600`, `\U0001F600ц`, `ЁЁͅ`.
- `text/bosliq`: `shahar www.shop.uz`, `shahar www.shop.uz` (bo'lmasa), `shahar\u0085https://shop.example.com`,
  `shahar᠎www.shop.uz`, `shahar www.shop.uz`, `﻿shahar`.

**Qo'lda (Windows xosti):** `build\bench_text.exe ..\shared\vectors\convert.tsv` (Docker'da mingw bilan `tests/bench_text.c`
dan yig'ilgan; faqat test, exe'ga kirmaydi) — 22 qator, hammasi < 200 ms. Ixtiyoriy: Windows `MultiByteToWideChar` (bayroqsiz)
ning `C0 80`, `E0 80 80`, `ED A0 80` dagi U+FFFD soni bilan solishtirish — faqat axborot (research #6), mezon emas.

## Developer uchun chegaralar
- **Tegilmaydi:** `src/main.c`, `src/consent.c`, `res/`, `installer/`, `packaging/`, `tools/check_exe.sh` (allowlist, regex),
  `tests/test_engine.c`, `tests/test_net_gate.sh`; Android fayllari (`app/`, ildiz `tools/`, `tests/`, `docs/`) — faqat o'qish.
- `engine.c` 1–124 qatorlar va `engine.h` dagi mavjud e'lonlar o'zgarmaydi (D-011; o'zgarish kerak bo'lsa — to'xta, foydalanuvchiga ayt).
- `engine_uni.h` va `convert.tsv` **qo'lda tahrirlanmaydi** — faqat `gen.sh tables` / `gen.sh write` → diff → nusxa.
- FARQ va lingvist qatorlarini "tuzatma"; C natijasi Android'dan farq qilsa — C'ni Java'ga moslab tuzat, Java'ni emas;
  Java'da xato ko'rinsa — foydalanuvchiga ayt (W-010).
- Yangi `-l`, yangi DLL, `wchar_t`, locale/`wctype` funksiyalari, `MultiByteToWideChar` (yadroda), rekursiya, global holat
  (yadro sof va qayta kiriluvchan) — yo'q. `--gc-sections`/link bayroqlari o'zgarmaydi.
- Izoh/satrlarda `http://`, `https://`, tarmoq DLL nomlari, `LoadLibrary`, `OutputDebugString` so'zlari yozilmasin (darvoza ushlaydi).
- `main.c` ga yangi API ulanmaydi (2-bosqich). Tutuq sozlamasi (`settings.ini`) — 2-bosqich.
- NFC qilinmaydi; birikuvchi belgilar oddiy belgi sifatida o'tadi.

## TEKSHIRILMAGAN → tekshiruv (research "Ochiq savollar")
| # | Da'vo | Qanday tasdiqlanadi |
|---|---|---|
| 1 | `toLowerCase` bilan nishonlarga faqat bosh harflar + `İ` tushadi | Generator `uni_lt` ro'yxati + xesh (mezon 5, 6) |
| 2 | Ikki bosqichli jadval hajmi | Generator hisoboti, ≤ 24 576 B (mezon 6) |
| 3 | Java UTF-8 enkoderi almashtirish bayti | Ahamiyatsiz: vektorlarda yolg'iz surrogat yo'q; C xatti-harakati o'z testida qotiriladi (mezon 10) |
| 4 | Android `isWhitespace` (U+180E) | JDK 21 semantikasi qotiriladi (mezon 5, W-017 qatori); Android qurilma farqi — hujjat |
| 5 | 1 MB vaqti | `bench_text` (mezon 12, 13) |
| 6 | MultiByteToWideChar maximal subpart | Qo'lda, axborot uchun |
| 7 | Unicode litsenziyasi | W-016: LICENSE + eslatma; JDK'dagi `unicode.md` borligini developer tekshiradi |
| 8 | Birikuvchi belgili vektorlar yo'q | W-017 qatorlari (mezon 1) |
| — | `technical()` ni qisqartirish (`toLowerCase(ROOT)`siz) | Generator o'z-o'zini tekshirish 2 (barcha 1 114 112 kod nuqta) |

## Ilova A — Android prompti `android-prompts/1.md` (reja; yakunda haqiqiy sonlar bilan yoziladi)
Kerak, lekin **faqat axborot** (Android kodi o'zgarmaydi):
1. `convert.tsv` ga W-017 qatorlari qo'shildi (yangi toifalar `birikuvchi`, `unicode`, `bosliq` kengaydi); `# android:` SHA
   o'sha. VectorsTest (0-prompt) kutilgan sonlari: `live 175/175 · text T/T · cyr C/C · o'tkazildi keys 30`. 0-prompt hali
   yuborilmagan bo'lsa — 1-prompt bilan birga (sonlar 1-promptdagidek).
2. D-011 kengaytmasi D-yozuviga qo'shimcha jumla: "Vektorlar JDK 21 (Unicode 15.0) semantikasida; real qurilmada
   `Character.isUpperCase` faqat Lu (ICU) va eski API'larda Unicode versiyasi past — ekzotik qo'shnilarda (`ЁⅠ`) farq bo'lishi
   mumkin, ma'lum va tuzatilmaydi (W-016)."
3. Savol (qaror emas): kirishdagi ajratilgan belgilarni (`ö` → `ö`) NFC'ga keltirish — kelajakda **ikkala tomonda birga**
   (foydalanuvchi qarori 2026-10-29); hozir hech narsa qilinmaydi, `birikuvchi` qatorlari hozirgi xatti-harakatni qotiradi.
4. `Transliterator.java`/`Engine.java` o'zgarsa — Windows sessiyasiga ayting: `gen.sh write` + `gen.sh tables` qayta ishlaydi
   (SHA bog'lanishi C testini yiqitadi).
