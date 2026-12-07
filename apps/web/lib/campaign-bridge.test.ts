import { describe, expect, it } from "vitest";
import { MAX_FRAME_HEIGHT, parseFrameMessage } from "./campaign-bridge";

describe("parseFrameMessage", () => {
  it("accepts allowlisted event types", () => {
    expect(parseFrameMessage({ type: "click" })).toEqual({ type: "click" });
    expect(parseFrameMessage({ type: "impression" })).toEqual({ type: "impression" });
  });

  it("rejects unknown types and non-objects", () => {
    expect(parseFrameMessage({ type: "navigate" })).toBeNull();
    expect(parseFrameMessage("click")).toBeNull();
    expect(parseFrameMessage(null)).toBeNull();
  });

  it("clamps height into range and rejects non-numeric height", () => {
    expect(parseFrameMessage({ type: "height", value: 99999 })).toEqual({ type: "height", value: MAX_FRAME_HEIGHT });
    expect(parseFrameMessage({ type: "height", value: -5 })).toEqual({ type: "height", value: 0 });
    expect(parseFrameMessage({ type: "height", value: "300" })).toBeNull();
  });
});
