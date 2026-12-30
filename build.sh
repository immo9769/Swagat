#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
CODE="${VERSION_CODE:-1}"
rm -rf build && mkdir -p build/gen build/classes
aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/u.apk -I "$JAR" --manifest AndroidManifest.xml --java build/gen -A assets --version-code "$CODE" --version-name "1.0.$CODE" build/res.zip
javac -nowarn -source 8 -target 8 -encoding utf-8 -bootclasspath "$JAR" -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --output=build/classes.dex build/classes
(cd build && zip -q u.apk classes.dex)
zipalign -f -p 4 build/u.apk build/a.apk
apksigner sign --ks keystore/swagat.p12 --ks-key-alias swagat --ks-pass pass:swagat123 --key-pass pass:swagat123 --out build/Swagat.apk build/a.apk
apksigner verify build/Swagat.apk
echo "OK: build/Swagat.apk"
