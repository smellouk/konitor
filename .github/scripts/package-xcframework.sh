#!/usr/bin/env bash
# Zips the built XCFramework and writes the Swift package manifest that downloads that exact zip.
# Build it first: ./gradlew :libs:apple-sdk:assembleKonitorReleaseXCFramework
# Usage: package-xcframework.sh <version> <new folder>
set -euo pipefail

version="$1"
target="$2"
root="$(cd "$(dirname "$0")/../.." && pwd)"
framework="$root/libs/apple-sdk/build/XCFrameworks/release/Konitor.xcframework"

[ -f "$framework/Info.plist" ] || { echo "error: $framework was not built" >&2; exit 1; }
built=$(plutil -extract CFBundleShortVersionString raw "$framework/ios-arm64/Konitor.framework/Info.plist")
[ "$built" = "$version" ] || { echo "error: the framework has version $built, not $version" >&2; exit 1; }
[ ! -e "$target" ] || { echo "error: $target already exists" >&2; exit 1; }

mkdir -p "$target"
target="$(cd "$target" && pwd)"
cp -R "$framework" "$root/LICENSE.txt" "$target/"
(cd "$target" && zip -qry Konitor.xcframework.zip Konitor.xcframework LICENSE.txt)
rm -r "$target/Konitor.xcframework" "$target/LICENSE.txt"

# The React Native and Flutter packages contain this zip's files, and pub.dev rejects packages
# over 100 MB.
size=$(wc -c < "$target/Konitor.xcframework.zip")
if [ "$size" -gt 95000000 ]; then
  echo "error: the XCFramework zip has $size bytes, too large for pub.dev" >&2
  exit 1
fi

checksum=$(shasum -a 256 "$target/Konitor.xcframework.zip" | cut -d ' ' -f 1)
cat > "$target/Package.swift" <<EOF
// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "Konitor",
    platforms: [.iOS(.v14)],
    products: [
        .library(name: "Konitor", targets: ["Konitor"])
    ],
    targets: [
        .binaryTarget(
            name: "Konitor",
            url: "https://github.com/smellouk/konitor/releases/download/konitor-v$version/Konitor.xcframework.zip",
            checksum: "$checksum"
        )
    ]
)
EOF
echo "Packaged Konitor $version: $size bytes, checksum $checksum"
