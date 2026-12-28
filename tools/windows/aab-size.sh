#!/bin/bash
# Prints the download size of a release AAB for an arm64 phone, the way Play counts it
# (compressed size of the APKs one device receives).
#
#   bash tools/windows/aab-size.sh app/build/outputs/bundle/release/app-release.aab
#
# bundletool is not installed separately: the Android Gradle plugin already downloaded it,
# so it is run from the Gradle cache. Run a Gradle build once before this.
set -eu
AAB=${1:?usage: aab-size.sh <app-release.aab>}
SDK=${ANDROID_HOME:-$HOME/android-sdk}
AAPT2=$(ls "$SDK"/build-tools/*/aapt2 | sort -V | tail -1)
F=$HOME/.gradle/caches/modules-2/files-2.1
CP=""
for g in com.android.tools.build/bundletool com.android.tools.build/aapt2-proto com.google.protobuf/protobuf-java \
         com.google.protobuf/protobuf-java-util com.google.guava/guava com.google.guava/failureaccess \
         com.google.dagger/dagger javax.inject/javax.inject com.google.auto.value/auto-value-annotations \
         com.google.errorprone/error_prone_annotations com.google.code.gson/gson com.android.tools.build/apksig \
         com.android.tools.build/apkzlib com.android/zipflinger org.bitbucket.b_c/jose4j org.slf4j/slf4j-api \
         com.google.jimfs/jimfs com.android.tools.build/builder-model com.android.tools.build/aaptcompiler; do
  [ -d "$F/$g" ] || { echo "not in the Gradle cache: $g (run a Gradle build first)" >&2; exit 1; }
  v=$(ls "$F/$g" | sort -V | tail -1)
  CP="$CP$(find "$F/$g/$v" -name '*.jar' ! -name '*sources*' | head -1):"
done
BT="java -cp $CP com.android.tools.build.bundletool.BundleToolMain"
T=$(mktemp -d)
trap 'rm -rf "$T"' EXIT
echo "bundletool $($BT version)"
ls -l "$AAB" | awk '{print "aab bytes: " $5}'
# The split APKs are signed with the debug key here. That is fine for measuring; nothing from $T is shipped.
$BT build-apks --bundle="$AAB" --output="$T/app.apks" --aapt2="$AAPT2" > /dev/null
echo '{"supportedAbis":["arm64-v8a"],"supportedLocales":["ko-KR"],"screenDensity":420,"sdkVersion":34}' > "$T/phone.json"
echo "download size, arm64 phone (ko, 420dpi, API 34), bytes:"
$BT get-size total --apks="$T/app.apks" --device-spec="$T/phone.json"
echo "download size by ABI and SDK, bytes:"
$BT get-size total --apks="$T/app.apks" --dimensions=ABI,SDK
