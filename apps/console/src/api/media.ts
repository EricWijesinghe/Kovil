import type { ApiClient } from "./client";

export const MEDIA_STATUSES = ["PENDING", "APPROVED", "REJECTED"] as const;
export type MediaStatus = (typeof MEDIA_STATUSES)[number];

/** ORIGINAL is never served to console; moderators see EXIF-stripped variants only. */
export interface MediaVariant {
  name: "THUMB" | "MEDIUM" | "LARGE";
  url: string;
  width: number;
  height: number;
  exifStripped: boolean;
}

export interface MediaItem {
  id: string;
  listingId: string;
  status: MediaStatus;
  uploadedAt: string;
  decidedAt: string | null;
  variants: MediaVariant[];
}

export type MediaDecision = "APPROVE" | "REJECT";

/** Image moderation queue. The server enforces media:moderate:* and strips EXIF before serving variants. */
export const createMediaApi = (client: ApiClient) => ({
  queue: (status?: MediaStatus) => client.get<MediaItem[]>("/v1/admin/media", { status }),
  item: (id: string) => client.get<MediaItem>(`/v1/admin/media/${id}`),
  decide: (id: string, decision: MediaDecision, reason: string) =>
    client.send<MediaItem>("POST", `/v1/admin/media/${id}/decision`, { decision, reason }),
});

export type MediaApi = ReturnType<typeof createMediaApi>;
