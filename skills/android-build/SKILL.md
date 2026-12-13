---
name: android-build
description: Builds the Android debug APK (assembleDebug) and reports success with the APK path, or only the meaningful compiler errors on failure. Use when the user asks to build, compile, or assemble the Android app.
allowed-tools: Bash(bash "${CLAUDE_SKILL_DIR}/scripts/gradle.sh" *)
---

# Android Build

Run from the current directory (the script finds the project root and a JDK itself):

```bash
bash "${CLAUDE_SKILL_DIR}/scripts/gradle.sh" assembleDebug 2>&1
```

Exit code 2 means no Android project was found and 3 means no Java was found. Relay the script's error message and stop.

**On `BUILD SUCCESSFUL`:** report the duration and the APK path (usually `app/build/outputs/apk/debug/app-debug.apk`).

**On `BUILD FAILED`:** don't dump the full Gradle output. Show only the lines that explain the failure: `e:` / `error:` lines with file and line, the `FAILED` task, and the `What went wrong` block. Then offer to diagnose and fix.
