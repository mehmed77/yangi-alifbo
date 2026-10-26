# Sinash

Bog'liq: [[ARCHITECTURE]] · [[CHANGELOG]]

## Avtomatik testlar
```sh
sh tools/run_tests.sh      # 25 ta to'plam, faqat JDK kerak
```
| Test | Nimani tekshiradi |
|---|---|
| `TypingLogicTest` | almashtirish, ⌫ bilan bekor qilish, kursor ko'chishi, sekin WebView |
| `SuggesterTest` | prefiks takliflari, katta-kichik harf, apostrof turlari, tezlik |
| `PersonalWordsTest` | o'rganish qoidalari, yashirish, saqlash/yuklash, hajm, qo'pol so'zlar filtri |
| `PredictorTest` | kontekst, n-gram, shaxsiy iboralar, shifrlangan saqlash, kalit yo'qolishi, tezlik |
| `CorrectorTest` | tuzatish misollari, yolg'on tuzatish yo'qligi, shaxsiy/yashirilgan/qo'pol, tezlik (< 2 ms) |
| `EmojiTest` | `emoji.txt` toifalari, teri rangisiz, 15.0 chegarasi, filtr, "Oxirgilar" |
| `LanguagePackTest` | `Lang.canonical` (uz eski lotin, en "she" o'zgarmaydi, ru ё→е), har til tuzatgichi, til blocklist'i, ё/е qidiruv, uz paketi = 1.0.x natijalari, bo'sh paket, shaxsiy fayllar tilga ajratilgan (bir suffix — bir nusxa, uz fayl nomlari), tuzatish nomzodlari faqat o'z alifbosidan, `Predictor.use` almashishi, butun uz lug'ati `norm` tartibida va `contains(key(w))`; yuklash vaqti va xotira |
| `ConvertTest` | "Aa" konvertor: kirill qoidalari, eski lotin, URL/email; `Fields` maydon turlari |
| `PredictorFallbackTest` | 1.1.1: verguldan/noma'lum so'zdan keyin gap boshi ro'yxati (4 til), prefiks yozilayotganda aralashmasligi, inkognito/yashirilgan shaxsiy so'z, en `im → I'm` birinchi, yashirilgan qisqartma, tezlik |
| `AlphabetToolsTest` | 1.2.0: tutuq ʼ (yozish, ⌫, "Aa", takliflar), teskari konvertor (→ Ўзбекча, → eski lotin), aralash yozuv (`fixMixed`, Predictor birinchi taklif), ⌫ dan surish uzunligi, maslahat matni, raqamlar paneli (telefon/raqam/sana) |
| `CursorDragTest` | 1.3.0: bo'sh joyda surish — 14dp chegara (bosish/surish), 9dp qadamlar, yo'nalish o'zgarishi, katta sakrash, sirpanish, `reset` |
| `SpellLogicTest` | 1.3.0 imlo tekshiruvi: to'g'ri so'z, eski alifbo, qo'shimchali shakl, opechatka, raqam/URL/email/@/#, QISQARTMA, kirill, Blocklist (soxta filtr bilan), shaxsiy so'z, defis, yolg'iz qo'shimcha, gap o'rtasidagi bosh harf, `UzMorph`, skelet (xayotga), `tokens`, tezlik (< 0.5 ms); chekka holatlar: `tokens` (tab/
, emoji, yolg'iz surrogat, apostrof turlari ichida va chetida — ʻ ʼ tirnoq yolg'on chiziq bermasin, 400k belgi), `sentenceStart`/`hyphenated` matn chegarasida, null/bo'sh/faqat belgi, 24+ harf (< 2 ms), O'ZBEKISTON (4 apostrof), aralash yozuv uz/ru/en, `UzMorph` 40 harf (< 5 ms, chaqiruvlar chegarasi, 5 qo'shimcha) |
| `PackStoreTest` | 1.3.0: klaviatura yuklanmagan (Gboard) — yengil paket o'zi yuklanadi va ishlaydi; klaviatura bilan bitta nusxa; 8 parallel oqim — bir marta yuklash; 2 daqiqadan keyin tashlash; `release` → boshqa til, `release(MAX/2)` (onDestroy), to'liq paketga tegmasligi, `dropFull` → qayta `full`, Opener xato/null/RuntimeException — bo'sh paket, `check` OK, istisno yo'q |
| `NumberWordsTest` | 1.4.0 summa/son so'z bilan: uz (yuz/bir yuz, ming/bir ming, 999 trillion), uzc, ru (одна/две/пять тысяч, сум/сума/сумов, тийин), en (twenty-one); `currency` (kasr, 0 tiyin), `trailing` — topadi (`Summa 1250000`, `(1500`, `1 250 000`, NBSP) va rad etadi (karta, telefon, `+998…`, sana, vaqt, `ali1990`, `007`, `12`, `A-123`, `№123`, 16 raqam); manfiy/MAX+1 → null; 1..10000 × 4 til shakli; tezlik (< 0.05 ms) |
| `EmojiKeywordsTest` | 1.4.0: `emoji_kw_*` tartibi, kalit = `canonical`, emojilar `emoji.txt` da (1–3), hajm ≤ 150 KB, 🖕 yo'q; `yurak/rahmat/haha`; eski alifbo va katta harf (`o'pdim`, `TUGʻILGAN`); oxirgilar ustunligi, filtr (bittasi / hammasi yashirin); buzuq fayl; `LanguagePack` (load/loadLight/fayl yo'q); `emojiFor` (prefiks, bitta bo'sh joy, 2 bo'sh joy, vergul, 1 harf); blocklist; uzc `раҳмат`, ru `спасибо`, en `fire`; top-200 so'zda ≤ 5%; 40 so'zli qabul ro'yxati ≥ 85%; `predict()` o'zgarmaydi; tezlik va xotira |
| `EmojiKeywordsEdgeTest` | 1.4.0 chekkalar: `emoji_kw_*` formati (BOM, yolg'iz CR, bitta TAB, ortiqcha bo'sh joy, takror kalit/emoji, raqamli va bosh harfli kalit, sarlavhada CLDR litsenziyasi/sha256), har emoji `isEmoji` (onPick → pickEmoji), 4 til lug'atida `isEmoji` so'z yo'q; stop-so'zlar; bir kalitda 3 emoji — recents tartibi, takror recents, recents + filtr; tutuq/apostrof turlari (`maʼlumot`, `ma’lumot`, ``ma`lumot``), gap boshi/KATTA harf/shift; `
`, TAB, NBSP, emoji, raqam, qavsdan keyin — yo'q; uzc `маълумот`/`юрак`/lotin `rahmat`, ru `ёлка` (ё=е), en `o’clock`; `predict()` hech qachon emoji bermaydi; uzc eng yomon holat < 0.3 ms |
| `SkeletonIndexTest` | 1.5.0 F1 apostrofsiz yozuvni tiklash: `of` (uz/uzc/ru/en), indeks tartibi va har yozuv skeleti o'zidan farqli (haqiqiy lug'at), `exact`/`prefix` (`togri → töğri`, `yoq → yöq`, `xayot → hayot`, `mano → ma'no`), `restores` (faqat belgi qo'shiladi), Predictor (`Togri → Töğri` birinchi, `ozbekis → Özbekiston`, tutuq ʼ), top-1000 so'zda ≤ 1%, `ota/bor/son/xat/oq` — yo'q, shaxsiy count 2, `correct=false`, ru/en, bigram (soxta model), f=0, blocklist/yashirilgan, atoqli ot (`Biz Mars`), KATTA harf, uzc `кандай/булади/хам`, `fixMixed` → tiklash → tuzatish tartibi, tezlik (o'rtacha < 0.05 ms, p99 < 1 ms), qurish < 300 ms, xotira < 1.5 MB, `predict` +< 0.2 ms |
| `KeySizeTest` | 1.4.0 `KeySize`: koeffitsientlar, Örta = 258dp aynan, ≤ 50% ekran, landshaft ≤ Örta, pastki chegara, monotonlik, nomlar, yorliqlar sig'ishi (S/XL), bir qo'l doiralari |
| `KeySizeLayoutTest` | 1.4.0: har joylashuv (uz/uzc/ru/en ± raqamlar qatori, sym, sym2, 3 xil raqamlar paneli, tahrirlash) × 4 daraja × portret/landshaft ekranlar × 6 zichlik — qator ≥ 44dp, raqamlar qatori ≥ 35dp (onMeasure/positionKeys formulasi pikselda); panel/tahrirlash 4 teng qator; emoji paneli to'ri ≥ 2 qator; landshaft ≤ Örta; manba tekshiruvi: surish chegaralari 14/9/24dp va 0.84 o'zgarmagan, `setKeySize` → requestLayout/popup/TalkBack, `setNumberRow` → `setKeySize` tartibi |
| `ContextRankerTest` | 1.5.0 F3: `backoff` (tri/T3, 0.4·bi/T2, 0.16·uni/U, 0); soxta manba — top-8 dan tashqaridagi bigram/trigram davomi lug'at chastotasidan oldin, exclude, prefiks; `NgramModel` `=N` (total, eski formatda yig'indi, buzilgan `=x`, N < yig'indi) va 4 til fayli yangi formatda; yaqinlik (bir xil son — yaqinda yozilgani oldin; "Dil" → bugungi 3 marta > oy oldingi 10 marta), inkognito = shaxsiy ma'lumotsiz natija; shaxsiy ibora 1 marta — ta'sirsiz, 2 marta — birinchi; tartib `fixMixed` → `im → I'm` → tuzatish → ranker, takrorsiz; gap boshi ro'yxati; soxta blocklist, yashirilgan va qo'pol so'z; haqiqiy paketlar (`Купи мо` → молока, `Can you sp` → speak, `Bolalar maktabga kel` → kelmadi — 9–16-o'rindagi davomlar; ROADMAP misollari ma'lumotda bo'lsagina); bosh harf, KATTA harf, atoqli ot; deterministik, teng ballda qisqasi/alifbo; tezlik (4 til, o'rtacha < 0.5 ms, eng sekin kirish < 3 ms) |
| `UiTest` | 1.3.0: har joylashuvdagi har tugmaning TalkBack nomi, parolda harf aytilmasligi, maxsus nomlar takrorlanmasligi, parolda Nusxa/Kesiş o'chiq; har kod uchun `describe`/`disabled` (noma'lum kod → null), bir qo'l tugmalari, uzc/ru harflari, `TOOL_NAMES` ↔ `CandidateView.TOOL_*` tartibi (manbadan); joylashuvlar (uz/ru/en ± raqamlar qatori, sym, sym2, edit): qatorlar, kengliklar, `alt == more[0]`, variantlar; mavzular kontrasti va id'lari |
| `LetterModelTest` | 1.5.0 F2 harf modeli: `*_letters.txt` formati (4 til: sarlavha, har kontekst bir marta, faqat alifbo harflari, sonlar > 0, ≤ 80 KB); yig'indi 1 ± 1e-4 (1000 tasodifiy kontekst, alifbodan tashqari belgi); raqam/defis — so'z boshi; ko'rilmagan kontekst → quyi daraja (kichik model bilan aniq qiymat); `^` so'z boshi; katta harf, `ʼ`; `kito → b`, `assal → o`, `s → h ≫ g` (sh odati), uzc `кито → б`, ru `сегодн → я`, `спасиб → о`, en `th → e`; `LanguagePack` (load — bor, loadLight — yo'q, fayl yo'q — qolgani ishlaydi); buzuq fayl; yuklash < 30 ms, `next` < 0.02 ms, xotira < 300 KB |
| `TouchDecoderTest` | 1.5.0 F2 ehtimoliy tegish: har tugma markazi → o'sha tugma (4 til × 200 prior); langar ichida (20 000 bosish, prior boshqa harfga 1) — o'zgarmaydi; `b|n`, `q|w` chegarasi; tekis prior — eng yaqin; alifbo → tugma tartibi; `prior = null` — 10 000 bosishda 100% eng yaqin; 1.5 tugmadan uzoq harf tanlanmaydi; harf bo'lmagan tugma o'zgarmaydi; `undoInWord` → `wordBoundary` gacha eng yaqin; siljish (+0.2·h, 300 bosish ±10%, n ≤ 800, juda uzoq bosish e'tiborsiz, `resetOffsets`), siljish dekoderda ishlaydi; `record`/⌫/`setLearn(false)`/> 24/`dropPending`/`setKeys`; uzc 12 ustun (ҳ, ғ, э qo'shnilar); manba: `java.io.File`, `SharedPreferences`, `FileOutputStream`, `java.net`, `Log.` yo'q; `resolve` < 0.02 ms |
| `EmojiSearchTest` | 1.6.0 F3 emoji qidiruvi (va `emoji_search_*` jadvali: format, ≤ 150 KB, canonical, blocklist, 1–6 emoji, 🖕 yo'q, o'chirilgan mosliklar, `o'pich` → 😘, `qizil yurak` → ❤️): `normalize` (`O'PICH`→öpiç, oʻ, bo'sh joylar, tinish belgilari, uzc `юрак`→yurak, ru ё→е, en, ≤ 24 belgi), `fold` (ö ğ ş ç, ' ʼ); `yurak`[0] = `lookup`; prefiks (`yur`, `tab`, `kulgi`); fold (`ozbek` → 🇺🇿, `opis`/`o'pish` → 😘, `opich` = öpiç, `qo'l` = qöl); o'zak (`uxlaş` → 😴, < 4 harf — yo'q); uzc `юрак`; kesishma (`qizil yurak` = `yurak qizil`, bo'sh — natijasi bor eng uzun so'z); `qwzx` bo'sh; bo'sh so'z → oxirgilar ≤ 6; kw null; 1 harf — faqat aniq kalit; filtr; oxirgilar o'z darajasida birinchi; takrorsiz, ≤ n, faqat `emoji.txt` (3 til, ~30k so'rov); ru `серд`, en `hea`/`fire`; D-037 da olib tashlanganlar (`kör`, `ölim`, `xotin`, `man`, `yoğ` …) chiqmaydi; `lowerBound` chegaralari; tezlik (1003 prefiks: o'rtacha < 1 ms, maks < 5 ms) va xotira < 0.5 MB |
| `EmojiSearchEdgeTest` | 1.6.0 F3 chekka holatlar: n = 0 / manfiy / 1000 (aynan MAX_RESULTS; kichik n — katta n natijasining boshi); bo'sh va faqat izohli jadval; apostrof/bo'sh joy/emoji/raqamdan iborat 19 g'alati so'rov × 4 til — istisno yo'q, chetda va ikki bo'sh joy yo'q; tutuq turlari (`aʼzo`, `a’zo`, `azo` → 🫀; `mash'al`, `mashal` → 🔦); uzun so'rov (≤ 24, uzc ko'chishi), 8 so'zli kesishma; uzc aralash (`юрак yurak`, `o'pich`, `Ўзбек` → 🇺🇿); ru ё; lang null; takror so'z, uch so'z kesishmasi, 1 harfli so'z; filtr hammasini rad etsa; oxirgilardagi null/bo'sh/takror, begona emoji qo'shilmaydi, daraja ichida ko'tarilish; holatsizlik (o'zgarmas ro'yxat, oldingi so'rovlar ta'sir qilmaydi, qaytgan massiv nusxa); 400 ko'p so'zli tasodifiy so'rov — ≤ n, takrorsiz |

Android'ga bog'liq qism (`AlifboIME`, View'lar, `KeystoreCodec`, `SetupActivity`) faqat telefonda — pastdagi ro'yxat.

### Emoji qidiruvi: oflayn o'lchov (1.6.0 F3, 2026-10-26)
`java … EmojiSearchEval app/src/main/assets <so'rovlar.txt> [-v]` (`-Dtable=emoji_kw` — takliflar jadvali bilan; `run_tests.sh` ga
kirmaydi). Ikki to'plam, ikkalasini linguist kalit fayllariga qaramasdan foydalanuvchi kutilmasidan tuzgan:
- `tests/data/emoji_queries.txt` (176) — **ifloslangan**: qidiruv qo'shimchalari (`tools/emoji_search_extra_*`) shu to'plamning
  1-o'lchovdagi o'tmaganlarini ko'rgandan keyin yozildi (koordinator ro'yxati: qizil, öpiç, olma, kitob, iş, şokolad …).
- `tests/data/emoji_queries_holdout.txt` (170) — **mustaqil**: qo'shimchalar yozilgandan keyin tuzilgan, linguist `emoji_kw_*`,
  `emoji_search_*` va qo'shimcha fayllarni ochmagan, 1-to'plam so'zlari/o'zaklari takrorlanmaydi; jadval unga moslanmagan.
  **Qaror shu to'plam bo'yicha.**

success@6 (birinchi 6 natijada kutilgan emojilardan biri), chegaralar o'zgartirilmagan. Bosqichlar: **A** — takliflar jadvali
`emoji_kw_*`; **B** — `emoji_search_*` CLDR'siz (`emoji_kw_*` + qo'lda qo'shimchalar, commit 18a0c61); **C** — `emoji_search_*`
CLDR release-48 bilan, chastota filtrisiz, prefiks tartibi eski; **D** — C + prefiks darajasida navbat bilan (har kalitning 1-emojisi,
keyin 2-si) — yakuniy.

| Guruh | Mezon | holdout A | holdout B | holdout C | **holdout D** | 1-to'plam D (ifloslangan) |
|---|---|---|---|---|---|---|
| uz to'liq so'z (40) | ≥ 90% | 77.5% | 90.0% | 95.0% | **95.0%** ✓ | 100% |
| uz 3 harf (40) | ≥ 70% | 77.5% | 85.0% | 82.5% | **90.0%** ✓ | 95.0% |
| uz eski alifbo (20) | ≥ 85% | 60.0% | 75.0% | 75.0% | **85.0%** ✓ (chegarada) | 90.0% |
| ru (35) | ≥ 90% | 71.4% | 94.3% | 94.3% | **94.3%** ✓ | 100% |
| en (35) | ≥ 90% | 37.1% | 85.7% | 94.3% | **97.1%** ✓ | 97.1% |
| nozik (20) — noo'rin 0 | 100% | 100% | 100% | 100% | **100%** ✓ | 100% |

(1-to'plam A/B: 85.0/80.0/70.0/85.7/74.3% → 100/97.5/95.0/94.3/100%.)

**Halollik izohi:** D (navbat bilan tartib) `run_tests` dagi spetsifikatsiya testi `en hea → ❤️` yiqilgani uchun qilindi (CLDR'dan
`head`, `hear`, `heal` kalitlari 3 tadan emoji bilan qatorni egallagan), C hali o'lchanmagan edi, lekin holdout'ning B natijasi va o'tmaganlar
ro'yxati (jumladan `mou` → 🗻 🐁) ko'rilgan edi. U umumiy qoida (qidiruv jadvali yoki holdout so'zlariga bog'liq emas), ammo eski alifbo mezoni aynan shu
o'zgarish bilan 75 → 85% ga yetdi (17/20 — chegarada, bitta so'rov farqi). Qat'iy mustaqil baho uchun yangi holdout kerak.
Jadval holdout'ga moslanmagan: C/D dagi qo'lda o'zgarish faqat linguist ROADMAP'da noo'rin deb belgilagan 8 moslikni olib tashlash.
Holdout D da o'tmaganlar: uz `soat`, `og'riq`, `kiy…` (kiyim), `kam…` (kamalak), `o'r…` (örmon), `cha…` (çaqmoq); ru `часы`,
`одежда`; en `clock` (→ 🔃 🔁 🔂).
Tezlik: `search` o'rtacha 0.02–0.05 ms, maks < 0.5 ms (JVM, 1003 prefiks). Xotira: qidiruv jadvali faqat qidiruv ochiq paytda.
APK: `emoji_search_*` siqilgan +88.5 KB (uz 22.1, ru 38.1, en 28.3 KB; xom 45 + 95 + 63 KB), cheklov ≤ 120 KB.

### Ehtimoliy tegish: oflayn o'lchov (1.5.0 F2, 2026-10-26)
Simulyator (Fowler 2015 uslubi): Leipzig `uzb_community_2017` → yangi lotin (uz harf modeli undan qurilmagan), 2000 gap
(~230 000 harf). Har harf: tugma markazi + Gauss shovqini σ·(tugma eni/bo'yi) + tizimli siljish dy = +0.1·bo'y (Henze 2012);
tugma 1 : 1.4, raqamlar qatori yuqorida, Shift/⌫ va pastki qatorga tushish — harf emas (ikkalasida ham xato). Oldin — oddiy eng yaqin
tugma, keyin — `TouchDecoder` + `LetterModel`; siljish xato bermagan so'zlardan o'rganiladi (⌫ siz so'z modeli). Ikkita yozish odati:
`ş/ç/ö/ğ` tugmasi va `sh/ch/o'/g'` (Engine almashtiradi). Tasodifiy satrlar — tugmadagi harflardan tekis, 8–12 harf (parolga o'xshash).
```
export PATH="$JAVA_HOME/bin:$PATH"; K=app/src/main/java/uz/yangialifbo/keyboard
javac -encoding UTF-8 -d /tmp/te $K/Engine.java $K/Suggester.java $K/Transliterator.java $K/Lang.java $K/LetterModel.java $K/TouchDecoder.java tests/TouchEval.java
java -cp /tmp/te uz.yangialifbo.keyboard.TouchEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt 2000 1
java -cp /tmp/te uz.yangialifbo.keyboard.TouchEval <assets> <korpus> 2000 1 grid 0.15,0.2,0.25,0.3 0.6,0.7,0.8 0.35,0.4,0.45   # panjara
```
**Yakuniy parametrlar: langar 0.70, σ = 0.40, λ = 0.25** (urug' 1 da panjara bo'yicha tanlangan, urug' 2 da tekshirilgan).

| σ shovqin | Yozuv | CER oldin | CER keyin (urug' 1 / 2) | Nisbiy | So'z xatosi oldin → keyin | Langar ichida o'zgargan |
|---|---|---|---|---|---|---|
| 0.35 | ş tugmasi | 28.2% | 20.5% / 20.5% | **−27.5% / −27.8%** | 84% → 72% | 0 / 89 278 |
| **0.45** | **ş tugmasi** | **45.2%** | **37.9% / 37.8%** | **−16.1% / −16.2%** | 95% → 91% | **0 / 61 313** |
| 0.45 | sh/ch odati | 45.6% | 37.8% / 37.6% | −16.9% / −17.1% | 95% → 90% | 0 / 63 114 |
| 0.55 | ş tugmasi | 57.7% | 51.7% / 51.8% | −10.3% / −10.3% | 98% → 96% | 0 / 43 835 |

| Tasodifiy satrlar (parolga o'xshash) | σ = 0.35 | **σ = 0.45** | σ = 0.55 |
|---|---|---|---|
| CER nisbiy o'zgarishi (urug' 1 / 2) | +4.6% / +6.0% | **+2.3% / +2.6%** | +0.8% / +0.7% |

Hissalar (σ = 0.45): harf modeli −15.3%, qator siljishi yolg'iz (λ = 0) −0.2…−0.8% (simulyatsiyada siljish butun 2000 gapda
o'rganiladi; ilovada har yangi maydonda tozalanadi — haqiqiy hissasi bundan kam). Tezlik: `next + setPrior + resolve` ≈ 0.002 ms (JVM).

**Qabul mezonlari (ROADMAP F2):** σ = 0.45 da CER ≥ 15% nisbiy kam — **bajarildi** (−16.1 / −16.2%); tasodifiy satrlarda +≤ 3% —
σ = 0.45 da **bajarildi** (+2.3 / +2.6%), lekin σ = 0.35 da (aniqroq barmoq) +4.6 / +6.0% — mezon faqat σ = 0.45 uchun yozilgan,
halol qayd: aniq yozuvchida lug'atsiz satrlar (ism, qisqartma) biroz yomonlashadi; parol/email/URL maydonida dekoder baribir o'chiq.
Langar ichida 0 o'zgarish — **bajarildi**. Panjaradan: σ = 0.45, λ = 0.5 (spetsifikatsiya boshlang'ich qiymati) — −20.2% lekin
tasodifiy satrlar +6.9% (mezondan tashqari) → λ·σ² ≈ 0.04 ga kamaytirildi. Langar 0.6 — −16.5%/+2.6% (deyarli bir xil), 0.8 —
mezonga yetmaydi (−14.3%); 0.70 qoldi (spetsifikatsiya). Harf modeli: trigram (≤ 2 harf) → 4/5-gram (byudjet ichida) — −15.7% → −16.1%.
Simulyatsiyadagi mutlaq CER yuqori (σ = 0.45 tugma — juda katta shovqin; Fowler 2015 dagi 38% WER bilan bir tartibda); nisbiy natija
muhim. Telefondagi kechikish — qo'lda (pastda).

### O'lchovlar (1.1.0)
| Paket | So'z | Kontekst | Yuklash (JVM, kompyuter) | Xotira (JVM) | Byudjet |
|---|---|---|---|---|---|
| uz | 123 861 | 26 009 | 135 ms | ~15 MB | ≤ 300 ms (telefonda, fonda), ≤ 25 MB |
| uzc | 129 914 | 30 000 | 107 ms | ~22 MB | (40 000 kontekstda 26 MB edi — 30 000 ga kesildi); bashorat 0,17 ms |
| ru | 80 000 | 30 000 | 162 ms | ~22 MB | bashorat 0,17 ms |
| en | 79 706 | 30 000 | 121 ms | ~22 MB | bashorat 0,17 ms |

**APK hajmi (1.1.0, debug):** 7,0 MB (chegara 15 MB); assets matn holida 17 MB, APK ichida siqiladi.
**Emulyatorda (Android 17, x86_64) klaviatura jarayoni xotirasi (`dumpsys meminfo`, TOTAL PSS):** Ўзбекча 48 MB,
Русский 65 MB, English 66 MB, Özbekça 60 MB (til almashgandan keyin eski paket GC kutilmoqda — vaqtinchalik).
**Til almashish:** paket fonda yuklanadi; JVM'da 107–175 ms (≤ 300 ms); emulyatorda 🌐 dan keyin 1 s ichida takliflar chiqdi.
Skrinshotlar: `docs/screenshots/1.1.0-{uz,uzc,ru,en}.png`.
Telefondagi o'lchov (til almashish vaqti, APK hajmi) — 4-bosqich oxirida to'ldiriladi.

### Bashorat sifati — oflayn o'lchov (1.5.0 F3, `tests/PredictEval.java`, 2026-10-26)
Matn o'qitishda ishlatilmagan: uz — Leipzig kirill gaplari → lotin (uz lotin Leipzig'dan qurilmaydi), uzc — Leipzig gap raqami
`%25==0` (n-gramdan ajratilgan; lug'at chastotasiga kiradi — ikkala variantga bir xil), ru/en — Tatoeba `%50==0` (n-gramdan
ajratilgan); linguist — har tilda 20 ta chat gapi (`PredictEval.LINGUIST`). Gaplar aralashtirilgan (hujjat tartibi yo'q).
Metrika: keyingi so'z top-3; so'zning 1/2/3 harfidan keyin top-3; KSR (Trnka & McCoy 2008: so'z top-3 da chiqishi bilan bosiladi,
1 bosish = so'z + bo'sh joy). Algoritm: **1.4.0** = joriy `Predictor` (`contextRank=false`), **F3** = `-Df3=1` (`ContextRanker`);
ma'lumot: **eski** = `YA_NGRAM_OLD=1` (8 davom, `=N` siz; uz/ru/en — 1.4.0 fayli bilan bayt-bayt bir xil), **yangi** = `=N` + 16 davom.

| Til, to'plam | Algoritm / n-gram | Keyingi | 1 harf | **2 harf** | 3 harf | **KSR** |
|---|---|---|---|---|---|---|
| uz Leipzig (3 urug' × 2000 gap, ~28.6k so'z; urug'lar farqi ≤ 0.4 pp) s1 | 1.4.0 / eski | 5.9 | 16.3 | 24.4 | 39.9 | 29.2 |
| | 1.4.0 / yangi | 5.9 | 16.8 | 24.7 | 40.0 | 29.3 |
| | F3 / eski | 6.0 | 16.3 | 24.5 | 39.9 | 29.2 |
| | F3 / yangi | 6.0 | 16.8 | 24.7 | 40.0 | 29.3 |
| uz Leipzig s2 / s3 (1.4.0 eski → F3 yangi) | | 5.8→5.8 / 6.2→6.3 | 16.2→16.6 / 16.6→17.0 | 24.5→24.7 / 24.8→25.0 | 40.1→40.2 / 40.0→40.1 | 29.2→29.3 / 29.3→29.4 |
| uz linguist (78 so'z) | 1.4.0 / eski → 1.4.0 / yangi → F3 / yangi | 23.1 → 23.1 → 23.1 | 41.0 → 50.0 → 50.0 | 60.5 → 65.8 → 65.8 | 78.5 → 81.5 → 81.5 | 54.2 → 56.8 → 56.8 |
| uzc Leipzig (2000) | 1.4.0 / eski → 1.4.0 / yangi → F3 / yangi | 16.6 → 16.6 → 16.5 | 31.0 → 33.0 → 32.9 | 41.6 → 43.2 → 43.2 | 56.1 → 57.0 → 57.0 | 44.2 → 44.9 → 44.9 |
| uzc linguist | ″ | 23.1 → 23.1 → 23.1 | 38.5 → 46.2 → 46.2 | 55.3 → 59.2 → 59.2 | 76.9 → 80.0 → 80.0 | 50.7 → 53.2 → 53.2 |
| ru Tatoeba (2000) | ″ | 24.3 → 24.3 → 24.2 | 42.1 → 45.4 → 45.4 | 50.0 → 52.5 → 52.5 | 56.7 → 58.5 → 58.5 | 40.3 → 41.6 → 41.5 |
| ru linguist (88) | ″ | 39.8 → 39.8 → **38.6** | 61.5 → 62.8 → 62.8 | 66.2 → 67.6 → 67.6 | 73.3 → 75.0 → 75.0 | 54.2 → 54.7 → 54.5 |
| en Tatoeba (2000) | ″ | 31.6 → 31.6 → 31.4 | 51.6 → 56.2 → 56.1 | 58.6 → 61.7 → 61.6 | 74.4 → 75.8 → 75.8 | 47.5 → 48.9 → 48.9 |
| en linguist (117) | ″ | 54.7 → 54.7 → 54.7 | 79.3 → 80.2 → 80.2 | 86.0 → 88.2 → 88.2 | 94.8 → 96.6 → 96.6 | 61.6 → 62.3 → 62.3 |

**Shaxsiy model** (1000 gap bilan oldindan o'rgatib, o'lchash paytida ham har so'zdan keyin o'rganib; 2000 gap; 1.4.0 / yangi → F3 / yangi):
uz — 2 harf 34.9 → 34.7, KSR 34.1 → 34.0; uzc — 44.4 → 44.2, 44.8 → 44.7 (1 harf 34.6 → 33.3); ru — 56.0 → 56.0, 42.2 → 42.3
(keyingi 20.2 → 20.4); en — 69.4 → 69.2, 50.7 → 50.6 (keyingi 28.4 → 29.7, 1 harf 61.0 → 58.4).

**Xulosa (qabul mezoni: uz 2 harf ≥ +3 pp, keyingi ≥ +2 pp, KSR ≥ +1.5 pp; ru/en hech qayerda −1 pp dan ko'p tushmaydi): BAJARILMADI.**
- Ma'lumot qismi (`=N`, 16 davom) — barqaror foyda: 2 harf uz +0.3 (Leipzig) / +5.3 (linguist), uzc +1.6, ru +2.5, en +3.1 pp;
  KSR +0.1…+2.6 pp; keyingi so'z o'zgarmaydi. U 1.4.0 algoritmi bilan ham to'liq olinadi.
- Algoritm qismi (`ContextRanker`) — o'z hissasi ~0: −0.2…+0.1 pp, ru linguist keyingi so'z −1.2 pp (88 dan 1 so'z),
  shaxsiy rejimda en 1 harf −2.6 pp. Sabab: 1.4.0 ham kontekst davomlarini (endi 16 ta) lug'atdan oldin qo'yadi; havzaga
  qo'shiladigan yangi ma'lumot yo'q (saqlanmagan davom sanog'i noma'lum). Leipzig (yangilik uslubi) kontekstlari uz modelida kam.
- Yaqinda ishlatilganlik: qo'shiluvchi variant (ROADMAP: `RECENCY·exp`, 0.002…0.2) 2 harfni 1.5–9 pp tushirdi; ko'paytiruvchi
  variant (`PUNI·son/jami·(1+3·e^(−Δ/100))`) −0.1…−0.7 pp. Aralashtirilgan gaplarda kesh foydasini o'lchab bo'lmaydi
  (Kuhn & De Mori — hujjat ichidagi takror); izchil matn to'plami kerak.
- Qaror (ROADMAP: "bajarilmasa — faqat ma'lumot qismi"): yangi n-gram fayllari qabul, `Predictor.contextRank = false`
  (1.4.0 tartibi, yangi faylda natija `1.4.0 / yangi` qatori bilan aynan bir xil); `ContextRanker` kodi va testi qoldi.
- Tezlik (JVM, kompyuter): bitta bashorat o'rtacha 0.04–0.08 ms (1.4.0), 0.07–0.14 ms (F3); `ContextRankerTest` — 4 til,
  F3 o'rtacha ≤ 0.13 ms, eng sekin kirish ≤ 0.24 ms (mezon < 0.5 / < 3 ms; < 2 ms ham bajarildi). PredictEval "maks"
  (bitta chaqiruv, 2–240 ms) — GC/JIT sakrashlari, ikkala algoritmda ham.
- Xotira (JVM, `LanguagePackTest`/`LangQualityTest`): uz ~14, uzc ~16–17, ru ~13, en ~12 MB (1.1.0: 15/22/22/22) — davom so'zlari
  yuklashda bitta `String` nusxasiga keltirildi. Yuklash 200–630 ms (JVM, sovuq; mashina yuklangan paytda).
- Qayta o'lchash: `python tools/build_lang.py <til>` (`YA_NGRAM_OLD=1` — eski format), ajratilgan gaplar — Leipzig/Tatoeba
  arxividan gap raqami bo'yicha; `java -cp … PredictEval <assets> <til> <gaplar.txt|-> 2000 <urug'> <shaxsiy 0|1>` (`-Df3=1`).

## Qo'lda sinash (telefonda)
Har chiqarishdan oldin. Kamida bitta eski (Android 5–8) va bitta yangi (Android 13+) qurilmada. Natijani yozing: ✅ / ❌ + izoh.

### O'rnatish va xavfsizlik
- [ ] APK o'rnatiladi; sozlash ekranida 1–2 qadamlar ishlaydi (yoqish, tanlash).
- [ ] Xavfsizlik bo'limi: "Internet ruxsati yöq", "Ilova heç qanday ruxsat sörmaydi".
- [ ] Android 6+: "AES-256 bilan şifrlangan"; Android 5: "şifrlaş imkoni yöq".
- [ ] Tizim sozlamalarida ilova ruxsatlari ro'yxati bo'sh.

### Yozish va almashtirish
- [ ] `sh ch o' g'` → `ş ç ö ğ` (bosh harflar ham: `Sh` → `Ş`).
- [ ] Almashgandan keyin darhol ⌫ — asl ikki harf qaytadi (`show`); kursor ko'chgandan keyin — oddiy o'chirish.
- [ ] Ingliz klaviaturasida almashtirish yo'q; bo'sh joy yorlig'i tilni ko'rsatadi.
- [ ] Email maydonida `shavkat@mail.uz` buzilmaydi; parol maydonida "🔒 Parol", takliflar yo'q.
- [ ] Gap boshida avtomatik bosh harf; Shift ikki marta — Caps Lock; Shift ushlab harf bosish.
- [ ] Tugmani bosib turish — qo'shimcha belgi (q → 1); ⌫ bosib turish — tez o'chirish; bo'sh joyni bosib turish — til (bir nechta til yoqiq bo'lsa, 1.5.1) yoki klaviatura tanlash.
- [ ] Tez ikki barmoq bilan yozish — harflar tushib qolmaydi.

### Takliflar va bashorat
- [ ] `kit` → kitob…; taklif bosilsa so'z + bo'sh joy; keyin `,` — "kitob, " (ortiqcha bo'sh joy yo'q).
- [ ] Bo'sh joydan keyin keyingi so'z bashorati ("Assalomu " → alaykum).
- [ ] Bir so'zni 2 marta yozing — u birinchi taklif bo'ladi; ism (lug'atda yo'q) 2 marta yozilgandan keyin taklif qilinadi.
- [ ] Taklifni bosib turish — yashiriladi, boshqa chiqmaydi.
- [ ] Ikki marta tez bo'sh joy — ". ".
- [ ] Qo'pol so'z taklif qilinmaydi (filtr yoqilgan).

### Tuzatish taklifi (1.0.5)
- [ ] `kitbo` → o'rtada qalin **kitob**, so'z o'zi almashmaydi; bosilsa "kitob ".
- [ ] `Kitbo` → **Kitob** (bosh harf saqlanadi); `yaxşi`, `kit` — tuzatish yo'q.
- [ ] Sozlamada o'chirilsa — tuzatish chiqmaydi.

### Emoji paneli (1.0.5)
- [ ] Vergulni bosib turish — panel ochiladi (balandlik o'zgarmaydi); belgilar sahifasidagi 🙂 ham.
- [ ] Tablar almashadi; to'r silliq aylanadi va fling ishlaydi; emoji bosilsa maydonga yoziladi.
- [ ] ⌫ — emoji butunligicha o'chadi (👨‍👩‍👧 ham); bosib turish — takroriy o'chirish; bo'sh joy ishlaydi; ABC — harflarga.
- [ ] "Oxirgilar" — yangi emojilar birinchi; panel qayta ochilganda yangilanadi.
- [ ] Inkognito (Chrome inkognito) / parol / email maydonida emoji — "Oxirgilar"ga qo'shilmaydi.
- [ ] Sozlash: "Oxirgi emojilarni tozalaş" — bo'shaydi, tugma faolsizlanadi.
- [ ] "salom" + emoji → keyingi bashorat "salom" dan davom etmaydi (zanjir uzilgan).
- [ ] Eski telefonda bo'sh kvadrat (tofu) emojilar yo'q (Android 6+).

### Emoji qidiruvi (1.6.0 F3)
- [ ] Emoji paneli → 🔍: panel o'rnida harflar, takliflar qatorida `🔍 Emoji qidiriş` va oxirgi emojilar; **oyna sakramaydi**
      (Android 5, 8, 15; Kiçik/Juda katta o'lchamda ham).
- [ ] `yur` → ❤️ …; `tabrik`, `ozbek` → 🇺🇿, `qo'l`; Ўзбекча `юрак`; Русский `серд`; English `hea`. Böşliqni bosib turish — til
      almashadi, natija yangi tilda.
- [ ] **Qidiruvda bosilgan harf ilovaga tushmaydi**: Telegram/Notes maydonida yozilgan matn o'zgarmaydi (harf, böşliq, ⌫, ⌫ bosib
      turish, `s` → `ş` variant, ⌫ dan surish, böşliqda surish — maydon va kursor joyida qoladi).
- [ ] Emoji bosilsa — maydonga tushadi, qidiruv ochiq qoladi; "Oxirgilar"da paydo bo'ladi (inkognito/parol maydonida — yo'q, D-018).
- [ ] ✕ va bo'sh qidiruvda ⌫ — emoji paneli; Enter — harflar va odatiy takliflar (qidiruv so'zi takliflarga/shaxsiy lug'atga tushmagan).
- [ ] Qidiruv ochiq paytda klaviaturani yopib qayta ochish yoki boshqa maydonga o'tish — qidiruv so'zi yo'q, odatiy holat.
- [ ] Parol maydonida emoji paneli va qidiruv odatdagidek ishlaydi; harflar kattalashib ko'rinmaydi.
- [ ] TalkBack: 🔍 — "Emoji qidiriş"; qidiruv qatori — "Qidiriş: yur", emoji nomi, ✕ — "Yopiş"; pastki qator "Harflarga qaytiş",
      "Böşliq", "Öçiriş".
- [ ] 320dp ekran: kamida 4 emoji katagi, ✕ bosish oson; uzun so'z — boshi `…` bilan.
- [ ] Qidiruvda Shift / avtomatik katta harf / Caps — so'z kichik harfda topiladi (`Yur` = `yur`); 24 belgidan keyin yozish to'xtaydi.
- [ ] Qidiruvda belgilar sahifasi (?123) va raqamlar qatori: raqam/tinish belgisi ilovaga tushmaydi (e'tiborsiz yoki so'zga).
- [ ] Qidiruv ochiq paytda ekranni burish (portret ↔ landshaft) va boshqa klaviaturaga o'tib qaytish — holat buzilmaydi, harf ilovaga tushmaydi.
- [ ] Qidiruv ochiq paytda asboblar ("Aa" konvertor, nusxa/qo'yish) ishlamaydi yoki qidiruvni yopadi — maydon matni o'qilmaydi.

### Emoji taklifi (1.4.0)
- [ ] `Rahmat` yozing → o'ngda 🙏; bosing → `Rahmat 🙏`, so'z o'rganiladi. `yurak` + bo'sh joy → ❤️ → faqat emoji qo'shiladi.
- [ ] `o'pdim` (eski alifbo) → 😘; Ўзбекча `раҳмат` → 🙏; Русский `спасибо` → 🙏; English `fire` → 🔥.
- [ ] Panelda 💙 tanlang, keyin `yurak` → 💙 (oxirgilar ustun). Inkognito/parol/email — emoji "Oxirgilar"ga tushmaydi.
- [ ] Emoji taklifini bosib turish — hech narsa yashirilmaydi. "Takliflar" o'chiq — emoji ham yo'q. Android 6+ da taklifda tofu yo'q.
- [ ] Emoji tanlangach: keyingi takliflar qatorida emoji qayta chiqmaydi (`yurak ❤️|`); keyin harf yozilsa — `❤️salom` (bo'sh joy
      avtomatik qo'shilmaydi — spetsifikatsiya bo'yicha; qabul qilinadimi?). ⌫ — emoji butunligicha o'chadi (ZWJ: `🧑‍⚕️` kalit `şifokor`).
- [ ] So'z tanlangan emojidan keyin shaxsiy lug'atga emoji tushmaydi: `rahmat 🙏` dan so'ng `rahmat` + bo'sh joy bashoratida 🙏 so'z
      sifatida yo'q (faqat 3-o'rindagi emoji taklifi).
- [ ] Ism maydoni (kontaktlar → ism) va manzil maydonida emoji taklifi bosilsa — `Oxirgilar`ga tushmaydi, so'z o'rganilmaydi.
- [ ] Inkognito (Chrome) — `yurak` → ❤️ bosilsa, keyin emoji panelidagi `Oxirgilar` o'zgarmagan.
- [ ] Emoji ro'yxati hali yuklanmagan (klaviatura birinchi ochilgan zahoti) — emoji taklifi yo'q, keyin paydo bo'ladi; ilova yiqilmaydi.
- [ ] Shift bir martalik yoqiq paytida emoji taklifini bosish — Shift o'chadi; Caps Lock — saqlanadi.
- [ ] TalkBack: 3-o'rindagi emoji taklifi nomi (emoji tavsifi aytiladimi yoki xom belgi?), ikki marta bosish ishlaydi.
- [ ] Android 5.0–5.1 (filtr yo'q, `emojiFilter == null`): taklifda tofu chiqishi mumkin — qabul qilinadimi.

### Maxfiylik
- [ ] Inkognito rejimda so'zlar o'rganilmaydi (yozib, keyin oddiy maydonda tekshiring).
- [ ] Sozlash: "Eslab qolingan sözlar va iboralarni öçiriş" — hisoblagich 0 ga tushadi.
- [ ] `adb backup` / ko'chirish — shaxsiy fayllar chiqmaydi (`allowBackup=false`).

### Ko'rinish
- [ ] Tungi rejim — klaviatura, takliflar, emoji paneli bir xil ranglarda; kunduzgi ham.
- [ ] Android 15+: klaviatura navigatsiya paneli ostida qolmaydi.
- [ ] Pastki navigatsiya paneli (◁ ○ □, 3 tugmali rejim) klaviatura fonida, kulrang parda yo'q; kunduzgi rejimda
      belgilar qora, tungida oq. Android 8–14 da ham; Android 5–7 da kunduzgi rejimda panel qora (belgilar oq).
- [ ] Imo-ishora navigatsiyasi (gesture) rejimida ham pastki chiziq klaviatura fonida, ko'rinadigan.
- [ ] Klaviatura ochiq turganda tungi/kunduzgi rejim almashtirilsa — keyingi maydonda panel rangi va belgilari yangilanadi.
- [ ] Gorizontal holat — tugmalar va emoji to'ri to'g'ri.
- [ ] Har mavzu (tizimga mos, Oçiq, Qoronği, AMOLED, Moviy, Material You) — klaviatura, takliflar, emoji, popup va
      navigatsiya paneli bir xil ranglarda; Material You — telefon fon rasmini almashtirgach ranglar yangilanadi.
- [ ] Raqamlar qatori o'chirilsa — 4 qator, q…p burchagida 1…0; yoqilsa — 5 qator, burchakda belgilar.
- [ ] Bosilgan harf tugma ustida chiqadi (eng yuqori qatorda ham kesilmaydi); sozlamada o'chirilsa — chiqmaydi.
- [ ] `s` ni bosib turish → `# ş ś` oynasi, barmoq surib `ş` tanlanadi; Shift yoqilgan bo'lsa — `Ş`.
- [ ] Bo'sh joyni surish — kursor siljiydi, bo'sh joy yozilmaydi; qisqa bosish — bo'sh joy.
- [ ] Asboblar paneli: taklif chiqqanda yo'qoladi, so'z tugagach qaytadi; sozlamada o'chirilsa — chiqmaydi.
- [ ] Tahrirlash: strelkalar bosib turilganda takrorlanadi; "Belgilaş" yoqilsa strelkalar matnni belgilaydi;
      Nusxa → boshqa joyda Qöyiş ishlaydi; ABC — harflarga qaytadi.
- [ ] Bir qo'l rejimi: ⇄ — boshqa tomonga, ⤢ — to'liq klaviatura; holat keyingi ochilishda saqlanadi.

### "Aa" konvertor va ism maydonlari
- [ ] Contacts → yangi kontakt → Ism: `shahzod` → `Şahzod` (probel tugmasida "almaştirişsiz" yo'q); so'z o'rganilmaydi.
- [ ] Rus klaviaturasida `Тошкент` → "Aa" → `Toşkent`; darhol ⌫ → `Тошкент` qaytadi; boshqa tugmadan keyin ⌫ — oddiy o'chirish.
- [ ] Matnning bir qismini belgilab "Aa" — faqat belgilangan qism o'giriladi.
- [ ] Eski lotin `O'zbekiston, Toshkent shahri` → `Özbekiston, Toşkent şahri`; `https://shop.uz/chat` va email o'zgarmaydi.
- [ ] Parol/email/URL/raqam maydonida "Aa" xira va hech narsa qilmaydi.
- [ ] Bir qo'l rejimi: bo'sh chetga (⇄/⤢ dan tashqari joyga) bosish hech narsa yozmaydi; chetdagi harfni chetga qarab
      surib qo'yib yuborish — yozilmaydi.
- [ ] Variantlar oynasi ochiq turganda ikkinchi barmoq bilan boshqa harf — avval tanlangan variant, keyin harf yoziladi.
- [ ] O'ng chetdagi tugmada (`o` → `{ ó ô`) variantlar oynasi ekran chetiga suriladi: barmoqni qimirlatmay qo'yib
      yuborish va ozgina qimirlatish bir xil variantni berishi kerak.
- [ ] Harfdan (`,` yoki `.`) bo'sh joyga barmoq sirpantirib qo'yib yuborish — bo'sh joy yoziladi (kursor siljimasligi kerak).
- [ ] Bo'sh joyni 0,35 s ushlab turish (surmasdan) — klaviatura tanlash oynasi; ushlab, keyin surish — kursor siljimaydi.
- [ ] Shift-chord: Shift ushlab `a` bosish → `A`; Shift'ni harfdan OLDIN qo'yib yuborish (tez yozishda odatiy) ham `A` berishi kerak;
      Caps Lock yoqilgan holda chord — Caps Lock o'chmaydi.
- [ ] Emoji paneli va tahrirlash sahifasidan qaytgach Shift holati to'g'ri (ushlab qolingan shift "yopishib" qolmaydi).

### Til paketlari va 🌐 almashish (1.1.0, 2-bosqich)
- [ ] O'zbekcha: takliflar, tuzatish, o'rganish, "yashirish" 1.0.x dagidek; eski `shaxsiy_sozlar.dat` dagi so'zlar yangilanishdan keyin ham takliflarda.
- [ ] 🌐 bilan uz → ru: o'zbekcha takliflar darhol yo'qoladi (ruscha paket yo'q bo'lsa — takliflarsiz), ruscha so'z
      o'zbek shaxsiy lug'atiga tushmaydi (Sozlamalar → "Eslab qolingan" — o'zbekcha soni o'zgarmagan).
- [ ] ru → en → uz qaytish: ~0,3 s ichida o'zbekcha takliflar qaytadi; qaytgandan keyin birinchi yozilgan so'z o'rganiladi.
- [ ] 🌐 ni tez-tez (5–10 marta, ~0,1 s oraliqda) bosib, uz da to'xtash: takliflar 1 s ichida paydo bo'ladi
      (qotib qolsa — yana bir aylana 🌐 kerak bo'lsa ❌); ilova qulamaydi, xotira keskin o'smaydi.
- [ ] Klaviatura ru da yopilib, qayta ochilganda (va telefon qayta yoqilgandan keyin) ru paketi yuklanadi, uz shaxsiy fayl ochilmaydi.
- [ ] Til yuklanayotganda (🌐 dan darhol keyin) taklifni bosib turish — hech narsa yashirilmaydi, xato yo'q.
- [ ] Sozlash ekrani: "Eslab qolingan" har til bo'yicha; bitta tilni öçiriş faqat o'shani, "Barça tillar" — hammasini öçiradi;
      ekran ochilishi sekinlashmagan (4 til fayli asosiy oqimda o'qiladi).

### O'zbek kirill klaviaturasi va "Kirillda yozing — lotinda chiqsin" (1.1.0, 3-bosqich)
- [ ] Sozlamada faqat Ўзбекча yoqilgan: 🌐 bosilganda klaviatura o'zgarmaydi, ilova qulamaydi, takliflar yo'qolmaydi.
- [ ] Joriy til (masalan ru) Sozlamada o'chirilib, maydonga qaytilganda — keyingi yoqilgan tilga o'tadi, takliflar shu tilda;
      klaviatura yopilib (telefon qayta yoqilib) ochilganda ham o'chirilgan til qaytib chiqmaydi.
- [ ] `cyr_to_lat` yoqiq, Ўзбекча: "Тошкент" → "Toşkent", "Исҳоқ" → "Is'hoq", "поезд" → "poyezd"; takliflar va o'rganish
      o'zbek LOTIN paketidan (Sozlamalar → "Eslab qolingan" — o'zbekcha soni ortadi, kirill soni o'zgarmaydi).
- [ ] `cyr_to_lat` ni o'chirib/yoqib maydonga qaytish: paket ~0,3 s ichida almashadi (kirill ↔ lotin takliflar).
- [ ] **Avtomatik almaştiriş O'CHIQ + `cyr_to_lat` YOQIQ**, Ўзбекча: matn kirillda tushadi — takliflar KIRILL bo'lishi,
      kirill so'zlar o'zbek lotin shaxsiy lug'atiga TUSHMASLIGI, kirill qo'pol so'z o'rganilmasligi kerak
      (hozirgi kodda xato: `AlifboIME.currentLang()` fieldConvert ni hisobga olmaydi).
- [ ] Parol/email maydonida Ўзбекча + `cyr_to_lat`: matn kirillda qoladi, takliflar yo'q, hech narsa o'rganilmaydi.
- [ ] Ўзбекча klaviaturada "Aa" konvertor ko'rinmaydi/ishlamaydi (faqat uz), sh → ş almashtirish yo'q.
- [ ] Kirill lug'at takliflari: "м" → "мен" (Мэн emas), "АҚШ" katta harflarda, "кел" → "келди" (кэлди emas).

### Verguldan keyin takliflar va ingliz qisqartmalari (1.1.1)
- [ ] `Rahmat, ` / `Привет, ` / `Hi, ` — panelda 3 ta taklif, Shift o'chiq bo'lsa kichik harf bilan.
- [ ] Bo'sh maydonga kirish va maydonni to'liq öçiriş: gap boshi ro'yxati (oldin ham shunday) — panel "sakramaydi".
- [ ] Parol/email/URL maydonida verguldan keyin ham panel BO'SH (early-return olib tashlangan — `fieldSuggest` tekshiruvi qoladi).
- [ ] Inkognito: verguldan keyin faqat umumiy ro'yxat, shaxsiy gap boshi so'zlari chiqmaydi.
- [ ] Ingliz: `im` → o'rtada (qalin) `I'm`; bo'sh joy bosilganda `im` o'zgarmay qoladi (tuzatish faqat taklif).
- [ ] Ingliz: to'g'ri so'zlar `were`, `well`, `its`, `hell`, `shell` yozilganda o'rtada `we're/we'll/it's…` chiqishi — kutilganmi? (tester: munozarali)

### Tutuq, teskari konvertor, ⌫ dan surish, raqamlar paneli, maslahatlar (1.2.0)
- [ ] Özbekça: `ma'no` → `maʼno`; `o'zbek` → `özbek`; `'salom` — boshidagi ' oddiy; `ma'` dan keyin ⌫ → `ma'`.
- [ ] Sozlamada "Tutuq belgisi" o'chirilsa — `ma'no` oddiy ' bilan; takliflar ham.
- [ ] Takliflarda `ma'no` kabi so'zlar `maʼno` ko'rinishida; tanlansa maydonga ʼ bilan tushadi.
- [ ] Ўзбекча → lotin rejimida `маъно` → `maʼno`, `Исҳоқ` → `Isʼhoq`.
- [ ] "Aa" bosib turish → takliflar o'rnida 3 tugma; `Ўзбекча`: `Toşkent şahri` → `Тошкент шаҳри`; ⌫ — asl matn.
      `Eski: oʻ sh`: `Özbekiston` → `Oʻzbekiston`. Yangi alifbodagi matnda "Aa" oddiy bosilsa ham tanlov chiqadi.
- [ ] Tanlov ochiq turganda istalgan tugma bosilsa — tanlov yopiladi, tugma ishlaydi.
- [ ] Ўзбекча klaviaturada `Т` + Özbekça `o` + Ўзбекча `шкент` → birinchi taklif `Тошкент`.
- [ ] ⌫ ni bosib chapga surish: so'zlar birma-bir belgilanadi (tebranish bilan); qo'yib yuborilsa o'chadi; o'ngga qaytib qo'yib
      yuborilsa — hech narsa o'chmaydi, kursor joyida. ⌫ ni bosib turish (surmasdan) — avvalgidek takror o'chirish.
- [ ] Parol, email, URL, raqam/telefon maydonlarida ⌫ dan surish hech narsa qilmaydi (oddiy ⌫ ishlaydi).
- [ ] Telefon maydoni (Kontaktlar, Click/Payme): 3×4 raqamlar, `* 0 #`, 0 bosib turilsa `+`, ␣, `?123` → belgilar → ABC → harflar.
      Raqam maydoni: `, 0 .`, `-`; sana/vaqt: `/ 0 .`, `:`. Raqamli PIN (parol) — panel, harf kattalashmaydi.
- [ ] Yangi o'rnatishdan keyin `shahar` yozilsa — takliflar o'rnida `sh → ş · ⌫ — bekor`; keyingi harfda yo'qoladi;
      20 martadan keyin chiqmaydi; sozlamada "Yangi alifbo maslahatlari" yoqilsa — yana 20 marta.
- [ ] "Aa" dan keyin `⌫ — asl holiga qaytariş` ko'rinadi.
- [ ] Tutuq yoqiq, "Aa" → lotin, keyin bosib turib → Ўзбекча: `объект`, `тобеъ`, `маъно` asl holiga qaytadi.
- [ ] ⌫ dan surish 100 belgidan uzun so'zda va emojilar bilan to'g'ri ishlaydi.

### Bo'sh joyda surish (1.3.0)
- [ ] Bo'sh joyni bosib sursa — kursor siljiydi, har qadamda tebranadi; bo'sh joy tugmasida va takliflar qatorida `◀ ▶`.
- [ ] Surib qo'yib yuborilsa bo'sh joy yozilmaydi; oddiy bosish — bo'sh joy.
- [ ] Kursor siljigach yozilgan so'z oldingi so'z bilan ibora sifatida o'rganilmaydi (zanjir uziladi), `sh` dan keyingi ⌫ bekor qilish ishlamaydi.
- [ ] Sozlamada "Böşliqni surib kursorni siljitiş" o'chirilsa — surish oddiy bo'sh joy.
- [ ] Sozlama o'chiq: bo'sh joyni 0,35 s ushlab turish — klaviatura tanlash oynasi ochiladi; barmoq bo'sh joydan yuqoriga
      (harf qatoriga) yoki `,`/`.` ga sirpanib ketsa — o'sha tugma yoziladi (sozlama yoqiqda bo'sh joy "ushlab qoladi").
- [ ] `◀ ▶` qolib ketmasligi: surish paytida (barmoq qo'yib yuborilmasdan) ikkinchi barmoq bilan harf bosish; klaviaturani
      yopish (orqaga tugmasi); ilovani almashtirish (Home) — har birida takliflar qatori va bo'sh joy yozuvi odatiy holga qaytadi.
- [ ] Surish paytida maslahat ("sh → ş · ⌫ — bekor") ko'rinib turgan bo'lsa — `◀ ▶` uni almashtiradi, qo'yib yuborilganda takliflar ko'rinadi.
- [ ] Raqamlar paneli (`␣` tor tugma): surish ishlaydi, takliflar qatorida `◀ ▶` (tugmaning o'zida yozuv o'zgarmaydi).
- [ ] Belgilash rejimi (tahrirlash sahifasi → belgilash) yoqiq bo'lsa bo'sh joyni surish matnni belgilab boradi.

### Tahrirlash paneli va TalkBack (1.3.0)
- [ ] Parol maydonida tahrirlash paneli: Nusxa va Kesiş xira, bosilsa hech narsa bo'lmaydi; Qöyiş, Hammasi, strelkalar ishlaydi.
- [ ] Oddiy maydonda Nusxa/Kesiş/Qöyiş — ilovaning o'zi bajaradi (boshqa ilovaga qo'yib tekshiring).
- [ ] TalkBack yoqilgan: klaviaturada barmoq surilsa tugmalar o'zbekcha aytiladi ("Öçiriş", "Böşliq", "Çapga"); ikki marta bosish — tugma ishlaydi.
- [ ] TalkBack + parol maydoni: harflar "Belgi" deb aytiladi.
- [ ] TalkBack: asboblar qatori ("Emoji", "Tahrirlaş paneli"…), takliflar — so'zning o'zi.
- [ ] TalkBack + bir qo'l rejimi: yoqing/o'chiring (asboblar → bir qo'l, keyin chetdagi "Töliq klaviatura") — barmoq ostidagi
      tugma nomi va ramka joyi to'g'ri (eski joyda emas); chetdagi ikki tugma aytiladi va ikki marta bosish ishlaydi.
- [ ] TalkBack: harflar → `?123` → `=\<` → ABC → Ўзбекча → русский: har sahifada ramka va nom yangi tugmaga mos.
- [ ] TalkBack + takliflar: so'z yozing, taklifga fokus qo'ying, yana bir harf yozing (takliflar almashadi), keyin
      ikki marta bosing — aytilgan so'z emas, boshqasi qo'yilmasin. Asboblar ↔ takliflar ↔ maslahat ("sh → ş") almashganda ham.
- [ ] TalkBack + Shift yoqiq: harf nomi (katta/kichik) — aytilishi ekrandagi bilan mosmi.
- [ ] TalkBack + parol maydoni: Nusxa/Kesiş "o'chiq" deb aytiladi va ikki marta bosish hech narsa qilmaydi;
      parol maydonidan oddiy maydonga o'tganda harflar yana nomi bilan aytiladi.
- [ ] TalkBack + maslahat ko'rinib turgan takliflar qatori: maslahat matni o'qiladi, qulash/bo'sh tugun yo'q.
- [ ] API 21 emulyatorida TalkBack bilan klaviatura ochiladi (a11y API'lari ≤ 16, lekin qurilmada tekshirish kerak).

### Imlo tekshiruvi: yolg'on qizil chiziq (1.3.0, linguist + o'lchov 2026-10-26)
Korpus — Leipzig `uzb_community_2017` (o'zbek kirill → lotin, uz lotin lug'ati undan qurilmagan — "ko'rilmagan" matn).
```
export PATH="$JAVA_HOME/bin:$PATH"; K=app/src/main/java/uz/yangialifbo/keyboard
javac -encoding UTF-8 -d /tmp/ev <CORE> $K/SpellLogic.java $K/UzMorph.java tests/SpellEval.java
java -Xmx2g -cp /tmp/ev uz.yangialifbo.keyboard.SpellEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt 2000 1 40
```
| Imlo tekshiruvi (uz), 3×2000 gap, ~88 000 so'z | Belgilangan | Yolg'on (qo'lda, 320 namuna) | Aniqlik | Sun'iy 1-tahrir xatosi belgilanadi / top-5 |
|---|---|---|---|---|
| MIN_FREQ=20, qoidasiz (dastlabki) | 1.29% | ~1.05% | 18% | 77% / 76% |
| MIN_FREQ=10, qoidasiz | 1.94% | ~1.62% | 16% | 84% / 83% |
| MIN_FREQ=50, qoidasiz | 0.75% | ~0.61% | 20% | 65% / 63% |
| **MIN_FREQ=10 + defis + qo'shimcha + bosh harf + morfologiya (1.3.0)** | **0.63%** (Java: 0.67 / 0.59 / 0.62) | **~0.32%** | **45%** | **81% / 81%** |

**1.3.1 (D-035), ruscha telefon holati** (lotin so'z — o'zbek + ingliz, ingliz faqat taniydi): 0.63 / 0.55 / 0.59% belgilangan
— o'zbekcha matnda o'zgarmadi; en top-1000 so'z endi belgilanmaydi (faqat o'zbek lug'ati bilan — 15.7% edi).

Maqsad (< 2% yolg'on) bajarildi. Kamida bitta qizil chiziqli gaplar: 15–17% → 7–9% (ularning yarmidan ko'pi — korpusdagi haqiqiy
xato). Qolgan yolg'onlar: o'zagi lug'atda yo'q fe'l shakllari (öylandi, sörabdi), ruscha so'zlar (svet). Ma'lum cheklov:
`rahmta` (rahm + ta) kabi xato morfologik to'g'ri ko'rinib o'tib ketadi. ru/en — o'lchanmagan (keshdagi manbalar o'qitishda
ishlatilgan). Tezlik: JVM'da 1 so'z 0.06–0.15 ms (eski telefonda ~10× → < 2 ms).

### Apostrofsiz yozuvni tiklash: oflayn baholash (1.5.0 F1, 2026-10-26)
`tests/RestoreEval.java` (`run_tests.sh` ga kirmaydi — korpus repoda yo'q). Leipzig `uzb_community_2017` → yangi lotin
(`Transliterator`), 3 urug' × 2000 gap. Har so'z alohida buziladi (oldingi so'zlar to'g'ri — kontekst); natija so'z oxirida
(bo'sh joydan oldin) `predict(…, 3)`. Oldin = 1.4.0 `predict()` (skel = null), keyin = F1.
```
K=app/src/main/java/uz/yangialifbo/keyboard
javac -encoding UTF-8 -d /tmp/ev <CORE, SkeletonIndex bilan> tests/RestoreEval.java
java -cp /tmp/ev uz.yangialifbo.keyboard.RestoreEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt 2000 1,2,3 15
```
| Ssenariy (to'g'ri shakli lug'atda) | So'z | top-1 oldin → keyin | top-3 oldin → keyin | Yolg'on tiklash | KSR (prefiks) |
|---|---|---|---|---|---|
| **(a) ö→o, ğ→g, ' tushgan** (qabul) | 10 146 | 61.7% → **93.9%** (f≥1: 96.7%) | 74.0% → **95.4%** (f≥1: 97.2%) | **0.45%** (329 / 73 581) | 4.4% → 22.5% |
| (b) x↔h | 7 949 | 76.3% → 96.2% | 82.3% → 98.3% | — | 4.6% → 21.2% |
| (c) uzc ў/қ/ғ/ҳ/ъ (faqat ma'lumot — Leipzig uzc o'qitishda) | 27 435 | 68.1% → 98.5% | 73.6% → 99.0% | 0.53% | — |

**Qabul mezonlari** (top-1 ≥ 85%, top-3 ≥ 95%, yolg'on ≤ 0.5%, `predict` +< 0.2 ms) — bajarildi, top-3 va yolg'on chegaraga
yaqin. Rejadagi `RATIO = 20` bilan: top-1 89.7%, top-3 **91.2%** (mezon bajarilmaydi), yolg'on 0.42% — lug'at chastotalari
kichik (`yölga 27 / yolga 3`, `bölmasligi 29 / 2`, `tölib 21 / 2`), 20 baravar haqiqiy tiklashni to'sadi. Sozlash (bir urug' ×
1000 → 3 × 2000): RATIO 20 / 10 / 8 / 5 / 3 → top-3 91.2 / 91.9 / 92.3 / 95.4 / 95.9%, yolg'on 0.42 / 0.38 / 0.44 / 0.48 / 0.55%.
Tanlov: `RESTORE_RATIO = 5` + uchta aniqlik qoidasi: (1) tiklash faqat belgi QO'SHADI (`şox ↛ soxta`), (2) gap o'rtasida bosh
harfli so'z — faqat bosh harfli variant (`Mars ↛ marş`, `Biz Ozbekiston → Özbekiston`), BUTUNLAY KATTA — yo'q (`VAZ`),
(3) to'ldirishda yozilgan shakl lug'atda bo'lsa — 20 baravar (`qon ↛ qönğiroq`, `hatto ↛ xattot`). Yolg'on 0.48 → 0.45%.
"to'g'ri shakli lug'atda" ichida 4.8% so'zning chastotasi 0 (faqat hunspell: `tağin`, `ğarib`) — ular hech qachon taklif
qilinmaydi (D-015 ruhi), top-3 yuqori chegarasi ~95%.

**Yolg'on tiklash — qo'lda tekshiruv (urug' 2, 100 namuna):** ~62 tasi korpusdagi haqiqiy xato — tiklash TO'G'RI (`xeç → heç`,
`xaqida → haqida`, `raxmat → rahmat`, `halq → xalq`, `suniy → sun'iy`, `etirof → e'tirof` — Leipzig kirill matnida х/ҳ va ъ
adashtirilgan); ~38 tasi haqiqiy yolg'on: `oz → öz` (1288 / 253), `jon → jön` (lug'atda `jon` f=0!), `tasi → ta'sir`,
`baza → ba'zan`, `olis → oliş`, `otgan → ötgan`, `ong → öng`, `tus → tuş`, `Boz/böz`. Ya'ni haqiqiy yolg'on ≈ 0.17% so'z.
Qolgan top-1 xatolari: chastotasi 0 variantlar, ikki ma'noli juftlar (`tort/tört`, `ot/öt`, `qoşiqlari` — ikkalasi f=1),
gap o'rtasidagi bosh harfli so'z lug'atda kichik harf bilan (`Ozga`, `Kozi`).

**Tezlik va xotira (JVM, kompyuter):** `exact`/`prefix` o'rtacha 0.019 ms, p99 0.105 ms (maksimum faqat GC to'xtashida > 1 ms);
`predict` +0.07 ms (`SkeletonIndexTest` sintetik so'zlar), korpusda +0.00–0.01 ms; indeks qurish uz 95–150 ms (52 818 so'z),
uzc 53–170 ms (40 089 so'z) — fon oqimida, `loadMillis` ga kirmaydi (`skel.buildMillis`); xotira faqat `int[]`: uz 206 KB,
uzc 156 KB (byudjet 1.5 MB). APK: +0 (yangi assets yo'q).

### Imlo tekshiruvi — telefonda (1.3.0)
- [ ] Sozlash ekrani → "Imlo tekşiruvini yoqiş" → tizim ekrani ochiladi (yoki til va kiritish); "Yangi Alifbo" tanlanadi;
      qaytganda holat "✓ Yoqilgan".
- [ ] **Gboard** (bizning klaviatura emas) bilan Telegram'da: `kitbo maktb` — qizil chiziq; bosilsa `kitob`, `maktab`.
      **Telefon tili ruscha va inglizcha bo'lganda ham** (1.3.1, D-035); ruscha telefonda `превет` → привет, `meeting ok` — chiziq yo'q.
- [ ] `shahar o'g'il Toşkentdagilarga BMT iPhone @user #teg 2026` — chiziq yo'q.
- [ ] Gap o'rtasidagi ism (`bugun Roza keldi`) — chiziq yo'q; `yam-yaşil` — chiziq yo'q.
- [ ] Tizim tili ruscha bo'lsa: `превет` → привет; inglizcha: `becuase` → because.
- [ ] Bizning klaviatura bilan ham ishlaydi; klaviatura tili almashganda imlo tekshiruvi to'xtamaydi.
- [ ] Sozlash → Maxfiylik: imlo tekshiruvi qatori bor; `aapt dump permissions` — ruxsat yo'q.
- [ ] Tizim tili `uz_Cyrl` (Ўзбекча), nemischa va h.k. — hech qanday chiziq yo'q (`langFor` → null).
- [ ] Bir maydonda bir nechta xato: `Bugun kitbo va maktb oldim` — chiziq aynan `kitbo` va `maktb` ostida (offset to'g'ri);
      emoji bilan: `😀kitbo😀 salom` — chiziq faqat `kitbo` ostida, emoji buzilmaydi.
- [ ] Tirnoq: `U ʻyaxshi kitobʼ dedi` — chiziq yo'q (ʻ ʼ tirnoq sifatida).
- [ ] Imlo tekshiruvi yoqiq, bizning klaviatura tanlanmagan: 2 daqiqa yozmaslik → `adb shell dumpsys meminfo uz.yangialifbo.keyboard`
      — xotira kamayadi (yengil paket tashlandi); qayta yozilsa yana chiziq chiqadi.
- [ ] Bizning klaviaturadan Gboard'ga o'tish (`onDestroy` → `dropFull`) — imlo tekshiruvi to'xtamaydi (yengil paketga o'tadi).
- [ ] API 21–22 emulyatorda (Keystore yo'q): shaxsiy so'z (masalan 2 marta yozilgan `kitbo`) — baribir belgilanadi
      (shaxsiy so'zlar ishlatilmaydi), ilova yiqilmaydi; API 23+ da shu so'z belgilanmaydi.
- [ ] Inkognito / parol maydonida imlo — tizim o'zi so'ramaydi; agar so'rasa ham hech narsa saqlanmaydi (`adb shell ls files/no_backup` — o'zgarish yo'q).

### Klaviatura ölçami (1.4.0)
- [ ] Sozlash → Körinişi → "Klaviatura ölçami — Örta"; Kiçik/Katta/Juda katta tanlang, Toast chiqadi; klaviaturani qayta oching —
      o'lcham o'zgargan. Örta — 1.3.0 bilan piksel aniq bir xil (skrinshot solishtiring).
- [ ] Juda katta: harflar qalin, burchakdagi kichik belgilar (`%`, `@`) yo'q, lekin bosib turish variantlari ishlaydi.
- [ ] Kichik ekran (Android 5 emulyator, 640dp va 480dp): Juda katta — klaviatura + takliflar ekranning yarmidan oshmaydi (640dp);
      480dp da Örta o'lchamida qoladi.
- [ ] Landshaft: har daraja ≤ Örta; burish (portret ↔ landshaft) paytida o'lcham to'g'ri qayta hisoblanadi (klaviatura ochiq holda).
- [ ] Emoji paneli va tahrirlash sahifasi (✂) — har darajada oyna balandligi sakramaydi (D-019): harflar ↔ emoji ↔ tahrirlash
      almashganda ilova kontenti siljimaydi. Raqamlar paneli (telefon maydoni) ham shu balandlikda.
- [ ] Bosilgan harf ko'rinishi va variantlar oynasi: XL'da harf kattaroq, yuqori qatorda (raqamlar qatorisiz `q`) oyna kesilmaydi;
      Kiçik'da harf tugmadan katta ko'rinmaydi.
- [ ] Bo'sh joyda surish va ⌫ dan surish — XL va Kiçik'da ham bir xil masofada boshlanadi (14dp / 9dp / 24dp).
- [ ] Bir qo'l rejimi + Juda katta: ⇄ ⤢ doiralari sig'adi, tugmalar ustma-ust tushmaydi.
- [ ] TalkBack: o'lchamni almashtirib klaviaturani oching — barmoq bilan surib o'rganishda ramka tugma ustida (eski joyda emas);
      tugma nomlari o'zgarmagan.
- [ ] Uzc (12 ustun) 320–360dp kenglikda Juda katta: harflar sig'adi (kichraytirish sikli), yorliqlar `?123`/`ABC` kesilmaydi.
- [ ] Sozlama noto'g'ri qiymat (`adb shell` bilan `key_size=9`) — Örta kabi ishlaydi, sozlash ekrani "Örta" ko'rsatadi.

### Summa/son so'z bilan (1.4.0)
- [ ] Telegram: `1250000` → takliflar o'rnida `[bir million ikki yuz ellik ming | (…) söm]`; chap → `bir million ikki yuz ellik ming `,
      o'ng → `1250000 (bir million ikki yuz ellik ming) söm `. Bo'sh joy bosilsa — oddiy takliflar qaytadi.
- [ ] `?123` sahifasidan yozilgan raqamda ham chiqadi; gap boshida `1500` → chap `Bir ming beş yuz`.
- [ ] `350000,50` → faqat `(…) söm` (butun qator) → `(uç yuz ellik ming) söm 50 tiyin`.
- [ ] Русский: `21001` → `двадцать одна тысяча один` · `(…) сум`; Ўзбекча: `2026` → `икки минг йигирма олти`; English: `1250`.
- [ ] Chiqmasligi kerak: `8600 1234 5678 9012`, `+998901234567`, `90 123 45 67`, `26.10.2026`, `10:30`, `ali1990`, `12`, `007`.
- [ ] Parol maydonida, email/URL maydonida, takliflar o'chiq bo'lsa, telefon/raqam paneli maydonlarida — chiqmaydi.
- [ ] 360dp ekranda `999999999999999` — chap matn kichrayadi, sig'masa `…`; bosilganda to'liq matn yoziladi.
- [ ] TalkBack: chap zona so'zlarni aytadi, o'ng — "Söm bilan qöşiş"; ikki marta bosish ishlaydi.
- [ ] TalkBack: raqam o'zgarganda (`1250` → `12500`) yangi so'zlar aytiladi (eski tugun qolmaydi); kasrda faqat bitta tugun
      (o'ng), chap zona fokuslanmaydi. English'da o'ng tugma nomi — tekshiring (`( … )` söm qo'shmaydi).
- [ ] Kursor raqam O'RTASIDA (`1250|000` — kursorni barmoq bilan qo'ying): nima chiqadi? Chap bosilsa `…ellik 000` qolmasligi kerak.
- [ ] Matn belgilangan (`1250000` ni belgilang) — raqam holati chiqmaydi; belgilash olinsa — qaytadi.
- [ ] Belgilar 2-sahifasida (sym2) raqamdan keyin ham chiqadi; tahrirlash panelida (✂) chiqmaydi.
- [ ] Ko'rsatilgandan keyin matn tashqaridan o'zgarsa (masalan ilova maydonni tozalasa) — bosish hech narsa qilmaydi, oddiy takliflar qaytadi.
- [ ] Chap/o'ng bosilgandan keyin: inkognito/oddiy rejimda raqam so'zlari shaxsiy lug'atga tushmasligi (keyingi `bir` yozilganda
      `million` bashorat qilinmasligi); Shift bir martalik bo'lsa — o'chadi; avto-katta harf to'g'ri.
- [ ] Raqam holatida klaviaturani yopib, parol maydonini oching — raqam tugmasi ko'rinmaydi (eski holat qolmaydi).
- [ ] Telefon raqamini qo'lda bo'shliq bilan yozish: `90 123` paytida vaqtincha `töqson ming bir yuz yigirma uç` chiqishi qabul qilinadimi.

### Aqlli tegish (1.5.0 F2)
- [ ] `kito` yozib, barmoqni `b` va `n` orasiga (n tomonga yaqin) qo'ying → `b` (preview ham `b`, tebranish bitta); `n` markaziga
      aniq bosilsa — `n` yoziladi (langar). Uzoq bosish variantlari (`n` → `ñ`) hal qilingan tugma bo'yicha ochiladi.
- [ ] Hal qilingan tugmada barmoqni ozgina qimirlatish — boshqa harfga "sakramaydi"; aniq boshqa tugmaga sirpantirilsa — o'sha (oddiy).
- [ ] ⌫ bilan harf o'chirilsa — shu so'z oxirigacha chegara bosishlari oddiy eng yaqin tugma; bo'sh joydan keyin yana yoqiq.
- [ ] Parol, email, URL, raqam maydonida va inkognito (Chrome yashirin tab) — oddiy eng yaqin tugma (chegaraga bosib tekshiring).
- [ ] Sozlash → Yoziş → "Aqlli tegiş" o'chirilsa — oddiy eng yaqin tugma; yoqilsa — qaytadi (klaviaturani qayta oching).
- [ ] Bir qo'l rejimi (chap/o'ng) va Kiçik/Juda katta o'lchamda: chegara bosishlari to'g'ri tugmaga (geometriya `positionKeys` dan).
- [ ] Tez ikki barmoqli yozish (`POINTER_DOWN`): har bosish alohida hal qilinadi, harflar tushib qolmaydi.
- [ ] Ўзбекча (12 ustun, ҳ/ғ chetda), Русский, English — chegaralar; "Kirillda yozib lotinda" rejimida dekoder o'chiq (paket tili ≠ joylashuv).
- [ ] TalkBack: teginib o'rganishda tugma nomlari o'zgarmagan, ikki marta bosish — o'sha tugma (dekoder TalkBack yo'liga tegmaydi).
- [ ] Kechikish: bosishdan preview gacha sezilarli farq yo'q (Android 5, 8, 15; `adb shell setprop debug.hwui.profile true` bilan
      kadr vaqti — o'chiq/yoqiq solishtiring).
- [ ] Diskka hech narsa yozilmaydi: 200 harf yozib, `adb shell run-as uz.yangialifbo.keyboard ls -la files no_backup shared_prefs` —
      yangi fayl yo'q, `sozlamalar.xml` da faqat `touch_model`.
### Apostrofsiz yozuvni tiklash (1.5.0 F1)
- [ ] Özbekça: `togri` yozing → o'rtada qalin `töğri`, yon joyda `tori` (tuzatish) yoki davom; bosilsa `töğri ` yoziladi.
- [ ] `Togri` (gap boshida) → `Töğri`; `ozbekis` → takliflarda `Özbekiston`, `Özbekistonda`; `mano` → `maʼno` (tutuq yoqiq bo'lsa).
- [ ] `xayot` → `hayot`; `hursand` → `xursand`; `tugilgan` → `tuğilgan`; `yoq` → `yöq`.
- [ ] Ўзбекча: `кандай` → `қандай`, `булади` → `бўлади`, `хам` → `ҳам`.
- [ ] Chiqmasligi kerak: `ota`, `bor`, `son`, `oq`, `xat`; gap o'rtasida `Mars`, `Roza`; `VAZ`; Русский/English klaviaturada.
- [ ] `yoq` ni 2 marta takliflarsiz yozib bo'sh joy bosing (o'rganilsin) → keyin `yoq` da `yöq` taklif qilinmaydi.
- [ ] Sozlamada "tuzatish" o'chirilsa — tiklash ham yo'q; parol/email maydonida takliflar baribir yo'q.
- [ ] Til almashgandan keyin (🌐) birinchi takliflar kechikmaydi (indeks fonda quriladi, eski telefonda ~1 s gacha).

### Pastki qator va bo'sh joyni bosib turish (1.5.1, D-042)
- [ ] Özbekça: 3-qator `⇧ z x c v b n m ç ⌫` (⇧ va ⌫ keng), pastki qator `?123 , . [bo'sh joy] ' ş ⏎`; 🌐 tugmasi yo'q.
      Raqamlar qatori bilan/usiz, landshaft, bir qo'l (chap/o'ng), Kiçik/Juda katta o'lchamda — tugmalar kesilmagan, ş va ' tor emas.
- [ ] Ўзбекча/Русский/English: pastki qator `?123 , . [bo'sh joy] ъ/' ⏎`, bo'sh joy kengroq.
- [ ] Bir nechta til yoqiq: bo'sh joy o'ng yuqori burchagida 🌐; bosib turish (~0,35 s) — til **bir marta** almashadi
      (barmoqni qo'yib yubormay ushlab tursa ham qayta almashmaydi), qo'yib yuborilganda bo'sh joy yozilmaydi.
- [ ] Faqat bitta til yoqiq: burchakda 🌐 yo'q; bosib turish — klaviatura tanlash oynasi.
- [ ] Belgilar (?123), qo'shimcha belgilar, tahrirlash, raqamlar/telefon/sana paneli: bo'sh joyni bosib turish — tanlash oynasi, til almashmaydi.
- [ ] Bo'sh joyda darhol suring (bosib turmasdan, < 0,35 s ichida 14dp dan ko'p) — faqat kursor siljiydi, til almashmaydi.
      Avval ~0,3 s ushlab, keyin surish — kursor (til almashmasligi kerak). 0,35 s dan keyin surish — til almashgan, kursor siljimaydi.
- [ ] "Bo'sh joyda kursor" sozlamasi o'chiq: bosib turish — til almashadi; bo'sh joydan boshqa tugmaga sirpanish — o'sha tugma.
- [ ] Nuqtani bosib turish — `? ! … :`; vergulni bosib turish — emoji paneli; `'` ni bosib turish — `ʼ ‘ ’` (o'zbek), `"` (English).
- [ ] ş: bir bosishda yoziladi, Shift bilan — `Ş`; `s` ni bosib turish — `ş` ham ishlaydi; `sh` → `ş` almashtirish o'zgarmagan.
- [ ] Aqlli tegish: ç ning pastki chetiga bosish (`maşina` o'rtasida) — ş chiqishi mumkin, ç markazi — doim ç; ş ning o'ng cheti — Enter emas.
- [ ] TalkBack: bo'sh joy "Böşliq, bosib turilsa — til" deb aytiladi; ikki marta bosib ushlab turish bilan til almashadimi —
      **tekshiring** (virtual tugunlarda `ACTION_LONG_CLICK` yo'q; almashmasa — TalkBack foydalanuvchisida til almashtirish yo'li yo'q).
- [ ] Parol maydonida: burchakda 🌐 ko'rinadi, bosib turish tilni almashtiradi, yorliq "🔒 Parol" qoladi.
