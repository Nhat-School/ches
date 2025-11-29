#!/usr/bin/env bash
set -euo pipefail

echo "Compiling Java sources for NhatErik..."
javac -d out $(find src -name "*.java")

echo "Running ChessApp :)) ..."
java -cp out:res main.Main