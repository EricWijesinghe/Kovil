import { parseEnv } from "./env";

const CONSOLE = "https://console.example.test";

describe("parseEnv", () => {
  it("accepts separate API and ads origins", () => {
    const env = parseEnv({ VITE_API_BASE_URL: "https://api.example.test/", VITE_ADS_ORIGIN: "https://ads.example.test" }, CONSOLE);
    expect(env).toEqual({ apiBase: "https://api.example.test", adsOrigin: "https://ads.example.test" });
  });

  it("accepts a build without an ads origin (login must still render)", () => {
    const env = parseEnv({ VITE_API_BASE_URL: "https://api.example.test" }, CONSOLE);
    expect(env).toEqual({ apiBase: "https://api.example.test", adsOrigin: undefined });
  });

  it("rejects a missing API base URL", () => {
    expect(() => parseEnv({ VITE_ADS_ORIGIN: "https://ads.example.test" }, CONSOLE)).toThrow("VITE_API_BASE_URL is required");
  });

  it("rejects an ads origin equal to the console origin", () => {
    expect(() => parseEnv({ VITE_API_BASE_URL: "https://api.example.test", VITE_ADS_ORIGIN: CONSOLE }, CONSOLE)).toThrow(
      "ADR-035",
    );
  });
});
