import { describe, expect, it } from "vitest";
import { isPendingStatus, pollUntilSettled } from "./settle";

const noSleep = async () => {};

describe("pollUntilSettled", () => {
  it("returns immediately when the order is already settled", async () => {
    let calls = 0;
    const status = await pollUntilSettled(async () => { calls += 1; return "PAID"; }, noSleep, 5, 0);
    expect(status).toBe("PAID");
    expect(calls).toBe(1);
  });

  it("keeps polling while pending and stops once the status leaves pending", async () => {
    const seq = ["PENDING_PAYMENT", "PENDING_PAYMENT", "PAID"];
    const status = await pollUntilSettled(async () => seq.shift() ?? "PAID", noSleep, 5, 0);
    expect(status).toBe("PAID");
    expect(seq).toHaveLength(0);
  });

  it("gives up after the attempt budget and returns the last pending status", async () => {
    let calls = 0;
    const status = await pollUntilSettled(async () => { calls += 1; return "PENDING_PAYMENT"; }, noSleep, 3, 0);
    expect(status).toBe("PENDING_PAYMENT");
    expect(calls).toBe(3);
  });

  it("treats only pending statuses as unsettled", () => {
    expect(isPendingStatus("PENDING_PAYMENT")).toBe(true);
    expect(isPendingStatus("PAID")).toBe(false);
    expect(isPendingStatus("CANCELLED")).toBe(false);
  });
});
