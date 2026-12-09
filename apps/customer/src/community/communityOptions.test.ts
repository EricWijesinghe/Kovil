import { describe, expect, it } from "vitest";
import { languageName, QUESTION_TOPICS, REPORT_REASONS } from "./communityOptions";

describe("community options", () => {
  it("offers the four question topics and five report reasons the server accepts", () => {
    expect(QUESTION_TOPICS).toEqual(["SIZE", "STYLING", "SKIN_TYPE", "OTHER"]);
    expect(REPORT_REASONS).toEqual(["SPAM", "ABUSE", "NUDITY", "FAKE", "STOLEN_PHOTO"]);
  });

  it("names a valid language code and falls back to the code for an invalid one", () => {
    expect(languageName("es")).not.toBe("");
    expect(languageName("!!")).toBe("!!");
  });
});
