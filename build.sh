#!/usr/bin/env bash
# Builds Notification Shade Widget without Gradle: aapt (resources), javac, dx, zipalign, apksigner.
# Needs SIGN_KS, SIGN_PASS and SIGN_ALIAS environment variables (the release keystore is not in this repository).
set -euo pipefail
cd "$(dirname "$0")"

RES_JAR=/opt/asdk/android-34.jar   # resource linking (newest the packaged aapt can read)
API_JAR=/opt/asdk/android-37.jar   # Java compile target (Android 17 APIs)
OUT=build
rm -rf "$OUT"; mkdir -p "$OUT/gen" "$OUT/classes"

echo "== resources"
aapt package -f -m -J "$OUT/gen" -M AndroidManifest.xml -S res -I "$RES_JAR" \
     --auto-add-overlay -F "$OUT/unsigned.apk"

echo "== javac"
javac -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 \
      -bootclasspath "$API_JAR" -d "$OUT/classes" \
      $(find src "$OUT/gen" -name '*.java')

echo "== dex"
dalvik-exchange --dex --min-sdk-version=26 --output="$OUT/classes.dex" "$OUT/classes"

echo "== package"
( cd "$OUT" && aapt add unsigned.apk classes.dex >/dev/null )
zipalign -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "== sign"
: "${SIGN_KS:?set SIGN_KS to the release keystore}" "${SIGN_PASS:?}" "${SIGN_ALIAS:?}"
VERSION=$(grep -o 'versionName="[^"]*' AndroidManifest.xml | cut -d'"' -f2)
APK="$OUT/NotificationShadeWidget-$VERSION.apk"
apksigner sign --ks "$SIGN_KS" --ks-pass "pass:$SIGN_PASS" --key-pass "pass:$SIGN_PASS" \
    --ks-key-alias "$SIGN_ALIAS" --min-sdk-version 34 --out "$APK" "$OUT/aligned.apk"
apksigner verify --verbose "$APK" | head -5
ls -la "$APK"
