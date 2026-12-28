#!/usr/bin/env python3
"""Looks for proofs shorter than par.

usage: par_search.py [--stage ID]… [--seconds N] [--worlds export/worlds.json]
                     <server command and its arguments>

For every stage in worlds.json it searches breadth-first, through garden-server,
for a proof with fewer moves than `par`. The moves it tries are the ones the
cards allow:

  rfl
  induction x                  for every number on screen (when the card is unlocked)
  rw [c]  rw [← c]             for every card in hand and every hypothesis
  nth_rw i [c]  nth_rw i [← c] for i = 1..3
  rw [c x y]  rw [← c x y]     with every choice of on-screen numbers as arguments

It does not try compound arguments such as `add_comm (a + b) c`, so "none found"
means "none among these moves". A stage that runs out of time is reported as cut off.
Exit status is 1 when a shorter proof exists.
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


def arity(server, card):
    r = server.ask(cmd="openLevel", theorem=card)
    n = len(r["goals"][0]["hyps"]) if r.get("ok") else 0
    server.ask(cmd="release", stateIds=[r["stateId"]] if r.get("ok") else [])
    return n


def moves_for(goal, stage, arities):
    numbers = [h["name"] for h in goal["hyps"] if h["type"] == "MyNat"]
    hyps = [h["name"] for h in goal["hyps"] if h["type"] != "MyNat"]
    out = []
    if "rfl" in stage["tactics"]:
        out.append("rfl")
    if "induction" in stage["tactics"]:
        out += [f"induction {x}" for x in numbers]
    if "rw" in stage["tactics"]:
        rules = [(h, 0) for h in hyps] + [(c.split(".", 1)[1], arities[c]) for c in stage["cards"]]
        for name, n in rules:
            for arrow in ("", "← "):
                out.append(f"rw [{arrow}{name}]")
                out += [f"nth_rw {i} [{arrow}{name}]" for i in (1, 2, 3)]
                if n:
                    for args in itertools.product(numbers, repeat=n):
                        out.append(f"rw [{arrow}{name} {' '.join(args)}]")
    return out


def search(server, stage, arities, seconds):
    """Returns (shorter proof or None, exhausted?, states seen)."""
    start = time.time()
    r = server.ask(cmd="openLevel", theorem=stage["theorem"])
    frontier = [(r["stateId"], r["goals"], [])]
    seen = {json.dumps(r["goals"], ensure_ascii=False, sort_keys=True)}
    for depth in range(1, stage["par"]):
        nxt = []
        for sid, goals, path in frontier:
            for tac in moves_for(goals[0], stage, arities):
                if time.time() - start > seconds:
                    server.ask(cmd="release")
                    return None, False, len(seen)
                r = server.ask(cmd="runTactic", stateId=sid, tactic=tac)
                if not r.get("ok"):
                    continue
                if r.get("done"):
                    if r.get("proofOk"):
                        server.ask(cmd="release")
                        return path + [tac], True, len(seen)
                    continue
                key = json.dumps(r["goals"], ensure_ascii=False, sort_keys=True)
                if key in seen or len(key) > 4 * len(json.dumps(frontier[0][1])) + 2000:
                    server.ask(cmd="release", stateIds=[r["stateId"]])
                    continue
                seen.add(key)
                if depth < stage["par"] - 1:
                    nxt.append((r["stateId"], r["goals"], path + [tac]))
        frontier = nxt
    server.ask(cmd="release")
    return None, True, len(seen)


def main():
    args = sys.argv[1:]
    only, seconds, worlds = [], 60, "export/worlds.json"
    while args and args[0].startswith("--"):
        if args[0] == "--stage":
            only.append(args[1])
        elif args[0] == "--seconds":
            seconds = float(args[1])
        elif args[0] == "--worlds":
            worlds = args[1]
        else:
            sys.exit(__doc__)
        args = args[2:]
    if not args:
        sys.exit(__doc__)
    with open(worlds, encoding="utf-8") as fh:
        catalog = json.load(fh)
    server = Server(args)
    arities = {c["id"]: arity(server, c["id"]) for c in catalog["cards"] if c["kind"] in ("seed", "theorem")}
    shorter = 0
    for stage in catalog["stages"]:
        if only and stage["id"] not in only:
            continue
        proof, exhausted, states = search(server, stage, arities, seconds)
        if proof:
            shorter += 1
            print(f"{stage['id']}: par {stage['par']}, SHORTER proof with {len(proof)} moves: {'; '.join(proof)}")
        elif exhausted:
            print(f"{stage['id']}: par {stage['par']}, no shorter proof ({states} states searched)")
        else:
            print(f"{stage['id']}: par {stage['par']}, cut off after {seconds:.0f} s ({states} states searched, none shorter so far)")
    server.ask(cmd="shutdown")
    sys.exit(1 if shorter else 0)


main()
