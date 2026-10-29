# STATE — Windows qismi (2026-10-29, kech)
Bog'liq: [[INDEX]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[STORE-READINESS]] · [[ARCHITECTURE]] · [[TESTING]] · oxirgi: [[journal/2026-10-29-bosqich-2]]

## Versiyalar
- Windows **1.0.0** (chiqqan, imzosiz). Chiqarilmagan: rozilik oynasi, MSIX prototipi, 0-, 1-, **2-bosqich**. Android 2.0 parallel sessiyada.
- Monorepo `E:\Yangi-Alifbo\windows\` (W-001) + ildizda `shared/` (W-009, Windows egasi). Store yo'li — **MSIX**, NSIS ham qoladi (W-004).

## Tayyor
- Jonli almashtirish, ⌫ bekor, Ctrl+Alt+U, tray; parol himoyasi (ES_PASSWORD + UIA); NSIS per-user, `/S`.
- J1 rozilik (W-008) ✅ · J2 MSIX prototipi ✅ · 0-bosqich ✅ (W-013, W-014) · 1-bosqich ✅ (`engine_text16`, W-015…W-017).
- **2-bosqich — kod ✅, qo'lda matritsa kutilmoqda:** Ctrl+Shift+Y (`ConvertHotkey`, W-020) → belgilangan matn UIA TextPattern bilan
  öqiladi (faqat bosilganda; avval elevated/ES_PASSWORD/parol kuzatuvçisi/IsPassword), `engine_text16`, faqat özgargan bölaklar
  `SendInput` bilan (fokus elementi har yozişdan oldin tekşiriladi), matn tozalanadi (W-018). Bufer yo'q (foydalanuvchi qarori).
  OLEAUT32 ruxsat (W-019). Rozilik `CONSENT_VERSION 2`, siyosat 1.1 (W-021) — repoda, public saytga chiqmagan.
  Foydalanuvchi sinovidan tuzatişlar: Word avtomatik ro'yxati (raqam GetText'da bor, belgi yurişida yo'q); Win11 Notepad —
  `EM_REPLACESEL` (W-022, manbada aynan 1, `src/main.c`), boşqa joyda tez SendInput; 10-qadam 3 s + bekor qiliş.
- Testlar (Docker, EXIT=0): test_engine 37 · consent 190 · consent_edge 656 · vektorlar 444 · vectors_bad 9 · test_text 101 ·
  test_text_edge 37 · test_seltext 182 · test_seltext_edge 66 · bench 22/22 · darvoza ×2 · net_gate 18; exe 168 448 B (≤ 170 000);
  DLL: ADVAPI32 KERNEL32 msvcrt ole32 OLEAUT32 SHELL32 USER32.

## Foydalanuvchi qadamlari kutilmoqda
0. Dasturni "Çiqiş" bilan yopib qayta yig'iş (repo `dist/` da W-022 dan oldingi exe — ishlab turgan exe faylni band qilgan edi).
1. **Qo'lda Q1–Q19** ([[TESTING]] 4-bo'lim): avval Q17 (Word ro'yxat) va Q18 (Notepad 1/3 qator, Ctrl+Z), keyin Edge, Chrome,
   Telegram, Excel, parol, admin oyna, tugma bandligi (Q7a), rozilik qayta chiqişi (Q13) → natija jadvali [[design/bosqich-2]] shaklida.
2. Android promptlari `docs/android-prompts/0.md`, `1.md` ni yuborish; 6 FARQ qatori (233, 280, 281, 343, 344, 371).
3. Siyosat 1.1 ni public `yangi-alifbo-site` ga chiqarish (W-005, to'xtash nuqtasi).

## Ochiq savollar
1. Bufer zaxira yo'li — Q-matritsa natijasidan keyin qaror (hozir rad, QAT'IY 2 o'zgarmagan).
2. To'g'ridan-to'g'ri NSIS EXE imzosiz qoladimi (SmartScreen; Win11 Smart App Control).

## Ma'lum muammolar
- [O'RTA] `SendInput` natijasi jonli rejimda tekshirilmaydi (`send_action`) — kam holatda `h` yutiladi.
- [O'RTA] To'liq ekran o'yinlarda jonli rejim boshqaruvni buzadi — QUNS taklif.
- [O'RTA] Parol maydoni jonli rejimda kechikib aniqlanadi (UIA 40/300 ms).
- [PAST] 2-bosqich: konstantalar (timeout 1/3 s, 150/2000/1000 ms, chegaralar) o'lchanmagan; uzun abzas > 8192 birlik → "juda köp";
  bo'sh-run (`ь`) → rad xabari; exe zaxirasi ~1.5 KB (keyingi xususiyatda 170 000 çegarasini qayta körib çiqiş).
- [PAST] W-022: Notepad > 1 s osilsa `EM_REPLACESEL` kechikib bajarilişi mumkin (PARTIAL xabaridan keyin); darvoza leksik
  (`#define` orqali raqamli xabar ushlanmaydi). GUI Q17–Q19 hali qo'lda tekşirilmagan.
- [PAST] Elevation `TokenElevation`, UIPI IL bo'yicha; UWP ExcludeApps; `build.sh` dist/ tozalanmaydi; bo'sh `%APPDATA%` papkasi;
  Unicode litsenziya eslatmasi tarqatishda yo'q (STORE #44).

## Keyingi 3 qadam
1. Q-matritsa natijasi → kerak bo'lsa 2-bosqich tuzatishlari (`/vazifa`), keyin "davom" → **3-bosqich** (hujjat konvertori .txt/.docx/.xlsx; miniz — W-qaror).
2. `/vazifa` "Kiritish ishonchliligi" (`main.c`): SendInput natijasi, IL, to'liq ekran; + `build.sh` dist tozalaş.
3. Orakul (Android `Transliterator` jonli) ni `tools/vectors/` ga doimiy tekshiruv sifatida o'tkazish.

## Muhim fayllar
`src/main.c` (hook, UIA, conv_* ishchi oqim) · `src/seltext.c` (2-bosqich sof C) · `src/engine.c` (1–124 jonli D-011; 125+ butun matn) ·
`src/engine_uni.h` · `src/consent.c` · `build.sh` · `tools/check_exe.sh` · `tools/vectors/` · `../shared/vectors/` · `tests/` · `third_party/` ·
`installer/setup.nsi` · `packaging/msix/` · `site/privacy/` · `docs/design/` · `docs/android-prompts/` · `CLAUDE.md`
