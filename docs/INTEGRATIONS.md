# Service integrations

An integration forwards what Konitor measures to a service you already use. Each one is a separate artifact.

| Service | Artifact | Works on | No-op on |
|---------|----------|----------|----------|
| [Sentry](#sentry) | `sentry-integration` | Android, iOS, macOS, JVM | Not available for Web |
| [Firebase Crashlytics](#firebase-crashlytics) | `firebase-integration` | Android, iOS | macOS, JVM, Web |
| [OpenTelemetry](#opentelemetry) | `opentelemetry-integration` | Android, JVM | iOS, macOS, Web |

There are no tvOS artifacts. "No-op" means your code compiles for that platform without a guard, but nothing is sent.

> [!IMPORTANT]
> Metrics and issues are forwarded only when you turn them on. **[Custom events](../README.md#custom-events) are forwarded by default.** Set `forwardEvents = false` if event names should not leave the device.

Attach an integration with `addIntegration`, before or after you install modules. You can add several. `Konitor.clear()` detaches them all. If a service fails, the error is swallowed and your app keeps running.

## Sentry

```kotlin
implementation("io.github.smellouk.konitor:sentry-integration:$konitorVersion")
```

```kotlin
Konitor.apply {
    install(CpuModule)
    install(MemoryModule(context))
    addIntegration(SentryModule(dsn = "https://abc123@sentry.io/123456") {
        forwardIssues = true
        forwardCpuAbove = 80f
        forwardMemoryAbove = 85f
    })
}
```

| Option | Default | What it does |
|--------|---------|--------------|
| `dsn` | required | Your Sentry project DSN. Ignored if your app has already initialized Sentry. |
| `forwardIssues` | `false` | Sends each issue as a captured exception |
| `forwardCpuAbove` | `null` (off) | Adds a breadcrumb when total CPU usage is above this percentage |
| `forwardMemoryAbove` | `null` (off) | Adds a breadcrumb when heap usage is above this percentage |
| `forwardFps` | `false` | Adds a breadcrumb for every FPS reading |
| `forwardEvents` | `true` | Adds a breadcrumb for every custom event |

## Firebase Crashlytics

```kotlin
implementation("io.github.smellouk.konitor:firebase-integration:$konitorVersion")
```

```kotlin
Konitor.apply {
    install(IssuesModule(context))
    addIntegration(FirebaseModule {
        forwardIssues = true
    })
}
```

Your app must set up Firebase itself, with `google-services.json` on Android or `GoogleService-Info.plist` on iOS, before Konitor starts. On Android, Crashlytics needs API 23 or later.

| Option | Default | What it does |
|--------|---------|--------------|
| `forwardIssues` | `false` | Records each issue as a non-fatal exception |
| `forwardEvents` | `true` | Writes every custom event to the Crashlytics log |

CPU, memory, and FPS are not forwarded, because Crashlytics tracks errors rather than metrics.

## OpenTelemetry

Sends data over OTLP/HTTP, which Grafana, Datadog, New Relic, Honeycomb, and others accept. On Android it needs API 26, or [core library desugaring](https://developer.android.com/studio/write/java8-support#library-desugaring) on older versions.

```kotlin
implementation("io.github.smellouk.konitor:opentelemetry-integration:$konitorVersion")
```

```kotlin
Konitor.apply {
    install(CpuModule)
    install(MemoryModule(context))
    addIntegration(OpenTelemetryModule(otlpEndpointUrl = "https://otlp.example.com/v1/metrics") {
        otlpAuthToken = "Bearer <token>"
        forwardCpu = true
        forwardMemory = true
        forwardEvents = false
    })
}
```

| Option | Default | What it does |
|--------|---------|--------------|
| `otlpEndpointUrl` | required | Full metrics URL, starting with `http://` or `https://`. With any other value nothing is sent. |
| `otlpAuthToken` | `null` | The complete `Authorization` header value, including a prefix such as `Bearer` |
| `forwardCpu` | `false` | Exports the gauge `konitor.cpu.usage`, total CPU usage as a percentage |
| `forwardMemory` | `false` | Exports the gauge `konitor.memory.usage`, heap usage as a percentage |
| `forwardFps` | `false` | Exports the gauge `konitor.fps.value` |
| `forwardEvents` | `true` | Exports custom events that have a duration as spans |
| `exportIntervalSeconds` | `30` | How often the gauges are sent |

Spans go to the matching traces URL: `/v1/metrics` at the end of your URL becomes `/v1/traces`. A URL that does not end that way is used for both. If your service accepts metrics only, set `forwardEvents = false`.

Readings that are invalid or unsupported are never sent.
