# Release checklist

How to cut a jev4k release. The one-time setup steps are complete and kept below as a record; every release
follows the steps after them.

This file is for maintainers and isn't part of any published site: Zensical builds `website/jev4k/docs`, and
Dokka includes only `docs/packages.md` (the `includes.from("docs/packages.md")` call in `build.gradle.kts`).

Pull requests go to `develop`. `master`, the default branch GitHub shows visitors, holds the last release: only a
release moves it, fast-forwarded to the release commit with `make release-promote` once it's published (step 7),
and a hotfix (see [Hotfixes](#hotfixes)). `AGENTS.md`'s Branches section has the rules.

## Current state

Verified 2026-09-20; the branch rows on 2026-12-06, the deploy row on 2026-12-16, the review and ruleset rows on
2026-12-27, the required-check rows on 2026-12-29, and the tag, Central, version and release-document rows on
2026-12-31.

| Item                                  | State                                                       |
|---------------------------------------|-------------------------------------------------------------|
| `pambrose/jev4k` on GitHub            | ✅ exists, public, default branch `master`                  |
| Pages source                          | ✅ GitHub Actions (`build_type: workflow`)                  |
| Custom domain `jev4k.com`             | ✅ serving, certificate approved for the apex and `www`     |
| Enforce HTTPS                         | ✅ on; `http://` 301s to `https://`                         |
| Codecov upload secret                 | ✅ none; the `coverage` job uploads with OIDC               |
| `master` on the remote                | ✅ pushed, with `ci.yml` green on it                        |
| `develop` on the remote               | ✅ created from `master` (`e2a5486`); pull requests go here |
| Published site                        | ✅ live at <https://jev4k.com/>, KDocs included             |
| Site deploys                          | on a release or a manual `docs.yml` run, once approved      |
| Required checks on `master`           | `ci-ok`, `docs`, GitGuardian and `base-branch`              |
| Required checks on `develop`          | `ci-ok`, `docs` and GitGuardian                             |
| Required reviews                      | none; a pull request still needs its checks                 |
| Tag rulesets                          | only admins create tags, and nobody moves or deletes them   |
| Git tags                              | ✅ `0.1.0` through `0.5.2` (`6ec90a4`), all released        |
| `com.pambrose:jev4k` on Maven Central | ✅ 0.1.0 published, signed, and resolvable                  |
| `com.pambrose.jev4k:jev4k` on Central | ✅ 0.5.2 published, signed, and resolvable                  |
| `gradle.properties` version           | `0.5.2`, the last release; not bumped since                 |
| `gradle.properties` group             | `com.pambrose.jev4k` from 0.2.0 (0.1.0 was `com.pambrose`)  |
| `CHANGELOG.md` / `RELEASE_NOTES.md`   | 0.5.2 dated 2026-12-31; newer changes are `[Unreleased]`    |

## Before the first release, once

1. [x] **Push `master`** so the workflows run for the first time.
2. [x] **Add the `CODECOV_TOKEN` secret** (repository → Settings → Secrets and variables → Actions). Without
   it the `ci.yml` upload step fails on every run.
3. [x] **Get a green `docs.yml` run.** The first one failed at `actions/configure-pages` because Pages wasn't
   enabled yet. Re-running it once Pages was configured deployed the site, and pushes to `master` have
   published it since. Nothing in the workflow needed changing.
4. [x] **Point `jev4k.com` at Pages.** The apex carries the four `185.199.*.153` A records and the four
   `2606:50c0:800*::153` AAAA records, `www` is a CNAME to `pambrose.github.io`, and GitHub has issued a
   certificate for both names. `pambrose.github.io/jev4k` redirects to the new domain.
5. [x] **Turn on Enforce HTTPS** (Settings → Pages). GitHub leaves the switch off until a certificate is
   provisioned and doesn't flip it afterwards, so it needed setting by hand once the certificate landed.
6. [x] **Check the badges render.** All eight in `README.md:3-10` resolve now that CI, the docs deploy, the
   Central upload and the release all exist: `release: v0.1.0`, `maven-central: v0.1.0` and the Codecov
   percentage were the three waiting on something.
7. [x] **Deploy the site from releases, not from `master` (2026-09-27).** `docs.yml` builds the site on every PR
   and `master` push but deploys it only when a release is published, so jev4k.com never shows a version that
   isn't on Central yet. A release runs on its tag, so the `github-pages` environment allows tags matching
   `[0-9]*.[0-9]*.[0-9]*` as well as the `master` branch (Settings → Environments → github-pages).
8. [x] **Require every CI job (2026-09-27).** Branch protection on `master` requires `ci-ok`, a `ci.yml` job that
   passes only when every other job (the build, the JDK matrix and both native jobs) did, plus the `docs` build
   and GitGuardian.
9. [x] **Hold unreleased work on `develop` (2026-12-06).** Once the change that added the `Base Branch` workflow
   and pointed the workflows, Dependabot and the site's edit links at `develop` had merged to `master` (`e2a5486`):
    - [x] Created `develop` from it: `git push origin origin/master:refs/heads/develop`.
    - [x] Protected `develop` as `master` is: a pull request before merging, the `ci-ok`, `docs` and GitGuardian
      checks, required to be up to date, and no force pushes or deletions. Admins aren't bound, as on `master`.
    - [x] Added the `base-branch` check to `master`'s required checks. GitHub tied it to the GitHub Actions app, the
      one that had reported it, so no other app can satisfy it.
    - [x] Left `master` the default branch, so visitors see the last release.
    - [x] Retargeted Dependabot's open pull request (#30), opened against `master` before the change, to `develop`.
10. [x] **Lock down merges, tags and deploys (2026-12-16),** after a review of what a stolen write token could reach:
    - [x] Required one approving review on `develop` and `master`, which only an admin could bypass. Step 11 dropped it.
    - [x] Named the owner as a required reviewer on the `github-pages` environment, so every deploy waits for approval.
    - [x] Added the "Protect tags" ruleset: only the admin role can create, update or delete a tag.
11. [x] **Drop the required review and lock tags for admins too (2026-12-27):**
    - [x] Dropped the approving review on `develop` and `master`. Nobody else can approve the owner's pull requests, so
      every merge took `gh pr merge --admin`, which skips failing checks too. In exchange, a stolen token with write
      access but no admin rights could now merge a pull request whose checks pass.
    - [x] Added the "Release tags: no moving or deleting" ruleset, which has no admin bypass. "Protect tags" still
      decides who can create a tag.
12. [x] **Accept `ci-ok` and `docs` only from GitHub Actions (2026-12-29).** Both branches' protection now ties the two
    checks to its app (`app_id` 15368), as GitHub had already done for `base-branch`. Before, anything that could set a
    commit status could report them, so a stolen write token could merge a pull request whose checks never ran. A
    change to the workflows or the build can still make them pass, so read the diff before a release (step 2 below).

## Every release

### 1. Pick the version

- [ ] Set `version=` in `gradle.properties`. It is always a plain release number; `-PoverrideVersion=`
  supplies snapshot versions, so no `-SNAPSHOT` is ever committed.
- [ ] Follow SemVer. Anything that changes the public API (`src/commonMain` or any other main source set) is at
  least a minor bump while the library is pre-1.0. The dumps in `api/` show exactly what changed: `make abi-check`
  fails on any difference, and `make abi-update`, run on a Mac, records an intended one.

### 2. Verify the tree

From an up-to-date `develop` checkout (`git switch develop && git pull`).

- [ ] `origin/master` is an ancestor of `develop`, so `master` can fast-forward to the release: any hotfix since the
  last release has been merged back ([Hotfixes](#hotfixes)). `make publish-maven-central` checks this too, but
  finding out here saves a release PR.

  ```bash
  git fetch origin && git merge-base --is-ancestor origin/master origin/develop && echo ok
  ```

- [ ] Read everything merged since the last release before anything builds it:
  `git diff <previous-tag>..origin/develop`, or from the last commit you reviewed. Build scripts, the `Makefile` and
  test sources all run on this Mac, beside the signing key and Central's credentials, so start with `*.gradle.kts`,
  `gradle/`, the `Makefile` and `src/*Test/`.
- [ ] `make tests` on a Mac — kotlinter, detekt, the ABI check, and the suite on the JVM, Node.js (js and wasmJs),
  macOS and the iOS simulator (and the tvOS and watchOS simulators where a device is installed), forced to re-run.
  The Windows tests run in CI (step 4).
- [ ] `make docker-linux-tests` — linuxX64 and linuxArm64 in Docker. linuxArm64 has no Gradle test task, so this
  and CI's QEMU step are the only places its tests run.
- [ ] `make coverage-verify` — the line and branch floors in `build.gradle.kts`.
- [ ] `make zizmor` — no findings in the workflows or `dependabot.yml`, with the online audits on (a `gh` login).
- [ ] `cd website/jev4k && uv run zensical build --clean --strict` — must report "No issues found".
- [ ] `make site-build` — the site plus Dokka KDocs under `/kdocs`.
- [ ] Optional: `make live-tests` and `make example`, which call the real API and spend tokens. Worth doing
  when the request or response mapping changed.
- [ ] `git status` is clean apart from the release edits.

### 3. Update the release documents

- [ ] `CHANGELOG.md`: rename `## [Unreleased]` (or `## [<version>] — unreleased`) to `## [<version>] - YYYY-MM-DD`,
  and point its link reference at the bottom at the tag instead of `develop`.
- [ ] `RELEASE_NOTES.md`: rename `## Unreleased` (or `## v<version> — unreleased`) to `## v<version> — YYYY-MM-DD`,
  give the Gradle and Maven coordinates of the new version, as earlier releases' notes do, and set the
  **Full Changelog** link. The first release has no predecessor, so it links to
  `https://github.com/pambrose/jev4k/commits/<tag>`; later releases use
  `https://github.com/pambrose/jev4k/compare/<previous-tag>...<tag>`.
- [ ] `README.md`: update any version shown in a dependency snippet, `ktor-client-okhttp`'s among them, which is the
  catalog's Ktor version. `make release-check` doesn't check that one.
- [ ] `src/jvmTest/kotlin/website/GettingStarted.txt`: update the released version in the `dependency-gradle`,
  `dependency-kmp`, `dependency-maven` and `exclude-cio` snippets, which the site's Installation page shows, and the
  `ktor-client-okhttp` version in `exclude-cio`, as in the README. The `composite-dependency` snippet tracks
  `gradle.properties` instead (step 8).
- [ ] `plugins/jev4k/.claude-plugin/plugin.json`: set `version` to the release. The coding-agent plugin's skill shows
  the dependency snippets above, and `AgentSkillTest` fails until the snippets and the plugin name the same release.
  Its marketplace serves `master`, so users get the new skill when step 7 moves `master`.
- [ ] Add a new `## [Unreleased]` section to `CHANGELOG.md` only if work continues before the next release.
- [ ] `make release-check`, which changes nothing. It checks that the documents above name the version consistently:
  the changelog's dated section and compare link, nothing left under `[Unreleased]`, the release notes' section on the
  same date with its Gradle and Maven coordinates and Full Changelog link, the snippets and the plugin. It also checks
  that `gradle.properties` holds the same version, that it isn't tagged or on Central yet, that `master` can
  fast-forward to this commit, and that the signing key and Central's keychain entries exist. It reports every problem
  at once, and doesn't read the keychain's secrets, so it asks for nothing.

### 4. Commit and open the release PR

- [ ] Commit the version bump and the release documents together, on a branch of `develop`.
- [ ] Open a PR against `develop` (`gh pr create --base develop`) and wait for the required checks: `ci-ok` (build,
  tests, the Kover floors, the JDK matrix and the native jobs), `docs` (Zensical and Dokka) and GitGuardian. Codecov's
  statuses only report; the Kover floors are the coverage gate. The `zizmor` check isn't required, but should pass
  too. Don't merge until they pass: the squash commit is what step 6 publishes.

### 5. Merge the release PR

The release is published after the merge, from the squash commit on `develop`, so the artifacts on Central are built
from exactly the commit the tag names. Merging into `develop` changes nothing visitors see: the README GitHub shows is
`master`'s, which moves to the release only in step 7, once it's published.

- [ ] Squash-merge the release PR with `gh pr merge <number> --squash` once its checks pass, then update `develop`
  locally (`git switch develop && git pull`) and delete the release branch. Branch protection only merges a PR that is
  up to date with `develop`, so the squash commit's tree is the one the checks passed on.
- [ ] Note the squash commit's hash (`git rev-parse HEAD`). Step 6 publishes that commit, and step 7 tags it and
  fast-forwards `master` to it, even if something else lands on `develop` in between.

### 6. Publish to Maven Central, from the squash commit

`make release`, run in your own terminal with the squash commit checked out, does this step and step 7, except for the
two items listed below. It checks the checkout (clean, and merged into `develop`, or `master` for a hotfix) and the
release documents. Then it asks before publishing, checks the shipped libraries' security advisories
(`make advisories`, which stops it if one applies), publishes, stops the daemons, tags and pushes the commit, runs
`make release-promote`, creates the GitHub release from this version's section of `RELEASE_NOTES.md`, waits for the docs
build (about 3 minutes), approves the site's deploy with your `gh` login and checks that it succeeds.

It doesn't wait until Maven Central serves the release, which can take 30 minutes. The publish itself waits until
Central has validated the upload, and fails if it's rejected. So for that half hour `master`, the GitHub release and
jev4k.com can name a version that doesn't resolve yet.

It skips a step that's already done (Central serves the version, the tag names the commit, `master` is there, the
release exists, the site is deployed), so if it stops partway, fix the cause and run it again from the same commit. If
Central doesn't serve the version yet, the new run can't tell that it's published. When the tag is there, it asks
whether to go on without publishing: answer `y`. When it isn't, answer `s` at the publish prompt, which skips the
upload, then confirm the commit to tag.

Leave the checkout alone until the publish finishes, since Gradle builds whatever is checked out: if it changes, the
target stops before publishing or, once the version is uploaded, before tagging. While it waits for the docs build you
can switch branches.

The items after this list show how to do each step by hand. `make release` leaves these to you:

- Returning to `develop`, if you checked the commit out detached, and checking the release page (step 7).
- Checking that Central serves the release, and the published set (step 8).

Signing and credentials, all outside the repository:

- [ ] `GPG_SIGNING_KEY_ID` is exported and `gpg --list-secret-keys "$GPG_SIGNING_KEY_ID"` finds the key.
- [ ] The macOS keychain holds the passphrase (service `gradle-signing-password`, account `gpg-signing`).
- [ ] The macOS keychain holds Maven Central's user token from central.sonatype.com (services
      `maven-central-username` and `maven-central-password`, account `maven-central`). Both publishing targets check
      for the two entries first, and stop before the build, naming the entry, if one is empty or can't be read. Add a
      missing one with `security add-generic-password -a maven-central -s <service> -T "" -U -w`, which prompts for the
      value, so it stays out of the shell's history. `-T ""` makes macOS ask before each read; without it, any program
      running as you can read the entry silently. `-U` replaces an entry's value but not the apps it trusts, so delete
      one that is read without asking, then add it again. Delete any `mavenCentralUsername` and
      `mavenCentralPassword` left in `~/.gradle/gradle.properties`, which every Gradle build on the machine is given.

Then:

- [ ] Publish from a Mac, with the squash commit checked out: `develop` itself, or `git switch --detach <commit>` if
  anything has merged since. Only macOS builds the Apple targets, and a release that left them out would publish a
  root module pointing at artifacts that don't exist; the publishing targets refuse to run anywhere else.
- [ ] `make publish-maven-central`. It first checks that `origin/master` is an ancestor of the checkout, so `master`
  can fast-forward to the release in step 7. It runs `publishAndReleaseToMavenCentral`, and
  `publishToMavenCentral(automaticRelease = true)` promotes the staging repository on its own, so there is
  nothing to click in the Central portal. It ends once Central has validated the upload, so a success means the commit
  can be tagged, although Central may not serve the files for another 30 minutes.
- [ ] Then make sure no process the publish started is left. It hands Gradle the signing key, its passphrase and Maven
  Central's user token as environment variables, and every process the build starts inherits them. A daemon would keep
  them until it stopped (a Gradle daemon three hours after its last build), so the publish runs with `--no-daemon`, and
  its processes end within seconds of it, after a Ctrl-C too. These stop any other daemon as well:

  ```bash
  ./gradlew --stop                                          # the Gradle daemon, and its workers, Dokka's among them
  pkill -f org.jetbrains.kotlin.daemon.KotlinCompileDaemon  # the Kotlin compile daemon
  ```
- [ ] If the publish fails, nothing visitors see has changed: `master`, and the README GitHub shows, still hold the
  last release. Merge the fix into `develop` in a PR of its own and publish from that squash commit instead, which
  step 7 then tags. A publish that fails before Central releases it (signing, credentials, a rejected upload) leaves
  nothing behind, so the same version can go again; a released version can never be replaced, and a broken one needs
  the next patch version.

### 7. Tag, move `master`, and create the GitHub release

- [ ] Tag the published commit with the bare version number, no `v` prefix, then return to `develop` if it was
  checked out detached:

  ```bash
  git tag <version> <commit> && git push origin <version>
  ```

  The javadoc jars published in step 6 link their sources to `tree/<version>`, so those links work once this tag
  exists, and open the lines that were published, since the tag is the commit they were built from. The "Protect
  tags" ruleset lets only admins push a tag, so the owner's push goes through. Check the commit first: once pushed, a
  tag can't be moved or deleted.

- [ ] `make release-promote` — fast-forwards `master` to the tagged commit, so GitHub shows visitors the new release. It
  pushes the tag's commit, whatever is checked out, and never forces: it refuses a tag origin doesn't have or has on
  another commit, a tag that isn't on `develop` or `master`, and a `master` that has commits the release lacks (an
  unmerged hotfix). A `master` that already contains the release is left as it is. `master`'s protection doesn't bind
  admins, so the owner's push goes through. Do this before the GitHub release, whose docs deploy links to files on
  `master` (the release notes, for one). GitHub answers the push with "Bypassed rule violations for refs/heads/master",
  listing the pull request rule and "required status checks have not succeeded: 2 expected". That's normal:
  `base-branch` and GitGuardian only run on pull requests, so they never report on a pushed commit, and `ci-ok` is still
  running on `develop`'s push.

- [ ] Create the release with the `v`-prefixed title and the notes for this version:

  ```bash
  gh release create <version> --title "v<version>" --notes-file <notes>
  ```

  `<notes>` is the body of this version's section of `RELEASE_NOTES.md`, ending with the **Full Changelog**
  link.

- [ ] If the release breaks anything, the notes open with a `> [!WARNING]` callout saying what breaks and what
  doesn't, and it is the first thing on the release page (GitHub renders it as a Warning box). 0.2.0's is the
  move to the `com.pambrose.jev4k` group. Check the page after publishing: `gh release view <version> --web`.
- [ ] Publishing the release starts `docs.yml`, which deploys jev4k.com from the tag. Its `deploy` job waits for your
  approval in the `github-pages` environment, which `make release` gives. By hand, or for a run it didn't start: open
  the run, click **Review deployments**, tick `github-pages` and choose **Approve and deploy**. Then watch it finish:
  `gh run list --workflow docs.yml --limit 1`, then `gh run watch <run-id>`.

### 8. After

- [ ] Central serves the release, within about 30 minutes of the publish:

  ```bash
  central=https://repo1.maven.org/maven2/com/pambrose/jev4k
  curl -sI "$central/jev4k-jvm/<version>/jev4k-jvm-<version>.jar?$(date +%s)" | head -1
  curl -sI "$central/jev4k/<version>/jev4k-<version>.module?$(date +%s)" | head -1
  ```

  Both return `200`. The query string matters: Central's CDN caches a 404, so asking for a plain URL too early can hide
  the file long after it's there. Central's search index can lag behind the files. If they still aren't there after an
  hour or so, look at the deployment on central.sonatype.com.
- [ ] Check the published set. `jev4k` is the root module (`.module`, POM, metadata jar); `jev4k-jvm` carries the
  jar; `jev4k-js`, `jev4k-wasm-js` and one artifact per native target (`jev4k-macosarm64`, `jev4k-linuxx64`,
  `jev4k-mingwx64`, …) carry klibs. Each has a sources jar, a Dokka HTML javadoc jar, a POM, and a `.asc` for
  every file.
- [ ] The `[<version>]` link at the bottom of `CHANGELOG.md` now resolves.
- [ ] <https://jev4k.com/> and <https://jev4k.com/kdocs/> show the new version.
- [ ] The GitHub release and Maven Central badges in the README show the new number. Both are cached by
  shields.io for a few minutes.
- [ ] A dependency on the new coordinates resolves from a scratch project.
- [ ] `master` and the `<version>` tag name the same commit (`git rev-parse origin/master <version>^{commit}`).
- [ ] Optional: `make llm-evals`, which runs Claude Code on the skill's eval cases at a cost, and record the pass in
  `docs/llm-evals.md`.
- [ ] Bump `gradle.properties` to the next planned version on `develop` when development resumes, together with the
  `composite-dependency` snippet in `src/jvmTest/kotlin/website/GettingStarted.txt`, which names that version.
- [ ] Record the release in "Current state" above: the tag row with the release's commit, the Central row, the
  `gradle.properties` and release-document rows, and the date on its first line. Each release PR updated the rows
  for the release before it, so the table always lagged one behind.

## Hotfixes

A fix the last release can't wait for goes to `master`, since `develop` holds work the release doesn't have:

1. Branch from `master` with a `hotfix/` name (`git switch -c hotfix/<name> origin/master`), the only branches the
   `Base Branch` check lets into `master`, and open its pull request with `gh pr create --base master`. Merge it with
   `gh pr merge <number> --squash`. For a docs fix, that's the whole change: `gh workflow run docs.yml`, which
   runs on `master`, then deploys it once you approve the deployment.
2. For a patch release, make steps 1-3 on the hotfix branch too, and once it's merged, follow steps 5-8 from an
   up-to-date `master` checkout in place of `develop`. `make release-promote` then has nothing to push.
3. Merge `master` into `develop`, through a branch of `develop`:

   ```bash
   git fetch origin
   git switch --no-track -c merge-master-into-develop origin/develop
   git merge --no-ff origin/master
   git push -u origin merge-master-into-develop
   gh pr create --base develop
   ```

   Where the changelogs conflict, keep `develop`'s `Unreleased` section above the hotfix's. Once the pull request's
   checks pass, merge it with a merge commit, never a squash: `gh pr merge <number> --merge`. `develop` then
   holds everything `master` does, so the next release fast-forwards `master` again; `make publish-maven-central`
   refuses one that couldn't.

   Don't open the pull request from `master` itself. `develop`'s branch protection refuses a branch that lacks any of
   its commits, as `master` does, and GitHub's **Update branch** button would merge `develop` into `master`.
