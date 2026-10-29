# Tadqiqot: 2-bosqich — belgilangan matnni UI Automation bilan o'qish, o'girish va qaytarish
Sana: 2026-10-29 · Muallif: researcher · Bog'liq: [[STATE]] · [[design/bosqich-2]] · [[DECISIONS]] (W-011) · [[journal/2026-10-29-bosqich-2]] · [[research/bosqich-0-audit]]

> `[n]` — pastdagi "Manbalar" (hammasi 2026-10-29 da ochib ko'rildi). Manbada yo'q xulosa — **TEKSHIRILMAGAN**. Forum/blog/3-tomon — "ikkilamchi".
> Joriy kod: UIA allaqachon bor — `CUIAutomation` + `GetFocusedElement` + `get_CurrentIsPassword`, alohida MTA oqim `focus_watcher` (`main.c:191-226`);
> `send_action` → `SendInput` `KEYEVENTF_UNICODE` + `dwExtraInfo = INJECT_MAGIC` (`main.c:229-243`); hook o'z kiritishini o'tkazadi (`main.c:290`);
> `RegisterHotKey(… MOD_CONTROL|MOD_ALT|MOD_NOREPEAT, 'U')` qaytgan qiymati tekshirilmaydi (`main.c:560`).

## Xulosa (10 qator)
1. **O'qish:** `GetFocusedElement` → `TextPattern` → `GetSelection` → bitta oraliq → `GetText(LIMIT+1)` [1][2]. Hujjat bo'yicha tanlovsiz holatda bo'sh (degenerate) oraliq [1][3], lekin Chromium **bo'sh massiv** qaytaradi [22] — ikkalasi ham "tanlov yo'q" deb ishlanadi → hech narsa qilinmaydi + tray xabari.
2. **TextPattern faqat o'qiydi** — matnni o'zgartirish uchun Value pattern [3][4]; TextEdit pattern faqat IME kompozitsiyasini ko'rsatadi, yozmaydi [5]. Demak yozish = **`SendInput` `KEYEVENTF_UNICODE`** (VK_PACKET → WM_CHAR [6]); bu "foydalanuvchi yozdi" kabi — ilovaning o'z Ctrl+Z si bilan ishlaydi.
3. **Faqat o'zgargan bo'laklarni yozish** (tavsiya): matn ichidagi har o'zgargan so'z oralig'ini UIA `TextRange.Select` bilan belgilab [3], `GetText` bilan tekshirib, so'ng yozish. Yangi qator/tab/obyekt hech qachon qayta yozilmaydi — Telegram'da Enter xabarni yuboradi, Excel'da yangi qator Alt+Enter [40], Word AutoCorrect faqat yozilgan joyga tegadi [41].
4. **Notepad (Win11)** — Office RichEdit, `RichEditD2DPT` oynasi [31][32]; RichEdit — TextPattern provayderi [33]. Ketma-ket yozish bitta undo amaliga guruhlanadi; `EM_STOPGROUPTYPING` bilan chegaralash mumkin [11]. Muqobil: `EM_REPLACESEL(TRUE)` (bitta undo, tez; <WM_USER — tizim marshal qiladi [10][12]).
5. **Edge/Chrome:** native UIA Chrome 138 dan standart yoqiq (2025-08-14) [21]; accessibility AT aniqlanganda yoqiladi, yashirin tablarga darhol yetmaydi [23] → birinchi bosishda bo'sh natija bo'lishi mumkin (1 marta qayta urinish, **TEKSHIRILMAGAN**).
6. **Telegram (Qt):** Qt UIA `GetSelection` bitta tanlov, tanlovsiz — kursor joyida bo'sh oraliq [25]; Qt accessibility AT so'raganda faollashadi [26]; Telegram 2026'da screen reader qo'llovini kengaytirmoqda [27] — xabar maydonida TextPattern borligi **TEKSHIRILMAGAN** (Inspect bilan). Yozilgan har belgi "instant replace" (`--`→—, emoji) tekshiruvidan o'tadi [30].
7. **Excel:** tahrir rejimida UIA element faol katak ichida [34], matn o'zgarish hodisasi chiqarmaydi [35]; oddiy tanlangan katakda matn tanlovi yo'q (qiymat/formula xossalari bor [35]). Tavsiya: tahrir rejimi — umumiy yo'l; oddiy katak — MVP'da **ishlamaydi + "F2 bosing"** xabari (Ctrl+Enter yo'li xavfli [40]).
8. **Ctrl+Shift+Y:** Chrome [38], Word [39], Excel [40], Telegram [28][29] rasmiy ro'yxatlarida yo'q. **Edge'da bor** — joriy sahifa: kitob o'qishda "reading bar" [36]; eski jadvallar: Collections (ikkilamchi [43]); Edge'ning sozlanadigan buyruqlar ro'yxatida (2026-08-28) yo'q [37]. Band bo'lsa `RegisterHotKey` → `ERROR_HOTKEY_ALREADY_REGISTERED` (1409) [8][9]; ilova ichki tugmalarini u aniqlamaydi.
9. **Xavfsizlik:** tartib — oyna IL/elevated → ES_PASSWORD → UIA `IsPassword` (fokus va TextPattern elementi) → keyin GetText [17][18]; medium jarayon elevated UI'ga UIA bilan kira olmaydi [18], SendInput ham jim rad etiladi [7]. UIA — alohida MTA oqim, oyna egasi bo'lmagan [13]; `CUIAutomation8` + `IUIAutomation2` timeout (standart 2 s / 20 s) [14][15][16].
10. **Modifikatorlar:** `SendInput` klaviatura holatini tiklamaydi, bosilgan tugmalar aralashadi [7] → Ctrl/Shift/Alt/Win qo'yib yuborilishini kutish (o'qish shu vaqtda parallel). Matn faqat xotirada, `SecureZeroMemory` [19] (BSTR ham — `SysFreeString` tozalamaydi [20], keshi — TEKSHIRILMAGAN).

## 1. O'qish: qaysi element, qaysi pattern
| Qadam | API | Manba / izoh |
|---|---|---|
| Fokus | `IUIAutomation::GetFocusedElement` (bizda bor) | `main.c:198` |
| Pattern | `GetCurrentPattern(UIA_TextPatternId)`; yo'q bo'lsa ota-elementlarga 2–3 daraja (ControlView walker) | Edit va Document turlari TextPattern qo'llashi kerak [3]. Daraja chegarasi — **TEKSHIRILMAGAN** (Inspect bilan aniqlansin) |
| Tanlov turi | `SupportedTextSelection` (None → ishlamaydi) | [1][3] |
| Tanlov | `GetSelection` → massiv uzunligi 1 bo'lishi shart (>1 — Word'da Ctrl bilan ko'p tanlov → ishlamaydi) | Ko'p bo'lak — har biriga oraliq; tanlovsiz — bo'sh oraliq; kursor yo'q — NULL [1] |
| Matn | `GetText(LIMIT+1)` — uzunlik `> LIMIT` bo'lsa rad | maxLength −1 = cheksiz; natija qirqilishi mumkin [2]. Matnda boshqaruv belgilari (CR, LRM) bo'ladi, markup bo'lmaydi; ichki obyekt — ichki matni [3] |
| TextPattern2 | `GetCaretRange` — shart emas | [3]; Qt'da bor [25] |
| TextEditPattern | **kerak emas** — faqat IME kompozitsiyasi (`GetActiveComposition`, `GetConversionTarget`), Win 8.1+ [5] | yozish usuli yo'q |

**Tanlov bo'lmasa:** tavsiya — **hech narsa qilmaslik** + qisqa tray xabari ("Matnni belgilang"). "Joriy so'z" (bo'sh oraliqni `ExpandToEnclosingUnit(Word)` [3]) — kutilmagan o'zgarish va Ctrl+Z chalkashligi xavfi; mahsulot qarori (architect). Hujjat va Chromium farqi: hujjat bo'sh oraliq deydi [1][3], Chromium esa tanlov obyekti yo'q bo'lsa massivni to'ldirmaydi (`S_OK`, NULL) [22] — kod ikkala holatni ham "tanlov yo'q" deb qabul qilsin.

**Ilovalar bo'yicha (o'qish):**
| Ilova | TextPattern | Tanlov qaytadimi | Manba / holat |
|---|---|---|---|
| Notepad (Win11) | Kutiladi: Office RichEdit (`RichEditD2DPT`) [31][32]; RichEdit — Text pattern provayderi [33] | Kutiladi | Notepad'ning o'zida — **TEKSHIRILMAGAN** (manba 2015 yildagi RichEdit haqida) |
| Word (M365) | Ha — Word 2013 dan TextPattern provayderi [33] | Ha (Narrator foydalanadi [33]) | Joriy M365 versiyasi — **TEKSHIRILMAGAN** |
| Edge / Chrome | Native UIA Chrome 138+ standart (Chromium asosidagi brauzerlar) [21]; `UiaProviderEnabled` siyosati Chrome 146 gacha eski yo'lni qaytaradi [21] | Ha, bitta oraliq; ajratilgan oraliqlar yo'q [22] | Accessibility AT aniqlanganda, evristika bilan yoqiladi [23] — 1-bosishda kechikish **TEKSHIRILMAGAN**. `docs/accessibility/browser/uiautomation.md` hali "under development" deydi [24] — eskirgan hujjat, blog [21] ustun |
| Telegram Desktop | Qt `QWindowsUiaTextProvider` (ITextProvider2) [25] — `textInterface` bo'lsa | Ha, `SupportedTextSelection_Single`, tanlovsiz — kursorda bo'sh oraliq [25] | Qt accessibility AT so'ragandagina faol [26]; Telegram'ning xabar maydoni QAccessible text interfeysini ochishi — **TEKSHIRILMAGAN** |
| Excel — tahrir rejimi (F2 / ikki marta bosish [45]) | In-cell editor UIA elementi faol katak ichida [34] | **TEKSHIRILMAGAN**; editor matn o'zgarish hodisalarini chiqarmaydi [35] | Inspect bilan tekshirish |
| Excel — oddiy tanlangan katak | Katak elementida TextPattern ba'zan bor (NVDA tekshirib ishlatadi) [35]; matn tanlovi yo'q | Yo'q (butun katak) | Formula — maxsus UIA xossasi (`cellFormula`) [35], GUID — **TEKSHIRILMAGAN** |

**Bizga ta'siri:** mavjud UIA kodi (CoCreateInstance, MTA) qayta ishlatiladi, yangi DLL kerak emas (ole32/oleaut32 — BSTR uchun `SysFreeString`; oleaut32 importi yangi bo'lishi mumkin — `check_exe.sh` oq ro'yxatiga, QAT'IY 1 ga zid emas, tarmoq DLL emas). Internet kerak emas.

## 2. Yozish: variantlar
| Variant | Nima | Undo | Mos ilovalar | Baho |
|---|---|---|---|---|
| **(a) `SendInput` + `KEYEVENTF_UNICODE`** | Tanlov ustiga yozish uni almashtiradi (oddiy tahrir xatti-harakati). `wVk=0`, `wScan`=UTF-16 birlik, faqat KEYUP bilan birlashadi; VK_PACKET → TranslateMessage → WM_CHAR [6] | Ilovaning o'z "typing" undo'si: RichEdit ketma-ket yozishni **bitta** undo amaliga guruhlaydi [11]; Blink "ochiq typing command" bilan birlashtiradi (ikkilamchi, eski [44]); Telegram (Qt) harflarni alohida edit block qilmaydi, lekin Space/Enter/Backspace/Delete da block ochadi [30] → bir necha qadam bo'lishi mumkin; Word — **TEKSHIRILMAGAN** | Hammasi | **Asosiy yo'l** |
| (b) `ValuePattern::SetValue` | Butun qiymatni almashtiradi; substring qo'llamaydi [4] | **TEKSHIRILMAGAN** (ilovaga bog'liq) | Faqat butun maydon (bir qatorli input, Excel katagi?) | Tanlov uchun yaroqsiz; formatlash/undo yo'qolishi xavfi — rad |
| (c) `EM_REPLACESEL` (`wParam=TRUE`) | Tanlovni almashtiradi; TRUE — undo qilinadi; RichEdit 1.0+; matn birinchi belgining formatini oladi [10] | Bitta amal [10] | Faqat Win32 Edit/RichEdit oynasi: Notepad `RichEditD2DPT` [32] | Notepad uchun muqobil. Jarayonlararo: <WM_USER xabarlar tizim tomonidan marshal qilinadi; UIPI — past/teng IL ga, bloklansa GetLastError=5 [12]. `SendMessageTimeout` bilan (osilgan ilova) |
| (c') `EM_STOPGROUPTYPING` | Parametrsiz (≥WM_USER, ko'rsatkich yo'q — marshal kerak emas [11][12]) | Yozishdan oldin va keyin yuborilsa — bizning yozuv alohida bitta undo [11] | RichEdit (Notepad) | (a) bilan birga — arzon, foydali |
| (d) TextEditPattern | Yozish yo'q [5] | — | — | Yaroqsiz |
| (d') IAccessible2 `IAccessibleEditableText` | IA2 IDL/proxy kerak | — | Chromium | **TEKSHIRILMAGAN**; tashqi IDL — reja qoidasi 8 (W-qaror) — tavsiya etilmaydi |

**(a) tafsilotlari:**
- **Surrogatlar:** `wScan` — bitta WORD [6] → juft ikki hodisa bilan yuboriladi (yuqori, keyin past). SendInput hujjati touch keyboard surrogat makrolar bilan yuborishini aytadi [7]; ilovalar to'g'ri yig'ishi — **TEKSHIRILMAGAN** (bizning segmentlarda emoji qayta yozilmaydi — 3-bo'lim).
- **Yangi qator:** WM_CHAR `\r` ilovaga qarab har xil: Telegram'da Enter = yuborish, Excel'da katak ichida yangi qator — Alt+Enter [40], Word'da Enter — yangi paragraf. → **boshqaruv belgilari (CR, LF, TAB, VT, U+FFFC) hech qachon yuborilmaydi** (segmentlash, 3-bo'lim).
- **Avto-almashtirish:** Word "Replace text as you type", gap boshini bosh harf qilish [41], to'g'ri qo'shtirnoq/apostrofni "smart" qilish [42] — faqat yozilgan qismda ishlaydi. Telegram `processInstantReplaces` har bitta yozilgan belgida (`--`, `<<`, `:shrug:`, emoji almashtirishlari) [30]. Excel — avto-to'ldirish (AutoComplete) **TEKSHIRILMAGAN**.
- **Formatlash:** yozilgan matn tanlovdagi birinchi belgi formatini oladi (RichEdit [10]; Word — **TEKSHIRILMAGAN**). Segment ichida aralash format bo'lsa — `GetAttributeValue` "mixed" qiymat qaytaradi [3] → segmentni format chegarasida bo'lish yoki o'tkazib yuborish.
- **IME:** VK_PACKET IME yoqiq holatda — **TEKSHIRILMAGAN** (o'zbek foydalanuvchilarida kam).
- **Chegaralar:** SendInput bir chaqiruvdagi hodisalar soniga hujjatda chek yo'q; hodisalar ketma-ket, boshqa kiritish bilan aralashmaydi [7]. 0 qaytsa — "boshqa oqim to'sgan"; UIPI bloki jim [7] → natijani tekshirish (STATE "Ma'lum muammolar" bilan bir xil).

**Ilovalar bo'yicha tavsiya etilgan yo'l:**
| Ilova | Yozish | Kutilgan Ctrl+Z |
|---|---|---|
| Notepad | (a) segmentlar + `EM_STOPGROUPTYPING` oldin/keyin; muqobil (c) `EM_REPLACESEL(TRUE)` — architect tanlaydi | 1 qadam (hujjat [11]; Notepad'da **TEKSHIRILMAGAN**) |
| Word | (a) segmentlar; AutoCorrect ogohlantirishi | **TEKSHIRILMAGAN** (bir necha "Typing" qadami bo'lishi mumkin) |
| Edge / Chrome | (a) segmentlar | 1 qadam kutiladi (ikkilamchi [44]) — **TEKSHIRILMAGAN** |
| Telegram | (a) segmentlar; `\n` hech qachon | so'zlar soni bo'yicha bir necha qadam bo'lishi mumkin [30] — **TEKSHIRILMAGAN** |
| Excel tahrir rejimi | (a) segmentlar; `\n` hech qachon | **TEKSHIRILMAGAN** |
| Excel oddiy katak | MVP: ishlamaydi + "F2 bosing" xabari. Variant B (keyinroq): ValuePattern o'qish → formula/ko'p katak bo'lsa rad → yozish + Ctrl+Enter. Xavf: Ctrl+Enter **tanlangan butun diapazonni** to'ldiradi [40], yozish butun katakni almashtiradi (format, boshidagi `'`, `=`) | Ctrl+Enter dan keyin 1 qadam kutiladi — **TEKSHIRILMAGAN** |

**Bizga ta'siri:** hammasi user32 (`SendInput`, `SendMessageTimeout`) — mavjud DLL'lar; INJECT_MAGIC belgisi saqlanadi, LL hook o'z hodisalarimizni o'tkazadi (`main.c:290`).

## 3. Faqat o'zgargan qismni yozish
**Algoritm (sof C, test qilinadi):**
1. `engine_text16(src) → dst`. `dst == src` → **hech narsa yuborilmaydi** (Ctrl+Z tarixi ham buzilmaydi), xabar "O'zgariş yo'q".
2. Diff: so'z darajasida (bo'shliq/boshqaruv belgisi chegarasida) moslash. Engine faqat harflarni almashtiradi, boshqaruv belgilari o'zgarmaydi (W-015, vektorlar) — shuning uchun so'z chegaralari ikkala matnda mos keladi; uzunlik farqi (ё→yo, ц→ts, `ENGINE_TEXT16_MAX = 2n`) faqat so'z ichida. Chegara mos kelmasa — butun tanlovga (agar ichida CR/LF/TAB/U+FFFC yo'q bo'lsa) yoki rad.
3. Qo'shni o'zgargan so'zlar orasidagi bo'shliq faqat oddiy bo'shliq bo'lsa — birlashtiriladi (kamroq segment).
4. Har segment (oxiridan boshiga — oldingi ofsetlar siljimasin): tanlov oralig'ining kloni → `MoveEndpointByUnit(Character)` bilan segmentga toraytirish → `GetText` == kutilgan eski bo'lak ekanini tekshirish → `Select()` [3] → (a) bilan yozish.
**Foydasi:** yangi qator/tab/emoji/rasm hech qachon qayta yozilmaydi; AutoCorrect va format faqat o'zgargan so'zga tegadi; kamroq hodisa (tezroq).
**Xavfi:** UIA `TextUnit_Character` = UTF-16 birligimi yoki grafema — provayderga bog'liq (**TEKSHIRILMAGAN**; Qt ofsetlari QString birliklarida [25], Chromium — **TEKSHIRILMAGAN**) → shuning uchun har segmentdan oldin `GetText` tekshiruvi; mos kelmasa — o'sha segment o'tkazib yuboriladi va foydalanuvchiga "qisman" xabari. `Select()` Qt/Excel'da ishlashi — **TEKSHIRILMAGAN**. Ko'p segment = ko'p undo qadami bo'lishi mumkin (Notepad'da `EM_STOPGROUPTYPING` faqat boshida/oxirida yuborilsa, ichki tanlov o'zgarishi guruhni baribir uzadi [11]).
**Klaviatura bilan siljitish (Shift+←/→)** — muqobil, lekin Word maydon kodlari, Telegram maxsus emoji va CRLF ilovaga bog'liq — UIA `Select` + tekshiruv afzal (**TEKSHIRILMAGAN** talqin).

## 4. Global tugma
- `RegisterHotKey(hwnd, id, MOD_CONTROL|MOD_SHIFT|MOD_NOREPEAT, 'Y')`: MOD_NOREPEAT — avtotakror bir nechta WM_HOTKEY bermaydi [8]. Boshqa hot key band qilgan bo'lsa odatda xato [8]; kod — `ERROR_HOTKEY_ALREADY_REGISTERED` = 1409 "Hot key is already registered" [9]. MOD_WIN — OS uchun ajratilgan, F12 — debugger uchun [8]. id 0x0000–0xBFFF [8].
- **Ilova ichki qisqa tugmalari** (accelerator) `RegisterHotKey` bilan aniqlanmaydi — hujjat faqat "boshqa hot key"ni aytadi [8]; global tugma ularni "o'g'irlashi" — **TEKSHIRILMAGAN** (qo'lda: Edge kitob o'qish rejimida).
- **Ctrl+Shift+Y to'qnashuvlari (W-011):**

| Ilova | Ctrl+Shift+Y | Manba |
|---|---|---|
| Edge | **Bor**: "Opens or closes the reading bar" (kitob o'qishda); eski jadvallarda — Collections | [36]; eski — [43] (ikkilamchi); [37] da (2026-08-28) yo'q; yaqin: Ctrl+Shift+U — Read Aloud [37] |
| Chrome | Yo'q | [38] |
| Word | Yo'q (faqat Ctrl+Y — Redo) | [39] |
| Excel | Yo'q (Ctrl+Y — takrorlash) | [40] |
| Telegram | Yo'q; band: Ctrl+Shift+T/W/X/C/↑/↓ [28], formatlash Ctrl+Shift+N/X/M/P/D/. [29] | [28][29] |
| Notepad | **TEKSHIRILMAGAN** | — |
| Windows | Ctrl+Shift — til/joylashuv almashtirish tugmasi bo'lishi mumkin; Y bilan birga ta'siri **TEKSHIRILMAGAN** | — |

  Xulosa: to'qnashuv faqat Edge'ning tor rejimida (kitob o'qish) — standart sifatida qabul qilsa bo'ladi; muqobil taklif (foydalanuvchi tanlaydi, W-011) — Ctrl+Alt kombinatsiyalaridan qochish (AltGr = Ctrl+Alt, bizning `main.c:303` ham shunday hisoblaydi), MOD_WIN va F12 dan qochish [8]. Muqobil nomzodlar — **TEKSHIRILMAGAN**.
- **LL hook bilan:** Ctrl bosilgan hodisalar hook'da o'tkaziladi va engine tiklanadi (`main.c:304-311`); bizning SendInput hodisalari `INJECT_MAGIC`/`LLKHF_INJECTED` bilan o'tadi (`main.c:290`). Hotkey kelganda `engine_reset`.
- **Modifikatorlar:** "does not reset the keyboard's current state… check… GetAsyncKeyState and correct as necessary" [7]. Tavsiya: WM_HOTKEY → ishchi oqim o'qishni boshlaydi, parallel ravishda Ctrl/Shift/Alt/Win `GetAsyncKeyState` bilan 10–20 ms qadamda qo'yib yuborilishi kutiladi (masalan ≤ 2 s, aks holda bekor). Soxta KEYUP yuborish — jismoniy holat bilan nomuvofiqlik xavfi (**TEKSHIRILMAGAN**) — tavsiya etilmaydi.
- **Sozlama:** `settings.ini` `[main] Hotkey=Ctrl+Shift+Y` (W-011); parse — sof C (7-bo'lim). `RegisterHotKey` xatosi → tray xabari va menyuda holat (jim emas, W-011).
**Bizga ta'siri:** mavjud Ctrl+Alt+U kabi; `main.c:560` dagi qaytgan qiymat tekshirilmasligi yangi tugmada takrorlanmasin.

## 5. Xavfsizlik va maxfiylik
**Tartib (fail-closed, har qadam muvaffaqiyatsiz bo'lsa — to'xtash, hech narsa o'qilmaydi):**
1. Foreground oyna, jarayon IL ≤ o'zimiznikiga (UIPI IL'ga asoslangan — [[research/bosqich-0-audit]] 2-bo'lim); ExcludeApps.
2. `ES_PASSWORD` (`win32_password_focused`, `main.c:181`).
3. UIA: fokus elementi **va** TextPattern topilgan element `CurrentIsPassword` [17] — ikkalasi ham FALSE bo'lsin.
4. Faqat shundan keyin `GetSelection`/`GetText`. Yozishdan oldin: foreground oyna o'zgarmagan, tanlov matni qayta o'qilib, avvalgisiga teng.
- **Elevated:** UIAccess'siz medium jarayon elevated UI'ga UIA bilan kira olmaydi [18]; SendInput ham jim bloklanadi [7] → 1-qadamda rad, xabar "Administrator oynasida işlamaydi".
- **Oqim:** UIA chaqiruvlari alohida, oyna egasi bo'lmagan MTA oqimda [13] (bizda `focus_watcher` shunday; yangi buyruq uchun alohida ishchi oqim yoki shu oqimga hodisa — architect). `CUIAutomation8` (CLSID e22ad333-…, Win8+) → `IUIAutomation2` timeout'lar [16]: Connection standart 2 s [14], Transaction standart 20 s [15] → masalan 1 s / 3 s (qiymat — **TEKSHIRILMAGAN**, o'lchansin). Element boshqa oqimga marshal qilinmasin (32/64 apartment muammosi [13]).
- **Xotira:** o'qilgan BSTR va bizning buferlar ishdan keyin `SecureZeroMemory` [19] (ZeroMemory kompilyator tomonidan olib tashlanishi mumkin [19]); `SysFreeString` faqat bo'shatadi [20] → avval `SecureZeroMemory(bstr, SysStringLen(bstr)*2)`. OLE BSTR keshi va provayder/UIACore ichidagi nusxalar — bizning nazoratda emas (**TEKSHIRILMAGAN**). Log/diskka hech narsa (QAT'IY 2) — o'zgarmaydi; bufer ishlatilmaydi (foydalanuvchi qarori 2026-10-29).
**Bizga ta'siri:** QAT'IY 2 bilan mos (matn faqat xotirada, bosilganda); privacy-guard uchun: "tanlangan matn o'qiladi" yangi o'qish nuqtasi — consent/siyosat matnida aytilishi kerak (**TEKSHIRILMAGAN** — joriy rozilik matni buni qamrab oladimi).

## 6. Ishlash
- Engine: 1 MiB < 200 ms darvozasi (≈26 ms) — STATE; 10 KB uchun ahamiyatsiz.
- UIA: har chaqiruv jarayonlararo; aniq kechikish raqamlari rasmiy manbada yo'q — **TEKSHIRILMAGAN**. Taxminiy yo'l: fokus → pattern → tanlov → GetText ≈ 4–6 jarayonlararo chaqiruv + segment boshiga 3–4.
- SendInput: 1 belgi = 2 hodisa; ilova WM_CHAR'ni qanchalik tez ishlashi (Word layout, Telegram replaces) — **TEKSHIRILMAGAN**, o'lchash kerak. Segmentlash yuboriladigan belgilar sonini kamaytiradi.
- **Chegara (taklif):** o'qish `GetText(65 537)` → > 65 536 UTF-16 birlik bo'lsa rad + xabar "Juda uzun (64K dan ortiq)"; yozish uchun alohida chek (masalan o'zgargan belgilar ≤ 8 192) — raqamlar **TEKSHIRILMAGAN**, qo'lda o'lchovdan keyin. Uzun yozish vaqtida fokus o'zgarsa qolgan hodisalar boshqa oynaga tushishi mumkin — bo'laklab yuborish va oraliqda foreground tekshiruvi (**TEKSHIRILMAGAN** xatti-harakat).

## 7. Sinash
**Avtomatik (Android'siz, alohida C fayli, masalan `src/seltext.c` + `tests/test_seltext.c`, Docker'da):**
| Mantiq | Testlar |
|---|---|
| So'z darajasidagi diff → segmentlar (ofset, eski uzunlik, yangi matn) | o'zgarishsiz → 0 segment; bitta so'z; boshida/oxirida; ё/ц (uzunlik o'sishi); qo'shni so'zlar birlashuvi; CR/LF/TAB/U+FFFC segmentga kirmaydi; surrogat juft bo'linmaydi; yolg'iz surrogat; 64K chegarasi; vektorlar `convert.tsv` dan (W-013) |
| Segment → INPUT massivi | har birlik 2 hodisa, `wVk=0`, `KEYEVENTF_UNICODE` (+KEYUP), `dwExtraInfo=INJECT_MAGIC` [6]; boshqaruv belgisi bo'lsa xato; surrogat tartibi |
| Tugma satrini parse (`Ctrl+Shift+Y`, `ctrl + shift + y`, `Alt+Shift+F9`, noto'g'ri: `Win+Y`, `F12`, faqat modifikator, bo'sh) → (mods, vk) | [8] qoidalari: MOD_WIN va F12 rad; MOD_NOREPEAT doim qo'shiladi |
| Holat mashinasi: parol/elevated/tanlovsiz/ko'p tanlov/uzun → natija kodi va xabar matni | UIA'siz soxta kirish bilan |
**Qo'lda matritsa (Inspect.exe bilan avval TextPattern/IsPassword ko'riladi):**
| Ilova | Tanlov: 1 so'z / ko'p qatorli / emoji+kirill / yo'q | Ctrl+Z qadamlari | Parol maydoni | Natija ustuni |
|---|---|---|---|---|
| Notepad, Word, Edge, Chrome (textarea, contenteditable, input), Telegram (xabar maydoni), Excel (tahrir rejimi; oddiy katak) | har biri | sanaladi | Edge/Chrome login sahifasi, Win32 parol | TextPattern / qisman / ishlamaydi |
Qo'shimcha: admin Notepad (elevated → rad), Ctrl+Shift+Y Edge kitob rejimida, hotkey band (ikkinchi nusxa) → xabar, Word AutoCorrect (gap boshida kichik harf), Telegram `--` va `:)` bor matn.

## Ochiq savollar / TEKSHIRILMAGAN
1. Win11 Notepad, joriy Word M365, Telegram xabar maydoni, Excel in-cell editorida TextPattern + `GetSelection` haqiqatan ishlashi (Inspect bilan).
2. Chromium'da birinchi UIA so'rovida tanlov bo'sh qaytishi (lazy AX) va qayta urinish kerakligi; Edge versiyasida native UIA holati.
3. UIA `TextUnit_Character` birligi (UTF-16 vs grafema) Chromium/Qt/Word'da; `TextRange.Select` Qt va Excel'da ishlashi.
4. Ctrl+Z qadamlari: Word, Chrome, Telegram, Excel tahrir rejimi; Notepad'da `EM_STOPGROUPTYPING` jarayonlararo samarasi.
5. `EM_REPLACESEL` ni Notepad'ning `RichEditD2DPT` oynasiga yuborish xavfsizligi (Notepad'ning o'z holati — "o'zgartirilgan" belgisi, Markdown rejimi).
6. Surrogat juftlarni VK_PACKET bilan ikki hodisada yuborish ilovalarda to'g'ri yig'iladimi; IME yoqiq holatda VK_PACKET.
7. Global hot key ilova ichki tugmasini (Edge reading bar) to'sib qo'yishi; Notepad'da Ctrl+Shift+Y; Windows Ctrl+Shift til almashtirish bilan ta'sir.
8. Ilovalarning WM_CHAR ishlash tezligi (1–10 KB), 64K/8K chegaralari; uzun yozish paytida fokus o'zgarsa hodisalar yo'nalishi.
9. `IUIAutomation2` timeout qiymatlari (1 s / 3 s) osilgan ilovada yetarliligi.
10. BSTR keshi va UIACore ichidagi nusxalar (xotirada qoladigan matn) — nazoratdan tashqarida.
11. Excel oddiy katak: `cellFormula` maxsus xossasi GUID'i; ValuePattern ko'rsatilgan qiymatmi yoki asl qiymatmi; Ctrl+Enter + AutoComplete xatti-harakati.
12. Rozilik (W-008) matni "belgilangan matn bosilganda o'qiladi"ni qamraydimi — privacy-guard/architect.

## Manbalar
Hammasiga kirilgan sana: 2026-10-29. Ikkilamchi — belgilangan.
1. IUIAutomationTextPattern::GetSelection (updated 2024-02-22) — https://learn.microsoft.com/en-us/windows/win32/api/uiautomationclient/nf-uiautomationclient-iuiautomationtextpattern-getselection
2. IUIAutomationTextRange::GetText (updated 2024-02-22) — https://learn.microsoft.com/en-us/windows/win32/api/uiautomationclient/nf-uiautomationclient-iuiautomationtextrange-gettext
3. Text and TextRange Control Patterns (ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/win32/winauto/uiauto-implementingtextandtextrange
4. Value Control Pattern (ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/win32/winauto/uiauto-implementingvalue
5. TextEdit Control Pattern / ITextEditProvider — https://learn.microsoft.com/en-us/windows/win32/WinAuto/textedit-control-pattern ; https://learn.microsoft.com/en-us/windows/win32/api/uiautomationcore/nn-uiautomationcore-itexteditprovider
6. KEYBDINPUT (updated 2024-02-22) — https://learn.microsoft.com/en-us/windows/win32/api/winuser/ns-winuser-keybdinput
7. SendInput (updated 2025-07-01) — https://learn.microsoft.com/en-us/windows/win32/api/winuser/nf-winuser-sendinput
8. RegisterHotKey (ms.date 2024-06-11, updated 2025-07-01) — https://learn.microsoft.com/en-us/windows/win32/api/winuser/nf-winuser-registerhotkey
9. System Error Codes 1300–1699 (ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/win32/debug/system-error-codes--1300-1699-
10. EM_REPLACESEL (updated 2020-12-11) — https://learn.microsoft.com/en-us/windows/win32/controls/em-replacesel
11. EM_STOPGROUPTYPING (updated 2020-12-11) — https://learn.microsoft.com/en-us/windows/win32/controls/em-stopgrouptyping
12. SendMessage (updated 2024-02-22) — https://learn.microsoft.com/en-us/windows/win32/api/winuser/nf-winuser-sendmessage
13. Understanding Threading Issues (UIA, ms.date 2025-07-14) — https://learn.microsoft.com/en-us/windows/win32/winauto/uiauto-threading
14. IUIAutomation2::put_ConnectionTimeout — https://learn.microsoft.com/en-us/windows/win32/api/uiautomationclient/nf-uiautomationclient-iuiautomation2-put_connectiontimeout
15. IUIAutomation2::put_TransactionTimeout — https://learn.microsoft.com/en-us/windows/win32/api/uiautomationclient/nf-uiautomationclient-iuiautomation2-put_transactiontimeout
16. CUIAutomation8 object — https://learn.microsoft.com/en-us/previous-versions/windows/desktop/legacy/hh448746(v=vs.85)
17. IUIAutomationElement::get_CurrentIsPassword — https://learn.microsoft.com/en-us/windows/win32/api/uiautomationclient/nf-uiautomationclient-iuiautomationelement-get_currentispassword
18. Security Considerations for Assistive Technologies (ms.date 2026-02-18) — https://learn.microsoft.com/en-us/windows/win32/winauto/uiauto-securityoverview
19. SecureZeroMemory — https://learn.microsoft.com/en-us/previous-versions/windows/desktop/legacy/aa366877(v=vs.85)
20. SysFreeString — https://learn.microsoft.com/en-us/windows/win32/api/oleauto/nf-oleauto-sysfreestring
21. Chrome for Developers, "Native UI Automation for Windows in Chromium" (2025-08-14) — https://developer.chrome.com/blog/windows-uia-support-update
22. Chromium `ui/accessibility/platform/ax_platform_node_textprovider_win.cc` (HEAD) — https://chromium.googlesource.com/chromium/src/+/HEAD/ui/accessibility/platform/ax_platform_node_textprovider_win.cc
23. Chromium `content/browser/accessibility/README.md` (HEAD) — https://chromium.googlesource.com/chromium/src/+/HEAD/content/browser/accessibility/README.md ; `browser_accessibility_state_impl_win.cc` — https://chromium.googlesource.com/chromium/src/+/HEAD/content/browser/accessibility/browser_accessibility_state_impl_win.cc
24. Chromium `docs/accessibility/browser/uiautomation.md` (eskirgan) — https://chromium.googlesource.com/chromium/src/+/HEAD/docs/accessibility/browser/uiautomation.md
25. Qt `qwindowsuiatextprovider.cpp` — https://contribute.qt-project.org/doc/d5/dd8/qwindowsuiatextprovider_8cpp_source.html
26. Qt 6.12 QAccessible (isActive) — https://doc.qt.io/qt-6/qaccessible.html
27. Telegram Desktop `changelog.txt` (7.2.10 beta 2026-09-25 va oldingilar) — https://raw.githubusercontent.com/telegramdesktop/tdesktop/dev/changelog.txt
28. tdesktop `core/shortcuts.cpp` — https://raw.githubusercontent.com/telegramdesktop/tdesktop/dev/Telegram/SourceFiles/core/shortcuts.cpp
29. lib_ui `ui/widgets/fields/input_field.h` — https://raw.githubusercontent.com/desktop-app/lib_ui/master/ui/widgets/fields/input_field.h
30. lib_ui `ui/widgets/fields/input_field.cpp` (instant replaces, edit block) — https://raw.githubusercontent.com/desktop-app/lib_ui/master/ui/widgets/fields/input_field.cpp
31. Math in Office blog (M. Sargent), "Windows 11 Notepad" (2022-02-22) — https://devblogs.microsoft.com/math-in-office/windows-11-notepad/
32. Math in Office blog, "RichEditD2D Window Controls" (2020-11-01) — https://devblogs.microsoft.com/math-in-office/richeditd2d-window-controls/
33. Microsoft UIA blog arxivi, "So how will you help people work with text? Part 3: The UIA Provider" (2015-09-29) — https://learn.microsoft.com/en-us/archive/blogs/winuiautomation/so-how-will-you-help-people-work-with-text-part-3-the-uia-provider
34. (ikkilamchi, muhandislik) NVDA PR #9290 — Excel in-cell edit UIA (merged 2019-02-19) — https://github.com/nvaccess/nvda/pull/9290
35. (ikkilamchi, muhandislik) NVDA `source/NVDAObjects/UIA/excel.py` — https://raw.githubusercontent.com/nvaccess/nvda/master/source/NVDAObjects/UIA/excel.py
36. Microsoft Support, Keyboard shortcuts in Microsoft Edge (© 2026) — https://support.microsoft.com/en-us/edge/microsoft-edge-keyboard-shortcuts
37. Configurable Microsoft Edge commands (updated 2026-08-28) — https://learn.microsoft.com/en-us/deployedge/edge-learnmore-configurable-edge-commands
38. Google Chrome Help, Chrome keyboard shortcuts — https://support.google.com/chrome/answer/157179?hl=en
39. Microsoft Support, Keyboard shortcuts in Word — https://support.microsoft.com/en-us/office/keyboard-shortcuts-in-word-95ef89dd-7142-4b50-afb2-f762f663ceb2
40. Microsoft Support, Keyboard shortcuts in Excel — https://support.microsoft.com/en-us/office/keyboard-shortcuts-in-excel-1798d9d5-842a-42b8-9c99-9b7213f0040f
41. Microsoft Support, AutoCorrect options (Word) — https://support.microsoft.com/en-us/word/autocorrect-options
42. Microsoft Support, Smart quotes in Word and PowerPoint — https://support.microsoft.com/en-US/Word/smart-quotes-in-word-and-powerpoint
43. (ikkilamchi) eski Edge jadvali, Ctrl+Shift+Y = Collections — https://support.microsoft.com/en-gb/help/4531783/microsoft-edge-keyboard-sho ; https://www.majorgeeks.com/content/page/microsoft_edge_keyboard_shortcuts.html
44. (ikkilamchi, 2013) Chromium code review 65043014 — TypingCommand undo guruhlash — https://codereview.chromium.org/65043014/
45. Microsoft Support, Edit cell contents (Excel) — https://support.microsoft.com/en-us/excel/edit-cell-contents
