# Article 04: Thermal Throttling, Network Monitoring, and ANR Detection

**Cluster:** Module Deep-Dives
**Hook:** "Your app isn't slow. Your device is on fire — and it never told you."
**Target read time:** ~7 minutes (~1,600 words)
**Konitor modules featured:** `ThermalModule`, `NetworkModule`, `IssuesModule`
**Demo app screen / tag:** `thermal/ThermalScreen.kt`, `network/NetworkScreen.kt`, `issues/IssuesScreen.kt`, tag `article-04-thermal-network-anr`

> Install note to place early in the article: this article uses three modules. All are installed once, centrally, in the demo's `MainActivity`; the screens only display what the listeners receive (D-15).

## Talking Points (ordered)

1. **The bug that is not in your code.** The same build is smooth in the morning and slow after twenty minutes of use. Nothing changed except temperature. The article covers three such outside causes: heat, traffic, and a main thread that stopped answering.
   - AUTHOR INPUT (optional): a real case. Without one, present this as a scenario.
   — why this order: story-first, and it is the thread joining three unrelated modules.
2. **Thermal: the signal.** `ThermalInfo.state` goes `NONE`, `LIGHT`, `MODERATE`, `SEVERE`, `CRITICAL`, `EMERGENCY`, `SHUTDOWN`; `isThrottling` is true from `MODERATE` upward. What the device does at each level is vendor policy, so do not promise specific clock limits.
   - `temperatureC` is the BATTERY temperature, not the CPU's.
   - `isThrottling` is also true for `UNKNOWN`; check `state` too.
   — why this order: heat is the hook, so it goes first.
3. **Why it matters to a profiler.** On a throttled device, a benchmark compares temperatures, not code. Record `state` next to every CPU or frame measurement.
   - If you want to show a slowdown figure, AUTHOR INPUT: measure it. Do not write "half the speed" from memory.
   — why this order: gives the signal a use beyond curiosity.
4. **Thermal gotcha: the emulator.** On an emulator, and below API 29, Konitor reports `ThermalInfo.UNSUPPORTED`, not `NONE`. "Cannot measure" and "cool" are different answers. A physical device is required.
   — why this order: must come before the reader runs the demo and thinks it is broken.
5. **Network: two scopes.** `rxAppInMb` / `txAppInMb` are your app; `rxSystemTotalInMb` / `txSystemTotalInMb` are the whole device. High system traffic with low app traffic means somebody else is using the link.
   - Despite "Total", all four are deltas per interval. With the default 1000 ms they read as MB per second.
   - It is a byte counter, not a request inspector: no URLs, no latency.
   — why this order: the second outside cause, from simplest question to its limits.
6. **Three ways to have no number.** `NetworkInfo.INVALID` (-1, including the first sample), `NetworkInfo.UNSUPPORTED` (-2), and `NetworkInfo.NOT_SUPPORTED` (-100, what Android emits when the traffic counters are missing). Guard all three or your chart will go negative.
   — why this order: a sentinel trap that belongs with the metric it affects.
7. **ANR: detecting silence.** The detector posts a tick to the main thread, sleeps for `thresholdMs` (default 5000), then checks whether the tick ran. If not, it records an issue with the main thread's stack.
   - It is a sampler. With the 5000 ms default, a 6-second block is caught only if a window begins in roughly its first second, about one time in five. A block of at least twice the threshold is always caught, which is why the demo uses `AnrConfig(thresholdMs = 2_500L)` with its 6-second block.
   - It reports a blocked main thread; it does not promise to fire before, or together with, the system dialog.
   - With `ignoreWhenDebuggerAttached = true` (the default) it stays quiet under a debugger.
   — why this order: the most severe symptom last, with its mechanism before its config.
8. **`IssuesModule` is a family.** ANR, slow start, StrictMode, crashes, memory pressure, dropped frames and slow spans, all delivered as `IssueInfo`. Detectors are ON by default; configure or disable them individually.
   - Listeners for `IssueInfo` run on the detector's thread. Switch to the main thread before touching views.
   — why this order: generalises from ANR to the module.
9. **Production callout: `chainToPreviousHandler`.** The demo sets it to `false` so the crash button is contained. In a real app leave it at the default, `true`. With `false`, the handler installed before Konitor never runs: your crash reporter goes silent, and so does the system's own handling.
   - Give this its own boxed callout; it is the one snippet that is dangerous to copy.
   — why this order: directly after the module that contains it, before readers copy the install code.
10. **Run all three live, without the middleman.** CPU stress on a physical device, a 5 MB download, a blocked main thread.
    - Overlay note: network and issues are on the chip by default, and the issue badge turns red once an issue is recorded. Thermal must be enabled in the overlay's Settings tab.
    — why this order: hands-on after the caveats; the single D-07 reference.

## Code Snippets to Include

- **Central install** — `ThermalModule`, `NetworkModule`, `IssuesModule`: adapted from `demos/android/src/main/java/com/smellouk/konitor/android/MainActivity.kt`. Print this production-safe form; show the demo's override only inside the callout.
  ```kotlin
  Konitor.install(ThermalModule(applicationContext))
  Konitor.install(NetworkModule)
  Konitor.install(
      IssuesModule(
          context = applicationContext,
          anr = AnrConfig(thresholdMs = 5_000L)
      ) {
          crash { chainToPreviousHandler = true } // the default; the demo app uses false
      }
  )
  ```
- **Thermal listener** — `ThermalInfo`, `ThermalState`: `libs/modules/thermal/src/commonMain/kotlin/com/smellouk/konitor/thermal/ThermalInfo.kt`.
  ```kotlin
  Konitor.addInfoListener<ThermalInfo> { info ->
      thermalLabel.text = when (info) {
          ThermalInfo.INVALID -> "No reading yet"
          ThermalInfo.UNSUPPORTED -> "Needs a physical device on API 29+"
          else -> info.state.name
      }
  }
  ```
- **Network listener with every guard** — `NetworkInfo`: `libs/modules/network/src/commonMain/kotlin/com/smellouk/konitor/network/NetworkInfo.kt`.
  ```kotlin
  Konitor.addInfoListener<NetworkInfo> { info ->
      if (info == NetworkInfo.INVALID ||
          info == NetworkInfo.UNSUPPORTED ||
          info == NetworkInfo.NOT_SUPPORTED
      ) return@addInfoListener
      networkLabel.text = "App: ${info.rxAppInMb} MB down"
  }
  ```
- **Issue listener** — `IssueInfo.issue`, fields `type`, `severity`, `message`, `durationMs`:
  ```kotlin
  Konitor.addInfoListener<IssueInfo> { info ->
      runOnUiThread { issueLabel.text = "${info.issue.type}: ${info.issue.message}" }
  }
  ```
- **The ANR trigger** — from `IssuesScreen`, constant inlined; a click handler runs on the main thread:
  ```kotlin
  view.findViewById<View>(R.id.issuesAnrButton).setOnClickListener { Thread.sleep(6_000L) }
  ```
- **The watchdog loop** — `AnrDetector`: `libs/modules/issues/src/androidMain/kotlin/com/smellouk/konitor/issues/detector/AnrDetector.kt`. Quote the post / sleep / check sequence for point 7.

## Demo App Reference

- Screens, under `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/`: `thermal/ThermalScreen.kt` ("Start CPU stress"), `network/NetworkScreen.kt` ("Download 5 MB"), `issues/IssuesScreen.kt` ("ANR", "Crash", "Memory pressure", "Slow span")
- Install code: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/MainActivity.kt`
- Tag: `article-04-thermal-network-anr` (AUTHOR INPUT: confirm it exists)
- The download uses a public Cloudflare speed-test URL; tell readers it needs a connection and uses about 5 MB.
- AUTHOR INPUT: a thermal run on a named physical device: which state, after how long.
- AUTHOR INPUT: confirm on a device that "ANR" records an issue on every tap (point 7 predicts it), and whether the system dialog appears as well.

## End CTA

- Trigger the ANR twice: once from the launcher, once with the debugger attached. The second is silent by design (`ignoreWhenDebuggerAttached = true`). In your own app, keep the block at least twice the threshold so that the comparison is not down to sampling luck.
- Star `github.com/smellouk/konitor`; next: [From 2s CPU Stall to Instant Reads](05-case-study-perf-01.md).

---
## Series
1. [00-foundation.md](00-foundation.md) — Why I Built Konitor (start here)
2. [01-cpu-proc-stat.md](01-cpu-proc-stat.md) — CPU + /proc/stat
3. [02-fps-jank.md](02-fps-jank.md) — FPS + Jank
4. [03-memory-gc.md](03-memory-gc.md) — Memory + GC
5. [04-thermal-network-anr.md](04-thermal-network-anr.md) — Thermal + Network + ANR
6. [05-case-study-perf-01.md](05-case-study-perf-01.md) — Case study: PERF-01
