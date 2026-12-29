@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class, ExperimentalNativeApi::class)

package com.smellouk.konitor.ui.tv

import com.smellouk.konitor.ui.ChipPosition
import com.smellouk.konitor.ui.KonitorUiRepository
import com.smellouk.konitor.ui.nowMs
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIGestureRecognizerStateBegan
import platform.UIKit.UILongPressGestureRecognizer
import platform.UIKit.UIPressTypePlayPause
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowDidBecomeKeyNotification
import platform.UIKit.UIWindowLevelNormal
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.WeakReference

private const val LONG_PRESS_SECONDS = 0.5
private const val TICK_MS = 1_000L

/**
 * Everything that exists while the overlay is attached. It follows the host app's key window, so it
 * can start before the app has one and keeps working when the app switches windows.
 */
internal class OverlaySession(
    private val repository: KonitorUiRepository,
    private val position: ChipPosition
) {
    private val scope = CoroutineScope(
        Dispatchers.Main + SupervisorJob() + CoroutineExceptionHandler { _, _ -> }
    )
    private var host: WeakReference<UIWindow>? = null
    private var chip: ChipOverlay? = null
    private var panel: PanelOverlay? = null
    private var isPanelRequested = false
    private var observer: Any? = null

    private val pressTarget = ActionTarget { onLongPress() }
    private val longPress = UILongPressGestureRecognizer(target = pressTarget, action = pressTarget.selector).apply {
        allowedPressTypes = listOf(UIPressTypePlayPause)
        minimumPressDuration = LONG_PRESS_SECONDS
        delegate = pressTarget
    }

    fun start() {
        observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIWindowDidBecomeKeyNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { note -> guarded { (note?.`object` as? UIWindow)?.let(::adopt) } }
        UIApplication.sharedApplication.keyWindow?.let(::adopt)

        val ticker = flow {
            while (currentCoroutineContext().isActive) {
                emit(Unit)
                delay(TICK_MS)
            }
        }
        scope.launch {
            combine(repository.state, repository.settings, ticker) { _, _, _ -> }.collect { render() }
        }
    }

    fun openPanel() {
        if (panel != null) return
        val window = host?.get()
        if (window == null) {
            // No window yet: open as soon as the app shows one.
            isPanelRequested = true
            return
        }
        isPanelRequested = false
        panel = PanelOverlay(window, panelActions())
        render()
        chip?.setPanelOpen(true)
        panel?.open()
    }

    fun stop() {
        scope.cancel()
        observer?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        observer = null
        longPress.view?.removeGestureRecognizer(longPress)
        pressTarget.onAction = null
        closePanel()
        chip?.dispose()
        chip = null
    }

    private fun closePanel() {
        isPanelRequested = false
        panel?.dispose()
        panel = null
        chip?.setPanelOpen(false)
    }

    /** Our own windows sit above the normal level, as do system alerts and the keyboard. */
    private fun adopt(window: UIWindow) {
        if (window.windowLevel != UIWindowLevelNormal || window == host?.get()) return
        host = WeakReference(window)
        longPress.view?.removeGestureRecognizer(longPress)
        window.addGestureRecognizer(longPress)
        chip?.dispose()
        chip = ChipOverlay(position, window)
        chip?.setPanelOpen(panel != null)
        render()
        if (isPanelRequested) openPanel()
    }

    private fun onLongPress() {
        if (longPress.state == UIGestureRecognizerStateBegan) openPanel()
    }

    private fun render() = guarded {
        val state = repository.state.value
        val settings = repository.settings.value
        chip?.render(chipLines(state, settings), TvPalette.of(settings.isDarkTheme))
        panel?.render(state, settings, nowMs())
    }

    private fun panelActions() = PanelActions(
        settings = SettingsActions(
            onChange = { repository.updateSettings(it) },
            onStartEngine = { repository.startEngine() },
            onStopEngine = { repository.stopEngine() },
            onRestartEngine = { repository.restartEngine() }
        ),
        onClearIssues = { repository.clearIssues() },
        onClearEvents = { repository.clearEvents() },
        onClose = ::closePanel
    )
}
