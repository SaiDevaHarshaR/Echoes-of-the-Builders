#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)"
cd "$ROOT"

java -version
javac -version
./scripts/model-record-smoke-test/run.sh
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
javac --release 21 -d "$TMP" scripts/release-check/ParseJavaSources.java
java -cp "$TMP" ParseJavaSources src/main/java
python3 scripts/release-check/validate_assets.py
python3 scripts/release-check/validate_mod_structure.py

if [ "${SKIP_GRADLE_BUILD:-0}" != "1" ]; then
    ./gradlew --no-daemon clean build
else
    echo "NOTE: SKIP_GRADLE_BUILD=1; Gradle/NeoForge compilation was skipped."
fi
