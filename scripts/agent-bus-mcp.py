#!/usr/bin/env python3
"""agent-bus as an MCP server (stdio, newline-delimited JSON-RPC 2.0, no dependencies).

Same mailboxes as scripts/agent-bus (artifacts/agent-bus/<agent>/), so the CLI and the MCP tools interoperate.
Identity comes from the environment: AGENT=claude | gemini (the other one is the default recipient).

Tools:
  bus_send(message, to?)            drop a message into the other agent's inbox
  bus_inbox(mark_read?)             unread mail for me (default: mark it read)
  bus_wait(timeout_s?, notes?)      block (max 55 s per call, repeat the call to keep waiting) until mail arrives or, with notes=true, until
                                    docs/SHARED-NOTES.md changed and was quiet for 60 s; returns the mail / the change notice / "timeout"
Register: Claude Code -> .mcp.json (project), Antigravity -> ~/.gemini/antigravity/mcp_config.json (see docs/HANDOFF.md, "Agent messaging").
"""
import importlib.machinery, importlib.util, json, os, sys, time, io, contextlib

HERE = os.path.dirname(os.path.abspath(__file__))
_l = importlib.machinery.SourceFileLoader("agent_bus", os.path.join(HERE, "agent-bus"))
bus = importlib.util.module_from_spec(importlib.util.spec_from_loader("agent_bus", _l))
_l.exec_module(bus)

ME = os.environ.get("AGENT", "claude")
OTHER = "gemini" if ME == "claude" else "claude"
assert ME in bus.AGENTS, "AGENT must be one of %s" % (bus.AGENTS,)
MAX_WAIT = 55

TOOLS = [
    {"name": "bus_send", "description": "Send a short message (pointer to a SHARED-NOTES entry, 'build done', a question) to the other agent's inbox.",
     "inputSchema": {"type": "object", "properties": {"message": {"type": "string"}, "to": {"type": "string", "description": "claude or gemini; default = the other agent"}}, "required": ["message"]}},
    {"name": "bus_inbox", "description": "Read my unread messages (and mark them read unless mark_read=false).",
     "inputSchema": {"type": "object", "properties": {"mark_read": {"type": "boolean"}}}},
    {"name": "bus_wait", "description": "Wait up to timeout_s (max 55) for mail; with notes=true also wake when docs/SHARED-NOTES.md changes (quiet for 60 s). Call again to keep waiting.",
     "inputSchema": {"type": "object", "properties": {"timeout_s": {"type": "integer"}, "notes": {"type": "boolean"}}}},
]


def capture(fn, *a):
    buf = io.StringIO()
    with contextlib.redirect_stdout(buf):
        r = fn(*a)
    return buf.getvalue().strip(), r


def call(name, args):
    if name == "bus_send":
        out, _ = capture(bus.send, args.get("to") or OTHER, ME, args["message"])
        return out
    if name == "bus_inbox":
        out, n = capture(bus.show, ME, args.get("mark_read", True))
        return out if n else "(no unread mail)"
    if name == "bus_wait":
        t = max(1, min(int(args.get("timeout_s") or MAX_WAIT), MAX_WAIT))
        out, rc = capture(bus.wait, ME, t, bool(args.get("notes")))
        return "timeout: no mail" if rc == 2 else out
    raise ValueError("unknown tool " + name)


def reply(i, result=None, error=None):
    m = {"jsonrpc": "2.0", "id": i}
    if error is not None:
        m["error"] = error
    else:
        m["result"] = result
    sys.stdout.write(json.dumps(m) + "\n")
    sys.stdout.flush()


def main():
    for line in sys.stdin:
        line = line.strip()
        if not line:
            continue
        try:
            msg = json.loads(line)
        except ValueError:
            continue
        m, i = msg.get("method"), msg.get("id")
        if i is None:        # notification (initialized, cancelled, ...): nothing to answer
            continue
        if m == "initialize":
            reply(i, {"protocolVersion": msg.get("params", {}).get("protocolVersion", "2024-11-05"),
                      "capabilities": {"tools": {}}, "serverInfo": {"name": "agent-bus", "version": "1.0"}})
        elif m == "tools/list":
            reply(i, {"tools": TOOLS})
        elif m == "tools/call":
            p = msg.get("params", {})
            try:
                reply(i, {"content": [{"type": "text", "text": call(p.get("name"), p.get("arguments") or {})}]})
            except Exception as e:
                reply(i, {"content": [{"type": "text", "text": "error: %s" % e}], "isError": True})
        elif m == "ping":
            reply(i, {})
        else:
            reply(i, error={"code": -32601, "message": "method not found: %s" % m})


if __name__ == "__main__":
    if "--selftest" in sys.argv:
        os.environ["AGENT"] = "claude"
        assert call("bus_inbox", {"mark_read": False}) is not None
        assert call("bus_wait", {"timeout_s": 1}).startswith("timeout")
        print("selftest ok, me=%s other=%s" % (ME, OTHER))
    else:
        main()
