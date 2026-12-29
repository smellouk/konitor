package com.smellouk.konitor.opentelemetry

private val metricsPath = Regex("/v1/metrics(?=/?(?:\\?|$))")

/**
 * OTLP/HTTP receives metrics and traces on different paths, `/v1/metrics` and `/v1/traces`.
 * Returns the traces URL that belongs to [endpointUrl], or [endpointUrl] itself when it does
 * not use the standard metrics path.
 */
internal fun tracesEndpoint(endpointUrl: String): String =
    metricsPath.replace(endpointUrl, "/v1/traces")
