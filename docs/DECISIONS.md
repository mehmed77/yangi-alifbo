# Qarorlar jurnali

Bog'liq: [[ARCHITECTURE]] · [[CHANGELOG]] · [[ROADMAP]]

Har yozuv: **sana**, **nima**, **nega**, **rad etilgan variantlar**. Yangi qaror — ro'yxat oxiriga, keyingi raqam bilan.
1.0.0–1.0.4 versiyalari bir kunda (2026-10-23) chiqqan; ularning sabablari kod izohlari va README'dan olingan.
"Rad etilgan" bo'limi ularda — qarorni buzadigan muqobillar tahlili.

---

## D-001 · Ilovada hech qanday ruxsat yo'q (INTERNET ham)
- **Sana:** 2026-10-23 (1.0.0) — loyihaning asosiy qarori
- **Nima:** `AndroidManifest.xml` da birorta `<uses-permission>` yo'q. `build-apk.sh` yig'ishda tekshiradi, `SetupActivity` telefonda ko'rsatadi.
- **Nega:** Klaviatura hamma yozilgan matnni (parollar ham) ko'radi. INTERNET ruxsati yo'q bo'lsa, Android tarmoqni tizim darajasida
  bloklaydi — bu va'da emas, tekshirib bo'ladigan kafolat. Android klaviaturani yoqishda "matnni yig'ishi mumkin" deb ogohlantiradi;
  ruxsatsizlik shu xavotirga eng kuchli javob.
- **Rad etilgan:** bulutli lug'at/yangilanish (lug'at APK ichida yangilanadi); xato hisobotlari (Crashlytics va h.k.); analitika; "faqat Wi-Fi'da" kabi qisman variantlar.

## D-002 · Tashqi kutubxona yo'q (AndroidX ham)
- **Sana:** 2026-10-23 (1.0.0)
- **Nima:** `dependencies` bloki bo'sh, `android.useAndroidX=false`. UI — o'z View'lari, Canvas'da chiziladi.
- **Nega:** Har kutubxona manifestga ruxsat qo'shishi (D-001) yoki tarmoq kodi olib kirishi mumkin;
  kodni to'liq tekshirib bo'ladi; APK kichik; Gradle'siz yig'ish (`build-apk.sh`) mumkin.
- **Rad etilgan:** AndroidX/Material (qulay, lekin bog'liqlik zanjiri); Jetpack Compose; JSON/DB kutubxonalari.
- **Eslatma:** AGP 9.4 `android.useAndroidX=false` ni eskirgan deb ogohlantiradi (AGP 10 da olib tashlanadi) — [[ROADMAP]].

## D-003 · minSdk 21
- **Sana:** 2026-10-23 (1.0.0)
- **Nima:** Android 5.0+. Yuqori API — `Build.VERSION.SDK_INT` tekshiruvi bilan (Keystore AES, `hasGlyph` → 23).
- **Nega:** O'zbekistonda eski telefonlar ko'p. `getNoBackupFilesDir()` (21) — pastki chegara.
- **Rad etilgan:** minSdk 23 (Keystore hamma joyda bo'lardi, lekin Android 5 foydalanuvchilari qolib ketadi).

## D-004 · Matn saqlanmaydi — faqat alohida so'zlar va soni
- **Sana:** 2026-10-23 (so'zlar — 1.0.3, iboralar — 1.0.4)
- **Nima:** Shaxsiy lug'atda faqat so'z + soni (+ bosh harf statistikasi), iboralarda faqat 2–3 so'zlik kontekst + soni.
  Gap, vaqt, ilova nomi saqlanmaydi. Parol/email/URL/ism/manzil maydonlarida va inkognito rejimda o'rganilmaydi.
  Faqat klaviaturadan ketma-ket yozilgan so'zlar o'rganiladi (joylashtirilgan matn, kursor ko'chishi zanjirni uzadi).
- **Nega:** Takliflar sifati uchun shu yetarli; to'liq matn saqlash — maxfiylik xavfi.
- **Rad etilgan:** yozishmalar tarixidan o'rganish; ilovaga qarab alohida modellar (ilova nomini saqlashni talab qiladi).

## D-005 · Bir martalik so'z/ibora taklif qilinmaydi (MIN_COUNT = 2)
- **Sana:** 2026-10-23 (1.0.3–1.0.4)
- **Nima:** Lug'atda yo'q so'z va shaxsiy ibora kamida 2 marta yozilgandan keyin taklif qilinadi.
- **Nega:** Tasodifiy xatolar o'rganilib, keyin taklif qilinib yurmasin.

## D-006 · Shaxsiy fayllar `no_backup` da, `allowBackup=false`
- **Sana:** 2026-10-23 (1.0.3)
- **Nima:** Fayllar `getNoBackupFilesDir()` da; manifestda `allowBackup=false`, `fullBackupContent=false`.
- **Nega:** Google bulutli zaxirasiga ham, telefondan telefonga ko'chirishga ham chiqmasin.
- **Rad etilgan:** zaxiralash (qulay, lekin shaxsiy so'zlar telefondan chiqadi).

## D-007 · Shifrlash: AES-256-GCM, kalit Android Keystore'da
- **Sana:** 2026-10-23 (1.0.4; 1.0.3 da fayl shifrlanmagan edi)
- **Nima:** `KeystoreCodec` — kalit `AndroidKeyStore` da yaratiladi va eksport qilinmaydi; fayl `YAE1` + IV + shifrmatn.
  Android 5.x da (Keystore AES'ni qo'llamaydi) — shifrsiz. Eski shifrsiz fayl ko'chirilib o'chiriladi.
- **Nega:** Root yoki zaxira orqali fayl nusxalansa ham o'qib bo'lmasin.
- **Muhim tamoyil:** Keystore ishlamasa — **diskka yozilmaydi**, ochiq matnga hech qachon qaytilmaydi; o'qib bo'lmagan fayl ustidan yozilmaydi.
- **Rad etilgan:** kalitni ilova ichida saqlash (fayl bilan birga o'g'irlanadi); parol bilan shifrlash (klaviaturada noqulay);
  shifrlashsiz qoldirish; Android 5 ni qo'llamaslik.

## D-008 · Qo'pol so'zlar filtri — faqat xeshlar
- **Sana:** 2026-10-23 (1.0.3)
- **Nima:** `blocklist.txt` da so'zlar emas, tuzlangan SHA-1 xeshlar (prefiks yoki aynan). Eski/yangi alifbo va apostrof turlari bir xil ko'rinishga keltiriladi.
  Bloklangan so'z taklif qilinmaydi va (sozlamadan qat'i nazar) o'rganilmaydi; foydalanuvchi yozishi mumkin — tsenzura yo'q.
- **Nega:** APK ichida so'kinishlar ro'yxati ochiq turmasin. Ochiq o'zbekcha ro'yxat topilmadi — qo'lda tuzilgan.
- **Rad etilgan:** ochiq matnli ro'yxat; yozishni bloklash/yulduzcha bilan almashtirish.

## D-009 · Lug'at — assets ichida, bitta `char[]` massivda
- **Sana:** 2026-10-23 (1.0.2)
- **Nima:** ~124 ming so'z, alifbo tartibida; prefiks qidiruv — ikkilik qidiruv.
- **Nega:** Internet kerak emas (D-001); 124k `String` obyektisiz kam xotira; yuklash ~50 ms.
- **Rad etilgan:** SQLite (ortiqcha); trie (xotira ko'p); tarmoqdan lug'at.
- **Oqibat:** lug'atning bir qismi uz-hunspell (GPL-3.0) — ilova ochiq kodli bo'lishi kerak ([[ROADMAP]]).

## D-010 · N-gram modeli so'zlarni to'liq shaklda (qo'shimchalari bilan) o'rganadi
- **Sana:** 2026-10-23 (1.0.4)
- **Nima:** "kitobni" → "öqidim" kabi to'liq shakllar; `seed_phrases.txt` ×30 og'irlik bilan.
- **Nega:** O'zbek tili agglyutinativ — o'zak bo'yicha bashorat grammatik jihatdan noto'g'ri shakl beradi.
- **Rad etilgan:** o'zak + qo'shimcha modeli (murakkab, morfologik tahlilchi kerak).

## D-011 · `Engine.java` = Windows `engine.c`
- **Sana:** 2026-10-23 (Android 1.0.0 va Windows 1.0.0)
- **Nima:** Almashtirish qoidalari ikkala platformada bir xil; sof funksiya, holatsiz. Ingliz klaviaturasida almashtirish o'chadi.
- **Nega:** Bir foydalanuvchi ikki qurilmada bir xil natija olsin.

## D-012 · Atomar yozish: `.tmp` + rename; Windows'da fallback
- **Sana:** atomar yozish 2026-10-23 (1.0.3–1.0.4); fallback 2026-10-24 (1.0.5)
- **Nima:** `SecureFile.write` avval `.tmp` ga yozadi (fsync), keyin rename. Rename mavjud faylni almashtira olmasa (Windows) —
  eski fayl o'chirilib, qayta rename.
- **Nega:** Telefon o'chib qolsa ham fayl buzilmasin. Windows'da testlar (PersonalWords/Predictor saqlash) 5 ta xato bergan edi.
- **Rad etilgan:** `java.nio.file.Files.move(REPLACE_EXISTING)` — API 26, minSdk 21 ga to'g'ri kelmaydi.

## D-013 · Tuzatish faqat TAKLIF, avtomatik almashtirmaydi
- **Sana:** 2026-10-24 (1.0.5)
- **Nima:** Xato so'zga eng yaxshi tuzatish takliflar o'rtasida qalin chiqadi; foydalanuvchi tanlasagina almashadi. Sozlamada o'chirish mumkin.
- **Nega:** O'zbek tilida lug'atda yo'q, lekin to'g'ri so'zlar (ismlar, sheva, yangi qo'shimchali shakllar) ko'p —
  avtomatik almashtirish to'g'ri so'zni buzadi va foydalanuvchini asabiylashtiradi.
- **Rad etilgan:** Gboard'dagi kabi bo'sh joyda avtomatik tuzatish; tagiga chizish (alohida chizish mexanizmi kerak).

## D-014 · Tuzatish algoritmi: Damerau-Levenshtein masofasi 1
- **Sana:** 2026-10-24 (1.0.5)
- **Nima:** O'chirish, qo'shish, almashtirish, qo'shni harflar o'rni; alifbo `a–z ö ğ ş ç '`. Klaviaturada yonma-yon harfga +0.7 bonus;
  baho = ln(1+chastota), shaxsiy so'z +100. Shart: ≥3 harf, lug'atda ham shaxsiyda ham yo'q, davomi yo'q.
- **Nega:** Tez (bir tekshiruv ~0.1 ms, chegara 2 ms), tushunarli, lug'at bilan ishlaydi.
- **Rad etilgan:** masofa 2 (nomzodlar 30 baravar ko'p, yolg'on tuzatishlar ko'payadi); SymSpell (xotira ko'p); fonetik model.

## D-015 · "kitboş" qoidasi: davom deb faqat korpusda uchragan so'z hisoblanadi
- **Sana:** 2026-10-24 (1.0.5)
- **Nima:** Tuzatishni faqat chastotasi > 0 bo'lgan davom to'sadi (`Suggester.hasContinuation(key, 1)`).
- **Nega:** Vazifadagi "kitbo → kitob" misoli "davomi bo'lsa tuzatma" sharti bilan to'qnashdi: lug'atda "kitboş" (chastota 0) bor.
  Lug'atning ~78 ming so'zi (63%) faqat hunspell imlo lug'atidan, korpusda hech uchramagan — ular deyarli har prefiksni "band" qiladi.
  Kam uchraydigan davom baribir yon joyda taklif qilinadi — foydalanuvchi hech narsa yo'qotmaydi.
- **Rad etilgan:** shartni so'zma-so'z bajarish (tuzatish deyarli ishlamaydi); chastota 0 so'zlarni lug'atdan olib tashlash (prefiks takliflari kambag'allashadi).

## D-016 · Shaxsiy so'z "ma'lum" = kamida 2 marta yozilgan
- **Sana:** 2026-10-24 (1.0.5)
- **Nima:** Tuzatish shartidagi "shaxsiy so'zlarda yo'q" — `count < 2`; shaxsiy davomi bo'lsa ham tuzatish chiqmaydi.
- **Nega:** Har yozilgan so'z (xato ham) bir marta o'rganiladi; aks holda "kitbo" ikkinchi marta tuzatilmay qolardi. D-005 bilan izchil.

## D-017 · Emoji to'plami: Unicode 15.0, fully-qualified, teri rangisiz
- **Sana:** 2026-10-24 (1.0.5)
- **Nima:** `emoji-test.txt` dan `tools/build_emoji.py`; 1870 ta; Android 6+ da `Paint.hasGlyph` bilan ko'rsatilmaydiganlari yashiriladi.
- **Nega:** 15.0 — eski telefonlarning shriftlari bilan muvozanat; teri rangi variantlari ro'yxatni 3 baravar oshiradi (tanlash oynasi kerak).
- **Rad etilgan:** emojibase-data (JSON, kattaroq; Unicode manbasi yetarli); teri rangi tanlash oynasi (keyinroq — [[ROADMAP]]); emoji shriftini APK ga qo'shish (hajm ~10 MB).

## D-018 · "Oxirgilar" — SharedPreferences'da, shifrsiz, faqat emojining o'zi
- **Sana:** 2026-10-24 (1.0.5)
- **Nima:** Oxirgi 32 emoji; inkognito, parol, email/URL, ism va pochta manzili maydonlarida yozilmaydi; sozlash ekranida tozalash.
- **Nega:** Emoji ro'yxati matn emas, shaxsiy ma'lumot xavfi past; `allowBackup=false` tufayli telefondan chiqmaydi.
- **Rad etilgan:** Keystore bilan shifrlash (bu hajm uchun ortiqcha murakkablik); hech saqlamaslik (qulaylik yo'qoladi).

## D-019 · Emoji paneli klaviatura + takliflar qatori balandligida, o'z View'i
- **Sana:** 2026-10-24 (1.0.5)
- **Nima:** Panel `CandidateView` va `KeyboardView` o'rniga, ularning yig'indi balandligida ochiladi; faqat ko'rinadigan qatorlar chiziladi.
- **Nega:** Oyna balandligi sakramaydi (ilova kontenti siljimaydi); (D-002) — RecyclerView yo'q.
- **Rad etilgan:** `GridView`/`ScrollView` + `TextView` lar (1870 ta View sekin); faqat klaviatura balandligi.

## D-020 · Testlar `tools/run_tests.sh` da, `build-apk.sh` uni chaqiradi
- **Sana:** 2026-10-24
- **Nima:** Test buyruqlari bitta skriptda; Windows'da Git Bash bilan ham ishlaydi.
- **Nega:** `build-apk.sh` Linux vositalarini (aapt, apksigner) talab qiladi — testlarni alohida ishga tushirib bo'lmas edi; takrorlanish yo'q.

## D-021 · AGP 9.4.0, Gradle 9.6.0, compileSdk/targetSdk 36
- **Sana:** 2026-10-24 (1.0.5)
- **Nima:** Yig'ish vositalari yangilandi, `targetSdk = 36`; minSdk 21 o'zgarmadi (D-003).
- **Nega:** Play Market talabi — 31.08.2026 dan yangi ilova va yangilanishlar API 36 ni nishonga olishi shart.

## D-022 · Yangi ko'rinish: raqamlar qatori + ş ç ö ğ tugmalari, asboblar paneli, mavzular
- **Sana:** 2026-10-24 (foydalanuvchi qarori, SwiftKey bilan solishtirib)
- **Nima:** 5 qator (raqamlar + 11 ustunli harflar, ş ç ö ğ alohida tugma); har tugmada belgi va variantlar oynasi;
  bosilgan harf ko'rinishi; Canvas ikonkalari; taklif yo'q paytda asboblar paneli (emoji, tahrirlash, bir qo'l, sozlamalar,
  yashirish); 6 ta mavzu (Material You bilan). Bo'sh joyda surish — kursor.
- **Nega:** Ommaga chiqishdan oldin klaviatura tanish (Gboard/SwiftKey darajasida) ko'rinishi kerak. Yangi alifbo harflari
  ko'rinib turishi — loyihaning mazmuni.
- **Rad etilgan:**
  - 10 ustunli toza QWERTY (ş ç ö ğ faqat uzoq bosishda) — tugmalar kengroq bo'lardi, lekin harflar ko'rinmaydi;
  - asboblar panelida mikrofon, GIF, tarjima, bufer tarixi — ruxsat/internet/buferni o'qish kerak (D-001, QAT'IY QOIDA 4);
  - nusxa/qo'yishni `ClipboardManager` orqali — bufer o'qilardi; o'rniga `performContextMenuAction` (ilova o'zi bajaradi);
  - popup'ni `PopupWindow` bilan — IME oynasida token muammolari; o'rniga FrameLayout ichida shaffof qatlam;
  - Material You uchun `values-v31` resurslari — `build-apk.sh` android-23 bilan yig'adi; o'rniga `getIdentifier`.

## D-023 · "Aa" konvertor butun maydonni o'qiydi; ism maydonlarida almashtirish yoqiq
- **Sana:** 2026-10-24 (foydalanuvchi qarori)
- **Nima:**
  - Asboblar panelidagi "Aa" belgilangan matnni, belgilanmagan bo'lsa butun maydon matnini (`getExtractedText`)
    kirill/eski lotindan yangi alifboga o'giradi. Darhol ⌫ — bekor qilish.
  - Avtomatik almashtirish ism (`TYPE_TEXT_VARIATION_PERSON_NAME`) va turi berilmagan maydonlarda ham yoqiq;
    faqat parol, email, URL, raqam, telefon, sana maydonlarida o'chiq (filtr/qidiruv maydonida ham yoqiq — ataylab).
    O'rganish ism maydonlarida o'chiqligicha qoladi.
- **Nega:** Odamlarda kirill va eski lotindagi matnlar ko'p — qo'lda qayta yozish og'ir. Ismlar ham yangi alifboda yoziladi
  (Şahzod, Çaros); Contacts kabi ilovalar maydon sinfini bermaydi (`inputType=0x202060`) — avval almashtirish o'chib qolardi.
- **Maxfiylik:** "100 belgidan ortiq o'qilmaydi" qoidasidan yagona istisno — faqat foydalanuvchi bosganda; matn saqlanmaydi,
  asl matn faqat xotirada keyingi tugmagacha; parol/email/URL/raqam maydonlarida tugma ishlamaydi.
  Sinfi berilmagan, lekin parol variatsiyasi bor maydon ham parol hisoblanadi (`Fields.password`).
- **Rad etilgan:** avtomatik (yozish paytida) kirill → lotin; butun maydonni har doim o'qib turish; konvertatsiyani
  `Engine` ga qo'shish (Windows `engine.c` bilan bir xil qolishi kerak — `Transliterator` alohida, `Engine.combine` dan foydalanadi).


## D-024 · 1.1.0 til ma'lumotlari manbalari va litsenziyalari
- **Sana:** 2026-10-24 (foydalanuvchi tasdiqladi; tahlil — [[LANGUAGE-DATA]])
- **Nima:**
  - ru/en lug'at — **wordfreq** large_ru/large_en, eng ko'p ~80 000 so'z (CC BY-SA 4.0; SUBTLEX mualliflari, OpenSubtitles eslatiladi).
  - ru/en keyingi so'z — **OPUS OpenSubtitles v2024** (tanlanma) + **Tatoeba** (CC BY 2.0 FR). APK'ga faqat so'z juftlari/uchliklari
    sanog'i kiradi, gaplar emas. Atributsiya: opensubtitles.org havolasi, Lison & Tiedemann 2016.
  - uz kirill — mavjud lotin lug'ati va n-gramlar kirillga o'giriladi (chastotalar ko'chadi), **uz-hunspell `uz_UZ_Cyrl`** (GPL-3.0) bilan
    tekshiriladi va to'ldiriladi, + **Leipzig `uzb_community_2017`** (kirill qatorlari; Goldhahn, Eckart, Quasthoff 2012).
  - Qo'pol so'zlar: en — **LDNOOBW** (CC BY 4.0) + AOSP `possibly_offensive` (Apache-2.0); ru — **python-obscene-words-filter**
    o'zak-regex va **russian-bad-words** (MIT), LDNOOBW ru bilan solishtiriladi; uz kirill — o'z ro'yxatimiz (D-008) kirillga o'girilgan.
    Hammasi APK'da faqat tuzlangan xesh ko'rinishida.
    **Amalda (4-bosqich):** en — faqat LDNOOBW (+ qo'shimchali shakllar); ru — LDNOOBW + qo'lda tuzilgan o'zaklar
    (`tools/blocklist_ru_src.txt`, obscene-words-filter yondashuvi — kod/ro'yxat ko'chirilmagan). AOSP `possibly_offensive`
    va russian-bad-words ishlatilmadi (D-028).
  - Hosila ma'lumot fayllari CC BY-SA 4.0 deb belgilanadi; barcha manbalar va mualliflar ilovaning "Manbalar" bo'limida ko'rsatiladi.
- **Nega:** suhbat uslubi (subtitr, Twitter, kundalik gaplar) klaviatura bashorati uchun yangilik/ensiklopediyadan muhimroq;
  barcha tanlangan litsenziyalar bepul GPL-3.0 ilova bilan mos.
- **Ochiq xavf:** OpenSubtitles tarjimalarining mualliflik huquqi noaniq (OPUS litsenziya ko'rsatmaydi) — faqat yig'ilgan sanoqlar
  tarqatiladi; e'tiroz bo'lsa zaxira: Tatoeba + Leipzig veb + AOSP bigramlari. Leipzig yuklanadigan korpuslar litsenziya matni
  (CC BY) qo'lda qayta tasdiqlanishi kerak.
- **Rad etilgan:** hermitdave/FrequencyWords (en qisqartmalarni bo'lib yuboradi), Norvig (litsenziya yo'q), RNC chastota lug'ati
  (ochiq litsenziya yo'q), Taiga/DailyDialog/CC-100/OSCAR (litsenziya yo'q yoki NC-SA), kmashrab/uzbek-wordlist (GPL-2.0, eskirgan).

## D-025 · O'zbek kirill joylashuvi: 12 ustun, ҳ va ғ qator oxirida
- **Sana:** 2026-10-24 (foydalanuvchi tanladi)
- **Nima:** Windows KBDUZB asosida (ў — щ o'rnida, қ — ы o'rnida), telefon uchun:
  `й ц у к е н г ш ў з х ҳ` / `ф қ в а п р о л д ж э ғ` / `⇧ я ч с м и т ь б ю ⌫`; uzoq bosish: е→ё, ь→ъ, ш→щ.
- **Nega:** barcha o'zbek kirill harflari ko'rinib tursin; ЙЦУКЕН rus klaviaturasidan tanish.
- **Rad etilgan:** 11 ustun + ғ/ҳ faqat uzoq bosishda (tugmalar kengroq, lekin ko'p ishlatiladigan harflar yashirin).

## D-026 · Til paketi (LanguagePack): faqat faol til xotirada, shaxsiy fayllar tilga ajratilgan
- **Sana:** 2026-10-24 (1.1.0, 2-bosqich)
- **Nima:** `Lang` (o'zgarmas tavsif) + `LanguagePack` (lug'at, n-gram, blocklist, tuzatgich). Til almashganda yangi paket
  fon oqimida yuklanadi, eskisi tashlanadi. Shaxsiy fayllar `shaxsiy_sozlar_<til>.dat`; o'zbek lotin — eski nomida.
  O'rganish faqat qo'pol so'zlar filtri yuklangan tilda. Yagona ko'rinish (`Lang.canonical`) tilga bog'liq:
  eski lotin → yangi faqat o'zbek lotinda. `Suggester.norm` da ё → е (ko'rinishda ё saqlanadi).
- **Nega:** 4 til birdan xotirada ~60 MB bo'lardi (o'zbek paketi ~15 MB); bir tilning shaxsiy so'zlari boshqasiga aralashmasin
  va alohida tozalansin; ingliz "she" qo'pol so'z tekshiruvida "şe" bo'lib qolmasin.
- **Rad etilgan:** barcha tillarni bir vaqtda yuklash (xotira); bitta umumiy shaxsiy fayl (tillar aralashadi, alohida tozalab
  bo'lmaydi); ikkilik ma'lumot formati (hozircha matn yetarli: APK'da siqiladi, yuklash 135 ms) — kerak bo'lsa 4-bosqichda.

## D-027 · O'zbek kirill ma'lumotlari: kirill manbalar asos, lotin — faqat chastota; "kirill → lotin" yozish rejimi
- **Sana:** 2026-10-24 (1.1.0, 3-bosqich; foydalanuvchi talabi)
- **Nima:**
  - Lug'at asosi — uz_UZ_Cyrl hunspell o'zaklari va Leipzig `uzb_community_2017` kirill gaplari. Lotin lug'atimiz faqat
    chastota va tekshiruv uchun: kirill so'z lotinga o'giriladi (bir ma'noli yo'nalish) va lotin chastotasi qo'shiladi.
  - Lotin → kirill faqat qo'pol so'zlar ro'yxatida (barcha variantlar xeshlanadi — ortiqcha bloklash xavfsiz tomonda).
  - Lotin n-gramlari kirill modelga faqat har ikki so'z bir ma'noli mos kelsa qo'shiladi, ×3 og'irlik bilan (suhbat uslubi).
  - Kontekstlar 30 000 ta (xotira ≤ 25 MB).
  - "Kirillda yozing — yangi lotinda chiqsin" — sozlama, standart o'chiq; qoidalar `Transliterator` da ("Aa" bilan bitta joy).
  - `sh → ş` faqat o'zbek lotin klaviaturasida.
- **Nega:** lotin → kirill bir ma'noli emas (ye → е/йе, ts → ц/тс, yo → ё/йо, s'h → сҳ) — lug'atga noto'g'ri so'z kirib qoladi.
  Katta yoshdagilar tanish kirill klaviaturasida yozib, yangi alifboda matn olishi mumkin.
- **Rad etilgan:** lotin lug'atini to'liq kirillga o'girish; hunspell affikslarini to'liq yoyish (22 929 qoida, `unmunch` kerak —
  korpus shakllari va o'zak+qo'shimcha tekshiruvi yetarli); kirill → lotin rejimida kirill lug'atidan taklif (maydonda lotin matn).

## D-028 · Rus va ingliz paketlari: suhbat iboralari og'irligi, internet xatolari, davomlar qoidasi
- **Sana:** 2026-10-24 (1.1.0, 4-bosqich)
- **Nima:**
  - Suhbat iboralari (`tools/seed_ru.txt`, `seed_en.txt`, ~90 ta) ×3000 og'irlik bilan — 3–4 mln gaplik subtitr korpusida
    ×30 sezilmasdi ("как" → ты/вы/я; chatda esa "как дела").
  - wordfreq'dagi internet xatolari lug'atdan olib tashlanadi: qo'shni harf almashgan shakl to'g'risidan ≥ 300 baravar kam
    (teh), apostrofsiz shakl apostroflisidan ≥ 5 baravar kam (dont) — lug'atdagi so'z tuzatilmaydi.
  - `Lang.contRatio`: ru/en da korpusda uchragan davom bo'lsa ham tuzatish taklif qilinadi, agar u davomdan ≥ 50 baravar
    ko'p ishlatilsa; uz/uzc — o'zgarishsiz (D-015).
  - Tatoeba'dagi "Tom/Mary" zanjirdan chiqariladi; OpenSubtitles — fayl boshidagi 40 MB (Range), xesh shu qismniki.
  - Qo'pol so'zlar: LDNOOBW + qo'lda tekshirilgan ruxsat ro'yxati (so'kinish bo'lmagan so'zlar, tibbiy atamalar).
- **Nega:** sifat mezonlari ("спасибо за" → помощь/внимание, "как" → дела, "teh" → the) va xotira byudjeti (≤ 25 MB, 30 000 kontekst).
- **Rad etilgan:** OpenSubtitles to'liq fayli (ru 1,5 GB, en 9,5 GB — qurish vaqti va xotira); AOSP bigramlari (2014, subtitrdan
  zaif); ingliz "i" ni bo'sh joyda avtomatik "I" ga almashtirish (qoida 6: so'z o'zi almashtirilmaydi — "I" taklifda chiqadi).

## D-029 · 1.1.1: bo'sh panel o'rniga gap boshi ro'yxati; ma'lumot sifati qoidalari
- **Sana:** 2026-10-24 (linguist bahosi — [[ROADMAP]])
- **Nima:** kontekst yo'q (verguldan keyin) yoki topilmasa — `<s>` ro'yxati (`Predictor.context` o'zgarmadi: vergul hamon
  kontekstni uzadi, faqat bo'sh panel o'rniga gap boshi takliflari). Generatorlarda har bo'lak boshi `<s>`.
  uzc: adashtirilgan shakl to'g'risidan ≥ 10× kam bo'lsa (hunspell so'zi bo'lsa ≥ 20×) — tashlanadi; lotin chastotasi ×5.
  ru: ё shakli ulushi ≥ 20% bo'lsa; atoqli ot — gap o'rtasida ≥ 80% bosh harf (≥ 20 marta). en: TYPO_RATIO 100, qisqartmalar
  ro'yxati; apostrofli qisqartma taklifi faqat en.
- **Rad etilgan:** vergulni kontekstga qo'shish ("привет, как" bigrami) — korpusda vergul orqali sanash ma'lumotni qayta
  qurishni talab qiladi (uz lotin uchun hunspell kerak) — keyinroq; uz lotin n-gram siyrakligi — hunspell'li muhitda qayta qurish.


## D-030 · Tutuq belgisi ʼ va teskari konvertor (yangi lotin → Ўзбекча / eski lotin)
- **Sana:** 2026-10-26 (product-ideas — [[ROADMAP]] "Mahsulot g'oyalari"; alifbo islohoti qonuni: 28 harf + 1 tutuq belgisi)
- **Nima:** harfdan keyingi `'` → ʼ (U+02BC) — `TypingLogic` qatlamida (`tutuq`), **`Engine` emas**: Windows `engine.c`
  bilan moslik (D-011) buzilmaydi. "Aa", Ўзбекча → lotin rejimi va takliflar ko'rinishi ham ʼ bilan. Sozlama, standart yoqiq.
  "Aa" bosib turilsa — `Transliterator.toCyrillic` / `toOldLatin` (foydalanuvchi bosgandagina, ⌫ bilan bekor — D-023 bilan
  bir xil o'qish istisnosi). Kalitlar (`PersonalWords.key`, `Lang.canonical`) ʼ ni `'` deb ko'radi — lug'at o'zgarmaydi.
- **Nega:** qonun rasmiy tutuq belgisini belgilaydi; o'tish davrida odamlar ikki alifboda (kirill qarindoshlar, eski lotin
  portallar) yozadi — teskari yo'nalish raqobatchilarda yo'q.
- **D-027 bilan farqi:** u yerda lotin→kirill lug'at qurishda rad etilgan (noaniqlik lug'atga xato so'z kiritadi). Bu —
  ko'rinadigan, bekor qilinadigan konvertatsiya; noaniq joylar (`ts`, `sirk`→цирк) qoida bilan, lug'atsiz — xato bo'lishi
  mumkin, foydalanuvchi ko'radi va ⌫ bilan qaytaradi.
- **Rad etilgan:** `Engine.combine` ga qo'shish (Windows bilan birga o'zgartirish kerak — keyin, rasmiy imlo standarti
  chiqqach); UzTransliterator (MIT) kodini ko'chirish — qoidalari solishtirildi, kod olinmadi; so'z oxiridagi `'` ni tirnoq
  deb aniqlash (`'salom'` → `'salomʼ`) — qoida murakkablashadi, o'zbek matnida tirnoq odatda « » yoki ".

## D-031 · ⌫ dan surib o'chirish, raqamlar paneli, aralash yozuv, o'rgatuvchi maslahatlar
- **Sana:** 2026-10-26
- **Nima:** ⌫ dan chapga surish — `TypingLogic.wordDeleteLength` (sof funksiya); so'z chegarasi uchun kursordan oldingi
  ≤ 100 belgi surish boshida bir marta o'qiladi va surish tugashi bilan tashlanadi; parol, email, URL, raqam/telefon/sana
  maydonlarida ishlamaydi ("matn öqilmaydi" va'dasi — privacy-guard 2026-10-26).
  Raqamlar paneli — `Layouts.numpad` (telefon/raqam/sana; avval bu maydonlarda belgilar sahifasi ochilardi).
  Aralash yozuv — `Transliterator.fixMixed` (faqat ko'rinishi bir xil harflar almashtiriladi; faqat taklif — D-013).
  Maslahatlar — `CandidateView.setHint`, keyingi tugmagacha; `Settings.HINTS_LEFT` (faqat son) — QAT'IY QOIDA 4 dagi
  "saqlanadi faqat" ro'yxatiga yangi matn qo'shilmaydi (son — sozlama kabi).
- **Rad etilgan:** sozlash ekranida qoidalar jadvali va "Sinab köring" maydoni — 2026-10-26 ixchamlashtirishda olib
  tashlangan (oxirgi commit), qaytarilmadi; o'rniga bitta "Yangi alifbo maslahatlari" almashtirgichi.

## D-034 · Bo'sh joyda surish va tahrirlash paneli: mavjudi yaxshilandi; TalkBack; parol maydoni
- **Sana:** 2026-10-26 (1.3.0; foydalanuvchi spetsifikatsiyasi)
- **Nima:** ikkala funksiya 1.0.x dan bor edi — qayta yozilmadi. Bo'sh joyda surish: mantiq sof `CursorDrag` ga ko'chdi,
  **14dp chegara va 9dp qadam o'zgarmadi** (foydalanuvchi: "sinalgan"); har qadamda tebranish, `◀ ▶`, sozlama `space_cursor`.
  Tahrirlash paneli tugmalar o'rnida qoladi (asboblar qatori ko'rinadi); parol maydonida Nusxa/Kesiş o'chiq;
  `AccessibilityNodeProvider` bilan har tugmaga o'zbekcha nom, parolda harflar "Belgi".
- **Nega:** spetsifikatsiyadagi "~1 tugma eni / 12dp" telefonda sinalgan qiymatlardan yomonroq bo'lishi mumkin edi;
  panelning emoji kabi to'liq egallashi tez o'tishni (asboblar qatori) yo'qotardi. Parol buferga tushsa — boshqa ilovalar
  o'qiy oladi. TalkBack'siz klaviatura ko'rmaydigan foydalanuvchiga yopiq edi.
- **Rad etilgan:** panelni emoji kabi to'liq balandlikda ochish (foydalanuvchi tanlovi); `ClipboardManager` (D-022);
  AndroidX `ExploreByTouchHelper` (D-002 — tashqi kutubxona); kursorni `sendDownUpKeyEvents` ga o'tkazish — hozirgi
  `sendKeyEvent` bilan bir xil ishlaydi va "Belgilaş" rejimidagi Shift meta uchun kerak.

## D-032 · Tizim imlo tekshiruvi (SpellCheckerService): nimani ko'radi, nega hech narsa saqlanmaydi
- **Sana:** 2026-10-26 (1.3.0; foydalanuvchi spetsifikatsiyasi)
- **Nima:** `UzSpellCheckerService` — tizim xizmati, `android:permission="BIND_TEXT_SERVICE"` (tizimgina ulanishi uchun
  himoya, `<uses-permission>` EMAS — ilova ruxsatlari soni 0, `aapt dump permissions` bilan tekshirildi). Tillar: uz (lotin),
  ru, en (lug'ati bor tillar; o'zbek kirill — keyin). Qoidalar `SpellLogic` da (sof, test qilinadi).
- **Nimani ko'radi:** tizim yuborgan so'z yoki gap — boshqa ilovaning maydonidagi matn (parol maydonlarini tizim yubormaydi).
  **Hech narsa saqlanmaydi:** matn faqat chaqiruv davomida xotirada; log yo'q; `PersonalWords/PersonalPhrases` ga
  o'rgatilmaydi (`learn/save/hide` chaqirilmaydi); javobda faqat xato deb topilgan so'zlar qaytadi. Shaxsiy so'zlar
  "to'g'ri" deb qabul qilish uchun faqat o'qiladi (`count`), faqat Keystore ishlasa (`KeystoreCodec.status()==0`).
  **Qabul qilingan kichik xavf:** istalgan ilova tanlangan imlo tekshiruviga so'z yuborib, lug'atda yo'q so'z belgilanmasa —
  u shaxsiy so'zlarda ekanini bilishi mumkin (faqat ha/yo'q; so'zlar taklif sifatida qaytmaydi — AOSP LatinIME kabi). Shuning
  uchun shaxsiy so'zlar faqat "Köp yozadigan sözlarim" (`learn`) yoqiq bo'lsa ishlatiladi (privacy-guard, 2026-10-26).
  1.3.1 dan (D-035) so'z yozuviga qarab bir nechta tilning shaxsiy fayli o'qiladi (lotin — uz + en, kirill — ru); xavf turi
  o'zgarmaydi (subtype'lar avval ham uchala til uchun bor edi), `learn` har chaqiruvda qayta tekshiriladi.
  Tarmoq yo'q — natija telefondan chiqmaydi.
- **Nega:** foydalanuvchi o'zi tanlagan klaviaturadan qat'i nazar o'zbekcha imlo yordami; boshqa ilovalar matni
  klaviaturadagidan ham nozikroq — shuning uchun faqat o'qish.
- **Lingvistika:** konservativ — belgilash uchun ikki shart birga: lug'atda/shaxsiyda yo'q **va** 1-masofada chastotasi ≥
  `MIN_FREQ` (10) nomzod bor. Linguist o'lchovidan keyin 4 qoida (aniqlik 18% → 45%, yolg'on 1.05% → 0.32%): defisli bo'lak,
  yolg'iz qo'shimcha (`ning`, `dan`…), gap o'rtasidagi bosh harf (nomzod atoqli ot bo'lmasa), o'zak + qo'shimchalar zanjiri
  (`UzMorph`; istisno — h/x, ş/s… "skelet" farqi: xayotga → hayotga). Nomzodsiz noma'lum so'z (agglyutinativ shakl, atoqli ot) belgilanmaydi. Eski alifbo xato emas
  (o'tish davri, qonun ~2027 aprel). Yolg'on qizil chiziq ulushi Leipzig'dan (o'qitishda ishlatilmagan) o'lchanadi — [[TESTING]].
- **Rad etilgan:** gap kontekstini tekshirish (n-gram) — yengil paketda n-gram yo'q, xotira; xato so'zni avtomatik
  almashtirish (D-013); o'zbek kirill subtype — lug'atdagi adashtirilgan shakllar yolg'on chiziq beradi (1.1.1 tozalashidan
  keyin ham), alohida o'lchov kerak; tizim sozlamasini ochish uchun yashirin API — faqat ommaviy/AOSP intentlar, try/catch.

## D-033 · PackStore: klaviatura va imlo tekshiruvi uchun umumiy paketlar ombori
- **Sana:** 2026-10-26 (1.3.0; foydalanuvchi tanlovi — "Umumiy kesh")
- **Nima:** statik `PackStore.INSTANCE` (thread-safe, qulf ostida yuklash): `full` — klaviatura tili (bitta, D-026 saqlanadi),
  `light` — imlo tekshiruvi uchun (lug'at + filtr, n-gramsiz), ko'pi bilan bitta, 2 daqiqa ishlatilmasa tashlanadi.
  Klaviatura yuklanmagan bo'lsa (Gboard) imlo tekshiruvi yengil paketni o'zi yuklaydi — `PackStoreTest` da tekshirilgan,
  8 ta parallel binder oqimida ham paket bir marta yuklanadi.
- **Nega:** bir jarayonda ikkita bir xil paket (~15 MB) bo'lmasin; imlo tekshiruvi klaviaturaga bog'liq bo'lmasin.
- **Rad etilgan:** imlo tekshiruvi faqat klaviaturaning faol tilida (Gboard foydalanuvchisi uchun ishlamas edi); har sessiyaga
  alohida paket (xotira, qayta yuklash); alohida jarayon (`android:process`) — umumiy kesh yo'qoladi.

## D-035 · Imlo tekshiruvi tilni so'z yozuvi bo'yicha tanlaydi (sessiya tili emas)
- **Sana:** 2026-10-26 (1.3.1; foydalanuvchi telefonida — HONOR, tizim tili ruscha — qizil chiziq chiqmadi)
- **Nima:** `SpellLogic.route(sessiya, so'z)`: lotin so'z → [uz, en] (inglizcha telefonda [en, uz]), kirill → [ru] faqat ruscha
  telefonda (o'zbek va inglizcha telefonda — tekshirilmaydi: inglizchada rus belgilay olmasdi, ~22 MB bekor yuklanardi); `checkAll`: birorta paket so'zni tanisa (`Result.known`) — to'g'ri; xato faqat belgilay oladigan
  paketda (`mayFlag`: o'zbek yoki sessiya tili) nomzod bo'lsa. Ruscha telefonda ingliz lug'ati faqat "taniydi".
  `PackStore` yengil paketlari — LRU, ko'pi bilan 3. Shaxsiy so'zlar har til uchun alohida (faqat o'qish, D-032 shartlari bilan).
- **Nega:** Android `Session.getLocale()` — tizim tili; o'zbek foydalanuvchilarining ko'pchiligida telefon ruscha/inglizcha.
- **O'lchov:** o'zbek lotin so'zni faqat o'zbek lug'atida tekshirish — en top-1000 so'zning 15.7% i yolg'on xato
  (`and→band`, `for→bor`); ingliz lug'ati ham belgilasa — o'zbekcha matnda 0.63% → 0.87% (`raisning→raising`). Tanlangan
  variant (ingliz faqat taniydi): Leipzig o'zbekcha matnida 0.55–0.63% belgilangan (ingliz so'zlari endi yolg'on emas).
- **Rad etilgan:** faqat sessiya tilida tekshirish (asosiy holatda ishlamaydi); `spellchecker.xml` da subtype'larni
  ko'paytirish (tizim baribir telefon tilidagi subtype'ni tanlaydi); har bir paketni teng huquqli belgilovchi qilish (yuqoridagi o'lchov).

## D-036 · Summa/son so'z bilan (NumberWords)
- **Sana:** 2026-10-26 (1.4.0, product-ideas F1)
- **Nima:** kursor raqamdan keyin turganda takliflar qatorida [so'zlar | (…) söm]; tillar uz/uzc/ru/en, qoidalar kodda (assets 0).
  So'zlashuvda har guruhdagi `bir yuz` → `yuz`, aynan `bir ming` → `ming`; gap boshida va valyuta tugmasida hujjat uslubi
  (`bir yuz`, `bir ming`). Tiyin ikki xonali (`05 tiyin`). Kursordan oldin 32 belgi (< `Predictor.WINDOW`), kursordan keyin
  1 belgi (raqam o'rtasi), faqat takliflar mumkin bo'lgan maydonda; o'rganilmaydi, saqlanmaydi.
- **Nega:** ishonchnoma, tilxat, to'lov hujjatlarida summa so'z bilan majburiy; o'zbekcha vosita hech qayerda topilmadi.
- **Rad etilgan:** avtomatik almashtirish (QAT'IY QOIDA 6 — faqat taklif); lug'atdan son jadvali; alohida uzc jadvali
  (`Transliterator.toCyrillic` yetarli); butun qism 0 (`0,50` → "(nol) söm") — linguist.

## D-037 · O'zbekcha emoji taklifi (EmojiKeywords, CLDR)
- **Sana:** 2026-10-26 (1.4.0, product-ideas F2; linguist tekshiruvi bilan)
- **Nima:** so'z kalitga aynan mos kelsa 3-taklif emoji bilan almashadi. Manba — CLDR `release-48` annotations (Unicode License
  V3, to'liq matn [[LANGUAGE-DATA]] §9) + qo'lda tuzilgan ro'yxat (`tools/emoji_kw_extra_*.txt`, `kalit -` / `kalit -🐖` —
  o'chirish). Yozilayotgan so'zga emoji faqat kalit ≥ 4 harf va lug'atdagi davomlari ≥ 2 baravar kam bo'lsa, aks holda bo'sh
  joydan keyin. Chastotali so'zlar (top-300 — faqat qo'lda ro'yxatdan, 300–3000 — CLDR'dan faqat tts nomi bo'lsa). Blocklist
  xeshiga tushgan kalitlar fayldan chiqariladi (qo'pol so'z APK'da ochiq matnda yo'q), 🖕 yo'q. Alohida sozlama yo'q
  ("Takliflar"ga bog'liq). Emoji o'rganilmaydi; "oxirgilar"ga D-018 qoidasi + `learn` bilan yoziladi.
- **O'lchov:** uz top-3000 so'zdan emoji olganlar 15% → 5.9%; yozish paytida chiqib-yo'qolish 183 → 4.
- **Rad etilgan:** CLDR `annotationsDerived` (hajm); HashMap (xotira); hamma so'zga emoji faqat bo'sh joydan keyin (foydali
  holatlar yo'qolardi); chastotali so'zlarga qattiq taqiq (`olov`, `baliq` kabi aniq otlar yo'qolardi).

## D-038 · Klaviatura o'lchami Kiçik/Örta/Katta/Juda katta (KeySize)
- **Sana:** 2026-10-26 (1.4.0, product-ideas F3)
- **Nima:** bitta int sozlama `key_size`. Qator ×0.85/1.0/1.15/1.30, harf ×0.92/1.0/1.15/1.30, Katta+ qalin, Juda katta —
  burchak belgilarisiz. Portretda takliflar qatori + klaviatura ≤ ekranning 50%, landshaftda ≤ Örta; Örta va Kiçik hech qachon
  kichraytirilmaydi (Örta = 1.3.x aynan, 258dp — regressiya yo'q). Surish chegaralari (14/9/24dp) va bir qo'l kengligi
  o'lchamga bog'liq emas (D-034). Emoji paneli D-019 bo'yicha avtomatik.
- **Nega:** keksalar va ko'rishi pastlar (Nicolau & Jorge 2012: kattaroq tugma — xato 26% → 16.6%); Samsung One UI 8.5 o'lcham
  tugmasini asboblar panelidan olib tashladi — sozlamada aniq tanlov.
- **Rad etilgan:** erkin foiz slayderi (85–130%) — 4 daraja sodda va test qilinadi; tugma enini kattalashtirish — ekran eni cheklangan.

## D-039 · Apostrofsiz yozuvni tiklash (SkeletonIndex)
- **Sana:** 2026-10-26 (1.5.0, product-ideas F1 — ilmiy asos: Náplava va b., LREC 2018 diakritika tiklash bazasi)
- **Nima:** skelet sinflari (ö/ğ/ş/ç/x↔h/' ; uzc ў/қ/ғ/ҳ/ъ) bo'yicha lug'at indeksi (`int[]`, uz ~206 KB, fonda quriladi);
  `Predictor.restorations()` — lug'at + bigram, faqat TAKLIF (D-013), tuzatishdan oldin. RATIO 20 → 5 (RestoreEval: top-3
  91.2 → 95.4%); aniqlik qoidalari: faqat belgi qo'shiladi (şox ↛ soxta), gap o'rtasidagi bosh harf — faqat atoqli ot varianti,
  to'ldirishda 20×, yozilgan so'z lug'atda f=0 bo'lsa variant ≥ 3 (linguist: jon ↛ jön).
- **O'lchov (Leipzig 3×2000):** top-1 61.7 → 93.9%, top-3 74.0 → 95.4%, yolg'on 0.45% (qo'lda — ~0.17%), KSR 4.4 → 22.5%.
  Bigram qoidasi (tester): yozilgan shakl bigramda bo'lsa ham, variant shu kontekstda ≥ RATIO marta ko'p bo'lsa tiklanadi
  (`Gap yoq` → yöq: gap→yoq 5, gap→yöq 149). Yakuniy: top-1 93.7%, top-3 95.4%, yolg'on 0.38%.
- **Rad etilgan:** neyron model (hajm, kutubxona); 2 tahrir masofasi (D-014); chastotasi 0 variant (D-015); tiklashni yon
  slotga qo'yish (linguist: top-1 93.9 → 81.2%, D-013 bo'yicha bo'sh joy so'zni almashtirmaydi — zarar faqat ko'rinishda).

## D-040 · Ehtimoliy tegish (TouchDecoder + LetterModel)
- **Sana:** 2026-10-26 (1.5.0, F2 — Goodman va b. 2002; Gunawardana va b., IUI 2010; Henze, CHI 2012; Sivek & Riley 2022)
- **Nima:** tugma markazining 70% i (langar) — doim o'sha harf; chetda Gauss tegish modeli × statik harf modeli (4/5-gram, lug'atdan,
  har til ≤ 80 KB). σ=0.40, λ=0.25 (TouchEval bilan tanlangan). Qator siljishi 4 × (n, Σdx, Σdy) — faqat xotirada, yangi maydonda
  va maydon yopilganda (kutilayotgan bosishlar) tozalanadi; "eslab qolish" o'chiq bo'lsa o'rganilmaydi. Parol/texnik/inkognito
  maydonlarida o'chiq. ⌫ bosilsa — so'z oxirigacha o'chadi. Sozlama "Aqlli tegiş".
- **O'lchov (simulyatsiya, σ=0.45):** harf xatosi −16%; tasodifiy (parolga o'xshash) satrlarda +2.3–2.6% (≤ 3%); aniq yozuvchida
  (σ=0.35) tasodifiy satrlar +4.6–6% — qabul qilindi (parol maydonida o'chiq, sozlamada o'chiriladi).
- **Rad etilgan:** λ=0.5 (tasodifiy satrlarda +6.9%); GP tegish modeli va bosim; siljishni diskka saqlash.

## D-041 · N-gram `=N` + 16 davom; ContextRanker yozildi, lekin o'chiq
- **Sana:** 2026-10-26 (1.5.0, F3 — Brants va b. 2007 stupid backoff; Kuhn & De Mori 1990 kesh; Fowler va b., CHI 2015)
- **Nima:** har kontekstga jami soni (`=N`), eng chastotali 5000 kontekstda 16 davom; baholash uchun ajratilgan gaplar (Leipzig %25,
  Tatoeba %50) n-gramga kirmaydi; eski format bilan moslik (`YA_NGRAM_OLD=1` — 1.4.0 fayllari bayt-bayt bir xil).
- **O'lchov (PredictEval):** 2 harfdan to'ldirish ru +2.5, en +3.0, uzc +1.6 pp, uz Leipzig +0.3 pp; KSR +0.1…+2.6 pp. Yangi
  `ContextRanker` ning o'z hissasi −0.2…+0.1 pp — qabul mezoni bajarilmadi, spetsifikatsiya bo'yicha faqat ma'lumot qismi yoqildi
  (`Predictor.contextRank = false`). Yaqinlik (kesh) qo'shiluvchi variantda 1.5–9 pp zarar berdi.
- **APK:** n-gram +~660 KB (1.5.0 rejasidagi +300 KB dan ko'p) — qabul qilindi: APK ~8 MB, LANGUAGE-DATA §6 chegarasi 15 MB;
  xotira kamaydi (davom so'zlari bitta nusxada).
- **Rad etilgan:** qabul chegarasini pasaytirish; to'liq Kneser-Ney (hajm); qurilmadagi neyron model (kutubxona).

## D-042 · ş pastki qatorga, nuqta vergul yoniga, 🌐 o'rniga böşliqni bosib turish
- **Sana:** 2026-10-26 (1.5.1; foydalanuvchilar talabi — 3-qatordagi ş ç yonma-yon va tor Shift/⌫ tufayli adashib bosish)
- **Nima:** o'zbek lotin: 3-qator `⇧ z x c v b n m ç ⌫` (Shift va ⌫ 1.5), pastki qator `?123 , . [böşliq 4] ' ş ⏎`. Uzc/ru/en:
  `?123 , . [böşliq 5] extra ⏎`. 🌐 tugmasi yo'q — böşliqni bosib turish keyingi yoqilgan tilga o'tkazadi (belgi burchakda);
  bitta til yoki belgilar sahifasi — klaviatura tanlash oynasi (boshqa klaviaturaga o'tish yo'li qolishi shart). Bo'sh joyda surish
  (D-034, 14dp) bilan to'qnashmaydi: surish boshlansa uzoq bosish bekor bo'ladi. `Lang.UZ.rows` — ş tuzatgich qo'shniligidan chiqdi.
- **Nega:** ş ç bir qatorda yonma-yon — tez yozganda adashish; Shift/⌫ juda tor edi; Gboard/SwiftKey ham tilni böşliq orqali
  almashtiradi — tanish usul, pastki qatorda joy bo'shaydi.
- **Rad etilgan:** ş ni ç o'rniga va ç ni pastga (ç kam ishlatiladi, lekin ikkalasini ham ko'chirish odatni ko'proq buzadi);
  🌐 ni uzoq bosishga yashirish (topilishi qiyin) — belgi burchakda ko'rinib turadi.

## D-043 · Ovozli yozish — keyinga qoldirildi (arxitektura tahlili saqlanadi)
- **Sana:** 2026-10-26 (foydalanuvchilar talabi; foydalanuvchi qarori — keyinroq)
- **Holat:** foydalanuvchi QAT'IY QOIDA 1–2 ni ovoz funksiyasi uchun foydalanuvchining ixtiyoriga qoldirishga rozi (mikrofon va
  internet — faqat xohlaganlarga), xavfsizlik birinchi o'rinda. Amalga oshirish keyinga qoldirildi.
- **Muhim texnik fakt:** Android'da INTERNET ruxsatini foydalanuvchi yoqib-o'chira olmaydi (o'rnatishda avtomatik beriladi);
  RECORD_AUDIO — foydalanuvchi beradi. Klaviaturaga INTERNET qo'shilsa "ruxsatsiz" kafolati telefon darajasida yo'qoladi.
- **Tavsiya etilgan arxitektura:** alohida ilova "Yangi Alifbo Ovoz" (o'z paketi, faqat ovoz uchun ruxsatlar); asosiy klaviatura
  0 ruxsat bilan qoladi; 🎤 tugmasi ovoz ilovasini chaqiradi, u yozilgan matnni ko'rmaydi, faqat ovoz → matn qaytaradi.
- **Tanish variantlari (tanlanmagan):** (1) telefonda oflayn — Whisper/Vosk (o'zbekcha), model 40–250 MB, SHA-256 bilan bir marta
  yuklash yoki ilova ichida, ovoz telefondan chiqmaydi, native kutubxona kerak; (2) bulutli ASR — sifat yuqori, lekin ovoz
  chiqadi, API kalitini APK'ga joylab bo'lmaydi → o'z proksi serveri, to'lov, server xavfsizligi; (3) tizim ovozli kiritishiga
  o'tish (`switchInputMethod`) — ruxsatsiz, lekin tanishni Google qiladi.
- **Rad etilgan:** klaviatura APK'siga to'g'ridan-to'g'ri INTERNET/RECORD_AUDIO qo'shish (asosiy maxfiylik kafolati yo'qoladi).

## D-044 · Qo'shimchali shakllar (Suffixes)
- **Sana:** 2026-10-26 (1.6.0, product-ideas F1)
- **Nima:** lug'atda yo'q o'zak + qo'shimcha zanjiri (`uz_suffixes.txt` — 933 zanjir, faqat qo'shimchalar, so'zsiz; qoidalar
  UzMorph bilan bitta manba) — bo'sh o'rinlarga to'ldirish va to'g'ri shaklni tuzatmaslik; n-gram o'zgarmaydi (D-010 dan farqi).
  MIN_STEM_FREQ 20 → 3 (to'ldirish 19% → 41%), SUFFIX_KEEP_FREQ = 100 (linguist o'lchovi: 20/50/100/200 orasida eng yaxshi
  muvozanat — yolg'on tuzatish 1.21%, o'rta chastotali opechatka −2.6 pp ochiq). linguist: yozish davomida tugallanadigan
  shakl ham himoyalanadi (`oilamizd` ↛ oilamiz; 19.9% → 6.8%).
- **2026-10-27:** qo'shimchalar tartibi (`UzMorph.follows`): ravishdosh/`-moqda` dan keyin faqat shaxs/bog'lama, keyin faqat
  `-lar/-mi/-ku`; sifatdosh + `-li/-lab` yo'q. Lug'atda ot bo'lib turgan fe'l shakli (`verbTail`: `olib`, `borayotgan`) —
  fe'l dalili `-moq` yoki `o'zak+di/gan/sa/ma…` (`-moq` qo'shilishiga bog'liq emas), ravishdosh uchun lug'atda ot shakllari
  (`+ni/ga/lar/i…`) bo'lmasligi shart (`talab`, `kitob` — ot qoladi), dalilsiz `-ib` f ≥ 100 (`ajoyib`). Rad etilgan: `-ti`
  dan keyingi tartib (`körsatiladi` = kör+sa+ti+l+a+di kabi noto'g'ri tahlillar to'g'ri shakl beradi — to'ldirish yo'qolardi),
  kelishik + kelishik taqiqi (`yoz+ganini` xuddi shunday), qisqa o'zakni turi bo'yicha tanlash (`xohlaydini`, `aytaga` chiqdi).
- **2026-10-27 (linguist 1.7.0):** `follows` — `-a/-di/-ti/-i` dan keyin `n t k in ir iz çi inçi nçi ki` yo'q, `-k` faqat
  `di/ti/sa/mi` dan keyin (`bilan`, `oldin`, `oltin` endi fe'l emas; `kelan, keldin, kelmak` — wellFormed emas; `kettik,
  bormikin, olmadimikin, qolay, qilayapti` qoladi); `-ki` VERB'da (bog'lama, `olibdiki`), undan keyin faqat kelishik/`-day/-ku`.
  `SHORT_VERB` + `öl öp öç oç` (`öt`, `oq` — ot ham, qo'shilmadi). Leipzig ajratilgan qismi, lug'atda yo'q 69 345 token:
  wellFormed 47.94 → 47.89% (60 tur chiqdi — asosan k/q xatoli `çiziklar, ortik, quruklik`; 34 tur qo'shildi — `öçadi, ölsa,
  yuvgan`). `ti` ni ham qo'shish linguist variantidan farqi — faqat `ol+ti+n` (oltin) chiqdi. Rad etilgan: jadvalda 2 harfli
  o'zakli so'z ot shakllariga ega bo'lsa (`dengizda`) fe'l tahlilini sanamaslik — `oldi, olgan, olib` sanoqlari ham ~10% tushdi;
  `de+ngiz` (buyruq: deng/dengiz) va `ye+r` grammatik jihatdan to'g'ri — qoldirildi (lug'atdagi so'zlar, zarari faqat sanoqda).
- **2026-10-27 (1.8.0 yakuniy, tester):** o'zgarmas so'zlar (`UzMorph.INVARIANT`: lekin, biroq, çunki, yoki, faqat, bilan,
  uçun, haqida…) ot o'zagi emas — `Suffixes.complete` ularga zanjir qo'shmaydi (`lekinni, çunkiga` edi: f ≥ 3 har so'z o'zak
  bo'lardi), imloda faqat yuklama (`faqatku`), generator ham ularni o'zak olmaydi. Korpusda (Leipzig) `so'z+ni/ga/da` deyarli 0
  bo'lganlar tanlandi; ot ham bo'ladiganlar kirmadi: `hali` (hal+i), `qadar`, `bois` (boisdan 60), `yana` (yanada), `emas/ekan`.
  O'lchovlar o'zgarmadi (SuffixEval M2/M7, SpellEval 0.57%).
- **Ochiq (linguist):** lug'atda 276 ta `-moq` fe'l yo'q
  (olmoq, bilmoq, yozmoq…), `kompyyuter` kabi yy xatosi — lug'at bosqichida tuzatiladi ([[ROADMAP]]).
- **Rad etilgan:** qat'iy skelet-faqat filtr (opechatka −3.7 pp); jadvalni f ≥ 1 o'zaklardan qurish; `+ni` chiplari.

## D-045 · Noto'g'ri joylashuvda yozilgan so'z (LayoutSwap)
- **Sana:** 2026-10-26 (1.6.0, F2)
- **Nima:** boshqa yozuvdagi yoqilgan til uchun to'liq paket emas, top 15 000 so'z (uz 22 000) — front-coding ro'yxat, xotirada
  64-bit FNV xeshlar (D-026 saqlanadi). Moslash `Layouts` tugma joyi bo'yicha (qo'lda xarita emas); faqat taklif (D-013),
  bosilganda til almashadi; o'rganilmaydi, "yashirish" faqat sessiyada; taklif oddiy taklif yo'liga tushmaydi (privacy-guard).
  3 harfli natija faqat chastota darajasi ≤ 2 bo'lsa (linguist: `nez` ↛ туя).
- **O'lchov (SwapEval):** tiklash 80.2–93.2%, yolg'on ≤ 0.006%; uz uchun 15 000 so'z yetmadi (66%) — UzMorph + 22 000 bilan 83.4%.
- **Rad etilgan:** ikki paket xotirada (D-026); avtomatik almashtirish (D-013); uz 25 000 (APK +220 KB dan oshadi).

## D-046 · Emoji qidiruvi (EmojiSearch, alohida qidiruv jadvali)
- **Sana:** 2026-10-26 (1.6.0, F3)
- **Nima:** emoji panelida qidiruv qatori (takliflar qatorining eng ustun holati, balandlik o'zgarmaydi — D-019). Tugmalar faqat
  xotiradagi so'zga yoziladi — ilovaga yuborilmaydi (barcha tugma yo'llari to'silgan, privacy-guard tasdiqladi), o'rganilmaydi,
  saqlanmaydi, maydon almashganda tozalanadi. Alohida `emoji_search_<til>.txt` — CLDR release-48 chastota filtrisiz + qo'lda
  kundalik so'zlar, filtrlar (stop-ro'yxat, linguist o'chirishlari, blocklist xeshi, 🖕) saqlangan; takliflar qatori eski
  `emoji_kw_*` da (bayt-bayt o'zgarmagan). Tartib: aniq → prefiks (emojilar navbat bilan) → diakritikasiz → o'zak.
- **O'lchov (mustaqil 170 so'rov):** uz to'liq so'z 95%, 3 harf 90%, eski alifbo 85% (chegarada; saralash qoidasi bu to'plam
  natijasini ko'rgandan keyin o'zgargan — yangi mustaqil to'plam bilan qayta tekshirish kerak), ru 94%, en 97%, noo'rin 0.
- **Rad etilgan:** qidiruv uchun ilovaning matn maydoni (matn ilovaga tushardi); takliflar jadvalini kengaytirish (D-037 sifati buzilardi).

## D-047 · Lug'at generatori: `-moq` fe'llar, `yy` xatosi, hunspell'siz qayta qurish
- **Sana:** 2026-10-27
- **Nima:** `tools/build_dict.py` da (1) hunspell `.dic` dagi undosh + `yy` + unli → bitta `y` (52 so'z, faqat kirill `ь`+`ю/я/е/ё`
  izi; unlidan keyingi `tayyor, sayyoh, muayyan` o'zgarmaydi), tuzatilgan `.dic` nusxasi hunspell'ga beriladi — korpusdagi
  `kompyuter*` endi tashlanmaydi; (2) `add_moq_verbs`: o'zak+`gan` (k/q dan keyin `kan/qan`) va o'zak+`di` bor, kamida 4 xil
  dalil shakli (`-ib/-b, -may, -adi/-ydi, -yapti, -sa, -moqda, -gani…`), yig'indisi ≥ 20, o'zak ≥ 3 harf yoki `UzMorph.SHORT_VERB`
  → `o'zak+moq`, chastota = yig'indi // 200 (mavjud `-moq` lar mediani ~1/150), kamida 1 (UzMorph `f ≥ 1` talab qiladi).
  Inkor (`ol+ma+gan` → `olmamoq`) va `-ar` sifatdoshi (`böl+ar+kan`) olinmaydi. 196 fe'l qo'shildi, 1 tasining chastotasi 0 → 1.
  (3) `tools/extra_words_uz.txt` — qo'lda so'zlar (Telegram 10, Instagram 5). (4) `--fix <eski uz_words.txt>` rejimi:
  hunspell dasturisiz (Windows) — hunspell qarori eski lug'atdan tiklanadi; `YA_NO_FIX=1` bilan bayt-bayt bir xil natija
  (tiklash to'g'riligi tekshirilgan), ikkinchi marta ishga tushirish ham bir xil (idempotent).
- **O'lchov:** `SpellEval` yolg'on chiziq 0.67/0.59/0.62% → 0.57/0.49/0.52%; `SuffixEval` M1 wellFormed 9.36% → 10.03%,
  KSR 30.44 → 30.61%, M5 98.2% (o'zgarmadi), M5b 94.9 → 94.0% (`bormoqa` endi to'g'ri tuzilgan deb hisoblanadi), M4 1.2 → 1.4%.
- **Rad etilgan:** ROADMAP mezoni yig'indi ≥ 50 (124 fe'l; 20–50 oralig'i qo'lda ko'rildi — yolg'on o'zak yo'q, `kiyinmoq`,
  `yetişmoq` kabi kundalik fe'llar); `-moq` ni f = 0 bilan qo'shish (UzMorph uni o'zak deb olmaydi); UzMorph'da fe'l o'zagini
  `-gan/-di` dan ish vaqtida aniqlash (har tekshiruvda qo'shimcha qidiruv, `organ`/`vagan` kabi yolg'on o'zaklar); `öt` ni
  `SHORT_VERB` ga qo'shish (`öt` — ot ham; ochiq).

## D-048 · Butun matnni tiklash ("Aa", TextRestorer)
- **Sana:** 2026-10-27 (1.7.0 F1, product-ideas)
- **Nima:** "Aa" bosilganda apostrofsiz/belgisiz so'zlar ham gap konteksti bilan tiklanadi (`ozbekiston togri yol` →
  `Özbekiston töğri yöl`, uzc `кандай ахвол` → `қандай аҳвол`). Nomzodlar `SkeletonIndex` dan, gap bo'yicha Viterbi (bigram +
  o'ng kontekst). Yangi o'qish/saqlash yo'q — D-023 doirasi; shaxsiy so'zlar faqat o'qiladi; ⌫ — asl matn.
- **Spetsifikatsiyadan farq:** `KEEP_BONUS` faqat korpusda uchragan (f > 0) yozilgan shaklga (lug'atda f=0 yozuv variantni
  to'smasin; M1 63.7 → 76.9%).
- **O'lchov (Leipzig, D-041):** to'g'ri shakli korpusda bor so'zlar 96.0% (barcha ta'sirlangan so'zlar 76.9% — 16% ning to'g'ri
  shakli lug'atda umuman yo'q), yolg'on o'zgarish 0.37%, 1000 so'z 10–15 ms. M4 (Viterbi ≥ greedy + 0.5 pp) bajarilmadi: uz −0.12,
  uzc +0.15 pp; linguist chat sinovida (50 gap) yolg'on o'zgarish Viterbi 1/156, greedy 2/156 (`som baliq`) — **Viterbi qoldi**.
- **Rad etilgan:** neyron diakritika (Mark-38M — ONNX, 42 MB, D-002); greedy; f ≥ 10 yozuvga katta bonus (M1 −3.15 pp).

## D-049 · Söz ustida tuzatiş: kursordan keyin ≤ 32 belgi o'qiladi (foydalanuvchi roziligi)
- **Sana:** 2026-10-27 (1.7.0 F3)
- **Nima:** kursor so'z ichida (yoki so'z oxirida, keyin matn bor) bo'lsa takliflar butun so'z uchun, tanlansa butun so'z
  almashadi (`WordAtCursor`). Eski `onPick` bu holatda matnni buzardi (`kitob obni`) — baholashda 100% holatda.
- **Maxfiylik (QAT'IY QOIDA 4 ga qo'shimcha):** kursordan keyin ko'pi bilan `WordAtCursor.AFTER_WINDOW` = 32 belgi; faqat
  xotirada, keyingi yangilanishgacha; parol va o'rganilmaydigan maydonlarda (`learnField`, `sensitiveField` — o'qishdan OLDIN)
  umuman o'qilmaydi; matn oxirida yozilayotganda qayta o'qilmaydi (`afterEmpty`). **Foydalanuvchi bu qo'shimchaga 2026-10-27 da
  aniq rozilik berdi** (so'ralgan: "Qoidaga shu qo'shimchani kiritamizmi?" → "Ha, ruxsat"). privacy-guard: shartlar bajarilgan.
- **O'rganish:** kursor so'z ichida (eski so'zni tuzatish) — o'rganilmaydi; so'z oxirida va so'zni foydalanuvchi o'zi yozgan —
  `onPick` dagi kabi o'rganiladi (tester); ko'rsatilgandan keyin matn o'zgargan bo'lsa — hech narsa qilinmaydi, takliflar yangilanadi.
- **Rad etilgan:** kursordan keyingi matnni o'qimasdan faqat chap bo'lakni almashtirish (so'z qoldig'i qoladi); kattaroq oyna.

## D-050 · Tushib qolgan bo'sh joy (SpaceSplit) — mezon to'liq bajarilmasa ham yoqiq
- **Sana:** 2026-10-27 (1.7.0 F2)
- **Nima:** lug'atda yo'q yopishgan so'z (`olibkeldim` → `olib keldim`, bo'sh joy o'rniga qo'shni harf ham) — faqat taklif
  (D-013); ikki so'zli taklif hech qachon o'rganilmaydi va yashirilmaydi (privacy-guard). Chastota million so'zga, har til
  uchun `minFreq`; `GLUE` — chap bo'lak + o'ngning boshi lug'atdagi so'z boshi bo'lsa bo'linmaydi; qo'shimchali shakl bo'linmaydi.
- **O'lchov (SpaceEval):** top-3 tiklash uz 53–55%, uzc 69–71%, ru 61–62%, en 75–78% (mezon ≥ 75% — uz/ru bajarilmadi);
  yolg'on bo'linish hamma tilda ≤ 0.17% top-3, ≤ 0.08% o'rtada; linguist: to'g'ri uzun so'zlarda 0/45. PredictEval o'zgarmadi.
- **Qaror:** `Predictor.spaceSplit = true` — yolg'on bo'linish juda past, uz/ru dagi yetishmovchilik ma'lumot cheklovi
  (lug'atning 63% so'zi f=0, chat so'zlari kam: `qalaysan` f=1). Spetsifikatsiyadagi "o'chirish" qoidasi ongli ravishda bekor qilindi.
- **Rad etilgan:** f=0 bo'lakni qabul qilish (uz R3 ≤ 71%, lekin FP3 0.65%); avtomatik bo'sh joy qo'yish (D-013).

## D-051 · O'zbek lug'ati: viktorina va bosh harf tozalash, qo'lda chat leksikasi, kelishik oxiri qoidasi
- **Sana:** 2026-10-27 (1.8.0, linguist auditi T1–T5)
- **Nima:** (1) uzlib `processed.csv` dan faqat to'g'ri javob (correct_word — javob varianti; boshqa turlar — savol matni
  shablonsiz + javob) — `build_dict.corpus_lines`, `build_ngrams` ham shundan; `STOP_NAMES` faqat gap boshidagi yoki bosh harfli
  shaklni tashlaydi (`stop_name`). (2) Bosh harf: gap o'rtasida ≤ 2 marta bosh harf, hunspell `.dic` dagi eng uzun o'zagi kichik
  harfli (`CaseRule.common_lower`) va Leipzig lotin gaplarida atoqli ot emas (bosh harf ≥ 3 va > 2 × kichik) — kichik harf;
  `YA_LEIPZIG` berilmasa qoida qo'llanmaydi (ogohlantirish), D-041 ajratilgan gaplari ishlatilmaydi; `--fix` da shu kalitlar
  uchun "kichik harflisi rad etilgan" tiklanmaydi. `--fix` endi eski chastotani saqlamaydi (faqat `YA_NO_FIX=1` tekshiruvida) —
  aks holda viktorina chastotalari abadiy qolardi; yangi fayl bilan qayta ishga tushirish — bayt-bayt bir xil. (3) Chat
  leksikasi qo'lda (`extra_words_uz.txt`, linguist mezoni: yangi alifbo imlosi, uzc f ≥ 50 / sharhlarda ≥ 2 / top-300 fe'lning
  sen/siz shakli, chastota rang bo'yicha, men/bu/siz dan past) + `seed_phrases.txt` 455 gap. (4) Vergul bigramni uzmaydi:
  bo'lak boshi `<s>`, oldingi bo'lak oxiri → keyingi bo'lak boshi bigrami (trigramsiz). (5) `UzMorph.afterCase`: ot zanjirida
  kelishikdan (`ga ka qa ni ning dan tan da`) keyin faqat yuklama/bog'lama; fe'l zanjirida o'zakdan keyingi `-ing/-ingiz/-ng/-ngiz`
  (buyruq) dan keyin faqat `-lar` (`UzMorph.label`, `"!x"` belgisi); `Suffixes.complete` — uzun o'zak qoldig'i jadvalda turi
  bilan (N; V — faqat eng chapdagi o'zak fe'l bo'lsa; `-dir` istisnosi), faqat fe'l o'zagiga (`yubor`) buyruqdan boshlanuvchi
  ot zanjiri yo'q. Python nusxasi (`build_suffixes.py`) — bir xil, `SuffixesTest` har qatorni tekshiradi.
- **Nega:** viktorina `qay/biri/töğri` ga sun'iy chastota va ataylab xato so'zlarni bergan (`qa` → qay); 774 oddiy so'z gap
  o'rtasida bosh harf bilan taklif qilinardi; chat so'zlari lug'atda yo'q yoki f ≤ 3 (`söm:9`, `qalaysan:1`); `taksigani`,
  `yuboringni` kabi grammatik xato takliflar.
- **O'lchov (docs/TESTING.md):** mustaqil chat to'plami (`tests/data/chat_uz.txt`, 200 gap, seed bilan so'zma-so'z va 4-so'zli
  bo'lak bo'yicha ham kesishmaydi): keyingi so'z 9.4 → 15.5%, 2 harf 35.7 → 43.2%, KSR 38.2 → 43.8%; uzc chat 10.4 → 14.8 /
  33.5 → 39.0 / 35.0 → 39.0%; Leipzig uz 5.8/24.1/39.3/30.2 → 5.8/23.8/39.3/30.1, uzc o'zgarmadi; SpellEval 0.56 → 0.57%
  (166 → 168 so'z); SuffixEval M2 43.6/46.5 → 42.2/45.8% (viktorina chastotasi bilan o'tgan o'zaklar f < 3 ga tushdi —
  `masjid 3 → 2`), M4 1.7 → 1.9%, M7 7.0%, M5/M5b (o'sha so'zlar ro'yxati) 98.2/94.2 → 98.2/94.7%; SpaceEval uz R3 54.8 → 54.9%,
  FP3 0.09 → 0.10%. APK ≈ +3.4 KB.
- **Rad etilgan:** Leipzig chastotasini lug'atga qo'shish (T10 — chat −4 pp, SpellEval 0.80%); uzlib `meaning` turidagi noto'g'ri
  variantlarni ham sanash (ularning bir qismi ham ataylab xato — `Kobul/Qobul/Qabul`); yo'qolgan 28 haqiqiy fe'l `-moq` shakli
  qo'lda f = 1 bilan qaytarildi (`uyalmoq, yutmoq, kesmoq…` — UzMorph fe'l zanjiri uchun), ataylab xatolari (`yoşarmoq, sovqotmoq,
  yetkizmoq`) — yo'q; seed'ni chat to'plamiga moslash (to'plam mustaqil yozildi, ustma-ust gaplar seed'dan olib tashlandi);
  `EmojiKeywordsTest` chegaralari: top-200 5 → 6%, top-3000 6 → 7% (yangi tushganlar — qo'lda emoji berilgan chat so'zlari
  `qalaysan, xöp, okey, salom`; CLDR so'zlari ko'paymadi) — qabul qilindi, linguist ko'rib chiqishi kerak.
- **Ochiq:** `yuboring` → `yuboringiz` (lug'atda yo'q, to'g'ri), lekin `okey` → okeyni/okeyga (f=20 o'zak, ot zanjirlari);
  `nimaga` → `nimagadir, nimagaki` (lug'atdagi so'zlar); Leipzig 2 harf −0.3 pp (chegarada).

## D-052 · Boshqa til rejimidagi o'zbekcha so'z (CrossLang) va tinish maslahati (PunctHints)
- **Sana:** 2026-10-27 (1.8.0 F1, F2; product-ideas tadqiqoti, linguist bahosi)
- **CrossLang — nima:** English rejimida `yaxshimisiz` → `yaxşimisiz`, Русский rejimida `кандай` → `қандай`/`qanday` — faqat
  taklif (D-013), tanlansa klaviatura o'zbek tiliga o'tadi; mavjud swap ro'yxatlari (D-045), o'rganilmaydi, yashirish faqat
  sessiyada. Gap o'rtasidagi bosh harfli so'z va bosh harfli natijaga taklif yo'q (linguist: rus matnidagi o'zbek ismlari
  99 tadan 49 tasida yolg'on taklif); o'zgarishsiz natija o'ng slotda; `хоким/махалла/сум` istisno; tutuq varianti (`malumot`
  → `maʼlumot`). O'lchov (CrossEval): R1 en→uz 77.5% (atoqli otlarsiz 85.9%; mezon 80% — atoqli ot qoidasi sabab bajarilmadi),
  en→uz apostrofsiz 77.1%, ru→uzc 73.4%, ru→uz 77.2%; yolg'on FPc 0.002/0.050%, FPt 0.29/0.36% — **yoqiq** (D-050 tamoyili).
- **PunctHints — nima:** vergul (uz/uzc: lekin, ammo, biroq, çunki, balki — shart bilan; ru: а, но, чтобы, если, потому,
  который), so'roq (`-mi` + yopiq ro'yxat `bormi, emasmi, kerakmi…`, `-gan`, `-misiz/-misan`; `ekanmi/şartmi` yo'q), defis
  faqat `yil` (1000–2100), 12 oy, sinf, kurs, asr, modda, band (rasmiy imlo; `daraja, örin, guruh` — sanoq son, olib tashlandi).
  Har qoida PunctEval aniqligi ≥ 88–90% bilan kirdi; en ro'yxati bo'sh (but 83%, which 42%). Olmoshdan keyingi `lekin`
  (yuklama) — maslahat yo'q.
- **Maxfiylik:** faqat `Predictor.WINDOW` va mavjud D-049 o'qishi (`afterOk` — kursordan keyin harf bo'lsa vergul/defis yo'q,
  yangi o'qish emas); maslahat faqat o'rganiladigan maydonda. **Yangi o'rganish yo'li:** vergul maslahati tanlanganda
  bog'lovchining o'zi (qat'iy ro'yxatdan) — faqat foydalanuvchi o'zi yozgan bo'lsa (`typedByUser`, `canLearn`, `!neverLearn`)
  o'rganiladi, onPick dagi kabi. privacy-guard: qoidalar buzilmagan.
- **Rad etilgan:** umumiy/avtomatik vergul bashorati (D-013, aniqlik past); uz→en, uzc→ru CrossLang (kod almashinuvi gap ichida);
  defisni korpus aniqligi bo'yicha o'chiq qoldirish (korpus — eski gazeta odati, rasmiy qoida aniq).

## D-053 · Klaviatura nimani biladi (LearnedList) — eslab qolinganlarni ekranda ko'rsatish
- **Sana:** 2026-10-27 (1.8.0 F3)
- **Nima:** sozlash ekranida eslab qolingan so'zlar, iboralar va yashirilganlarni ko'rish, qidirish, bittalab o'chirish/qaytarish.
  Sabab: maxfiylik va'dasini ko'rinadigan qilish (Citizen Lab 2024: 9 klaviatura sotuvchisidan 8 tasida tugmalar tarmoqda ochiq),
  adashib o'rganilgan so'zni butun tilni tozalamay o'chirish.
- **QAT'IY QOIDA 4 ga zid emas (privacy-guard):** yangi o'qish va saqlash turi yo'q — ekranga faqat allaqachon shifrlangan
  saqlangan ma'lumot (so'z + soni, ibora + soni, yashirilganlar) chiqadi. Himoya: `FLAG_SECURE` (skrinshot, oxirgi ilovalar),
  avtomatik to'ldirish xizmatlaridan yopiq (`IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS`, API 26+ reflection), log/nusxa/
  eksport yo'q, qidiruv maydoni o'rganilmaydi, fonga o'tganda yopiladi va xotiradagi nusxa tashlanadi; o'chirish — mavjud
  atomar shifrlangan `save()`, `loadFailed` da o'zgartirish yo'q; Keystore ishlamasa xabar halol ("faqat hozirgi seansda").
- **Kelishuv (ochiq):** qulfi ochiq telefonni olgan odam endi butun ro'yxatni ko'ra oladi (avval faqat takliflar orqali,
  parcha-parcha). Variant — ochishdan oldin qurilma qulfini so'rash (`KeyguardManager.createConfirmDeviceCredentialIntent`,
  API 21) — keyingi bosqichda ko'rib chiqiladi.
- **Rad etilgan:** eksport/zaxira (D-006); ro'yxatni klaviaturaning o'zida ko'rsatish (boshqa ilova ustida — ko'rinib qolishi mumkin).

## D-054 · Morfologik tuzatish (MorphFix) — mezon to'liq bajarilmasa ham yoqiq
- **Sana:** 2026-10-27 (1.9.0 F1; asos — Sirts 2012 noisy-channel, linguist T6)
- **Nima:** lug'atda yo'q so'zdagi opechatka: `Corrector` 1-tahrir nomzodlari, qabul — lug'atdagi o'zak (f ≥ 20) + `uz_suffixes.txt`
  jadvalidagi zanjir (UzMorph bilan yagona qoidalar manbai); ball — o'zak va zanjir chastotasi, k↔q g↔ğ h↔x bonusi. Faqat taklif
  (D-013), `guard` (yozilayotgan to'g'ri shakl) va gap o'rtasidagi atoqli otda ishlamaydi, SpaceSplit taklifidan keyin turadi.
  Tanlangan nomzod oddiy tuzatish kabi `mine` + `canLearn` + `neverLearn` sharti bilan o'rganiladi (privacy-guard: qoidaga mos).
- **O'lchov (MorphFixEval):** lug'atdagi o'zakli shakllar top-3 2.2 → 73.5% (mezon 75%), lug'atda yo'q barcha so'zlar 0.9 → 16.5%
  (mezon 55% — erishib bo'lmaydi: bunday so'zlarning atigi 20% i f ≥ 20 o'zakli to'g'ri shakl), o'rtadagi aniqlik 81.3%,
  yolg'on 0.195% (≤ 0.3 pp); RecorrectEval uz opechatka top-3 +2.4…+2.9 pp; boshqa eval'lar o'zgarmadi (M7 +0.2 pp).
  **Qaror:** yoqiq (D-050 tamoyili — yolg'on chegarada). `Suggester.find` faqat `lowerBound` o'rnini tekshiradi (tezlik).
- **Rad etilgan:** jadvalda yo'q zanjirlarni qabul qilish (yolg'on 0.37–0.48%); qisqartiruvchi nomzodlarni taqiqlash (R −1.7 pp).

## D-055 · Oson yoziş (TapFilter): sakrash filtri faqat "Keksalar uçun" orqali, xom geometriya bo'yicha
- **Sana:** 2026-10-27 (1.9.0 F2; asos — Nicolau & Jorge 2012, Kim & Tan 2015)
- **Nima:** 150 ms ichida o'sha joyga (eng yaqin tugma bir xil yoki 0.5 tugma kengligi ichida) qayta tegish tashlanadi, agar harf
  modeli qo'sh harfni kam ehtimolli desa (P < 0.05); qaror TouchDecoder'dan OLDIN, xom geometriya bo'yicha (tester: dekoder
  tanlagan harf bo'yicha qaror qo'shni harf yozardi — 11–22%). Uzoq bosish "Avto" — tizim `getLongPressTimeout` ga bo'ysunadi
  (barcha joylarda: variantlar, ⌫ takrori, böşliq, emoji ⌫, takliflar). Yuqori kontrast mavzu (matn 17.4:1, chegara bilan),
  tugma ovozi `AudioManager.playSoundEffect` (ruxsatsiz; parolda barcha tugma bir xil ovoz).
- **O'lchov (TapEval, dekoder bilan):** sakrash olib tashlash uz 95.3%, uzc 94.8%; qo'shni harfga o'tish 0.16/0.27%; qo'sh harf
  yo'qolishi keksa profilda 0%. Tez profilda ≤ 1% mezoni bajarilmadi (4%) — **filtr faqat "Keksalar uçun" tugmasi bilan yoqiladi**,
  keyin alohida almashtirgich bilan o'chiriladi.
- **Rad etilgan:** VIBRATE bilan tebranish kuchi (ruxsat kerak); 200 ms oyna (qo'sh harf yo'qoladi); filtrni hammaga yoqish.

## D-056 · Özgarişni körsatuvçi takliflar (DiffMarks)
- **Sana:** 2026-10-27 (1.9.0 F3)
- **Nima:** taklif yozilgan so'zdan farq qilsa, o'zgargan/qo'shilgan harflar rang va 2dp chiziq bilan belgilanadi (`togri` → t**ö**ğri);
  `sh/ch/o'/g'` → bitta harf bitta almashtirish; o'chirilgan harf, faqat katta-kichik harf, boshqa yozuv, qo'shilgan bo'sh joy —
  belgisiz. TalkBack: "töğri, özgariş: ö, ğ". Belgi rangi har mavzuda ≥ 4.5:1 (`DiffMarks.color`). Maqsad — yangi alifboni
  o'rganayotganlar va o'quvchilar (2027-04-22 dan). Yangi o'qish/saqlash yo'q; parolda takliflar yo'q.
- **O'lchov (DiffEval):** apostrofsiz va opechatka holatlarida belgilar 100% to'g'ri o'rinda, toza prefiksda yolg'on belgi 0%.
- **Rad etilgan:** tanlashdan keyin "x → h" izohi (keyingi so'z bashoratini yashiradi); mashq ekrani (D-031).

## D-057 · Foydalanuvchi qarorlari (2026-10-27): ochiq kod, lug'at eksporti, "Aa" imlo tekshiruvi
- **Ochiq kod / F-Droid:** hozircha YO'Q — repo private qoladi (keyinroq qaytiladi).
- **Shaxsiy lug'at eksport/import (parol bilan):** YO'Q — D-006 o'zgarmaydi, eslab qolinganlar faqat shu telefonda.
- **"Aa" → butun matnni imlo bo'yicha tekshirish:** HA (ruxsat berildi). Shart: faqat foydalanuvchi bosganda, D-023 doirasidagi
  o'qish (belgilangan yoki butun maydon, faqat xotirada), hech narsa saqlanmaydi/o'rganilmaydi; D-023 maqsadi shu bilan kengayadi.
  Keyingi bosqichda product-ideas spetsifikatsiya qiladi.

## D-058 · Foydalanuvchi qarorlari (2026-10-28): Tekşiriş xotirasi, surib yoziş beta, FUTO korpusi
- **Tekşiriş (2.0 F1):** sessiya davomida topilgan xato so'zlar va ularning o'rni xotirada turadi (D-023 dagi "keyingi tugmagacha"
  dan uzoqroq) — **rozilik berildi**. Shart: to'liq matn tahlil tugashi bilan tashlanadi, diskka hech narsa yozilmaydi, sessiya
  yopilganda (✕, maydon almashishi, klaviatura yopilishi) hammasi tozalanadi. CLAUDE.md QAT'IY QOIDA 4 ga qator qo'shildi.
- **Surib yoziş (2.0 F2):** beta, **standart o'chiq**; eng ehtimolli so'z darhol yoziladi (ongli surish harakati — D-040 ehtimoliy
  tegish tamoyili), boshqa variantlar takliflar qatorida — D-013 ga istisno sifatida tasdiqlandi.
- **FUTO Swipe korpusi (MIT):** bir marta yuklab olishga ruxsat — faqat `tests/` da baholash uchun, APK'ga kirmaydi, SHA-256 tekshiruvi bilan.
- **"Tekşiriş" joyi:** "Aa" tanlovi ichida (product-ideas tavsiyasi).

## D-059 · Tekşiriş (2.0): turlar, MORPH o'chiq, o'lchovlar
- **Sana:** 2026-10-28 (2.0 F1; linguist B/C bahosi)
- **Nima:** "Aa" → Tekşiriş butun matnni RESTORE (Viterbi), MIXED, TYPO, SPLIT, JOIN (`kitob ni` → `kitobni`), PUNCT bo'yicha tekshiradi;
  xatolar takliflar qatorida birma-bir, xato so'z `setSelection` bilan belgilanadi, tuzatish faqat bosilganda (`found` solishtiriladi),
  ⌫ — qaytarish. Maxfiylik — D-058. Matnda eski alifbo/apostrofsiz so'z bo'lsa "Aa" qisqa bosish avval tiklaydi, Tekşiriş —
  ikkinchi bosishda yoki bosib turganda.
- **O'lchov:** A (sun'iy, Leipzig) — toza matnda yolg'on 0.88% (≤ 1%), topish 61.3%, birinchi taklif 89.6%; B (linguist, 500 gap) —
  topish ~86%, top-1 ~92%, "qiyin to'g'ri" gaplarda belgi ≤ 1.1%; C (haqiqiy sharhlar, 200 belgi) — 72.4% (≥ 70%).
- **MORPH (MorphFix) Tekşirişda o'chiq** (`KIND_ON[MORPH]=false`): B da top-1 3/11 (27%), C da 0/3, to'g'ri SPLIT ni to'sadi
  (`Yaxşidam`). Klaviatura takliflaridagi MorphFix (D-054) o'zgarmaydi. Qayta yoqish shartlari — ROADMAP linguist "M" yozuvi.
- **Ochiq:** ProofEval B bo'linmasi (B1: hashCode juftligi turga bog'liq) va PUNCT kesishma sanog'i (B2) — o'lchov xatolari,
  keyingi bosqichda tuzatiladi (D-041 B yozuvi bilan); TYPO tartibi (`hato` → hatto), UzMorph `-ga/-ka/-qa` yumshoqligi.
- **Rad etilgan:** "hammasini tuzat" (D-013); ilova matni ustida chiziq (ruxsat kerak).

## D-060 · Pastki qator: nuqta bo'sh joyning o'ngida
- **Sana:** 2026-10-29 (foydalanuvchi talabi)
- **Nima:** harflar sahifasining pastki qatorida nuqta va tutuq (ru/uzc — `ъ`) o'rin almashdi: `?123 , ' [böşliq] . ş ⏎`
  (uzc/ru/en: `?123 , extra [böşliq] . ⏎`). Kengliklar, variantlar (`. → ? ! … :`, `' → ʼ ‘ ’`) va ş ning ç ostidagi joyi o'zgarmagan.
- **Nega:** odatiy klaviaturalarda (Gboard, SwiftKey) nuqta bo'sh joyning o'ngida — foydalanuvchilar shunga moslashgan.
- **Ta'siri:** `LayoutSwap` panjarasi (harf/tutuq tartibi `'ş`) o'zgarmaydi; belgilar sahifasi (`symBottom`) o'zgarmagan. D-042 ning
  pastki qator tartibini almashtiradi.

## D-061 · Play Market: GPL-3.0 ochiq kod, Play App Signing, shaxsiy akkaunt
- **Sana:** 2026-12-17 (foydalanuvchi qarori)
- **Nima:**
  - Ilova **GPL-3.0** bilan ochiq kodli tarqatiladi (`LICENSE`) — lug'atdagi uz-hunspell (GPL-3.0) qismi shunga majbur qiladi.
    Repo Play'ga chiqishdan oldin ommaviy (public) qilinadi — buni foydalanuvchi o'zi qiladi.
  - **Play App Signing:** asl imzo kalitini Google saqlaydi; biz faqat upload kalitini ushlaymiz —
    `keystore/yangi-alifbo.jks` (PKCS12, RSA 4096, alias `yangialifbo`, parol `keystore/parol.txt`; ikkalasi gitga kirmaydi,
    zaxirasi — foydalanuvchida). Gradle release shu kalit bilan imzolaydi (`signingConfigs.upload`, fayl bo'lmasa imzosiz).
  - Release: R8 (`isMinifyEnabled`) + `isShrinkResources`; AAB (`bundleRelease`) Play'ga yuklanadi.
  - Maxfiylik siyosati — `PRIVACY.md` (uz/ru/en), GitHub'dagi sahifasi Play Console'ga havola sifatida beriladi.
    Data safety: "ma'lumot to'planmaydi va ulashilmaydi".
  - Shaxsiy dasturchi akkaunti: ishlab chiqarishga chiqishdan oldin yopiq test (≥ 12 testchi, 14 kun uzluksiz) majburiy.
- **Rad etilgan:** uz-hunspell so'zlarini olib tashlab kodni yopiq qoldirish (lug'at qisqaradi, ochiq kod esa maxfiylik
  va'dasini tekshirish imkonini beradi); o'z kalitimizni Play'ga bermay imzolash (kalit yo'qolsa yangilab bo'lmaydi).
- **Boshqa:** `android.useAndroidX=false` olib tashlandi (AGP 9 ogohlantirishi; tashqi kutubxona yo'q — ta'siri yo'q).

## D-062 · Play ilova ID: `uz.yangialifbo.ime`
- **Sana:** 2026-12-17 (foydalanuvchi tanlovi)
- **Nima:** `applicationId` = `uz.yangialifbo.ime`. Java paketi va `namespace` — `uz.yangialifbo.keyboard` (o'zgarmaydi);
  `build-apk.sh` — `aapt --rename-manifest-package`.
- **Nega:** Play Console `uz.yangialifbo.keyboard` va `uz.yangialifbo.klaviatura` ni "band" dedi; ID keyin o'zgarmaydi.
- **Ta'siri:** avvalgi (debug, `uz.yangialifbo.keyboard`) o'rnatmalar bilan alohida ilova — yangisi ustidan yangilanmaydi,
  shaxsiy lug'at ko'chmaydi. Ilova hali tarqatilmagan.

## D-063 · Ekran klaviaturasi jismoniy klaviatura bilan ham ko'rinadi
- **Sana:** 2026-12-17 (foydalanuvchi talabi: "klaviatura chiqmasligi muammosini tuzat")
- **Nima:** `AlifboIME.onEvaluateInputViewShown()` doim `true` (super chaqiriladi — tizim sozlamasi kuzatuvchisi uchun).
- **Nega:** odatiy qoida jismoniy klaviatura ko'rinsa va `show_ime_with_hard_keyboard=0` bo'lsa klaviaturani yashiradi —
  emulyatorda (release sinovi, "AT Translated Set 2") maydon bosilganda hech narsa chiqmadi; Gboard xuddi shu joyda chiqadi.
  Bizning asosiy qiymatimiz (sh→ş, takliflar) faqat ekran klaviaturasida — yashirilsa foydalanuvchi uchun "ishlamaydi".
- **Rad etilgan:** faqat QWERTY bo'lmagan jismoniy klaviaturada ko'rsatish (emulyator/Bluetooth holati QWERTY — muammo qoladi);
  sozlama qo'shish (hozircha keraksiz; jismoniy klaviaturachi "orqaga" bilan yopadi).

