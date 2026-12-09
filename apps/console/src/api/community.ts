import type { ApiClient } from "./client";
import type { Page } from "./types";

/** Product tagged on an operator post. */
export interface OperatorPostProduct {
  productId: string;
  title: string;
  priceKrw: number;
}

/** Operator (Kovil account) post as the console lists it. */
export interface OperatorPost {
  id: string;
  kind: string;
  body: string;
  products: OperatorPostProduct[];
  pinned: boolean;
  createdAt: string;
}

export interface SeedPostDraft {
  kind: "OOTD";
  body: string;
  lang: string;
  productIds: string[];
  pinned: boolean;
}

/** Operator seed posts. Writes need ADMIN or DEVELOPER on the server. */
export const createCommunityOpsApi = (client: ApiClient) => ({
  list: (cursor?: string) => client.get<Page<OperatorPost>>("/v1/admin/community/seed-posts", { cursor }),
  create: (draft: SeedPostDraft) => client.send<{ id: string }>("POST", "/v1/admin/community/seed-posts", draft),
  setPinned: (id: string, pinned: boolean) =>
    client.send<void>("PATCH", `/v1/admin/community/seed-posts/${id}/pin`, { pinned }),
});

export type CommunityOpsApi = ReturnType<typeof createCommunityOpsApi>;
