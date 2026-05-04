package com.smellouk.konitor.ui

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

/**
 * Android persistent notification manager for KonitorUI (Phase 27).
 *
 * Lifecycle:
 *   - [start] creates the channel (idempotent) and begins observing state + settings.
 *   - [cancel] cancels the OS notification and stops observing, but keeps the scope alive
 *     so the manager can be reused.
 *   - [clear] cancels everything including the scope. Used when the parent overlay tears down.
 *
 * Safety rule (D-06): every NotificationManagerCompat call is wrapped in try/catch.
 * On API 33+ a missing POST_NOTIFICATIONS grant raises SecurityException — absorbed silently
 * because the library does not request the runtime permission (D-18).
 *
 * Throttle (D-09): combine(state, settings).debounce(2_000L). The leading edge is delivered
 * synchronously by [start] before the flow collection begins, so the user sees the first value
 * immediately and subsequent updates at most once per ~2 seconds.
 *
 * Test seam: the `dispatcher` constructor parameter defaults to `Dispatchers.Main` for production
 * and is overridable in tests (see KonitorNotificationManagerTest) to inject a TestDispatcher.
 */
@OptIn(FlowPreview::class)
internal class KonitorNotificationManager(
    private val context: Context,
    dispatcher: CoroutineContext = Dispatchers.Main
) {

    private val notificationManager = NotificationManagerCompat.from(context)
    private val scope = CoroutineScope(dispatcher + SupervisorJob())

    // Internal so unit tests can assert job lifecycle (D-09).
    internal var updateJob: Job? = null
        private set

    fun start(
        state: StateFlow<KonitorUiState>,
        settings: StateFlow<KonitorUiSettings>
    ) {
        ensureChannel()

        // D-11/D-13: post immediately if enabled so the user sees content on the first frame.
        val firstSettings = settings.value
        if (firstSettings.notificationEnabled) {
            postNotification(NotificationContentBuilder.buildText(state.value, firstSettings))
        }

        updateJob?.cancel()
        updateJob = scope.launch {
            combine(state, settings) { s, cfg -> s to cfg }
                .debounce(DEBOUNCE_MS)
                .collect { (s, cfg) ->
                    if (cfg.notificationEnabled) {
                        // D-13: re-enabled mid-session -> post immediately on next emission.
                        postNotification(NotificationContentBuilder.buildText(s, cfg))
                    } else {
                        // D-10/D-12: disabled mid-session -> cancel without stopping observation
                        // so a re-enable can resume posting.
                        cancelOsNotification()
                    }
                }
        }
    }

    fun cancel() {
        updateJob?.cancel()
        updateJob = null
        cancelOsNotification()
    }

    fun clear() {
        cancel()
        scope.cancel()
    }

    private fun ensureChannel() {
        // D-15: NotificationChannelCompat handles API 26+ branching internally.
        try {
            val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName("Konitor Metrics")
                .setShowBadge(false)
                .build()
            notificationManager.createNotificationChannel(channel)
        } catch (_: Exception) {
            // D-06: never propagate. Worst case the channel doesn't exist and notify() also fails.
        }
    }

    private fun postNotification(text: String) {
        // D-16: FLAG_IMMUTABLE via PendingIntentCompat (isMutable = false). Target KonitorPanelActivity.
        val pendingIntent = PendingIntentCompat.getActivity(
            context,
            0,
            Intent(context, KonitorPanelActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT,
            false
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(TITLE)
            .setContentText(text)
            .setOngoing(true) // D-14
            .setAutoCancel(false) // D-14
            .setOnlyAlertOnce(true) // suppress sound/vibration on every update
            .setContentIntent(pendingIntent)
            .build()
        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // D-18: SecurityException when POST_NOTIFICATIONS not granted on API 33+. Absorb.
        }
    }

    private fun cancelOsNotification() {
        try {
            notificationManager.cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
            // D-06
        }
    }

    private companion object {
        const val CHANNEL_ID = "konitor_metrics" // D-15
        const val NOTIFICATION_ID = 0x4B4F4E54 // D-17 ("KONT" in ASCII)
        const val DEBOUNCE_MS = 2_000L // D-09
        const val TITLE = "Konitor"
    }
}
