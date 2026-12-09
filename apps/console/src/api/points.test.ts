import { createPointsApi } from "./points";
import type { ApiClient } from "./client";

const fakeClient = () => {
  const get = vi.fn().mockResolvedValue({});
  const send = vi.fn().mockResolvedValue({});
  return { client: { get, send } as unknown as ApiClient, get, send };
};

const MEMBER = "11111111-2222-4333-8444-555555555555";

describe("createPointsApi", () => {
  it("reads policy and totals from the admin points routes", async () => {
    const { client, get } = fakeClient();
    const api = createPointsApi(client);

    await api.policy();
    await api.totals();

    expect(get).toHaveBeenNthCalledWith(1, "/v1/admin/points/policy");
    expect(get).toHaveBeenNthCalledWith(2, "/v1/admin/points/totals");
  });

  it("saves the policy with PUT and the full body", async () => {
    const { client, send } = fakeClient();
    const policy = { minUsePoints: 1000, reviewTextPoints: 100, reviewPhotoPoints: 500, reviewMinChars: 20, ootdPoints: 1000, commentPoints: 10, commentDailyMax: 10, reclaimWindowDays: 30, expiryMonths: 12 };

    await createPointsApi(client).savePolicy(policy);

    expect(send).toHaveBeenCalledWith("PUT", "/v1/admin/points/policy", policy);
  });

  it("posts grants and reclaims with the reason, encoding the member id", async () => {
    const { client, send, get } = fakeClient();
    const api = createPointsApi(client);

    await api.member(MEMBER);
    await api.grant(MEMBER, 300, "Survey reward");
    await api.reclaim(MEMBER, 150, "Duplicate review");

    expect(get).toHaveBeenCalledWith(`/v1/admin/points/members/${MEMBER}`);
    expect(send).toHaveBeenNthCalledWith(1, "POST", `/v1/admin/points/members/${MEMBER}/grants`, { points: 300, reason: "Survey reward" });
    expect(send).toHaveBeenNthCalledWith(2, "POST", `/v1/admin/points/members/${MEMBER}/reclaims`, { points: 150, reason: "Duplicate review" });
  });
});
