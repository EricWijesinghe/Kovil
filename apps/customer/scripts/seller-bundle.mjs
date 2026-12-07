// Bundle gate (ADR-012, FR-SEL): customers must never download seller SCREENS. Shared API clients
// (src/api/*) may ship in the eager chunk, so the gate keys on seller-only UI literals instead:
// route paths (`"/(seller)/..."`) and i18n keys (`"sellerMoney.status.application"`) that only
// seller screens and components reference. Keys are quoted so locale JSON (flattened by nesting,
// never as one quoted dotted literal) cannot trip the check.
// shortcut: markers are string literals, so a seller component that shares every literal with shop code is not caught; upgrade to module-level sourcemap checks if that happens.

const ROUTE = /^\/\(seller\)\/[^"\s]+$/;
const I18N_KEY = /^[a-zA-Z][\w-]*(\.[\w-]+)+$/;
const LITERAL = /"([^"\n]+)"/g;

/** Pure: the set of seller-only literals, as they appear quoted in a bundle. */
export function collectMarkers(sellerSources, sharedSources) {
  const literalsIn = (sources) =>
    new Set(sources.flatMap((src) => [...src.matchAll(LITERAL)].map((m) => m[1])));
  const shared = literalsIn(sharedSources);
  const markers = [...literalsIn(sellerSources)].filter(
    (lit) => (ROUTE.test(lit) || I18N_KEY.test(lit)) && !shared.has(lit),
  );
  return markers.map((lit) => `"${lit}"`).sort();
}

/** Pure: the <script src> files the entry HTML loads eagerly. */
export function initialScripts(html) {
  return [...html.matchAll(/<script[^>]*\ssrc="([^"]+)"/g)].map((m) => m[1]);
}

/** Pure: one problem per seller marker found in an initial chunk. */
export function findLeaks(chunks, markers) {
  return chunks.flatMap(([name, source]) =>
    markers.filter((marker) => source.includes(marker)).map((marker) => `${name} contains seller marker ${marker}`),
  );
}

/** Pure: an empty marker set would make the gate pass vacuously. */
export function markerProblems(markers) {
  return markers.length === 0 ? ["no seller-only literals found in seller sources; gate would pass vacuously"] : [];
}
