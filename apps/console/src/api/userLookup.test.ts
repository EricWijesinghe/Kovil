import { createUserLookupApi } from "./userLookup";
import type { ApiClient } from "./client";

describe("userLookup api", () => {
  it("searches members with the query string", async () => {
    const get = vi.fn(async () => []);
    const api = createUserLookupApi({ get, send: vi.fn() } as unknown as ApiClient);
    await api.search("mia");
    expect(get).toHaveBeenCalledWith("/v1/admin/users/search", { q: "mia" });
  });

  it("sends the chosen purpose with the reason on reveal", async () => {
    const send = vi.fn(async () => ({ email: null, phone: null }));
    const api = createUserLookupApi({ get: vi.fn(), send } as unknown as ApiClient);
    await api.reveal("42", "PAYMENT_REFUND", "chargeback query", { "X-Step-Up-Token": "t" });
    expect(send).toHaveBeenCalledWith(
      "POST",
      "/v1/admin/users/42/pii-reveal",
      { purpose: "PAYMENT_REFUND", reason: "chargeback query" },
      { "X-Step-Up-Token": "t" },
    );
  });
});
