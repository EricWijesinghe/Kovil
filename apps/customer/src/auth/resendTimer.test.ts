import { describe, expect, it } from "vitest";
import { formatCountdown } from "./resendTimer";

describe("formatCountdown", () => {
  it("formats seconds as m:ss", () => {
    expect(formatCountdown(59)).toBe("0:59");
    expect(formatCountdown(60)).toBe("1:00");
    expect(formatCountdown(5)).toBe("0:05");
  });
});
