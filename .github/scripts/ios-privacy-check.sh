#!/usr/bin/env bash
# Checks that every kind of system call for which Apple wants a reason is explained in the privacy manifest.
# Usage: ios-privacy-check.sh <path to bybb.app>
set -euo pipefail

app="$1"
manifest="$app/PrivacyInfo.xcprivacy"
if [ ! -f "$manifest" ]; then
  echo "error: no privacy manifest in the app"
  exit 1
fi
plutil -lint "$manifest"
reasons="$(plutil -convert xml1 -o - "$manifest")"
symbols="$(nm -u "$app/bybb" | awk '{ print $NF }' | sort -u)"

failed=0
check() {
  local category="$1" pattern="$2" found
  found="$(grep -E "^_($pattern)\$" <<<"$symbols" | tr '\n' ' ' || true)"
  echo "$category: ${found:-nothing}"
  if [ -n "$found" ] && ! grep -q "NSPrivacyAccessedAPICategory$category" <<<"$reasons"; then
    echo "error: $category is used but not explained: $found"
    failed=1
  fi
}
check UserDefaults 'OBJC_CLASS_\$_NSUserDefaults'
check FileTimestamp 'stat|stat64|fstat|fstat64|fstatat|lstat|lstat64|getattrlist|fgetattrlist|getattrlistat|getattrlistbulk|NSFileCreationDate|NSFileModificationDate|NSURLContentModificationDateKey|NSURLCreationDateKey'
check SystemBootTime 'mach_absolute_time'
check DiskSpace 'statfs|statfs64|fstatfs|fstatfs64|statvfs|fstatvfs|NSFileSystemFreeSize|NSFileSystemSize|NSURLVolumeAvailableCapacityKey|NSURLVolumeAvailableCapacityForImportantUsageKey|NSURLVolumeTotalCapacityKey'
check ActiveKeyboards 'OBJC_CLASS_\$_UITextInputMode'
exit "$failed"
