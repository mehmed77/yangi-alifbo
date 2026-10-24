# O'zgarishlar tarixi

Bog'liq: [[DECISIONS]] · [[ROADMAP]] · [[TESTING]]

Format: eng yangisi tepada. Har vazifa oxirida "Chiqarilmagan" bo'limiga yozing; versiya chiqqanda unga nom bering
(`app/build.gradle.kts` va `build-apk.sh` dagi versiya bilan bir xil).

## Chiqarilmagan
### Qo'shildi
- `CLAUDE.md`, `docs/` (Obsidian vault: ARCHITECTURE, DECISIONS, CHANGELOG, ROADMAP, TESTING), `.claude/agents/`
  (tester, privacy-guard, linguist, product-ideas).
- `tools/run_tests.sh` — barcha testlar bitta buyruqda; `build-apk.sh` uni chaqiradi (D-020).
### Tuzatildi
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
