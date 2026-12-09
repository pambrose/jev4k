---
max_turns: 40
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Write, Edit, Skill, WebFetch, WebSearch]
---

Our warehouse app is Kotlin on the JVM, built with Gradle's Kotlin DSL. Using TypeSafe's Jev through the jev4k library,
write `src/main/kotlin/com/example/Forklift.kt` with `suspend fun findForklift(photo: java.nio.file.Path): Rect?`. It
returns where the forklift is in a JPEG photo, as fractions of the image's width and height, in
`data class Rect(val left: Double, val top: Double, val right: Double, val bottom: Double)`, or null when the photo
has no forklift in it. The API key is in the environment. Write `build.gradle.kts` too, starting from an empty
directory.
