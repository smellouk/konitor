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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

/**
 * iOS persistent notification manager for KonitorUI (Phase 27).
 *
 * Renders structured content from [NotificationContent]:
 *   - title    → UNMutableNotificationContent.title   ("Konitor")
 *   - subtitle → UNMutableNotificationContent.subtitle ("● Activity")
 *   - body     → lines joined with \n; Metric lines rendered as Unicode block bars
 *                ("▮▮▮▯▯  CPU  42%") — no color spans available on iOS.
 *
 * Throttle and de-duplication: see [notificationContentFlow]. Nothing is posted until the
 * user has granted authorization, so the first content is not lost to the pending prompt.
 */
@Suppress("UNCHECKED_CAST")
internal actual class KonitorNotificationManager actual constructor() {

    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var updateJob: Job? = null
    private var authorizationRequested = false
    private val authorized = MutableStateFlow(false)

    actual fun start(
        state: StateFlow<KonitorUiState>,
        settings: StateFlow<KonitorUiSettings>
    ) {
        updateJob?.cancel()
        updateJob = scope.launch {
            notificationContentFlow(state, settings).collectLatest { content ->
                if (content != null) {
                    requestAuthorizationOnce()
                    authorized.first { it }
                    postNotification(content)
                } else {
                    // Ask again on the next enable: the user may have changed the permission.
                    authorizationRequested = false
                    removeNotification()
                }
            }
        }
    }

    actual fun clear() {
        updateJob?.cancel()
        updateJob = null
        removeNotification()
        scope.cancel()
    }

    private fun requestAuthorizationOnce() {
        if (authorizationRequested) return
        authorizationRequested = true
        try {
            center.requestAuthorizationWithOptions(
                UNAuthorizationOptionAlert or UNAuthorizationOptionBadge
            ) { granted, _ -> authorized.value = granted }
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
        const val FILLED = "▮"
        const val EMPTY = "▯"
        const val BAR_COUNT = 5
        const val LABEL_PAD = 3
    }
}
