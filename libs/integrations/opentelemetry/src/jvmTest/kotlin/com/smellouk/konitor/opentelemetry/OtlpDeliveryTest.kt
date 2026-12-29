package com.smellouk.konitor.opentelemetry

import com.smellouk.konitor.api.Info
import com.smellouk.konitor.api.KonitorEvent
import com.smellouk.konitor.api.UserEventInfo
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Sends to a local HTTP server and checks what arrives, and where. */
@Suppress("IllegalIdentifier")
class OtlpDeliveryTest {
    private class Request(val path: String, body: ByteArray) {
        // ISO-8859-1 maps every byte to one char, so binary protobuf can be searched as text.
        val body: String = String(body, Charsets.ISO_8859_1)
    }

    private val requests = LinkedBlockingQueue<Request>()
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/") { exchange ->
            val raw = exchange.requestBody
            val isGzip = exchange.requestHeaders.getFirst("Content-Encoding") == "gzip"
            val bytes = (if (isGzip) GZIPInputStream(raw) else raw).readBytes()
            requests.add(Request(exchange.requestURI.path, bytes))
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }
        start()
    }
    private val module = OpenTelemetryModule("http://127.0.0.1:${server.address.port}/v1/metrics") {
        forwardCpu = true
        forwardMemory = true
        forwardFps = true
    }

    @AfterTest
    fun tearDown() {
        module.clean()
        server.stop(0)
    }

    private fun send(moduleName: String, info: Info) =
        module.onEvent(KonitorEvent(moduleName, System.currentTimeMillis(), "jvm", info))

    private fun info(text: String) = object : Info {
        override fun toString() = text
    }

    private fun bytesOf(value: Double): String = String(
        ByteBuffer.allocate(Double.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN).putDouble(value).array(),
        Charsets.ISO_8859_1
    )

    @Test
    fun `duration event arrives on the traces path`() {
        send("event", UserEventInfo("load_feed", durationMs = 20L))

        val request = assertNotNull(requests.poll(10, TimeUnit.SECONDS))
        assertEquals("/v1/traces", request.path)
        assertTrue("load_feed" in request.body)
    }

    @Test
    fun `cpu arrives on the metrics path in percent`() {
        send("cpu", info("CpuInfo(totalUseRatio=0.5, appRatio=0.1)"))
        module.clean() // flushes the gauges

        val request = assertNotNull(requests.poll(10, TimeUnit.SECONDS))
        assertEquals("/v1/metrics", request.path)
        assertTrue("konitor.cpu.usage" in request.body)
        assertTrue(bytesOf(50.0) in request.body)
    }

    @Test
    fun `invalid readings are not sent`() {
        send("cpu", info("CpuInfo(totalUseRatio=-1.0, appRatio=-1.0)"))
        send("memory", info("HeapMemoryInfo(maxMemoryInMb=-1.0, allocatedInMb=-1.0)"))
        send("fps", info("FpsInfo(fps=60)"))
        module.clean()

        val request = assertNotNull(requests.poll(10, TimeUnit.SECONDS))
        assertTrue("konitor.fps.value" in request.body)
        assertTrue("usage" !in request.body)
    }
}
