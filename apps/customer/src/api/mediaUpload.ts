import { apiRequest } from "./client";

/** A file the user picked on device. The picker supplies uri, name, mimeType and size. */
export interface PickedFile {
  uri: string;
  name: string;
  mimeType: string;
  size: number;
}

/** Upload purposes this client uses; the API enforces ownership and READY state per purpose. */
export type MediaPurpose = "CHAT" | "RETURN" | "SELLER_DOC" | "COMMUNITY" | "REVIEW";

/** Mirrors openapi.yaml MediaUploadTicket. */
interface UploadTicket {
  id: string;
  uploadUrl: string;
  method: string;
  headers: Record<string, string>;
}

const READY_POLLS = 10;
const POLL_MS = 1000;

const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

/** Polls the owner-scoped media status. REJECTED by moderation is terminal. */
export async function waitForReady(
  token: string | undefined,
  mediaId: string,
  sleep: (ms: number) => Promise<void> = delay,
): Promise<void> {
  for (let i = 0; i < READY_POLLS; i++) {
    const asset = await apiRequest<{ status: string }>(`/v1/media/${encodeURIComponent(mediaId)}`, { token });
    if (asset.status === "READY") return;
    if (asset.status === "REJECTED") throw new Error("media rejected");
    await sleep(POLL_MS);
  }
  throw new Error("media not ready");
}

/**
 * Ticket, PUT bytes, complete, wait for READY. Returns the media id; callers attach it only after
 * READY because the media worker re-encodes asynchronously.
 */
export async function uploadMediaAsset(
  token: string | undefined,
  purpose: MediaPurpose,
  file: PickedFile,
  sleep: (ms: number) => Promise<void> = delay,
): Promise<string> {
  const ticket = await apiRequest<UploadTicket>("/v1/media/uploads", {
    method: "POST",
    token,
    body: { purpose, contentType: file.mimeType, contentLength: file.size },
  });
  const bytes = await (await fetch(file.uri)).blob();
  const put = await fetch(ticket.uploadUrl, { method: ticket.method, headers: ticket.headers, body: bytes });
  if (!put.ok) throw new Error(`media PUT ${put.status}`);
  await apiRequest(`/v1/media/uploads/${encodeURIComponent(ticket.id)}/complete`, { method: "POST", token });
  await waitForReady(token, ticket.id, sleep);
  return ticket.id;
}
