import { describe, expect, it } from "vitest";
import { LOADERS } from "./loaders";
import { LOCALES } from "./resolve";

describe("locale loaders", () => {
  it("every locale other than the bundled en and ko has an on-demand loader", () => {
    const missing = LOCALES.filter((l) => l !== "en" && l !== "ko" && !LOADERS[l]);
    expect(missing).toEqual([]);
  });
  it("loads a dictionary for a sample of locales", async () => {
    const dict = await LOADERS.ja?.();
    expect(dict?.default).toBeTruthy();
  });
});
