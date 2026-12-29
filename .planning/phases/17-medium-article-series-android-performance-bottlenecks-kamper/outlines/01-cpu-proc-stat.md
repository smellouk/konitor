# Article 01: Android CPU Profiling: From `/proc/stat` to Real-Time Monitoring

**Cluster:** Concepts & Philosophy
**Hook:** "Your CPU percentage is a subtraction. Most of the interesting mistakes are in what you subtract." AUTHOR INPUT (optional): replace with a true moment when a CPU number misled you.
**Target read time:** ~7 minutes (~1,600 words)
**Konitor modules featured:** `CpuModule`
**Demo app screen / tag:** `cpu/CpuScreen.kt`, tag `article-01-cpu`

## Talking Points (ordered)

1. **Open on the demo.** Tap "Start CPU load" and four threads start spinning. On an 8-core phone, what should the app's CPU read: 400%, 100% or 50%? All three are defensible, depending on the denominator.
   — why this order: story-first, and the denominator question drives the whole article.
2. **What `/proc/stat` holds.** The first `cpu` line has cumulative tick counters since boot: user, nice, system, idle, iowait, irq, softirq, steal. The kernel gives you history, not a percentage.
   - Konitor reads only that aggregate line, not the per-core lines.
   — why this order: raw material before arithmetic.
3. **What `/proc/<pid>/stat` holds.** Per-process counters. Fields 14-17 are `utime`, `stime`, `cutime`, `cstime`; Konitor adds them to get app time.
   - The last two cover child processes the app has waited for.
   — why this order: the same idea at process scope, needed for `appRatio`.
4. **The math is a delta.** Read twice, subtract, divide.
   - `totalUseRatio = (total - idle) / total`; `appRatio = app / total`, on the deltas.
   - Ratios are 0..1 over ALL cores. One fully busy core out of eight is about 0.125, so four spinning threads on eight cores approach 0.5.
   — why this order: answers the opening question with the two sources just explained.
5. **The first sample is not a sample.** With no earlier reading there is nothing to subtract, so the first read stores a baseline and returns `CpuInfo.INVALID`. The loop also waits one interval before its first read, so the first real value arrives after about two intervals.
   — why this order: a direct consequence of the delta that trips up everyone's first integration.
6. **What modern Android lets you see.** On stock API 26+ SELinux normally blocks `/proc/stat`; some OEM builds still allow it. Konitor checks access and falls back to `/proc/<pid>/stat` alone.
   - In the fallback the total is synthesised from elapsed time x cores, at an assumed 100 ticks per second.
   - Then `totalUseRatio` equals `appRatio`, `userRatio` and `systemRatio` describe your app only, and `ioWaitRatio` is 0.
   - Say it plainly: on those devices this is app CPU, not device CPU.
   — why this order: the honest limit belongs right after the ideal case, before anyone builds an alert on it.
7. **Why not just run `top`?** It starts a process for each reading, needs about a one-second window to produce a real delta, and its text output varies by vendor. Konitor used to do this; article 05 tells that story.
   — why this order: the obvious alternative, answered once the reader can see it does the same subtraction.
8. **Choosing an interval.** Default 1000 ms. Shorter shows spikes but costs more reads and gets coarser: at 100 ticks per second, 250 ms is only 25 ticks per core. Longer is smoother and hides bursts.
   — why this order: tuning only makes sense once deltas and ticks are understood.
9. **`INVALID` is not `UNSUPPORTED`.** `INVALID` (-1.0 in every field) means "no value this time". `UNSUPPORTED` (-2.0) means "this device cannot provide it", and is cached. Both reach your listener. Plotting -1.0 as 0% is a bug.
   — why this order: last concept before the code that needs it.
10. **Back to the demo: read it live, without the middleman.** Start and stop the load and watch `appRatio` rise and fall with no upload and no dashboard in between.
    — why this order: closes the loop from point 1; the single D-07 reference.

## Code Snippets to Include

- **Payload** — `CpuInfo`: fields from `libs/modules/cpu/src/commonMain/kotlin/com/smellouk/konitor/cpu/CpuInfo.kt`.
  ```kotlin
  data class CpuInfo(
      val totalUseRatio: Double,
      val appRatio: Double,
      val userRatio: Double,
      val systemRatio: Double,
      val ioWaitRatio: Double
  ) : Info
  ```
- **The delta** — `ProcCpuInfoSource.getCpuInfoDto`: `libs/modules/cpu/src/androidMain/kotlin/com/smellouk/konitor/cpu/repository/source/ProcCpuInfoSource.kt`. Quote the `totalTime = current.totalTime - previous.totalTime` block; it is ten lines and is the article's thesis.
- **The ratios** — `CpuInfoMapper`: under `libs/modules/cpu/src/commonMain/kotlin/com/smellouk/konitor/cpu/repository/`. A total of zero or less maps to `INVALID` instead of dividing.
- **The source choice** — `CpuInfoRepositoryImpl.getInfo` and `ProcStatAccessibilityProvider.isAccessible`: `libs/modules/cpu/src/androidMain/kotlin/com/smellouk/konitor/cpu/repository/CpuInfoRepositoryImpl.kt`.
- **Install and listen** — `CpuModule`, `addInfoListener<CpuInfo>`:
  ```kotlin
  Konitor.install(CpuModule { intervalInMs = 500L })
  Konitor.addInfoListener<CpuInfo> { info ->
      if (info == CpuInfo.INVALID || info == CpuInfo.UNSUPPORTED) return@addInfoListener
      appCpuLabel.text = "${(info.appRatio * 100).toInt()}% of all cores"
  }
  ```
- **The load generator** — `spinCpu`: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/ui/CpuSpin.kt`, run on four threads by `CpuScreen` (`THREAD_COUNT`). It publishes its result so the compiler cannot remove the loop.

## Demo App Reference

- Screen: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/cpu/CpuScreen.kt`
- Install code: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/MainActivity.kt`
- Tag: `article-01-cpu` (AUTHOR INPUT: confirm it exists)
- Reader path: CPU tab, "Start CPU load", watch the rows, "Stop CPU load".
- Overlay note: the CPU number on the chip climbs, but its colour does not change with load. The overlay also samples through its own engine and settings, so changing `intervalInMs` in `MainActivity` affects the CPU tab, not the chip.
- AUTHOR INPUT: device, core count, API level, and the values you saw idle and under load.

## End CTA

- Set `intervalInMs = 250L`, run the load, and compare with `adb shell top -d 1`. Convert first: `top` reports a process as a percentage of ONE core, `appRatio` is a share of ALL cores, so compare `appRatio * cores * 100`.
- AUTHOR INPUT: your own result of that comparison, if you want to show one.
- Star `github.com/smellouk/konitor`; next: [FPS, Jank, and Frame Drops](02-fps-jank.md).

---
## Series
1. [00-foundation.md](00-foundation.md) — Why I Built Konitor (start here)
2. [01-cpu-proc-stat.md](01-cpu-proc-stat.md) — CPU + /proc/stat
3. [02-fps-jank.md](02-fps-jank.md) — FPS + Jank
4. [03-memory-gc.md](03-memory-gc.md) — Memory + GC
5. [04-thermal-network-anr.md](04-thermal-network-anr.md) — Thermal + Network + ANR
6. [05-case-study-perf-01.md](05-case-study-perf-01.md) — Case study: PERF-01
