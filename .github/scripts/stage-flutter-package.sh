#!/usr/bin/env bash
# Copies the files of the Flutter plugin that belong on pub.dev to a new folder, and adds the
# changelog and the released XCFramework. The monorepo folder only has a link to a local XCFramework, and it also
# holds a composite build of the monorepo.
# Usage: stage-flutter-package.sh <new folder> [--without-framework]
# --without-framework is for checks only: that package does not work on iOS.
set -euo pipefail

target="$1"
if [ -e "$target" ]; then
  echo "error: $target already exists" >&2
  exit 1
fi

mkdir -p "$target"
target="$(cd "$target" && pwd)"
cd "$(dirname "$0")/../.."
scripts="$PWD/.github/scripts"
cd libs/ui/flutter
git ls-files -z -- . ':!.dart_tool' ':!pubspec.lock' ':!android/settings.gradle' ':!ios/Konitor.xcframework' \
  | while IFS= read -r -d '' file; do
      mkdir -p "$target/$(dirname "$file")"
      cp "$file" "$target/$file"
    done
cp ../../../CHANGELOG.md "$target/"
if [ "${2:-}" != "--without-framework" ]; then
  "$scripts/fetch-xcframework.sh" "$target"
fi
echo "Copied to $target:"
(cd "$target" && find . -type f | sort)
