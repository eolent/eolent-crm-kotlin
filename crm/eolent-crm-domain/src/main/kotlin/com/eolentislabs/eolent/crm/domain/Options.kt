package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID

/** The five lists a tenant keeps (PRD OL1); each value has a code and is deactivated, not deleted, when in use. */
public object OptionKinds {
    /** Where a person or company stands with us. */
    public const val LIFECYCLE_STAGE: String = "lifecycle-stage"

    /** Where a lead comes from. */
    public const val LEAD_SOURCE: String = "lead-source"

    /** Why a lead was disqualified. */
    public const val DISQUALIFY_REASON: String = "disqualify-reason"

    /** Why an opportunity was lost. */
    public const val LOST_REASON: String = "lost-reason"

    /** The kinds of fact the customer's own product records. */
    public const val SIGNAL_KIND: String = "signal-kind"

    /** Every kind. */
    public val all: List<String> = listOf(LIFECYCLE_STAGE, LEAD_SOURCE, DISQUALIFY_REASON, LOST_REASON, SIGNAL_KIND)

    /** The values a tenant starts with (PRD OL1, S4): the module installs them the first time the list is read, so it works at once. */
    public fun defaults(kind: String): List<String> =
        when (kind) {
            LIFECYCLE_STAGE -> listOf("lead", "active", "qualified", "customer", "former-customer")
            LEAD_SOURCE -> listOf("web", "import", "referral", "event", "product", "other")
            DISQUALIFY_REASON -> listOf("not-a-fit", "no-budget", "no-response", "duplicate", "other")
            LOST_REASON -> listOf("price", "competitor", "no-decision", "no-budget", "other")
            SIGNAL_KIND -> listOf("signed-up", "first-deploy", "plan-changed", "production-requested", "left", "inactive")
            else -> emptyList()
        }
}

/** One value of an option list (PRD OL1). The names are kept per culture as a JSON object. */
public class OptionValue(
    public val id: UUID,
    public val createdAt: Instant,
) {
    /** See [OptionKinds]. */
    public var kind: String = ""

    /** The code, lower case with hyphens; unique within the tenant and the kind. */
    public var code: String = ""

    /** The display names by culture, a JSON object such as `{"en":"Referral"}`. */
    public var names: String = "{}"

    /** The position in the list. */
    public var position: Int = 0

    /** Whether the value can be chosen; an inactive value stays on the records that have it. */
    public var active: Boolean = true

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = createdAt
}
