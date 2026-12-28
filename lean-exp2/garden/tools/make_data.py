#!/usr/bin/env python3
"""Builds the data bundle the server needs at run time (gardendata.zip).

usage: make_data.py --server <garden-server for this PC> --root <dir> [--root <dir>…]
                    --out <dir> [--no-ir] [--worlds <worlds.json>]

Give the same --root list the server runs with on the PC: the Lean toolchain's
`lib/lean` (see `lean --print-libdir`) and this project's `.lake/build/lib/lean`.

The script asks the server which modules it loaded, copies only their public
`.olean` files plus the small `.ir.sig` files (and `.ir`, unless --no-ir), then
starts the server on the copy alone to prove that nothing is missing.
`.olean` files do not depend on the CPU, so a bundle made on a PC works on arm64
as long as the Lean version is the same.
With --worlds, the `contentVersion` of that worlds.json (see `lake exe export-content`)
is copied into MANIFEST.json, so the app can tell that the two belong together.
"""
import argparse, hashlib, json, os, shutil, subprocess, sys, zipfile

EXTS = [".olean", ".ir.sig", ".ir"]


def ask(argv, requests):
    p = subprocess.Popen(argv, stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True)
    out, _ = p.communicate("".join(json.dumps(r) + "\n" for r in requests))
    return [json.loads(l) for l in out.splitlines() if l.strip()]


def copy_module(mod, roots, out, exts):
    rel = mod.replace(".", os.sep)
    for root in roots:
        if os.path.exists(os.path.join(root, rel + ".olean")):
            for ext in exts:
                src = os.path.join(root, rel + ext)
                if os.path.exists(src):
                    dst = os.path.join(out, rel + ext)
                    os.makedirs(os.path.dirname(dst), exist_ok=True)
                    shutil.copyfile(src, dst)
            return True
    return False


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--server", required=True)
    ap.add_argument("--root", action="append", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--no-ir", action="store_true", help="leave out the .ir files (interpreter fallback)")
    ap.add_argument("--worlds", help="worlds.json written by export-content")
    a = ap.parse_args()
    exts = [e for e in EXTS if not (a.no_ir and e == ".ir")]

    roots = sum((["--root", r] for r in a.root), [])
    replies = ask([a.server] + roots + ["--ir", "sig"], [{"cmd": "modules"}])
    if not replies or replies[0].get("event") != "ready":
        sys.exit(f"server did not start: {replies}")
    modules = replies[1]["modules"]
    lean_version = replies[0]["lean"]

    data = os.path.join(a.out, "gardendata")
    shutil.rmtree(data, ignore_errors=True)
    for mod in modules:
        if not copy_module(mod, a.root, data, exts):
            sys.exit(f"cannot find {mod} under {a.root}")

    # Start the server on the copy alone. A module that is needed only for its IR
    # is not in the list above, so add what the server reports as missing.
    modes = ["sig"] if a.no_ir else ["sig", "all"]
    for mode in modes:
        for _ in range(50):
            replies = ask([a.server, "--root", data, "--ir", mode], [{"cmd": "ping"}])
            if replies and replies[0].get("event") == "ready":
                break
            msg = replies[0].get("message", "") if replies else ""
            mod = msg.rsplit(" ", 1)[-1] if "missing data file for module" in msg else None
            if not mod or not copy_module(mod, a.root, data, exts):
                sys.exit(f"the bundle does not start with --ir {mode}: {msg}")
        else:
            sys.exit("gave up adding modules")

    files = sorted(os.path.relpath(os.path.join(d, f), data)
                   for d, _, fs in os.walk(data) for f in fs)
    digest = hashlib.sha256()
    sizes = {}
    for f in files:
        with open(os.path.join(data, f), "rb") as fh:
            b = fh.read()
        digest.update(f.encode() + b"\0" + b)
        kind = ".ir.sig" if f.endswith(".ir.sig") else os.path.splitext(f)[1]
        sizes[kind] = sizes.get(kind, 0) + len(b)
    version = f"{lean_version}-{digest.hexdigest()[:12]}"
    manifest = {"version": version, "lean": lean_version, "modules": modules,
                "files": len(files), "bytes": sum(sizes.values()), "bytesByKind": sizes}
    if a.worlds:
        with open(a.worlds, encoding="utf-8") as fh:
            manifest["contentVersion"] = json.load(fh)["contentVersion"]
    with open(os.path.join(data, "MANIFEST.json"), "w") as fh:
        json.dump(manifest, fh, indent=1)

    zip_path = os.path.join(a.out, "gardendata.zip")
    with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for f in ["MANIFEST.json"] + files:
            # fixed timestamps so the same input gives the same zip
            info = zipfile.ZipInfo(f.replace(os.sep, "/"), date_time=(2020, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            with open(os.path.join(data, f), "rb") as fh:
                z.writestr(info, fh.read(), compresslevel=9)
    print(json.dumps(manifest, indent=1))
    print(f"{zip_path}: {os.path.getsize(zip_path)} bytes zipped, {manifest['bytes']} bytes unpacked")


main()
