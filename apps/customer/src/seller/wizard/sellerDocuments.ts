import { apiRequest } from "../../api/client";

export type SellerDocType = "BUSINESS_REG" | "SALES_REG" | "BANK_COPY";

/** A file the user picked on device. The picker supplies uri, name, mimeType and size. */
export interface PickedDocument {
  uri: string;
  name: string;
  mimeType: string;
  size: number;
}

/** Mirrors openapi.yaml MediaUploadTicket (media module, purpose SELLER_DOC). */
interface UploadTicket {
  id: string;
  uploadUrl: string;
  method: string;
  headers: Record<string, string>;
}

const READY_POLLS = 10;
const POLL_MS = 1000;

const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

/**
 * Ticket, PUT bytes, complete, wait for READY, then point the document type at the media id.
 * The media worker re-encodes asynchronously, so attach only after READY (attach rejects otherwise).
 */
export async function uploadSellerDocument(
  token: string | undefined,
  docType: SellerDocType,
  file: PickedDocument,
  sleep: (ms: number) => Promise<void> = delay,
): Promise<void> {
  const ticket = await apiRequest<UploadTicket>("/v1/media/uploads", {
    method: "POST",
    token,
    body: { purpose: "SELLER_DOC", contentType: file.mimeType, contentLength: file.size },
  });
  const bytes = await (await fetch(file.uri)).blob();
  const put = await fetch(ticket.uploadUrl, { method: ticket.method, headers: ticket.headers, body: bytes });
  if (!put.ok) throw new Error(`document PUT ${put.status}`);
  await apiRequest(`/v1/media/uploads/${encodeURIComponent(ticket.id)}/complete`, { method: "POST", token });
  await waitForReady(token, ticket.id, sleep);
  await apiRequest("/v1/seller-applications/me/documents", { method: "POST", token, body: { docType, mediaId: ticket.id } });
}

/** Polls the owner-scoped media status. REJECTED by moderation is terminal. */
export async function waitForReady(
  token: string | undefined,
  mediaId: string,
  sleep: (ms: number) => Promise<void> = delay,
): Promise<void> {
  for (let i = 0; i < READY_POLLS; i++) {
    const asset = await apiRequest<{ status: string }>(`/v1/media/${encodeURIComponent(mediaId)}`, { token });
    if (asset.status === "READY") return;
    if (asset.status === "REJECTED") throw new Error("document rejected");
    await sleep(POLL_MS);
  }
  throw new Error("document not ready");
}
