package com.example.hackerz24.model

/**
 * Optional, user-supplied data attached to one captured value or one cookie.
 * It never changes the captured original: it is a local layer on top of it.
 */
data class Annotation(
    val note: String = "",
    val enabled: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val isEmpty: Boolean get() = note.isBlank() && enabled
}
