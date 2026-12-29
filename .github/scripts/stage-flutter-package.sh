#!/usr/bin/env bash
# Copies the files of the Flutter plugin that belong on pub.dev to a new folder. The monorepo
# folder also holds a link to the local XCFramework and a composite build of the monorepo.
# Usage: stage-flutter-package.sh <new folder>
set -euo pipefail

target="$1"
if [ -e "$target" ]; then
  echo "error: $target already exists" >&2
  exit 1
fi

mkdir -p "$target"
cd "$(dirname "$0")/../../libs/ui/flutter"
git ls-files -z -- . ':!.dart_tool' ':!pubspec.lock' ':!android/settings.gradle' ':!ios/Konitor.xcframework' \
  | while IFS= read -r -d '' file; do
      mkdir -p "$target/$(dirname "$file")"
      cp "$file" "$target/$file"
    done
echo "Copied to $target:"
(cd "$target" && find . -type f | sort)
