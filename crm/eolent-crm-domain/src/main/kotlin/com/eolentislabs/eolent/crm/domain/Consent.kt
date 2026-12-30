package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID

/** The lawful bases a consent record can name (PRD C1). */
public object ConsentBases {
    /** The person consented. */
    public const val CONSENT: String = "consent"

    /** A legitimate interest applies. */
    public const val LEGITIMATE_INTEREST: String = "legitimateInterest"

    /** A contract applies. */
    public const val CONTRACT: String = "contract"

    /** Every basis. */
    public val all: List<String> = listOf(CONSENT, LEGITIMATE_INTEREST, CONTRACT)
}

/** The reasons an address is suppressed (PRD C2). */
public object SuppressionReasons {
    /** The person unsubscribed. */
    public const val UNSUBSCRIBED: String = "unsubscribed"

    /** The address bounced. */
    public const val BOUNCED: String = "bounced"

    /** The person complained. */
    public const val COMPLAINED: String = "complained"

    /** Someone added it by hand. */
    public const val MANUAL: String = "manual"

    /** Every reason. */
    public val all: List<String> = listOf(UNSUBSCRIBED, BOUNCED, COMPLAINED, MANUAL)
}

/**
 * Whether, for one address and one purpose, the person consented or another lawful basis applies (PRD C1). Kept per
 * address, so nothing moves when a lead is converted. A withdrawal sets [withdrawnAt]; a new consent is a new row.
 */
public class ConsentRecord(
    public val id: UUID,
) {
    /** The normalised address. Not audited. */
    public var addressKey: String = ""

    /** The purpose, such as `newsletter`, `product-updates` or `sales`. */
    public var purpose: String = ""

    /** See [ConsentBases]. */
    public var basis: String = ConsentBases.CONSENT

    /** When it was given. */
    public var givenAt: Instant = Instant.EPOCH

    /** Where it came from, such as a form or a page. */
    public var source: String? = null

    /** When it was withdrawn, or null while it is in force. */
    public var withdrawnAt: Instant? = null
}

/** An address that must not receive messages that are not one-to-one (PRD C2). Personal data: removed by erasure. */
public class Suppression(
    public val id: UUID,
) {
    /** The normalised address; unique within the tenant. Not audited. */
    public var addressKey: String = ""

    /** See [SuppressionReasons]. */
    public var reason: String = SuppressionReasons.MANUAL

    /** When it was added. */
    public var addedAt: Instant = Instant.EPOCH

    /** The user who added it, or null when the address did it itself. */
    public var addedBy: UUID? = null
}
