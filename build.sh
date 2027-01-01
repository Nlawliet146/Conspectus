#!/usr/bin/env bash
# Builds the app without Android Studio, using Ubuntu packages and one jar from Maven Central:
#   apt install aapt dalvik-exchange zipalign apksigner openjdk-21-jdk-headless
#   ANDROID_JAR = org.robolectric:android-all:14-robolectric-10818077
#   (Ubuntu's aapt cannot read the resource table in the Android 15 jar.)
# KEYSTORE and KEYSTORE_PASS sign the app. Keep them out of the repository.
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?path to the Android framework jar}" "${KEYSTORE:?}" "${KEYSTORE_PASS:?}"
export KEYSTORE_PASS
B=build; M=app/src/main
rm -rf $B; mkdir -p $B/gen $B/classes
aapt package -f -m -J $B/gen -M $M/AndroidManifest.xml -S $M/res -I "$ANDROID_JAR" -F $B/raw.apk
javac -nowarn -Xlint:-options --release 8 -encoding UTF-8 -classpath "$ANDROID_JAR" -d $B/classes \
  $(find $M/java $B/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=$B/classes.dex $B/classes
(cd $B && aapt add raw.apk classes.dex >/dev/null)
zipalign -f -p 4 $B/raw.apk $B/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASS --min-sdk-version 26 --out $B/conspectus.apk $B/aligned.apk
apksigner verify --min-sdk-version 26 $B/conspectus.apk
ls -l $B/conspectus.apk
