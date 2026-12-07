import { describe, expect, it } from "vitest";
import { collectMarkers, findLeaks, initialScripts, markerProblems } from "./seller-bundle.mjs";

describe("seller bundle gate", () => {
  it("reads only script tags that the entry HTML loads eagerly", () => {
    const html = '<script src="/_expo/static/js/web/entry.js" defer></script><link rel="preload" href="/x.js">';
    expect(initialScripts(html)).toEqual(["/_expo/static/js/web/entry.js"]);
  });

  it("collects seller-only route and i18n literals, ignoring shared ones", () => {
    const seller = ['router.push("/(seller)/money/status")', 't("sellerMoney.status.application")', 'x("shared.key")'];
    const shared = ['router.push("/(seller)")', 't("shared.key")'];
    expect(collectMarkers(seller, shared)).toEqual(['"/(seller)/money/status"', '"sellerMoney.status.application"']);
  });

  it("flags a seller marker in an initial chunk and passes a clean one", () => {
    const markers = ['"/(seller)/money/status"'];
    expect(findLeaks([["entry.js", 'go("/(seller)/money/status")']], markers)).toHaveLength(1);
    expect(findLeaks([["entry.js", "shop only"]], markers)).toEqual([]);
  });

  it("fails when no seller-only literal exists", () => {
    expect(markerProblems([])).toHaveLength(1);
    expect(markerProblems(['"/(seller)/x"'])).toEqual([]);
  });
});
