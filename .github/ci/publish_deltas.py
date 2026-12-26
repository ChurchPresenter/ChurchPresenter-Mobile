"""Puts the pictures of the screenshots that differ from their goldens where a comment can show them.

    python3 .github/ci/publish_deltas.py --remote <git url> --folder 2026-01-31_<run id>

Reads what Roborazzi recorded for each capture, pushes the side-by-side `_compare.png` (golden,
difference, new) of the first MAX_IMAGES that differ to the `screenshot-diffs` branch, and writes
`screenshot-deltas.json` for test_table.py. The branch is one commit, replaced on every push, so its
history does not grow; a folder older than KEEP_DAYS goes with the next push. A push that fails, as a
fork's does, leaves the list without pictures.
"""
import argparse
import datetime
import glob
import json
import os
import re
import shutil
import subprocess
import tempfile
from collections import Counter

RESULTS = "*/build/test-results/roborazzi/results/*.json"
DELTAS = "screenshot-deltas.json"
BRANCH = "screenshot-diffs"
MAX_IMAGES = 20
KEEP_DAYS = 14
ATTEMPTS = 5


def differing(pattern=RESULTS):
    """Every screenshot that differs from its golden: module, name, percent and its comparison picture."""
    found = {}
    for path in sorted(glob.glob(pattern)):
        with open(path) as f:
            result = json.load(f)
        if result.get("type") not in ("changed", "added"):
            continue
        golden = result["golden_file_path"].replace("\\", "/")
        module = path.replace("\\", "/").split("/")[0]
        found[golden] = {
            "module": module,
            "name": golden.rsplit("/screenshots/", 1)[-1].removesuffix(".png"),
            "percent": round(100 * (result.get("diff_percentage") or 0), 2),
            "compare": result.get("compare_file_path"),
        }
    rows = sorted(found.values(), key=lambda row: (row["module"], row["name"]))
    # Roborazzi names a comparison after the file alone, so two states of the same name in one module
    # leave one picture: it is shown for neither.
    shared = Counter(row["compare"] for row in rows)
    for row in rows:
        if shared[row["compare"]] > 1 or not row["compare"] or not os.path.exists(row["compare"]):
            row["compare"] = None
    return rows


def expired(folder, today):
    day = re.match(r"\d{4}-\d{2}-\d{2}", folder)
    return bool(day) and (today - datetime.date.fromisoformat(day.group(0))).days > KEEP_DAYS


def push(files, remote, today):
    """Adds [files] ({path in the branch: source}) to the branch, as its one commit."""
    with tempfile.TemporaryDirectory() as root:
        def git(*args, check=True):
            return subprocess.run(["git", "-C", root, *args], check=check, capture_output=True, text=True)

        git("init", "-q")
        git("config", "user.name", "github-actions[bot]")
        git("config", "user.email", "41898282+github-actions[bot]@users.noreply.github.com")
        for attempt in range(ATTEMPTS):
            tip = ""
            if git("fetch", "-q", "--depth=1", remote, f"refs/heads/{BRANCH}", check=False).returncode == 0:
                tip = git("rev-parse", "FETCH_HEAD").stdout.strip()
                git("checkout", "-q", "-f", "--detach", tip)
            git("checkout", "-q", "--orphan", f"attempt-{attempt}")
            for folder in os.listdir(root):
                if expired(folder, today):
                    shutil.rmtree(os.path.join(root, folder))
            for path, source in files.items():
                target = os.path.join(root, path)
                os.makedirs(os.path.dirname(target), exist_ok=True)
                shutil.copyfile(source, target)
            git("add", "-A")
            git("commit", "-q", "-m", "Screenshot differences")
            # The lease refuses the push when another run got there first; the next attempt builds on it.
            lease = f"--force-with-lease=refs/heads/{BRANCH}:{tip}"
            pushed = git("push", "-q", lease, remote, f"HEAD:refs/heads/{BRANCH}", check=False)
            if pushed.returncode == 0:
                return True
        # Not git's own words: they can hold the remote's token.
        print("::warning::The screenshot differences could not be pushed; the comment lists them without pictures.")
        return False


def publish(rows, remote, folder, today):
    """[rows] with each `compare` replaced by its `image` path in the branch, None when it has no picture."""
    paths = {}
    for row in rows:
        if row["compare"] and len(paths) < MAX_IMAGES:
            paths[f"{folder}/{row['module']}/{row['name']}.png"] = row["compare"]
    pushed = bool(paths) and push(paths, remote, today)
    where = {source: path for path, source in paths.items()} if pushed else {}
    return [{"module": r["module"], "name": r["name"], "percent": r["percent"], "image": where.get(r["compare"])} for r in rows]


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--remote", required=True)
    parser.add_argument("--folder", required=True)
    args = parser.parse_args()
    published = publish(differing(), args.remote, args.folder, datetime.datetime.now(datetime.timezone.utc).date())
    with open(DELTAS, "w") as out:
        json.dump(published, out, indent=1)
    print(f"{len(published)} screenshots differ, {sum(1 for r in published if r['image'])} with a picture.")
