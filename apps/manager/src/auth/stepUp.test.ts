import { describe, expect, it, vi } from "vitest";
import { ApiError } from "../api/errors";
import { stepUpHeaders, withStepUp } from "./stepUp";

const required = new ApiError(412, "STEP_UP_REQUIRED");

describe("withStepUp", () => {
  it("passes through when no step-up is needed", async () => {
    const prompt = vi.fn();
    await expect(withStepUp(async () => 1, prompt, vi.fn())).resolves.toBe(1);
    expect(prompt).not.toHaveBeenCalled();
  });

  it("prompts, re-prompts after a wrong code and retries with the token", async () => {
    const attempt = vi.fn(async (token?: string) => {
      if (!token) throw required;
      return token;
    });
    const prompt = vi
      .fn<(invalid: boolean) => Promise<string | null>>()
      .mockResolvedValueOnce("000000")
      .mockResolvedValueOnce("123456");
    const exchange = vi.fn(async (code: string) => {
      if (code !== "123456") throw new ApiError(401, "INVALID_CREDENTIALS");
      return { stepUpToken: "su", expiresAt: "" };
    });
    await expect(withStepUp(attempt, prompt, exchange)).resolves.toBe("su");
    expect(prompt.mock.calls.map((c) => c[0])).toEqual([false, true]);
  });

  it("rethrows the 412 when cancelled and other errors as-is", async () => {
    await expect(
      withStepUp(
        async () => {
          throw required;
        },
        async () => null,
        vi.fn(),
      ),
    ).rejects.toBe(required);
    const other = new ApiError(500, "X");
    await expect(
      withStepUp(
        async () => {
          throw other;
        },
        vi.fn(),
        vi.fn(),
      ),
    ).rejects.toBe(other);
  });

  it("builds headers only with a token", () => {
    expect(stepUpHeaders()).toBeUndefined();
    expect(stepUpHeaders("t")).toEqual({ "X-Step-Up-Token": "t" });
  });
});
