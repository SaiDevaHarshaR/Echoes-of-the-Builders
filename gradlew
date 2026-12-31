#!/usr/bin/env sh
set -eu

GRADLE_VERSION="8.12.1"
GRADLE_SHA256="8d97a97984f6cbd2b85fe4c60a743440a347544bf18818048e611f5288d46c94"
GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
GRADLE_BASE="$GRADLE_USER_HOME/ancient-builders-bootstrap"
GRADLE_HOME="$GRADLE_BASE/gradle-$GRADLE_VERSION"
ZIP="$GRADLE_BASE/gradle-$GRADLE_VERSION-bin.zip"

verify_sha256() {
    expected="$1"
    file="$2"
    if command -v sha256sum >/dev/null 2>&1; then
        actual="$(sha256sum "$file" | awk '{print $1}')"
    elif command -v shasum >/dev/null 2>&1; then
        actual="$(shasum -a 256 "$file" | awk '{print $1}')"
    elif command -v openssl >/dev/null 2>&1; then
        actual="$(openssl dgst -sha256 "$file" | awk '{print $NF}')"
    else
        echo "No SHA-256 tool found (need sha256sum, shasum, or openssl)." >&2
        return 1
    fi
    [ "$(printf '%s' "$actual" | tr '[:upper:]' '[:lower:]')" = "$expected" ]
}

if [ ! -x "$GRADLE_HOME/bin/gradle" ]; then
    mkdir -p "$GRADLE_BASE"
    rm -f "$ZIP"
    echo "Downloading verified Gradle $GRADLE_VERSION..."
    downloaded=false
    for url in \
        "https://downloads.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" \
        "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"; do
        echo "Trying $url"
        if command -v curl >/dev/null 2>&1; then
            if curl -fL --retry 2 --connect-timeout 20 --max-time 900 "$url" -o "$ZIP"; then
                downloaded=true
                break
            fi
        elif command -v wget >/dev/null 2>&1; then
            if wget --timeout=30 --tries=2 "$url" -O "$ZIP"; then
                downloaded=true
                break
            fi
        else
            echo "Install curl or wget, then rerun." >&2
            exit 1
        fi
    done
    if [ "$downloaded" != true ]; then
        rm -f "$ZIP"
        echo "Could not download Gradle. Check DNS/network or install Gradle 8.12.1 manually." >&2
        exit 1
    fi
    if ! verify_sha256 "$GRADLE_SHA256" "$ZIP"; then
        rm -f "$ZIP"
        echo "Gradle ZIP checksum mismatch. The file was removed." >&2
        exit 1
    fi
    if command -v unzip >/dev/null 2>&1; then
        unzip -q -o "$ZIP" -d "$GRADLE_BASE"
    else
        python3 - "$ZIP" "$GRADLE_BASE" <<'PYTHON'
import sys, zipfile
with zipfile.ZipFile(sys.argv[1]) as archive:
    archive.extractall(sys.argv[2])
PYTHON
    fi
    rm -f "$ZIP"
fi

exec "$GRADLE_HOME/bin/gradle" "$@"
