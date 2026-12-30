package com.eolentislabs.eolent.crm.contracts

/**
 * The codes of the errors of the module (declared in `module.json` and the i18n files), so that a module that uses only this
 * package can tell them apart.
 */
public object CrmErrors {
    /** An open lead has this address (PRD L4): 409, names the existing lead. */
    public const val LEAD_DUPLICATE: String = "Crm.Leads.Duplicate"

    /** The lead cannot move to the status (PRD L2): 422. */
    public const val LEAD_STATUS_INVALID: String = "Crm.Leads.StatusInvalid"

    /** Another rule has this name (PRD RL1): 409. */
    public const val RULE_NAME_TAKEN: String = "Crm.Rules.NameTaken"

    /** An address in a signal matches no lead or person and the tenant does not create leads for unknown addresses (PRD S1): 422. */
    public const val SIGNAL_UNKNOWN_SUBJECT: String = "Crm.Signals.UnknownSubject"

    /** The lead is final (converted or merged) and never changes (PRD L2): 409. */
    public const val LEAD_FINAL: String = "Crm.Leads.Final"

    /** An option value of a list is unknown or inactive: 422. */
    public const val OPTION_UNKNOWN: String = "Crm.Options.Unknown"

    /** An option code is already taken in its list (OL1): 409. */
    public const val OPTION_CODE_TAKEN: String = "Crm.Options.CodeTaken"

    /** Someone else changed the same data at the same moment (X4): 409, repeat the request. */
    public const val CONFLICT: String = "Crm.Request.Conflict"

    /** A party of an opportunity is not an active record of Parties (PRD O2, Parties K4): 400. */
    public const val PARTY_INVALID: String = "Crm.Opportunities.PartyInvalid"

    /** The stage is not an open stage of the opportunity's pipeline (PRD O2): 422. */
    public const val STAGE_INVALID: String = "Crm.Opportunities.StageInvalid"

    /** Leaving a won or lost stage needs the permission to reopen (PRD O3): 403. */
    public const val REOPEN_FORBIDDEN: String = "Crm.Opportunities.ReopenForbidden"

    /** A closed opportunity's probability does not change (PRD O2): 409. */
    public const val OPPORTUNITY_CLOSED: String = "Crm.Opportunities.Closed"

    /** The pipeline name is taken (PRD O1): 409. */
    public const val PIPELINE_NAME_TAKEN: String = "Crm.Pipelines.NameTaken"

    /** A pipeline must keep a stage of each kind (PRD O1): 422. */
    public const val PIPELINE_KINDS: String = "Crm.Pipelines.Kinds"

    /** The stage name is taken within the pipeline: 409. */
    public const val STAGE_NAME_TAKEN: String = "Crm.Stages.NameTaken"

    /** The stage has opportunities, so its kind cannot change (PRD O4): 409. */
    public const val STAGE_IN_USE: String = "Crm.Stages.InUse"

    /** Only a task can be marked done (PRD A3): 422. */
    public const val NOT_A_TASK: String = "Crm.Activities.NotATask"

    /** A logged e-mail is not changed or deleted by hand (PRD A6): 409. */
    public const val EMAIL_LOCKED: String = "Crm.Activities.EmailLocked"

    /** A timeline entry another module wrote is changed only by that module, and goes with its contact (PRD K1, M4): 409. */
    public const val MODULE_ENTRY_LOCKED: String = "Crm.Activities.ModuleEntryLocked"

    /** Deleting this activity needs the permission, or being the owner of a task or note (PRD A6): 403. */
    public const val DELETE_FORBIDDEN: String = "Crm.Activities.DeleteForbidden"

    /** A record an activity is linked to does not exist (PRD A2): 400. */
    public const val RECORD_INVALID: String = "Crm.Activities.RecordInvalid"

    /** The template name is taken in its language (PRD E2): 409. */
    public const val TEMPLATE_NAME_TAKEN: String = "Crm.Email.TemplateNameTaken"

    /** A merge field is not one of the fixed set, or has no value for the recipient (PRD E2): 400. */
    public const val FIELD_INVALID: String = "Crm.Email.FieldInvalid"

    /** A recipient has no e-mail address (PRD E1): 400. */
    public const val RECIPIENT_NO_ADDRESS: String = "Crm.Email.RecipientNoAddress"

    /** The mail module is not installed, so nothing can be sent (PRD E1): 409. */
    public const val MAIL_UNAVAILABLE: String = "Crm.Email.Unavailable"

    /** The message is not waiting for review (PRD E3): 409. */
    public const val NOT_PENDING: String = "Crm.Email.NotPending"

    /** The owner is not an active user (PRD L6): 422. */
    public const val OWNER_INVALID: String = "Crm.Owner.Invalid"

    /** A record has the most tags it may have (PRD P4). */
    public const val TAG_LIMIT: String = "Crm.Tags.Limit"

    /** The party was erased (PRD D2): its profile and tags are not written again. */
    public const val PROFILE_ERASED: String = "Crm.Profiles.Erased"

    /** A lead was erased on a data-protection request and cannot be merged (422). */
    public const val LEAD_ERASED: String = "Crm.Leads.Erased"

    /**
     * The contact (a lead or a person) was erased on a data-protection request, or the address belongs to one that was and is
     * kept only as a keyed hash (422).
     */
    public const val CONTACT_ERASED: String = "Crm.Contacts.Erased"
}
