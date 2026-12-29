package com.smellouk.konitor

import kotlin.concurrent.Volatile

/**
 * Mutable list whose iterators walk an immutable snapshot, so a listener may be added or
 * removed from any thread — or from inside a callback — while the list is being dispatched.
 *
 * Writes copy the backing list under [lock]. Reads never take the lock, so no user code
 * ever runs while it is held (NSLock is not reentrant on Apple platforms).
 */
internal class CopyOnWriteList<T> : AbstractMutableList<T>() {
    private val lock = EngineEventLock()

    @Volatile
    private var snapshot: List<T> = emptyList()

    override val size: Int
        get() = snapshot.size

    override fun get(index: Int): T = snapshot[index]

    override fun set(index: Int, element: T): T = mutate { it.set(index, element) }

    override fun add(element: T): Boolean = mutate { it.add(element) }

    override fun add(index: Int, element: T) = mutate { it.add(index, element) }

    override fun remove(element: T): Boolean = mutate { it.remove(element) }

    override fun removeAt(index: Int): T = mutate { it.removeAt(index) }

    override fun clear() = mutate { it.clear() }

    override fun iterator(): MutableIterator<T> = SnapshotIterator(snapshot.iterator())

    private fun <R> mutate(block: (MutableList<T>) -> R): R = lock.withLock {
        val copy = snapshot.toMutableList()
        block(copy).also { snapshot = copy }
    }

    private inner class SnapshotIterator(private val delegate: Iterator<T>) : MutableIterator<T> {
        private var hasLast = false
        private var last: T? = null

        override fun hasNext(): Boolean = delegate.hasNext()

        override fun next(): T = delegate.next().also {
            last = it
            hasLast = true
        }

        @Suppress("UNCHECKED_CAST")
        override fun remove() {
            check(hasLast) { "next() must be called before remove()" }
            hasLast = false
            this@CopyOnWriteList.remove(last as T)
        }
    }
}
