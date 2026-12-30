package com.eolentislabs.eolent.crm.domain

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** The kinds of a pipeline stage (PRD O1). */
public object StageKinds {
    /** The deal is being worked. */
    public const val OPEN: String = "open"

    /** The deal was won. */
    public const val WON: String = "won"

    /** The deal was lost. */
    public const val LOST: String = "lost"

    /** Every kind. */
    public val all: List<String> = listOf(OPEN, WON, LOST)

    /** Whether the kind closes an opportunity. */
    public fun isClosed(kind: String): Boolean = kind == WON || kind == LOST
}

/** A sequence of stages that opportunities move through (PRD O1). Never deleted (O4): renamed or turned off. */
public class Pipeline(
    public val id: UUID,
    public val createdAt: Instant,
) {
    /** The name, unique within the tenant. */
    public var name: String = ""

    /** Whether new opportunities may be put into the pipeline. */
    public var active: Boolean = true

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = createdAt
}

/** One stage of a pipeline: a name, a kind and the probability a deal starts with (PRD O1). */
public class PipelineStage(
    public val id: UUID,
    public val pipelineId: UUID,
) {
    /** The name, unique within the pipeline. */
    public var name: String = ""

    /** See [StageKinds]. */
    public var kind: String = StageKinds.OPEN

    /** The default probability, 0 to 100: 100 for a won stage and 0 for a lost one. */
    public var probability: Int = 0

    /** The position in the pipeline, unique within it. */
    public var sortOrder: Int = 0

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = Instant.EPOCH
}

/** A deal with a company and/or a person, in a stage of a pipeline (PRD O2). Never deleted (O4). */
public class Opportunity(
    public val id: UUID,
    public val createdAt: Instant,
) {
    /** The name. */
    public var name: String = ""

    /** The lower-case name the list search looks in. Cleared by erasure. Not audited. */
    public var searchKey: String? = null

    /** The Parties company, or null. */
    public var companyId: UUID? = null

    /** The Parties person who is the main contact, or null. */
    public var personId: UUID? = null

    /** The pipeline. */
    public var pipelineId: UUID = UUID(0, 0)

    /** The stage, which belongs to the pipeline. */
    public var stageId: UUID = UUID(0, 0)

    /** The value, or null. It is never converted between currencies (PRD O6). */
    public var value: BigDecimal? = null

    /** The currency, ISO 4217; set whenever the value is. */
    public var currency: String? = null

    /** The expected close date. */
    public var expectedClose: LocalDate? = null

    /** The probability, 0 to 100: the stage's at first, changeable while the opportunity is open. */
    public var probability: Int = 0

    /** The active user who owns the opportunity, or null. */
    public var ownerId: UUID? = null

    /** The code of the source, from the lead-source list. */
    public var source: String = "other"

    /** The lost reason code, set while the stage is lost. */
    public var lostReason: String? = null

    /** When the opportunity was erased on a data-protection request (PRD D1), or null. */
    public var erasedAt: Instant? = null

    /** When the opportunity was won or lost; cleared by a reopening (PRD O3). */
    public var closedAt: Instant? = null

    /** Who created it. */
    public var createdBy: UUID? = null

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = createdAt
}

/** A further contact of an opportunity: a Parties person and the role they play there. */
public class OpportunityContact(
    public val id: UUID,
    public val opportunityId: UUID,
    public val personId: UUID,
) {
    /** The role, as text. */
    public var role: String? = null
}

/** A document of another module that the opportunity points at (PRD O5): the CRM keeps no quotes or prices. */
public class OpportunityDocument(
    public val id: UUID,
    public val opportunityId: UUID,
) {
    /** The module of the document. */
    public var module: String = ""

    /** The entity type. */
    public var entityType: String = ""

    /** The entity id, as text. */
    public var entityId: String = ""

    /** A title to show. */
    public var title: String = ""
}

/** One move of an opportunity between stages, kept with the value at that time (PRD O3, Q2 to Q4). */
public class OpportunityStageChange(
    public val id: UUID,
    public val opportunityId: UUID,
    /** The stage before, or null for the first row. */
    public val fromStageId: UUID?,
    /** The stage after. */
    public val toStageId: UUID,
    /** When it happened. */
    public val changedAt: Instant,
) {
    /** Who moved it. */
    public var changedBy: UUID? = null

    /** The lost reason code when the stage after is lost. */
    public var lostReason: String? = null

    /** The value at that time. */
    public var value: BigDecimal? = null

    /** The currency at that time. */
    public var currency: String? = null
}
