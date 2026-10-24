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
### Tuzatildi
- `SecureFile.write`: Windows'da mavjud fayl ustiga `renameTo` ishlamasdi — saqlash testlari (5 ta) o'tmasdi (D-012).

## 1.0.4 (versionCode 5)
- Shaxsiy so'zlar va iboralar AES-256-GCM bilan shifrlanadi, kalit Android Keystore'da (`KeystoreCodec`, D-007).
- 1.0.3 dagi shifrlanmagan `shaxsiy_sozlar.txt` birinchi ishga tushishda shifrlanib ko'chiriladi va o'chiriladi.
- 1.0.4 dagi holat (qaysi versiyada qo'shilgani aniq emas): almashtirish va ⌫ bilan bekor qilish, uz/ru/en klaviaturalar,
  124k so'zli lug'at takliflari, shaxsiy so'zlar, keyingi so'zni bashorat qilish (umumiy n-gram + shaxsiy iboralar),
  qo'pol so'zlar filtri, aqlli tinish belgilari, ikki marta bo'sh joy — nuqta, xavfsizlik tekshiruvi ekrani.

## 1.0.3
- Shaxsiy so'zlar (`shaxsiy_sozlar.txt`) mavjud edi, lekin shifrlanmagan (`no_backup` papkasida).
- Boshqa tafsilotlar saqlanmagan — bilsangiz to'ldiring.

## 1.0.0 – 1.0.2
- Tafsilotlar saqlanmagan — bilsangiz to'ldiring. (Asos: `Engine` almashtirish qoidalari Windows `engine.c` bilan bir xil.)
