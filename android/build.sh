#!/bin/bash
# Gera revista-b2b.apk (WebView que abre o site do GitHub Pages). Uso: bash build.sh
set -e
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}"; BT="$SDK/build-tools/34.0.0"; JAR="$SDK/platforms/android-34/android.jar"
JH="/c/Program Files/Eclipse Adoptium/jdk-17.0.20.101-hotspot/bin"
rm -rf build && mkdir -p build/gen build/cls build/res
"$BT/aapt2.exe" compile --dir res -o build/res.zip
"$BT/aapt2.exe" link -o build/base.apk -I "$JAR" --manifest AndroidManifest.xml --java build/gen build/res.zip --min-sdk-version 24 --target-sdk-version 34 --version-code 1 --version-name 1.0
"$JH/javac.exe" --release 8 -nowarn -cp "$JAR" -d build/cls build/gen/br/com/b2btech/revista/R.java src/br/com/b2btech/revista/MainActivity.java
"$BT/d8.bat" --release --min-api 24 --lib "$JAR" --output build build/cls/br/com/b2btech/revista/*.class
cp build/base.apk build/app.apk
(cd build && "$JH/jar.exe" uf app.apk classes.dex)
"$BT/zipalign.exe" -f 4 build/app.apk build/aligned.apk
[ -f revista.keystore ] || "$JH/keytool.exe" -genkeypair -keystore revista.keystore -storepass revista123 -keypass revista123 -alias revista -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Revista B2B" 
"$BT/apksigner.bat" sign --ks revista.keystore --ks-pass pass:revista123 --key-pass pass:revista123 --out revista-b2b.apk build/aligned.apk
"$BT/apksigner.bat" verify revista-b2b.apk && ls -la revista-b2b.apk
