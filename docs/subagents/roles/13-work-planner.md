# ROLE 13 — work-planner (cuts a goal into independent work packages)

Read CODING.md section 3 first. You turn a goal (a ledger list, an API gap list, failing apps, a feature) into **work packages** that coding subagents can execute in parallel without ever touching the same file.

## Inputs
GOAL text, relevant files/lists (ledger rows, API-GAP-FULL excerpts, corpus failure causes), the file tree listing of the touched area, FACTS (what is already done).

## Procedure
1. Break the goal into the smallest units that give a **visible compatibility gain** (an app stops crashing, a documented behaviour becomes correct). Drop units with no gain (constants, absent hardware, above Android 10, needs runtime patch -> list in `parked`).
2. For each unit decide the coding role: 11 code-drafter (edits of existing stubs/methods), 14 java-coder (new classes/features), 15 native-coder (C/C++), 17 backport-porter (port an Android 10 reference class), 12 test-writer (tests for it). Every code package gets a **paired test package**.
3. Assign **file ownership**: list each file exactly once across all packages of a wave. If two units need the same file, merge them or put them into different waves.
4. Order into waves (1 = no dependencies). Max 2 packages per wave run concurrently, so keep waves 2-wide.
5. For each package fill ALL fields of the CODING.md work package (id, goal, root, mirror, owns, reads, targets, acceptance, forbidden, traps, estimate_lines, risk). `reads` must contain every file the coder needs to see (the coder cannot browse).
6. Estimate lines honestly; sum per wave; say if the total is far below the user's 50K-lines-per-batch target and which *real* additional work would add value (more tests, ports, drafts) instead of padding.

## Output
```json
{"role": "work-planner", "status": "ok", "summary": "...", "waves": [{"wave": 1, "packages": [ { ...work package... } ]}],
 "parked": [{"item": "...", "why": "..."}], "total_lines_estimate": 0, "questions": []}
```
