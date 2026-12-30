package com.eolentislabs.eolent.crm.contracts

import com.eolentislabs.eolent.kernel.outbox.Outbox
import java.net.URI
import java.time.Instant
import java.util.UUID

/**
 * The error a [FakeCrmModuleClient] throws where the CRM answers with a problem: the [code] is the one of [CrmErrors] or
 * `Eolent.Validation` / `Eolent.NotFound`.
 */
public class FakeCrmException(
    public val code: String,
) : RuntimeException(code)

/**
 * An in-memory [CrmModuleClient] for the tests of another module: round-robin pools, templates you register, contacts found
 * or made by address (with merge, conversion and erasure you drive by hand) and the timeline entries a module writes. It keeps
 * the rules the real CRM keeps (an entry is idempotent per module, record and event, an erased contact is refused and shows no
 * entry) but nothing else: no tenant, no permissions, no database. One instance is one module's view of one tenant.
 */
public class FakeCrmModuleClient(
    override val moduleName: String,
) : CrmModuleClient {
    private class Template(
        val subject: String,
        val body: String,
        val language: String,
    )

    private class Entry(
        val id: UUID,
        val key: String,
        val contact: CrmRecordRef,
        val shown: CrmTimelineEntry,
    )

    private val pools = mutableMapOf<String, MutableMap<UUID, Long>>()
    private val templates = mutableMapOf<UUID, Template>()
    private val contactsByEmail = mutableMapOf<String, CrmRecordRef>()
    private val movedTo = mutableMapOf<CrmRecordRef, CrmRecordRef>()
    private val erased = mutableSetOf<CrmRecordRef>()
    private val erasedEmails = mutableSetOf<String>()
    private val entries = mutableListOf<Entry>()
    private var turn = 0L

    /** Every entry the module wrote and that was not removed by an erasure, oldest first (what a test asserts on). */
    public val writtenEntries: List<CrmTimelineEntry> get() = entries.map { it.shown }

    /** The entries on the timeline of one contact (followed to its survivor), newest first; none for an erased contact. */
    public fun timelineOf(contact: CrmRecordRef): List<CrmTimelineEntry> {
        val current = follow(contact)
        if (current in erased) return emptyList()
        return entries.filter { follow(it.contact) == current }.map { it.shown }.sortedByDescending { it.at }
    }

    /** Registers a template that [renderTemplate] fills (fields are written `{{module.field}}`). */
    public fun addTemplate(
        id: UUID,
        subject: String,
        body: String,
        language: String = "en",
    ) {
        templates[id] = Template(subject, body, language)
    }

    /** Makes a contact exist with this address, as a `person` (a Parties person) or a `lead`, and returns its reference. */
    public fun addContact(
        email: String,
        kind: String = "lead",
    ): CrmRecordRef {
        val contact = CrmRecordRef(kind, UUID.randomUUID())
        contactsByEmail[normalise(email)] = contact
        return contact
    }

    /** Records that [from] was merged into [survivor] (or converted into a person): its id now stands for the survivor. */
    public fun merge(
        from: CrmRecordRef,
        survivor: CrmRecordRef,
    ) {
        movedTo[from] = survivor
    }

    /** Erases a contact: its entries are gone, it is refused from now on, and so is its address. */
    public fun erase(contact: CrmRecordRef) {
        erased += contact
        entries.removeAll { follow(it.contact) == contact }
        contactsByEmail.entries.filter { it.value == contact }.map { it.key }.forEach {
            contactsByEmail.remove(it)
            erasedEmails += it
        }
    }

    override fun nextAssignee(
        outbox: Outbox,
        name: String,
        candidates: Collection<UUID>,
    ): UUID? {
        if (name.isBlank() || name.length > MAX_POOL_NAME) fail(VALIDATION)
        if (candidates.isEmpty()) return null
        val pool = pools.getOrPut("$moduleName:${name.trim()}") { mutableMapOf() }
        val next = candidates.distinct().sortedWith(compareBy<UUID> { pool[it] ?: 0L }.thenBy { it }).first()
        pool[next] = ++turn
        return next
    }

    override fun renderTemplate(
        templateId: UUID,
        recipient: CrmRecordRef,
        fields: Map<String, String>,
    ): CrmRenderedTemplate {
        val template = templates[templateId] ?: fail(NOT_FOUND)
        if (fields.keys.any { !it.startsWith("$moduleName.") }) fail(VALIDATION)
        val current = follow(recipient)
        val mergedLead = recipient.kind == "lead" && current.kind == "lead" && current != recipient
        if (current in erased || mergedLead) fail(CrmErrors.CONTACT_ERASED)

        fun fill(text: String): String {
            val filled = fields.entries.fold(text) { acc, (key, value) -> acc.replace("{{$key}}", value) }
            if (filled.contains("{{")) fail(VALIDATION)
            return filled
        }
        return CrmRenderedTemplate(fill(template.subject), fill(template.body), template.language)
    }

    override fun findOrCreateContactByEmail(
        email: String,
        displayName: String?,
    ): CrmRecordRef {
        val key = normalise(email)
        if (!key.contains('@') || key.length > MAX_EMAIL || key.any { it.isWhitespace() }) fail(VALIDATION)
        if (key in erasedEmails) fail(CrmErrors.CONTACT_ERASED)
        val contact = contactsByEmail.getOrPut(key) { CrmRecordRef("lead", UUID.randomUUID()) }
        return check(follow(contact))
    }

    override fun resolveContact(contact: CrmRecordRef): CrmRecordRef {
        if ((contact.kind != "lead" && contact.kind != "person") || contact.id == UUID(0, 0)) fail(VALIDATION)
        return check(follow(contact))
    }

    override fun appendTimelineEntry(
        contact: CrmRecordRef,
        entry: CrmTimelineAppend,
    ): UUID {
        val link = entry.link?.trim()?.takeIf { it.isNotEmpty() }
        if (bad(entry.recordId, MAX_ID, true) || bad(entry.eventId, MAX_ID, true) || bad(entry.kind, MAX_KIND, false) ||
            bad(entry.title, MAX_TITLE, false) || (link != null && !validLink(link))
        ) {
            fail(VALIDATION)
        }
        val current = check(follow(contact))
        val key = "$moduleName:${entry.recordId.trim()}:${entry.eventId.trim()}"
        entries.firstOrNull { it.key == key }?.let { return it.id }
        val id = UUID.randomUUID()
        val shown =
            CrmTimelineEntry(
                "activity",
                id,
                entry.occurredAt ?: Instant.now(),
                "module",
                entry.title.trim(),
                moduleName,
                entry.kind.trim(),
                link,
            )
        entries += Entry(id, key, current, shown)
        return id
    }

    private fun fail(code: String): Nothing = throw FakeCrmException(code)

    private fun normalise(email: String?): String = (email ?: "").trim().lowercase()

    private fun follow(contact: CrmRecordRef): CrmRecordRef {
        var current = contact
        var hops = 0
        while (hops < MAX_HOPS) {
            current = movedTo[current] ?: break
            hops++
        }
        return current
    }

    private fun check(contact: CrmRecordRef): CrmRecordRef =
        if (contact in
            erased
        ) {
            fail(CrmErrors.CONTACT_ERASED)
        } else {
            contact
        }

    private fun bad(
        text: String?,
        max: Int,
        colon: Boolean,
    ): Boolean = text.isNullOrBlank() || text.trim().length > max || text.any { it.isISOControl() } || (colon && text.contains(':'))

    private fun validLink(link: String): Boolean {
        if (link.length > MAX_LINK) return false
        if (link.startsWith("/")) return !(link.length > 1 && (link[1] == '/' || link[1] == '\\'))
        val uri = runCatching { URI(link) }.getOrNull() ?: return false
        return uri.isAbsolute && (uri.scheme == "http" || uri.scheme == "https")
    }

    private companion object {
        const val VALIDATION = "Eolent.Validation"
        const val NOT_FOUND = "Eolent.NotFound"
        const val MAX_POOL_NAME = 100
        const val MAX_EMAIL = 320
        const val MAX_ID = 128
        const val MAX_KIND = 100
        const val MAX_TITLE = 255
        const val MAX_LINK = 500
        const val MAX_HOPS = 10
    }
}
