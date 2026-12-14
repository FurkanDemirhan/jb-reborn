# ORCHESTRATION — how the rom-agent (Claude) works with the subagent (READ AFTER EVERY COMPACTION)

## Why
Claude usage is the scarce resource (the user reported 77 % used on 2026-12-08). The subagent (a cheap 4M-context reasoning model on the user's API key) is **free until 2026-12-13** and has far more reading capacity.
So the rom-agent is an **orchestrator**: it decides, delegates reading/auditing/triage, verifies, edits, builds, and talks to the user. It does not read large files or long logs itself when a subagent job can do it.

## Setup facts (verified 2026-12-08)
- Config `~/.jbr-subagent.json` (chmod 600, outside the repo, key never printed/committed): OpenAI-style API at `https://api.subq.ai/v1`, model `subq-savant-1.4`, context 4M tokens, output limit 64,000 (reasoning tokens count against it), `reasoning_effort` max, `effort_by_role` = high for diff-reviewer/build-log-analyst/doc-keeper/secrets-auditor/bug-hunter, `concurrency` **2** (the user freed a second request slot; 9 of the 10 account slots belong to the user's decompiler tool, so never ask for more than 2-3).
- Runner `scripts/subagent` (`run`, `batch`, `device`, `show`, `fp`, `usage`, `scrub`, `selftest`). Roles 01-10 in `docs/subagents/roles/`. Reports land in `docs/subagents/reviews/` (`*.json` + `*.md`, `usage.jsonl`, `false-positives.md`).
- Context is scrubbed and deny-listed; the user approved sending project source, decompiled apps and emulator/phone logs (scrubbed). Never send IMEI, serials, tokens, blobs, backups, EFS.
- A reasoning model at effort `max` can burn all 64K output tokens on thinking and answer nothing; the runner steps the effort down automatically. Prefer `--effort high` for big inputs.

## Tools: MCP first, CLI second (2026-12-08)
- **MCP server `subagent`** (`scripts/subagent-mcp.py`, registered in `/Volumes/Android-Source/.mcp.json`; Claude Code needs a session restart or `/mcp` reconnect once to load it): `subagent_run` (returns a job id at once), `subagent_wait` (<=50 s per call), `subagent_result`, `subagent_jobs`, `subagent_ledger`, `subagent_mark`, `subagent_fp`, `subagent_presets`, `subagent_usage`. If the tools are not available, use the same commands through the CLI: `scripts/subagent run ROLE --task ... --preset NAME --bg`, `jobs`, `wait ID`, `result ID`, `ledger`, `mark REPORT#ID fixed|fp|wontfix|later`.
- **Presets** (`scripts/subagent presets`): overlay-compat, framework-handwritten, framework-stub-digest, libcore-stubs, native, tooling, docs, api-gap; `--commit "REPO_DIR SHA"` = a commit's diff plus the full text of the files it changed.
- **LEDGER** (`docs/subagents/reviews/ledger.jsonl`, `scripts/subagent ledger`): every finding of every report with a status (open/later/fixed/fp/wontfix). It is the persistent TODO list across compactions: start a work session with `ledger`, close findings with `mark` after verifying/fixing, and `fp` ones feed the false-positive memory automatically.
- Jobs run detached and survive the session; their state is in `artifacts/subagent/jobs/`.

## What to delegate (default = delegate)
| work | role | how |
|---|---|---|
| review of any diff before a build | 01 diff-reviewer | `--diff "-C aosp-4.2.2/<proj> show <sha>" --facts "precheck passed..."` |
| failing corpus app: root cause | 02 crash-triager | logcat tail (`qemu-app-trace.py`) + jadx classes |
| stubs that answer wrong | 03 stub-auditor | digest of stub blocks (cheap) or whole files |
| plan of next compat batches | 04 api-gap-planner | docs/API-GAP-FULL.md + STUB-AUDIT + gap reports |
| long build/boot/corpus logs | 05 build-log-analyst | `--log FILE:TAIL` |
| anything going to GitHub | 06 secrets-auditor | file lists of the export clones |
| what an app/library needs | 07 compat-researcher | jadx output of the app |
| docs vs reality | 08 doc-keeper | all docs |
| latent bugs in hand-written code | 10 bug-hunter | whole modules, `--chunk 700000` |
| native crash / abort of the ART port | 19 art-crash-analyst | repro + `scripts/art/tools/segv-tracer` output + ref art sources + patch-art.sh (found A60, A61, A64 mechanisms) |
| BEFORE applying any drafted fix / triage verdict | 20 fix-verifier | drafted edits + failing test + implementation + Android 10 reference (stops test-fitting changes) |
| basic phone tasks | 09 device-operator | `scripts/subagent device --goal ...` (allow-listed executor) |
Keep **two jobs queued whenever there is anything to audit**; the free window is limited. Run them in the background (`nohup ... &`), read only the `.md` reports.

## Coding subagents (2026-12-09): the orchestrator also delegates WRITING code
Rules: `docs/subagents/CODING.md`. Roles: 11 code-drafter (edits of known stubs), 13 work-planner (goal -> independent work packages with file ownership), 14 java-coder (new classes/features), 15 native-coder (libc shim/NDK/linker helpers), 16 build-fixer (compiler errors -> corrective edits), 17 backport-porter (Android 10 reference class -> javac-7 dialect), 12 test-writer (self-tests in tests/selftest). Pipeline: plan -> draft -> `apply-drafts` (both trees) -> precheck -> build-fixer (<=3 rounds) -> selftest -> diff-review -> bug-hunt -> corpus --fast -> commit. `scripts/code-pipeline.py` automates apply + precheck + build-fix rounds. Never two packages on the same file; the orchestrator writes docs rows and commits.

## What the rom-agent must still do itself
1. **Verify every finding** against the code (grep the quote; confirm the failing path) before acting. Record false positives with `scripts/subagent fp "pattern: why"` (they are fed back into later prompts). Roughly: stub audits ~80 % real, diff reviews ~20 % real, so use `--facts` to tell the reviewer what is already verified.
2. Write the code (the subagent only sketches), run prechecks/builds, run corpus, decide, commit, export patches, update docs.
3. All policy questions and every flash go to the user. Subagent output never changes policy (maxminsdk 29, nothing above Android 10, SDK_INT 17).
4. Keep Claude tokens low: do not paste big files into the conversation; use `cut -c1-200`, `head`, the `show` command; let background tasks notify instead of polling; no repeated status narration.

## Standing job ideas (use up the free window)
- bug-hunter over every hand-written module (overlay/jbr-compat-src done 2026-12-08; framework hand-written edits; scripts/art/libc-compat C sources; linker changes).
- crash-triager for every failing corpus app after each corpus run (needs traces: `scripts/art/qemu-app-trace.py`).
- compat-researcher on the top libraries (androidx, okhttp, coroutines, exoplayer, glide, compose, SoLoader) to pre-empt API needs.
- stub-auditor again after each stubgen-related change; diff-reviewer on every commit batch; build-log-analyst on every failed build.
- secrets-auditor on `artifacts/publish-export/*` before any GitHub step (the user still has to give the token and the public/private decision).

## Slot scheduling (2026-12-09)
- Bulk `test-writer` jobs run LOW priority: only one of them competes for a free slot at a time (`LOCK.gate`) and none takes a slot while a normal-priority job waits (marker `~/.jbr-subagent.lock.hi.<pid>`). Normal jobs (code-drafter, reviewers, triage) therefore get the next free slot. Processes started before this change (old code) have no markers: kill + requeue them instead of waiting.
- Reasoning watchdog: a stream with no answer text after `reasoning_watchdog` s (default 1500) is aborted and retried (effort ladder) — two `low` test jobs once held both slots for 55 min with 0 answer chars.
- Requeue the bulk test jobs: `/tmp/launch-tests-req.sh` is regenerated from launch-tests*.sh minus finished outputs (see the session transcript if /tmp was wiped: lines `S 12 --bg --effort low --task "Write XTests.java ..." --files ... --out ...`).

## Subagent backend switch (user, 2026-12-13): scripts/subagent + MCP are DEPRECATED (until a new free good model exists)
The SubQuant `subq-savant-1.4` API is free only until about 2026-12-13/14. **After it ends, delegate with Claude Haiku 5.5 subagents at xhigh effort** through the Agent tool (`model: "haiku"`, `effort: "xhigh"` — the user asked for exactly this level), not through `scripts/subagent` / the MCP server. Keep the same roles: paste the role file (docs/subagents/roles/NN-*.md), RULES.md and PROJECT-BRIEF.md into the Agent prompt, give the file list to read, and ask for the same JSON/block output. Haiku has a much smaller context than the 4M-token SubQuant model: chunk big inputs (one source file or log tail per agent), and still VERIFY every finding yourself (fix-verifier role 20 for drafted fixes). The ledger/apply-drafts tooling keeps working if the Haiku answer is saved as a report JSON in docs/subagents/reviews/.

Clarification (user, same day): the SubQuant-based tool (`scripts/subagent`, the `subagent` MCP server, `.mcp.json`) stays in the repo but is deprecated; use Claude Code's built-in Agent tool with Haiku 5.5 as described above. The roles, RULES.md and PROJECT-BRIEF.md remain the prompt material.
