import type { ApiClient } from "../../../api/client";
import { createSettingsApi } from "../../api/settingsApi";

const fakeApi = () => {
  const calls: { method: string; path: string; body?: unknown; headers?: Record<string, string> | undefined }[] = [];
  const api: ApiClient = {
    get: async <T>(path: string) => {
      calls.push({ method: "GET", path });
      return [] as unknown as T;
    },
    send: async <T>(method: "POST" | "PATCH" | "PUT" | "DELETE", path: string, body?: unknown, headers?: Record<string, string> | undefined) => {
      calls.push({ method, path, body, headers });
      return {} as T;
    },
  };
  return { api, calls };
};

describe("settings api client", () => {
  it("rolls back to a version through the spec path", async () => {
    const { api, calls } = fakeApi();
    await createSettingsApi(api).rollback("checkout.deposit_percent", 3);
    expect(calls[0]).toMatchObject({ method: "POST", path: "/v1/admin/settings/checkout.deposit_percent/rollback?to=3" });
  });

  it("sends the step-up token header only when one is provided", async () => {
    const { api, calls } = fakeApi();
    const client = createSettingsApi(api);
    await client.save("store", { "store.name": "A" });
    await client.save("store", { "store.name": "A" }, { stepUpToken: "tok" });
    expect(calls[0]?.headers).toBeUndefined();
    expect(calls[1]?.headers).toEqual({ "X-Step-Up-Token": "tok" });
  });

  it("saves a group through the groups path with dryRun false", async () => {
    const { api, calls } = fakeApi();
    await createSettingsApi(api).save("store", { "store.name": "A" });
    expect(calls[0]).toMatchObject({
      method: "PUT",
      path: "/v1/admin/settings/groups/store",
      body: { changes: { "store.name": "A" }, dryRun: false },
    });
  });

  it("encodes keys in history and schedule-cancel paths", async () => {
    const { api, calls } = fakeApi();
    const client = createSettingsApi(api);
    await client.history("fraud.rule.a b");
    await client.cancelSchedule("s1");
    expect(calls[0]?.path).toBe("/v1/admin/settings/fraud.rule.a%20b/history");
    expect(calls[1]).toMatchObject({ method: "DELETE", path: "/v1/admin/settings/schedule/s1" });
  });
});
