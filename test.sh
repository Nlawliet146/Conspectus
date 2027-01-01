#!/usr/bin/env bash
# Runs the logic tests on a plain JVM. JUNIT = junit-4.13.2.jar:hamcrest-core-1.3.jar, ANDROID_JAR as in build.sh.
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?}" "${JUNIT:?}"
OUT=build/test; rm -rf $OUT; mkdir -p $OUT
CP="$JUNIT:$ANDROID_JAR"; J=app/src/main/java/app/conspectus
javac -nowarn -encoding UTF-8 -d $OUT -cp "$CP" $J/sorting/*.java $J/instagram/*.java $J/reels/Reel.java $J/reels/ReelRepository.java \
  $J/reels/ReelFiler.java $(find app/src/test -name '*.java')
java -cp "$OUT:$CP" org.junit.runner.JUnitCore $(cd app/src/test/java && find . -name '*Test.java' | sed 's#^\./##;s#\.java$##;s#/#.#g')
