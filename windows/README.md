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

## Xavfsizlik va barqarorlik
- Parol maydonlarida ishlamaydi (oddiy dasturlar va brauzerlar — UI Automation orqali).
- Administrator huquqidagi oynalarda tugmani yutib yubormaydi.
- Rus/kirill klaviaturasida hech narsaga tegmaydi (belgi joriy klaviatura tilidan olinadi).
- Sichqoncha bosilsa, strelka, Enter, Tab — holat tozalanadi (noto'g'ri juftlik hosil bo'lmaydi).
- Uxlash rejimidan keyin va har 5 daqiqada hook yangilanadi.

## Sozlamalar
`%APPDATA%\YangiAlifbo\settings.ini`:
```
[main]
Enabled=1
BackspaceUndo=1
PasswordGuard=1
ExcludeApps=mstsc.exe;vmconnect.exe
```

## O'rnatish
- `YangiAlifbo-Setup-1.0.0.exe` — administrator huquqi kerak emas.
- Tashkilotlar uchun jim o'rnatish: `YangiAlifbo-Setup-1.0.0.exe /S`
- O'chirish: Windows Sozlamalari → Ilovalar → Yangi Alifbo.

## Yig'ish
Linux (Ubuntu): `apt install mingw-w64 nsis`, keyin `./build.sh`.
Yadro testlari: `tests/test_engine.c` (37 ta holat).

## Tuzilishi
- `src/engine.c` — platformaga bog'liq bo'lmagan konvertatsiya yadrosi (Android/iOS versiyada ham shu mantiq ishlatiladi).
- `src/main.c` — Windows: klaviatura hook, tray, sozlamalar.
- `installer/setup.nsi` — o'rnatuvchi.
