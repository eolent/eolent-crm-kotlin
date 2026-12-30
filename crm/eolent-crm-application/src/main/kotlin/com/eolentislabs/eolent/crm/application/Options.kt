package com.eolentislabs.eolent.crm.application

/**
 * The limits of the module that a test or an application may change (the .NET use cases held them as private constants). A
 * use case takes one `CrmOptions` and reads its limit here; the defaults are the values of the .NET module.
 */
@Suppress("LongParameterList") // One property per limit; the use cases ask for exactly the one they need.
public data class CrmOptions(
    /** The most links an activity or an opportunity's documents/links may have (PRD A2, O5). */
    val maxLinks: Int = 20,
    /** The most attendees of a meeting (PRD A1). */
    val maxAttendees: Int = 50,
    /** The most recipients of one e-mail send, and the most addresses of one inbound message (PRD E1, E3). */
    val maxRecipients: Int = 20,
    /** The most folders a mailbox reads (PRD E4). */
    val maxFolders: Int = 20,
    /** The most rules a tenant has (PRD RL1). */
    val maxRules: Int = 200,
    /** The deepest chain of rules that lead to rules (PRD RL2). */
    val maxRuleDepth: Int = 3,
    /** The most tags a record has (PRD P4). */
    val maxTags: Int = 50,
    /** The longest tag label (PRD P4). */
    val maxTagLabel: Int = 50,
    /** The longest `data` of a signal, in UTF-8 bytes (PRD S2). */
    val maxSignalDataBytes: Int = 4096,
    /** The most rows one import takes (PRD I1). */
    val maxImportRows: Int = 1000,
    /** The longest body of a logged message, in characters (PRD E5). */
    val maxMailBodyChars: Int = 1_000_000,
    /** How many hops a contact id is followed through merges and conversions (`ContactDirectory`). */
    val maxContactHops: Int = 10,
    /** The longest range a report takes, in days (PRD Q1). */
    val maxReportRangeDays: Int = 800,
    /** The most stale deals one answer holds (PRD Q6). */
    val maxStaleDeals: Int = 500,
    /** The most tasks one run of `Crm.Reminders.Run` reminds (PRD A3). */
    val remindersPerRun: Int = 200,
    /** The most nurture steps one run of `Crm.Nurture.Send.Run` handles (PRD RL6). */
    val nurtureStepsPerRun: Int = 200,
    /** The most leads one run of `Crm.Scores.Expire.Run` handles (PRD RL3). */
    val scoreExpiryPerRun: Int = 500,
    /** The most mailboxes one run of `Crm.Mailboxes.Poll` reads (PRD E4). */
    val mailboxesPerRun: Int = 20,
    /** How many messages one read of a folder takes (PRD E4). */
    val mailboxBatchSize: Int = 50,
    /** How many reads of a folder one run does (PRD E4). */
    val mailboxBatchesPerFolder: Int = 4,
    /** How many runs in a row may fail before a mailbox is marked failed (PRD E4). */
    val mailboxFailureLimit: Int = 5,
    /** How many rows one step of removing a mailbox deletes (PRD D3). */
    val mailboxRemoveBatch: Int = 200,
    /** How many messages one step of `Crm.Mail.MoveBodies` moves into files (PRD E5). */
    val mailBodyMoveBatch: Int = 100,
    /** How long one run of `Crm.Mail.MoveBodies` may take, in minutes. */
    val mailBodyMoveBudgetMinutes: Int = 8,
    /** How many days a message that matched nobody waits for review when the setting is not positive (PRD E3). */
    val defaultUnmatchedRetentionDays: Int = 30,
    /** How many days without activity make an open opportunity stale when the setting is not positive (PRD Q6). */
    val defaultStaleDays: Int = 14,
) {
    init {
        require(maxLinks >= 1) { "maxLinks is at least 1" }
        require(maxAttendees >= 1) { "maxAttendees is at least 1" }
        require(maxRecipients >= 1) { "maxRecipients is at least 1" }
        require(maxFolders >= 1) { "maxFolders is at least 1" }
        require(maxRules >= 1) { "maxRules is at least 1" }
        require(maxRuleDepth >= 1) { "maxRuleDepth is at least 1" }
        require(maxTags >= 1) { "maxTags is at least 1" }
        require(maxTagLabel >= 1) { "maxTagLabel is at least 1" }
        require(maxSignalDataBytes >= 1) { "maxSignalDataBytes is at least 1" }
        require(maxImportRows >= 1) { "maxImportRows is at least 1" }
        require(maxMailBodyChars >= 1) { "maxMailBodyChars is at least 1" }
        require(maxContactHops >= 1) { "maxContactHops is at least 1" }
        require(maxReportRangeDays >= 1) { "maxReportRangeDays is at least 1" }
        require(maxStaleDeals >= 1) { "maxStaleDeals is at least 1" }
        require(remindersPerRun >= 1) { "remindersPerRun is at least 1" }
        require(nurtureStepsPerRun >= 1) { "nurtureStepsPerRun is at least 1" }
        require(scoreExpiryPerRun >= 1) { "scoreExpiryPerRun is at least 1" }
        require(mailboxesPerRun >= 1) { "mailboxesPerRun is at least 1" }
        require(mailboxBatchSize >= 1) { "mailboxBatchSize is at least 1" }
        require(mailboxBatchesPerFolder >= 1) { "mailboxBatchesPerFolder is at least 1" }
        require(mailboxFailureLimit >= 1) { "mailboxFailureLimit is at least 1" }
        require(mailboxRemoveBatch >= 1) { "mailboxRemoveBatch is at least 1" }
        require(mailBodyMoveBatch >= 1) { "mailBodyMoveBatch is at least 1" }
        require(mailBodyMoveBudgetMinutes >= 1) { "mailBodyMoveBudgetMinutes is at least 1" }
        require(defaultUnmatchedRetentionDays >= 1) { "defaultUnmatchedRetentionDays is at least 1" }
        require(defaultStaleDays >= 1) { "defaultStaleDays is at least 1" }
    }
}

/** The names of the module's settings (all of scope tenant; see `settings` in `module.json`). */
public object CrmSettings {
    /** Days without activity after which an open opportunity is stale (integer, default 14, PRD Q6). */
    public const val STALE_DAYS: String = "Crm.Stale.Days"

    /** Days an unmatched inbound message waits for review (integer, default 30, PRD E3). */
    public const val UNMATCHED_RETENTION_DAYS: String = "Crm.Mail.UnmatchedRetentionDays"

    /** The secret of the inbound mail endpoint (secret, PRD E3). */
    public const val INBOUND_SECRET: String = "Crm.Mail.InboundSecret"

    /** The key of the hash that keeps an erased lead's address suppressed (secret, PRD D1); a key derived from the tenant when empty. */
    public const val SUPPRESSION_HASH_KEY: String = "Crm.Suppression.HashKey"

    /** Whether a signal about an unknown address creates a lead (boolean, default true, PRD S1). */
    public const val CREATE_LEAD_FOR_UNKNOWN: String = "Crm.Signals.CreateLeadForUnknown"

    /** The public address that unsubscribe links start with (string, PRD C4); without it no non-one-to-one message is sent. */
    public const val UNSUBSCRIBE_BASE_URL: String = "Crm.Unsubscribe.BaseUrl"

    /** The secret of the lead capture endpoint (secret, PRD L3). */
    public const val CAPTURE_SECRET: String = "Crm.Capture.Secret"
}

/** The names of the module's jobs (see `jobs` in `module.json`). */
public object CrmJobs {
    /** Every 15 minutes, per tenant: reminds the owners of tasks that became due (PRD A3). */
    public const val REMINDERS: String = "Crm.Reminders.Run"

    /** Erases the messages that waited longer than the retention for review (PRD E3). */
    public const val MAIL_RETENTION: String = "Crm.Mail.Retention.Run"

    /** Moves the bodies of old messages into files (PRD E5). */
    public const val MAIL_MOVE_BODIES: String = "Crm.Mail.MoveBodies"

    /** Reads the mailboxes (PRD E4). */
    public const val MAILBOX_POLL: String = "Crm.Mailboxes.Poll"

    /** Sends the nurture steps that are due (PRD RL6). */
    public const val NURTURE: String = "Crm.Nurture.Send.Run"

    /** Takes the points that expired out of the scores (PRD RL3). */
    public const val SCORE_EXPIRY: String = "Crm.Scores.Expire.Run"
}
