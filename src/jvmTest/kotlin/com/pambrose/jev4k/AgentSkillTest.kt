package com.pambrose.jev4k

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldMatch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

// The plugin's skill is what a user's coding assistant reads to write code with jev4k, and copies code from, so what
// it shows has to be what jev4k ships. Each of its code blocks is a section of an example the build compiles or tests,
// named in the comment above the block, as the docs site's pages include them; its links to the site and to its own
// files reach a page and the section they name; its front matter is within the Agent Skills format's limits; and the
// marketplace lists the plugin, whose manifest names it as the skill is named, at the release the docs' dependency
// blocks name. That is the last release, not gradle.properties' version, which moves to the next one while it's
// developed.
class AgentSkillTest : StringSpec() {
    // A fenced code block of a skill file, with the snippet the comment on the line above it names, if any.
    private class CodeBlock(
        val location: String,
        val source: String?,
        val code: String,
    )

    private fun readJson(path: String): JsonObject = json(File(path).readText()).jsonObject

    private fun JsonObject.string(key: String): String? = get(key)?.jsonPrimitive?.content

    // Each fenced code block in [file], which the skill writes unindented.
    private fun codeBlocks(file: File): List<CodeBlock> {
        val lines = file.readLines()
        val blocks = mutableListOf<CodeBlock>()
        var index = 0
        while (index < lines.size) {
            if (lines[index].startsWith(SitePages.FENCE)) {
                val end = (index + 1 until lines.size).firstOrNull { lines[it] == SitePages.FENCE } ?: lines.size
                val source = lines.getOrNull(index - 1)?.let { SNIPPET_COMMENT.matchEntire(it)?.groupValues?.get(1) }
                val code = lines.subList(index + 1, end).joinToString("\n")
                blocks += CodeBlock("${file.invariantSeparatorsPath}:${index + 1}", source, code)
                index = end
            }
            index++
        }
        return blocks
    }

    // The skill's front matter, between the --- lines that open SKILL.md: each field's value. A block scalar's lines
    // (after `>` or `|`, with any chomping or indentation indicator) are joined as YAML joins them, by spaces when
    // folded and newlines when literal, leaving off the final newline a clipped one keeps.
    private fun frontMatter(): Map<String, String> {
        val lines = File(SitePages.SKILL_DIR, SKILL_FILE).readLines()
        lines.first() shouldBe "---"
        val end = lines.drop(1).indexOf("---") + 1
        withClue("$SKILL_FILE's front matter should end with a --- line") { end shouldBeGreaterThan 0 }
        val fields = linkedMapOf<String, String>()
        var key: String? = null
        var separator = " "
        lines.subList(1, end).forEach { line ->
            val field = FIELD.matchEntire(line)
            val current = key
            if (field != null) {
                val (name, value) = field.destructured
                val block = BLOCK_SCALAR.matchEntire(value)
                key = name
                separator = if (block?.value?.startsWith(LITERAL) == true) "\n" else " "
                fields[name] = if (block == null) value else ""
            } else if (current != null) {
                val previous = fields[current].orEmpty()
                fields[current] = if (previous.isEmpty()) line.trim() else "$previous$separator${line.trim()}"
            }
        }
        return fields
    }

    // The release each dependency block of the docs names, by section.
    private val releases: Map<String, String?> by lazy {
        RELEASE_SNIPPETS.associateWith { section ->
            SitePages.snippet("$DEPENDENCY_SNIPPETS:$section")?.let { text ->
                (RELEASE_COORDINATE.find(text) ?: MAVEN_VERSION.find(text))?.groupValues?.get(1)
            }
        }
    }

    init {
        "every code block in the skill should be the section of compiled code the comment above it names" {
            val blocks = SitePages.skillFiles.flatMap(::codeBlocks)
            blocks.shouldNotBeEmpty()

            blocks.filter { it.source == null }.map { it.location }.shouldBeEmpty()
            blocks
                .filterNot { block -> block.source?.let(SitePages::snippet)?.trimIndent() == block.code.trimIndent() }
                .map { "${it.location}: not ${it.source} as it is" }
                .shouldBeEmpty()
        }

        "every link the skill makes to the docs site should reach a page it has, and the section it names" {
            val texts = SitePages.skillFiles.associateWith { it.readText() }
            texts.values.flatMap(SitePages::siteLinks).shouldNotBeEmpty()

            texts.flatMap { (file, text) -> SitePages.deadSiteLinks(text).map { "${file.name}: $it" } }.shouldBeEmpty()
        }

        "every link the skill makes to a file of its own should reach the file, and the section it names" {
            val links = SitePages.skillFiles.flatMap { file -> LOCAL_LINK.findAll(file.readText()).map { file to it } }
            links.shouldNotBeEmpty()

            links
                .filterNot { (file, link) ->
                    SitePages.hasSection(File(file.parentFile, link.groupValues[1]), link.groupValues[2])
                }.map { (file, link) -> "${file.name}: ${link.value}" }
                .shouldBeEmpty()
        }

        // The Agent Skills format's limits: a name that's the skill's directory's, of lowercase words, a description an
        // assistant reads to decide when to use the skill, and a SKILL.md short enough to read whole.
        "the skill's front matter should name it as its directory is, within the format's limits" {
            val front = frontMatter()
            val name = front["name"].orEmpty()
            name shouldBe File(SitePages.SKILL_DIR).name
            name shouldMatch SKILL_NAME
            name.length shouldBeLessThanOrEqual MAX_NAME_LENGTH

            val description = front["description"].orEmpty()
            description shouldNotBe ""
            description.length shouldBeLessThanOrEqual MAX_DESCRIPTION_LENGTH
            File(SitePages.SKILL_DIR, SKILL_FILE).readLines().size shouldBeLessThanOrEqual MAX_SKILL_LINES
        }

        "the marketplace should list the plugin, whose manifest names it as the skill, at the release the docs give" {
            val manifest = readJson(PLUGIN_MANIFEST)
            val name = manifest.string("name")
            name shouldBe File(SitePages.SKILL_DIR).name

            val entry =
                readJson(MARKETPLACE)["plugins"]
                    ?.jsonArray
                    ?.map { it.jsonObject }
                    ?.singleOrNull { it.string("name") == name }
            entry shouldNotBe null
            File(entry?.string("source").orEmpty()).canonicalFile shouldBe File(SitePages.PLUGIN_DIR).canonicalFile

            val release = releases.values.first()
            release shouldNotBe null
            manifest.string("version") shouldBe release
        }

        // The release checklist bumps these dependency blocks and the plugin's version together, so a release that
        // misses one of them fails here or in the spec above.
        "every dependency block the docs and the skill show should name the same release" {
            releases.filterValues { it == null }.keys.shouldBeEmpty()
            releases.values.distinct().shouldHaveSize(1)
        }
    }

    companion object {
        private const val SKILL_FILE = "SKILL.md"
        private const val PLUGIN_MANIFEST = "${SitePages.PLUGIN_DIR}/.claude-plugin/plugin.json"
        private const val MARKETPLACE = ".claude-plugin/marketplace.json"
        private const val DEPENDENCY_SNIPPETS = "GettingStarted.txt"
        private const val LITERAL = "|"
        private const val MAX_NAME_LENGTH = 64
        private const val MAX_DESCRIPTION_LENGTH = 1024
        private const val MAX_SKILL_LINES = 500

        // The comment that names a code block's snippet: <!-- snippet: GettingStarted.txt:dependency-gradle -->
        private val SNIPPET_COMMENT = Regex("""<!-- snippet: (\S+:[a-z0-9-]+) -->""")

        // A link to a Markdown file of the skill's, perhaps to a section of it: references/testing.md#answers
        private val LOCAL_LINK = Regex("""]\((?!https?:)([^)#\s]+\.md)(?:#([A-Za-z0-9_-]+))?\)""")
        private val FIELD = Regex("""^([a-z-]+):\s*(.*)$""")

        // A block scalar's header: `>` (folded) or `|` (literal), then a chomping indicator and an indentation one, in
        // either order: >-, |+, >2, |-2.
        private val BLOCK_SCALAR = Regex("""[>|](?:[1-9][+-]?|[+-][1-9]?)?""")
        private val SKILL_NAME = Regex("""[a-z0-9]+(-[a-z0-9]+)*""")

        // The sections of GettingStarted.txt that name the last release, which the release checklist bumps.
        private val RELEASE_SNIPPETS = listOf("dependency-gradle", "dependency-kmp", "dependency-maven", "exclude-cio")
        private val RELEASE_COORDINATE = Regex("""com\.pambrose\.jev4k:jev4k:([0-9][0-9A-Za-z.-]*)"""")
        private val MAVEN_VERSION = Regex("""<artifactId>jev4k-jvm</artifactId>\s*<version>([^<]+)</version>""")
    }
}
