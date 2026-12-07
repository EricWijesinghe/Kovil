// Home-route web JS budget (perf, not a security gate: server-side authz is the boundary; ADR-012 rev).
// Pure helpers; the check script runs them against dist/index.html.

/** Pure: the <script src> files the home HTML loads eagerly. */
export function initialScripts(html) {
  return [...html.matchAll(/<script[^>]*\ssrc="([^"]+)"/g)].map((m) => m[1]);
}

/** Pure: total bytes and per-file sizes for the given script entries. */
export function sumSizes(entries) {
  const total = entries.reduce((sum, e) => sum + e.bytes, 0);
  return { total, files: entries };
}

/** Pure: a problem string when the total exceeds the budget, else none. */
export function budgetProblems(total, budget) {
  return total > budget ? [`home route loads ${total} bytes of JS, over the ${budget}-byte budget`] : [];
}
