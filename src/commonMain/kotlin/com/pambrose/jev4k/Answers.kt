package com.pambrose.jev4k

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.roundToInt

/**
 * A typed answer to one question.
 *
 * New subtypes may be added in a minor release when TypeSafe adds a kind of question, and [UnknownAnswer] holds any
 * answer of a type this version doesn't know. A Kotlin `when` or a Java pattern `switch` over [Answer] that must keep
 * compiling across upgrades should therefore end in an `else` (in Java, `default`) branch.
 */
sealed interface Answer

/**
 * The answer to a Noul: [noul][NoulAnswer.noul] is the probability, from 0 to 1, that the answer is
 * yes. Nouls have no confidence.
 */
data class NoulAnswer(
    val noul: Double,
) : Answer {
    /** True when the probability of yes exceeds [threshold]. */
    fun isTrue(threshold: Double = 0.5): Boolean = noul > threshold

    /**
     * Splits the probability into no / uncertain / yes, e.g. to send the uncertain middle to a person.
     * The defaults are the TypeSafe cookbook's illustrative band; tune them on your own data.
     */
    fun band(
        no: Double = 0.30,
        yes: Double = 0.70,
    ): NoulBand =
        when {
            noul < no -> NoulBand.NO
            noul > yes -> NoulBand.YES
            else -> NoulBand.UNCERTAIN
        }
}

enum class NoulBand { NO, UNCERTAIN, YES }

/**
 * The answer to a Choice: the highest-probability option, the probability of every option, and a
 * [confidence][ChoiceAnswer.confidence] from 0 to 1. Confidence is not the winner's probability, but it depends on
 * nothing else: it rescales that probability so that an even split across the options is 0 and certainty is 1. A
 * close runner-up therefore shows only in [probabilities][ChoiceAnswer.probabilities]; compare the top two entries of
 * [ranked][ChoiceAnswer.ranked] to catch a near-tie.
 *
 * The API sends the probability of every option. A body without `probabilities`, such as a hand-written test body,
 * leaves the map empty, so [topProbability][ChoiceAnswer.topProbability] reads 0.0 and a gate on it never passes.
 */
data class ChoiceAnswer<K : Any>(
    val choice: K,
    val probabilities: Map<K, Double>,
    val confidence: Double,
) : Answer {
    /**
     * The largest probability of any option: the probability that [choice] is right, which is what to gate a decision
     * on. 0.0 when [probabilities] is empty.
     */
    val topProbability: Double get() = probabilities.values.maxOrNull() ?: 0.0

    /** The probability of [option], or 0.0 when [probabilities] has none for it. */
    fun probability(option: K): Double = probabilities[option] ?: 0.0

    /** Options from most to least likely; empty when [probabilities] is. */
    fun ranked(): List<Pair<K, Double>> = probabilities.entries.sortedByDescending { it.value }.map { it.toPair() }
}

/**
 * The answer to a Score: [score][ScoreAnswer.score] is the probability-weighted level (`Σ level × p`),
 * so it can fall between levels. [probabilities][ScoreAnswer.probabilities] and
 * [legend][ScoreAnswer.legend] are keyed by level number; the legend holds the level entries that
 * were sent. [levelCount][ScoreAnswer.levelCount] is the number of levels asked about.
 */
data class ScoreAnswer(
    val score: Double,
    val probabilities: Map<Int, Double>,
    val legend: Map<Int, JsonElement>,
    val confidence: Double,
    val levelCount: Int,
) : Answer {
    /**
     * [score][ScoreAnswer.score] scaled to 0..1 by the top level number, so Scores with different level counts can be
     * weighted together.
     */
    val normalized: Double get() = if (levelCount > 1) score / (levelCount - 1) else 0.0

    /** [score][ScoreAnswer.score] rounded to the nearest level. */
    val nearestLevel: Int get() = score.roundToInt().coerceIn(0, maxOf(levelCount - 1, 0))

    /** The level with the highest probability, or [nearestLevel] when no probabilities were returned. */
    val mostLikelyLevel: Int get() = probabilities.maxByOrNull { it.value }?.key ?: nearestLevel

    /** The level's description when it was sent as plain text, otherwise null. */
    fun legendText(level: Int): String? = (legend[level] as? JsonPrimitive)?.takeIf { it.isString }?.content
}

/**
 * Where a Box found its target. Each edge is a fraction, from 0 to 1, of the image's height
 * ([top][BoundingBox.top], [bottom][BoundingBox.bottom]) or width ([left][BoundingBox.left],
 * [right][BoundingBox.right]), measured from the top-left corner, so the same box fits the image at any size.
 */
@ExperimentalJevImages
data class BoundingBox(
    val top: Double,
    val bottom: Double,
    val left: Double,
    val right: Double,
)

/**
 * The answer to a Box: the [box][BoxAnswer.box] around the target, and a [confidence][BoxAnswer.confidence] from 0
 * to 1, or null when the API reports none. A Box always answers with a box, even when the target isn't in the image.
 */
@ExperimentalJevImages
data class BoxAnswer(
    val box: BoundingBox,
    val confidence: Double?,
) : Answer

/**
 * An answer of a type this version of jev4k doesn't know; [raw][UnknownAnswer.raw] is the answer
 * object as received.
 */
data class UnknownAnswer(
    val type: String?,
    val raw: JsonObject,
) : Answer

/** Token counts reported by the API; either may be absent. */
data class Usage(
    val inputTokens: Long?,
    val outputTokens: Long?,
)

/** One entry from `GET /v1/models`. */
data class ModelInfo(
    val name: String,
    val description: String?,
    val releaseDate: String?,
)

/**
 * What `GET /v1/models` returned: the models, in the server's order, as a `List<ModelInfo>`, plus the call's
 * [requestId][ModelList.requestId] (the `x-typesafe-request-id` header). It equals any list holding the same models,
 * whatever its request id, so a test can compare it with `listOf(...)`.
 */
class ModelList(
    private val models: List<ModelInfo>,
    val requestId: String? = null,
) : List<ModelInfo> by models {
    override fun equals(other: Any?): Boolean = models == other

    override fun hashCode(): Int = models.hashCode()

    override fun toString(): String = models.toString()
}

/**
 * Raised by a question's decoder when the server's answer doesn't fit the question that was asked. [field] locates the
 * problem inside the answer, such as `box.right`, when it lies in one field.
 */
internal class AnswerDecodingException(
    message: String,
    val field: String? = null,
) : RuntimeException(message)

internal val Answer.typeName: String
    get() = when (this) {
        is NoulAnswer -> "noul"
        is ChoiceAnswer<*> -> "choice"
        is ScoreAnswer -> "score"
        is BoxAnswer -> "box"
        is UnknownAnswer -> type ?: "unknown"
    }

private fun mismatch(
    expected: String,
    answer: Answer,
): Nothing = throw AnswerDecodingException("expected a $expected answer but got ${answer.typeName}")

internal fun decodeNoul(answer: Answer): NoulAnswer = answer as? NoulAnswer ?: mismatch("noul", answer)

internal fun decodeScore(answer: Answer): ScoreAnswer = answer as? ScoreAnswer ?: mismatch("score", answer)

internal fun decodeBox(answer: Answer): BoxAnswer {
    val box = answer as? BoxAnswer ?: mismatch("box", answer)
    box.contractProblem()?.let { throw it }
    return box
}

/**
 * What breaks a Box's contract: an edge or the confidence outside 0..1, `left` not less than `right`, or `top` not less
 * than `bottom`. It is checked when the Box is read, not when the response is parsed, so one bad Box leaves the other
 * answers readable.
 */
private fun BoxAnswer.contractProblem(): AnswerDecodingException? {
    val outside =
        listOf("top" to box.top, "bottom" to box.bottom, "left" to box.left, "right" to box.right)
            .firstOrNull { (_, edge) -> edge !in 0.0..1.0 }
    val confidence = confidence
    return when {
        outside != null -> {
            AnswerDecodingException("expected a number from 0 to 1, got ${outside.second}", "box.${outside.first}")
        }

        box.left >= box.right -> {
            AnswerDecodingException("left (${box.left}) must be less than right (${box.right})", "box.left")
        }

        box.top >= box.bottom -> {
            AnswerDecodingException("top (${box.top}) must be less than bottom (${box.bottom})", "box.top")
        }

        confidence != null && confidence !in 0.0..1.0 -> {
            AnswerDecodingException("expected a number from 0 to 1, got $confidence", "confidence")
        }

        else -> {
            null
        }
    }
}

@Suppress("UNCHECKED_CAST")
internal fun decodeChoice(answer: Answer): ChoiceAnswer<String> =
    answer as? ChoiceAnswer<String> ?: mismatch("choice", answer)

/** The option key an enum constant is sent as. */
internal fun enumOptionKey(constant: Enum<*>): String = (constant as? JevOption)?.optionKey ?: constant.name

/** Maps a string-keyed choice onto enum constants, keeping the enum's declaration order. */
internal fun <E : Enum<E>> decodeEnumChoice(
    answer: Answer,
    byKey: Map<String, E>,
): ChoiceAnswer<E> {
    val raw = decodeChoice(answer)
    val choice = byKey[raw.choice]
        ?: throw AnswerDecodingException("unknown option '${raw.choice}'; expected one of ${byKey.keys}")
    val probabilities = byKey.mapNotNull { (key, constant) -> raw.probabilities[key]?.let { constant to it } }
    return ChoiceAnswer(choice, probabilities.toMap(), raw.confidence)
}
