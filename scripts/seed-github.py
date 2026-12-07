#!/usr/bin/env python3
"""Seed GitHub labels, milestones and issues from docs/backlog.yaml.

Idempotent: labels are upserted (`gh label create --force`); milestones and issues are matched by
title and skipped when they already exist. A parent link is a "Parent: #n" line in the child body.
Project v2 fields and views are a manual step (T00-05), not done here.

Requires PyYAML and an authenticated gh CLI. Never run without --dry-run first.

  python scripts/seed-github.py --dry-run        # no gh calls: print the planned writes
  python scripts/seed-github.py --repo OWNER/REPO
  python scripts/seed-github.py --self-test      # no network, no gh
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

import yaml

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_BACKLOG = ROOT / "docs" / "backlog.yaml"
LABEL_DESCRIPTION_MAX = 100  # GitHub limit


@dataclass
class Plan:
    labels: list[dict[str, str]] = field(default_factory=list)
    milestones: list[dict[str, str]] = field(default_factory=list)
    issues: list[dict[str, Any]] = field(default_factory=list)


def build_plan(backlog: dict[str, Any]) -> Plan:
    """Map backlog.yaml to write operations. Pure: validates references, performs no I/O."""
    labels = [
        {
            "name": label["name"],
            "color": str(label["color"]).lstrip("#"),
            "description": str(label.get("description", ""))[:LABEL_DESCRIPTION_MAX],
        }
        for label in backlog["labels"]
    ]
    milestones = []
    for ms in backlog["milestones"]:
        desc = str(ms.get("description", ""))
        if ms.get("owner_gate"):
            desc = f"{desc} Owner gate: {ms['owner_gate']}."
        milestones.append(
            {"title": ms["title"], "description": desc, "due_on": f"{ms['due_on']}T00:00:00Z"}
        )

    label_names = {label["name"] for label in labels}
    milestone_titles = {ms["title"] for ms in milestones}
    keys: set[str] = set()
    titles: set[str] = set()
    issues: list[dict[str, Any]] = []
    for item in backlog["issues"]:
        key, parent = item["key"], item.get("parent")
        if key in keys or item["title"] in titles:
            raise ValueError(f"{key}: duplicate key or title")
        if parent is not None and parent not in keys:
            raise ValueError(f"{key}: parent {parent} must be declared earlier in the file")
        unknown = sorted(set(item["labels"]) - label_names)
        if unknown:
            raise ValueError(f"{key}: unknown labels {unknown}")
        if item["milestone"] not in milestone_titles:
            raise ValueError(f"{key}: unknown milestone {item['milestone']}")
        keys.add(key)
        titles.add(item["title"])
        issues.append(
            {
                "key": key,
                "title": item["title"],
                "body": str(item["body"]).rstrip(),
                "labels": list(item["labels"]),
                "milestone": item["milestone"],
                "parent": parent,
            }
        )
    return Plan(labels=labels, milestones=milestones, issues=issues)


def render_body(issue: dict[str, Any], parent_ref: str | None) -> str:
    if parent_ref is None:
        return issue["body"] + "\n"
    return f"{issue['body']}\n\nParent: {parent_ref}\n"


def gh(*args: str, stdin: str | None = None) -> str:
    result = subprocess.run(
        ["gh", *args], input=stdin, capture_output=True, text=True, encoding="utf-8", check=False
    )
    if result.returncode != 0:
        raise RuntimeError(f"gh {' '.join(args[:2])} failed: {result.stderr.strip()}")
    return result.stdout


def seed_labels(plan: Plan, repo: str, dry_run: bool) -> None:
    for label in plan.labels:
        print(f"label      upsert {label['name']}")
        if not dry_run:
            gh("label", "create", label["name"], "--repo", repo, "--color", label["color"],
               "--description", label["description"], "--force")


def seed_milestones(plan: Plan, repo: str, dry_run: bool) -> None:
    existing: set[str] = set()
    if not dry_run:
        out = gh("api", f"repos/{repo}/milestones?state=all&per_page=100", "--paginate",
                 "--jq", ".[].title")
        existing = {line for line in out.splitlines() if line}
    for ms in plan.milestones:
        if ms["title"] in existing:
            print(f"milestone  skip   {ms['title']} (exists)")
            continue
        print(f"milestone  create {ms['title']}")
        if not dry_run:
            gh("api", "-X", "POST", f"repos/{repo}/milestones", "-f", f"title={ms['title']}",
               "-f", f"description={ms['description']}", "-f", f"due_on={ms['due_on']}")


def seed_issues(plan: Plan, repo: str, dry_run: bool) -> None:
    existing: dict[str, int] = {}
    if not dry_run:
        rows = json.loads(gh("issue", "list", "--repo", repo, "--state", "all", "--limit", "1000",
                             "--json", "number,title"))
        existing = {row["title"]: row["number"] for row in rows}
    refs: dict[str, str] = {}  # backlog key -> "#n" (or a placeholder in dry-run)
    for issue in plan.issues:
        if issue["title"] in existing:
            refs[issue["key"]] = f"#{existing[issue['title']]}"
            print(f"issue      skip   {issue['key']} (exists as {refs[issue['key']]})")
            continue
        parent_ref = refs[issue["parent"]] if issue["parent"] else None
        print(f"issue      create {issue['key']} parent={issue['parent'] or '-'}")
        if dry_run:
            refs[issue["key"]] = f"#<{issue['key']}>"
            continue
        label_args = [arg for name in issue["labels"] for arg in ("--label", name)]
        url = gh("issue", "create", "--repo", repo, "--title", issue["title"],
                 "--milestone", issue["milestone"], "--body-file", "-", *label_args,
                 stdin=render_body(issue, parent_ref)).strip()
        refs[issue["key"]] = f"#{url.rsplit('/', 1)[-1]}"


def self_test() -> int:
    sample = yaml.safe_load(
        """
labels:
  - {name: "type:epic", color: "#3E4B9E", description: "Epic"}
milestones:
  - {title: "M0-foundation", due_on: "2027-01-25", description: "Base", owner_gate: "AWS"}
issues:
  - {key: E00, title: "E00 Foundations", parent: null, milestone: "M0-foundation", labels: ["type:epic"], body: "Goal.\\n"}
  - {key: F00-01, title: "F00-01 Monorepo", parent: E00, milestone: "M0-foundation", labels: ["type:epic"], body: "Layout.\\n"}
"""
    )
    plan = build_plan(sample)
    assert plan.labels == [{"name": "type:epic", "color": "3E4B9E", "description": "Epic"}]
    assert plan.milestones[0]["due_on"] == "2027-01-25T00:00:00Z"
    assert plan.milestones[0]["description"] == "Base Owner gate: AWS."
    assert plan.issues[0]["parent"] is None and plan.issues[1]["parent"] == "E00"
    assert render_body(plan.issues[0], None) == "Goal.\n"
    assert render_body(plan.issues[1], "#7") == "Layout.\n\nParent: #7\n"

    def mutate(fn: Any) -> dict[str, Any]:
        data = yaml.safe_load(yaml.safe_dump(sample))
        fn(data["issues"][1])
        return data

    broken = [
        lambda i: i.__setitem__("parent", "NOPE"),
        lambda i: i.__setitem__("labels", ["nope"]),
        lambda i: i.__setitem__("milestone", "M9"),
        lambda i: i.__setitem__("key", "E00"),
    ]
    for fn in broken:
        try:
            build_plan(mutate(fn))
        except ValueError:
            continue
        raise AssertionError("invalid backlog accepted")
    print("self-test ok")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--backlog", type=Path, default=DEFAULT_BACKLOG)
    parser.add_argument("--repo", help="OWNER/REPO (default: gh repo view of the current dir)")
    parser.add_argument("--dry-run", action="store_true", help="print the plan, make no gh calls")
    parser.add_argument("--self-test", action="store_true", help="check the YAML-to-ops mapping and exit")
    args = parser.parse_args(argv)
    if args.self_test:
        return self_test()

    backlog = yaml.safe_load(args.backlog.read_text(encoding="utf-8"))
    plan = build_plan(backlog)
    repo = args.repo
    if not args.dry_run and repo is None:
        repo = json.loads(gh("repo", "view", "--json", "nameWithOwner"))["nameWithOwner"]
    if args.dry_run:
        print("DRY RUN: no gh calls; existing remote state is assumed empty")
    seed_labels(plan, repo or "", args.dry_run)
    seed_milestones(plan, repo or "", args.dry_run)
    seed_issues(plan, repo or "", args.dry_run)
    print(f"done: {len(plan.labels)} labels, {len(plan.milestones)} milestones, {len(plan.issues)} issues")
    return 0


if __name__ == "__main__":
    sys.exit(main())
