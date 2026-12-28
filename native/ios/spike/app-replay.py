#!/usr/bin/env python3
"""Replays recorded sessions inside GardenSpike.app in the booted simulator and compares the answers.

usage: app-replay.py <repo root> [--only <text>] [--limit N]

One app launch per session (a fresh server each time, like record_golden.py --check).
"""
import json, os, statistics, subprocess, sys

args = sys.argv[1:]
repo = args[0]
only = args[args.index("--only") + 1] if "--only" in args else None
limit = int(args[args.index("--limit") + 1]) if "--limit" in args else None
sys.path.insert(0, os.path.join(repo, "protocol", "tools"))
import record_golden as rg

APP = "org.comseung.mylean.spike"
version = json.load(open(os.path.join(repo, "lean-exp2", "garden", "export", "worlds.json"), encoding="utf-8"))["contentVersion"]
names = []
for sub in ("golden/recorded", "recordings/stages"):
    for f in sorted(os.listdir(os.path.join(repo, "protocol", sub))):
        if f.endswith(".jsonl"):
            names.append(sub + "/" + f)
if only:
    names = [n for n in names if only in n]
if limit:
    names = names[:limit]
container = subprocess.check_output(["xcrun", "simctl", "get_app_container", "booted", APP, "data"], text=True).strip()
docs = os.path.join(container, "Documents")
problems, stats = 0, []
for name in names:
    flat = name.replace("/", "_")
    for ext in (".out", ".stats"):
        try:
            os.remove(os.path.join(docs, flat + ext))
        except FileNotFoundError:
            pass
    subprocess.run(["xcrun", "simctl", "launch", "--console", "booted", APP, name, version],
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=600)
    want = open(os.path.join(repo, "protocol", name), encoding="utf-8").read().split("\n")[:-1]
    try:
        got = open(os.path.join(docs, flat + ".out"), encoding="utf-8").read().split("\n")[:-1]
        stats.append(json.load(open(os.path.join(docs, flat + ".stats"))))
    except FileNotFoundError:
        print(name, "NO OUTPUT")
        problems += 1
        continue
    # Requests went out as recorded; answers are made stable the way the recorder does.
    got = [g if i % 2 == 1 else rg.stable(g, version) for i, g in enumerate(got)]
    bad = [i for i in range(max(len(want), len(got)))
           if i >= len(want) or i >= len(got) or rg.comparable(want[i]) != rg.comparable(got[i])]
    if bad:
        problems += 1
        print(name, "DIFFERENT at line", bad[0] + 1)
        print("   file:", want[bad[0]][:300] if bad[0] < len(want) else "(nothing)")
        print("   app :", got[bad[0]][:300] if bad[0] < len(got) else "(nothing)")
if stats:
    per = [s["totalMs"] / s["exchanges"] for s in stats if s["exchanges"]]
    print("sessions:", len(names), " exchanges:", sum(s["exchanges"] for s in stats))
    print("ready ms  median %.1f  max %.1f" % (statistics.median(s["readyMs"] for s in stats), max(s["readyMs"] for s in stats)))
    print("exchange ms  median of session means %.2f  slowest single %.1f" % (statistics.median(per), max(s["maxMs"] for s in stats)))
    print("footprint MB  median %.0f  max %.0f" % (statistics.median(s["footprintBytes"] for s in stats) / 2**20, max(s["footprintBytes"] for s in stats) / 2**20))
print("problems:", problems)
sys.exit(1 if problems else 0)
