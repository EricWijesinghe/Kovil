import { describe, expect, it } from "vitest";
import { toPost } from "./content";

describe("toPost", () => {
  it("picks the locale title, falling back to en then slug", () => {
    const page = { slug: "a", title: { en: "English" } };
    expect(toPost("blog", "ko", page).title).toBe("English");
    expect(toPost("blog", "ko", { slug: "b", title: { ko: "한국어" } }).title).toBe("한국어");
    expect(toPost("blog", "ko", { slug: "c" }).title).toBe("c");
  });

  it("maps seo description and date, and sanitizes the body", () => {
    const post = toPost("news", "en", {
      slug: "n",
      seoMeta: { description: "Summary" },
      publishAt: "2026-12-01T09:00:00Z",
      body: { blocks: [{ type: "paragraph", text: "Hello" }, { type: "iframe", src: "x" }] },
    });
    expect(post).toMatchObject({ kind: "news", locale: "en", description: "Summary", publishedAt: "2026-12-01" });
    expect(post.blocks).toEqual([{ type: "paragraph", text: "Hello" }]);
  });
});
