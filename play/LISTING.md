# Play Market ro'yxati (D-061)

Bog'liq: [PRIVACY.md](../PRIVACY.md) · `docs/DECISIONS.md` D-061 · grafika: `java tools/PlayGraphics.java play`

Cheklovlar: nom ≤ 30, qisqa tavsif ≤ 80, to'liq tavsif ≤ 4000 belgi (`tools`siz tekshirish: pastdagi jadval).
O'zbekcha tavsif odatiy lotinda yozilgan — foydalanuvchilar Play'da shunday qidiradi ("klaviatura", "o'zbek");
yangi harflar misollarda ko'rsatiladi.

## Holat (2026-12-17)
Play Console'da ilova yaratildi (`uz.yangialifbo.ime`, D-062). To'ldirildi: maxfiylik siyosati, reklama yo'q, kirish (login yo'q),
IARC reyting (hamma savol — yo'q), maqsadli auditoriya 13+, Data safety (yig'ilmaydi/ulashilmaydi), reklama ID yo'q,
davlat/moliya/sog'liq — yo'q, sotuvchi maqomi (akkauntdan meros), kategoriya — Asboblar, aloqa — email + GitHub.
"Avtomatik himoya" **o'chirildi** (ilova kodiga Google tekshiruvi qo'shilmasin — ochiq kod, ruxsatsiz).
Play'da o'zbek tili ro'yxati yo'q — **asosiy (en-US) sahifada o'zbekcha matn** (O'zbekistondagi foydalanuvchilar shuni ko'radi);
ru-RU tarjimasi qo'shildi (nom `Yangi Alifbo: узб. клавиатура`, grafika — asosiydan). Yopiq test (Alpha): 178 mamlakat, 2.0.2 (22) AAB (2.0.1 o'rniga, D-063), testchilar — "Yangi Alifbo testchilari"
ro'yxati (13 kishi; email'lar faqat Play Console'da, repoda emas), fikr — GitHub issues. **2026-12-17 Google tekshiruviga yuborildi**
(odatda ≤ 7 kun). Tasdiqlangach: testchilar havola orqali qo'shiladi → 14 kun uzluksiz → ishlab chiqarishga ariza.
Skrinshotlar: `play/screenshots/` (emulyator, 1080×2400) → `play/screenshots-916/` (Play 9:16 talabi, 1080×1920, moviy fon).

## Grafika
| Fayl | O'lcham | Play Console |
|---|---|---|
| `play/icon-512.png` | 512×512, 32-bit PNG | App icon |
| `play/feature-1024x500.png` | 1024×500, PNG (shaffofsiz) | Feature graphic |
| skrinshotlar | telefon, 2–8 ta, 1080×1920 yoki 1080×2400 | Phone screenshots — **telefonda olinadi** (pastdagi ro'yxat) |

Skrinshotlar uchun sahnalar (har biri bitta foydani ko'rsatsin):
1. Messenjerda `salom, qalaysiz? yaxshimisiz` yozilmoqda — klaviatura `yaxşimisiz` taklif qilmoqda (takliflar qatori ko'rinsin).
2. `sh → ş` almashtirish: matn maydonida `Toşkent`, klaviaturada ş ç ö ğ tugmalari.
3. "Aa" konvertor: kirill matn → yangi alifbo (yo'nalishlar tanlovi ko'rinsin).
4. "Aa" → Tekşiriş: `[‹ 1/3] [tuzatish] [›] [✕]` qatori.
5. Sozlash ekrani: pastdagi maxfiylik holati ("ruxsat yo'q, internet yo'q").
6. Ўзбекча (kirill) yoki Русский klaviatura — 4 til.
7. Qoronği mavzu.

---

## O'zbekcha (uz)

**Nom (≤30):** Yangi Alifbo klaviaturasi

**Qisqa tavsif (≤80):** Yangi o'zbek alifbosi (ş ç ö ğ) uchun klaviatura. Internetsiz, ruxsatsiz.

**To'liq tavsif:**

Yangi Alifbo — o'zbek tilining yangi lotin alifbosida (ş, ç, ö, ğ) yozish uchun klaviatura.

Odatdagidek yozasiz, klaviatura o'zi almashtiradi:
• sh → ş (Toşkent)
• ch → ç (çiroyli)
• o' → ö (söz)
• g' → ğ (töğri)
ş, ç, ö, ğ tugmalari alohida ham bor. Kerak bo'lsa (masalan, "Is'hoq") — ⌫ bilan bir bosishda bekor qilinadi.

AQLLI TAKLIFLAR
• 124 000 so'zli o'zbek lug'ati, keyingi so'z bashorati
• Xato so'zga tuzatish taklifi — so'zni o'zi o'zgartirmaydi, faqat taklif qiladi
• Apostrofsiz yozilgan so'zni tiklaydi: togri → töğri
• Qo'shimchali shakllarni tushunadi: kitoblarimizda, borayotganlar
• Tushib qolgan bo'sh joy: salomqalaysan → salom qalaysan
• Noto'g'ri tilda yozilgan so'z: ghbdtn → привет
• O'zbekcha emoji taklifi va qidiruvi

"Aa" — MATN BILAN ISHLASH
• Kirill va eski lotin matnni yangi alifboga o'giradi (Тошкент → Toşkent) va aksincha
• Tekşiriş: butun matnni imlo va tinish bo'yicha internetsiz tekshiradi

4 TIL
O'zbekcha (yangi alifbo), Ўзбекча (kirill), Русский, English — 🌐 tugmasi bilan almashadi.
Kirillda yozib, yangi lotinda olish rejimi ham bor.

QULAYLIK
• Bo'sh joyda surib kursorni yurgizish, ⌫ dan surib so'z o'chirish
• Surib yozish (beta), bir qo'l rejimi
• O'lcham S/M/L/XL, 7 mavzu (qoronği, AMOLED, Material You, yuqori kontrast)
• Oson yozish rejimi — qo'li titraydiganlar uchun
• Tizim imlo tekshiruvi — boshqa ilovalarda ham

MAXFIYLIK — BIRINCHI O'RINDA
• Hech qanday ruxsat so'ramaydi, hatto internet ham — ma'lumot telefoningizdan chiqmaydi
• Reklama, analitika, kuzatuv yo'q
• Yozgan matningiz saqlanmaydi; faqat alohida so'zlar shifrlangan holda telefonda eslab qolinadi
• Parol, email, manzil va inkognito maydonlarida hech narsa eslab qolinmaydi
• Eslab qolinganlarni ko'rish va bittalab o'chirish mumkin
• Ochiq kod (GPL-3.0) — har kim tekshirishi mumkin

---

## Русский (ru-RU)

**Название (≤30):** Yangi Alifbo: узб. клавиатура

**Краткое описание (≤80):** Клавиатура для нового узбекского алфавита (ş ç ö ğ). Без интернета и разрешений.

**Полное описание:**

Yangi Alifbo — клавиатура для нового латинского алфавита узбекского языка (ş, ç, ö, ğ).

Пишите как обычно — клавиатура заменит сама:
• sh → ş (Toşkent)
• ch → ç (çiroyli)
• o' → ö (söz)
• g' → ğ (töğri)
Отдельные кнопки ş, ç, ö, ğ тоже есть. Замену можно отменить одним нажатием ⌫.

УМНЫЕ ПОДСКАЗКИ
• Узбекский словарь на 124 000 слов, предсказание следующего слова
• Исправление ошибок только в виде подсказки — слово не меняется само
• Восстановление слов без апострофа: togri → töğri
• Понимает словоформы с аффиксами
• Подсказки и предсказание также для русского и английского
• Слово в неверной раскладке: ghbdtn → привет

«Aa» — РАБОТА С ТЕКСТОМ
• Перевод кириллицы и старой латиницы в новый алфавит (Тошкент → Toşkent) и обратно
• Проверка всего текста на орфографию и пунктуацию — без интернета

4 ЯЗЫКА
O'zbekcha (новый алфавит), Ўзбекча (кириллица), Русский, English — переключение кнопкой 🌐.

УДОБСТВО
• Перемещение курсора свайпом по пробелу, удаление слов свайпом от ⌫
• Ввод свайпом (бета), режим одной руки
• Размеры S/M/L/XL, 7 тем (тёмная, AMOLED, Material You, высокий контраст)
• Системная проверка орфографии

КОНФИДЕНЦИАЛЬНОСТЬ
• Не запрашивает никаких разрешений, даже доступ в интернет — данные не покидают телефон
• Нет рекламы, аналитики и отслеживания
• Набранный текст не сохраняется; отдельные слова запоминаются только на устройстве в зашифрованном виде
• В полях пароля, email, адреса и в режиме инкогнито ничего не запоминается
• Открытый исходный код (GPL-3.0)

---

## English (en-US)

**Title (≤30):** Yangi Alifbo Uzbek Keyboard

**Short description (≤80):** Keyboard for the new Uzbek Latin alphabet (ş ç ö ğ). Offline, no permissions.

**Full description:**

Yangi Alifbo is a keyboard for the new Uzbek Latin alphabet (ş, ç, ö, ğ).

Type the way you always do — the keyboard converts for you:
• sh → ş (Toşkent)
• ch → ç (çiroyli)
• o' → ö (söz)
• g' → ğ (töğri)
Dedicated ş, ç, ö, ğ keys are there too, and any conversion can be undone with a single ⌫.

SMART SUGGESTIONS
• 124,000-word Uzbek dictionary and next-word prediction
• Typo corrections are only suggested — your word is never changed behind your back
• Restores words typed without apostrophes: togri → töğri
• Understands Uzbek suffix chains
• Suggestions and prediction for Russian and English as well

"Aa" — TEXT TOOLS
• Converts Cyrillic and old Latin Uzbek text to the new alphabet (Тошкент → Toşkent) and back
• Proofread: checks the whole text for spelling and punctuation, fully offline

4 LANGUAGES
Uzbek (new alphabet), Uzbek Cyrillic, Russian, English — switch with the 🌐 key.

COMFORT
• Swipe on the space bar to move the cursor, swipe from ⌫ to delete words
• Gesture typing (beta), one-handed mode
• Sizes S/M/L/XL, 7 themes (dark, AMOLED, Material You, high contrast)
• System spell checker for other apps

PRIVACY FIRST
• Requests no permissions at all, not even Internet — your data never leaves the phone
• No ads, analytics or tracking
• Your text is never stored; only individual words are remembered on the device, encrypted
• Nothing is learned in password, email, address fields or in incognito mode
• Open source (GPL-3.0)

---

## Play Console formalari

**Ilova toifasi:** Tools (Asboblar). **Teglar:** Keyboard. **Narx:** bepul. **Reklama:** yo'q ("Contains ads" — No).

**Data safety:**
- Does your app collect or share any of the required user data types? → **No**.
  (Play ta'rifi: "collect" — qurilmadan tashqariga uzatish. Ilovada INTERNET ruxsati yo'q — hech narsa uzatilmaydi;
  telefonda qoladigan shaxsiy lug'at "collection" hisoblanmaydi.)
- Is all of the user data collected by your app encrypted in transit? → savol chiqmaydi (yig'ilmaydi).
- Do you provide a way for users to request that their data is deleted? → savol chiqmaydi; baribir: sozlash ekranida o'chirish bor.

**Content rating (IARC anketasi):** toifa "Utility, Productivity, Communication or Other"; zo'ravonlik, jinsiy, qimor,
haqoratli til — yo'q; foydalanuvchilar o'zaro muloqoti / ma'lumot almashish — yo'q; joylashuv ulashish — yo'q.
Kutilgan natija: 3+ / Everyone.

**Target audience:** 13+ (bolalarga mo'ljallanmagan — "Designed for Families" dasturiga kirmaydi; ilova bolalar uchun
xavfsiz bo'lsa ham, 13 dan past tanlash qo'shimcha talablar keltiradi).

**App access:** hamma funksiya login'siz ochiq.

**Ads:** No. **News app:** No. **Government app:** No. **Health:** No. **Financial features:** No.

**Maxfiylik siyosati URL:** `https://github.com/mehmed77/yangi-alifbo/blob/main/PRIVACY.md` (repo public bo'lgach).

**Aloqa:** email — Play Console'da majburiy (dasturchi kiritadi); veb-sayt — GitHub repo.

**Klaviatura haqida Play eslatmasi:** ilova yoqilganda Android "bu klaviatura siz yozgan barcha matnni, jumladan
parollarni yig'ishi mumkin" degan tizim ogohlantirishini ko'rsatadi — bu har qanday klaviaturada chiqadi. Tavsifdagi
maxfiylik bandi aynan shunga javob.
