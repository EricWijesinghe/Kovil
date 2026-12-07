import tokens from "@kovil/ui/tokens.json";

type TokenNode = { $value?: unknown; [key: string]: unknown };
type Leaf = { path: string[]; value: string | number };

const PX_GROUPS: ReadonlySet<string> = new Set(["blur", "radius", "space"]);
const ALIAS = /^\{([^}]+)\}$/;
const MAX_ALIAS_DEPTH = 8;

/** Flattens DTCG leaves by dotted path ("color.action.bg"). Composite tokens are skipped. */
function leaves(node: TokenNode, path: string[], out: Map<string, Leaf>): Map<string, Leaf> {
  const value = node.$value;
  if (typeof value === "string" || typeof value === "number") {
    out.set(path.join("."), { path, value });
    return out;
  }
  for (const [key, child] of Object.entries(node)) {
    if (typeof child === "object" && child !== null) leaves(child as TokenNode, [...path, key], out);
  }
  return out;
}

/** Follows `{group.token}` references until a concrete value. */
function resolve(value: string | number, byPath: Map<string, Leaf>, depth = 0): string | number {
  const ref = typeof value === "string" ? ALIAS.exec(value) : null;
  if (!ref) return value;
  const target = byPath.get(ref[1] ?? "");
  if (!target || depth >= MAX_ALIAS_DEPTH) throw new Error(`unresolvable token reference ${value}`);
  return resolve(target.value, byPath, depth + 1);
}

const all = leaves(tokens as TokenNode, [], new Map());
const declarations = [...all.values()].map(({ path, value }) => {
  const concrete = resolve(value, all);
  const rendered = typeof concrete === "number" && PX_GROUPS.has(path[0] ?? "") ? `${concrete}px` : String(concrete);
  return `--k-${path.join("-")}: ${rendered};`;
});

// Generated from packages/ui/tokens.json (ADR-030); alias references are resolved to concrete values.
export const tokenCss = `:root{${declarations.join("")}}`;
