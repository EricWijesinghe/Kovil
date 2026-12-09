import { parseEnv } from "./env";

describe("parseEnv", () => {
  it("normalises the API base URL to its origin", () => {
    expect(parseEnv({ VITE_API_BASE_URL: "https://api.example.test/" })).toEqual({ apiBase: "https://api.example.test" });
  });

  it("rejects a missing API base URL", () => {
    expect(() => parseEnv({})).toThrow("VITE_API_BASE_URL is required");
  });

  it("rejects a relative API base URL", () => {
    expect(() => parseEnv({ VITE_API_BASE_URL: "/api" })).toThrow("absolute URL");
  });
});
