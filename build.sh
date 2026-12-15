#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
./gradlew --no-daemon :app:assembleLightningPlusDebug
echo "APK: app/build/outputs/apk/lightningPlus/debug/"
