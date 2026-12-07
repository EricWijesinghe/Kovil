import type { Metadata } from "next";
import Link from "next/link";
import { loadPosts } from "@/lib/content";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";

export const revalidate = 300;

type Props = { params: Promise<{ locale: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const locale = localeOrNotFound((await params).locale);
  return pageMetadata({ locale, path: "/blog", title: t(locale, "w.blog.title"), description: t(locale, "w.blog.title") });
}

export default async function BlogIndex({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  const posts = await loadPosts("blog", locale);
  return (
    <>
      <h1>{t(locale, "w.blog.title")}</h1>
      {posts.length === 0 && <p>{t(locale, "w.post.empty")}</p>}
      <ul>
        {posts.map((p) => (
          <li key={p.slug}>
            <Link href={`/${locale}/blog/${p.slug}`}>{p.title}</Link>
          </li>
        ))}
      </ul>
    </>
  );
}
