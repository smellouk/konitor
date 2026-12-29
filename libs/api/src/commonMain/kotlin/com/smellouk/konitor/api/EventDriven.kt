package com.smellouk.konitor.api

/**
 * Marks a [Performance] that only emits when something happens (e.g. a crash or a slow span)
 * instead of on every interval. Silence is healthy for such a module, so `Engine.validate()`
 * does not report it for having delivered no samples.
 */
interface EventDriven
