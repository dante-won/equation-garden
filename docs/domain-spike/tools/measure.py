#!/usr/bin/env python3
"""Measures the spike stages: moves, kinds of move, widest goal, moves outside the game's set.

usage: measure.py <garden dir> <Spike source dir> <out.json>
For every `theorem … := by` it writes an instrumented copy (a `trace_state` before every
move, `rfl` replaced by the game's `with_reducible rfl`), compiles it and reads the goals back.
"""
import json, os, re, subprocess, sys

garden, src, out = sys.argv[1], sys.argv[2], sys.argv[3]
VAR = re.compile(r'^[\w\s✝\']+ : (K|V|F|MyNat|Ev|RV|M2|Subsp|Lin|α|Type|V → V|MyNat → K|Grp α|CRing α)$')
ALLOWED = [
    (r'^rfl$', 'rfl'),
    (r'^rw \[(← )?[^\],]+\]( at \w+)?$', 'rw'),
    (r'^nth_rw \d+ \[(← )?[^\],]+\]( at \w+)?$', 'nth_rw'),
    (r'^exact \S.*$', 'exact'),
    (r'^intro( \S+)?$', 'intro'),
    (r'^apply [^@]+ at \w+$', 'apply at'),
    (r'^apply \S.*$', 'apply'),
    (r'^induction \w+$', 'induction'),
    (r'^cases \w+$', 'cases'),
    (r'^contradiction$', 'contradiction'),
    (r'^use .+$', 'use'),
    (r'^obtain \w+$', 'obtain'),
    (r'^left$', 'left'), (r'^right$', 'right'),
    (r'^simp only \[[^\]]+\]$', 'tidy'),
    (r'^have \w+ := .+$', 'have'),
]
def kind(t):
    for rx, k in ALLOWED:
        if re.match(rx, t): return k
    return None

results = []
for fn in sorted(os.listdir(src)):
    if not fn.endswith('.lean'): continue
    lines = open(os.path.join(src, fn), encoding='utf-8').read().split('\n')
    world = '?'; stages = []; outl = []; i = 0; linemap = {}
    while i < len(lines):
        l = lines[i]
        m = re.match(r'^--@ world: (.*)$', l)
        if m: world = m.group(1)
        m = re.match(r'^theorem (\S+) (.*) := by$', l)
        outl.append(l)
        if l.strip() == 'namespace Dom' and not any('format.width' in x for x in outl):
            outl.append('set_option format.width 100000')
        if m:
            st = dict(file=fn, world=world, name=m.group(1), statement=re.sub(r'\s+', ' ', m.group(2)), moves=[], goals=[], outside=[])
            i += 1
            while i < len(lines) and lines[i].startswith('  ') and lines[i].strip():
                t = lines[i].strip()
                if t.startswith('--'):
                    outl.append(lines[i]); i += 1; continue
                k = kind(t)
                if k is None: st['outside'].append(t)
                st['moves'].append((t, k or 'OUTSIDE'))
                outl.append('  trace_state')
                linemap[len(outl)] = (len(stages), len(st['moves']) - 1)
                outl.append('  with_reducible rfl' if t == 'rfl' else lines[i])
                i += 1
            stages.append(st)
            continue
        i += 1
    if not stages: continue
    mfile = os.path.join(garden, 'Garden', 'Spike', 'M_' + fn)
    open(mfile, 'w', encoding='utf-8').write('\n'.join(outl))
    p = subprocess.run(['lake', 'env', 'lean', '--json', mfile], cwd=garden, capture_output=True, text=True)
    os.remove(mfile)
    errs = []
    for jl in p.stdout.split('\n'):
        if not jl.startswith('{'): continue
        msg = json.loads(jl)
        ln = msg['pos']['line']
        if msg['severity'] == 'error':
            errs.append(f"{fn}:{ln}: {msg['data'][:300]}")
            continue
        if ln in linemap:
            si, mi = linemap[ln]
            block = msg['data'].split('\n\n')[0].split('\n')
            hyps = [x for x in block if not x.startswith('⊢') and not x.startswith('case ')]
            tgt = ' '.join(x.strip() for x in block[len([x for x in block if not x.startswith('⊢')]) - 0:]) if False else \
                  ' '.join(x.strip() for x in block[next(k for k, x in enumerate(block) if x.startswith('⊢')):])[2:]
            hyps = hyps[:next(k for k, x in enumerate(block) if x.startswith('⊢'))]
            props = [h.strip() for h in hyps if not VAR.match(h.strip())]
            stages[si]['goals'].append(dict(target=tgt, hyps=props, ngoals=len(msg['data'].split('\n\n'))))
    for e in errs: print('ERROR', e)
    for st in stages:
        st['n'] = len(st['moves'])
        st['kinds'] = {}
        for _, k in st['moves']: st['kinds'][k] = st['kinds'].get(k, 0) + 1
        st['widestTarget'] = max((len(g['target']) for g in st['goals']), default=0)
        st['widestTargetText'] = max((g['target'] for g in st['goals']), key=len, default='')
        st['widestHyp'] = max((len(h) for g in st['goals'] for h in g['hyps']), default=0)
        st['maxHyps'] = max((len(g['hyps']) for g in st['goals']), default=0)
        st['startTarget'] = st['goals'][0]['target'] if st['goals'] else ''
        st['complete'] = len(st['goals']) == st['n']
        results.append(st)
    print(fn, len(stages), 'stages', 'errors:', len(errs))
json.dump(results, open(out, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
