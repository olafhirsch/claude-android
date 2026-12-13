#!/usr/bin/env bash
# Run ./gradlew for the Android project under the current directory.
#
#   gradle.sh <gradle args...>      e.g.  gradle.sh assembleDebug
#
# 1. Finds the project root: the first directory containing `gradlew`, searching
#    up to 3 levels below the current directory (covers repo-root checkouts where
#    the app lives in a subfolder).
# 2. Makes sure a JDK is available: uses JAVA_HOME or `java` on PATH if present,
#    otherwise falls back to Android Studio's bundled JBR (macOS / Linux / Windows,
#    including side-by-side installs such as "Android Studio1").
# 3. Runs ./gradlew with the given arguments; exits with Gradle's exit code.
#
# Exit codes besides Gradle's: 2 = no project found, 3 = no Java found.
# Shared by the android-build, -test, -lint, -check, -run and -add-logging skills.

set -u

root=$(find . -maxdepth 3 -name gradlew -type f 2>/dev/null | head -1)
if [ -z "$root" ]; then
  echo "ERROR: No Android project found (no gradlew in $(pwd) or within 3 levels below). Run from the Android project root." >&2
  exit 2
fi
cd "$(dirname "$root")" || exit 2
echo "Project root: $(pwd)"

has_java() { [ -x "$1/bin/java" ] || [ -x "$1/bin/java.exe" ]; }

if [ -n "${JAVA_HOME:-}" ] && has_java "$JAVA_HOME"; then
  echo "Using JAVA_HOME=$JAVA_HOME"
elif command -v java >/dev/null 2>&1; then
  echo "Using java from PATH"
else
  unset JAVA_HOME
  for c in \
    "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
    "$HOME/android-studio/jbr" \
    "/opt/android-studio/jbr" \
    "/c/Program Files/Android/Android Studio"*/jbr; do
    if has_java "$c"; then JAVA_HOME="$c"; break; fi
  done
  if [ -z "${JAVA_HOME:-}" ]; then
    echo "ERROR: No Java found. Set JAVA_HOME to a JDK 17+ or install Android Studio (its bundled JBR is used automatically)." >&2
    exit 3
  fi
  export JAVA_HOME
  echo "Using Android Studio's bundled JBR: $JAVA_HOME"
fi

if [ -f gradle/gradle-daemon-jvm.properties ]; then
  echo "Daemon JVM criteria: $(grep -E '^toolchain(Version|Vendor)=' gradle/gradle-daemon-jvm.properties | tr '\n' ' ')(Gradle resolves this itself)"
fi

exec ./gradlew "$@"
