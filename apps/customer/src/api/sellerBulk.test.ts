import { afterEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "./client";
import { uploadBulkFile } from "./sellerBulk";

vi.mock("./config", () => ({ API_BASE_URL: "https://api.test", DEMO: false, USE_MOCK: false }));

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

describe("uploadBulkFile", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("returns row errors from a 422 without throwing", async () => {
    const body = { created: [], errors: [{ row: 3, field: "Price KRW", message: "must be a whole number" }] };
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => jsonResponse(422, body)),
    );

    await expect(uploadBulkFile(new Blob(["x"]), "t")).resolves.toEqual(body);
  });

  it("returns created ids from a 201", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => jsonResponse(201, { created: ["a"], errors: [] })),
    );

    await expect(uploadBulkFile(new Blob(["x"]), "t")).resolves.toEqual({ created: ["a"], errors: [] });
  });

  it("maps a problem response to ApiError with its code", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => jsonResponse(403, { code: "AUTH_FORBIDDEN" })),
    );

    await expect(uploadBulkFile(new Blob(["x"]), "t")).rejects.toEqual(new ApiError(403, "AUTH_FORBIDDEN"));
  });
});
