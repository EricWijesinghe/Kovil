// Fails when a migration added on this branch has a Flyway version at or below the highest version on the base branch,
// or when two migration files in the checked-out tree share a version (two PRs merged close together).
// Flyway runs with outOfOrder=false, so a low file is "resolved but not applied", and a duplicate stops startup.
// Usage: check-migration-versions.mjs <baseRef>   (PR: both checks)
//        check-migration-versions.mjs --duplicates-only   (push to main: tree check only)
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

export const MIGRATION_DIR = "backend/kovil-app/src/main/resources/db/migration";
const NAME = /^V(\d+)__.+\.sql$/;

/** Integer version from a migration file path, or null for files that are not versioned migrations. */
export function versionOf(path) {
  const m = NAME.exec(path.split("/").pop() ?? "");
  return m ? Number(m[1]) : null;
}

/** Added migration paths whose version is not above baseMax. Returns [{ path, version }]. */
export function lowVersionAdditions(addedPaths, baseMax) {
  return addedPaths
    .map((path) => ({ path, version: versionOf(path) }))
    .filter((f) => f.version !== null && f.version <= baseMax);
}

/** Highest migration version among base paths. */
export function maxVersion(basePaths) {
  return Math.max(0, ...basePaths.map(versionOf).filter((v) => v !== null));
}

/** Versions used by more than one migration path, ascending. Returns [{ version, paths }]. */
export function duplicateVersions(paths) {
  const byVersion = new Map();
  for (const path of paths) {
    const version = versionOf(path);
    if (version !== null) byVersion.set(version, [...(byVersion.get(version) ?? []), path]);
  }
  return [...byVersion.entries()]
    .filter(([, list]) => list.length > 1)
    .sort(([a], [b]) => a - b)
    .map(([version, list]) => ({ version, paths: list }));
}

function git(args) {
  return execFileSync("git", args, { encoding: "utf8" }).split("\n").filter(Boolean);
}

/** Fails on any version shared by two files in the working tree (HEAD is the PR merge result in CI). */
function checkDuplicates() {
  const dupes = duplicateVersions(git(["ls-files", "--", MIGRATION_DIR]));
  for (const d of dupes) {
    console.error(`::error file=${d.paths[1]}::V${d.version} is used by ${d.paths.join(" and ")}; renumber above the max`);
  }
  if (dupes.length === 0) console.log("migration versions ok: no duplicate versions");
  return dupes.length === 0 ? 0 : 1;
}

function checkAboveBase(baseRef) {
  const basePaths = git(["ls-tree", "-r", "--name-only", baseRef, "--", MIGRATION_DIR]);
  const added = git(["diff", "--name-only", "--diff-filter=A", `${baseRef}...HEAD`, "--", MIGRATION_DIR]);
  const baseMax = maxVersion(basePaths);
  const bad = lowVersionAdditions(added, baseMax);
  if (bad.length === 0) {
    console.log(`migration versions ok: base max V${baseMax}, ${added.length} added`);
    return 0;
  }
  for (const f of bad) console.error(`::error file=${f.path}::V${f.version} is not above base max V${baseMax}; renumber above it`);
  return 1;
}

function main(arg) {
  const dupStatus = checkDuplicates();
  if (arg === "--duplicates-only") return dupStatus;
  return Math.max(dupStatus, checkAboveBase(arg ?? "origin/main"));
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  process.exitCode = main(process.argv[2]);
}
