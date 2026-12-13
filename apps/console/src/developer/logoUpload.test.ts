import { describe, expect, it, vi } from "vitest";
import type { ApiClient } from "../api/client";
import { LogoUploadError, uploadLogo } from "./logoUpload";

const file = new Blob(["png"], { type: "image/png" });

const apiWith = (statuses: string[]) => {
  const send = vi.fn(async (_m: string, path: string) =>
    path === "/v1/media/uploads" ? { id: "m1", uploadUrl: "https://s3.example/put", method: "PUT", headers: { "Content-Type": "image/png" }, expiresAt: "" } : {},
  );
  const get = vi.fn(async () => {
    const status = statuses.shift() ?? "PROCESSING";
    return { id: "m1", status, urls: status === "READY" ? { large: "https://cdn.example/brand/m1-large.webp" } : {} };
  });
  return { api: { send, get } as unknown as ApiClient, send, get };
};

describe("uploadLogo", () => {
  it("reserves a BRAND id, uploads, completes and waits for READY", async () => {
    const { api, send } = apiWith(["PROCESSING", "READY"]);
    const put = vi.fn().mockResolvedValue(new Response(null, { status: 200 }));

    const out = await uploadLogo(file, { api, put, sleep: async () => undefined });

    expect(out).toEqual({ id: "m1", url: "https://cdn.example/brand/m1-large.webp" });
    expect(send).toHaveBeenNthCalledWith(1, "POST", "/v1/media/uploads", { purpose: "BRAND", contentType: "image/png", contentLength: 3 });
    expect(put).toHaveBeenCalledWith("https://s3.example/put", expect.objectContaining({ method: "PUT" }));
    expect(send).toHaveBeenNthCalledWith(2, "POST", "/v1/media/uploads/m1/complete");
  });

  it("fails on a rejected asset or a failed PUT", async () => {
    const ok = vi.fn().mockResolvedValue(new Response(null, { status: 200 }));
    await expect(uploadLogo(file, { api: apiWith(["REJECTED"]).api, put: ok, sleep: async () => undefined })).rejects.toEqual(new LogoUploadError("rejected"));
    const bad = vi.fn().mockResolvedValue(new Response(null, { status: 403 }));
    await expect(uploadLogo(file, { api: apiWith([]).api, put: bad })).rejects.toEqual(new LogoUploadError("upload"));
  });

  it("times out when processing never finishes", async () => {
    const ok = vi.fn().mockResolvedValue(new Response(null, { status: 200 }));
    await expect(uploadLogo(file, { api: apiWith([]).api, put: ok, sleep: async () => undefined, maxPolls: 2 })).rejects.toEqual(new LogoUploadError("timeout"));
  });
});
