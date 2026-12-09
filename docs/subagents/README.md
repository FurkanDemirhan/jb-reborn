# Subagents for JB-Reborn (read this first)

Purpose: take the **high-volume reading work** off the rom-agent (Claude) so its limited usage goes to design, builds and decisions.
The subagent is a *cheap, large-context model behind an API key* (Haiku-5.5-class, ~4M tokens of context). It has **no tools**: it cannot run commands,
edit files, build, flash, browse or message anyone. It receives text, and returns **findings** in a fixed format. The rom-agent verifies every finding.

## 1. How many subagents? — one worker, many roles
The user can spare one API key (the rest are busy with another project). So the design is a **single worker with a job queue**:
- A *role* is a prompt (`roles/*.md`), not a separate agent. One worker, one job at a time, roles chosen per job.
- If a second key ever becomes available it only adds throughput (two jobs in parallel); nothing in the prompts changes.
- Never run two jobs against the same key at the same time unless the provider's limits allow it (the runner serialises by default).

## 2. Files
| file | content |
|---|---|
| `RULES.md` | rules every job obeys (injected into every prompt) |
| `PROJECT-BRIEF.md` | the project facts + the KNOWN TRAPS list (injected into every prompt) |
| `roles/01-diff-reviewer.md` | reviews a diff/patch for bugs before a build |
| `roles/02-crash-triager.md` | logcat + decompiled app code -> root cause of a corpus failure |
| `roles/03-stub-auditor.md` | finds generated "default behaviour" stubs that silently answer wrong |
| `roles/04-api-gap-planner.md` | turns `docs/API-GAP-FULL.md` into an implementation plan with real-code sketches |
| `roles/05-build-log-analyst.md` | reads long build/dex2oat/QEMU logs, names the first real error |
| `roles/06-secrets-auditor.md` | pre-publish scan: anything that must not go to GitHub |
| `roles/07-compat-researcher.md` | reads decompiled apps/libs to learn what Android APIs/behaviour they need |
| `roles/08-doc-keeper.md` | checks docs against the code/state, lists stale or contradicting statements |
| `CODING.md` | rules for every subagent that WRITES code (standard, work packages, output contract, gates, parallelism) |
| `roles/13-work-planner.md` ... `17-backport-porter.md` | coding roles: planner, java-coder, native-coder, build-fixer, backport-porter |
| `roles/19-art-crash-analyst.md` | native crashes/aborts of the ART port: first-failure analysis, interpreter-vs-compiled, patch invariants, minimal fix |
| `roles/20-fix-verifier.md` | skeptical second opinion before a drafted fix / triage verdict is applied (reference = Android 10 source; rejects test-fitting) |
| `roles/18-test-triager.md` | classifies failing self-tests (rom-bug / test-wrong / env) and proposes minimal fixes |
| `roles/12-test-writer.md` | writes compat self-test classes (tests/selftest) checking Android 10 behaviour; run with scripts/compat-selftest.py |
| `roles/11-code-drafter.md` | writes real bodies/edits for known-wrong stubs or missing members as exact find/replace edits (`apply-drafts`) |
| `roles/10-bug-hunter.md` | whole-file audit of hand-written compat code (contracts vs Android 10, state, failure, resources, concurrency) |
| `roles/09-device-operator.md` | drives the phone through an allow-listed executor (`scripts/phone_ops.py`): launch, logs, UI dump, navigate; `scripts/subagent device` |
| `schemas.md` | the exact output formats (JSON findings, plans, reports) |
| `../../scripts/subagent-mcp.py` | the same runner as an MCP server for Claude Code (see ORCHESTRATION.md) |
| `../../scripts/subagent` | the runner (reads the key from `~/.jbr-subagent.json`, never from the repo) |

## 3. Workflow (what the rom-agent does)
1. Pick a role and the smallest sufficient context (a diff, 1-30 files, a log tail). Bigger is allowed (4M tokens) but cost and noise grow: prefer *the whole relevant module* over *the whole tree*.
2. `scripts/subagent run ROLE --task "…" --files a b c --out docs/reviews/<date>-<name>.json`
3. Read the findings. **Verify each `important` finding against the code yourself** (grep the line, reproduce the logic). A small model is often right about *where* and wrong about *why*.
4. Fix what is real; record false positives in `docs/reviews/false-positives.md` (one line each: pattern + why wrong) — that file is fed back into later prompts.
5. Never let a finding change policy (maxminsdk, SDK_INT, compat target, Android 10 ceiling). Policy comes only from the user.

## 4. Budget and cost control
- Default max output per job: 8,000 tokens (24,000 in the configured model: it is a *reasoning* model and the thinking tokens count against the limit; with a small limit the answer comes back empty); max input per job: 3.5M tokens (window 4M, output limit 64K, reasoning effort `max` via config `reasoning_effort`) (override per job). The runner prints input/output token counts and refuses a job whose estimated input exceeds the cap.
- Cache what does not change: `RULES.md` + `PROJECT-BRIEF.md` + the role prompt form a fixed prefix (put it first in the request; use the provider's prompt caching if offered).
- Run the *cheap high-yield* roles first (diff-reviewer before every build; build-log-analyst on every failed build; crash-triager on each corpus wave).
- Do not ask the subagent to *write* large amounts of code. It may sketch (<= 40 lines per finding). The rom-agent writes and tests the real code.

## 5. Privacy
- The API key lives in `~/.jbr-subagent.json` (chmod 600), outside the repo. It is never printed, logged, committed, or put into a prompt.
- Context may contain: framework/libcore source, scripts, docs, decompiled third-party apps, logcat of the emulator or the phone.
- Context must NOT contain: IMEI/serial numbers, Wi-Fi/Google passwords or tokens, `EFS`/modem backups, device blobs (`vendor/**/proprietary`), GitHub tokens, the user's e-mail/real name. The runner scrubs known patterns (`scripts/subagent` `SCRUB`) and refuses files under the deny-list; the rom-agent still checks the file list.
- Logcat from the phone can contain IMEI/serial/accounts: run it through `scripts/subagent scrub` first.

## 6. Failure handling
- Timeout/HTTP error: the runner retries twice with backoff, then writes `{ "status": "failed" }` and exits non-zero. Do not loop.
- Malformed JSON: the runner stores the raw text next to the output (`*.raw.txt`) and marks the job `needs-manual-read`.
- Hallucinated file/line: the runner validates every `file:line` against the supplied files and marks unmatched ones `unverified:true`. Unverified findings are ignored unless the rom-agent confirms them by hand.

## 7. Runner features (scripts/subagent)
`run` (single job; `--dir/--ext` collect a module, `--diff` a git range or `-` for stdin, `--log FILE:TAIL`, `--md` writes a readable report),
`batch JOBS.json` (sequence of jobs), `show` (markdown of a report), `fp "pattern: why"` (false-positive memory, injected into later prompts),
`usage` (token/time totals), `scrub`, `selftest` (offline, incl. a mock API server).
- **Chunking:** `--chunk TOKENS` splits the material (per file / per `diff --git` part / log) into several prompts and merges the findings (dedupe by file+line+snippet).
- **Streaming** with progress lines (no 30-minute HTTP silence), automatic fallback to non-streaming; retry with `Retry-After`; an empty answer caused by a spent reasoning budget is retried once with a larger output limit.
- **Guards:** deny-list of files, scrubber for identifiers/tokens, a final high-entropy-token guard (aborts unless `--allow-entropy`), hallucination guard (`unverified` findings), one job at a time (lock file), usage log `docs/subagents/reviews/usage.jsonl` (no prompts stored).
