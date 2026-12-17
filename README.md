# Yangi Alifbo — Android klaviaturasi

O'zbek (yangi alifbo) + Ўзбекча (kirill) + Русский + English klaviaturasi. Odatdagidek yozasiz: `sh → ş`, `ch → ç`,
`o' → ö`, `g' → ğ`. `ö ğ ş ç` tugmalari ham alohida bor. To'rt tilning har birida **so'z takliflari**, keyingi so'z
bashorati va xato so'zni tuzatish taklifi — hammasi telefonning o'zida, internetsiz.
Ўзбекча klaviaturasida "kirillda yozing — yangi lotinda chiqsin" rejimi bor; asboblar panelidagi "Aa" kirill va eski
lotin matnni yangi alifboga o'giradi. Manbalar va litsenziyalar: [docs/LANGUAGE-DATA.md](docs/LANGUAGE-DATA.md).

## So'z takliflari
- Lug'at: ~124 000 so'z (yangi alifboda), `app/src/main/assets/uz_words.txt`, ilova ichida — internet kerak emas.
- Qayta yaratish: `tools/build_dict.py` (manbalar va buyruq fayl boshida yozilgan).
- Manbalar: [Uzbek-Corpus-Sample](https://github.com/elmurod1202/Uzbek-Corpus-Sample) (CC BY 4.0),
  [uzbek-sentiment-analysis](https://github.com/elmurod1202/uzbek-sentiment-analysis),
  [UzLiB](https://github.com/tahrirchi/uzlib) (MIT), [uz-hunspell](https://github.com/u2b3k/uz-hunspell) (GPL-3.0).
- Lug'atning bir qismi GPL-3.0 litsenziyali uz-hunspell'dan olingan — shuning uchun ilova **GPL-3.0** bilan ochiq kodli ([LICENSE](LICENSE), D-061).
  Maxfiylik siyosati: [PRIVACY.md](PRIVACY.md).
- Faqat o'zbekcha klaviaturada, oddiy matn maydonlarida ishlaydi (parol/email/manzilda — yo'q).
  Kursordan oldingi matn (100 belgigacha) faqat taklif tanlash, surib yozishda keyingi so'z konteksti va ⌫ dan surib o'chirishda so'z chegarasini topish uchun
  o'qiladi (surish tugashi bilan tashlanadi) va saqlanmaydi. Kursor so'z ichida bo'lsa (söz ustida tuzatiş) — kursordan
  keyingi 32 belgigacha ham o'qiladi, faqat xotirada; parol, email, manzil, ism maydonlari va inkognito rejimida — yo'q.
  Klaviatura eslab qolgan so'z va iboralarni sozlash ekranida ("Klaviatura nimani biladi") ko'rish va bittalab o'chirish
  mumkin — oyna skrinshotga va avtomatik to'ldirish xizmatlariga tushmaydi.
  Imlo tekshiruvi (yoqilgan bo'lsa) boshqa ilovalar so'zlarini faqat tekshiradi — saqlamaydi, o'rganmaydi.
  Yagona istisno — asboblar panelidagi "Aa": faqat bosilganda belgilangan yoki butun maydon matnini yangi alifboga
  (bosib turilsa — Ўзбекча yoki eski lotinga) o'giradi; matn saqlanmaydi (parol, email, URL, raqam maydonlarida ishlamaydi).
  "Aa" → Tekşiriş ham shu o'qish bilan: to'liq matn tahlildan keyin tashlanadi, topilgan xato so'zlar va o'rni faqat
  xotirada, Tekşiriş yopilguncha; hech narsa saqlanmaydi va o'rganilmaydi (D-058).

## Xavfsizlik — kod darajasidagi kafolatlar
| Kafolat | Qanday ta'minlangan |
|---|---|
| Matn telefondan chiqmaydi | Manifestda **birorta ham** `uses-permission` yo'q, INTERNET ham yo'q. Android tarmoqqa ulanishni tizim darajasida bloklaydi. `build-apk.sh` har yig'ishda buni tekshiradi va ruxsat paydo bo'lsa yig'ishni to'xtatadi. |
| Matn saqlanmaydi | Gaplar va yozishmalar saqlanmaydi. Faqat ko'p yozilgan alohida so'zlar va ularning soni saqlanadi (o'chirsa bo'ladi). |
| Parol maydonlari | Parol maydonida kursordan oldingi matn ham o'qilmaydi, almashtirish o'chadi. |
| Email / sayt manzili | Almashtirish o'chadi (`shavkat@mail.uz` buzilmaydi). |
| Bufer, log, analitika | Ishlatilmaydi. Tashqi kutubxona yo'q. |
| Bulutli zaxira | `allowBackup=false` — bulutga hech narsa ketmaydi. |

Ilovaning o'z ekrani bu holatni **telefonning o'zidan tekshirib** ko'rsatadi (va'da emas, haqiqiy tekshiruv).

## Ko'p yoziladigan so'zlar (shaxsiy lug'at)
- Foydalanuvchi ko'p yozgan so'zlar takliflarda birinchi turadi (`PersonalWords.java`).
- Faqat alohida so'z + soni saqlanadi; gap, tartib, ilova nomi saqlanmaydi. 3000 so'zdan oshsa — kam ishlatilganlari o'chadi.
- Lug'atda yo'q so'z (ism, sheva) kamida 2 marta yozilgandan keyin taklif qilinadi — tasodifiy xatolar o'rganilmaydi.
- Fayl `no_backup` papkasida: Google zaxirasiga ham, telefondan telefonga ko'chirishga ham chiqmaydi.
- O'rganilmaydi: parol, email, manzil maydonlari, ilova "inkognito" rejimni so'rasa (`IME_FLAG_NO_PERSONALIZED_LEARNING`).
- Taklifni bosib turish — o'sha so'z boshqa taklif qilinmaydi. Sozlash ekranida hammasini o'chirish tugmasi bor.

## Keyingi so'zni bashorat qilish (iboralar)
Professional klaviaturalardagi kabi: bo'sh joydan keyin keyingi so'z taklif qilinadi, tanlangach yana keyingisi —
butun gapni takliflardan tanlab yozish mumkin. So'z yozilayotganda ham takliflar kontekstga qarab saralanadi.

Ustuvorlik (`Predictor.java`):
1. Shaxsiy trigram — foydalanuvchi "so'z1 so'z2" dan keyin ko'p yozgan so'z
2. Shaxsiy bigram — "so'z" dan keyin ko'p yozgan so'z
3. Umumiy o'zbekcha trigram, 4. bigram — `assets/uz_ngrams.txt` (~26 000 kontekst, `tools/build_ngrams.py`)
5. Ko'p yozilgan so'zlar, 6. umumiy lug'at

- Model so'zlarni qo'shimchalari bilan to'liq shaklda o'rganadi (agglyutinativ til uchun muhim):
  "tug'ilgan" → "kuningiz", "hozir" → "bandman / yo'ldaman / ishdaman".
- Kundalik iboralar to'plami: `tools/seed_phrases.txt` (salomlashish, tabrik, ish yozishmalari) — korpusga 30 baravar og'irlik bilan qo'shiladi.
- Shaxsiy ibora kamida 2 marta yozilgandan keyin taklif qilinadi. Gap boshi (`<s>`) alohida hisoblanadi.
- Faqat klaviaturadan ketma-ket yozilgan so'zlar ibora sifatida o'rganiladi (joylashtirilgan matn, kursor ko'chishi, o'chirish zanjirni uzadi).
- Aqlli tinish belgilari: taklifdan keyin `,` `.` bosilsa ortiqcha bo'sh joy olib tashlanadi; ikki marta bo'sh joy — nuqta.

## Xato yozilgan so'zni tuzatish (1.0.5)
Faqat **taklif** — so'z avtomatik almashtirilmaydi. Eng yaxshi tuzatish takliflar qatorining o'rtasida (qalin) chiqadi,
bosilsa so'z almashadi (`kitbo` → **kitob**, `maktb` → **maktab**). Sozlash ekranida o'chirib qo'yish mumkin.
- Faqat o'zbekcha klaviaturada va takliflar ruxsat etilgan maydonlarda (parol/email/manzilda — yo'q).
- Shart: so'z kamida 3 harf, lug'atda ham, shaxsiy so'zlarda ham yo'q va shu so'z bilan boshlanadigan davom ham yo'q.
  Davom deb faqat korpusda uchragan so'z hisoblanadi (lug'atning ~78 ming so'zi faqat imlo lug'atidan, chastotasi 0) —
  shuning uchun `kitbo` → `kitboş` kabi kam uchraydigan davom tuzatishni to'smaydi, u yon joyda chiqadi.
- Nomzodlar: Damerau-Levenshtein masofasi 1 (o'chirish, qo'shish, almashtirish, qo'shni harflar o'rni). Klaviaturada
  yonma-yon harfga adashishga kichik bonus. Shaxsiy so'zlar katta og'irlik bilan, keyin lug'at chastotasi.
- Qo'pol va yashirilgan so'zlar taklif qilinmaydi; katta-kichik harf yozilgandek saqlanadi. Bitta tekshiruv ~0.1 ms (`Corrector.java`).

## Emoji paneli (1.0.5)
- Ochish: vergulni bosib turish (🙂 belgisi) yoki belgilar sahifasidagi 🙂 tugmasi. Qaytish — ABC.
- Toifalar: Oxirgilar, Smayllar, Odamlar, Hayvon/tabiat, Ovqat, Sayohat, Faoliyat, Buyumlar, Belgilar, Bayroqlar.
- Ro'yxat: `assets/emoji.txt` (~1870 ta) — `python3 tools/build_emoji.py emoji-test.txt app/src/main/assets/emoji.txt`,
  manba: [Unicode emoji-test.txt 15.0](https://unicode.org/Public/emoji/15.0/emoji-test.txt). Faqat "fully-qualified",
  teri rangi variantlarisiz, Emoji 15.0 gacha. Android 6+ da telefon ko'rsata olmaydigan emojilar yashiriladi (`Paint.hasGlyph`).
- "Oxirgilar": oxirgi 32 ta emojining **o'zi** sozlamalarda saqlanadi (qayerda, qachon yozilgani — yo'q).
  Inkognito rejimda, parol, email va manzil maydonlarida yozilmaydi. Sozlash ekranida tozalash tugmasi bor.
- Emoji so'zni tugatadi (oldingi so'z o'rganiladi), ibora zanjirini uzadi; emojining o'zi o'rganilmaydi.

## Shifrlash
- Shaxsiy so'zlar (`shaxsiy_sozlar.dat`) va iboralar (`shaxsiy_iboralar.dat`) AES-256-GCM bilan shifrlanadi (`KeystoreCodec.java`).
- Kalit Android Keystore'da yaratiladi va ilovadan tashqariga chiqmaydi — faylni nusxalab olsa ham o'qib bo'lmaydi.
- Android 5.x da Keystore AES'ni qo'llamaydi — u yerda fayl shifrlanmaydi (lekin ilovaning yopiq `no_backup` papkasida).
- 1.0.3 dagi shifrlanmagan fayl birinchi ishga tushishda shifrlanib ko'chiriladi va o'chiriladi.

## Lug'atlarni qayta yaratish
`tools/build_all.sh <manbalar_papkasi>` — lug'at, til modeli va filtrni birga yaratadi.

## Qo'pol so'zlar filtri
- Manba ro'yxat: `tools/blocklist_src.txt` (o'zbekcha va lotin yozuvidagi ruscha so'kinishlar). Ochiq o'zbekcha ro'yxat topilmadi, shuning uchun qo'lda tuzilgan.
- APK'ga faqat xeshlar kiradi: `python3 tools/build_blocklist.py tools/blocklist_src.txt app/src/main/assets/blocklist.txt app/src/main/assets/uz_words.txt`
  (uchinchi argument lug'atdan qaysi so'zlar bloklanishini ko'rsatadi — noto'g'ri bloklashni tekshirish uchun).
- Yoqilganda: bunday so'zlar taklif qilinmaydi va o'rganilmaydi. Foydalanuvchi ularni yozishi mumkin — klaviatura matnni tsenzura qilmaydi.

## Yig'ish
- Tezkor APK (Linux): `./build-apk.sh` → `../dist/YangiAlifbo-Android-1.0.5.apk`
- Play Market: loyihani Android Studio'da oching → Build → Generate Signed Bundle (AAB).

## Imzo kaliti
`keystore/` papkasi gitga kirmaydi. **Kalitni yo'qotmang**: ilovaning keyingi versiyalari faqat shu kalit bilan
imzolanganda telefonga yangilanish sifatida o'rnatiladi.

## Tuzilishi
- `Engine.java` — qoidalar (Windows'dagi `engine.c` bilan bir xil)
- `TypingLogic.java` — almashtirish va Backspace bilan bekor qilish (`tests/` da 33 ta test)
- `AlifboIME.java` — klaviatura xizmati
- `KeyboardView.java`, `Layouts.java` — tugmalar
- `Corrector.java` — xato yozilgan so'zni tuzatish nomzodlari (`tests/CorrectorTest.java`)
- `EmojiView.java`, `EmojiData.java`, `EmojiRecents.java` — emoji paneli (`tests/EmojiTest.java`)
- `SetupActivity.java` — sozlash va xavfsizlik ekrani
