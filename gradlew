#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
VER="8.11.1"
CACHE="$ROOT/.gradle-bootstrap"
GRADLE="$CACHE/gradle-$VER/bin/gradle"
if [ ! -x "$GRADLE" ]; then
  mkdir -p "$CACHE"
  ZIP="$CACHE/gradle-$VER-bin.zip"
  echo "[META//TRACE] Bootstrapping Gradle $VER..."
  if command -v curl >/dev/null 2>&1; then
    curl -L --fail --retry 3 "https://services.gradle.org/distributions/gradle-$VER-bin.zip" -o "$ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$ZIP" "https://services.gradle.org/distributions/gradle-$VER-bin.zip"
  else
    echo "Install curl first: pkg install curl" >&2
    exit 1
  fi
  command -v unzip >/dev/null 2>&1 || { echo "Install unzip first: pkg install unzip" >&2; exit 1; }
  unzip -q -o "$ZIP" -d "$CACHE"
fi
exec "$GRADLE" "$@"
