#!/bin/sh
# Barcha mantiq testlari — Android qurilmasiz, faqat JDK kerak (Windows'da Git Bash bilan ham ishlaydi).
#   sh tools/run_tests.sh [chiqish_papkasi]      (standart: build/test)
# Birorta test o'tmasa — xato kodi bilan to'xtaydi. build-apk.sh ham shu skriptni chaqiradi.
set -e
cd "$(dirname "$0")/.."

OUT=${1:-build/test}
SRC=app/src/main
A=$SRC/assets
K=$SRC/java/uz/yangialifbo/keyboard
rm -rf "$OUT" && mkdir -p "$OUT"
# Takliflar tizimining Android'siz klasslari (til paketlari bilan)
CORE="$K/Engine.java $K/Suggester.java $K/Blocklist.java $K/PersonalWords.java $K/PersonalPhrases.java \
      $K/NgramModel.java $K/SecureFile.java $K/Predictor.java $K/Corrector.java $K/Lang.java $K/LanguagePack.java \
      $K/Transliterator.java $K/EmojiKeywords.java $K/EmojiData.java $K/LetterModel.java $K/SkeletonIndex.java $K/ContextRanker.java \
      $K/UzMorph.java $K/Suffixes.java $K/SpaceSplit.java $K/MorphFix.java $K/ErrorModel.java"

javac -encoding UTF-8 -d "$OUT" $K/Engine.java $K/TypingLogic.java tests/TypingLogicTest.java
java -cp "$OUT" TypingLogicTest
javac -encoding UTF-8 -d "$OUT" $CORE tests/SuggesterTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" SuggesterTest $A/uz_words.txt
javac -encoding UTF-8 -d "$OUT" $CORE tests/PersonalWordsTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.PersonalWordsTest $A/uz_words.txt $A/blocklist.txt
javac -encoding UTF-8 -d "$OUT" $CORE tests/PredictorTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.PredictorTest $A/uz_words.txt $A/uz_ngrams.txt $A/blocklist.txt $A
javac -encoding UTF-8 -d "$OUT" $CORE tests/CorrectorTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.CorrectorTest $A/uz_words.txt $A/blocklist.txt
javac -encoding UTF-8 -d "$OUT" $CORE tests/LanguagePackTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.LanguagePackTest $A
# 1.1.1: verguldan keyin gap boshi ro'yxati, ingliz apostrofsiz qisqartmalar (im → I'm)
javac -encoding UTF-8 -d "$OUT" $CORE tests/PredictorFallbackTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.PredictorFallbackTest $A
javac -encoding UTF-8 -d "$OUT" $CORE tests/LangQualityTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.LangQualityTest $A ru
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.LangQualityTest $A en
javac -encoding UTF-8 -d "$OUT" $K/EmojiData.java $K/EmojiRecents.java tests/EmojiTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.EmojiTest $A/emoji.txt
javac -encoding UTF-8 -d "$OUT" $K/Layouts.java $K/Theme.java tests/UiTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.UiTest
javac -encoding UTF-8 -d "$OUT" $K/Engine.java $K/Transliterator.java $K/Fields.java tests/ConvertTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.ConvertTest
# O'zbek kirill lug'ati sifati: lotin chastotasi to'g'ri ko'chgani (tools/lang_uzc.py natijasi)
javac -encoding UTF-8 -d "$OUT" $K/Engine.java $K/Transliterator.java $K/Suggester.java tests/UzcDataTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.UzcDataTest $A/uzc_words.txt $A/uz_words.txt

# 1.2.0: tutuq belgisi, teskari konvertor, aralash yozuv, ⌫ dan surish, maslahatlar, raqamlar paneli
javac -encoding UTF-8 -d "$OUT" $CORE $K/TypingLogic.java $K/Layouts.java tests/AlphabetToolsTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.AlphabetToolsTest $A

# 1.3.0: bo'sh joyda surish → kursor qadamlari
javac -encoding UTF-8 -d "$OUT" $K/CursorDrag.java tests/CursorDragTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.CursorDragTest

# 1.3.0: tizim imlo tekshiruvi — qaror qoidalari va umumiy paketlar ombori (klaviatura yuklanmagan holat ham)
javac -encoding UTF-8 -d "$OUT" $CORE $K/SpellLogic.java $K/UzMorph.java $K/PackStore.java tests/SpellLogicTest.java tests/PackStoreTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.SpellLogicTest $A
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.PackStoreTest $A

# 1.4.0: summa/son so'z bilan — uz/uzc/ru/en, hujjat shakli, karta/telefon/sana rad etilishi
javac -encoding UTF-8 -d "$OUT" $K/Engine.java $K/Transliterator.java $K/NumberWords.java tests/NumberWordsTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.NumberWordsTest

# 1.4.0: klaviatura o'lchami S/M/L/XL (Örta = hozirgi o'lcham aynan, ekranning ≤ 50%)
javac -encoding UTF-8 -d "$OUT" $K/KeySize.java $K/Layouts.java tests/KeySizeTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.KeySizeTest
# o'lcham × har joylashuv: tugma balandligi ≥ minimal, raqamlar paneli/tahrirlash/emoji paneli, landshaft, surish chegaralari
javac -encoding UTF-8 -d "$OUT" $K/KeySize.java $K/Layouts.java tests/KeySizeLayoutTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.KeySizeLayoutTest $K

# 1.4.0: o'zbekcha emoji taklifi — kalit so'zlar jadvali (CLDR + qo'lda), Predictor.emojiFor
javac -encoding UTF-8 -d "$OUT" $CORE tests/EmojiKeywordsTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.EmojiKeywordsTest $A
# chekka holatlar: assets formati, oxirgilar tartibi, tutuq/apostrof, kirill/ru/en, kontekst chegaralari, isEmoji yo'naltirishi
javac -encoding UTF-8 -d "$OUT" $CORE tests/EmojiKeywordsEdgeTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.EmojiKeywordsEdgeTest $A

# 1.5.0 F2: ehtimoliy tegish — harf modeli (assets/<til>_letters.txt), langar, ⌫ qoidasi, siljish, maxfiylik
javac -encoding UTF-8 -d "$OUT" $CORE tests/LetterModelTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.LetterModelTest $A
javac -encoding UTF-8 -d "$OUT" $K/Suggester.java $K/Engine.java $K/Lang.java $K/LetterModel.java $K/TouchDecoder.java tests/TouchDecoderTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.TouchDecoderTest $A $K

# 1.5.0 F1: apostrofsiz yozuvni tiklash — skelet indeksi (togri → töğri, кандай → қандай), faqat taklif
javac -encoding UTF-8 -d "$OUT" $CORE tests/SkeletonIndexTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.SkeletonIndexTest $A

# 1.5.0: kontekstli to'ldirish va yaqinda ishlatilganlik (ContextRanker, stupid backoff), n-gram =N formati
javac -encoding UTF-8 -d "$OUT" $CORE tests/ContextRankerTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.ContextRankerTest $A

# 1.5.0 integratsiya: tiklash + =N n-gram + emoji 3-o'rin + tuzatish (takrorsiz, tartib), yengil paket/PackStore, harf priori, yuklash vaqti
javac -encoding UTF-8 -d "$OUT" $CORE $K/SpellLogic.java $K/UzMorph.java $K/PackStore.java tests/Integration150Test.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.Integration150Test $A

# 1.5.1: pastki qator (🌐 yo'q, ş tutuq yonida) — Layouts ↔ Lang.rows/rowShift ↔ Corrector ↔ TouchDecoder; bosib turish/surish manbada
javac -encoding UTF-8 -d "$OUT" $CORE $K/Layouts.java $K/TouchDecoder.java tests/LayoutGeometryTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.LayoutGeometryTest $K

# 1.6.0 F2: noto'g'ri joylashuvda yozilgan so'z (ghbdtn → привет) — joylashuv Layouts dan, swap_<til>.txt, faqat taklif
javac -encoding UTF-8 -d "$OUT" $CORE $K/Layouts.java $K/UzMorph.java $K/LayoutSwap.java tests/LayoutSwapTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.LayoutSwapTest $A

# 1.6.0 F1: qo'shimchali shakllar — uz_suffixes.txt (UzMorph qoidalari), to'ldirish faqat bo'sh o'rinlarda, to'g'ri shakl tuzatilmaydi
javac -encoding UTF-8 -d "$OUT" $CORE $K/UzMorph.java $K/Suffixes.java tests/SuffixesTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.SuffixesTest $A

# 1.6.0 F3: emoji panelidagi qidiruv — normallash (eski/yangi alifbo, kirill), fold, tartib, kesishma, filtr, tezlik
javac -encoding UTF-8 -d "$OUT" $CORE $K/EmojiSearch.java tests/EmojiSearchTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.EmojiSearchTest $A
# chekka holatlar: n=0/katta n, bo'sh jadval, apostrofli/bo'sh joyli so'rovlar, uzun so'rov, uzc aralash, holatsizlik
javac -encoding UTF-8 -d "$OUT" $CORE $K/EmojiSearch.java tests/EmojiSearchEdgeTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.EmojiSearchEdgeTest $A

# 1.7.0 F1: butun matnni tiklash ("Aa") — Viterbi (bigram + o'ng kontekst), KEEP_BONUS, atoqli ot, texnik tokenlar, kursor xaritasi, tezlik
javac -encoding UTF-8 -d "$OUT" $CORE $K/TextRestorer.java tests/TextRestorerTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.TextRestorerTest $A
# 1.7.0 F2: tushib qolgan bo'sh joy (salomqalaysan → salom qalaysan) — böşliq qo'shnilari Layouts dan, faqat taklif, o'rganilmaydi
javac -encoding UTF-8 -d "$OUT" $CORE $K/Layouts.java tests/SpaceSplitTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.SpaceSplitTest $A
# 1.7.0 F3: söz ustida tuzatiş — kursor so'z ichida: so'z chegaralari (currentWord bilan bir xil), kontekst, matn butunligi 100%; F2+F3 integratsiyasi (kursor yopishgan so'z ichida)
javac -encoding UTF-8 -d "$OUT" $CORE $K/WordAtCursor.java tests/WordAtCursorTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.WordAtCursorTest $A

# 1.8.0 F3: "Klaviatura nimani biladi" — eslab qolinganlar ro'yxati, bittalab o'chirish/qaytarish, loadFailed, saqlash ko'rinishi, tezlik
javac -encoding UTF-8 -d "$OUT" $CORE $K/Lang.java $K/LearnedList.java tests/LearnedListTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.LearnedListTest
# 1.8.0 F1: boshqa til rejimida yozilgan o'zbekcha so'z (en: yaxshimisiz → yaxşimisiz, ru: кандай → қандай/qanday) — faqat taklif
javac -encoding UTF-8 -d "$OUT" $CORE $K/Layouts.java $K/UzMorph.java $K/LayoutSwap.java $K/Transliterator.java $K/CrossLang.java $K/PunctHints.java tests/CrossLangTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.CrossLangTest $A
# 1.8.0 F2: tinish va imlo maslahati — vergul bog'lovchidan oldin, savol belgisi, tartib son defisi (o'chiq); faqat taklif, ro'yxatlar PunctEval dan
javac -encoding UTF-8 -d "$OUT" $CORE $K/PunctHints.java $K/WordAtCursor.java tests/PunctHintsTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.PunctHintsTest $A
# 1.8.0 yakuniy: IME tuzatishlari manbada (afterOk, punctMuted, pickPunct o'rganishi, chooseDialog), pickPunct o'rganish nusxasi + LearnedList,
# yangi lug'at bilan zanjir (Suffixes o'zgarmas so'zlar, SpaceSplit, CrossLang, LayoutSwap, TextRestorer, imlo bosh harflari)
javac -encoding UTF-8 -d "$OUT" $CORE $K/Layouts.java $K/LayoutSwap.java $K/CrossLang.java $K/PunctHints.java $K/WordAtCursor.java \
      $K/SpellLogic.java $K/TextRestorer.java $K/LearnedList.java tests/Release180Test.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.Release180Test $A

# 1.9.0 F2: Oson yoziş — sakrovchi tegish filtri (harf modeli qo'shaloq harfni saqlaydi), uzoq bosish "Avto", DOUBLE_OK lug'atdan; yuqori kontrast (WCAG ≥ 7:1)
javac -encoding UTF-8 -d "$OUT" $CORE $K/Lang.java $K/TapFilter.java tests/TapFilterTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.TapFilterTest $A $K
javac -encoding UTF-8 -d "$OUT" $K/Theme.java tests/ThemeTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.ThemeTest

# 1.9.0 F3: özgarişni körsatuvçi takliflar — o'zgargan harflar (togri → töğri: ö, ğ), davom/yozuv/masofa chegaralari, TalkBack matni, rang kontrasti
javac -encoding UTF-8 -d "$OUT" $CORE $K/Lang.java $K/Theme.java $K/DiffMarks.java tests/DiffMarksTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.DiffMarksTest

# 1.9.0 integratsiya: sakrash filtri KeyboardView oqimida (⌫/takror/surish, bo'sh joyda surish, variantlar, Shift, parol, belgilar sahifasi),
# TapFilter + TouchDecoder (o'sha joydagi sakrash qo'shni harfga o'tmasin), uzoq bosish vaqtlari va sozlama turlari, Theme.CONTRAST barcha View'larda,
# DiffMarks + AlifboIME yig'ishi (SpaceSplit, CrossLang/LayoutSwap, PunctHints, WordAtCursor, uzc), CandidateView belgilari hayoti
javac -encoding UTF-8 -d "$OUT" $CORE $K/Layouts.java $K/TouchDecoder.java $K/TapFilter.java $K/Theme.java $K/DiffMarks.java $K/LayoutSwap.java $K/CrossLang.java $K/PunctHints.java $K/WordAtCursor.java tests/Release190Test.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.Release190Test $A
# 1.9.0 F1: morfologik tuzatish — lug'atda yo'q o'zak + qo'shimcha shaklidagi opechatka (kitobimdq → kitobimda), UzMorph.stem ↔ analyzable,
# Lex tezlatmasi natijani o'zgartirmaydi, Predictor ulanishi (bo'sh o'rinlar, guard, atoqli ot, uzc/ru/en o'zgarmaydi), Suggester tartibi, tezlik
javac -encoding UTF-8 -d "$OUT" $CORE tests/MorphFixTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.MorphFixTest $A
# 1.9.0 yakuniy (tester): MorphFix integratsiyasi — Suggester.find eski algoritm bilan butun lug'at (4 til), hasPrefixFreq/nextLetters/subset,
# predict tartibi (tiklash → tuzatish → bo'linish → MorphFix), WordAtCursor, DiffMarks, shaxsiy so'z, blocklist (sun'iy: k/g, -moq), inkognito, tezlik
javac -encoding UTF-8 -d "$OUT" $CORE $K/DiffMarks.java $K/WordAtCursor.java $K/Theme.java tests/MorphFixTest.java tests/Release190MorphTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.Release190MorphTest $A $K

# 2.0 F3: xato modeli — juftlar jadvali (≤ qo'shni tugma bonusi), Corrector tartibi (kata → katta), ON = false da 2.0 gacha algoritm bilan
# bayt-bayt bir xil (4 til, haqiqiy lug'at), nomzodlar to'plami o'zgarmaydi, lug'at so'zi tuzatilmaydi, MorphFix bonussiz; verguldan keyin — PredictorTest
javac -encoding UTF-8 -d "$OUT" $CORE tests/ErrorModelTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.ErrorModelTest $A

# 2.0 F2: surib yoziş (beta) — shablon dekoder: ideal iz top-1 (4 til, 200 so'z), ş tugmasi va s+h yo'li (yaxşi, töğri), katta/kata — LM,
# isGesture (titrash, qo'shni tugmaga sirpanish — yo'q), klaviaturadan tashqari iz, blocklist, deterministik, tezlik (geometriya Layouts dan)
javac -encoding UTF-8 -d "$OUT" $CORE $K/Layouts.java $K/Lang.java $K/GestureDecoder.java tests/GestureDecoderTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.GestureDecoderTest $A
# 2.0 F1: Tekşiriş — butun matn (MIXED, RESTORE, TYPO, MORPH, SPLIT, JOIN, PUNCT): ROADMAP misoli aynan 5 masala, belgilanmaydiganlar,
# JOIN chegaralari, ustunlik, KIND_ON, bekor qilish, MAX_ISSUES, oyna, uzc/ru/en, qo'pol so'z yo'q, tezlik; ProofSession — siljish, undo,
# chegaralar va matn yaxlitligi (1000 tasodifiy matn × barcha tuzatishlar: found 100% mos, undo → asl matn bayt-bayt)
javac -encoding UTF-8 -d "$OUT" $CORE $K/SpellLogic.java $K/TextRestorer.java $K/PunctHints.java $K/Proofreader.java $K/ProofSession.java \
      tests/ProofreaderTest.java tests/ProofSessionTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.ProofreaderTest $A
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.ProofSessionTest $A
# 2.0 F1 yakuniy (tester): Tekşiriş chekka holatlari — kesh kaliti (gap boshi/defis), apostrof turlari, NBSP, yangi qator, PUNCT/JOIN
# chegaralari, uzc/ru/en, juda uzun so'z, bekor qilish, KIND_ON, window() (tasodifiy), ProofSession tasodifiy prev/next/apply/undo
javac -encoding UTF-8 -d "$OUT" $CORE $K/SpellLogic.java $K/TextRestorer.java $K/PunctHints.java $K/Proofreader.java $K/ProofSession.java \
      tests/ProofreaderTest.java tests/Release200ProofTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.Release200ProofTest $A

# 2.0 yakuniy integratsiya (tester): F1+F2 AlifboIME holatlari (manba-qo'riqchi: proof → gesture tartibi, ⌫ guardlari, tozalash,
# surish Tekşiriş ochiq paytida), "Aa" CONV_SAME (ROADMAP misoli qisqa bosishda tiklanadi), Tekşiriş ↔ WordAtCursor/PunctHints,
# GestureDecoder + KeySize S–XL / bir qo'l / raqamlar qatori, F3 + DiffMarks, verguldan keyin, tezlik
javac -encoding UTF-8 -d "$OUT" $CORE $K/Layouts.java $K/Lang.java $K/GestureDecoder.java $K/SpellLogic.java $K/TextRestorer.java       $K/PunctHints.java $K/Proofreader.java $K/ProofSession.java $K/WordAtCursor.java $K/DiffMarks.java $K/Theme.java $K/KeySize.java       tests/GestureDecoderTest.java tests/Release200Test.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.Release200Test $A $K

echo "OK: barcha testlar o'tdi"
