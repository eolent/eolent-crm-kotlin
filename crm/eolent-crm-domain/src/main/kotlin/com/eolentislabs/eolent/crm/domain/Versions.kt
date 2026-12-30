package com.eolentislabs.eolent.crm.domain

import java.util.UUID

/** The versions of the records that carry a concurrency token (`version`, shown by the API as the ETag). */
public object Versions {
    /** A new version: 32 lower-case hexadecimal digits, different with every call. */
    public fun next(): String = UUID.randomUUID().toString().replace("-", "")
}
