import { describe, expect, it } from "vitest";
import { blocksToText, inputToRequest, pageErrors, pageToInput, textToBlocks, toLocalInput, toPublishAt, type PageInput } from "./cmsRules";

const VALID: PageInput = {
  slug: "winter-kit",
  titles: { en: "Winter kit", ko: "겨울 키트" },
  bodies: { en: "# Hello\nBody", ko: "" },
  seoTitle: "Winter",
  seoDescription: "",
  publishAtLocal: "",
};

describe("pageErrors", () => {
  it("passes a valid bilingual page", () => {
    expect(pageErrors(VALID)).toEqual([]);
  });

  it("requires ko and en titles, optional locales may be blank", () => {
    const errs = pageErrors({ ...VALID, titles: { en: " ", ja: "" } });
    expect(errs).toEqual(["gr.err.titleRequired.en", "gr.err.titleRequired.ko"]);
  });

  it("rejects bad slugs and over-long SEO fields", () => {
    expect(pageErrors({ ...VALID, slug: "Bad Slug" })).toEqual(["gr.err.slug"]);
    expect(pageErrors({ ...VALID, seoTitle: "x".repeat(71) })).toEqual(["gr.err.seoTitle"]);
  });

  it("rejects an unparseable publish time", () => {
    expect(pageErrors({ ...VALID, publishAtLocal: "not-a-date" })).toEqual(["gr.err.publishAt"]);
  });
});

describe("body text round trip", () => {
  it("keeps heading, paragraph, image and link blocks", () => {
    const text = "# Title\nFirst line\n![Hero](https://assets.kovil.example/a.png)\n[Shop](https://kovil.example/shop)";
    const blocks = textToBlocks(text);
    expect(blocks).toEqual([
      { type: "heading", text: "Title" },
      { type: "paragraph", text: "First line" },
      { type: "image", alt: "Hero", src: "https://assets.kovil.example/a.png" },
      { type: "link", label: "Shop", href: "https://kovil.example/shop" },
    ]);
    expect(blocksToText(blocks)).toBe(text);
  });

  it("drops blank lines", () => {
    expect(textToBlocks("a\n\n  \nb")).toHaveLength(2);
  });
});

describe("toPublishAt", () => {
  it("returns undefined for blank and ISO for a local value", () => {
    expect(toPublishAt("")).toBeUndefined();
    expect(toPublishAt("2026-12-10T09:00")).toBe(new Date("2026-12-10T09:00").toISOString());
  });
});

describe("page request mapping", () => {
  it("omits blank locales, blank SEO and blank publish time", () => {
    const req = inputToRequest({ ...VALID, titles: { ...VALID.titles, ja: "  " }, bodies: { en: "Hi", ko: "" }, seoTitle: " " }, "blog");
    expect(req).toEqual({ kind: "blog", slug: "winter-kit", title: { en: "Winter kit", ko: "겨울 키트" }, body: { en: [{ type: "paragraph", text: "Hi" }] } });
  });

  it("round-trips an existing page into form state", () => {
    const input = pageToInput({
      id: "p1", kind: "news", slug: "x", status: "DRAFT", title: { en: "X", ko: "엑스" },
      body: { en: [{ type: "heading", text: "H" }] }, seoMeta: { title: "T" }, publishAt: "2026-12-10T00:00:00.000Z",
    });
    expect(input).toMatchObject({ bodies: { en: "# H" }, seoTitle: "T", seoDescription: "" });
    expect(input.publishAtLocal).toBe(toLocalInput("2026-12-10T00:00:00.000Z"));
  });
});
