import { describe, expect, it } from "vitest";
import { displayedDescription, displayedTitle } from "./translationPreview";

const base = { titleSource: "울 코트", titleAuto: "Wool coat", titleEdited: null, descriptionSource: "따뜻한 코트", descriptionAuto: "Warm coat", descriptionEdited: null };

describe("translation preview", () => {
  it("shows the seller edit first, then machine text, then Korean", () => {
    expect(displayedTitle({ ...base, titleEdited: "Coat, edited" })).toBe("Coat, edited");
    expect(displayedTitle(base)).toBe("Wool coat");
    expect(displayedTitle({ ...base, titleAuto: null })).toBe("울 코트");
  });

  it("previews the description with the same precedence", () => {
    expect(displayedDescription(base)).toBe("Warm coat");
    expect(displayedDescription({ ...base, descriptionEdited: "Edited" })).toBe("Edited");
    expect(displayedDescription({ ...base, descriptionAuto: null, descriptionSource: null })).toBe("");
  });
});
