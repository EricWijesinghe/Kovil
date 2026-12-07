import { findPost, postsFor, type Post, type PostKind } from "@/content/posts";
import { getJson, isApiConfigured } from "./api";
import type { Locale } from "./locales";
import { toSafeBlocks } from "./safe-body";

// Contract: packages/api/openapi.yaml schema Page (/v1/content/{kind}). Title is a per-locale map; body is opaque JSON.
export type ApiPage = {
  kind?: string;
  slug: string;
  title?: Record<string, unknown>;
  body?: unknown;
  seoMeta?: Record<string, unknown>;
  publishAt?: string;
};

const CONTENT_LIST_LIMIT = 50;

const pickTitle = (titles: Record<string, unknown> | undefined, locale: Locale, slug: string): string => {
  const candidates = [titles?.[locale], titles?.en];
  const hit = candidates.find((value): value is string => typeof value === "string" && value.length > 0);
  return hit ?? slug;
};

/** Pure: maps an API page onto the local Post shape; unsafe body parts are dropped. */
export function toPost(kind: PostKind, locale: Locale, page: ApiPage): Post {
  const description = page.seoMeta?.description;
  return {
    kind,
    slug: page.slug,
    locale,
    title: pickTitle(page.title, locale, page.slug),
    description: typeof description === "string" ? description : "",
    publishedAt: (page.publishAt ?? "").slice(0, 10),
    blocks: toSafeBlocks(page.body),
  };
}

// Without an API origin the local content is the source of truth (dev, preview, offline builds).
export async function loadPosts(kind: PostKind, locale: Locale): Promise<Post[]> {
  if (!isApiConfigured()) return postsFor(kind, locale);
  const pages = await getJson<ApiPage[]>(`/v1/content/${kind}?limit=${CONTENT_LIST_LIMIT}`);
  return (pages ?? []).map((page) => toPost(kind, locale, page));
}

export async function loadPost(kind: PostKind, locale: Locale, slug: string): Promise<Post | null> {
  if (!isApiConfigured()) return findPost(kind, locale, slug) ?? null;
  const page = await getJson<ApiPage>(`/v1/content/${kind}/${encodeURIComponent(slug)}`);
  return page ? toPost(kind, locale, page) : null;
}
