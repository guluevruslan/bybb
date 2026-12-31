#!/usr/bin/env bash
# Installs the app on an iPhone simulator, starts it twice and keeps pictures.
# Usage: ios-smoke.sh <path to bybb.app>
set -euo pipefail

app="$1"
id="io.github.guluevruslan.bybb"
out="ios-screens"
mkdir -p "$out"

device="$(xcrun simctl list devices available -j | python3 -c '
import json, sys
found = [d["udid"] for runtime, devices in sorted(json.load(sys.stdin)["devices"].items())
         if "iOS" in runtime for d in devices if d["name"].startswith("iPhone")]
print(found[-1] if found else "")')"
if [ -z "$device" ]; then
  echo "error: no iPhone simulator on this machine"
  exit 1
fi
xcrun simctl list devices | grep "$device"
xcrun simctl boot "$device" || true
xcrun simctl bootstatus "$device" -b

finish() {
  xcrun simctl spawn "$device" log show --last 5m --style compact \
    --predicate 'process == "bybb"' > "$out/app.log" 2>/dev/null || true
  cp ~/Library/Logs/DiagnosticReports/bybb* "$out/" 2>/dev/null || true
  xcrun simctl shutdown "$device" || true
}
trap finish EXIT

# Starts the app, waits for the first screen and checks that the process lives.
start() {
  local name="$1" pid
  pid="$(xcrun simctl launch "$device" "$id" | awk '{ print $NF }')"
  sleep 20
  xcrun simctl io "$device" screenshot "$out/$name.png"
  if ! kill -0 "$pid" 2>/dev/null; then
    echo "error: the app is not running after the start ($name)"
    exit 1
  fi
}

xcrun simctl install "$device" "$app"
xcrun simctl ui "$device" appearance light
start "1-first-start"

db="$(xcrun simctl get_app_container "$device" "$id" data)/Library/Application Support/bybb/bybb.db"
if [ ! -s "$db" ]; then
  echo "error: no database after the start"
  exit 1
fi
version="$(sqlite3 "$db" 'PRAGMA user_version')"
echo "database version $version"
sqlite3 "$db" "INSERT OR REPLACE INTO device_setting (\"key\", \"value\") VALUES ('smoke', 'kept')"

xcrun simctl terminate "$device" "$id"
xcrun simctl ui "$device" appearance dark
start "2-second-start-dark"
if [ "$(sqlite3 "$db" "SELECT \"value\" FROM device_setting WHERE \"key\" = 'smoke'")" != "kept" ]; then
  echo "error: the second start does not use the same database"
  exit 1
fi
echo "The app started twice with the same database"
