#!/usr/bin/env python3
"""Replays every spike stage through the real game server (garden-repl) under the game's rules.

usage: engine_probe.py <garden-repl> <spike.json> <Spike source dir> <out.json>
Cards in hand: every Dom theorem (rule cards and stages) plus the MyNat cards. Reports the
first move the server refuses in each stage.
"""
import json, os, re, subprocess, sys
repl, spike, src, out = sys.argv[1:5]
stages = json.load(open(spike, encoding='utf-8'))
cards = set()
for fn in os.listdir(src):
    if fn.endswith('.lean'):
        for m in re.finditer(r'^theorem (\S+) ', open(os.path.join(src, fn), encoding='utf-8').read(), re.M):
            cards.add('Dom.' + m.group(1))
cards |= {'MyNat.zero_add', 'MyNat.add_zero', 'MyNat.le_succ_of_le'}
tactics = ['rfl', 'rw', 'nth_rw', 'exact', 'intro', 'apply', 'at', 'induction', 'cases', 'contradiction',
           'use', 'obtain', 'left', 'right', 'tidy', 'have', 'constructor', 'unfold']
p = subprocess.Popen([repl], stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True, encoding='utf-8')
def ask(req):
    p.stdin.write(json.dumps(req, ensure_ascii=False) + '\n'); p.stdin.flush()
    while True:
        r = json.loads(p.stdout.readline())
        if r.get('event') == 'ready': continue
        return r
r = ask({'cmd': 'start', 'id': 0, 'customTheorems': []})
print('start:', {k: r[k] for k in r if k != 'us'})
res = []; n = 1
for st in stages:
    r = ask({'cmd': 'openLevel', 'id': n, 'theorem': 'Dom.' + st['name'], 'cards': sorted(cards), 'tactics': tactics, 'tidy': sorted(cards)}); n += 1
    rec = dict(name=st['name'], world=st['world'], ok=False, failedAt=None, error=None, done=False, proofOk=None)
    if not r.get('ok'):
        rec['error'] = dict(step='openLevel', **r.get('error', {})); res.append(rec); continue
    rec['openTarget'] = r['goals'][0]['target']; rec['openHyps'] = r['goals'][0]['hyps']
    rec['hasTree'] = 'tree' in r['goals'][0]
    sid = r['stateId']
    for i, (t, _) in enumerate(st['moves']):
        r = ask({'cmd': 'runTactic', 'id': n, 'stateId': sid, 'tactic': t}); n += 1
        if not r.get('ok'):
            rec['failedAt'] = i; rec['error'] = dict(step=t, **r.get('error', {})); break
        sid = r['stateId']
        rec['done'] = r.get('done', False); rec['proofOk'] = r.get('proofOk')
    else:
        rec['ok'] = True
    res.append(rec)
ask({'cmd': 'shutdown'})
json.dump(res, open(out, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
okc = sum(1 for x in res if x['ok'] and x['done'])
print('stages:', len(res), 'replayed to the end:', okc)
for x in res:
    if not (x['ok'] and x['done']):
        e = x['error'] or {}
        print('-', x['name'], '| step', x['failedAt'], '|', e.get('step'), '|', e.get('kind'), '|', (e.get('message') or '')[:160].replace('\n', ' '), '|', e.get('name'))
