# Article 03: Detecting Memory Leaks and GC Pressure with Konitor

**Cluster:** Module Deep-Dives
**Hook:** "Your heap isn't leaking. It's slowly suffocating."
**Target read time:** ~7 minutes (~1,600 words)
**Konitor modules featured:** `MemoryModule`, `GcModule`
**Demo app screen / tag:** `memory/MemoryScreen.kt` and `gc/GcScreen.kt`, tag `article-03-memory-gc`

> Install note to place early in the article: this article uses two modules. Both are installed once, centrally, in the demo's `MainActivity`; the screens only display what the listeners receive (D-15).

## Talking Points (ordered)

1. **Two apps, both "using too much memory".** One keeps everything it allocates. The other keeps nothing and allocates constantly. The first ends in an `OutOfMemoryError`; the second feels slow and never crashes. The demo has a button for each.
   - AUTHOR INPUT (optional): a real leak or churn bug you chased, as the opening.
   — why this order: story-first, and it sets up why one metric is not enough.
2. **Three views of memory.**
   - Heap: `HeapMemoryInfo` (`allocatedInMb`, `maxMemoryInMb`), what the managed runtime uses and may use.
   - PSS: `PssInfo` (`totalPssInMb`, `dalvikPssInMb`, `nativePssInMb`, `otherPssInMb`), the process footprint with shared pages split among their users.
   - RAM: `RamInfo` (`availableRamInMb`, `totalRamInMb`, `lowRamThresholdInMb`, `isLowMemory`), the whole device.
   — why this order: the vocabulary for the rest of the article.
3. **Heap alone lies.** A native buffer or decoder leak can grow the process while the managed heap stays flat. If `nativePssInMb` climbs and `allocatedInMb` does not, look outside Kotlin.
   - Limits: Android 10+ rate-limits the PSS call, so repeated samples may be the same cached value. A missing PSS field is -1.
   — why this order: justifies having three views.
4. **What a leak looks like.** "Alloc 32 MB" keeps a reference to each array, so the heap rises in steps and does not come back. A leak is not a high number; it is a floor that keeps rising after collection.
   - The demo stops at 75% of the heap limit so that it does not crash, and releases everything when you leave the tab.
   — why this order: the first of the two patterns from point 1.
5. **What pressure looks like.** Short-lived arrays make a sawtooth. The heap looks healthy, so you need a different metric: how often the collector runs.
   — why this order: the second pattern, and the reason `GcModule` exists.
6. **`gcCount` versus `gcCountDelta`.** `gcCount` only ever rises; after an hour it says nothing about now. `gcCountDelta` is collections since the previous sample, a rate per interval. The same holds for `gcPauseMs` and `gcPauseMsDelta`.
   - The first sample has no predecessor, so its deltas are 0.
   — why this order: the one distinction that makes the metric usable.
7. **Where the numbers come from, and what they are not.** On API 23+ Konitor reads the runtime statistics `art.gc.gc-count` and `art.gc.gc-time`.
   - `gc-time` is total time the collector ran. ART collects mostly concurrently, so despite the field name `gcPauseMs`, do NOT present it as time the UI was frozen. Use article 02's jank metrics for that.
   - On older versions there is only a heuristic: a heap drop of more than 512 KB counts as a collection, with a pause of 0.
   — why this order: precision before the reader draws conclusions from the live demo.
8. **Making pressure on purpose.** Bursts of 200,000 arrays of 1 KB each, about 195 MB of garbage per burst, repeated until stopped. Only the last 64 arrays are held, so the compiler cannot remove the allocation.
   — why this order: the churn demo mirrors the leak demo.
9. **Read them together.**

   | Heap after collection | `gcCountDelta` | Likely story |
   |---|---|---|
   | rising | low | leak or growing cache |
   | flat | high | churn: allocation in a hot path |
   | rising | high | close to the limit, collector working hard |

   — why this order: the payoff, a small diagnosis table built from points 4-8.
10. **Try both buttons live, without the middleman.** Heap steps on one tab, GC deltas on the other, on your own device. Each load stops when you leave its tab.
    - Overlay note: memory is on the chip by default; GC must be enabled in the overlay's Settings tab.
    — why this order: practice after diagnosis; the single D-07 reference.

## Code Snippets to Include

- **Central install** — `MemoryModule`, `GcModule`: pattern from `demos/android/src/main/java/com/smellouk/konitor/android/MainActivity.kt`. `MemoryModule` needs a `Context` on Android.
  ```kotlin
  Konitor.install(MemoryModule(applicationContext))
  Konitor.install(GcModule)
  ```
- **Memory listener** — `MemoryInfo`: `libs/modules/memory/src/commonMain/kotlin/com/smellouk/konitor/memory/MemoryInfo.kt`.
  ```kotlin
  Konitor.addInfoListener<MemoryInfo> { info ->
      if (info == MemoryInfo.INVALID || info == MemoryInfo.UNSUPPORTED) return@addInfoListener
      heapLabel.text = "${info.heapMemoryInfo.allocatedInMb} / ${info.heapMemoryInfo.maxMemoryInMb} MB"
  }
  ```
- **GC listener** — `GcInfo(gcCount, gcPauseMs, gcCountDelta, gcPauseMsDelta)`, all `Long`: `libs/modules/gc/src/commonMain/kotlin/com/smellouk/konitor/gc/GcInfo.kt`. Each listener guards its own type.
  ```kotlin
  Konitor.addInfoListener<GcInfo> { info ->
      if (info == GcInfo.INVALID || info == GcInfo.UNSUPPORTED) return@addInfoListener
      gcLabel.text = "GCs this interval: ${info.gcCountDelta}"
  }
  ```
- **The leak** — condensed from `MemoryScreen.leak` (the demo adds the 75% limit):
  ```kotlin
  private val leaked = mutableListOf<ByteArray>()

  private fun leak() {
      leaked.add(ByteArray(32 * 1024 * 1024))
  }
  ```
- **The churn** — condensed from `GcScreen.churn`, run on a background thread:
  ```kotlin
  val recentArrays = arrayOfNulls<ByteArray>(64)
  repeat(200_000) { index -> recentArrays[index % 64] = ByteArray(1024) }
  ```
- **The runtime statistic** — `Debug.getRuntimeStat("art.gc.gc-count")`: Android source under `libs/modules/gc/src/androidMain/kotlin/com/smellouk/konitor/gc/repository/`.

## Demo App Reference

- Screens: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/memory/MemoryScreen.kt` ("Alloc 32 MB", "Release and GC") and `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/gc/GcScreen.kt` ("Start GC pressure" / "Stop GC pressure")
- Install code: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/MainActivity.kt`
- Tag: `article-03-memory-gc` (AUTHOR INPUT: confirm it exists)
- Reader path: Memory tab, allocate three times, release; GC tab, start pressure, read "Collections since last sample".
- The GC tab labels `gcPauseMsDelta` "GC time since last sample", which matches point 7.
- AUTHOR INPUT: observed `gcCountDelta` before and during churn, with device and API level.

## End CTA

- Tap "Alloc 32 MB" until the demo refuses. On the way there, which moved first: heap, PSS, `gcCountDelta` or `isLowMemory`?
- AUTHOR INPUT: your own answer from a real run; the outline deliberately does not predict it.
- Star `github.com/smellouk/konitor`; next: [Thermal Throttling, Network Monitoring, and ANR Detection](04-thermal-network-anr.md).

---
## Series
1. [00-foundation.md](00-foundation.md) — Why I Built Konitor (start here)
2. [01-cpu-proc-stat.md](01-cpu-proc-stat.md) — CPU + /proc/stat
3. [02-fps-jank.md](02-fps-jank.md) — FPS + Jank
4. [03-memory-gc.md](03-memory-gc.md) — Memory + GC
5. [04-thermal-network-anr.md](04-thermal-network-anr.md) — Thermal + Network + ANR
6. [05-case-study-perf-01.md](05-case-study-perf-01.md) — Case study: PERF-01
