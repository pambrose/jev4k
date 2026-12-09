package com.pambrose.jev4k

import java.io.File

/**
 * The docs site's pages and snippets, as their sources, for the specs that check what the jev4k skill, `llms.txt` and
 * the coding agent block show and link to: the page a `jev4k.com` URL is built from, the anchors its headings get, the
 * section of an example a snippet names, and the Markdown and version patterns the specs share. The paths are relative
 * to the project directory, where Gradle runs the JVM tests.
 */
internal object SitePages {
    const val SITE_DIR = "website/jev4k"
    const val DOCS_DIR = "$SITE_DIR/docs"
    const val PLUGIN_DIR = "plugins/jev4k"
    const val SKILL_DIR = "$PLUGIN_DIR/skills/jev4k"
    const val FENCE = "```"
    const val SNIPPET_MARKER = "--8<--"

    /** A version number, such as a release's or a dependency's. */
    val VERSION = Regex("""\b\d+\.\d+\.\d+\b""")

    // A link to the docs site, perhaps to a section of a page: https://jev4k.com/queries/images/#box
    private val SITE_LINK = Regex("""https://jev4k\.com/([a-z0-9/-]*)(?:#([A-Za-z0-9_-]+))?""")

    // What the site serves that no page of its docs is: the KDocs, and llms.txt itself.
    private val NOT_PAGES = setOf("kdocs", "llms")

    private val FENCED_BLOCK = Regex("""(?ms)^```.*?^```""")
    private val HEADING = Regex("""^#{2,6} (.+?)(?: \{ #([a-z0-9-]+) })?$""", RegexOption.MULTILINE)
    private val ELEMENT_ID = Regex("""\bid="([A-Za-z0-9_-]+)"""")
    private val SECTION_MARKER = Regex("""--8<-- \[(start|end):""")

    // zensical.toml's pymdownx.snippets base_path, a list of quoted paths relative to the site's directory.
    private val SNIPPET_BASE_PATH = Regex("""(?m)^base_path\s*=\s*\[([^\]]*)]""")
    private val QUOTED = Regex(""""([^"]*)"""")

    // Python-Markdown's slugify, which Zensical uses: drop what isn't a word character, a space or a hyphen, then join
    // the words with single hyphens.
    private val PUNCTUATION = Regex("""[^\w\s-]""")
    private val SEPARATORS = Regex("""[-\s]+""")

    /** The skill's Markdown files: SKILL.md and its references. */
    val skillFiles: List<File> by lazy { markdownFiles(File(SKILL_DIR)) }

    /**
     * Each page's Markdown file by its path on the site, as a link names it: `queries/inline/` for
     * `queries/inline.md`, `questions/` for `questions/index.md`, and `""` for the home page.
     */
    val pages: Map<String, File> by lazy {
        val root = File(DOCS_DIR)
        markdownFiles(root).associateBy { file ->
            val path = file.relativeTo(root).invariantSeparatorsPath.removeSuffix(".md")
            pagePath(if (file.name == "index.md") path.removeSuffix("index") else path)
        }
    }

    // Where the file a snippet names is found, in order, as the site's snippets extension looks for it.
    private val snippetBases: List<File> by lazy {
        val paths = SNIPPET_BASE_PATH.find(File(SITE_DIR, "zensical.toml").readText())?.groupValues?.get(1).orEmpty()
        QUOTED.findAll(paths).map { File(SITE_DIR, it.groupValues[1]) }.toList()
    }

    /** The links [text] makes to pages of the docs site, leaving out the KDocs and `llms.txt`, which no page builds. */
    fun siteLinks(text: String): List<MatchResult> =
        SITE_LINK.findAll(text).filter { it.groupValues[1].substringBefore('/') !in NOT_PAGES }.toList()

    /** The page a [siteLinks] match names, as a key of [pages]. */
    fun pagePath(link: MatchResult): String = pagePath(link.groupValues[1])

    /** Each of the [siteLinks] in [text] that reaches no page the site has, or not the section it names. */
    fun deadSiteLinks(text: String): List<String> =
        siteLinks(text)
            .filterNot { link -> pages[pagePath(link)]?.let { hasSection(it, link.groupValues[2]) } ?: false }
            .map { it.value }

    /** Whether [file] is there and has the section [anchor] names, by a heading or an element's id, if it names one. */
    fun hasSection(
        file: File,
        anchor: String,
    ): Boolean = file.isFile && (anchor.isEmpty() || anchor in anchors(file.readText()))

    /**
     * The section a snippet names, `file:section`, as the site's snippets extension resolves it: the lines between its
     * start and end markers, without the markers of the sections inside it, in the first snippet base with the file.
     */
    fun snippet(source: String): String? {
        val path = source.substringBeforeLast(':')
        val section = source.substringAfterLast(':')
        val lines = snippetBases.map { File(it, path) }.firstOrNull { it.isFile }?.readLines() ?: return null
        val start = lines.indexOfFirst { "$SNIPPET_MARKER [start:$section]" in it }
        val end = lines.indexOfFirst { "$SNIPPET_MARKER [end:$section]" in it }
        return if (start < 0 || end < start) {
            null
        } else {
            lines.subList(start + 1, end).filterNot { SECTION_MARKER.containsMatchIn(it) }.joinToString("\n")
        }
    }

    // A heading's anchor as the docs site makes one.
    private fun slug(heading: String): String =
        heading.replace(PUNCTUATION, "").trim().lowercase().replace(SEPARATORS, "-")

    // The anchors in a page: each heading's own, as { #name } gives it, or its slug, and each element's id.
    private fun anchors(text: String): Set<String> {
        val prose = text.replace(FENCED_BLOCK, "")
        return HEADING.findAll(prose).map { it.groups[2]?.value ?: slug(it.groupValues[1]) }.toSet() +
            ELEMENT_ID.findAll(prose).map { it.groupValues[1] }
    }

    // A page's path as a link names it, with or without its slashes: the key of [pages].
    private fun pagePath(path: String): String = path.trim('/').let { if (it.isEmpty()) it else "$it/" }

    private fun markdownFiles(dir: File): List<File> =
        dir.walkTopDown().filter { it.isFile && it.extension == "md" }.sortedBy { it.path }.toList()
}
