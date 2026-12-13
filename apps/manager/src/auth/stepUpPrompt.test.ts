import { describe, expect, it } from "vitest";
import { createPromptStore } from "./stepUpPrompt";

describe("step-up prompt store", () => {
  it("publishes a prompt and resolves with the trimmed code", async () => {
    const store = createPromptStore();
    const p = store.prompt(true);
    expect(store.get()?.invalid).toBe(true);
    store.get()?.submit(" 123456 ");
    await expect(p).resolves.toBe("123456");
    expect(store.get()).toBeNull();
  });

  it("cancels the previous prompt when a new one opens", async () => {
    const store = createPromptStore();
    const first = store.prompt(false);
    const second = store.prompt(false);
    await expect(first).resolves.toBeNull();
    store.get()?.cancel();
    await expect(second).resolves.toBeNull();
  });
});
