---
icon: lucide/sliders-horizontal
---

# Confidence & Thresholds

The answer tells you *what*; the probabilities tell you *whether to act on it*. A system that can say "I'm not
sure" is one you can build safe automation on.

## Probability versus confidence

- **Noul**: `noul` is the probability of yes. There's no separate confidence; a value near 0.5 is the
  model saying "I can't tell".
- **Choice / Score**: `probabilities` is the full distribution, and `confidence` (0–1) summarizes it: 1 when all
  of the probability is on one answer, 0 when it's spread evenly.

Confidence is not the winner's probability, and the two kinds are worked out differently:

- A **Choice**'s confidence rescales the winner's probability so that an even split across the options is 0 and
  certainty is 1. Nothing else counts, so a winner at 0.45 with a runner-up at 0.44 and a winner at 0.45 with the
  rest scattered thinly get the same confidence. When a near-tie matters, compare the top two entries of
  `ranked()`.
- A **Score**'s confidence also counts how far the probability sits from the most likely level: probability on a
  neighboring level lowers it less than the same probability on a distant one.

## What to put a threshold on

Confidence says how concentrated the distribution is, not how likely the answer is to be right. Gate on the
probability of the answer your code will act on:

- **Noul**: `noul` itself. 0.7 and 0.3 are good starting thresholds, and the band between them is an outcome of
  its own.
- **Choice**: `topProbability`, the probability that the chosen option is right. A rule that acts above 0.9 says
  "act when the chance of the wrong option is under 10%". The same `confidence` stands for different
  probabilities as the number of options changes: 0.5 is a top probability of 0.75 with two options, 0.67 with
  three, and 0.55 with ten. The API always sends a Choice's `probabilities`, but a hand-written test body without
  them gives a `topProbability` of 0.0, so a test of the confident path needs them.
- **Score**, when the decision turns on one level: that level's entry in `probabilities`.

`confidence` is the better check when the question is whether a Score is clear enough to act on at all. It drops
as probability spreads toward distant levels, which `score`, a weighted average, can hide. TypeSafe moved its
guidance from `confidence` to probability in late 2026. Some of its cookbooks, and the examples here that
follow them, still gate on `confidence`. With a fixed number of options that works too, since `confidence` is
then a rescaling of the top probability.

## Three bands

A useful starting point splits the probability of the option your code will act on into three ranges, each with
its own behavior:

```kotlin
--8<-- "ConfidenceExamples.kt:bands"
```

For a Noul, `band()` does the same with the probability of yes; see
[Noul](../questions/noul.md#turning-probabilities-into-decisions).

## Thresholds scale with risk

A threshold isn't one number. Different actions in the same system deserve different bars, depending on what
it costs to get them wrong:

```kotlin
--8<-- "ConfidenceExamples.kt:risk-scaled"
```

None of these thresholds moves money on its own. A hesitant command can still have a clear intent, so even a
transfer request the model is sure of goes to the user to confirm.

## Falling back to a coarser answer

With hierarchical labels, an uncertain fine-grained answer can still yield a confident coarse one. In
TypeSafe's SEC-filing example, answers above 0.9 confidence were right 90% of the time and those below only
40%. Reporting the uncertain half at the parent level raised the useful answers from 39 of 60 to 48 of 60. The
example keeps the cookbook's `confidence` gate; with one fixed set of options, it could be written on
`topProbability` instead.

```kotlin
--8<-- "ConfidenceExamples.kt:fallback"
```

## Combining answers

When a decision uses several answers, its certainty is bounded by the weakest one:

```kotlin
--8<-- "ConfidenceExamples.kt:weakest-link"
```

## Choosing thresholds

- **Start conservative, then tune on labeled examples.** Plot the probability you gate on against accuracy on
  your own data.
- **Tie thresholds to a model version.** When you pin a model, tuned thresholds stay valid; moving to a new
  release means re-checking them. See [Choosing a model](../client/calls.md#choosing-a-model).
- **Expect small run-to-run variation.** Identical requests usually return identical values, but borderline
  answers can shift slightly, so don't set a threshold razor-close to your typical values.
- **Ignore uncertainty that doesn't matter.** An uncertain answer to a
  [speculative question](../patterns/fan-out.md) your code isn't using needs no handling. Likewise, when several
  options would be acceptable, a split between them is harmless.
