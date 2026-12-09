import "@testing-library/jest-dom/vitest";
import { vi } from "vitest";
import { LOCALE_STORAGE_KEY } from "./i18n";
import { memoryStorage } from "./test-storage";

// The console opens in Korean (i18n/useT.ts). Component tests assert English copy, so they start from a
// stored "en" choice.
vi.stubGlobal("localStorage", memoryStorage({ [LOCALE_STORAGE_KEY]: "en" }));
