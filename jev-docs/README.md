# TypeSafe API docs cache

A local copy of the TypeSafe docs (https://docs.typesafe.ai), which cover the Jev System One model this project builds
against, plus compressed notes. First fetched 2026-09-18. Last refreshed 2026-12-16, when `jev-latest` was `jev-1.14.0`,
`jev-preview` was the new `jev-1.16.0`, the Python SDK was 0.7.6 and the JS SDK was 0.7.0.

| File           | What it is                                                                                                                                                                                                                        |
|----------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `jev-api.md`   | **Start here.** The HTTP contract, question and answer types, limits, models and pricing, confidence, question-writing rules, patterns, known model weaknesses, the legacy preview API to avoid, and notes for a Kotlin client    |
| `sdks.md`      | The official Python and JS SDKs as a reference design: env vars, retry and timeout defaults, error classes, typed question/answer modeling, and where the SDKs disagree with the API reference                                    |
| `cookbooks.md` | All 36 cookbooks: an index table, cross-cutting lessons, then per-cookbook decomposition, verbatim question wording, thresholds, results and gotchas                                                                              |
| `pages/`       | The full doc set as Markdown (156 pages), mirroring the site's paths; `pages/llms.txt` is the site index. **Not in git** (it's TypeSafe's copyrighted content): run `make api-docs` after cloning to download it                  |
| `refresh.sh`   | Re-downloads `pages/` and removes page boilerplate. It doesn't touch the compressed notes                                                                                                                                         |

The compressed notes are the working set. When one of them is unclear or might be stale, check the page it cites under
`pages/`, or the live site. The cookbooks mostly ran `jev-1.12`, so re-check their thresholds against the current model.

The 2026-10-15 refresh updated `jev-api.md` and `sdks.md`, and added Part 4 to `cookbooks.md` for the two cookbooks
the site gained (`cookbooks/basic_memory.md`, `cookbooks/twitch_chat_filter.md`). The other 18 changed only in
summaries, diagrams and install lines.

The 2026-12-07 refresh (`docs/api-check-2026-12-07.md`) updated `jev-api.md` for the OpenAPI-generated reference
(`api/system-one.md`, `api/list-models.md`, `api/errors.md`), `jev-latest` moving to `jev-1.14.0`, the 280 px image
minimum, optional `instructions` in the spec, probability-first gating and the new patterns, and recorded Python SDK
0.7.6 in `sdks.md`. It added Part 5 to `cookbooks.md` for the 11 cookbooks the site gained. The other 20 were rerun on
`jev-1.14.0`, so their pages' sample outputs and some numbers changed; Parts 1–4 keep the numbers from the earlier
runs. Every page's links also became absolute `.md` URLs.

The 2026-12-16 refresh (`docs/api-check-2026-12-16.md`) updated `jev-api.md` for Jev 1.16 (`jev-1.16.0`, the first
long-term-support "LTSafe" model, behind `jev-preview` while `jev-latest` stays on `jev-1.14.0`), the expected
deprecation of 1.13 and 1.14, and the US-only endpoint (`api/regional-endpoints.md`), with facts from TypeSafe's Jev
1.16 blog post. It added Part 6 to `cookbooks.md` for the five cookbooks the site gained. The site also gained two
demos, a "Collapse duplicates" pattern and DSPy and n8n integration sections; its other changes were cross-links from
the cookbooks to the patterns they use. `refresh.sh` now also strips the YAML front matter every page gained, which
points agents at the site's search API.

To refresh: `make api-docs` (runs `jev-docs/refresh.sh`), then update the notes for anything that changed. Git doesn't
track `pages/`, so to see what changed, copy the old folder aside before refreshing and diff the two.
