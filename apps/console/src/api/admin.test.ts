import { createAdminApi } from "./admin";
import type { ApiClient } from "./client";

describe("admin.setRole", () => {
  it("sends one atomic PUT instead of grant-then-revoke", async () => {
    const send = vi.fn(async () => undefined);
    const api = createAdminApi({ send, get: vi.fn() } as unknown as ApiClient);
    await api.setRole("42", "SELLER");
    expect(send).toHaveBeenCalledTimes(1);
    expect(send).toHaveBeenCalledWith("PUT", "/v1/admin/users/42/role", { role: "SELLER", staffPreset: null });
  });

  it("sends the staff preset only with role STAFF", async () => {
    const send = vi.fn(async () => undefined);
    const api = createAdminApi({ send, get: vi.fn() } as unknown as ApiClient);
    await api.setRole("42", "STAFF", undefined, "CS");
    expect(send).toHaveBeenCalledWith("PUT", "/v1/admin/users/42/role", { role: "STAFF", staffPreset: "CS" });
  });

  it("forwards the reason for a permission change", async () => {
    const send = vi.fn(async () => undefined);
    const api = createAdminApi({ send, get: vi.fn() } as unknown as ApiClient);
    await api.setRole("42", "ADMIN", "Quarterly review");
    expect(send).toHaveBeenCalledWith("PUT", "/v1/admin/users/42/role", { role: "ADMIN", staffPreset: null, reason: "Quarterly review" });
  });
});

describe("admin.takedownProduct", () => {
  it("posts the coded reason and memo to the product takedown endpoint", async () => {
    const send = vi.fn(async () => undefined);
    const api = createAdminApi({ send, get: vi.fn() } as unknown as ApiClient);
    await api.takedownProduct("p-1", { reason: "OTHER", memo: "counterfeit tag" });
    expect(send).toHaveBeenCalledWith("POST", "/v1/admin/products/p-1/takedown", { reason: "OTHER", memo: "counterfeit tag" });
  });
});
