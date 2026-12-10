import { createCommunityApi } from "./community";
import type { ApiClient } from "./client";

const fakeClient = () => {
  const get = vi.fn().mockResolvedValue([]);
  const send = vi.fn().mockResolvedValue(undefined);
  return { client: { get, send } as unknown as ApiClient, get, send };
};

const POST = "11111111-2222-4333-8444-555555555555";

describe("createCommunityApi", () => {
  it("lists reports with a limit query", async () => {
    const { client, get } = fakeClient();

    await createCommunityApi(client).reports(50);

    expect(get).toHaveBeenCalledWith("/v1/admin/community/reports", { limit: "50" });
  });

  it("hides, restores, keeps and deletes a post by public id", async () => {
    const { client, send } = fakeClient();
    const api = createCommunityApi(client);

    await api.hide(POST);
    await api.restore(POST);
    await api.keep(POST);
    await api.remove(POST, "Spam");

    expect(send).toHaveBeenNthCalledWith(1, "POST", `/v1/admin/community/posts/${POST}/hide`);
    expect(send).toHaveBeenNthCalledWith(2, "POST", `/v1/admin/community/posts/${POST}/restore`);
    expect(send).toHaveBeenNthCalledWith(3, "POST", `/v1/admin/community/posts/${POST}/keep`);
    expect(send).toHaveBeenNthCalledWith(4, "POST", `/v1/admin/community/posts/${POST}/delete`, {
      reason: "Spam",
    });
  });

  it("creates, pins and unpins operator posts", async () => {
    const { client, send } = fakeClient();
    const api = createCommunityApi(client);
    const draft = { kind: "QUESTION" as const, body: "Size guide", productIds: [POST], photoMediaId: null, pinned: true };

    await api.createOperatorPost(draft);
    await api.pinOperatorPost(POST);
    await api.unpinOperatorPost(POST);

    expect(send).toHaveBeenNthCalledWith(1, "POST", "/v1/admin/community/operator-posts", draft);
    expect(send).toHaveBeenNthCalledWith(2, "POST", `/v1/admin/community/operator-posts/${POST}/pin`);
    expect(send).toHaveBeenNthCalledWith(3, "POST", `/v1/admin/community/operator-posts/${POST}/unpin`);
  });

  it("restricts and lifts a member's posting with the reason", async () => {
    const { client, send } = fakeClient();
    const api = createCommunityApi(client);

    await api.restrict(POST, "POSTING_RESTRICTED", "Spam links");
    await api.lift(POST);

    expect(send).toHaveBeenNthCalledWith(1, "POST", `/v1/admin/community/members/${POST}/restrictions`, {
      kind: "POSTING_RESTRICTED",
      reason: "Spam links",
    });
    expect(send).toHaveBeenNthCalledWith(2, "POST", `/v1/admin/community/members/${POST}/restrictions/lift`);
  });
});
