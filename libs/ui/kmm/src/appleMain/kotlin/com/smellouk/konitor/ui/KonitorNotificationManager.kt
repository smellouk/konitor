@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlinx.cinterop.BetaInteropApi::class,
)

package com.smellouk.konitor.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

/**
 * Apple (iOS + macOS) persistent notification manager for KonitorUI (Phase 27).
 *
 * Renders structured content from [NotificationContent]:
 *   - title    → UNMutableNotificationContent.title   ("Konitor")
 *   - subtitle → UNMutableNotificationContent.subtitle ("● Activity")
 *   - body     → lines joined with \n; Metric lines rendered as Unicode block bars
 *                ("▮▮▮▯▯  CPU  42%") — no color spans available on iOS.
 *
 * Lifecycle / safety / replace semantics unchanged from Phase 27 initial implementation.
 * Throttle: combine(state, settings).sample(2_000L).
 */
@Suppress("UNCHECKED_CAST")
@OptIn(FlowPreview::class)
internal class KonitorNotificationManager {

    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var updateJob: Job? = null
    private var authorizationRequested = false

    fun start(
        state: StateFlow<KonitorUiState>,
        settings: StateFlow<KonitorUiSettings>
    ) {
        val firstSettings = settings.value
        if (firstSettings.notificationEnabled) {
            requestAuthorizationOnce()
            postNotification(NotificationContentBuilder.build(state.value, firstSettings))
        }

        updateJob?.cancel()
        updateJob = scope.launch {
            combine(state, settings) { s, cfg -> s to cfg }
                .sample(SAMPLE_MS)
                .collect { (s, cfg) ->
                    if (cfg.notificationEnabled) {
                        requestAuthorizationOnce()
                        postNotification(NotificationContentBuilder.build(s, cfg))
                    } else {
                        removeNotification()
                    }
                }
        }
    }

    fun cancel() {
        updateJob?.cancel()
        updateJob = null
        removeNotification()
    }

    fun clear() {
        cancel()
        scope.cancel()
    }

    private fun requestAuthorizationOnce() {
        if (authorizationRequested) return
        authorizationRequested = true
        try {
            center.requestAuthorizationWithOptions(
                UNAuthorizationOptionAlert or UNAuthorizationOptionBadge
            ) { _, _ -> }
        } catch (_: Exception) { }
    }

    private fun postNotification(content: NotificationContent) {
        val notifContent = UNMutableNotificationContent()
        notifContent.setTitle(content.title)
        notifContent.setSubtitle(content.subtitle)
        notifContent.setBody(content.lines.joinToString("\n") { it.toBodyLine() })
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = NOTIFICATION_IDENTIFIER,
            content = notifContent,
            trigger = null
        )
        try {
            center.addNotificationRequest(request) { _ -> }
        } catch (_: Exception) { }
    }

    private fun removeNotification() {
        try {
            center.removePendingNotificationRequestsWithIdentifiers(listOf(NOTIFICATION_IDENTIFIER))
        } catch (_: Exception) { }
        try {
            center.removeDeliveredNotificationsWithIdentifiers(listOf(NOTIFICATION_IDENTIFIER))
        } catch (_: Exception) { }
    }

    private fun NotificationLine.toBodyLine(): String = when (this) {
        is NotificationLine.Metric ->
            "${FILLED.repeat(filledSegs)}${EMPTY.repeat(BAR_COUNT - filledSegs)}  ${label.padEnd(LABEL_PAD)}  $value"
        is NotificationLine.Text -> text
    }

    private companion object {
        const val NOTIFICATION_IDENTIFIER = "com.smellouk.konitor.metrics"
        const val SAMPLE_MS = 2_000L
        const val FILLED = "▮"
        const val EMPTY = "▯"
        const val BAR_COUNT = 5
        const val LABEL_PAD = 3
    }
}
