import { describe, expect, it } from "vitest";
import { watchMediaQuery, type MediaQueryLike } from "./mediaQuery";

function fakeQuery(initial: boolean) {
  const listeners = new Set<() => void>();
  const mq: MediaQueryLike & { matches: boolean } = {
    matches: initial,
    addEventListener: (_type, l) => { listeners.add(l); },
    removeEventListener: (_type, l) => { listeners.delete(l); },
  };
  const toggle = (next: boolean) => { mq.matches = next; for (const l of [...listeners]) l(); };
  return { mq, toggle, listenerCount: () => listeners.size };
}

describe("watchMediaQuery", () => {
  it("reports the current match immediately", () => {
    const { mq } = fakeQuery(true);
    const seen: boolean[] = [];
    watchMediaQuery(mq, (m) => seen.push(m));
    expect(seen).toEqual([true]);
  });

  it("reports each toggle of the query", () => {
    const { mq, toggle } = fakeQuery(false);
    const seen: boolean[] = [];
    watchMediaQuery(mq, (m) => seen.push(m));
    toggle(true);
    toggle(false);
    expect(seen).toEqual([false, true, false]);
  });

  it("removes its listener on cleanup so later toggles are ignored", () => {
    const { mq, toggle, listenerCount } = fakeQuery(false);
    const seen: boolean[] = [];
    const stop = watchMediaQuery(mq, (m) => seen.push(m));
    stop();
    toggle(true);
    expect(listenerCount()).toBe(0);
    expect(seen).toEqual([false]);
  });

  it("does nothing when the query is unavailable", () => {
    const seen: boolean[] = [];
    const stop = watchMediaQuery(undefined, (m) => seen.push(m));
    expect(() => stop()).not.toThrow();
    expect(seen).toEqual([]);
  });
});
