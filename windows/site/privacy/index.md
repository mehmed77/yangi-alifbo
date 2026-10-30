---
title: "Yangi Alifbo — maxfiylik siyosati"
lang: uz
---

# Yangi Alifbo — maxfiylik siyosati

**Versiya:** 1.1 (loyiha) · **Sana:** 2026-10-30 · **Naşr qiluvçi:** Yangi Alifbo

[English version](en.md)

## Qisqaça

- Dastur siz bosgan tugmalarni **faqat sizning kompyuteringizda, xotirada** köradi — faqat `sh`, `ch`, `o'`, `g'` juftliklarini `ş`, `ç`, `ö`, `ğ` ga almaştiriş uçun.
- Siz matnni belgilab `Ctrl+Shift+Y` (standart; sozlamada özgartiriş mumkin) bosganingizda — **faqat şunda** — dastur belgilangan matnni öqib, yangi alifboga
  öğiradi va öşa joyga qayta yozadi (2a-bölim).
- Siz faylni "Yangi alifbo — hujjat öğiriş" ga bersangiz — **faqat şunda** — dastur uni kompyuterning özida öğirib, natijani
  yonidagi yangi faylga yozadi; asl fayl özgarmaydi (2b-bölim).
- Siz yozgan matn **saqlanmaydi**, diskka yozilmaydi va **heç qayerga yuborilmaydi**.
- Dastur **internetga ulanmaydi**. Telemetriya, analitika, xatolik hisobotlari (crash report) va reklama **yöq**.
- Maʼlumotlaringiz uçinçi tomonga berilmaydi va sotilmaydi.

## 1. Dastur nima qiladi

Yangi Alifbo — Windows uçun bepul dastur. U fonda işlaydi va siz odatdagidek yozgan harflarni yangi alifboga özi almaştiradi
(`sh → ş`, `ch → ç`, `o' → ö`, `g' → ğ`). Buning uçun dastur Windowsʼning klaviatura va siçqonça kuzatuvini
(`WH_KEYBOARD_LL`, `WH_MOUSE_LL`) işlatadi va almaştirilgan harfni özi yozib beradi.

## 2. Tugma bosişlari

- Dastur bosilgan tugmani köradi va u qaysi harf ekanini aniqlaydi.
- Oxirgi yozilgan bir neçta belgi (eng köpi 64 ta) **faqat operativ xotirada** turadi — faqat keyingi harf bilan juftlik
  hosil böladimi, şuni biliş uçun.
- Bu xotira tez-tez tozalanadi: boşqa oynaga ötganda, siçqonça bosilganda, strelka, Enter, Tab, Esc kabi tugmalarda,
  Ctrl/Alt/Win bilan bosilgan tugmalarda va dastur öçirilganda. Dasturdan çiqilganda xotira butunlay yöqoladi.
- Siçqonçadan faqat "tugma bosildi" degan hodisa işlatiladi (kursor boşqa joyga ötgan bölişi mumkinligini biliş uçun).
  Kursor joylaşuvi yozib olinmaydi.
- Tugma bosişlari diskka yozilmaydi, log qilinmaydi va heç kimga yuborilmaydi.
- Dastur almaşuv buferini (clipboard) öqimaydi.

## 2a. Belgilangan matnni öğiriş

Siz matnni belgilab Ctrl+Shift+Y (yoki sozlamada tanlagan tugmani) bosganingizda — faqat şunda — dastur Windows UI Automation orqali
faqat belgilangan matnni öqiydi, uni kompyuterning özida yangi alifboga öğiradi va özgargan sözlarni klaviatura orqali (Notepad'da — uning öz almaştiriş
buyrug'i bilan) öşa joyga qayta yozadi.

- Öqiş va yoziş faqat şu bosiş uçun; matn diskka yozilmaydi, log qilinmaydi, almaşuv buferi (clipboard) işlatilmaydi, heç qayerga yuborilmaydi.
- Dastur öz xotirasidagi nusxalarni iş tugaşi bilan öçiradi. Windows va siz işlatayotgan dastur özlarining içki xotirasida matnni qisqa vaqt
  saqlaşi mumkin — bu bizning nazoratimizda emas.
- Öqişdan oldin tekşiriladi: parol maydoni, administrator huquqidagi oyna yoki istisno qilingan dastur bölsa — matn öqilmaydi.
- Bildirişnomalarda siz yozgan matn körsatilmaydi.

## 2b. Hujjatlarni öğiriş

Siz faylni "Yangi alifbo — hujjat öğiriş" oynasiga taşlaganingizda, Explorer'da "Yuboriş → Yangi alifboga öğiriş" ni tanlaganingizda
yoki buyruq qatorida berganingizda — faqat şunda — dastur şu faylni kompyuterning özida öqiydi, yangi alifboga öğiradi va natijani
öşa papkaga yangi faylga (`<nom>_yangi.<kengaytma>`) yozadi.

- Asl fayl özgartirilmaydi va uning ustidan yozilmaydi.
- Fayl matni heç qayerga yuborilmaydi, log qilinmaydi, almaşuv buferi işlatilmaydi. Oynadagi hisobotda faqat fayl nomi va sonlar körsatiladi.
- Hujjat xususiyatlari (muallif, sana) özgartirilmaydi. Fayl internetdan yuklangan bölsa, yangi faylga ham faqat şu belgi (zona raqami)
  qöyiladi — yuklab olingan manzil köçirilmaydi.
- Tarmoq papkasidagi va faqat bulutda turgan (masalan OneDrive) fayllar öqilmaydi. Natija OneDrive papkasiga yozilsa, uni OneDrive
  özi sinxronlaydi — bu bizning nazoratimizda emas.
- Dastur öz xotirasidagi nusxalarni iş tugaşi bilan öçiradi. Dastur kutilmaganda yopilsa, öşa papkada yaşirin vaqtinçalik fayl
  (`.yangi-….tmp`) qolişi mumkin — uni öçirib taşlaş mumkin.

## 3. Kompyuterda saqlanadigan narsalar

Fon dasturi diskka faqat bitta sozlamalar fayli yozadi: `%APPDATA%\YangiAlifbo\settings.ini`. Kamdan-kam hollarda, `%APPDATA%` papkasi
aniqlanmasa, şu fayl dastur papkasiga (`%LOCALAPPDATA%\Programs\YangiAlifbo\settings.ini`) yoziladi. Unda faqat şular bor:

| Sozlama | Maʼnosi |
|---|---|
| `Enabled` | Dastur yoqilganmi (1/0) |
| `BackspaceUndo` | Backspace bilan almaşuvni bekor qiliş yoqilganmi (1/0) |
| `PasswordGuard` | Parol maydonlarini himoya qiliş yoqilganmi (1/0) |
| `ExcludeApps` | Dastur işlamaydigan programmalar nomlari röyxati (masalan, `mstsc.exe;vmconnect.exe`) |
| `FirstRunDone` | Dastur birinçi marta işga tuşganmi (1) |
| `ConvertHotkey` | Belgilangan matnni öğiriş tugmasi (masalan `Ctrl+Shift+Y`; `0` — öçiq) |
| `Consent` | Rozilik: "Roziman" bosilgan rozilik matnining versiya raqami |

Bu faylda siz yozgan matn **yöq**. `settings.ini` dastur öçirilgunça yoki siz uni öçirgunça saqlanadi; tugma bosişlari
faqat yozayotgan paytingizda xotirada turadi.

Windows registrida:

- `HKCU\Software\Microsoft\Windows\CurrentVersion\Run` — "Windows bilan birga işga tuşiş" yoqilgan bölsa (örnatuvçida, şu
  jumladan jim `/S` örnatişda, standart yoqiq; tray menyusidan öçiriladi): dastur faylining yöli va `/autostart` parametri.
  [MSIX sinovidan keyin tasdiqlanadi] Microsoft Store versiyasida buning örniga Windowsʼning "Işga tuşiş" (Startup) vazifasi
  işlatiladi va uni Sozlamalar → Ilovalar → Işga tuşiş bölimida öçiriş mumkin.
- Örnatuvçining "Programmalarni öçiriş" yozuvi (`HKCU\...\Uninstall\YangiAlifbo`): dastur nomi, versiyasi, naşr qiluvçi
  va örnatilgan papka yöli.

Bundan taşqari diskda faqat siz öğirgan hujjat natijasi bor — siz tanlagan fayl yonida (`<nom>_yangi.<kengaytma>`); uni faqat siz
öçirasiz. Hujjat öğirgiçi (2b) sozlama, hisobot yoki log yozmaydi va registrga tegmaydi.

## 4. Qaysi oynada işlayotganini tekşiriş

Dastur almaştiriş kerakmi yoki yöqmi, şuni biliş uçun:

- faol oynaning programma nomini (masalan, `mstsc.exe`) istisno röyxati bilan solişturadi;
- oyna administrator huquqida işlayotganini tekşiradi — bunday oynalarga tegmaydi.

Bu maʼlumotlar faqat şu zahoti işlatiladi, **saqlanmaydi** va heç qayerga yuborilmaydi.

## 5. Parol maydonlari

Parol maydonida dastur harflarni almaştirmaydi. Buning uçun:

- klassik Windows parol maydonlarini (`ES_PASSWORD`) tekşiradi;
- Windows UI Automation orqali fokusdagi maydon "parol" deb belgilanganmi — **faqat şuni** söraydi. Bu tekşiruvda maydon
  içidagi matn öqilmaydi.

**Halol ogohlantiriş — bu himoya 100% emas:**

- baʼzi dasturlar va saytlar parol maydonini "parol" deb belgilamaydi — unda dastur uni tanimaydi;
- sahifa fokusni keyinroq özi parol maydoniga ötkazsa, tekşiruv keçikişi mumkin;
- baʼzi kompyuterlarda UI Automation işlamasa, brauzerdagi parol maydonlari tanilmaydi.

Parol yoki maxfiy matn yozişdan oldin dasturni **Ctrl+Alt+U** bilan öçirib qöyişingiz mumkin (qayta yoqiş ham Ctrl+Alt+U).
Dastur siz yozgan parolni baribir saqlamaydi va yubormaydi — xavf faqat parolingiz harflari almaşib qolişida.

## 6. Tarmoq

Dastur internetga yoki boşqa tarmoqqa ulanmaydi, heç qanday maʼlumot yubormaydi va qabul qilmaydi. Yangilanişlarni özi
tekşirmaydi.

## 7. Microsoft Store

Dasturni Microsoft Store orqali örnatsangiz yoki yangilasangiz, Microsoft öz xizmatlari doirasida maʼlumot yiğişi mumkin
(masalan, xarid va örnatiş haqida). Bu bizning nazoratimizda emas va bizga berilmaydi. Batafsil: Microsoft maxfiylik
bayonoti — <https://privacy.microsoft.com/privacystatement>.

## 8. Bolalar

Dastur heç kimdan, şu jumladan bolalardan, şaxsiy maʼlumot yiğmaydi.

## 9. Maʼlumotlarni öçiriş

- **Örnatuvçi (EXE) bilan örnatilgan bölsa:** "Programmalarni öçiriş" orqali öçirsangiz, `settings.ini`, avtomatik işga
  tuşiş yozuvi va Uninstall yozuvi öçiriladi. Agar `settings.ini` dastur papkasiga yozilgan bölsa (3-bölim), uni qölda
  öçiriş kerak bölişi mumkin.
- **Microsoft Store versiyasi:** [MSIX sinovidan keyin tasdiqlanadi] Windows paketlangan ilova öçirilganda uning
  sozlamalarini odatda birga öçiradi; agar `%APPDATA%\YangiAlifbo` papkasi qolsa, uni qölda öçiriş mumkin.
- Dastur xotirasidagi belgilar dasturdan çiqişingiz bilan yöqoladi.

## 10. Özgarişlar

Bu siyosat özgarsa, yangi versiya şu sahifada sana bilan eʼlon qilinadi.

## 11. Aloqa

Savollar bölsa: <yangialifbouz@gmail.com>
