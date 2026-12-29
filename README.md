# Konitor

[![License](https://img.shields.io/github/license/smellouk/konitor)](LICENSE.txt)
[![CI](https://img.shields.io/github/actions/workflow/status/smellouk/konitor/pull-request.yml?branch=main&label=CI)](https://github.com/smellouk/konitor/actions/workflows/pull-request.yml)
[![Issues](https://img.shields.io/github/issues/smellouk/konitor)](https://github.com/smellouk/konitor/issues)
[![Stars](https://img.shields.io/github/stars/smellouk/konitor?style=social)](https://github.com/smellouk/konitor/stargazers)

**See how your app performs while you use it.** Konitor is a Kotlin Multiplatform library that reports CPU, GPU, FPS, memory, network, jank, garbage collection, thermal state, and issues such as ANRs and crashes, all through one listener API.

<img src="screenshots/overlay.gif" width="260" align="right" alt="The Konitor chip expanding into the full panel on Android"/>

- **Nine independent modules.** Install only the metrics you need.
- **A debug overlay for Android, iOS, and tvOS.** On Android it needs no code at all.
- **Runs on** Android, iOS, tvOS, macOS, JVM, and Web (JS and Wasm), with packages for React Native and Flutter.
- **Built not to break your app.** Platform calls are guarded; a metric that cannot be read is reported as invalid or unsupported instead of throwing.
- **Forwards to your tools.** Sentry, Firebase Crashlytics, and any OpenTelemetry backend.

> [!NOTE]
> Konitor has not been published to Maven Central, npm, or pub.dev yet. For now, [build it from source](#try-it-from-source). The coordinates in this README are the planned ones.

<br clear="right"/>

**Contents:** [Try it from source](#try-it-from-source) · [Quick start](#quick-start) · [Modules and platforms](#modules-and-platforms) · [Custom events](#custom-events) · [Debug overlay](#debug-overlay) · [React Native](#react-native) · [Flutter](#flutter) · [Service integrations](#service-integrations) · [Contributing](#contributing)

## Try it from source

You need JDK 17 and, for the Android demo, the Android SDK.

```bash
git clone https://github.com/smellouk/konitor.git
cd konitor
./gradlew :demos:android:installDebug   # with a device or emulator connected
```

There is a demo for every platform in [`demos/`](demos): Android, iOS, tvOS, macOS, JVM, Compose, Web, React Native, and Flutter. [`konitor-demo/`](konitor-demo) is a separate Android app that triggers typical performance problems on demand.

## Quick start

**1. Add the engine and the modules you want**

```kotlin
// build.gradle.kts
dependencies {
    implementation(platform("com.smellouk.konitor:bom:$konitorVersion"))
    implementation("com.smellouk.konitor:engine")
    implementation("com.smellouk.konitor:cpu-module")
    implementation("com.smellouk.konitor:fps-module")
}
```

**2. Install the modules and listen**

```kotlin
Konitor.setup {
    logger = Logger.DEFAULT
}.apply {
    install(CpuModule)
    install(FpsModule)

    addInfoListener<CpuInfo> { cpu ->
        if (cpu != CpuInfo.INVALID) println("CPU: ${cpu.totalUseRatio}")
    }
}
```

**3. Start and stop**

```kotlin
Konitor.start()   // begin polling
Konitor.stop()    // pause polling
Konitor.clear()   // uninstall modules and remove listeners
```

On Android, `lifecycle.addObserver(Konitor)` does all three with the Activity lifecycle.

## Modules and platforms

| Module | What it reports | Android | iOS | tvOS | macOS | JVM | Web |
|--------|-----------------|:-------:|:---:|:----:|:-----:|:---:|:---:|
| CPU | Total, user, system, and per-app usage | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| FPS | Frames per second | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Memory | Heap, available RAM, and PSS on Android | ✅ | ✅ | ✅ | ✅ | ✅ | ✅¹ |
| Network | Bytes received and sent per interval | ✅² | ✅ | ✅ | ✅ | ✅ | ✅³ |
| Issues | Slow spans, ANRs, and crashes⁴ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅⁵ |
| Thermal | Thermal state and throttling | ✅ | ✅ | ✅ | ✅ | ✅ | — |
| GPU | Utilization, memory, and clock frequency | ✅⁶ | — | — | ✅ | ✅ | — |
| GC | Collection runs and pause time | ✅ | — | — | — | ✅ | — |
| Jank | Dropped frames and slow renders | ✅ | — | — | — | — | — |
| Debug overlay | Chip, panel, and notification⁷ | ✅ | ✅ | ✅ | — | — | — |

<sub>
¹ Chromium-based browsers only, through <code>performance.memory</code>.<br/>
² Per-app traffic needs API 23+. Older versions report system-wide traffic.<br/>
³ An estimate from the <a href="https://developer.mozilla.org/en-US/docs/Web/API/NetworkInformation">Network Information API</a> (Chrome and Edge).<br/>
⁴ On Android also dropped frames, slow starts, memory pressure, and StrictMode violations.<br/>
⁵ Slow spans only.<br/>
⁶ Depends on the GPU driver.<br/>
⁷ tvOS has no notifications and no Perfetto recording.
</sub>

Android needs API 21 or later. Installing a module where it is not supported is safe: it reports `UNSUPPORTED`.

On Android, four modules need a context: `MemoryModule(context)`, `IssuesModule(context)`, `ThermalModule(context)`, and `JankModule(application)`.

## Custom events

Mark moments in your own code and see them next to the metrics.

```kotlin
Konitor.logEvent("purchase")

val token = Konitor.startEvent("video_decode")
// ...
Konitor.endEvent(token)

Konitor.measureEvent("load_feed") { loadFeed() }

Konitor.addInfoListener<UserEventInfo> { event ->
    println("${event.name}: ${event.durationMs ?: "instant"}")
}

Konitor.dumpEvents()   // log a summary of the last 1000 events
```

Event listeners run on the thread that logged the event, unlike metric listeners. Set `eventsEnabled = false` in `Konitor.setup` to turn events off.

## Debug overlay

A small chip floats over your app. Tap it for live values and tap again for the full panel. Drag it to either edge, or shake the device to expand it. On Android TV, use the remote.

**Android.** Add the dependency. The overlay starts by itself in debug builds and stays off in release builds.

```kotlin
debugImplementation("com.smellouk.konitor:ui-android:$konitorVersion")
```

**iOS.** Attach it once at launch.

```swift
import KonitorUi

KonitorUi.shared.attach()   // in application(_:didFinishLaunchingWithOptions:)
```

**tvOS.** Add `com.smellouk.konitor:ui` to your Kotlin code and attach the overlay once your window is visible. The chip only shows values and never takes focus from your app.

```kotlin
KonitorUi.attach()
```

Hold Play/Pause on the remote to open the panel, or call `KonitorUi.openPanel()`. Back closes it.

<table>
  <tr>
    <th>Chip</th>
    <th>Expanded</th>
    <th>Activity</th>
    <th>Events</th>
  </tr>
  <tr>
    <td><img src="screenshots/chip-peek.png" width="190" alt="Chip resting at the screen edge"/></td>
    <td><img src="screenshots/chip-expanded.png" width="190" alt="Expanded chip with live values"/></td>
    <td><img src="screenshots/activity.png" width="190" alt="Activity tab with metric charts"/></td>
    <td><img src="screenshots/events.png" width="190" alt="Events tab with a timeline of custom events"/></td>
  </tr>
  <tr>
    <th>Issues</th>
    <th>Perfetto</th>
    <th>Settings</th>
    <th>Notification</th>
  </tr>
  <tr>
    <td><img src="screenshots/issues.png" width="190" alt="Issues tab listing dropped frames"/></td>
    <td><img src="screenshots/perfetto.png" width="190" alt="Perfetto tab with the recorder"/></td>
    <td><img src="screenshots/settings.png" width="190" alt="Settings tab with notification and module switches"/></td>
    <td><img src="screenshots/notification.png" width="190" alt="Notification with CPU, FPS, RAM, and network"/></td>
  </tr>
</table>

**Notification.** A notification mirrors the Activity, Events, or Issues tab so you can follow it with the panel closed. Choose the tab or turn it off in **Settings**. Konitor never asks for the notification permission itself: on iOS and Android 13+, your app has to request it.

**Perfetto.** Record a session in the panel and share it as a `.perfetto-trace` file, without ADB or Android Studio. Open it at [ui.perfetto.dev](https://ui.perfetto.dev) to see metrics, custom events, and issues on one timeline.

**Configuration.** Optional; call it before the first activity starts.

```kotlin
KonitorUi.configure {
    isEnabled = true
    position = ChipPosition.TOP_END   // TOP, CENTER, or BOTTOM with _START or _END
}
```

## React Native

`react-native-konitor` lives in [`libs/ui/rn`](libs/ui/rn).

```tsx
import { Konitor, useCpu } from 'react-native-konitor';

Konitor.start({ gpu: false }); // every module starts, except those set to false

const subscription = Konitor.on('cpu', info => console.log(info.totalUseRatio));
subscription.remove();

Konitor.showOverlay();
Konitor.stop();
```

Hooks: `useKonitor`, `useCpu`, `useFps`, `useMemory`, `useNetwork`, `useIssues`, `useJank`, `useGc`, `useThermal`. On iOS the native bridge currently delivers CPU, FPS, memory, network, and custom events only. See the [demo](demos/react-native).

## Flutter

`konitor_flutter` lives in [`libs/ui/flutter`](libs/ui/flutter) and supports Android and iOS.

```dart
import 'package:konitor_flutter/konitor_flutter.dart';

await Konitor.start(const KonitorConfig(gpu: false)); // every module starts, except those set to false

final subscription = Konitor.cpuStream.listen((info) => print(info.totalUseRatio));
await subscription.cancel();

await Konitor.showOverlay();
await Konitor.stop();
```

Each metric has its own stream (`fpsStream`, `memoryStream`, `gpuStream`, and so on), and `userEventStream` delivers custom events. On iOS, jank, GC, thermal, and GPU streams stay silent.

## Service integrations

Konitor can forward metrics and crash events to third-party observability services. Each
integration is a separate artifact, so add only the ones you need. Nothing is forwarded unless
you explicitly enable it in the DSL config (all forwarding flags default to `false`).

Use `addIntegration()` on the `Konitor` engine instance to attach an integration module:

```kotlin
Konitor
    .install(CpuModule)
    .install(MemoryModule(context))
    .addIntegration(SentryModule(dsn = "https://abc123@sentry.io/123456") {
        forwardIssues      = true   // IssueInfo -> Sentry.captureException
        forwardCpuAbove    = 80f    // CPU > 80 % -> Sentry breadcrumb
        forwardMemoryAbove = 85f    // Memory > 85 % -> Sentry breadcrumb
        forwardFps         = false
    })
```

### Sentry

Routes `IssueInfo` events as `Sentry.captureException` and CPU / Memory / FPS metrics as Sentry
breadcrumbs (only when the configured threshold is exceeded).

**Dependency:**

```kotlin
dependencies {
    implementation("com.smellouk.konitor:sentry-integration:$konitorVersion")
}
```

**Supported platforms:** Android, iOS, JVM, macOS (JS and WasmJS excluded — `sentry-kotlin-multiplatform:0.13.0` does not publish JS/WasmJS artifacts).

**DSL options:**

| Option | Type | Default | Description |
|--------|------|---------|-------------|
| `dsn` | `String` | required | Your Sentry project DSN |
| `forwardIssues` | `Boolean` | `false` | Send `IssueInfo` as `captureException` |
| `forwardCpuAbove` | `Float?` | `null` | Send CPU breadcrumb when ratio exceeds this value (0–100) |
| `forwardMemoryAbove` | `Float?` | `null` | Send memory breadcrumb when ratio exceeds this value (0–100) |
| `forwardFps` | `Boolean` | `false` | Send FPS breadcrumb on every poll |

### Firebase Crashlytics

Routes `IssueInfo` events as Firebase Crashlytics non-fatal exceptions. CPU, memory, and FPS
are not forwarded — Crashlytics is for error tracking, not performance metrics.

**Dependency:**

```kotlin
dependencies {
    implementation("com.smellouk.konitor:firebase-integration:$konitorVersion")
}
```

**Supported platforms:** Android (real Crashlytics SDK), iOS (NSError wrapping via CocoaPods).
On JVM, macOS, JS, and WasmJS the integration is a no-op — no platform guard is needed in
your code.

> **Note:** Firebase must already be initialised by the host app before Konitor starts.
> On Android this means a valid `google-services.json` and the `com.google.gms.google-services`
> plugin. On iOS this means a valid `GoogleService-Info.plist` loaded at app launch.

**DSL usage:**

```kotlin
Konitor
    .install(IssuesModule(context))
    .addIntegration(
        FirebaseModule {
            forwardIssues = true  // IssueInfo -> Crashlytics.recordException / recordError
        }
    )
```

### OpenTelemetry (Grafana, Datadog, New Relic, Honeycomb, …)

Exports CPU, memory, and FPS metrics as OpenTelemetry gauge measurements over OTLP HTTP.
One OTLP endpoint covers all compatible backends — no need for separate `konitor-grafana`
or `konitor-datadog` artifacts.

**Dependency:**

```kotlin
dependencies {
    implementation("com.smellouk.konitor:opentelemetry-integration:$konitorVersion")
}
```

**Supported platforms:** Android and JVM (real OTLP gauge export via opentelemetry-java 1.51.0).
On iOS, macOS, JS, and WasmJS the integration is a no-op — the opentelemetry-kotlin SDK
has no Metrics API for those targets.

**DSL usage:**

```kotlin
Konitor
    .install(CpuModule)
    .install(MemoryModule(context))
    .addIntegration(
        OpenTelemetryModule(
            otlpEndpointUrl = "https://otlp-gateway-prod-us-central-0.grafana.net/otlp/v1/metrics"
        ) {
            otlpAuthToken         = "Bearer glc_eyJ..."
            forwardCpu            = true
            forwardMemory         = true
            forwardFps            = false
            exportIntervalSeconds = 30L
        }
    )
```

**DSL options:**

| Option | Type | Default | Description |
|--------|------|---------|-------------|
| `otlpEndpointUrl` | `String` | required | OTLP HTTP metrics endpoint (`http://` or `https://` prefix required) |
| `otlpAuthToken` | `String?` | `null` | Bearer token or API key for the endpoint |
| `forwardCpu` | `Boolean` | `false` | Export CPU ratio as `konitor.cpu.usage` gauge |
| `forwardMemory` | `Boolean` | `false` | Export heap usage as `konitor.memory.usage` gauge |
| `forwardFps` | `Boolean` | `false` | Export FPS as `konitor.fps` gauge |
| `exportIntervalSeconds` | `Long` | `30` | How often the OTLP reader flushes gauges to the backend |

## Versioning

Konitor follows [semantic versioning](https://semver.org/). The public API is frozen for all 1.x releases: new features are added, and nothing is removed or changed until 2.0. See [CHANGELOG.md](CHANGELOG.md) and [GitHub Releases](https://github.com/smellouk/konitor/releases).

## Contributing

Contributions are welcome. [CONTRIBUTING.md](CONTRIBUTING.md) covers setup, module structure, and pull requests; [CLAUDE.md](CLAUDE.md) is the detailed reference for build commands and conventions. [docs/PUBLISHING.md](docs/PUBLISHING.md) explains how releases are made.

```bash
./gradlew :libs:api:test :libs:engine:test   # quick check, no device needed
./gradlew detekt test                        # full check before a pull request
```

To add a module, start from [`libs/modules/cpu`](libs/modules/cpu), the reference implementation.

## Acknowledgements

Inspired by [AndroidGodEye](https://github.com/Kyson/AndroidGodEye) by Kyson.

## License

```
Copyright 2021 S. Mellouk

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
