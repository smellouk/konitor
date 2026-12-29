package com.smellouk.konitor.ui.tv

import com.smellouk.konitor.ui.KonitorUiSettings
import com.smellouk.konitor.ui.KonitorUiState

/** The chip shows the same metrics as on Android and iOS: enabled, visible and supported. */
internal fun chipLines(s: KonitorUiState, cfg: KonitorUiSettings): List<ChipLine> = buildList {
    if (cfg.cpuEnabled && cfg.showCpu && !s.cpuUnsupported) {
        add(ChipLine("CPU", percent(s.cpuPercent), Tint.BLUE))
    }
    if (cfg.gpuEnabled && cfg.showGpu && !s.gpuUnsupported) {
        add(ChipLine("GPU", percent(s.gpuUtilization), Tint.MAUVE))
    }
    if (cfg.fpsEnabled && cfg.showFps) add(ChipLine("FPS", "${s.fps}", Tint.GREEN))
    if (cfg.memoryEnabled && cfg.showMemory) add(ChipLine("MEM", megabytes(s.memoryUsedMb), Tint.PEACH))
    if (cfg.networkEnabled && cfg.showNetwork && !s.networkUnsupported) {
        add(ChipLine("NET", networkRate(s.downloadMbps), Tint.TEAL))
    }
    if (cfg.jankEnabled && cfg.showJank && !s.jankUnsupported) {
        add(ChipLine("JANK", "${s.jankDroppedFrames} fr", Tint.MAUVE))
    }
    if (cfg.gcEnabled && cfg.showGc && !s.gcUnsupported) {
        add(ChipLine("GC", "+${s.gcCountDelta}", Tint.YELLOW))
    }
    if (cfg.thermalEnabled && cfg.showThermal && !s.thermalUnsupported) {
        add(ChipLine("THRM", s.thermalState.name, Tint.PEACH))
    }
    if (cfg.issuesEnabled && cfg.showIssues) {
        val count = s.issues.size
        add(ChipLine("ISSUES", if (count == 0) "none" else "$count", if (count == 0) Tint.SUBTEXT else Tint.RED))
    }
}
