# Sinash

Bog'liq: [[ARCHITECTURE]] · [[CHANGELOG]]

## Avtomatik testlar
```sh
sh tools/run_tests.sh      # 24 ta to'plam, faqat JDK kerak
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
| `SuffixesTest` | 1.6.0 F1 qo'shimchali shakllar: `uz_suffixes.txt` (sarlavhadagi sha256 = hozirgi `uz_words.txt`, `TABLE_STEM_FREQ`, 4 maydon, N\|V, sanoq > 0, qat'iy tartib, ≤ 3000 qator, ≤ 40 KB), har zanjir `UzMorph` qoidalarida (Python ↔ Java), buzuq qator/tartibsiz kirish; `complete`: `universitetlarimizd`, `olmas → olmasi` (`olmai` yo'q), `kitobi` (`kitobsi` yo'q), k→g/q→ğ (`qişloğimizd`, `yurag → yuragi`, `qişloqimiz`/`qişloğlar` yo'q, `huquqi` qoladi), fe'l (`yaratayotg → yaratayotgan`, `ol(moq) + ib`), 2 harfli o'zak (`tomnidan`), `MIN_STEM_FREQ` chegarasi, kalit < 4, ≤ 24 harf, n/exclude/takrorsiz/prefiks, null; qo'shimchali uzun o'zak (`telefonimgi` yo'q); `wellFormed` (`jamiyati/sudi/saylovi` ✔, `builan/ularniing/majvud` ✘); qo'shimchalar tartibi (2026-10-27): `follows` (ravishdosh/`-moqda` dan keyin faqat shaxs, sifatdosh + `li` yo'q), `verbTail` (`-moq` lug'atda bor/yo'q — natija bir xil; `ajoyib` f ≥ `GERUND_FREQ`; `talab`/`kitob`/`organ` — ot qoladi), linguist misollari `olibn/bilib/kelib/körib/borayotganl/yaşayotganl` — yomon shakl yo'q, `bilibman/kelibdi/olibdi/köribdi/borayotganlar/borayotganini` bor, `analyzable` ham; jadval qatorlari `follows` bo'yicha ham tekshiriladi; `corrections` (`sudi` — yo'q, `xayotga → hayotga`, `builan → bilan`, `bizing → bizning`, `suffixGuard=false` — 1.5.2); `predict` — 2000 prefiksda 1.5.2 natijasi o'zgarmaydi (faqat bo'sh o'rinlar), `contextRank` — o'zgarmaydi, bosh harf, `qizilli`; uzc/ru/en/yengil paket/fayl yo'q — `suffixes = null`; soxta blocklist (qo'pol o'zak + qo'shimcha); kelishik oxiri va buyruq (1.8.0: `taksigani`, `yuboringni` yo'q, jadvalda `ga+lar` yo'q); tezlik (`load` < 30 ms, `complete` o'rtacha < 0.2 ms, maksimum < 3 ms), xotira < 300 KB |
| `SpaceSplitTest` | 1.7.0 F2 tushib qolgan bo'sh joy: `salomqalaysan` (sintetik), qo'shni harf (`b`, `n` ✔, `a` ✘), bigramli bo'linish birinchi, MIN_FREQ/f=0, MIN_PART/MIN_LEN, chetida apostrof, `wellFormed` o'ng bo'lak; `spaceNeighbors` ⊂ `Lang.rows[2]` va `Layouts` böşliq oralig'ida (4 til); haqiqiy uz paketi (`olibkeldim` o'rtada, `olibnkeldim`, gap boshi `Olibkeldim`); bo'linmaydi (`kitobxon`, `salomla`, `universitetlarimizda`, gap o'rtasida `Abdulaziz`, `PDF`, `ali1990`, KATTA); tartib tuzatish → bo'linish; qo'pol/yashirilgan bo'lak, shaxsiy ≥ 2; `display` (bosh harf, tutuq ʼ, atoqli ot, tiklash qilmaydi); `spaceSplit=false`; tezlik (o'rtacha < 0.1 ms, p99.9 < 1 ms) |
| `UiTest` | 1.3.0: har joylashuvdagi har tugmaning TalkBack nomi, parolda harf aytilmasligi, maxsus nomlar takrorlanmasligi, parolda Nusxa/Kesiş o'chiq; har kod uchun `describe`/`disabled` (noma'lum kod → null), bir qo'l tugmalari, uzc/ru harflari, `TOOL_NAMES` ↔ `CandidateView.TOOL_*` tartibi (manbadan); joylashuvlar (uz/ru/en ± raqamlar qatori, sym, sym2, edit): qatorlar, kengliklar, `alt == more[0]`, variantlar; mavzular kontrasti va id'lari |
| `LetterModelTest` | 1.5.0 F2 harf modeli: `*_letters.txt` formati (4 til: sarlavha, har kontekst bir marta, faqat alifbo harflari, sonlar > 0, ≤ 80 KB); yig'indi 1 ± 1e-4 (1000 tasodifiy kontekst, alifbodan tashqari belgi); raqam/defis — so'z boshi; ko'rilmagan kontekst → quyi daraja (kichik model bilan aniq qiymat); `^` so'z boshi; katta harf, `ʼ`; `kito → b`, `assal → o`, `s → h ≫ g` (sh odati), uzc `кито → б`, ru `сегодн → я`, `спасиб → о`, en `th → e`; `LanguagePack` (load — bor, loadLight — yo'q, fayl yo'q — qolgani ishlaydi); buzuq fayl; yuklash < 30 ms, `next` < 0.02 ms, xotira < 300 KB |
| `LayoutSwapTest` | 1.6.0 F2 noto'g'ri joylashuv: joylashuv `Layouts` dan = `Lang.rows`, pastki qator (`' ş` ↔ `ъ`), ö↔х ğ↔ж ç↔б '↔ъ, yetmaydigan tugmalar; `ghbdtn` (EN/UZ→RU) = [привет], `ыфдщь` (RU→UZ/EN) = [salom], `ещырлуте` → `Toşkent`, `Ghbdtn` → `Привет`; kengaytma `çjr` ∋ срок (decide — eng ko'p ishlatiladigani), `cş` ∋ сыр; `öjhjij` → хорошо, `ğtkfnm` → желать; `sfylfq` → қандай; uz o'zak+qo'shimcha (`kitoblarimizdagi`), en'da — yo'q; raqam/belgi/`э` → bo'sh, ≤ 8 nomzod; `crossScript`; null holatlar (lug'at so'zi, davomi bor, < 3 harf, KATTA, raqam, shaxsiy); 4 fayl: xesh to'qnashuvi yo'q, hajm, qo'pol so'z yo'q (o'z `Blocklist` i), qaytma (8 juft), o'z tilidagi top-2000 so'z hech qachon almashmaydi; `load` < 50 ms, `decide` < 0.05 ms, xotira < 200 KB |
| `TouchDecoderTest` | 1.5.0 F2 ehtimoliy tegish: har tugma markazi → o'sha tugma (4 til × 200 prior); langar ichida (20 000 bosish, prior boshqa harfga 1) — o'zgarmaydi; `b|n`, `q|w` chegarasi; tekis prior — eng yaqin; alifbo → tugma tartibi; `prior = null` — 10 000 bosishda 100% eng yaqin; 1.5 tugmadan uzoq harf tanlanmaydi; harf bo'lmagan tugma o'zgarmaydi; `undoInWord` → `wordBoundary` gacha eng yaqin; siljish (+0.2·h, 300 bosish ±10%, n ≤ 800, juda uzoq bosish e'tiborsiz, `resetOffsets`), siljish dekoderda ishlaydi; `record`/⌫/`setLearn(false)`/> 24/`dropPending`/`setKeys`; uzc 12 ustun (ҳ, ғ, э qo'shnilar); manba: `java.io.File`, `SharedPreferences`, `FileOutputStream`, `java.net`, `Log.` yo'q; `resolve` < 0.02 ms |
| `EmojiSearchTest` | 1.6.0 F3 emoji qidiruvi (va `emoji_search_*` jadvali: format, ≤ 150 KB, canonical, blocklist, 1–6 emoji, 🖕 yo'q, o'chirilgan mosliklar, `o'pich` → 😘, `qizil yurak` → ❤️): `normalize` (`O'PICH`→öpiç, oʻ, bo'sh joylar, tinish belgilari, uzc `юрак`→yurak, ru ё→е, en, ≤ 24 belgi), `fold` (ö ğ ş ç, ' ʼ); `yurak`[0] = `lookup`; prefiks (`yur`, `tab`, `kulgi`); fold (`ozbek` → 🇺🇿, `opis`/`o'pish` → 😘, `opich` = öpiç, `qo'l` = qöl); o'zak (`uxlaş` → 😴, < 4 harf — yo'q); uzc `юрак`; kesishma (`qizil yurak` = `yurak qizil`, bo'sh — natijasi bor eng uzun so'z); `qwzx` bo'sh; bo'sh so'z → oxirgilar ≤ 6; kw null; 1 harf — faqat aniq kalit; filtr; oxirgilar o'z darajasida birinchi; takrorsiz, ≤ n, faqat `emoji.txt` (3 til, ~30k so'rov); ru `серд`, en `hea`/`fire`; D-037 da olib tashlanganlar (`kör`, `ölim`, `xotin`, `man`, `yoğ` …) chiqmaydi; `lowerBound` chegaralari; tezlik (1003 prefiks: o'rtacha < 1 ms, maks < 5 ms) va xotira < 0.5 MB |
| `EmojiSearchEdgeTest` | 1.6.0 F3 chekka holatlar: n = 0 / manfiy / 1000 (aynan MAX_RESULTS; kichik n — katta n natijasining boshi); bo'sh va faqat izohli jadval; apostrof/bo'sh joy/emoji/raqamdan iborat 19 g'alati so'rov × 4 til — istisno yo'q, chetda va ikki bo'sh joy yo'q; tutuq turlari (`aʼzo`, `a’zo`, `azo` → 🫀; `mash'al`, `mashal` → 🔦); uzun so'rov (≤ 24, uzc ko'chishi), 8 so'zli kesishma; uzc aralash (`юрак yurak`, `o'pich`, `Ўзбек` → 🇺🇿); ru ё; lang null; takror so'z, uch so'z kesishmasi, 1 harfli so'z; filtr hammasini rad etsa; oxirgilardagi null/bo'sh/takror, begona emoji qo'shilmaydi, daraja ichida ko'tarilish; holatsizlik (o'zgarmas ro'yxat, oldingi so'rovlar ta'sir qilmaydi, qaytgan massiv nusxa); 400 ko'p so'zli tasodifiy so'rov — ≤ n, takrorsiz |
| `TextRestorerTest` | 1.7.0 F1 butun matnni tiklash: `ozbekiston togri` (changed 2, bosh harf), bigram (`Gap yoq` → yöq, `bir oz` qoladi), o'ng kontekst (`yol tanladi` → yöl, yolg'iz `yol` qoladi), `KEEP_BONUS` (f 10 / 40 qoladi, 10 / 60 o'zgaradi), belgi olinmaydi (`şox`, `maʼno`), tutuq (`mano` → maʼno / ma'no), atoqli ot (`Roza` gap o'rtasida/verguldan keyin qoladi, gap boshida/nuqtadan keyin tiklanadi, `Ozbekiston` → Özbekiston), tegilmaydi (`VOZ`, `oli1990`, `@ozod`, `#togri`, `www.togri.uz`, email, `https://…`, `togri_ozod`; `2-togri` — tiklanadi), shaxsiy/qo'pol, ajratgichlar bayt-bayt (`,  `, `!\n\n`, `« » — … \t`), vergul kontekstni uzadi, defis uzmaydi, uzc (`кандай ахвол`, `Малумот` → Маълумот), `map` (o'zgarishsiz — identik, `mano tort` → map(5)=6, so'z ichida — so'z oxiri, matn oxiri), `mostlyScript`, `MAX_CHARS`, indeks yo'q; haqiqiy uz/uzc paketlari (ROADMAP misollari, eski lotin tanlovi `oʻzbek`), 1000 so'z < 50 ms, vaqtinchalik ajratish < 1 MB |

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
- [ ] 1.7.0 F1: Telegram'da ~2000 belgilik apostrofsiz xabar (`ozbekiston togri yol tanladi, gap yoq...`) → "Aa" → so'zlar tiklanadi,
      maslahat `N söz tiklandi · ⌫ — qaytariş`; Android 5 telefonda ≤ 300 ms; darhol ⌫ — asl matn; kursor o'sha so'z yonida qoladi
      (matn o'rtasida turgan bo'lsa ham). Ўзбекча faol: `Кандай ахвол` → "Aa" → `Qanday ahvol`; bosib turib → Ўзбекча → `Қандай аҳвол`.
      "Eski: oʻ sh": `ozbek` → `oʻzbek`. Ru/en faol — faqat o'girish (tiklash yo'q). Inkognito maydonda ham ishlaydi, hech narsa o'rganilmaydi.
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

### Butun matnni tiklash: oflayn baholash (1.7.0 F1, 2026-10-27)
`tests/TextRestoreEval.java` (`run_tests.sh` ga kirmaydi). Leipzig `uzb_community_2017`, **faqat D-041 ajratilgan qismi** (gap
raqami % 25 == 0, n-gramga kirmagan; 10 925 gap), kirill → yangi lotin, 3 urug' × 2000 gap. Butun gap buziladi va bir martada
`TextRestorer.restore` (Viterbi) — "greedy" bilan solishtiriladi (har so'zga `Predictor.restorations` top-1, chapdagi so'zlar
allaqachon tiklangan, faqat skeleti teng variant).
```
java -cp <CORE + TextRestorer> uz.yangialifbo.keyboard.TextRestoreEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt 2000 1,2,3 25
```
| Ssenariy | Ta'sirlangan | M1 hammasi | M1 lug'atda | M1 korpusda f≥1 | M2 yolg'on | M3 hammasi | M3 lug'atda yo'qsiz | M4 (lug'atda) |
|---|---|---|---|---|---|---|---|---|
| A: ö→o ğ→g, ' tushgan | 12 236 | 76.9% | 91.7% | **96.0%** | **0.37%** | 14.3 → 3.6% (−74.6%) | 12.3 → 1.3% (−89.1%) | −0.13 pp |
| B: A + 20% x↔h | 14 236 | 76.3% | 91.6% | 96.0% | 0.32% | 16.6 → 4.2% (−74.7%) | 14.2 → 1.5% (−89.7%) | −0.11 pp |
| C: uzc (faqat ma'lumot) | 28 728 | 92.1% | 97.1% | 97.1% | 0.57% | 33.5 → 3.0% (−91.0%) | 32.4 → 1.3% (−95.9%) | +0.15 pp |

Tezlik (M5): 10–15 ms / 1000 so'z (uz, kompyuter yuklanmagan; parallel yig'ishlar paytida 27–37 ms), uzc 20–25 ms;
`TextRestorerTest` sintetik 1000 so'z — 10–13 ms, vaqtinchalik ajratish ~735 KB.
**Qabul (ROADMAP):** A M1 ≥ 94% — faqat "to'g'ri shakli korpusda f≥1" maxrajida (96.0%); lug'atda bor maxrajida 91.7%: tiklanmaganlarning
54% i lug'atda f=0 so'z (indeks olmaydi — D-015), 15% i gap o'rtasidagi bosh harfli so'z lug'atda kichik harf bilan (`Örta Osiyo`,
atoqli ot qoidasi), 30% i ikki ma'noli juft (`som/söm`, `olim/ölim`, `toq/töq`). Ta'sirlangan so'zlarning 16% ining to'g'ri shakli lug'atda
umuman yo'q (`özgarişlarning`, `qömitasining`) — shuning uchun M3 hammasida −74.6% (mezon −85% — lug'atda yo'q so'zlarsiz −89.1%).
M2 ≤ 0.4% ✔ (yolg'onlarning ko'pi korpusdagi o'z xatosi: `xar → har`, `xozirgi → hozirgi`, `axvol → ahvol`). B M1 ≥ 90% ✔ (lug'atda).
**M4 bajarilmadi:** Viterbi = greedy (−0.1 pp uz, +0.15 pp uzc). O'ng kontekst yutgan joylar bor (`tort → tört`, `ot → öt`, uzc `куз →
кўз`, `булар → бўлар`), lekin n-gram siyrak (kontekstga ≤ 16 davom). Sozlash (1 urug'): `+1` o'rniga `+0.5` — +0.09 pp; KEEP 3 — +0.4 pp,
yolg'on o'zgarmaydi; hech biri +0.5 pp ga yetmadi — spetsifikatsiya qiymatlari qoldirildi. Spetsifikatsiyadan bitta farq: `KEEP_BONUS`
faqat korpusda uchragan (f > 0) yozilgan shaklga (Predictor.restorations bilan bir xil: f0 = 0 da nisbat talab qilinmaydi) — aks holda
lug'atda yo'q yozuv (`qöşilişi` → `qoşilişi`) variantni to'sardi: M1 63.7% → 76.9%.

### Noto'g'ri joylashuvda yozilgan so'z: oflayn baholash (1.6.0 F2, 2026-10-26)
`tests/SwapEval.java` (`run_tests.sh` ga kirmaydi — korpus repoda yo'q). Faqat o'qitishda ishlatilmagan gaplar (D-041): uz/uzc —
Leipzig `uzb_community_2017` gap raqami `% 25 == 0` (11 244 gap; uz — kirill → yangi lotin), ru/en — Tatoeba `% 50 == 0`
("raqam<TAB>gap" fayli bz2 dan Python bilan ajratildi: ru 24 767, en 40 543 gap). 3 urug' × 2000 so'z (R) / 2000 gap (FP).
```
javac -encoding UTF-8 -d /tmp/ev <CORE> $K/Layouts.java $K/UzMorph.java $K/LayoutSwap.java tests/SwapEval.java
java -cp /tmp/ev uz.yangialifbo.keyboard.SwapEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt ru_hold.txt en_hold.txt 2000 1,2,3 8
```
**R** — mo'ljallangan tilning so'zi (≥ 3 harf) faol til joylashuvida tugma joyi bo'yicha "yozildi" (uz joylashuvida `Engine`
almashtirishi ham; o'zbekcha ş boshqa joylashuvda `sh` deb yoziladi) → `decide` to'g'ri so'zni qaytardi. "Qamrovda" — yetmaydigan
tugmasi yo'q so'zlar ichida (qamrov alohida); "bo'sh joydan keyin" — so'z tugagach (faqat lug'at tekshiriladi); "yozish oxirida" —
oxirgi harfdan keyin, davomi bor bo'lsa ko'rsatilmaydi. **FP** — to'g'ri yozilgan gaplarda (ismlar, lug'atdan tashqari shakllar
bilan) faol til = shu til, maqsad — boshqa yozuvdagi barcha tillar.

| Juft (maqsad@faol) | Qamrov | **R** bo'sh joydan keyin | R yozish oxirida | Noto'g'ri so'z | Ro'yxatda | R (ro'yxatdagi) |
|---|---|---|---|---|---|---|
| ru@uz | 91.2% | **82.2%** | 78.5% | 0.0% | 82.7% | 99.4% |
| ru@en | 70.9% (х ъ ж э б ю yo'q) | **80.2%** | 78.8% | 0.0% | 83.3% | 96.3% |
| uz@ru | 99.2% | **83.4%** | 83.2% | 0.0% | 70.8% | 99.6% |
| en@ru (mezon ≥ 75%) | 100% | **93.2%** | 86.9% | 0.0% | 94.2% | 99.0% |
| uzc@uz | 83.9% (ҳ э ғ ю yo'q) | **80.6%** | 79.8% | 0.0% | 81.0% | 99.5% |
| uz@uzc | 99.2% | **83.5%** | 82.4% | 0.0% | 70.8% | 99.9% |

| Faol til | So'zlar | FP: tugagan so'z | FP: yozish davomida (prefiks ham) |
|---|---|---|---|
| uz | 84 503 | 0 (0.000%) | 10 (0.012%) |
| uzc | 84 503 | 5 (0.006%) — `Ашт → Fin`, `Авф → Fda`, `Сив → Cbd` (qisqartmalar) | 18 (0.021%) |
| ru | 34 300 | 0 | 1 (0.003%) |
| en | 45 928 | 0 | 0 |

**Qabul mezonlari** (R ≥ 80%, en maqsadida ≥ 75%; FP ≤ 0.1%; `updateSuggestions` +≤ 0.2 ms; APK +≤ 220 KB) — **bajarildi**,
R "bo'sh joydan keyin" bo'yicha (taklif so'z tugagach albatta chiqadi); "yozish oxirida" ru@uz/ru@en/uzc@uz 78.5–79.8% — qisqa so'zlar
faol tilda davomga ega (`xnj` → что: uz'da `xnj…` yo'q, lekin `tot` → ещё — uz `tot` so'z; `еру` → the — ru `ерунда`), ular bo'sh joydan
keyin chiqadi. ru@en va uzc@uz chegaraga yaqin (80.2%, 80.6%); asosiy yo'qotish — ro'yxatda yo'q so'zlar (top 15 000 dan tashqari).
`decide` o'rtacha 0.015–0.023 ms (3 mln chaqiruv, JVM), `LayoutSwapTest` sintetik 0.002 ms.

**Sozlash (halol):** spetsifikatsiyadagi top 15 000 bilan uz maqsadida R faqat 66.2% edi — ro'yxat Leipzig so'zlarining 66.5% ini
qamraydi (agglyutinativ til; ro'yxatdagilar 99.6% tiklanadi). Qadamlar: (1) so'z tugagach davom tekshirilmaydi (ru@uz 78.5 → 82.2%,
en@ru 86.9 → 93.2%); (2) uz maqsadida o'zak (ro'yxatda) + qo'shimchalar zanjiri (`UzMorph.analyzable`, ≥ 5 harf) — 66.3 → 79.7%,
FP o'zgarmadi; (3) uz ro'yxati 15 000 → 20 000 / **22 000** / 25 000: R 82.6 / **83.4** / 84.6%, fayl 113 / **124** / 142 KB —
22 000 tanlandi (APK chegarasi: 25 000 da siqilgan assets 215 KB + kod > 220 KB). FP hamma variantda bir xil. `MIN_LETTERS = 4`
yoki top 5000 kerak bo'lmadi (FP 0.1% dan ancha past).
**Hajm:** `swap_uz` 124 KB, `uzc` 119 KB, `ru` 109 KB, `en` 80 KB (har biri ≤ 150 KB); APK ichida siqilgan 63 + 53 + 52 + 44 = 211 KB;
debug APK 8 111 736 → 8 333 037 bayt (+216 KB, asosiy repodagi 1.5.2 yig'masiga nisbatan). Xotira: uz 172 KB, boshqalari 117 KB;
bir vaqtda ko'pi bilan 2 til (uz faol: ru + uzc = 234 KB; ru faol: uz + en = 289 KB). `Words.load` 2–7 ms (JVM).
**Cheklovlar:** ru/uzc ning yetmaydigan tugmalari (en'dan х ъ ж э б ю; uz'dan ҳ э ғ ю; ru'dan э ю) bo'lgan so'z — taklif yo'q;
ё → е ko'rinishda (`всё` → `все`); uzc FP o'lchovi biroz optimistik (ajratilgan gaplar uzc so'z sanog'iga kirgan, D-041).
### Qo'shimchali shakllar: oflayn baholash (1.6.0 F1, 2026-10-26)
`tests/SuffixEval.java` (`run_tests.sh` ga kirmaydi — korpus repoda yo'q). Leipzig `uzb_community_2017` → yangi lotin
(`Transliterator`), faqat D-041 da ajratilgan gaplar (raqami `% 25 == 0`, havza 10 925 gap), 3 urug' × 2000 gap, 85 740 so'z.
Baza = 1.5.2 (`sfx = null`); `suffixComplete` va `suffixGuard` alohida va birga.
```
javac -encoding UTF-8 -d /tmp/ev <CORE, UzMorph va Suffixes bilan> $K/SpellLogic.java tests/SuffixEval.java
java -Xmx2g -cp /tmp/ev uz.yangialifbo.keyboard.SuffixEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt 2000 1,2,3 12
```
M1: lug'atda yo'q so'zlar 17.1%, ulardan **54.7%** (barcha so'zlarning 9.36%) — to'g'ri tuzilgan (`wellFormed`).

| Metrika | Baza (1.5.2) | suffixComplete | suffixGuard | **Ikkalasi (yoqildi)** | Mezon |
|---|---|---|---|---|---|
| M2 to'ldirish top-3 (o'zak + 1 / + 2 harf; 7 214 / 4 447 sinov) | 0% | 38.8% | 0% | **40.6%** (38.7 / 43.5%) | ≥ 30% ✔ |
| M3 KSR (barcha so'zlar) | 29.04% | 30.32% | 29.05% | **30.37% (+1.33 pp)** | ≥ +0.8 pp ✔ |
| M3 2 harfdan to'ldirish top-3 | 24.42% | 24.42% | 24.42% | **24.42% (0)** | regressiya ≤ 0.2 pp ✔ |
| M4 to'g'ri shaklga tuzatish taklifi (8 027 so'z) | 35.0% | 35.0% | 1.2% | **1.2% (−97% nisbiy)** | −50% ✔ |
| M5 sintetik 1-tahrir, 600 eng chastotali so'z, top-3 | 98.2% | 98.2% | 98.2% | **98.2% (0)** | ≤ −1 pp ✔ |
| M5b (ma'lumot) 601–1500-o'rindagi so'zlar, top-3 | 97.8% | 97.8% | 95.2% | 95.2% (**−2.6 pp**) | — |
| M6 `predict` o'rtacha / p95 | 0.090 / 0.360 ms | 0.088 / 0.357 | 0.086 / 0.354 | 0.087 / **0.363 ms** | p95 +≤ 0.5 ms ✔ |
| Yaratilgan takliflar korpusda uchraydi (Leipzig 1/5 gap, baholash gaplari kirmaydi) | — | 55.2% | — | 53.2% | — |
| Imlo tekshiruvi yolg'on chiziq (`SpellEval`, urug' 1/2/3) | 0.67 / 0.59 / 0.62% | — | — | 0.67 / 0.59 / 0.62% (o'zgarmadi) | — |

APK (debug, gradle): 8 111 736 → 8 123 141 bayt (toza qurish; siqilgan tarkib +11 286) (**+11 KB**, mezon +≤ 50 KB ✔). `uz_suffixes.txt` 19 KB, 933 zanjir;
`load` 2–4 ms, `complete` o'rtacha 0.02–0.06 ms, maksimum < 1 ms (10 000 prefiks), xotira ~156 KB (`SuffixesTest`).

**Qo'shimchalar tartibi (2026-10-27, `UzMorph.follows/verbTail`)** — o'sha buyruq (+ M7: wellFormed so'z oxirigacha 1–3 harf,
prefiks ≥ 4 — 1-o'rindagi taklif prefiks bilan boshlanmaydi), oldin → keyin (ikkalasi): M2 44.6 → 44.5%, M3 KSR 30.44 → 30.44%,
M4 1.2 → 1.2% (94 → 94), M5 98.2 → 98.2%, M5b 94.9 → 94.9%, M7 7.2 → 7.2%, yaratilgan takliflar korpusda 50.4 → 50.5%;
`SpellEval` yolg'on chiziq (urug' 1/2/3) 0.67/0.59/0.62 → 0.66/0.58/0.61%. Jadval 933 → 930 zanjir (`ibir`, `aban`, `tib*` —
`tar(moq)+ti+b+ni` kabi noto'g'ri tahlillar — chiqdi; `ibsiz`, `ibdir`, `man` qo'shildi). 20 000 tasodifiy prefiksda `complete`
natijasi 9 tasida o'zgardi: `ajoyib`/`ajoyibd` (ajoyibni → ajoyibdi), `öynamaganl`/`çiqqanl` (…li yo'q), `martaba` (+ni bor);
yo'qotish — `tartib` (+ni: lug'at davomlari `tartibga/tartibda` qoladi).

**Sozlash (rejadan farqi, halol):**
1. Rejadagi `MIN_STEM_FREQ = 20` bilan M2 **19.3%** (mezon bajarilmasdi), KSR +0.67 pp: lug'atda f ≥ 20 so'z atigi 3 387 ta
   (`toşkent` 14, `mahalla` 12, `jamiyat` 13). Urug' 1 × 600 gap: o'zak f ≥ 20 / 5 / 3 / 1 → M2 19.3 / 36.3 / 44.4 / 51.6%,
   KSR +0.67 / +1.14 / +1.36 / +1.64 pp. Jadval qurishdagi o'zak chegarasi rejadagidek 20 qoldi (`TABLE_STEM_FREQ` — zanjirlar
   uzunroq va tabiiyroq: f ≥ 1 bilan jadval 571 qisqa zanjirga tushdi), to'ldirishniki — **3** (yaratilgan shakllar korpusda
   uchrashi f ≥ 1 da 42.9%, f ≥ 3 da 45.7% → aniqlik qoidasi bilan 52.7%).
2. Aniqlik qoidasi: uzun o'zak o'zi qo'shimchali bo'lsa (`telefonim`, `uyimiz`), yasalgan shakl eng qisqa topilgan o'zakka nisbatan
   ham jadvaldagi zanjir bo'lsin (`telefonimgi`, `uyimizgi` yo'qoldi): yaratilgan shakllar korpusda uchrashi 45.7 → 52.7%, M2 +1.2 pp.
   k/q + unli: lug'atdagi `-i` shakllari solishtiriladi (`qişloqimiz` yo'q, `huquqimiz` bor).
3. `suffixGuard` rejadagidek (faqat skelet juftligi qoladi) M5 ni 98.2 → **94.5%** ga tushirdi (−3.7 pp, mezon ≤ −1 pp bajarilmasdi):
   chastotali so'z opechatkasi tuzilishi to'g'ri ko'rinadi (`bizing` = biz + ing, `qolan`, `uming`, `emasi`). Qo'shildi: nomzod
   f ≥ `SUFFIX_KEEP_FREQ` = 100 bo'lsa tuzatish qoladi. T = 100/200/500/1000 → korpusdagi yolg'on tuzatish 69/41/25/2 ta qoladi
   (2 813 dan), M5 dagi 27 wellFormed xatodan 27/13/4/3 tasi qaytadi. **Diqqat:** f ≥ 100 — lug'atning ~625 so'zi, ya'ni M5 to'plami
   (600-so'z chastotasi 104) bilan deyarli bir xil — M5 ni bu qoida "qurilishi bo'yicha" saqlaydi. Sozlashdan tashqari tekshiruv
   M5b (601–1500-o'rin): −2.6 pp (900 dan 23 xato endi top-3 da emas: `horing → boring`, `kirtib → kirib`, `olatda → holatda`).
   Ya'ni o'rta chastotali so'z opechatkasi qo'shimchali shaklga o'xshasa — tuzatish chiqmaydi; buning evaziga to'g'ri yozilgan
   qo'shimchali so'zlarning 34% iga yolg'on tuzatish yo'qoldi (2 719 ta). Qolgan "yolg'on" tuzatishlarning ko'pi korpusdagi haqiqiy
   xato (`boglik → boğlik`, `kungi → kuni`, `Xonga → xona`).
4. Yozilayotgan so'zda ham `suffixGuard` ishlaydi (to'g'ri tuzilgan prefiks — `qizilli` → `qizilmi/qizilni` o'rniga
   `qizillik, qizilligi`); 300 tasodifiy prefiksdan < 10% ida natija o'zgaradi (`SuffixesTest`).

Ma'lum cheklovlar: o'zagi lug'atda f < 3 bo'lgan so'zlar (`zamin`, `namoyon` emas, `aralaşuv`) to'ldirilmaydi; ot/fe'l omonimi
(`olib` → `olibni` — **tuzatildi 2026-10-27**, `UzMorph.verbTail`); lug'atda faqat 1 100 ta `-moq` shakl bor (`olmoq`, `yozmoq`,
`bormoq` yo'q) — fe'l zanjirlari faqat shu o'zaklarda; jadvalda faqat sanog'i ≥ 3 zanjirlar (`toşkentdagilarga` — `dagilarga` yo'q).

**2026-10-27 — lug'at generatori (D-047): 196 ta `-moq` fe'l, `yy` → `y` (kompyuter).** Oldin → keyin (urug' 1/2/3 × 2000 gap):

| Metrika | Oldin | Keyin |
|---|---|---|
| `SpellEval` yolg'on qizil chiziq | 0.67 / 0.59 / 0.62% | **0.57 / 0.49 / 0.52%** |
| `SuffixEval` M1 lug'atda yo'q so'zlar / wellFormed (barcha so'zdan) | 17.11% / 9.36% | 17.09% / **10.03%** |
| M3 KSR (ikkalasi) | 30.44% | **30.61%** |
| M4 wellFormed so'zga yolg'on tuzatish (ikkalasi) | 94 / 8 027 (1.2%) | 124 / 8 600 (1.4%) |
| M5 sintetik 1-tahrir, 600 so'z, top-3 | 98.2% | 98.2% |
| M5b 601–1500-o'rin, top-3 (ikkalasi) | 94.9% | 94.0% (`bormoqa`, `yaşayan` endi to'g'ri tuzilgan) |
| `bilmayapm` / `yozibd` / `qaytayapm` / `kompyuterimd` | [bilmayapmanmi] / [yozib] / [] / [] | +bilmayapman / +yozibdi / [qaytayapman] / [kompyuterimda, …] |

Bu qatorlar `SuggesterTest` va `SuffixesTest` da tekshiriladi (`kompyuter` f > 0, `olmoq…` f ≥ 1, `olmamoq` yo'q, undosh+yy+unli yo'q).

**2026-10-27 — linguist 1.7.0 tuzatishlari** (`follows`: a/di/ti/i + nisbat/-k yo'q, -k faqat di/ti/sa/mi dan keyin; `SHORT_VERB`
+ öl öp öç oç; `yuvmoq`, `öçmoq`). Lug'at manbalarsiz yangilandi (hunspell/korpus bu muhitda yo'q): joriy `uz_words.txt` ga
`build_dict.py` ning `add_extra` + `add_moq_verbs` bosqichlari va `yy_case` natijasi (2 so'z) qo'llandi — 7 qator o'zgardi
(ikkinchi marta ishga tushirish — o'zgarishsiz); `uz_ngrams`, `emoji_kw_uz`, `uzc_*` — o'zgargan so'zlar ularga kirmaydi
(tekshirildi), qayta qurilgani: `uz_suffixes` (951 → 943 zanjir), `uz_letters`, `swap_uz` (faqat sarlavha sha256). Oldin → keyin (urug' 1/2/3 × 2000 gap):

| Metrika | Oldin | Keyin |
|---|---|---|
| `SpellEval` yolg'on qizil chiziq | 0.57 / 0.49 / 0.52% | 0.56 / 0.49 / 0.51% |
| `SuffixEval` M1 wellFormed (barcha so'zdan) | 10.03% | 10.03% |
| M2 to'ldirish top-3 / M3 KSR (ikkalasi) | 43.3% / 30.61% | 43.3% / 30.61% |
| M4 yolg'on tuzatish / M7 qisqartiruvchi tuzatish | 124 (1.4%) / 7.0% | 124 (1.4%) / 7.0% |
| M5 / M5b top-3 | 98.2% / 94.0% | 98.2% / 94.2% |
| Lug'atda yo'q tokenlar (ajratilgan qism, 69 345) wellFormed | 47.94% | 47.89% |
| `adaşd` / `öpib` / `yuvyapm` | […, adaşdin] / [ötib, öqib, öpiş] / [] | [adaşdi, adaşdik, adaşdim] / [öpibdi, öpibsiz, öpibman] / [yuvyapman, …] |
### O'zbek lug'ati va chat to'plami: oflayn o'lchov (1.8.0, linguist T1–T5, D-051, 2026-10-27)
**Chat to'plami** `tests/data/chat_uz.txt` — 200 kundalik chat gapi (yangi alifbo, tinish belgisiz), seed'ni ko'rmagan agent
yozgan; `tools/seed_phrases.txt` bilan to'liq gap va 4 so'zli bo'lak bo'yicha **kesishmaydi** (seed o'zgarsa qayta tekshiring —
yangi alifboga o'girib, so'zlar ketma-ketligi bo'yicha). `chat_uzc.txt` — xuddi shu gaplar `Transliterator.toCyrillic` bilan.
**Leipzig tuzog'i:** `PredictEval uz/uzc` ga ajratilgan qismning (raqam `% 25 == 0`) **faqat kirill** gaplari beriladi (lotin
yarmi uzc'da hech qachon topilmaydi): kirill harflari lotindan 5 baravar ko'p bo'lgan qatorlar, 12 765 gap.

```sh
# kirill holdout: python — raqam%25==0, kirill > 5 × lotin harf → lz_cyr_hold.txt (faqat gap matni)
java -cp <CORE> uz.yangialifbo.keyboard.PredictEval app/src/main/assets uz lz_cyr_hold.txt 2000 1
java -cp <CORE> uz.yangialifbo.keyboard.PredictEval app/src/main/assets uz tests/data/chat_uz.txt 200 1
java -cp <CORE> uz.yangialifbo.keyboard.PredictEval app/src/main/assets uzc tests/data/chat_uzc.txt 200 1
# lug'at (hunspell'siz): YA_LEIPZIG — bosh harf qoidasi (T1), berilmasa qo'llanmaydi
YA_LEIPZIG=E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt python tools/build_dict.py --fix app/src/main/assets/uz_words.txt \
  tools/.cache/uz_uz_UZ.dic app/src/main/assets/uz_words.txt tools/.cache/uz_uzbek_corpus.txt tools/.cache/uz_UZ_positive.txt \
  tools/.cache/uz_UZ_negative.txt tools/.cache/uz_processed.csv 'tools/seed_phrases.txt*30'
python tools/build_ngrams.py app/src/main/assets/uz_words.txt app/src/main/assets/uz_ngrams.txt <xuddi shu korpuslar>
python tools/build_suffixes.py app/src/main/assets/uz_words.txt app/src/main/assets/uz_suffixes.txt
python tools/build_lang.py uzc; python tools/build_letter_lm.py uz; python tools/build_letter_lm.py uzc
python tools/build_swap_words.py app/src/main/assets/; python tools/build_emoji_kw.py tools/.cache/cldr app/src/main/assets/emoji.txt app/src/main/assets/
python tools/build_emoji_search.py tools/.cache/cldr app/src/main/assets/emoji.txt app/src/main/assets/
```
`--fix` yangi `uz_words.txt` bilan qayta ishga tushirilsa — bayt-bayt bir xil (tekshirildi). `build_blocklist.py` ni qayta
ishga tushirmang — `blocklist.txt` har safar boshqa xesh beradi (qoidalar o'zgarmagan).

Oldin (1.7.0 fayllari) → keyin, urug' 1:

| Metrika | Oldin | Keyin |
|---|---|---|
| uz chat_uz.txt (637 so'z): keyingi / 1 / 2 / 3 harf / KSR | 9.4 / 22.3 / 35.7 / 52.7 / 38.2% | **15.5 / 28.3 / 43.2 / 60.8 / 43.8%** |
| uzc chat_uzc.txt | 10.4 / 22.0 / 33.5 / 51.2 / 35.0% | **14.8 / 26.5 / 39.0 / 56.3 / 39.0%** |
| uz linguist 20 gap (78 so'z; seed'ga yaqin — faqat ma'lumot) | 23.1 / 50.0 / 65.8 / 81.5 / 56.8% | 35.9 / 61.5 / 71.1 / 86.2 / 63.1% |
| uz Leipzig kirill→lotin (2000 gap) | 5.8 / 16.6 / 24.1 / 39.3 / 30.2% | 5.8 / 16.5 / 23.8 / 39.3 / 30.1% |
| uzc Leipzig kirill (2000 gap) | 16.8 / 32.7 / 42.7 / 56.2 / 44.2% | 16.8 / 32.7 / 42.7 / 56.2 / 44.2% |
| `SpellEval` yolg'on qizil chiziq | 0.56% (166) | 0.57% (168) |
| `SuffixEval` M2 +1/+2 harf · M3 KSR · M4 · M7 | 43.6/46.5% · 30.70% · 1.7% · 7.0% | 42.2/45.8% · 30.56% · 1.9% · 7.0% |
| M5 / M5b (1.7.0 dagi so'zlar ro'yxati bilan, `-Dm5list`) | 98.2 / 94.2% | 98.2 / 94.7% |
| M5 / M5b (yangi lug'atning top so'zlari — boshqa so'zlar) | 98.2 / 94.2% | 96.2 / 92.6% |
| yaratilgan takliflarning korpusda uchrashi | 51.3% (14 723) | 50.6% (14 426) |
| `SpaceEval` uz R3 / FP3 · uzc R3 / FP3 | 54.8 / 0.09% · 70.5 / 0.17% | 54.9 / 0.10% · 70.5 / 0.17% |
| `uz_suffixes.txt` zanjirlar | 943 | 922 |

M2 pasayishi — viktorina chastotasi bilan `MIN_STEM_FREQ = 3` dan o'tgan o'zaklar (`masjid 3 → 2`, `amaldorlar` yo'qoldi).
Probe'lar (`Predictor.predict(context(s), 3)`, `_` = bo'sh joy): `bu korxo` → [korxonada, korxona, korxonaga], `men bilmad` →
[bilmadim…], `qa` → [qanday, qaçon, qayerda], `100 ming_` → [söm, sömga, dollar], `Qalaysan_` → [yaxşimisan, döstim, men],
`Assalomu alaykum_` → [yaxşimisiz, qalaysiz, işlaringiz], `Mayli_` → [kelişdik, tuşundim, ketaylik], `taksiga` → [taksigaça],
`yuboring` → [yuboringlar, yuboringiz, yuboringan], `salomqalaysan` → [salom qalaysan], `jon` → [jonim, joniga, jonli];
`okey` → [okeyni, okeyga, okeyda] (ochiq). Testlar: `SuggesterTest` (bosh harf, `qay`, chat so'zlari), `SuffixesTest`
(kelishik/buyruq zanjirlari), `LayoutSwapTest` (`йфдфныфт` → qalaysan), `EmojiKeywordsTest` chegaralari 6% / 7% (D-051).

### Tushib qolgan bo'sh joy: oflayn baholash (1.7.0 F2, 2026-10-27)
`tests/SpaceEval.java` (`run_tests.sh` ga kirmaydi — korpus repoda yo'q). D-041 bo'linmasi: uz/uzc — Leipzig `% 25 == 0`
(uz — kirill → yangi lotin), ru/en — Tatoeba `% 50 == 0`; har til 3 urug' × 2000 gap.
```
javac -encoding UTF-8 -d /tmp/ev <CORE> tests/PredictEval.java tests/SpaceEval.java
java -cp /tmp/ev uz.yangialifbo.keyboard.SpaceEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt ru_hold.txt en_hold.txt 2000 1,2,3 0
```
(i) — gapdagi tasodifiy qo'shni juft bo'sh joysiz, (ii) — bo'sh joy o'rniga tasodifiy `spaceNeighbors` harfi; o'lchov so'z oxirida.
R1 — o'rtada, R3 — top-3. FP3/FP1 — toza gaplarning har so'zi oxirida bo'linish top-3/o'rtada; FPp — ≥ 6 harfli so'zni yozish
davomida (prefiks ≥ 5) kamida bir marta top-3 da. Yakuniy sozlama (3 urug' oralig'i):

| Til | minFreq | (i) R1 | (i) **R3** | (ii) R3 | FP3 | FP1 | FPp | Mezon |
|---|---|---|---|---|---|---|---|---|
| uz | 5 | 51.7–53.7 | **53.0–55.0** | 54.3–56.2 | 0.07–0.10 | 0.05–0.07 | 0.22–0.28 | FP ✔, R ✘ (75 / 60) |
| uzc | 2 | 65.8–67.1 | **69.4–70.6** | 69.6–70.7 | 0.13–0.17 | 0.07–0.08 | 0.20–0.28 | ✔ hammasi (R3 ≥ 65) |
| ru | 10 | 53.8–55.5 | **60.9–61.7** | 62.7–63.7 | 0.03–0.04 | 0.01–0.04 | 0.19–0.27 | FP ✔, R ✘ (75 / 60) |
| en | 2 | 64.9–68.4 | **75.4–77.8** | 80.3–82.7 | 0.01–0.05 | 0.01–0.05 | 0.17–0.21 | ✔ hammasi |

Sozlash yo'li (seed 1, 1000 gap; avval FP chegarasi, keyin eng yuqori R3):
- Rejadagi qoidalar (xom chastota, MIN_FREQ 20): uz R3 31.8%, ru 86.2% / FP3 1.26%, FPp 3.25% (`болгар ка`, `пере убеждать`,
  `ма Жора`); uz FPp 1.7–2.5% (`kuraşnin` → `kuraş nin`). MIN_FREQ ru/en'da ta'sirsiz edi — lug'at chastotalari turli o'lchovda
  (median: uz 2, uzc 3, ru 1738, en 537) → **million so'zga** o'tkazildi va til jadvali (`SpaceSplit.minFreq`).
- **Yasama so'z chegarasi** (`GLUE = 2`: chap + o'ngning 2 harfi lug'atdagi so'z boshi — imlo lug'ati ham): uz FP1 0.22 → 0.11,
  FPp 0.76 → 0.40 (`sovrin|dorlar`, `boş|qarmasi`, `пере|прыгнул`, `не|пригоден`); GLUE = 1 en R3'ni 75.8 → 57.9 tushirdi.
- **2 harfli bo'lak** faqat bigram bilan yoki f ≥ 1000/mln (`SHORT_FREQ`: va, bu, is, to, на): faqat bigram — ru FP3 0.52 → 0.27;
  1000 qo'shilgach R3 +2…+7 pp (en 68.7 → 75.7), yolg'on o'zgarmadi; 300 — uz FPp 0.37%.
- Yozilayotgan qo'shimchali shakl (`sfx.complete`, `kuraşnin`) va imlo lug'atidagi davom (`teriqanotli` → `teriqanotlilar`,
  `hasContinuation(…, 0)`) — bo'linmaydi (SuffixesTest "1.5.2 natijasi o'zgarmaydi" sharti ham).
- Rad etildi: oldingi so'z → chap bo'lak bigrami qo'shimcha dalil sifatida (+0.5…+2 pp, interfeys murakkablashadi); imlo lug'atidagi
  f=0 bo'lakni qabul qilish (uz R3 76%, lekin FP3 1.1%); so'z oxiri skeleti (`INFL`) — GLUE bilan farqi ~0.
- **uz cheklovi — ma'lumot:** lug'atning 63% so'zi f=0 (javobgarlik, iqtidor, tinglandi), Leipzig — yangilik uslubi; MIN 1,
  qoidasiz ham R3 ≤ 71% (FP3 0.65%). ru — Tatoeba'dagi noyob shakllar 80 ming so'zli lug'atda yo'q.
- Qolgan yolg'on misollar: qo'shma so'zlar (`Yevro Osiyo`, `video yozuvdan`, `coffee shop`, `высоко социальный`) — ma'nosi yaqin.

**2026-10-27 — GLUE faqat bigramsiz** (`count(l, r) > 0` bo'lsa yasama so'z chegarasi tekshirilmaydi; linguist): (i) R3, urug' 1/2/3 —
uz 54.0/55.8/54.6 → 54.8/56.2/55.5, uzc 69.4/70.6/69.9 → 70.5/71.3/70.7, ru 60.9/61.3/61.7 → 62.5/62.5/63.2, en 75.4/75.5/77.8 →
78.0/78.7/80.7%; FP3/FP1/FPp hech bir tilda oshmadi (uz FP3 0.10 → 0.09, FPp 0.21/0.24 → 0.20/0.23; qolganlari aynan bir xil).
`nimagap` → [nimaga, nima gap].

Tezlik: `splits` o'rtacha 0.04–0.07 ms, p99.9 < 0.3 ms (SpaceSplitTest, 24 harf, haqiqiy uz paketi). `predict` (SpaceEval, 4 JVM
parallel): o'rtacha +0.0…+0.2 ms, p95 +0.2…+0.4 ms (o'lik so'z oxirida — boshqa holatda bo'linish chaqirilmaydi).
`PredictEval` (seed 1, 2000 gap, `-Dsplit=1` / `-Dsplit=0`): KSR, keyingi so'z, 1/2/3 harf top-3 — 4 tilda **aynan bir xil**
(uz KSR 30.1, uzc 44.5, ru 41.7, en 48.5); o'rtacha vaqt farqi ≤ 0.01 ms. APK: +0 (yangi assets yo'q).
### Söz ustida tuzatiş: oflayn baholash (1.7.0 F3, 2026-10-27)
`tests/RecorrectEval.java` (`run_tests.sh` ga kirmaydi — korpus repoda yo'q). D-041 bo'linmasi: uz/uzc — Leipzig `% 25 == 0`
(uz — kirill → yangi lotin), ru/en — Tatoeba `% 50 == 0`; 3 urug' × 1000 gap. Har gapda ≥ 4 harfli bitta so'z buziladi, kursor so'z
ichida tasodifiy joyda (boshida/oxirida emas). Baza — eski `onPick` (chap bo'lak bo'yicha taklif, o'ng bo'lak qoladi).
```
javac -encoding UTF-8 -d /tmp/ev <CORE> $K/WordAtCursor.java tests/RecorrectEval.java
java -cp /tmp/ev uz.yangialifbo.keyboard.RecorrectEval app/src/main/assets uz leipzig_holdout.txt 1000 1,2,3 [misollar]
```

| Til | (a) opechatka top-1 / **top-3** | lug'atdagi so'z top-3 | (b) apostrofsiz top-3 (lug'atdagi) | baza | toza so'z: o'rtada tuzatish (so'z oxirida — hozir) |
|---|---|---|---|---|---|
| uz | 71.9 / **75.9%** | 95.3% | 78.5% (94.8%) | 0% | 3.2% (3.2%) |
| uzc | 89.2 / **92.6%** | 98.2% | — | 0% | 2.2% (2.2%) |
| ru | 84.9 / **90.6%** | 98.0% | — | 0% | 2.9% (2.9%) |
| en | 87.8 / **96.8%** | 98.5% | — | 0% | 1.2% (1.2%) |

- (a) mezon ≥ 85% — uzc/ru/en ✔; uz ✘ (75.9%): Leipzig yangilik matnida maqsad so'zlarning ~21% i lug'atda yo'q (ismlar,
  `Xaydarovni`, `komplektining`) — bunday so'zni hech qanday taklif tiklamaydi; lug'atdagi so'zlarda 95.3%. (b) mezon ≥ 93% —
  umumiy ✘ (78.5%), lug'atdagilarda ✔ (94.8%). Ikkalasi `Predictor` sifati (F3 ning o'zi emas — `WordAtCursor` 100% holatda topiladi).
- (c) qo'shilgan so'z (`haqidayozib`) — 0%: F2 (`SpaceSplit`) bu tarmoqda yo'q; birlashtirilgandan keyin qayta o'lchash kerak.
- Toza so'zlarda o'rtadagi yolg'on tuzatish 0.9–3.7% (mezon ≤ 1% ✘), lekin **aynan** shu so'zni oxirigacha yozganda chiqadigan
  taklif bilan bir xil — F3 yangi yolg'on taklif qo'shmaydi (bu `Predictor` tuzatish chegaralari masalasi).
- Baza 0% — eski `onPick` so'z ichida doim matnni buzardi (xato tasdiqlandi). Matn butunligi (`WordAtCursorTest` 8) — 100%.

### Boshqa til rejimida yozilgan o'zbekcha so'z: oflayn baholash (1.8.0 F1, 2026-10-27)
`tests/CrossEval.java` (`run_tests.sh` ga kirmaydi — korpus repoda yo'q; `SwapEval` korpus o'quvchilaridan foydalanadi). D-041 bo'linmasi:
uz/uzc — Leipzig `% 25 == 0` (11 244 gap; uz — kirill → yangi lotin), ru/en — Tatoeba `% 50 == 0` (SwapEval dagi `ru_hold.txt`,
`en_hold.txt`). 3 urug' × 2000 so'z (R1) / 2000 gap (FP). Faol til lug'ati — haqiqiy `ru_words.txt`/`en_words.txt` (`Known`, so'z
tugagan — davomi tekshirilmaydi), shaxsiy yo'q.
```
javac -encoding UTF-8 -d /tmp/ev <CORE> $K/Layouts.java $K/LayoutSwap.java $K/CrossLang.java tests/SwapEval.java tests/CrossEval.java
java -cp /tmp/ev uz.yangialifbo.keyboard.CrossEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt ru_hold.txt en_hold.txt 2000 1,2,3 8
```
**R1** — o'zbekcha so'z (≥ 3 harf, faol til lug'ati bu yozuvni bilmaydi) faol til klaviaturasida "yozildi" → `decide` asl so'zni
qaytardi (katta-kichik harfsiz). E1 — en, apostrofli (`ö→o'`, `ğ→g'`, `ş→sh`, `ç→ch`, `ʼ→'`); E2 — en, apostrofsiz (`ö→o`, `ğ→g`,
tutuq tushadi); E3 — ru → uzc (`ў→у қ→к ғ→г ҳ→х`); E4 — o'sha kirish, nishon yangi lotin. **R1-list** — asl so'z `swap_<til>.txt` da
yoki `UzMorph` bilan tanilgan. **FPc** — Tatoeba gaplarining har so'zi o'z rejimida (ru — uzc yoki uz nishonidan biri chiqsa);
**FPt** — har so'zga bitta qo'shni-harf opechatkasi (`RecorrectEval` (a), natija lug'atda yo'q).

| Tajriba | So'zlar | **R1** (mezon) | Aniqlik (≥ 95%) | Noto'g'ri | Ro'yxatda | R1-list (≥ 90%) |
|---|---|---|---|---|---|---|
| E1 en→uz (o') | 6000 | **82.6%** (≥ 80) ✔ | 99.4% | 0.52% | 82.9% | 99.6% |
| E2 en→uz (o) | 6000 | **81.0%** (≥ 70) ✔ | 98.9% | 0.88% | 82.7% | 97.9% |
| E3 ru→uzc | 6000 | **78.9%** (≥ 70) ✔ | 99.3% | 0.55% | 79.4% | 99.4% |
| E4 ru→uz | 6000 | **81.4%** (≥ 65) ✔ | 98.1% | 1.60% | 83.2% | 97.8% |

| Til | So'zlar | **FPc** (≤ 0.1%) | Opechatkalar | **FPt** (≤ 1.0%) |
|---|---|---|---|---|
| en | 45 928 | 3 (**0.007%**) ✔ — `Nay`, `Pona`, `Boldi → Böldi` | 40 823 | 131 (**0.32%**) ✔ — `xar (car) → har`, `xid → hid` |
| ru | 34 300 | 19 (**0.055%**) ✔ — o'zlashma: `болгарка → bolgarka`, `эсперанто` | 28 814 | 126 (**0.44%**) ✔ — `колмар → qolmar` |

- "Noto'g'ri"ning ko'pi korpusning o'z xatosi (`xaqiqiy → haqiqiy`, `хакикий → ҳақиқий`, `ro'yhatdan → röyxatdan`) yoki ikki ma'noli juft
  (`boyi/böyi`, `tolasi/tölasi`, `булар/бўлар`). Topilmaganlar: ro'yxatda yo'q so'zlar (lug'atda f=0, ismlar), apostrofsiz tutuqli
  so'zlar (`malumot`, `taminlash` — tutuq variant emas), 3 harfli kam ishlatiladigan (`ahd`, `urf`), KATTA qisqartma (`АКШ`).
- Spetsifikatsiya misollaridan farq: `куп`, `хам` ru lug'atida bor (`куп` f=676, `хам` f=1413) — qoida bo'yicha taklif yo'q (yolg'on
  ishga tushish ustun); `qalaysan` ro'yxatda yo'q (uz lug'atida f=1).
- Tezlik (CrossEval, 237 000 chaqiruv): o'rtacha 0.003 ms, **p95 0.011 ms** (≤ 0.3 ✔), p99 0.026 ms; `CrossLangTest` (isitilgan,
  haqiqiy ro'yxatlar) — o'rtacha 0.02 ms, maksimum < 0.5 ms. APK +0 (yangi assets yo'q).

**Linguist C1–C2 tuzatishlaridan keyin (2026-10-27).** `CrossEval` endi `decide(…, sentenceStart)` ni chaqiradi (gapning birinchi
so'zi — gap boshi) va "R1 (atoqli otsiz)" ustunini beradi (gap o'rtasida bosh harfli yoki ro'yxatda bosh harfli asl so'z chiqarib
tashlangan); C2 ablyatsiyasi — `TUTUQ=0 java … CrossEval …`.

| Tajriba | R1 oldin → keyin | R1 (atoqli otsiz) | Aniqlik | R1-list |
|---|---|---|---|---|
| E1 en→uz (o') | 82.6 → **77.5%** (≥ 80 ✘) | 85.9% (5410) | 99.4% | 99.6 → 93.5% |
| E2 en→uz (o) | 81.0 → **77.1%** (≥ 70 ✔) | 85.5% (5408) | 99.0% | 97.9 → 93.2% |
| E3 ru→uzc | 78.9 → **73.4%** (≥ 70 ✔) | 80.8% (5455) | 99.3% | 99.4 → 92.5% |
| E4 ru→uz | 81.4 → **77.2%** (≥ 65 ✔) | 84.8% (5461) | 98.5% | 97.8 → 92.8% |

| Til | FPc oldin → keyin (≤ 0.1%) | FPt oldin → keyin (≤ 1%) |
|---|---|---|
| en | 3 → **1** (0.002%) — `Nay`, `Pona` (gap o'rtasida bosh harf) tushdi; `Boldi → Böldi` (gap boshi) qoldi | 131 → **120** (0.29%) |
| ru | 19 → **17** (0.050%) — `Антарктида`, `Сузуки` tushdi; o'zlashmalar (`болгарка → bolgarka`) qoldi | 126 → **104** (0.36%) |

- R1 pasayishi — butunlay atoqli otlar (C1.1: Leipzig yangiliklarida gap o'rtasidagi `Toşkent`, `Özbekiston`, ismlar ~10%); atoqli
  otsiz so'zlarda R1 85.9 / 85.5 / 80.8 / 84.8%. E1 mezoni (80%) bajarilmadi, yolg'on mezoni bajarildi — yoqiq (D-050 tamoyili).
- C2 tutuq: E2 R1 75.8% (tutuqsiz) → 76.9% (unli + `lmnstzrqdbyv` + unli) → **77.1%** (+ `k`: `taʼkid`; + undosh `ntlrs` + ʼ + unli —
  birinchi joy: `sanʼat`, `qatʼiy`, `masʼul`); FPc o'zgarmadi, FPt en 119 → 120 (`sayung → saʼyung`, UzMorph). Qoldi: `takidlashicha` —
  32 variant chegarasida (uzun so'z), `ğamxörligi` (3 o'zgarish + morfologiya).
- C1.4: `йук → yöq` (avval `yuk`) — teng darajada kirill yozuvi tabiiy variant (`yuk` kirillda `юк`). C1.3: `хоким, хокимият, махалла`
  (ruscha shakllari), `сум` — taklif yo'q; o'zbekcha `хокими`, `махаллий` — taklif qoladi.
- Tezlik: o'rtacha 0.0030 ms, p95 0.011 ms, p99 0.030 ms (o'zgarmadi).
### Tinish va imlo maslahati: oflayn baholash (1.8.0 F2, 2026-10-27)
`tests/PunctEval.java` (`run_tests.sh` ga kirmaydi — korpus repoda yo'q). D-041 ajratilgan qismi, **barcha** gaplar: uz/uzc — Leipzig
`% 25 == 0` (11 244 gap; uz — kirill → yangi lotin, ya'ni aynan o'sha gaplar), ru/en — Tatoeba `% 50 == 0` (24 660 / 40 497 gap).
Qo'shimcha tekshiruv (qoida korpusdan o'rganmaydi — tayanchni kengaytirish uchun): `uz+` — Leipzig qolgan qismining har 5-gapi
(56 064), `uz@fayl` — lotin matn (`tools/.cache/uz_uzbek_corpus.txt`, Tatoeba tarjimalari, 99 576 gap).
```
javac -encoding UTF-8 -d /tmp/ev <CORE> $K/PunctHints.java tests/PunctEval.java
java -cp /tmp/ev uz.yangialifbo.keyboard.PunctEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt ru_hold.txt en_hold.txt uz,uz+,uzc,ru,en,uz@E:/Yangi-Alifbo/tools/.cache/uz_uzbek_corpus.txt [misollar] [filtr]
java -Dall=1 ...      # ROADMAP dagi boshlang'ich nomzodlar to'liq (tashlanganlari ham)
```
`ru_hold.txt`/`en_hold.txt` — `bzcat tools/.cache/<til>_tatoeba.tsv.bz2 | awk -F'\t' '$1 % 50 == 0 {print $1"\t"$3}'`.
Lug'at adapteri — AlifboIME bilan bir xil (`freq > 0`). A: har nomzod so'z gapda; oltin — oldida vergul; vergul olib tashlanib
`…prev w` → maslahat chiqdimi (P = TP/(TP+FP), R = TP/oltin). To'ldirish — so'zning 3…len−1 harfli boshlari (FPp — boshqa so'z bo'lib
chiqdi); "yozish shovqini" — aniq qisqa bog'lovchi uzunroq so'z boshi bo'lib chiqdi (`а|втобус`). B: `<son> w` / `<son>-w` (son
chegaralari bilan) — defisli ulush. C: `-mi` li kesim + `.`/`?`/`!` — `?` ulushi. Mezon (ROADMAP F2): so'z qoladi — P ≥ 90% va
tayanch ≥ 30; defis P ≥ 85%, tayanch ≥ 20; savol P ≥ 90%, tayanch ≥ 50 (uz, uzc alohida); R ≥ 95%; jami yolg'on ≤ 0.2%; FPp ≤ 0.2%.

**A — vergul** (P %, tayanch TP+FP; R %):

| So'z | Ajratilgan qism P / tayanch / R | uz+ P / tayanch | lotin Tatoeba P / tayanch | Qaror |
|---|---|---|---|---|
| lekin / лекин | 91.5 / 71 / 98.5 | 88.0 / 325 | 99.9 / 1154 | ✔ (uz+ FP — asosan korpusdagi tushib qolgan vergul: `Boşqa joylarda bor lekin`) |
| ammo / аммо | 91.9 / 37 / 100 | 91.0 / 188 | 100 / 126 | ✔ |
| biroq / бироқ | 97.9 / 47 / 100 | 97.6 / 289 | 100 / 5 | ✔ (to'ldirish yo'q: `biro` → biror/birov/biroz — 100 FP) |
| çunki / чунки | 95.5 / **22** / 100 | 96.8 / 158 | 100 / 270 | ✔ — ajratilgan qismda tayanch < 30, qo'shimcha ikki korpusda ≥ 96.8% |
| balki | 85.6 / 90 | 85.5 / 373 | — | ✘ ("balki" — ravish ham: `U balki keladi`) |
| yaʼni | 83.9 / 31 | 87.0 / 239 | — | ✘ |
| holbuki, vaholanki, zero | tayanch 0–1 | 1–2 | — | ✘ |
| ru а | 99.2 / 249 / 100 | | | ✔ (yozish shovqini 421) |
| ru но | 100 / 280 / 98.9 | | | ✔ (yozish shovqini 395) |
| ru чтобы | 99.1 / 456 / 97.6 | | | ✔ |
| ru если | 97.0 / 135 / 99.2 | | | ✔ (`даже/только/особенно если` — NO_COMMA) |
| ru потому | 97.6 / 41 / 100 | | | ✔ (to'ldirish yo'q: `пото` → потом) |
| ru который … которых (9 shakl birga) | 98.5 / 132 / 100 | | | ✔ (`в котором` — predlog) |
| ru что | 89.0 / 2222 | | | ✘ (`так что`, `только что`, `что-то`, `Ты что`) |
| ru где / когда | 78.6 / 126; 67.3 / 254 | | | ✘ |
| ru однако / зато | tayanch 2 / 0 | | | ✘ |
| en but / which | 83.0 / 576; 42.5 / 127 | | | ✘ (en ro'yxati bo'sh) |

Yakuniy: R (vergul olib tashlangan holatlarda maslahat) uz/uzc 99.4%, ru 98.8%; toza matnda yolg'on vergul maslahati (so'z
oxirida) uz 11 / 158 298 = 0.007%, ru 13 / 141 242 = 0.009%, en 0; FPp uz 0.001%, ru 0%.

**C — savol:** uz `?` 50, `.` 2 → **96.2%** (52), uzc 55 / 2 → **96.5%** (57), uz+ 94.5% (307), lotin Tatoeba 99.8% (2964) —
`QUESTION_ON = QUESTION_UZC_ON = true`. Qolgan `.` lar — asosan nuqta bilan yozilgan haqiqiy savollar (`Ishimni aytmaysanmi.`).
"so'z − mi lug'atda" sharti `xodimi.` (xodim + i) ni chiqardi: avval 85.7% edi.

**B — defis (o'chiq, `HYPHEN_ON = false`):** defisli ulush — Leipzig `yil` 1.7% (478), uz+ 1.9% (2236), lotin Tatoeba 11.2% (278);
oylar 3–12%; `sinf` 100% (6) / 65% (40), `maktab` 83% (12) / 60% (45), `modda` 68% (25 / 124), `asr` 0% (5) / 100% (16 lotin).
Hech bir so'z P ≥ 85% va tayanch ≥ 20 ga yetmadi → spetsifikatsiya bo'yicha keyinga (linguist qarori; rasmiy qoida `2026-yil`,
lekin korpuslar — kirill davri yangiliklari va tarjimalar — defissiz yozadi).

Tezlik: `find` o'rtacha 0.001–0.002 ms, p95 0.002–0.005 ms (PunctEval, ~1 mln chaqiruv); PunctHintsTest — o'rtacha < 0.05, maks < 1 ms.

**Linguist P1–P3 tuzatishlaridan keyin (2026-10-27).** `PunctEval` C bo'limi endi qoida turi bo'yicha ham chiqaradi (ro'yxat,
yöqmi, misiz, gan, asosiy).

| Qoida | Ajratilgan uz (P / tayanch) | uzc | uz+ | lotin Tatoeba | Qaror |
|---|---|---|---|---|---|
| P1 olmosh + lekin/ammo — maslahat yo'q | lekin 91.5 / 71 (o'zgarmadi) | 91.5 / 71 | 88.0 → 88.2 / 323 | 99.9 | ✔ (korpusda kam: 7 holat) |
| P1 `balki` (nafaqat / oldingi 3 so'zda emas) | **88.9** / 72, R 83.1% | 88.9 / 72 | 89.4 / 292 | 100 / 168 | ✔ (≥ 88%; FP'ning ko'pi — korpusdagi tushib qolgan vergul `nafaqat … balki`) |
| P2a yopiq ro'yxat (bormi, emasmi …) | 90.9 / 22 | 90.9 / 22 | 95.0 / 159 | 99.8 / 1276 | ✔ |
| P2a `yöqmi` (yoki/‑mi siz) | 100 / 15 | 100 / 15 | 92.3 / 26 | 100 / 26 | ✔ |
| P2b `-ganmi` | 100 / 2 | 100 / 3 | 95.7 / 23 | 100 / 105 | ✔ |
| P2c `-misiz/-misan/-misizlar` | 100 / 4 | 100 / 4 | 100 / 23 | 99.6 / 557 | ✔ |
| C jami | 96.2 / 52 → **95.8 / 95** | 96.5 / 57 → 96.0 / 101 | 94.5 / 307 → 94.8 / 538 | 99.8 / 2964 → 99.8 / 4928 | ✔ (≥ 90%) |

- Vergul R (tushib qolgan vergulda maslahat): `balki` siz ro'yxat 99.4% (o'zgarmadi); `balki` bilan jami 94.3% — `balki` shartli
  (R 83.1%: `U balki keladi` turidagi ravishdan ajratish uchun). Toza matnda vergul maslahati uz 11 → 19 / 158 298 (0.012%;
  qo'shilganlar — `nafaqat … balki` vergulsiz).
- P3 defis: `HYPHEN_ON = true`, jadval — yil (1000–2100), 12 oy (`sentabr/sentyabr`, `oktabr/oktyabr`, kirill `январь/январ`…), sinf
  (1–11), kurs (1–6), asr (1–21), modda, band. Korpus defisli ulushi mezon emas (amaldagi imlo qoidasi — linguist P3). Olib
  tashlangan so'zlar bo'yicha bo'sh joyli (sanoq) holatlar — endi maslahat yo'q: ajratilgan qismda 15 (`daraja` 6, `örin` 4,
  `bosqiç` 2, `maktab` 2, `guruh` 1), uz+ da 69. Hint ko'rinishi: yil/oy — o'rtada, qolgani — o'ngda.
- Kursordan keyin harf/raqam (≥ 32 harfli yopishgan so'z, `WordAtCursor` null) — vergul/defis maslahati yo'q, savol (faqat "."
  almashadi) qoladi — `PunctHintsTest` 11.
`Predictor` ga tegilmagan — `PredictEval` o'zgarmaydi. APK: yangi assets yo'q; `PunctHints.class` ~10 KB (siqilgan ~5 KB).

### Sakrovchi tegish filtri: oflayn baholash (1.9.0 F2, 2026-10-27)
`tests/TapEval.java` (run_tests.sh ga kirmaydi). Leipzig `% 25 == 0` (uz — kirill → yangi lotin), haqiqiy `<til>_letters.txt`;
sintetik vaqt: bosishlar orasi keksa `U(250, 1500)`, tez `U(90, 400)` (ataylab qo'shaloq `U(90, 220)`), bosib turish `U(40, 90)`;
har bosishdan keyin 3% sakrash `U(20, 120)` ms. 3 urug' × 3000 gap; ru/en — Tatoeba ajratilgan fayllari bo'lsa (bu safar yo'q edi).
```sh
javac -encoding UTF-8 -d /tmp/ev <CORE> app/src/main/java/uz/yangialifbo/keyboard/{Layouts,TapFilter}.java tests/TapEval.java
java -cp /tmp/ev uz.yangialifbo.keyboard.TapEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt - - 3000 1,2,3
```
| til | profil | P_MIN (oyna 150 ms) | sakrash tashlandi | qo'shaloq yo'qoldi |
|---|---|---|---|---|
| uz | keksa | 0.02 / **0.05** / 0.1 | 89.2% / **95.6%** / 97.4% | 0 / **0** / 0 (7684 tadan) |
| uzc | keksa | 0.02 / **0.05** / 0.1 | 90.4% / **94.5%** / 97.5% | 0 / **0** / 0 (7659 tadan) |
| uz | tez | 0.001 / 0.005 / 0.05 | 62.2% / 82.1% / 95.6% | 4.1% / 10.3% / 38.7% |
| uzc | tez | 0.001 / 0.005 / 0.05 | 56.0% / 83.4% / 94.5% | 3.8% / 9.4% / 26.5% |
| uz / uzc | keksa | prior yo'q (DOUBLE_OK) | 30.4% / 37.6% | 0 / 0 |

Oyna 200 ms — keksa profilda ham yo'qotish (0.1–0.5%), 100 ms — sakrashlarning faqat 65–76% i. Tez profilda yo'qolganlar — qo'shimcha
chegarasidagi qo'shaloq (`qonun|ni`, `qamoq|qa`, `taraq|qiyot`, `ter|ror`) — harf modeli ularni bilmaydi. Qaror: `P_MIN = 0.05`,
`WINDOW_MS = 150`; tez profil mezoni (≤ 1%) bajarilmagani uchun filtr faqat "Keksalar uçun" bilan yoqiladi. `drop()` ~20–26 ns.

**Dekoder bilan (tester tuzatishi, 2026-10-27).** TapEval ikkinchi jadvali: bosish nuqtasi tugma markazi + N(0, 0.22 tugma),
TouchDecoder (`grid`, haqiqiy prior) hal qiladi; sakrash — oldingi nuqta + N(0, 0.12). Kompilyatsiyaga `TouchDecoder.java` qo'shing.
"eski" — filtr dekoder tanlagan harfni tekshiradi; "yangi" — xom tugma/nuqta, dekoderdan oldin (`TapFilter.NEAR = 0.5` eni).

| til | profil | usul | sakrash tashlandi | sakrash → qo'shni harf | sakrash → o'sha harf | qo'shaloq yo'qoldi | boshqa harf tashlandi |
|---|---|---|---|---|---|---|---|
| uz | keksa | eski | 86.35% | 9.18% | 4.47% | 0% (0/7724) | 0% |
| uz | keksa | **yangi** | **95.34%** | **0.16%** | 4.50% | **0%** (0/7724) | 0% |
| uzc | keksa | eski | 81.73% | 13.38% | 4.89% | 0% (0/7599) | 0% |
| uzc | keksa | **yangi** | **94.82%** | **0.27%** | 4.91% | **0%** (0/7599) | 0% |
| uz | tez | eski / yangi | 86.3% / 95.4% | 9.21% / 0.17% | 4.5% | 38.7% / 39.0% | 0.025% / 0.086% |
| uzc | tez | eski / yangi | 81.8% / 94.8% | 13.31% / 0.25% | 4.9% | 25.8% / 26.4% | 0.044% / 0.187% |

"o'sha harf" (~4.5%) — qo'shaloq ehtimoli ≥ P_MIN bo'lgan joydagi sakrash (ataylab qo'shaloq bilan farqlab bo'lmaydi, qoida
o'zgarmadi). Tez profilda "boshqa harf tashlandi" biroz oshdi (150 ms ichida qo'shni tugmani ataylab bosish) — filtr baribir faqat
"Keksalar uçun" bilan. Release190Test 2-bo'lim (4 til, o'sha joy va ± 0.34 eni, P < P_MIN): eski usul 15.6–27.6% → yangi 0%.

Qo'lda (telefon, "Keksalar uçun" yoqiq): tugmaning chetiga tez ikki marta tegish (`a` ning `s` tomoni) — bitta `a`, `s` yozilmaydi;
`salom` dan keyin darhol Shift ushlab `M` — `M` yoziladi; yuqori kontrastda emoji paneli pastki tugmalari va tablar chizig'i ko'rinadi;
"Uzun (0,9 s)" da emoji ⌫ takrori klaviaturadagi kabi sekin, taklifni yashirish uchun ≥ 0,9 s bosib turiladi.

### Surib yoziş: oflayn baholash (2.0 F2, `GestureDecoder`, 2026-10-28)
`tests/GestureEval.java` (run_tests.sh ga kirmaydi; korpuslar repoda yo'q). Geometriya — `GestureDecoderTest.geom` (Layouts qatorlari,
360 × 52 dp, KeyboardView.positionKeys kabi), lug'at — `GestureDecoder.fromPack` (VOCAB 20 000, blocklist'siz).
- **Sintetik:** D-041 bo'linmasi — uz/uzc Leipzig `% 25 == 0` (uz — kirill → yangi lotin), ru/en Tatoeba `% 50 == 0`. Gaplar urug' 42 bilan
  aralashtirilgan; **dev** — juft o'rindagi gaplar (urug' 1, ~1000–1500 so'z), **test** — toq (urug' 2, 3000 so'z, faqat oxirida bir marta).
  Iz: so'z yo'li tugma markazlari + har tugmaga N(0, σ) (tugma eni), boshi/oxiri qo'shimcha U(±0.2), tezlik U(5, 10) eni/s, U(60, 120) Hz,
  5 nuqtali siljuvchi o'rtacha. Faqat VOCAB ichidagi so'zlar (tashqarisi — alohida ustun). uz — yangi tugma yo'li va eski yo'l (s+h, o+').
- **Haqiqiy (en):** FUTO Swipe swipe-1 `test.jsonl` (quyida), sessiya xeshi juft — dev (2000 iz), toq — test (10 000 iz, urug' 2606).
  Koordinatalar [0,1]² × canvas, tugmalar `qwerty.json` (markaz, rx/ry) — FUTO joylashuvi bizning en harf qatorlari bilan bir xil
  (10 / 9 +0.5 / 7 +1.5). FUTO klaviaturasida apostrof tugmasi yo'q — `don't` kabi so'zlar shablonsiz (VOCAB ichida bo'lsa ham xato).
- **Tegish regressiyasi:** 4 til × 50 000 bosish: markaz + N(0, 0.40 eni), sirpanish ≤ 0.5 eni tasodifiy yo'nalishda, 2–30 nuqta,
  har nuqtada N(0, 0.03 eni) titrash — `isGesture` true ulushi.
```sh
# gaplar: ru/en — python -I: <til>_tatoeba.tsv.bz2 dan raqam%50==0 → "raqam<TAB>gap" (ru_hold.txt, en_hold.txt)
javac -encoding UTF-8 -d /tmp/ge <CORE> $K/Layouts.java $K/GestureDecoder.java tests/GestureDecoderTest.java tests/GestureEval.java
java -Xmx2g -cp /tmp/ge -Dleipzig=E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt -Dru=ru_hold.txt -Den=en_hold.txt \
     -Dfuto=tools/.cache/futo_swipe_test/test.jsonl -Dlayout=tools/.cache/futo_swipe/swipe-5_layouts_qwerty.json \
     -Dtap=1 [-Dpart=test] [-Dwords=3000] [-Dgrid=1 -Dgss=… -Dgsl=… -Dglm=… -Dgse=…] uz.yangialifbo.keyboard.GestureEval app/src/main/assets
```
**Parametrlar (dev):** setka σs {0.10, 0.15, 0.20, 0.30} × σl {0.15, 0.25, 0.35, 0.55} × LM_W {0.1, 0.2, 0.35, 0.6} — tekis optimum
(σs 0.15–0.30, σl 0.25–0.35, LM_W 0.25–0.6 — yig'indi farqi ≤ 1 pp). Ideal izda `hello` → `help` (oxirgi tugma qo'shni, LM kuchli) —
alohida **boshi/oxiri kanali** qo'shildi (SHARK2 da uchlar og'irroq): σe {0.3, 0.45, 0.6} × LM_W {0.25, 0.35, 0.5}; σe 0.60, LM_W 0.35
(sintetik σ 0.25 o'rtacha 94.8 → 95.9%, FUTO dev 85.1 → 86.4%). Yakuniy: σs 0.20, σl 0.35, σe 0.60, LM_W 0.35.

**Test qismi (bir marta, 2026-10-28):**

| til | σ | n (VOCAB tashqarisi) | **top-1** | top-3 | LM'siz top-1 / top-3 | tanilmadi | p95 (JDK) |
|---|---|---|---|---|---|---|---|
| uz | 0.25 | 2119 (29.4%) | **94.7** | 99.7 | 91.7 / 99.2 | 0.0% | 0.87 ms |
| uz eski yo'l (s+h, o+') | 0.25 | 588 (32.5%) | **96.3** | 99.7 | 92.0 / 99.3 | 0.2% | 0.94 ms |
| uzc | 0.25 | 2529 (15.7%) | **96.4** | 99.4 | 94.4 / 99.2 | 0.1% | 0.66 ms |
| ru | 0.25 | 2635 (12.1%) | **97.5** | 100.0 | 94.3 / 99.6 | 0.0% | 0.44 ms |
| en | 0.25 | 2897 (3.4%) | **94.4** | 99.5 | 87.2 / 97.8 | 0.0% | 0.62 ms |
| uz | 0.40 | 2119 | **82.2** | 90.8 | 76.8 / 89.5 | 2.7% | 0.78 ms |
| uz eski yo'l | 0.40 | 588 | **83.7** | 92.2 | 77.7 / 90.3 | 2.6% | 0.80 ms |
| uzc | 0.40 | 2529 | **87.0** | 92.4 | 79.9 / 90.9 | 2.2% | 0.60 ms |
| ru | 0.40 | 2635 | **85.5** | 91.3 | 74.8 / 88.9 | 1.4% | 0.41 ms |
| en | 0.40 | 2897 | **81.9** | 89.7 | 63.1 / 81.9 | 1.8% | 0.56 ms |
| **FUTO en (haqiqiy)** | — | 7958 (20.4%) | **83.8** | 91.1 | 69.1 / 85.6 | 0.9% | 0.73 ms |

- So'z uzunligi bo'yicha (σ 0.25, top-1): uz 2–3: 98.5, 4–5: 94.1, 6–7: 93.4, 8+: 93.0 (8+ harflilarning **56%** i VOCAB tashqarisida —
  qo'shimchali shakllar, 2-bosqich uchun dalil); uzc 98.9 / 97.5 / 96.7 / 94.1; ru 98.5 / 96.9 / 96.6 / 94.6; en 96.4 / 92.1 / 92.9 / 97.1.
- FUTO barcha izlar (VOCAB tashqarisi — xato deb): top-1 **66.7%**; `isGesture` false (ilovada surish deb tanilmaydi) — 1.7%,
  `< MIN_POINTS` (8) nuqtali — 1.9%.
- **Tegish regressiyasi: 0 / 200 000 (0.000%)**. Dev'da `MIN_SPAN` siz 0.114% edi (titrash yo'l uzunligini oshiradi) — barmoq
  boshlang'ich nuqtadan ≥ 0.8 eni uzoqlashishi sharti qo'shildi.
- Mezonlar: tegish ≤ 0.1% ✓; sintetik σ 0.25 top-1 ≥ 85% ✓ (4 til), top-3 ≥ 95% ✓; σ 0.40 top-1 ≥ 70% ✓, top-3 ≥ 85% ✓; LM hissasi ≥ +3 pp ✓
  (uz σ 0.25 — aynan +3.0, en +7.2; σ 0.40 — +5.4…+18.8); haqiqiy en top-1 ≥ 60% ✓ (83.8% VOCAB ichida), top-3 ≥ 80% ✓; p95 ≤ 20 ms ✓.
- Tezlik (`GestureDecoderTest`, 1000 tasodifiy iz, JDK 21): o'rtacha 0.2–0.5 ms, maksimum 1.4–5 ms; lug'at qurish (`setLexicon`) 3–75 ms,
  `fromPack` + `topByFreq` — fon oqimida. **Android 5 telefonda o'lchanmadi** (qo'lda — pastda).

**FUTO Swipe korpusi (yuklangan, 2026-10-28):** rasmiy HuggingFace repo `futo-org/swipe.futo.org` (arXiv 2606.25247 HTML sahifasidagi
havola), litsenziya **MIT** (`LICENSE`: "Copyright (c) 2025 FUTO", dataset kartasida `license: mit`). Faqat test bo'lagi va kichik
fayllar (`train.jsonl` 5.2 GB — yuklanmadi). `tools/.cache/` gitignore'da, APK'ga kirmaydi; SHA-256 — `tools/.cache/SOURCES.sha256`:

| fayl | URL (`https://huggingface.co/datasets/futo-org/swipe.futo.org/resolve/main/…`) | hajm | SHA-256 |
|---|---|---|---|
| `futo_swipe_test/test.jsonl` | `test.jsonl` | 269 612 671 B | `d4e42e34ced1cae925a5ec94672bdaf48b4532598a1e39d72884f9c7b588721e` (= HF LFS oid) |
| `futo_swipe/LICENSE` | `LICENSE` | 1 060 B | `60968505ce2909b45997d104b678eb42474d47174924338cd0fa652abe0fff60` |
| `futo_swipe/README.md` | `README.md` | 2 813 B | `a201a99869afbdffded1e4fe4c8fdbe54d8f5debef77043050ea0bde8c944d40` |
| `futo_swipe/swipe-5_README.md` | `swipe-5/README.md` | 2 672 B | `92d7eb461df9575b830a815f8e9af80dde74f6860c3ff39459150c8c8f9406f3` |
| `futo_swipe/swipe-5_layouts_qwerty.json` | `swipe-5/layouts/qwerty.json` | 4 667 B | `1965ecd59c9e4bff89446bb56ff3a2d0070b16eeae4ce424ce08b06ed6864632` |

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
### Oson yoziş (1.9.0 F2, `TapFilter`) — Android 5, 8 va 15
- [ ] Sozlash → Körinişi → "Keksalar uçun" → Toast; ekranda: Klaviatura ölçami — Juda katta, Mavzu — Yuqori kontrast, Uzoq bosiş —
      Örta (0,6 s), Tugma ovozi va Tebraniş yoqiq, "Takroriy tegişni e'tiborsiz qoldiriş" qatori paydo bo'ldi (5 + 1 sozlama).
- [ ] Yuqori kontrast: qora fon, oq harflar, har tugmada och kulrang chegara, Enter sariq; takliflar qatori o'qiladi. Quyosh ostida
      (yoki ekran yorqinligi eng past) harflar va tugma chegaralari ko'rinadi. Kichik ekran + Juda katta — klaviatura ≤ 50% (D-038).
- [ ] Sakrash filtri: bir harfni juda tez ikki marta "titratib" bosing (`salo` + `o` ~0,1 s ichida) → bitta `o`, ikkinchisida tebranish
      va ovoz yo'q; `kat` + `t` tez → `katt` (qo'shaloq o'tadi), `Al` + `l`, `Muham` + `m` ham. 0,3 s dan keyin bosilsa — doim yoziladi.
- [ ] Filtr: ⌫, böşliq (ikki böşliq — nuqta), Enter, Shift, belgilar sahifasi — hech qachon tashlanmaydi. Parol, email, URL maydonida —
      filtr yo'q (`aa` tez — ikkalasi yoziladi). "Aqlli tegiş" o'chiq bo'lsa ham ishlaydi (lug'at ro'yxati: `ş`, `ğ` tashlanadi, `l`, `t` — yo'q).
- [ ] Tizim "Touch & hold delay" (Qulaylik → Bosib turish kechikishi) = Long (Uzun) → klaviaturada Uzoq bosiş — Avto: variantlar oynasi
      va bo'sh joyni bosib turish ~1 s da ochiladi; Short/Medium — oldingidek (0,35 s). Android 5 da ham (`ViewConfiguration`, API 1).
- [ ] ⌫ ni bosib turish: Örta/Uzun da takror uzoq bosishdan keyin boshlanadi va sekinroq (sekundiga ~10 belgi); Qisqa/Avto — oldingidek.
- [ ] Tugma ovozi: oddiy rejimda harf, böşliq, ⌫, Enter — har xil tizim ovozi; telefon ovozsiz yoki tebranish rejimida — jim.
      Ovoz sozlamasi o'chiq bo'lsa — hech qachon chalinmaydi.
- [ ] TalkBack yoqiq: teginib o'rganishda ikki marta bosish — har doim yoziladi (`performAction` filtrdan o'tmaydi), tugma nomlari o'zgarmagan.
- [ ] Katta tizim şrifti (Şrift ölçami ≥ 130%): Körinişi kartasida "Telefoningizda katta şrift — «Keksalar uçun» ni sinab köring"; filtr
      yoqilgandan keyin ko'rinmaydi.
- [ ] Ruxsat yo'q: `aapt dump permissions app-debug.apk` — faqat `package:` qatori; sozlash ekrani pastida "✓ Internetsiz, ruxsatsiz",
      oynada "✓ Ilova heç qanday ruxsat sörmaydi".
- [ ] Diskka faqat sozlamalar: `sozlamalar.xml` da `long_press` (son), `tap_filter`, `key_sound` (ha/yo'q) — harflar va vaqtlar yo'q.
### Apostrofsiz yozuvni tiklash (1.5.0 F1)
- [ ] Özbekça: `togri` yozing → o'rtada qalin `töğri`, yon joyda `tori` (tuzatish) yoki davom; bosilsa `töğri ` yoziladi.
- [ ] `Togri` (gap boshida) → `Töğri`; `ozbekis` → takliflarda `Özbekiston`, `Özbekistonda`; `mano` → `maʼno` (tutuq yoqiq bo'lsa).
- [ ] `xayot` → `hayot`; `hursand` → `xursand`; `tugilgan` → `tuğilgan`; `yoq` → `yöq`.
- [ ] Ўзбекча: `кандай` → `қандай`, `булади` → `бўлади`, `хам` → `ҳам`.
- [ ] Chiqmasligi kerak: `ota`, `bor`, `son`, `oq`, `xat`; gap o'rtasida `Mars`, `Roza`; `VAZ`; Русский/English klaviaturada.
- [ ] `yoq` ni 2 marta takliflarsiz yozib bo'sh joy bosing (o'rganilsin) → keyin `yoq` da `yöq` taklif qilinmaydi.
- [ ] Sozlamada "tuzatish" o'chirilsa — tiklash ham yo'q; parol/email maydonida takliflar baribir yo'q.
- [ ] Til almashgandan keyin (🌐) birinchi takliflar kechikmaydi (indeks fonda quriladi, eski telefonda ~1 s gacha).

### Noto'g'ri joylashuvda yozilgan so'z (1.6.0 F2)
- [ ] Sozlamada Özbekça + Русский yoqiq, Özbekça klaviatura: `ghbdtn` → o'rtada qalin `привет`; bosilsa `привет ` yoziladi va
      klaviatura Русский'ga o'tadi (bo'sh joy yorlig'i "Русский"). So'z o'rganilmaydi (keyin `ghbdtn` yana taklif qilinadi).
- [ ] `Ghbdtn` → `Привет`; `ghbdtn` + bo'sh joy → keyin ham o'rtada `привет`; bosilsa `ghbdtn ` → `привет ` (bo'sh joy ikkilanmaydi).
- [ ] Almashtirish bo'lgan harflar: `c h j r` (ekranda `çjr`) → `срок`; `ö j h j i j` → `хорошо`; `ğ t k f n m` → `желать`.
- [ ] Русский klaviatura: `ыфдщь` → `salom`, bosilsa Özbekça'ga o'tadi; `Ещырлуте` → `Toşkent`. English yoqiq bo'lsa ham
      (Lang.ALL tartibida birinchi — Özbekça).
- [ ] Ўзбекча yoqiq, Özbekça klaviatura: `sfylfq` → `қандай`, bosilsa Ўзбекча'ga o'tadi.
- [ ] Chiqmasligi kerak: oddiy o'zbekcha so'zlar (`salom`, `kitob`, `Toşkentda`), ism (`Ravşan`), `PDF`, `abc123`, 2 harf;
      Özbekça + English (bir yozuv); parol/email/URL maydoni; inkognito; takliflar o'chiq; "Kirillda yozing — lotinda chiqsin" rejimi.
- [ ] Taklifni bosib turish → shu so'z uchun bu maydonda boshqa chiqmaydi; boshqa maydonga o'tilsa — yana chiqadi (diskka yozilmagan).
- [ ] Taklif ko'rsatilgach matn o'zgarsa (ilova o'zi yozdi) va baribir bosilsa — so'z oddiy taklif kabi yoziladi, til almashmaydi.
      Til almashgandan keyin böşliqni bosib turish (D-042) odatdagidek ishlaydi.
- [ ] Til almashgach (böşliqni bosib turish) birinchi so'zlarda taklif kechikmaydi (so'z to'plami fonda, 2–20 ms).
### Boshqa til rejimida yozilgan o'zbekcha so'z (1.8.0 F1)
- [ ] Özbekça + English yoqiq, English klaviatura, Telegram: `yaxshimisiz` → o'rtada qalin `yaxşimisiz`; bosilsa `yaxşimisiz `
      yoziladi, klaviatura Özbekça'ga o'tadi, keyingi so'z takliflari o'zbekcha. So'z o'rganilmaydi.
- [ ] English: `togri` → `töğri`; `xayot` → `hayot`; `malumot` → `maʼlumot`; `rahmat` → **o'ngda** `rahmat` (o'rtada inglizcha
      taklif qoladi; bosilsa faqat til o'tadi); bo'sh joydan keyin ham (`yaxshimisiz ` → o'rtada `yaxşimisiz`, bo'sh joy ikkilanmaydi).
- [ ] Atoqli otlar — taklif yo'q (linguist C1): English `ozbekiston`, `I met Jasur`; Русский `привет Отабек`, `в Намангане`, `тохир`;
      `хоким`, `махалла`. Gap boshida bosh harf bilan oddiy so'z (`Yaxshimisiz`) — taklif bor. Русский + Özbekça: `йук` → `yöq`.
- [ ] Русский + Ўзбекча yoqiq, Русский klaviatura: `кандай` → `қандай`, bosilsa Ўзбекча'ga o'tadi; `рахмат` → `раҳмат`; `Кандай` → `Қандай`.
- [ ] Русский + Özbekça (Ўзбекча yoqilmagan yoki "Kirillda yozing — lotinda chiqsin" yoqiq): `кандай` → `qanday`, `ёшлар` → `yoşlar`.
- [ ] Chiqmasligi kerak: inglizcha/ruscha so'zlar (`house`, `как`, `куп`), `men` (en lug'atida), 2 harf, `PDF`, `abc1`; English
      rejimida kirill, Русский rejimida lotin so'z; Özbekça/Ўзбекча faol (uz → en yo'nalishi yo'q); nishon til yoqilmagan;
      parol/email/URL maydoni, inkognito, takliflar o'chiq.
- [ ] Noto'g'ri joylashuv (LayoutSwap) birinchi: English'da `ghbdtn` → `привет` (Русский yoqiq bo'lsa).
- [ ] Bosib turish → shu so'z uchun sessiyada boshqa chiqmaydi (diskka yozilmaydi).
- [ ] Android 5 da English ↔ Özbekça almashganda takliflar kechikmaydi (`swap_uz.txt` fonda yuklanadi).

### Qo'shimchali shakllar (1.6.0 F1)
- [ ] Özbekça: `universitetlarimizd` → takliflarda `universitetlarimizda`, `universitetlarimizdan`; `mahallamizd` → `mahallamizda`.
- [ ] `Universitetla…` (bosh harf bilan) → taklif ham bosh harf bilan; `qişloğimizd` → `qişloğimizda` (`qişloqimizda` emas).
- [ ] Lug'atdagi davomlar birinchi: `maktabd` → `maktabda, maktabdan, maktabdagi` (1.5.2 dagidek); yaratilgan shakl faqat bo'sh joyda.
- [ ] Tugagan to'g'ri shakl tuzatilmaydi: `sudi`, `saylovi`, `jamiyati`, `diplomatlari` — o'rtada boshqa so'z chiqmaydi.
- [ ] Haqiqiy xato baribir: `xayotga` → `hayotga`, `builan` → `bilan`, `bizing` → `bizning`, `majvud` → `mavjud`.
- [ ] Ўзбекча/Русский/English — o'zgarishsiz (qo'shimcha takliflari yo'q); "tuzatish" sozlamasi o'chiq bo'lsa ham to'ldirish ishlaydi.
- [ ] Qo'pol o'zak + qo'shimcha (masalan, ro'yxatdagi so'z + `lar`) taklif qilinmaydi.

### Tushib qolgan bo'sh joy (1.7.0 F2)
- [ ] Özbekça: `olibkeldim` → o'rtada `olib keldim`; bosilsa `olib keldim ` yoziladi; `olibnkeldim` (böşliq o'rniga n) ham.
- [ ] `Olibkeldim` (gap boshi) → `Olib keldim`; gap o'rtasida `Abdulaziz`, `PDF`, `kitobxon`, `universitetlarimizda` — bo'linmaydi.
- [ ] Tanlangan `olib keldim` keyin shaxsiy so'z sifatida chiqmaydi (Sozlamalar → eslab qolingan so'zlar ro'yxatida yo'q).
- [ ] Ўзбекча `олибкелдим`, Русский `приветмкак` → `привет как`, English `thankyou` → `thank you`.
- [ ] Böşliq bosilgach taklif yo'qoladi, so'z o'zi almashmaydi; parol/inkognito maydonida takliflar yo'q.
### Söz ustida tuzatiş (1.7.0 F3, D-049)
Android 5 / 8 / 15 emulyatorida va Telegram, Chrome (manzil emas — sahifadagi matn maydoni), Gmail da:
- [ ] `Bugun maktbga bordim` — kursorni `mak|tbga` ga qo'ying (barmoq yoki böşliqda surish) → o'rtada `maktabga`; bosilsa
      `Bugun maktabga| bordim` (kursor so'z oxirida, ikki bo'sh joy yo'q, `kitob obni` kabi buzilish yo'q).
- [ ] `to|gri` → `töğri`; imlo tekshiruvi chizig'i ostidagi `xayotimda` ustiga bosish → takliflarda `hayotimda`, bosilsa butun so'z almashadi.
- [ ] `salom| dunyo` → taklif tanlansa `salomlar |dunyo` (yangi bo'sh joy qo'shilmaydi, kursor mavjud bo'sh joydan keyin);
      `salom|, dunyo` → `salomlar|, dunyo`.
- [ ] Kursor so'z boshida (`|maktab`), matn oxirida, matn belgilangan — oldingidek (oddiy takliflar).
- [ ] Matn oxirida tez yozish — sekinlashuv yo'q (kursordan keyingi matn o'qilmaydi — `afterEmpty`); kursorni o'rtaga qo'yib yozish ham silliq.
- [ ] Parol, email, ism, manzil maydoni va inkognito (Chrome yashirin oyna) — so'z ichida ham takliflar butun so'z uchun EMAS (o'qilmaydi).
- [ ] Tanlangan so'z shaxsiy lug'atga tushmaydi (Sozlamalar → eslab qolingan so'zlar).
- [ ] So'z ichida emoji taklifi va "noto'g'ri joylashuv" taklifi chiqmaydi; Ўзбекча/Русский/English ham ishlaydi.
- [ ] **F2 + F3 birga:** `Men olibkeldim uyga` — kursorni `olib|keldim`, `o|libkeldim`, `olibkeldi|m` ga qo'ying → o'rtada
      `olib keldim`; bosilsa `Men olib keldim |uyga` (ikki bo'sh joy yo'q, `m uyga` kabi qoldiq yo'q). `olibkeldim| uyga` ham xuddi shunday.
      Tanlangan `olib keldim` shaxsiy lug'atda yo'q; uni bosib turish (yashirish) — shaxsiy faylga yozilmaydi.
- [ ] Gap o'rtasida `Men Olib|keldim` — bo'linish yo'q (ism qoidasi butun so'z bo'yicha); gap boshida `Olib|keldim` → `Olib keldim`.
- [ ] Matn o'rtasida YANGI so'z yozish (`Men | uyga` → `Men bor| uyga`) va taklifni tanlash: natija `Men bordim |uyga` (ikki
      bo'sh joy yo'q). Tanlangan so'z shaxsiy lug'atga tushadimi — **kuzating** (hozir `pickRecorrect` yo'li o'rganmaydi;
      1.6 da bu holat o'rganilardi — kutilgan xatti-harakat koordinator bilan kelishilsin).
- [ ] Matn oxirida yozayotib, ilova kursordan keyin matn qo'yadigan maydon (qavs/qo'shtirnoqni o'zi yopadigan muharrir):
      `(` → `(|)` — so'z yozib, `)` dan oldin so'z ustida tuzatiş ishlaydimi (`afterEmpty` eskirib qolmasligi kerak).
- [ ] Taklif ko'rsatilgandan keyin ilova matnni o'zgartirsa (masalan, Telegram'da xabar yuborilib maydon tozalansa) va eski
      taklif bosilsa — matn buzilmaydi, takliflar yangilanadi (`pickRecorrect` → `updateSuggestions`).

### Klaviatura nimani biladi (1.8.0 F3, `LearnedList`)
Android 5 / 8 / 15 emulyatorida (4 til yoqilgan, har birida bir nechta so'z yozilgan):
- [ ] Sozlamalar → Eslab qoliş → **Köriş** → tillar sonlari bilan (`Özbekça · N söz · M ibora`); hech narsa o'rganilmagan
      toza o'rnatishda "Köriş" o'chiq.
- [ ] Til tanlansa oyna ≤ 1.5 s da ochiladi (Android 5, 3000 so'z + 20 000 ibora bo'lsa ham), asosiy oqim qotmaydi (ANR yo'q);
      qidiruvda tez yozish silliq (150 ms debounce).
- [ ] Bo'limlar: `Sözlar · N` (soni ↓), `Iboralar · N` (`katta → rahmat · 9`, gap boshi `▸ …`), `Yaşirilgan · N`.
- [ ] Qidiruv: `o'zbek` → `özbek…` topiladi; Ўзбекча ro'yxatida kirill qidiruv; natijasiz — "Topilmadi".
- [ ] So'zni bosish → "Öçiriş" → Toast "Öçirildi", ro'yxatdan va u qatnashgan iboralardan yo'qoladi; **klaviaturani ochib**
      prefiksini yozing — takliflarda darhol yo'q (ilovani qayta ishga tushirmasdan). Telefonni qayta yoqqandan keyin ham yo'q.
- [ ] Klaviatura bilan yozib turib (boshqa ilovada) sozlamaga qaytib o'chirish — keyin klaviatura o'chirilgan so'zni qayta
      yozib yubormaydi (yana yozilmaguncha).
- [ ] Yashirilgan so'z → "Qaytariş" → yana taklif qilinadi.
- [ ] Skrinshot (tugmalar/Assistant) — qora yoki "himoyalangan" xabari; "oxirgi ilovalar" ekranida oyna rasmi ko'rinmaydi.
- [ ] Oyna ochiq turganda Home / oxirgi ilovalar → qaytganda oyna yopilgan (ro'yxat qayta ochilishi kerak).
- [ ] Element matnini uzoq bosish — tanlash/nusxa menyusi chiqmaydi; qidiruv so'zi klaviaturaning shaxsiy lug'atiga tushmaydi.
- [ ] TalkBack: "Köriş" tugmasi nomi, ro'yxat elementlari o'qiladi, sarlavhalar bosilmaydi.
- [ ] Android 8/15, Keystore ishlamaydigan holat (imkon bo'lsa: ilova ma'lumotini saqlab kalitni o'chirish) — oynada
      "Fayl öqilmadi — öçiriş mumkin emas", element bosilganda o'zgarish yo'q, fayl ustidan yozilmaydi.
### Tinish va imlo maslahati (1.8.0 F2)
Telegram, Gmail, Chrome (sahifadagi matn maydoni):
- [ ] Özbekça: `Men bordim lekin` → o'rtada `, lekin`; bosilsa `Men bordim, lekin |` (bitta bo'sh joy), keyin `.` → `lekin.` (bo'sh joy yutiladi).
- [ ] `bordim lek` → o'ngda `, lekin`; `Lekin` (gap boshi), `bordim, lekin`, `va lekin`, `bordim — lekin` — maslahat yo'q.
- [ ] `Ertaga kelasanmi.` → o'rtada `?` → `Ertaga kelasanmi?`, keyingi harf bosh harf bilan; `Uning ismi.` — yo'q.
- [ ] Ўзбекча `бордим лекин`, Русский `я пришёл но` (o'ngda) / `хочу чтобы` (o'rtada); `дом в котором` — yo'q.
- [ ] `, lekin` ni bosib turish → shu maydonda vergul maslahati boshqa chiqmaydi (savol maslahati chiqadi); yangi maydonda — yana bor.
- [ ] Taklif tanlangach ⌫ odatdagidek; parol, email, URL, ism maydonlarida, inkognito va takliflar o'chiq bo'lsa — maslahat yo'q.
- [ ] O'zi yozgan `lekin` (`Men bordim lekin` → `, lekin`) — Sozlamalar → Köriş da `lekin` soni oshadi, keyingi so'z bilan ibora
      (`lekin → …`) yoziladi; `bordim lek` → `, lekin` ham; inkognito/ism maydonida va "Eslab qoliş" o'chiq bo'lsa — hech narsa yozilmaydi.
- [ ] Linguist P1–P3: `Sen lekin`, `Bu ammo` — maslahat yo'q; `Nafaqat men uçun balki` → `, balki`, `U balki` — yo'q; `Uyda non bormi.`,
      `Yaxşimisiz.`, `U kelganmi.` → `?`; `Keladimi yoki yöqmi.` — yo'q; `2026 yil` → o'rtada `2026-yil`, `5 sinf` → o'ngda `5-sinf`;
      `40 daraja`, `100 örin`, `3 guruhga` — yo'q.
- [ ] Kursordan keyin uzun yopishgan so'z (`bordim lekin|` + 35 harf) — vergul maslahati yo'q.
- [ ] Sozlamalar → Eslab qoliş → Köriş: til tanlash oynasi ochiq holda Home → qaytish — oyna yopilgan, ilova qulamaydi (WindowLeaked yo'q).
- [ ] Kursor matn o'rtasida (`bordim lekin| keyin`) — maslahat yo'q (ikki bo'sh joy hosil bo'lmasin).

### Morfologik tuzatish (1.9.0 F1, `MorphFix`)
- [ ] Telegram, Özbekça: `kitobimdq ` (bo'sh joydan oldin) → o'rtada `kitobimda`; `kitoblarimgs` → `kitoblarimga`; `kitpbimda` → `kitobimda`.
- [ ] Tuzatilmaydi: `Toşkentdagilarga`, `kitoblarimizda` (to'g'ri shakl); `kitobimd` (yozilmoqda — davomlar `kitobimdan…`); `KITOBIMDQ`;
      gap o'rtasida `Kitobimdq` (atoqli ot bo'lishi mumkin), lekin `Özbekistonninv` → `Özbekistonning` (o'zak lug'atda atoqli ot).
- [ ] Ўзбекча/Русский/English rejimida — o'zgarishsiz. Parol, inkognito — takliflar o'chiq (mavjud qoida).
- [ ] Tanlangan `kitobimda` oddiy so'z kabi o'rganiladi (D-016: 2 marta); yashirilgan so'z MorphFix'da ham chiqmaydi.
- [ ] (tester, 1.9.0 yakuniy) Söz ustida tuzatiş: `men kitobimdq bor` da kursorni `kitob|imdq` ga qo'ying → o'rtada `kitobimda`, `a`
      belgilangan; tanlang — butun so'z almashadi, ` bor` va bo'sh joy saqlanadi, kursor so'z oxirida.
- [ ] `kitobimdq` ni 2 marta yozib bo'sh joy bilan tasdiqlang (o'rganildi) → keyingi safar `kitobimda` taklif QILINMAYDI. Inkognito
      maydonda esa taklif chiqadi (shaxsiy ro'yxat o'qilmaydi — Corrector bilan bir xil, kutilgan).
- [ ] Eski telefon (2–3 GB RAM, Android 7–8): uzun opechatkalar (`kitoblarimizdagilsrga`, `oilamizdagilsrga`) tez yozilganda
      takliflar qatori kechikmaydi (Release190MorphTest: JDK'da predict p95 1–2 ms → tezlatmadan keyin ~0.4–0.9 ms, pastdagi jadval).

Oflayn: `tests/MorphFixEval.java` (`run_tests.sh` ga kirmaydi — korpus repoda yo'q). Leipzig D-041 bo'linmasi (%25, kirill → yangi lotin,
SuffixEval havzasi 10 925 gap), 3 urug' × 2000 gap, haqiqiy paket, shaxsiysiz, kursor so'z oxirida. "Oldin" — `morphFix = false`.
```
javac -encoding UTF-8 -d /tmp/mf <CORE> tests/MorphFixEval.java
java -Xmx2g -cp /tmp/mf uz.yangialifbo.keyboard.MorphFixEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt tests/data/chat_uz.txt 2000 1,2,3 12
```
2026-10-27, top-3 oldin → keyin (top-1 keyin). R-list — asl so'z lug'atda yo'q, `wellFormed`, o'zagi f ≥ 20 (`MorphFix.stemScoreFreq`):

| Buzish | lug'atda bor (n) | lug'atda yo'q (n) | **R-list** (n) |
|---|---|---|---|
| (a) qo'shni tugma | 94.8 → 94.8% (4743) | 0.0 → 15.4% (13.0) (1257) | 0.0 → 73.8% (62.4) (263) |
| (b) tushib qolish | 88.8 → 88.8% | 3.7 → 14.3% (8.8) | 9.5 → 60.5% (36.1) |
| (c) o'rin almashuvi | 98.0 → 98.0% | 0.0 → 16.6% (13.4) | 0.0 → 79.5% (63.9) |
| (d) qo'shaloq | 95.7 → 95.7% | 0.0 → 16.1% (14.8) | 0.0 → 76.8% (70.7) |
| (e) k↔q, g↔ğ qo'shimchada | 96.9 → 96.9% (924) | 0.0 → 32.5% (26.8) (265) | 0.0 → 82.7% (68.3) (104) |
| **Jami** | 94.4 → 94.4% (19 896) | **0.9 → 16.5%** (13.2) (5293) | **2.2 → 73.5%** (59.2) (1156) |

- O'rtada chiqqan MorphFix tuzatishlarining aniqligi **81.3%** (816 ta; mezon ≥ 70% ✔). Lug'atdagi so'zlar — aynan o'zgarmadi.
- Yolg'on (toza tokenlar, o'rtadagi taklif MorphFix tufayli o'zgargan): Leipzig 165 / 84 479 = **0.195%** (mezon +≤ 0.3 pp ✔); lug'atda yo'q,
  `wellFormed` emas tokenlarda 2.3% (≤ 3% ✔); chat_uz.txt 1 / 636 = 0.16% (≤ 0.5% ✔). Qolganlarning bir qismi korpusning o'z xatosi
  (`samarqanliklar`, `Özbekistonnning`, `masalalri`, `Dasturmizga`); haqiqiy yolg'on — tanilmagan o'zlashma/ism (`şiorlari → şoirlari`,
  `voqelikni → voqealikni`).
- **Mezonlardan farq (halol):** lug'atda yo'q asl so'zlar top-3 **16.5%** (mezon ≥ 55%, top-1 ≥ 40% — bajarilmadi). Bu chegara ma'lumotda:
  bunday ≥ 5 harfli tokenlarning atigi 54.7% i umuman `wellFormed` (qolgani ism, o'zlashma, korpus xatosi — MorphFix ta'rifi bo'yicha
  tiklay olmaydi), f ≥ 20 o'zakli — 20.4% (`Probe`, 4000 gap). R-list **73.5%** (mezon ≥ 75%; 3 × 1000 da 75.9%, 95% oraliq ±2.5 pp) —
  tushib qolish (b) 60.5% eng past (bir nechta to'g'ri shakl: `davlatlara` → davlatlarda/…ka). D-050 tamoyili bo'yicha yoqiq qoldi.
- Sozlash (3 × 1000 yoki 1 × 1000, R-list / yolg'on / aniqlik): spetsifikatsiya bali (faqat o'zak f) 76.8 / 0.48% / 62% → zanjir balli
  (`CHAIN_W` 1) 80.7 / 0.40% / 75% → gap o'rtasida bosh harf o'tkazilmaydi 0.40% → zanjir `uz_suffixes.txt` da bo'lishi shart 77.3 /
  0.20% / 86% (ikki zanjirga bo'lish — 75.5 / 0.34% / 70%, rad etildi) → o'zagi atoqli ot bo'lsa ruxsat +1.3 pp → f ≥ 1000 o'zakka
  jadvalsiz zanjir (`CHAIN_FREE_F`) +0.9 pp, yolg'on +0.02 pp (100 da +2.9 / +0.08 pp). `MIN_STEM_F` 10: lug'atda yo'qlar 20 → 28%,
  lekin tanilmagan tokenlarda yolg'on 3.5% (> 3%) — 20 qoldi. Qisqartiruvchi nomzodni (oxirgi harfni o'chirish) taqiqlash: M7 da
  35 → 18 ta, lekin R-list −1.7 pp — qilinmadi. Lug'atdagi qo'shimchali o'zak (kitoblarim + ga) — recall o'zgarmadi, yolg'on +0.04 pp, rad.
- Boshqa o'lchovlar (oldin → keyin): `PredictEval` uz Leipzig 5.8/16.5/23.8/39.3/KSR 30.1, chat 15.5/28.3/43.2/60.8/43.8, uzc —
  **aynan bir xil**; `SuffixEval` (3 × 2000) M2 40.5/43.7 → 40.6/43.7%, M3 KSR 30.46% =, M4 137 (1.6%) =, M5 96.2% =, M5b 92.6% =,
  M7 7.1 → **7.3%** (1752 → 1808: yozilayotgan so'z oxirgi harfisiz shakl — `aytayaptid` → aytayapti; davomi va jadval to'ldirishi
  yo'q prefikslar, 0.2%); `SpellEval` 0.57% (168) = (`SpellLogic` tegilmagan); `SpaceEval` uz R3 54.9/56.1/55.6, FP3 0.10/0.06/0.07 — aynan
  bir xil (MorphFix bo'linishdan keyin qo'yiladi; oldin qo'yilganda R3 −0.1…−0.3 pp edi); `RecorrectEval` uz (a) top-3
  76.2/72.9/76.9 → **78.6/75.6/79.8%**, toza so'zda o'rtada tuzatish 4.70/4.20/3.60 → 5.11/4.50/3.80% (+0.3 pp, so'z oxiridagi bilan bir xil).
- Tezlik (JDK, bu mashina): `MorphFix.candidates` o'rtacha 0.31 ms, p95 0.77 ms (mezon < 0.5 / < 1.5 ✔); `predict` faqat MorphFix
  ishlashi mumkin bo'lgan (lug'atda yo'q, ≥ 5 harf) kalitlarda 0.32 → 0.55 ms, p95 0.59 → 1.23 ms; barcha prefikslarda (SuffixEval M6,
  65 536 chaqiruv, bitta yugurishda "baza (sfx yo'q — MorphFix ham yo'q)" bilan farq): oldin +0.00 / +0.00 ms, keyin o'rtacha +0.04 ms,
  **p95 +0.21 ms** (mezon +≤ 0.5 ✔). Tezlatma: `Suggester.find`
  faqat `lowerBound` o'rni (ilgari yo'q so'z uchun butun oraliq aylanardi — barcha qidiruvlar tezlashdi), `LanguagePack.stems`
  (f ≥ 20 nusxa), `Corrector` pozitsiya oralig'i, `nextLetters` — 1.1 → 0.3 ms. APK: yangi assets yo'q, debug APK 8 485 657 bayt.

**MorphFix tezlatmasi (2026-10-27, tester topilmasi).** Profil (JFR, MorphFix yo'li): `UzMorph.chain` ~40%, `Suggester.find` ~30%,
qolgani satr/xesh. O'zgarishlar va natija tengligi — CHANGELOG "Tuzatildi". Tenglik: 18 800 kalit (Release190MorphTest urug'i 190 +
7, 8) bo'yicha `corrections`, MorphFix ro'yxati, `predict`, `MorphFix.candidates` (n = 4, 12, sfx'siz) — oldin/keyin **aynan bir xil**;
MorphFixEval (3 × 2000) — barcha raqamlar aynan bir xil (R-list 73.5%, lug'atda yo'q 16.5%, aniqlik 81.3%, yolg'on 0.195%, chat 0.16%).
Tezlik — 368 MorphFix kaliti ("men " + kalit), bitta mashina, ketma-ket (10 o'tish, har ko'rsatkichning eng yaxshisi; -Xint — 1 o'tish), ms:

| Rejim | predict o'rtacha | predict p95 | predict maks | morphFix=false p95 | `MorphFix.candidates` o'rtacha / p95 |
|---|---|---|---|---|---|
| JIT (C2), oldin | 0.47 | 0.96 | 1.95 | 0.27 | 0.26 / 0.71 |
| JIT (C2), keyin | **0.21** | **0.36** | 0.98 | 0.18 | **0.08 / 0.19** |
| C1 (`-XX:TieredStopAtLevel=1`), oldin | 0.80 | 1.63 | 3.58 | 0.46 | 0.42 / 1.22 |
| C1, keyin | **0.40** | **0.71** | 2.39 | 0.31 | **0.15 / 0.36** |
| `-Xint` (interpretator), oldin | 26.4 | 53.0 | 111 | 14.9 | 13.6 / 36.3 |
| `-Xint`, keyin | **13.8** | **28.1** | 88 | 12.8 | **4.7 / 14.0** |

- Mashina yuklangan paytda (parallel jarayonlar) JIT raqamlari ~2 marta katta bo'ladi (oldin p95 1.1–2.1, keyin 0.75–0.95 ms) —
  Release190MorphTest chegarasi p95 ≤ 1.0 ms shu zaxira bilan; tinch mashinada test 0.55 ms ko'rsatdi.
- Eski telefon taxmini: ART (AOT + JIT) C1 va interpretator orasida; JIT × 15 bo'yicha p95 ≈ 5.4 ms (oldin ≈ 14 ms), C1 × 10 ≈ 7 ms —
  10 ms chegarasi ichida. `-Xint` — eng yomon chegara (ART interpretatori ham, CPU ham sekin): MorphFix ulushi p95 ≈ 15 ms
  (oldin ≈ 38 ms); bunday holat faqat birinchi soniyalarda (kompilyatsiyagacha) bo'ladi.
- Eng sekin kalitlar — f ≥ 1000 o'zakli (`bor`, `kel`: zanjir jadvali filtri ishlamaydi, CHAIN_FREE_F), masalan `boringizplar` JIT ~1 ms.
- [ ] Eski telefon (Android 7–8): `boringizplar`, `kitoblarimizdagilsrga` tez yozilganda takliflar qatori kechikmaydi.

### Özgarişni körsatuvçi takliflar (1.9.0 F3, `DiffMarks`)
- [ ] Özbekça: `togri` → o'rtada `töğri`, ö va ğ urg'u rangida va ostida chiziq; barcha mavzularda (Oçiq, Qoronği, AMOLED, Moviy,
      Material You, yuqori kontrast) ajralib turadi va o'qiladi.
- [ ] `xayot` → **h**ayot, `kitobimdq` → kitobimd**a**, `rahmt` → rahm**a**t, `tog` → t**ö****ğ**ri (davom `ri` — oddiy).
- [ ] Belgisiz: `kit` → `kitob`, `Toşkent` (katta-kichik), `maktabga` (to'g'ri so'z), bo'sh joydan keyingi bashorat, emoji taklifi, `, lekin`.
- [ ] English: `yaxshimisiz` → yax**ş**imisiz; `ghbdtn` → `привет` — belgisiz. Söz ustida tuzatiş (`kitob|imdq`) — belgilar bor.
- [ ] Tor slot (uzun so'z, shrift qisqargan) — chiziq harf ostida, qalinligi o'zgarmagan; so'z markazda, siljimagan.
- [ ] TalkBack: o'rtadagi taklifga teginish → "töğri, özgariş: ö, ğ"; belgisiz taklif — faqat so'z; parol maydonida takliflar yo'q.
- [ ] (ixtiyoriy) o'quvchi/keksa bilan 5 daqiqalik kuzatuv — belgilar tushunarlimi; `onDraw` +≤ 0.3 ms (Android 5).

Oflayn: `tests/DiffEval.java` (`run_tests.sh` ga kirmaydi):
```
javac -encoding UTF-8 -d /tmp/de <CORE> $K/DiffMarks.java $K/Theme.java tests/DiffEval.java
java -cp /tmp/de uz.yangialifbo.keyboard.DiffEval app/src/main/assets E:/lz/uzb_community_2017/uzb_community_2017-sentences.txt 1000 1,2,3 10
```
2026-10-27 (3 × 1000 gap, D-041 %25): (i) apostrofsiz 4764 holat, (ii) opechatka 26 824 — belgilangan 100%, belgilar aynan kutilgan
o'rinda 100%; (iii) toza prefiks 266 571 taklif — yolg'on belgi 0, belgili 1.42% (`sar → şar`, `xod → hodisa` — haqiqiy farq);
0.002 ms/chaqiriq.

### Surib yoziş (2.0 F2, beta, `GestureDecoder`)
- [ ] Sozlama o'chiq (standart): harflar ustidan surish — avvalgidek (sirpanish: oxirgi tugma harfi), iz chizilmaydi.
- [ ] Yoqilgach (Sozlamalar → Yozish → "Surib yoziş (beta)"): Özbekça `salom`, `rahmat`, `qalaysiz`; `yaxşi` — `ş` tugmasi orqali **va**
      `s→h` yo'li (ikkalasi `yaxşi`); `töğri` — `ö`/`ğ` tugmalari va `o→'`, `g→'`; English `hello`; Русский `привет`; Ўзбекча `раҳмат`.
- [ ] Iz: 3dp urug' rangida, barmoq ortidan; qo'yib yuborilgach ~0.2 s da so'nadi. Muqobillar takliflar qatorida, bosilsa so'z almashadi;
      darhol ⌫ — butun so'z (va avto bo'sh joy) o'chadi. Ikkinchi surish oldiga bo'sh joy qo'yadi; `,` yopishadi. Gap boshida bosh harf.
- [ ] O'zgarmagan: tez tegib yozish (5 kishi × 50 so'z, surish deb tushunilgan bosish yo'q), uzoq bosish variantlari (`s` → ş), böşliqda kursor,
      ⌫ dan surish, Shift ushlab harf, ikki barmoqli tez yozish. Surish paytida ikkinchi barmoq — hech narsa yozilmaydi.
- [ ] Ishlamaydi: parol, email/URL, raqam/telefon maydoni, belgilar/emoji sahifasi, "Kirillda yozing — lotinda chiqsin", TalkBack yoqiq.
- [ ] Lug'atda yo'q so'z — `Tanilmadi — tegib yozing` yoki boshqa so'z (tegib yoziladi).
- [ ] O'rganish: surilgan so'zdan keyin bo'sh joy — "Klaviatura nimani biladi" da so'z +1; ⌫ bilan o'chirilgani — yo'q; inkognito — yo'q.
- [ ] Qo'lda sifat: 5 kishi × 50 so'z (uz yangi alifbo, `ş` tugmasi va `s→h`), top-1 ≥ 70%; Android 5 telefonda kechikish ≤ 100 ms
      (qo'yib yuborishdan so'z chiqishigacha); bir qo'l rejimi va S–XL o'lchamlarda; landshaft.

### Aqlli tuzatish tartibi va verguldan keyin (2.0 F3, `ErrorModel`)
- [ ] Özbekça: `xudi` → o'rtada `xuddi`, `tallab` → `talab`, `noziq` → `nozik`, `biradi` → `beradi`, `direktore` → `direktori`
      (avval o'rtada `Xudo`, `taşlab`, `oziq`, `biladi`, `direktor` edi); lug'atdagi so'z (`maktab`, `yaxşi`) — tuzatish yo'q, avvalgidek.
- [ ] Qo'shni tugma opechatkasi (`maktsb`, `kitpb`) — tuzatish avvalgidek o'rtada.
- [ ] `Assalomu alaykum, ` → [yaxşimisiz, qalaysiz, işlaringiz] (avval [men, bu, siz]); `Rahmat, ` → [sizga, yaxşiman, hammasi];
      `Salom, qa` → `qa…` bigram davomlari; `1, 2, ` va `Qwxzyq, ` — gap boshi ro'yxati (avvalgidek); Ўзбекча `Ассалому алайкум, ` →
      [яхшимисиз, қалайсиз, ишларингиз]; Русский `Привет, ` va English `Hello, ` — o'zgarmagan ([я, что, ты], [I, the, you]).
- [ ] Vergul maslahati: `bordim lekin` → `, lekin` maslahati chiqadi; tanlangach `bordim, lekin ` dan keyingi takliflar o'zgarmagan.

Oflayn: `tests/ErrorEval.java` (`run_tests.sh` ga kirmaydi). D-041 havzasi (uz — Leipzig %25 kirill → yangi lotin, uzc — kirill
qatorlari, ru/en — Tatoeba %50) qat'iy urug' bilan aralashtirilib dev (juft) / test (toq) ga bo'linadi; konstantalar faqat dev'da
tanlandi (`-Dgrid=0.2,0.35,0.5,0.7`), test — bir marta. Har gapdan lug'atdagi ≥ 4 harfli so'z: **slip** (qo'shni tugma, `RecorrectEval`
generatori) va **mistake** (ErrorModel juftlari; tur — qo'llanadiganlar ichidan tasodifiy: `sub` — almashtirish juftlari, `double-` —
qo'shaloq harf tushishi, `double+` — undoshni qo'shaloqlash, `ng` — ng → n, `soft` — ru ь), kursor so'z oxirida; har misol `ErrorModel.ON`
false/true bilan juft o'lchanadi.
```
javac -encoding UTF-8 -d /tmp/ev <CORE, ErrorModel bilan> $K/WordAtCursor.java tests/RecorrectEval.java tests/ErrorEval.java
java -cp /tmp/ev uz.yangialifbo.keyboard.ErrorEval app/src/main/assets uz leipzig_holdout.txt 2000 1,2,3 test [misollar]
java -cp <CORE> uz.yangialifbo.keyboard.PredictEval app/src/main/assets uz tests/data/chat_uz_comma.txt 200 1   # -Dcomma=0 -Dem=0 — "oldin"
```
Dev panjarasi (3 urug'): bonus 0.2 → 0.7 bilan "mistake" top-1 bir tekis oshadi (uz +0.7 → +1.8, ru +0.9 → +3.1 pp), slip buzilishi
0–2 / ~1800 — chegara 0.7 (qo'shni tugma bonusi) dan oshirilmaydi (spetsifikatsiya), shuning uchun barcha 6 konstanta 0.7
(MorphFix `PHONETIC_BONUS` bilan bir xil). `NG`, `RU_SOFT` ta'siri kichik (misollar kam). **Test qismi (3 × 2000, bir marta):**

| Til | slip top-1 oldin → keyin | **mistake top-1** | mistake top-3 | buzilgan (avval top-1 to'g'ri) | toza so'z: tuzatish / natija farqi | mezon |
|---|---|---|---|---|---|---|
| uz | 90.1 → 90.1% | 85.2 → 87.1% (**+1.9 pp**) | 91.2 → 91.7% | 0.01% | 2.82/2.44/3.20% — o'zgarmadi / 1 | slip ✔, +5 pp ✘ |
| uzc | 93.5 → 93.5% | 88.7 → 90.5% (**+1.8 pp**) | 93.8 → 93.9% | 0.02% | o'zgarmadi / 1 | slip ✔ |
| ru | 91.8 → 91.6% (−0.2) | 88.7 → 91.8% (**+3.1 pp**) | 95.5 → 95.9% | 0.10% | o'zgarmadi / 1 | ✔ (+3 pp, slip ≥ −0.3) |
| en | 89.9 → 89.8% (−0.1) | 87.2 → 89.9% (**+2.6 pp**) | 94.7 → 95.1% | 0.05% | o'zgarmadi / 0 | slip ✔, +3 pp ✘ |

Turlar bo'yicha (uz, urug' 1/2/3): `sub` 81.4/83.4/84.2 → 84.3/86.2/86.8%, `double-` 80.3/75.0/60.9 → 85.2/75.0/65.2%, `double+`
89.0/87.9/86.7 → 90.1/89.0/88.0%, `ng` 86.7/65.0/65.5 → 86.7/70.0/69.0%. ru `sub` 79–80 → 84–86%, en `sub` 77–79 → 82–83.5%.
- **+5 pp (uz) bajarilmadi — ma'lumot chegarasi:** "mistake" da oldin ham top-1 85% (lug'atdagi so'z, raqobatchi kam); keyin top-3 dan
  tashqarida 8.3% (bularni hech qanday tartib tiklamaydi: `tumann` → `tumanni` — lug'atda davomi bor, D-015 bo'yicha tuzatish yo'q;
  `borliginni` — nomzod yo'q) — top-1 ning yuqori chegarasi ~+6.5 pp. Qolgan qismida raqobatchi ln-chastotada 0.7 dan ko'p
  oldinda (`yile` → `yil` > `yili`, `kadam` → `dadam` > `qadam`) — buni faqat 0.7 dan katta bonus o'zgartiradi (opechatka ustunligi
  buziladi — rad etilgan).
- **Toza so'z:** lug'atdagi so'zga tuzatish tuzilishi bo'yicha chiqmaydi (`corrections()` `ErrorModel` dan oldin qaytadi); lug'atda yo'q
  toza so'zlarda (ismlar) tuzatish chiqqan ulush **aynan bir xil**, faqat 0–1 holatda nomzodlar tartibi o'zgardi. `ErrorModelTest`:
  `ON = false` — 2.0 gacha bo'lgan algoritm (testdagi nusxa) bilan 4 tilda ~380 kalitda bayt-bayt bir xil, nomzodlar to'plami o'zgarmaydi.
- **MorphFix** — oraliqli `Corrector.candidates(…, from, to)` ErrorModel'siz (MorphFix.Window yakuniy ballni o'zi takrorlab kesadi):
  `MorphFixEval` R-list 73.5%, lug'atda yo'q 16.5%, aniqlik, yolg'on 0.195%, chat 0.16% — aynan bir xil (faqat qavsdagi "lug'atda bor"
  top-1 87.0 → 87.2%).
- F1 ning B ro'yxatidagi TYPO qatorlari (`proof_uz.tsv`) hali yo'q — F1 bilan birga o'lchanadi.

**Verguldan keyin** (`PredictEval` ikkinchi qatori — faqat verguldan keyingi so'zlar; seed 1). Chat to'plamida vergul yo'q edi —
`tests/data/chat_uz_comma.txt` (o'sha 200 gap, imlo qoidasi bo'yicha 50 vergul qo'lda qo'yilgan: undov/murojaat/kirish so'zidan keyin,
bog'lovchisiz qo'shma gap; vergulsiz shakli `chat_uz.txt` bilan aynan bir xil) va `chat_uzc_comma.txt` (`Transliterator.toCyrillic`,
vergulsiz shakli `chat_uzc.txt` bilan aynan bir xil). Linguist ko'rib chiqishi kerak.

| To'plam | keyingi so'z top-3 oldin → keyin | 1 harf top-3 | butun to'plam (keyingi/1/2/3 harf/KSR) |
|---|---|---|---|
| uz chat_uz_comma (50) | 2.0 → 2.0% | 26.0 → **30.0%** | 15.5/27.9/42.9/60.8/43.8 → 15.5/28.3/43.2/60.8/43.8% |
| uzc chat_uzc_comma (50) | 2.0 → 2.0% | 24.0 → **30.0%** | 14.8/26.1/38.6/56.2/38.9 → 14.8/26.5/39.0/56.3/39.0% |
| uz Leipzig (1265) | 2.8 → 2.7% | 14.1 → 14.4% | 5.8/16.5/23.8/39.3/30.1 — o'zgarmadi |
| uzc Leipzig (1265) | 2.8 → 3.2% | 19.0 → 19.7% | 16.8/32.7/42.7/56.2/44.2 → 16.8/32.8/42.7/56.2/44.2% |
| ru Tatoeba (624) / en (251) | 26.3% / 11.2% — o'zgarmadi (yoqilmagan) | 63.0% / 47.7% | o'zgarmadi |

- Chat "keyingi so'z top-3 +3 pp" **bajarilmadi**: verguldan keyingi takliflar endi vergulsiz matndagi bigram bilan aynan bir xil
  (`CommaProbe`: 50 joyda vergulsiz matn ham 1/50 topadi) — bu joylardagi chat davomlari (`Salom, bugun`, `Rahmat, oğaynim`) n-gramda
  yo'q; 1 harfdan to'ldirish esa +4…+6 pp. Bigram vergul ichi va orti davomlarini ajratmaydi (`Salom, ` → [yaxşimisan, aytdi, ayt]).
- ru/en da yoqilmadi: ularning n-gramida har bo'lak boshi `<s>` (`что`, `который`, `and`) — gap boshi ro'yxati kuchliroq; yoqilganda
  verguldan keyingi so'z ru 26.3 → 6.9%, en 11.2 → 4.8%, ru butun to'plam keyingi so'z 24.3 → 23.2% tushardi (`Predictor.commaBigrams`).
- PunctHints bilan to'qnashuv yo'q: `, lekin` maslahati chiqadigan joy (`bordim lekin`) va tanlangandan keyingi `bordim, lekin ` — kontekst
  `prev1 = lekin`, natija bayt-bayt bir xil (`PredictorTest`); `PunctEval` `Predictor`ni ishlatmaydi.

Boshqa o'lchovlar (oldin → keyin): `SpellEval` 168 so'z (0.57%) — o'zgarmadi (faqat takliflar tartibi: `burganingiz` →
[borganingiz, berganingiz]); `SpaceEval` (4 til × 3 urug') R/FP — aynan bir xil; `SuffixEval` M2/M4/M5 o'zgarmadi, M3 KSR 28.99 → 29.00%;
`RestoreEval` "keyin" (tiklash yoqiq) a 93.5% / b 96.1 → 96.0% / c 98.6% (tiklashsiz "oldin" uzc c 68.0 → 66.1% — tiklash yo'lida
ko'rinmaydi); `RecorrectEval` (a) opechatka top-1 uz 73.9/75.5/77.5 → 73.9/75.5/77.4, uzc 85.9/85.9/85.6 → …/85.5, ru 84.1/85.8/84.9 →
83.5/85.8/84.7 (o'rtacha −0.27 pp), en 87.4 → 87.2%; top-3 — barcha tillarda o'zgarmadi. Tezlik: `ErrorEval` predict (tuzatish
holatlari) o'rtacha/p95 ON va OFF farqi ≤ 0.01 ms (uz p95 0.231–0.446 ms; OFF birinchi o'lchangani uchun ON biroz tezroq chiqadi —
o'lchash tartibi), `PredictEval` o'rtacha 4 tilda o'zgarmadi; APK: `ErrorModel` ~1.5 KB.

### ★ "Aa" → Tekşiriş (2.0 F1, `Proofreader`, `ProofSession`)
Qo'lda (telefonda):
- [ ] **Telegram**: `Hurmatli ustoz ertaga darsga kelolmayman çunki kitobimdq vazifa qolgan togri tuşunasiz degan umiddaman. 3 sinf bilan
      uçraşuv bormi.` → "Aa" (matnda `togri` bor — qisqa bosish avval tiklaydi; Tekşiriş — ikkinchi qisqa bosishda yoki bosib turganda) → **Tekşiriş** → 5 xato: `, çunki` · `kitobimda` · `töğri` · `3-sinf` ·
      `bormi?`; har birida xato so'z ilovada belgilanadi, o'rta — tuzatadi va keyingisiga o'tadi, `›` — o'tkazadi, `‹` — qaytadi (`✓ …`),
      oxirida `Tayyor: N tuzatildi, M ötkazildi`. Telegram `getExtractedText` bermasa — maslahat chiqadi; matnni belgilab qayta bosing.
- [ ] Tuzatishdan keyin darhol ⌫ — o'sha tuzatish qaytadi (yana ⌫ — oldingisi); xato belgilangan paytda harf bosilsa — belgilash so'z
      oxiriga yig'iladi, harf so'zdan keyin yoziladi (so'z o'chmaydi); boshqa joyga bosilsa — qator yopiladi.
- [ ] O'rtani bosib turish — muqobillar (`iltmos` → `iltimos …`), tanlangani qo'llanadi. `✕` — qator yopiladi, belgilash yig'iladi.
- [ ] **Chrome**: manzil qatori (URL) — "Aa" xira, ishlamaydi; sahifadagi oddiy matn maydonida — ishlaydi. **Gmail**: xat matni (uzun,
      ko'p qatorli) — tekshiradi; mavzu maydoni — ishlaydi; qabul qiluvchi (email) — "Aa" ishlamaydi. Parol maydoni — "Aa" yo'q.
- [ ] **Uzun matn** (> 10 000 belgi, masalan nusxalangan maqola): `Faqat kursor atrofi tekşirildi`; belgilangan qismi — to'liq.
- [ ] Belgilanmaydi: `Dilnoza`, `Telegramdagilarga`, `ok`, `meeting`, `o'g'il` (eski alifbo), `https://…`, `@nik`, `#teg`, `400 dan`, `BMT`,
      ≥ 2 marta yozilgan shaxsiy so'z. Ўзбекча matn: `кандай ахвол` → `қандай`, `Тoшкент` (lotin o) → `Тошкент`, `, лекин`.
- [ ] Tuzatilgan so'zlar o'rganilmaydi ("Klaviatura nimani biladi" ro'yxatida paydo bo'lmaydi); inkognito maydonda ham ishlaydi, shaxsiy
      so'zlar ishlatilmaydi.
- [ ] TalkBack: o'rta — "Xato 2 dan 5: kitobimdq. Tuzatiş: kitobimda, özgariş: a"; "Oldingi xato", "Keyingi xato", "Yopiş".
- [ ] 320dp ekran: 4 tanlov (`Tekşiriş · Ўзбекча · Yangi lotin · Eski: oʻ sh`) sig'adi; Tekşiriş qatori o'qiladi.
- [ ] **Android 5 tezligi**: 1000 so'zli matn ≤ 3 s (mo'ljal ≤ 500 ms), UI qotmaydi (fon oqimi); tahlil paytida tugma bosilsa — bekor,
      `Tekşirilmoqda…` yo'qoladi.

Avtomatik: `tests/ProofreaderTest.java` (xarita Source: ustunlik, KIND_ON, bekor qilish, MAX_ISSUES, takliflar tozaligi; haqiqiy paket: ROADMAP
misoli aynan 5 masala, belgilanmaydiganlar, JOIN chegaralari, shaxsiy so'z, 300 tasodifiy matn invariantlari, 15 000 belgi, uzc/ru/en, tezlik),
`tests/ProofSessionTest.java` (siljish, undo, chegaralar; 1000 tasodifiy matn × barcha tuzatishlar: `found` 100% mos, undo → asl matn),
`tests/Release200ProofTest.java` (tester: kesh kaliti — gap boshi/defis, apostrof turlari `' ʻ ʼ ‘ ’ \``, NBSP, `\n`/CRLF, `12 345 yil`,
`bormi...`, `u ga`/`bu da`/`men ga`, uzc/ru/en, juda uzun so'z, bekor qilish qisman natija bermaydi, KIND_ON hammasi o'chiq, `window()`
300 tasodifiy matn, ProofSession 2000 × 40 tasodifiy prev/next/apply/undo — bo'sh va qo'shni tuzatishlar bilan).

Qo'shimcha qo'lda (tester, 2.0 F1 kod o'qishidan):
- [ ] Tuzatishdan keyin ⌫ ni **bosib turish**: 1-bosish — oxirgi tuzatish qaytadi va so'z belgilanadi; takror (`onDeleteRepeat`) — belgilash
      yig'iladi va qaytarilgan so'z harfma-harf o'chadi. Kutilgan xatti-harakatmi — qaror qiling.
- [ ] Matnda apostrofsiz so'z (`togri`) yoki eski alifbo bo'lsa, "Aa" ni **qisqa** bosish — matn darhol o'giriladi/tiklanadi, Tekşiriş tanlovi
      chiqmaydi (faqat bosib turishda). ROADMAP misoli aynan shunday matn — qisqa bosishda nima bo'lishini tekshiring.
- [ ] O'rtani bosib turish → muqobillar ochiq → ⌫: oxirgi tuzatish qaytadi, muqobillar yo'qoladi, Tekşiriş qatori qaytadi; keyingi o'rta
      bosish to'g'ri masalaga qo'llanadi.
- [ ] Tuzatish bitta bo'lgan masalada o'rtani bosib turish — hech narsa bo'lmaydi (bosish ham qo'llanmaydi), qo'yib yuborgandan keyin
      oddiy bosish ishlaydi.
- [ ] **Chrome/WebView** maydoni (masalan, sayt formasi): tuzatish va ⌫ bilan qaytarish — `setSelection` + `getSelectedText` bitta batch ichida;
      "Matn özgargan" yolg'on chiqmasin, boshqa so'z almashmasin.
- [ ] Xato belgilangandan keyin 0.7 s ichida matnning boshqa joyiga bosish — sessiya yopilmasligi mumkin; keyin o'rta bosilsa, tuzatish baribir
      to'g'ri joyga qo'llanadi (yoki "Matn özgargan"), boshqa joy buzilmaydi.
- [ ] Yakun (`Tayyor: …`) ko'rsatilgan holda boshqa joyga bosish — sessiya yopiladi; `Tayyor` yozuvi qancha turishini tekshiring.

### 2.0 integratsiya: Tekşiriş + surib yoziş + xato modeli birga (tester, 2026-10-28)
Avtomatik: `tests/Release200Test.java` (AlifboIME manba-qo'riqchisi — proof → gesture tartibi, ⌫ guardlari undoProof → undoConvert →
undoGesture, maydon boshlanishi/yopilishida tozalash, onGesture'da endProof; "Aa" CONV_SAME; Tekşiriş ↔ WordAtCursor/PunctHints;
GestureDecoder S–XL / bir qo'l / raqamlar qatori; F3 + DiffMarks). Qo'lda ("Surib yoziş (beta)" yoqiq):
- [ ] Tekşiriş ochiq, xato so'z belgilangan → harflar ustidan surish: belgilangan so'z **o'chmaydi**, belgilash so'z oxiriga yig'iladi,
      surilgan so'z undan keyin (bo'sh joy bilan) yoziladi, Tekşiriş qatori yopiladi, surish muqobillari chiqadi.
- [ ] Tuzatish qo'llangandan keyin (`⌫ — qaytariş` ko'rinib turganda) surish → so'z kursorda yoziladi; darhol ⌫ — **surilgan so'z** o'chadi
      (Tekşiriş tuzatishi emas).
- [ ] `Tekşirilmoqda…` paytida surish — tahlil bekor, maslahat yo'qoladi, natija kech kelib chiqmaydi.
- [ ] Surilgan so'z muqobillari ko'rinib turganda "Aa" ni bosib turish → Tekşiriş: muqobillar o'rnida Tekşiriş qatori; `✕` dan keyin eski
      muqobillar qaytmaydi (yoki qaytsa — bosilganda to'g'ri so'z almashadi, boshqa joy buzilmaydi).
- [ ] Surishdan keyin "Aa" qisqa bosish (eski alifbo bor matn) → darhol ⌫ — "Aa" o'girishi qaytadi (surilgan so'z o'chmaydi).
- [ ] Tekşiriş ochiq paytida böşliqda kursor surish (0.7 s ichida va keyin) — sessiya yopiladi yoki tuzatish baribir to'g'ri joyga qo'llanadi.
- [ ] ROADMAP misoli (`togri` bor) — "Aa" **qisqa** bosish `1 söz tiklandi` deydi va tanlov chiqmaydi (yuqoridagi Telegram qadamidagi
      "tanlov chiqadi" faqat ikkinchi qisqa bosishda yoki bosib turishda to'g'ri); ikkinchi qisqa bosish — `[Tekşiriş] [Ўзбекча] [Eski]`,
      Tekşiriş 4 masala topadi.
- [ ] Bir qo'l rejimi (chap/o'ng) va S/XL o'lchamda surish — `salom`, `rahmat`, `yaxşi` tanilishi M dagidek.

**Oflayn baholash** — `tests/ProofEval.java` (`run_tests.sh` ga kirmaydi; D-041):
```
javac -encoding UTF-8 -d build/eval <CORE> $K/SpellLogic.java $K/TextRestorer.java $K/PunctHints.java $K/Proofreader.java $K/ProofSession.java tests/ProofEval.java
java -cp build/eval uz.yangialifbo.keyboard.ProofEval A app/src/main/assets uzb_community_2017-sentences.txt 1000 1,2,3 [misollar]
java -cp build/eval uz.yangialifbo.keyboard.ProofEval B app/src/main/assets tests/data/proof_uz.tsv dev|test
java -cp build/eval uz.yangialifbo.keyboard.ProofEval C app/src/main/assets <sharhlar.txt> build/proof_c_review.tsv 1000 200
java -cp build/eval uz.yangialifbo.keyboard.ProofEval Cscore build/proof_c_review.tsv
#   tajriba: -Dmorph.last=N, -Doff=MORPH,SPLIT, -Dshowkind=TYPO
```
**A (sun'iy, 2026-10-28):** Leipzig ajratilgan qismi (gap % 25 == 0), kirill → yangi lotin (tutuq ʼ), 3 urug' × 1000 gap; har gapga 0–3 xato
(~5% token, ehtimoliy yaxlitlash), tur ulushi: qo'shni tugma 20, tushish 15, qo'shaloq 8, o'rin 5, apostrofsiz/diakritikasiz (ö ğ ş ç ʼ —
so'zdagi hammasi) 15, x↔h q↔k 8, -lik↔-liq -ga↔-ka/qa 5, yopishgan 5, ajralgan qo'shimcha 4, vergul 6, defis 3, savol 3, gomoglif (lotin
so'zda kirill о а е) 3%; mavjud joy bo'lmasa boshqa tur tanlanadi (Leipzig'da vergul/savol joylari kam). Xato so'z — kichik harfli, ≥ 3 harf,
raqam/defis yopishmagan. **Oltin rasmiy imloga keltirildi:** tartib son defisi (`2009 yil` → `2009-yil`, 223 joy — D-052, korpus odati qoida
emas); boshqa hech narsa o'zgartirilmadi. "Topildi" — masala xato oralig'ini kesadi; "top-1" — `fixes[0]` qo'llansa matn aynan shu xato
tuzatilgan matnga teng; "aniqlik" — shikastlangan matndagi masala biror xatoni kesadi.

| Xato turi (Leipzig, 3 × 1000) | n | topildi | top-1 | top-3 |
|---|---|---|---|---|
| qo'shni tugma | 496 | 54.8% | 87.9% | 91.9% |
| harf tushishi | 376 | 44.7% | 63.7% | 83.3% |
| qo'shaloq/ortiqcha | 208 | 58.2% | 98.3% | 99.2% |
| o'rin almashuvi | 138 | 58.7% | 82.7% | 93.8% |
| apostrofsiz/diakritikasiz | 375 | 78.4% | 98.3% | 98.3% |
| fonetik x↔h q↔k | 189 | 58.2% | 88.2% | 91.8% |
| qo'shimcha moslashuvi | 68 | 17.6% | 75.0% | 75.0% |
| yopishgan so'z | 126 | 69.8% | 93.2% | 93.2% |
| ajralgan qo'shimcha | 77 | 100% | 100% | 100% |
| vergul / defis / savol | 4 / 13 / 1 | 100% | 100% | 100% |
| gomoglif | 76 | 100% | 100% | 100% |
| **jami** | 2147 | **61.3%** | **89.6%** | **94.0%** |

- **Toza matn (xatosiz nusxa) yolg'on belgi: 0.88%** token (43 524) — TYPO 0.43, RESTORE 0.31, MORPH 0.06, SPLIT 0.06, PUNCT 0.01, JOIN 0,
  MIXED 0%. Bu raqam yuqori chegara: Leipzig community korpusida haqiqiy xatolar ko'p (`xamma`, `xam`, `uziga`, `fakat`, `bulsa`, `axvol`),
  ular ham "yolg'on" sanalgan. Chat (200 gap, 640 token): 7 belgi = 1.09% — **yettalasi ham rasmiy imlo bo'yicha haqiqiy xato** (`qöngiroq` ×4
  → `qönğiroq`, `sağindim` → `soğindim`, `sağayib` → `soğayib`, `Oğlingiz` → `Öğlingiz`), haqiqiy yolg'on 0.
- Aniqlik (shikastlangan matn): TYPO 79.6%, RESTORE 70.6%, SPLIT 77.5%, JOIN 97.5%, MIXED 100%, PUNCT 81.8% (22; 4 "yolg'on" — korpusda
  `lekin`/`balki` oldidagi tushib qolgan vergul, qoida bo'yicha to'g'ri belgi), MORPH 52.0% (50).
- So'z opechatkasi: asl so'z lug'atda (f > 0) — topildi 65.3% (mezon 80% ✘), top-1 84.5%; lug'atda yo'q — 6.9%. Topilmaganlar: opechatka
  boshqa lug'at so'ziga aylangan (124 ming so'zning ~78 mingi f = 0 imlo yozuvlari — real-word xato, doirada emas) yoki `SpellLogic` konservativ
  qoidasi (nomzod f < 10, o'zak + qo'shimcha ko'rinishi).
- Apostrofsiz/diakritikasiz 78.4% (mezon 90% ✘): `ş → s`, `ç → c` tushishi ham shu turda (TextRestorer faqat belgi qo'shadi, `s` → `ş`
  skeletda yo'q) va f = 0 yozilgan shakl to'smasligi uchun variant ≥ 3 sharti (D-048).
- MORPH: cheklovsiz (yozish paytidagi MorphFix) — yolg'on 0.42%, aniqlik 41% (lug'atda yo'q to'g'ri so'zlar: `xonadondan → xonadandan`,
  `forumda → borumda`); tayyor matnda tahrir faqat oxirgi 2 harfda (`MORPH_LAST`) — yolg'on 0.06%, aniqlik 52%, topish +1.1 pp.
  Panjara (1 urug'): birinchi farqli harf ≥ 1/3, o'zak f ≥ 100/200/1000, faqat dum — aniqlik 38–50% dan oshmadi.
- Tezlik (JDK 21, qizigan): Leipzig 1000 so'z ~35 ms (spell 27 ms — noma'lum tokenlar Corrector'da), chat ~17–40 ms; ProofEval bo'laklari
  (shikastlangan, sovuq JIT bilan) o'rtacha 76 ms, p95 163 ms (mezon p95 ≤ 300 ✔). `ProofreaderTest` 1000 so'z o'rtacha 41 / p95 53 ms.
- **C (haqiqiy, oltinsiz; 2026-10-28, `tools/.cache/uz_UZ_negative.txt` 1000 gap):** 7 405 token, 384 belgi = 5.2 / 100 token (TYPO 271,
  RESTORE 45, SPLIT 36, PUNCT 19, MORPH 7, JOIN 6). Sharhlar so'zlashuv va eski/aralash alifboda (`kop`, `boladi`, `malumot`) — belgilarning
  aksariyati haqiqiy xato. 200 belgilik namuna `build/proof_c_review.tsv` da — **linguist baholashi kerak** (`Cscore`, mezon ≥ 70%).
- **B** — `tests/data/proof_uz.tsv` hozircha faqat shablon (format va mezonlar sarlavhada) — linguist 300 xatoli + 200 "qiyin to'g'ri" gap yozadi.

### 1.8.0 integratsiya: F1 + F2 + F3 (tester, 2026-10-27)
- [ ] English + Özbekça: `bordim lekin` → o'rtada faqat `lekin` (CrossLang), vergul maslahati yo'q; bosilgach `bordim lekin ` + Özbekça —
      vergul maslahati qaytmaydi (hozirgi xulq; vergul kerak bo'lsa foydalanuvchi qo'lda qo'yadi).
- [ ] English: `Siz kelasizmi` → `kelasizmi` taklifi → bosing → `.` → `Siz kelasizmi. ` va o'rtada `?` → `Siz kelasizmi? `, keyingi harf bosh.
- [ ] Telegram: `, lekin` ni bosib turib yashiring → xabarni yuboring → yana `bordim lekin` yozing: maslahat chiqmasligi kerak (shu maydon);
      (2026-10-27: `restarting=true` bo'lsa punctMuted tozalanmaydi — chiqsa, ilova maydonni yangi deb ulagan, qayd qiling).
- [ ] Söz ustida tuzatiş bilan: `bordim lekin| keyin` va `bordim lek|in` — tinish maslahati yo'q, faqat so'z tuzatish takliflari.
- [ ] Sozlamalar → **Köriş** til tanlash oynasi ochiq turganda ekranni burang — ilova yiqilmaydi (logcat'da `WindowLeaked` bo'lsa qayd qiling);
      ro'yxat oynasi ochiq turganda burilsa — oyna yopiladi, qayta ochiladi.
- [ ] "Klaviatura nimani biladi" da so'z o'chirilgandan keyin boshqa ilovada imlo tekshiruvi (qizil chiziq) shu so'zni endi tanimaydi.

### 1.8.0 yakuniy qayta test (tester, 2026-10-27; avtomatik qismi — `Release180Test`)
- [ ] `bordim lekin` → `, lekin` o'rtada; yon slotlarda `lekinni/lekinga/lekinda` bo'lmasligi kerak (Suffixes tuzatilgach; hozir bor).
      Xuddi shunday `çunki`, `yoki`, `biroq`, `balki` (faqat `balkim` kabi lug'atdagi so'zlar).
- [ ] Köriş tugmasini bosing va darhol bildirishnoma pardasini torting (onPause, onStop emas) → pardani yoping: til tanlash oynasi
      chiqsa — qayd qiling (fon oqimi `learnedSeq` ni tekshirmaydi; kutilgan: oyna chiqmaydi yoki qulamasdan yopiladi).
- [ ] Kursordan keyin `'` bilan boshlanadigan uzun yopishgan matn (`bordim lekin|'abc…` 32+ belgi) — vergul maslahati chiqsa qayd qiling
      (ASCII apostrof harf emas — afterOk true bo'ladi; kam uchraydi).
- [ ] English: `qalaysan`, `bilmadim`, `jonim` → **o'ngda** o'zgarishsiz (emoji bo'lsa — chapda); `korishguncha` → o'rtada `körişgunça`,
      `inshaalloh` → `inşaalloh`, `xop` → `xöp`; `Toshkent` (atoqli ot) — taklif yo'q.
- [ ] Gap o'rtasida `korx` → `korxona` (kichik harf), `hayit` → kichik; `Toşk` → `Toşkent`.

### 1.9.0 integratsiya: F2 + F3 (tester, 2026-10-27; avtomatik qismi — `Release190Test`)
- [ ] **Sakrash tugma chetida** (Aqlli tegiş yoqiq — standart): "Keksalar uçun" → `a` ni tugmaning `s` tomonidagi chetiga bosing va
      0,1 s ichida o'sha joyga yana tegining (`salo` + `o` o'ng chetda ham). Kutilgan: ikkinchi bosish tashlanadi. Hozir (Release190Test, oflayn)
      12–22% hollarda qo'shni harf (`a→s`, `i→k`, `о→р`) yoziladi — filtr dekoder tanlagan harfni tekshiradi. Tuzatilgach qayta sinang.
- [ ] Aqlli tegiş o'chiq holda xuddi shu — har doim tashlanadi (solishtirish uchun).
- [ ] Shift ushlab turib harf (shift-chord): `salom` + darhol (0,15 s ichida) Shift ushlab `M` → `M` yozilishi kerak (kam uchraydi; tashlansa qayd qiling).
- [ ] Yuqori kontrast + emoji paneli: pastki ABC / böşliq / ⌫ va tablar chegarasi ko'rinadimi (hozir tugmalar fondan 1.2:1, chegara chizilmaydi).
      Bosilgan harf oynasi va variantlar oynasi — kulrang chegara bilan ajralib turadi.
- [ ] Uzoq bosiş — Uzun (0,9 s): harf variantlari, bo'sh joyni bosib turib til almashtirish (D-042), ⌫ takrori (~0,93 s dan, sekin) — barchasi
      0,9 s; emoji panelidagi ⌫ takrori va taklifni bosib turish (yashirish) — hozir eski vaqtda (0,38 s / 0,6 s), qayd qiling.
- [ ] "Keksalar uçun" ni klaviatura sozlash ekranining sinov maydonida ochiq turganda bosing → `recreate()` dan keyin klaviatura yangi
      o'lcham va mavzuda chiqadi (onStartInputView qayta o'qiydi); boshqa ilovaga o'tganda ham.
- [ ] Parol maydonida "Keksalar uçun" yoqiq: `aa` tez — ikkalasi yoziladi; tugma ovozi hamma tugmada bir xil.
- [ ] AMOLED: takliflar qatorida belgili taklifni bosib turing — bosilgan fonda belgi rangi (2.5:1) ko'rinadimi (chiziq bor).
- [ ] DiffMarks: `kitobildim` → `kitob oldim` (faqat `o` belgilangan, bo'sh joy emas); Ўзбекча `кандай` → **қ**андай; CAPS `TOGRI` → `TÖĞRI` (ö, ğ).

### Pastki qator va bo'sh joyni bosib turish (1.5.1, D-042)
- [ ] Özbekça: 3-qator `⇧ z x c v b n m ç ⌫` (⇧ va ⌫ keng), pastki qator `?123 , ' [bo'sh joy] . ş ⏎`; 🌐 tugmasi yo'q.
      Raqamlar qatori bilan/usiz, landshaft, bir qo'l (chap/o'ng), Kiçik/Juda katta o'lchamda — tugmalar kesilmagan, ş va ' tor emas.
- [ ] Ўзбекча/Русский/English: pastki qator `?123 , ъ/' [bo'sh joy] . ⏎`, bo'sh joy kengroq.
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

### Navigatsiya paneli chetlari (Android 15+, edge-to-edge; `AlifboIME.barInsets`)
- [ ] Android 15/16, imo-ishora navigatsiyasi: to'liq ekranli ilovada (video pleyer, o'yin, brauzer to'liq ekran) matn maydoni
      ochilganda panel chiqib keladi — pastki qator (`?123 , böşliq . ⏎`) panel ostida qolmaydi, tugmalar to'liq bosiladi.
- [ ] Xuddi shu 3 tugmali navigatsiya (◁ ○ □) bilan: oddiy ilova va immersive ilovada — pastki qator panel ustida.
- [ ] Bir ilovadan (immersive) boshqasiga (oddiy) o'tib klaviaturani qayta ochish — chetlar qayta hisoblanadi
      (`requestApplyInsets`), ortiqcha bo'sh joy ham, yopilish ham yo'q.
- [ ] Gorizontal holat, 3 tugmali navigatsiya (panel yonda) va kesikli telefon: klaviatura panel/kesik bilan yopilmaydi;
      variantlar oynasi (`a` ni bosib turish), harf ko'rinishi (preview), uzoq bosishda barmoq ostidagi variant tanlanishi —
      tugma ustida, yon panel kengligiga **siljimagan** (offX popup.getLeft ni ayiradi). Chap va o'ng chetdagi tugmalarda ham.
- [ ] Android 11–14 va 5–10 (emulyator): pastda ortiqcha bo'sh joy paydo bo'lmagan (avvalgidek), popup joyi o'zgarmagan.
- [ ] Gorizontal holat + yon panel: emoji paneli, takliflar qatori va Tekşiriş qatori (`[‹ 2/5] [tuzatish] [›] [✕]`) kesilmagan.
- [ ] Bir qo'l rejimi + yon panel: tugmalar va popup (preview, variantlar) joyi to'g'ri.
- [ ] Klaviatura ochiq turganda ekranni burish (portret ↔ gorizontal): chetlar yangilanadi, ortiqcha bo'sh joy qolmaydi.
- [ ] Surib yoziş (beta) yoqiq, gorizontal + yon panel: iz barmoq ostida chiziladi, yon panel kengligiga siljimagan.

### Release (R8) yig'ma — Play'ga yuklashdan oldin (`dist/YangiAlifbo-Android-<ver>.apk`, upload kaliti)
- [ ] Debug versiya o'rnatilgan bo'lsa — avval o'chiring (imzo boshqa; shaxsiy lug'at ham o'chadi).
- [ ] Klaviatura tizim sozlamalarida yoqiladi, nomi va til (subtype) ko'rinadi; klaviaturadagi sozlamalar SetupActivity'ni ochadi.
- [ ] Takliflar chiqadi (assets yuklangan) — uz, uzc, ru, en.
- [ ] Imlo tekshiruvi xizmati tizimda tanlanadi va ishlaydi (uz/ru/en).
- [ ] Material You mavzusi (Android 12+), Android 15+ da pastki qator panel ostida emas (`barInsets` reflection R8'dan keyin ham).
- [ ] So'z o'rganiladi, ilova qayta ishga tushgach saqlangan (shifrlangan fayl o'qiladi); "Klaviatura nimani biladi" ochiladi.
- [ ] Ism/manzil maydonida taklifni bosib turish — so'z keyin boshqa maydonda ham yashirin **emas** (diskka yozilmagan).
- [ ] Android 5–6 (API 21–23) qurilma yoki emulyatorda ham ochiladi.

### Jismoniy klaviatura bilan ko'rinish (D-063, 2.0.2)
- [ ] Emulyator (jismoniy klaviatura bor deb hisoblaydi), `settings put secure show_ime_with_hard_keyboard 0`: matn maydoni
      bosilganda klaviatura chiqadi.
- [ ] Telefon + Bluetooth klaviatura: ekran klaviaturasi chiqadi, "orqaga" bilan yopiladi; jismoniy klaviaturada yozish buzilmaydi.
- [ ] Oddiy telefon (jismoniy klaviaturasiz): avvalgidek.

