import { describe, expect, it } from "vitest";
import { initialDraft, toReviewRequest, type ReviewDraft } from "./draft";

const draft: ReviewDraft = { rating: 4, title: " Nice ", body: "Good", heightCm: "", weightKg: "", usualSize: "", bodyOptIn: false };

describe("toReviewRequest", () => {
  it("rejects ratings outside 1 to 5", () => {
    expect(toReviewRequest({ ...draft, rating: 0 })).toEqual({ ok: false, errorKey: "reviews.err.rating" });
    expect(toReviewRequest({ ...draft, rating: 6 })).toEqual({ ok: false, errorKey: "reviews.err.rating" });
  });

  it("trims text and drops body metrics when not opted in", () => {
    const r = toReviewRequest({ ...draft, heightCm: "999" });
    expect(r).toEqual({ ok: true, value: { rating: 4, fit: undefined, title: "Nice", body: "Good", bodyOptIn: false } });
  });

  it("sends height and weight only when opted in and within range", () => {
    const r = toReviewRequest({ ...draft, bodyOptIn: true, heightCm: "170", weightKg: "" });
    expect(r.ok && r.value.heightCm).toBe(170);
    expect(r.ok && r.value.weightKg).toBeUndefined();
  });

  it("sends the usual size with the body opt-in and trims it", () => {
    const r = toReviewRequest({ ...draft, bodyOptIn: true, heightCm: "170", usualSize: " M " });
    expect(r.ok && r.value.usualSize).toBe("M");
  });

  it("leaves the usual size out when not opted in", () => {
    const r = toReviewRequest({ ...draft, usualSize: "M" });
    expect(r.ok && r.value.usualSize).toBeUndefined();
  });

  it("rejects a usual size longer than the contract allows", () => {
    expect(toReviewRequest({ ...draft, bodyOptIn: true, usualSize: "x".repeat(21) })).toEqual({ ok: false, errorKey: "reviews.err.usualSize" });
  });

  it("rejects an opted-in height outside 100 to 250", () => {
    expect(toReviewRequest({ ...draft, bodyOptIn: true, heightCm: "300" })).toEqual({ ok: false, errorKey: "reviews.err.bodyRange" });
  });
});

describe("initialDraft", () => {
  it("starts blank with no rating for a new review", () => {
    expect(initialDraft()).toMatchObject({ rating: 0, title: "", bodyOptIn: false });
  });

  it("opts in when the existing review carries body metrics", () => {
    expect(initialDraft({ rating: 3, fit: "LARGE", title: null, body: "ok", heightCm: 170, weightKg: null, usualSize: "L" })).toMatchObject({
      rating: 3, fit: "LARGE", heightCm: "170", weightKg: "", usualSize: "L", bodyOptIn: true,
    });
  });
});

describe("toReviewRequest with the 20-character minimum and photos", () => {
  it("refuses a body under the minimum", () => {
    expect(toReviewRequest({ ...draft, body: "Too short" }, 20)).toEqual({ ok: false, errorKey: "reviewWrite.err.minChars" });
  });

  it("sends uploaded photo ids, at most five", () => {
    const body = "Great stretch, the long length is perfect.";
    const r = toReviewRequest({ ...draft, body, mediaIds: ["a", "b", "c", "d", "e", "f"] }, 20);
    expect(r.ok && r.value.mediaIds).toEqual(["a", "b", "c", "d", "e"]);
  });
});
