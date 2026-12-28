import subprocess,sys,re,os,time
ADB=os.path.expandvars(r"%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe")
def sh(*a): return subprocess.run([ADB,"shell",*a],capture_output=True).stdout.decode("utf-8","replace")
def nodes():
    sh("uiautomator","dump","/sdcard/u.xml"); x=sh("cat","/sdcard/u.xml"); r=[]
    for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
        t,d,a,b,c,e=m.groups()
        if t or d: r.append((t or "@"+d,int(a),int(b),int(c),int(e)))
    return r
def dump():
    for t,a,b,c,e in nodes(): print(f"{t}  [{a},{b}][{c},{e}]".replace("&#10;"," / "))
def tap(s,nth=0,exact=False):
    ms=[n for n in nodes() if (n[0].lstrip("@")==s if exact else s in n[0])]
    if len(ms)<=nth: print("NOT FOUND:",s); print([n[0] for n in nodes()][:40]); sys.exit(1)
    t,a,b,c,e=ms[nth]; sh("input","tap",str((a+c)//2),str((b+e)//2)); pass
def shot(name):
    with open(os.path.join(os.path.dirname(__file__),"shots",name+".png"),"wb") as f: f.write(subprocess.run([ADB,"exec-out","screencap","-p"],capture_output=True).stdout)
i=1; a=sys.argv
while i<len(a):
    c=a[i]
    if c=="dump": dump(); i+=1
    elif c=="tap": tap(a[i+1]); time.sleep(1.2); i+=2
    elif c=="tapx": tap(a[i+1],exact=True); time.sleep(1.2); i+=2
    elif c=="tapn": tap(a[i+1],int(a[i+2])); time.sleep(1.2); i+=3
    elif c=="xy": sh("input","tap",a[i+1],a[i+2]); time.sleep(1.2); i+=3
    elif c=="shot": shot(a[i+1]); i+=2
    elif c=="back": sh("input","keyevent","4"); time.sleep(1); i+=1
    elif c=="sleep": time.sleep(float(a[i+1])); i+=2
    elif c=="type": sh("input","text",a[i+1]); time.sleep(.5); i+=2
    else: break
def has(s): return any(n[0].lstrip("@")==s for n in nodes())
def pick(name):
    ns=nodes()
    if any(n[0]=="@카드 서랍 펼치기" for n in ns): tap("카드 서랍 펼치기"); time.sleep(1); ns=nodes()
    if any(n[0]=="@찾는 글자 지우기" for n in ns): tap("찾는 글자 지우기"); time.sleep(.6)
    for attempt in range(4):
        tap("카드 찾기"); time.sleep(.6); sh("input","text",name); time.sleep(1)
        ms=[n for n in nodes() if n[0]==name and n[2]>1000]
        if ms: break
        tap("찾는 글자 지우기"); time.sleep(.6)
    if not ms: print("CARD NOT FOUND",name); sys.exit(1)
    t,a,b,c,e=ms[0]; sh("input","tap",str((a+c)//2),str((b+e)//2)); time.sleep(1.2)
def chip(s):
    # 입문 월드의 단추는 "바꿔 쓰기 · rw" 처럼 우리말 이름이 앞에 붙는다
    hit=lambda t: t==s or t.endswith("· "+s)
    ms=[n for n in nodes() if hit(n[0])]
    if not ms:
        row=[n for n in nodes() if n[0].split("· ")[-1] in ("rfl","rw")]
        if row: sh("input","swipe","900",str(row[-1][2]+30),"200",str(row[-1][2]+30),"300"); time.sleep(1)
        ms=[n for n in nodes() if hit(n[0])]
    if not ms: print("CHIP NOT FOUND",s); sys.exit(1)
    t,x1,y1,x2,y2=ms[-1] if s!="적용" else ms[0]; sh("input","tap",str((x1+x2)//2),str((y1+y2)//2))
def play(tac):
    if tac=="rfl": chip("rfl"); time.sleep(.8)
    elif tac=="intro": chip("intro"); time.sleep(.8)
    elif tac.startswith("exact ") or tac.startswith("apply "):
        w=tac.split(); chip(w[0]); time.sleep(.8); pick(w[1])
        if len(w)==4:
            ms=[n for n in nodes() if n[0]==w[3] and 1100<n[2]<1560]
            if not ms: print("TOGGLE NOT FOUND",w[3]); sys.exit(1)
            t,x1,y1,x2,y2=ms[0]; sh("input","tap",str((x1+x2)//2),str((y1+y2)//2)); time.sleep(.8)
        print("TRAY:",[n[0] for n in nodes() if 1100<n[2]<1560][:9])
    elif " at " in tac and tac.startswith("rw "):
        m=re.match(r"rw \[(\w+)\] at (\w+)$",tac); chip("rw"); time.sleep(.8); pick(m.group(1))
        ms=[n for n in nodes() if n[0]==m.group(2) and 1100<n[2]<1560]
        if not ms: print("TOGGLE NOT FOUND",m.group(2)); sys.exit(1)
        t,x1,y1,x2,y2=ms[0]; sh("input","tap",str((x1+x2)//2),str((y1+y2)//2)); time.sleep(.8)
        print("TRAY:",[n[0] for n in nodes() if 1100<n[2]<1560][:9])
    elif tac.startswith("induction "):
        v=tac.split()[1]
        if not any(n[0]=="변수 고르기" for n in nodes()): chip("induction"); time.sleep(.8)
        ms=[n for n in nodes() if n[0]==v and 1150<n[2]<1500]; t,a1,b,c,e=ms[0]; sh("input","tap",str((a1+c)//2),str((b+e)//2)); time.sleep(.8)
    else:
        place=None
        if "@" in tac: tac,place=tac.split("@")
        m=re.match(r"rw \[(← )?(\w+)\]$",tac)
        chip("rw"); time.sleep(.8); pick(m.group(2))
        if m.group(1): tap("←",exact=True); time.sleep(.8)
        if place:
            ps=[n for n in nodes() if n[0].startswith("자리 ")]
            print("PLACES:",[n[0].replace(" "," ") for n in ps])
            ms=[n for n in ps if n[0].replace(" "," ").split(" · ",1)[1]==place]
            if not ms: print("PLACE NOT FOUND",place); sys.exit(1)
            t,x1,y1,x2,y2=ms[0]; sh("input","tap",str((x1+x2)//2),str((y1+y2)//2)); time.sleep(1); shot("place-"+m.group(2)); print("TRAY:",[n[0].replace(" "," ") for n in nodes() if 1000<n[2]<1500][:10])
    if not NOAPPLY: chip("적용"); time.sleep(1.5)
if a[1]=="play":
    ts=[t for t in a[2:] if t!="noapply"]
    for k,t in enumerate(ts):
        NOAPPLY = a[-1]=="noapply" and k==len(ts)-1
        play(t)
    ns=nodes(); print("STATE:",[n[0] for n in ns if 230<n[2]<600][:8]); sys.exit(0)
def nxt(name):
    time.sleep(1)
    ns=[n[0] for n in nodes()]
    if any("탭해서 닫기" in t for t in ns): tap("탭해서 닫기"); time.sleep(1.2)
    shot(name+"-clear"); print("CLEAR:", [t for t in (n[0] for n in nodes())][:9])
    tap("다음:"); time.sleep(3); shot(name+"-next")
    ns=[n[0] for n in nodes()]; print("NEXT:", ns[:6])
    if "확인" in ns: tap("확인"); time.sleep(1)
if a[1]=="nxt": nxt(a[2])
