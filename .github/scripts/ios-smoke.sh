#!/usr/bin/env bash
# Installs the app on an iPhone simulator, starts it twice, hides it, returns to it and keeps pictures.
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

# The reason and the stack of the last crash, without opening the pictures of the run.
crash_report() {
  sleep 15
  python3 - <<'PY'
import glob, json, os
files = sorted(glob.glob(os.path.expanduser("~/Library/Logs/DiagnosticReports/bybb*.ips")), key=os.path.getmtime)
if not files:
    print("no crash report")
    raise SystemExit
report = json.loads(open(files[-1]).read().split("\n", 1)[1])
print("crash:", report.get("exception"), report.get("termination"))
print("reason:", json.dumps(report.get("asi")), json.dumps(report.get("ktriageinfo")))
images = report.get("usedImages", [])
def show(frames, count):
    for frame in frames[:count]:
        print("  ", images[frame["imageIndex"]].get("name"), frame.get("symbol", hex(frame.get("imageOffset", 0))),
              frame.get("sourceFile", ""), frame.get("sourceLine", ""))
if report.get("lastExceptionBacktrace"):
    print("exception thrown at:")
    show(report["lastExceptionBacktrace"], 25)
print("stopped at:")
show(report["threads"][report.get("faultingThread", 0)]["frames"], 45)
PY
  xcrun simctl spawn "$device" log show --last 2m --style compact --predicate 'process == "bybb"' 2>/dev/null \
    | grep -iE "terminating|uncaught|kotlin\.|fatal|exception" | cut -c1-600 | tail -n 15 || true
}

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
    crash_report
    exit 1
  fi
}

# Leaves the app for another one and comes back, as a person does with the home button.
hide_and_return() {
  local name="$1" before after
  before="$(xcrun simctl launch "$device" "$id" | awk '{ print $NF }')"
  xcrun simctl launch "$device" com.apple.Preferences
  sleep 10
  if ! kill -0 "$before" 2>/dev/null; then
    echo "error: the app stopped when it was hidden ($name)"
    crash_report
    exit 1
  fi
  after="$(xcrun simctl launch "$device" "$id" | awk '{ print $NF }')"
  sleep 5
  xcrun simctl io "$device" screenshot "$out/$name.png"
  if [ "$before" != "$after" ] || ! kill -0 "$after" 2>/dev/null; then
    echo "error: the app did not live through hiding and returning ($name)"
    crash_report
    exit 1
  fi
}

xcrun simctl install "$device" "$app"
xcrun simctl ui "$device" appearance light
start "1-first-start"
hide_and_return "1-returned"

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
hide_and_return "2-returned-dark"
hide_and_return "3-returned-again"
echo "The app started twice with the same database"
