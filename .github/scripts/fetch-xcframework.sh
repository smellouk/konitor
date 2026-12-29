#!/usr/bin/env bash
# Puts the released Konitor.xcframework into the ios folder of the React Native or Flutter
# package. The version is the one that the package's android/build.gradle asks for, so both
# platforms run the same Konitor release.
# Usage: fetch-xcframework.sh <package folder>
# KONITOR_DOWNLOADS replaces the download address, for trying this without a release.
set -euo pipefail

package="$1"
downloads="${KONITOR_DOWNLOADS:-https://github.com/smellouk/konitor/releases/download}"

version=$(sed -n 's/.*"\([^"]*\)" *\/\/ x-release-please-version.*/\1/p' "$package/android/build.gradle")
[ -n "$version" ] || { echo "error: no Konitor version in $package/android/build.gradle" >&2; exit 1; }

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
url="$downloads/konitor-v$version/Konitor.xcframework.zip"
echo "Downloading $url"
curl --fail --silent --show-error --location --retry 3 --output "$work/Konitor.xcframework.zip" "$url"
unzip -q "$work/Konitor.xcframework.zip" -d "$work"
test -f "$work/Konitor.xcframework/Info.plist"

rm -rf "$package/ios/Konitor.xcframework"
cp -R "$work/Konitor.xcframework" "$package/ios/Konitor.xcframework"
echo "Added Konitor $version to $package/ios"
