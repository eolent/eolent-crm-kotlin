package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID

/** The status names stored in the tables and shown by the API (PRD L2). */
public object LeadStatuses {
    /** Not yet worked. */
    public const val NEW: String = "new"

    /** Being worked. */
    public const val WORKING: String = "working"

    /** Kept warm, not worked now. */
    public const val NURTURE: String = "nurture"

    /** Qualified. */
    public const val QUALIFIED: String = "qualified"

    /** Not a fit; needs a reason. */
    public const val DISQUALIFIED: String = "disqualified"

    /** Final: made a person and a company in Parties (set only by conversion). */
    public const val CONVERTED: String = "converted"

    /** Final: merged into another lead (set only by merge). */
    public const val MERGED: String = "merged"

    /** The statuses a user sets directly. */
    public val settable: List<String> = listOf(NEW, WORKING, NURTURE, QUALIFIED, DISQUALIFIED)

    /** Whether the status is final: a final lead never changes (PRD L2). */
    public fun isFinal(status: String): Boolean = status == CONVERTED || status == MERGED

    /**
     * Whether a lead in this status counts as open for the one-open-lead-per-address rule (PRD L4): not converted, merged or
     * disqualified.
     */
    public fun isOpen(status: String): Boolean = status == NEW || status == WORKING || status == NURTURE || status == QUALIFIED

    /**
     * Whether a user may move a lead from one settable status to another (PRD L2): the first four move freely; a disqualified
     * lead goes back to `working` only; a status that is final never changes.
     */
    public fun canMove(
        from: String,
        to: String,
    ): Boolean {
        if (isFinal(from) || to !in settable) return false
        return if (from == DISQUALIFIED) to == WORKING || to == DISQUALIFIED else true
    }
}

/**
 * A person, and as text a company, that the team does not yet know well (PRD L1). Never deleted (PRD L7): disqualified,
 * converted, merged or erased in place.
 */
public class Lead(
    /** The identifier, a UUIDv7 from the kernel's id generator. */
    public val id: UUID,
    public val createdAt: Instant,
) {
    /** The name of the person. */
    public var name: String? = null

    /** The e-mail address as given, trimmed. */
    public var email: String? = null

    /** The normalised address (lower case): what the duplicate check compares. Not audited. */
    public var emailKey: String? = null

    /**
     * What the unique index on (tenant, marker) is over (PRD L4, X4): the normalised address while the lead is open and has
     * one, otherwise `~` and the lead's id without hyphens, which no other lead has. A unique index over a nullable column
     * would count the nulls as equal on some databases, and a filter needs provider-specific text, so the marker is never
     * null. Use [markerFor]; erasure clears the address and keeps the marker. Not audited.
     */
    public var openMarker: String = ""

    /** The lower-case text the list search looks in: name, address and company name. Cleared by erasure. Not audited. */
    public var searchKey: String? = null

    /** The phone number. */
    public var phone: String? = null

    /** The name of the company, as text. */
    public var company: String? = null

    /** An ISO 3166-1 alpha-2 country code. */
    public var country: String? = null

    /** The preferred language, a BCP 47 tag. */
    public var language: String? = null

    /** The code of the lead source, from the tenant's list. */
    public var source: String = "other"

    /** A free note. */
    public var note: String? = null

    /** The active user who owns the lead, or null (PRD L6). */
    public var ownerId: UUID? = null

    /** See [LeadStatuses]. */
    public var status: String = LeadStatuses.NEW

    /** The code of the disqualification reason, from the tenant's list; set while the status is `disqualified`. */
    public var disqualifyReason: String? = null

    /** Who created the lead: a user, or the service that captured it. */
    public var createdBy: UUID? = null

    /** The Parties person the lead became (PRD L5), stored as soon as the step is done so a repeated conversion finds it (X3). */
    public var convertedPersonId: UUID? = null

    /** The Parties company the lead became, or null (PRD L5). */
    public var convertedCompanyId: UUID? = null

    /** The Parties membership that links the converted person and company, or null (PRD L5). */
    public var convertedMembershipId: UUID? = null

    /** The opportunity made by the conversion, or null (PRD L5). */
    public var convertedOpportunityId: UUID? = null

    /** When the conversion finished; set with the status `converted`. */
    public var convertedAt: Instant? = null

    /** The lead this one was merged into (PRD I2); set with the status `merged`. */
    public var mergedIntoId: UUID? = null

    /** When the merge happened; set with the status `merged`. */
    public var mergedAt: Instant? = null

    /** When the lead was erased on a data-protection request (PRD D1), or null. */
    public var erasedAt: Instant? = null

    /** The sum of the live score entries, kept in step by the rules (PRD P5, RL3); 0 without any. Not audited. */
    public var score: Int = 0

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = createdAt

    public companion object {
        /** The marker of a lead with this status and address key. */
        public fun markerFor(
            id: UUID,
            status: String,
            emailKey: String?,
        ): String = if (emailKey != null && LeadStatuses.isOpen(status)) emailKey else "~" + id.toString().replace("-", "")
    }
}

/** One change of a lead's status, kept with its time and who made it (PRD L2, A5). The first row of a lead has no previous status. */
public class LeadStatusChange(
    public val id: UUID,
    public val leadId: UUID,
) {
    /** The status before, or null for the first row. */
    public var fromStatus: String? = null

    /** The status after. */
    public var toStatus: String = ""

    /** The disqualification reason code when the status after is `disqualified`. */
    public var reason: String? = null

    /** When it happened. */
    public var at: Instant = Instant.EPOCH

    /** Who made the change: a user or a service, or null for a change by the system or a rule. */
    public var by: UUID? = null

    /** The rule that made the change, or null (PRD RL5). */
    public var ruleId: UUID? = null

    /** The signal that fired that rule, or null. */
    public var signalId: UUID? = null
}
