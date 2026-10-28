# 2026-10-28 · Agentlar jamoasi, /vazifa oqimi va docs vault
Bog'liq: [[STATE]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[INDEX]]

- **So'rov:** Windows loyihasi uchun agentlar (researcher, architect, developer, tester, privacy-guard), `/vazifa` ish oqimi,
  Obsidian uslubidagi tarix tizimi (STATE, journal, research, design, DECISIONS, INDEX, ROADMAP-WINDOWS); Android agentlari
  buzilmasin, kengaytirilsin.
- **Hajm:** katta (yangi tuzilma, repo joylashuvi).
- **Topilgan holat:** Windows kodi `E:\Project\yangi-alifbo` da edi — git'siz, CLAUDE.md/docs/agentlarsiz; Android repo
  (`E:\Yangi-Alifbo`) da 4 agent va D-001…D-058. Lokal gcc/mingw/NSIS yo'q. D-011 paritet: `combine` va 6 apostrof bir xil ✅.
- **Qarorlar (foydalanuvchi bilan):** monorepo `windows/` (W-001), STATE + W-raqamlar (W-002), Docker'da yig'ish (W-003).
  7 bosqichli reja — foydalanuvchi keyin yuboradi (ROADMAP-WINDOWS'da joy tayyor).
- **O'zgargan fayllar:**
  - yangi: `windows/` (asl nusxadan, `diff -r` — bir xil), `windows/CLAUDE.md` (`@docs/STATE.md`), `windows/.gitignore`,
    `windows/docs/*`, `.claude/agents/{researcher,architect,developer,windows-tester}.md`, `.claude/skills/vazifa/SKILL.md`;
  - o'zgardi: `.claude/agents/privacy-guard.md` (+ "Windows qismi" bo'limi, Android ro'yxati o'zgarmagan),
    ildiz `CLAUDE.md` 8-qator ("bu repoda YO'Q" → `windows/`).
  - tegilmadi: `E:\Project\yangi-alifbo`, Android `app/`, `tools/`, `docs/`, boshqa 3 agent.
- **Testlar:** Docker ubuntu:24.04 (gcc 13.3, mingw 13-win32, NSIS 3.09): `sh build.sh` → `37/37 test o'tdi`, EXIT=0;
  exe 128 000 B, setup 221 943 B; DLL: ADVAPI32, KERNEL32, msvcrt, ole32, SHELL32, USER32 (tarmoq yo'q);
  ASLR/DEP yoqiq. Birinchi urinish FAIL — `build.sh` ni `/tmp` ga nusxalab ishlatilgan (`cd $(dirname $0)`), dispetcher xatosi.
- **Ochiq qolganlar:** 7 bosqichli reja; yangi agent turlari faqat keyingi sessiyada ro'yxatda ko'rinadi (bu sessiyada
  general-purpose + rol fayli); `windows/CLAUDE.md` importi sessiya `windows/` ichida ochilganda avtomatik yuklanadi.
