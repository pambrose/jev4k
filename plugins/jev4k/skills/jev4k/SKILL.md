---
name: jev4k
description: >-
  Writes and tests Kotlin or Java code that asks TypeSafe's Jev model typed questions through jev4k
  (com.pambrose.jev4k), the Kotlin Multiplatform client: adding the dependency, JevClient, inline jev.query { }
  blocks, typed JevQuery objects, Noul, Choice, Score and Box questions, enum choices with JevOption, images with
  JevImage, reading JevResult answers and their probabilities, handling JevApiException and the other errors, and unit
  tests that mock JevApi with jevResult. Use when adding jev4k to a Gradle or Maven project, or writing, reviewing or
  testing code that uses it, on the JVM, Apple platforms, Linux, Windows or Node.js.
license: Apache-2.0
---

# jev4k

jev4k is a Kotlin Multiplatform DSL and client for TypeSafe's Jev model. Code describes a state (text, JSON, images)
and typed questions about it; Jev answers each with calibrated probabilities, and jev4k returns them as typed answers.
This skill covers jev4k's API. For what to ask (designing the state, the questions, their criteria and the
thresholds), use TypeSafe's own skill, `typesafe-ai`, if it's installed, or <https://docs.typesafe.ai/llms.txt>, and
jev4k's [Writing Good Questions](https://jev4k.com/guides/best-practices/).

## Add the Dependency

A Gradle build, for the JVM or a Kotlin Multiplatform project, names the root artifact:

<!-- snippet: GettingStarted.txt:dependency-gradle -->
```kotlin
// build.gradle.kts
dependencies {
    implementation("com.pambrose.jev4k:jev4k:0.5.0")
}
```

Maven names the JVM artifact, `jev4k-jvm`:

<!-- snippet: GettingStarted.txt:dependency-maven -->
```xml
<dependency>
    <groupId>com.pambrose.jev4k</groupId>
    <artifactId>jev4k-jvm</artifactId>
    <version>0.5.0</version>
</dependency>
```

- The group is `com.pambrose.jev4k`. Only 0.1.0 was published as `com.pambrose:jev4k`; never use that coordinate.
- On the JVM, jev4k needs Java 17 or newer. A `@Serializable` state needs Kotlin's serialization plugin.
- The API key comes from `TYPESAFE_API_KEY` in the environment. Never write a key into code, a test or a committed
  file. `TYPESAFE_BASE_URL` and `TYPESAFE_DEFAULT_MODEL` are optional; the default model is `jev-latest`.

## Ask Questions Inline

`JevClient()` reads its settings from the environment. `query` builds the questions and sends them in one request:

<!-- snippet: QuickStart.kt:first-query -->
```kotlin
import com.pambrose.jev4k.JevClient
import com.pambrose.jev4k.query

suspend fun main() {
    // Reads the API key from the TYPESAFE_API_KEY environment variable.
    JevClient().use { jev ->
        val ticket = "Hi, my Stripe connection has failed for 3 days and I'm losing sales. Help ASAP!"
        val result = jev.query(state = ticket) {
            noul("urgent", "Does this message convey urgency or time-sensitivity?")
            choice("department", "Which team should handle this?") {
                "billing" means "Payment or subscription issues"
                "technical" means "Bugs or integration problems"
                "sales" means "Pricing or account questions"
            }
            score("frustration", "How frustrated does the customer appear?") {
                levels("Calm, just stating facts", "Frustrated but civil", "Very angry, strong language")
            }
        }

        println(result.noul("urgent").noul)         // e.g. 0.999: probability of yes
        println(result.choice("department").choice) // e.g. "technical"
        println(result.score("frustration").score)  // e.g. 1.04: position along the three levels
    }
}
```

## Typed Queries

A `JevQuery` object declares its questions as properties; each property's name is its id. A Choice can take its
options from an enum that implements `JevOption`:

<!-- snippet: Shared.kt:team -->
```kotlin
enum class Team(
    override val description: String,
) : JevOption {
    BILLING("Payments, invoicing, refunds"),
    TECHNICAL("Bugs, outages, integrations"),
    SALES("Pricing, upgrades, new accounts"),
}
```

`ask` sends the query, and the property is the handle that reads its typed answer:

<!-- snippet: FirstTriage.kt:typed-query -->
```kotlin
object FirstTriage : JevQuery() {
    val urgent by noul("Does this message convey urgency or time-sensitivity?")
    val team by choice<Team>("Which team should handle this message?")
    val frustration by score("How frustrated does the customer appear?") {
        levels("Calm, just stating facts", "Frustrated but civil", "Very angry, strong language")
    }
}

suspend fun routeTicket(
    jev: JevApi,
    ticket: String,
): String {
    val result = jev.ask(FirstTriage, state = ticket)

    val queue =
        when (result[FirstTriage.team].choice) {
            Team.BILLING -> "billing"
            Team.TECHNICAL -> "engineering"
            Team.SALES -> "sales"
        }
    val priority = if (result[FirstTriage.urgent].isTrue(threshold = 0.7)) "high" else "normal"
    return "$queue ($priority)"
}
```

## Rules

- **There is no `Jev` class.** Build a `JevClient`, close it when done (`use { }`), and pass code the `JevApi`
  interface it implements, so a test can mock it.
- **`query` and `ask` are extension functions.** Import them: `import com.pambrose.jev4k.query` and
  `import com.pambrose.jev4k.ask`.
- **The two layers take their arguments in different orders.** Inline builders take the id first,
  `noul("urgent", "Is it urgent?")`. A `JevQuery` property takes the instructions first and an optional `id =`,
  `val urgent by noul("Is it urgent?")`. Both are strings, so swapping them compiles and sends the id as the question.
- **A handle reads only the result of its own request.** Inline handles and the handles of a `JevQuery` class are new
  on every call; read each result with the handles that built it, or by id (`result.noul("urgent")`).
- **Read the probability your code acts on.** For a Noul, `noul` (the probability of yes): above 0.7 reads as yes,
  below 0.3 as no, and the band between is a case of its own (`band()`, `isTrue(threshold = 0.7)`). For a Choice,
  `topProbability`, the probability that `choice` is right, not `confidence`. Keep `confidence` for a Score whose
  probability is spread across distant levels.
- **A Choice always picks an option, and a Box always returns a box.** To learn whether any option fits, or whether
  the target is in the picture at all, ask a Noul in the same request and read the other answer only when it is yes.
  This usually works better than an `other` or `none` option.
- **Enum constants are UPPER_CASE.** A constant's name is the option key sent to the model, and the key in the
  answer, unless `JevOption.optionKey` overrides it. `JevOption.description` describes the option to the model.
- **Images are experimental.** Every image or Box declaration needs `@OptIn(ExperimentalJevImages::class)`, or the
  module's opt-in; without it the code doesn't compile. Box needs Jev 1.14 or later, which `jev-latest` is; don't pin
  an older model. See [references/images.md](references/images.md).
- **A failed call is an error, never an answer.** Catch `JevException` and its subclasses, and don't turn a timeout
  or a 5xx into a "no". The client already retries 408, 429, 5xx, timeouts and connection errors.
- **Blocking calls are for the JVM only.** `jev.blocking` mirrors every call for Java or plain threads; never call it
  from a coroutine. Java has a narrower API: see [references/java.md](references/java.md).
- **Don't call the HTTP API by hand.** jev4k speaks TypeSafe's v1 API (`POST /v1/systemone`). Older examples on the
  web use TypeSafe's earlier preview API (`/preview/evaluation`, `document`, `prompts`), which jev4k doesn't.

## Handle Errors

Every error a call raises is a `JevException`. `JevApiException` carries the HTTP status, the raw body and
TypeSafe's request id:

<!-- snippet: ErrorExamples.kt:handling -->
```kotlin
suspend fun triageOrNull(
    jev: JevApi,
    ticket: String,
): JevResult? =
    try {
        jev.ask(Triage, state = ticket)
    } catch (e: JevAuthenticationException) {
        throw IllegalStateException("Check TYPESAFE_API_KEY", e)
    } catch (e: JevRateLimitException) {
        // Already retried per the RetryPolicy; back off further before trying again.
        println("rate limited; server suggests waiting ${e.retryAfter}")
        null
    } catch (e: JevTimeoutException) {
        println("timed out: ${e.message}")
        null
    } catch (e: JevConnectionException) {
        println("no response from TypeSafe: ${e.message}")
        null
    } catch (e: JevApiException) {
        // Every other HTTP error: status, raw body, and the request id for support.
        println("HTTP ${e.status} (request ${e.requestId}): ${e.body}")
        null
    }
```

A `JevValidationException` means jev4k refused to send the request (an empty set, a duplicate id, an unattached
image), and a `JevConfigException` that the client can't be built, such as without an API key. Misusing a result,
such as reading a Noul as a Choice, throws `IllegalArgumentException`.

## Test It

Depend on `JevApi`, mock its `evaluate` with MockK, and build the answer with `jevResult`, which runs a response body
through the client's own mapping. [references/testing.md](references/testing.md) shows the pattern.

## Check It Works

1. The project builds, and every image or Box declaration carries the opt-in.
2. Unit tests pass with a mocked `JevApi`; they need neither a key nor the network.
3. A call to the live API spends the user's tokens and sends the state to TypeSafe, so make one only when the user
   agrees, with their `TYPESAFE_API_KEY`.

## Docs

The documentation describes the latest release. When the project names an older one, check
[the changelog](https://github.com/pambrose/jev4k/blob/master/CHANGELOG.md) for what changed.

- [llms.txt](https://jev4k.com/llms.txt): an index of every page, for reading more.
- [Compatibility](https://jev4k.com/getting-started/compatibility/): servers other than TypeSafe's that serve the
  same API.
- [Inline DSL](https://jev4k.com/queries/inline/), [Typed Queries](https://jev4k.com/queries/typed/),
  [Enum Choices](https://jev4k.com/queries/enums/), [State](https://jev4k.com/queries/state/),
  [Images & Box](https://jev4k.com/queries/images/).
- [Reading Results](https://jev4k.com/results/reading/),
  [Confidence & Thresholds](https://jev4k.com/results/confidence/).
- [Configuration](https://jev4k.com/client/configuration/), [Making Calls](https://jev4k.com/client/calls/),
  [Retries & Errors](https://jev4k.com/client/errors/).
- [Patterns](https://jev4k.com/patterns/): routing, extraction, verification, classification and more.
- [KDocs](https://jev4k.com/kdocs/): every public type and function.
