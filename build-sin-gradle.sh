#!/usr/bin/env bash
# Compila el APK sin Gradle ni Android Studio.
# Necesita: JDK 17+, aapt2, un android.jar (API 34) y d8 (R8). Ver README.
#   ANDROID_JAR=/ruta/android.jar AAPT2=/ruta/aapt2 D8_JAR=/ruta/r8.jar ./build-sin-gradle.sh
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?define ANDROID_JAR}" "${AAPT2:?define AAPT2}" "${D8_JAR:?define D8_JAR}"
SRC=app/src/main
OUT=build-cli
rm -rf "$OUT" && mkdir -p "$OUT"/{res,gen,classes,dex}

# El manifiesto no lleva "package" (AGP 8 lo exige así); aapt2 sí lo necesita.
sed 's|<manifest |<manifest package="org.retrolcd.launcher" |' "$SRC/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$AAPT2" compile --dir "$SRC/res" -o "$OUT/res/res.zip"
"$AAPT2" link -o "$OUT/base.apk" -I "$ANDROID_JAR" --manifest "$OUT/AndroidManifest.xml" \
  -A "$SRC/assets" --java "$OUT/gen" --min-sdk-version 23 --target-sdk-version 34 \
  --version-code 1 --version-name 1.0 "$OUT/res/res.zip"

find "$SRC/java" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac --release 8 -Xlint:-options -classpath "$ANDROID_JAR" -encoding UTF-8 \
  -d "$OUT/classes" @"$OUT/sources.txt"

java -cp "$D8_JAR" com.android.tools.r8.D8 --release --min-api 23 --lib "$ANDROID_JAR" ${JAVA_HOME:+--lib "$JAVA_HOME"} \
  --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

cp "$OUT/base.apk" "$OUT/app-unsigned.apk"
(cd "$OUT/dex" && zip -q -j ../app-unsigned.apk classes.dex)
echo "APK sin firmar: $OUT/app-unsigned.apk"
echo "Firma con apksigner (o uber-apk-signer) antes de instalar."
