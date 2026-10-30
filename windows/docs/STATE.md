# STATE — Windows qismi (2026-10-30)
Bog'liq: [[INDEX]] · [[DECISIONS]] · [[ROADMAP-WINDOWS]] · [[STORE-READINESS]] · [[ARCHITECTURE]] · [[TESTING]] · oxirgi: [[journal/2026-10-30-bosqich-3]]

## Versiyalar
- Windows **1.0.0** (chiqqan, imzosiz). Chiqarilmagan: rozilik oynasi, MSIX prototipi, 0-, 1-, 2-, **3a-bosqich**. Android 2.0 parallel sessiyada.
- Monorepo `E:\Yangi-Alifbo\windows\` (W-001) + ildizda `shared/` (W-009, Windows egasi). Store yo'li — **MSIX**, NSIS ham qoladi (W-004).

## Tayyor
- Jonli almashtirish, ⌫ bekor, Ctrl+Alt+U, tray; parol himoyasi (ES_PASSWORD + UIA); NSIS per-user, `/S`.
- J1 rozilik (W-008) · J2 MSIX prototipi · 0-bosqich (W-013, W-014) · 1-bosqich (`engine_text16`, W-015…W-017).
- **2-bosqich** — Ctrl+Shift+Y belgilangan matn (UIA TextPattern o'qish, SendInput / Win11 Notepad `EM_REPLACESEL` yozish,
  W-018…W-022); chegara 8 192 birlik / 256 segment. Word ro'yxati tuzatildi. Foydalanuvchi: kichik matn ✅.
- **3a-bosqich — kod ✅, qo'lda sinov kutilmoqda:** `yangialifbo-convert.exe` (W-024; sudrab tashlash, SendTo, `--cli`) —
  .docx/.txt → `<nom>_yangi.<ext>`, asl fayl tegilmaydi; o'z ZIP/inflate (W-023), run xaritasi Lemma L1 (W-025), .txt kodirovka
  (W-026, CP1251 o'zbek kirill 100%), fayl yozish istisnosi QAT'IY 2 (W-027), test muhiti (W-028).
- Testlar (Docker `ya-build-test:24.04`, EXIT=0): eski to'plamlar o'zgarmagan · inflate 51 · zip 58 · xml 62 · ooxml 165 ·
  textfile 51 · docconv 62 · adversarial 78 · fuzz 4/4 · namunalar 21 · bench_doc 4/4 · net_gate 26 · LibreOffice 18/18.
  exe: asosiy 168 448 B (DLL 7: ADVAPI32 KERNEL32 msvcrt ole32 OLEAUT32 SHELL32 USER32) · convert 118 784 B (DLL 4: KERNEL32 msvcrt SHELL32 USER32).

## Foydalanuvchi qadamlari kutilmoqda
1. **3a qo'lda:** 13 sahifalik Word fayl (Q20/Q21 — Word'da xatosiz ochiladi, format saqlangan), sudrab tashlash va SendTo (Q25),
   internet fayli Protected View (Q22), installer yorliqlari (Q33) — [[TESTING]] Q20–Q35.
2. 2-bosqich qolgan Q-matritsa: Edge, Chrome, Telegram, Excel, parol, admin, tugma bandligi, rozilik qayta chiqişi.
3. Android promptlari `docs/android-prompts/0.md`, `1.md` ni yuborish; siyosat 1.1 ni public saytga chiqarish (W-005, to'xtash nuqtasi).

## Ochiq savollar
1. Bufer zaxira yo'li — hozir rad (QAT'IY 2 o'zgarmagan).
2. Imzosiz NSIS va ikkinchi exe — SmartScreen / Smart App Control (Q35).
3. `w:lang` uz-Cyrl → uz-Latn (Q32 kuzatuvidan keyin).

## Ma'lum muammolar
- [O'RTA] `SendInput` natijasi jonli rejimda tekshirilmaydi; to'liq ekran o'yinlari; parol maydoni jonli rejimda kechikib aniqlanadi.
- [PAST] 2-bosqich: asosiy exe zaxirasi ~1.5 KB (170 000 chegarasi); Notepad > 1 s osilsa `EM_REPLACESEL` kechikishi; darvoza leksik.
- [PAST] 3a: Word stored qismlarni qabul qilishi faqat qo'lda tekshiriladi (rad etsa — fixed Huffman W-qaror); qulashda yashirin
  `.yangi-*.tmp` qolishi mumkin; NTFS'dan FAT32 ga internet fayli → R_WRITE; uzun nomlar ro'yxatda kesiladi.
- [PAST] Elevation `TokenElevation`, UIPI IL; `build.sh` dist/ tozalanmaydi; Unicode litsenziya eslatmasi tarqatishda yo'q (STORE #44).

## Keyingi 3 qadam
1. 3a qo'lda sinov natijasi → kerak bo'lsa tuzatish; keyin "davom" → **3b-bosqich (.xlsx)**, W-029.
2. `/vazifa` "Kiritish ishonchliligi" (`main.c`) + `build.sh` dist tozalaş; asosiy exe hajm chegarasini qayta ko'rish.
3. Orakul (Android `Transliterator` jonli) ni `tools/vectors/` ga doimiy tekshiruv sifatida o'tkazish.

## Muhim fayllar
`src/main.c` (hook, UIA, conv_*) · `src/seltext.c` · `src/engine.c` (1–124 jonli D-011; 125+ butun matn) · `src/convert.c` (konvertor Win32) ·
`src/{docconv,ooxml,xmlscan,zipio,inflate,textfile}.c` (sof C) · `build.sh` · `tools/check_exe.sh` (`--profile convert`) · `tests/` ·
`tests/docs/` · `installer/setup.nsi` · `site/privacy/` · `docs/design/` · `CLAUDE.md`
