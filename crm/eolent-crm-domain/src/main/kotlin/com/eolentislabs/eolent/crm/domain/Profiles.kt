package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID

/**
 * The CRM's facts about one Parties person or company (PRD P1): owner and lifecycle stage. Tags and score are kept apart and
 * read with it. It is created the first time something is set.
 */
public class CrmProfile(
    /** The identifier, a UUIDv7 from the kernel's id generator. */
    public val id: UUID,
    /** `person` or `company`. */
    public val partyKind: String,
    /** A Parties id (no foreign key). */
    public val partyId: UUID,
    public val createdAt: Instant,
) {
    /** The owner, an active user (PRD P2). */
    public var ownerId: UUID? = null

    /** A code from the tenant's list of lifecycle stages (PRD P3). */
    public var lifecycleStage: String? = null

    /** When the party's erasure cleared the profile. */
    public var erasedAt: Instant? = null

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = createdAt
}

/** One change of a profile's lifecycle stage, kept for ever (PRD P3). */
public class StageChange(
    public val id: UUID,
    public val profileId: UUID,
) {
    /** The stage it left, null for the first. */
    public var fromStage: String? = null

    /** The stage it entered. */
    public var toStage: String = ""

    /** When it moved. */
    public var changedAt: Instant = Instant.EPOCH

    /** The user; null when a rule did it. */
    public var changedBy: UUID? = null

    /** The rule that did it. */
    public var ruleId: UUID? = null

    /** The signal that fired the rule. */
    public var signalId: UUID? = null
}

/** A tag on a lead, an opportunity, a person or a company (PRD P4). Created by use; matched without regard to case and accents. */
public class Tag(
    public val id: UUID,
    /** `lead`, `opportunity`, `person` or `company`. */
    public val recordKind: String,
    /** The record. */
    public val recordId: UUID,
) {
    /** As typed. */
    public var label: String = ""

    /** Lower case, without accents: what tags are compared by. */
    public var labelKey: String = ""
}
