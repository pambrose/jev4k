package com.pambrose.jev4k

import com.pambrose.jev4k.internal.JevJson
import com.pambrose.jev4k.internal.sendProblem
import com.pambrose.jev4k.internal.WireQuestion
import com.pambrose.jev4k.internal.enumTypeName
import com.pambrose.jev4k.internal.toWire
import com.pambrose.jev4k.internal.readOnlyList
import com.pambrose.jev4k.internal.readOnlyMap
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.reflect.KProperty

/** Most options a Choice may offer. */
const val MAX_CHOICE_OPTIONS = 255

/** Fewest levels a Score may have. */
const val MIN_SCORE_LEVELS = 2

/** Most levels a Score may have. */
const val MAX_SCORE_LEVELS = 10

/**
 * What one question asks, independent of its id: instructions plus criteria, each arbitrary JSON
 * (usually a string). Named after the TypeSafe JS SDK's `Question` / `NoulQuestion` / `ChoiceQuestion`
 * / `ScoreQuestion`. A [QuestionRef] pairs one with an id.
 *
 * As with [Answer], new subtypes may be added in a minor release when TypeSafe adds a kind of question, so a Kotlin
 * `when` or a Java pattern `switch` over [Question] that must keep compiling across upgrades should end in an `else`
 * (in Java, `default`) branch.
 */
sealed interface Question {
    val instructions: JsonElement
}

/**
 * A yes/no question; [whenTrue][NoulQuestion.whenTrue] and [whenFalse][NoulQuestion.whenFalse] optionally
 * define what yes and no mean.
 */
data class NoulQuestion(
    override val instructions: JsonElement,
    val whenTrue: JsonElement? = null,
    val whenFalse: JsonElement? = null,
) : Question

/** Pick one of [options][ChoiceQuestion.options], in order; a [JsonNull] description sends the option undescribed. */
data class ChoiceQuestion(
    override val instructions: JsonElement,
    val options: Map<String, JsonElement>,
) : Question

/** Rate along ordered [levels][ScoreQuestion.levels]; a level's number is its index. */
data class ScoreQuestion(
    override val instructions: JsonElement,
    val levels: List<JsonElement>,
) : Question

/**
 * Find one thing in an image: the answer is a [BoxAnswer], the box around it. Box takes no criteria, and needs an
 * image attached to the request. It always returns a box, even for a target that isn't there, so ask a Noul too.
 * Box needs Jev 1.14 or later, such as `jev-latest` or `jev-1.16.0`.
 */
@ExperimentalJevImages
data class BoxQuestion(
    override val instructions: JsonElement,
) : Question

/**
 * A handle to one question. The same handle reads its typed answer back from a [JevResult], and it
 * can be used as a property delegate so `val urgent by noul(...)` works in a [JevQuery].
 */
class QuestionRef<out A : Answer> internal constructor(
    val id: String,
    val question: Question,
    internal val decode: (Answer) -> A,
    /**
     * Problems noticed while the question was being built. They are carried rather than thrown, so that a
     * question declared as a property delegate fails when its [QuestionSet] is validated, with everything else
     * that is wrong with it, instead of from a class initializer.
     */
    internal val problems: List<String> = emptyList(),
    /**
     * False for a stand-in for a question that couldn't be built ([failedQuestionRef]). Only its [problems] are
     * reported; checking the stand-in's own question would just add noise.
     */
    internal val complete: Boolean = true,
) {
    operator fun getValue(
        thisRef: Any?,
        property: KProperty<*>,
    ): QuestionRef<A> = this

    override fun toString(): String = "QuestionRef(id=$id, question=$question)"
}

/** An ordered, validated set of questions: everything one request asks about a single state. */
class QuestionSet internal constructor(
    questions: List<QuestionRef<*>>,
    images: List<JevImage> = emptyList(),
) : Iterable<QuestionRef<*>> {
    private val questions: List<QuestionRef<*>> = questions.readOnlyList()

    /**
     * The images attached to these questions, each once, in the order they were attached. An instance attached twice,
     * or a second instance with the same reference and the same bytes, is kept only the first time. They are sent with
     * every request that asks this set.
     */
    @ExperimentalJevImages
    val images: List<JevImage> = images.distinctImages().readOnlyList()

    init {
        val problems = validate(this.questions, this.images)
        if (problems.isNotEmpty()) throw JevValidationException(problems)
    }

    // Declared after the init block on purpose: initializers and init blocks run in declaration order, so
    // validation has already rejected duplicate ids by the time this map is built.
    private val byId: Map<String, QuestionRef<*>> = this.questions.associateBy { it.id }

    // this.questions, the copy: a bare `questions` here would read the constructor parameter, the caller's list.
    val ids: List<String> = this.questions.map { it.id }.readOnlyList()

    val size: Int get() = questions.size

    operator fun get(id: String): QuestionRef<*>? = byId[id]

    /** True if this exact handle (not just its id) belongs to the set. */
    operator fun contains(question: QuestionRef<*>): Boolean = byId[question.id] === question

    override fun iterator(): Iterator<QuestionRef<*>> = questions.iterator()

    /** The ids and the number of images, so one set can be told from another in a log or a mock's failure message. */
    override fun toString(): String = "QuestionSet(ids=$ids, images=${images.size})"

    /**
     * The `questions` object exactly as it is sent, e.g. for logging or cache keys. Key a cache on its text,
     * `toJson().toString()`: the object compares as a map, which ignores order, while a Choice's option order is part
     * of the question. It holds the references of attached [images][QuestionSet.images], not their bytes, so a key for
     * a set with images must cover each image's bytes too ([JevImage.copyBytes]). A generated reference is new for
     * every instance, so it makes the key unique even for identical bytes.
     */
    fun toJson(): JsonObject =
        JevJson.encodeToJsonElement(MapSerializer(String.serializer(), WireQuestion.serializer()), toWire()).jsonObject
}

internal val Question.typeName: String
    get() = when (this) {
        is NoulQuestion -> "noul"
        is ChoiceQuestion -> "choice"
        is ScoreQuestion -> "score"
        is BoxQuestion -> "box"
    }

/** Anything that can't state a question: null, a number or boolean, a blank string, an empty object or array. */
private fun JsonElement.isEmptyEntry(): Boolean =
    when (this) {
        // JsonNull is a JsonPrimitive that isn't a string.
        is JsonPrimitive -> !isString || content.isBlank()

        is JsonObject -> isEmpty()

        is JsonArray -> isEmpty()
    }

/**
 * Why this criteria value isn't one the API takes: it types each one as text, an object or an array, and a Choice
 * option may also be null.
 */
private fun JsonElement.criteriaTypeProblem(
    name: String,
    question: Question,
): String? =
    when {
        this !is JsonPrimitive || isString -> null
        question !is ChoiceQuestion -> "$name must be text, a JSON object or a JSON array"
        this is JsonNull -> null
        else -> "$name must be text, a JSON object, a JSON array or null"
    }

private const val INSTRUCTIONS_REQUIRED =
    "instructions must be non-blank text or a non-empty JSON object or array; question ids are never sent to the " +
        "model, so the instructions must state the full question"

internal fun validate(
    questions: List<QuestionRef<*>>,
    images: List<JevImage> = emptyList(),
): List<String> =
    buildList {
        if (questions.isEmpty()) add("A request needs at least one question")
        val seen = mutableSetOf<String>()
        for (ref in questions) {
            when {
                ref.id.isBlank() -> add("Question ids must not be blank")
                !seen.add(ref.id) -> add("Duplicate question id '${ref.id}'")
            }
            ref.problems.forEach { add("question '${ref.id}': $it") }
            if (ref.complete) addAll(validate(ref.id, ref.question))
        }
        addAll(imageDefinitionProblems(images))
    }

private fun validate(
    id: String,
    question: Question,
): List<String> =
    buildList {
        if (question.instructions.isEmptyEntry()) add("question '$id': $INSTRUCTIONS_REQUIRED")
        // Every entry after the first, the instructions checked above, is a criteria value.
        question.sentEntries().forEachIndexed { index, (name, entry) ->
            val problem = entry.sendProblem(name) ?: entry.takeIf { index > 0 }?.criteriaTypeProblem(name, question)
            problem?.let { add("question '$id': $it") }
        }
        when (question) {
            is NoulQuestion -> {
                // Noul criteria are optional; nothing else to check.
            }

            is ChoiceQuestion -> {
                if (question.options.size !in 1..MAX_CHOICE_OPTIONS) {
                    add("question '$id': a Choice needs 1..$MAX_CHOICE_OPTIONS options (got ${question.options.size})")
                }
                if (question.options.keys.any { it.isBlank() }) {
                    add("question '$id': Choice option keys must not be blank")
                }
            }

            is ScoreQuestion -> {
                if (question.levels.size !in MIN_SCORE_LEVELS..MAX_SCORE_LEVELS) {
                    val range = "$MIN_SCORE_LEVELS..$MAX_SCORE_LEVELS"
                    add("question '$id': a Score needs $range levels (got ${question.levels.size})")
                }
            }

            is BoxQuestion -> {
                // Box takes no criteria; its instructions were checked above.
            }
        }
    }

/** Every JSON entry a question sends, each named as a validation message refers to it. */
internal fun Question.sentEntries(): List<Pair<String, JsonElement>> =
    listOf("instructions" to instructions) +
        when (this) {
            is NoulQuestion -> listOfNotNull(whenTrue?.let { "whenTrue" to it }, whenFalse?.let { "whenFalse" to it })
            is ChoiceQuestion -> options.map { (key, entry) -> "option '$key'" to entry }
            is ScoreQuestion -> levels.mapIndexed { index, entry -> "level $index" to entry }
            is BoxQuestion -> emptyList()
        }

/**
 * A stand-in for a question whose building threw a [JevValidationException], carrying its [problems] to the set's
 * validation. It is never sent: a set holding it doesn't validate.
 */
internal fun failedQuestionRef(
    id: String,
    problems: List<String>,
): QuestionRef<Nothing> =
    QuestionRef(id, NoulQuestion(JsonNull), { error("question '$id' could not be built") }, problems, complete = false)

internal fun noulRef(
    id: String,
    instructions: JsonElement,
    criteria: (NoulBuilder.() -> Unit)?,
): QuestionRef<NoulAnswer> {
    val builder = NoulBuilder().apply { criteria?.invoke(this) }
    return QuestionRef(id, NoulQuestion(instructions, builder.trueEntry, builder.falseEntry), ::decodeNoul)
}

internal fun choiceRef(
    id: String,
    instructions: JsonElement,
    options: ChoiceBuilder.() -> Unit,
): QuestionRef<ChoiceAnswer<String>> {
    val builder = ChoiceBuilder().apply(options)
    return QuestionRef(
        id = id,
        question = ChoiceQuestion(instructions, builder.options.readOnlyMap()),
        decode = ::decodeChoice,
        problems = builder.duplicates.map { "duplicate Choice option '$it'" },
    )
}

internal fun scoreRef(
    id: String,
    instructions: JsonElement,
    levels: ScoreBuilder.() -> Unit,
): QuestionRef<ScoreAnswer> =
    QuestionRef(id, ScoreQuestion(instructions, ScoreBuilder().apply(levels).levels.readOnlyList()), ::decodeScore)

internal fun boxRef(
    id: String,
    instructions: JsonElement,
): QuestionRef<BoxAnswer> = QuestionRef(id, BoxQuestion(instructions), ::decodeBox)

@PublishedApi
internal fun <E : Enum<E>> enumChoiceRef(
    id: String,
    instructions: JsonElement,
    constants: List<E>,
): QuestionRef<ChoiceAnswer<E>> {
    val byKey = LinkedHashMap<String, E>()
    val options = LinkedHashMap<String, JsonElement>()
    val problems = mutableListOf<String>()
    for (constant in constants) {
        val key = enumOptionKey(constant)
        if (byKey.put(key, constant) != null) {
            // Off the JVM, a constant with a body has a class of its own and may have no simple name to report.
            val inEnum = constant.enumTypeName()?.let { " in enum $it" }.orEmpty()
            problems += "duplicate Choice option '$key'$inEnum"
        }
        options[key] = (constant as? JevOption)?.entry ?: JsonNull
    }
    return QuestionRef(
        id = id,
        question = ChoiceQuestion(instructions, options),
        decode = { decodeEnumChoice(it, byKey) },
        problems = problems,
    )
}
