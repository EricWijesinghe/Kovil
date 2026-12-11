import { createOpsApi } from "./ops";
import type { ApiClient } from "./client";

// ops.ts reads the API base from instance at import; tests have no VITE_API_BASE_URL.
vi.mock("./instance", () => ({ env: { apiBase: "http://localhost" } }));

describe("ops.rejectDocument", () => {
  it("posts the reason to the per-document reject endpoint", async () => {
    const send = vi.fn(async () => undefined);
    const api = createOpsApi({ send, get: vi.fn() } as unknown as ApiClient);

    await api.rejectDocument("app-9", "BUSINESS_REG", "Blurry scan");

    expect(send).toHaveBeenCalledWith(
      "POST",
      "/v1/admin/seller-applications/app-9/documents/BUSINESS_REG/reject",
      { reason: "Blurry scan" },
    );
  });
});
