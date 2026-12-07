#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$PROJECT_DIR"

ANDROID_JAR="${ANDROID_JAR:-$HOME/.android-sdk/platforms/android-34/android.jar}"
if [ ! -f "$ANDROID_JAR" ]; then
    echo "Error: android.jar not found at $ANDROID_JAR" >&2
    exit 1
fi

BUILD_DIR="$PROJECT_DIR/build"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$BUILD_DIR/test-classes"

echo "[1/7] Running pure-Java unit tests..."
mapfile -t LOGIC_FILES < <(find "$PROJECT_DIR/src/com/antigem/rajexamtracker/logic" "$PROJECT_DIR/src/com/antigem/rajexamtracker/model" -name '*.java')
mapfile -t TEST_FILES < <(find "$PROJECT_DIR/test" -name '*.java')
javac -encoding UTF-8 -source 1.8 -target 1.8 -d "$BUILD_DIR/test-classes" "${LOGIC_FILES[@]}" "${TEST_FILES[@]}"
java -cp "$BUILD_DIR/test-classes" com.antigem.rajexamtracker.logic.LogicTest

echo "[2/7] Compiling resources with aapt2..."
aapt2 compile --dir "$PROJECT_DIR/res" -o "$BUILD_DIR/res.zip"

echo "[3/7] Linking resources and generating R.java..."
aapt2 link \
    -I "$ANDROID_JAR" \
    --manifest "$PROJECT_DIR/AndroidManifest.xml" \
    --java "$BUILD_DIR/gen" \
    --min-sdk-version 24 \
    --target-sdk-version 34 \
    --auto-add-overlay \
    -o "$BUILD_DIR/app-res.apk" \
    "$BUILD_DIR/res.zip"

echo "[4/7] Compiling Java sources..."
mapfile -t JAVA_FILES < <(find "$PROJECT_DIR/src" "$BUILD_DIR/gen" -name '*.java')
javac \
    -encoding UTF-8 \
    -source 1.8 \
    -target 1.8 \
    -bootclasspath "$ANDROID_JAR" \
    -d "$BUILD_DIR/classes" \
    "${JAVA_FILES[@]}"

echo "[5/7] Converting bytecode to DEX with d8..."
mapfile -t CLASS_FILES < <(find "$BUILD_DIR/classes" -name '*.class')
d8 \
    --lib "$ANDROID_JAR" \
    --min-api 24 \
    --output "$BUILD_DIR/dex" \
    "${CLASS_FILES[@]}"

echo "[6/7] Packaging and 4-byte aligning APK..."
cp "$BUILD_DIR/app-res.apk" "$BUILD_DIR/app-unaligned.apk"
(cd "$BUILD_DIR/dex" && zip -q -j "$BUILD_DIR/app-unaligned.apk" classes.dex)
python3 "$PROJECT_DIR/align_apk.py" "$BUILD_DIR/app-unaligned.apk" "$BUILD_DIR/app-aligned.apk"

echo "[7/7] Signing and verifying APK..."
KEYSTORE_DIR="$PROJECT_DIR/keystore"
KEYSTORE="$KEYSTORE_DIR/debug.keystore"
mkdir -p "$KEYSTORE_DIR"
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -storepass android \
        -alias androiddebugkey \
        -keypass android \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi

OUT_APK="$PROJECT_DIR/studyecho-v1.2.apk"
apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias androiddebugkey \
    --ks-pass pass:android \
    --key-pass pass:android \
    --out "$OUT_APK" \
    "$BUILD_DIR/app-aligned.apk"

chmod 644 "$OUT_APK"
apksigner verify --verbose "$OUT_APK"
aapt2 dump badging "$OUT_APK" | head -n 25
ls -lh "$OUT_APK"
echo "Build succeeded: $OUT_APK"
