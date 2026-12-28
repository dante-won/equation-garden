#!/usr/bin/env python3
"""콘텐츠 문구 번역 파일을 만들거나 점검한다.

  python3 tools/content_text.py template > /tmp/worlds_text_en.json
      worlds.json 의 한국어 문구로 틀을 만든다. 값을 번역해 content/text/worlds_text_en.json 으로 저장한다.

  python3 tools/content_text.py check content/text/worlds_text_en.json
      번역 파일에서 빠진 항목(아직 한국어로 나오는 것)과 콘텐츠에 없는 id 를 보여 준다.

worlds.json 은 기본으로 lean-exp2/garden/export/worlds.json 을 읽는다(--worlds 로 바꾼다).
모양은 core/model 의 ContentText 와 같다. 힌트는 단계 수가 원문과 같아야 쓰인다.
"""
import argparse, json, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def texts(worlds):
    return {
        "trees": {t["id"]: {"name": t["name"]} for t in worlds.get("trees", [])},
        "worlds": {w["id"]: {"name": w["name"]} for w in worlds["worlds"]},
        "stages": {s["id"]: {"name": s["name"], "teaches": s["teaches"], "hints": s["hints"]} for s in worlds["stages"]},
        "cards": {c["id"]: {"about": c["about"]} for c in worlds["cards"] if c.get("about")},
    }


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("command", choices=["template", "check"])
    ap.add_argument("file", nargs="?")
    ap.add_argument("--worlds", default=os.path.join(ROOT, "lean-exp2/garden/export/worlds.json"))
    a = ap.parse_args()
    with open(a.worlds, encoding="utf-8") as f:
        source = texts(json.load(f))
    if a.command == "template":
        json.dump(source, sys.stdout, ensure_ascii=False, indent=2)
        print()
        return 0
    if not a.file:
        ap.error("check 에는 번역 파일이 필요합니다")
    with open(a.file, encoding="utf-8") as f:
        text = json.load(f)
    problems = 0
    for section in ("trees", "worlds", "stages", "cards"):
        have = text.get(section, {})
        for key in have:
            if key not in source[section]:
                print(f"콘텐츠에 없는 id: {section} {key}")
                problems += 1
        for key, fields in source[section].items():
            got = have.get(key, {})
            for field, value in fields.items():
                mine = got.get(field)
                if not mine:
                    print(f"번역 없음: {section} {key} {field}")
                elif field == "hints" and len(mine) != len(value):
                    print(f"힌트 수가 다름(무시됨): {key} {len(mine)} != {len(value)}")
                    problems += 1
                elif mine == value:
                    print(f"원문 그대로: {section} {key} {field}")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
