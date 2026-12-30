package com.eolentislabs.eolent.crm.domain

import java.time.Instant
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DomainTest {
    private val id = UUID.fromString("0190a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5b")

    @Test
    @Trait("requirement", "L2")
    fun `a converted or merged lead is final and nothing else is`() {
        assertTrue(LeadStatuses.isFinal(LeadStatuses.CONVERTED))
        assertTrue(LeadStatuses.isFinal(LeadStatuses.MERGED))
        listOf(LeadStatuses.NEW, LeadStatuses.WORKING, LeadStatuses.NURTURE, LeadStatuses.QUALIFIED, LeadStatuses.DISQUALIFIED)
            .forEach { assertFalse(LeadStatuses.isFinal(it), it) }
    }

    @Test
    @Trait("requirement", "L2")
    fun `the first four statuses move freely among the settable ones`() {
        val free = listOf(LeadStatuses.NEW, LeadStatuses.WORKING, LeadStatuses.NURTURE, LeadStatuses.QUALIFIED)
        for (from in free) for (to in LeadStatuses.settable) assertTrue(LeadStatuses.canMove(from, to), "$from to $to")
    }

    @Test
    @Trait("requirement", "L2")
    fun `a disqualified lead goes back to working only`() {
        assertTrue(LeadStatuses.canMove(LeadStatuses.DISQUALIFIED, LeadStatuses.WORKING))
        assertTrue(LeadStatuses.canMove(LeadStatuses.DISQUALIFIED, LeadStatuses.DISQUALIFIED))
        listOf(LeadStatuses.NEW, LeadStatuses.NURTURE, LeadStatuses.QUALIFIED)
            .forEach { assertFalse(LeadStatuses.canMove(LeadStatuses.DISQUALIFIED, it), it) }
    }

    @Test
    @Trait("requirement", "L2")
    fun `a final lead never moves and conversion and merge are never set by hand`() {
        for (final in listOf(LeadStatuses.CONVERTED, LeadStatuses.MERGED)) {
            for (to in LeadStatuses.settable) assertFalse(LeadStatuses.canMove(final, to), "$final to $to")
        }
        assertFalse(LeadStatuses.canMove(LeadStatuses.NEW, LeadStatuses.CONVERTED))
        assertFalse(LeadStatuses.canMove(LeadStatuses.NEW, LeadStatuses.MERGED))
        assertFalse(LeadStatuses.canMove(LeadStatuses.NEW, "unknown"))
    }

    @Test
    @Trait("requirement", "L4")
    fun `only a new, working, nurture or qualified lead is open`() {
        listOf(LeadStatuses.NEW, LeadStatuses.WORKING, LeadStatuses.NURTURE, LeadStatuses.QUALIFIED)
            .forEach { assertTrue(LeadStatuses.isOpen(it), it) }
        listOf(LeadStatuses.DISQUALIFIED, LeadStatuses.CONVERTED, LeadStatuses.MERGED)
            .forEach { assertFalse(LeadStatuses.isOpen(it), it) }
    }

    @Test
    @Trait("requirement", "L4")
    fun `the marker of an open lead with an address is the address and any other lead has its own`() {
        assertEquals("ada@example.com", Lead.markerFor(id, LeadStatuses.NEW, "ada@example.com"))
        val own = "~0190a1b2c3d47e5f8a9b0c1d2e3f4a5b"
        assertEquals(own, Lead.markerFor(id, LeadStatuses.NEW, null))
        assertEquals(own, Lead.markerFor(id, LeadStatuses.DISQUALIFIED, "ada@example.com"))
        assertEquals(own, Lead.markerFor(id, LeadStatuses.CONVERTED, "ada@example.com"))
    }

    @Test
    @Trait("requirement", "A2")
    fun `a link key names the kind and the id, or the module, entity type and entity id of an external record`() {
        assertEquals("lead:$id", RecordKinds.key(RecordKinds.LEAD, id))
        assertEquals("person:$id", RecordKinds.key(RecordKinds.PERSON, id, "ignored", null, null))
        assertEquals("external:tickets:Ticket:42", RecordKinds.key(RecordKinds.EXTERNAL, null, "tickets", "Ticket", "42"))
    }

    @Test
    @Trait("requirement", "A1")
    fun `a user creates calls, meetings, tasks and notes only`() {
        assertEquals(listOf("call", "meeting", "task", "note"), ActivityKinds.manual)
        assertFalse(ActivityKinds.EMAIL in ActivityKinds.manual)
        assertFalse(ActivityKinds.MODULE in ActivityKinds.manual)
    }

    @Test
    @Trait("requirement", "O1")
    fun `a won or lost stage closes an opportunity and an open one does not`() {
        assertTrue(StageKinds.isClosed(StageKinds.WON))
        assertTrue(StageKinds.isClosed(StageKinds.LOST))
        assertFalse(StageKinds.isClosed(StageKinds.OPEN))
        assertEquals(listOf("open", "won", "lost"), StageKinds.all)
    }

    @Test
    @Trait("requirement", "OL1")
    fun `every list has the defaults a tenant starts with and an unknown list has none`() {
        for (kind in OptionKinds.all) assertTrue(OptionKinds.defaults(kind).isNotEmpty(), kind)
        assertTrue("other" in OptionKinds.defaults(OptionKinds.LEAD_SOURCE))
        assertTrue("other" in OptionKinds.defaults(OptionKinds.DISQUALIFY_REASON))
        assertTrue("other" in OptionKinds.defaults(OptionKinds.LOST_REASON))
        assertEquals(emptyList(), OptionKinds.defaults("unknown"))
    }

    @Test
    @Trait("requirement", "RL1")
    fun `the module knows four kinds of rule and three triggers`() {
        assertEquals(listOf("score", "assign", "stage", "nurture"), RuleKinds.all)
        assertEquals(listOf("leadCreated", "statusChanged", "signal"), RuleTriggers.all)
    }

    @Test
    @Trait("requirement", "C1")
    fun `the consent bases and suppression reasons are the ones of the PRD`() {
        assertEquals(listOf("consent", "legitimateInterest", "contract"), ConsentBases.all)
        assertEquals(listOf("unsubscribed", "bounced", "complained", "manual"), SuppressionReasons.all)
    }

    @Test
    @Trait("requirement", "L1")
    fun `a new record starts with the version, the update time and the loaded version of a record never stored`() {
        val now = Instant.parse("2026-12-30T10:00:00Z")
        val lead = Lead(id, now)
        assertEquals(now, lead.updatedAt)
        assertEquals("", lead.version)
        assertEquals("", lead.loadedVersion)
        assertEquals("other", lead.source)
        assertEquals(LeadStatuses.NEW, lead.status)
    }
}
