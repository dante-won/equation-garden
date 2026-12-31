#!/usr/bin/env python3
"""Google Play 에 명령줄로 올린다(Play Developer API).

usage:
  publish.py status                      # 트랙과 버전을 읽기만 한다. 아무것도 바꾸지 않는다
  publish.py upload --aab <파일> [--track production] [--status draft]
                    [--name <출시명>] [--notes-dir <폴더>] [--add-listings <폴더>] [--also-track internal] [--commit]
  publish.py track --code <versionCode> --track internal [--name <출시명>] [--notes-dir <폴더>] [--commit]
  publish.py listing [--dir store/listing] [--fields full] [--add] [--commit]

upload 는 --commit 이 없으면 연습이다: AAB 를 올리고 트랙을 맞춘 뒤 Google 의 검사(validate)만 받고 버린다.
--commit 을 주면 저장한다. --status draft(기본)는 콘솔에 초안으로만 남고, 검토 제출은 콘솔에서 사람이 누른다.
--status completed 는 저장과 함께 전체 출시로 검토에 들어간다.
--also-track 은 같은 AAB 를 그 트랙에도 같은 제출 안에서 올린다(여러 번 줄 수 있다). 그 트랙의 상태는 늘 completed 다.
버전을 낼 때는 프로덕션과 내부 테스트에 함께 올린다: --track production --also-track internal (2026-12-21 에 정함).

track 은 이미 올라가 있는 versionCode 를 다른 트랙에 놓는다. AAB 를 다시 올리지 않는다(같은 versionCode 는 두 번 올릴 수 없다).
프로덕션에만 올린 버전을 내부 테스트에도 놓을 때 쓴다. --commit 이 없으면 검사만 받는다.

listing 은 스토어 등록정보의 글을 저장소의 것으로 맞춘다. <dir>/<언어>/ 의 title.txt, short_description.txt,
full_description.txt 를 읽어 지금 스토어의 글과 견주고, --fields 로 고른 것(title, short, full. 기본은 full) 가운데
다른 것만 바꾼다. --commit 이 없으면 무엇이 다른지 보이고 검사(validate)만 받는다. 그림은 건드리지 않는다.
스토어에 아직 없는 언어의 폴더는 건너뛴다. --add 를 주면 그 언어의 등록정보를 새로 만든다(제목, 짧은 설명, 긴 설명 셋이 다 있어야 한다).
그림을 따로 올리지 않은 언어에는 Play 가 기본 언어의 그림을 보여 준다.

upload 의 --add-listings <폴더> 는 같은 일을 버전을 올리는 그 제출 안에서 한다. 새 언어를 담은 버전과 그 언어의 등록정보를
한 번에 검토에 넣을 때 쓴다(제출을 둘로 나누면 앞의 것이 검토 중일 때 뒤의 것을 저장하게 된다). 새 언어의 출시 노트도 함께 실을 수 있다.

--notes-dir 폴더에는 언어마다 <언어>.txt 를 둔다(en-US.txt, ko-KR.txt ...). 한 파일은 500자까지다.

열쇠: 서비스 계정의 JSON 키. 저장소에 두지 않는다. 환경 변수 GARDEN_PLAY_KEY 가 없으면 ~/keys/play-publisher.json 을 쓴다.
준비: python3 -m venv ~/.venvs/play && ~/.venvs/play/bin/pip install google-api-python-client google-auth
"""
import argparse, os, socket, sys

from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.http import MediaFileUpload

PACKAGE = "org.comseung.mylean"
SCOPE = "https://www.googleapis.com/auth/androidpublisher"


def service():
    key = os.environ.get("GARDEN_PLAY_KEY") or os.path.expanduser("~/keys/play-publisher.json")
    if not os.path.isfile(key):
        sys.exit("서비스 계정 키가 없다: %s (GARDEN_PLAY_KEY 로 경로를 줄 수 있다)" % key)
    creds = service_account.Credentials.from_service_account_file(key, scopes=[SCOPE])
    socket.setdefaulttimeout(900)  # AAB 가 60MB 쯤이라 기본 60초로는 모자란다
    return build("androidpublisher", "v3", credentials=creds, cache_discovery=False)


def status(args):
    edits = service().edits()
    edit = edits.insert(packageName=PACKAGE, body={}).execute()["id"]
    try:
        tracks = edits.tracks().list(packageName=PACKAGE, editId=edit).execute().get("tracks", [])
        for t in tracks:
            releases = t.get("releases", [])
            if not releases:
                print("%-12s (버전 없음)" % t["track"])
            for r in releases:
                print("%-12s %-10s %s  codes=%s" % (
                    t["track"], r.get("status", "?"), r.get("name", ""), ",".join(r.get("versionCodes", []))))
        bundles = edits.bundles().list(packageName=PACKAGE, editId=edit).execute().get("bundles", [])
        print("bundles: %s" % (", ".join(str(b["versionCode"]) for b in bundles) or "(없음)"))
    finally:
        edits.delete(packageName=PACKAGE, editId=edit).execute()  # 읽기만 했으니 버린다


def read_notes(folder):
    notes = []
    for name in sorted(os.listdir(folder)):
        if not name.endswith(".txt"):
            continue
        text = open(os.path.join(folder, name), encoding="utf-8").read().strip()
        if len(text) > 500:
            sys.exit("%s: 출시 노트는 500자까지다(%d자)" % (name, len(text)))
        if text:
            notes.append({"language": name[:-4], "text": text})
    return notes


def add_listings(edits, edit, folder):
    """<folder>/<언어>/ 가운데 스토어에 아직 없는 언어의 등록정보를 만든다. 만든 언어의 목록을 돌려준다."""
    if not os.path.isdir(folder):
        sys.exit("폴더가 없다: %s" % folder)
    current = {l["language"] for l in
               edits.listings().list(packageName=PACKAGE, editId=edit).execute().get("listings", [])}
    added = []
    for lang in sorted(os.listdir(folder)):
        if lang in current or not os.path.isdir(os.path.join(folder, lang)):
            continue
        body = {"language": lang}
        for name, key, limit in LISTING_FIELDS.values():
            path = os.path.join(folder, lang, name)
            if not os.path.isfile(path):
                sys.exit("%s: 새 언어에는 %s 가 있어야 한다" % (lang, name))
            text = open(path, encoding="utf-8").read().strip()
            if not text or len(text) > limit:
                sys.exit("%s/%s: 1자에서 %d자까지다(%d자)" % (lang, name, limit, len(text)))
            body[key] = text
        edits.listings().update(packageName=PACKAGE, editId=edit, language=lang, body=body).execute()
        print("%s: 등록정보를 새로 만든다(제목 \"%s\")" % (lang, body["title"]))
        added.append(lang)
    return added


def upload(args):
    if not os.path.isfile(args.aab):
        sys.exit("AAB 가 없다: %s" % args.aab)
    notes = read_notes(args.notes_dir) if args.notes_dir else []
    edits = service().edits()
    edit = edits.insert(packageName=PACKAGE, body={}).execute()["id"]
    done = False
    try:
        media = MediaFileUpload(args.aab, mimetype="application/octet-stream", resumable=True)
        code = edits.bundles().upload(packageName=PACKAGE, editId=edit, media_body=media).execute()["versionCode"]
        print("올림: versionCode %s" % code)
        release = {"versionCodes": [str(code)], "status": args.status}
        if args.name:
            release["name"] = args.name
        if notes:
            release["releaseNotes"] = notes
        edits.tracks().update(packageName=PACKAGE, editId=edit, track=args.track,
                              body={"track": args.track, "releases": [release]}).execute()
        for extra in args.also_track:
            edits.tracks().update(packageName=PACKAGE, editId=edit, track=extra,
                                  body={"track": extra, "releases": [dict(release, status="completed")]}).execute()
        added = add_listings(edits, edit, args.add_listings) if args.add_listings else []
        if args.commit:
            edits.commit(packageName=PACKAGE, editId=edit).execute()
            done = True
            print("저장함: %s 트랙, %s, 출시 노트 %d개 언어, 새 등록정보 %d개 언어" % (args.track, args.status, len(notes), len(added)))
            for extra in args.also_track:
                print("저장함: %s 트랙, completed" % extra)
        else:
            edits.validate(packageName=PACKAGE, editId=edit).execute()
            print("연습 통과(validate). 저장하지 않았다. 실제로 올리려면 --commit 을 준다")
    finally:
        if not done:
            edits.delete(packageName=PACKAGE, editId=edit).execute()


def track(args):
    notes = read_notes(args.notes_dir) if args.notes_dir else []
    edits = service().edits()
    edit = edits.insert(packageName=PACKAGE, body={}).execute()["id"]
    done = False
    try:
        bundles = edits.bundles().list(packageName=PACKAGE, editId=edit).execute().get("bundles", [])
        if args.code not in [b["versionCode"] for b in bundles]:
            sys.exit("versionCode %d 은(는) 올라가 있지 않다" % args.code)
        release = {"versionCodes": [str(args.code)], "status": "completed"}
        if args.name:
            release["name"] = args.name
        if notes:
            release["releaseNotes"] = notes
        edits.tracks().update(packageName=PACKAGE, editId=edit, track=args.track,
                              body={"track": args.track, "releases": [release]}).execute()
        if args.commit:
            edits.commit(packageName=PACKAGE, editId=edit).execute()
            done = True
            print("저장함: %s 트랙, completed, versionCode %d, 출시 노트 %d개 언어" % (args.track, args.code, len(notes)))
        else:
            edits.validate(packageName=PACKAGE, editId=edit).execute()
            print("연습 통과(validate). 저장하지 않았다. 실제로 놓으려면 --commit 을 준다")
    finally:
        if not done:
            edits.delete(packageName=PACKAGE, editId=edit).execute()


LISTING_FIELDS = {  # 이름: (파일, API 필드, 글자 수 한도)
    "title": ("title.txt", "title", 30),
    "short": ("short_description.txt", "shortDescription", 80),
    "full": ("full_description.txt", "fullDescription", 4000),
}


def listing(args):
    fields = [f.strip() for f in args.fields.split(",") if f.strip()]
    for f in fields:
        if f not in LISTING_FIELDS:
            sys.exit("모르는 항목: %s (title, short, full 가운데 고른다)" % f)
    if not os.path.isdir(args.dir):
        sys.exit("폴더가 없다: %s" % args.dir)
    edits = service().edits()
    edit = edits.insert(packageName=PACKAGE, body={}).execute()["id"]
    done = False
    try:
        current = {l["language"]: l for l in
                   edits.listings().list(packageName=PACKAGE, editId=edit).execute().get("listings", [])}
        changed = len(add_listings(edits, edit, args.dir)) if args.add else 0
        for lang in sorted(os.listdir(args.dir)):
            folder = os.path.join(args.dir, lang)
            if not os.path.isdir(folder):
                continue
            if lang not in current:
                print("%s: 스토어에 없는 언어라 건너뛴다" % lang)
                continue
            body = {}
            for f in fields:
                name, key, limit = LISTING_FIELDS[f]
                path = os.path.join(folder, name)
                if not os.path.isfile(path):
                    continue
                text = open(path, encoding="utf-8").read().strip()
                if len(text) > limit:
                    sys.exit("%s/%s: %d자까지다(%d자)" % (lang, name, limit, len(text)))
                old = current[lang].get(key, "").strip()
                if text != old:
                    body[key] = text
                    print("%s %s: 다르다(%d자 -> %d자)" % (lang, f, len(old), len(text)))
            if body:
                edits.listings().patch(packageName=PACKAGE, editId=edit, language=lang, body=body).execute()
                changed += 1
            else:
                print("%s: 같다" % lang)
        if not changed:
            print("바꿀 것이 없다")
        elif args.commit:
            edits.commit(packageName=PACKAGE, editId=edit).execute()
            done = True
            print("저장함: %d개 언어의 등록정보" % changed)
        else:
            edits.validate(packageName=PACKAGE, editId=edit).execute()
            print("연습 통과(validate). 저장하지 않았다. 실제로 바꾸려면 --commit 을 준다")
    finally:
        if not done:
            edits.delete(packageName=PACKAGE, editId=edit).execute()


def main():
    p = argparse.ArgumentParser(description="Google Play 에 명령줄로 올린다")
    sub = p.add_subparsers(dest="cmd", required=True)
    sub.add_parser("status").set_defaults(run=status)
    u = sub.add_parser("upload")
    u.add_argument("--aab", required=True)
    u.add_argument("--track", default="production", choices=["internal", "alpha", "beta", "production"])
    u.add_argument("--status", default="draft", choices=["draft", "completed"])
    u.add_argument("--name")
    u.add_argument("--notes-dir")
    u.add_argument("--add-listings", metavar="DIR")
    u.add_argument("--also-track", action="append", default=[], choices=["internal", "alpha", "beta"])
    u.add_argument("--commit", action="store_true")
    u.set_defaults(run=upload)
    t = sub.add_parser("track")
    t.add_argument("--code", type=int, required=True)
    t.add_argument("--track", required=True, choices=["internal", "alpha", "beta", "production"])
    t.add_argument("--name")
    t.add_argument("--notes-dir")
    t.add_argument("--commit", action="store_true")
    t.set_defaults(run=track)
    l = sub.add_parser("listing")
    l.add_argument("--dir", default="store/listing")
    l.add_argument("--fields", default="full")
    l.add_argument("--add", action="store_true")
    l.add_argument("--commit", action="store_true")
    l.set_defaults(run=listing)
    args = p.parse_args()
    args.run(args)


if __name__ == "__main__":
    main()
