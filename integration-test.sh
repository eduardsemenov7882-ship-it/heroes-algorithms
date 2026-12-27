#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
PROJECT_DIR="$(pwd)"
GAME_DIR="$(cd "${1:-../heroes}" && pwd)"
GAME_JAR="$GAME_DIR/Heroes Battle-1.0.0.jar"
test -f "$GAME_JAR" || { echo "Не найден игровой JAR: $GAME_JAR"; exit 1; }
test -f "$GAME_DIR/jars/obf.jar"
mkdir -p build/integration
if command -v javac >/dev/null 2>&1; then
  compile=(javac --release 17)
else
  compile=(java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17)
fi
"${compile[@]}" -encoding UTF-8 -cp "$GAME_JAR" -d build/integration integration/GameIntegrationTest.java
cd "$GAME_DIR"
java -cp "$GAME_JAR:$PROJECT_DIR/build/integration" GameIntegrationTest
