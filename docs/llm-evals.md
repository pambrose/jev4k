# Coding-Agent Evals

The jev4k plugin (`plugins/jev4k`) gives a coding assistant a skill for writing code with jev4k. Its evals check that
the skill helps: each case asks Claude Code for a small piece of work with jev4k, starting from an empty directory, once
with the plugin and once without it, and grades what it wrote. `make llm-evals` runs them through
`claude plugin eval`.

They cost money, since every run is a full Claude Code session plus an LLM judge, so CI never runs them. A run uses
the login your Claude Code sessions use: with a Claude subscription it counts against the plan's usage limits, and with
`ANTHROPIC_API_KEY` set it bills the API account. The report's costs, and `MAX_COST`, are list-price estimates either
way. Run them by hand after changing the skill, and after each release, whose docs the skill follows.

## Running them

```bash
make llm-evals                          # every case, three runs each, with and without the plugin
make llm-evals CASE=image-box RUNS=1    # one case, one run per arm
make llm-evals MAX_COST=5               # stop once the pass's estimated cost reaches $5
make llm-evals PUBLISH=1                # also publish the HTML report to claude.ai
```

`MODEL` and `JUDGE_MODEL` pick the models, `JOBS` runs cases in parallel, and `ABLATION=none` skips the run without the
plugin. Results land in `plugins/jev4k/evals/results/`, which git ignores; `--keep-temp` keeps each run's working
directory, so what the agent wrote can be read after a failure.

## The cases

Each case is a directory under `plugins/jev4k/evals/`: a `prompt.md`, with the run's limits in its front matter, and
`graders/*.md`, each a `file_exists`, `regex`, `llm` or `tool_used` check. Every case has an `llm` judge and a
`tool_used` grader that records whether the skill loaded; with both arms running, that grader is an indicator, not part
of the score.

| Case               | The request                                                                   | What the graders check                                                                                                                                    |
|--------------------|-------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------|
| `inline-triage`    | A Kotlin function that says whether a support message is urgent, and its team | `com.pambrose.jev4k:jev4k`, never `com.pambrose:jev4k`; `JevClient`; no key in the code; a Noul band; a team gated on `topProbability`; errors not hidden |
| `typed-query-test` | A typed email classifier with an enum Choice, and its unit test               | `: JevQuery()` and `choice<EmailKind>`; a gate on `topProbability`; a test that mocks `JevApi` with `jevResult`, with keys as the enum sends them         |
| `java-blocking`    | A Java command-line tool that prints `REFUND`, `NO_REFUND` or `UNSURE`        | `jev4k-jvm` in the POM; the blocking API with `Unit.INSTANCE`; a Noul band; no Kotlin-only API; `InterruptedException` handled                            |
| `image-box`        | A Kotlin function that finds a forklift in a photo                            | `@OptIn(ExperimentalJevImages::class)`; the image attached; a companion Noul before the Box; no model older than Jev 1.14                                 |

`LlmEvalCasesTest` keeps the cases honest: every case has a prompt, a judge and the skill indicator; every grader is a
type `claude plugin eval` runs; no prompt names the skill, the docs site, a coordinate or an API name, which would tell
the run without the skill what the skill would have; and no grader names a release, which would fail correct work on
the next one.

## Results

No pass has been recorded yet. After a pass, note its date, the models, the cost, and each case's score with and
without the plugin here, and turn any failure that the skill should have prevented into a fix to the skill.
