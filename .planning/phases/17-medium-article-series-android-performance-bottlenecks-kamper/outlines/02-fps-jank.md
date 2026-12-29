# Article 02: FPS, Jank, and Frame Drops: The Metrics Your Users Feel

**Cluster:** Concepts & Philosophy
**Hook:** "Average FPS lies. Worst-frame jank tells the truth."
**Target read time:** ~7 minutes (~1,600 words)
**Konitor modules featured:** `FpsModule`, `JankModule`
**Demo app screen / tag:** `fps/FpsScreen.kt` and `jank/JankScreen.kt`, tag `article-02-fps-jank`

> Install note to place early in the article: this article uses two modules. Both are installed once, centrally, in the demo's `MainActivity`; the screens only display what the listeners receive (D-15).

## Talking Points (ordered)

1. **Open on the stutter.** Freeze the screen for 200 ms while something is moving. You feel it at once. Then look at the FPS number for that second and ask whether it would have worried you.
   - The demo's "Simulate jank" button blocks FIVE consecutive frames for 200 ms each, about a second in total, so FPS drops visibly too. For the single-freeze case in this article, set `JANKY_FRAME_COUNT = 1` in `JankScreen.kt`.
   - AUTHOR INPUT: measured FPS for that second with one frame and with five, device and refresh rate.
   — why this order: the reader feels the gap between number and experience before it is explained.
2. **Every frame has a deadline.** 16.67 ms at 60 Hz, 11.11 ms at 90 Hz, 8.33 ms at 120 Hz. Miss it and the previous frame stays on screen.
   — why this order: the budget is the unit for everything after it.
3. **How FPS is measured.** `FpsModule` posts a `Choreographer` frame callback, re-posts it on every frame, and divides callbacks by elapsed time over a one-second window.
   - Exact claim: this is how often the main thread kept up with vsync. It is not a count of frames your app drew, so an idle screen can report full FPS.
   - The interval is fixed at one second; the builder has no `intervalInMs`.
   — why this order: you can only see what the average hides once you know what it averages.
4. **Why the average lies.** 200 ms is about 12 missed deadlines at 60 Hz. As arithmetic, 48 of 60 callbacks still arrive: a dip that looks like mild slowness spread over a second, not one hard freeze.
   - Blind spot: if the main thread is blocked for a whole window, no callback arrives and the sample is `FpsInfo.INVALID`, not 0. A guard that silently skips it hides the worst case.
   — why this order: the central argument, using points 2 and 3.
5. **Jank measures frames one at a time.** `JankModule` uses the platform's `FrameMetrics` total duration (API 24+; below that you get `INVALID`) and reports three numbers over a rolling window of the last 120 frames.
   — why this order: introduces the alternative right after the average fails.
6. **Reading `JankInfo` correctly.**
   - `worstFrameMs`: the slowest frame in the window. It stays until 120 newer frames push it out, so a value on screen may be old.
   - `droppedFrames`: how many FRAMES were slower than the threshold, not how many vsyncs were missed. One 200 ms freeze can count as one.
   - `jankyFrameRatio`: that count divided by the frames in the window, 0..1.
   — why this order: names are easy to misread, so define them before using them.
7. **Set the threshold for your display.** `jankThresholdMs` defaults to 16 and does not follow the refresh rate. Use 11 for 90 Hz and 8 for 120 Hz, otherwise a 120 Hz device can miss deadlines and look clean.
   — why this order: a correction to point 6 that needs the budgets from point 2.
8. **Use both.** FPS answers "is it smooth in general?" Jank answers "how bad was the worst moment, and how often?" Steady FPS with a high `worstFrameMs` points to one-off blocking work; low FPS with a high `jankyFrameRatio` points to work repeated each frame.
   — why this order: synthesis after both tools are understood.
9. **The usual cause: work on the main thread.** Disk, parsing, locks, large layouts. The demo's busy-wait stands in for all of them.
   — why this order: moves from measuring to fixing.
10. **Watch it live, without the middleman.** With one blocked frame, FPS recovers within a sample while `worstFrameMs` keeps the evidence.
    - Watch FPS on the overlay chip while the Jank tab is open; leaving the tab cancels the simulation.
    - Overlay note: FPS is on the chip by default; jank must be enabled in the overlay's Settings tab.
    — why this order: returns to the opening, now readable; the single D-07 reference.

## Code Snippets to Include

- **Central install** — `FpsModule`, `JankModule`: pattern from `demos/android/src/main/java/com/smellouk/konitor/android/MainActivity.kt`. On Android `JankModule` needs the `Application`; the bare form throws.
  ```kotlin
  Konitor.install(FpsModule)
  Konitor.install(JankModule(application) { jankThresholdMs = 16L })
  ```
- **Listeners** — `FpsInfo.fps: Int`, `JankInfo(droppedFrames: Int, jankyFrameRatio: Float, worstFrameMs: Long)`: `libs/modules/fps/src/commonMain/kotlin/com/smellouk/konitor/fps/FpsInfo.kt`, `libs/modules/jank/src/commonMain/kotlin/com/smellouk/konitor/jank/JankInfo.kt`.
  ```kotlin
  Konitor.addInfoListener<FpsInfo> { info ->
      if (info != FpsInfo.INVALID && info != FpsInfo.UNSUPPORTED) fpsLabel.text = "${info.fps} FPS"
  }
  Konitor.addInfoListener<JankInfo> { info ->
      if (info != JankInfo.INVALID && info != JankInfo.UNSUPPORTED) jankLabel.text = "Worst: ${info.worstFrameMs} ms"
  }
  ```
- **The frame counter** — `FpsChoreographer`, `FrameCounter`: `libs/modules/fps/src/androidMain/kotlin/com/smellouk/konitor/fps/repository/source/FpsChoreographer.kt`. Show the callback re-posting itself; re-check the file before quoting, it is under active change.
- **The frame tracker** — `JankFrameTracker`: under `libs/modules/jank/src/androidMain/kotlin/com/smellouk/konitor/jank/repository/`. Shows the rolling window and the threshold test.
- **The culprit** — main-thread busy-wait, condensed from `JankScreen.busyWait`. The demo runs it inside a `Choreographer` frame callback, not in the click handler, so that the delay belongs to a frame:
  ```kotlin
  val end = System.nanoTime() + 200_000_000L
  while (System.nanoTime() < end) { }
  ```

## Demo App Reference

- Screens: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/fps/FpsScreen.kt` and `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/jank/JankScreen.kt`
- Install code: `konitor-demo/app/src/main/kotlin/com/smellouk/konitordemo/MainActivity.kt`
- Tag: `article-02-fps-jank` (AUTHOR INPUT: confirm it exists)
- Reader path: FPS tab for a baseline, Jank tab, "Simulate jank", read "Janky frames", "Janky ratio" and "Worst frame", with FPS on the overlay chip.
- AUTHOR INPUT: measured `worstFrameMs`, `droppedFrames` and FPS after one tap. Do not assume `worstFrameMs` reads exactly 200, and do not claim that a block in a click handler is measured the same way; observe it.

## End CTA

- In `JankScreen.kt` set `JANKY_FRAME_COUNT = 1`, then change `BLOCK_NANOS` from `200_000_000L` to `50_000_000L`. Can you still feel it? Does FPS show it? Does `worstFrameMs`?
- AUTHOR INPUT: your own 50 ms result, if you want to print an answer.
- Star `github.com/smellouk/konitor`; next: [Detecting Memory Leaks and GC Pressure with Konitor](03-memory-gc.md).

---
## Series
1. [00-foundation.md](00-foundation.md) — Why I Built Konitor (start here)
2. [01-cpu-proc-stat.md](01-cpu-proc-stat.md) — CPU + /proc/stat
3. [02-fps-jank.md](02-fps-jank.md) — FPS + Jank
4. [03-memory-gc.md](03-memory-gc.md) — Memory + GC
5. [04-thermal-network-anr.md](04-thermal-network-anr.md) — Thermal + Network + ANR
6. [05-case-study-perf-01.md](05-case-study-perf-01.md) — Case study: PERF-01
