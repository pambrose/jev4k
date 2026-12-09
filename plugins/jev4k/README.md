# jev4k Skill

A skill for coding assistants that write Kotlin or Java code with [jev4k](https://jev4k.com/), the Kotlin
Multiplatform client for TypeSafe's Jev model. It helps an assistant:

- add the dependency, with the right coordinates for Gradle and Maven;
- ask questions inline with `jev.query { }` or declare them in a typed `JevQuery`;
- read the answers, and gate on the probability the code acts on;
- send images and ask Box questions;
- handle errors, and call jev4k from Java;
- test the code with a mocked `JevApi`, without a key or the network.

Its examples are the documentation's, which the project's build compiles and tests, and it describes the release its
version gives. For designing the questions themselves, pair it with TypeSafe's own `typesafe-ai` skill.

## Installing It

In Claude Code:

```text
/plugin install jev4k --marketplace pambrose/jev4k
```

Or add the marketplace, then install the plugin:

```text
/plugin marketplace add pambrose/jev4k
/plugin install jev4k@jev4k
```

From a shell, `claude plugin marketplace add pambrose/jev4k`, then `claude plugin install jev4k@jev4k`.

The skill is in the [Agent Skills](https://agentskills.io/) format, so another assistant that reads that format can
use [`skills/jev4k`](skills/jev4k/) as it is: copy the directory to where the assistant reads skills.

## Evals

[`evals/`](evals/) holds the cases `make llm-evals` runs, with the skill and without it, through `claude plugin eval`.
They run Claude Code at a cost, so CI doesn't run them;
[`docs/llm-evals.md`](https://github.com/pambrose/jev4k/blob/master/docs/llm-evals.md) describes them.
