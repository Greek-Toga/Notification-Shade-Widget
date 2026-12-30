#!/usr/bin/env bash
# Builds Notification Shade Widget without Gradle: aapt (resources), javac, dx, zipalign, apksigner.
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
VERSION=$(grep -o 'versionName="[^"]*' AndroidManifest.xml | cut -d'"' -f2)
APK="$OUT/NotificationShadeWidget-$VERSION.apk"
KS=release.keystore
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass notificationshadewidget -keypass notificationshadewidget \
          -alias notificationshadewidget -keyalg RSA -keysize 2048 -validity 10000 \
          -dname "CN=Notification Shade Widget" >/dev/null 2>&1
fi
apksigner sign --ks "$KS" --ks-pass pass:notificationshadewidget --key-pass pass:notificationshadewidget \
          --min-sdk-version 34 --out "$APK" "$OUT/aligned.apk"
apksigner verify --verbose "$APK" | head -5
ls -la "$APK"
