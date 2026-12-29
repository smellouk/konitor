package com.smellouk.konitor.opentelemetry

import kotlin.test.Test
import kotlin.test.assertEquals

@Suppress("IllegalIdentifier")
class TracesEndpointTest {
    @Test
    fun `standard metrics path becomes the traces path`() {
        assertEquals("https://a.example/v1/traces", tracesEndpoint("https://a.example/v1/metrics"))
        assertEquals("https://a.example/otlp/v1/traces/", tracesEndpoint("https://a.example/otlp/v1/metrics/"))
        assertEquals("https://a.example/v1/traces?key=1", tracesEndpoint("https://a.example/v1/metrics?key=1"))
    }

    @Test
    fun `any other url is kept`() {
        for (url in listOf("https://a.example/v1/traces", "https://a.example/ingest", "https://a.example/v1/metrics/eu")) {
            assertEquals(url, tracesEndpoint(url))
        }
    }
}
