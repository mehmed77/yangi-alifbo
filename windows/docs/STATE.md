# STATE — Windows qismi (2026-10-28)
Bog'liq: [[INDEX]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[STORE-READINESS]] · oxirgi: [[journal/2026-10-28-store-audit]]

## Versiyalar
- Windows **1.0.0** (2026-10-23; `setup.nsi`, `app.rc`, `app.manifest` mos) — imzosiz, tarqatilmagan. Android 1.9.0 (vc 19), 2.0 ishlanmoqda.
- Monorepo `E:\Yangi-Alifbo\windows\` (W-001); asl nusxa `E:\Project\yangi-alifbo` — tegilmaydi.

## Tayyor
- Jonli almashtirish, ⌫ bilan bekor qilish, Ctrl+Alt+U, tray; parol himoyasi (ES_PASSWORD + UIA), elevated/istisno oynalar.
- NSIS per-user installer, `/S`, Add/Remove, toza o'chirish. ASLR/DEP yoqiq. Tarmoq DLL yo'q.
- Docker'da yig'ish (W-003): `37/37 test o'tdi`, exe 128 000 B, setup 221 943 B.
- Agentlar (researcher, architect, developer, windows-tester, privacy-guard+Windows) va `/vazifa` oqimi; vault (W-002).
- Store auditi: [[STORE-READINESS]] — 43 talab: ✅ 15 · ❌ 13 · ❓ 15. **Hozir topshirib bo'lmaydi.**

## Jarayonda
- Hech narsa (audit tugadi, kod yozilmagan).

## Ochiq savollar (foydalanuvchi)
1. **7 bosqichli reja** → [[ROADMAP-WINDOWS]] ga kiritish (STORE-READINESS "Bosqich" ustuni shunga bog'liq).
2. Store yo'li: **MSIX** (bepul imzo + CDN; kodda `StartupTask`, `runFullTrust`, Windows SDK) yoki **EXE URL** (Certum €25–209 yoki
   SignPath — ochiq kod, D-057 ga zid; ommaviy hosting).
3. Privacy policy sahifasi qayerda (alohida public repo / Pages / domen); Publisher nomi (shaxs yoki "Yangi Alifbo").
4. Birinchi ishga tushish: rozilik oynasi (tavsiya) yoki faqat ma'lumot; jim o'rnatishda autostart standart yoqiqmi.
5. Windows SDK (makeappx/WACK/signtool): lokal o'rnatish yoki CI windows runner.

## Ma'lum muammolar (privacy-guard, 2026-10-28)
- [O'RTA] Parol maydoni kechikib aniqlanadi: UIA faqat sichqoncha/Tab/Enter/oyna almashishidan keyin 40 + 300 ms da tekshiriladi
  (`main.c:205-214`, `294`, `326-329`) — sahifa fokusni keyinroq o'zi parol maydoniga ko'chirsa, almashtirish ishlaydi.
- [O'RTA] UIA ishga tushmasa (`main.c:203`) brauzer parol himoyasi jimgina o'chadi.
- [PAST] README/installer/`show_rules` dagi "parol maydonlarida ishlamaydi" va'dasi mutlaq; `README:43` iOS eslatmasi.

## Keyingi 3 qadam
1. Foydalanuvchi: 7 bosqichli rejani yuborish + yuqoridagi 2–5 savollarga javob.
2. `/vazifa` parol himoyasini mustahkamlash (UIA `AddFocusChangedEventHandler` yoki "noma'lum" holatda almashtirmaslik) — Store'dan oldin ham kerak.
3. `/vazifa` birinchi ishga tushish oynasi + privacy policy matni (ikkala Store yo'lida ham majburiy); MSIX tanlansa — hook prototipi.

## Muhim fayllar
`src/main.c` (hook, UIA, tray, sozlama) · `src/engine.c` (qoidalar, D-011 = `app/.../Engine.java`) · `installer/setup.nsi` ·
`res/app.manifest` · `build.sh` · `CLAUDE.md` (qoidalar, Docker buyrug'i) · `docs/STORE-READINESS.md` · `docs/research/store-readiness.md`
