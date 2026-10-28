---
name: vazifa
description: Windows qismi (windows/) uchun topshiriqni agentlar jamoasi bilan bajarish — qabul → researcher → architect → developer → windows-tester → privacy-guard → yakun (STATE, journal, CHANGELOG, INDEX, commit). Foydalanuvchi "/vazifa <topshiriq>" yozganda ishlating.
argument-hint: <topshiriq matni>
---

# /vazifa — Windows topshirig'i (dispetcher)

Sen — ASOSIY sessiya, **dispetcher**. Ishni o'zing qilmaysan: agentlarga topshirasan, natijalarini tekshirasan va
bosqichdan bosqichga o'tkazasan. Barcha yo'llar repo ildizidan: `windows/...`.
Topshiriq: **$ARGUMENTS**

## 0. QABUL
1. `windows/docs/STATE.md` ni o'qi (loyihani qayta o'qima — STATE'da yo'q narsa kerak bo'lsagina tegishli faylni o'qi).
2. Topshiriqni 2–3 jumlada qayta ifodala va hajmini aniqla:
   - **kichik** — 1–2 fayl, yangi qaror yo'q (matn, kichik xato);
   - **o'rta** — bir nechta fayl yoki yangi test to'plami, mavjud arxitektura ichida;
   - **katta** — yangi qism/qatlam, installer yoki paketlash turi, siyosat/maxfiylikka ta'sir, D-011 (Android) ga tegish.
3. Journal yozuvini och: `windows/docs/journal/YYYY-MM-DD-<qisqa-nom>.md` (shablon pastda), "So'rov" va "Hajm" ni yoz.
4. Noaniqlik **qarorni o'zgartiradigan** darajada bo'lsa — foydalanuvchiga **bir martada barcha savollarni** ber
   (AskUserQuestion). Aks holda savol bermay davom et va taxminlaringni journalga yoz.

## 1. TADQIQOT — `researcher`
Kichik topshiriqda o'tkazib yuboriladi. Agentga: mavzu, aniq savollar, qaysi qarorga ta'sir qiladi, chiqish fayli
`windows/docs/research/<mavzu>.md`. Natijada TEKSHIRILMAGAN da'volar bo'lsa — architect'ga shu belgisi bilan uzat.

## 2. LOYIHA — `architect`
Kirish: STATE + research fayli. Chiqish: `windows/docs/design/<mavzu>.md` (QABUL MEZONLARI o'lchanadigan bo'lsin —
tekshir; bo'lmasa qaytar). Yangi qaror → `W-NNN`.
- **Katta** topshiriqda dizaynni foydalanuvchiga qisqa ko'rsat (maqsad, muqobillar, mezonlar, xavflar) va **tasdiqni kut**.
- O'rta va kichikda — davom et.

## 3. KOD — `developer`
Kirish: dizayn fayli yo'li. Developer "DIZAYNDAN CHETGA CHIQISH KERAK" qaytarsa — architect'ga qaytar (katta bo'lsa — foydalanuvchiga).

## 4. TEST — `windows-tester`
Kirish: dizayn fayli (mezonlar) + o'zgargan fayllar ro'yxati.
- **FAIL** → developer'ga tester dalili (buyruq + chiqish) va asl sababi bilan qaytar → yana tester.
- **Ko'pi bilan 3 aylanish.** 3-dan keyin ham FAIL — to'xta, foydalanuvchiga hisobot: nima urinildi, dalil, taxminiy sabab.
- "TEKSHIRILMADI" natija PASS emas — sababini hal qil yoki hisobotda ochiq ayt.

## 5. XAVFSIZLIK — `privacy-guard`
Xavfsizlikka tegadigan har o'zgarishda **majburiy**: `src/main.c`, `build.sh` (`-l` ro'yxati), `installer/`, `res/app.manifest`,
sozlama/fayl/registr yozish, yangi Win32 API. Agentga "Windows qismi" bo'limi bo'yicha tekshirishni va tester bergan
`DLL Name` dalilini uzat. ❌ topilsa — commitdan oldin developer'ga qaytar (4-bosqich hisobiga).

## 6. YAKUN
1. `windows/docs/STATE.md` — **qayta yoz** (uzaytirma, ≤ 1 sahifa): versiyalar, tayyor, jarayonda, ochiq savollar,
   keyingi 3 qadam, muhim fayllar xaritasi.
2. Journal — to'ldir (qaror, o'zgargan fayllar, test natijalari, ochiq qolganlar).
3. `windows/docs/CHANGELOG.md` ("Chiqarilmagan"), `windows/docs/INDEX.md` (yangi hujjatlar), kerak bo'lsa `ROADMAP-WINDOWS.md`.
4. **Alohida commit**, faqat o'z yo'llari bilan (Android pipeline'ning staged fayllari aralashmasin):
   `git add <yo'llar> && git commit -m "Windows: <qisqa>" -- <yo'llar>`; keyin `git push origin master:main`
   (repo private ekaniga ishonch bo'lmasa — to'xta). `.claude/agent-memory/`, `.idea/` commit qilinmaydi.
5. Foydalanuvchiga qisqa hisobot: nima qilindi · test raqamlari (dalil bilan) · qo'lda tekshirish qadamlari · ochiq savollar.

## To'xtash nuqtalari (avtomatik davom etilmaydi — foydalanuvchidan so'ra)
- Qaytarib bo'lmaydigan amallar: repo'ni public qilish, **imzolash**, **Store'ga yuborish**, fayllarni o'chirish, force push.
- Yangi tashqi kutubxona (yoki `build.sh` ga yangi `-l`).
- Yangi tarmoq yoki ruxsat talabi (manifest capability, `runFullTrust`, elevation).
- Android qismiga (`app/`, `tools/`, ildiz `docs/`) tegish — D-011 dan tashqari.

## Journal shabloni
```markdown
# YYYY-MM-DD · <nom>
Bog'liq: [[STATE]] · [[DECISIONS]] · [[design/<mavzu>]] · [[research/<mavzu>]]
- **So'rov:** …
- **Hajm:** kichik/o'rta/katta — nega
- **Qaror:** … (W-NNN)
- **O'zgargan fayllar:** …
- **Testlar:** test_engine N/M · DLL importlari … · privacy-guard ✅/❌ (dalil)
- **Ochiq qolganlar:** …
```

## Agentlar
`researcher`, `architect`, `developer`, `windows-tester`, `privacy-guard` — `.claude/agents/`. Agent turi sessiyada
ko'rinmasa (fayl sessiya boshlangandan keyin yaratilgan) — `general-purpose` agentga o'sha `.md` faylining tanasini
brief sifatida ber va cheklovlarini (qaysi papkaga yozadi) aniq ayt.
