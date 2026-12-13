import { describe, expect, it } from "vitest";
import { anyPending, workerRefresh, WORKER_REFRESH_LIMIT, displayedDescription, displayedTitle, imageStatusKey, replaceImage, shownTranslation, titlePatch } from "./translationRules";

const view = { titleSource: "박시 숏 울 자켓", titleAuto: "Boxy Short Wool Jacket", titleEdited: null };

describe("displayedTitle", () => {
  it("prefers the seller edit, then the machine text, then Korean", () => {
    expect(displayedTitle({ ...view, titleEdited: "Boxy short wool jacket" })).toBe("Boxy short wool jacket");
    expect(displayedTitle(view)).toBe("Boxy Short Wool Jacket");
    expect(displayedTitle({ ...view, titleAuto: null })).toBe("박시 숏 울 자켓");
  });
});

describe("displayedDescription", () => {
  it("falls back to an empty string when nothing exists", () => {
    expect(displayedDescription({ descriptionSource: null, descriptionAuto: null, descriptionEdited: null })).toBe("");
    expect(displayedDescription({ descriptionSource: "울", descriptionAuto: "Wool", descriptionEdited: null })).toBe("Wool");
  });
});

describe("titlePatch", () => {
  it("sends a new edit", () => {
    expect(titlePatch(view, " (Restock) Boxy short wool jacket ")).toBe("(Restock) Boxy short wool jacket");
  });
  it("sends nothing when the input matches what is stored", () => {
    expect(titlePatch(view, "Boxy Short Wool Jacket")).toBeNull();
    expect(titlePatch({ ...view, titleEdited: "Mine" }, "Mine")).toBeNull();
  });
  it("clears an existing edit when the box is emptied or reset to the machine text", () => {
    expect(titlePatch({ ...view, titleEdited: "Mine" }, "  ")).toBe("");
    expect(titlePatch({ ...view, titleEdited: "Mine" }, "Boxy Short Wool Jacket")).toBe("");
  });
});

describe("image translation helpers", () => {
  const a = { imageId: 1, sourceUrl: "https://cdn/a.jpg", translatedUrl: null, status: null };
  const b = { imageId: 2, sourceUrl: "https://cdn/b.jpg", translatedUrl: "https://cdn/b-en.jpg", status: "TRANSLATED" as const };
  it("names each status", () => {
    expect(imageStatusKey(b)).toBe("done");
    expect(imageStatusKey({ status: "UNAVAILABLE" })).toBe("needsCheck");
    expect(imageStatusKey({ status: "SKIPPED" })).toBe("skipped");
    expect(imageStatusKey(a)).toBe("pending");
  });
  it("shows the original when there is no translated image", () => {
    expect(shownTranslation(a)).toBe("https://cdn/a.jpg");
    expect(shownTranslation(b)).toBe("https://cdn/b-en.jpg");
  });
  it("replaces one image without mutating the list", () => {
    const list = [a, b];
    const next = replaceImage(list, { ...a, status: "SKIPPED" });
    expect(next[0]?.status).toBe("SKIPPED");
    expect(list[0]?.status).toBeNull();
  });
  it("keeps refreshing while any image is untranslated", () => {
    expect(anyPending([a, b])).toBe(true);
    expect(anyPending([b])).toBe(false);
    expect(anyPending([], 2)).toBe(true);
    expect(anyPending([b], 2)).toBe(true);
  });
  it("stops refreshing when done or after the refresh budget", () => {
    expect(workerRefresh(true, 0)).toBeGreaterThan(0);
    expect(workerRefresh(false, 0)).toBe(false);
    expect(workerRefresh(true, WORKER_REFRESH_LIMIT)).toBe(false);
  });
});
