import type { ReportedPost } from "../../api/community";

export type CommunityTab = "reports" | "hidden" | "operator";

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** Reported posts still visible, and posts hidden (auto or by staff). */
export const splitByStatus = (posts: ReportedPost[]) => ({
  reports: posts.filter((p) => p.status === "VISIBLE"),
  hidden: posts.filter((p) => p.status === "HIDDEN"),
});

/** Member ids are masked by default; only the last four characters show. */
export const maskMemberId = (id: string): string => `M-…${id.slice(-4)}`;

/** Parses comma-separated product ids. Returns null when any entry is not a product id. */
export function parseProductIds(input: string): string[] | null {
  const ids = input
    .split(",")
    .map((s) => s.trim())
    .filter((s) => s.length > 0);
  return ids.every((id) => UUID_RE.test(id)) ? ids : null;
}

/** OOTD seed posts need an approved photo; questions do not. */
export const canPublishSeed = (draft: {
  kind: "OOTD" | "QUESTION";
  body: string;
  productIds: string[] | null;
  photoApproved: boolean;
}): boolean =>
  draft.body.trim().length > 0 && draft.productIds !== null && (draft.kind !== "OOTD" || draft.photoApproved);

/** Report list date as M/D, from the ISO timestamp's calendar date. */
export const shortDate = (iso: string): string => {
  const [, month, day] = iso.slice(0, 10).split("-");
  return `${Number(month)}/${Number(day)}`;
};
