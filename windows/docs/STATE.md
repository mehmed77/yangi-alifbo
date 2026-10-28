# STATE — Windows qismi (2026-10-28, kechqurun)
Bog'liq: [[INDEX]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[STORE-READINESS]] · oxirgi: [[journal/2026-10-28-reja-savollari]]

## Versiyalar
- Windows **1.0.0** (chiqqan, imzosiz). Chiqarilmagan: rozilik oynasi, MSIX prototipi. Android 1.9.0, 2.0 parallel sessiyada.
- Monorepo `E:\Yangi-Alifbo\windows\` (W-001); asl `E:\Project\yangi-alifbo` — tegilmaydi. Store yo'li — **MSIX**, NSIS ham qoladi (W-004).

## Tayyor
- Jonli almashtirish, ⌫ bekor, Ctrl+Alt+U, tray; parol himoyasi (ES_PASSWORD + UIA); NSIS per-user, `/S`.
- **Rozilik oynasi (W-008):** "Roziman"siz hook/UIA/timer/hotkey/tray yo'q; rozilik faqat tugma bosilganda (fokus sharti);
  "Çiqiş" → Run o'chadi; `/S /CONSENT=1`; tray'dan qaytarib olish; halol parol matni (README, installer, Qoidalar).
- Testlar (Docker, W-003): test_engine 37/37 · test_consent 190/190 · test_consent_edge 656/656; exe 133 120 B; DLL — tarmoq yo'q.
- MSIX prototipi fayllari `packaging/msix/` (loose-file registratsiya, `StartupTask`) — [[design/msix-prototype]].
- Maxfiylik siyosati loyihasi uz+en `site/privacy/` (privacy-guard tuzatishlari bilan, aloqa email bor) — nashr qilinmagan.
- Agentlar + `/vazifa`; Store auditi [[STORE-READINESS]].

## Jarayonda — foydalanuvchi qadamlari kutilmoqda
1. **MSIX prototip sinovi** (M0–M9): NSIS versiyasini o'chirish → Developer Mode (Sozlamalar → Tizim → Kengaytirilgan) →
   `msix-dev.ps1 -Action Register` → Notepad/Edge sinovlari → sign out/in → Status → Unregister. **Hook ishlamasa — to'xta (W-004).**
2. **Rozilik oynasi qo'lda sinovi** (M1–M8, M15–M17) — `dist/YangiAlifbo.exe`.

## Ochiq savollar
1. ✅ **Reja kiritildi** — [[ROADMAP-WINDOWS]] 0–7; bosqichlar J1/J2 tugaguncha boshlanmaydi, har bosqich oxirida "davom".
   ✅ Reja savollariga javob: W-009 `shared/` egasi Windows · W-010 kirill = Android `Transliterator` · W-011 tugma to'qnashuvi · W-012 `.oxt` GPL-3.0.
2. Siyosat matnini ko'rib chiqish → public `yangi-alifbo-site` repo yaratish va Pages (to'xtash nuqtasi).
3. To'g'ridan-to'g'ri NSIS EXE imzosiz qoladimi (SmartScreen).

## Ma'lum muammolar
- [O'RTA] Parol maydoni kechikib aniqlanadi (UIA faqat signaldan keyin 40/300 ms) va UIA ishlamasa jim o'chadi (`main.c` focus_watcher).
- [PAST] Rozilikdan oldin bo'sh `%APPDATA%\YangiAlifbo` papkasi yaratiladi (`settings_path`).

## Keyingi 3 qadam
1. Foydalanuvchi: MSIX prototip (J2) va rozilik oynasi (J1) qo'lda sinov natijalari → keyin **0-bosqich** ("davom" bilan).
2. `/vazifa` parol himoyasini mustahkamlash (UIA `AddFocusChangedEventHandler` yoki "noma'lum" holatda almashtirmaslik).
3. Prototip PASS bo'lsa: Windows SDK (VS 2022) bilan `makeappx` + WACK, MSIX'da `/autostart` (`uap10:Parameters`), Store listing matni.

## Muhim fayllar
`src/main.c` (hook, UIA, rozilik oqimi, tray) · `src/consent.c` · `src/engine.c` (D-011) · `res/app.rc` (IDD_CONSENT) ·
`installer/setup.nsi` · `packaging/msix/` · `site/privacy/` · `CLAUDE.md` (qoidalar, Docker, parallel sessiya) · `docs/design/`
