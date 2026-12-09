---
type: llm
focus: {source: file, path: build.gradle.kts}
---

The file is the Gradle build (Kotlin DSL) of a Kotlin JVM service that uses jev4k.

PASS if all of these hold:

- It applies Kotlin's JVM plugin.
- It depends on `com.pambrose.jev4k:jev4k` at a release version (three numbers joined by dots), in the coordinate
  string, in Gradle's map notation, or through a variable in this file.
- It resolves dependencies from Maven Central.
- Any JVM toolchain or target it sets is 17 or newer.

FAIL if any of them doesn't hold, or if it depends on `com.pambrose:jev4k`.
