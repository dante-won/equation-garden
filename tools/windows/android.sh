#!/bin/bash
# builds libgarden.so for arm64 (repo script) and x86_64 (emulator-only variant), copies into the app
set -eu
source ~/.elan/env
W=$HOME/mylean-build433; R=${GARDEN_REPO:-$(cd "$(dirname "$0")/../.." && pwd)}; G=$R/lean-exp2/garden
export NDK=$W/android-ndk-r27
B=$W/lean ART=$W/lib/lean PREFIX=$W/prefix SSL=$W/openssl-openssl-3.5.4 APP=$R sh $G/tools/build-android.sh > ~/android-arm64.log 2>&1
echo arm64 ok
sed -e 's/aarch64-linux-android29/x86_64-linux-android29/g' -e 's#build/android"#build/android-x86_64"#' -e 's#jniLibs/arm64-v8a#jniLibs/x86_64#g' $G/tools/build-android.sh > $G/tools/.build-android-x86_64.sh
X=$W/x86_64
B=$X/lean ART=$X/lib/lean PREFIX=$X/prefix SSL=$X/openssl-openssl-3.5.4 APP=$R sh $G/tools/.build-android-x86_64.sh > ~/android-x86_64.log 2>&1
rm $G/tools/.build-android-x86_64.sh
echo x86_64 ok
file $R/app/src/main/jniLibs/*/libgarden.so; ls -l $R/app/src/main/assets/gardendata.zip
cd $R && grep -q '"x86_64"' app/build.gradle.kts || sed -i 's/abiFilters += "arm64-v8a"/abiFilters += listOf("arm64-v8a", "x86_64")/' app/build.gradle.kts
git status -s
