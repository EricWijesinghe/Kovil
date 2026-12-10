import type { ApiClient } from "../../api/client";

/** Moderation state of one COMMUNITY upload, as the owner sees it. */
export interface SeedPhoto {
  id: string;
  status: string;
  moderationStatus: string;
}

interface UploadTicket {
  id: string;
  uploadUrl: string;
  method: string;
  headers: Record<string, string>;
}

const POLL_LIMIT = 10;
const POLL_MS = 1000;

const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

/** Owner-scoped status read. Publishing needs moderationStatus APPROVED. */
export const readSeedPhoto = (api: ApiClient, id: string): Promise<SeedPhoto> =>
  api.get<SeedPhoto>(`/v1/media/${encodeURIComponent(id)}`);

/** Ticket, PUT the bytes, complete, then wait for the media worker (READY or REJECTED). */
export async function uploadSeedPhoto(
  api: ApiClient,
  file: File,
  fetchFn: typeof fetch = fetch,
  sleep: (ms: number) => Promise<void> = delay,
): Promise<SeedPhoto> {
  const ticket = await api.send<UploadTicket>("POST", "/v1/media/uploads", {
    purpose: "COMMUNITY",
    contentType: file.type,
    contentLength: file.size,
  });
  const put = await fetchFn(ticket.uploadUrl, { method: ticket.method, headers: ticket.headers, body: file });
  if (!put.ok) throw new Error(`media PUT ${put.status}`);
  await api.send("POST", `/v1/media/uploads/${encodeURIComponent(ticket.id)}/complete`);
  for (let i = 0; i < POLL_LIMIT; i++) {
    const photo = await readSeedPhoto(api, ticket.id);
    if (photo.status === "READY" || photo.status === "REJECTED") return photo;
    await sleep(POLL_MS);
  }
  throw new Error("media not ready");
}
