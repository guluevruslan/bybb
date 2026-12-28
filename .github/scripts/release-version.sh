#!/usr/bin/env bash
# Reads the release tag from TAG and prints VERSION_NAME and VERSION_CODE.
# Accepted: android-MAJOR.MINOR.PATCH, no leading zeros, major 1..2000, minor and patch 0..999.
# VERSION_CODE = MAJOR * 1000000 + MINOR * 1000 + PATCH (android-1.0.0 -> 1000000).
set -euo pipefail

tag="${TAG:-}"

fail() {
  echo "release-version.sh: $*" >&2
  exit 1
}

if [ -z "$tag" ]; then
  fail "TAG is empty; expected a tag like android-1.0.0"
fi

if [[ ! "$tag" =~ ^android-([0-9]+)\.([0-9]+)\.([0-9]+)$ ]]; then
  fail "Tag '$tag' is not android-MAJOR.MINOR.PATCH (for example android-1.0.0)"
fi

major="${BASH_REMATCH[1]}"
minor="${BASH_REMATCH[2]}"
patch="${BASH_REMATCH[3]}"

for part in "$major" "$minor" "$patch"; do
  if [[ ! "$part" =~ ^(0|[1-9][0-9]*)$ ]]; then
    fail "Tag '$tag' has a leading zero in a version part"
  fi
done

if [ "$major" -lt 1 ] || [ "$major" -gt 2000 ]; then
  fail "Tag '$tag': major version must be 1..2000"
fi
if [ "$minor" -gt 999 ]; then
  fail "Tag '$tag': minor version must be 0..999"
fi
if [ "$patch" -gt 999 ]; then
  fail "Tag '$tag': patch version must be 0..999"
fi

version_name="${major}.${minor}.${patch}"
version_code=$(( major * 1000000 + minor * 1000 + patch ))

echo "VERSION_NAME=${version_name}"
echo "VERSION_CODE=${version_code}"
