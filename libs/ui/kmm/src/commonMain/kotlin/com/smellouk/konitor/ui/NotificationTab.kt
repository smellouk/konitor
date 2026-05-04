package com.smellouk.konitor.ui

/**
 * Selects which panel tab the persistent notification surfaces (Phase 27, D-03).
 *
 * Persisted via SettingsRepository as the `notification_tab` string key using `name`.
 */
public enum class NotificationTab { ACTIVITY, EVENTS, ISSUES }
