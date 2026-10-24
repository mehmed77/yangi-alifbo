# Rejalar

Bog'liq: [[DECISIONS]] · [[ARCHITECTURE]] · [[CHANGELOG]]

Har g'oya: **foyda** (1–5) va **murakkablik** (1–5), qisqa izoh. Har qanday reja QAT'IY QOIDALARga ([[ARCHITECTURE]], `CLAUDE.md`)
mos bo'lishi shart: ruxsatsiz, kutubxonasiz, minSdk 21, maxfiylik. `linguist` va `product-ideas` agentlari shu faylga yozadi —
o'z bo'limlariga, sana bilan.

## Play Market oldidan majburiy
Ommaga chiqarishdan oldin albatta bajarilishi kerak (sanasi bilan; bajarilgach — CHANGELOG'ga va bu yerdan o'chiriladi).
- [ ] **Sozlash ekranida shaxsiy fayllarni fon oqimida ochish** (2026-10-24). `SetupActivity.refresh()` 4 til × 2 fayl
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

## Mahsulot g'oyalari (product-ideas)
<!-- product-ideas agenti shu yerga yozadi: sana, g'oya, raqobatchilar bilan solishtirish, foyda/murakkablik -->
- Teri rangi tanlash (emoji bosib turilganda) — foyda 2, murakkablik 3 (D-017 da keyinga qoldirilgan).
