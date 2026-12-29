package com.smellouk.konitor.ui.tv

import com.smellouk.konitor.ui.KonitorUiSettings
import com.smellouk.konitor.ui.KonitorUiState

private const val UNSUPPORTED = "Unsupported"
private const val PERCENT = 100f
private const val FULL_FPS = 60f
private const val FULL_MEMORY_MB = 512f
private const val FULL_NETWORK_MBPS = 10f
private const val FULL_GC_RUNS = 10f

internal fun metricCards(s: KonitorUiState, cfg: KonitorUiSettings): List<MetricCard> = buildList {
    if (cfg.cpuEnabled) add(cpuCard(s))
    if (cfg.gpuEnabled) add(gpuCard(s))
    if (cfg.fpsEnabled) add(fpsCard(s))
    if (cfg.memoryEnabled) {
        add(
            MetricCard(
                "Memory", megabytes(s.memoryUsedMb), ratio(s.memoryUsedMb, FULL_MEMORY_MB), Tint.PEACH, s.memoryHistory
            )
        )
    }
    if (cfg.networkEnabled) add(networkCard(s))
    if (cfg.jankEnabled) add(jankCard(s))
    if (cfg.gcEnabled) add(gcCard(s))
    if (cfg.thermalEnabled) add(thermalCard(s))
}

private fun unsupportedCard(title: String) = MetricCard(title, UNSUPPORTED, 0f, Tint.SUBTEXT)

private fun cpuCard(s: KonitorUiState) =
    if (s.cpuUnsupported) {
        unsupportedCard("CPU")
    } else {
        MetricCard("CPU", percent(s.cpuPercent), ratio(s.cpuPercent, PERCENT), Tint.BLUE, s.cpuHistory)
    }

private fun gpuCard(s: KonitorUiState): MetricCard {
    if (s.gpuUnsupported) return unsupportedCard("GPU")
    val used = s.gpuUsedMemoryMb
    val total = s.gpuTotalMemoryMb
    val memory = when {
        used >= 0f && total >= 0f -> "${megabytes(used)} / ${megabytes(total)}"
        used >= 0f -> megabytes(used)
        else -> ""
    }
    return MetricCard(
        "GPU", percent(s.gpuUtilization), ratio(s.gpuUtilization, PERCENT), Tint.MAUVE, s.gpuHistory, memory
    )
}

private fun fpsCard(s: KonitorUiState): MetricCard {
    val low = if (s.fpsLow == Int.MAX_VALUE) "—" else "${s.fpsLow}"
    val extra = if (s.fpsPeak > 0) "Peak ${s.fpsPeak}   Low $low" else ""
    return MetricCard("FPS", "${s.fps}", ratio(s.fps.toFloat(), FULL_FPS), Tint.GREEN, s.fpsHistory, extra)
}

private fun networkCard(s: KonitorUiState) =
    if (s.networkUnsupported) {
        unsupportedCard("Network ↓")
    } else {
        MetricCard(
            "Network ↓", networkRate(s.downloadMbps), ratio(s.downloadMbps, FULL_NETWORK_MBPS), Tint.TEAL,
            s.downloadHistory
        )
    }

private fun jankCard(s: KonitorUiState) =
    if (s.jankUnsupported) {
        unsupportedCard("Jank")
    } else {
        MetricCard(
            title = "Jank",
            value = "${s.jankDroppedFrames} dropped",
            fraction = s.jankRatio.coerceIn(0f, 1f),
            tint = Tint.MAUVE,
            extra = "Ratio ${percent(s.jankRatio * PERCENT)}"
        )
    }

private fun gcCard(s: KonitorUiState) =
    if (s.gcUnsupported) {
        unsupportedCard("GC")
    } else {
        MetricCard(
            title = "GC",
            value = "+${s.gcCountDelta} runs",
            fraction = ratio(s.gcCountDelta.toFloat(), FULL_GC_RUNS),
            tint = Tint.YELLOW,
            extra = "+${s.gcPauseMsDelta} ms pause"
        )
    }

private fun thermalCard(s: KonitorUiState) =
    if (s.thermalUnsupported) {
        unsupportedCard("Thermal")
    } else {
        MetricCard(
            title = "Thermal",
            value = s.thermalState.name,
            fraction = thermalFraction(s.thermalState),
            tint = if (s.isThrottling) Tint.PEACH else Tint.GREEN,
            extra = if (s.isThrottling) "Throttling" else ""
        )
    }
