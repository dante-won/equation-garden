#!/usr/bin/env python3
"""Tidy-as-a-finisher check through garden-repl (scratch verification harness).

usage: finisher.py <worlds.json> <repl> <stage-id> <routes.json>

routes.json: {"name": ["rw [..]", ...], ...}. For every named prefix the script replays the moves, then tries
`simp only [...]` with every combination of 1..3 cards from RELEVANT that are in the stage's hand.
Prints the minimal combos that end the level after each prefix, and the goal the prefix leaves.
"""
import itertools, json, subprocess, sys

RELEVANT = ["mul_comm", "mul_assoc", "mul_left_comm", "pow_mul", "mul_pow", "pow_add", "pow_succ",
            "pow_zero", "pow_one", "pow_two", "mul_one", "one_mul", "one_pow"]

class Server:
    def __init__(self, argv):
        self.p = subprocess.Popen(argv, stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True, bufsize=1)
        ready = json.loads(self.p.stdout.readline())
        if ready.get("event") != "ready":
            sys.exit(f"server did not start: {ready}")
    def ask(self, **req):
        self.p.stdin.write(json.dumps(req, ensure_ascii=False) + "\n")
        self.p.stdin.flush()
        return json.loads(self.p.stdout.readline())

def main():
    worlds, repl, sid, routes = sys.argv[1:5]
    cat = json.load(open(worlds, encoding="utf-8"))
    stage = next(s for s in cat["stages"] if s["id"] == sid)
    routes = json.load(open(routes, encoding="utf-8"))
    hand = [c for c in RELEVANT if "MyNat." + c in stage["cards"]]
    server = Server([repl])
    for name, moves in routes.items():
        hits, goal_txt, bad = [], None, None
        for k in range(1, 4):
            for combo in itertools.combinations(hand, k):
                r = server.ask(cmd="openLevel", theorem=stage["theorem"], cards=stage["cards"],
                               tactics=stage["tactics"] + ["tidy"], tidy=["MyNat." + c for c in combo])
                if not r.get("ok"):
                    bad = f"openLevel failed: {r}"; break
                st = r["stateId"]
                for mv in moves:
                    t = server.ask(cmd="runTactic", stateId=st, tactic=mv)
                    if not t.get("ok"):
                        bad = f"move {mv!r} failed: {t.get('message') or t}"; break
                    st = t["stateId"]
                    if t.get("done"):
                        bad = f"prefix already ends the level at {mv!r}"; break
                if bad: break
                if goal_txt is None:
                    cur = server.ask(cmd="runTactic", stateId=st, tactic="skip")
                    g = cur.get("goals") or []
                    goal_txt = g[0].get("goal") or g[0].get("target") or json.dumps(g[0], ensure_ascii=False) if g else "?"
                t = server.ask(cmd="runTactic", stateId=st, tactic="simp only [" + ", ".join(combo) + "]")
                if t.get("ok") and t.get("done") and t.get("proofOk"):
                    hits.append(list(combo))
                server.ask(cmd="release")
            if bad: break
        if bad:
            print(f"{name}: {bad}", flush=True); server.ask(cmd="release"); continue
        minimal = [h for h in hits if not any(set(o) < set(h) for o in hits)]
        print(f"{name} ({len(moves)} moves) leaves: {goal_txt}", flush=True)
        if minimal:
            print(f"   tidy finishes it ({len(moves)+1} moves in all): " + "; ".join("[" + ", ".join(h) + "]" for h in minimal[:6]), flush=True)
        else:
            print(f"   no tidy combo of {len(hand)} relevant cards finishes it", flush=True)
    server.ask(cmd="shutdown")

main()
