# Rejalar

Bog'liq: [[DECISIONS]] · [[ARCHITECTURE]] · [[CHANGELOG]]

Har g'oya: **foyda** (1–5) va **murakkablik** (1–5), qisqa izoh. Har qanday reja QAT'IY QOIDALARga ([[ARCHITECTURE]], `CLAUDE.md`)
mos bo'lishi shart: ruxsatsiz, kutubxonasiz, minSdk 21, maxfiylik. `linguist` va `product-ideas` agentlari shu faylga yozadi —
o'z bo'limlariga, sana bilan.

## Play Market oldidan majburiy
Ommaga chiqarishdan oldin albatta bajarilishi kerak (sanasi bilan; bajarilgach — CHANGELOG'ga va bu yerdan o'chiriladi).
- [x] **Sozlash ekranida shaxsiy fayllarni fon oqimida ochish** (2026-10-24; bajarildi — `SetupActivity.refresh`, "sozlash-sanoq" oqimi). `SetupActivity.refresh()` 4 til × 2 fayl
      (`PersonalWords/PersonalPhrases.get` — Keystore orqali shifr ochish) ni asosiy oqimda chaqiradi; `get` `synchronized` —
      klaviatura fon oqimi fayl ochayotgan paytda ekran qotadi. Sekin telefonda **ANR xavfi**. Yechim: fon oqimida yuklash,
      tugagach `runOnUiThread` bilan sonlarni ko'rsatish ("Yuklanmoqda…" holati bilan).

## Asosiy rejalar
| # | G'oya | Foyda | Murakkablik | Izoh |
|---|---|---|---|---|
| R-1 | **Kirill → lotin (yangi alifbo) konvertori** | 5 | 2 | Kirill o'zbekcha matnni ajratib, yangi alifboga o'girish: `ш→ş, ч→ç, ў→ö, ғ→ğ, ё→yo, ю→yu, я→ya, ц→ts/s, е→ye/e` (so'z boshi/unlidan keyin). `Engine.convertText` yonida sof funksiya + test. UI: sozlash ekranida matn maydoni yoki tanlangan matnni o'girish tugmasi (bufer o'qilmaydi — faqat maydon ichidagi tanlov). |
| R-2 | **Kirill o'zbek klaviaturasi** | 4 | 2 | `Layouts.uzbekCyrillic()`: ў қ ғ ҳ bilan; 🌐 tsikliga to'rtinchi til. Takliflar: kirill lug'at yo'q — R-1 orqali lotin lug'atdan teskari o'girish yoki takliflarsiz. |
| R-3 | **Mavzular (themes)** | 3 | 2 | Hozir faqat tungi/kunduzgi (tizimga qarab). Ranglar `KeyboardView.applyTheme` da — palitralar ro'yxati + sozlama; `EmojiView`, `CandidateView` ham shu ranglardan. Yuqori kontrast mavzu (ko'rish qiyin bo'lganlar uchun). |
| R-4 | **Play Market tayyorgarligi** | 5 | 3 | Pastdagi ro'yxat. |

### R-4 · Play Market ro'yxati
- [ ] Android SDK o'rnatish, `gradle assembleRelease` / `bundleRelease` (AAB) muvaffaqiyatli; `gradlew` wrapper qo'shish.
- [ ] Imzo kaliti (`keystore/`) zaxirasi — xavfsiz joyda; Play App Signing qarori.
- [ ] targetSdk 36 talablari: edge-to-edge (Android 15+) — `getSystemWindowInsetBottom()` eskirgan, `WindowInsets.getInsets(Type.navigationBars())` (API 30+, tekshiruv bilan).
- [ ] R8 (`isMinifyEnabled = true`) bilan release'ni sinash — refleksiya yo'q, lekin tekshirish kerak.
- [ ] Maxfiylik siyosati sahifasi (Play talab qiladi, ruxsat bo'lmasa ham); Data safety formasi: "ma'lumot to'planmaydi va ulashilmaydi".
- [ ] Litsenziya: lug'atning bir qismi uz-hunspell (GPL-3.0) — ilovani GPL-3.0 bilan ochiq kodli tarqatish yoki shu qismni olib tashlash.
- [ ] Do'kon materiallari: ikona 512×512, skrinshotlar, qisqa/to'liq tavsif (o'zbek, rus, ingliz).
- [ ] `android.useAndroidX=false` ogohlantirishi (AGP 10 da olib tashlanadi) — yechim topish.
- [ ] Qo'lda sinov ro'yxati ([[TESTING]]) bir nechta qurilmada (Android 5, 8, 12, 15+).

## Texnik qarz
- `.gitattributes` (`*.sh text eol=lf`) — Windows'da CRLF bilan checkout qilingan `build-apk.sh` Linux'da buzilmasin.
- README'da "TypingLogic — 32 ta test" (aslida 33).
- `AlifboIME` class izohida "kursordan oldingi faqat 1 ta belgi o'qiladi" — eskirgan (endi 100 belgigacha, `Predictor.WINDOW`).
- Emoji paneli va `AlifboIME` ning emoji/o'rganish bog'lanishi uchun avtomatik test yo'q (Android kerak) — faqat [[TESTING]].

## Til sifati (linguist)
<!-- linguist agenti shu yerga yozadi: sana, muammo, misol, taklif, foyda/murakkablik -->

**2026-10-24 · 1.1.0 oldidan bashorat sifati (4 til).** Har tilda 20 ta kundalik chat gapi (salomlashish, reja, ish, oila,
xarid, kechirim, tabrik; vergulsiz), shaxsiy ma'lumotsiz, haqiqiy `Predictor` + `LanguagePack`. Keyingi so'z — so'z oldidan
(prefiks bo'sh) top-3; to'ldirish — so'zning 1/2/3 harfidan keyin top-3; tuzatish — 10 ta tipik xato (uz — 12).

| Til | Keyingi so'z top-3 | To'ldirish 1 harf | **2 harf** | 3 harf | Tuzatish top-3 (top-1) |
|---|---|---|---|---|---|
| uz  | 16/78 — **21%** | 41% | **61%** (46/76) | 78% | 11/12 — 92% (11) |
| uzc | 16/78 — **21%** | 36% | **47%** (36/76) | 72% | 9/10 — 90% (9) |
| ru  | 35/86 — **41%** | 62% | **68%** (47/69) | 80% | 9/10 — 90% (9) |
| en  | 64/115 — **56%** | 77% | **86%** (78/91) | 94% | 7/10 — 70% (7) |

Yolg'on tuzatish (to'g'ri so'zga) topilmadi: `kitob, salom, bugun, xayr, китоб, салом, жду` — tuzatish yo'q, faqat davomlar.

- 2026-10-24 · Vergul (va kontekst topilmasa) dan keyin taklif umuman yo'q — barcha 4 tilda — misol: `Assalomu alaykum, ` → [], `Rahmat, ` → [], `Привет, ` → [], `Hi, ` → []; vergulsiz ham kontekst bo'lmasa bo'sh: uz `Assalomu alaykum ` → [], `Yaxşimisiz ` / `Keçirasiz ` / `Qayerdasan ` / `Dökondan ` → [] (uzc'da ham) — taklif: `Predictor.context` da vergulni kontekst uzilishi emas, "zaif" chegara deb hisoblash (prev1 = verguldan oldingi so'z) yoki bo'sh kontekstda `<s>` ro'yxatiga qaytish; generatorlarda (`build_ngrams.py`, `lang_uzc.py`, `lang_ruen.py`) vergul orqali bigramlarni ham (kichik og'irlik bilan) sanash — foyda 5/5, murakkablik 2/5
- 2026-10-24 · uzc lug'atida imlo xatoli so'zlar (х/ҳ, у/ў, к/қ, г/ғ) — 322 ta so'z o'z to'g'ri variantidan ≥10× kam: `хам:2211→ҳам:42098`, `уз:544→ўз`, `кура→кўра`, `йуқ→йўқ`, `кандай:178→қандай`, `булади:298→бўлади`, `хурматли:50→ҳурматли`, `галаба:14→ғалаба`, `тугилган→туғилган`. Ular lug'atda bo'lgani uchun tuzatilmaydi (`галаба` → [галабани, Галабадан]) va n-gramda chiqadi (`Ассалому алайкум ` → [ва, Озодлик, **хурматли**]) — taklif: `tools/lang_uzc.py` da shu 4 juftlik bo'yicha variant ≥10× ko'p bo'lsa so'zni tashlash (n-gram kalitlarida ham to'g'ri shaklga birlashtirish) — foyda 5/5, murakkablik 2/5
- 2026-10-24 · uzc va ru lug'ati yangilik/ensiklopediya uslubida, chat so'zlari pastda — misol: uzc `<s>` → [мен, бу, сиз, биз, унинг, улар, **озодлик**, **ўзбекистон**]; `Илтимос ` → [мени, **Озодлик**, мана]; `са` → [савдо, сабаб, сайлов] (салом yo'q), `сал` → [салбий:466, салом:212]; `ра` → [раҳбари, расмий, раиси] (раҳмат yo'q); `ха` → [халқаро, хабар, халқ]; top-150 da `давлат, халқаро, Россия, АҚШ, Каримов, президент, иқтисодий`. ru: `ма` → [марта, мая, мало] (мама:165959 < марта:223872), `Из` → [Известно, Изменения, Издание], `Да` → [Даже, Давно, **Данным**], `Пр` → [При, Просто, Против] — taklif: uzc — chastota = max(kirill, lotin×k) (lotin chat chastotasi `rahmat:888, salom:124` kabi), Leipzig'dan "Озодлик радиоси" kabi shablon gaplarni olib tashlash; ru/en — wordfreq chastotasini OpenSubtitles unigram sanog'i bilan aralashtirish (masalan geometrik o'rtacha) `tools/lang_ruen.py` da — foyda 4/5, murakkablik 2/5
- 2026-10-24 · ru ё shakli qoidasi noto'g'ri: guruhda biror ё variant bo'lsa — doim u (`lang_ruen.py`: `form = yo[0] if yo ...`) — misol: `всём:454713` (всем yo'q) → `Привет ` → [**всём**, тебе, от]; `чём:1296944` (чем yo'q — "больше чем"), `жёны`, `сёстры` (жены/сестры — kelishik shakli ko'proq), `пётр` (kichik harf) — taklif: ё shaklini faqat manbada ё varianti ulushi ≥50% bo'lsa tanlash, `keep_e` ga `всем, чем, жены, сестры` qo'shish; test: `LangQualityTest` ga `всем`, `чем` tekshiruvi — foyda 4/5, murakkablik 1/5
- 2026-10-24 · ru/en atoqli otlar kichik harf bilan — misol: ru `москва:234423, россия, путин, саша, маша, пётр`; en `london:186209, john:239883, monday, america, english` (`lon` → [long, **london**, longer]) — taklif: `lang_ruen.py` da Tatoeba/OpenSubtitles'dan gap o'rtasidagi bosh harf ulushi ≥80% bo'lsa bosh harfli shaklni saqlash (uz/uzc kabi) — foyda 3/5, murakkablik 2/5
- 2026-10-24 · en lug'atida keng tarqalgan imlo xatolari qolgan, shuning uchun tuzatilmaydi — misol: `wierd:407, untill:933, seperate:661, definately:741, recieve:562, recieved:562, goverment:457, accomodate:282, occured:631, alot:8511`; `wierd` → [], `recieve` → [recieved]; `im` → [important, immediately, image] (I'm yo'q) — taklif: `drop_typos` da `TYPO_RATIO=300` juda qat'iy (weird/wierd = 158) — 1 tahrir masofasidagi juftlar uchun ~50 ga tushirish yoki Wikipedia "common misspellings" ro'yxati (CC BY-SA) bilan tashlash; `im→I'm`, `ive→I've`, `id→I'd` uchun apostrofsiz xarita — foyda 3/5, murakkablik 1/5
- 2026-10-24 · uz n-gram juda siyrak: 26 009 kontekstdan 18 615 tasida faqat 1 davom (ru/en o'rtacha 7.4–7.8); chat iboralari yo'q yoki g'alati — misol: `Rahmat ` → [sizlarga, kattakon, qilsin] ("katta" yo'q), `hurmatli ` → [hamkasblar, ota, ilova], `Onam sizga sa` → [sayohat, savol, salom], `Ertaga soat beşda ` → [qaytadi] — taklif: uzc kirill korpuslari (Leipzig) ni lotinga o'girib (kirill→lotin bir ma'noli) uz n-gramiga past og'irlik bilan qo'shish; `seed_phrases.txt` ni 131 → 400+ chat gapga kengaytirish (vergulsiz variantlar bilan) — foyda 4/5, murakkablik 3/5
- 2026-10-24 · To'ldirish kontekstni faqat saqlangan top-8 davom ichida hisobga oladi, qolgani — sof unigram — misol: `Купи по` → [после, под, почему] (пожалуйста yo'q), `Мама пе` → [перед, первый, период], `Bolalar maktabga ke` → [keçikasiz, kerak, keyin], `Can you ca` → [can, can't, called] — taklif: `NgramModel` da tez-tez kontekstlar uchun 16–24 davom saqlash yoki `dict.suggest(prefix, n+6)` natijasini oldingi so'z bigramida borligi bo'yicha qayta tartiblash — foyda 4/5, murakkablik 2/5
- 2026-10-24 · uz: diakritikasiz yozilgan so'z 2 tahrir uzoqlikda bo'lsa tuzatilmaydi; agglyutinativ davom bo'lsa ham — misol: `togri` → [tori] (töğri:2339 kerak), `yoq` → [yoqadi, yoqimli, yoqtirmayman] (yöq:2177 vs yoq:24) — taklif: `Corrector` ga "skelet" moslash: o/ö, g/ğ, s/ş, c/ç (uzc: у/ў, к/қ, г/ғ, х/ҳ) almashuvi 0 narxda; yoq kabi holatda skelet varianti ≥50× ko'p bo'lsa — yon joyda taklif — foyda 4/5, murakkablik 2/5
- 2026-10-24 · uz lug'atida Tatoeba shablon qoldiqlari — misol: `<s> qay` → `biri:1501` (bitta shablon), `qay:1504` top-40 da; `xatoliklar:729` > `xabar:263` (`xa` → [**xatoliklar**, xato, xabar]); `tilida, tilini, ingliz, olmayman` top-100 da; bosh harfli xato: `Tugilgan:1`, `Sahar:1` (→ tuğilgan, şahar), `Qumursqa, Şişmoq, Yiqilamoq` (oddiy so'zlar), dori nomlari (`Katadolon, Seftarolin, Akripamid`) — taklif: `build_dict.py`/`build_ngrams.py` da bir xil gap shablonini (birinchi 2 so'z bir xil) sanog'ini cheklash; bosh harfli so'zni kichik variant ≥20× ko'p bo'lsa tashlash — foyda 3/5, murakkablik 2/5
- 2026-10-24 · Subtitr uslubidagi g'alati davomlar — misol: en `Hi ` → [there, **ho**, **de**], `Good morning ` → [to, sir, mr], `Good night ` → [to, and, mr]; ru `С днём рождения ` → [в, **тома**, у], `У меня всё хорошо ` → [закончилось, провели, начиналось]; ru `всё` hech qachon chiqmaydi (`вс` → [все, всех, всего], `keep_e` sababli) — taklif: `seed_en.txt`/`seed_ru.txt` og'irligini oshirish va tabrik/salomlashish iboralarini qo'shish ("С днём рождения! Желаю…", "Good morning, how are you"); ikki harfli subtitr undovlarini (ho, de, ha-ha) bigram davomlaridan tashlash — foyda 2/5, murakkablik 1/5

## Mahsulot g'oyalari (product-ideas)
<!-- product-ideas agenti shu yerga yozadi: sana, g'oya, raqobatchilar bilan solishtirish, foyda/murakkablik -->
- Teri rangi tanlash (emoji bosib turilganda) — foyda 2, murakkablik 3 (D-017 da keyinga qoldirilgan).
