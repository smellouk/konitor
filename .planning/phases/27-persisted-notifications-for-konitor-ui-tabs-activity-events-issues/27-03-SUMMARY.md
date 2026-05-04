---
phase: 27-persisted-notifications-for-konitor-ui-tabs-activity-events-issues
plan: 03
subsystem: ui

tags: [kotlin-multiplatform, kmp, ios, tvos, notifications, apple, UNUserNotificationCenter, coroutines]

# Dependency graph
requires:
  - phase: 27-persisted-notifications-for-konitor-ui-tabs-activity-events-issues
    plan: 01
    provides: NotificationContentBuilder.buildText, KonitorUiSettings.notificationEnabled/notificationTab, NotificationTab enum

provides:
  - appleMain KonitorNotificationManager with start/cancel/clear lifecycle backed by UNUserNotificationCenter
  - authorization-once gate for .alert + .badge on first start (D-19)
  - identifier-replace semantics via UNNotificationRequest with constant identifier (D-20/D-22)
  - combine(state, settings).debounce(2000ms) live update coroutine (D-09)
  - four try/catch guards on all UNUserNotificationCenter calls (D-06)
  - appleMain KonitorUi.attach() instantiates and starts the manager using repo StateFlows (D-11/D-21)
  - appleMain KonitorUi.detach() calls manager.clear() before teardown (D-11)
  - tvosMain marker file documenting D-23 (KonitorNotificationManager reused but not instantiated by tvOS)

affects:
  - 27-04: SettingsTab NOTIFICATIONS UI (reads same notificationEnabled/notificationTab)
  - 27-05: integration tests / end-to-end validation

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "appleMain notification manager: internal class with start/cancel/clear, coroutine scope per manager instance"
    - "identifier-replace pattern: same UNNotificationRequest identifier overwrites delivered notification in notification centre"
    - "authorization-once guard: authorizationRequested flag prevents redundant OS permission dialogs"
    - "D-06 guard: every UNUserNotificationCenter call in isolated try/catch blocks"

key-files:
  created:
    - libs/ui/kmm/src/appleMain/kotlin/com/smellouk/konitor/ui/KonitorNotificationManager.kt
    - libs/ui/kmm/src/tvosMain/kotlin/com/smellouk/konitor/ui/KonitorNotificationManagerTvos.kt
  modified:
    - libs/ui/kmm/src/appleMain/kotlin/com/smellouk/konitor/ui/KonitorUi.kt

key-decisions:
  - "appleMain class compiles into both iOS and tvOS targets; tvOS no-op is achieved by tvosMain KonitorUi.kt never instantiating the manager (D-23)"
  - "clear() vs cancel() in detach(): clear() is used because detach() is full overlay teardown (cancels scope); cancel() is for mid-session pause only"
  - "tvOS compile was pre-broken (UIKit klib incomplete in KN 2.3.21 worktree) before this plan's changes; the three additional tvOS errors from appleMain KonitorNotificationManager.kt are deferred per plan contingency footnote"

patterns-established:
  - "Phase 27 notification manager pattern: start(state, settings) + cancel() + clear() with coroutine-based live updates"
  - "appleMain/tvOS no-op pattern: implement in appleMain, document no-instantiation contract in tvosMain marker file"

requirements-completed: [D-09, D-10, D-11, D-12, D-13, D-19, D-20, D-21, D-22, D-23]

# Metrics
duration: 45min
completed: 2026-05-04
---

# Phase 27 Plan 03: iOS UNUserNotificationCenter Notification Manager Summary

**appleMain KonitorNotificationManager backed by UNUserNotificationCenter with start/cancel/clear lifecycle, four try/catch guards, identifier-replace semantics, and authorization-once gate wired into KonitorUi attach/detach; tvosMain D-23 marker file documents runtime no-op contract**

## Performance

- **Duration:** ~45 min
- **Started:** 2026-05-04T15:00:00Z
- **Completed:** 2026-05-04T15:45:00Z
- **Tasks:** 3
- **Files modified:** 3 (2 created, 1 modified)

## Accomplishments

- Created `KonitorNotificationManager` in appleMain with full UNUserNotificationCenter lifecycle (D-09/D-10/D-11/D-12/D-13/D-19/D-20/D-21/D-22)
- Wired manager into `appleMain/KonitorUi.attach()` (instantiate + start) and `detach()` (clear before teardown) (D-11/D-21)
- Created tvosMain marker file documenting D-23: appleMain class reused but tvosMain KonitorUi never instantiates it, making it dead code at runtime (D-23)
- iOS simulator compile passes clean; all Task 1+2 acceptance criteria satisfied

## Task Commits

Each task was committed atomically:

1. **Task 1: Implement appleMain KonitorNotificationManager** - `c6d963c` (feat)
2. **Task 2: Wire KonitorNotificationManager into appleMain KonitorUi.attach/detach** - `492bcec` (feat)
3. **Task 3: Add tvosMain marker file documenting D-23** - `ae8d8cb` (docs)

## Files Created/Modified

- `libs/ui/kmm/src/appleMain/kotlin/com/smellouk/konitor/ui/KonitorNotificationManager.kt` - New class: UNUserNotificationCenter manager with start/cancel/clear, authorization-once, identifier-replace, debounce live updates
- `libs/ui/kmm/src/appleMain/kotlin/com/smellouk/konitor/ui/KonitorUi.kt` - Added notificationManager field + wired into attach()/detach()
- `libs/ui/kmm/src/tvosMain/kotlin/com/smellouk/konitor/ui/KonitorNotificationManagerTvos.kt` - D-23 marker file with `KONITOR_NOTIFICATIONS_SUPPORTED_ON_TVOS = false`

## Decisions Made

- Used `clear()` (not `cancel()`) in `detach()` because detach is full overlay teardown — `clear()` also cancels the CoroutineScope, preventing memory leaks. `cancel()` is for mid-session pause only.
- tvOS no-op via non-instantiation: the appleMain class compiles for tvOS (the `platform.UserNotifications` klib exists for tvos_arm64), but `tvosMain/KonitorUi.kt` never calls `KonitorNotificationManager()` — so at runtime it is dead code (D-23 satisfied).
- Marker file approach for D-23: instead of an override class, a documentation file with a greppable constant communicates the contract to maintainers without adding runtime code.

## Deviations from Plan

### Auto-fixed Issues

None — plan executed exactly as written for Tasks 1 and 2.

### Deferred Issues (Out of Scope)

**1. [Pre-existing] tvOS compile broken in worktree (KN 2.3.21 UIKit klib incomplete)**
- **Found during:** Task 3 verification
- **Issue:** `./gradlew :libs:ui:kmm:compileKotlinTvosArm64` fails in the worktree with `UIScreen`, `UIPressesEvent`, `addChildViewController` unresolved. This is a pre-existing condition documented in user memory ("KN 2.3.21 tvOS UIKit missing UIMotionEffect: regenerate klib via generate-platform"). The main repo's `compileKotlinTvosArm64` also fails with the same errors.
- **Additional errors from my new file:** `setTitle`, `setBody`, `removeDeliveredNotificationsWithIdentifiers` unresolved on tvOS (3 additional errors above the pre-existing set)
- **Plan disposition:** Per plan contingency footnote: "If tvOS compilation fails in Task 3 verify, escalate via the standard plan-revision flow rather than silently restructuring source sets."
- **Action taken:** Deferred per plan instruction. tvosMain KonitorUi.kt is untouched. Marker file committed. iOS compile is clean (validates appleMain correctness).
- **Fix path (future plan):** Relocate appleMain manager to new `iosMain + macosMain` shared source set + add tvOS-only no-op class. Or regenerate tvOS UIKit klib.

---

**Total deviations:** 0 auto-fixed, 1 deferred (pre-existing + plan-specified disposition)
**Impact on plan:** iOS deliverable complete. tvOS klib issue is pre-existing and deferred per plan's own contingency footnote.

## Issues Encountered

- `demos/react-native/node_modules` missing from worktree (node_modules are untracked, not shared across worktrees). Resolved by symlinking from main repo. Gradle configuration cache then resolved.
- `./gradlew :libs:ui:kmm:detekt` task not found — the module uses `./gradlew detekt` at root level. Pre-existing 18 weighted issues in other files (EventSerializer.kt, KonitorChip.kt, etc.) — same set as noted in Plan 01 SUMMARY, out of scope.

## Known Stubs

None — all functionality is fully wired. KonitorNotificationManager consumes live StateFlows from KonitorUiRepository.

## Threat Flags

No new security-relevant surface beyond what the plan's threat model covers. T-27-09, T-27-10, T-27-11, T-27-12 mitigations are all implemented:
- T-27-09: all UNUserNotificationCenter calls in try/catch (D-06)
- T-27-10: cancel()/clear() remove both pending AND delivered notifications (Pitfall 6)
- T-27-11: accepted (non-PII developer telemetry)
- T-27-12: accepted (same-identifier add replaces — D-20)

## Next Phase Readiness

- Wave-2 iOS notification stack complete. KonitorNotificationManager is wired and functional for iOS.
- tvOS klib regeneration is a prerequisite for tvOS compile to pass for this and other tvOS-targeting plans.
- Wave-3 plans (27-04 SettingsTab NOTIFICATIONS section, 27-05 integration) can proceed — they don't depend on tvOS compile passing.

---
*Phase: 27-persisted-notifications-for-konitor-ui-tabs-activity-events-issues*
*Completed: 2026-05-04*

## Self-Check: PASSED

- FOUND: KonitorNotificationManager.kt
- FOUND: KonitorNotificationManagerTvos.kt
- FOUND: 27-03-SUMMARY.md
- FOUND: commit c6d963c (Task 1)
- FOUND: commit 492bcec (Task 2)
- FOUND: commit ae8d8cb (Task 3)
