#!/bin/bash
# Builds build/android/scpcb.apk. Needs blitzpath, ANDROID_HOME, ANDROID_NDK_HOME and a JDK in PATH.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${blitzpath:?is not set}" "${ANDROID_HOME:?is not set}" "${ANDROID_NDK_HOME:?is not set}"

tools=$ANDROID_HOME/build-tools/${BUILD_TOOLS:-35.0.1}
jar=$ANDROID_HOME/platforms/android-${COMPILE_SDK:-35}/android.jar
engine=$blitzpath/bin/arm64-v8a-android-28
keystore=${KEYSTORE:-$HOME/.android/debug.keystore}
out=build/android
apk=$out/unsigned.apk

rm -rf "$out"
mkdir -p "$out/assets" "$out/lib/arm64-v8a" "$out/res/drawable"

"$blitzpath/bin/blitzcc" -target android -c -o "$out/lib/arm64-v8a/libmain.so" Main.bb
"$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" --strip-unneeded "$out/lib/arm64-v8a/libmain.so"
"$tools/d8" --release --min-api 28 --lib "$jar" --output "$out" "$engine/lib/SDL.jar" "$engine/lib/Runtime.jar"
python3 android/pack.py "$out/assets"

cp -r android/res "$out"
cp android/icon.png "$out/res/drawable/icon.png"
"$tools/aapt2" compile --dir "$out/res" -o "$out/res.zip"
"$tools/aapt2" link -o "$apk" -I "$jar" --manifest android/AndroidManifest.xml -A "$out/assets" -0 zip "$out/res.zip"
(cd "$out" && zip -q -0 unsigned.apk classes.dex lib/arm64-v8a/libmain.so)
"$tools/zipalign" -f -P 16 4 "$apk" "$out/scpcb.apk"

if [ ! -f "$keystore" ]; then
  mkdir -p "$(dirname "$keystore")"
  keytool -genkeypair -keystore "$keystore" -storepass android -keypass android -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
fi
"$tools/apksigner" sign --ks "$keystore" --ks-pass "pass:${KEYSTORE_PASS:-android}" "$out/scpcb.apk"
"$tools/apksigner" verify "$out/scpcb.apk"
rm -f "$apk"
ls -lh "$out/scpcb.apk"
