import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { loadPost } from "@/lib/content";
import { localeOrNotFound } from "@/lib/route";
import { pageMetadata } from "@/lib/metadata";
import { PostBlocks } from "@/components/PostBlocks";

export const revalidate = 300;

type Props = { params: Promise<{ locale: string; slug: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale: raw, slug } = await params;
  const locale = localeOrNotFound(raw);
  const page = await loadPost("landing", locale, slug);
  if (!page) notFound();
  return pageMetadata({ locale, path: `/landing/${slug}`, title: page.title, description: page.description });
}

export default async function LandingPage({ params }: Props) {
  const { locale: raw, slug } = await params;
  const locale = localeOrNotFound(raw);
  const page = await loadPost("landing", locale, slug);
  if (!page) notFound();
  return (
    <article>
      <h1>{page.title}</h1>
      <PostBlocks blocks={page.blocks} />
    </article>
  );
}
