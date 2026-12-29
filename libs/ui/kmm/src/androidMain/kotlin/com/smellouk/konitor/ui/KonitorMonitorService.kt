package com.smellouk.konitor.ui

import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat

/**
 * Foreground service whose only job is to give the Konitor notification foreground status,
 * so that setColorized(true) colors the entire notification background (including the
 * system header) on Android 12+, where colorization is restricted to foreground-service
 * and media notifications.
 *
 * The notification itself is posted and updated by [KonitorNotificationManager], which does
 * not depend on this service. Whenever foreground status is refused, or is taken away by
 * the dataSync time limit, the notification simply stays a plain ongoing one.
 *
 * The service is started with startService() and NOT startForegroundService(): the latter
 * obliges the app to reach startForeground() and crashes the host when it is refused or
 * when the service is stopped first. With startService() every refusal is a catchable
 * exception.
 *
 * Lifecycle is driven by [KonitorNotificationController].
 */
internal class KonitorMonitorService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val state = KonitorServiceBridge.state?.value
        val settings = KonitorServiceBridge.settings?.value
        if (state == null || settings == null || !settings.notificationEnabled) {
            // Detached or disabled between startService() and here.
            stopSelf(startId)
        } else {
            enterForeground(NotificationContentBuilder.build(state, settings))
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!hasRemainingTasks()) KonitorServiceBridge.onAppClosed?.invoke()
    }

    private fun hasRemainingTasks(): Boolean = try {
        val manager = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        manager?.appTasks.orEmpty().isNotEmpty()
    } catch (_: Exception) {
        false // D-06
    }

    // API 35+: dataSync services are limited to about 6 hours per day. Not stopping here
    // makes the system crash the app. Lower API levels never call this.
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopKeepingNotification()
    }

    private fun enterForeground(content: NotificationContent) {
        try {
            val manager = KonitorNotificationManager(this)
            manager.ensureChannel()
            ServiceCompat.startForeground(
                this,
                KonitorNotificationManager.NOTIFICATION_ID,
                manager.buildNotification(content),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } catch (_: Exception) {
            // D-06: background start not allowed (API 31+), missing permission or type
            // (API 34+), or time limit exhausted (API 35+). Stay a plain notification.
            stopKeepingNotification()
        }
    }

    private fun stopKeepingNotification() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        } catch (_: Exception) {
            // D-06: nothing to detach
        }
        stopSelf()
    }

    companion object {
        fun start(context: Context) {
            try {
                context.startService(Intent(context, KonitorMonitorService::class.java))
            } catch (_: Exception) {
                // D-06: IllegalStateException when the app is in the background (API 26+).
                // Retried from KonitorNotificationController.onHostResumed().
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, KonitorMonitorService::class.java))
            } catch (_: Exception) {
                // D-06
            }
        }
    }
}
