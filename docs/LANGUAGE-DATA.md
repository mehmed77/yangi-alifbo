# Til ma'lumotlari manbalari (1.1.0 — tadqiqot)

Bog'liq: [[DECISIONS]] · [[ARCHITECTURE]] · [[ROADMAP]]

Maqsad: Rus, Ingliz va O'zbek kirill uchun o'zbekcha kabi to'liq takliflar tizimi (lug'at, keyingi so'z, tuzatish,
qo'pol so'zlar filtri). Hammasi APK ichida, oflayn. Ilova bepul, ochiq kodli (GPL-3.0 — uz-hunspell sababli).
Tadqiqot sanasi: 2026-10-24. Har da'vo manbaning o'z sahifasi/LICENSE faylidan tekshirildi; tekshirib bo'lmagani —
**tasdiqlanmadi**. Hajmlar yuklab olib sanalgan.

## 1. So'z chastotasi ro'yxatlari

| Manba | Tillar | Hajm | Nimadan | Litsenziya (ma'lumot) | Yangilangan | Bepul GPL ilovada |
|---|---|---|---|---|---|---|
| [rspeer/wordfreq](https://github.com/rspeer/wordfreq) | ru, en (uz **yo'q**) | large_ru 713 447, large_en 321 180 so'z (small: 61k / 29k) | Vikipediya, subtitr, yangilik, kitob, Twitter (+ en: Reddit, veb) | **CC BY-SA 4.0** (kod Apache-2.0); SUBTLEX mualliflari, OpenSubtitles, Google Books eslatilishi so'ralgan | **Muzlatilgan**: 2024-09 SUNSET.md — ma'lumot ~2021 gacha, yangilanmaydi | ✅ (BY-SA → GPL-3 bir tomonlama mos; atributsiya) |
| [hermitdave/FrequencyWords](https://github.com/hermitdave/FrequencyWords) | ru, en (uz **yo'q**) | ru_full 1,42M, en_full 1,66M yozuv; 50k ro'yxatlar | OpenSubtitles 2018 | CC BY-SA 4.0 (kod MIT) | 2022-02 | ✅, lekin **en qisqartmalar bo'lingan** ("don", "t") — klaviaturaga yaramaydi |
| [AOSP LatinIME](https://android.googlesource.com/platform/packages/inputmethods/LatinIME/+/refs/heads/main/dictionaries/) / [Helium314/aosp-dictionaries](https://codeberg.org/Helium314/aosp-dictionaries) | en, ru (uz yo'q) | main_en_US 160 715 so'z + **481 875 bigram**, 1300 "offensive" belgisi; main_ru 220 492 so'z, **bigram 0** | Android klaviaturasining o'z lug'ati | Apache-2.0 (AOSP NOTICE; ro'yxatlarga alohida litsenziya yo'q — amalda Apache) | 2014 | ✅ (eng xavfsiz litsenziya) |
| [u2b3k/uz-hunspell](https://github.com/u2b3k/uz-hunspell) `uz_UZ_Cyrl.dic` | uz kirill | 95 995 o'zak + affiks qoidalari | Imlo lug'ati | GPL-3.0 (lotin qismini allaqachon ishlatamiz) | 2025-09 | ✅ — lekin **chastota yo'q** |
| [kmashrab/uzbek-wordlist](https://github.com/kmashrab/uzbek-wordlist) | uz kirill | 46 520 qator (+ ismlar, joylar) | Qo'lda tuzilgan | GPL-2.0 ("or later"mi — tasdiqlanmadi) | 2019 (amalda to'xtagan) | ⚠ — kam foyda |
| Norvig count_1w/2w | en | 333k so'z, 250k bigram | Google Web Trillion (2006) | Ma'lumot litsenziyasi **yo'q** (LDC) | 2006 | ❌ |
| RNC chastota lug'ati (Lyashevskaya & Sharov) | ru | lemmalar | Rus milliy korpusi | © ИРЯ РАН, ochiq litsenziya yo'q | 2009 | ❌ |

**Ochiq o'zbek kirill chastota ro'yxati topilmadi.**

## 2. Gaplar korpusi (keyingi so'z — bigram/trigram)

| Manba | Tillar va hajm | Uslub | Litsenziya | Yangilangan | Bepul GPL ilovada |
|---|---|---|---|---|---|
| [OPUS OpenSubtitles v2024](https://opus.nlpl.eu) | ru 107M gap, en 1,14 mlrd gap; **uz 667 gap** | **Suhbat (film dialoglari)** | Litsenziya ko'rsatilmagan; opensubtitles.org havolasi + Lison & Tiedemann 2016 iqtibosi so'raladi; "matn bizniki emas" — tarjimalar mualliflik huquqi noaniq | 2024 | ⚠ — faqat **yig'ilgan sanoqlar** (gaplar emas) tarqatilsa xavf past, lekin huquqiy noaniqlik bor |
| [Tatoeba](https://tatoeba.org) | eng 2,05M, rus ~1,23M, uzb 1 262 | **Kundalik qisqa gaplar** | CC BY 2.0 FR (qismi CC0) | Har hafta | ✅ — toza, lekin kichik |
| [Leipzig Corpora](https://wortschatz.uni-leipzig.de/en/download) | rus/eng news 2023–2025 1M, rus web 2019 1M, eng web 2018 1M; **uzb_community_2017: 663k gap, ~85% kirill** (yuklab tekshirildi, `E:\lz`) | Yangilik, veb (rasmiy) | Yuklanadigan korpuslar "CC BY" (aniq matni **tasdiqlanmadi** — sayt bot-himoyasi ortida); veb-xizmat CC BY-NC | 2017–2025 | ⚠ — litsenziya matnini qo'lda tasdiqlash kerak |
| Vikipediya dump | ru, en (uz — lotin) | Ensiklopedik | CC BY-SA 4.0 | Doim | ✅ — lekin uslub klaviaturaga mos emas |
| Taiga (ru), DailyDialog (en), CC-100/OSCAR, Glot500 | — | — | Litsenziya yo'q / NC-SA / aralash | — | ❌ |

## 3. Qo'pol so'zlar ro'yxati

| Manba | ru | en | uz | Litsenziya |
|---|---|---|---|---|
| [LDNOOBW](https://github.com/LDNOOBW/List-of-Dirty-Naughty-Obscene-and-Otherwise-Bad-Words) | 151 | 403 | — | CC BY 4.0 (2024-08) |
| [denexapp/russian-bad-words](https://github.com/denexapp/russian-bad-words) | 34 fayl, so'z shakllari bilan | — | — | MIT |
| python-obscene-words-filter (asyncee, PyPI) | o'zak regex + istisnolar ("оскорблять", "употреблять") | — | — | MIT (GitHub repo endi 404, PyPI'da bor) |
| censor-text/profanity-list | 151 (=LDNOOBW) | 2 487 (ortiqcha bloklaydi) | — | Unlicense (arxivlangan) |
| AOSP main_en_US `possibly_offensive` | — | 1 300 belgi | — | Apache-2.0 |

**O'zbekcha ochiq ro'yxat yo'q** — mavjud qo'lda tuzilgan ro'yxatimiz (D-008) kirillga o'giriladi.
Rus tilida so'kinishlar o'zakdan ko'p shakl hosil qiladi — butun so'z xeshi yetmaydi, **o'zak (prefiks) xeshlari** kerak
(bizning `Blocklist` prefiks xeshni allaqachon qo'llaydi).

## 4. O'zbek kirill klaviatura joylashuvi

Windows **KBDUZB** (= Linux xkb `uz(cyrillic)`), [kbdlayout.info/kbduzb](https://kbdlayout.info/kbduzb) — ЙЦУКЕН, 4 ta almashtirish bilan:
```
raqamlar: ё 1 2 3 4 5 6 7 8 9 0 ғ ҳ
1-qator:  й ц у к е н г ш ў з х ъ        (ў — щ o'rnida)
2-qator:  ф қ в а п р о л д ж э          (қ — ы o'rnida)
3-qator:  я ч с м и т ь б ю .
```
Gboard'ning "Ўзбекча (кирилл)" joylashuvi rasmiy hujjatda topilmadi — **tasdiqlanmadi** (haqiqiy telefonda ko'rish kerak).
Telefonda raqamlar qatoridagi ғ ҳ uchun harflar orasida joy kerak.

## 5. Tavsiyalar (har til uchun bittadan)

| Til | Lug'at (so'zlar) | Keyingi so'z (n-gram) | Qo'pol so'zlar | Sabab |
|---|---|---|---|---|
| **Rus** | **wordfreq large_ru**, eng ko'p 80 000 so'z | **OpenSubtitles ru** (bir necha mln gap tanlanadi) + **Tatoeba rus** | asyncee o'zak-regex (MIT) + denexapp (MIT), LDNOOBW bilan solishtiriladi | wordfreq — suhbat (subtitr, Twitter) va adabiy matn aralashmasi, ё shakllari bor, GPL bilan mos. N-gram uchun suhbat uslubi muhim — eng yaxshisi subtitr. |
| **Ingliz** | **wordfreq large_en**, 80 000 so'z | **OpenSubtitles en** (tanlanma) + **Tatoeba eng** | **LDNOOBW en** + AOSP `possibly_offensive` | wordfreq'da qisqartmalar butun (don't, I'm) va chat so'zlari bor; FrequencyWords ularni bo'lib yuboradi. |
| **O'zbek kirill** | **Mavjud lotin lug'atimizni kirillga o'girish** (chastotalar ko'chadi) + `uz_UZ_Cyrl.dic` bilan tekshirish/to'ldirish | **Mavjud uz n-gramlarni kirillga o'girish** + **Leipzig uzb_community_2017** (haqiqiy kirill matn, lotin/rus qatorlari olib tashlanadi) | Mavjud ro'yxatimiz kirillga o'girilib xeshlanadi | Ochiq kirill chastota manbasi yo'q. O'girishning qiyin joylari: e→е/э, ye→е, ts→тс/ц, y+unli→й/ё/ю/я, s'h→сҳ, ʼ→ъ, rus so'zlari (ь, щ, ц) — istisnolar ro'yxati va hunspell tekshiruvi bilan hal qilinadi. |

**Zaxira variant** (OpenSubtitles qabul qilinmasa): ru/en n-gram — Tatoeba + Leipzig web; en uchun yana AOSP bigramlari
(Apache-2.0, 482k). Sifat biroz past (rasmiy uslub, 2014), lekin litsenziya to'liq toza.

## 5a. Natija: o'zbek kirill (3-bosqich)
- Korpus: 663 119 gapdan 621 720 o'zbekcha bo'lak (rus/lotin bo'laklar tashlandi), 159 606 so'z shakli.
- Lug'at: 129 914 so'z (93 620 hunspell o'zagi + korpus shakllari), `uzc_words.txt` 3,0 MB.
- Lotin ko'rinishi bir xil shakllar guruhlanadi: lotin chastotasini faqat korpusda eng ko'p uchragani oladi; xato yozilishlar
  (мэн, кэлди, леькин, йордам — 217 ta) tashlandi. Qisqartmalar korpusdagidek (АҚШ, БМТ). 24 harfdan uzun so'zlar yo'q.
- N-gram: 30 000 kontekst (lotin iboralaridan 40 787 juftlik qo'shildi, ×3 og'irlik — korpus asosan "Озодлик" yangiliklari).
- Qo'pol so'zlar: 80 qoida (lotin ro'yxatidan barcha kirill variantlari); lug'atdan 9 so'z bloklanadi.

## 5b. Natija: rus va ingliz (4-bosqich)
- Lug'at: wordfreq large, ru 80 000 / en 79 706 so'z. ru: ё/е juftlari birlashtirilgan, ko'rinishda ё (все/всё kabi
  ma'nosi farq qiladiganlar — е). en: 294 ta internet xatosi (teh, dont, becuase…) olib tashlandi — aks holda tuzatilmasdi.
- N-gram: OpenSubtitles fayl boshidagi 40 MB (ru 3,0 mln, en 4,2 mln gap) + Tatoeba ×3 (ru 1,23 mln, en 2,04 mln;
  "Tom"/"Mary" zanjirdan chiqarilgan) + suhbat iboralari ×3000; har til 30 000 kontekst.
- Qo'pol so'zlar: ru 158 qoida (LDNOOBW + o'zaklar; "хрен", "голый" kabi so'kinish bo'lmaganlari ruxsat), en 2 139 qoida
  (LDNOOBW + qo'shimchali shakllar; "spicy", "butter", tibbiy atamalar ruxsat).

## 6. Hajm taxmini (APK ≤ 15 MB)
| | So'zlar | N-gram | APK'da (siqilgan) |
|---|---|---|---|
| uz lotin (hozir) | 124k — 1,5 MB | 0,77 MB | ~1 MB |
| uz kirill | ~124k — ~1,8 MB | ~1 MB | ~1,2 MB |
| ru | 80k — ~1,3 MB | ~2 MB (kesilgan) | ~1,5 MB |
| en | 80k — ~0,9 MB | ~2 MB (kesilgan) | ~1,2 MB |
| **Jami assets** | | | **~5 MB** (hozirgi APK 1,9 MB → ~6–7 MB) |

## 7. Ilovada ko'rsatiladigan atributsiya
wordfreq (Robyn Speer, CC BY-SA 4.0; SUBTLEX mualliflari, OpenSubtitles) · OPUS OpenSubtitles (opensubtitles.org,
Lison & Tiedemann 2016) · Tatoeba (CC BY 2.0 FR) · Leipzig Corpora Collection (Goldhahn, Eckart, Quasthoff 2012) ·
LDNOOBW (CC BY 4.0) · russian-bad-words, obscene-words-filter (MIT) · uz-hunspell (GPL-3.0) · mavjud uz manbalari.
Hosila ma'lumot fayllari (lug'at, n-gram) **CC BY-SA 4.0** sifatida belgilanadi.

## 8. Emoji kalit so'zlari (1.4.0, F2)
- Manba: Unicode CLDR `common/annotations/{uz,ru,en}.xml`, teg `release-48` (faqat `annotations`, `annotationsDerived` emas) —
  **Unicode License v3** (© Unicode, Inc.; atributsiya: `SetupActivity` "Manbalar"). SHA-256 lar `tools/build_emoji_kw.py`
  (`SOURCES`) da; kesh `tools/.cache/cldr/`. Qo'shimcha: `tools/emoji_kw_extra_{uz,ru,en}.txt` — qo'lda tuzilgan suhbat
  so'zlari va tuzatishlar (uz 249 qator, ru 50, en 47), loyiha litsenziyasi. Qator turlari: `kalit e1 e2` — e1, e2 birinchi;
  `kalit -` — kalit o'chadi; `kalit -e1` — emoji olib tashlanadi (linguist tekshiruvi, 2026-10-26: 38 kalit o'chirildi —
  umumiy so'zlar `kör top er tan oçiq` va CLDR imlo xatolari `q'işt noutbook kxanda`; 39 tasining birinchi emojisi tuzatildi).
- Qurish: `python3 tools/build_emoji_kw.py --fetch app/src/main/assets/emoji.txt app/src/main/assets/` (yoki birinchi argument —
  CLDR papkasi). Qoidalar: faqat `emoji.txt` dagi emojilar; o'zbekcha eski lotin → yangi alifbo (`build_dict.py` funksiyalari);
  ko'p so'zli kalit so'zlarga bo'linadi, lekin faqat ibora ichida uchragan so'z tashlanadi; < 2 harf/raqamli, > 20 emojiga
  tegishli, stop-ro'yxat va blocklist xeshiga tushgan kalitlar — yo'q; lug'atning eng chastotali 300 so'zi — faqat qo'lda
  ro'yxatdan, 300–3000 o'rindagilar — CLDR'dan faqat so'z emojining o'z nomi (tts) bo'lsa (`olov` 🔥, `baliq` 🐟); 🖕 — taklif
  qilinmaydi. Tartib: qo'lda → tts nomi → tts nomidagi so'z → yolg'iz kalit → `emoji.txt`.
- Hajm (2026-10-26): uz 2139 kalit / 37 KB, ru 3387 / 84 KB, en 2586 / 46 KB (cheklov — har biri ≤ 150 KB).
- Sifat o'lchovi (`EmojiKeywordsTest`): uz top-3000 so'zdan emoji olganlar 450 (15%) → 178 (5,9%; chegara 6%); top-1000 so'zni
  yozish paytida emoji chiqib-yo'qolishi 183 → 4 (chegara 20) — `Predictor.emojiFor` yozilayotgan so'zga faqat kalit ≥ 4 harf va
  lug'atdagi davomlari ≥ 2 baravar kam bo'lsa emoji beradi; qisqa so'zlar (`it`, `oh`) — bo'sh joydan keyin.

## 8c. Emoji qidiruvi jadvali (1.6.0 F3)
- `assets/emoji_search_{uz,ru,en}.txt` — `tools/build_emoji_search.py <cldr_dir | -> app/src/main/assets/emoji.txt app/src/main/assets/`.
  Takliflar jadvalidan (§8) farqi: lug'at chastotasi cheklovi (top-300/3000) qo'llanmaydi — qidiruvda foydalanuvchi o'zi so'raydi;
  har kalitga ≤ 6 emoji. Saqlanadi: stop-ro'yxat (CLDR kalitlari uchun), `emoji_kw_extra_*` dagi o'chirishlar (`kör`, `ölim`, `man` …),
  blocklist xeshi, 🖕 yo'q. Qo'shimcha: `tools/emoji_search_extra_{uz,ru,en}.txt` — qo'lda tuzilgan kundalik so'zlar (uz 255, ru 150,
  en 154 qator; loyiha litsenziyasi), birinchi turadi.
- Qurilgan (2026-10-26): `python -I tools/build_emoji_search.py tools/.cache/cldr app/src/main/assets/emoji.txt app/src/main/assets/`
  — CLDR release-48 bir marta yuklab olindi (SHA-256 `SOURCES` bilan mos), kesh `tools/.cache/cldr/` da (gitga kirmaydi).
  Shu kesh bilan `build_emoji_kw.py` qayta ishga tushirilganda `emoji_kw_*` bayt-bayt o'zgarmadi (takrorlanuvchanlik tasdiqlandi).
  `-` rejimi (kesh yo'q) — asos `emoji_kw_*` (zaxira yo'l).
- `emoji_search_extra_uz.txt` oxirida CLDR filtrisiz qaytargan noo'rin mosliklar olib tashlangan (linguist ROADMAP ro'yxati):
  `noqulay`/`xavotirda` 🫦, `baxtsiz` 🐈‍⬛, `zerikarli` 🪴, `hmm` 😥, `xotin` 👩‍⚖️ 👩‍🍳, `din` ⛪, `gol` 🥍.
- Hajm: uz 2460 kalit / 45 KB, ru 3803 / 95 KB, en 3409 / 63 KB; APK'da siqilgan +88.5 KB. Litsenziya — §8 va §9 bilan bir xil.

## 8a. Harf modeli — ehtimoliy tegish (1.5.0, F2)
- Manba: **faqat bizning lug'atlar** (`{uz,uzc,ru,en}_words.txt`, og'irlik = korpus chastotasi, 0 → 1) — yangi yuklash yo'q,
  litsenziya lug'atnikidan o'zgarmaydi (uz — GPL-3.0 hunspell + korpus; hosila fayllar CC BY-SA 4.0, §7). Fayl sarlavhasida
  manba lug'atning SHA-256 si. Foydalanuvchi matni ishlatilmaydi.
- uz: har so'z teng yarim og'irlik bilan ikki ko'rinishda — yangi alifbo (`töğri`) va yozilish odati (`to'g'ri`): `sh/ch/o'/g'` yozuvchi
  uchun `s` dan keyin `h` ehtimoli nol bo'lmasin.
- Qurish: `python3 tools/build_letter_lm.py all` (~30 s). Uni/bi/trigram to'liq; 3–4 harfli kontekstlar — og'irlik × KL / bayt bo'yicha
  80 KB gacha. Hajm (2026-10-26): har til ≈ 80 KB (uz 2295 kontekst, uzc 2104, ru 1826, en 2695), APK ichida ≈ 39 KB (siqilgan).

## 8c. Noto'g'ri joylashuv so'zlari (1.6.0, F2)
- `swap_{uz,uzc,ru,en}.txt` — `tools/build_swap_words.py app/src/main/assets/`: **faqat bizning lug'atlar** (`<til>_words.txt`)
  dan chastota bo'yicha top 15 000 (uz — 22 000: agglyutinativ, qamrov o'lchovi [[TESTING]]), ≥ 3 harf, faqat harf va apostrof;
  shu tilning qo'pol so'zlar xeshiga tushganlari chiqariladi (ru 14, en 52, uz/uzc 0). Litsenziya lug'atlarnikidan o'zgarmaydi
  (D-024; uz — GPL-3.0 hunspell + korpus, hosila CC BY-SA 4.0, §7). Sarlavhada manba lug'atning SHA-256 si; deterministik.
- Hajm: uz 124, uzc 119, ru 109, en 80 KB; APK ichida siqilgan ≈ 211 KB. Ilovada so'zlar emas, 64-bit xeshlar (`long[]`).

## 8b. N-gram formati 1.5.0 (`=N`, 16 davom, baholash uchun ajratilgan gaplar)
- Har kontekst qatorida `=N` — kontekstning jami soni (saqlanmagan, bir martalik davomlar ham): stupid backoff maxraji
  (`ContextRanker`). Eng chastotali 5000 kontekstda 16 tagacha davom, qolganlarida 8 (`DENSE_CONTEXTS`, `TOP_NEXT_DENSE`).
  Kontekstlar tanlovi (`MAX_CONTEXTS` = 30 000, uzc/ru/en) 1.4.0 dagidek — birinchi 8 davom yig'indisi bo'yicha.
- Orqaga moslik: 1.4.0 ilovasi `:` siz tokenni o'tkazib yuboradi; yangi `NgramModel` `=N` siz faylda jami = yig'indi.
  `lang_uzc.py` lotin `uz_ngrams.txt` ni o'qiyotganda `=N` ni o'tkazib yuboradi.
- Baholash uchun ajratilgan (n-gramga KIRMAYDI, so'z sanog'iga kiradi — lug'at o'zgarmaydi): Leipzig gap raqami `% 25 == 0`
  (uzc, ~4%, 26 081 gap), Tatoeba gap raqami `% 50 == 0` (ru/en, 2%). uz lotin Leipzig'dan qurilmaydi — butun Leipzig "ko'rilmagan".
  `YA_HOLDOUT=0` — ajratmasdan; `YA_NGRAM_OLD=1` — 1.4.0 formati (8 davom, `=N` siz): ikkalasi bilan 4 til fayli 1.4.0 dagisi
  bilan **bayt-bayt bir xil** chiqdi (generatorlar deterministik). Baholash — `tests/PredictEval.java`, natijalar — [[TESTING]].
- Hajm: uz 766 → 914 KB (+19%), uzc 3 162 → 3 836 KB (+21%), ru 3 417 → 4 098 KB (+20%), en 2 133 → 2 628 KB (+23%) —
  chegara +35%. Xotira (JVM) kamaydi: davom so'zlari yuklashda bitta `String` nusxasiga keltiriladi (`NgramModel.load`).
- Qayta qurish: `python3 tools/build_lang.py uz` (uz uchun n-gram hunspell'siz ham: `build_ngrams.py` alohida), keyin `uzc`
  (lotin `uz_ngrams.txt` dan foydalanadi), `ru`, `en`. Lug'at va blocklist fayllari o'zgarmadi (tekshirildi).

## 8c. Qo'shimchalar zanjiri — `uz_suffixes.txt` (1.6.0, F1)
- Manba: **faqat bizning lug'at** (`uz_words.txt`) — yangi yuklash yo'q, litsenziya lug'atnikidan (D-024; R-4 GPL masalasi
  o'zgarmaydi). Jadvalda **so'z yo'q** — faqat qo'shimcha ketma-ketliklari (`larimizda`, `ayotgan`) va ularning sanog'i.
  Sarlavhada manba lug'atning SHA-256 si (`SuffixesTest` uni hozirgi `uz_words.txt` bilan solishtiradi).
- Usul: lug'atdagi har so'z (f ≥ 1) uchun eng uzun o'zak (ot — f ≥ `TABLE_STEM_FREQ` = 20, k→g/q→ğ bilan; fe'l — `o'zak+moq`
  lug'atda) va qolgan qism `UzMorph` qo'shimchalariga bo'linsa (uzun qism birinchi, ≤ 5 ta, unli/undosh mosligi) — zanjir
  sanog'iga so'z chastotasi qo'shiladi; sanoq ≥ 3, top 3000. Qo'shimcha ro'yxatlari `UzMorph.java` dan regex bilan o'qiladi
  (Python'da takrorlanmaydi); `SuffixesTest` har zanjirni Java qoidalari bilan qayta tekshiradi.
- Hajm (2026-10-26): 933 zanjir (306 ot, 627 fe'l), 19 KB (chegara 40 KB); APK +11 KB (klass bilan). Xotira ~156 KB.
- Qayta qurish: `python3 tools/build_suffixes.py app/src/main/assets/uz_words.txt app/src/main/assets/uz_suffixes.txt`
  (`build_all.sh` oxirida). uzc (Ўзбекча) — keyin (ROADMAP "uzc qo'shimchalari").

## 9. Unicode License V3 (CLDR emoji nomlari va `emoji.txt` — to'liq matn, litsenziya talabi)
```
UNICODE LICENSE V3

COPYRIGHT AND PERMISSION NOTICE

Copyright © 2004-2025 Unicode, Inc.

NOTICE TO USER: Carefully read the following legal agreement. BY
DOWNLOADING, INSTALLING, COPYING OR OTHERWISE USING DATA FILES, AND/OR
SOFTWARE, YOU UNEQUIVOCALLY ACCEPT, AND AGREE TO BE BOUND BY, ALL OF THE
TERMS AND CONDITIONS OF THIS AGREEMENT. IF YOU DO NOT AGREE, DO NOT
DOWNLOAD, INSTALL, COPY, DISTRIBUTE OR USE THE DATA FILES OR SOFTWARE.

Permission is hereby granted, free of charge, to any person obtaining a
copy of data files and any associated documentation (the "Data Files") or
software and any associated documentation (the "Software") to deal in the
Data Files or Software without restriction, including without limitation
the rights to use, copy, modify, merge, publish, distribute, and/or sell
copies of the Data Files or Software, and to permit persons to whom the
Data Files or Software are furnished to do so, provided that either (a)
this copyright and permission notice appear with all copies of the Data
Files or Software, or (b) this copyright and permission notice appear in
associated Documentation.

THE DATA FILES AND SOFTWARE ARE PROVIDED "AS IS", WITHOUT WARRANTY OF ANY
KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF
MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT OF
THIRD PARTY RIGHTS.

IN NO EVENT SHALL THE COPYRIGHT HOLDER OR HOLDERS INCLUDED IN THIS NOTICE
BE LIABLE FOR ANY CLAIM, OR ANY SPECIAL INDIRECT OR CONSEQUENTIAL DAMAGES,
OR ANY DAMAGES WHATSOEVER RESULTING FROM LOSS OF USE, DATA OR PROFITS,
WHETHER IN AN ACTION OF CONTRACT, NEGLIGENCE OR OTHER TORTIOUS ACTION,
ARISING OUT OF OR IN CONNECTION WITH THE USE OR PERFORMANCE OF THE DATA
FILES OR SOFTWARE.

Except as contained in this notice, the name of a copyright holder shall
not be used in advertising or otherwise to promote the sale, use or other
dealings in these Data Files or Software without prior written
authorization of the copyright holder.

SPDX-License-Identifier: Unicode-3.0
```
Manba: https://github.com/unicode-org/cldr/blob/release-48/LICENSE
