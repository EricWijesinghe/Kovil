import { existsSync, readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { describe, expect, it } from "vitest";
import { LOCALES } from "./resolve";

// index.tsx pulls react-native, so the loader table is checked against its source text instead of imported.
const here = dirname(fileURLToPath(import.meta.url));
const source = readFileSync(resolve(here, "index.tsx"), "utf8");
const localesDir = resolve(here, "../../../../packages/i18n/locales");

describe("locale loaders (ADR-029, 21 locales)", () => {
  const builtin = new Set(["en", "ko"]);

  it.each(LOCALES.filter((l) => !builtin.has(l)))("%s has a loader wired to an existing locale file", (locale) => {
    const key = locale.includes("-") ? `"${locale}"` : locale;
    const line = source.split("\n").find((l) => l.trimStart().startsWith(`${key}: () => import(`));
    expect(line, `missing loader for ${locale}`).toBeDefined();
    const file = /locales\/([^"]+\.json)/.exec(line ?? "")?.[1];
    expect(file).toBe(`${locale}.json`);
    expect(existsSync(resolve(localesDir, `${locale}.json`))).toBe(true);
  });
});
