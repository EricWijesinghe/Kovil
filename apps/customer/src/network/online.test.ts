import { describe, expect, it } from "vitest";
import { readOnline, subscribeOnline, type ConnectivitySource } from "./online";

function fakeSource(onLine: boolean) {
  const listeners = new Map<string, Set<() => void>>();
  const source: ConnectivitySource & { fire(type: "online" | "offline"): void } = {
    onLine,
    addEventListener: (type, l) => void listeners.set(type, (listeners.get(type) ?? new Set()).add(l)),
    removeEventListener: (type, l) => void listeners.get(type)?.delete(l),
    fire: (type) => listeners.get(type)?.forEach((l) => l()),
  };
  return source;
}

describe("readOnline", () => {
  it("reports online when there is no connectivity source (native)", () => {
    expect(readOnline(undefined)).toBe(true);
  });

  it("reads the browser flag", () => {
    expect(readOnline(fakeSource(false))).toBe(false);
  });
});

describe("subscribeOnline", () => {
  it("emits each transition and stops after unsubscribe", () => {
    const source = fakeSource(true);
    const seen: boolean[] = [];
    const stop = subscribeOnline(source, (online) => seen.push(online));
    source.fire("offline");
    source.fire("online");
    stop();
    source.fire("offline");
    expect(seen).toEqual([false, true]);
  });
});
