---
phase: 27-persisted-notifications-for-konitor-ui-tabs-activity-events-issues
plan: 04
subsystem: ui

tags: [kotlin-multiplatform, kmp, android, compose, notifications, settings, ui]

# Dependency graph
requires:
  - phase: 27-persisted-notifications-for-konitor-ui-tabs-activity-events-issues
    plan: 01
    provides: NotificationTab enum + notificationEnabled/notificationTab fields on KonitorUiSettings

provides:
  - NotificationsSection private composable in SettingsTab.kt
  - NOTIFICATIONS settings section rendered above EngineSection in SettingsTab
  - Toggle (KonitorSwitch) bound to cfg.notificationEnabled
  - Tab selector (OptionRow) showing Activity/Events/Issues bound to cfg.notificationTab
  - Tab selector conditionally hidden when notificationEnabled is false (D-04)

affects:
  - 27-02: Android KonitorNotificationManager reads settings.notificationEnabled/notificationTab
  - 27-03: iOS UNUserNotificationCenter manager reads same settings fields
  - 27-05: Any end-to-end verification that opens SettingsTab

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "NotificationsSection: private composable, uses only existing SectionLabel/KonitorSwitch/OptionRow/KonitorTheme tokens — no new design tokens"
    - "Conditional tab selector: if (cfg.notificationEnabled) guards OptionRow rendering (D-04 pattern)"

key-files:
  created: []
  modified:
    - libs/ui/kmm/src/commonMain/kotlin/com/smellouk/konitor/ui/compose/SettingsTab.kt

key-decisions:
  - "NotificationsSection declared as private (not internal) — only used within SettingsTab.kt"
  - "Alignment whitespace for NotificationTab enum options removed to satisfy detekt NoMultipleSpaces rule"
  - "compileDebugKotlinAndroid used for build verification (no JVM target on libs:ui:kmm)"
  - "node_modules symlink created in worktree to fix pre-existing RN includeBuild configuration failure"

patterns-established:
  - "Settings section pattern: SectionLabel + boxed Column with border + inner toggle row + conditional sub-row"

requirements-completed: [D-04]

# Metrics
duration: 15min
completed: 2026-05-04
---

# Phase 27 Plan 04: SettingsTab NotificationsSection Summary

**NotificationsSection composable added to SettingsTab — toggle + conditional tab selector (Activity/Events/Issues) bound to KonitorUiSettings fields, rendered above EngineSection**

## Performance

- **Duration:** ~15 min
- **Started:** 2026-05-04T14:40:00Z
- **Completed:** 2026-05-04T14:55:00Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments

- Added `NotificationsSection` private composable at the bottom of `SettingsTab.kt` (D-04)
- Inserted `NotificationsSection(cfg, onSettingsChange)` call before `EngineSection(...)` in SettingsTab Column
- Toggle row: `KonitorSwitch` bound to `cfg.notificationEnabled`, calls `onSettingsChange(cfg.copy(notificationEnabled = it))`
- Tab selector: `OptionRow` with Activity/Events/Issues options bound to `cfg.notificationTab`, hidden when `notificationEnabled == false`
- Added 9 new imports (background, border, padding, RoundedCornerShape, Text, clip, FontWeight, sp, NotificationTab)
- All 10 acceptance criteria pass; Android debug compile passes; no new detekt violations

## Task Commits

Each task was committed atomically:

1. **Task 1: Add NotificationsSection composable + insert into SettingsTab** - `2e3bcc9` (feat)

## Files Created/Modified

- `libs/ui/kmm/src/commonMain/kotlin/com/smellouk/konitor/ui/compose/SettingsTab.kt` — Added 9 imports, `NotificationsSection(cfg, onSettingsChange)` call above EngineSection, and private `NotificationsSection` composable at file bottom

## Decisions Made

- `NotificationsSection` declared as `private` (not `internal`) — it is only referenced within `SettingsTab.kt` and there is no cross-file usage.
- Alignment-padding spaces on `NotificationTab.EVENTS` and `NotificationTab.ISSUES` lines were removed to satisfy detekt `NoMultipleSpaces` rule (the plan spec included them for visual alignment but detekt disallows it).

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Removed alignment spaces on EVENTS/ISSUES option lines**
- **Found during:** Task 1 (detekt run after first write)
- **Issue:** Plan spec included extra spaces (`NotificationTab.EVENTS   to "Events"`) for column alignment. Detekt `NoMultipleSpaces` rule flags these as violations at `SettingsTab.kt:337:52` and `338:52`.
- **Fix:** Removed the alignment spaces: `NotificationTab.EVENTS to "Events"` and `NotificationTab.ISSUES to "Issues"`.
- **Files modified:** `libs/ui/kmm/src/commonMain/kotlin/com/smellouk/konitor/ui/compose/SettingsTab.kt`
- **Verification:** Detekt reports no SettingsTab violations after fix.
- **Committed in:** `2e3bcc9` (Task 1 commit)

**2. [Rule 3 - Blocking] Created node_modules symlink in worktree for RN gradle plugin**
- **Found during:** Task 1 (compileDebugKotlinAndroid attempt)
- **Issue:** `demos/react-native/android/settings.gradle` includes `node_modules/@react-native/gradle-plugin` which doesn't exist in this git worktree (only in the main repo checkout). `./gradlew :libs:ui:kmm:compileDebugKotlinAndroid` failed with "Included build does not exist" during settings evaluation.
- **Fix:** Created symlink: `ln -sfn /path/to/main/demos/react-native/node_modules worktree/demos/react-native/node_modules`
- **Files modified:** None (symlink only, not tracked by git)
- **Verification:** `./gradlew :libs:ui:kmm:compileDebugKotlinAndroid` exits 0 (BUILD SUCCESSFUL in 15s, 134 tasks).
- **Committed in:** N/A (runtime environment fix only)

---

**Total deviations:** 2 auto-fixed (1 Rule 1 detekt compliance fix, 1 Rule 3 blocking environment fix)
**Impact on plan:** Both fixes necessary for correctness. No scope creep.

## Issues Encountered

- Pre-existing detekt issues in `EventsTab.kt`, `EventSerializer.kt`, `AndroidOverlayManager.kt`, `NowMs.kt`, `KonitorBridgeIos.kt`, `KonitorBridge.kt` — 15 weighted issues found. These are out-of-scope, pre-existing per scope boundary rule, and were already documented in Plan 01 Summary.

## Known Stubs

None — all fields are wired: `NotificationsSection` reads and writes `cfg.notificationEnabled` and `cfg.notificationTab` directly via `onSettingsChange(cfg.copy(...))`. No hardcoded or mock data.

## Threat Flags

No new security-relevant surface introduced. All threats (T-27-13, T-27-14, T-27-15) are accepted per the plan's threat model:
- `OptionRow<NotificationTab>` is statically typed — no free-form string input
- `KonitorSwitch` accepts Boolean only
- No metric data or PII rendered in this section

## Next Phase Readiness

- SettingsTab now exposes the full notification UI — host developers can toggle notifications and pick the active tab.
- Wave-2 plans (27-02 Android, 27-03 iOS) can read `settings.notificationEnabled` and `settings.notificationTab` from `SettingsRepository.settings` to control platform notification posting.
- Plan 27-05 (end-to-end verification) can now validate the full settings → notification manager → system notification flow.
- No blockers.

---
*Phase: 27-persisted-notifications-for-konitor-ui-tabs-activity-events-issues*
*Completed: 2026-05-04*

## Self-Check: PASSED

- FOUND: SettingsTab.kt
- FOUND: 27-04-SUMMARY.md
- FOUND: commit 2e3bcc9 (Task 1 — feat(ui): add NotificationsSection composable to SettingsTab)
