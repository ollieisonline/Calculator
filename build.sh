#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

# Builds an installable release APK: signed, not debuggable.
# Override the keystore location and passwords via environment variables.

find_java21() {
    if command -v java >/dev/null 2>&1 && java -version 2>&1 | head -1 | grep -q 'version "21'; then
        dirname "$(dirname "$(readlink -f "$(command -v java)")")"
        return
    fi
    if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ] \
        && "$JAVA_HOME/bin/java" -version 2>&1 | head -1 | grep -q 'version "21'; then
        echo "$JAVA_HOME"
        return
    fi
    for candidate in /usr/lib/jvm/java-21-openjdk-* /usr/lib/jvm/*-21* /usr/lib/jvm/*21*; do
        if [ -x "$candidate/bin/java" ]; then
            echo "$candidate"
            return
        fi
    done
    echo ""
}

JAVA21_HOME="$(find_java21)"
if [ -n "$JAVA21_HOME" ]; then
    export JAVA_HOME="$JAVA21_HOME"
    export PATH="$JAVA_HOME/bin:$PATH"
else
    echo "warning: no JDK 21 found; some build dependencies require it" >&2
fi

STORE="${CALCULATOR_KEYSTORE:-$HOME/.calculator-release.jks}"
STORE_PASS="${CALCULATOR_STORE_PASSWORD:-calculator}"
KEY_PASS="${CALCULATOR_KEY_PASSWORD:-calculator}"
ALIAS="calculator"

if [ -n "${JAVA_HOME:-}" ]; then
    KEYTOOL="$JAVA_HOME/bin/keytool"
else
    KEYTOOL="keytool"
fi

if [ ! -f "$STORE" ]; then
    "$KEYTOOL" -genkeypair \
        -keystore "$STORE" \
        -alias "$ALIAS" \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -storepass "$STORE_PASS" \
        -keypass "$KEY_PASS" \
        -dname "CN=Calculator"
fi

./gradlew :app:assembleLightningPlusRelease \
    -Pcalculator.storeFile="$STORE" \
    -Pcalculator.storePassword="$STORE_PASS" \
    -Pcalculator.keyAlias="$ALIAS" \
    -Pcalculator.keyPassword="$KEY_PASS"

APK="app/build/outputs/apk/lightningPlus/release/app-lightningPlus-release.apk"
cp "$APK" Calculator.apk
echo
echo "Release APK: $(pwd)/Calculator.apk"
