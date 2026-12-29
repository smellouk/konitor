#!/usr/bin/env bash
# Checks a local Maven repository produced by publishAllPublicationsToLocalMavenRepository:
#   1. every artifact listed in the BOM was published, with an Android variant
#   2. every Konitor dependency named in a POM was published too
#   3. every platform variant and file named in the Gradle metadata exists
# Usage: check-maven-packages.sh <repository folder>
set -euo pipefail

group_dir="$1/io/github/smellouk/konitor"
failed=0

fail() {
  echo "error: $1" >&2
  failed=1
}

# Prints the artifact ids of the Konitor dependencies in a POM.
konitor_dependencies() {
  awk '
    /<dependency>/   { inside = 1; group = ""; artifact = "" }
    inside && /<groupId>/    { gsub(/.*<groupId>|<\/groupId>.*/, ""); group = $0 }
    inside && /<artifactId>/ { gsub(/.*<artifactId>|<\/artifactId>.*/, ""); artifact = $0 }
    /<\/dependency>/ { if (tolower(group) ~ /konitor/) print group ":" artifact; inside = 0 }
  ' "$1"
}

bom=$(find "$group_dir/bom" -name '*.pom')
[ -n "$bom" ] || { echo "error: the BOM was not published" >&2; exit 1; }

for id in $(konitor_dependencies "$bom"); do
  artifact="${id#*:}"
  [ -d "$group_dir/$artifact" ] || fail "the BOM lists $artifact, which was not published"
  [ -d "$group_dir/$artifact-android" ] || fail "$artifact has no Android variant"
done

count=0
while IFS= read -r pom; do
  count=$((count + 1))
  for id in $(konitor_dependencies "$pom"); do
    if [ "${id%%:*}" != "io.github.smellouk.konitor" ] || [ ! -d "$group_dir/${id#*:}" ]; then
      fail "$(basename "$pom") depends on $id, which was not published"
    fi
  done
done < <(find "$group_dir" -name '*.pom')

while IFS= read -r module; do
  while IFS= read -r url; do
    [ -f "$(dirname "$module")/$url" ] || fail "$(basename "$module") names $url, which was not published"
  done < <(sed -n 's/^ *"url": "\(.*\)",*$/\1/p' "$module" | sort -u)
done < <(find "$group_dir" -name '*.module')

[ "$failed" -eq 0 ] || exit 1
echo "$count artifacts checked: all Konitor dependencies and platform variants exist."
