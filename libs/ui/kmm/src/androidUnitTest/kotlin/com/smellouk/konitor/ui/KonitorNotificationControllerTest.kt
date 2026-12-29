package com.smellouk.konitor.ui

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("IllegalIdentifier")
class KonitorNotificationControllerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val calls = mutableListOf<String>()

    private fun TestScope.newController(settings: MutableStateFlow<KonitorUiSettings>) =
        KonitorNotificationController(
            context = context,
            state = MutableStateFlow(KonitorUiState.EMPTY),
            settings = settings,
            dispatcher = UnconfinedTestDispatcher(testScheduler),
            startService = { calls.add("start") },
            stopService = { calls.add("stop") }
        )

    private fun settingsFlow(enabled: Boolean) =
        MutableStateFlow(KonitorUiSettings(notificationEnabled = enabled))

    @Test
    fun `does not start the service while the notification is disabled`() = runTest {
        val controller = newController(settingsFlow(enabled = false))

        controller.start()
        controller.onHostResumed()

        assertEquals(0, calls.count { it == "start" })
        controller.stop()
    }

    @Test
    fun `service follows the setting`() = runTest {
        val settings = settingsFlow(enabled = true)
        val controller = newController(settings)

        controller.start()
        settings.value = settings.value.copy(isDarkTheme = false)
        settings.value = settings.value.copy(notificationEnabled = false)
        settings.value = settings.value.copy(notificationEnabled = true)

        assertEquals(listOf("start", "stop", "start"), calls)
        controller.stop()
    }

    @Test
    fun `host resume retries the service when enabled`() = runTest {
        val controller = newController(settingsFlow(enabled = true))

        controller.start()
        controller.onHostResumed()

        assertEquals(listOf("start", "start"), calls)
        controller.stop()
    }

    @Test
    fun `closing the app removes the notification until a host activity resumes`() = runTest {
        val settings = settingsFlow(enabled = true)
        val controller = newController(settings)
        val posted = shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        controller.start()
        assertEquals(1, posted.size())

        KonitorServiceBridge.onAppClosed?.invoke()
        assertEquals(0, posted.size())
        assertEquals(listOf("start", "stop"), calls)

        controller.onHostResumed()
        assertEquals(1, posted.size())
        assertEquals(listOf("start", "stop", "start"), calls)
        controller.stop()
    }

    @Test
    fun `stop clears the bridge, stops the service and ignores later changes`() = runTest {
        val settings = settingsFlow(enabled = true)
        val controller = newController(settings)
        controller.start()
        assertNotNull(KonitorServiceBridge.state)
        assertNotNull(KonitorServiceBridge.settings)

        controller.stop()
        settings.value = settings.value.copy(notificationEnabled = false)
        settings.value = settings.value.copy(notificationEnabled = true)

        assertNull(KonitorServiceBridge.state)
        assertNull(KonitorServiceBridge.settings)
        assertNull(KonitorServiceBridge.onAppClosed)
        assertEquals(listOf("start", "stop"), calls)
    }
}
