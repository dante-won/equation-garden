#!/usr/bin/env python3
"""usage: stats.py <worlds.json> <recordings/stages dir> <spike.json> <probe.json> <out dir>
Writes stats.md (distributions per world, existing vs spike) and stages.md (one row per spike stage)."""
import json, os, sys, statistics as S
worlds, recdir, spikef, probef, out = sys.argv[1:6]
w = json.load(open(worlds, encoding='utf-8'))
VARS = {'MyNat'}
def widths_from_recording(sid):
    p = os.path.join(recdir, sid + '.jsonl'); tw = hw = 0
    if not os.path.exists(p): return None, None
    for l in open(p, encoding='utf-8'):
        try: r = json.loads(l)
        except Exception: continue
        for g in r.get('goals', []) or []:
            tw = max(tw, len(g.get('target', '')))
            for h in g.get('hyps', []):
                if h['type'] not in VARS: hw = max(hw, len(h['name'] + ' : ' + h['type']))
    return tw, hw
def dist(xs):
    xs = sorted(xs)
    if not xs: return '-'
    return f"{xs[0]} / {S.median(xs):g} / {xs[-1]}"
rows = {}; ex_all = dict(par=[], stmt=[], tw=[], hw=[])
order = []
for wd in w['worlds']:
    order.append(wd['id'])
for st in w['stages']:
    tw, hw = widths_from_recording(st['id'])
    r = rows.setdefault(st['world'], dict(par=[], stmt=[], tw=[], hw=[]))
    stmt = len(st['goal']['target'])
    r['par'].append(st['par']); r['stmt'].append(stmt)
    if tw is not None: r['tw'].append(tw); r['hw'].append(hw)
    for k, v in (('par', st['par']), ('stmt', stmt), ('tw', tw), ('hw', hw)):
        if v is not None: ex_all[k].append(v)
EXMAX = {k: max(v) for k, v in ex_all.items()}
spike = json.load(open(spikef, encoding='utf-8'))
probe = {p['name']: p for p in json.load(open(probef, encoding='utf-8'))}
srows = {}; sorder = []
for st in spike:
    if st['world'] not in srows: sorder.append(st['world'])
    r = srows.setdefault(st['world'], dict(par=[], stmt=[], tw=[], hw=[], over=[]))
    r['par'].append(st['n']); r['stmt'].append(len(st['startTarget'])); r['tw'].append(st['widestTarget']); r['hw'].append(st['widestHyp'])
    flags = []
    if st['n'] > EXMAX['par']: flags.append('moves')
    if st['widestTarget'] > EXMAX['tw']: flags.append('goal width')
    if st['widestHyp'] > EXMAX['hw']: flags.append('hyp width')
    st['over'] = flags
    if flags: r['over'].append(st['name'])
L = []
L.append('## Existing worlds (worlds.json + protocol/recordings/stages)\n')
L.append('min / median / max. "statement" = characters of the goal the stage opens with; "widest goal" and "widest hyp" = the longest goal / hypothesis line seen anywhere in the stage recording.\n')
L.append('| world | stages | moves (par) | statement | widest goal | widest hyp |\n|---|---|---|---|---|---|')
for wid in order:
    r = rows.get(wid)
    if r: L.append(f"| {wid} | {len(r['par'])} | {dist(r['par'])} | {dist(r['stmt'])} | {dist(r['tw'])} | {dist(r['hw'])} |")
L.append(f"| **all** | {len(ex_all['par'])} | {dist(ex_all['par'])} | {dist(ex_all['stmt'])} | {dist(ex_all['tw'])} | {dist(ex_all['hw'])} |")
L.append('\n## Spike sub-worlds\n')
L.append('| sub-world | stages | moves | statement | widest goal | widest hyp | over the existing maximum |\n|---|---|---|---|---|---|---|')
for wid in sorder:
    r = srows[wid]
    L.append(f"| {wid} | {len(r['par'])} | {dist(r['par'])} | {dist(r['stmt'])} | {dist(r['tw'])} | {dist(r['hw'])} | {', '.join(r['over']) or '-'} |")
allp = [s['n'] for s in spike]
L.append(f"| **all** | {len(spike)} | {dist(allp)} | {dist([len(s['startTarget']) for s in spike])} | {dist([s['widestTarget'] for s in spike])} | {dist([s['widestHyp'] for s in spike])} | |")
L.append(f"\nExisting maxima used for the flags: moves {EXMAX['par']}, widest goal {EXMAX['tw']}, widest hyp {EXMAX['hw']}.\n")
# percentiles of existing
def pct(xs, q):
    xs = sorted(xs); return xs[min(len(xs) - 1, int(q * len(xs)))]
L.append(f"Existing 90th percentile: moves {pct(ex_all['par'], .9)}, widest goal {pct(ex_all['tw'], .9)}, widest hyp {pct(ex_all['hw'], .9)}. "
         f"Spike 90th percentile: moves {pct(allp, .9)}, widest goal {pct([s['widestTarget'] for s in spike], .9)}, widest hyp {pct([s['widestHyp'] for s in spike], .9)}.\n")
open(os.path.join(out, 'stats.md'), 'w', encoding='utf-8', newline='\n').write('\n'.join(L) + '\n')
T = ['| sub-world | stage | statement | moves | which moves | widest goal (chars) | widest hyp | outside the allowed set | game server replay |\n|---|---|---|---|---|---|---|---|---|']
for st in spike:
    kinds = ', '.join(f"{k}×{v}" if v > 1 else k for k, v in st['kinds'].items())
    pr = probe.get(st['name'], {})
    rep = 'ok' if pr.get('ok') and pr.get('done') else ('refused: `' + str((pr.get('error') or {}).get('step')) + '` (' + str((pr.get('error') or {}).get('kind')) + ' ' + str((pr.get('error') or {}).get('name')) + ')')
    outside = '; '.join('`' + o + '`' for o in st['outside']) or '-'
    over = (' ⚠ ' + '/'.join(st['over'])) if st['over'] else ''
    T.append(f"| {st['world']} | {st['name']} | `{st['statement']}` | {st['n']}{over} | {kinds} | {st['widestTarget']}: `{st['widestTargetText']}` | {st['widestHyp']} | {outside} | {rep} |")
open(os.path.join(out, 'stages.md'), 'w', encoding='utf-8', newline='\n').write('\n'.join(T) + '\n')
# move usage
use = {}
for st in spike:
    for k in st['kinds']: use.setdefault(k, set()).add(st['name'])
print({k: len(v) for k, v in use.items()})
print('have:', sorted(use.get('have', [])))
print('tidy:', sorted(use.get('tidy', [])))
print('value args:', [s['name'] for s in spike if any(('rw [' in t and ' ' in t[t.index('[')+1:t.index(']')].replace('← ','')) for t, _ in s['moves'])])
print(open(os.path.join(out, 'stats.md'), encoding='utf-8').read())
