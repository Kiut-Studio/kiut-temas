#!/bin/sh
# Compila el APK sin Gradle. En Ubuntu:
#   apt install aapt apksigner dalvik-exchange zipalign android-sdk-platform-23
# Uso: KEYSTORE=/ruta/kiut.jks KEYPASS=clave VERSION=1 ./build.sh
set -e
cd "$(dirname "$0")"
: "${KEYSTORE:?falta KEYSTORE}" "${KEYPASS:?falta KEYPASS}"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build && mkdir -p build/classes
aapt2 compile --dir res -o build/res.zip
aapt2 link --java build/gen -o build/base.apk -I $JAR --manifest AndroidManifest.xml -A assets \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code "${VERSION:-1}" --version-name "0.${VERSION:-1}" build/res.zip
# No usar lambdas ni referencias a métodos: dalvik-exchange no las convierte y la app se cerraría.
javac -nowarn --release 8 -cp $JAR -d build/classes src/com/kiutstudio/temas/*.java build/gen/com/kiutstudio/temas/R.java
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
(cd build && zip -q base.apk classes.dex)
zipalign -f 4 build/base.apk build/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYPASS --out build/kiut-temas.apk build/aligned.apk
echo "Listo: build/kiut-temas.apk"
