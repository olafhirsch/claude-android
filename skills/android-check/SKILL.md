---
name: android-check
description: Full Android quality gate that runs build (assembleDebug), unit tests and lint in sequence, stops at the first hard failure, and prints a summary table. Use before committing or when the user asks whether the Android project is in a good state.
allowed-tools: Bash(bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" *) Read
---

# Android Quality Gate

Each step uses the shared Gradle runner (it finds the project root and a JDK):

```bash
bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" <task> 2>&1
```

Exit code 2 means no Android project was found and 3 means no Java was found. Relay the message and stop.

Run the steps in order:

1. **Build** with `assembleDebug`. On failure, show only the meaningful error lines (`e:` / `error:`, the failed task, `What went wrong`), mark the step FAILED and stop. A broken build makes the test and lint results meaningless.
2. **Unit tests** with `test`. Get counts from the JUnit XML results. `test` runs every build variant, so the same tests appear under both `testDebugUnitTest` and `testReleaseUnitTest`. Count only `**/build/test-results/testDebugUnitTest/*.xml` (one set per module, nested modules included), but report a failure from any variant. On failure, list each failing `Class.method` with its assertion message (no full stack traces), mark FAILED and stop.
3. **Lint** with `lint`. This step always runs to completion. Count issues by severity from the XML reports. Each module writes its own report, so read every `**/build/reports/lint-results-debug.xml`, not just `app/`. Issues whose location is under `~/.gradle/caches` come from a dependency, not the app's code. Report them separately and suggest upgrading that library rather than editing code. Warnings alone don't fail the gate; errors do.

Finish with a summary:

```
Android Check — Summary
───────────────────────────────────────────────
  Step          Result      Detail
  Build         ✓ PASSED    (12.3s)
  Tests         ✓ PASSED    47 passed, 0 failed
  Lint          ✗ FAILED    2 errors, 8 warnings
───────────────────────────────────────────────
```

List any lint errors (file, line, ID, message) below the table. If everything passes with zero lint issues, say so in one line ("All clear: ready to commit"). After any failure, offer to fix the issues before the user runs `/android-check` again.
