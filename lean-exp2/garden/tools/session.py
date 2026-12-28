#!/usr/bin/env python3
"""Drives garden-server over stdin/stdout on a PC.

usage: session.py [--bench ROUNDS] <server command and its arguments>

Without --bench it runs the checks below once and prints every exchange.
With --bench it also runs the ten-tactic sequence ROUNDS times and prints the
response times. The Android test screen runs the same sequence.
Exit status is 1 when any step ends differently from what the script expects.
"""
import json, statistics, subprocess, sys, time

CHECKS = [
    {"cmd": "ping"},
    # a statement typed by the player, closed by the game's rfl
    {"cmd": "openLevel", "statement": "∀ (a b : MyNat), a + b = a + b", "save": "r"},
    {"cmd": "runTactic", "state": "r", "tactic": "with_reducible rfl", "done": True},
    # rfl and decide must not see through the definition of addition
    {"cmd": "openLevel", "statement": "∀ (a : MyNat), a + 0 = a", "save": "z"},
    {"cmd": "runTactic", "state": "z", "tactic": "with_reducible rfl", "fail": "other"},
    {"cmd": "runTactic", "state": "z", "tactic": "rfl", "fail": "other"},
    {"cmd": "runTactic", "state": "z", "tactic": "decide", "fail": "other"},
    # error kinds
    {"cmd": "runTactic", "state": "z", "tactic": "rw [add_zeroo]", "fail": "unknown_name"},
    {"cmd": "runTactic", "state": "z", "tactic": "rw [add_succ]", "fail": "rewrite_no_match"},
    {"cmd": "runTactic", "state": "z", "tactic": "rw [", "fail": "parse"},
    # sorry closes the goal but the proof is rejected
    {"cmd": "runTactic", "state": "z", "tactic": "sorry", "proofOk": False},
    # undo: state z is still usable after failed and successful steps
    # the game's rw only rewrites: the goal a = a stays until rfl closes it
    {"cmd": "runTactic", "state": "z", "tactic": "rw [add_zero]", "done": False, "save": "z1"},
    {"cmd": "runTactic", "state": "z1", "tactic": "rfl", "done": True},
    {"cmd": "runTactic", "state": "z", "tactic": "exact add_zero a", "done": True},
    # hypothesis moves: rewrite a hypothesis, hand it over, walk an arrow forwards and backwards
    {"cmd": "openLevel", "statement": "∀ (a b : MyNat), a + 0 = b → a = b", "save": "f"},
    {"cmd": "runTactic", "state": "f", "tactic": "exact h", "fail": "mismatch"},
    {"cmd": "runTactic", "state": "f", "tactic": "apply add_zero at h", "fail": "mismatch"},
    {"cmd": "runTactic", "state": "f", "tactic": "rw [add_zero] at h", "done": False, "save": "f1"},
    {"cmd": "runTactic", "state": "f1", "tactic": "exact h", "done": True},
    {"cmd": "openLevel", "statement": "∀ (a b : MyNat), succ a = succ b → a = b", "save": "g"},
    {"cmd": "runTactic", "state": "g", "tactic": "apply succ_inj at h", "done": False, "save": "g1"},
    {"cmd": "runTactic", "state": "g1", "tactic": "exact h", "done": True},
    {"cmd": "runTactic", "state": "g", "tactic": "apply succ_inj", "done": False, "save": "g2"},
    {"cmd": "runTactic", "state": "g2", "tactic": "exact h", "done": True},
    # tactics that never end are stopped, and the server keeps answering
    {"cmd": "runTactic", "state": "z", "tactic": "repeat rw [add_comm]", "fail": "timeout"},
    {"cmd": "runTactic", "state": "z", "tactic": "simp only [← add_zero a]", "fail": "timeout"},
    {"cmd": "ping"},
    {"cmd": "stats"},
]

# Fourteen tactics in a row over three levels. Every level must end with done and proofOk.
TEN = [
    {"cmd": "openLevel", "theorem": "MyNat.zero_add", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "induction n with | zero => ?_ | succ d ih => ?_", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "rw [add_zero]", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "rfl", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "rw [add_succ]", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "rw [ih]", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "rfl", "done": True},
    {"cmd": "openLevel", "theorem": "MyNat.add_comm", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "induction b with | zero => ?_ | succ d ih => ?_", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "garden_tidy", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "simp only [add_succ, succ_add, ih]", "done": True},
    {"cmd": "openLevel", "theorem": "MyNat.add_assoc", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "induction c with | zero => ?_ | succ d ih => ?_", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "rw [add_zero, add_zero]", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "rfl", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "rw [add_succ, add_succ, ih, add_succ]", "save": "s"},
    {"cmd": "runTactic", "state": "s", "tactic": "rfl", "done": True},
    {"cmd": "release"},
]


class Server:
    def __init__(self, argv):
        t0 = time.perf_counter()
        self.p = subprocess.Popen(argv, stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True, bufsize=1)
        self.ready = json.loads(self.p.stdout.readline())
        self.ready_ms = (time.perf_counter() - t0) * 1000
        self.next_id, self.saved = 0, {}

    def step(self, step, verbose):
        """Sends one step. Returns (wall ms, problem or None)."""
        req = {"id": self.next_id, "cmd": step["cmd"]}
        self.next_id += 1
        for k in ("theorem", "statement", "tactic"):
            if k in step:
                req[k] = step[k]
        if "state" in step:
            req["stateId"] = self.saved[step["state"]]
        t = time.perf_counter()
        self.p.stdin.write(json.dumps(req, ensure_ascii=False) + "\n")
        self.p.stdin.flush()
        resp = json.loads(self.p.stdout.readline())
        ms = (time.perf_counter() - t) * 1000
        if resp.get("ok") and "save" in step:
            self.saved[step["save"]] = resp["stateId"]
        problem = None
        if "fail" in step:
            kind = (resp.get("error") or {}).get("kind")
            if resp.get("ok") or kind != step["fail"]:
                problem = f"expected error kind {step['fail']}, got {kind if not resp.get('ok') else 'success'}"
        elif not resp.get("ok"):
            problem = f"failed: {resp.get('error')}"
        elif step.get("done") and not (resp.get("done") and resp.get("proofOk")):
            problem = "expected a finished and accepted proof"
        elif "proofOk" in step and resp.get("proofOk") != step["proofOk"]:
            problem = f"expected proofOk={step['proofOk']}"
        if verbose or problem:
            print(f"\n> {json.dumps(req, ensure_ascii=False)}")
            print(f"< [{ms:.2f} ms, {resp.get('us')} us inside the server]" + (f"   <-- PROBLEM: {problem}" if problem else ""))
            if resp.get("ok"):
                for g in resp.get("goals", []):
                    hyps = ", ".join(f"{h['name']} : {h['type']}" for h in g["hyps"])
                    print(f"    case {g['case'] or '-'}: {hyps} ⊢ {g['target']}")
                rest = {k: v for k, v in resp.items() if k not in ("goals", "id", "us", "ok")}
                if rest:
                    print(f"    {json.dumps(rest, ensure_ascii=False)}")
            else:
                print(f"    error {json.dumps(resp.get('error'), ensure_ascii=False)}")
        return ms, problem

    def close(self):
        self.p.stdin.write('{"cmd":"shutdown"}\n')
        self.p.stdin.flush()
        self.p.stdout.readline()
        self.p.wait(timeout=10)


def main():
    args = sys.argv[1:]
    rounds = 0
    if args and args[0] == "--bench":
        rounds, args = int(args[1]), args[2:]
    if not args:
        sys.exit(__doc__)
    s = Server(args)
    print(f"ready after {s.ready_ms:.1f} ms: {json.dumps(s.ready)}")
    if s.ready.get("event") != "ready":
        sys.exit(1)
    problems = 0
    for step in CHECKS + TEN:
        problems += s.step(step, verbose=True)[1] is not None
    if rounds:
        first, rest = None, []
        for _ in range(rounds):
            for step in TEN:
                ms, problem = s.step(step, verbose=False)
                problems += problem is not None
                if step["cmd"] == "runTactic":
                    if first is None:
                        first = ms
                    else:
                        rest.append(ms)
        rest.sort()
        print(f"\nbench: {rounds} rounds of ten tactics. first {first:.2f} ms, "
              f"then median {statistics.median(rest):.2f} ms, p90 {rest[int(len(rest) * 0.9)]:.2f} ms, max {rest[-1]:.2f} ms")
    s.close()
    print(f"\nproblems: {problems}")
    sys.exit(1 if problems else 0)


main()
