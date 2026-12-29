package com.smellouk.konitor.ui.tv

import com.smellouk.konitor.ui.KonitorUiSettings
import com.smellouk.konitor.ui.KonitorUiState
import com.smellouk.konitor.ui.compose.INTERVAL_OPTIONS

@Suppress("MagicNumber")
private val ANR_OPTIONS = listOf(2_000L to "2 s", 5_000L to "5 s", 10_000L to "10 s")

/** What the Settings tab can do. */
internal class SettingsActions(
    val onChange: (KonitorUiSettings) -> Unit,
    val onStartEngine: () -> Unit,
    val onStopEngine: () -> Unit,
    val onRestartEngine: () -> Unit
)

/**
 * The Settings tab as rows. A click flips a switch or moves to the next option, like the tvOS
 * Settings app. Perfetto and notifications are left out because tvOS supports neither.
 */
internal fun settingsRows(
    s: KonitorUiState,
    cfg: KonitorUiSettings,
    actions: SettingsActions
): List<OverlayRow> = buildList {
    add(header("Overlay"))
    add(
        OverlayRow(RowContent("Theme", if (cfg.isDarkTheme) "Dark" else "Light")) {
            actions.onChange(cfg.copy(isDarkTheme = !cfg.isDarkTheme))
        }
    )
    add(
        OverlayRow(RowContent("Monitoring", if (s.engineRunning) "Running" else "Stopped")) {
            if (s.engineRunning) actions.onStopEngine() else actions.onStartEngine()
        }
    )
    add(OverlayRow(RowContent("Restart monitoring"), actions.onRestartEngine))
    add(header("Modules"))
    moduleSettings(s, cfg).forEach { addAll(it.rows(actions.onChange)) }
    if (cfg.issuesEnabled) {
        add(header("Issue detectors"))
        addAll(detectorRows(cfg, actions.onChange))
    }
}

/** One stored setting: its current value and the settings with another value. */
private class Setting<T>(val value: T, val with: (T) -> KonitorUiSettings)

private class ModuleSetting(
    val name: String,
    val tint: Tint,
    val enabled: Setting<Boolean>,
    val shown: Setting<Boolean>,
    val interval: Setting<Long>? = null,
    val unsupported: Boolean = false
) {
    fun rows(onChange: (KonitorUiSettings) -> Unit): List<OverlayRow> = buildList {
        if (unsupported) {
            add(OverlayRow(RowContent(name, "Unsupported", tint = Tint.SUBTEXT)))
            return@buildList
        }
        add(switchRow(name, enabled.value, tint) { onChange(enabled.with(it)) })
        if (!enabled.value) return@buildList
        add(switchRow("Show in chip", shown.value, indented = true) { onChange(shown.with(it)) })
        interval?.let { setting ->
            add(optionRow("Update every", INTERVAL_OPTIONS, setting.value) { onChange(setting.with(it)) })
        }
    }
}

@Suppress("LongMethod")
private fun moduleSettings(s: KonitorUiState, cfg: KonitorUiSettings) = listOf(
    ModuleSetting(
        "CPU", Tint.BLUE, Setting(cfg.cpuEnabled) { cfg.copy(cpuEnabled = it) },
        Setting(cfg.showCpu) { cfg.copy(showCpu = it) },
        Setting(cfg.cpuIntervalMs) { cfg.copy(cpuIntervalMs = it) }, s.cpuUnsupported
    ),
    ModuleSetting(
        "GPU", Tint.MAUVE, Setting(cfg.gpuEnabled) { cfg.copy(gpuEnabled = it) },
        Setting(cfg.showGpu) { cfg.copy(showGpu = it) },
        unsupported = s.gpuUnsupported
    ),
    ModuleSetting(
        "FPS", Tint.GREEN, Setting(cfg.fpsEnabled) { cfg.copy(fpsEnabled = it) },
        Setting(cfg.showFps) { cfg.copy(showFps = it) }
    ),
    ModuleSetting(
        "Memory", Tint.PEACH, Setting(cfg.memoryEnabled) { cfg.copy(memoryEnabled = it) },
        Setting(cfg.showMemory) { cfg.copy(showMemory = it) },
        Setting(cfg.memoryIntervalMs) { cfg.copy(memoryIntervalMs = it) }
    ),
    ModuleSetting(
        "Network", Tint.TEAL, Setting(cfg.networkEnabled) { cfg.copy(networkEnabled = it) },
        Setting(cfg.showNetwork) { cfg.copy(showNetwork = it) },
        Setting(cfg.networkIntervalMs) { cfg.copy(networkIntervalMs = it) }, s.networkUnsupported
    ),
    ModuleSetting(
        "Issues", Tint.RED, Setting(cfg.issuesEnabled) { cfg.copy(issuesEnabled = it) },
        Setting(cfg.showIssues) { cfg.copy(showIssues = it) },
        Setting(cfg.issuesIntervalMs) { cfg.copy(issuesIntervalMs = it) }
    ),
    ModuleSetting(
        "Jank", Tint.MAUVE, Setting(cfg.jankEnabled) { cfg.copy(jankEnabled = it) },
        Setting(cfg.showJank) { cfg.copy(showJank = it) },
        unsupported = s.jankUnsupported
    ),
    ModuleSetting(
        "GC", Tint.YELLOW, Setting(cfg.gcEnabled) { cfg.copy(gcEnabled = it) },
        Setting(cfg.showGc) { cfg.copy(showGc = it) },
        unsupported = s.gcUnsupported
    ),
    ModuleSetting(
        "Thermal", Tint.PEACH, Setting(cfg.thermalEnabled) { cfg.copy(thermalEnabled = it) },
        Setting(cfg.showThermal) { cfg.copy(showThermal = it) },
        unsupported = s.thermalUnsupported
    )
)

/** Only the detectors that exist on tvOS. */
private fun detectorRows(
    cfg: KonitorUiSettings,
    onChange: (KonitorUiSettings) -> Unit
): List<OverlayRow> = buildList {
    add(switchRow("Slow spans", cfg.slowSpanEnabled) { onChange(cfg.copy(slowSpanEnabled = it)) })
    if (cfg.slowSpanEnabled) {
        add(optionRow("Threshold", INTERVAL_OPTIONS, cfg.slowSpanThresholdMs) {
            onChange(cfg.copy(slowSpanThresholdMs = it))
        })
    }
    add(switchRow("Crashes", cfg.crashEnabled) { onChange(cfg.copy(crashEnabled = it)) })
    add(switchRow("App hangs", cfg.anrEnabled) { onChange(cfg.copy(anrEnabled = it)) })
    if (cfg.anrEnabled) {
        add(optionRow("Threshold", ANR_OPTIONS, cfg.anrThresholdMs) { onChange(cfg.copy(anrThresholdMs = it)) })
    }
}

private fun switchRow(
    title: String,
    isOn: Boolean,
    tint: Tint = Tint.TEXT,
    indented: Boolean = false,
    onChange: (Boolean) -> Unit
) = OverlayRow(
    RowContent(
        title = title,
        value = if (isOn) "On" else "Off",
        tint = if (isOn) tint else Tint.SUBTEXT,
        indented = indented
    )
) { onChange(!isOn) }

/** Shows the selected option; a click selects the next one and wraps around. */
private fun <T> optionRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onChange: (T) -> Unit
): OverlayRow {
    val index = options.indexOfFirst { it.first == selected }
    val label = options.getOrNull(index)?.second ?: "$selected"
    val next = options[(index + 1) % options.size].first
    return OverlayRow(RowContent(title, label, indented = true)) { onChange(next) }
}
