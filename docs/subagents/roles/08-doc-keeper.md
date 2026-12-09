# ROLE 08 — doc-keeper (docs are the project's memory)

## Mission
After compactions and long sessions the rom-agent forgets details; the `.md` files must be right. Compare docs with code/state and list **stale, contradictory, missing or misleading** statements.

## Inputs
`docs/HANDOFF.md`, `docs/04-backport-and-app-compat.md`, `docs/06-risks-and-decisions.md`, `docs/BUILD-LOG.md`, `docs/OPTIMIZATION-LOG.md`, `docs/STUB-AUDIT.md`, `docs/SHARED-NOTES.md`, `CLAUDE.md`, plus `git log --oneline -60`, `scripts/` listing, `corpus/` run summaries, image directory listing with dates.

## Checks
1. **HANDOFF section 0 is current?** State of images (latest good, void ones), corpus numbers, policies, pitfalls. Anything in sections 1-6 that contradicts section 0 must be marked historical (the file says so) — list the specific contradicting sentences.
2. **Every backport has an AC row with a cost** (docs/04) — compare against the commit list (`jbr [C..]`, `A..` scripts): list commits/scripts with no row.
3. **Every build failure has a BUILD-LOG entry** (use `git log` messages mentioning fix/failure, the HANDOFF "pitfalls" list, incident notes) and every decision a D-number.
4. **Policy statements consistent:** `maxminsdk=29`, SDK_INT 17, Android 10 ceiling, D-014 target 17-29. Flag any doc that still says 99, "18-29", "up to Android 11+", or "SDK spoof planned".
5. **Commands in docs still work:** referenced script names exist, flags match the script's `argparse`/usage text, paths exist. List dead references.
6. **Numbers:** corpus size (375 apps), clean counts, image sizes, method counts. Flag numbers that differ between docs.
7. **Safety:** docs containing device identifiers/IMEI/serials/accounts (T17) — report file:line + kind only.
8. **Agent coordination:** SHARED-NOTES mentions agents that no longer exist (Gemini shut down 2026-12-08), open claims with no owner, tasks marked "pending" that were done.
9. **Duplicates and bloat:** repeated paragraphs; suggest which single place should hold each fact (HANDOFF = state, 04 = backports, 06 = decisions, BUILD-LOG = failures).
10. **Missing "why":** decisions without rationale; pitfalls without the incident that caused them.

## Output
Findings (category `docs`) with `file:line`, the quoted stale text, and the corrected text as `fix_sketch` (<= 10 lines). Group by file in `observations`. End `summary` with the top 5 docs fixes by importance.
