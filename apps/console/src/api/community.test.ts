import { describe, expect, it, vi } from "vitest";
import type { ApiClient } from "./client";
import { createCommunityApi } from "./community";

const fakeClient = () => {
  const get = vi.fn(async () => ({ items: [], nextCursor: null }));
  const send = vi.fn(async () => undefined);
  return { client: { get, send } as unknown as ApiClient, get, send };
};

describe("community admin API", () => {
  it("reads the report queue with the cursor", async () => {
    const { client, get } = fakeClient();
    await createCommunityApi(client).reports("c1");
    expect(get).toHaveBeenCalledWith("/v1/admin/community/reports", { cursor: "c1" });
  });

  it("posts the moderation action to the post", async () => {
    const { client, send } = fakeClient();
    await createCommunityApi(client).moderate("post-1", "DELETE");
    expect(send).toHaveBeenCalledWith("POST", "/v1/admin/community/posts/post-1/moderation", { action: "DELETE" });
  });
});
