#!/usr/bin/env python3
"""Offline nDCG@10 for catalog search, FTS baseline vs hybrid.

Run once with search.semantic OFF (baseline) and once ON (hybrid) against the same
catalog snapshot, then compare the per-language means.

  eval_ndcg.py --base-url https://API/v1 [--dataset labeled_queries.json] [--json OUT]
  eval_ndcg.py --selftest
"""

import argparse
import json
import math
import sys
import urllib.parse
import urllib.request
from pathlib import Path

K = 10
DEFAULT_DATASET = Path(__file__).with_name("labeled_queries.json")


def gain(grade):
    return 2**grade - 1


def dcg(grades):
    return sum(gain(g) / math.log2(i + 2) for i, g in enumerate(grades[:K]))


def ndcg_at_k(ranked_grades, all_grades):
    """ranked_grades: grade of each returned item in rank order; all_grades: every grade known."""
    ideal = dcg(sorted(all_grades, reverse=True))
    return 0.0 if ideal == 0 else dcg(ranked_grades) / ideal


def grade_of(title, grades):
    lowered = title.lower()
    return max((g for term, g in grades.items() if term.lower() in lowered), default=0)


def fetch_titles(base_url, query, lang):
    params = urllib.parse.urlencode({"q": query, "sort": "RELEVANCE", "limit": K, "lang": lang})
    with urllib.request.urlopen(f"{base_url}/products?{params}", timeout=10) as resp:
        payload = json.loads(resp.read().decode("utf-8"))
    return [item["title"] for item in payload["items"]]


def score_query(item, base_url):
    titles = fetch_titles(base_url, item["query"], item["lang"])
    ranked = [grade_of(t, item["grades"]) for t in titles]
    return ndcg_at_k(ranked, item["grades"].values())


def run(base_url, dataset):
    per_query = []
    for item in dataset["queries"]:
        per_query.append({"lang": item["lang"], "query": item["query"], "ndcg": score_query(item, base_url)})
    by_lang = {}
    for row in per_query:
        by_lang.setdefault(row["lang"], []).append(row["ndcg"])
    means = {lang: sum(v) / len(v) for lang, v in sorted(by_lang.items())}
    return {"per_query": per_query, "mean_by_lang": means}


def selftest():
    assert abs(ndcg_at_k([3, 2, 1], [3, 2, 1]) - 1.0) < 1e-9
    assert ndcg_at_k([0, 0, 0], [3, 2]) == 0.0
    worse = ndcg_at_k([1, 3], [3, 1])
    assert 0.0 < worse < 1.0
    assert grade_of("Black HOODIE", {"hoodie": 3, "black": 2}) == 3
    assert grade_of("plain tee", {"hoodie": 3}) == 0
    print("selftest ok")


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--base-url")
    parser.add_argument("--dataset", default=str(DEFAULT_DATASET))
    parser.add_argument("--json")
    parser.add_argument("--selftest", action="store_true")
    args = parser.parse_args(argv)
    if args.selftest:
        selftest()
        return 0
    if not args.base_url:
        parser.error("--base-url is required unless --selftest")
    dataset = json.loads(Path(args.dataset).read_text(encoding="utf-8"))
    result = run(args.base_url.rstrip("/"), dataset)
    for lang, mean in result["mean_by_lang"].items():
        print(f"{lang}\tnDCG@{K}\t{mean:.4f}")
    if args.json:
        Path(args.json).write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
