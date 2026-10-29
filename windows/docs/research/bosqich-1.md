# Tadqiqot: 1-bosqich — butun matn yadrosi C'da (Transliterator/Engine paritet)
2026-10-29 · Muallif: researcher · Bog'liq: [[STATE]] · [[design/bosqich-1]] · [[DECISIONS]] (W-009, W-010, W-013) · [[research/vectors-linguist]] · [[design/bosqich-0]]

> `[n]` — pastdagi "Manbalar" (hammasi 2026-10-29 da tekshirildi). "kod" — `Transliterator.java`/`Engine.java` ni o'qishdan
> kelib chiqqan xulosa (qator raqami bilan). Manbada ham, kodda ham yo'q — **TEKSHIRILMAGAN**.

## Xulosa (10 qator)
1. `convert(s, tutuq)` yo'lida **regex yo'q**; ishlatiladigan API: `Character.isWhitespace`, `isLetter`, `isUpperCase`, `isLowerCase`,
   `toLowerCase(char)`, `String.toLowerCase/toUpperCase(Locale.ROOT)`, `indexOf/contains/startsWith` (kod 28–123, 246–248).
   `isLetterOrDigit`, `getType`, `regionMatches` convert yo'lida yo'q (`regionMatches` — faqat `toCyrillic`, 172).
2. Hammasi **`char` (UTF-16 kod birligi)** ustida: surrogat — "undefined" (isLetter=false, toLowerCase=o'zi) [1]. WCHAR ham kod
   birligi [9] → C yadrosi UTF-16 birligida ishlasa, surrogat/emoji xatti-harakati avtomatik bir xil. `wchar_t` emas — Linux'da 32 bit [14].
3. Unicode: JDK 21 = **15.0** [1]; Android qurilmada ICU: API 21 → 6.3 … API 34 → 15.0, API 35 → 15.1 [6]. Vektor orakuli — JDK 21.
4. **JDK ↔ Android farqi:** JDK `isUpperCase/isLowerCase` = Lu/Ll **+ Other_Uppercase/Other_Lowercase** [1]; Android = ICU `u_isupper/u_islower`
   = faqat Lu/Ll [3][5]. Farq faqat Ⅰ–Ⅿ, Ⓐ–ⓩ, ª º, ʰ–ʸ kabi 236 BMP belgisida [7] — C **JDK 21 ni** takrorlaydi (vektorlar shunday).
5. C'da kerakli jadvallar: `isWhitespace` (17 qiymat/oraliq, qo'lda), `toLowerCase` faqat kichik nishon to'plami uchun (≈ 90 juft),
   `isLetter/isUpper/isLower` — butun BMP; eng oddiy: 3 ta bitmap × 8 KB = **24 KB**, JDK'dan generator bilan (har 65 536 birlik tekshiriladi).
6. Chiqish uzunligi: UTF-16 da **≤ 2n** (е/ё/ю/я/ц → 2 birlik, `ёёё` bu chegaraga yetadi); UTF-8 da ≤ 2× bayt (`'`→`ʼ` 1→2),
   almashtirish rejimida U+FFFD bilan ≤ 3×. API: Win32 uslubi — har doim kerakli uzunlikni qaytarish, `cap` yetmasa yozmaslik [11][12].
7. UTF-8: o'z dekoder/enkoderi (Linux testida ham), ikki rejim — qat'iy (xato + joy) va U+FFFD (maximal subpart [13]);
   Windows `MB_ERR_INVALID_CHARS`/`WC_ERR_INVALID_CHARS` semantikasiga mos [11][12]. Yolg'iz surrogat UTF-16 yadroda tegilmaydi.
8. Ishlash: algoritm O(n) (texnik tekshiruv faqat bo'lak boshida); C'da O(n²) xavfi — har belgida bo'lakni qayta skanerlash,
   `realloc` per belgi, `strlen` siklda. 1 MB < 200 ms katta zaxira bilan erishiladi (taxmin — TEKSHIRILMAGAN, o'lchanadi).
9. 6 FARQ qatori (233, 280, 281, 333, 334, 361) va lingvist qatorlari — C **Android'ning hozirgi natijasini** takrorlaydi (W-010,
   README 56-qator); sabablari kodda aniq: `technical()` startsWith, NBSP ≠ whitespace, `"ъь'"`, `allCaps` faqat qo'shnidan.
10. NFC yo'q (foydalanuvchi qarori): `ö` o'zgarmaydi — lekin vektorlarda birikuvchi belgi **umuman yo'q**; qo'shish tavsiya.

## 1. Java API → Unicode semantikasi → C (convert yo'li)
| Java chaqiruvi (kod qatori) | Argument doirasi | Semantika (JDK 21) | C'da teng yo'l |
|---|---|---|---|
| `Character.isWhitespace(char)` (48, 50) | **ixtiyoriy** belgi (bo'lak chegarasi) | Zs/Zl/Zp, lekin U+00A0, U+2007, U+202F emas; + 09–0D, 1C–1F [1] | Aniq ro'yxat: `09–0D, 1C–20, 1680, 2000–2006, 2008–200A, 2028, 2029, 205F, 3000` — Unicode 15.0 White_Space Zs/Zl/Zp qatorlaridan [7] minus NBSP'lar [1]. U+0085 (Cc) — **emas** [1][7] |
| `isCyrillic` = `CYR.indexOf(toLowerCase(c))` (28) | ixtiyoriy | `toLowerCase(char)` — UnicodeData oddiy moslik, 1:1 [1] | 37 kichik harf (U+0430–044F, ё ў қ ғ ҳ) + ularning bosh harflari. Boshqa belgi `toLowerCase` bilan bu 37 tadan biriga tushmaydi — **TEKSHIRILMAGAN** (generator butun BMP bo'yicha tasdiqlasin) |
| `toLowerCase(prev)` → `isVowel`, `"ъь'"` (97, 248) | **ixtiyoriy** prev | xuddi shu | Nishon: `аеёиоуўэюяы aeiouö ъ ь '`. Oddiy bosh harflardan tashqari **U+0130 İ → i** (UnicodeData oddiy moslik) — `İц` → `İts`. Boshqa istisno yo'qligi — TEKSHIRILMAGAN (generator) |
| `toLowerCase(next) == 'ҳ'` (79) | ixtiyoriy | xuddi shu | `next ∈ {ҳ U+04B3, Ҳ U+04B2}` |
| `Character.isUpperCase(char)` (78, 84, 95) | c — kirill; **prev/next — ixtiyoriy** | Lu **yoki** Other_Uppercase [1] | BMP bitmap (JDK'dan). Other_Uppercase BMP'da: 2160–216F, 24B6–24CF (42 ta) [7] |
| `Character.isLowerCase(char)` (84) | next — ixtiyoriy | Ll **yoki** Other_Lowercase [1] | BMP bitmap. Other_Lowercase BMP'da 194 ta (ª º ʰ–ʸ ˀˁ ˠ–ˤ U+0345 … ⓐ–ⓩ) [7] |
| `Character.isLetter(char)` (122–123, 246) | **ixtiyoriy** (out oxirgisi, s[i+1], prev) | Lu Ll Lt Lm Lo [1]; ʻ ʼ (Lm) — harf | BMP bitmap. Surrogat → false [1] |
| `String.toLowerCase(Locale.ROOT)` (70, `technical`) | butun bo'lak | to'liq moslik, uzunlik o'zgarishi mumkin (İ → i̇) [2] | Kerak emas: faqat `@`, `://`, `www.` qidiriladi. `w`/`.` ga tushadigan yagona belgi — `W` (TEKSHIRILMAGAN, generator); İ kengayishi prefiksni `www.` qila olmaydi (birinchi belgi `i`) → C: `@` bormi, `://` bormi, bo'lak boshi ASCII registrsiz `www.` |
| `String.toUpperCase(Locale.ROOT)` (102) | faqat `LAT[]` qiymatlari | ß→SS kabi 1:M moslik bor [2], lekin LAT'da yo'q; ROOT — turkcha i→İ emas [2] | Statik jadval: `ğ→Ğ ş→Ş ç→Ç ö→Ö`, `yo→YO/Yo` va h.k. — oldindan hisoblangan 3 shakl (kichik, Bosh, KATTA) |
| `Engine.combine`, `isApostrophe` (Engine 11–29) | ixtiyoriy | faqat ASCII + 6 apostrof | `engine.c` da bor (D-011), o'zgarmaydi |

**Muhim kod nozikliklari (C aynan takrorlashi kerak):**
- `combine` **manba** juftida ishlaydi (60), chiqishda emas: `сh` (kirill с + lotin h) → `sh`, `ş` emas (kod).
- Kirill tekshiruvi `combine` dan **oldin** (54–59); texnik bo'lak tekshiruvi undan ham oldin (48–51) → `манзил:https://…` kirillda qoladi (418-qator).
- `cyrillic()` da `prev`/`next` — **manba** belgilari (77); `betweenLetters` esa **chiqishning** oxirgi belgisiga qaraydi (122) →
  C'da `last_out` o'zgaruvchisi saqlansin (o'lchov rejimida `dst` bo'lmasa ham to'g'ri bo'lishi uchun).
- `tutuq`: kirill natijasidagi `'` (ъ, сҳ) **shartsiz** `ʼ` ga (57: `тобеъ → tobeʼ`); lotin apostrof esa faqat `betweenLetters` va `c != ʼ` (62).
- `ь` → bo'sh satr (0 birlik) — `last_out` o'zgarmaydi.
- **Bizga ta'siri:** BMP uchun 3 ta bitmap + kichik qo'lda jadvallar yetarli; supplementary belgilar Java'da ham "harf emas" bo'lgani uchun
  jadval BMP bilan cheklanadi. Tarmoq/kutubxona kerak emas; generator — mavjud `tools/vectors/` (JDK 21, faqat yig'ish vaqtida).

### Qaysi kod nuqtalari amalda ahamiyatli
| Guruh | Qayerda ta'sir qiladi | Baho |
|---|---|---|
| ASCII, Latin-1, Latin Ext-A (ş ğ ö ç İ ı), kirill U+0400–04FF, apostroflar, bo'shliqlar (NBSP, U+202F, U+3000, U+2028) | vektorlarda bor (277–284, 57–87) | **Aniq bo'lishi shart** |
| Birikuvchi belgilar U+0300–036F (Mn, harf emas) | `wordStart(prev)` → `ye`; `betweenLetters` → tutuq qo'yilmaydi | Real matnda bor (urg'u `о́`); vektorlarda **yo'q** — qo'shish tavsiya |
| Qozoq/tojik kirill (һ ә ң ү ұ і ӣ ӯ ҷ) | CYR da yo'q → o'zgarishsiz; qo'shni sifatida `isLetter/isUpper` | Jadval bilan avtomatik to'g'ri |
| Other_Uppercase/Lowercase (Ⅰ Ⓐ ª ʰ) | faqat `allCaps` (ko'p harfli natija: Ё Ю Я Е Ц) | Amalda deyarli yo'q; JDK bo'yicha bitmap — bepul |
| Supplementary (emoji, 𝐀) | surrogat birligi — harf emas, katta emas | Java bilan bir xil, maxsus kod kerak emas |
| Yolg'iz surrogat | o'tkaziladi | Vektor formati ruxsat bermaydi (README: D800–DFFF yo'q) → C unit-test |

**Cheklash xavfsizmi?** Jadvalni "faqat lotin+kirill" bilan cheklash paritetni ekzotik qo'shnilarda buzadi (masalan `ЁⅠ`), foydasi esa
≈ 20 KB. Tavsiya: to'liq BMP bitmap + generator bilan **65 536 birlikni to'liq solishtirish** (har predikat) — TEKSHIRILMAGAN hajm
alternativasi: ikki bosqichli jadval (256 blok × noyob bloklar) ≈ 5–15 KB (aniq son generatorda chiqadi). Lu jami 1831 kod nuqta
(barcha tekisliklar) [8].

### JDK 21 va Android ART farqi
| | JDK 21 (vektor orakuli, `gen.sh`) | Android qurilma |
|---|---|---|
| Unicode | 15.0 [1] | API-ga bog'liq: 21–22 → 6.3, 24–25 → 8.0, 34 → 15.0, 35 → 15.1 [6] |
| `isUpperCase/isLowerCase` | Lu/Ll + Other_* [1] | `u_isupper/u_islower` = faqat Lu/Ll [3][5] (2015 dan beri [4]) |
| `isLetter` | L* [1] | `u_isalpha` = L, "Java isLetter() bilan bir xil" [3][5] |
| `toLowerCase(char)` | UnicodeData [1] | `u_tolower` — UnicodeData [5] |
| `isWhitespace` | yuqoridagi ro'yxat [1] | BMP Java tomonida, qolgani `u_isWhitespace` [4][5]; ICU "Unicode versiyasi farqi tufayli Java'dan farq qilishi mumkin" deydi [5]. U+180E holati — TEKSHIRILMAGAN |
- **Bizga ta'siri:** C = vektorlar = JDK 21. Android `tests/` ham JDK'da ishlaydi (Android'siz) — demak paritet testi izchil; real telefon
  ekzotik qo'shnilarda farq qilishi mumkin (hujjatlash, tuzatmaslik — W-010).
- JDK versiyasi o'zgarsa jadval o'zgaradi → generator `Runtime.version()` / Unicode versiyasini sarlavhaga yozsin va JDK 21 ni talab qilsin.

## 2. WCHAR ↔ Java `char`, UTF-8 ↔ UTF-16
- **Bir xil birlik:** Java `char`-metodlari surrogatni "undefined" deb ko'radi [1]; Windows'da WCHAR "har doim bitta 16-bit kod birligi" [9].
  Yadro `uint16_t` (C99 `<stdint.h>`) da — Windows'da WCHAR bilan bir xil, Linux'da `wchar_t` 32 bit bo'lgani uchun [14] `wchar_t` ishlatilmaydi.
- **Yolg'iz surrogat:** Windows — "invalid and not supported. Their behavior is undefined" [10]. Java String ularni saqlaydi; convert
  ularni o'zgarishsiz o'tkazadi (kod: isCyrillic=false, combine=0). C yadro ham **tegmasin** (UTF-16 → UTF-16 yo'lida yo'qotishsiz).
- **Windows API siyosati:** `MultiByteToWideChar` — `MB_ERR_INVALID_CHARS` bilan xato (`ERROR_NO_UNICODE_TRANSLATION`), bayroqsiz —
  Vista'dan beri U+FFFD; `cchWideChar=0` — kerakli o'lcham [11]. `WideCharToMultiByte` — `WC_ERR_INVALID_CHARS` (faqat CP_UTF8/54936),
  bayroqsiz U+FFFD [12].
- **Java'da:** `new String(bytes, UTF_8)` va `getBytes(UTF_8)` noto'g'ri ketma-ketlikni charset'ning standart almashtirishi bilan
  almashtiradi [2]; UTF-8 enkoderining almashtirish bayti `?` ekanligi — TEKSHIRILMAGAN (javadoc'da aniq qiymat ko'rsatilmagan).
- **Tavsiya (yadro platformaga bog'liq emas):** o'z UTF-8 dekoder/enkoderi `engine.c` da (Linux gcc testida ham ishlaydi):
  - `strict` — birinchi noto'g'ri baytda xato kodi + bayt o'rni (3-bosqich fayl konvertori: faylni buzmaslik, foydalanuvchiga aytish);
  - `replace` — har "maximal subpart" uchun bitta U+FFFD (Unicode tavsiyasi, conformance talabi emas [13]); overlong (`C0 80`) talqini
    munozarali [13] → test bilan qotirilsin.
  - UTF-16 → UTF-8: yolg'iz surrogat — `strict` da xato, `replace` da U+FFFD (EF BF BD), WideCharToMultiByte bilan bir xil [12].
  - BOM (U+FEFF) — Java'da bo'shliq emas (Cf) → bo'lak ichida qoladi; fayl konvertorida olib tashlash/qaytarish — 3-bosqich qarori.
- **Bizga ta'siri:** Windows'da `main.c` faqat UTF-16 yadroni chaqiradi (Win32 matni WCHAR); UTF-8 o'rami testlar va 3-bosqich uchun.
  `MultiByteToWideChar` ishlatilsa ham kernel32 — darvozaga zid emas, lekin Linux testi uchun o'z o'giruvchi baribir kerak.

## 3. Natija uzunligi va API uslubi
| Kirish (UTF-16 birlik) | Chiqish | Nisbat |
|---|---|---|
| е (ye) ё ю я, ц (ts) | 2 birlik | **2.0** (eng yomon; `ёёё…` = 2n) |
| boshqa kirill (ш→ş, щ→ş, ъ→', ҳ→h …) | 1 | 1.0 |
| ь | 0 | 0 |
| сҳ → s'h | 2 → 3 | 1.5 |
| sh/ch/o'/g' → ş ç ö ğ | 2 → 1 | 0.5 |
| `'` → `ʼ` (tutuq), texnik bo'lak, boshqasi | 1 → 1 | 1.0 |
(kod: `LAT[]` 22–25, `letter` 97–103, `cyrillic` 79–81.) Android lingvist tuzatishlari (щ → şç, ь+о → yo) ham ≤ 2 da qoladi (TEKSHIRILMAGAN — tuzatish hali yozilmagan).
- **UTF-8 baytda:** kirill 2 bayt → ≤ 2 bayt; `'` 1 bayt → `ʼ` 2 bayt; `ʼ` faqat harflar orasida → amalda ≤ 1.5×, lekin oddiy chegara
  **2× bayt**; `replace` rejimida 1 noto'g'ri bayt → 3 bayt U+FFFD → chegara **3×**.
- **API tavsiyasi (Win32 uslubi [11][12]):**
  ```c
  typedef unsigned short u16char;                 /* UTF-16 kod birligi (WCHAR bilan bir xil) */
  #define ENGINE_TEXT_TUTUQ 1
  #define ENGINE_TEXT16_MAX(n) (2 * (size_t)(n))   /* bitta ajratish bilan yetadi */
  /* Qaytaradi: kerakli uzunlik (birlik). dst == NULL yoki cap < kerakli — dst ga to'liq natija yozilmagan. */
  size_t engine_text16(const u16char *src, size_t n, u16char *dst, size_t cap, unsigned flags);
  ```
  Yozish `j < cap` gacha, sanash oxirigacha → bitta o'tish; chaqiruvchi `ret <= cap` ni tekshiradi. UTF-8 o'rami: xato kodi alohida
  (`int` qaytish + `size_t *need`). Mavjud `engine_convert_text` (u32char) **o'zgarmaydi** — `live` testlari va 37/37 uchun.
- **Bizga ta'siri:** `main.c` (2-bosqich, belgilangan matn) `ENGINE_TEXT16_MAX` bilan stekda emas, uyumda bitta ajratadi; katta matnda xato yo'q.

## 4. Ishlash (1 MB < 200 ms)
- **Java algoritmi O(n):** `technical()` faqat bo'lak boshida (48), ichki skan bo'lak oxirigacha — har bo'lak 2 marta o'qiladi; tutuq
  sikli faqat yangi qo'shilgan 1–3 birlikda (57); `indexOf` 37 elementli satrda — doimiy (kod).
- **C'da O(n²) bo'lib qolish xavflari:**
  1. "Bu belgi texnik bo'lakdami?" ni har belgida orqaga/oldinga skanerlash — bo'shliqsiz 1 MB satrda ≈ 10¹² amal. Faqat bo'lak boshida.
  2. Chiqishni `realloc` bilan belgi-belgi o'stirish; `strlen`/`wcslen` siklda; `strstr` ni har pozitsiyada qayta boshlash.
  3. `CYR.indexOf` ni chiziqli qidiruv bilan ko'chirish — O(37n), xavfsiz, lekin `switch`/256-jadval tezroq.
  4. UTF-8 o'ramida har chaqiriqda butun buferni qayta o'girish (oqim/bo'lak bo'yicha emas).
- **Kutilgan:** har birlikda bir necha shart + jadval o'qish → 1 M birlik bir necha ms (taxmin, **TEKSHIRILMAGAN** — o'lchanadi).
- **O'lchash:** `tests/` da benchmark — Linux gcc `-O2`, Docker; `clock_gettime(CLOCK_MONOTONIC)`, 5 marta, mediana; kirishlar:
  (a) vektorlar `in` maydonlari 1 MiB gacha takrorlangan aralash matn, (b) patologik: bo'shliqsiz 1 MiB (oxirida `://`), faqat `ёёё`,
  faqat `'`, faqat bo'shliq, `a'a'a'…` tutuq bilan. Chegara 200 ms — yiqilsa build to'xtaydi; haqiqiy vaqt chiqishga yoziladi.
  Docker Desktop WSL2 VM'da — vaqt taxminiy (TEKSHIRILMAGAN zaxira). Wine yo'q, lekin mingw test exe **Windows xostida bevosita**
  ishga tushadi — u yerda `QueryPerformanceCounter` [15] bilan qo'lda tasdiqlash (TESTING.md ga qo'lda qadam).
- **Bizga ta'siri:** hook oqimida ishlatilmaydi (faqat 2/3-bosqich buyruqlari) — `LowLevelHooksTimeout` xavfi yo'q; baribir yadro O(n).

## 5. FARQ qatorlari va lingvist topilmalari — C nima qiladi
W-010: "Windows'da farq topilsa yoki Transliterator'da xato ko'rinsa — o'zimiz tuzatmaymiz" (DECISIONS); README 56: "faylni ham,
`Engine`/`Transliterator` ni ham 'moslab' o'zgartirmang". **Tasdiq: C Android'ning hozirgi `want` ini aynan takrorlaydi.**

| Qator | Kirish → Android (`want`) | Sabab (kod) | C'da takrorlash |
|---|---|---|---|
| 233 | `(www.shop.uz)` → `(www.şop.uz)` | `technical()` — `startsWith("www.")` bo'lak boshidagi `(` bilan (71) | prefiks tekshiruvi bo'lakning **aynan** 0-birligidan |
| 280 | `shahar https://…` → o'zgarmaydi | NBSP `isWhitespace` emas [1] → butun bo'lak `://` bilan texnik (48–51) | bo'shliq ro'yxatida U+00A0 yo'q |
| 281 | `shahar www.shop.uz` → `şahar www.şop.uz` | xuddi shu bo'lak `www.` bilan boshlanmaydi, `@`/`://` yo'q | xuddi shu |
| 333 | `объект` → `ob'yekt` | `е` oldida `ъ` → `"ъь'"` ro'yxati → `ye` (97) | `ъ` ro'yxatda qoladi |
| 334 | `съезд` → `s'yezd` | xuddi shu | xuddi shu |
| 361 | `Я КЕЛДИМ` → `Ya KELDIM` | `allCaps` faqat qo'shni belgidan: next = bo'shliq, prev = 0 (84) | so'z/gap kontekstiga qaralmaydi |
| lingvist: 180, 294 (`'kino'`→`'kinö`), 370/371 (`мўъжиза`→`mö'jiza`), 407/414 (щ→ş), 413 (`pod'yezd`), 427 (`бульон`→`bulon`), 431 (`Yo OLMA`) | | `combine` tirnoqni bilmaydi; LAT[щ]="ş"; ь→"" ; allCaps | aynan takrorlanadi |
- Android tuzatsa → `gen.sh write` bilan vektorlar yangilanadi (`# android:` SHA o'zgaradi) → C keyingi `/vazifa` da ergashadi (W-010 zanjiri).
- **Bizga ta'siri:** 1-bosqich qabul mezoni "422 qator 100%" FARQ qatorlari bilan birga; developer ularni "tuzatib" qo'ysa test yiqiladi — to'g'ri.

## Ochiq savollar / TEKSHIRILMAGAN
1. `toLowerCase(char)` bilan CYR/VOWELS/`ъь'`/`w` nishonlariga tushadigan barcha BMP belgilar ro'yxati (kutilgan: bosh harflar + U+0130) —
   generator bilan 65 536 birlikda tasdiqlash.
2. Ikki bosqichli jadvalning aniq hajmi (noyob 256-bloklar soni) — generatorda hisoblanadi; 24 KB bitmap muqobili bilan solishtirish.
3. Java UTF-8 enkoderining yolg'iz surrogat uchun almashtirish bayti (`?` deb taxmin) — vektorlarga ta'sir qilmaydi (format ruxsat bermaydi).
4. Android `isWhitespace` Java tomonidagi BMP ro'yxati (U+180E?) — joriy libcore manbasida ko'rilmadi.
5. 1 MB vaqti (taxmin: bir necha ms) va Docker/WSL2 o'lchovining Windows xosti bilan farqi.
6. MultiByteToWideChar U+FFFD ni "maximal subpart" bo'yicha qo'yadimi — Microsoft hujjatida aniq aytilmagan [11].
7. JDK'dan olingan Unicode xususiyat jadvali litsenziyasi (Unicode License v3 — eslatma talabi bormi) — architect/foydalanuvchi.
8. Vektorlarda birikuvchi belgi (`ö`, `ё`, `о́`) yo'q — NFC qarorini qotirish uchun `gen.sh` orqali qo'shish (W-013 oqimi).

## Manbalar
Kirilgan sana: 2026-10-29.
1. Java SE 21 — `java.lang.Character` (Unicode 15.0; isUpperCase/isLowerCase/isLetter/isWhitespace/toLowerCase; surrogatlar) — https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Character.html
2. Java SE 21 — `java.lang.String` (toLowerCase/toUpperCase(Locale) misollari, getBytes, String(byte[], Charset), regionMatches) — https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/String.html
3. AOSP libcore (main) — `ojluni/src/main/native/Character.cpp` (u_isupper, u_islower, u_isalpha, u_tolower, u_isWhitespace) — https://android.googlesource.com/platform/libcore/+/refs/heads/main/ojluni/src/main/native/Character.cpp
4. AOSP libcore commit dcdf811 "java.lang.Character implemented using icu4c" (2015-11) — https://android.googlesource.com/platform/libcore/+/dcdf811%5E%21/
5. ICU4C API — `uchar.h` (u_isupper: faqat "Lu"; u_islower: "Ll"; u_isalpha = Java isLetter; u_isWhitespace; u_tolower — UnicodeData) — https://unicode-org.github.io/icu-docs/apidoc/released/icu4c/uchar_8h.html
6. Android Developers — Unicode and internationalization support (API → ICU → Unicode jadvali) — https://developer.android.com/guide/topics/resources/internationalization
7. Unicode 15.0 UCD — `PropList.txt` (White_Space, Other_Lowercase, Other_Uppercase) — https://www.unicode.org/Public/15.0.0/ucd/PropList.txt
8. Unicode 15.0 UCD — `DerivedGeneralCategory.txt` (Lu jami 1831) — https://www.unicode.org/Public/15.0.0/ucd/extracted/DerivedGeneralCategory.txt
9. Microsoft Learn — Working with Strings (WCHAR = bitta UTF-16 kod birligi; updated 2026-07-15) — https://learn.microsoft.com/en-us/windows/win32/learnwin32/working-with-strings
10. Microsoft Learn — Surrogates and Supplementary Characters (yolg'iz surrogat — undefined; updated 2025-04-15) — https://learn.microsoft.com/en-us/windows/win32/intl/surrogates-and-supplementary-characters
11. Microsoft Learn — MultiByteToWideChar (MB_ERR_INVALID_CHARS, U+FFFD, cchWideChar=0; updated 2025-08-15) — https://learn.microsoft.com/en-us/windows/win32/api/stringapiset/nf-stringapiset-multibytetowidechar
12. Microsoft Learn — WideCharToMultiByte (WC_ERR_INVALID_CHARS, U+FFFD; updated 2024-02-22) — https://learn.microsoft.com/en-us/windows/win32/api/stringapiset/nf-stringapiset-widechartomultibyte
13. (qidiruv parchasi orqali, PDF to'liq o'qilmadi) Unicode UTC — L2/17-344r2 "Clarify UTF-8" (maximal subpart, conformance talabi emas) — https://unicode.org/L2/L2017/17344r2-clarify-utf8.pdf ; PR-121 (2008) — https://www.unicode.org/L2/L2008/08286-pr-121.html ; overlong munozarasi (ikkilamchi, unicode-ml 2017-05) — https://unicode.org/mail-arch/unicode-ml/y2017-m05/0176.html
14. GNU C Library manual — Extended Char Intro ("wchar_t is always 32 bits wide") — https://sourceware.org/glibc/manual/latest/html_node/Extended-Char-Intro.html
15. Microsoft Learn — Acquiring high-resolution time stamps (QPC; updated 2025-12-13) — https://learn.microsoft.com/en-us/windows/win32/sysinfo/acquiring-high-resolution-time-stamps
