import { beforeEach, describe, expect, it, vi } from "vitest";

// PROJECT_ID is read at module load, so the env must be set before the import below.
vi.hoisted(() => {
  process.env.EXPO_PUBLIC_EAS_PROJECT_ID = "proj";
});

const mocks = vi.hoisted(() => ({
  getPermissionsAsync: vi.fn(),
  requestPermissionsAsync: vi.fn(),
  getExpoPushTokenAsync: vi.fn(),
  apiRequest: vi.fn(),
}));

vi.mock("expo-notifications", () => ({
  getPermissionsAsync: mocks.getPermissionsAsync,
  requestPermissionsAsync: mocks.requestPermissionsAsync,
  getExpoPushTokenAsync: mocks.getExpoPushTokenAsync,
}));
vi.mock("react-native", () => ({ Platform: { OS: "ios" } }));
vi.mock("../api/client", () => ({ apiRequest: mocks.apiRequest }));
vi.mock("../session/SessionProvider", () => ({ useSession: () => ({}) }));

import { registerPushDevice } from "./pushRegistration";

describe("registerPushDevice", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mocks.getExpoPushTokenAsync.mockResolvedValue({ data: "ExponentPushToken[x]" });
    mocks.apiRequest.mockResolvedValue({ id: 42 });
  });

  it("does not show the OS prompt when prompt is false and permission is not yet granted", async () => {
    mocks.getPermissionsAsync.mockResolvedValue({ granted: false });

    const id = await registerPushDevice("tok", "en", { prompt: false });

    expect(mocks.requestPermissionsAsync).not.toHaveBeenCalled();
    expect(id).toBeUndefined();
    expect(mocks.apiRequest).not.toHaveBeenCalled();
  });

  it("shows the OS prompt after an order and registers the token when granted", async () => {
    mocks.getPermissionsAsync.mockResolvedValue({ granted: false });
    mocks.requestPermissionsAsync.mockResolvedValue({ granted: true });

    const id = await registerPushDevice("tok", "en", { prompt: true });

    expect(mocks.requestPermissionsAsync).toHaveBeenCalledTimes(1);
    expect(id).toBe(42);
    expect(mocks.apiRequest).toHaveBeenCalledWith("/v1/me/push-tokens", expect.objectContaining({ method: "POST" }));
  });

  it("registers without prompting when permission was already granted", async () => {
    mocks.getPermissionsAsync.mockResolvedValue({ granted: true });

    const id = await registerPushDevice("tok", "en", { prompt: false });

    expect(mocks.requestPermissionsAsync).not.toHaveBeenCalled();
    expect(id).toBe(42);
  });
});
