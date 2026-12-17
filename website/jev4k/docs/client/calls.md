---
icon: lucide/send
---

# Making Calls

## Suspending calls

`JevClient` implements the `JevApi` interface. Its calls are `suspend` functions, so call them from a coroutine:

```kotlin
--8<-- "ClientExamples.kt:suspend"
```

| Call                                 | Does                                                                   |
|--------------------------------------|------------------------------------------------------------------------|
| `evaluate(state, questions, model?)` | sends a `QuestionSet` about a JSON state; everything else builds on it |
| `query(state, model?) { ... }`       | builds questions inline, then evaluates them                           |
| `ask(query, state, model?)`          | evaluates a `JevQuery`'s questions                                     |
| `models()`                           | lists the models your account can use, with the call's request id      |

`evaluate` and `models` also take [per-call options](#per-call-options).

`query` and `ask` are extension functions on `JevApi`. Import them with
`import com.pambrose.jev4k.query` and `import com.pambrose.jev4k.ask`; IDEs add these automatically.

```kotlin
--8<-- "ClientExamples.kt:evaluate"
```

## Blocking calls

On the JVM, `jev.blocking` mirrors every call without coroutines, for scripts, `main`, tests and Java callers:

```kotlin
--8<-- "ClientExamples.kt:blocking"
```

Any other `JevApi`, such as a fake or a [per-call options](#per-call-options) view, has the same blocking calls
through `blocking()`:

```kotlin
--8<-- "ClientExamples.kt:blocking-api"
```

Blocking calls block the calling thread. Don't use them from inside a coroutine. An interrupted thread gets an
`InterruptedException`, which every blocking call declares, so Java code can catch it. They exist on the JVM only;
on every other platform `BlockingJev` has no members. Kotlin/JS and Kotlin/Wasm can't block a thread at all, and
Kotlin/Native code that needs to can wrap the suspend calls in `runBlocking` itself.

## Choosing a model

Every call takes an optional `model`, which overrides the client's `defaultModel` for that request:

```kotlin
--8<-- "ClientExamples.kt:model"
```

`jev-latest` always points at the newest stable model, so its answers can shift when TypeSafe ships a release.
Once you've tuned thresholds against a model, pin its version (for example `jev-1.16.0`, which TypeSafe supports
until at least December 2028) and move to a new one deliberately.

## Per-call options

The client's timeout, retry policy and headers suit most calls. `JevCallOptions` changes them for the calls that
need something else, as both official SDKs allow, without a second client:

```kotlin
--8<-- "ClientExamples.kt:options"
```

| Option      | Effect                                                                                             |
|-------------|----------------------------------------------------------------------------------------------------|
| `timeout`   | the timeout for each attempt, instead of the client's                                              |
| `retry`     | a `RetryPolicy` that replaces the client's as a whole                                              |
| `headers`   | headers that replace the client's and the built-in ones of the same name, `Authorization` included |
| `extraBody` | top-level fields added to the `evaluate` request body, other than `state`, `model` and `questions` |

A setting left unset keeps the client's value. `jev.withOptions(options)` returns a `JevApi` that applies them to
every call, `query`, `ask` and `blocking()` included; options passed to a call on it are merged over its own.
Options are checked when they're built, and a problem is a `JevConfigException`. Headers follow the client's rules:
names are HTTP tokens and values ASCII, and `Content-Length`, `Content-Type`, `Transfer-Encoding` and `Upgrade` can't be
set. Each `extraBody` field may nest at most 64 levels. `extraBody` is an escape hatch for API parameters jev4k doesn't
model yet; whether the service accepts a field is up to TypeSafe.

### Long context

A request has to fit two context limits: 64k tokens for the state plus every question, and 32k for the state plus
any one question. TypeSafe's `TypeSafe-Danger-Zone-Long-Context: true` header raises both to 262k tokens, on every
current Jev version, at the same price per token. The header only raises the limits: a request that fits
them behaves the same with or without it. It's a longer request that is slower and may be less accurate, so send the
header on the calls that need the room:

```kotlin
--8<-- "ClientExamples.kt:long-context"
```

## Concurrency

Suspending calls make it easy to process many states at once. Bound the parallelism, though: TypeSafe's
examples found that about 8 concurrent requests on a shared key already hit rate limits.

```kotlin
--8<-- "ClientExamples.kt:concurrency"
```

Rate-limited requests are retried automatically (see [Retries & Errors](errors.md)), but staying under the
limit is faster than being retried.

Before reaching for concurrency, check whether the questions could go in one request instead. Questions about
the same state are answered in parallel for the cost of one request; see
[Speculative Fan-Out](../patterns/fan-out.md).

## Designing for testability

Depend on the `JevApi` interface rather than `JevClient`, and pass it in:

```kotlin
--8<-- "ClientExamples.kt:testable"
```

`query` and `ask` both go through `JevApi.evaluate`, so a fake or mock that implements `evaluate` covers all
three, without a network. `models()` is the interface's other network call; stub it too if your code lists
models, returning a `ModelList`. The members that take `JevCallOptions` have default implementations that ignore
the options and call the plain ones, so a fake needn't implement them. A MockK mock does need them stubbed if the
code under test passes options or uses `withOptions`: `coEvery { jev.evaluate(any(), any(), any(), any()) }`. To
exercise the real client without a network, give it a Ktor `MockEngine` through the `engine` setting.

Build what the fake returns with `jevResult(body, questions)`, which maps a response body exactly as the client does (a
leading byte-order mark included), and `jevApiException(status)` for the error path, which reads the retry hint and the
`x-typesafe-request-id` from its `headers` as the client does. Recording a real response and replaying it keeps a
fixture honest, and a malformed one, or text that isn't a JSON object at all, still raises
`JevResponseValidationException`. A `QuestionSet` prints its ids, so a mock's "no answer found" message shows which set
it received.

A result answers only the handles of the question set it was built for. Code that builds its questions on every
call (inline handles, or a `JevQuery` class) sends a new set each time, so a MockK mock should build the result from
the set it received, `answers { jevResult(body, secondArg()) }`, rather than return one built in advance.
