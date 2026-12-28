import json, subprocess, sys
# usage: step_peek.py <garden-repl> <theorem> <tactic>...   prints the goal the server shows after each move
repl = sys.argv[1]
p = subprocess.Popen([repl], stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True, encoding="utf-8")
def ask(req):
    p.stdin.write(json.dumps(req, ensure_ascii=False) + "\n"); p.stdin.flush()
    while True:
        r = json.loads(p.stdout.readline())
        if r.get("event") == "ready": continue
        return r
r = ask({"cmd": "openLevel", "id": 0, "theorem": sys.argv[2]})
print("open:", r["goals"][0]["target"])
sid = r["stateId"]
for i, t in enumerate(sys.argv[3:]):
    r = ask({"cmd": "runTactic", "id": i + 1, "stateId": sid, "tactic": t})
    if not r.get("ok"):
        print(t, "->", r.get("error")); break
    sid = r["stateId"]
    g = r["goals"][0] if r["goals"] else None
    print(t, "->", g and g["target"], "|", g and [h["name"] + " : " + h["type"] for h in g["hyps"] if h["name"].startswith("h")], "| witness" if g and "witness" in g else "")
ask({"cmd": "shutdown"})
