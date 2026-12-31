# Changelog

All notable changes to jev4k are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). Narrative notes for each release are in
[RELEASE_NOTES.md](RELEASE_NOTES.md).

## [Unreleased]

### Changed

- `make release` no longer waits until Maven Central serves the release, which could take 30 minutes. The publish
  already waits until Central has validated the upload, and fails if it's rejected, so the tag, `master` and the GitHub
  release follow at once. They can name a version that doesn't resolve for the first half hour. If a run stops before
  the tag, answering `s` at the publish prompt skips an upload an earlier run made; it replaces `w`, which waited for
  it.
- `make release` approves the jev4k.com deploy its GitHub release starts, with the maintainer's `gh` login, instead of
  asking them to approve it on GitHub, and fails if the deploy does. It waits about 3 minutes for the docs build. Any
  other deploy still needs an approval on GitHub.

## [0.5.2] - 2026-12-31

A maintenance release. The library's API is unchanged from 0.5.1, and one dependency moves: Ktor to 3.6.3, a patch
release. Everything else below is build, release and documentation tooling.

### Added

- `make release-check` checks, without changing anything, that a release is ready: the release documents name the
  version `gradle.properties` holds, it isn't tagged or on Maven Central yet, `master` can fast-forward to the commit,
  and the signing key and Central's keychain entries exist. It reports every problem at once.
- `make release` runs steps 6 and 7 of the release checklist from the merged release commit: it asks before
  publishing, publishes, stops the daemons that saw the credentials, waits until Central serves the release, tags and
  pushes the commit, moves `master` with `make release-promote`, and creates the GitHub release from
  `RELEASE_NOTES.md`. A step already done is skipped, so a run that failed partway is resumed by running it again.
  It stops, before publishing or before tagging, if the checkout changes while it asks or builds. Answering `w`
  instead of publishing waits for a version an earlier run uploaded.
  `.claude/settings.json` makes Claude Code ask before running it, as for the other publishing targets.
- `make advisories` checks the libraries jev4k ships against GitHub's advisory database and the security advisories in
  each library's own GitHub repository, which the database can lack. It runs the `com.pambrose.advisories` 1.3.0 Gradle
  plugin. `make release` runs it before it publishes, and a new Advisories workflow runs it every Monday on `master`, so
  an advisory published since the last release shows up before the next one.

### Changed

- The default `User-Agent` is `jev4k/0.5.2`.
- Ktor is 3.6.3 (from 3.6.2), a patch release, for `ktor-client-core` and every engine (CIO on the JVM, Darwin, Curl
  and WinHttp). It's an `api` dependency, so an application's classpath moves with it. Among its fixes, cancelling a
  request on Curl, the default engine of the Linux native targets, now aborts the transfer. kotlinx-io stays at 0.9.3,
  the version Ktor 3.6.3 brings, and kotlinx.coroutines at 1.11.0.
- The tests run on Kotest 6.3.0 (from 6.2.7).
- The publishing targets' credential checks only look up the keychain entries instead of reading their values, so
  they no longer set off a keychain prompt for each entry before the publish asks again. The publish itself stops
  before the build, naming the entry, if a value is empty or can't be read.
- The publishing targets run Gradle with `--no-daemon`, so no daemon is left holding the signing key and Central's
  token, even after a Ctrl-C.
- The documented command for adding Central's keychain entries passes `-T ""`, so macOS asks before each read.
  Without it, any program running as the same user could read them silently.
- `make release-promote` succeeds, changing nothing, when `master` already contains the release, as when a hotfix was
  merged on top of it.
- `settings.gradle.kts` lists Maven Central after the Gradle Plugin Portal again. The portal redirects some plugins,
  KSP among them, to Central, and twice on 2026-12-16 a CI job failed because the portal reported KSP 2.3.16 as not
  found; Gradle now tries Central next.

### Removed

- The Context7 chat button on every page of jev4k.com, and the docs' links to Context7.

## [0.5.1] - 2026-12-16

The library's API, behavior and dependencies are unchanged from 0.5.0. The docs follow Jev 1.16, TypeSafe's first
long-term-support model, and gain a Compatibility page and a section on TypeSafe's US-only endpoint. Everything else
below is build, CI and documentation tooling.

### Added

- A Compatibility page (Getting Started → Compatibility) lists the hosted APIs, self-hosted servers and gateways
  whose makers say they serve TypeSafe's System One API, as of December 2026: 24 of them, each with the base URL, API
  key and model that point jev4k at it, what its maker says differs from Jev, and a link to the maker's own docs. The
  page says jev4k hasn't tested any of them. Cloudflare's Clef models, which Workers AI serves at a path `baseUrl`
  can't reach, get a section listing the endpoints that serve them on `/v1/systemone`. The switch settings are compiled
  snippets: a `compatible-endpoint` builder example, an environment block per endpoint in `ClientConfig.txt`, and a
  builder for Nace Drex, which needs an `X-Nace-Legend: object` header for jev4k to read its Score answers.
- The Configuration page's "Running with Ollaya" section moved to the new page, and Configuration links to it, as do
  the Installation page's iOS note, the README, `llms.txt` and the jev4k skill. The README's Ollaya section says what
  Ollaya says of itself rather than that jev4k works with it, and its block exports the three variables.

### Changed

- Every section of the documentation site's navigation now has a plain group title. The site no longer turns on
  `navigation.indexes`, which made the Overview, Questions and Patterns titles links to their first pages, drawn with
  those pages' icons, and left Home, Choosing a Type and the Patterns overview out of the nav. They're listed again,
  at the same URLs.
- The build no longer uses the author's convention plugins (`com.pambrose.kotlinter`, `com.pambrose.envvar`). It
  applies kotlinter directly, at 6.0.0 (from 5.7.0, which the plugins' 1.1.10 applied), with the same checkstyle and
  plain reporters, and loads `.env` into the `Test` and `JavaExec` tasks itself, parsing it as the plugin did.
  `settings.gradle.kts` no longer adds Maven Central for plugins, since every plugin the build applies is on the
  Gradle Plugin Portal.
- kotlinter 6.0.0 runs ktlint 2.0, whose `when-entry-bracing` rule braces every branch of a `when` once one branch
  spans several lines. The one multiline branch in `jsonOf` and in the request mapping each moved into a helper, so
  those `when`s keep their one-line branches. The library's behavior is unchanged.
- The build runs on Gradle 9.9.4 (from 9.9.3).
- The non-JVM tests run on KSP 2.3.16 (from 2.3.15), which the Kotest plugin uses to generate their entry points.
- The documentation site builds with Zensical 0.1.6 (from 0.1.4), `zensical-ui` 0.0.45 (from 0.0.44),
  pymdown-extensions 14.0 (from 13.1.2) and PyYAML 6.0.5 (from 6.0.4).
- The docs and examples follow Jev 1.16 (`jev-1.16.0`), which TypeSafe released on 2026-12-16 as its first
  long-term-support ("LTSafe") model, available until at least 2028-12-16. The examples that show pinning a model, the
  Java example and the live Box test pin `jev-1.16.0` (from `jev-1.14.0`, which TypeSafe expects to deprecate soon).
  The Concepts page says `jev-latest` still points to `jev-1.14.0` and `jev-preview` to `jev-1.16.0`, and what LTSafe
  promises. "Box needs Jev 1.14" now says "or later", in the `BoxQuestion` KDoc and the skill too, and the long-context
  header is described as working on every current Jev version. jev4k's default model is still `jev-latest`.
- The Configuration page has a Regional endpoints section, and the README a paragraph, on TypeSafe's US-only endpoint,
  `https://api.us.typesafe.ai`, which `baseUrl` or `TYPESAFE_BASE_URL` selects at 1.1× the usual rate. TypeSafe has
  announced that the default endpoint will also process requests in the EU and APAC from mid-January 2027.
- The README's long-context paragraph says the header only raises the limits, and that it's a longer request that is
  slower and may be less accurate, as the Making Calls page has since 0.5.0.
- The cached TypeSafe docs notes in `jev-docs/` are refreshed to 2026-12-16: Jev 1.16, LTSafe, the aliases, the US-only
  endpoint, and notes on the five cookbooks the site gained. `refresh.sh` strips the YAML front matter TypeSafe's pages
  now start with. `docs/api-check-2026-12-16.md` records the check.

### Security

- The js and wasmJs test toolchains pin patched versions of the npm packages Dependabot flagged: `ws` 8.23.1 (from
  8.21.0), `glob` 14.0.7 (from 10.5.0) and `minimatch` 11.0.10 (from 9.0.9), and `brace-expansion` moves with
  minimatch to 5.1.2 (from 2.1.7). glob 14 no longer brings in `cross-spawn`, so its Windows command-injection
  advisories no longer apply. Dependabot can't open these updates itself, since `kotlin-js-store/` holds only the
  lockfiles, without a `package.json`. All of them come in through the Node.js test tooling, and none is part of a
  published artifact.
- CI uploads coverage to Codecov from a `coverage` job of its own, which builds nothing, with a short-lived GitHub
  OIDC token instead of the `CODECOV_TOKEN` secret. The upload used to be the build job's last step, after code from
  the branch had already run with the token in reach.
- Merges into `develop` and `master` need an approving review, which the maintainer bypasses as an admin, only admins
  can create, move or delete a tag, and each jev4k.com deploy waits for the maintainer's approval. `AGENTS.md` and the
  release checklist describe the steps that changed.

## [0.5.0] - 2026-12-08

The library's API and behavior are unchanged from 0.4.2. jev4k is now built with Kotlin 2.5.0, so a multiplatform
project needs Kotlin 2.5 or later, and there is no longer a `watchosArm32` artifact. New is a Claude Code plugin whose
jev4k skill teaches coding agents to write and test code with jev4k, with a Using a Coding Agent page to go with it,
and the docs follow TypeSafe's December guidance. Everything else below is build, release and documentation tooling.

### Added

- A Claude Code plugin with a jev4k skill, which teaches a coding agent to write and test code with jev4k: the
  coordinates for Gradle and Maven, inline and typed queries, the probability to gate on, images and Box, errors,
  Java, and testing with a mocked `JevApi`. The repository is its marketplace, so
  `/plugin install jev4k --marketplace pambrose/jev4k` installs it, and the marketplace serves `master`, the last
  release. The skill is in the Agent Skills format, so other coding agents can use its directory as it is. Its code
  blocks are sections of the compiled docs examples, and `AgentSkillTest` fails when one drifts, when a link misses a
  page or a section of the docs site, or when the plugin's version isn't the release the docs' dependency blocks name.
- A Using a Coding Agent page on the docs site: installing the skill, using it with other agents and with TypeSafe's
  own skill, `llms.txt`, and a block of rules to paste into an app's `AGENTS.md`. The README, in a tip under its first
  example and a section of its own, and the docs home page point to it, and `llms.txt` lists it. `LlmsTxtTest` checks
  that `llms.txt` links every page and that each link reaches its page and section.
- Four `claude plugin eval` cases for the skill, run by hand with `make llm-evals` at a cost, with the skill and
  without it; `docs/llm-evals.md` describes them. `LlmEvalCasesTest` checks that no prompt gives the answer away.

### Changed

- The default `User-Agent` is `jev4k/0.5.0`.
- jev4k is built with Kotlin 2.5.0 (from 2.4.21), so its POMs depend on `kotlin-stdlib` 2.5.0, and Kotest's processor
  runs on KSP 2.3.15 (from 2.3.14) for the non-JVM tests. A multiplatform project now needs Kotlin 2.5 or later, while
  a JVM-only project can still use 2.4, as the Installation page now says.
- jev4k no longer publishes a `watchosArm32` artifact: Kotlin 2.5.0 no longer compiles for that target
  ([native target tiers](https://kotl.in/native-targets-tiers)), so 0.4.2's `jev4k-watchosarm32` is the last. The
  other watchOS targets (`watchosArm64`, `watchosDeviceArm64` and `watchosSimulatorArm64`) are unchanged.
- The js and wasmJs tests run on Kotlin 2.5.0's JS test toolchain, mocha 11.8.0 (from 11.7.6) and kotlin-web-helpers
  3.5.4 (from 3.3.0); the npm pins in `build.gradle.kts` still apply.
- The KDocs are built with Dokka 2.3.1 (from 2.3.0), and the tests use MockK 1.14.13 (from 1.14.12).
- Pull requests go to a new `develop` branch, and `master`, the default branch GitHub shows visitors, holds the last
  release, so the README's install lines and the files the docs site links to never name a version Maven Central
  doesn't serve. Once Central serves a release and its tag is pushed, `make release-promote` fast-forwards `master` to
  it, before the GitHub release deploys the site (refusing a tag origin doesn't have, or has on another commit), and
  `make publish-maven-central` refuses a commit `master` couldn't fast-forward to. CI, the docs build and zizmor run on pushes to both branches, Dependabot's updates go to `develop`,
  the docs site's edit links open `develop`'s pages, and a new `Base Branch` check fails a pull request into `master`
  that isn't from a `hotfix/` branch. The release checklist's new Hotfixes section has the path for a fix the last
  release can't wait for, and the Branches section of `AGENTS.md` (then `CLAUDE.md`) has the rules. The README's
  Development section says where pull requests go, and points a coding agent working on jev4k to `AGENTS.md`.
- CI uses `zizmorcore/zizmor-action` 0.9.2 (from 0.9.1), which runs zizmor 1.33.1 (from 1.33.0).
- The Images page gives the API's minimum image side as 280 pixels, the limit TypeSafe now documents and enforces (it
  was 256), and `HotDogPhotosTest` holds the example's photos to it. jev4k still leaves pixel sizes to the API, which
  rejects a smaller image with a 400.
- Box examples and docs name `jev-latest`, which TypeSafe has since moved to Jev 1.14, instead of `jev-preview`, which
  TypeSafe defines as the newest release, official or not. The README's and the Images page's Box examples use the
  default model, the Java example and the live Box test pin `jev-1.14.0`, and the `BoxQuestion` KDoc says "Box needs
  Jev 1.14 (`jev-latest` or `jev-1.14.0`)". The Concepts page says both aliases point to `jev-1.14.0` for now.
- The cached TypeSafe docs notes in `jev-docs/` are refreshed to 2026-12-07: the OpenAPI-generated API reference,
  optional `instructions` in the spec, the 280-pixel image minimum, probability-first gating, the new patterns, Python
  SDK 0.7.6, and notes on the 11 cookbooks the site gained. `docs/api-check-2026-12-07.md` records the check.
- The docs gate on the probability of the answer code acts on, `topProbability` for a Choice, rather than on
  `confidence`, as TypeSafe's guidance now does. This covers the README, the Confidence & Thresholds page (a new "What
  to put a threshold on" section, and the bands and risk-scaled examples), the Routing page's intent router and its
  "Routing by probability" section (formerly "Confidence-gated routing"), and the taxonomy walk, whose option count
  changes from level to level. Examples that reproduce TypeSafe cookbooks still gating on `confidence` keep it, as do
  the checks on how spread a Score is. The `ChoiceAnswer` KDoc, the Confidence page and the README's testing section
  say that a hand-written body without `probabilities` gives a `topProbability` of 0.0, and the README's mocked
  Choice now carries them.
- The Choice page and Writing Good Questions lead with a companion Noul for inputs no option fits, which TypeSafe
  found usually works better than an `other` option. An explicit `none` option is kept for when "none of these" is an
  answer in its own right.
- The known-limits table and the Choice page's option-order note no longer name `jev-1.13`, since TypeSafe's
  jaggedness page now covers current Jev versions. The Making Calls page says the long-context header alone changes
  nothing, and that a longer request is what costs speed and accuracy.
- The agent instructions are `AGENTS.md`, which Claude Code reads when a project has no `CLAUDE.md`, so `CLAUDE.md` is
  gone. `AGENTS.md` gains a Coding agents section and a list of the targets that spend money or publish, and a shared
  `.claude/settings.json` makes Claude Code ask before running them and keeps it from reading `.env`.
- The README's Java section lists the experimental `box` builder and `attach` among the calls Java can make, and its
  question-writing advice pairs a Choice with a companion Noul instead of adding an `other` option.
- The Images page's Box example and the Java example read the companion Noul as yes above 0.7, the threshold the docs
  give for a Noul, instead of 0.5.

## [0.4.2] - 2026-11-30

A maintenance release. The library's API is unchanged from 0.4.1. Three `api` dependencies move: kotlinx.serialization
to 1.13.0, which brings back 0.4.0's handling of an exception thrown by a caller's own serializer, kotlinx-io to 0.9.3,
and Ktor to 3.6.2. Everything else below is build, release and documentation tooling.

### Changed

- The default `User-Agent` is `jev4k/0.4.2`.
- kotlinx.serialization is 1.13.0 (from 1.12.0), kotlinx-io is 0.9.3 (from 0.9.1), and Ktor is 3.6.2 (from 3.6.1), a
  patch release, for `ktor-client-core` and every engine (CIO on the JVM, Darwin, Curl and WinHttp). All three are
  `api` dependencies, so an application's classpath moves with them. kotlinx.coroutines stays at 1.11.0.
- kotlinx-io 0.9.3 brings fixes jev4k relies on: 0.9.2 reimplemented the native `FileSource` and `FileSink` that
  `JevImage.read` uses off the JVM, and 0.9.3 fixes integer overflows, argument checks, and how a closed `Source` or
  `Sink` behaves. Ktor 3.6.2 brings the same version, and the build keeps jev4k's at or above Ktor's, never below.
- kotlinx.serialization 1.13.0 reverts 1.12.0's wrapping of almost every exception a serializer throws in a
  `JsonException`. When `jsonEntry`, or `query`/`ask` with a `@Serializable` state, runs a serializer of the caller's
  own that throws something other than a `SerializationException`, the caller again gets that exception as thrown, as
  in 0.4.0. 0.4.1 reported it as a `JevValidationException`. A `SerializationException` still becomes one.
- The build runs on Gradle 9.9.3 (from 9.9.0), with KSP 2.3.14 (from 2.3.13) and Kotest 6.2.7 (from 6.2.6) for the
  tests, and the author's convention plugins at 1.1.10 (from 1.1.9).
- The documentation site builds with Zensical 0.1.4 (from 0.1.0), `zensical-ui` 0.0.44 (from 0.0.41),
  pymdown-extensions 13.1.2 (from 13.0), PyYAML 6.0.4 (from 6.0.3) and Markdown 3.11.4 (from 3.11.3).
- The documentation site's indigo accent, which colors the current page in the navigation and every hovered or
  focused link, is lighter on the dark scheme (`#768afe`) and darker on the light one (`#2041fe`), so its text clears
  WCAG AA's 4.5:1 contrast on every background it's drawn on. The theme's `#526cfe` measured as low as 3.5:1.
- CI uses `actions/setup-java` 6.3.0 (from 6.1.0), `gradle/actions/setup-gradle` 6.4.1 (from 6.4.0),
  `astral-sh/setup-uv` 10.4.0 (from 10.3.0) and `zizmorcore/zizmor-action` 0.9.1 (from 0.7.1), which runs zizmor
  1.33.0 (from 1.31.1).
- The js and wasmJs test toolchains pin serialize-javascript 7.1.3 (from 7.0.5) for its security fixes, which closes
  two Dependabot alerts. It runs only in the tests and never ships in jev4k's artifacts.
- CI's JDK matrix passes `--rerun` to `jvmTest`, so each row runs the JVM tests on its JDK even when the build cache
  holds master's results for the same inputs, as it does for a change to the workflows alone.
- Publishing reads Maven Central's credentials, a user token from central.sonatype.com, from the macOS keychain, as it
  already read the signing key's passphrase, instead of from `~/.gradle/gradle.properties`, which every Gradle build
  on the machine is given. `make publish-snapshot` and `make publish-maven-central` first check that both keychain
  entries exist, naming a missing one without printing any value, and the release checklist says how to add them.
- The release checklist publishes after the release PR merges, from its squash commit, and tags that commit once
  Central serves it, so the artifacts, the tag and `master` name one commit. It used to publish from the release branch
  before merging, leaving the tag on a squash commit whose tree matched the published one.

## [0.4.1] - 2026-11-09

> **Correction:** kotlinx.serialization 1.12.0 also changed how an exception thrown by a caller's own serializer is
> reported: 0.4.1 wraps one that isn't a `SerializationException` in a `JevValidationException`, where 0.4.0 let it
> through. 0.4.2 restores 0.4.0's behavior; see its entry.

A maintenance release. The library's API and behavior are unchanged from 0.4.0. Two dependencies that reach consumers
move: Ktor to 3.6.1 and kotlinx.serialization to 1.12.0. Everything else below is build, CI and documentation
tooling, so upgrading needs only the new version number.

### Added

- Every page of jev4k.com has a Context7 chat button that answers questions about jev4k from its indexed
  documentation. The README's Documentation table links to the site for it. GitHub doesn't run scripts in a README,
  so the button lives on the site only.

### Changed

- The default `User-Agent` is `jev4k/0.4.1`.
- Ktor is 3.6.1 (from 3.6.0), for `ktor-client-core` and every engine (CIO on the JVM, Darwin, Curl and WinHttp), and
  kotlinx.serialization is 1.12.0 (from 1.11.0). Both are `api` dependencies, so an application's classpath moves
  with them. kotlinx-io stays at 0.9.1, the version Ktor 3.6.1 brings, and kotlinx.coroutines at 1.11.0.
- The build runs on Gradle 9.9.0 (from 9.8.1), with Dokka 2.3.0 (from 2.2.0), KSP 2.3.13 (from 2.3.12), MockK 1.14.12
  (from 1.14.11) for the tests, the author's convention plugins at 1.1.9 (from 1.1.7) and the ben-manes versions
  plugin at 0.67.0 (from 0.66.0).
- The documentation site builds with Zensical 0.1.0 (from 0.0.69), which adds `zensical-ui` 0.0.41 and drops
  `deepmerge`, pymdown-extensions 13.0 (from 12.1), Markdown 3.11.3 (from 3.11) and click 8.5.1 (from 8.5.0). Every
  page's content is the same; the header's menu and search buttons now label themselves with visually hidden text.
- CI uses `actions/setup-java` 6.1.0 (from 6.0.1), `actions/upload-artifact` 7.0.2 (from 7.0.1), `astral-sh/setup-uv`
  10.3.0 (from 10.2.0) and `zizmorcore/zizmor-action` 0.7.1 (from 0.6.4), which runs zizmor 1.31.1 (from 1.30.1).

## [0.4.0] - 2026-10-17

The fixes from a review of 0.3.0, plus three small additions. The binary API only grows, but some things 0.3.0 accepted
are now refused: Java code changing a collection a built object hands out; a reference inside another image's reference,
or an image over 16 MiB; a number, boolean or null criteria value; a framing header, a key with a space or beyond ASCII,
or a header beyond ASCII, in the configuration; an undeclared option read through a broader enum; and a Score level key
written as `01` or `+1`.

### Added

- `JevImage.copyBytes()` hands out a copy of an image's bytes (experimental), so a cache key can cover them, as
  `QuestionSet.toJson`'s KDoc and the Images page advise. They now also say to key on `toJson().toString()`, whose
  text keeps a Choice's option order, which the `JsonObject` itself ignores in `equals`.
- `RetryPolicy.withBackoffMillis(initialMillis, maxMillis)` changes both backoff limits at once, for Java, where
  changing them one at a time failed when a new value passed the other's old one.
- `QuestionSet.toString()` names the set's ids and its number of images, so a mock's "no answer found" message tells
  one set from another.

### Changed

- The default `User-Agent` is `jev4k/0.4.0`.
- The collections a built object holds are read-only to Java too: a config's and a call's headers and extra body
  fields, the retry statuses (including `RetryPolicy.NONE`'s), a `QuestionSet`'s ids, iteration and images, a
  Choice's options, a Score's levels, and a result's answers. Java used to get a mutable `LinkedHashMap`,
  `LinkedHashSet` or `ArrayList` once there were two entries, so it could add a header the builder never checked or
  change a live client's retry rule. Every mutator now throws `UnsupportedOperationException`, at any size; Kotlin
  callers see no change.

- CI's Apple row passes `-Pjev4k.requireSimulators=true`, so a runner without a simulator device for iOS, tvOS or
  watchOS fails the build instead of skipping that platform's tests. A failure to list the devices is logged.
- Codecov's project status is informational, as its patch status already was: branch protection never required
  either, so the Kover floors are the coverage gate, and the release checklist says so.
- The docs workflow's jobs have `timeout-minutes`; a failed CI build uploads the Docker Linux test logs; and the
  Codecov upload no longer also sends `build/kover/coverage.txt`.
- The development page and CLAUDE.md say that iosX64 is compiled and published but its tests run nowhere, and that
  Linux compiles the Apple klibs, though only a Mac links and runs them. The release checklist's state table records
  0.3.0, and step 7 now keeps it current.

### Fixed

- Images (experimental):
    - Text that only looks like a generated image reference, such as a state stored by an earlier run, no longer fails
      a request. A generated reference's first UUID group is now a tag shared by every image one process generates,
      and only references with this process's tag must be attached.
    - A generated reference whose bytes are in a hand-built `extraBody["assets"]` can be sent.
    - A reference that occurs inside another attached one (`img1` inside `img10`) is refused before sending. The API
      matches references as plain text, so it couldn't tell them apart, and the request would fail or show the wrong
      image.
    - Two instances with the same reference and the same bytes, such as a picture read again by a helper, are sent
      once instead of being refused as two different images.
    - `JevImage.fromBase64` ignores whitespace, so text from the `base64` tool, with its line breaks, decodes.
    - An image over the API's 16 MiB limit carries that problem, and `JevImage.read` reads no further than the limit,
      so a large file, a device or a pipe can't fill memory.
    - A Box answer whose edges or confidence are out of range, or whose edges are out of order, fails when the Box is
      read (`box(id)`, a handle or `boxes`), not when the response is parsed, so the Noul paired with it can still be
      read. `result.answers` holds such a Box unchecked, and reading `boxes` fails if any Box is bad.
- `enumChoice<E>(id)` rejects an option the question never declared even when `E`, a broader enum, has a constant for
  it, as its KDoc says.
- A number, boolean or null criteria value (a Noul definition, a Choice option or a Score level) fails validation
  instead of being sent, since the API takes text, an object or an array there. A Choice option may still be null.
- A Score level key must be written as its number: `"01"` or `"+1"` fails as a malformed response, where two keys
  naming one level used to drop one probability silently. A Score nobody asked for counts its levels up to its
  highest key, so `normalized` stays in 0..1.
- `jevApiException` reads the request id from an `x-typesafe-request-id` entry in `headers` when none is given, and
  `jevResult(String)` drops a leading byte-order mark, both as the client does.
- The `JevQuery.questions` KDoc says that a read before any question has registered, such as from the `init` block
  of a base class with no questions of its own, fails.
- Configuration and call options:
    - `build()` refuses `Content-Length`, `Content-Type`, `Transfer-Encoding` and `Upgrade` in `headers`, in any
      case. jev4k or the engine sets them, and a configured one failed every call with Ktor's own exception, sent a
      conflicting length, or was dropped.
    - An API key must be printable ASCII without spaces, and a header name an HTTP token with an ASCII value, so a
      zero-width space pasted with a key, or an accented header name, fails `build()` instead of every call, where
      engines disagreed on it. A leading byte-order mark on any string setting is dropped.
- A 2xx response refused for its declared size raises a `JevResponseValidationException` that can be
  Java-serialized; it no longer carries an internal cause holding Ktor types.
- The README, Configuration and Errors pages say that the 16 MiB response limit applies only to a declared length,
  which a compressed response on Linux, Apple platforms and Node.js doesn't have, since those engines decompress it
  themselves.
- The Images page and the image `ask` KDocs say that `timeout` covers each attempt's upload, with an example giving
  image calls more time.
- The site's `cropToBox` example rounds each edge of the box outward, so it no longer drops a column or row that lies
  inside the box.
- The site's examples follow their own pages' advice:
    - The two image-comparison examples place each image once, the photo in the state and the catalog picture in the
      question, instead of sending each twice.
    - The due-date example reads a stated year (`"none"` and `"out_of_range"` included) instead of always assuming the
      current one, and its relative mode no longer promises weekdays it can't read.
    - The function-calling example routes with a `none_of_these` option, gives its ticker Choice an escape, and makes
      the call only when the weakest part it uses is confident.
    - The parameterized query gives each policy ids of its own and asks every policy in one request, dropping a
      Score nobody read.
    - The taxonomy walk, the two-stage skill search and the email-address example respect the 255-option limit, the
      skill search and the clause loop handle empty input, and the email example returns the chosen span verbatim,
      as its page says.
    - The tool-trace example's page says to run the deterministic checks in code first; the Score example's
      confidence reads 0.55, as TypeSafe's formula gives; and `raw` is called the parsed response body.
- Documentation:
    - The Confidence, Choice and Concepts pages, the README and the `ChoiceAnswer` KDoc said a Choice's `confidence`
      tells a close runner-up from a scattered tail. TypeSafe's formula uses only the top probability, so they now say
      so, and point to `ranked()` for a near-tie.
    - The Java Box example asks on `jev-preview`, since Box needs Jev 1.14, and reads the box only when its Noul says
      the target is there. The Box KDocs say Box needs Jev 1.14, and the `Answer` and `Question` KDocs tell Java to end
      a pattern `switch` with a `default` branch.
    - The Images page lists the API's pixel limits, including the 78,400-pixel minimum that makes a 256 × 256 image
      too small, and its limits on all of a request's images and on the expanded request.
    - The jev-1.13 limits table replaces a weakness TypeSafe no longer lists with Choice option order, and the Choice
      page says how to check for it.
    - The retry defaults are credited to the JS SDK rather than "the official SDKs"; Java's no-argument
      `new RetryPolicy()` is no longer described as impossible; a missing API key is noted as reported on its own;
      and the Installation page lists kotlinx-io-core among the `api` dependencies.
    - The home page, the builder and answer tables, the KDocs map and the README include Box and `attach`, marked
      experimental, and the README and Development page mention the hot dog example and all five real-CIO tests.
    - KDocs say that a `JevQuery` whose file read fails stays unusable on the JVM, and what the JVM's
      connection-error rule adds.
- KDocs:
    - `JevQuery`'s builders (`noul`, `choice`, `score`, `box`, `attach`) are documented. They are protected, and only
      public members were.
    - JDK types link to Java 17's docs, the oldest JDK jev4k supports, instead of Java 25's.
    - kotlinx-io's `Path` links to its API docs, and `QuestionSet.toJson`'s link to `images` resolves.
    - A release's source links open its tag instead of `master`, so a published javadoc jar keeps pointing at the
      lines it documents.

### Security

- The `binfmt` image CI runs privileged for QEMU, and the image `make docker-linux-tests` runs the Linux tests in,
  are pinned by digest, as the actions are.
- The docs workflow, which builds the deployed site, installs a pinned uv instead of the newest release.
- `make api-docs` refuses a page path in the downloaded index that could write outside its cache, such as one with a
  `..` component.
- The release checklist stops the Gradle and Kotlin daemons after a publish, since each inherits the signing key and
  its passphrase from the environment and keeps them until it stops.

## [0.3.0] - 2026-10-16

Experimental support for TypeSafe's images and Box questions, behind an opt-in, and the request nesting rule from
TypeSafe's October 2026 API. The new `Question` and `Answer` subtypes break an exhaustive Kotlin `when` without an
`else` branch and an exhaustive Java pattern `switch` without a `default`; anything else that compiled against 0.2.2
compiles unchanged, and the binary API only grows.

### Added

- Experimental support for TypeSafe's images and Box questions, behind the new `@ExperimentalJevImages` opt-in.
    - `JevImage` holds a PNG or JPEG from bytes, base64, a kotlinx-io `Path`, or on the JVM a `java.nio.file.Path` or
      `File`. It is placed anywhere content goes as its reference: in a string template, `jsonOf`, `entry`, a
      `@Serializable` field, or the builders' image overloads.
    - An image is sent once it is attached: with `QueryBuilder.attach`, with `JevQuery.attach` (so a query carries its
      own example pictures), or through the new `ask(query, state, images...)`. From Java, `BlockingJev`'s version is
      `askWithImages`, so a Java `ask(query, state, null)` stays unambiguous.
    - A request with images is sent as `multipart/form-data`, the JSON body first and then one part per image, with
      the `TypeSafe-Danger-Zone-Images: true` header added for you (also when a hand-built `extraBody["assets"]`
      carries the images).
    - `box(...)` asks a Box question in either DSL style, answered with a `BoxAnswer` (a `BoundingBox` and a nullable
      confidence) through `result.box(id)` or `result.boxes`.
    - Structural problems fail before sending, with the rest of a request's problems: an image that is empty, invalid
      base64, or neither a PNG nor a JPEG; an attached image nothing references; a generated reference placed without
      its image attached; references over 64 KiB in total; and a Box question with no image.
- The site's Images & Box page and the README's Images section cover all of this, with compiled examples in Kotlin
  and Java. `make hotdog-example` runs a hot dog or not example that sends two bundled CC0 photos, a dog panting in
  the sun on a hot day and an actual hot dog.
- The README and the site's Making Calls page show how to turn on TypeSafe's long context (both context limits raised
  to 262k tokens) with the `TypeSafe-Danger-Zone-Long-Context: true` header in `JevCallOptions.headers`.

### Changed

- The default `User-Agent` is `jev4k/0.3.0`.
- `Question` and `Answer` gain the subtypes `BoxQuestion` and `BoxAnswer`, so an exhaustive Kotlin `when` over either
  without an `else` branch, or Java pattern `switch` without a `default`, no longer compiles. Naming either subtype
  needs the `@ExperimentalJevImages` opt-in in Kotlin; Java can name them without one.
- `kotlinx-io-core` (0.9.1, already brought by Ktor) is now a declared `api` dependency, since `JevImage.read` takes a
  kotlinx-io `Path`. The JVM POM lists five compile dependencies.
- The README and the site no longer say that Jev reads only text: they describe images and Box, and list the new
  nesting limit with the other request limits.
- Examples that pin a model version use `jev-1.14.0`, which TypeSafe released on 2026-10-14 as `jev-preview` and
  announced as `jev-latest` from about a week later. The site's model table dates that move instead of naming the
  version behind each alias, and the Concepts page's sample response reports `jev-1.14.0`, with confidence values that
  follow TypeSafe's published formulas.

### Fixed

- The KDocs show the module overview and the package description from `docs/packages.md`. The file was wired into
  Dokka's HTML publication, which reads it only for a multi-module overview, so earlier releases' KDocs left both out.
- A state or question entry nested more than 64 levels deep fails with `JevValidationException` before anything is sent,
  and an `extraBody` field that deep fails when its `JevCallOptions` is built, with `JevConfigException`. The API now
  rejects deeper JSON in the state and in each instructions or criteria value with a 400, so 65 to 128 levels passed
  jev4k's old limit of 128 and came back as `JevBadRequestException`. Responses may still nest 128 levels.
- `make api-docs` works again. It also fetched the TypeSafe migration guide, which the site has removed, and a page
  that fails leaves the cache untouched. The cached pages also drop the footer the site now adds to every page.

## [0.2.2] - 2026-10-12

A maintenance release. The library's API and behavior are unchanged from 0.2.1. The one dependency that moves is
`kotlin-stdlib`, to 2.4.21; everything else below is build, CI and documentation tooling, so upgrading needs only the
new version number.

### Added

- `make zizmor` and a zizmor workflow audit the GitHub Actions workflows and `dependabot.yml` with
  [zizmor](https://docs.zizmor.sh). A pull request fails on any finding; pushes to `master`, a weekly run and manual
  runs upload the findings to the repository's code scanning alerts instead.
- `make versions-all` prints the ben-manes plugin's full report, including every dependency that is already up to
  date.

### Changed

- The default `User-Agent` is `jev4k/0.2.2`.
- `make versions` lists only the outdated dependencies, plugins and Gradle, and any it could not check.
- jev4k is built with Kotlin 2.4.21 (from 2.4.20), so its POMs depend on `kotlin-stdlib` 2.4.21.
- The build runs on Gradle 9.8.1 (from 9.8.0), with the author's convention plugins (`com.pambrose.kotlinter`,
  `com.pambrose.envvar`) at 1.1.7 (from 1.1.6) and the ben-manes versions plugin at 0.66.0 (from 0.64.0).
- The documentation site builds with Zensical 0.0.69 (from 0.0.67) and tomli 2.5.0 (from 2.4.1).

### Security

- Every checkout in CI sets `persist-credentials: false`, so the job's token isn't left in `.git/config` for a later
  step to read.
- The `docs` workflow, which publishes jev4k.com, restores no cache (Gradle's, uv's or the Kotlin/Native
  toolchain's), so an entry written by another run can't change what gets deployed. Its build-only runs go without
  the caches too.
- Dependabot waits 7 days after an action's release before proposing it, so a compromised release is usually pulled
  before it reaches a pull request. Security updates aren't held back.

## [0.2.1] - 2026-10-04

A maintenance release. The library's API, behavior and dependencies are unchanged from 0.2.0; everything below is
build and CI tooling, so upgrading needs only the new version number.

### Changed

- The default `User-Agent` is `jev4k/0.2.1`.
- The build runs on Gradle 9.8.0 (from 9.7.1), with Kover 0.9.11 (from 0.9.9) and the author's convention plugins
  (`com.pambrose.kotlinter`, `com.pambrose.envvar`) at 1.1.6 (from 1.1.5).
- CI uses `gradle/actions/setup-gradle` 6.4.0 (from 6.3.0) and `astral-sh/setup-uv` 10.2.0 (from 10.1.0).
- The documentation site builds with Zensical 0.0.67 (from 0.0.65) and MarkupSafe 3.0.4 (from 3.0.3).

### Security

- The js and wasmJs test toolchains pin `brace-expansion` to 2.1.7 (from 2.1.4), which fixes three denial-of-service
  advisories. It comes in through the Node.js test tooling and isn't part of any published artifact.

### Fixed

- Configuring the build no longer warns that Dokka's `suppressInheritedMembers` is deprecated. The setting moved into
  the HTML publication, where Dokka 2.2.0 expects it; the KDocs are unchanged.

## [0.2.0] - 2026-09-28

jev4k is now a Kotlin Multiplatform library, published under the new group `com.pambrose.jev4k`. The other platforms
are new, and the JVM API grows. Since every build has to change its coordinates anyway, 0.2.0 also carries a few
small breaking changes, listed first under Changed.

### Added

- Targets beyond the JVM: Apple platforms (`macosArm64`, `iosArm64`, `iosX64`, `iosSimulatorArm64`, `tvosArm64`,
  `tvosSimulatorArm64`, `watchosArm32`, `watchosArm64`, `watchosSimulatorArm64`, `watchosDeviceArm64`), Linux
  (`linuxX64`, `linuxArm64`), Windows (`mingwX64`), and Node.js (`js`, `wasmJs`). The whole API is common code.
- A default Ktor engine per platform: CIO on the JVM, as before, Darwin on Apple platforms, Curl on Linux, WinHttp
  on Windows, and the `fetch`-based Js engine on Node.js. CIO can't make HTTPS requests on Kotlin/Native, hence the
  others.
- Each engine's own way of reporting a failed connection (a bare `IllegalStateException` from Curl and WinHttp, a
  failed fetch from the Js engine) becomes a `JevConnectionException` and is retried like an `IOException`. On
  Linux and Windows that covers any bare `IllegalStateException` raised during a call, including one from a
  caller-supplied engine or a `MockEngine` handler; the JVM and Apple platforms rethrow those unchanged.
- ABI validation. `api/jev4k.api` (the JVM surface) and `api/jev4k.klib.api` (the other targets) record the public
  API; `make tests` and CI fail when it changes, and `make abi-update` rewrites them after an intended change.
- `JevConfigBuilder.allowInsecureHttp`, which allows a plain `http://` `baseUrl` on a host other than this machine.
- `JevCallOptions`, which overrides the timeout, retry policy and headers for single calls and can add top-level
  fields to the `evaluate` request body, as both official SDKs allow. Pass it to `evaluate` or `models`, or wrap an
  API with `JevApi.withOptions(options)` so `query`, `ask` and the blocking calls use it too. The new `JevApi`
  members have default implementations that ignore the options, so an existing fake keeps compiling.
- `ModelList`, which `models()` now returns: a `List<ModelInfo>` that also carries the call's `requestId`.
- `JevApi.blocking()` (`BlockingJevKt.blocking(api)` from Java), which gives any `JevApi` the blocking calls, so
  blocking and Java code can be handed a fake.
- Millisecond counterparts of the `Duration` settings, which Java can't reach: `JevConfigBuilder.timeoutMillis`,
  `JevDefaults.TIMEOUT_MILLIS`, `RetryPolicy`'s `with…` methods (`withMaxRetries`, `withInitialBackoffMillis`, and
  one for each other setting), `JevCallOptionsBuilder.timeoutMillis` and `JevRateLimitException.retryAfterMillis`.
  `jevResult` has `@JvmOverloads`.
- `LiveProbeTest`, two opt-in calls to the real API that spend no tokens, run on every platform: an invalid key must
  come back as `JevAuthenticationException` and a 1 ms timeout as `JevTimeoutException`.
- `make docker-linux-tests` runs the linuxX64 and linuxArm64 tests in Docker containers, so any host with Docker can
  run them, and linuxArm64, which has no Gradle test task, is tested at all. `make all-tests` includes it when Docker
  is running.
- The tvOS and watchOS simulator tests run on a Mac that has a simulator device for them, and are skipped on one
  that doesn't; `make tests` and `make native-tests` include them.

### Changed

- **Breaking, for code that implements or mocks `JevApi`:** `models()` returns `ModelList`. Code that reads the list
  is unaffected; an implementation or a mock returns `ModelList(listOf(...))`. `BlockingJev.models()`'s JVM
  signature changes with it, so code compiled against 0.1.0 that calls it must be recompiled.
- **Breaking, for Java:** every `BlockingJev` method declares `InterruptedException`, which `runBlocking` has always
  thrown when the waiting thread is interrupted. Java callers now catch or declare it; before, javac wouldn't let them
  catch it at all.
- **Breaking, for header lookups:** `JevApiException.headers` has lowercased names on every platform, so
  `e.headers["retry-after"]` works whatever the engine and the server's spelling. Before, CIO kept the server's
  spelling while the Js engine lowercased. Values of names that differ only in case are merged.
- **Breaking, for positional calls:** `jevApiException` takes `headers` before `retryAfter`, so Java can pass
  headers, and reads a rate-limit hint from the headers when `retryAfter` isn't given. Calls that name their
  arguments are unaffected.
- A number or boolean state is rejected with a `JevValidationException` before anything is sent; the API takes a
  string, an object or an array. Instructions must be non-blank text or a non-empty object or array, so a number, a
  boolean, `{}` and `[]` are rejected like a blank string.
- `enumChoice<E>(id)` requires E to have a constant for every option the question declared, and throws
  `IllegalArgumentException` if it doesn't. Before, reading with the wrong enum failed as a
  `JevResponseValidationException`, blaming the server, or could return another enum's constant.
- A string-keyed Choice read returns an option the question didn't declare as the server sent it, as both official
  SDKs do. That was already the behavior; it is now documented and tested.
- Redirects are no longer followed: a 3xx response is a `JevApiException` with its status. Ktor stripped only
  `Authorization` on a cross-host redirect, so other configured headers went to the new host, and on Node.js fetch
  re-sent the request body too.
- A response whose declared `Content-Length` is over 16 MiB is refused before its body is read: a 2xx as a
  `JevResponseValidationException`, any other status as its usual exception with a null `body`. A body sent without
  a length isn't capped; the per-attempt timeout bounds it.
- New subtypes of the sealed `Answer` and `Question` types may be added in a minor release, when TypeSafe adds a kind
  of question. A `when` over either that must keep compiling across upgrades should end in an `else` branch.
- **Breaking: Maven coordinates.** The group is now `com.pambrose.jev4k`, so every artifact sits under one group, as
  common-utils' do. `com.pambrose.jev4k:jev4k` is the multiplatform root module: Gradle builds depend on it and get
  the right artifact for each target, and Maven builds depend on `com.pambrose.jev4k:jev4k-jvm`. 0.1.0 stays at
  `com.pambrose:jev4k`, and nothing newer is published there.
- The `jev4k-jvm` POM lists five dependencies, two fewer than 0.1.0's: `ktor-client-content-negotiation` and
  `ktor-serialization-kotlinx-json` are gone, because jev4k now encodes its one request body itself. The request is
  byte for byte the same. The published metadata still carries `org.gradle.jvm.version = 17`.
- `JevClient.blocking` has its methods on the JVM only. On the other platforms `BlockingJev` has no members:
  Kotlin/JS and Kotlin/Wasm can't block a thread, and Kotlin/Native callers can wrap the suspend calls in
  `runBlocking` themselves.
- The `User-Agent` version is compiled in rather than read from the jar manifest, so it is correct on every
  platform and in tests. The JVM jar still carries `Implementation-Version` and `Automatic-Module-Name`.
- Sources moved to `src/commonMain`, `src/jvmMain` and the per-platform source sets. Tests moved to
  `src/commonTest`, which runs on every platform, and `src/jvmTest`, which keeps the MockK, blocking, live-smoke and
  real-CIO tests, the runnable example, and the documentation examples.
- `make build` compiles every target without running tests; `make tests` re-runs every test task the host supports;
  `jvm-tests`, `js-tests`, `native-tests`, `platform-tests` (every platform's tests, Docker Linux included),
  `abi-check` and `abi-update` are new. The Maven Central publishing targets require macOS, the only host that
  builds the Apple targets.
- CI runs the jvm, js, wasmJs and linuxX64 tests on Linux, and linuxArm64's under QEMU, and adds a macOS job
  (macOS and the iOS, tvOS and watchOS simulators) and a Windows job (`mingwX64`). A `ci-ok` job, required by branch protection, passes only when
  every other job did, so the JDK matrix and the native jobs gate a merge.
- `check` no longer builds test binaries the host can't run (iosX64's off an Intel Mac, mingwX64's off Windows).
  javac compiles the Java example with `--release 17`, as kotlinc already had `-Xjdk-release=17`, and every JDK in the
  test matrix gets `-XX:+EnableDynamicAgentLoading`.
- The documentation site is built, in strict mode, on every pull request and `master` push, and deployed only when a
  release is published, so it never shows a version that isn't on Maven Central yet.

### Fixed

- `JevConfigBuilder.build()` rejects what Ktor would otherwise refuse on every request, with an exception that
  wasn't a `JevException` and whose message quoted the value: an API key with a control character in it (which
  leaked the whole key), an invalid header name or value, and a `baseUrl` Ktor can't parse. String settings are
  trimmed first, so a value read from a file with a trailing newline just works. A `baseUrl` with credentials, a
  query or a fragment is rejected too, and plain `http://` is accepted only for a loopback host unless
  `allowInsecureHttp` is set. No message quotes the key, a header value, or a URL that could hold credentials.
- A blank per-call `model` falls back to the default instead of being sent as `""`.
- A `RetryPolicy` built from a mutable set of statuses no longer changes a built client when the set changes.

- Failures that escaped as raw Ktor or JDK exceptions are now `JevException`s:
  - a malformed `Content-Type` header, which the body is no longer decoded by;
  - a response body that isn't valid UTF-8, which is now decoded leniently on every platform;
  - on the JVM, a server certificate the JDK doesn't trust, and a response CIO can't parse (both
    `JevConnectionException`);
  - a response body cut short of its `Content-Length` (`JevConnectionException`, retried).
- A call on a closed `JevClient` fails with `IllegalStateException("JevClient is closed")` instead of a bare
  `CancellationException` that looked like the caller's own cancellation.
- A call cancelled because a sibling coroutine failed ends with its `CancellationException`, not a
  `JevConnectionException` made from the sibling's exception, and is no longer retried.
- JSON nested more than 128 levels deep, in a state, a question entry or a response, is rejected with a
  `JevValidationException` or `JevResponseValidationException` instead of overflowing the stack.
- With a caller-supplied engine, a `JevTimeoutException` from that engine's own connect or socket timeout names it
  instead of quoting `timeout`, which jev4k sets only as the request timeout for such an engine.
- A `Retry-After` given as an HTTP-date is honored, measured from now and capped by `maxRetryAfter` like a number
  of seconds, as the official Python SDK does. It was ignored, so retries came too early and `retryAfter` was null.
- A configured `Accept` header is the only one sent; content negotiation added `application/json` beside it.
- `jevResult(String)` checks the body as the client does, so text that isn't a JSON object raises
  `JevResponseValidationException` rather than a raw kotlinx exception, and a garbled response can be simulated.
- Reading a result with a handle from another `QuestionSet` whose id matches one in the request says so, and how to
  fix it, instead of only that the question isn't part of the request. That is what a mock returning a result built
  for a fixed set hits when the code under test builds its questions per call; the testing docs now show
  `answers { jevResult(body, secondArg()) }` for it.
- A live run (`make live-tests`) without `TYPESAFE_API_KEY` fails, each smoke test naming the missing key, instead of
  passing without making a real call.
- A `null` answer is treated as absent, failing only when it is read, instead of failing the whole response.
- A response number that isn't finite (an unquoted `NaN`, or `1e999`), or a Score level key outside the question's
  levels, is a `JevResponseValidationException` with its field path, instead of surfacing later from `band()`,
  `isTrue()` or `nearestLevel`.
- A `JevResponseValidationException` for a malformed 2xx body carries the body as received, its status and its
  headers, not the parsed JSON written out again with a status of 200 and no headers.
- A question entry holding NaN or an infinity is reported by validation, naming the question and the entry, so
  `QuestionSet.toJson()` can't fail with a raw kotlinx exception.
- `jsonOf` and `entry` convert primitive arrays (`IntArray`, `DoubleArray` and the rest), as their docs promised.
- A `JevValidationException` thrown while a `JevQuery` question is built, from `entry()` in a builder lambda or in an
  enum option's `JevOption.entry` say, no longer escapes the object's initializer as an
  `ExceptionInInitializerError`; it is reported when the questions are first used.
- A `JevQuery` whose `questions` is read during initialization no longer loses the questions declared after that
  read.
- `QuestionSet.ids` reads the set's own copy of its questions, not the caller's list.
- `QueryBuilder.question(id, question)` copies the question's options or levels, so changing the caller's map or list
  later changes nothing, and its handle checks the answer's type as every other handle does.
- `JevApiException` and `JevRateLimitException` are Java-serializable, as a `Throwable` is expected to be: serializing
  one with a JSON body, or a rate-limit error with a hint, threw `NotSerializableException`. `bodyJson` is now parsed
  on each read rather than cached.

## [0.1.0] - 2026-09-20

First release: a Kotlin DSL and client for [TypeSafe](https://docs.typesafe.ai)'s **Jev** *System One* model.

### Added

#### Questions and answers

- Three question types — **Noul** (`NoulQuestion`), **Choice** (`ChoiceQuestion`) and **Score** (`ScoreQuestion`) —
  with the typed answers `NoulAnswer`, `ChoiceAnswer<K>` and `ScoreAnswer`.
- `QuestionRef<A>`: a handle pairing a question id with its definition and a decoder for the typed answer.
- `QuestionSet`, validated before anything is sent. `JevValidationException` collects every problem into one
  message: at least one question, unique non-blank ids, non-empty instructions, 1..255 Choice options,
  2..10 Score levels.

#### Inline DSL

- `jev.query(state) { ... }` builds a request from string ids: `noul`, `choice`, `score` and `question`.
- Option and level builders: `options(...)`, `option(key, description)`, the `means` infix, `level(...)` and
  `levels(...)`.
- Builder functions return `QuestionRef` handles, so answers can be read by handle instead of by id.
- `include(query)` merges a typed `JevQuery` into the same request.

#### Typed queries

- `object X : JevQuery()` declares questions as properties. A `PropertyDelegateProvider` takes each question id
  from the property name, or from an explicit `id =`, and registers questions in declaration order.
- `JevQuery.questions` is built lazily, so an invalid definition fails on first use rather than at class load.
- `choice<E>()` builds options from an enum. `JevOption.entry` supplies the description and
  `JevOption.optionKey` overrides the option key, which defaults to the constant's name.
- `jev.ask(query, state)` sends a typed query.

#### State

- A state may be a `String`, a `JsonElement`, or any `@Serializable` value. Caller-supplied values are encoded
  with `encodeDefaults = true`, so default-valued fields reach the model.
- `jsonEntry()` and the entry builders in `Entries.kt` assemble structured states.

#### Reading results

- `result[handle]` decodes through the handle's decoder and verifies the handle belongs to the request.
- By-id accessors `noul(id)`, `choice(id)`, `score(id)` and `enumChoice<E>(id)` check that the question type
  matches what was asked.
- `nouls`, `choices`, `scores` and `answers` expose every answer; `model` and `usage` report what the call cost.
- Choice probabilities are returned in the order the options were declared. Score keys `"0".."n"` become `Int`.
- An unknown enum option becomes `JevResponseValidationException`; an answer with no `type` is read as the type
  of question that was asked, and an unrecognized type becomes `UnknownAnswer`.

#### Client

- `JevClient`, a `JevApi` implementation over the Ktor client (CIO engine), closeable with `use { }`.
- `JevApi.evaluate(state, questionSet, model)` is the only call that sends questions;
  `JevApi.models()` lists available models.
- `BlockingJev` (`jev.blocking`) wraps the suspend API for non-coroutine callers.
- Retry rules matching TypeSafe's official SDKs: 408, 429 and 5xx, connection errors and timeouts, backoff from
  0.5 s doubling to 5 s with 25% jitter, honoring `retry-after-ms` and `Retry-After` hints up to 60 s.
- Requests carry a User-Agent built from the jar's `Implementation-Version`.

#### Configuration

- `JevConfig` resolves each setting as explicit value, then environment variable, then default. Blank
  environment values are ignored.
- `TYPESAFE_API_KEY` (required), `TYPESAFE_BASE_URL` (default `https://api.typesafe.ai`) and
  `TYPESAFE_DEFAULT_MODEL` (default `jev-latest`).

#### Errors

- A sealed `JevException` hierarchy: `JevConfigException`, `JevValidationException`,
  `JevResponseValidationException`, and `JevApiException` with the per-status subclasses
  `JevBadRequestException`, `JevAuthenticationException`, `JevPermissionDeniedException`,
  `JevNotFoundException`, `JevUnprocessableEntityException`, `JevRateLimitException`,
  `JevInternalServerException` and `JevOverloadedException`, plus `JevConnectionException` and
  `JevTimeoutException`.
- API exceptions keep the response status, the raw body and the `x-typesafe-request-id` header.
- Response parsing errors name the field path that failed, such as `answers.<id>.noul`.

#### Testing support

- `jevResult(...)` and `jevApiException(...)` build results and failures without HTTP, so application code can
  be tested against a mocked `JevApi`.

#### Java interop

- `@JvmOverloads` on `JevClient`'s builder constructor, `BlockingJev`'s calls and `QueryBuilder.noul` gives Java
  the overloads Kotlin's trailing-default rule doesn't generate.
- `@JvmSynthetic` marks every public `inline reified` member, which javac cannot resolve in any case.
- The jar declares `Automatic-Module-Name: com.pambrose.jev4k` for JPMS builds.
- `src/test/java/website/JavaInterop.java` compiles with the test sources, so the Java-visible surface can't
  drift unnoticed.

#### Build and distribution

- Published to Maven Central as `com.pambrose:jev4k`, with sources and Dokka HTML javadoc jars, under
  Apache 2.0.
- Java 17 bytecode floor (`-Xjdk-release=17`), built with a JDK 25 toolchain.
- `ktor-client-core`, `kotlinx-serialization-json` and `kotlinx-coroutines-core` are `api` dependencies, since
  their types appear in the public API. The CIO engine can be excluded and another Ktor engine supplied.
- No logging binding is pulled in.

#### Documentation

- A documentation site at <https://jev4k.com/>, published from `website/jev4k` on every push to `master`. Every
  example on it is compiled with the test sources.
- Dokka KDocs for the public API at <https://jev4k.com/kdocs/>.
- `llms.txt` at <https://jev4k.com/llms.txt>, indexing the site for coding agents.

[Unreleased]: https://github.com/pambrose/jev4k/compare/0.5.2...develop
[0.5.2]: https://github.com/pambrose/jev4k/compare/0.5.1...0.5.2
[0.5.1]: https://github.com/pambrose/jev4k/compare/0.5.0...0.5.1
[0.5.0]: https://github.com/pambrose/jev4k/compare/0.4.2...0.5.0
[0.4.2]: https://github.com/pambrose/jev4k/compare/0.4.1...0.4.2
[0.4.1]: https://github.com/pambrose/jev4k/compare/0.4.0...0.4.1
[0.4.0]: https://github.com/pambrose/jev4k/compare/0.3.0...0.4.0
[0.3.0]: https://github.com/pambrose/jev4k/compare/0.2.2...0.3.0
[0.2.2]: https://github.com/pambrose/jev4k/compare/0.2.1...0.2.2
[0.2.1]: https://github.com/pambrose/jev4k/compare/0.2.0...0.2.1
[0.2.0]: https://github.com/pambrose/jev4k/compare/0.1.0...0.2.0
[0.1.0]: https://github.com/pambrose/jev4k/releases/tag/0.1.0
