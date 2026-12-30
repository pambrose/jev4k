# jev4k

[![GitHub release](https://img.shields.io/github/v/release/pambrose/jev4k)](https://github.com/pambrose/jev4k/releases)
[![Maven Central](https://img.shields.io/maven-central/v/com.pambrose.jev4k/jev4k)](https://central.sonatype.com/artifact/com.pambrose.jev4k/jev4k)
[![CI](https://github.com/pambrose/jev4k/actions/workflows/ci.yml/badge.svg)](https://github.com/pambrose/jev4k/actions/workflows/ci.yml)
[![Documentation](https://github.com/pambrose/jev4k/actions/workflows/docs.yml/badge.svg)](https://jev4k.com/)
[![codecov](https://codecov.io/gh/pambrose/jev4k/branch/master/graph/badge.svg)](https://codecov.io/gh/pambrose/jev4k)
[![Kotlin version](https://img.shields.io/badge/kotlin-2.5.0-red?logo=kotlin)](http://kotlinlang.org)
[![ktlint](https://img.shields.io/badge/ktlint%20code--style-%E2%9D%A4-FF4081)](https://pinterest.github.io/ktlint/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0)

A Kotlin Multiplatform DSL and client for [TypeSafe](https://docs.typesafe.ai)'s **Jev** model, for the JVM, Apple
platforms, Linux, Windows, and Node.js.

Jev is a *System One* model: it doesn't generate text. You give it a **state** (a message, a document, a record) and a
set of typed **questions**, and it returns typed **answers** with calibrated probabilities that your code can branch on,
sort by, and threshold. jev4k lets you declare those questions in Kotlin, send them in one request, and read the answers
back as typed values, including enum-valued choices.

```kotlin
object Triage : JevQuery() {
    val urgent by noul("Does this message convey urgency?")
    val team by choice<Team>("Which team should handle this message?")
    val frustration by score("How frustrated is the customer?") {
        levels("Calm, just stating facts", "Frustrated but civil", "Very angry, strong language")
    }
}

JevClient().use { jev ->
    val result = jev.ask(Triage, state = "Help! My payouts have been failing for 3 days.")
    when (result[Triage.team].choice) {
        Team.BILLING -> routeToBilling()
        Team.TECHNICAL -> pageOnCall()
        Team.SALES -> routeToSales()
    }
}
```

> [!TIP]
> **Writing jev4k code with a coding agent?** jev4k ships a skill that teaches Claude Code, or any agent that reads
> Agent Skills, the right coordinates, both query styles, the probability to gate on, and how to test without calling
> the API. In Claude Code, run `/plugin install jev4k --marketplace pambrose/jev4k`;
> [Using a coding agent](#using-a-coding-agent) has the rest.

## Contents

- [Documentation](#documentation)
- [Installation](#installation)
- [Quick start](#quick-start)
- [Questions and answers](#questions-and-answers)
- [Defining questions](#defining-questions)
- [State](#state)
- [Images](#images)
- [Reading results](#reading-results)
- [Client and configuration](#client-and-configuration)
- [Embedding in an application](#embedding-in-an-application)
- [Errors](#errors)
- [Testing code that uses jev4k](#testing-code-that-uses-jev4k)
- [Writing good questions](#writing-good-questions)
- [Using a coding agent](#using-a-coding-agent)
- [Development](#development)
- [Thanks to TypeSafe](#thanks-to-typesafe)
- [License](#license)

## Documentation

📖 **The jev4k website is at <https://jev4k.com/>**. It has many more examples than this page.

|                                                                          |                                                         |
|--------------------------------------------------------------------------|---------------------------------------------------------|
| [Documentation site](https://jev4k.com/)                                 | Concepts, every question type, patterns, and guides     |
| [Ask a question](https://jev4k.com/)                                     | The chat button on every page, powered by Context7      |
| [Quick Start](https://jev4k.com/getting-started/quick-start/)            | An API key and a first query in a few lines             |
| [API reference (KDocs)](https://jev4k.com/kdocs/)                        | Dokka-generated docs for every public type              |
| [llms.txt](https://jev4k.com/llms.txt)                                   | An index of the site for coding agents                  |
| [Using a coding agent](https://jev4k.com/getting-started/coding-agents/) | The jev4k skill for Claude Code and other coding agents |
| [Changelog](CHANGELOG.md)                                                | What changed in each release                            |
| [Release notes](RELEASE_NOTES.md)                                        | Narrative notes for each release                        |

## Installation

> [!WARNING]
> **Upgrading from 0.1.0? The Maven coordinates have changed.** From 0.2.0 the group is `com.pambrose.jev4k`
> (0.1.0 was `com.pambrose:jev4k`), so update the dependency as shown below. Most code written for 0.1.0 then works
> unchanged. The [release notes](RELEASE_NOTES.md) list the few API changes that came with the move, and how to
> exclude 0.1.0 if another library still brings it in.

jev4k is on Maven Central. `com.pambrose.jev4k:jev4k` is the multiplatform module, and Gradle resolves it to the right
artifact for each target, so a JVM project and a Kotlin Multiplatform project (in `commonMain`) use the same line:

```kotlin
dependencies {
    implementation("com.pambrose.jev4k:jev4k:0.5.1")
}
```

Maven doesn't read Gradle's module metadata, so a Maven build depends on the JVM artifact by name:

```xml
<dependency>
    <groupId>com.pambrose.jev4k</groupId>
    <artifactId>jev4k-jvm</artifactId>
    <version>0.5.1</version>
</dependency>
```

The whole API is common code; only the HTTP engine underneath changes from platform to platform.

| Platform | Targets                                          | Default engine          |
|----------|--------------------------------------------------|-------------------------|
| JVM      | `jvm` (Java 17 bytecode)                         | CIO                     |
| Apple    | macOS, iOS, tvOS and watchOS, with the simulators | Darwin (`NSURLSession`) |
| Linux    | `linuxX64`, `linuxArm64`                         | Curl                    |
| Windows  | `mingwX64`                                       | WinHttp                 |
| Node.js  | `js`, `wasmJs`                                   | Js (`fetch`)            |

Blocking calls (`jev.blocking`) exist on the JVM only. On Linux, the Curl engine needs the system's CA certificates
(`ca-certificates`). On iOS, App Transport Security blocks a plain `http://` `baseUrl` unless the app allows it. The
js and wasmJs artifacts are built and tested for Node.js. They would also load in a browser, but don't use them
there: the page would hand the API key to every visitor. A browser app should call a backend of your own instead.

## Quick start

1. Get an API key from the [TypeSafe console](https://console.typesafe.ai/settings/keys) and export it:

   ```bash
   export TYPESAFE_API_KEY=ts-...
   ```

2. Ask questions about a piece of text:

   ```kotlin
   import com.pambrose.jev4k.JevClient
   import com.pambrose.jev4k.query

   suspend fun main() {
       JevClient().use { jev ->
           val result = jev.query(state = "Hi, my Stripe connection has failed for 3 days and I'm losing sales. Help ASAP!") {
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

           println(result.noul("urgent").noul)         // 0.999: probability of yes
           println(result.choice("department").choice) // "technical"
           println(result.score("frustration").score)  // 1.04: position along the levels
       }
   }
   ```

All the questions in one request are answered in parallel, in about 100 ms, and each is judged independently. Asking one
more question costs only its tokens, not another round trip.

## Questions and answers

jev4k supports three question types, and TypeSafe's experimental Box (see [Images](#images)). Each returns its own
answer type.

| Question   | Asks                           | Answer            | Key fields                                                                                                               |
|------------|--------------------------------|-------------------|--------------------------------------------------------------------------------------------------------------------------|
| **Noul**   | Is this true?                  | `NoulAnswer`      | `noul`: probability of yes, 0 to 1                                                                                       |
| **Choice** | Which of these options?        | `ChoiceAnswer<K>` | `choice`, `probabilities` (one per option), `confidence`                                                                 |
| **Score**  | Where on these ordered levels? | `ScoreAnswer`     | `score` (probability-weighted level, can fall between levels), `probabilities` and `legend` keyed by level, `confidence` |
| **Box**    | Where is this in an image?     | `BoxAnswer`       | `box`: four edges as fractions of the image's size; `confidence`, or null                                                |

- A Noul value near 0.5 means yes and no are about equally likely. It doesn't mean "medium"; use a Score to measure
  degree.
- `confidence` runs from 0 to 1. A Choice's rescales the winning option's probability so that an even split is 0; a
  close runner-up shows only in `probabilities`. A Score's also counts how far the probability sits from the most likely
  level. A Box's says how sure the model is of the edges, and can be null. Nouls have no confidence.
- Every answer is limited to the options or levels you defined.

The question definitions themselves are `NoulQuestion`, `ChoiceQuestion`, `ScoreQuestion` and the experimental
`BoxQuestion`, subtypes of `Question`, named after TypeSafe's JS SDK. The DSL builds them for you.

TypeSafe's experimental Box question type finds where something is in an image. jev4k supports it, and images in the
state, instructions and criteria, behind the `@ExperimentalJevImages` opt-in; see [Images](#images). Box needs Jev 1.14
or later, such as `jev-latest` or `jev-1.16.0`.

## Defining questions

There are two styles, and both produce the same `QuestionSet`.

### Inline, with string ids

`query` takes a builder block. Each question has an id you choose. The id is only for your code and is never sent to the
model, so the instructions must state the whole question.

```kotlin
val result = jev.query(state = ticket) {
    noul("refund", "Does the customer explicitly ask for a refund or credit?") {
        whenTrue("Directly asks for money back or an account credit")
        whenFalse("A complaint or question with no requested remedy")
    }
    choice("tone", "What is the customer's tone?") {
        options("calm", "frustrated", "angry")          // undescribed options are sent as null
    }
    choice("topic", "Which returns topic is the customer asking about?") {
        "return_policy" means "Whether and how an item can be returned"
        option("return_status", "Progress of a return already sent")
        option("other")
    }
    score("severity", "How severe is the reported issue?") {
        level("Cosmetic; no impact to functionality")
        level("Broken or degraded feature, but a workaround exists")
        level("Blocking issue; no workaround exists")
    }
}
result.noul("refund").isTrue()
result.choice("topic").choice
```

Builder functions also return handles, so `val refund = noul(...)` followed by `result[refund]` works too. Loops work
naturally, for example one Noul per item in a list.

### Reusable, typed queries

Declare questions as properties of a `JevQuery`. Each property name becomes the question id, and the property is a typed
handle to its answer.

```kotlin
enum class Team(override val description: String) : JevOption {
    BILLING("Payments, invoicing, refunds"),
    TECHNICAL("Bugs, outages, integrations"),
    SALES("Pricing, upgrades, new accounts"),
}

object Triage : JevQuery() {
    val urgent by noul("Does this message convey urgency?") {
        whenTrue("Explicitly time-sensitive, or the customer is blocked right now")
    }
    val team by choice<Team>("Which team should handle this message?")
    val frustration by score("How frustrated is the customer?") {
        levels("Calm, just stating facts", "Frustrated but civil", "Very angry, strong language")
    }
    val tone by choice("What is the customer's tone?", id = "customer_tone") {
        options("calm", "frustrated", "angry")
    }
}

val result = jev.ask(Triage, state = ticket)
val team: ChoiceAnswer<Team> = result[Triage.team]      // team.choice is a Team
val urgent: NoulAnswer = result[Triage.urgent]
```

- `id =` overrides the property name.
- Questions keep their declaration order, and a subclass's questions come after its base class's.
- A query can be a `class` with constructor parameters, for example to build instructions per record.
- `include(Triage)` inside an inline `query { }` asks a query's questions in the same request as ad-hoc ones, and the
  typed handles still work on the result.

**Enum choices.** `choice<E>()` offers every constant of `E` as an option.

- The option key sent to the model is the constant's name.
- Implement `JevOption` to add a `description`, a structured `entry`, or an `optionKey` that sends a different key:

  ```kotlin
  enum class Plan : JevOption {
      FREE, PRO, TEAM;
      override val optionKey get() = name.lowercase()      // the model sees "free", "pro", "team"
  }
  ```

  Option names are part of what the model reads, so choose ones that describe the option.

### Structured instructions and criteria

Instructions, option descriptions, levels, and Noul criteria can be structured JSON instead of plain strings. The field
names are yours; the model sees both names and values. This is the documented way to sharpen boundaries between similar
options.

```kotlin
choice(
    "department",
    entry("question" to "Which team should handle this?", "focus" to "The customer's primary request")
) {
    "billing" means rubric(
        what = "Charges, invoices, refunds, or subscriptions",
        notFor = "Order tracking or account access",
        examples = listOf("I was charged twice", "Where is my refund?"),
    )
    "orders" means rubric("Order status, delivery, cancellation, or returns", notFor = "Charges or account access")
}
```

- `entry(...)` builds a JSON object from key/value pairs.
- `rubric(what, notFor, examples)` builds `{what, not_for, examples}`.
- `jsonOf(value)` converts plain Kotlin values.
- `jsonEntry(value)` encodes any `@Serializable` value.
- kotlinx `buildJsonObject { }` works as well.

To point a question at part of a structured state, name the field with a backticked path, as in
``"Does `ticket.messages[0].text` request a refund?"``.

### Limits

These are checked locally before anything is sent, and every problem is reported in one `JevValidationException`:

- at least one question per request
- unique, non-blank ids
- non-empty instructions
- a Choice has 1 to 255 options (`MAX_CHOICE_OPTIONS`)
- a Score has 2 to 10 levels (`MIN_SCORE_LEVELS`..`MAX_SCORE_LEVELS`)
- each option, level or Noul definition is text, a JSON object or a JSON array (an undescribed Choice option is null)
- the state, and each instructions or criteria value, nests at most 64 objects or arrays deep, as the API requires

## State

The state is what Jev reads. `query` and `ask` accept three forms:

```kotlin
jev.ask(Triage, state = "Plain text, e.g. a message or document")

jev.ask(Triage, state = buildJsonObject {                     // a JsonElement
    put("ticket", ticketText)
    put("refund_policy", policyText)
})

@Serializable
data class Order(val id: String, val status: String = "open")
jev.ask(Triage, state = Order("A-104"))                       // any @Serializable value
```

`@Serializable` values keep fields that equal their defaults (`"status": "open"` above), so the model sees them.

Prefer an object with named fields when the state has several parts. Send only what the questions need: unrelated detail
lowers accuracy. Jev reads text, and English works best. Images can go in the state too, experimentally; see
[Images](#images).

## Images

TypeSafe's image support is experimental, so jev4k marks it `@ExperimentalJevImages`. A `JevImage` stands in content
as its reference; `attach` it so its bytes are sent. jev4k adds the `TypeSafe-Danger-Zone-Images: true` header and
sends the request as multipart.

```kotlin
@OptIn(ExperimentalJevImages::class)
suspend fun findMug(jev: JevApi, bytes: ByteArray) {
    val photo = JevImage.of(bytes)                                   // or JevImage.read(path)
    val result =
        jev.query(jsonOf(mapOf("photo" to photo))) {
            attach(photo)                                            // placing an image doesn't send it
            noul("mug_visible", "Is there a coffee mug in `photo`?")
            box("mug", "the coffee mug in `photo`")                  // a Box finds where it is
        }
    if (result.noul("mug_visible").isTrue()) println(result.box("mug").box)
}
```

Images also go in instructions (`"Is the uploaded product the one shown in $catalog?"`) and criteria (`"thumbs_up" means
thumb`); each place a reference appears sends the image again, so place each image once. A `JevQuery` can attach its own
example pictures. `timeout` covers each attempt's upload, and a timed-out attempt uploads again, so give image calls
more time with `JevCallOptions`. See [Images & Box](https://jev4k.com/queries/images/).

## Reading results

`query` and `ask` return a `JevResult`:

| Member                                  | Returns                                                                         |
|-----------------------------------------|---------------------------------------------------------------------------------|
| `result[ref]`                           | The typed answer for a handle, e.g. `ChoiceAnswer<Team>`                        |
| `noul(id)`, `choice(id)`, `score(id)`   | An answer by string id                                                          |
| `enumChoice<E>(id)`                     | A Choice by id, as constants of `E`                                             |
| `nouls`, `choices`, `scores`, `answers` | All answers, by id                                                              |
| `box(id)`, `boxes`                      | A Box answer by id, and all Box answers (experimental)                          |
| `model` / `requestedModel`              | The model that answered, as reported, and the name you sent (e.g. `jev-latest`) |
| `usage`                                 | `inputTokens` / `outputTokens`                                                  |
| `requestId`                             | The `x-typesafe-request-id` header, for support tickets and logs                |
| `raw`                                   | The parsed response body                                                       |

The answer types have helpers for common decisions:

```kotlin
result[Triage.urgent].isTrue(threshold = 0.7) // noul > 0.7
result[Triage.urgent].band()                  // NO (< 0.30), UNCERTAIN, or YES (> 0.70)

val team = result[Triage.team]
team.topProbability          // largest option probability
team.probability(Team.SALES) // 0.0 if absent
team.ranked()                // options, most likely first

val frustration = result[Triage.frustration]
frustration.normalized      // score / (levels - 1), 0..1, for weighting Scores together
frustration.nearestLevel    // score rounded to a level
frustration.mostLikelyLevel // level with the highest probability
frustration.legendText(2)   // "Very angry, strong language"
```

Asking for an id or handle that wasn't in the request, or reading a Noul as a Choice, throws `IllegalArgumentException`.
A missing or malformed answer from the server throws `JevResponseValidationException`, with a field path such as
`answers.urgent.noul`. A missing answer, and a Box whose edges are out of range or out of order, fail only when they're
read, so the other answers, such as the Noul paired with a Box, can still be read.

**Gate on probability where it matters.** Choose thresholds per action, tuned on your own data. `topProbability` is
the probability that the chosen option is right, and a read-only action can go ahead on a lower one than a destructive
one:

```kotlin
val action = result[Intent.action]
when {
    action.topProbability < 0.7 -> routeToHuman()
    action.choice == Action.CHECK_BALANCE -> showBalance()
    action.choice == Action.APPROVE_TRANSFER && action.topProbability > 0.9 -> showTransferToConfirm()
    else -> askWhatTheyMeant()
}
```

`confidence` measures how concentrated the probabilities are instead; it suits spotting a Score spread across distant
levels. See [Confidence & Thresholds](https://jev4k.com/results/confidence/).

## Client and configuration

`JevClient` implements `JevApi`. Its calls are `suspend` functions, and on the JVM `jev.blocking` offers the same
calls for scripts, `main`, and tests.

| Suspending                         | Blocking                                    |
|------------------------------------|---------------------------------------------|
| `jev.ask(query, state)`            | `jev.blocking.ask(query, state)`            |
| `jev.query(state) { ... }`         | `jev.blocking.query(state) { ... }`         |
| `jev.evaluate(state, questionSet)` | `jev.blocking.evaluate(state, questionSet)` |
| `jev.models()`                     | `jev.blocking.models()`                     |

`evaluate` is the single call the others build on. It takes a JSON state and a `QuestionSet` from `questions { ... }` or
`someQuery.questions`. `models()` lists the models your account can use, as a `ModelList`: a `List<ModelInfo>` that
also carries the call's `requestId`. Any other `JevApi`, a fake say, gets the blocking calls from `api.blocking()`.

Each call accepts `model = "..."` to override the default for that request. `jev-latest` points at the newest stable
model. If you've tuned thresholds against a particular version, pin it by name, e.g. `jev-1.16.0`, because an alias can
move to a new model.

Close the client when done. `use { }` does this for you.

### Per-call options

`JevCallOptions` overrides the client's timeout, retry policy or headers for the calls that need something else,
and can add top-level fields to the `evaluate` body. `withOptions` applies them to every call made through the
result, `query` and `ask` included:

```kotlin
val interactive = JevCallOptions {
    timeout = 2.seconds             // per attempt, instead of the client's
    retry = RetryPolicy.NONE        // replaces the client's whole policy
    headers["X-Trace-Id"] = traceId // over the client's and the built-in headers
}
val result = jev.withOptions(interactive).ask(Triage, state = ticket)
```

`evaluate` and `models` also take options directly. A setting left unset keeps the client's value.

TypeSafe's long context is a header. `headers["TypeSafe-Danger-Zone-Long-Context"] = "true"` raises both context limits
to 262k tokens, on every current Jev version, at the same price per token. The header only raises the limits: a request
that fits them behaves the same with or without it, and it's a longer request that is slower and may be less accurate,
so set it on the calls that need the room.

### Configuration

```kotlin
val jev = JevClient {
    apiKey = "ts-..."                   // default: TYPESAFE_API_KEY (required)
    baseUrl = "https://api.typesafe.ai" // default: TYPESAFE_BASE_URL, then this
    defaultModel = "jev-latest"         // default: TYPESAFE_DEFAULT_MODEL, then this
    timeout = 10.seconds                // per HTTP attempt
    retry = RetryPolicy(maxRetries = 3)
    headers["X-Team"] = "support"       // extra headers on every request
}
```

Each setting resolves as: the explicit value, then the environment variable, then the default. String settings are
trimmed (a leading byte-order mark too), and a blank one counts as unset. `baseUrl` must be `https://` (plain `http://`
is for `localhost`, or anywhere with `allowInsecureHttp = true`) and carry no credentials or query. The key must be
printable ASCII with no spaces, and `headers` must have HTTP token names and ASCII values; `Content-Length`,
`Content-Type`, `Transfer-Encoding` and `Upgrade` can't be set, here or in `JevCallOptions`. A missing key fails on its
own; otherwise the builder reports every problem at once in a `JevConfigException`, and neither its messages nor
`JevConfig.toString()` print the key.

To keep processing in the United States, set `baseUrl` (or `TYPESAFE_BASE_URL`) to TypeSafe's US-only endpoint,
`https://api.us.typesafe.ai`, which costs 1.1× the usual rate. TypeSafe has announced that `api.typesafe.ai` will also
process requests in the EU and APAC from mid-January 2027, not before January 16. See
[Regional endpoints](https://jev4k.com/client/configuration/#regional-endpoints).

### Running with Ollaya

[Ollaya](https://ollaya.dev) serves the same API from your own machine, and says its `/v1/*` API is "wire-identical
to TypeSafe's". It runs open decision models from many authors rather than Jev, so answers can differ from TypeSafe's.
No code changes are needed; point the client at it with three environment variables:

```bash
export TYPESAFE_API_KEY=demo
export TYPESAFE_BASE_URL=http://localhost:11435
export TYPESAFE_DEFAULT_MODEL=laya
```

For an Ollaya server on another host, such as `http://ollaya:11435` in Docker, also set `allowInsecureHttp = true`.

### Other compatible endpoints

Other hosted APIs (such as Celeris, OpenRouter and Microsoft Foundry), servers you run yourself (such as Ollama, SGLang
and vLLM) and gateways (LiteLLM) say they serve the same System One API. jev4k hasn't tested them.
[Compatibility](https://jev4k.com/getting-started/compatibility/) lists each one with the base URL, key and model that
point jev4k at it, and what its maker says differs from Jev.

### Retries and timeouts

`RetryPolicy`'s defaults match TypeSafe's official JS SDK:

| Setting                                     | Default                                                              |
|---------------------------------------------|----------------------------------------------------------------------|
| `maxRetries`                                | 2 retries after the first attempt                                    |
| `retryStatuses`                             | 408, 429, and 500–599 (including 529 Overloaded)                     |
| `retryOnConnectionError` / `retryOnTimeout` | `true` / `true`                                                      |
| `initialBackoff` / `maxBackoff` / `jitter`  | 0.5 s, doubling up to 5 s, minus up to 25% jitter                    |
| `respectRetryAfter` / `maxRetryAfter`       | Honor `retry-after-ms` / `Retry-After` (seconds or date), up to 60 s |

`RetryPolicy.NONE` disables retries. The Python SDK shares these retries, backoff, jitter and statuses, but doesn't cap
server hints, and it also gives each call a 30 s budget in total. jev4k has no total budget: `timeout` applies to each
attempt, so a call that retries on long server hints can take a couple of minutes.

Redirects are never followed: a 3xx is a `JevApiException`, since following one would send your headers, and on
Node.js the request body, to whatever host it names. A response declaring a body over 16 MiB is refused before the
body is read; one without a declared length is bounded only by `timeout`. On Linux, Apple platforms and Node.js that
includes a compressed response, since those engines decompress it themselves and drop its length.

### Concurrency

The suspend API lets you run requests concurrently, but keep the fan-out modest. TypeSafe's cookbooks report that about
8 concurrent requests on one key already hit rate limits.

```kotlin
val limit = Semaphore(4)
val results = coroutineScope {
    tickets.map { t -> async { limit.withPermit { jev.ask(Triage, state = t) } } }.awaitAll()
}
```

## Embedding in an application

jev4k is meant to be embedded in an application, so it keeps out of the host's way.

### What it puts on your classpath

On the JVM, five `compile` dependencies (`ktor-client-core`, `kotlinx-serialization-json`, `kotlinx-coroutines-core`,
`kotlinx-io-core`, `kotlin-stdlib`) and one `runtime` one, the CIO engine (`ktor-client-cio`). Nothing else: no test
framework, no logging backend, and no content-negotiation plugin, since jev4k encodes its request body itself.

### Logging

jev4k never logs: it writes nothing to stdout or stderr itself, installs no Ktor `Logging` plugin, and ships no
SLF4J binding, so it can't interfere with your logging setup. Ktor does use SLF4J on the JVM, though, and `slf4j-api`
reaches the classpath through it. With no binding, SLF4J prints a three-line "No SLF4J providers were found" warning
to stderr when the first `JevClient` is built. Add your application's binding, or `slf4j-nop` to silence it.

### Your own engine

Pass one as `engine` and jev4k uses it instead of the platform's default engine. Closing a `JevClient` never
closes an engine you supplied, so several clients can share one. If you do supply an engine on the JVM, CIO can be
dropped:

```kotlin
dependencies {
    implementation("com.pambrose.jev4k:jev4k:0.5.1") {
        exclude(group = "io.ktor", module = "ktor-client-cio-jvm")
    }
    implementation("io.ktor:ktor-client-okhttp:3.6.2")
}
```

### Calling from Java

jev4k is a Kotlin library, but the inline builder DSL works from Java through `jev.getBlocking()`:

```java
JevClient jev = new JevClient(builder -> {
    builder.setApiKey(System.getenv("TYPESAFE_API_KEY"));
    return Unit.INSTANCE;
});

JevResult r = jev.getBlocking().query("The payout failed again and I need this fixed today.", null, qb -> {
    qb.noul("urgent", "Does this message convey urgency?");
    return Unit.INSTANCE;
});

double urgency = r.noul("urgent").getNoul();
```

That exact code is [`JavaInterop.java`](src/jvmTest/java/website/JavaInterop.java), compiled with the JVM test
sources so it can't drift.

Kotlin's `Duration` doesn't cross to Java either, so each setting of that type has a counterpart in milliseconds:
`setTimeoutMillis` on the builder, `JevDefaults.TIMEOUT_MILLIS`, `with…` methods on `RetryPolicy` (whose full
constructor Java can't call; `new RetryPolicy()` works), `JevCallOptionsBuilder.setTimeoutMillis`, and
`JevRateLimitException.getRetryAfterMillis()`:

```java
return new JevClient(builder -> {
    builder.setTimeoutMillis(2 * JevDefaults.TIMEOUT_MILLIS);
    builder.setRetry(new RetryPolicy().withMaxRetries(4).withBackoffMillis(250, 2_000));
    return Unit.INSTANCE;
});
```

Every blocking call declares `InterruptedException`, so Java code catches it or declares it, and
`BlockingJevKt.blocking(api)` gives any `JevApi` the blocking calls.

Two Kotlin features don't cross to Java: property delegates, which a typed `JevQuery` is built from, and
`inline reified` functions, which the Kotlin compiler emits as synthetic members that javac can't resolve. So
four things are out of reach from Java:

- **Typed `JevQuery` objects** can't be declared. One declared in Kotlin can still be passed to `ask`.
- **`@Serializable` states.** A state must be a `String` or a `JsonElement`; the reified `query`, `ask` and
  `jsonEntry` overloads are hidden rather than compiling into a runtime failure.
- **Enum Choices through the DSL.** `QueryBuilder.choice<E>()` is reified. Java can see the functions it calls
  (`enumChoiceRef`, `QueryBuilder.add`, `JevResult.enumChoiceOf`), because inline code needs them public in the
  bytecode, but they're internal to jev4k and can change without notice. Build a `ChoiceQuestion` with the option
  keys you want and add it with `QueryBuilder.question(id, question)` instead.
- **`JevResult.enumChoice<E>(id)`** is reified too. Read that answer with `result.choice(id)`, which is keyed by
  option string.

Everything else is callable: `evaluate`, `models`, the inline `noul`, `choice` and `score` builders, the experimental
`box` builder and `attach`, the other result accessors, and enums implementing `JevOption`. Only the getters that
return a `Duration`, such as `JevConfig.timeout` and `RetryPolicy.initialBackoff`, stay Kotlin-only.

The collections a built object hands out are read-only from Java too, as Kotlin's types promise: a config's or a call's
headers, the retry statuses, a `QuestionSet`'s ids, a Choice's options, a Score's levels and a result's answers. Their
mutators throw `UnsupportedOperationException`.

### Module name

The jar declares `Automatic-Module-Name: com.pambrose.jev4k` for JPMS builds.

### Java version

The class files are Java 17 (`org.gradle.jvm.version = 17` in the published metadata), and the
compiler is held to the Java 17 API, so nothing newer can slip in.

### Threads

A `JevClient` is immutable once built and safe to share across coroutines. On the JVM, `jev.blocking` wraps the
suspend calls in `runBlocking`, so call it from ordinary threads, never from inside a coroutine.

## Errors

Every failure of a request or a response is a `JevException`:

| Exception                           | When                                                                                                                  |
|-------------------------------------|-----------------------------------------------------------------------------------------------------------------------|
| `JevConfigException`                | Bad configuration, e.g. no API key                                                                                    |
| `JevValidationException`            | The request broke a [limit](#limits); `problems` lists every issue. Nothing was sent.                                 |
| `JevApiException`                   | A non-2xx response after retries. Carries `status`, `body` (raw), `bodyJson`, `headers`, `requestId`, and `endpoint`. |
| ↳ `JevBadRequestException`          | 400                                                                                                                   |
| ↳ `JevAuthenticationException`      | 401: missing or invalid API key                                                                                       |
| ↳ `JevPermissionDeniedException`    | 403                                                                                                                   |
| ↳ `JevNotFoundException`            | 404                                                                                                                   |
| ↳ `JevUnprocessableEntityException` | 422: the server rejected the request; `body` names the field                                                          |
| ↳ `JevRateLimitException`           | 429; `retryAfter` (`retryAfterMillis` from Java) is the server's hint                                                 |
| ↳ `JevInternalServerException`      | 5xx                                                                                                                   |
| ↳ ↳ `JevOverloadedException`        | 529: TypeSafe is temporarily overloaded                                                                               |
| ↳ `JevResponseValidationException`  | A 2xx body that was malformed or didn't match the questions; `fieldPath` locates it                                   |
| `JevConnectionException`            | No complete response: DNS, TLS, a refused or dropped connection, or a body cut short                                  |
| ↳ `JevTimeoutException`             | An attempt exceeded `timeout`, or a supplied engine's own connect or socket timeout (the message names which)         |

On Linux and Windows, any bare `IllegalStateException` raised during a call is also a `JevConnectionException`,
because that is how the Curl and WinHttp engines report a failed connection; the original is kept as its cause.

Header names in `JevApiException.headers` are lowercased, so `e.headers["retry-after"]` finds the header however the
server spelled it and whichever engine read it.

Misusing a result is a programming error, not a `JevException`: asking for an id or handle that wasn't in the
request, reading a Noul as a Choice, or reading a Choice with an enum that lacks one of its options throws
`IllegalArgumentException`.

## Testing code that uses jev4k

Depend on the `JevApi` interface rather than `JevClient`. `query` and `ask` are extension functions over
`JevApi.evaluate`, so a mock of that one method covers them all.

Build the result the mock returns with `jevResult`, which runs a response body through the same mapping the
client uses, so a recorded response replays exactly as it arrived; `jevApiException` does the same for the error
path. A hand-written body needs every field the code reads: reading a Choice or a Score without its `confidence`
fails, and a Choice without `probabilities` has a `topProbability` of 0.0:

```kotlin
suspend fun route(jev: JevApi, ticket: Ticket): Team = jev.ask(Triage, state = ticket)[Triage.team].choice

val jev = mockk<JevApi>()
val body = """
    {"answers":{"team":{"type":"choice","choice":"TECHNICAL","confidence":0.9,
      "probabilities":{"BILLING":0.04,"TECHNICAL":0.93,"SALES":0.03}}}}
"""
coEvery { jev.evaluate(any(), any(), any()) } returns jevResult(body, Triage.questions)
route(jev, ticket) shouldBe Team.TECHNICAL

// The same for error handling: 429 gives a JevRateLimitException, 401 a JevAuthenticationException, and so on.
coEvery { jev.evaluate(any(), any(), any()) } throws jevApiException(429, retryAfter = 2.seconds)
```

A result answers only the handles of the question set it was built for. Code that builds its questions on every call
(inline handles, or a `JevQuery` class) sends a new set each time, so build the result from the one the mock received:

```kotlin
coEvery { jev.evaluate(any(), any(), any()) } answers { jevResult(body, secondArg()) }
```

A mock of `JevApi` needs `evaluate(any(), any(), any(), any())` stubbed as well when the code under test passes
`JevCallOptions` or uses `withOptions`; a fake that implements only the three-argument `evaluate` needs nothing more. To
exercise the real client without the network, pass a Ktor `MockEngine` as `JevClient { engine = MockEngine { ... } }`.
This project's own tests do both.

## Writing good questions

These points are condensed from TypeSafe's documentation. A compressed copy of the docs is in [
`jev-docs/`](jev-docs/README.md).

- **Ask one snap judgment per question.** "Does this message convey urgency?" is good; "analyze this and decide what to
  do" isn't. Split a broad judgment into narrow questions and combine them in code with weights you control. For Scores,
  `normalized` puts different level counts on the same 0–1 scale.
- **Put every question about a state in one request**, including speculative ones that only matter on some code paths.
  The extra ones cost only their tokens.
- **Describe situations, not degrees.** A Score level such as "Broken, but a workaround exists" works; "moderately
  severe" doesn't. Each level is judged on its own.
- **Ask whether any option fits.** A Choice always picks an option, because its probabilities sum to 1. Pair a "which
  one?" Choice with an "is there any?" Noul in the same request, and read the Choice only when the Noul is a clear yes;
  TypeSafe found this usually works better than an `other` option.
- **Keep arithmetic, counting, and date math in code.** Jev reads meaning, not numbers: ask it for date parts or
  candidate spans, then compute in code.
- **Treat results as probabilistic.** Answers can drift slightly between identical requests, and calibration holds
  across many answers, not for any single one. Validate thresholds against labeled examples from your own domain.

## Using a coding agent

jev4k ships a skill that teaches a coding agent, such as Claude Code, to write and test code with jev4k: the right
coordinates, the two query styles, the probability to gate on, images and Box, errors, Java, and mocking `JevApi`. Its
code examples are the docs' compiled ones. In Claude Code:

```text
/plugin install jev4k --marketplace pambrose/jev4k
```

[Using a Coding Agent](https://jev4k.com/getting-started/coding-agents/) covers other agents, TypeSafe's own skill for
designing questions, and a block of rules to paste into your app's `AGENTS.md`.

## Development

Building jev4k needs JDK 25; Gradle's toolchain support downloads it if it's missing. The JVM jar itself targets
Java 17, so applications on 17 or newer can embed it. Only a Mac, with Xcode, links every target, and it runs every test
but mingwX64's (CI runs those on Windows) and iosX64's, which need an Intel Mac: iosX64 is compiled and published, but
its tests run nowhere. Linux compiles the Apple targets too, but can't link or run them, which is why releases are
published from a Mac.

Pull requests go to `develop`, where changes wait for the next release; `master` holds the last release, so this page's
install lines always name a version Maven Central serves. A coding agent working on jev4k itself should read
[`AGENTS.md`](AGENTS.md), and Claude Code asks before running anything that publishes or spends API tokens.

Copy [`.env.example`](.env.example) to `.env` (gitignored) and set `TYPESAFE_API_KEY` in it. Gradle loads that
file into the environment of the test and example tasks, so `make example` and `make live-tests` work without
exporting anything.

```bash
make build                  # compile every target and the doc examples, lint, check the ABI; no tests
make tests                  # kotlinter + detekt + ABI check + every test this host can run
make jvm-tests              # the JVM tests only, the quickest loop
make lint                   # kotlinter + detekt only
make zizmor                 # audit the GitHub Actions workflows with zizmor, as CI does
make advisories             # check the libraries jev4k ships against their projects' security advisories
make format                 # auto-format with ktlint
make kdocs                  # API docs in build/dokka/html
make example                # run the example against the live API (needs TYPESAFE_API_KEY)
make hotdog-example         # run the hot dog image example against the live API (needs TYPESAFE_API_KEY)
make live-tests             # smoke tests and probes against the live API (needs TYPESAFE_API_KEY)
make api-docs               # refresh the cached TypeSafe docs in jev-docs/
make site                   # serve the documentation site (website/jev4k) locally
make publish-local-snapshot # publish <version>-SNAPSHOT to ~/.m2
```

The runnable examples are [`TriageExample.kt`](src/jvmTest/kotlin/com/pambrose/jev4k/examples/TriageExample.kt) and
[`HotDogExample.kt`](src/jvmTest/kotlin/com/pambrose/jev4k/examples/HotDogExample.kt), which sends two bundled photos.
The unit tests use Kotest, MockK, and Ktor's `MockEngine`, and most of them run on every platform. Five tests drive the
real CIO engine against loopback servers (a timeout, an untrusted certificate, a body cut short, an oversized declared
body and an unparseable response), and one test per platform dials a loopback port nothing listens on, so no traffic
ever leaves the machine. Live tests run only when `JEV4K_LIVE=1`, which `make live-tests` sets; the JVM smoke tests also
need `TYPESAFE_API_KEY`, and fail, naming it, when it's missing.

## Thanks to TypeSafe

Jev, and the System One idea behind it, come from [TypeSafe](https://typesafe.ai), who have done a great job with
both. Their documentation at [docs.typesafe.ai](https://docs.typesafe.ai) is excellent. jev4k
follows Jev's concepts and naming, so what you learn there carries straight over to this library.

## License

Copyright 2026 Paul Ambrose. Licensed under the [Apache License, Version 2.0](LICENSE).
