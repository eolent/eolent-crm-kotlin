package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID

/**
 * A fact the customer's own product (or another module) recorded about a lead, a person or a company (PRD S1, S2). Written
 * once and never changed. Erasure (D1, D2) clears [data] and removes the signals of an erased lead or party.
 */
public class Signal(
    /** The identifier, a UUIDv7 from the kernel's id generator. */
    public val id: UUID,
    /** A code from the tenant's list of signal kinds (S4). */
    public val kind: String,
    /** When the fact happened. */
    public val occurredAt: Instant,
    /** The caller's own id of the fact: unique per kind, so a repeat is the same signal (S1). */
    public val externalId: String,
    /** When the signal was stored. */
    public val recordedAt: Instant,
) {
    /** The lead it is about; exactly one of the three subjects is set. */
    public var leadId: UUID? = null

    /** The Parties person it is about. */
    public var personId: UUID? = null

    /** The Parties company it is about. */
    public var companyId: UUID? = null

    /** A small JSON object (at most 4 KiB) with what the caller sends; the module never copies it into events (S2). Not audited. */
    public var data: String? = null

    /** The user or service that recorded it. */
    public var recordedBy: UUID? = null
}
