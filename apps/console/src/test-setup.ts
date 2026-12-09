import "@testing-library/jest-dom/vitest";
import { vi } from "vitest";
import { LOCALE_STORAGE_KEY } from "./i18n";

// Console defaults to ko (design P4-2) but component tests assert English copy: stub storage and pin the locale to en.
const memory = new Map<string, string>();
vi.stubGlobal("localStorage", {
  getItem: (key: string) => memory.get(key) ?? null,
  setItem: (key: string, value: string) => void memory.set(key, String(value)),
  removeItem: (key: string) => void memory.delete(key),
  clear: () => memory.clear(),
});
localStorage.setItem(LOCALE_STORAGE_KEY, "en");
