// Drift gate: every hand-written CSS var in the console theme must equal the generated tokens.css value.
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const VAR = /--([\w-]+):\s*([^;]+);/g;

/** Pure: returns human-readable drift lines; empty means no drift. */
export function findDrift(generatedCss, consumerCss) {
  const generated = new Map([...generatedCss.matchAll(VAR)].map((m) => [m[1], m[2].trim().toLowerCase()]));
  return [...consumerCss.matchAll(VAR)]
    .filter(([, name]) => name.startsWith("color-"))
    .flatMap(([, name, value]) => {
      if (!generated.has(name)) return [`--${name}: missing from tokens.css`];
      return generated.get(name) === value.trim().toLowerCase() ? [] : [`--${name}: ${value.trim()} != ${generated.get(name)}`];
    });
}

const isMain = process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1];
if (isMain) {
  const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..", "..");
  const problems = findDrift(
    readFileSync(join(root, "packages/ui/dist/tokens.css"), "utf8"),
    readFileSync(join(root, "apps/console/src/index.css"), "utf8"),
  );
  for (const p of problems) console.error(p);
  if (problems.length > 0) process.exit(1);
  console.log("tokens ok");
}
