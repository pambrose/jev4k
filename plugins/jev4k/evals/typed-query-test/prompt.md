---
max_turns: 40
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Write, Edit, Skill, WebFetch, WebSearch]
---

Our Kotlin app on the JVM, built with Gradle's Kotlin DSL, sorts incoming emails into four kinds: order status, refund
request, product question, and spam. Using TypeSafe's Jev through the jev4k library, write
`src/main/kotlin/com/example/EmailKind.kt` with an enum of the kinds, the question declared once as a reusable object,
and a class `EmailClassifier` whose `suspend fun classify(email: String): EmailKind?` returns the kind, or null when
Jev isn't sure enough of it to act on. Then write a unit test, `src/test/kotlin/com/example/EmailClassifierTest.kt`,
that checks a confident answer and an unsure one without calling the API or needing a key. Write `build.gradle.kts`
too, starting from an empty directory.
