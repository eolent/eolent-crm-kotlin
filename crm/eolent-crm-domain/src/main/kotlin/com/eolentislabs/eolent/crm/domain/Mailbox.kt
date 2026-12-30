package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID

/** The states of a mailbox (PRD E4). */
public object MailboxStatuses {
    /** The job reads it. */
    public const val ACTIVE: String = "active"

    /** It failed repeatedly; the job leaves it alone until an administrator turns it on again. */
    public const val FAILED: String = "failed"

    /** It is being removed with its records (PRD D3); the job leaves it alone. */
    public const val REMOVING: String = "removing"
}

/**
 * A mailbox of the tenant that the module reads over IMAP to log mail (PRD E4). The password is a secret of the record
 * (ADR 0026): written, never read.
 */
public class Mailbox(
    public val id: UUID,
    public val createdAt: Instant,
) {
    /** A name for people to tell mailboxes apart. */
    public var name: String = ""

    /** The IMAP server. */
    public var host: String = ""

    /** The port; the connection is always TLS (implicit on 993, otherwise STARTTLS, which is required). */
    public var port: Int = 0

    /** The login name. */
    public var userName: String = ""

    /** The password, protected under the record's purpose. Never returned, audited, published or logged. */
    public var protectedPassword: String = ""

    /** When the password was last set. */
    public var passwordSetAt: Instant = createdAt

    /** One of [MailboxStatuses]. */
    public var status: String = MailboxStatuses.ACTIVE

    /** How many runs in a row failed. */
    public var failureCount: Int = 0

    /** When the mailbox was marked failed. */
    public var failedAt: Instant? = null

    /** When the last run that read it ended without a failure. */
    public var lastPolledAt: Instant? = null

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = createdAt
}

/** A folder of a mailbox and the position read in it (PRD E4). */
public class MailboxFolder(
    public val id: UUID,
    public val mailboxId: UUID,
) {
    /** The folder's name on the server. */
    public var name: String = ""

    /** The server's UIDVALIDITY of the folder when the position was taken; null before the first read. */
    public var uidValidity: Long? = null

    /** The highest UID read; null before the first read. */
    public var lastUid: Long? = null
}
