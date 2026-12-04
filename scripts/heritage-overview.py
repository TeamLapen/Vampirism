#!/usr/bin/env python3
"""Prints the heritage trees from supporters.json and the vampire supporters that are not in any of them."""
import json
import sys
from pathlib import Path

path = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).parent.parent / "projects/vampirism/src/main/resources/supporters.json"
supporters = json.loads(path.read_text(encoding="utf-8"))
supporter_names = {s["player"]: s["name"] for s in supporters}


def name(member):
    return supporter_names.get(member["id"], member.get("name", "░░ lost history ░░"))


def info(member):
    notes = []
    if member["id"] in supporter_names:
        notes.append("NPC")
    if "face" in member:
        notes.append("face")
    if member.get("lost_history") and "name" in member:
        notes.append("lost history below")
    return ", ".join(notes)


def heading(heritage, children):
    # same heading as the heritage screen
    if "name" in heritage:
        return heritage["name"]
    roots = children.get(None, [])
    top = roots[0] if len(roots) == 1 else None
    if top and top["id"] not in supporter_names and "name" not in top:
        below = children.get(top["id"], [])
        top = below[0] if len(below) == 1 else None
    return "Heritage of " + name(top) if top else "Heritage"


def sort_key(member):
    return name(member).translate(str.maketrans("", "", "[]{}")).lower()


def tree(member, children, prefix="", last=True, top=False):
    lines = [(name(member) if top else prefix + ("└── " if last else "├── ") + name(member), info(member))]
    kids = children.get(member["id"], [])
    for i, child in enumerate(kids):
        lines += tree(child, children, "" if top else prefix + ("    " if last else "│   "), i == len(kids) - 1)
    return lines


placed = set()
for supporter in supporters:
    heritage = supporter.get("heritage")
    if not heritage:
        continue
    members = heritage.get("members", [])
    placed.update(member["id"] for member in members)
    children = {}
    for member in members:
        children.setdefault(member.get("parent"), []).append(member)
    for kids in children.values():
        kids.sort(key=sort_key)
    lines = [(heading(heritage, children), f"{supporter['player']}, {len(members)} members")]
    for root in children.get(None, []):
        lines += tree(root, children, top=True)
    width = max(len(text) for text, _ in lines) + 4
    for text, notes in lines:
        print(text.ljust(width) + notes if notes else text)
    print()

missing = [s["name"] for s in supporters if s["faction"] == "vampirism:vampire" and s["player"] not in placed]
print("Vampire supporters without heritage: " + (", ".join(missing) or "none"))
