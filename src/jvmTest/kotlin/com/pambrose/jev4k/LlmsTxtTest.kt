package com.pambrose.jev4k

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import java.io.File

// llms.txt is what an LLM reads first about jev4k, and Zensical serves it as it is, so its links are absolute: each
// one to the docs site reaches a page the site has, and the section it names; it links every page; and it holds no
// snippet marker, which only the site's pages have resolved. The block the Using a Coding Agent page gives for an
// app's AGENTS.md is read in the app's repository, pasted under the app's own headings, so its links reach the site's
// pages too, absolutely, and it opens with a section heading, holds no fence, which would end the page's around it,
// and names no version, which would go stale there.
class LlmsTxtTest : StringSpec() {
    private val llms by lazy { File(LLMS_TXT).readText() }

    // The section of CodingAgent.txt the Using a Coding Agent page includes.
    private val codingAgentBlock by lazy {
        checkNotNull(SitePages.snippet(CODING_AGENT_BLOCK)) { "No $CODING_AGENT_BLOCK snippet" }
    }

    init {
        "every link in llms.txt to the docs site should reach a page it has, and the section it names" {
            SitePages.siteLinks(llms).shouldNotBeEmpty()
            SitePages.deadSiteLinks(llms).shouldBeEmpty()
        }

        "llms.txt should link every page of the docs site" {
            val linked = SitePages.siteLinks(llms).map(SitePages::pagePath).toSet()
            SitePages.pages.keys.filterNot { it in linked }.shouldBeEmpty()
        }

        "llms.txt should hold no snippet marker, which the site would serve unresolved" {
            llms shouldNotContain SitePages.SNIPPET_MARKER
        }

        "every link the coding agent block makes to the docs site should reach a page and the section it names" {
            SitePages.siteLinks(codingAgentBlock).shouldNotBeEmpty()
            SitePages.deadSiteLinks(codingAgentBlock).shouldBeEmpty()
        }

        "the coding agent block should nest under a heading, hold no fence, link absolutely, and name no version" {
            val block = codingAgentBlock
            block.lines().first() shouldStartWith "## "
            block.lines().filter { it.trimStart().startsWith(SitePages.FENCE) }.shouldBeEmpty()
            RELATIVE_LINK.findAll(block).map { it.value }.toList().shouldBeEmpty()
            SitePages.VERSION.findAll(block).map { it.value }.toList().shouldBeEmpty()
        }

        // A session with the skill installed uses it, and one without reads llms.txt.
        "the coding agent block should send an agent to the skill when it's installed, and to llms.txt otherwise" {
            codingAgentBlock shouldContain "jev4k skill"
            codingAgentBlock shouldContain "https://jev4k.com/llms.txt"
        }
    }

    companion object {
        private const val LLMS_TXT = "${SitePages.DOCS_DIR}/llms.txt"
        private const val CODING_AGENT_BLOCK = "CodingAgent.txt:agents-md"

        // A Markdown link to anything but a URL, which is dead once the block is pasted into an app's repository.
        private val RELATIVE_LINK = Regex("""]\((?!https://)[^)]*\)""")
    }
}
