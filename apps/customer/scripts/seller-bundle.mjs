// Bundle gate (ADR-012, FR-SEL): the initial web chunk of the customer app must not carry (seller) route code.
// Markers are string literals only the seller screens use (sellerMoney.ts is imported by seller code alone).
export const SELLER_MARKERS = ["/v1/seller-applications/me", "/v1/seller/profile"];

/** Pure: the <script src> files the entry HTML loads eagerly. */
export function initialScripts(html) {
  return [...html.matchAll(/<script[^>]*\ssrc="([^"]+)"/g)].map((m) => m[1]);
}

/** Pure: one problem per seller marker found in an initial chunk. */
export function findLeaks(chunks) {
  return chunks.flatMap(([name, source]) =>
    SELLER_MARKERS.filter((marker) => source.includes(marker)).map((marker) => `${name} contains seller marker ${marker}`),
  );
}

/** Pure: markers must exist in seller source, or the gate would pass vacuously. */
export function missingMarkers(sellerSource) {
  return SELLER_MARKERS.filter((marker) => !sellerSource.includes(marker)).map((m) => `seller source lacks marker ${m}`);
}
