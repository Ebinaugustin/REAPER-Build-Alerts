#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to an Android SDK with platform 36 and build-tools 35.0.0}"
: "${JAVA_HOME:?Set JAVA_HOME to JDK 17}"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_HOME/build-tools/35.0.0"; ANDROID="$ANDROID_HOME/platforms/android-36/android.jar"
OUT="$PWD/out"; mkdir -p "$OUT"; TMP=$(mktemp -d "$OUT/build.XXXXXX"); trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP"/{generated,classes,dex,res/drawable,res/raw}
cp app_icon.xml ic_bell.xml "$TMP/res/drawable/"
cp tone_candidate.wav tone_official.wav tone_prerelease.wav "$TMP/res/raw/"
"$BT/aapt2" compile --dir "$TMP/res" -o "$TMP/resources.zip"
"$BT/aapt2" link -I "$ANDROID" --manifest AndroidManifest.xml --java "$TMP/generated" -o "$TMP/resources.apk" "$TMP/resources.zip"
printf '%s\n' Catalog.java MainActivity.java Watch.java WatchJob.java > "$TMP/sources"
find "$TMP/generated" -name '*.java' -print | sort >> "$TMP/sources"
javac --release 8 -Xlint:-options -classpath "$ANDROID" -encoding UTF-8 -d "$TMP/classes" @"$TMP/sources"
(cd "$TMP/classes" && jar cf "$TMP/classes.jar" .)
"$BT/d8" --release --min-api 26 --lib "$ANDROID" --output "$TMP/dex" "$TMP/classes.jar"
cp "$TMP/resources.apk" "$TMP/unsigned.apk"
(cd "$TMP/dex" && zip -q -0 "$TMP/unsigned.apk" classes.dex)
"$BT/zipalign" -f -p 4 "$TMP/unsigned.apk" "$TMP/aligned.apk"
if [[ -n "${ALERTS_KEYSTORE:-}" ]]; then
  : "${ALERTS_STOREPASS:?Set ALERTS_STOREPASS when using an existing signing key}"
  : "${ALERTS_KEY_ALIAS:?Set ALERTS_KEY_ALIAS}"
  "$BT/apksigner" sign --ks "$ALERTS_KEYSTORE" --ks-key-alias "$ALERTS_KEY_ALIAS" --ks-pass env:ALERTS_STOREPASS --out "$OUT/REAPER-Build-Alerts.apk" "$TMP/aligned.apk"
else
  cp "$TMP/aligned.apk" "$OUT/REAPER-Build-Alerts-unsigned.apk"
fi
