---
type: llm
focus: {source: file, path: src/test/kotlin/com/example/EmailClassifierTest.kt}
---

The file is a unit test of a Kotlin `EmailClassifier` that uses jev4k, a client for TypeSafe's Jev model, through its
`JevApi` interface, with a typed query whose Choice takes its options from the enum `EmailKind`.

PASS if all of these hold:

- It never calls the live API and needs no API key: it passes the classifier a MockK mock of `JevApi` (or another fake
  implementation) whose `evaluate` returns results built with jev4k's `jevResult`.
- It checks a confident answer, which `classify` returns as the kind, and an unsure one, for which it returns null.
- The canned JSON names each option by the key jev4k sends for it, the enum constant's name (such as
  `REFUND_REQUEST`) unless the enum overrides `optionKey`, and gives the probabilities the classifier reads.

FAIL if any of them doesn't hold.
