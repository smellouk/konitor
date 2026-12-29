package android.os

/**
 * Replaces the android.jar stub, whose clock always returns 0 in local unit tests.
 * Without it, tests that wait for the engine clock to advance never finish.
 */
object SystemClock {
    @JvmStatic
    fun elapsedRealtimeNanos(): Long = System.nanoTime()
}
