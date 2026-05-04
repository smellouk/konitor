package com.smellouk.konitor.ui

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat

/**
 * Foreground service that gives KonitorNotificationManager foreground status so that
 * setColorized(true) colors the entire notification background (including the system
 * header) on all API levels, including Android 12+ where colorization is restricted
 * to foreground-service and media notifications.
 *
 * Lifecycle: started by AndroidOverlayManager.show() via KonitorMonitorService.start(),
 * stopped by hide() via KonitorMonitorService.stop(). The service owns the
 * KonitorNotificationManager — creation and teardown both happen here.
 *
 * Bridge: KonitorServiceBridge holds the StateFlow references so they can be passed
 * into the manager without going through Intents.
 */
internal class KonitorMonitorService : Service() {

    private var notificationManager: KonitorNotificationManager? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (notificationManager != null) return START_NOT_STICKY

        val state = KonitorServiceBridge.state ?: run { stopSelf(); return START_NOT_STICKY }
        val settings = KonitorServiceBridge.settings ?: run { stopSelf(); return START_NOT_STICKY }

        val mgr = KonitorNotificationManager(
            context = this,
            attachForeground = { notification -> startServiceForeground(notification) },
            detachForeground = { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        )
        mgr.ensureChannel()
        mgr.start(state, settings)
        notificationManager = mgr
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        notificationManager?.clear()
        notificationManager = null
        super.onDestroy()
    }

    private fun startServiceForeground(notification: Notification) {
        ServiceCompat.startForeground(
            this,
            KonitorNotificationManager.NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }

    companion object {
        fun start(context: Context) {
            androidx.core.content.ContextCompat.startForegroundService(
                context,
                Intent(context, KonitorMonitorService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, KonitorMonitorService::class.java))
        }
    }
}
