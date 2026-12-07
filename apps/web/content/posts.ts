import type { Locale } from "@/lib/locales";

export type Block =
  | { type: "heading"; text: string }
  | { type: "paragraph"; text: string }
  | { type: "image"; src: string; alt: string };

export type PostKind = "blog" | "news" | "landing";

export type Post = {
  kind: PostKind;
  slug: string;
  locale: Locale;
  title: string;
  description: string;
  publishedAt: string; // ISO date, publish scheduling is a CMS concern
  blocks: Block[];
};

// Structured blocks only (FR-WEB-005). Markdown import is out of MVP scope.
export const POSTS: Post[] = [
  {
    kind: "blog",
    slug: "how-kovil-fees-work",
    locale: "en",
    title: "How KOVIL fees work",
    description: "One fee breakdown per order, shown before you sell.",
    publishedAt: "2026-12-01",
    blocks: [
      { type: "heading", text: "One breakdown per order" },
      { type: "paragraph", text: "Every order shows the fee line by line, under the policy version that applied to it." },
    ],
  },
];

export const postsFor = (kind: PostKind, locale: Locale): Post[] =>
  POSTS.filter((p) => p.kind === kind && p.locale === locale);

export const findPost = (kind: PostKind, locale: Locale, slug: string): Post | undefined =>
  postsFor(kind, locale).find((p) => p.slug === slug);
