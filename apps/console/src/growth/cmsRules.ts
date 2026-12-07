import type { BodyBlock, ContentKind, PageItem, PageRequest } from "../api/cms";

/** Pure CMS rules. Keys are keyed by locale; ko and en are required, other locales are optional (ADR-029). */
export const REQUIRED_LOCALES = ["en", "ko"] as const;
export const OPTIONAL_LOCALES = ["ja", "zh-Hans", "vi", "th", "id", "ru"] as const;

const SLUG = /^[a-z0-9]+(-[a-z0-9]+)*$/;
const MAX_SLUG = 96;
const MAX_TITLE = 200;
const MAX_SEO_TITLE = 70;
const MAX_SEO_DESC = 160;
const MAX_BLOCKS = 100;

export interface PageInput {
  slug: string;
  titles: Record<string, string>;
  bodies: Record<string, string>;
  seoTitle: string;
  seoDescription: string;
  publishAtLocal: string;
}

/** Returns i18n error keys (gr.err.*); empty means the page passes the pre-check. */
export function pageErrors(input: PageInput): string[] {
  const errors: string[] = [];
  if (!SLUG.test(input.slug) || input.slug.length > MAX_SLUG) errors.push("gr.err.slug");
  for (const loc of REQUIRED_LOCALES) {
    if (!input.titles[loc]?.trim()) errors.push(`gr.err.titleRequired.${loc}`);
  }
  if (Object.values(input.titles).some((t) => t.length > MAX_TITLE)) errors.push("gr.err.titleLength");
  if (input.seoTitle.length > MAX_SEO_TITLE) errors.push("gr.err.seoTitle");
  if (input.seoDescription.length > MAX_SEO_DESC) errors.push("gr.err.seoDescription");
  if (input.publishAtLocal && Number.isNaN(Date.parse(input.publishAtLocal))) errors.push("gr.err.publishAt");
  if (Object.values(input.bodies).some((b) => textToBlocks(b).length > MAX_BLOCKS)) errors.push("gr.err.bodyBlocks");
  return errors;
}

const IMAGE_LINE = /^!\[([^\]]*)\]\(([^)]+)\)$/;
const LINK_LINE = /^\[([^\]]+)\]\(([^)]+)\)$/;

/**
 * Markdown-lite body syntax, lossless round-trip with blocksToText:
 * "# " heading, "![alt](src)" image, "[label](href)" link, anything else a paragraph.
 */
export function textToBlocks(text: string): BodyBlock[] {
  return text
    .split("\n")
    .map((line) => line.trim())
    .filter((line) => line.length > 0)
    .map((line): BodyBlock => {
      const image = IMAGE_LINE.exec(line);
      if (image) return { type: "image", alt: image[1] ?? "", src: image[2] ?? "" };
      const link = LINK_LINE.exec(line);
      if (link) return { type: "link", label: link[1] ?? "", href: link[2] ?? "" };
      if (line.startsWith("# ")) return { type: "heading", text: line.slice(2) };
      return { type: "paragraph", text: line };
    });
}

export function blocksToText(blocks: BodyBlock[] = []): string {
  return blocks
    .map((b) => {
      switch (b.type) {
        case "heading": return `# ${b.text}`;
        case "paragraph": return b.text;
        case "image": return `![${b.alt}](${b.src})`;
        case "link": return `[${b.label}](${b.href})`;
      }
    })
    .join("\n");
}

export const EMPTY_PAGE_INPUT: PageInput = {
  slug: "",
  titles: {},
  bodies: {},
  seoTitle: "",
  seoDescription: "",
  publishAtLocal: "",
};

/** Local datetime-input value to ISO string; undefined when blank (publish immediately on status change). */
export function toPublishAt(local: string): string | undefined {
  return local ? new Date(local).toISOString() : undefined;
}

/** ISO to datetime-local value in the staff's timezone (empty when unset). */
export function toLocalInput(iso?: string): string {
  if (!iso) return "";
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

/** Form state for an existing page (seed for the editor). */
export function pageToInput(page: PageItem): PageInput {
  return {
    slug: page.slug,
    titles: page.title,
    bodies: Object.fromEntries(Object.entries(page.body).map(([loc, blocks]) => [loc, blocksToText(blocks)])),
    seoTitle: page.seoMeta?.title ?? "",
    seoDescription: page.seoMeta?.description ?? "",
    publishAtLocal: toLocalInput(page.publishAt),
  };
}

/** Form state to contract body; blank titles, bodies and SEO fields are omitted. */
export function inputToRequest(input: PageInput, kind: ContentKind): PageRequest {
  const titles = Object.fromEntries(Object.entries(input.titles).filter(([, v]) => v.trim()).map(([k, v]) => [k, v.trim()]));
  const body = Object.fromEntries(
    Object.entries(input.bodies).map(([loc, text]) => [loc, textToBlocks(text)]).filter(([, blocks]) => (blocks as BodyBlock[]).length > 0),
  );
  const seo = {
    ...(input.seoTitle.trim() ? { title: input.seoTitle.trim() } : {}),
    ...(input.seoDescription.trim() ? { description: input.seoDescription.trim() } : {}),
  };
  const publishAt = toPublishAt(input.publishAtLocal);
  return {
    kind,
    slug: input.slug,
    title: titles,
    body,
    ...(Object.keys(seo).length ? { seoMeta: seo } : {}),
    ...(publishAt ? { publishAt } : {}),
  };
}
