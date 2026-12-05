#!/usr/bin/env python3
"""Prints the heritage trees from heritages.json and the vampire supporters that are not in any of them."""
import json
import sys
from pathlib import Path

resources = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).parent.parent / "projects/vampirism/src/main/resources"
supporters = json.loads((resources / "supporters.json").read_text(encoding="utf-8"))
heritages = json.loads((resources / "heritages.json").read_text(encoding="utf-8"))
supporter_names = {s["player"]: s["name"] for s in supporters}


def is_lost_root(member):
    return "name" not in member and member.get("lost_history") and "parent" not in member


def is_unknown_supporter(member):
    # like in game: neither a supporter nor named, most likely a renamed or removed supporter
    return member["id"] not in supporter_names and "name" not in member and not is_lost_root(member)


def name(member):
    if is_lost_root(member):
        return "░░ lost history ░░"
    return supporter_names.get(member["id"], member.get("name", member["id"]))


def info(member):
    notes = []
    if member["id"] in supporter_names:
        notes.append("NPC")
    if is_unknown_supporter(member):
        notes.append("unknown supporter")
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
    if top and is_lost_root(top):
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
unknown = []
for heritage in heritages:
    members = heritage.get("members", [])
    unknown += [member["id"] for member in members if is_unknown_supporter(member)]
    placed.update(member["id"] for member in members)
    children = {}
    for member in members:
        children.setdefault(member.get("parent"), []).append(member)
    for kids in children.values():
        kids.sort(key=sort_key)
    lines = [(heading(heritage, children), f"{heritage['id']}, {len(members)} members")]
    for root in children.get(None, []):
        lines += tree(root, children, top=True)
    width = max(len(text) for text, _ in lines) + 4
    for text, notes in lines:
        print(text.ljust(width) + notes if notes else text)
    print()

missing = [s["name"] for s in supporters if s["faction"] == "vampirism:vampire" and s["player"] not in placed]
print("Vampire supporters without heritage: " + (", ".join(missing) or "none"))
print("Members that are neither a supporter nor named: " + (", ".join(unknown) or "none"))
