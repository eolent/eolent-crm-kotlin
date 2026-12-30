package com.eolentislabs.eolent.crm.application

import com.eolentislabs.eolent.crm.domain.Activity
import com.eolentislabs.eolent.crm.domain.ActivityAttendee
import com.eolentislabs.eolent.crm.domain.ActivityLink
import com.eolentislabs.eolent.crm.domain.AssignmentTurn
import com.eolentislabs.eolent.crm.domain.ConsentRecord
import com.eolentislabs.eolent.crm.domain.CrmProfile
import com.eolentislabs.eolent.crm.domain.EmailMessage
import com.eolentislabs.eolent.crm.domain.EmailParticipant
import com.eolentislabs.eolent.crm.domain.EmailTemplate
import com.eolentislabs.eolent.crm.domain.EmailThread
import com.eolentislabs.eolent.crm.domain.Lead
import com.eolentislabs.eolent.crm.domain.LeadStatusChange
import com.eolentislabs.eolent.crm.domain.Mailbox
import com.eolentislabs.eolent.crm.domain.MailboxFolder
import com.eolentislabs.eolent.crm.domain.NurtureStep
import com.eolentislabs.eolent.crm.domain.Opportunity
import com.eolentislabs.eolent.crm.domain.OpportunityContact
import com.eolentislabs.eolent.crm.domain.OpportunityDocument
import com.eolentislabs.eolent.crm.domain.OpportunityStageChange
import com.eolentislabs.eolent.crm.domain.OptionValue
import com.eolentislabs.eolent.crm.domain.Pipeline
import com.eolentislabs.eolent.crm.domain.PipelineStage
import com.eolentislabs.eolent.crm.domain.RecordKinds
import com.eolentislabs.eolent.crm.domain.Rule
import com.eolentislabs.eolent.crm.domain.RuleFiring
import com.eolentislabs.eolent.crm.domain.ScoreEntry
import com.eolentislabs.eolent.crm.domain.Signal
import com.eolentislabs.eolent.crm.domain.StageChange
import com.eolentislabs.eolent.crm.domain.Suppression
import com.eolentislabs.eolent.crm.domain.Tag
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

// The store ports of the module: everything the use cases read and write, as in the .NET stores (IActivityStore and so on).
//
// The rules that hold for every port:
//
// - A store reads and writes the module's tables in the current tenant and joins the transaction of the unit of work that runs
//   the use case (`UnitOfWork.run`): the tenant is never an argument, and a store never commits.
// - The .NET stores returned "tracked" entities that were written back when the unit of work committed. Here a loaded entity is
//   changed in place and written back with `save`, as in Approvals. `add` writes at once (inside the unit of work), so a read
//   later in the same unit of work finds the row (the round-robin and the "options installed on first use" rely on it).
// - `add` of a record with a concurrency token (a `version` property) stamps `Versions.next()` into `version` and `loadedVersion`;
//   `save` fails with `ConcurrencyConflictException` when the stored version is not the entity's `loadedVersion`, then stamps a new
//   `version` and `loadedVersion` into the entity. A use case never sets `version` or `loadedVersion` itself (the .NET data layer
//   did it on every change); it sets `updatedAt` itself, as the .NET use cases did.
// - A write that breaks a unique index throws `UniqueViolationException` (`CrmTransactions.run` repeats the use case).
// - `remove` deletes the row at once; remove children (links, participants, history) before the row they belong to.
// - A page is "newest first" unless a method says otherwise; `after` is the position of the last item of the previous page.

/**
 * The position after which the next page starts: activities, signals, suppressions, pending messages and timelines sort by
 * time, newest first.
 *
 * [rank] is, in a timeline, the source of the last item (activity 0, status change 1, stage change 2, signal 3): items of one
 * time are ordered by source, then by the order the database gives within it, so a page boundary is exact on every provider.
 */
public data class ActivityPosition(
    val at: Instant,
    val id: UUID,
    val rank: Int = 0,
)

/**
 * What a list of activities is narrowed by: [kind] (one kind), [ownerId], [state] (for tasks `open` or `done`), [recordKey] (one
 * linked record, see [RecordKinds.key]) and [text] (searched in the subject); null means any.
 */
public data class ActivityFilter(
    val kind: String? = null,
    val ownerId: UUID? = null,
    val state: String? = null,
    val recordKey: String? = null,
    val text: String? = null,
)

/** A page of activities, newest first. */
public data class ActivityPage(
    val items: List<Activity>,
    val hasMore: Boolean,
)

/**
 * One item of a timeline (PRD A5). [type] is `activity`, `leadStatus`, `opportunityStage` or `signal`; [id] the id of the
 * activity, change or signal; [kind] and [subject] those of an activity (a signal's kind); [from], [to] and [reason] describe a
 * change; [by] is who did it. [module], [sourceKind] and [link] are set for an entry another module wrote (kind `module`).
 */
public data class TimelineItem(
    val type: String,
    val id: UUID,
    val at: Instant,
    val kind: String?,
    val subject: String?,
    val from: String?,
    val to: String?,
    val reason: String?,
    val by: UUID?,
    val module: String? = null,
    val sourceKind: String? = null,
    val link: String? = null,
) {
    /** The source of the item, for the order of items of one time. */
    val rank: Int
        get() =
            when (type) {
                "activity" -> 0
                "leadStatus" -> 1
                "opportunityStage" -> 2
                else -> 3
            }
}

/** What the activity use cases read and write (activities, their links and their attendees). */
@Suppress("TooManyFunctions") // Every query the use cases need, as in the .NET store.
public interface ActivityStore {
    public fun get(id: UUID): Activity?

    /** A page of activities, newest first (oldest first when [descending] is false). */
    public fun list(
        filter: ActivityFilter,
        limit: Int,
        after: ActivityPosition?,
        descending: Boolean = true,
    ): ActivityPage

    /** How many activities match. */
    public fun count(filter: ActivityFilter): Int

    public fun getLinks(activityId: UUID): List<ActivityLink>

    /** Every link to one record (its [RecordKinds.key]). */
    public fun getLinksToRecord(recordKey: String): List<ActivityLink>

    /** The ids of the activities that have a link to one record. */
    public fun getLinkedActivityIds(recordKey: String): Set<UUID>

    public fun getAttendees(activityId: UUID): List<ActivityAttendee>

    /** Open tasks that are due at [now] and have had no reminder (`reminderSentAt` is null), oldest first, at most [max]. */
    public fun getDueTasks(
        now: Instant,
        max: Int,
    ): List<Activity>

    /**
     * The next step of each record (PRD A4): the earliest open task not yet due, or the earliest meeting that has not started,
     * linked to the record, by record key. Records without one are not in the result.
     */
    public fun getNextSteps(
        recordKeys: Collection<String>,
        now: Instant,
    ): Map<String, Instant>

    /** The entry of a module with this key (module, record id, event id; `Activity.sourceKey`), or null. */
    public fun findBySourceKey(sourceKey: String): Activity?

    /**
     * Timeline items of one record before a position, newest first, at most [limit]: its activities (the `module` entries
     * included), the lead status changes or opportunity stage changes of the record and, when [includeSignals], its signals.
     */
    public fun getTimeline(
        recordKey: String,
        before: ActivityPosition?,
        limit: Int,
        includeSignals: Boolean,
    ): List<TimelineItem>

    public fun add(activity: Activity)

    public fun add(link: ActivityLink)

    public fun add(attendee: ActivityAttendee)

    public fun save(activity: Activity)

    public fun save(link: ActivityLink)

    public fun save(attendee: ActivityAttendee)

    public fun remove(activity: Activity)

    public fun remove(link: ActivityLink)

    public fun remove(attendee: ActivityAttendee)
}

/** Where the next page of leads starts: the creation time and id of the last lead of the previous page. */
public data class LeadPosition(
    val createdAt: Instant,
    val id: UUID,
)

/**
 * What a list of leads is narrowed by: [status] (one status, or null for every one that is not final), [ownerId], [unassigned]
 * (true for leads with no owner), [source] (one source code) and [text] (searched in the name, e-mail and company name).
 */
public data class LeadFilter(
    val status: String? = null,
    val ownerId: UUID? = null,
    val unassigned: Boolean = false,
    val source: String? = null,
    val text: String? = null,
)

/** A page of leads, newest first. */
public data class LeadPage(
    val items: List<Lead>,
    val hasMore: Boolean,
)

/** What the lead use cases read and write. */
public interface LeadStore {
    public fun get(id: UUID): Lead?

    /** The open lead (PRD L4) with this normalised address, or null; the lead [except] is not looked at. */
    public fun findOpenByEmail(
        emailKey: String,
        except: UUID?,
    ): Lead?

    /** The leads of any status with this normalised address (an erased lead has none), the one touched last (`updatedAt`) first. */
    public fun findByEmail(emailKey: String): List<Lead>

    /** The open leads with these normalised addresses, as address to lead id, in one query (PRD L4). */
    public fun findOpenByEmailKeys(emailKeys: Collection<String>): Map<String, UUID>

    /** A page of leads, newest first (oldest first when [descending] is false). */
    public fun list(
        filter: LeadFilter,
        limit: Int,
        after: LeadPosition?,
        descending: Boolean = true,
    ): LeadPage

    /** How many leads match. */
    public fun count(filter: LeadFilter): Int

    /** The status changes of a lead, oldest first. */
    public fun getHistory(leadId: UUID): List<LeadStatusChange>

    public fun add(lead: Lead)

    public fun add(change: LeadStatusChange)

    public fun save(lead: Lead)

    public fun save(change: LeadStatusChange)
}

/** What the option lists need. */
public interface OptionStore {
    /** The values of one list ([kind] of `OptionKinds`), in order (`position`, then `code`), active or not. */
    public fun get(kind: String): List<OptionValue>

    public fun find(id: UUID): OptionValue?

    public fun add(value: OptionValue)

    public fun save(value: OptionValue)
}

/** What the pipelines need. */
public interface PipelineStore {
    /** The pipelines, by name. */
    public fun getPipelines(): List<Pipeline>

    public fun findPipeline(id: UUID): Pipeline?

    /** The stages of a pipeline, in order (`sortOrder`). */
    public fun getStages(pipelineId: UUID): List<PipelineStage>

    /** The stages of every pipeline, in order. */
    public fun getAllStages(): List<PipelineStage>

    public fun findStage(id: UUID): PipelineStage?

    /** How many opportunities are in the stage. */
    public fun countInStage(stageId: UUID): Int

    public fun add(pipeline: Pipeline)

    public fun add(stage: PipelineStage)

    public fun save(pipeline: Pipeline)

    public fun save(stage: PipelineStage)
}

/** Where the next page of opportunities starts. */
public data class OpportunityPosition(
    val createdAt: Instant,
    val id: UUID,
)

/**
 * What a list of opportunities is narrowed by: [pipelineId], [stageId], [state] (`open`, `won` or `lost`, the kind of the stage),
 * [ownerId], [companyId], [personId] (the main contact), [text] (searched in the name) and [flagged] (only open opportunities
 * with no next step to come, PRD A4, judged at [now], or at the current time when empty).
 */
public data class OpportunityFilter(
    val pipelineId: UUID? = null,
    val stageId: UUID? = null,
    val state: String? = null,
    val ownerId: UUID? = null,
    val companyId: UUID? = null,
    val personId: UUID? = null,
    val text: String? = null,
    val flagged: Boolean = false,
    val now: Instant? = null,
)

/** A page of opportunities, newest first. */
public data class OpportunityPage(
    val items: List<Opportunity>,
    val hasMore: Boolean,
)

/** What the opportunity use cases read and write. */
public interface OpportunityStore {
    public fun get(id: UUID): Opportunity?

    /** A page of opportunities, newest first (oldest first when [descending] is false). */
    public fun list(
        filter: OpportunityFilter,
        limit: Int,
        after: OpportunityPosition?,
        descending: Boolean = true,
    ): OpportunityPage

    /** How many opportunities match. */
    public fun count(filter: OpportunityFilter): Int

    /** The further contacts of an opportunity. */
    public fun getContacts(opportunityId: UUID): List<OpportunityContact>

    /** The related documents of an opportunity. */
    public fun getDocuments(opportunityId: UUID): List<OpportunityDocument>

    /** The stage changes of an opportunity, oldest first. */
    public fun getHistory(opportunityId: UUID): List<OpportunityStageChange>

    public fun add(opportunity: Opportunity)

    public fun add(contact: OpportunityContact)

    public fun add(document: OpportunityDocument)

    public fun add(change: OpportunityStageChange)

    public fun save(opportunity: Opportunity)

    public fun save(contact: OpportunityContact)

    public fun save(document: OpportunityDocument)

    public fun remove(contact: OpportunityContact)

    public fun remove(document: OpportunityDocument)
}

/** What a list of signals is narrowed by: [kind], [recordKind] (`lead`, `person` or `company`) with [recordId]. */
public data class SignalFilter(
    val kind: String? = null,
    val recordKind: String? = null,
    val recordId: UUID? = null,
)

/** A page of signals, newest first. */
public data class SignalPage(
    val items: List<Signal>,
    val hasMore: Boolean,
)

/** What the signal use cases read and write. */
public interface SignalStore {
    /** The signal of this kind and external id, or null. */
    public fun find(
        kind: String,
        externalId: String,
    ): Signal?

    public fun get(id: UUID): Signal?

    /** A page of signals, newest first (`occurredAt`, then id), after a position (`at` is the signal's `occurredAt`). */
    public fun list(
        filter: SignalFilter,
        limit: Int,
        after: ActivityPosition?,
    ): SignalPage

    public fun add(signal: Signal)

    public fun save(signal: Signal)
}

/** A page of suppressions, newest first. */
public data class SuppressionPage(
    val items: List<Suppression>,
    val hasMore: Boolean,
)

/** What consent and suppression need. Addresses are the normalised keys (`CrmText.emailKey`). */
public interface ConsentStore {
    /** The consent records of an address, newest first (`givenAt`), in force or withdrawn. */
    public fun getConsent(addressKey: String): List<ConsentRecord>

    /** The consent records of an address in force (not withdrawn), for one purpose or, when [purpose] is null, all. */
    public fun getInForce(
        addressKey: String,
        purpose: String?,
    ): List<ConsentRecord>

    /** Whether a record in force exists for the address and purpose. */
    public fun hasInForce(
        addressKey: String,
        purpose: String,
    ): Boolean

    /** The suppression of an address, or null. */
    public fun findSuppression(addressKey: String): Suppression?

    public fun getSuppression(id: UUID): Suppression?

    /** A page of suppressions, newest first (`addedAt`, then id), for one address or, when [addressKey] is null, all. */
    public fun listSuppressions(
        addressKey: String?,
        limit: Int,
        after: ActivityPosition?,
    ): SuppressionPage

    public fun add(record: ConsentRecord)

    public fun add(suppression: Suppression)

    public fun save(record: ConsentRecord)

    public fun save(suppression: Suppression)

    public fun remove(suppression: Suppression)
}

/** What a list of templates is narrowed by: one [language], or only the [activeOnly] ones. */
public data class TemplateFilter(
    val language: String? = null,
    val activeOnly: Boolean = false,
)

/** A lead found by address: its [id], the address [key] it matched and its [ownerId]. */
public data class LeadByEmailKey(
    val id: UUID,
    val key: String,
    val ownerId: UUID?,
)

/** A page of logged messages, newest first. */
public data class EmailMessagePage(
    val items: List<EmailMessage>,
    val hasMore: Boolean,
)

/** What the e-mail use cases read and write: templates, threads, messages and their addresses. */
@Suppress("TooManyFunctions") // Every query the use cases need, as in the .NET store.
public interface EmailStore {
    public fun getTemplate(id: UUID): EmailTemplate?

    /** The templates, by name and language. */
    public fun listTemplates(filter: TemplateFilter): List<EmailTemplate>

    /** The templates of one name (compared as `nameKey`, lower case), in every language. */
    public fun getTemplatesByName(name: String): List<EmailTemplate>

    public fun getMessage(id: UUID): EmailMessage?

    /** The addresses of one message. */
    public fun getParticipants(messageId: UUID): List<EmailParticipant>

    /** The leads (not merged, not converted) whose e-mail key is one of [keys]. */
    public fun findLeadsByEmailKeys(keys: Collection<String>): List<LeadByEmailKey>

    /** The thread of the first message whose `messageId` is among [messageIds], or null. */
    public fun findThread(messageIds: Collection<String>): UUID?

    /** Whether a message with this id (`EmailMessage.messageId`) is already logged. */
    public fun messageExists(messageId: String): Boolean

    /** The inbound messages waiting for review (`reviewState` pending), newest first (`sentAt`, then id), after a position. */
    public fun listPending(
        limit: Int,
        after: ActivityPosition?,
    ): EmailMessagePage

    /** The ids of at most [max] messages that still have their body in the row (`body` not null, PRD E5). */
    public fun getLegacyBodyIds(max: Int): List<UUID>

    /** Pending messages received before [cutoff], at most [max], oldest first. */
    public fun getExpiredPending(
        cutoff: Instant,
        max: Int,
    ): List<EmailMessage>

    /** The messages of one thread, oldest first. */
    public fun getThread(threadId: UUID): List<EmailMessage>

    /** How many messages a thread has. */
    public fun countThreadMessages(threadId: UUID): Int

    public fun getThreadById(threadId: UUID): EmailThread?

    /** Whether a thread with this key exists. */
    public fun threadKeyExists(threadKey: String): Boolean

    /** Up to [max] messages that were read from the mailbox (PRD D3), for removal. */
    public fun getMessagesOfMailbox(
        mailboxId: UUID,
        max: Int,
    ): List<EmailMessage>

    public fun add(template: EmailTemplate)

    public fun add(thread: EmailThread)

    public fun add(message: EmailMessage)

    public fun add(participant: EmailParticipant)

    public fun save(template: EmailTemplate)

    public fun save(message: EmailMessage)

    public fun save(participant: EmailParticipant)

    public fun remove(thread: EmailThread)

    public fun remove(message: EmailMessage)

    public fun remove(participant: EmailParticipant)
}

/** What the mailboxes and their folders need (PRD E4). */
public interface MailboxStore {
    public fun get(id: UUID): Mailbox?

    /** The tenant's mailboxes by name. */
    public fun list(): List<Mailbox>

    /** Up to [max] mailboxes with the status `active`, the one polled longest ago first (never polled first, then `lastPolledAt`). */
    public fun listActive(max: Int): List<Mailbox>

    /** The folders of a mailbox by name. */
    public fun getFolders(mailboxId: UUID): List<MailboxFolder>

    /** The names of the folders of all the given mailboxes, in one query, by mailbox id. */
    public fun getFolderNames(mailboxIds: Collection<UUID>): Map<UUID, List<String>>

    public fun getFolder(id: UUID): MailboxFolder?

    public fun add(mailbox: Mailbox)

    public fun add(folder: MailboxFolder)

    public fun save(mailbox: Mailbox)

    public fun save(folder: MailboxFolder)

    public fun remove(mailbox: Mailbox)

    public fun remove(folder: MailboxFolder)
}

/** A tag label of the tenant and how many records carry it ([label] is the alphabetically first spelling). */
public data class TagCount(
    val label: String,
    val count: Int,
)

/** What profiles and tags need. */
public interface ProfileStore {
    /** The profile of a party (`person` or `company`), or null. */
    public fun find(
        partyKind: String,
        partyId: UUID,
    ): CrmProfile?

    /** The stage changes of a profile, oldest first. */
    public fun getChanges(profileId: UUID): List<StageChange>

    /** The tags of a record. */
    public fun getTags(
        recordKind: String,
        recordId: UUID,
    ): List<Tag>

    /** The labels of the tenant with their counts, most used first (then by label). */
    public fun listTags(): List<TagCount>

    public fun add(profile: CrmProfile)

    public fun add(change: StageChange)

    public fun add(tag: Tag)

    public fun save(profile: CrmProfile)

    public fun remove(tag: Tag)
}

/** What the rules, scores, round-robin pools and nurture steps need. */
@Suppress("TooManyFunctions") // Every query the use cases need, as in the .NET store.
public interface RuleStore {
    /** The rules by order and name (`sortOrder`, then `name`); only the enabled ones when asked. */
    public fun getRules(enabledOnly: Boolean): List<Rule>

    public fun find(id: UUID): Rule?

    /** Whether another rule (not [except]) has this name (compared without regard to case). */
    public fun nameTaken(
        name: String,
        except: UUID?,
    ): Boolean

    /** How many rules the tenant has. */
    public fun countRules(): Int

    /** Whether the rule fired for the trigger and target. */
    public fun firingExists(
        ruleId: UUID,
        triggerKey: String,
        targetKey: String,
    ): Boolean

    /** Whether the rule has already scored for the trigger and target. */
    public fun entryExists(
        ruleId: UUID,
        triggerKey: String,
        targetKey: String,
    ): Boolean

    /** The score entries of a target (`lead:<id>`, `person:<id>`, `company:<id>`), newest first. */
    public fun getEntries(targetKey: String): List<ScoreEntry>

    /** The sum of the points of the entries of a target that have not expired at [now] (`expiresAt` null or after [now]). */
    public fun sumLive(
        targetKey: String,
        now: Instant,
    ): Int

    /** The entries of a lead that expired at [now] and are not yet accounted for in its score (`expiryAppliedAt` null). */
    public fun getUnappliedExpired(
        leadId: UUID,
        now: Instant,
    ): List<ScoreEntry>

    /** The leads with an entry that expired and is not yet accounted for in the score, the longest waiting first, at most [max]. */
    public fun getLeadsWithExpiredEntries(
        now: Instant,
        max: Int,
    ): List<UUID>

    /** The turns of a round-robin pool: the saved ones and those added in the current unit of work. */
    public fun getTurns(poolKey: String): List<AssignmentTurn>

    /** Whether a nurture step exists for the rule and recipient (`targetKey`). */
    public fun nurtureStepExists(
        ruleId: UUID,
        targetKey: String,
    ): Boolean

    public fun findNurtureStep(id: UUID): NurtureStep?

    /** The pending nurture steps that are due at [now], oldest first (`dueAt`, then id), at most [max]. */
    public fun getDueNurture(
        now: Instant,
        max: Int,
    ): List<NurtureStep>

    public fun add(nurtureStep: NurtureStep)

    public fun add(rule: Rule)

    public fun add(firing: RuleFiring)

    public fun add(entry: ScoreEntry)

    /** A person's first turn in a pool is a unique row (pool and user): a second one throws `UniqueViolationException`. */
    public fun add(turn: AssignmentTurn)

    public fun save(rule: Rule)

    public fun save(entry: ScoreEntry)

    public fun save(turn: AssignmentTurn)

    public fun save(nurtureStep: NurtureStep)
}

/**
 * The rows erasure and merge change (PRD D1 to D4, I2); the service decides what to clear. Loaded entities are changed in place
 * and written back with `save`; a `remove` deletes at once.
 */
@Suppress("TooManyFunctions") // Every query the use cases need, as in the .NET store.
public interface ErasureStore {
    /** The profile of a party, or null. */
    public fun getProfile(
        partyKind: String,
        partyId: UUID,
    ): CrmProfile?

    /** The stage changes of a profile. */
    public fun getStageChanges(profileId: UUID): List<StageChange>

    /** The tags of a record. */
    public fun getTags(
        recordKind: String,
        recordId: UUID,
    ): List<Tag>

    /** The score entries of a target (`person:<id>`, `company:<id>`, `lead:<id>`). */
    public fun getScoreEntries(targetKey: String): List<ScoreEntry>

    /** The signals about a record (`lead`, `person` or `company`). */
    public fun getSignals(
        recordKind: String,
        recordId: UUID,
    ): List<Signal>

    /** The consent records of an address. */
    public fun getConsent(addressKey: String): List<ConsentRecord>

    /** The suppression of an address (the normalised key or the keyed hash of an erased one), or null. */
    public fun getSuppression(addressKey: String): Suppression?

    /** The mail participants that are this lead or person, or, when [addressKey] is not null, carry this address. */
    public fun getParticipants(
        recordKind: String,
        recordId: UUID,
        addressKey: String?,
    ): List<EmailParticipant>

    /** The messages with these ids. */
    public fun getMessages(ids: Collection<UUID>): List<EmailMessage>

    /** The number of participants a message has now (the removals made in this unit of work are not counted). */
    public fun countParticipants(messageId: UUID): Int

    /** The activities linked to the record and to nothing else. */
    public fun getActivitiesOnlyLinkedTo(
        recordKind: String,
        recordId: UUID,
    ): List<Activity>

    /** The links of one activity. */
    public fun getLinksOfActivity(activityId: UUID): List<ActivityLink>

    /** The activities that log these messages (`emailMessageId`). */
    public fun getActivitiesOfMessages(messageIds: Collection<UUID>): List<Activity>

    /** The contacts of an opportunity. */
    public fun getContacts(opportunityId: UUID): List<OpportunityContact>

    /** The related documents of an opportunity. */
    public fun getDocuments(opportunityId: UUID): List<OpportunityDocument>

    public fun save(profile: CrmProfile)

    public fun save(signal: Signal)

    public fun save(suppression: Suppression)

    public fun save(message: EmailMessage)

    public fun save(activity: Activity)

    public fun save(participant: EmailParticipant)

    public fun remove(record: ConsentRecord)

    public fun remove(suppression: Suppression)

    public fun remove(tag: Tag)

    public fun remove(entry: ScoreEntry)

    public fun remove(change: StageChange)

    public fun remove(participant: EmailParticipant)

    public fun remove(activity: Activity)

    public fun remove(link: ActivityLink)

    public fun remove(contact: OpportunityContact)

    public fun remove(document: OpportunityDocument)
}

/**
 * The range and narrowing of a report (PRD Q1): [from] to [to] (inclusive), one [ownerId], [pipelineId] or lead or opportunity
 * [source] code; null means any.
 */
public data class ReportFilter(
    val from: Instant,
    val to: Instant,
    val ownerId: UUID? = null,
    val pipelineId: UUID? = null,
    val source: String? = null,
)

/** A stage as the reports read it. */
public data class ReportStage(
    val id: UUID,
    val pipelineId: UUID,
    val name: String,
    val kind: String,
    val sortOrder: Int,
)

/** An opportunity as the reports read it. */
public data class ReportOpportunity(
    val id: UUID,
    val name: String,
    val pipelineId: UUID,
    val stageId: UUID,
    val value: BigDecimal?,
    val currency: String?,
    val probability: Int,
    val ownerId: UUID?,
    val source: String,
    val createdAt: Instant,
    val closedAt: Instant?,
)

/** The path of one lead through the funnel. */
public data class ReportLeadRow(
    val source: String,
    val qualified: Boolean,
    val converted: Boolean,
    val wonOpportunity: Boolean,
)

/** Done activities of one owner and kind. */
public data class ReportActivityCount(
    val ownerId: UUID?,
    val kind: String,
    val count: Int,
)

/** Open overdue tasks of one owner. */
public data class ReportOverdue(
    val ownerId: UUID?,
    val count: Int,
)

/** An open opportunity with what the stale report needs. */
public data class ReportStaleRow(
    val id: UUID,
    val name: String,
    val ownerId: UUID?,
    val pipelineId: UUID,
    val stageId: UUID,
    val hasNextStep: Boolean,
    val lastActivityAt: Instant?,
    val createdAt: Instant,
)

/** One lifecycle stage change with the previous change of the same profile. */
public data class ReportStageChange(
    val profileId: UUID,
    val fromStage: String?,
    val toStage: String,
    val changedAt: Instant,
)

/** The read-only queries of the reports (PRD Q1); every one is a projection of stored rows. */
public interface ReportStore {
    /** The stages of the tenant, of one pipeline when given. */
    public fun getStages(pipelineId: UUID?): List<ReportStage>

    /** Opportunities created up to the end of the range and not closed before its start. */
    public fun getOpportunities(filter: ReportFilter): List<ReportOpportunity>

    /** The leads created in the range, each with how far it got. */
    public fun getLeadRows(filter: ReportFilter): List<ReportLeadRow>

    /** Activities done in the range, counted per owner and kind. */
    public fun getDoneActivities(filter: ReportFilter): List<ReportActivityCount>

    /** Open tasks past their due time at [now], counted per owner (of [ownerId] only when given). */
    public fun getOverdueTasks(
        ownerId: UUID?,
        now: Instant,
    ): List<ReportOverdue>

    /**
     * The open opportunities that have no next step (A4) or whose latest activity up to [now], or else their creation, is before
     * [staleBefore]; oldest created first, at most [max]. Chosen in the database.
     */
    public fun getStaleOpportunities(
        filter: ReportFilter,
        now: Instant,
        staleBefore: Instant,
        max: Int,
    ): List<ReportStaleRow>

    /** The stage changes up to the end of the range of every profile that had one in the range, oldest first. */
    public fun getStageChanges(filter: ReportFilter): List<ReportStageChange>
}
