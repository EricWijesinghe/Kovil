import { describe, expect, it } from "vitest";
import { pageMetadata } from "./metadata";

// C-30: the product share link must carry per-product OG tags for messenger previews.
describe("product share metadata (C-30)", () => {
  const meta = pageMetadata({
    locale: "en",
    path: "/products/demo-01",
    title: "Boxy Cotton Tee",
    description: "KOVIL · Boxy Cotton Tee",
  });

  it("sets OG title, description and site name", () => {
    expect(meta.openGraph).toMatchObject({
      title: "Boxy Cotton Tee",
      description: "KOVIL · Boxy Cotton Tee",
      siteName: "KOVIL",
      type: "website",
    });
  });

  it("points the canonical and OG URL at the per-locale product page", () => {
    expect(meta.alternates?.canonical).toMatch(/\/en\/products\/demo-01$/);
    expect(meta.openGraph).toHaveProperty("url", meta.alternates?.canonical);
  });

  it("uses a large Twitter card with the same title", () => {
    expect(meta.twitter).toMatchObject({ card: "summary_large_image", title: "Boxy Cotton Tee" });
  });
});
