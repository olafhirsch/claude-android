---
name: android-dev
description: Builds and changes Android apps in Kotlin following this toolkit's conventions (Jetpack Compose, MVVM with clean-architecture layers, Hilt, Room, typed Navigation, Coroutines/Flow, fakes-based testing). Use when creating an Android project, screen, ViewModel, repository, Room entity or DAO, Hilt module or navigation route, when writing Android tests, or for any Kotlin/Gradle/AndroidX/Jetpack work.
---

# Android App Development

These are the house conventions. Where something isn't covered here, follow current official Android guidance.

## Defaults

- **Kotlin and Jetpack Compose** for UI. Use Java only when integrating legacy code or SDKs that require it.
- **Versions:** use the latest *stable* AGP, Kotlin, KSP, Compose BOM and AndroidX releases. This skill pins no versions on purpose. Look current ones up (Google Maven, the release pages linked in `references/compatibility.md`), and verify compatibility as described there before writing or changing `libs.versions.toml`. In an existing project, match its versions unless asked to upgrade.
- **SDK levels:** compileSdk and targetSdk at the latest stable API level (Play requires a recent targetSdk), minSdk 26 unless the project or user says otherwise.
- **Build setup:** Kotlin DSL (`.kts`) everywhere, all versions in `gradle/libs.versions.toml`, Compose libraries without versions (from the BOM), KSP rather than KAPT, Java/JVM target 17.
- **applicationId:** `com.fivesixtythree.<appname>`.

## Architecture

Each feature spans three layers:

| Layer | Package | Contains |
|---|---|---|
| UI | `feature.<name>.ui` | Composables, ViewModel, UiState, UiEvent |
| Domain | `core.domain` | Use cases, repository interfaces, domain models |
| Data | `core.data` | Repository implementations, Room, Retrofit, DataStore |

- **UiState is a sealed type** (`Loading` / `Success(data)` / `Error(message)`), not a bundle of `isLoading`/`isError`/`data` fields, because those allow illegal combinations.
- **ViewModels expose `StateFlow`** for state and `SharedFlow` (replay = 0) for one-shot events such as navigation and snackbars. They expose read-only types via `asStateFlow()` / `asSharedFlow()`. No LiveData.
- **Room is the single source of truth.** Network results are written to Room, and the UI observes Room `Flow`s.
- **Repository interfaces live in domain and implementations in data.** Inject the interface.
- **Logic that spans several steps goes into use cases.** ViewModels stay thin and map results to UiState.

Details: `references/architecture.md` (module layout, `networkBoundResource()`, `Result<T>`, `SavedStateHandle`, Hilt modules).

## Library conventions

- **Hilt:** `@HiltViewModel` with constructor injection, so no hand-written ViewModel factories. Interfaces are bound with `@Binds`. `@Provides` is only for types you don't own (Retrofit, OkHttp, the Room database). Scope app-wide dependencies `@Singleton`.
- **Coroutines:** `viewModelScope` in ViewModels, `lifecycleScope` only for UI-bound work, no `GlobalScope`. The repository layer applies `flowOn(Dispatchers.IO)`. Handle errors with `.catch {}` on flows and `try/catch` in `launch`, so exceptions never escape to the scope.
- **Room:** DAO queries return `Flow`, writes are `suspend`, and every schema bump gets an explicit `Migration`. Production code never uses `fallbackToDestructiveMigration()`.
- **Navigation:** Navigation Compose with type-safe `@Serializable` routes and `toRoute()`, not string routes or bundles. Use `hiltViewModel()` inside destinations, and `popUpTo(..) { inclusive = true }` for login/logout flows.
- **Compose:** a stateful route composable holds the ViewModel and collects with `collectAsStateWithLifecycle()`. It passes state and lambdas to a stateless content composable. One-shot events are collected in `LaunchedEffect`. Composables never call repositories or use cases.

Details: `references/jetpack.md` (navigation, DataStore, WorkManager, Paging) and `references/compose.md` (layout, theming, performance, side effects, animation, accessibility, previews).

## Testing

- **Unit tests** cover ViewModels (with a test dispatcher rule), use cases and repositories, using **fakes rather than mocks**. Assert `Flow` emissions with Turbine.
- **Integration tests** cover DAOs against an in-memory Room database.
- **UI tests** use `createComposeRule()`, and `@HiltAndroidTest` when the DI graph is needed.

Details: `references/testing.md`.

## When adding or bumping a dependency

Follow the check in `references/compatibility.md`: Kotlin ↔ KSP ↔ Compose compiler plugin ↔ AGP ↔ Gradle wrapper ↔ JDK. Afterwards, build with `/android-build` to confirm.

## Resources

| File | Contents |
|---|---|
| `references/architecture.md` | Multi-module layout, UiState/UiEvent, Hilt modules, offline-first, `Result<T>`, `SavedStateHandle`, use cases |
| `references/jetpack.md` | Typed navigation, nested graphs, deep links, DataStore, WorkManager, Paging 3 |
| `references/compose.md` | Layouts, Material 3 theming, recomposition performance, side effects, animations, accessibility, previews |
| `references/compatibility.md` | Version-chain rules, where to look up current versions, common build errors, daemon JVM |
| `references/testing.md` | Test dependencies, ViewModel tests, fakes, Room in-memory, Hilt tests, Compose UI tests |
| `examples/ViewModel.kt` | `@HiltViewModel` with UiState, UiEvent, StateFlow, SharedFlow |
| `examples/RoomEntity.kt` | Entity, DAO, Database and Hilt `DatabaseModule` |
| `examples/ComposeScreen.kt` | Stateful route + stateless content, event collection, previews |
