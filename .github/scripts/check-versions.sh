#!/usr/bin/env bash
# Every published package has the same version: VERSION_NAME in gradle.properties. Release Please
# changes all of these files together. This fails when one of them differs.
# Usage: check-versions.sh [release tag, which must then match too]
set -euo pipefail
cd "$(dirname "$0")/../.."

expected=$(sed -n 's/^VERSION_NAME=//p' gradle.properties)
[ -n "$expected" ] || { echo "error: no VERSION_NAME in gradle.properties" >&2; exit 1; }
failed=0

check() {
  if [ "$2" = "$expected" ]; then
    echo "$1: $2"
  else
    echo "error: $1 has version '$2', expected $expected" >&2
    failed=1
  fi
}

android_version() {
  sed -n 's/.*"\([^"]*\)" *\/\/ x-release-please-version.*/\1/p' "$1/android/build.gradle"
}

echo "gradle.properties (Kotlin libraries, Swift package): $expected"
check "libs/ui/rn/package.json" "$(sed -n 's/^  "version": "\(.*\)",$/\1/p' libs/ui/rn/package.json)"
check "libs/ui/rn/android/build.gradle" "$(android_version libs/ui/rn)"
check "libs/ui/flutter/pubspec.yaml" "$(sed -n 's/^version: *\([^ ]*\).*/\1/p' libs/ui/flutter/pubspec.yaml)"
check "libs/ui/flutter/android/build.gradle" "$(android_version libs/ui/flutter)"
[ "$#" -eq 0 ] || check "release tag $1" "${1#konitor-v}"
exit "$failed"
