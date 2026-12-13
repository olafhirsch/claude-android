---
name: android-add-logging
description: Adds a circular on-device file logger to an Android project, plus a Settings button that shares the log via the Android share sheet and an optional Settings toggle. Use when the user wants field debugging without USB, persistent on-device logs, or a "share debug log" feature.
argument-hint: "[always|settings]"
disable-model-invocation: true
allowed-tools: Read Write Edit Glob Grep Bash(find *) Bash(grep *) Bash(bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" *)
---

# Android Add Logging

This adds `CircularFileLogger`, which mirrors the app's own logcat into two rotating 512 KB files that survive process death. Existing `Log.*` calls are captured unchanged. A "Share debug log" button exports the log via the share sheet (Telegram, email, …). `/android-logcat <file>` can analyze the exported file.

Templates (copy them, then replace the placeholders):
- [templates/CircularFileLogger.kt](templates/CircularFileLogger.kt): the logger. `__PACKAGE__` is the package of the target directory.
- [templates/shareLogFile.kt](templates/shareLogFile.kt): the Settings share function and its imports. `__PACKAGE__` is the app's Kotlin root package, `__UTIL_PACKAGE__` the logger's package.

## 1. Mode

`$ARGUMENTS` selects the mode:
- **`always`:** the logger is on at every launch.
- **`settings`:** the user turns it on and off with a toggle (default off).
- **Empty:** ask the user (AskUserQuestion): always-on, or a Settings toggle? If toggle, ask where it should go (Settings screen, developer menu, other).

## 2. Discover the project

Find, and briefly confirm with the user before editing:
- **Application class:** usually annotated `@HiltAndroidApp`, or `android:name` on `<application>` in the manifest. Its `package` line is the Kotlin root package, which may differ from `applicationId`.
- **Target directory for the logger:** an existing `util` package if there is one, otherwise create `<root>/util`.
- **Manifest:** check whether a `FileProvider` already exists, and if so its paths XML (`android.support.FILE_PROVIDER_PATHS` meta-data).
- **Settings UI:** the Settings Fragment, its layout and its ViewModel. If the screen is Compose rather than a Fragment with view binding, adapt the button and toggle to Compose (`Button`, `Switch`) and keep the same behavior.
- **Count of existing `Log.` calls:** for the report only. They need no changes.

Show the user what you found and the planned file list (logger, Application `onCreate`, FileProvider, share button, toggle if `settings`). Proceed once they confirm.

## 3. Implement

**a. Logger.** Copy `templates/CircularFileLogger.kt` into the target directory and set its package.

**b. Application.onCreate()** (create the override if it's missing; call after `super.onCreate()`):
- `always`: `CircularFileLogger.init(this)`
- `settings`: `CircularFileLogger.init(this, isEnabled = getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean("pref_file_logging_enabled", false))`

If the app already has a preferences store (DataStore or its own SharedPreferences), use that instead of `app_prefs`.

**c. FileProvider.** The share function copies the log into `cacheDir`, so the provider must expose both locations. If no provider exists, add one inside `<application>`:

```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_provider_paths" />
</provider>
```

Create `res/xml/file_provider_paths.xml`, or add the two entries to the existing paths file (never add a second `<provider>`):

```xml
<paths>
    <external-files-path name="logs" path="logs/" />
    <cache-path name="shared_logs" path="." />
</paths>
```

If an existing provider uses a different authority, use that authority in `shareLogFile()`.

**d. Share button.** In the Settings layout add a `MaterialButton` with `android:id="@+id/button_share_log"` and the text "Share debug log" (as a string resource if the app uses them). In the Fragment, add `shareLogFile()` from the template and its imports, and wire the click listener.

**e. Toggle (`settings` mode only).**
- **Layout:** add a `MaterialSwitch` (or `SwitchMaterial` on older Material versions) with id `switch_file_logging`, text "Save debug log to device", above the share button.
- **ViewModel:** add `fun setFileLoggingEnabled(enabled: Boolean)`. It saves `pref_file_logging_enabled` and calls `CircularFileLogger.setEnabled(enabled)`.
- **Fragment:** initialize the switch from the stored pref, and call the ViewModel method in `setOnCheckedChangeListener`.

## 4. Verify

```bash
bash "${CLAUDE_SKILL_DIR}/../android-build/scripts/gradle.sh" assembleDebug 2>&1
```

If the build fails, fix the errors and rebuild. Report success only after `BUILD SUCCESSFUL`. Finish by telling the user where the logs live on the device (`Android/data/<applicationId>/files/logs/`) and that `/android-logcat <file>` can analyze a shared log.
