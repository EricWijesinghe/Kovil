import { describe, expect, it, vi } from "vitest";
import { IMAGE_MAX_BYTES, imageProblem, mediaStep, pollMediaUrl, type MediaView } from "./mediaRules";

const view = (over: Partial<MediaView>): MediaView => ({ status: "READY", moderationStatus: "APPROVED", urls: { large: "https://cdn/x.jpg" }, ...over });

describe("imageProblem", () => {
  it("accepts jpeg, png and webp up to 20 MiB", () => {
    expect(imageProblem({ type: "image/webp", size: 1000 })).toBeNull();
    expect(imageProblem({ type: "image/jpeg", size: IMAGE_MAX_BYTES })).toBeNull();
  });
  it("rejects other types and oversize or empty files", () => {
    expect(imageProblem({ type: "image/gif", size: 1000 })).toBe("type");
    expect(imageProblem({ type: "image/png", size: IMAGE_MAX_BYTES + 1 })).toBe("size");
    expect(imageProblem({ type: "image/png", size: 0 })).toBe("size");
  });
});

describe("mediaStep", () => {
  it("is ready with the largest available URL", () => {
    expect(mediaStep(view({}))).toEqual({ kind: "ready", url: "https://cdn/x.jpg" });
  });
  it("waits while the worker is still running", () => {
    expect(mediaStep(view({ status: "PROCESSING", urls: {} }))).toEqual({ kind: "wait" });
  });
  it("fails on a rejected, failed or moderation-rejected asset", () => {
    expect(mediaStep(view({ status: "FAILED" }))).toEqual({ kind: "failed" });
    expect(mediaStep(view({ moderationStatus: "REJECTED" }))).toEqual({ kind: "failed" });
  });
});

describe("pollMediaUrl", () => {
  it("returns the URL once ready", async () => {
    const fetchView = vi.fn().mockResolvedValueOnce(view({ status: "PROCESSING", urls: {} })).mockResolvedValueOnce(view({}));
    const sleep = vi.fn().mockResolvedValue(undefined);
    await expect(pollMediaUrl(fetchView, sleep, 5, 10)).resolves.toBe("https://cdn/x.jpg");
    expect(sleep).toHaveBeenCalledTimes(1);
  });
  it("throws on failure and on timeout", async () => {
    await expect(pollMediaUrl(async () => view({ status: "FAILED" }), async () => {}, 3, 1)).rejects.toThrow("media-failed");
    await expect(pollMediaUrl(async () => view({ status: "PROCESSING", urls: {} }), async () => {}, 2, 1)).rejects.toThrow("media-timeout");
  });
});
