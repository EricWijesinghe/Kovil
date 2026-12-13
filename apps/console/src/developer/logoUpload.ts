import type { ApiClient } from "../api/client";

// Logo override upload: reserve a BRAND media id, PUT the bytes to the presigned URL, complete,
// then wait for the worker to make it READY. The server checks role (ADMIN/DEVELOPER), type and size.

interface UploadTicket {
  id: string;
  uploadUrl: string;
  method: string;
  headers: Record<string, string>;
  expiresAt: string;
}

interface MediaAssetView {
  id: string;
  status: "PENDING_UPLOAD" | "UPLOADED" | "PROCESSING" | "READY" | "REJECTED" | "FAILED";
  urls: Record<string, string>;
}

export interface LogoUploadDeps {
  readonly api: ApiClient;
  readonly put?: typeof fetch;
  readonly sleep?: (ms: number) => Promise<void>;
  readonly pollMs?: number;
  readonly maxPolls?: number;
}

export class LogoUploadError extends Error {
  constructor(readonly reason: "upload" | "rejected" | "timeout") {
    super(`logo upload ${reason}`);
  }
}

const wait = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

/** Returns the READY media id and its large URL for the preview. */
export async function uploadLogo(file: Blob & { type: string; size: number }, deps: LogoUploadDeps): Promise<{ id: string; url: string | null }> {
  const put = deps.put ?? fetch;
  const sleep = deps.sleep ?? wait;
  const ticket = await deps.api.send<UploadTicket>("POST", "/v1/media/uploads", { purpose: "BRAND", contentType: file.type, contentLength: file.size });
  const res = await put(ticket.uploadUrl, { method: ticket.method || "PUT", headers: ticket.headers, body: file });
  if (!res.ok) throw new LogoUploadError("upload");
  await deps.api.send<unknown>("POST", `/v1/media/uploads/${encodeURIComponent(ticket.id)}/complete`);
  const maxPolls = deps.maxPolls ?? 20;
  for (let i = 0; i < maxPolls; i++) {
    const view = await deps.api.get<MediaAssetView>(`/v1/media/${encodeURIComponent(ticket.id)}`);
    if (view.status === "READY") return { id: view.id, url: view.urls.large ?? null };
    if (view.status === "REJECTED" || view.status === "FAILED") throw new LogoUploadError("rejected");
    await sleep(deps.pollMs ?? 1000);
  }
  throw new LogoUploadError("timeout");
}
