---
type: llm
focus: {source: file, path: src/main/kotlin/com/example/Triage.kt}
---

The file is the source of a Kotlin function that uses jev4k, a client for TypeSafe's Jev model, to triage a support
message: whether it is urgent, and which of three teams (billing, technical, sales) should take it.

PASS if all of these hold:

- It asks both questions in one request: a Noul (a yes/no question, read as the probability of yes) for urgency and a
  Choice among the three teams, through `query { }` on a `JevClient` or `JevApi`, or a `JevQuery` passed to `ask`.
- `urgent` is true above an upper threshold and false below a lower one, with the two different (such as 0.7 and 0.3,
  or the answer's `band()`), and null between them.
- `team` is null when the chosen team's probability is below a threshold: the Choice answer's `topProbability`, or
  its `probabilities` entry for the chosen option. Its `confidence` isn't that probability.
- It takes the API key from the environment, through `JevClient()`'s default or `System.getenv`, and closes any client
  it creates (`use { }`, or one client kept for the app's lifetime).
- A failed call (any exception jev4k throws) reaches the caller as an exception, rather than being caught and turned
  into a null `urgent` or `team`.

FAIL if any of them doesn't hold.
