# claude-android

Personal [Claude Code](https://claude.ai/code) toolkit for Android development, packaged as [skills](https://code.claude.com/docs/en/skills).

## What's included

Every skill can be run as a `/slash` command. Unless marked *manual only*, Claude may also use it on its own when the conversation calls for it.

| Skill | What it does |
|---|---|
| `/android-build` | Build the debug APK (`assembleDebug`) |
| `/android-test` | Run unit tests and report pass/fail counts |
| `/android-lint` | Run lint and report issues by severity |
| `/android-check` | Full quality gate: build → unit tests → lint |
| `/android-logcat [file]` | Capture and analyze the running app's logcat, or analyze a log file exported from the device |
| `/android-run [device\|emulator]` | Build, install and launch on a physical device (preferred) or the emulator. *Manual only* |
| `/android-add-logging [always\|settings]` | Add an on-device circular file logger with a "Share debug log" button. *Manual only* |
| `android-dev` | Android/Kotlin conventions (Compose, MVVM, Hilt, Room, typed navigation, testing). Loaded automatically for Android work |

## Installation

```bash
git clone https://github.com/olafhirsch/claude-android ~/Documents/Projects/claude-android
cd ~/Documents/Projects/claude-android
bash install.sh
```

Skills are copied to `~/.claude/skills/`. If an older version of this toolkit installed them as `~/.claude/commands/android-*.md`, the installer removes those files.

## Updating

```bash
cd ~/Documents/Projects/claude-android
git pull
bash install.sh
```

## Layout

```
skills/
  android-build/
    SKILL.md
    scripts/gradle.sh        # shared Gradle runner: finds project root + JDK (used by build/test/lint/check/run/add-logging)
  android-test/SKILL.md
  android-lint/SKILL.md
  android-check/SKILL.md
  android-run/
    SKILL.md
    scripts/emulator.sh      # finds the SDK emulator, lists/starts AVDs
  android-logcat/
    SKILL.md
    scripts/dedup.awk        # collapses repeated logcat lines
  android-add-logging/
    SKILL.md
    templates/               # CircularFileLogger.kt, shareLogFile.kt
  android-dev/
    SKILL.md
    references/              # loaded on demand
    examples/
install.sh
```

Several skills call `../android-build/scripts/gradle.sh`, so install them together (which `install.sh` does).

## Adding or changing a skill

Create or edit `skills/<name>/SKILL.md`, then run `bash install.sh`. Follow Anthropic's [skill authoring best practices](https://platform.claude.com/docs/en/agents-and-tools/agent-skills/best-practices):

```markdown
---
name: my-skill                       # lowercase, digits, hyphens; ≤ 64 chars
description: Does X and Y. Use when the user asks to … .   # third person: what + when; ≤ 1024 chars
argument-hint: "[arg]"               # optional
disable-model-invocation: true       # optional: only the user can trigger it (for side effects)
allowed-tools: Bash(adb *) Read      # optional: tools usable without prompting
---

# My Skill

Concise instructions. Refer to the arguments as $ARGUMENTS / $0.
Bundle scripts next to SKILL.md and call them via "${CLAUDE_SKILL_DIR}/scripts/...".
```

Keep `SKILL.md` under 500 lines, link reference files one level deep, give reference files over 100 lines a table of contents, and don't hard-code version numbers that will go stale.
