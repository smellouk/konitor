package com.smellouk.konitor.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("IllegalIdentifier", "MagicNumber")
class NotificationContentFlowTest {
    private val state = MutableStateFlow(KonitorUiState.EMPTY)
    private val settings = MutableStateFlow(KonitorUiSettings(notificationEnabled = true))
    private val emissions = mutableListOf<NotificationContent?>()

    private fun TestScope.collectEmissions() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            notificationContentFlow(state, settings).collect { emissions.add(it) }
        }
    }

    @Test
    fun `emits current content immediately when enabled`() = runTest {
        collectEmissions()

        assertEquals(1, emissions.size)
        assertNotNull(emissions[0])
    }

    @Test
    fun `emits only null when disabled`() = runTest {
        settings.value = settings.value.copy(notificationEnabled = false)
        collectEmissions()
        state.value = state.value.copy(fps = 30)
        advanceTimeBy(10_000L)

        assertEquals(listOf<NotificationContent?>(null), emissions)
    }

    @Test
    fun `does not re-emit when the rendered content is unchanged`() = runTest {
        settings.value = settings.value.copy(notificationTab = NotificationTab.EVENTS)
        collectEmissions()

        // Metrics keep changing, but the Events tab does not render them.
        repeat(5) { i ->
            state.value = state.value.copy(fps = i + 1)
            advanceTimeBy(NOTIFICATION_SAMPLE_MS)
        }

        assertEquals(1, emissions.size)
    }

    @Test
    fun `coalesces changes within one sample window to the latest`() = runTest {
        collectEmissions()

        state.value = state.value.copy(fps = 10)
        state.value = state.value.copy(fps = 20)
        assertEquals(1, emissions.size)
        advanceTimeBy(NOTIFICATION_SAMPLE_MS + 1)

        assertEquals(2, emissions.size)
        assertEquals(NotificationContentBuilder.build(state.value, settings.value), emissions[1])
    }

    @Test
    fun `toggling is reflected without waiting for the sample window`() = runTest {
        collectEmissions()

        settings.value = settings.value.copy(notificationEnabled = false)
        assertEquals(2, emissions.size)
        assertNull(emissions[1])

        settings.value = settings.value.copy(notificationEnabled = true)
        assertEquals(3, emissions.size)
        assertNotNull(emissions[2])
    }
}
