.PHONY: default help stop clean clean-all build tests jvm-tests js-tests native-tests refresh tree depends kdocs \
        site site-build clean-site check-site upgrade-site lint format detekt detekt-baseline zizmor advisories \
        abi-check abi-update coverage coverage-html coverage-xml coverage-log \
        coverage-verify coverage-open coverage-clean versions versions-all api-docs example hotdog-example live-tests \
        llm-evals publish-local publish-local-snapshot publish-snapshot publish-maven-central release-promote \
        release-check release upgrade-wrapper test-jdk all-tests docker-linux-tests platform-tests _check-gpg-env \
        _check-maven-central-env _check-promotable _release-tree-check _release-docs-check _release-unreleased-check \
        _release-docs-deploy \
        _require-version _require-gradle-version _require-jdk _require-macos _require-docker _require-zizmor _require-gh

VERSION := $(shell sed -n 's/^version=\(.*\)/\1/p' gradle.properties)
GRADLE_VERSION := $(shell sed -n 's/^gradle-wrapper = "\(.*\)"/\1/p' gradle/libs.versions.toml)
# The bytecode floor from the catalog, used as the default JDK for `make test-jdk`. The line carries a trailing
# comment, so the capture stops at the closing quote.
JDK ?= $(shell sed -n 's/^jvm-target = "\([^"]*\)".*/\1/p' gradle/libs.versions.toml)

GRADLE := ./gradlew

# The native test tasks this host can run: macOS and the iOS, tvOS and watchOS simulators on a Mac (Gradle skips a
# tvOS or watchOS one when no simulator device for it is installed), mingwX64 under Git Bash or MSYS on Windows, and
# linuxX64 on x86-64 Linux. linuxArm64 has no test task, so an arm64 Linux host runs none (docker-linux-tests covers
# both Linux targets on any host). The other hosts' tasks exist everywhere but are skipped, and CI runs each on its
# own runner. Every task gets --rerun, which re-executes that task alone: --rerun-tasks would also recompile all
# fifteen targets.
HOST_OS := $(shell uname -s)
HOST_ARCH := $(shell uname -m)
ifeq ($(HOST_OS),Darwin)
NATIVE_TESTS := macosArm64Test iosSimulatorArm64Test tvosSimulatorArm64Test watchosSimulatorArm64Test
else ifneq ($(filter MINGW% MSYS%,$(HOST_OS)),)
NATIVE_TESTS := mingwX64Test
else ifeq ($(HOST_ARCH),x86_64)
NATIVE_TESTS := linuxX64Test
else
NATIVE_TESTS :=
endif
JS_TESTS := jsNodeTest wasmJsNodeTest
# Every test task this host runs: the JVM, Node.js, and the native tasks above.
HOST_TESTS := jvmTest $(JS_TESTS) $(NATIVE_TESTS)
RERUN = $(foreach task,$(1),$(task) --rerun)
# Succeeds only when a Docker daemon is running. A recipe fragment, not $(shell): it runs when a recipe needs it.
DOCKER_UP = docker info >/dev/null 2>&1
GRADLE_DIST_URL := https://services.gradle.org/distributions
WEBSITE_DIR := website
SITE_DIR := $(WEBSITE_DIR)/jev4k
# Pull requests go to develop. The default branch, master, holds the last release, which GitHub shows visitors (the
# README's install lines, and the files the docs site links to): release-promote fast-forwards it to each release once
# it's published, and nothing else moves it but a hotfix (AGENTS.md's Branches).
RELEASE_BRANCH := develop
RELEASED_BRANCH := master
# This Makefile, for the recipes that run another of its targets, so `make -f <path> release` runs that file's targets
# against the checkout in the current directory.
SELF := $(abspath $(firstword $(MAKEFILE_LIST)))
SUBMAKE = $(MAKE) --no-print-directory -f $(SELF)
# VERSION with its dots escaped, for grep -E and sed.
VERSION_RE = $(subst .,\.,$(VERSION))
CENTRAL_URL := https://repo1.maven.org/maven2/com/pambrose/jev4k
# The HTTP status Maven Central answers for a file under CENTRAL_URL (000 when it can't be reached). Central's CDN
# caches a 404, so the one a check gets before a publish could hide the release from every check after it: a query
# string that changes makes each request a new URL to the CDN. A recipe fragment.
CENTRAL_STATUS = curl -s -o /dev/null -w '%{http_code}' -m 30 -I "$(CENTRAL_URL)/$(1)?$$(date +%s)"
CENTRAL_JAR = jev4k-jvm/$(VERSION)/jev4k-jvm-$(VERSION).jar

# Sets the variable $(1) from the macOS keychain's entry (account $(2), service $(3)), or stops the recipe, naming the
# entry, when it is empty or can't be read, as when its prompt is refused. A recipe fragment.
KEYCHAIN_VALUE = $(1)=$$(security find-generic-password -a "$(2)" -s "$(3)" -w) && [ -n "$$$(1)" ] \
	|| { echo "ERROR: keychain entry '$(3)' (account '$(2)') is empty or couldn't be read" >&2; exit 1; }

# Signing credentials for Maven Central: the GPG key comes from the local keyring (GPG_SIGNING_KEY_ID) and its
# passphrase from the macOS keychain. Maven Central's credentials come from the keychain too (MAVEN_CENTRAL_ENV,
# below). PUBLISH exports them.
GPG_ENV = \
	ORG_GRADLE_PROJECT_signingInMemoryKey=$$(gpg --armor --export-secret-keys "$$GPG_SIGNING_KEY_ID"); \
	[ -n "$$ORG_GRADLE_PROJECT_signingInMemoryKey" ] \
		|| { echo "ERROR: gpg exported no secret key for GPG_SIGNING_KEY_ID=$$GPG_SIGNING_KEY_ID" >&2; exit 1; }; \
	ORG_GRADLE_PROJECT_signingInMemoryKeyId=$$GPG_SIGNING_KEY_ID; \
	$(call KEYCHAIN_VALUE,ORG_GRADLE_PROJECT_signingInMemoryKeyPassword,gpg-signing,gradle-signing-password)

# Maven Central's credentials, a user token's name and password from central.sonatype.com, from the macOS keychain, as
# the signing key's passphrase is: the maven-central-username and maven-central-password entries (account
# maven-central), shared by every repository that publishes this way. They reach only the publishing commands, as the
# vanniktech plugin's mavenCentralUsername and mavenCentralPassword, never ~/.gradle/gradle.properties, which every
# Gradle build on the machine is given. Add them once with
#   security add-generic-password -a maven-central -s maven-central-username -T "" -U -w
#   security add-generic-password -a maven-central -s maven-central-password -T "" -U -w
# each of which asks for the value, so it stays out of the shell's history. -T "" makes macOS ask before each read:
# without it the entry trusts the security command, so any program running as you can read it silently.
MAVEN_CENTRAL_ENV = \
	$(call KEYCHAIN_VALUE,ORG_GRADLE_PROJECT_mavenCentralUsername,maven-central,maven-central-username); \
	$(call KEYCHAIN_VALUE,ORG_GRADLE_PROJECT_mavenCentralPassword,maven-central,maven-central-password)

# Runs Gradle with the arguments $(1) and the credentials above in its environment, which every process the build starts
# inherits. A daemon would keep them until it stopped, hours later, and an interrupt would skip any cleanup, so a
# publish uses none: --no-daemon's Gradle and Kotlin processes end with the build, however it ends.
PUBLISH = $(GPG_ENV); $(MAVEN_CENTRAL_ENV); \
	export $(addprefix ORG_GRADLE_PROJECT_,signingInMemoryKey signingInMemoryKeyId signingInMemoryKeyPassword \
		mavenCentralUsername mavenCentralPassword); \
	echo "$(GRADLE) --no-daemon $(1)"; \
	$(GRADLE) --no-daemon $(1)

default: help

help:  ## Show this help (list of targets)
	@awk 'BEGIN {FS = ":.*?## "; printf "Usage: make <target>\n\nTargets:\n"} \
		/^[a-zA-Z0-9_-]+:.*?## / {printf "  \033[36m%-24s\033[0m %s\n", $$1, $$2}' $(MAKEFILE_LIST)

stop:  ## Stop the running Gradle daemon
	$(GRADLE) --stop

clean:  ## Remove Gradle build outputs
	$(GRADLE) clean

clean-all: clean clean-site  ## clean + remove .gradle and .kotlin caches and the docs site
	rm -rf .gradle .kotlin

# `build -x allTests` would still run each target's test task, so this names what `build` does besides testing.
# `assemble` compiles no test sources, so jvmTestClasses is named too: it compiles the documentation examples and
# JavaInterop.java, which break when the API they show changes.
build:  ## Clean build without tests: compile every target and the JVM test sources, lint, detekt, and the ABI check
	$(GRADLE) clean assemble jvmTestClasses lintKotlin detekt checkKotlinAbi

tests:  ## Run lint, detekt, the ABI check, and every test this host can run (forces the tests to re-run)
	$(GRADLE) check $(call RERUN,$(HOST_TESTS))

jvm-tests:  ## Run the JVM tests only, the quickest loop
	$(GRADLE) $(call RERUN,jvmTest)

js-tests:  ## Run the tests on Node.js, for the js and wasmJs targets
	$(GRADLE) $(call RERUN,$(JS_TESTS))

native-tests:  ## Run the native tests this host supports (macOS + Apple simulators on a Mac, linuxX64, mingwX64)
ifeq ($(NATIVE_TESTS),)
	@echo "No native test task runs on this host ($(HOST_OS) $(HOST_ARCH))"
else
	$(GRADLE) $(call RERUN,$(NATIVE_TESTS))
endif

# The Linux tests without a Linux machine. Both Linux test binaries are linked here (the build wires in Kotest's
# entry-point generator, which the plugin skips for targets the host can't run), then each runs in a container of
# its own architecture; Docker Desktop on Apple Silicon runs linux/amd64 under emulation. A Kotest binary exits 0
# even when a test fails, because Gradle reads the verdict from its TeamCity messages, so this does the same: no
# Kotest summary (a crash, or a binary with no specs) or any failed test fails the target. The image is Ubuntu plus
# ca-certificates, which the Curl engine needs for TLS; `JEV4K_LIVE=1 make docker-linux-tests` runs the probes. It is
# pinned by its multi-arch digest, so every run tests against the same image; Dependabot doesn't track it, so bump it
# by hand (Docker Hub's library/buildpack-deps tags list the digest).
LINUX_TEST_IMAGE := buildpack-deps:noble-curl@sha256:48a80dfb7e2f2d1e93dbfff934fd2f187f306eef36cb5359ef8bba0ffe9205b3
LINUX_TEST_LOGS := build/docker-linux-tests

# The targets to run, as target:architecture pairs. CI's build job has already run linuxX64's tests, so it passes
# LINUX_TEST_TARGETS=linuxArm64:arm64.
LINUX_TEST_TARGETS ?= linuxX64:amd64 linuxArm64:arm64
LINUX_TEST_LINKS = $(foreach pair,$(LINUX_TEST_TARGETS),linkDebugTest$(subst linux,Linux,$(firstword $(subst :, ,$(pair)))))

docker-linux-tests: _require-docker  ## Run the linuxX64 and linuxArm64 tests in Docker containers
	$(GRADLE) $(LINUX_TEST_LINKS)
	@mkdir -p $(LINUX_TEST_LOGS)
	@status=0; \
	for pair in $(LINUX_TEST_TARGETS); do \
		target=$${pair%%:*}; arch=$${pair##*:}; log=$(LINUX_TEST_LOGS)/$$target.log; \
		echo "== $$target on linux/$$arch ($(LINUX_TEST_IMAGE))"; \
		docker run --rm --platform linux/$$arch -e JEV4K_LIVE \
			-v "$(CURDIR)/build/bin/$$target/debugTest:/tests:ro" $(LINUX_TEST_IMAGE) /tests/test.kexe > $$log 2>&1; \
		code=$$?; \
		grep -v -E '^(##teamcity|\[(=+|-+| +PASSED +)\])' $$log; \
		if [ $$code -ne 0 ] || ! grep -q 'Specs:' $$log || grep -q '^##teamcity\[testFailed' $$log; then \
			echo "FAILED: $$target (exit code $$code, full log in $$log)" >&2; status=1; \
		fi; \
	done; \
	exit $$status

# The suite on every platform this host can reach, and nothing else: no lint, ABI check, JDK matrix or coverage.
# That is the JVM, Node.js (js and wasmJs), this host's native tasks (the Apple ones on a Mac), and both Linux
# targets in Docker, which is checked first rather than after the Gradle run. --continue lets every Gradle platform
# report before the first failure stops the run; the Docker step runs only if they all pass.
platform-tests: _require-docker  ## Run the tests on every platform: JVM, Node.js, this host's native, and Docker Linux
	$(GRADLE) --continue $(call RERUN,$(HOST_TESTS))
	$(MAKE) docker-linux-tests

# Reproduce one row of CI's JDK matrix. The tests normally run on the build toolchain, so this is the only way
# to exercise the bytecode floor locally. JDK defaults to that floor, the row most likely to catch something.
test-jdk: _require-jdk  ## Run the tests on a specific JDK, e.g. make test-jdk JDK=21
	$(GRADLE) $(call RERUN,jvmTest) -PtestJavaVersion=$(JDK)

# Every test target in one run, in the order that fails cheapest first. The JDK list mirrors the matrix in
# .github/workflows/ci.yml, including the toolchain row that `tests` has already covered, so a green run here
# means the same thing a green CI run does. The Linux tests (which CI runs on its ubuntu runner) and the live tests
# need something this host may not have, Docker or an API key, so each runs only when it is available and is
# reported as skipped when it isn't, rather than failing the whole target.
TEST_JDKS ?= 17 21 25

all-tests:  ## Run every test target: tests, the CI JDK matrix, coverage floors, Docker Linux tests, live tests
	$(MAKE) tests
	@for jdk in $(TEST_JDKS); do \
		$(MAKE) test-jdk JDK=$$jdk || exit 1; \
	done
	$(MAKE) coverage-verify
	@if $(DOCKER_UP); then \
		$(MAKE) docker-linux-tests; \
	else \
		echo "SKIP: docker-linux-tests (no running Docker daemon)"; \
	fi
	@if [ -n "$$TYPESAFE_API_KEY" ] || grep -qs '^TYPESAFE_API_KEY=..*' .env; then \
		$(MAKE) live-tests; \
	else \
		echo "SKIP: live-tests (no TYPESAFE_API_KEY in the environment or .env)"; \
	fi

# --refresh-dependencies only applies to what the invocation resolves, so it needs a task. With none, Gradle
# runs `help` and re-resolves nothing but the build-script classpath. `dependencies` touches every
# configuration; the report itself is what `make depends` is for, so it is discarded here.
refresh:  ## Re-resolve every dependency, ignoring the cached versions
	$(GRADLE) --refresh-dependencies dependencies -q >/dev/null

tree:  ## Print Gradle dependency tree (quiet)
	$(GRADLE) -q dependencies

depends:  ## Print Gradle dependency report
	$(GRADLE) dependencies

kdocs:  ## Generate Dokka HTML site (build/dokka/html)
	$(GRADLE) dokkaGeneratePublicationHtml

site: clean-site  ## Serve the docs site locally with Zensical (http://localhost:8000)
	cd $(SITE_DIR) && uv run zensical serve

site-build: clean-site kdocs  ## Build the static docs site into website/jev4k/site, with KDocs under /kdocs
	cd $(SITE_DIR) && uv run --locked zensical build --clean --strict
	cp -r build/dokka/html $(SITE_DIR)/site/kdocs

clean-site:  ## Remove the generated docs site and its cache
	rm -rf $(SITE_DIR)/site $(SITE_DIR)/.cache

check-site:  ## Check for outdated docs-site dependencies
	cd $(WEBSITE_DIR) && env -u VIRTUAL_ENV uv lock --upgrade --dry-run

upgrade-site:  ## Upgrade the docs-site dependencies
	cd $(WEBSITE_DIR) && env -u VIRTUAL_ENV uv lock --upgrade

lint:  ## Run kotlinter and detekt
	$(GRADLE) lintKotlin detekt

format:  ## Reformat Kotlin sources with kotlinter (ktlint)
	$(GRADLE) formatKotlin

detekt:  ## Run detekt static analysis
	$(GRADLE) detekt

detekt-baseline:  ## Refresh detekt baseline
	$(GRADLE) detektBaseline

# The zizmor workflow's audits of the workflows and dependabot.yml. The online audits, which catch a pinned SHA that
# isn't a commit of its action or a known-vulnerable action, need a GitHub token: GH_TOKEN if it is set, else the gh
# CLI's. With neither, only the offline audits run. zizmor rejects an empty GH_TOKEN, so it is unset, not passed on.
zizmor: _require-zizmor  ## Audit the GitHub Actions workflows and dependabot.yml with zizmor, as CI does
	@GH_TOKEN="$${GH_TOKEN:-$$(gh auth token 2>/dev/null)}"; \
	if [ -n "$$GH_TOKEN" ]; then export GH_TOKEN; else unset GH_TOKEN; echo "No GitHub token: offline audits only"; fi; \
	zizmor .

# The libraries jev4k's JVM consumers get at runtime, against GitHub's advisory database and the security advisories
# each library's own project has published, which the database, and so Dependabot, can lack. It fails when one applies.
# The com.pambrose.advisories Gradle plugin does the work, through gh, which has to be logged in (or GH_TOKEN set).
advisories:  ## Check the shipped libraries against their projects' security advisories
	$(GRADLE) advisories

abi-check:  ## Check the public API against the dumps in api/ (also part of `make tests`)
	$(GRADLE) checkKotlinAbi

# Linux compiles the Apple klibs too, but only a Mac has been checked to write a complete klib dump.
abi-update: _require-macos  ## Rewrite the API dumps in api/ after an intended API change
	$(GRADLE) updateKotlinAbi

coverage: coverage-html coverage-xml  ## Generate HTML and XML coverage reports

coverage-html:  ## Generate HTML coverage report
	$(GRADLE) koverHtmlReport

coverage-xml:  ## Generate XML coverage report (what CI uploads to Codecov)
	$(GRADLE) koverXmlReport

coverage-log:  ## Print coverage % to console
	$(GRADLE) koverLog

coverage-verify:  ## Check coverage against the line and branch floors in build.gradle.kts
	$(GRADLE) koverVerify

coverage-open: coverage-html  ## Open the HTML coverage report
	open build/reports/kover/html/index.html

coverage-clean:  ## Remove coverage reports and test outputs
	$(GRADLE) cleanJvmTest
	rm -rf build/reports/kover build/kover

# dependencyUpdates is marked incompatible with the configuration cache (build.gradle.kts), so a run with the cache on
# builds an entry only to discard it, and says so. --no-configuration-cache skips the cache for this run instead.
# build.gradle.kts gives the task a formatter that lists only what is behind; versions-all names the plugin's own plain
# report, which also lists everything up to date.
versions:  ## List the dependencies with newer versions, and any that could not be checked
	$(GRADLE) dependencyUpdates --no-configuration-cache --no-parallel

versions-all:  ## The plugin's full dependency report, up-to-date dependencies included
	$(GRADLE) dependencyUpdates --no-configuration-cache --no-parallel --output-formatter=plain

api-docs:  ## Re-download the cached TypeSafe docs into jev-docs/pages
	./jev-docs/refresh.sh

example:  ## Run the Triage example against the live API (needs TYPESAFE_API_KEY)
	$(GRADLE) runExample

hotdog-example:  ## Run the hot dog image example against the live API (needs TYPESAFE_API_KEY)
	$(GRADLE) runHotDogExample

# The JVM runs LiveSmokeTest, which spends tokens, and LiveProbeTest; the other platforms run LiveProbeTest, whose
# two calls spend none. Each task is filtered to those specs; wasmJsNodeTest ignores the filter and runs its whole
# suite, which is harmless. The simulators only see variables prefixed SIMCTL_CHILD_, so their probes stay skipped:
# a test binary spawned by simctl can't validate any TLS certificate, so they would fail there regardless.
LIVE_PROBE_TESTS = $(foreach task,$(1),$(task) --rerun --tests "com.pambrose.jev4k.LiveProbeTest")
live-tests:  ## Run the live API tests: the JVM smoke tests (needs TYPESAFE_API_KEY) and each platform's probes
	JEV4K_LIVE=1 $(GRADLE) jvmTest --rerun --tests "com.pambrose.jev4k.LiveSmokeTest" \
		--tests "com.pambrose.jev4k.LiveProbeTest" $(call LIVE_PROBE_TESTS,$(JS_TESTS) $(NATIVE_TESTS))

# The coding-agent evals run Claude Code on each case under plugins/jev4k/evals, with the skill and without it, and
# grade what it wrote; docs/llm-evals.md describes them. They cost money, so CI never runs them. CASE, RUNS, MODEL,
# JUDGE_MODEL, MAX_COST, JOBS and ABLATION pass through to `claude plugin eval`; PUBLISH=1 publishes the HTML report.
llm-evals:  ## Run the coding-agent evals of the jev4k skill, with and without it (runs Claude Code at a cost)
	cd plugins/jev4k && claude plugin eval . --keep-temp --trust-plugin --threshold 0 \
		--allow-tools Write Edit WebFetch WebSearch $(if $(PUBLISH),,--no-publish) $(if $(CASE),--case $(CASE)) \
		$(if $(RUNS),--runs $(RUNS)) $(if $(MODEL),--model $(MODEL)) $(if $(JUDGE_MODEL),--judge-model $(JUDGE_MODEL)) \
		$(if $(MAX_COST),--max-cost-usd $(MAX_COST)) $(if $(JOBS),-j $(JOBS)) $(if $(ABLATION),--ablation $(ABLATION))

publish-local: _require-version  ## Publish artifacts to the local Maven repository
	$(GRADLE) publishToMavenLocal

publish-local-snapshot: _require-version  ## Publish a -SNAPSHOT artifact to the local Maven repository
	$(GRADLE) -PoverrideVersion=$(VERSION)-SNAPSHOT publishToMavenLocal

# A release carries every target, and only a Mac links and tests the Apple ones, so releases are published from one.
publish-snapshot: _require-version _require-macos _check-gpg-env _check-maven-central-env  ## Publish a -SNAPSHOT artifact to Maven Central
	@$(call PUBLISH,-PoverrideVersion=$(VERSION)-SNAPSHOT publishToMavenCentral)

publish-maven-central: _require-version _require-macos _check-promotable _check-gpg-env _check-maven-central-env  ## Publish a release artifact to Maven Central
	@$(call PUBLISH,-Pjev4k.sourceRef=$(VERSION) publishAndReleaseToMavenCentral)

# Step 7 of docs/release-checklist.md, once the release is published and its tag is pushed: fast-forwards master to
# the commit tagged VERSION, whichever commit is checked out. The push is never forced, so a master that moved since the
# publish is refused, not overwritten; master's protection doesn't bind admins, so its owner's push goes through. A
# hotfix, released from master, has nothing to push, and neither has a release that master already contains, as when a
# later hotfix was merged on top of it.
# The tag must be on origin and name the same commit there, since the javadoc jars' source links open tree/VERSION. The
# ls-remote asks for both names because only an annotated tag's peeled ^{} line names its commit; a lightweight tag has
# just the one line.
release-promote: _require-version  ## Fast-forward master to the release tagged VERSION (after the tag is pushed)
	@tagged=$$(git rev-parse -q --verify "refs/tags/$(VERSION)^{commit}") \
		|| { echo "ERROR: there's no tag $(VERSION); tag the published commit first" >&2; exit 1; }; \
	remote=$$(git ls-remote --tags origin "refs/tags/$(VERSION)" "refs/tags/$(VERSION)^{}") || exit 1; \
	pushed=$$(printf '%s\n' "$$remote" \
		| awk '{ sha = $$1 } $$2 ~ /\^\{\}$$/ { peeled = $$1 } END { print (peeled != "" ? peeled : sha) }'); \
	[ -n "$$pushed" ] \
		|| { echo "ERROR: origin has no tag $(VERSION); push it first: git push origin $(VERSION)" >&2; exit 1; }; \
	[ "$$pushed" = "$$tagged" ] \
		|| { echo "ERROR: origin's tag $(VERSION) names $$pushed, but the local one names $$tagged;" \
			"find out which is the published commit before promoting" >&2; exit 1; }; \
	git fetch -q origin $(RELEASE_BRANCH) $(RELEASED_BRANCH) || exit 1; \
	{ git merge-base --is-ancestor "$$tagged" origin/$(RELEASE_BRANCH) \
		|| git merge-base --is-ancestor "$$tagged" origin/$(RELEASED_BRANCH); } \
		|| { echo "ERROR: $(VERSION) isn't on origin/$(RELEASE_BRANCH) or origin/$(RELEASED_BRANCH)" >&2; exit 1; }; \
	! git merge-base --is-ancestor "$$tagged" origin/$(RELEASED_BRANCH) \
		|| { echo "$(RELEASED_BRANCH) already contains the $(VERSION) release"; exit 0; }; \
	git merge-base --is-ancestor origin/$(RELEASED_BRANCH) "$$tagged" \
		|| { echo "ERROR: origin/$(RELEASED_BRANCH) has commits $(VERSION) lacks, so it can't fast-forward to it;" \
			"merge it into $(RELEASE_BRANCH) first" >&2; exit 1; }; \
	git push --quiet origin "$$tagged:refs/heads/$(RELEASED_BRANCH)" \
		&& echo "Fast-forwarded $(RELEASED_BRANCH) to $$(git rev-parse --short "$$tagged"), the $(VERSION) release"

# Step 3 of docs/release-checklist.md, run once the release documents are edited and again before publishing: the
# documents name VERSION consistently, VERSION isn't tagged or on Central yet, master can fast-forward to this commit,
# and the signing key and Central's credentials are in place. It changes nothing (beyond what a fetch updates), reads
# no keychain secret, and reports every problem rather than stopping at the first.
release-check: _require-version _require-macos  ## Check the release docs, the version and the credentials before releasing VERSION
	@status=0; \
	for check in _release-docs-check _release-unreleased-check _check-promotable _check-gpg-env \
		_check-maven-central-env; do \
		$(SUBMAKE) $$check || status=1; \
	done; \
	[ $$status -eq 0 ] || exit 1; \
	echo "$(VERSION) is ready to release; once its PR is merged, run make release from the squash commit"

# Steps 6 and 7 of docs/release-checklist.md, run in your own terminal from the merged release commit, since signing
# asks for the GPG passphrase: publish VERSION from HEAD, stop the daemons that saw the credentials, tag HEAD and push
# the tag, fast-forward master (release-promote), create the GitHub release from RELEASE_NOTES.md's section, and approve
# the docs deploy it starts (_release-docs-deploy). It asks before publishing, and once told to, uploads nothing if a
# security advisory covers a shipped library (make advisories).
# It doesn't wait for Maven Central to serve the release, which can take 30 minutes: the publish itself waits until
# Central has validated the upload, and fails if it's rejected. What's left is Central copying the files out.
# A step already done is skipped (Central serves VERSION, the tag names HEAD, master is there, the release exists, the
# site is deployed), so after a failure, fix the cause and run it again from the same commit. An upload Central doesn't
# serve yet looks like none at all, so a run that finds the tag asks whether to go on without publishing, and one that
# doesn't takes s at the publish prompt, to skip an upload that's already made.
# Gradle builds whatever is checked out when it runs, so a checkout that changed since it was checked stops the run,
# before the publish or before the tag. After that, everything comes from the saved commit and VERSION, not from the
# checkout, so switching branches while it waits for the docs build does no harm.
release: _require-version _require-macos _require-gh  ## Publish VERSION from HEAD, then tag, promote, create the GitHub release and deploy the docs (asks first)
	@set -e; \
	head=$$(git rev-parse HEAD); short=$$(git rev-parse --short HEAD); subject=$$(git log -1 --format=%s); \
	unchanged() { [ "$$(git rev-parse HEAD)" = "$$head" ] && [ -z "$$(git status --porcelain)" ]; }; \
	$(SUBMAKE) _release-tree-check _release-docs-check; \
	tagged=$$(git rev-parse -q --verify "refs/tags/$(VERSION)^{commit}" || true); \
	[ -z "$$tagged" ] || [ "$$tagged" = "$$head" ] \
		|| { echo "ERROR: the tag $(VERSION) names $$(git rev-parse --short "$$tagged"), not HEAD ($$short)" >&2; exit 1; }; \
	published=no; served=no; \
	case "$$($(call CENTRAL_STATUS,$(CENTRAL_JAR)))" in \
	200) served=yes; echo "Maven Central already serves $(VERSION), so it isn't published again" ;; \
	404) \
		if [ -n "$$tagged" ]; then \
			printf '%s is tagged here, but Maven Central does not serve it yet. Go on without publishing it? %s [y/N] ' \
				"$(VERSION)" "Only if an earlier run did"; \
			read -r answer || answer=; \
			case "$$answer" in y|Y) ;; *) echo; echo "Stopped; nothing was published by this run"; exit 1 ;; esac; \
		else \
			$(SUBMAKE) _release-unreleased-check _check-promotable _check-gpg-env _check-maven-central-env; \
			printf 'Publish %s to Maven Central from %s, "%s"? [y/N], or s to skip the upload if an earlier run made it: ' \
				"$(VERSION)" "$$short" "$$subject"; \
			read -r answer || answer=; \
			case "$$answer" in \
			y|Y) \
				$(SUBMAKE) advisories; \
				unchanged || { echo "ERROR: the checkout changed since it was checked, so nothing was published;" \
					"check out the commit to release, clean, and run make release again" >&2; exit 1; }; \
				status=0; $(SUBMAKE) publish-maven-central || status=$$?; \
				$(GRADLE) --stop >/dev/null 2>&1 || true; \
				pkill -f org.jetbrains.kotlin.daemon.KotlinCompileDaemon || true; \
				[ $$status -eq 0 ] || { echo "ERROR: the publish failed. If the upload got through all the same" \
					"(central.sonatype.com lists it, and not as failed), run make release again and answer s" >&2; \
					exit $$status; }; \
				unchanged || { echo "ERROR: $(VERSION) was uploaded, but the checkout changed during the publish, so it" \
					"isn't tagged. Find out which commit was built, check it out, clean, run make release again" \
					"and answer s" >&2; exit 1; }; \
				published=yes ;; \
			s|S) ;; \
			*) echo "Not published by this run"; exit 1 ;; \
			esac; \
		fi ;; \
	*) echo "ERROR: couldn't reach Maven Central" >&2; exit 1 ;; \
	esac; \
	if [ -z "$$tagged" ]; then \
		if [ $$published = no ]; then \
			printf 'Another run published %s. Tag %s, "%s", as %s? Only if it is the commit published [y/N] ' \
				"$(VERSION)" "$$short" "$$subject" "$(VERSION)"; \
			read -r answer || answer=; \
			case "$$answer" in y|Y) ;; *) echo "Not tagged"; exit 1 ;; esac; \
		fi; \
		git tag "$(VERSION)" "$$head"; \
	fi; \
	remote=$$(git ls-remote --tags origin "refs/tags/$(VERSION)"); \
	[ -n "$$remote" ] || git push --quiet origin "refs/tags/$(VERSION)"; \
	$(SUBMAKE) VERSION="$(VERSION)" release-promote; \
	if gh release view "$(VERSION)" >/dev/null 2>&1; then \
		echo "The GitHub release $(VERSION) already exists"; \
	else \
		notes=$$(mktemp); \
		git show "$$head:RELEASE_NOTES.md" \
			| awk -v h='## v$(VERSION) — ' 'index($$0, h) == 1 { f = 1; next } /^## v/ { f = 0 } f' \
			| sed '/./,$$!d' > "$$notes"; \
		gh release create "$(VERSION)" --verify-tag --title "v$(VERSION)" --notes-file "$$notes"; \
		rm -f "$$notes"; \
	fi; \
	echo "Released $(VERSION)"; \
	[ $$served = yes ] || echo "Maven Central can take up to 30 minutes to serve it"; \
	$(SUBMAKE) VERSION="$(VERSION)" _release-docs-deploy

# The last step of make release. The GitHub release starts docs.yml on its tag, and the github-pages environment holds
# that run's deploy until its required reviewer, the maintainer, approves it. This waits for the docs build (about 3
# minutes), approves the deploy with the maintainer's own gh login, and follows it to the end (seconds). It approves
# only the run for the tagged commit, and only github-pages, so a deploy started any other way still waits on GitHub.
# Each poll looks at the run afresh, and a lookup that fails counts as one that found nothing, so a re-run goes on
# wherever the run is. A poll is 10 seconds: it gives up after 2 minutes without a run, and after 20 if the run
# doesn't finish.
_release-docs-deploy: _require-version _require-gh
	@head=$$(git rev-parse -q --verify "refs/tags/$(VERSION)^{commit}") \
		|| { echo "ERROR: there's no tag $(VERSION)" >&2; exit 1; }; \
	fail() { echo; echo "ERROR: $(VERSION) is released, but $$*" >&2; exit 1; }; \
	printf 'Waiting for the docs build, to approve its deploy to jev4k.com'; \
	tries=0; seen=no; approved=no; \
	while :; do \
		set -- $$(gh run list --workflow docs.yml --event release --branch "$(VERSION)" --commit "$$head" --limit 1 \
			--json databaseId,url,status,conclusion \
			--jq '.[] | "\(.databaseId) \(.url) \(.status) \(.conclusion)"' 2>/dev/null); \
		[ -z "$$1" ] || { seen=yes; id=$$1; url=$$2; }; \
		case "$$3" in \
		completed) \
			[ "$$4" = success ] || fail "its docs deploy ended in $$4: $$url. jev4k.com still shows the last" \
				"release; re-run the failed jobs there, then run make release again, which approves the deploy"; \
			echo " done"; echo "jev4k.com is deployed: $$url"; exit 0 ;; \
		waiting) \
			environment=$$(gh api "repos/{owner}/{repo}/actions/runs/$$id/pending_deployments" \
				--jq '.[].environment | select(.name == "github-pages") | .id' 2>/dev/null) || environment=; \
			if [ -n "$$environment" ] && [ $$approved = no ]; then \
				gh api --silent -X POST "repos/{owner}/{repo}/actions/runs/$$id/pending_deployments" \
					-F "environment_ids[]=$$environment" -f state=approved -f comment="Approved by make release" \
					|| fail "gh couldn't approve its docs deploy. Run make release again, or approve it at $$url"; \
				approved=yes; printf ' approved'; \
			fi ;; \
		esac; \
		tries=$$((tries + 1)); \
		[ $$seen = yes ] || [ $$tries -lt 12 ] \
			|| fail "no docs.yml run for it has appeared. Look for one in the repository's Actions tab, then run make" \
				"release again, which approves its deploy"; \
		[ $$tries -lt 120 ] || fail "its docs run hasn't finished after 20 minutes: $$url. Run make release again to go on"; \
		printf .; sleep 10; \
	done

# Gradle's documented upgrade procedure: the first run rewrites gradle-wrapper.properties using the *old*
# wrapper jar; the second run regenerates the wrapper itself with the new version. Both runs carry the
# checksum, so gradle-wrapper.properties keeps pinning the distribution that gradlew is allowed to unpack.
upgrade-wrapper: _require-gradle-version  ## Upgrade the Gradle wrapper to the catalog version
	@sha="$$(curl -fsSL $(GRADLE_DIST_URL)/gradle-$(GRADLE_VERSION)-bin.zip.sha256)" && \
	[ -n "$$sha" ] || { echo "ERROR: could not fetch the checksum for Gradle $(GRADLE_VERSION)" >&2; exit 1; }; \
	$(GRADLE) wrapper --gradle-version=$(GRADLE_VERSION) --distribution-type=bin \
		--gradle-distribution-sha256-sum="$$sha" && \
	$(GRADLE) wrapper --gradle-version=$(GRADLE_VERSION) --distribution-type=bin \
		--gradle-distribution-sha256-sum="$$sha"

_check-gpg-env:
	@if [ -z "$$GPG_SIGNING_KEY_ID" ]; then \
		echo "ERROR: GPG_SIGNING_KEY_ID is not set" >&2; exit 1; \
	fi
	@if ! gpg --list-secret-keys "$$GPG_SIGNING_KEY_ID" >/dev/null 2>&1; then \
		echo "ERROR: no GPG secret key found for GPG_SIGNING_KEY_ID=$$GPG_SIGNING_KEY_ID" >&2; exit 1; \
	fi
	@if ! security find-generic-password -a 'gpg-signing' -s 'gradle-signing-password' >/dev/null 2>&1; then \
		echo "ERROR: keychain entry 'gradle-signing-password' (account 'gpg-signing') is missing" >&2; exit 1; \
	fi

# Fails, naming the keychain entry, when either of Maven Central's credentials is missing. Like _check-gpg-env, it only
# looks the entries up: reading a value (-w) decrypts it, which the keychain asks about first when the entry trusts no
# app, so a check would ask for each entry before the publish asks again.
_check-maven-central-env:
	@for entry in maven-central-username maven-central-password; do \
		if ! security find-generic-password -a 'maven-central' -s "$$entry" >/dev/null 2>&1; then \
			echo "ERROR: keychain entry '$$entry' (account 'maven-central') is missing; add it with: security add-generic-password -a maven-central -s $$entry -T \"\" -U -w" >&2; \
			exit 1; \
		fi; \
	done

# The checkout `make release` publishes: clean, and a commit already merged into develop, or into master for a hotfix.
_release-tree-check:
	@git fetch -q origin $(RELEASE_BRANCH) $(RELEASED_BRANCH) || { echo "ERROR: could not fetch origin" >&2; exit 1; }
	@[ -z "$$(git status --porcelain)" ] \
		|| { echo "ERROR: the checkout has uncommitted or untracked changes; release from a clean one" >&2; exit 1; }
	@{ git merge-base --is-ancestor HEAD origin/$(RELEASE_BRANCH) \
		|| git merge-base --is-ancestor HEAD origin/$(RELEASED_BRANCH); } \
		|| { echo "ERROR: HEAD isn't on origin/$(RELEASE_BRANCH) or origin/$(RELEASED_BRANCH);" \
			"release the merged commit (docs/release-checklist.md, step 6)" >&2; exit 1; }

# The release documents name VERSION, as step 3 of docs/release-checklist.md has them: CHANGELOG.md's dated section,
# with nothing left under [Unreleased], and its compare link; RELEASE_NOTES.md's section, on the same date, with the
# Gradle and Maven coordinates and its Full Changelog link; every jev4k dependency line in the README, the Installation
# page's snippets and the skill; and the plugin's version. gradle.properties must hold VERSION too, since Gradle
# publishes the version there even when make was given another one. A date other than today is only a warning.
_release-docs-check:
	@problems=0; problem() { echo "ERROR: $$*" >&2; problems=1; }; \
	version=$$(sed -n 's/^version=//p' gradle.properties); \
	[ "$$version" = "$(VERSION)" ] \
		|| problem "gradle.properties says version=$$version, which is what Gradle would publish, not $(VERSION)"; \
	date=$$(sed -n 's/^## \[$(VERSION_RE)\] - \([0-9]\{4\}-[0-9]\{2\}-[0-9]\{2\}\)$$/\1/p' CHANGELOG.md); \
	[ -n "$$date" ] || problem "CHANGELOG.md has no '## [$(VERSION)] - YYYY-MM-DD' section"; \
	grep -qE '^\[$(VERSION_RE)\]: https://github\.com/pambrose/jev4k/(compare/[^ ]+\.\.\.|releases/tag/)$(VERSION_RE)$$' \
		CHANGELOG.md || problem "CHANGELOG.md has no '[$(VERSION)]: .../compare/<previous>...$(VERSION)' link"; \
	unreleased=$$(awk '/^## \[Unreleased\]/ { f = 1; next } /^## / { f = 0 } f && NF' CHANGELOG.md); \
	[ -z "$$unreleased" ] || problem "CHANGELOG.md's [Unreleased] section isn't empty; move its entries to [$(VERSION)]"; \
	notes_date=$$(sed -n 's/^## v$(VERSION_RE) — \([0-9]\{4\}-[0-9]\{2\}-[0-9]\{2\}\)$$/\1/p' RELEASE_NOTES.md); \
	if [ -z "$$notes_date" ]; then \
		problem "RELEASE_NOTES.md has no '## v$(VERSION) — YYYY-MM-DD' section"; \
	else \
		[ "$$notes_date" = "$$date" ] || problem "RELEASE_NOTES.md dates $(VERSION) $$notes_date, CHANGELOG.md $$date"; \
		notes=$$(awk -v h='## v$(VERSION) — ' 'index($$0, h) == 1 { f = 1; next } /^## v/ { f = 0 } f' RELEASE_NOTES.md); \
		for name in jev4k jev4k-jvm; do \
			printf '%s\n' "$$notes" | grep -qE "com\.pambrose\.jev4k:$$name:$(VERSION_RE)([^0-9]|$$)" \
				|| problem "RELEASE_NOTES.md's $(VERSION) section doesn't give com.pambrose.jev4k:$$name:$(VERSION)"; \
		done; \
		printf '%s\n' "$$notes" \
			| grep -qE '^\*\*Full Changelog\*\*: <?https://github\.com/pambrose/jev4k/(compare/[^ >]+\.\.\.|commits/)$(VERSION_RE)>?$$' \
			|| problem "RELEASE_NOTES.md's $(VERSION) section has no Full Changelog link to $(VERSION)"; \
	fi; \
	[ -z "$$date" ] || [ "$$date" = "$$(date +%Y-%m-%d)" ] \
		|| echo "WARNING: CHANGELOG.md dates $(VERSION) $$date, not today" >&2; \
	for f in README.md src/jvmTest/kotlin/website/GettingStarted.txt plugins/jev4k/skills/jev4k/SKILL.md; do \
		other=$$(grep -noE 'com\.pambrose\.jev4k:jev4k[a-z0-9-]*:[0-9][0-9.]*[0-9]|<version>[^<]*</version>' "$$f" \
			| grep -vE ':$(VERSION_RE)$$|<version>$(VERSION_RE)</version>$$' | tr '\n' ' '); \
		[ -z "$$other" ] || problem "$$f names a version other than $(VERSION): $$other"; \
	done; \
	grep -qE '"version": "$(VERSION_RE)"' plugins/jev4k/.claude-plugin/plugin.json \
		|| problem "plugins/jev4k/.claude-plugin/plugin.json's version isn't $(VERSION)"; \
	exit $$problems

# VERSION isn't released yet: no tag for it here or on origin, and Maven Central doesn't serve it.
_release-unreleased-check:
	@problems=0; problem() { echo "ERROR: $$*" >&2; problems=1; }; \
	! git rev-parse -q --verify "refs/tags/$(VERSION)" >/dev/null || problem "there's already a local tag $(VERSION)"; \
	if remote=$$(git ls-remote --tags origin "refs/tags/$(VERSION)"); then \
		[ -z "$$remote" ] || problem "origin already has a tag $(VERSION)"; \
	else \
		problem "could not reach origin to look for a tag $(VERSION)"; \
	fi; \
	case "$$($(call CENTRAL_STATUS,$(CENTRAL_JAR)))" in \
	404) ;; \
	200) problem "Maven Central already serves $(VERSION), which can't be replaced; bump gradle.properties" ;; \
	*) problem "could not reach Maven Central to check for $(VERSION)" ;; \
	esac; \
	exit $$problems

# A release must be one master can fast-forward to (release-promote), so a commit that lacks any of origin/master's,
# such as a hotfix not yet merged back into develop, is refused before anything is published.
_check-promotable:
	@git fetch -q origin $(RELEASED_BRANCH) || { echo "ERROR: could not fetch origin/$(RELEASED_BRANCH)" >&2; exit 1; }
	@git merge-base --is-ancestor origin/$(RELEASED_BRANCH) HEAD \
		|| { echo "ERROR: origin/$(RELEASED_BRANCH) has commits HEAD lacks, so it couldn't fast-forward to this release;" \
			"merge it into $(RELEASE_BRANCH) first (docs/release-checklist.md's Hotfixes)" >&2; exit 1; }

_require-macos:
	@[ "$(HOST_OS)" = Darwin ] || { echo "ERROR: this target needs macOS, the only host that links and tests every target" >&2; exit 1; }

_require-docker:
	@$(DOCKER_UP) || { echo "ERROR: this target needs a running Docker daemon" >&2; exit 1; }

_require-zizmor:
	@command -v zizmor >/dev/null || { echo "ERROR: this target needs zizmor (brew install zizmor)" >&2; exit 1; }

_require-gh:
	@command -v gh >/dev/null || { echo "ERROR: this target needs the GitHub CLI (brew install gh)" >&2; exit 1; }

_require-version:
	@[ -n "$(VERSION)" ] || { echo "ERROR: Could not determine project version from gradle.properties" >&2; exit 1; }

_require-jdk:
	@case "$(JDK)" in \
		''|*[!0-9]*) echo "ERROR: JDK must be a major version number, e.g. make test-jdk JDK=17" >&2; exit 1 ;; \
	esac

_require-gradle-version:
	@[ -n "$(GRADLE_VERSION)" ] || { echo "ERROR: Could not determine gradle version from gradle/libs.versions.toml" >&2; exit 1; }
