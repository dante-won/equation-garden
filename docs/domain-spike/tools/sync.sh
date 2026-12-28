#!/bin/bash
# copies the spike sources into the scratch clone and builds them
set -e
source ~/.elan/env
SRC="$(cd "$(dirname "$0")/.." && pwd)"
G=~/domain-spike/lean-exp2/garden
mkdir -p $G/Garden/Spike
cp $SRC/Spike/*.lean $G/Garden/Spike/
cd $G
for m in "$@"; do lake build Garden.Spike.$m 2>&1 | grep -v "^✔\|^Build completed" | head -${LINES_MAX:-60}; done
