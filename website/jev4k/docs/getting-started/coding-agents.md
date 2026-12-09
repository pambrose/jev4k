---
icon: lucide/bot
---

# Using a Coding Agent

A coding agent, such as Claude Code or Codex, that writes code with jev4k can read jev4k's own instructions as it
works: a skill to install, an index of these docs, and a block of rules to keep in your app's repository. Check what it
writes as you would check your own.

## Install the skill

The jev4k skill helps a coding agent:

- add the dependency, with the right coordinates for Gradle and Maven;
- ask questions inline, or declare them in a typed `JevQuery`;
- read the answers, and gate on the probability the code acts on;
- send images and ask Box questions;
- handle errors, and call jev4k from Java;
- test the code with a mocked `JevApi`, without a key or the network.

Its code examples are these docs', which jev4k's build compiles and tests, and it describes the release its version
gives. In Claude Code:

```text
--8<-- "CodingAgent.txt:install-plugin"
```

Or add the marketplace, then install the plugin:

```text
--8<-- "CodingAgent.txt:install-marketplace"
```

Or from a shell:

```bash
--8<-- "CodingAgent.txt:install-shell"
```

### Other coding agents

The skill is in the [Agent Skills](https://agentskills.io/) format, so another coding agent that reads that format can
use its directory,
[`plugins/jev4k/skills/jev4k`](https://github.com/pambrose/jev4k/tree/master/plugins/jev4k/skills/jev4k), as it is.
Copy it to the folder where the agent reads skills; its documentation names the folder. From your app's repository:

```bash
--8<-- "CodingAgent.txt:copy-skill"
```

### TypeSafe's skill

TypeSafe publishes a skill of its own, `typesafe-ai`, on designing an integration with Jev: the state, the questions,
their criteria and the thresholds. It doesn't know jev4k's API, and the jev4k skill doesn't repeat its advice, so the
two work well together. Its [installation guide](https://docs.typesafe.ai/agent-skill#installation) covers Claude Code
and other agents.

## The docs for agents

- [`llms.txt`](../llms.txt), at `https://jev4k.com/llms.txt`, describes jev4k in a few paragraphs, then links every
  page of these docs with a line on what it covers. Point a coding agent without the skill at it before it starts; the
  rules below do that for every session.
- The [KDocs](../api.md) list every public type and function.
- [Context7](https://context7.com/pambrose/jev4k) indexes jev4k's docs. Its chat answers questions on every page of
  this site, and an agent with Context7's MCP server can look jev4k up as `/pambrose/jev4k`.

## Rules for your app's AGENTS.md

A coding agent reads the instructions in a repository's `AGENTS.md` at the start of every session; Claude Code reads
it too when the repository has no `CLAUDE.md`. Paste this block into your app's, so the agent reads jev4k's docs before
it writes code with jev4k, and avoids the mistakes that make an answer mean something it doesn't:

```markdown
--8<-- "CodingAgent.txt:agents-md"
```

## Check what it wrote

1. **It builds.** The coordinates resolve, and every image or Box declaration carries
   `@OptIn(ExperimentalJevImages::class)` or the module's opt-in.
2. **Its tests need no key.** They pass the code a mocked `JevApi` that answers with `jevResult`, as in
   [Designing for testability](../client/calls.md#designing-for-testability).
3. **Its thresholds read the right number.** A Noul gates on `noul`, a Choice on `topProbability`, and the uncertain
   middle has a path of its own; see [Confidence & Thresholds](../results/confidence.md).
4. **It works on real inputs.** Run it against the live API with your key, on a few representative cases, hard ones
   and ones whose answer is no. Each call spends a few tokens.
