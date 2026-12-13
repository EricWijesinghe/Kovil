export const MAX_PRODUCT_IMAGES = 20;
export const IMAGE_MAX_BYTES = 20 * 1024 * 1024;
export const IMAGE_TYPES: readonly string[] = ["image/jpeg", "image/png", "image/webp"];

export type ImageProblem = "type" | "size";

/** Mirrors POST /v1/media/uploads limits: jpeg, png or webp, up to 20 MiB. */
export function imageProblem(file: { readonly type: string; readonly size: number }): ImageProblem | null {
  if (!IMAGE_TYPES.includes(file.type)) return "type";
  if (file.size < 1 || file.size > IMAGE_MAX_BYTES) return "size";
  return null;
}

export interface MediaView {
  readonly status: string;
  readonly moderationStatus: string;
  readonly urls: Readonly<Record<string, string>>;
}

export type MediaStep = { readonly kind: "ready"; readonly url: string } | { readonly kind: "wait" } | { readonly kind: "failed" };

/** Decides from the server status alone whether a processed image is usable yet. */
export function mediaStep(view: MediaView): MediaStep {
  if (view.moderationStatus === "REJECTED" || view.status === "REJECTED" || view.status === "FAILED") return { kind: "failed" };
  if (view.status !== "READY") return { kind: "wait" };
  const url = view.urls.large ?? view.urls.medium ?? view.urls.thumbnail;
  return url === undefined ? { kind: "failed" } : { kind: "ready", url };
}

/** Polls until the image is ready, rejected or the attempts run out. `fetchView` and `sleep` are injected for tests. */
export async function pollMediaUrl(
  fetchView: () => Promise<MediaView>,
  sleep: (ms: number) => Promise<void>,
  maxPolls: number,
  intervalMs: number,
): Promise<string> {
  for (let attempt = 0; attempt < maxPolls; attempt += 1) {
    const step = mediaStep(await fetchView());
    if (step.kind === "ready") return step.url;
    if (step.kind === "failed") throw new Error("media-failed");
    await sleep(intervalMs);
  }
  throw new Error("media-timeout");
}
