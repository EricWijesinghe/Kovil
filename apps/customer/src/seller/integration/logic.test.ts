import { describe, expect, it, vi } from "vitest";
import { isConnected, runDisconnect, runIssueKey, SOLUTION_NAME_MAX, validateSolutionName, type IntegrationApi } from "./logic";

const fakeApi = (overrides: Partial<IntegrationApi> = {}): IntegrationApi => ({
  issueApiKey: vi.fn(async (name: string) => ({ apiKey: `kvl_${name}`, apiKeyPrefix: "kvl_abcd" })),
  disconnect: vi.fn(async () => undefined),
  ...overrides,
});

describe("solution name validation", () => {
  it("rejects blank and over-long names", () => {
    expect(validateSolutionName("   ")).toBe("sellerIntegration.errors.nameInvalid");
    expect(validateSolutionName("x".repeat(SOLUTION_NAME_MAX + 1))).toBe("sellerIntegration.errors.nameInvalid");
  });

  it("accepts a trimmed name at the limit", () => {
    expect(validateSolutionName(` ${"x".repeat(SOLUTION_NAME_MAX)} `)).toBeNull();
  });
});

describe("issue key", () => {
  it("sends the trimmed name and returns the one-time key", async () => {
    const api = fakeApi();

    const result = await runIssueKey(api, "  ERP Pro ");

    expect(api.issueApiKey).toHaveBeenCalledWith("ERP Pro");
    expect(result).toEqual({ ok: true, value: { apiKey: "kvl_ERP Pro", apiKeyPrefix: "kvl_abcd" } });
  });

  it("does not call the server for an invalid name", async () => {
    const api = fakeApi();

    const result = await runIssueKey(api, "");

    expect(api.issueApiKey).not.toHaveBeenCalled();
    expect(result).toEqual({ ok: false, errorKey: "sellerIntegration.errors.nameInvalid" });
  });

  it("maps a server failure to an i18n key", async () => {
    const api = fakeApi({ issueApiKey: vi.fn(async () => { throw new Error("403"); }) });

    expect(await runIssueKey(api, "ERP")).toEqual({ ok: false, errorKey: "sellerIntegration.errors.issueFailed" });
  });
});

describe("disconnect", () => {
  it("maps a failure to an i18n key", async () => {
    const api = fakeApi({ disconnect: vi.fn(async () => { throw new Error("404"); }) });

    expect(await runDisconnect(api)).toEqual({ ok: false, errorKey: "sellerIntegration.errors.disconnectFailed" });
  });

  it("only CONNECTED counts as connected", () => {
    expect(isConnected("CONNECTED")).toBe(true);
    expect(isConnected("DISCONNECTED")).toBe(false);
    expect(isConnected("NOT_CONNECTED")).toBe(false);
  });
});
