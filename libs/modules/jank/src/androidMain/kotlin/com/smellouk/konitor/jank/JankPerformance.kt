package com.smellouk.konitor.jank

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import com.smellouk.konitor.api.Cleanable
import com.smellouk.konitor.api.InfoListener
import com.smellouk.konitor.api.IWatcher
import com.smellouk.konitor.api.Logger
import com.smellouk.konitor.api.Performance
import com.smellouk.konitor.jank.repository.JankFrameTracker
import java.lang.ref.WeakReference

internal class JankPerformance(
    watcher: IWatcher<JankInfo>,
    logger: Logger,
    private val application: Application,
    private val frameTracker: JankFrameTracker,
    private val initialActivity: Activity? = null
) : Performance<JankConfig, IWatcher<JankInfo>, JankInfo>(watcher, logger), Cleanable {

    private val mainHandler = Handler(Looper.getMainLooper())

    // Main thread only. Weak so a finished activity's window is not retained.
    private var trackedWindow: WeakReference<Window>? = null

    private val frameListener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
        frameTracker.onFrame(metrics)
    }

    private val lifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) = registerWindow(activity.window)
        override fun onActivityPaused(activity: Activity) = unregisterWindow(activity.window)
        override fun onActivityCreated(activity: Activity, b: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, b: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    override fun initialize(config: JankConfig, listeners: List<InfoListener<JankInfo>>): Boolean {
        if (!super.initialize(config, listeners)) return false
        application.unregisterActivityLifecycleCallbacks(lifecycleCallbacks)
        application.registerActivityLifecycleCallbacks(lifecycleCallbacks)
        initialActivity?.let { mainHandler.post { registerWindow(it.window) } }
        return true
    }

    private fun registerWindow(window: Window) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // initialActivity may also report onActivityResumed; adding the listener twice
            // to one window would count every frame twice.
            if (trackedWindow?.get() === window) return
            trackedWindow?.get()?.let { unregisterWindow(it) }
            window.addOnFrameMetricsAvailableListener(frameListener, mainHandler)
            trackedWindow = WeakReference(window)
        }
    }

    private fun unregisterWindow(window: Window) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try { window.removeOnFrameMetricsAvailableListener(frameListener) } catch (_: Exception) {}
            if (trackedWindow?.get() === window) trackedWindow = null
        }
    }

    override fun clean() {
        application.unregisterActivityLifecycleCallbacks(lifecycleCallbacks)
        mainHandler.removeCallbacksAndMessages(null)
        trackedWindow?.get()?.let { unregisterWindow(it) }
    }
}
