# Konitor Demo

An Android app that causes performance problems on purpose and shows
[Konitor](https://github.com/smellouk/konitor) detecting them. It accompanies an article series on
Android performance monitoring.

## Quick start

Requirements:

- JDK 17
- Android SDK with API 35, located through `ANDROID_HOME`
- A Konitor checkout. By default the build expects this project to be inside it.
- Node.js, because the Konitor build includes its React Native demo. Run this once from the root of
  the Konitor checkout:

  ```bash
  cd demos/react-native && npm install
  ```

Then, from `konitor-demo/`:

```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug
```

The first build is slow because Gradle also configures the whole Konitor repository.
A `local.properties` file with `sdk.dir` only covers the project it sits in, so either use
`ANDROID_HOME` or add the file to both this directory and the Konitor checkout.

## Where Konitor comes from

| Mode | Setting | Status |
|------|---------|--------|
| Local source | `useLocalKonitor=true` (default) | Needs a Konitor checkout |
| Published artifacts | `useLocalKonitor=false` | **Does not work yet: Konitor has not been released** |

Put settings in `local.properties` (not committed) or pass them with `-P`:

```properties
useLocalKonitor=true
# Path to the Konitor checkout, relative to this directory. Default: ..
konitorPath=../konitor
```

After a release, published mode will use `konitorVersion` from `gradle.properties`. The Konitor
overlay will still be missing in that mode, because its artifact (`kmm`) has no publishing setup.
The eight screens do not depend on it.

## What you will see

Each tab shows live readings from one Konitor module and, except for FPS, has a button that causes
the matching problem. In local mode, debug builds also show the Konitor overlay on top.

Continuous loads stop when you switch tabs or leave the app. The memory screen stops allocating at
75% of the heap.

## Screens

Sources are under `app/src/main/kotlin/com/smellouk/konitordemo/`.

| Screen | How to trigger it | What to look for | Article outline |
|--------|-------------------|------------------|-----------------|
| [CPU](app/src/main/kotlin/com/smellouk/konitordemo/cpu/CpuScreen.kt) | Start CPU load (4 threads) | App usage climbs | [01-cpu-proc-stat][01], [05-case-study-perf-01][05] |
| [FPS](app/src/main/kotlin/com/smellouk/konitordemo/fps/FpsScreen.kt) | Simulate jank on the Jank tab | The lowest value drops | [02-fps-jank][02] |
| [Memory](app/src/main/kotlin/com/smellouk/konitordemo/memory/MemoryScreen.kt) | Alloc 32 MB, repeatedly | Heap grows and stays up until released | [03-memory-gc][03] |
| [Network](app/src/main/kotlin/com/smellouk/konitordemo/network/NetworkScreen.kt) | Download 5 MB | App received traffic spikes | [04-thermal-network-anr][04] |
| [Issues](app/src/main/kotlin/com/smellouk/konitordemo/issues/IssuesScreen.kt) | ANR, Crash, Memory pressure, Slow span | An entry per detected issue | [04-thermal-network-anr][04] |
| [Jank](app/src/main/kotlin/com/smellouk/konitordemo/jank/JankScreen.kt) | Simulate jank (5 frames of 200 ms) | Janky frames and worst frame rise | [02-fps-jank][02] |
| [GC](app/src/main/kotlin/com/smellouk/konitordemo/gc/GcScreen.kt) | Start GC pressure | Collections since last sample rise | [03-memory-gc][03] |
| [Thermal](app/src/main/kotlin/com/smellouk/konitordemo/thermal/ThermalScreen.kt) | Start CPU stress | State may leave NONE after several minutes | [04-thermal-network-anr][04] |

For how Konitor itself is put together, start with [00-foundation][00].

[00]: https://github.com/smellouk/konitor/blob/main/.planning/phases/17-medium-article-series-android-performance-bottlenecks-kamper/outlines/00-foundation.md
[01]: https://github.com/smellouk/konitor/blob/main/.planning/phases/17-medium-article-series-android-performance-bottlenecks-kamper/outlines/01-cpu-proc-stat.md
[02]: https://github.com/smellouk/konitor/blob/main/.planning/phases/17-medium-article-series-android-performance-bottlenecks-kamper/outlines/02-fps-jank.md
[03]: https://github.com/smellouk/konitor/blob/main/.planning/phases/17-medium-article-series-android-performance-bottlenecks-kamper/outlines/03-memory-gc.md
[04]: https://github.com/smellouk/konitor/blob/main/.planning/phases/17-medium-article-series-android-performance-bottlenecks-kamper/outlines/04-thermal-network-anr.md
[05]: https://github.com/smellouk/konitor/blob/main/.planning/phases/17-medium-article-series-android-performance-bottlenecks-kamper/outlines/05-case-study-perf-01.md

## Device notes

- **Thermal** needs a physical device with Android 10 or later. Emulators report it as unsupported.
- **Jank** needs Android 7 or later.
- **ANR** blocks the main thread for 6 seconds. If you tap during the freeze, Android may show its
  own "not responding" dialog; choose Wait. Detection is off while a debugger is attached.

## How it is wired

`MainActivity` installs all modules once and forwards each reading to its screen. Screens never touch
the engine. `INVALID` readings are dropped, and `UNSUPPORTED` ones are shown as "Not supported on
this device". `KonitorSession` makes sure that recreating the activity, for example on rotation,
never leaves modules installed twice.

Two settings differ from what a production app should use:

- `crash { chainToPreviousHandler = false }` lets the app survive the Crash button. Keep the default
  in production, otherwise the platform and other crash reporters never see the crash.
- `AnrConfig(thresholdMs = 2_500L)` is lower than the default of 5 seconds so that a 6-second block
  is always caught.

## License

Apache License 2.0, the same as Konitor.
