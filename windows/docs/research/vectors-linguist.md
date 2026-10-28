# Lingvist xulosasi — `shared/vectors/convert.tsv` (0-bosqich, mezon 11)

Sana: 2026-10-28 · Ko'rgan: linguist agent · Fayl: `# android: Engine.java c5d6927048a8 Transliterator.java 0ed86c6ab242`
Qator raqamlari — fayldagi fizik qator (`cat -n`), dizayndagi raqamlar bilan bir xil.

## Qisqa xulosa

- **Ko'rilgan qatorlar: 412 / 412** (live 173, keys 30, text 81, cyr 128). `text`/`cyr` `want` ustuni to'liq, `live` qamrovi
  va `keys` semantikasi (⌫ bekor, reset, noundo, tarix) ko'rib chiqildi.
- **Baho: SHARTLI QABUL.** Format va qamrov 0-bosqich uchun yetarli; vektorlar Android'ning hozirgi xatti-harakatini
  to'g'ri qayd etadi (W-010). Lekin 7 ta qatorda Android natijasi lingvistik jihatdan xato yoki chala — ular `note` da
  `lingvist: …` belgisi bilan qolishi va Android sessiyasiga yetkazilishi kerak (pastda, (b) ro'yxati). Qamrovga
  9 ta qo'shimcha qator taklif qilinadi (2 tasi muhim: tirnoq ichidagi `-o'` va rasmiy `ʻ` bilan `text` rejimi).
- Dalil manbalari: `app/src/main/assets/uz_words.txt` (lotin lug'at; chastota 0 = imlo lug'ati), `uzc_words.txt`
  (kirill), haqiqiy `Transliterator`/`Engine` klasslari bilan sinov (javac, scratchpad).
  Rasmiy 1995 qoidalari matni qo'limda yo'q — imlo bo'yicha da'volar **lug'atdagi shakl** bilan asoslangan.

## (b) Android natijasi lingvistik xato bo'lgan qatorlar

| # | Qator | Android | To'g'ri (taklif) | Dalil | Daraja |
|---|---|---|---|---|---|
| b1 | 328 `объект` | `ob'yekt` | `ob'ekt` | lug'at: `ob'ekt` 8, `ob'ektni` 5, `ob'ektlarni` 4, `sub'ekt` 1, `in'eksiya`, `ad'ektiv`, `feld'eger` (0); `ob'yekt` va `obyekt` — **yo'q** | O'rta |
| b2 | 329 `съезд` | `s'yezd` | `s'ezd` | lug'at: `s'ezd` (0); `s'yezd`, `syezd` yo'q | O'rta |
| b3 | 408 `подъезд` | `pod'yezd` | `pod'ezd` | lug'at: `pod'ezd` (0); `pod'yezd`, `podyezd` yo'q. Kirillda `подъезд` 7, `подъезди` 10 — haqiqiy so'z | O'rta |
| b4 | 365/366 `мўъжиза` | `mö'jiza` / `möʼjiza` | `möjiza` | lug'at: `möjiza` 1, `möjizaga` 1, `möjazgina` 1, `mötabar` 1, `mötadil` 0; `mö'…` boshlanadigan so'z **0 ta**. Kirillda `мўъжиза` 53 — tez-tez uchraydi | O'rta |
| b5 | 232 `(www.shop.uz)` | `(www.şop.uz)` | `(www.shop.uz)` | Manzil buziladi. Sabab: `technical()` bo'lakni `(` bilan birga tekshiradi (`startsWith("www.")`). Sinov: `«www.shop.uz»` → `«www.şop.uz»`, `Sayt:www.shop.uz` → `Sayt:www.şop.uz` | O'rta |
| b6 | 279, 280 NBSP | 279 `shahar` o'girilmadi; 280 `www.şop.uz` | 279 `şahar\u00A0https://…`, 280 `şahar\u00A0www.shop.uz` | `Character.isWhitespace(U+00A0)` = false → `shahar\u00A0https…` bitta bo'lak. 279 — so'z o'girilmay qoladi, 280 — URL buziladi. NBSP Word/veb matnidan nusxada keng tarqalgan | O'rta |
| b7 | 402 `борщ`, 409 `щётка` | `borş`, `şyotka` | `borşç`, `şçyotka` | lug'at: `borşç` 1 (korpus); `borş` yo'q. щ = şç (lotin amaliyotida `shch`) | Past |

Kichik (b) — eslatma sifatida, Android'ga yuborish shart emas:
- 374 `тобеъ` → `tobeʼ`. Lotin lug'atda `tobe` (0), `tobelik` (0); `tobe'` yo'q. Kirillda `тобе` 14, `тобеъ` 3. So'z oxiridagi
  `ъ` lotinda tushadi — Past.
- 356 `Я КЕЛДИМ` → `Ya KELDIM` (pastda, FARQ tahlilida) — Past.

### Android sessiyasi uchun tuzatish takliflari (W-010 — Windows tuzatmaydi)
1. **b1–b3 (`ъ` + `е`)**: `Transliterator.letter` — `е` ning `ye` sharti ro'yxatidan `ъ` ni olib tashlash (`"ь'"` qoladi):
   `ъ`+`е` → `'e` (ob'ekt, s'ezd, pod'ezd). `ъ`+`ё/ю/я` o'zgarmaydi — lug'atda `s'yomka`, `pod'yom`, `ad'yutant`,
   `kon'yunktura` bor (sinov: `съёмка` → `s'yomka`, `адъютант` → `ad'yutant` — to'g'ri). `ь`+`е` → `ye` qoladi
   (`премьера` → `premyera`, lug'atda `premyera` 1 — to'g'ri). Muqobil (`obyekt` — OAV amaliyoti) lug'atda yo'q, shuning
   uchun lug'atdagi shakl tanlandi; yakuniy tanlov — D-qaror.
2. **b4 (`ўъ`)**: `ў` dan keyingi `ъ` tushadi (`мўъжиза` → `möjiza`, `мўътадил` → `mötadil`, `мўътабар` → `mötabar`).
   Lotin yozuvdagi `mo''tadil` (foydalanuvchi o'zi yozgan tutuq) — tegilmaydi (pastda, 254).
3. **b5**: `technical()` dan oldin bo'lak boshidagi `( [ « " '` va oxiridagi `) ] » " ' . , ; : ! ?` belgilarini kesib
   tekshirish; ichki `Sayt:www.…`/`shahar:https://…` uchun — `://` yoki `www.` boshlangan joydan bo'lak oxirigacha texnik.
4. **b6**: bo'laklash `Character.isWhitespace(c) || Character.isSpaceChar(c)` (U+00A0, U+2007, U+202F ni ham qamraydi);
   `perWord` da ham xuddi shunday.
5. **b7**: `щ` → `şç` (`Щ` → `Şç`, butun so'z katta — `ŞÇ`). Kamdan-kam so'z — eng past ustunlik.
6. **Yangi topilma (vektorlarda hali yo'q) — `ьо`**: `бульон` → Android `bulon`; to'g'ri `bulyon`. Lug'at (korpus):
   `pavilyon` 1 vs `pavilon` 0, `medalyon` 1 vs `medalon` 0; `poçtalyon`, `kompanyon`, `losyon` bor. Kirillda
   `павильон…` ~50 ta shakl. Qoida: `ь` + `о` → `yo`. Ustunlik: O'rta.
7. **Yangi topilma — tirnoq ichida `-o'`**: `'kino'` → `'kinö`, `U 'radio'ni yoqdi` → `U 'radiöni yoqdi`,
   `'metro' dedi` → `'metrö dedi` (Engine ham, Transliterator ham). Lug'atda `-ö` bilan tugaydigan so'z 24 ta, eng
   kattasining chastotasi 1 (`obrö`, `röbarö`); `-o` bilan tugaydigani 902 ta (`havo` 323, `muammo` 315, `xato` 269,
   `radio` 54, `metro` 42). Taklif (avval faqat `Transliterator`, keyin D-011 qarori bilan Engine): so'z oxiridagi `o'`
   (keyin harf emas) va shu so'z oldida ochuvchi `'` bo'lsa — yopuvchi tirnoq, `ö` emas. `g'` ga tegilmaydi
   (`toğ` 56, `boğ` 30 — so'z oxirida `ğ` keng tarqalgan; `'bog'` haqiqatan noaniq). Ustunlik: Yuqori (kundalik matn).

## Qo'lda kutilgandan farq qilgan 7 qator (FARQ) — hukm

| Qator | Android | Qo'lda | Hukm |
|---|---|---|---|
| 232 `(www.shop.uz)` | `(www.şop.uz)` | `(www.shop.uz)` | **Android xatosi** (b5). Qavs ichidagi manzil — oddiy holat. |
| 254 `mo''tadil` (tutuq) | `möʼtadil` | `moʼtadil` | **Qo'lda kutilgan noto'g'ri.** `o'` — bu `ö` harfi; qo'lda natija uni yo'qotadi. Foydalanuvchi o'zi yozgan ikkinchi `'` — tutuq, `ʼ` ga to'g'ri o'girilgan (97 `live` va 365 `cyr` bilan izchil). Lug'at shakli `mötadil` (tutuqsiz), lekin konvertor foydalanuvchi yozgan belgini olib tashlamasligi kerak — buni Tekşiriş/tuzatish taklif qilishi mumkin. Note'ga: `lingvist: Android to'g'ri; lug'at shakli mötadil`. |
| 279 `shahar\u00A0https://…` | o'zgarmadi | `şahar\u00A0https://…` | **Android xatosi** (b6). Qo'lda kutilgan to'g'ri. |
| 280 `shahar\u00A0www.shop.uz` | `şahar\u00A0www.şop.uz` | `şahar\u00A0www.shop.uz` | **Android xatosi** (b6) — URL buziladi. |
| 328 `объект` | `ob'yekt` | `obyekt` | **Ikkalasi ham lug'atga mos emas** (b1). Lug'at: `ob'ekt` (8). Android `ob'yekt` — hech qayerda yo'q gibrid. |
| 329 `съезд` | `s'yezd` | `syezd` | Xuddi shunday (b2). Lug'at: `s'ezd`. |
| 356 `Я КЕЛДИМ` | `Ya KELDIM` | `YA KELDIM` | **Android chalaligi** (qo'lda to'g'ri), Past. Bir harfli so'z registri qo'shni so'zdan olinmaydi. Taklif: bir harfli katta so'z (`Ё Ю Я`, so'z boshidagi `Е`) — qo'shni so'z butunlay katta (≥ 2 harf) bo'lsa, `YO/YU/YA/YE`. Eslatma: `Я` — ruscha so'z; o'zbekcha misol — `Ё` (yoki): `Ё ОЛМА, Ё НОК` → Android `Yo OLMA, Yo NOK` (kutilgan `YO OLMA, YO NOK`). |

## Android to'ldirgan 11 qator — hukm

| Qator | Natija | Hukm |
|---|---|---|
| 233 `shop.uz` → `şop.uz` | Cheklov (hujjatlash to'g'ri) | Ideal: o'zgarmasin. Taklif: bo'lak `[\w.-]+\.(uz\|com\|org\|net\|ru\|io)(/…)?` ko'rinishida bo'lsa — texnik. Xavfi kam (o'zbek so'zi `.uz` bilan tugamaydi). Past. |
| 238 `shahar:https://…` → o'zgarmaydi | Cheklov | Ideal: `şahar:https://…`. Bo'sh joysiz `:` — kam uchraydi (b5 taklifining 2-qismi hal qiladi). Past. |
| 240 `C:\Users\shahzod` → `C:\Users\şahzod` | Cheklov | Ideal: o'zgarmasin. Windows'da yo'l nusxalash ko'proq — `:\` yoki `\\` bor bo'lak → texnik. Past–O'rta (Windows uchun). |
| 332 `ЕИ` → `YEI` | To'g'ri | Mexanik qoida (so'z boshida `е` → `ye`, butun so'z katta). Amaliyotdagi `YI`/`YeI` — lug'atda ikkalasi ham yo'q; qoldirish mumkin. |
| 342 `абзац` → `abzats` | To'g'ri | `ц` unlidan keyin → `ts`. |
| 348 `пицца` → `pitssa` | To'g'ri | Lug'atda aynan `pitssa` (0) — imlo lug'ati shakli. |
| 355 `Я` → `Ya` | To'g'ri | Yolg'iz katta harf — bosh harf shakli maqbul. |
| 402 `борщ` → `borş` | **Xato** (b7) | Lug'at `borşç`. |
| 408 `подъезд` → `pod'yezd` | **Xato** (b3) | Lug'at `pod'ezd`. |
| 409 `щётка` → `şyotka` | **Xato** (b7) | `şçyotka` (mexanik). O'zbekcha so'z `çötka` (lug'atda 4) — konvertor buni bilmaydi, normal. |
| 413 `манзил:https://gov.uz` → o'zgarmaydi | Cheklov | Ideal: `manzil:https://gov.uz` (238 bilan bir sabab). Past. |

Qolgan qatorlar (live/keys/text/cyr) — imlo bo'yicha to'g'ri. Alohida tekshirilganlari: `ц` qoidasi (337–347, `aksiya`,
`kvars`, `Sitseron`), `е` (324–336), `ё ю я` (349–362), `сҳ → s'h` (376–381), qisqartmalar (`AQŞ`, `MÇJ`, `ÖzMU`,
`SamDÇTI`), `ь` (`kompyuter` 68, `iyun` 22 — lug'atda bor), `keys` 192 `dish\b\bh → diş`, 193 `sh\bh → shh`.

## (a) Qamrov — yetarli, quyidagilar qo'shilsa yaxshi

Talab qilingan toifalarning barchasi bor: sh/ch/o'/g' + katta variantlar (35–56), tutuq (88–101, 241–256), ajratuvchi
apostrof (102–112, 257–262, 376–381), 6 apostrof turi va 7 "apostrof emas" (57–87), `ц` boshi/o'rtasi/undoshdan keyin
(337–348), `е`/`ye` (324–336), `ё ю я ъ ь` (349–375), ruscha o'zlashmalar (396–409), URL/email/raqam/qisqartma, aralash
matn va homoglif. **Qamrov: yetarli** (0-bosqich uchun). Qo'shish taklifi (`gen.sh write` orqali; `want` — Android
natijasi, ideal — `note` da):

| # | mode | in | Android hozir | note (ideal) | Nega |
|---|---|---|---|---|---|
| q1 | text | `U 'radio'ni yoqdi` | `U 'radiöni yoqdi` | `lingvist: ideal 'radio'ni` | b-7: eng ko'p uchraydigan xato xavfi |
| q2 | live | `'kino'` | `'kinö` | `lingvist: ideal 'kino'` | Engine'da ham bor (D-011) |
| q3 | text | `Oʻzbekiston Respublikasi` (U+02BB) | `Özbekiston Respublikasi` | — | `text` rejimida rasmiy `ʻ` hech qayerda yo'q (faqat `live` da); rasmiy matnlar shu belgi bilan nusxalanadi |
| q4 | text tutuq | `taʼlim` (U+02BC) | `taʼlim` | allaqachon tutuq | rasmiy `ʼ` bilan matn |
| q5 | cyr | `бульон` | `bulon` | `lingvist: ideal bulyon` | yangi topilma (`ьо`) |
| q6 | cyr | `премьера` | `premyera` | — | `ь`+`е` — b1 tuzatilganda regressiya qo'riqchisi |
| q7 | cyr | `съёмка` | `s'yomka` | — | `ъ`+`ё` — b1 tuzatilganda o'zgarmasligi kerak |
| q8 | cyr | `машъал` · live `mash'al` | `maş'al` | — | `ş` + tutuq (ajratuvchidan farqli: bu yerda `sh` — haqiqiy ş) |
| q9 | cyr | `Ё ОЛМА, Ё НОК` | `Yo OLMA, Yo NOK` | `lingvist: ideal YO OLMA, YO NOK` | 356 ning o'zbekcha varianti (`Я` ruscha) |

Ixtiyoriy (Past): cyr `беш-етти` → `beş-yetti` (defisdan keyin `ye` — Android to'g'ri), text `«www.shop.uz»` (b5),
text `ChatGPT` → `ÇatGPT` (inglizcha brend o'giriladi — hujjatlash uchun).

Mavjud qatorlarga `note` taklifi: 328, 329, 402, 408, 409, 365, 366 → `lingvist: Android xato, ideal …`;
232, 279, 280 → `lingvist: Android xato`; 254 → `lingvist: Android to'g'ri, qo'lda kutilgan xato`; 356 → `lingvist: Past`.
414 `(www.gov.uz) сайти` — manzilda almashadigan juft yo'q, shuning uchun b5 ni tekshirmaydi; `(www.shop.uz) сайти` ga
almashtirish foydali.
