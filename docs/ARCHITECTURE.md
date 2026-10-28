# Arxitektura

Bog'liq: [[DECISIONS]] · [[CHANGELOG]] · [[TESTING]] · [[ROADMAP]]

Klaviatura bitta jarayonda ishlaydi: `AlifboIME` (InputMethodService) va `SetupActivity`. Hech qanday XML layout yo'q —
`KeyboardView`, `CandidateView`, `EmojiView` Canvas'da o'zi chiziladi. Android'ga bog'liq bo'lmagan mantiq
(`Engine`, `TypingLogic`, `Suggester`, `Predictor`, `Corrector`, `PersonalWords`, `PersonalPhrases`, `NgramModel`,
`Blocklist`, `SecureFile`, `EmojiData`, `EmojiRecents`, `Layouts`, `Theme`, `Transliterator`, `Fields`, `UzMorph`, `Suffixes`, `MorphFix`, `TapFilter`, `ErrorModel`,
`Proofreader`, `ProofSession`) oddiy JDK bilan
test qilinadi (`tests/`).

## Ko'rinish (oyna tuzilishi)
```
FrameLayout root (pastdan navigatsiya paneli insets bilan surilgan; fon = mavzu foni)
├── LinearLayout (vertikal)
│   ├── CandidateView   44dp  — [2-taklif] [1-taklif, qalin] [3-taklif]; taklif yo'q bo'lsa — asboblar paneli
│   ├── KeyboardView    4 × 52dp (+ raqamlar qatori 42dp) + 8dp — balandlik barcha sahifalarda bir xil
│   └── EmojiView       (GONE; ochilganda yuqoridagi ikkitasi GONE, balandligi = ikkalasining yig'indisi;
│                        🔍 — panel yopilib, harflar + CandidateView qidiruv qatori)
└── KeyPopupView      — shaffof qatlam: bosilgan harf ko'rinishi va uzoq bosish variantlari oynasi.
                        Takliflar qatori ustiga chiqa olishi uchun alohida; bosishlarni qabul qilmaydi;
                        onMeasure'da 0 qaytaradi (aks holda FrameLayout butun ekranga cho'ziladi).
```
Ranglar — `Theme` (tayyor mavzular + Material You: `system_<palitra>_<ton>` ranglari `getIdentifier` orqali,
android-23 jar bilan kompilyatsiya bo'lishi uchun). Ikonkalar — `Icons` (Canvas'da `Path`, shrift belgilari emas).

### Asboblar paneli va tahrirlash
`CandidateView` taklif bo'lmaganda `onTool(int)`: emoji · tahrirlash (`Layouts.edit()` sahifasi) · bir qo'l rejimi ·
sozlamalar (`SetupActivity`) · yashirish. Tahrirlash sahifasi: strelkalar va Home/End `KeyEvent` sifatida yuboriladi
("Belgilash" yoqilsa — Shift bilan); Hammasi/Nusxa/Kesish/Qo'yish — `InputConnection.performContextMenuAction(android.R.id.*)`.
**Bufer klaviatura tomonidan o'qilmaydi** — buyruqni ilovaning o'zi bajaradi. Parol maydonida Nusxa/Kesiş o'chiq:
`Layouts.disabled(code, password)` — `KeyboardView` xira chizadi va bosishni o'tkazmaydi, `AlifboIME.onKey` ham tekshiradi.
TalkBack: `KeyboardView`/`CandidateView` — `AccessibilityNodeProvider` (har tugma virtual tugun, nomi `Layouts.describe`,
asboblar — `Layouts.TOOL_NAMES`); o'lchamlar va yorliqlar — [[UI-SPEC]].
"Aa" (`TOOL_CONVERT`) → `convertField()`: tanlov bo'lsa `getSelectedText`, aks holda `getExtractedText` (butun maydon) →
`Transliterator.convert` → almashtiriladi, kursor o'girilgan prefiks uzunligiga qo'yiladi. `convOrig` (faqat xotirada) —
keyingi tugma ⌫ bo'lsa va kursor joyida bo'lsa `undoConvert()` asl matnni qaytaradi; boshqa har qanday tugmada tozalanadi. Bo'sh joyda barmoq surilsa —
`onCursor(steps)` (har 9dp — bitta belgi; 14dp chegara — `CursorDrag`, sof klass). Surish rejimida `onCursorDrag(true)` —
takliflar qatorida va bo'sh joy tugmasida `◀ ▶`, har qadamda tebranish; sozlama `space_cursor`. Bir qo'l rejimi: tugmalar kenglikning 84% ida, bo'sh chetda ⇄ va ⤢.
"Aa" bosib turilsa (`onToolLong`) yoki matn allaqachon yangi alifboda bo'lsa (`CONV_SAME`) — `CandidateView.setChoices`:
Tekşiriş · Ўзбекча · (Yangi lotin — faqat bosib turishda) · Eski lotin → `convertField(mode)` → `Transliterator.convert(s, mode, tutuq)` (D-030).
Butun matnni tiklash (1.7.0 F1): `convertField` ikkala tarmoqda `restoreText(orig, mode, cur)` ni chaqiradi. Özbekça faol, lotin
matn (`TextRestorer.mostlyScript`), `TO_NEW`/`TO_OLD` → `convert(orig, TO_NEW)` → `TextRestorer.restore(…, Lang.UZ, lp.skel, model)`
(eski lotin — natija yana `TO_OLD`); Ўзбекча faol, kirill matn, `TO_NEW`/`TO_CYRILLIC` → avval kirillda `restore`, keyin `convert`.
Boshqa holat (ru/en, paket/indeks/n-gram yo'q) — faqat `convert`. `restore`: tokenlash (harf + so'z ichidagi `' ʼ ‘ ’ ʻ`; `. ! ? … \n`
— gap boshi `<s>`, boshqa tinish belgisi — kontekst uziladi, bo'sh joy/defis — davom), nomzodlar = yozilgan kalit +
`SkeletonIndex.exact` (≤ 3, faqat belgi qo'shadi; qo'pol variant yo'q, f=0 kalitga variant ≥ 3, gap o'rtasidagi bosh harfli so'zga
faqat `properForm`; KATTA, < 2 harf, texnik belgi/nuqta yopishgan token, shaxsiy ≥ 2 yoki yashirilgan — tegilmaydi), har zanjir
bo'yicha Viterbi: `ln P(w|prev)` = `count/total` yoki `0.4·(f+1)/Σf`, korpusda uchragan (f > 0) yozilgan shaklga `+ln 5`.
Chiqish: ajratgichlar bayt-bayt, tiklangan so'z `Suggester.matchCase(form, token)` (tutuq — ʼ); `Result.map` — kursor joyi
(o'zgargan so'z ichida — so'z oxiri). Model adapteri (`restoreModel`) faqat o'qiydi: lug'at, n-gram, blocklist (`blockRude`),
shaxsiy so'zlar ("eslab qolish" yoqiq va inkognito emas). Maslahat: `N söz tiklandi · ⌫ — qaytariş`. Yangi o'qish yo'q (D-023
dagi o'sha `getExtractedText`), `learn` chaqirilmaydi, `MAX_CHARS` = 10 000 dan uzun matn — faqat o'girish.
Model adapteri endi `TextRestorer.model(dict, ngrams, lang, block, personal)` — "Aa" (`restoreModel`) va Tekşiriş uchun bitta joy.
**Tekşiriş (2.0 F1, D-057/D-058):** "Aa" tanlovi — `CONV_SAME`: `[Tekşiriş] [Ўзбекча] [Eski]` (`CONVERT_MODES`), bosib turish:
`[Tekşiriş] [Ўзбекча] [Yangi lotin] [Eski]` (`CONVERT_MODES_ALL`); `choiceModes` qaysi biri ochiqligini eslaydi, `CONV_PROOF` → `startProof()`.
`startProof`: `convertField` bilan bir xil shart (`convertTool`, `ic`) va o'qish (tanlov — `getSelectedText`, aks holda `getExtractedText`,
`base = et.startOffset`); `> Proofreader.MAX_CHARS` — `Proofreader.window(text, kursor)` (±5000, so'z kesilmaydi). Fon oqimi `tekşiriş`:
`hold[0]` dan matnni oladi va havolani tashlaydi, D-032 sharti (`KeystoreCodec.status() == 0`, "eslab qolish", inkognito emas) bilan
shaxsiy so'zlar, uz faol — `PackStore.forSpell(EN)` ("taniydi", TTL bilan bo'shaydi) → `Proofreader.check(text, new PackSource(...), cancel)`
→ `main.post`; `proofGen` o'zgargan bo'lsa (bekor, maydon almashdi) natija tashlanadi; ≥ 300 ms — `Tekşirilmoqda…`. Sessiya — `ProofSession`
(faqat masalalar: `found`, o'rin, takliflar; matnning o'zi yo'q). `showProof`: `setSelection(base + start, base + end)`, `proofSelS/E` eslab
qolinadi, `CandidateView.setProof("2/5", found, fixes[0], DiffMarks.marks(...), hasPrev, hasNext)`. `onProof`: PREV/NEXT — yurish, APPLY —
`applyProof(0)` (`beginBatchEdit` → `setSelection` → `getSelectedText(0)` == `found`? → `commitText(fix)` + `session.apply`; aks holda
`Matn özgargan — qayta tekşiriş`), ALTS — `setChoices(fixes)` (`proofAlts`), CLOSE — `endProof(true)`. `breakChain()` — o'rganish zanjiri
uziladi, `learn` chaqirilmaydi. ⌫ darhol tuzatishdan keyin — `undoProof()` (`ProofSession.lastApplied` — hozirgi tuzatish bo'lagi tekshiriladi,
asl bo'lak qaytadi). `onKey` boshida (emoji qidiruvidan keyin): sessiya/tahlil ochiq → ⌫ + `proofUndo` → undo, aks holda `endProof(true)` (biz
belgilagan so'z oxiriga `setSelection(e, e)` — so'z tasodifan o'chmaydi), keyin tugma odatdagidek. `onLongKey`, `onMoreKey`, `onDeleteRepeat`,
`onDeleteSwipe`, `onTool` ham `endProof`; `onUpdateSelection` — tanlov `proofSelS/E` dan farq qilsa (o'z tahririmizdan > 700 ms keyin) yopiladi;
`onStartInputView`, `onFinishInputView`, `onFinishInput`, `onWindowHidden` — `endProof(false)`. `updateSuggestions` sessiya davomida
takliflarni yozmaydi. Yakun — `Tayyor: N tuzatildi, M ötkazildi` (⌫ — oxirgi tuzatish hali qaytadi), xato yo'q — `Xato topilmadi`.
`Proofreader.check` (sof): tokenlar — `SpellLogic.tokens`; 1) RESTORE (uz/uzc; eski alifbo yozuvi lotin so'zlarning ≥ 5% ida bo'lsa — yo'q)
— butun matn `TextRestorer`, har o'zgargan oraliq (`Result.spans/inStart/inEnd/outText`); 2) har token (kesh): MIXED (`fixMixed`) → [yozuvi
til yozuvi bilan bir xil, `SpellLogic.skip` emas; uzc — shu yerda to'xtaydi] TYPO (`spell` = `SpellLogic.checkAll`, uz faol + en yengil faqat
taniydi) → [UNSURE, gap o'rtasida bosh harf emas, ≥ 5 harf, `known`/`wellFormed` emas] MORPH (uz; `MorphFix`, tayyor matnda tahrir faqat
oxirgi `MORPH_LAST` = 2 harfda) → SPLIT (`SpaceSplit`; lug'atda davomi bor — yo'q); 3) JOIN (uz): `t1 t2` orasida aynan bitta bo'sh joy,
`t2 ∈ UzMorph.DETACHED`, `t1` — ≥ 3 harf, faqat harf, KATTA emas, ma'lum, `t1 + t2` ma'lum yoki `Suffixes.wellFormed`; 4) PUNCT — har so'z
oxiri (va keyingi `.`) uchun `PunctHints.find(text[p − 100, p))`, keyingi belgi harf/raqam emas; vergul — faqat aniq bog'lovchi (to'ldirish
emas), defis — raqamlar bilan (`3 sinf` → `3-sinf`), savol — so'z bilan (`bormi.` → `bormi?`); 5) birlashtirish — `KIND_ON`, ustma-ust
tushsa MIXED > RESTORE > TYPO > MORPH > PUNCT > JOIN > SPLIT, `start` tartibi, ≤ 200. Takliflar: `matchCase`, `found` ga teng emas,
takrorsiz, ≤ 3, qo'pol so'z (blocklist; yasalgan shaklda o'zagi ham) — hech qachon. Tezlik: 1000 so'z JDK ~17–35 ms (qizigan).
⌫ dan chapga surish: `KeyboardView` har 24dp da `onDeleteSwipe(words, false)` → `setSelection` (belgilash);
qo'yib yuborilganda `done` → `commitText("")`, 0 so'z — bekor. Matn (≤ 100 belgi) surish boshida bir marta o'qiladi
(`swipeText`, faqat xotirada); parol maydonida ishlamaydi (D-031).
Maslahatlar: `CandidateView.setHint` — takliflar o'rnida, keyingi tugmagacha (`sh → ş · ⌫ — bekor` — `TypingLogic.hint()`,
`Settings.HINTS_LEFT` marta; "Aa" dan keyin `⌫ — asl holiga qaytariş`).
Summa/son so'z bilan (1.4.0): `updateSuggestions` boshida `showNumberWords()` — takliflar shartlari (parol/texnik maydon emas),
harflar va sym/sym2 sahifalarida kursordan oldin 32 belgi → `NumberWords.trailing` (karta, telefon, sana, vaqt, `ali1990` rad
etiladi) → `CandidateView.setNumber(words, label)`. `onNumber(0)` — raqam so'z bilan almashadi (gap boshida `Bir ming…`),
`onNumber(1)` — ` (…) söm [N tiyin]` qo'shiladi. `numAmount` faqat xotirada; hech narsa o'rganilmaydi va saqlanmaydi.
Tillar: uz (yangi alifbo), uzc (`Transliterator.toCyrillic`), ru (jins, ko'plik), en.
Ehtimoliy tegish (1.5.0 F2): `KeyboardView.positionKeys` oxirida harflar sahifasidagi harf tugmalari geometriyasi → `TouchDecoder.setKeys`
(bir qo'l rejimi va `KeySize` bilan; geometriya o'zgarsa siljish tozalanadi). `updateSuggestions` boshida prior tozalanadi, keyin
(`touch_model` yoqiq, `fieldSuggest`, inkognito emas, joylashuv = paket tili) `lp.letters.next(c.prefix, alphabet)` → `setTouchPrior`
(takliflar o'chiq bo'lsa — faqat 5 belgi o'qiladi); `onKey(CHAR)` da darhol `touchPrefix + harf` (≤ 4 harf, xotirada — tez
ikki barmoqli yozishda `onUpdateSelection` kutilmaydi); bo'sh prefiks (taklif tanlandi, kursor ko'chdi) — `touchWordStart()`. `ACTION_DOWN`/`POINTER_DOWN` → `keyAtDown` = `keyAt` + `decoder.resolve`: langar
(markazning 70% eni/bo'yi) ichida — o'sha harf; chetda — argmax [−d²/2σ² + λ·log p] (σ = 0.40, λ = 0.25, qo'shnilar ≤ 1.5 tugma).
Preview, tebranish, variantlar oynasi hal qilingan tugmaga mos; o'sha joyda qimirlash sirpanish emas (`rawDown → decodedDown`),
boshqa tugmaga sirpanish — oddiy `keyAt`. ⌫ bosilsa (`startPress`) — so'z oxirigacha dekoder o'chiq va so'z o'rganilmaydi; bo'sh joy,
Enter, tinish belgisi — `wordBoundary()` (so'z ⌫ siz bo'lsa kutilayotgan ≤ 24 bosish (qator, dx, dy — harfsiz) siljishga qo'shiladi).
Siljish: 4 qator × (n ≤ 800, Σdx, Σdy), faqat xotirada; `learnField` bo'lmasa o'rganilmaydi; yangi maydon (`!restarting`) va
parolda `resetTouch()`. Mantiq — sof `TouchDecoder`/`LetterModel` (testlar, oflayn baholash `tests/TouchEval.java`).
Oson yoziş (1.9.0 F2, `TapFilter`): `onStartInputView` sozlamalar blokida `setLongPress(TapFilter.longPressMs(long_press,
ViewConfiguration.getLongPressTimeout()))`, `setTapFilter(tap_filter && !parol && !texnik)`, `setSound(key_sound)`. `startPress` da
harf tugmasi uchun `tapFilter.drop(harf, uptime, prior, alphabet)`: aynan shu harf < 150 ms oldin qo'yib yuborilgan va
`P(harf | so'z oxiri) < P_MIN` — sakrash (tebranish, ovoz, preview yo'q; `releasePress` da `touchTyped` va `onKey` chaqirilmaydi —
yozilmaydi va o'rganilmaydi). Prior — `setTouchPrior` bergan `LetterModel` ehtimollari; oxirgi yozilgan harfdan keyin yangilanmagan
bo'lsa (`priorSeq == typedSeq`) yoki yo'q bo'lsa (aqlli tegish o'chiq) — `TapFilter.doubleOk` ro'yxati. Har qo'yib yuborishda
`tapFilter.up(harf | 0)`; faqat oxirgi harf va vaqt xotirada, yangi maydonda `reset()`, `setPassword(true)` — filtr o'chadi.
TalkBack `performAction` filtrdan o'tmaydi. Tugma ovozi — `AudioManager.playSoundEffect(FX_KEYPRESS_*, -1)` (API 3, ruxsatsiz),
faqat `RINGER_MODE_NORMAL`. Yuqori kontrast — `Theme.CONTRAST` (`outline`: tugma chegarasi `divider` rangida chiziladi).
Telefon/raqam/sana maydonlari — `Layouts.numpad(PAD_PHONE|PAD_NUMBER|PAD_DATE)` (id `pad`, harflar sahifasi emas).

## Ishga tushish
1. `AlifboIME.onCreate` — sozlamalar va saqlangan til (`Settings.LAYOUT`). Til paketi — `PackStore.INSTANCE.full` orqali.
2. Fon oqimi `uz-lugat` (UI'ni to'xtatmaydi), tartib bilan:
   `KeystoreCodec.get()` → `PersonalWords.get()` → `PersonalPhrases.get()` → `blocklist.txt` → `uz_ngrams.txt` →
   `uz_words.txt` → `emoji.txt` (+ Android 6+ da `Paint.hasGlyph` filtri). Hammasi `volatile` maydonlarga yoziladi;
   yuklanmaguncha klaviatura takliflarsiz ishlayveradi. Emoji paneli ochiq bo'lsa — "Yuklanmoqda…", keyin yangilanadi.
3. `onStartInputView(EditorInfo)` — maydon turi aniqlanadi:
   - `sensitiveField` — parol (matn o'qilmaydi, almashtirish yo'q);
   - `isTechnicalField` — email, URL, filtr, matn bo'lmagan maydonlar (almashtirish va takliflar yo'q);
   - `fieldSuggest` — takliflar mumkin; `learnField` — o'rganish mumkin (+ inkognito, ism, pochta manzili emas);
   - `incognito` — `IME_FLAG_NO_PERSONALIZED_LEARNING` (0x1000000).

## Til paketlari (1.1.0)
```
Lang (o'zgarmas tavsif)              LanguagePack (faol til ma'lumoti, xotirada faqat bittasi)
  id: uz | uzc | ru | en               dict    Suggester   ← <til>_words.txt
  assets fayl nomlari                  ngrams  NgramModel  ← <til>_ngrams.txt
  alphabet, rows, rowShift             block   Blocklist   ← <til>_blocklist.txt (uz: blocklist.txt)
  personalSuffix ("" | uzc | ru | en)  corrector Corrector(lang)
                                       skel    SkeletonIndex ← dict dan quriladi (faqat uz/uzc, yengil paketda yo'q)
                                       suffixes Suffixes   ← uz_suffixes.txt (1.6.0 F1; faqat uz, yengil paketda yo'q)
                                       stems   Suggester  ← dict.subset(f ≥ 20) (1.9.0 F1, MorphFix tezligi; suffixes bor paketda)
  canonical(): kichik harf, ' , ё→е; uz — eski lotin → yangi (boshqa tillarda "she" o'zgarmaydi)
```
- `AlifboIME.loadLanguage(lang)` — fon oqimi `til-<id>`: `PersonalWords/PersonalPhrases.get(dir, codec, suffix)` +
  `LanguagePack.load(lang, assets)`. `wantedLang` — oxirgi so'ralgan til: kech tugagan eski yuklash yangisini bosib ketmaydi.
  Eski paket tashlanadi (GC), eski shaxsiy fayllar oldin saqlanadi.
- `activePack()` — paket joriy tilniki bo'lsagina; yuklanguncha takliflar va o'rganish yo'q.
- O'rganish faqat paketning `block` (qo'pol so'zlar) yuklangan tilda — filtri yo'q tilda hech narsa o'rganilmaydi.
- Shaxsiy fayllar: `shaxsiy_sozlar[_<suffix>].dat`, `shaxsiy_iboralar[_<suffix>].dat` — o'zbek lotin 1.0.x nomida qoladi.
- `Suggester` lug'ati `norm()` (kichik harf, ё→е) tartibida — "еще" lug'atdagi "ещё" ni topadi, ko'rinishda ё qoladi.
- Fayl yo'q til (hali qurilmagan) — paket bo'sh, klaviatura takliflarsiz ishlaydi.
- Qurish: `tools/build_lang.py <til>` — manbalar commit URL + SHA-256 bilan, kesh `tools/.cache/` (gitda yo'q).
  Katta OpenSubtitles fayllaridan faqat boshidagi 40 MB (HTTP Range; xesh — shu qismniki).
- Tuzatish va davomlar: `Lang.contRatio` — 0 (uz, uzc): korpusda uchragan davomi bo'lsa tuzatilmaydi (D-015);
  50 (ru, en): tuzatish davomdan ≥ 50 baravar ko'p ishlatilsa baribir taklif qilinadi (`Suggester.maxContinuationFreq`).
- 🌐: `nextLetters()` — `Lang.ALL` tartibida, `Settings.enabledLangs` dagi keyingi til; maydon ochilganda o'chirilgan
  til tanlangan bo'lsa — keyingi yoqilganiga.
- **Ўзбекча → lotin rejimi** (`Settings.CYR_TO_LAT`): `cyrToLatin()` bosilgan kirill harfni `Transliterator.typed(prev, c, capsLock)`
  bilan lotinga o'giradi (prev — maydondagi 1 belgi); `currentLang()` bu rejimda `Lang.UZ` — takliflar va o'rganish lotin paketida.
  Parol/email/URL/raqam maydonlarida (`fieldConvert` yo'q) rejim ishlamaydi — matn kirillda qoladi.
- O'zbek kirill ma'lumotlari (`tools/lang_uzc.py`): so'zlar — Leipzig kirill korpusi (o'zbekcha bo'laklar: ≥70% so'zi
  hunspell o'zagi/o'zak+qo'shimcha/lotin lug'atida) + uz_UZ_Cyrl o'zaklari; щ/ы li so'zlar — rus (tashlanadi).
  Chastota = korpus soni + lotin chastotasi (kirill → lotin bir ma'noli). N-gram: korpus + lotin n-gramlari ×3
  (faqat bir ma'noli mos so'zlar orqali). Qo'pol so'zlar: lotin manba ro'yxatining barcha kirill variantlari.

## Tizim imlo tekshiruvi (1.3.0, D-032)
```
Boshqa ilova (Telegram, Word…; har qanday klaviatura) ─► tizim TextServicesManager ─► UzSpellCheckerService (bizning jarayon)
  Session.onCreate: getLocale() → Lang (uz*, ru, en; boshqasi — tekshirmaydi); Keystore ishlasa — PersonalWords (faqat count)
  onGetSuggestions / onGetSentenceSuggestionsMultiple (binder oqimlari)
     └─ SpellLogic.tokens(gap) → har so'z: SpellLogic.route(sessiya, so'z) — til YOZUV bo'yicha (D-035): lotin → uz + en,
        kirill → ru → SpellLogic.checkAll(so'z, PackStore.forSpell(til)…, mayFlag) — birortasi tanisa to'g'ri;
        har paketda SpellLogic.check:
          skip (raqam, URL, @, #, QISQARTMA, iPhone, uz'da kirill) → canonical → lug'atda/shaxsiyda? → Corrector 1-masofa
          (chastota ≥ MIN_FREQ, qo'pol so'z yo'q) → nomzod yo'q = to'g'ri
     └─ javob: faqat xato so'zlar (SuggestionsInfo LOOKS_LIKE_TYPO + takliflar); matn hech qayerga yozilmaydi
```
**PackStore** (D-033) — klaviatura va imlo tekshiruvi uchun bitta thread-safe ombor: `full` — klaviaturaning faol tili
(bittasi, D-026); `light` — imlo tekshiruvi uchun boshqa til yoki klaviatura umuman yuklanmagan holat (foydalanuvchi Gboard
bilan yozadi): lug'at + filtr, n-gramsiz, ko'pi bilan 3 ta (LRU: ru + uz + en), 2 daqiqa ishlatilmasa tashlanadi. Klaviatura shu tilni
to'liq yuklasa yengili tashlanadi; klaviatura yopilsa (`onDestroy`) — `dropFull`.

## Ma'lumot oqimi: tugmadan taklifgacha
```
Barmoq ─► KeyboardView.onTouchEvent ─► keyAt() ─► Listener.onKey / onLongKey / onMoreKey / onDeleteRepeat / onCursor
             │ (uzoq bosish 350ms: variantlar oynasi — barmoq surib tanlanadi, qo'yib yuborilganda onMoreKey;
             │  vergulda — emoji paneli; bo'sh joy/🌐 — klaviatura tanlash; ⌫ va strelkalar — 50ms takror)
             ▼
AlifboIME.onKey(Key)
  ├─ harf      → onWordCharTyped() (ownStart: so'zni o'zimiz yoza boshlagan joy)
  │              → TypingLogic.type(editor, ch) → Engine.combine(oldingi, ch) → "s"+"h" ⇒ "ş"
  │                (tutuq: harfdan keyingi ' ⇒ ʼ — TypingLogic, Engine emas)
  │                (undoOrig eslab qolinadi — keyingi ⌫ "sh" ni qaytaradi)
  ├─ tinish    → learnCurrentWord() → PersonalWords.learn + learnPhrase → PersonalPhrases.learn; endChain()
  ├─ bo'sh joy → learnCurrentWord(); ikki marta tez — ". "; taklifdan keyingi avto bo'sh joy ikkilanmaydi
  └─ ⌫         → TypingLogic.backspace (bekor qilish yoki oddiy DEL)
             ▼
InputConnection.commitText ─► ilova ─► onUpdateSelection(...)
  ├─ "o'zimizning" tahrirmi? (400ms ichida, kursor kutilgan joyda) — aks holda zanjir uziladi
  ├─ TypingLogic.onSelectionChanged (kursor ko'chsa — bekor qilish imkoni yo'qoladi)
  └─ updateSuggestions()
             ▼
Predictor.context(getTextBeforeCursor(100))  → prefix, prev1, prev2 ("<s>" — gap boshi, null — vergul va h.k.),
   commaPrev (2.0 F3: prev1 aynan vergulda uzilgan bo'lsa — verguldan oldingi butun so'z; raqam/oyna chetida kesilgan — null)
Predictor.predict(context, 3, shift):
   −1. Transliterator.fixMixed(prefix) — aralash yozuvli so'z (Тoшкент) bo'lsa, tuzatilgani birinchi
   −½. restorations() — apostrofsiz/diakritikasiz so'z (togri → töğri, кандай → қандай; uz/uzc, ≥2 harf) → SkeletonIndex
   0. corrections()  — prefiks ≥3 harf, lug'atda/shaxsiyda yo'q, korpusda uchragan davomi yo'q → Corrector.correct
      (ball ln(1+f) + max(qo'shni tugma 0.7, ErrorModel bonusi ≤ 0.7) — 2.0 F3, faqat tartib; ErrorModel.ON=false — avvalgidek)
      suffixGuard (1.6.0 F1, faqat uz): lug'atda yo'q, lekin o'zak + qo'shimchalar (Suffixes.wellFormed = UzMorph.analyzable:
      jamiyati, sudi) — nomzodlardan faqat skelet juftligi (xayotga → hayotga) va f ≥ SUFFIX_KEEP_FREQ (bizing → bizning) qoladi
   0½. SpaceSplit (1.7.0 F2, spaceSplit) — "o'lik" prefiks (≥ 5, lug'atda yo'q, davomi yo'q, qo'shimchali shakl emas) ikki
      so'zga: "salom qalaysan" (bo'sh o'ringa; boshqa nomzod yo'q — o'rtada); display — har bo'lak o'z ko'rinishida
   0¾. MorphFix (1.9.0 F1, morphFix, faqat uz to'liq paket) — corrections() ichida hisoblanadi, bo'linishdan keyin qo'yiladi:
      lug'atda yo'q, lekin f ≥ 20 o'zak + jadvaldagi zanjir bo'lgan 1-tahrir nomzodi (kitobimdq → kitobimda), ≤ 2 ta, bo'sh
      o'rinlarga; guard, gap o'rtasida bosh harf, KATTA, lug'atda davomi bor (f = 0 ham) — yo'q
   1. PersonalPhrases trigram  2. bigram (usePersonal)  3. NgramModel trigram  4. bigram (16 tagacha davom, 1.5.0)
   5. PersonalWords.suggest(prefix)  6. Suggester.suggest(prefix)
   6½. suffixComplete (1.6.0 F1, faqat uz, contextRank=false): FAQAT bo'sh qolgan o'rinlarga Suffixes.complete —
      lug'atda yo'q o'zak + qo'shimchalar zanjiri (universitetlarimizd → universitetlarimizda); o'zagi qo'pol so'z — yo'q
   [contextRank=true — hozircha O'CHIQ, TESTING "Bashorat sifati 1.5.0": 1–6 o'rniga ContextRanker.rank — nomzodlar havzasi: PersonalPhrases tri/bigram (usePersonal, ≥2 marta), NgramModel
      tri/bigram (16 tagacha davom), Suggester.suggest(prefix, 24), PersonalWords.suggest(prefix); ball =
      stupid backoff (c3/T3 | 0.4·c2/T2 | 0.16·f/U; T — n-gram faylidagi =N) + 2·shaxsiy tri/bi backoff +
      PUNI·son/jami·(1 + RECENCY·e^(−Δ/TAU)) (Δ — PersonalWords "last" soatidan; inkognitoda 0); teng ballda qisqasi, alifbo]
   6¼. (2.0 F3, afterComma, faqat uz/uzc — commaBigrams) prev1 = null, commaPrev bor: shaxsiy bigram (≥2 marta), keyin umumiy
      bigram davomlari (prefiksga mos; uz n-gram generatori vergul orqali bigramni sanaydi — D-051 T4; trigramsiz). Tartibda 1–4
      o'rnida turadi (prev1 = null bo'lgani uchun ular bo'sh), 5–6 dan oldin
   7. prefiks bo'sh va kontekst bo'yicha hech narsa yo'q (vergul, noma'lum so'z) — gap boshi ro'yxati (<s>)
   — har nomzod: prefiksga mos, takrorlanmagan, Blocklist va yashirilganlar filtri; display() — katta-kichik harf
AlifboIME.swapSuggestion() (1.6.0 F2, updateSuggestions oxiri) — noto'g'ri joylashuvda yozilgan so'z: prefiks (yoki bitta
   bo'sh joydan oldingi so'z) faol tilda "o'lik" → LayoutSwap.decide(…, swap_<boshqa yozuvdagi til>) → topilsa o'rtaga (0-element)
   → topilmasa (1.8.0 F1) CrossLang.decide(…, swap_uz | swap_uzc): en/ru rejimida yozilgan o'zbekcha so'z → o'sha yo'l (swapOut)
AlifboIME.punctSuggestion() (1.8.0 F2, swap taklifi yo'q bo'lsa) — PunctHints.find(before, til, lug'at f > 0, punctMuted):
   ", lekin" (aniq bog'lovchi ≥ 4 harf — o'rtada, shu so'zning oddiy taklifi tashlanadi; qisqa/to'ldirish — o'ngda), "?" — o'rtada
DiffMarks.marks(typed, s[i], til) (1.9.0 F3, updateSuggestions oxiri) — typed = joriy prefiks (söz ustida — rec.word());
   swap sloti — swapTyped bilan; prefiks bo'sh (keyingi so'z), emoji va tinish maslahati — belgisiz. Yarim-global Damerau-Levenshtein
   (shown oxiridagi davom bepul; "harf + apostrof/h → bitta harf" — bitta almashtirish), masofa ≤ max(2, n/3)
             ▼
CandidateView.setSuggestions(String[], int[][] marks) — 0-element o'rtada qalin; belgilangan harflar DiffMarks.color(theme)
   rangida + ostida 2dp chiziq; TalkBack: "so'z, özgariş: ö, ğ" (DiffMarks.spoken)
  ├─ bosish        → AlifboIME.onPick: joriy so'z o'chiriladi, "so'z " yoziladi, o'rganiladi (o'zimiz yozgan bo'lsa)
  │                  (almashtirish taklifi — pickSwap: so'z almashadi, o'rganilmaydi, switchTo(til))
  │                  (tinish maslahati — pickPunct: matn oxiri `typed` bo'lsa → `insert`, o'rganilmaydi)
  └─ bosib turish  → onHide: PersonalWords.hide + PersonalPhrases.forget (almashtirish taklifi — faqat sessiyada, swapMuted;
                     tinish maslahati — shu tur sessiya oxirigacha, punctMuted)
```

### Noto'g'ri joylashuvda yozilgan so'z (1.6.0 F2, `LayoutSwap`)
- Faqat boshqa yozuvdagi juft (lotin uz/en ↔ kirill ru/uzc): `ghbdtn` (uz/en) → `привет`, `ыфдщь` (ru) → `salom`,
  `sfylfq` (uz) → `қандай`. Faqat taklif (D-013): bosilsa so'z almashadi va klaviatura o'sha tilga o'tadi (`switchTo`).
- Moslash tugma joyi bo'yicha — `LayoutSwap.grid()` `Layouts` dagi haqiqiy joylashuvdan (harf qatorlari = `Lang.rows`, pastki qator:
  uz `' ş`, ru/uzc `ъ`, en `'`). uz'da klaviatura almashtirgan harflar ikkala yo'l bilan: ş → {ş, sh}, ç → {ç, ch}, ö → {ö, o'}, ğ → {ğ, g'}.
- Boshqa til lug'ati yuklanmaydi (D-026): `LayoutSwap.Words` — `swap_<til>.txt` (top 15 000 so'z, uz 22 000) dan 64-bit FNV-1a
  xeshlar `long[]` (≤ 172 KB/til). Yuklanadi faqat joriy tildan boshqa yozuvdagi yoqilgan tillar (`loadSwapWords`, oqim "almaş",
  ko'pi bilan 2 til); til almashganda keraksizi bo'shatiladi. O'zbek lotin maqsadda ro'yxatda yo'q shakl — o'zak (ro'yxatda) +
  qo'shimchalar bo'lsa ham (`UzMorph.analyzable`, ≥ 5 harf).
- Ishga tushmaydi: faol tilda ma'lum (lug'at yoki shaxsiy ≥ 2) yoki yozilayotganda davomi bor, < 3 harf, KATTA HARF, raqam,
  parol/texnik/inkognito maydon, "Kirillda yozing — lotinda chiqsin" (D-027). Yangi o'qish yo'q (o'sha 100 belgi; `pickSwap` — 64,
  `onPick` bilan bir xil), hech narsa saqlanmaydi.

### Boshqa til rejimida yozilgan o'zbekcha so'z (1.8.0 F1, `CrossLang`)
- Yo'nalishlar faqat o'zbek tiliga qarab (`CrossLang.pair`): en → uz, ru → uzc, ru → uz (`EN_UZ`, `RU_UZC`, `RU_UZ` — CrossEval
  natijasiga qarab o'chiriladigan bayroqlar). uz → en / uzc → ru yo'q — kod almashinuvi gap ichida, bitta so'z uchun til almashtirish noqulay.
- Variantlar (`variants`, ≤ 32, o'zgarishlar soni 0…3 bo'yicha o'sib, chapdan o'ngga): en — `Lang.UZ.canonical(Transliterator.convert(
  lower, TO_NEW))` (sh → ş, o' → ö), noaniq `o → ö`, `g → ğ`, `h ↔ x`; ru → uzc — noaniq `у → ў`, `к → қ`, `г → ғ`, `х → ҳ`
  (`ы`/`щ` — variant yo'q); ru → uz — kirill variantlari (ё saqlangan) → yangi lotin, takrorlar tashlanadi.
- `decide`: LayoutSwap shartlari (faol tilda ma'lum yoki davomi bor, < 3 harf, KATTA, raqam/belgi) + so'z faol til yozuvida bo'lishi
  shart; ro'yxatdagi (`LayoutSwap.Words`) eng kichik daraja, teng — kam o'zgarishli; uz da ro'yxatda yo'q shakl — `UzMorph`
  (≥ 5 harf, faqat ≤ 1 o'zgarishli variant — `MORPH_MAX_FLIPS`); 3 harfli natija — daraja ≤ 2; uzc ko'rsatishda yozilgan ё qaytadi.
- Linguist C1–C2 (2026-10-27): `decide(…, sentenceStart)` — gap o'rtasida bosh harfli so'z va ro'yxatda bosh harfli natija (atoqli ot)
  → null; `localRu` — O'zbekiston ruschasi (`хоким`, `хокимият`, `махалла` ruscha shakllari, `сум`) → null; teng darajada ru → uz —
  kirill yozuvi tabiiy variant (`natural`: `toCyrillic(lotin)` = yozilgan kirill variant; `йук → yöq`); en → uz da bitta tutuq
  (`TUTUQ`): unli + `lmnstzrqdbyvk` + unli (2 joy) va unli + `ntlrs` + ʼ + unli (1 joy), 1 o'zgarish hisoblanadi; `unchanged(typed, r)`
  — natija yozilganning o'zi.
- `AlifboIME`: `loadSwapWords` — `crossScript || CrossLang.pair` (en faol: uz to'plami, ru faol: uzc); `swapSuggestion` — LayoutSwap
  sikli natija bermasa nishon: ru → uzc (yoqiq va `!(cyrToLat && fieldConvert)`), aks holda uz; en → uz; gap boshi —
  `Context.prev1` (yozilayotgan) yoki `prev2` (bo'sh joydan keyin) `<s>`. Natija massivi va holat — umumiy `swapOut` (LayoutSwap bilan
  bayt-bayt bir xil; `unchanged` natija — `middle = false`: o'ngda, emoji bo'lsa chapda, oddiy takliflar o'z o'rnida); `pickSwap`/`onPick`/`onHide` o'zgarishsiz: o'rganilmaydi, til almashadi,
  bosib turish — `swapMuted` (faqat sessiya). Shartlar `swapSuggestion` niki: parol/texnik/inkognito, takliflar o'chiq, D-027 — yo'q.

### Söz ustida tuzatiş (1.7.0 F3, `WordAtCursor`, D-049)
- `updateSuggestions`: takliflar shartlaridan keyin, faqat `learnField && !sensitiveField` va `!afterEmpty` bo'lsa —
  `getTextAfterCursor(WordAtCursor.AFTER_WINDOW = 32)`. Bo'sh qaytsa — `afterEmpty = true` (matn oxirida yozilmoqda, keyingi
  tugmalarda qayta o'qilmaydi; kursor foydalanuvchi tomonidan ko'chsa — `onUpdateSelection` else-tarmog'ida tushiriladi).
- `WordAtCursor.find(before, after)`: `left = Suggester.currentWord(before)` (bo'sh bo'lsa null), `right` — `after` boshidagi
  so'z belgilari (oxiridagi apostroflarsiz), `next` — so'zdan keyingi belgi. `inside()` (o'ng bo'lak bor) — `Predictor.context(
  rec.contextText(before))`: so'z kursor oxirida turgandek (tiklash, tuzatish, davomlar butun so'z bo'yicha); emoji va
  `swapSuggestion` o'tkaziladi. Aqlli tegish — hamon chap bo'lak bo'yicha. `!inside()` — faqat `next` bo'sh joy/tinish bo'lsa.
- `onPick` (swap va emojidan keyin) → `pickRecorrect`: batch ichida before(64)/after(32) qayta o'qiladi, `WordAtCursor.same`
  bo'lmasa — oddiy yo'l; aks holda `deleteSurroundingText(left, right)` + `commitText(word, 1 + skipAfter())` (keyingi bo'sh
  joydan keyin — ikkinchi bo'sh joy yo'q; `selStart` kechikishiga bog'liq emas). O'rganilmaydi, `autoSpace = false`.
- Ishlamaydi: matn oxiri, kursor so'z boshida, belgilangan matn, so'z > 32 harf yoki oyna chegarasida kesilgan, `after == null`,
  parol/ism/manzil/inkognito/texnik maydon, emoji qidiruvi, raqam paneli.

Takliflar faqat: o'zbekcha klaviatura, `fieldSuggest`, sozlama yoqilgan, tanlov yo'q.

### Morfologik tuzatish (1.9.0 F1, `MorphFix`)
- `kitobimdq` → `kitobimda`, `kitoblarimgs` → `kitoblarimga`, `kitpbimda` → `kitobimda`, `yaxşiliq` → `yaxşilik`: lug'atda yo'q, lekin
  to'g'ri tuzilgan shakldagi opechatka. Faqat taklif (D-013), faqat uz to'liq paketda; tanlash va o'rganish — oddiy tuzatish yo'li.
- Nomzodlar — `Corrector` ning 1-tahrirlari (o'sha alifbo, qo'shni tugma bonusi); qabul: lug'atda yo'q, `UzMorph.stemAt` bo'yicha
  f ≥ 20 o'zak + to'g'ri zanjir (yagona qoidalar manbai — imlo, `Suffixes` bilan bir xil) va zanjir `uz_suffixes.txt` jadvalida.
  Ball (noisy-channel, Sirts 2012): ln(1 + o'zak f) + ln(1 + zanjir sanog'i) − 1 + qo'shni tugma / k↔q, g↔ğ, h↔x bonusi (0.7).
- 1-bosqich — tahrir faqat eng qisqa f ≥ 20 o'zak oxiridan (`stemEnd` − 1) o'ngda; bo'sh bo'lsa va so'z ≤ 14 harf — 2-bosqich
  (o'zak ichida). Tezlik: chapdagi o'zak nuqtalari kalit uchun bir marta, o'ngdagilari faqat `LanguagePack.stems` (lug'atning f ≥ 20
  qismi, ~3.5 ming so'z; `MorphFix.Lex.frequent`) da shu bosh bilan so'z bo'lsa — bosh oralig'i kalit boshidan harfma-harf
  toraytiriladi (`Suggester.narrow/exact`). Tezlatmalar (1.9.0 F1 tester topilmasi, natija aynan bir xil — `MorphFixTest`, dump):
  zanjir jadvalda yo'q va o'zak < 1000 bo'lsa `UzMorph.stemAt` chaqirilmaydi; nomzod top-n ga (ball, keyin alifbo — Corrector
  saralashi) kira olmasa tahlil qilinmaydi; `Suffixes.count` — xesh jadval; `UzMorph.chain` qo'shimcha boshi yo'q bo'lakni sinamaydi.
  `predict` (MorphFix yo'li) p95 JDK 1.1–2.1 → ~0.8 ms (TESTING.md: -Xint / C1).
- `Predictor.corrections` oxirida (`morphFix && uz && sfx && !guard`, gap o'rtasida bosh harf emas, KATTA emas, lug'atda davomi yo'q),
  `predict` ularni `SpaceSplit` takliflaridan keyin qo'yadi. `Suggester.find` faqat `lowerBound` o'rnini tekshiradi (lug'at
  norm tartibida — `MorphFixTest` 4 til faylini tekshiradi) va qidiruvni ikki harfli bosh indeksi oralig'ida boshlaydi (12–24 KB har lug'atga);
  `Corrector` qo'shni tugma jadvali oldindan hisoblanadi. `nextLetters`/`hasPrefixFreq`/`subset`/`narrow` — MorphFix uchun.

### Aqlli tuzatish tartibi va verguldan keyin (2.0 F3, `ErrorModel`, `Predictor.Context.commaPrev`)
- `ErrorModel` (holatsiz, Android'siz): `sub(lang, a, b)` — nomzoddagi a o'rniga b (uz q↔k i↔e o↔u; uzc и↔е о↔у; ru е↔и а↔о;
  en a↔e e↔i a↔i), `del(lang, cand, pos)` / `ins(lang, key, pos)` — tushgan/ortiqcha harf (qo'shaloq harfning bittasi, n dan keyingi g,
  ru ь). Skelet juftlari (x/h, ö/o, у/ў, к/қ…) — `SkeletonIndex`da, takrorlanmaydi. 6 konstanta (barchasi 0.7 — `ErrorEval` dev
  panjarasi, qo'shni tugma bonusidan oshmaydi).
- `Corrector.candidates(key, n, scorer)` — har tahrir yo'lida `max(qo'shni tugma, ErrorModel)` (o'chirish — `ins`, qo'shish — `del`,
  almashtirish — `sub`, o'rin almashuvi — 0). Oraliqli `candidates(…, from, to)` (MorphFix) — ErrorModel'siz: `MorphFix.Window`
  yakuniy ballni o'zi takrorlab kesadi, bonus qo'shilsa kesish noto'g'ri bo'lardi. Tuzatish chiqish sharti `Predictor.corrections`
  da (ErrorModel'dan oldin) — lug'atdagi so'z tuzatilmasligi tuzilishi bo'yicha saqlanadi. `SpellLogic` ham shu tartibni oladi
  (belgilash sharti — o'zgarmagan, SpellEval aynan bir xil).
- `Predictor.context`: birinchi so'z qidiruvi vergulda to'xtasa `commaPrev = wordBefore(…)` (bo'sh joy/qo'shtirnoqni o'tkazib, butun so'z;
  raqam yoki raqamga yopishgan so'z, oyna chetida kesilgan — null). `prev1 = null` saqlanadi — tiklash, gap boshi, emoji qoidalari
  o'zgarmaydi. `predict` da `prev1 == null && commaPrev != null && afterComma && commaBigrams()` — shaxsiy, keyin umumiy bigram
  (`take` — prefiks, qo'pol/yashirilgan filtri), keyin mavjud gap boshi ro'yxati. ru/en — o'chiq (n-gramida har bo'lak boshi `<s>`).

### Surib yoziş — 1-bosqich, beta (2.0 F2, `GestureDecoder`, D-058)
- `KeyboardView`: `ACTION_DOWN` harf tugmasida (sozlama, harflar sahifasi, parol emas, TalkBack o'chiq, `gesture.readyFor(layout.id)`)
  — nuqtalar `float[512]` ga (tarixiy nuqtalar bilan; to'lsa — har ikkinchisi). `ACTION_MOVE` da variantlar oynasidan keyin, ⌫/böşliq
  tarmoqlaridan oldin `moveGesture`: barmoq ≥ 0.8 eni uzoqlashgach `isGesture` → `gestureActive` (uzoq bosish bekor, ko'rinish yashiriladi,
  sirpanish/TouchDecoder/TapFilter chetda). `ACTION_UP` → `finishGesture` → `Listener.onGesture(xs, ys, n)` (nusxa; keyin nolga), iz
  200 ms so'nadi, so'ng `dropGesture` massivni nolga to'ldiradi. `POINTER_DOWN` surish paytida — bekor. Uzoq bosish/⌫ dan surish/böşliqda
  kursor `longFired` qo'ysa — iz tashlanadi. Sozlama o'chiq — barcha yangi tarmoqlar no-op. Geometriya: `positionKeys` → `updateGestureKeys`
  (harflar + tutuq/apostrof tugmasi, `GestureDecoder.gestureKey`).
- `GestureDecoder` (Android'siz): `setKeys` (o'zgarmas nusxa, `volatile`), `setLexicon(Lexicon, Lang)` fonda — so'z → harf ketma-ketligi
  (qo'shni bir xil harf bitta; uz — ş/ç/ö/ğ li so'zga ikkinchi yozuv s+h, c+h, o+', g+'), `(birinchi << 16 | oxirgi harf)` → `int[]`
  chelaklari (geometriyaga bog'liq emas). `decode`: iz tugma eni birligida, N = 32 nuqta; boshi (`START_R` 1.0) va oxiri (`END_R` 1.2)
  yaqinidagi ≤ 4 tugma × ≤ 4 → chelaklar; shablon ish vaqtida (tugmasi yo'q harf — nomzod emas; ъ → ь tugmasi), uzunlik ±45% + 1 eni;
  joylashuv `d_l` (> `MAX_LOC` 1.6 — rad), shakl `d_s` (markaz + max(en, bo'y)), boshi/oxiri `d₀, d₁`; ball =
  `−d_s²/2σs² − d_l²/2σl² − (d₀² + d₁²)/2σe² + LM_W · logPrior` (σs 0.20, σl 0.35, σe 0.60, LM_W 0.35 — `GestureEval` dev); geometriya
  balli eng yomon top-k dan past bo'lsa LM chaqirilmaydi (logPrior ≤ 0). Top-k so'z bo'yicha takrorsiz.
- `GestureDecoder.fromPack(dict, ngrams, block, VOCAB)` — `Suggester.topByFreq` (yangi, faqat qo'shish; `wordAt`), qo'pol so'zlar
  sozlamadan qat'i nazar va < 2 harfli — yo'q; `logPrior` = ln(count/total) bigram, yo'q — ln(0.4 · freq/jami) (stupid backoff).
- `AlifboIME`: `startGesture` (`onStartInputView`: `Settings.GESTURE && fieldSuggest && !TalkBack`; o'chiq — lug'at tashlanadi),
  `gestureLexicon` (paket yuklanganda, fon oqimi), `onGesture` (kontekst — o'sha `Predictor.WINDOW`; `learnCurrentWord` — oldingi so'z;
  commit; `ownStart` — so'z chegarasida odatdagi `learnCurrentWord` o'rganadi), `pickGesture` (muqobil), `undoGesture` (`onKey` ⌫,
  `undoConvert` dan keyin), `updateSuggestions` boshida surilgan so'z oxirida — muqobillar. Holat (`gestureWord/Lead/Top/End/Alts`) —
  faqat xotirada, kursor ketganda, maydon almashganda tashlanadi.

### Tushib qolgan bo'sh joy (1.7.0 F2, `SpaceSplit`)
- `salomqalaysan` → `salom qalaysan`, böşliq o'rniga qo'shni harf ham (`salombqalaysan`; uz/en `cvbnm`, ru `смитьб`, uzc `смить` —
  `Layouts` dagi böşliq oralig'i, test bilan). Faqat taklif (D-013): tanlansa `onPick` "salom qalaysan " yozadi; ikki so'zli
  taklif **o'rganilmaydi** (`AlifboIME.onPick`: `mine` sharti `word.indexOf(' ') < 0`) — shaxsiy lug'atga bo'sh joyli "so'z" tushmaydi.
- Qachon: `Predictor.splittable` — prefiks ≥ 5 harf, faqat harf/apostrof, lug'atda yo'q, korpusda uchragan davomi yo'q, shaxsiy
  < 2 marta, uz'da qo'shimchali shakl emas (tugagan yoki yozilayotgan), BUTUNLAY KATTA emas, gap o'rtasida bosh harf bilan emas.
  Tuzatish va tiklashdan keyin (bo'sh qolgan o'ringa).
- Bo'linish (`SpaceSplit.splits`): bo'laklar ≥ 2 harf; chastota million so'zga (`Predictor` adapteri — tillar lug'ati turli
  korpusdan); qabul — umumiy bigram "chap o'ng" bor **yoki** ikkala bo'lak ≥ `minFreq(til)` (uz 5, uzc 2, ru 10, en 2) va ≥ 3 harf;
  yasama so'z chegarasi rad (chap + o'ngning 2 harfi lug'atdagi so'z boshi: `sovrin|dorlar`, `пере|прыгнул`). Qo'pol/yashirilgan
  bo'lak — yo'q. Yangi o'qish va saqlash yo'q (o'sha 100 belgilik `Context`), yangi assets yo'q.

### Tinish va imlo maslahati (1.8.0 F2, `PunctHints`)
- Sof klass (Android'siz, holatsiz): `find(before, lang, dict, muted)` → `Hint {kind, shown, typed, insert, middle}` yoki null.
  Faqat taklif (D-013): bosilsa `pickPunct` batch ichida 64 belgini qayta o'qiydi, oxiri `typed` bo'lsa — `deleteSurroundingText(typed)`
  + `commitText(insert)`; `autoSpace = insert` bo'sh joy bilan tugasa, `?` dan keyin — gap boshi (bosh harf). O'rganish: faqat
  vergul maslahatidagi bog'lovchi, foydalanuvchi o'zi yozgan bo'lsa (`!tainted && typedByUser`, tahrirdan oldin) va `canLearn &&
  !neverLearn` — `personal.learn(so'z, false)` + `learnPhrase` (vergul oldingi kontekstni uzadi — `endChain(false)`, zanjir shu
  so'zdan davom etadi); defis/savol — o'rganilmaydi.
- **A. Vergul** (uz/uzc/ru): `bordim lekin` → `, lekin` (`typed " lekin"`, `insert ", lekin "`). Ro'yxatlar PunctEval dan (har so'z
  P ≥ 90%): uz `lekin ammo biroq çunki balki`, uzc — kirill shakllari, ru `но а чтобы потому если который(…)`, en — bo'sh. Tetik: prefiks
  oldida aynan bitta bo'sh joy/NBSP, undan oldin harf/raqam yoki `» " ” ) ’`, `Predictor.context(before).prev1` ≠ null/`<s>`, prev1
  `NO_COMMA_*` (va, yoki, ham; и, или, даже, только, predloglar) yoki bog'lovchi emas; uz/uzc — prev1 olmosh (`PRONOUN_*`: men sen siz
  u biz ular bu şu öşa sizlar — `Sen lekin` yuklama) emas (`balki` dan tashqari); `balki` — faqat joriy gapda `nafaqat` yoki oldingi
  3 so'zda `emas` (`balkiOk`). To'ldirish — ≥ 3 harf, ro'yxatda aynan bitta
  davom, prefiks lug'atda **chastotali** so'z emas (adapter `freq > 0`; `NO_COMPLETE`: biroq, потому). Aniq so'z yozilganicha qoladi,
  to'ldirishda — bosh harf moslanadi.
- **C. Savol** (uz, uzc; `QUESTION_ON`, `QUESTION_UZC_ON`): matn oxiri `<so'z>.` yoki `<so'z>. `, so'z ≥ 5 harf, `-mi` bilan tugaydi,
  `so'z − mi` lug'atda (f > 0) va shaxs/zamon qo'shimchasi bilan tugaydi (`kelasan-mi`, `keldi-mi`, `kelgan-mi`; `ismi`, `xodimi` —
  yo'q); yopiq ro'yxat (`CLOSED_*`: bormi, emasmi, kerakmi, mumkinmi, maylimi, töğrimi, rostmi, şundaymi, şunaqami, yaxşimi, köpmi);
  `yöqmi` — joriy gapda `yoki` yo'q va oldingi so'z `-mi` siz; `-misiz/-misan/-misizlar` — `mi` dan oldingi o'zak lug'atda.
- **B. Defis** (`2026 yil` → `2026-yil`, uz/uzc) — **yoqiq** (linguist P3: amaldagi imlo qoidasi): yil (1000–2100), 12 oy (1–31) —
  o'rtada; sinf (1–11), kurs (1–6), asr (1–21), modda, band — o'ngda (jadvalda `:o`). Sanoq son bilan ham keladigan so'zlar
  (`daraja, örin, guruh, bosqiç, bob, qavat, maktab`) — jadvalda yo'q.
- Ustuvorlik: emoji qidiruvi > tanlov > maslahat > raqam > swap > **tinish** > takliflar; söz ustida tuzatiş (`rec`) va kursordan keyin
  matn bor holatda — yo'q; kursordan keyingi belgi harf/raqam bo'lsa (`afterOk` — o'sha 32 belgilik o'qishdan; ≥ 32 harfli yopishgan
  so'zda `rec` null) — vergul/defis yo'q, savol (faqat "." almashadi) — bor. Ishlamaydi: takliflar o'chiq, parol/texnik maydon (`fieldSuggest`), inkognito/ism/manzil (`!learnField` —
  u yerda kursordan keyingi matn tekshirilmaydi, swap bilan bir xil), D-027 rejimi, belgilar sahifasi.
- Maxfiylik: yangi o'qish yo'q (o'sha ≤ 100 belgi; `pickPunct` — 64, `onPick` bilan bir xil), saqlash yo'q; `punctMuted` (bosib turish
  — tur bo'yicha) faqat xotirada, `onStartInputView` da tozalanadi (`restarting` bo'lsa — yo'q: maydon qayta ulandi). `find` o'rtacha ~0.002 ms, p95 < 0.01 ms.

## Emoji oqimi
`,` bosib turish (alt = `Layouts.EMOJI_HINT`) yoki sym sahifadagi `EMOJI` tugmasi → `showEmoji()` →
`EmojiView.setData(emojis, recentEmojis())` → tab/to'r → `onEmoji(e)`: `learnCurrentWord()` (so'z tugaydi),
`endChain(false)`, `expectJump=true` (ZWJ emojilar uzun), `TypingLogic.typeText`, `canRememberEmoji()` bo'lsa
`EmojiRecents.add` → SharedPreferences. `ABC` → `showKeyboard()`; bo'sh joy va ⌫ — oddiy `onKey`.

**Emoji taklifi (1.4.0, F2).** `updateSuggestions()` oxirida `predict()` dan keyin `Predictor.emojiFor(c)`: so'z = yozilayotgan
prefiks (kalit ≥ 4 harf va lug'atdagi davomlari undan ≥ 2 baravar kam — `maktab`→`maktabga` yozilayotganda emoji chiqib-
yo'qolmasin) yoki matn oxiri aynan `so'z + bitta bo'sh joy` bo'lsa (`Context.oneSpaceAfterPrev`) oldingi so'z (≥ 2 harf);
kalit = `lang.canonical` (Ўзбекча — avval `Transliterator.convert`, keyin `Lang.UZ.canonical`); qo'pol/yashirilgan so'z — yo'q.
`EmojiKeywords.lookup(kalit, 1, emojiFilter, oxirgilar)` — yaqinda ishlatilgan emoji ustun, `Paint.hasGlyph` filtri
(emoji ro'yxati yuklanmagan bo'lsa taklif yo'q). Topilsa — 3-o'rin (o'ng) almashadi. Bosilsa `onPick` → `pickEmoji`:
so'z bo'lsa `learnCurrentWord()` + `" " + emoji`, aks holda faqat emoji; emoji o'rganilmaydi, "oxirgilar"ga — `canRememberEmoji()`
bilan (onEmoji bilan bir xil). `onHide` emojini e'tiborsiz qoldiradi. Alohida sozlama yo'q — "Takliflar" o'chsa emoji ham yo'q.
Jadval `LanguagePack.load` da ixtiyoriy yuklanadi (`loadLight` — yo'q).

**Emoji qidiruvi (1.6.0 F3).** `EmojiView` pastki qatoridagi 🔍 → `onEmojiKey(EmojiView.SEARCH)` → `startEmojiSearch()`:
`emojiQuery = new StringBuilder()` (faqat xotirada), `showKeyboard()` + `backToLetters()`, Shift o'chiq, tegish priori `null`,
tegish siljishi o'rganilmaydi (`setTouch(touchOn, false)`). Shu paytda:
- `onKey` — `Layouts.disabled` dan keyin darhol `emojiSearchKey(key)` va `return`: `InputConnection`, `TypingLogic`, o'rganish
  zanjiri chaqirilmaydi. `onMoreKey` (ş, é) ham so'zga; `onDeleteRepeat` — so'z belgisi; `onDeleteSwipe`, `onCursor`,
  `onCursorDrag` — e'tiborsiz; `onLongKey` vergul — emoji paneli.
- `updateSuggestions()` boshida `refreshEmojiSearch()` va `return` — kursordan oldingi matn o'qilmaydi:
  `EmojiSearch.search(activePack().emojiKw, EmojiSearch.normalize(so'z, currentLang()), 6, emojiFilter, oxirgilar)` →
  `CandidateView.setEmojiSearch(so'z, natija)` (ustuvorlik: qidiruv > tanlov > maslahat > raqam > takliflar > asboblar).
- `onEmojiSearchPick(e)` → mavjud `onEmoji(e)` (D-018); `onEmojiSearchClose()` / bo'sh so'zda ⌫ → `endEmojiSearch(true)` →
  emoji paneli; Enter → `endEmojiSearch(false)` → harflar. `onStartInputView`/`onFinishInputView` — `emojiQuery = null`.
`EmojiSearch` — Android'siz sof klass (`normalize`, `fold`, `search`), `EmojiKeywords.lowerBound` bilan. Jadval — alohida
`assets/emoji_search_<til>.txt` (`AlifboIME.loadSearchKw`, fonda, faqat qidiruv ochiq paytda xotirada; yuklanguncha —
`activePack().emojiKw`). Takliflar qatori eski `emoji_kw_*` ni ishlatadi.

## Saqlash va shifrlash
```
PersonalWords/PersonalPhrases.save()  (dirty ≥ 20/30 bo'lsa yoki maydon yopilganda)
   └─ snapshot() → matn
      └─ SecureFile.writeAsync (bitta fon oqimi "shaxsiy-saqlash", navbat)
           └─ Codec.encode → "<fayl>.tmp" ga yozish + fsync → rename (Windows'da: o'chirib qayta rename)
Codec:
   API ≥ 23: KeystoreCodec — AES-256-GCM, kalit "yangi_alifbo_shaxsiy_v1" AndroidKeyStore'da, ilovadan chiqmaydi
   API 21–22: SecureFile.PLAIN — shifrsiz (lekin no_backup papkasida)
```
- Keystore xato bersa: `encode` xato → fayl yozilmaydi, ma'lumot faqat xotirada (ochiq matnga qaytilmaydi).
- Fayl bor, lekin o'qilmadi → `loadFailed=true` → u fayl ustidan yozilmaydi (keyin kalit qaytsa ma'lumot joyida).
- `clear()` → `generation++` (eski zanjirlar va kech kelgan "yozilmadi" xabarlari e'tiborsiz) → `flush()` → fayl o'chadi.
- 1.0.3 dagi shifrlanmagan `shaxsiy_sozlar.txt` birinchi ishga tushishda shifrlab ko'chiriladi va o'chiriladi.
- `SetupActivity` `KeystoreCodec.status()` ni ko'rsatadi: 0 — shifrlangan, 1 — Android 5, 2 — Keystore ishlamayapti.

### Klaviatura nimani biladi (1.8.0 F3, `LearnedList`)
```
SetupActivity "Eslab qoliş" → Köriş → chooseView (fon "sozlash-köriş": har til sonlari) → showLearned(lang)
   └─ fon oqimi: PersonalWords.get(dir, codec, suffix).items()/hiddenList()/loadFailed(), PersonalPhrases.get(…).items(20000)
      └─ runOnUiThread: AlertDialog (FLAG_SECURE show() dan oldin) — EditText "Qidiriş" + ListView (bo'lim sarlavhalari)
         └─ TextWatcher → 150 ms → LearnedList.build(words, phrases, hidden, filter, lang)  (asosiy oqim, 23 000 yozuv JDK ≤ 300 ms)
element → tasdiq (FLAG_SECURE) → applyLearned:
   söz      → PersonalWords.remove(key) → save(); PersonalPhrases.forget(key) → save()  (ibora fayli o'qilmagan bo'lsa — tegilmaydi)
   ibora    → PersonalPhrases.remove(ctx, word) → save()
   yaşirin  → PersonalWords.unhide(key) → save()
   → showLearned qayta (fon), refresh()
onPause / onStop / oyna yopilishi → closeLearned(): oynalar dismiss, ro'yxatlar null, learnedSeq++ (kech kelgan fon natijasi tashlanadi)
```
- Yangi o'qish yoki saqlash yo'q: klaviatura bilan **bitta nusxa** (`get()` — bir jarayon, `instances` xaritasi). Shuning uchun
  o'chirish klaviatura takliflarida darhol ko'rinadi va IME eski nusxani qayta yozib yubormaydi (tozalash tugmasi bilan bir xil usul).
- `remove`/`unhide` — `loadFailed` holatida `false` (hech narsa o'zgarmaydi), oynada "Fayl öqilmadi — öçiriş mumkin emas".
  Saqlash — mavjud `save()` (atomar, `KeystoreCodec`; Keystore ishlamasa yozilmaydi).
- Qidiruv maydoni: `TYPE_TEXT_VARIATION_FILTER | NO_SUGGESTIONS` + `IME_FLAG_NO_PERSONALIZED_LEARNING` — qidiruv so'zi o'rganilmaydi.
- Log, eksport, ulashish, nusxa (`ClipboardManager`) yo'q; ro'yxat elementlarining matni tanlanmaydi.

## Fayl formatlari
| Fayl | Joyi | Format |
|---|---|---|
| `uz_words.txt` | assets | `so'z<TAB>chastota`, kichik harf bo'yicha alifbo tartibida; atoqli ot bosh harf bilan; chastota 0 — faqat imlo lug'atidan |
| `uz_ngrams.txt` | assets | `kontekst<TAB>=N so'z:soni so'z:soni …` — `=N` kontekst jami soni (1.5.0; yo'q bo'lsa — saqlangan sonlar yig'indisi, eski ilova `:` siz tokenni o'tkazib yuboradi); eng chastotali 5000 kontekstda 16 tagacha davom, qolganlarida 8; kontekst `<s>`, `so'z` yoki `so'z1 so'z2`; kichik harf |
| `blocklist.txt` | assets | `p <xesh>` (prefiks) yoki `e <xesh>` (aynan); xesh = SHA-1(`"ya1:" + so'z`) ning birinchi 16 hex belgisi |
| `emoji.txt` | assets | `# izoh`, `@toifa` qatori, keyingi qatorda emojilar bo'sh joy bilan (CLDR tartibi) |
| `emoji_search_{uz,ru,en}.txt` | assets | `emoji_kw` formati, 1–6 emoji; qidiruv uchun — chastota filtrisiz + `tools/emoji_search_extra_*` (`tools/build_emoji_search.py`) |
| `emoji_kw_{uz,ru,en}.txt` | assets | `# manba` + `kalit<TAB>e1 e2 e3` (1–3 emoji), kalit `Lang.canonical` ko'rinishida, `String.compareTo` tartibida; uzc uz faylini ishlatadi (`tools/build_emoji_kw.py`) |
| `swap_{uz,uzc,ru,en}.txt` | assets | `# manba sha256` + front coding: `<umumiy prefiks uzunligi><qolgan qism><daraja>`; kalit `Lang.canonical`, `String.compareTo` tartibida; daraja `0`–`9` (chastota o'nligi), `A`–`J` — xuddi shu, lekin bosh harfli shakl; `tools/build_swap_words.py` (lug'atdan, o'z blocklist'i bilan) |
| `{uz,uzc,ru,en}_letters.txt` | assets | `# manba` + `kontekst<TAB>c:soni …` (`_` — unigram, `^` — so'z boshi, kontekst ≤ 4 belgi; sonlar kontekst ichida ~1000/~100 ga keltirilgan), ≤ 80 KB; `tools/build_letter_lm.py` (lug'atdan) |
| `shaxsiy_sozlar.dat` | no_backup | shifrlangan; ichida: `v1<TAB>clock`, `h<TAB>kalit`, `w<TAB>kalit<TAB>shakl<TAB>soni<TAB>mid<TAB>cap<TAB>last` |
| `shaxsiy_iboralar.dat` | no_backup | shifrlangan; ichida: `v1<TAB>clock`, `kontekst<TAB>so'z<TAB>soni<TAB>last` |
| shifr konteyneri | — | `"YAE1"` + IV (12 bayt) + shifrmatn + GCM teg (128 bit). `YAE1` siz — eski shifrsiz fayl |
| `sozlamalar` | SharedPreferences | `auto_convert, backspace_undo, auto_caps, haptics, layout, suggest, learn, block_rude, learn_phrases, double_space, correct, tutuq, space_cursor, touch_model` (ha/yo'q, til), `hints_left` (son), `emoji_recent` (emojilar bo'sh joy bilan) |

**Kalit (key):** `PersonalWords.key(w)` — kichik harf + barcha apostroflar `'` ga. Alifbo o'zgartirilmaydi
(maydondagi matn allaqachon yangi alifboda). `Blocklist.canonical` esa eski alifboni ham yangisiga o'giradi.

## Muhim konstantalar
| Nima | Qiymat | Joyi |
|---|---|---|
| Shaxsiy so'zlar | max 3000, taklif uchun ≥2 marta (lug'atda bo'lsa 1), uzunlik 2–24 | `PersonalWords` |
| Shaxsiy iboralar | max 20000, taklif uchun ≥2 marta | `PersonalPhrases` |
| Kontekst oynasi | kursordan oldin 100 belgi; keyin — 32 (faqat söz ustida tuzatiş, matn oxirida o'qilmaydi) | `Predictor.WINDOW`, `WordAtCursor.AFTER_WINDOW` |
| Söz ustida tuzatiş | so'z ≤ 32 harf (`MAX_WORD`), chap bo'lak bo'sh emas | `WordAtCursor` |
| Tuzatish | ≥3 harf, masofa 1, qo'shni harf bonusi 0.7, shaxsiy +100 | `Corrector`, `Predictor` |
| Xato modeli (2.0 F3) | juftlar bonusi 0.7 (≤ qo'shni harf bonusi; `SUB_PHON`, `DOUBLE`, `NG`, `RU_VOWEL`, `RU_SOFT`, `EN_VOWEL`), faqat tartib | `ErrorModel` (ErrorEval dev bilan sozlangan) |
| Verguldan keyin (2.0 F3) | verguldan oldingi so'z bigrami (shaxsiy ≥ 2), trigramsiz, faqat uz/uzc | `Predictor.afterComma`, `commaBigrams` |
| Morfologik tuzatish | kalit ≥ 5 harf, o'zak f ≥ 20, zanjir jadvalda, ≤ 2 taklif, 2-bosqich ≤ 14 harf, k/q g/ğ h/x bonusi 0.7 | `MorphFix` (MorphFixEval bilan sozlangan) |
| Apostrofsiz tiklash | ≥2 harf, variant ≥ 5× yozilgan shakldan (to'ldirishda lug'atdagi shakldan 20×), bigram ×5, ≤ 2 aniq variant | `Predictor.RESTORE_*`, `SkeletonIndex` |
| Tushib qolgan bo'sh joy | so'z ≥ 5, bo'lak ≥ 2 (2 harfli — faqat bigram bilan), ≤ 2 taklif; bigramsiz bo'lak ≥ uz 5 / uzc 2 / ru 10 / en 2 (million so'zga) | `SpaceSplit` (SpaceEval bilan sozlangan) |
| Noto'g'ri joylashuv | ≥ 3 harf (moslangan), ≤ 8 nomzod, top 15 000 so'z (uz 22 000), uz o'zak+qo'shimcha ≥ 5 harf | `LayoutSwap` |
| Boshqa til rejimidagi o'zbekcha so'z | ≥ 3 harf, ≤ 32 variant, ≤ 3 o'zgarish, uz o'zak+qo'shimcha — ≥ 5 harf va ≤ 1 o'zgarish; 3 harfli — daraja ≤ 2 | `CrossLang` (CrossEval bilan tekshirilgan) |
| Qo'shimchali shakllar | kalit ≥ 4 harf, o'zak ≥ 3 harf (fe'l — `SHORT_VERB`) va f ≥ 3, ≤ 3 o'zak, natija ≤ 24 harf; jadval: o'zak f ≥ 20, sanoq ≥ 3; to'g'ri shaklga ham tuzatish — nomzod f ≥ 100 | `Suffixes`, `Predictor.SUFFIX_KEEP_FREQ` (SuffixEval bilan sozlangan) |
| Oxirgi emojilar | 32 | `EmojiRecents.MAX` |
| Uzoq bosish / ⌫ takrori | 350 ms (Avto: tizim > 500 ms bo'lsa — tizim qiymati ≤ 1500; yoki 350/600/900) / boshlanishi max(380, uzoq bosish + 30), tezligi 50 ms (uzoq bosish ≥ 600 — 100 ms); taklifni yashirish 600 ms, asbob 450 ms (`holdMs`: uzoq bosishdan qisqa emas; emoji ⌫ takrori — klaviaturadagi bilan bir xil) | `TapFilter`, `KeyboardView`, `CandidateView` |
| Sakrovchi tegish filtri | oyna 150 ms, P_MIN = 0.05 (TapEval bilan tanlangan); "o'sha joy" — dekoderdan oldin xom tugma yoki nuqta ≤ NEAR = 0.5 tugma eni; prior yo'q — `DOUBLE_*` ro'yxatlari (lug'atdagi so'zlarning ≥ 0.1% ida qo'shaloq) | `TapFilter` |
| Aqlli tegish | langar 70%, σ = 0.40, λ = 0.25, qo'shnilar ≤ 1.5 tugma; siljish n ≤ 800 (+50), nolga tortish 20, kutish ≤ 24 bosish | `TouchDecoder` (TouchEval bilan sozlangan) |

## Lug'atlar qanday yaratiladi
`tools/build_all.sh <manbalar>` → `build_dict.py` (korpus chastotalari + hunspell tekshiruvi + imlo lug'atidagi
asoslar chastota 0 bilan, yangi alifboga o'tkazish; hunspell `.dic` dagi `ь`+`ю/я` xatosi `yy` → `y`; tuslangan shakllari
ko'p fe'llarga `o'zak+moq` f ≥ 1 — `add_moq_verbs`; qo'lda `extra_words_uz.txt`. Hunspell'siz: `build_dict.py --fix <eski
uz_words.txt> …` hunspell qarorini eski lug'atdan tiklaydi — tuzatishlarsiz `YA_NO_FIX=1` bilan bayt-bayt bir xil, D-047;
1.8.0, D-051: uzlib `.csv` dan faqat to'g'ri javob — `corpus_lines`, `STOP_NAMES` faqat bosh harfli/gap boshidagi — `stop_name`,
bosh harf qoidasi `CaseRule` — hunspell o'zagi kichik + Leipzig `YA_LEIPZIG`) → `build_ngrams.py` (gap/bo'lak chegaralari bilan
bi/trigram, har bo'lak `<s>` dan, vergul orqali bigram saqlanadi; `seed_phrases.txt` ×30 og'irlik) → `build_blocklist.py` →
`build_suffixes.py` (uz qo'shimchalar zanjiri — lug'atdan hosila,
qo'shimcha ro'yxatlari va tartib to'plamlari `UzMorph.java` dan o'qiladi, `follows`/`verbTail`/`afterCase`/`label` mantiqi Python'da takrorlangan — `SuffixesTest` har qatorni Java qoidalari bilan tekshiradi). Emoji: `build_emoji.py` (Unicode `emoji-test.txt`).
