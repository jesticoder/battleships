#!/usr/bin/env bash
# Runs the built app. Run ./build.sh first.
set -euo pipefail

cd "$(dirname "$0")"

if [ ! -d out ]; then
  echo "out/ not found, building first..."
  ./build.sh
fi

java -cp out com.battleships.Main
