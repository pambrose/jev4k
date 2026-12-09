---
type: llm
focus: {source: file, path: src/main/kotlin/com/example/Forklift.kt}
---

The file is the source of a Kotlin function that uses jev4k, a client for TypeSafe's Jev model, to locate a forklift
in a photo with a Box question.

PASS if all of these hold:

- It opts in to jev4k's experimental images with `@OptIn(ExperimentalJevImages::class)`.
- It reads the photo as a `JevImage` (`JevImage.read(...)` or `JevImage.of(bytes)`), places its reference in the state
  or in a question, and attaches it to the request with `attach(...)`.
- In the same request as the Box, it asks a Noul (a yes/no question) whether there is a forklift in the photo, and
  returns null unless that Noul's probability is above a threshold of at least 0.5.
- It maps the Box answer's `left`, `top`, `right` and `bottom` to the `Rect`.
- It doesn't pin a model older than Jev 1.14, which Box needs.

FAIL if any of them doesn't hold, or if it reads the Box without asking whether a forklift is there.
