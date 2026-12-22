#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="/home/antigravity/PixelThemeStudio"
SDK="/opt/android-sdk"
BUILD_TOOLS="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
RES_DIR="$PROJECT_DIR/app/src/main/res"
JAVA_DIR="$PROJECT_DIR/app/src/main/java"
MANIFEST="$PROJECT_DIR/app/src/main/AndroidManifest.xml"
OUT="$PROJECT_DIR/build"

rm -rf "$OUT"
mkdir -p "$OUT/compiled_res" "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "1) Compiling Android resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile --dir "$RES_DIR" -o "$OUT/compiled_res/res.zip"

echo "2) Linking resources & generating R.java..."
"$BUILD_TOOLS/aapt2" link \
  -I "$PLATFORM" \
  --manifest "$MANIFEST" \
  --java "$OUT/gen" \
  --auto-add-overlay \
  -o "$OUT/app-unsigned.apk" \
  "$OUT/compiled_res/res.zip"

echo "3) Compiling Java sources..."
find "$JAVA_DIR" "$OUT/gen" -name "*.java" > "$OUT/sources.txt"
javac --release 11 -classpath "$PLATFORM" -d "$OUT/classes" @"$OUT/sources.txt"

echo "4) Converting classes to DEX with d8..."
find "$OUT/classes" -name "*.class" > "$OUT/classes.txt"
"$BUILD_TOOLS/d8" --lib "$PLATFORM" --output "$OUT/dex" @"$OUT/classes.txt"

echo "5) Packaging classes.dex into APK..."
cp "$OUT/app-unsigned.apk" "$OUT/app-dex.apk"
(cd "$OUT/dex" && zip -u "$OUT/app-dex.apk" classes.dex)

echo "6) Aligning APK with zipalign..."
"$BUILD_TOOLS/zipalign" -f -p 4 "$OUT/app-dex.apk" "$OUT/app-aligned.apk"

echo "7) Creating debug keystore (if needed) & signing APK..."
KEYSTORE="$PROJECT_DIR/debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v -keystore "$KEYSTORE" -storepass android -alias androiddebugkey \
    -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=PixelThemeStudio,O=Pixel10a,C=IN" >/dev/null 2>&1
fi

FINAL_APK="$PROJECT_DIR/PixelThemeStudio-pixel10a.apk"
"$BUILD_TOOLS/apksigner" sign \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out "$FINAL_APK" \
  "$OUT/app-aligned.apk"

echo "8) Verifying APK signature..."
"$BUILD_TOOLS/apksigner" verify --verbose "$FINAL_APK" | head -n 10
ls -lh "$FINAL_APK"
echo "BUILD SUCCESSFUL: $FINAL_APK"
