#!/usr/bin/env bash
# Builds a signed X-Lunar APK. Needs: JDK 21+, Android SDK (ANDROID_HOME), Node 18+.
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK folder (Android Studio installs one)}"
command -v java >/dev/null || { echo "Install JDK 21+"; exit 1; }

npm ci
npx cap sync android

KS="$PWD/xlunar-release.jks"
if [ ! -f "$KS" ]; then
  PASS="${XL_PASS:-$(head -c 18 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 20)}"
  keytool -genkeypair -keystore "$KS" -alias xlunar -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$PASS" -keypass "$PASS" -dname "CN=X-Lunar, O=X-Lunar, C=US"
  echo "$PASS" > xlunar-release.pass
  echo ">>> Created keystore xlunar-release.jks + xlunar-release.pass. BACK THEM UP: losing them blocks future updates."
fi
PASS="$(cat xlunar-release.pass)"

cd android
./gradlew --no-daemon assembleRelease \
  -PXL_STORE="$KS" -PXL_STORE_PASS="$PASS" -PXL_KEY_ALIAS=xlunar -PXL_KEY_PASS="$PASS"

APK=app/build/outputs/apk/release/app-release.apk
APKSIGNER="$(ls -d "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -1)"
"$APKSIGNER" verify --verbose "$APK" | head -5
cp "$APK" ../X-Lunar-32.apk
echo "Done: $(cd .. && pwd)/X-Lunar-32.apk"
