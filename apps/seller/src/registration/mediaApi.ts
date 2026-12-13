import { sellerRequest } from "../api";
import type { SellerSession } from "../session";
import { pollMediaUrl, type MediaView } from "./mediaRules";

export interface UploadTicket {
  readonly id: string;
  readonly uploadUrl: string;
  readonly method: string;
  readonly headers: Readonly<Record<string, string>>;
  readonly expiresAt: string;
}

const POLL_INTERVAL_MS = 1500;
const POLL_ATTEMPTS = 40;

export function createMediaUpload(session: SellerSession, file: File): Promise<UploadTicket> {
  return sellerRequest<UploadTicket>(session, "/v1/media/uploads", {
    method: "POST",
    body: { purpose: "PRODUCT", contentType: file.type, contentLength: file.size },
  });
}

/** Sends the bytes straight to the presigned URL with exactly the headers the ticket names. */
export async function putToPresigned(ticket: UploadTicket, file: File): Promise<void> {
  const res = await fetch(ticket.uploadUrl, { method: ticket.method, headers: ticket.headers, body: file });
  if (!res.ok) throw new Error(`upload-failed-${res.status}`);
}

export function completeMediaUpload(session: SellerSession, id: string): Promise<void> {
  return sellerRequest<void>(session, `/v1/media/uploads/${encodeURIComponent(id)}/complete`, { method: "POST" });
}

export function getMedia(session: SellerSession, id: string): Promise<MediaView> {
  return sellerRequest<MediaView>(session, `/v1/media/${encodeURIComponent(id)}`);
}

const delay = (ms: number): Promise<void> => new Promise((resolve) => setTimeout(resolve, ms));

/** Full image path: reserve, PUT the bytes, complete, then poll until the worker has produced a public URL. */
export async function uploadProductImage(session: SellerSession, file: File): Promise<string> {
  const ticket = await createMediaUpload(session, file);
  await putToPresigned(ticket, file);
  await completeMediaUpload(session, ticket.id);
  return pollMediaUrl(() => getMedia(session, ticket.id), delay, POLL_ATTEMPTS, POLL_INTERVAL_MS);
}
