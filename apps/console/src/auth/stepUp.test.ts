import { describe, expect, it, vi } from "vitest";
import { ApiError } from "../api/client";
import { stepUpHeaders, withStepUp } from "./stepUp";

const required = () => new ApiError(412, "STEP_UP_REQUIRED", "step-up required");
const badCode = () => new ApiError(401, "INVALID_CREDENTIALS", "Invalid credentials");
const issued = (stepUpToken: string) => ({ stepUpToken, expiresAt: "2026-12-07T00:05:00Z" });

describe("withStepUp", () => {
  it("returns the first attempt without prompting when no step-up is needed", async () => {
    const prompt = vi.fn();
    const exchange = vi.fn();
    await expect(withStepUp(async () => "ok", prompt, exchange)).resolves.toBe("ok");
    expect(prompt).not.toHaveBeenCalled();
  });

  it("retries once with the token after a valid code", async () => {
    const attempt = vi.fn().mockRejectedValueOnce(required()).mockResolvedValueOnce("approved");
    const prompt = vi.fn().mockResolvedValueOnce("123456");
    const exchange = vi.fn().mockResolvedValueOnce(issued("tok-1"));
    await expect(withStepUp(attempt, prompt, exchange)).resolves.toBe("approved");
    expect(exchange).toHaveBeenCalledWith("123456");
    expect(attempt).toHaveBeenLastCalledWith("tok-1");
  });

  it("re-prompts with invalid=true after a wrong code", async () => {
    const attempt = vi.fn().mockRejectedValueOnce(required()).mockResolvedValueOnce("approved");
    const prompt = vi.fn().mockResolvedValueOnce("000000").mockResolvedValueOnce("654321");
    const exchange = vi.fn().mockRejectedValueOnce(badCode()).mockResolvedValueOnce(issued("tok-2"));
    await expect(withStepUp(attempt, prompt, exchange)).resolves.toBe("approved");
    expect(prompt.mock.calls).toEqual([[false], [true]]);
    expect(attempt).toHaveBeenLastCalledWith("tok-2");
  });

  it("rethrows the original 412 when the user cancels", async () => {
    const attempt = vi.fn().mockRejectedValue(required());
    const prompt = vi.fn().mockResolvedValueOnce(null);
    const exchange = vi.fn();
    await expect(withStepUp(attempt, prompt, exchange)).rejects.toMatchObject({ code: "STEP_UP_REQUIRED" });
    expect(exchange).not.toHaveBeenCalled();
    expect(attempt).toHaveBeenCalledTimes(1);
  });

  it("does not prompt for other errors", async () => {
    const prompt = vi.fn();
    await expect(withStepUp(async () => { throw new ApiError(403, "AUTH_FORBIDDEN"); }, prompt, vi.fn())).rejects.toMatchObject({ status: 403 });
    expect(prompt).not.toHaveBeenCalled();
  });
});

describe("stepUpHeaders", () => {
  it("is undefined without a token and sets X-Step-Up-Token otherwise", () => {
    expect(stepUpHeaders()).toBeUndefined();
    expect(stepUpHeaders("abc")).toEqual({ "X-Step-Up-Token": "abc" });
  });
});
