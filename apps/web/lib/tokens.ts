import tokens from "@kovil/ui/tokens.json";

type TokenNode = { $value?: unknown; [key: string]: unknown };

const PX_GROUPS: ReadonlySet<string> = new Set(["blur", "radius", "space"]);

function collect(node: TokenNode, path: string[]): string[] {
  const value = node.$value;
  if (typeof value === "string" || typeof value === "number") {
    const rendered = typeof value === "number" && PX_GROUPS.has(path[0] ?? "") ? `${value}px` : String(value);
    return [`--k-${path.join("-")}: ${rendered};`];
  }
  return Object.entries(node).flatMap(([key, child]) =>
    typeof child === "object" && child !== null ? collect(child as TokenNode, [...path, key]) : [],
  );
}

// Generated from packages/ui/tokens.json (ADR-030); composite tokens are skipped.
export const tokenCss = `:root{${collect(tokens as TokenNode, []).join("")}}`;
