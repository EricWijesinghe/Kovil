import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { findPost } from "@/content/posts";
import { localeOrNotFound } from "@/lib/route";
import { pageMetadata } from "@/lib/metadata";
import { PostBlocks } from "@/components/PostBlocks";
import { PostArticle } from "@/components/PostArticle";

type Props = { params: Promise<{ locale: string; slug: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale: raw, slug } = await params;
  const locale = localeOrNotFound(raw);
  const post = findPost("news", locale, slug);
  if (!post) notFound();
  return pageMetadata({ locale, path: `/news/${slug}`, title: post.title, description: post.description });
}

export default async function NewsPost({ params }: Props) {
  const { locale: raw, slug } = await params;
  const locale = localeOrNotFound(raw);
  const post = findPost("news", locale, slug);
  if (!post) notFound();
  return (
    <PostArticle locale={locale} post={post}>
      <PostBlocks blocks={post.blocks} />
    </PostArticle>
  );
}
