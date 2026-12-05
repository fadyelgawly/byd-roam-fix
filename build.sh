#!/bin/bash
# Builds RoamFix.apk using Ubuntu packages: aapt apksigner dalvik-exchange zipalign android-sdk-platform-23
set -e
cd "$(dirname "$0")"
AJ=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build && mkdir -p build/gen build/classes
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I "$AJ" -F build/unsigned.apk
javac --release 8 -nowarn -cp "$AJ" -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --output=build/classes.dex build/classes
(cd build && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f 4 build/unsigned.apk build/aligned.apk
[ -f roamfix.keystore ] || keytool -genkeypair -keystore roamfix.keystore -storepass roamfix -keypass roamfix \
  -alias roamfix -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=RoamFix" >/dev/null 2>&1
apksigner sign --ks roamfix.keystore --ks-pass pass:roamfix --key-pass pass:roamfix --out RoamFix.apk build/aligned.apk
apksigner verify -v RoamFix.apk | head -4
