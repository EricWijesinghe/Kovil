import type { ApiClient } from "./client";

export type SeedPostKind = "OOTD" | "QUESTION";

/** Operator post as the community feed returns it. Seed posts are shown as "Kovil" with PICK. */
export interface SeedPost {
  id: string;
  kind: SeedPostKind;
  authorName: string;
  body: string;
  pinned: boolean;
  seed: boolean;
  createdAt: string;
}

export interface SeedPostDraft {
  kind: SeedPostKind;
  body: string;
  productIds: string[];
  pinned: boolean;
}

export const createSeedPostApi = (client: ApiClient) => ({
  list: () => client.get<SeedPost[]>("/v1/admin/community/seed-posts"),
  create: (draft: SeedPostDraft) => client.send<{ id: string }>("POST", "/v1/admin/community/seed-posts", draft),
  setPinned: (id: string, pinned: boolean) =>
    client.send<void>("PUT", `/v1/admin/community/seed-posts/${id}/pin`, { pinned }),
});

export type SeedPostApi = ReturnType<typeof createSeedPostApi>;
