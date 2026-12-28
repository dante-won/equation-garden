import json,sys
# usage: seed.py worlds.json out.sql world1,world2,... [extra stage ids...] [draft=<stage id>:<n>] [clear=<table>] [set=<name>=<value>]
#   draft=mul.10:2   leaves that stage half played: the first 2 moves of its reference solution are on the board when it opens
#   clear=settings   empties that table first (settings: card intros and coach marks show again; loadout: the Tidy slots)
#   set=intro.seen=true   writes a row of the settings table (the game intro has been seen)
w=json.load(open(sys.argv[1],encoding='utf-8')); worlds=set(sys.argv[3].split(',')) if sys.argv[3] else set()
rest=sys.argv[4:]
extra=set(a for a in rest if '=' not in a)
drafts=[a[6:].rsplit(':',1) for a in rest if a.startswith('draft=')]
sets=[a[4:].split('=',1) for a in rest if a.startswith('set=')]
clears=[a[6:] for a in rest if a.startswith('clear=')]
q=lambda s: "'"+s.replace("'","''")+"'"
out=["DELETE FROM stage_record;","DELETE FROM draft;"]
head=len(out)+len(clears)
for t in clears:
    assert t in ("settings","loadout","custom_theorem"), t
    out.append("DELETE FROM %s;"%t)
by={s['id']:s for s in w['stages']}
for i,s in enumerate(w['stages']):
    if s['world'] in worlds or s['id'] in extra:
        out.append("INSERT OR REPLACE INTO stage_record(stageId,stars,moves,hintUsed,script,contentVersion,clearedAt) VALUES(%s,3,%d,0,%s,%s,%d);"%(q(s['id']),len(s['solution']),q(json.dumps(s['solution'],ensure_ascii=False)),q(w['contentVersion']),1700000000000+i*1000))
n=len(out)-head
for sid,k in drafts:
    out.append("INSERT OR REPLACE INTO draft(stageId,lines,hintUsed,updatedAt) VALUES(%s,%s,0,1700000999000);"%(q(sid),q(json.dumps(by[sid]['solution'][:int(k)],ensure_ascii=False))))
for name,value in sets:
    out.append("INSERT OR REPLACE INTO settings(name,value) VALUES(%s,%s);"%(q(name),q(value)))
open(sys.argv[2],'w',encoding='utf-8').write("\n".join(out)+"\n"); print(n,"records")
