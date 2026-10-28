# 2026-10-28 · Microsoft Store tayyorlik auditi (birinchi /vazifa sinovi)
Bog'liq: [[STATE]] · [[DECISIONS]] · [[STORE-READINESS]] · [[research/store-readiness]] · [[journal/2026-10-28-agentlar-tizimi]]

- **So'rov:** Store'ga tayyorlikni joriy manbalar bilan tekshirish (topshirish yo'li, hook siyosati, privacy/IARC/accessibility,
  WACK, individual akkaunt O'zbekistondan, kod imzosi narxlari, MSIX + runFullTrust). Kod yozilmaydi.
- **Hajm:** o'rta (audit, kod yo'q) — dizayn tasdig'i talab qilinmadi.
- **Oqim:** 0 qabul → 1 `researcher` (27 manba, TEKSHIRILMAGAN belgilari bilan) → 2 `architect` (audit rejimi) →
  3–4 kod/test — o'tkazildi (kod yo'q; bazaviy yig'ish dalili olindi) → 5 `privacy-guard` bazaviy tekshiruv (kod repoga birinchi kirdi) → 6 yakun.
  Agent turlari bu sessiyada ro'yxatda yo'q edi — general-purpose + rol fayli (SKILL.md dagi zaxira yo'l).
- **Natija:** [[STORE-READINESS]] — 43 talab ✅ 15 · ❌ 13 · ❓ 15. Majburiy to'siqlar: kod imzosi (exe + setup + Uninstall.exe),
  privacy policy URL (Win32 uchun doim, 10.5.1), ommaviy versiyali HTTPS hosting, ilova ichida hook oshkorligi/rozilik
  (jim `/S` o'rnatishda Welcome sahifasi ko'rinmaydi). Tavsiya — MSIX (bepul imzo, D-057 bilan ziddiyat yo'q) — foydalanuvchi qarori.
- **Muhim faktlar:** developer akkaunt bepul (individual 2025-09-10 dan); Azure Artifact Signing individual — faqat AQSh/Kanada;
  SignPath — OSI + ochiq kod (D-057 ga zid); EXE yo'lida WACK majburiyligi topilmadi; O'zbekistondan ro'yxat — TEKSHIRILMAGAN.
- **Qaror:** W-raqam qo'shilmadi — barcha qarorlar foydalanuvchida (STATE "Ochiq savollar").
- **O'zgargan fayllar:** yangi `docs/research/store-readiness.md`, `docs/STORE-READINESS.md`, `docs/STATE.md`, shu journal; `CHANGELOG`, `INDEX`.
- **Testlar:** kod o'zgarmagan; bazaviy: `37/37 test o'tdi`, DLL importlarida tarmoq yo'q, ASLR/DEP yoqiq.
  privacy-guard: qat'iy qoidalar buzilmagan; 2 × O'RTA (parol maydoni kechikib aniqlanadi; UIA xatosi jim), 1 × PAST (va'da mutlaq) — STATE'da.
- **Ochiq qolganlar:** 7 bosqichli reja; STORE-READINESS "Bosqich" ustuni; foydalanuvchi savollari 1–8 ([[STORE-READINESS]] oxiri).
