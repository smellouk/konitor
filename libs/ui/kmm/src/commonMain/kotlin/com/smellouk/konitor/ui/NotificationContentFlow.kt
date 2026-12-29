package com.smellouk.konitor.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.sample

internal const val NOTIFICATION_SAMPLE_MS = 2_000L

/**
 * What the persistent notification should currently show; `null` means "no notification".
 *
 * - Toggling `notificationEnabled` is reflected immediately (D-12/D-13).
 * - While enabled, updates are throttled to one per [NOTIFICATION_SAMPLE_MS] (D-09).
 * - A value is only emitted when it differs from the previous one, so collectors never
 *   re-post an identical notification.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
internal fun notificationContentFlow(
    state: StateFlow<KonitorUiState>,
    settings: StateFlow<KonitorUiSettings>
): Flow<NotificationContent?> = settings
    .map { it.notificationEnabled }
    .distinctUntilChanged()
    .flatMapLatest { enabled ->
        if (enabled) enabledContentFlow(state, settings) else flowOf(null)
    }
    .distinctUntilChanged()

@OptIn(FlowPreview::class)
private fun enabledContentFlow(
    state: StateFlow<KonitorUiState>,
    settings: StateFlow<KonitorUiSettings>
): Flow<NotificationContent?> = flow {
    emit(NotificationContentBuilder.build(state.value, settings.value))
    emitAll(
        combine(state, settings) { s, cfg -> s to cfg }
            .sample(NOTIFICATION_SAMPLE_MS)
            .map { (s, cfg) -> NotificationContentBuilder.build(s, cfg) }
    )
}
