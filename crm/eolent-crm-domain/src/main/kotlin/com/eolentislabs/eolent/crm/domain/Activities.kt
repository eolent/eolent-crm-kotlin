package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID

/** The kinds of activity (PRD A1). */
public object ActivityKinds {
    /** A phone call. */
    public const val CALL: String = "call"

    /** A meeting with a start and an end. */
    public const val MEETING: String = "meeting"

    /** A task with a due time. */
    public const val TASK: String = "task"

    /** A note. */
    public const val NOTE: String = "note"

    /** A logged e-mail (created by the mail steps, never by hand). */
    public const val EMAIL: String = "email"

    /** An entry another module wrote on a record's timeline (never created by hand and never listed among the activities). */
    public const val MODULE: String = "module"

    /** The kinds a user creates. */
    public val manual: List<String> = listOf(CALL, MEETING, TASK, NOTE)
}

/** The kinds of record an activity can be linked to (PRD A2). */
public object RecordKinds {
    /** A lead of this module. */
    public const val LEAD: String = "lead"

    /** A Parties person. */
    public const val PERSON: String = "person"

    /** A Parties company. */
    public const val COMPANY: String = "company"

    /** An opportunity of this module. */
    public const val OPPORTUNITY: String = "opportunity"

    /** A record of another module, named by module, entity type and entity id. */
    public const val EXTERNAL: String = "external"

    /** The kinds that have an id of their own. */
    public val withId: List<String> = listOf(LEAD, PERSON, COMPANY, OPPORTUNITY)

    /**
     * The key a link is unique by: `<kind>:<id>` (the id in its usual hyphenated lower-case form) or
     * `external:<module>:<entityType>:<entityId>`.
     */
    public fun key(
        kind: String,
        id: UUID?,
        module: String? = null,
        entityType: String? = null,
        entityId: String? = null,
    ): String = if (kind == EXTERNAL) "external:$module:$entityType:$entityId" else "$kind:$id"
}

/** A call, meeting, task, note or logged e-mail, linked to one or more records (PRD A1, A2). */
public class Activity(
    public val id: UUID,
    public val createdAt: Instant,
) {
    /** See [ActivityKinds]. */
    public var kind: String = ""

    /** The subject. */
    public var subject: String = ""

    /** The subject in lower case, searched by lists. */
    public var searchKey: String = ""

    /** The body, up to 10,000 characters. */
    public var body: String? = null

    /** The active user who owns the activity; null for a logged inbound e-mail that no lead names an owner for. */
    public var ownerId: UUID? = null

    /** The time the timeline and the lists sort by: when a call or note happened, when a meeting starts, when a task is due. */
    public var at: Instant = createdAt

    /** When a call or note happened. */
    public var occurredAt: Instant? = null

    /** When a meeting starts. */
    public var startsAt: Instant? = null

    /** When a meeting ends. */
    public var endsAt: Instant? = null

    /** When a task is due. */
    public var dueAt: Instant? = null

    /** The location of a meeting. */
    public var location: String? = null

    /** When a task was marked done; null while it is open. */
    public var doneAt: Instant? = null

    /** Who marked it done. */
    public var doneBy: UUID? = null

    /** For a `module` entry the module that wrote it (its name under `Crm.forModule`). */
    public var sourceModule: String? = null

    /** For a `module` entry the module's own kind of event, for example `ticket.created`. */
    public var sourceKind: String? = null

    /**
     * For a `module` entry the key that makes a repeat the same entry: module, the module's record id and event id. Null for
     * every other activity.
     */
    public var sourceKey: String? = null

    /** For a `module` entry a link to the module's record, a relative path or an http(s) address. */
    public var link: String? = null

    /** For an `email` activity the logged message (PRD E1). */
    public var emailMessageId: UUID? = null

    /** When the reminder of a due task was sent; the reminder goes once (PRD A3). Not audited. */
    public var reminderSentAt: Instant? = null

    /** Who created it. */
    public var createdBy: UUID? = null

    /** The concurrency token and the version the API shows. Not audited. */
    public var version: String = ""

    /** The version this record had when the store read it (or wrote it): `save` fails when the stored one is another. Not audited. */
    public var loadedVersion: String = ""

    /** Bookkeeping that changes with every change. Not audited. */
    public var updatedAt: Instant = createdAt
}

/** A record an activity belongs to (PRD A2). */
public class ActivityLink(
    public val id: UUID,
    public val activityId: UUID,
) {
    /** See [RecordKinds]. */
    public var recordKind: String = ""

    /** The id of a lead, person, company or opportunity; null for an external record. */
    public var recordId: UUID? = null

    /** The module of an external record. */
    public var module: String? = null

    /** The entity type of an external record. */
    public var entityType: String? = null

    /** The entity id of an external record, as text. */
    public var entityId: String? = null

    /** See [RecordKinds.key]; unique with the activity, so external links are covered too. */
    public var recordKey: String = ""
}

/** An attendee of a meeting: a person, a lead or a user. */
public class ActivityAttendee(
    public val id: UUID,
    public val activityId: UUID,
) {
    /** `person`, `lead` or `user`. */
    public var attendeeKind: String = ""

    /** The id of the attendee. */
    public var attendeeId: UUID = UUID(0, 0)
}
