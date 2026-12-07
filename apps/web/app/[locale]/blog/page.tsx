import type { Metadata } from "next";
import Link from "next/link";
import { loadPosts } from "@/lib/content";
import { copy } from "@/lib/copy";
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
      <p className="k-lead">{copy(locale, "blogLead")}</p>
      {posts.length === 0 ? (
        <p className="k-glass k-panel">{t(locale, "w.post.empty")}</p>
      ) : (
        <ul className="k-post-grid">
          {posts.map((p) => (
            <li key={p.slug}>
              <Link href={`/${locale}/blog/${p.slug}`} className="k-glass k-post-card">
                <h2>{p.title}</h2>
                {p.description ? <p>{p.description}</p> : null}
                <span className="k-meta">
                  {p.publishedAt ? t(locale, "w.post.publishedOn", { date: p.publishedAt }) : null}
                </span>
                <span className="k-link">
                  {copy(locale, "blogRead")} <span aria-hidden="true" className="k-tile-arrow">→</span>
                </span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
