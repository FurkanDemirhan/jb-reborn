# Output schemas (the runner validates these; anything else is `needs-manual-read`)

All outputs are ONE JSON object, no text before or after. Common header:
```json
{
  "role": "diff-reviewer",
  "status": "ok | needs-user | insufficient-context",
  "summary": "one or two sentences",
  "coverage": {"files_read": 12, "lines_read": 8400, "not_covered": ["callee X not supplied"]},
  "needs-user": [ {"kind": "secret | policy | destructive | data-loss", "where": "file:line", "why": "..."} ],
  "findings": [],
  "observations": ["<= 1 line each"],
  "questions": ["what the rom-agent should check or supply"],
  "needs": ["file:lines you would need to be sure"]
}
```

## Finding (roles 01, 03, 05, 06, 08)
```json
{
  "id": "F1",
  "severity": "blocker | important | minor",
  "category": "compile | runtime | boot | policy | mirror | docs | stub | secret | build | perf | test-gap | prompt-injection",
  "trap": "T1..T17 or null",
  "file": "frameworks/base/core/java/android/net/NetworkRequest.java",
  "line": 37,
  "snippet": "exact quoted text, <= 300 chars",
  "fact": "what the code does (quoted/derived)",
  "inference": "what that causes",
  "guess": "optional, clearly speculative",
  "why": "<= 3 sentences",
  "impact": "who/what breaks (apps, boot, build); numbers if known",
  "confidence": 0.0,
  "fix_sketch": "<= 40 lines or null",
  "verify": "how the rom-agent can confirm in <= 2 commands (grep/compile/trace)"
}
```

## Triage report (role 02, crash-triager)
```json
{
  "role": "crash-triager", "status": "ok", "summary": "...",
  "app": "org.fossify.filemanager", "version": "…",
  "classification": "rom-bug | api-gap | policy-blocked | harness | qemu-limit | app-bug | unknown",
  "root_cause": {"fact": "...", "inference": "...", "confidence": 0.0},
  "evidence": [ {"source": "logcat | jadx:<class> | corpus-json", "location": "…", "snippet": "…"} ],
  "missing_api": [ {"class": "android.x.Y", "member": "name(params)", "api_level": 26, "exists_in_tree": "yes | no | unsure"} ],
  "suggested_fix": {"where": "file or module", "sketch": "<= 40 lines", "risk": "…"},
  "alternatives": ["other plausible causes, ranked"],
  "needs": ["…"], "coverage": {…}
}
```

## API plan (role 04, api-gap-planner)
```json
{
  "role": "api-gap-planner", "status": "ok", "summary": "...",
  "batches": [
    {"name": "net-callbacks", "value": "high | medium | low", "apps_affected_estimate": 12, "risk": "low | medium | high",
     "items": [ {"member": "android.net.X#y(int)", "kind": "real | benign-default | skip",
                 "reason": "pure function | hardware absent | needs runtime patch | above-Android-10 | footprint",
                 "sketch": "<= 40 lines", "traps": ["T2","T4"], "where": "file", "mirror": ["aosp-4.2.2","aosp-art"]} ],
     "lines_estimate": 600}
  ],
  "skipped": [ {"member": "…", "why": "…"} ]
}
```

## Research report (role 07, compat-researcher)
```json
{
  "role": "compat-researcher", "status": "ok", "summary": "...",
  "subject": "library or app id",
  "needs": [ {"api": "android.x.Y#z", "level": 24, "how_used": "…", "guarded_by_sdk_check": true, "fatal_if_missing": true, "evidence": "class:method"} ],
  "internals_dependency": [ "reads ART internals / Unsafe offsets / hidden API reflection ..." ],
  "policy_blocks": [ "checks SDK_INT >= 21 at class init ..." ],
  "recommendations": [ {"action": "implement | benign-stub | wontfix | ask-user", "target": "…", "why": "…"} ]
}
```

## Drafts (role 11, code-drafter)
```json
{"role": "code-drafter", "status": "ok", "summary": "...",
 "edits": [{"id": "E1", "file": "rel/path.java", "group": "name", "find": "exact existing text, once in the file", "replace": "new text", "why": "...", "risk": "low", "api": 29}],
 "new_files": [{"path": "rel/path.java", "content": "...", "why": "..."}],
 "skipped": [{"target": "Class#member", "why": "..."}], "questions": ["..."], "coverage": {"files_read": 0, "targets": 0, "edited": 0}}
```
Applied by `scripts/subagent apply-drafts REPORT.json --root aosp-4.2.2/frameworks/base` (exact-match, exactly-once; dry run first; the rom-agent compiles with the precheck and fixes or drops failing edits).

## Work package / plan (roles 13-17; full definition in CODING.md section 3)
Planner output: `{"role":"work-planner","status":"ok","waves":[{"wave":1,"packages":[{id,title,goal,root,mirror,owns,reads,targets,acceptance,forbidden,traps,estimate_lines,risk,role}]}],"parked":[{item,why}],"total_lines_estimate":N,"questions":[]}`.
Coder output (11/14/15/17): drafts schema + `manifest` (touched_files, new_classes, list_file_lines, docs04_row, ported_from, dropped, fallbacks) + `tests` (behaviours for the paired test package) [+ `symbols`, `abi_notes` for native].
Build-fixer output: `{"role":"build-fixer","status":"ok|needs-orchestrator","diagnosis":[{error,cause}],"edits":[...],"questions":[]}`.
