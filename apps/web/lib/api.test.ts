import { afterEach, describe, expect, it, vi } from "vitest";
import { getJson, getProductIdsInShard } from "./api";
import { shardOf } from "./seo";

const page = (ids: string[], nextCursor: string | null) => ({
  ok: true,
  status: 200,
  json: async () => ({ items: ids.map((id) => ({ id })), nextCursor }),
});

afterEach(() => {
  vi.unstubAllEnvs();
  vi.unstubAllGlobals();
});

describe("getProductIdsInShard", () => {
  it("walks every cursor page and keeps only ids in the requested shard", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_URL", "https://api.example.test");
    const all = ["a", "b", "c", "d", "e", "f"];
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(page(all.slice(0, 3), "c1"))
      .mockResolvedValueOnce(page(all.slice(3), null));
    vi.stubGlobal("fetch", fetchMock);

    const ids = await getProductIdsInShard(0, 2);

    expect(ids).toEqual(all.filter((id) => shardOf(id, 2) === 0));
    expect(fetchMock.mock.calls[1]?.[0]).toContain("cursor=c1");
  });

  it("throws when the API repeats a cursor instead of looping forever", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_URL", "https://api.example.test");
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(page(["a"], "same")));
    await expect(getProductIdsInShard(0, 1)).rejects.toThrow(/cursor loop/);
  });
});

describe("unconfigured API", () => {
  it("returns empty data without fetching, and warns once", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_URL", "");
    vi.stubEnv("SITE_ENV", "production");
    vi.stubEnv("NEXT_PHASE", "phase-production-build");
    const fetchMock = vi.fn();
    const warn = vi.spyOn(console, "warn").mockImplementation(() => {});
    vi.stubGlobal("fetch", fetchMock);

    expect(await getJson("/v1/products/x")).toBeNull();
    expect(await getProductIdsInShard(0, 1)).toEqual([]);

    expect(fetchMock).not.toHaveBeenCalled();
    expect(warn).toHaveBeenCalledTimes(1);
    warn.mockRestore();
  });

  it("still fails closed for production runtime requests", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_URL", "");
    vi.stubEnv("SITE_ENV", "production");
    vi.stubEnv("NEXT_PHASE", "");
    await expect(getJson("/v1/products/x")).rejects.toThrow(/NEXT_PUBLIC_API_BASE_URL/);
  });
});
