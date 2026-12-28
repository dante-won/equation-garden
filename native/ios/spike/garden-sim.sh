#!/bin/sh
# Runs the iOS simulator build of garden-server inside the booted simulator, with stdin/stdout attached.
W=${W:-$HOME/mylean-ios-build}
exec xcrun simctl spawn "${GARDEN_SIM:-booted}" "$W/sim/out/${GARDEN_BIN:-garden-server}" \
  --root "$GARDEN_DATA" --content-version "$GARDEN_CV" "$@"
