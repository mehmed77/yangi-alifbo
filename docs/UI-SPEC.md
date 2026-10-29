# Ko'rinish spetsifikatsiyasi (UI-SPEC)

Bog'liq: [[ARCHITECTURE]] · [[DECISIONS]] · [[TESTING]]

Klaviatura oynasining hamma qismi Canvas'da chiziladi (XML layout yo'q, D-002). Bu fayl — o'lchamlar, mavzular, panellar va
kirish imkoniyatlari (TalkBack) bo'yicha yagona ma'lumotnoma. Kod o'zgarsa — shu yer ham.

## O'lchamlar
| Qism | Qiymat | Joyi |
|---|---|---|
| Takliflar / asboblar qatori | 44dp | `CandidateView.onMeasure` |
| Harf qatori | Örta: 52dp; raqamlar qatori — 42dp; pastdan 8dp (258dp jami) | `KeySize.ROW_DP`, `NUMBER_ROW_DP` → `KeyboardView.rowDp` |
| Klaviatura ölçami | Kiçik ×0.85 · **Örta ×1.0** · Katta ×1.15 · Juda katta ×1.30 (harf: ×0.92/1.0/1.15/1.30); Katta+ — qalin harf; Juda katta — burchak belgilarisiz. Portretda 44dp + klaviatura ≤ ekranning 50% (Örta va Kiçik kichraytirilmaydi), landshaftda ≤ Örta, pastki chegara ×0.75 | `KeySize`, `KeyboardView.setKeySize` |
| Harf o'lchami | harf 23dp, raqamlar qatori 19dp (≤ 55% tugma balandligi), yozuvli tugma 14.5dp, bo'sh joy 13dp — hammasi × harf koeffitsienti; sig'masa 9dp gacha kichrayadi. Bosilgan harf ≤ 30dp, variantlar ≤ 24dp (× koeffitsient) | `drawLabel`, `KeyPopupView` |
| Tugma ichki chekkasi | gorizontal 3dp, vertikal 4.5dp; burchak radiusi 7dp; soya 1.2dp pastga | `KeyboardView` |
| Barcha sahifalar balandligi | bir xil (harflar sahifasi bo'yicha) — sahifa almashganda oyna sakramaydi | `positionKeys` |
| Emoji paneli | takliflar qatori + klaviatura balandligi (D-019) | `EmojiView` |
| Bir qo'l rejimi | tugmalar kenglikning 84% ida, bo'sh chetda ⇄ va ⤢ (56dp gacha doira) — o'lchamga bog'liq emas | `ONE_HAND_WIDTH` |
| Bo'sh joyda surish | 14dp chegara, 9dp — bitta belgi (D-034); o'lchamga bog'liq emas | `CursorDrag` |
| ⌫ dan surish | 24dp — bitta so'z; o'lchamga bog'liq emas | `DEL_STEP_DP` |

## Mavzular
`Theme.ALL`: Tizimga mos · Material You (Android 12+, `system_<palitra>_<ton>` — `getIdentifier`) · Oçiq · Qoronği ·
Qora (AMOLED) · Moviy · Yuqori kontrast. Har mavzuda: `bg, key, keySpecial, keyPressed, accent, onAccent, text, hint, divider, shadow`.
Kontrast `UiTest.checkTheme` da tekshiriladi (matn/tugma va hint/tugma); yuqori kontrast — `ThemeTest` (quyida).

| Holat | Rang |
|---|---|
| Oddiy tugma (harf, bo'sh joy, tahrirlash strelkalari) | `key` |
| Maxsus tugma (Shift, ⌫, ?123, 🌐) | `keySpecial` |
| Bosilgan | `keyPressed` |
| Enter, Caps Lock, "Belgilaş" yoqiq | `accent` (yozuvi `onAccent`) |
| **O'chiq tugma** (parol maydonida Nusxa/Kesiş) | yozuv `hint` 40% shaffoflikda; bosilmaydi |
| Maslahat va "◀ ▶" (takliflar qatori) | `hint` |
| Taklifdagi o'zgargan harf (1.9.0 F3) | `DiffMarks.color` — `accent`, fon ustida ≥ 4.5:1 (`DiffMarksTest`) + 2dp chiziq |
| "Aa" yo'nalishlari tanlovi | `keySpecial` fonli 3–4 tugma (birinchisi — Tekşiriş) |
| Tekşiriş qatori (2.0 F1) | fon `bg`, tuzatish `text` qalin + `DiffMarks.color`; `‹`/`›` yo'q bo'lsa — `hint`; `✕` — `hint` |

Yangi mavzu qo'shilsa ham o'chiq holat alohida rang talab qilmaydi — `hint` dan hosil qilinadi.

### Yuqori kontrast (1.9.0 F2, `Theme.CONTRAST`, "Yuqori kontrast")
Keksalar, ko'rishi past va quyosh ostida. Kunduz/tunda bir xil (qorong'i). Nisbatlar `tests/ThemeTest.java` da WCAG formulasidan
hisoblanadi: matn ≥ 7:1 (AAA), tugma chegarasi va urg'u fondan ≥ 3:1 (1.4.11).

| Maydon | Rang | Nisbat |
|---|---|---|
| `bg` (fon, takliflar qatori) | `#000000` | matn 21:1, burchak belgisi 16.1:1 |
| `key` | `#1A1A1A` | matn 17.4:1, burchak belgisi/böşliq yozuvi 13.4:1 |
| `keySpecial` | `#333333` | matn 12.6:1, burchak belgisi 9.7:1 |
| `keyPressed` | `#4D4D4D` | matn 8.5:1 |
| `accent` (Enter, Caps Lock) / `onAccent` | `#FFD600` / `#000000` | yozuv 14.9:1; urg'u/fon 14.9:1 |
| `text` | `#FFFFFF` | — |
| `hint` (burchak belgisi, böşliq yozuvi, asboblar) | `#FFE066` | — |
| `divider` — **tugma chegarasi** (1.5dp chiziq, `Theme.outline`) | `#C8C8C8` | fon 12.6:1, tugma 10.4:1 |
| `shadow` | `#000000` (= fon — soya yo'q) | — |
| `popup` | `#1A1A1A` | matn 17.4:1 |

Nega chegara chizig'i: bitta `text` rangi ham tugmada, ham fonda (takliflar qatori) ≥ 7:1 bo'lishi kerak — qora fon va oq matnda tugma
to'ldirishi fondan ≥ 3:1 farq qilsa, matn/tugma 7:1 dan pastga tushadi (ikkalasi faqat L = 0.1 da teng — chegara). Shuning uchun
tugma/fon farqi WCAG 1.4.11 ruxsat bergan chegara chizig'i bilan. Boshqa mavzularda chizilmaydi.

## Harflar sahifasi (1.5.1, D-042)
```
Özbekça:  q w e r t y u i o p ö
           a s d f g h j k l ğ
          ⇧  z x c v b n m ç  ⌫        (⇧ va ⌫ — 1.5 kenglik)
          ?123 , ' [  böşliq 🌐 ] . ş ⏎
Boşqalar: ?123 , extra [   böşliq 🌐   ] . ⏎
```
🌐 — böşliqning o'ng yuqori burchagida (bir nechta til yoqilgan bo'lsa); böşliqni bosib turish — keyingi til.

### Surib yoziş (2.0 F2, beta, `GestureDecoder`; standart o'chiq — D-058)
- Sozlamalar → Yozish: **"Surib yoziş (beta)"**, ostida izoh `Barmoqni harflar ustidan suring. Hech narsa saqlanmaydi.`
- Harf tugmasidan boshlangan barmoq boshlang'ich nuqtadan ≥ 0.8 tugma eni uzoqlashsa va `isGesture` (≥ 8 nuqta, yo'l ≥ 1.5 eni,
  boshlang'ichdan keyin ≥ 2 boshqa harf tugmasi) — surish rejimi: bosilgan tugma rangi, kattalashgan harf va uzoq bosish yo'qoladi,
  barmoq ortidan **iz** — oxirgi 48 nuqta, **3dp**, yumaloq uchli chiziq, `theme.accent`; qo'yib yuborilgach **200 ms** da so'nadi.
- Qo'yib yuborilganda eng ehtimolli so'z yoziladi (oldingi belgi harf/raqam/apostrof bo'lsa oldiga bo'sh joy; keyin bo'sh joy
  qo'yilmaydi — keyingi surish o'zi qo'yadi, tinish belgisi yopishadi). Bosh harf — Shift holati (bir marta — birinchi harf, qulf —
  hammasi; gap boshida avto Shift). Takliflar qatorida ≤ 3 muqobil ([2] [1 — qalin] [3] tartibida) — bosilsa so'z almashadi, eski so'z
  muqobillarga o'tadi. Darhol ⌫ — butun so'z (va oldidagi avto bo'sh joy) o'chadi. Tanilmasa — maslahat `Tanilmadi — tegib yozing`.
- O'zgarmaydi: tugma ichida qimirlash, qo'shni tugmaga sirpanish (eski xulq), uzoq bosish variantlari, böşliqda kursor, ⌫ dan surish.
  Ishlamaydi: parol/email/URL/"takliflarsiz" maydonlar, raqamlar paneli, belgilar/emoji/tahrirlash sahifalari, "Kirillda yozing —
  lotinda chiqsin" rejimi, TalkBack yoqiq, lug'at yuklanguncha; ikkinchi barmoq tegsa surish bekor (hech narsa yozilmaydi).

## Panellar
- **Harflar** — uz / uzc / ru / en, raqamlar qatori bilan yoki usiz.
- **Belgilar** — sym, sym2. **Raqamlar paneli** — telefon / raqam / sana maydonlari (3×4, `Layouts.numpad`).
- **Tahrirlash paneli** (asboblar qatoridagi ✥ tugmasi) — tugmalar o'rnida, asboblar qatori ko'rinib turadi:
  ```
  Boşiga   ↑   Oxiriga   Hammasi
  ←    Belgilaş   →      Nusxa
  ⌫        ↓    Enter    Kesiş
  ABC     [ böşliq ]     Qöyiş
  ```
  Nusxa/Kesiş/Qöyiş/Hammasi — faqat `performContextMenuAction` (bufer o'qilmaydi, D-022). "Belgilaş" yoqiq bo'lsa strelkalar
  Shift bilan yuboriladi. **Parol maydonida Nusxa va Kesiş o'chiq** (D-034).
- **Emoji paneli** — D-019.

## Takliflar qatori holatlari (ustuvorlik tartibida)
0. **Emoji qidiruvi** (1.6.0 F3) — eng ustun; pastdagi "Emoji qidiruvi" bo'limi.
1. Tanlov ("Aa" bosib turilganda): `Ўзбекча · Yangi lotin · Eski: oʻ sh`.
2. Maslahat: `sh → ş · ⌫ — bekor`, `⌫ — asl holiga qaytariş`, bo'sh joyda surish paytida `◀ ▶`, surib yozilgan iz tanilmasa
   `Tanilmadi — tegib yozing` (2.0 F2). Surilgan so'z oxirida — uning muqobillari (oddiy takliflar o'rnida).
0½. **Tekşiriş** (2.0 F1) — pastdagi "Tekşiriş" bo'limi.
1. Tanlov: matn allaqachon yangi alifboda ("Aa" bosildi) — `Tekşiriş · Ўзбекча · Eski: oʻ sh`; "Aa" bosib turilganda —
   `Tekşiriş · Ўзбекча · Yangi lotin · Eski: oʻ sh` (320dp da ham sig'adi: yozuv 15 → 10dp gacha qisqaradi).
2. Maslahat: `sh → ş · ⌫ — bekor`, `⌫ — asl holiga qaytariş`, bo'sh joyda surish paytida `◀ ▶`.
3. Raqam (kursor `1250000|` dan keyin, 1.4.0): [so'z bilan, qalin, 72% — 17→11dp, sig'masa `…`] [`(…) söm` — `keySpecial` fonli
   tugma, 28%]. Kasrda (`350000,50`) — faqat o'ng tugma, butun qator. ru: `(…) сум`, uzc: `(…) сўм`, en: `( … )`.
   TalkBack: chap — so'zlarning o'zi, o'ng — "Söm bilan qöşiş". Bosib turish yo'q.
4. Takliflar: [2] [1 — qalin] [3]. Noto'g'ri joylashuv taklifi (1.6.0) — o'rtada. Undan keyin **tinish maslahati** (1.8.0 F2,
   oddiy taklif ko'rinishida): `, lekin` / `, чтобы` / `?` — o'rtada (shu so'zning oddiy taklifi tashlanadi); qisqa (`, но`, `, а`)
   yoki to'ldirish (`bordim lek|` → `, lekin`) — o'ngda (emoji bo'lsa — chapda). Bosib turish — shu tur sessiya oxirigacha yo'q.
   **O'zgargan harflar** (1.9.0 F3, `DiffMarks`): taklif yozilgan so'zdan harf bilan farq qilsa, o'zgargan/qo'shilgan harflar
   `DiffMarks.color(theme)` rangida (urg'u rangi; takliflar foni ustida < 4.5:1 bo'lsa matn rangi tomon aralashtiriladi) va ostida
   **2dp** chiziq (tayanch chiziqdan `descent/2 + 1dp` pastda; shrift qisqarsa ham qalinligi o'zgarmaydi). So'z markazlangan holda
   segmentlarga bo'linib chiziladi. O'chirilgan harf ko'rsatilmaydi. Belgisiz: sof davom, katta-kichik harf, boshqa yozuv, keyingi
   so'z bashorati, emoji, tinish maslahati. `togri` → t<u>ö</u><u>ğ</u>ri, `rahmt` → rahm<u>a</u>t.
5. Asboblar: Emoji · Tahrirlaş · Aa · Bir qöl · Sozlamalar · Yaşiriş.

## Tekşiriş (2.0 F1, `Proofreader`, `ProofSession`, `CandidateView.setProof`)
"Aa" tanlovidagi **Tekşiriş**: belgilangan matn yoki butun maydon tekshiriladi (fon oqimi; ≥ 300 ms — maslahat `Tekşirilmoqda…`,
har qanday tugma — bekor). Topilgan xatolar birma-bir:
```
[ ‹ 2/5 ][      kitobimd[a]      ][  ›  ][  ✕  ]
   20%            50%                15%    15%
```
- Chap: `‹ 2/5` (15 → 10dp; oldingi yo'q bo'lsa `hint` rangida). O'rta: tuzatish — **qalin** 17dp (sig'masa 10dp gacha), o'zgargan/qo'shilgan
  harflar `DiffMarks` belgisi bilan (`,`, `-`, `?` ham). `›` — 22dp (oxirgi xatoda `hint`). `✕` — `Icons.CLOSE`. Bo'luvchi chiziqlar `divider`.
- Joriy xato so'z ilovaning o'zida **belgilanadi** (`setSelection`) — ko'p muharrirlar o'sha joyga aylantiradi.
- O'rta — tuzatish qo'llanadi va keyingisiga; o'rtani bosib turish — muqobillar (≤ 3, tanlov tugmalari, `keySpecial`); `›` — o'tkazish;
  `‹` — oldingi (qo'llangani `✓ kitobimda` ko'rinishida, bosilsa — keyingisi); `✕` — tugatish. Tuzatishdan keyin darhol ⌫ — o'sha
  tuzatish qaytadi (ketma-ket ⌫ — oldingilari ham).
- Har qanday boshqa tugma (harf, böşliq, ⌫ tuzatishdan keyin emas) — belgilash so'z oxiriga yig'iladi (so'z o'chib ketmaydi), sessiya
  tugaydi, keyin tugma odatdagidek ishlaydi. Boshqa joyga bosish (kursor ko'chdi), maydon almashishi, klaviatura yopilishi — sessiya tugaydi.
- Maslahatlar: `Xato topilmadi`, `Tayyor: 4 tuzatildi, 1 ötkazildi` (+ `· ⌫ — qaytariş`), `Matn özgargan — qayta tekşiriş` (ilova matnni
  o'zgartirgan), `Bu ilova matnni bermadi — kerakli qismni belgilab, qayta bosing`, `Faqat kursor atrofi tekşirildi` (> 10 000 belgi),
  `Lug'at yuklanmoqda — birozdan keyin qayta bosing`.
- TalkBack: o'rta — "Xato 2 dan 5: kitobimdq. Tuzatiş: kitobimda, özgariş: a"; tugmalar "Oldingi xato", "Keyingi xato", "Yopiş".
- Parol/email/URL/raqam maydonlarida "Aa" (demak Tekşiriş ham) ishlamaydi.

## Emoji qidiruvi (1.6.0 F3, `EmojiSearch`)
Emoji panelining pastki qatori: `[ABC 1.5] [🔍 1.3] [  böşliq 3.7  ] [⌫ 1.5]` (🔍 — `Icons.SEARCH`, `EmojiView.SEARCH` kodi).
🔍 bosilsa panel yopiladi, o'rnida **harflar** (joriy til), takliflar qatori — **qidiruv qatori**; oyna balandligi o'zgarmaydi (D-019):
```
[🔍 yur|          ][ ❤️ ][ 💙 ][ 🫀 ][ 💖 ][ 💞 ][ ♥️ ][ ✕ ]
 so'z zonasi 32%     emoji kataklari: ≥ 38dp, ≤ 6 ta      44dp
```
- So'z zonasi: lupa + yozilgan so'z (kichik harf, yozilganidek) + `|`; bo'sh — xira `Emoji qidiriş`; sig'masa boshi `…`.
  320dp ekranda: so'z 102dp, 4 katak × 43dp, ✕ 44dp; 411dp da — 6 katak × 39dp.
- Natija yo'q — emoji zonasida xira `Topilmadi`. Bo'sh so'z — oxirgi emojilar.
- Tugmalar: harf, apostrof, böşliq — so'zga (≤ 24 belgi); raqam/tinish belgisi, Shift, ?123, tahrirlash — e'tiborsiz;
  ⌫ — oxirgi belgi, bo'sh so'zda — **emoji paneliga**; ⌫ bosib turish — so'z o'chadi (bo'shda hech narsa); Enter — **harflarga**
  (odatiy takliflar); vergulni bosib turish — emoji paneliga; böşliqni bosib turish — til almashadi, so'z yangi til bo'yicha
  qayta qidiriladi; böşliqda surish va ⌫ dan surish — ishlamaydi (maydon matniga tegilmaydi).
- Emoji bosilsa — maydonga yoziladi (`onEmoji`, "oxirgilar" — D-018), qidiruv ochiq qoladi; ✕ — emoji paneliga.
- **Hech qachon:** qidiruv harfi ilovaga (`commitText`/`sendKeyEvent`) tushmaydi, o'rganilmaydi, saqlanmaydi; maydon matni o'qilmaydi;
  `TypingLogic`, almashtirish, takliflar, aqlli tegish siljishini o'rganish — qidiruv paytida o'chiq. Maydon almashsa yoki klaviatura
  yopilsa so'z tashlanadi.
- Qidiruv tartibi: aniq kalit → prefiks (≥ 2 harf) → diakritikasiz prefiks (`ozbek` → özbek, `o'pich` = öpiç) → o'zak (oxiridan
  1–2 harf, qolgani ≥ 4: `uxlaş` → uxlayman); prefiks darajalarida navbat bilan (qisqa kalitlarning 1-emojisi, keyin 2-si);
  ko'p so'z — kesishma; har darajada oxirgilar birinchi. Ўзбекча — lotinga o'girilib uz
  jadvalidan; Русский/English — o'z jadvali. Jadval — `emoji_search_<til>.txt` (takliflar jadvalidan keng, LANGUAGE-DATA §8c).
- TalkBack: so'z zonasi — "Qidiriş: yur" (bo'sh — "Emoji qidiriş", bosilmaydi), emoji — emojining o'zi (TalkBack nomini o'zi aytadi;
  `emoji.txt` da nom yo'q), ✕ — "Yopiş". Emoji panelining pastki qatori: "Harflarga qaytiş", "Emoji qidiriş", "Böşliq", "Öçiriş".

## Sozlash ekrani — oson yoziş (1.9.0 F2, `TapFilter`)
"Körinişi" kartasida "Tebraniş" dan keyin:
- **"Uzoq bosiş — Avto (telefon sozlamasi)"** qatori (KeySize tanlovi uslubida): Avto · Qisqa (0,35 s) · Örta (0,6 s) · Uzun (0,9 s).
  Avto — tizim "Touch & hold delay" ≤ 500 ms bo'lsa 350 ms (oldingi xatti-harakat), aks holda tizim qiymati (≤ 1,5 s). ⌫ takrori
  uzoq bosishdan keyin boshlanadi va ≥ 0,6 s da sekinroq (100 ms).
- **"Tugma ovozi"** almashtirgichi (standart o'chiq; ovozsiz/tebranish rejimida jim).
- **"Takroriy tegişni e'tiborsiz qoldiriş"** — faqat yoqiq bo'lsa ko'rinadi (öçiriş uçun): filtr tez yozuvchining qo'shaloq harfini
  yo'qotishi mumkin (TapEval: 3.8–39%), shuning uchun alohida yoqib bo'lmaydi — faqat "Keksalar uçun" orqali.
  Yoqiq bo'lmasa va tizim şrifti katta (`fontScale ≥ 1.3`) bo'lsa — o'rnida kulrang tavsiya "Telefoningizda katta şrift — «Keksalar
  uçun» ni sinab köring" (saqlanmaydi).
- **"Keksalar uçun"** havola-tugmasi: Juda katta ölçam, Yuqori kontrast, uzoq bosiş 0,6 s, takroriy tegiş filtri, tugma ovozi,
  tebraniş — Toast "Keksalar uçun sozlandi · har birini alohida özgartiriş mumkin", ekran yangilanadi (qatorlar yangi qiymatda).

## Sozlash ekrani — imlo tekshiruvi
"Yozish" bo'limida: "Imlo tekşiruvi (boşqa ilovalarda ham)" + holat qatori (yoqilgan — yashil "✓ Yoqilgan…", aks holda yo'l:
Sozlamalar → Tizim → Til va kiritiş → Imlo tekşiruvi; Samsung'da yashirin bo'lishi mumkinligi) + "Imlo tekşiruvini yoqiş"
havolasi (AOSP imlo ekrani → til va kiritish → sozlamalar). Tizimda qizil chiziq va takliflar oynasini ilovaning o'zi chizadi.

## Sozlash ekrani — klaviatura nimani biladi (1.8.0 F3, `LearnedList`)
"Eslab qoliş" kartasining amallar qatorida birinchi havola **"Köriş"** ("Sözlarni öçiriş", "Emojilarni tozalaş" yonida;
eslab qolingan narsa yo'q bo'lsa o'chiq, o'qilmagan fayl bo'lsa — yoqiq). Bosilsa — til tanlash: `Özbekça · 412 söz · 980 ibora ·
3 yaşirilgan` (o'qilmagan fayl — `· ⚠`). Til tanlansa — oyna "Klaviatura nimani biladi — Özbekça":
- yuqorida "Fayl öqilmadi — öçiriş mumkin emas" (faqat `loadFailed`, ogohlantirish rangi), "Qidiriş" maydoni (eski alifbo,
  katta harf, istalgan apostrof bilan ham topadi; so'z ichida — `lom` → `salom`, `▸ Assalomu → alaykum`);
- ro'yxat (ekran balandligining 50%): bo'lim sarlavhalari (qalin, aksent rangi, bosilmaydi) `Sözlar · N`, `Iboralar · N`,
  `Yaşirilgan · N`; elementlar `salom · 37`, `Ziyoda · 4` (atoqli ot), `katta → rahmat · 9`, `▸ Assalomu → alaykum · 5` (`▸` — gap
  boshi), `▸ Salom · 4`, yashirilgan — so'zning o'zi. Iboralar soni bo'yicha ko'pi bilan 1000 tasi (qidiruv barcha 20 000 dan);
- bo'sh: "Hali heç narsa eslab qolinmagan"; qidiruv natijasiz: "Topilmadi"; tugma "Yopiş".
Element bosilsa — tasdiq oynasi (sarlavha — elementning o'zi): söz — "Söz va u qatnaşgan iboralar öçiriladi. Yana yozsangiz, qayta
örganiladi.", ibora — "Bu ibora öçiriladi." → "Öçiriş" / "Bekor qiliş", Toast "Öçirildi"; yashirilgan — "Bu söz yana taklif
qilinadi." → "Qaytariş", Toast "Qaytarildi". O'qilmagan faylda — Toast "Fayl öqilmadi — öçiriş mumkin emas", o'zgarish yo'q.
Ikkala oyna `FLAG_SECURE` (skrinshot va "oxirgi ilovalar" rasmi — qora); ilova fonga o'tsa (`onPause`/`onStop`) oyna yopiladi;
matn tanlanmaydi, nusxa/ulashish tugmasi yo'q. TalkBack: "Köriş" — "Klaviatura eslab qolgan sözlarni köriş", ro'yxat
elementlari va sarlavhalar — matnning o'zi.

## Kirish imkoniyatlari (TalkBack)
`KeyboardView` va `CandidateView` — `AccessibilityNodeProvider` (android.jar, API 16; AndroidX emas): har tugma virtual tugun,
"teginib o'rganish" rejimida barmoq ostidagi tugma aytiladi, ikki marta bosish — tugma bosiladi.

| Tugma | Aytiladi | | Tugma | Aytiladi |
|---|---|---|---|---|
| harf, belgi | o'zi (parol maydonida — "Belgi") | | ← → ↑ ↓ | Çapga, Önga, Yuqoriga, Pastga |
| Shift | Bosh harf | | Boşiga / Oxiriga | Boşiga, Oxiriga |
| ⌫ | Öçiriş | | Belgilaş | Belgilaş |
| ?123 / =\< / ABC | Raqam va belgilar, Qöşimça belgilar, Harflarga qaytiş | | Hammasi | Hammasini tanlaş |
| 🌐 | Tilni almaştiriş | | Nusxa / Kesiş / Qöyiş | Nusxalaş, Kesiş, Qöyiş (parolda Nusxa/Kesiş — "o'chiq") |
| bo'sh joy, Enter, emoji | Böşliq, Enter, Emoji | | ⇄ / ⤢ | Boşqa tomonga ötkaziş, Töliq klaviatura |

Asboblar qatori: Emoji · Tahrirlaş paneli · Aa — alifboga ögiriş · Bir qöl rejimi · Sozlamalar · Klaviaturani yaşiriş
(`Layouts.TOOL_NAMES`); takliflar — so'zning o'zi (o'zgargan harflar bo'lsa — "töğri, özgariş: ö, ğ", 1.9.0 F3; parol maydonida
takliflar yo'q — aytilmaydi); maslahat — qator nomi sifatida.
Emoji qidiruvi va emoji panelining pastki qatori — yuqoridagi "Emoji qidiruvi" bo'limi (`EmojiView.BTN_NAMES`).
Nomlar `Layouts.describe` da (sof funksiya) — `UiTest` har joylashuvdagi har tugmaning nomi borligini va maxsus tugmalar
nomlari takrorlanmasligini tekshiradi.
