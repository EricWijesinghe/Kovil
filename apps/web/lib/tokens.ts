import tokens from "@kovil/ui/tokens.json";

type TokenNode = { $value?: unknown; [key: string]: unknown };

const PX_GROUPS: ReadonlySet<string> = new Set(["blur", "radius", "space"]);
const REF = /\{([^}]+)\}/g;

type Entry = { path: string; raw: string; px: boolean };

function flatten(node: TokenNode, path: string[]): Entry[] {
  const value = node.$value;
  if (typeof value === "string" || typeof value === "number") {
    return [{ path: path.join("."), raw: String(value), px: typeof value === "number" && PX_GROUPS.has(path[0] ?? "") }];
  }
  return Object.entries(node).flatMap(([key, child]) =>
    typeof child === "object" && child !== null ? flatten(child as TokenNode, [...path, key]) : [],
  );
}

// Resolves "{color.saffron}" aliases so the emitted custom property holds a real colour, not braces.
function resolve(raw: string, byPath: ReadonlyMap<string, string>): string {
  return raw.replace(REF, (_, ref: string) => resolve(byPath.get(ref) ?? "", byPath));
}

const entries = flatten(tokens as TokenNode, []);
const byPath = new Map(entries.map((e) => [e.path, e.raw] as const));

// Generated from packages/ui/tokens.json (ADR-030); composite tokens are skipped.
export const tokenCss = `:root{${entries
  .map((e) => `--k-${e.path.replaceAll(".", "-")}: ${e.px ? `${e.raw}px` : resolve(e.raw, byPath)};`)
  .join("")}}`;
