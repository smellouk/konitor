package com.smellouk.konitor.ui

// Phase 27 (D-21/D-23): tvOS reuses the appleMain KonitorNotificationManager class without
// override — but the tvOS-specific KonitorUi.kt (this same source set) does NOT instantiate
// the manager from its actual fun attach()/detach(), so the class is dead code on tvOS at
// runtime. This satisfies D-23 ("tvOS: no-op") without requiring any platform-specific
// override of the manager itself.
//
// This file exists purely as documentation of that contract. The constant below is referenced
// nowhere — it is a marker for greppability and to make this file's intent obvious.
internal const val KONITOR_NOTIFICATIONS_SUPPORTED_ON_TVOS: Boolean = false
