import { beforeEach, describe, expect, it, vi } from "vitest";

const notifications = vi.hoisted(() => ({
  getPermissionsAsync: vi.fn(),
  requestPermissionsAsync: vi.fn(),
  getExpoPushTokenAsync: vi.fn(),
}));
const api = vi.hoisted(() => ({ apiRequest: vi.fn() }));
vi.hoisted(() => {
  process.env.EXPO_PUBLIC_EAS_PROJECT_ID = "test-project";
});

vi.mock("expo-notifications", () => notifications);
vi.mock("react-native", () => ({ Platform: { OS: "ios" } }));
vi.mock("../api/client", () => api);
vi.mock("../session/SessionProvider", () => ({ useSession: () => ({}) }));

import { registerPushDevice } from "./pushRegistration";

describe("registerPushDevice permission gating", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    notifications.getPermissionsAsync.mockResolvedValue({ granted: false, status: "undetermined" });
    notifications.requestPermissionsAsync.mockResolvedValue({ granted: true, status: "granted" });
    notifications.getExpoPushTokenAsync.mockResolvedValue({ data: "ExponentPushToken[x]" });
    api.apiRequest.mockResolvedValue({ id: 9 });
  });

  it("does not show the system dialog on sign-in (prompt=false)", async () => {
    const id = await registerPushDevice("access", "en", false);

    expect(notifications.requestPermissionsAsync).not.toHaveBeenCalled();
    expect(api.apiRequest).not.toHaveBeenCalled();
    expect(id).toBeUndefined();
  });

  it("asks and registers after the in-app reason (prompt=true)", async () => {
    const id = await registerPushDevice("access", "en", true);

    expect(notifications.requestPermissionsAsync).toHaveBeenCalledTimes(1);
    expect(api.apiRequest).toHaveBeenCalledWith(
      "/v1/me/push-tokens",
      expect.objectContaining({ method: "POST", token: "access" }),
    );
    expect(id).toBe(9);
  });

  it("registers without a prompt when permission is already granted", async () => {
    notifications.getPermissionsAsync.mockResolvedValue({ granted: true, status: "granted" });

    await registerPushDevice("access", "en", false);

    expect(notifications.requestPermissionsAsync).not.toHaveBeenCalled();
    expect(api.apiRequest).toHaveBeenCalledTimes(1);
  });
});
