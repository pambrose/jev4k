package com.pambrose.jev4k

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import java.io.File

// The cases `make llm-evals` runs with the jev4k skill and without it, under the plugin's evals/. Each has a prompt,
// a judge, and the indicator that the skill fired, and each grader is of a type `claude plugin eval` runs. A prompt
// reads as a user's request, so it names no coordinate, API name, page of the docs site, or the skill: any of them
// would tell the run without the skill what the skill would have. A grader names no release, which would go stale and
// fail correct work on the next one.
class LlmEvalCasesTest : StringSpec() {
    // Each case's directory: every directory under evals/ but the results `claude plugin eval` writes there.
    private val caseDirs by lazy {
        File(EVALS_DIR).listFiles().orEmpty().filter { it.isDirectory && it.name != RESULTS }.sortedBy { it.name }
    }

    // jev4k's public types whose names have more than one word, from the ABI dump: JevClient, RetryPolicy, NoulAnswer.
    // A one-word name, such as Question, is plain English in a prompt.
    private val apiTypes by lazy {
        val names =
            API_TYPE
                .findAll(File(API_DUMP).readText())
                .map { it.groupValues[1] }
                .filter { COMPOUND_NAME.matches(it) && !it.endsWith(FACADE) }
                .toSortedSet()
        Regex("""\b(?:${names.joinToString("|")})\b""")
    }

    private fun graders(case: File): List<File> =
        case.resolve("graders").listFiles().orEmpty().filter { it.extension == "md" }.sortedBy { it.name }

    private fun type(grader: File): String? = GRADER_TYPE.find(grader.readText())?.groupValues?.get(1)

    // The skill indicator: a tool_used grader for the Skill tool, not any grader that mentions it.
    private fun isSkillIndicator(grader: File): Boolean =
        type(grader) == "tool_used" && SKILL_TOOL.containsMatchIn(grader.readText())

    private fun label(grader: File): String = "${grader.parentFile.parentFile.name}/${grader.name}"

    init {
        "every case should have a prompt, a judge, and the skill indicator" {
            caseDirs.shouldNotBeEmpty()
            caseDirs
                .filterNot { dir ->
                    dir.resolve("prompt.md").isFile &&
                        graders(dir).any { type(it) == "llm" } &&
                        graders(dir).any(::isSkillIndicator)
                }.map { it.name }
                .shouldBeEmpty()
        }

        "every grader should be of a type claude plugin eval runs" {
            caseDirs.flatMap(::graders).filterNot { type(it) in GRADER_TYPES }.map(::label).shouldBeEmpty()
        }

        "no prompt should give the answer away" {
            caseDirs
                .flatMap { case ->
                    val prompt = case.resolve("prompt.md").readText().substringAfter("\n---\n")
                    (GIVEAWAYS + apiTypes).mapNotNull { it.find(prompt) }.map { "${case.name}: ${it.value}" }
                }.shouldBeEmpty()
        }

        "no grader should name a release" {
            caseDirs
                .flatMap(::graders)
                .filter { SitePages.VERSION.containsMatchIn(it.readText()) }
                .map(::label)
                .shouldBeEmpty()
        }
    }

    companion object {
        private const val EVALS_DIR = "${SitePages.PLUGIN_DIR}/evals"
        private const val RESULTS = "results"
        private const val API_DUMP = "api/jev4k.api"
        private const val FACADE = "Kt"
        private val GRADER_TYPE = Regex("""(?m)^type:\s*(\S+)""")
        private val SKILL_TOOL = Regex("""(?m)^tool:\s*Skill\s*$""")
        private val GRADER_TYPES = setOf("file_exists", "regex", "llm", "baseline", "tool_used", "tool_order")

        // A public class or interface of jev4k's package in the JVM ABI dump, and a name of more than one word.
        private val API_TYPE = Regex("""(?m)^public .*?\b(?:class|interface) com/pambrose/jev4k/(\w+)""")
        private val COMPOUND_NAME = Regex("""[A-Z][a-z0-9]+[A-Z]\w*""")

        // The docs site and its LLM index, the artifacts' group and the Maven artifact, the skill, jev4k's functions
        // that no type name covers, its environment variables, and the question types' names, which the skill teaches.
        private val GIVEAWAYS: List<Regex> =
            listOf(
                Regex("""jev4k\.com""", RegexOption.IGNORE_CASE),
                Regex("""llms\.txt""", RegexOption.IGNORE_CASE),
                Regex("""com\.pambrose""", RegexOption.IGNORE_CASE),
                Regex("""jev4k-jvm""", RegexOption.IGNORE_CASE),
                Regex("""\bskill\b""", RegexOption.IGNORE_CASE),
                Regex("""\b(?:jevResult|jevApiException|topProbability|getBlocking)\b"""),
                Regex("""\bTYPESAFE_\w+"""),
                Regex("""\b(?:Noul|Choice|Score|Box)\b"""),
            )
    }
}
