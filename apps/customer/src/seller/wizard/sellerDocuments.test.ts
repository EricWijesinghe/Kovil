import { describe, expect, it, vi } from "vitest";
import { waitForReady } from "./sellerDocuments";

vi.mock("../../api/client", () => ({ apiRequest: vi.fn() }));
const { apiRequest } = await import("../../api/client");
const mocked = vi.mocked(apiRequest);
const noSleep = () => Promise.resolve();

describe("waitForReady", () => {
  it("returns once the media asset is READY", async () => {
    mocked.mockResolvedValueOnce({ status: "UPLOADED" }).mockResolvedValueOnce({ status: "READY" });
    await expect(waitForReady("t", "m1", noSleep)).resolves.toBeUndefined();
    expect(mocked).toHaveBeenCalledTimes(2);
  });

  it("fails fast when moderation rejects the document", async () => {
    mocked.mockResolvedValueOnce({ status: "REJECTED" });
    await expect(waitForReady("t", "m1", noSleep)).rejects.toThrow("document rejected");
  });

  it("gives up after the poll budget", async () => {
    mocked.mockResolvedValue({ status: "UPLOADED" });
    await expect(waitForReady("t", "m1", noSleep)).rejects.toThrow("document not ready");
    mocked.mockReset();
  });
});
