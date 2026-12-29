package com.smellouk.konitor.ui

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

/**
 * Owns the persistent notification for one attach/detach cycle: the notification itself
 * ([KonitorNotificationManager]) and the foreground service that decorates it
 * ([KonitorMonitorService]), which runs only while `notificationEnabled` is true.
 *
 * Test seams: [dispatcher], [startService] and [stopService].
 */
internal class KonitorNotificationController(
    context: Context,
    private val state: StateFlow<KonitorUiState>,
    private val settings: StateFlow<KonitorUiSettings>,
    dispatcher: CoroutineContext = Dispatchers.Main,
    private val startService: () -> Unit = { KonitorMonitorService.start(context) },
    private val stopService: () -> Unit = { KonitorMonitorService.stop(context) }
) {
    private val notificationManager = KonitorNotificationManager(context, dispatcher)
    private val scope = CoroutineScope(dispatcher + SupervisorJob())

    // Main thread only, like every caller of this class.
    private var isAppClosed = false

    fun start() {
        KonitorServiceBridge.state = state
        KonitorServiceBridge.settings = settings
        KonitorServiceBridge.onAppClosed = ::onAppClosed
        notificationManager.start(state, settings)
        scope.launch {
            settings.map { it.notificationEnabled }
                .distinctUntilChanged()
                .collect { enabled -> if (enabled && !isAppClosed) startService() else stopService() }
        }
    }

    /**
     * Foreground status may have been refused (process started in the background) or lost
     * (dataSync time limit, which the system resets once the user opens the app), so ask
     * again whenever a host activity resumes. Harmless when the service is already running.
     */
    fun onHostResumed() {
        if (isAppClosed) {
            isAppClosed = false
            notificationManager.start(state, settings)
        }
        if (settings.value.notificationEnabled) startService()
    }

    /**
     * The foreground service keeps the process alive after the app is swiped away from
     * recents, so without this the notification would outlive the app. [onHostResumed]
     * brings it back.
     */
    private fun onAppClosed() {
        isAppClosed = true
        stopService()
        notificationManager.cancel()
    }

    fun stop() {
        scope.cancel()
        KonitorServiceBridge.state = null
        KonitorServiceBridge.settings = null
        KonitorServiceBridge.onAppClosed = null
        stopService()
        notificationManager.clear()
    }
}
