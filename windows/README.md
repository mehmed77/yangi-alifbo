# Yangi Alifbo — Windows uchun jonli yozish

Foydalanuvchi odatdagidek yozadi, dastur harflarni darhol yangi alifboga almashtiradi:

| Yozasiz | Chiqadi |
|---|---|
| sh / Sh / SH | ş / Ş |
| ch / Ch / CH | ç / Ç |
| o' o` o‘ oʻ  | ö / Ö |
| g' g` g‘ gʻ  | ğ / Ğ |

- **Inglizcha so'z** (show, check): almashgandan keyin darhol **Backspace** — asl harflar qaytadi.
- **Tutuq belgisi** bilan yozilgan so'z o'zgarmaydi: Is'hoq, as'hob.
- **Ctrl+Alt+U** — yoqish / o'chirish. Tray'dagi Ş ikonka orqali ham boshqariladi.
- **Ctrl+Shift+Y** — belgilangan matnni yangi alifboga o'girish (kirill va eski lotin ham: `Тошкент` → `Toşkent`, `o'zbek` → `özbek`).
  Faqat o'zgargan so'zlar qayta yoziladi, ilovaning o'z **Ctrl+Z** si qaytaradi. Parol maydonida, administrator oynasida va
  matnni UI Automation orqali bermaydigan dasturlarda ishlamaydi (tray xabari). Ctrl+Alt+U holatiga bog'liq emas.

## Maxfiylik
- Birinchi ishga tushishda rozilik oynasi: «Roziman» bosilmaguncha klaviatura hook'i o'rnatilmaydi; «Çiqiş» — dastur yopiladi.
- Internetga ulanmaydi, telemetriya yo'q (tarmoq kutubxonalari import qilinmaydi).
- Yozilgan matn diskka yozilmaydi va log qilinmaydi: xotirada oxirgi 64 belgigacha, oyna/sichqoncha/dastur yopilishida tozalanadi.
- Diskka faqat `settings.ini` (sozlamalar va rozilik versiyasi).
- Rozilikni qaytarib olish: tray → «Rozilikni qaytarib oliş va çiqiş» yoki dasturni o'chirish.

## Xavfsizlik va barqarorlik
- **Parol maydonlari:** Windows (`ES_PASSWORD`) yoki brauzer/dastur UI Automation orqali "parol" deb belgilagan maydonda almashtirish o'chadi. Bu kafolat emas: brauzerda tekshiruv fokus o'zgargandan 40–300 ms keyin bo'ladi, ba'zi saytlar maydonni belgilamaydi, UI Automation ishga tushmasa brauzer himoyasi ishlamaydi, `PasswordGuard=0` uni o'chiradi. Parol yozishdan oldin **Ctrl+Alt+U** bilan o'chiring.
- Administrator huquqidagi oynalarda tugmani yutib yubormaydi.
- Rus/kirill klaviaturasida hech narsaga tegmaydi (belgi joriy klaviatura tilidan olinadi).
- Sichqoncha bosilsa, strelka, Enter, Tab — holat tozalanadi (noto'g'ri juftlik hosil bo'lmaydi).
- Uxlash rejimidan keyin va har 5 daqiqada hook yangilanadi (faqat rozilikdan keyin).

## Sozlamalar
`%APPDATA%\YangiAlifbo\settings.ini`:
```
[main]
Enabled=1
BackspaceUndo=1
PasswordGuard=1
ExcludeApps=mstsc.exe;vmconnect.exe
ConvertHotkey=Ctrl+Shift+Y
Consent=2
```
`Consent` — rozilik berilgan matn versiyasi; joriy versiyadan kichik bo'lsa (yo'q, 0 yoki 1.0.0 dagi 1) ishga tushishda rozilik oynasi chiqadi.
`ConvertHotkey` — belgilangan matn tugmasi: `Ctrl+Shift`, `Alt+Shift` yoki `Ctrl+Alt+Shift` + `A–Z`/`0–9`/`F1–F24` (F12 dan tashqari);
`0` / `off` / bo'sh — o'chiq. Noto'g'ri yoki band bo'lsa — tray xabari (band bo'lsa menyuda "tugma band").

## O'rnatish
- `YangiAlifbo-Setup-1.0.0.exe` — administrator huquqi kerak emas.
- Tashkilotlar uchun jim o'rnatish: `YangiAlifbo-Setup-1.0.0.exe /S` — foydalanuvchi birinchi ishga tushishda rozilik oynasini ko'radi.
- `YangiAlifbo-Setup-1.0.0.exe /S /CONSENT=1` — tashkilot foydalanuvchilarni oldindan xabardor qilgan bo'lsa, oyna chiqmaydi
  (installer `settings.ini` ga joriy rozilik versiyasini — `Consent=2` — yozadi). Xodimlarni dastur nima qilishi haqida xabardor qilish — tashkilot mas'uliyati.
  Muqobil: `settings.ini` ni (`[main] Consent=2`) GPO/skript bilan tarqatish.
- O'chirish: Windows Sozlamalari → Ilovalar → Yangi Alifbo.

## Yig'ish
Linux (Ubuntu): `apt install mingw-w64 nsis`, keyin `./build.sh`.
Yadro testlari: `tests/test_engine.c` (37 ta holat).

## Tuzilishi
- `src/engine.c` — platformaga bog'liq bo'lmagan konvertatsiya yadrosi (Android versiyada ham shu mantiq — D-011).
- `src/main.c` — Windows: klaviatura hook, tray, sozlamalar, belgilangan matn (UIA ishchi oqimi).
- `src/seltext.c` — belgilangan matn rejasi (o'zgargan bo'laklar), tugma satri, xabarlar (platformaga bog'liq emas, `tests/test_seltext.c`).
- `installer/setup.nsi` — o'rnatuvchi.
