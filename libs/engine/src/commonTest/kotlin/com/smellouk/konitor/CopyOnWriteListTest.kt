package com.smellouk.konitor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@Suppress("IllegalIdentifier")
class CopyOnWriteListTest {
    private val classToTest = CopyOnWriteList<String>()

    @Test
    fun `iteration should walk the elements present when it started`() {
        classToTest.addAll(listOf("a", "b"))
        val visited = mutableListOf<String>()

        classToTest.forEach { element ->
            visited.add(element)
            classToTest.remove("b")
            classToTest.add("c")
        }

        assertEquals(listOf("a", "b"), visited)
        assertEquals(listOf("a", "c", "c"), classToTest.toList())
    }

    @Test
    fun `remove should report whether the element was present`() {
        classToTest.add("a")

        assertTrue(classToTest.remove("a"))
        assertFalse(classToTest.remove("a"))
    }

    @Test
    fun `iterator remove should drop the last returned element`() {
        classToTest.addAll(listOf("a", "b", "c"))

        classToTest.removeAll { it == "b" }

        assertEquals(listOf("a", "c"), classToTest.toList())
    }

    @Test
    fun `iterator remove should fail before next is called`() {
        classToTest.add("a")

        assertFailsWith<IllegalStateException> { classToTest.iterator().remove() }
    }

    @Test
    fun `clear should empty the list`() {
        classToTest.addAll(listOf("a", "b"))

        classToTest.clear()

        assertTrue(classToTest.isEmpty())
    }
}
