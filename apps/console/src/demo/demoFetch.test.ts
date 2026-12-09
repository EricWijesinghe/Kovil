import { createDemoFetch } from "./demoFetch";
import { demoRole } from "./session";

describe("demo transport", () => {
  beforeEach(() => sessionStorage.clear());

  it("answers 401 without a demo role so the login screen renders", async () => {
    sessionStorage.setItem("kovil-demo-signed-out", "1");
    const res = await createDemoFetch()("https://api.example.test/v1/admin/me");
    expect(res.status).toBe(401);
  });

  it("serves the signed-in staff user for the chosen role", async () => {
    sessionStorage.setItem("kovil-demo-role", "ADMIN");
    const res = await createDemoFetch()("https://api.example.test/v1/admin/me");
    await expect(res.json()).resolves.toMatchObject({ roles: ["ADMIN"] });
  });

  it("ignores roles that are not console roles", () => {
    sessionStorage.setItem("kovil-demo-role", "CUSTOMER");
    sessionStorage.setItem("kovil-demo-signed-out", "1");
    expect(demoRole()).toBeNull();
  });

  it("returns an empty page for unmodelled GET routes", async () => {
    sessionStorage.setItem("kovil-demo-role", "STAFF");
    const res = await createDemoFetch()("https://api.example.test/v1/admin/unknown");
    await expect(res.json()).resolves.toEqual({ items: [], nextCursor: null });
  });

  it.each([
    "/v1/admin/deals",
    "/v1/admin/support/tickets",
    "/v1/admin/coupons",
    "/v1/admin/seller-coupons",
    "/v1/admin/orders/anomalies",
    "/v1/admin/payments/exceptions",
    "/v1/admin/payments/virtual-accounts",
    "/v1/admin/refunds",
    "/v1/admin/settlement/weekly/sellers",
  ])("returns an array for list screen %s", async (path) => {
    sessionStorage.setItem("kovil-demo-role", "ADMIN");
    const res = await createDemoFetch()(`https://api.example.test${path}`);
    await expect(res.json()).resolves.toEqual(expect.any(Array));
  });
});
