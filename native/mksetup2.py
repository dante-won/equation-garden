import json, os, sys, shutil
src, dst, prefix, allf, out = sys.argv[1:6]
allmods = set(open(allf).read().split())
arts = {}; total = 0
for dp, dn, fn in os.walk(os.path.join(src, 'Init')):
    for f in fn:
        if f.endswith('.olean'):
            rel = os.path.relpath(os.path.join(dp, f), src)
            arts[rel[:-6].replace('/', '.')] = rel
arts['Init'] = 'Init.olean'
res = {}
for mod, rel in arts.items():
    parts = [rel] + ([rel + '.server', rel + '.private'] if mod in allmods else [])
    for p in parts:
        os.makedirs(os.path.dirname(os.path.join(dst, p)) or dst, exist_ok=True)
        shutil.copy(os.path.join(src, p), os.path.join(dst, p)); total += os.path.getsize(os.path.join(dst, p))
    base = rel[:-6]
    irp = [base + '.ir.sig', base + '.ir'] if os.path.exists(os.path.join(src, base + '.ir.sig')) else [base + '.ir']
    for p in irp:
        shutil.copy(os.path.join(src, p), os.path.join(dst, p)); total += os.path.getsize(os.path.join(dst, p))
    res[mod] = [[os.path.join(prefix, p) for p in parts], [os.path.join(prefix, p) for p in irp]]
json.dump({"name": "Main", "isModule": False, "importArts": res, "dynlibs": [], "plugins": [], "options": {}}, open(out, 'w'))
print(len(res), total)
