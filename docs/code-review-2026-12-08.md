# jev4k code review: 0.4.2..HEAD

<!-- The summary and the issues each group by severity, and the summary's links need the <a id> anchors. -->
<!-- markdownlint-disable MD024 MD033 -->

Reviewed 2026-12-08: everything since the 0.4.2 tag, up to `a0c3445` ("Release 0.5.0"), the head of `develop`. That
covers the coding-agent skill and its evals (#37, #38), the AGENTS.md move (#36), the December API check (#35), Kotlin
2.5.0 (#34), the develop-based release flow (#31) and the 0.5.0 release commit (#39).

0.5.0 is merged into `develop` but not published: origin has no `0.5.0` tag, Maven Central has no 0.5.0 POM, and
`master` is still at `e2a5486`. The library code is sound. The two Medium findings are in the skill's guidance for
writing tests, which a user's coding agent follows. The marketplace serves `master`, so whatever the skill says when
0.5.0 is promoted is what users' agents get. Fixing #1 and #2 before publishing costs one small PR.

Every issue has a number. When one is fixed, tick its box in the summary and in the plan, and update the count
below in the same change.

**Status: 10 of 10 fixed.** No high, 2 medium, 1 low, 7 nit.

## Summary

### Medium

- [x] [#1](#issue-1) The skill's canned Score body has no `confidence`, which the mapper requires, so a test built
  from it fails when it reads the Score
- [x] [#2](#issue-2) The skill tells agents to gate a Choice on `topProbability`, but its canned Choice body leaves
  `probabilities` out and calls the map optional, so the gate reads 0.0 in tests

### Low

- [x] [#3](#issue-3) `topProbability`, `probability()` and `ranked()` silently give 0.0 or nothing when an answer
  has no `probabilities` (pre-existing; 0.5.0 makes `topProbability` the recommended gate)

### Nit

- [x] [#4](#issue-4) The Classification page still says "a confidence gate" above an example that gates on
  `topProbability`
- [x] [#5](#issue-5) The live Box test no longer names a model, so it follows `TYPESAFE_DEFAULT_MODEL`
- [x] [#6](#issue-6) `jvmTest`'s `agentDocs` inputs leave out `api/jev4k.api`, which `LlmEvalCasesTest` reads
- [x] [#7](#issue-7) `LlmEvalCasesTest`'s skill-indicator check accepts any grader containing `tool: Skill`, not only a
  `tool_used` one
- [x] [#8](#issue-8) `AgentSkillTest.frontMatter()` crashes without a closing `---` and understands only `>-` folding
- [x] [#9](#issue-9) `make release-promote` checks the tag locally, not that origin has it
- [x] [#10](#issue-10) The plugin README links to `../../docs/llm-evals.md`, outside the plugin directory

## Plan: order and grouping of fixes

Each group is one pull request into `develop`, and its issues are listed in the order to fix them. Tick an issue's
box here and in the summary in the same change, and tick a group's box once all of its issues are ticked.

### Before publishing 0.5.0

- [x] **1. Fix the skill's test guidance and the docs it points to.** Publish 0.5.0 from this PR's squash commit
  instead of `a0c3445`. Run `make tests` (`AgentSkillTest` holds the skill's blocks to their sections) and the strict
  site build.
  - [x] [#1](#issue-1) Add `"confidence"` to the Score body in `testing.md`, and say Choice and Score both need it
  - [x] [#2](#issue-2) Add a `probabilities` map to the Choice body in `ConsumerTest`'s `mock-jev-api` section, the
    skill's copy of it and the README's block; say in `testing.md` that it's needed whenever code reads
    `topProbability`, `probability()` or `ranked()`
  - [x] [#3](#issue-3) Document the empty-map result on `topProbability`, `probability()` and `ranked()` and on the
    Confidence page
  - [x] [#4](#issue-4) Reword "a confidence gate" to "a probability gate"
  - [x] [#10](#issue-10) Point the link at `https://github.com/pambrose/jev4k/blob/master/docs/llm-evals.md`

### Before promoting 0.5.0

- [x] **2. Check the tag on origin before moving `master`.** Folded into group 1's pull request (#40).
  - [x] [#9](#issue-9) Compare the local tag's commit with `git ls-remote origin refs/tags/$(VERSION)^{}` and refuse
    on a missing or different one

### Any time

- [x] **3. Tighten the agent-docs specs and the live Box test.** Folded into group 1's pull request (#40).
  - [x] [#6](#issue-6) Add `api/jev4k.api` to the `agentDocs` inputs, the comment above them and AGENTS.md
  - [x] [#7](#issue-7) Require `type(it) == "tool_used"` alongside `tool: Skill`
  - [x] [#8](#issue-8) Assert the closing `---` is found, with a message, and strip any block-scalar indicator
  - [x] [#5](#issue-5) Pin `model = "jev-1.14.0"` in the live Box test

## Issues

### Medium

<a id="issue-1"></a>

#### 1. The skill's canned Score body has no `confidence`

**Medium** · Coding-agent skill · small · `plugins/jev4k/skills/jev4k/references/testing.md:50`

**What's wrong.** The "Write the body in TypeSafe's answer shape" bullet gives
`{"type":"score","score":1.2,"probabilities":{"0":0.1,"1":0.6,"2":0.3}}` for a Score. `ResponseMapper` reads a Score's
`confidence` with `requiredDouble(obj, "confidence", path)` (`ResponseMapper.kt:122`), as it does a Choice's (line 106).

**Impact.** An agent following the skill writes a fixture that fails when the code under test reads the Score, with
`JevResponseValidationException` "answers.severity.confidence: missing", although the user's code is correct. The
failure points at the library, not the fixture.

**Fix.** Add `"confidence":0.8` (any value in 0..1) to the Score body, and say that Choice and Score bodies both need
`confidence`.

<a id="issue-2"></a>

#### 2. The canned Choice body leaves out the `probabilities` the recommended gate reads

**Medium** · Coding-agent skill, README · small · `plugins/jev4k/skills/jev4k/references/testing.md:49`,
`src/jvmTest/kotlin/com/pambrose/jev4k/ConsumerTest.kt:104`, `README.md:677`

**What's wrong.** `SKILL.md:139` and the `agents-md` block (`CodingAgent.txt:48`) tell agents to gate a Choice on
`topProbability`, not `confidence`. `testing.md` gives `{"type":"choice","choice":"<option key>","confidence":0.9}`
for a Choice "with an optional `"probabilities"` map", and the `mock-jev-api` section and the README's block show the
same body without one. With no map, `topProbability` is `0.0` (#3).

**Impact.** This is the `typed-query-test` eval's scenario: `classify` returns null below a probability threshold,
and the test checks a confident answer. An agent that copies the documented body gets `null` on the confident path and
a failing test. That eval's `criteria-test.md:15` already expects the test to give "the probabilities the classifier
reads", so the skill contradicts its own grader.

**Fix.** Add a `probabilities` map to the Choice body in all three places (the skill's block is a copy of the
`ConsumerTest` section, so change the section and copy it), and replace "optional" in `testing.md` with: needed
whenever the code reads `topProbability`, `probability()` or `ranked()`; the API always sends it.

### Low

<a id="issue-3"></a>

#### 3. `topProbability` silently reads 0.0 when an answer has no `probabilities`

**Low** · Answers · small · `src/commonMain/kotlin/com/pambrose/jev4k/Answers.kt:57`,
`src/commonMain/kotlin/com/pambrose/jev4k/internal/ResponseMapper.kt:196-198`

**What's wrong.** The mapper accepts a Choice without `probabilities` (`optionalObject(...).orEmpty()`), and
`topProbability` falls back to `0.0`, `probability()` to `0.0` and `ranked()` to an empty list. This predates 0.4.2;
what changed is that 0.5.0's docs and skill make `topProbability` the gate to use.

**Impact.** The API always sends `probabilities` over every option (`jev-docs/jev-api.md:165`), so this only bites
hand-written fixtures, which is exactly #2. A gate on 0.0 sends every decision down the "unsure" path, with nothing
reported.

**Fix.** Recommended: document it, on the three members' KDoc and on the Confidence page next to the `topProbability`
guidance, alongside #2. Making the map required would turn #2's bodies into errors, which is clearer but breaks
every existing fixture that leaves it out, so it isn't worth a behavior change in a patch.

### Nit

<a id="issue-4"></a>

#### 4. The Classification page still says "a confidence gate"

**Nit** · Docs site · trivial · `website/jev4k/docs/patterns/classification.md:10`

The prose says a single Choice "plus a confidence gate" is all you need. The `taxonomy-walk` example below it was
changed in this range to gate on `topProbability` with `minProbability` (`ClassificationExamples.kt:50`), and the
Confidence page explains why. Reword to "a probability gate".

<a id="issue-5"></a>

#### 5. The live Box test follows `TYPESAFE_DEFAULT_MODEL`

**Nit** · Tests · trivial · `src/jvmTest/kotlin/com/pambrose/jev4k/LiveSmokeTest.kt:85`

The test dropped `model = "jev-preview"` and now uses the default, `jev-latest`, which is Jev 1.14. A `.env` that pins
`TYPESAFE_DEFAULT_MODEL` to an older model (`.env.example` has the line, commented) sends the Box to a model without
it, and `make live-tests` fails for a reason unrelated to the code. `JavaInterop.java:109` pins `jev-1.14.0`; do the
same here.

<a id="issue-6"></a>

#### 6. `jvmTest`'s `agentDocs` inputs leave out `api/jev4k.api`

**Nit** · Build · trivial · `build.gradle.kts:512-520`

`LlmEvalCasesTest` reads `api/jev4k.api` (`API_DUMP`, line 74) for the API names no prompt may use, but the inputs, the
comment above them and AGENTS.md's Coding agents section don't list it. In practice an API change also changes the
compiled classes, and `make tests` passes `--rerun`, so the gap shows only in a plain `./gradlew jvmTest` run after
`make abi-update`. Add the file to all three.

<a id="issue-7"></a>

#### 7. The skill-indicator check doesn't check the grader's type

**Nit** · Tests · trivial · `src/jvmTest/kotlin/com/pambrose/jev4k/LlmEvalCasesTest.kt:45`

The check passes for any grader whose text contains `tool: Skill`, such as an `llm` grader that mentions it, while
AGENTS.md says each case has "a `tool_used` Skill grader". Require `type(it) == "tool_used"` as well.

<a id="issue-8"></a>

#### 8. `AgentSkillTest.frontMatter()` crashes on a missing `---` and reads only `>-`

**Nit** · Tests · small · `src/jvmTest/kotlin/com/pambrose/jev4k/AgentSkillTest.kt:59`

Without a closing `---`, `indexOf` returns -1, `end` is 0 and `subList(1, 0)` throws "fromIndex(1) > toIndex(0)", which
doesn't say what's wrong. A description written with `>`, `|` or `|-` keeps the indicator in its value, so its length
and contents are measured wrongly. Assert `end > 0` with a message, and strip any block-scalar indicator.

<a id="issue-9"></a>

#### 9. `make release-promote` doesn't check that origin has the tag

**Nit** · Release tooling · small · `Makefile:311-313`

The target's help and step 7 of the checklist say to run it after the tag is pushed, but it only resolves the local
tag. If the push was forgotten, `master` moves while the javadoc jar's source links (`tree/<version>`) lead nowhere,
and a local tag that differs from origin's would promote the wrong commit. Compare the local tag's commit with the
peeled `git ls-remote origin refs/tags/$(VERSION)^{}` and refuse on a missing or different one. 0.5.0 is the first
release to run it, so this is worth doing first.

<a id="issue-10"></a>

#### 10. The plugin README links outside the plugin directory

**Nit** · Coding-agent plugin · trivial · `plugins/jev4k/README.md:39`

`[docs/llm-evals.md](../../docs/llm-evals.md)` resolves on GitHub but not in a user's plugin cache, which holds only
`plugins/jev4k` (the reason AGENTS.md gives for the subdirectory). Use the absolute `blob/master` URL.

## Method and evidence

- Ran `/code-review high 0.4.2..HEAD`, which returned ten findings, then checked each against the source before
  writing it down: `ResponseMapper.kt` (lines 105-123, 196-198), `Answers.kt`, `testing.md`, `SKILL.md`,
  `CodingAgent.txt`, `ConsumerTest.kt`, `README.md`, `LiveSmokeTest.kt`, `.env.example`, `JevConfig.kt`,
  `ClassificationExamples.kt`, `build.gradle.kts`, `LlmEvalCasesTest.kt`, `AgentSkillTest.kt`, the Makefile and the
  plugin README. All ten hold. #3 and #6 are milder than first reported, as their entries say.
- `git diff 0.4.2..HEAD` confirmed which findings the range introduced: `topProbability` itself is unchanged
  (pre-existing), and the Classification prose is unchanged while its example moved to `topProbability`.
- Release state: `git ls-remote --tags origin` ends at `0.4.2`, `origin/master` is `e2a5486`, and
  `repo1.maven.org/.../jev4k/0.5.0/jev4k-0.5.0.pom` returns 404.
- Not run: the test suites, the site build, and the `typed-query-test` eval with a fixed skill.
