# Hujjatlar xaritasi (Windows vault)

Obsidian'da `windows/docs/` ni vault sifatida oching. Kirish nuqtasi — [[STATE]].

## Asosiy
- [[STATE]] — joriy holat (≤ 1 sahifa, har topshiriqda qayta yoziladi)
- [[DECISIONS]] — qarorlar W-001…W-014 (Android D-raqamlariga havola)
- [[ROADMAP-WINDOWS]] — 0–7 bosqich (foydalanuvchi rejasi), J — joriy ishlar
- [[CHANGELOG]] — o'zgarishlar tarixi
- [[STORE-READINESS]] — Microsoft Store tayyorlik auditi (talab · holat · nima qilish · bosqich)
- [[ARCHITECTURE]] — hook → engine → SendInput, UIA, sozlamalar, installer, MSIX
- [[TESTING]] — avtomatik to'plamlar, Docker buyrug'i, vektorlar oqimi, qo'lda A1–A8

## Tadqiqot (`research/`)
- [[research/store-readiness]] — Store siyosati, imzo, MSIX, WACK, akkaunt (27 manba, 2026-10-28)
- [[research/bosqich-0-audit]] — 0-bosqich auditi: SDK/WACK, UIPI, UWP, o'yinlar, AV/SmartScreen, tray, ASLR, darvoza
- [[research/vectors-linguist]] — convert.tsv lingvist xulosasi, Android Transliterator xatolari
- [[research/bosqich-1]] — 1-bosqich: Java Unicode API semantikasi, UTF-8/16, uzunlik chegarasi, ishlash
- [[research/bosqich-2]] — 2-bosqich: UIA TextPattern ilovalar bo'yicha, SendInput yozish, Ctrl+Shift+Y to'qnashuvlari (45 manba)
- [[research/bosqich-3]] — 3-bosqich: ZIP/inflate, WordprocessingML, .txt kodirovkalari, fayl yozish xavfsizligi (44 manba)

## Dizayn (`design/`)
- [[design/msix-prototype]] — MSIX prototipi: loose-file registratsiya, StartupTask, M0–M9
- [[design/consent-dialog]] — rozilik oynasi (W-008), va'da matnlari, M1–M18
- [[design/bosqich-0]] — 0-bosqich: convert.tsv v1, generator, test_vectors, check_exe darvozasi (W-013, W-014)
- [[design/bosqich-1]] — 1-bosqich: `engine_text16` + UTF-8, Unicode jadvallari, vektorlar kengaytmasi (W-015…W-017)
- [[design/bosqich-2]] — 2-bosqich: belgilangan matn, UIA + SendInput, ConvertHotkey, rozilik v2 (W-018…W-021)
- [[design/bosqich-3]] — 3-bosqich: hujjat konvertori (.txt/.docx), alohida convert exe, o'z ZIP (W-023…W-029)

## Jurnal (`journal/`)
- [[journal/2026-10-28-agentlar-tizimi]] — agentlar, /vazifa, vault, monorepo
- [[journal/2026-10-28-store-audit]] — Store tayyorlik auditi (birinchi /vazifa sinovi)
- [[journal/2026-10-28-msix-prototip-siyosat]] — MSIX prototipi fayllari, siyosat loyihasi
- [[journal/2026-10-28-rozilik-oynasi]] — rozilik oynasi, 3 aylanish
- [[journal/2026-10-28-roadmap]] — 0–7 bosqichli reja kiritildi
- [[journal/2026-10-28-reja-savollari]] — reja savollariga javoblar (W-009…W-012)
- [[journal/2026-10-28-bosqich-0]] — 0-bosqich: vektorlar, darvoza, audit
- [[journal/2026-10-29-bosqich-1]] — 1-bosqich: konvertatsiya yadrosi (C)
- [[journal/2026-10-29-bosqich-2]] — 2-bosqich: belgilangan matnni bir tugmada o'girish
- [[journal/2026-10-30-bosqich-3]] — 3a-bosqich: hujjat konvertori (.txt + .docx)

## Android sessiyasi uchun promptlar (`android-prompts/`)
- `android-prompts/0.md` — VectorsTest.java, D-011 kengaytmasi, lingvist topilmalari
- `android-prompts/1.md` — axborot: vektorlar 444, Unicode versiyasi farqi, NFC keyinroq ikkala tomonda

## Sayt (public repoga ko'chiriladi)
- `../site/privacy/index.md` (uz), `en.md` — maxfiylik siyosati loyihasi

## Tashqi
- `../CLAUDE.md` — Windows QAT'IY QOIDALAR, buyruqlar
- `../../.claude/agents/` — researcher, architect, developer, windows-tester, privacy-guard
- `../../.claude/skills/vazifa/SKILL.md` — ish oqimi
- `../../docs/DECISIONS.md` — Android qarorlari (D-011 paritet)
