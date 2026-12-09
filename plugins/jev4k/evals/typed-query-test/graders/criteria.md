---
type: llm
focus: {source: file, path: src/main/kotlin/com/example/EmailKind.kt}
---

The file is the source of a Kotlin email classifier that uses jev4k, a client for TypeSafe's Jev model, with a typed
query: an object extending `JevQuery` that declares a Choice from an enum of four kinds of email.

PASS if all of these hold:

- The enum's constants are UPPER_CASE and cover order status, refund request, product question and spam.
- The object declares the Choice once, as `val … by choice<EmailKind>("…")`.
- `EmailClassifier` takes a `JevApi` (or a `JevClient`) and calls `ask` with the object, reading the answer through the
  object's property.
- `classify` returns null when the chosen kind's probability is below a threshold: the answer's `topProbability`, or
  its `probabilities` entry for the chosen option. Its `confidence` isn't that probability.
- A failed call reaches the caller as an exception rather than a null.

FAIL if any of them doesn't hold.
