---
max_turns: 40
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Write, Edit, Skill, WebFetch, WebSearch]
---

Our support tool is a Kotlin service on the JVM, built with Gradle's Kotlin DSL and no version catalog. Using
TypeSafe's Jev through the jev4k library, write `suspend fun triage(message: String): Triage` in
`src/main/kotlin/com/example/Triage.kt`. It should find out whether a support message is urgent, and which of our three
teams should take it: billing, technical or sales. It returns `data class Triage(val urgent: Boolean?, val team:
String?)`, where `urgent` is null when Jev can't say either way, and `team` is null when Jev isn't sure enough of the
team for us to route the message without a person. The API key is in the environment. Starting from an empty
directory, write `build.gradle.kts` and the source file.
