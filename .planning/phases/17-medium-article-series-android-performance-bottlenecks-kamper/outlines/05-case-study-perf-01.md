# Article 05: From 2s CPU Stall to Instant Reads: A Real Android Performance Fix

**Cluster:** Case Studies
**Hook:** "To find out how busy the CPU was, our performance monitor started another program and waited for it."
**Target read time:** ~7 minutes (~1,600 words)
**Konitor modules featured:** `CpuModule`
**Demo app screen / tag:** `cpu/CpuScreen.kt`, tag `article-05-case-study-perf-01`

> Writer note, title (D-16 is locked, but check this): no measurement of "2s" exists in the repository. The planning notes assert it as "two iterations one second apart"; another project document says about 1 second per call. By construction `top -n 2 -d 1` waits about one second between iterations. What IS about 2 seconds is the gap between samples: a 1000 ms interval plus the wait of about 1 second. AUTHOR INPUT: measure it, or explain "2s" in the text as the sampling gap.
> Writer note, evidence (verified in git history; not for the article body): `eefda86` (2026-04-20) introduced `top -n 2 -d 1`; `f831deb` (2026-04-26, labelled PERF-01) removed it; `d345cbd` (same day) rewrote the fallback.

## Talking Points (ordered)

1. **The setup.** PERF-01 is an entry in Konitor's own issue list: the CPU module of a performance library had a performance problem. State the irony once and move on.
   — why this order: story-first, and admitting your own bug earns trust.
2. **How it was found.** PERF-01 was recorded as a known concern before it was fixed.
   - AUTHOR INPUT: what actually drew attention to it (profiling, code review, a slow chart). The repository does not say.
   - Do not write "the UI stuttered": sampling ran off the main thread. The provable symptom is that CPU samples arrived late.
   — why this order: discovery comes before diagnosis, in the order it was lived.
3. **The hypothesis: the measurement is the cost.** Each sample was a full cycle: start a process, wait, read its text, parse it. If the reading takes about as long as the interval, the interval you configured is fiction.
   — why this order: a testable claim leads into the code.
4. **Root cause: why `top` ran twice, and for whom.** The first iteration of `top` is cumulative since boot, so it was thrown away; only the second, one second later, was a real delta. The wait was not an accident, it was the price of a delta.
   - It ran ONLY on API 26+ devices where `/proc/stat` was unreadable. Devices with access already used `ProcCpuInfoSource`, which had existed since the first version of the module.
   — why this order: explains the delay and limits its scope before any fix.
5. **The answer was already in the file.** The app's own CPU came from `/proc/<pid>/stat`, not from `top`. When `top` returned an unusable summary, the code discarded it and built a total from elapsed time and core count. The cheap path existed; it just ran after paying for the expensive one.
   — why this order: the turn in the story, and it makes the final fix feel inevitable.
6. **First fix: fast, and wrong.** The first PERF-01 change removed `top` and read `/proc/stat` directly in the fallback. But the fallback is chosen exactly when `/proc/stat` cannot be read. By the logic of the code, those devices went from a slow number to `INVALID` on every sample.
   - The checks at the time confirmed that the `top` call was gone and that the code compiled. They did not run it on a device that takes that path.
   - AUTHOR INPUT: was this seen on a real device? If not, say "reading the code shows", not "we saw".
   — why this order: the honest middle act; leaving it out would make the story false.
7. **Second fix: ask only for what you are allowed to see.** The fallback now reads `/proc/<pid>/stat` twice, one interval apart, and divides by elapsed time x cores. No child process, no waiting inside the read; the polling interval itself is the delta window.
   — why this order: the resolution, using the insight from point 5.
8. **What was given up.** On restricted devices there is no system-wide CPU, `totalUseRatio` equals `appRatio`, and I/O wait is 0. A smaller true number replaced a slow one that was often unusable.
   — why this order: a trade-off stated right after the win keeps the claim credible.
9. **Verification.** Time one read before and after, on a device where `/proc/stat` is blocked, and compare the real gap between samples with the configured interval.
   - AUTHOR INPUT: before and after per-read time, device, API level, method, number of runs. The repository holds estimates only; print none of them as results.
   — why this order: numbers belong after the reader knows exactly what changed.
10. **Lessons.**
    - Measure the measurement.
    - Test a fix on the device class that runs that code path. "The bad call is gone" is not "the feature works".
    - Read the kernel directly, but know what it lets you see.
    - Do not start processes in a polling loop.
    - Name things for what they do: the class is still called `ShellCpuInfoSource` and no longer uses a shell.
    — why this order: general rules last, each earned by an earlier point.
11. **Close: monitoring without the middleman applies inside the library too.** `top` was a middleman between Konitor and a file it could read itself.
    — why this order: ties the case to the series thesis; the single D-07 reference.

## Code Snippets to Include

- **Before** — `ShellCpuInfoSource.getCpuInfoDto` at `eefda86`, historical; not in the current tree. Condensed:
  ```kotlin
  // Run 2 iterations: the first uses cumulative-since-boot stats and is discarded;
  // the second reports a real delta over the 1-second window between iterations.
  process = Runtime.getRuntime().exec("top -n 2 -d 1")
  ```
- **The routing** — `CpuInfoRepositoryImpl.getInfo`: `libs/modules/cpu/src/androidMain/kotlin/com/smellouk/konitor/cpu/repository/CpuInfoRepositoryImpl.kt`. This `when` explains both the scope of the bug and why the first fix failed.
  ```kotlin
  val dto = when {
      apiLevel < Build.VERSION_CODES.O -> procCpuInfoSource.getCpuInfoDto()
      procStatOk -> procCpuInfoSource.getCpuInfoDto()
      else -> shellCpuInfoSource.getCpuInfoDto()
  }
  ```
- **After** — `ShellCpuInfoSource.getCpuInfoDto`: `libs/modules/cpu/src/androidMain/kotlin/com/smellouk/konitor/cpu/repository/source/ShellCpuInfoSource.kt`. Condensed:
  ```kotlin
  val appDelta = userDelta + sysDelta
  val elapsedMs = (currentTimeMs - cachedTimeMs).coerceAtLeast(1L)
  val numCores = Runtime.getRuntime().availableProcessors()
  // 100 jiffies/sec per core is standard Linux clock tick rate
  val totalTicks = (elapsedMs / 10.0) * numCores
  ```
- **The direct path** — `ProcCpuInfoSource`: `libs/modules/cpu/src/androidMain/kotlin/com/smellouk/konitor/cpu/repository/source/ProcCpuInfoSource.kt`. Reads `/proc/stat` and `/proc/<pid>/stat`; used where access is allowed. Say that it predates the fix.
- **Checking the cadence yourself** — `addInfoListener<CpuInfo>`: log the gap between callbacks. A gap well above `intervalInMs` means the read itself is slow.
  ```kotlin
  var last = SystemClock.elapsedRealtime()
  Konitor.addInfoListener<CpuInfo> {
      val now = SystemClock.elapsedRealtime()
      Log.d("Cadence", "gap=${now - last} ms")
      last = now
  }
  ```

## Demo App Reference

- Screen: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/cpu/CpuScreen.kt`
- Install code: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/MainActivity.kt`
- Tag: `article-05-case-study-perf-01` (AUTHOR INPUT: confirm it exists)
- The demo shows the FIXED behaviour only. Reproducing "before" means building the library at the older commit; do not suggest the demo can toggle it.
- Reader path: CPU tab, "Start CPU load", add the cadence logger, compare the gap with `intervalInMs`.

## End CTA

- Profile your profiler. Take whatever samples your app today, including this library, and time one reading.
- Star `github.com/smellouk/konitor`, and open an issue if you find the next PERF-01.
- New here? Start with [Why I Built Konitor](00-foundation.md).

---
## Series
1. [00-foundation.md](00-foundation.md) — Why I Built Konitor (start here)
2. [01-cpu-proc-stat.md](01-cpu-proc-stat.md) — CPU + /proc/stat
3. [02-fps-jank.md](02-fps-jank.md) — FPS + Jank
4. [03-memory-gc.md](03-memory-gc.md) — Memory + GC
5. [04-thermal-network-anr.md](04-thermal-network-anr.md) — Thermal + Network + ANR
6. [05-case-study-perf-01.md](05-case-study-perf-01.md) — Case study: PERF-01
