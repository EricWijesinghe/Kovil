import { createOpsApi } from "./ops";
import type { ApiClient } from "./client";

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
