#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
LIB=libs/heroes_task_lib-1.0-SNAPSHOT.jar
rm -rf build/classes build/test-classes
mkdir -p build/classes build/test-classes
# JDK 17+ для сборки; JDK 21 рекомендуется для игры.
if command -v javac >/dev/null 2>&1; then
  compile=(javac --release 17)
else
  compile=(java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17)
fi
"${compile[@]}" -encoding UTF-8 -cp "$LIB" -d build/classes src/programs/*.java
"${compile[@]}" -encoding UTF-8 -cp "$LIB:build/classes" -d build/test-classes tests/AlgorithmTests.java
java -cp "$LIB:build/classes:build/test-classes" AlgorithmTests
if command -v jar >/dev/null 2>&1; then
  jar --create --file build/obf.jar -C build/classes .
else
  java -m jdk.jartool/sun.tools.jar.Main --create --file build/obf.jar -C build/classes .
fi
echo "Ready: build/obf.jar"
