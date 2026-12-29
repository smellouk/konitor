package com.smellouk.konitor

import com.smellouk.konitor.api.Cleanable
import com.smellouk.konitor.api.Config
import com.smellouk.konitor.api.EMPTY
import com.smellouk.konitor.api.EventDriven
import com.smellouk.konitor.api.IWatcher
import com.smellouk.konitor.api.Info
import com.smellouk.konitor.api.InfoListener
import com.smellouk.konitor.api.IntegrationModule
import com.smellouk.konitor.api.KonitorEvent
import com.smellouk.konitor.api.Logger
import com.smellouk.konitor.api.Performance
import com.smellouk.konitor.api.PerformanceModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Install, clear and reinstall behaviour, exercised with real Performance instances. */
@Suppress("IllegalIdentifier")
class EngineTeardownTest {
    private val classToTest = Engine()
    private val watcher = FakeWatcher()

    @Test
    fun `clear should stop every performance`() {
        classToTest.install(module(FakePerformance(watcher)))
        classToTest.start()

        classToTest.clear()

        assertEquals(1, watcher.stopCount)
    }

    @Test
    fun `clear should tear down the remaining performances when one throws`() {
        classToTest.install(module(ThrowingPerformance()))
        classToTest.install(module(FakePerformance(watcher)))

        classToTest.clear()

        assertEquals(1, watcher.stopCount)
        assertTrue(classToTest.performanceList.isEmpty())
    }

    @Test
    fun `listener added after start should receive samples`() {
        val received = mutableListOf<FakeInfo>()
        classToTest.install(module(FakePerformance(watcher)))
        classToTest.start()

        classToTest.addInfoListener<FakeInfo> { received.add(it) }
        watcher.deliver(FakeInfo(1))

        assertEquals(listOf(FakeInfo(1)), received)
    }

    @Test
    fun `listener may remove itself while samples are dispatched`() {
        var firstCalls = 0
        var secondCalls = 0
        classToTest.install(module(FakePerformance(watcher)))
        classToTest.start()
        lateinit var first: InfoListener<FakeInfo>
        first = {
            firstCalls++
            classToTest.removeInfoListener(first)
        }
        classToTest.addInfoListener(first)
        classToTest.addInfoListener<FakeInfo> { secondCalls++ }

        repeat(2) { watcher.deliver(FakeInfo(it)) }

        assertEquals(1, firstCalls)
        assertEquals(2, secondCalls)
    }

    @Test
    fun `reinstalling the same instance after clear should reach only the new listeners`() {
        val before = mutableListOf<FakeInfo>()
        val after = mutableListOf<FakeInfo>()
        val module = module(FakePerformance(watcher))
        classToTest.install(module)
        classToTest.addInfoListener<FakeInfo> { before.add(it) }
        classToTest.start()
        classToTest.clear()

        classToTest.install(module)
        classToTest.addInfoListener<FakeInfo> { after.add(it) }
        classToTest.start()
        watcher.deliver(FakeInfo(2))

        assertTrue(before.isEmpty())
        assertEquals(listOf(FakeInfo(2)), after)
    }

    @Test
    fun `failed install should not duplicate integration events of a later install`() {
        val events = mutableListOf<KonitorEvent>()
        classToTest.addIntegration(object : IntegrationModule {
            override fun onEvent(event: KonitorEvent) {
                events.add(event)
            }

            override fun clean() = Unit
        })
        classToTest.install(module(FakePerformance(watcher), isEnabled = false))
        classToTest.install(module(FakePerformance(watcher)))
        classToTest.start()

        watcher.deliver(FakeInfo(3))

        assertEquals(1, events.size)
    }

    @Test
    fun `validate should skip event driven performances`() {
        val eventDriven = EventDrivenPerformance()
        val periodic = FakePerformance(watcher)
        classToTest.install(module(eventDriven))
        classToTest.install(module(periodic))
        eventDriven.installedAt = LONG_AGO_MS
        periodic.installedAt = LONG_AGO_MS

        val problems = classToTest.validate()

        assertEquals(1, problems.size)
        assertTrue(problems.single().startsWith("FakePerformance"))
    }

    private fun module(
        performance: Performance<Config, IWatcher<FakeInfo>, FakeInfo>,
        isEnabled: Boolean = true
    ) = PerformanceModule(FakeConfig(isEnabled), performance)

    private data class FakeInfo(val value: Int) : Info

    private class FakeConfig(override val isEnabled: Boolean) : Config {
        override val intervalInMs: Long = 1_000L
    }

    private class FakeWatcher : IWatcher<FakeInfo> {
        var stopCount = 0
        private var listeners: List<InfoListener<FakeInfo>> = emptyList()

        override fun startWatching(
            intervalInMs: Long,
            listeners: List<InfoListener<FakeInfo>>,
            onSampleDelivered: (() -> Unit)?
        ) {
            this.listeners = listeners
        }

        override fun stopWatching() {
            stopCount++
        }

        fun deliver(info: FakeInfo) = listeners.forEach { it.invoke(info) }
    }

    private class FakePerformance(watcher: FakeWatcher) :
        Performance<Config, IWatcher<FakeInfo>, FakeInfo>(watcher, Logger.EMPTY)

    private class EventDrivenPerformance :
        Performance<Config, IWatcher<FakeInfo>, FakeInfo>(FakeWatcher(), Logger.EMPTY), EventDriven

    private class ThrowingPerformance :
        Performance<Config, IWatcher<FakeInfo>, FakeInfo>(FakeWatcher(), Logger.EMPTY), Cleanable {
        override fun stop() = error("stop")

        override fun clean() = error("clean")
    }

    private companion object {
        const val LONG_AGO_MS = 1L
    }
}
