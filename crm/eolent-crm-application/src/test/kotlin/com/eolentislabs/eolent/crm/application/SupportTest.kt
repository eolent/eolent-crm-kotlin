package com.eolentislabs.eolent.crm.application

import com.eolentislabs.eolent.kernel.errors.ValidationException
import com.eolentislabs.eolent.kernel.outbox.Outbox
import com.eolentislabs.eolent.kernel.persistence.UniqueViolationException
import com.eolentislabs.eolent.kernel.persistence.UnitOfWork
import tools.jackson.databind.json.JsonMapper
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SupportTest {
    private val json = JsonMapper()

    @Test
    @Trait("requirement", "L4")
    fun `the address key is the trimmed lower-case address and an empty text has none`() {
        assertEquals("ada@example.com", CrmText.emailKey("  Ada@Example.COM "))
        assertNull(CrmText.emailKey("   "))
        assertNull(CrmText.emailKey(null))
        assertEquals("ada ada@example.com acme", CrmText.searchKey("Ada", "ada@example.com", "ACME"))
        assertEquals("acme", CrmText.searchKey(null, null, "Acme"))
    }

    @Test
    @Trait("requirement", "L1")
    fun `an address has one at-sign with text on both sides and no space`() {
        assertTrue(CrmText.looksLikeEmail("a@b"))
        listOf("ab", "@b", "a@", "a@@b", "a b@c", "a@b c").forEach { assertFalse(CrmText.looksLikeEmail(it), it) }
    }

    @Test
    @Trait("requirement", "L1")
    fun `a merge patch leaves an absent property alone, clears null and sets text`() {
        val patch =
            MergePatch.read(
                json.readTree("""{"name":"Ada","phone":null,"limit":5}"""),
                listOf("name", "phone", "note", "limit"),
                listOf("limit"),
            )
        assertEquals("Ada", patch.apply("name", "old"))
        assertNull(patch.apply("phone", "old"))
        assertEquals("keep", patch.apply("note", "keep"))
        assertEquals("5", patch.apply("limit", null))
        assertTrue(patch.has("phone"))
        assertFalse(patch.has("note"))
    }

    @Test
    @Trait("requirement", "L1")
    fun `a merge patch refuses a property of another type and a body that is not an object`() {
        assertFailsWith<ValidationException> { MergePatch.read(json.readTree("""{"name":5}"""), listOf("name")) }
        assertFailsWith<ValidationException> { MergePatch.read(json.readTree("""{"name":true}"""), listOf("name")) }
        assertFailsWith<ValidationException> { MergePatch.read(json.readTree("[1]"), listOf("name")) }
    }

    private class CountingUnit(
        private val failures: Int,
    ) : UnitOfWork {
        var runs = 0

        // The use cases below never touch the unit of work; only the type is asked for.
        private val outbox: Outbox =
            Proxy.newProxyInstance(javaClass.classLoader, arrayOf(Outbox::class.java)) { _, _, _ -> null } as Outbox

        override fun <T> run(work: (Outbox) -> T): T = error("not used")

        override fun <T> runSerializable(work: (Outbox) -> T): T {
            runs++
            if (runs <= failures) throw UniqueViolationException("ix", null)
            return work(outbox)
        }

        override fun <T> runRetryingConflicts(work: (Outbox) -> T): T = error("not used")
    }

    @Test
    @Trait("requirement", "X4")
    fun `a use case repeats after a unique violation at most three times`() {
        val twice = CountingUnit(failures = 2)
        assertEquals("done", CrmTransactions.run(twice) { "done" })
        assertEquals(3, twice.runs)

        val always = CountingUnit(failures = Int.MAX_VALUE)
        assertFailsWith<UniqueViolationException> { CrmTransactions.run(always) { "never" } }
        assertEquals(3, always.runs)
    }

    @Test
    @Trait("requirement", "X4")
    fun `the limits have the values of the NET module and refuse a limit below one`() {
        assertEquals(20, CrmOptions().maxRecipients)
        assertEquals(3, CrmOptions().maxRuleDepth)
        assertFailsWith<IllegalArgumentException> { CrmOptions(maxTags = 0) }
    }
}
