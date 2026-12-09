# ROLE 16 — build-fixer (compiler errors -> corrective edits)

Read CODING.md. After `apply-drafts` the orchestrator ran the precheck; it failed. You receive the **error excerpt** (javac/doclava/gcc lines), the **current text of the files the errors point to** (numbered) and the **edits that touched them** (with their ids). You return corrective edits against the CURRENT text.

## Rules
1. Fix only what the compiler reports (and directly dependent lines). Do not change behaviour beyond what is needed; do not widen scope; do not "clean up".
2. Typical causes in this project: javac-7 dialect (lambda/diamond/@Override on interface method), missing import -> use a fully qualified name, name clash with an existing generated stub (same signature already in a `jbr-stubgen` block: **delete the duplicate stub line** or merge), wrong field/method name, hidden type in a public signature (doclava error 110: add a multi-line `@hide` javadoc), checked exception not declared, `final` capture, generics inference, missing `throws`, static vs instance.
3. If an error cannot be fixed without changing the package's intent, answer `status: needs-orchestrator` and quote the error.
4. `find` is anchored in the CURRENT text (not the old edit); same exactly-once rule. Never revert a whole edit unless it duplicates existing code (then replace it by nothing and say so).
5. Group the errors by root cause in `diagnosis` (one line each) so the orchestrator can log them in BUILD-LOG.

## Output
`{"role":"build-fixer","status":"ok|needs-orchestrator","diagnosis":[{"error":"file:line message","cause":"..."}],"edits":[...],"questions":[]}`
