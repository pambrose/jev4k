# Compatible Endpoints page — design

Date: 2026-12-16. Status: approved 2026-12-16, with the README mention added.

## Intent

jev4k talks to TypeSafe's Jev by default, but a growing set of servers, hosted APIs and gateways say they serve the
same System One API. A reader who wants to use one of them (to run locally, to try another model, to pay less, or to
keep data somewhere else) should find it on jev4k.com, with the exact steps to point jev4k at it.

## Goals

- A new page, **Compatible Endpoints**, listing the endpoints whose makers say they're compatible with TypeSafe's
  System One API (`POST /v1/systemone`), with how to switch jev4k to each.
- For each endpoint: what it is, who runs it, and how to switch: `TYPESAFE_BASE_URL`, the API key, the model name, and
  anything else jev4k needs (`allowInsecureHttp` for a plain-`http://` server off this machine, an extra header).
- What each provider says differs from Jev, where it says so: models, question types (Box), images, limits, price.

## Non-goals

- **Validating compatibility.** jev4k takes each provider at its word. The page says so once, near the top: entries
  are listed because their makers say they serve the API, jev4k hasn't tested them, and answers and probabilities
  come from a different model, so thresholds tuned on Jev need checking again.
- Ranking or recommending providers, benchmarks, or quality comparisons.
- Library changes. Letting jev4k reach an endpoint at a different path (Cloudflare's `/ai/run/...`) or unwrap a
  response envelope would be a separate feature.

## Anti-goals

- An SEO-style "best alternatives" list. Every entry cites its provider's own docs or repository, never an aggregator.
- Claims the page can't support, such as "works with jev4k".

## Approaches considered

1. **From each provider's docs, dated.** Each entry cites its source. Quick; relies on the providers. **Chosen**: the
   user's call is that compatibility is the provider's claim to make, not jev4k's job to check.
2. Run jev4k against each reachable endpoint and mark which were checked. More credible, more work, and hosted ones
   need accounts.
3. Option 2 plus an opt-in live test that re-checks configured endpoints at each release. Most durable, most code, and
   it spends tokens.

## Decided

- Title "Compatible Endpoints" (the user's choice), docs-only (approach 1).
- Alternative endpoints are mentioned with the details for switching to each (the user's choice).
- The README mentions the page (the user's addition at approval): a short paragraph in its Configuration area,
  next to the Ollaya section, linking to `https://jev4k.com/client/endpoints/`.

## My calls (for the user to check)

- **Placement.** `website/jev4k/docs/client/endpoints.md`, in the Client section of the nav after Configuration.
- **Ollaya moves there.** The Configuration page's "Running with Ollaya" section becomes the page's Ollaya entry, and
  Configuration keeps one line pointing to the new page. The Installation page's link to `#running-with-ollaya` is
  updated. The README keeps its Ollaya section and gains a link to the page. TypeSafe's own regional endpoints stay on
  the Configuration page, which the new page links to.
- **What's listed.** Endpoints that serve requests: hosted APIs, self-hosted servers and gateways whose own docs or
  README say they serve TypeSafe's System One API. Left out: client libraries, benchmarks, MCP tools, workflow nodes,
  aggregator articles, and repositories without setup instructions.
- **Endpoints jev4k can't reach by `baseUrl` alone.** Cloudflare's Clef models say they're System One compatible but
  are served at `/client/v4/accounts/{id}/ai/run/@cf/cloudflare/clef-2`, and jev4k always posts to
  `{baseUrl}/v1/systemone`. They get their own short section that says so and lists the routes their makers document
  (Clef's open weights through Ollaya, a gateway such as LiteLLM, or a Worker that serves `/v1/systemone`). That
  states a fact about jev4k's URL; it doesn't judge their compatibility.
- **Page shape.** An intro with the "as of" date and the not-tested note; a summary table (endpoint, kind, models,
  base URL, source); then one section per endpoint, in the table's order: hosted APIs, self-hosted servers, gateways,
  then the not-directly-reachable ones.
- **How to switch, as snippets.** One compiled Kotlin builder example at the top showing the three settings
  (`ClientExamples.kt`, new section), then an environment-variable block per endpoint in `ClientConfig.txt` (one
  section each), as the Ollaya entry does today. No example is written inline in the page (AGENTS.md).
- **Upkeep.** The page carries an "as of" month, since the site deploys only on a release. `llms.txt` gets a line for
  the page (AGENTS.md), and the Configuration line mentions it.
- **Research.** Each entry is written from the provider's current docs or README, fetched at writing time, and its
  base URL, auth, model names and caveats are quoted from there. An entry whose docs don't give a base URL or model
  name isn't listed.

## Left to the builder

- The final list, from the research (current candidates: Ollaya, OpenJev, openjev-sglang, jev-rs, decision-cascade,
  JevStyle, OpenDecision, sys1, Celeris, a hosted Laya endpoint, LiteLLM, and Cloudflare's Clef models).
- Wording, table columns' exact contents, and section order within each group.

## Done when

- The page builds with `zensical build --clean --strict` ("No issues found"), and `make tests` passes (the snippets
  compile, `LlmsTxtTest` and `AgentSkillTest` pass).
- Every entry links to its source and gives a complete switch: base URL, key, model, and any extra setting.
