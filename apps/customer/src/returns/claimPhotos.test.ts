import { afterEach, describe, expect, it, vi } from "vitest";

vi.mock("../api/client", () => ({ apiRequest: vi.fn() }));
vi.mock("../seller/wizard/sellerDocuments", () => ({ waitForReady: vi.fn(async () => undefined) }));

import { apiRequest } from "../api/client";
import { MAX_PHOTO_BYTES, photoProblem, uploadReturnPhoto } from "./claimPhotos";

const apiMock = vi.mocked(apiRequest);

function stubFetch(blob: Blob, putOk = true) {
  const fetchMock = vi.fn(async (url: string) => {
    if (url === "file:///picked.jpg") return new Response(blob);
    return new Response(null, { status: putOk ? 200 : 500 });
  });
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

afterEach(() => {
  vi.unstubAllGlobals();
  apiMock.mockReset();
});

describe("photoProblem", () => {
  it("accepts JPEG, PNG and WEBP under the 10 MB limit", () => {
    expect(photoProblem("image/jpeg", 1000)).toBeNull();
    expect(photoProblem("image/png", MAX_PHOTO_BYTES)).toBeNull();
    expect(photoProblem("image/webp", 1)).toBeNull();
  });
  it("rejects other types and oversize files before any upload", () => {
    expect(photoProblem("image/gif", 1)).toBe("type");
    expect(photoProblem("image/jpeg", MAX_PHOTO_BYTES + 1)).toBe("size");
  });
});

describe("uploadReturnPhoto", () => {
  it("uploads with the RETURN purpose and returns the media id once READY", async () => {
    apiMock
      .mockResolvedValueOnce({ id: "m-1", uploadUrl: "https://put.example/x", method: "PUT", headers: { "Content-Type": "image/jpeg" } })
      .mockResolvedValueOnce(undefined);
    const fetchMock = stubFetch(new Blob(["abc"], { type: "image/jpeg" }));

    const result = await uploadReturnPhoto("tok", "file:///picked.jpg", "image/jpeg");

    expect(result).toEqual({ ok: true, id: "m-1" });
    expect(apiMock).toHaveBeenNthCalledWith(1, "/v1/media/uploads", expect.objectContaining({
      method: "POST", token: "tok", body: { purpose: "RETURN", contentType: "image/jpeg", contentLength: 3 },
    }));
    expect(apiMock).toHaveBeenNthCalledWith(2, "/v1/media/uploads/m-1/complete", expect.objectContaining({ method: "POST" }));
    expect(fetchMock).toHaveBeenCalledWith("https://put.example/x", expect.objectContaining({ method: "PUT" }));
  });

  it("reports a failed PUT without completing the upload", async () => {
    apiMock.mockResolvedValueOnce({ id: "m-2", uploadUrl: "https://put.example/y", method: "PUT", headers: {} });
    stubFetch(new Blob(["abc"], { type: "image/png" }), false);

    expect(await uploadReturnPhoto("tok", "file:///picked.jpg", null)).toEqual({ ok: false, problem: "failed" });
    expect(apiMock).toHaveBeenCalledTimes(1);
  });

  it("refuses a wrong type before asking the API for a ticket", async () => {
    stubFetch(new Blob(["gif"], { type: "image/gif" }));

    expect(await uploadReturnPhoto("tok", "file:///picked.jpg", "image/gif")).toEqual({ ok: false, problem: "type" });
    expect(apiMock).not.toHaveBeenCalled();
  });
});
