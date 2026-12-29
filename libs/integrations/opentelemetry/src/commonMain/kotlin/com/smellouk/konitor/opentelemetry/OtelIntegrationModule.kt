package com.smellouk.konitor.opentelemetry

import com.smellouk.konitor.api.Info
import com.smellouk.konitor.api.IntegrationModule
import com.smellouk.konitor.api.KonitorEvent
import com.smellouk.konitor.api.UserEventInfo

/**
 * Forwards Konitor CPU / memory / FPS events to an OTLP-compatible endpoint as
 * gauge measurements, and custom duration events as OTel spans
 * (via opentelemetry-java SDK on JVM and Android; no-op elsewhere).
 *
 * Routing by [KonitorEvent.moduleName]:
 *   - "cpu"    -> gauge `konitor.cpu.usage`    (when [OtelConfig.forwardCpu])
 *   - "memory" -> gauge `konitor.memory.usage` (when [OtelConfig.forwardMemory])
 *   - "fps"    -> gauge `konitor.fps.value`    (when [OtelConfig.forwardFps])
 *   - "event"  -> span (duration only; instant events are no-ops per D-31)
 *                 (when [OtelConfig.forwardEvents])
 *   - other    -> ignored
 *
 * Numeric extraction is toString-based (same approach as SentryIntegrationModule —
 * keeps the integration free of compile dependencies on metric modules per RESEARCH
 * Open Question 1).
 *
 * Per Phase 16 D-05 + D-09 + D-10 + D-11; Phase 24 D-29 + D-31 + D-32;
 * threats T-16-02, T-16-04, T-24-F-03 mitigated.
 */
public class OtelIntegrationModule internal constructor(
    private val config: OtelConfig
) : IntegrationModule {

    private val urlIsValid: Boolean =
        config.otlpEndpointUrl.startsWith("http://") || config.otlpEndpointUrl.startsWith("https://")

    private val tracesEndpointUrl: String = tracesEndpoint(config.otlpEndpointUrl)

    override fun onEvent(event: KonitorEvent) {
        try {
            // T-16-04 — Info.INVALID sentinel must NEVER reach OTLP.
            if (event.info === Info.INVALID) return
            // V5 input validation — reject non-http(s) endpoints.
            if (!urlIsValid) return

            when (event.moduleName) {
                "cpu" -> {
                    if (!config.forwardCpu) return
                    recordGaugeForMetric("konitor.cpu.usage", cpuPercent(event.info))
                }
                "memory" -> {
                    if (!config.forwardMemory) return
                    recordGaugeForMetric("konitor.memory.usage", memoryPercent(event.info))
                }
                "fps" -> {
                    if (!config.forwardFps) return
                    recordGaugeForMetric("konitor.fps.value", fpsValue(event.info))
                }
                "event" -> {
                    if (!config.forwardEvents) return
                    // T-24-F-03: cast must not crash; non-UserEventInfo is silently dropped.
                    val info = event.info as? UserEventInfo ?: return
                    // D-31: instant events (durationMs == null) are no-ops for OTel —
                    // spans require both start and end; instant events are covered by
                    // Sentry/Firebase breadcrumbs instead.
                    val durationMs = info.durationMs ?: return
                    recordSpan(
                        name = info.name,
                        startEpochNs = event.timestampMs * NS_PER_MS,
                        durationNs = durationMs * NS_PER_MS,
                        endpoint = tracesEndpointUrl,
                        authToken = config.otlpAuthToken
                    )
                }
                else -> Unit
            }
        } catch (t: Throwable) {
            // T-16-02 — never propagate SDK errors to Konitor core.
        }
    }

    override fun clean() {
        try {
            shutdownGaugeProvider(config.otlpEndpointUrl, config.otlpAuthToken)
        } catch (_: Throwable) {
            // Never propagate teardown errors to Konitor core (T-16-02).
        }
        try {
            // D-32: shut down the span provider alongside the gauge provider.
            shutdownSpanProvider(tracesEndpointUrl, config.otlpAuthToken)
        } catch (_: Throwable) {
            // Never propagate teardown errors to Konitor core (T-16-02).
        }
    }

    private fun recordGaugeForMetric(gaugeName: String, value: Float?) {
        if (value == null) return
        recordGauge(
            gaugeName = gaugeName,
            value = value.toDouble(),
            endpoint = config.otlpEndpointUrl,
            authToken = config.otlpAuthToken,
            intervalSeconds = config.exportIntervalSeconds
        )
    }

    private companion object {
        /** Milliseconds to nanoseconds conversion factor (D-31). */
        private const val NS_PER_MS: Long = 1_000_000L
    }
}
