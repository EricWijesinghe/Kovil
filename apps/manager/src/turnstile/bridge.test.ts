import { describe, expect, it } from "vitest";
import { bridge, getTurnstileToken } from "./bridge";

describe("turnstile bridge", () => {
  it("fails closed without a web origin", async () => {
    await expect(getTurnstileToken("")).rejects.toMatchObject({
      code: "TURNSTILE_FAILED",
      detail: "bridge_unconfigured",
    });
  });

  it("publishes a request and resolves with the bridge token", async () => {
    const pending = getTurnstileToken("https://kovilstyle.com");
    const req = bridge.get();
    expect(req?.url).toBe("https://kovilstyle.com/en/turnstile");
    req?.onMessage(JSON.stringify({ type: "turnstile", token: "tok" }));
    await expect(pending).resolves.toBe("tok");
    expect(bridge.get()).toBeNull();
  });

  it("rejects when the user cancels", async () => {
    const pending = getTurnstileToken("https://kovilstyle.com");
    bridge.get()?.fail("cancelled");
    await expect(pending).rejects.toMatchObject({ detail: "cancelled" });
  });
});
