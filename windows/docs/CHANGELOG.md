# O'zgarishlar tarixi (Windows)

Bog'liq: [[STATE]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]]

Format: eng yangisi tepada. Har topshiriq oxirida "Chiqarilmagan" ga yoziladi; versiya chiqqanda nom beriladi
(`installer/setup.nsi` `APP_VERSION`, `res/app.rc`, `res/app.manifest` — uchalasi bir xil).

## Chiqarilmagan
### Qo'shildi
- **0-bosqich (tayyorgarlik):** umumiy test vektorlari `shared/vectors/convert.tsv` (422 qator, format v1 — W-013) va generator
  `tools/vectors/` (kirill — Android `Transliterator` dan, W-010); `tests/test_vectors.c` (jonli yozish, ⌫/reset, qamrov);
  tarmoq/maxfiylik darvozasi `tools/check_exe.sh` (W-014) — tarmoq DLL, delay-import, URL/LoadLibrary satrlari, bufer/log,
  ASLR/DEP; yiqilsa yig'ish to'xtaydi va `dist/` tozalanadi; `test_net_gate` 8/8. `docs/ARCHITECTURE.md`, `docs/TESTING.md`,
  Android prompti `docs/android-prompts/0.md`; Store auditi #20 #22 #23 #24 #25 #27 #37 yangilandi.
- J1 rozilik oynasi va J2 MSIX prototipi (M0–M9) foydalanuvchi sinovidan o'tdi.
- Monorepo: Windows qismi `windows/` da (W-001); docs vault, agentlar jamoasi va `/vazifa` oqimi (W-002); Docker'da yig'ish (W-003).
- Reja savollariga javoblar: W-009…W-012 (`shared/` egasi, kirill paritet, tugma to'qnashuvi, `.oxt` litsenziyasi).
- Microsoft Store tayyorlik auditi — `docs/STORE-READINESS.md` (kod o'zgarmagan).
- **Rozilik oynasi (W-008):** birinçi işga tuşişda nima qiliniši tuşuntiriladi; «Roziman» bosilmaguncha klaviatura kuzatilmaydi
  (hook, UIA, hotkey, tray yo'q); rozilik faqat tugmaning özi bosilganda; «Çiqiş» — dastur yopiladi va avtomatik işga tuşiş öçadi;
  tray: "Rozilikni qaytarib oliş va çiqiş"; tashkilotlar uçun `/S /CONSENT=1`. Testlar: `test_consent` 190, `test_consent_edge` 656.
- MSIX prototipi (`packaging/msix/`, W-004) va maxfiylik siyosati loyihasi (`site/privacy/`, W-005) — naşr qilinmagan.
### O'zgardi
- Parol haqidagi va'da halol: "parol maydoni deb belgilangan joylarda öçadi, baʼzan aniqlanmaydi — Ctrl+Alt+U" (README, installer, Qoidalar).
- Öçiriş `settings.ini` ni dastur papkasidan ham öçiradi.

## 1.0.0 — 2026-10-23
- Birinchi versiya: jonli almashtirish, ⌫ bilan bekor qilish, Ctrl+Alt+U, parol maydoni himoyasi (Win32 + UIA),
  elevated oynalar va istisno dasturlar, uxlashdan keyin/5 daqiqada hook yangilash, NSIS per-user o'rnatuvchi (`/S`).
