package com.personalos.core.common

import java.util.UUID

/**
 * Generates UUID v4 identifiers formatted as lowercase strings for local record primary keys.
 */
object IdGenerator {
    fun newId(): String = UUID.randomUUID().toString()
}
