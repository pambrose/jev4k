package com.pambrose.jev4k

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import java.io.File

// The Compatible Endpoints page gives each endpoint's settings as a bash block of environment variables, which a reader
// pastes into a shell. A line without `export` sets a variable only that shell sees, unless it was exported before, so
// the app would keep an old TYPESAFE_BASE_URL and send the new endpoint's key to it.
class CompatibleEndpointsTest : StringSpec() {
    private val page by lazy { File(PAGE).readText() }

    // The ClientConfig.txt sections the page includes.
    private val envBlocks by lazy { ENV_BLOCK.findAll(page).map { it.groupValues[1] }.toList() }

    init {
        "the Compatible Endpoints page should include environment blocks" {
            envBlocks.shouldNotBeEmpty()
        }

        "every environment block on the Compatible Endpoints page should export each variable it sets" {
            envBlocks
                .flatMap { section ->
                    checkNotNull(SitePages.snippet("ClientConfig.txt:$section")) { "No ClientConfig.txt:$section" }
                        .lines()
                        .filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith("export ") }
                        .map { "$section: $it" }
                }.shouldBeEmpty()
        }
    }

    companion object {
        private const val PAGE = "${SitePages.DOCS_DIR}/client/endpoints.md"
        private val ENV_BLOCK = Regex("""--8<-- "ClientConfig\.txt:([\w-]+)"""")
    }
}
