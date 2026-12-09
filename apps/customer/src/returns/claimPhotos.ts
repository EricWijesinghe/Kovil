import { apiRequest } from "../api/client";
import { waitForReady } from "../seller/wizard/sellerDocuments";

export const PHOTO_MIME_TYPES: readonly string[] = ["image/jpeg", "image/png", "image/webp"];
/** Mirrors the media module's image limit (MediaDtos / MediaPolicy MAX_IMAGE_BYTES). */
export const MAX_PHOTO_BYTES = 10 * 1024 * 1024;

export type PhotoProblem = "type" | "size" | "failed";
export type PhotoResult = { ok: true; id: string } | { ok: false; problem: PhotoProblem };

interface UploadTicket {
  id: string;
  uploadUrl: string;
  method: string;
  headers: Record<string, string>;
}

/** Client-side check before any bytes leave the device. Null when the photo is acceptable. */
export function photoProblem(contentType: string, size: number): PhotoProblem | null {
  if (!PHOTO_MIME_TYPES.includes(contentType)) return "type";
  if (size > MAX_PHOTO_BYTES) return "size";
  return null;
}

/**
 * Ticket, PUT bytes, complete, wait for READY, and hand back the media id the return request carries.
 * The buyer never names a storage key; the API checks the id belongs to them (MediaApi.requireReadyOwned).
 */
export async function uploadReturnPhoto(
  token: string | undefined,
  uri: string,
  declaredType: string | null,
): Promise<PhotoResult> {
  const blob = await (await fetch(uri)).blob();
  const contentType = declaredType ?? blob.type;
  const problem = photoProblem(contentType, blob.size);
  if (problem) return { ok: false, problem };
  try {
    const ticket = await apiRequest<UploadTicket>("/v1/media/uploads", {
      method: "POST",
      token,
      body: { purpose: "RETURN", contentType, contentLength: blob.size },
    });
    const put = await fetch(ticket.uploadUrl, { method: ticket.method, headers: ticket.headers, body: blob });
    if (!put.ok) return { ok: false, problem: "failed" };
    await apiRequest(`/v1/media/uploads/${encodeURIComponent(ticket.id)}/complete`, { method: "POST", token });
    await waitForReady(token, ticket.id);
    return { ok: true, id: ticket.id };
  } catch {
    return { ok: false, problem: "failed" };
  }
}
