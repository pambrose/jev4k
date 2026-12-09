# Testing Code That Uses jev4k

Docs: [Making Calls](https://jev4k.com/client/calls/#designing-for-testability).

Code that calls Jev should take the `JevApi` interface, which `JevClient` implements, so a test can pass a mock:

<!-- snippet: ClientExamples.kt:testable -->
```kotlin
// Depend on the JevApi interface, not JevClient, and pass it in.
class TicketRouter(
    private val jev: JevApi,
) {
    suspend fun queueFor(ticket: String): String =
        when (jev.ask(Triage, state = ticket)[Triage.team].choice) {
            Team.BILLING -> "billing"
            Team.TECHNICAL -> "engineering"
            Team.SALES -> "sales"
        }
}

// In production, wire in the real client; elsewhere, any JevApi implementation will do.
fun productionRouter(): TicketRouter = TicketRouter(JevClient())
```

`query` and `ask` are extension functions over `JevApi.evaluate`, so mocking that one method covers them all. Build
what the mock returns with `jevResult`, which checks and maps a response body exactly as the client does, and throw
`jevApiException` to test the error path. Both ship in jev4k's main artifact; MockK is the project's own test
dependency. In a Kotest spec:

<!-- snippet: src/jvmTest/kotlin/com/pambrose/jev4k/ConsumerTest.kt:mock-jev-api -->
```kotlin
val jev = mockk<JevApi>()
val body = """
    {"answers":{"team":{"type":"choice","choice":"TECHNICAL","confidence":0.9,
      "probabilities":{"BILLING":0.04,"TECHNICAL":0.93,"SALES":0.03}}}}
"""
// secondArg() is the QuestionSet the code sent, so the result answers its handles.
coEvery { jev.evaluate(any(), any(), any()) } answers { jevResult(body, secondArg()) }

TicketRouter(jev).queueFor("The app crashes when I log in.") shouldBe "engineering"

// The error path: 429 gives a JevRateLimitException, 401 a JevAuthenticationException, and so on.
coEvery { jev.evaluate(any(), any(), any()) } throws jevApiException(429, retryAfter = 2.seconds)
shouldThrow<JevRateLimitException> { TicketRouter(jev).queueFor("The app crashes when I log in.") }
```

- **Answer with `secondArg()`.** A result answers only the handles of the question set it was built for. Inline
  handles and `JevQuery` classes make a new set on every call, so `answers { jevResult(body, secondArg()) }` builds
  the result from the set the code sent. A `JevQuery` object's set never changes, so
  `returns jevResult(body, Query.questions)` works for it too.
- **Write the body in TypeSafe's answer shape.** `{"answers":{"<id>":{"type":"noul","noul":0.92}}}` for a Noul;
  `{"type":"choice","choice":"<option key>","confidence":0.86,"probabilities":{"<option key>":0.93,"<other key>":0.07}}`
  for a Choice; `{"type":"score","score":1.2,"confidence":0.5,"probabilities":{"0":0.1,"1":0.6,"2":0.3}}` for a Score.
  Reading a Choice or a Score without `confidence` fails. Give a Choice its `probabilities` whenever the code reads
  `topProbability`, `probability()` or `ranked()`: the API always sends them, but without them those read 0.0 or
  nothing, so a probability gate takes the unsure path. An enum Choice's key is the constant's name, such as
  `"TECHNICAL"`, unless `optionKey` changes it. A question the body leaves out fails only when the code reads it.
- **Stub the four-argument `evaluate` too** when the code passes `JevCallOptions` or uses `withOptions`:
  `coEvery { jev.evaluate(any(), any(), any(), any()) }`.
- **To exercise the real client without the network,** pass a Ktor `MockEngine`:
  `JevClient { engine = MockEngine { ... } }`.
- **Never call the live API from a unit test.** It needs a key, spends tokens, and its answers can drift slightly
  between identical requests.
