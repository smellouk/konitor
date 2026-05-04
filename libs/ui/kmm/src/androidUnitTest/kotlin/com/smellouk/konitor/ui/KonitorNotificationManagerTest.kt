package com.smellouk.konitor.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Phase 27 (D-09) — KonitorNotificationManager start/cancel/clear lifecycle tests.
 *
 * Replaces the formerly-separate `AndroidNotificationManagerTest.kt` Wave 0 stub. Lives in
 * `androidUnitTest` (not `commonTest`) because the manager class is `androidMain`-only and
 * uses Android Context + NotificationManagerCompat. Runs on JVM via Robolectric — no device.
 */
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("IllegalIdentifier", "MagicNumber")
class KonitorNotificationManagerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun newStateFlow(): MutableStateFlow<KonitorUiState> =
        MutableStateFlow(KonitorUiState.EMPTY)

    private fun newSettingsFlow(notificationEnabled: Boolean = true): MutableStateFlow<KonitorUiSettings> =
        MutableStateFlow(KonitorUiSettings(notificationEnabled = notificationEnabled))

    @Test
    fun `start sets updateJob non-null and active`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val manager = KonitorNotificationManager(context, dispatcher = dispatcher)

        manager.start(newStateFlow(), newSettingsFlow())

        val job = manager.updateJob
        assertNotNull(job, "updateJob should be non-null after start()")
        assertTrue(job.isActive, "updateJob should be active after start()")

        // Tear down to avoid leaking the scope between tests.
        manager.clear()
    }

    @Test
    fun `cancel nullifies updateJob`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val manager = KonitorNotificationManager(context, dispatcher = dispatcher)

        manager.start(newStateFlow(), newSettingsFlow())
        assertNotNull(manager.updateJob, "precondition: updateJob non-null after start")

        manager.cancel()

        assertNull(manager.updateJob, "updateJob should be null after cancel()")

        manager.clear()
    }

    @Test
    fun `clear cancels job and scope`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val manager = KonitorNotificationManager(context, dispatcher = dispatcher)

        manager.start(newStateFlow(), newSettingsFlow())
        assertNotNull(manager.updateJob)

        manager.clear()

        assertNull(manager.updateJob, "updateJob should be null after clear()")

        // After clear(), starting again should be a no-op (scope is cancelled).
        // We expect updateJob to either remain null or be a job that completes immediately.
        manager.start(newStateFlow(), newSettingsFlow())
        val postClearJob = manager.updateJob
        // If job was launched on the cancelled scope, it will not be active.
        if (postClearJob != null) {
            assertTrue(!postClearJob.isActive, "job launched on cancelled scope must not be active")
        }
    }

    @Test
    fun `start twice replaces updateJob without leaking the prior observer`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val manager = KonitorNotificationManager(context, dispatcher = dispatcher)

        manager.start(newStateFlow(), newSettingsFlow())
        val firstJob = manager.updateJob
        assertNotNull(firstJob)

        manager.start(newStateFlow(), newSettingsFlow())
        val secondJob = manager.updateJob

        assertNotNull(secondJob, "second start must produce a new updateJob")
        assertTrue(firstJob !== secondJob, "second start must replace the first updateJob instance")
        assertTrue(!firstJob.isActive, "first updateJob must be cancelled after second start()")

        manager.clear()
    }

    @Test
    fun `disabling notification mid-session keeps observation alive (D-12)`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val manager = KonitorNotificationManager(context, dispatcher = dispatcher)

        val settings = newSettingsFlow(notificationEnabled = true)
        manager.start(newStateFlow(), settings)
        val initialJob = manager.updateJob
        assertNotNull(initialJob)
        assertTrue(initialJob.isActive)

        // Flip the flag — observation must continue (D-12: disable cancels OS notification but
        // keeps the collect loop alive so re-enable can resume).
        settings.value = settings.value.copy(notificationEnabled = false)
        advanceTimeBy(2_500L) // past sample(2_000L)

        assertTrue(initialJob.isActive, "updateJob must stay active after disable mid-session (D-12)")

        manager.clear()
    }
}
