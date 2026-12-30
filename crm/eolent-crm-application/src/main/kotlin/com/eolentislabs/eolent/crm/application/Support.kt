package com.eolentislabs.eolent.crm.application

import com.eolentislabs.eolent.kernel.errors.ErrorCode
import com.eolentislabs.eolent.kernel.errors.ErrorType
import com.eolentislabs.eolent.kernel.errors.ModuleException
import com.eolentislabs.eolent.kernel.errors.NotFoundException
import com.eolentislabs.eolent.kernel.errors.PlatformErrors
import com.eolentislabs.eolent.kernel.errors.PlatformException
import com.eolentislabs.eolent.kernel.errors.ProblemLocation
import com.eolentislabs.eolent.kernel.errors.ValidationException
import com.eolentislabs.eolent.kernel.errors.ValidationItem
import com.eolentislabs.eolent.kernel.outbox.Outbox
import com.eolentislabs.eolent.kernel.persistence.UniqueViolationException
import com.eolentislabs.eolent.kernel.persistence.UnitOfWork
import tools.jackson.databind.JsonNode
import java.time.Instant

/** The module's name, as audit entries and events spell it. */
internal const val MODULE = "crm"

internal fun notFound(): Nothing = throw NotFoundException()

internal fun forbidden(): Nothing = throw PlatformException(PlatformErrors.FORBIDDEN)

internal fun unauthenticated(): Nothing = throw PlatformException(PlatformErrors.UNAUTHENTICATED)

/** A condition of the module with its own code and status (see `errors` in `module.json` and `CrmErrors`). */
internal fun refuse(
    code: String,
    status: Int,
    arguments: Map<String, Any?> = emptyMap(),
): Nothing = throw ModuleException(ErrorType(ErrorCode(code), status), arguments = arguments)

/** The validation items of a request, collected and refused together as the platform's validation error. */
internal class Violations {
    private val items = mutableListOf<ValidationItem>()

    private fun pointer(field: String) = ProblemLocation.Pointer("/$field")

    fun invalid(field: String) {
        items += ValidationItem(PlatformErrors.Items.INVALID, pointer(field))
    }

    fun required(field: String) {
        items += ValidationItem(PlatformErrors.Items.REQUIRED, pointer(field))
    }

    fun tooLong(field: String) {
        items += ValidationItem(PlatformErrors.Items.TOO_LONG, pointer(field))
    }

    fun malformed() {
        items += ValidationItem(PlatformErrors.Items.MALFORMED, ProblemLocation.Pointer(""))
    }

    /** An item with a code of the module (for example `Crm.Options.Unknown`, with the list in [detail]). */
    fun coded(
        code: String,
        field: String,
        detail: String? = null,
    ) {
        items += ValidationItem(ErrorCode(code), pointer(field), detail)
    }

    fun isEmpty(): Boolean = items.isEmpty()

    fun throwIfAny() {
        if (items.isNotEmpty()) throw ValidationException(items.toList())
    }
}

/** A text is bad when it is blank or longer than [max]. */
internal fun String?.isBadText(max: Int): Boolean = isNullOrBlank() || length > max

/** Small helpers for text that comes from a client. */
public object CrmText {
    /** Trims a text; an empty one is null. */
    public fun clean(value: String?): String? = value?.trim()?.takeIf { it.isNotEmpty() }

    /** The normalised address that the duplicate check compares: trimmed and lower case; null for an empty text. */
    public fun emailKey(email: String?): String? = clean(email)?.lowercase()

    /** The lower-case text the list search looks in: the parts that are not null, joined by a space. */
    public fun searchKey(
        name: String?,
        emailKey: String?,
        company: String?,
    ): String = listOfNotNull(name, emailKey, company).joinToString(" ").lowercase()

    /** Whether the text looks like an address: one at-sign with text on both sides and no space. */
    public fun looksLikeEmail(email: String): Boolean {
        val at = email.indexOf('@')
        return at > 0 && at == email.lastIndexOf('@') && at < email.length - 1 && email.none { it.isWhitespace() }
    }
}

/**
 * A JSON Merge Patch of text properties (RFC 7396): an absent property is left alone, `null` clears it, text sets it; any other
 * type is a validation error naming the property.
 */
public class MergePatch private constructor(
    private val values: Map<String, String?>,
) {
    /** Whether the patch names the property. */
    public fun has(name: String): Boolean = values.containsKey(name)

    /** The value of the property in the patch, or [current] when it is not named. */
    public fun apply(
        name: String,
        current: String?,
    ): String? = if (values.containsKey(name)) values[name] else current

    public companion object {
        /**
         * Reads the named properties of a JSON object: text, and for the names in [numbers] also a JSON number (kept as its text).
         *
         * @throws ValidationException when [body] is not an object (`malformed`) or a property has another type (`invalid`).
         */
        public fun read(
            body: JsonNode,
            names: Collection<String>,
            numbers: Collection<String> = emptyList(),
        ): MergePatch {
            val problems = Violations()
            if (!body.isObject) {
                problems.malformed()
                problems.throwIfAny()
            }
            val values = linkedMapOf<String, String?>()
            for (name in names) {
                if (!body.has(name)) continue
                val value = body.get(name)
                when {
                    value.isNull -> values[name] = null
                    value.isString -> values[name] = value.asString()
                    value.isNumber && name in numbers -> values[name] = value.toString()
                    else -> problems.invalid(name)
                }
            }
            problems.throwIfAny()
            return MergePatch(values)
        }

        /** Formats a time as the cursors do (an opaque text: only [MergePatch] and the cursors of the lists read it back). */
        public fun stamp(at: Instant): String = at.toString()
    }
}

/**
 * Runs a use case that two requests may race on in a serialisable transaction and repeats it from the start when a unique index
 * rejects the save (PRD X4): the repeat finds what the winner wrote, so its own checks answer with the winner's record (the
 * duplicate error names the winner's lead, the option defaults are not installed twice). A violation that survives the repeats
 * is thrown to the caller.
 */
public object CrmTransactions {
    private const val ATTEMPTS = 3

    /** Runs [work] and repeats it after a unique violation, at most three times. */
    public fun <T> run(
        unit: UnitOfWork,
        work: (Outbox) -> T,
    ): T {
        var attempt = 1
        while (true) {
            try {
                return unit.runSerializable(work)
            } catch (violation: UniqueViolationException) {
                // Run again from the start: the winner's rows are there now. The last attempt's violation goes to the caller.
                if (attempt >= ATTEMPTS) throw violation
                attempt++
            }
        }
    }
}
