#!/usr/bin/env bash
# Build dist/patches-<version>.mpp from the Kotlin sources.
# Usage: tools/build.sh [version]
set -euo pipefail
cd "$(dirname "$0")/.."
source tools/lib.sh

VERSION="${1:-$(cat VERSION)}"
ensure_toolchain

echo "Compiling patches..."
rm -rf "$BUILD_DIR/classes"
mkdir -p "$BUILD_DIR/classes"
"$KOTLINC" -nowarn -classpath "$MORPHE_JAR" \
    -d "$BUILD_DIR/classes" \
    patches/src/main/kotlin/app/v1b3harshal/patches/vpngate

{
    echo "Manifest-Version: 1.0"
    echo "Implementation-Title: patches"
    echo "Implementation-Version: $VERSION"
    echo "Version: $VERSION"
    pv="$(patcher_version)"
    [ -n "$pv" ] && echo "Patcher-Version: $pv"
} > "$MANIFEST"

mkdir -p "$DIST_DIR"
OUT="$DIST_DIR/patches-$VERSION.mpp"
jar cfm "$OUT" "$MANIFEST" -C "$BUILD_DIR/classes" .
echo "Built $OUT"
