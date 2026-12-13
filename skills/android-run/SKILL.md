---
name: android-run
description: Builds, installs and launches the debug Android app. It targets a connected physical device if one is present, otherwise the emulator (starting one if needed). Use when the user asks to run, launch, or install the app on a device or emulator.
argument-hint: "[device|emulator]"
disable-model-invocation: true
allowed-tools: Bash(bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" *) Bash(bash "${CLAUDE_SKILL_DIR}/scripts/emulator.sh" *) Bash(adb *) Bash(grep *)
---

# Android Run

Requested target: `$ARGUMENTS`. It is `device`, `emulator`, or empty for auto.

Two helper scripts do the platform-specific work. Run them from the current directory:
- `bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" <task>`: finds the project root and a JDK (exit 2 = no project, 3 = no Java)
- `bash "${CLAUDE_SKILL_DIR}/scripts/emulator.sh" path|list|start <avd>`: finds the SDK emulator (exit 4 = not found)

## 1. Pick the target

Run `adb devices`. Physical devices are lines in `device` state whose serial doesn't start with `emulator-`.

- **`device`**: needs a physical device. With none, tell the user to connect one with USB debugging enabled, then stop. With several, list serial and model (`adb -s <serial> shell getprop ro.product.model`) and ask which one to use.
- **`emulator`**: use a running `emulator-*` if there is one. Otherwise go to step 2.
- **auto (empty)**: use the physical device if exactly one is connected. Otherwise behave like `emulator`.

Report the resolved target, e.g. "Target: device R5CNA12345 (auto-detected)". Call its serial `SERIAL`.

## 2. Start an emulator (only if needed)

Run `emulator.sh list`.
- **No AVDs:** tell the user to create one in Android Studio (Device Manager) and stop.
- **One AVD:** use it.
- **Several AVDs:** prefer phone images over names containing `Wear`, `TV` or `Automotive`, then the highest API level. Mention the others.

Start it with the Bash tool's `run_in_background` option, since it keeps running: `bash "${CLAUDE_SKILL_DIR}/scripts/emulator.sh" start <avd>`. Then wait for boot:

```bash
adb wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 2; done'
```

Run this with a 180 s timeout. If it times out, report that the emulator didn't boot and suggest starting it from Android Studio. Take `SERIAL` from `adb devices`.

## 3. Build and install

```bash
ANDROID_SERIAL=<SERIAL> bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" installDebug 2>&1
```

`ANDROID_SERIAL` makes Gradle install to the chosen device even when others are connected. On `BUILD FAILED`, show only the meaningful error lines (`e:` / `error:`, failed task, `What went wrong`), offer to fix, and stop.

## 4. Launch and confirm

Read the package name from `applicationId` in `app/build.gradle.kts` (or `app/build.gradle`). Don't derive it from the manifest or the source package; they can differ.

```bash
adb -s <SERIAL> shell monkey -p <PACKAGE> -c android.intent.category.LAUNCHER 1
adb -s <SERIAL> shell pidof <PACKAGE>
```

A PID means it's running: report "App running on <SERIAL>". Without one, say the launch was sent but no process was found, and suggest checking the screen for a crash dialog or running `/android-logcat`.
