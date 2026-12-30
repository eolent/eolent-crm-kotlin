package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID

/** The kinds of rule (PRD RL1). */
public object RuleKinds {
    /** Adds points to a lead or party (RL3). */
    public const val SCORE: String = "score"

    /** Picks an owner for a lead (RL4). */
    public const val ASSIGN: String = "assign"

    /** Moves a lead's status (RL5). */
    public const val STAGE: String = "stage"

    /** Sends one template after a delay (RL6). */
    public const val NURTURE: String = "nurture"

    /** Every kind. */
    public val all: List<String> = listOf(SCORE, ASSIGN, STAGE, NURTURE)
}

/** What a rule reacts to (PRD RL2). */
public object RuleTriggers {
    /** A lead was created. */
    public const val LEAD_CREATED: String = "leadCreated"

    /** A lead's status changed. */
    public const val STATUS_CHANGED: String = "statusChanged"

    /** A signal was recorded. */
    public const val SIGNAL: String = "signal"

    /** Every trigger. */
    public val all: List<String> = listOf(LEAD_CREATED, STATUS_CHANGED, SIGNAL)
}

/** A rule: data that a tenant administrator keeps, not code (PRD RL1). */
public class Rule(
    public val id: UUID,
    /** See [RuleKinds]; the kind never changes. */
    public val kind: String,
    public val createdAt: Instant,
) {
    /** The name, unique within the tenant. */
    public var name: String = ""

    /** The order rules are evaluated in. */
    public var sortOrder: Int = 0

    /** Whether the rule runs. */
    public var enabled: Boolean = true

    /** The condition, a JSON object (see the rule guide). */
    public var condition: String = "{}"

    /** The action, a JSON object whose shape depends on [kind]. */
    public var action: String = "{}"

    /** Why the module switched the rule off (PRD RL7), or null. */
    public var disabledReason: String? = null

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = createdAt
}

/**
 * Points a rule added to a lead or party, named by its rule and trigger so "why is this 60" has an answer (PRD RL3, P5).
 * Written once; only [expiryAppliedAt] is set later.
 */
public class ScoreEntry(
    public val id: UUID,
    /** `lead:<id>`, `person:<id>` or `company:<id>`. */
    public val targetKey: String,
    /** The rule that added the points. */
    public val ruleId: UUID,
    /** The points, positive or negative. */
    public val points: Int,
    /** The signal or event that fired it, such as `signal:<id>`. */
    public val triggerKey: String,
    /** When the entry was made. */
    public val createdAt: Instant,
) {
    /** The lead, or null for a party. */
    public var leadId: UUID? = null

    /** When the points stop counting, or null when they do not decay. */
    public var expiresAt: Instant? = null

    /** When the expiry of these points was taken out of the lead's score by the expiry job; null while it has not been. */
    public var expiryAppliedAt: Instant? = null
}

/** A rule fired once for a trigger and a target (PRD RL2): unique, so a repeat of the trigger does nothing more. */
public class RuleFiring(
    public val id: UUID,
    public val ruleId: UUID,
    public val triggerKey: String,
    /** The target, as on [ScoreEntry.targetKey]. */
    public val targetKey: String,
    public val firedAt: Instant,
)

/**
 * When a person was last assigned in a round-robin pool (PRD RL4, K1): one row per pool and person. The pool of a rule is
 * `crm:rule:<id>`, that of a module `<module>:<name>`.
 */
public class AssignmentTurn(
    public val id: UUID,
    public val poolKey: String,
    public val userId: UUID,
    /** When the user was assigned last; strictly increasing within a pool. */
    public var assignedAt: Instant,
)

/** The states of a nurture step (PRD RL6). */
public object NurtureStates {
    /** Waiting for its time. */
    public const val PENDING: String = "pending"

    /** The message was queued. */
    public const val SENT: String = "sent"

    /** Nothing was sent; [NurtureStep.reason] says why. */
    public const val SKIPPED: String = "skipped"
}

/** The reasons a nurture step sent nothing (PRD RL6). */
public object NurtureReasons {
    public const val SUPPRESSED: String = "suppressed"
    public const val NO_CONSENT: String = "noConsent"
    public const val NO_ADDRESS: String = "noAddress"
    public const val NO_TEMPLATE: String = "noTemplate"
    public const val RECIPIENT_CLOSED: String = "recipientClosed"
    public const val NO_UNSUBSCRIBE_LINK: String = "noUnsubscribeLink"
}

/**
 * One message a `nurture` rule will send, or sent, to one recipient (PRD RL6): there is at most one per rule and recipient,
 * so a repeat of the trigger sends nothing more.
 */
public class NurtureStep(
    public val id: UUID,
    public val ruleId: UUID,
    /** The recipient as `lead:<id>` or `person:<id>`; unique with the rule. */
    public val targetKey: String,
    public val createdAt: Instant,
) {
    /** The lead, for a lead recipient. */
    public var leadId: UUID? = null

    /** The person, for a person recipient. */
    public var personId: UUID? = null

    /** The trigger that set it up. */
    public var triggerKey: String = ""

    /** When the message is due. */
    public var dueAt: Instant = createdAt

    /** See [NurtureStates]. */
    public var state: String = NurtureStates.PENDING

    /** Why nothing was sent, one of [NurtureReasons]; null otherwise. */
    public var reason: String? = null

    /** The logged message or the note that records the reason. */
    public var activityId: UUID? = null

    /** When it was sent or skipped. */
    public var processedAt: Instant? = null
}
