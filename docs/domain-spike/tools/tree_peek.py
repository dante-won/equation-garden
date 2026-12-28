import json, subprocess, sys
repl = sys.argv[1]
p = subprocess.Popen([repl], stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True, encoding='utf-8')
def ask(req):
    p.stdin.write(json.dumps(req, ensure_ascii=False) + '\n'); p.stdin.flush()
    while True:
        r = json.loads(p.stdout.readline())
        if r.get('event') == 'ready': continue
        return r
def shape(t):
    if 'args' in t: return '(' + str(t.get('op')) + ' ' + ' '.join(shape(a) for a in t['args']) + ')'
    return t.get('var') or t.get('lit') or ('<' + t.get('str', '?') + '>')
for i, name in enumerate(sys.argv[2:]):
    r = ask({'cmd': 'openLevel', 'id': i, 'theorem': name})
    g = r['goals'][0]
    print(name, '|', g['target'], '|', [h['name'] + ' : ' + h['type'] for h in g['hyps']])
    print('   tree:', shape(g['tree']) if 'tree' in g else None)
    r2 = ask({'cmd': 'applicableCards', 'id': 100 + i, 'stateId': r['stateId'], 'goal': 0})
    print('   applicableCards:', str({k: v for k, v in r2.items() if k not in ('us', 'id')})[:300])
ask({'cmd': 'shutdown'})
