#!/usr/bin/env bash
# Compiles the project with plain javac, targeting Java 17 bytecode.
set -euo pipefail

cd "$(dirname "$0")"

SRC_DIR="src/main/java"
OUT_DIR="out"

rm -rf "$OUT_DIR"
mkdir -p "$OUT_DIR"

find "$SRC_DIR" -name '*.java' -print0 \
  | xargs -0 javac --release 17 -d "$OUT_DIR" -encoding UTF-8

echo "Build OK -> $OUT_DIR"
