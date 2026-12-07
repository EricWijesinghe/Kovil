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
  return pageMetadata({ locale, path: "/news", title: t(locale, "w.news.title"), description: t(locale, "w.news.title") });
}

export default async function NewsIndex({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  const items = await loadPosts("news", locale);
  return (
    <>
      <h1>{t(locale, "w.news.title")}</h1>
      {items.length === 0 && <p>{t(locale, "w.post.empty")}</p>}
      <ul>
        {items.map((p) => (
          <li key={p.slug}>
            <Link href={`/${locale}/news/${p.slug}`}>{p.title}</Link>
          </li>
        ))}
      </ul>
    </>
  );
}
