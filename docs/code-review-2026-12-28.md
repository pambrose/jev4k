# jev4k code review: 0.5.1..develop

<!-- The summary and the issues each group by severity, and the summary's links need the <a id> anchors. -->
<!-- markdownlint-disable MD024 MD033 -->

Reviewed 2026-12-28: everything since the 0.5.1 tag, up to `a3a7852`, the head of `develop`. That is the `release-check`
and `release` targets (#53), the docs change that dropped the required review (#56), and two Dependabot action bumps
(#54, #55). No library code changed, and no issue below affects 0.5.1 or anyone using it.

`make release` hasn't published anything yet, so every issue in it can be fixed before 0.5.2. In the normal case, with
nothing touched while it runs, the review found one thing that could stop it: Central's cached 404 (#3). The others need
a checkout that changes under it, an interrupt, or a re-run. #1 and #6 matter most, because a wrong release on Maven
Central can't be replaced and a pushed tag can't be moved.

How each issue was checked: the review ran the release flow in scratch clones, with Gradle, `gh` and Central stubbed.
Each claim was then checked against the source, and #3, #7, #8 and #13 against the live service, the live settings or
the tool's documentation. Where an issue rests only on a scratch run, or wasn't tried, it says so.

Every issue has a number. When one is fixed, tick its box in the summary and in the plan, and update the count
below in the same change.

**Status: 14 of 15 fixed.** No high, 6 medium, 4 low, 5 nit.

## Summary

### Medium

- [x] [#1](#issue-1) `make release` can publish one commit and tag another, if the checkout changes after it starts
- [x] [#2](#issue-2) Switching branches while it waits for Central can end in "Released" with `master` unmoved and blank
  release notes
- [x] [#3](#issue-3) It asks Central for the jar before publishing, and the CDN's cached 404 can outlast the 30-minute
  wait
- [x] [#4](#issue-4) A re-run before Central serves the release offers to publish it again
- [x] [#5](#issue-5) Ctrl-C during the publish leaves daemons running with the signing key and Central's token
- [x] [#6](#issue-6) `make release VERSION=x` can ask about `x` and publish the version in `gradle.properties`

### Low

- [ ] [#7](#issue-7) The required `ci-ok` and `docs` checks accept a result from any source, not only GitHub Actions
- [x] [#8](#issue-8) The documented `security add-generic-password` command makes entries that are read without a prompt
  (pre-existing)
- [x] [#9](#issue-9) `make release` can't be resumed once a hotfix has reached `master`
- [x] [#10](#issue-10) An empty or refused keychain entry no longer stops a publish before the build

### Nit

- [x] [#11](#issue-11) `make release-check` passes release notes that give the previous version's coordinates
- [x] [#12](#issue-12) A failed docs deploy is reported as waiting for approval
- [x] [#13](#issue-13) The changelog's `[Unreleased]` link always shows an empty comparison
- [x] [#14](#issue-14) The checklist's "Current state" table still calls 0.5.1 the release in progress (pre-existing)
- [x] [#15](#issue-15) The checklist says `make release` does every item of steps 6 and 7, but some are left to you

## Plan: order and grouping of fixes

Each group is one pull request into `develop`, except group 1, which is a settings change. Issues are listed in the
order to fix them. Tick an issue's box here and in the summary in the same change, and tick a group's box once all of
its issues are ticked.

### Now

- [ ] **1. Tie the required checks to GitHub Actions.** A repository setting, changed by the owner. Record it in
  step 11 of the checklist's one-time setup once it is done.
  - [ ] [#7](#issue-7) Set `app_id` 15368 on `ci-ok` and `docs` in both branches' protection

### Before publishing 0.5.2

- [x] **2. Make `make release` publish and tag exactly what it checked.** Rerun the scratch-clone cases for a changed
  checkout and a `VERSION` override.
  - [x] [#1](#issue-1) Stop unless HEAD and the tree are unchanged, after the prompt and again after the publish
  - [x] [#6](#issue-6) Fail `_release-docs-check` unless `gradle.properties` says `version=$(VERSION)`
  - [x] [#2](#issue-2) Pass `VERSION` to the `release-promote` sub-make, and read the notes from the saved commit
- [x] **3. Make waiting, interrupting and re-running safe.** Same recipe as group 2, so do it second.
  - [x] [#3](#issue-3) Add a changing query string and a time limit to `CENTRAL_STATUS`
  - [x] [#4](#issue-4) Let the prompt accept "already uploaded, just wait", and reword "Nothing was published"
  - [x] [#5](#issue-5) Publish with `--no-daemon`
  - [x] [#10](#issue-10) Stop and name the keychain entry when a value comes back empty
  - [x] [#9](#issue-9) Exit 0 from `release-promote` when `origin/master` already contains the tagged commit
  - [x] [#11](#issue-11) Require both of the new version's coordinates in the release notes' section
  - [x] [#12](#issue-12) Report a docs run that finished without success, and exit 1

### Any time

- [x] **4. Correct the release documents.**
  - [x] [#8](#issue-8) Add `-T ""` to the command in the `Makefile` (twice) and in the checklist's step 6
  - [x] [#13](#issue-13) Point `[Unreleased]` at `compare/0.5.1...develop`
  - [x] [#14](#issue-14) Update the three stale rows and the "Verified" line
  - [x] [#15](#issue-15) List the items `make release` leaves to you

## Issues

### Medium

<a id="issue-1"></a>

#### 1. `make release` can publish one commit and tag another

**Medium** · Release · small · `Makefile:378`, `Makefile:404`

**What's wrong.** The recipe saves `head=$(git rev-parse HEAD)` and runs `_release-tree-check` before the `[y/N]`
prompt. Gradle then builds whatever is checked out when it runs, and line 404 tags the saved commit. Nothing looks at
HEAD or the tree again.

**Impact.** Run `git pull` in another terminal while the prompt waits, then answer y: the newer commit is published, and
the tag and `master` go to the older one. A scratch run did exactly that and exited 0. The javadoc jars' source links
then open the wrong lines, the tag ruleset stops anyone from moving the tag, and Central never replaces a release.

**Fix.** After the prompt, and again after the publish, stop unless HEAD still equals `$$head` and `git status
--porcelain` is empty. After the publish, the message should say that the version was uploaded and must not be tagged
until you know which commit was built.

<a id="issue-2"></a>

#### 2. Switching branches during the wait can end in a false "Released"

**Medium** · Release · small · `Makefile:410`, `Makefile:415`

**What's wrong.** `release-promote` runs in a new `make`, which reads `VERSION` from the checked-out `gradle.properties`
again (`Makefile:10`). Line 415 reads the checked-out `RELEASE_NOTES.md`.

**Impact.** Switch to a branch still at 0.5.1 while 0.5.2 waits for Central. The scratch run printed "master is already
at the 0.5.1 release", created the 0.5.2 GitHub release with an empty body, printed "Released 0.5.2" and exited 0.
Running it again moves `master` but leaves the notes blank, because the release already exists. On a branch already at
0.6.0, it stops with "there's no tag 0.6.0" instead.

**Fix.** Pass `VERSION="$(VERSION)"` to that sub-make, and read the notes with `git show "$$head:RELEASE_NOTES.md"`.

<a id="issue-3"></a>

#### 3. Central's cached 404 can outlast the 30-minute wait

**Medium** · Release · small · `Makefile:57`, `Makefile:371`, `Makefile:387`, `Makefile:515`

**What's wrong.** The recipe requests the jar's URL before publishing, to see whether the version is out, and then polls
the same URL. Maven Central's CDN caches a 404: a second request for a made-up file came back `cf-cache-status: HIT`,
and the review saw one still cached after 44 minutes.

**Impact.** Unless publishing clears that entry, the loop times out with "Central doesn't serve all of 0.5.2" although
the release is live. It then has no tag, no `master` update and no GitHub release, and a re-run may read the same 404
and offer to publish again (#4). Publishing did clear it for 0.4.2 and 0.5.0, so this may not happen every time.
[soleworks/validity#67](https://github.com/soleworks/validity/pull/67) describes such a loop failing after an hour with
the file on Central 4 minutes after the publish.

**Fix.** Add a changing query string to the URL in `CENTRAL_STATUS`, such as `?$$(date +%s)`. It returned
`cf-cache-status: MISS` for the missing file, and 200 for a file that exists. Add `-m 30` too, since `curl` has no time
limit of its own there. That pull request's own fix, `validateDeployment = DeploymentValidation.PUBLISHED`, makes the
publish itself wait for Central, but it also keeps the credentials in a running build for longer.

<a id="issue-4"></a>

#### 4. A re-run before Central serves the release offers to publish it again

**Medium** · Release · small · `Makefile:371`

**What's wrong.** The recipe's only sign of an earlier upload is the jar answering 200, so a 404 always takes the
publish branch. The comment above the target, and the checklist, say a finished step is skipped.

**Impact.** After a timeout, a Ctrl-C during the wait, or a Gradle failure that came after the upload, following the
advice to "run make release again later" asks to publish. A scratch run that answered y ran a second full publish.
Central should reject the duplicate, so the cost is another signed build and a failed run, but there is no way to just
resume the wait. Answering n prints "Nothing was published", which is false.

**Fix.** Let the prompt also accept an answer such as `w`, "already uploaded, just wait", and reword the message for n
to "Not published by this run".

<a id="issue-5"></a>

#### 5. Ctrl-C during the publish leaves the credentials in running daemons

**Medium** · Release, security · small · `Makefile:315`, `Makefile:379`

**What's wrong.** `gradlew --stop` and the `pkill` run after the publish returns, and the recipe has no trap, so an
interrupt skips both. A re-run that finds the version on Central skips them too.

**Impact.** The Gradle and Kotlin daemons keep the signing key, its passphrase and Central's token in their environment
until they time out, about three hours later. Any process running as you can read them with no keychain prompt. The
review reproduced it in a scratch project with Gradle 9.9.4: both daemons survived, and `ps eww` showed all five
variables.

**Fix.** Run the publish on line 315 with `--no-daemon`. In the review's test, both daemons then exited within seconds.
That covers a bare `make publish-maven-central` as well, which a trap in `release` wouldn't. Give `publish-snapshot` the
same flag.

<a id="issue-6"></a>

#### 6. `make release VERSION=x` can publish a different version

**Medium** · Release · small · `Makefile:375`

**What's wrong.** A `VERSION` given on the command line reaches the checks, the prompt, the tag and the polling. Gradle
publishes the version in `gradle.properties`, and nothing compares the two.

**Impact.** The documents say 0.6.0 and `gradle.properties` still says 0.5.2, which was never released. In a scratch run
every check passed, the prompt said "Publish 0.6.0", Gradle was asked for 0.5.2, and the wait for 0.6.0 timed out. On
the real Central that 0.5.2 could never be replaced. It takes an explicit override: without one, `VERSION` comes from
`gradle.properties`, and the documents check catches the mismatch.

**Fix.** Make `_release-docs-check` fail unless `gradle.properties` says `version=$(VERSION)`.

### Low

<a id="issue-7"></a>

#### 7. `ci-ok` and `docs` accept a result from any source

**Low** · Repository settings, security · small · `docs/release-checklist.md:78`

**What's wrong.** In both branches' protection, `ci-ok` and `docs` have a null `app_id`, so any source can report them.
`base-branch` and GitGuardian are tied to their apps. Step 11 accepts that a stolen write token could merge "a pull
request whose checks pass", but this setting also lets it merge one whose checks never ran.

**Impact.** A token that can push, set commit statuses and merge opens a pull request whose commit message says `[skip
ci]`, posts `ci-ok` and `docs` as passing itself, and merges. The next release builds that code beside the signing
key. This follows from the live settings and GitHub's docs; the attack wasn't tried.

The review rated this higher. It is Low here because the fix narrows the gap without closing it: a malicious build
script can pass CI honestly, and a token that may also edit workflows can change what `ci-ok` checks in its own pull
request. Reading the diff before a release (step 2 of the checklist) remains the real defence.

**Fix.** Set `app_id` 15368, GitHub Actions, on both checks in the protection of `develop` and `master`, as step 9
records for `base-branch`, and add that to step 11.

<a id="issue-8"></a>

#### 8. The documented command makes keychain entries that are read without a prompt

**Low** · Release, security · small · pre-existing · `Makefile:74`, `Makefile:459`, `docs/release-checklist.md` step 6,
`AGENTS.md:418`

**What's wrong.** `security` trusts itself with the entries it creates. Its man page says so, and says that `-T ""`
removes that access. The documented `security add-generic-password -a maven-central -s <service> -U -w` leaves it on, so
AGENTS.md's new "the entries ask before every read" isn't true of an entry made that way.

**Impact.** On a new Mac set up from these instructions, any program running as you can run
`security find-generic-password … -w` and get Central's token silently. In a throwaway keychain, an entry made the
documented way was read with no prompt. Updating an entry with `-U` keeps its access list, so entries that already ask
still do.

**Fix.** Add `-T ""` to the command in all four places: the two comment lines, the error message and the checklist.

<a id="issue-9"></a>

#### 9. `make release` can't be resumed once a hotfix has reached `master`

**Low** · Release · small · `Makefile:410`, the `release-promote` target

**What's wrong.** Every run calls `release-promote`, which fails when `origin/master` has commits the tag lacks, even if
`master` already contains the release. Its advice, to merge `master` into `develop`, can't help, because the tag can't
move.

**Impact.** `gh release create` fails (an expired login, say), a docs hotfix is merged to `master`, and `make release`
then stops at "origin/master has commits 0.5.2 lacks" every time. The GitHub release has to be created by hand.

**Fix.** In `release-promote`, exit 0 early when `origin/master` already contains the tagged commit.

<a id="issue-10"></a>

#### 10. An empty or refused keychain entry no longer stops a publish early

**Low** · Release · small · `Makefile:449`, `Makefile:458`

**What's wrong.** Until #53, `_check-gpg-env` and `_check-maven-central-env` read each value and refused an empty one.
They now only ask whether the entry exists, which avoids a second keychain prompt. The publish recipes run Gradle even
when reading a value fails.

**Impact.** Click Deny on a prompt, or have an entry saved empty, and Gradle fails later: at the first signing task with
a PGP checksum error, or for Central's token only at the upload, after the whole build. Neither error names the entry,
and `make release-check` calls an empty entry "ready to release". Nothing is published unsigned or in part.

**Fix.** In the publish recipes, read each value once into a variable, and stop, naming the entry, if it is empty. That
needs no extra prompt.

### Nit

<a id="issue-11"></a>

#### 11. `make release-check` passes notes with the previous version's coordinates

**Nit** · Release · small · `Makefile:491`

**What's wrong.** For `RELEASE_NOTES.md`, the check reads only the section's heading, its date and the end of the
changelog link. Step 3 of the checklist also asks for the new version's Gradle and Maven coordinates.

**Impact.** Copy the 0.5.1 section and miss its coordinate lines: a scratch run printed "0.5.2 is ready to release", and
the GitHub release told readers to install 0.5.1. A compare link that starts at the wrong version passes too.

**Fix.** Also require `com.pambrose.jev4k:jev4k:$(VERSION)` and `com.pambrose.jev4k:jev4k-jvm:$(VERSION)` in that
section.

<a id="issue-12"></a>

#### 12. A failed docs deploy is reported as waiting for approval

**Nit** · Release · small · `Makefile:427`

**What's wrong.** Only a successful `docs.yml` run and a missing one have their own message. Every other state, a failed
or cancelled run included, falls through to "The site deploys once you approve it", and exits 0.

**Impact.** On a re-run after a failed deploy, it tells you to approve a deployment that isn't there, and jev4k.com
stays on the old version.

**Fix.** Add a case for a run that completed without success, which names the result and the run, and exits 1.

<a id="issue-13"></a>

#### 13. The changelog's `[Unreleased]` link always shows an empty comparison

**Nit** · Changelog · small · `CHANGELOG.md:752`

**What's wrong.** The link is `compare/0.5.1...HEAD`. GitHub reads `HEAD` as the default branch, `master`, which stays
at 0.5.1 until the next release. Its API reports 0 commits for that comparison, and 4 for `0.5.1...develop`.

**Fix.** Use `compare/0.5.1...develop`, which step 3 of the checklist already expects.

<a id="issue-14"></a>

#### 14. The "Current state" table still calls 0.5.1 the release in progress

**Nit** · Release checklist · small · pre-existing · `docs/release-checklist.md:33`, `:35`, `:36`

**What's wrong.** The table lists tags and Central only up to 0.5.0, although 0.5.1 is tagged, released and on
Central. The change in #56 edited other rows and the "Verified" line, but not these.

**Fix.** Update the three rows and their date, as step 8 asks after each release.

<a id="issue-15"></a>

#### 15. The checklist overstates what `make release` does

**Nit** · Release checklist · small · `docs/release-checklist.md:173`

**What's wrong.** Step 6 says `make release` does steps 6 and 7 but the deploy approval, and that "The items below are
what it does". It polls three files before it tags. It doesn't check the published set (line 212) or the release page
(lines 254-256), and it doesn't return you to `develop` (line 224).

**Fix.** Say that the items show how to do each step by hand, and list the ones the target leaves to you.
