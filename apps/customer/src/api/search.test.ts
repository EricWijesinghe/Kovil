import { afterEach, describe, expect, it, vi } from "vitest";
import { LINEN_SHIRT } from "../__tests__/fixtures/products";

// api/client reads the React Native global __DEV__, which node does not define.
vi.hoisted(() => {
  Object.assign(globalThis, { __DEV__: false });
  process.env.EXPO_PUBLIC_API_URL = "https://api.test";
});
import { searchCatalog } from "./search";

const row = { ...LINEN_SHIRT, thumbnailUrl: LINEN_SHIRT.images[0] ?? "" };

describe("searchCatalog", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("passes the server typo correction and similar items through", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => Response.json({ items: [row], nextCursor: null, facets: null, didYouMean: "linen", similar: [] })));
    const page = await searchCatalog({ q: "linnen" } as never, null);
    expect(page.didYouMean).toBe("linen");
    expect(page.items.map((p) => p.id)).toEqual(["p-linen-shirt"]);
  });

  it("defaults didYouMean and similar when the server omits them", async () => {
    const fetchMock = vi.fn(async (_url: string) => Response.json({ items: [], nextCursor: null, facets: null }));
    vi.stubGlobal("fetch", fetchMock);
    const page = await searchCatalog({ q: "hanbok" } as never, null);
    expect(String(fetchMock.mock.calls[0]?.[0])).toMatch(/^https:\/\/api\.test\/v1\/products\?/);
    expect(page.didYouMean).toBeNull();
    expect(page.similar).toEqual([]);
    expect(page.items).toEqual([]);
  });

  it("rejects with ApiError when the server fails", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => Response.json({ code: "UNAVAILABLE" }, { status: 503 })));
    await expect(searchCatalog({ q: "x" } as never, null)).rejects.toMatchObject({ status: 503, code: "UNAVAILABLE" });
  });
});
