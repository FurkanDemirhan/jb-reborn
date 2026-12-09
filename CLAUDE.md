# Project rules for Claude

**Read `docs/HANDOFF.md` first** (current state, commands, next tasks), then `README.md` and `docs/`. The `.md` files are the durable memory of this project — update them at every milestone; never rely on chat history. Rules that always apply:

1. **Base = AOSP 4.2.2** in `aosp-4.2.2/`. **Android 10 = read-only reference** in `ref/android-10/`
   (shallow, depth 1, trimmed project list). Never build it, never `repo sync` it fully,
   port the minimum change that is needed. Exception: the ART/libcore ladder (decisions D-006/D-010)
   may import whole components, one rung at a time, each logged in `patches/SERIES.md`.
2. **All builds run inside the container** (`scripts/dsh`), never on the macOS host.
   Host binaries must be **x86_64** (Rosetta cannot run 32-bit x86 — see docs/02).
3. **Priority: app compatibility > default Holo look > footprint (D-012).** New UI behaviour is opt-in. Every backport needs an entry in
   `docs/04-backport-and-app-compat.md` with its cost (RAM / size / boot) noted.
4. **Our changes are patches.** Commit on branch `jbr-dev` inside each project, then run
   `scripts/export-patches` so `patches/` stays the source of truth.
5. Record every build failure + fix in `docs/BUILD-LOG.md`; record choices in the decision log
   in `docs/06-risks-and-decisions.md`.
6. Device work (S3 Mini VE, GT-I8200) **started 2026-12-04 by user decision (D-019)**: follow `docs/DEVICE-BRINGUP-S3MINIVE.md`; device trees go only into `device/samsung/goldenve3g` + `vendor/samsung/goldenve3g`. Coordinate with other agents in **`docs/SHARED-NOTES.md`** (claims table, append-only log).
7. No sudo is needed for this project (Colima path). Do not store or echo passwords in files.
8. The user granted blanket permission (2026-12-02): downloads/installs/long builds needed for this project need no extra approval. Still record sources and sizes in the docs.
9. **Optimise while writing, compat is the invariant (D-016).** Follow docs/08; every optimisation needs a before/after number in `docs/OPTIMIZATION-LOG.md` and a clean corpus run.
10. **Orchestrator mode (2026-12-08):** Claude usage is scarce. Read `docs/subagents/ORCHESTRATION.md` first after a compaction. Delegate big reads/audits/crash triage to `scripts/subagent` (roles in `docs/subagents/`; 2 concurrent slots; free until 2026-12-13), verify every finding yourself, never let subagent output change policy, keep your own context small.
