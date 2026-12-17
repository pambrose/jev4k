---
icon: lucide/plug
---

# Compatibility

jev4k talks to TypeSafe's Jev by default, but other servers, hosted APIs and gateways say they serve the same System
One API (`POST /v1/systemone`). Pointing jev4k at one takes three settings, the base URL, the API key and the model,
and a few need more, as their sections say. This page lists them as their makers describe them in December 2026;
models, prices and limits change, so check the linked source before relying on a detail.

!!! note "Listed on their makers' word"

    Each endpoint is here because its maker says it serves TypeSafe's System One API. jev4k hasn't tested any of them.
    Their answers and probabilities come from other models than Jev, so a threshold tuned on Jev needs checking again
    before it decides anything. Each section links the maker's page it was written from.

## Switching

```kotlin
--8<-- "ClientExamples.kt:compatible-endpoint"
```

The same three settings can come from `TYPESAFE_BASE_URL`, `TYPESAFE_API_KEY` and `TYPESAFE_DEFAULT_MODEL`, and each
section below gives them for its endpoint:

- **Base URL.** The part before `/v1/systemone`. jev4k appends `v1/systemone` (and `v1/models` for `models()`) itself,
  so a base URL that already ends in `/v1/systemone` sends every request to `…/v1/systemone/v1/systemone`. A path
  prefix, such as Celeris's `/celeris-1-decision`, is kept.
- **API key.** The key the endpoint issues, sent as `Authorization: Bearer <key>`. jev4k won't build a client without
  a key, so for a server that takes none, set a placeholder, such as `none`, which such a server ignores.
  An endpoint that wants another `Authorization` gets it from a `headers["Authorization"]` entry, on the client or
  [per call](../client/calls.md#per-call-options), which replaces the built-in one.
- **Model.** jev4k sends `jev-latest` unless it's told otherwise, and many other endpoints don't serve that name, so set
  the model each section names.

The blocks are shell `export` lines, so the app started from that shell sees all three.

Plain `http://` is accepted only for this machine (`localhost`, `127.x.x.x`, `::1`). A self-hosted server on another
host, such as `http://decisions:8000` in Docker, also needs `allowInsecureHttp = true` in the builder, which no
environment variable sets. Everything else, from timeouts and retries to extra headers, works as
[Configuration](../client/configuration.md) describes, and TypeSafe's own US-only endpoint is under
[Regional endpoints](../client/configuration.md#regional-endpoints).

Box questions and images are experimental in jev4k and follow TypeSafe's API, which takes images as a multipart upload.
Where a maker says its endpoint differs (no Box questions, images in another form, no `GET /v1/models`), its section
says so. `models()` reads TypeSafe's list, `{"models": [...]}`. A server that answers `GET /v1/models` in OpenAI's
form, `{"data": [...]}`, makes it throw `JevResponseValidationException`, though `evaluate` doesn't depend on it.

## Endpoints at a glance

Hosted APIs first, then servers you run yourself, then gateways, each group in alphabetical order.

| Endpoint                                  | Kind        | Models                                                   | Base URL                                                            | Source                                                                                                                             |
|-------------------------------------------|-------------|----------------------------------------------------------|---------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------|
| [Bespoke Nimble API](#bespoke-nimble-api) | hosted      | `nimble-latest`, `nimble-v4.1-max`                       | `https://api.bespokelabs.ai`                                        | [docs.bespokelabs.ai](https://docs.bespokelabs.ai/nimble/typesafe-sdk)                                                             |
| [Celeris](#celeris)                       | hosted      | `celeris-1.1-decision`                                   | `https://inference.celeris.ai/celeris-1-decision`                   | [celeris.ai](https://celeris.ai/decisions)                                                                                         |
| [Codiv](#codiv)                           | hosted      | `pplx-decider-v1.3`, `diffusiongemma-26b`                | `https://api.codiv.ai`                                              | [codiv.ai](https://codiv.ai/docs/guides/jev-compatibility)                                                                         |
| [Databricks](#databricks)                 | hosted      | `system.ai.openjev-qwen35-4b`                            | `https://<workspace-host>/ai-gateway/typesafe`                      | [docs.databricks.com](https://docs.databricks.com/aws/en/machine-learning/model-serving/query-systemone-models)                    |
| [Fireworks AI](#fireworks-ai)             | hosted      | `accounts/fireworks/models/rune`                         | `https://api.fireworks.ai/inference`                                | [docs.fireworks.ai](https://docs.fireworks.ai/api-reference/post-systemone)                                                        |
| [JevStyle API](#jevstyle-api)             | hosted      | `rwkv7-decision-2.9b`, `jev-style-2b-decision-v4`        | `https://api.jevstyle.com`                                          | [jevstyle.com](https://jevstyle.com/api/)                                                                                          |
| [Microsoft Foundry](#microsoft-foundry)   | hosted      | your deployment of Microsoft-Decision-1.1                | `https://<resource-name>.services.ai.azure.com/providers/microsoft` | [learn.microsoft.com](https://learn.microsoft.com/en-us/azure/foundry/foundry-models/how-to/use-foundry-models-microsoft-decision) |
| [Nace Drex](#nace-drex)                   | hosted      | `drex-latest`, `drex-max-v2`                             | `https://console.nace.ai`                                           | [console.nace.ai](https://console.nace.ai/docs/drex/guides/migrate-from-typesafe)                                                  |
| [Ollama Cloud](#ollama-cloud)             | hosted      | `clef`                                                   | `https://ollama.com`                                                | [docs.ollama.com](https://docs.ollama.com/capabilities/decision)                                                                   |
| [OpenRouter](#openrouter)                 | hosted      | `typesafe/jev-1.16`, `~typesafe/jev-latest`              | `https://openrouter.ai/api`                                         | [openrouter.ai](https://openrouter.ai/docs/guides/community/typesafe-sdk)                                                          |
| [jev-rs](#jev-rs)                         | self-hosted | `jev-latest` (the backend's model)                       | `http://127.0.0.1:8090`                                             | [github.com/yijunyu/jev-rs](https://github.com/yijunyu/jev-rs)                                                                     |
| [JevStyle](#jevstyle)                     | self-hosted | `jev-style-0.8b-decision-v3`, `jev-style-2b-decision-v4` | `http://127.0.0.1:8765`                                             | [github.com/lawrence3699/jev-style](https://github.com/lawrence3699/jev-style)                                                     |
| [Laya](#laya)                             | self-hosted | `english`, `multilingual`, `typed-decisions`             | `http://localhost:8000`                                             | [github.com/NandhaKishorM/laya](https://github.com/NandhaKishorM/laya/blob/main/docs/http-api.md)                                  |
| [local-jev](#local-jev)                   | self-hosted | `local-jev-latest`, or any it lists                      | `http://127.0.0.1:8765`                                             | [github.com/amithgc/local-jev](https://github.com/amithgc/local-jev)                                                               |
| [Ollama](#ollama)                         | self-hosted | `nimble`, `clef-flash`, `laya`, …                        | `http://localhost:11434`                                            | [docs.ollama.com](https://docs.ollama.com/capabilities/decision)                                                                   |
| [Ollaya](#ollaya)                         | self-hosted | `laya`, `winnow:e4b`, …                                  | `http://localhost:11435`                                            | [ollaya.dev](https://ollaya.dev/docs/typesafe-compatibility)                                                                       |
| [OpenDecision](#opendecision)             | self-hosted | the model it was started with                            | `http://127.0.0.1:8000`                                             | [deepanwadhwa.github.io](https://deepanwadhwa.github.io/OpenDecision/quickstart/)                                                  |
| [OpenJev](#openjev)                       | self-hosted | `pplx-decider-v1.3`, `diffusiongemma-26b`, …             | `http://127.0.0.1:8080`                                             | [github.com/razorback16/openjev](https://github.com/razorback16/openjev)                                                           |
| [OpenThai-SystemOne](#openthai-systemone) | self-hosted | `iapp/OpenThai-SystemOne`                                | `http://127.0.0.1:8000`                                             | [github.com/iapp-technology](https://github.com/iapp-technology/openthai-systemone)                                                |
| [SGLang](#sglang)                         | self-hosted | the served model; any name is accepted                   | `http://127.0.0.1:30000`                                            | [docs.sglang.io](https://docs.sglang.io/docs/supported-models/decision_models)                                                     |
| [Strands Decider](#strands-decider)       | self-hosted | the checkpoint it was started with                       | `http://localhost:8000`                                             | [github.com/strands-labs](https://github.com/strands-labs/strands-decider)                                                         |
| [sys1](#sys1)                             | self-hosted | `convaiinnovations/laya`, `Cloudflare/clef-flash`, …     | `http://localhost:3000`                                             | [github.com/alvarobartt/sys1](https://github.com/alvarobartt/sys1)                                                                 |
| [vLLM](#vllm)                             | self-hosted | the served model name                                    | `http://localhost:8000`                                             | [docs.vllm.ai](https://docs.vllm.ai/en/latest/models/structured_decisions_models/)                                                 |
| [LiteLLM](#litellm)                       | gateway     | a `model_name` from its `config.yaml`                    | `http://localhost:4000`                                             | [docs.litellm.ai](https://docs.litellm.ai/docs/decisions)                                                                          |

## Bespoke Nimble API

Bespoke Labs serves its Nimble decision models as a hosted API and says that "Nimble accepts the System One request
format, so you can call Nimble with TypeSafe's Python SDK". `nimble-latest` points to `nimble-v4.1-max` today and
moves to newer models as they're released; pin a version to keep one. The same weights also run locally through
[Ollama](#ollama) as `nimble`. Keys come from the [Bespoke Labs console](https://console.bespokelabs.ai).

```bash
--8<-- "ClientConfig.txt:endpoint-bespoke-nimble"
```

Source: [Nimble with the TypeSafe SDK](https://docs.bespokelabs.ai/nimble/typesafe-sdk).

## Celeris

Celeris serves `celeris-1.1-decision` and says that "an existing System One client runs against it by changing the
base URL, API key and model name." It reads text, JSON and images, but takes images as named base64 data URLs in its
own `x_celeris.images` object rather than in TypeSafe's form, and it can return a one-sentence reason for each answer
through `x_celeris.explain`. Input costs $0.004 per million tokens and output is free, with a 128k-token context. Keys
come from the [Celeris console](https://console.celeris.ai/).

```bash
--8<-- "ClientConfig.txt:endpoint-celeris"
```

Source: [Celeris decisions](https://celeris.ai/decisions).

## Codiv

Codiv is a free, non-commercial public instance of [OpenJev](#openjev), and says it "implements the same wire API as
TypeSafe's Jev". It serves Perplexity's `pplx-decider-v1.3` (the default, also called `openjev-latest`) and Google's
`diffusiongemma-26b`, and takes `jev-latest` as an alias, but refuses a pinned Jev version such as `jev-1.13.0`. Images
go in OpenJev's own `images` field as inline `data:` URLs. Every account gets 5M tokens a day and 50M a month while
the experiment runs; keys come from [codiv.ai](https://codiv.ai/signup).

```bash
--8<-- "ClientConfig.txt:endpoint-codiv"
```

Source: [Jev compatibility](https://codiv.ai/docs/guides/jev-compatibility).

## Databricks

Databricks routes System One requests "through Unity Gateway to a Unity Catalog model service". Replace
`<workspace-host>` with your workspace's host, and set the model to the service's fully qualified name:
`system.ai.openjev-qwen35-4b` (OpenJev on Qwen3.5-4B, hosted by Databricks, text only) or
`system.ai.typesafeai-jev-1-14-0` (TypeSafe's Jev 1.14.0, once an account admin turns on the TypeSafe AI Models
preview). The key is a [personal access token](https://docs.databricks.com/aws/en/dev-tools/auth/pat), which
Databricks' REST APIs take as a Bearer token; the System One page's own example sends it with Basic auth instead
(`-u token:$DATABRICKS_TOKEN`), which a `headers["Authorization"]` entry can reproduce. Questions are Noul, Choice and
Score only, billed per token.

```bash
--8<-- "ClientConfig.txt:endpoint-databricks"
```

Source:
[Query System One models](https://docs.databricks.com/aws/en/machine-learning/model-serving/query-systemone-models).

## Fireworks AI

Fireworks serves a "System One decisions API" at `/inference/v1/systemone` on its public
`accounts/fireworks/models/rune` model, or on a model in your own account. It takes text only (a request with images
gets a 400) and Noul, Choice and Score questions, and it doesn't document `GET /v1/models` for this API. Input costs
$0.042 per million tokens, output is free, and Rune runs on US capacity. Keys come from the
[Fireworks dashboard](https://app.fireworks.ai/settings/users/api-keys).

```bash
--8<-- "ClientConfig.txt:endpoint-fireworks"
```

Source: [POST /inference/v1/systemone](https://docs.fireworks.ai/api-reference/post-systemone).

## JevStyle API

The hosted JevStyle API is free, with shared capacity and no fixed per-account quota: when it's busy it answers 429 with
a `Retry-After` header, which jev4k follows on its two default retries when it asks for 60 seconds or less. It serves
two text-only models, `rwkv7-decision-2.9b` (the default, reading up to 16,000 model tokens) and
`jev-style-2b-decision-v4` (8,192 tokens); any other model name gets the default. Keys come from its console after you
create an account at [jevstyle.com](https://jevstyle.com/api/). The same models run locally as [JevStyle](#jevstyle).

```bash
--8<-- "ClientConfig.txt:endpoint-jev-style-api"
```

Source: [JevStyle API](https://jevstyle.com/api/).

## Microsoft Foundry

Microsoft Foundry serves Microsoft-Decision-1.1 deployments at `/providers/microsoft/v1/systemone` under a Foundry
resource, and Microsoft's quickstart calls them with TypeSafe's Python SDK. Use the resource endpoint
(`https://<resource-name>.services.ai.azure.com`), not the project endpoint, and your deployment's name as the model.
The key is a Microsoft Entra token, from `az account get-access-token --resource https://cognitiveservices.azure.com`,
sent as a Bearer token. An Entra token expires after about an hour, so a long-running app passes a fresh one as a
`headers["Authorization"]` entry in [per-call options](../client/calls.md#per-call-options). Microsoft takes an Azure
API key in an `api-key` header in place of `Authorization`, and its docs don't say what a request carrying both gets.
Inputs are up to 32K tokens, and images go in a JSON `assets` map of base64 data.

```bash
--8<-- "ClientConfig.txt:endpoint-microsoft-foundry"
```

Source: [Use Microsoft-Decision models][ms-guide].

[ms-guide]: https://learn.microsoft.com/en-us/azure/foundry/foundry-models/how-to/use-foundry-models-microsoft-decision

## Nace Drex

Nace says that "Drex is wire-compatible with TypeSafe's Jev". Two more settings matter here. Drex returns a Score
answer's `legend` as an array unless the request sends `X-Nace-Legend: object`, and jev4k reads it as an object. And
Drex can wait up to 90 seconds for the model on a heavy request, past jev4k's 10-second default timeout, so Nace
suggests a 120-second one. The model must be a Drex one
(`drex-latest`, `drex-max-v2` or `drex-max-v1.2`): with `jev-latest`, Drex answers 422. It has no Box questions, takes
at most 8 images, and caps a whole request at 4 MiB. Input costs $0.04 per million tokens, with a $5 balance at signup;
keys come from the [Nace console](https://console.nace.ai/login).

No environment variable sets a header, so this one is a builder:

```kotlin
--8<-- "ClientExamples.kt:endpoint-nace-builder"
```

Source: [Migrate from TypeSafe](https://console.nace.ai/docs/drex/guides/migrate-from-typesafe).

## Ollama Cloud

Ollama runs `clef`, Cloudflare's Clef, in its cloud with a paid plan or usage credits, on the same `/v1/systemone`
route as a local [Ollama](#ollama) server. A request takes up to 64 questions and 4 images (4 MiB each, 8 MiB in total)
within Clef's 65,536-token context, and input tokens are billed. Keys come from
[ollama.com](https://ollama.com/settings/keys).

```bash
--8<-- "ClientConfig.txt:endpoint-ollama-cloud"
```

Source: [Use a cloud model](https://docs.ollama.com/capabilities/decision#use-a-cloud-model).

## OpenRouter

OpenRouter serves TypeSafe's own Jev releases and says that "you can point an existing TypeSafe client at OpenRouter by
changing its base URL." Its models are `typesafe/jev-1.16`, `typesafe/jev-1.14`, `typesafe/jev-1.13` and
`~typesafe/jev-latest`, and it maps a bare `jev-latest` to the newest one. Box questions need Jev 1.14 or later, and its
System One guide doesn't cover images. Its `GET /v1/models` returns OpenRouter's own format, so jev4k's `models()`
can't read it there. Keys come from [OpenRouter's settings](https://openrouter.ai/settings/keys).

```bash
--8<-- "ClientConfig.txt:endpoint-openrouter"
```

Source: [TypeSafe SDK](https://openrouter.ai/docs/guides/community/typesafe-sdk).

## jev-rs

jev-rs is a Rust engine that answers typed questions from any GGUF model behind `llama-server`, or from an
OpenAI-compatible host, and says that "`jev serve` speaks the same wire format as `api.typesafe.ai`". It scores a
general language model rather than a trained decision model, and serves it as `jev-latest`. Start a model, then the
server: `llama-server -hf Qwen/Qwen3-4B-GGUF --port 8089`, then
`jev --backend http://127.0.0.1:8089 serve --bind 127.0.0.1:8090`. `--api-keys` turns on Bearer authentication.

```bash
--8<-- "ClientConfig.txt:endpoint-jev-rs"
```

Source: [jev-rs](https://github.com/yijunyu/jev-rs).

## JevStyle

JevStyle is a family of small decision models (0.8B and 2B, fine-tuned from Qwen3.5) with a server that "speaks the
public `POST /v1/systemone` request shape" and accepts any key. `jev-style serve` runs `jev-style-0.8b-decision-v3`,
and `--release 2b` runs `jev-style-2b-decision-v4`, whose PyTorch build also reads images sent the way TypeSafe's API
takes them. Install it with `pip install "jev-style[torch]"` (`[mlx]` on Apple silicon). The
[JevStyle API](#jevstyle-api) hosts it.

```bash
--8<-- "ClientConfig.txt:endpoint-jev-style"
```

Source: [jev-style](https://github.com/lawrence3699/jev-style).

## Laya

Laya, from Convai Innovations, is a small encoder decision model, and `laya-serve` "exposes Laya over the TypeSafe Jev
`/v1/systemone` wire protocol". The model is `english`, `multilingual` or `typed-decisions`; any other name,
`jev-latest` included, lets its router choose. It takes text states only, up to 100 Choice options, and a description
for every Score level, and it has no `GET /v1/models`. Install it with `pip install "laya[serve]"`; `LAYA_API_KEY` turns
on Bearer authentication. Its maker documents no hosted endpoint.

```bash
--8<-- "ClientConfig.txt:endpoint-laya"
```

Source: [Laya's HTTP API](https://github.com/NandhaKishorM/laya/blob/main/docs/http-api.md).

## local-jev

local-jev is "a local, offline System One server", "wire-compatible with Jev's `/v1/systemone` (checked with the
unmodified official `typesafe-sdk`)". `jev-latest`, `jev-preview` and `local-jev-latest` all mean the server's default
model, and any name `GET /v1/models` lists picks another. `local-jev serve` listens on port 8765, and
`LOCAL_JEV_API_KEY` turns on Bearer authentication.

```bash
--8<-- "ClientConfig.txt:endpoint-local-jev"
```

Source: [local-jev](https://github.com/amithgc/local-jev).

## Ollama

Ollama 0.35.0 and later answer Choice, Noul and Score questions on `/v1/systemone` with a decision model from its
library, such as `nimble`, `laya`, `kev` or `pplx-decider`, and 0.35.1 and later with `clef` and `clef-flash`, which
also read images. The local server needs no key, and an unknown model name gets a 404, so set the model and pull it
first (`ollama pull nimble`). Choice questions take 2 to 26 options, there are no Box questions, and images go in a JSON
`images` field rather than in TypeSafe's form. [Ollama Cloud](#ollama-cloud) serves Clef on the same route.

```bash
--8<-- "ClientConfig.txt:endpoint-ollama"
```

Source: [Decision](https://docs.ollama.com/capabilities/decision).

## Ollaya

[Ollaya](https://ollaya.dev) serves the same API from your own machine, and says its `/v1/*` API is "wire-identical
to TypeSafe's". It runs open decision models from many authors rather than Jev, so answers can differ from TypeSafe's.
The block below uses `laya`, which runs on a CPU; Ollaya recommends `winnow:e4b` on an NVIDIA GPU. It accepts any key
unless the server sets `OLLAYA_API_KEY`. Point the client at it with three environment variables:

```bash
--8<-- "ClientConfig.txt:ollaya"
```

For an Ollaya server on another host, such as `http://ollaya:11435` in Docker, also set `allowInsecureHttp = true`:
plain `http://` is accepted without it only for this machine (`localhost`, `127.x.x.x`, `::1`).

Source: [TypeSafe compatibility](https://ollaya.dev/docs/typesafe-compatibility).

## OpenDecision

OpenDecision runs zero-shot classifiers, `MoritzLaurer/ModernBERT-large-zeroshot-v2.0` by default with SigLIP2 for
images, and its `POST /v1/systemone` "accepts the core TypeSafe request shape". The server answers with the model it
was started with, whatever the request names. It is a developer preview, and its maker notes that "Model scores are
uncalibrated." Choice and Score read up to 512 tokens of text, Noul up to 8,192. Start it with `opendecision serve`.

```bash
--8<-- "ClientConfig.txt:endpoint-opendecision"
```

Source: [OpenDecision quickstart](https://deepanwadhwa.github.io/OpenDecision/quickstart/).

## OpenJev

OpenJev is an open-source decision server that "speaks TypeSafe's Jev wire API (`/v1/systemone`), so the Jev SDKs
work with it unchanged". It runs each model in its own Docker container on an NVIDIA GPU, behind one gateway on port
8080: Perplexity's `pplx-decider-v1.3` by default (also `openjev-latest`, `jev-latest` and `jev-preview`), Google's
`diffusiongemma-26b`, and others such as Liquid AI's d1, Cloudflare's Clef and Laya. Images go inline as `data:` URLs,
up to 8 a request. `OPENJEV_API_KEY` turns on Bearer authentication. [Codiv](#codiv) runs a free public instance.

```bash
--8<-- "ClientConfig.txt:endpoint-openjev"
```

Source: [OpenJev](https://github.com/razorback16/openjev).

## OpenThai-SystemOne

OpenThai-SystemOne, from iApp Technology, is an open Thai and English decision model, and comes with an "HTTP server
with the same JSON contract as TypeSafe's `POST /v1/systemone`". Install it with `pip install openthai-systemone`,
then start the server with
`OPENTHAI_SYSTEMONE_MODEL=iapp/OpenThai-SystemOne uvicorn openthai_systemone.server:app --port 8000`.

```bash
--8<-- "ClientConfig.txt:endpoint-openthai"
```

Source: [OpenThai-SystemOne](https://github.com/iapp-technology/openthai-systemone).

## SGLang

SGLang 0.5.21 and later serve `/v1/systemone`, and its docs say that "clients written for that API, including the
official TypeSafe SDKs, get decisions by pointing their base URL at the server, with the exceptions listed below."
Any model name is accepted, `jev-latest` included, and the answer always comes from the served model; a server started
without `--api-key` accepts any key. Its `GET /v1/models` keeps OpenAI's format, so jev4k's `models()` can't read it,
and no request id header is sent. SGLang suggests raising the client's 10-second timeout, which jev4k's `timeout`
setting does.

```bash
--8<-- "ClientConfig.txt:endpoint-sglang"
```

Source: [Decision models](https://docs.sglang.io/docs/supported-models/decision_models).

## Strands Decider

Strands Decider, from Strands Agents, serves its checkpoints on `POST /v1/systemone`, and its server says that "the
path and the request and response shapes follow the public Jev API documentation." Its maker adds that "Compatibility
with the Jev API itself is not verified," and that the server is for local experiments. It has no authentication and
no `GET /v1/models`, and it answers with the checkpoint it was started with:
`strands-decider serve StrandsAgents/strands-decider-E2B-gemma4-v2-2611 --port 8000`, after
`pip install strands-decider`. Only its Qwen3.5 checkpoints, served with `--vision`, read images, which they take as a
JSON `images` list of base64 data, not as jev4k's multipart upload.

```bash
--8<-- "ClientConfig.txt:endpoint-strands-decider"
```

Source:
[Run Strands Decider locally](https://github.com/strands-labs/strands-decider/blob/main/docs/deployment/local.md).

## sys1

sys1, by Alvaro Bartolome, is a Rust inference server for open System One models "with a TypeSafe AI compatible API".
It serves Convai's Laya models and Cloudflare's Clef and Clef-flash, and the model is the `--model-id` it was started
with, such as `convaiinnovations/laya`. Install it with `cargo install sys1 --features cpu` (or, for a GPU,
`--no-default-features --features metal` or `cuda`), then run `sys1 --model-id convaiinnovations/laya --dtype auto`.

```bash
--8<-- "ClientConfig.txt:endpoint-sys1"
```

Source: [sys1](https://github.com/alvarobartt/sys1).

## vLLM

vLLM 0.32.0 and later serve a "TypeSafe System One Endpoint" at `/v1/systemone` for the model architectures it has a
read strategy for, Qwen3 and Qwen3.5 among them. Set the model to the served model name (`--served-model-name` adds
aliases); `--api-key` turns on Bearer authentication. It takes up to 64 questions and, by default, 26 options, has no
Box questions, refuses unknown fields with a 400, and computes `confidence` as the chosen option's probability rather
than with Jev's formula. A model that reads images takes them in a JSON `images` field of URLs or data URLs, not as
jev4k's multipart upload. vLLM's page lists the flags each model needs.

```bash
--8<-- "ClientConfig.txt:endpoint-vllm"
```

Source: [Structured decisions models](https://docs.vllm.ai/en/latest/models/structured_decisions_models/).

## LiteLLM

LiteLLM's proxy serves `POST /v1/systemone` from v1.104.2 and translates it for every decision provider it supports,
among them TypeSafe's Jev, OpenRouter, Fireworks AI, Cloudflare Clef, Databricks, Microsoft Foundry, Nace, Gemini,
Laya, Bespoke Nimble, vLLM and Strands Decider, with keys, budgets and rate limits per proxy key. The model is the
`model_name` of an entry in the proxy's `config.yaml`, such as `jev` for `typesafe/jev-latest`, and the key is the
proxy's master key or a virtual key it issued. Box questions work only on TypeSafe's Jev 1.14.0 and `jev-preview` with
the images header, or on a deployment marked `supports_box_questions: true`.

```bash
--8<-- "ClientConfig.txt:endpoint-litellm"
```

Source: [/v1/decisions and /v1/systemone](https://docs.litellm.ai/docs/decisions).

## Reached through another endpoint

These say they serve the System One API, but at a path jev4k can't reach through `baseUrl`, since jev4k always posts
to `{baseUrl}/v1/systemone` and reads the answer at the top of the response.

### Cloudflare Clef

Cloudflare says that "Clef follows the System One API, so you can switch an existing Jev integration to Clef by
changing the endpoint and model." Workers AI serves Clef at
`https://api.cloudflare.com/client/v4/accounts/{account_id}/ai/run/@cf/cloudflare/clef-2`, though, and wraps the
answer in a `{"result": …}` envelope. These routes reach the Clef models on `/v1/systemone`:

- A local [Ollama](#ollama) 0.35.1 or later serves `clef` and `clef-flash`, and [Ollama Cloud](#ollama-cloud) serves
  `clef`.
- Cloudflare publishes the open weights on Hugging Face under the Apache 2.0 license (`Cloudflare/clef-2`,
  `Cloudflare/clef`, `Cloudflare/clef-flash` and `Cloudflare/clef-omni`). [Ollaya](#ollaya) serves Clef-Flash as `clef`,
  [OpenJev](#openjev) as `clef-1.0` and `clef-flash-1.0`, and [sys1](#sys1) as `Cloudflare/clef` and
  `Cloudflare/clef-flash`. [SGLang](#sglang) 0.5.22 and later serve Clef and Clef-Flash.
- [LiteLLM](#litellm) calls Workers AI for `cloudflare/clef`, `cloudflare/clef-flash` and `cloudflare/clef-omni`, and
  unwraps the envelope.
- [decision-server](https://github.com/PrashamTrivedi/decision-server) is a Cloudflare Worker you deploy yourself. It
  answers `/v1/systemone` on Workers AI's Clef models first and falls back to Jev.

Source: [Clef 2](https://developers.cloudflare.com/workers-ai/models/clef-2/) and the
[Workers AI changelog](https://developers.cloudflare.com/changelog/product/workers-ai/).

## Adding an endpoint

To suggest an endpoint, or a change to one listed here, [open an issue](https://github.com/pambrose/jev4k/issues) or
a pull request against the `develop` branch. Include a link to the maker's own docs saying it serves TypeSafe's System
One API, with its base URL and a model name: entries come from their makers' pages, not from reviews or lists.
