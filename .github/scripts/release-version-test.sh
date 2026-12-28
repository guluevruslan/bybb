#!/usr/bin/env bash
# Tests release-version.sh with good and bad tags. Plain bash, no external tools.
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
script="$script_dir/release-version.sh"
failures=0

expect_ok() {
  local tag="$1" expected_name="$2" expected_code="$3" output
  if ! output="$(TAG="$tag" bash "$script" 2>&1)"; then
    echo "FAIL: '$tag' was rejected: $output"
    failures=$((failures + 1))
    return
  fi
  if [ "$output" != "VERSION_NAME=${expected_name}"$'\n'"VERSION_CODE=${expected_code}" ]; then
    echo "FAIL: '$tag' gave unexpected output: $output"
    failures=$((failures + 1))
  fi
}

expect_fail() {
  local tag="$1" output
  if output="$(TAG="$tag" bash "$script" 2>&1)"; then
    echo "FAIL: '$tag' was accepted: $output"
    failures=$((failures + 1))
  fi
}

expect_ok "android-1.0.0" "1.0.0" 1000000
expect_ok "android-1.12.3" "1.12.3" 1012003
expect_ok "android-2000.999.999" "2000.999.999" 2000999999
expect_fail "android-01.0.0"
expect_fail "android-1.0"
expect_fail "android-1.0.0-rc1"
expect_fail "android-1.1000.0"
expect_fail "ios-1.0.0"
expect_fail ""
expect_fail "android-0.1.0"
expect_fail "android-2001.0.0"

if [ "$failures" -ne 0 ]; then
  echo "$failures test(s) failed"
  exit 1
fi
echo "All release-version tests passed"
