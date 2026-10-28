# Yangi Alifbo — Android klaviaturasi

O'zbek tilining **yangi lotin alifbosi** (ş ç ö ğ) uchun klaviatura + rus va ingliz tillari. Foydalanuvchi odatdagidek
yozadi (`sh → ş`, `ch → ç`, `o' → ö`, `g' → ğ`), klaviatura o'zi almashtiradi. Kim uchun: yangi alifboda yozmoqchi
bo'lgan oddiy foydalanuvchilar — maxfiylik birinchi o'rinda (internetsiz, hech qanday ruxsatsiz).

- **Android qismi** — shu repo (`app/`). Java, tashqi kutubxonasiz, Canvas'da chiziladigan o'z View'lari.
- **Windows qismi** — `windows/` (W-001, 2026-10-28): o'z `windows/CLAUDE.md`, `windows/docs/` (STATE, W-qarorlar), `/vazifa` oqimi.
  Uning `engine.c` qoidalari `Engine.java` bilan bir xil bo'lishi shart (D-011). Windows ishida avval `windows/docs/STATE.md`.
- Kod o'qishdan oldin: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (ko'rinish — [docs/UI-SPEC.md](docs/UI-SPEC.md)). Qarorlar tarixi: [docs/DECISIONS.md](docs/DECISIONS.md).

## Arxitektura xaritasi (`app/src/main/java/uz/yangialifbo/keyboard/`)
| Fayl | Nima qiladi | Bog'liqlik |
|---|---|---|
| `AlifboIME` | InputMethodService: tugmalar, maydon turi, o'rganish, takliflar, emoji paneli | hammasini boshqaradi |
| `KeyboardView` | Tugmalarni chizadi (soya, ikonkalar), bosish/variantlar oynasi/⌫ takrori, ⌫ dan surib so'z o'chirish, bo'sh joyda kursor surish, bir qo'l rejimi, shift-chord, surib yoziş izi (yig'ish, chizish — faqat xotirada) | `Layouts`, `Icons`, `Theme`, `KeyPopupView`, → `AlifboIME` |
| `AlifboIME` | InputMethodService: tugmalar, maydon turi, o'rganish, takliflar, emoji paneli, "Aa" (konvertor + Tekşiriş: `startProof/showProof/applyProof/undoProof/endProof`) | hammasini boshqaradi |
| `KeyboardView` | Tugmalarni chizadi (soya, ikonkalar), bosish/variantlar oynasi/⌫ takrori, ⌫ dan surib so'z o'chirish, bo'sh joyda kursor surish, bir qo'l rejimi, shift-chord | `Layouts`, `Icons`, `Theme`, `KeyPopupView`, → `AlifboIME` |
| `CursorDrag` | Bo'sh joyda surish → kursor qadamlari (14dp chegara, 9dp qadam; Android'siz) | → `KeyboardView` |
| `KeyPopupView` | Shaffof qatlam: bosilgan harf ko'rinishi, uzoq bosish variantlari | `KeyboardView` boshqaradi |
| `Layouts` | uz/uzc/ru/en (raqamlar qatori bilan/usiz), sym, sym2, tahrirlash, raqamlar paneli (telefon/raqam/sana) sahifalari; tugma kodlari; variantlar (`more`) | `KeyboardView` |
| `Theme` | Mavzular: tizimga mos, oçiq, qoronği, AMOLED, moviy, Material You, yuqori kontrast (Android'siz, test qilinadi) | `KeyboardView`, `CandidateView`, `AlifboIME` |
| `Icons` | Canvas ikonkalari (shift, ⌫, Enter turlari, 🌐, asboblar) | `KeyboardView`, `CandidateView` |
| `CandidateView` | 3 ta taklif: [2] [1 — qalin, o'rtada] [3]; taklif yo'q — asboblar paneli; vaqtincha — maslahat yoki "Aa" yo'nalishlari tanlovi; Tekşiriş qatori `[‹ 2/5] [tuzatish] [›] [✕]` (`setProof`) | → `AlifboIME.onPick/onHide/onTool/onToolLong/onChoice/onProof` |
| `TypingLogic` | Harf yozish, almashtirish, tutuq ʼ, ⌫ bilan bekor qilish, maslahat matni, ⌫ dan surish uzunligi (Android'siz) | `Engine` |
| `Engine` | `sh→ş ch→ç o'→ö g'→ğ` sof funksiya (= Windows `engine.c`) | `TypingLogic`, `Blocklist`, `Transliterator` |
| `Transliterator` | Alifbo o'girish qoidalari (bitta joy): "Aa" konvertor (Тошкент → Toşkent, eski lotin ham; teskari: → Ўзбекча, → eski lotin), Ўзбекча → lotin yozish rejimi (`typed`), aralash yozuvli so'z (`fixMixed`) | `Engine`, → `AlifboIME`, `Predictor` |
| `Suffixes` | Qo'shimchali shakllar (1.6.0, D-044): lug'atda yo'q o'zak + qo'shimcha zanjiri (`uz_suffixes.txt`) — to'ldirish va to'g'ri shaklni tuzatmaslik; qoidalar `UzMorph` bilan bitta manba (Android'siz) | `UzMorph`, → `Predictor` |
| `SpaceSplit` | 1.7.0 F2: tushib qolgan bo'sh joy — "o'lik" so'zni ikki ma'lum so'zga bo'lish (`salomqalaysan`, `salombqalaysan` → `salom qalaysan`): lug'at chastotasi (million so'zga) + umumiy bigram, böşliq qo'shni harflari; faqat taklif, o'rganilmaydi (Android'siz) | → `Predictor` (adapter, `splittable`, `display`) |
| `LayoutSwap` | Noto'g'ri joylashuvda yozilgan so'z (`ghbdtn → привет`, `ыфдщь → salom`): tugma joyi bo'yicha moslash (`Layouts` dan), boshqa til `swap_<til>.txt` xeshlari — faqat taklif (Android'siz) | `Layouts`, `Lang`, `UzMorph`, → `AlifboIME` |
| `CrossLang` | 1.8.0: boshqa til rejimida yozilgan o'zbekcha so'z (en `yaxshimisiz → yaxşimisiz`, ru `кандай → қандай`/`qanday`): noaniq harflar variantlari (o→ö g→ğ h↔x; у→ў к→қ г→ғ х→ҳ), `swap_uz/uzc.txt` — faqat taklif, `pickSwap` (Android'siz) | `LayoutSwap` (Words, Known), `Transliterator`, `UzMorph`, → `AlifboIME` |
| `Fields` | Maydon turi qoidalari (`inputType`): parol, texnik, almashtirish mumkinmi (Android'siz) | `AlifboIME` |
| `MorphFix` | 1.9.0 F1: morfologik tuzatish — lug'atda yo'q, lekin f ≥ 20 o'zak + jadvaldagi zanjir bo'lgan 1-tahrir nomzodi (`kitobimdq` → `kitobimda`); noisy-channel: o'zak va zanjir chastotasi + qo'shni tugma/k-q bonusi; faqat bo'sh tuzatish o'rinlariga (Android'siz) | `UzMorph`, `Corrector`, `Suffixes` → `Predictor` |
| `Predictor` | Takliflar tartibi: `fixMixed` → en qisqartma → tuzatish → bo'linish (`SpaceSplit`) → morfologik tuzatish (`MorphFix`, uz) → shaxsiy tri/bigram → umumiy tri/bigram → verguldan keyin oldingi so'z bigrami (2.0 F3, uz/uzc, `commaPrev`) → gap boshi → shaxsiy so'z → lug'at (`contextRank` — `ContextRanker`, o'chiq); `use(LanguagePack)` | `ContextRanker`, `SpaceSplit`, `MorphFix`, `Suggester`, `NgramModel`, `PersonalWords`, `PersonalPhrases`, `Blocklist`, `Corrector`, `Lang` |
| `ContextRanker` | 1.5.0: barcha nomzodlar (shaxsiy/umumiy tri/bigram, lug'at, shaxsiy so'z) bitta havzada ball bilan — stupid backoff + shaxsiy model + yaqinda ishlatilganlik (`last`) (Android'siz); `Predictor.contextRank=false` — mezon bajarilmadi | `Predictor` (Source) |
| `Lang` | Til tavsifi: id (uz/uzc/ru/en), assets fayllari, tuzatish alifbosi, klaviatura qatorlari, `canonical()`, shaxsiy fayl qo'shimchasi | hammasi |
| `LanguagePack` | Faol til ma'lumoti: lug'at + n-gram + qo'pol so'zlar + tuzatgich; fonda yuklanadi; `loadLight` — n-gramsiz (imlo tekshiruvi) | `PackStore`, `Predictor` |
| `SkeletonIndex` | Apostrofsiz yozuvni tiklash (togri → töğri, кандай → қандай): skelet bo'yicha tartiblangan `int[]` (lug'atdan quriladi, uz/uzc); qaror — `Predictor.restorations` (faqat taklif) | `Suggester`, → `Predictor`, `LanguagePack` |
| `Corrector` | Xato so'zga tuzatish nomzodlari (Damerau-Levenshtein 1, klaviatura qo'shniligi + `ErrorModel` bonusi — max) — har til uchun nusxa; oraliqli `candidates` (MorphFix) — ErrorModel'siz | `ErrorModel`, → `Predictor`, `LanguagePack` |
| `ErrorModel` | 2.0 F3: tushunib qilinadigan xato juftlari (uz q↔k i↔e o↔u, qo'shaloq harf, ng↔n; ru е↔и а↔о, ь; en a/e/i) — Corrector tartibi uchun bonus ≤ 0.7 (qo'shni tugmadan oshmaydi), faqat tartib; `ON=false` — bayt-bayt avvalgidek (Android'siz) | → `Corrector` |
| `Suggester` | 124k so'zli lug'at (`uz_words.txt`) bitta `char[]` da (norm tartibida — `find` shunga tayanadi); prefiks qidiruv, `freq`, `contains`, `nextLetters`, `subset` (f ≥ 20 nusxa — `LanguagePack.stems`) | `Predictor`, `PersonalWords`, `MorphFix` |
| `NgramModel` | Umumiy keyingi-so'z modeli (`<til>_ngrams.txt`; `=N` — kontekst jami, `total`/`count`) | `Predictor` |
| `PersonalWords` | Shaxsiy so'zlar (so'z + soni), yashirilganlar; har til uchun alohida shifrlangan fayl | `SecureFile`, `KeystoreCodec` |
| `PersonalPhrases` | Shaxsiy bigram/trigramlar; har til uchun alohida shifrlangan fayl | `SecureFile`, `KeystoreCodec` |
| `SecureFile` | Atomar yozish (.tmp + rename), fon oqimi, `Codec` interfeysi | `KeystoreCodec` |
| `KeystoreCodec` | AES-256-GCM, kalit Android Keystore'da (API 23+), API 21–22 — shifrsiz | `SecureFile` |
| `Blocklist` | Qo'pol so'zlar filtri — faqat tuzlangan SHA-1 xeshlar (`blocklist.txt`) | `Predictor`, `AlifboIME` |
| `EmojiView` | Emoji paneli: tablar, aylanadigan to'r, ABC/bo'sh joy/⌫ | `EmojiData`, ranglar `KeyboardView`dan |
| `EmojiSearch` | Emoji panelidagi qidiruv (1.6.0): normallash (eski/yangi alifbo, kirill), diakritikasiz prefiks, kesishma (Android'siz) | `EmojiKeywords`, `Lang`, `Transliterator` → `AlifboIME` |
| `EmojiData` / `EmojiRecents` | `emoji.txt` yuklash va toifalar / oxirgi 32 emoji (SharedPreferences) | `AlifboIME`, `EmojiView` |
| `UzSpellCheckerService` | Tizim imlo tekshiruvi (boshqa ilovalarda ham): Session → `SpellLogic` + `PackStore`; matn saqlanmaydi (D-032) | `SpellLogic`, `PackStore`, `PersonalWords` (faqat o'qish) |
| `SpellLogic` | Imlo qaror qoidalari (konservativ: lug'atda yo'q **va** 1-masofa chastotali nomzod), til so'z yozuvi bo'yicha (`route`, `checkAll`), `tokens()` (Android'siz) | `LanguagePack`, `Corrector`, `UzMorph` |
| `Proofreader` | 2.0 F1 "Aa" → Tekşiriş: butun matnda MIXED/RESTORE/TYPO/MORPH/SPLIT/JOIN (`kitob ni` → `kitobni`)/PUNCT masalalari, ustunlik, `KIND_ON`; `PackSource` — til paketi adapteri; `window` — uzun matn oynasi (Android'siz) | `SpellLogic`, `TextRestorer`, `MorphFix`, `SpaceSplit`, `PunctHints`, `Transliterator`, `UzMorph`, `Suffixes` → `AlifboIME` |
| `ProofSession` | Tekşiriş sessiyasi: ‹ › yurish, qo'llash (keyingilar siljiydi), ⌫ — undo; faqat masalalar xotirada (D-058; Android'siz) | `Proofreader` → `AlifboIME` |
| `UzMorph` | Oddiy morfologiya (o'zgarmas so'zlar `INVARIANT` — lekin, faqat… qo'shimcha olmaydi): o'zak + qo'shimchalar zanjiri, tartibi (`follows`: ravishdosh/-moqda dan keyin faqat shaxs, sifatdosh + li yo'q; `verbTail`: lug'atdagi olib, borayotgan), yolg'iz qo'shimchalar, h/x ş/s "skelet" juftlari, `stem`/`stemAt` (topilgan o'zak — MorphFix) (Android'siz) | `SpellLogic`, `Suffixes`, `MorphFix` |
| `PackStore` | Klaviatura va imlo tekshiruvi uchun umumiy paketlar ombori: `full` + `light` (n-gramsiz, 2 daq.) (Android'siz, D-033) | `LanguagePack` |
| `TextRestorer` | 1.7.0 F1: "Aa" butun matnni tiklash — apostrofsiz/belgisiz so'zlar gap bo'yicha Viterbi (bigram + o'ng kontekst, `KEEP_BONUS`); atoqli ot/KATTA/URL/shaxsiy so'z tegilmaydi; `Result.map` — kursor joyi, `spans/inStart/inEnd/outText` — o'zgargan oraliqlar; `model(...)` — paket adapteri (Android'siz) | `SkeletonIndex`, `Suggester`, → `AlifboIME.restoreText`, `Proofreader` |
| `NumberWords` | Summa/son so'z bilan: kursordan oldingi raqam (karta/telefon/sana rad) → uz/uzc/ru/en so'zlari, `(…) söm` (Android'siz) | `Transliterator`, → `AlifboIME`, `CandidateView` |
| `PunctHints` | Tinish va imlo maslahati (1.8.0 F2): `bordim lekin` → `, lekin`, `kelasanmi.` → `?`; tartib son defisi (`2026-yil`, oylar, sinf, kurs, asr, modda, band); ro'yxatlar `PunctEval` o'lchovidan, faqat taklif (Android'siz) | `Predictor.context`, `Suggester`, `Lang` → `AlifboIME` |
| `EmojiKeywords` | O'zbekcha emoji taklifi: `emoji_kw_<til>.txt` (CLDR + qo'lda) bo'yicha kalit → emoji; `Predictor.emojiFor` (Android'siz) | `LanguagePack`, `Predictor` |
| `WordAtCursor` | Söz ustida tuzatiş (1.7.0 F3): kursor so'z ichida — chap/o'ng bo'lak, keyingi belgi, `contextText` (butun so'z bo'yicha takliflar), `skipAfter` (Android'siz) | `Suggester` → `AlifboIME.updateSuggestions/pickRecorrect` |
| `LearnedList` | "Klaviatura nimani biladi" (1.8.0 F3): eslab qolingan so'zlar (soni ↓), iboralar (≤ 1000), yashirilganlar — ro'yxat, qidiruv (`canonical`, ichida), yozuvlar (`▸` — gap boshi) (Android'siz) | `PersonalWords.items/hiddenList/remove/unhide`, `PersonalPhrases.items/remove`, `Lang` → `SetupActivity` |
| `DiffMarks` | 1.9.0 F3: taklifdagi o'zgargan harflar (`togri` → t**ö****ğ**ri): yarim-global Damerau-Levenshtein, `o'`→`ö` bitta almashtirish; TalkBack matni (`spoken`), belgi rangi kontrasti (`color`) (Android'siz) | `Suggester`, `Engine`, `Theme` → `AlifboIME`, `CandidateView` |
| `GestureDecoder` | Surib yoziş (2.0 F2, beta, standart o'chiq): SHARK2 uslubidagi shablon dekoder — shakl + joylashuv + boshi/oxiri kanali, bigram LM; shablonlar ish vaqtida, (birinchi, oxirgi harf) chelaklari; uz — ş ç ö ğ ga ikki yo'l (tugma va s+h/o+'); `isGesture`; `fromPack` (VOCAB 20k, blocklist'siz) (Android'siz) | `Suggester`, `NgramModel`, `Blocklist`, `Layouts` → `KeyboardView`, `AlifboIME` |
| `KeySize` | Klaviatura o'lchami S/M/L/XL: qator balandligi, harf masshtabi, ekran cheklovi (Android'siz) | → `KeyboardView`, `KeyPopupView` |
| `TapFilter` | Oson yoziş (1.9.0): sakrovchi tegish filtri (oyna 150 ms + harf modeli, qo'shaloq harf saqlanadi), uzoq bosish "Avto" (tizim "Touch & hold delay"), ⌫ takrori vaqtlari (Android'siz) | `Lang`, → `KeyboardView`, `AlifboIME`, `SetupActivity` |
| `TouchDecoder` | Ehtimoliy tegish: langar (markaz 70%) — o'sha harf, chetda Gauss × harf ehtimoli; ⌫ qoidasi; qator siljishi faqat xotirada (Android'siz) | → `KeyboardView` |
| `LetterModel` | Harf modeli P(harf \| oldingi 1–4 harf), `<til>_letters.txt` (statik, lug'atdan; Android'siz) | `LanguagePack`, → `AlifboIME` |
| `Settings` | SharedPreferences ("sozlamalar") kalitlari | hammasi |
| `SetupActivity` | Ixcham sozlash ekrani: yoqish (kerak bo'lsa), tillar, yozish, ko'rinish, eslab qolish ("Köriş" — `LearnedList` oynasi, `FLAG_SECURE`); pastda — maxfiylik holati (haqiqiy tekshiruv) va manbalar havolasi | `PersonalWords`, `PersonalPhrases`, `KeystoreCodec`, `LearnedList` |

Boshqa joylar: `app/src/main/assets/` (lug'at, n-gram, blocklist, emoji), `tests/` (Android'siz Java testlar),
`tools/` (Python generatorlar, `build_lang.py <til>`, `run_tests.sh`), `build-apk.sh` (Gradle'siz APK, Linux), `docs/` (Obsidian vault).

## QAT'IY QOIDALAR (buzilmasin)
1. **Manifestda hech qanday `<uses-permission>` yo'q** — INTERNET ham. `build-apk.sh` buni tekshiradi; `SetupActivity` buni telefonda ko'rsatadi.
   Tarmoq kodi (`java.net`, socket, URL) yozilmaydi. `allowBackup=false` va `fullBackupContent=false` qoladi.
2. **Tashqi kutubxona yo'q** — AndroidX ham. `app/build.gradle.kts` dagi `dependencies` bo'sh qoladi. Faqat `android.jar` API.
3. **minSdk 21.** Har bir API chaqiruvini darajasi bo'yicha tekshiring; 21 dan yuqori bo'lsa — `Build.VERSION.SDK_INT` tekshiruvi
   (masalan `Paint.hasGlyph` → 23). `build-apk.sh` android-23 jar bilan, `-source 8 -target 8` kompilyatsiya qiladi.
4. **Maxfiylik:**
   - Yozilgan matn (gap, yozishma) hech qayerga saqlanmaydi. Saqlanadi faqat: alohida so'z + soni, 2–3 so'zli iboralar soni,
     oxirgi 32 emojining o'zi. Vaqt, ilova nomi, gap tartibi saqlanmaydi.
   - Parol maydonida kursordan oldingi matn ham o'qilmaydi (o'rganilmaydigan maydonlarda ham — `canLearn()` o'qishdan oldin).
   - Almashtirish faqat parol/email/URL/raqam/telefon/sana maydonlarida o'chadi (`Fields.convertAllowed`; ism va turi
     berilmagan maydonlarda yoqiq). Takliflar — parol/email/URL/filtr va matn bo'lmagan maydonlarda o'chadi.
   - Parol, email, manzil, ism maydonlarida va inkognito (`IME_FLAG_NO_PERSONALIZED_LEARNING`) rejimida **hech narsa eslab qolinmaydi**.
   - Shaxsiy fayllar faqat `getNoBackupFilesDir()` da va `KeystoreCodec` bilan shifrlangan. Keystore ishlamasa — diskka
     yozilmaydi (hech qachon ochiq matnga qaytilmaydi); o'qib bo'lmagan fayl ustidan yozilmaydi (`loadFailed`).
   - Kursordan oldin ko'pi bilan 100 belgi o'qiladi (`Predictor.WINDOW`). Kursordan **keyin** ko'pi bilan 32 belgi
     (`WordAtCursor.AFTER_WINDOW`, söz ustida tuzatiş, D-049; foydalanuvchi roziligi 2026-10-27) — faqat xotirada, keyingi
     yangilanishgacha, hech narsa saqlanmaydi/o'rganilmaydi; parol va o'rganilmaydigan maydonlarda (`learnField`, `sensitiveField` —
     o'qishdan OLDIN tekshiriladi) umuman o'qilmaydi; matn oxirida yozilayotganda qayta o'qilmaydi (`afterEmpty`).
     Bundan tashqari faqat `NumberWords` kursordan keyingi 1 belgini (raqam davom etadimi) o'qiydi (D-036).
     Bufer o'qilmaydi. Log, analitika yo'q.
     **Yagona istisno:** "Aa" konvertor — faqat foydalanuvchi bosganda belgilangan yoki butun maydon matnini o'qiydi
     (`getExtractedText`); asl matn faqat xotirada, ⌫ bilan bekor qilish uchun keyingi tugmagacha (D-023).
     "Aa" → "Tekşiriş" (D-058, foydalanuvchi roziligi 2026-10-28): o'sha o'qish; to'liq matn tahlil tugashi bilan tashlanadi,
     faqat topilgan xato so'zlar va o'rinlari xotirada — Tekşiriş sessiyasi yopilguncha; diskka hech narsa yozilmaydi.
   - Nusxa/kesish/qo'yish — faqat `performContextMenuAction` (ilova o'zi bajaradi), `ClipboardManager` ishlatilmaydi.
   - Qo'pol so'zlar hech qachon o'rganilmaydi; blocklist APK'da faqat xesh ko'rinishida.
5. **Kod uslubi:** Java, **lambda'siz** (anonim klasslar), izohlar **o'zbekcha**, UI matnlari yangi alifboda (`söz`, `öçiriş`).
   Mavjud kodning izoh zichligi va nomlashiga moslang. Android'ga bog'liq bo'lmagan mantiq alohida klassda — test qilish uchun.
6. Avtomatik almashtirish faqat foydalanuvchi bosgan tugmada; tuzatish **faqat taklif**, so'zni o'zi almashtirmaydi.

## Buyruqlar
```sh
sh tools/run_tests.sh                 # barcha testlar (faqat JDK; Windows'da Git Bash) — 44 ta to'plam
./build-apk.sh                        # Linux: testlar + APK + imzo + ruxsat tekshiruvi → ../dist/YangiAlifbo-Android-<ver>.apk
gradle assembleDebug                  # Android SDK kerak (local.properties: sdk.dir=...). gradlew repoda yo'q
tools/build_all.sh <manbalar>         # lug'at + n-gram + blocklist qayta yaratish (manbalar: README'da)
python3 tools/build_emoji.py emoji-test.txt app/src/main/assets/emoji.txt   # Unicode 15.0 emoji-test.txt dan
```
Mahalliy muhit (Windows): JDK 21 (`~/.jdks/temurin-21.0.12.1`; Git Bash'da `JAVA_HOME` va PATH'da yo'q — qo'lda qo'shing), Gradle 9.6.0 `~/.gradle/wrapper/dists` da (PATH'da yo'q — to'liq yo'l bilan),
Android SDK `C:/Users/Admin/AppData/Local/Android/Sdk` (platforms android-36, build-tools 36.0.0, emulyator; android-23 jar yo'q).
Debug APK: `gradle assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`; `adb` — `Sdk/platform-tools`.
`build-apk.sh` android-23 jar bilan yig'adi — API 23 dan yuqori chaqiruvlar faqat reflection/`getIdentifier`/konstanta orqali.

Versiya o'zgarsa: `app/build.gradle.kts` (versionCode/versionName) **va** `build-apk.sh` (VERSION_CODE/VERSION_NAME) birga.

## Ish tartibi
1. Kodni o'qishdan oldin `docs/ARCHITECTURE.md` ga qarang — keyin faqat kerakli fayllarni o'qing.
2. Yangi mantiq — Android'siz klass + `tests/` da test + `tools/run_tests.sh` ga qo'shish.
3. Har bir vazifa oxirida `docs/CHANGELOG.md` ni yangilang ("Chiqarilmagan" bo'limiga yoki yangi versiyaga).
   Muhim qaror qabul qilinsa (yoki rad etilsa) — `docs/DECISIONS.md` ga yangi yozuv (sana, nima, nega, rad etilganlar).
   Arxitektura o'zgarsa — `docs/ARCHITECTURE.md` va yuqoridagi xarita. Yangi qo'lda sinov kerak bo'lsa — `docs/TESTING.md`.
4. **Katta o'zgarishdan keyin avtomatik ravishda ikkita agentni ishga tushiring** (parallel, so'ramasdan):
   - `tester` — barcha testlar, yangi kod uchun testlar, natija jadvali;
   - `privacy-guard` — QAT'IY QOIDALAR bo'yicha tekshiruv.
   "Katta o'zgarish" = `app/src/main/` (Java, manifest, assets), `build-apk.sh`, `app/build.gradle.kts` yoki `tools/`
   dagi generatorlarga tegadigan har qanday o'zgarish (faqat hujjat yoki izoh o'zgarishi bundan mustasno).
   Ularning topilmalarini foydalanuvchiga yetkazing; privacy-guard muammo topsa — commit qilishdan oldin hal qiling.
5. Til sifati (lug'at, n-gram, tuzatish) bo'yicha — `linguist`; yangi g'oyalar va raqobatchilar — `product-ideas`.
6. Commit faqat foydalanuvchi so'raganda. `keystore/` va `*.jks` hech qachon gitga kirmaydi.
