#!/usr/bin/env bash
# Shared helpers: locate the repo, fetch the toolchain, keep paths portable.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TOOLS_DIR="$ROOT/.tools"
MORPHE_JAR="$TOOLS_DIR/morphe-desktop.jar"
KOTLINC="$TOOLS_DIR/kotlinc/bin/kotlinc"
KOTLIN_VERSION="${KOTLIN_VERSION:-2.4.21}"
DIST_DIR="$ROOT/dist"
BUILD_DIR="$TOOLS_DIR/build"
MANIFEST="$BUILD_DIR/MANIFEST.MF"

need() {
    command -v "$1" >/dev/null 2>&1 || {
        echo "Missing required command: $1" >&2
        exit 1
    }
}

check_prereqs() {
    need java
    need curl
    need unzip
    need jar
    need python3
    java -version 2>&1 | grep -qE 'version "(1[7-9]|[2-9][0-9])' || {
        echo "Java 17 or newer is required." >&2
        exit 1
    }
}

ensure_toolchain() {
    check_prereqs
    mkdir -p "$TOOLS_DIR" "$DIST_DIR" "$BUILD_DIR"

    if [ ! -f "$MORPHE_JAR" ]; then
        echo "Downloading Morphe patcher (first run only)..."
        local url
        url="$(curl -fsSL https://api.github.com/repos/MorpheApp/morphe-desktop/releases/latest \
            | grep -oE '"browser_download_url": *"[^"]*-all\.jar"' \
            | head -1 | cut -d'"' -f4)"
        [ -n "$url" ] || { echo "Could not resolve the Morphe release URL." >&2; exit 1; }
        curl -fL --retry 3 -o "$MORPHE_JAR.part" "$url"
        mv "$MORPHE_JAR.part" "$MORPHE_JAR"
    fi

    if [ ! -x "$KOTLINC" ]; then
        echo "Downloading Kotlin compiler $KOTLIN_VERSION (first run only)..."
        curl -fL --retry 3 -o "$TOOLS_DIR/kotlin.zip" \
            "https://github.com/JetBrains/kotlin/releases/download/v$KOTLIN_VERSION/kotlin-compiler-$KOTLIN_VERSION.zip"
        rm -rf "$TOOLS_DIR/kotlinc"
        unzip -q "$TOOLS_DIR/kotlin.zip" -d "$TOOLS_DIR"
        rm -f "$TOOLS_DIR/kotlin.zip"
    fi
}

patcher_version() {
    unzip -p "$MORPHE_JAR" META-INF/MANIFEST.MF 2>/dev/null \
        | sed -n 's/^Implementation-Version: *//p' | tr -d '\r' | head -1
}

repo_slug() {
    local url
    url="$(git -C "$ROOT" remote get-url origin 2>/dev/null || true)"
    printf '%s' "$url" | sed -E 's#.*github\.com[:/]([^/]+/[^/.]+)(\.git)?$#\1#'
}

github_token() {
    if [ -n "${GITHUB_TOKEN:-}" ]; then
        printf '%s' "$GITHUB_TOKEN"
        return
    fi
    printf 'protocol=https\nhost=github.com\n\n' \
        | git credential fill 2>/dev/null \
        | sed -n 's/^password=//p' | head -1
}
