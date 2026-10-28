# O'zgarishlar tarixi (Windows)

Bog'liq: [[STATE]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]]

Format: eng yangisi tepada. Har topshiriq oxirida "Chiqarilmagan" ga yoziladi; versiya chiqqanda nom beriladi
(`installer/setup.nsi` `APP_VERSION`, `res/app.rc`, `res/app.manifest` — uchalasi bir xil).

## Chiqarilmagan
### Qo'shildi
- Monorepo: Windows qismi `windows/` da (W-001); docs vault, agentlar jamoasi va `/vazifa` oqimi (W-002); Docker'da yig'ish (W-003).
- Microsoft Store tayyorlik auditi — `docs/STORE-READINESS.md` (kod o'zgarmagan).

## 1.0.0 — 2026-10-23
- Birinchi versiya: jonli almashtirish, ⌫ bilan bekor qilish, Ctrl+Alt+U, parol maydoni himoyasi (Win32 + UIA),
  elevated oynalar va istisno dasturlar, uxlashdan keyin/5 daqiqada hook yangilash, NSIS per-user o'rnatuvchi (`/S`).
