#!/usr/bin/env bash
# Smoke test of the shrunk release APK on a running emulator.
# Usage: release-smoke.sh [path/to/app-release.apk]
set -euo pipefail

PACKAGE="io.github.guluevruslan.bybb"
ACTIVITY="io.github.guluevruslan.bybb.app.MainActivity"
APK="${1:-app/build/outputs/apk/release/app-release.apk}"
SCREENSHOT_DIR="${RUNNER_TEMP:-/tmp}/smoke"
CRASH_PATTERN="FATAL EXCEPTION|ANR in io.github.guluevruslan.bybb"

mkdir -p "$SCREENSHOT_DIR"

timeout 120 adb install "$APK"
timeout 30 adb logcat -c

print_log_errors() {
  local label="$1" excerpt
  excerpt="$(timeout 30 adb logcat -d | grep -E -A 60 -m 1 "$CRASH_PATTERN" || true)"
  if [ -n "$excerpt" ]; then
    while IFS= read -r line; do
      line="${line//%/%25}"
      line="${line//$'\r'/%0D}"
      line="${line//$'\n'/%0A}"
      echo "::error title=Release smoke ($label)::$line"
    done <<< "$excerpt"
    exit 1
  fi
}

check_state() {
  local label="$1"
  if ! timeout 30 adb shell pidof "$PACKAGE" >/dev/null 2>&1; then
    echo "::error title=Release smoke ($label)::process $PACKAGE is not running"
    print_log_errors "$label"
    exit 1
  fi
  if ! timeout 30 adb shell dumpsys activity activities | grep -F "ResumedActivity" | grep -F "$PACKAGE" | grep -F "MainActivity" >/dev/null; then
    echo "::error title=Release smoke ($label)::$ACTIVITY is not resumed"
    print_log_errors "$label"
    exit 1
  fi
}

start_and_check() {
  local label="$1" wait_s="$2"
  timeout 120 adb shell am start -W -n "$PACKAGE/$ACTIVITY"
  sleep "$wait_s"
  check_state "$label"
  timeout 30 adb exec-out screencap -p > "$SCREENSHOT_DIR/$label.png"
  print_log_errors "$label"
}

start_and_check first-start 15

timeout 30 adb shell am force-stop "$PACKAGE"
start_and_check second-start 15

timeout 30 adb shell settings put system accelerometer_rotation 0
timeout 30 adb shell settings put system user_rotation 1
sleep 5
check_state rotation
print_log_errors rotation

timeout 30 adb shell settings put system accelerometer_rotation 1
