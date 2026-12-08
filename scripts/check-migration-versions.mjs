// Fails when a migration added on this branch has a Flyway version at or below the highest version on the base branch.
// Flyway runs with outOfOrder=false, so such a file is "resolved but not applied" on any database past that version.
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

function git(args) {
  return execFileSync("git", args, { encoding: "utf8" }).split("\n").filter(Boolean);
}

function main(baseRef) {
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

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  process.exitCode = main(process.argv[2] ?? "origin/main");
}
