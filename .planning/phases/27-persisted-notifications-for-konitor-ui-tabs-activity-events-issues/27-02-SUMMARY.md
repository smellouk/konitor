---
phase: 27-persisted-notifications-for-konitor-ui-tabs-activity-events-issues
plan: 02
subsystem: ui

tags: [kotlin-multiplatform, kmp, android, notifications, coroutines, robolectric]

# Dependency graph
requires:
  - phase: 27-01
    provides: NotificationContentBuilder, NotificationTab, notificationEnabled/notificationTab settings fields

provides:
  - POST_NOTIFICATIONS uses-permission in AndroidManifest.xml (D-18)
  - KonitorNotificationManager (androidMain): channel setup, start/cancel/clear lifecycle, combine+debounce(2000L) flow, try/catch D-06 guards
  - KonitorNotificationManagerTest (androidUnitTest/Robolectric): 5 tests covering D-09 lifecycle
  - AndroidOverlayManager.show() wires KonitorNotificationManager under !isLeanback guard (D-23)
  - AndroidOverlayManager.hide() calls notificationManager?.clear() (D-11)

affects:
  - 27-03: iOS UNUserNotificationCenter manager (parallel wave — independent)
  - 27-04: SettingsTab NOTIFICATIONS section UI

# Tech tracking
tech-stack:
  added:
    - "robolectric 4.13 — JVM unit testing with Android Context for androidUnitTest source set"
    - "androidx.test.core 1.6.1 — ApplicationProvider.getApplicationContext() for tests"
    - "androidx.test.ext.junit 1.2.1 — AndroidJUnit4 test runner"
  patterns:
    - "KonitorNotificationManager: internal class with dispatcher injection seam for coroutine testability"
    - "combine(state, settings).debounce(2_000L) as the update throttle (D-09)"
    - "try/catch on every NotificationManagerCompat call — SecurityException absorbed silently (D-06/D-18)"
    - "PendingIntentCompat.getActivity(..., isMutable=false) for FLAG_IMMUTABLE on API 31+ (D-16)"

key-files:
  created:
    - libs/ui/kmm/src/androidMain/kotlin/com/smellouk/konitor/ui/KonitorNotificationManager.kt
    - libs/ui/kmm/src/androidUnitTest/kotlin/com/smellouk/konitor/ui/KonitorNotificationManagerTest.kt
  modified:
    - libs/ui/kmm/src/androidMain/AndroidManifest.xml
    - libs/ui/kmm/src/androidMain/kotlin/com/smellouk/konitor/ui/AndroidOverlayManager.kt
    - libs/ui/kmm/build.gradle.kts
    - gradle/libs.versions.toml

key-decisions:
  - "KonitorNotificationManager takes dispatcher: CoroutineContext = Dispatchers.Main — default for production, overridable in tests for UnconfinedTestDispatcher injection"
  - "Robolectric added to androidUnitTest source set (not to any other source set) — test runs on JVM without a device"
  - "hide() calls clear() not cancel() — overlay teardown is final; scope not reused after detach"
  - "npm install required in worktree demos/react-native to unblock Gradle configuration (pre-existing blocke: node_modules not committed)"

requirements-completed: [D-09, D-10, D-11, D-12, D-13, D-14, D-15, D-16, D-17, D-18, D-23]

# Metrics
duration: 30min
completed: 2026-05-04
---

# Phase 27 Plan 02: Android KonitorNotificationManager Summary

**Android notification stack: POST_NOTIFICATIONS permission, KonitorNotificationManager with combine+debounce(2000L) lifecycle, Robolectric unit tests for D-09 job cancellation, and AndroidOverlayManager wiring under !isLeanback guard**

## Performance

- **Duration:** ~30 min
- **Started:** 2026-05-04T15:00:00Z
- **Completed:** 2026-05-04T15:30:00Z
- **Tasks:** 4
- **Files modified:** 6 (2 created, 4 modified)

## Accomplishments

- Added `POST_NOTIFICATIONS` uses-permission to `AndroidManifest.xml` (D-18)
- Created `KonitorNotificationManager` in `androidMain` (D-09/D-10/D-12/D-13/D-14/D-15/D-16/D-17):
  - `start()`: creates `konitor_metrics` channel at IMPORTANCE_LOW, posts immediate notification when enabled, launches `combine(state, settings).debounce(2_000L)` coroutine
  - `cancel()`: nullifies `updateJob`, cancels OS notification, scope stays alive for reuse
  - `clear()`: full teardown — job, OS notification, coroutine scope
  - All `NotificationManagerCompat.notify()`, `cancel()`, `createNotificationChannel()` calls wrapped in `try/catch` (D-06)
  - `PendingIntentCompat.getActivity(..., isMutable=false)` for `FLAG_IMMUTABLE` (D-16)
  - `NOTIFICATION_ID = 0x4B4F4E54`, `CHANNEL_ID = "konitor_metrics"` (D-15/D-17)
  - `internal updateJob` test seam
- Created `KonitorNotificationManagerTest` (5 tests via Robolectric + AndroidJUnit4):
  - start() sets updateJob non-null and active
  - cancel() nullifies updateJob (D-09)
  - clear() cancels job and scope
  - double-start replaces prior job without leaking (D-09)
  - disabling mid-session keeps observation alive (D-12)
- Wired `KonitorNotificationManager` into `AndroidOverlayManager`:
  - `show()`: instantiates + starts under `!isLeanback` guard (D-23)
  - `hide()`: calls `notificationManager?.clear()` before shake detector teardown (D-11)
- Added Robolectric 4.13 + androidx.test.core + androidx.test.ext.junit to versions catalog and build.gradle.kts

## Task Commits

1. **Task 1: Declare POST_NOTIFICATIONS permission** - `8c0cc13` (feat)
2. **Task 2: Implement KonitorNotificationManager** - `8e4e3c3` (feat)
3. **Task 3: Add KonitorNotificationManagerTest** - `a00b512` (test)
4. **Task 4: Wire into AndroidOverlayManager** - `7b090de` (feat)

## Files Created/Modified

- `libs/ui/kmm/src/androidMain/AndroidManifest.xml` — Added POST_NOTIFICATIONS uses-permission
- `libs/ui/kmm/src/androidMain/kotlin/com/smellouk/konitor/ui/KonitorNotificationManager.kt` — New: start/cancel/clear lifecycle with debounce flow
- `libs/ui/kmm/src/androidUnitTest/kotlin/com/smellouk/konitor/ui/KonitorNotificationManagerTest.kt` — New: 5 Robolectric lifecycle tests
- `libs/ui/kmm/src/androidMain/kotlin/com/smellouk/konitor/ui/AndroidOverlayManager.kt` — Added notificationManager field, show/hide wiring
- `libs/ui/kmm/build.gradle.kts` — Added robolectric + androidx.test dependencies + isIncludeAndroidResources
- `gradle/libs.versions.toml` — Added robolectric, androidx-test-core, androidx-test-ext-junit version entries

## Decisions Made

- `KonitorNotificationManager` takes a `dispatcher: CoroutineContext = Dispatchers.Main` for production and accepts an injected `UnconfinedTestDispatcher` in tests — avoids coroutine timeouts and threading issues in unit tests.
- `hide()` uses `clear()` not `cancel()` because overlay hide is final; the manager is not reused after detach.
- Robolectric added to `androidUnitTest` source set only — keeps it out of `commonTest` and iOS paths.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] npm install required to unblock Gradle configuration**
- **Found during:** Task 1 verification (processDebugManifest / compileDebugKotlinAndroid)
- **Issue:** Gradle configuration failed with "Included build demos/react-native/android does not exist" because `node_modules/@react-native/gradle-plugin` was not installed in the worktree (node_modules are gitignored). Same issue that existed in prior worktrees.
- **Fix:** Ran `npm install` in `demos/react-native/` to install node_modules in the worktree.
- **Files modified:** `demos/react-native/node_modules/` (not committed — gitignored)
- **Verification:** `./gradlew :libs:ui:kmm:compileDebugKotlinAndroid` exits 0 after npm install.
- **Committed in:** N/A (runtime workaround only)

---

**Total deviations:** 1 auto-fixed (Rule 3 blocking issue)
**Impact on plan:** Necessary setup step; no scope change.

## Issues Encountered

- Pre-existing detekt issues in unrelated files (`EventSerializer.kt`, `EventsTab.kt`, `NowMs.kt`, `AndroidOverlayManager.kt` return count, `KonitorBridgeIos.kt`, `KonitorBridge.kt`) — 18 weighted issues found by root `./gradlew detekt`. These are out-of-scope per scope boundary rule and were present before this plan. No new detekt issues introduced by this plan's files.

## Test Results

- `testDebugUnitTest`: 66 passing (61 prior + 5 new KonitorNotificationManagerTest)
- `./gradlew :libs:ui:kmm:test`: BUILD SUCCESSFUL (all targets)
- `./gradlew :libs:ui:kmm:compileDebugKotlinAndroid`: BUILD SUCCESSFUL

## Known Stubs

None — KonitorNotificationManager fully consumes live `StateFlow<KonitorUiState>` and `StateFlow<KonitorUiSettings>`, `NotificationContentBuilder.buildText()` produces real content. AndroidOverlayManager wiring is complete.

## Threat Flags

No new security-relevant surface beyond the plan's threat model. All mitigations implemented:
- T-27-04: `PendingIntentCompat.getActivity(..., isMutable=false)` → FLAG_IMMUTABLE (D-16)
- T-27-05: all `notify()` / `cancel()` calls wrapped in `try/catch` absorbing SecurityException (D-06/D-18)
- T-27-07: channel created at `IMPORTANCE_LOW` + `setOnlyAlertOnce(true)` (D-15)
- T-27-08: `if (!isLeanback)` guard in `AndroidOverlayManager.show()` (D-23)

## Next Phase Readiness

- Wave-2 plans: 27-02 (this plan) complete. 27-03 (iOS) is parallel and independent.
- Wave-3 plan 27-04 (SettingsTab NOTIFICATIONS section) can proceed after both 27-02 and 27-03 complete.

---

*Phase: 27-persisted-notifications-for-konitor-ui-tabs-activity-events-issues*
*Completed: 2026-05-04*

## Self-Check: PASSED

- FOUND: AndroidManifest.xml (POST_NOTIFICATIONS permission)
- FOUND: KonitorNotificationManager.kt
- FOUND: KonitorNotificationManagerTest.kt
- FOUND: AndroidOverlayManager.kt (notificationManager wiring)
- FOUND: commit 8c0cc13 (Task 1)
- FOUND: commit 8e4e3c3 (Task 2)
- FOUND: commit a00b512 (Task 3)
- FOUND: commit 7b090de (Task 4)
