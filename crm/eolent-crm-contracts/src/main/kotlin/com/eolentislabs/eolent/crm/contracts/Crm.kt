package com.eolentislabs.eolent.crm.contracts

import com.eolentislabs.eolent.kernel.outbox.Outbox
import tools.jackson.databind.JsonNode
import java.time.Instant
import java.util.UUID

/**
 * What another module or the customer's own product gives when it creates a lead (PRD K1, L1). At least a name or an e-mail
 * address is required; nothing else is.
 *
 * [country] is an ISO 3166-1 alpha-2 code, [language] a BCP 47 tag, [source] a code of the tenant's list of lead sources
 * (`other` when empty), [ownerId] an active user who owns the lead (the caller owns it when empty, PRD L6).
 */
public data class NewLead(
    val name: String?,
    val email: String?,
    val phone: String? = null,
    val companyName: String? = null,
    val country: String? = null,
    val language: String? = null,
    val source: String? = null,
    val note: String? = null,
    val ownerId: UUID? = null,
)

/**
 * A signal to record (PRD S1): a fact about one lead, person, company or e-mail address.
 *
 * [kind] is a code of the tenant's list of signal kinds; [externalId] the caller's own id of the fact, unique per kind (a
 * repeat is the same signal); [occurredAt] when it happened (now when empty); [email] an address that is attached to the lead or
 * person that has it, or creates a lead when the tenant setting `Crm.Signals.CreateLeadForUnknown` is on; [data] a JSON object
 * of at most 4 KiB (keep personal data out of it).
 */
public data class NewSignal(
    val kind: String?,
    val externalId: String?,
    val occurredAt: Instant? = null,
    val leadId: UUID? = null,
    val personId: UUID? = null,
    val companyId: UUID? = null,
    val email: String? = null,
    val data: JsonNode? = null,
)

/** A record of the CRM or Parties an activity or a timeline belongs to (PRD K1): [kind] is `lead`, `person`, `company` or `opportunity`. */
public data class CrmRecordRef(
    val kind: String,
    val id: UUID,
)

/**
 * One line of a record's timeline (PRD K1, A5): never an address, body or signal data. [type] is `activity`, `leadStatus`,
 * `opportunityStage` or `signal`; [kind] the activity's or signal's kind; [module], [sourceKind] and [link] are set for an
 * entry another module wrote ([kind] is `module`).
 */
public data class CrmTimelineEntry(
    val type: String,
    val id: UUID,
    val at: Instant,
    val kind: String?,
    val subject: String?,
    val module: String? = null,
    val sourceKind: String? = null,
    val link: String? = null,
)

/**
 * The CRM's facts about a Parties person or company (PRD K1, P1): the empty defaults when it has none. [partyKind] is `person`
 * or `company`, [tags] are in alphabetical order, [score] is the sum of the live score entries.
 */
public data class CrmProfileInfo(
    val partyKind: String,
    val partyId: UUID,
    val ownerId: UUID?,
    val lifecycleStage: String?,
    val tags: List<String>,
    val score: Int,
)

/**
 * A template prepared for one recipient (PRD K1, E2): nothing is sent or logged by preparing it. [language] is the language of
 * the template that was used: the recipient's, then the tenant's default, then the one named.
 */
public data class CrmRenderedTemplate(
    val subject: String,
    val body: String,
    val language: String,
)

/**
 * An entry a module writes on the timeline of a contact (PRD K1, M4).
 *
 * - [recordId]: the module's own id of the record the entry is about, for example a ticket id (at most 128 characters, no colon).
 * - [eventId]: the module's own id of the event, unique within the record (at most 128 characters, no colon): a repeat of the
 *   same module, record and event is the same entry.
 * - [kind]: the module's own kind of event, for example `ticket.created` (at most 100 characters).
 * - [title]: the line the timeline shows (at most 255 characters); keep personal data out of it.
 * - [link]: a link to the module's record, a relative path starting with a single `/` or an http(s) address; null for none.
 * - [occurredAt]: when it happened; now when empty.
 */
public data class CrmTimelineAppend(
    val recordId: String,
    val eventId: String,
    val kind: String,
    val title: String,
    val link: String? = null,
    val occurredAt: Instant? = null,
)

/**
 * What a module uses of the CRM under its own name (PRD K1): [Crm.forModule] gives it. Modules of one application are trusted
 * code (ADR 0009); the name keeps their pools and fields from colliding by mistake and is not a defence against a hostile module.
 */
public interface CrmModuleClient {
    /** The module's name. */
    public val moduleName: String

    /**
     * The next person of the pool `<module>:<name>` among [candidates], the active people the caller names: the one assigned
     * longest ago, and a person never assigned first (ties by id). It returns null for no candidate. The turn is recorded in
     * the unit of work of [outbox] and saved with it, writes no rule firing, and the caller assigns once per record.
     */
    public fun nextAssignee(
        outbox: Outbox,
        name: String,
        candidates: Collection<UUID>,
    ): UUID?

    /**
     * Prepares the template [templateId] for [recipient] (a person or a lead): the template of the recipient's language, then the
     * tenant's default. The CRM fills its own fields about the recipient and the caller's [fields], each named
     * `<module>.<field>` with this module's name; a field with no value refuses the call (400), never an empty gap. A person or
     * an agent needs `Crm.Email.Send`; with no caller (a webhook, a job, an event handler) it renders as the system.
     */
    public fun renderTemplate(
        templateId: UUID,
        recipient: CrmRecordRef,
        fields: Map<String, String>,
    ): CrmRenderedTemplate

    /**
     * The contact that has this e-mail address, found or made (PRD K1), in the current tenant: a Parties `person`, else a `lead`
     * of any status (an open one first), followed to the lead it was merged into or the person it became; with none, a new lead
     * with [displayName] and the address. The id is stable: keep it, and call [resolveContact] before you use it later. A
     * contact that was erased and an address kept only as a keyed hash of an erased contact are refused with the error
     * [CrmErrors.CONTACT_ERASED] (422); an invalid address is a validation error. Like [Crm.createLead] and [Crm.logActivity] it
     * asks for no CRM permission: a module is trusted code of the same application (ADR 0009).
     */
    public fun findOrCreateContactByEmail(
        email: String,
        displayName: String?,
    ): CrmRecordRef

    /**
     * The record a contact id you stored stands for now: the contact itself, the lead it was merged into or the person it became.
     * Unknown is not found (404), erased is [CrmErrors.CONTACT_ERASED] (422), a kind other than `lead` or `person` is a
     * validation error.
     */
    public fun resolveContact(contact: CrmRecordRef): CrmRecordRef

    /**
     * Writes an entry of this module on the timeline of [contact] (a `lead` or `person`, followed to the lead it was merged into
     * or the person it became) and returns its id. It is idempotent per this module, [CrmTimelineAppend.recordId] and
     * [CrmTimelineAppend.eventId]: a repeat writes nothing and returns the first entry's id. A merge moves the entry with the
     * contact's other history and erasing the contact removes it, so [Crm.getTimeline] never shows the entries of an erased
     * contact. An erased contact is refused ([CrmErrors.CONTACT_ERASED], 422). Like the other writes of this contract it asks
     * for no CRM permission.
     */
    public fun appendTimelineEntry(
        contact: CrmRecordRef,
        entry: CrmTimelineAppend,
    ): UUID
}

/**
 * What other modules may use of the CRM (PRD K1, ADR 0009): the module is an optional dependency (ADR 0023), so a module that
 * offers leads works without it. Each writing method (everything except [getProfile], [getTimeline] and [forModule]) is its own
 * unit of work and commits by itself, as in Parties' `PartyWriter`.
 */
public interface Crm {
    /**
     * Creates a lead with the same rules as the HTTP operation and returns its id. An e-mail address that an open
     * lead has already is refused (PRD L4).
     */
    public fun createLead(lead: NewLead): UUID

    /**
     * Records a signal (PRD S1) and returns its id; a repeat of a kind and external id returns the id of the signal recorded the
     * first time and writes nothing. A kind the tenant does not have is refused (S4).
     */
    public fun recordSignal(signal: NewSignal): UUID

    /**
     * Logs a `call`, `meeting`, `task` or `note` on a record (PRD K1, A1) and returns its id; the caller owns it.
     * The record has to exist.
     */
    public fun logActivity(
        record: CrmRecordRef,
        kind: String,
        subject: String,
        body: String?,
    ): UUID

    /**
     * The CRM's profile of a person or company (PRD K1, P1): owner, lifecycle stage, tags and score; the empty
     * defaults when it has none. The party has to exist.
     */
    public fun getProfile(
        partyKind: String,
        partyId: UUID,
    ): CrmProfileInfo

    /**
     * The client a module uses under its own name (PRD K1); `crm` is reserved for the CRM's own rules, and a name is lower-case
     * letters, digits and hyphens, starting with a letter (2 to 40 characters).
     *
     * @throws IllegalArgumentException for any other name.
     */
    public fun forModule(moduleName: String): CrmModuleClient

    /**
     * The newest items of a record's timeline (PRD K1, A5), at most [limit] (1 to 100), newest first, for a module
     * to show on its own record page.
     */
    public fun getTimeline(
        record: CrmRecordRef,
        limit: Int,
    ): List<CrmTimelineEntry>
}
