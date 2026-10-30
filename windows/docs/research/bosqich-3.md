# Tadqiqot: 3-bosqich — hujjat konvertori (.txt / .docx / .xlsx)
Sana: 2026-10-30 · Muallif: researcher · Bog'liq: [[STATE]] · [[DECISIONS]] (W-014, W-015, W-019) · [[ROADMAP-WINDOWS]] "## 3" · [[journal/2026-10-30-bosqich-3]] · [[design/bosqich-3]]

> `[n]` — pastdagi "Manbalar" (hammasi 2026-10-30 da ochib ko'rildi). Manbada yo'q xulosa yoki taxmin — **TEKSHIRILMAGAN**.
> Forum/GitHub issue/blog/agregator — "ikkilamchi" (ik.). ECMA-376 Part 2 PDF'ini ochib bo'lmadi (zip ichida) — OPC normativ
> matni faqat Microsoft hujjatlari va ikkilamchi iqtiboslar orqali; bandlar raqami **TEKSHIRILMAGAN**.

## Xulosa (10 qator)
1. **ZIP — tavsiya: o'z kodimiz (inflate + "stored" yozish + o'zgarmagan yozuvlarni siqilgan baytlari bilan ko'chirish).** OPC'da siqish usuli
   faqat stored (0) yoki deflate (8) [15][16]; Microsoft'ning o'z OPC API'lari "siqishsiz" variantini rasmiy beradi (`OPC_COMPRESSION_NONE` [9],
   `CompressionOption.NotCompressed` [12]) — stored qismli docx/xlsx qonuniy. Yangi DLL ham, yangi litsenziya ham yo'q.
2. **miniz 3.1.2** (MIT, 2026-07-01 [2]) — muqobil: manba ~350 KB .c (zip qismi 208 KB) [3]; OSS-Fuzz'da [6]; tarixda DoS (CVE-2018-12913,
   cheksiz sikl [7]) va bir nechta OOB/overflow tuzatishlari (2.0.8, 2.1.0, 3.0.0, 3.1.2) [5]. Exe'ga qo'shadigan bayt — **TEKSHIRILMAGAN** (o'lchash kerak).
3. **Windows o'rnatilgan yo'llar yaramaydi yoki darvozani o'zgartiradi:** Shell `CopyHere` — asinxron, tugaganini bildirmaydi, zip'da bayroqlar e'tiborsiz [14];
   Compression API — MSZIP "RFC 1951 ga **o'xshash**" blok, ZIP konteyneri emas, `cabinet.dll` yangi DLL [13]; OPC `IOpcFactory` — CoCreateInstance
   (ole32, yangi import yo'q) [10], lekin W-014 darvozasi CoCreateInstance'ni faqat CUIAutomation'ga ruxsat beradi → W-qaror kerak.
4. **Parolli Office fayl ZIP emas** — CFB (OLE) konteyner, imzo `D0 CF 11 E0 A1 B1 1A E1` [18], ichida `EncryptionInfo` + `EncryptedPackage` [17]. .doc/.xls ham
   shu imzo bilan → birinchi 8 bayt bo'yicha bitta tushunarli xabar.
5. **.docx qismlari** — `[Content_Types].xml` + rels orqali topiladi: main, header, footer, footnotes, endnotes, comments (+ glossary — o'tkazib yuborish) [20].
   O'giriladi: `w:t` (ichida `w:hyperlink`, `w:fldSimple` natijasi, `w:sdtContent`, `w:ins`, `w:txbxContent` ham). **O'girilmaydi:** `w:delText` (o'chirilgan
   tahrir [21]), `w:instrText`, `w:fldSimple@w:instr` [22], rels'dagi manzillar [23], `w:sym`, atributlar.
6. **Bo'lingan run:** amaliyot — Eric White (Microsoft) usuli: run'larni 1 belgiga bo'lish → almashtirish → bir xil formatlilarni birlashtirish; almashtirilgan
   matn **birinchi belgining run formatini oladi** [25]. Bizga yengilroq variant: so'z bir run ichida bo'lsa — o'sha yerda; run chegarasidan o'tsa —
   natija birinchi run'ga, qolganlaridan so'z qismi olib tashlanadi. `mc:AlternateContent` — Choice va Fallback **ikkalasi** o'giriladi (ik. [26]).
7. **.xlsx:** `sharedStrings.xml` `si/t` va `si/r/t` [27]; `c t="inlineStr"` `is/t`; **`t="str"`** (formula natijasi), `f`, raqam/`b`/`e`/`d` tegilmaydi [28];
   `count`/`uniqueCount` o'zgarmaydi (element soni o'zgarmaydi). Varaq nomi (`workbook.xml`) — tegilmaydi.
8. **XML:** o'z oqimli skaner, faqat matn tugunlari almashtiriladi, qolgan baytlar aynan; entity — 5 ta oldindan belgilangan + `&#..;`/`&#x..;`, CDATA [30];
   **DTD (`<!DOCTYPE`) — xato, qism rad** (OPC: "DTD content MUST NOT be used … consumers MUST treat … as an error" [29]); UTF-16 qism — o'tkazib yuborish.
9. **.txt:** BOM → UTF-8/UTF-16LE/BE; BOMsiz — mavjud `engine_utf8_to16(STRICT)` bilan yaroqli UTF-8 tekshiruvi; aks holda CP1251 — **o'z 128 qatorli jadvali**
   (unicode.org [33]; Linux testida ham ishlaydi, W-015 mantiqi). Diqqat: CP1251'da **Қ қ Ғ ғ Ҳ ҳ yo'q** [33] — o'zbek kirill CP1251 faylida bu harflar bo'lmaydi.
10. **Jarayon:** alohida `yangialifbo-convert.exe` (asosiy exe zaxirasi 1.5 KB), GUI subsystem + ixtiyoriy `AttachConsole` [36]; IFileOpenDialog (COM, comdlg32 importsiz)
   [35]; natija `CREATE_NEW` bilan (mavjud bo'lsa `_yangi (2)`), Zone.Identifier ko'chiriladi [38][40]; test — LibreOffice headless Docker'da [42] + OpenXmlValidator [41].

---

## 1. ZIP o'qish/yozish (W-qaror, to'xtash nuqtasi)

### 1.1 Variantlar jadvali
| Mezon | (a) miniz 3.1.2 | (b) o'z kodimiz | (c1) Shell CopyHere | (c2) Compression API | (c3) OPC `IOpcFactory` |
|---|---|---|---|---|---|
| Litsenziya | MIT [1] | — | OS | OS | OS |
| Versiya/sana | 3.1.2, 2026-07-01 [2] | — | — | — | Win7+ [10] |
| Hajm (manba) | miniz.c 26 KB + tdef 76 KB + tinfl 41 KB + zip 208 KB + .h ~75 KB [3] | inflate: puff.c ~700 qator — ma'lumotnoma [43]; CRC32 + ZIP yozish — **TEKSHIRILMAGAN** (taxmin 600–900 qator C) | — | — | — |
| Exe'ga qo'shimcha | **TEKSHIRILMAGAN**; `MINIZ_NO_STDIO/NO_TIME/NO_ZLIB_APIS` bilan qisqaradi [4] | **TEKSHIRILMAGAN** (inflate kichik) | 0 | 0 | 0 |
| Yangi DLL | yo'q | yo'q | yo'q (SHELL32 bor), lekin COM | **cabinet.dll — yangi** (QAT'IY 1 rozilik) | yo'q (ole32), lekin COM |
| Darvoza (W-014) | `third_party/` + LICENSE + W-qaror | o'zgarmaydi | CoCreateInstance qoidasi o'zgaradi | `-lcabinet` → allowlist | CoCreateInstance qoidasi o'zgaradi |
| ZIP64 | o'qiydi/yozadi [5] | o'qishda extra maydonni tushunish yetarli | — | — | — |
| Kamchilik | katta sirt, tarixda xatolar [5][7] | o'z xatolarimiz; fuzz o'zimiz | asinxron, tugaganini bildirmaydi, zip'da bayroqlar e'tiborsiz [14]; vaqtinchalik papkaga yozadi | ZIP konteyner emas; MSZIP faqat "RFC 1951 ga o'xshash" [13] | butun paketni qayta serializatsiya qiladi (tartib/vaqt o'zgaradi — **TEKSHIRILMAGAN**); "previous-versions" arxiv hujjati [11]; ob'ektlar thread-safe emas [10]; Word qabul qilgan, lekin OPC'ga qat'iy mos bo'lmagan faylni rad etishi — **TEKSHIRILMAGAN** |

**Bizga ta'sir:** (c1)–(c3) yo QAT'IY 1 (yangi DLL), yo W-014 darvozasi (CoCreateInstance) o'zgarishini talab qiladi va xulqini nazorat qilib bo'lmaydi.
(a) tashqi kutubxona — W-qaror + `third_party/` + fuzz tarixini kuzatish majburiyati; (b) — eng kichik sirt, Linux'da (Docker) to'liq testlanadi.

### 1.2 Tavsiya: (b) o'z kodimiz, "nusxa + stored" sxemasi
- **O'qish:** markaziy katalog (EOCD) → har yozuv; usul 0 (stored) va 8 (deflate) dan boshqasi → rad [15][16]. Inflate — RFC 1951 (puff.c [43] — aniq ma'lumotnoma
  sifatida, zlib litsenziyali; ko'chirilsa LICENSE kerak, o'zimiz yozsak — yo'q).
- **Yozish:** o'zgarmagan qism (rasmlar, styles.xml va h.k.) — **siqilgan baytlari, CRC va o'lchami aynan ko'chiriladi** (qayta siqish shart emas);
  o'zgargan XML qismlar — stored (usul 0), yangi CRC32. Natija hajmi faqat o'zgargan XML qismlar siqilmagan hajmiga o'sadi (document.xml odatda bir necha
  yuz KB — **TEKSHIRILMAGAN**, namunalarda o'lchash). Keyinroq kerak bo'lsa — oddiy "fixed Huffman" deflate (LZ77'siz) qo'shish mumkin.
- **Yozuvlar tartibi:** asl tartib saqlanadi (`[Content_Types].xml` birinchi — Office odati, majburiyligi **TEKSHIRILMAGAN**). Bir xil nomli ikki qism bo'lmasin —
  Word bunday faylni "buzilgan" deydi, LibreOffice ochadi (ik. [44]).
- **Bit 3 (data descriptor):** o'qishda — markaziy katalogdagi o'lchamlar ishlatiladi (local header'da CRC/o'lcham 0 bo'ladi [8]); yozishda — bit 3 o'chiriladi,
  qiymatlar local header'ga yoziladi. ECMA-376 Part 2 data descriptor'ni o'qish va yozishda qo'llaydi (ik. [16]).
- **ZIP64:** o'qishda ZIP64 extra maydonini tushunish (ba'zi ishlab chiqaruvchilar kichik faylda ham yozadi — ik. [16]); yozishda ZIP64 yo'q (100 MB chegarasi bilan kerak emas).
  "Version needed" 4.5 = ZIP64 [8].
- **Fayl nomlari:** bit 11 — UTF-8 [8]; OPC qism nomlari ASCII/percent-encoded (**TEKSHIRILMAGAN** — Part 2 matni ochilmadi). Biz nomlarni o'zgartirmaymiz, faqat aynan ko'chiramiz.

### 1.3 ZIP xavflari (o'qish tomonida)
| Xavf | Manba | Bizdagi chora (tavsiya) |
|---|---|---|
| Zip bomb (nisbat 28 mln+, ustma-ust yozuvlar) | Fifield, WOOT'19 [19] | har yozuv: yechilgan ≤ 64 MiB va siqish nisbati ≤ 100:1 (chegaralar — **TEKSHIRILMAGAN**, namunalarda kalibrlash); jami yechilgan ≤ 256 MiB; yozuvlar oralig'i ustma-ust tushsa — rad; faqat kerakli XML qismlar yechiladi |
| Inflate cheksiz sikl / OOB | miniz CVE-2018-12913 [7], 2.0.8 heap overflow [5] | chiqish buferi chegarasi, `code_len==0` holati, kirish tugashi — har qadamda; fuzz testi (Docker'da libFuzzer'siz oddiy tasodifiy mutatsiya) |
| ZIP64 / ofset overflow | miniz 3.1.2, 2.1.0 tuzatishlari [5] | 64-bit arifmetika, `ofset + o'lcham ≤ fayl o'lchami` |
| Shifrlangan yozuv (bit 0/6) | [8] | rad: "Parolli fayl qo'llanmaydi" (OPC'da ZIP shifrlash taqiqlangan — ik. [16]) |
| Parolli Office (CFB) | [17][18] | birinchi 8 bayt = CFB imzosi → ".doc/.xls yoki parolli fayl" xabari |
| Yo'l bilan hujum (`../`) | APPNOTE nomlar [8] | biz diskka yechmaymiz — xavf yo'q; natijada nomlar aynan ko'chiriladi |
| CRC mos emas | [8] | o'qilgan qism CRC'si tekshiriladi; mos emas → rad (buzilgan fayl) |

---

## 2. .docx (WordprocessingML)

### 2.1 Qaysi qismlar
Qismlar fayl nomi bo'yicha emas, `[Content_Types].xml` (Override ContentType) va `word/_rels/document.xml.rels` orqali topilishi kerak — nomlar ixtiyoriy
(**TEKSHIRILMAGAN** normativ band). Hikoyalar (stories): main, comment, endnote, footnote, header, footer, glossary, text box [20].
| Qism (root) | Qaror |
|---|---|
| `document` (main), `hdr`, `ftr`, `footnotes`, `endnotes`, `comments` [20] | o'giriladi |
| `glossaryDocument` (AutoText/Building Blocks) [20] | **o'tkazib yuboriladi** (shablon, foydalanuvchi matni emas — tavsiya) |
| `commentsExtended`, `people.xml`, `settings`, `styles`, `numbering`, `fontTable`, `docProps/*` | tegilmaydi (`docProps/core.xml` — `lastModifiedBy`, sana o'zgarmaydi) |
| `numbering.xml` `w:lvlText` (masalan "Боб %1.") | **TEKSHIRILMAGAN** — MVP'da tegilmaydi, hisobotda eslatish mumkin |

### 2.2 Elementlar
| Element | Qaror | Manba |
|---|---|---|
| `w:t` (ichida `xml:space="preserve"`) | o'giriladi; natija bo'sh joy bilan boshlansa/tugasa — `xml:space="preserve"` saqlanadi/qo'yiladi | [20], XML §2.10 [30] |
| `w:delText` (`w:del` ichida) | **tegilmaydi** — o'chirilgan tahrir matni [21]; Eric White ham `w:del`/`w:moveFrom` run'larini chetlab o'tadi [25] | [21][25] |
| `w:ins` ichidagi `w:t` | o'giriladi (ko'rinadigan matn) | **TEKSHIRILMAGAN** (mantiqiy xulosa) |
| `w:instrText` (murakkab maydon kodi) | **tegilmaydi** (HYPERLINK URL, REF nomlari) | roadmap; [22] |
| `w:fldSimple@w:instr` | atribut tegilmaydi; ichidagi natija `w:r/w:t` — o'giriladi (maydon yangilanganda baribir qayta hisoblanadi) | [22] |
| `w:hyperlink` | ichidagi run matni o'giriladi; manzil `r:id` → rels (tegilmaydi), `w:anchor` (xatcho'p nomi) tegilmaydi | [23] |
| `w:tab`, `w:br`, `w:cr` | paragraf matnida ajratgich (`\t`/`\n`) — so'z chegarasi | **TEKSHIRILMAGAN** (engine uchun ajratgich sifatida) |
| `w:sym` (`w:font`+`w:char`) | tegilmaydi (matn emas, belgi kodi atributda) | **TEKSHIRILMAGAN** |
| `w:softHyphen`, `w:noBreakHyphen` | so'z ichida bo'lishi mumkin → so'zni bo'lmaydigan belgi sifatida o'tkazib yuborish | **TEKSHIRILMAGAN** |
| `w:sdt/w:sdtContent`, `w:smartTag`, `w:customXml` | ichidagi run'lar paragraf matniga kiradi (rekursiv) | [25] |
| `w:txbxContent` (matn oynasi) | o'z paragraflari bor — alohida paragraf sifatida | [20] (text box story) |
| `mc:AlternateContent` → `mc:Choice` (wps) + `mc:Fallback` (VML `w:pict`/`v:textbox`) | **ikkalasi ham o'giriladi** — faqat bittasi o'girilsa, PDF eksporti eski matnni ko'rsatgan holat bor | ik. [26] |
| `w:lang w:val` (`uz-Cyrl-UZ`) | MVP'da tegilmaydi — u faqat imlo/grammatika tili [24]; `uz-Latn-UZ` ga almashtirish — ixtiyoriy keyingi qadam | [24] |

**Bizga ta'sir:** konvertor faqat matn tugunlari ichini o'zgartiradi — atribut, rels, ID'lar aynan qoladi, shuning uchun Word "tuzatish" oynasi xavfi asosan
noto'g'ri XML escape va ZIP tuzilishidan keladi (2.4, 4-bo'lim).

### 2.3 Bo'lingan so'z: paragraf bo'yicha yig'ish va qayta taqsimlash
- **Ma'lum amaliyot (Microsoft, Eric White, PowerTools TextReplacer/OpenXmlRegex):** paragrafdagi run'larni 1 belgilik run'larga bo'lish, almashtirish,
  so'ng bir xil formatli qo'shni run'larni birlashtirish; Eric White eski "run split location" usulini endi tavsiya qilmaydi [25].
  Almashtirilgan matn birinchi belgisi turgan run formatini oladi (ericwhite.com — qidiruv xulosasi, sahifa ochilmadi, **TEKSHIRILMAGAN**).
- **Bizga mos sxema (tavsiya, kod emas):** paragraf ichidagi ko'rinadigan `w:t` matnini (2.2 jadvali bo'yicha) bitta UTF-16 qatorga yig'ish + har birlik → (`w:t` raqami, ofset) xaritasi;
  so'zlarga bo'lish; so'z bitta `w:t` ichida → o'sha joyda almashtirish; bir nechta `w:t` ga yoyilgan → butun so'z natijasi **birinchi bo'lak**ka, qolgan bo'laklardan
  so'z qismi olib tashlanadi (run elementi qoladi, `w:t` bo'sh bo'lishi mumkin). Shunda yangi run yaratilmaydi, `w:rPr` ko'chirilmaydi — XML minimal o'zgaradi.
- **Engine konteksti:** `engine_text16` (W-015) butun matn bilan ishlaydi; so'zma-so'z chaqirish butun paragraf natijasiga teng ekanini (`convert(p) == join(convert(so'z))`)
  vektorlar bilan isbotlash kerak — katta harf/qo'shni so'z konteksti bo'lsa farq qiladi. **TEKSHIRILMAGAN** — architect `engine.c` 125+ va `convert.tsv` bo'yicha tekshirsin;
  farq bo'lsa — `engine_text16` ga ofset xaritasini qaytaradigan variant (engine.c o'zgarishi → W-qaror, D-011/W-010 paritet).
- **Uzunlik o'zgarishi:** `sh→ş` (2→1), kirill `ё→yo`, `ц→ts` (1→2) — xarita UTF-16 birlik bo'yicha; surrogat juftlar bo'linmaydi.

### 2.4 Shrift
- Word/Office shriftlari uchun Microsoft tavsiya qilgan WGL4 to'plami U+00C7 Ç, U+00E7 ç, U+00D6 Ö, U+00F6 ö, U+011E Ğ, U+011F ğ, U+015E Ş, U+015F ş ni o'z ichiga oladi [34] —
  Times New Roman/Arial kabi tizim shriftlarida glif bor deb kutiladi (aniq shrift bo'yicha **TEKSHIRILMAGAN**).
- Eski "kirill-only" 8-bitli shriftlarda (masalan, mahalliy "…Uz" shriftlari) glif bo'lmasligi va Word zaxira shrift qo'yishi — **TEKSHIRILMAGAN**; hisobotda
  "shrift: X — ş/ç/ö/ğ ko'rinishini tekshiring" eslatmasi foydali bo'lishi mumkin.
- Tutuq `ʼ` (U+02BC, `ENGINE_TUTUQ`) WGL4'da bormi — **TEKSHIRILMAGAN** (standart rejim `'` — muammo yo'q).

---

## 3. .xlsx (SpreadsheetML)
| Joy | Qaror | Manba |
|---|---|---|
| `xl/sharedStrings.xml` `sst/si/t` va boy matn `si/r/t` (`r/rPr` — format) | o'giriladi; `r` chegarasi — docx'dagi qoida | [27] |
| `si/rPh` (fonetik, yapon) | tegilmaydi | **TEKSHIRILMAGAN** |
| `sst@count`, `@uniqueCount` | o'zgarmaydi — `si` soni o'zgarmaydi. O'girishdan keyin ikki `si` bir xil bo'lib qolishi mumkin ("Тошкент"/"Toshkent" → "Toşkent"); spetsifikatsiya "har noyob satr bir marta" deydi [27] — Excel dublikatga chidamliligi **TEKSHIRILMAGAN** (namunada sinash; yomon bo'lsa — hisobotda ogohlantirish, birlashtirish yo'q) | [27] |
| `c t="inlineStr"` → `is/t`, `is/r/t` | o'giriladi | [28] |
| `c t="str"` (formula satr natijasi), `f` | **tegilmaydi** — qayta hisoblashda yoziladi | [28] |
| `t="n"`, `"b"`, `"e"`, `"d"`, `t` yo'q | tegilmaydi | [28] |
| `xl/workbook.xml` `sheet@name`, `definedName` | tegilmaydi (formulalar nomga havola qiladi) | roadmap |
| `xl/comments*.xml` (`comment/text/r/t`) | o'giriladi (izoh matni) | **TEKSHIRILMAGAN** (element nomi namunada tasdiqlansin) |
| `xl/threadedComments/*.xml` (yangi Excel) | **TEKSHIRILMAGAN** — MVP'da o'tkazib yuborish, hisobotda "zanjirli izohlar o'girilmadi" | — |
| `worksheet/headerFooter/oddHeader…` (`&L &C &"Arial,Bold"` kodlari) | MVP'da o'tkazib yuborish — `&"shrift"` kodi ichida lotin `sh` bo'lsa buziladi | **TEKSHIRILMAGAN** |
| `xl/drawings/*` matn qutilari, diagramma sarlavhalari | MVP'dan tashqari | — |

**Bizga ta'sir:** faqat `sharedStrings.xml`, varaq XML'laridagi `inlineStr` va (ixtiyoriy) izohlar o'zgaradi — varaq XML'ida faqat `inlineStr` katakchasi bo'lsa qayta yoziladi,
aks holda varaq qismi siqilgan baytlari bilan aynan ko'chiriladi.

---

## 4. XML parser (tashqi kutubxonasiz, oqimli)
- **Model:** bayt oqimi → teg / matn / izoh / PI / CDATA tokenlari; faqat "o'giriladigan" kontekstdagi matn tokeni dekodlanadi → o'giriladi → qayta escape qilinadi;
  boshqa barcha baytlar aynan nusxalanadi. Element nomi prefiks bilan emas, **nomlar fazosi URI** bo'yicha aniqlansa ishonchli (prefiks `w:` majburiy emas;
  Strict OOXML boshqa URI ishlatadi — **TEKSHIRILMAGAN**, MVP: Transitional URI, boshqasi → "qo'llanmaydi").
- **Entity:** XML 1.0 (5-nashr, 2008) — 5 ta oldindan belgilangan: `amp lt gt apos quot` [30]; raqamli `&#N;`/`&#xH;`. Boshqa nomli entity → xato (DTD yo'q, demak ularni aniqlab bo'lmaydi).
  Qayta yozishda: `&` → `&amp;`, `<` → `&lt;`, `>` → `&gt;` (`]]>` himoyasi); asl matnda `&#x...;` bo'lgan joy o'zgarmasa — aynan qoladi.
- **CDATA:** `<![CDATA[ … ]]>` [30] — Office odatda yozmaydi (**TEKSHIRILMAGAN**); uchrasa — ichini o'giring, lekin `]]>` paydo bo'lmasligi kafolatlansin; yoki qismni rad eting (soddaroq).
- **Qator oxiri:** XML protsessori CRLF'ni LF ga normallashtiradi [30] — bizda baytlar aynan ko'chirilgani uchun muammo yo'q; matn ichidagi `&#13;` o'zgarmaydi.
- **Kodirovka:** OPC XML — faqat UTF-8 yoki UTF-16 (ik. iqtibos, band raqami **TEKSHIRILMAGAN**); XML protsessori ikkalasini o'qishi shart [30]. Tavsiya: UTF-8 (BOM bilan/BOMsiz) —
  ishlanadi; UTF-16 qism → "qism o'tkazib yuborildi" (Office UTF-8 yozadi — **TEKSHIRILMAGAN** statistikasi).
- **DTD/XXE:** OPC qoidasi — DTD ishlatilmaydi, iste'molchi DTD'ni xato deb biladi (sabab — entity kengaytirish DoS) [29] → `<!DOCTYPE` ko'rilsa qism rad, fayl "buzilgan/qo'llanmaydi".
  Tashqi entity yuklanmaydi (bizda tarmoq yo'q, QAT'IY 1 bilan mos).
- **Yaroqsiz belgilar:** XML Char faqat TAB/CR/LF va undan yuqori [30] — engine natijasida C0 belgi paydo bo'lmasligi kerak (kirishda yo'q bo'lsa — chiqishda ham; **TEKSHIRILMAGAN** engine bo'yicha).
- **Chuqurlik/hajm chegaralari:** teg chuqurligi (masalan 256), teg uzunligi, qism hajmi (64 MiB) — DoS himoyasi (**TEKSHIRILMAGAN** qiymatlar).

---

## 5. .txt kodirovkasi
| Qadam | Usul | Manba |
|---|---|---|
| BOM | `EF BB BF` UTF-8, `FF FE` UTF-16LE, `FE FF` UTF-16BE (UTF-32 BOM `FF FE 00 00` — UTF-16LE dan oldin tekshirilsin, rad) | **TEKSHIRILMAGAN** (Unicode FAQ ochilmadi) |
| BOMsiz UTF-16 | `IsTextUnicode` (ADVAPI32 — allaqachon import qilingan) statistik, "foolproof emas", ASCII qatorlar o'tib ketadi [31] → tavsiya: o'z evristikasi — juft/toq baytlarda 0x00 ulushi (masalan ≥ 30%), keyin to'liq UTF-16 dekod xatosiz bo'lsa | [31]; chegara **TEKSHIRILMAGAN** |
| UTF-8 | mavjud `engine_utf8_to16(…, ENGINE_UTF8_STRICT)` — birinchi noto'g'ri bayt o'rni (W-015). `MultiByteToWideChar(CP_UTF8, MB_ERR_INVALID_CHARS)` ham ishlaydi (KERNEL32) [32], lekin W-015 uni Linux testi yo'qligi uchun rad etgan | [32], W-015 |
| CP1251 | yaroqli UTF-8 bo'lmasa. `MultiByteToWideChar(1251, …)` (KERNEL32, yangi DLL emas) [32] yoki **o'z 128 qatorli jadvali** (unicode.org CP1251.TXT, 0x98 aniqlanmagan [33]) — tavsiya: jadval (Linux testlari, W-015 bilan bir xil yondashuv) | [32][33] |
| O'zbek harflari | CP1251'da `Ў ў` bor (0xA1/0xA2), **`Қ қ Ғ ғ Ҳ ҳ` yo'q** [33] → CP1251 fayldagi o'zbek kirill matni bu harflarsiz (yoki boshqa 8-bit kodirovkada). Boshqa kodirovkalar (KOI8-R, CP866) — **TEKSHIRILMAGAN** ehtiyoj | [33] |
| Natija | UTF-8 (BOM bilan — Notepad/Excel CSV moslik uchun foydali; BOMsiz — roadmap'da aniq emas) → architect qarori | **TEKSHIRILMAGAN** |
| CRLF | baytlar/birliklar aynan — engine `\r\n` ni o'zgartirmasligi vektorlarda tasdiqlansin | **TEKSHIRILMAGAN** |

**Bizga ta'sir:** yangi DLL yo'q; CP1251 jadvali `engine.c` ga emas, konvertor modulining sof C qismiga (testlanadigan) — QAT'IY 8 "konvertatsiya faqat engine.c" ga zid emas (bu kodek, transliteratsiya emas).

---

## 6. UI va jarayon
- **Alohida exe tavsiya:** asosiy exe 168 448 / 170 000 B (zaxira ~1.5 KB, STATE) — ZIP+XML+UI sig'maydi. Alohida `yangialifbo-convert.exe`: hook yo'q, tray yo'q,
  o'z darvoza allowlisti (W-014 kengaytmasi) — QAT'IY 1 tekshiruvi ikkala exe uchun.
- **Konsol:** GUI subsystem + `AttachConsole(ATTACH_PARENT_PROCESS)` — `/SUBSYSTEM:WINDOWS` ilovalar uchun mo'ljallangan [36]; lekin cmd.exe GUI dasturni kutmaydi →
  chiqish prompt bilan aralashadi (ik. [36]). Muqobil: ikki exe (`-convert.exe` GUI + `-convert-cli.exe` console) yoki bitta console exe + oyna rejimida `FreeConsole`
  (qora oyna miltillashi — **TEKSHIRILMAGAN**). Tavsiya: **bitta GUI exe, CLI natijasi — chiqish kodi + hisobot fayli emas, faqat konsol** (AttachConsole muvaffaqiyatsiz bo'lsa — jim).
- **Sudrab tashlash:** `DragAcceptFiles`/`WM_DROPFILES`/`DragQueryFileW` — SHELL32 (allaqachon import) — **TEKSHIRILMAGAN** hujjat ochilmadi; Explorer → elevated oynaga tashlash UIPI bilan bloklanadi (asInvoker — muammo emas).
- **Fayl tanlash:** `GetOpenFileName` — legacy, yangi kodda tavsiya qilinmaydi; `IFileOpenDialog` (Vista+) — CoCreateInstance(CLSID_FileOpenDialog) [35] → ole32, comdlg32 importi yo'q,
  lekin W-014 CoCreateInstance qoidasiga `CLSID_FileOpenDialog` qo'shilishi kerak (W-qaror). `FOS_PICKFOLDERS` bilan papka tanlash — **TEKSHIRILMAGAN** (hujjat ochilmadi).
  Muqobil: faqat sudrab tashlash + CLI (dialogsiz) — darvoza o'zgarmaydi.
- **Papkani rekursiv yurish:** `FindFirstFileW/FindNextFileW` (KERNEL32); reparse point (junction/symlink) — kirmaslik (sikl va kutilmagan joy), `_yangi` fayllarni qayta o'girmaslik — **TEKSHIRILMAGAN** xulq.

---

## 7. Xavfsizlik va maxfiylik
- **Ustidan yozmaslik (QAT'IY 4):** `CreateFileW(CREATE_NEW)` — fayl bor bo'lsa xato; keyin `_yangi (2)`, `(3)`… Atomarlik: vaqtinchalik `.<nom>.tmp` (`CREATE_NEW`, xuddi shu papkada) → `FlushFileBuffers` →
  `MoveFileExW(tmp, final, MOVEFILE_WRITE_THROUGH)` **`MOVEFILE_REPLACE_EXISTING`siz** — bu bayroq bo'lmasa mavjud fayl almashtirilmaydi [37] (xato kodi nomi — **TEKSHIRILMAGAN**).
  Xatoda tmp o'chiriladi. Bir tomda `MoveFileEx` nusxa+o'chirish qilmaydi (COPY_ALLOWED faqat boshqa tomga) [37].
- **Asl faylni o'qish:** `FILE_SHARE_READ` bilan; Word ochiq bo'lsa (`~$` qulf) — o'qish odatda mumkin (**TEKSHIRILMAGAN**).
- **Chegaralar:** kirish fayli ≤ 100 MB, yechilgan jami ≤ 256 MiB, nisbat ≤ 100:1 (1.3) — qiymatlar **TEKSHIRILMAGAN**, namunalar bilan.
- **Mark-of-the-Web:** `Zone.Identifier` ADS — `[ZoneTransfer] ZoneId=3` = Internet [38][39]; Office internetdan kelgan faylni Protected View'da ochadi [40], ZoneId=3 makroslarni bloklaydi [39].
  Tavsiya: asl faylda ADS bo'lsa — natijaga **aynan ko'chirish** (`CreateFileW("<natija>:Zone.Identifier")`, KERNEL32) — aks holda konvertor himoyani "yuvib" yuboradi. Xatosi jim e'tiborsiz (FAT32/USB'da ADS yo'q).
- **Metadata:** `docProps/core.xml`, `app.xml` — tegilmaydi (biz "muallif" emasmiz); fayl vaqtlari — yangi fayl, hozirgi vaqt.
- **Maxfiylik (QAT'IY 2):** matn faqat xotirada; hisobotda **so'zlar ro'yxati emas, faqat sonlar** (o'zgargan so'z soni, o'tkazilgan qismlar) — "o'zgargan so'zlar"ni diskka/log'ga yozmaslik.
  Buferlar ishdan keyin `SecureZeroMemory` (2-bosqich amaliyoti). Yangi fayl yozish — QAT'IY 2 "diskka faqat settings.ini" bandiga **yangi istisno** → rozilik/siyosat matni (W-021 kabi) — architect.

---

## 8. Test
| Yo'l | Afzallik | Cheklov | Manba |
|---|---|---|---|
| **LibreOffice headless** `soffice --headless --convert-to pdf/odt` Docker'da (`-env:UserInstallation=` alohida profil) | avtomatik, CI'da; "ochiladi" ni amalda tekshiradi; Linux | boshqa instansiya ochiq bo'lsa jim ishlamaydi (ik.); Word'dan yumshoqroq (dublikat qism misoli [44]) | [42] |
| **Open XML SDK `OpenXmlValidator`** (.NET, faqat sinov) | sxema xatolari ro'yxati, XPath bilan | .NET kerak (Docker'da `mcr.microsoft.com/dotnet/sdk` — **TEKSHIRILMAGAN** imaj nomi); Word'ga mos, lekin to'liq kafolat emas | [41] |
| Python `zipfile` + `xml.etree` tuzilma testi | ZIP/XML yaroqliligi, CRC, `count/uniqueCount`, aynan ko'chirilgan qismlar bayt tengligi | "ochiladi" ni isbotlamaydi | **TEKSHIRILMAGAN** (standart kutubxona) |
| **Word/Excel COM** (lokal, `Documents.Open` + `ActiveDocument.Range.Text` taqqoslash) | yagona haqiqiy Word dalili | GUI sinov qoidasi (foydalanuvchi ≥ 60 s harakatsiz), Office litsenziyasi; "tuzatish" dialogini aniqlash **TEKSHIRILMAGAN** | — |
| Qo'lda: Word, Excel, LibreOffice'da ochish | yakuniy | qo'lda | — |

**Tavsiya:** `tests/docs/` namunalari (bo'lingan so'z, jadval, sarlavha, izoh, giperhavola, maydon, track changes, matn oynasi, AlternateContent, formula, inlineStr, rich text,
dublikat-natija) → Docker'da: (1) tuzilma testi, (2) LibreOffice headless konvertatsiya + chiqish kodi, (3) ixtiyoriy OpenXmlValidator; qo'lda — Word/Excel Q-matritsasi.
Hech biri tarmoqni dasturga qo'shmaydi (sinov muhiti; Docker imajlari yuklanadi — QAT'IY 1 faqat dasturga tegishli).

---

## Ochiq savollar / TEKSHIRILMAGAN
1. miniz'ning `-Os` bilan exe'ga qo'shadigan bayti (`MINIZ_NO_STDIO/NO_TIME/NO_ZLIB_APIS`) va o'z inflate/ZIP kodimiz hajmi — Docker'da o'lchash.
2. ECMA-376 Part 2 normativ matni: data descriptor, ZIP64, qism nomlari, `[Content_Types].xml` birinchi bo'lishi shartmi, XML kodirovka band raqami — PDF'ni qo'lda ochish.
3. Word stored-yozuvli docx'ni ogohlantirishsiz ochishi — rasmiy API'lar ruxsat beradi [9][12], lekin amaliy Word sinovi kerak.
4. `engine_text16` so'zma-so'z chaqirilganda paragraf natijasi bilan tengmi (kontekst) — vektorlar bilan.
5. Excel dublikat `si` ga munosabati; `t="str"` va izoh element nomlari; threadedComments.
6. Strict OOXML va UTF-16 XML qismlar real hayotda qanchalik uchraydi.
7. Zip bomb/hajm chegaralari qiymatlari; UTF-16 BOMsiz evristika chegarasi.
8. `DragAcceptFiles`, `FOS_PICKFOLDERS`, `MoveFileEx` "mavjud" xato kodi — hujjatlar ochilmadi.
9. Eski kirill-only shriftlarda ş/ç/ö/ğ glifi; `ʼ` WGL4'da.
10. OPC `IOpcFactory` butun paketni qanday qayta yozishi (tartib, vaqt, Content_Types) va DLL nomi (`opcservices.dll`?).
11. Yangi fayl yozish uchun rozilik/siyosat matni o'zgarishi kerakmi (QAT'IY 2 matni "diskka faqat settings.ini").

## Manbalar (kirilgan: 2026-10-30)
1. miniz README — https://github.com/richgel999/miniz
2. miniz releases (API: 3.1.2 2026-07-01, 3.1.1 2026-02-03, 3.1.0 2025-09-21) — https://api.github.com/repos/richgel999/miniz/releases
3. miniz 3.1.2 fayl o'lchamlari — https://api.github.com/repos/richgel999/miniz/contents/?ref=3.1.2
4. miniz.h 3.1.2 (MINIZ_NO_* bayroqlari) — https://raw.githubusercontent.com/richgel999/miniz/3.1.2/miniz.h
5. miniz ChangeLog — https://raw.githubusercontent.com/richgel999/miniz/3.1.2/ChangeLog.md
6. OSS-Fuzz miniz loyihasi — https://github.com/google/oss-fuzz/tree/master/projects/miniz
7. CVE-2018-12913 (ik.) — https://intel.intruder.io/cves/CVE-2018-12913 · https://bugzilla.redhat.com/show_bug.cgi?id=1597486
8. PKWARE APPNOTE.TXT 6.3.10 (2022-11-01) — https://pkware.cachefly.net/webdocs/casestudies/APPNOTE.TXT
9. OPC_COMPRESSION_OPTIONS — https://learn.microsoft.com/en-us/windows/win32/api/msopc/ne-msopc-opc_compression_options
10. IOpcFactory — https://learn.microsoft.com/en-us/windows/win32/api/msopc/nn-msopc-iopcfactory
11. Packaging API (arxiv) — https://learn.microsoft.com/en-us/previous-versions/windows/desktop/opc/packaging
12. System.IO.Packaging.CompressionOption — https://learn.microsoft.com/en-us/dotnet/api/system.io.packaging.compressionoption
13. Using the Compression API — https://learn.microsoft.com/en-us/windows/win32/cmpapi/using-the-compression-api
14. Folder.CopyHere — https://learn.microsoft.com/en-us/windows/win32/shell/folder-copyhere
15. Library of Congress, OPC format description (OPC ZIP — DEFLATE, ISO/IEC 29500-2 §10/Annex C; qidiruv iqtibosi) — https://loc.gov/preservation/digital/formats/fdd/fdd000355.shtml
16. (ik.) ECMA-376 Part 2 iqtiboslari: https://github.com/jandira-tech/jubarte-redlines/issues/776 · https://github.com/yukiyokotani/office-open-xml-viewer/pull/1977 · https://github.com/officewright/officewright/pull/2
17. [MS-OFFCRYPTO] \EncryptedPackage Stream — https://learn.microsoft.com/en-us/openspecs/office_file_formats/ms-offcrypto/b60c8b35-2db2-4409-8710-59d88a793f83
18. [MS-CFB] Compound File Header — https://learn.microsoft.com/en-us/openspecs/windows_protocols/ms-cfb/05060311-bfce-4b12-874d-71fd4ce63aea
19. Fifield D., "A better zip bomb", USENIX WOOT '19 — https://www.usenix.org/conference/woot19/presentation/fifield
20. Structure of a WordprocessingML document — https://learn.microsoft.com/en-us/office/open-xml/word/structure-of-a-wordprocessingml-document
21. DeletedText (`w:delText`, ISO/IEC 29500-1) — https://learn.microsoft.com/en-us/dotnet/api/documentformat.openxml.wordprocessing.deletedtext
22. SimpleField (`w:fldSimple`) — https://learn.microsoft.com/en-us/dotnet/api/documentformat.openxml.wordprocessing.simplefield
23. Hyperlink (`w:hyperlink`) — https://learn.microsoft.com/en-us/dotnet/api/documentformat.openxml.wordprocessing.hyperlink
24. Languages (`w:lang`) — https://learn.microsoft.com/en-us/dotnet/api/documentformat.openxml.wordprocessing.languages
25. Eric White, "Splitting Runs in Open XML…" (2009, arxiv; yangi usul — 1-belgilik run + birlashtirish) — https://learn.microsoft.com/en-us/archive/blogs/ericwhite/splitting-runs-in-open-xml-word-processing-document-paragraphs
26. (ik.) AlternateContent: Aspose forum https://forum.aspose.com/t/issue-with-converting-word-textbox-to-pdf/47497 · Okapi https://bitbucket.org/okapiframework/okapi/issues/166/docx-file-with-alternatecontent-in
27. Working with the shared string table — https://learn.microsoft.com/en-us/office/open-xml/spreadsheet/working-with-the-shared-string-table
28. CellValues (b, n, e, s, str, inlineStr, d) — https://learn.microsoft.com/en-us/dotnet/api/documentformat.openxml.spreadsheet.cellvalues
29. OPC v0.85 o'zgarishlari (DTD taqiqi; 2006, XPS jamoasi blogi, arxiv) — https://learn.microsoft.com/en-us/archive/blogs/xps/open-packaging-conventions-v0-85-coming-changes
30. W3C XML 1.0 (Fifth Edition, 2008-11-26) — https://www.w3.org/TR/xml/
31. IsTextUnicode — https://learn.microsoft.com/en-us/windows/win32/api/winbase/nf-winbase-istextunicode
32. MultiByteToWideChar — https://learn.microsoft.com/en-us/windows/win32/api/stringapiset/nf-stringapiset-multibytetowidechar
33. Unicode cp1251 → Unicode jadvali (2.01, 1998) — https://www.unicode.org/Public/MAPPINGS/VENDORS/MICSFT/WINDOWS/CP1251.TXT
34. WGL4 U+00BC–U+017E — https://learn.microsoft.com/en-us/typography/develop/wgl4c
35. Common Item Dialog — https://learn.microsoft.com/en-us/windows/win32/shell/common-file-dialog · OPENFILENAMEW (legacy) https://learn.microsoft.com/en-us/windows/win32/api/commdlg/ns-commdlg-openfilenamew
36. AttachConsole — https://learn.microsoft.com/en-us/windows/console/attachconsole · (ik.) Q&A https://learn.microsoft.com/en-us/answers/questions/672400/attachconsole()-does-not-take-user-input-as-expect
37. MoveFileExW — https://learn.microsoft.com/en-us/windows/win32/api/winbase/nf-winbase-movefileexw
38. [MS-FSCC] Zone.Identifier — https://learn.microsoft.com/en-us/openspecs/windows_protocols/ms-fscc/6e3f7352-d11c-4d76-8c39-2516a9df36e8
39. Macros from the internet are blocked by default — https://learn.microsoft.com/en-us/microsoft-365-apps/security/internet-macros-blocked
40. What is Protected View? — https://support.microsoft.com/en-us/office/what-is-protected-view-d6f09ac7-e6b9-4495-8e43-2bbcdbcb6653
41. How to: Validate a word processing document (OpenXmlValidator) — https://learn.microsoft.com/en-us/office/open-xml/word/how-to-validate-a-word-processing-document
42. LibreOffice start parameters — https://help.libreoffice.org/latest/en-US/text/shared/guide/start_parameters.html · (ik.) https://ask.libreoffice.org/t/convert-to-command-line-parameter/840
43. zlib contrib/puff.c v2.3 (2013, Mark Adler) — https://github.com/madler/zlib/blob/develop/contrib/puff/puff.c
44. (ik.) PHPWord #1617 — dublikat `document.xml`: LibreOffice ochadi, Word rad etadi — https://github.com/PHPOffice/PHPWord/issues/1617
