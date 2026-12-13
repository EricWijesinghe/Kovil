import { SellerApiError, sellerRequest } from "../api";
import type { SellerSession } from "../session";
import { DocumentFailure, type DocContentType, type DocType, type MediaPhase } from "./documentRules";

/** Upload ticket from POST /v1/media/uploads (backend UploadTicket). The spec leaves the 201 body unschemed. */
export interface UploadTicket {
  readonly id: string;
  readonly uploadUrl: string;
  readonly method: string;
  readonly headers: Readonly<Record<string, string>>;
  readonly expiresAt: string;
}

export const createSellerDocUpload = (session: SellerSession, contentType: DocContentType, contentLength: number): Promise<UploadTicket> =>
  sellerRequest<UploadTicket>(session, "/v1/media/uploads", {
    method: "POST",
    body: { purpose: "SELLER_DOC", contentType, contentLength },
  });

export const completeMediaUpload = (session: SellerSession, mediaId: string): Promise<void> =>
  sellerRequest<void>(session, `/v1/media/uploads/${encodeURIComponent(mediaId)}/complete`, { method: "POST" });

export async function getMediaPhase(session: SellerSession, mediaId: string): Promise<MediaPhase> {
  const view = await sellerRequest<{ readonly status: MediaPhase }>(session, `/v1/media/${encodeURIComponent(mediaId)}`);
  return view.status;
}

export const attachSellerDocument = (session: SellerSession, docType: DocType, mediaId: string): Promise<void> =>
  sellerRequest<void>(session, "/v1/seller-applications/me/documents", { method: "POST", body: { docType, mediaId } });

/** A stalled PUT must release the slot; a 20 MiB upload gets five minutes on a slow link. */
const UPLOAD_TIMEOUT_MS = 5 * 60 * 1000;

/** PUT the bytes to the presigned URL with the ticket's headers. No seller token: the URL is the credential. */
export function putToPresignedUrl(ticket: UploadTicket, file: Blob, onProgress: (fraction: number) => void): Promise<void> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open(ticket.method, ticket.uploadUrl);
    for (const [name, value] of Object.entries(ticket.headers)) xhr.setRequestHeader(name, value);
    xhr.upload.onprogress = (event) => {
      if (event.lengthComputable && event.total > 0) onProgress(event.loaded / event.total);
    };
    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) resolve();
      else reject(new SellerApiError(xhr.status, "UPLOAD_FAILED"));
    };
    xhr.onerror = () => reject(new DocumentFailure("network"));
    xhr.onabort = () => reject(new DocumentFailure("network"));
    xhr.timeout = UPLOAD_TIMEOUT_MS;
    xhr.ontimeout = () => reject(new DocumentFailure("timeout"));
    xhr.send(file);
  });
}
