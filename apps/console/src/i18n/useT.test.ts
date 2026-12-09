import { afterEach, describe, expect, it, vi } from "vitest";
import { memoryStorage } from "../test-storage";

describe("console locale default", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
    vi.resetModules();
  });

  it("opens in Korean on a first visit", async () => {
    vi.stubGlobal("localStorage", memoryStorage());
    const { LOCALE } = await import("./useT");
    expect(LOCALE).toBe("ko");
  });

  it("keeps the English choice a visitor stored", async () => {
    vi.stubGlobal("localStorage", memoryStorage({ "kovil.locale.v1": "en" }));
    const { LOCALE } = await import("./useT");
    expect(LOCALE).toBe("en");
  });
});
