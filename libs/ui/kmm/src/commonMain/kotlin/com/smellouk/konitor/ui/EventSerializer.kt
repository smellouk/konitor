package com.smellouk.konitor.ui

private const val SEP = '' // Unit separator — field delimiter within a record
private const val FIELD_COUNT = 3
private const val FIRST_PRINTABLE_CODE = 0x20
private const val HEX_RADIX = 16
private const val ESCAPE_LENGTH = 3 // '%' plus two hex digits

internal fun EventEntry.serialize(): String = buildString {
    append(name.pctEncode()).append(SEP)
    append(durationMs ?: "").append(SEP)
    append(receivedAtMs)
}

internal fun String.deserializeEventEntry(): EventEntry? = runCatching {
    val p = split(SEP)
    if (p.size < FIELD_COUNT) return null
    EventEntry(
        name = p[0].pctDecode(),
        durationMs = p[1].toLongOrNull(),
        receivedAtMs = p[2].toLong()
    )
}.getOrNull()

private fun String.pctEncode(): String = buildString {
    for (c in this@pctEncode) {
        val code = c.code
        if (code < FIRST_PRINTABLE_CODE || c == '%') {
            append('%').append(code.toString(HEX_RADIX).padStart(2, '0').uppercase())
        } else {
            append(c)
        }
    }
}

private fun String.pctDecode(): String {
    if ('%' !in this) return this
    val sb = StringBuilder(length)
    var i = 0
    while (i < length) {
        if (this[i] == '%' && i + 2 < length) {
            val code = substring(i + 1, i + ESCAPE_LENGTH).toIntOrNull(HEX_RADIX)
            if (code != null) {
                sb.append(code.toChar())
                i += ESCAPE_LENGTH
                continue
            }
        }
        sb.append(this[i++])
    }
    return sb.toString()
}
