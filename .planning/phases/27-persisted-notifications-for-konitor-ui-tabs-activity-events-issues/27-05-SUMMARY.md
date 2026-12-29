---
phase: 27-persisted-notifications-for-konitor-ui-tabs-activity-events-issues
plan: 05
subsystem: ui
completed: 2026-12-29
---

# Phase 27 Plan 05: Verification Summary

**Android verified on an Android 13 emulator. iOS compiles but was not checked on a simulator or device.**

| Step | Result |
|------|--------|
| Permission prompt | Pass, after the demo was changed to request it |
| Notification appears with live metrics | Pass |
| Tap opens KonitorPanelActivity | Pass |
| Settings section above Engine; Activity, Events, Issues switch within 3 s | Pass |
| Toggle off and on | Pass |
| Swiping the app away removes it; relaunch restores it with the chosen tab | Failed at first, fixed, then pass |
| Crashes | None |

## Fixed during verification

- The collapsed notification had no metrics.
- The notification outlived the app: the foreground service kept it after the task was removed.
- The slow start detector counted time in the background, so returning to the app was reported as a slow start.

## Deviation from the plan

D-14 ("no foreground service") no longer holds. A colorized notification needs foreground status on Android 12+,
so KonitorMonitorService was added. If foreground status is refused, the notification stays a plain one.

## Not verified

- iOS notification on a simulator or device
- Android 14 permission rules and the Android 15 six-hour `dataSync` limit on a real system (handled in code)
