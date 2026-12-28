import os, sys, subprocess, json
garden = sys.argv[1]
libdir = subprocess.run(['lean', '--print-libdir'], capture_output=True, text=True).stdout.strip()
roots = [libdir, os.path.join(garden, '.lake/build/lib/lean')]
def closure(mods):
    r = subprocess.run(['lake', 'env', 'lean', '--run', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'Closure.lean')] + mods, cwd=garden, capture_output=True, text=True)
    if r.returncode: print(r.stderr[:2000])
    return [l for l in r.stdout.split('\n') if l]
def size(mod, exts=('.olean', '.ir.sig', '.ir')):
    rel = mod.replace('.', '/')
    t = {}
    for root in roots:
        if os.path.exists(os.path.join(root, rel + '.olean')):
            for e in exts:
                p = os.path.join(root, rel + e)
                if os.path.exists(p): t[e] = os.path.getsize(p)
            break
    return t
def total(mods):
    t = {}
    for m in mods:
        for e, s in size(m).items(): t[e] = t.get(e, 0) + s
    t['all'] = sum(t.values()); t['modules'] = len(mods)
    return t
base = closure(['Garden.World.Canopy'])
withSpike = closure(['Garden.World.Canopy', 'Garden.Spike.Hard', 'Garden.Spike.Deriv', 'Garden.Spike.Limit', 'Garden.Spike.Dim'])
out = {'shipped today (Garden worlds + Init pieces)': total(base)}
spike = [m for m in withSpike if m not in base]
out['spike modules'] = {m: size(m) for m in spike}
out['spike total'] = total(spike)
out['existing world modules'] = {m: size(m) for m in base if m.startswith('Garden.')}
for extra in (['Init.Grind'], ['Init.Grind.Ring.Basic'], ['Init.Grind.Ring.CommSolver'], ['Init.Grind.Ordered.Ring']):
    try:
        c = closure(['Garden.World.Canopy'] + extra)
        add = [m for m in c if m not in base]
        out['added by ' + extra[0]] = total(add)
    except Exception as e:
        out['added by ' + extra[0]] = str(e)
print(json.dumps(out, indent=1))
