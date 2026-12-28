#!/usr/bin/env python3
"""Stage analysis through garden-repl (scratch verification harness).

usage: analyze.py <worlds.json> <repl> [--stage ID]... [--tidy] [--greedy] [--max-combo N]

--tidy    for every stage: try `simp only [...]` as the first move with every combination of
          1..N equation cards from the hand (N = --max-combo, default 3). Lists the combos that end the level.
--greedy  the "tap the first lit card" bot: rfl if it closes, else the first hypothesis/card
          whose `rw` changes the goal. Model `induction` lines are given to the bot for free.
"""
import itertools, json, subprocess, sys, time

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

def short(n): return n.split(".", 1)[1] if n.startswith("MyNat.") else n

def tidy_check(server, stage, eq_cards, max_combo, focus=None):
    hits = []
    hand = [c for c in stage["cards"] if c in eq_cards]
    tried = 0
    for k in range(1, max_combo + 1):
        for combo in itertools.combinations(hand, k):
            if focus and not any(f in combo for f in focus):
                continue
            r = server.ask(cmd="openLevel", theorem=stage["theorem"], cards=stage["cards"],
                           tactics=stage["tactics"] + ["tidy"], tidy=list(combo))
            if not r.get("ok"):
                continue
            tried += 1
            t = server.ask(cmd="runTactic", stateId=r["stateId"],
                           tactic="simp only [" + ", ".join(short(c) for c in combo) + "]")
            if t.get("ok") and t.get("done") and t.get("proofOk"):
                hits.append([short(c) for c in combo])
            server.ask(cmd="release")
    # keep only minimal combos
    minimal = [h for h in hits if not any(set(o) < set(h) for o in hits)]
    return minimal, tried

def greedy(server, stage, order="first", limit=None):
    limit = limit or stage["par"] * 2 + 2
    r = server.ask(cmd="openLevel", theorem=stage["theorem"], cards=stage["cards"], tactics=stage["tactics"])
    sid, path = r["stateId"], []
    model = list(stage["solution"])
    seen = set()
    while len(path) < limit:
        # free induction lines from the model, when the model is at one
        # try rfl
        t = server.ask(cmd="runTactic", stateId=sid, tactic="rfl")
        if t.get("ok"):
            path.append("rfl"); sid = t["stateId"]
            if t.get("done"):
                return path, bool(t.get("proofOk"))
            continue
        st = server.ask(cmd="applicableCards", stateId=sid)
        cards = [short(c) for c in st.get("cards", [])]
        # goal + hyps
        cur = server.ask(cmd="runTactic", stateId=sid, tactic="skip")
        goal = cur["goals"][0] if cur.get("ok") else None
        hyps = [h["name"] for h in goal["hyps"] if h["type"] != "MyNat"] if goal else []
        key = json.dumps(cur.get("goals"), ensure_ascii=False, sort_keys=True)
        if not path and any(l.startswith("induction") for l in model):
            ind = next(l for l in model if l.startswith("induction"))
            t = server.ask(cmd="runTactic", stateId=sid, tactic=ind)
            path.append(ind); sid = t["stateId"]; continue
        cands = hyps + cards
        if order == "last":
            cands = hyps + cards[::-1]
        moved = False
        for c in cands:
            t = server.ask(cmd="runTactic", stateId=sid, tactic=f"rw [{c}]")
            if t.get("ok"):
                k2 = json.dumps(t.get("goals"), ensure_ascii=False, sort_keys=True)
                if k2 == key or k2 in seen:
                    continue
                seen.add(key)
                path.append(f"rw [{c}]"); sid = t["stateId"]; moved = True
                break
        if not moved:
            return path, False
    return path, False

def main():
    args = sys.argv[1:]
    worlds, repl = args[0], args[1]
    only, do_tidy, do_greedy, max_combo, focus = [], False, False, 3, []
    i = 2
    while i < len(args):
        if args[i] == "--stage": only.append(args[i+1]); i += 2
        elif args[i] == "--prefix": only.append(args[i+1] + "*"); i += 2
        elif args[i] == "--tidy": do_tidy = True; i += 1
        elif args[i] == "--greedy": do_greedy = True; i += 1
        elif args[i] == "--max-combo": max_combo = int(args[i+1]); i += 2
        elif args[i] == "--focus": focus.append("MyNat." + args[i+1]); i += 2
        else: sys.exit(__doc__)
    cat = json.load(open(worlds, encoding="utf-8"))
    eq_cards = {c["id"] for c in cat["cards"] if c.get("rewritable")}
    server = Server([repl])
    for stage in cat["stages"]:
        if only and not any(stage["id"] == o or (o.endswith("*") and stage["id"].startswith(o[:-1])) for o in only):
            continue
        line = f'{stage["id"]:8} par {stage["par"]:2} {stage["kind"]:9}'
        if do_tidy:
            t0 = time.time()
            hits, tried = tidy_check(server, stage, eq_cards, max_combo, focus or None)
            line += f' | tidy one-shot: {len(hits)} minimal combos of {tried} ({time.time()-t0:.0f}s)'
            if hits:
                line += " e.g. " + "; ".join("[" + ", ".join(h) + "]" for h in hits[:4])
        if do_greedy:
            for order in ("first", "last"):
                path, ok = greedy(server, stage, order)
                verdict = ("SOLVED in %d" % len(path)) if ok else ("stuck after %d" % len(path))
                line += f' | greedy-{order}: {verdict}'
                if ok and len(path) <= stage["par"]:
                    line += " (WITHIN PAR)"
        print(line, flush=True)
    server.ask(cmd="shutdown")

main()
