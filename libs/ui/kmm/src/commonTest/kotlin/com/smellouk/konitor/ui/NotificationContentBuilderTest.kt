package com.smellouk.konitor.ui

import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.issues.IssueType
import com.smellouk.konitor.issues.Severity
import kotlin.test.Test
import kotlin.test.assertEquals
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

    // ── NotificationTab enum (D-03) ───────────────────────────────────────────
    // These assertions cover the D-03 enum shape and replace the
    // formerly-separate NotificationTabTest.kt Wave 0 stub. Folded into this
    // file because there is exactly one builder consumer of the enum and the
    // builder's `when` dispatch already exercises all three values.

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

    // ── ACTIVITY tab ──────────────────────────────────────────────────────────

    @Test
    fun `activity text includes cpu fps memory in order`() {
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = true, fpsEnabled = true, memoryEnabled = true,
            networkEnabled = false, gpuEnabled = false
        )
        assertEquals("23% CPU • 60 FPS • 412 MB", NotificationContentBuilder.buildText(baseState, cfg))
    }

    @Test
    fun `activity text includes all five modules in order`() {
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = true, fpsEnabled = true, memoryEnabled = true,
            networkEnabled = true, gpuEnabled = true
        )
        assertEquals(
            "23% CPU • 60 FPS • 412 MB • 1.2 MB/s • 45% GPU",
            NotificationContentBuilder.buildText(baseState, cfg)
        )
    }

    @Test
    fun `activity text returns fallback when all modules disabled`() {
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = false, fpsEnabled = false, memoryEnabled = false,
            networkEnabled = false, gpuEnabled = false
        )
        assertEquals("No metrics enabled", NotificationContentBuilder.buildText(baseState, cfg))
    }

    @Test
    fun `activity text skips cpu when cpuUnsupported even if cpuEnabled`() {
        val state = baseState.copy(cpuUnsupported = true)
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = true, fpsEnabled = true, memoryEnabled = false,
            networkEnabled = false, gpuEnabled = false
        )
        assertEquals("60 FPS", NotificationContentBuilder.buildText(state, cfg))
    }

    @Test
    fun `activity text skips network when networkUnsupported even if networkEnabled`() {
        val state = baseState.copy(networkUnsupported = true)
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = false, fpsEnabled = false, memoryEnabled = false,
            networkEnabled = true, gpuEnabled = false
        )
        assertEquals("No metrics enabled", NotificationContentBuilder.buildText(state, cfg))
    }

    @Test
    fun `activity text skips gpu when gpuUnsupported`() {
        val state = baseState.copy(gpuUnsupported = true)
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = false, fpsEnabled = false, memoryEnabled = false,
            networkEnabled = false, gpuEnabled = true
        )
        assertEquals("No metrics enabled", NotificationContentBuilder.buildText(state, cfg))
    }

    @Test
    fun `activity text skips gpu when gpuUtilization is negative`() {
        val state = baseState.copy(gpuUtilization = -1f)
        val cfg = baseSettings.copy(
            notificationTab = NotificationTab.ACTIVITY,
            cpuEnabled = false, fpsEnabled = false, memoryEnabled = false,
            networkEnabled = false, gpuEnabled = true
        )
        assertEquals("No metrics enabled", NotificationContentBuilder.buildText(state, cfg))
    }

    // ── EVENTS tab ────────────────────────────────────────────────────────────

    @Test
    fun `events text returns fallback when no events`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.EVENTS)
        val state = baseState.copy(events = emptyList())
        assertEquals("No events logged", NotificationContentBuilder.buildText(state, cfg))
    }

    @Test
    fun `events text includes count and last name and duration`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.EVENTS)
        val state = baseState.copy(events = listOf(
            EventEntry("first", null, 0L),
            EventEntry("second", null, 0L),
            EventEntry("my_api_call", 42L, 0L)
        ))
        assertEquals("3 events • Last: my_api_call (42 ms)", NotificationContentBuilder.buildText(state, cfg))
    }

    @Test
    fun `events text omits duration when null`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.EVENTS)
        val state = baseState.copy(events = listOf(EventEntry("boot", null, 0L)))
        assertEquals("1 event • Last: boot", NotificationContentBuilder.buildText(state, cfg))
    }

    // ── ISSUES tab ────────────────────────────────────────────────────────────

    @Test
    fun `issues text returns fallback when no issues`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.ISSUES)
        val state = baseState.copy(issues = emptyList())
        assertEquals("No issues detected", NotificationContentBuilder.buildText(state, cfg))
    }

    @Test
    fun `issues text includes count and last message`() {
        val cfg = baseSettings.copy(notificationTab = NotificationTab.ISSUES)
        val first = Issue(
            id = "1",
            type = IssueType.SLOW_SPAN,
            severity = Severity.WARNING,
            message = "first issue",
            timestampMs = 0L
        )
        val last = Issue(
            id = "2",
            type = IssueType.SLOW_SPAN,
            severity = Severity.WARNING,
            message = "Slow Span detected",
            timestampMs = 0L
        )
        val state = baseState.copy(issues = listOf(first, last))
        assertEquals("2 issues • Last: Slow Span detected", NotificationContentBuilder.buildText(state, cfg))
    }

    // ── Length cap ────────────────────────────────────────────────────────────

    @Test
    fun `text is truncated to 100 chars with ellipsis`() {
        val longMessage = "x".repeat(200)
        val cfg = baseSettings.copy(notificationTab = NotificationTab.ISSUES)
        val state = baseState.copy(issues = listOf(Issue(
            id = "1",
            type = IssueType.SLOW_SPAN,
            severity = Severity.WARNING,
            message = longMessage,
            timestampMs = 0L
        )))
        val text = NotificationContentBuilder.buildText(state, cfg)
        assertTrue(text.length <= 100, "expected length <= 100 but was ${text.length}")
        assertTrue(text.endsWith("…"), "expected trailing ellipsis: $text")
    }
}
