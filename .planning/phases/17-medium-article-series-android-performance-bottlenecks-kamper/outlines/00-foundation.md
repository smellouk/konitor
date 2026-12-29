# Article 00: Why I Built Konitor: Real-Time Android Performance Monitoring Without the Middleman

**Cluster:** Foundation (publish first; every other article links back here)
**Hook:** AUTHOR INPUT: one true sentence about the bug that started this. Candidate, only if it is true for you: "Every performance bug I ever fixed was found locally. Every one I missed was invisible until users complained."
**Target read time:** ~7 minutes (~1,600 words)
**Konitor modules featured:** `CpuModule`, `FpsModule`, `MemoryModule`, `NetworkModule`, `JankModule`, `GcModule`, `ThermalModule`, `IssuesModule` (overview only)
**Demo app screen / tag:** whole app, `main` branch of `konitor-demo` (no per-article tag)

> Writer note: the AI / vibe-coding arc is the thesis of THIS article only (D-13). Articles 01-05 say "without the middleman" once and do not repeat the arc.
> Writer note: this is the only article where hosted services may be named, briefly, to explain what "middleman" means. No feature comparison, no table, no ranking (D-03).

## Talking Points (ordered)

1. **The bug that started it.** Open in the middle of the story: what the user saw, what the tools at hand did not show, how long it took.
   - AUTHOR INPUT: the real incident (app type, symptom, how it was found, what it cost). Do not write this section without it.
   — why this order: a concrete failure earns the reader's attention before any tool is named (D-04).
2. **AI-generated code changes who has looked at the code.** Assistants such as Copilot and Cursor, and "vibe coding" generally, produce code that compiles, passes review on readability, and may never have been watched while running.
   - Examples that are easy to miss in a diff: work on the main thread, allocation inside a draw or bind path, a polling loop with no cancellation.
   - Frame it as an argument, not a statistic. No numbers unless sourced.
   - AUTHOR INPUT: one regression you actually saw in AI-generated code, or keep the section general.
   — why this order: it explains why the opening story is becoming a common problem, not a personal one.
3. **The answer is not less AI, it is a shorter feedback loop.** If code is written faster, the behaviour has to be visible just as fast: on the device, while you tap.
   — why this order: turns the problem into a requirement that the rest of the article satisfies.
4. **The middleman problem.** Hosted performance services (Firebase Perf, Datadog, Kotzilla, New Relic) answer "what happened to my users?" They sit between the device and the developer: account, upload, processing, dashboard.
   - Be fair: that is the right shape for fleet-wide data. It is the wrong shape for "what did the line I just wrote do?"
   - One paragraph, then move on.
   — why this order: the reader now has the requirement, so the gap is obvious.
5. **Konitor: real-time monitoring without the middleman.** It runs in-process, delivers samples to your own listeners, needs no account and no backend, and works offline. The optional debug overlay shows the values over your app.
   - Precision: forwarding is opt-in. Integration modules exist under `libs/integrations/` and do nothing unless you add one with `addIntegration`.
   — why this order: the thesis lands right after the gap it fills.
6. **Design rule one: monitoring must not destabilise the host.** Exceptions thrown while reading a metric are caught in the polling loop, and a failed read is reported as `INVALID` instead of crashing.
   - Be exact about the limit: an exception thrown inside *your* listener is your exception. The loop does not wrap listeners.
   - Forward reference: article 05 shows Konitor breaking the spirit of this rule, and what that taught.
   — why this order: the first objection from a senior engineer is "what does it cost me?"
7. **Design rule two: you install only what you want.** Each metric is a separate module, and nothing is auto-discovered. An app that needs CPU and jank pays for CPU and jank.
   - Gotcha: install modules before adding listeners. `addInfoListener` for a module that is not installed only logs a message and drops the listener.
   — why this order: follows from rule one; small surface, small risk.
8. **Design rule three: one API, several platforms.** Kotlin Multiplatform with `expect`/`actual`: Android, iOS, macOS, tvOS, JVM, JS and Wasm. This series is about Android, and platform support differs per metric.
   — why this order: context, not the pitch; the audience is Android first.
9. **What it looks like when it works.** The demo app, one tab per module, each tab with a button that causes the problem it measures.
   - The overlay chip shows CPU, GPU, FPS, memory, network and an issue count by default. Jank, GC and thermal are off until enabled in its Settings tab.
   - AUTHOR INPUT: screenshot or short GIF of the chip over the demo app.
   — why this order: proof after principles, and it sets up the call to action.
10. **Where the series goes.** One line per article (use the Series list below), then the invitation to start with whichever symptom the reader has now.
    — why this order: closes on the reader's next step.

## Code Snippets to Include

- **Central install** — `Konitor`, `install`: trimmed from `demos/android/src/main/java/com/smellouk/konitor/android/MainActivity.kt` (`setupKonitor()`). `MemoryModule`, `JankModule` and `ThermalModule` take an argument on Android; the bare forms throw.
  ```kotlin
  Konitor.apply {
      install(CpuModule)
      install(FpsModule)
      install(MemoryModule(applicationContext))
      install(JankModule(application))
  }
  ```
- **Lifecycle** — `lifecycle.addObserver(Konitor)`: same function. On Android `Konitor` is a `DefaultLifecycleObserver` (`libs/engine/src/androidMain/kotlin/com/smellouk/konitor/Konitor.kt`): starts in `onResume`, stops in `onStop`, clears in `onDestroy`. `konitor-demo` instead calls `Konitor.start()` / `stop()` / `clear()` through its own `KonitorSession.kt`; print the one-line form and do not say the demo uses it.
- **Listener** — `addInfoListener<CpuInfo>`: same function.
  ```kotlin
  Konitor.addInfoListener<CpuInfo> { info ->
      if (info == CpuInfo.INVALID || info == CpuInfo.UNSUPPORTED) return@addInfoListener
      cpuLabel.text = "App CPU: ${(info.appRatio * 100).toInt()}%"
  }
  ```
  `INVALID` and `UNSUPPORTED` are delivered to listeners, so the guard is part of the example, not decoration.
- **Module configuration** — `CpuModule { intervalInMs = 500L }`: shows the DSL in one line. Defaults are in `libs/modules/cpu/src/commonMain/kotlin/com/smellouk/konitor/cpu/CpuConfig.kt`.
- **The polling loop, as a short excerpt** — `Watcher.startWatching`: `libs/api/src/commonMain/kotlin/com/smellouk/konitor/api/Watcher.kt`. Supports point 6; quote it from the file at publication time.

> Do not print dependency coordinates as if they resolve. AUTHOR INPUT: how readers obtain the library on publication day (Maven Central status, or build from source).

## Demo App Reference

- Repo: `github.com/smellouk/konitor-demo` (AUTHOR INPUT: confirm it is public before publishing).
- Install code: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/MainActivity.kt`.
- Screens: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/{cpu,fps,memory,jank,network,gc,thermal,issues}/<Name>Screen.kt`.
- Reader path: launch, open the CPU tab, tap "Start CPU load", watch the values change.

## End CTA

- Clone the demo app and break something on purpose.
- Star `github.com/smellouk/konitor`.
- Next: [Android CPU Profiling: From `/proc/stat` to Real-Time Monitoring](01-cpu-proc-stat.md).

---
## Series
0. This article: the problem, the approach, the rules
1. [01-cpu-proc-stat.md](01-cpu-proc-stat.md) — Concepts & Philosophy: what the kernel tells you about CPU
2. [02-fps-jank.md](02-fps-jank.md) — Concepts & Philosophy: average FPS and the frames it hides
3. [03-memory-gc.md](03-memory-gc.md) — Module Deep-Dive: heap, PSS, RAM and garbage collection
4. [04-thermal-network-anr.md](04-thermal-network-anr.md) — Module Deep-Dive: heat, traffic and blocked main threads
5. [05-case-study-perf-01.md](05-case-study-perf-01.md) — Case Study: PERF-01, a performance bug inside the performance monitor
