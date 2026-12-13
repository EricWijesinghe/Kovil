import { describe, expect, it, vi } from "vitest";
import type { ApiClient } from "../api/client";
import { createClaimApi } from "./claimApi";

const fakeClient = () => {
  const send = vi.fn().mockResolvedValue({});
  return { client: { get: vi.fn(), send } as unknown as ApiClient, send };
};

describe("discretionary refund approval", () => {
  it("sends the step-up token header so the server lets the refund run", async () => {
    const { client, send } = fakeClient();
    await createClaimApi(client).approve("r1", undefined, "tok");
    expect(send).toHaveBeenCalledWith(
      "POST",
      "/v1/admin/discretionary-refunds/r1/approve",
      { note: undefined },
      { "X-Step-Up-Token": "tok" },
    );
  });

  it("sends no header on the first attempt (the server answers 412 and the UI prompts)", async () => {
    const { client, send } = fakeClient();
    await createClaimApi(client).approve("r1");
    expect(send.mock.calls[0]?.[3]).toBeUndefined();
  });

  it("exchanges a TOTP code for a step-up token", async () => {
    const { client, send } = fakeClient();
    await createClaimApi(client).stepUp("123456");
    expect(send).toHaveBeenCalledWith("POST", "/v1/auth/step-up", { code: "123456" });
  });
});
