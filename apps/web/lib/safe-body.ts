import type { Block } from "@/content/posts";

// CMS bodies are untrusted JSON. Only known block types survive; text is rendered as React text (escaped), never as HTML.
const isRecord = (value: unknown): value is Record<string, unknown> =>
  typeof value === "object" && value !== null && !Array.isArray(value);

export const httpsUrl = (value: unknown): string | null => {
  if (typeof value !== "string") return null;
  try {
    const url = new URL(value);
    return url.protocol === "https:" ? url.href : null;
  } catch {
    return null;
  }
};

export function toSafeBlock(raw: unknown): Block | null {
  if (!isRecord(raw)) return null;
  if (raw.type === "heading" && typeof raw.text === "string") return { type: "heading", text: raw.text };
  if (raw.type === "paragraph" && typeof raw.text === "string") return { type: "paragraph", text: raw.text };
  if (raw.type === "image" && typeof raw.alt === "string") {
    const src = httpsUrl(raw.src);
    return src ? { type: "image", src, alt: raw.alt } : null;
  }
  return null;
}

export function toSafeBlocks(body: unknown): Block[] {
  if (!isRecord(body) || !Array.isArray(body.blocks)) return [];
  return body.blocks.map(toSafeBlock).filter((block): block is Block => block !== null);
}
