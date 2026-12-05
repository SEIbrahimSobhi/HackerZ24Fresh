package com.example.hackerz24.core

/** How an exported session file treats secrets. */
enum class ExportMode {
    /** Metadata only: no password, cookie values or national ID. */
    SAFE,

    /** Full session with secrets; requires an explicit warning. */
    FULL,

    /** Full session protected by a user password (AES-256-GCM). */
    ENCRYPTED,
}
