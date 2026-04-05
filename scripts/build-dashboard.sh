#!/usr/bin/env bash
set -euo pipefail

echo "Building GhostPoll admin dashboard (WASM)..."
./gradlew :composeApp:wasmJsBrowserProductionWebpack --no-daemon

echo ""
echo "Done. Static files are at:"
echo "  composeApp/build/dist/wasmJs/productionExecutable/"
echo ""
echo "You can now run: docker compose up -d"
