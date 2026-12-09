#!/usr/bin/env python3
"""subagent as an MCP server (stdio, newline-delimited JSON-RPC 2.0, no dependencies) so Claude Code can delegate reading/auditing/triage with ONE tool call.
Same engine, registry and ledger as scripts/subagent (the CLI): jobs run detached, results are written to docs/subagents/reviews/.
Tools:
  subagent_run(role, task, preset?|files?|dir?|ext?|commit?|diff?|log?, facts?, effort?, chunk?, wait_s?)  start a job, returns job_id (wait_s<=50 waits for a quick result)
  subagent_wait(job_id, timeout_s?)      wait up to 50 s; returns the status, or the report when the job is done
  subagent_result(job_id, max_chars?)    the readable report of a finished job
  subagent_jobs(n?)                      recent jobs and their state
  subagent_ledger(all?)                  findings still open across all reports (ranked)
  subagent_mark(ref, status, note?)      REPORT#ID -> fixed|fp|wontfix|later|open  (fp also feeds the false-positive memory)
  subagent_fp(text)                      remember a false-positive pattern
  subagent_presets()                     named context sets
  subagent_usage()                       token/time totals
Never prints the API key. Register: Claude Code -> .mcp.json (project). See docs/subagents/ORCHESTRATION.md."""
import importlib.machinery, importlib.util, json, os, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
_l = importlib.machinery.SourceFileLoader("subagent_cli", os.path.join(HERE, "subagent"))
sa = importlib.util.module_from_spec(importlib.util.spec_from_loader("subagent_cli", _l)); _l.exec_module(sa)
MAXW = 50
TOOLS = [
    {"name": "subagent_run", "description": "Delegate a reading/auditing job to the cheap 4M-context subagent. role: 01 diff-reviewer, 02 crash-triager, 03 stub-auditor, 04 api-gap-planner, 05 build-log-analyst, 06 secrets-auditor, 07 compat-researcher, 08 doc-keeper, 10 bug-hunter. Give a preset (overlay-compat, framework-handwritten, framework-stub-digest, libcore-stubs, native, tooling, docs, api-gap) or files/dir/ext, or commit='REPO_DIR SHA' (diff + changed files). Returns a job_id immediately; use subagent_wait/subagent_result. Findings land in the ledger.",
     "inputSchema": {"type": "object", "required": ["role", "task"], "properties": {"role": {"type": "string"}, "task": {"type": "string"}, "preset": {"type": "string"}, "files": {"type": "array", "items": {"type": "string"}}, "dir": {"type": "array", "items": {"type": "string"}}, "ext": {"type": "string"}, "commit": {"type": "string"}, "diff": {"type": "string"}, "log": {"type": "string"}, "facts": {"type": "string", "description": "facts the rom-agent verified (e.g. precheck passed)"}, "effort": {"type": "string", "enum": ["max", "high", "medium", "low"]}, "chunk": {"type": "integer"}, "allow_entropy": {"type": "boolean", "description": "skip the secret-like-token guard when it flags source code"}, "wait_s": {"type": "integer"}}}},
    {"name": "subagent_wait", "description": "Wait (max 50 s per call; call again to keep waiting) for a job; returns the report when done.", "inputSchema": {"type": "object", "required": ["job_id"], "properties": {"job_id": {"type": "string"}, "timeout_s": {"type": "integer"}, "max_chars": {"type": "integer"}}}},
    {"name": "subagent_result", "description": "Readable report of a finished job.", "inputSchema": {"type": "object", "required": ["job_id"], "properties": {"job_id": {"type": "string"}, "max_chars": {"type": "integer"}}}},
    {"name": "subagent_jobs", "description": "Recent jobs with status.", "inputSchema": {"type": "object", "properties": {"n": {"type": "integer"}}}},
    {"name": "subagent_ledger", "description": "Open findings across all reports, most severe first (all=true includes closed ones).", "inputSchema": {"type": "object", "properties": {"all": {"type": "boolean"}}}},
    {"name": "subagent_mark", "description": "Close/mark a finding: ref = REPORTNAME#FINDINGID; status fixed|fp|wontfix|later|open; a note on fp is added to the false-positive memory.", "inputSchema": {"type": "object", "required": ["ref", "status"], "properties": {"ref": {"type": "string"}, "status": {"type": "string"}, "note": {"type": "string"}}}},
    {"name": "subagent_fp", "description": "Remember a false-positive pattern for later prompts.", "inputSchema": {"type": "object", "required": ["text"], "properties": {"text": {"type": "string"}}}},
    {"name": "subagent_presets", "description": "Named context sets and their sizes.", "inputSchema": {"type": "object", "properties": {}}},
    {"name": "subagent_usage", "description": "Token/time totals of all jobs.", "inputSchema": {"type": "object", "properties": {}}},
]

def cli(*args, timeout=600):
    p = subprocess.run([sys.executable, os.path.join(HERE, "subagent")] + list(args), capture_output=True, text=True, timeout=timeout, cwd=os.path.dirname(HERE))
    return (p.stdout + (("\n" + p.stderr.strip()) if p.returncode else "")).strip()

def report_text(m, max_chars):
    if m.get("status") != "done": return "job %s: %s%s" % (m["id"], m["status"], (" - " + m["error"]) if m.get("error") else "")
    t = sa.to_md(json.load(open(m["out"])))
    return t if len(t) <= max_chars else t[:max_chars] + "\n...(truncated; full report: %s)" % os.path.relpath(m["out"], sa.R)

def call(name, a):
    if name == "subagent_run":
        argv = ["run", a["role"], "--task", a["task"], "--bg"]
        for k, f in (("files", "--files"), ("dir", "--dir")):
            if a.get(k): argv += [f] + list(a[k])
        for k in ("ext", "preset", "commit", "diff", "log", "facts", "effort", "chunk"):
            if a.get(k) is not None: argv += ["--" + k, str(a[k])]
        if a.get("allow_entropy"): argv.append("--allow-entropy")
        out = cli(*argv)
        try: jid = json.loads(out.split("\n")[-1])["job_id"]
        except Exception: return "could not start the job: " + out[-600:]
        w = min(int(a.get("wait_s") or 0), MAXW)
        if w:
            m = sa.job_wait(jid, w)
            if m and m.get("status") not in ("queued", "running"): return report_text(m, 12000)
        return "started job %s (role %s). Next: subagent_wait / subagent_result." % (jid, a["role"])
    if name == "subagent_wait":
        m = sa.job_wait(a["job_id"], min(int(a.get("timeout_s") or MAXW), MAXW))
        if m is None: return "no such job"
        if m.get("status") in ("queued", "running"): return "job %s still %s (started %s). Call subagent_wait again." % (m["id"], m["status"], m.get("started"))
        return report_text(m, int(a.get("max_chars") or 12000))
    if name == "subagent_result":
        m = sa.job_get(a["job_id"]); return report_text(m, int(a.get("max_chars") or 12000)) if m else "no such job"
    if name == "subagent_jobs": return cli("jobs", "-n", str(a.get("n") or 15)) or "(no jobs)"
    if name == "subagent_ledger": return sa.ledger_text(not a.get("all"))
    if name == "subagent_mark": return cli("mark", a["ref"], a["status"], *([a["note"]] if a.get("note") else []))
    if name == "subagent_fp": return cli("fp", a["text"])
    if name == "subagent_presets": return cli("presets")
    if name == "subagent_usage": return cli("usage")
    raise ValueError("unknown tool " + name)

def reply(i, result=None, error=None):
    m = {"jsonrpc": "2.0", "id": i}
    if error is not None: m["error"] = error
    else: m["result"] = result
    sys.stdout.write(json.dumps(m) + "\n"); sys.stdout.flush()

def main():
    for line in sys.stdin:
        line = line.strip()
        if not line: continue
        try: msg = json.loads(line)
        except ValueError: continue
        m, i = msg.get("method"), msg.get("id")
        if i is None: continue
        if m == "initialize":
            reply(i, {"protocolVersion": msg.get("params", {}).get("protocolVersion", "2024-11-05"), "capabilities": {"tools": {}}, "serverInfo": {"name": "subagent", "version": "1.0"}})
        elif m == "tools/list": reply(i, {"tools": TOOLS})
        elif m == "tools/call":
            p = msg.get("params", {})
            try: reply(i, {"content": [{"type": "text", "text": call(p.get("name"), p.get("arguments") or {})}]})
            except Exception as e: reply(i, {"content": [{"type": "text", "text": "error: %s" % e}], "isError": True})
        elif m == "ping": reply(i, {})
        else: reply(i, error={"code": -32601, "message": "method not found: %s" % m})

if __name__ == "__main__":
    if "--selftest" in sys.argv:
        assert "overlay-compat" in call("subagent_presets", {})
        assert call("subagent_jobs", {"n": 3}) is not None and "open" not in call("subagent_wait", {"job_id": "nonexistent-job"})[:0]
        assert call("subagent_wait", {"job_id": "nonexistent-job"}) == "no such job"
        assert call("subagent_ledger", {"all": True}) is not None
        print("selftest ok, tools:", ", ".join(t["name"] for t in TOOLS))
    else: main()
