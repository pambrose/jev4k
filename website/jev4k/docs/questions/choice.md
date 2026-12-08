---
icon: lucide/list
---

# Choice

A **Choice** picks one option from a set you define. Its answer has the most likely option (`choice`), the
probability of every option (`probabilities`, summing to 1), and a `confidence` from 0 to 1 that says how far the
winner sits above an even split.

```kotlin
--8<-- "ChoiceExamples.kt:basic"
```

Option names and their descriptions are both sent to the model, so write descriptions that separate the
options from each other.

## Undescribed options

When an option's name says it all, leave it undescribed; it's sent as `null`:

```kotlin
--8<-- "ChoiceExamples.kt:undescribed"
```

In a builder, `"key" means "description"`, `option(key, description)`, `option(key)` and `options(vararg keys)`
all add options. Option keys must be unique.

## Always offer a way out

Some option always wins a Choice, even when none of them fits, because the probabilities sum to 1. If the list
might not cover every input, pair the Choice with a Noul that asks whether any option fits, and read the Choice
only when the Noul is a clear yes:

```kotlin
--8<-- "ChoiceExamples.kt:escape"
```

TypeSafe found this companion Noul usually works better than an `other` or `none` option, which competes with the
real options for probability: an input partly about one option and partly about something else splits between
the two, and neither number tells your code what to do. An explicit escape option still fits when "none of these"
is an answer in its own right, such as when picking a value from candidates; see
[Extraction](../patterns/extraction.md). For a search, see [Search & Ranking](../patterns/search.md#line-search).

## Reading the distribution

The runner-up often matters as much as the winner:

```kotlin
--8<-- "ChoiceExamples.kt:distribution"
```

`confidence` is *not* the winner's probability, but it depends on nothing else: it rescales that probability so
that an even split across the options is 0 and certainty is 1. A winner at 0.45 with a runner-up at 0.44 gets the
same confidence as a winner at 0.45 with the rest scattered thinly, so when the runner-up matters, read it from
`ranked()` or `probabilities`, as above. See [Confidence & Thresholds](../results/confidence.md).

A string-keyed Choice returns the option the server chose as it was sent, even one the question didn't declare, as
both official SDKs do. An [enum-backed Choice](../queries/enums.md) can't hold an undeclared option, so reading one
throws a `JevResponseValidationException` instead.

## Speculative questions

Ask the follow-up Choices you *might* need in the same request, and let code read only the relevant one:

```kotlin
--8<-- "ChoiceExamples.kt:speculative"
```

This costs a few extra input tokens and saves a second round trip. See
[Speculative Fan-Out](../patterns/fan-out.md).

## Many options

Options are cheap. Give the model the full list of categories, teams or products rather than a shortlist. A
Choice takes up to 255 options, so a list that gets an `other` added can hold up to 254:

```kotlin
--8<-- "ChoiceExamples.kt:many-options"
```

TypeSafe reports that a Choice works reliably up to about 240 options. For larger sets, go level by level
through a hierarchy or rank in stages; see [Classification](../patterns/classification.md).

Order matters too: TypeSafe has seen Jev lean toward the option that comes first. For a decision that counts,
check that the answer holds with the options reordered. An enum-backed Choice offers its constants in declaration
order, so build that check from a reordered list of string options.

## Enum options

`choice<E>()` offers every constant of an enum and answers with the constant itself:

```kotlin
--8<-- "Shared.kt:team"
```

```kotlin
--8<-- "TypedQueryExamples.kt:object-query"
```

See [Enum Choices](../queries/enums.md) for descriptions, custom option keys and structured entries.
