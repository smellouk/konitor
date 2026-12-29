package com.smellouk.konitor.opentelemetry

import com.smellouk.konitor.api.Info
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@Suppress("IllegalIdentifier")
class MetricValuesTest {
    private fun info(text: String) = object : Info {
        override fun toString() = text
    }

    private fun heap(max: String, allocated: String) =
        info("MemoryInfo(heapMemoryInfo=HeapMemoryInfo(maxMemoryInMb=$max, allocatedInMb=$allocated))")

    @Test
    fun `cpu ratio becomes a percentage`() {
        assertEquals(50f, cpuPercent(info("CpuInfo(totalUseRatio=0.5, appRatio=0.1)")))
        assertEquals(0f, cpuPercent(info("CpuInfo(totalUseRatio=0.0, appRatio=0.0)")))
    }

    @Test
    fun `tiny cpu ratio in scientific notation is not read as a large one`() {
        val percent = assertNotNull(cpuPercent(info("CpuInfo(totalUseRatio=1.2E-4, appRatio=0.0)")))
        assertEquals(0.012f, percent, absoluteTolerance = 0.0001f)
    }

    @Test
    fun `memory is allocated heap relative to maximum heap`() {
        assertEquals(25f, memoryPercent(heap(max = "512.0", allocated = "128.0")))
    }

    @Test
    fun `invalid and unsupported readings have no value`() {
        for (sentinel in listOf("-1.0", "-2.0")) {
            assertNull(cpuPercent(info("CpuInfo(totalUseRatio=$sentinel, appRatio=$sentinel)")))
            assertNull(memoryPercent(heap(max = sentinel, allocated = sentinel)))
        }
        assertNull(fpsValue(info("FpsInfo(fps=-1)")))
        assertNull(fpsValue(info("FpsInfo(fps=-2)")))
    }

    @Test
    fun `fps is forwarded as is`() {
        assertEquals(60f, fpsValue(info("FpsInfo(fps=60)")))
        assertEquals(0f, fpsValue(info("FpsInfo(fps=0)")))
    }
}
