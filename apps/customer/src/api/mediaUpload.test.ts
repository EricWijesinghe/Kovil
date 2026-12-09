import { afterEach, describe, expect, it, vi } from "vitest";

// api/client reads the React Native global __DEV__, which node does not define.
vi.hoisted(() => {
  Object.assign(globalThis, { __DEV__: false });
  process.env.EXPO_PUBLIC_API_URL = "https://api.test";
});
import { uploadMediaAsset, waitForReady } from "./mediaUpload";

const file = { uri: "file:///a.jpg", name: "a.jpg", mimeType: "image/jpeg", size: 10 };
const noSleep = () => Promise.resolve();

describe("uploadMediaAsset", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("returns the media id once the upload is READY", async () => {
    const calls: string[] = [];
    vi.stubGlobal("fetch", vi.fn(async (url: string, init?: RequestInit) => {
      calls.push(url);
      if (url === "file:///a.jpg") return new Response(new Blob(["x"]));
      if (url.startsWith("https://upload")) return new Response(null, { status: 200 });
      if (url.endsWith("/v1/media/uploads")) {
        return Response.json({ id: "m-1", uploadUrl: "https://upload/x", method: "PUT", headers: {} });
      }
      if (url.endsWith("/complete")) return Response.json({});
      expect(init?.method ?? "GET").toBe("GET");
      return Response.json({ status: "READY" });
    }));

    await expect(uploadMediaAsset("tok", "CHAT", file, noSleep)).resolves.toBe("m-1");
    expect(calls.some((u) => u.endsWith("/v1/media/m-1/complete") || u.endsWith("/v1/media/uploads/m-1/complete"))).toBe(true);
  });

  it("throws when the PUT fails", async () => {
    vi.stubGlobal("fetch", vi.fn(async (url: string) => {
      if (url === "file:///a.jpg") return new Response(new Blob(["x"]));
      if (url.endsWith("/v1/media/uploads")) return Response.json({ id: "m-1", uploadUrl: "https://upload/x", method: "PUT", headers: {} });
      return new Response(null, { status: 403 });
    }));
    await expect(uploadMediaAsset("tok", "RETURN", file, noSleep)).rejects.toThrow("media PUT 403");
  });
});

describe("waitForReady", () => {
  it("fails a rejected upload without waiting", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => Response.json({ status: "REJECTED" })));
    await expect(waitForReady("t", "m1", noSleep)).rejects.toThrow("media rejected");
  });
});
