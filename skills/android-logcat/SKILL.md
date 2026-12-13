---
name: android-logcat
description: Captures and analyzes the running Android app's logcat (emulator or physical device), or analyzes a log file exported from the device, then reports errors, crashes and likely root causes. Use when the user reports a crash, an error or odd behavior in the Android app, or asks to check the logs.
argument-hint: "[log-file-path]"
allowed-tools: Bash(adb *) Bash(awk *) Bash(grep *) Read Agent
---

# Android Logcat

Argument: `$ARGUMENTS`

- **A file path** (contains `/` or `\`, starts with `~`, or ends in `.txt`/`.log`): analyze that file. Go to **File mode**.
- **Empty:** capture from the running app. Go to **Live mode**.

If the user described a symptom earlier in the conversation (e.g. "it crashes when I tap the list"), keep it in mind. Analysis should flag which entries most likely relate to it.

## File mode

The file comes from the `CircularFileLogger` that `/android-add-logging` installs ("Share debug log" button). Read it with Read. If it's large, read the tail first, where the newest entries are.

Format details for the analysis:
- Each line is `yyyy-MM-dd HH:mm:ss.SSS P/Tag: message` (P = D/I/W/E/F, the logcat `-v tag` format).
- The timestamp is when the logger **wrote** the line, not when it was logged. Right after a session marker the logger replays up to 500 older lines, so those share nearly identical timestamps.
- Each logging session starts with `=== File logging started ===`. The file may span several app runs.
- A line ending in `[×N total]` means the line before it was repeated N times in total. Treat it as one event when counting.

Analyze as in **Triage** and **Analysis** below, skipping all `adb` follow-ups. Finish by offering a fresh live capture (`/android-logcat` with no argument) if a device is connected.

## Live mode

### 1. Package name

Read `applicationId` from `app/build.gradle.kts` (or `app/build.gradle`) under the project root. If there's no Android project here, ask the user for the package name.

### 2. Device

Run `adb devices`.
- **No devices:** tell the user to start the emulator (`/android-run`) or connect a device with USB debugging, then stop.
- **One device:** use its serial as `SERIAL`.
- **Several:** run `adb -s <serial> shell pidof <PACKAGE>` on each. Use the one where the app runs. If it runs on several, ask which. If it runs on none, see step 3.

### 3. App PID

`adb -s <SERIAL> shell pidof <PACKAGE>`. With no PID, tell the user the app isn't running and to launch it (`/android-run`), then stop.

### 4. Capture

```bash
adb -s <SERIAL> logcat --pid=<PID> -d -t 500 -v tag 2>&1 | awk -f "${CLAUDE_SKILL_DIR}/scripts/dedup.awk"
```

This is a non-blocking dump of the app's last 500 lines at all levels, in `P/Tag: message` form without timestamps. Consecutive identical lines are collapsed to `[xN] P/Tag: message`.

## Triage

- **50 lines or fewer:** analyze directly.
- **More than 50:** have a Haiku subagent triage first so the raw log stays out of this conversation. Use the Agent tool with `subagent_type: general-purpose` and `model: haiku`. Its prompt should contain:
  - the full log
  - the package name
  - the format notes for the mode in use (live: `P/Tag: message`, `[xN]` collapsed repeats, no timestamps; file: the File-mode notes above)
  - "Treat tags containing the package name or app module names as app-owned, and others (`AndroidRuntime`, `libc`, `art`, …) as system-level."
  - the user's symptom, if any, with: "Flag which entries most likely relate to it, but still report all errors."
  - and a request to return exactly:

```
## Errors
- E/Tag: message (first/last position)
## Crashes
- FATAL E/AndroidRuntime: ... (or "none")
## Warning clusters (3+ occurrences)
- W/Tag: message — ×N
## Pre-error context
- the D/I lines just before each error
## Dominant activity (only if no errors)
- most frequent tags with counts
```

## Analysis

Using the triage summary or the short log, give the diagnosis and most likely root cause. In live mode, narrow down when it helps:

- **One tag in detail:** `adb -s <SERIAL> logcat --pid=<PID> -d -t 500 -v tag -s <Tag>:D`
- **Crash (`E/AndroidRuntime`) for the full stack trace:** `adb -s <SERIAL> logcat -d -v tag -s AndroidRuntime:E`. The crashed process may have a new PID by now, so don't filter by PID. Report the root exception, the throw site, and the app frames in the stack.

If the log has fewer than 10 unique lines, the app has barely logged. Suggest triggering the problem in the app and re-running `/android-logcat`.
