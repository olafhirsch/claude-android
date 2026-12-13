---
name: android-test
description: Runs the Android project's JVM unit tests (./gradlew test) and reports pass/fail/skip counts per module, with the assertion message for each failing test. Use when the user asks to run the unit tests or check whether tests pass.
allowed-tools: Bash(bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" *)
---

# Android Unit Tests

```bash
bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" test 2>&1
```

Exit code 2 means no Android project was found and 3 means no Java was found. Relay the message and stop.

Gradle's console output only lists failures. For exact counts, read the `tests`, `failures`, `errors` and `skipped` attributes on `<testsuite>` in the JUnit XML results. `test` runs every build variant, so the same tests appear under both `testDebugUnitTest` and `testReleaseUnitTest`. Count only `**/build/test-results/testDebugUnitTest/*.xml` (one set per module, nested modules included), but report a failure from any variant.

**All pass:** report passed/skipped counts per module and the HTML report path (`<module>/build/reports/tests/testDebugUnitTest/index.html`).

**Any failure:** report `X passed, Y failed, Z skipped`. Then list each failing test as `Class.method` with its assertion or exception message, keeping only the first relevant stack frame. Point to the HTML report and offer to diagnose.
