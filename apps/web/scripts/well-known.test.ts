import { describe, expect, it } from "vitest";
import { buildWellKnown } from "./well-known.mjs";

const FINGERPRINT = `${"AA:".repeat(31)}AA`;
const ENV = { KOVIL_APPLE_TEAM_ID: "ABCDE12345", KOVIL_ANDROID_SHA256: FINGERPRINT };

function must(files: Record<string, string>, name: string): string {
  const body = files[name];
  if (body === undefined) throw new Error(`missing well-known file ${name}`);
  return body;
}

describe("buildWellKnown", () => {
  it("builds AASA and assetlinks from env identifiers", () => {
    const files = buildWellKnown(ENV);
    expect(JSON.parse(must(files, "apple-app-site-association")).applinks.details[0].appIDs).toEqual(["ABCDE12345.com.kovil.app"]);
    expect(JSON.parse(must(files, "assetlinks.json"))[0].target.sha256_cert_fingerprints).toEqual([FINGERPRINT]);
  });

  it("fails when the team id or a fingerprint is missing or malformed", () => {
    expect(() => buildWellKnown({ ...ENV, KOVIL_APPLE_TEAM_ID: "" })).toThrow(/team id/);
    expect(() => buildWellKnown({ ...ENV, KOVIL_ANDROID_SHA256: "" })).toThrow(/SHA-256/);
    expect(() => buildWellKnown({ ...ENV, KOVIL_ANDROID_SHA256: "REPLACE_ME" })).toThrow(/SHA-256/);
  });
});
