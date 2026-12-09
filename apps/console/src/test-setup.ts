import "@testing-library/jest-dom/vitest";
import { vi } from "vitest";
import { LOCALE_STORAGE_KEY } from "./i18n";

// Component tests assert English copy: stub storage so no stored locale leaks between tests.
const memory = new Map<string, string>();
vi.stubGlobal("localStorage", {
  getItem: (key: string) => memory.get(key) ?? null,
  setItem: (key: string, value: string) => void memory.set(key, String(value)),
  removeItem: (key: string) => void memory.delete(key),
  clear: () => memory.clear(),
});
localStorage.setItem(LOCALE_STORAGE_KEY, "en");
