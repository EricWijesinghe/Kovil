import { describe, expect, it } from "vitest";
import { findLeaks, initialScripts, missingMarkers, SELLER_MARKERS } from "./seller-bundle.mjs";

describe("seller bundle gate", () => {
  it("reads only script tags that the entry HTML loads eagerly", () => {
    const html = '<script src="/_expo/static/js/web/entry.js" defer></script><link rel="preload" href="/x.js">';
    expect(initialScripts(html)).toEqual(["/_expo/static/js/web/entry.js"]);
  });

  it("flags a seller marker in an initial chunk and passes a clean one", () => {
    expect(findLeaks([["entry.js", `fetch("${SELLER_MARKERS[1]}")`]])).toHaveLength(1);
    expect(findLeaks([["entry.js", "shop only"]])).toEqual([]);
  });

  it("fails when a marker no longer exists in seller source", () => {
    expect(missingMarkers("no markers here")).toHaveLength(SELLER_MARKERS.length);
  });
});
