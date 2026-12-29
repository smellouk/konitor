package com.smellouk.konitor.ui

import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.issues.IssueType
import com.smellouk.konitor.issues.Severity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@Suppress("IllegalIdentifier")
class NotificationContentBuilderTest {

    private val baseState = KonitorUiState.EMPTY.copy(
        cpuPercent = 23.4f,
        fps = 60,
        memoryUsedMb = 412.0f,
        downloadMbps = 1.234f,
        gpuUtilization = 45.6f
    )
    private val baseSettings = KonitorUiSettings()

    // ── NotificationTab enum ──────────────────────────────────────────────────

    @Test
    fun `NotificationTab has exactly three values in declared order`() {
        assertEquals(3, NotificationTab.values().size)
        assertEquals(NotificationTab.ACTIVITY, NotificationTab.values()[0])
        assertEquals(NotificationTab.EVENTS, NotificationTab.values()[1])
        assertEquals(NotificationTab.ISSUES, NotificationTab.values()[2])
    }

    @Test
    fun `NotificationTab valueOf round-trips name`() {
        assertEquals(NotificationTab.ACTIVITY, NotificationTab.valueOf("ACTIVITY"))
        assertEquals(NotificationTab.EVENTS, NotificationTab.valueOf("EVENTS"))
        assertEquals(NotificationTab.ISSUES, NotificationTab.valueOf("ISSUES"))
    }

    // ── NotificationContent shape ─────────────────────────────────────────────

    @Test
    fun `build returns title Konitor`() {
        val content = NotificationContentBuilder.build(baseState, baseSettings)
        assertEquals("Konitor", content.title)
    }

    @Test
    fun `subtitle contains tab name with bullet`() {
        val act = NotificationContentBuilder.build(baseState, baseSettings.copy(notificationTab = NotificationTab.ACTIVITY))
        val evt = NotificationContentBuilder.build(baseState, baseSettings.copy(notificationTab = NotificationTab.EVENTS))
        val iss = NotificationContentBuilder.build(baseState, baseSettings.copy(notificationTab = NotificationTab.ISSUES))
        assertEquals("● Activity", act.subtitle)
        assertEquals("● Events", evt.subtitle)
        assertEquals("● Issues", iss.subtitle)
    }

    // ── ACTIVITY tab ──────────────────────────────────────────────────────────

    @Test
    fun `activity produces Metric lines for enabled modules in order`() {
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = true, fpsEnabled = true, memoryEnabled = true,
            networkEnabled = false, gpuEnabled = false
        )
        val lines = NotificationContentBuilder.build(baseState, cfg).lines
        assertEquals(3, lines.size)
        lines.forEach { assertIs<NotificationLine.Metric>(it) }
        assertEquals("CPU", (lines[0] as NotificationLine.Metric).label)
        assertEquals("FPS", (lines[1] as NotificationLine.Metric).label)
        assertEquals("RAM", (lines[2] as NotificationLine.Metric).label)
    }

    @Test
    fun `activity metric values are formatted correctly`() {
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = true, fpsEnabled = true, memoryEnabled = true,
            networkEnabled = true, gpuEnabled = true
        )
        val lines = NotificationContentBuilder.build(baseState, cfg).lines
            .filterIsInstance<NotificationLine.Metric>()
        assertEquals(5, lines.size)
        assertEquals("23%", lines[0].value) // CPU
        assertEquals("60", lines[1].value) // FPS
        assertEquals("412 MB", lines[2].value) // RAM
        assertEquals("1.2 MB/s", lines[3].value) // Net
        assertEquals("45%", lines[4].value) // GPU
    }

    @Test
    fun `activity metric colors match palette`() {
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = true, fpsEnabled = true, memoryEnabled = true,
            networkEnabled = true, gpuEnabled = true
        )
        val lines = NotificationContentBuilder.build(baseState, cfg).lines
            .filterIsInstance<NotificationLine.Metric>()
        assertEquals(NotificationLine.COLOR_BLUE, lines[0].colorArgb) // CPU
        assertEquals(NotificationLine.COLOR_GREEN, lines[1].colorArgb) // FPS
        assertEquals(NotificationLine.COLOR_PEACH, lines[2].colorArgb) // RAM
        assertEquals(NotificationLine.COLOR_TEAL, lines[3].colorArgb) // Net
        assertEquals(NotificationLine.COLOR_MAUVE, lines[4].colorArgb) // GPU
    }

    @Test
    fun `activity filledSegs are clamped 0-5`() {
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = true, fpsEnabled = true, memoryEnabled = true,
            networkEnabled = true, gpuEnabled = true
        )
        val lines = NotificationContentBuilder.build(baseState, cfg).lines
            .filterIsInstance<NotificationLine.Metric>()
        lines.forEach { m ->
            assertTrue(m.filledSegs in 0..5, "filledSegs out of range for ${m.label}: ${m.filledSegs}")
        }
    }

    @Test
    fun `activity returns No data when all modules disabled`() {
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = false, fpsEnabled = false, memoryEnabled = false,
            networkEnabled = false, gpuEnabled = false
        )
        val lines = NotificationContentBuilder.build(baseState, cfg).lines
        assertEquals(1, lines.size)
        assertEquals("No data", (lines[0] as NotificationLine.Text).text)
    }

    @Test
    fun `activity skips cpu when cpuUnsupported`() {
        val state = baseState.copy(cpuUnsupported = true)
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = true, fpsEnabled = true, memoryEnabled = false,
            networkEnabled = false, gpuEnabled = false
        )
        val lines = NotificationContentBuilder.build(state, cfg).lines
        assertEquals(1, lines.size)
        assertEquals("FPS", (lines[0] as NotificationLine.Metric).label)
    }

    @Test
    fun `activity skips gpu when gpuUnsupported`() {
        val state = baseState.copy(gpuUnsupported = true)
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = false, fpsEnabled = false, memoryEnabled = false,
            networkEnabled = false, gpuEnabled = true
        )
        val lines = NotificationContentBuilder.build(state, cfg).lines
        assertEquals("No data", (lines[0] as NotificationLine.Text).text)
    }

    @Test
    fun `activity skips gpu when gpuUtilization is negative`() {
        val state = baseState.copy(gpuUtilization = -1f)
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = false, fpsEnabled = false, memoryEnabled = false,
            networkEnabled = false, gpuEnabled = true
        )
        val lines = NotificationContentBuilder.build(state, cfg).lines
        assertEquals("No data", (lines[0] as NotificationLine.Text).text)
    }

    // ── EVENTS tab ────────────────────────────────────────────────────────────

    @Test
    fun `events returns No data when empty`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.EVENTS)
        val lines = NotificationContentBuilder.build(baseState.copy(events = emptyList()), cfg).lines
        assertEquals("No data", (lines[0] as NotificationLine.Text).text)
    }

    @Test
    fun `events returns count and newest event with duration`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.EVENTS)
        val state = baseState.copy(events = listOf(
            EventEntry("my_api_call", 42L, 2L),
            EventEntry("second", null, 1L),
            EventEntry("first", null, 0L)
        ))
        val lines = NotificationContentBuilder.build(state, cfg).lines
        assertEquals(2, lines.size)
        assertEquals("3 events", (lines[0] as NotificationLine.Text).text)
        assertEquals("Last: my_api_call (42 ms)", (lines[1] as NotificationLine.Text).text)
    }

    @Test
    fun `events omits duration when null`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.EVENTS)
        val state = baseState.copy(events = listOf(EventEntry("boot", null, 0L)))
        val lines = NotificationContentBuilder.build(state, cfg).lines
        assertEquals("1 event", (lines[0] as NotificationLine.Text).text)
        assertEquals("Last: boot", (lines[1] as NotificationLine.Text).text)
    }

    // ── ISSUES tab ────────────────────────────────────────────────────────────

    @Test
    fun `issues returns No data when empty`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.ISSUES)
        val lines = NotificationContentBuilder.build(baseState.copy(issues = emptyList()), cfg).lines
        assertEquals("No data", (lines[0] as NotificationLine.Text).text)
    }

    @Test
    fun `issues returns count and newest message`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.ISSUES)
        val state = baseState.copy(issues = listOf(
            Issue("2", IssueType.SLOW_SPAN, Severity.WARNING, "Slow Span detected", 1L),
            Issue("1", IssueType.SLOW_SPAN, Severity.WARNING, "first", 0L)
        ))
        val lines = NotificationContentBuilder.build(state, cfg).lines
        assertEquals("2 issues", (lines[0] as NotificationLine.Text).text)
        assertEquals("Last: Slow Span detected", (lines[1] as NotificationLine.Text).text)
    }

    @Test
    fun `issues critical severity uses red color`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.ISSUES)
        val state = baseState.copy(issues = listOf(
            Issue("1", IssueType.MEMORY_PRESSURE, Severity.CRITICAL, "OOM", 0L)
        ))
        val lastLine = NotificationContentBuilder.build(state, cfg).lines[1] as NotificationLine.Text
        assertEquals(NotificationLine.COLOR_RED, lastLine.colorArgb)
    }

    @Test
    fun `issues warning severity uses warn color`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.ISSUES)
        val state = baseState.copy(issues = listOf(
            Issue("1", IssueType.SLOW_SPAN, Severity.WARNING, "slow", 0L)
        ))
        val lastLine = NotificationContentBuilder.build(state, cfg).lines[1] as NotificationLine.Text
        assertEquals(NotificationLine.COLOR_WARN, lastLine.colorArgb)
    }

    @Test
    fun `long event name is truncated at 30 chars with ellipsis`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.EVENTS)
        val longName = "a".repeat(50)
        val state = baseState.copy(events = listOf(EventEntry(longName, null, 0L)))
        val text = (NotificationContentBuilder.build(state, cfg).lines[1] as NotificationLine.Text).text
        assertTrue(text.endsWith("…"))
        assertTrue(text.length <= "Last: ".length + 30 + 1) // +1 for ellipsis char
    }

    @Test
    fun `summary joins metrics and text on one line`() {
        val metrics = NotificationContent("Konitor", "", listOf(
            NotificationLine.Metric("CPU", "23%", 1, NotificationLine.COLOR_BLUE),
            NotificationLine.Metric("FPS", "60", 5, NotificationLine.COLOR_GREEN)
        ))
        val text = NotificationContent("Konitor", "", listOf(NotificationLine.Text("No issues detected")))
        assertEquals("CPU 23% • FPS 60", metrics.summary())
        assertEquals("No issues detected", text.summary())
    }
}
