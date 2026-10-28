# shared/vectors — umumiy konvertatsiya vektorlari (format v1)

`convert.tsv` — Windows (`engine.c`, keyin 1/3/7-bosqich yadrolari) va Android (`Engine.java`, `Transliterator.java`)
bitta matnni bir xil o'girishining yagona haqiqat manbai (W-009, W-010, W-013; D-011 kengaytmasi).

- **Egasi — Windows sessiyasi.** Android sessiyasi faylni **faqat o'qiydi** (testda). O'zgarish — W-/D-qaror va
  foydalanuvchiga xabar bilan.
- **Qo'lda tahrirlanmaydi.** Yangi qator → `windows/build/vectors/draft.tsv` (yoki joriy faylning nusxasi) →
  `sh windows/tools/vectors/gen.sh write <yangi.tsv> <kirish.tsv>` → diff ko'rib → shu yerga nusxa.
  Kutilgan natijalar (`live`, `text`, `cyr`) generator tomonidan Android klasslaridan olinadi.
- Tekshirish: `sh windows/tools/vectors/gen.sh check` (JDK 21) — Android natijasi bilan; C — `windows/tests/test_vectors.c`.

## Fayl
- UTF-8, **BOMsiz**, qator oxiri faqat **LF**, fayl LF bilan tugaydi; qator ≤ 4096 bayt.
- `#` bilan boshlanadigan qator — izoh; bo'sh qator — e'tiborsiz. Majburiy izohlar:
  `# format: 1` va `# android: Engine.java <sha256[0:12]> Transliterator.java <sha256[0:12]>` (generator yozadi —
  kutilgan natijalar qaysi Android manbasidan olinganini ko'rsatadi).
- Birinchi izoh bo'lmagan qator — sarlavha, aynan: `mode⇥opt⇥cat⇥in⇥want⇥note`.
- Har qator aynan **6 maydon** (5 ta TAB); `note` bo'sh bo'lishi mumkin, TAB baribir yoziladi.

| Ustun | Qiymatlar | Ma'nosi |
|---|---|---|
| `mode` | `live` · `keys` · `text` · `cyr` | rejim (pastda) |
| `opt` | `-` · `tutuq` (faqat `text`/`cyr`) · `noundo` (faqat `keys`) | `tutuq` → `Transliterator.convert(in, true)`; `noundo` → Windows `backspace_undo = 0` |
| `cat` | `[a-z_]+` | toifa (minimal sonlar — `windows/tests/test_vectors.c` `MINS[]`) |
| `in` | escape'li matn | kirish |
| `want` | escape'li matn | kutilgan natija (`?` — faqat qoralama faylda: "generator to'ldirsin") |
| `note` | erkin matn (TAB/LF yo'q) | izoh; `FARQ(qo'lda: …)` — qo'lda yozilgan kutilgan Android natijasidan farq qilgan (W-010) |

## Rejimlar
| Rejim | Kutilgan natija manbasi | Windows | Android |
|---|---|---|---|
| `live` | `Engine.convertText(in)` (= `engine_convert_text`, D-011) | har belgi `engine_char` **va** `engine_convert_text` | `Engine.convertText` (tavsiya: `TypingLogic` ketma-ket ham) |
| `keys` | qo'lda; Windows yadrosi semantikasi (tarix, ⌫ bekor, reset) | tekshiriladi | o'tkaziladi (sanaladi) — Android ⌫ semantikasi boshqa |
| `text` | `Transliterator.convert(in, opt == tutuq)` | 1-bosqichda | tekshiriladi |
| `cyr` | xuddi shu; `in` da kirill harf bor | 1-bosqichda | tekshiriladi |

## Escape (`in`, `want`)
- `\\` → `\` · `\t` → TAB · `\n` → LF · `\r` → CR · `\uXXXX` (4 ta **katta** hex, BMP, D800–DFFF mumkin emas) ·
  `\UXXXXXXXX` (8 katta hex, ≤ 10FFFF).
- Faqat `keys` da: `\b` = ⌫ (Backspace), `\k` = kursor/fokus o'zgardi (`engine_reset`). Boshqa rejimda — format xatosi.
- Boshqa har qanday `\x` — format xatosi. `want` aynan `?` — to'ldirish belgisi; natija haqiqatan `?` bo'lsa → `?`.
- **Kanonik shakl** (generator shunday yozadi): har doim `\uXXXX` bilan — C0/C1 boshqaruv (TAB/LF/CR — qisqa escape),
  U+00A0, U+00AD, U+00B4 ´, U+02B9–U+02BD (ʹ ʺ ʻ ʼ ʽ), U+0300–U+036F, U+2000–U+200F, U+2018 ‘, U+2019 ’, U+201B ‛,
  U+2028–U+202F, U+2032 ′, U+2060–U+2064, U+3000, U+FEFF; maydon boshidagi/oxiridagi oddiy bo'sh joy → ` `.
  ASCII `'` va `` ` `` — oddiy. Qolgan belgilar (ş ö, kirill, «», emoji) — oddiy UTF-8. Sabab: apostrof turlari ko'zda
  aralashmasin.
- (`mode`, `opt`, ochilgan `in`) takrorlanmaydi.
- Shaxsiy ma'lumot yo'q. Email/URL — RFC 2606 domenlari (`example.com`, `example.org`), davlat saytlari (`gov.uz`) yoki
  umumiy so'zdan tuzilgan namunaviy domenlar (`www.shahar.uz`, `shop.uz`, `www.shop.uz` — `sh` juftligi testning mohiyati;
  bu domenlarga hech qachon murojaat qilinmaydi, ular faqat matn). Haqiqiy shaxs, manzil, telefon (faqat `+998 00 000 00 00`
  kabi soxta), login yo'q; ismlar umumiy (Shahzod, Is'hoq).

## Android testi uchun (VectorsTest)
`live` → `Engine.convertText(in).equals(want)`; `text`/`cyr` → `Transliterator.convert(in, "tutuq".equals(opt)).equals(want)`;
`keys` → o'tkaziladi. Test yiqilsa — faylni ham, `Engine`/`Transliterator` ni ham "moslab" o'zgartirmang: farqni
foydalanuvchiga ayting (W-010, D-011).
