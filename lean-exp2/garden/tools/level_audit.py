#!/usr/bin/env python3
"""Level design audit: how much choice does each stage really offer?

usage: level_audit.py [--worlds export/worlds.json] [--stage ID]… [--merge] [--seconds N]
                      [--jobs N] [--out DIR] [--no-tidy] [--no-verify]
                      [-- <server command and its arguments>]

A development tool for the PC. It does not touch the app or the Lean content;
it reads export/worlds.json and, when a server command is given, talks to
garden-server / garden-repl the same way the app does.

For every stage it reports

 1. branching  At every position of the model solution: how many different
               moves the cards allow (`moves`), how many cards light up
               (`lit`, forward `rw` only, like the hand in the app), and how
               many of the moves still finish within par (`good`).
               A stage where `moves` stays at 1 or 2 has almost no choice.
 2. tidy       Which 「정돈」 loadouts (`simp only [...]`, at most as many cards
               as the boss rewards give slots) finish the stage in one move,
               and how short the stage gets when 「정돈」 is used anywhere along
               the model solution. Needs the server.
 3. par        Whether a proof with fewer moves than `par` exists, and the
               exact minimum when the search finishes.

The moves are the ones the card UI can assemble (ProofSession.placesFor):

  rfl
  induction x
  rw [c]  rw [← c]                 first match decides the blanks, every copy is rewritten
  one place only                   once nth_rw is unlocked: `rw [c x y]` or `nth_rw i [c x y]`

1 and 3 are searched in a small Python model of these moves, because a real
tactic takes about 2 ms and the searches need millions of positions. With a
server the model is checked first: along every model solution the goals and
the full set of moves must agree with what Lean answers, and every shorter
proof that is reported has been replayed in Lean. Without a server the report
says that the model was not checked. Limits of the model, by design:

  - no `rw … at h`, no typed-in tactics, no compound arguments typed by hand
  - no induction on a variable that a hypothesis mentions, none while a `k`
    from an earlier induction is still on screen (Lean renames things there)
  - a reversed card whose blanks the goal cannot fill (`rw [← mul_zero]`
    turning `0` into `?a * 0`) is not a move

Exit status: 0 normally, 1 when the model disagrees with Lean or a server
step fails, 2 on bad usage.
"""
import argparse, itertools, json, os, re, statistics, subprocess, sys, time
from concurrent.futures import ProcessPoolExecutor

# ───────────────────────────── terms ─────────────────────────────
# ('+', l, r)  ('*', l, r)  ('^', l, r)  ('s', x)  ('v', name)  ('n', digits)  ('?', name) pattern blank

BINARY = ("+", "*", "^")

TOKEN = re.compile(r"\s*(?:(\d+)|([A-Za-z_][A-Za-z_0-9.'✝]*)|(.))")


class ParseError(Exception):
    pass


def tokenize(text):
    out, pos = [], 0
    text = text.rstrip()
    while pos < len(text):
        m = TOKEN.match(text, pos)
        if not m:
            raise ParseError(text)
        pos = m.end()
        if m.group(1):
            out.append(("n", m.group(1)))
        elif m.group(2):
            out.append(("id", m.group(2)))
        else:
            out.append((m.group(3), m.group(3)))
    return out


class Parser:
    def __init__(self, text):
        self.text, self.toks, self.i = text, tokenize(text), 0

    def peek(self):
        return self.toks[self.i][0] if self.i < len(self.toks) else None

    def take(self, kind=None):
        if self.i >= len(self.toks) or (kind and self.toks[self.i][0] != kind):
            raise ParseError(self.text)
        self.i += 1
        return self.toks[self.i - 1][1]

    def atom(self):
        k = self.peek()
        if k == "n":
            return ("n", self.take())
        if k == "id":
            name = self.take()
            if name in ("succ", "MyNat.succ"):
                raise ParseError(self.text)
            if not re.fullmatch(r"[A-Za-z][A-Za-z0-9']*", name):
                raise ParseError(self.text)
            return ("v", name)
        if k == "(":
            self.take()
            e = self.sum()
            self.take(")")
            return e
        raise ParseError(self.text)

    def app(self):
        if self.peek() == "id" and self.toks[self.i][1] in ("succ", "MyNat.succ"):
            self.take()
            return ("s", self.atom())
        return self.atom()

    def power(self):
        # `^` binds tighter than `*` and groups to the right: a ^ b ^ c is a ^ (b ^ c).
        e = self.app()
        if self.peek() == "^":
            self.take()
            e = ("^", e, self.power())
        return e

    def prod(self):
        e = self.power()
        while self.peek() == "*":
            self.take()
            e = ("*", e, self.power())
        return e

    def sum(self):
        e = self.prod()
        while self.peek() == "+":
            self.take()
            e = ("+", e, self.prod())
        return e

    def equation(self):
        l = self.sum()
        self.take("=")
        r = self.sum()
        if self.i != len(self.toks):
            raise ParseError(self.text)
        return l, r

    def args(self):
        out = []
        while self.i < len(self.toks):
            out.append(self.atom())
        return out


def parse_eq(text):
    return Parser(text).equation()


PREC = {"+": 65, "*": 70, "^": 75}


def show(t, prec=0):
    k = t[0]
    if k in ("v", "n", "?"):
        return t[1]
    if k == "s":
        s = "succ " + show(t[1], 1024)
        return f"({s})" if prec >= 1024 else s
    p = PREC[k]
    if k == "^":
        s = f"{show(t[1], p + 1)} ^ {show(t[2], p)}"
    else:
        s = f"{show(t[1], p)} {k} {show(t[2], p + 1)}"
    return f"({s})" if prec > p else s


def variables(t, kind="v", acc=None):
    """Names in order of first appearance."""
    acc = [] if acc is None else acc
    if t[0] == kind:
        if t[1] not in acc:
            acc.append(t[1])
    elif t[0] in BINARY:
        variables(t[1], kind, acc)
        variables(t[2], kind, acc)
    elif t[0] == "s":
        variables(t[1], kind, acc)
    return acc


def subst(t, env, kind="?"):
    k = t[0]
    if k == kind:
        return env.get(t[1], t)
    if k in BINARY:
        return (k, subst(t[1], env, kind), subst(t[2], env, kind))
    if k == "s":
        return ("s", subst(t[1], env, kind))
    return t


def match(pat, t, env):
    k = pat[0]
    if k == "?":
        seen = env.get(pat[1])
        if seen is None:
            env[pat[1]] = t
            return True
        return seen == t
    if k != t[0]:
        return False
    if k in BINARY:
        return match(pat[1], t[1], env) and match(pat[2], t[2], env)
    if k == "s":
        return match(pat[1], t[1], env)
    return pat[1] == t[1]


def head(t):
    return t[0] if t[0] in "+*^s" else t


def preorder(t, path, out):
    """Lean's kabstract order: the node itself, then its arguments left to right."""
    out.append((path, t))
    if t[0] in BINARY:
        preorder(t[1], path + (1,), out)
        preorder(t[2], path + (2,), out)
    elif t[0] == "s":
        preorder(t[1], path + (1,), out)
    return out


def replace_at(t, path, new):
    if not path:
        return new
    i = path[0]
    return t[:i] + (replace_at(t[i], path[1:], new),) + t[i + 1:]


def replace_all(t, old, new):
    if t == old:
        return new
    k = t[0]
    if k in BINARY:
        return (k, replace_all(t[1], old, new), replace_all(t[2], old, new))
    if k == "s":
        return ("s", replace_all(t[1], old, new))
    return t


# ───────────────────────────── rules, goals, moves ─────────────────────────────

class Rule:
    """One direction of a card or hypothesis: rewrite `pat` into `rep`."""
    __slots__ = ("name", "reverse", "pat", "rep", "params", "usable", "head", "hyp")

    def __init__(self, name, lhs, rhs, params, reverse, hyp):
        self.name, self.reverse, self.params, self.hyp = name, reverse, params, hyp
        self.pat, self.rep = (rhs, lhs) if reverse else (lhs, rhs)
        blanks = variables(self.pat, "?")
        # Lean refuses a pattern that is a bare blank; a blank the pattern cannot fill is not a card move.
        self.usable = self.pat[0] != "?" and all(v in blanks for v in variables(self.rep, "?"))
        self.head = head(self.pat)

    @property
    def arrow(self):
        return "← " if self.reverse else ""


def card_rules(name, statement):
    lhs, rhs = parse_eq(statement)
    params = variables(("+", lhs, rhs))
    env = {v: ("?", v) for v in params}
    lhs, rhs = subst(lhs, env, "v"), subst(rhs, env, "v")
    return [Rule(name, lhs, rhs, params, rev, False) for rev in (False, True)]


# A goal is (vars, hyps, lhs, rhs): vars a sorted tuple of names, hyps a tuple of (name, lhs, rhs).

def lower_bound(goal):
    return 1 if goal[2] == goal[3] else 2


class Move:
    __slots__ = ("text", "lean", "goals", "card", "forward_plain")

    def __init__(self, text, lean, goals, card=None, forward_plain=False):
        self.text = text          # the line the card UI would send
        self.lean = lean          # an equivalent line that does not depend on the model's argument order
        self.goals = goals        # what replaces the first goal: (), (g,) or (zero, succ)
        self.card = card
        self.forward_plain = forward_plain


class Model:
    def __init__(self, stage, cards_by_id):
        self.tactics = set(stage["tactics"])
        self.nth = "nth_rw" in self.tactics
        self.card_rules = []
        for cid in stage["cards"]:
            card = cards_by_id[cid]
            if card["rewritable"]:
                self.card_rules += card_rules(card["name"], card["statement"])
        self.by_name = {}
        for r in self.card_rules:
            self.by_name.setdefault(r.name, {})[r.reverse] = r
        self.by_head = {}
        for r in self.card_rules:
            if r.usable:
                self.by_head.setdefault(r.head, []).append(r)
        self._hyp_rules = {}

    def hyp_rules(self, hyps):
        got = self._hyp_rules.get(hyps)
        if got is None:
            got = [Rule(n, l, r, [], rev, True) for n, l, r in hyps for rev in (False, True)]
            self._hyp_rules[hyps] = got
        return got

    def moves(self, goal):
        """Every move of the card UI on `goal`, one per different outcome."""
        vars_, hyps, lhs, rhs = goal
        out, seen = [], {(goal,)}

        def add(move):
            if move.goals not in seen:
                seen.add(move.goals)
                out.append(move)

        if "rfl" in self.tactics and lhs == rhs:
            add(Move("rfl", "rfl", ()))
        if "rw" in self.tactics:
            nodes = preorder(lhs, (2,), [])
            nodes += preorder(rhs, (3,), [])
            sites = {}  # rule -> [(path, instance, replacement, env)]
            hyp_rules = self.hyp_rules(hyps) if hyps else ()
            for path, node in nodes:
                h = head(node)
                for rule in self.by_head.get(h, ()):
                    env = {}
                    if match(rule.pat, node, env):
                        sites.setdefault(rule, []).append((path, node, subst(rule.rep, env), env))
                for rule in hyp_rules:
                    if rule.pat == node:
                        sites.setdefault(rule, []).append((path, node, rule.rep, {}))
            ordered = [r for r in itertools.chain(hyp_rules, self.card_rules) if r in sites]
            for rule in ordered:
                _, inst, rep, _ = sites[rule][0]
                g = (vars_, hyps, replace_all(lhs, inst, rep), replace_all(rhs, inst, rep))
                line = f"rw [{rule.arrow}{rule.name}]"
                add(Move(line, line, (g,), rule.name, not rule.reverse))
            if self.nth:
                for rule in ordered:
                    found = sites[rule]
                    for i, (path, inst, rep, env) in enumerate(found):
                        g = replace_at(goal, path, rep)
                        if (g,) in seen:
                            continue
                        args = "".join(" " + show(env[p], 1024) for p in rule.params)
                        copies = [p for p, n, _, _ in found if n == inst]
                        if len(copies) > 1:
                            text = f"nth_rw {copies.index(path) + 1} [{rule.arrow}{rule.name}{args}]"
                        else:
                            text = f"rw [{rule.arrow}{rule.name}{args}]"
                        add(Move(text, f"nth_rw {i + 1} [{rule.arrow}{rule.name}]", (g,), rule.name))
        if "induction" in self.tactics and "k" not in vars_ and not any(n == "ih" for n, _, _ in hyps):
            used = set()
            for _, l, r in hyps:
                used.update(variables(l), variables(r))
            for x in vars_:
                if x in used:
                    continue
                rest = tuple(v for v in vars_ if v != x)
                zero = {x: ("n", "0")}
                k = {x: ("v", "k")}
                step = {x: ("s", ("v", "k"))}
                g0 = (rest, hyps, subst(lhs, zero, "v"), subst(rhs, zero, "v"))
                g1 = (tuple(sorted(rest + ("k",))), hyps + (("ih", subst(lhs, k, "v"), subst(rhs, k, "v")),),
                      subst(lhs, step, "v"), subst(rhs, step, "v"))
                add(Move(f"induction {x}", f"induction {x}", (g0, g1)))
        return out

    def run(self, goal, line):
        """Runs any line of a model solution (arguments may be compound). Returns the goals replacing `goal`."""
        vars_, hyps, lhs, rhs = goal
        if line == "rfl":
            if lhs != rhs:
                raise ValueError(f"rfl does not close {show_goal(goal)}")
            return ()
        m = re.fullmatch(r"induction (\w+)", line)
        if m:
            for move in self.moves(goal):
                if move.text == line:
                    return move.goals
            raise ValueError(f"the model does not do `{line}` here")
        m = re.fullmatch(r"(rw|nth_rw (\d+)) \[(← )?([\w']+)(.*)\]", line)
        if not m:
            raise ValueError(f"the model cannot read `{line}`")
        nth, reverse, name, rest = m.group(2), bool(m.group(3)), m.group(4), m.group(5)
        rule = next((r for r in self.hyp_rules(hyps) if r.name == name and r.reverse == reverse), None)
        rule = rule or self.by_name.get(name, {}).get(reverse)
        if rule is None:
            raise ValueError(f"`{name}` is not in the hand")
        given = dict(zip(rule.params, Parser(rest).args()))
        pat, rep = subst(rule.pat, given), subst(rule.rep, given)
        if pat[0] == "?":
            raise ValueError(f"`{line}`: the pattern is a blank")
        found = []
        for path, node in preorder(lhs, (2,), []) + preorder(rhs, (3,), []):
            env = {}
            if match(pat, node, env):
                found.append((path, node, subst(rep, env)))
        want = int(nth) if nth else 1
        if len(found) < want:
            raise ValueError(f"`{line}` finds no place in {show_goal(goal)}")
        path, inst, new = found[want - 1]
        if variables(new, "?"):
            raise ValueError(f"`{line}` leaves a blank")
        if nth:
            return (replace_at(goal, path, new),)
        return ((vars_, hyps, replace_all(lhs, inst, new), replace_all(rhs, inst, new)),)


def show_goal(goal):
    hyps = "".join(f"{n} : {show(l)} = {show(r)}, " for n, l, r in goal[1])
    return f"{hyps}⊢ {show(goal[2])} = {show(goal[3])}"


def goal_of_json(g):
    """A goal as the server or worlds.json writes it. Raises ParseError for what the model does not cover."""
    vars_, hyps = [], []
    for h in g["hyps"]:
        if h["type"] == "MyNat":
            if not re.fullmatch(r"[A-Za-z][A-Za-z0-9']*", h["name"]):
                raise ParseError(h["name"])
            vars_.append(h["name"])
        else:
            l, r = parse_eq(h["type"])
            hyps.append((h["name"], l, r))
    l, r = parse_eq(g["target"])
    return (tuple(sorted(vars_)), tuple(hyps), l, r)


# ───────────────────────────── search ─────────────────────────────

class OutOfTime(Exception):
    pass


class Search:
    """Fewest moves that close a goal, by iterative deepening with a table of what is already known."""

    def __init__(self, model):
        self.model = model
        self.upper = {}     # goal -> (moves, first move) of a proof that was found
        self.failed = {}    # goal -> largest budget that is known not to be enough
        self.nodes = 0
        self.deadline = None

    def within(self, goal, budget):
        if budget < lower_bound(goal):
            return False
        up = self.upper.get(goal)
        if up is not None and up[0] <= budget:
            return True
        if self.failed.get(goal, 0) >= budget:
            return False
        self.nodes += 1
        if self.deadline is not None and self.nodes % 512 == 0 and time.time() > self.deadline:
            raise OutOfTime()
        for move in self.model.moves(goal):
            subs = move.goals
            if not subs:
                self.upper[goal] = (1, move)
                return True
            if len(subs) == 1:
                if self.within(subs[0], budget - 1):
                    self._found(goal, 1 + self.upper[subs[0]][0], move)
                    return True
            else:
                total = self.dist_all(subs, budget - 1)
                if total is not None:
                    self._found(goal, 1 + total, move)
                    return True
        self.failed[goal] = max(self.failed.get(goal, 0), budget)
        return False

    def _found(self, goal, n, move):
        up = self.upper.get(goal)
        if up is None or n < up[0]:
            self.upper[goal] = (n, move)

    def dist(self, goal, budget):
        """The exact fewest moves if that is at most `budget`, else None."""
        start = max(lower_bound(goal), self.failed.get(goal, 0) + 1)
        for b in range(start, budget + 1):
            if self.within(goal, b):
                return b
        up = self.upper.get(goal)
        if up is not None and up[0] <= budget and self.failed.get(goal, 0) >= up[0] - 1:
            return up[0]
        return None

    def dist_all(self, goals, budget):
        """Goals are closed one after another and do not affect each other, so the distances add up."""
        total = 0
        for i, g in enumerate(goals):
            later = sum(lower_bound(x) for x in goals[i + 1:])
            d = self.dist(g, budget - total - later)
            if d is None:
                return None
            total += d
        return total

    def proof(self, goals):
        """The lines of the best proof found for these goals."""
        out = []
        for g in goals:
            move = self.upper[g][1]
            out.append(move.text)
            out += self.proof(move.goals)
        return out


# ───────────────────────────── the server ─────────────────────────────

class Server:
    def __init__(self, argv):
        self.p = subprocess.Popen(argv, stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True, bufsize=1)
        line = self.p.stdout.readline()
        try:
            ready = json.loads(line)
        except ValueError:
            ready = {"event": "no answer", "line": line}
        if ready.get("event") != "ready":
            raise RuntimeError(f"server did not start: {ready}")
        self.calls = 0

    def ask(self, **req):
        self.calls += 1
        self.p.stdin.write(json.dumps(req, ensure_ascii=False) + "\n")
        self.p.stdin.flush()
        return json.loads(self.p.stdout.readline())

    def open(self, stage, tidy=None):
        req = dict(cmd="openLevel", theorem=stage["theorem"], cards=stage["cards"], tactics=list(stage["tactics"]))
        if tidy is not None:
            req["tactics"].append("tidy")
        req["tidy"] = tidy or []
        r = self.ask(**req)
        if not r.get("ok"):
            raise RuntimeError(f"{stage['id']}: openLevel failed: {r.get('error')}")
        return r

    def close(self):
        try:
            self.ask(cmd="shutdown")
            self.p.wait(timeout=10)
        except Exception:
            self.p.kill()


def goals_of_response(r):
    """Model goals of a server answer, or None when it shows something the model does not cover."""
    try:
        return tuple(goal_of_json(g) for g in r["goals"])
    except (ParseError, KeyError):
        return None


def verify_stage(server, stage, model, states):
    """Along the model solution, Lean and the model must show the same goals and allow the same moves."""
    problems, odd, checked = [], [], 0
    r = server.open(stage)
    sids = [r["stateId"]]
    if goals_of_response(r) != states[0]:
        problems.append(f"첫 화면이 다릅니다: Lean `{r['goals'][0]['target']}`, 모델 `{show_goal(states[0][0])}`")
    for i, line in enumerate(stage["solution"]):
        r = server.ask(cmd="runTactic", stateId=sids[-1], tactic=line)
        if not r.get("ok"):
            problems.append(f"{i + 1}수 `{line}` 를 Lean 이 거절했습니다: {r.get('error', {}).get('kind')}")
            return problems, odd, checked
        sids.append(r["stateId"])
        if goals_of_response(r) != states[i + 1]:
            problems.append(f"{i + 1}수 `{line}` 뒤의 화면이 다릅니다")
    for i in range(len(stage["solution"])):
        state, sid = states[i], sids[i]
        goal = state[0]
        mine = {}
        for move in model.moves(goal):
            mine[move.goals + state[1:]] = move
        # What the card UI would send must do in Lean what the model says.
        for outcome, move in mine.items():
            for line in {move.text, move.lean}:
                r = server.ask(cmd="runTactic", stateId=sid, tactic=line)
                checked += 1
                got = goals_of_response(r) if r.get("ok") else None
                if got != outcome:
                    why = r.get("error", {}).get("kind") if not r.get("ok") else "다른 결과"
                    problems.append(f"{i}수 뒤 `{line}`: 모델은 되는 수로 보는데 Lean 은 {why}")
                if r.get("ok"):
                    server.ask(cmd="release", stateIds=[r["stateId"]])
        # Everything Lean accepts from the same cards must be a move of the model.
        lines = ["rfl"] if "rfl" in model.tactics else []
        if "induction" in model.tactics:
            lines += [f"induction {x}" for x in goal[0]]
        names = [n for n, _, _ in goal[1]] + sorted(model.by_name)
        if "rw" in model.tactics:
            for name in names:
                for arrow in ("", "← "):
                    lines.append(f"rw [{arrow}{name}]")
        theirs = {}

        def try_line(line):
            nonlocal checked
            r = server.ask(cmd="runTactic", stateId=sid, tactic=line)
            checked += 1
            if not r.get("ok"):
                return False
            got = goals_of_response(r)
            server.ask(cmd="release", stateIds=[r["stateId"]])
            if got is None:
                odd.append((i, line, "; ".join(g["target"] for g in r["goals"])))
            elif got != state:
                theirs.setdefault(got, line)
            return True

        for line in lines:
            try_line(line)
        if model.nth:
            for name in names:
                for arrow in ("", "← "):
                    for n in range(1, 60):
                        if not try_line(f"nth_rw {n} [{arrow}{name}]"):
                            break
        for outcome, line in theirs.items():
            if outcome not in mine:
                problems.append(f"{i}수 뒤 `{line}`: Lean 은 받는데 모델에 없는 수")
    server.ask(cmd="release")
    return problems, odd, checked


def tidy_stage(server, stage, cards_by_id, states, slots, deadline):
    """For every position of the model solution: which loadouts close the first goal with one `simp only`."""
    hand = [cards_by_id[c] for c in stage["cards"] if cards_by_id[c]["rewritable"]]
    names = [c["name"] for c in hand]
    r = server.open(stage, tidy=[c["id"] for c in hand])
    sids = [r["stateId"]]
    for line in stage["solution"][:-1]:
        r = server.ask(cmd="runTactic", stateId=sids[-1], tactic=line)
        if not r.get("ok"):
            raise RuntimeError(f"{stage['id']}: `{line}` failed with 「정돈」 switched on: {r.get('error')}")
        sids.append(r["stateId"])
    loadouts = [c for n in range(1, slots + 1) for c in itertools.combinations(names, n)]
    closes, cache, tried, cut = [], {}, 0, False
    for i, sid in enumerate(sids):
        key = states[i][0]
        if key not in cache:
            if cut or time.time() > deadline:
                cut = True
                closes.append(None)
                continue
            ok = set()
            for combo in loadouts:
                # A smaller loadout that already closes the goal makes the larger ones uninteresting,
                # but they are still tried: the report lists the smallest and the count.
                r = server.ask(cmd="runTactic", stateId=sid, tactic=f"simp only [{', '.join(combo)}]")
                tried += 1
                if r.get("ok"):
                    done = (r.get("done") and r.get("proofOk")) or (
                        not r.get("done") and len(r["goals"]) == len(states[i]) - 1)
                    if done:
                        ok.add(combo)
                    server.ask(cmd="release", stateIds=[r["stateId"]])
            cache[key] = ok
        closes.append(cache[key])
    server.ask(cmd="release")
    return names, loadouts, closes, tried, cut


def tidy_summary(states, closes, loadouts):
    """One-move loadouts, and the shortest length when one fixed loadout may be used along the model solution."""
    n = len(states) - 1
    # ends[i]: the position where the goal that is first at position i gets closed
    ends = []
    for i in range(n):
        j = i + 1
        while len(states[j]) >= len(states[i]):
            j += 1
        ends.append(j)
    known = all(c is not None for c in closes)
    one = sorted(closes[0], key=lambda c: (len(c), c)) if closes[0] is not None and len(states[0]) == 1 else []
    best = (n, None, [])
    for combo in loadouts:
        i, moves, used = 0, 0, []
        while i < n:
            if closes[i] is not None and combo in closes[i]:
                used.append(i)
                i = ends[i]
            else:
                i += 1
            moves += 1
        if moves < best[0] or (moves == best[0] and best[1] is not None and len(combo) < len(best[1])):
            best = (moves, combo, used)
    return {"oneMove": [list(c) for c in one], "known": known,
            "best": {"moves": best[0], "loadout": list(best[1]) if best[1] else None, "usedAt": best[2]}}


# ───────────────────────────── one stage ─────────────────────────────

def audit_stage(job):
    stage, cards, opts, slots_first, slots_all = job
    cards_by_id = {c["id"]: c for c in cards}
    out = {"id": stage["id"], "name": stage["name"], "kind": stage["kind"], "world": stage["world"],
           "par": stage["par"], "hand": sum(1 for c in stage["cards"] if cards_by_id[c]["rewritable"]),
           "tidySlotsFirstPlay": slots_first, "tidySlotsReplay": slots_all, "tidyLocked": stage["tidyLocked"]}
    t0 = time.time()
    try:
        model = Model(stage, cards_by_id)
        states = [(goal_of_json(stage["goal"]),)]
        for line in stage["solution"]:
            state = states[-1]
            states.append(model.run(state[0], line) + state[1:])
        if states[-1]:
            raise ValueError("the model solution leaves goals open")
    except (ParseError, ValueError) as e:
        out["unsupported"] = str(e)
        return out
    par = stage["par"]

    # 1. branching along the model solution, from the end (cheap) to the start (expensive)
    search = Search(model)
    search.deadline = time.time() + opts["seconds"]
    steps = [None] * par
    timed_out = False
    for i in range(par - 1, -1, -1):
        state = states[i]
        goal, rest = state[0], state[1:]
        moves = model.moves(goal)
        lit = {m.card for m in moves if m.forward_plain}
        step = {"goal": show_goal(goal), "played": stage["solution"][i], "moves": len(moves), "lit": len(lit),
                "good": None, "goodMoves": None}
        if not timed_out:
            try:
                left = par - i
                rest_d = search.dist_all(rest, left) if rest else 0
                good = []
                for m in moves:
                    d = 0 if not m.goals else search.dist_all(m.goals, left - 1 - rest_d)
                    if d is not None and 1 + d + rest_d <= left:
                        good.append(m.text)
                step["good"], step["goodMoves"] = len(good), good
            except OutOfTime:
                timed_out = True
        step["allMoves"] = [m.text for m in moves]
        steps[i] = step
    out["steps"] = steps
    out["branchingCutOff"] = timed_out

    # 3. shorter than par
    search.deadline = time.time() + opts["seconds"]
    shorter = {"exhausted": False, "proof": None, "min": None}
    try:
        d = search.dist_all(states[0], par - 1)
        shorter["exhausted"] = True
        if d is not None:
            shorter["proof"], shorter["min"] = search.proof(states[0]), d
        else:
            shorter["min"] = par
    except OutOfTime:
        up = search.upper.get(states[0][0])
        if up is not None and up[0] < par:
            shorter["proof"] = search.proof(states[0])
    shorter["noProofUpTo"] = search.failed.get(states[0][0], lower_bound(states[0][0]) - 1)
    out["shorter"] = shorter
    out["positions"] = search.nodes
    out["modelSeconds"] = round(time.time() - t0, 1)

    # server: check the model, replay the shorter proof, 「정돈」
    if opts["server"]:
        t1 = time.time()
        server = Server(opts["server"])
        try:
            if opts["verify"]:
                problems, odd, checked = verify_stage(server, stage, model, states)
                out["verify"] = {"problems": problems, "checked": checked,
                                 "oddMoves": [{"after": i, "tactic": t, "goals": g} for i, t, g in odd]}
            if shorter["proof"]:
                r = server.open(stage)
                for line in shorter["proof"]:
                    r = server.ask(cmd="runTactic", stateId=r["stateId"], tactic=line)
                    if not r.get("ok"):
                        break
                shorter["leanOk"] = bool(r.get("ok") and r.get("done") and r.get("proofOk"))
                server.ask(cmd="release")
            if opts["tidy"] and slots_all > 0 and not stage["tidyLocked"]:
                names, loadouts, closes, tried, cut = tidy_stage(
                    server, stage, cards_by_id, states, slots_all, time.time() + opts["tidy_seconds"])
                summary = tidy_summary(states, closes, loadouts)
                summary.update(loadouts=len(loadouts), tried=tried, cutOff=cut,
                               closesAt=[None if c is None else len(c) for c in closes])
                out["tidy"] = summary
        finally:
            server.close()
        out["serverSeconds"] = round(time.time() - t1, 1)
    return out


# ───────────────────────────── report ─────────────────────────────

def flags_of(s):
    """Short labels for the summary table."""
    if "unsupported" in s:
        return ["모델 밖"]
    flags = []
    steps = s["steps"]
    narrow = sum(1 for x in steps if x["moves"] <= 2)
    if narrow == len(steps):
        flags.append("외길")
    elif narrow * 4 >= len(steps) * 3:
        flags.append("거의 외길")
    elif median([x["moves"] for x in steps]) <= 3:
        flags.append("좁음")
    known = [x for x in steps if x["good"] is not None]
    if known and len(known) == len(steps) and all(x["good"] == x["moves"] for x in steps):
        flags.append("틀릴 수 없음")
    sh = s["shorter"]
    if sh["proof"]:
        flags.append("기준 수보다 짧음")
    t = s.get("tidy")
    if t and t["oneMove"]:
        flags.append("정돈 1수" if s["tidySlotsFirstPlay"] else "정돈 1수(다시 풀 때)")
    return flags


def median(xs):
    return statistics.median(xs) if xs else 0


def fmt(x):
    return str(int(x)) if float(x).is_integer() else f"{x:.1f}"


def write_report(result, path):
    stages, meta = result["stages"], result["meta"]
    L = []
    w = L.append
    w("# 레벨 점검 리포트")
    w("")
    w(f"`lean-exp2/garden/tools/level_audit.py` 가 만든 파일입니다. 손으로 고치지 마세요. "
      f"콘텐츠 `{meta['contentVersion']}`, 스테이지 {len(stages)}판.")
    w("")
    if meta["server"]:
        bad = sum(len(s.get("verify", {}).get("problems", [])) for s in stages)
        checked = sum(s.get("verify", {}).get("checked", 0) for s in stages)
        w(f"- 분기 수와 최단 수는 카드 UI 가 만들 수 있는 수만 흉내 낸 Python 모델로 셌습니다. "
          f"모범 풀이의 모든 자리에서 모델과 Lean 서버가 같은 화면, 같은 수 목록을 내는지 대조했습니다"
          f"(Lean 실행 {checked}번, 어긋난 곳 **{bad}곳**).")
    else:
        w("- **Lean 서버 없이 돌렸습니다.** 분기 수와 최단 수는 Python 모델의 값이고 Lean 과 대조하지 않았습니다. 「정돈」 점검은 빠졌습니다.")
    w(f"- 탐색 한도는 판마다 {meta['seconds']:.0f}초입니다. 한도에서 끊긴 값은 `?` 나 \"끊김\"으로 적었습니다.")
    w("- 모델이 보지 않는 것: `rw … at h`, 직접 입력, 가정에 나오는 변수나 `k` 가 이미 있는 화면에서의 `induction`.")
    w("")
    w("## 읽는 법")
    w("")
    w("- **수(분기)**: 모범 풀이의 각 자리에서, 손패와 택틱 카드로 둘 수 있고 화면이 실제로 바뀌는 서로 다른 수의 개수. "
      "`rw [c]`, `rw [← c]`, 자리 고르기(`nth_rw`, 인자 지정), `rfl`, `induction x` 를 모두 셉니다.")
    w("- **불**: 그 자리에서 정방향 `rw` 가 통하는 카드와 가정의 수. 앱 손패에서 밝게 보이는 카드 수와 같은 뜻입니다.")
    w("- **좋은 수**: 그 수를 두고도 기준 수 안에 끝낼 수 있는 수의 개수. 수와 좋은 수가 같으면 그 자리에서는 무엇을 눌러도 손해가 없습니다.")
    w("- **좋은 수 비율**: 자리마다 (좋은 수 ÷ 수)를 내어 평균한 값. 낮을수록 아무거나 눌러서는 기준 수를 못 맞춥니다.")
    w("- **외길**: 모든 자리에서 둘 수 있는 수가 2개 이하. **거의 외길**: 자리의 3/4 이상이 그렇습니다. "
      "**좁음**: 그 밖에 수의 중앙값이 3 이하. **틀릴 수 없음**: 모든 자리에서 둘 수 있는 수가 전부 좋은 수입니다.")
    w("- **정돈**: 그 판의 손패에서 카드 1–3장을 끼운 `simp only [...]`. \"1수\"는 첫 화면에서 한 번에 끝나는 장착이 있다는 뜻이고, "
      "\"끼면 N수\"는 장착 하나를 정해 모범 풀이 중간중간 「정돈」으로 건너뛸 때의 가장 짧은 길이입니다(모범 풀이 경로 위에서만 찾은 상한).")
    w("")
    w("## 요약")
    w("")
    w("| 판 | 이름 | 종류 | 기준 | 최단 | 손패 | 수(최소·중앙·최대) | 수가 1–2개인 자리 | 불이 0–1장인 자리 | 좋은 수(중앙) | 좋은 수 비율 | 정돈 1수 | 정돈 끼면 | 표시 |")
    w("| --- | --- | --- | ---: | --- | ---: | --- | --- | --- | ---: | ---: | --- | --- | --- |")
    for s in stages:
        if "unsupported" in s:
            w(f"| {s['id']} | {s['name']} | {s['kind']} | {s['par']} | | | | | | | | | | 모델 밖: {s['unsupported']} |")
            continue
        steps = s["steps"]
        mv = [x["moves"] for x in steps]
        narrow = sum(1 for m in mv if m <= 2)
        dark = sum(1 for x in steps if x["lit"] <= 1)
        known = [x for x in steps if x["good"] is not None]
        if known:
            good_txt = fmt(median([x["good"] for x in known])) + ("?" if s["branchingCutOff"] else "")
            share_txt = f"{100 * sum(x['good'] / x['moves'] for x in known) / len(known):.0f}%" + ("?" if s["branchingCutOff"] else "")
        else:
            good_txt = share_txt = "?"
        sh = s["shorter"]
        if sh["proof"]:
            shortest = f"**{len(sh['proof'])}**" + ("" if sh["exhausted"] else " 이하")
        elif sh["exhausted"]:
            shortest = str(s["par"])
        else:
            shortest = f"{sh['noProofUpTo'] + 1}–{s['par']} (끊김)"
        t = s.get("tidy")
        if t is None:
            one, with_tidy = ("잠김" if s["tidyLocked"] else "–"), "–"
        else:
            when = "" if s["tidySlotsFirstPlay"] else " (다시 풀 때)"
            one = (f"**있음** {len(t['oneMove'])}가지{when}" if t["oneMove"] else "없음") + (" (끊김)" if t["cutOff"] else "")
            b = t["best"]
            with_tidy = f"{b['moves']}수{when}" if b["loadout"] else "그대로"
        w(f"| {s['id']} | {s['name']} | {s['kind']} | {s['par']} | {shortest} | {s['hand']} | "
          f"{min(mv)}·{fmt(median(mv))}·{max(mv)} | {narrow}/{len(steps)} | {dark}/{len(steps)} | "
          f"{good_txt} | {share_txt} | {one} | {with_tidy} | {', '.join(flags_of(s))} |")
    w("")

    def section(title, pick, line):
        rows = [s for s in stages if "unsupported" not in s and pick(s)]
        w(f"## {title}")
        w("")
        if not rows:
            w("없습니다.")
        for s in rows:
            w(f"- **{s['id']} {s['name']}**: {line(s)}")
        w("")

    section("선택지가 거의 없는 판", lambda s: {"외길", "거의 외길", "좁음"} & set(flags_of(s)),
            lambda s: f"{sum(1 for x in s['steps'] if x['moves'] <= 2)}/{len(s['steps'])} 자리에서 둘 수 있는 수가 2개 이하, "
                      f"그중 {sum(1 for x in s['steps'] if x['moves'] == 1)} 자리는 1개뿐. "
                      f"불이 켜지는 카드가 1장 이하인 자리 {sum(1 for x in s['steps'] if x['lit'] <= 1)}/{len(s['steps'])} "
                      f"(손패 {s['hand']}장, {', '.join(f for f in flags_of(s) if f in ('외길', '거의 외길', '좁음'))})")
    section("「정돈」 한 수에 끝나는 판", lambda s: s.get("tidy") and s["tidy"]["oneMove"],
            lambda s: ("" if s["tidySlotsFirstPlay"] else "(처음 풀 때는 슬롯이 없고, 다시 풀 때) ")
                      + f"{len(s['tidy']['oneMove'])}가지 장착. 가장 작은 것: `simp only [{', '.join(s['tidy']['oneMove'][0])}]`")
    section("「정돈」으로 많이 줄어드는 판", lambda s: s.get("tidy") and not s["tidy"]["oneMove"] and s["tidy"]["best"]["loadout"]
            and s["tidy"]["best"]["moves"] <= s["par"] - 2,
            lambda s: ("" if s["tidySlotsFirstPlay"] else "(다시 풀 때) ")
                      + f"기준 {s['par']}수가 {s['tidy']['best']['moves']}수로. `simp only [{', '.join(s['tidy']['best']['loadout'])}]` 를 "
                      + ", ".join(f"{i}수 뒤" if i else "첫 화면" for i in s["tidy"]["best"]["usedAt"]) + "에 씀")
    section("기준 수보다 짧은 풀이", lambda s: s["shorter"]["proof"],
            lambda s: f"기준 {s['par']}수, {len(s['shorter']['proof'])}수 풀이"
                      + ("" if s["shorter"]["exhausted"] else " (탐색이 끊겨 더 짧은 것이 있을 수 있음)")
                      + (" · Lean 확인 " + ("통과" if s["shorter"].get("leanOk") else "**실패**") if "leanOk" in s["shorter"] else "")
                      + f": `{'`, `'.join(s['shorter']['proof'])}`")
    cut = [s for s in stages if "unsupported" not in s and not s["shorter"]["exhausted"] and not s["shorter"]["proof"]]
    if cut:
        w("탐색이 끊겨 확인하지 못한 판: "
          + ", ".join(f"{s['id']}({s['shorter']['noProofUpTo']}수 이하 풀이 없음까지 확인)" for s in cut) + ".")
        w("")

    odd = [(s, o) for s in stages for o in s.get("verify", {}).get("oddMoves", [])]
    problems = [(s, p) for s in stages for p in s.get("verify", {}).get("problems", [])]
    if meta["server"]:
        w("## 모델과 Lean 의 대조")
        w("")
        if problems:
            w("**어긋난 곳이 있습니다. 아래 판의 분기 수와 최단 수는 믿지 마세요.**")
            w("")
            for s, p in problems:
                w(f"- {s['id']}: {p}")
        else:
            w("어긋난 곳이 없습니다.")
        w("")
        blanks, nested = {}, 0
        for s, o in odd:
            if o["tactic"].startswith("induction"):
                nested += 1
            else:
                key = re.sub(r"^nth_rw \d+", "nth_rw n", o["tactic"])
                blanks.setdefault(key, []).append((s["id"], o["after"], o["goals"]))
        if nested:
            w(f"모델이 다루지 않는 겹친 `induction`(화면에 `k✝`, `ih✝` 가 생김)은 {nested}곳에서 Lean 이 받았습니다. "
              "이런 수를 섞은 풀이는 최단 수 탐색에 들어 있지 않습니다.")
            w("")
        if blanks:
            w("Lean 서버는 받지만 모델이 수로 치지 않는 `rw` 가 있습니다. 거꾸로 쓸 때 빈칸을 채울 수 없는 카드라서 "
              "화면에 `?m` 이 든 목표와 `MyNat` 이라는 목표가 생깁니다. 카드로 조립할 수 있는 줄이니 앱에서 어떻게 보이는지 따로 확인할 만합니다.")
            w("")
            for key, where in sorted(blanks.items()):
                sid, after, goals = where[0]
                w(f"- `{key}`: {len(where)}곳. 예: {sid} {after}수 뒤 → `{goals}`")
            w("")

    w("## 판별 자세히")
    w("")
    for s in stages:
        if "unsupported" in s:
            continue
        w(f"### {s['id']} {s['name']} ({s['kind']}, 기준 {s['par']}수)")
        w("")
        w("| 자리 | 화면(첫 목표) | 모범 풀이 | 수 | 불 | 좋은 수 | 기준 수를 넘기는 수 |")
        w("| ---: | --- | --- | ---: | ---: | --- | --- |")
        for i, x in enumerate(s["steps"]):
            if x["good"] is None:
                good, bad = "?", ""
            else:
                good = str(x["good"])
                wrong = [m for m in x["allMoves"] if m not in x["goodMoves"]]
                bad = ", ".join(f"`{m}`" for m in wrong[:4]) + (f" 외 {len(wrong) - 4}" if len(wrong) > 4 else "")
            w(f"| {i} | `{x['goal']}` | `{x['played']}` | {x['moves']} | {x['lit']} | {good} | {bad} |")
        w("")
        t = s.get("tidy")
        if t and t["best"]["loadout"]:
            w(f"「정돈」: 한 수 장착 {len(t['oneMove'])}가지, 가장 짧게는 `simp only [{', '.join(t['best']['loadout'])}]` 로 {t['best']['moves']}수.")
            w("")
    with open(path, "w", encoding="utf-8") as fh:
        fh.write("\n".join(L).rstrip() + "\n")


# ───────────────────────────── main ─────────────────────────────

def merged(path, meta, fresh, order):
    """The stages of the report at `path` with `fresh` put in their place, in catalog order.

    A new world then costs its own stages, not the whole fourteen minutes. The old report must have been made
    the same way (with or without the server, same search limit); stages that left the catalog are dropped.
    Stages that were not rerun keep the numbers of the content they were audited with: rerun everything
    (no --stage) when cards or earlier stages changed, since those change other stages' hands.
    """
    try:
        with open(path, encoding="utf-8") as fh:
            old = json.load(fh)
    except FileNotFoundError:
        sys.exit(f"--merge: there is no {path} to merge into")
    same = {k: v for k, v in meta.items() if k != "contentVersion"}
    if {k: old["meta"].get(k) for k in same} != same:
        sys.exit(f"--merge: {path} was made with {old['meta']}, this run is {meta}. Run it the same way, or without --merge")
    by_id = {s["id"]: s for s in old["stages"]}
    by_id.update({s["id"]: s for s in fresh})
    return [by_id[i] for i in order if i in by_id]


def main():
    argv = sys.argv[1:]
    server = None
    if "--" in argv:
        cut = argv.index("--")
        argv, server = argv[:cut], argv[cut + 1:]
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0], usage=__doc__)
    ap.add_argument("--worlds", default="export/worlds.json")
    ap.add_argument("--stage", action="append", default=[])
    ap.add_argument("--seconds", type=float, default=60, help="search limit per stage, for branching and for par each")
    ap.add_argument("--tidy-seconds", type=float, default=600)
    ap.add_argument("--jobs", type=int, default=os.cpu_count() or 1)
    ap.add_argument("--out", default="../../docs/level-audit")
    ap.add_argument("--no-tidy", action="store_true")
    ap.add_argument("--no-verify", action="store_true")
    ap.add_argument("--merge", action="store_true",
                    help="with --stage: keep the other stages of the report already in --out and replace only the given ones")
    try:
        args = ap.parse_args(argv)
    except SystemExit:
        sys.exit(2)
    with open(args.worlds, encoding="utf-8") as fh:
        catalog = json.load(fh)
    opts = {"seconds": args.seconds, "tidy_seconds": args.tidy_seconds, "server": server,
            "tidy": not args.no_tidy, "verify": not args.no_verify}
    slots_all = max((s["reward"]["tidySlots"] for s in catalog["stages"]), default=0)
    jobs, earned = [], 0
    for stage in catalog["stages"]:
        if not args.stage or stage["id"] in args.stage:
            jobs.append((stage, catalog["cards"], opts, earned, slots_all))
        earned = max(earned, stage["reward"]["tidySlots"])
    if not jobs:
        sys.exit("no such stage")
    t0 = time.time()
    results = []
    with ProcessPoolExecutor(max_workers=max(1, min(args.jobs, len(jobs)))) as pool:
        for r in pool.map(audit_stage, jobs):
            results.append(r)
            print(f"{r['id']}: {', '.join(flags_of(r)) or 'ok'}"
                  f" ({r.get('modelSeconds', 0)} s model, {r.get('serverSeconds', 0)} s Lean)", flush=True)
    for r in results:  # timings change from run to run; keep them out of the files that go into git
        r.pop("modelSeconds", None)
        r.pop("serverSeconds", None)
    meta = {"contentVersion": catalog["contentVersion"], "seconds": args.seconds, "server": bool(server),
            "tidy": bool(server) and not args.no_tidy}
    if args.merge and args.stage:
        results = merged(os.path.join(args.out, "report.json"), meta, results, [s["id"] for s in catalog["stages"]])
    result = {"meta": meta, "stages": results}
    os.makedirs(args.out, exist_ok=True)
    with open(os.path.join(args.out, "report.json"), "w", encoding="utf-8") as fh:
        json.dump(result, fh, ensure_ascii=False, indent=1)
        fh.write("\n")
    write_report(result, os.path.join(args.out, "REPORT.md"))
    bad = sum(len(r.get("verify", {}).get("problems", [])) for r in results)
    bad += sum(1 for r in results if r.get("shorter", {}).get("leanOk") is False)
    print(f"wrote {args.out}/REPORT.md and report.json in {time.time() - t0:.0f} s; model/Lean disagreements: {bad}")
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
