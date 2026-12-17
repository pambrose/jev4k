# Compatible endpoints — research notes

Date: 2026-12-16. Input to the Compatible Endpoints page (`website/jev4k/docs/client/endpoints.md`); see the design in
`2026-12-16-compatible-endpoints-design.md` and the plan in `../plans/2026-12-16-compatible-endpoints.md`.

Every entry comes from its maker's own README, docs site or source, read on the `checked` date. Quotes are verbatim.
`base_url` is what jev4k's `baseUrl` takes: jev4k appends `/v1/systemone` itself (after trimming a trailing `/`, so a
path prefix such as Celeris's is kept). jev4k always sends `Authorization: Bearer <key>` and refuses to build a client
without a key, so a keyless server gets a placeholder key it ignores.

Decisions: `drop-in` (reachable by `baseUrl`, listed with a switch block), `indirect` (the maker says it serves the
API, but at a path `baseUrl` can't reach), `excluded: <reason>`.

## Ollaya

- name: Ollaya
- slug: ollaya (reuses the existing `ClientConfig.txt:ollaya` section)
- kind: self-hosted
- maker: Mert Cobanov (`ollaya-dev`)
- sources: <https://github.com/ollaya-dev/ollaya>, <https://ollaya.dev/docs/typesafe-compatibility>
- claim: "Ollaya's /v1/* API is wire-identical to TypeSafe's, as defined by the wire schema and error handling of
  typesafe-sdk 0.7.1" (compatibility page); "a self-hosted, Jev-compatible API (TypeSafe's `/v1/systemone` wire
  format)" (README)
- base_url: `http://localhost:11435` — "export TYPESAFE_BASE_URL=`http://localhost:11435`"
- auth: none by default — "Ollaya accepts any key, unless the server sets OLLAYA_API_KEY; then the SDK's key must match
  it."
- key_source: none needed (`OLLAYA_API_KEY` on the server, if set)
- models: "`winnow:e4b` is the recommended model"; "without an NVIDIA GPU start with `laya`"; `laya` is a "Router:
  picks `laya:en` or `laya:multilingual` by language". Full list at <https://ollaya.dev/search>.
- extra: Docker `ghcr.io/ollaya-dev/ollaya` on port 11435; another host (e.g. `http://ollaya:11435`) needs
  `allowInsecureHttp = true`
- differences: "Probabilities: Each author's calibration"; models are open models from several authors; images only
  on vision models (`decider:2b-vision`, `d1:3b-vision`); also serves `/v1/decisions` as an alias
- decision: drop-in
- checked: 2026-12-16

## OpenJev

- name: OpenJev
- slug: openjev
- kind: self-hosted
- maker: razorback16
- sources: <https://github.com/razorback16/openjev>, its `docs/settings.md`
- claim: "It speaks TypeSafe's Jev wire API (`/v1/systemone`), so the Jev SDKs work with it unchanged"
- base_url: `http://127.0.0.1:8080` — "export TYPESAFE_BASE_URL=`https://api.codiv.ai`   # or `http://127.0.0.1:8080` for
  your own server"; "The `gateway` container always runs and holds `127.0.0.1:8080`."
- auth: none unless set — `OPENJEV_API_KEY`: "require `Authorization: Bearer <key>`" (settings.md, default unset)
- key_source: your own `OPENJEV_API_KEY`, if set
- models: `pplx-decider-v1.3` (default, `openjev-latest`), `diffusiongemma-26b`, `d1-2b`, `d1-3b`, `clef-1.0`,
  `clef-flash-1.0`, `jevk5-0.3`, `clm-v0.1`, `laya-1.0`, `verdict-1.4`; "`jev-latest` and `jev-preview` mean
  `openjev-latest`"
- extra: Docker Compose, NVIDIA GPUs (one 24 GB GPU for pplx-decider-v1.3 in int4)
- differences: "Images are inline `data:` URLs, up to 8 a request."; "`score` takes up to 10 levels"; also serves
  OpenAI's `/v1/decisions`
- decision: drop-in
- checked: 2026-12-16

## Codiv

- name: Codiv
- slug: codiv
- kind: hosted
- maker: the OpenJev project ("Codiv is a free, non-commercial, public-benefit instance of OpenJev")
- sources: <https://codiv.ai>, <https://codiv.ai/docs/guides/jev-compatibility>, <https://github.com/razorback16/openjev>
- claim: "Codiv implements the same wire API as TypeSafe's Jev, so code written for Jev runs against OpenJev with a new
  base URL and key."
- base_url: `https://api.codiv.ai` — "export TYPESAFE_BASE_URL=\"`https://api.codiv.ai`\""
- auth: Bearer key — "export TYPESAFE_API_KEY=\"sk-codiv-...\""
- key_source: <https://codiv.ai/signup> ("Get a free API key")
- models: "pplx-decider-v1.3 (the default, also called openjev-latest) and diffusiongemma-26b, with jev-latest and
  jev-preview accepted as aliases for openjev-latest"
- extra: none
- differences: "A pinned Jev version such as jev-1.13.0 answers 400 Unknown model"; "5M tokens a day and 50M a month
  for every account while the experiment runs. No card required."; images as OpenJev's optional `images` field
  (inline `data:` URLs); "Answers come from a different model, so probabilities will differ."
- decision: drop-in
- checked: 2026-12-16

## openjev-sglang

- name: openjev-sglang
- slug: openjev-sglang
- kind: self-hosted
- maker: ekzhang
- sources: <https://github.com/ekzhang/openjev-sglang>
- claim: "A server implementing the TypeSafe/Jev HTTP API with Qwen3.6-35B-A3B on SGLang."
- base_url: deployment-specific (`$OPENJEV_URL`)
- auth: optional Bearer (`OPENJEV_API_KEY`)
- key_source: n/a
- models: `jev-latest` alias for the configured Qwen model
- extra: one B200 per container
- differences: n/a
- decision: excluded: its maker retired it — "This was an early experiment to reproduce Jev after it came out. SGLang
  is now shipping with a native decisions endpoint implemented in the same way - please use the new API instead."
  (SGLang has its own entry.)
- checked: 2026-12-16

## jev-rs

- name: jev-rs
- slug: jev-rs
- kind: self-hosted
- maker: Yijun Yu (`yijunyu`)
- sources: <https://github.com/yijunyu/jev-rs>, its `src/server.rs`
- claim: "Wire-compatible with TypeSafe's Jev `POST /v1/systemone`"; "`jev serve` speaks the same wire format as
  `api.typesafe.ai`"
- base_url: `http://127.0.0.1:8090` — "jev --backend `http://127.0.0.1:8089` serve --bind 127.0.0.1:8090"; "export
  TYPESAFE_BASE_URL=`http://127.0.0.1:8090` TYPESAFE_API_KEY=local"
- auth: none unless set — "`--api-keys` for bearer auth"
- key_source: your own `--api-keys`, if set
- models: `jev-latest`, an alias of the backend's model — `/v1/models` lists `{"id": "jev-latest", ...,
  "alias_of": judge.scorer.model_name()}` (`src/server.rs`)
- extra: needs a scoring backend, e.g. "llama-server -hf Qwen/Qwen3-4B-GGUF --port 8089 -np 2 -c 8192"
- differences: "System One judgments from any LLM, in one prefill"; scores any GGUF model or an OpenAI-compatible host
  rather than a trained decision model
- decision: drop-in
- checked: 2026-12-16

## decision-cascade

- name: decision-cascade
- slug: decision-cascade
- kind: self-hosted
- maker: slavabars
- sources: <https://github.com/slavabars/decision-cascade>, its `api/server/systemone.py`
- claim: "This project speaks the same protocol (`/v1/systemone`)"
- base_url: `http://127.0.0.1:8000`
- auth: none — "The server intentionally has no built-in authentication, CORS or rate limiting."
- key_source: n/a
- models: none named for its own backend; `model` is optional (`model: str | None = None`) and only names the external
  model when proxying (`DECISION_BACKEND_MODEL=clef-flash`)
- extra: n/a
- differences: "The heads are random out of the box; meaningful quality requires your labels (SFT/RLCD) or a published
  weight pack."
- decision: excluded: its docs name no model for its own `/v1/systemone` backend, and it is an engine to train ("The
  heads are random out of the box")
- checked: 2026-12-16

## JevStyle

- name: JevStyle
- slug: jev-style
- kind: self-hosted
- maker: Chaoliang Yan (`lawrence3699`)
- sources: <https://github.com/lawrence3699/jev-style>
- claim: "The server speaks the public `POST /v1/systemone` request shape, so clients written for Jev-compatible
  servers, including the official SDKs, can point at `http://127.0.0.1:8765` with any API key string."
- base_url: `http://127.0.0.1:8765`
- auth: none — "with any API key string"
- key_source: n/a
- models: `jev-style-0.8b-decision-v3` (the default `jev-style serve`) and `jev-style-2b-decision-v4` ("add
  `--release 2b` for the 2B v4")
- extra: `pip install "jev-style[torch]"` (`[mlx]` on Apple silicon), then `jev-style serve`
- differences: "Images (2B v4). ... sent as `assets` the way TypeSafe's API takes them. The PyTorch build reads them;
  the MLX and GGUF builds read text only."; "Noul answers carry no confidence."
- decision: drop-in
- checked: 2026-12-16

## JevStyle API

- name: JevStyle API
- slug: jev-style-api
- kind: hosted
- maker: Chaoliang Yan (jevstyle.com)
- sources: <https://jevstyle.com/api/>, <https://github.com/lawrence3699/jev-style#hosted-api>
- claim: "Free hosted API for RWKV7-Decision-2.9B, the default, and Jev-Style Decision 2B v4: send a state and typed
  questions, get a probability for every option in one request."; "Call POST `https://api.jevstyle.com/v1/systemone`
  with Authorization: Bearer …."
- base_url: `https://api.jevstyle.com` — "Inference: `https://api.jevstyle.com/v1/systemone`"
- auth: Bearer key (`jev_...`)
- key_source: <https://jevstyle.com/api/> — "Create an account (email or Google)"; "Open Console → Create API key (up to
  3 per account; shown once)."
- models: "rwkv7-decision-2.9b, jev-style-2b-decision-v4"; "A request without model, or with any string other than the
  two ids ..., is answered by the default model."
- extra: none
- differences: "Text only."; 2B v4 "has an 8,192-token context and takes up to 8,000 input tokens per request"; "when
  the server is busy it answers `429` with a `Retry-After` header"
- decision: drop-in
- checked: 2026-12-16

## OpenDecision

- name: OpenDecision
- slug: opendecision
- kind: self-hosted
- maker: Deepan Wadhwa
- sources: <https://github.com/deepanwadhwa/OpenDecision>, <https://deepanwadhwa.github.io/OpenDecision/quickstart/>
- claim: "`POST /v1/systemone` accepts the core TypeSafe request shape. A local OpenDecision server can be used as the
  `base_url` for compatible clients."
- base_url: `http://127.0.0.1:8000` — "curl `http://127.0.0.1:8000/v1/systemone`"
- auth: none documented
- key_source: n/a
- models: "The default model is MoritzLaurer/ModernBERT-large-zeroshot-v2.0."; "The optional model field in a
  /v1/systemone request exists for TypeSafe SDK compatibility. The server uses the model selected at startup."
- extra: `opendecision serve` (`--model` or `OPENDECISION_MODEL` picks another)
- differences: "OpenDecision v0.2.0 is a developer preview."; "Model scores are uncalibrated."; text context 512 tokens
  for Choice and Score, 8,192 for Noul
- decision: drop-in
- checked: 2026-12-16

## Von

- name: Von
- slug: von
- kind: self-hosted
- maker: wfzyx
- sources: <https://github.com/wfzyx/von>
- claim: "`von serve` exposes `/v1/systemone`, byte-compatible with the TypeSafe specification."
- base_url: `http://localhost:8000`
- auth: none documented
- key_source: n/a
- models: `von-1.3.0`
- extra: n/a
- differences: n/a
- decision: excluded: archived by its maker — "Archived. Von is no longer maintained and these weights will not be
  updated. For new projects, use LiquidAI/d1-omni-600M" (which Ollaya serves as `d1-omni`)
- checked: 2026-12-16

## sys1

- name: sys1
- slug: sys1
- kind: self-hosted
- maker: Alvaro Bartolome (`alvarobartt`)
- sources: <https://github.com/alvarobartt/sys1> (found from <https://www.dsebastien.net/sys1/>, which isn't cited)
- claim: "Blazing fast structured decisions for System One open-models self-hosted with a TypeSafe AI compatible API";
  "just query your Jev-compatible API at `/v1/systemone` (or `/v1/decide`)"
- base_url: `http://localhost:3000` — "curl `http://localhost:3000/v1/systemone`"
- auth: none documented — the SDK example passes `api_key="-"`
- key_source: n/a
- models: the `--model-id` it was started with: `convaiinnovations/laya`, `convaiinnovations/laya-multilingual`,
  `convaiinnovations/laya-typed-decisions`, `Cloudflare/clef`, `Cloudflare/clef-flash`; the example sends
  `"model": "convaiinnovations/laya"`
- extra: `cargo install sys1 --features cpu` (or `metal`, `cuda`), then `sys1 --model-id convaiinnovations/laya
  --dtype auto`
- differences: "Multimodal decisions from text, images, and video when supported by the model"
- decision: drop-in
- checked: 2026-12-16

## local-jev

- name: local-jev
- slug: local-jev
- kind: self-hosted
- maker: amithgc
- sources: <https://github.com/amithgc/local-jev>
- claim: "Local, offline after the first model download, and wire-compatible with Jev's `/v1/systemone` (checked with
  the unmodified official `typesafe-sdk`)."
- base_url: `http://127.0.0.1:8765` — "export TYPESAFE_BASE_URL=`http://127.0.0.1:8765`"
- auth: none unless set — "Start the server with `LOCAL_JEV_API_KEY=<secret>` in its environment and every `/v1/*`
  request must send `Authorization: Bearer <secret>`"; "the SDK requires a value; local-jev ignores it unless
  LOCAL_JEV_API_KEY is set"
- key_source: your own `LOCAL_JEV_API_KEY`, if set
- models: "`jev-latest`, `jev-preview` and `local-jev-latest` all mean the server's default"; any name from
  `GET /v1/models` or `local-jev models` (e.g. `llm-qwen3.5-4b`)
- extra: `local-jev serve`
- differences: "`404` for an unknown model"; "`422` for an invalid request"
- decision: drop-in
- checked: 2026-12-16

## hunch

- name: hunch
- slug: hunch
- kind: self-hosted
- maker: undrgrnd-labs
- sources: <https://github.com/undrgrnd-labs/hunch>
- claim: none — "a "System One"-style server", with no mention of `/v1/systemone` or TypeSafe's API
- base_url: none documented
- auth: n/a
- key_source: n/a
- models: EmbeddingGemma 2 student, trained from a teacher model
- extra: n/a
- differences: n/a
- decision: excluded: no claim to serve TypeSafe's System One API, and no base URL
- checked: 2026-12-16

## HarnessRouter (System One Harness)

- name: System One Harness
- slug: systemone-harness
- kind: tool
- maker: HarnessRouter
- sources: <https://github.com/HarnessRouter/SystemOneHarness>
- claim: "The harness for System One models."; "The first supported model is Jev by TypeSafe, available through
  OpenRouter or TypeSafe directly."
- base_url: n/a (`s1 serve` serves the Unified Harness Protocol, not `/v1/systemone`)
- auth: n/a
- key_source: n/a
- models: `~typesafe/jev-latest`
- extra: n/a
- differences: n/a
- decision: excluded: an agent harness that calls Jev, not an endpoint serving the API
- checked: 2026-12-16

## OpenThai-SystemOne

- name: OpenThai-SystemOne
- slug: openthai
- kind: self-hosted
- maker: iApp Technology (`iapp-technology`)
- sources: <https://github.com/iapp-technology/openthai-systemone>
- claim: "mirrors TypeSafe AI's `POST /v1/systemone` (Jev), so SDK code written for TypeSafe can point at this model";
  "HTTP server with the same JSON contract as TypeSafe's `POST /v1/systemone`"
- base_url: `http://127.0.0.1:8000` — "OPENTHAI_SYSTEMONE_MODEL=iapp/OpenThai-SystemOne uvicorn
  openthai_systemone.server:app --port 8000" (uvicorn binds 127.0.0.1 by default)
- auth: none documented
- key_source: n/a
- models: `iapp/OpenThai-SystemOne`
- extra: `pip install openthai-systemone`
- differences: "Open-source Thai + English System One decision model: a Qwen3.5-0.8B text tower"
- decision: drop-in
- checked: 2026-12-16

## Celeris

- name: Celeris
- slug: celeris
- kind: hosted
- maker: Celeris
- sources: <https://celeris.ai/decisions>, <https://docs.celeris.ai/api-reference#systemone>
- claim: "celeris-1.1-decision is served at POST /v1/systemone and accepts the System One request and response schema.
  An existing System One client runs against it by changing the base URL, API key and model name."
- base_url: `https://inference.celeris.ai/celeris-1-decision` — "export
  TYPESAFE_BASE_URL=`https://inference.celeris.ai/celeris-1-decision`"
- auth: Bearer key — "export TYPESAFE_API_KEY=$CELERIS_API_KEY"
- key_source: <https://console.celeris.ai/>
- models: "export TYPESAFE_DEFAULT_MODEL=celeris-1.1-decision"
- extra: none
- differences: "Input pricing $0.004 per million tokens"; "Output pricing Free"; "Context length 128k tokens per
  request"; "Image input x_celeris.images, named base64 data URLs"; "Explanations Optional through x_celeris.explain";
  "Question types noul · choice · score"
- decision: drop-in
- checked: 2026-12-16

## LiteLLM

- name: LiteLLM
- slug: litellm
- kind: gateway
- maker: BerriAI (LiteLLM)
- sources: <https://docs.litellm.ai/docs/decisions>
- claim: "POST /v1/systemone ... System One: state plus a map of noul, choice, score and box questions ... You already
  have TypeSafe Jev request bodies"; "LiteLLM translates between the two formats, so the route you call does not limit
  which provider you can use."
- base_url: `http://localhost:4000` — "# RUNNING on `http://0.0.0.0:4000`"; "curl -X POST
  '`http://0.0.0.0:4000/v1/systemone`'"
- auth: Bearer proxy key — "Authorization: Bearer $LITELLM_API_KEY"; "Virtual keys, budgets, rate limits Yes Normal
  proxy key auth"
- key_source: the proxy's master key or a virtual key it issues
- models: the `model_name` of a `config.yaml` entry, e.g. "- model_name: jev ... model: typesafe/jev-latest"
- extra: "Decision routes are available Since v1.104.2"; providers include TypeSafe Jev, OpenRouter, Perplexity,
  Fireworks AI, Cloudflare Clef, Databricks, Microsoft Foundry, Nace, Gemini, Laya, Bespoke Nimble, Strands Decider,
  vLLM
- differences: box questions only on "TypeSafe jev-1.14.0 and jev-preview with the images header, or a deployment with
  supports_box_questions: true"; "Cloudflare model names without an @cf/ prefix are expanded ... and the {"result":
  ...} envelope Cloudflare returns is unwrapped"
- decision: drop-in
- checked: 2026-12-16

## decision-server

- name: decision-server
- slug: decision-server
- kind: gateway
- maker: Prasham Trivedi (`PrashamTrivedi`)
- sources: <https://github.com/PrashamTrivedi/decision-server>
- claim: "A Cloudflare Worker that answers Jev-format decision calls (`{model, state, questions}`) on free Workers AI
  Clef models first (`clef-flash`, `clef-2`, `clef-omni`) and falls back to Jev"; "POST /v1/systemone   Jev-compatible;
  adds servedBy, routeReason, neurons, ms"
- base_url: none given — only "curl -s -X POST \"$DECISIONS_URL/v1/systemone\"" and the maker's own owner-only host
  ("bunx cf deploy --secrets-file .dev.vars   # serves decisions.prashamhtrivedi.app")
- auth: Bearer — "Decision key (machines): `Authorization: Bearer $DECISIONS_TOKEN` works on every route."
- key_source: the `DECISIONS_TOKEN` you set at deploy time ("e.g. openssl rand -hex 32")
- models: `"model":"auto"`; "Forced `model` (`flash`/`clef`/`omni`/`jev`) wins."
- extra: deployed with Cloudflare's `cf` CLI, behind Cloudflare Access; needs a `TYPESAFE_API_KEY` for its Jev fallback
- differences: "Any Clef error, timeout, or incomplete answer falls back to Jev within the request deadline";
  "Embedded media goes only to `clef-omni`."
- decision: excluded: its docs give no base URL (you deploy the Worker to your own Cloudflare host, set up for one
  owner behind Cloudflare Access); named instead in the Cloudflare Clef section as a Worker that serves Clef on
  `/v1/systemone`
- checked: 2026-12-16

## OpenRouter

- name: OpenRouter
- slug: openrouter
- kind: hosted
- maker: OpenRouter
- sources: <https://openrouter.ai/docs/guides/community/typesafe-sdk.md>, <https://openrouter.ai/docs/guides/community/jev.md>,
  <https://openrouter.ai/typesafe>
- claim: "You can point an existing TypeSafe client at OpenRouter by changing its base URL."; "The System One API
  implements TypeSafe's request and response shapes."
- base_url: `https://openrouter.ai/api` — "The SDK appends `/v1/systemone` to the base URL, so requests are sent to
  `https://openrouter.ai/api/v1/systemone`."
- auth: Bearer — "Use your OpenRouter API key as the `Authorization: Bearer <token>` header."
- key_source: <https://openrouter.ai/settings/keys>
- models: `typesafe/jev-1.16`, `typesafe/jev-1.14`, `typesafe/jev-1.13`, `~typesafe/jev-latest`; "`jev-latest` is
  routed as `~typesafe/jev-latest`, OpenRouter's alias for the newest Jev release."
- extra: none
- differences: serves TypeSafe's own Jev; `GET /v1/models` "returns OpenRouter's response shape rather than
  TypeSafe's, so the SDK rejects it" (so jev4k's `models()` fails there); "OpenRouter additionally returns `id`,
  `provider`, and `usage.cost`"; "Box needs `typesafe/jev-1.14` (or `~typesafe/jev-latest`)"; its System One page
  says nothing about images; Jev 1.16 "$0.021/M input tokens"; "Not currently available through EU in-region routing."
- decision: drop-in
- checked: 2026-12-16

## Perplexity

- name: Perplexity
- slug: perplexity
- kind: hosted
- maker: Perplexity
- sources: <https://docs.perplexity.ai/docs/decisions/decisions.md>, <https://docs.perplexity.ai/llms-full.txt>
- claim: none — "systemone", "System One", "TypeSafe" and "Jev" appear nowhere in its docs or OpenAPI spec
- base_url: none — "Use `POST https://api.perplexity.ai/v1/decisions`"
- auth: Bearer
- key_source: <https://console.perplexity.ai>
- models: `pplx-decider-v1.3`, `pplx-decider-flash-v1.3`, `pplx-decider-latest`, …
- extra: n/a
- differences: question types `noul`, `choice`, `score`, `locate`; images inline in `state`
- decision: excluded: no System One endpoint; its own Decisions API is at `/v1/decisions` (LiteLLM's
  `perplexity/` provider and the self-hosted servers above serve its open weights on `/v1/systemone`)
- checked: 2026-12-16

## Fireworks AI

- name: Fireworks AI
- slug: fireworks
- kind: hosted
- maker: Fireworks AI
- sources: <https://docs.fireworks.ai/api-reference/post-systemone.md>, <https://docs.fireworks.ai/serverless/pricing.md>
- claim: "Send a state and a set of typed questions to POST /inference/v1/systemone and get a calibrated probability
  distribution for every question in one pass." (System One decisions API; TypeSafe isn't named)
- base_url: `https://api.fireworks.ai/inference` — "POST `https://api.fireworks.ai/inference/v1/systemone`"
- auth: Bearer — "Authenticate with your normal Fireworks API key."
- key_source: <https://app.fireworks.ai/settings/users/api-keys>
- models: "The public Serverless model is `accounts/fireworks/models/rune`, which serves this API and the Decisions API
  only"; or your own `accounts/<your-account>/models/<your-model>`
- extra: none
- differences: "Text only. Requests with `images` return a `400`."; noul, choice and score only (no box); "Other models
  that don't support this API also return a `400`."; 256 questions, 2 to 10 score levels, 8 MiB body; $0.042 per 1M
  input tokens, output free; "Rune runs on US capacity."; `GET /inference/v1/models` isn't documented for this API
- decision: drop-in
- checked: 2026-12-16

## Nace Drex

- name: Nace Drex
- slug: nace
- kind: hosted
- maker: Nace
- sources: <https://console.nace.ai/docs/drex/guides/migrate-from-typesafe.md>,
  <https://console.nace.ai/docs/drex/api-reference/systemone.md>, <https://drex.nace.ai/llms.txt>
- claim: "Drex is wire-compatible with TypeSafe's Jev. The `@typesafe-ai/sdk` package works against
  `https://console.nace.ai` without a fork."
- base_url: `https://console.nace.ai` — "`POST https://console.nace.ai/v1/systemone` (model `drex-latest`, today
  `drex-max-v2`)"
- auth: Bearer — "sent as `Authorization: Bearer nace_sk_...`"
- key_source: <https://console.nace.ai/login> (dashboard → API Keys → Create key)
- models: `drex-max-v2`, `drex-max-v1.2`, `drex-latest`; "Without it, the SDK sends `jev-latest`, and Drex returns
  `422`."
- extra: header `X-Nace-Legend: object` — "Without it, `legend` is an array, except for a request with an
  `X-TypeSafe-SDK` header ... or a `User-Agent` that starts with `typesafe-sdk/` ..."; "Any other client keeps the
  array and can send `X-Nace-Legend: object`." jev4k reads `legend` as an object (`ResponseMapper`), so it needs the
  header: builder snippet.
- differences: "Drex doesn't support `box` questions"; images by multipart on Drex Max, "At most 8", whole body at most
  4194304 bytes; "Drex waits up to 90 s for the model on a heavy request" (jev4k's default timeout is 10 s); 402
  `insufficient_credit`; $0.04 per 1M input tokens, "Signup balance | $5.00"
- decision: drop-in (builder snippet)
- checked: 2026-12-16

## Google Gemini Decision

- name: Gemini Decision
- slug: gemini
- kind: hosted
- maker: Google
- sources: <https://aistudio.google.com/docs/decisions-api.md>, <https://aistudio.google.com/api-reference/decisions.md>
- claim: none — no page mentions System One, TypeSafe, Jev or `/v1/systemone`
- base_url: none — "curl -X POST "`https://generativelanguage.googleapis.com/v1beta/decisions`""
- auth: `x-goog-api-key` header
- key_source: <https://aistudio.google.com/apikey>
- models: `gemini-decision-2`, `gemini-decision-1`
- extra: n/a
- differences: request field `input` rather than `state`; usage shaped differently
- decision: excluded: no System One endpoint; Google's own Decisions format at `/v1beta/decisions`
- checked: 2026-12-16

## Databricks

- name: Databricks
- slug: databricks
- kind: hosted
- maker: Databricks
- sources: <https://docs.databricks.com/aws/en/machine-learning/model-serving/query-systemone-models>,
  <https://docs.databricks.com/aws/en/dev-tools/auth/pat>,
  <https://docs.databricks.com/aws/en/machine-learning/foundation-model-apis/supported-models>
- claim: "TypeSafe's System One API is a request and response format for evaluating application state against typed
  questions and returning structured answers. On Databricks, you send System One requests through Unity Gateway to a
  Unity Catalog model service."
- base_url: `https://<workspace-host>/ai-gateway/typesafe` — "`https://<workspace_host>/ai-gateway/typesafe/v1/systemone`"
- auth: personal access token. The System One page's example uses Basic (`-u token:$DATABRICKS_TOKEN`); the PAT page
  says to "Provide the new token from the response in the Authorization header of subsequent calls to Databricks REST
  APIs" with `-H "Authorization: Bearer <your-new-pat>"`.
- key_source: <https://docs.databricks.com/aws/en/dev-tools/auth/pat> (Settings → Developer → Access tokens)
- models: "Use the fully qualified Unity Catalog model service name, `system.ai.openjev-qwen35-4b`, in the request's
  model field."; also `system.ai.typesafeai-jev-1-14-0` (TypeSafe's Jev 1.14.0, "Provider-hosted by TypeSafe AI, Inc."
  behind the "TypeSafe AI Models" preview)
- extra: none
- differences: noul, choice and score only; "Define 1 to 255 options."; "Define 1 to 10 levels."; OpenJev reads text
  only; "Pay-per-token"; listed in 14 AWS regions; `GET /v1/models` not documented for this route; `ai_decide` is a
  different API at `/api/2.0/ai-functions/ai-decide`
- decision: drop-in
- checked: 2026-12-16

## Microsoft Foundry

- name: Microsoft Foundry
- slug: microsoft-foundry
- kind: hosted
- maker: Microsoft
- sources: <https://learn.microsoft.com/en-us/azure/foundry/foundry-models/how-to/use-foundry-models-microsoft-decision>,
  <https://learn.microsoft.com/en-us/azure/foundry/observability/how-to/decision-model-judge>
- claim: "The request pattern is similar to a system-one API"; "The quickstart calls the model with the Jev Python SDK
  (typesafe-sdk)" with `base_url=f"{endpoint}/providers/microsoft"`
- base_url: `https://<resource-name>.services.ai.azure.com/providers/microsoft` —
  "`<your-foundry-resource-endpoint>/providers/microsoft/v1/systemone`"; "Use the resource endpoint, such as
  `https://<resource-name>.services.ai.azure.com`, not the project endpoint."
- auth: Bearer with a Microsoft Entra token — `-H "Authorization: Bearer $AZURE_ENTRA_TOKEN"`; "Access tokens expire
  after about an hour"; "To use an API key instead, replace the Authorization header with: ... -H "api-key:
  $AZURE_API_KEY"" (jev4k always sends `Authorization: Bearer`, so the Entra token is the route)
- key_source: `az account get-access-token --resource https://cognitiveservices.azure.com`; the deployment's endpoint
  and name from the Foundry portal (<https://ai.azure.com>)
- models: "The request's model value is your deployment name, not the underlying model name." (deployments of
  Microsoft-Decision-1.1)
- extra: an Entra token lasts about an hour, so a long-running app builds a new client with a fresh token
- differences: noul, choice and score; images as a JSON `assets` map with base64 data; "inputs of up to 32K tokens";
  "Microsoft-Decision-1.1 is generally available in Microsoft Foundry"; "you pay for input tokens only"
- decision: drop-in
- checked: 2026-12-16

## Cloudflare Clef

- name: Cloudflare Clef
- slug: cloudflare-clef
- kind: hosted
- maker: Cloudflare
- sources: <https://developers.cloudflare.com/workers-ai/models/clef-2/>,
  <https://developers.cloudflare.com/changelog/product/workers-ai/>,
  <https://developers.cloudflare.com/workers-ai/get-started/rest-api/>
- claim: "Clef follows the System One API, so you can switch an existing Jev integration to Clef by changing the
  endpoint and model."
- base_url: none reachable — "curl `https://api.cloudflare.com/client/v4/accounts/$CLOUDFLARE_ACCOUNT_ID/ai/run/@cf/cloudflare/clef-2`";
  REST responses are wrapped in `{"result": {...}, "success": true, ...}`; no `/v1/systemone` route is documented
- auth: Bearer (`$CLOUDFLARE_AUTH_TOKEN`)
- key_source: <https://dash.cloudflare.com/?to=/:account/ai/workers-ai>
- models: `@cf/cloudflare/clef-2`, `@cf/cloudflare/clef`, `@cf/cloudflare/clef-flash`, `@cf/cloudflare/clef-omni`
- extra: n/a
- differences: images as a JSON `images[]` array; Clef-omni adds audio and video; no output-token charge
- routes: open weights — "The open weights are available on Hugging Face under an Apache 2.0 license"
  (`Cloudflare/clef-2`, `Cloudflare/clef`, `Cloudflare/clef-flash`, `Cloudflare/clef-omni`); "Clef support is coming
  to SGLang in version 0.5.22"; listed entries that serve Clef on `/v1/systemone`: Ollaya (`clef`), OpenJev
  (`clef-1.0`, `clef-flash-1.0`), sys1 (`Cloudflare/clef`, `Cloudflare/clef-flash`), LiteLLM (`cloudflare/clef*`,
  unwrapping the envelope), decision-server (a Worker serving Clef on `/v1/systemone`)
- decision: indirect
- checked: 2026-12-16

## Ollama

- name: Ollama
- slug: ollama
- kind: self-hosted
- maker: Ollama
- sources: <https://docs.ollama.com/capabilities/decision>, <https://github.com/ollama/ollama/blob/main/docs/faq.mdx>,
  <https://ollama.com/search?c=decision>
- claim: "Answer choice, yes/no, and scoring questions with a System One model, locally or in Ollama's cloud. Requires
  Ollama v0.35.0 or later, or v0.40.5 or later for cloud models." (TypeSafe isn't named)
- base_url: `http://localhost:11434` — "curl `http://localhost:11434/v1/systemone`"; "Ollama binds 127.0.0.1 port 11434 by
  default."
- auth: none — "The local API at `http://localhost:11434` does not require authentication."
- key_source: n/a
- models: a pulled decision model — "Model trained for System One, such as nimble, or clef:cloud for Ollama's cloud.";
  the library lists nimble, clef, clef-flash, laya, kev, d1, d3, pplx-decider and others; `jev-latest` isn't
  documented (an unknown model answers 404)
- extra: `ollama pull nimble`
- differences: choice, noul and score, no box; "Send base64-encoded PNG, JPEG, or WebP files in `images`" (a JSON
  field); "Local requests' text and schema, excluding images, must fit within 64 KiB"
- decision: drop-in
- checked: 2026-12-16

## Ollama Cloud

- name: Ollama Cloud
- slug: ollama-cloud
- kind: hosted
- maker: Ollama
- sources: <https://docs.ollama.com/capabilities/decision#use-a-cloud-model>, <https://ollama.com/pricing>
- claim: as Ollama's ("locally or in Ollama's cloud"); "Or call ollama.com directly with an API key"
- base_url: `https://ollama.com` — "curl `https://ollama.com/v1/systemone`"
- auth: Bearer — "-H "Authorization: Bearer $OLLAMA_API_KEY""
- key_source: <https://ollama.com/settings/keys>
- models: `clef` — "Clef also runs in Ollama's cloud with a paid plan or purchased usage credits"
- extra: none
- differences: "Cloud requests accept up to 64 questions ... and up to 4 images of at most 4 MiB and 16 megapixels
  each, 8 MiB in total."; "Usage is billed per input token at the listed price."
- decision: drop-in
- checked: 2026-12-16

## SGLang

- name: SGLang
- slug: sglang
- kind: self-hosted
- maker: the SGLang project (`sgl-project`)
- sources: <https://docs.sglang.io/docs/supported-models/decision_models>,
  <https://github.com/sgl-project/sglang/releases/tag/v0.5.21>
- claim: "Clients written for that API, including the official TypeSafe SDKs, get decisions by pointing their base URL
  at the server, with the exceptions listed below."
- base_url: `http://127.0.0.1:30000` — "`http://127.0.0.1:30000/v1/systemone`"
- auth: none unless the server is started with `--api-key`; without one, SGLang says, it "accepts any key, so a
  placeholder works."
- key_source: your own `--api-key`, if set
- models: "Any model name is accepted, including the SDK default jev-latest... The response model is always the served
  model."
- extra: `python -m sglang.launch_server --model-path <model> --host 127.0.0.1 --port 30000`; v0.5.21 or later ("Add
  a System One compatible /v1/systemone route")
- differences: "The SDKs' models.list() and response request_id are not supported, because GET /v1/models keeps its
  OpenAI format and no request id header is sent."; "The SDKs time out after 10 seconds and retry, so raise their
  timeout"; "images is accepted as an SGLang extension" (URLs); "A choice takes 1 to 255 options and a score 1 to 10
  levels"
- decision: drop-in
- checked: 2026-12-16

## vLLM

- name: vLLM
- slug: vllm
- kind: self-hosted
- maker: the vLLM project
- sources: <https://docs.vllm.ai/en/latest/models/structured_decisions_models/>,
  <https://github.com/vllm-project/vllm/blob/main/docs/usage/security.md>,
  <https://github.com/vllm-project/vllm/releases/tag/v0.32.0>
- claim: "TypeSafe System One Endpoint": "The `/v1/systemone` endpoint answers a set of typed questions about a state
  and returns a probability for every allowed answer."
- base_url: `http://localhost:8000` — "curl -s `http://localhost:8000/v1/systemone`"
- auth: none unless `--api-key` / `VLLM_API_KEY` — "When `--api-key` is configured, the following endpoints require
  Bearer token authentication: ... `/v1/systemone`"
- key_source: your own `--api-key`, if set
- models: the served model name, e.g. `"model": "Qwen/Qwen3-0.6B"`; `--served-model-name` can add aliases
- extra: `vllm serve Qwen/Qwen3-0.6B`; v0.32.0 or later
- differences: choice, noul and score, no box; 64 questions, 26 options by default, 10 levels; "Unknown top-level
  fields ... are rejected with a 400."; "`confidence` is the chosen option's probability over the whole vocabulary";
  images as URL or data-URL fields
- decision: drop-in
- checked: 2026-12-16

## Laya

- name: Laya
- slug: laya
- kind: self-hosted
- maker: Nandakishor M / Convai Innovations (`NandhaKishorM`)
- sources: <https://github.com/NandhaKishorM/laya>, <https://github.com/NandhaKishorM/laya/blob/main/docs/http-api.md>
- claim: "`laya-serve` exposes Laya over the TypeSafe Jev `/v1/systemone` wire protocol. A client written against Jev
  -- `hs-jev`, `typesafe-sdk`, or your own -- can point its base URL at this server and keep working"
- base_url: `http://localhost:8000` — "laya-serve            # `http://0.0.0.0:8000`"
- auth: none unless set — "`LAYA_API_KEY` | if set, require `Authorization: Bearer <key>` on every route"
- key_source: your own `LAYA_API_KEY`, if set
- models: `english`, `multilingual`, `typed-decisions`; "any other value that is not a path or a Hub repo id --
  including a Jev id like `jev-1` -- means "let the router choose""
- extra: `pip install "laya[serve]"`, then `laya-serve`
- differences: "this endpoint takes text states only"; "at most 100 choice options per question"; "Every level needs a
  description."; confidence is "1 minus normalised entropy"; no `GET /v1/models`
- decision: drop-in
- checked: 2026-12-16

## Laya (hosted)

- name: hosted Laya endpoint
- slug: laya-hosted
- kind: hosted
- maker: Convai Innovations
- sources: <https://github.com/NandhaKishorM/laya>, <https://nandhakishorm.github.io/laya/>,
  <https://huggingface.co/convaiinnovations/laya>
- claim: none — the maker's README, docs site and model card document only self-hosting; its Hugging Face demo Space
  is a Gradio UI without `/v1/systemone`
- base_url: none
- decision: excluded: its maker documents no hosted endpoint (the `ruban-24/switchboard` issue that mentions one isn't
  the maker's)
- checked: 2026-12-16

## Bespoke Nimble API

- name: Bespoke Nimble API
- slug: bespoke-nimble
- kind: hosted
- maker: Bespoke Labs
- sources: <https://docs.bespokelabs.ai/nimble/typesafe-sdk.md>, <https://docs.bespokelabs.ai/api-reference/systemone.md>,
  <https://github.com/bespokelabsai/nimble>
- claim: "Nimble accepts the System One request format, so you can call Nimble with TypeSafe's Python SDK"
- base_url: `https://api.bespokelabs.ai` — "export TYPESAFE_BASE_URL="`https://api.bespokelabs.ai`""
- auth: Bearer — "export TYPESAFE_API_KEY="$BESPOKE_API_KEY""
- key_source: <https://console.bespokelabs.ai> (the docs' Nimble quickstart: "Get an API key")
- models: "export TYPESAFE_DEFAULT_MODEL="nimble-latest""; `nimble-v4.1-max`, `nimble-v4-max`; "nimble-latest
  currently points to nimble-v4.1-max, and it will move to newer models as they are released."
- extra: none
- differences: noul, choice and score; the maker's own serving notes say "there are no image inputs" and "Unlike the
  TypeSafe service, question IDs can therefore affect predictions."; the weights also run locally through Ollama
  (`ollama pull nimble`)
- decision: drop-in
- checked: 2026-12-16

## Strands Decider

- name: Strands Decider
- slug: strands-decider
- kind: self-hosted
- maker: Strands Agents (`strands-labs`)
- sources: <https://github.com/strands-labs/strands-decider>,
  <https://github.com/strands-labs/strands-decider/blob/main/docs/deployment/local.md>,
  <https://github.com/strands-labs/strands-decider/blob/main/designs/inference.md>
- claim: "The path and the request and response shapes follow the public Jev API documentation." (`server.py`);
  "Compatibility with the Jev API itself is not verified."
- base_url: `http://localhost:8000` — "That's it — `POST /v1/systemone` is up on `http://localhost:8000`."
- auth: none — "The server binds to `127.0.0.1` by default and has no authentication."
- key_source: n/a
- models: the checkpoint passed to `serve`, e.g. `StrandsAgents/strands-decider-E2B-gemma4-v2-2611` (the server
  answers with the one loaded checkpoint)
- extra: `pip install strands-decider`, then `strands-decider serve StrandsAgents/strands-decider-E2B-gemma4-v2-2611
  --port 8000`
- differences: noul, choice and score; no `GET /v1/models`; images as base64 in an `images` field; "Its behaviour
  under concurrent requests is not verified. Use it for local experiments only"
- decision: drop-in
- checked: 2026-12-16
