package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID

/** An e-mail template with merge fields (PRD E2). */
public class EmailTemplate(
    public val id: UUID,
    public val createdAt: Instant,
) {
    /** The name, unique per tenant and language. */
    public var name: String = ""

    /** The name in lower case, so names are unique without regard to case. */
    public var nameKey: String = ""

    /** The language (a culture code such as `en` or `cs`). */
    public var language: String = ""

    /** The subject, with merge fields. */
    public var subject: String = ""

    /** The body, with merge fields. */
    public var body: String = ""

    /** Whether the template can be used. */
    public var active: Boolean = true

    /** The consent purpose of nurture steps that use the template, if any. */
    public var purpose: String? = null

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = createdAt
}

/** A conversation: messages grouped by their reply headers (PRD E6). */
public class EmailThread(
    public val id: UUID,
) {
    /** The id of the first message, unique per tenant. */
    public var threadKey: String = ""
}

/** The directions of a logged message. */
public object MailDirections {
    /** Sent from the CRM. */
    public const val OUTBOUND: String = "outbound"

    /** Received and logged. */
    public const val INBOUND: String = "inbound"
}

/** The review states of an inbound message that matched nobody (PRD E3). */
public object ReviewStates {
    /** Waiting until a user links or ignores it. */
    public const val PENDING: String = "pending"

    /** A user linked it. */
    public const val LINKED: String = "linked"

    /** A user ignored it. */
    public const val IGNORED: String = "ignored"
}

/** The roles of an address on a message. */
public object ParticipantRoles {
    public const val FROM: String = "from"
    public const val TO: String = "to"
    public const val CC: String = "cc"
    public const val BCC: String = "bcc"
}

/**
 * A logged message (PRD E1, E3, E5). Its addresses, subject and body are never written to a log, trace, event or audit entry.
 */
public class EmailMessage(
    public val id: UUID,
    public val threadId: UUID,
) {
    /**
     * The message's id, unique per tenant, so a repeat is the same message (PRD E3, X4). A sent message has an id of this
     * module's own: the mail contract does not report the one it sets.
     */
    public var messageId: String = ""

    /** See [MailDirections]. */
    public var direction: String = ""

    /** When it was sent or received. */
    public var sentAt: Instant = Instant.EPOCH

    /** The subject; cleared by erasure. */
    public var subject: String? = null

    /**
     * The body of a message that was logged before bodies went to the files module (PRD E5); cleared by erasure. New
     * messages never write it, and the job `Crm.Mail.MoveBodies` moves the rows that still have it into files.
     */
    public var body: String? = null

    /** The file of the files module that holds the body (PRD E5, ADR 0029), or null when the message has no body or it was erased. */
    public var bodyFileId: UUID? = null

    /** How many addresses the message has. */
    public var participantCount: Int = 0

    /** The names and sizes of the attachments as JSON; their content is not kept (PRD E5). */
    public var attachmentsJson: String? = null

    /**
     * For an inbound message that matched nobody: `pending` until a user links or ignores it, then `linked` or `ignored` (see
     * [ReviewStates]); null for a message that was logged. Pending messages are erased after the retention (PRD E3).
     */
    public var reviewState: String? = null

    /** The user who sent it, for an outbound message. */
    public var senderId: UUID? = null

    /** The `email` activity that shows it on the records. */
    public var activityId: UUID? = null

    /** The mailbox the message was read from (PRD E4), or null; the message is erased with the mailbox (PRD D3). */
    public var mailboxId: UUID? = null
}

/** An address on a logged message and the record it was matched to (PRD E1, E3). Erasure removes the row. */
public class EmailParticipant(
    public val id: UUID,
    public val messageId: UUID,
) {
    /** See [ParticipantRoles]: `from`, `to`, `cc` or `bcc`. */
    public var role: String = ""

    /** The address as written. */
    public var address: String = ""

    /** The address in lower case, for matching. */
    public var addressKey: String = ""

    /** The matched lead. */
    public var leadId: UUID? = null

    /** The matched person. */
    public var personId: UUID? = null
}
