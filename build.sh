#!/bin/bash
# Pasa las pruebas y genera build/calculadora.apk.
# Requisitos (Ubuntu/Debian):
#   sudo apt install default-jdk-headless aapt zipalign apksigner dalvik-exchange libandroid-23-java
set -euo pipefail
cd "$(dirname "$0")"

SDK=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
KEYSTORE=${KEYSTORE:-calculadora.keystore}
SRC=app/src/main

rm -rf build
mkdir -p build/gen build/classes build/test

# La lógica no depende de Android, así que se prueba en Java normal.
javac -encoding UTF-8 -d build/test \
    $SRC/java/com/marcanike/calculadora/{Evaluator,Calculator,Formatter,History}.java \
    app/src/test/java/com/marcanike/calculadora/*.java
java -cp build/test com.marcanike.calculadora.CalculatorTest

aapt package -f -M $SRC/AndroidManifest.xml -S $SRC/res -I "$SDK" -J build/gen -F build/unaligned.apk
javac -encoding UTF-8 -Xlint:-options -source 8 -target 8 -bootclasspath "$SDK" -d build/classes \
    $(find $SRC/java build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
(cd build && aapt add unaligned.apk classes.dex > /dev/null)
zipalign -f 4 build/unaligned.apk build/calculadora.apk

# Android solo deja actualizar la app si se firma siempre con la misma clave: guárdala.
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -alias calculadora \
        -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Calculadora
fi
apksigner sign --ks "$KEYSTORE" --ks-pass pass:android build/calculadora.apk
apksigner verify build/calculadora.apk
echo "Listo: build/calculadora.apk"
