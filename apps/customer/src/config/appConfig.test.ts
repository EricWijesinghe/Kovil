import { afterEach, describe, expect, it, vi } from "vitest";

// The Expo project and owner must be KOVIL's organization, supplied per environment, never a hardcoded
// personal or DODA-era id (owner, 2026-12-13).
async function loadConfig(env: Record<string, string | undefined>) {
  vi.resetModules();
  for (const [k, v] of Object.entries(env)) vi.stubEnv(k, v as string);
  return (await import("../../app.config")).default;
}

afterEach(() => vi.unstubAllEnvs());

describe("app.config Expo account", () => {
  it("has no Expo project or owner unless the KOVIL org values are provided", async () => {
    const config = await loadConfig({ KOVIL_EAS_PROJECT_ID: "", KOVIL_EXPO_OWNER: "" });
    expect(config.extra?.eas?.projectId).toBeUndefined();
    expect(config.owner).toBeUndefined();
    expect(config.updates).toBeUndefined();
  });

  it("uses the KOVIL org project and owner from the environment", async () => {
    const config = await loadConfig({ KOVIL_EAS_PROJECT_ID: "11111111-2222-3333-4444-555555555555", KOVIL_EXPO_OWNER: "kovil" });
    expect(config.extra?.eas?.projectId).toBe("11111111-2222-3333-4444-555555555555");
    expect(config.owner).toBe("kovil");
    expect(config.updates?.url).toBe("https://u.expo.dev/11111111-2222-3333-4444-555555555555");
  });

  it("never points at the DODA-era or personal Expo project", async () => {
    const config = await loadConfig({ KOVIL_EAS_PROJECT_ID: "", KOVIL_EXPO_OWNER: "" });
    expect(JSON.stringify(config)).not.toContain("5c3837a8-2cc1-419a-a29e-a57308350c69");
  });
});

describe("app.config photo library permission", () => {
  it("declares the photo library purpose string and blocks camera and microphone (picker is library-only)", async () => {
    const config = await loadConfig({});
    const entry = config.plugins?.find((p) => Array.isArray(p) && p[0] === "expo-image-picker") as
      | [string, Record<string, unknown>]
      | undefined;
    expect(entry).toBeDefined();
    expect(typeof entry?.[1].photosPermission).toBe("string");
    expect(entry?.[1].cameraPermission).toBe(false);
    expect(entry?.[1].microphonePermission).toBe(false);
  });
});
