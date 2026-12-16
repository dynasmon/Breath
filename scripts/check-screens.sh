#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew testDebugUnitTest --tests com.dynasmon.breath.ScreenTest --rerun
sha256sum -c docs/screens.sha256
