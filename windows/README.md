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
Consent=1
```
`Consent` — rozilik berilgan matn versiyasi; yo'q bo'lsa (yoki 0) ishga tushishda rozilik oynasi chiqadi.

## O'rnatish
- `YangiAlifbo-Setup-1.0.0.exe` — administrator huquqi kerak emas.
- Tashkilotlar uchun jim o'rnatish: `YangiAlifbo-Setup-1.0.0.exe /S` — foydalanuvchi birinchi ishga tushishda rozilik oynasini ko'radi.
- `YangiAlifbo-Setup-1.0.0.exe /S /CONSENT=1` — tashkilot foydalanuvchilarni oldindan xabardor qilgan bo'lsa, oyna chiqmaydi
  (installer `settings.ini` ga `Consent=1` yozadi). Xodimlarni dastur nima qilishi haqida xabardor qilish — tashkilot mas'uliyati.
  Muqobil: `settings.ini` ni (`[main] Consent=1`) GPO/skript bilan tarqatish.
- O'chirish: Windows Sozlamalari → Ilovalar → Yangi Alifbo.

## Yig'ish
Linux (Ubuntu): `apt install mingw-w64 nsis`, keyin `./build.sh`.
Yadro testlari: `tests/test_engine.c` (37 ta holat).

## Tuzilishi
- `src/engine.c` — platformaga bog'liq bo'lmagan konvertatsiya yadrosi (Android versiyada ham shu mantiq — D-011).
- `src/main.c` — Windows: klaviatura hook, tray, sozlamalar.
- `installer/setup.nsi` — o'rnatuvchi.
