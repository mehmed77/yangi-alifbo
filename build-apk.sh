#!/bin/sh
# APK'ni Gradle'siz yig'ish (Ubuntu: apt install android-sdk android-sdk-platform-23 apksigner zipalign aapt dalvik-exchange)
# Play Market uchun esa loyihani Android Studio'da oching va AAB yarating.
set -e
cd "$(dirname "$0")"

PKG=uz.yangialifbo.keyboard
VERSION_CODE=6
VERSION_NAME=1.0.5
MIN_SDK=21
TARGET_SDK=36
ANDROID_JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
KS=${KEYSTORE:-keystore/yangi-alifbo.jks}
KS_PASS_FILE=${KEYSTORE_PASS_FILE:-keystore/parol.txt}
OUT=build
SRC=app/src/main

rm -rf "$OUT" && mkdir -p "$OUT/gen" "$OUT/classes" ../dist

# 0) Mantiq testlari
mkdir -p "$OUT/test"
javac -encoding UTF-8 -d "$OUT/test" $SRC/java/uz/yangialifbo/keyboard/Engine.java \
      $SRC/java/uz/yangialifbo/keyboard/TypingLogic.java tests/TypingLogicTest.java
java -cp "$OUT/test" TypingLogicTest
javac -encoding UTF-8 -d "$OUT/test" $SRC/java/uz/yangialifbo/keyboard/Suggester.java tests/SuggesterTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT/test" SuggesterTest $SRC/assets/uz_words.txt
javac -encoding UTF-8 -d "$OUT/test" $SRC/java/uz/yangialifbo/keyboard/Engine.java $SRC/java/uz/yangialifbo/keyboard/Suggester.java \
      $SRC/java/uz/yangialifbo/keyboard/Blocklist.java $SRC/java/uz/yangialifbo/keyboard/PersonalWords.java \
      $SRC/java/uz/yangialifbo/keyboard/SecureFile.java tests/PersonalWordsTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT/test" uz.yangialifbo.keyboard.PersonalWordsTest $SRC/assets/uz_words.txt $SRC/assets/blocklist.txt
K=$SRC/java/uz/yangialifbo/keyboard
javac -encoding UTF-8 -d "$OUT/test" $K/Engine.java $K/Suggester.java $K/Blocklist.java $K/PersonalWords.java \
      $K/PersonalPhrases.java $K/NgramModel.java $K/SecureFile.java $K/Predictor.java $K/Corrector.java tests/PredictorTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT/test" uz.yangialifbo.keyboard.PredictorTest $SRC/assets/uz_words.txt $SRC/assets/uz_ngrams.txt $SRC/assets/blocklist.txt
javac -encoding UTF-8 -d "$OUT/test" $K/Engine.java $K/Suggester.java $K/Blocklist.java $K/PersonalWords.java \
      $K/PersonalPhrases.java $K/NgramModel.java $K/SecureFile.java $K/Predictor.java $K/Corrector.java tests/CorrectorTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT/test" uz.yangialifbo.keyboard.CorrectorTest $SRC/assets/uz_words.txt $SRC/assets/blocklist.txt
javac -encoding UTF-8 -d "$OUT/test" $K/EmojiData.java $K/EmojiRecents.java tests/EmojiTest.java
java -Dstdout.encoding=UTF-8 -cp "$OUT/test" uz.yangialifbo.keyboard.EmojiTest $SRC/assets/emoji.txt

# 1) Manifestga paket nomi va SDK versiyalarini qo'shamiz (Android Studio bularni build.gradle'dan oladi)
sed -e "s|<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">|<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\"$PKG\" android:versionCode=\"$VERSION_CODE\" android:versionName=\"$VERSION_NAME\">\n    <uses-sdk android:minSdkVersion=\"$MIN_SDK\" android:targetSdkVersion=\"$TARGET_SDK\" />|" \
    $SRC/AndroidManifest.xml > "$OUT/AndroidManifest.xml"

# 2) Resurslar
aapt package -f -m -J "$OUT/gen" -M "$OUT/AndroidManifest.xml" -S $SRC/res -A $SRC/assets -I "$ANDROID_JAR" \
     -F "$OUT/app.unsigned.apk"

# 3) Java -> class -> dex
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -Xlint:-options -nowarn \
      -d "$OUT/classes" $(find $SRC/java "$OUT/gen" -name '*.java')
dalvik-exchange --dex --min-sdk-version=$MIN_SDK --output="$OUT/classes.dex" "$OUT/classes"
(cd "$OUT" && aapt add -f app.unsigned.apk classes.dex >/dev/null)

# 4) Imzolash
if [ ! -f "$KS" ]; then
    echo ">> Imzo kaliti topilmadi — yangisini yaratamiz. UNI YO'QOTMANG: yangilanishlar faqat shu kalit bilan imzolanadi!"
    mkdir -p "$(dirname "$KS")"
    head -c 18 /dev/urandom | base64 | tr -d '/+=' > "$KS_PASS_FILE"
    keytool -genkeypair -keystore "$KS" -storepass "$(cat "$KS_PASS_FILE")" -keypass "$(cat "$KS_PASS_FILE")" \
        -alias yangialifbo -keyalg RSA -keysize 4096 -validity 10000 \
        -dname "CN=Yangi Alifbo, O=Yangi Alifbo, C=UZ" 2>/dev/null
fi
zipalign -f -p 4 "$OUT/app.unsigned.apk" "$OUT/app.aligned.apk"
APK=../dist/YangiAlifbo-Android-$VERSION_NAME.apk
apksigner sign --ks "$KS" --ks-pass "file:$KS_PASS_FILE" --ks-key-alias yangialifbo \
    --min-sdk-version $MIN_SDK --out "$APK" "$OUT/app.aligned.apk"
apksigner verify --min-sdk-version $MIN_SDK "$APK"

# 5) Xavfsizlik tekshiruvi: APK hech qanday ruxsat so'ramasligi shart
PERMS=$(aapt dump permissions "$APK" | grep -c "uses-permission" || true)
if [ "$PERMS" != "0" ]; then
    echo "XATO: APK ruxsat so'rayapti:"; aapt dump permissions "$APK"; exit 1
fi
echo "OK: ruxsatlar soni = 0 (Internet yo'q)"
ls -la "$APK"
