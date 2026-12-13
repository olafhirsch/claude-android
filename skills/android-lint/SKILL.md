---
name: android-lint
description: Runs Android lint (./gradlew lint) and reports issues by severity, listing every error with file, line and message and summarizing warnings. Use when the user asks to lint the Android project or check for lint errors or warnings.
allowed-tools: Bash(bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" *) Read
---

# Android Lint

```bash
bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" lint 2>&1
```

Exit code 2 means no Android project was found and 3 means no Java was found. Relay the message and stop.

The console output only gives totals. For per-issue detail, read the XML reports: each `<issue>` has `severity`, `id`, `message` and a `<location file= line=>`. Each module writes its own report, so read every `**/build/reports/lint-results-debug.xml`, not just `app/`. Issues whose location is under `~/.gradle/caches` come from a dependency, not the app's code. Report them separately and suggest upgrading that library rather than editing code.

- **Zero issues:** "Lint: clean, no errors or warnings."
- **Issues found:** report counts as `X errors, Y warnings, Z informational`. List every error with file, line, issue ID and message, because errors block release builds. Summarize up to 10 warnings (file, issue ID, short message). Give the HTML report path for each module that has issues (`<module>/build/reports/lint-results-debug.html`).

Warnings alone aren't a failure. Offer to fix any errors.
