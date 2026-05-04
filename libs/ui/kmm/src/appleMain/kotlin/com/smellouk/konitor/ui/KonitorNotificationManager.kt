@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlinx.cinterop.BetaInteropApi::class,
)

package com.smellouk.konitor.ui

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
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

/**
 * Apple (iOS + macOS + tvOS) persistent notification manager for KonitorUI (Phase 27).
 *
 * Lifecycle:
 *   - [start] requests authorization once (D-19), posts immediately if enabled, then collects
 *     combine(state, settings).debounce(2_000L) for subsequent updates.
 *   - [cancel] cancels the coroutine job and removes BOTH pending and delivered notifications
 *     by identifier — per RESEARCH Pitfall 6, removePending alone leaves delivered ones visible.
 *   - [clear] also tears down the coroutine scope.
 *
 * Replace semantics (D-20): `add(_:withCompletionHandler:)` with the same identifier replaces
 * any pending request — and overwrites the delivered notification in the system notification
 * centre too. We do not need to call remove*ByIdentifier between updates.
 *
 * Safety rule (D-06): every UNUserNotificationCenter call is wrapped in try/catch.
 *
 * Platform reach (D-21/D-23): this class is in `appleMain` and therefore visible to iOS,
 * macOS, AND tvOS targets. tvOS does not surface user notifications, but `tvosMain/KonitorUi.kt`
 * is a tvOS-specific override that does NOT instantiate this manager, so tvOS effectively no-ops
 * without any code-level override of this class.
 *
 * @file:OptIn enables the cinterop opt-ins required by appleMain (matches appleMain/KonitorUi.kt).
 */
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
            postNotification(NotificationContentBuilder.buildText(state.value, firstSettings))
        }

        updateJob?.cancel()
        updateJob = scope.launch {
            combine(state, settings) { s, cfg -> s to cfg }
                .debounce(DEBOUNCE_MS)
                .collect { (s, cfg) ->
                    if (cfg.notificationEnabled) {
                        // D-13: re-enable mid-session triggers an immediate post.
                        requestAuthorizationOnce()
                        postNotification(NotificationContentBuilder.buildText(s, cfg))
                    } else {
                        // D-10/D-12: disable mid-session removes the notification, observation continues.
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
            // D-19: request .alert + .badge once on first start when notificationEnabled = true.
            // If the user denies, subsequent posts are silently inactive (system swallows them).
            center.requestAuthorizationWithOptions(
                UNAuthorizationOptionAlert or UNAuthorizationOptionBadge
            ) { _, _ ->
                // granted/denied — silent either way per D-19.
            }
        } catch (_: Exception) {
            // D-06
        }
    }

    private fun postNotification(text: String) {
        val content = UNMutableNotificationContent()
        content.setTitle(TITLE)
        content.setBody(text)
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = NOTIFICATION_IDENTIFIER, // D-20: same identifier replaces previous request
            content = content,
            trigger = null // D-22: immediate delivery, not scheduled
        )
        try {
            center.addNotificationRequest(request) { _ -> /* error absorbed per D-06 */ }
        } catch (_: Exception) {
            // D-06
        }
    }

    private fun removeNotification() {
        // RESEARCH Pitfall 6: BOTH calls required — pending alone does not remove a delivered one.
        try {
            center.removePendingNotificationRequestsWithIdentifiers(listOf(NOTIFICATION_IDENTIFIER))
        } catch (_: Exception) {
            // D-06
        }
        try {
            center.removeDeliveredNotificationsWithIdentifiers(listOf(NOTIFICATION_IDENTIFIER))
        } catch (_: Exception) {
            // D-06
        }
    }

    private companion object {
        const val NOTIFICATION_IDENTIFIER = "com.smellouk.konitor.metrics" // D-20
        const val DEBOUNCE_MS = 2_000L // D-09
        const val TITLE = "Konitor"
    }
}
