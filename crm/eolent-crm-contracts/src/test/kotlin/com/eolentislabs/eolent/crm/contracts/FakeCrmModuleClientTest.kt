package com.eolentislabs.eolent.crm.contracts

import com.eolentislabs.eolent.kernel.outbox.Outbox
import java.lang.reflect.Proxy
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class FakeCrmModuleClientTest {
    // The fake never touches the unit of work; only the type is asked for.
    private val outbox: Outbox =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(Outbox::class.java)) { _, _, _ -> null } as Outbox

    @Test
    @Trait("requirement", "K1")
    fun `the fake client of the package keeps the rules a module relies on`() {
        val fake = FakeCrmModuleClient("helpdesk")
        val a = UUID.randomUUID()
        val b = UUID.randomUUID()
        val first = fake.nextAssignee(outbox, "support", listOf(a, b))
        val second = fake.nextAssignee(outbox, "support", listOf(a, b))
        assertNotEquals(first, second)
        assertNull(fake.nextAssignee(outbox, "support", emptyList()))

        val eve = fake.findOrCreateContactByEmail(" Eve@Example.test ", "Eve")
        assertEquals(eve, fake.findOrCreateContactByEmail("eve@example.test", null))
        val entry = CrmTimelineAppend("42", "created", "ticket.created", "Ticket 42 opened", "/tickets/42")
        val id = fake.appendTimelineEntry(eve, entry)
        assertEquals(id, fake.appendTimelineEntry(eve, entry.copy(title = "Other")))
        assertEquals(1, fake.timelineOf(eve).size)

        val survivor = fake.addContact("survivor@example.test")
        fake.merge(eve, survivor)
        assertEquals(survivor, fake.resolveContact(eve))
        assertEquals(1, fake.timelineOf(survivor).size)

        fake.erase(survivor)
        assertEquals(emptyList(), fake.timelineOf(survivor))
        assertEquals(CrmErrors.CONTACT_ERASED, assertFailsWith<FakeCrmException> { fake.resolveContact(eve) }.code)
        assertEquals(
            "Eolent.Validation",
            assertFailsWith<FakeCrmException> { fake.appendTimelineEntry(eve, entry.copy(link = "javascript:x")) }.code,
        )
    }

    @Test
    @Trait("requirement", "K1")
    fun `a template is filled with the fields of this module only and refuses a missing field`() {
        val fake = FakeCrmModuleClient("helpdesk")
        val template = UUID.randomUUID()
        fake.addTemplate(template, "Ticket {{helpdesk.id}}", "Hello {{helpdesk.name}}", "cs")
        val contact = fake.addContact("x@example.test")
        val rendered = fake.renderTemplate(template, contact, mapOf("helpdesk.id" to "7", "helpdesk.name" to "Ada"))
        assertEquals(CrmRenderedTemplate("Ticket 7", "Hello Ada", "cs"), rendered)
        assertEquals(
            "Eolent.Validation",
            assertFailsWith<FakeCrmException> {
                fake.renderTemplate(
                    template,
                    contact,
                    mapOf("helpdesk.id" to "7"),
                )
            }.code,
        )
        assertEquals(
            "Eolent.Validation",
            assertFailsWith<FakeCrmException> { fake.renderTemplate(template, contact, mapOf("crm.id" to "7")) }.code,
        )
    }
}
