# Library Compatibility Reference

This file deliberately pins no version numbers, because they go stale. Look up current stable versions from the sources below, then check them against the chains.

## Contents
- [Where to look up versions](#where-to-look-up-versions)
- [Compatibility chains](#compatibility-chains)
- [Check protocol](#check-protocol)
- [Project skeleton](#project-skeleton)
- [Common errors](#common-errors)
- [Dependency debugging commands](#dependency-debugging-commands)
- [Gradle daemon JVM criteria](#gradle-daemon-jvm-criteria)
- [Legacy setups (Kotlin 1.9 / KAPT)](#legacy-setups-kotlin-19--kapt)

---

## Where to look up versions

| What | Source |
|---|---|
| AGP releases and AGP ↔ Gradle ↔ JDK table | https://developer.android.com/build/releases/gradle-plugin |
| AndroidX libraries (Room, Navigation, Lifecycle, Paging…) | https://developer.android.com/jetpack/androidx/versions, or `https://maven.google.com/web/index.html` |
| Compose BOM → library mapping | https://developer.android.com/develop/ui/compose/bom/bom-mapping |
| Kotlin releases | https://kotlinlang.org/docs/releases.html |
| KSP releases and the Kotlin versions each supports | https://github.com/google/ksp/releases |
| Hilt / Dagger | https://github.com/google/dagger/releases |
| Other Maven Central libraries (Retrofit, OkHttp, Turbine, MockK…) | `https://search.maven.org` or the project's GitHub releases |

Pick stable releases, not alpha, beta or RC, unless the user asks otherwise. In an existing project, keep its versions unless asked to upgrade.

---

## Compatibility chains

| Chain | Rule | Failure mode |
|---|---|---|
| Kotlin ↔ Compose compiler | With Kotlin 2.0+, the compiler is the `org.jetbrains.kotlin.plugin.compose` Gradle plugin, at the **same version as Kotlin** | Plugin resolution error or version-mismatch error |
| Kotlin ↔ KSP | KSP must support the project's Kotlin version (see below) | `[ksp] KSP and Kotlin versions are not compatible` or a processor crash |
| AGP ↔ Gradle wrapper | Each AGP release has a minimum Gradle version | Sync fails with "Minimum supported Gradle version is …" |
| AGP ↔ JDK | Recent AGP needs JDK 17+ to run Gradle | `Android Gradle plugin requires Java 17 to run` |
| AGP ↔ Kotlin | AGP 9+ has built-in Kotlin support, so the `org.jetbrains.kotlin.android` plugin isn't applied there. Older AGP needs it, at a version compatible with that AGP | Sync failure or a duplicate Kotlin extension error |
| Compose BOM ↔ `androidx.compose.*` | The BOM pins every Compose artifact, so declare them without versions | Duplicate-class or API mismatch errors |

**KSP versioning.** KSP 1.x releases were named `{kotlin}-1.0.N` and had to match Kotlin exactly. KSP2 releases were first named `{kotlin}-2.0.N`, and later releases are versioned independently of Kotlin. Check the release notes for the Kotlin range each supports. Whatever the scheme, define `ksp` once in `libs.versions.toml` and use it in every module.

---

## Check protocol

Run this whenever you add a dependency or change any version:

1. Read `kotlin`, `ksp`, `agp` and `compose-bom` from `gradle/libs.versions.toml`, and the Gradle version from `gradle/wrapper/gradle-wrapper.properties`.
2. Confirm the `kotlin-compose` plugin uses the Kotlin version. Remove any leftover `composeOptions { kotlinCompilerExtensionVersion }`.
3. Confirm the KSP release supports this Kotlin version.
4. Confirm the Gradle wrapper meets AGP's minimum. Update it with `./gradlew wrapper --gradle-version <v>`.
5. Confirm no `androidx.compose.*` dependency carries its own version.
6. Build, then check for conflicts:
   `./gradlew :app:dependencies --configuration releaseRuntimeClasspath | grep -E " -> |FAILED"`

---

## Project skeleton

Replace each `<…>` with the current stable version you looked up.

```toml
# gradle/libs.versions.toml
# Keep in sync: kotlin-compose plugin = kotlin; ksp must support kotlin;
# the Gradle wrapper must meet agp's minimum; compose-bom pins all androidx.compose.*.
[versions]
agp = "<agp>"
kotlin = "<kotlin>"
ksp = "<ksp>"
compose-bom = "<compose-bom>"
hilt = "<hilt>"
room = "<room>"
navigation = "<navigation>"
kotlinx-serialization = "<kotlinx-serialization>"

[libraries]
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "compose-bom" }
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-android-compiler", version.ref = "hilt" }
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigation" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinx-serialization" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }   # only for AGP < 9
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
room = { id = "androidx.room", version.ref = "room" }
```

```kotlin
// app/build.gradle.kts
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    // alias(libs.plugins.kotlin.android)   // only for AGP < 9
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "com.fivesixtythree.<appname>"
    compileSdk = <latest stable API>
    defaultConfig {
        applicationId = "com.fivesixtythree.<appname>"
        minSdk = 26
        targetSdk = <latest stable API>
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }   // replaces the deprecated kotlinOptions {}
}

room { schemaDirectory("$projectDir/schemas") }

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
}
```

---

## Common errors

**Compose compiler / Kotlin mismatch** (`This version (…) of the Compose Compiler requires Kotlin version …`): the project still uses `composeOptions { kotlinCompilerExtensionVersion }`. Remove it and apply the `kotlin-compose` plugin at the Kotlin version.

**KSP / Kotlin mismatch** (`[ksp] KSP and Kotlin versions are not compatible`): choose a KSP release whose notes list this Kotlin version, set it once in the TOML, then run `./gradlew clean`.

**Gradle too old for AGP** (`Minimum supported Gradle version is X`): run `./gradlew wrapper --gradle-version X` (or newer), then sync again.

**Duplicate kotlin-stdlib classes** (`Duplicate class kotlin.collections.jdk8…`): an old dependency pulls in `kotlin-stdlib-jdk7/jdk8`. Upgrade that dependency first. As a last resort, force the stdlib version with a `resolutionStrategy` in the root build file.

**Hilt generated code missing** (`cannot find symbol … HiltViewModel`, `Hilt_…` not found), check:
1. The `hilt` and `ksp` plugins are applied in the module.
2. It uses `ksp(libs.hilt.compiler)`, not `kapt`.
3. The Application class has `@HiltAndroidApp` and is registered in the manifest.
4. Then `./gradlew clean` and rebuild.

**Typed navigation routes unresolved:** apply the `kotlin-serialization` plugin, add `kotlinx-serialization-json`, and annotate routes with `@Serializable`.

**Room schema export warning or error:** apply the `androidx.room` plugin with `room { schemaDirectory(...) }`, and commit the `schemas/` folder.

---

## Dependency debugging commands

```bash
./gradlew :app:dependencies --configuration releaseRuntimeClasspath           # full tree
./gradlew :app:dependencyInsight --dependency <artifact> --configuration releaseRuntimeClasspath
./gradlew :app:assembleDebug --stacktrace                                      # build with stack traces
```

---

## Gradle daemon JVM criteria

Gradle (8.8+) can separate the JVM that starts `./gradlew` (the client: `JAVA_HOME` or Android Studio's "Gradle JDK") from the JVM that runs the build (the daemon: `gradle/gradle-daemon-jvm.properties`, `toolchainVersion=…`).

- If that file exists, Gradle locates a matching JDK itself, and recent Gradle versions can download one. `JAVA_HOME` only has to be *a* supported JDK.
- `./gradlew updateDaemonJvm` regenerates the file after changing the Java target.
- To diagnose: `./gradlew --status`, `./gradlew --stop` (forces a fresh JVM choice), `./gradlew --info <task> | grep -i jvm`.
- `Could not resolve toolchain with specification {languageVersion=…}` means no matching JDK was found and none could be downloaded. Install that JDK version (e.g. Adoptium) or allow toolchain download.

The toolkit's `gradle.sh` (android-build skill) already falls back to Android Studio's bundled JBR when no JDK is on `PATH`.

---

## Legacy setups (Kotlin 1.9 / KAPT)

These only matter when maintaining old projects. Prefer migrating.

- **Kotlin 1.9.x** has no compose compiler plugin. It needs `composeOptions { kotlinCompilerExtensionVersion = "1.5.x" }` matched to the exact Kotlin version (official map: https://developer.android.com/jetpack/androidx/releases/compose-kotlin). Migrating to Kotlin 2.x means removing `composeOptions` and adding the `kotlin-compose` plugin.
- **KAPT → KSP:** replace the `kotlin-kapt` plugin with `ksp`, change every `kapt(...)` to `ksp(...)` (Hilt, Room and Moshi all support KSP), then `./gradlew clean`.
