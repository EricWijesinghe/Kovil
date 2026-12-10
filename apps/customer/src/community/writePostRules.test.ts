import { describe, expect, it } from "vitest";
import { kindForFilter, photoMissing, submitLabelKey } from "./writePostRules";

describe("photoMissing", () => {
  it("requires a photo for OOTD only", () => {
    expect(photoMissing("OOTD", null)).toBe(true);
    expect(photoMissing("OOTD", "media-1")).toBe(false);
    expect(photoMissing("QUESTION", null)).toBe(false);
  });
});

describe("submitLabelKey", () => {
  it("labels a question as Post question", () => {
    expect(submitLabelKey("QUESTION")).toBe("community.write.submitQuestion");
    expect(submitLabelKey("OOTD")).toBe("community.write.submit");
  });
});

describe("kindForFilter", () => {
  it("maps my-posts chips to the server kind filter", () => {
    expect(kindForFilter("all")).toBeNull();
    expect(kindForFilter("ootd")).toBe("OOTD");
    expect(kindForFilter("questions")).toBe("QUESTION");
  });
});
