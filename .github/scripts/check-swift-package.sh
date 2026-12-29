#!/usr/bin/env bash
# Builds a small iOS app against a folder made by package-xcframework.sh, through Swift Package
# Manager. The zip is not online yet, so the manifest is pointed at the local copy.
# Usage: check-swift-package.sh <packaged folder>
set -euo pipefail

packaged="$(cd "$1" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

mkdir -p "$work/konitor" "$work/App/Sources/App"
cp "$packaged/Konitor.xcframework.zip" "$work/konitor/"
sed -e 's|url: ".*"|path: "Konitor.xcframework.zip"|' -e '/checksum:/d' -e '/path:/s/,$//' \
  "$packaged/Package.swift" > "$work/konitor/Package.swift"

cat > "$work/App/Package.swift" <<'EOF'
// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "App",
    platforms: [.iOS(.v14)],
    products: [.executable(name: "App", targets: ["App"])],
    dependencies: [.package(path: "../konitor")],
    targets: [
        .executableTarget(name: "App", dependencies: [.product(name: "Konitor", package: "konitor")])
    ]
)
EOF
cat > "$work/App/Sources/App/main.swift" <<'EOF'
import Konitor

KonitorUi.shared.attach()
EOF

cd "$work/App"
xcodebuild build -quiet -scheme App -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath "$work/build" ARCHS=arm64 CODE_SIGNING_ALLOWED=NO
echo "An app builds and links with the Swift package."
