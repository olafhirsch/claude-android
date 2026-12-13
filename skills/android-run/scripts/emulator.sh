#!/usr/bin/env bash
# Locate and drive the Android SDK emulator on macOS, Linux or Windows (Git Bash).
#
#   emulator.sh path          print the emulator binary path
#   emulator.sh list          list AVD names, one per line
#   emulator.sh start <avd>   start the AVD (blocks while it runs: start it in the background)
#
# Search order: $ANDROID_SDK_ROOT, $ANDROID_HOME, then the platform's default SDK location.
# Exit 4 = emulator binary not found.

set -u

find_emulator() {
  local sdk
  for sdk in "${ANDROID_SDK_ROOT:-}" "${ANDROID_HOME:-}" \
             "$HOME/Library/Android/sdk" "$HOME/Android/Sdk" "$HOME/AppData/Local/Android/Sdk" \
             "${LOCALAPPDATA:-}/Android/Sdk"; do
    [ -n "$sdk" ] || continue
    for bin in "$sdk/emulator/emulator" "$sdk/emulator/emulator.exe"; do
      if [ -x "$bin" ]; then echo "$bin"; return 0; fi
    done
  done
  return 1
}

EMU=$(find_emulator) || {
  echo "ERROR: Cannot find the Android emulator. Set ANDROID_SDK_ROOT or install Android Studio at its default location." >&2
  exit 4
}

case "${1:-}" in
  path)  echo "$EMU" ;;
  list)  "$EMU" -list-avds 2>/dev/null | grep -v '^INFO' ;;
  start) [ -n "${2:-}" ] || { echo "usage: emulator.sh start <avd>" >&2; exit 64; }
         exec "$EMU" -avd "$2" -no-snapshot-load ;;
  *)     echo "usage: emulator.sh path|list|start <avd>" >&2; exit 64 ;;
esac
