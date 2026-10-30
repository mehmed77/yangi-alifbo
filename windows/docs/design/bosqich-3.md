# Dizayn: 3-bosqich — hujjat konvertori (.txt / .docx / .xlsx)
2026-10-30 · Hajm: **katta** (yangi exe, ZIP/inflate/XML o'z kodimiz, fayl yozish — QAT'IY 2/4 istisnosi, darvoza profili, installer) ·
Bog'liq: [[STATE]] · [[DECISIONS]] (W-014, W-015, W-018, W-019, W-021, **W-023…W-029 — TAKLIF**) · [[ROADMAP-WINDOWS]] ("## 3") ·
[[research/bosqich-3]] · [[journal/2026-10-30-bosqich-3]] · [[design/bosqich-1]] · [[design/bosqich-2]]

> Kod o'qildi (2026-10-30, faqat o'qish): `src/engine.c` (1–31, 120–285), `src/engine.h` (1–77), `src/seltext.h` (13–93), `build.sh` (1–38),
> `tools/check_exe.sh` (1–146), `installer/setup.nsi` (1–132), `res/app.rc`, `res/app.manifest`, `src/main.c` (53–54, 98–128 grep),
> `site/privacy/index.md` (grep: 8, 17, 53–66). Research'dagi har **TEKSHIRILMAGAN** band quyida test, o'lchov yoki fail-closed yo'l bilan
> yopiladi (§ "TEKSHIRILMAGAN → yopilishi"). `[n]` — research manbalari.
> ROADMAP "## 3" dagi "(QAT'IY 3)" — eski raqam; hozir ustidan yozmaslik **QAT'IY 4** (`windows/CLAUDE.md:17`).

## Maqsad
Foydalanuvchi butun hujjatni (13 sahifalik Word fayli ham — Ctrl+Shift+Y chegarasi `SEL_WRITE_MAX` 8192, `seltext.h:14`) bitta harakat bilan
yangi alifboga o'giradi: faylni "Yangi alifbo — hujjat öğiriş" oynasiga tashlaydi yoki Explorer'da "Yuborish → Yangi alifboga öğiriş"
ni tanlaydi. Natija — yonida `<nom>_yangi.<kengaytma>`, asl fayl tegilmaydi, format (qalin, jadval, sarlavha, izoh) saqlanadi, matn
Android "Aa" bilan harfma-harf bir xil (`engine_text16`, W-015). Internet yo'q, log yo'q; hisobotda faqat sonlar.

## Joriy holat (kod bo'yicha)
- Yadro: `engine_text16(src, n, dst, cap, flags)` (`engine.h:58`, `engine.c:254-285`) — butun matn, sof, qayta kiriluvchan; kontekst faqat
  qo'shni birliklar: `tr_cyrillic` prev/next (`engine.c:220`), `combine(c, src[i+1])` (`engine.c:279`), `tr_between_letters` — chiqishning
  oxirgi birligi (`engine.c:251`), texnik bo'lak (URL/email: `@`, `://`, boshida `www.` — `engine.c:236-246`) faqat **bo'shliq bilan
  ajratilgan bo'lak** boshida tekshiriladi (`engine.c:261-268`, bo'shliq = `P_SPACE` = JDK `isWhitespace`). URL/email qoidasi **allaqachon bor** —
  konvertorga alohida aniqlagich kerak emas.
- UTF-8 kodek: `engine_utf8_to16/engine_utf16_to8` STRICT rejimi bilan (`engine.h:65-66`) — .txt va XML matn tugunlari shu orqali.
- `sel_plan` (`seltext.h:36`) — qattiq belgilar run'i ichida "birinchi..oxirgi o'zgargan token" segmenti, `SEL_READ_MAX` 65 536, `SEL_SEG_MAX`
  256 va tinish chegaralarini kesish SendInput uchun mo'ljallangan → hujjatda **qayta ishlatilmaydi** (§ Muqobillar, M-2).
- Darvoza: `ALLOW_DLLS` bitta ro'yxat (`check_exe.sh:16`), `ALLOW_STRINGS` faqat manifest sxemalari (`check_exe.sh:19-20`), manba grep
  `--src` papkasi bo'yicha **rekursiv** (`check_exe.sh:100`) — `src/` ga qo'shilgan har yangi fayl asosiy qoidalar bilan ham tekshiriladi;
  `CoCreateInstance` faqat `MY_CLSID_CUIAutomation` qatorida (`check_exe.sh:101`); `CreateProcess|ShellExecute` taqiqlangan (`check_exe.sh:22`).
- `build.sh`: bitta exe link qatori `-lole32 -loleaut32 -luuid` (`build.sh:28-31`), `drop()` faqat asosiy exe va setup'ni o'chiradi (`build.sh:9`).
- Installer: bitta exe, Start menyu yorlig'i, ixtiyoriy ish stoli yorlig'i (`setup.nsi:78-111`), `CONSENT_VERSION 2` (`setup.nsi:19`).
- Asosiy exe 168 448 / 170 000 B (STATE) — konvertor unga sig'maydi.
- Siyosat 1.1 (repoda, nashr qilinmagan): "Diskka faqat bitta sozlamalar fayli yoziladi" (`site/privacy/index.md:53`) — konvertordan keyin
  yolg'on bo'ladi (§ Rozilik va siyosat).

## Fayllar va interfeyslar

Hammasi C99, izohlar o'zbekcha, UI matnlari yangi alifboda (QAT'IY 9). Sof qism — `windows.h` siz, Linux gcc'da (Docker) test qilinadi;
Win32 qismi bitta yupqa fayl `src/convert.c`. Yangi fayllar `src/` da (tekis — mavjud uslub; darvoza ularni ham skanerlaydi).

### 1. `src/inflate.h/.c` — RFC 1951 inflate (o'z kodimiz, W-023)
```c
#include <stddef.h>
#include <stdint.h>
enum { INF_OK = 0, INF_EDATA = -1 /* buzuq oqim */, INF_EOUT = -2 /* chiqish cap dan oshadi */, INF_EIN = -3 /* kirish tugadi */ };
/* Raw deflate (zlib/gzip sarlavhasiz). out ga ko'pi bilan cap bayt; *outlen — yozilgan, *inused — ishlatilgan kirish.
 * Har qadamda: kirish chegarasi, chiqish chegarasi, masofa ≤ yozilgan, uzunlik/masofa kodlari 286/287/30/31 rad,
 * kod uzunliklari jadvali ortiqcha to'la (over-subscribed) — rad, to'liq emas — faqat bitta kodli masofa jadvali (puff qoidasi),
 * stored blok LEN == ~NLEN. Global holat yo'q, malloc yo'q (stek ≈ 2 KB). */
int inf_raw(const uint8_t *in, size_t inlen, uint8_t *out, size_t cap, size_t *outlen, size_t *inused);
uint32_t zc_crc32(uint32_t crc, const uint8_t *p, size_t n);   /* IEEE 802.3, jadval statik (1 KB) */
```
**Tugashi kafolati:** har blok/simvol kamida 1 bit kirish iste'mol qiladi yoki ≥ 1 bayt chiqaradi; bo'sh stored blok ≥ 5 bayt kirish →
sikl soni ≤ 8·inlen + cap (CVE-2018-12913 turidagi cheksiz sikl yo'q [7]). Ma'lumotnoma — puff.c [43] (ko'chirilmaydi, o'zimiz yozamiz →
LICENSE kerak emas; ko'chirilsa — `third_party/` + zlib litsenziyasi, W-023 qoidasi).

### 2. `src/zipio.h/.c` — ZIP o'qish va "nusxa + stored" yozish (W-023)
```c
#define ZC_FILE_MAX     (100u << 20)   /* kirish .docx/.xlsx ≤ 100 MiB */
#define ZC_ENTRIES_MAX  10000u         /* markaziy katalog yozuvlari */
#define ZC_PART_MAX     (64u << 20)    /* yechiladigan bitta qism */
#define ZC_TOTAL_MAX    (256u << 20)   /* bitta faylda yechilgan jami (byudjet) */
#define ZC_NAME_MAX     1024u
enum { ZC_OK = 0, ZC_ENOTZIP = -1, ZC_ECFB = -2 /* OLE: .doc/.xls yoki parolli Office [17][18] */, ZC_ECORRUPT = -3,
       ZC_EENCRYPTED = -4, ZC_EMETHOD = -5, ZC_EDUP = -6, ZC_ETOOBIG = -7, ZC_EMULTIDISK = -8, ZC_ECRC = -9, ZC_ENOMEM = -10 };
typedef struct {
    const uint8_t *name; uint16_t name_len;
    uint16_t flags, method, mtime, mdate, made_by, int_attr;
    uint32_t crc, ext_attr;
    uint64_t csize, usize, lho, data_off;      /* data_off — local header + nom + extra dan keyin */
} ZcEntry;
typedef struct { const uint8_t *buf; size_t len; ZcEntry *e; size_t n; size_t budget; } ZcArchive;
int  zc_open(const uint8_t *buf, size_t len, ZcArchive *a);                 /* faqat tekshiradi va katalogni o'qiydi */
int  zc_find(const ZcArchive *a, const char *name, size_t len);             /* ASCII registrga befarq (OPC); yo'q → -1 */
int  zc_extract(ZcArchive *a, size_t i, uint8_t **out, size_t *outlen);     /* usize == declared, CRC tekshiriladi, budget kamayadi */
typedef struct { const uint8_t *data; size_t len; } ZcReplace;              /* data == NULL — yozuv o'zgarmagan */
int  zc_write(const ZcArchive *a, const ZcReplace *rep, uint8_t **out, size_t *outlen);
void zc_close(ZcArchive *a);
```
**O'qish qoidalari (hammasi fail-closed, xato → fayl o'tkaziladi, sabab hisobotda):**
| # | Qoida | Kod |
|---|---|---|
| Z1 | Birinchi 8 bayt `D0 CF 11 E0 A1 B1 1A E1` → OLE (`.doc/.xls`/parolli) [18] | `ECFB` |
| Z2 | EOCD oxirgi 65 557 bayt ichida (izoh ≤ 65 535); bir nechta EOCD imzosi bo'lsa — eng oxirgisi va u fayl oxirigacha aynan yetishi shart | `ENOTZIP/ECORRUPT` |
| Z3 | Disk raqamlari ≠ 0 yoki "bu disk/jami" yozuvlari teng emas | `EMULTIDISK` |
| Z4 | ZIP64: EOCD qiymati `0xFFFF`/`0xFFFFFFFF` bo'lsa ZIP64 locator/EOCD o'qiladi; markaziy katalogdagi ZIP64 extra (0x0001) — tushuniladi [8][16]; har 64-bit qiymat chegara bilan tekshiriladi (`ofset + o'lcham ≤ fayl o'lchami`, `__builtin_add_overflow` uslubida qo'lda) | `ECORRUPT/ETOOBIG` |
| Z5 | Yozuvlar soni ≤ `ZC_ENTRIES_MAX`, katalog `[cd_off, cd_off+cd_size)` faylga sig'adi, katalogdan oldin "prepended data" yo'q (birinchi local header ofseti 0) | `ETOOBIG/ECORRUPT` |
| Z6 | Bit 0 yoki bit 6 (shifrlash) | `EENCRYPTED` |
| Z7 | Usul ∉ {0, 8} — **istalgan** yozuvda (OPC faqat 0/8 [15][16]) | `EMETHOD` |
| Z8 | Nom: 1…`ZC_NAME_MAX` bayt, NUL yo'q; ASCII-registrga befarq takror → rad (Word dublikatni buzilgan deydi [44]) | `EDUP/ECORRUPT` |
| Z9 | Local header: imzo, nom uzunligi va baytlari markaziy katalogdagiga **aynan teng**; ma'lumot oralig'i `[lho, data_off + csize)` boshqa yozuv oralig'i va markaziy katalog bilan **ustma-ust tushmaydi** (Fifield overlap bomb [19]) | `ECORRUPT` |
| Z10 | Bit 3 (data descriptor): o'lcham/CRC markaziy katalogdan olinadi [8]; local header'dagi 0 lar xato emas | — |
| Z11 | Yechish faqat kerakli XML qismlar uchun: `usize ≤ ZC_PART_MAX`, `budget -= usize` manfiy bo'lsa — rad (yechishdan **oldin**); inflate `cap = usize` → oshsa `INF_EOUT`; chiqish `!= usize` → rad; CRC ≠ → rad | `ETOOBIG/ECORRUPT/ECRC` |
| Z12 | Kirish fayli > `ZC_FILE_MAX` — o'qishdan oldin `GetFileSizeEx` bilan | `ETOOBIG` |

**Siqish nisbati chegarasi qo'yilmaydi:** bitta deflate oqimining nazariy maksimumi ≈ 1032:1, haqiqiy bomba kuchi ustma-ust yozuvlar
va ichma-ich arxivlardan keladi [19] — ular Z9 (overlap) va "ichki arxiv ochilmaydi" bilan yopiladi; himoyani absolyut chegaralar
(Z11) beradi. Research taklif qilgan 100:1 rad (§ Muqobillar): katta takroriy xlsx varaqlari qonuniy ravishda 100:1 dan oshishi mumkin.

**Yozish (`zc_write`) — normallashtirilgan nusxa:**
- Yozuvlar **asl tartibda**, nomlar va DOS vaqti aynan (o'zgargan qismga ham hozirgi vaqt qo'yilmaydi — konvertatsiya vaqti metadata'ga tushmaydi).
- O'zgarmagan yozuv: **siqilgan baytlar, usul, CRC, o'lchamlar aynan** ko'chiriladi (qayta siqilmaydi, rasm/shrift yechilmaydi ham).
- O'zgargan XML qism: usul 0 (stored), yangi CRC32.
- Har local header va markaziy yozuv qayta yoziladi: "version needed" 20 (stored uchun 10), bayroqlar — faqat bit 11 (UTF-8 nom)
  saqlanadi, **bit 3 o'chiriladi** (qiymatlar local header'da), extra maydonlar va yozuv izohlari tashlanadi, ZIP64 yozilmaydi
  (`ZC_FILE_MAX` va `ZC_TOTAL_MAX` bilan natija < 4 GiB), arxiv izohi tashlanadi; `ext_attr`, `made_by`, `int_attr` ko'chiriladi.
- Natija o'z `zc_open` dan o'tishi va barcha o'zgargan yozuvlar CRC'si qayta tekshirilishi shart (yozishdan oldin, xotirada).

### 3. `src/xmlscan.h/.c` — oqimli XML skaner (DOM'siz)
```c
enum { XT_TEXT = 1, XT_START, XT_END, XT_EMPTY, XT_COMMENT, XT_PI, XT_CDATA, XT_DECL, XT_EOF };
enum { XS_OK = 0, XS_ESYNTAX = -1, XS_EDTD = -2, XS_EENTITY = -3, XS_EENC = -4 /* UTF-16/boshqa kodirovka */,
       XS_EDEPTH = -5, XS_ELIMIT = -6, XS_ECDATA = -7 };
#define XS_DEPTH_MAX  256u
#define XS_TAG_MAX    (64u << 10)     /* bitta teg (atributlari bilan) */
#define XS_NS_MAX     512u            /* bir vaqtdagi xmlns bog'lanishlari */
typedef struct { int type; size_t off, len;            /* butun token baytlari [off, off+len) */
                 size_t name_off, name_len;             /* prefiks:local */
                 int ns; } XmlTok;                      /* XS_NS_W / XS_NS_S / XS_NS_OTHER (URI bo'yicha) */
typedef struct XmlScan XmlScan;                         /* ichki stek: chuqurlik, xmlns bog'lanishlari */
int  xs_init(XmlScan **s, const uint8_t *p, size_t n);  /* BOM EF BB BF qabul; FE FF/FF FE → XS_EENC; <?xml encoding≠UTF-8 → XS_EENC */
int  xs_next(XmlScan *s, XmlTok *t);
int  xs_local_is(const XmlScan *s, const XmlTok *t, const char *local);
int  xs_attr(const XmlScan *s, const XmlTok *t, const char *qname, size_t *voff, size_t *vlen);
/* Matn: 5 ta oldindan belgilangan entity + &#N; / &#xH; (faqat XML Char) → UTF-16 (engine_utf8_to16 STRICT); boshqa entity → XS_EENTITY */
int  xs_text_decode(const uint8_t *p, size_t n, u16char *dst, size_t cap, size_t *need);
/* UTF-16 → UTF-8 + escape: & → &amp;  < → &lt;  > → &gt;  (]]> himoyasi); qaytaradi kerakli uzunlik */
size_t xs_text_encode(const u16char *s, size_t n, uint8_t *dst, size_t cap);
void xs_free(XmlScan *s);
```
- **Nomlar fazosi URI bo'yicha** (prefiks emas): faqat ikkita URI satri — Transitional WordprocessingML va SpreadsheetML main
  (`http://schemas.openxmlformats.org/wordprocessingml/2006/main`, `…/spreadsheetml/2006/main`). Strict URI yozilmaydi: qism ildizi
  boshqa URI'da bo'lsa → `DC_R_STRICT` ("Strict OOXML qo'llanmaydi"). Bu ikki satr exe ichida `http://` bilan turadi → darvoza
  profili ularni aynan ruxsat etadi (W-024); `mc:` URI kerak emas (Choice/Fallback oddiy konteyner sifatida yuriladi).
- `<!DOCTYPE` istalgan joyda → `XS_EDTD` (OPC DTD taqiqi [29]); tashqi entity hech qachon yuklanmaydi.
- CDATA: matn konteksti (o'giriladigan `w:t`/`t`) ichida → `XS_ECDATA` (fayl rad); boshqa joyda — baytlar aynan.
- Izoh, PI, atributlar, bo'shliqlar — hech qachon dekodlanmaydi, aynan ko'chiriladi.

### 4. `src/ooxml.h/.c` — .docx/.xlsx qism qayta yozuvchi + paragraf xaritasi (W-025)
```c
#include "engine.h"
enum { OX_DOCX_STORY = 1 /* document/header/footer/footnotes/endnotes/comments */,
       OX_XLSX_SST, OX_XLSX_SHEET /* faqat c[t=inlineStr]/is */, OX_XLSX_COMMENTS };
typedef struct { uint32_t words_changed, chunks_skipped, nodes_changed, paragraphs; } OxStats;
typedef struct { size_t off, len; size_t rep_off, rep_len; } OxEdit;   /* asl [off, off+len) → rep buferidagi bo'lak */

/* Bo'lak (paragraf ichidagi bitta matn tuguni yoki joy egallovchi). node == -1 — joy egallovchi (tab/br/obyekt), u hech qachon yozilmaydi */
typedef struct { const u16char *s; size_t n; int node; } OxPiece;
/* Paragraf xaritasi (sof, eng muhim funksiya): har node uchun yangi matn. Kafolat (M7):
 *   concat(yangi bo'laklar) == engine_text16(concat(eski bo'laklar), eflags), o'tkazilgan bo'laklar (chunks_skipped) bundan mustasno — ular aynan eski */
int ox_redistribute(const OxPiece *in, size_t k, unsigned eflags, u16char **out, size_t *out_n, OxStats *st);

/* Bitta XML qism: tahrirlar ro'yxati (o'sish tartibida) + natija; o'zgarish yo'q → *outlen = 0, edits 0 */
int ox_convert_part(int kind, const uint8_t *xml, size_t n, unsigned eflags,
                    uint8_t **out, size_t *outlen, OxEdit **edits, size_t *nedits, OxStats *st);
```
**Matn xaritasi algoritmi (engine.c ga tegmasdan — W-025):**

*Lemma L1 (bo'shliqda mahalliylik).* `w` — bitta birlik, `engine_uni_props(w) & 8` (JDK `isWhitespace`). Har qanday `A`, `B` uchun
`engine_text16(A·w·B) = engine_text16(A) · w · engine_text16(B)`. Dalil (`engine.c` bo'yicha):
1. Texnik bo'lak (URL/email) chegarasi aynan bo'shliq (`engine.c:261-263`) — `A` va `B` ichidagi bo'laklar o'zgarmaydi.
2. `w` o'zi o'zgarmaydi: kirill emas (`uni_lower_t(w)` nishon to'plamda emas, `engine.c:270-271`), `combine` birinchi harfi s/c/o/g bo'lishi
   kerak (`engine.c:16-31`), `is_apostrophe(w)` = 0 (`engine.c:3-11` — oltita belgi, hech biri bo'shliq emas).
3. `w` hech qachon juftning ikkinchi a'zosi emas: `combine` ikkinchisi h/H yoki apostrof (`engine.c:21,26`), `сҳ` — ikkalasi harf (`engine.c:222`).
4. Chegaradagi qo'shni qiymatlari: `A` oxirida `next = w` ↔ alohida `next = 0`; `B` boshida `prev = w` ↔ `prev = 0`. Ishlatilish joylari:
   `P_UPPER/P_LOWER` biti (`engine.c:230`) — bo'shliqda ham, 0 da ham yo'q; `tr_word_start` (`engine.c:185`) — ikkalasida 1; `tr_is_vowel` —
   ikkalasida 0 (`engine.c:183`); `lp == ъ/ь/'` (`engine.c:204`) — ikkalasida yo'q; `tr_between_letters` (`engine.c:251`) — `o->last = w`
   harf emas ↔ `have = 0`: ikkalasida 0.
∎ Natija: matn bo'shliqlar bo'yicha "bo'laklar"ga (chunk) bo'linadi va har bo'lak mustaqil o'giriladi. Lemma kodda **test bilan**
qotiriladi (M6) — engine (Android `Transliterator`) kelajakda o'zgarsa, test yiqiladi va xarita qayta ko'riladi (D-011 xavfi aniqlanadi).

*Paragraf xaritasi (`ox_redistribute`):*
1. Paragraf matni = ko'rinadigan matn tugunlari (§5 jadvali) + joy egallovchilar ketma-ketligi; bo'shliqlar bo'yicha bo'laklar.
2. Bo'lak bitta tugun ichida → o'sha tugunda `engine_text16` natijasi bilan almashtiriladi (eng ko'p holat).
3. Bo'lak bir nechta tugunga yoyilgan (`<w:t>Tosh</w:t>` | `<w:t>kent</w:t>`, `s|h`, `Ю|НУС`) → **tekshirilgan ochko'z bo'lish**: qoldiq `r`
   va keyingi tugun chegarasi `k` uchun `engine(r[:k]) · engine(r[k:]) == engine(r)` bo'lsa — chegara saqlanadi (har tugun o'z
   formatida o'z qismini oladi); aks holda qism keyingisi bilan guruhga qo'shiladi va guruh natijasi **guruhdagi birinchi tugun**ga
   yoziladi, qolganlaridan so'z qismi olib tashlanadi (run elementi qoladi, `w:t` bo'sh bo'lishi mumkin) — Eric White qoidasi
   "birinchi belgining formati" [25]. Kompozitsiya to'g'ri: har qabul qilingan chegara yuqoridagi tenglik bilan, demak butun bo'lak natijasi aynan `engine(bo'lak)`.
4. Joy egallovchi (`node = -1`) guruhga tushib qolsa (unga matn yozib bo'lmaydi) → **butun bo'lak o'zgarishsiz** qoladi, `chunks_skipped++`
   (hisobotda "N ta söz öğirilmadi: içida obyekt bor"). Fail-closed: matn hech qachon noto'g'ri joyga ko'chmaydi.
5. Tugunning yangi matni eskisiga teng bo'lsa — tahrir yo'q, **asl baytlar aynan** qoladi (entity shakllari ham).
6. Yangi matn bo'shliq bilan boshlansa/tugasa va `xml:space="preserve"` yo'q bo'lsa — start-tegga ` xml:space="preserve"` qo'shiladi
   (bu yagona atribut o'zgarishi; 3-qadamdagi olib tashlashdan keyin kerak bo'ladi).
7. Qism uch o'tishda: (a) skaner → tugunlar ro'yxati (bayt oralig'i, paragraf raqami, start-teg oxiri), paragraf stek bilan (ichma-ich
   `w:txbxContent` paragrafi — alohida paragraf, tashqi paragrafda u joy egallovchi); (b) har paragraf `ox_redistribute`; (c) tahrirlar
   ro'yxati o'sish tartibida qo'llanadi — tahrirdan tashqaridagi baytlar aynan nusxa (M8 shu bilan tekshiriladi).

*Joy egallovchilar (paragraf matniga qo'shiladi, yozilmaydi):* `w:tab`, `w:ptab` → `\t`; `w:br`, `w:cr` → `\n` (ikkalasi bo'shliq — bo'lak
chegarasi); `w:noBreakHyphen` → U+2011; `w:softHyphen` → U+00AD; `w:sym`, `w:drawing`, `w:pict`, `w:object`, `w:footnoteReference`,
`w:endnoteReference`, `w:commentReference`, `w:footnoteRef`, `w:endnoteRef`, `w:separator`, `w:continuationSeparator` → U+FFFC.
Qolgan elementlar (`w:fldChar`, `w:bookmarkStart`, `w:proofErr`, `w:rPr` …) — shaffof (birlik qo'shmaydi). Bu U+FFFC/U+00AD/U+2011
birliklari harf ham, bo'shliq ham emas — engine ular atrofida "matnni nusxa qilib Android'ga qo'yilgan" holdagidek ishlaydi.

### 5. Nima o'giriladi / o'girilmaydi
**.docx qismlari** — `[Content_Types].xml` dagi `Override` (`PartName` → zip nomi: boshidagi `/` olinadi, ASCII-registrga befarq; `%`
bo'lsa va aynan topilmasa → qism topilmadi, fayl rad) [20]:
| ContentType (`application/vnd.openxmlformats-officedocument.wordprocessingml.` + …) | Qaror |
|---|---|
| `document.main+xml` (bitta, majburiy; yo'q → `DC_R_STRUCT`) | o'giriladi |
| `header+xml`, `footer+xml`, `footnotes+xml`, `endnotes+xml`, `comments+xml` | o'giriladi |
| `document.glossary+xml` | o'tkaziladi (shablon matni), hisobotda sanalmaydi |
| `template.main+xml` (.dotx), `document.macroEnabled.main+xml` (.docm) | fayl rad (`DC_R_KIND`) — kengaytma ham .docx emas |
| `commentsExtended/Ids/Extensible`, `people`, `settings`, `styles`, `numbering`, `fontTable`, `theme`, `webSettings`, `docProps/*` (core, app) | **tegilmaydi** — siqilgan baytlari aynan (muallif, sana, `lastModifiedBy` o'zgarmaydi) |
| `drawingml.chart+xml`, `drawingml.diagramData+xml` (SmartArt), `embeddings/*`, `altChunk` | tegilmaydi; mavjud bo'lsa hisobotda "o'tkazildi: diagramma/obyekt matni" soni |

**.docx elementlari** (W URI bo'yicha):
| Element | Qaror | Manba |
|---|---|---|
| `w:t` (shu jumladan `w:hyperlink`, `w:fldSimple` natijasi, `w:sdtContent`, `w:smartTag`, `w:customXml`, `w:ins`, `w:txbxContent`, `mc:Choice` **va** `mc:Fallback` ichida) | o'giriladi | [20][22][23][25][26] |
| `w:delText`; `w:t` ning ajdodi `w:del` yoki `w:moveFrom` bo'lsa | tegilmaydi (o'chirilgan tahrir) | [21][25] |
| `w:instrText`; `w:fldChar begin…separate` oralig'idagi istalgan `w:t` (ichma-ich maydonlar — hisoblagich) | tegilmaydi | [22] |
| `w:fldSimple@w:instr`, `w:hyperlink@r:id`/`@w:anchor`, barcha atributlar, rels | tegilmaydi | [22][23] |
| `w:sym` | tegilmaydi (joy egallovchi) | — |
| `w:rPr/w:lang@w:val` (`uz-Cyrl-UZ`) | **tegilmaydi** (W-025; Q32 natijasiga ko'ra 3b'da `uz-Cyrl-*` → `uz-Latn-UZ` faqat run darajasida — alohida qaror) | [24] |
| `numbering.xml` `w:lvlText` | tegilmaydi | — |
| URL/email/`www.` (ko'rinadigan matnda ham) | engine o'zi tegmaydi (`engine.c:236-246`); bo'lak tugunlararo yig'ilgani uchun `https://` | `site.uz` run'larga bo'lingan bo'lsa ham to'g'ri | — |

**.xlsx** (3b, W-029): `sharedStrings+xml` → `sst/si/t`, `si/r/t` (paragraf = `si`), `si/rPh` tegilmaydi; `worksheet+xml` → faqat
`c[@t="inlineStr"]/is/t` va `is/r/t` (varaqda `is` bo'lmasa — qism yechilgandan keyin tahrir 0 → siqilgan baytlari aynan); `comments+xml`
→ `comment/text/t`, `text/r/t`. **Tegilmaydi:** `c@t="str"` va `f` (formula), `v`, `t="n|b|e|d"`, `workbook.xml` (`sheet@name`, `definedName`),
`headerFooter` (`&"shrift"` kodlari), `drawings/*`, `charts/*`; `threadedcomments+xml` (`application/vnd.ms-excel.threadedcomments+xml`)
→ hisobotda "zanjirli izohlar öğirilmadi". `sst@count/@uniqueCount` o'zgarmaydi (si soni o'zgarmaydi; dublikat `si` — Q30).
`.xlsm/.xltx` — rad.

### 6. `src/textfile.h/.c` — .txt kodirovkasi (W-026)
```c
enum { TF_UTF8 = 1, TF_UTF8_BOM, TF_UTF16LE_BOM, TF_UTF16BE_BOM, TF_UTF16LE, TF_UTF16BE, TF_CP1251 };
enum { TF_EUNKNOWN = -1 /* aniqlanmadi */, TF_EUTF32 = -2, TF_EMIXED = -3 /* buzuq UTF-8 + yaroqli ketma-ketliklar */, TF_ECP1251_98 = -4 };
#define TF_FILE_MAX (64u << 20)
int tf_detect(const uint8_t *p, size_t n);                                   /* kodirovka yoki TF_E* */
int tf_decode(const uint8_t *p, size_t n, int enc, u16char **out, size_t *outn);
int tf_convert(const uint8_t *p, size_t n, unsigned eflags, uint8_t **out, size_t *outn, int *enc, uint32_t *words_changed);
extern const uint16_t tf_cp1251[128];                                        /* 0x80..0xFF → Unicode, 0x98 = 0xFFFF [33] */
```
**Aniqlash tartibi (fail-closed):**
1. BOM: `FF FE 00 00` → `TF_EUTF32` (UTF-16LE dan **oldin**); `EF BB BF` → UTF-8 (STRICT — xato → `TF_EMIXED`); `FF FE` → UTF-16LE; `FE FF` → UTF-16BE.
2. BOMsiz, "boshqaruv baytlari" (0x00–0x08, 0x0B, 0x0E–0x1F) **yo'q**: `engine_utf8_to16(STRICT)` muvaffaqiyatli → UTF-8;
   aks holda yumshoq skanerda yaroqli ko'p baytli UTF-8 ketma-ketliklar soni V: `V == 0` → CP1251 (0x98 bo'lsa → `TF_ECP1251_98`);
   `V > 0` → `TF_EMIXED` (yarim buzilgan UTF-8 ni CP1251 deb o'qib "krakozyabra" chiqarmaslik uchun).
3. BOMsiz, boshqaruv baytlari **bor**: n juft bo'lishi shart; nol baytlar juft (`z_even`) va toq (`z_odd`) o'rinlarda sanaladi:
   `z_odd > z_even` → LE, `z_even > z_odd` → BE, teng → `TF_EUNKNOWN`; tanlangan tartibda to'liq dekod yolg'iz surrogat, U+FFFE/FFFF va
   TAB/LF/CR/FF dan boshqa C0 siz bo'lishi shart, aks holda `TF_EUNKNOWN`. (Kirill UTF-16LE'da yuqori bayt 0x04 — "boshqaruv bayti";
   bo'shliq/qator oxiri `20 00`/`0A 00` tartibni beradi. `IsTextUnicode` [31] ishlatilmaydi — Linux'da test qilib bo'lmaydi.)
**O'girish:** dekod → bo'shliq chegarasida ≤ 64 Ki birlik bloklar bilan `engine_text16` (L1 tufayli natija butun fayl bilan bir xil; bo'shliqsiz
blok bo'lsa — blok keyingi bo'shliqqacha cho'ziladi) → UTF-8. CR/LF/CRLF — birliklar aynan (engine boshqaruv belgilariga tegmaydi, M9).
**Natija kodirovkasi — UTF-8; BOM:** kirish UTF-8 BOMsiz → BOMsiz (o'zgarmagan baytlar aynan, minimal farq); kirish UTF-8+BOM, UTF-16 yoki
CP1251 → **UTF-8 + BOM** (ANSI'ni kutadigan eski vositalar — Notepad'ning eski versiyasi, Excel CSV — UTF-8'ni faqat BOM bilan taniydi).
**CP1251 eslatmasi:** CP1251'da `Қ қ Ғ ғ Ҳ ҳ` yo'q [33] — hisobotda har CP1251 fayl uchun: `CP1251 deb öqildi (Қ Ғ Ҳ harflari bu kodirovkada yöq)`.
KOI8-R/CP866 aniqlanmaydi (CP1251 deb o'qiladi — "krakozyabra" chiqsa foydalanuvchi eslatmadan biladi; Q-qator).

### 7. `src/docconv.h/.c` — jarayon, nomlash, hisobot, xabarlar (sof)
```c
enum { DC_TXT = 1, DC_DOCX, DC_XLSX };
enum { DC_OK = 0, DC_NOCHANGE = 1, DC_E = -1 /* sabab — DcReport.reason */ };
enum { DC_R_NONE = 0, DC_R_KIND /* .doc .xls .rtf .odt .docm .dotx … */, DC_R_CFB /* .doc/.xls yoki parolli */, DC_R_NOTZIP, DC_R_CORRUPT,
       DC_R_ENCRYPTED, DC_R_METHOD, DC_R_DUP, DC_R_TOOBIG, DC_R_CRC, DC_R_STRUCT, DC_R_STRICT, DC_R_DTD, DC_R_XMLENC, DC_R_XML,
       DC_R_TXTENC, DC_R_TXTMIXED, DC_R_UTF32, DC_R_BUSY, DC_R_CLOUD, DC_R_NETWORK, DC_R_REPARSE, DC_R_PATH, DC_R_NAMES,
       DC_R_WRITE, DC_R_NOMEM, DC_R_CANCEL, DC_R__COUNT };
#define DC_SKIP_THREADED 0x1u   /* o'tkazilgan qismlar bitlari (fayl baribir yoziladi) */
#define DC_SKIP_CHART    0x2u
#define DC_SKIP_EMBED    0x4u
typedef struct { int reason; int txt_enc; uint32_t words_changed, chunks_skipped, parts_converted, skip_bits; } DcReport;
int  dc_kind(const u16char *name, size_t n);                  /* kengaytma (registrga befarq): .txt .docx (.xlsx — 3b); boshqasi 0 */
int  dc_convert(int kind, const uint8_t *in, size_t n, unsigned eflags, uint8_t **out, size_t *outn, DcReport *r);
/* "<nom>_yangi.<ext>" (k = 1) yoki "<nom>_yangi (k).<ext>" (2 ≤ k ≤ 99); kerakli uzunlik; nom kengaytmasiz bo'lsa — rad */
size_t dc_out_name(const u16char *path, size_t n, unsigned k, u16char *dst, size_t cap);
int  dc_skip_in_folder(const u16char *name, size_t n);        /* "_yangi." / "_yangi (k)." bilan tugaydigan, "~$…", ".yangi-*.tmp" */
typedef struct { int cli, recursive, tutuq; size_t nfiles; size_t first; } DcArgs;
int  dc_args(int argc, const u16char *const *argv, DcArgs *a); /* --cli --recursive --tutuq --help; noma'lum → -1 */
const char *dc_message(int reason);                            /* UTF-8, yangi alifbo, foydalanuvchi matnisiz */
size_t dc_report_line(const DcReport *r, char *utf8, size_t cap);   /* "1 234 söz özgardi · 2 söz öğirilmadi (obyekt)" — faqat sonlar */
void dc_wipe_free(void *p, size_t bytes);                     /* volatile nollash + free — yangi fayllardagi YAGONA free */
```
O'zgarish yo'q (`words_changed == 0`) → `DC_NOCHANGE`, **natija fayli yaratilmaydi** (xabar: `Özgariş yöq: matn allaqaçon yangi alifboda`).

### 8. `src/convert.c` — Win32 qism (yupqa; faqat KERNEL32/USER32/SHELL32)
| Qism | Tavsif |
|---|---|
| `wWinMain` | `CommandLineToArgvW` → `dc_args`. `--cli` → konsol rejimi (oyna yo'q); argumentlar bor, `--cli` yo'q (SendTo, yorliqqa tashlash) → oyna ochiladi, ro'yxat to'ldiriladi va **avtomatik** boshlanadi; argumentsiz → bo'sh oyna |
| Oyna | `DIALOGEX` resurs (`res/convert.rc`, `FONT 9, "Segoe UI"` — GDI32 importisiz, rozilik oynasi uslubi `app.rc:12-23`): ko'rsatma matni, `LISTBOX` (natijalar), katakchalar "Içki papkalar ham" va "Tutuq belgisi ʼ" (standart öçiq — Android standarti), tugmalar "Öğiriş", "Tözatiş"/"Toxtatiş", "Yopiş"; pastda doimiy qator (§ Matnlar). Holat diskka **yozilmaydi** (settings.ini o'qilmaydi ham) |
| Sudrab tashlash | `DragAcceptFiles(hwnd, TRUE)`, `WM_DROPFILES` → `DragQueryFileW` → ro'yxat → `DragFinish` |
| Konsol | `GetStdHandle(STD_OUTPUT_HANDLE)` yaroqli (qayta yo'naltirilgan) → `WriteFile` UTF-8; aks holda `AttachConsole(ATTACH_PARENT_PROCESS)` → `WriteConsoleW`; ikkalasi ham bo'lmasa — jim. Chiqish kodi: 0 — hammasi OK/özgariş yöq, 1 — kamida bitta fayl o'tkazildi, 2 — argument xatosi. cmd'da `start /wait` kerakligi `--help` da yoziladi [36] |
| Fayl yig'ish | Fayl yoki papka; papka: `FindFirstFileExW` (avval **to'liq ro'yxat**, keyin o'girish — natijalar ro'yxatga tushmaydi); chuqurlik ≤ 32, fayllar ≤ 10 000; `dc_skip_in_folder`, yashirin/tizim fayllari o'tkaziladi; katalog `FILE_ATTRIBUTE_REPARSE_POINT` va teg `IO_REPARSE_TAG_MOUNT_POINT`/`IO_REPARSE_TAG_SYMLINK` (`dwReserved0`) → kirilmaydi (`DC_R_REPARSE`); boshqa teglar (OneDrive papkalari) — kiriladi |
| Fayl filtri (o'qishdan oldin) | `\\server\…` yoki `GetDriveTypeW == DRIVE_REMOTE` → `DC_R_NETWORK`; fayl atributida `FILE_ATTRIBUTE_RECALL_ON_DATA_ACCESS` (0x400000) yoki `FILE_ATTRIBUTE_OFFLINE` → `DC_R_CLOUD` (ochish OneDrive yuklab olishini qo'zg'atmasin); symlink fayl → `DC_R_REPARSE`; yo'l > 259 birlik → `DC_R_PATH`; o'lcham > chegaradan → `DC_R_TOOBIG` |
| O'qish | `CreateFileW(GENERIC_READ, FILE_SHARE_READ \| FILE_SHARE_WRITE \| FILE_SHARE_DELETE, OPEN_EXISTING)` (Word ochiq faylini ham o'qiy oladi; `ERROR_SHARING_VIOLATION` → `DC_R_BUSY`); butun fayl xotiraga; birinchi 8 bayt bo'yicha CFB tekshiruvi kengaytmadan oldin |
| Yozish (QAT'IY 4) | `k = 1…99` uchun `dc_out_name`; tmp = o'sha papkada `.yangi-<pid hex>-<n>.tmp`, `CreateFileW(GENERIC_WRITE, 0, CREATE_NEW, FILE_ATTRIBUTE_HIDDEN \| FILE_ATTRIBUTE_TEMPORARY)` → `WriteFile` → Zone.Identifier (pastda) → `FlushFileBuffers` → `CloseHandle` → `MoveFileExW(tmp, final, MOVEFILE_WRITE_THROUGH)` **`MOVEFILE_REPLACE_EXISTING`siz** [37]; xato 80 (`ERROR_FILE_EXISTS`) yoki 183 (`ERROR_ALREADY_EXISTS`) → keyingi `k`; boshqa xato yoki k > 99 → tmp `DeleteFileW`, `DC_R_WRITE`/`DC_R_NAMES`. Har xato yo'lida tmp o'chiriladi |
| Zone.Identifier | Asl `<fayl>:Zone.Identifier` (≤ 4 KiB) o'qiladi; undan **faqat `ZoneId=<0–4>`** olinadi; natija tmp'ga `<tmp>:Zone.Identifier` = `[ZoneTransfer]\r\nZoneId=N\r\n` (`HostUrl`/`ReferrerUrl` ko'chirilmaydi — manba URL'i yangi faylga tarqalmasin); ADS bor, lekin tahlil qilinmadi → `ZoneId=3` (qattiqroq tomonga); ADS yo'q yoki FAT32 → hech narsa, xato jim [38][39][40] |
| Ishchi oqim | `CreateThread` — fayllar ketma-ket; UI'ga `PostMessageW(WM_APP+1, i, kod)`; "Toxtatiş" — fayllar orasida (`DC_R_CANCEL`). Har fayldan keyin kirish/XML/UTF-16/chiqish buferlari `dc_wipe_free` |
| Ro'yxat qatori | `<fayl nomi> → <natija nomi> · 1 234 söz özgardi` / `<fayl nomi> — öğirilmadi: <dc_message>` — faqat ekranda; fayl nomlari va sonlar; hech qachon matn |

**Qilinmaydi (3a):** `IFileOpenDialog`/`GetOpenFileNameW` (W-024 — sabab §Muqobillar), registr (`Reg*` — 0), `CreateProcess`/`ShellExecute`
("papkani ochish" tugmasi yo'q), log/`OutputDebugString`, bufer, `settings.ini`.

### 9. Resurslar, `build.sh`, darvoza, installer
- `res/convert.rc` (DIALOGEX `IDD_CONV`, ikonka `on.ico`, VERSIONINFO `OriginalFilename "yangialifbo-convert.exe"`, manifest),
  `res/convert.manifest` (`app.manifest` nusxasi, `assemblyIdentity name="YangiAlifbo.Convert"`; ikkita `http://schemas.microsoft.com/SMI/…`
  satri allaqachon ruxsatli), `src/convert_res.h`.
- **`build.sh`** (mavjud qatorlar o'zgarmaydi, asosiy exe link qatori va uning `-l` ro'yxati **aynan**):
  ```sh
  # Hujjat konvertori sof qismi (W-023…W-026): inflate (RFC + zlib differensial), zip, xml, ooxml, txt, docconv
  for t in inflate zip xml ooxml textfile docconv; do
    gcc -Wall -Wextra -O2 -o build/test_$t tests/test_$t.c src/inflate.c src/zipio.c src/xmlscan.c src/ooxml.c \
        src/textfile.c src/docconv.c src/engine.c && ./build/test_$t ../shared/vectors/convert.tsv
  done
  # Differensial va fuzz — FAQAT test binarida -lz va sanitizer; exe'ga kirmaydi (W-028)
  gcc -O1 -g -fsanitize=address,undefined -fno-sanitize-recover=all -o build/fuzz_doc tests/fuzz_doc.c src/inflate.c \
      src/zipio.c src/xmlscan.c src/ooxml.c src/textfile.c src/docconv.c src/engine.c -lz && ./build/fuzz_doc
  gcc -Wall -O2 -o build/yaconv tests/yaconv.c src/inflate.c src/zipio.c src/xmlscan.c src/ooxml.c src/textfile.c \
      src/docconv.c src/engine.c && sh tests/docs/check_samples.sh      # namunalar + unzip -t + bayt taqqoslash
  ./build/bench_doc                                                     # M12
  x86_64-w64-mingw32-windres -c 65001 -I res res/convert.rc -O coff -o build/convert.res
  x86_64-w64-mingw32-gcc -O2 -s -Wall -Wextra -municode -mwindows -static \
      -Wl,--dynamicbase,--nxcompat,--high-entropy-va \
      -o dist/yangialifbo-convert.exe src/convert.c src/docconv.c src/ooxml.c src/xmlscan.c src/zipio.c src/inflate.c \
      src/textfile.c src/engine.c build/convert.res          # -l YO'Q
  sz=$(wc -c < dist/yangialifbo-convert.exe); echo "convert exe hajmi: $sz B"; [ "$sz" -le 180000 ] || drop
  sh tools/check_exe.sh --profile convert --src src dist/yangialifbo-convert.exe || drop
  ```
  `drop()` ga `dist/yangialifbo-convert.exe` qo'shiladi. Docker buyrug'iga (CLAUDE.md "Buyruqlar") apt paketlari `zlib1g-dev unzip`
  (faqat test, W-028).
- **`tools/check_exe.sh --profile convert`** (W-024): `ALLOW_DLLS` = `KERNEL32.dll msvcrt.dll SHELL32.dll USER32.dll` (asosiynikidan
  **kichik**: ole32/OLEAUT32/ADVAPI32 yo'q); `ALLOW_STRINGS` ga **faqat shu profilda** ikkita aniq satr (W va S namespace URI); qolgan barcha
  tekshiruvlar (denylist, delay-import, satr regex, manba grep, ASLR/DEP) — asosiy exe bilan bir xil. Qo'shimcha satr tekshiruvi:
  `Mark Adler|inflate 1\.|deflate 1\.` (zlib statik link bo'lib qolmasin) → yopiladi. `test_net_gate.sh` ga ≥ 3 probe: convert profilida
  ole32 importi, begona `http://` satri, zlib satri → har biri yopiladi.
- **`installer/setup.nsi`:** `SecMain` ga `File "..\dist\yangialifbo-convert.exe"`, Start menyu `"$SMPROGRAMS\Yangi Alifbo — hujjat öğiriş.lnk"`;
  yangi bo'lim `Section "Explorer: Yuborish → Yangi alifboga öğiriş" SecSendTo` (standart yoqiq) →
  `CreateShortCut "$SENDTO\Yangi alifboga öğiriş.lnk" "$INSTDIR\yangialifbo-convert.exe"` (registr yo'q, per-user); Uninstall — ikkala
  `.lnk` va exe; `EstimatedSize` yangilanadi. Darvoza `--nsi` qoidalari o'zgarmaydi. Explorer kontekst menyusi (HKCU `shell`) — **keyinga** (W-024).
- **Tray menyusi:** 3a'da **qo'shilmaydi** — `main.c` ga `CreateProcessW` kerak (darvoza taqiqi, `check_exe.sh:22`) va asosiy exe zaxirasi
  ~1.5 KB. Foydalanuvchi so'rasa — alohida W-qaror (savol 6).

### 10. Matnlar (yangi alifbo; `dc_message`, UTF-8)
| Kod | Matn |
|---|---|
| R_KIND | `Bu fayl turi qöllanmaydi. .docx, .txt (keyinroq .xlsx) fayllarni öğiradi; .doc ni Word'da .docx qilib saqlang.` |
| R_CFB | `Eski .doc/.xls yoki parolli fayl. Parolni olib taşlab, .docx/.xlsx qilib saqlang.` |
| R_NOTZIP / R_CORRUPT / R_CRC / R_DUP / R_METHOD | `Fayl buzilgan yoki tanilmadi — öğirilmadi.` |
| R_ENCRYPTED | `Parolli arxiv — öğirilmadi.` |
| R_TOOBIG | `Fayl juda katta (100 MB dan köp yoki içi juda katta).` |
| R_STRUCT / R_XML / R_DTD / R_XMLENC | `Hujjat tuzilmasi tanilmadi — öğirilmadi.` |
| R_STRICT | `"Strict Open XML" formati qöllanmaydi. Word'da oddiy .docx qilib saqlang.` |
| R_TXTENC / R_TXTMIXED / R_UTF32 | `Matn kodirovkasi aniqlanmadi — öğirilmadi. Faylni UTF-8 qilib saqlang.` |
| R_BUSY | `Fayl boşqa dasturda band.` |
| R_CLOUD | `Fayl faqat bulutda (OneDrive). Avval kompyuterga yuklab oling.` |
| R_NETWORK | `Tarmoq papkasidagi fayllar öğirilmaydi. Faylni kompyuterga köçiring.` |
| R_REPARSE / R_PATH | `Bu yöl qöllanmaydi (havola yoki juda uzun yöl).` |
| R_NAMES / R_WRITE | `Natijani yozib bölmadi (papka faqat öqiş uçun yoki nomlar band).` |
| NOCHANGE | `Özgariş yöq: matn allaqaçon yangi alifboda.` |
Pastki doimiy qator: `Fayllar faqat şu kompyuterda öğiriladi. Natija yangi faylga yoziladi, asl fayl özgarmaydi. Heç narsa saqlanmaydi va yuborilmaydi.`

## Muqobillar va tanlov sababi
| # | Muqobil | Qaror va sabab |
|---|---|---|
| M-1 | **miniz 3.1.2 (MIT)** [1]–[6] | Rad (W-023, to'xtash nuqtasi — foydalanuvchi tanlaydi): manba ~350 KB, zip qismi 208 KB [3] — bizga kerak bo'lmagan yozish/siqish/stdio sirti; tarixda DoS va OOB tuzatishlari [5][7] → `third_party/` + LICENSE + versiya kuzatish majburiyati. Bizga faqat inflate + oddiy katalog + stored yozish kerak (~1 000–1 500 qator, Linux'da to'liq test, zlib bilan differensial). miniz tanlansa ham M2/M4 differensial va fuzz testlari unga qo'llanadi |
| M-2 | Shell `CopyHere`, Compression API (`cabinet.dll`), OPC `IOpcFactory` | Rad: asinxron va bayroqlar e'tiborsiz [14]; ZIP konteyner emas + yangi DLL (QAT'IY 1) [13]; CoCreateInstance darvozasi o'zgaradi va paket qayta serializatsiyasi nazoratsiz [10][11] |
| M-3 | O'zgargan qismni ham deflate qilish | 3a'da rad: kompressor kodi (+LZ77) qo'shimcha sirt; stored OPC'da qonuniy [9][12]. Q21 (Word stored qismni ogohlantirishsiz ochadimi) yiqilsa yoki foydalanuvchi hajmdan norozi bo'lsa — "fixed Huffman" (LZ77'siz) alohida W-qaror |
| M-4 | Siqish nisbati chegarasi 100:1 (research) | Rad: deflate bitta oqim maksimumi ~1032:1, bomba kuchi overlap/ichma-ich arxivdan [19] — Z9 + absolyut chegaralar (Z11) yetadi; 100:1 qonuniy xlsx'ni rad etishi mumkin |
| M-5 | **Engine'ga ofset xaritasi** (`engine_text16_map`, `engine.c` 125+ qo'shimcha) | Rad: L1 + tekshirilgan bo'lish natijani matematik kafolatlaydi, `engine.c` o'zgarmaydi (D-011/W-010 xavfi nol, Android prompti kerak emas). Qayta ko'riladi: M6/M7 da farq chiqsa yoki `chunks_skipped` haqiqiy hujjatlarda > 0.1% bo'lsa (Q20 hisoboti) |
| M-6 | `sel_plan` ni qayta ishlatish | Rad: segment bir nechta so'z va tugunni qamraydi (ko'p matn birinchi run formatini oladi), `SEL_READ_MAX`/`SEL_SEG_MAX` chegaralari, tinish kesish SendInput/AutoCorrect uchun; hujjatga tugun-darajali xarita kerak |
| M-7 | Eric White: run'larni 1 belgiga bo'lish → almashtirish → birlashtirish [25] | Rad: yangi `w:r` va `w:rPr` nusxalari, katta XML farqi, rsid/izoh/xatcho'p chegaralarini buzish xavfi. Bizda run soni o'zgarmaydi, faqat `w:t` ichi |
| M-8 | Har `w:t` ni alohida o'girish | Rad: `s|h`, `Ю|НУС`, `https://|site` run chegarasida noto'g'ri (Word imlo tekshiruvi rsid bilan so'zlarni tez-tez bo'ladi) |
| M-9 | Asosiy exe'ga UI qo'shish | Rad: 168 448 / 170 000 B; hook jarayoniga ZIP/XML parser sirtini qo'shish — barqarorlik/xavfsizlik |
| M-10 | Ikki exe (GUI + console CLI) | Rad: darvoza/installer/imzo ikki baravar; CLI — kam ishlatiladigan yo'l, `start /wait` bilan yetadi |
| M-11 | **`IFileOpenDialog`** (W-014 ga `MY_CLSID_FileOpenDialog`, +ole32) | 3a'da rad (savol 3): umumiy dialog jarayonimizga Explorer shell kengaytmalarini (OneDrive, bulut provayderlari, uchinchi tomon DLL'lari) yuklaydi — ular tarmoqqa chiqsa, "dastur internetga ulanmaydi" va'dasi o'lchovda (firewall/Resource Monitor) bizning PID'ga yoziladi; ole32 + CoCreateInstance qoidasi o'zgaradi. Muqobil yo'llar yetarli: sudrab tashlash, **SendTo** (registrsiz), yorliqqa tashlash, CLI. Keyin qo'shilsa — Q27 o'lchovi (dialog ochiq holda PID tarmoq hodisalari 0) shart |
| M-12 | `GetOpenFileNameW` | Rad: comdlg32 — yangi DLL, legacy [35], va M-11 dagi kengaytma yuklash muammosi xuddi shu |
| M-13 | Explorer kontekst menyusi (HKCU `SystemFileAssociations\.docx\shell`) | Keyinga: registr yozuvlari + Win11'da baribir "Boshqa variantlar"da; SendTo xuddi shu joyda, registrsiz |
| M-14 | `w:lang` `uz-Cyrl` → `uz-Latn-UZ` | 3a'da rad: `styles.xml`/`settings.xml` (`themeFontLang`) tegilmaydi → nomuvofiqlik; Word'da uz-Latn proofing yo'qligi foydani kichraytiradi; avval Q32 kuzatuvi |
| M-15 | Natija UTF-16 yoki har doim BOM'siz UTF-8 | Rad: ROADMAP — UTF-8; BOMsiz CP1251/UTF-16 manba natijasi ANSI deb o'qilishi mumkin; har doim BOM — UTF-8 manbada keraksiz bayt farqi |
| M-16 | `IsTextUnicode` / `MultiByteToWideChar(1251)` | Rad: Linux'da test qilib bo'lmaydi, statistik [31]; W-015 bilan bir xil yondashuv — o'z jadvalimiz |
| M-17 | Zone.Identifier ni aynan ko'chirish (research) | Rad: `HostUrl`/`ReferrerUrl` (yuklab olingan manzil) yangi faylga tarqaladi; faqat `ZoneId` yetarli — Protected View va makros bloklash zonaga qaraydi [39][40] |
| M-18 | Natijani boshqa papkaga (Hujjatlar\\Yangi alifbo) | Rad: ROADMAP — fayl yonida; foydalanuvchi natijani qidirmaydi |
| M-19 | Xato qismni o'tkazib, qolganini yozish | Rad (fail-closed): yarim o'girilgan hujjat (sarlavha eski alifboda) chalkashtiradi; istisno — faqat qo'llanmaydigan, lekin yaroqli qismlar (zanjirli izoh, diagramma) va ular hisobotda |
| M-20 | O'zgarishsiz faylga ham natija yozish | Rad: keraksiz nusxalar; xabar yetarli |

## Xavflar
- **Maxfiylik (QAT'IY 2):** butun hujjat xotiraga o'qiladi — faqat foydalanuvchi tanlagan fayl, faqat bosilganda; barcha buferlar
  `dc_wipe_free` (M19). Hisobotda faqat fayl nomi va sonlar; log/fayl hisobot yo'q. **Yangi:** natija fayli diskka yoziladi — bu
  QAT'IY 2 "diskka faqat settings.ini" ga istisno → W-027 (FOYDALANUVCHI QARORI). Halokatda yashirin `.yangi-*.tmp` qolishi mumkin
  (o'girilgan matn bilan, foydalanuvchining o'z papkasida) — PAST, Q24 da kuzatiladi; siyosatda halol aytiladi.
- **Tarmoq (QAT'IY 1):** kodda tarmoq yo'q; lekin OS darajasida: tarmoq papkasi (SMB) va OneDrive "faqat bulutda" faylni ochish OS'ni
  tarmoqqa chiqaradi → ikkalasi **o'qishdan oldin** rad (`DC_R_NETWORK`, `DC_R_CLOUD`). Natijani OneDrive papkasiga yozish — OneDrive o'zi
  yuklaydi (foydalanuvchi sinxronizatsiyasi; siyosatda eslatiladi). Fayl dialogi rad (M-11).
- **Ustidan yozmaslik (QAT'IY 4):** faqat `CREATE_NEW` va `MOVEFILE_REPLACE_EXISTING`siz `MoveFileExW`; grep mezoni M19. Poyga (ikki nusxa
  bir vaqtda) — `MoveFileExW` "mavjud" xatosi → keyingi raqam.
- **Barqarorlik:** zararli fayl — Z1–Z12, XML chegaralari, inflate tugash kafolati, ASan/UBSan fuzz (M2, M4, M5). Xotira: 100 MiB fayl +
  ≤ 256 MiB yechilgan + UTF-16 nusxalar → eng yomon holda ~1 GiB; ishchi oqim, `malloc` xatosi → `DC_R_NOMEM`, dastur yiqilmaydi. Asosiy
  (hook) jarayoniga ta'sir yo'q — alohida exe.
- **Word "tuzatish" oynasi:** XML noto'g'ri escape yoki ZIP tuzilmasi — M8 (token ketma-ketligi aynan), M11 (`unzip -t`), M21 (LibreOffice),
  Q20/Q21 (Word). Stored qism — rasmiy API'lar ruxsat beradi [9][12], Word amaliyoti Q21.
- **Format:** bo'lingan so'z guruhi birinchi run formatini oladi (masalan so'zning yarmi qalin bo'lsa — butun so'z birinchi bo'lak formatida) —
  faqat tekshirilgan bo'lish o'tmagan joyda; hisobotda alohida sanalmaydi (M7 statistikasi journal'ga).
- **D-011 paritet:** `engine.c/.h/engine_uni.h` o'zgarmaydi; o'girish = `engine_text16` = Android `Transliterator` (W-010/W-015). L1 Lemma
  engine semantikasiga bog'liq — M6 testi Android qoidasi o'zgarganda (convert.tsv yangilanganda) avtomatik qayta tekshiradi.
  **Android qismiga ta'sir yo'q**, `shared/` o'zgarmaydi, Android prompti kerak emas.
- **Store siyosati:** 3-bosqich NSIS uchun. MSIX'ga ikkinchi exe (alohida `Application` yoki faqat fayl), SendTo o'rniga MSIX'da
  `desktop:FileTypeAssociation`/kontekst menyu — 6-bosqich, STORE-READINESS'ga qator. Imzosiz ikkinchi exe — SmartScreen/Defender (Q35).
- **Darvoza o'zgarishi:** yangi profil allowlist'ni kengaytirmaydi (kichikroq), lekin satr oq ro'yxatiga 2 ta URI qo'shiladi va Docker'ga
  test paketlari — W-024/W-028, foydalanuvchiga xabar (QAT'IY 1 — yangi DLL yo'q, shuning uchun rozilik majburiy emas, lekin darvoza qoidasi).

## QABUL MEZONLARI
**Avtomatik (Docker, `sh build.sh`, EXIT=0; sonlar windows-tester chiqishidan):**
1. **M1** `test_inflate: N/N`, N ≥ 40: stored (LEN/NLEN xato, bo'sh), fixed, dynamic, over-subscribed va to'liq bo'lmagan jadvallar,
   bitta kodli masofa jadvali, kod 286/287 va masofa 30/31 rad, masofa > yozilgan, EOB'siz oqim, kirish tugashi (har bayt bo'yicha
   kesish), `cap` oshishi (`INF_EOUT`), 0 baytli chiqish; `zc_crc32` ma'lum qiymatlar ("123456789" → `CBF43926`).
2. **M2** Differensial (zlib faqat testda): ≥ 2 000 oqim — daraja 0–9 × strategiya {DEFAULT, FILTERED, HUFFMAN_ONLY, RLE, FIXED} ×
   windowBits {−9, −12, −15}, o'lcham 0…1 MiB (matn, tasodifiy, takroriy) → **chiqish farqi 0**; ≥ 100 000 mutant (bit flip, kesish,
   qo'shish; urug' qotirilgan, `FUZZ_ITERS` bilan oshiriladi) → ASan/UBSan xatosi **0**, ikkalasi qabul qilganda chiqish farqi **0**,
   qabul/rad nomuvofiqligi **0** (har istisno testda nomi va sababi bilan, W-qaror bilan).
3. **M3** `test_zip: N/N`, N ≥ 40: Z1–Z12 har biri ≥ 1 holat, xususan: overlap (Fifield) → `ECORRUPT`; declared 1 KB, oqim 10 MB → `INF_EOUT`
   1 KB dan keyin; usize 100 MiB → yechishsiz `ETOOBIG`; byudjet 256 MiB oshishi; 10 001 yozuv; ZIP64 extra bilan kichik fayl → OK;
   soxta ZIP64 qiymatlari → rad; bit 0/6; usul 12; registr bo'yicha takror nom; local/markaziy nom farqi; CRC xatosi; bit 3 → OK va
   natijada bit 3 = 0; OLE imzosi; ko'p disk; 65 535 baytli izoh; oldiga qo'shilgan baytlar; namuna docx'ni **har bayt o'rnida kesish**
   → xato kodi, yiqilish 0.
4. **M4** ZIP fuzz ≥ 50 000 mutant (sarlavha maydonlari, o'lchamlar, ofsetlar) ASan/UBSan **0**; qabul qilingan har mutantning `zc_write`
   natijasi `zc_open` dan o'tadi va barcha CRC'lar to'g'ri.
5. **M5** `test_xml: N/N`, N ≥ 40 + XML fuzz ≥ 50 000 (ASan 0): 5 entity, `&#N;`/`&#xH;` (yaroqli; `&#0;`, `&#xD800;`, `&#xFFFE;` → rad),
   noma'lum entity → rad, `<!DOCTYPE` → `XS_EDTD`, matn kontekstida CDATA → rad, UTF-16 BOM qism → `XS_EENC`, `encoding="windows-1251"` →
   `XS_EENC`, chuqurlik 256 OK / 257 rad, teg > 64 KiB rad, nomlar fazosi: default ns, prefiks qayta bog'lanishi, `w` dan boshqa prefiks
   bilan W URI, W prefiksi boshqa URI'da (o'girilmaydi).
6. **M6 (Lemma L1)** `convert.tsv` dagi barcha `text` va `cyr` qatorlari + 100 000 tasodifiy satr (lotin/kirill, 6 apostrof turi, `@ :// www.`,
   raqam, tinish, surrogat, U+0020 U+00A0 U+2007 U+202F U+3000 `\t\r\n` U+0085 U+2028 U+FFFC U+00AD U+2011): `engine_text16(s)` ==
   `P_SPACE` bo'yicha bo'lib o'girilgan bo'laklar birikmasi — **farq 0**.
7. **M7** `ox_redistribute` xossasi: M6 korpusi, har paragraf tasodifiy 1–8 bo'lakka (tugun) bo'linadi: joy egallovchisiz — `chunks_skipped == 0`
   va `concat(yangi) == engine(concat(eski))` **har holatda**; joy egallovchili — o'tkazilgan bo'laklar aynan eski, qolgani teng; hech
   bir joy egallovchiga matn yozilmagan. Statistika (bo'linish qabul ulushi) chiqishda.
8. **M8** `test_ooxml` — har `tests/docs/src/*` namunasi uchun: (a) tahrirlar faqat `w:t`/`t` ichida yoki start-tegga ` xml:space="preserve"`
   qo'shish; (b) tahrirlarni qo'llash natijani aynan beradi; (c) natijani qayta skanerlash — token turlari, nomlari, atributlari (xml:space
   qo'shimchasidan tashqari) **aynan**; (d) `w:delText`, `w:instrText`, `fldChar begin…separate` ichi, `w:fldSimple@w:instr`, `r:id`, `w:anchor`,
   `w:sym`, `w:lang`, `c@t="str"`, `f`, `v`, `sheet@name` baytlari **aynan**; (e) M7 tengligi har paragraf uchun; (f) kutilgan natijalar
   ≥ 15 holat: `Tosh|kent` → `Toş|kent` (chegara saqlanadi), `s|h` → `ş|` (birinchi run), `Ю|НУС` → `YU|NUS` yoki birlashtirish, `https://|site.uz` o'zgarmaydi,
   email, maydon natijasi, `w:ins` o'giriladi / `w:del` yo'q, AlternateContent Choice **va** Fallback, matn oynasi, izoh, sarlavha, pastki
   izoh, `<w:t xml:space="preserve"> sh</w:t>`, entity'li matn (`&amp;` saqlanadi), surrogatli emoji yonida so'z.
9. **M9** `test_textfile: N/N`, N ≥ 35: aniqlash jadvali (§6 — har qoida ≥ 2 holat, shu jumladan kirill UTF-16LE/BE BOMsiz, faqat ASCII,
   yarim buzilgan UTF-8 → `TF_EMIXED`, CP1251 0x98 → rad, UTF-32 BOM → rad), `tf_cp1251` 128 qiymati unicode.org CP1251.TXT [33] bilan
   (testda qotirilgan), CRLF/LF/CR/NUL birliklari aynan, BOM siyosati (4 holat), UTF-8 kirishda `tf_convert` == `engine_text8` bayt-bayt,
   blokli o'girish (blok chegarasi bo'shliqda, 1 MiB bo'shliqsiz satr) == butun matn.
10. **M10** `test_docconv: N/N`, N ≥ 30: `dc_out_name` (k = 1, 2, 99, 100 → rad; ikki nuqtali nom `a.b.docx`; kengaytmasiz; uzun yo'l),
    `dc_skip_in_folder` (`x_yangi.docx`, `x_yangi (7).txt`, `~$x.docx`, `.yangi-1a-2.tmp`; `yangi.docx` — o'tkazilmaydi), `dc_args` ≥ 15
    holat, `dc_kind`; har `dc_message(k)` — yaroqli UTF-8, UTF-16 da ≤ 255 birlik, texnik tokenlarsiz `engine_text8(msg) == msg`.
11. **M11** `tests/docs/check_samples.sh` (Linux `build/yaconv` bilan): har namuna natijasi `unzip -t` → "No errors detected"; o'zgarmagan
    yozuvlarning siqilgan baytlari, usuli, CRC, o'lchami, DOS vaqti **aynan**; o'zgarganlar usul 0, bit 3 = 0, ZIP64 yo'q; yozuvlar tartibi
    va nomlari aynan; o'zgarishsiz namuna → natija fayli yaratilmaydi.
12. **M12** `bench_doc`: 20 MiB `document.xml` li sintetik docx (deflate) ≤ 3 s; ~7 000 so'zli (≈ 13 sahifa) namuna ≤ 300 ms; 64 MiB txt ≤ 5 s
    (Docker, raqamlar journal'ga).
13. **M13** Mavjud natijalar o'zgarmagan: test_engine 37/37 · consent 190 · consent_edge 656 · vektorlar 444 · vectors_bad 9 · test_text 101 ·
    test_text_edge 37 · test_seltext 182 · test_seltext_edge 66 · bench 22/22 · net_gate 18 + yangi probelar (≥ 21/21) · darvoza ×3
    (asosiy exe, convert exe, setup).
14. **M14** `git diff --stat -- src/engine.c src/engine.h src/engine_uni.h src/main.c src/seltext.c src/seltext.h src/consent.c src/consent.h ../shared` —
    **bo'sh**; `dist/YangiAlifbo.exe` hajmi 168 448 B (o'zgarmagan); asosiy link qatori aynan `-lole32 -loleaut32 -luuid`.
15. **M15** `objdump -p dist/yangialifbo-convert.exe | grep "DLL Name"` = aynan {KERNEL32, msvcrt, SHELL32, USER32}; delay-import 0;
    `HIGH_ENTROPY_VA DYNAMIC_BASE NX_COMPAT`. Convert link qatorida `-l` **0** ta.
16. **M16** Convert exe satrlari: `http` faqat 4 ta aniq satr (2 manifest + 2 namespace); `Mark Adler|inflate 1\.|deflate 1\.` — 0.
17. **M17** `dist/yangialifbo-convert.exe` ≤ **180 000 B** (build.sh darvozasi); haqiqiy hajm va `size` bo'yicha .o hissalari journal'ga.
18. **M18** Grep (yangi fayllar `src/{inflate,zipio,xmlscan,ooxml,textfile,docconv,convert}.c`): `\bfree\(` — faqat `dc_wipe_free` ichida (1);
    `CreateFileW` va `WriteFile`, `MoveFileExW`, `DeleteFileW` — faqat `convert.c`; `MOVEFILE_REPLACE_EXISTING|CREATE_ALWAYS|TRUNCATE_EXISTING|OPEN_ALWAYS` — **0**;
    `Reg[A-Z]|CoCreateInstance|CoInitialize|CreateProcess|ShellExecute|OpenClipboard|OutputDebugString|GetPrivateProfile|WritePrivateProfile` — **0**;
    `fopen|fwrite` — 0 (`src/` da; testlar bundan mustasno).
19. **M19** `installer/setup.nsi`: `File` 2 ta exe, `$SENDTO` yorlig'i bo'limda, Uninstall'da 2 `.lnk` + 2 exe `Delete`; `check_exe --nsi` OK.

**LibreOffice (alohida Docker imaji `ubuntu:24.04` + `libreoffice-writer libreoffice-calc --no-install-recommends`; `tests/docs/lo_check.sh`,
windows-tester har bosqichda; build.sh'ga kirmaydi):**
20. **M20** Har natija `.docx`: `soffice --headless -env:UserInstallation=file:///tmp/lo --convert-to pdf` chiqish kodi 0, PDF > 1 KB;
    `--convert-to docx` (qayta saqlash) chiqish kodi 0.
21. **M21** `--convert-to "txt:Text (encoded):UTF8"` bilan: `txt(natija) == yaconv_txt(txt(asl))` — namunalar uchun **farq qatorlari 0**
    (joy egallovchili ataylab yaratilgan namunalar — istisno ro'yxati testda nomi bilan).

**Qo'lda (Windows, natija jadvali — Test rejasi shakli):**
22. **Q20** Word (M365): har `tests/docs` natijasi va foydalanuvchining 13 sahifalik fayli — "o'qib bo'lmaydigan tarkib"/"tuzatish" oynasisiz
    ochiladi; Ctrl+F bilan `sh`, `o'`, `Ш`, `Ў` qoldig'i sanaladi (kutilgan: faqat URL/email/inglizcha so'zlarda); qayta saqlash ishlaydi.
23. **Q21** Word stored-yozuvli docx'ni ogohlantirishsiz ochadi (Q20 ning qismi; yiqilsa — M-3 W-qarori).
24. **Q22** Internetdan yuklangan fayl (ZoneId=3) → natija Protected View'da ochiladi; `Get-Content natija.docx -Stream Zone.Identifier` =
    faqat `[ZoneTransfer]` va `ZoneId=3`.
25. **Q23** `_yangi.docx` mavjud → `_yangi (2).docx`; asl faylning `Get-FileHash` (SHA-256) oldin/keyin teng; papkada `.yangi-*.tmp` yo'q (`dir /a`).
26. **Q24** Word'da ochiq fayl → o'giriladi yoki `R_BUSY`; konvertatsiya o'rtasida jarayon Task Manager'da o'ldiriladi → qolgan tmp qayd qilinadi.
27. **Q25** Sudrab tashlash: fayl, papka (katakcha o'chiq/yoqiq), aralash (.doc, .pdf, .docx) → har biri to'g'ri qator; SendTo (Win11
    "Boshqa variantlar"); fayl ish stoli yorlig'iga tashlanadi.
28. **Q26** CLI: `start /wait "" yangialifbo-convert.exe --cli a.docx` → konsolda qator, `echo %errorlevel%` 0/1/2; PowerShell
    `Start-Process -Wait -PassThru`; `> out.txt` qayta yo'naltirish.
29. **Q27** Tarmoq: 20 faylli papka o'girilayotganda Resource Monitor "Network" / `netstat -ano` da PID uchun ulanish **0**
    (Process Monitor bo'lsa — Network hodisalari 0).
30. **Q28** OneDrive "faqat bulutda" fayl → `R_CLOUD`, yuklab olish boshlanmaydi; `\\localhost\c$\…` → `R_NETWORK`.
31. **Q29** Papkada o'ziga ishora qiluvchi junction (`mklink /J`) — rekursiv rejimda osilmaydi, junction o'tkaziladi.
32. **Q31** Times New Roman, Arial, Calibri, Cambria'da ş ç ö ğ Ş Ç Ö Ğ ko'rinadi; `--tutuq` bilan `ʼ` ko'rinadi (yoki "□" — jadvalga).
33. **Q32** `w:lang uz-Cyrl-UZ` li hujjat natijasida Word qizil chiziqlari kuzatuvi (bor/yo'q, skrinshot) — M-14 qarori uchun dalil.
34. **Q33** Installer: Start menyu va SendTo yorliqlari; o'chirish ikkalasini va exe'ni o'chiradi; `/S` ham.
35. **Q34** 13 sahifalik fayl foydalanuvchi kompyuterida ≤ 2 s; 120 MB fayl → `R_TOOBIG` ≤ 1 s.
36. **Q35** Imzosiz ikkinchi exe: SmartScreen/Defender/Smart App Control xulqi qayd qilinadi.
37. **Q30 (3b)** Excel: sharedStrings, inlineStr, rich text, izoh, formula natijasi o'zgarmagan, dublikat `si` ("Тошкент"/"Toshkent") —
    "tuzatish" oynasi yo'q; varaq nomlari va formulalar aynan.

## Test rejasi
**Avtomatik:**
| Fayl | Nima |
|---|---|
| `tests/test_inflate.c` | M1 (qo'lda yasalgan bit oqimlari) |
| `tests/fuzz_doc.c` (`-lz`, ASan/UBSan) | M2 differensial + mutantlar; M4 zip fuzz; M5 XML fuzz. `FUZZ_ITERS` muhit o'zgaruvchisi (standart build ≤ 60 s) |
| `tests/test_zip.c` | M3 — namuna arxivlar test ichida baytma-bayt yasaladi (zlib'siz: stored + qo'lda fixed blok) |
| `tests/test_xml.c` | M5 jadvali |
| `tests/test_ooxml.c` | M6, M7 (convert.tsv argument), M8 |
| `tests/test_textfile.c` | M9 |
| `tests/test_docconv.c` | M10 |
| `tests/yaconv.c` | Linux CLI drayveri (`dc_convert` + POSIX fayl; faqat test) |
| `tests/bench_doc.c` | M12 |
| `tests/docs/src/<namuna>/…` | Ochilgan XML manbalari (o'zimiz yozamiz, neytral matn — litsenziya muammosiz); `tests/docs/mk_samples.c` (`-lz`, faqat test) ulardan `build/docs/*.docx` variantlarini yasaydi: deflate, stored, bit 3, ZIP64 extra, boshqa tartib |
| `tests/docs/check_samples.sh` | M11 (`unzip -t`, bayt taqqoslash `yaconv --dump-entries` orqali) |
| `tests/docs/lo_check.sh` | M20, M21 (alohida imaj) |
| `tests/docs/word/` | Foydalanuvchi Word'da yaratgan 3 namuna (o'z neytral matni bilan; rsid bo'linishlari, track changes, matn oynasi, pastki izoh, sarlavha, izoh, giperhavola, TOC maydoni) — Q20 dan keyin commit; ular ham M8(a–d), M11, M20 ga qo'shiladi |
Namunalar ro'yxati (`tests/docs/src`): `split_runs` (rsid bo'lingan so'zlar, qisman qalin so'z), `table` (jadval, ichma-ich jadval), `header_footer`,
`comments`, `footnotes_endnotes`, `hyperlink` (r:id + w:anchor + ko'rinadigan URL), `fields` (fldSimple, murakkab maydon, ichma-ich, TOC),
`track_changes` (ins, del, moveFrom/moveTo), `textbox_ac` (mc:AlternateContent Choice+Fallback, txbxContent), `symbols` (sym, softHyphen,
noBreakHyphen, tab, br), `entities` (`&amp; &lt; &#x27;`), `preserve` (bosh/oxir bo'shliqlar), `nochange` (yangi alifbodagi matn), `cyr_mixed`
(kirill + eski lotin + URL/email), `strict` (Strict URI → rad), `dtd` (→ rad), `glossary`; 3b: `sst_rich`, `inline_str`, `formula_str`,
`xl_comments`, `threaded`, `dup_si`.

**Qo'lda (Windows):** Q20–Q35 (3b'da Q30). **Natija jadvali shakli** (journal'ga):
| Q | Fayl / holat | Ilova (versiya) | Natija ✅ / ❌ + xabar | Asl fayl SHA-256 teng | Eski harflar qoldig'i (son) | Vaqt (s) | Izoh |
|---|---|---|---|---|---|---|---|

### TEKSHIRILMAGAN → yopilishi (research "Ochiq savollar")
| # | Band | Qanday yopiladi |
|---|---|---|
| 1 | miniz va o'z kodimiz hajmi | o'z kodimiz: M17 (≤ 180 000 B darvoza) + `.o` hissalari journal'ga; miniz o'lchanmaydi (rad, M-1) — foydalanuvchi miniz'ni tanlasa, birinchi qadam o'lchov |
| 2 | ECMA-376 Part 2 normativ matni (data descriptor, ZIP64, nomlar, Content_Types tartibi, kodirovka) | fail-closed tanlovlar normativ band raqamiga bog'liq emas: tartib va nomlar aynan ko'chiriladi, descriptor/ZIP64 yozilmaydi, XML faqat UTF-8 (UTF-16 qism → rad); dalil — M11 (`unzip -t`), M20 (LibreOffice), Q20 (Word) |
| 3 | Word stored qismni ogohlantirishsiz ochadimi | Q21; yiqilsa — M-3 (fixed Huffman) W-qarori |
| 4 | `engine_text16` so'zma-so'z = paragraf | **Yopildi analitik:** Lemma L1 (`engine.c` qatorlari bilan) + M6 (convert.tsv + 100 000 tasodifiy, farq 0) + M7 |
| 5 | Excel dublikat `si`; `t="str"`, izoh element nomlari; threadedComments | 3b: Q30 + `tests/docs/src/dup_si`, `xl_comments` (Excel'da yaratilgan namuna bilan solishtiriladi); threadedComments — o'tkaziladi va hisobotda |
| 6 | Strict OOXML / UTF-16 XML chastotasi | chastota kerak emas: ikkalasi aniq xabar bilan rad (`R_STRICT`, `R_XMLENC`); M5/M8 holatlari |
| 7 | Zip bomb chegaralari; UTF-16 BOMsiz evristikasi | Chegaralar §2 (absolyut; nisbat — M-4); kalibrlash: `check_samples.sh` namunalardagi eng katta qism/yozuvlar sonini chiqaradi — chegaralar ≥ 10× bo'lishi assert; evristika — §6 qoidasi + M9 jadvali |
| 8 | `DragAcceptFiles`, `FOS_PICKFOLDERS`, `MoveFileEx` "mavjud" xato kodi | D&D — Q25; `FOS_PICKFOLDERS` — kerak emas (dialog yo'q, M-11); xato kodi — 80 va 183 ikkalasi "mavjud" deb ishlanadi, boshqasi → tmp o'chiriladi + `R_WRITE`; Q23 |
| 9a | Eski kirill shriftlarida ş/ç/ö/ğ glifi | Q31; hisobotga shrift tahlili qo'shilmaydi (MVP); muammo chiqsa — eslatma matni alohida qaror |
| 9b | `ʼ` WGL4'da | standart rejim `'` (tutuq öçiq); `--tutuq` — Q31 |
| 10 | `IOpcFactory` xulqi va DLL | yopildi: ishlatilmaydi (M-2) |
| 11 | Yangi fayl yozish uchun rozilik/siyosat | W-027 (§ Rozilik va siyosat) — FOYDALANUVCHI QARORI |

## Rozilik va siyosat (W-027 — FOYDALANUVCHI QARORI KERAK)
- **QAT'IY 2 matni** (`windows/CLAUDE.md:13-14`) hozir: "diskka faqat `settings.ini`". Taklif: `…diskka faqat settings.ini (sozlamalar) va
  hujjat konvertori natijasi — foydalanuvchi tanlagan fayl yonida yangi fayl (QAT'IY 4); konvertor hisobot/log yozmaydi.` — qoida
  o'zgarishi, faqat foydalanuvchi bilan.
- **CONSENT_VERSION oshirilmaydi (tavsiya):** rozilik oynasi fon dasturi (hook, Ctrl+Shift+Y) haqida; konvertor — alohida exe, faqat
  foydalanuvchi o'zi fayl berganda, har safar aniq harakat bilan ishlaydi ("Saqlash" kabi) va `settings.ini`/hook bilan bog'liq emas.
  W-021 dan keyin hamma yana bir bor qayta rozilik bermasin. Oyna pastidagi doimiy qator (§10) — oshkorlik.
- **Siyosat 1.1 hali nashr qilinmagan** (STATE, W-005) → versiya oshmaydi, 1.1 matniga qo'shiladi (sana yangilanadi):
  - `site/privacy/index.md:53` "Diskka faqat bitta sozlamalar fayli yoziladi" → `Fon dasturi diskka faqat bitta sozlamalar fayli yozadi: …`
  - Yangi **2b-bo'lim "Hujjatlarni öğiriş"**:
    ```
    Siz faylni "Yangi alifbo — hujjat öğiriş" oynasiga taşlaganingizda, Explorer'da "Yuborish → Yangi alifboga öğiriş" ni tanlaganingizda
    yoki buyruq qatorida berganingizda — faqat şunda — dastur şu faylni kompyuterning özida öqiydi, yangi alifboga öğiradi va natijani
    öşa papkaga yangi faylga (<nom>_yangi.<kengaytma>) yozadi.
    - Asl fayl özgartirilmaydi va uning ustidan yozilmaydi.
    - Fayl matni heç qayerga yuborilmaydi, log qilinmaydi, almaşuv buferi işlatilmaydi. Oynadagi hisobotda faqat fayl nomi va sonlar körsatiladi.
    - Hujjat xususiyatlari (muallif, sana) özgartirilmaydi. Fayl internetdan yuklangan bölsa, yangi faylga ham faqat şu belgi (zona raqami)
      qöyiladi — yuklab olingan manzil köçirilmaydi.
    - Tarmoq papkasidagi va faqat bulutda turgan (masalan OneDrive) fayllar öqilmaydi. Natija OneDrive papkasiga yozilsa, uni OneDrive
      özi sinxronlaydi — bu bizning nazoratimizda emas.
    - Dastur öz xotirasidagi nusxalarni iş tugaşi bilan öçiradi. Dastur kutilmaganda yopilsa, öşa papkada yaşirin vaqtinçalik fayl
      (.yangi-….tmp) qolişi mumkin — uni öçirib taşlaş mumkin.
    ```
  - 3-bo'lim (diskdagi fayllar) jadvaliga qator: "Siz öğirgan hujjat natijasi — siz tanlagan fayl yonida; uni faqat siz öçirasiz".
  - en.md — xuddi shu. Nashr — W-005 to'xtash nuqtasi (bu bosqichda emas).

## Bosqichlarga bo'lish (W-029 — TAKLIF)
- **3a (alohida `/vazifa`):** inflate + zip + xml + ooxml (faqat docx) + txt + docconv + `convert.c` (oyna, D&D, CLI, SendTo) + installer +
  darvoza profili + M1–M21 (xlsx holatlarisiz) + Q20–Q29, Q31–Q35. Ichki nazorat nuqtalari (bitta `/vazifa` ichida, har birida windows-tester):
  (i) inflate+zip (M1–M4), (ii) xml+ooxml+txt (M5–M11), (iii) exe+installer+darvoza (M13–M19), (iv) LibreOffice (M20–M21). → **TO'XTA**.
- **3b (alohida `/vazifa`):** xlsx (`OX_XLSX_*`, `dc_kind` .xlsx), namunalar `sst_rich…dup_si`, Q30; M-3 (deflate) va M-14 (`w:lang`) faqat
  3a'ning Q21/Q32 natijalari talab qilsa. → **TO'XTA**.
Sabab: 3a foydalanuvchining haqiqiy so'rovini (13 sahifali Word) to'liq yopadi va yangi sirtning (ZIP/XML) asosiy xavfini sinovdan
o'tkazadi; xlsx boshqa semantika (shared strings, Excel QA) — alohida tekshiruvga loyiq.

## Foydalanuvchi tasdig'i kerak bo'lgan savollar (tavsiya — birinchi)
1. **ZIP (W-023, to'xtash nuqtasi):** o'z kodimiz (tavsiya) yoki miniz 3.1.2 (MIT, `third_party/`).
2. **Alohida exe (W-024):** `yangialifbo-convert.exe`, GUI + `--cli`, DLL faqat KERNEL32/msvcrt/SHELL32/USER32, ≤ 180 000 B (tavsiya: ha).
3. **Fayl tanlash:** dialogsiz — sudrab tashlash + SendTo + CLI (tavsiya) yoki `IFileOpenDialog` (ole32 + darvoza CLSID istisnosi + Q27 o'lchovi).
4. **Fayl yozish istisnosi (W-027):** QAT'IY 2 matniga konvertor natijasi qo'shiladi; `CONSENT_VERSION` 2 qoladi; siyosat 1.1 ga 2b-bo'lim (tavsiya).
5. **Tarmoq/bulut fayllari:** o'qishdan oldin rad (tavsiya) yoki ruxsat (korporativ tarmoq papkalari ishlaydi, lekin OS tarmoqqa chiqadi).
6. **Tray menyusi "Hujjat öğiriş":** 3a'da yo'q (tavsiya; `CreateProcessW` darvoza istisnosi + asosiy exe zaxirasi kerak) yoki keyingi W-qaror.
7. **Explorer kontekst menyusi:** keyinga (tavsiya; SendTo yetarli) yoki 3a'da HKCU `shell` kaliti.
8. **.txt natija BOM'i:** manbaga qarab (tavsiya, §6) yoki har doim BOM bilan.
9. **Bosqichlar (W-029):** 3a (docx + txt + exe) va 3b (xlsx) alohida (tavsiya).
10. **Test vositalari (W-028):** Docker'ga `zlib1g-dev unzip` (faqat test) va alohida LibreOffice imaji (tavsiya: ha).

## Developer uchun chegaralar
- `src/engine.c`, `src/engine.h`, `src/engine_uni.h`, `../shared/` — **tegilmaydi** (D-011, W-009). Android qismi — tegilmaydi.
- `src/main.c`, `src/seltext.*`, `src/consent.*`, asosiy exe link qatori va `-l` — **tegilmaydi** (tray menyusi yo'q; savol 6 tasdiqlanmaguncha).
- `tools/check_exe.sh` — faqat W-024 dagi `--profile convert` (kichikroq DLL ro'yxati, 2 aniq URI, zlib satr tekshiruvi); asosiy profil
  qoidalari va `ALLOW_DLLS` **o'zgarmaydi**. `test_net_gate.sh` — faqat yangi probelar qo'shiladi.
- Convert exe: `-l` yo'q; COM, registr, `CreateProcess`/`ShellExecute`, fayl dialogi, bufer, log, `settings.ini` — yo'q. Faqat `CREATE_NEW` +
  `MoveFileExW` (`MOVEFILE_REPLACE_EXISTING`siz). Yangi fayllardagi har `free` — `dc_wipe_free` orqali.
- zlib (`-lz`), sanitizer, `unzip`, LibreOffice — **faqat test** binarlari/skriptlari; mahsulot exe link qatoriga kirmaydi (M15, M16).
- Konvertatsiya faqat `engine_text16` orqali (QAT'IY 8) — `ooxml.c`/`textfile.c` da harf qoidasi yozilmaydi; CP1251 jadvali — kodek.
- `w:lang`, `docProps`, rels, `styles`, `numbering` — tegilmaydi; o'zgargan qism faqat stored; ZIP64/data descriptor yozilmaydi.
- Chegaralar (`ZC_*`, `XS_*`, `TF_FILE_MAX`, 180 000 B) — faqat o'lchovdan keyin, journal izohi bilan.
- `windows/CLAUDE.md` QAT'IY 2 matni, siyosat, installer SendTo bo'limi — faqat W-027/W-024 tasdig'idan keyin. Docker buyrug'idagi apt ro'yxati
  (`zlib1g-dev unzip`) — W-028 tasdig'idan keyin.
- 3a oxirida **TO'XTA** — 3b (xlsx) bilan birlashtirilmaydi.
