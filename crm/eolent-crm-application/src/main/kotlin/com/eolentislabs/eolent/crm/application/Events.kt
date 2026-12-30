package com.eolentislabs.eolent.crm.application

import com.eolentislabs.eolent.crm.domain.RecordKinds
import java.util.UUID

/** The names of the events of the module (PRD section 7). Their data carries ids and counts, never an address, a name or a body. */
public object CrmEvents {
    /** A lead was created. */
    public const val LEAD_CREATED: String = "crm.lead.created"

    /** A lead was changed. */
    public const val LEAD_UPDATED: String = "crm.lead.updated"

    /** A lead got an owner from a rule or a module (ids only). */
    public const val LEAD_ASSIGNED: String = "crm.lead.assigned"

    /** A lead changed status. */
    public const val LEAD_STATUS_CHANGED: String = "crm.lead.status-changed"

    /** A lead was converted to a person, and maybe a company and an opportunity (ids only). */
    public const val LEAD_CONVERTED: String = "crm.lead.converted"

    /** A lead was merged into another (ids only, PRD I2). */
    public const val LEAD_MERGED: String = "crm.lead.merged"

    /** A lead was erased on a data-protection request (PRD D1). */
    public const val LEAD_ERASED: String = "crm.lead.erased"

    /** An opportunity was erased on a data-protection request (PRD D1). */
    public const val OPPORTUNITY_ERASED: String = "crm.opportunity.erased"

    /** What the module kept about an erased Parties person or company was erased (PRD D2). */
    public const val PARTY_ERASED: String = "crm.party.erased"

    /** A signal was recorded (ids and the kind only, never its data). */
    public const val SIGNAL_RECORDED: String = "crm.signal.recorded"

    /** An opportunity was created. */
    public const val OPPORTUNITY_CREATED: String = "crm.opportunity.created"

    /** An opportunity was changed. */
    public const val OPPORTUNITY_UPDATED: String = "crm.opportunity.updated"

    /** An opportunity moved to another stage. */
    public const val OPPORTUNITY_STAGE_CHANGED: String = "crm.opportunity.stage-changed"

    /** An e-mail was received and logged or put on the review list (ids and counts only). */
    public const val EMAIL_RECEIVED: String = "crm.email.received"

    /** A mailbox failed repeatedly and was marked failed (the mailbox id only, never a credential). */
    public const val MAILBOX_FAILED: String = "crm.mailbox.failed"

    /** An e-mail was sent from the CRM (ids only). */
    public const val EMAIL_SENT: String = "crm.email.sent"

    /** An activity was created. */
    public const val ACTIVITY_CREATED: String = "crm.activity.created"

    /** An activity was changed, linked again, done or opened again. */
    public const val ACTIVITY_UPDATED: String = "crm.activity.updated"

    /** An activity was deleted. */
    public const val ACTIVITY_DELETED: String = "crm.activity.deleted"
}

/** The events of profiles and tags (PRD section 7): ids only. */
public object CrmProfileEvents {
    /** A party's owner changed. */
    public const val OWNER_CHANGED: String = "crm.profile.owner-changed"

    /** A party's lifecycle stage changed; the data names the rule and the signal when they caused it. */
    public const val STAGE_CHANGED: String = "crm.profile.stage-changed"
}

/** The data of the events of a lead: ids only, never an address, a name or a note (PRD AU2). */
public data class LeadEventData(
    val leadId: UUID,
)

/** The data of `crm.lead.status-changed`. */
public data class LeadStatusEventData(
    val leadId: UUID,
    val from: String,
    val to: String,
)

/** The data of `crm.lead.converted`. */
public data class LeadConvertedEventData(
    val leadId: UUID,
    val personId: UUID,
    val companyId: UUID?,
    val opportunityId: UUID?,
)

/** The data of `crm.lead.merged`. */
public data class LeadMergedEventData(
    val survivorId: UUID,
    val mergedId: UUID,
)

/** The data of the events of an opportunity: ids only (PRD AU2). */
public data class OpportunityEventData(
    val opportunityId: UUID,
)

/** The data of `crm.opportunity.stage-changed`. */
public data class OpportunityStageEventData(
    val opportunityId: UUID,
    val fromStageId: UUID?,
    val toStageId: UUID,
)

/** The data of the events of an activity: ids only (PRD AU2). */
public data class ActivityEventData(
    val activityId: UUID,
)

/** The data of `crm.signal.recorded`: ids and the kind only, never the signal's data (PRD S2). */
public data class SignalEventData(
    val signalId: UUID,
    val kind: String,
    val leadId: UUID?,
    val personId: UUID?,
    val companyId: UUID?,
)

/** The data of `crm.lead.erased`, `crm.opportunity.erased` and `crm.party.erased`: the identifier only. */
public data class ErasedEventData(
    val id: UUID,
)

/** The data of `crm.email.sent`: ids only, never an address, subject or body (PRD E5). */
public data class EmailSentEventData(
    val messageId: UUID,
    val recipients: Int,
)

/** The data of `crm.email.received`: the logged message and how many addresses matched a record. */
public data class EmailReceivedEventData(
    val messageId: UUID,
    val matched: Int,
)

/** The data of `crm.mailbox.failed`: the mailbox id only, never an address, a name or a credential (PRD E4). */
public data class MailboxFailedEventData(
    val mailboxId: UUID,
)

/** The data of the profile events: ids only, never a name, an address or a stage the caller could not read. */
public data class ProfileEventData(
    val profileId: UUID,
    val partyKind: String,
    val partyId: UUID,
    val ruleId: UUID? = null,
    val signalId: UUID? = null,
)

/**
 * What fires the rules (PRD RL2): [kind] is a `RuleTriggers` value; [triggerKey] the unique name of this trigger, such as
 * `signal:<id>`; [leadId] the lead (null for a signal about a party); [partyKind] and [partyId] the party; [signalKind] and
 * [signalId] the signal; [toStatus] the status a lead moved to; [depth] how many rules led here (0 for the original event).
 * Lives here, not with the rules, because the lead and signal use cases build one.
 */
public data class RuleTrigger(
    val kind: String,
    val triggerKey: String,
    val leadId: UUID?,
    val partyKind: String? = null,
    val partyId: UUID? = null,
    val signalKind: String? = null,
    val signalId: UUID? = null,
    val toStatus: String? = null,
    val depth: Int = 0,
) {
    /** The target as on `ScoreEntry.targetKey`: `lead:<id>`, `person:<id>` or `company:<id>`. */
    val targetKey: String
        get() =
            if (leadId != null) {
                RecordKinds.key(RecordKinds.LEAD, leadId)
            } else {
                RecordKinds.key(requireNotNull(partyKind) { "a trigger without a lead names a party" }, partyId)
            }
}
