import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { DEFAULT_LOCALE, pickLocale } from "./resolve";
import { LOCALE_STORAGE_KEY, parseStoredLocale, readStoredLocale, writeStoredLocale } from "./localeChoice";

describe("default locale", () => {
  it("is English when no device or stored language matches", () => {
    expect(DEFAULT_LOCALE).toBe("en");
    expect(pickLocale([])).toBe("en");
  });
});

describe("parseStoredLocale", () => {
  it("accepts a supported locale and rejects anything else", () => {
    expect(parseStoredLocale("ko")).toBe("ko");
    expect(parseStoredLocale("zh-Hans")).toBe("zh-Hans");
    expect(parseStoredLocale("xx")).toBeUndefined();
    expect(parseStoredLocale(null)).toBeUndefined();
  });
});

describe("locale persistence", () => {
  const store = new Map<string, string>();
  beforeEach(() => {
    store.clear();
    vi.stubGlobal("localStorage", {
      getItem: (k: string) => store.get(k) ?? null,
      setItem: (k: string, v: string) => void store.set(k, v),
    });
  });
  afterEach(() => vi.unstubAllGlobals());

  it("stores the switched locale and reads it back", () => {
    expect(readStoredLocale()).toBeUndefined();
    writeStoredLocale("ja");
    expect(store.get(LOCALE_STORAGE_KEY)).toBe("ja");
    expect(readStoredLocale()).toBe("ja");
  });

  it("ignores a corrupt stored value", () => {
    store.set(LOCALE_STORAGE_KEY, "not-a-locale");
    expect(readStoredLocale()).toBeUndefined();
  });
});
