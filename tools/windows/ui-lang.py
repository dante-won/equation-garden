# 언어를 가리지 않는 화면 조작 도구. tools/windows/ui.py 는 한국어 글자로 단추를 찾으므로 다른 언어에서는 쓸 수 없다.
# 이 도구는 단추를 리소스 이름으로 찾는다: 저장소의 strings.xml 과 game.properties 에서 그 언어의 글자를 읽어 화면에서 찾는다.
#
#   python tools/windows/ui-lang.py <언어> <명령> [인자] ...      언어: ko en ja zh es de fr pt ru id
#
#   setlang <언어>        앱 언어를 바꾼다(adb shell cmd locale set-app-locales)
#   stop / clear / start  앱을 멈춘다 / 앱 데이터를 지운다 / 앱을 켠다
#   dump                  화면의 글자와 자리.   dumpf <이름>  그것을 <언어>-<이름>.txt 로 적는다
#   shot <이름>           캡처. $UI_LANG_OUT(없으면 ./shots) 에 <언어>-<이름>.png 로 둔다
#   taps <strings 이름>   strings.xml 의 그 문구가 든 곳을 탭(자리표시 앞뒤의 가장 긴 조각으로 찾는다). tapsx 는 똑같은 것만
#   tapg <game 키>        game.properties 의 그 문구가 든 곳을 탭
#   try <strings 이름>    있으면 탭하고 없으면 넘어간다
#   tap / tapx <글자>     글자로 탭(Lean 이름처럼 언어와 상관없는 것)
#   world <월드 id>       정원에서 그 월드의 등불을 탭.   lantern <n>  지도에서 아래에서 n 번째 등불을 탭
#   tab <garden|inventory|settings>   아래 탭
#   garden                어느 화면에 있든 정원으로 돌아간다(앱은 닫힐 때의 화면으로 다시 켜진다)
#   chip <택틱>           택틱 줄의 단추(줄을 밀어 찾는다).   chipg <game 키>  이름이 번역되는 단추(tidy.label)
#   hyp <이름>            손패의 가정 카드.   play "rw [h]"  카드로 한 수 두기.   apply  적용
#   long <글자>, swipe x1 y1 x2 y2, xy x y, back, sleep <초>, type <글자>
#   shotto <경로>         캡처를 그 경로에 둔다(스토어용 캡처: tools/windows/store-shots.sh)
#   handtab <월드 id>     손패의 탭(그 월드의 카드).   handswipe <left|right> <n>   손패 줄을 민다
#   card <이름>           손패 줄을 밀어 그 카드를 찾아 탭한다(검색을 쓰지 않으므로 키보드가 뜨지 않는다)
#   target <h>            조립대의 대상 스위치(목표 | h).   place "a + b"   바꿀 자리 단추
#   scrollto <글자> <y>   그 글자가 든 첫 줄이 y 에 오도록 천천히 민다.
#   drag x1 y1 x2 y2 <ms> <멈춤 ms>   그 시간 동안 밀고, 멈췄다가 뗀다(멈춤이 0 이면 튕긴다. 멈춤은 UI_LANG_RAW 일 때만 듣는다)
#   pause <초>            쉰다. 터치 기록에는 "pause" 로 남는다
#   replay <기록> <간격>  UI_LANG_TAPLOG=<파일> 로 적어 둔 터치를 그 간격(초)으로 다시 누른다. 녹화할 때 쓴다:
#                         한 번은 화면을 읽어 가며 눌러 자리를 적고(예행), 진행을 되돌린 뒤 녹화하면서 그대로 다시 누른다
#
# UI_LANG_RAW=/dev/input/eventN 을 주면 터치를 `input tap` 대신 진짜 입력 장치에 적어 넣는다(tools/windows/touch.sh, su 필요).
# 터치 표시(show_touches)는 그렇게 넣은 터치에만 그려진다. 녹화할 때 쓴다.
#
# 보기: 처음 켠 화면부터 입문 1판까지를 영어로
#   python tools/windows/ui-lang.py en stop clear setlang en start 9 shot intro1 taps game_intro_next taps game_intro_start \
#       tapsx garden_start sleep 2.5 taps intro_ok taps coach_next chip rfl apply sleep 1.5 shot clear1
import subprocess, sys, re, os, time, io
import xml.etree.ElementTree as ET
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8", errors="replace")
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))).replace(os.sep, "/")
OUT = os.environ.get("UI_LANG_OUT", os.path.join(os.getcwd(), "shots"))
os.makedirs(OUT, exist_ok=True)
ADB = os.path.expandvars(r"%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe")
PKG = "org.comseung.mylean"
B = chr(92)
LANG = sys.argv[1]

def unesc(s):
    s = s.replace(B + "n", "\n").replace(B + "'", "'").replace(B + '"', '"')
    return re.sub(re.escape(B) + r"u([0-9A-Fa-f]{4})", lambda m: chr(int(m.group(1), 16)), s)

def load_strings(lang):
    p = f"{R}/shared/src/commonMain/composeResources/values-{lang}/strings.xml"
    d = {}
    for e in ET.parse(p).getroot():
        if e.tag == "string": d[e.get("name")] = unesc(e.text or "")
    return d

def load_props(lang):
    p = f"{R}/core/model/src/main/resources/org/comseung/mylean/core/model/text/game{'_' + lang if lang != 'ko' else ''}.properties"
    d = {}
    for line in open(p, encoding="utf-8"):
        line = line.rstrip("\r\n")
        if not line.strip() or line.lstrip().startswith("#"): continue
        k, _, v = line.partition("=")
        d[k.strip()] = unesc(v)
    return d

KS, KG = load_strings("ko"), load_props("ko")
LS = dict(KS); LS.update(load_strings(LANG))
LG = dict(KG); LG.update(load_props(LANG))

def head(s):
    """Longest literal piece of a resource string (the part before or after the placeholders)."""
    parts = [p.strip() for p in re.split(r"%\d+\$[sd]", s)]
    return max(parts, key=len)

def S(k): return head(LS[k])
def G(k): return head(LG[k])

import json
_w = json.load(open(f"{R}/lean-exp2/garden/export/worlds.json", encoding="utf-8"))
WORLD = {w["id"]: w["name"] for w in _w["worlds"]}
if LANG != "ko":
    _t = json.load(open(f"{R}/content/text/worlds_text_{LANG}.json", encoding="utf-8"))
    WORLD.update({k: v["name"] for k, v in _t["worlds"].items() if v.get("name")})

def sh(*a): return subprocess.run([ADB, "shell", *a], capture_output=True).stdout.decode("utf-8", "replace")

TAPLOG = os.environ.get("UI_LANG_TAPLOG")
# UI_LANG_RAW=/dev/input/eventN (the touch screen): touches are written to the input device by tools/windows/touch.sh
# instead of `input tap`. Only those show up as touch dots (show_touches). Needs su and the script in /data/local/tmp.
RAW = os.environ.get("UI_LANG_RAW")

def touch_cmd(a, press=None):
    """The command that runs on the device for one touch: tap x y | swipe x1 y1 x2 y2 ms [hold] | keyevent n."""
    if RAW and a[0] == "tap": return "sh /data/local/tmp/touch.sh %s tap %s %s %s" % (RAW, a[1], a[2], press or 90)
    # a swipe that stops before the finger lifts does not fling, so it scrolls the same distance every time
    if RAW and a[0] == "swipe": return "sh /data/local/tmp/touch.sh %s swipe %s %s" % (RAW, " ".join(a[1:6]), a[6] if len(a) > 6 else 120)
    if a[0] == "tap" and press: return "input swipe %s %s %s %s %s" % (a[1], a[2], a[1], a[2], press)
    return "input " + " ".join(a[:6])

def inp(*a):
    """Every touch goes through here. With UI_LANG_TAPLOG set the touches are also written to that file, for `replay`."""
    if TAPLOG:
        with open(TAPLOG, "a", encoding="utf-8") as f: f.write(" ".join(a) + "\n")
    if RAW: sh("su 0 sh -c '%s'" % touch_cmd(a))
    else: sh(touch_cmd(a))

def nodes():
    for _ in range(3):
        sh("uiautomator", "dump", "/sdcard/u.xml"); x = sh("cat", "/sdcard/u.xml")
        if "<node" in x: break
        time.sleep(1)
    r = []
    for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x):
        t, d, a, b, c, e = m.groups()
        t = t.replace("&#10;", "\n").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", '"').replace("&apos;", "'")
        d = d.replace("&#10;", "\n").replace("&amp;", "&").replace("&quot;", '"').replace("&apos;", "'")
        if t or d: r.append((t or "@" + d, int(a), int(b), int(c), int(e)))
    return r

def dump():
    for t, a, b, c, e in nodes(): print(f"{t}  [{a},{b}][{c},{e}]".replace("\n", " / "))

def find(s, exact=False, ns=None):
    ns = ns if ns is not None else nodes()
    norm = lambda t: t.lstrip("@").replace("\u00a0", " ")
    s = s.replace("\u00a0", " ")
    return [n for n in ns if (norm(n[0]) == s if exact else s in norm(n[0]))]

def tapn(n): inp("tap", str((n[1] + n[3]) // 2), str((n[2] + n[4]) // 2))

def tap(s, nth=0, exact=False, must=True):
    ms = find(s, exact)
    if len(ms) <= nth:
        if must:
            print("NOT FOUND:", s); print([n[0] for n in nodes()][:60]); sys.exit(1)
        return False
    tapn(ms[nth]); return True

def shot(name):
    with open(os.path.join(OUT, f"{LANG}-{name}.png"), "wb") as f:
        f.write(subprocess.run([ADB, "exec-out", "screencap", "-p"], capture_output=True).stdout)

def shotto(path):
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    with open(path, "wb") as f:
        f.write(subprocess.run([ADB, "exec-out", "screencap", "-p"], capture_output=True).stdout)

def chip(tac):
    hit = lambda t: t == tac or t.endswith("· " + tac)
    KNOWN = ("rfl", "rw", "induction", "use", "exact", "intro", "apply", "contradiction", "cases", "left", "right", "obtain", "nth_rw")
    def row():
        return [n for n in nodes() if n[0].split("· ")[-1].split(" ")[0] in KNOWN and n[2] > 1300]
    ms = [n for n in nodes() if hit(n[0])]
    # the tactic row scrolls sideways: look to the right, then back to the left
    for dx in [(900, 300)] * 5 + [(300, 900)] * 8:
        if ms: break
        r = row()
        if not r: break
        y = r[-1][2] + 30
        inp("swipe", str(dx[0]), str(y), str(dx[1]), str(y), "300"); time.sleep(1)
        ms = [n for n in nodes() if hit(n[0])]
    if not ms: print("CHIP NOT FOUND", tac); print([n[0] for n in nodes()][:60]); sys.exit(1)
    tapn(ms[-1])

def apply_():
    ms = find(LS["tray_apply"], exact=True)
    if not ms: print("APPLY NOT FOUND"); print([n[0] for n in nodes()][:60]); sys.exit(1)
    tapn(ms[0])

def drawer_top(ns=None):
    """Top of the card hand: the bar that opens the drawer. The tabs sit 175px under it and the cards 370px."""
    ms = find(LS["drawer_open"], True, ns)
    return ms[0][2] if ms else 1700

def hand_swipe(direction, n=1):
    y = str(drawer_top() + 370)
    for _ in range(n):
        if direction == "left": inp("swipe", "900", y, "250", y, "400")
        else: inp("swipe", "250", y, "900", y, "400")
        time.sleep(.9)

def hand_tab(world):
    # 손패 탭은 월드 이름(예전) 또는 카드 묶음 이름(1.9 부터: "pow 12")으로 적힌다. 둘 다 찾는다.
    name = WORLD[world]
    for _ in range(5):
        ns = nodes(); top = drawer_top(ns)
        ms = [n for n in ns if (name in n[0] or n[0].split(" ")[0] == world) and top < n[2] < top + 260 and n[3] < 1070]
        if ms: tapn(ms[0]); return
        y = str(top + 175)
        inp("swipe", "900", y, "400", y, "400"); time.sleep(.8)
    print("HAND TAB NOT FOUND", name); sys.exit(1)

def hand_card(name, tries=7):
    """A card of the open hand tab, swiped into view. None when the tab does not hold it."""
    for k in range(tries):
        ns = nodes(); top = drawer_top(ns)
        ms = [n for n in ns if n[0] == name and n[2] > top and n[1] > 20 and n[3] < 1060]
        if ms: return ms[0]
        if k < tries - 1:
            y = str(top + 370)
            inp("swipe", "900", y, "450", y, "500"); time.sleep(.9)
    return None

def target_(h):
    """The target switch in the tray: goal | h."""
    ms = [n for n in nodes() if n[0] == h and 1000 < n[2] < 1560]
    if not ms: print("TARGET NOT FOUND", h); sys.exit(1)
    tapn(ms[0])

def place_(expr):
    pre = LS["goal_place"].split("%1$d")[0]
    norm = lambda t: t.replace("\u00a0", " ")
    ps = [n for n in nodes() if norm(n[0]).lstrip("@").startswith(pre) and " · " in norm(n[0])]
    ms = [n for n in ps if norm(n[0]).split(" · ", 1)[1] == expr]
    if not ms: print("PLACE NOT FOUND", expr, [norm(n[0]) for n in ps]); sys.exit(1)
    tapn(ms[0])

def scroll_to(text, y):
    """Drag the page slowly (no fling) until the first thing with that text below y sits at y."""
    for _ in range(6):
        ms = [n for n in nodes() if text in n[0] and n[2] > y - 200]
        if not ms: print("SCROLL TARGET NOT FOUND", text); sys.exit(1)
        d = ms[0][2] - y
        if abs(d) < 8: return
        step = max(-900, min(900, d + (24 if d > 0 else -24)))      # the first pixels of a drag are eaten by the touch slop
        y0 = 1500 if step > 0 else 900
        inp("swipe", "540", str(y0), "540", str(y0 - step), str(max(600, abs(step) * 3))); time.sleep(1.2)

def replay(path, gap):
    """The touches of a rehearsal (UI_LANG_TAPLOG), again, one about every <gap> seconds like a hand. `pause s` lines wait longer."""
    import random, tempfile
    rnd = random.Random(7); lines = []
    for line in open(path, encoding="utf-8"):
        w = line.split()
        if not w: continue
        if w[0] == "pause": lines.append("sleep %s" % w[1]); continue
        lines.append(touch_cmd(w, press=110))       # a short press: the touch dot stays long enough to see
        lines.append("sleep %.2f" % max(0.05, gap + rnd.uniform(-0.12, 0.15)))
    # one shell on the device runs it all, so the pace does not depend on adb
    with tempfile.NamedTemporaryFile("w", suffix=".sh", delete=False, newline="\n", encoding="utf-8") as f: f.write("\n".join(lines) + "\n")
    subprocess.run([ADB, "push", f.name.replace(os.sep, "/"), "/data/local/tmp/replay.sh"], capture_output=True); os.unlink(f.name)
    print(sh(("su 0 " if RAW else "") + "sh /data/local/tmp/replay.sh").strip())

def pick(name):
    ns = nodes()
    if find(LS["drawer_open"], True, ns): tap(LS["drawer_open"], exact=True); time.sleep(1); ns = nodes()
    if find(LS["search_clear"], True, ns): tap(LS["search_clear"], exact=True); time.sleep(.6)
    ms = []
    for attempt in range(4):
        tap(LS["search_field"]); time.sleep(.6); sh("input", "text", name); time.sleep(1)
        ms = [n for n in nodes() if n[0] == name and n[2] > 1000]
        if ms: break
        tap(LS["search_clear"], exact=True, must=False); time.sleep(.6)
    if not ms: print("CARD NOT FOUND", name); sys.exit(1)
    tapn(ms[0]); time.sleep(1.2)

def play(tac, noapply=False):
    if tac in ("rfl", "intro", "contradiction", "left", "right"): chip(tac); time.sleep(.8)
    elif tac.startswith("induction ") or tac.startswith("cases "):
        w = tac.split(); chip(w[0]); time.sleep(.8)
        ms = [n for n in nodes() if n[0] == w[1] and 1150 < n[2] < 1500]; tapn(ms[0]); time.sleep(.8)
    else:
        # rw [x] / rw [← x] / exact x / apply x, each with an optional " at h" and an optional place "@a + b"
        place = None
        if "@" in tac: tac, place = tac.split("@")
        m = re.match(r"(rw|exact|apply) \[?(← )?(\w+)\]?(?: at (\w+))?$", tac)
        if not m: print("CANNOT PLAY", tac); sys.exit(1)
        chip(m.group(1)); time.sleep(.8)
        # a hypothesis card sits in the hand; a theorem card is found through the drawer
        hs = [n for n in nodes() if n[0] == m.group(3) and n[2] > 1500]
        if hs: tapn(hs[0]); time.sleep(1)
        else: pick(m.group(3))
        if m.group(2): tap("←", exact=True); time.sleep(.8)
        if m.group(4): target_(m.group(4)); time.sleep(.8)
        if place: place_(place); time.sleep(1)
    if not noapply: apply_(); time.sleep(1.5)

a = sys.argv; i = 2
while i < len(a):
    c = a[i]
    if c == "dump": dump(); i += 1
    elif c == "dumpf":
        with open(os.path.join(OUT, f"{LANG}-{a[i + 1]}.txt"), "w", encoding="utf-8") as f:
            for t, x1, y1, x2, y2 in nodes(): f.write(f"{t}  [{x1},{y1}][{x2},{y2}]".replace(chr(10), " / ") + chr(10))
        i += 2
    elif c == "tap": tap(a[i + 1]); time.sleep(1.2); i += 2
    elif c == "tapx": tap(a[i + 1], exact=True); time.sleep(1.2); i += 2
    elif c == "tapn": tap(a[i + 1], int(a[i + 2])); time.sleep(1.2); i += 3
    elif c == "taps": tap(S(a[i + 1])); time.sleep(1.2); i += 2          # by strings.xml key
    elif c == "tapsx": tap(LS[a[i + 1]], exact=True); time.sleep(1.2); i += 2
    elif c == "tapg": tap(G(a[i + 1])); time.sleep(1.2); i += 2          # by game.properties key
    elif c == "try": tap(S(a[i + 1]), must=False); time.sleep(1.0); i += 2
    elif c == "xy": inp("tap", a[i + 1], a[i + 2]); time.sleep(1.2); i += 3
    elif c == "long":
        n = find(a[i + 1])[0]; x, y = (n[1] + n[3]) // 2, (n[2] + n[4]) // 2
        inp("swipe", str(x), str(y), str(x), str(y), "900"); time.sleep(1.2); i += 2
    elif c == "swipe": inp("swipe", a[i + 1], a[i + 2], a[i + 3], a[i + 4], "300"); time.sleep(1); i += 5
    elif c == "drag": inp("swipe", a[i + 1], a[i + 2], a[i + 3], a[i + 4], a[i + 5], a[i + 6]); time.sleep(.6); i += 7
    elif c == "shot": shot(a[i + 1]); i += 2
    elif c == "shotto": shotto(a[i + 1]); i += 2
    elif c == "handtab": hand_tab(a[i + 1]); time.sleep(1); i += 2
    elif c == "handswipe": hand_swipe(a[i + 1], int(a[i + 2])); i += 3
    elif c == "card":
        n = hand_card(a[i + 1])
        if not n: print("CARD NOT IN HAND", a[i + 1]); sys.exit(1)
        tapn(n); time.sleep(1); i += 2
    elif c == "target": target_(a[i + 1]); time.sleep(.8); i += 2
    elif c == "place": place_(a[i + 1]); time.sleep(1); i += 2
    elif c == "scrollto": scroll_to(a[i + 1], int(a[i + 2])); i += 3
    elif c == "pause":
        if TAPLOG:
            with open(TAPLOG, "a", encoding="utf-8") as f: f.write("pause %s\n" % a[i + 1])
        time.sleep(float(a[i + 1])); i += 2
    elif c == "replay": replay(a[i + 1], float(a[i + 2])); i += 3
    elif c == "back": inp("keyevent", "4"); time.sleep(1); i += 1
    elif c == "sleep": time.sleep(float(a[i + 1])); i += 2
    elif c == "type": sh("input", "text", a[i + 1]); time.sleep(.5); i += 2
    elif c == "chip": chip(a[i + 1]); time.sleep(1); i += 2
    elif c == "chipg": chip(LG[a[i + 1]]); time.sleep(1); i += 2
    elif c == "apply": apply_(); time.sleep(1.5); i += 1
    elif c == "pick": pick(a[i + 1]); i += 2
    elif c == "play": play(a[i + 1]); i += 2
    elif c == "playn": play(a[i + 1], noapply=True); i += 2
    elif c == "setlang": print(sh("cmd", "locale", "set-app-locales", PKG, "--locales", a[i + 1]).strip()); time.sleep(2.5); i += 2
    elif c == "stop": sh("am", "force-stop", PKG); time.sleep(.5); i += 1
    elif c == "clear": sh("pm", "clear", PKG); time.sleep(.5); i += 1
    elif c == "start": sh("am", "start", "-n", PKG + "/.MainActivity"); time.sleep(float(a[i + 1]) if i + 1 < len(a) and re.match(r"[\d.]+$", a[i + 1]) else 6); i += 2 if i + 1 < len(a) and re.match(r"[\d.]+$", a[i + 1]) else 1
    elif c == "hyp":
        ms = sorted([n for n in nodes() if n[0] == a[i + 1]], key=lambda n: -n[2])
        if not ms: print("HYP NOT FOUND", a[i + 1]); sys.exit(1)
        tapn(ms[0]); time.sleep(1.2); i += 2
    elif c == "world":
        pre = LS["tree_world_description"].split("%2$s")[0].replace("%1$s", WORLD[a[i + 1]])
        ms = [n for n in nodes() if n[0].startswith("@" + pre)]
        if not ms: print("WORLD NOT FOUND", pre); print([n[0] for n in nodes()][:40]); sys.exit(1)
        tapn(ms[0]); time.sleep(1.2); i += 2
    elif c == "lantern":
        back = "@" + LS["action_back"]
        ms = sorted([n for n in nodes() if n[0].startswith("@") and n[0] != back and ", " in n[0] or n[0].startswith("@") and "、" in n[0] or n[0].startswith("@") and "，" in n[0]], key=lambda n: -n[2])
        k = int(a[i + 1]) - 1
        if len(ms) <= k: print("LANTERN NOT FOUND", k, [n[0] for n in ms]); sys.exit(1)
        tapn(ms[k]); time.sleep(1.2); i += 2
    elif c == "tab": tap(LS["tab_" + a[i + 1]], exact=True); time.sleep(1.5); i += 2
    elif c == "garden":
        # the app comes back on the screen it was closed on: walk back until the bottom tabs show, then open the garden tab
        for _ in range(6):
            if find(LS["tab_garden"], True): tap(LS["tab_garden"], exact=True); break
            if not tap(S("intro_ok"), must=False): inp("keyevent", "4")
            time.sleep(1.5)
        time.sleep(1.2); i += 1
    elif c == "has": print("HAS" if find(a[i + 1]) else "NO", a[i + 1]); i += 2
    else: print("unknown command", c); sys.exit(2)
