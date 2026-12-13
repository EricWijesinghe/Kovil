import { afterEach, describe, expect, it, vi } from "vitest";

// Same contract as apps/customer: the Expo project and owner are the KOVIL org's, supplied per environment.
async function loadConfig(env: Record<string, string | undefined>) {
  vi.resetModules();
  for (const [k, v] of Object.entries(env)) vi.stubEnv(k, v as string);
  return (await import("../../app.config")).default;
}

afterEach(() => vi.unstubAllEnvs());

describe("app.config", () => {
  it("has no Expo project, owner or OTA unless the KOVIL org values are provided", async () => {
    const config = await loadConfig({ KOVIL_EAS_PROJECT_ID: "", KOVIL_EXPO_OWNER: "" });
    expect(config.extra?.eas?.projectId).toBeUndefined();
    expect(config.owner).toBeUndefined();
    expect(config.updates).toBeUndefined();
  });

  it("uses the project and owner from the environment", async () => {
    const id = "11111111-2222-3333-4444-555555555555";
    const config = await loadConfig({ KOVIL_EAS_PROJECT_ID: id, KOVIL_EXPO_OWNER: "kovil" });
    expect(config.extra?.eas?.projectId).toBe(id);
    expect(config.owner).toBe("kovil");
    expect(config.updates?.url).toBe(`https://u.expo.dev/${id}`);
  });

  it("is the Manager app with placeholder ids, no backup and the locked brand assets", async () => {
    const config = await loadConfig({});
    expect(config.slug).toBe("kovil-manager");
    expect(config.ios?.bundleIdentifier).toBe("com.kovilstyle.manager");
    expect(config.android?.package).toBe("com.kovilstyle.manager");
    expect(config.android?.allowBackup).toBe(false);
    expect(config.icon).toBe("./assets/icon.png");
    expect(config.android?.adaptiveIcon?.backgroundColor).toBe("#111111");
  });

  it("refuses plain-http origins in release builds", async () => {
    await expect(
      loadConfig({ KOVIL_RELEASE: "1", EXPO_PUBLIC_API_URL: "http://api.example.test" }),
    ).rejects.toThrow(/https/);
  });
});
