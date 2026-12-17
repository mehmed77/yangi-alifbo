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
- [x] Android SDK o'rnatish, `gradle assembleRelease` / `bundleRelease` (AAB) muvaffaqiyatli (2026-12-17). `gradlew` wrapper — hali yo'q.
- [ ] Imzo kaliti (`keystore/`) zaxirasi — xavfsiz joyda (foydalanuvchi). Play App Signing — tanlandi (D-061).
- [x] targetSdk 36 talablari: edge-to-edge (Android 15+) — 2026-12-17 bajarildi: `AlifboIME.barInsets` API 30+ da `getInsetsIgnoringVisibility(navigationBars | displayCutout)` (reflection), eski `getSystemWindowInset*` faqat API < 30 uchun zaxira. Qurilmada sinov — [[TESTING]] "Navigatsiya paneli chetlari".
- [ ] R8 (`isMinifyEnabled = true`) bilan release'ni sinash — refleksiya yo'q, lekin tekshirish kerak.
- [x] Maxfiylik siyosati sahifasi — `PRIVACY.md` (2026-12-17); repo public bo'lgach havolasi Play Console'ga. Data safety formasi: "ma'lumot to'planmaydi va ulashilmaydi".
- [x] Litsenziya: GPL-3.0 ochiq kod (D-061, `LICENSE`). Repo'ni public qilish — foydalanuvchi.
- [ ] Do'kon materiallari: ikona 512×512, banner 1024×500 (`tools/PlayGraphics.java` → `play/`), uz/ru/en tavsiflar va
      Play formalari javoblari (`play/LISTING.md`) — 2026-12-17 tayyor; **skrinshotlar** — telefonda olinadi (ro'yxat LISTING'da).
- [x] `android.useAndroidX=false` ogohlantirishi — qator olib tashlandi (2026-12-17).
- [ ] Qo'lda sinov ro'yxati ([[TESTING]]) bir nechta qurilmada (Android 5, 8, 12, 15+) — release (R8) APK bilan.
- [ ] Yopiq test: ≥ 12 testchi, 14 kun uzluksiz (shaxsiy akkaunt talabi), keyin ishlab chiqarishga ariza.

## Texnik qarz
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

- 2026-10-24 · Vergul (va kontekst topilmasa) dan keyin taklif umuman yo'q — barcha 4 tilda — misol: `Assalomu alaykum, ` → [], `Rahmat, ` → [], `Привет, ` → [], `Hi, ` → []; vergulsiz ham kontekst bo'lmasa bo'sh: uz `Assalomu alaykum ` → [], `Yaxşimisiz ` / `Keçirasiz ` / `Qayerdasan ` / `Dökondan ` → [] (uzc'da ham) — taklif: `Predictor.context` da vergulni kontekst uzilishi emas, "zaif" chegara deb hisoblash (prev1 = verguldan oldingi so'z) yoki bo'sh kontekstda `<s>` ro'yxatiga qaytish; generatorlarda (`build_ngrams.py`, `lang_uzc.py`, `lang_ruen.py`) vergul orqali bigramlarni ham (kichik og'irlik bilan) sanash — foyda 5/5, murakkablik 2/5 — **2026-10-27 holati: ilovada qisman bajarildi (1.1.1, gap boshi ro'yxati); uz generatori hali vergul orqali bigram sanamaydi → audit T4**
- 2026-10-24 · uzc lug'atida imlo xatoli so'zlar (х/ҳ, у/ў, к/қ, г/ғ) — 322 ta so'z o'z to'g'ri variantidan ≥10× kam: `хам:2211→ҳам:42098`, `уз:544→ўз`, `кура→кўра`, `йуқ→йўқ`, `кандай:178→қандай`, `булади:298→бўлади`, `хурматли:50→ҳурматли`, `галаба:14→ғалаба`, `тугилган→туғилган`. Ular lug'atda bo'lgani uchun tuzatilmaydi (`галаба` → [галабани, Галабадан]) va n-gramda chiqadi (`Ассалому алайкум ` → [ва, Озодлик, **хурматли**]) — taklif: `tools/lang_uzc.py` da shu 4 juftlik bo'yicha variant ≥10× ko'p bo'lsa so'zni tashlash (n-gram kalitlarida ham to'g'ri shaklga birlashtirish) — foyda 5/5, murakkablik 2/5 — **bajarildi (1.1.1)**
- 2026-10-24 · uzc va ru lug'ati yangilik/ensiklopediya uslubida, chat so'zlari pastda — misol: uzc `<s>` → [мен, бу, сиз, биз, унинг, улар, **озодлик**, **ўзбекистон**]; `Илтимос ` → [мени, **Озодлик**, мана]; `са` → [савдо, сабаб, сайлов] (салом yo'q), `сал` → [салбий:466, салом:212]; `ра` → [раҳбари, расмий, раиси] (раҳмат yo'q); `ха` → [халқаро, хабар, халқ]; top-150 da `давлат, халқаро, Россия, АҚШ, Каримов, президент, иқтисодий`. ru: `ма` → [марта, мая, мало] (мама:165959 < марта:223872), `Из` → [Известно, Изменения, Издание], `Да` → [Даже, Давно, **Данным**], `Пр` → [При, Просто, Против] — taklif: uzc — chastota = max(kirill, lotin×k) (lotin chat chastotasi `rahmat:888, salom:124` kabi), Leipzig'dan "Озодлик радиоси" kabi shablon gaplarni olib tashlash; ru/en — wordfreq chastotasini OpenSubtitles unigram sanog'i bilan aralashtirish (masalan geometrik o'rtacha) `tools/lang_ruen.py` da — foyda 4/5, murakkablik 2/5 — **2026-10-27 holati: uzc qisman (`сал` → салом birinchi); ru hali: `ма` → [марта, мая, мало], `Да` → [Даже, Давно, Данным], `Купи по` → [после, под, почему] → audit T11**
- 2026-10-24 · ru ё shakli qoidasi noto'g'ri: guruhda biror ё variant bo'lsa — doim u (`lang_ruen.py`: `form = yo[0] if yo ...`) — misol: `всём:454713` (всем yo'q) → `Привет ` → [**всём**, тебе, от]; `чём:1296944` (чем yo'q — "больше чем"), `жёны`, `сёстры` (жены/сестры — kelishik shakli ko'proq), `пётр` (kichik harf) — taklif: ё shaklini faqat manbada ё varianti ulushi ≥50% bo'lsa tanlash, `keep_e` ga `всем, чем, жены, сестры` qo'shish; test: `LangQualityTest` ga `всем`, `чем` tekshiruvi — foyda 4/5, murakkablik 1/5 — **bajarildi (1.1.1: всем, чем, жены); qoldiq: `всё` lug'atda umuman yo'q (`У меня вс` → [все, всех, всего]) → audit T11**
- 2026-10-24 · ru/en atoqli otlar kichik harf bilan — misol: ru `москва:234423, россия, путин, саша, маша, пётр`; en `london:186209, john:239883, monday, america, english` (`lon` → [long, **london**, longer]) — taklif: `lang_ruen.py` da Tatoeba/OpenSubtitles'dan gap o'rtasidagi bosh harf ulushi ≥80% bo'lsa bosh harfli shaklni saqlash (uz/uzc kabi) — foyda 3/5, murakkablik 2/5 — **bajarildi (1.1.1: Москва, London, Monday)**
- 2026-10-24 · en lug'atida keng tarqalgan imlo xatolari qolgan, shuning uchun tuzatilmaydi — misol: `wierd:407, untill:933, seperate:661, definately:741, recieve:562, recieved:562, goverment:457, accomodate:282, occured:631, alot:8511`; `wierd` → [], `recieve` → [recieved]; `im` → [important, immediately, image] (I'm yo'q) — taklif: `drop_typos` da `TYPO_RATIO=300` juda qat'iy (weird/wierd = 158) — 1 tahrir masofasidagi juftlar uchun ~50 ga tushirish yoki Wikipedia "common misspellings" ro'yxati (CC BY-SA) bilan tashlash; `im→I'm`, `ive→I've`, `id→I'd` uchun apostrofsiz xarita — foyda 3/5, murakkablik 1/5 — **qisman (1.1.1: wierd, recieve, im → I'm); qoldiq → audit T12**
- 2026-10-24 · uz n-gram juda siyrak: 26 009 kontekstdan 18 615 tasida faqat 1 davom (ru/en o'rtacha 7.4–7.8); chat iboralari yo'q yoki g'alati — misol: `Rahmat ` → [sizlarga, kattakon, qilsin] ("katta" yo'q), `hurmatli ` → [hamkasblar, ota, ilova], `Onam sizga sa` → [sayohat, savol, salom], `Ertaga soat beşda ` → [qaytadi] — taklif: uzc kirill korpuslari (Leipzig) ni lotinga o'girib (kirill→lotin bir ma'noli) uz n-gramiga past og'irlik bilan qo'shish; `seed_phrases.txt` ni 131 → 400+ chat gapga kengaytirish (vergulsiz variantlar bilan) — foyda 4/5, murakkablik 3/5 — **2026-10-27: ochiq → audit T3, T4**
- 2026-10-24 · To'ldirish kontekstni faqat saqlangan top-8 davom ichida hisobga oladi, qolgani — sof unigram — misol: `Купи по` → [после, под, почему] (пожалуйста yo'q), `Мама пе` → [перед, первый, период], `Bolalar maktabga ke` → [keçikasiz, kerak, keyin], `Can you ca` → [can, can't, called] — taklif: `NgramModel` da tez-tez kontekstlar uchun 16–24 davom saqlash yoki `dict.suggest(prefix, n+6)` natijasini oldingi so'z bigramida borligi bo'yicha qayta tartiblash — foyda 4/5, murakkablik 2/5 — **2026-10-27 holati: 16 davom (1.5.0) bilan ham `Купи по` → [после, под, почему], `Мама пе` → [печет, перед, первый] — ochiq, past ustuvorlik**
- 2026-10-24 · uz: diakritikasiz yozilgan so'z 2 tahrir uzoqlikda bo'lsa tuzatilmaydi; agglyutinativ davom bo'lsa ham — misol: `togri` → [tori] (töğri:2339 kerak), `yoq` → [yoqadi, yoqimli, yoqtirmayman] (yöq:2177 vs yoq:24) — taklif: `Corrector` ga "skelet" moslash: o/ö, g/ğ, s/ş, c/ç (uzc: у/ў, к/қ, г/ғ, х/ҳ) almashuvi 0 narxda; yoq kabi holatda skelet varianti ≥50× ko'p bo'lsa — yon joyda taklif — foyda 4/5, murakkablik 2/5 — **2026-10-26: bajarildi (1.5.0 F1, SkeletonIndex)**: `togri`→töğri, `yoq`→yöq, `кандай`→қандай o'rtada; qolgan masalalar — pastdagi 2026-10-26 yozuvlarida
- 2026-10-26 · F1 tiklash: yozilgan so'z lug'atda f=0 (faqat imlo lug'ati) bo'lsa, korpusda 1 marta uchragan variant ham o'rtaga chiqadi — misol: `jon`(f=0!) → **jön**(f=1), RestoreEval'da ham `jon→jön` yolg'on; `bori`(0)→böri(14) — taklif: f0=0 va so'z lug'atda bor bo'lsa variant fv ≥ 3 talab qilinsin (`Predictor.restorations`); o'lchov (Leipzig 3×2000): a-ssenariy top-1 93.9→93.8%, top-3 95.4→95.3%, yolg'on 0.45→0.43% (329→313), uzc o'zgarmaydi; minf=10 — top-1 93.6%, foydasi bir xil. Alohida: `jon` ning f=0 bo'lishi — lug'at kamchiligi (chatdagi eng ko'p so'zlardan) — foyda 3/5, murakkablik 1/5 — **2026-10-27: `jon` f=0 sababi topildi — `build_dict.STOP_NAMES` (Tatoeba ismlari) → audit T2**
- 2026-10-26 · F1 tiklash: RATIO 5 va o'rtadagi slot — o'lchov bo'yicha QOLSIN; "yozilgan so'z lug'atda bo'lsa tiklash yon slotga" foydasiz — misol: o'rtada `oz`(253)→öz(1288), `yoq`(24)→yöq, `qoşiq`(18, qoşiq=spoon!)→qöşiq(196), `son`(21)/`tort`(52)/`bor`/`gul`/uzc `ука`,`гул`,`сон` — tiklanmaydi (to'g'ri). Variantlar (a-ssenariy top-1 / top-3 / yolg'on o'rtada): RATIO 5 — 93.9/95.4/0.45%; RATIO 10 — 90.1/91.6/0.43%; RATIO 20 — 89.7/91.2/0.42%; f0≥1 da yon slot — **81.2**/95.4/0.36% (x↔h top-1 96.2→84.2%, uzc 98.5→96.0%); o'rtaga faqat fv ≥ 10·f0 — 89.5/95.4/0.43%; ≥ 20·f0 — 89.1/95.4/0.42%. Yolg'onlarning ko'pi aslida korpusdagi imlo xatosi (`xoxlamas, xokimiyatga, maxalliy, хайфсан`) — tiklash to'g'ri; haqiqiy yolg'on: `saharda→şaharda`, `olimi→ölimi`, `qoşiq→qöşiq`, uzc `урган→ўрган`, `кул→қўл`. Space so'zni almashtirmaydi (D-013) — zarar faqat ko'rinishda — taklif: o'zgartirmaslik; keyinroq ko'p ma'noli juftlar (qoşiq/qöşiq, sahar/şahar, кул/қўл) uchun bigram dalili bo'lmasa yon slot — foyda 2/5, murakkablik 2/5
- 2026-10-26 · F1 tiklash: lug'at axlati va bo'shliqlar tiklashda ko'rinadi — misol: `songi` → [söngi, söngida, **şönğidi**] (axlat so'z), uzc `кунги` lug'atda yo'q → prefiks orqali **қўнғироқ** o'rtada; `ғул` → Ғулом/Ғуломов/Ғуломжон (bosh harfli ismlar kichik harfli kirishga); uzc `кур` → [кўр, **Қур**, кўра] — taklif: `şönğidi` kabi skelet-dublikatlarni build_dict'da tekshirish (f≤2 va skeleti f≫ so'zga teng — o'chirish); `кунги, kungi` ni lug'atga qo'shish — foyda 2/5, murakkablik 2/5 — **2026-10-27: ochiq → audit T9**
- 2026-10-24 · uz lug'atida Tatoeba shablon qoldiqlari — misol: `<s> qay` → `biri:1501` (bitta shablon), `qay:1504` top-40 da; `xatoliklar:729` > `xabar:263` (`xa` → [**xatoliklar**, xato, xabar]); `tilida, tilini, ingliz, olmayman` top-100 da; bosh harfli xato: `Tugilgan:1`, `Sahar:1` (→ tuğilgan, şahar), `Qumursqa, Şişmoq, Yiqilamoq` (oddiy so'zlar), dori nomlari (`Katadolon, Seftarolin, Akripamid`) — taklif: `build_dict.py`/`build_ngrams.py` da bir xil gap shablonini (birinchi 2 so'z bir xil) sanog'ini cheklash; bosh harfli so'zni kichik variant ≥20× ko'p bo'lsa tashlash — foyda 3/5, murakkablik 2/5 — **2026-10-27: manbasi aniqlandi — Tatoeba emas, `uz_processed.csv` (uzlib viktorinasi: "Qay biri to'g'ri?" ×1501, noto'g'ri variantlar) → audit T2; bosh harf → audit T1**
- 2026-10-24 · Subtitr uslubidagi g'alati davomlar — misol: en `Hi ` → [there, **ho**, **de**], `Good morning ` → [to, sir, mr], `Good night ` → [to, and, mr]; ru `С днём рождения ` → [в, **тома**, у], `У меня всё хорошо ` → [закончилось, провели, начиналось]; ru `всё` hech qachon chiqmaydi (`вс` → [все, всех, всего], `keep_e` sababli) — taklif: `seed_en.txt`/`seed_ru.txt` og'irligini oshirish va tabrik/salomlashish iboralarini qo'shish ("С днём рождения! Желаю…", "Good morning, how are you"); ikki harfli subtitr undovlarini (ho, de, ha-ha) bigram davomlaridan tashlash — foyda 2/5, murakkablik 1/5 — **2026-10-27 holati: o'zgarmagan (`Hi ` → [de, there, ho], `С днём рождения ` → [в, Тома, у], `Доброе утро ` → [я, в, ходит]) → audit T11/T12**
- 2026-10-26 · Imlo tekshiruvi (SpellLogic, MIN_FREQ=20): belgilangan 1.29% so'zning ~82% i aslida TO'G'RI so'z — haqiqiy yolg'on qizil chiziq ~1.05% so'z, aniqlik (precision) atigi 18%. Leipzig kirill→lotin, 3 urug' × 2000 gap (87 818 so'z), 320 ta belgilangan qo'lda tasniflandi. MIN_FREQ=20 da toifalar: to'g'ri agglyutinativ shakl 54% (`sudi`, `jamiyati`, `saylovi`, `yaratib`, `tarqatgan`, `kesayotgan`, `qarang`), atoqli ot 15% (`Roza`→rozi, `Boris`→boriş, `Marat`→marta), yolg'iz qo'shimcha 7% (`"Maşʼal" ning`, `400 dan`, `48 tasida`, `OAV larda`), defisli so'z qismi 3% (`yam-yaşil`, `xatti-harakat`, `ikir-çikir`), ruscha 2% (`svet`, `raz`, `durak`); haqiqiy xato 18% (`xayotga`, `maxalla`, `xaqida`, `builan`, `ularniing`, `majvud`). MIN_FREQ yolg'iz yaxshi dastak emas: 10/20/30/50/100 → yolg'on 1.62/1.05/0.79/0.61/0.39%, aniqlik 16–21% da qoladi, chastotali so'z xatolarini topish esa 84/77/72/65/55% ga tushadi (lug'atda f≥20 so'z atigi 3 387 ta) — taklif: `SpellLogic` ga 4 qoida: (1) defisning **ikki** tomonidagi bo'lak belgilanmaydi; (2) yolg'iz qo'shimcha ro'yxati (`ning ni ga da dan ta tasi tasida tadan nçi inçi dagi gi lar larda larni larga larning lari si sida ku mi çi yu`) belgilanmaydi; (3) gap o'rtasidagi bosh harfli so'z belgilanmaydi, agar nomzodlardan biri lug'atda bosh harfli bo'lmasa (`Yepropa`→Yevropa, `Özbeksitondagi` qoladi); (4) morfologik tekshiruv: kalit = lug'atdagi o'zak (f≥1, ≥3 harf; yoki `o'zak+moq` lug'atda, fe'l o'zagi ≥3 harf yoki `ol de ye et ur ot ek iç`) + qo'shimchalar zanjiri (ot/fe'l ro'yxatlari, unli/undosh moslik: `-i/-im/-ing/-ib` faqat undoshdan, `-si/-m/-ng/-b/-y` faqat unlidan keyin, k→g, q→ğ) — belgilanmaydi, **istisno**: nomzod faqat `h/x, ş/s, ç/c, ö/o, ğ/g` bilan farq qilsa belgilanadi; MIN_FREQ 20 → **10**. O'lchangan: belgilangan 1.29→0.63%, yolg'on ~1.05→**0.32%**, haqiqiy xato topilishi 0.24→0.25%, aniqlik 18→45%; sun'iy 1-tahrir xatolari (chastota bo'yicha 600 ta) 77→81% belgilanadi, to'g'ri so'z top-5 da 76→81% — foyda 5/5, murakkablik 3/5 — **2026-10-27: SpellEval (urug' 1) 0.56% — taklif qilingan darajadan (0.63%) ham past, bajarilgan deb hisoblanadi**
- 2026-10-26 · uz lug'atida ko'p ishlatiladigan egalik/fe'l shakllari yo'q, o'zagi esa bor — misol: `qarang`, `yaratib`, `sudi` (sud:19), `jamiyati` (jamiyat:13), `merosi`, `saylovi`, `faoli`, `kungi`, `tarqatgan`, `kesayotgan` lug'atda yo'q; `yarat:0`, `tarqat:0`, `Kesmoq:1` (bosh harf xato) — taklif: `build_dict.py` da f≥20 bo'lgan ~3 400 o'zak uchun eng ko'p uchraydigan 15–20 shaklni (`-i/-si, -ni, -ga, -da, -dan, -ning, -lari, -gan, -ib, -di, -moqda, -yapti`) f=0 bilan qo'shish (imlo tekshiruvi va `contains` uchun; taklifga chiqmaydi) yoki morfologik tekshiruvni (yuqoridagi yozuv) `Predictor` tuzatishida ham qo'llash — foyda 4/5, murakkablik 2/5
- 2026-10-26 · F2 emoji (uz): lug'atning top-3000 so'zidan 450 tasiga (15%) emoji chiqadi; CLDR'dan kelgan qisqa kalitlar o'zbekchada fe'l/ko'p ma'noli so'z bo'lib chiqadi — misol: `kör`(qara) → 🧑‍🦯 (13 ta top-1000 so'z prefiksi: kördim, körsat…), `top`(top!) → 🔝, `er` → 🤵 (erta, ertaga prefiksi), `kir`(kir!) → 🧺, `man`(Toshkent shevasida "men") → 🔞, `yoğ` → 🐖, `lotin` → ✝️, `din` → ⛪, `noqulay`/`xavotirda` → 🫦, `töliq` → 🫃🫄, `xotin` → 👩‍⚖️, `baxtsiz` → 🐈‍⬛, `zerikarli` → 🪴, `gol` → 🥍, `hmm` → 😥, `ölim/dafn` → 💀⚰️ (ta'ziya xabarida noo'rin) — taklif: generatorda kalitni o'chirish (`STOP` yoki extra'da `kalit -`) va to'liq almashtirish sintaksisi; CLDR imlo xatolari `q'işt`(→ğişt), `intellegent`, `ingalatsiya`, `noutbook`, `ninza`, `jaxl`, `hafa`, `kxanda` kalitlarini tashlash; prefiks paytida emoji faqat kalit ≥4 harf bo'lsa (yoki faqat bo'sh joydan keyin) — foyda 4/5, murakkablik 1/5
- 2026-10-26 · F2 qo'lda ro'yxat (uz) — imlo to'g'ri (ş ç ö ğ, `zör`, `keçirasiz`, `soğindim`), lekin kundalik so'zlar yetishmaydi — misol: `ota, kasal, qizim, öğlim, juma, namoz, röza, iftor, ofarin, balli, yaşa, qiziq, uyaldim, tabriklar, hayitingiz, kuldirma, inşaalloh, tuzaling` — kalit yo'q; `xayrli` → 🌞 ("xayrli tun" da ham) — taklif: ~25 juft qo'shish, `xayrli` → 🙏 — foyda 3/5, murakkablik 1/5
- 2026-10-26 · F1 `NumberWords` tekshiruvi: uz/uzc/ru/en 0–100, 101…2 500 000 000 000, kasr va rad etish holatlari — **jiddiy xato topilmadi** (imlo `töqqiz, öttiz, yuz, söm, tiyin`, kirill `тўққиз, ўттиз, юз, сўм, тийин, нол`, ru jins/ko'plik `одна/две тысячи, двадцать одна тысяча, два миллиона, два сума`, en `twenty-one`, karta/+998/sana/vaqt/ali1990/007/№123 — null). Kichik uslub masalalari: (1) tiyin bir raqamli — misol: `2 000 002,02` → `söm 2 tiyin`, `сума 2 тийина` — hujjatda odatda `02 tiyin` — taklif: `NumberWords.java:126,128,129` da `%02d`; (2) so'zlashuv shaklida faqat boshdagi `bir` tushadi — misol: `1100` → `ming bir yuz` (so'zlashuvda `ming yuz`), `1250100` → `… ming bir yuz` — taklif: `:158` da ichki `bir yuz` ni ham `formal=false` da `yuz` qilish; (3) hujjat shakli kichik harf — misol: `(bir million …) söm`; bank/notarial amaliyotda summa so'z bilan odatda bosh harf bilan (`Bir million …`) — taklif: `currency` da `capitalizeFirst` (`:121`) yoki sozlama; (4) butun qism 0 — misol: `0,50` → `(nol) söm 50 tiyin` — taklif: `:90` da whole=0 ni rad etish yoki faqat `50 tiyin` — foyda 2/5, murakkablik 1/5
- 2026-10-26 · 1.6.0 F1 `Suffixes`: yozish davomida (so'z oxirigacha 1–3 harf qolganda) o'rtadagi (1-) taklif — qisqartiruvchi tuzatish, to'ldirish emas — misol: `oilamizd` → [**oilamiz**, oilamizda, …], `xalqimizg` → [**xalqimiz**, xalqimizga], `bolalarimizg`, `şaharlarimizd`, `yozgansizm` → **yozgansiz**, `körayotganm` → **körayotgan**; Leipzig ajratilgan qism, 14 782 wellFormed token, 43 104 prefiks: 1-o'rinda tuzatish **19.9%** — taklif: `corrections()` da `guard` ni `key.length() ≥ 6 && !sfx.complete(key,1,md,null).isEmpty()` bo'lganda ham yoqish (D-015 dagi "davomi bor" qoidasining yaratilgan shakllar uchun varianti, f ≥ 100 va skelet juftligi qoladi): 19.9 → **6.8%**, to'g'ri shakl top-3 36.0 → 37.8%, M4 o'zgarmaydi (1.21%), M5 top-600 98.2% (0), 601–1500 95.2 → 94.9%, 1501–3000 94.1 → 93.4% — foyda 4/5, murakkablik 1/5 — **bajarildi: SuffixEval M7 27.2% → 7.0% (2026-10-27 o'lchov)**
- 2026-10-26 · **bajarildi (2026-10-27, D-047; qoldiq — 2026-10-27 yozuvida)** — Lug'atda keng tarqalgan `-moq` shakllari yo'q, shuning uchun F1 fe'l zanjirlari (UzMorph `stem+moq`) ishlamaydi — misol: `bilmayapm` → [bilmayapmanmi] (bilmayapman yo'q), `yozibd` → [yozib] (yozibdi yo'q), `qaytayapm` → []; lug'atda `-gan` va `-di` shakli bor, `-moq` yo'q: 276 o'zak (tuslangan shakllar yig'indisi ≥ 50 — 100 ta): `olmoq bilmoq sotmoq ötmoq yoqmoq bormoq qöymoq tuşmoq turmoq söramoq öylamoq yubormoq demoq yozmoq qaytmoq körinmoq tuğilmoq qoldirmoq ötirmoq ötkazmoq sevmoq kiymoq körsatmoq taşlamoq yurmoq örganmoq çiqarmoq öqimoq yaşamoq işonmoq gaplaşmoq uçraşmoq foydalanmoq ölmoq kötarmoq soğinmoq yotmoq öynamoq örgatmoq…` (lug'atda jami 1 100 `-moq`, `kelmoq:1`) — taklif: `build_dict.py` da "o'zak+gan & o'zak+di lug'atda → o'zak+moq f=0 qo'shish" (yoki UzMorph'da fe'l o'zagini `-gan/-di` shakllaridan aniqlash) — foyda 4/5, murakkablik 1/5 — **bajarildi (sana 2026-10-27)** (D-047): `build_dict.py add_moq_verbs` — 196 fe'l (yig'indi ≥ 20, ≥ 4 shakl, -gan va -di majburiy, inkor `-ma` olinmaydi, f = yig'indi/200 ≥ 1); `bilmayapm` → bilmayapman, `yozibd` → yozibdi, `qaytayapm` → qaytayapman; imlo yolg'on chizig'i 0.67/0.59/0.62% → 0.57/0.49/0.52%. Ochiq: `ötmoq` (`öt` SHORT_VERB da yo'q)
- 2026-10-26 · **bajarildi (2026-10-27, D-047; qoldiq — 2026-10-27 yozuvida)** — Lug'atda `ь`+`ю/я` transliteratsiya xatosi `yy`: 50 so'z, `kompyuter` umuman yo'q — misol: `kompyyuter:0, intervyyu, bilyyard, italyyan, fortepyyano, distribyyutor`; `kompyuterimd` → [] — taklif: `build_dict.py`/Transliterator'da undoshdan keyin `ь`+`ю/я/е/ё` → `yu/ya/ye/yo` (bitta y), `kompyuter` ni korpus chastotasi bilan qo'shish; shuningdek `telegram, vatsap, instagram` yo'q — foyda 3/5, murakkablik 1/5 — **bajarildi (sana 2026-10-27)** (D-047): manba — hunspell `uz_UZ.dic` (Transliterator to'g'ri); `build_dict.py` undosh+yy+unli → y, korpusdagi `kompyuter:68` va 30 shakli qo'shildi, `kompyuterimd` → kompyuterimda; Telegram 10, Instagram 5 — `tools/extra_words_uz.txt`. Ochiq: `vatsap/whatsapp` (korpusda deyarli yo'q)
- 2026-10-26 · **bajarildi (2026-10-27)** — `UzMorph.follows`/`verbTail` (ravishdosh, -moqda, sifatdosh + li), `Suffixes` va `build_suffixes.py` bitta qoidada · 1.6.0 F1: `-ib` ravishdosh lug'atda "ot" sifatida o'zak bo'lib, ot qo'shimchalari yasaladi — misol: `olib` → olibni (`olibn` → [olib, olin, **olibni**]), `bilib` → [**bilibni, bilibga, bilibi**], `kelib` → **kelibir**, `körib` → **köribir**; `-gan/-yotgan` + yakka `li`: `borayotganl` → **borayotganli**, `yaşayotganl` → yaşayotganli — taklif: `Suffixes.complete` da o'zak `-ib/-b` bilan tugasa va `o'zak−ib+moq` lug'atda bo'lsa (yoki `-ib` shakli f ≥ 100) — faqat fe'l-shaxs zanjirlari (`man/san/di/miz/siz/dir/mi/gina`), N va `ir/ar` yo'q; `-gan/-yotgan` dan keyin yakka `li` zanjiri yo'q — foyda 3/5, murakkablik 2/5
- 2026-10-26 · 1.6.0 F1 `SUFFIX_KEEP_FREQ`: o'lchandi (Leipzig ajratilgan qism, 14 782 wellFormed token; M5 urug' 42) — T=20/30/40/**50**/**100**/200: M4 yolg'on tuzatish 4.20/2.98/2.48/1.99/**1.21**/0.88%; M5 top-600 98.2/98.2/98.2/98.2/**98.2**/96.5; 601–1500 97.8/97.8/97.8/97.3/**95.2**/95.2; 1501–3000 97.4/95.9/94.8/94.1/**94.1**/94.1 (guard'siz 34.9% / 98.2/97.8/97.3). Nisbat qoidasi (nomzod ≥ R × o'zak chastotasi), "tahrir o'zakda", uzunlik ≥ 8–10 — hech biri T bilan Pareto-ustun emas. Token vazni: f 50–99 so'zlar ≥4 harfli so'z oqimining 10.7% i → T=50 opechatka qaytishi ~0.28 pp, evaziga yolg'on tuzatish +0.78 pp wellFormed (~0.07% barcha so'z, ~5× ko'p); 50–100 oralig'ida qo'shilganlar asosan yolg'on: `xoniga→xonaga, otini→xotini, poytaxtni→poytaxti, közidan→özidan, natijasiga→natijasida` — taklif: **100 qolsin**; o'rtacha chastotali opechatkalarni (`horing → boring`, `kelmangan → kelmagan`) yuqoridagi prefiks qoidasi va kontekst (bigram) bilan qaytarish — foyda 2/5, murakkablik 1/5
- 2026-10-26 · 1.6.0 F2 `LayoutSwap`: 64 real misol: yozib bo'ladigan 60 tadan 57 tasi to'g'ri (yo'qlari: `qalaysan, qayerdasan`, 2 harfli `ha`; 4 tasi joylashuvda harf yo'q — `скучаю`@uz, `спасибо`@en) (`ghbdtn→привет`, `çjr→срок`, `ыфдщь→salom`, `нхй→yöq`), 104 slang/ism/qisqartma (`спс, норм, щас, qale, zur, Dilnoza, Payme, idk, калесан`) — yolg'on 0. Kamchiliklar: (1) chat so'zlari tiklanmaydi — `йфдфныфт`(qalaysan), `йфнуквфыфт`(qayerdasan) → null (ro'yxatda yo'q, UzMorph `-san` ni qalay/qayerda ga ulamaydi); (2) opechatkadan yolg'on almashtirish: top-3000 so'zda 1-tahrir xatosining 0.11% (uz) / 0.24% (uzc) / 0.23% (ru) — `nez(tez)→туя, çvn(çin)→Бмт, utq(nutq)→гей, сўвуқ→codes, уда(жуда)→elf, ьзр(узр)→mph, нук(наук)→yer`; (3) yozish davomida qisqa prefiks — `ещь→Tom` (tomorrow), `игп→bug` (bugun), `шыр→ish`, `rjy→кон` — taklif: 3 harfli natija faqat daraja ≤ 2 (что/как/где/срок/bor/kel — 0; шок 6, elf 7, geo 8, mph 4, кон 6, ish 7); prefiksda (bo'sh joydan oldin) ≥ 4 harf yoki daraja ≤ 1; `swap_uz` ga chat so'zlari (`qalaysan, qayerdasan, yaxşimisan, nimaga`) yoki UzMorph'ga `-san/-man` ni ravish/olmosh o'zaklariga ulash — foyda 3/5, murakkablik 1/5 — **2026-10-27: 3 harfli daraja ≤ 2 qoidasi kodda bor; `qalaysan` hali yo'q (f = 1) → audit T3**
- 2026-10-27 · **bajarildi (2026-10-27: `SHORT_VERB` + öl öp öç oç, `ölmoq öpmoq oçmoq` add_moq_verbs'dan, `yuvmoq öçmoq` extra_words'dan)** — **1.7.0 lug'at: 196 ta `-moq` — QABUL**, yolg'on o'zak topilmadi (ro'yxat to'liq ko'rildi). `-iş` birgalik shakllari (`bilişmoq, borişmoq, ketişmoq, olişmoq, yeyişmoq`) grammatik jihatdan to'g'ri, lekin lemma sifatida kam uchraydi — zarari yo'q. Yetishmaydiganlari: `ölmoq` (öldi 24, ölgan 37, öladi 11), `öpmoq` (öpdi 40, öpadi 7), `öçmoq` (öçdi 22) — 2 harfli o'zak `SHORT_VERB` da yo'q; `yuvmoq` (yuvaman 18, yuvadi 16, yuvdi 15) — lug'atda `yuvgan` yo'q, shuning uchun `-gan` sharti to'sdi; natijada `öpib` → [ötib, öqib, öpiş] (to'g'ri so'z tuzatiladi), `yuvyapm` → [] — taklif: `UzMorph.SHORT_VERB` ga `öl öp öç` qo'shish (`öt`, `oq` — ot ham, qo'shilmasin), `yuvmoq` ni `tools/extra_words_uz.txt` ga qo'shish (yoki `add_moq_verbs` da `-gan` o'rniga ≥ 5 xil dalil shakli) — foyda 3/5, murakkablik 1/5
- 2026-10-27 · **bajarildi (2026-10-27: `fortepyano`, `Reykyavik`; generator — `build_dict.yy_case`; `fyuçers/italyança` — ochiq, korpus kerak)** — `yy → y` (49 ta so'z) **to'g'ri**: `tayyor/sayyoh/muayyan` tegilmagan, undosh+yy+unli qolmadi. Qoldiqlar: bosh harf adashgan — `Fortepyano:1` (oddiy so'z, kichik harf bilan bo'lishi kerak), `reykyavik:1` (shahar nomi, bosh harf bilan bo'lishi kerak; eskisi `Reykyyavik` edi); `fyyuçers` va `italyyança` o'chdi, lekin `fyuçers`/`italyança` qo'shilmadi — taklif: `build_dict.py` da yy tuzatilganda bosh harf eski yozuvdan olinsin (korpusdagi gap boshidagi shakldan emas); yo'qolgan ikkitasini tekshirish — foyda 1/5, murakkablik 1/5
- 2026-10-27 · Lug'atda bosh harfli oddiy fe'l shakllari (eski muammo, 1.7.0 da ham bor): `Bilmadim:8, Borayapman:1, Kelibdi:1, Qurimayapti:1, Ustaman:1, Respublikamiz:1` — kichik harfli varianti yo'q, shuning uchun gap o'rtasida ham bosh harf bilan chiqadi — misol: `men bilmad` → [**Bilmadim**, bilmadi, …], `hozir borayap` → [**Borayapman**, …], `kelib` → [kelibsiz, **Kelibdi**, kelibmi] — taklif: `build_dict.py` da faqat bosh harfli ko'rinishga ega so'zni, agar `UzMorph` uni fe'l shakli deb tahlil qilsa (o'zak+moq lug'atda bor) yoki korpusda faqat gap boshida uchragan bo'lsa, kichik harfga o'tkazish — foyda 3/5, murakkablik 1/5 — **2026-10-27: to'liq ro'yxat va generator qoidasi → audit T1**
- 2026-10-27 · **1.7.0 F1 TextRestorer: QABUL; Viterbi QOLSIN.** 50 ta chat gapi (apostrofsiz, 203 so'z: 47 tasi tiklanishi kerak, 156 tasi toza; ikki ma'noli juftlar ataylab ko'p qo'yildi): Viterbi 39/47 (83%), greedy 39/47; toza so'zdagi yolg'on o'zgarish: Viterbi 1/156, greedy 2/156 (greedy `som baliq` → `söm baliq` qildi, Viterbi o'ng kontekst bilan qoldirdi); 41/50 gap to'liq to'g'ri. Ikki ma'noli juftlarsiz gaplarning hammasi to'g'ri tiklandi, bitta istisno — `bağda` lug'atda umuman yo'q. Yanglishlar faqat juftlarda: `Tort yaşar`/`Tort soatdan` → tort (tört 146 / tort 52 — nisbat 2.8 < 5, `tört yaşar`/`tört soatdan` bigrami yo'q); `neça som turadi` → som (söm 9 / som 1 — aynan 5 ga teng, durang yozilgan shaklga ketadi); `Olim haqida`, `Ot pufagi`, `tez ot` — kontekstsiz haqiqatan ham ikki ma'noli; `Oşga qoşiq kerak` → **qöşiq** (yagona yolg'on). Lug'atda kontekstsiz o'zgaradigan juftlar kam: yozilgan shakli f ≥ 10 bo'lgani atigi 6 ta — `oz→öz, zor→zör, yoq→yöq, otdi→ötdi, qoşiq→qöşiq, oqib→öqib`. Sinab ko'rildi va **rad etildi** (TextRestoreEval, urug' 1, 2000 gap): (a) yozilgan shakl f ≥ 10 bo'lsa KEEP = ln 20 → A M1 (f≥1) 95.90 → 92.75% (−3.15 pp), M2 0.398 → 0.378% (97 → 92 ta yolg'on); (b) 9 ta ikki ma'noli so'zga KEEP = ln 50 → M1 −0.46 pp, M2 −1 ta yolg'on — Leipzig'da bu so'zlarning ko'pi aslida ö-li shakl. Viterbi: M4 −0.12 pp (farq kichik), chatda yolg'on o'zgarish 2 marta kam, uzc +0.17 pp — greedy'ga qaytishga asos yo'q — taklif: (1) o'ng kontekstda keyingi so'zning o'zagiga backoff: `count(tört, soatdan)=0` bo'lsa `count(tört, soat)=3` (`UzMorph` o'zagi) — `Tört soatdan`, `Tört yaşar` uchun; TextRestoreEval M1/M2 bilan o'lchab; (2) `söm` chastotasi 9 — juda kam (pul chatda keng ishlatiladi), `extra_words_uz.txt` da `söm` ni ≥ 100 ga ko'tarish (`neça som` → söm); (3) `bağ`, `bağda`, `bağimizda` ni lug'atga qo'shish — foyda 3/5, murakkablik 2/5 — **2026-10-27: (2) `söm` → audit T3, (3) `bağ`, `yoğon` → audit T9**
- 2026-10-27 · **(1) bajarildi (2026-10-27: bigram bor — GLUE tekshirilmaydi; (2)–(4) ochiq)** — **1.7.0 F2 SpaceSplit: QABUL, `spaceSplit = true` qolsin** (real misollarda yolg'on bo'linish 0). 25 ta uz chat misolidan 20 tasi to'g'ri (`rahmatkatta, nimaqilyapsan, qaçonkelasan, olibkeldim, menhozir, iltimosyozing, keyinaytaman, bugunişda, uyganketdim, telefonqilaman, xayrlitun, yaxşiqoling, hammagarahmat`…), ru 5/7 (`какдела, спасибобольшое, приветмкак, доброеутро, спокойнойночи`), en 2/6, uzc 0/2. 45 ta to'g'ri uzun so'zda (`universitetlarimizda, qoşilişi, kitobxonlarimiz, temiryölçilar, Toşkentdagi, sotuvçilarimiz, örganayotganlar, yozolmayapman, davlatlararo, kutubxonaçi, teleserial`…) bo'linish **yo'q**; `qişloqxöjaligi` → `qişloq xöjaligi` — to'g'ri (alohida yoziladi). Topilmagan holatlar va sabablari: (a) `salomqalaysan`, `salombqalaysan` → [] — `qalaysan` f=1 (1.8 / mln < minFreq 5), bigram yo'q (lug'at yangilik uslubida; `qalaysiz` 74); (b) `nimagap` → [nimaga], `немогу` → [немого] — **GLUE qoidasi**: `nima+ga…` va `не+мо…` lug'atdagi so'z boshi, bigram bor bo'lsa ham (`nima gap` count 33) bo'linish tashlanadi; (c) `ötgankuni`, `rahmatsizga` → [] — `Suffixes.wellFormed` (`ötgan+ku+ni`, `rahmat+siz+ga`) bo'linishni to'sadi; (d) `beşyuz` (f=0), en `thankyou` (f=1950) lug'atda bor; (e) `рахматкатта` — bo'lak tiklanmaydi (`раҳмат`); (f) 3 bo'lakli (`ятебялюблю`, `iloveyou`, `howareyou`) — rejada rad etilgan. Yana: `assalomualaykum` → [**assalomalaykum** (f=0, imlo lug'ati), Assalomu alaykum] — f=0 tuzatish bigramli bo'linishdan oldin; `atthe` → [**tthe**, at the, att he] — taklif: (1) **GLUE dan istisno: `count(l, r) > 0` bo'lsa GLUE tekshirilmasin** — o'lchandi (SpaceEval, urug' 1, 2000 gap): uz R1 52.6 → 53.0, R3 54.0 → 54.5, (ii) R3 55.4 → 56.1; uzc R3 69.4 → 70.5, (ii) 69.7 → 71.1; FP3/FP1/FPp **o'zgarmadi** (uz 0.10/0.07/0.27, uzc 0.17/0.08/0.21); ru (`не могу`, `не знаю`) — ru holdout fayli bu muhitda yo'q edi, tekshirish kerak; (2) `wellFormed` bigram bo'lsa to'smasin: `count(l, r) ≥ 3` (`ötgan kuni` 8) — bo'linish 2-/3-o'ringa; (3) lug'atdagi so'z, lekin bigram so'zning o'zidan kuchli (`thankyou`, f=0 `beşyuz`) — bo'linish ham taklif qilinsin; (4) `extra_words_uz.txt`: `qalaysan, qalaysizlar, yaxşimisan` chastotasini ko'tarish; `assalomalaykum` (f=0) ni lug'atdan chiqarish — har biri FP3/FPp bilan o'lchansin — foyda 4/5, murakkablik 2/5 — **2026-10-27: (4) `qalaysan` → audit T3; yangi yolg'on bo'linishlar → audit T8**
- 2026-10-27 · **bajarildi (2026-10-27: `UzMorph.follows` — a/di/ti/i dan keyin nisbat/-k/-çi yo'q, -k faqat di/ti/sa/mi dan keyin; `yoziy, olasida` — ochiq)** — **1.7.0 morfologiya: eski probe'lar TUZALDI** — `olibn` → [olib, olin] (axlat `olibni` yo'q), `bilib` → [bilibdi, bilibmi, bilibsiz], `borayotganl` → [borayotganlar, borayotganlik, borayotganlari], `kelmoqda` → [kelmoqdalar, kelmoqdami, kelmoqdasiz], `bilmayapm` → [bilmayapmanmi, bilmayapman], `qaytayapm` → [qaytayapman], `öqib` → [öqibdi, öqibmi, öqibsiz], `kompyuterimd` → [kompyuterimda, …]; yangi fe'llar bilan `kiyinyapm, soğinyapm, uçraşayl, gaplaşamizm, örganyapm` — to'g'ri. Qolgan: `yozibd` → [**yozib**, yozibdi, yozibdir] (qisqartiruvchi tuzatish 1-o'rinda — 2026-10-26 yozuvi), `bilmayapm` da `-manmi` `-man` dan oldin, `Toşkentdagilarg` → [], `tuzalib` → [] (`tuzalmoq` yo'q). **Yangi noto'g'ri zanjirlar** (uz_suffixes: 210 yangi, 192 yo'qolgan): yangi `-moq` o'zaklari tufayli oddiy so'zlar fe'l deb tahlil qilindi — `bilan` = bil+a+n (**V:a+n 5245** — jadvalda yuqori o'rinda), `oldin` = ol+di+n (V:di+n 670), `undan` = unda+n (V:n 399), `oltin` = ol+ti+n, `oliy` = ol+i+y, `dengiz` = de+ngiz (88), `demak` = de+ma+k (21), `yerda` = ye+r+da (835), `uçinçi` = uç+in+çi (40), `singari` = sin+ga+r+i. Natijada `wellFormed` axlatni qabul qiladi: `kelan, yozan, boran, keldin, kelmak, yozmak, yoziy, keliy, kelinçi, olasida, kelasiga` = WF (imlo tekshiruvi belgilamaydi, SpaceSplit to'xtaydi); takliflarda `adaşd` → [adaşdi, adaşdik, **adaşdin**], `silkitd` → [… **silkitdin**] — taklif: `UzMorph.chain` da (VERB to'plami) **`a`, `di`, `i` dan keyin `n t k in ir iz çi inçi nçi` kelmaydi; `k` faqat `di/ti/sa/mi` dan keyin** (+ `build_suffixes.py` da xuddi shu, jadvalni qayta qurish). O'lchandi (Leipzig ajratilgan qism, lug'atda yo'q 64 794 token; `k` faqat di/sa bilan): wellFormed 51.60 → 51.49%; WF dan chiqqan 57 tur / 73 token — asosan korpus imlo xatolari (`çiziklar, ortik, yutuklari, qöşiklari, quruklik` — q o'rniga k), haqiqiy yo'qotishlar `kettik, bormikin, olmadimikin, aytayaptiki` — `k` ni `ti/mi` dan keyin ham ruxsat berish bilan qaytadi; `kelan, yozan, boran, keldin, kelmak, yozmak` WF bo'lmaydi (`yoziy, kelinçi, olasida` qoladi — keyingi qadam). Kengroq variant (nisbat faqat o'zak/nisbatdan keyin; `a/y` dan keyin faqat shaxs/zamon) — rad: `qolay, beray, birlaşaylik, sinaşdi, çiqayapti, qilayapti` kabi to'g'ri shakllar yo'qoladi (−0.77 pp) — foyda 3/5, murakkablik 2/5

**2026-10-27 · 1.7.0 dan keyingi TO'LIQ audit — ustuvor topshiriqlar (T1–T13).** Haqiqiy `Predictor`/`LanguagePack`, eval
harness'lar (`PredictEval`, `SpellEval`, `SuffixEval`, `SpaceEval`, `RecorrectEval`) va 70 ta tipik xato + 60 ta chat so'zi bilan probe.
Hozirgi o'lchov (urug' 1; uz/uzc — Leipzig D-041 ajratilgan qismining **faqat kirill** gaplari, 2000 ta; ru/en — Tatoeba `id % 50`):

| | Keyingi top-3 | 1 harf | 2 harf | 3 harf | KSR | Opechatka top-3 (RecorrectEval) | Toza so'zga yolg'on tuzatish |
|---|---|---|---|---|---|---|---|
| uz Leipzig / chat (78 so'z) | 5.8 / 23.1 | 16.5 / 50.0 | 23.9 / 65.8 | 38.9 / 81.5 | 29.9 / 56.8 | 73.9% (lug'atdagi so'z 93.5%) | 4.5% (qo'lda: ~yarmi korpus xatosi) |
| uzc Leipzig / chat | 16.5 / 23.1 | 32.1 / 46.2 | 42.1 / 57.9 | 55.6 / 80.0 | 43.7 / 53.0 | 90.1% | 4.4% |
| ru Tatoeba / chat | 24.0 / 39.8 | 44.0 / 62.8 | 52.1 / 67.6 | 58.3 / 75.0 | 41.2 / 54.7 | 90.0% | 3.2% |
| en Tatoeba / chat | 31.4 / 54.7 | 54.6 / 80.2 | 60.8 / 88.2 | 75.2 / 96.6 | 48.4 / 62.3 | 96.8% | 1.8% |

SpellEval 0.56%; SuffixEval M2 43.6/46.5%, M4 1.7%, M7 7.0%, M5 98.2%, M5b 94.2%; SpaceEval R3 uz 54.8 / uzc 70.5 / ru 62.5 /
en 78.0%, FP3 0.09/0.17/0.04/0.05%. Chat to'plami 1.5.0 dagi bilan bir xil (uz 2 harf 65.8%) — chat sifati 3 versiyadan beri
o'smagan. **Eslatma (o'lchov tuzog'i):** Leipzig `uzb_community_2017` ning yarmi eski lotin gaplar (342 082 lotin / 319 584 kirill /
1 453 aralash) — `PredictEval uz/uzc` ga butun ajratilgan qism berilsa, lotin gaplar uzc'da hech qachon topilmaydi (uzc 2 harf 42 → 22%):
faqat kirill qatorlarini filtrlash kerak (TESTING.md ga qo'shilsin). uz lug'ati Leipzig'ning lotin yarmidan ham, kirill yarmidan ham
foydalanmaydi — uz korpusi jami **546 307 token** (Tatoeba tarjimalari 537k, sharhlar 28k, uzlib 32k, seed).

- 2026-10-27 · **bajarildi (2026-10-27; D-051: 1715 → 885 bosh harfli f > 0)** — **T1 [1.8.0] Bosh harf: 774 ta oddiy so'z lug'atda faqat bosh harf bilan — gap o'rtasida ham bosh harf bilan taklif qilinadi** — misol: `bu korxo` → [**Korxona**, korxonada…] (Leipzig'da gap o'rtasida korxona 950 / Korxona 1), `men bilmad` → [**Bilmadim**, …], `u axi` → [**Axir**], `siz aytganç` → [**Aytgança**], `qöşni imtiyo` → [**Imtiyoz**], `bir qumur` → [**Qumursqa**], `mabod` → [**Mabodo**], `balk` → [balki, **Balkim**], `u xöp` → `Xöp`, `onajo` → [**Onajon**], `hozir borayap` → [**Borayapman**], `kelib` → [kelibsiz, **Kelibdi**]. Sabab (`build_dict.assemble`): `form = cap if cap_mid > 2 * lower_mid` — gap o'rtasida **bir marta** bosh harf (sarlavha, tire/qo'shtirnoqdan keyin) va 0 kichik → bosh harf; `--fix` rejimida esa `existing_bad` eski bosh harfli qarorni "kichik harflisi hunspell rad etgan" deb qayta ishlab chiqaradi (o'zini o'zi abadiylashtiradi). Statistika: f > 0 bosh harfli 1 715 so'zdan 260 tasi gap o'rtasida ≥ 3 marta bosh harf bilan (haqiqiy atoqli ot), qolgan 1 455 tasidan 620 tasining hunspell `.dic` dagi eng uzun o'zagi bosh harfli (Hindiston, Moskva, Telegram, Anna — qoladi), **821 tasining o'zagi kichik harfli** (`korxona, imtiyoz, axir, bil-`), 14 tasi aniqlanmadi — taklif (`tools/build_dict.py`, kod agenti uchun aniq): (1) `common_lower(k)`: `.dic` dagi kichik harfli o'zaklar (yangi alifboga o'girilgan) ichida `k` ning ≥ 3 harfli eng uzun prefiksi `ls` bor va bosh harfli o'zaklar ichidagi eng uzun prefiks `cs` yo'q yoki `len(cs) < len(ls) − 1`; (2) Leipzig tekshiruvi (ixtiyoriy argument/`YA_LEIPZIG` muhit o'zgaruvchisi, `uzb_community_2017-sentences.txt`, faqat lotin qatorlar, gap o'rtasidagi tokenlar): bosh harf ≥ 3 va > 2 × kichik bo'lsa — atoqli ot (47 ta qaytadi: `Respublikasida 322/14, Sibir 182/12, Janobi 148/9, Registon 56/2, Ramazon 93/25, Martin 27/1`); (3) `assemble` da: `cap_mid ≤ 2 and common_lower(k) and not leipzig_proper(k)` → kichik harf; `existing_bad` da shu kalitlar uchun "bosh harf → kichik rad" tarmog'i ishlamasin. Leipzig yo'q bo'lsa — qoida qo'llanmaydi (ogohlantirish), aks holda `Respublikasida` kichik bo'lib qoladi. Kutilgan natija: 774 so'z kichik harfga (to'liq ro'yxatni CHANGELOG'ga emas, build log'ga chiqarish); test (`LangQualityTest` yoki yangi `UzCaseTest`): `bilmadim, korxona, axir, aytgança, mabodo, imtiyoz, qumursqa, borayapman, kelibdi, xöp` kichik; `Toşkent, Moskva, Hindiston, Telegram, Anna, Respublikasida` bosh harf bilan. O'lchov: PredictEval (uz chat/Leipzig) o'zgarmasligi kerak (kanonik solishtirish), SpellEval (gap o'rtasidagi bosh harf qoidasi `SpellLogic` lug'atdagi bosh harfga tayanadi) ±0.02 pp ichida; keyin `build_suffixes.py`, `build_swap_words.py`, `build_letter_lm.py`, `build_lang.py uzc` qayta (sha256 testlari). Xavf: kam uchraydigan xorijiy ismlar (`Genri, Tim, Sofi, Xoking` — Tatoeba) kichik harfga tushadi (f ≤ 7, zarari yo'q) — foyda 4/5, murakkablik 2/5
- 2026-10-27 · **bajarildi (2026-10-27; D-051: qay 2, töğri 447, jon 8)** — **T2 [1.8.0] Manba axlati: uzlib viktorinasi shabloni + noto'g'ri variantlar; `STOP_NAMES` kundalik so'zlarni (jon, tom, bob) nolga tushiradi** — misol: `qa` → [**qay**, qanday, qaçon], `<s>` → [men, bu, siz, biz, uning, **qay:1502**…], `xa` → [**xatoliklar:729**, xato, xabar]. Manbasi Tatoeba emas: `uz_processed.csv` (1 861 savol, 1 501 tasi `correct_word` turi) — har savol "Qay biri to'g'ri?" (`qay` 1 501, `biri` 1 503, `töğri` 1 501 shu yerdan — `töğri:2339` ning 64% i shablon!), variantlarning 3 tasi ataylab xato yozilgan (`qatiy nazar, qati nazar, uvillavoraman, Illiada`) — hunspell o'tkazib yuborganlari lug'atga chastota bilan kiradi (`yoşarmoq, oyoğosti, eçkiemar, ohanrabo, sovqotmoq, yetkizmoq, horğin, bolaxona, dermantin`); uzlib'dan faqat noto'g'ri variantlarda uchragan va lug'atda f > 0 bo'lgan 896 so'z (hammasi ham xato emas, lekin chastotasi asossiz). `STOP_NAMES` (`build_dict.py:62`) `jon, jonga, jonni, tom, tomga, tomni, tomdan, bob` ni **butunlay** tashlaydi — korpusda gap o'rtasida kichik harf bilan: jon 13, tom 13, tomdan 7, jonga 6, tomga 5 (jon — "jonim", tom — "uyning tomi", bob — "kitob bobi"); natijada `jon` f=0 → tiklash `jon → jön` (2026-10-26 yozuvi), n-gramda `jon` konteksti yo'q — taklif (`tools/build_dict.py count_corpora` va `tools/build_ngrams.py` — ikkalasida bir xil yordamchi funksiya, masalan `build_dict.corpus_lines(path)`): (1) `.csv` manba `csv.DictReader` bilan o'qilsin: `type == "correct_word"` — faqat `option_{answer}` matni (savol matni tashlanadi), boshqa turlar — `question` (shablon "Qay biri to'g'ri?" va `[MASK]` olib tashlangan) + `option_{answer}`; (2) `STOP_NAMES` dagi so'z faqat **gap o'rtasida va kichik harf bilan** yozilgani sanalsin (`i > 0 and t == t.lower()`), bosh harflisi tashlansin; n-gramda ham shunday. Kutilgan: `qay` 1504 → ~3, `biri` 1791 → ~290, `töğri` 2339 → ~840, `xatoliklar` 729 → ~4, `<s>` ro'yxatidan `qay` chiqadi; `qa` → [qanday, qaçon, qayerda]; `jon` ≈ 13, `tom` ≈ 13. Test: `LangQualityTest uz` — `qay` top-200 da yo'q, `jon` f > 0, `Tom/Meri` lug'atda yo'q. O'lchov: PredictEval chat va Leipzig (kutilgan: 1 harf `qa…` so'zlarida +), SpellEval, RestoreEval (`jon → jön` yolg'oni yo'qolishi kerak). Xavf: `töğri` pasayadi, lekin baribir top-50 da — foyda 4/5, murakkablik 1/5
- 2026-10-27 · **bajarildi (2026-10-27; D-051: 47 so'z, seed 455 gap, chat_uz.txt 200 gap — keyingi 9.4 → 15.5%, 2 harf 35.7 → 43.2%)** — **T3 [1.8.0] Chat leksikasi: kundalik so'zlar lug'atda yo'q yoki f ≤ 3; seed iboralarda "sen" shakli umuman yo'q** — misol (hozirgi chastota): `qalaysan:1, qayerdasan:1, yaxşimisan:3, söm:9` (uzc `сўм:1619`!), `qalaysizlar, kelayapman, ketayapman, jönatdim, jönataman, soğindingmi, körişguncha, inşaalloh, akajon, ketdingmi, yetdingmi, çarçading, uxladingmi, keçikyapman` — **yo'q**; `opajon, ukajon, mayliga, iftor, lokatsiya, Payme, Uzcard, Humo` — f=0; `jonim:1, keldingmi:1, alhamdulillah:1, röza:3, boryapman:2, uxlayapman:5`. Natijada: `100 ming ` → [dollar, dollarga, **sözga**] (söm yo'q), `Qalaysan ` / `Yaxşimisan ` / `Nima qilyapsan ` → [men, bu, siz], `Assalomu alaykum ` → [men, bu, siz], `Rahmat ` → [sizlarga, kattakon, qilsin], `Ha ` → [biz, men, iltimos], `salomqalaysan` bo'linmaydi, LayoutSwap `йфдфныфт` → null; `okey` → [**jokey**], `akajon` → [akaxon, ayajon, ukajon] (yolg'on tuzatish). `seed_phrases.txt`: 131 gap, **0 ta** "sen" shakli (`-san, -ding, -dingmi, -yapsan`), pul/narx — 2 gap, 23 tasi vergulli (vergul bigramni uzadi — T4) — taklif (kod agenti uchun aniq): (a) `tools/extra_words_uz.txt` ga quyidagilar (lug'atda bor bo'lsa chastota `max` bilan ko'tariladi — `add_extra`): **f=120**: `söm qalaysan`; **f=80**: `qayerdasan yaxşimisan jonim inşaalloh`; **f=60**: `kelyapman körişguncha xöp`; **f=40**: `qalaysizlar yaxşimisizlar boryapman borayapman ketayapman kelayapman jönatdim jönataman jönatmoq keldingmi ketdingmi soğindingmi tabriklaymiz` (`jönatmoq` — `add_moq_verbs` `-gan` yo'qligi uchun o'tkazib yuborgan); **f=20**: `akajon opajon ukajon oyijon dadajon mayliga iftor saharlik röza alhamdulillah maşaalloh yetdingmi çarçading uxladingmi uxlayapman keçikyapman ovqatlandingmi sömga sömdan lokatsiya`; **f=10**: `Payme Uzcard Humo Click`. Mezon (keyinchalik qo'shiladigan so'zlar uchun): (1) yangi alifbo imlosi bo'yicha to'g'ri (adabiy yoki keng tarqalgan so'zlashuv shakli; `kevotman, qale, nma, zvonok` — **yo'q**, ular tuzatilmasa yetarli); (2) quyidagidan kamida biri: uzc lug'atida kirill shakli f ≥ 50, sharhlar korpusida ≥ 2, top-300 fe'lning 1/2-shaxs (sen/siz) tuslangan shakli; (3) chastota rang bo'yicha: asosiy chat so'zi top-600 (f ≈ 100), qolgani top-3000 (f ≈ 20–40) — eng ko'p so'zlardan (`men, bu, siz`) yuqori qo'yilmaydi. (b) `tools/seed_phrases.txt` 131 → ~450 gap (×30 og'irlik saqlanadi), mavzular va soni: salomlashish/hol-ahvol "sen" va "siz" ikkala shaklda (60: `Qalaysan? Yaxşimisan? Nima gap? Işlaring yaxşimi? Uydagilar tinçmi?`), joylaşuv va vaqt (50: `Qayerdasan? Yöldaman, 10 daqiqada yetaman. Keçikyapman, kutib tur. Soat beşda uçraşamiz.`), pul va xarid (50: `Neça söm? 100 ming söm. Kartaga taşlab ber. Payme orqali tölayman. Dökondan non olib kel.`), oila (40: `Onam salom aytdi. Dadamga ayt. Ukajon, uyga kel.`), uzr/rahmat (30: `Rahmat katta. Katta rahmat. Uzr, keç qoldim.`), tabrik/ta'ziya/diniy (40: `Tuğilgan kuning bilan! Juma muborak. Ramazon muborak. Joylari jannatda bölsin. Sabr bersin. Inşaalloh.`), ish/maktab (40), sog'liq (20: `Tuzaldingmi? Tezroq tuzalib ket.`), telefon/xabar (30: `Telefon qil. Xabar yoz. Lokatsiya taşla. Telegramga yubor.`), qisqa javoblar (30: `Ha, mayli. Xöp. Bilmadim. Tuşundim. Hozir.`); har iboradan vergulsiz varianti ham (`Rahmat, katta` → `Rahmat katta`). Seed eski lotinda yoziladi (`to_new_alphabet` o'giradi) — `sh` ikki tovush bo'lgan so'zda tutuq (`Is'hoq`). (c) **Baholash to'plami alohida**: `tests/data/chat_uz.txt` — 200 ta chat gapi, seed bilan **so'zma-so'z ustma-ust tushmaydi** (boshqa agent yoki qo'lda yozilsin), `PredictEval <assets> uz tests/data/chat_uz.txt 200 1` bilan; uzc uchun xuddi shu gaplar kirillda. Kutilgan (o'lchansin): chat 2 harf ≥ +5 pp, keyingi so'z ≥ +5 pp; Leipzig −0.3 pp dan ko'p tushmasin; SpaceEval FP3 o'zgarmasin, `salomqalaysan` → `salom qalaysan`; LayoutSwapTest'ga `йфдфныфт → qalaysan`, `йфнуквфыфт → qayerdasan`; RestoreEval/TextRestoreEval (`neça som turadi` → söm). Xavf: seed ×30 og'irlikda haddan ko'p bir xil ibora `<s>` ni egallaydi — `<s>` dagi ulushni (hozir men 13 692 / 91 444) tekshirish; uzc paketi lotin chastotasidan (×5) qayta quriladi — UzcDataTest — foyda 5/5, murakkablik 2/5
- 2026-10-27 · **bajarildi (2026-10-27; D-051)** — **T4 [T3 bilan birga] uz n-gram generatori vergul orqali bigramni uzadi va gap bo'lagi boshini `<s>` deb sanamaydi (uzc/ru/en sanaydi)** — misol: seed'dagi `Assalomu alaykum, qalaysiz?` dan `alaykum → qalaysiz` bigrami yo'q: `assalomu alaykum` va `alaykum` konteksti **umuman yo'q**, `mayli` konteksti yo'q (`Ha, mayli.` / `Mayli, kelişdik.`) — taklif: `tools/build_ngrams.py` da (a) bo'lak boshi `[None]` o'rniga `<s>` (uzc/ru/en bilan bir xil) va (b) oldingi bo'lakning oxirgi so'zi → keyingi bo'lakning birinchi so'zi bigrami (trigramsiz, xuddi shu og'irlik). O'lchandi (generator nusxasi, korpus `tools/.cache` dan — hozirgi `uz_ngrams.txt` bilan bayt-bayt bir xil qayta qurilishi tekshirildi): faqat (a) — o'zgarish ~0; **(a)+(b)**: chat keyingi so'z 23.1 → **25.6%**, 2 harf 65.8 → **67.1%**, KSR 56.8 → 57.4%; Leipzig 5.8/23.9/38.9/29.9 → 5.8/23.9/38.8/29.9 (o'zgarmadi); `Assalomu alaykum ` → [yaxşimisiz, qalaysiz, men], `Mayli ` → [kelişdik, tuşundim, ketaylik], `rahmat` davomlari `hammasi, siz, sizga, yaxşi` (oldin `qilsin` birinchi). Ilovada vergul qo'yilsa (`Assalomu alaykum, `) — baribir `<s>` ro'yxati (Predictor 1.1.1 qoidasi); keyingi qadam: `Predictor.context` da verguldan keyin `count(prev1, ·)` bor bo'lsa avval o'sha bigram, keyin `<s>` (PredictEval chat + Leipzig bilan o'lchab) — foyda 4/5, murakkablik 1/5
- 2026-10-27 · **bajarildi (2026-10-27; D-051: (a)+(b)+(c), buyruq + -lar; 922 zanjir)** — **T5 [1.8.0] Qo'shimchalar: kelishikdan keyin ko'plik/kelishik/egalik qo'shiladi — grammatik xato takliflar** — misol: `taksiga` → [**taksigani, taksigalar, taksiganing**], `dökonga` → [**dökongani, dökongalar, dökonganing**], `mayliga` → [mayligaça, **mayliganimdan, mayliganini**], `nimaga` → [… **nimagani**], `telegramdan` → [**telegramdansiz**], buyruq `-ing`: `yuboring` → [yuboringlar, **yuboringni, yuboringda**]. Sabab: (1) `UzMorph.follows` da kelishik oxirgi qo'shimcha ekanligi qoidasi yo'q — `uz_suffixes.txt` da N zanjirlar `ga+lar, ga+lar+ni, ga+ni, ga+ni+da, ga+ni+m+dan… (14 qator), ni+ni, ni+lik, ni+dek, qa+ni+ni, qa+siz+mi, i+qa+tan` (jami 21); (2) `Suffixes.complete` dagi "uzun o'zak" tekshiruvi (`i != s0`) qoldiqni turi bo'yicha emas, faqat matn bo'yicha qidiradi — `taksiga`+`ni` → qoldiq `gani` V (`gan+i`) jadvalda bor, shuning uchun o'tadi — taklif (kod agenti uchun aniq): (a) `UzMorph`: `CASE_END = {ga ka qa ni ning dan tan da}` (`ta` — sanoq `-ta` bilan bir xil, kirmaydi); `follows` boshida: prev ∈ CASE_END bo'lsa faqat — `ga/ka/qa` → `ça mi ku dir gina yu u`; `ni` → `mi ku yu u gina ki` (`akamniki`); `ning` → `mi ku yu u ki gina`; `dan/tan` → `mi ku yu u dir gina man san miz siz`; `da` → `gi mi ku yu u dir gina man san miz siz lar ki` (`uydaman, uydalar`); qoida faqat N zanjirlarga (`chain(..., NOUN)`) — V zanjirlardagi `ni` (`ni+b`, `ni+ş`) tegilmasin; `build_suffixes.py` dagi Python nusxasida xuddi shu, jadval qayta qurilsin (`SuffixesTest` har qatorni Java bilan tekshiradi); (b) `Suffixes.complete` (`i != s0` blokida): `rem` uchun mos qator **turi bilan** qidirilsin — N qatori bor bo'lsa o'tadi, faqat V qatori bo'lsa — eng chapdagi o'zak fe'l bo'lsagina (`(kind[ns-1] & 4) != 0`); (c) buyruq: o'zak `p` `-ing/-ingiz/-ng/-ngiz` bilan tugasa, `p − qo'shimcha + moq` lug'atda va `p − qo'shimcha` ot sifatida f < 1 bo'lsa — N zanjirlar taklif qilinmasin (`yuboringni` yo'q, `kitobingni` qoladi). O'lchandi ((a)+(b), jadval filtrlangan nusxa, 943 → 922 qator): `taksiga` → [taksigaça], `dökonga` → [dökongaça], `mayliga` → [mayligaça]; SuffixEval M2 43.6/46.5 → 43.4/46.5%, M4 1.7 → 1.7%, M7 7.0 → 7.1%, M5 98.2 (0), **M5b 94.2 → 94.6%**, yaratilgan takliflar 14 723 → 14 484, ulardan korpusda uchraganlari **51.3 → 51.9%**; SpellEval 0.56 → 0.57% (+3 so'z); PredictEval Leipzig o'zgarmadi. Yo'qotish: `nimadir` → [nimadirlar, nimadirsiz] (`nimadiri, nimadirda` ketdi — `dir` qoldiqning N qatori yo'q; (b) da `dir` uchun istisno yoki jadvalga qo'shish) — foyda 3/5, murakkablik 2/5
- 2026-10-27 · **T6 Tuzatish: to'g'ri shakli lug'atda yo'q so'zdagi opechatka umuman tuzatilmaydi (eng katta xato toifasi)** — misol: `kitobimdq` → [] (kitobimda), `kitoblarimgs` → [], `kitoblarimizfa` → [], `işxonamizfa` → [], `oilamizdagilsrga` → [], `ketayotganmisn` → []; lug'atdagilari esa ishlaydi (`uyimizdq` → uyimizda, `maktabimuzga` → maktabimizga, `döstlarimgs` → döstlarimga — chunki shu shakllar lug'atda f ≥ 1). RecorrectEval (uz, 1000 opechatka): lug'atdagi so'z 790 ta — top-3 93.5%, lug'atda **yo'q** 210 ta — top-3 ~0% (73.9% = 739 = 0.935 × 790); Leipzig'da so'zlarning 17.15% i lug'atda yo'q, ulardan 59% i `wellFormed` (barcha so'zning ~10%). 70 ta probe toifalari: harf tushishi/qo'shni tugma/`ş-s`/`ç-c`/`ö-o`/`ğ-g`/tutuq/`h-x` — lug'atdagi so'zda deyarli 100% (`rahmt, iltmos, telfon, yaxsi, kecirasiz, qacon, togri, kop, soglik, malumot, talim, elon, xamma, xozir, maxalla` — hammasi 1-o'rinda) — taklif: `Corrector` (uz) nomzodlariga lug'atda yo'q, lekin `Suffixes.wellFormed` va o'zagi f ≥ 20 bo'lgan 1-tahrir variantlarini qo'shish (faqat lug'at nomzodi bo'lmasa yoki undan ≥ R baravar "kuchli" bo'lsa; ball = ln(1 + o'zak f) − jarima); o'lchov: RecorrectEval (a) lug'atda yo'q qismi top-3, toza so'zdagi yolg'on tuzatish (hozir 4.5%) +0.3 pp dan oshmasin, SuffixEval M4 ≤ 2%, M5 ≥ 98% — foyda 4/5, murakkablik 3/5
- 2026-10-27 · **T7 Prefiks-tiklash chastotali tuzatishdan ustun** — misol: `bugn` → [**buğni** (f=5), bugun (f=938), Bun]; `yogon` → [**yöğon** (f=2, axlat), yomon, yovon] — `restorations` skelet davomini (`bugn` → `bugni` skeleti) o'rta slotga qo'yadi, 1-tahrir tuzatishning chastotasi qaralmaydi — taklif: `Predictor.restorations` da prefiks (to'ldirish) tiklashi o'rtaga faqat eng yaxshi 1-tahrir tuzatishdan `fv ≥ f_corr / RESTORE_RATIO` bo'lsa; RestoreEval top-1/yolg'on + RecorrectEval bilan o'lchab — foyda 2/5, murakkablik 1/5
- 2026-10-27 · **T8 SpaceSplit: o'ng bo'lak — o'zi lug'atda yo'q yasama shakl yoki yolg'iz qo'shimchaga o'xshash** — misol: `kelvotman` → [**kel otman**], `turidayoq` → [**turida yoq**], `stolbadagi` → [**stol adagi**], `körsatmayotir` → [**körsatma yotir**], `rasmiysining` → [**rasmiy sining**], `sentnerdan` → [**sent erdan**], uzc `шусиз` → [**шу сиз**], `тикилгандек` → [**тикилган дек**] (SpaceEval/RecorrectEval FP ro'yxati) — taklif: `SpaceSplit` da bigramsiz bo'linishda yasama (f = 0, `wellFormed` orqali qabul qilingan) bo'lak o'zagi ≥ 3 harf va o'zak f ≥ minFreq bo'lsin; o'ng bo'lak `UzMorph.DETACHED` da yoki ≤ 3 harfli bo'lsa — faqat bigram bilan; SpaceEval FP3/FPp va R3 bilan o'lchab (R3 −0.3 pp dan ko'p tushmasin) — foyda 2/5, murakkablik 1/5
- 2026-10-27 · **T9 Skelet-dublikat axlat va yetishmaydigan juftlar** — misol: f ≤ 2 va skeleti (ö→o ğ→g ş→s ç→c, tutuqsiz) bir xil so'z ≥ 50 × (≥ 20) ko'p bo'lgan **79 ta**: f=0 — `kaşal, öçiq, ögir, öğir, töng, qöyil, jöy, qör, töş, bölis, bos, öladigan, Rözi, kok, qön, oşa` (31); f ≥ 1 — `bör:6, ösa:2, osa:1, şuv:4, Moş:2, Tös:1, böy:1, öy:1, zörga:1, qal'am:1, Tugilgan:1, Sahar:1, şönğidi:2, yöğon:2, sömla:0` (48; ichida haqiqiy so'zlar ham bor: `ölib, öldim, ölmayman, mis, oylab` — qoldirilsin). Yetishmaydi: `yoğon` (yöğon bor, o'zi yo'q), `bağ, bağda, bağimizda`, `kungi`, `fyuçers`, `italyança` — taklif: `build_dict.py` da avtomatik o'chirmasdan **qo'lda ko'rilgan** ro'yxat (`tools/drop_words_uz.txt`, `extra_words_uz.txt` ga o'xshash) — 79 nomzoddan ko'rib chiqilgan ~50 tasi; yetishmaydiganlar `extra_words_uz.txt` ga (f=10). O'lchov: RestoreEval/TextRestoreEval yolg'on (`songi → şönğidi`, `yogon → yöğon` yo'qolsin), SpellEval — foyda 2/5, murakkablik 1/5
- 2026-10-27 · **T10 (natija salbiy — qilinmasin) Leipzig chastotasini uz lug'atiga oddiy qo'shish** — o'lchandi: Leipzig (D-041 ajratilganidan tashqari, lotin 4.29M + kirill→lotin 4.26M token) sanog'i uz lug'atidagi mavjud so'zlarga `w × f_lz × 546k/8.5M` bilan qo'shildi (yangi so'z qo'shilmadi): w=1 — Leipzig 2 harf 23.9 → **30.6%**, 3 harf 38.9 → 47.5%, KSR 29.9 → 34.3%, RecorrectEval (c) qo'shilgan so'zlar 56.4 → 70.0%; **lekin** chat 2 harf 65.8 → **61.8%** (−4.0 pp), `sa` → [savdo, sabab, savol] (salom chiqib ketdi), `so` → [şo, …], SpellEval yolg'on chiziq 0.56 → **0.80%**, `tugilgan` → [tuğilgan, **tugilganda, tugilgandan**] (Leipzig imlo xatolari f=0 so'zlarni ko'taradi); w=0.3 — Leipzig 2 harf 27.4%, chat 61.8%, SpellEval 0.67%. Xulosa: yangilik korpusi chat uslubini buzadi — T3 (qo'lda chat leksikasi) birinchi. Faqat imlo tekshiruvi uchun alohida "ma'lum shakllar" to'plami (taklifga chiqmaydigan) sifatida — keyinroq, SpellEval bilan — foyda 2/5, murakkablik 2/5
- 2026-10-27 · **T11 ru: `всё` yo'q, yangilik registri, Tatoeba/subtitr qoldiqlari** — misol: `У меня вс` → [все, всех, всего] (`всё` lug'atda yo'q — `keep_e`), `ма` → [марта, мая, мало], `Да` → [Даже, Давно, Данным], `С днём рождения ` → [в, **Тома**, у], `Доброе утро ` → [я, в, **ходит**], `Спокойной ночи ` → [и, не, в], `Купи по` → [после, под, почему]; yaxshi tomoni: `превет, спосибо, пожалуста, сегодна, канечно, извени` — hammasi 1-o'rinda, `щас, спс` — yolg'on tuzatish yo'q — taklif: `lang_ruen.py` da (1) `всё/все` — ma'nosi farq qiladigan juft: ikkalasi ham lug'atda, n-gram ё bilan (OpenSubtitles'da ё ulushi bo'yicha); (2) Tatoeba ism shakllari (`Тома, Тому, Томом, Мэри, Мэри`) — `TATOEBA_NAMES` ga kelishik shakllari; (3) unigram = geometrik o'rtacha(wordfreq, OpenSubtitles) (2026-10-24 yozuvi); (4) `seed_ru.txt` ga tabrik/tilaklar (`С днём рождения! Желаю счастья…`, `Доброе утро, как спала?`, `Спокойной ночи, сладких снов`) — PredictEval ru chat/Tatoeba bilan — foyda 3/5, murakkablik 2/5
- 2026-10-27 · **T12 en: imlo xatolari lug'atda, subtitr davomlari** — misol: `untill:933, seperate:661, definately:741, goverment:457, alot:8511, tommorow:204, thankyou:1950` lug'atda — `untill/definately/goverment/alot` → [] (tuzatilmaydi), `tomorow` → [tomorrow, **tommorow**], `seperate` → [**seperated**]; `Hi ` → [**de**, there, **ho**], `Good morning ` → [to, sir, Mr], `Happy birthday ` → [party, present, is], `lol` → [Lola, lollipop, lolly], `teh` → [the, **Tehran, tehreek**] — taklif: `lang_ruen.py drop_typos` da `TYPO_RATIO` ni 1-tahrir juftlari uchun 300 → 50 (yoki qo'lda ro'yxat: yuqoridagi 7 ta + `wich, becuase, beleive, truely, occured, accomodate`), `thankyou` — lug'atdan (SpaceSplit `thank you` beradi); bigram davomlaridan 2 harfli subtitr undovlari (`ho, de, ha`) tashlansin; `seed_en.txt` ga `Hi, how are you`, `Good morning, have a nice day`, `Happy birthday to you` — foyda 2/5, murakkablik 1/5
- 2026-10-27 · **T13 Yangi chat manbalari (yuklab olinmadi — faqat reja)** — oflayn mavjudlari: `tools/.cache` (Tatoeba tarjimalari 537k token — yagona katta uz manba, uslubi "darslik"; ilova sharhlari 28k — eng chat'ga yaqin; uzlib — T2), `/e/lz/uzb_community_2017` (yangilik/ensiklopediya, T10 — chatga yaramaydi), ru/en OpenSubtitles 40 MB (allaqachon ishlatiladi). Chat uchun nomzodlar (hajmi va litsenziyasi **yuklashdan oldin sahifada tekshirilsin**, yuklangan arxivning `sha256sum` i `tools/.cache/SOURCES.sha256` ga yozilsin va `build_*.py` boshida tekshirilsin, arxiv alohida bo'sh papkaga ochilsin): (1) Mozilla Common Voice — o'zbekcha matn gaplari (sentence collector), **CC0-1.0**, `https://github.com/common-voice/common-voice` (`server/data/uz/` yoki joriy eksport joyi) — o'qish uchun yozilgan qisqa gaplar, oddiy uslub; ustuvor (CC0, ilova litsenziyasiga to'g'ri keladi); (2) Tatoeba `uzb` eksporti — `https://downloads.tatoeba.org/exports/per_language/uzb/uzb_sentences.tsv.bz2`, CC BY 2.0 FR — avval mavjud `uz_uzbek_corpus.txt` bilan ustma-ustligini tekshirish (ehtimol shu manbaning o'zi); (3) OPUS OpenSubtitles uz — `https://opus.nlpl.eu/` (OpenSubtitles korpusi, `uz` monolingual) — dialog uslubi, lekin litsenziya OpenSubtitles.org shartlariga bog'liq (ru/en uchun allaqachon qabul qilingan — xuddi shu qaror talab qilinadi), hajmi kichik bo'lishi mumkin; (4) CC-100 uz — `https://data.statmt.org/cc-100/uz.txt.xz` — veb (forum/izohlar ham), aralash yozuv va axlat ko'p, faqat filtr bilan (lotin, ≤ 20 so'zli gaplar, `sen/siz` shakllari). Ijtimoiy tarmoq/Telegram ma'lumotlari — **yo'q** (maxfiylik). Ta'sir o'lchovi: T3 (c) dagi `tests/data/chat_uz.txt`, PredictEval Leipzig (regressiya), SpaceEval, LayoutSwap — foyda 4/5, murakkablik 3/5

**1.8.0 da bajarish uchun: T1, T2, T3 (+T4), T5** — hammasi generator/qoida darajasida, kod agenti savolsiz bajara oladi; tartib: T2 → T1 → T3+T4 → T5 (jadval oxirida, lug'at tayyor bo'lgach qayta quriladi), har bosqichdan keyin `build_suffixes/build_swap_words/build_letter_lm/build_lang.py uzc` va `run_tests.sh`. Windows'da hunspell yo'q — `build_dict.py --fix <eski uz_words.txt>` rejimi (T1 dagi `existing_bad` o'zgarishi shu rejim uchun ham).

**2026-10-27 · 1.8.0 F1 `CrossLang` va F2 `PunctHints` — til sifati.** Haqiqiy klasslar, masterdagi assets; korpus: Leipzig
`uzb_community_2017` (to'liq, lotin + kirill), `tools/.cache` (Tatoeba lotin tarjimalari, ilova sharhlari). Qo'lda probe: CrossLang 470 so'z
(en/ru slang, ismlar, joylar, translit), PunctHints 80 kontekst + korpusdagi barcha `-mi.` holatlari (128 ta "." bilan tugagani qo'lda ko'rildi).
Xulosa: **vergul — qabul (+1 kichik ro'yxat); savol — qabul, recall'ni kengaytirish kerak; defis — qisqa ro'yxat bilan yoqilsin;
CrossLang — slang/inglizcha/ruscha so'zlarda qabul, atoqli otlarda tuzatish kerak.**

- 2026-10-27 · **bajarildi (2026-10-27: olmoshlar — `lekin/ammo` uchun, `balki` emas; `balki` shartli — P 88.9% / 72, uz+ 89.4%; docs/TESTING.md)** — **P1 [PunctHints vergul] QABUL; olmosh + `lekin` (so'zlashuvdagi yuklama) — vergul kerak emas** — rasmiy qoidaga mos: zidlov bog'lovchisi
  (`lekin/ammo/biroq`) va `çunki` oldida vergul, uyushiq bo'laklarda ham (`Uy kichik, lekin chiroyli` — to'g'ri, maslahat chiqadi). Istisnolar ishlaydi:
  gap boshi `Lekin` / `Lekin men` → yo'q, `Ammo-lekin` → yo'q, `va lekin`, `ham lekin`, `lekin ammo`, `bordim, lekin` → yo'q; ru `в котором`,
  `для того чтобы`, `Ну а`, `потому что` → yo'q, `Не только он но` → `, но` (to'g'ri). Yolg'on holat: `Sen lekin`, `Bu lekin`, `Siz lekin`, `Bu ammo`
  → `, lekin` (so'zlashuvda "lekin" kuchaytiruvchi yuklama: `Sen lekin zörsan`, Leipzig `Бу лекин қиз болаларга эмас`, `Мен лекин блогни…`) —
  korpusda olmoshdan keyin vergulsiz 7, vergul bilan 6 (jami bog'lovchi oldida vergul 9 780, vergulsiz 947 — asosan tushib qolgan vergul:
  sharhlar `Yaxşi sayt lekin kamçiligi bor`; gap oxiridagi `…yaxşi odam edi lekin.` 52 — maslahat yozish vaqtida chiqadi, buni bilib bo'lmaydi) — taklif:
  `NO_COMMA_UZ += men sen siz u biz ular bu şu öşa sizlar`, `NO_COMMA_UZC += мен сен сиз у биз улар бу шу ўша сизлар` (gap kesim bilan tugaydi —
  olmoshdan keyingi `lekin` deyarli doim yuklama). Qo'shimcha (ixtiyoriy): `balki` faqat `nafaqat` oynada yoki oldingi 3 so'zda `emas` bo'lsa —
  korpusda 2 946 vergulli / 377 vergulsiz (≥ 88.7%; vergulsizlarning bir qismi Leipzig'dagi `¸` vergul) — `nafaqat yoşlar uçun, balki kattalar` —
  foyda 2/5, murakkablik 1/5
- 2026-10-27 · **bajarildi (2026-10-27: (a)–(c); `?` tayanchi uz 52 → 95, uz+ 307 → 538, har qism P ≥ 90.9%; (d) `-aymi` — kiritilmadi)** — **P2 [PunctHints savol] QABUL (yolg'on yo'q), lekin eng ko'p ishlatiladigan so'roq shakllari tushib qoladi** — korpusdagi `-mi` + `.`/`?`
  bilan tugagan so'zlar: maslahat 4 815 ta `?` li holatda chiqadi, 5 140 tasida chiqmaydi. Yolg'on: "." bilan tugagan va maslahat chiqqan 128 holatdan
  ~120 tasi haqiqiy (ritorik) savol (`Faqat yomonlaş bilan iş bitadimi.`, `Озодлик ёрдам берадими.`), ~8 tasi bahsli: bog'langan savol
  (`Muammo şundaki, reja amalga oşadimi.`, `Bilmayman u keladimi.`) va to'ldiruvchi `…, bilasizmi.`; ot + egalik (`xodimi`, `hokimi`, `qadimi`,
  `Ҳокими`) — chiqmaydi (to'g'ri). Tushib qolganlar (korpusda `?` soni): `bormi:516, emasmi:357, борми:340, йўқми:176, mumkinmi:112, kerakmi:119,
  maylimi:105, тўғрими:78, rostmi:58`; qo'lda: `Yaxşimisiz.`, `Tayyormisan.`, `Körganmisiz.`, `Eşitdingmi.`, `Uxlayapsanmi.`, `Kelaymi.` → yo'q — taklif
  (o'lchangan `?` ulushi, "." ga nisbatan): (a) yopiq ro'yxat `bormi 98.4% (871), emasmi 95.5% (531), kerakmi 93.2%, mumkinmi 99.6%, maylimi 100%,
  töğrimi 96.9%, rostmi 100%, şundaymi 98.1%, şunaqami 100%, yaxşimi 97.9%, köpmi 100%` (+ kirill shakllari), jami 96.5% / 2 672; `yöqmi` (90.3%) faqat
  oldingi so'z `-mi` bilan tugamasa va oynada `yoki` bo'lmasa (`keladimi yoki yöqmi.` — bog'langan savol); `ekanmi` (83%), `şartmi` (84%) — yo'q;
  (b) `PERSON_UZ += gan` (`-ganmi` 98.4% / 306); (c) `-misiz/-misan/-misizlar` oxiri, `-mi` dan oldingi o'zak lug'atda (97.4% / 809; 93.5% / 31);
  (d) ixtiyoriy: `-aymi/-aylikmi` (96.1% / 102 — `Улайми` ismi kabi yolg'on bor, o'zak tekshiruvi bilan). PunctEval'da uz/uzc alohida qayta o'lchansin
  (mezon P ≥ 90%) — foyda 3/5, murakkablik 2/5
- 2026-10-27 · **bajarildi (2026-10-27: `HYPHEN_ON = true`, qisqa jadval, yil/oy — o'rtada, qolgani — o'ngda)** — **P3 [PunctHints defis] YOQILSIN — faqat sanoq son bo'la olmaydigan so'zlar bilan** — 1995 yilgi amaldagi imlo qoidalarida arab raqamli
  tartib son defis bilan yoziladi (`2026-yil`, `5-sinf`, `1-sentabr`); korpusdagi 2–18% — kirill davri gazeta odati, qoida emas; maslahat faqat
  taklif (D-013). Lekin jadvaldagi so'zlarning yarmi sanoq son bilan ham keladi va u yerda defis XATO — misol (Leipzig + Tatoeba, bo'sh joyli
  holatda keyingi so'z): `daraja` — `40 daraja sovuq/issiq` (defisli 0.8% / 118), `örin` — `100 öringa möljallangan`, `guruh` — `3 guruhga
  bölinadi` (25/140), `bosqiç`/`bob`/`qavat` — `5 bobdan iborat`, `16 qavatdan iborat`, `maktab` — `45 maktab quriladi`; hozirgi kod bularning
  hammasiga defis taklif qiladi: `40 daraja` → `40-daraja`, `100 örin` → `100-örin`, `3 guruhga` → `3-guruhga` — taklif: `HYPHEN_ON = true`,
  `HYPHEN_UZ/UZC` faqat: `yil:1000:2100` (4 xonali; `yil davomida/mobaynida` ham deyarli doim tartib: `2004 yil davomida`; 1000–1799 da sanoq
  belgisi 24/541), 12 oy (`yanvar…dekabr`, `sentyabr/oktyabr` ham, kirill `январь/январ…`) `:1:31` — keyingi so'z `kuni` (757/1 842), hech qachon
  sanoq emas; `sinf:1:11`, `kurs:1:6`, `asr:1:21` (lotin korpusda 82.8% allaqachon defisli), `modda:1:999`, `band:1:999` (73% / 81% defisli,
  huquqiy havola). Olib tashlansin: `daraja, örin, guruh, bosqiç, bob, qavat, maktab`. Hint ko'rinishi: yil/oy — o'rtada (hozirgidek), qolgani — o'ngda.
  Rasmiy yangi qoidalar (~2026-12, ROADMAP "Rasmiy imlo qoidalari kuzatuvi") chiqqach qayta tekshirilsin — foyda 3/5, murakkablik 1/5
- 2026-10-27 · **bajarildi (2026-10-27: (1)–(4); (4) — swap ro'yxatida daraja ichida chastota yo'q, shuning uchun ru → uz da teng darajada kirill yozuvi tabiiy variant (`йук → yöq`); en → uz da teng daraja hali kam o'zgarishli — nozikroq darajalar `build_swap_words.py` da (lug'at agenti) ochiq; FPc en 3 → 1, ru 19 → 17, R1 E1 82.6 → 77.5% (atoqli otsiz 85.9%))** — **C1 [CrossLang] slang/inglizcha/ruscha so'zlarda QABUL; o'zbek ism va joy nomlarida yolg'on taklif + klaviatura almashinuvi** —
  yolg'on yo'q: en slang/qisqartma 0/49 (`bor, man, kim, sen, ok, lol, idk, gonna, bruh, selfie, tiktok`…), en rus translit 0/23 (`privet, kak,
  dela, spasibo, davay, normalno, seychas`), en typos 0/10, ru slang 0/53 uzc rejimida (`норм, спс, щас, чё, ок, пж, кек, лол, хз, мб, споки,
  кста, кринж, сорян, капец, канеш`); faqat uzc yoqilmagan (ru → uz) holatda `кек` → `kek`, `курага` → `quraga` (UzMorph `qura+ga`). Muammo —
  atoqli otlar: ru rejimida 49/99 o'zbek ism/joy nomiga taklif (`Наманган → Наманган`, `Отабек → Отабек`, `Акмал`, `Бобур`, `Мадина`, `Нукус`,
  `Ангрен` — 33 tasi yozilganining AYNAN o'zi, faqat ta'siri klaviaturani Ўзбекча ga almashtirish; harf o'zgargani — ruscha matnda ruscha shakl
  to'g'ri: `Тохир → Тоҳир`, `Улугбек → Улуғбек`, `Чирчик → Чирчиқ`, `Кибрай → Қибрай`, `Жахонгир → Жаҳонгир`), en rejimida 15/103 (`Jasur, Oybek,
  Umid, Rustam, Nodir, Yulduz, Bahodir` — o'zi; `Ulugbek → Uluğbek`); O'zbekistondagi ruscha matn so'zlari ham: `хоким → ҳоким`, `хокимият →
  ҳокимият`, `махалла → маҳалла` (ru lug'atida yo'q) — taklif: (1) bosh harf bilan yozilgan so'zda (gap boshidan tashqari) yoki natija
  `toWords.capitalized(best)` bo'lsa — taklif yo'q; (2) natija yozilgan so'zning o'zi bo'lsa (0 o'zgarish, `equalsIgnoreCase`) — o'rtaga emas,
  ko'pi bilan o'ng slotga (yoki umuman yo'q): o'rtadagi bir xil so'z ingliz/rus to'ldirishini siqib chiqaradi, bosilsa kutilmagan til almashadi
  (`bugun → bugun`, `rahmat → rahmat`, `яхши → яхши`); (3) ru lug'atiga (yoki CrossLang istisnosiga) O'zbekiston ruschasi: `хоким хокима хокимом
  хокимият хокимията хокимиятом махалла махалли махалля сум`; (4) bir xil daraja (tier) bo'lsa kam o'zgarishli emas, tez-tez ishlatiladigani:
  ru → uz `йук → yuk` (f=80; `yöq` f=2177, ikkalasi tier 0) — swap ro'yxatida tier 0 juda keng; daraja ichida chastota tartibi yoki nozikroq
  darajalar (16+) kerak — foyda 3/5, murakkablik 2/5
- 2026-10-27 · **bajarildi (2026-10-27: unli + `lmnstzrqdbyvk` + unli (2 joy) va unli + `ntlrs` + ʼ + unli (1 joy) — E2 R1 75.8 → 77.1%, FPc o'zgarmadi, FPt +1)** — **C2 [CrossLang] tutuqli so'zlar (`malumot → maʼlumot`) — o'rtacha muhim** — tutuqli so'zlar uz korpusi tokenlarining 0.68%
  (`baʼzi:263, isteʼmol:203, maʼlumot:176, eʼtibor:146, maʼqul:133, vaʼda:123`), Leipzig kirill qismida 1.48% (`маълум:744, эълон:718, яъни:447,
  эътибор, таълим, таъминлаш, санъат`); top-3000 da ham yo'q, lekin rasmiy/ish yozishmasida tez-tez. Hozir: en `malumot, maqul, taminlash` →
  yo'q; ru rejimida `ъ` bor (рус klaviaturasida), shuning uchun faqat `ъ`siz yozganlar yo'qotadi. CrossEval E2 (apostrofsiz) R1 81.0% — tutuqli
  so'zlar tushib qolganlar orasida — taklif: variantlarga bitta `ʼ` qo'shish: unli + {l m n s t z r q d b y v} oldida (birinchi 2 joy), MAX_FLIPS
  hisobiga kiradi (yoki SkeletonIndex dan foydalanish — u apostrofsiz skeletni allaqachon biladi); E2 va FPc qayta o'lchansin — foyda 2/5,
  murakkablik 2/5
- 2026-10-27 · **ochiq (2026-10-27: lug'atga tegadi — parallel lug'at agenti `uz_words`/`swap_uz` ni qayta quryapti; T3 dan keyin)** — **C3 [CrossLang/lug'at] chat so'zlari swap ro'yxatida yo'q (T3 bilan bir xil sabab)** — en rejimida `qalaysan, qalesan, qale,
  qalesiz, qayerdasan, kelyapsanmi, shoşma, aleykum` → yo'q (`uz_words`: qalaysan f=1); en lug'atida o'zbekcha so'zlar bor: `nima:209, nma:155,
  kop:372, zur:1413` — shuning uchun `nima`, `kop` → taklif yo'q — taklif: T3 bajarilgach `build_swap_words` qayta qurilsin; en lug'atidan `nima, nma`
  (subtitr qoldig'i) chiqarilsin — foyda 2/5, murakkablik 1/5
- 2026-10-27 · **ochiq (tester 1.8.0) — Suffixes bog'lovchiga qo'shimcha qo'shadi** — `Predictor`: `Men bugun bordim lekin` →
  `[lekinni, lekinga, lekini]` (bog'lovchi `lekin/ammo/biroq/çunki/balki` — o'zgarmas so'z, kelishik/egalik olmaydi); vergul maslahati
  (`, lekin`) o'rtada chiqqanda ham yon slotlar shu axlat bilan to'ladi. Taklif: `Suffixes`/`UzMorph` da o'zgarmas so'zlar (bog'lovchi,
  yuklama, ko'makchi: `lekin ammo biroq çunki balki va yoki ham hamda uçun bilan keyin`) qo'shimcha olmasin. **Bu agentda tuzatilmadi** —
  parallel lug'at agenti `UzMorph`/`Suffixes` ni o'zgartirmoqda; ular tugagach — foyda 2/5, murakkablik 1/5

**2026-10-28 · 2.0 F1 Tekşiriş — B (qo'lda) va C (haqiqiy sharhlar) baholash.** B: `tests/data/proof_uz.tsv` — 300 xatoli gap
(15 tur, `# @tur` sarlavhalari bilan: qo'shni tugma 30, tushish 30, qo'shaloq 15, o'rin 15, apostrofsiz/diakritikasiz 40, x↔h q↔k 22, eski alifbo
qoldig'i 10, qo'shimcha 25, yopishgan 20, ajralgan qo'shimcha 20, vergul 20, so'roq 10, defis 10, gomoglif 10, 2–3 xatoli 23; jami 316 xato) +
200 "qiyin to'g'ri" (ismlar 33, o'zlashmalar 27, qo'shma/juft 21, kam uchraydigan shakl 30, tutuqli 25, so'zlashuv 18, inglizcha 12, raqam 12,
to'liq eski alifbo 10, ko'p ma'noli 12; 705 token). C: `build/proof_c_review.tsv` 200 belgi qo'lda baholandi (6-ustun — izoh).

| | rasmiy `ProofEval B` | tuzatilgan o'lchov (vergul tegishi + muvozanatli bo'linma, pastda B1/B2) |
|---|---|---|
| dev | 111 qator, topish 88.4%, top-1 90.7%, top-3 93.5%; qiyin to'g'ri — **0 token** | 135 xatoli + 99 qiyin; topish 86.7%, top-1 94.4%, aniqlik 100%; qiyin 0/341 |
| test | 389 qator, topish **74.4%**, top-1 91.7%, top-3 93.1%; PUNCT aniqlik 4.2%; qiyin **0.57%** (4/705) | 165 + 101; topish 86.1%, top-1 89.9%, aniqlik 98.7%; qiyin 1.10% (4/364) |
| hammasi (500) | — | topish 86.4%, top-1 91.9%, aniqlik 99.3%; **gap to'liq tuzaldi (barcha fixes[0] → oltin) 242/300 = 80.7%** |

Mezon (test: topish ≥ 55%, aniqlik ≥ 75%, qiyin ≤ 2%) — rasmiy va tuzatilgan o'lchovda ham **bajarildi**. Tur kesimi (500, tuzatilgan): qo'shni
90% (top-1 96%), tushish 80% (83%), qo'shaloq 80%, o'rin 100%, apostrofsiz 95%, x↔h q↔k 95.5%, **qo'shimcha 48%** (top-1 75%), yopishgan 95%,
ajralgan 95%, vergul 100%, so'roq 90%, defis 90%, gomoglif 100%, **eski alifbo qoldig'i 0%** (dizayn bo'yicha). B gaplari xatodan tashqari toza,
shuning uchun "aniqlik" ~99% — haqiqiy aniqlik C da. **C (Cscore): 72.4% (142/196, mezon ≥ 70% ✔)**; belgi to'g'ri, lekin taklif noto'g'ri — 35,
yolg'on belgi — 19, noaniq — 4; aniqlash aniqligi (taklifdan qat'i nazar) 90.3%. Tur: TYPO 71.3% (102/143; aniqlash 94.4%), RESTORE 100% (18),
PUNCT 100% (8), JOIN 100% (3), **SPLIT 52.4%** (11/21), **MORPH 0%** (0/3, 2 noaniq).

- 2026-10-28 · **B1 [ProofEval] dev/test bo'linmasi buzuq — `line.hashCode() & 1` juftligi xato turiga bog'liq** — Java satr xeshining juftligi
  = belgi kodlari yig'indisining juftligi; `X\tX` qatorida `2·h(X) + 9` — **doim toq**, ya'ni 200 "qiyin to'g'ri" gapning hammasi test'ga
  (dev'da 0 token); xatoli qatorda juftlik oltin bilan farqqa bog'liq: vergul (`,` = 44, juft) — 20/20 test, yopishgan/ajralgan (bo'sh joy 32) —
  20/20 test, `x↔h q↔k` — 22/22 test, `-mi.` → `?` va defis — 10/10 dev, tushish — 29/1 dev — misol: rasmiy dev 111 / test 389 qator, test PUNCT
  aniqligi 4.2% — taklif: `int h = line.hashCode(); h ^= h >>> 16; test = (h & 1) == 1` (har tur ~50/50: vergul 10/10, qiyin 99/101, yopishgan
  6/14) — bo'linma o'zgargani DECISIONS ga (D-041 B) yozilsin; test qismi yangi bo'linmada bir marta — foyda 4/5, murakkablik 1/5
- 2026-10-28 · **B2 [ProofEval] vergul topilsa ham "topilmadi" deb sanaladi** — PUNCT masalasi `[" lekin"]` xato bo'lagi (`Bordim` → `Bordim,`)
  tugagan joydan boshlanadi, kesishma sharti `i.start < max(d[1], d[0]+1)` uni o'tkazib yuboradi — misol: 20/20 vergul qatorida masala bor va
  `fixes[0]` qo'llansa aynan oltin, lekin hisobot 0% topish, PUNCT aniqligi 46.7% (21/45) — taklif: `evalB` da `i.kind == PUNCT && i.start == d[1]`
  ham kesishma; qo'shni ikki xato bitta diff bo'lagiga qo'shilib top-1 yo'qolishi (`kop boldi` → `köp böldi`, `Kitob ni oqib`) uchun —
  gap darajasidagi o'lchov "barcha fixes[0] qo'llansa = oltin" qo'shilsin (tuzatilgan raqamlar yuqorida) — foyda 4/5, murakkablik 1/5
- 2026-10-28 · **M [MORPH] `KIND_ON[MORPH] = false` — o'chirilsin** (hozirgi `MORPH_LAST = 2` bilan) — dalil: B da 8 masala, hammasi haqiqiy xatoda,
  lekin to'g'ri `fixes[0]` faqat 3 (`Kitobimdq` ×2 → `Kitobimda`, `Darslarimizno` → `Darslarimizni`); 5 tasi so'z bo'lmagan taklif: `Birliq` →
  [Birli, Birlig, Birlim], `Döstlarimgq` → [Döstlarimgi], `Mehmonlarnu` → [Mehmonlaru, Mehmonlaryu], va SPLIT ni **to'sadi**: `Yaxşidam` →
  [Yaxşidan…] (o'chirilsa SPLIT `Yaxşi dam` ✔), `Bugunkun` → [Bugunkum…] (`Bugun kun` ✔). C da 5 belgi: 0 to'g'ri, `jalka` → jalbka, `hecham` →
  heçim (yolg'on), `ochirip` → oçirim (xato, taklif noto'g'ri). MORPH top-1 jami 3/11 = 27% (mezon 70%); o'chirilsa B topish 86.4 → 84.5%, gap
  darajasi 242 → 241/300 (−1), top-1 91.9 → 93.6% — yo'qotish sezilmaydi, foydalanuvchi axlat taklifni ko'rmaydi. Qayta yoqish sharti: nomzod
  lug'atda f > 0 yoki (`wellFormed` va tahrir faqat oxirgi kelishik qo'shimchasida: `-da -ga -ni -ning -dan`), SPLIT ikki f > 0 so'z + bigram
  bersa MORPH dan oldin; MorphFix generatori egalik zanjiridan keyingi kelishikni ham yaratsin (hozir `maktabimizds, bayramds, musobaqads,
  farzandlarimizgs, uyimizninh` — `MorphFix.candidates` bo'sh, `mehmonlarnu` da `mehmonlarni` yo'q) — B dev + C da ≥ 70% bo'lsa — foyda 3/5, murakkablik 1/5
- 2026-10-28 · **P [PUNCT] yoqiq qolsin** — B: 45/45 masala to'g'ri (vergul 20/20 `lekin/ammo/biroq/çunki`, so'roq 9/10 — `kelasizmi.`,
  `bormi.`, `körganmisiz.`, `mumkinmi.`…; defis 9/10 — `3-sinfda, 2025-yil, 21-asrning, 5-moddasiga, 12-sentyabr`; `4 qavatda` — `qavat`
  ro'yxatda yo'q, P3 qarori bo'yicha to'g'ri); C: 8/8 (`so'rasin, ammo`, `reklamadan, lekin`, `Zo'r, ammo`). Agentning 81.8% (n=22) dagi
  4 "yolg'on" — Leipzig'da tushib qolgan vergul; B/C da haqiqiy yolg'on PUNCT 0 — taklif: o'zgartirish yo'q — foyda —, murakkablik —
- 2026-10-28 · **T1 [TYPO tartibi] h→x va apostrofsiz tiklash DL-1 dan past** — C da noto'g'ri taklifli 33 TYPO ning ~15 tasi: `hato` → **hatto** ×4
  (kontekst: `hato ko'd kelyabdi`, `hato tarjima` — `xato` kerak), `bolmaydi` → **bilmaydi** ×4, `busa` → bosa ×2, `bolibdi` → qolibdi,
  `bolar` → bola (`böl-` kerak) — bu gaplarda eski alifboli so'z bor (`ko'rinishi`), `restorable` = false, RESTORE ishlamaydi va TYPO skelet
  tiklashini bilmaydi; B da `qilinsdi` → [qilindi, **qilinadi**], `keldm` → [keldi, **keldim**], `kutubxonga` → [kutubxona, **kutubxonaga**],
  `Hisobt` → [Hisob, **Hisobot**], `Telefonm` → [Telefon, **Telefonim**] (yozilgan harfni o'chiradigan nomzod qo'shadigandan ustun) — taklif:
  TYPO nomzodlarida (1) `SkeletonIndex` tiklashi (ö ğ ʼ ş ç qo'shish — 0 narx) birinchi, eski alifboli matnda ham; (2) 2.0 F3 `ErrorModel`
  (h↔x, q↔k, unli qo'shish) TYPO tartibiga ham qo'llansin; (3) teng chastotada yozilgan barcha harfni saqlaydigan (qo'shish) nomzod ustun —
  foyda 4/5, murakkablik 2/5
- 2026-10-28 · **T2 [TYPO qamrovi] to'g'ri shakl f < 10 bo'lsa tuzatilmaydi (`SpellLogic.MIN_FREQ = 10`)** — B tushish turi 80%: `röyxti`
  (röyxati f=4), `jadvli` (jadvali 5), `Bolalrim` (bolalarim 7), `tekşirvdan` (tekşiruvdan 5), `qabliga`, `Mutaxasislar`, `qaytisdi`, `körgni`
  — taklif: faqat Tekşiriş (foydalanuvchi o'zi bosgan) uchun yagona DL-1 nomzod f ≥ 3 va o'zagi (`UzMorph`) f ≥ 100 bo'lsa ruxsat; ProofEval A
  toza matnda yolg'on ≤ 1% sharti bilan o'lchansin — foyda 3/5, murakkablik 2/5
- 2026-10-28 · **T3 [TYPO yolg'on] texnik bo'lak va jargon** — C: `network_fwd_opp` → opp → **opa**, `prog uzb` → uzr, `9.3 k/metni` → meni,
  `13k/mett` → metr, `Tufta` → Tuta, `buglar` → bular, `telga` → elga, `bo'p` → köp — taklif: `SpellLogic.skip` — `_` yoki `/` ga yopishgan, raqam
  bilan bir bo'lakdagi tokenlar tekshirilmasin; ≤ 3 harfli lotin qisqartma (`uzb`, `prog`) o'tkazilsin — foyda 2/5, murakkablik 1/5
- 2026-10-28 · **S1 [SPLIT] C da aniqlik 52% — so'zlashuv `-vot-`, yozilishi qo'shma o'zlashma, jargon** — misol: `bervotti` → ber otti,
  `qaravotti` → qara otti, `yozotti` → yoz otti, `yoqotiladi` → yoq otiladi (T8 davomi), `videofayl` → video fayl (rasmiy imloda qo'shib
  yoziladi), `mediabaydan` → media baydan (nom), `alfabet` → alfa **Bet**, `karochi` → kar oçi, `Rostanam` → Rost anam; B qiyin: `Şohruxning`
  → Şoh ruxning — taklif: (a) o'ng bo'lak `ot`/`vot` + shaxs qo'shimchasi (`otti, otman, ossan, otsiz`) bo'lsa rad; (b) `video audio foto avto
  media radio tele mikro makro mini` dan keyin bo'linmasin; (c) bo'laklar faqat kichik harfli lug'at yozuvi (f > 0, `Bet` emas); (d) gap
  boshidagi bosh harfli so'z ham gap o'rtasidagi kabi (atoqli ot ehtimoli) — ikkala bo'lak f ≥ 100 bo'lmasa bo'linmasin — foyda 3/5, murakkablik 2/5
- 2026-10-28 · **U1 [UzMorph/SpellLogic] moslashuv buzilgan shakllar "to'g'ri" deb o'tadi** — `WProbe`: `yurakga, qişloqga, sizlarka, keçaki,
  ertalabgi, bogçada` — `wellFormed = true` yoki `spell.known = true`; morfologik bo'linish orqali real-word: `kata` (katta), `matta` (marta),
  `yetida` (yettida), `körgni`, `qilasab`, `olmoqçimam` — `known = true`, shuning uchun B qo'shimcha turi 48%, qo'shaloq 80% — taklif: UzMorph da
  `-ga/-ka/-qa` qoidasi (k bilan tugasa faqat `-ka`, q — faqat `-qa`, boshqa — faqat `-ga`; `toğga`, `bargga` ✓), `-gi/-ki` — lug'atdagi shakl
  bilan zid bo'lsa (`keçagi`, `ertalabki`) noto'g'ri; o'zak ≤ 3 harf va f < 20 bo'lsa zanjir "ma'lum" demasin — Suggester/Suffixes ham shu qoidadan
  foyda oladi — foyda 4/5, murakkablik 2/5
- 2026-10-28 · **O1 [eski alifbo qoldig'i] yangi alifboli gapdagi 1–2 eski so'z belgilanmaydi (B 0/10)** — misol: `…gaplaşdik, shu sababli…`,
  `o'qituvçi`, `sovg'alar`, ``to`liq``, `boʻldi`, `Gʻalaba`, `ish joyim`, `Kecha` — D-057 bo'yicha xato emas ("Aa" o'giradi), lekin bunday gapda
  `restorable = false` bo'lgani uchun RESTORE ham butun gapda o'chadi (T1 dagi `bolmaydi` → bilmaydi shundan) — taklif: matnda eski so'zlar
  lotin so'zlarning ≤ 20% bo'lsa — har eski so'zga bitta yangi tur (yoki MIXED) masala `shu` → `şu`; ≥ 20% — hozirgicha "Aa" ga qoldirish;
  RESTORE `restorable` tekshiruvi butun matn emas, gap bo'yicha — foyda 3/5, murakkablik 2/5
- 2026-10-28 · **R1 [RESTORE] ko'p ma'noli juftlarda kontekst yetmaydi (kam)** — B qiyin: `Biyaning toyi bor` → töyi, `Sahar turib namoz öqidi`
  → Şahar; ijobiy: `Ertaga toyga boramiz` → töyga ✔, `Sahar markazida` → Şahar ✔, `On daqiqadan` → Ön ✔ — taklif: hozircha o'zgartirmaslik;
  TextRestorer da `sahar ` + `turib/payti/vaqti` bigramlari bo'lsa o'zgarishsiz — foyda 1/5, murakkablik 1/5
- 2026-10-28 · **D1 [tests/data] `chat_uz_comma.txt` — 50 vergul tekshirildi, hammasi imlo qoidasiga mos** (undov/salom: `Salom,` `Uzr,`
  `Rahmat,`; murojaat: `Qalaysan, oğaynim`, `Salomatmisiz, domla`, `Tuğilgan kuning bilan, döstim`; kirish: `Inşaalloh,`, `Keç qolma, iltimos`;
  bog'lovchisiz qo'shma: `Yaxşi uxla, erta turamiz`, `Taksi çaqirdim, yöldaman`; ergash: `Xudo xohlasa,` `Bandalik ekan,`); tushib qolgan
  majburiy vergul topilmadi. **Imlo xatolari (vergul emas, ikkala faylda):** `sağindim` (108) → soğindim, `sağayib` (181) → soğayib,
  `qöngiroq` (112, 188, 190, 196) → qönğiroq, `Oğlingiz` (103) → Öğlingiz, `bağçadan` (99) → boğçadan — taklif: `chat_uz.txt`,
  `chat_uz_comma.txt` va `chat_uzc*.txt` da birga tuzatilsin (PredictEval asosiy raqamlari biroz o'zgaradi — TESTING'da qayta o'lchansin) —
  foyda 2/5, murakkablik 1/5

## Mahsulot g'oyalari (product-ideas)
<!-- product-ideas agenti shu yerga yozadi: sana, g'oya, raqobatchilar bilan solishtirish, foyda/murakkablik -->

**Kontekst (2026-10-26):** alifbo islohoti qonuni imzolandi (2026-10-21; Qonunchilik palatasi 07.07, Senat 10.09) — 28 harf +
1 tutuq belgisi (ʼ), `oʻ gʻ sh ch → ö ğ ş ç`, "ng" alohida harfbirikma emas; kuchga kirishi — rasmiy e'londan **6 oy** keyin
(taxminan 2027 aprel); Vazirlar Mahkamasi 2 oyda amalga oshirish rejasini tuzadi. Ya'ni yaqin oylarda millionlab odam yangi
alifboni o'rganadi — bizning eng katta imkoniyatimiz. Manbalar: [kun.uz](https://kun.uz/news/2026/07/07/ozbekistonda-alifbo-islohoti-boyicha-qonun-qabul-qilindi-4cf07b),
[spot.uz](https://www.spot.uz/oz/2026/09/10/uzbek-alphabet/), [talimxabarlari.uz](https://talimxabarlari.uz/81672/).
Belgilar: **★ NOYOB** — tekshirilgan raqobatchilarda (Gboard, SwiftKey, HeliBoard, FUTO, FlorisBoard, Yandex) yo'q yoki o'zbek tili uchun noyob.
Har g'oyada QAT'IY QOIDALAR: ruxsat yo'q, internet yo'q, tashqi kutubxona yo'q — boshqacha bo'lsa alohida yozilgan.

**Eng yaxshi 3 — 2.0 uchun tanlangan (2026-10-27, 2.0 rejasi; foyda/murakkablik nisbati bo'yicha):** (1) Aqlli tuzatish tartibi
va verguldan keyingi bashorat — o'zbekcha xato modeli (`q↔k`, qo'shaloq harf `kata` → `katta`, ru `е↔и`, `класный` → `классный`) va
`Assalomu alaykum, ` → [yaxşimisiz, qalaysiz…] (`ErrorModel` + `Predictor.context`, foyda 4 / murakkablik 2 — har kuni, hamma; F1 ham
foydalanadi) · (2) ★ "Aa" → **Tekşiriş** — butun maydon (yoki belgilangan) matnni oflayn imlo/morfologiya/apostrof/tinish bo'yicha
tekshirish, takliflar qatorida "‹ 2/5 · kitobimd**a** · › · ✕" navigatsiyasi, har tuzatish faqat foydalanuvchi bosganda (`Proofreader` +
`ProofSession`, 4 / 3 — **foydalanuvchi tasdiqlagan, D-057**; Gboard/Samsung/Grammarly'da — server yoki flagman AI, o'zbek tili yo'q) ·
(3) Surib yoziş — 1-bosqich (beta, standart o'chiq): kutubxonasiz shablon dekoder (SHARK2 uslubi), `ş` tugmasi **va** odatdagi `s→h` yo'li
bilan (`GestureDecoder`, 4 / 3 — "nega qaytib ketadi" №1; asosiy Swype patenti US7453439 muddati 2025-02-14 da tugagan). To'liq
spetsifikatsiya — fayl oxirida "2026-10-27 (2.0 rejasi)". 1.9.0 uchligi (`MorphFix`, `TapFilter`, `DiffMarks`) — ✅ 1.9.0.

**Eng yaxshi 3 — 1.9.0 uchun tanlangan (✅ 1.9.0; 2026-10-27, strategik chuqur tadqiqot 4-partiya):** (1) ★ Morfologik tuzatish —
lug'atda yo'q, lekin to'g'ri shakli o'zak + qo'shimcha bo'lgan so'zdagi opechatka: `kitobimdq` → `kitobimda`, `ketayotganmisn` →
`ketayotganmisan`, `yaxşiliq` → `yaxşilik` (`MorphFix`, foyda 4 / murakkablik 3 — eng katta o'lchangan bo'shliq: bunday xatolarning
top-3 i hozir ~0%) · (2) Oson yoziş — keksalar uçun: takroriy (sakrovchi) tegishni e'tiborsiz qoldirish, uzoq bosish vaqti (tizim
"Touch & hold delay" sozlamasiga ham bo'ysunadi), yuqori kontrastli mavzu, tugma ovozi va bitta "Keksalar uçun" tugmasi (`TapFilter`,
4 / 3) · (3) ★ Özgarişni körsatuvçi takliflar — tuzatish/tiklash taklifida o'zgargan harflar rang va chiziq bilan: `t·ö·ğ·ri`
(`DiffMarks`, 3 / 2 — o'quvchilar va yangi alifboni o'rganayotganlar uchun; TalkBack ham aytadi). To'liq spetsifikatsiya — fayl
oxirida "2026-10-27 (1.9.0 rejasi)"; strategik tahlil — quyida. 1.8.0 uchligi (`CrossLang`, `PunctHints`, `LearnedList`) — ✅ 1.8.0;
1.7.0 uchligi (`TextRestorer`, `SpaceSplit`, `WordAtCursor`) — ✅ 1.7.0; 1.6.0 uchligi (`Suffixes`, `LayoutSwap`, `EmojiSearch`) — ✅ 1.6.0;
1.5.0 uchligi (`SkeletonIndex`, `TouchDecoder`, `ContextRanker` — oxirgisi o'chiq, D-041) — ✅ 1.5.0; 1.4.0 uchligi (`NumberWords`,
`EmojiKeywords`, `KeySize`) — ✅ 1.4.0; avvalgi top-5 — ✅ 1.2.0.

**Kontekst yangilandi (2026-10-27):** qonun 2026-10-21 da imzolandi, **2027-04-22 da kuchga kiradi** (e'londan 6 oy), Vazirlar
Mahkamasi amalga oshirish dasturini 2 oyda (~2026-12 oxiri) tasdiqlaydi, darsliklar 2027 dan bosqichma-bosqich, 2031 gacha to'liq;
eski hujjatlar va pul belgilari amalda qoladi ([UzDaily](https://www.uzdaily.uz/en/uzbekistan-to-introduce-revised-latin-alphabet-in-april-2027/),
[Daryo](https://daryo.uz/en/2026/10/22/mirziyoyev-signs-law-revising-uzbekistans-latin-alphabet-with-textbook-rollout-from-2027/),
[uzbektype.uz](https://www.uzbektype.uz/en/blog/new-uzbek-alphabet-2026)). Senator Mamatkarimov: oʻ/gʻ uchun amalda **10 dan ortiq
apostrof varianti** ishlatiladi, qidiruv ularni turli so'z deb biladi ([Times of Central Asia](https://timesca.com/uzbekistan-latin-alphabet-changes-senate/)).
Rasmiy imlo/tinish qoidalari hujjati hali e'lon qilinmagan — klaviatura qoidalari (tutuq, defis) dastur chiqqach linguist bilan tasdiqlanadi.

**Strategik tahlil (2026-10-27, 1.9.0 — WebSearch/WebFetch; tasdiqlanmagani shunday yozilgan).**

*Yangi fakt — mahalliy raqobat:* yangi alifbo uchun boshqa ochiq klaviaturalar paydo bo'ldi. **Alifbo** (uktamov-sh, GitHub, GPL-3.0,
0★) — Android 8.0+, ş ç ö ğ alohida tugmalarda, ~60 000 o'zbek + ~48 000 rus so'zli lug'at, "eski→yangi" tugmasi, tebranish/ovoz/
balandlik/TalkBack, **0 ruxsat (ruxsat qo'shilsa yig'ish to'xtaydi)** — ya'ni bizning asosiy va'damiz endi yangi alifbo klaviaturalari
orasida yolg'iz emas ([GitHub](https://github.com/uktamov-sh/alifbo)); README: hech bir operatsion tizimda yangi alifbo joylashuvi yo'q.
**TezYechim "Yangi Alifbo 2026"** — faqat Windows: joylashuv + Word/Excel konvertor qo'shimchalari, oldindan ko'rish rejimi
([tezyechim.uz](https://tezyechim.uz/en)) — Windows qismimiz uchun raqib/namuna. **FUTO** — 2026-10-27 da "Uzbek (Latin, 2027)" so'rovi
ochildi, javob yo'q ([#2376](https://github.com/futo-org/android-keyboard/issues/2376)). Xulosa: farqimiz "maxfiylik"dan **til zakovati**
(sh→ş yozganda o'zi, morfologiya, apostrofsiz tiklash, ikki alifbo, CrossLang) + **tekshiriladigan** maxfiylik + qulaylikka siljishi kerak.

*A. Raqobatchilar xaritasi* ("—" — yo'q, "?" — tasdiqlanmadi):

| Klaviatura | Yangi alifbo (ş ç ö ğ) | O'zbekcha takliflar | Internet / ruxsat | Swipe | Ovoz | Qulaylik | Manba |
|---|---|---|---|---|---|---|---|
| Gboard | — | lotin/kirill ? ; morfologiyasiz | INTERNET bor; Writing Tools — Gemini Nano (flagman) | bor | bor | balandlik, uzoq bosish 100–700 ms | [Android Authority](https://www.androidauthority.com/gboard-writing-tools-upgrade-3668502/), [Computerworld](https://www.computerworld.com/article/3631590/gboard-android-google-enhancement.html) |
| SwiftKey | — | ro'yxatda | hisob → Microsoft/OneDrive (2026-05-31) | bor | bor | o'lcham | [Windows Central](https://www.windowscentral.com/tag/swiftkey) |
| Samsung Keyboard | — | ? | INTERNET; One UI 9 da yozish funksiyasi yangiligi topilmadi | bor | bor | **yuqori kontrastli klaviatura** (rasmiy) | [Samsung](https://www.samsung.com/us/accessibility/galaxy-mobile), [Droid Life](https://www.droid-life.com/2026/05/13/heres-every-new-change-in-samsungs-one-ui-9-update/) |
| iOS 26 | — | o'zbek joylashuvi (iOS 13 dan); bashorat ? | transformer avtotuzatish (iOS 17, XS+) | bor | bor | tizim | [9to5Mac](https://9to5mac.com/2023/06/05/ios-17-iphone-autocorrect/) |
| Yandex | — | lotin + kirill (2019); YandexGPT tuzatish | server | bor (neyroswipe −30% xato) | bor | ? | [Rozetked](https://rozetked.me/news/34009-neyroseti-v-yandeks-klaviature-pomogut-ispravit-i-uluchshit-tekst) |
| Ziipin | ? | bashorat (4.6★, ~8 000 sharh) | ? | ? | ? | mavzular, stikerlar | Play (WebFetch o'qimaydi) |
| FUTO | — (so'rov #2376) | ? | oflayn, pullik | bor (ML, alfa) | **oflayn** | ? | [FUTO docs](https://docs.keyboard.futo.org/improvements/swipe-nightly-march-2026) |
| HeliBoard | — | AOSP lug'atlari | **0 internet** | yopiq kutubxona bilan | — | ishonch slayderi, D-pad, bufer | [F-Droid](https://f-droid.org/en/packages/helium314.keyboard) |
| Typewise | — | ? | Offline versiya $24.99 | ? | — | olti burchakli | [Typewise](https://www.typewise.app/blog/privacy-typewise-keyboard-secure) |
| Fleksy | — | SDK, 82 til (o'zbek ?) | "qurilmada" (kompaniya da'vosi) | ? | ? | ? | [Fleksy](https://fleksy.com/blog/safeguarding-keystrokes-with-fleksy) |
| Alifbo (GitHub) | bor (tugmalar) | 60k so'z, "eski→yangi" | **0 ruxsat** | — | — | tebranish, **ovoz**, balandlik, TalkBack | [GitHub](https://github.com/uktamov-sh/alifbo) |
| **Yangi Alifbo (biz)** | **bor + sh→ş avtomatik + tutuq ʼ** | 124k + morfologiya, tiklash, CrossLang, LayoutSwap, imlo tekshiruvi, Ўзбекча | **0 ruxsat, shifrlangan, LearnedList** | — | — (D-043) | S–XL, TalkBack, bir qo'l; **kontrast/uzoq bosish/ovoz yo'q** | — |

*B. Foydalanuvchi nega bizga o'tadi / nega qaytib ketadi:*

| # | O'tadi | Qaytib ketadi | Bo'shliqni yopish |
|---|---|---|---|
| 1 | 2027-04-22 dan rasmiy alifbo — ş ç ö ğ bitta tugmada **va** odatdagi `sh/o'` yozuvi o'zi almashadi (maktab, davlat idorasi) | **Swipe yo'q** (Gboard/SwiftKey/Yandex odatlanganlar) | o'z SHARK2 — **2.0 F2 1-bosqich (beta, murakkablik 3)**; to'liq (davomiy ko'rinish, shaxsiy moslash) — 2.1+ |
| 2 | Maxfiylik: 0 ruxsat telefon sozlamasida ko'rinadi (Citizen Lab 2024, Mozilla 2023 — do'kon yorliqlarining ~80% i noto'g'ri) | **Ovozli yozish yo'q** (keksalar ko'p ishlatadi) | D-043 — alohida ilova (foydalanuvchi qarori) |
| 3 | O'zbekcha aqlli takliflar: apostrofsiz tiklash, qo'shimchalar, boshqa til rejimida o'zbekcha | **Tuzatish ba'zan "ko'r"**: lug'atda yo'q shakl xatosi (opechatkaning 21%) umuman tuzatilmaydi (T6); tayyor matnni tekshirib bo'lmaydi | ✅ 1.9.0 F1 `MorphFix`; **2.0 F1 Tekşiriş** (butun matn), **2.0 F3** xato modeli |
| 4 | Ikki alifbo: Ўзбекча klaviatura, "Aa" ikki yo'nalishda (kirill qarindoshlar, eski portallar) | **Keksalar uchun noqulay**: tasodifiy uzoq bosish (350 ms qat'iy, tizim sozlamasi e'tiborsiz), sakrovchi tegish, kontrast, ovoz yo'q | **1.9.0 F2 Oson yoziş** |
| 5 | Eski telefon: yengil, reklamasiz, tez | Telefon almashtirsa eslab qolinganlar yo'qoladi; bufer/stiker/GIF yo'q | shifrlangan eksport (qaror); bufer/GIF — rad (D-022, D-001) |

*Qaysi bo'shliq eng ko'p foydalanuvchini ushlab qoladi:* har bosishdagi sifat — hamma, har kuni (F1); islohot auditoriyasining eng
zaif ikki guruhi — keksalar (F2) va o'quvchilar/o'rganuvchilar (F3). Swipe — eng katta yagona bo'shliq, lekin 1.9.0 chegarasidan
(murakkablik ≤ 3) tashqarida: 2.0 uchun alohida reja (~1500–2500 qator, IBM patenti muddatini yuridik tekshirish).

*C. Qulaylik — qayerda orqadamiz* (1.9.0 F2 shu jadvalni yopadi):

| Imkoniyat | Gboard | Samsung | iOS | Alifbo | Biz (hozir) |
|---|---|---|---|---|---|
| Yuqori kontrast | ? | bor | tizim | ? | — → F2 |
| Uzoq bosish vaqti | 100–700 ms | ? | tizim | ? | 350 ms qat'iy, tizim "Touch & hold delay" e'tiborsiz → F2 |
| Takroriy tegishni e'tiborsiz qoldirish | — (Android/Samsung tizim sozlamasi bor) | tizim | tizim "Ignore Repeat" | ? | — → F2 |
| Tugma ovozi | bor | bor | bor | bor | — → F2 |
| Tebranish | bor | bor | bor | bor | bor |
| Katta tugmalar / TalkBack | bor / bor | bor / bor | — / VoiceOver | bor / bor | S–XL / bor |
| Takliflar shrifti katta rejimda | ? | ? | ? | ? | 17dp qat'iy → keyingi navbat |

Manbalar: tizim sozlamalari "Touch & hold delay", "Ignore repeated touches" ([SRA Lab](https://www.sralab.org/sites/default/files/downloads/2021-01/android_adaptation_education.pdf),
[Samsung](https://www.samsung.com/ca/business/sustainability/accessibility/mobility/), [CSU ATRC](https://www.chhs.colostate.edu/atrc/wp-content/uploads/sites/25/2026/02/Interaction-Android.pdf),
[AbilityNet](https://abilitynet.org.uk/news-blogs/how-changing-settings-your-ipad-and-iphone-can-help-people-tremors)).

*D. Ommaviy foyda — islohot:* qonun 2027-04-22 dan; 1-sinf darsliklari 2027 dan, to'liq 2031 gacha ([talimxabarlari.uz](https://talimxabarlari.uz/81672/));
texnik joriy etish 6 yo'nalishda — yagona texnik standart, ma'lumotlar bazasida `o g sh ch → ö ğ ş ç`, hujjat aylanishi, qidiruv
([spot.uz](https://www.spot.uz/oz/2026/09/10/alphabet-technical-solution/)); Maktabgacha va maktab ta'limi vazirligi: "klaviaturalar, shriftlar,
qidiruv tizimlari yangi harflarni to'g'ri qo'llashi kerak", eski va yangi imlo bir necha yil parallel ([infoedu.uz](https://infoedu.uz/yangi-alifbo-qonuni-ijrosi-yigilish)).
Dastur (2 oy) hali tasdiqlanmagan; tutuq kod nuqtasi rasmiy hujjatda yo'q. Saboq — Qozog'iston: 2017 dagi apostrofli lotin alifbosi
"apostrof falokati" deb tanqid qilindi (yozish sekin, URL/login'da apostrof ishlamaydi) va qayta ko'rildi ([Eurasianet](https://eurasianet.org/kazakhstan-new-latin-alphabet-criticized-as-apostrophe-catastrophe)) —
bitta tugmali harflar + odatdagi yozuvni almashtirish (bizning yo'l) to'g'ri; o'tish davri uzun — eski yozuvdan tiklash (D-039, D-048) yillar davomida kerak.

*E. Xavfsizlik — ko'rinadigan ustunlik:* Citizen Lab 2024 — 9 sotuvchidan 8 tasining bulutli klaviaturasida tugmalar tarmoqda ochilardi
(~1 mlrd) ([Citizen Lab](https://citizenlab.ca/2024/04/vulnerabilities-across-keyboard-apps-reveal-keystrokes-to-network-eavesdroppers/));
Mozilla 2023 — Play "Data safety" yorliqlarining ~80% i noto'g'ri yoki chalg'ituvchi, Google ularni tekshirmaydi
([Mozilla](https://www.mozillafoundation.org/blog/mozilla-study-data-privacy-labels-for-most-top-apps-in-google-play-store-are-false-or-misleading/)) —
ya'ni **da'vo emas, tekshiruv** qadrlanadi. Tekshirish vositalari: F-Droid "Reproducibility Status" (2025 dan har ilova sahifasida,
[F-Droid](https://f-droid.org/eu/2025/05/21/making-reproducible-builds-visible.html)), Exodus Privacy hisobotlari (trekerlar + ruxsatlar,
statik tahlil, [Exodus](https://Exodus-privacy.eu.org/en/page/what/)). Bizda bor: 0 ruxsat (`build-apk.sh` tekshiradi), sozlashdagi haqiqiy
holat, LearnedList (1.8.0). Qolgani — ochiq kod + qayta yig'iladigan reliz + SHA-256 — **foydalanuvchi qarori** (quyida).

- 2026-10-26 · **[TOP-1] ★ NOYOB · Yangi alifbo o'rgatuvchi maslahatlar** ✅ bajarildi (2026-10-26, mashq ekranisiz — D-031) — almashtirish bo'lganda dastlabki ~20 marta takliflar qatorida qisqa izoh: `sh → ş · ⌫ — bekor`; sozlashda 1 ekranlik "Yangi alifbo" jadvali va mashq maydoni (oʻ→ö, maʼno — tutuq) — foyda 4/5, murakkablik 1/5 — kim uchun: islohotdan keyin yangi alifboni o'rganayotgan har kim, keksalar; qonun ~2027 aprelda kuchga kiradi — raqobatchi: Gboard/SwiftKey/Yandex: yo'q (yangi alifbo umuman yo'q) — qoidalar: faqat ko'rsatilgan maslahatlar soni (bitta int, SharedPreferences) saqlanadi, matn emas — fayllar: `CandidateView`, `AlifboIME`, `SetupActivity`, `Settings` — APK: +0
- 2026-10-26 · **[TOP-2] Telefon/raqam maydonlari uchun raqam paneli** ✅ bajarildi (2026-10-26) — `TYPE_CLASS_PHONE/NUMBER/DATETIME` maydonida katta 3×4 raqam paneli (+ * # , . −), harfli klaviatura emas; misol: Click/Payme'da karta yoki +998 raqam — foyda 4/5, murakkablik 1/5 — kim uchun: hamma (to'lov ilovalari, SMS kodlar), ayniqsa keksalar va kichik ekranlar — raqobatchi: Gboard: bor, SwiftKey: bor, HeliBoard: bor; bizda yo'q (`Layouts` da phone/numpad sahifasi yo'q) — qoidalar: mos — fayllar: `Layouts`, `Fields`, `AlifboIME` — APK: +0
- 2026-10-26 · **[TOP-3] ★ NOYOB · Aralash alifboli so'zni aniqlash** ✅ bajarildi (2026-10-26) — kirill so'z ichida lotin harfi (yoki aksincha) bo'lsa (`Тoшкент`, `Salоm` — ko'zga bir xil, lekin qidiruvda topilmaydi) bo'sh joyda tuzatilgan shakl taklif qilinadi (faqat taklif, D-013) — foyda 3/5, murakkablik 1/5 — kim uchun: uz/ru/en orasida tez-tez almashtiradiganlar, rasmiy matn yozuvchilar (gomoglif xatosi Excel/qidiruvni buzadi) — raqobatchi: Gboard/SwiftKey/HeliBoard: yo'q (topilmadi) — qoidalar: mos, `Predictor.WINDOW` ichida — fayllar: yangi sof funksiya (`Transliterator` yonida) + test, `Predictor` — APK: +0
- 2026-10-26 · **⌫ dan chapga surish — so'zma-so'z o'chirish** ✅ bajarildi (2026-10-26) — ⌫ ni bosib chapga sursa har ~1 so'z belgilanadi, qo'yib yuborganda o'chadi; o'ngga qaytsa — bekor — foyda 3/5, murakkablik 1/5 — kim uchun: tez yozuvchilar (Telegram) — raqobatchi: SwiftKey: bor (beta 7.9.6.7 "swipe-to-delete"), Gboard: bor, HeliBoard: bor — qoidalar: mos (`setSelection` + `commitText("")`, bufer yo'q) — fayllar: `KeyboardView`, `AlifboIME` — APK: +0
- 2026-10-26 · **★ NOYOB · Tutuq belgisi ʼ (U+02BC) avtomatik** ✅ bajarildi (2026-10-26, `TypingLogic` qatlamida — D-030) — o'zbek lotinda `o'/g'` dan boshqa joydagi apostrof (`ma'no`, `she'r`, `san'at`) rasmiy `ʼ` bo'lib tushadi; "Aa" konvertor ham `ma'no → maʼno` qiladi; sozlamada o'chirish — foyda 4/5, murakkablik 2/5 — kim uchun: rasmiy xat, davlat tizimlari (yagona texnik standart kutilmoqda — qonun "1 tutuq belgisi") — raqobatchi: hech kimda yo'q (oddiy `'` chiqadi) — qoidalar: mos; **D-011:** `Engine` o'zgarsa Windows `engine.c` ham birga o'zgaradi — yoki `TypingLogic` qatlamida qilish; standart rasmiy imlo qoidalari chiqqach tasdiqlash kerak — fayllar: `Engine`/`TypingLogic`, `Transliterator`, testlar — APK: +0
- 2026-10-26 · **★ NOYOB · Teskari konvertor: yangi lotin → eski lotin / kirill** ✅ bajarildi (2026-10-26, D-030) — "Aa" uzoq bosilsa tanlov: `Ўзбекча` yoki `eski lotin (oʻ gʻ — U+02BB bilan)`; misol: buvisiga kirillda yuborish yoki hali eski alifbodagi davlat portaliga ariza (o'tish davri) — foyda 4/5, murakkablik 2/5 (eski lotin — 1, kirill — 3: ц/е/ё/ю/я istisnolari) — kim uchun: o'tish davrida ikki alifboda ishlaydiganlar, keksa qarindoshlar bilan yozishuvchilar — asos: UzTransliterator (MIT, https://github.com/elmurod1202/UzTransliterator; arXiv 2205.09578) qoidalari va istisnolari bilan solishtirish, kod ko'chirilmaydi — **D-027 bilan farqi:** u yerda lotin→kirill faqat lug'at qurishda rad etilgan (noaniqlik lug'atga xato so'z kiritadi); bu — foydalanuvchi bosgandagi ko'rinadigan konvertatsiya, ⌫ bilan bekor qilinadi — raqobatchi: Gboard/SwiftKey: yo'q; Yandex: kirill/lotin joylashuvi bor, konvertor yo'q — qoidalar: D-023 bilan bir xil o'qish istisnosi — fayllar: `Transliterator`, `AlifboIME`, `ConvertTest` — APK: +0
- 2026-10-26 · **Tugma balandligi (S/M/L/XL) va qalin shrift** → **1.4.0 rejasi F3** (yangi dalil: Samsung One UI 8.5 o'lcham tugmasini asboblar panelidan olib tashladi — sozlamalar ichida qoldi, [SamMobile](https://www.sammobile.com/news/you-can-still-resize-samsung-keyboard-one-ui-8-5-just-not-as-quickly/)) — sozlamada klaviatura balandligi 85–130%; "katta" rejimda harflar qalin, burchak belgilari yashirin — foyda 4/5, murakkablik 2/5 — kim uchun: keksalar, ko'rishi past, katta barmoqlilar; tadqiqot: Nicolau & Jorge (ASSETS 2012) — 67–89 yoshlilarda kattaroq tugmali qurilmada xato 26.0% → 16.6% (https://dl.acm.org/doi/10.1145/2384916.2384939) — raqobatchi: Gboard: bor (balandlik), SwiftKey: bor (o'lcham) — qoidalar: mos — fayllar: `KeyboardView`, `Settings`, `SetupActivity`, `EmojiView` (D-019 balandlik) — APK: +0
- 2026-10-26 · **Matn kengaytgich + tayyor rasmiy iboralar** — foydalanuvchi qisqartma beradi (`hrm` → `Hurmatli`, `aa` → `Assalomu alaykum`), yozganda yon taklif sifatida chiqadi; + o'rnatilgan "rasmiy xat" iboralari (APK ichida, saqlanmaydi): `Sizga şuni ma'lum qilamanki…`, `Hurmat bilan,` — foyda 4/5, murakkablik 2/5 — kim uchun: rasmiy xat, ish yozishmalari, keksalar — raqobatchi: Gboard: bor (shaxsiy lug'atda qisqartma), SwiftKey: bor (clipboard pin orqali), HeliBoard: bor — qoidalar: **yangi saqlash turi** (foydalanuvchi o'zi kiritgan qisqartma) — QAT'IY QOIDA 4 dagi ro'yxatga kirmaydi → DECISIONS yozuvi + `SecureFile`/`KeystoreCodec` bilan shifrlash, Keystore yo'q bo'lsa saqlanmaydi; privacy-guard tekshiruvi — fayllar: yangi `Shortcuts`, `Predictor`, `SetupActivity` — APK: +2 KB
- 2026-10-26 · **★ NOYOB · Summa so'z bilan (uz/ru)** → **1.4.0 rejasi F1** (uz/uzc/ru/en; o'zbekcha onlayn vosita ham topilmadi — faqat ruscha "сумма прописью" xizmatlari, masalan [tochka.com](https://tochka.com/accounting/services/summa-propisyu-online/)) — raqam yozilgach takliflarda: `1250000` → `bir million ikki yuz ellik ming`; ru: `один миллион двести пятьдесят тысяч`; `so'm/tiyin` bilan variant — foyda 3/5, murakkablik 2/5 — kim uchun: buxgalter, ishonchnoma/tilxat/to'lov topshiriqnomasi yozuvchilar (summa so'z bilan majburiy), talabalar — raqobatchi: Gboard/SwiftKey/HeliBoard: yo'q — qoidalar: mos, sof funksiya + test — fayllar: yangi `NumberWords`, `Predictor`, testlar — APK: +3 KB
- 2026-10-26 · **★ NOYOB · O'zbekcha emoji qidiruvi** → **1.4.0 rejasi F2** (birinchi qism — takliflar qatorida emoji; panel ichidagi qidiruv — keyingi navbat; CLDR `uz.xml` qayta tekshirildi: ~1000 izohli emoji, apostroflar aralash ʻ/‘/' — generator birxillashtiradi) — `yurak` yozilsa yon taklifda ❤️; emoji panelida qidiruv maydoni (`kulgi` → 😂) — foyda 3/5, murakkablik 2/5 — kim uchun: Telegram foydalanuvchilari, yoshlar — asos: Unicode CLDR `annotations/uz.xml` (Unicode License v3 — erkin, atributsiya bilan; ~1000+ yozuv, eski lotinda — generatorda yangi alifboga o'giriladi), https://github.com/unicode-org/cldr/blob/main/common/annotations/uz.xml; ru/en — CLDR `ru.xml`/`en.xml` — raqobatchi: Gboard: emoji qidiruv bor (o'zbekcha kalit so'zlar — tekshirilmadi), SwiftKey: bor (beta 7.9.6.7); yangi alifboda hech kimda yo'q — qoidalar: mos — fayllar: `tools/build_emoji.py`, `EmojiData`, `EmojiView`, `Predictor` — APK: +60–100 KB (har til)
- 2026-10-26 · **★ NOYOB · Tinish belgisi maslahati (rasmiy imlo)** ✅ bajarildi (1.8.0 F2 `PunctHints`: vergul, `-mi` → `?`, defis qisqa jadval bilan) — `lekin/ammo/biroq/çunki/ya'ni` oldida vergul yo'q bo'lsa yon taklif `, lekin`; `kerakmas` → `kerak emas`, `-mi` so'roq oxirida `?`; faqat taklif — foyda 3/5, murakkablik 2/5 — kim uchun: rasmiy xat, maktab o'quvchilari — asos: o'zbek tili punktuatsiya qoidalari (kichik qo'lda tuzilgan qoidalar ro'yxati; ochiq o'zbekcha punktuatsiya korpusi topilmadi) — raqobatchi: Gboard: proofread bor, lekin Gemini Nano (faqat flagman telefonlar, o'zbek tili yo'q — https://www.androidauthority.com/gboard-writing-tools-upgrade-3668502/); SwiftKey/HeliBoard: yo'q — qoidalar: mos (oflayn qoidalar, AI server emas) — fayllar: yangi `PunctHints` + test, `Predictor` — APK: +2 KB — **2026-10-27 qayta tekshiruv:** o'zbekcha avtomatik punktuatsiya ishlari hamon topilmadi; Xabibullayeva (JUSR, 2026-06) — messenjerlar o'zbek tinish belgilarini soddalashtiryapti (motivatsiya kuchaydi); 1.7.0 ga kirmadi — `Predictor` da F2 bilan to'qnashadi, keyingi partiya — **→ 1.8.0 rejasi F2** (yangi dalil: Görmez, Arslan, Elyakan, ACM TALLIP 2025 — turkcha punktuatsiyada neyron modellar ham **vergulda eng zaif** (umumiy F 90.10%, [avesis](https://avesis.cumhuriyet.edu.tr/yayin/ace45a0c-271e-4025-b3fa-0a70bed29c6f/developing-deep-learning-models-for-turkish-automatic-punctuation-restoration-using-a-novel-dataset)) → umumiy vergul bashorati emas, faqat yuqori aniqlikdagi leksik tetiklar: bog'lovchi oldidan vergul, raqam + `yil/sinf/oy` defisi, `-mi` → `?` (o'lchov bilan); HeliBoard 4.0 dagi "customizable punctuation suggestions" — faqat belgi ro'yxati, grammatika emas ([GitHub](https://github.com/HeliBorg/HeliBoard/releases)); Yandex — YandexGPT server orqali ([Habr](https://habr.com/ru/articles/826574)); endi `Predictor` ga tegmaydi — `AlifboIME` dagi alohida taklif yo'li, murakkablik 2)
- 2026-10-26 · **★ NOYOB · Qo'shimcha (affiks) takliflari** → **1.6.0 rejasi F1** (kengaytirildi: lug'atdan tashqari to'g'ri shaklga yolg'on tuzatish ham to'xtatiladi; `UzMorph` tayyor — murakkablik 2; UI — oddiy to'liq shakllar, `+ni` chiplari emas) — so'z tugagach yoki o'zak yozilganda yon joyda keng tarqalgan qo'shimchalar: `kitob` → `+ni · +lar · +imiz`; lug'atda yo'q, lekin to'g'ri shakl (`Toşkentdagilarga`) tuzatilmaydi — foyda 4/5, murakkablik 3/5 — kim uchun: barcha o'zbek foydalanuvchilar (uz n-gram siyrak — linguist 2026-10-24) — asos: UzMorphAnalyser qo'shimcha jadvallari (MIT, https://github.com/UlugbekSalaev/UzMorphAnalyser, arXiv 2405.14179 — 91% aniqlik), Silfverberg va b. 2012 (fin/turk, morf zanjiri), Tantuğ 2010 (turk, +33%), Google: Kabel va b. 2022 (arXiv 2201.06469) — **D-010 bilan farqi:** D-010 n-gramni o'zak+qo'shimcha modeliga almashtirishni rad etgan; bu — n-gram o'zgarmaydi, faqat qo'shimcha UI qatlami; yangi dalil — 2024 da MIT litsenziyali tayyor qo'shimcha jadvallari paydo bo'ldi (morfologik tahlilchi o'zimiz yozmaymiz, faqat ~200 qo'shimcha + unli uyg'unligi qoidalari) — raqobatchi: Gboard/SwiftKey: yo'q (to'liq shakl lug'ati); FUTO/HeliBoard: yo'q — qoidalar: mos — fayllar: yangi `Suffixes` + test, `Predictor`, `CandidateView`, `Corrector` (lug'atdan tashqari to'g'ri shakl) — APK: +10–20 KB
- 2026-10-26 · **Shaxsiy tegish modeli (barmoq siljishini moslash)** → **1.5.0 rejasi F2** (birinchi qism: til modeli bilan ko'rinmas chegara + faqat xotiradagi sessiya siljishi; diskka saqlash — keyingi navbat, alohida DECISIONS bilan) — har tugma uchun foydalanuvchi bosgan nuqtalarining o'rtacha siljishi (dx, dy) o'rganiladi (⌫ qilinmagan bosishlar); tugma chegarasi va `Corrector` qo'shnilik bahosi shunga moslanadi — foyda 3/5, murakkablik 3/5 — kim uchun: kichik ekranli eski telefonlar, bir qo'lda yozuvchilar, keksalar — asos: Sivek & Riley 2022 "Spatial model personalization in Gboard" (https://arxiv.org/abs/2209.11311 — kichik, lekin statistik ahamiyatli yaxshilanish), Weir va b. UIST 2012 (~200 bosish yetarli; https://www.dcs.gla.ac.uk/~rod/publications/WeiRogMur12.pdf) — raqobatchi: Gboard: bor; SwiftKey: noma'lum; ochiq kodlilarda: yo'q — qoidalar: **yangi saqlash turi** (≈35 tugma × 2 o'rtacha son, matn/tartib yo'q) → DECISIONS yozuvi, faqat yig'indi (ketma-ketlik saqlanmaydi), parol maydonida o'rganilmaydi, shifrlangan — fayllar: `KeyboardView`, yangi `TouchModel` (Android'siz) + test, `Corrector` — APK: +0
- 2026-10-26 · **Swipe (gesture) yozish — o'z SHARK2 implementatsiyamiz** → **2.0 rejasi F2 (1-bosqich, beta, murakkablik 3)** (2026-10-27 yangi dalil: asosiy Swype patenti US7453439 — "Expired - Fee Related", muddati 2025-02-14 ([Google Patents](https://patents.google.com/patent/US7453439)); HeliBoard ochiq swipe kutubxonasi hali chiqmagan, ko'ngillilardan ma'lumot 2026-11-30 gacha yig'iladi ([NLnet](https://nlnet.nl/project/GestureTyping/), [wiki](https://github.com/HeliBorg/HeliBoard/wiki/Tutorial:-How-to-Contribute-Gesture-Data)); FUTO Swipe — neyron, faqat ingliz QWERTY, MIT litsenziyali 1M+ swipe korpusi ([arXiv 2606.25247](https://arxiv.org/abs/2606.25247)) — biz uchun en baholash ma'lumoti; Gesture2Text 2024 — shablon dekoder shovqinli izda neyrondan zaif ([arXiv 2410.18099](https://arxiv.org/abs/2410.18099v1)) → beta, standart o'chiq) (2026-10-27 strategik tahlil: "nega qaytib ketadi" ro'yxatida 1-o'rin; Yandex neyroswipe −30% xato, FUTO ML swipe (ingliz) — raqobatchilar shu yerga sarmoya qilmoqda; 1.9.0 chegarasidan tashqarida → **2.0 uchun alohida reja**, avval yuridik tekshiruv va `GestureEval` simulyatori) — barmoqni harflar ustidan sudrab so'z yozish; shakl + joylashuv kanali, n-gram bilan qayta tartiblash, har til uchun top ~20k so'z shabloni ishga tushganda hisoblanadi — foyda 4/5, murakkablik 5/5 — kim uchun: tez yozuvchilar; keksalar ham (Lin va b. ASSETS 2018: 65–81 yoshlilarda gesture tegishdan tezroq, so'z xatosi 6.79% vs 9.32%) — asos: Kristensson & Zhai UIST 2004 (https://pokristensson.com/pubs/KristenssonUIST2004.pdf); IBM patenti US7453439 (2004) muddati o'tganini **yuridik tekshirish kerak** — raqobatchi: Gboard/SwiftKey: bor; HeliBoard: faqat yopiq `libjni_latinimegoogle.so` bilan (ochiq muqobili NLnet grant bilan hali tayyor emas, https://nlnet.nl/project/GestureTyping/); FlorisBoard: faqat ingliz; FUTO: alfa — **o'zbek yangi alifbosida ochiq, kutubxonasiz swipe — noyob** — qoidalar: mos (kutubxona yo'q — o'zimiz yozamiz; narxi: ~1500–2500 qator Java, eski telefonda tezlik xavfi, avtomatik test qiyin) — fayllar: `KeyboardView`, yangi `GestureDecoder` + test, `Predictor` — APK: +0 (shablonlar runtime)
- 2026-10-26 · **Noto'g'ri tilda yozilgan so'z (`ghbdtn` → `привет`)** → **1.6.0 rejasi F2** (qayta baholandi: foyda 3 → **4** — D-042 da 🌐 olib tashlandi, til almashtirish kamroq ko'rinadi; murakkablik 3 → **2** — boshqa til uchun 64-bit xesh to'plami, `PackStore` kerak emas; mobil raqobatchilarda hali topilmadi) — so'z joriy lug'atda yo'q, lekin xuddi shu tugmalar boshqa yoqilgan til joylashuvida tez-tez so'z bo'lsa — yon taklif (va 🌐 ni o'sha tilga o'tkazish) — foyda 3/5, murakkablik 3/5 — kim uchun: uz/ru/en aralash yozuvchilar — raqobatchi: Gboard/SwiftKey: yo'q (ko'p tilli rejimda qisman); Punto Switcher (faqat kompyuter) — qoidalar: mos; D-026 (bir paket xotirada) sababli boshqa tillar uchun top-5k so'zli kichik xesh to'plami (~40 KB) — fayllar: `Lang`, `Predictor`, `tools/` generator — APK: +120 KB
- 2026-10-26 · **★ NOYOB · Sinonim taklifi (UzWordNet)** — so'zni bosib turish / asboblar panelidagi tugma: kursordan oldingi so'z uchun 3–5 sinonim (`chiroyli` → `go'zal, ko'rkam`) — foyda 2/5, murakkablik 2/5 — kim uchun: rasmiy xat, talaba, jurnalist — asos: UzWordNet (GWC 2021, 28 140 sinset, 75.98% aniqlik, OMW mos ochiq litsenziya — aniq litsenziyani **tekshirish kerak**; https://aclanthology.org/2021.gwc-1.2) va UzWordNet-GoldCore 2026 (11 178 yozuv, litsenziya ko'rsatilmagan; https://data.mendeley.com/datasets/v7m7v3jdn5/1) — raqobatchi: Gboard/SwiftKey: yo'q — qoidalar: mos; past aniqlik → faqat GoldCore yoki qo'lda tekshirilgan qism — fayllar: yangi `Synonyms`, assets, `CandidateView` — APK: +0.3–0.8 MB
- 2026-10-26 · **★ NOYOB · Maqol va ibora to'ldirish** — `Ish ishtaha` → `oçar` kabi mashhur maqollar n-gramga yuqori og'irlik bilan — foyda 2/5, murakkablik 2/5 — kim uchun: tabriknoma, nutq yozuvchilar — asos: ochiq litsenziyali o'zbek maqollar dataseti **topilmadi** (2026-10-26); maqollar folklor (jamoat mulki), lekin to'plamlar mualliflik huquqida — qo'lda 200–300 ta tuzish (`seed_phrases.txt` kabi) — raqobatchi: hech kimda yo'q — qoidalar: mos — fayllar: `tools/` seed, `uz_ngrams.txt` — APK: +10 KB
- 2026-10-26 · Teri rangi tanlash (emoji bosib turilganda) — foyda 2/5, murakkablik 3/5 — D-017 da keyinga qoldirilgan; raqobatchi: Gboard/SwiftKey/HeliBoard: bor — APK: emoji.txt ~+30 KB (modifikatorlar runtime qo'shilsa +0)
- 2026-10-27 · **[1.7.0 F1] ★ NOYOB · Butun matnni tiklash ("Aa" + gap konteksti)** ✅ bajarildi (1.7.0, D-048; to'g'ri shakli korpusda bor so'zlar 96.0%, yolg'on 0.37%) — "Aa" bosilganda apostrofsiz/belgisiz so'zlar ham to'g'rilanadi: `ozbekiston togri yol` → `Özbekiston töğri yöl`, `xayotimda` → `hayotimda`; Ўзбекча faol bo'lsa `кандай ахвол` → `қандай аҳвол` (keyin lotinga); har so'zga 1–3 skelet varianti, Viterbi (stupid backoff bigram, chap **va** o'ng kontekst) — foyda 4/5, murakkablik 2/5 — kim uchun: chatda apostrofsiz yozadigan ko'pchilik, eski xabarni rasmiy matnga aylantiruvchi; hozir bunday matnda "Aa" hech narsa qilmaydi (CONV_SAME) — asos: Náplava va b. LREC 2018 (lug'at + kontekst bazasi kuchli), Mark-38M (2026, HF, o'zbek ham; 41.77 MB ONNX — biz uchun rad, vazifa dolzarbligining dalili) — raqobatchi: Gboard/SwiftKey/Yandex/HeliBoard: yo'q (o'zbek yangi alifbosi yo'q); onlayn demo bor, klaviaturada topilmadi — qoidalar: mos (D-023 o'qish istisnosi, yangi o'qish/saqlash yo'q) — mezon: ta'sirlangan so'z ≥ 94%, yolg'on o'zgarish ≤ 0.4% — APK: +0
- 2026-10-27 · **[1.7.0 F2] Tushib qolgan bo'sh joy (`SpaceSplit`)** ✅ bajarildi (1.7.0, D-050; R3 uz 55.5 / ru 62.7 — mezondan past, yolg'on ≤ 0.17% — yoqiq) — o'lik so'z ikki ma'lum so'zga bo'linsa taklif: `salomqalaysan` → `salom qalaysan`, böşliq o'rniga qo'shni harf `salombqalaysan` → `salom qalaysan`, ru `приветкак`, en `thankyou`; qo'shma so'z va to'g'ri qo'shimchali shakl bo'linmaydi — foyda 4/5, murakkablik 2/5 — kim uchun: tez yozuvchilar, kichik ekran (böşliq c v b n m ga tegib ketadi) — asos: Bast, Hertel, Walter ACL 2023 demo (bo'sh joy tuzatish F1 87.5–99%, neyron — biz lug'at + bigram), Bast va b. CoNLL 2021, Vertanen va b. CHI 2015 VelociTap (dekoder bo'sh joyni o'zi qo'yadi, xato kamayadi) — raqobatchi: Gboard: avtotuzatishda bor deb kutiladi (tasdiqlanmadi), HeliBoard/SwiftKey: tasdiqlanmadi; o'zbekcha — hech kimda — qoidalar: mos, faqat taklif — mezon: R@3 ≥ 75%, yolg'on ≤ 0.3% so'z — APK: +0
- 2026-10-27 · **[1.7.0 F3] Söz ustida tuzatiş (kursor so'z ichida)** ✅ bajarildi (1.7.0, D-049; opechatka top-3 uzc 92.6 / ru 90.6 / en 96.8 / uz 76%) — kursor qo'yilgan so'z uchun takliflar butun so'z bo'yicha (tuzatish, tiklash, bo'linish), tanlansa butun so'z almashadi; hozirgi xato tuzatiladi (so'z ichida tanlash `kitob obni` qilardi, so'z oxirida keyin matn bo'lsa ikki bo'sh joy) — foyda 4/5, murakkablik 2/5 — kim uchun: hamma (yuborishdan oldin xatoni tuzatish, imlo tekshiruvi qizil chizig'i ustiga bosish) — asos: Dehnen, MacKenzie, An — TapFix, Sensors 2025 (so'zga bosib tuzatish kursorli usullardan 43–44% tez), Cui va b. JustCorrect UIST 2020 (−12.8% vaqt), Tap&Say CHI 2025 (tegish joyi + LLM; biz — tegish joyi + n-gram) — raqobatchi: Gboard: bor (2025-10 dan avtotuzatilgan so'zga bosib asl shaklni qaytarish), SwiftKey/HeliBoard: tasdiqlanmadi — qoidalar: **yangi o'qish** — kursordan keyin ≤ 32 belgi (DECISIONS + privacy-guard) — mezon: top-3 ≥ 85% (opechatka), matn butunligi 100% — APK: +0
- 2026-10-27 · **★ NOYOB · Bosh harflar bilan ibora (oflayn SpeakFaster)** — `aa` → `Assalomu alaykum`, `ktr` → `Katta rahmat`, ru `спс бб`…: so'z bosh harflari ketma-ketligi ≥ 2 harf, o'lik so'z bo'lsa — ibora ro'yxati (APK ichida ~300 ta/til, `seed_phrases` dan) + shaxsiy 2–3 so'zli iboralar bosh harflari bo'yicha — foyda 3/5, murakkablik 3/5 — kim uchun: keksalar, harakat qiyinchiligi bo'lganlar, tez chat — asos: Cai va b. Nature Communications 2024 (https://doi.org/10.1038/s41467-024-53873-3) — bosh harflardan kengaytirish simulyatsiyada odatiy bashoratdan 57% ko'p harakat tejaydi (LLM bilan; biz — ro'yxat + n-gram, aniqlik pastroq) — raqobatchi: Gboard/SwiftKey: faqat qo'lda qisqartma; avtomatik — hech kimda — qoidalar: mos (shaxsiy iboralar allaqachon saqlanadi, yangi saqlash yo'q) — xavf: LayoutSwap/SpaceSplit bilan "o'lik so'z" tetigi to'qnashadi, o'rganish qiyinligi — APK: +10–20 KB
- 2026-10-27 · **★ NOYOB · Ortiqcha bo'sh joy: yolg'iz qo'shimchani birlashtirish** → **2.0 rejasi F1 ichida (`JOIN` turi, faqat Tekşiriş; yozish paytidagi taklif — keyin, F1 o'lchovi bilan)** — `kitob ni ` → `kitobni`, `Toşkent da` → `Toşkentda`, `400 dan` (raqam) — tegilmaydi; faqat oldingi so'z + yolg'iz qo'shimcha (`UzMorph` ro'yxati) to'g'ri shakl bo'lsa, bo'sh joydan keyin taklif — foyda 3/5, murakkablik 2/5 — kim uchun: maktab o'quvchilari, rasmiy matn — asos: linguist 2026-10-26 (imlo tekshiruvida belgilanganlarning 7% i yolg'iz qo'shimcha), Bast va b. 2021 (ortiqcha bo'sh joy — tokenizatsiya ta'mirining yarmi) — raqobatchi: hech kimda (o'zbek morfologiyasi) — qoidalar: mos — `SpaceSplit` ning 2-bosqichi (1.7.x), AlifboIME'da oldingi so'zni almashtirish kerak (`pickSwap` kabi) — APK: +0
- 2026-10-27 · **Tegish sakrashi filtri (keksalar, qo'l titrashi)** → **1.9.0 rejasi F2 ("Oson yoziş", `TapFilter`)** (yangi dalil: Android/Samsung/iOS tizim darajasida "Ignore repeated touches" bor — ehtiyoj tasdiqlangan, lekin tizim sozlamasi barcha ilovaga ta'sir qiladi va ko'pchilik topmaydi; klaviatura ichida harf modeli bilan qo'shaloq harfni saqlash — aqlliroq) — bir tugmaga < 70–120 ms ichida ikkinchi tegish — sakrash deb tashlanadi, agar harf modeli bo'yicha qo'shaloq harf kam ehtimolli bo'lsa (`katta`, `ikki` saqlanadi); sozlama "Titraşdan himoya" — foyda 2/5, murakkablik 1/5 — kim uchun: keksalar, Parkinson/titrash — asos: Nicolau & Jorge ASSETS 2012 (keksalarda qo'shimcha harf xatolari sakrovchi tegishdan; titrash xato bilan korrelyatsiya), Dunlop & MacKenzie, Sensors 2026 (titrash ≥ 65 yoshda ~5.8%, tuzatish usullari) — raqobatchi: Gboard/SwiftKey: yo'q (ba'zi telefonlarda tizim sozlamasi — tasdiqlanmadi) — qoidalar: mos (faqat xotirada oxirgi bosish vaqti) — fayllar: `KeyboardView`, yangi `TapFilter` + test — APK: +0
- 2026-10-27 · **Tejamkor takliflar (bosish tejash bo'yicha)** — yon o'rinlarda yozilgan prefiksdan ≤ 1 harf uzun so'z ko'rsatilmaydi, teng ehtimolda uzunroq so'z birinchi; o'rtadagi slot o'zgarmaydi — foyda 3/5, murakkablik 2/5 — kim uchun: sekin yozuvchilar (taklifdan eng ko'p foydalanadiganlar) — asos: Lehmann va b. PACM HCI (MobileHCI) 2023 — 15 162 foydalanuvchi: sekin yozuvchilar taklifdan ko'p foydalanadi, lekin sekinlashadi; tanlovni so'z uzunligi va chastotasi bashorat qiladi; Alharbi va b. 2020 — bashorat ibora boshiga 3.43 harf tejaydi, lekin so'zga ~2 s qo'shadi — raqobatchi: noma'lum — qoidalar: mos — mezon: PredictEval'da vaqt modeli (KSR − ko'rish narxi) ≥ +1 pp, KSR regressiyasiz — fayllar: `Predictor` (oxirgi tartib) — APK: +0 — **2026-10-27 yangi dalil:** Li & Feit, arXiv 2602.06489 (2026, *WSTypist*) — taklifdan foydalanish "samaradorlik bahosi" va shaxsiy afzallikka bog'liq, RL simulyatori UI o'zgarishini uzoq foydalanuvchi tajribasisiz baholaydi ([arXiv](https://arxiv.org/abs/2602.06489)) — bizning vaqt modeli usulini qo'llab-quvvatlaydi; 1.8.0 ga kirmadi (`ContextRanker` tajribasi: tartib o'zgarishining hissasi ~0 bo'lishi mumkin — avval PredictEval'da vaqt modeli bilan o'lchash, keyin qaror)
- 2026-10-27 · **★ NOYOB · Hurmat shakli: sen → siz ("Aa" menyusida)** (2.0 dan keyin: Tekşiriş navigatsiyasini qayta ishlatadi — har o'zgarish birma-bir tasdiqlanadi, `ProofSession`) — `qalaysan` → `qalaysiz`, `kelding` → `keldingiz`, `sen` → `siz`, `seni` → `sizni` (UzMorph shaxs qo'shimchalari jadvali) — foyda 2/5, murakkablik 3/5 — kim uchun: ishga/kattaga yoziladigan xabar — asos: Rao & Tetreault NAACL 2018 (rasmiylik uslubini o'girish vazifasi, GYAFC; https://aclanthology.org/N18-1012) — neyron emas, qoida — raqobatchi: hech kimda — qoidalar: mos (D-023 istisnosi) — xavf: grammatik xato (`sening` → `sizning` ✓, `sendan` → `sizdan` ✓, lekin ko'p ma'noli shakllar) — APK: +0
- 2026-10-27 · **"Yozib, keyin tuzat" (JustCorrect uslubi)** — xato so'z oldinroqda qolgan bo'lsa, foydalanuvchi to'g'ri so'zni oxirida yozadi va maxsus taklif "↖ almaştir" — gapdagi eng yaqin 1-tahrir uzoqlikdagi so'z almashadi — foyda 2/5, murakkablik 3/5 — kim uchun: kursor qo'yish qiyin bo'lganlar (kichik ekran, keksalar) — asos: Zhang va b. 2019 "Type, Then Correct" (MagicKey kursorli usuldan 32.5% tez), Cui va b. UIST 2020 JustCorrect (−9.7% TTC'dan) — raqobatchi: hech kimda (tadqiqot prototiplari) — qoidalar: mos (100 belgi oynasi ichida) — F3 dan keyin, uning yordamchilari bilan
- 2026-10-27 · **[1.8.0 F1] ★ NOYOB · Boshqa til rejimida yozilgan o'zbekcha so'z (`CrossLang`)** ✅ bajarildi (1.8.0; tiklash en→uz 82.6/81.0%, ru→uzc 78.9%, yolg'on ≤ 0.055% toza so'z; atoqli otlar — C1) — faol til English yoki Русский, so'z shu tilda "o'lik", lekin o'zbekcha so'z bo'lsa — o'rtada o'zbekcha shakl (yangi alifboda), tanlansa so'z almashadi va klaviatura o'zbek tiliga o'tadi: en `yaxshimisiz` → `yaxşimisiz`, `ozbekiston` → `Özbekiston`, `togri` → `töğri`; ru `рахмат` → `раҳмат` (Ўзбекча yoqiq) yoki `rahmat` (faqat Özbekça yoqiq), `кандай` → `қандай`/`qanday` — foyda 4/5, murakkablik 2/5 — kim uchun: avvalgi klaviaturalarida o'zbek tili bo'lmagani uchun ingliz yoki rus joylashuvida o'zbekcha yozishga o'rganib qolganlar (aynan islohotda yangi alifboga o'tishi kerak bo'lgan auditoriya); 🌐 yo'q (D-042) — til almashtirish unutiladi — asos: Nakamura, *Turkophone* (o'zbek-rus kod almashinuvining 58% i gap ichida, [citedrive](https://www.citedrive.com/en/discovery/beyond-bilingualism-a-discourse-analysis-of-uzbek-russian-code-switching-in-contemporary-uzbekistan)); Azhibekova va b., *Frontiers in AI* 2026 — qozoqcha imlo tuzatishda "rus klaviaturasidagi o'xshash harf" (ka2ru) alohida xato turi ([Frontiers](https://www.frontiersin.org/journals/artificial-intelligence/articles/10.3389/frai.2026.1925050/abstract)); linguist 2026-10-24: uzc korpusida `хам/ҳам`, `кандай/қандай` kabi rus klaviaturasi izlari 322 so'zda — raqobatchi: Gboard: ko'p tilli rejim bir vaqtda bir necha til takliflari (o'zbek yangi alifbosi va у→ў tiklashsiz, [APKMirror](https://www.apkmirror.com/?p=301568)); SwiftKey/HeliBoard/Yandex: tasdiqlanmadi; LayoutSwap (1.6.0) faqat boshqa yozuvdagi joylashuv — qoidalar: mos (yangi o'qish/saqlash yo'q, o'rganilmaydi) — mezon: CrossEval R1 en→uz ≥ 80% (apostrofli) / ≥ 70% (apostrofsiz), ru→uzc ≥ 70%, yolg'on ≤ 0.1% so'z — APK: +0
- 2026-10-27 · **[1.8.0 F3] Klaviatura nimani biladi — eslab qolinganlarni ko'rish va bittalab o'chirish (`LearnedList`)** ✅ bajarildi (1.8.0; 3000 so'z + 20 000 ibora ~25 ms) — sozlashda "Eslab qolinganlarni köriş": til → so'zlar (soni bilan), iboralar, yashirilganlar; bosilsa "Öçiriş"/"Qaytariş"; qidiruv; oyna skrinshotdan himoyalangan (`FLAG_SECURE`) — foyda 3/5, murakkablik 2/5 — kim uchun: maxfiylikni tekshirmoqchi bo'lganlar (va'damizning isboti), 2 marta adashib yozilib taklifga aylangan xato so'zni o'chirmoqchi bo'lganlar (hozir faqat butun tilni tozalash yoki taklifni bosib turish) — asos: Citizen Lab 2024 — 9 ta mashhur klaviatura sotuvchisidan 8 tasida bosilgan tugmalar tarmoqda ochiq, ~1 mlrd foydalanuvchi ([Citizen Lab](https://citizenlab.ca/2024/04/vulnerabilities-across-keyboard-apps-reveal-keystrokes-to-network-eavesdroppers/)); shaxsiylashtirishda nazorat va shaffoflik ishonchni oshiradi (Penn State, CHI — [psu.edu](https://www.psu.edu/news/research/story/user-control-and-transparency-are-key-trusting-personalized-mobile-apps); arXiv 2603.19196 — "foydalanuvchi taklif ortidagi ma'lumotni ko'ra olsin") — raqobatchi: Gboard: shaxsiy lug'at faqat qo'lda qo'shilganlar; SwiftKey: hisob 2026-05-31 da yopildi, ma'lumot OneDrive'ga ([Windows Central](https://www.windowscentral.com/tag/swiftkey)); o'rganilgan so'zlar ro'yxatini ko'rsatish — tekshirilganlarda topilmadi — qoidalar: mos (yangi o'qish/saqlash yo'q; mavjud shifrlangan fayllar faqat ko'rsatiladi; bufer yo'q, matn tanlanmaydi) — mezon: 3000 so'z + 20 000 ibora ro'yxati JDK'da ≤ 300 ms, o'chirilgan so'z takliflarda 0 — APK: +0
- 2026-10-27 · **★ NOYOB · Apostrof variantlarini kengaytirish** — oʻ/gʻ uchun `´` (U+00B4), `ʹ` (U+02B9), `′` (U+2032), `‛` (U+201B), `ʽ` (U+02BD) ham tutuq/apostrof deb tanilsin ("Aa", imlo tekshiruvi, takliflar kaliti): `O´zbekiston` → `Özbekiston` — foyda 3/5, murakkablik 1/5 — kim uchun: rasmiy saytlardan/Word'dan nusxalangan matn bilan ishlaydiganlar — asos: senator Mamatkarimov — amalda 10 dan ortiq variant ([TCA](https://timesca.com/uzbekistan-latin-alphabet-changes-senate/)); UzbekTagger (arXiv 2301.12711) va Zhang, arXiv 2608.09356 (2026) — 10 belgini apostrofga normallaydi (U+00B4 ham); hozir `Suggester.norm`/`Engine.isApostrophe` 6 tasini taniydi — raqobatchi: hech kimda (tekshirilmadi) — qoidalar: mos; **D-011:** `Engine.isApostrophe` o'zgarsa Windows `engine.c` ham — yoki faqat `Suggester.norm` + `Transliterator` (yozish paytidagi almashtirishga tegmasdan) — APK: +0
- 2026-10-27 · **★ Rasmiy imlo qoidalari kuzatuvi (Vazirlar Mahkamasi dasturi, ~2026-12)** (2026-10-27 yangilandi: dastur hali tasdiqlanmagan; texnik reja 6 yo'nalish — "yagona texnik standart", bazalarda `o g sh ch → ö ğ ş ç` avtomatik almashtirish ([spot.uz](https://www.spot.uz/oz/2026/09/10/alphabet-technical-solution/)); vazirlik: klaviatura va shriftlar yangi harflarni to'g'ri qo'llashi shart ([infoedu.uz](https://infoedu.uz/yangi-alifbo-qonuni-ijrosi-yigilish)) — standart chiqqach tutuq kod nuqtasi va ş/ç kodlashi (U+015F/U+00E7, kombinatsiyali shakllar emas) tekshirilsin) — dastur/imlo qoidalari e'lon qilingach: tutuq belgisi kod nuqtasi (ʼ U+02BC tasdiqlanishi), defis va qo'shma so'zlar, ng, bosh harf qoidalari bo'yicha `Engine`/`TypingLogic`/lug'at/`PunctHints` ro'yxatlarini moslash; o'rgatuvchi maslahatlarni 2027-04-22 dan keyin qayta ko'rsatish (bir martalik) — foyda 4/5, murakkablik 2/5 — kim uchun: hamma (rasmiy hujjat) — asos: qonun 4-modda, 3-modda (2 oylik dastur) ([uzbektype.uz](https://www.uzbektype.uz/en/blog/new-uzbek-alphabet-2026)) — raqobatchi: yangi alifbo hech kimda yo'q — qoidalar: mos — linguist bilan, D-011 (Windows ham)
- 2026-10-27 · **Chat uslubidagi baholash to'plami (uz/uzc)** — hozirgi barcha o'lchovlar (Leipzig) yangilik uslubida; 1.7.0 dagi bajarilmagan mezonlar (SpaceSplit uz R3, F3 uz) — chat so'zlari kamligidan. 300–500 ta qo'lda yozilgan, shaxsiy ma'lumotsiz chat gapi (linguist 2026-10-24 dagi 20 gap uslubida) — `tests/data/chat_uz.txt`, n-gram/lug'atga KIRMAYDI — foyda 4/5, murakkablik 2/5 — kim uchun: barcha keyingi funksiyalar mezoni realistik bo'lsin — asos: Lehmann va b. 2023 (real yozish xulqi laboratoriyadan farq qiladi); ochiq o'zbek norasmiy korpuslari (YouTube izohlari — Rabbimov va b. 2020, [arXiv 2008.00482](https://arxiv.org/abs/2008.00482); restoran sharhlari — Matlatipov va b. 2022, [arXiv 2205.15930](https://arxiv.org/abs/2205.15930)) — ma'lumot litsenziyasi ko'rsatilmagan, Kuriyozov sentiment to'plami esa allaqachon o'qitishda — shuning uchun qo'lda — raqobatchi: — — qoidalar: mos (faqat tests/) — APK: +0
- 2026-10-27 · **Aralash nutq lug'ati: lotincha yozilgan ruscha/inglizcha chat so'zlari** — `davay, normalni, ladno, spasibo, privet, ok, okey, prosto, voobshe, kstati` kabi so'zlarni uz lug'atiga (f kichik, `extra_words_uz.txt`) — tuzatishga tushib, yolg'on "tuzatilmasin", SpaceSplit/CrossLang ularni o'lik deb hisoblamasin — foyda 3/5, murakkablik 1/5 — kim uchun: Toshkent va shaharlarda ikki tilli yozuvchilar — asos: Nakamura (gap ichidagi almashinuv 58%), o'zbek Telegram/Instagram nutqida rus va ingliz so'zlari keng (journal.namsifl.uz, 2025, 850 matn) — raqobatchi: Gboard ko'p tilli rejim — qoidalar: mos — linguist (ro'yxat + FP o'lchovi)
- 2026-10-27 · **Typoist uslubidagi xato simulyatori (baholash uchun)** — hozirgi Eval'lar faqat motor xatosi (qo'shni tugma) va apostrofsiz yozuvni simulyatsiya qiladi; Shi va b. CHI 2025 *Typoist* (honorable mention) — slip (motor), lapse (xotira — harf tushib qolishi/takrori), mistake (imlo tushunchasi: x/h, o/ö, i/ı yo'q) — uchala tur bilan `tests/TypoSim.java` (urug' bilan) — foyda 3/5, murakkablik 2/5 — kim uchun: ishlab chiqish (mezonlar realistik) — asos: [arXiv 2502.03560](https://arxiv.org/abs/2502.03560v1), DOI 10.1145/3706598.3713153 — qoidalar: mos (faqat tests/) — APK: +0
- 2026-10-27 · **★ NOYOB · Unlisiz qisqartmani kengaytirish** — o'lik 2–5 harfli so'z, asosan undoshlar: `slm` → `salom`, `rhmt` → `rahmat`, `nma` → `nima`, ru `спс` → `спасибо`, `пж` → `пожалуйста` (lug'atning top 20k so'zi bo'yicha "birinchi harf + undosh skeleti" indeksi, bigram bilan tartib) — foyda 2/5, murakkablik 3/5 — kim uchun: tez chat yozuvchilar — asos: Adhikary, Berger, Vertanen ACL 2021 — odamlar so'z o'rtasidagi unlilarni tushirib qisqartiradi, uchdan bir harf tushganda ham tiklash aniq, lekin tezlik oddiy klaviatura+bashorat bilan teng (9.6 vs 9.9 WPM) ([ACL](https://aclanthology.org/2021.acl-long.514)) — foyda shuning uchun past — raqobatchi: hech kimda — qoidalar: mos — xavf: o'lik so'z tetigi CrossLang/SpaceSplit/Corrector bilan navbat — APK: +0
- 2026-10-27 · **★ NOYOB · Shaxs-son moslik maslahati** — `biz keldim` → `biz keldik`, `men borasanmi` → `men boramanmi`, `siz bilasan` → `siz bilasiz` (olmosh + fe'l shaxs qo'shimchasi, `UzMorph.follows` jadvali; faqat taklif) — foyda 3/5, murakkablik 3/5 — kim uchun: rasmiy xat, maktab o'quvchilari — asos: Yandex Klaviatura "согласование слов"ni YandexGPT (server) bilan qiladi ([Habr](https://habr.com/ru/articles/826574)); bizda — qoidalar bilan oflayn; Rao & Tetreault NAACL 2018 (uslubni o'girish) — raqobatchi: Yandex: bor (server, ruscha), o'zbekcha — hech kimda — qoidalar: mos — xavf: olmosh va fe'l orasida boshqa so'zlar (`biz ertaga kelamiz`), `siz` hurmat/ko'plik — Leipzig'da yolg'on ≤ 0.1% bo'lsa
- 2026-10-27 · **★ NOYOB · Oflayn "Emojify": gap uchun emoji** — gap tugagach (`.`/`!` dan keyin bo'sh joy) gapdagi kalit so'zlar (`EmojiKeywords`) bo'yicha 1–2 mos emoji 3-o'rinda: `Tuğilgan kuning bilan, baxtli bol!` → 🎉 — foyda 2/5, murakkablik 1/5 — kim uchun: Telegram foydalanuvchilari — asos: Yandex "Emojify" (neyron, server) ([Rozetked](https://rozetked.me/news/34009-neyroseti-v-yandeks-klaviature-pomogut-ispravit-i-uluchshit-tekst)) — raqobatchi: Yandex: bor (server); Gboard: emoji taklifi so'z bo'yicha — qoidalar: mos (o'sha 100 belgi; ta'ziya so'zlari bo'lsa — emoji yo'q, linguist 2026-10-26 ro'yxati) — APK: +0
- 2026-10-27 · **TalkBack: taklif turini aytish** (qisman → **1.9.0 rejasi F3**: o'zgargan harflar aytiladi — "töğri, özgariş: ö, ğ"; tur nomi — keyin) — ekran o'quvchida o'rtadagi taklif turi bilan: "tuzatiş: maktabga", "tiklaş: töğri", "boşqa til: привет", "tinish: vergul, lekin" — foyda 2/5, murakkablik 1/5 — kim uchun: ko'zi ojiz va ko'rishi past foydalanuvchilar — asos: Alnfiai & Kabir, *Heliyon* 2024 — ko'zi ojizlarda so'z bashorati tezlikni biroz oshiradi, lekin jismoniy va vaqt yukini oshiradi; tavsiya — tahrirni tejash va ovoz balandligi bilan xato signali ([arXiv 2408.10791](https://arxiv.org/abs/2408.10791)) — raqobatchi: tasdiqlanmadi — qoidalar: mos — fayllar: `CandidateView` (contentDescription), `AlifboIME` (tur) — APK: +0
- 2026-10-27 · **Yuqori kontrastli mavzu** → **1.9.0 rejasi F2** (Samsung "High contrast keyboard" rasmiy sahifada tasdiqlandi — [Samsung](https://www.samsung.com/us/accessibility/galaxy-mobile)) — oq/qora, sariq urg'u, harflar qalin; `Theme` testida WCAG kontrast nisbati ≥ 7:1 (AAA) tekshiriladi — foyda 2/5, murakkablik 1/5 — kim uchun: keksalar, ko'rishi past — asos: keksalar uchun ilova dizayni sharhi (132 maqola, 2014–2025, [PMC12350549](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC12350549/)); R-3 dagi eski reja — raqobatchi: Samsung: "high contrast keyboard" (tasdiqlanmadi) — qoidalar: mos — fayllar: `Theme`, `SetupActivity` — APK: +0
- 2026-10-27 · **Tanlangan tuzatishni ⌫ bilan qaytarish** — tuzatish/tiklash/bo'linish/boshqa til taklifi tanlangandan keyin darhol ⌫ — asl yozilgan so'z qaytadi (bo'sh joy ham), keyingi tugmagacha (faqat xotirada) — foyda 3/5, murakkablik 1/5 — kim uchun: hamma (noto'g'ri taklif bosib yuborilganda) — asos: Alharbi va b. 2020 — noto'g'ri avtotuzatishni tuzatish ~5.5 s; Gboard 2025-10 — tuzatilgan so'zni bosib asl shaklni qaytarish ([Android Authority](https://www.androidauthority.com/gboard-tap-to-undo-auto-corrections-3604970)) — raqobatchi: Gboard/iOS: bor (avtotuzatishda) — qoidalar: mos ("Aa" dagi D-023 uslubi, matn faqat xotirada) — fayllar: `AlifboIME` (`onPick`, ⌫) — APK: +0
- 2026-10-27 · **Uzoq bosish vaqtini sozlash (300 / 500 / 800 ms)** → **1.9.0 rejasi F2** (yangi fakt: `KeyboardView.LONG_PRESS_MS = 350` qat'iy — tizim "Touch & hold delay" sozlamasi (`ViewConfiguration.getLongPressTimeout()`, API 1) e'tiborsiz; Gboard 100–700 ms slayder — [Computerworld](https://www.computerworld.com/article/3631590/gboard-android-google-enhancement.html)) — keksalar va qo'li titraydiganlar tasodifan variantlar oynasini ochmasin — foyda 2/5, murakkablik 1/5 — kim uchun: keksalar — asos: keksalarda nishonni tanlash vaqti uzun va "slip" xatolari ko'p (touch fatigue sharhi, 2025, [ResearchGate](https://www.researchgate.net/publication/392189219_A_Brief_Review_of_Touch_Interaction_Fatigue_During_Older_Adults'_Smartphone_Usage)); Nicolau & Jorge ASSETS 2012 — raqobatchi: Gboard: "long press delay" sozlamasi (tasdiqlanmadi) — qoidalar: mos — fayllar: `KeyboardView`, `Settings`, `SetupActivity` — APK: +0
- 2026-10-27 · **[1.9.0 F1] ★ NOYOB · Morfologik tuzatish (`MorphFix`)** — lug'atda yo'q so'zdagi 1-tahrir xato, to'g'ri shakli lug'atdagi o'zak (f ≥ 20) + to'g'ri qo'shimchalar zanjiri bo'lsa — tuzatish taklifi: `kitobimdq` → `kitobimda`, `kitoblarimgs` → `kitoblarimga`, `işxonamizfa` → `işxonamizga`, `ketayotganmisn` → `ketayotganmisan`, `yaxşiliq` → `yaxşilik` — foyda 4/5, murakkablik 3/5 — kim uchun: barcha o'zbek foydalanuvchilar (o'zbekcha so'zlarning ~17% i lug'atda yo'q — linguist T6; bunday so'zlardagi opechatka top-3 hozir **~0%**, lug'atdagilarda 93.5%) — asos: Sirts, Baltic HLT 2012 ([MQ](https://researchers.mq.edu.au/en/publications/noisy-channel-spelling-correction-models-for-estonian-learner-lan/)) — agglyutinativ (eston) tilda eng yaxshi natija — **eng sodda non-word noisy-channel + morfologik tahlilchi**, murakkabroq modellar bazadan ham yutmagan; SimRelUz, LREC 2022 ([arXiv 2205.06072](https://arxiv.org/pdf/2205.06072)) — o'zbekcha xatolarning alohida turi: o'zak + qo'shimcha tovush moslashuvisiz (`yaxshiliq`); Acta TTPU 2023 — oʻ/gʻ va x/h ([acta.polito.uz](https://acta.polito.uz/index.php/journal/article/view/209)) — raqobatchi: Gboard/SwiftKey/Yandex — to'liq shakl lug'ati (o'zbek morfologiyasi tasdiqlanmadi), Alifbo (GitHub) — 60k so'z ro'yxati; o'zbekcha morfologik tuzatish — topilmadi — qoidalar: mos (yangi o'qish/saqlash yo'q, faqat taklif D-013) — mezon: lug'atda yo'q asl so'zlar top-3 ≥ 55% (R-list ≥ 75%), toza so'zda yolg'on +≤ 0.3 pp, SuffixEval M4 ≤ 2% — APK: +0
- 2026-10-27 · **[1.9.0 F2] Oson yoziş — keksalar uçun to'plam (`TapFilter` + sozlamalar)** — (1) sakrovchi takroriy tegish (bir tugma < 150 ms ichida, harf modeli bo'yicha qo'shaloq harf ehtimoli past) tashlanadi; (2) uzoq bosish: "Avto" (tizim "Touch & hold delay" ga bo'ysunadi) / 350 / 600 / 900 ms, ⌫ takrori boshlanishi va tezligi shunga moslanadi; (3) "Yuqori kontrast" mavzusi (WCAG AAA); (4) tugma ovozi (`AudioManager.playSoundEffect` — ruxsatsiz, telefon ovozsiz rejimda jim); (5) sozlashda bitta "Keksalar uçun" tugmasi: XL + kontrast + 600 ms + filtr + ovoz — foyda 4/5, murakkablik 3/5 — kim uchun: keksalar, qo'li titraydiganlar, ko'rishi past; islohotdan keyin yangi klaviaturaga o'tishga majbur bo'ladiganlarning eng zaif guruhi — asos: Nicolau & Jorge ASSETS 2012 (67–89 yosh: tushib qolish eng ko'p, titrash xato bilan korrelyatsiya, ~4.7 WPM — ya'ni ataylab qo'shaloq tegish ≥ 250 ms) ([ACM](https://dl.acm.org/doi/10.1145/2384916.2384939)); Kim & Tan, IEEE WHC 2015 — tovush/tebranish bilan to'g'rilik signali tuzatilmagan xatoni kamaytiradi ([PDF](https://engineering.purdue.edu/~hongtan/pubs/PDFfiles/C68_JKimTan_WHC2015.pdf)); York MobileHCI 2013 — ~yarmi tovush/tebranishsiz afzal ko'radi → ovoz standart o'chiq ([York](https://www.yorku.ca/mack/mhci2013d.html)); Dunlop & MacKenzie Sensors 2026 (titrash ≥ 65 yosh ~5.8%) — raqobatchi: Samsung: kontrast bor; Gboard: uzoq bosish slayderi, ovoz bor; Alifbo (GitHub): ovoz, balandlik bor; sakrash filtri — faqat tizim sozlamasi (klaviatura ichida harf modeli bilan — topilmadi) — qoidalar: mos (oxirgi bosish vaqti faqat xotirada, ruxsat yo'q) — mezon: sakrashlarning ≥ 90% i tashlanadi, haqiqiy qo'shaloq harflar yo'qolishi ≤ 0.1% (keksa profil) / ≤ 1% (tez profil), kontrast ≥ 7:1 — APK: +0
- 2026-10-27 · **[1.9.0 F3] ★ NOYOB · Özgarişni körsatuvçi takliflar (`DiffMarks`)** — taklif yozilgan so'zdan harf bilan farq qilsa (tuzatish, tiklash, CrossLang, MorphFix), o'zgargan harflar urg'u rangida va ostida chiziq bilan: `togri` → `t[ö][ğ]ri`, `xayot` → `[h]ayot`, `yaxshimisiz` (en) → `yax[ş]imisiz`; oddiy davom (`kit` → `kitob`) va boshqa yozuvga o'tish (`ghbdtn` → `привет`) belgilanmaydi; TalkBack: "töğri, özgariş: ö, ğ" — foyda 3/5, murakkablik 2/5 — kim uchun: maktab o'quvchilari (1-sinf darsliklari 2027 dan yangi alifboda), yangi alifboni o'rganayotgan kattalar, rasmiy matn yozuvchilar (nima o'zgarganini ko'rib tanlaydi — noto'g'ri tuzatishni bosib yuborish kamayadi) — asos: Arif, ISS 2016 (7–8 yoshli bolalar: rang bilan belgilangan avtotuzatish fikr-mulohazasi yangi so'zlarni o'rganishga oddiysidan yaxshiroq moslashadi — [PDF](https://www.asarif.com/pub/Arif_ISS2016c.pdf); raqamlar to'liq matnda, WebFetch o'qimadi); Waldron, Wood & Kemp 2016 — bashoratdan doim foydalanadigan o'rta maktab o'quvchilarida haqiqiy imlo xatolari ko'proq ([Coventry](https://pureportal.coventry.ac.uk/en/publications/use-of-predictive-text-in-text-messaging-over-the-course-of-a-yea-2/)) — jim tuzatish emas, ko'rinadigan tuzatish; Alharbi va b. 2020 — noto'g'ri tuzatishni qaytarish ~5.5 s — raqobatchi: Gboard 2025-10 — avtotuzatilgan so'zni matnda ajratadi (taklif ichidagi harflar emas); iOS/SwiftKey/Yandex/Alifbo — topilmadi — qoidalar: mos (faqat chizish, yangi o'qish/saqlash yo'q) — mezon: belgilar to'g'riligi 100% (test juftlari), sof davomda yolg'on belgi ≤ 0.1%, tiklash/tuzatish takliflarining ≥ 95% ida kamida bitta belgi, chizish ≤ 0.3 ms — APK: +0
- 2026-10-27 · **Tizim qulaylik sozlamalariga bo'ysunish** (1.9.0 F2 ichida) — tizim "Touch & hold delay" (`ViewConfiguration.getLongPressTimeout()`), birinchi ishga tushishda tizim shrift masshtabi (`Configuration.fontScale ≥ 1.3`) bo'lsa sozlashda "Katta" o'lcham tavsiyasi — foyda 3/5, murakkablik 1/5 — kim uchun: telefonida qulaylikni allaqachon sozlagan keksalar (bizni ham avtomatik qulay qilsin) — asos: SRA Lab, CSU ATRC qo'llanmalari (titrash uchun aynan shu sozlamalar tavsiya qilinadi) — raqobatchi: Gboard o'z slayderi; tizimga bo'ysunish — tasdiqlanmadi — qoidalar: mos (API 1, ruxsatsiz) — mezon: tizim "Long" → uzoq bosish ≥ 1000 ms (qo'lda sinov) — APK: +0
- 2026-10-27 · **Tegish nuqtalari bilan so'z tuzatish (fazoviy noisy-channel)** — joriy so'z harflarining tegish nuqtalari (faqat xotirada, so'z tugashi bilan tashlanadi) `Corrector` almashtirish bahosiga qo'shiladi: chetga tegilgan harf o'rniga qo'shni harf arzonroq — foyda 3/5, murakkablik 3/5 — kim uchun: kichik ekran, tez yozuvchilar — asos: Goodman va b. 2002 (xato 1.67–1.87× kam), Fowler va b. CHI 2015 (WER 38.4 → 5.7% fazoviy + LM); `TouchDecoder` faqat bosish paytida ishlaydi, keyingi tuzatish nuqtalarni bilmaydi — raqobatchi: Gboard: bor (fazoviy model dekoderda) — qoidalar: mos (D-040 kabi faqat xotira; parol/inkognitoda o'chiq) — mezon: TouchEval simulyatsiyasida tuzatish top-1 +3 pp, toza so'zda yolg'on o'zgarmaydi — xavf: `Predictor`/`Corrector` interfeysi kengayadi (MorphFix'dan keyin) — APK: +0
- 2026-10-27 · **O'zbekcha vaznli xato modeli (Brill–Moore uslubi)** → **2.0 rejasi F3 (a)** (yangi dalil: Brill & Moore ACL 2000 — kanal modelini yaxshilash avvalgi eng yaxshi model xatosini ~yarmiga kamaytirgan (Toutanova & Moore 2002 orqali, [ACL](https://aclanthology.org/P00-1037/)); o'zbekcha ochiq xato korpusi hamon topilmadi → qo'lda jadval + linguist ro'yxati) — `Corrector` da hozir faqat qo'shni tugma bonusi; qo'shimcha arzon juftlar: x↔h, q↔k, ğ↔g, i↔e (o'zlashmalar), o↔u, o'zak oxiri k↔g / q↔ğ (qo'shimchadan oldin), qo'shaloq harf tushishi (`kata` → `katta`) — foyda 3/5, murakkablik 2/5 — kim uchun: hamma (fonetik xatolar) — asos: SimRelUz 2022 (x/h fonetik yaqinlik — `pahta`, `shaxzoda`), Acta TTPU 2023, arab o'quvchilari uchun fonetik + klaviatura xato modullari wFST ([CEUR](https://ceur-ws.org/Vol-1422/73.pdf)) — raqobatchi: o'zbekcha — topilmadi — qoidalar: mos — mezon: RecorrectEval + fonetik xato generatori top-1 +2 pp, toza so'zda yolg'on +≤ 0.1 pp — APK: +0
- 2026-10-27 · **Lug'atdan tashqari so'z davomi harf modeli bilan** — so'z lug'atda ham, qo'shimcha jadvalida ham davom topmasa, `LetterModel` (allaqachon assets'da) bilan eng ehtimolli 1–3 harf davomi yon slotda (faqat ≥ 6 harfli prefiksda, natija `wellFormed` bo'lsa) — foyda 2/5, murakkablik 3/5 — kim uchun: kam uchraydigan atamalar, joy nomlari — asos: Tantuğ 2010 (turkcha harf n-gram lug'atlidan +33%) ([ITU](https://research.itu.edu.tr/en/publications/a-probabilistic-mobile-text-entry-system-for-agglutinative-langua/)); Dima 2024 (kam resursli tilda sodda modellar ma'qul) — raqobatchi: topilmadi — qoidalar: mos — mezon: PredictEval KSR +0.5 pp, noto'g'ri davom ≤ 1% — APK: +0
- 2026-10-27 · **Sof Java'da kichik neyron harf modeli — faqat tadqiqot tajribasi** — 1–2 qatlamli GRU/LSTM (≈ 200–400 ming parametr, int8 → ≤ 0.5 MB), o'qitish `tools/` da (Python), xulosa chiqarish sof Java matritsa ko'paytmasi (kutubxonasiz); avval faqat `tests/` da qayta tartiblovchi sifatida PredictEval bilan o'lchanadi, ilovaga — faqat ≥ +2 pp va eski telefonda ≤ 5 ms bo'lsa — foyda 3/5, murakkablik 4/5 — kim uchun: hamma (keyingi so'z/to'ldirish) — asos: Dima, Groningen 2024 — juda kichik korpusda GRU top-3 19.94% vs n-gram/transformer < 10% ([RUG](https://fse.studenttheses.ub.rug.nl/34443)); Yu va b., COLING 2018 — 7.40 MB, 6.47 ms on-device model ([ACL](https://preview.aclanthology.org/moar-dois/C18-2028)); iOS 17 — transformer har bosishda ([9to5Mac](https://9to5mac.com/2023/06/05/ios-17-iphone-autocorrect/)) — **D-041 bilan farqi:** u yerda neyron model kutubxona (TFLite) sababli rad etilgan; bu — kutubxonasiz, sof Java, o'lchovdan oldin ilovaga kirmaydi; ContextRanker saboq: tartib o'zgarishi hissasi ~0 bo'lishi mumkin — avval o'lchov — raqobatchi: Gboard/SwiftKey/iOS: neyron bor; ochiq kodlilarda (HeliBoard) — yo'q — qoidalar: mos (assets +0.5 MB, D-041 §6 chegarasi ichida) — APK: +0.3–0.5 MB
- 2026-10-27 · **★ Maktab rejimi ("o'zing top")** — sozlama: tuzatish va tiklash takliflari darhol ko'rsatilmaydi; xato so'zdan keyin bo'sh joy bosilganda o'rtada faqat `?` belgisi ("imloni tekşir"), bosilsa — to'g'ri shakl `DiffMarks` bilan — foyda 2/5, murakkablik 2/5 — kim uchun: o'quvchilar, ota-onalar, o'qituvchilar — asos: Waldron, Wood & Kemp 2016 (bashoratdan doim foydalanadigan o'quvchilarda haqiqiy imlo xatosi ko'proq), Arif ISS 2016 — raqobatchi: topilmadi — qoidalar: mos — mezon: qo'lda sinov, o'qituvchi fikri — F3 dan keyin — APK: +0
- 2026-10-27 · **Maxfiylik da'volari — tekshirish yo'riqnomasi (hujjat, kod emas)** — Play/sayt tavsifida 5 ta tekshiriladigan da'vo va har birini o'zi tekshirish yo'li: (1) Sozlamalar → Ilovalar → Ruxsatlar: "ruxsat so'ralmagan"; (2) Exodus hisoboti (0 treker, 0 ruxsat); (3) samolyot rejimida hamma narsa ishlaydi; (4) LearnedList — saqlanganlar ro'yxati; (5) parol maydonida takliflar yo'q — foyda 3/5, murakkablik 1/5 — kim uchun: ishonmaydigan foydalanuvchi, jurnalistlar, tashkilotlar (davlat idoralari) — asos: Mozilla 2023 (yorliqlarning ~80% i noto'g'ri), Citizen Lab 2024, Exodus (statik tahlil — "faoliyat isboti emas" degan cheklov bilan) — raqobatchi: Typewise Offline — "Play'dagi ruxsatlardan tekshiring" ([Typewise](https://www.typewise.app/blog/privacy-typewise-keyboard-secure)); Alifbo (GitHub) — ruxsat qo'shilsa yig'ilmaydi — qoidalar: mos — R-4 (Play ro'yxati) bilan birga — APK: +0
- 2026-10-27 · **Takliflar shrifti klaviatura o'lchamiga mos** — `CandidateView` 17dp qat'iy; KeySize L/XL da 19/21dp, qisqartirish chegarasi saqlanadi — foyda 2/5, murakkablik 1/5 — kim uchun: keksalar (XL tanlaganlar takliflarni ham katta ko'rishi kerak) — asos: Nicolau & Jorge 2012 (katta nishon — kam xato) — raqobatchi: tasdiqlanmadi — qoidalar: mos — F3 dan keyin (bir fayl) — APK: +0
- 2026-10-27 · **Verguldan keyingi kontekst (linguist T4 keyingi qadami)** → **2.0 rejasi F3 (b)** — `Assalomu alaykum, ` → `count(alaykum, ·)` bor bo'lsa avval o'sha bigram davomlari (`yaxşimisiz, qalaysiz`), keyin `<s>` ro'yxati — foyda 4/5, murakkablik 1/5 — kim uchun: hamma (chat xabari ko'pincha vergul bilan boshlanadi) — asos: linguist T4 (generator tomoni bajarildi — chat keyingi so'z 23.1 → 25.6%), ilova tomoni hali `<s>` — raqobatchi: — — qoidalar: mos — mezon: PredictEval chat (verguldan keyingi pozitsiyalar) +3 pp, Leipzig regressiyasiz — `Predictor.context` (MorphFix bilan bir faylda — F1 dan keyin) — APK: +0
- 2026-10-27 · **[2.0 F1] ★ NOYOB · "Aa" → Tekşiriş — butun matnni oflayn tekshirish (`Proofreader` + `ProofSession`)** — "Aa" tanlovida birinchi "Tekşiriş": belgilangan yoki butun maydon matni (D-023 o'qishi, D-057 ruxsati) bir martada tahlil qilinadi — imlo (`SpellLogic`), lug'atda yo'q shakl (`MorphFix`), apostrofsiz/diakritikasiz (`TextRestorer`), yopishgan so'z (`SpaceSplit`), yolg'iz qo'shimcha (`kitob ni` → `kitobni`), tinish (`PunctHints`: `, çunki`, `3-sinf`, `bormi?`), aralash yozuv (`Тoшкент`); takliflar qatorida `‹ 2/5 · kitobimd[a] · › · ✕`, xato so'z ilovada belgilanadi (`setSelection`), tuzatish faqat bosilganda, ⌫ — qaytarish — foyda 4/5, murakkablik 3/5 — kim uchun: rasmiy xat/ariza yozuvchilar, o'qituvchi va o'quvchilar, yuborishdan oldin tekshirmoqchi bo'lgan har kim; yangi alifboga o'tish yillarida (2027–2031) — raqobatchi: Gboard: proofread bor, lekin Gemini Nano v2+ qurilmalarda, 2025-02 da faqat ingliz ([Android Authority](https://www.androidauthority.com/gboard-proofreading-more-languages-3527591), [AA](https://www.androidauthority.com/gboard-writing-tools-other-android-phones-3593589)); Samsung Writing Assist — Galaxy AI, ~22 til, o'zbek yo'q ([Samsung](https://www.samsung.com/sg/support/mobile-devices/enhance-your-texting-experience-with-writing-assist-on-the-galaxy-s24/)); Grammarly — ingliz, bulut; Yandex Speller — faqat ru/uk/en ([Yandex](https://yandex.ru/dev/speller/doc/ru/concepts/speller-overview)); Tilmoch (2025-04) — alohida AI ilova, klaviatura emas ([mwm.ai](https://mwm.ai/apps/tilmoch/6739621237)); UZMORF Word qo'shimchasi — faqat kompyuter ([ITVS 2025](https://m.math-net.ru/eng/itvs920)) — qoidalar: yangi o'qish turi yo'q (D-023 o'qishi, yangi maqsad — D-057 HA), saqlash/o'rganish yo'q; QAT'IY QOIDA 4 istisno matni yangilanadi — mezon: toza matnda yolg'on belgi ≤ 1.0% token, haqiqiy sharhlarda aniqlik ≥ 70%, sun'iy xatolarda topish ≥ 60% — APK: +0 (kod ≤ 12 KB)
- 2026-10-27 · **[2.0 F2] Surib yoziş — 1-bosqich (beta) (`GestureDecoder`)** — kutubxonasiz SHARK2 uslubidagi shablon dekoder (shakl + joylashuv kanali + bigram), har til uchun top 20 000 so'z (blocklist'siz), shablonlar ish vaqtida (birinchi/oxirgi tugma chelaklari — oldindan hisoblangan xotira yo'q); uz'da `ş ç ö ğ` so'zlar uchun ikki yo'l: yangi tugma orqali **va** odatdagi `s→h`, `c→h`, `o→'`, `g→'`; ⌫ — butun so'z; muqobillar takliflar qatorida; standart o'chiq — foyda 4/5, murakkablik 3/5 — kim uchun: Gboard/SwiftKey/Yandex'dan o'tganlar, bir qo'lda yozuvchilar, keksalar (Lin va b. ASSETS 2018) — asos: Kristensson & Zhai UIST 2004; Reyal, Zhai, Kristensson CHI 2015 — ikkala usulni ko'rgan foydalanuvchilar gestga o'tadi, harakatda bir qo'lda gest samaraliroq, 28–39 WPM ([St Andrews](https://research-repository.st-andrews.ac.uk/handle/10023/6882)) — raqobatchi: Gboard/SwiftKey/Samsung/Yandex: bor (neyron, yangi alifbosiz); HeliBoard: faqat yopiq Google kutubxonasi; FUTO: neyron, ingliz — qoidalar: mos (iz nuqtalari faqat xotirada, parol/texnik maydonda o'chiq, ruxsat yo'q) — mezon: tegish regressiyasi ≤ 0.1%, sintetik top-1 ≥ 85% (σ 0.25), haqiqiy en (FUTO korpusi) top-1 ≥ 60% — APK: +0
- 2026-10-27 · **[2.0 F3] Aqlli tuzatish tartibi + verguldan keyingi bashorat (`ErrorModel` + `Predictor.context`)** — (a) `Corrector` 1-tahrir nomzodlariga tilga xos adashish juftlari bonusi (uz `q↔k`, `i↔e`, qo'shaloq harf; ru `е↔и`, `а↔о`, qo'shaloq undosh, `ь`; en qo'shaloq, unlilar) — faqat tartib o'zgaradi, tuzatish qachon chiqishi o'zgarmaydi; (b) verguldan keyin oldingi so'zning bigram davomlari (`Assalomu alaykum, ` → yaxşimisiz, qalaysiz) — foyda 4/5, murakkablik 2/5 — kim uchun: hamma, har kuni; F1 Tekşiriş takliflari ham yaxshilanadi — asos: Kernighan, Church, Gale COLING 1990 ([ACL](https://aclanthology.org/C90-2036/)), Brill & Moore ACL 2000, linguist T4 (chat keyingi so'z 23.1 → 25.6% generator tomoni) — raqobatchi: o'zbekcha xato modeli — topilmadi — qoidalar: mos — mezon: toza so'zda yolg'on tuzatish bayt-bayt o'zgarmaydi, "mistake" xatolari top-1 +5 pp, verguldan keyingi top-3 +3 pp — APK: +0
- 2026-10-27 · **Tekşiriş sozlash ekranida (o'z matn maydoni)** — `SetupActivity` da "Matnni tekşiriş" maydoni: foydalanuvchi o'zi qo'ygan uzun matn (hujjat, ariza) — bizning `EditText` (bufer klaviatura tomonidan o'qilmaydi — qo'yishni foydalanuvchi o'zi qiladi), `Proofreader` + oddiy ro'yxat ko'rinishi, ekran yopilganda matn tashlanadi, `FLAG_SECURE` — foyda 2/5, murakkablik 2/5 — kim uchun: Word/portal matnini tekshirmoqchi bo'lganlar (getExtractedText bermaydigan ilovalar) — raqobatchi: Tilmoch (alohida AI ilova) — qoidalar: mos (saqlash yo'q) — F1 dan keyin — APK: +0
- 2026-10-27 · **Tizim imlo xizmatiga MorphFix takliflari** — `UzSpellCheckerService` (D-032) hozir lug'atda yo'q shakl xatosiga nomzod bermaydi; F1 `ProofEval` dagi MORPH tur aniqligi ≥ 80% bo'lsa — `SpellLogic` ga ixtiyoriy MorphFix tarmog'i (faqat yengil paketda `stems` bo'lsa) — foyda 3/5, murakkablik 2/5 — kim uchun: Gboard bilan yozib, bizning imlo tekshiruvini tanlaganlar — asos: D-054 rad etilganlari ("alohida o'lchov bilan keyin") — endi o'lchov F1 da bor — qoidalar: mos (D-032 shartlari) — APK: +0
- 2026-10-27 · **Kontekstli (real-word) xato: lug'atdagi, lekin gapda noto'g'ri so'z** — Mays, Damerau, Mercer 1991 uslubi: so'zni 1-tahrir varianti bilan almashtirganda bigram ehtimoli ≥ R baravar oshsa — Tekşiriş'da `REAL` turi (`biz keldim` → shaxs-son g'oyasi bilan birga) — foyda 2/5, murakkablik 4/5 — kim uchun: rasmiy matn — asos: Wilcox-O'Hearn, Hirst, Budanitsky CICLing 2008 (trigram usuli resurs usullaridan yaxshi), Wilcox-O'Hearn 2014 — "asosiy muammo — aniqlash" ([arXiv 1408.3153](https://arxiv.org/pdf/1408.3153)) — uz n-gram siyrak (546k token) → yolg'on xavfi yuqori, 2.0 ga kirmadi — raqobatchi: Gboard proofread (LLM) — qoidalar: mos — APK: +0
- 2026-10-27 · **Surib yoziş — 2-bosqich** — surish davomida o'rtada joriy eng yaxshi so'z (davomiy ko'rinish), qo'shimchali shakllar (`Suffixes` zanjirlari bilan VOCAB dan tashqari: `kitoblarimizda`), tegish siljishi bilan shaxsiy moslash (D-040 xotira modeli), ikki tilli (uz + en) shablonlar — foyda 3/5, murakkablik 4/5 — kim uchun: F2 foydalanuvchilari — asos: F2 o'lchovi (OOV ulushi), Sivek & Riley 2022 — qoidalar: mos — F2 natijasidan keyin

**Rad etilgan (2026-10-27, 2.0 tahlili):**
- Gboard Writing Tools / Samsung Writing Assist / Grammarly / Yandex YandexGPT uslubidagi AI proofread va qayta yozish — server yoki Gemini Nano v2+ (flagman), o'zbek tili yo'q; Gboard kodida "Google servers" tugmasi paydo bo'lgan ([Jetstream](https://jetstream.blog/?p=212025)) — oflayn muqobil: F1.
- Tekşiriş'da "Hammasini tuzat" bitta tugmasi — D-013; 1% yolg'on belgida 100 so'zli matnda ~1 to'g'ri so'z buziladi. Faqat birma-bir.
- Xatolarni ilova matni ustida chizish (qizil chiziq oynasi) — `SYSTEM_ALERT_WINDOW` ruxsati (D-001) yoki AccessibilityService (butun ekranni o'qiydi); o'rniga — `setSelection` bilan ilovaning o'z belgilashi.
- Tekşiriş natijalari/statistikasini saqlash ("bu hafta 37 xato") — yangi saqlash turi (QAT'IY QOIDA 4).
- Neyron swipe dekoderlari: FUTO Swipe modellari, Gesture2Text (~4 MB, 97 ms Quest 3), CHI 2025 FLAN-T5 (top-1 93.1%) — model + runtime (D-002), o'zbek swipe ma'lumoti yo'q; HeliBoard'dagi yopiq `libjni_latinimegoogle.so` — D-002.
- Swipe ma'lumotini foydalanuvchilardan yig'ish (HeliBoard uslubida) — tarmoq/saqlash (D-001, QAT'IY QOIDA 4); faqat ochiq MIT korpus `tests/` da.
- O'rganilgan xato modeli (Brill–Moore jadvalini korpusdan o'qitish) — o'zbekcha ochiq xato korpusi yo'q; LLM bilan sun'iy xato yaratish (Luhtaru va b. 2024, [arXiv 2403.05493](https://arxiv.org/pdf/2403.05493)) — D-002, va sun'iy ma'lumot so'z darajasidagi xatolarni yomon qamraydi (Palma Gomez & Rozovskaya, ACL Findings 2025 — [ACL](https://preview.aclanthology.org/new-sigs/2025.findings-acl.1322/)).
- Ovozli kiritish (D-043), bufer (D-022), eksport (D-057 — YO'Q), ochiq kod (D-057 — hozircha YO'Q) — qayta taklif qilinmaydi.

**Rad etilgan (2026-10-27, 1.9.0 tahlili):**
- Gboard Writing Tools (o'z ko'rsatmalari, ekran konteksti), Yandex "Улучшить"/Emojify/YandexART — server yoki ekran o'qish (D-001, QAT'IY QOIDA 4); oflayn muqobillar: PunctHints, MorphFix, "Oflayn Emojify".
- iOS uslubidagi transformer avtotuzatish — model + runtime (D-002), eski telefonlar; sof Java kichik harf modeli — alohida tajriba g'oyasi (yuqorida).
- Tebranish kuchini sozlash — `Vibrator` uchun `VIBRATE` ruxsati kerak (normal ruxsat, avtomatik beriladi, lekin "0 ruxsat" kafolati buziladi); `performHapticFeedback` (ruxsatsiz) qoladi.
- Tizim ovozli kiritishiga o'tish tugmasi, FUTO/Vosk oflayn ovoz — D-043 (alohida ilova, foydalanuvchi qarori kutilmoqda).
- Bufer tarixi (HeliBoard 4.1, FlorisBoard) — D-022, yangi dalil yo'q (strategik "qaytib ketish" sababi sifatida qayd etildi).
- Word/Excel qo'shimchalari (TezYechim) — Android klaviaturasi emas; Windows loyihasi uchun g'oya sifatida uzatiladi.
- "Mashq ekrani"/yozish trenajyori — D-031 (sozlash ixchamligi); o'rniga F3 (yozish jarayonida o'rgatish).

**Foydalanuvchi qarori kerak (1.9.0 tahlili — tanlanmadi, qoida o'zgarishi yoki yangi saqlash/o'qish kerak):**
*Holat 2026-10-27 (D-057):* 1 — hozircha **YO'Q** (repo private); 2 — **YO'Q** (D-006 o'zgarmaydi); 3 — **HA** → 2.0 rejasi F1; 4, 5 — qaror kutilmoqda.
1. **Ochiq kod + qayta yig'iladigan reliz + F-Droid** — repo ochiq (GPL-3.0 — uz-hunspell qismi tufayli R-4 da baribir kerak), har relizda APK SHA-256 va imzo barmoq izi, F-Droid "Reproducibility Status", Exodus hisoboti havolasi. Kuchli tomoni: maxfiylik va'dasi "ishoning" dan "tekshiring" ga o'tadi; Alifbo (GitHub) bilan farq — til zakovati ochiq ko'rinadi. Qaror: kodni ochish va litsenziya — biznes qarori.
2. **Shifrlangan shaxsiy lug'at eksport/import** — telefon almashtirganda eslab qolinganlar yo'qolmasin: foydalanuvchi o'zi tanlagan faylga (`ACTION_CREATE_DOCUMENT`, API 19, ruxsatsiz), parol bilan shifrlangan (PBKDF2 + AES-GCM, `javax.crypto`). **D-006 o'zgaradi** (hozir zaxira/eksport rad).
3. **"Aa" → "Tekşiriş" (butun maydon imlo hisoboti)** — D-023 o'qish istisnosi bilan bir xil hajm, lekin maqsad kengayadi (konvertatsiya emas, tekshiruv) — QAT'IY QOIDA 4 istisnosi matni o'zgaradi.
4. **Ovozli yozish (D-043)** — strategik "qaytib ketish" sababi №2 (keksalar); alohida ilova arxitekturasi tayyor, qaror kutilmoqda.
5. **Matn kengaytgich** (qisqartma → ibora, yangi saqlash turi) va **tegish siljishini shifrlab saqlash** — avvalgi partiyalardan, hamon qaror kutilmoqda.

**Rad etilgan (2026-10-27, 1.8.0 tahlili):**
- LLM dekoderlar va LLM bilan tuzatish — CHI 2025 "LLM Powered Text Entry Decoding" (gestlarda top-1 93.1%, [DOI](https://dl.acm.org/doi/10.1145/3706598.3714314)), KeySense (arXiv 2602.12432) — model + runtime (D-002), eski telefonda ishlamaydi.
- KazRoBERTa uslubidagi neyron qayta tartiblash (Frontiers 2026, gap aniqligi 80.2 → 85.8%) — transformer runtime (D-002); undagi g'oyaning oflayn qismi (rus klaviaturasi harflari) — CrossLang'da.
- Yandex YandexGPT/Emojify/YandexART fonlari, Gboard Writing Tools, Samsung "Now Nudge" — server yoki ekran o'qish (D-001, QAT'IY QOIDA 4); oflayn muqobil — PunctHints, "Oflayn Emojify".
- SwiftKey OneDrive zaxirasi, alifbo JSON paketlarini serverdan yangilash va MyMemory tarjimasi (GitHub "Alifbo Klaviatura") — internet (D-001, D-006).
- HeliBoard 4.1–4.2 bufer takliflari — bufer o'qiladi (D-022), yangi dalil yo'q. Ovozli yozish — D-043.
- uz → en / uzc → ru yo'nalishida CrossLang (o'zbek gapidagi bitta inglizcha/ruscha so'z uchun klaviaturani almashtirish noqulay — kod almashinuvi gap ichida, Nakamura 58%); faqat o'zbek tiliga qarab.
- Vergulni avtomatik qo'yish (D-013) va umumiy vergul bashorati (TALLIP 2025 — vergul eng qiyin; past aniqlik zarar beradi, Palin 2019).

**Rad etilgan (2026-10-26):**
- Ovozli yozish (Vosk o'zbek modeli oflayn bor, FUTO ham oflayn) — `RECORD_AUDIO` ruxsati kerak (D-001), model ~50 MB. Muqobil: yo'q
  (tizim ovozli klaviaturasiga o'tish tugmasi ham rad — u odatda serverga yuboradi va bizning va'dani xiralashtiradi).
- AI proofread/qayta yozish (Gboard Writing Tools, Gemini Nano) — server yoki 1+ GB model, eski telefonlarda ishlamaydi. Muqobil: "Tinish belgisi maslahati" (qoidalar).
- Bufer tarixi (FlorisBoard, HeliBoard 4.1) — bufer o'qiladi, D-022 da rad etilgan; yangi dalil yo'q.
- GIF/stiker qidiruv, tarjima — internet (D-001, D-022).
- Bulutli sinxronlash/zaxira — D-001, D-006.
- Apertium `apertium-uzb` morfologik transduseri — GPL-3.0 (biz ham GPL bo'lamiz, mos), lekin lttoolbox/HFST runtime kerak (tashqi kutubxona, D-002); o'zimiz yozish narxi — yuqori. O'rniga UzMorphAnalyser jadvallari (MIT) — "Qo'shimcha takliflari".

**Top-5 tavsiya (birinchi bajarish tartibi):**
| # | G'oya | Foyda | Murakkablik | Noyob |
|---|---|---|---|---|
| 1 | Yangi alifbo o'rgatuvchi maslahatlar | 4 | 1 | ★ |
| 2 | Telefon/raqam maydonlari uchun raqam paneli | 4 | 1 | — |
| 3 | Aralash alifboli so'zni aniqlash | 3 | 1 | ★ |
| 4 | ⌫ dan surib so'zma-so'z o'chirish | 3 | 1 | — |
| 5 | Tutuq belgisi ʼ avtomatik (rasmiy standart chiqqach) | 4 | 2 | ★ |
- 2026-10-26 · **1.3.0 da bajarildi:** tizim imlo tekshiruvi (linguist tavsiyasi bo'yicha 4 qoida + MIN_FREQ=10 — `SpellLogic`, `UzMorph`; D-032), bo'sh joyda surish yaxshilandi, tahrirlash paneli (parol, TalkBack). Keyingi: imlo tekshiruviga o'zbek kirill subtype (alohida o'lchov bilan); lug'atga o'zagi bor keng tarqalgan shakllarni qo'shish (linguist yozuvi yuqorida).

### 2026-10-26 (1.4.0 rejasi)

**Raqobatchilar holati (WebSearch 2026-10-26):**
- Gboard — 2026 yangiliklari asosan AI: Writing Tools'da o'z ko'rsatmalari, ekran kontekstini o'qish (test, I/O 2026 oldidan;
  Gemini Nano, flagmanlar) — [Android Authority](https://www.androidauthority.com/gboard-writing-tools-upgrade-3668502/).
  Emoji Kitchen / matndan stiker takliflari bor ([XDA](https://www.xda-developers.com/gboard-gains-1500-emoji-kitchen-stickers-smart-clipboard-suggestions-smart-compose/)), o'zbekcha emoji kalit so'zlari tasdiqlanmadi.
- Samsung Keyboard (One UI 8.5, 2026-05) — asboblar panelidan Tahrirlash, Matn ajratish va **O'lcham** olib tashlandi,
  o'lcham faqat Sozlamalar → Size and transparency; "Now Nudge" — ekranni o'qiydigan AI ([SamMobile](https://www.sammobile.com/news/you-can-still-resize-samsung-keyboard-one-ui-8-5-just-not-as-quickly/), [TechCabal](https://techcabal.com/2026/05/07/samsung-one-ui-8-5-update-features-eligible-phones)).
- HeliBoard 4.0–4.3 (2026-06…10) — suzuvchi klaviatura, bo'sh joyda touchpad, bufer tarixida fayl/rasm, D-pad, Unicode 17 emoji,
  4.3-beta1 (18.10) — **⌫ dan surib so'zma-so'z o'chirish** (bizda 1.2.0 dan bor) ([GitHub releases](https://github.com/HeliBorg/HeliBoard/releases)).
- FUTO — swipe uchun yangi ML model (faqat ingliz QWERTY, nightly 2026-03) ([docs](https://docs.keyboard.futo.org/improvements/swipe-nightly-march-2026)).
- SwiftKey — Copilot bilan qayta yozish (server); 2026 rasmiy ro'yxati topilmadi. Yandex Keyboard — 126.2 (2026-08), yangiliklar
  ro'yxati yo'q; 2024 dan YandexGPT tuzatish/sinonim/emoji (server) ([iGuides](https://www.iguides.ru/main/other/yandeks_klaviatura_ispravit_tekst_i_smenit_dizayn_klavish_blagodarya_neyroseti/)).
- FlorisBoard — 2026 relizi topilmadi.
- O'zbek foydalanuvchilari og'riqlari: Play Market sharhlari qidiruvda topilmadi; mavjud o'zbek mahsulotlari — Yandex (2019,
  yangi alifbosiz), Multiling plaginlari (3.3★); asosiy og'riq — ʻ/ʼ belgilarini yozish (kompyuterda 6 ta bosish) va yangi
  alifbo uchun "texnologik yechimlar" hali yo'qligi ([kun.uz](https://kun.uz/news/2023/09/27/lotin-yozuvini-takomillashtirish-muammoli-4-ta-harf-nega-ozgartirilmoqda), [teletype](https://teletype.in/@bahrom04/OCbB3J5lKwF)).
- **Xulosa:** raqobatchilar AI/serverga ketmoqda (bizga yopiq); ochiq kodlilar umumiy qulayliklarni qo'shmoqda. Bizning bo'shliq —
  o'zbek tiliga xos, oflayn, kundalik "vau": hujjatdagi summa, o'zbekcha so'zdan emoji, keksalar uchun katta tugmalar.

**Tanlov (vau × noyoblik × past xavf × sof klass × fayllar ajralgan):**

| # | Funksiya | Foyda | Murakkablik | Noyob | Sof klass | Asosiy fayllar |
|---|---|---|---|---|---|---|
| F1 | Summa/son so'z bilan | 4 | 2 | ★ | `NumberWords` | `CandidateView` (yangi holat), `AlifboIME` (yangi metodlar) |
| F2 | O'zbekcha emoji taklifi | 4 | 2 | ★ (yangi alifboda) | `EmojiKeywords` | `tools/build_emoji_kw.py`, assets, `Lang`, `LanguagePack`, `Predictor` |
| F3 | Klaviatura o'lchami S/M/L/XL | 4 | 2 | — (Gboard/SwiftKey/Samsung: bor) | `KeySize` | `KeyboardView`, `Settings`, `SetupActivity` |

**Fayllar xaritasi — parallel yozish:**

| Fayl | F1 | F2 | F3 | Izoh |
|---|---|---|---|---|
| yangi sof klass + test | `NumberWords`, `NumberWordsTest` | `EmojiKeywords`, `EmojiKeywordsTest` | `KeySize`, `KeySizeTest` | to'qnashuv yo'q |
| `CandidateView` | ✔ | — | — | |
| `Predictor`, `Lang`, `LanguagePack`, `tools/`, assets | — | ✔ | — | |
| `KeyboardView`, `Settings` | — | — | ✔ | F2 sozlama qo'shmaydi (ataylab) |
| `AlifboIME` | `updateSuggestions` **boshi** + yangi `showNumberWords()`, `onNumber(int)` | `updateSuggestions` **oxiri** (510-qator), `onPick`/`onHide` boshi, yuklash oqimidagi filtr (~206) | `onStartInputView` (~394) bitta qator | turli metodlar; birlashtirish tartibi F3 → F1 → F2 |
| `SetupActivity` | — | "Manbalar" matniga 1 qator (CLDR) | "Körinişi" bo'limiga 1 qator | turli joylar |
| `tools/run_tests.sh` | +2 qator | +2 qator, `CORE` ga `EmojiKeywords` | +2 qator | faqat qo'shish |
| `docs/` (CHANGELOG "Chiqarilmagan", ARCHITECTURE, UI-SPEC, TESTING) | ✔ | ✔ | ✔ | har agent o'z bandini qo'shadi |

Uchalasi **parallel** yozilishi mumkin (alohida git worktree yoki bir daraxtda faqat o'z metodlari). Versiyani (1.4.0,
`versionCode 12` — `app/build.gradle.kts` + `build-apk.sh`) va `DECISIONS.md` yozuvlarini (D-036…D-038) **koordinator** bir marta
yozadi, agentlar emas. Har biridan keyin `tester` + `privacy-guard` (CLAUDE.md, ish tartibi 4).

---

#### F1 · ★ Summa/son so'z bilan (`NumberWords`)

**Nima qiladi.** Kursor raqamdan keyin turganda (bo'sh joy hali bosilmagan) takliflar qatori ikki qismli bo'ladi:
chapda (≈72%) — so'z bilan yozilishi (bosilsa raqam **so'z bilan almashtiriladi**), o'ngda (≈28%) — `(…) söm` tugmasi
(bosilsa raqamdan keyin ` (so'zlar) söm` **qo'shiladi** — hujjatdagi standart shakl). Bo'sh joy yoki boshqa belgi bosilsa —
oddiy takliflar qaytadi.
1. Ishonchnoma: `1250000` → `[bir million ikki yuz ellik ming | (…) söm]` → `1250000 (bir million ikki yuz ellik ming) söm`.
2. Tilxat, kasr bilan: `350000,50` → faqat o'ng tugma: `350000,50 (uç yuz ellik ming) söm 50 tiyin`.
3. Ruscha hisob: `21001` (Русский) → `двадцать одна тысяча один` · `(…) сум` → `(двадцать одна тысяча один) сум`; `5` so'm emas — `2 000 002` → `… два сума`.
4. Gap boshida: `1500 kişi keldi` yozishdan oldin `1500` → chap bosilsa `Bir ming beş yuz` (bosh harf — gap boshi).
5. Ўзбекча: `2026` → `икки минг йигирма олти` · `(…) сўм`. English: `1250` → `one thousand two hundred fifty` · `( … )`.

**Sof klass** `NumberWords` (Android'siz, holatsiz, lambda'siz):
```java
final class NumberWords {
    /** Kursordan oldingi matn oxiridagi raqam; topilmasa null. */
    static final class Amount { final long whole; final int cents /* -1 = kasr yo'q */; final int start /* before ichidagi boshi */; final int length; }
    static Amount trailing(CharSequence before);                 // ≤ 32 belgi yetarli
    static String words(long n, String langId, boolean formal);  // "uz" | "uzc" | "ru" | "en"; n ≤ 999_999_999_999_999
    static String currency(Amount a, String langId);             // "(…) söm [50 tiyin]" — formal=true, kichik harf
    static String capitalizeFirst(String s);
}
```
- `trailing` qoidalari (soxta ishga tushmasin): oxiridagi `[0-9]` + ichki bitta bo'sh joy/NBSP ketma-ketligi; bo'sh joy bo'lsa
  faqat `^\d{1,3}([  ]\d{3})+$` (aks holda null — karta `8600 1234 5678 9012`, telefon `90 123 45 67`); bo'sh joysiz — `^\d+$`;
  ixtiyoriy kasr `[,.]\d{2}$` (aynan 2 raqam). Butun qism ≥ 100 yoki kasr bor; 0 bilan boshlanib uzunligi > 1 (`007`, `0012`) — null;
  > 15 raqam — null. Raqamdan oldingi belgi: matn boshi, bo'sh joy, `( « " „ “` — boshqasi (`+`, `-`, `/`, `:`, `.`, harf, `№`) — null
  (`+998901234567`, `26.10.2026`, `10:30`, `ali1990`, `A-123`).
- O'zbekcha (yangi alifbo): `nol bir ikki uç tört beş olti yetti sakkiz töqqiz`, `ön yigirma öttiz qirq ellik oltmiş yetmiş sakson
  töqson`, `yuz ming million milliard trillion`; `formal=false`: 100–199 → `yuz …`, 1000–1999 → `ming …` (so'zlashuv); `formal=true`
  (`currency`): `bir yuz`, `bir ming` (bank/hujjat uslubi). Valyuta: `söm`, `tiyin` (uzc: `сўм`, `тийин`).
- uzc = `Transliterator.toCyrillic(words(n,"uz",…))` (alohida jadval yo'q; `yetti → етти`, `ellik → эллик` testda).
- Ruscha: ming — ayol jinsi (`одна тысяча`, `две тысячи`, `пять тысяч`), `миллион/миллиона/миллионов`, 11–14 → ko'plik qaratqich;
  `сум/сума/сумов`, `тийин/тийина/тийинов` oxirgi raqamga mos. Inglizcha: `and`siz, `twenty-one` defis bilan; valyuta tugmasi — faqat `( … )`.

**Ma'lumot manbai:** yo'q (qoidalar kodda, ~250 qator). Assets — 0 KB. Litsenziya muammosi yo'q.

**Android'ga ulanish:**
- `AlifboIME.updateSuggestions()` — `if (candidates == null) return;` dan keyin: `if (showNumberWords()) return;`.
  `showNumberWords()`: shartlar — `suggestOn && fieldSuggest && !sensitiveField && selStart == selEnd`; `ic.getTextBeforeCursor(32, 0)`
  → `NumberWords.trailing` → topilsa `candidates.setNumber(label, actionLabel)` va eslab qoladi (`numAmount`, faqat xotirada).
  Letters **va** sym/sym2 sahifalarida ishlaydi (raqam ko'pincha `?123` dan yoziladi); `numpad` maydonlarida `fieldSuggest` baribir false.
- `CandidateView`: yangi `void setNumber(String words, String action)` (null — holatni o'chirish); chap zona matni 11sp gacha
  kichrayadi, sig'masa oxiri `…`; ustuvorlik: Choices > Hint > **Number** > Suggestions > Tools (UI-SPEC'ga qo'shilsin).
  `Listener` ga `void onNumber(int action)` (0 — almashtirish, 1 — valyuta bilan qo'shish). TalkBack: chap zona nomi — so'zlarning
  o'zi, o'ng — "Söm bilan qöşiş".
- `AlifboIME.onNumber(int)`: `beginBatchEdit`; 0 → `deleteSurroundingText(a.length,0)` + `commitText(words + " ")` (gap boshida
  `capitalizeFirst`); 1 → `commitText(" " + currency + " ")`. **O'rganilmaydi** (`personal.learn` chaqirilmaydi), `endChain(false)`,
  `logic.reset()`, `candidates.setNumber(null, null)`. Kasr bo'lsa chap zona ko'rsatilmaydi (faqat valyuta).

**Maxfiylik:** yangi o'qish yo'q — 32 belgi < `Predictor.WINDOW` (100), o'sha shartlar (parol/texnik maydonlarda chaqirilmaydi).
Hech narsa saqlanmaydi, o'rganilmaydi. Karta/telefon/sana namunalari `trailing` da rad etiladi (ko'rsatilmaydi ham).
Yangi saqlash turi yo'q → DECISIONS faqat qaror sifatida (D-036).

**Testlar** (`tests/NumberWordsTest.java`, `run_tests.sh`: `javac $K/Engine.java $K/Transliterator.java $K/NumberWords.java tests/NumberWordsTest.java`):
1. `words(0,uz)` = `nol`; `words(7,uz)` = `yetti`; `words(11,uz)` = `ön bir`; `words(45,uz)` = `qirq beş`.
2. `words(100,uz,false)` = `yuz`; `words(100,uz,true)` = `bir yuz`; `words(1000,uz,false)` = `ming`; `(…,true)` = `bir ming`.
3. `words(1250000,uz,false)` = `bir million ikki yuz ellik ming`; `words(2026,uz,false)` = `ikki ming yigirma olti`.
4. `words(999_999_999_999_999,uz)` — 5 daraja to'g'ri; `words(1_000_000_000,uz)` = `bir milliard`; `1_000_001` = `bir million bir`.
5. uzc: `words(1250000,uzc)` = `бир миллион икки юз эллик минг`; `words(7,uzc)` = `етти`; `words(94,uzc)` = `тўқсон тўрт`.
6. ru: `1` = `один`; `21001` = `двадцать одна тысяча один`; `2000` = `две тысячи`; `5000000` = `пять миллионов`; `11000` = `одиннадцать тысяч`.
7. ru valyuta: `1 сум`, `2 сума`, `5 сумов`, `11 сумов`, `21 сум`, `112 сумов`; kasr `,01` → `1 тийин`, `,02` → `2 тийина`.
8. en: `1250` = `one thousand two hundred fifty`; `21` = `twenty-one`; `1000000` = `one million`.
9. `currency(trailing("350000,50"),uz)` = `(uç yuz ellik ming) söm 50 tiyin`; `trailing("1 250 000")` → whole 1250000, length 9.
10. `trailing` null holatlar: `+998901234567`, `8600 1234 5678 9012`, `90 123 45 67`, `26.10.2026`, `10:30`, `ali1990`, `007`, `12`,
    `1250000 ` (bo'sh joydan keyin), `1234567890123456` (16 raqam), `A-123`, `№123`.
11. `trailing` topadi: `Summa 1250000`, `(1500`, `«2026`, `1250000.50`, matn boshida `100`; `start`/`length` to'g'ri.
12. Tezlik: 10 000 tasodifiy son × 4 til — o'rtacha < 0.05 ms (JDK), maksimum < 2 ms.
13. Butun son ↔ so'z: 1..10 000 dagi har son uchun `words` bo'sh emas, ikki bo'sh joy yo'q, oxirida bo'sh joy yo'q.

**Qabul mezonlari:** testlarning 100% o'tadi; yuqoridagi 12 soxta namunada 0 ta ko'rinish; `showNumberWords` asosiy oqimda
< 1 ms (telefon); APK +≤ 8 KB; linguist o'zbekcha (yangi alifbo) va ruscha 50 sonli jadvalni tasdiqlaydi.

**Xavflar:** yangi alifbodagi son nomlari imlosi (`töqqiz`, `öttiz`, `söm`) — rasmiy imlo qoidalari chiqqach tekshirish (linguist);
"yuz/bir yuz" uslubi — hujjat turiga qarab farq qiladi (shuning uchun ikki rejim); takliflar qatori 360dp da uzun so'zlar sig'maydi
(kichraytirish + `…`; to'liq matn bosilganda baribir yoziladi); kasr ajratgich `.` sana bilan adashishi — butun qism ≥ 100 sharti.

---

#### F2 · ★ O'zbekcha emoji taklifi (`EmojiKeywords`)

**Nima qiladi.** Yozilayotgan so'z (yoki bitta bo'sh joydan oldingi so'z) emoji kalit so'ziga aynan mos kelsa, takliflar qatorining
**3-o'rni** (o'ng) emoji bilan almashadi. Bosilsa: so'z yozilayotgan bo'lsa — `so'z ❤️`, bo'sh joydan keyin — `❤️`.
1. Telegram: `Rahmat` → o'ngda 🙏 → `Rahmat 🙏`.
2. `tuğilgan kuning bilan` … `tabriklayman` → 🎉; `yurak` → ❤️; `kulgi` / `haha` → 😂.
3. Eski alifboda yozsa ham: `o'pdim` (kalit `öpdim`) → 😘 (`Lang.canonical` eski → yangi).
4. Ўзбекча: `раҳмат` → 🙏 (kirill so'z `Transliterator.convert` bilan lotinga o'girilib, uz jadvalidan); Русский: `спасибо` → 🙏; English: `fire` → 🔥.
5. Yaqinda ishlatilgan emoji ustun: `yurak` → foydalanuvchi oxirgi 32 emojisida 💙 bo'lsa — 💙 (❤️ emas).

**Sof klass** `EmojiKeywords` (Android'siz):
```java
final class EmojiKeywords {
    static EmojiKeywords load(InputStream in) throws IOException;   // tartiblangan String[] keys / String[] vals (HashMap emas — xotira)
    String[] lookup(String canonicalKey, int n, EmojiData.Filter filter, List<String> recents); // bo'sh massiv — yo'q
    int size();
}
```
`Predictor` ga: `public EmojiKeywords emojiKw; public EmojiData.Filter emojiFilter; public List<String> emojiRecents;`
va `public String emojiFor(Context c)` — so'z = `c.prefix` (≥ 2 harf) yoki prefiks bo'sh bo'lsa `c.prev1` (faqat matn oxiri aynan
`so'z + bitta bo'sh joy` bo'lsa — `Context` ga `boolean oneSpaceAfterPrev` qo'shiladi); kalit = `lang.canonical(so'z)`, uzc'da
avval `Transliterator.convert`; qo'pol so'z (`rejected`) — null. `predict()` o'zgarmaydi.

**Ma'lumot manbai va generator:**
- Unicode CLDR `common/annotations/{uz,ru,en}.xml` (faqat `annotations`, `annotationsDerived` emas) — **Unicode License v3**
  (erkin, atributsiya talab qilinadi). Reliz tegi va SHA-256 `build_lang.py` uslubida qayd etiladi.
  https://github.com/unicode-org/cldr/tree/main/common/annotations
- `tools/emoji_kw_extra_{uz,ru,en}.txt` — o'zimiz tuzgan suhbat so'zlari (uz ~80: `rahmat 🙏`, `salom 👋`, `tabriklayman 🎉`,
  `tuğilgan 🎂`, `haha 😂`, `sevaman ❤️`, `zör 🔥`, `mayli 👌`, `özbekiston 🇺🇿`, `çoy 🍵`…; ru/en ~40) — loyiha litsenziyasi.
- `tools/build_emoji_kw.py <cldr_annotations_dir> app/src/main/assets/emoji.txt app/src/main/assets/` →
  `emoji_kw_uz.txt`, `emoji_kw_ru.txt`, `emoji_kw_en.txt`. Format: `# manba, litsenziya, tag, sha256` + `kalit<TAB>e1 e2 e3`, kalit
  bo'yicha tartiblangan (Java `String.compareTo` tartibi). Qoidalar: faqat `emoji.txt` dagi emojilar (Unicode 15, D-017);
  apostroflar `ʻ ‘ ’ \` '` → `'`, so'ng eski → yangi alifbo (`build_dict.py` dagi funksiya qayta ishlatiladi, yangi yozilmaydi);
  ko'p so'zli kalit — so'zlarga bo'linadi; < 2 harf va raqamli kalit — yo'q; > 20 emojiga tegishli kalit (umumiy: `yuz`, `qöl`,
  `odam`, `belgi`) va stop-ro'yxat (`va bu ha yöq bir uçun bilan ham`…) — tashlanadi; tartib: extra → tts nomi kalitga teng →
  `emoji.txt` tartibi; har kalitga ≤ 3 emoji. Hajm: har til ≤ 150 KB (APK'da siqilgan ~40–50 KB).
- `Lang` ga `final String emojiKw` (uz: `emoji_kw_uz.txt`, uzc: `emoji_kw_uz.txt`, ru/en o'zinikini); `LanguagePack.load` uni
  ixtiyoriy yuklaydi (xatosi alohida, boshqalariga ta'sir qilmaydi), `loadLight` — **yuklamaydi** (imlo tekshiruviga kerak emas).

**Android'ga ulanish (`AlifboIME`):**
- Yuklash oqimidagi `EmojiData.Filter filter` (~206-qator) `volatile emojiFilter` maydoniga ham saqlanadi.
- `updateSuggestions()` oxirida (510-qator o'rniga): `String[] s = predictor.predict(...)`; `predictor.emojiKw = lp.emojiKw;
  emojiFilter; emojiRecents = recentEmojis()`; `String e = predictor.emojiFor(c)`; `e != null` bo'lsa `s` uzunligi 3 ga to'ldirilib
  `s[2] = e`; `setSuggestions(s)`.
- `onPick(word)` boshida: `if (EmojiData.isEmoji(word)) { pickEmoji(word); return; }`. Yangi `pickEmoji(e)`: joriy so'z bo'lsa —
  `learnCurrentWord()` (so'z odatdagidek o'rganiladi), keyin `commitText(" " + e)`; bo'lmasa `commitText(e)`; `canRememberEmoji()`
  bo'lsa `EmojiRecents.add`; `endChain(false)`, `expectJump = true`, `updateSuggestions()`. Emoji **o'rganilmaydi** (`personal.learn` yo'q).
- `onHide(word)` boshida: `if (EmojiData.isEmoji(word)) return;` (emoji shaxsiy lug'atda yashirilmaydi).
- `SetupActivity` "Manbalar" matniga: `• Unicode CLDR emoji izohlari — Unicode, Inc. (Unicode License v3)`.
- **Sozlama yo'q** (ataylab — F3 bilan `Settings`/`SetupActivity` to'qnashmasin; "Takliflar" o'chsa emoji ham o'chadi). Shikoyat bo'lsa 1.4.x da alohida almashtirgich.

**Maxfiylik:** yangi o'qish yo'q (`Context` allaqachon o'qilgan 100 belgidan); `EmojiRecents` faqat o'qiladi (saralash uchun) va
tanlanganda mavjud D-018 qoidasi bilan yoziladi. Yangi saqlash turi yo'q. Takliflar o'chiq maydonlarda (parol, email, URL) chaqirilmaydi.
Qo'pol so'z — emoji ham yo'q.

**Testlar** (`tests/EmojiKeywordsTest.java`; `run_tests.sh` da `CORE` ga `$K/EmojiKeywords.java $K/EmojiData.java` qo'shiladi):
1. Fayl tartibi: har qo'shni juftda `keys[i-1].compareTo(keys[i]) < 0` (3 til).
2. Har kalit `Lang.<til>.canonical(kalit)` ga teng (idempotent — generator va runtime bir xil ko'rinish).
3. Har emoji `emoji.txt` da bor; har kalitda 1–3 emoji.
4. `lookup("yurak")` → birinchisi ❤️ (yoki `❤️` ning fully-qualified shakli); `lookup("rahmat")` → 🙏; `lookup("haha")` → 😂.
5. Eski alifbo: `Lang.UZ.canonical("o'pdim")` kaliti topiladi; `"O'PDIM"` (katta harf) ham.
6. uzc: `Predictor.emojiFor` `раҳмат` → 🙏; ru `спасибо` → 🙏; en `fire` → 🔥.
7. Umumiy so'z filtri: uz lug'atining eng chastotali 200 so'zidan ≤ 5% emoji oladi (`va`, `bu`, `men`, `yuz`, `bir` — yo'q).
8. `recents = [💙]` bo'lsa `lookup("yurak")` → 💙 birinchi; `filter` ❤️ ni rad etsa → keyingisi.
9. `emojiFor`: prefiks `yu` (2 harf, kalit emas) → null; prefiks bo'sh, matn `yurak ` → ❤️; matn `yurak  ` (2 bo'sh joy) yoki `yurak, ` → null.
10. Qo'pol so'z (blocklist xeshi bor test so'zi) → null.
11. Yuklash < 40 ms (JDK), `lookup` o'rtacha < 0.02 ms; xotira (`Runtime` farqi) < 1.5 MB bitta til.
12. `LanguagePack.loadLight` da `emojiKw == null`; `load` da fayl yo'q bo'lsa — `null`, qolgan qismlar ishlaydi.
13. `predict()` natijasi `emojiKw` qo'yilganda ham o'zgarmaydi (mavjud `PredictorTest` lar o'tadi).

**Qabul mezonlari:** 40 ta qo'lda tanlangan uz suhbat so'zidan (extra fayldan tashqari, CLDR'dan) ≥ 85% top-1 emoji mos (testdagi
kutilgan ro'yxat); top-200 so'zda ≤ 5% emoji; `updateSuggestions` vaqti oshishi < 0.3 ms; APK +≤ 160 KB; uz/ru/en uchun fayllar
mavjud, uzc uz faylini ishlatadi.

**Xavflar:** CLDR o'zbekcha kalitlari eski lotinda va ba'zan g'alati (`tirjaygan`) — extra ro'yxat bilan to'ldiriladi; kalit-so'z
to'qnashuvi (`yuz` = 100 va yuz) — umumiylik filtri; 3-taklif yo'qoladi — faqat aynan mos so'zda; Android 5–6 da glif yo'q emoji —
`emojiFilter` (emoji yuklanmagan bo'lsa — emoji taklifi yo'q); CLDR atributsiyasi unutilmasin (litsenziya talabi).

---

#### F3 · Klaviatura o'lchami S/M/L/XL (`KeySize`)

**Nima qiladi.** Sozlash ekranining "Körinişi" bo'limida "Klaviatura ölçami: Örta" qatori → tanlash oynasi: Kiçik · Örta · Katta ·
Juda katta. Qator balandligi va harf o'lchami birga kattalashadi; Katta/Juda katta'da harflar qalin, Juda katta'da burchakdagi kichik
belgilar yashirin (o'qish oson). Klaviatura ekranning yarmidan oshmaydi; landshaftda Örta'dan kattalashmaydi.
1. Buvisi (ko'zi past, 5.5" telefon) — Juda katta: harf qatori 52 → 68dp, qalin, burchak belgilarisiz.
2. Kichik ekran (Android 5, 640dp) — Juda katta tanlansa ham ≤ 50% ekran (avtomatik cheklanadi).
3. Tez yozuvchi, katta telefon — Kiçik: ilova kontentiga ko'proq joy.
4. Landshaft — har qanday daraja ≤ Örta (aks holda ilova ko'rinmay qoladi).
5. Emoji paneli va tahrirlash sahifasi ham shu balandlikda (D-019 — oyna sakramaydi).

**Sof klass** `KeySize` (Android'siz):
```java
final class KeySize {
    static final int S = 0, M = 1, L = 2, XL = 3, DEFAULT = M;
    static float scale(int level);                       // 0.85 / 1.0 / 1.15 / 1.30; noma'lum → 1.0
    static float effectiveScale(int level, float screenHeightDp, boolean landscape, boolean numberRow);
                                                          // portret: (44 + keyboardHeightDp) ≤ 0.5·ekran; landshaft: ≤ 1.0; pastki chegara 0.75
    static float rowDp(float s);                          // 52·s
    static float numberRowDp(float s);                    // 42·s
    static int keyboardHeightDp(float s, boolean numberRow); // round(4·52·s + (numberRow ? 42·s : 0) + 8)
    static float labelScale(int level);                   // 0.92 / 1.0 / 1.15 / 1.30
    static boolean bold(int level);                       // level ≥ L
    static boolean cornerHints(int level);                // level < XL
    static String name(int level);                        // "Kiçik", "Örta", "Katta", "Juda katta"
}
```

**Android'ga ulanish:**
- `KeyboardView`: `ROW_DP`/`NUMBER_ROW_DP` konstantalari instance maydonlarga (`rowDp`, `numberRowDp`), yangi
  `void setKeySize(float scale, float labelScale, boolean bold, boolean hints)` → `requestLayout()`; `onMeasure` (160-qator), qator
  og'irligi (203), harf o'lchami (313 — `size × labelScale`, mavjud kichraytirish sikli saqlanadi), `hintPaint` faqat `hints` bo'lsa,
  `bold` — `Typeface.DEFAULT_BOLD`. `CURSOR_STEP_DP`, `DEL_STEP_DP`, `ONE_HAND_WIDTH` **o'zgarmaydi** (D-034).
- `AlifboIME.onStartInputView` (~394, `setPreview` yonida): `int lv = prefs.getInt(Settings.KEY_SIZE, KeySize.DEFAULT)`;
  `float s = KeySize.effectiveScale(lv, heightDp, landscape, nr)` (`getResources().getDisplayMetrics()`, `Configuration.orientation`
  — API 1); `view.setKeySize(s, KeySize.labelScale(lv), KeySize.bold(lv), KeySize.cornerHints(lv))`. Emoji paneli balandligi mavjud
  hisob orqali (ikkala View o'lchami yig'indisi) — `EmojiView` o'zgarmaydi; tekshirish kerak.
- `Settings`: `static final String KEY_SIZE = "key_size";` (int, standart 1). ARCHITECTURE "Fayl formatlari" — `sozlamalar` ro'yxatiga.
- `SetupActivity` "Körinişi": mavzu qatori kabi bitta qator + tanlash oynasi (4 variant); tanlangach `Toast` "Klaviaturani oçib köring".

**Maxfiylik:** faqat bitta int sozlama (SharedPreferences, `allowBackup=false`). Yangi o'qish/saqlash yo'q. DECISIONS — faqat qaror (D-038).

**Testlar** (`tests/KeySizeTest.java`; `run_tests.sh`: `javac $K/KeySize.java tests/KeySizeTest.java`; `UiTest` ga qo'shimcha):
1. `scale`: 0.85/1.0/1.15/1.30; `scale(-1)`, `scale(9)` → 1.0.
2. `keyboardHeightDp(1.0, true)` = 258 (hozirgi o'lcham bilan aynan — regressiya yo'q); `(1.0, false)` = 216.
3. `effectiveScale(M, 800, false, true)` = 1.0 (o'zgarmaydi).
4. `effectiveScale(XL, 800, false, true)` = 1.30 (44 + 333 ≤ 400).
5. `effectiveScale(XL, 640, false, true)` < 1.30 va `44 + keyboardHeightDp(s,true) ≤ 320`.
6. `effectiveScale(XL, 360, true, true)` ≤ 1.0 (landshaft); `effectiveScale(S, 360, true, true)` = 0.85.
7. Juda kichik ekran (`480dp`) — natija ≥ 0.75 (pastki chegara).
8. `bold`: S, M — false; L, XL — true. `cornerHints`: XL — false, qolgani true.
9. `name` 4 ta, takrorlanmaydi, yangi alifboda (`Kiçik`, `Örta`).
10. `UiTest`: uzc 12 ustunli joylashuv, 320dp kenglik, S va XL da eng uzun yorliq (`?123`, `ABC`) tugmaga sig'adi (o'lchov formulasi bilan).
11. Monotonlik: har ekran balandligi 480–1000dp uchun `effectiveScale(S) ≤ (M) ≤ (L) ≤ (XL)`.

**Qabul mezonlari:** M darajada piksel aniq hozirgi ko'rinish (258dp + 44dp); XL portretda ≤ 50% ekran; landshaftda ≤ M;
emoji paneli/tahrirlash sahifasi bilan almashganda oyna balandligi o'zgarmaydi (qo'lda — TESTING.md: Android 5, 8, 15 emulyatori);
TalkBack nomlari o'zgarmaydi; APK +≤ 3 KB.

**Xavflar:** `KeyPopupView` (bosilgan harf ko'rinishi va variantlar oynasi) tugma o'lchamiga bog'liq joylari — tekshirish; bir qo'l
rejimi (⇄ ⤢ doiralari 56dp gacha); landshaft o'lchami; sozlama o'zgargach klaviatura qayta ochilguncha eski o'lcham (qabul qilinadi).

---

**Keyingi navbat (1.4.x / 1.5.0):**
- 2026-10-26 · ★ Rasmiy sana/tartib son so'z bilan (`NumberWords` kengaytmasi): `26.10.2026` → `2026-yil 26-oktabr`, `5-` → `beşinçi` — foyda 3/5, murakkablik 1/5 — rasmiy xat, ariza — raqobatchi: Gboard/SwiftKey/Samsung: yo'q
- 2026-10-26 · Emoji panelida qidiruv → **1.6.0 rejasi F3** (murakkablik 3 → 2: qidiruv qatori — takliflar qatorining yangi holati, oyna balandligi o'zgarmaydi) (F2 ning `EmojiKeywords` jadvali bilan; qidiruv qatori klaviatura tugmalaridan to'ldiriladi) — foyda 3/5, murakkablik 3/5 — Telegram foydalanuvchilari — raqobatchi: Gboard: bor, SwiftKey: bor, HeliBoard: yo'q
- 2026-10-26 · ★ Qo'shimcha (affiks) takliflari — **yangi dalil:** 1.3.0 da `UzMorph` (o'zak + qo'shimcha zanjiri) allaqachon yozilgan, murakkablik 3 → **2** — foyda 4/5 — barcha o'zbek foydalanuvchilar — raqobatchi: hech kimda yo'q
- 2026-10-26 · ★ Tinish belgisi maslahati (`PunctHints`, `lekin/çunki` oldida vergul, `-mi` → `?`) — foyda 3/5, murakkablik 2/5 — rasmiy xat, o'quvchilar — raqobatchi: Gboard: faqat Gemini Nano (flagman, o'zbekcha yo'q)
- 2026-10-26 · Matn kengaytgich (`hrm` → `Hurmatli`) — foyda 4/5, murakkablik 2/5 — **yangi saqlash turi** (DECISIONS + shifrlash) — raqobatchi: Gboard/SwiftKey/HeliBoard: bor

**Rad etilgan (2026-10-26, 1.4.0 tahlili):**
- Ekran kontekstidan AI takliflar (Samsung "Now Nudge", Gboard ekran o'qish) — ekran matnini o'qish + server/katta model (D-001, QAT'IY QOIDA 4). Muqobil: yo'q.
- Suzuvchi klaviatura (HeliBoard 4.0) — foyda 2/5, murakkablik 4/5 (IME oynasi insets, Android 5–15 farqlari); asosiy auditoriyaga kam foyda — keyinga.
- Bufer tarixida fayl/rasm (HeliBoard 4.0) — bufer o'qiladi (D-022), yangi dalil yo'q.
- Swipe ML modeli (FUTO) — tayyor model tashqi (kutubxona/hajm), o'zimiz yozish — 5/5 murakkablik (mavjud "SHARK2" g'oyasi o'z joyida).

### 2026-10-26 (1.5.0 rejasi — ilmiy asosli)

Foydalanuvchi so'rovi: "ilmiy yangiliklarni klaviaturaga moslashtirish". Mezon: kuchli ilmiy asos va **o'lchanadigan** natija ×
sezilarli foyda × o'zbek/yangi alifbo uchun noyoblik × past xavf × mantiq Android'siz sof klassda × fayllar ajralgan.
Hammasi oflayn, ruxsatsiz, kutubxonasiz, minSdk 21; qo'shimcha xotira ≤ 2 MB, APK ≤ +300 KB.

**Ilmiy tadqiqot (WebSearch 2026-10-26; raqamlar — maqola annotatsiyasi yoki tasdiqlangan ikkilamchi manbadan):**

| # | Maqola | Asosiy natija | Bizga moslash | Oflayn/kichik |
|---|---|---|---|---|
| 1 | Goodman, Venolia, Steury, Parker — *Language Modeling for Soft Keyboards*, AAAI/IUI 2002 ([MSR](https://www.microsoft.com/en-us/research/?p=152579), [TR-2001-118](https://www.microsoft.com/en-us/research/wp-content/uploads/2016/02/tr-2001-118.pdf)) | til modeli + tegish modeli birga: xato **1.67–1.87 baravar** kam | F2: chegara yaqinidagi bosishda eng ehtimolli harf | ha — harf n-gram jadvali |
| 2 | Gunawardana, Paek, Meek — *Usability Guided Key-Target Resizing for Soft Keyboards*, IUI 2010 ([DOI 10.1145/1719970.1719986](https://doi.org/10.1145/1719970.1719986)) | "langar"li (anchored) ko'rinmas chegara — avvalgi usullardan kam xato va foydalanuvchi xohlagan harfni doim yoza oladi (raqamlar to'liq matnda, PDF o'qilmadi) | F2: tugma markazi doim o'sha harf | ha |
| 3 | Fowler, Partridge, Chelba, Bi, Ouyang, Zhai — CHI 2015 ([Google](https://research.google/pubs/effects-of-language-modeling-and-its-personalization-on-touchscreen-typing-performance/)) | so'z xatosi: modelsiz **38.4% → 5.7%** (tegish + til modeli) → **4.6%** (til modelini shaxsiylashtirish) | F2 va F3 asosi; simulyator usuli — bizning oflayn baholash | ha (simulyatsiya) |
| 4 | Henze, Rukzio, Boll — CHI 2012, Best Paper ([PDF](https://www.uni-ulm.de/fileadmin/website_uni_ulm/iui.inst.100/1-hci/hci-paper/2012/2012-henze_observational.pdf)) | 47.8 mln bosish: tizimli siljish; siljishni tuzatish funksiyasi — xato **−9.1%**, tezlik **+2.2%** | F2: sessiya siljishi (qator bo'yicha) | ha — 8 ta son |
| 5 | Sivek, Riley — *Spatial model personalization in Gboard*, 2022 ([arXiv 2209.11311](https://arxiv.org/abs/2209.11311)) | qurilmada, oxirgi ≤ 800 bosish, 7 klaster, faqat o'rtacha siljish (kovariatsiya foyda bermadi); WMR −0.5…−1.9%, WPM +0.2…+0.6%; σ = 0.40–0.55 | F2: σ va klaster soni (qatorlar), shaxsiy kovariatsiya — yo'q | ha |
| 6 | Weir, Pohl, Rogers, Vertanen, Kristensson — *Uncertain text entry on mobile devices*, CHI 2014 ([eprints](https://eprints.gla.ac.uk/89637)) | GP tegish modeli + til modeli: belgi xatosi **7% gacha** kam (bazaga nisbatan) | GP o'rniga oddiy Gauss (5-qator bo'yicha yetarli) | GP — og'ir, rad |
| 7 | Náplava, Straka, Straňák, Hajič — *Diacritics Restoration Using Neural Networks*, LREC 2018 ([ACL L18-1247](https://aclanthology.org/L18-1247)) | 12 til; lug'at va kontekstli baza modellari — kuchli bazalar (neyron model kontekstli baza xatosini 24–83% kamaytiradi) | F1: "lug'at + bigram kontekst" bazasi — neyronsiz, bizga yetarli birinchi qadam | ha (neyron — rad) |
| 8 | UzbekTagger, 2023 ([arXiv 2301.12711](https://arxiv.org/pdf/2301.12711)); Acta TTPU 2023 — lotin o'zbek imlo xatolari, asosan **oʻ/gʻ va x/h** adashishi ([acta.polito.uz/209](https://acta.polito.uz/index.php/journal/article/view/209)) | o'zbek lotin matnida apostrof turlari va tushib qolishi — asosiy muammo | F1: skelet sinflari (o/ö, g/ğ, x/h, ʼ) | ha |
| 9 | Brants, Popat, Xu, Och, Dean — *Large LMs in MT* (Stupid Backoff), EMNLP 2007 ([Google](https://research.google/pubs/large-language-models-in-machine-translation/)) | sodda backoff katta ma'lumotda Kneser-Ney sifatiga yaqinlashadi, hisob arzon | F3: tri → bi → uni ball (normallashtirishsiz) | ha |
| 10 | Kuhn, De Mori — *A Cache-Based Natural Language Model*, IEEE TPAMI 1990 (DOI 10.1109/34.56193); Goodman — *A Bit of Progress in LM*, 2001 ([arXiv cs/0108005](https://arxiv.org/abs/cs/0108005)) | kesh (yaqinda ishlatilgan so'zlar) — kichik/o'rta ma'lumotda eng foydali perplexity kamaytirish usuli | F3: shaxsiy so'z/iboralardagi mavjud `last` (yangi saqlashsiz) | ha |
| 11 | Trnka, McCoy — *Evaluating Word Prediction: Framing Keystroke Savings*, ACL 2008 ([P08-2066](https://aclanthology.org/P08-2066/)) | KSR metrikasi va uning yuqori chegarasi | F1/F3 oflayn baholash metrikasi | — |
| 12 | Tantuğ — turkcha lug'atsiz bashorat (harf n-gram + K-best Viterbi), IEEE Trans. Consumer Electronics 2010 ([ITU](https://research.itu.edu.tr/en/publications/a-probabilistic-mobile-text-entry-system-for-agglutinative-langua/)) | agglyutinativ tilda harf n-gram lug'atli usuldan **+33%** | F2 `LetterModel` — lug'atda yo'q qo'shimchali shakllarda ham ishlaydi | ha |
| 13 | Palin, Feit, Kim, Kristensson, Oulasvirta — MobileHCI 2019, 37 370 kishi ([PDF](https://www.pokristensson.com/pubs/PalinEtAlMobileHCI2019.pdf)) | o'rtacha 36.2 WPM, 2.3% tuzatilmagan xato; avtotuzatish tezlik bilan musbat, so'z bashorati — manfiy korrelyatsiya | bashorat **arzon** bo'lishi kerak: noto'g'ri taklif vaqt oladi → qat'iy chegaralar (RATIO, langar) | — |
| 14 | Bast, Hertel, Mohamed — *Tokenization Repair*, CoNLL 2021 ([ACL](https://aclanthology.org/2021.conll-1.22)); Mott, Wobbrock — Smart Touch (CHI 2016) / Cluster Touch (CHI 2019, aniqlik +14.65% motor qiyinchiligi bo'lganlarda) | bo'sh joy xatolari; harakat qiyinchiligi bo'lganlar uchun tegish | keyingi navbat | — |

O'zbek tili bo'yicha 2023–2026: neyron/ML imlo yoki bashorat modeli **topilmadi** — qoidaga/lug'atga asoslangan ishlar (UZMORF,
Imlogo.uz, IEEE EDM 2024 — o'zbek tinish belgilari uchun qoidaga asoslangan usul, "oldin ish yo'q" deydi). Ya'ni ochiq raqobat — yo'q.

**Raqobatchilar (shu yo'nalishlarda):** Gboard — fazoviy model va uni shaxsiylashtirish bor (Sivek & Riley 2022), o'zbek yangi
alifbosi yo'q, apostrofsiz o'zbekcha tiklash — tekshirilmadi; SwiftKey/Samsung — yopiq, tegish modeli haqida ochiq ma'lumot yo'q;
HeliBoard (AOSP asosi) — tuzatishda tugma yaqinligi bor, ko'rinmas chegara va shaxsiylashtirish — topilmadi; Yandex — o'zbek
kirill/lotin joylashuvi, apostrofsiz tiklash — topilmadi. **Bizning ustunlik:** F1 — o'zbekcha (lotin + kirill) va yangi alifbo uchun
hech kimda yo'q; F2/F3 — Gboard darajasidagi ilmiy usullar, lekin ochiq, internetsiz va eski telefonda.

**Tanlov:**

| # | Funksiya | Foyda | Murakkablik | Noyob | Sof klass | O'lchanadigan maqsad |
|---|---|---|---|---|---|---|
| F1 | ★ Apostrofsiz yozuvni tiklash | 5 | 2 | ★ | `SkeletonIndex` | ta'sirlangan so'zda top-1 ≥ 85%, top-3 ≥ 95%; yolg'on taklif ≤ 0.5% so'z |
| F2 | Ehtimoliy tegish (ko'rinmas chegara) | 4 | 3 | — (Gboard: bor) | `TouchDecoder`, `LetterModel` | simulyatsiyada belgi xatosi (CER) ≥ 15% kam (σ = 0.45) |
| F3 | Kontekstli to'ldirish + yaqinda ishlatilganlik | 4 | 3 | — | `ContextRanker` | uz: 2 harfdan to'ldirish top-3 ≥ +3 pp, KSR ≥ +1.5 pp; ru/en regressiyasiz |

**Fayllar xaritasi — parallel yozish:**

| Fayl | F1 | F2 | F3 | Izoh |
|---|---|---|---|---|
| yangi sof klass + test | `SkeletonIndex`, `SkeletonIndexTest` | `TouchDecoder`, `LetterModel`, `TouchDecoderTest`, `LetterModelTest` | `ContextRanker`, `ContextRankerTest` | to'qnashuv yo'q |
| baholash vositasi (`tests/`, `run_tests.sh` ga KIRMAYDI — `SpellEval` kabi) | `RestoreEval` | `TouchEval` | `PredictEval` | |
| `tools/`, assets | — | `build_letter_lm.py`, `{uz,uzc,ru,en}_letters.txt` | `build_ngrams.py`, `lang_uzc.py`, `lang_ruen.py` (+`=N`, 16 davom), `*_ngrams.txt` qayta | |
| `Predictor` | yangi `restorations()` + `predict()` da `fixMixed` dan keyin 4 qator, `use()` 1 qator | — | `predict()` 179–202-qatorlar → `ContextRanker`, `use()` 1 qator | birlashtirish: F1 → F3 |
| `Suggester` | `keyAt(i)`, `freqAt(i)` (oxiriga) | — | `totalFreq()` (oxiriga) | faqat qo'shish |
| `LanguagePack` | `skel` maydoni + `load` da qurish (uz/uzc) | `letters` maydoni + `load` da yuklash | — | turli qatorlar |
| `Lang` | — | `lettersFile()` metodi (konstruktor o'zgarmaydi) | — | |
| `NgramModel`, `PersonalWords`, `PersonalPhrases` | — | — | ✔ (accessorlar) | |
| `KeyboardView`, `Settings`, `SetupActivity`, `AlifboIME` | — | ✔ | — | F1/F3 Android qismiga tegmaydi |
| `run_tests.sh` | +2 | +3 | +2 | faqat qo'shish |
| `docs/` | ✔ | ✔ | ✔ | har agent o'z bandi |

F1 va F3 bitta faylda (`Predictor`) turli metodlarda — tartib F2 ∥ (F1 → F3). Versiya 1.5.0, `versionCode 13`, DECISIONS
D-039…D-041 — **koordinator** yozadi. Har biridan keyin `tester` + `privacy-guard`; F1 va F3 — `linguist` ham.

---

#### F1 · ★ Apostrofsiz yozuvni tiklash (`SkeletonIndex`)

**Nima qiladi.** Ko'p o'zbeklar apostrofsiz yozadi (`togri`, `ozbek`, `yoq`, `mano`) yoki x/h ni adashtiradi (`xayot`); Ўзбекча
yozuvchilar rus klaviaturasi odati bilan ў қ ғ ҳ siz yozadi (`кандай`, `булади`). Yozilgan so'zning "skeleti" (o/ö, g/ğ, s/ş, c/ç, x/h
farqisiz, ʼ siz) lug'atdagi so'z skeletiga teng bo'lsa — to'g'ri shakl **taklif** qilinadi (D-013: hech qachon o'zi almashtirmaydi).
1. `togri` → o'rtada qalin `töğri` (hozir `tori` chiqadi — 2 tahrir, D-014 yetmaydi).
2. `Ozbekiston` → `Özbekiston`; yozish paytida `ozbekis` → takliflarda `Özbekiston`, `Özbekistonda`.
3. `yoq` (lug'atda 24) → `yöq` (2177) yon joyda — variant ≥ 20× ko'p.
4. `mano` → `maʼno`, `xayot` → `hayot`, `tugilgan` → `tuğilgan`.
5. Ўзбекча: `кандай` → `қандай`, `булади` → `бўлади`, `хам` → `ҳам`.

**Ilmiy asos va chetlanish.** Diakritika tiklash (Náplava 2018 — "lug'at + kontekst" bazasi; turkcha deasciifier) — biz neyron
modelsiz, faqat lug'at chastotasi + mavjud bigram bilan (baza usul), chunki u 124k so'zli lug'atimiz bilan bepul va shaffof.
O'zbek lotin xatolari tadqiqoti (Acta TTPU 2023, UzbekTagger 2023) — oʻ/gʻ va x/h asosiy. Linguist yozuvi (2026-10-24, "skelet")
va `UzMorph.skeletonPair` (imlo tekshiruvida bor) shu g'oyani klaviaturaga olib keladi. **D-014 bilan farqi:** masofa 2 rad etilgan
(nomzodlar 30×); bu yerda nomzodlar faqat skelet sinfi ichida (o'rtacha 1–3 so'z) — tezlik va yolg'on tuzatish xavfi oshmaydi.

**Sof klass** (Android'siz):
```java
final class SkeletonIndex {
    static String of(String key, String langId);        // uz: ö→o ğ→g ş→s ç→c x→h, ' va ʼ o'chadi; uzc: ў→у қ→к ғ→г ҳ→х, ъ o'chadi; boshqa til → key
    static SkeletonIndex build(Suggester d, String langId); // faqat skeleti o'zidan farqli so'zlar; int[] tartib (skelet bo'yicha), String obyektlarisiz
    int size();
    List<String> exact(String typedKey, int n);          // skeleti aynan teng, chastota (f > 0) bo'yicha; typedKey ning o'zi kirmaydi
    List<String> prefix(String typedKey, int n);         // skeleti typedKey skeleti bilan boshlanadigan (to'ldirish)
}
```
`Suggester` ga paket-ichki `String keyAt(int i)` (norm ko'rinish) va `int freqAt(int i)`.

**Qaror qoidasi** (`Predictor.restorations(Context c, int n)`, faqat `correct` yoqiq, til uz/uzc, prefiks ≥ 2 harf):
- `f0` = yozilgan shaklning lug'at chastotasi (yo'q — 0), shaxsiy `count ≥ 2` bo'lsa — **tiklanmaydi** (foydalanuvchi ataylab yozadi).
- `exact`: eng yaxshi variant `fv ≥ 1` (korpusda uchragan, D-015 ruhi) va (`f0 == 0` yoki `fv ≥ RATIO·f0`, `RATIO = 20`).
  Bigram: `base.next(prev1)` da variant bo'lsa `fv ×5`, yozilgan shakl bo'lsa — tiklanmaydi. Ko'pi bilan 2 variant.
- `prefix` (so'z hali yozilmoqda): yozilgan prefiksning korpusda uchragan davomi bo'lmasa yoki skelet davomi undan ≥ RATIO× ko'p.
- Joyi: `fixMixed` dan keyin, `corrections()` dan oldin (`togri` → `töğri` birinchi, `tori` keyin). Qo'pol/yashirilgan — `rejected()`.
  Ko'rinish — mavjud `display()` (`Togri` → `Töğri`). Tanlansa — oddiy `onPick` (to'g'ri shakl o'rganiladi).

**Ma'lumot:** yangi assets yo'q — indeks `LanguagePack.load` da (fon oqimi) lug'atdan quriladi; `loadLight` — qurmaydi (imlo
tekshiruvida keyinroq). Xotira: `int[]` (≤ 124k) + skelet `char[]` ≈ ≤ 1.5 MB; qurish ≤ 300 ms (JVM), telefonda fonda.

**Maxfiylik:** yangi o'qish yo'q (mavjud `Context`), yangi saqlash yo'q; parol/texnik maydonlarda takliflar baribir o'chiq.

**Testlar** (`tests/SkeletonIndexTest.java`):
1. `of`: `töğri→togri`, `maʼno→mano`, `ma'no→mano`, `xayot→hayot`, `şahar→sahar`, `çoy→coy`; ru/en — o'zgarmaydi.
2. uzc `of`: `ўқиш→укиш`, `ҳам→хам`, `маъно→мано`, `ғалаба→галаба`.
3. Haqiqiy uz lug'ati: indeks skelet bo'yicha tartiblangan (har qo'shni juft), `size() > 0`, har yozuvning skeleti o'zidan farqli.
4. `exact("togri")[0] = töğri`; `exact("yoq")[0] = yöq`; `exact("ozbekiston")[0] = özbekiston`; `exact("hayot")` — bo'sh (o'zi to'g'ri).
5. `Predictor`: `Togri` → birinchi `Töğri`; `yoq` → `yöq` takliflarda; `ozbekis` → `Özbekiston` top-3 da.
6. Yolg'on yo'q: uz top-1000 so'zdan (diakritikasiz) ≤ 1% tiklash oladi; aniq: `ota, bor, kel, son, bola, xat` — yo'q.
7. Shaxsiy `yoq` count 2 → tiklanmaydi; count 1 → tiklanadi.
8. `correct = false` → hech narsa; ru/en paketi → `restorations` bo'sh.
9. Bigram: soxta `NgramModel` da `prev1 → yoq` bo'lsa tiklanmaydi; `prev1 → yöq` bo'lsa birinchi.
10. Chastotasi 0 (faqat hunspell) variant — taklif qilinmaydi.
11. Blocklist (soxta xesh) variant — yo'q.
12. uzc: `кандай → қандай`, `булади → бўлади` (haqiqiy uzc paketi).
13. Tartib: `fixMixed` natijasi bor bo'lsa u birinchi; `corrections()` nomzodlari tiklanishdan keyin, takrorlanmaydi.
14. Tezlik: `exact`/`prefix` o'rtacha < 0.05 ms, maksimum < 1 ms; `build` < 300 ms, xotira < 1.5 MB (JVM).
15. Mavjud `PredictorTest`, `CorrectorTest`, `LanguagePackTest`, `PredictorFallbackTest` — o'zgarishsiz o'tadi.

**Oflayn baholash (`tests/RestoreEval.java`):** Leipzig `E:\lz\uzb_community_2017` → `Transliterator` bilan yangi lotin (uz
o'qitishda ishlatilmagan), 3 urug' × 2000 gap. (a) Har so'zdan "apostrofsiz" shakl: `ö→o, ğ→g, ʼ→""`; (b) alohida `x↔h`.
Metrikalar (Náplava 2018 dagi so'z aniqligi uslubida): ta'sirlangan so'zlar uchun to'g'ri shakl top-1/top-3 (so'z oxirida, bo'sh joydan
oldin); ta'sirlanmagan to'g'ri so'zlarga **yolg'on taklif** ulushi; prefiks rejimida KSR (Trnka & McCoy 2008). Oldin = joriy `predict()`
(`togri → tori`), keyin = F1. uzc — Leipzig o'qitishda ishlatilgani uchun faqat ma'lumot uchun (urug' bo'yicha ajratilgan 10%).
**Qabul:** top-1 ≥ 85%, top-3 ≥ 95% (to'g'ri shakli lug'atda bo'lgan so'zlar); yolg'on taklif ≤ 0.5% so'z; `predict` vaqti +< 0.2 ms;
linguist 50 ta qo'lda tanlangan misolni tasdiqlaydi.

**Xavflar:** haqiqiy juftliklar (`oq`/`öq`, `son`/`şon`, `sol`/`şol`) — RATIO + bigram; atoqli otlar (`Ozod`) — lug'atda bosh harfli
shakl bo'lsa `display()` hal qiladi; s/ş, c/ç sinfi yolg'on taklif bersa — o'lchovdan keyin olib tashlash (sozlanadigan konstanta).

---

#### F2 · Ehtimoliy tegish — ko'rinmas tugma chegarasi (`TouchDecoder` + `LetterModel`)

**Nima qiladi.** Barmoq ikki tugma chegarasiga tushsa — keyingi harf ehtimoli (joriy so'zning oldingi harflari bo'yicha) va
barmoqning sessiyadagi o'rtacha siljishi hisobga olinib, ehtimolligi yuqori harf yoziladi. Tugmaning **markaziy 70%** qismi ("langar",
Gunawardana 2010) — doim o'sha harf: foydalanuvchi istagan harfni har doim yoza oladi. Ko'rinish o'zgarmaydi.
1. `kito|` dan keyin barmoq `b` va `n` orasiga tushdi → `b` (`kitob`); markazga aniq bosilsa — `n` ham yoziladi.
2. Eski kichik telefon, Juda katta o'lcham yo'q — chekka harflar (`q`, `p`, `ö`) bosilishi aniqroq.
3. Bir qo'lda yozuvchi — barmoq doim pastga/o'ngga siljiydi; ~100 bosishdan keyin qator bo'yicha siljish tuzatiladi.
4. Parol, email, URL maydonida — o'chiq (oddiy eng yaqin tugma).
5. Foydalanuvchi o'zgargan harfni ⌫ bilan o'chirsa — shu so'z oxirigacha dekoder o'chadi (xohlaganini yozsin).

**Ilmiy asos va chetlanish.** Goodman 2002 (harf modeli + tegish modeli, xato 1.67–1.87× kam), Gunawardana 2010 (langar), Henze 2012
(siljish tuzatish −9.1% xato), Sivek & Riley 2022 (faqat o'rtacha siljish, σ 0.40–0.55, ≤ 800 bosish), Tantuğ 2010 (agglyutinativ
tilda harf n-gram). Chetlanish: so'z darajasidagi dekoder (Fowler 2015) o'rniga bitta bosish qarori — D-013 (avtomatik almashtirmaslik)
bilan mos va arzon; GP modeli (Weir 2014) — yo'q; shaxsiy siljish **faqat xotirada** (diskka saqlash — keyingi navbat).

**Sof klasslar:**
```java
final class LetterModel {                          // harf trigrami: P(c | so'zdagi oldingi 2 harf), so'z boshi belgisi bilan
    static LetterModel load(InputStream in) throws IOException;
    float[] next(CharSequence wordPrefix, String alphabet, float[] out); // yig'indisi 1; ko'rilmagan kontekst → bigram → unigram
}
final class TouchDecoder {
    static final float ANCHOR = 0.70f, SIGMA = 0.45f, LAMBDA = 0.5f; // LAMBDA va SIGMA — TouchEval bilan sozlanadi
    void setKeys(float[] cx, float[] cy, float[] w, float[] h, char[] ch, int[] row); // faqat harf tugmalari
    void setPrior(float[] p);                      // ch[] tartibida; null — dekoder o'chiq (eng yaqin tugma)
    int resolve(float x, float y, int nearest);    // langar ichida → nearest; aks holda argmax log N(x,y | μ_k+off_row, σ·w/h) + LAMBDA·log p_k, faqat 1.5 tugma enidagi qo'shnilar
    void observe(int key, float x, float y);       // so'z ⌫ siz tugaganda; qator bo'yicha o'rtacha (n ≤ 800, qisqarish n+50)
    void undoInWord(); void wordBoundary(); void resetOffsets();
    static TouchDecoder grid(Lang lang, float keyW, float keyH); // testlar va TouchEval uchun (Lang.rows/rowShift)
}
```

**Ma'lumot va generator:** `tools/build_letter_lm.py <til>` → `app/src/main/assets/<til>_letters.txt` (`<til>_words.txt` dan; og'irlik
= korpus chastotasi, chastota 0 so'zlar 1 bilan; format `# manba` + `kontekst<TAB>c:soni …`, `^` — so'z boshi). Manba — bizning
lug'at (litsenziyasi o'zgarmaydi: uz qismi GPL-3.0 hunspell — R-4 da bor). Hajm ≤ 80 KB har til; xotira ≤ 300 KB.
`Lang.lettersFile()` = `id + "_letters.txt"`; `LanguagePack.load` ixtiyoriy yuklaydi (`loadLight` — yo'q).

**Android'ga ulanish:**
- `KeyboardView`: `positionKeys` oxirida harf tugmalari geometriyasi → `decoder.setKeys` (bir qo'l rejimida ham); `startPress` da
  `ACTION_DOWN`/`POINTER_DOWN` uchun `keyAtDown(x, y)` = `keyAt` + `decoder.resolve` (faqat `CHAR` harf tugmasi, harflar sahifasi) —
  ko'rinish (preview) va tebranish hal qilingan harfga mos. `ACTION_MOVE` dagi sirpanish — oddiy `keyAt` (foydalanuvchi o'zi to'g'rilaydi).
  Yangi `void setTouchPrior(float[] p)`, `void setTouchEnabled(boolean)`; kutilayotgan bosishlar buferi ≤ 24 ta (`row, dx, dy` —
  **harf yo'q**), ⌫ da tozalanadi, so'z tugaganda `observe`.
- `AlifboIME.updateSuggestions()` — `Predictor.context(...)` hisoblangandan keyin: `lp.letters != null && touchOn && !sensitiveField
  && !technical && fieldSuggest` → `view.setTouchPrior(lp.letters.next(c.prefix, lang.alphabet, buf))`, aks holda `null`.
  `onKey(DEL)` → `view.undoInWord()`; bo'sh joy/tinish → `wordBoundary()`. `onStartInputView` — o'lcham/joylashuv o'zgarsa `resetOffsets()`.
- `Settings.TOUCH_MODEL = "touch_model"` (standart yoqiq); `SetupActivity` "Yozish" bo'limida 1 qator: `Aqlli tegiş`.

**Maxfiylik:** yangi o'qish yo'q (prefiks — mavjud 100 belgilik oynadan). **Diskka hech narsa yozilmaydi.** Xotirada: 4 qator ×
(n, Σdx, Σdy) — qaysi harf bosilgani yo'q, ketma-ketlik yo'q; parol/inkognito/`!learnField` da `observe` chaqirilmaydi; jarayon
o'lsa yo'qoladi. Yangi saqlash turi yo'q → DECISIONS faqat qaror (D-040).

**Testlar** (`tests/TouchDecoderTest.java`, `tests/LetterModelTest.java`):
1. Har tugma markazi → o'sha tugma (uz/uzc/ru/en to'ri), har qanday prior bilan.
2. Langar (70%) ichida, prior o'sha harfga 0, qo'shniga 1 bo'lsa ham → o'sha tugma.
3. `q|w` chegarasi: prior `w` ga kuchli → `w`; tekis prior → eng yaqin.
4. `prior = null` → 10 000 tasodifiy bosishda `resolve == nearest` (100%).
5. Uzoq tugma (> 1.5 en) prior 1.0 bo'lsa ham tanlanmaydi; klaviaturadan tashqari bosish — o'zgarishsiz.
6. `undoInWord()` dan keyin `wordBoundary()` gacha `resolve == nearest`.
7. `observe`: +0.2·h tizimli siljishli 300 bosish → o'rganilgan siljish ±10%; `resetOffsets` tozalaydi; n ≤ 800.
8. Manba tekshiruvi: `TouchDecoder`/`LetterModel` da `java.io.File`, `SharedPreferences`, `FileOutputStream` yo'q.
9. `LetterModel.next`: yig'indi 1 ± 1e-4 (1000 tasodifiy kontekst); ko'rilmagan kontekst → unigramga tushadi; `^` so'z boshi.
10. uz: `kito` → `b` top-1; `assal` → `o` top-1; uzc: `китo`… → `б`; ru `привe` → `т`.
11. Fayl formati (4 til): har kontekst bir marta, sonlar > 0, faqat `Lang.alphabet` harflari.
12. uzc 12 ustunli to'r (ҳ, ғ qator oxirida) — qo'shnilar to'g'ri.
13. Tezlik: `resolve` < 0.02 ms, `next` < 0.02 ms (JDK); yuklash < 30 ms, xotira < 300 KB.
14. `KeySizeLayoutTest`/`UiTest` — o'zgarishsiz o'tadi (geometriya eksporti joylashuvni buzmaydi).

**Oflayn baholash (`tests/TouchEval.java`, Fowler 2015 simulyator uslubi):** Leipzig uz-lotin 2000 gap (urug' 1), har harf uchun
bosish = tugma markazi + Gauss shovqini σ ∈ {0.35, 0.45, 0.55} tugma eni/bo'yi + tizimli siljish dy = +0.1·h (Henze 2012).
Metrika: belgi xatosi CER (eng yaqin tugma vs dekoder), so'z xatosi; tasodifiy satrlarda (parolga o'xshash, lug'atsiz) CER;
langar ichidagi bosishlarda o'zgarish ulushi. `LAMBDA` ∈ {0.3, 0.5, 0.7, 1.0}, `ANCHOR` ∈ {0.6, 0.7, 0.8} — panjara bo'yicha tanlanadi.
**Qabul:** σ = 0.45 da CER **≥ 15% nisbiy kam** (Goodman: 40–47%; biz langar va trigram tufayli konservativ); tasodifiy satrlarda CER
+≤ 3% nisbiy; langar ichida 0 o'zgarish; telefonda bosishdan ko'rinishgacha kechikish o'zgarmaydi (qo'lda, TESTING.md: Android 5, 8, 15).

**Xavflar:** "klaviatura o'zi harf tanladi" hissi — langar + ⌫ qoidasi + sozlama; noto'g'ri kalibrlangan σ (har o'lchamda tugma o'lchamiga
nisbiy); bir qo'l rejimi va `KeySize` — geometriya `positionKeys` dan; tez ikki barmoqli yozish (`POINTER_DOWN`) — har bosish alohida.

---

#### F3 · Kontekstli to'ldirish + yaqinda ishlatilganlik (`ContextRanker`)

**Nima qiladi.** Hozir `predict()` — pog'onali: kontekst bo'yicha faqat saqlangan top-8 davom, so'ng sof chastota (linguist 2026-10-24:
`Bolalar maktabga ke` → [keçikasiz, kerak, keyin], `Купи по` → [после, под, почему]). Yangi: barcha manbalar nomzodlari bitta havzada
**ball** bilan saralanadi — stupid backoff (Brants 2007) + shaxsiy model + yaqinda ishlatilganlik (kesh, Kuhn & De Mori 1990).
1. `Bolalar maktabga ke` → `keldi`/`ketdi` top-3 da (bigram/trigramda bor, top-8 dan tashqarida ham).
2. `Купи по` → `пожалуйста` top-3 da; `Can you ca` → `call`.
3. Bugun 3 marta `Dilnoza` yozildi, `Dilshod` esa oy oldin 10 marta → `Dil` → `Dilnoza` birinchi (shaxsiy `last`).
4. Gap boshi ro'yxati, tuzatish, `fixMixed`, F1 tiklash — avvalgidek birinchi (o'zgarmaydi).

**Ilmiy asos va chetlanish.** Brants 2007 (stupid backoff α = 0.4 — **maqola matnida tekshirilsin**), Goodman 2001 / Kuhn & De Mori
1990 (kesh), Fowler 2015 (shaxsiylashtirish 5.7 → 4.6% WER). Chetlanish: Kneser-Ney emas (davom sonlari kerak, ma'lumot hajmi);
kesh — yangi saqlashsiz, mavjud shaxsiy fayllardagi `last` soatidan (D-004 doirasida); D-010 o'zgarmaydi (to'liq shakllar).

**Sof klass:**
```java
final class ContextRanker {
    static final double ALPHA = 0.4, PERSONAL = 2.0, RECENCY = 0.5, TAU = 2000; // TAU — shaxsiy soat birligida
    interface Source { /* n-gram, shaxsiy, lug'at — Predictor beradi (soxta manba testlar uchun) */ }
    List<String> rank(String prev2, String prev1, String prefix, int n, Source s, Set<String> exclude);
    static double backoff(int triC, int triTotal, int biC, int biTotal, long uniF, long uniTotal); // S = tri/T3 | α·bi/T2 | α²·uni/U
}
```
Ball: `S_base` (backoff) + `PERSONAL·S_personal` (shaxsiy tri/bi, `count ≥ 2`) + `RECENCY·exp(−(clock − last)/TAU)` (faqat shaxsiy).
Nomzodlar havzasi: shaxsiy tri/bi + umumiy tri/bi (prefiksga mos) + `dict.suggest(prefix, 24)` + shaxsiy so'zlar; filtr (`rejected`,
yashirilgan) — avvalgidek `take1`.

**Ma'lumot:** generatorlar (`build_ngrams.py`, `lang_uzc.py`, `lang_ruen.py`) har kontekst qatoriga `=N` (kontekst jami soni) qo'shadi
va chastotali kontekstlarda (top-5000) 16 tagacha davom saqlaydi. **Orqaga mos:** `NgramModel.load` `:` siz tokenni hozir ham o'tkazib
yuboradi; yangi `int total(String ctx)` (`=N` yo'q bo'lsa — saqlangan sonlar yig'indisi). Hajm ≤ +35% (`*_ngrams.txt`), xotira ≤ +4 MB
har paket (TESTING o'lchovlari byudjeti ichida). `Suggester.totalFreq()`; `PersonalWords.last(key)`, `PersonalPhrases.last(ctx, w)`, `clock()`.

**Android'ga ulanish:** yo'q — faqat `Predictor` (`AlifboIME` o'zgarmaydi).

**Maxfiylik:** yangi o'qish yo'q, yangi saqlash yo'q — `last` allaqachon shifrlangan fayllarda (D-004, D-007); inkognito/`usePersonal=false`
da shaxsiy va yaqinlik ballari 0. Yangi DECISIONS — faqat qaror (D-041).

**Testlar** (`tests/ContextRankerTest.java`):
1. `backoff`: tri bor → `tri/T3`; yo'q → `0.4·bi/T2`; ikkalasi yo'q → `0.16·uni/U`; 0 bo'lsa 0.
2. Soxta manba: top-8 dan tashqaridagi bigram davomi prefiksli to'ldirishda sof chastotali so'zdan oldin.
3. `NgramModel`: `=N` li qator → `total = N`; `=N` siz eski fayl → yig'indi; mavjud 4 til fayli yuklanadi.
4. Yaqinlik: bir xil `count`, `last` kattarog'i birinchi; inkognito (`usePersonal=false`) — farq yo'q.
5. Shaxsiy ibora `count ≥ 2` umumiydan ustun (hozirgi xatti-harakat saqlanadi); `count = 1` — ta'sirsiz (D-005).
6. Tartib: `fixMixed` → (en qisqartma) → F1 tiklash → `corrections` → `ContextRanker`; takrorlanish yo'q.
7. Gap boshi ro'yxati (D-029): `Rahmat, ` va noma'lum so'zdan keyin bo'sh emas.
8. Qo'pol va yashirilgan so'z hech qachon chiqmaydi (soxta blocklist).
9. Haqiqiy paketlar: `Купи по` → `пожалуйста` top-3; `Can you ca` → `call` top-3; `Bolalar maktabga ke` → `keldi|ketdi` top-3.
10. Ko'rinish (`display`) va `capitalize` — o'zgarishsiz (`PredictorTest` ning bosh harf holatlari).
11. Bir xil kirishda natija deterministik (teng ballarda `compareTo`).
12. Tezlik: `predict` o'rtacha < 0.5 ms, maksimum < 3 ms (uz, uzc, ru, en).
13. Mavjud `PredictorTest`, `PredictorFallbackTest`, `LanguagePackTest`, `EmojiKeywordsTest` (13-band: `predict()` emoji bermaydi) — o'tadi.

**Oflayn baholash (`tests/PredictEval.java`):** (a) linguist to'plami (4 til × 20 suhbat gapi — ROADMAP "Til sifati" jadvali);
(b) Leipzig uz-lotin 3 urug' × 2000 gap. Metrikalar: keyingi so'z top-3, to'ldirish 1/2/3 harfdan top-3, **KSR** (Trnka & McCoy 2008:
foydalanuvchi so'z top-3 da paydo bo'lishi bilan bosadi, bosish = 1 tugma + bo'sh joy). Oldin = 1.4.0 `predict()`, keyin = F3 (eski va
yangi n-gram fayli bilan alohida — ma'lumot va algoritm hissasi ajralsin). Shaxsiy model ta'siri: urug' 1 ning 1000 gapi bilan "o'rgatib"
urug' 2 da o'lchash (Fowler 2015 dagi shaxsiylashtirish tajribasi kabi). **Qabul:** uz to'ldirish (2 harf) top-3 ≥ +3 pp, keyingi so'z
top-3 ≥ +2 pp, KSR ≥ +1.5 pp; ru/en hech bir metrikada −1 pp dan ko'p tushmaydi. Bajarilmasa — faqat ma'lumot qismi (16 davom) qabul.

**Xavflar:** ball og'irliklari tillarga qarab farq qiladi (konstantalar `Lang` ga emas, `ContextRanker` da — o'lchovdan keyin); n-gram
fayli kattalashib yuklash vaqti oshadi (≤ 300 ms telefon byudjeti — `LanguagePackTest`); `Predictor` da F1 bilan birlashtirish.

---

**Keyingi navbat (1.5.x / 1.6.0, ilmiy asosli):**
- 2026-10-26 · Shaxsiy tegish siljishini **saqlash** (F2 davomi) — 7 klaster × (n, Σdx, Σdy), oxirgi 800 bosish, shifrlangan
  (`SecureFile`/`KeystoreCodec`), parol/inkognitoda yo'q, "Eslab qoliş" dagi öçiriş tugmasi bilan — **yangi saqlash turi** → DECISIONS —
  foyda 3/5, murakkablik 2/5 — Sivek & Riley 2022 (WMR −0.5…−1.9%) — raqobatchi: Gboard: bor; ochiq kodlilarda: topilmadi
- 2026-10-26 · Bo'sh joy xatolari: `kitobniöqidim` → `kitobni öqidim`, `ki tob` → `kitob` (unigram+bigram Viterbi, faqat taklif) —
  foyda 3/5, murakkablik 3/5 — tez yozuvchilar, agglyutinativ uzun so'zlar — Bast va b. CoNLL 2021 — raqobatchi: Gboard: bor (qisman)
- 2026-10-26 · Lug'atda yo'q qo'shimchali shaklni harf modeli bilan davom ettirish (F2 `LetterModel` + `UzMorph`) — foyda 3/5,
  murakkablik 3/5 — Tantuğ 2010 (turkcha, lug'atli usuldan +33%) — mavjud "Qo'shimcha (affiks) takliflari" bilan birga ko'rilsin
- 2026-10-26 · Harakat qiyinchiligi/keksalar: takroriy tegish filtri (bir tugmada < 100 ms ikkinchi bosish e'tiborsiz) va uzoq bosish
  vaqti sozlamasi (380 → 600 ms) — foyda 2/5, murakkablik 1/5 — Mott & Wobbrock CHI 2016/2019 (tegish aniqligi muammosi; usullari
  multi-touch stolga — bizga faqat yo'nalish) — raqobatchi: tizim "Touch & hold delay" bor, klaviatura ichida — topilmadi
- 2026-10-26 · Tinish belgisi maslahati (`PunctHints`, mavjud g'oya) — **yangi dalil:** IEEE EDM 2024 — o'zbek tili uchun qoidaga
  asoslangan nuqta/vergul tekshiruvi, "oldin ish yo'q" ([colab.ws](https://colab.ws/articles/10.1109%2Fedm61683.2024.10615061)) — foyda 3/5, murakkablik 2/5

**Rad etilgan (2026-10-26, ilmiy tahlil):**
- Qurilmadagi neyron til modeli (LSTM/transformer, Gboard) — TFLite/ONNX runtime = tashqi kutubxona (D-002), o'zimiz yozish narxi
  yuqori (matritsa yadrolari, kvantlash), eski telefonda CPU/xotira; F3 statistik model o'lchovidan keyin qayta ko'rish mumkin.
- Federated learning — tarmoq kerak (D-001).
- Gauss jarayoni (GP) tegish modeli (Weir 2012/2014) — hisob og'ir, Sivek & Riley 2022 da kovariatsiya ham foyda bermagan — oddiy o'rtacha siljish yetarli.
- Bosim (pressure) bilan noaniqlikni boshqarish (Weir 2014) — arzon Android'larda `getPressure()` ishonchsiz/doimiy.
- Neyron diakritika tiklash (Náplava 2018) — model hajmi va runtime; F1 lug'at+bigram bazasi bilan boshlanadi.
- Kneser-Ney to'liq silliqlash — davom sonlari va normallashtirish uchun ma'lumot 2–3× kattalashadi; stupid backoff — Brants 2007 bo'yicha katta ma'lumotda yaqin.

### 2026-10-26 (1.6.0 rejasi)

Foydalanuvchi so'rovi: "agentlar yana qanday samarali, kuchli funksiyalarni izlab topisharkan". Mezon: har kuni seziladigan foyda ×
raqobatchilardan ustunlik (o'zbek foydalanuvchisi uchun) × o'lchanadigan asos × past xavf × mantiq Android'siz sof klassda × uchala
funksiya turli fayllarda (parallel kod agentlari). Hammasi oflayn, ruxsatsiz, kutubxonasiz, minSdk 21, lambda'siz; yangi saqlash turi
**yo'q** (uchalasi ham hech narsa yozmaydi). Ovozli yozish — D-043 bo'yicha taklif qilinmaydi.

**Raqobatchilar (WebSearch 2026-10-26, qo'shimcha):**
- Gboard — "multilingual typing": yoqilgan tillardan bir vaqtda taklif/tuzatish (bitta joylashuv ichida), lekin boshqa yozuv joylashuvida
  yozilgan so'zni (`ghbdtn`) tuzatishi topilmadi ([APKMirror changelog](https://www.apkmirror.com/?p=1230509)). Emoji qidiruvi — bor.
- Yandex Klaviatura — yordam sahifasida "Исправление текста" bor, noto'g'ri joylashuvni tuzatish tasvirlanmagan
  ([yandex.ru/support](https://yandex.ru/support/keyboard-android/index.html)). Bu muammoni kompyuterda Punto Switcher (Yandex) va XNeur
  hal qiladi — harf birikmalari + katta lug'at ([rosettacheck](https://rosettacheck.com/apps/ru.yandex.desktop.PuntoSwitcher),
  [xneur man](https://manpages.org/xneur)); mobil klaviaturada — topilmadi.
- HeliBoard 4.1 (2026-09-01) — bufer takliflari, toolbar tugmalari ([F-Droid](https://f-droid.org/en/packages/helium314.keyboard),
  [APKMirror](https://www.apkmirror.com/apk/heliborg/heliboard/)); emoji qidiruvi — yo'q. SwiftKey — emoji qidiruvi bor (beta 7.9.6.7).
- O'zbek foydalanuvchilari og'riqlari: Play sharhlari yana topilmadi; kirill hali keng ishlatiladi, yangi harflarni yozish qiyinligi
  asosiy shikoyat ([anhor.uz](https://anhor.uz/uzl/ichkaridan-nazar/senat-uzbek-alifbo-harflari-ozgartirldi), [advice.uz](https://advice.uz/oz/news/3643)).

**"Keyingi navbat" va yangi g'oyalarni qayta baholash:**

| G'oya | Foyda | Murakk. | Qaror | Sabab |
|---|---|---|---|---|
| Qo'shimcha (affiks) takliflari + yolg'on tuzatishni to'xtatish | 4 | 2 | **F1** | uz n-gram siyrak; imlo tekshiruvida belgilanganlarning 54% i to'g'ri qo'shimchali shakl edi (linguist) — xuddi shu xato takliflar qatorida ham bor |
| Noto'g'ri joylashuvda yozilgan so'z (`ghbdtn`) | 4 | 2 | **F2** | o'zbek+rus aralash yozish kundalik; 🌐 yo'q (D-042); mobilda hech kimda topilmadi |
| Emoji panelida qidiruv | 3 | 2 | **F3** | Telegram foydalanuvchilari (eng katta guruh); jadval tayyor (D-037); o'zbekcha — noyob |
| Rasmiy sana/tartib son so'z bilan | 3 | 1 | 1.6.x | kichik, har kuni emas; `NumberWords` bilan, F1–F3 ga tegmaydi |
| Tinish belgisi maslahati (`PunctHints`) | 3 | 2 | 1.6.x | `Predictor` da F1 bilan to'qnashadi; o'lchov uchun Leipzig'dagi vergulli gaplar yetarli — keyingi partiya |
| Matn kengaytgich | 4 | 2 | 1.7.0 | **yangi saqlash turi** — alohida DECISIONS + privacy-guard dizayn sharhi kerak |
| Tegish siljishini saqlash | 3 | 2 | keyin | yangi saqlash turi; D-040 foydasi kichik (WMR −0.5…−1.9%) |
| Bo'sh joy xatolari (segmentatsiya) | 3 | 3 | 1.7.0 | `Predictor` da F1 bilan to'qnashadi |
| Takroriy tegish filtri / uzoq bosish vaqti | 2 | 1 | 1.6.x | kichik, `KeyboardView` |
| uzc qo'shimchalari (F1 davomi) | 3 | 2 | 1.6.x | F1 o'lchovidan keyin; `UzMorph` lotinda |

**Rad etilgan (1.6.0 tahlili):** Gboard uslubida bir vaqtda ikki til takliflari (uz+en) — D-026 (xotirada bitta paket; ikki paket ≈ 2×
xotira eski telefonda), F2 aralash yozuvli holatni arzon hal qiladi; kontaktlardagi ismlar — `READ_CONTACTS` (D-001); bufer takliflari
(HeliBoard 4.1) — D-022, yangi dalil yo'q; ovozli yozish — D-043.

**Tanlov:**

| # | Funksiya | Foyda | Murakk. | Noyob | Sof klass | O'lchanadigan maqsad |
|---|---|---|---|---|---|---|
| F1 | ★ Qo'shimchali shakllar | 4 | 2 | ★ | `Suffixes` | lug'atda yo'q to'g'ri shakllarda to'ldirish top-3 ≥ 30%; yolg'on tuzatish −50%; KSR ≥ +0.8 pp |
| F2 | ★ Noto'g'ri joylashuvdagi so'z | 4 | 2 | ★ (mobil) | `LayoutSwap` | tiklash ≥ 80% (en ≥ 75%); yolg'on ishga tushish ≤ 0.1% so'z |
| F3 | ★ Emoji qidiruvi | 3 | 2 | ★ (o'zbekcha) | `EmojiSearch` | success@6: uz to'liq so'z ≥ 90%, 3 harf ≥ 70%, eski alifbo ≥ 85% |

**Fayllar xaritasi — parallel yozish:**

| Fayl | F1 | F2 | F3 | Izoh |
|---|---|---|---|---|
| yangi sof klass + test | `Suffixes`, `SuffixesTest` | `LayoutSwap`, `LayoutSwapTest` | `EmojiSearch`, `EmojiSearchTest` | to'qnashuv yo'q |
| baholash vositasi (`tests/`, `run_tests.sh` ga KIRMAYDI) | `SuffixEval` | `SwapEval` | `EmojiSearchEval` + `tests/data/emoji_queries.txt` | |
| `tools/`, assets | `build_suffixes.py`, `uz_suffixes.txt` | `build_swap_words.py`, `swap_{uz,uzc,ru,en}.txt` | — | |
| `Predictor`, `LanguagePack`, `UzMorph` | ✔ | — | — | faqat F1 |
| `CandidateView`, `EmojiView`, `EmojiKeywords`, `Icons` | — | — | ✔ | faqat F3 |
| `AlifboIME` | — | `updateSuggestions` **oxiri** (`setSuggestions` oldidan), `onPick`/`onHide` boshi, yangi `loadSwapWords`/`pickSwap`/`switchTo`, `onStartInputView`/`onFinishInputView` 1 qatordan | `updateSuggestions` **boshi** 1 qator, `onKey` boshi, `onEmojiKey` yangi `case`, yangi `startEmojiSearch`/`refreshEmojiSearch`/`onEmojiSearchPick`/`onEmojiSearchClose`, lifecycle 1 qatordan | turli metodlar; birlashtirish F3 → F2 |
| `Settings`, `SetupActivity`, `KeyboardView`, `Layouts`, `Lang` | — | — (Lang faqat o'qiladi) | — | hech kim tegmaydi |
| `tools/run_tests.sh` | +2 | +2 | +2 | faqat qo'shish |
| `docs/` | ✔ | ✔ | ✔ (UI-SPEC ustuvorlik) | har agent o'z bandi |

F1 Android qismiga umuman tegmaydi — istalgan tartibda. Versiya 1.6.0, `versionCode 16`, DECISIONS D-044…D-046 — **koordinator**.
Har biridan keyin `tester` + `privacy-guard`; F1 va F3 (kalit so'zlar ro'yxati) — `linguist` ham.

---

#### F1 · ★ Qo'shimchali shakllar: to'ldirish va yolg'on tuzatishni to'xtatish (`Suffixes`)

**Nima qiladi** (faqat Özbekça lotin; Ўзбекча — 1.6.x). Lug'atda (124k) yo'q, lekin o'zak + qo'shimchalar zanjiri bo'lgan shakl
(1) yozilayotganda **to'ldiriladi** (bo'sh qolgan taklif o'rinlariga), (2) tugagach **xato deb tuzatilmaydi**.
1. `universitetlarimizd` → lug'atda davom yo'q → `universitetlarimizda · universitetlarimizdagi · universitetlarimizdan`.
2. Unli/undosh va k→g, q→ğ: `qişloğimizd` → `qişloğimizda`; `olmas` → `olmasi` (hech qachon `olmai`); `kitobi` (hech qachon `kitobsi`).
3. Fe'l: `yaratmoq` lug'atda → `yaratayotg` → `yaratayotgan · yaratayotganlar`.
4. Yolg'on tuzatish yo'q: `jamiyati`, `sudi`, `saylovi` (linguist misollari) — hozir o'rtada boshqa so'z, endi tuzatish chiqmaydi.
5. Haqiqiy xato baribir tuzatiladi: `xayotga → hayotga` (skelet juftligi — istisno, `SpellLogic` dagi qoida), `builan → bilan` (tahlil qilinmaydi).

**Asos:** linguist 2026-10-26 — imlo tekshiruvida belgilangan so'zlarning 54% i to'g'ri qo'shimchali shakl (`UzMorph` bilan yolg'on
1.05 → 0.32%); uz n-gramda 26 009 kontekstdan 18 615 tasida 1 ta davom; Tantuğ 2010 (turkcha, harf/morf usuli lug'atlidan +33%);
UzMorphAnalyser (MIT, arXiv 2405.14179). D-010 bilan farqi: n-gram almashtirilmaydi, faqat bo'sh o'rinlar va tuzatish filtri.
Raqobatchi: Gboard/SwiftKey/Yandex — to'liq shakl lug'ati; o'zbek morfologiyasi — hech kimda topilmadi.

**Sof klass** (Android'siz, holatsiz qidiruv, lambda'siz):
```java
final class Suffixes {
    static final int MIN_STEM_FREQ = 20, MIN_STEM_LEN = 3, MAX_STEMS = 3, MAX_LEN = 24, MIN_KEY = 4;
    static Suffixes load(InputStream in) throws IOException;  // "zanjir<TAB>qismlar<TAB>sanoq<TAB>N|V", zanjir bo'yicha tartiblangan
    int size();
    /** key (Lang.UZ.canonical) uchun o'zak + zanjir shakllari, ball bo'yicha; exclude dagilar o'tkaziladi; hammasi key bilan boshlanadi */
    List<String> complete(String key, int n, UzMorph.Dict dict, Set<String> exclude);
    /** lug'atda yo'q, lekin to'g'ri tuzilgan (UzMorph.analyzable) */
    static boolean wellFormed(String key, UzMorph.Dict dict);
}
```
`complete` qoidalari: key ≥ MIN_KEY harf; bo'linish nuqtalari o'ngdan chapga, ko'pi bilan MAX_STEMS o'zak: o'zak lug'atda f ≥ MIN_STEM_FREQ
(ot) yoki `o'zak+moq` lug'atda (fe'l; 2 harfli — faqat `UzMorph.SHORT_VERB`); o'zak oxiri `g/ğ` bo'lsa `k/q` varianti ham; qolgan
qism (≥ 1 harf, yoki 0 — agar key o'zi o'zak va lug'atda davomlari < n) — zanjir boshi (tartiblangan jadvalda ikkilik qidiruv
bilan oraliq); birinchi qo'shimcha o'zakka `UzMorph.attaches` bo'yicha qo'shila olsin; ball = sanoq(zanjir, tur); natija ≤ MAX_LEN.
`UzMorph`: `attaches` → package-private (boshqa o'zgarish yo'q).

**Ma'lumot:** `tools/build_suffixes.py app/src/main/assets/uz_words.txt app/src/main/assets/uz_suffixes.txt` — qo'shimcha ro'yxatlari
**`UzMorph.java` dan regex bilan o'qiladi** (bitta manba, Python'da takrorlanmaydi); har so'z (f ≥ 1) uchun eng uzun o'zak (f ≥ 20)
+ zanjir → zanjir sanog'iga so'z chastotasi qo'shiladi; sanoq ≥ 3, top 3000. Sarlavha: manba fayl + SHA-256. Hajm ≤ 40 KB. Litsenziya —
o'z lug'atimizdan hosila (D-024 dagi kabi; R-4 GPL masalasi o'zgarmaydi). Jadvalda so'z yo'q — faqat qo'shimcha ketma-ketliklari.

**Android ulanish:** faqat sof qatlam. `LanguagePack`: `public Suffixes suffixes;` — `load` da faqat `"uz"` uchun ixtiyoriy (xatosi
alohida, qolganlarga ta'sir qilmaydi), `loadLight` — yuklamaydi. `Predictor`: `public Suffixes sfx;` + `use()` da 1 qator;
`UzMorph.Dict` adapteri (`dict.freq`); `predict()` — lug'at sikli (`dict.suggest(c.prefix, n + 6)`) **dan keyin**:
`if (!contextRank && suffixComplete && sfx != null && !c.prefix.isEmpty()) take1(...)` (faqat bo'sh o'rinlar — "A" variant);
`corrections()` — `d.contains(key)` tekshiruvidan keyin: `suffixGuard && sfx != null && Suffixes.wellFormed(key, md)` bo'lsa nomzodlardan
faqat `UzMorph.skeletonPair(key, nomzod)` qoladi. Ikki alohida bayroq (`suffixComplete`, `suffixGuard`) — o'lchov bo'yicha alohida yoqiladi.
`display()` lug'atda yo'q kalitni o'zi ko'rsatadi — bosh harf yozilgan prefiksga mos bo'lsin (`Universitetla…` → `Universitetlarimizda`).

**Maxfiylik:** yangi o'qish yo'q (o'sha 100 belgilik `Context`), yangi saqlash yo'q; yaratilgan shakl o'rganilsa — mavjud qoidalar
(D-016, ≥ 2 marta). Qo'pol so'z — `take1` dagi `rejected` filtri (yaratilgan shakl ham blocklist xeshidan o'tadi).

**Testlar** (`tests/SuffixesTest.java`; `run_tests.sh`: `CORE` + `$K/UzMorph.java $K/Suffixes.java`):
1. `uz_suffixes.txt`: tartiblangan, 4 maydon, tur `N|V`, sanoq > 0, ≤ 3000 qator.
2. Har zanjir `UzMorph` qoidalaridan o'tadi (har qism mos to'plamda, ketma-ket `attaches`) — Python ↔ Java mosligi.
3. Kichik lug'at (`universitet:50`): `complete("universitetlarimizd")` ∋ `universitetlarimizda`.
4. `olma:30` → `complete("olmas")` ∋ `olmasi`, hech qachon `olmai`; `kitob:40` → `kitobi` bor, `kitobsi` yo'q.
5. `qişloq:40` → `complete("qişloğimizd")` ∋ `qişloğimizda`; `yurak:50` → `yuragi`.
6. `yaratmoq:25` → `complete("yaratayotg")` ∋ `yaratayotgan`.
7. 2 harfli o'zak: `to` → bo'sh (`tomnidan` holati); `olmoq` lug'atda → `complete("olib")` ishlaydi (`SHORT_VERB`).
8. O'zak f < 20 → bo'sh; key < 4 harf → bo'sh; natija > 24 harf yo'q; `n`, `exclude` hurmat qilinadi; takror yo'q.
9. `wellFormed`: `jamiyati`, `sudi`, `saylovi` → true; `builan`, `ularniing`, `majvud` → false.
10. `Predictor.corrections("jamiyati")` → bo'sh; `corrections("xayotga")` ∋ `hayotga`; `corrections("builan")` ∋ `bilan`.
11. `predict()`: lug'at davomlari birinchi, yaratilgan shakllar faqat bo'sh o'rinlarda; `contextRank = true` da natija o'zgarmaydi.
12. uzc/ru/en: `sfx == null` → mavjud `PredictorTest`/`PredictorFallbackTest`/`Integration150Test` o'zgarishsiz o'tadi.
13. Blocklist: qo'pol o'zak bilan yaratilgan shakl ko'rsatilmaydi.
14. Tezlik/xotira (haqiqiy fayllar): `load` < 30 ms (JDK), `complete` o'rtacha < 0.2 ms, maksimum < 3 ms (10 000 prefiks); xotira < 300 KB.

**Oflayn baholash** (`tests/SuffixEval.java`, `RestoreEval` uslubida): Leipzig uzb_community_2017 (kirill → lotin), 3 urug' × 2000 gap,
D-041 dagi ajratilgan qism. Baza — 1.5.2 (`sfx = null`). M1 lug'atda yo'q va `wellFormed` so'zlar ulushi (hisobot); M2 shu so'zlarda o'zak
+ 1–2 qo'shimcha harfidan keyin top-3 to'ldirish; M3 KSR (Trnka & McCoy 2008) va 2 harfdan to'ldirish top-3 (`PredictEval`); M4 shu
so'zlarda o'rtadagi yolg'on tuzatish ulushi; M5 sintetik 1-tahrir xatolari (600 chastotali so'z, linguist to'plami) top-3; M6 vaqt.
**Qabul:** M2 ≥ 30%; M3 KSR ≥ +0.8 pp, 2 harf top-3 regressiyasi ≤ 0.2 pp; M4 nisbiy −50%; M5 ≤ −1 pp; `predict` p95 +≤ 0.5 ms; APK
+≤ 50 KB. `suffixComplete` va `suffixGuard` alohida baholanadi — mezonni bajarmagani D-041 kabi o'chiq qoladi.

**Xavflar:** grammatik to'g'ri, lekin g'alati shakllar (`kitobçalikimizga`) — sanoq ≥ 3 va ballda zanjir chastotasi; ot/fe'l omonimlari
(`ot`, `ol`); k→g ortiqcha yaratish; Python/Java ro'yxat farqi — 2-test; `Predictor` da 1.5.0 kodiga yaqin — mavjud testlar to'liq o'tsin.
**Fayllar:** `Suffixes.java` (yangi), `UzMorph.java`, `Predictor.java`, `LanguagePack.java`, `tools/build_suffixes.py`, `assets/uz_suffixes.txt`,
`tests/SuffixesTest.java`, `tests/SuffixEval.java`, `tools/run_tests.sh`, docs (ARCHITECTURE, LANGUAGE-DATA, TESTING, CHANGELOG).

---

#### F2 · ★ Noto'g'ri joylashuvda yozilgan so'z (`LayoutSwap`)

**Nima qiladi.** Faol til va **boshqa yozuvdagi** yoqilgan til (lotin uz/en ↔ kirill ru/uzc) orasida: yozilayotgan (yoki bitta bo'sh
joydan oldingi) so'z faol tilda "o'lik" (lug'atda yo'q, davomi yo'q), lekin xuddi shu tugmalar boshqa til joylashuvida tez-tez
so'z bo'lsa — **o'rtadagi taklif** o'sha so'z. Bosilsa so'z almashadi va klaviatura o'sha tilga o'tadi. Faqat taklif (QAT'IY QOIDA 6).
1. Özbekça + Русский yoqiq, o'tish unutildi: `ghbdtn` → o'rtada `привет` → bosilsa `привет ` va klaviatura Русский.
2. Русский'da `ыфдщь` → `salom`; `Ещырлуте` → `Toşkent` (`sh` → ş — `Lang.UZ.canonical`, bosh harf ro'yxatdan).
3. Almashtirish bo'lgan holat: ruscha `срок` uz klaviaturada `c h j r` → ekranda `çjr` → `срок` (ç → `ch` kengaytmasi); `ö` tugmasi → `х`
   (`öjhjij` → `хорошо`), `ğ` → `ж`.
4. Ўзбекча yoqiq, uz klaviaturada `sfylfq` → `қандай`. So'z tugagach ham: `ghbdtn ` → `привет ` bilan almashadi.
5. Ishga tushmaydi: faol tildagi lug'at so'zi yoki uning boshi, < 3 harf, KATTA HARFLI qisqartma (`PDF`), raqamli so'z, bir yozuvdagi
   juft (uz↔en, ru↔uzc), "Kirillda yozing — lotinda chiqsin" rejimi (D-027), foydalanuvchi ≥ 2 marta yozgan so'z.

**Asos:** o'zbek foydalanuvchisi kundalik o'zbek (lotin) + rus (kirill) aralash yozadi; 1.5.1 da 🌐 olib tashlandi — til böşliqni bosib
turish bilan almashadi (D-042), unutish ehtimoli oshadi. Kompyuterda Punto Switcher/XNeur aynan shuni hal qiladi (harf birikmalari +
katta lug'at); mobilda — Gboard "multilingual typing" faqat bir joylashuv ichida, Yandex Klaviatura'da tasvirlanmagan (yuqoridagi manbalar).
O'lchanadigan: simulyatsiya (pastda).

**Sof klass** (Android'siz):
```java
final class LayoutSwap {
    static final int MIN_LETTERS = 3, MAX_CANDIDATES = 8;
    /** (qator, indeks) bo'yicha from.rows → to.rows; ş→{ş, sh}, ç→{ç, ch}, ö→{ö, o'}, ğ→{ğ, g'}, ʼ→' kengaytmalari; mos kelmasa — bo'sh */
    static List<String> candidates(String typed, Lang from, Lang to, int max);
    static boolean crossScript(Lang a, Lang b);
    interface Known { boolean known(String canonical); boolean hasContinuation(String canonical); }
    /** null — taklif yo'q; aks holda ko'rsatiladigan shakl (bosh harf: yozilganiga yoki ro'yxatdagi shaklga qarab) */
    static String decide(String typed, Lang from, Lang to, Words toWords, Known fromDict);
    static final class Words {           // 64-bit FNV-1a(canonical) tartiblangan long[]; eng kichik bit — "bosh harfli shakl"
        static Words load(InputStream in) throws IOException;
        boolean contains(String canonical); boolean capitalized(String canonical); int size();
    }
}
```
Moslash **indeks bo'yicha** (geometriya emas): uz `zxcvbnmç` ↔ ru `ячсмитьбю` — foydalanuvchi bosgan joy; standart QWERTY↔ЙЦУКЕН bilan
mos (`ğ`↔`ж`, `ö`↔`х`, `ç`↔`б`); yetmaydigan harflar (uz'dan `э`, `ю`, `ҳ`) — so'z o'tkaziladi (qamrov hisobotda). Manba — `Lang.rows`
(`LayoutGeometryTest` ularni haqiqiy joylashuv bilan tekshiradi).

**Ma'lumot:** `tools/build_swap_words.py app/src/main/assets/` → `swap_{uz,uzc,ru,en}.txt`: mavjud `<til>_words.txt` dan chastota
bo'yicha top 15 000, ≥ 3 harf, **shu tilning blocklist xeshiga tushganlari chiqariladi** (boshqa tilning filtri xotirada yo'q). Sarlavha —
manba + SHA-256. Har biri ≤ 150 KB (APK'da ~50 KB, jami +≤ 220 KB); xotirada `long[15000]` = 120 KB, ko'pi bilan 3 til. Litsenziya —
mavjud lug'atlardan hosila (D-024).

**Android ulanish (`AlifboIME`):**
- `volatile LayoutSwap.Words[] swapWords` (`Lang.ALL` indeksi). Yangi `loadSwapWords()` — `onStartInputView` dan, yoqilgan tillar
  to'plami o'zgarganda; fon oqimi "almaş"; faqat kamida ikki xil yozuvdagi til yoqilgan bo'lsa; kerakmaslari bo'shatiladi.
- `updateSuggestions()` **oxiri** (emoji'dan keyin, `setSuggestions` oldidan): shartlar — `suggestOn && fieldSuggest && !sensitiveField`,
  harflar sahifasi, `!cyrLatinActive()`, `lp.usable()`; so'z = `c.prefix` yoki (`c.oneSpaceAfterPrev`) `c.prev1`; `Known` = `lp.dict`
  (`contains`/`hasContinuation`) + `personal.count ≥ 2`; maqsad tillar — yoqilgan, `crossScript`, `Lang.ALL` tartibida, birinchi topilgani.
  Topilsa `s[0]` ga (o'rta) qo'yiladi, qolganlari suriladi (≤ 3); `swapShown`, `swapTyped`, `swapTarget`, `swapAfterSpace` — xotirada.
- `onPick(word)` boshi: `word.equals(swapShown)` → yangi `pickSwap()`: `beginBatchEdit`; 64 belgi qayta o'qilib so'z (yoki `so'z + bo'sh
  joy`) `swapTyped` ga tengligi tekshiriladi, aks holda hech narsa qilinmaydi; `deleteSurroundingText` + `commitText(shakl + " ")`;
  **o'rganilmaydi**; `endChain(false)`, `logic.reset()`; yangi `switchTo(Lang)` (`switchLanguage` dagi qadamlar, lekin aniq tilga).
- `onHide(word)` boshi: almashtirish taklifi bo'lsa — faqat sessiya ichida o'chiriladi (`swapMuted` xotirada, `onFinishInputView` da tozalanadi), diskka yozilmaydi.
- Sozlama yo'q ("Takliflar"ga bog'liq). `CandidateView` o'zgarmaydi (taklif — oddiy so'z; til almashgach böşliq yorlig'i ko'rsatadi).

**Maxfiylik:** yangi o'qish yo'q (o'sha `Context`; `pickSwap` dagi 64 belgi — `onPick` bilan bir xil); hech narsa saqlanmaydi; parol/
texnik/inkognito maydonlarda takliflar o'chiq bo'lgani uchun ishlamaydi; qo'pol so'z ro'yxatlarda yo'q (generator + test).

**Testlar** (`tests/LayoutSwapTest.java`; `run_tests.sh`: `CORE` + `$K/LayoutSwap.java`):
1. `candidates("ghbdtn", EN, RU)` = [`привет`]; `UZ → RU` ham.
2. `candidates("ыфдщь", RU, UZ)` = [`salom`]; `RU → EN` ham.
3. `decide` bosh harf: `Ghbdtn` → `Привет`; `ещырлуте` → `Toşkent` (ro'yxatdagi bosh harf belgisi).
4. Kengaytma: `çjr` (UZ→RU) ∋ `срок`; `cş` ∋ `сыр` (`MIN_LETTERS` moslangan harflar bo'yicha sanaladi — 3).
5. `öjhjij` → `хорошо`; `ğtkfnm` → `желать`.
6. `sfylfq` (UZ→UZ_CYRL) = [`қандай`].
7. Moslanmaydigan belgi (raqam, `э` kerak bo'lgan so'z) → bo'sh; ≤ `MAX_CANDIDATES` (4 ta ş/ç/ö/ğ li so'zda ham).
8. `crossScript`: uz–en false, ru–uzc false, uz–ru true, en–uzc true.
9. `decide`: yozilgan so'z faol tilda ma'lum (`salom` uz'da) yoki davomi bor → null; < 3 harf → null; `PDF` → null.
10. `Words`: haqiqiy fayllarda xesh to'qnashuvi yo'q (`size` = noyob so'zlar soni); `capitalized("toşkent")` = true.
11. Har 4 `swap_*.txt` dagi har so'z o'z tilining `Blocklist` idan o'tadi (qo'pol so'z yo'q).
12. Qaytma: har til jufti uchun yetadigan harflarda `candidates(candidates(x, A, B), B, A)` ∋ x.
13. Integratsiya (Android'siz qism): `swap_uz.txt` dagi top 2000 so'z UZ'da yozilsa (o'z tilida) → `decide` hamisha null.
14. Tezlik/xotira: `decide` o'rtacha < 0.05 ms; `Words.load` < 50 ms (JDK); bitta til < 200 KB.

**Oflayn baholash** (`tests/SwapEval.java`): juftlar — ru@uz, ru@en, uz@ru, en@ru, uzc@uz, uz@uzc. Har juftda mo'ljallangan tilning
ajratilgan 2000 so'zi (≥ 3 harf; Leipzig ru/uzc/uz-lotin, Tatoeba en — D-041 bo'linmasi) noto'g'ri joylashuvda "yoziladi" (teskari
moslash; uz joylashuvida `Engine` almashtirishi ham qo'llanadi) → haqiqiy faol til lug'ati + `swap_*` bilan `decide`. **R** — to'g'ri
so'z qaytgan ulush (qamrov alohida); **FP** — har tilning 3 × 2000 to'g'ri yozilgan gapida (ismlar, lug'atdan tashqari shakllar bilan)
`decide` ishga tushgan so'zlar ulushi. **Qabul:** R ≥ 80% (en maqsadida ≥ 75%); FP ≤ 0.1% so'z har tilda; `updateSuggestions` +≤ 0.2 ms;
APK +≤ 220 KB. FP oshsa — `MIN_LETTERS = 4` yoki faqat top 5000 so'z (o'lchov bilan).

**Xavflar:** `Engine`/tutuq yozilgan matnni o'zgartiradi — kengaytmalar va 4–5-testlar; uzc 12 ustun — qamrov yo'qotilishi; faol tildagi
lug'atdan tashqari so'z boshqa tilda tasodifan so'z bo'lishi — FP o'lchovi; `switchTo` va böşliq/til almashinuvi (D-042) bilan to'qnashuv —
TESTING.md qo'lda sinovi; ikki maqsad til bir vaqtda (ru va uzc) — `Lang.ALL` tartibi.
**Fayllar:** `LayoutSwap.java` (yangi), `AlifboIME.java`, `tools/build_swap_words.py`, `assets/swap_{uz,uzc,ru,en}.txt`,
`tests/LayoutSwapTest.java`, `tests/SwapEval.java`, `tools/run_tests.sh`, docs.

---

#### F3 · ★ Emoji qidiruvi — o'zbekcha, yangi va eski alifboda (`EmojiSearch`)

**Nima qiladi.** Emoji panelining pastki qatorida 🔍 tugmasi. Bosilsa panel o'rnida oddiy harf klaviaturasi, takliflar qatori esa
qidiruv qatori: chapda `🔍 yur|`, o'ngda 6 tagacha emoji, chetda ✕. Tugmalar **ilovaga emas, qidiruv so'ziga** yoziladi. Emoji bosilsa
maydonga yoziladi (qidiruv ochiq qoladi); ✕ yoki bo'sh qidiruvda ⌫ — emoji paneliga; Enter — harflarga. Oyna balandligi o'zgarmaydi (D-019).
1. `yur` → ❤️ 💙 🫀 …; `tabrik` → 🎉.
2. Eski alifbo va diakritikasiz: `o'pich` → 😘, `ozbek` → 🇺🇿 (skelet: ö→o, ş→s…).
3. Ўзбекча `юрак` → ❤️ (lotinga o'girib uz jadvali); Русский `серд` → ❤️; English `hea` → ❤️.
4. Ikki so'z: `qizil yurak` → ❤️ (kesishma).
5. Bo'sh qidiruv → oxirgi emojilar.

**Asos:** Gboard, SwiftKey, Samsung — bor (odatiy kutilma); HeliBoard — yo'q; o'zbekcha (yangi alifbo) kalit so'zlar — hech kimda yo'q
(CLDR uz eski lotinda). Jadval tayyor (D-037: CLDR release-48 + qo'lda ro'yxat) — yangi ma'lumot yo'q. ~3600 emojidan kerakligini
aylantirib topish sekin; o'lchov — success@6.

**Sof klass:**
```java
final class EmojiSearch {
    static final int MAX_QUERY = 24, MAX_RESULTS = 24, MIN_PREFIX = 2;
    static String normalize(String query, Lang lang);  // kichik harf, apostroflar → ', bo'sh joylar bitta; uz — Lang.UZ.canonical; uzc — Transliterator.convert → lotin; ru/en — lang.canonical
    static String fold(String key);                    // ö→o ğ→g ş→s ç→c, ' va ʼ olib tashlanadi
    static String[] search(EmojiKeywords kw, String normQuery, int n, EmojiData.Filter filter, List<String> recents);
}
```
Tartib (har so'z uchun): aniq kalit → prefiks (≥ 2 harf; kalit uzunligi, keyin fayl tartibi) → `fold` prefiks (faqat avvalgilari < n
bo'lsa — chiziqli skan); oxirgi so'z — prefiks, oldingilari — aniq yoki prefiks; ko'p so'z — kesishma (bo'sh bo'lsa eng uzun so'z natijasi);
bir darajada oxirgilar birinchi; `filter`; takrorsiz. `EmojiKeywords`: oxiriga `int lowerBound(String prefix)` (ikkilik qidiruv).

**Android ulanish:**
- `EmojiView`: pastki qatorda 🔍 (`drawBar`, `btnAt`), konstanta `EmojiView.SEARCH` (`Layouts` ga tegilmaydi) → `onEmojiKey(SEARCH)`.
  `Icons`: lupa ikonkasi. TalkBack nomi — "Emoji qidiriş".
- `CandidateView`: `void setEmojiSearch(String query, String[] emojis)` (null — o'chiq); ustuvorlik **EmojiSearch** > Choices > Hint > Number >
  Suggestions > Tools (UI-SPEC); `Listener` ga `onEmojiSearchPick(String)`, `onEmojiSearchClose()`; TalkBack: "Qidiriş: yur", emoji —
  `emoji.txt` dagi nomi, ✕ — "Yopiş". 320dp da: qidiruv zonasi ≥ 30%, ≥ 4 emoji katagi, ✕ ≥ 40dp.
- `AlifboIME`: `StringBuilder emojiQuery` (null — o'chiq). `onEmojiKey(SEARCH)` → `startEmojiSearch()`: `showKeyboard()`, `backToLetters()`,
  `view.setTouchPrior(null, null)`, `refreshEmojiSearch()`. `onKey` boshi (`Layouts.disabled` dan keyin): `emojiQuery != null` bo'lsa —
  CHAR (harf, bo'sh joy, apostrof; boshqalari e'tiborsiz) → so'zga; DEL → oxirgi belgi (bo'sh bo'lsa → emoji paneli); ENTER → yopish;
  `return` — `InputConnection` ga **hech narsa** yuborilmaydi. `updateSuggestions()` boshi: `if (emojiQuery != null) { refreshEmojiSearch(); return; }`.
  `onEmojiSearchPick(e)` → mavjud `onEmoji(e)` (so'z tugashi, D-018 oxirgilar). Til almashsa — so'z yangi til bo'yicha qayta normallashadi.
  `onStartInputView`/`onFinishInputView` — `emojiQuery = null`. Kalitlar — `activePack().emojiKw` (yo'q bo'lsa — faqat oxirgilar).

**Maxfiylik:** qidiruv so'zi faqat xotirada, chiqishda tozalanadi; ilovaga yuborilmaydi, o'rganilmaydi, saqlanmaydi; maydon matni umuman
o'qilmaydi; tanlangan emoji — mavjud D-018 qoidasi (`canRememberEmoji`). Yangi saqlash/o'qish yo'q.

**Testlar** (`tests/EmojiSearchTest.java`; `run_tests.sh`: `CORE` + `$K/EmojiSearch.java`):
1. `normalize("  O'PICH ", UZ)` = `öpiç`; `"Yurak  qizil"` → `yurak qizil`; uzc `юрак` → `yurak`; ru `Сердце` → `сердце`; en `HEART` → `heart`.
2. `fold("öpiç")` = `opic`; `fold("maʼno")` = `mano`.
3. `search(uz, "yurak")[0]` = `lookup("yurak")[0]` (❤️).
4. `yur` → ❤️ top-6 da; `tab` → 🎉 top-6 da.
5. `ozbek` → 🇺🇿, `opich` → 😘 top-6 da (fold).
6. `qizil yurak` → ❤️ birinchi; `yurak qizil` — bir xil to'plam.
7. `qwzx` → bo'sh; > 24 belgi kesiladi; bo'sh so'z → oxirgilar (≤ 6).
8. 1 harfli so'z — faqat aniq kalit (prefiks portlashi yo'q).
9. `filter` rad etgani yo'q; oxirgilar bir darajada birinchi.
10. Takrorsiz, ≤ n, faqat `emoji.txt` dagi emojilar.
11. ru `серд` → ❤️; en `hea` → ❤️; en `fire` → 🔥.
12. D-037 da olib tashlangan mosliklar (`kör`, `ölim`, `xotin` …) qidiruvda ham chiqmaydi.
13. `EmojiKeywords.lowerBound` — chegaralar (bo'sh, birinchi, oxirgi, yo'q prefiks).
14. Tezlik: `search` o'rtacha < 1 ms, maksimum < 5 ms (JDK, haqiqiy uz fayl, 1000 tasodifiy prefiks); qo'shimcha xotira < 0.5 MB.

**Oflayn baholash** (`tests/EmojiSearchEval.java` + `tests/data/emoji_queries.txt`, ro'yxatni linguist tuzadi): 150 so'rov — uz 80 (40
to'liq so'z, 40 ta 3 harfli prefiks, shundan 20 tasi eski alifbo/diakritikasiz), ru 35, en 35; har biriga kutilgan emoji to'plami.
**Qabul:** success@6 — uz to'liq so'z ≥ 90%, uz 3 harf ≥ 70%, eski alifbo ≥ 85%, ru/en ≥ 90%; 20 ta nozik so'rovda (`ölim`, `kasal`,
`dafn`, `qora`, `ayol` …) top-6 da noo'rin emoji 0; APK +≤ 10 KB. Qo'lda (TESTING.md): oyna sakramaydi (Android 5, 8, 15), qidiruvda bosilgan
harf ilovaga tushmaydi, TalkBack nomlari.

**Xavflar:** tugmalarni qidiruvga yo'naltirish — xato bo'lsa harf ilovaga tushadi yoki yo'qoladi (har chiqish yo'li `emojiQuery = null`,
lifecycle testlari); böşliqni bosib turish (til) qidiruv paytida; avtomatik Shift; CLDR kalit sifati — linguist ro'yxati; eski Android'da
glifsiz emoji — `filter`.
**Fayllar:** `EmojiSearch.java` (yangi), `EmojiKeywords.java`, `EmojiView.java`, `Icons.java`, `CandidateView.java`, `AlifboIME.java`,
`tests/EmojiSearchTest.java`, `tests/EmojiSearchEval.java`, `tests/data/emoji_queries.txt`, `tools/run_tests.sh`, docs (UI-SPEC, TESTING).

### 2026-10-27 (1.7.0 rejasi)

Foydalanuvchi so'rovi: raqobatchilardan (Gboard, SwiftKey, HeliBoard, FUTO, FlorisBoard, Yandex, Samsung) ustun bo'lish, asosan so'nggi
HCI/NLP tadqiqotlarini moslashtirish. Mezon: ilmiy asos va **o'lchanadigan** natija × har kungi foyda × o'zbek/yangi alifbo uchun
noyoblik × murakkablik ≤ 3 × mantiq Android'siz sof klassda × uchala funksiya turli fayllarda (parallel kod agentlari), `AlifboIME`/
`Predictor` ulanishi kichik. Hammasi oflayn, ruxsatsiz, kutubxonasiz, minSdk 21, lambda'siz; **yangi assets yo'q** (APK +0), yangi
saqlash yo'q. Bitta yangi o'qish (F3: kursordan keyin ≤ 32 belgi) — DECISIONS + privacy-guard. Ovozli yozish — D-043, taklif qilinmaydi.

**Ilmiy tadqiqot (WebSearch 2026-10-27; raqamlar — annotatsiya yoki tasdiqlangan ikkilamchi manbadan):**

| # | Manba | Asosiy natija | Bizga moslash |
|---|---|---|---|
| 1 | Dehnen, MacKenzie, An — *TapFix*, Sensors 25(5):1421, 2025 ([sahifa](https://www.yorku.ca/mack/sensors2025.html)) | so'zga bosib tuzatish: vazifa 1.85 s vs 3.24–3.30 s (iOS kursor usullari), **43–44% tez**; kursor qo'yish 0.95 s vs 1.75–2.05 s | F3: kursor so'z ichida — takliflar butun so'z uchun |
| 2 | Cui va b. — *JustCorrect*, UIST 2020 ([Stony Brook](https://researchconnect.stonybrook.edu/en/publications/justcorrect-intelligent-post-hoc-text-correction-techniques-on-sm/)); Zhang va b. 2019 *Type, Then Correct* ([bob, Wobbrock](https://faculty.uw.edu/wobbrock/pubs/springer-21.pdf)) | keyin tuzatish: Android klaviaturasidan **−12.8%**, TTC'dan −9.7% vaqt; MagicKey kursorli usuldan 32.5% tez | F3; "Yozib, keyin tuzat" g'oyasi (keyingi) |
| 3 | *Tap&Say*, CHI 2025 ([dblp](https://dblp.dagstuhl.de/pid/z/ShuminZhai.html); annotatsiya o'qilmadi) | tegish joyi + LLM bilan tuzatish | F3 — tegish joyi + n-gram (LLM — rad) |
| 4 | Bast, Hertel, Walter — *Fast Whitespace Correction with Encoder-Only Transformers*, ACL 2023 demo ([ACL](https://aclanthology.org/2023.acl-demo.37)); Bast, Hertel, Mohamed — *Tokenization Repair…*, CoNLL 2021 ([ACL](https://aclanthology.org/2021.conll-1.22)) | tushib qolgan/ortiqcha bo'sh joy — alohida vazifa; neyron model F1 **87.5–99%** | F2: lug'at + bigram bilan bo'linish (neyron — rad) |
| 5 | Vertanen va b. — *VelociTap*, CHI 2015 ([DOI](https://doi.org/10.1145/2702123.2702135)) | dekoder bo'sh joyni o'zi qo'ya oladi; Google klaviaturasidan kam xato; böşliq tugmasi baribir eng aniq | F2: böşliq asosiy, bo'linish faqat taklif |
| 6 | Náplava va b. — LREC 2018 ([ACL L18-1247](https://aclanthology.org/L18-1247)); *Mark-38M* (2026, [HF](https://huggingface.co/Mythologic/mark)) | lug'at + kontekst bazasi kuchli; Mark-38M — 37 til (o'zbek ham), 38.7M parametr, 41.77 MB INT8 ONNX, makro 93.69% | F1: gap bo'yicha Viterbi (bigram) — neyronsiz; ONNX — rad |
| 7 | Lehmann va b. — *Typing Behavior is About More than Speed*, PACM HCI (MobileHCI) 2023 ([ETH](https://www.research-collection.ethz.ch/items/6220cefa-e3cf-4f3e-be2f-190cccb089a7)) | 15 162 foydalanuvchi: sekin yozuvchilar taklifdan ko'p foydalanadi, lekin sekinlashadi; tanlovni so'z uzunligi/chastotasi bashorat qiladi | uchalasi: noto'g'ri tetik arzon emas → qat'iy FP chegaralari |
| 8 | Alharbi va b. — PACM HCI (ISS) 2020 ([SFU](https://vvise.iat.sfu.ca/pubs/alharbi2020frustration)) | bashorat ibora boshiga 3.43 harf tejaydi, so'zga ~2 s qo'shadi; noto'g'ri avtotuzatishni tuzatish ~5.5 s | D-013 (faqat taklif) to'g'ri; "Tejamkor takliflar" g'oyasi |
| 9 | Cai va b. — Nature Communications 2024 ([DOI](https://doi.org/10.1038/s41467-024-53873-3)) | bosh harflardan ibora: odatiy bashoratdan 57% ko'p harakat tejash (LLM) | "Bosh harflar bilan ibora" g'oyasi (keyingi) |
| 10 | Nicolau & Jorge ASSETS 2012 ([DOI](https://doi.org/10.1145/2384916.2384939)); Dunlop & MacKenzie, Sensors 2026 ([PDF](https://strathprints.strath.ac.uk/97298/7/Dunlop-MacKenzie-Sensors-2026-Modelling-and-correcting-the-effects-of-tremor-on-touchscreen.pdf)) | keksalarda sakrovchi tegish → qo'shimcha harf; titrash ≥ 65 yoshda ~5.8% | "Tegish sakrashi filtri" g'oyasi |

O'zbek tili bo'yicha 2023–2026: avtomatik punktuatsiya, bo'sh joy tuzatish yoki gap darajasidagi diakritika tiklash ishlari
**topilmadi** (faqat lingvistik maqolalar, masalan Xabibullayeva 2026 — messenjerlar punktuatsiyani soddalashtiryapti). Ya'ni F1 va F2
ning o'zbekcha versiyasi — ochiq maydon.

**Raqobatchilar (WebSearch 2026-10-27):**
- Gboard — 2025-10 dan avtomatik o'zgartirilgan so'z ajratib ko'rsatiladi, bosilsa asl shakl taklif qilinadi ([Android Authority](https://www.androidauthority.com/gboard-tap-to-undo-auto-corrections-3604970));
  2026-07 teardown — taklifdan keyingi avtomatik bo'sh joyni o'chirish sozlamasi sinovda ([Android Authority](https://androidauthority.com/gboard-spaces-after-autocorrect-suggestions-apk-teardown-3689011)).
  Ya'ni so'zga bosib tuzatish — Gboard'da bor (F3 bizda — tenglashish + mavjud xatoni tuzatish). Bo'sh joy tushib qolganini bo'lish — tasdiqlanmadi.
- HeliBoard — imlo tekshiruvi oynasini o'chirish, avtotuzatish ishonchi slayderi ([F-Droid](https://f-droid.org/packages/helium314.keyboard)); bo'linish/qayta taklif — tasdiqlanmadi.
- Samsung One UI 8.5 — klaviaturada yangi yozish funksiyasi yo'q (asboblar paneli qisqardi, "Now Nudge" AI) ([SamMobile](https://www.sammobile.com/news/you-can-still-resize-samsung-keyboard-one-ui-8-5-just-not-as-quickly/)); One UI 9 klaviaturasi haqida — topilmadi.
- Yandex Klaviatura — YandexGPT bilan matnni tuzatish/sinonim (server) ([Habr](https://habr.com/ru/articles/826574)); o'zbek yangi alifbosi yo'q.
- Apostrofsiz o'zbek matnini butunlay tiklash — hech qaysi klaviaturada topilmadi (faqat neyron model demo — Mark-38M).

**Rad etilgan (1.7.0 tahlili):** neyron diakritika (Mark-38M — ONNX runtime = tashqi kutubxona, D-002; 42 MB; litsenziya tasdiqlanmadi);
LLM bilan tuzatish (Tap&Say, Yandex GPT, Gboard Writing Tools — server yoki 1+ GB model); VelociTap uslubida butun gapni dekodlash
(murakkablik 5, yozish odatini o'zgartiradi); titrashni tashqi sensor bilan tuzatish (Dunlop 2026 — uzuk sensori); bo'sh joyni avtomatik
qo'yish (D-013); ovozli yozish (D-043). Kechiktirilgan: "Bosh harflar bilan ibora" (murakkablik 3, "o'lik so'z" tetigi F2 bilan
to'qnashadi — F2 o'lchovidan keyin), "Ortiqcha bo'sh joy" (F2 ning 2-bosqichi, 1.7.x), PunctHints (`Predictor` da F2 bilan to'qnashadi).

**Tanlov:**

| # | Funksiya | Foyda | Murakk. | Noyob | Sof klass | O'lchanadigan maqsad |
|---|---|---|---|---|---|---|
| F1 | ★ Butun matnni tiklash ("Aa") | 4 | 2 | ★ | `TextRestorer` | ta'sirlangan so'z ≥ 94%, yolg'on o'zgarish ≤ 0.4%, so'z xatosi −85% |
| F2 | Tushib qolgan bo'sh joy | 4 | 2 | ★ (o'zbekcha) | `SpaceSplit` | R@3 ≥ 75% (uzc ≥ 65%), qo'shni harf R@3 ≥ 60%, yolg'on ≤ 0.3% so'z |
| F3 | Söz ustida tuzatiş | 4 | 2 | — (Gboard: bor) | `WordAtCursor` | so'z ichida opechatka top-3 ≥ 85%, tiklash top-3 ≥ 93%, matn butunligi 100% |

F2 va F3 — har kungi yozish sifati/tezligi; F1 — ★ o'zbek yangi alifbosi uchun noyob.

**Fayllar xaritasi — parallel yozish:**

| Fayl | F1 | F2 | F3 | Izoh |
|---|---|---|---|---|
| yangi sof klass + test | `TextRestorer`, `TextRestorerTest` | `SpaceSplit`, `SpaceSplitTest` | `WordAtCursor`, `WordAtCursorTest` | to'qnashuv yo'q |
| baholash (`tests/`, `run_tests.sh` ga KIRMAYDI) | `TextRestoreEval` | `SpaceEval` | `RecorrectEval` | korpus — D-041 bo'linmasi |
| `Predictor` | — | ✔ `predict()` (tuzatishlardan keyin 1 blok), `display()`, bayroq + adapter | — | faqat F2 |
| `AlifboIME` | `convertField` (2 qator) + yangi `restoreText` | `onPick`: `mine` shartiga 1 qism | `updateSuggestions` (kontekstdan oldin 6–8 qator, emoji/swap shartiga `rec`), `onPick` boshi 1 qator + yangi `pickRecorrect`, `onUpdateSelection` else-tarmog'i 1 qator, `onFinishInputView` 1 qator | turli metodlar; `onPick` — F2 → F3 tartibida birlashtirish |
| `SkeletonIndex`, `NgramModel`, `Suggester`, `LanguagePack`, `Suffixes` | faqat o'qish | faqat o'qish | — | hech kim o'zgartirmaydi |
| `CandidateView`, `KeyboardView`, `Layouts`, `Settings`, `SetupActivity`, assets, `tools/*.py` | — | — | — | hech kim tegmaydi |
| `tools/run_tests.sh` | +1 | +1 | +1 | faqat qo'shish |
| `docs/` | ✔ | ✔ | ✔ (+ D-049 maxfiylik, CLAUDE.md QAT'IY QOIDA 4 qatori — koordinator) | har agent o'z bandi |

Versiya 1.7.0, `versionCode 17` (`app/build.gradle.kts` va `build-apk.sh` birga), DECISIONS D-047…D-049 — **koordinator**. Har biridan
keyin `tester` + `privacy-guard`; F1 va F2 — `linguist` ham (FP misollari, ko'p ma'noli juftlar).

---

#### F1 · ★ Butun matnni tiklash — "Aa" apostrofsiz matnni gap konteksti bilan to'g'rilaydi (`TextRestorer`)

**Nima qiladi.** "Aa" (yoki uning tanlovlari) bosilganda matn o'girilgach, apostrofsiz/belgisiz yozilgan so'zlar ham gap konteksti
bo'yicha tiklanadi. Hozir apostrofsiz lotin matnda "Aa" `CONV_SAME` qaytaradi va faqat yo'nalishlar tanlovini ochadi.
1. Özbekça faol: `ozbekiston togri yol tanladi` → `Özbekiston töğri yöl tanladi`; `xayotimda birinchi marta` → `hayotimda birinchi marta`.
2. Aralash eski lotin: `Men o'zbekman, ogli ham` → `Men özbekman, öğli ham` (`o'` — `Transliterator`, `ogli` — tiklash).
3. Kontekst: `Gap yoq` → `Gap yöq` (D-039 bigram qoidasi); `bir oz kuting` → `oz` qoladi (`bir oz` bigrami); ma'nosi ikki xil so'zlar
   (`qoşiq/qöşiq`, `sahar/şahar`) — faqat kontekst ≥ 5× kuchli bo'lsa.
4. Ўзбекча faol: kirill matn avval kirillda tiklanadi, keyin o'giriladi: `Кандай ахволдасиз` → Aa → `Qanday ahvoldasiz`;
   "Aa" bosib turib → `Ўзбекча` → `Қандай аҳволдасиз` (o'girishsiz faqat tiklash — hozir `CONV_SAME`).
5. "Eski: oʻ sh" tanlovi (Özbekça faol, lotin matn): `ozbek` → avval `özbek` → `oʻzbek`.
6. O'zgarmaydi: gap o'rtasidagi bosh harfli so'z (`Roza`, `Boris`) — faqat lug'atda bosh harfli variant bo'lsa; BUTUNLAY KATTA so'z;
   raqam aralash, `@`, `#`, `http`, `www` bilan boshlangan yoki `/` `.` bilan yopishgan token (URL/email); foydalanuvchi ≥ 2 marta
   yozgan so'z; matn > 10 000 belgi (faqat o'girish, avvalgidek). Ru/en faol — tiklash yo'q (D-026: o'zbek paketi xotirada emas).
7. Natija ko'rsatiladi: maslahat `"N söz tiklandi · ⌫ — qaytariş"` (N = 0 bo'lsa mavjud matn); darhol ⌫ — asl matn (mavjud D-023 mexanizmi).

**Asos:** Náplava va b. LREC 2018 — lug'at + kontekst bazasi diakritika tiklashda kuchli; bizda so'z darajasida (`Predictor.restorations`,
faqat chap kontekst) top-1 93.7% (D-039). Butun matnda o'ng kontekst ham bor → Viterbi. Neyron variant (Mark-38M, 2026, o'zbek ham)
vazifaning dolzarbligini ko'rsatadi, lekin 42 MB ONNX — rad. Raqobatchilarda yo'q.

**Sof klass** (Android'siz, lambda'siz):
```java
final class TextRestorer {
    static final int MAX_CHARS = 10000, MAX_VARIANTS = 3, MIN_LETTERS = 2;
    static final double ALPHA = 0.4;                                   // stupid backoff (Brants 2007)
    static final double KEEP_BONUS = Math.log(Predictor.RESTORE_RATIO); // yozilgan shakl ustunligi (ln 5) — D-039 bilan bir xil
    interface Model {
        int freq(String key);                 // Suggester.freq (yo'q — −1); key = PersonalWords.key
        int count(String prev, String w);     // NgramModel.count(lang.canonical(prev), lang.canonical(w)); prev "<s>" bo'lishi mumkin
        int total(String prev);               // NgramModel.total
        long totalFreq();                     // Suggester.totalFreq
        boolean keep(String key);             // shaxsiy ≥ 2 marta yozilgan yoki yashirilgan → o'zgartirilmaydi
        boolean rude(String key);             // Blocklist → bu variant olinmaydi
        boolean properForm(String key);       // lug'atdagi ko'rinishi bosh harfli (Suggester.form)
        String form(String key);              // ko'rinish (Suggester.form, yo'q — key)
    }
    static final class Result {
        final String text; final int changed;
        int map(int inputOffset);             // kirish matnidagi joy → chiqishdagi joy (o'zgargan token ichida — token oxiri)
    }
    static Result restore(String text, Lang lang, SkeletonIndex skel, Model m, boolean tutuq);
    static boolean mostlyScript(CharSequence text, boolean latin);    // harflarning ≥ 50% shu yozuvda (bo'sh — false)
}
```
**Algoritm.**
- Tokenlash: harf + so'z ichidagi `' ʼ ‘ ’ ʻ` → so'z; qolgani ajratgich, bayt-bayt saqlanadi. Gap chegarasi `. ! ? … \n` → keyingi so'z
  konteksti `<s>`; vergul, `; : ( ) « » " —` — kontekst uziladi (unigram backoff; `Predictor.context` qoidasi bilan bir xil).
- Har so'z: `key = PersonalWords.key(token)`; nomzodlar = `[key]` + `skel.exact(key, MAX_VARIANTS)` (faqat belgi QO'SHADI — `restores`,
  f > 0). Yozilgan kalit lug'atda f = 0 bo'lsa — variant f ≥ `Predictor.RESTORE_MIN_KNOWN` (3). Gap o'rtasida bosh harfli → faqat
  `properForm` variantlar. `keep(key)`, < `MIN_LETTERS`, KATTA, raqamli, URL/email token → faqat `[key]`. `rude(v)` → v olinmaydi.
- Ball: `ln P(w|prev)`, `P = count/total` (count > 0) aks holda `ALPHA · (max(freq,0)+1) / totalFreq`; yozilgan kalitga `+KEEP_BONUS`.
  Viterbi gap bo'yicha (≤ 4 holat/so'z) — o'ng kontekst keyingi so'z o'tishi orqali hisobga olinadi.
- Chiqish: o'zgargan so'z `Suggester.matchCase(m.form(k), token)`; `tutuq && lang.oldLatin` → `'` → `ʼ` (D-030); `changed` — soni.

**Android ulanish (`AlifboIME`, faqat `convertField` + yangi metod):** ikkala tarmoqdagi `Transliterator.convert(orig, mode, tutuq)` →
`restoreText(orig, mode)`; kursor joyi (`newCur`) — `Result.map` orqali (pastda). Yangi `restoreText`:
- `lp = activePack()`; `lp == null || lp.skel == null || lp.ngrams == null` → faqat `Transliterator.convert` (avvalgidek).
- `lp.lang == Lang.UZ`, `mode ∈ {TO_NEW, TO_OLD}`, `mostlyScript(orig, true)` → `r = restore(convert(orig, TO_NEW), UZ, …)`;
  `TO_OLD` bo'lsa natija yana `convert(r.text, TO_OLD)`.
- `lp.lang == Lang.UZ_CYRL`, `mostlyScript(orig, false)`, `mode ∈ {TO_NEW, TO_CYRILLIC}` → `r = restore(orig, UZ_CYRL, …)`, keyin
  `convert(r.text, mode)` (`TO_CYRILLIC` — identik).
- Boshqa holat — faqat `convert`. `Model` adapteri: `lp.dict`, `lp.ngrams`, `lp.block` (`blockRude` bo'lsa), `personal` (faqat `LEARN`
  yoqiq va `!incognito` bo'lsa; `count ≥ PersonalWords.MIN_COUNT` yoki `isHidden`).
- Butun maydonda kursor: hozirgi `newCur = convert(orig.substring(0, cur)).length()` o'rniga — uz yo'li: `r.map(convert(orig.substring(0,
  cur)).length())`; uzc yo'li: `convert(r.text.substring(0, r.map(cur))).length()`. Belgilangan matn tarmog'i — o'zgarishsiz (`commitText`).
- Maslahat: `r.changed > 0` → `"r.changed söz tiklandi · ⌫ — qaytariş"`, aks holda mavjud matn. Sozlama yo'q (bosilgandagina ishlaydi,
  ⌫ bilan qaytadi).

**Maxfiylik:** yangi o'qish yo'q (D-023 dagi o'sha istisno — faqat bosilganda); hech narsa saqlanmaydi va **o'rganilmaydi** (`personal`
faqat o'qiladi, `learn` chaqirilmaydi); parol/email/URL/raqam maydonlarida "Aa" o'chiq (mavjud `convertTool`); log yo'q.

**Testlar** (`tests/TextRestorerTest.java`; `run_tests.sh`: `CORE` + `$K/TextRestorer.java`; kichik lug'at — `Suggester.load(text("…"))`,
n-gram — `NgramModel.load`, indeks — `SkeletonIndex.build`, `SkeletonIndexTest` uslubida):
1. `ozbekiston togri` → `özbekiston töğri` (bosh harf saqlanadi: `Ozbekiston` → `Özbekiston`); `changed == 2`.
2. Bigram: `gap→yöq` ≫ `gap→yoq` → `Gap yoq` → `Gap yöq`; `bir→oz` bigram bor → `bir oz` o'zgarmaydi.
3. O'ng kontekst: faqat `yöl tanladi` bigrami bor (chapda `<s>`) → `yol tanladi` → `yöl tanladi` (greedy chap-kontekst buni bilmaydi).
4. `KEEP_BONUS`: yozilgan so'z f=10, variant f=40, kontekst yo'q → o'zgarmaydi; variant f=60 → o'zgaradi.
5. Belgi olib tashlanmaydi: `şox` ↛ `sox…`; `maʼno` (tutuq bor) o'zgarmaydi; `mano` → `maʼno` (`tutuq=true`), `ma'no` (`false`).
6. Atoqli ot: gap o'rtasida `Roza` (lug'atda faqat kichik harfli `röza`) → o'zgarmaydi; `Ozbekiston` gap o'rtasida → `Özbekiston` (lug'atda bosh harfli).
7. Tegilmaydi: `VAZ`, `ali1990`, `@ozod`, `#togri`, `www.togri.uz`, `ozod@mail.uz`.
8. `keep`/`rude`: shaxsiy ≥ 2 → o'zgarmaydi; qo'pol variant → olinmaydi.
9. Ajratgichlar bayt-bayt: `"togri,  yoq!\n\nozbek"` — bo'sh joylar, qatorlar, tinish belgilari o'z joyida; vergul kontekstni uzadi.
10. uzc: `кандай ахвол` → `қандай аҳвол`; `ъ`: `маълумот` yozilgan `малумот` → `маълумот`.
11. `map`: o'zgarishsiz matnda `map(i) == i`; `mano tort` (`maʼno`, +1) → `map(5) == 6`; matn oxiri → chiqish uzunligi.
12. `mostlyScript`: `"salom дўст"` lotin ≥ 50% → true; bo'sh → false; faqat raqam → false.
13. `MAX_CHARS` dan uzun → `text` aynan o'sha, `changed == 0`.
14. Tezlik (haqiqiy `uz` paketi, JDK): 1000 so'zli matn < 50 ms; qo'shimcha xotira (vaqtinchalik) < 1 MB.

**Oflayn baholash** (`tests/TextRestoreEval.java`, `RestoreEval` uslubida): Leipzig `uzb_community_2017` (kirill → yangi lotin), **D-041
ajratilgan qismi**, 3 urug' × 2000 gap. Ssenariylar: A — `ö→o, ğ→g`, `ʼ/'` o'chadi (`ş ç` qoladi — `sh/ch` dan aniq tiklanadi); B — A +
so'zlarning 20% ida `x↔h`; C — uzc `ў→у қ→к ғ→г ҳ→х`, `ъ` o'chadi (faqat ma'lumot — uzc Leipzig o'qitishda ishlatilgan).
Metrikalar: M1 ta'sirlangan so'zlar (asl shaklida belgi bor) to'g'ri tiklangan ulushi; M2 ta'sirlanmagan so'zlarga yolg'on o'zgarish;
M3 so'z xatosi oldin/keyin (nisbiy kamayish); M4 Viterbi vs "greedy" (har so'zga `Predictor.restorations` top-1, chap kontekst); M5 tezlik.
**Qabul:** A: M1 ≥ 94%, M2 ≤ 0.4%, M3 ≥ −85%; B: M1 ≥ 90%; M4 Viterbi ≥ greedy + 0.5 pp (bajarilmasa — greedy ishlatiladi, kod
soddaroq; DECISIONS'da yoziladi); M5 ≤ 50 ms / 1000 so'z; APK +0. Qo'lda (TESTING.md): Telegram'da 2000 belgilik apostrofsiz xabar,
Android 5 telefonda "Aa" ≤ 300 ms, ⌫ qaytaradi, kursor joyi to'g'ri.

**Xavflar:** korpusdagi o'z imlo xatolari (`xoxlamas`) — linguist ko'rib chiqadi; ma'nosi ikki xil juftlar — `KEEP_BONUS`; uzun maydon
asosiy oqimda — `MAX_CHARS` va tezlik testi; kursor xaritasi (tutuq +1 belgi) — 11-test; uzc/uz paketi faol emas — jim o'tkaziladi.
**Rad etilgan variantlar:** yozish paytida avtomatik tiklash (D-013); ikki paketni yuklash (Özbekça faol, kirill matn uchun — D-026);
2-tahrir tuzatishni ham qo'shish (D-014 — butun matnda yolg'on o'zgarishlar); neyron model (D-002, hajm).
**Fayllar:** `TextRestorer.java` (yangi), `AlifboIME.java` (`convertField`, `restoreText`), `tests/TextRestorerTest.java`,
`tests/TextRestoreEval.java`, `tools/run_tests.sh`, docs (ARCHITECTURE + CLAUDE.md xaritasi qatori, TESTING, CHANGELOG).

---

#### F2 · Tushib qolgan bo'sh joy (`SpaceSplit`)

**Nima qiladi.** Yozilayotgan so'z "o'lik" (lug'atda yo'q, korpusda uchragan davomi yo'q, shaxsiy emas, uz'da to'g'ri qo'shimchali shakl
emas), lekin ikki ma'lum so'zga bo'linsa — **taklif** `chap o'ng` (faqat taklif, D-013; tanlansa `chap o'ng ` yoziladi).
1. `salomqalaysan` → o'rtada `salom qalaysan`; `olibkeldim` → `olib keldim`; `rahmatkatta` → `rahmat katta`.
2. Böşliq o'rniga qo'shni harf (böşliq ustidagi tugmalar): `salombqalaysan` → `salom qalaysan`; ru `приветмкак` → `привет как`; en `thankyou` → `thank you`.
3. Tuzatish/tiklash bilan birga: tiklash va 1-tahrir tuzatish birinchi, bo'linish — keyingi bo'sh o'rin (yoki boshqa nomzod yo'q bo'lsa o'rtada).
4. Bo'linmaydi: lug'atdagi qo'shma so'z (`kitobxon`, `bugun`); `Suffixes.wellFormed` (`universitetlarimizda`); gap o'rtasidagi bosh harfli
   so'z (`Abdulaziz`); BUTUNLAY KATTA; raqamli; < 5 harf; shaxsiy ≥ 2 marta; bo'laklardan biri qo'pol yoki yashirilgan.
5. Böşliq bosilgach taklif yo'qoladi (avtomatik almashtirish yo'q); ⌫ bilan so'z oxiriga qaytilsa yoki F3 bilan so'z ustiga bosilsa — yana chiqadi.

**Asos:** Bast va b. 2021/2023 — bo'sh joy xatolari alohida, keng tarqalgan xato turi (neyron yechim F1 87.5–99%); VelociTap (CHI 2015) —
dekoder bo'sh joyni tiklay oladi. Bizda hozir `salomqalaysan` — hech qanday taklif yo'q (1-tahrir emas, davomi yo'q).

**Sof klass:**
```java
final class SpaceSplit {
    static final int MIN_LEN = 5, MIN_PART = 2, MAX_OUT = 2;
    static int MIN_FREQ = 20;                         // SpaceEval bilan tanlanadi: {5, 10, 20, 50}
    static final double BIGRAM_BONUS = Math.log(20), NEIGHBOR_PENALTY = Math.log(4);
    interface Model { int freq(String key); int count(String a, String b); boolean wellFormed(String key); }
    /** key — PersonalWords.key (kichik harf); natija — "chap o'ng" kalitlar, ball bo'yicha, ≤ n */
    static List<String> splits(String key, Lang lang, Model m, int n);
    /** böşliq ustidagi harflar: uz/en "cvbnm", ru "смитьб", uzc "смить" */
    static String spaceNeighbors(Lang lang);
}
```
Qoidalar: (a) tushib qolgan: `i ∈ [MIN_PART, len − MIN_PART]`, `l = key[0,i)`, `r = key[i,len)`; (b) qo'shni harf: `key[i] ∈ spaceNeighbors`,
`l = key[0,i)`, `r = key[i+1,len)`, ikkalasi ≥ `MIN_PART`. `fl = freq(l) ≥ 1` (yoki `wellFormed(l)`), `fr = freq(r) ≥ 1` yoki
`wellFormed(r)` (→ `fr = MIN_FREQ`); qabul: `count(l, r) > 0` **yoki** `fl ≥ MIN_FREQ && fr ≥ MIN_FREQ`. Ball = `ln(1+fl) + ln(1+fr)` +
(`count > 0` ? `BIGRAM_BONUS + ln(1+count)` : 0) − ((b) ? `NEIGHBOR_PENALTY` : 0). Takrorsiz, ≤ n. `spaceNeighbors` — `Lang.rows[2]`
ichida bo'lishi va `Layouts` dagi böşliq oralig'iga (± 0.5 tugma) tushishi testda tekshiriladi; farq bo'lsa geometriyaga moslanadi.

**Android ulanish — faqat sof qatlam + 1 qator `AlifboIME`:**
- `Predictor`: `public boolean spaceSplit = true;` + `SpaceSplit.Model` adapteri (`dict.freq`, `base.count(bkey(a), bkey(b))`,
  `sfx != null && Suffixes.wellFormed(k, md)`). `predict()` da `corrections` siklidan **keyin**:
  `if (spaceSplit && !c.prefix.isEmpty() && keys.size() < n && splittable(c, pref)) for (k : SpaceSplit.splits(pref, lang, sm, MAX_OUT)) …`
  — `seen`, `rejected` har bo'lak uchun (`rejected(l) || rejected(r)` → o'tkaziladi). `splittable`: `pref.length() ≥ MIN_LEN`, `!dict.contains`,
  `!dict.hasContinuation(pref, 1)`, shaxsiy `count < MIN_COUNT`, `!(sfx != null && Suffixes.wellFormed)`, KATTA/raqam yo'q, gap o'rtasida
  bosh harf emas (`!(isUpperCase(prefix[0]) && !c.sentenceStart())`). `contextRank = true` da ham ishlaydi (o'sha joyda).
- `display()`: kalitda bo'sh joy bo'lsa — har bo'lak alohida (`form`, tutuq), birinchisi `matchCase(…, c.prefix)`, ikkinchisi lug'at ko'rinishida.
- `AlifboIME.onPick`: `boolean mine = …` ga `&& word.indexOf(' ') < 0` — ikki so'zli taklif **o'rganilmaydi** (shaxsiy lug'atga bo'sh
  joyli "so'z" tushmasin). Boshqa o'zgarish yo'q (`commitText(word + " ")` ikki so'zni to'g'ri yozadi).

**Maxfiylik:** yangi o'qish yo'q (o'sha 100 belgilik `Context`), saqlash yo'q, o'rganilmaydi; parol/texnik maydonlarda takliflar o'chiq.

**Testlar** (`tests/SpaceSplitTest.java`; `run_tests.sh`: `CORE` + `$K/SpaceSplit.java`):
1. `salomqalaysan` (salom:500, qalaysan:80, bigram 30) → [`salom qalaysan`].
2. Qo'shni harf: `salombqalaysan`, `salomnqalaysan` → `salom qalaysan`; `salomaqalaysan` (a — qo'shni emas) → bo'sh.
3. Bigram ustunligi: `bugunkeldi` — `bugun keldi` (bigram bor) va `bu gunkeldi` (yo'q) → faqat/birinchi `bugun keldi`; ikki
   to'g'ri bo'linishdan bigramlisi birinchi.
4. `MIN_FREQ`: bigramsiz va bo'lak f < `MIN_FREQ` → bo'sh; bigram bilan f ≥ 1 yetarli.
5. `MIN_PART`: `asalom` → `a salom` emas.
6. `wellFormed(r)`: `kitobkitoblarimizda` → `kitob kitoblarimizda`.
7. `spaceNeighbors(l)` ⊂ `l.rows[2]` (4 til) va `Layouts` böşliq oralig'ida.
8. `Predictor.predict`: lug'atdagi `kitobxon`, davomi bor `salomla…`, `wellFormed` shakl, gap o'rtasida `Abdulaziz`, `PDF`, `ali1990` → bo'linish yo'q.
9. `predict` tartibi: tuzatish bor bo'lsa birinchi u, bo'linish keyin; hech narsa bo'lmasa bo'linish o'rtada.
10. Qo'pol bo'lak → yo'q; shaxsiy ≥ 2 → yo'q; yashirilgan bo'lak → yo'q.
11. `display`: `Salomqalaysan` → `Salom qalaysan` (birinchi bo'lak bosh harf, ikkinchisi lug'at ko'rinishida); `ma'noyöq` → `maʼno yöq`
    (`tutuq = true`, bo'laklar lug'atda); bo'linish o'zi tiklash qilmaydi (`manoyoq` → bo'laklar lug'atda bo'lmasa — bo'sh).
12. `spaceSplit = false` → mavjud `PredictorTest`, `Integration150Test`, `SuffixesTest` o'zgarishsiz; `true` da ham o'tadi.
13. Tezlik: `splits` o'rtacha < 0.1 ms, maksimum < 1 ms (24 harf, haqiqiy uz paketi).

**Oflayn baholash** (`tests/SpaceEval.java`): `PredictEval` bilan bir xil korpus va D-041 bo'linmasi (uz/uzc — Leipzig, ru/en — Tatoeba),
har til 3 urug' × 2000 gap. Har gapda tasodifiy qo'shni juft (ikkalasi ≥ 2 harf, faqat harf) (i) bo'sh joysiz qo'shiladi, (ii) bo'sh joy
o'rniga tasodifiy `spaceNeighbors` harfi; so'z oxirida (bo'sh joydan oldin), oldingi so'zlar to'g'ri. **R1** — o'rtada, **R3** — top-3.
Yolg'on: toza gaplarning har so'zida (so'z oxirida) bo'linish top-3 da (**FP3**) va o'rtada (**FP1**); yozish davomida (prefiks ≥ 5) (**FPp**).
**Qabul:** (i) R3 ≥ 75% uz/ru/en, ≥ 65% uzc; R1 ≥ 60%; (ii) R3 ≥ 60%; FP3 ≤ 0.3%, FP1 ≤ 0.1%, FPp ≤ 0.3%; `PredictEval` KSR va 2 harfdan
top-3 regressiyasi ≤ 0.1 pp; `predict` p95 +≤ 0.3 ms; APK +0. `MIN_FREQ` — avval FP chegarasi, keyin eng yuqori R3. Mezon
bajarilmasa — `spaceSplit = false` (D-041 kabi), natija DECISIONS'da.

**Xavflar:** agglyutinativ so'zning tasodifiy bo'linishi (`kelajak` → `kel ajak`? — lug'atda bor, tetiklanmaydi; lug'atda yo'q noyob
shakllar — FP o'lchovi); ismlar (gap boshidagi `Abdulaziz` — bosh harf qoidasi faqat gap o'rtasida; gap boshida FP o'lchanadi);
`Predictor` da F1 (1.6.0) kodi yonida — mavjud testlar to'liq o'tsin.
**Rad etilgan variantlar:** böşliqda avtomatik bo'lish (D-013); 3 va undan ko'p bo'lak (nomzodlar portlaydi, foydasi kam); bo'sh joy
qo'yilgandan keyin oldingi so'zni almashtirish (AlifboIME'da `pickSwap` kabi yo'l kerak — "Ortiqcha bo'sh joy" bilan 1.7.x da);
neyron segmentatsiya (D-002).
**Fayllar:** `SpaceSplit.java` (yangi), `Predictor.java`, `AlifboIME.java` (`onPick` 1 shart), `tests/SpaceSplitTest.java`, `tests/SpaceEval.java`,
`tools/run_tests.sh`, docs (ARCHITECTURE + xarita, TESTING, CHANGELOG).

---

#### F3 · Söz ustida tuzatiş — kursor so'z ichida bo'lsa takliflar butun so'z uchun (`WordAtCursor`)

**Nima qiladi.** Foydalanuvchi kursorni (barmoq, böşliqda surish yoki imlo tekshiruvi chizig'i ustiga bosib) so'z **ichiga** qo'ysa,
takliflar butun so'z uchun hisoblanadi (tiklash, tuzatish, F2 bo'linish, davomlar) va tanlansa **butun so'z** almashadi, kursor yangi so'z
oxirida, bo'sh joy qo'shilmaydi.
1. `Bugun mak|tbga bordim` → takliflar: o'rtada `maktabga` → `Bugun maktabga| bordim`.
2. Imlo tekshiruvi (D-032) `xayotimda` ni belgilagan — ustiga bosiladi → `hayotimda`; `to|gri` → `töğri`.
3. So'z oxirida, keyin matn bor: `salom| dunyo` → taklif tanlansa ikkinchi bo'sh joy qo'shilmaydi (hozir `salom  dunyo`), kursor mavjud
   bo'sh joydan keyin; `salom|, dunyo` — bo'sh joysiz, kursor so'z oxirida.
4. Hozirgi xato tuzatiladi: kursor so'z ichida bo'lsa takliflar faqat chap bo'lak uchun edi va tanlansa `kitob obni` kabi buzilardi.
5. Ishlamaydi (hozirgidek): parol/email/URL/raqam maydon (takliflar o'chiq), belgilangan matn, so'z > 32 belgi, kursor so'z boshida
   (chap bo'lak bo'sh), ilova `getTextAfterCursor` da `null` qaytarsa; emoji qidiruvi va raqam paneli holatlari.

**Asos:** TapFix (Sensors 2025) — so'zga bosib tuzatish kursorli usullardan 43–44% tez; JustCorrect (UIST 2020) — −12.8%; Gboard'da bor.
Bizda imlo tekshiruvi xatoni ko'rsatadi, lekin klaviatura uni to'g'ri almashtira olmaydi — bu bo'shliq yopiladi.

**Sof klass:**
```java
final class WordAtCursor {
    static final int AFTER_WINDOW = 32, MAX_WORD = 32;
    final String left, right;          // kursordan oldingi va keyingi so'z bo'laklari (left bo'sh emas)
    final char next;                   // so'zdan keyingi belgi (0 — matn oxiri / noma'lum)
    /** null — kursor so'zda emas, left bo'sh, so'z > MAX_WORD yoki after == null */
    static WordAtCursor find(CharSequence before, CharSequence after);
    String word();                     // left + right
    boolean inside();                  // right bo'sh emas
    /** Predictor.context uchun: before + right (so'z kursor oxirida turgandek) */
    String contextText(CharSequence before);
    /** tanlangan so'zdan keyin kursor qancha suriladi: next bo'sh joy bo'lsa +1, aks holda 0 */
    int skipAfter();
}
```
So'z belgisi — `Suggester.currentWord` bilan **bir xil** qoida (`Character.isLetter` yoki `Suggester.norm(c) == '\''`); `left` =
`Suggester.currentWord(before)`; `right` — `after` boshidagi so'z belgilari, oxiridagi apostroflar kesiladi (`trimApostrophes`).
`inside() == false` bo'lsa obyekt faqat `next` uchun qaytadi (`next` bo'sh joy yoki `.,!?;:)»"` bo'lsa), aks holda null.

**Android ulanish (`AlifboIME`):**
- Maydonlar: `private WordAtCursor rec;` `private boolean afterEmpty;` (matn oxirida yozilmoqda — qayta o'qilmaydi).
- `onUpdateSelection` else-tarmog'i (kursor ko'chdi): `afterEmpty = false;`. `onFinishInputView`/`onStartInputView`: `rec = null; afterEmpty = false;`.
- `updateSuggestions()`: takliflar shartlari tekshiruvidan **keyin**, `Predictor.context` dan oldin:
  `CharSequence before = ic.getTextBeforeCursor(Predictor.WINDOW, 0); rec = null;`
  `if (!afterEmpty) { CharSequence after = ic.getTextAfterCursor(WordAtCursor.AFTER_WINDOW, 0); if (after != null && after.length() == 0) afterEmpty = true; else rec = WordAtCursor.find(before, after); }`
  `Predictor.Context c = Predictor.context(rec != null && rec.inside() ? rec.contextText(before) : before);`
  Aqlli tegish (`touchFor`) — hamon chap bo'lak bo'yicha (`Predictor.context(before).prefix`). `rec.inside()` bo'lsa emoji taklifi va
  `swapSuggestion` o'tkaziladi (ular so'z kursor oxirida deb hisoblaydi).
- `onPick(word)` boshi (swap va emoji tekshiruvlaridan keyin): `if (rec != null && pickRecorrect(word, rec)) return;`
- Yangi `pickRecorrect(word, r)`: `beginBatchEdit`; `before` (64) va `after` (`AFTER_WINDOW`) qayta o'qiladi, `WordAtCursor.find` natijasi
  `r` bilan bir xil (`left`, `right`, `next`) bo'lmasa — `endBatchEdit`, `false` (oddiy yo'l). Aks holda `deleteSurroundingText(left.length(),
  right.length())`, `commitText(word, 1)`; `skipAfter() == 1` → `setSelection(p + 1, p + 1)` (`p` = `selStart − left.length() + word.length()`).
  **O'rganilmaydi**; holat: `endChain(false)`, `logic.reset()`, `ownStart = -1`, `tainted = false`, `autoSpace = false`, `expectJump = true`,
  `lastKeyTime = now`, `rec = null`; `candidates.setSuggestions(NONE)`, `updateAutoShift()`.
- Sozlama yo'q ("Takliflar"ga bog'liq). `CandidateView` o'zgarmaydi.

**Maxfiylik (yangi o'qish — D-049):** kursordan **keyin ≤ 32 belgi**, faqat takliflar ruxsat etilgan maydonda (o'sha shartlar: `suggestOn`,
`fieldSuggest`, `!sensitiveField`, paket tayyor), faqat kursor foydalanuvchi tomonidan ko'chirilgan yoki matn o'rtasida yozilayotganda (matn
oxirida yozishda — `afterEmpty`, qayta o'qilmaydi); faqat xotirada, keyingi yangilanishgacha; saqlanmaydi, o'rganilmaydi, log yo'q.
`ClipboardManager` yo'q. Koordinator: DECISIONS D-049 va CLAUDE.md QAT'IY QOIDA 4 dagi "kursordan oldin ko'pi bilan 100 belgi" qatoriga
"kursordan keyin ko'pi bilan 32 belgi (so'z ustida tuzatiş)" qo'shimchasi — **privacy-guard tasdig'i va foydalanuvchi roziligi bilan**.

**Testlar** (`tests/WordAtCursorTest.java`; `run_tests.sh`: `CORE` + `$K/WordAtCursor.java`):
1. `find("Bugun mak", "tbga bordim")` → left `mak`, right `tbga`, next ' ', `word()` = `maktbga`, `inside()`.
2. `find("salom", " dunyo")` → `!inside()`, `skipAfter() == 1`; `find("salom", ", dunyo")` → `skipAfter() == 0`; `find("salom", "")` → null.
3. `find("Bugun ", "maktab")` → null (left bo'sh); `find("", "")` → null; `after == null` → null.
4. Apostrof: `find("o'", "zbek")` → `o'zbek`; `find("maʼ", "no")` → `maʼno`; oxirgi apostrof kesiladi (`'salom'`).
5. Raqam/belgi to'xtatadi: `find("abc", "12")` → `!inside()`; defis: `find("yam-ya", "şil")` → left `ya`.
6. `> MAX_WORD` → null; kirill va lotin bir xil.
7. `contextText("Bugun mak")` = `Bugun maktbga`; `Predictor.context(...)` → `prefix = maktbga`, `prev1 = Bugun`.
8. Matn butunligi (Android'siz simulyatsiya): 2000 tasodifiy (matn, kursor) — `before − left + word + after − right` uzunligi va mazmuni
   kutilganiga 100% teng; `skipAfter` bilan kursor joyi to'g'ri.
9. `Suggester.currentWord` bilan moslik: har `before` uchun `find(before, " ").left.equals(Suggester.currentWord(before))` (bo'sh bo'lmasa).
10. Tezlik: `find` < 0.01 ms.

**Oflayn baholash** (`tests/RecorrectEval.java`): `PredictEval` korpuslari (uz, ru, en; D-041 bo'linmasi), 3 urug' × 1000 gap. Har gapda ≥ 4
harfli so'z buziladi: (a) 1-tahrir opechatka (qo'shni tugma almashuvi, `Corrector` uslubi), (b) uz — apostrofsiz (`ö→o, ğ→g, ʼ` o'chadi),
(c) F2 bilan — keyingi so'z bilan qo'shilgan; kursor so'z ichida tasodifiy joyda (oxirida emas). Baza — hozirgi xatti-harakat (chap bo'lak
bo'yicha `predict` + eski `onPick` simulyatsiyasi: matn to'g'ri bo'lib qolgan ulush); yangi — `contextText` bilan `predict`, to'g'ri so'z
top-1/top-3. Toza so'zlarda: o'rtadagi taklif so'zni o'zgartiradigan tuzatish bo'lgan ulush.
**Qabul:** (a) top-3 ≥ 85%, (b) top-3 ≥ 93%, (c) top-3 ≥ 60% (F2 yoqilgan bo'lsa); baza (a) ≤ 10% (xato mavjudligini tasdiqlaydi); toza
so'zlarda o'rtada yolg'on tuzatish ≤ 1%; matn butunligi (8-test) 100%; `updateSuggestions` matn oxirida yozishda qo'shimcha IPC **0**
(`afterEmpty`, qo'lda tekshiruv — TESTING.md: Android 5/8/15, Telegram, Chrome, Gmail); APK +0.

**Xavflar:** ilovalar `getTextAfterCursor` ni har xil qaytaradi (null, kesilgan) — null → hozirgi yo'l; `onUpdateSelection` kechikishi —
`pickRecorrect` dagi qayta tekshiruv; matn o'rtasida yozishda har tugmada qo'shimcha IPC — faqat `afterEmpty == false` bo'lganda; LayoutSwap
(`swapSuggestion`) va emoji — `inside()` da o'chiq; böşliqda surish (D-034) paytida har qadamda `updateSuggestions` — o'qish ≤ 32 belgi, arzon.
**Rad etilgan variantlar:** so'zni `setComposingRegion` bilan belgilash (ilovalar har xil chizadi, Android 5 da xatolar; oddiy
`deleteSurroundingText` yetarli); kursordan keyin 100 belgi (so'z uchun 32 yetarli — kamroq o'qish); kursor so'z boshida ham ishlash (o'ngdagi
so'zni almashtirish kutilmagan); TapFix uslubida harflar oynasi (yangi UI, murakkablik 4).
**Fayllar:** `WordAtCursor.java` (yangi), `AlifboIME.java`, `tests/WordAtCursorTest.java`, `tests/RecorrectEval.java`, `tools/run_tests.sh`,
docs (ARCHITECTURE + xarita, TESTING qo'lda sinov, CHANGELOG; D-049 — koordinator).

### 2026-10-27 (1.8.0 rejasi)

Foydalanuvchi talabi (2026-10-27): "raqobatchilardan juda oldinlab ketishimiz uchun agentlar maksimal darajada izlanishlar olib
borishsin". Mezon: o'lchanadigan foyda × kundalik ta'sir × o'zbek/yangi alifbo uchun noyoblik × murakkablik ≤ 3 × mantiq Android'siz sof
klassda × uchala funksiya turli fayllarda × `AlifboIME`/`Predictor` ulanishi kichik. Hammasi oflayn, ruxsatsiz, kutubxonasiz, minSdk 21,
lambda'siz; **yangi assets yo'q (APK +0), yangi saqlash turi yo'q, yangi o'qish yo'q** (F1, F2 — o'sha 100 belgilik `before`; F3 — mavjud
shifrlangan fayllarni faqat ko'rsatadi). `Predictor` ga hech kim tegmaydi. Ovozli yozish — D-043.

**1.7.0 saboqlari (mezonlarga ta'siri):** uz lug'atining 63% so'zi f=0, chat so'zlari kam (`qalaysan` f=1) — SpaceSplit uz R3 55%, F3 uz
76% (mezon 75/85%). Shuning uchun: (1) har funksiyada mezon ikki qismga bo'linadi — **yolg'on ishga tushish** (qat'iy, bajarilmasa —
o'chiriladi) va **tiklash** (realistik; ro'yxatda bor so'zlar alohida hisoblanadi); (2) tiklash mezoni bajarilmasa-yu yolg'on chegarada
bo'lsa — yoqiq qoladi va DECISIONS'da yoziladi (D-050 tamoyili); (3) F2 da har bir qoida (so'z) o'z o'lchovi bilan alohida kiradi/chiqadi.

**Ilmiy tadqiqot (WebSearch 2026-10-27; raqamlar — annotatsiya yoki tasdiqlangan ikkilamchi manbadan):**

| # | Manba | Asosiy natija | Bizga moslash |
|---|---|---|---|
| 1 | Nakamura, *Beyond Bilingualism…*, Turkophone ([citedrive](https://www.citedrive.com/en/discovery/beyond-bilingualism-a-discourse-analysis-of-uzbek-russian-code-switching-in-contemporary-uzbekistan)) | Toshkentda o'zbek-rus kod almashinuvining **58%** i gap ichida; rus tili texnik/kasbiy so'zlarda | F1 faqat o'zbek tiliga qarab (bitta ruscha so'z uchun tilni almashtirish — rad) |
| 2 | Azhibekova, Sultan, Baitenova — *Frontiers in AI* 9, 2026 ([Frontiers](https://www.frontiersin.org/journals/artificial-intelligence/articles/10.3389/frai.2026.1925050/abstract)) | qozoqcha imlo: rus klaviaturasidagi o'xshash harf (ka2ru) va unli uyg'unligi — nomzod yaratishning alohida bosqichi; MLM qayta tartib gap aniqligi 80.2 → 85.8% | F1: у→ў, к→қ, г→ғ, х→ҳ nomzodlari (MLM — rad, D-002) |
| 3 | Görmez, Arslan, Elyakan — ACM TALLIP 2025 ([avesis](https://avesis.cumhuriyet.edu.tr/yayin/ace45a0c-271e-4025-b3fa-0a70bed29c6f/developing-deep-learning-models-for-turkish-automatic-punctuation-restoration-using-a-novel-dataset)) | turkcha punktuatsiya: eng yaxshi model F 90.10%, barcha modellar **vergulda eng zaif** | F2: umumiy vergul emas — faqat leksik tetiklar, har biri ≥ 90% aniqlik bilan |
| 4 | Adhikary, Berger, Vertanen — ACL 2021 ([ACL](https://aclanthology.org/2021.acl-long.514)) | qisqartma: unlilar tushiriladi; uchdan bir harf yo'q bo'lsa ham aniq; tezlik 9.6 vs 9.9 WPM (teng) | "Unlisiz qisqartma" g'oyasi — foyda past, 1.8.0 ga kirmadi |
| 5 | Shi, Zhu, Fernandes, Zhai, Oulasvirta — *Typoist*, CHI 2025 ([arXiv](https://arxiv.org/abs/2502.03560v1)) | slip + lapse + mistake xatolarini simulyatsiya | baholash simulyatori g'oyasi (keyingi) |
| 6 | Li & Feit — *WSTypist*, arXiv 2602.06489, 2026 ([arXiv](https://arxiv.org/abs/2602.06489)) | taklifdan foydalanish samaradorlik bahosi va shaxsiy afzallikka bog'liq | F1/F2: maslahat faqat aniq foyda bo'lganda (qat'iy FP) |
| 7 | Citizen Lab, 2024 ([sahifa](https://citizenlab.ca/2024/04/vulnerabilities-across-keyboard-apps-reveal-keystrokes-to-network-eavesdroppers/)) | 9 sotuvchidan 8 tasining bulutli klaviaturasida bosilgan tugmalar tarmoqda ochiq, ~1 mlrd foydalanuvchi | F3: "klaviatura nimani biladi" — va'daning ko'rinadigan isboti |
| 8 | Penn State, CHI ([psu.edu](https://www.psu.edu/news/research/story/user-control-and-transparency-are-key-trusting-personalized-mobile-apps)); arXiv 2603.19196, 2026 | shaxsiylashtirishda nazorat va shaffoflik — ishonch va foydalanish oshadi, maxfiylik xavotiri kamayadi | F3 |
| 9 | Alnfiai & Kabir — *Heliyon* 2024 ([arXiv](https://arxiv.org/abs/2408.10791)) | ko'zi ojizlarda bashorat tezlikni biroz oshiradi, yukni oshiradi; tahrirni tejash tavsiya | F1–F3 TalkBack matnlari; "TalkBack taklif turi" g'oyasi |
| 10 | iOS 26 klaviaturasi — tez yozishda tugma yo'qolishi avtotuzatishni buzgan, 26.4 da tuzatildi (2026-03) ([9to5Mac](https://9to5mac.com/2026/03/18/ios-26-4-fixes-iphone-keyboard/), [TechRadar](https://www.techradar.com/phones/ios-26-4-has-fixed-an-infuriating-keyboard-bug-but-one-problem-has-still-gone-unsolved)) | "AI kontekstli" avtotuzatish kutilmagan almashtirishlar — shikoyatlar | D-013 (faqat taklif) to'g'ri — F1/F2 ham faqat taklif |

O'zbek tili bo'yicha 2023–2026: avtomatik punktuatsiya, til aniqlash yoki "rus klaviaturasida o'zbekcha" tuzatish ishlari **topilmadi**
(faqat sharh maqolalari — o'zbek imlo tekshiruvi gibrid usul tavsiyasi, 2026; lingvistik — punktuatsiya messenjerlarda soddalashmoqda).

**Raqobatchilar (WebSearch 2026-10-27):**
- Gboard — 2026 da yangilik asosan Writing Tools (o'z ko'rsatmalari, ekran konteksti; Gemini Nano, [Android Authority](https://www.androidauthority.com/gboard-writing-tools-upgrade-3668502/));
  oktabr 2026 relizlarida tavsif yo'q. Ko'p tilli rejim — yoqilgan tillardan bir vaqtda takliflar ([APKMirror](https://www.apkmirror.com/?p=301568)); o'zbek
  yangi alifbosi, у→ў tiklash, o'rganilganlar ro'yxati — yo'q/tasdiqlanmadi.
- SwiftKey — mustaqil hisoblar 2026-05-31 da yopildi, shaxsiy lug'at OneDrive'ga ([Windows Central](https://www.windowscentral.com/tag/swiftkey)) — bulutga bog'liqlik kuchaydi.
- Samsung One UI 8.5 — klaviaturada yozish funksiyasi yangilanmadi, asboblar paneli qisqardi ([SamMobile](https://www.sammobile.com/news/you-can-still-resize-samsung-keyboard-one-ui-8-5-just-not-as-quickly/)).
- Apple iOS 26 — avtotuzatish shikoyatlari, 26.4 da tugma aniqligi tuzatildi; o'zbek klaviaturasi iOS 13 dan bor, bashorat — tasdiqlanmadi ([kun.uz](https://kun.uz/en/news/2019/09/20/apples-updated-operating-system-officially-introduces-the-uzbek-language)).
- Yandex Klaviatura — YandexGPT bilan tuzatish/"Emojify"/YandexART fonlari (server) ([Habr](https://habr.com/ru/articles/826574), [Rozetked](https://rozetked.me/news/34009-neyroseti-v-yandeks-klaviature-pomogut-ispravit-i-uluchshit-tekst)); 2026 changelog topilmadi.
- HeliBoard 4.0–4.3-beta1 (2026-06…10) — suzuvchi klaviatura, touchpad, avtotuzatish ishonchi slayderi, sozlanadigan tinish takliflari, bufer takliflari,
  ⌫ dan surib so'z o'chirish ([GitHub](https://github.com/HeliBorg/HeliBoard/releases)). FUTO — swipe ML (ingliz, nightly). FlorisBoard — oxirgisi 0.5.1
  (2025-09-13, [F-Droid](https://f-droid.org/app/dev.patrickgold.florisboard)). Typewise Offline — internetsiz, lekin $24.99 ([AppBrain](https://www.appbrain.com/appstore/typewise-offline-keyboard/ios-1074311276)).
  Fleksy — SDK, "AI qurilmada" (kompaniya da'vosi). AnySoftKeyboard — 2026 ma'lumoti topilmadi.
- **O'zbek bozori:** "O'zbekcha Klaviatura" (Ziipin, 4.6★, ~8 000 sharh — mavzular, stikerlar, bashorat), "Uzbek Keyboard: O'zbekcha" (3.6★, ~1 060 sharh — lotin/kirill,
  ovoz, swipe) ([Google Play](https://play.google.com/store/apps/details?id=com.ziipin.softkeyboard.uzbekistan), [Google Play](https://play.google.com/store/apps/details?id=com.maya.newuzbekkeyboard));
  yangi alifboli ochiq loyiha "Alifbo Klaviatura" (GitHub, 0★, kompilyatsiya qilinmagan; alifbo JSON serverdan, MyMemory tarjima, Tesseract — tarmoq kerak)
  ([GitHub](https://github.com/shaxboz1011/uzbek-klaviatura)); uzbektype.uz — veb yozish trenajyori + konvertor. Play sharhlari matni WebFetch'da o'qilmadi
  (sahifa yuklanmaydi) — shikoyatlar tasdiqlanmadi. **Xulosa:** yangi alifboda ishlaydigan, internetsiz, o'zbek tilini chuqur biladigan klaviatura — hali yolg'iz biz.

**Tanlov:**

| # | Funksiya | Foyda | Murakk. | Noyob | Sof klass | O'lchanadigan maqsad |
|---|---|---|---|---|---|---|
| F1 | ★ Boshqa til rejimida yozilgan o'zbekcha so'z | 4 | 2 | ★ | `CrossLang` | R1 en→uz ≥ 80% (apostrofli) / ≥ 70% (apostrofsiz), ru→uzc ≥ 70%, ru→uz ≥ 65%; yolg'on ≤ 0.1% so'z, opechatkada ≤ 1% |
| F2 | ★ Tinish va imlo maslahati | 3 | 2 | ★ | `PunctHints` | har qoida aniqligi ≥ 90% (defis ≥ 85%); vergul tushib qolganda ≥ 95% holatda chiqadi |
| F3 | Klaviatura nimani biladi | 3 | 2 | — (o'rganilganlar ro'yxati — topilmadi) | `LearnedList` | 3000 so'z + 20 000 ibora ≤ 300 ms (JDK); o'chirilgan so'z takliflarda 0; skrinshot himoyasi |

F1 — kundalik yozish sifati (ikki tilli foydalanuvchi har kuni); F1, F2 — ★ o'zbek tili/yangi alifbo uchun noyob; F3 — maxfiylik va'dasining isboti.

**Fayllar xaritasi — parallel yozish:**

| Fayl | F1 | F2 | F3 | Izoh |
|---|---|---|---|---|
| yangi sof klass + test | `CrossLang`, `CrossLangTest` | `PunctHints`, `PunctHintsTest` | `LearnedList`, `LearnedListTest` | to'qnashuv yo'q |
| baholash (`tests/`, `run_tests.sh` ga KIRMAYDI) | `CrossEval` | `PunctEval` | — | korpus — D-041 bo'linmasi |
| `AlifboIME` | `loadSwapWords` (1 shart), `swapSuggestion` (LayoutSwap siklidan keyin 1 blok + umumiy yordamchi `swapOut`) | `updateSuggestions` (599-qatordan keyin 1 qator), yangi `punctSuggestion`/`pickPunct`, `onPick` boshi 1 qator, `onHide` boshi 1 qator, maydonlar, `onStartInputView` 1 qator | — | turli metodlar; birlashtirish **F1 → F2** |
| `LayoutSwap`, `Transliterator`, `UzMorph`, `Lang`, `Suggester` | faqat o'qish | faqat o'qish | — | hech kim o'zgartirmaydi |
| `PersonalWords`, `PersonalPhrases` | — | — | ✔ (faqat yangi metodlar oxiriga) | |
| `SetupActivity` | — | — | ✔ ("Eslab qoliş" kartasi + yangi dialoglar) | |
| `Predictor`, `CandidateView`, `KeyboardView`, `Layouts`, `Settings`, assets, `tools/*.py` | — | — | — | hech kim tegmaydi |
| `tools/run_tests.sh` | +2 | +2 | +2 | faqat qo'shish |
| `docs/` | ✔ | ✔ | ✔ (TESTING qo'lda sinov) | har agent o'z bandi |

Versiya 1.8.0, `versionCode 18` (`app/build.gradle.kts` va `build-apk.sh` birga), DECISIONS D-051…D-053, CLAUDE.md xaritasiga 3 qator —
**koordinator**. Har biridan keyin `tester` + `privacy-guard`; F1 va F2 — `linguist` ham (F1: yolg'on misollar; F2: qoidalar ro'yxati va
rasmiy imlo bilan moslik).

---

#### F1 · ★ Boshqa til rejimida yozilgan o'zbekcha so'z (`CrossLang`)

**Nima qiladi.** Faol til English yoki Русский; yozilayotgan so'z (yoki bitta bo'sh joydan oldingi so'z) shu tilda "o'lik" (lug'atda yo'q,
davomi yo'q, shaxsiy ≥ 2 emas), lekin o'zbekcha so'z — **o'rtadagi taklif** o'zbekcha shakl; tanlansa so'z almashadi va klaviatura o'sha
o'zbek tiliga o'tadi (LayoutSwap bilan bir xil `pickSwap` yo'li). Faqat taklif (D-013), o'rganilmaydi.
1. English: `yaxshimisiz` → `yaxşimisiz`; `o'zbekiston` → `Özbekiston` (lug'atda bosh harfli); `ozbekiston` → `Özbekiston`; `togri` → `töğri`;
   `rahmat` → `rahmat` (so'z o'zgarmaydi, lekin tanlansa klaviatura Özbekça'ga o'tadi va keyingi takliflar o'zbekcha); `xayot` → `hayot`.
2. Русский, Ўзбекча yoqiq: `рахмат` → `раҳмат`, `кандай` → `қандай`, `куп` → `кўп`, `яхши` → `яхши` (o'tish uchun).
3. Русский, Ўзбекча yoqilmagan (yoki "Kirillda yozing — lotinda chiqsin" yoqiq), Özbekça yoqiq: `кандай` → `qanday`, `рахмат` → `rahmat`,
   `ёшлар` → `yoşlar` (Transliterator qoidalari: е/ё/ю/я/ц).
4. Ishlamaydi: o'zbek faol (uz → en, uzc → ru yo'nalishi yo'q — kod almashinuvi gap ichida, Nakamura 58%); so'z faol tilda ma'lum (`men`,
   `bor` English lug'atida bo'lsa — yo'q); < 3 harf; raqamli; KATTA qisqartma; `ы`/`щ` li so'z (o'zbek kirillida faqat o'zlashmalarda); parol/
   texnik/inkognito maydon; nishon til yoqilmagan; LayoutSwap taklifi bor bo'lsa (u birinchi).
5. Bosib turish — shu so'z uchun sessiyada ko'rsatilmaydi (mavjud `swapMuted`).

**Asos:** Nakamura (gap ichidagi almashinuv 58%); Frontiers 2026 (ka2ru — rus klaviaturasi harflari alohida xato turi); linguist 2026-10-24
(uzc korpusida `хам`/`кандай`/`булади` — rus klaviaturasi izlari, 322 so'z). Islohot auditoriyasi — o'zbekchani ingliz/rus joylashuvida
yozib o'rganganlar: aynan ular yangi alifboga o'tishi kerak. Raqobatchilarda yo'q (Gboard ko'p tilli rejimi — o'zbek yangi alifbosisiz).

**Sof klass** (Android'siz, lambda'siz):
```java
final class CrossLang {
    static final int MIN_LETTERS = 3, MAX_VARIANTS = 32, MAX_FLIPS = 3;
    /** Morfologik tanish (UzMorph) faqat shuncha o'zgarishgacha bo'lgan variantga (axlat variant qo'shimcha bilan "tanilmasin"). */
    static final int MORPH_MAX_FLIPS = 1;
    /** Yo'nalish ruxsat etilganmi: en→uz, ru→uzc, ru→uz (boshqasi false). */
    static boolean pair(Lang from, Lang to);
    /** Nomzodlar (to.canonical, takrorsiz, ≤ max): o'zgarishlar soni bo'yicha o'sib boradi, birinchisi — 0 o'zgarish. */
    static List<String> variants(String typed, Lang from, Lang to, int max);
    /** o'zgarishlar soni (test va tartib uchun) — variants() bilan bir xil tartibda. */
    static int flips(String typed, String variant, Lang from, Lang to);
    /** null — taklif yo'q; aks holda ko'rsatiladigan shakl. LayoutSwap.decide bilan bir xil shartlar (Words, Known, SHORT_MAX_TIER, bosh harf). */
    static String decide(String typed, Lang from, Lang to, LayoutSwap.Words toWords, LayoutSwap.Known fromDict);
}
```
**Algoritm.**
- Kirish: `w = Suggester.trimApostrophes(typed)`; raqam → null; ≥ 2 harfli KATTA → null; `fromDict.known(from.canonical(w))` yoki
  `hasContinuation` → null; harflar < `MIN_LETTERS` → null.
- **en → uz:** `base = Lang.UZ.canonical(Transliterator.convert(lower(w), Transliterator.TO_NEW, false))` (`sh → ş`, `o' → ö`). Noaniq joylar:
  `o → ö`, `g → ğ` (keyingi harf `'` emas), `h ↔ x`. Variantlar — noaniq joylar to'plamlari, o'zgarishlar soni 0, 1, 2, `MAX_FLIPS` tartibida,
  chapdan o'ngga; jami ≤ `MAX_VARIANTS`.
- **ru → uzc:** `base = lower(w)`; `ы`/`щ` bo'lsa — bo'sh. Noaniq: `у → ў`, `к → қ`, `г → ғ`, `х → ҳ`. Variantlar xuddi shunday.
- **ru → uz:** ru → uzc variantlari, har biri `Lang.UZ.canonical(Transliterator.convert(v, TO_NEW, false))`, takrorlar tashlanadi (tartib saqlanadi).
- Tanlov: har variant uchun `tier = toWords.tier(v)`; yo'q bo'lsa va `to == Lang.UZ`, `v.length() ≥ LayoutSwap.MIN_MORPH`, `flips ≤ MORPH_MAX_FLIPS`,
  `UzMorph.analyzable(v, toWords.asDict())` → `tier = 10`. Eng kichik `tier`, teng bo'lsa — kam o'zgarish. 3 harfli natija faqat
  `tier ≤ LayoutSwap.SHORT_MAX_TIER`. Bosh harf: yozilgan birinchi harf katta yoki `toWords.capitalized(best)` (LayoutSwap kabi).
- Tezlik: ≤ 32 xesh qidiruv + Transliterator — o'rtacha < 0.2 ms.

**Android ulanish (`AlifboIME`, faqat ikki metod):**
- `loadSwapWords()`: `if (on.contains(l.id) && (LayoutSwap.crossScript(cur, l) || CrossLang.pair(cur, l)))` — en faol: uz to'plami
  (≈ 22 000 so'z, ~176 KB) qo'shimcha yuklanadi; ru faol: uzc (~120 KB). Izoh yangilanadi.
- `swapSuggestion()`: LayoutSwap sikli natija bermasa (oxirgi `return s` dan oldin) — CrossLang bloki. Nishon: ru faol → avval `UZ_CYRL`
  (yoqiq va `!(cyrToLat && fieldConvert)` bo'lsa), aks holda `UZ`; en faol → `UZ`. `ws[i] == null` → o'tkaziladi. Topilsa — LayoutSwap
  tarmog'idagi bilan bir xil natija massivi (o'rtada, emoji 3-o'rinda qoladi, takror tashlanadi) va `swapShown/swapTyped/swapTarget/
  swapAfterSpace`. Takrorlanmasligi uchun massiv yasash umumiy `swapOut(r, t, typed, after, s, emoji)` yordamchisiga chiqariladi
  (LayoutSwap tarmog'i ham uni chaqiradi — xatti-harakat bayt-bayt bir xil).
- `pickSwap`, `onPick`, `onHide` — o'zgarishsiz (taklif o'sha yo'ldan o'tadi: o'rganilmaydi, til almashadi, bosib turish — sessiyada yashirish).

**Maxfiylik:** yangi o'qish yo'q (o'sha 100 belgilik `Context`), saqlash yo'q, o'rganilmaydi; parol/texnik/inkognito va D-027 rejimida
o'chiq (mavjud `swapSuggestion` shartlari). Xotira: faol tilga qarab +120–176 KB (fon oqimi, keraksizi darhol bo'shatiladi).

**Testlar** (`tests/CrossLangTest.java`; `run_tests.sh`: `CORE` + `$K/Layouts.java $K/UzMorph.java $K/LayoutSwap.java $K/Transliterator.java
$K/CrossLang.java`; kichik `Words` — `LayoutSwap.Words.load(new ByteArrayInputStream("0rahmat0\n…"))`, front-coding formatida):
1. `pair`: en→uz, ru→uzc, ru→uz — true; uz→en, uzc→ru, en→uzc, uz→uz, ru→en — false.
2. `variants(en→uz)`: `yaxshi` → birinchisi `yaxşi`; `ozbek` ichida `özbek`; `togri` ichida `töğri`; `xayot` ichida `hayot`; soni ≤ 32; `flips` o'sib boradi.
3. `variants(ru→uzc)`: `рахмат` ⊃ `раҳмат`; `кандай` ⊃ `қандай`; `куп` ⊃ `кўп`; `мышь` → bo'sh.
4. `variants(ru→uz)`: `кандай` ⊃ `qanday`; `ёшлар` ⊃ `yoşlar`; `рахмат` ⊃ `rahmat`; takrorsiz.
5. `decide(en→uz)`: `rahmat` → `rahmat`; `Ozbekiston` → `Özbekiston`; ma'lum so'z, davomi bor, `PDF`, `abc1`, 2 harf → null; 3 harfli `tier 5` → null.
6. Tier tanlovi: `kol` — ro'yxatda `köl` (tier 1) va `kol` (tier 6) → `köl`; teng tier — kam o'zgarishli.
7. `decide(ru→uzc)`: `кандай` → `қандай`; ru lug'atidagi `как` → null; `Кандай` → `Қандай`.
8. Morfologiya: `kitoblarimizda` ro'yxatda yo'q, `kitob` bor → en→uz natija `kitoblarimizda`; 2 o'zgarishli axlat variant morfologiya bilan qabul qilinmaydi.
9. LayoutSwap ustunligi (adapter simulyatsiyasi): bir so'zga ikkalasi javob bersa — LayoutSwap natijasi; mavjud `LayoutSwapTest` o'zgarishsiz o'tadi.
10. Tezlik (haqiqiy `swap_uz.txt`, `swap_uzc.txt`): `decide` o'rtacha < 0.2 ms, maksimum < 2 ms.

**Oflayn baholash** (`tests/CrossEval.java`; `PredictEval` korpuslari va **D-041 bo'linmasi**, 3 urug' × 2000 gap; haqiqiy en/ru `LanguagePack`
lug'ati `Known` sifatida, shaxsiy yo'q):
- E1 (en→uz, apostrofli): uz gaplaridagi so'z → eski lotin (`ö→o'`, `ğ→g'`, `ş→sh`, `ç→ch`, `ʼ→'`); E2 (apostrofsiz): `ö→o`, `ğ→g`, `ş→sh`,
  `ç→ch`, `ʼ` o'chadi; R1 — so'z oxirida (bo'sh joydan keyin) taklif = asl so'z (katta-kichik harfsiz). Hisobga olinadi: ≥ 3 harf, faqat harf,
  en lug'ati bilmaydi. Alohida: R1-list — asl so'z swap ro'yxatida bor yoki UzMorph bilan tanilgan.
- E3 (ru→uzc): uzc gaplari → `ў→у қ→к ғ→г ҳ→х`; E4 (ru→uz): o'sha kirish, nishon `Transliterator.convert(asl, TO_NEW)`.
- Yolg'on: ru va en Tatoeba ajratilgan qismining har so'zi o'z rejimida — **FPc** (toza so'zda taklif chiqdi), **FPt** — har so'zga 1-tahrir
  opechatka (`RecorrectEval` (a) generatori). Aniqlik — chiqqan takliflarning to'g'ri ulushi (E1–E4).
- **Qabul:** FPc ≤ 0.1% so'z, FPt ≤ 1.0% (en, ru) — **majburiy** (bajarilmasa yo'nalish o'chiriladi: `CrossLang` dagi `static boolean EN_UZ, RU_UZC,
  RU_UZ = true`); aniqlik ≥ 95%; R1: E1 ≥ 80%, E2 ≥ 70%, E3 ≥ 70%, E4 ≥ 65%; R1-list ≥ 90%. R1 past, FP chegarada bo'lsa — yoqiq qoladi,
  DECISIONS'da (D-050 tamoyili). `decide` p95 ≤ 0.3 ms; APK +0.
- Qo'lda (TESTING.md): English rejimida Telegram'da `yaxshimisiz` → tanlash → Özbekça'ga o'tdi, keyingi so'z takliflari o'zbekcha; Русский'da `кандай`.

**Xavflar:** en lug'atida o'zbekcha so'zlar (`men`, `bu`) — taklif yo'q (xavfsiz tomon); ism/familiya (en rejimida `Aziz`) — o'zbek ro'yxatida
bo'lsa taklif chiqadi (zarari kichik: faqat taklif); ru opechatkasi o'zbek so'ziga teng bo'lishi — FPt o'lchovi; xotira — faqat yoqilgan til
juftlari uchun. **Rad etilgan variantlar:** uz→en / uzc→ru (bitta so'z uchun klaviaturani almashtirish noqulay); avtomatik til almashtirish
(D-013); to'liq o'zbek paketini ikkinchi bo'lib yuklash (D-026); skelet-xesh indeksi (ro'yxat so'zlarini xotirada saqlash kerak bo'lardi —
variantlarni sanash arzonroq).
**Fayllar:** `CrossLang.java` (yangi), `AlifboIME.java` (`loadSwapWords`, `swapSuggestion`, `swapOut`), `tests/CrossLangTest.java`, `tests/CrossEval.java`,
`tools/run_tests.sh`, docs (ARCHITECTURE + xarita qatori — koordinator, TESTING, CHANGELOG).

---

#### F2 · ★ Tinish va imlo maslahati (`PunctHints`)

**Nima qiladi.** Uchta yuqori aniqlikdagi qoida — **faqat taklif** (D-013), tanlansa matn tuzatiladi:
- **A. Vergul bog'lovchidan oldin** (uz, uzc, ru; en — o'lchovga qarab): `Men bordim lekin` → taklif `, lekin` → `Men bordim, lekin `;
  `bordim lek` → `, lekin` (to'ldirish bilan); uzc `бордим лекин` → `, лекин`; ru `я пришёл но` → `, но`, `хочу чтобы` → `, чтобы`.
- **B. Raqamdan keyin defis** (uz, uzc): `2026 yil` → `2026-yil`, `2026 yilda` → `2026-yilda`, `1 sentabr` → `1-sentabr`, `5 sinf` → `5-sinf`;
  uzc `2026 йил` → `2026-йил`. `5 yil ichida` (davomiylik) — tegilmaydi (yil uchun faqat 4 xonali son).
- **C. Savol belgisi** (uz, uzc; **faqat o'lchov mezoni bajarilsa** — `QUESTION_ON`): `Ertaga kelasanmi.` → taklif `?` → `Ertaga kelasanmi?`.
- Ko'rinish: A — so'z aynan bog'lovchi va ≥ 4 harf (`lekin`, `ammo`, `biroq`, `çunki`, `чтобы`) → **o'rtada** (o'sha so'zning oddiy taklifi
  o'chadi); qisqa (`но`, `а`) yoki to'ldirish (`lek`) → **o'ngda** (3-o'rin; emoji bo'lsa — chapda). B, C — o'rtada.
- Bosib turish — shu qoida turi sessiya oxirigacha ko'rsatilmaydi (faqat xotirada). Sozlama yo'q ("Takliflar"ga bog'liq).
- Ishlamaydi: vergul allaqachon bor; gap boshi (`Lekin`, `Bordim. Lekin`); yangi qator; ikki bo'sh joy; oldingi belgi `, ; : — -` yoki
  bog'lovchining o'zi/`va yoki ham и или and or` (oldingi so'z); ru `который…` oldidan predlog (`в котором` — vergul predlogdan oldin, qoida yo'q).

**Asos:** Görmez va b. TALLIP 2025 (vergul neyron modellar uchun ham eng qiyin — shuning uchun faqat leksik tetiklar, har biri o'lchov bilan);
o'zbek tilida `lekin/ammo/biroq` oldidan vergul — me'yor ([inlibrary.uz](https://inlibrary.uz/index.php/mpttp/article/view/36363)); arab raqamli
tartib son + defis (`2026-yil`, `5-sinf`) — amaldagi imlo qoidasi (linguist rasmiy matn bilan tasdiqlaydi; yangi qoidalar ~2026-12).
Raqobatchilarda: HeliBoard — faqat tinish belgilari ro'yxati; Gboard/Yandex — AI (flagman yoki server), o'zbekcha emas.

**Sof klass:**
```java
final class PunctHints {
    static final int COMMA = 1, HYPHEN = 2, QUESTION = 4;      // muted — bit maskasi
    static boolean QUESTION_ON = false;                          // PunctEval natijasiga qarab koordinator yoqadi
    interface Dict { boolean contains(String canonical); }
    static final class Hint {
        final int kind;
        final String shown;        // takliflar qatorida: ", lekin" | "2026-yil" | "?"
        final String typed;        // kursordan oldin aynan shu matn o'chiriladi (tekshiruv uchun): " lekin" | " yil" | "." | ". "
        final String insert;       // o'rniga: ", lekin " | "-yil " | "?" | "? "
        final boolean middle;      // true — o'rtada, false — o'ngda
    }
    /** before — kursordan oldingi ≤ Predictor.WINDOW belgi (o'sha o'qish). null — maslahat yo'q. */
    static Hint find(CharSequence before, Lang lang, Dict dict, int muted);
    /** Yakuniy ro'yxatlar (PunctEval tanlaydi, kodda konstanta — assets yo'q). */
    static String[] commaWords(Lang lang);
    static String[] hyphenWords(Lang lang);
}
```
**Qoidalar (boshlang'ich nomzodlar — PunctEval har birini alohida qabul qiladi yoki tashlaydi):**
- A uz: `lekin ammo biroq çunki balki yaʼni holbuki vaholanki zero`; uzc: `лекин аммо бироқ чунки балки яъни ҳолбуки ваҳоланки зеро`;
  ru: `но а чтобы что потому однако зато который которая которое которые которого которой котором которым которых если когда где`;
  en: `but which`. Tetik: `prefix = Suggester.currentWord(before)` ≠ bo'sh; `key = lang.canonical(lower(prefix))`; (a) `key` ro'yxatda —
  aniq; (b) `key.length() ≥ 3`, ro'yxatda aynan bitta so'z `key` bilan boshlanadi va `!dict.contains(key)` — to'ldirish. Prefiks oldida
  aynan bitta bo'sh joy (yoki NBSP), undan oldin harf/raqam yoki `» " ” ) ’`; `Predictor.context(before).prev1` ≠ null va ≠ `<s>`; prev1
  `NO_COMMA_AFTER` da emas. `shown` = `", " + Suggester.matchCase(so'z, prefix)`.
- B uz: `yil` (+ `da ning gi dan ga i ni dagi`), `sinf`, `kurs`, `asr`, oylar `yanvar … dekabr` (+ o'sha qo'shimchalar), `maktab`, `modda`,
  `band`, `bob`, `qavat`, `bosqiç`, `daraja`, `guruh`, `örin`; uzc — kirill shakllari. Son chegaralari: `yil*` — 4 xonali (1000–2999);
  oylar — 1–31; `sinf` — 1–11; `kurs` — 1–6; `asr` — 1–21; qolganlari — 1–999. Tetik: `before` oxiri `<son> <prefix>` (aynan bitta bo'sh
  joy), son oldida matn boshi / bo'sh joy / `( « "`; son `0` bilan boshlanmaydi, oldida `+ , . : / -` yoki boshqa raqam guruhi (`12 345`) yo'q;
  `prefix` — ro'yxatdagi so'z yoki so'z + ro'yxatdagi qo'shimcha (to'liq yozilgan; qisman `yild` — yo'q).
- C (uz, uzc): `before` oxiri `<so'z>.` yoki `<so'z>. `; so'z kichik harfda `mi`/`ми` bilan tugaydi, ≥ 5 harf, `so'z − mi` shaxs/zamon qo'shimchasi
  bilan tugaydi: `san siz man miz di dim ding dingiz dik yapti yapsan yapsiz yapman adi ydi asan ysan asiz ysiz aman yman` (uzc — kirill).
  `ismi`, `ilmi`, `rasmi` — tushmaydi.

**Android ulanish (`AlifboIME`):**
- Maydonlar: `private PunctHints.Hint punctShown; private int punctMuted;`. `onStartInputView`: `punctMuted = 0; punctShown = null;`.
- `updateSuggestions()`: `if (!inside) s = swapSuggestion(...)` dan keyin: `if (!inside && swapShown == null) s = punctSuggestion(lp, before, s, e != null);`;
  metod boshida (`swapShown = null` yonida) `punctShown = null;`.
- Yangi `punctSuggestion`: `swapSuggestion` dagi shartlar (`suggestOn`, `fieldSuggest`, `!sensitiveField`, `!cyrLatinActive()`, `lp.usable()`, harflar
  sahifasi); `Hint h = PunctHints.find(before, lp.lang, dictAdapter, punctMuted)`; topilsa: `middle` → `out[0] = h.shown`, qolganlari suriladi
  (shu so'zning oddiy taklifi — `equalsIgnoreCase(trim(shown − ", "))` — tashlanadi), emoji 3-o'rinda qoladi; aks holda `out[2]` (emoji bo'lsa
  `out[1]`). `punctShown = h`.
- `onPick` boshi (swap tekshiruvidan keyin): `if (punctShown != null && word.equals(punctShown.shown)) { if (!pickPunct()) updateSuggestions(); return; }`.
- Yangi `pickPunct()`: `beginBatchEdit` (try/finally); `before = getTextBeforeCursor(64, 0)`; `endsWith(h.typed)` bo'lmasa — `false`;
  `deleteSurroundingText(h.typed.length(), 0)`, `commitText(h.insert, 1)`. **O'rganilmaydi.** Holat: `convOrig = null`, `candidates.setHint(null)`,
  `endChain(false)`, `logic.reset()`, `autoSpace = h.insert.endsWith(" ")`, `ownStart = -1`, `tainted = false`, `expectJump = true`, `lastKeyTime = now`,
  `punctShown = null`, `candidates.setSuggestions(NONE)`, `updateAutoShift()` (C dan keyin — gap boshi bosh harfi).
- `onHide` boshi: `if (punctShown != null && word.equals(punctShown.shown)) { punctMuted |= punctShown.kind; punctShown = null; updateSuggestions(); return; }`
  (diskka yozilmaydi).

**Maxfiylik:** yangi o'qish yo'q — `before` allaqachon o'qilgan (≤ 100); `pickPunct` 64 belgi (onPick bilan bir xil); saqlash yo'q, o'rganilmaydi;
parol/texnik/inkognito maydonida takliflar o'chiq; mute — faqat xotirada.

**Testlar** (`tests/PunctHintsTest.java`; `run_tests.sh`: `CORE` + `$K/PunctHints.java` (+ `Predictor` bog'liqliklari — `PredictorTest` qatoridagi kabi)):
1. `Men bordim lekin` → COMMA, `shown ", lekin"`, `typed " lekin"`, `insert ", lekin "`, `middle`.
2. Yo'q: `Men bordim, lekin`; `Lekin`; `Bordim. Lekin`; `bordim\nlekin`; `bordim  lekin`; `bordim — lekin`; `va lekin`.
3. To'ldirish: `bordim lek` → `, lekin` (`middle == false`); `bordim bir` → null (`bir` lug'atda); `bordim çun` → `, çunki`.
4. Bosh harf: `bordim Lekin` → `, Lekin`; uzc `бордим лекин` → `, лекин`; ru `пришёл но` → `, но` (`middle == false`); ru `в котором` → null.
5. HYPHEN: `2026 yil` → `2026-yil` (`typed " yil"`, `insert "-yil "`); `2026 yilda` → `2026-yilda`; `1 sentabr` → `1-sentabr`; `5 sinf` → `5-sinf`.
6. HYPHEN yo'q: `5 yil`; `12 345 yil`; `+998 yil`; `20,5 yil`; `2026-yil`; `2026 yild`; `32 sentabr`; `0 sinf`; ru `2026 год`.
7. QUESTION (`QUESTION_ON = true`): `Kelasanmi.` → `?` (`typed "."`); `Kelasanmi. ` → `typed ". "`, `insert "? "`; `ismi.`, `rasmi.` → null; `QUESTION_ON = false` → null.
8. `muted` bitlari har turni alohida o'chiradi.
9. NBSP bo'sh joy sifatida; `yaʼni`/`ya'ni`/`ya‘ni` bir xil.
10. Tezlik: `find` o'rtacha < 0.05 ms, maksimum < 1 ms.

**Oflayn baholash** (`tests/PunctEval.java`; Leipzig uz/uzc va Tatoeba ru/en, **D-041 ajratilgan qismi**):
- A: har nomzod so'z `w` gap o'rtasida, oldingi token so'z bo'lgan holatlar. Oltin = `w` oldida vergul bor. Simulyatsiya: vergul olib tashlanadi,
  `before = …prev w` → maslahat chiqdimi. Har so'z uchun aniqlik P = TP/(TP+FP) (FP — oltinda vergul yo'q, maslahat chiqdi) va tayanch soni.
  **So'z ro'yxatda qoladi:** P ≥ 90% va tayanch ≥ 30. To'ldirish (b) uchun yozish davomidagi yolg'on (**FPp**: prefiks bilan maslahat chiqdi,
  so'z boshqa bo'lib chiqdi) ≤ 0.2% prefiks.
- B: `<son> w` va `<son>-w` uchraganlari (son chegaralari bilan); P = defisli ulush; **qoladi:** P ≥ 85%, tayanch ≥ 20 (aks holda — linguist
  qarori; rasmiy qoida bo'lsa ham korpus amaliyoti past bo'lsa — keyinga).
- C: gap oxiridagi C-qoidaga mos so'zlar: P = `?` bilan tugaganlar ulushi; **`QUESTION_ON = true`** faqat P ≥ 90% va tayanch ≥ 50 (uz va uzc
  alohida; biri bajarilmasa — faqat o'sha tilda o'chiq).
- **Qabul:** qolgan har qoida yuqoridagi P chegarasida; vergul olib tashlangan holatlarda maslahat chiqish ulushi (recall) ≥ 95% qolgan so'zlar
  uchun; jami yolg'on (toza matndagi so'z boshiga) ≤ 0.2%; `PredictEval` o'zgarmaydi (Predictor tegilmagan); `find` p95 ≤ 0.1 ms; APK +0
  (kod ≤ 6 KB). Natija jadvali (qaysi so'zlar qoldi) — DECISIONS D-052 va TESTING.md.
- Qo'lda: Telegram/Gmail'da `bordim lekin` → vergul; `2026 yil` → defis; ⌫ odatdagidek.

**Xavflar:** Leipzig — tahrirlangan yangilik matni (chatdagidan "to'g'riroq") — aniqlik chatda ham shunday, chunki qoida bir xil, lekin
maslahat chatda tez-tez chiqadi (bosib turish → sessiyada o'chadi); ru `что` (olmosh/bog'lovchi) — o'lchov hal qiladi; rasmiy yangi imlo
qoidalari boshqacha bo'lishi (defis) — ro'yxat kodda, linguist tez yangilaydi. **Rad etilgan variantlar:** avtomatik vergul (D-013);
umumiy vergul bashorati (n-gram/neyron — past aniqlik); `-ki` dan keyingi vergul (`Bilamanki,` — murakkab); `yaʼni` dan keyingi vergul;
`Predictor` ichida qilish (tartib va mavjud testlarga ta'sir — alohida yo'l soddaroq).
**Fayllar:** `PunctHints.java` (yangi), `AlifboIME.java` (`updateSuggestions` 1–2 qator, `punctSuggestion`, `pickPunct`, `onPick`/`onHide` 1 qatordan,
`onStartInputView` 1 qator), `tests/PunctHintsTest.java`, `tests/PunctEval.java`, `tools/run_tests.sh`, docs (ARCHITECTURE, UI-SPEC — takliflar
ustuvorligi: Choices > Hint > Number > Swap/CrossLang > **Punct** > Suggestions, TESTING, CHANGELOG).

---

#### F3 · Klaviatura nimani biladi — eslab qolinganlarni ko'rish va bittalab o'chirish (`LearnedList`)

**Nima qiladi.** Sozlash ekranidagi "Eslab qoliş" kartasida yangi havola **"Köriş"** ("Sözlarni öçiriş" yonida):
1. Til tanlanadi (`Özbekça · 412 söz`, `Ўзбекча · 0`, …) → oyna: yuqorida qidiruv maydoni ("Qidiriş"), ostida ro'yxat:
   `Sözlar` — `salom · 37`, `qalaysan · 12` (soni bo'yicha kamayib); `Iboralar` — `katta → rahmat · 9`, `▸ Assalomu → alaykum · 5`
   (`▸` — gap boshi); `Yaşirilgan` — `xyz`.
2. Element bosilsa: so'z/ibora → "Öçiriş" (darhol, `Toast "Öçirildi"`), yashirilgan → "Qaytariş" (yana taklif qilinadi).
3. Bo'sh: "Hali hec narsa eslab qolinmagan". Fayl o'qilmagan bo'lsa (`loadFailed`): "Fayl öqilmadi — öçiriş mumkin emas" (o'zgartirish yo'q).
4. Oyna skrinshot va "oxirgi ilovalar" rasmidan himoyalangan (`FLAG_SECURE`); ilova fonga o'tsa oyna yopiladi (`onStop`); matn tanlanmaydi,
   nusxa/ulashish tugmasi yo'q.

**Asos:** Citizen Lab 2024 (bulutli klaviaturalarda tugmalar oqishi); Penn State CHI va arXiv 2603.19196 — nazorat va shaffoflik ishonchni oshiradi;
bizning va'da "faqat so'z + soni saqlanadi" — endi foydalanuvchi buni o'z ko'zi bilan ko'radi. Amaliy foyda: 2 marta adashib yozilgan xato
so'z (D-016) taklifga aylansa — hozir faqat butun tilni tozalash yoki taklifni bosib turish (yashirish) mumkin.

**Sof klass** (Android'siz):
```java
final class LearnedList {
    static final int WORD = 0, PHRASE = 1, HIDDEN = 2, MAX_PHRASES = 1000;
    static final class Row { final int kind; final String label, word, ctx; final int count; }
    /** Ro'yxat: so'zlar (soni ↓, keyin alifbo), iboralar (soni ↓, ≤ MAX_PHRASES), yashirilganlar (alifbo). filter — bo'sh yoki qidiruv. */
    static List<Row> build(List<PersonalWords.Item> words, List<PersonalPhrases.Item> phrases, List<String> hidden, String filter, Lang lang);
    static String label(Row r);           // "salom · 37", "katta → rahmat · 9", "▸ Assalomu → alaykum · 5"
}
```
Qidiruv: `lang.canonical(lower(filter))` so'z/ibora kalitining **ichida** (contains); iboralarda kontekst ham, so'z ham.

**Ma'lumot klasslariga qo'shimchalar (faqat yangi metodlar, mavjudlari o'zgarmaydi):**
- `PersonalWords`: `static final class Item { final String key, form; final int count; }`; `synchronized List<Item> items()` (nusxa);
  `synchronized List<String> hiddenList()`; `synchronized boolean remove(String word)` — `words` dan o'chiradi, `dirty++`, `loadFailed` → false;
  `synchronized boolean unhide(String word)` — xuddi shunday. Saqlash — mavjud `save()` (fon oqimi, atomar, Keystore yo'q bo'lsa yozilmaydi).
- `PersonalPhrases`: `static final class Item { final String ctx, word; final int count; }`; `synchronized List<Item> items(int max)` (soni ↓);
  `synchronized boolean remove(String ctx, String word)` — yozuv o'chadi, `entries--`, bo'sh kontekst xaritasi o'chadi, `dirty++`; `loadFailed` → false.
- So'z o'chirilganda iboralardan ham: mavjud `phrases.forget(key)` (onHide dagi kabi).

**Android (`SetupActivity`):** `viewBtn = linkButton("Köriş", …)` `actions` qatoriga birinchi; `refresh()` da `viewBtn.setEnabled(w + ph + h > 0)`.
`chooseView()` — `chooseClear()` uslubida tillar (sonlari bilan, fon oqimida hisoblangan); `showLearned(Lang)`: fon oqimi ("sozlash-köriş")
`PersonalWords.get(dir, codec, l.personalSuffix).items()/hiddenList()`, `PersonalPhrases.get(…).items(20000)` → `runOnUiThread`: `AlertDialog`
(ichida `LinearLayout`: `EditText` qidiruv + `ListView` + `ArrayAdapter<String>`), `TextWatcher` → `LearnedList.build` qayta (asosiy oqimda,
≤ 23 000 yozuv — JDK ≤ 300 ms, telefonda kerak bo'lsa 150 ms debounce). `dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE)`
`show()` dan **oldin**. Element bosilsa — `AlertDialog` ("Öçiriş" / "Qaytariş" / "Bekor qiliş"); o'zgarishdan keyin `save()`, ro'yxat
yangilanadi, `refresh()`. `onStop` — ochiq oyna `dismiss()`, ro'yxatlar `null`. Barcha UI matnlari yangi alifboda. TalkBack — `ListView`
elementlari matnning o'zi.

**Maxfiylik:** yangi o'qish yoki saqlash yo'q — mavjud shifrlangan fayllar (`no_backup`, `KeystoreCodec`) faqat ekranda ko'rsatiladi; ma'lumot
faqat oyna ochiqligida xotirada; `FLAG_SECURE`; log yo'q; `ClipboardManager` yo'q; eksport yo'q. Klaviatura (IME) va sozlash bir jarayonda —
`get()` bir xil nusxani beradi, o'chirish klaviaturada darhol ko'rinadi. privacy-guard: ekranda ko'rsatish QAT'IY QOIDA 4 ga zid emasligini
tasdiqlaydi (saqlanadigan narsalar ro'yxati o'zgarmaydi).

**Testlar** (`tests/LearnedListTest.java`; `run_tests.sh`: `CORE` + `$K/Lang.java $K/LearnedList.java` (PersonalWordsTest qatori kabi);
`PersonalWords.inMemory()`, `PersonalPhrases.inMemory()`):
1. `items()` — soni bo'yicha kamayib, teng sonda alifbo; nusxa (ro'yxatni o'zgartirish ichki holatga ta'sir qilmaydi).
2. `remove("salom")` → `count("salom") == 0`, `suggest("sa", …)` da yo'q, `true`; yo'q so'z → `false`; `loadFailed` holatida → `false`, hech narsa o'zgarmaydi.
3. `unhide` → `isHidden == false`; `hiddenList` alifbo tartibida.
4. `PersonalPhrases.remove(ctx, w)` → `count == 0`, `size()` 1 ga kamaydi, bo'sh kontekst yo'qoladi; `items(max)` chegarasi.
5. `build`: uch bo'lim tartibi, `MAX_PHRASES`, qidiruv (eski alifboda `o'zbek` → `özbek` topiladi, kirill), bo'sh natija.
6. `label`: `"salom · 37"`, `"katta → rahmat · 9"`, `"<s>"` → `"▸ "`.
7. Saqlash ko'rinishi: `remove` dan keyin `snapshot` (mavjud test yordamchisi bilan) o'chirilgan so'zni o'z ichiga olmaydi.
8. Tezlik: 3000 so'z + 20 000 ibora + 200 yashirilgan — `build` (filtrsiz va filtr bilan) ≤ 300 ms (JDK).

**Qabul:** testlar 100%; Android 5 telefonda 4 til bilan oyna ochilishi ≤ 1.5 s, asosiy oqim qotmaydi (TESTING.md qo'lda); o'chirilgan so'z
klaviatura takliflarida darhol yo'q; skrinshot olinmaydi (qora); APK +0 (kod ≤ 8 KB).

**Xavflar:** katta ro'yxat eski telefonda — fon oqimida yuklash, filtr debounce; bir vaqtda klaviatura yozayotgan bo'lsa — `synchronized`
metodlar; yelkadan qarash — `FLAG_SECURE` va `onStop` da yopish. **Rad etilgan variantlar:** alohida Activity (manifestga yangi yozuv — kerak
emas); eksport/zaxira (D-006); qo'lda so'z qo'shish (yangi saqlash semantikasi — "Matn kengaytgich" bilan birga, keyin); parol bilan himoya
(telefon qulfi yetarli).
**Fayllar:** `LearnedList.java` (yangi), `PersonalWords.java`, `PersonalPhrases.java` (yangi metodlar), `SetupActivity.java`, `tests/LearnedListTest.java`,
`tools/run_tests.sh`, docs (ARCHITECTURE + xarita — koordinator, UI-SPEC sozlash ekrani, TESTING, CHANGELOG).

---

**Birlashtirish tartibi:** F3 — mustaqil (istalgan payt). `AlifboIME`: **F1 → F2** (F2 `swapShown` ga tayanadi). Koordinator: versiya
1.8.0 / 18, D-051 (CrossLang, o'lchov natijasi), D-052 (PunctHints — qolgan qoidalar jadvali, `QUESTION_ON` qarori), D-053 (LearnedList,
privacy-guard xulosasi), CLAUDE.md xaritasiga 3 qator, CHANGELOG "1.8.0". **Foydalanuvchi qarori kerak emas** (yangi ruxsat/o'qish/saqlash
yo'q); faqat F2 qoidalari rasmiy imlo bilan linguist tomonidan tasdiqlanadi.

**Keyingi navbat (1.8.x / 1.9.0):** chat uslubidagi baholash to'plami (barcha mezonlar uchun), aralash nutq lug'ati, apostrof variantlari,
rasmiy imlo qoidalari (dastur ~2026-12), tanlangan tuzatishni ⌫ bilan qaytarish, shaxs-son moslik maslahati, "Ortiqcha bo'sh joy"
(yolg'iz qo'shimcha), tejamkor takliflar (avval vaqt modeli bilan o'lchov).

### 2026-10-27 (1.9.0 rejasi)

Foydalanuvchi talabi (2026-10-27): "Asosiy qoidalar aniq xavfsiz va ommabop bo'lgan, hamma uchun foydali bo'lgan, ilmiy asoslangan
ma'lumotlarni yangilik sifatida klaviaturamizni boyitmoqdamiz. Raqobatchilardan ustunlik joylari haqida agentlar ko'proq bosh qotirsin…;
kod yozuvchi agentlar strategik jihatdan kuchli kod yozsin." Strategik tahlil — "Mahsulot g'oyalari" boshida (A–E jadvallar).

**Tanlov mantig'i.** (1) Raqobat o'zgardi: yangi alifbo klaviaturalari paydo bo'lmoqda (Alifbo — GitHub, 0 ruxsat; TezYechim — Windows;
FUTO'ga so'rov), shuning uchun "0 ruxsat" endi yolg'iz farqimiz emas — ustunlikni **o'zbek tilini bilish** (morfologiya) va **islohotning
zaif guruhlari** (keksalar, o'quvchilar) ga xizmatda mustahkamlaymiz. (2) Har funksiya murakkablik ≤ 3, mantiq Android'siz sof klassda,
uchala funksiya **turli fayllarda** (parallel). (3) Hech biri yangi ruxsat, yangi o'qish yoki yangi saqlash turini talab qilmaydi
(F2 da faqat 3 ta yangi ha/yo'q va son sozlamasi — matn emas). (4) Mezonlar — 1.7.0/1.8.0 saboqlari: **yolg'on — majburiy**, tiklash —
realistik, ro'yxatdagi so'zlar alohida (R-list).

**Ilmiy asos (WebSearch/WebFetch 2026-10-27; raqamlar annotatsiya yoki tasdiqlangan ikkilamchi manbadan):**

| # | Manba | Asosiy natija | Bizga moslash |
|---|---|---|---|
| 1 | Sirts, Baltic HLT 2012, IOS Press FAIA 247 ([MQ](https://researchers.mq.edu.au/en/publications/noisy-channel-spelling-correction-models-for-estonian-learner-lan/)) | agglyutinativ (eston) o'quvchi matnlarida eng yaxshisi — **eng sodda non-word noisy-channel + morfologik tahlilchi natijasi ustida tanlov**; murakkabroq modellar bazadan ham yutmagan | F1: Damerau 1-tahrir (D-014) + `UzMorph` tanishi — neyron emas |
| 2 | Salaev/Kuriyozov va b. — SimRelUz, LREC 2022 ([arXiv](https://arxiv.org/pdf/2205.06072)) | o'zbekcha xatolar: x/h fonetik (`pahta`, `shaxzoda`), o'zak + qo'shimcha moslashuvisiz (`yaxshiliq`) | F1: qo'shimcha qismidagi xatolar — asosiy nishon; vaznli xato modeli — keyingi g'oya |
| 3 | linguist T6, 2026-10-27 (shu fayl) | RecorrectEval uz: lug'atda yo'q asl so'zlar (21%) top-3 **~0%**, lug'atdagilar 93.5%; Leipzig so'zlarining 17.15% i lug'atda yo'q, 59% i `wellFormed` | F1 eng katta o'lchangan bo'shliqni yopadi |
| 4 | Nicolau & Jorge, ASSETS 2012 ([ACM](https://dl.acm.org/doi/10.1145/2384916.2384939)) | 67–89 yosh, ~4.7 WPM; xatolar: tushib qolish eng ko'p, qo'shimcha harf (sakrovchi tegish), titrash xato bilan korrelyatsiya | F2: sakrash filtri (ataylab qo'shaloq tegish keksalarda sekin — filtr xavfsiz) |
| 5 | Kim & Tan, IEEE WHC 2015 ([PDF](https://engineering.purdue.edu/~hongtan/pubs/PDFfiles/C68_JKimTan_WHC2015.pdf)); MacKenzie va b., MobileHCI 2013 ([York](https://www.yorku.ca/mack/mhci2013d.html)) | tovush/tebranish bilan signal tuzatilmagan xatoni kamaytiradi, tezlikka ta'siri kam; ~yarmi signalsiz afzal ko'radi | F2: ovoz — ixtiyoriy, standart o'chiq, "Keksalar uçun" da yoqiq |
| 6 | Tizim qulaylik sozlamalari (SRA Lab, CSU ATRC 2026, Samsung, AbilityNet) | titrashda tavsiya: "Touch & hold delay" uzunroq, "Ignore repeated touches" | F2: tizim sozlamasiga bo'ysunish + klaviatura ichida aqlliroq filtr |
| 7 | Arif, ISS 2016 ([PDF](https://www.asarif.com/pub/Arif_ISS2016c.pdf)); Waldron, Wood & Kemp 2016 ([Coventry](https://pureportal.coventry.ac.uk/en/publications/use-of-predictive-text-in-text-messaging-over-the-course-of-a-yea-2/)) | bolalarda rang bilan belgilangan tuzatish fikr-mulohazasi yangi so'zni o'rganishga yaxshiroq; bashoratdan doim foydalanadigan o'quvchilarda haqiqiy imlo xatosi ko'proq | F3: tuzatish jim emas — o'zgargan harf ko'rinadi |
| 8 | Alharbi va b. 2020 (10.1145/3427311); Banovic va b. MobileHCI 2019 | noto'g'ri tuzatishni qaytarish ~5.5 s; xatodan qo'rqish tezlikni cheklaydi | F3: tanlashdan oldin nima o'zgarishini ko'rish; F1: faqat taklif (D-013) |
| 9 | Alnfiai & Kabir, Heliyon 2024 ([arXiv](https://arxiv.org/abs/2408.10791)) | ko'zi ojizlarda bashorat yukni oshiradi — tahrirni tejash, aniq audio signal | F3: TalkBack o'zgargan harflarni aytadi |
| 10 | UIST 2024, low vision gesture typing ([PMC](https://pmc.ncbi.nlm.nih.gov/articles/PMC11707649)) | tugmani kattalashtiruvchi klaviatura 5.28 WPM, oddiydan 27.5% tez | F2 dan keyingi qadam (ko'rishi past — katta preview) |

O'zbek tili bo'yicha 2023–2026: morfologik tuzatish, o'quvchilar uchun klaviatura yoki keksalar matn kiritishi ishlari **topilmadi**.

**Tanlov:**

| # | Funksiya | Foyda | Murakk. | Noyob | Sof klass | O'lchanadigan maqsad |
|---|---|---|---|---|---|---|
| F1 | ★ Morfologik tuzatish | 4 | 3 | ★ (o'zbek morfologiyasi) | `MorphFix` | lug'atda yo'q so'zlar top-3 ~0 → ≥ 55% (R-list ≥ 75%); yolg'on +≤ 0.3 pp |
| F2 | Oson yoziş (keksalar) | 4 | 3 | — (sakrash filtri harf modeli bilan — topilmadi) | `TapFilter` | sakrash ≥ 90% tashlanadi; qo'shaloq harf yo'qolishi ≤ 0.1% (keksa) / ≤ 1% (tez); kontrast ≥ 7:1 |
| F3 | ★ Özgarişni körsatuvçi takliflar | 3 | 2 | ★ (topilmadi) | `DiffMarks` | belgi to'g'riligi 100%; sof davomda yolg'on belgi ≤ 0.1%; tuzatish/tiklashlarning ≥ 95% i belgilangan |

F1 — kundalik yozish sifati (o'lchanadi); F2 — qulaylik/keksalar; F3 — ommaviy foyda (o'quvchilar, yangi alifbo) va TalkBack; F1, F3 — ★.

**Fayllar xaritasi — parallel yozish:**

| Fayl | F1 | F2 | F3 | Izoh |
|---|---|---|---|---|
| yangi sof klass + test | `MorphFix`, `MorphFixTest` | `TapFilter`, `TapFilterTest` | `DiffMarks`, `DiffMarksTest` | to'qnashuv yo'q |
| baholash (`tests/`, `run_tests.sh` ga KIRMAYDI) | `MorphFixEval` | `TapEval` | `DiffEval` | korpus — D-041 bo'linmasi |
| `Predictor` | `corrections()` oxiriga 1 blok + `morphFix` maydoni | — | — | |
| `UzMorph` | yangi `stem()` (faqat qo'shish; `analyzable` o'zgarmaydi) | — | — | |
| `KeyboardView` | — | ✔ (filtr, uzoq bosish, ⌫ takrori, ovoz) | — | |
| `Theme` | — | ✔ (`CONTRAST`) | — | `ThemeTest` ga kontrast |
| `Settings`, `SetupActivity` | — | ✔ | — | |
| `CandidateView` | — | — | ✔ (`setSuggestions(s, marks)`, chizish, TalkBack) | |
| `AlifboIME` | — | `onStartInputView` (~430-qator, sozlamalar bloki): 3 qator | `updateSuggestions` oxiri (612-qator) va `swapSuggestion` natijasi: belgilar | turli metodlar; birlashtirish **F2 → F3** |
| `Corrector`, `Suffixes`, `LetterModel`, `Lang`, `Layouts`, assets, `tools/*.py` | faqat o'qish | faqat o'qish | faqat o'qish | hech kim o'zgartirmaydi |
| `tools/run_tests.sh` | +1 | +1 | +1 | faqat qo'shish |
| `docs/` | ✔ | ✔ (TESTING qo'lda) | ✔ (UI-SPEC) | har agent o'z bandi |

Versiya 1.9.0, `versionCode` = joriy + 1 (`app/build.gradle.kts` va `build-apk.sh` birga), DECISIONS — keyingi bo'sh raqamlar (hozir oxirgisi
D-051; 1.8.0 F1–F3 yozuvlari ham koordinatorda), CLAUDE.md xaritasiga 3 qator — **koordinator**. Har biridan keyin `tester` + `privacy-guard`;
F1 — `linguist` ham (yolg'on misollar, qo'shimcha xatolari).

---

#### F1 · ★ Morfologik tuzatish — lug'atda yo'q, lekin to'g'ri tuzilgan so'zdagi opechatka (`MorphFix`)

**Nima qiladi.** Faqat Özbekça (uz). Yozilgan so'z lug'atda yo'q, `wellFormed` ham emas (ya'ni o'zi to'g'ri shakl emas), oddiy tuzatish
(`Corrector` — lug'at so'zlari) bo'sh slot qoldirgan bo'lsa — 1-tahrir uzoqlikdagi **lug'atda yo'q, lekin lug'atdagi o'zak (f ≥ 20) +
to'g'ri qo'shimchalar zanjiri** bo'lgan nomzodlar taklif qilinadi. Faqat taklif (D-013), tuzatish slotida (o'rtada, agar lug'at nomzodi bo'lmasa).
1. `kitobimdq` → `kitobimda` (q ↔ a — qo'shni emas, lekin yagona to'g'ri shakl), `kitoblarimgs` → `kitoblarimga`, `işxonamizfa` → `işxonamizga`,
   `oilamizdagilsrga` → `oilamizdagilarga`, `ketayotganmisn` → `ketayotganmisan` (tushib qolish), `yaxşiliq` → `yaxşilik` (qo'shimcha moslashuvi).
2. Tegilmaydi: lug'atda bor so'z; o'zi `wellFormed` so'z (`Toşkentdagilarga` — himoya, D-044); davomi bor prefiks (`kitobimd` — yozilmoqda, D-015);
   < 5 harf; raqam/KATTA; uzc/ru/en (UzMorph faqat uz); shaxsiy so'z ≥ 2 (mavjud shart).
3. Qolgan oqim o'zgarmaydi: lug'atdagi tuzatish bor bo'lsa u birinchi, MorphFix bo'sh slotlarni (ko'pi bilan 2 ta) to'ldiradi.

**Asos:** jadval #1–#3. Raqobatchilarda o'zbekcha morfologik tuzatish topilmadi (to'liq shakl lug'atlari); 124k lug'at bilan ham agglyutinativ
shakllarning hammasini sanab bo'lmaydi — o'zak + zanjir yagona miqyoslanadigan yo'l (D-010 dan farqi: n-gram o'zgarmaydi, faqat tuzatish nomzodi).

**Sof klass** (Android'siz, lambda'siz):
```java
final class MorphFix {
    static final int MIN_LEN = 5;            // kalit uzunligi
    static final int MIN_STEM_F = 20;        // linguist T6: o'zak chastotasi
    static final int MAX_OUT = 2;            // bo'sh slotlarni ko'pi bilan shuncha to'ldiradi
    static final double PENALTY = 1.0;       // ln birlikda — teng holatda lug'at nomzodi ustun
    /** Tezkor filtr: key ning f ≥ MIN_STEM_F bo'lgan eng qisqa ≥ 3 harfli o'zak oxiri (k/g, q/ğ almashinuvi bilan); −1 — nomzod yo'q. */
    static int stemEnd(String key, UzMorph.Dict d);
    /** Nomzodlar (kalit ko'rinishida, eng yaxshisi birinchi, ≤ n): 1-tahrir, d.freq(c) < 0, Suffixes.wellFormed(c), o'zagi f ≥ MIN_STEM_F. */
    static List<String> candidates(String key, Corrector corr, UzMorph.Dict d, int n);
    /** Ball: ln(1 + o'zak f) − PENALTY + (qo'shni tugma almashtirish bo'lsa Corrector.ADJACENT_BONUS). */
    static double score(String cand, String key, Corrector corr, UzMorph.Dict d);
}
```
`UzMorph` ga faqat qo'shiladi: `static String stem(String key, Dict d)` — `analyzable` bilan bir xil sikl, topilgan o'zakni (fe'l bo'lsa — `-moq`siz
o'zakni) qaytaradi, topilmasa null. `analyzable` o'zgarmaydi (regressiya xavfi yo'q); test ikkalasining mosligini tekshiradi.

**Algoritm.**
- 1-bosqich (dum): `e = stemEnd(key)`; `e < 0` → bo'sh. Tahrirlar (o'chirish, qo'shni o'rin almashuvi, almashtirish, qo'shish — `Lang.UZ`
  tuzatish alifbosi) faqat `i ≥ e − 1` pozitsiyalarda (qo'shimcha qismi + o'zak oxirgi harfi — `yurak/yuragi`, `-lik/-liq`); har nomzod:
  `d.freq(c) < 0` va `Suffixes.wellFormed(c, d)` va `UzMorph.stem(c, d)` chastotasi ≥ `MIN_STEM_F`.
- 2-bosqich (o'zak ichidagi xato, `kitpbimda`): 1-bosqich bo'sh va `key.length() ≤ 14` bo'lsa — `corr.candidates(key, n, morphScorer)`, bu yerda
  `morphScorer` faqat yuqoridagi shartlarga mos lug'atda yo'q nomzodga ball beradi (lug'at so'zi → −1, ular oddiy tuzatishda).
- Tartib: `score` ↓, teng — alifbo. `Predictor.rejected` (qo'pol, yashirilgan) — tashlanadi.
- Tezlik: 1-bosqich ~(dum uzunligi × 2 × alifbo) ≈ 300 nomzod, `freq` — ikkilik qidiruv; `wellFormed` faqat `freq < 0` lar uchun. Mo'ljal: p95 ≤ 1.5 ms (JDK).

**Android ulanish (`Predictor`, `AlifboIME` ga tegmaydi):**
- `public boolean morphFix = true;` (MorphFixEval natijasiga qarab koordinator o'chirishi mumkin).
- `corrections()` oxirida (`cont > 0` tarmog'idan oldin emas — uz da u allaqachon `return none`): `if (morphFix && lang == Lang.UZ && md != null &&
  !guard && out.size() < n)` → `MorphFix.candidates(key, corrector, md, Math.min(n - out.size(), MorphFix.MAX_OUT))` — `out` ga qo'shiladi.
  `guard == true` (yozilgan so'z `wellFormed` yoki tugallanadigan) — MorphFix ishlamaydi.
- Ko'rinish va tanlash — mavjud tuzatish yo'li (`onPick`): o'rganish qoidalari o'zgarmaydi (tanlangan so'z oddiy so'z kabi; D-016 — 2 marta).

**Maxfiylik:** yangi o'qish yo'q (o'sha `prefix`), saqlash yo'q; parol/texnik/inkognito — takliflar o'chiq (mavjud).

**Testlar** (`tests/MorphFixTest.java`; `run_tests.sh`: `PredictorTest` qatoridagi bog'liqliklar + `$K/MorphFix.java`; kichik `Dict` — xarita):
1. Lug'at: `kitob:500, işxona:40, oila:300, ket:…+ketmoq:200, yaxşi:900` → `kitobimdq` ⊃ `kitobimda`; `kitoblarimgs` → `kitoblarimga`;
   `işxonamizfa` → `işxonamizga`; `ketayotganmisn` ⊃ `ketayotganmisan`; `yaxşiliq` → `yaxşilik`.
2. Yo'q: lug'atdagi so'z; `wellFormed` so'z (`kitoblarimizda`); o'zak f < 20 (`masjid:3`); < 5 harf; `stemEnd` −1 (`qwerty`).
3. Nomzodlar hech qachon lug'atda bor so'z emas; har biri `Suffixes.wellFormed`; takrorsiz; ≤ n.
4. `UzMorph.stem` ↔ `analyzable`: 2000 tasodifiy kalitda `stem != null == analyzable` (haqiqiy `uz_words.txt`, agar mavjud).
5. Tartib: o'zagi chastotaliroq nomzod birinchi; qo'shni tugma bonusi teng holatni hal qiladi.
6. `Predictor` integratsiyasi: lug'at tuzatishi bor bo'lsa — u birinchi, MorphFix keyin; `morphFix=false` → natija eski bilan bayt-bayt bir xil;
   uzc/ru/en — o'zgarishsiz; `guard` holatida — yo'q.
7. 2-bosqich: `kitpbimda` → `kitobimda`; 15+ harfli so'zda 2-bosqich ishlamaydi.
8. Tezlik (haqiqiy uz paketi): `candidates` o'rtacha < 0.5 ms, p95 < 1.5 ms, maksimum < 10 ms (1000 tasodifiy buzilgan so'z).

**Oflayn baholash** (`tests/MorphFixEval.java`; Leipzig uz, **D-041 bo'linmasi** (gap %25 == 0, kirill → yangi lotin), 3 urug' × 2000 gap;
haqiqiy `LanguagePack`, shaxsiysiz; so'z oxirida — kursor so'zdan keyin, bo'sh joydan oldin):
- Buzish turlari (≥ 5 harfli so'z, natija lug'atda bo'lmasa): (a) qo'shni tugma almashtirish; (b) tushib qolish (keksalarda eng ko'p — jadval #4);
  (c) qo'shni o'rin almashuvi; (d) qo'shaloq qo'shish; (e) qo'shimcha qismida `k↔q`, `g↔ğ` (SimRelUz). Hisobot — asl so'z lug'atda **bor** /
  **yo'q** bo'yicha alohida; **R-list** — asl so'z `wellFormed` va o'zagi f ≥ 20.
- Yolg'on: **FPc** — toza (buzilmagan) tokenlarda o'rtadagi taklif MorphFix nomzodi bo'lgan ulush (barcha tokenlar va alohida — lug'atda yo'q,
  `wellFormed` emas tokenlar: ismlar, o'zlashmalar); xuddi shu `tests/data/chat_uz.txt` da (200 gap).
- **Qabul (majburiy, bajarilmasa `morphFix = false`):** FPc +≤ 0.3 pp (barcha tokenlar), ≤ 3% (lug'atda yo'q, tanilmagan tokenlar), chat ≤ 0.5%;
  `SuffixEval` M4 ≤ 2%, M5 ≥ 98%; `PredictEval` (Leipzig + chat) 2 harf/KSR −0.1 pp dan ko'p tushmasin; `SpellEval` o'zgarmaydi (`SpellLogic` tegilmaydi).
- **Tiklash (realistik):** asl so'z lug'atda yo'q — top-3 ~0% → **≥ 55%**, top-1 ≥ 40%; R-list top-3 ≥ 75%; buzish turlari bo'yicha jadval
  (tushib qolish va (e) alohida); chiqqan MorphFix tuzatishlarining top-1 aniqligi ≥ 70%. Tiklash past, yolg'on chegarada bo'lsa — yoqiq
  qoladi, DECISIONS'da (D-050 tamoyili). `corrections` p95 +≤ 1.5 ms; APK +0 (kod ≤ 5 KB).
- Qo'lda (TESTING.md): Telegram'da `kitobimdq ` → o'rtada `kitobimda`; `Toşkentdagilarga` — tuzatilmaydi.

**Xavflar:** ismlar/o'zlashmalar (`Telegramdagilarga` — `Telegram` lug'atda bo'lsa `wellFormed`, tuzatilmaydi; lug'atda yo'q ism — FPc o'lchovi);
bir nechta to'g'ri nomzod (`kitobimda/kitobimdan`) — top-3 ikkalasini ham ko'rsatadi; `UzMorph` ning noto'g'ri tahlillari (D-044 ochiqlari) —
yolg'on nomzod beradi, FPc ushlaydi. **Rad etilgan variantlar:** 2-tahrir (D-014); n-gramni o'zak+qo'shimcha modeliga almashtirish (D-010);
MorphFix'ni imlo tekshiruviga ham ulash (SpellLogic — alohida o'lchov bilan keyin); neyron tuzatgich (D-002).
**Fayllar:** `MorphFix.java` (yangi), `UzMorph.java` (`stem` qo'shiladi), `Predictor.java` (`morphFix`, `corrections` 1 blok), `tests/MorphFixTest.java`,
`tests/MorphFixEval.java`, `tools/run_tests.sh`, docs (ARCHITECTURE + xarita — koordinator, TESTING, CHANGELOG).

---

#### F2 · Oson yoziş — keksalar va qo'li titraydiganlar uchun (`TapFilter` + sozlamalar)

**Nima qiladi.** Besh qism, hammasi ixtiyoriy; sozlashdagi bitta tugma barchasini yoqadi.
1. **Takroriy tegişni e'tiborsiz qoldiriş** (`tap_filter`, standart o'chiq): harf tugmasi oldingi bosishdagi **aynan shu tugma** qo'yib yuborilgandan
   < `WINDOW_MS` (150) ichida yana bosilsa va harf modeli bo'yicha shu harfning takrorlanishi kam ehtimolli bo'lsa (`P < P_MIN`) — bosish tashlanadi
   (tebranish ham, harf ham yo'q). `katta`, `ikki`, `Alloh`, `Muhammad` — modelda qo'shaloq ehtimoli yuqori → o'tadi. ⌫, böşliq (ikki böşliq —
   nuqta, `double_space`), Enter, Shift, belgilar sahifasi — filtrlanmaydi. Parol/texnik maydonda — o'chiq (harf modeli yo'q, parol harflari tasodifiy).
2. **Uzoq bosiş** (`long_press`, ms; 0 = "Avto"): Avto — tizim "Touch & hold delay" ≤ 500 ms bo'lsa hozirgi 350 ms (xatti-harakat o'zgarmaydi), aks holda
   tizim qiymati (≤ 1500); yoki 350 / 600 / 900. ⌫ takrori: boshlanishi `max(380, uzoq bosish + 30)`, tezligi uzoq bosish ≥ 600 bo'lsa 100 ms (hozir 50 —
   keksalar uchun bir zumda ko'p belgi o'chadi).
3. **Yuqori kontrast** mavzusi (`Theme.CONTRAST`, "Yuqori kontrast"): matn/tugma ≥ 7:1 (WCAG AAA), tugma/fon ≥ 3:1 (WCAG 1.4.11), urg'u/fon ≥ 3:1;
   Samsung uslubida (masalan, qora fonda sariq/oq tugmalar, qora harflar) — ranglar `ThemeTest` bilan tanlanadi.
4. **Tugma ovozi** (`key_sound`, standart o'chiq): `AudioManager.playSoundEffect(FX_KEYPRESS_STANDARD / _SPACEBAR / _DELETE / _RETURN, -1)` (API 3,
   **ruxsatsiz**), faqat `getRingerMode() == RINGER_MODE_NORMAL` bo'lsa (ovozsiz/tebranish rejimida jim).
5. **"Keksalar uçun"** tugmasi ("Körinish" kartasida): `KEY_SIZE = XL`, `THEME = contrast`, `long_press = 600`, `tap_filter = true`, `key_sound = true`,
   `haptics = true` — Toast "Keksalar uçun sozlandi · har birini alohida özgartiriş mumkin". Har sozlama alohida qatorda qoladi.

**Asos:** jadval #4–#6; strategik tahlil C (qulaylik jadvali — 4 ta bo'shliq). Ataylab qo'shaloq tegish keksalarda sekin (~4.7 WPM ≈ 2.5 s/harf),
sakrash esa 20–120 ms — oyna 150 ms ularni ajratadi; tez yozuvchida ham harf modeli qo'shaloq harfni saqlaydi (o'lchanadi).

**Sof klass** (Android'siz):
```java
final class TapFilter {
    static final int WINDOW_MS = 150;
    static final float P_MIN = 0.02f;            // TapEval bilan tanlanadi: {0.005, 0.01, 0.02, 0.05}
    static final int LONG_AUTO = 0;
    /** prior — LetterModel keyingi harf ehtimollari (KeyboardView'dagi TouchDecoder priori, alphabet tartibida); null — faqat DOUBLE_OK ro'yxati. */
    boolean drop(char letter, long downTime, float[] prior, String alphabet);
    void up(char letter, long upTime);            // oxirgi qo'yib yuborilgan harf va vaqt — faqat xotirada
    void reset();                                 // yangi maydon, so'z chegarasi emas
    /** Qo'shaloq bo'lishi mumkin harflar (prior yo'q bo'lganda): har til lug'atidan — so'zlarning ≥ 0.1% ida qo'shaloq (test bilan qotirilgan). */
    static boolean doubleOk(char c, Lang lang);
    static int longPressMs(int choice, int systemTimeout);   // Avto: systemTimeout ≤ 500 → 350, aks holda min(systemTimeout, 1500)
    static int repeatStartMs(int longPress);                  // max(380, longPress + 30)
    static int repeatMs(int longPress);                       // longPress ≥ 600 → 100, aks holda 50
}
```

**Android ulanish:**
- `KeyboardView`: maydonlar `TapFilter tapFilter` (null — o'chiq), `int longPressMs = 350, repeatStartMs = 380, repeatMs = 50`, `boolean sound`;
  setterlar `setTapFilter(boolean)`, `setLongPress(int)`, `setSound(boolean)`. `releasePress()` da oddiy bosish tarmog'i (`listener.onKey(k)` dan
  oldin): `k.code == Layouts.CHAR && tapFilter != null && tapFilter.drop(...)` → `invalidate(); return;` (TouchDecoder `touchTyped` ham chaqirilmaydi —
  tashlangan bosish o'rganilmaydi); har harf qo'yib yuborilganda `tapFilter.up(...)`. `LONG_PRESS_MS/REPEAT_*` konstantalari o'rniga maydonlar.
  `startPress` da haptik yonida `if (sound) click(k.code)` (`AudioManager` bir marta olinadi). `setPassword(true)` → filtr o'chadi.
- `Theme`: `CONTRAST` id, `ALL` ro'yxatiga "Yuqori kontrast"; mavjud konstruktor bilan palitra.
- `Settings`: `LONG_PRESS = "long_press"` (int), `TAP_FILTER = "tap_filter"`, `KEY_SOUND = "key_sound"` (izohlar bilan — "faqat sozlama, matn emas").
- `SetupActivity` ("Körinish" kartasi): "Keksalar uçun" havola-tugmasi; "Uzoq bosiş — Avto" tanlovi (KeySize tanlovi uslubida), "Takroriy tegişni
  e'tiborsiz qoldiriş", "Tugma ovozi" almashtirgichlari. Birinchi ochilishda `getResources().getConfiguration().fontScale ≥ 1.3` bo'lsa — kartada
  bir qatorlik tavsiya "Telefoningizda katta şrift — «Keksalar uçun» ni sinab köring" (saqlanmaydi).
- `AlifboIME.onStartInputView` (430-qatordagi sozlamalar bloki): `view.setLongPress(TapFilter.longPressMs(prefs.getInt(Settings.LONG_PRESS, 0),
  ViewConfiguration.getLongPressTimeout()))`, `view.setTapFilter(prefs.getBoolean(Settings.TAP_FILTER, false) && !sensitiveField)`,
  `view.setSound(prefs.getBoolean(Settings.KEY_SOUND, false))`.

**Maxfiylik:** ruxsat yo'q (`AudioManager.playSoundEffect`, `ViewConfiguration`, `Configuration.fontScale` — ruxsatsiz, API ≤ 3); filtr faqat oxirgi
harf va vaqtini xotirada tutadi (D-040 kabi, maydon almashganda tozalanadi), diskka hech narsa; yangi sozlamalar — ha/yo'q va son.

**Testlar** (`tests/TapFilterTest.java`; `run_tests.sh`: `CORE` + `$K/Lang.java $K/TapFilter.java`; `tests/ThemeTest` ga qo'shimcha):
1. Bir harf 60 ms ichida takror, `prior[c] = 0.001` → `drop == true`; `prior[c] = 0.3` (`kat|t`) → false; 200 ms → false; boshqa harf → false.
2. `prior == null`: `doubleOk('l', UZ)` (Alloh), `'k'`, `'t'`, `'s'`, `'n'`, `'m'`, `'r'`, `'y'` → o'tadi; `'ş'`, `'ç'`, `'ğ'` → 60 ms da tashlanadi.
3. `reset()` dan keyin hech narsa tashlanmaydi; ketma-ket uch bosish (sakrash + sakrash) — ikkalasi tashlanadi, keyingi haqiqiy bosish o'tadi.
4. `longPressMs`: (0, 400) → 350; (0, 500) → 350; (0, 1000) → 1000; (0, 3000) → 1500; (600, 400) → 600. `repeatStartMs/repeatMs` qiymatlari.
5. `ThemeTest`: `CONTRAST` — matn/tugma ≥ 7.0, maxsus tugma matni ≥ 7.0, tugma/fon ≥ 3.0, urg'u/fon ≥ 3.0 (`Theme.contrast`).
6. `doubleOk` ro'yxati haqiqiy `uz_words.txt` dan qayta hisoblanganda qotirilgan ro'yxat bilan bir xil (fayl mavjud bo'lsa).

**Oflayn baholash** (`tests/TapEval.java`; Leipzig uz / Tatoeba ru, en — D-041 ajratilgan qismi, haqiqiy `LetterModel`; sintetik vaqt modeli, urug' bilan):
- Har gap harflar oqimi; sakrash: har bosishdan keyin 3% ehtimol bilan o'sha harf `dt ~ U(20, 120)` ms da takror (Nicolau — qo'shimcha harf xatosi).
  Profillar: **keksa** — harflar orasi `U(250, 1500)` ms; **tez** — `U(90, 400)`, ataylab qo'shaloq harf `U(90, 220)` ms.
- O'lchov: tashlangan sakrashlar ulushi; yo'qolgan haqiqiy qo'shaloq harflar (qo'shaloq harflar soniga nisbatan); `P_MIN` va `WINDOW_MS` jadvali.
- **Qabul (majburiy):** keksa profilida yo'qolgan qo'shaloq harf **0** (≤ 0.1%), tez profilda ≤ 1% (bajarilmasa — `P_MIN` pasaytiriladi; baribir
  bo'lmasa filtr faqat "Keksalar uçun" ichida qoladi, alohida almashtirgichsiz); **tiklash:** sakrashlarning ≥ 90% i tashlanadi (oyna 150 ms).
- Qo'lda (TESTING.md, Android 5 va 12+): tizim "Touch & hold delay = Long" → uzoq bosish ~1 s; ovozsiz rejimda tugma ovozi yo'q; kontrast mavzusi
  quyosh ostida; "Keksalar uçun" → 5 sozlama o'zgardi; TalkBack bilan filtr xalal bermaydi (teginib o'rganishda bosish `performAction` orqali — filtrsiz).

**Xavflar:** tez yozuvchining ataylab qo'shaloq harfi (o'lchov + standart o'chiq); ovoz — ba'zi telefonlarda tizim "Touch sounds" o'chiq bo'lsa ham
chalinadi (`playSoundEffect` FX_KEYPRESS — LatinIME bilan bir xil, ringer tekshiruvi yetarli); XL + kontrast kichik ekranda — `KeySize` ekran cheklovi
(D-038) o'zgarmaydi. **Rad etilgan variantlar:** tebranish kuchi (`VIBRATE` ruxsati — 0 ruxsat kafolati); tizim "Ignore repeated touches" ni
o'qish (yashirin `Settings.Secure` kaliti, qurilmaga bog'liq); har harfga alohida oyna (murakkab, foydasi o'lchanmagan); uzoq bosishni erkin slayder
(4 qiymat sodda va test qilinadi — D-038 tamoyili).
**Fayllar:** `TapFilter.java` (yangi), `KeyboardView.java`, `Theme.java`, `Settings.java`, `SetupActivity.java`, `AlifboIME.java` (`onStartInputView` 3 qator),
`tests/TapFilterTest.java`, `tests/ThemeTest.java` (qo'shimcha), `tests/TapEval.java`, `tools/run_tests.sh`, docs (UI-SPEC sozlash, TESTING, CHANGELOG).

---

#### F3 · ★ Özgarişni körsatuvçi takliflar — tuzatish nimani o'zgartirganini ko'rsatish (`DiffMarks`)

**Nima qiladi.** Takliflar qatoridagi so'z yozilgan so'zdan **harf bilan** farq qilsa, o'zgargan yoki qo'shilgan harflar urg'u rangida va ostida
2dp chiziq bilan chiziladi; o'chirilgan harf ko'rsatilmaydi.
1. Tiklash: `togri` → t**ö**ğ… (`ö`, `ğ` belgilangan), `ozbekiston` → **Ö**zbekiston, `xayot` → **h**ayot, `to'g'ri` → t**ö**ğri (apostroflar o'chgani — belgisiz).
2. Tuzatish/MorphFix: `kitobimdq` → kitobimd**a**, `rahmt` → rahm**a**t (qo'shilgan harf), `maktabga` (to'g'ri) — taklif o'zgarmagan, belgisiz.
3. CrossLang/LayoutSwap: `yaxshimisiz` (en) → yax**ş**imisiz; `ghbdtn` → `привет` — boshqa yozuv, belgisiz.
4. Davom bilan tiklash: `tog` → t**ö**ğri (yozilgan qism ichidagi o'zgarish belgilanadi, davom qismi — oddiy).
5. Belgilanmaydi: sof davom (`kit` → `kitob`); faqat katta-kichik harf farqi (`toşkent` → `Toşkent`); tahrir masofasi > max(2, uzunlik/3); boshqa yozuv;
   prefiks bo'sh (keyingi so'z bashorati — oldingi so'z bilan solishtirilmaydi, yolg'on belgi bo'lmasin), faqat bo'sh joydan keyingi swap/CrossLang
   (`swapAfterSpace`, `swapTyped` ma'lum) bundan mustasno.
6. TalkBack: slot nomi "töğri, özgariş: ö, ğ" (CandidateView a11y tuguni).

**Asos:** jadval #7–#9. Yangi alifbo o'rganilayotgan yillarda (darsliklar 2027–2031) har tiklash taklifi kichik dars bo'ladi: foydalanuvchi `o` →
`ö` ni har kuni ko'radi; rasmiy matn yozuvchi esa nima almashishini tanlashdan oldin ko'radi. Raqobatchilarda taklif ichida harf belgilash topilmadi
(Gboard 2025-10 — matndagi avtotuzatilgan so'zni ajratadi, bu boshqa).

**Sof klass** (Android'siz):
```java
final class DiffMarks {
    static final int[] NONE = new int[0];
    /** shown — takliflar qatoridagi ko'rinish; typed — yozilgan (xom) so'z. Natija — shown dagi belgilanadigan indekslar (o'sib boruvchi), yo'q — NONE. */
    static int[] marks(String typed, String shown, Lang lang);
    /** TalkBack uchun: "ö, ğ" (takrorsiz, tartib bilan); belgi yo'q — null. */
    static String spoken(String shown, int[] marks);
}
```
**Algoritm.** `a = lang.canonical(lower(typed))`, `b = lang.canonical(lower(shown))` (uzunligi `shown` bilan 1:1 bo'lmasa — NONE). `b.startsWith(a)` → NONE.
Yozuvlar har xil (lotin/kirill) → NONE. Yarim-global Levenshtein (Damerau o'rin almashuvi bilan), `b` oxiridagi qo'shish bepul (davom); masofa
> `max(2, a.length() / 3)` → NONE. Orqaga yurish: almashtirilgan va qo'shilgan (`b` dagi) pozitsiyalar → indekslar; apostrof (`'`, `ʻ`, `ʼ`) o'chirilishi
va `o' → ö` kabi "harf + apostrof → bitta harf" — bitta almashtirish (`ö` belgilanadi). Tezlik: so'z ≤ 32 belgi, O(n·m) — < 0.05 ms.

**Android ulanish:**
- `CandidateView`: `void setSuggestions(String[] w, int[][] marks)` (eski `setSuggestions(w)` → `marks = null`); `onDraw` dagi so'z chizishda belgilar
  bo'lsa — matn markazlangan holda segmentlarga bo'linadi (`measureText` bilan), belgilangan harflar `theme.accent` rangida + ostida 2dp chiziq;
  qisqartirilgan shrift (`size` sikli) hisobga olinadi. A11y: slot `contentDescription` = so'z + (`spoken != null` ? ", özgariş: " + spoken : "").
- `AlifboIME.updateSuggestions()` oxirida (612-qator): `typed = inside ? rec.word() : c.prefix`; `marks[i] = DiffMarks.marks(typed, s[i], lp.lang)`
  (prefiks bo'sh bo'lsa — faqat `swapShown` slotida `swapTyped` bilan); emoji va tinish maslahati sloti — belgisiz; `candidates.setSuggestions(s, marks)`.
  Boshqa `setSuggestions(NONE)` chaqiruvlari o'zgarmaydi.

**Maxfiylik:** yangi o'qish/saqlash yo'q — `typed` allaqachon o'qilgan prefiks; belgilar faqat chizish uchun.

**Testlar** (`tests/DiffMarksTest.java`; `run_tests.sh`: `CORE` + `$K/Lang.java $K/DiffMarks.java`):
1. `togri`→`töğri` = {1, 2}; `to'g'ri`→`töğri` = {1, 2}; `xayot`→`hayot` = {0}; `ozbekiston`→`Özbekiston` = {0}; `yaxshimisiz`→`yaxşimisiz` = {3}.
2. `kitobimdq`→`kitobimda` = {8}; `rahmt`→`rahmat` = {4}; `kitobb`→`kitob` = NONE (faqat o'chirish).
3. Davom: `kit`→`kitob` = NONE; `tog`→`töğri` = {1, 2}; `Kit`→`kitob` = NONE (katta-kichik).
4. Yozuv: `ghbdtn`→`привет` = NONE; `кандай`→`қандай` = {0} (uzc); masofa katta (`abc`→`xyzuvw`) = NONE.
5. `spoken`: "ö, ğ"; takroriy harf bir marta; NONE → null.
6. `ʼ` tutuqli ko'rinish (`maʼno`) va `ma'no` yozuvi — NONE.
7. Tezlik: 100 000 juft — o'rtacha < 0.05 ms.

**Oflayn baholash** (`tests/DiffEval.java`; `RestoreEval`/`RecorrectEval` generatorlari, D-041 bo'linmasi, haqiqiy `Predictor`):
- Har holatda takliflar va belgilar: (i) apostrofsiz yozuv (tiklash), (ii) opechatka (tuzatish), (iii) toza prefiks (1–3 harf, davom).
- **Qabul (majburiy):** (iii) da yolg'on belgi ≤ 0.1% taklif; testlar 100%. **Tiklash:** (i)–(ii) da o'rtadagi taklif asl so'z bo'lgan holatlarning
  ≥ 95% ida ≥ 1 belgi; chizish `onDraw` +≤ 0.3 ms (qo'lda o'lchov, Android 5). APK +0 (kod ≤ 4 KB).
- Qo'lda (TESTING.md): `togri` → o'rtada `töğri`, ö va ğ ajralib turadi (barcha mavzularda, kontrast mavzusida ham); TalkBack "özgariş: ö, ğ";
  o'quvchi/keksa bilan 5 daqiqalik kuzatuv (ixtiyoriy) — belgilar tushunarlimi.

**Xavflar:** ko'p belgi "shovqin" bo'lishi (masofa chegarasi bilan cheklanadi); rang ko'r foydalanuvchi — chiziq ham bor (faqat rang emas, WCAG 1.4.1);
tor slotda qisqargan shrift — chiziq qalinligi `dp` da qat'iy. **Rad etilgan variantlar:** tanlashdan keyin takliflar qatorida izoh ("x → h")
(keyingi so'z bashoratini yashiradi); faqat rang (WCAG 1.4.1); o'chirilgan harfni ustidan chizilgan holda ko'rsatish (tor slotda o'qilmaydi).
**Fayllar:** `DiffMarks.java` (yangi), `CandidateView.java`, `AlifboIME.java` (`updateSuggestions` oxiri), `tests/DiffMarksTest.java`, `tests/DiffEval.java`,
`tools/run_tests.sh`, docs (UI-SPEC takliflar qatori, TESTING, CHANGELOG).

---

**Birlashtirish tartibi:** F1 — mustaqil (`Predictor`, `UzMorph`, yangi klass). `AlifboIME`: **F2 → F3** (turli metodlar: `onStartInputView` /
`updateSuggestions`; to'qnashuv kutilmaydi). F3 F1 dan oldin birlashsa ham ishlaydi (MorphFix takliflari keyin avtomatik belgilanadi). Koordinator:
versiya 1.9.0, DECISIONS yozuvlari (MorphFix — o'lchov natijasi; Oson yoziş — `P_MIN/WINDOW_MS` qarori, privacy-guard: `AudioManager` ruxsatsiz;
DiffMarks), CLAUDE.md xaritasiga 3 qator (`MorphFix`, `TapFilter`, `DiffMarks`), CHANGELOG "1.9.0". **Foydalanuvchi qarori kerak emas**
(yangi ruxsat/o'qish/saqlash yo'q; F2 sozlamalari — matn emas). Qaror talab qiladigan kuchli g'oyalar — "Mahsulot g'oyalari" dagi
"Foydalanuvchi qarori kerak (1.9.0 tahlili)" ro'yxatida (ochiq kod + qayta yig'iladigan reliz, shifrlangan eksport, "Tekşiriş", ovoz).

**Keyingi navbat (1.9.x / 2.0):** verguldan keyingi kontekst (T4, `Predictor` — F1 dan keyin), takliflar shrifti KeySize bilan (`CandidateView` —
F3 dan keyin), O'zbekcha vaznli xato modeli, tegish nuqtalari bilan tuzatish, maktab rejimi, linguist T7–T9/T11–T12; **2.0 — swipe** (o'z SHARK2,
alohida reja, yuridik tekshiruv), sof Java kichik harf modeli tajribasi (faqat `tests/` da o'lchov).

### 2026-10-27 (2.0 rejasi)

Foydalanuvchi talabi (2026-10-27): xavfsiz, ommabop, hamma uchun foydali, ilmiy asoslangan yangiliklar; raqobatchilardan ustunlik joylarini
chuqur o'ylash; kod agentlari strategik kuchli kod yozadi. **F1 — majburiy, foydalanuvchi tasdiqlagan** (D-057: "Aa" → butun matnni imlo
bo'yicha tekshirish — HA). F2, F3 — strategik tahlildan: murakkablik ≤ 3, turli fayllarda, yangi ruxsat/o'qish/saqlash yo'q.

**Tanlov mantig'i.**
1. 1.3–1.9 dagi barcha til qatlamlari (`SpellLogic`, `MorphFix`, `TextRestorer`/`SkeletonIndex`, `SpaceSplit`, `PunctHints`, `fixMixed`)
   hozir **faqat yozish paytida, kursordagi bitta so'z** uchun ishlaydi. Tayyor matnni (yuborishdan oldin, ariza, nusxalangan matn) tekshirish
   yo'q — F1 shu qatlamlarni bitta tekshiruvga yig'adi; yangi til ma'lumoti kerak emas, faqat yangi UI va birlashtiruvchi klass.
2. Raqobatchilarda butun matn tekshiruvi — server yoki flagman AI (Gboard Writing Tools — Gemini Nano v2+; Samsung Writing Assist — Galaxy AI),
   hech birida o'zbek tili yo'q. **Oflayn, 0 ruxsatli, o'zbek morfologiyasi va ikki alifboni biladigan "proofread" — faqat biz.**
3. F2 — strategik tahlildagi "nega qaytib ketadi" №1 (swipe yo'q). To'liq swipe — murakkablik 5; **1-bosqich** (shablon dekoder, beta, standart
   o'chiq) — 3. Huquqiy to'siq kamaydi: asosiy Swype patenti US7453439 — "Expired - Fee Related", muddati 2025-02-14 ([Google Patents](https://patents.google.com/patent/US7453439));
   HeliBoard'ning ochiq swipe kutubxonasi hali chiqmagan ([NLnet](https://nlnet.nl/project/GestureTyping/)) — yangi alifboda ochiq, oflayn swipe birinchi bo'ladi.
   (Yuridik maslahat emas — boshqa patentlar, masalan IBM SHARK oilasi, tekshirilmadi; Play'ga chiqishdan oldin qayd.)
4. F3 — har kungi sifat, eng arzon: tuzatish tartibi (o'zbekcha xato modeli) va verguldan keyingi bashorat (T4 ilova tomoni); F1 ham foydalanadi.
5. Mezonlar — 1.7.0–1.9.0 saboqlari: **yolg'on — majburiy**, tiklash — realistik, sun'iy / qo'lda / haqiqiy ma'lumot alohida hisobot; dev/test
   bo'linmasi (D-041) — test qismi faqat oxirida bir marta.

**Raqobatchilar (WebSearch/WebFetch 2026-10-27; "?" — tasdiqlanmadi):**

| Mahsulot | Butun matn tekshiruvi | Qayerda hisoblaydi | O'zbek | Swipe | Manba |
|---|---|---|---|---|---|
| Gboard | Writing Tools: proofread, qayta yozish | Gemini Nano v2+ (Pixel, ba'zi Samsung/OnePlus/Xiaomi, 2025-09); kodda "Google servers" tugmasi (rasmiy emas) | yo'q (2025-02: faqat ingliz; de/es/fr/it/ja/ko kodda) | bor (neyron) | [AA](https://www.androidauthority.com/gboard-proofreading-more-languages-3527591), [AA](https://www.androidauthority.com/gboard-writing-tools-other-android-phones-3593589), [Jetstream](https://jetstream.blog/?p=212025) |
| Samsung Keyboard | Writing Assist (imlo, uslub); One UI 7 dan istalgan klaviaturada | Galaxy AI (qurilma/bulut ?) | ro'yxatda yo'q (~22 til, sahifa 2026-06) | bor | [Samsung](https://www.samsung.com/sg/support/mobile-devices/enhance-your-texting-experience-with-writing-assist-on-the-galaxy-s24/), [PhoneArena](https://www.phonearena.com/news/Samsungs-One-UI-7-frees-Galaxy-AI-writing-tools-from-its-own-keyboard_id167226) |
| Grammarly Keyboard | real vaqt grammatika/imlo, ohang | bulut (qurilmada — tasdiqlanmadi) | yo'q | — | [App Store](https://apps.apple.com/app/id1158877342), [AI Indigo 2026](https://aiindigo.com/blog/honest-review-grammarly-keyboard-in-2026) |
| Yandex Klaviatura | yozish paytida avtotuzatish; Speller API faqat ru/uk/en; YandexGPT "yaxshilash" | server | joylashuv (2019), tekshiruv yo'q | neyroswipe | [Yandex](https://yandex.ru/support/keyboard-android/en/dictionary), [Speller](https://yandex.ru/dev/speller/doc/ru/concepts/speller-overview) |
| Tilmoch (2025-04) | o'zbekcha grammatika/imlo/tinish, tarjima, ohang | "AI" (internet talabi aytilmagan) — alohida ilova, tizim klaviaturasi emas | bor | — | [mwm.ai](https://mwm.ai/apps/tilmoch/6739621237) |
| UZMORF Word qo'shimchasi (Nazirova va b. 2025) | o'zbekcha imlo + sodda gap grammatikasi | MS Word, kompyuter | bor | — | [ITVS 2025](https://m.math-net.ru/eng/itvs920) |
| HeliBoard | — | 0 internet | — | yopiq Google kutubxonasi bilan; ochiq kutubxona — NLnet (Rust ehtimoli), ma'lumot 2026-11-30 gacha | [wiki](https://github.com/HeliBorg/HeliBoard/wiki/Tutorial:-How-to-Contribute-Gesture-Data) |
| FUTO | — | oflayn | so'rov #2376 | neyron, ingliz QWERTY; MIT korpus 1M+ swipe | [arXiv 2606.25247](https://arxiv.org/abs/2606.25247) |
| **Biz (2.0)** | **F1: imlo + morfologiya + apostrofsiz + bo'linish/qo'shilish + tinish + aralash yozuv** | **telefonda, minSdk 21, 0 ruxsat** | **yangi alifbo, Ўзбекча, eski lotin** | **F2 1-bosqich (beta)** | — |

**Ustunlik (aniq):** (a) matn telefondan chiqmaydi — bu tekshiriladi (0 ruxsat, `INTERNET` yo'q), "qurilmada" da'vosi emas (Gboard'da ham server
tugmasi paydo bo'lgan); (b) o'zbek morfologiyasi (`kitobimdq` → `kitobimda` — lug'atda yo'q shakl), apostrofsiz va eski/yangi alifbo — hech bir
raqobatchida yo'q; (c) eski telefonda ishlaydi (Gemini Nano — faqat flagman); (d) har qanday ilovada (Telegram, portal, SMS) — alohida ilovaga
nusxalash shart emas (Tilmoch, UZMORF dan farqi); (e) swipe'da `ş` tugmasi **va** odatdagi `s→h` yo'li — yangi alifboga o'tayotganlar uchun.

**Ilmiy asos (WebSearch/WebFetch 2026-10-27; raqamlar annotatsiya yoki ikkilamchi manbadan — shunday belgilangan):**

| # | Manba | Asosiy natija | Bizga moslash |
|---|---|---|---|
| 1 | Kernighan, Church, Gale, COLING 1990 ([ACL](https://aclanthology.org/C90-2036/)); Brill & Moore, ACL 2000 ([ACL](https://aclanthology.org/P00-1037/)) | noisy channel: P(to'g'ri) × P(yozilgan \| to'g'ri); kanal (xato) modelini yaxshilash avvalgi eng yaxshi model xatosini ~yarmiga kamaytirgan (ikkilamchi: Toutanova & Moore 2002) | F3: o'zbekcha xato juftlari; F1: nomzod tartibi |
| 2 | Sirts, Baltic HLT 2012 (oldingi jadval) | agglyutinativ tilda — sodda non-word noisy channel + morfologik tahlilchi eng yaxshi | F1: `SpellLogic` + `MorphFix` birlashadi, neyron emas |
| 3 | Wilcox-O'Hearn, Hirst, Budanitsky, CICLing 2008; Wilcox-O'Hearn 2014 ([arXiv 1408.3153](https://arxiv.org/pdf/1408.3153)) | real-word xatoda trigram usuli resurs usullaridan yaxshi; **asosiy muammo — aniqlash** (yolg'on belgi) | F1: aniqlik birinchi, har tur alohida o'chiriladi; real-word — 2.0 ga kirmadi |
| 4 | Mukayese, TRSPELL-10 ([arXiv 2203.01215](https://arxiv.org/pdf/2203.01215)) | turkcha imlo benchmark: lug'atdan 10k so'z + sun'iy opechatka; aniqlash macro-F1 + tuzatish aniqligi | F1 `ProofEval` o'lchovlari: aniqlash va tuzatish alohida |
| 5 | Luhtaru va b. 2024 ([arXiv 2403.05493](https://arxiv.org/pdf/2403.05493)); Palma Gomez & Rozovskaya, ACL Findings 2025 ([ACL](https://preview.aclanthology.org/new-sigs/2025.findings-acl.1322/)) | odamnikiga o'xshash sun'iy xato GEC'ni +0.8…6 F0.5 yaxshilaydi (eston ham); sun'iy ma'lumot harf darajasini yaxshi, so'z darajasini yomon qamraydi | F1: sun'iy xato turlari foizi aniq yoziladi, linguist ro'yxati va haqiqiy sharhlar bilan tekshiriladi; so'z darajasi (qayta yozish) — doirada emas |
| 6 | Guzel Turhan, PeerJ CS 2025 (NoisyWikiTr; [PeerJ](https://peerj.com/articles/cs-2889.pdf)) | turkcha: kontekstli tuzatish kontekstsizdan aniqroq (LLM bilan) | F1: kontekst — `TextRestorer` Viterbi, `PunctHints` oynasi, gap boshi |
| 7 | Alloyorov, Acta TTPU 2023 ([acta.polito.uz](https://acta.polito.uz/index.php/journal/article/view/209)); SimRelUz LREC 2022 | o'zbekcha eng ko'p xatolar: oʻ/gʻ (apostrof), x/h; qo'shimcha moslashuvi | F1 sun'iy xato vaznlari; F3 juftlari |
| 8 | Kristensson & Zhai, UIST 2004 (SHARK2) | shakl + joylashuv kanali + til modeli, katta lug'at | F2 algoritmi |
| 9 | Reyal, Zhai, Kristensson, CHI 2015 ([St Andrews](https://research-repository.st-andrews.ac.uk/handle/10023/6882)) | lab + 4 hafta tabiiy sharoit: 28–39 WPM, CER 1.0–3.6%; ikkalasini ko'rganlar gestga o'tadi; harakatda bir qo'lda gest samaraliroq | F2 — foyda asosi; xato darajasi — asosiy muammo (beta) |
| 10 | Shen va b., Gesture2Text ([arXiv 2410.18099](https://arxiv.org/abs/2410.18099v1)); Ma va b. CHI 2025 (FLAN-T5, top-1 93.1%) | neyron dekoder SHARK2 dan top-4 da +37.2% (nisbiy/absolyut aniqlanmadi), ~4 MB | F2 cheklovi halol: shablon — beta, standart o'chiq |
| 11 | Miller & Kostarevas, FUTO Swipe ([arXiv 2606.25247](https://arxiv.org/abs/2606.25247), 2026-06) | MIT litsenziyali 1M+ swipe korpusi (12k+ sessiya), ingliz | F2: en uchun **haqiqiy** baholash ma'lumoti (faqat `tests/`, foydalanuvchi ruxsati bilan) |
| 12 | Lin va b., ASSETS 2018 (oldingi yozuv) | 65–81 yosh: gest tegishdan tezroq, so'z xatosi 6.79% vs 9.32% | F2: keksalar uchun ham |

2023–2026 da **topilmadi:** o'zbekcha ochiq imlo xatosi korpusi, o'zbekcha GEC/proofread maqolasi (arXiv), o'zbekcha swipe ma'lumoti yoki dekoderi.

**Tanlov:**

| # | Funksiya | Foyda | Murakk. | Noyob | Sof klass | O'lchanadigan maqsad |
|---|---|---|---|---|---|---|
| F1 | ★ "Aa" → Tekşiriş | 4 | 3 | ★ (oflayn o'zbekcha proofread) | `Proofreader`, `ProofSession` | toza matnda yolg'on ≤ 1.0% token; haqiqiy sharhlarda aniqlik ≥ 70%; sun'iy xatolarda topish ≥ 60%, top-1 ≥ 70% |
| F2 | Surib yoziş — 1-bosqich (beta) | 4 | 3 | ★ (yangi alifbo, `ş`/`s→h` ikki yo'l) | `GestureDecoder` | tegish regressiyasi ≤ 0.1%; sintetik top-1 ≥ 85% (σ 0.25); haqiqiy en top-1 ≥ 60% |
| F3 | Aqlli tuzatish tartibi + verguldan keyin | 4 | 2 | — (o'zbekcha xato modeli — topilmadi) | `ErrorModel` | toza so'zda yolg'on bayt-bayt o'zgarmaydi; "mistake" top-1 +5 pp; verguldan keyin top-3 +3 pp |

**Fayllar xaritasi — parallel yozish:**

| Fayl | F1 | F2 | F3 | Izoh |
|---|---|---|---|---|
| yangi sof klass + test | `Proofreader`, `ProofSession`, `ProofreaderTest`, `ProofSessionTest` | `GestureDecoder`, `GestureDecoderTest` | `ErrorModel`, `ErrorModelTest` | to'qnashuv yo'q |
| baholash (`tests/`, `run_tests.sh` ga KIRMAYDI) | `ProofEval` + `tests/data/proof_uz.tsv` (linguist) | `GestureEval` | `ErrorEval` (+ `PredictEval` vergul hisoboti) | D-041 bo'linmasi |
| `AlifboIME` | `CONVERT_CHOICES`, `onChoice`, yangi `startProof/onProof/endProof`, `proofSource`; `onKey`/`onUpdateSelection`/`onFinishInput` boshida guard | yangi `onGesture/pickGesture`; `onKey` (⌫) guard; `onStartInputView` sozlama | — | turli metodlar; `onKey` ikkalasida — **F1 → F2** |
| `CandidateView` | `setProof(…)` holati, `Listener.onProof`, chizish, TalkBack | — (muqobillar — mavjud `setSuggestions`) | — | |
| `KeyboardView` | — | iz yig'ish (`ACTION_MOVE`), iz chizish, `Listener.onGesture`, `setGesture` | — | |
| `TextRestorer` | faqat qo'shish: o'zgargan oraliqlar accessor'i (`spans()`, `inStart(k)`, `inEnd(k)`, `outText(k)`) | — | — | `restore` o'zgarmaydi |
| `Suggester` | — | faqat qo'shish: `topByFreq(n)` | — | |
| `Corrector` | faqat o'qish | — | `consider` bonusi: `max(qo'shni, ErrorModel)` | |
| `Predictor` | faqat o'qish | faqat o'qish (`context`) | `context`/`predict` — vergul tarmog'i | |
| `Settings`, `SetupActivity` | — | `gesture` (ha/yo'q) | — | |
| `SpellLogic`, `MorphFix`, `SpaceSplit`, `PunctHints`, `UzMorph`, `Suffixes`, `Transliterator`, `Lang`, `Layouts`, assets, `tools/*.py` | faqat o'qish | faqat o'qish | faqat o'qish | hech kim o'zgartirmaydi |
| `tools/run_tests.sh` | +2 | +1 | +1 | faqat qo'shish |
| `docs/` | UI-SPEC (Tekşiriş qatori), TESTING | UI-SPEC (iz), TESTING | TESTING | koordinator: ARCHITECTURE, xarita, DECISIONS, CHANGELOG |

---

#### F1 · ★ "Aa" → Tekşiriş — butun matnni oflayn imlo va tinish bo'yicha tekshirish (`Proofreader` + `ProofSession`)

**Nima qiladi.** "Aa" tanlovida yangi birinchi band **"Tekşiriş"**. Belgilangan matn, belgilanmagan bo'lsa butun maydon matni (D-023 dagi o'sha
`getSelectedText` / `getExtractedText`) bir marta o'qiladi, fon oqimida tahlil qilinadi, topilgan xatolar takliflar qatorida birma-bir ko'rsatiladi.
Har tuzatish **faqat foydalanuvchi bosganda** (D-013). Misol (Özbekça, Telegram, yuborishdan oldin):

`Hurmatli ustoz ertaga darsga kelolmayman çunki kitobimdq vazifa qolgan togri tuşunasiz degan umiddaman. 3 sinf bilan uçraşuv bormi.`

| # | Topilgan | Tur | Taklif (o'rtada, DiffMarks bilan) | Qatlam |
|---|---|---|---|---|
| 1 | ` çunki` | PUNCT | `, çunki` | `PunctHints` (vergul) |
| 2 | `kitobimdq` | MORPH | `kitobimd[a]` | `MorphFix` |
| 3 | `togri` | RESTORE | `t[ö][ğ]ri` | `TextRestorer` + `SkeletonIndex` |
| 4 | `3 sinf` | PUNCT | `3-sinf` | `PunctHints` (defis) |
| 5 | `bormi.` | PUNCT | `bormi?` | `PunctHints` (savol) |

Boshqa turlar: `iltmos` → `ilt[i]mos` (TYPO — `SpellLogic`), `salomqalaysan` → `salom qalaysan` (SPLIT — `SpaceSplit`), `kitob ni` →
`kitobni`, `Toşkent da` → `Toşkentda` (JOIN — yangi qoida, `UzMorph.DETACHED` + `Suffixes.wellFormed`; `400 dan` — raqam, tegilmaydi),
`Тoшкент` (lotin `o`) → `Тошкент` (MIXED — `Transliterator.fixMixed`). **Belgilanmaydi:** ismlar (`Dilnoza`, gap o'rtasida bosh harf — `SpellLogic`
qoidasi), to'g'ri qo'shimchali shakl (`Telegramdagilarga`), ingliz so'zi (`ok`, `meeting` — en yengil paketi "taniydi", D-035), eski alifbo
(`o'g'il` — o'tish davri, xato emas; uni "Aa" o'giradi), `davay`, URL/@/#/raqam/KATTA (`SpellLogic.skip`), shaxsiy ≥ 2 marta yozilgan so'z.

**Ko'rinish (takliflar qatori, IME ichida):**
1. "Aa" bosilganda matn allaqachon yangi alifboda (`CONV_SAME`) — tanlov: **[Tekşiriş] [Ўзбекча] [Eski: oʻ sh]**; "Aa" bosib turilsa —
   **[Tekşiriş] [Ўзбекча] [Yangi lotin] [Eski: oʻ sh]** (320dp da sig'ishi shart — qisqartirish sikli `CandidateView` dagi kabi).
2. Tahlil ≥ 300 ms davom etsa — maslahat `Tekşirilmoqda…`; har qanday tugma — bekor (fon oqimi `cancel`).
3. Navigatsiya qatori: **[‹ 2/5]** (20%) **[taklif — qalin, DiffMarks]** (50%) **[›]** (15%) **[✕]** (15%). Joriy xato so'z ilovaning o'zida
   **belgilanadi** (`ic.setSelection(start, end)`) — foydalanuvchi qayerdaligini ko'radi, ko'p muharrirlar o'sha joyga aylantiradi.
   O'rta — tuzatish qo'llanadi va keyingisiga o'tadi; o'rtani bosib turish — muqobillar (≤ 3, `setChoices`); `›` — o'tkazish; `‹` — oldingi;
   `✕` — tugatish. Tuzatishdan keyin darhol ⌫ — o'sha tuzatish qaytadi (asl so'z faqat xotirada).
4. Xato yo'q — `Xato topilmadi` (halol: "yo'q" emas); oxirida — `Tayyor: 4 tuzatildi, 1 ötkazildi`.
5. Har qanday boshqa tugma (harf, böşliq, ⌫ tuzatishdan keyin emas) — avval belgilash so'z oxiriga yig'iladi (`setSelection(e, e)` — **belgilangan
   so'z tasodifan o'chib ketmaydi**), sessiya tugaydi, keyin tugma odatdagidek ishlaydi.
6. TalkBack: "Xato 2 dan 5: kitobimdq. Tuzatiş: kitobimda, özgariş: a"; tugmalar "Oldingi xato", "Keyingi xato", "Yopiş".

**Sof klasslar** (Android'siz, lambda'siz):
```java
final class Proofreader {
    static final int MAX_CHARS = 10000;      // TextRestorer.MAX_CHARS bilan bir xil; uzunroq — kursor atrofidagi oyna (IME)
    static final int MAX_ISSUES = 200, MAX_FIXES = 3, WINDOW = 100;   // WINDOW — PunctHints uchun oyna (Predictor.WINDOW)
    static final int TYPO = 1, MORPH = 2, RESTORE = 3, SPLIT = 4, JOIN = 5, PUNCT = 6, MIXED = 7;
    /** Tur yoqiqmi — ProofEval natijasi bo'yicha koordinator o'chirishi mumkin (D-050 tamoyili: yolg'on chegaradan oshsa — false). */
    static final boolean[] KIND_ON = {false, true, true, true, true, true, true, true};
    static final class Issue {
        final int start, end, kind;          // matndagi [start, end)
        final String found;                  // matndagi aynan shu bo'lak (qo'llashdan oldin tekshirish uchun)
        final String[] fixes;                // eng yaxshisi birinchi, ≤ MAX_FIXES, hech biri found ga teng emas
    }
    /** Til ma'lumoti — faqat o'qiladi (AlifboIME adapteri; testda — xarita). Hech narsa o'rganilmaydi va saqlanmaydi. */
    interface Source {
        Lang lang();
        SpellLogic.Result spell(String token, boolean sentenceStart, boolean hyphen);  // SpellLogic.checkAll (D-035 yo'nalishi)
        List<String> morph(String key, int n);            // MorphFix.candidates; uz/to'liq paket bo'lmasa — bo'sh
        List<String> split(String key, int n);            // SpaceSplit.splits
        TextRestorer.Result restore(String text);         // null — tiklash yo'q (paket/indeks yo'q yoki yozuv boshqa)
        PunctHints.Hint punct(CharSequence before);       // PunctHints.find(before, lang, dict, 0)
        boolean known(String key);                        // lug'at f > 0 yoki shaxsiy ≥ 2 / yashirilgan
        boolean wellFormed(String key);                   // Suffixes.wellFormed (uz)
    }
    interface Cancel { boolean cancelled(); }
    /** Butun matn: tartiblangan, ustma-ust tushmaydigan masalalar (≤ MAX_ISSUES). cancel — har 50 tokenda; bekor — bo'sh ro'yxat. */
    static List<Issue> check(String text, Source src, Cancel cancel);
}

final class ProofSession {
    ProofSession(List<Proofreader.Issue> issues);
    int size();  int position();                    // 0..size-1; size — tugadi
    Proofreader.Issue current();                    // null — tugadi
    boolean next();  boolean prev();                // qo'llangan/o'tkazilganlar ham ko'riladi (prev)
    /** fixes[i] qo'llandi: keyingi masalalar delta ga siljiydi, ustma-ust tushganlari bekor. @return yangi [start, end] */
    int[] apply(int i);
    /** Oxirgi apply qaytariladi (⌫): siljishlar teskari. @return asl [start, end] yoki null */
    int[] undo();
    int applied();  int skipped();
}
```

**Algoritm (`Proofreader.check`).**
1. Tokenlar — `SpellLogic.tokens(text)` (URL/email butunligicha tashlanadi), gap boshi — matn boshi yoki `. ! ? … \n` dan keyin; defis — `SpellLogic` dagi
   `hyphenated` qoidasi. Bir xil token natijasi kesh (`HashMap`, faqat shu chaqiruvda).
2. **RESTORE** (uz/uzc): matnda eski alifbo harfi bo'lmasa (`Transliterator.convert(text, TO_NEW).equals(text)`) — `src.restore(text)`; har o'zgargan
   oraliq — masala (`fixes[0]` = tiklangan so'z). Bu oraliqlar boshqa turlar uchun band. (Eski alifboli matnda — o'tkaziladi: "Aa" o'zi o'giradi.)
3. Har bo'sh token uchun, birinchi topilgani: **MIXED** (`fixMixed != null`) → **TYPO** (`spell.typo`, takliflar ≤ 3) → (`spell` UNSURE, uz, ≥ 5 harf,
   `!wellFormed`) **MORPH** (`morph` bo'sh emas) → (≥ 5 harf, `!known`, `!wellFormed`) **SPLIT** (`split` bo'sh emas).
4. **JOIN** (uz): qo'shni `t1 t2` (orasida aynan bitta bo'sh joy), `t2 ∈ UzMorph.DETACHED`, `t1` faqat harflardan (raqam emas), `known(t1)`,
   `t1 + t2` — `known` yoki `wellFormed`; masala `[t1.start, t2.end)`, `fixes[0]` = `t1 + t2` (`Suggester.matchCase`). `SpellLogic` ularni OK deydi — ziddiyat yo'q.
5. **PUNCT**: har token oxiri `e` va (keyingi belgi `.` bo'lsa) `e + 1` uchun `h = src.punct(text[max(0, p − WINDOW), p))`; `text[..p)` `h.typed` bilan
   tugasa va `text[p]` harf/raqam bo'lmasa (`afterOk` bilan bir xil) — masala `[p − typed.length(), p)`, fix = `h.insert` (matnda keyin allaqachon
   bo'sh joy bo'lsa oxirgi bo'sh joy tashlanadi). `PunctHints` ning `*_ON` sozlamalari va olmosh istisnolari o'z-o'zidan ishlaydi.
6. Birlashtirish: `start` bo'yicha tartib; ustma-ust tushsa ustuvorlik MIXED > RESTORE > TYPO > MORPH > PUNCT > JOIN > SPLIT; `KIND_ON[kind] == false` —
   tashlanadi; ≤ MAX_ISSUES. Qo'pol so'z hech qachon `fixes` ga tushmaydi (mavjud filtrlar + `Blocklist` tekshiruvi oxirida).
7. Tezlik: lug'atdagi token — ikkilik qidiruv; faqat noma'lum tokenlar (~17%) `Corrector`/`MorphFix` ga boradi. Mo'ljal: 1000 so'z ≤ 300 ms p95 (JDK).

**Android ulanish (`AlifboIME`):**
- `CONVERT_CHOICES` / `CONVERT_MODES` — `Tekşiriş` birinchi (`CONV_SAME` tanlovi va bosib turish tanlovi alohida massivlar); `onChoice(0)` → `startProof()`.
- `startProof()`: `convertField` bilan **bir xil** shartlar (`convertTool` — parol/email/URL/raqam emas, `ic != null`) va o'qish (tanlov — `getSelectedText`,
  aks holda `getExtractedText`, `base = et.startOffset`); `null`/bo'sh — maslahat `Bu ilova matnni bermadi — kerakli qismni belgilab, qayta bosing`.
  > `MAX_CHARS` — kursor atrofidagi ±5000 belgi (maslahat `Faqat kursor atrofi tekşirildi`). Fon oqimi `tekşiriş`: `Proofreader.check(text, proofSource(lp), cancel)`
  → `handler.post`; maydon/generatsiya o'zgargan bo'lsa natija tashlanadi. **Tahlil tugashi bilan matn havolasi tashlanadi** — sessiyada faqat
  masalalar (`found` so'z, o'rin, takliflar) qoladi.
- `proofSource(lp)`: `spell` — `SpellLogic.checkAll(token, packs, known, mayFlag, hyphen, sentenceStart)`, `packs` = faol to'liq paket (+ lotin matnda
  uz faol bo'lsa `PackStore` yengil `en` — faqat "taniydi", D-035); `known` — shaxsiy so'zlar faqat "eslab qolish" yoqiq, inkognito emas va Keystore
  ishlasa (D-032 shartlari); `morph` — `MorphFix.candidates(key, lp.corrector, dict, lp.suffixes, n)` (`lp.lang == UZ && lp.stems != null`);
  `split` — `Predictor` dagi `SpaceSplit` modeli bilan bir xil adapter; `restore` — mavjud `restoreModel(lp)` + `TextRestorer.restore`; `punct` —
  `PunctHints.find(before, lang, dict, 0)`. uzc: TYPO o'chiq (D-032 — o'lchanmagan), RESTORE/MIXED/PUNCT ishlaydi; ru/en — TYPO/SPLIT/MIXED/PUNCT(ru).
- Ko'rsatish: `ic.setSelection(base + s, base + e)`, `expectSel` eslab qolinadi; `onUpdateSelection` da tanlov `expectSel` dan farq qilsa (foydalanuvchi
  boshqa joyga bosdi) — `endProof()`. `updateSuggestions` sessiya davomida takliflarni yozmaydi.
- Qo'llash (`onProof(APPLY)`): `beginBatchEdit`; `ic.getSelectedText(0)` (o'zimiz belgilagan oraliq — D-023 doirasida) `found` ga teng emas → sessiya
  tugaydi, `Matn özgargan — qayta tekşiriş`; teng → `commitText(fix, 1)`, `session.apply`, `lastProof = (start, fix, found)`, `endBatchEdit`, keyingi
  masala. **Hech narsa o'rganilmaydi** (`learn` chaqirilmaydi; `rememberConvert` dagi kabi zanjir uziladi: `logic.reset()`, `ownStart = -1`).
- `onKey`: sessiya ochiq → ⌫ va `lastProof != null` → `undo` (asl so'z qaytadi); boshqa tugma → `setSelection(e, e)`, `endProof()`, keyin odatiy
  ishlov. `onStartInput`/`onFinishInput`/`onWindowHidden` → `endProof()` (masalalar ro'yxati tashlanadi).
- `CandidateView`: `void setProof(String counter, String shown, int[] marks, boolean hasPrev, boolean hasNext)` (`null` — o'chadi; emoji qidiruvidan
  past, tanlovdan yuqori ustuvorlik); `Listener.onProof(int action)`: `PROOF_PREV, PROOF_APPLY, PROOF_NEXT, PROOF_CLOSE, PROOF_ALTS`; a11y tugunlari.
  Belgilar — mavjud `DiffMarks.marks(found, shown, lang)` (PUNCT/SPLIT/JOIN — belgisiz yoki qo'shilgan belgilar).

**Maxfiylik (privacy-guard tekshiradi):** yangi o'qish turi yo'q — D-023 o'qishi (faqat bosilganda, tanlov yoki butun maydon, parol/email/URL/raqam
maydonida ishlamaydi) yangi maqsadda (D-057). Farq: D-023 da asl matn "keyingi tugmagacha" turadi; bu yerda **to'liq matn tahlil tugashi bilan
tashlanadi**, sessiya davomida faqat topilgan so'zlar va o'rni (≤ 200) xotirada, sessiya har qanday tugma/maydon almashishi/klaviatura yopilishi
bilan tozalanadi. Hech narsa saqlanmaydi, log yo'q, o'rganilmaydi; shaxsiy so'zlar faqat o'qiladi (D-032 shartlari). Qo'llashdan oldingi tekshiruv —
faqat o'zimiz belgilagan oraliq (`getSelectedText`). **QAT'IY QOIDA 4 istisno matni (koordinator, foydalanuvchi tasdig'i bilan — qarang "Qaror kerak"):**
"Istisnolar: "Aa" konvertor va "Tekşiriş" — faqat foydalanuvchi bosganda belgilangan yoki butun maydon matnini o'qiydi (`getExtractedText`);
konvertorda asl matn ⌫ uchun keyingi tugmagacha, Tekşiriş'da to'liq matn tahlil tugashi bilan tashlanadi, topilgan so'zlar va o'rni sessiya
tugaguncha xotirada (D-023, D-057)."

**Testlar** (`tests/ProofreaderTest.java`, `tests/ProofSessionTest.java`; `run_tests.sh`: `PredictorTest` bog'liqliklari + `$K/Proofreader.java $K/ProofSession.java`;
`Source` — kichik xarita lug'ati, haqiqiy paket bo'lsa — integratsiya bloki):
1. Yuqoridagi 5 masalali gap → aynan 5 ta, tartib, tur, `found`, `fixes[0]`; `KIND_ON[PUNCT]=false` → 2 ta.
2. Belgilanmaydi: ismlar gap o'rtasida, `Telegramdagilarga`, `ok`, `o'g'il` (eski alifbo), URL, `@nik`, `#teg`, `400 dan`, KATTA, shaxsiy so'z, bo'sh matn, faqat tinish.
3. JOIN: `kitob ni` ✓, `Toşkent da` ✓, `400 dan` ✗, `kitob  ni` (ikki bo'sh joy) ✗, `t1` noma'lum ✗.
4. Ustma-ustlik: RESTORE va TYPO bir oraliqda → RESTORE; masalalar hech qachon ustma-ust emas; `fixes` da `found` yo'q, takrorsiz, ≤ 3; qo'pol so'z yo'q.
5. `Cancel` → bo'sh; MAX_ISSUES chegarasi; 10 000 belgidan uzun kirish — xatosiz (IME oynani beradi).
6. `ProofSession`: apply → keyingilar delta ga siljiydi (uzunroq/qisqaroq fix), ustma-ust tushgani bekor; undo → aynan asl o'rinlar; prev/next chegaralari;
   ketma-ket 3 apply + 3 undo → boshlang'ich holat bayt-bayt; applied/skipped sanog'i.
7. Matn yaxlitligi: tasodifiy 1000 matn × barcha masalalarni qo'llash simulyatsiyasi (`StringBuilder`) — har qo'llashdan keyin keyingi `found`
   yangi matndagi `[start, end)` ga aynan teng (100%).
8. Tezlik (haqiqiy uz paketi): 1000 so'zli matn o'rtacha ≤ 150 ms, p95 ≤ 300 ms.

**Oflayn baholash D-041 — xato korpusi qanday tuziladi** (`tests/ProofEval.java`; hisobot TESTING.md da, har tur alohida jadval):
- **A. Sun'iy (Leipzig uz, D-041 bo'linmasi — gap %25 == 0, kirill → yangi lotin; 3 urug' × 1000 gap; chat — `tests/data/chat_uz.txt` 200 gap).**
  Har gapga 0–3 xato, jami ~5% token. Turlar va ulushi (Typoist taksonomiyasi — slip/lapse/mistake, Shi va b. CHI 2025; o'zbekcha xato turlari —
  Acta TTPU 2023, SimRelUz): qo'shni tugma almashtirish 20%, harf tushishi 15%, qo'shaloq/ortiqcha harf 8%, o'rin almashuvi 5%, apostrofsiz/diakritikasiz
  (`ö→o`, `ğ→g`, `ş→s`, tutuqsiz) 15%, fonetik (`x↔h`, `q↔k`) 8%, qo'shimcha moslashuvi (`-lik↔-liq`, `-ga↔-ka`) 5%, yopishgan so'z (bo'sh joy olib
  tashlash) 5%, ajralgan qo'shimcha (`kitobni` → `kitob ni`) 4%, vergul olib tashlash (faqat asl gapda bog'lovchi oldida vergul bo'lsa) 6%, `N-yil/sinf`
  defisi olib tashlash 3%, `-mi?` → `-mi.` 3%, gomoglif (kirill so'zda lotin `o/a/e`, uzc) 3%. **Oltin** — asl gap. Ulushlar taxminiy (haqiqiy
  o'zbekcha xato statistikasi topilmadi) — shuning uchun umumiy raqamdan tashqari **har tur alohida** hisoblanadi.
- **B. Linguist qo'lda (`tests/data/proof_uz.tsv`, `xato<TAB>töğri` qatorlari):** 300 ta xatoli gap (yuqoridagi turlar + real hayotdagi kombinatsiyalar:
  bir gapda 2–3 xato, `oʻ/o‘/o'/o`` variantlari, x/h, ism + xato, inglizcha so'z ichida xato) va 200 ta **"qiyin to'g'ri"** gap (ismlar, joylar,
  o'zlashmalar `kompyuterlaştiriş`, sheva va so'zlashuv `kevotman`, `davay`, `ok`, inglizcha so'zlar, raqam va sana, eski alifbo, tutuqli so'zlar).
  Shaxsiy yozishmalardan **olinmaydi** — linguist o'zi yozadi. Qator xeshi bo'yicha dev 50% / test 50%; test qismi **parametrlar muzlatilgandan keyin
  bir marta** o'lchanadi (D-041 tamoyili).
- **C. Haqiqiy shovqinli matn (oltinsiz):** `tools/.cache` dagi ilova sharhlari (28k token, mavjud manba) — 1000 tasodifiy gap tekshiriladi, linguist
  tasodifiy **200 belgini** qo'lda ko'radi → haqiqiy aniqlik bahosi (har tur bo'yicha) va 100 tokenga belgilar soni. (Sharhlar lug'at manbalaridan biri —
  topish darajasi bu yerda o'lchanmaydi, faqat aniqlik.)
- **Qabul (majburiy — bajarilmagan tur `KIND_ON = false`):** toza matnda (A ning xatosiz nusxasi) yolg'on belgi jami ≤ **1.0%** token (Leipzig) va
  ≤ 1.0% (chat); har tur ≤ 0.4% (TYPO ≤ 0.6% — hozirgi SpellEval 0.57%); B "qiyin to'g'ri" — ≤ 2% token; C — haqiqiy aniqlik ≥ **70%** (200 belgi);
  A da har tur aniqligi ≥ 70% (PUNCT ≥ 88% — PunctEval chegarasi); matn yaxlitligi (test 7) 100%; `SpellEval`, `PredictEval`, `MorphFixEval` o'zgarmaydi
  (qatlamlar tegilmaydi).
- **Tiklash (realistik):** A umumiy topish ≥ **60%**; turlar bo'yicha: lug'atdagi so'z opechatkasi ≥ 80%, apostrofsiz ≥ 90% (TextRestorer 96% to'g'ri
  shakli korpusda bor so'zlarda), MorphFix R-list ≥ 65%, ajralgan qo'shimcha ≥ 70%, yopishgan so'z ≥ 50% (SpaceSplit R3 55%), vergul ≥ 45% (faqat
  ro'yxatdagi bog'lovchilar), defis ≥ 80%, savol ≥ 60%; topilganlarning `fixes[0]` = oltin ≥ **70%**, top-3 ≥ 85%. B test qismi: topish ≥ 55%,
  aniqlik ≥ 75%. Bajarilmasa — yolg'on chegarada bo'lsa yoqiq qoladi, DECISIONS'da raqam bilan (D-050 tamoyili).
- **Tezlik:** JDK 1000 so'z p95 ≤ 300 ms; qo'lda (Android 5 telefon) 1000 so'z ≤ 3 s, UI qotmaydi (fon oqimi).
- Qo'lda (TESTING.md): Telegram, Gmail, Chrome manzil qatori (ishlamasligi kerak — URL), parol maydoni ("Aa" yo'q), Telegram'da `getExtractedText` qaytaradimi
  (bermasa — belgilash bilan), TalkBack bilan navigatsiya, 320dp ekranda 4 tanlov.

**Xavflar:** ba'zi ilovalar `getExtractedText` bermaydi yoki qisqartiradi (maxsus muharrirlar) — maslahat va belgilash yo'li; ilova matnni o'zi o'zgartirsa
(havola, emoji) o'rinlar suriladi — har qo'llashdan oldin `found` tekshiruvi; yolg'on belgilardan charchash — tur bo'yicha o'chirish va B/C o'lchovlari;
uzun matnda eski telefonda sekinlik — fon oqimi, bekor qilish, oyna. **Rad etilgan variantlar:** "Hammasini tuzat" (D-013); ilova ustida qizil chiziq
(`SYSTEM_ALERT_WINDOW` / AccessibilityService); natijani saqlash; real-word (kontekstli) xatolar (uz n-gram siyrak — Wilcox-O'Hearn: aniqlash asosiy
muammo; alohida g'oya); LLM/neyron GEC (D-002); uzc TYPO (D-032 — o'lchanmagan); "Aa" ni bosganda avtomatik tekshirish (konvertor xulqi o'zgarmasin).
**Fayllar:** `Proofreader.java`, `ProofSession.java` (yangi), `TextRestorer.java` (accessor qo'shiladi), `AlifboIME.java`, `CandidateView.java`,
`tests/ProofreaderTest.java`, `tests/ProofSessionTest.java`, `tests/ProofEval.java`, `tests/data/proof_uz.tsv` (linguist), `tools/run_tests.sh`, docs.

---

#### F2 · Surib yoziş — 1-bosqich (beta): kutubxonasiz shablon dekoder (`GestureDecoder`)

**Nima qiladi.** Sozlamalar → Yoziş: **"Surib yoziş (beta)"** (standart **o'chiq**; izoh: "Barmoqni harflar ustidan suring. Hech narsa saqlanmaydi.").
Harflar sahifasida barmoq harf tugmasidan boshlab ≥ 0.8 tugma eni surilsa — surish rejimi: barmoq ortidan iz chiziladi, qo'yib yuborilganda **eng
ehtimolli so'z yoziladi** (oldingi belgi harf/raqam bo'lsa oldiga bo'sh joy), takliflar qatorida 3 ta muqobil (bosilsa so'z almashadi); darhol ⌫ —
butun surilgan so'z o'chadi.
1. uz: `salom`, `rahmat`, `qalaysiz`; `yaxşi` — `ş` tugmasi orqali **yoki** odatdagi `s→h` yo'li (ikkalasi `yaxşi`), `töğri` — `ö`/`ğ` tugmalari yoki
   `o→'`, `g→'`; en `hello`; ru `привет`; uzc `раҳмат` (o'z joylashuvida).
2. Ishlamaydi: parol, email/URL, raqam/telefon maydonlari; sym/emoji/tahrirlash sahifalari; ikkinchi barmoq tegsa (surish bekor, hech narsa yozilmaydi);
   "Kirillda yozing — lotinda chiqsin" rejimi (joylashuv va lug'at yozuvi farq qiladi).
3. O'zgarmaydi: tugma ichida qimirlash (oddiy bosish), qisqa sirpanish (yo'l < 1.5 eni yoki ≤ 2 tugma — eski "boshqa tugmaga sirpanish"), uzoq bosish
   variantlari, böşliqda kursor, ⌫ dan surish. **Sozlama o'chiq bo'lsa — xulq bayt-bayt avvalgidek.**
4. Lug'atda (VOCAB) yo'q so'z surib yozilmaydi — tegib yoziladi (2-bosqich: qo'shimchali shakllar).

**Asos:** jadval #8–#12. Tadqiqot: ikkala usulni ko'rgan foydalanuvchilar gestga o'tadi (Reyal 2015), keksalarda ham foyda (Lin 2018). Halol cheklov:
shablon dekoder shovqinli izda neyrondan zaif (Gesture2Text) — shuning uchun beta va o'chiq; afzalligi — model va ma'lumot kerak emas, har qanday
joylashuvga (11 ustunli uz, ЙЦУКЕН, Ўзбекча) darhol mos, APK +0, kutubxonasiz.

**Sof klass** (Android'siz):
```java
final class GestureDecoder {
    static final int N = 32;                       // qayta namunalash nuqtalari
    static final int VOCAB = 20000;                // eng ko'p ishlatiladigan so'zlar (blocklist va < 2 harfli — yo'q)
    static final float MIN_PATH = 1.5f;            // tugma eni birligida: bundan qisqa — surish emas
    static final float START_R = 1.0f, END_R = 1.2f, LEN_TOL = 0.45f;
    static double SIGMA_SHAPE = 0.20, SIGMA_LOC = 0.55, LM_W = 0.6;   // GestureEval dev qismida tanlanadi
    interface Lexicon {
        int size();  String word(int i);                         // ko'rinish shakli
        double logPrior(int i, String prev);                     // ln P(w | prev): bigram, yo'q — 0.4·unigram (stupid backoff)
    }
    /** TouchDecoder.setKeys bilan bir xil geometriya (piksel) — harf tugmalari markazi, o'lchami, belgisi. */
    void setKeys(float[] cx, float[] cy, float[] w, float[] h, char[] ch);
    /** Fonda: so'z → tugma yo'li; (birinchi, oxirgi tugma) chelaklari int[]; uz — ş/ç/ö/ğ li so'zga ikkinchi yo'l (s+h, c+h, o+', g+'). */
    void setLexicon(Lexicon lx, Lang lang);
    /** Iz surishmi: yo'l uzunligi ≥ MIN_PATH eni va ≥ 2 boshqa tugma ustidan o'tgan. */
    static boolean isGesture(float[] xs, float[] ys, int n, float keyW);
    /** ≤ k so'z, eng yaxshisi birinchi; tanilmasa — bo'sh. */
    List<String> decode(float[] xs, float[] ys, int n, String prev, int k);
}
```
**Algoritm (SHARK2 soddalashtirilgan).** (1) Iz o'rtacha tugma eniga bo'linadi, N ta teng oraliqli nuqtaga qayta namunalanadi. (2) Nomzodlar: iz boshidan
`START_R` ichidagi tugmalar (≤ 4) × oxiridan `END_R` ichidagilar → chelaklar birlashmasi; shablon yo'l uzunligi izdan `±LEN_TOL` ichida.
(3) Shablon — so'z harflari tugma markazlari siniq chizig'i (ketma-ket bir xil harf bitta: `katta` → k-a-t-a), N nuqta; **ish vaqtida** hisoblanadi
(oldindan 20k × 32 nuqta ≈ 5 MB saqlanmaydi). (4) Shakl masofasi: ikkalasi markaziga ko'chirilib, `max(en, bo'y)` ga masshtablanadi — nuqtalar o'rtacha
masofasi `d_s`; joylashuv masofasi — masshtabsiz o'rtacha masofa `d_l` (tugma eni birligida). (5) Ball = `−d_s²/2σs² − d_l²/2σl² + LM_W·logPrior`; top-k.
(6) Tezlik: chelakdan keyin ~300–1500 nomzod × 32 nuqta — p95 ≤ 20 ms (JDK), ≤ 100 ms (Android 5, qo'lda); xotira — chelaklar ~80 KB, so'zlar Suggester'dan.

**Android ulanish:**
- `KeyboardView`: `setGesture(boolean)`; `ACTION_MOVE` da (sozlama yoqiq, harflar sahifasi, `pressed` harf tugmasi, `!longFired`, `moreKey == null`, bitta
  barmoq) nuqtalar `float[]` ga (≤ 512); `isGesture` bo'lgach — `gestureActive`: `longPressTask` bekor, preview yashiriladi, `TouchDecoder` siljishiga
  qo'shilmaydi, `TapFilter` chetlab o'tiladi. `ACTION_UP` → `listener.onGesture(xs, ys, n)`; aks holda — odatiy `releasePress`. `POINTER_DOWN` — surish bekor.
  `onDraw`: oxirgi 48 nuqta, 3dp, `theme.accent`, qo'yib yuborilgach 200 ms da so'nadi. Mavjud `ACTION_MOVE` tarmoqlari (⌫, böşliq, variantlar) — avvalgidek, oldin.
- `Listener.onGesture(float[] xs, float[] ys, int n)` → `AlifboIME.onGesture`: shartlar (2-band), `prev` — `Predictor.context` (o'sha 100 belgi), `decode`;
  bo'sh → maslahat `Tanilmadi — tegib yozing`; aks holda katta-kichik harf (Shift/gap boshi — mavjud `display`/`matchCase`), commit, `gestureWord` (o'rin,
  so'z) keyingi tugmagacha xotirada; muqobillar `setSuggestions` ga (`pickGesture` — `pickSwap` kabi almashtirish).
- `onKey(⌫)`: `gestureWord` bor va kursor uning oxirida → butun so'z (va avto bo'sh joy) o'chadi.
- O'rganish: surilgan so'z — lug'at so'zi; keyingi so'z chegarasida `onPick` qoidasi bilan o'rganiladi (`learnField`, `canLearn`, `!neverLearn`, inkognito — yo'q);
  ⌫ bilan o'chirilgani — o'rganilmaydi.
- Lug'at: `LanguagePack` yuklangach va sozlama yoqiq bo'lsa fon oqimida `Suggester.topByFreq(VOCAB)` (yangi, faqat qo'shish) + `Blocklist` filtri → `setLexicon`
  (~20–40 ms); `logPrior` — `NgramModel.count/total`, `Suggester.freq`.
- `Settings.GESTURE` (ha/yo'q, `false`), `SetupActivity` "Yoziş" guruhida almashtirgich.

**Maxfiylik:** iz nuqtalari faqat xotirada, qo'yib yuborilganda tashlanadi; yangi o'qish yo'q (o'sha `Predictor.WINDOW`); saqlash yo'q; parol/texnik
maydonda o'chiq; ruxsat yo'q. Qo'pol so'z hech qachon chiqmaydi (VOCAB'da yo'q). FUTO korpusi faqat `tests/` da, APK'ga kirmaydi.

**Testlar** (`tests/GestureDecoderTest.java`; `run_tests.sh`: `CORE` + `$K/Layouts.java $K/Lang.java $K/GestureDecoder.java`; geometriya — `LayoutSwap.grid()`
uslubida `Layouts` qatorlaridan):
1. Ideal iz (tugma markazlari) — 200 ta tez-tez so'zda top-1 = so'z (uz, ru, en, uzc); `katta`/`kata` — bir xil iz, LM tanlaydi.
2. uz: `s→h` yo'li va `ş` tugmasi yo'li — ikkalasi `yaxşi`; `o→'→…` yo'li — `töğri`.
3. `isGesture`: tegish titrashi (≤ 0.4 eni) — false; qo'shni tugmaga sirpanish (1 tugma) — false; 3 tugmali iz — true.
4. Klaviaturadan tashqari iz — bo'sh; bitta nuqta — bo'sh; blocklist so'zi hech qachon; natija deterministik.
5. Tezlik: 1000 tasodifiy iz o'rtacha < 10 ms, maksimum < 50 ms (JDK, haqiqiy uz paketi bo'lsa).

**Oflayn baholash** (`tests/GestureEval.java`):
- **Sintetik** (Leipzig D-041 bo'linmasi, faqat VOCAB ichidagi so'zlar; VOCAB tashqarisi ulushi alohida — agglyutinativ tilda katta bo'lishi kutiladi):
  iz = tugma markazlari + har harfga Gauss siljish σ ∈ {0.25, 0.40} eni, burchak silliqlash (siljuvchi o'rtacha), boshi/oxiri ±0.2 eni, 60–120 Hz;
  LM bilan va LM'siz, so'z uzunligi bo'yicha. Dev/test — urug' bo'yicha.
- **Haqiqiy (en):** FUTO Swipe MIT korpusi ([arXiv 2606.25247](https://arxiv.org/abs/2606.25247)) — 10 000 tasodifiy swipe, koordinatalar bizning en joylashuvi
  geometriyasiga moslanadi; **yuklab olish — foydalanuvchi ruxsati bilan** (litsenziya va format sahifada tasdiqlansin, arxiv alohida bo'sh papkaga,
  `sha256sum` — `tools/.cache/SOURCES.sha256`).
- **Tegish regressiyasi:** `TouchEval`/`TapEval` tegish generatori (σ 0.40, sirpanish ≤ 0.5 eni, ikki barmoq) — `isGesture` true bo'lgan bosishlar.
- **Qabul (majburiy):** tegish regressiyasi ≤ **0.1%**; sozlama o'chiq — `KeyboardView` xulqi o'zgarmaydi (kod yo'li bilan ta'minlanadi + qo'lda); blocklist so'zi 0;
  `decode` p95 ≤ 20 ms (JDK).
- **Tiklash (realistik):** sintetik σ 0.25 — top-1 ≥ **85%**, top-3 ≥ 95%; σ 0.40 — top-1 ≥ 70%, top-3 ≥ 85% (VOCAB ichida, LM bilan); LM hissasi ≥ +3 pp;
  haqiqiy en — top-1 ≥ **60%**, top-3 ≥ 80%. Bajarilmasa ham beta qoladi — raqamlar DECISIONS/CHANGELOG'da halol; uz top-1 en dan past bo'lishi
  kutiladi (uzun so'zlar, VOCAB tashqarisi) — 2-bosqich uchun dalil.
- Qo'lda (TESTING.md): 5 kishi × 50 so'z (uz yangi alifbo, `ş` tugmasi va `s→h`), top-1 ≥ 70%; Android 5 telefonda kechikish ≤ 100 ms; bir qo'l rejimi va
  S–XL o'lchamlarda; TalkBack yoqiq bo'lsa surish o'chiq (TalkBack o'z ishorasini ishlatadi).

**Xavflar:** tegish bilan to'qnashuv (eng katta) — standart o'chiq, `MIN_PATH`, regressiya mezoni; VOCAB tashqarisidagi qo'shimchali shakllar
(`kitoblarimizda`) — tegib yoziladi, OOV ulushi o'lchanadi; eski telefonda kam nuqta (n < 8 — surish emas); patent — asosiysi muddati o'tgan, qolganlari
tekshirilmagan (Play'dan oldin). **Rad etilgan variantlar:** neyron dekoder (FUTO, Gesture2Text, LLM) — D-002, o'zbek ma'lumoti yo'q; HeliBoard yopiq
kutubxonasi; shablonlarni oldindan hisoblab saqlash (~5 MB xotira); davomiy oldindan ko'rish va ikki tilli shablonlar (2-bosqich); foydalanuvchilardan
swipe ma'lumoti yig'ish (D-001).
**Fayllar:** `GestureDecoder.java` (yangi), `KeyboardView.java`, `AlifboIME.java` (`onGesture`, `pickGesture`, ⌫, `onStartInputView`), `Suggester.java`
(`topByFreq`), `Settings.java`, `SetupActivity.java`, `tests/GestureDecoderTest.java`, `tests/GestureEval.java`, `tools/run_tests.sh`, docs (UI-SPEC iz, TESTING).

---

#### F3 · Aqlli tuzatish tartibi va verguldan keyingi bashorat (`ErrorModel` + `Predictor.context`)

**Nima qiladi.**
- **(a) O'zbekcha xato modeli.** `Corrector` 1-tahrir nomzodlariga hozir faqat qo'shni tugma bonusi (+0.7, D-014) beriladi. `ErrorModel` odamlar
  **tushunib** adashadigan juftlarga bonus beradi (noisy channel kanal modelining sodda, qo'lda tuzilgan shakli): uz — `q↔k`, `i↔e` (o'zlashmalar),
  `o↔u`, qo'shaloq harf tushishi/qo'shilishi (`kata` → `katta`, `tayor` → `tayyor`), `ng↔n`; ru — urg'usiz `е↔и`, `а↔о`, qo'shaloq undosh
  (`класный` → `классный`), `ь` tushishi (`тся/ться`); en — qo'shaloq harf (`occured` → `occurred`), unlilar `a/e/i`. Faqat **tartib** o'zgaradi:
  tuzatish qachon chiqishi (lug'atda yo'q, davomi yo'q — D-015) o'zgarmaydi. Juftlar ro'yxati — linguist tasdiqlaydi (x/h, ö/o kabi skelet juftlari
  `SkeletonIndex`/`restorations` da allaqachon bor — takrorlanmaydi).
- **(b) Verguldan keyin.** `Assalomu alaykum, ` → hozir gap boshi ro'yxati [men, bu, siz]; endi `alaykum` ning bigram davomlari birinchi
  ([yaxşimisiz, qalaysiz, …] — T4 generatori bu bigramlarni allaqachon sanaydi), keyin gap boshi; `Rahmat, ` → [hammasi, …]; uzc/ru/en ham.
  Trigram vergul orqali ishlatilmaydi.

**Sof klass** (Android'siz):
```java
final class ErrorModel {
    static boolean ON = true;                            // ErrorEval natijasiga qarab
    /** Almashtirish: nomzoddagi a o'rniga b yozilgan. Bonus ln birlikda (0 — oddiy), qo'shni tugma bonusi bilan max olinadi. */
    static double sub(Lang lang, char a, char b);
    /** key da nomzodning pos dagi harfi tushib qolgan (qo'shaloq harf: cand[pos] == cand[pos ± 1] — DOUBLE). */
    static double del(Lang lang, String cand, int pos);
    /** key da ortiqcha harf pos da (qo'shaloqlash, ru ь). */
    static double ins(Lang lang, String key, int pos);
}
```
Konstantalar (`SUB_PHON`, `DOUBLE`, `RU_VOWEL`…, ≤ 6 ta) — `ErrorEval` dev qismida tanlanadi, qo'shni tugma bonusidan (0.7) oshmaydi (opechatka
ustunligi saqlanadi). `Corrector`: nomzod yaratiladigan joylarda `consider(word, Math.max(adjBonus, ErrorModel.x(...)), …)` — yagona o'zgarish nuqtasi;
`ErrorModel.ON = false` → natija bayt-bayt avvalgidek. `MorphFix` o'z bonuslari bilan qoladi (tegilmaydi).

**Android ulanish:** yo'q — `Corrector` va `Predictor` ichida. `Predictor.context`: vergul (faqat `,`) dan keyin `prev1 = null` o'rniga `commaPrev` =
verguldan oldingi so'z (alohida maydon — boshqa qoidalar `prev1 == null` ga tayanadi, ular o'zgarmaydi); `predict`: prefiks bo'sh/bor, kontekst topilmasa —
avval `commaPrev` bigram davomlari (shaxsiy bigram ≥ 2 marta, keyin umumiy), keyin `<s>` ro'yxati.

**Maxfiylik:** yangi o'qish/saqlash yo'q (o'sha `Predictor.WINDOW`).

**Testlar** (`tests/ErrorModelTest.java`; `run_tests.sh`: `PredictorTest` qatori + `$K/ErrorModel.java`; `PredictorTest` ga vergul bloki):
1. Jadval: `sub(UZ, 'q', 'k') > 0`, `sub(UZ, 'a', 'b') == 0`, `del(UZ, "katta", 2) > 0`, ru `sub('е','и') > 0`; hech biri > 0.7.
2. `Corrector` kichik lug'at: `kata` → `katta` birinchi (teng chastotada); `ON=false` → nomzodlar va tartib eski bilan bayt-bayt bir xil.
3. Strukturaviy yolg'on: lug'atdagi so'zga `corrections()` bo'sh (ON true/false — bir xil); nomzodlar **to'plami** o'zgarmaydi, faqat tartib.
4. Vergul: `Assalomu alaykum, ` → bigram davomlari (`alaykum` konteksti bo'lsa) birinchi; konteksti yo'q so'zdan keyin — `<s>` (avvalgidek); vergulsiz gap —
   natija o'zgarmaydi; `1, 2` (raqam) — `<s>`; uzc/ru/en.

**Oflayn baholash** (`tests/ErrorEval.java` — `RecorrectEval` generatorlari + yangi "mistake" generatori; `PredictEval` ga "verguldan keyin" alohida hisobot; D-041, 3 × 2000):
- **Qabul (majburiy):** toza so'zda yolg'on tuzatish **o'zgarmaydi** (test 3 — tuzilishi bo'yicha); slip (qo'shni tugma) top-1 −0.3 pp dan ko'p tushmasin;
  `SpellEval` yolg'on chiziq o'zgarmaydi (belgilash sharti tegilmaydi — faqat takliflar tartibi); `MorphFixEval`, `RestoreEval` o'zgarmaydi; `PredictEval`
  Leipzig (barcha pozitsiyalar) −0.1 pp dan ko'p tushmasin.
- **Tiklash (realistik):** "mistake" (yuqoridagi juftlar) top-1 uz +5 pp, ru/en +3 pp; F1 ning B ro'yxatidagi TYPO qatorlari (mustaqil, dev/test) top-1 +3 pp,
  avval top-1 to'g'ri bo'lganlarning ≤ 1% i buziladi; verguldan keyingi pozitsiyalar keyingi so'z top-3 chat +3 pp (uz, uzc), Leipzig o'zgarmaydi.
- APK +0 (kod ≤ 3 KB).

**Xavflar:** katta bonus chastotali to'g'ri nomzodni pastga tushiradi (dev qismida sozlash, 0.7 chegarasi); ru `е/ё` — `norm` bilan; vergul — sanoq (`1, 2, 3`)
va manzil (`Toşkent, Çilonzor`) — bigram yo'q bo'lsa avvalgidek. **Rad etilgan variantlar:** korpusdan o'rganilgan Brill–Moore jadvali (o'zbekcha xato
korpusi yo'q); 2-tahrir (D-014); fonetik kod (Soundex — o'zbek uchun yo'q); vergul orqali trigram (siyrak, T4 o'lchovi bigram bilan qilingan).
**Fayllar:** `ErrorModel.java` (yangi), `Corrector.java`, `Predictor.java`, `tests/ErrorModelTest.java`, `tests/ErrorEval.java`, `tests/PredictorTest.java` (blok),
`tools/run_tests.sh`, docs (TESTING).

---

**Birlashtirish tartibi:** **F3 → F1 → F2.** F3 eng kichik va `AlifboIME` ga tegmaydi — birinchi; F1 va F2 o'lchovlari F3 bilan bir xil asosda (F1 `ProofEval`
F3 birlashgandan keyin qayta yuritiladi). F1 va F2 parallel yoziladi; `AlifboIME.onKey` boshida ikkalasi guard qo'shadi — tartib: Tekşiriş sessiyasi
(⌫ — tuzatishni qaytarish / boshqa tugma — sessiyani yopish) → surilgan so'z (⌫) → odatiy; koordinator F1 → F2 tartibida birlashtiradi. F1 `CandidateView`,
F2 `KeyboardView` — to'qnashuv yo'q. Koordinator: versiya **2.0.0**, `versionCode` = joriy + 1 (`app/build.gradle.kts` va `build-apk.sh` birga),
DECISIONS — keyingi bo'sh raqamlar (D-058…: Tekşiriş + QAT'IY QOIDA 4 istisno matni; surib yoziş — top-1 yoziladi, beta, o'chiq; xato modeli va vergul),
CLAUDE.md xaritasiga 4 qator (`Proofreader`, `ProofSession`, `GestureDecoder`, `ErrorModel`) va `CandidateView`/`KeyboardView` tavsiflari, CHANGELOG "2.0.0".
Har biridan keyin `tester` + `privacy-guard`; F1 va F3 — `linguist` ham (`proof_uz.tsv`, xato juftlari, C bo'limidagi 200 belgi).

**Foydalanuvchi qarori kerak (2.0):**
1. **QAT'IY QOIDA 4 istisno matni** (F1 "Maxfiylik" dagi taklif): Tekşiriş'da topilgan so'zlar va o'rni sessiya tugaguncha xotirada turadi (D-023 dagi
   "keyingi tugmagacha" dan uzunroq; to'liq matn esa tahlil tugashi bilan tashlanadi). D-057 ruxsati doirasida, lekin matn aniq tasdiqlansin.
2. **Surib yozishda eng ehtimolli so'z darhol yoziladi** (Gboard kabi) — bu tuzatish emas, kiritishni ochish (D-040 ehtimoliy tegish bilan bir xil tamoyil),
   shuning uchun D-013 ga zid emas deb hisoblaymiz; standart **o'chiq (beta)** — yoki yoqiq?
3. **FUTO Swipe MIT korpusini** faqat `tests/` da baholash uchun yuklab olish (APK'ga kirmaydi) — ruxsat.
4. "Tekşiriş" joyi: "Aa" tanlovida (tavsiya — asboblar paneli 320dp da to'la) yoki asboblar panelida alohida ✓ belgisi.
Avvalgilar (qaror kutilmoqda): ovoz (D-043), matn kengaytgich, tegish siljishini shifrlab saqlash.

**Keyingi navbat (2.0.x / 2.1):** Tekşiriş sozlash ekranida, imlo xizmatiga MorphFix (F1 MORPH aniqligi ≥ 80% bo'lsa), surib yoziş 2-bosqich (davomiy
ko'rinish, qo'shimchali shakllar, shaxsiy moslash), sen → siz (Tekşiriş navigatsiyasi bilan), takliflar shrifti KeySize bilan, maktab rejimi, tegish nuqtalari
bilan tuzatish, rasmiy imlo qoidalari (~2026-12, VM dasturi) chiqqach PunctHints/tutuq moslash; real-word xatolar — chat korpusi (T13) kengaygach.
