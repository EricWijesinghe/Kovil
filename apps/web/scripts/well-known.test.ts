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
    expect(JSON.parse(must(files, "apple-app-site-association")).applinks.details[0].appIDs).toEqual(["ABCDE12345.com.kovilstyle.app"]);
    expect(JSON.parse(must(files, "assetlinks.json"))[0].target.sha256_cert_fingerprints).toEqual([FINGERPRINT]);
  });

  it("omits the AASA file when the Apple team id is unset", () => {
    const files = buildWellKnown({ ...ENV, KOVIL_APPLE_TEAM_ID: "" });
    expect(files["apple-app-site-association"]).toBeUndefined();
    expect(files["assetlinks.json"]).toBeDefined();
  });

  it("omits assetlinks when no Android fingerprint is set", () => {
    const files = buildWellKnown({ ...ENV, KOVIL_ANDROID_SHA256: "" });
    expect(files["assetlinks.json"]).toBeUndefined();
    expect(files["apple-app-site-association"]).toBeDefined();
  });

  it("fails when the team id or a fingerprint is malformed", () => {
    expect(() => buildWellKnown({ ...ENV, KOVIL_APPLE_TEAM_ID: "short" })).toThrow(/team id/);
    expect(() => buildWellKnown({ ...ENV, KOVIL_ANDROID_SHA256: "REPLACE_ME" })).toThrow(/SHA-256/);
  });
});
