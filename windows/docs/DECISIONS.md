# Qarorlar (Windows) — W-raqamlar

Bog'liq: [[STATE]] · [[INDEX]] · [[ROADMAP-WINDOWS]] · Android qarorlari: `../../docs/DECISIONS.md` (D-raqamlar)

Format: `## W-NNN · sarlavha` → Sana, Nima, Nega, Rad etilgan. Yangi qaror oxiriga qo'shiladi, eskisi o'chirilmaydi
(bekor bo'lsa — "Bekor qilindi: W-NNN" deb yoziladi). Ikkala platformaga tegishli qaror (qoidalar, alifbo) — Android
`docs/DECISIONS.md` da D-raqam bilan; bu yerda havola.

## Meros (Android DECISIONS'dan)
- **D-011** · `engine.c` = `Engine.java` — almashtirish qoidalari ikkala platformada bir xil (2026-10-23, Windows 1.0.0).

## W-001 · Windows qismi monorepoda: `windows/`
- **Sana:** 2026-10-28
- **Nima:** `E:\Project\yangi-alifbo` (git'siz) `E:\Yangi-Alifbo\windows\` ga nusxalandi; asl papka o'zgarmaydi.
  O'z `CLAUDE.md`, `docs/` vault; agentlar repo ildizidagi `.claude/agents/` da umumiy.
- **Nega:** foydalanuvchi tanlovi; D-011 paritetini bitta repoda tekshirish, agentlarni takrorlamaslik, git tarixi va zaxira (private GitHub).
- **Rad etilgan:** alohida repo (agentlar nusxasi, D-raqam to'qnashuvi). Xavf: Android pipeline bilan bir vaqtda ishlash —
  commit faqat o'z yo'llari bilan.

## W-002 · Xotira tizimi: STATE + journal + W-raqamlar
- **Sana:** 2026-10-28
- **Nima:** `docs/STATE.md` (≤ 1 sahifa, har topshiriq oxirida qayta yoziladi) `windows/CLAUDE.md` boshida `@docs/STATE.md`
  bilan import qilinadi; har topshiriq — `docs/journal/YYYY-MM-DD-<nom>.md`; tadqiqot — `research/`, dizayn — `design/`.
  Qarorlar `W-001` dan (Android `D-` bilan to'qnashmasin).
- **Nega:** har yangi sessiyada loyihani qayta o'qimaslik.

## W-003 · Yig'ish va test — Docker (ubuntu:24.04 + mingw-w64 + NSIS)
- **Sana:** 2026-10-28
- **Nima:** lokal kompyuterda gcc/mingw/NSIS yo'q; `build.sh` o'zgarishsiz Docker konteynerda ishlaydi (buyruq — `windows/CLAUDE.md`).
  Import tekshiruvi — `x86_64-w64-mingw32-objdump -p`.
- **Nega:** foydalanuvchi tanlovi; build.sh Linux uchun yozilgan, natija takrorlanadigan.
- **Cheklov:** WACK, `signtool`, MSIX `makeappx` — faqat Windows SDK bilan (Docker'da yo'q) — kerak bo'lganda alohida qaror.
