package com.pambrose.jev4k

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

class EntriesTest : StringSpec() {
    init {
        "entry builds a JSON object from nested Kotlin values, keeping key order" {
            val e = entry(
                "question" to "Does `extracted_value` match?",
                "field" to mapOf("name" to "amount_due", "unit" to "USD"),
                "compare" to listOf("a", "b"),
                "limit" to 3,
                "strict" to true,
                "note" to null,
            )
            e shouldBe json(
                """{"question":"Does `extracted_value` match?","field":{"name":"amount_due","unit":"USD"},
                   "compare":["a","b"],"limit":3,"strict":true,"note":null}""",
            )
            e.keys.toList() shouldBe listOf("question", "field", "compare", "limit", "strict", "note")
        }

        "rubric produces what / not_for / examples and omits what isn't given" {
            rubric("Charges and refunds", notFor = "Order tracking", examples = listOf("I was charged twice")) shouldBe
                json("""{"what":"Charges and refunds","not_for":"Order tracking","examples":["I was charged twice"]}""")
            rubric("Charges and refunds") shouldBe json("""{"what":"Charges and refunds"}""")
        }

        "jsonOf passes JSON elements through and converts arrays" {
            jsonOf(JsonPrimitive("x")) shouldBe JsonPrimitive("x")
            jsonOf(null) shouldBe JsonNull
            jsonOf(arrayOf<Any>(1, "two")) shouldBe json("""[1,"two"]""")
        }

        "jsonOf sends an enum as its constant name" {
            jsonOf(NoulBand.UNCERTAIN) shouldBe JsonPrimitive("UNCERTAIN")
            jsonOf(listOf(NoulBand.NO, NoulBand.YES)) shouldBe json("""["NO","YES"]""")
        }

        "jsonOf rejects values it can't represent" {
            val e = shouldThrow<JevValidationException> { jsonOf(Any()) }
            // Kotlin's view of the type, not the JVM's: `Any`, not `Object`.
            e.message shouldContain "Any"
        }

        "jsonOf rejects a map keyed by anything but a String" {
            shouldThrow<JevValidationException> { jsonOf(mapOf(1 to "one")) }.message shouldContain "map key"
        }

        // JSON has no NaN or Infinity. Caught here, it's a JevValidationException naming the value; missed, it
        // escapes as a kotlinx encoding failure from inside the HTTP call.
        "jsonOf and jsonEntry reject non-finite numbers" {
            for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
                shouldThrow<JevValidationException> { jsonOf(bad) }.message shouldContain "no representation"
            }
            shouldThrow<JevValidationException> { jsonOf(Float.NaN) }.message shouldContain "no representation"
            shouldThrow<JevValidationException> { jsonEntry(Reading(Double.NaN)) }.message shouldContain "Reading"
        }

        "jsonEntry encodes a @Serializable value" {
            jsonEntry(Ticket("Duplicate charge", "I was charged twice")) shouldBe
                json("""{"subject":"Duplicate charge","message":"I was charged twice"}""")
        }

        "jsonEntry keeps fields that equal their defaults, so the model sees them" {
            jsonEntry(Order("A-104")) shouldBe json("""{"id":"A-104","status":"open","items":[]}""")
        }

        "jsonEntry rejects a value that isn't @Serializable" {
            val e = shouldThrow<JevValidationException> { jsonEntry(StringBuilder("x")) }
            e.message shouldContain "@Serializable"
        }

        "jsonOf converts primitive arrays element by element" {
            jsonOf(intArrayOf(1, 2)) shouldBe json("[1,2]")
            jsonOf(longArrayOf(3L)) shouldBe json("[3]")
            jsonOf(shortArrayOf(4)) shouldBe json("[4]")
            jsonOf(byteArrayOf(5)) shouldBe json("[5]")
            jsonOf(doubleArrayOf(1.5)) shouldBe json("[1.5]")
            jsonOf(floatArrayOf(2.5f)) shouldBe json("[2.5]")
            jsonOf(booleanArrayOf(true, false)) shouldBe json("[true,false]")
            entry("scores" to intArrayOf(7, 9)) shouldBe json("""{"scores":[7,9]}""")
        }

        "a NaN in a primitive array is caught like any other" {
            shouldThrow<JevValidationException> { jsonOf(doubleArrayOf(1.0, Double.NaN)) }
                .message shouldContain "NaN"
        }

        // A serializer of the caller's own can throw anything. A SerializationException becomes a
        // JevValidationException, and anything else reaches the caller as thrown, as in 0.4.0 and 0.4.2.
        // kotlinx.serialization 1.12.0 wrapped almost every exception in a JsonException, so 0.4.1 reported both
        // as JevValidationException; these cases catch the next version that changes it either way.
        "a caller's serializer throwing a SerializationException fails jsonEntry with JevValidationException" {
            val failure = SerializationException("no refunds after 30 days")
            val e = shouldThrow<JevValidationException> { jsonEntry(Refused(failure)) }
            e.cause shouldBeSameInstanceAs failure
            e.message shouldContain "Refused"
            e.message shouldContain "no refunds after 30 days"
        }

        "a caller's serializer throwing anything else fails jsonEntry with that exception, as thrown" {
            val failure = IllegalArgumentException("amount must be positive")
            shouldThrow<IllegalArgumentException> { jsonEntry(Refused(failure)) } shouldBeSameInstanceAs failure
        }

        // On Linux and Windows a bare IllegalStateException is how the engine reports a refused connection, and
        // is retried. One from the caller's serializer must not be: the state is encoded before any request.
        "a @Serializable state whose serializer throws fails before any request is sent" {
            val jev = triageJev()
            val failure = IllegalStateException("ledger is locked")
            val thrown = shouldThrow<IllegalStateException> { jev.client.ask(Triage, state = Refused(failure)) }
            thrown shouldBeSameInstanceAs failure
            jev.requests.shouldBeEmpty()
            jev.delays.shouldBeEmpty()
        }
    }
}

/** A value whose serializer, as a caller might write one, throws [failure] instead of encoding it. */
@Serializable(with = RefusingSerializer::class)
private class Refused(
    val failure: Throwable,
)

private object RefusingSerializer : KSerializer<Refused> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.pambrose.jev4k.Refused", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: Refused,
    ): Unit = throw value.failure

    override fun deserialize(decoder: Decoder): Refused = error("Refused is only ever encoded")
}
