package com.smellouk.konitor.ui.tv

import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.issues.IssueType
import com.smellouk.konitor.issues.Severity
import com.smellouk.konitor.ui.ChipPosition
import com.smellouk.konitor.ui.EventEntry
import com.smellouk.konitor.ui.KonitorUiSettings
import com.smellouk.konitor.ui.KonitorUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OverlayContentTest {
    private val issue = Issue(
        id = "1",
        type = IssueType.CRASH,
        severity = Severity.CRITICAL,
        message = "boom",
        timestampMs = 0L,
        stackTrace = List(20) { "frame $it" }.joinToString("\n")
    )

    @Test
    fun chipShouldShowOnlyEnabledVisibleAndSupportedMetrics() {
        val state = KonitorUiState.EMPTY.copy(cpuPercent = 12.5f, networkUnsupported = true)
        val settings = KonitorUiSettings(
            cpuEnabled = true, showCpu = true,
            fpsEnabled = true, showFps = false,
            memoryEnabled = false, showMemory = true,
            networkEnabled = true, showNetwork = true
        )

        val lines = chipLines(state, settings)

        assertEquals("12.5%", lines.first { it.label == "CPU" }.value)
        assertTrue(lines.none { it.label in setOf("FPS", "MEM", "NET") })
    }

    @Test
    fun unsupportedMetricShouldBeNamedInActivity() {
        val cards = metricCards(KonitorUiState.EMPTY.copy(cpuUnsupported = true), KonitorUiSettings(cpuEnabled = true))

        assertEquals("Unsupported", cards.first { it.title == "CPU" }.value)
    }

    @Test
    fun levelBarShouldStayInsideItsCard() {
        val cards = metricCards(
            KonitorUiState.EMPTY.copy(cpuPercent = 250f, fps = 120, memoryUsedMb = 4_000f),
            KonitorUiSettings(cpuEnabled = true, fpsEnabled = true, memoryEnabled = true)
        )

        assertTrue(cards.all { it.fraction in 0f..1f })
    }

    @Test
    fun eventsShouldBeCappedAndCleared() {
        var cleared = false
        val events = List(MAX_LIST_ROWS + 5) { EventEntry("event $it", null, 0L) }

        val rows = eventRows(events, nowMs = 5_000L) { cleared = true }
        rows.last().onSelect?.invoke()

        assertEquals(MAX_LIST_ROWS + 2, rows.size)
        assertEquals("5s ago", rows[1].content.detail)
        assertTrue(cleared)
    }

    @Test
    fun emptyListsShouldOfferNothingToClear() {
        assertTrue(eventRows(emptyList(), 0L) {}.all { it.onSelect == null })
        assertTrue(issueRows(emptyList(), {}, {}).all { it.onSelect == null })
    }

    @Test
    fun issueShouldOpenAndSplitItsStackTraceIntoRows() {
        var opened: Issue? = null
        issueRows(listOf(issue), { opened = it }, {})[1].onSelect?.invoke()

        val trace = issueDetailRows(issue) {}.map { it.content.detail }.filter { "frame" in it }

        assertEquals(issue, opened)
        assertEquals(3, trace.size)
        assertEquals(issue.stackTrace, trace.joinToString("\n"))
    }

    @Test
    fun settingsShouldToggleAndCycle() {
        var saved = KonitorUiSettings(cpuEnabled = true, cpuIntervalMs = 5_000L)
        val actions = SettingsActions({ saved = it }, {}, {}, {})
        fun click(title: String) = settingsRows(KonitorUiState.EMPTY, saved, actions)
            .first { it.content.title == title }.onSelect?.invoke()

        click("Update every")
        assertEquals(500L, saved.cpuIntervalMs)

        click("CPU")
        assertFalse(saved.cpuEnabled)
    }

    @Test
    fun monitoringRowShouldStopOrStartTheEngine() {
        val calls = mutableListOf<String>()
        val actions = SettingsActions({}, { calls += "start" }, { calls += "stop" }, { calls += "restart" })
        listOf(true, false).forEach { running ->
            settingsRows(KonitorUiState.EMPTY.copy(engineRunning = running), KonitorUiSettings(), actions)
                .first { it.content.title == "Monitoring" }.onSelect?.invoke()
        }

        assertEquals(listOf("stop", "start"), calls)
    }

    @Test
    fun unsupportedModuleShouldNotBeSwitchable() {
        val rows = settingsRows(
            KonitorUiState.EMPTY.copy(gpuUnsupported = true),
            KonitorUiSettings(),
            SettingsActions({}, {}, {}, {})
        )

        assertNull(rows.first { it.content.title == "GPU" }.onSelect)
    }

    @Test
    fun chipShouldKeepTitleSafeMargins() {
        ChipPosition.entries.forEach { position ->
            val (x, y) = chipOrigin(position, 1920.0, 1080.0, 300.0, 340.0)

            assertTrue(x >= 80.0 && x + 300.0 <= 1840.0, "$position x=$x")
            assertTrue(y >= 60.0 && y + 340.0 <= 1020.0, "$position y=$y")
        }
    }

    @Test
    fun historyShouldFillItsAreaAndIgnoreInvalidValues() {
        val points = historyPoints(listOf(-1f, 0f, 10f), width = 100.0, height = 50.0, inset = 3.0)

        assertEquals(listOf(0.0 to 47.0, 100.0 to 3.0), points)
        assertTrue(historyPoints(listOf(1f), 100.0, 50.0, 3.0).isEmpty())
    }
}
