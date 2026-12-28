#!/usr/bin/env python3
"""Level audit for the stages that work on hypotheses, searched in the real engine.

usage: engine_audit.py [--worlds export/worlds.json] [--stage ID]… [--world ID]…
                       [--seconds N] [--out DIR] [--no-tidy]
                       -- <server command and its arguments>

`level_audit.py` searches in a Python model of the rewriting moves and marks the
stages of the forest as outside the model: `exact`, `intro`, `apply`, `apply … at`
and `rw … at` are not in it. This tool asks the server instead. `applicableCards`
with `all:true` lists every move the cards can make on the first goal

  rfl   induction x   cases x   intro   contradiction   exact h   apply c   apply c at h
  rw [c]   rw [← c]   rw [c] at h   rw [← c] at h        (c: a card or a hypothesis)

and the search is a breadth-first walk over the positions those moves reach, each
move run by the server. So every number in the report is the engine's own.

Picking one place is searched too, the way the app offers it. For every `rw` line
with a card the server lists, the tool matches the card against the goal (or the
hypothesis after `at`) and adds `rw [c a b]` for every expression the card fits and
`nth_rw k [c a b]` when that expression stands in more than one place. A card whose
pattern is a bare blank (`← add_zero`) fits every number in the formula.
Not searched: lines typed by hand.

Without --stage and --world it audits every stage level_audit.py cannot model
(a move of the model solution is not `rfl`, `induction x`, `rw [...]` or `nth_rw`).

For every stage it reports

 1. par        The fewest moves that finish the stage, and how many different
               shortest proofs there are. The search goes as deep as `par`.
 2. branching  At every position of the model solution: how many moves there
               are, how many of them light up with the first hint, and how many
               still finish within par.
 3. bots       Whether a bot that always plays the first lit move finishes within
               par (`rfl` and the `induction` line of the model are free).
 4. tidy       Which 「정돈」 loadouts close a goal along the model solution.

Exit status: 0 normally, 1 when the model solution does not replay or a search
ran out of time, 2 on bad usage.
"""
import argparse, itertools, json, os, re, subprocess, sys, time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import level_audit as model

RW_LINE = re.compile(r"^rw \[(← )?([A-Za-z_][A-Za-z_0-9.']*)\]( at ([A-Za-z_][A-Za-z_0-9.'✝]*))?$")


def card_patterns(cards):
    """name -> (lhs, rhs, params) for the cards that are equations the model can read."""
    out = {}
    for c in cards:
        try:
            lhs, rhs = model.parse_eq(c["statement"])
        except Exception:
            continue
        params = model.variables(("+", lhs, rhs))
        env = {v: ("?", v) for v in params}
        out[c["name"]] = (model.subst(lhs, env, "v"), model.subst(rhs, env, "v"), params)
    return out


def place_lines(line, goal, patterns):
    """The lines the app builds when the player picks one place for the `rw` line `line`."""
    m = RW_LINE.match(line)
    if not m or m.group(2) not in patterns:
        return []
    lhs, rhs, params = patterns[m.group(2)]
    pat = rhs if m.group(1) else lhs
    text = goal["target"]
    if m.group(4):
        text = next((h["type"] for h in goal["hyps"] if h["name"] == m.group(4)), None)
    try:
        left, right = model.parse_eq(text)
    except Exception:
        return []
    subterms = [t for _, t in model.preorder(left, (), []) + model.preorder(right, (), [])]
    seen, out = [], []
    arrow, at = m.group(1) or "", m.group(3) or ""
    for t in subterms:
        env = {}
        if not model.match(pat, t, env) or any(v not in env for v in params):
            continue
        args = " ".join(model.show(env[v], 1024) for v in params)
        if args in seen:
            continue
        seen.append(args)
        inst = model.subst(pat, env)
        count = sum(1 for u in subterms if u == inst)
        out.append(f"rw [{arrow}{m.group(2)} {args}]{at}")
        if count > 1:
            out += [f"nth_rw {k} [{arrow}{m.group(2)} {args}]{at}" for k in range(1, count + 1)]
    return out


class Server:
    def __init__(self, argv):
        self.p = subprocess.Popen(argv, stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True)
        ready = json.loads(self.p.stdout.readline())
        if ready.get("event") != "ready":
            raise SystemExit(f"server did not start: {ready}")
        self.n = 0
        self.calls = 0

    def ask(self, **req):
        self.n += 1
        self.calls += 1
        req["id"] = self.n
        self.p.stdin.write(json.dumps(req, ensure_ascii=False) + "\n")
        self.p.stdin.flush()
        return json.loads(self.p.stdout.readline())

    def close(self):
        try:
            self.ask(cmd="shutdown")
        except Exception:
            pass
        self.p.wait(timeout=10)


def key_of(resp):
    """What the player sees: every goal with its hypotheses. Two positions with the same key are the same."""
    return " || ".join(
        ", ".join(f"{h['name']} : {h['type']}" for h in g["hyps"]) + " ⊢ " + g["target"] for g in resp["goals"])


def first_goal(resp):
    g = resp["goals"][0]
    hyps = [f"{h['name']} : {h['type']}" for h in g["hyps"] if h["type"] != "MyNat"]
    return (", ".join(hyps) + " ⊢ " if hyps else "⊢ ") + g["target"]


class OutOfTime(Exception):
    pass


class Graph:
    """The positions reachable from the start within `depth` moves."""

    def __init__(self, server, start, depth, deadline, patterns=None):
        self.server = server
        self.patterns = patterns or {}
        self.depth = depth
        self.nodes = {}      # key -> {"id", "done", "moves": {line: key} or None, "depth"}
        self.start = self.add(start, 0)
        frontier = [self.start]
        for d in range(depth):
            nxt = []
            for k in frontier:
                if time.time() > deadline:
                    raise OutOfTime()
                node = self.nodes[k]
                if node["done"]:
                    continue
                node["moves"] = {}
                listed = self.moves_of(node["id"], all=True)
                # a card whose pattern is a bare blank (`← add_zero`) is not listed: it needs a place first
                blank = [f"rw [{'← ' if rev else ''}{name}]{at}"
                         for name, (lhs, rhs, _) in self.patterns.items()
                         for rev in (False, True) if (rhs if rev else lhs)[0] == "?"
                         for at in [""] + [f" at {h['name']}" for h in node["goal"]["hyps"] if h["type"] != "MyNat"]]
                picked = [l for m in listed + blank for l in place_lines(m, node["goal"], self.patterns)]
                for line in listed + picked:
                    if line in node["moves"]:
                        continue
                    r = server.ask(cmd="runTactic", stateId=node["id"], tactic=line)
                    if not r["ok"]:
                        continue  # listed but refused: cannot happen, the list is made by running the lines
                    ck = key_of(r) if not r["done"] else ("DONE" if r.get("proofOk") else "REJECTED")
                    if ck not in self.nodes:
                        self.add(r, d + 1, ck)
                        nxt.append(ck)
                    node["moves"][line] = ck
            frontier = nxt
        # fewest moves to the end from every position, as far as the walk went
        self.dist = {k: (0 if k == "DONE" else None) for k in self.nodes}
        changed = True
        while changed:
            changed = False
            for k, node in self.nodes.items():
                if not node["moves"]:
                    continue
                best = min((self.dist[c] + 1 for c in node["moves"].values() if self.dist[c] is not None), default=None)
                if best is not None and (self.dist[k] is None or best < self.dist[k]):
                    self.dist[k] = best
                    changed = True

    def add(self, resp, depth, key=None):
        key = key or key_of(resp)
        self.nodes[key] = {"id": resp["stateId"], "done": resp["done"], "moves": None, "depth": depth,
                           "goal": resp["goals"][0] if resp.get("goals") else None}
        return key

    def moves_of(self, state_id, all):
        r = self.server.ask(cmd="applicableCards", stateId=state_id, goal=0, all=all)
        return r.get("moves", []) if r.get("ok") else []

    def shortest(self, key=None, budget=None):
        """One shortest proof from `key` and the number of different shortest proofs."""
        key = key or self.start
        d = self.dist[key]
        if d is None:
            return None, 0
        count = {}

        def ways(k):
            if k == "DONE":
                return 1
            if k not in count:
                node = self.nodes[k]
                count[k] = sum(ways(c) for c in (node["moves"] or {}).values()
                               if self.dist[c] is not None and self.dist[c] == self.dist[k] - 1)
            return count[k]

        total = ways(key)
        line_list, k = [], key
        while k != "DONE":
            line, k = next((l, c) for l, c in self.nodes[k]["moves"].items()
                           if self.dist[c] is not None and self.dist[c] == self.dist[k] - 1)
            line_list.append(line)
        return line_list, total


def lit_lines(server, state_id):
    """What the first hint lights up, as lines: forward `rw` on the goal, then the forest moves."""
    r = server.ask(cmd="applicableCards", stateId=state_id, goal=0)
    if not r.get("ok"):
        return []
    return [f"rw [{c.split('.')[-1]}]" for c in r.get("cards", [])] + r.get("moves", [])


def greedy(server, stage, start, pick):
    """Plays `rfl` when it works, the model's `induction` line when it is due, otherwise `pick(lit)`."""
    inductions = [l for l in stage["solution"] if l.startswith("induction ")]
    cur, played = start, []
    while not cur["done"] and len(played) <= stage["par"] + 2:
        r = server.ask(cmd="runTactic", stateId=cur["stateId"], tactic="rfl")
        if r["ok"]:
            cur, played = r, played + ["rfl"]
            continue
        lit = lit_lines(server, cur["stateId"])
        line = pick(lit) if lit else (inductions.pop(0) if inductions else None)
        if line is None:
            return played, "stuck"
        r = server.ask(cmd="runTactic", stateId=cur["stateId"], tactic=line)
        if not r["ok"]:
            return played + [line], "stuck"
        cur, played = r, played + [line]
    if cur["done"] and cur.get("proofOk"):
        return played, "within par" if len(played) <= stage["par"] else "over par"
    return played, "gave up"


def open_stage(server, stage, tidy):
    return server.ask(cmd="openLevel", theorem=stage["theorem"], cards=stage["cards"],
                      tactics=stage["tactics"], tidy=tidy)


def audit(server, stage, cards_by_id, slots, opts):
    out = {"id": stage["id"], "name": stage["name"], "kind": stage["kind"], "par": stage["par"]}
    start = open_stage(server, stage, [])
    if not start.get("ok"):
        out["error"] = f"could not open: {start}"
        return out
    out["start"] = first_goal(start)

    # the model solution, position by position
    states = [start]
    for line in stage["solution"]:
        r = server.ask(cmd="runTactic", stateId=states[-1]["stateId"], tactic=line)
        if not r["ok"]:
            out["error"] = f"model solution: `{line}` failed: {r['error']['message']}"
            return out
        states.append(r)

    t0 = time.time()
    try:
        g = Graph(server, start, stage["par"], time.time() + opts.seconds, card_patterns(cards_by_id.values()))
    except OutOfTime:
        out["error"] = f"the search did not finish in {opts.seconds:.0f} s"
        return out
    out["positions"] = len(g.nodes)
    out["searchSeconds"] = round(time.time() - t0, 1)
    proof, ways = g.shortest()
    out["min"] = len(proof) if proof is not None else None
    out["shortest"] = proof
    out["shortestCount"] = ways

    steps = []
    for i, line in enumerate(stage["solution"]):
        k = key_of(states[i])
        node = g.nodes.get(k)
        moves = node["moves"] if node and node["moves"] is not None else {}
        left = stage["par"] - i
        good = [l for l, c in moves.items() if g.dist[c] is not None and g.dist[c] + 1 <= left]
        steps.append({"goal": first_goal(states[i]), "played": line, "moves": len(moves),
                      "lit": len(lit_lines(server, states[i]["stateId"])), "good": len(good), "goodMoves": good,
                      "allMoves": list(moves)})
    out["steps"] = steps

    out["bots"] = {}
    for name, pick in (("first", lambda lit: lit[0]), ("last", lambda lit: lit[-1])):
        played, verdict = greedy(server, stage, start, pick)
        out["bots"][name] = {"verdict": verdict, "played": played}

    if not opts.no_tidy and slots > 0 and not stage["tidyLocked"]:
        names = [cards_by_id[c]["name"] for c in stage["cards"] if cards_by_id[c]["rewritable"]]
        opened = open_stage(server, stage, [c for c in stage["cards"] if cards_by_id[c]["rewritable"]])
        cur, closes, tried = opened, [], 0
        for i, line in enumerate(stage["solution"]):
            for size in range(1, slots + 1):
                for combo in itertools.combinations(names, size):
                    tried += 1
                    r = server.ask(cmd="runTactic", stateId=cur["stateId"], tactic=f"simp only [{', '.join(combo)}]")
                    if r["ok"] and len(r["goals"]) < len(cur["goals"]):
                        closes.append({"at": i, "loadout": list(combo), "allDone": r["done"]})
            cur = server.ask(cmd="runTactic", stateId=cur["stateId"], tactic=line)
        out["tidy"] = {"slots": slots, "tried": tried, "closes": closes}
    server.ask(cmd="release")
    return out


MODEL_MOVES = ("rfl", "induction ", "rw [", "nth_rw ")


def outside_model(stage):
    return any(not line.startswith(MODEL_MOVES) or " at " in line for line in stage["solution"])


def write_report(results, worlds, path, argv):
    L = []
    L.append("# 엔진으로 한 레벨 점검 (가정을 다루는 판)\n")
    L.append(f"`tools/engine_audit.py` 가 만든 파일이다. contentVersion `{worlds['contentVersion']}`, Lean {worlds['lean']}.\n")
    L.append("`level_audit.py` 의 Python 모델에는 `exact`, `intro`, `apply`, `rw … at` 이 없어서, 이 판들은 게임 서버에 직접 물어 가며 탐색했다. "
             "수 목록은 `applicableCards` 의 `all:true` 가 주는 것에, 앱이 자리 고르기로 만드는 줄(`rw [c a b]`, `nth_rw k [c a b]`)을 더한 것이다(손으로 친 줄은 빠진다). 모든 수는 서버가 실제로 실행했다.\n")
    L.append("## 한눈에\n")
    L.append("| 판 | 이름 | 기준 수 | 가장 짧은 풀이 | 가장 짧은 풀이의 수 | 본 자리 | 첫 장만 누르는 봇 | 끝 장만 누르는 봇 | 「정돈」이 닫는 목표 |")
    L.append("| --- | --- | ---: | ---: | ---: | ---: | --- | --- | --- |")
    verdicts = {"within par": "기준 수 안에 끝냄", "over par": "끝냈지만 기준 수 넘김", "stuck": "막힘", "gave up": "못 끝냄"}
    for r in results:
        if "error" in r:
            L.append(f"| {r['id']} | {r['name']} | {r['par']} | 오류 | | | | | {r['error']} |")
            continue
        tidy = r.get("tidy")
        tidy_cell = "점검 안 함" if tidy is None else ("없음" if not tidy["closes"] else f"{len(tidy['closes'])}가지")
        L.append(f"| {r['id']} | {r['name']} | {r['par']} | {r['min']} | {r['shortestCount']} | {r['positions']} | "
                 f"{verdicts[r['bots']['first']['verdict']]} | {verdicts[r['bots']['last']['verdict']]} | {tidy_cell} |")
    L.append("")
    shorter = [r for r in results if "error" not in r and r["min"] is not None and r["min"] < r["par"]]
    L.append("## 기준 수보다 짧은 풀이\n")
    if not shorter:
        L.append("없다. 탐색은 판마다 기준 수 깊이까지 끝났다.\n")
    for r in shorter:
        L.append(f"- **{r['id']} {r['name']}**: 기준 수 {r['par']}, 가장 짧은 풀이 {r['min']}수: `{'`, `'.join(r['shortest'])}`")
    L.append("")
    L.append("## 판별\n")
    for r in results:
        if "error" in r:
            continue
        L.append(f"### {r['id']} {r['name']} (기준 수 {r['par']})\n")
        L.append(f"처음 화면: `{r['start']}`\n")
        L.append("| 수 | 화면 | 모범 풀이의 수 | 둘 수 있는 수 | 힌트로 빛나는 수 | 기준 수 안에 끝나는 수 |")
        L.append("| ---: | --- | --- | ---: | ---: | --- |")
        for i, s in enumerate(r["steps"]):
            good = ", ".join(f"`{m}`" for m in s["goodMoves"])
            L.append(f"| {i + 1} | `{s['goal']}` | `{s['played']}` | {s['moves']} | {s['lit']} | {s['good']}: {good} |")
        L.append("")
        for name, label in (("first", "첫 장만 누르는 봇"), ("last", "끝 장만 누르는 봇")):
            b = r["bots"][name]
            L.append(f"- {label}: {verdicts[b['verdict']]} (`{'`, `'.join(b['played']) or '둔 수 없음'}`)")
        tidy = r.get("tidy")
        if tidy is not None:
            if not tidy["closes"]:
                L.append(f"- 「정돈」: 모범 풀이의 모든 자리에서 장착 {tidy['tried']}가지를 걸어 봤고, 목표를 닫는 것은 없다.")
            else:
                first = tidy["closes"][0]
                L.append(f"- 「정돈」: 목표를 닫는 장착이 {len(tidy['closes'])}가지 있다. 예: {first['at'] + 1}번째 수 자리에서 "
                         f"`simp only [{', '.join(first['loadout'])}]`{' (판이 끝남)' if first['allDone'] else ''}")
        L.append("")
    L.append("## 다시 만들기\n")
    L.append("```sh\ncd lean-exp2/garden\npython3 tools/engine_audit.py -- .lake/build/bin/garden-repl\n```\n")
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(L))


def main():
    argv = sys.argv[1:]
    server_argv = []
    if "--" in argv:
        i = argv.index("--")
        argv, server_argv = argv[:i], argv[i + 1:]
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0], usage=__doc__)
    ap.add_argument("--worlds", default="export/worlds.json")
    ap.add_argument("--stage", action="append", default=[])
    ap.add_argument("--world", action="append", default=[])
    ap.add_argument("--seconds", type=float, default=900, help="search limit per stage")
    ap.add_argument("--out", default="../../docs/level-audit")
    ap.add_argument("--no-tidy", action="store_true")
    opts = ap.parse_args(argv)
    if not server_argv:
        print("engine_audit.py needs a server: -- .lake/build/bin/garden-repl", file=sys.stderr)
        return 2
    worlds = json.load(open(opts.worlds, encoding="utf-8"))
    cards_by_id = {c["id"]: c for c in worlds["cards"]}
    slots = max((s["reward"]["tidySlots"] for s in worlds["stages"]), default=0)
    if opts.stage or opts.world:
        stages = [s for s in worlds["stages"] if s["id"] in opts.stage or s["world"] in opts.world]
    else:
        stages = [s for s in worlds["stages"] if outside_model(s)]
    server = Server(server_argv)
    results, bad = [], False
    for stage in stages:
        t0 = time.time()
        r = audit(server, stage, cards_by_id, slots, opts)
        results.append(r)
        if "error" in r:
            bad = True
            print(f"{stage['id']}: {r['error']}")
        else:
            print(f"{stage['id']}: par {r['par']}, shortest {r['min']} ({r['shortestCount']} ways), "
                  f"{r['positions']} positions, bots {r['bots']['first']['verdict']}/{r['bots']['last']['verdict']}, "
                  f"{time.time() - t0:.0f} s")
    server.close()
    os.makedirs(opts.out, exist_ok=True)
    write_report(results, worlds, os.path.join(opts.out, "ENGINE-AUDIT.md"), server_argv)
    with open(os.path.join(opts.out, "engine-audit.json"), "w", encoding="utf-8") as f:
        json.dump({"contentVersion": worlds["contentVersion"], "stages": results}, f, ensure_ascii=False, indent=1)
    print(f"wrote {opts.out}/ENGINE-AUDIT.md and engine-audit.json; server calls: {server.calls}")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
