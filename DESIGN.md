# Minimal Launcher — design

Current architecture and the decisions behind it. Accepted changes go into the decision log at the end.

## Scope

1. **Home** — free-form grid (8 columns) of monochrome icons, only the apps the user picks.
2. **All apps** (swipe →) — search field, A–Z list with letter headers, draggable letter rail, hidden apps.
3. **Music** (swipe →) — one player card per app the user allows, in the user's order.
4. **Usage** (swipe →) — screen time and foreground-service time per app, today or 7 days.
5. **Brake** — selected apps open only after a 5-second pause screen.
6. **Gestures** on home — swipe down for notifications, double-tap to lock.

UI languages: English (default) and Polish, via Android string resources.

## Stack

Kotlin, Jetpack Compose (Material 3, monochrome theme), a single Activity with a `HorizontalPager`, DataStore Preferences, minSdk 29, targetSdk 35. No DI framework: `LauncherApp` (the `Application`) wires the repositories.

## Android systems it touches

| Need | API | Notes |
|---|---|---|
| Be a launcher | `MAIN` + `HOME` + `DEFAULT` intent filter, `launchMode=singleTask` | Home press while in front → page 0. `SetupActivity` (app-list icon) requests `RoleManager.ROLE_HOME`. |
| App list incl. work profile | `LauncherApps.getActivityList(null, user)` for each `UserManager.userProfiles` | Needs a `<queries>` entry for `MAIN`/`LAUNCHER`; without it Android 11+ returns only system apps. |
| Package changes | `LauncherApps.Callback` | Single refresh source; also clears the icon cache. |
| Launching | `LauncherApps.startMainActivity` | Works for work-profile apps too. |
| Monochrome icons | `AdaptiveIconDrawable.monochrome` (API 33) drawn white on a `#262626` tile | Layers are 108dp with the middle 72dp visible, hence 1.5× bounds. Fallback: desaturated badged icon. |
| Media sessions | `MediaSessionManager.getActiveSessions` + `OnActiveSessionsChangedListener` | Requires notification access; `MediaKeyService` is an empty `NotificationListenerService` that only acts as the key. |
| Music app candidates | `queryIntentServices` for `MediaBrowserService` and Media3 session services ∪ packages with live sessions | Declared in `<queries>`. |
| Usage | `UsageStatsManager.queryEvents` | Requires usage access (`PACKAGE_USAGE_STATS`, granted by the user). |
| Notifications gesture | `StatusBarManager.expandNotificationsPanel` via reflection (`EXPAND_STATUS_BAR`) | Fallback: accessibility global action. |
| Lock gesture | `AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN` | `GestureService` reads no window content. |

The app has no `INTERNET` permission.

## Shapes considered

**A. Repositories owned by the Application, one `StateFlow` per source of truth (chosen).**
`AppRepository` owns the app list and icons, `MediaRepository` the sessions, `SettingsStore` the preferences, `UsageRepository` usage queries. Screens combine flows and call actions. Each piece of state has one owner.

**B. `NotificationListenerService` owns music state and pushes into a singleton.**
Rejected: the system controls the service lifecycle (it gets unbound), state would be duplicated between service and UI, and `MediaSessionManager` works from the app process once access is granted.

## Seams

The UI depends on the `Launcher` interface (`AppsApi`, `MediaApi`, `SettingsApi`, `UsageApi`), not on `LauncherApp`. `LauncherApp` implements it with the Android-backed repositories; `FakeLauncher` (tests) implements it with made-up data so screenshots render the real screens without any data from a real phone.

All app launches from the UI go through `LocalLaunch`, which applies the brake. Nothing in the UI calls `AppsApi.launch` directly for a user tap.

## Core types

```kotlin
data class AppKey(val component: ComponentName, val user: UserHandle)   // package alone is ambiguous across profiles
data class AppEntry(val key: AppKey, val label: String, val isWorkProfile: Boolean)  // + searchKey, letter

data class Settings(
    val homeApps: Map<Int, AppKey>,   // cell index (row * 8 + column) → app; empty cells are absent
    val musicApps: List<String>,      // package names in display order
    val hiddenApps: Set<AppKey>,
    val brakedApps: Set<String>,
)

sealed interface PlayerState { Active(...), Idle(packageName) }
data class Usage(val foregroundMs: Long, val serviceMs: Long)
```

Pure, unit-tested functions carry the logic: `drawerModel` and `appOrder(locale)` (A–Z sections and search), `moveTo` / `firstFreeCell` (home grid), `usageFrom` (usage from raw events), `formatDuration`.

## Decision log

- **Home content.** Only apps the user adds (long-press in the A–Z list), not every app.
- **Idle music apps.** An allowed app without a live session shows an “Open” card.
- **Toolchain.** Homebrew JDK 17 + Android command-line tools; builds from the CLI.
- **App visibility.** Missing apps in the A–Z list were caused by Android 11 package visibility; fixed with a `MAIN`/`LAUNCHER` `<queries>` entry.
- **Home reordering.** Drag and drop, then free placement in any cell. One gesture detector per tile (the deepest node consumes moves after a long press) so grid scroll and pager never steal the drag; positions come from `LayoutCoordinates`. Dropping on an occupied cell swaps the two icons. Free cells are outlined while dragging. Older stored lists migrate to cells 0, 1, 2…
- **Music order.** `musicApps` became an ordered list (`music_order`), reordered with a drag handle in the editor; the old unordered set migrates.
- **Usage computed from events**, not daily aggregates (which can mix days on some devices). “Background” is foreground-service time — true background CPU time needs system permissions.
- **Search focus.** The search field can take focus only while the A–Z page is current; otherwise the window's initial focus opened the keyboard over the home screen.
- **Monochrome icons, brake, gestures, hidden apps** added as described above.
- **Language.** All repository text is English. UI strings are resources with English defaults and a Polish translation; `TranslationsTest` fails when a key or format argument is missing. A–Z collation follows the system locale.
- **Releases.** Signed in CI with a key stored only in GitHub secrets; version name from the tag, version code from the workflow run number.
