package com.smellouk.konitor

import com.smellouk.konitor.api.Cleanable
import com.smellouk.konitor.api.Config
import com.smellouk.konitor.api.EMPTY
import com.smellouk.konitor.api.EventDriven
import com.smellouk.konitor.api.Info
import com.smellouk.konitor.api.InfoListener
import com.smellouk.konitor.api.IntegrationModule
import com.smellouk.konitor.api.KonitorEvent
import com.smellouk.konitor.api.Logger
import com.smellouk.konitor.api.Performance
import com.smellouk.konitor.api.PerformanceModule
import com.smellouk.konitor.api.UserEventInfo
import com.smellouk.konitor.api.currentPlatform
import kotlin.reflect.KClass

open class Engine {

    // Visible for testing
    @PublishedApi
    internal val performanceList: MutableList<Performance<*, *, *>> = CopyOnWriteList()

    // Visible for testing
    @PublishedApi
    internal val integrationList: MutableList<IntegrationModule> = CopyOnWriteList()

    // Visible for testing
    @PublishedApi
    internal val mapListeners: MutableMap<KClass<*>, MutableList<InfoListener<*>>> = mutableMapOf()

    // Guards the structure of mapListeners. The slots themselves are CopyOnWriteLists.
    // Never invoke user code while holding it: NSLock is not reentrant.
    private val listenersLock: EngineEventLock = EngineEventLock()

    // Phase 24 D-08/D-11: thread-safe circular event buffer.
    @PublishedApi
    internal val eventBufferLock: EngineEventLock = EngineEventLock()

    @PublishedApi
    internal val eventBuffer: ArrayDeque<EventRecord> = ArrayDeque()

    // Visible for testing
    @PublishedApi
    internal var config: KonitorConfig = KonitorConfig.DEFAULT
        set(value) {
            logger = value.logger
            field = value
        }

    // Visible for testing
    @PublishedApi
    internal var logger: Logger = Logger.EMPTY

    init {
        seedListenerSlots()
    }

    open fun start() {
        performanceList.forEach { performance ->
            performance.start()
        }
    }

    open fun stop() {
        performanceList.forEach { performance ->
            performance.stop()
        }
    }

    open fun clear() {
        // Clean integrations first so they can flush before metric modules stop.
        // Each clean() is wrapped — a buggy integration must never block teardown.
        integrationList.forEach { integration ->
            try {
                integration.clean()
            } catch (t: Throwable) {
                logger.log(
                    "IntegrationModule.clean() threw during Engine.clear(): " +
                        "${t::class.simpleName} ${t.message}"
                )
            }
        }
        integrationList.clear()

        // Stop before clean: a watcher left running would outlive the engine's reference
        // to it and could never be stopped again.
        performanceList.forEach { performance -> tearDown(performance) }
        performanceList.clear()
        listenersLock.withLock { mapListeners.clear() }
        // Re-seed non-module listener slots so addInfoListener continues to work
        // across full clear+install cycles.
        seedListenerSlots()
        eventBufferLock.withLock { eventBuffer.clear() }
    }

    // ValidationInfo (FEAT-03) and UserEventInfo have no PerformanceModule that installs
    // them, so their slots must always exist — otherwise addInfoListener would only log
    // "Can't add listener" for them.
    private fun seedListenerSlots() {
        ensureListenerSlot(ValidationInfo::class)
        ensureListenerSlot(UserEventInfo::class)
    }

    @PublishedApi
    internal fun listenerSlot(type: KClass<*>): MutableList<InfoListener<*>>? =
        listenersLock.withLock { mapListeners[type] }

    @PublishedApi
    internal fun ensureListenerSlot(type: KClass<*>): MutableList<InfoListener<*>> =
        listenersLock.withLock { mapListeners.getOrPut(type) { CopyOnWriteList() } }

    @PublishedApi
    internal fun removeListenerSlot(type: KClass<*>) {
        listenersLock.withLock { mapListeners.remove(type) }
    }

    // A failing module must never block the teardown of the others or reach the host app.
    @PublishedApi
    internal fun tearDown(performance: Performance<*, *, *>) {
        try {
            performance.stop()
        } catch (t: Throwable) {
            logger.log("Performance.stop() threw: ${t::class.simpleName} ${t.message}")
        }
        try {
            (performance as? Cleanable)?.clean()
        } catch (t: Throwable) {
            logger.log("Performance.clean() threw: ${t::class.simpleName} ${t.message}")
        }
    }

    inline fun <reified I : Info> addInfoListener(noinline listener: InfoListener<I>): Engine {
        listenerSlot(I::class)?.add(listener)
            ?: logger.log(
                "Can't add listener, maybe you should try to install a module before adding a listener"
            )
        return this
    }

    @Suppress("UNCHECKED_CAST")
    inline fun <reified I : Info> emit(info: I) {
        (listenerSlot(I::class) as? List<InfoListener<I>>)?.forEach { it.invoke(info) }
    }

    inline fun <reified I : Info> removeInfoListener(noinline listener: InfoListener<I>) {
        listenerSlot(I::class)?.remove(listener)
    }

    /**
     * Register an [IntegrationModule] that receives a [KonitorEvent] for every Info
     * emitted by an installed metric module. Per Phase 16 D-02.
     *
     * Safe to call before or after `install(...)`. Integrations registered before
     * any module is installed will start receiving events as soon as a module is
     * installed and produces an Info update.
     *
     * Returns `this` to support fluent chaining: `konitor.addIntegration(a).addIntegration(b)`.
     */
    fun addIntegration(integration: IntegrationModule): Engine {
        integrationList.add(integration)
        return this
    }

    /**
     * Remove a previously registered [IntegrationModule]. The integration's
     * [IntegrationModule.clean] is called BEFORE removal so it can shut down its
     * underlying SDK if needed. No-op if [integration] was never added.
     */
    fun removeIntegration(integration: IntegrationModule): Engine {
        if (integrationList.remove(integration)) {
            try {
                integration.clean()
            } catch (t: Throwable) {
                logger.log("IntegrationModule.clean() threw: ${t::class.simpleName} ${t.message}")
            }
        }
        return this
    }

    @PublishedApi
    internal fun dispatchToIntegrations(event: KonitorEvent) {
        // integrationList iterates over a snapshot, so an integration may re-enter and
        // call removeIntegration during onEvent. Per threat T-16-02, a single
        // integration's failure must never affect the others or Konitor core.
        for (integration in integrationList) {
            try {
                integration.onEvent(event)
            } catch (t: Throwable) {
                logger.log(
                    "IntegrationModule.onEvent threw: ${t::class.simpleName} ${t.message}"
                )
            }
        }
    }

    /**
     * Phase 24 D-01. Buffer a named instant event and dispatch a
     * `KonitorEvent(moduleName="event")` to integrations.
     *
     * [UserEventInfo] listeners and integrations are invoked synchronously on the calling
     * thread, unlike metric listeners. Switch threads in the listener before touching UI.
     *
     * No-op when [KonitorConfig.eventsEnabled] is `false` (D-06).
     */
    fun logEvent(name: String) {
        if (!config.eventsEnabled) return
        val tsNs = engineCurrentTimeNs()
        bufferEvent(EventRecord(tsNs, name, durationNs = null))
        dispatchEvent(name = name, timestampNs = tsNs, durationMs = null)
    }

    /**
     * Phase 24 D-02. Begin a duration event. Returns an [EventToken] consumed by
     * [endEvent]. Returns a sentinel token (with startNs=0) when events are disabled —
     * endEvent on that sentinel is a safe no-op.
     */
    fun startEvent(name: String): EventToken {
        if (!config.eventsEnabled) return EventToken(name, startNs = 0L)
        return EventToken(name = name, startNs = engineCurrentTimeNs())
    }

    /**
     * Phase 24 D-03. Complete a duration event started by [startEvent]. Computes
     * `durationNs = engineCurrentTimeNs() - token.startNs`, buffers an [EventRecord],
     * and dispatches a `KonitorEvent` carrying the duration in milliseconds.
     *
     * No-op when events are disabled or when token.startNs is 0 (the sentinel).
     */
    fun endEvent(token: EventToken) {
        if (!config.eventsEnabled || token.startNs == 0L) return
        val nowNs = engineCurrentTimeNs()
        val durationNs = nowNs - token.startNs
        bufferEvent(EventRecord(token.startNs, token.name, durationNs))
        dispatchEvent(
            name = token.name,
            timestampNs = token.startNs,
            durationMs = durationNs / NS_PER_MS
        )
    }

    /**
     * Phase 24 D-04. Run [block], surrounding it with [startEvent] / [endEvent].
     * The token is closed in a `finally` so durations are recorded even when [block]
     * throws — the exception is then re-raised to the caller.
     *
     * Inline so `block` is captured zero-allocation; calls only public Engine APIs
     * (no @PublishedApi member access required from the call site).
     */
    inline fun <T> measureEvent(name: String, block: () -> T): T {
        val token = startEvent(name)
        return try {
            block()
        } finally {
            endEvent(token)
        }
    }

    /**
     * Phase 24 D-07. Emit a Journey-style summary of the event buffer to [logger].
     * Format:
     * ```
     * ===> Konitor Events: begin
     *     [timestampNs=12345] user_login
     *     [timestampNs=12345] purchase
     *     [timestampNs=12345] video_playback (1024 ms)
     * worst duration: video_playback, 1024 ms
     * total events: 3
     * <=== Konitor Events: end
     * ```
     *
     * Empty buffer renders the header/footer with `total events: 0` and no body.
     */
    fun dumpEvents() {
        val snapshot = eventBufferLock.withLock { eventBuffer.toList() }
        val sb = StringBuilder()
        sb.append("===> Konitor Events: begin\n")
        snapshot.forEach { e ->
            val durMs = e.durationNs?.let { it / NS_PER_MS }
            if (durMs != null) {
                sb.append("    [timestampNs=").append(e.timestampNs)
                    .append("] ").append(e.name).append(" (").append(durMs).append(" ms)\n")
            } else {
                sb.append("    [timestampNs=").append(e.timestampNs)
                    .append("] ").append(e.name).append('\n')
            }
        }
        val worst = snapshot.filter { it.durationNs != null }
            .maxByOrNull { it.durationNs!! }
        if (worst != null) {
            val worstMs = worst.durationNs!! / NS_PER_MS
            sb.append("worst duration: ").append(worst.name)
                .append(", ").append(worstMs).append(" ms\n")
        }
        sb.append("total events: ").append(snapshot.size).append('\n')
        sb.append("<=== Konitor Events: end")
        logger.log(sb.toString())
    }

    /**
     * Phase 24 D-10. Snapshot of the current event buffer; does NOT clear the buffer.
     * Called by `RecordingManager.exportTrace()` to fold custom events into the
     * Perfetto trace.
     */
    fun drainEvents(): List<EventRecord> = eventBufferLock.withLock { eventBuffer.toList() }

    private fun bufferEvent(record: EventRecord) {
        eventBufferLock.withLock {
            if (eventBuffer.size >= EVENT_BUFFER_CAPACITY) eventBuffer.removeFirst()
            eventBuffer.addLast(record)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun dispatchEvent(name: String, timestampNs: Long, durationMs: Long?) {
        val info = UserEventInfo(name, durationMs)
        // Push to direct listeners (addInfoListener<UserEventInfo> subscribers).
        (listenerSlot(UserEventInfo::class) as? List<InfoListener<UserEventInfo>>)
            ?.forEach { it.invoke(info) }
        if (integrationList.isEmpty()) return
        val event = KonitorEvent(
            moduleName = "event",
            timestampMs = timestampNs / NS_PER_MS,
            platform = currentPlatform,
            info = info
        )
        dispatchToIntegrations(event)
    }

    @Suppress("UNCHECKED_CAST")
    inline fun <C : Config, reified I : Info> uninstall(module: PerformanceModule<C, I>) {
        val target = performanceList.find { it::class == module.performance::class } ?: return
        tearDown(target)
        performanceList.remove(target)
        removeListenerSlot(I::class)
    }

    @Suppress("UNCHECKED_CAST")
    inline fun <C : Config, reified I : Info> install(module: PerformanceModule<C, I>) {
        with(module) {
            if (performanceList.any { it::class == performance::class }) {
                logger.log("${performance::class.simpleName} performance is already installed!")
                return
            }
            val slot = ensureListenerSlot(I::class) as MutableList<InfoListener<I>>

            // Internal integration fan-out listener. Added FIRST so that user listeners
            // registered later via addInfoListener still see Info updates after this one
            // has dispatched the KonitorEvent. The lowercase moduleName mirrors the
            // existing Module class naming convention (e.g., CpuInfo -> "cpu").
            val moduleName: String = I::class.simpleName
                ?.removeSuffix("Info")
                ?.lowercase()
                ?: "unknown"
            val integrationFanOut: InfoListener<I> = { info ->
                if (integrationList.isNotEmpty()) {
                    val event = KonitorEvent(
                        moduleName = moduleName,
                        timestampMs = engineCurrentTimeMs(),
                        platform = currentPlatform,
                        info = info
                    )
                    dispatchToIntegrations(event)
                }
            }
            slot.add(integrationFanOut)

            val isInitialized = config.isEnabled && performance.initialize(
                config,
                slot
            )
            if (isInitialized) {
                performanceList.add(performance)
            } else {
                // Keep the slot but drop the fan-out: a later successful install adds its
                // own, and two of them would send every event to integrations twice.
                slot.remove(integrationFanOut)
                logger.log(
                    "${performance::class.simpleName} performance is not initialized! " +
                            "could be disabled or failed to initialize."
                )
            }
        }
    }

    /**
     * Health check (FEAT-03 / D-09–D-13). Iterates installed modules and returns a
     * list of human-readable problem strings — one per module that has been
     * initialised for at least 10 seconds without delivering a sample. Also
     * emits the result to every registered [ValidationInfo] listener so callers
     * can subscribe instead of polling.
     *
     * Elapsed-time anchor (revision-1):
     * - If `lastValidSampleAt != 0L`: elapsed = nowMs - lastValidSampleAt.
     * - If `lastValidSampleAt == 0L` AND `installedAt != 0L`: elapsed = nowMs - installedAt.
     *   This is the "module installed for 10+ seconds but never delivered" SC #3 case.
     * - If both are 0L (never started): skip the module entirely.
     * Without the installedAt anchor, modules with `lastValidSampleAt == 0L` would be
     * compared against epoch (0L), so any wall-clock greater than 10_000ms would
     * trivially flag every freshly-installed module as a 10-second problem.
     *
     * [EventDriven] modules are skipped: having nothing to report is their healthy state.
     *
     * This is a point-in-time call (D-13). No background scheduling. Callers
     * invoke it on demand — typically after their own setup-timeout window.
     */
    @Suppress("UNCHECKED_CAST")
    fun validate(): List<String> {
        val nowMs = engineCurrentTimeMs()
        val problems = performanceList.mapNotNull { performance ->
            if (performance is EventDriven) return@mapNotNull null
            val last = performance.lastValidSampleAt
            val installed = performance.installedAt
            val elapsed = when {
                last != 0L -> nowMs - last
                installed != 0L -> nowMs - installed
                else -> return@mapNotNull null  // never started
            }
            if (elapsed >= VALIDATION_THRESHOLD_MS) {
                val name = performance::class.simpleName ?: "Unknown"
                "$name: no valid samples for ${elapsed / MS_PER_SECOND}s (threshold: 10s)"
            } else {
                null
            }
        }
        // Emit the list as ValidationInfo to all registered listeners (D-12).
        (listenerSlot(ValidationInfo::class) as? List<InfoListener<ValidationInfo>>)
            ?.forEach { it.invoke(ValidationInfo(problems)) }
        return problems
    }

    private companion object {
        private const val VALIDATION_THRESHOLD_MS: Long = 10_000L
        private const val MS_PER_SECOND: Long = 1_000L
        private const val EVENT_BUFFER_CAPACITY: Int = 1000
        private const val NS_PER_MS: Long = 1_000_000L
    }
}
