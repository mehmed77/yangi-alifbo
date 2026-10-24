#!/bin/sh
# Barcha mantiq testlari — Android qurilmasiz, faqat JDK kerak (Windows'da Git Bash bilan ham ishlaydi).
#   sh tools/run_tests.sh [chiqish_papkasi]      (standart: build/test)
# Birorta test o'tmasa — xato kodi bilan to'xtaydi. build-apk.sh ham shu skriptni chaqiradi.
set -e
cd "$(dirname "$0")/.."

OUT=${1:-build/test}
SRC=app/src/main
K=$SRC/java/uz/yangialifbo/keyboard
rm -rf "$OUT" && mkdir -p "$OUT"

javac -encoding UTF-8 -d "$OUT" $K/Engine.java $K/TypingLogic.java tests/TypingLogicTest.java
java -cp "$OUT" TypingLogicTest
javac -encoding UTF-8 -d "$OUT" $K/Suggester.java tests/SuggesterTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" SuggesterTest $SRC/assets/uz_words.txt
javac -encoding UTF-8 -d "$OUT" $K/Engine.java $K/Suggester.java $K/Blocklist.java $K/PersonalWords.java \
      $K/SecureFile.java tests/PersonalWordsTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.PersonalWordsTest $SRC/assets/uz_words.txt $SRC/assets/blocklist.txt
javac -encoding UTF-8 -d "$OUT" $K/Engine.java $K/Suggester.java $K/Blocklist.java $K/PersonalWords.java \
      $K/PersonalPhrases.java $K/NgramModel.java $K/SecureFile.java $K/Predictor.java $K/Corrector.java tests/PredictorTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.PredictorTest $SRC/assets/uz_words.txt $SRC/assets/uz_ngrams.txt $SRC/assets/blocklist.txt
javac -encoding UTF-8 -d "$OUT" $K/Engine.java $K/Suggester.java $K/Blocklist.java $K/PersonalWords.java \
      $K/PersonalPhrases.java $K/NgramModel.java $K/SecureFile.java $K/Predictor.java $K/Corrector.java tests/CorrectorTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.CorrectorTest $SRC/assets/uz_words.txt $SRC/assets/blocklist.txt
javac -encoding UTF-8 -d "$OUT" $K/EmojiData.java $K/EmojiRecents.java tests/EmojiTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.EmojiTest $SRC/assets/emoji.txt
javac -encoding UTF-8 -d "$OUT" $K/Layouts.java $K/Theme.java tests/UiTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.UiTest
javac -encoding UTF-8 -d "$OUT" $K/Engine.java $K/Transliterator.java $K/Fields.java tests/ConvertTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT" uz.yangialifbo.keyboard.ConvertTest

echo "OK: barcha testlar o'tdi"
