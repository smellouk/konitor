package com.smellouk.konitor.ui

import android.app.Notification
import android.app.Service
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowService
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@Suppress("IllegalIdentifier", "MagicNumber")
class KonitorMonitorServiceTest {

    private val service = Robolectric.buildService(KonitorMonitorService::class.java).create().get()

    private fun attachBridge(notificationEnabled: Boolean) {
        KonitorServiceBridge.state = MutableStateFlow(KonitorUiState.EMPTY)
        KonitorServiceBridge.settings =
            MutableStateFlow(KonitorUiSettings(notificationEnabled = notificationEnabled))
    }

    @After
    fun tearDown() {
        KonitorServiceBridge.state = null
        KonitorServiceBridge.settings = null
    }

    @Test
    fun `enters foreground when attached and enabled`() {
        attachBridge(notificationEnabled = true)

        service.onStartCommand(null, 0, 1)

        assertEquals(
            KonitorNotificationManager.NOTIFICATION_ID,
            shadowOf(service).lastForegroundNotificationId
        )
        assertFalse(shadowOf(service).isStoppedBySelf)
    }

    @Test
    fun `stops itself when detached`() {
        service.onStartCommand(null, 0, 1)

        assertNull(shadowOf(service).lastForegroundNotification)
        assertTrue(shadowOf(service).isStoppedBySelf)
    }

    @Test
    fun `stops itself when the notification is disabled`() {
        attachBridge(notificationEnabled = false)

        service.onStartCommand(null, 0, 1)

        assertNull(shadowOf(service).lastForegroundNotification)
        assertTrue(shadowOf(service).isStoppedBySelf)
    }

    @Test
    @Config(shadows = [RefusingShadowService::class])
    fun `stops itself instead of throwing when foreground status is refused`() {
        attachBridge(notificationEnabled = true)

        service.onStartCommand(null, 0, 1)

        assertTrue(shadowOf(service).isStoppedBySelf)
    }

    @Test
    fun `stops itself on timeout`() {
        attachBridge(notificationEnabled = true)
        service.onStartCommand(null, 0, 1)

        service.onTimeout(1, 0)

        assertTrue(shadowOf(service).isStoppedBySelf)
    }
}

/** Refuses foreground status the way API 31+ does for an app in the background. */
@Implements(Service::class)
class RefusingShadowService : ShadowService() {
    @Implementation
    override fun startForeground(id: Int, notification: Notification?) = refuse()

    @Implementation
    override fun startForeground(id: Int, notification: Notification?, foregroundServiceType: Int) = refuse()

    private fun refuse(): Unit = throw IllegalStateException("not allowed")
}
