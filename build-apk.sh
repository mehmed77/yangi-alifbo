#!/bin/sh
# APK'ni Gradle'siz yig'ish (Ubuntu: apt install android-sdk android-sdk-platform-23 apksigner zipalign aapt dalvik-exchange)
# Play Market uchun esa loyihani Android Studio'da oching va AAB yarating.
set -e
cd "$(dirname "$0")"

PKG=uz.yangialifbo.keyboard          # Java paketi (manifestdagi .AlifboIME va R shu paketda)
APP_ID=uz.yangialifbo.ime            # Play'dagi ilova ID (D-062: uz.yangialifbo.keyboard Play'da band)
VERSION_CODE=22
VERSION_NAME=2.0.2
MIN_SDK=21
TARGET_SDK=36
ANDROID_JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
KS=${KEYSTORE:-keystore/yangi-alifbo.jks}
KS_PASS_FILE=${KEYSTORE_PASS_FILE:-keystore/parol.txt}
OUT=build
SRC=app/src/main

rm -rf "$OUT" && mkdir -p "$OUT/gen" "$OUT/classes" ../dist

# 0) Mantiq testlari (birorta o'tmasa — yig'ish to'xtaydi)
sh tools/run_tests.sh "$OUT/test"

# 1) Manifestga paket nomi va SDK versiyalarini qo'shamiz (Android Studio bularni build.gradle'dan oladi)
sed -e "s|<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">|<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\"$PKG\" android:versionCode=\"$VERSION_CODE\" android:versionName=\"$VERSION_NAME\">\n    <uses-sdk android:minSdkVersion=\"$MIN_SDK\" android:targetSdkVersion=\"$TARGET_SDK\" />|" \
    $SRC/AndroidManifest.xml > "$OUT/AndroidManifest.xml"

# 2) Resurslar
aapt package -f -m -J "$OUT/gen" -M "$OUT/AndroidManifest.xml" -S $SRC/res -A $SRC/assets -I "$ANDROID_JAR" \
     --rename-manifest-package "$APP_ID" -F "$OUT/app.unsigned.apk"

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
