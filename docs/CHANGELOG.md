# O'zgarishlar tarixi

Bog'liq: [[DECISIONS]] · [[ROADMAP]] · [[TESTING]]

Format: eng yangisi tepada. Har vazifa oxirida "Chiqarilmagan" bo'limiga yozing; versiya chiqqanda unga nom bering
(`app/build.gradle.kts` va `build-apk.sh` dagi versiya bilan bir xil).

## Chiqarilmagan

## 2.0.2 — 2026-12-17 (versionCode 22)
### Tuzatildi
- **Klaviatura chiqmasdi (jismoniy klaviatura "bor" deb hisoblangan qurilmalarda):** Bluetooth/USB klaviatura ulangan,
  ba'zi planshet/telefonlar va emulyatorda tizim sozlamasi "Jismoniy klaviatura bilan ko'rsatish" o'chiq bo'lsa, ekran
  klaviaturasi umuman ko'rinmasdi (Gboard esa chiqardi). Endi `onEvaluateInputViewShown` doim `true` (D-063).
### Qo'shildi
- **Play Market materiallari:** `play/LISTING.md` (uz/ru/en nom, qisqa va to'liq tavsif, Data safety / kontent reytingi
  javoblari, skrinshot sahnalari), `play/icon-512.png`, `play/feature-1024x500.png` — `java tools/PlayGraphics.java play` (faqat JDK).

## 2.0.1 — 2026-12-17 (versionCode 21)
Play Market'ga birinchi yuklash uchun (D-061).
**Ilova ID `uz.yangialifbo.ime`** (D-062; avvalgi `uz.yangialifbo.keyboard` Play'da band) — eski o'rnatmalar bilan alohida ilova.
### Qo'shildi
- **Play Market tayyorgarligi:** `LICENSE` (GPL-3.0), `PRIVACY.md` (uz/ru/en), Gradle release imzosi upload kaliti bilan
  (`keystore/`, gitga kirmaydi), `isShrinkResources`; AAB — `gradle bundleRelease`. `android.useAndroidX=false` olib tashlandi.
  AGP 9 ning Kotlin izi (kotlin-stdlib bog'liqlik yozuvi, `kotlin/*.kotlin_builtins`) APK/AAB'dan chiqarildi — Play'da tashqi
  kutubxona ko'rinmaydi.
### Tuzatildi
- **Taklifni yashirish o'rganilmaydigan maydonda diskka yozilardi:** ism/manzil maydonida yoki "eslab qolish" o'chiq
  bo'lsa ham yashirilgan so'z shaxsiy faylga tushardi (faqat inkognito tekshirilardi). Endi `onHide` — `canLearn()` (privacy-guard).
### O'zgardi
- **Pastki qator (D-060):** nuqta bo'sh joyning o'ngiga, tutuq `'` (ru/uzc — `ъ`) vergul yoniga o'tdi: `?123 , ' [böşliq] . ş ⏎` —
  odatiy klaviaturalardagidek.
### Tuzatildi
- **Pastki qator navigatsiya paneli ostida qolardi (Android 15+):** to'liq ekranli ilovalarda (video, o'yin, brauzer) panel
  yashirin bo'lgani uchun klaviatura uning joyini qoldirmasdi, klaviatura ochilganda esa panel chiqib, böşliq, vergul va nuqtani
  yopardi. Endi panel joyi u yashirin paytda ham qoldiriladi (tizim IME oynasi uchun xuddi shunday hisoblaydi —
  `getInsetsIgnoringVisibility`), gorizontal holatda yondagi panel va ekran kesigi uchun ham; har maydon ochilganda qayta hisoblanadi.
  Bosilgan harf ko'rinishi va variantlar oynasi yon chetdan joy qoldirilganda ham tugma ustida chiqadi (`KeyboardView.offX/offY`).

## 2.0.0 — 2026-10-28 (versionCode 20)
Foydalanuvchi tasdiqlagan "Aa" → Tekşiriş (D-057, D-058), surib yoziş beta, xato modeli. `tester`, `privacy-guard`, `linguist`
tekshirdi, topilmalar asl sababi bilan tuzatildi (D-059).
### Qo'shildi
- **Surib yoziş — 1-bosqich, beta (2.0 F2, `GestureDecoder`; standart o'chiq — D-058):** Sozlamalar → Yozish → "Surib yoziş (beta)".
  Barmoq harflar ustidan surilsa — iz chiziladi, qo'yib yuborilganda eng ehtimolli so'z yoziladi, takliflar qatorida ≤ 3 muqobil
  (bosilsa almashadi), darhol ⌫ — butun so'z o'chadi. Kutubxonasiz SHARK2 uslubidagi shablon dekoder (Kristensson & Zhai 2004):
  shakl + joylashuv + boshi/oxiri kanali + bigram (stupid backoff); shablonlar ish vaqtida, (birinchi, oxirgi harf) chelaklari, 20 000
  so'zlik lug'at (qo'pol so'zlar — hech qachon); APK +0, model yo'q, har joylashuvga mos (11 ustunli uz, ЙЦУКЕН, Ўзбекча). O'zbek
  lotinda ş ç ö ğ li so'zga ikki yo'l: yangi tugma **yoki** odatdagi `s→h`, `c→h`, `o→'`, `g→'`. Oddiy tegish, qo'shni tugmaga sirpanish,
  uzoq bosish, böşliqda kursor (14/9 dp — o'zgarmagan), ⌫ dan surish — avvalgidek; sozlama o'chiq bo'lsa xulq o'zgarmaydi.
  Parol/email/URL/raqam maydonlarida, "Kirillda yozing — lotinda chiqsin" rejimida va TalkBack yoqiq bo'lsa — o'chiq. Iz nuqtalari
  faqat xotirada (qo'yib yuborilgach nolga), yangi o'qish yo'q (o'sha `Predictor.WINDOW`); surilgan so'z keyingi so'z chegarasida
  odatdagi qoida bilan o'rganiladi (⌫ bilan o'chirilgani — yo'q). Oflayn (`tests/GestureEval.java`, test qismi): sintetik σ 0.25
  top-1 uz 94.7 / uzc 96.4 / ru 97.5 / en 94.4% (eski yo'l uz 96.3%), σ 0.40 — 82–87%; **haqiqiy inglizcha izlar** (FUTO Swipe, MIT,
  10 000 iz) top-1 83.8% / top-3 91.1% (VOCAB ichida; barcha izlar — 66.7%); tegish surish deb tushunilishi 0 / 200 000; decode p95
  < 1 ms (JDK). Cheklov (beta): lug'atda yo'q qo'shimchali shakllar surib yozilmaydi (uz 8+ harfli so'zlarning 56% i) — 2-bosqich.
  Testlar: `tests/GestureDecoderTest.java` (49), `Suggester.topByFreq`/`wordAt` (faqat qo'shish).
- **★ "Aa" → Tekşiriş (2.0 F1, `Proofreader` + `ProofSession`, D-057/D-058):** butun maydon (yoki belgilangan bo'lak) matni oflayn imlo va
  tinish bo'yicha tekshiriladi — Telegram/portal/SMS da, yuborishdan oldin. "Aa" tanlovining birinchi bandi: matn allaqachon yangi alifboda —
  **[Tekşiriş] [Ўзбекча] [Eski: oʻ sh]**, "Aa" bosib turilsa — **[Tekşiriş] [Ўзбекча] [Yangi lotin] [Eski: oʻ sh]**. Topilgan xatolar
  takliflar qatorida birma-bir: **[‹ 2/5] [kitobimd·a·] [›] [✕]**, joriy xato so'z ilovaning o'zida belgilanadi (`setSelection`); o'rtani
  bosish — tuzatish va keyingisi, bosib turish — muqobillar, darhol ⌫ — oxirgi tuzatish qaytadi, boshqa tugma — belgilash so'z oxiriga
  yig'iladi va sessiya tugaydi. Tuzatish faqat bosilganda (D-013, "hammasini tuzat" yo'q); qo'llashdan oldin belgilangan bo'lak `found` bilan
  solishtiriladi (ilova matnni o'zgartirgan bo'lsa — "Matn özgargan — qayta tekşiriş"). Yangi til ma'lumoti yo'q — mavjud qatlamlar bitta
  tekshiruvga yig'ildi: aralash yozuv (`fixMixed`), apostrofsiz tiklash (`TextRestorer`, butun matn Viterbi), opechatka (`SpellLogic` +
  `ErrorModel`), morfologik (`MorphFix`, tayyor matnda faqat so'z oxiridagi tahrir), tushib qolgan bo'sh joy (`SpaceSplit`), tinish
  (`PunctHints`: vergul, `3-sinf`, `bormi?`) va **yangi qoida — ajralib qolgan qo'shimcha** (`kitob ni` → `kitobni`, `Toşkent da` →
  `Toşkentda`; `400 dan`, `BMT ning` — tegilmaydi). Tillar: Özbekça — hammasi; Ўзбекча — tiklash, aralash yozuv, tinish; Русский/English —
  opechatka, bo'linish, aralash yozuv, tinish (ru). Oflayn (`tests/ProofEval.java` A, Leipzig D-041 3 × 1000 gap, ~5% sun'iy xato, 13 tur):
  toza matnda yolg'on belgi **0.88%** token (mezon ≤ 1.0% ✔; tur bo'yicha TYPO 0.43, RESTORE 0.31, MORPH 0.06, SPLIT 0.06, PUNCT 0.01%),
  topish **61.3%** (≥ 60 ✔), birinchi taklif to'g'ri **89.6%** (≥ 70 ✔), top-3 94.0%; chat 200 gap: topish 85.4%, yolg'on 7 belgi — yettalasi
  ham rasmiy imlo bo'yicha haqiqiy xato (`qöngiroq` → `qönğiroq`). Tezlik (JDK, qizigan): 1000 so'z chat ~17–40 ms, Leipzig ~35 ms.
  **Maxfiylik:** o'qish faqat D-023 doirasida (bosilganda, parol/email/URL/raqam maydonida yo'q); to'liq matn tahlil tugashi bilan
  tashlanadi, sessiyada faqat topilgan bo'laklar, o'rni va takliflar (≤ 200) — ✕, maydon almashishi, klaviatura yopilishida tozalanadi;
  diskka/log'ga hech narsa, hech narsa o'rganilmaydi, shaxsiy so'zlar faqat o'qiladi (D-032 shartlari). Testlar: `tests/ProofreaderTest.java`,
  `tests/ProofSessionTest.java` (1000 tasodifiy matn × barcha tuzatishlar — found 100% mos, undo → asl matn bayt-bayt); B/C korpuslari
  uchun shablon `tests/data/proof_uz.tsv` (linguist to'ldiradi). `TextRestorer.model(...)` — "Aa" va Tekşiriş uchun bitta adapter.
- **Aqlli tuzatish tartibi (2.0 F3, `ErrorModel`):** tuzatish nomzodlari endi odamlar tushunib adashadigan juftlarni ham hisobga oladi
  (noisy channel kanal modelining sodda, qo'lda tuzilgan shakli — Kernighan va b. 1990, Brill & Moore 2000): Özbekça/Ўзбекча
  q↔k, i↔e, o↔u, qo'shaloq harf (`xudi` → `xuddi`, `tallab` → `talab`), ng↔n; Русский urg'usiz е↔и, а↔о, qo'shaloq undosh, ь;
  English qo'shaloq harf, a/e/i. Bonus qo'shni tugma bonusidan (0.7) oshmaydi, faqat **tartib** o'zgaradi: tuzatish qachon chiqishi
  (D-015) va lug'atdagi so'z tuzatilmasligi — o'zgarmagan; `ErrorModel.ON = false` — natija bayt-bayt avvalgidek; MorphFix o'z
  bonuslari bilan. Oflayn (`tests/ErrorEval.java`, D-041 dev/test, test 3 × 2000): "tushunib qilingan xato" top-1 uz 85.2 → 87.1%,
  uzc 88.7 → 90.5%, ru 88.7 → 91.8%, en 87.2 → 89.9% (mezon uz +5 / ru, en +3 pp — faqat ru bajarildi: top-3 chegarasi va 0.7
  cheklovi, TESTING.md); qo'shni tugma opechatkasi top-1 −0.0…−0.2 pp, avval to'g'ri bo'lganlarning ≤ 0.10% i buzildi.
- **Verguldan keyingi bashorat (2.0 F3, `Predictor.Context.commaPrev`):** `Assalomu alaykum, ` → [yaxşimisiz, qalaysiz, işlaringiz]
  (avval gap boshi ro'yxati [men, bu, siz]), `Rahmat, ` → [sizga, yaxşiman, hammasi]: verguldan oldingi so'zning shaxsiy (≥ 2 marta),
  keyin umumiy bigram davomlari, keyin gap boshi ro'yxati (trigram vergul orqali — yo'q; sanoq `1, 2, ` va bigrami yo'q so'z —
  avvalgidek). Faqat Özbekça va Ўзбекча; Русский/English — o'zgarmagan (ularning n-gramida bo'lak boshi kuchliroq). Verguldan keyin
  1 harfdan to'ldirish chat uz 26 → 30%, uzc 24 → 30%; Leipzig uzc keyingi so'z 2.8 → 3.2%; butun to'plam o'lchovlari o'zgarmadi.
  Yangi o'qish/saqlash yo'q (o'sha `Predictor.WINDOW`). Testlar: `tests/ErrorModelTest.java` (46), `PredictorTest` vergul bloki,
  `tests/data/chat_uz_comma.txt` / `chat_uzc_comma.txt` (o'lchov uchun, 50 vergul).
### O'zgardi
- **Tekşirişda morfologik tuzatish (MORPH) o'chiq** — linguist B/C bahosi: aniqlik past, to'g'ri bo'linishni to'sadi (D-059).

## 1.9.0 — 2026-10-27 (versionCode 19)
Strategik tadqiqot (`product-ideas`) asosida: til zakovati, qulaylik, o'quvchilar uchun. `tester`, `privacy-guard` tekshirdi,
topilmalar asl sababi bilan tuzatildi va qayta tekshirildi (D-054…D-056).
### Qo'shildi
- **Morfologik tuzatish (1.9.0 F1, `MorphFix`):** lug'atda yo'q, lekin o'zak + qo'shimchalar zanjiridan iborat so'zdagi opechatka endi
  tuzatiladi — `kitobimdq` → `kitobimda`, `kitoblarimgs` → `kitoblarimga`, `kitpbimda` → `kitobimda`, `Özbekistonninv` → `Özbekistonning`
  (faqat Özbekça, faqat taklif, lug'at tuzatishlaridan va bo'linish taklifidan keyingi bo'sh o'rinlarga, ≤ 2 ta). Noisy-channel
  (Sirts 2012): `Corrector` ning 1-tahrir nomzodlari, qabul — `UzMorph` qoidalari bilan f ≥ 20 o'zak + `uz_suffixes.txt` dagi zanjir,
  ball — o'zak va zanjir chastotasi + qo'shni tugma / k↔q, g↔ğ, h↔x. Tegilmaydi: to'g'ri shakl, yozilayotgan so'z (lug'atda davomi
  yoki qo'shimcha bilan tugallanishi bor), KATTA, gap o'rtasidagi ism (o'zagi lug'atda atoqli ot bo'lmasa). Oflayn (`tests/MorphFixEval.java`,
  D-041, 3 × 2000 gap): lug'atdagi o'zakli shakllar (R-list) top-3 2.2 → **73.5%**, barcha lug'atda yo'q so'zlar 0.9 → 16.5% (mezon 55% —
  ma'lumot chegarasi: ularning faqat 55% i to'g'ri shakl), o'rtadagi tuzatish aniqligi 81%, yolg'on **0.195%** (+≤ 0.3 pp ✔), chat 0.16%;
  RecorrectEval uz opechatka top-3 +2.3…+2.9 pp; PredictEval, SpellEval, SpaceEval, SuffixEval M2/M4/M5 — o'zgarmadi (M7 7.1 → 7.3%).
  Tezlik: o'rtacha 0.3 ms; shu bilan `Suggester.find` tezlashdi (yo'q so'z uchun oraliq aylanmaydi), `LanguagePack.stems` (f ≥ 20 nusxa,
  ~80 KB), `Corrector.candidates(…, from, to)`, `UzMorph.stem/stemAt`, `Suffixes.count`. Yangi ruxsat/o'qish/saqlash/assets yo'q.
  Test: `tests/MorphFixTest.java` (49).
- **Oson yoziş — keksalar va qo'li titraydiganlar uchun (1.9.0 F2, `TapFilter`):** Sozlamalar → Körinişi: "Uzoq bosiş — Avto"
  (tizim "Touch & hold delay" ga bo'ysunadi: ≤ 500 ms — 350 ms o'zgarmaydi, Long — ~1 s, ≤ 1,5 s; yoki 0,35 / 0,6 / 0,9 s; ⌫ takrori
  uzoq bosishdan keyin, ≥ 0,6 s da 100 ms), "Tugma ovozi" (`AudioManager.playSoundEffect` — **ruxsatsiz**, ovozsiz/tebranish rejimida
  jim), "Yuqori kontrast" mavzusi (qora fon, oq harflar, sariq Enter, tugma chegarasi: matn ≥ 7:1, chegara/urg'u ≥ 3:1 — `ThemeTest`
  WCAG formulasi bilan), "Keksalar uçun" tugmasi (Juda katta + Yuqori kontrast + 0,6 s + filtr + ovoz + tebraniş). **Takroriy tegişni
  e'tiborsiz qoldiriş:** aynan shu harf < 150 ms oldin qo'yib yuborilgan va harf modeli bo'yicha takrori kam ehtimolli
  (`P < 0.05`) bo'lsa — bosish tashlanadi (tebranish/ovoz/harf yo'q, o'rganilmaydi); `katta`, `Alloh`, `Muhammad` o'tadi; parol va
  texnik maydonda o'chiq. Oflayn (`tests/TapEval.java`, Leipzig D-041, 3 urug' × 3000 gap): sakrashlar uz 95.6% / uzc 94.5%
  tashlanadi, keksa profilda qo'shaloq harf yo'qolishi **0%** (0/7684, 0/7659); tez profilda ≤ 1% hech bir `P_MIN` da bajarilmadi
  (0.001 da ham 3.8–4.1%) — spetsifikatsiya bo'yicha filtr faqat "Keksalar uçun" bilan yoqiladi (almashtirgich faqat öçiriş uçun
  ko'rinadi). Faqat oxirgi harf va vaqt xotirada; yangi sozlamalar `long_press` (son), `tap_filter`, `key_sound` (ha/yo'q) — matn
  emas. Yangi ruxsat/o'qish/saqlash/assets yo'q (`aapt dump permissions` — 0). Testlar: `tests/TapFilterTest.java` (76),
  `tests/ThemeTest.java` (66).
- **Özgarişni körsatuvçi takliflar (1.9.0 F3, `DiffMarks`):** taklif yozilgan so'zdan harf bilan farq qilsa, o'zgargan yoki qo'shilgan
  harflar belgi rangida va ostida 2dp chiziq bilan chiziladi (faqat rang emas — WCAG 1.4.1): `togri` → t**ö****ğ**ri, `to'g'ri` →
  t**ö****ğ**ri (`o'` → `ö` — bitta almashtirish), `xayot` → **h**ayot, `kitobimdq` → kitobimd**a**, `rahmt` → rahm**a**t, `tog` →
  t**ö****ğ**ri (davom qismi oddiy), en rejimida `yaxshimisiz` → yax**ş**imisiz. Belgisiz: sof davom (`kit` → `kitob`), faqat katta-kichik
  harf yoki apostrof turi (`ma'no` ↔ `maʼno`), boshqa yozuv (`ghbdtn` → `привет`), masofa > max(2, uzunlik/3), o'chirilgan harf,
  keyingi so'z bashorati (prefiks bo'sh — faqat swap/CrossLang sloti), emoji va tinish maslahati. TalkBack: "töğri, özgariş: ö, ğ".
  Belgi rangi — mavzuning `accent` rangi; takliflar foni ustida < 4.5:1 bo'lsa matn rangi tomon aralashtiriladi (`DiffMarks.color`;
  Oçiq mavzuda 3.6 → 4.65:1). Yangi o'qish/saqlash yo'q (o'sha prefiks). O'lchov (`tests/DiffEval.java`, D-041, 3 × 1000 gap):
  o'rtada asl so'z bo'lgan tiklash/tuzatishlarning 100% i belgilangan, belgilar aynan kutilgan o'rinda 100%; toza prefiks
  takliflarida yolg'on belgi 0% (266 571 taklif; 1.4% belgili — haqiqiy tuzatish/tiklash); 0.002 ms/chaqiriq.
  `tests/DiffMarksTest.java` (59 tekshiruv).
### Tuzatildi
- **Oson yoziş — tester topilmalari (1.9.0 F2):** (1) sakrash tugma chetida qo'shni harf bo'lib yozilardi — filtr TouchDecoder
  tanlagan harfni tekshirgan, sakrashda esa harf modeli takrorni kam ehtimolli deb dekoder bosishni qo'shniga burgan (`a→s`, `о→р`).
  Endi qaror dekoderdan **oldin**, xom geometriya bo'yicha: eng yaqin tugma oldingi bosishning xom tugmasi/yozilgan harfi yoki nuqta
  oldingisidan ≤ 0.5 tugma eni (`TapFilter.NEAR`); ehtimol oldingi yozilgan harf takroriga qaraladi (qo'sh harf qoidasi o'zgarmadi);
  tashlangan bosish oxirgi harf va nuqtani o'zgartirmaydi. TapEval dekoder bilan: sakrash → qo'shni harf uz 9.2% → **0.16%**, uzc
  13.4% → **0.27%**; tashlangan sakrash 86.4% → 95.3% / 81.7% → 94.8%; keksa profilda qo'shaloq yo'qolishi 0%. Release190Test
  (o'sha joy ± 0.34 eni, 4 til): oldin 16–28% → 0%. (2) Shift ushlab harf (shift-chord) endi `up(0)` — `salom` + Shift+M tashlanmaydi.
  (3) Emoji paneli yuqori kontrastda tugma chegarasini va ajratuvchini divider rangida chizadi (fondan 1.21:1 → 13.4:1).
  (4) Emoji panelidagi ⌫ takrori va takliflar qatorini bosib turish uzoq bosish sozlamasiga bo'ysunadi (`TapFilter.repeatStartMs/
  repeatMs`, `holdMs`); Avto — 380/50 va 600/450 ms o'zgarmaydi. Testlar: Release190Test 531 → 571, TapFilterTest 76 → 93.
- **MorphFix tezligi (1.9.0 F1, tester topilmasi):** MorphFix ishlaydigan kalitlarda `predict` p95 JDK'da 1.1–2.1 ms edi (eski telefonda
  ~17–31 ms — takliflar qatori uchun 10 ms chegarasidan oshardi). Profil: vaqtning ~40% i `UzMorph.chain` (har 1-tahrir nomzodining
  har bo'linishida), ~30% i lug'at binar qidiruvi (`Suggester.find`), qolgani satr yasash va xesh. Tuzatildi (natija **aynan bir xil** —
  18 800 kalit dump, MorphFixEval raqamlari o'zgarmadi: R-list 73.5%, umumiy 16.5%, aniqlik 81.3%, yolg'on 0.195%): zanjir jadvalda
  yo'q va o'zak < 1000 bo'lsa `stemAt` chaqirilmaydi; o'ngdagi o'zak bosh oralig'i harfma-harf toraytiriladi (`Suggester.narrow`,
  `MorphFix.Lex.frequent`); top-n ga kira olmaydigan nomzod tahlil qilinmaydi (ball + alifbo tartibi — Corrector bilan bir xil);
  `Suffixes.count` — xesh jadval; `UzMorph.chain` qo'shimcha boshi bo'lmagan bo'lakni sinamaydi; `Suggester.find` — ikki harfli bosh
  indeksi (12–24 KB, barcha tillar tezlashdi); `Corrector` qo'shni tugma jadvali. Natija (TESTING.md, bitta mashinada ketma-ket): `predict` p95 JIT
  0.96 → 0.36 ms, C1 1.63 → 0.71, `-Xint` 53 → 28 ms; `MorphFix.candidates` o'rtacha 0.26 → 0.08 ms (JIT). Release190MorphTest chegarasi p95 ≤ 1.0 ms; MorphFixTest
  +3 (top-n kesish, narrow/exact, count(w, from)).

## 1.8.0 — 2026-10-27 (versionCode 18)
Funksiyalarni `product-ideas` chuqur tadqiqot bilan tanladi, kod agentlari parallel yozdi, `tester`, `privacy-guard`,
`linguist` tekshirdi, topilmalar asl sababi bilan tuzatildi va qayta tekshirildi.
### Qo'shildi
- **Klaviatura nimani biladi (1.8.0 F3, `LearnedList`):** Sozlamalar → Eslab qoliş → "Köriş": til bo'yicha eslab qolingan
  so'zlar (`salom · 37`), iboralar (`katta → rahmat · 9`, `▸` — gap boshi, ko'pi bilan 1000 tasi) va yashirilgan takliflar;
  qidiruv (eski alifbo/kirill ham), bittalab "Öçiriş" (so'z — u qatnashgan iboralar bilan) yoki "Qaytariş". Klaviatura
  takliflarida darhol ko'rinadi (bir jarayon, bitta nusxa). Oyna `FLAG_SECURE`, fonga o'tganda yopiladi va ro'yxat xotiradan
  tashlanadi; log/eksport/nusxa yo'q. Yangi o'qish yoki saqlash yo'q — mavjud shifrlangan fayllar va `save()`; o'qilmagan faylda
  o'zgartirish taqiqlanadi ("Fayl öqilmadi — öçiriş mumkin emas"). `PersonalWords.items/hiddenList/remove/unhide/loadFailed`,
  `PersonalPhrases.items/remove/loadFailed` (faqat yangi metodlar). 3000 so'z + 20 000 ibora: nusxa + ro'yxat JDK'da ~25 ms
  (`tests/LearnedListTest.java`, 74 tekshiruv). APK +0 assets.
- **Boshqa til rejimida yozilgan o'zbekcha so'z (1.8.0 F1, `CrossLang`):** English rejimida `yaxshimisiz` → o'rtada `yaxşimisiz`,
  `ozbekiston` → `Özbekiston`, `togri` → `töğri`, `xayot` → `hayot`, `rahmat` → `rahmat` (faqat til o'tishi uchun); Русский rejimida
  `кандай` → `қандай` (Ўзбекча yoqiq) yoki `qanday` (faqat Özbekça yoqiq / "Kirillda yozing — lotinda chiqsin"). Tanlansa so'z almashadi
  va klaviatura o'zbek tiliga o'tadi (LayoutSwap yo'li — `pickSwap`). Faqat taklif (D-013), o'rganilmaydi, bosib turish — faqat
  sessiyada yashirish; faol tilda ma'lum so'z (`men`, ru `куп`, `хам`), < 3 harf, KATTA/raqamli, boshqa yozuvdagi so'z — yo'q.
  Yangi o'qish/saqlash/assets yo'q (en faol — `swap_uz.txt`, ru faol — `swap_uzc.txt` ham yuklanadi, +120–176 KB xotira).
  O'lchov (`tests/CrossEval.java`, D-041 bo'linmasi, 3 × 2000): tiklash en→uz 82.6% (apostrofli) / 81.0% (apostrofsiz),
  ru→uzc 78.9%, ru→uz 81.4%, aniqlik 98.1–99.4%; yolg'on — toza so'z en 0.007%, ru 0.055%, opechatka en 0.32%, ru 0.44%.
- **Tinish va imlo maslahati (1.8.0 F2, `PunctHints`):** `Men bordim lekin` → takliflarda `, lekin` → `Men bordim, lekin `;
  `bordim lek` → `, lekin` (o'ngda, to'ldirish bilan); Ўзбекча `бордим лекин` → `, лекин`; Русский `я пришёл но` → `, но`,
  `хочу чтобы` → `, чтобы`, `дом который` → `, который`; `Ertaga kelasanmi.` → `?` → `Ertaga kelasanmi?` (bosh harf yoqiladi).
  Faqat taklif (D-013), o'rganilmaydi; bosib turish — shu tur sessiya oxirigacha ko'rsatilmaydi (faqat xotirada). Yangi o'qish/saqlash/
  assets yo'q (o'sha ≤ 100 belgi). Har so'z o'z o'lchovi bilan (`tests/PunctEval.java`, D-041 ajratilgan qismi, docs/TESTING.md):
  uz/uzc `lekin` 91.5%, `ammo` 91.9%, `biroq` 97.9%, `çunki` 95.5%; ru `а` 99.2%, `но` 100%, `чтобы` 99.1%, `если` 97.0%,
  `потому` 97.6%, `который` (9 shakl birga) 98.5%; vergul tushib qolganda maslahat 98.8–99.4% holatda chiqadi, toza matnda yolg'on
  ≤ 0.01% so'z; savol belgisi uz 96.2%, uzc 96.5%. Tashlandi: `balki`, `yaʼni`, `что`, `где`, `когда`, en `but`/`which` (< 90%),
  `holbuki`/`vaholanki`/`zero`/`однако`/`зато` (tayanch yo'q). Tartib son defisi (`2026 yil` → `2026-yil`) — yozildi, lekin
  **o'chiq**: korpusda defisli shakl atigi 2–11% (`yil`), hech bir so'z mezonga (85%) yetmadi — linguist qarorigacha.
### O'zgardi
- **Tinish maslahati (linguist P1–P3):** olmoshdan keyingi `lekin/ammo` (`Sen lekin`, `Bu ammo`) — maslahat yo'q (so'zlashuvdagi
  yuklama); `balki` qaytdi — faqat `nafaqat … balki` / `… emas balki` (P 88.9% / 72, uz+ 89.4% / 292, lotin 100%); savol belgisi
  endi `bormi, emasmi, kerakmi, mumkinmi, maylimi, töğrimi, rostmi, şundaymi, şunaqami, yaxşimi, köpmi` (+ kirill), `yöqmi`
  (`yoki`siz), `kelganmi`, `Yaxşimisiz.`/`Tayyormisan.`/`Körganmisiz.` uchun ham — `?` tayanchi uz 52 → 95, uz+ 307 → 538, P ≥ 94.8%;
  **tartib son defisi yoqildi** (`2026 yil` → `2026-yil`, `1 sentabr`, `5 sinf`) — faqat yil (1000–2100), oylar, sinf, kurs, asr,
  modda, band; `40 daraja`, `100 örin`, `3 guruhga`, `5 bob`, `16 qavat`, `45 maktab` — maslahat yo'q (sanoq son).
- **CrossLang (linguist C1–C2):** atoqli otlar — gap o'rtasida bosh harfli so'z (`Отабек`, `Jasur`) va ro'yxatda bosh harfli natija
  (`Тохир → Тоҳир`, `Наманган`, `Özbekiston`) — taklif yo'q; o'zgarishsiz natija (`rahmat → rahmat`, `яхши`) o'rtaga emas, o'ngga
  (ingliz/rus to'ldirishini siqib chiqarmaydi); `хоким, хокимият, махалла` (ruscha shakllari), `сум` — taklif yo'q; teng darajada
  kirill yozuvi tabiiy variant (`йук` → `yöq`, `yuk` emas); apostrofsiz tutuq (`malumot` → `maʼlumot`, `sanat` → `sanʼat`).
  Yolg'on kamaydi (toza so'z en 3 → 1, ru 19 → 17; opechatka en 131 → 120, ru 126 → 104); tiklash en→uz 82.6 → 77.5% (atoqli
  otlarsiz 85.9%) — mezon (80%) bajarilmadi, yolg'on mezoni bajarilgan: yoqiq qoladi (D-050 tamoyili).
- **Tester:** tinish maslahati kursordan keyin harf/raqam bo'lsa (≥ 32 harfli yopishgan so'z) chiqmaydi (vergul/defis); bosib turib
  o'chirilgan maslahat maydon qayta ulanganda (`restarting`, Telegram yuborgandan keyin) saqlanadi; vergul maslahatidagi o'zi yozgan
  bog'lovchi o'rganiladi va ibora zanjiri undan davom etadi (`canLearn`/`neverLearn`); Sozlamalardagi til tanlash oynasi fonga
  o'tganda yopiladi (WindowLeaked).
- **Yakuniy tuzatishlar (tester, `Release180Test` 102/102):** o'zgarmas so'zlarga qo'shimcha qo'shilmaydi — `bordim lekin` →
  `lekinni, lekinga` emas (`biroqni, çunkiga, yokini, faqatni` ham); `UzMorph.INVARIANT` (bog'lovchi, yuklama, ko'makchi,
  ravish-modal; korpusda `+ni/ga/da` ≈ 0) — `Suffixes.complete`, imlo (`analyzable`: faqat `-mi/-ku/-gina/-ki`) va
  `build_suffixes.py` uchun yagona manba; `faqatgina, balkim, hattoki` lug'atdan qoladi. `uz_suffixes.txt` qayta qurildi
  (922 zanjir, faqat sanoqlar o'zgardi). SuffixEval/SpellEval o'zgarmadi (M2 41.8%, M7 7.1%, M5/M5b 96.2/92.6%, imlo 0.57%).
  Tinish maslahati kursordan keyin apostrof bo'lsa ham chiqmaydi (`lekin|'xxxx…` — so'z davomi); til tanlash oynasi onPause
  dan keyin kelgan fon natijasida ochilmaydi (bildirishnoma pardasi).
### O'zgartirildi — o'zbek lug'ati va qo'shimchalar (1.8.0, linguist auditi T1–T5, D-051)
- **Viktorina axlati olib tashlandi (T2):** uzlib `processed.csv` dan faqat to'g'ri javob o'qiladi (`build_dict.corpus_lines`;
  "Qay biri to'g'ri?" shabloni va ataylab xato variantlar sanalmaydi): `qay` 1504 → 2, `biri` 1791 → 290, `töğri` 2339 → 447,
  `xatoliklar` 729 → 4; `qa` → [qanday, qaçon, qayerda] (oldin `qay` birinchi), gap boshi ro'yxatidan `qay` chiqdi.
  `jon`, `tom`, `bob` gap o'rtasida kichik harf bilan sanaladi (`jon` 0 → 8, `tom` 0 → 13; `Tom`, `Meri` — yo'q).
- **Bosh harf (T1):** gap o'rtasida ≤ 2 marta bosh harf bilan uchragan va hunspell o'zagi kichik harfli so'z kichik harfda
  saqlanadi (Leipzig lotin gaplarida atoqli ot bo'lsa — yo'q): `Bilmadim, Korxona, Axir, Aytgança, Mabodo, Imtiyoz, Xöp,
  Onajon` → kichik; `Toşkent, Moskva, Hindiston, Respublikasida` — bosh harf bilan. f > 0 bosh harfli so'zlar 1715 → 885.
  `--fix` rejimida ham ishlaydi (eski bosh harfli qaror o'zini abadiylashtirmaydi; ikkinchi ishga tushirish — o'zgarishsiz).
- **Chat leksikasi (T3):** `tools/extra_words_uz.txt` ga 47 so'z (`söm, qalaysan, qayerdasan, yaxşimisan, inşaalloh, kelayapman,
  jönatdim, körişguncha, akajon, okey, Payme…`) va asosiy joy nomlari; `seed_phrases.txt` 131 → 455 gap ("sen" shakli, joylaşuv,
  pul, oila, tabrik/diniy, ish, sog'liq, telefon). `100 ming ` → [söm, sömga, dollar], `Qalaysan ` → [yaxşimisan, döstim, men],
  `salomqalaysan` → `salom qalaysan`, `йфдфныфт` → qalaysan (LayoutSwap).
- **Vergul bigramni uzmaydi (T4, `build_ngrams.py`):** har bo'lak `<s>` bilan, oldingi bo'lakning oxirgi so'zi → keyingisining
  birinchisi: `Assalomu alaykum ` → [yaxşimisiz, qalaysiz, işlaringiz], `Mayli ` → [kelişdik, tuşundim, ketaylik].
- **Kelishikdan keyin qo'shimcha yo'q (T5, `UzMorph.afterCase`, `Suffixes.complete`):** `taksiga` → [taksigaça] (oldin
  taksigani, taksigalar, taksiganing), `dökonga`, `mayliga` xuddi shunday; buyruqdan keyin ot qo'shimchasi yo'q (`yuboring` ↛
  yuboringni, yuboringda); `uz_suffixes.txt` 943 → 922 zanjir.
- **Yangi baholash to'plami:** `tests/data/chat_uz.txt` (200 chat gapi, mustaqil yozilgan, seed bilan kesishmaydi) va
  `chat_uzc.txt` (kirill). O'lchov (docs/TESTING.md): chat keyingi so'z 9.4 → 15.5%, 2 harf 35.7 → 43.2%, KSR 38.2 → 43.8%;
  Leipzig 2 harf 24.1 → 23.8% (−0.3 pp), SpellEval 0.56 → 0.57%. Qayta qurildi: `uz_words, uz_ngrams, uz_suffixes, uz_letters,
  uzc_words, uzc_ngrams, uzc_letters, swap_uz, swap_uzc, emoji_kw_uz, emoji_search_uz`. APK ≈ +3.4 KB (siqilgan).

## 1.7.0 — 2026-10-27 (versionCode 17)
Funksiyalarni `product-ideas` tanladi (ilmiy asos: Bast va b. ACL 2023, Náplava LREC 2018, TapFix 2025), kod agentlari
parallel yozdi, `tester`, `privacy-guard`, `linguist` tekshirdi.
### Qo'shildi
- **Butun matnni tiklash (1.7.0 F1, `TextRestorer`):** "Aa" bosilganda apostrofsiz/belgisiz yozilgan so'zlar ham gap konteksti
  bo'yicha tiklanadi: `ozbekiston togri yol tanladi` → `Özbekiston töğri yöl tanladi`, `Men o'zbekman, ogli ham` → `Men özbekman,
  öğli ham`; Ўзбекча faol — avval kirillda (`Кандай ахвол` → `Қандай аҳвол`), keyin o'giriladi; "Eski: oʻ sh" — avval tiklanadi.
  Maslahat `N söz tiklandi · ⌫ — qaytariş`, darhol ⌫ — asl matn. Gap bo'yicha Viterbi (bigram + o'ng kontekst, stupid backoff);
  gap o'rtasidagi atoqli ot, KATTA so'z, URL/email/teg/raqamli token, shaxsiy (≥ 2 marta) so'z tegilmaydi. Leipzig (D-041
  ajratilgan qismi, 3 × 2000 gap): to'g'ri shakli korpusda bor so'zlar 96.0% tiklanadi, yolg'on o'zgarish 0.37%, 1000 so'z
  ~10–15 ms. Yangi o'qish yoki saqlash yo'q (D-023), hech narsa o'rganilmaydi; APK +0.
- **Tushib qolgan bo'sh joy (`SpaceSplit`):** `olibkeldim` → takliflarda `olib keldim`, böşliq o'rniga qo'shni harf bosilgan
  bo'lsa ham (`olibnkeldim`, ru `приветмкак` → `привет как`, en `thankyou` → `thank you`). Faqat taklif (D-013), tanlansa ikki so'z
  yoziladi; ikki so'zli taklif shaxsiy lug'atga **o'rganilmaydi**; yangi o'qish/saqlash/assets yo'q. Lug'atdagi so'z, davomi bor
  so'z, qo'shimchali shakl, gap o'rtasidagi ism, KATTA harf, raqam, shaxsiy so'z, qo'pol/yashirilgan bo'lak — bo'linmaydi.
  O'lchov (`tests/SpaceEval.java`, docs/TESTING.md): yolg'on bo'linish barcha tillarda ≤ 0.3% (FP3 ≤ 0.17%) — tiklash (top-3)
  uz 53–55%, uzc 69–71%, ru 61–62%, en 75–78%. Rejadagi R3 ≥ 75% mezoni uz va ru'da bajarilmadi (lug'at chastotalari yetishmaydi) —
  yoqiq qoldirish/o'chirish koordinator qarori (`Predictor.spaceSplit`).
- **Söz ustida tuzatiş (1.7.0 F3, `WordAtCursor`, D-049):** kursor so'z ichiga qo'yilsa (`mak|tbga`, imlo tekshiruvi chizig'i
  ustiga bosilsa) takliflar butun so'z uchun chiqadi va tanlansa butun so'z almashadi (`maktabga|`), bo'sh joy qo'shilmaydi.
  Ajratilgan gaplarda opechatka top-3: uzc 92.6%, ru 90.6%, en 96.8%, uz 76% (lug'atdagi so'zlar: 95–98%); apostrofsiz uz 79%
  (lug'atdagilar 95%). Kursordan keyin ko'pi bilan 32 belgi o'qiladi — faqat o'rganiladigan maydonda, matn oxirida yozishda
  o'qilmaydi; saqlanmaydi, o'rganilmaydi.
### Tuzatildi
- **Noto'g'ri fe'l zanjirlari:** yangi `-moq` o'zaklari bilan oddiy so'zlar fe'l deb tahlil qilinardi (`bilan` = bil+a+n,
  `oldin` = ol+di+n, `oltin` = ol+ti+n) — `kelan, yozan, keldin, kelmak, yozmak` to'g'ri shakl hisoblanardi, `adaşd` → adaşdin.
  `UzMorph.follows`: `-a/-di/-ti/-i` dan keyin nisbat (`-n -t -in -ir -iz`), `-k`, `-çi` yo'q; `-k` faqat `di/ti/sa/mi` dan keyin
  (`kettik, bormikin, olmadimikin` qoladi); bog'lama `-ki` (`olibdiki, keldiki, menikida`). Jadval qayta qurildi (943 zanjir).
- **2 harfli fe'llar:** `öl öp öç oç` (`öpib` endi `ötib` ga tuzatilmaydi, `öpibdi`), `yuvmoq` (`yuvyapm` → yuvyapman);
  `fortepyano` kichik, `Reykyavik` bosh harf bilan.
- **Tushib qolgan bo'sh joy:** bo'laklar umumiy bigramda bo'lsa yasama so'z chegarasi tekshirilmaydi: `nimagap` → `nima gap`,
  `немогу` → `не могу`. SpaceEval (R3, 3 urug'): uz 54.8 → 55.5, uzc 70.0 → 70.8, ru 61.3 → 62.7, en 76.2 → 79.1%; yolg'on
  bo'linish oshmadi. Qo'shimchalar: to'ldirish 43.3% va yolg'on tuzatish 1.4% o'zgarmadi; imlo yolg'on chizig'i
  0.57/0.49/0.52 → 0.56/0.49/0.51%.
- **Qo'shimchalar tartibi:** ravishdoshga ot qo'shimchalari taklif qilinmaydi (`olibn` ↛ olibni, `bilib` ↛ bilibni/bilibga,
  `kelib` ↛ kelibir), faqat shaxs/bog'lama (`bilibman`, `kelibdi`, `olibdir`) — `-moq` lug'atda bo'lsa ham, bo'lmasa ham;
  sifatdoshga `-li` yo'q (`borayotganl` ↛ borayotganli; `borayotganlar`, `borayotganini` qoladi); `-moqda` ga kelishik yo'q
  (`kelmoqdani`). Qoidalar bitta joyda (`UzMorph.follows/verbTail`) — to'ldirish, jadval generatori va imlo tekshiruvi uchun.
  Leipzig: to'ldirish 44.6 → 44.5%, yolg'on tuzatish 1.2% (o'zgarmadi), yozish davomida qisqartirish 7.2% (o'zgarmadi),
  imlo yolg'on chizig'i 0.67/0.59/0.62 → 0.66/0.58/0.61%.
- **`-moq` fe'llar:** tuslangan shakllari lug'atda ko'p, o'zi yo'q 196 fe'l qo'shildi (`olmoq bilmoq sotmoq bormoq qöymoq demoq
  yozmoq qaytmoq…`, chastota = shakllar yig'indisi / 200, kamida 1). Fe'l zanjirlari ishlaydi: `bilmayapm` → bilmayapman,
  `yozibd` → yozibdi, `qaytayapm` → qaytayapman. Imlo tekshiruvi yolg'on qizil chiziq (Leipzig) 0.67/0.59/0.62% → 0.57/0.49/0.52%.
- **`kompyyuter` → `kompyuter`:** hunspell lug'atidagi `ь`+`ю/я` xatosi (52 so'z: intervyu, italyan, bilyard, sudya…) tuzatildi;
  korpusdagi `kompyuter` (68) va 30 ta shakli (`kompyuterimda`, `kompyuterlar`…) endi lug'atda. `Instagram`, `Telegram` chastotasi
  (`tools/extra_words_uz.txt`). Emoji: `kompyuter` → 💻 qo'lda ro'yxatda (chastotali so'z bo'lib qolgani uchun).
- Qayta qurildi: uz_words, uz_ngrams, uz_suffixes, uz_letters, swap_uz, emoji_kw_uz; Ўзбекча (lotin chastotasidan) — uzc_words,
  uzc_ngrams, uzc_letters, swap_uzc. APK +1.1 KB (siqilgan).
- Kursor so'z ichida taklif tanlansa faqat chap bo'lak almashib `kitob obni` chiqardi; so'z oxirida, keyin matn bo'lsa —
  ikki bo'sh joy (`salom  dunyo`). Endi butun so'z almashadi, mavjud bo'sh joydan keyin kursor qo'yiladi.

## 1.6.0 — 2026-10-26 (versionCode 16)
Funksiyalarni `product-ideas` tanladi, uchta kod agenti parallel yozdi, `tester`, `privacy-guard`, `linguist` tekshirdi.
### Qo'shildi
- **Qo'shimchali shakllar (D-044):** lug'atda yo'q, lekin to'g'ri qo'shimchali so'z to'ldiriladi (`universitetlarimizd` →
  `universitetlarimizda`) va xato deb tuzatilmaydi (`sudi`, `jamiyati`); haqiqiy xatolar (`xayotga`, `bizing`) baribir tuzatiladi.
  Leipzig: to'ldirish 0 → 40.6%, to'g'ri shaklga yolg'on tuzatish 35% → 1.2%, KSR +1.33 pp. Yozish davomida qisqartirish
  (`oilamizd` → oilamiz) — linguist tuzatishi bilan 19.9% → 6.8%.
- **Noto'g'ri tilda yozilgan so'z (D-045):** `ghbdtn` → `привет`, `ыфдщь` → `salom`, `sfylfq` → `қандай` — o'rtadagi taklif;
  bosilsa so'z almashadi va klaviatura o'sha tilga o'tadi. Tiklash 80–93%, yolg'on ≤ 0.006%; 3 harfli natija faqat juda
  ko'p ishlatiladigan so'z bo'lsa. Parol/inkognito maydonida yo'q, hech narsa saqlanmaydi.
- **Emoji qidiruvi (D-046):** emoji panelida 🔍 — `yurak`, `kulgi`, eski alifboda `qo'l`, `ozbek` ham; Ўзбекча, Русский,
  English. Mustaqil to'plamda: uz to'liq so'z 95%, 3 harf 90%, eski alifbo 85%, ru 94%, en 97%. Qidiruvga yozilgan harflar
  ilovaga tushmaydi va eslab qolinmaydi.

## 1.5.2 — 2026-10-26 (versionCode 15)
### Tuzatildi (tester)
- Tuzatish taklifi uchun klaviatura geometriyasi: Shift kengaygach 3-qator yarim tugmaga surildi (`Lang.UZ.rowShift` 1 → 1.5) —
  avval `z` `a` bilan, `ç` `k` bilan qo'shni deb hisoblanardi.
- TalkBack: böşliqda "ikki marta bosib ushlab turish" — til almashtirish (🌐 tugmasi olib tashlangach yagona yo'l edi);
  "bosib turilsa — til" faqat haqiqatan til almashadigan holatda aytiladi.
- Yangi testlar: `LayoutGeometryTest` (Lang qatorlari ↔ haqiqiy joylashuv), UiTest pastki qator, KeySizeLayoutTest pastki qator enlari.

## 1.5.1 — 2026-10-26 (versionCode 14)
### O'zgardi (foydalanuvchilar talabi, D-042)
- **ş pastki qatorga:** tutuq `'` yonida (`?123 , . [böşliq] ' ş ⏎`) — yangi alifbo belgilari bir qatorda. 3-qatorda harflar
  kamaydi — **Shift va ⌫ kengroq** (1 → 1.5), adashib bosish kamayadi.
- **Nuqta vergul yonida** (`? ! … :` variantlari bilan) — barcha tillarda.
- **🌐 tugmasi olib tashlandi:** til **böşliqni bosib turib** almashtiriladi, belgisi böşliqning o'ng yuqori burchagida.
  Bitta til yoqilgan bo'lsa (yoki belgilar sahifasida) — bosib turish avvalgidek klaviatura tanlash oynasini ochadi.

## 1.5.0 — 2026-10-26 (versionCode 13) — ilmiy asosli
- **Apostrofsiz yozuvni tiklash** (SkeletonIndex; Náplava 2018): `togri → töğri`, `ozbekis → Özbekiston`, `кандай → қандай` —
  taklif. Leipzig: top-1 61.7 → 93.9%, yolg'on 0.45%. linguist: lug'atda f=0 so'zga variant ≥ 3.
- **Aqlli tegiş** (TouchDecoder + LetterModel; Goodman 2002, Gunawardana 2010): chegaraga tushgan bosish harf modeli bilan;
  simulyatsiyada harf xatosi −16%. Parol/inkognitoda o'chiq, hech narsa saqlanmaydi.
- **N-gram 16 davom + `=N`**: 2 harfdan to'ldirish ru/en +2.5–3 pp, uzc +1.6 pp. ContextRanker yozildi, lekin o'chiq (o'z hissasi ~0).
- D-039…D-041 yozuvlari keyingi sessiyada (hisobot matnlari agentlarda).

## 1.4.0 — 2026-10-26 (versionCode 12)
Funksiyalarni `product-ideas` agenti tanladi (raqobatchilar tahlili — [[ROADMAP]] "1.4.0 rejasi"), uchta kod agenti parallel
yozdi, `tester`, `privacy-guard` va `linguist` tekshirdi.
### Qo'shildi
- **Summa/son so'z bilan (D-036):** raqamdan keyin takliflar o'rnida `bir million ikki yuz ellik ming` (bosilsa almashadi) va
  `(…) söm` (→ `1250000 (bir million ikki yuz ellik ming) söm`, kasrda `… söm 05 tiyin`). Özbekça, Ўзбекча, Русский
  (`двадцать одна тысяча один`, `сума/сумов`), English. So'zlashuvda `ming yuz`, gap boshida va hujjatda `bir ming bir yuz`.
  Karta, telefon, sana, vaqt, `0,50`, kursor raqam o'rtasida bo'lsa — chiqmaydi; parol va texnik maydonlarda o'chiq.
- **O'zbekcha emoji taklifi (D-037):** `Rahmat ` → 🙏, `yurak ` → ❤️, `tuğilgan ` → 🎂 (3-taklif o'rnida). Eski alifboda,
  Ўзбекча, Русский va English'da ham. Manba — Unicode CLDR (Unicode License V3) + qo'lda tuzilgan o'zbekcha ro'yxat; linguist
  tekshiruvidan keyin chastotali so'zlardan emoji olganlar 15% → 5.9%, noo'rin mosliklar (kör → 🧑‍🦯, ölim) olib tashlandi.
- **Klaviatura ölçami (D-038):** Kiçik · Örta · Katta · Juda katta (Sozlamalar → Körinişi). Kattada harflar qalin, Juda kattada
  burchak belgilarisiz; klaviatura ekranning yarmidan oshmaydi, landshaftda Örta'dan kattalashmaydi. Örta — 1.3.x bilan aynan.
### O'zgardi
- Emoji "oxirgilar" — "Köp yozadigan sözlarim" o'chiq bo'lsa ham yozilmaydi (privacy-guard).
- `.gitattributes`: `*.sh` va assets `*.txt` — doim LF (Windows checkout APK'ga CRLF kiritmasin).

## 1.3.1 — 2026-10-26 (versionCode 11)
### Tuzatildi
- **Imlo tekshiruvi ruscha/inglizcha telefonda ishlamasdi (D-035):** Android so'zni tizim tilida yuboradi — ruscha telefonda
  `kitbo` rus lug'atida tekshirilib, belgilanmasdi. Endi til so'z yozuvi bo'yicha: lotin so'z — o'zbek (va ingliz) lug'atida,
  kirill — rus. Ingliz so'zlari (`and`, `meeting`) o'zbek lug'ati tufayli yolg'on xato bo'lmaydi (ingliz lug'ati ularni taniydi).
  Yengil paketlar soni — 3 tagacha (ru + uz + en).

## 1.3.0 — 2026-10-26 (versionCode 10)
### Qo'shildi
- **Butun tizim uchun imlo tekshiruvi (D-032, D-033):** Telegram, Word va boshqa ilovalarda — hatto boshqa klaviatura
  (Gboard) bilan yozilganda ham — xato so'z tagiga qizil chiziq, bosilganda 3–5 ta to'g'ri variant. Tillar: Özbekça (lotin),
  Русский, English. Konservativ: so'z faqat lug'atda yo'q **va** 1 harf farqli chastotali nomzod bo'lsa belgilanadi; eski
  alifbo (shahar, o'g'il) xato emas; raqam, URL, email, @nik, #teg, QISQARTMA, iPhone kabi so'zlar tekshirilmaydi.
  Boshqa ilovalar matni saqlanmaydi, o'rganilmaydi. Sozlash ekranida "Imlo tekşiruvini yoqiş". Ruxsatlar soni — 0.
- **Bo'sh joyda surish — kursor (yaxshilandi):** surish rejimida bo'sh joy tugmasida va takliflar qatorida `◀ ▶`,
  har qadamda yengil tebranish; sozlama "Böşliqni surib kursorni siljitiş" (standart yoqiq). 14dp chegara va 9dp qadam
  o'zgarmadi — mantiq sof `CursorDrag` klassiga ko'chdi (`CursorDragTest`).
- **Tahrirlash paneli (yaxshilandi, D-034):** parol maydonida Nusxa va Kesiş o'chiq (xira, bosilmaydi — parol buferga
  tushmaydi). TalkBack: klaviatura va asboblar qatorining har tugmasi o'zbekcha nom bilan aytiladi ("Çapga", "Nusxalaş",
  "Bosh harf"…), parol maydonida harflar aytilmaydi ("Belgi"). Yangi `docs/UI-SPEC.md`.

## 1.2.0 — 2026-10-26 (versionCode 9)
### Qo'shildi (D-030, D-031 · product-ideas 2026-10-26, [[ROADMAP]])
- **Tutuq belgisi ʼ (U+02BC):** o'zbek lotinda harfdan keyingi `'` rasmiy ʼ bo'ladi (`ma'no → maʼno`; `o'/g'` — avvalgidek
  ö/ğ; so'z boshidagi `'` — tirnoq). ⌫ — oddiy `'` qaytadi. Takliflar ham ʼ bilan, "Aa" ham (`маъно → maʼno`, `Is'hoq → Isʼhoq`),
  Ўзбекча → lotin rejimi ham. Sozlama "Tutuq belgisi", standart yoqiq. `Engine` (= Windows `engine.c`) o'zgarmadi.
- **Teskari konvertor:** "Aa" bosib turilsa (yoki matn allaqachon yangi alifboda bo'lsa) takliflar o'rnida tanlov:
  `Ўзбекча` · `Yangi lotin` · `Eski: oʻ sh`. Yangi lotin → kirill (`Toşkent → Тошкент`, `yer → ер`, `ekran → экран`,
  `maʼno → маъно`) va → eski lotin (`Özbekiston → Oʻzbekiston`, ʻ — U+02BB). ⌫ — asl matn.
- **Aralash yozuvli so'z:** kirill so'z ichida lotin harfi (yoki aksincha) bo'lsa (`Тoшкент`) — to'g'ri shakli birinchi taklif.
- **⌫ dan chapga surish — so'zma-so'z o'chirish:** har ~24dp — bitta so'z belgilanadi, qo'yib yuborilganda o'chadi, o'ngga
  qaytsa — bekor. Parol, email, URL, raqam maydonlarida ishlamaydi (matn o'qilmaydi).
- **Raqamlar paneli:** telefon (`* 0 #`, 0 bosib turilsa `+`), raqam (`, 0 .`), sana/vaqt (`/ 0 .`, `:`) maydonlarida katta
  3×4 panel; `?123` — to'liq belgilar.
- **Yangi alifbo maslahatlari:** almashtirishdan keyin takliflar o'rnida `sh → ş · ⌫ — bekor` (dastlabki 20 marta);
  "Aa" dan keyin `⌫ — asl holiga qaytariş`. Sozlamada qayta yoqiladi. Saqlanadi faqat qolgan son.

### O'zgardi
- **Sozlash ekrani ixcham:** Tillar · Yozish · Körinişi · Eslab qoliş; qisqa nomlar; mavzu — bitta qator (tanlash oynasi);
  yoqish qadamlari faqat klaviatura hali yoqilmagan/tanlanmagan bo'lsa. Qoidalar ro'yxati va "Sinab köring" olib tashlandi;
  maxfiylik holati va manbalar — pastki qatordagi havolalarda (atributsiya litsenziya talabi).
- Shaxsiy fayllar sanog'i sozlash ekranida fon oqimida o'qiladi (ANR xavfi — ROADMAP "Play Market oldidan majburiy").

## 1.1.1 — 2026-10-24 (versionCode 8)
Linguist bahosi bo'yicha sifat tuzatishlari (D-029, [[ROADMAP]] "Til sifati").
### Tuzatildi
- Verguldan keyin (va kontekst topilmasa) takliflar paneli bo'sh qolardi — endi gap boshi ro'yxati (4 til).
- Ўзбекча: х/ҳ, у/ў, к/қ, г/ғ adashtirilgan shakllar (хам, кандай — 1092 ta) lug'atdan chiqdi, iboralarda to'g'risiga
  qo'shildi; "Озодлик" shablon gaplari olib tashlandi; chat so'zlari yuqoriroq (салом > салбий).
- Русский: "всём", "чём" o'rniga всем, чем (ё — manbada ulushi ≥ 20% bo'lsa, ma'nosi farq qiladiganlar — е);
  atoqli otlar bosh harf bilan (Москва).
- English: lug'atdagi internet xatolari (wierd, recieve…) tuzatiladi; apostrofsiz qisqartma — birinchi taklif (im → I'm);
  atoqli otlar bosh harf bilan (London, Monday).
- Har gap bo'lagi boshi (verguldan keyin) iboralar modelida gap boshi sifatida sanaladi (uzc, ru, en).

## 1.1.0 — 2026-10-24 (versionCode 7)
### Qo'shildi
- **Русский va English — to'liq takliflar (D-028):** lug'at (wordfreq, 80 000 so'z), keyingi so'z bashorati
  (OpenSubtitles + Tatoeba + suhbat iboralari), tuzatish taklifi ("превет" → привет, "teh" → the, "dont" → don't),
  shaxsiy so'z va iboralar (alohida shifrlangan fayllar), qo'pol so'zlar filtri (LDNOOBW + rus o'zaklari, faqat xesh).
  Rus: lug'atda "ещё", "еще" deb yozsa ham topiladi. Ingliz: "I", "I'm" doim katta harf, qisqartmalar apostrof bilan.
- Sozlash ekranida "Manbalar va mualliflar" — barcha ma'lumot manbalari va litsenziyalari.
- `tools/lang_ruen.py`, `tools/seed_ru.txt`, `tools/seed_en.txt`, `tools/blocklist_ru_src.txt`;
  test `LangQualityTest` (ru 26, en 24): sifat mezonlari, top-2000 so'zda yolg'on tuzatish yo'q, ≤ 2 ms, ≤ 25 MB.
- Skrinshotlar: `docs/screenshots/1.1.0-{uz,uzc,ru,en}.png`.
- **Ўзбекча (kirill) klaviaturasi (D-025, D-027):** 12 ustun — `йцукенгшўзхҳ` / `фқвапролджэғ` / `ячсмитьбю`;
  uzoq bosish е→ё, ш→щ, ь→ъ; raqamlar qatori va belgilar boshqa klaviaturalar bilan bir xil.
  To'liq takliflar, keyingi so'z bashorati, tuzatish, shaxsiy o'rganish va qo'pol so'zlar filtri — o'z paketi bilan
  (`uzc_words.txt` 129 914 so'z, `uzc_ngrams.txt` 30 000 kontekst; uz_UZ_Cyrl + Leipzig kirill korpusi).
- **🌐 aylanishi:** Özbekça → Ўзбекча → Русский → English; sozlash ekranining "Tillar" bo'limida keraksizini o'chirish
  (kamida bittasi qoladi).
- **"Kirillda yozing — yangi lotinda chiqsin"** (sozlamada, standart o'chiq): Ўзбекча klaviaturasida yozilgan matn
  darhol yangi alifboda tushadi (тош → toş), takliflar o'zbek lotin lug'atidan. Qoidalar "Aa" bilan bitta joyda
  (`Transliterator.typed`).
- `tools/build_lang.py uzc`, `tools/lang_uzc.py`; testlar: kirill → lotin qoidalari (56), yozish rejimi, uzc joylashuvi,
  uzc paketi (lug'at tartibi, ё, rus so'zlari yo'qligi, bashorat, tuzatish, ≤ 2 ms, ≤ 25 MB).
### O'zgardi
- `sh → ş` almashtirish faqat Özbekça (lotin) klaviaturasida; Русский/English/Ўзбекча da — yo'q.
- **Til paketlari (1.1.0, D-026):** `Lang` + `LanguagePack` — har til uchun lug'at, n-gram, qo'pol so'zlar va tuzatgich;
  faqat faol til xotirada, til almashganda fonda yuklanadi. Shaxsiy so'z va iboralar har til uchun alohida shifrlangan
  faylda (o'zbekcha fayl nomi o'zgarmagan). Sozlash ekranida tozalash — til bo'yicha yoki hammasi.
  `ё`/`е` qidiruvda bir xil. `tools/build_lang.py <til>` — manbalar commit URL + SHA-256 bilan.
  O'zbekcha takliflar natijasi o'zgarmagan (`LanguagePackTest`).
- **Yangi ko'rinish (D-022):**
  - raqamlar qatori (sozlamada o'chirsa bo'ladi); ş ç ö ğ tugmalari joyida;
  - har tugma burchagida belgi, bosib turilganda variantlar oynasi (s → # ş ś, e → ~ é è ê …), barmoq surib tanlanadi;
  - bosilgan harf tugma ustida kattalashib ko'rinadi (sozlamada o'chirsa bo'ladi);
  - tugmalarda soya, shrift belgilari o'rniga chizilgan ikonkalar (shift, ⌫, 🌐, Enter turlari: qidiruv, yuborish, keyingi, tayyor);
  - balandlik harflar, belgilar va tahrirlash sahifalarida bir xil (sakramaydi).
- **Asboblar paneli** (taklif yo'q paytda): emoji · tahrirlash paneli (strelkalar, Boşi/Oxiri, Belgilaş, Hammasi, Nusxa,
  Kesiş, Qöyiş — bufer o'qilmaydi) · bir qo'l rejimi (chap/o'ng) · sozlamalar · klaviaturani yashirish.
- **Bo'sh joyda surish** — kursor chapga/o'ngga siljiydi.
- **"Aa" konvertor** (asboblar panelida): belgilangan matnni, belgilanmagan bo'lsa butun maydonni yangi alifboga o'giradi —
  kirill (Тошкент → Toşkent; е/ё/ю/я/ц qoidalari, сҳ → s'h) va eski lotin (o'/g'/sh/ch). URL va email tegilmaydi.
  Darhol ⌫ — asl matn qaytadi. Parol/email/URL/raqam maydonlarida ishlamaydi. (`Transliterator`, D-023)
- Test `ConvertTest` (136): kirill qoidalari, eski lotin, URL/email, maydon turlari (`Fields`).
- **Mavzular:** tizimga mos, Oçiq, Qoronği, Qora (AMOLED), Moviy, Material You (Android 12+).
- `Theme`, `Icons`, `KeyPopupView`; test `UiTest` (169) — joylashuvlar va mavzular kontrasti (WCAG).
- `CLAUDE.md`, `docs/` (Obsidian vault: ARCHITECTURE, DECISIONS, CHANGELOG, ROADMAP, TESTING), `.claude/agents/`
  (tester, privacy-guard, linguist, product-ideas).
- `tools/run_tests.sh` — barcha testlar bitta buyruqda; `build-apk.sh` uni chaqiradi (D-020).
### O'zgardi
- **Ism va turi berilmagan maydonlarda ham avtomatik almashtirish yoqiq** (Şahzod, Çaros; masalan Contacts ilovasi).
  O'rganish u yerda avvalgidek o'chiq. Almashtirish faqat parol, email, URL, raqam, telefon, sana maydonlarida o'chiq (D-023).
### Tuzatildi
- Klaviatura: Shift harfdan oldin qo'yib yuborilsa harf kichik chiqardi; `,`/`.` dan bo'sh joyga sirpanish kursor surishga
  aylanardi; ekran chetidagi tugmada variantlar oynasi barmoq ostida bo'lmagan variantni tanlardi.
- **Maxfiylik:** parol, email va boshqa o'rganilmaydigan maydonlarda so'z tugaganda kursordan oldingi 64 belgi o'qilardi
  (saqlanmasdi, lekin qoida 4 ga zid) — endi tekshiruv o'qishdan oldin; harf yozilganda oldingi 1 belgi ham o'qilmaydi.
- Parol maydonida bosilgan harf kattalashib ko'rinmaydi; Qöyiş/Kesiş dan keyin so'z zanjiri uziladi.
- Pastki navigatsiya paneli (◁ ○ □) klaviatura ostida kulrang parda bilan qoplanib, belgilari ko'rinmay qolardi.
  Endi panel klaviatura fonida, kontrast pardasi o'chirilgan, kunduzgi rejimda belgilar qora (`AlifboIME.styleNavigationBar`).
- "Oxirgi emojilar" endi pochta manzili va ism maydonlarida ham yozilmaydi (so'zlarni o'rganish qoidasi bilan bir xil, D-018).

## 1.0.5 — 2026-10-24 (versionCode 6)
### Qo'shildi
- **Emoji paneli:** 1870 ta emoji (Unicode 15.0, fully-qualified, teri rangisiz), 10 ta toifa + "Oxirgilar" (32 ta).
  Ochish — vergulni bosib turish yoki belgilar sahifasidagi 🙂. Android 6+ da ko'rsatilmaydigan emojilar yashiriladi.
  Sozlash ekranida "Oxirgi emojilarni tozalaş". (`EmojiView`, `EmojiData`, `EmojiRecents`, `tools/build_emoji.py`)
- **Xato yozilgan so'zni tuzatish taklifi:** Damerau-Levenshtein 1, klaviatura qo'shniligi bonusi, shaxsiy so'zlar ustun;
  faqat taklif, avtomatik almashtirmaydi; sozlamada o'chirish mumkin. (`Corrector`, D-013…D-016)
- Testlar: `CorrectorTest` (44), `EmojiTest` (65).
### O'zgardi
- Harflar sahifasida vergulning uzoq bosishi endi `;` emas, emoji paneli (`;` belgilar sahifasida bor).
- Belgilar sahifasining pastki qatorida 🙂 tugmasi (bo'sh joy biroz qisqardi).
- `Suggester`: `freq()`, `hasContinuation()`; `PersonalWords`: `count()`.
- Yig'ish: AGP 9.4.0, Gradle 9.6.0, compileSdk/targetSdk 36 (Play Market talabi: 31.08.2026 dan API 36, D-021).
### Tuzatildi
- `SecureFile.write`: Windows'da mavjud fayl ustiga `renameTo` ishlamasdi — saqlash testlari (5 ta) o'tmasdi (D-012).

## 1.0.4 — 2026-10-23 (versionCode 5)
### Qo'shildi
- **Keyingi so'z bashorati:** shaxsiy trigram/bigram → umumiy n-gram (`uz_ngrams.txt`); shaxsiy iboralar (`PersonalPhrases`).
- **Shifrlash:** shaxsiy so'zlar va iboralar AES-256-GCM bilan, kalit Android Keystore'da (`KeystoreCodec`, D-007).
  Keystore ishlamasa diskka hech narsa yozilmaydi — ochiq matnga qaytilmaydi.
- Aqlli tinish belgilari.
### O'zgardi
- 1.0.3 dagi shifrlanmagan `shaxsiy_sozlar.txt` birinchi ishga tushishda shifrlanib ko'chiriladi va o'chiriladi.

## 1.0.3 — 2026-10-23
### Qo'shildi
- **Shaxsiy so'zlar** (`shaxsiy_sozlar.txt`, `no_backup` papkasida, hali shifrlanmagan): ko'p yozilgani birinchi taklif qilinadi.
- **Qo'pol so'zlar filtri:** xeshlangan ro'yxat; bunday so'zlar taklif qilinmaydi, lekin tsenzura yo'q — yozish mumkin (D-008).

## 1.0.2 — 2026-10-23
### Qo'shildi
- **124 ming so'zli lug'at** va so'z takliflari (manbalar README'da, D-009).
  Lug'atning bir qismi uz-hunspell (GPL-3.0) — shu sababli ilova ochiq kodli bo'lishi kerak ([[ROADMAP]]).

## 1.0.1 — 2026-10-23
### Qo'shildi
- English klaviatura (almashtirishsiz); 🌐 aylanishi: O'zbekça → Русский → English.

## 1.0.0 — 2026-10-23
### Qo'shildi
- O'zbek + Rus klaviatura; `sh/ch/o'/g' → ş/ç/ö/ğ` almashtirish (`Engine` = Windows `engine.c`, D-011), ⌫ bilan bekor qilish.
- **INTERNET va boshqa hech qanday ruxsat yo'q** — asosiy qaror (D-001).
- Parol va email maydonlarida almashtirish o'chiq.
### Tuzatildi
- Mustaqil kod tekshiruvidan keyin 6 ta funksional xato: Shift, sekin ilovalarda bekor qilish, `ActivityNotFoundException` va boshqalar.

### Windows 1.0.0 — 2026-10-23 (alohida loyiha, bu repoda yo'q)
- Fonda ishlaydigan klaviatura hook (C, WinAPI): `sh/ch/o'/g' → ş/ç/ö/ğ`, Backspace bilan bekor qilish.
- Parol maydonlarida (UI Automation orqali aniqlanadi) va admin oynalarida ishlamaydi.
- NSIS o'rnatuvchi: admin huquqisiz, `/S` — jim o'rnatish.
