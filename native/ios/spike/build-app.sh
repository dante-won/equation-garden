#!/bin/sh
# Builds GardenSpike.app for the simulator: app_host.c + the Lean server, the data bundle and every recorded session.
# Run ../build-garden.sh and build-thread-host.sh first (same W). The data bundle comes from lean-exp2/garden/build/gardendata.
set -eu
W=${W:-$HOME/mylean-ios-build}; MIN=${IOS_MIN:-16.0}
HERE=$(cd "$(dirname "$0")" && pwd); REPO="$HERE/../../.."
SDK=iphonesimulator; TARGET="arm64-apple-ios$MIN-simulator"
SYSROOT=$(xcrun --sdk "$SDK" --show-sdk-path); CC=$(xcrun --sdk "$SDK" -f clang); CXX=$(xcrun --sdk "$SDK" -f clang++)
RT="$W/sim/lean"; PREFIX="$W/sim/prefix"; OUT="$W/sim/out"; APP="$OUT/GardenSpike.app"
rm -rf "$APP"; mkdir -p "$APP/sessions/golden" "$APP/sessions/recordings"
"$CC" -c -target "$TARGET" -isysroot "$SYSROOT" -O2 -o "$OUT/app_host.o" "$HERE/app_host.c"
OBJS=$(ls "$OUT"/garden/*.o | grep -v '/Main\.o$')
# shellcheck disable=SC2086
"$CXX" -target "$TARGET" -isysroot "$SYSROOT" -o "$APP/GardenSpike" "$OUT/app_host.o" $OBJS \
  "$RT/lib/lean/libleancpp.a" "$OUT/libLean.a" "$OUT/libStd.a" "$OUT/libInit.a" "$RT/lib/lean/libleanrt.a" \
  "$PREFIX/lib/libuv.a" "$PREFIX/lib/libgmp.a" "$PREFIX/lib/libssl.a" "$PREFIX/lib/libcrypto.a" \
  -Wl,-export_dynamic
# What a release build may do: remove local symbols only. Removing all symbols breaks the server
# (it finds compiled declarations by name).
xcrun strip -x "$APP/GardenSpike"
cp -R "$REPO/lean-exp2/garden/build/gardendata" "$APP/gardendata"
cp -R "$REPO/protocol/golden/recorded" "$APP/sessions/golden/recorded"
cp -R "$REPO/protocol/recordings/stages" "$APP/sessions/recordings/stages"
cat > "$APP/Info.plist" <<PLIST
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
  <key>CFBundleIdentifier</key><string>org.comseung.mylean.spike</string>
  <key>CFBundleExecutable</key><string>GardenSpike</string>
  <key>CFBundleName</key><string>GardenSpike</string>
  <key>CFBundlePackageType</key><string>APPL</string>
  <key>CFBundleVersion</key><string>1</string>
  <key>CFBundleShortVersionString</key><string>0.1</string>
  <key>MinimumOSVersion</key><string>$MIN</string>
  <key>LSRequiresIPhoneOS</key><true/>
  <key>UIDeviceFamily</key><array><integer>1</integer></array>
  <key>CFBundleSupportedPlatforms</key><array><string>iPhoneSimulator</string></array>
</dict></plist>
PLIST
codesign -s - --force "$APP" >/dev/null 2>&1
du -sh "$APP"; ls -l "$APP/GardenSpike"
